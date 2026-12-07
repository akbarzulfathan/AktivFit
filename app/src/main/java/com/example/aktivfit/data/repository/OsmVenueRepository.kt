package com.example.aktivfit.data.repository

import android.location.Location
import android.util.Log
import com.example.aktivfit.data.remote.FirestoreVenueDataSource
import com.example.aktivfit.data.remote.NominatimApiService
import com.example.aktivfit.data.remote.NominatimPlace
import com.example.aktivfit.data.remote.OsrmApiService
import com.example.aktivfit.data.remote.OverpassApiService
import com.example.aktivfit.data.remote.OverpassElement
import com.example.aktivfit.data.remote.OverpassResponse
import com.example.aktivfit.data.remote.PhotonApiService
import com.example.aktivfit.data.remote.PhotonFeature
import com.example.aktivfit.data.remote.PhotonProperties
import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueRouteInfo
import com.example.aktivfit.domain.model.VenueSource
import com.example.aktivfit.domain.repository.VenueRepository
import com.example.aktivfit.domain.repository.VenueSearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Implementasi Hybrid [VenueRepository] 100% gratis tanpa Google Maps API Key & tanpa data fiktif:
 * 1. Cloud Firestore koleksi `venues` (data nyata kurasi Admin, radius 25 km, timeout singkat + `runCatching`).
 * 2. Overpass API dengan 3 mirror andal (`overpass-api.de`, `overpass.private.coffee`, `maps.mail.ru`).
 * 3. Photon API (`https://photon.komoot.io/api/`) sebagai fallback otomatis baik saat Overpass gagal
 *    maupun saat Overpass mengembalikan hasil kosong (`emptyList()`), serta untuk Live Search.
 * 4. Nominatim OSM (`https://nominatim.openstreetmap.org/search`) KHUSUS saat pengguna menekan aksi Search.
 * 5. OSRM Routing API untuk menghitung jalur, jarak, dan estimasi waktu tempuh.
 */
class OsmVenueRepository(
    private val overpassApiService: OverpassApiService,
    private val photonApiService: PhotonApiService,
    private val nominatimApiService: NominatimApiService,
    private val osrmApiService: OsrmApiService,
    private val firestoreVenueDataSource: FirestoreVenueDataSource
) : VenueRepository {

    override suspend fun getNearbyVenues(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): VenueSearchResult = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(MIN_SEARCH_RADIUS_METERS, MAX_SEARCH_RADIUS_METERS)
        val query = buildOverpassQuery(
            latitude = latitude,
            longitude = longitude,
            radiusMeters = safeRadius
        )

        val (firestoreOutcome, overpassResponse) = coroutineScope {
            val firestoreDeferred = async { fetchFirestoreVenuesSafely() }
            val overpassDeferred = async { executeOverpassWithMirrorFallback(query) }
            firestoreDeferred.await() to overpassDeferred.await()
        }

        val firestoreVenues = mapFirestoreVenuesWithinRadius(
            venues = firestoreOutcome.venues,
            searchLat = latitude,
            searchLon = longitude,
            maxRadiusMeters = FIRESTORE_MAX_RADIUS_METERS,
            distanceOriginLat = distanceOriginLat,
            distanceOriginLon = distanceOriginLon
        )

        val overpassVenues = if (overpassResponse != null) {
            mapOverpassElementsToVenues(
                elements = overpassResponse.elements.orEmpty(),
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
        } else {
            emptyList()
        }

        // Jalankan fallback Photon baik saat semua mirror Overpass gagal MAUPUN saat hasil Overpass kosong
        val photonOutcome = if (overpassResponse == null || overpassVenues.isEmpty()) {
            logWarn(
                if (overpassResponse == null) {
                    "All Overpass mirrors failed; falling back to Photon OSM API around lat=$latitude, lon=$longitude"
                } else {
                    "Overpass returned 0 sport venues; running Photon fallback around lat=$latitude, lon=$longitude"
                }
            )
            executePhotonFallback(
                searchLat = latitude,
                searchLon = longitude,
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
        } else {
            PhotonFallbackOutcome(venues = emptyList(), anyRequestSucceeded = false)
        }

        val mergedVenues = mergeAndDeduplicateVenues(
            prioritizedGroups = listOf(firestoreVenues, overpassVenues, photonOutcome.venues)
        )

        val anySourceSucceeded = firestoreOutcome.succeeded ||
            overpassResponse != null ||
            photonOutcome.anyRequestSucceeded

        when {
            mergedVenues.isNotEmpty() -> VenueSearchResult(
                venues = mergedVenues,
                infoMessage = null,
                errorMessage = null
            )

            anySourceSucceeded -> VenueSearchResult(
                venues = emptyList(),
                infoMessage = EMPTY_AREA_FRIENDLY_MESSAGE,
                errorMessage = null
            )

            else -> VenueSearchResult(
                venues = emptyList(),
                errorMessage = "Server OpenStreetMap sedang sibuk atau koneksi terbatas. Geser peta atau coba ketuk 'Telusuri area ini' kembali."
            )
        }
    }

    override suspend fun searchVenuesByQuery(
        query: String,
        latitude: Double,
        longitude: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): VenueSearchResult = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) {
            return@withContext getNearbyVenues(
                latitude = latitude,
                longitude = longitude,
                radiusMeters = MAX_SEARCH_RADIUS_METERS,
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
        }

        val viewbox = buildNominatimViewbox(latitude = latitude, longitude = longitude)

        val (firestoreOutcome, photonOutcome, nominatimOutcome) = coroutineScope {
            val firestoreDeferred = async { fetchFirestoreVenuesSafely() }
            val photonDeferred = async {
                executePhotonLiveSearch(
                    query = trimmedQuery,
                    searchLat = latitude,
                    searchLon = longitude,
                    distanceOriginLat = distanceOriginLat,
                    distanceOriginLon = distanceOriginLon
                )
            }
            val nominatimDeferred = async {
                executeNominatimLiveSearch(
                    query = trimmedQuery,
                    viewbox = viewbox,
                    searchLat = latitude,
                    searchLon = longitude,
                    distanceOriginLat = distanceOriginLat,
                    distanceOriginLon = distanceOriginLon
                )
            }
            Triple(
                firestoreDeferred.await(),
                photonDeferred.await(),
                nominatimDeferred.await()
            )
        }

        val firestoreVenues = mapFirestoreVenuesMatchingQuery(
            venues = firestoreOutcome.venues,
            query = trimmedQuery,
            distanceOriginLat = distanceOriginLat,
            distanceOriginLon = distanceOriginLon
        )

        val mergedVenues = mergeAndDeduplicateVenues(
            prioritizedGroups = listOf(
                firestoreVenues,
                photonOutcome.venues,
                nominatimOutcome.venues
            )
        )

        val anySourceSucceeded = firestoreOutcome.succeeded ||
            photonOutcome.anyRequestSucceeded ||
            nominatimOutcome.succeeded

        when {
            mergedVenues.isNotEmpty() -> VenueSearchResult(
                venues = mergedVenues,
                infoMessage = null,
                errorMessage = null
            )

            anySourceSucceeded -> VenueSearchResult(
                venues = emptyList(),
                infoMessage = "Belum ditemukan hasil untuk \"$trimmedQuery\" di area peta ini. Coba kata kunci lain atau cari di Google Maps.",
                errorMessage = null
            )

            else -> VenueSearchResult(
                venues = emptyList(),
                errorMessage = "Pencarian online sedang terkendala jaringan. Coba lagi atau gunakan tombol 'Cari di Google Maps'."
            )
        }
    }

    override suspend fun getRouteToVenue(
        originLat: Double,
        originLon: Double,
        destinationLat: Double,
        destinationLon: Double
    ): VenueRouteInfo = withContext(Dispatchers.IO) {
        // Urutan koordinat OSRM WAJIB: longitude,latitude;longitude,latitude (Locale.US)
        val coordinates = String.format(
            Locale.US,
            "%.6f,%.6f;%.6f,%.6f",
            originLon,
            originLat,
            destinationLon,
            destinationLat
        )

        try {
            val response = osrmApiService.getDrivingRoute(coordinates = coordinates)
            val primaryRoute = response.routes?.firstOrNull()
            val rawCoordinates = primaryRoute?.geometry?.coordinates.orEmpty()

            val routePoints = rawCoordinates.mapNotNull { pair ->
                if (pair.size >= 2) {
                    val lon = pair[0]
                    val lat = pair[1]
                    if (lat.isFinite() && lon.isFinite()) {
                        RoutePoint(latitude = lat, longitude = lon)
                    } else {
                        null
                    }
                } else {
                    null
                }
            }

            if (primaryRoute != null && routePoints.size >= 2) {
                val distance = (primaryRoute.distance ?: haversineDistanceMeters(
                    originLat,
                    originLon,
                    destinationLat,
                    destinationLon
                )).coerceAtLeast(1.0)
                val duration = (primaryRoute.duration ?: estimateDurationSeconds(distance))
                    .coerceAtLeast(30.0)

                VenueRouteInfo(
                    distanceMeters = distance,
                    durationSeconds = duration,
                    routePoints = routePoints,
                    isFallbackStraightLine = false
                )
            } else {
                buildFallbackRoute(originLat, originLon, destinationLat, destinationLon)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            buildFallbackRoute(originLat, originLon, destinationLat, destinationLon)
        }
    }

    /**
     * Memuat seluruh dokumen koleksi Firestore `venues` dengan pengaman `runCatching` + timeout
     * singkat (`7 detik`) agar saat offline atau aturan Firestore belum diperbarui,
     * pencarian Overpass/Photon/Nominatim tetap berjalan normal tanpa error.
     */
    private suspend fun fetchFirestoreVenuesSafely(): FirestoreFetchOutcome {
        return try {
            val loaded = withTimeoutOrNull(kotlin.time.Duration.parse("${FIRESTORE_TIMEOUT_MS}ms")) {
                runCatching { firestoreVenueDataSource.fetchAllVenues() }
            }
            when {
                loaded == null -> {
                    logWarn("Firestore venues fetch timed out after ${FIRESTORE_TIMEOUT_MS}ms; continuing with OSM sources")
                    FirestoreFetchOutcome(venues = emptyList(), succeeded = false)
                }

                loaded.isSuccess -> FirestoreFetchOutcome(
                    venues = loaded.getOrDefault(emptyList()),
                    succeeded = true
                )

                else -> {
                    val ex = loaded.exceptionOrNull()
                    if (ex is CancellationException) throw ex
                    logWarn("Firestore venues fetch failed: ${ex?.javaClass?.simpleName} - ${ex?.message}")
                    FirestoreFetchOutcome(venues = emptyList(), succeeded = false)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            logWarn("Firestore venues unexpected error: ${e.javaClass.simpleName} - ${e.message}")
            FirestoreFetchOutcome(venues = emptyList(), succeeded = false)
        }
    }

    private fun mapFirestoreVenuesWithinRadius(
        venues: List<AdminVenue>,
        searchLat: Double,
        searchLon: Double,
        maxRadiusMeters: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): List<SportVenue> {
        return venues.mapNotNull { item ->
            if (!item.latitude.isFinite() || !item.longitude.isFinite()) return@mapNotNull null
            if (item.name.isBlank()) return@mapNotNull null

            val distanceFromSearch = computeDistanceMeters(
                startLat = searchLat,
                startLon = searchLon,
                endLat = item.latitude,
                endLon = item.longitude
            )
            if (distanceFromSearch > maxRadiusMeters) return@mapNotNull null

            item.toSportVenue(
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
        }
    }

    private fun mapFirestoreVenuesMatchingQuery(
        venues: List<AdminVenue>,
        query: String,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): List<SportVenue> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

        return venues.mapNotNull { item ->
            if (!item.latitude.isFinite() || !item.longitude.isFinite()) return@mapNotNull null
            if (item.name.isBlank()) return@mapNotNull null

            val searchable = listOf(
                item.name,
                item.address,
                item.sportType,
                item.category.name,
                item.category.displayName,
                item.category.shortLabel
            ).joinToString(" ").lowercase(Locale.ROOT)

            val matches = searchable.contains(normalizedQuery) ||
                (tokens.isNotEmpty() && tokens.all { token -> searchable.contains(token) })
            if (!matches) return@mapNotNull null

            item.toSportVenue(
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
        }
    }

    private fun AdminVenue.toSportVenue(
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): SportVenue {
        val resolvedCategory = if (category == VenueCategory.ALL) VenueCategory.FUTSAL else category
        val distanceFromOrigin = computeDistanceMeters(
            startLat = distanceOriginLat,
            startLon = distanceOriginLon,
            endLat = latitude,
            endLon = longitude
        )
        return SportVenue(
            id = "firestore_${id.ifBlank { "${name.hashCode()}_${(latitude * 10000).toInt()}" }}",
            name = name.trim(),
            category = resolvedCategory,
            latitude = latitude,
            longitude = longitude,
            address = address.trim().ifBlank { "Alamat terverifikasi Admin AktivFit" },
            sportType = sportType.trim().ifBlank { resolvedCategory.displayName },
            distanceMeters = distanceFromOrigin,
            isOpenHint = isOpenHint.trim().ifBlank { "Jam operasional mengikuti lokasi" },
            source = VenueSource.FIRESTORE
        )
    }

    /**
     * Menggabungkan daftar venue dari beberapa sumber sesuai prioritas
     * (Firestore > Overpass > Photon > Nominatim), melakukan deduplikasi lintas sumber
     * (nama ternormalisasi + jarak < 100 m, atau lokasi sangat berdekatan < 30 m),
     * dan mengurutkan berdasarkan jarak terdekat.
     */
    private fun mergeAndDeduplicateVenues(
        prioritizedGroups: List<List<SportVenue>>
    ): List<SportVenue> {
        val uniqueVenues = mutableListOf<SportVenue>()
        val seenIds = HashSet<String>()

        for (group in prioritizedGroups) {
            for (candidate in group) {
                if (!seenIds.add(candidate.id)) continue
                val candidateNormName = normalizeVenueName(candidate.name)

                val isDuplicate = uniqueVenues.any { existing ->
                    val distance = computeDistanceMeters(
                        startLat = existing.latitude,
                        startLon = existing.longitude,
                        endLat = candidate.latitude,
                        endLon = candidate.longitude
                    )
                    val existingNormName = normalizeVenueName(existing.name)
                    val sameNormalizedName = candidateNormName.isNotEmpty() &&
                        existingNormName == candidateNormName
                    val similarName = sameNormalizedName ||
                        (candidateNormName.length >= 5 && existingNormName.length >= 5 &&
                            (candidateNormName.contains(existingNormName) ||
                                existingNormName.contains(candidateNormName)))

                    (similarName && distance < CROSS_SOURCE_DEDUP_NAME_RADIUS_METERS) ||
                        (distance < CROSS_SOURCE_DEDUP_STRICT_RADIUS_METERS &&
                            existing.category == candidate.category)
                }

                if (!isDuplicate) {
                    uniqueVenues.add(candidate)
                }
            }
        }

        return uniqueVenues.sortedBy { it.distanceMeters }
    }

    private fun normalizeVenueName(name: String): String {
        return name
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Mencoba daftar mirror Overpass API secara berurutan dan mencatat detail error sebenarnya
     * ke Logcat (`AktivFitOverpass`) agar status HTTP 400/429/504 atau kesalahan jaringan terlihat jelas.
     */
    private suspend fun executeOverpassWithMirrorFallback(query: String): OverpassResponse? {
        for (endpoint in OVERPASS_ENDPOINTS) {
            try {
                val response = overpassApiService.queryNearbySportVenues(
                    url = endpoint,
                    query = query
                )
                logWarn(
                    "Overpass success on $endpoint -> elements=${response.elements?.size ?: 0}"
                )
                return response
            } catch (ce: CancellationException) {
                throw ce
            } catch (httpEx: HttpException) {
                logWarn(
                    "Overpass HTTP error on $endpoint: code=${httpEx.code()} message=${httpEx.message()}"
                )
            } catch (e: Exception) {
                logWarn(
                    "Overpass failure on $endpoint: ${e.javaClass.simpleName} - ${e.message}"
                )
            }
        }
        return null
    }

    /**
     * Fallback data nyata 100% berbasis OpenStreetMap melalui Photon API (`https://photon.komoot.io/api/`).
     * Menjalankan pencarian paralel untuk beberapa kata kunci olahraga nyata, memfilter hasil
     * dalam radius maksimal 15 km (`Location.distanceBetween`), deduplikasi, dan mengurutkan terdekat.
     */
    private suspend fun executePhotonFallback(
        searchLat: Double,
        searchLon: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): PhotonFallbackOutcome = coroutineScope {
        val keywordResults = PHOTON_SPORT_KEYWORDS.map { keyword ->
            async {
                try {
                    val response = photonApiService.searchNearbyPlaces(
                        query = keyword,
                        latitude = searchLat,
                        longitude = searchLon,
                        limit = PHOTON_LIMIT_PER_KEYWORD
                    )
                    PhotonKeywordResult(
                        keyword = keyword,
                        succeeded = true,
                        features = response.features.orEmpty()
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (httpEx: HttpException) {
                    logWarn(
                        "Photon HTTP error (q=$keyword): code=${httpEx.code()} message=${httpEx.message()}"
                    )
                    PhotonKeywordResult(keyword = keyword, succeeded = false, features = emptyList())
                } catch (e: Exception) {
                    logWarn(
                        "Photon failure (q=$keyword): ${e.javaClass.simpleName} - ${e.message}"
                    )
                    PhotonKeywordResult(keyword = keyword, succeeded = false, features = emptyList())
                }
            }
        }.awaitAll()

        val anySucceeded = keywordResults.any { it.succeeded }
        val allFeatures = keywordResults.flatMap { it.features }

        val mapped = mapPhotonFeaturesToVenues(
            features = allFeatures,
            searchLat = searchLat,
            searchLon = searchLon,
            maxRadiusMeters = PHOTON_MAX_RADIUS_METERS,
            distanceOriginLat = distanceOriginLat,
            distanceOriginLon = distanceOriginLon,
            isExplicitUserQuery = false
        )

        logWarn(
            "Photon fallback finished: anySucceeded=$anySucceeded rawFeatures=${allFeatures.size} filteredVenues=${mapped.size}"
        )

        PhotonFallbackOutcome(
            venues = mapped,
            anyRequestSucceeded = anySucceeded
        )
    }

    private suspend fun executePhotonLiveSearch(
        query: String,
        searchLat: Double,
        searchLon: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): PhotonFallbackOutcome {
        return try {
            val response = photonApiService.searchNearbyPlaces(
                query = query,
                latitude = searchLat,
                longitude = searchLon,
                limit = PHOTON_LIMIT_PER_KEYWORD
            )
            val mapped = mapPhotonFeaturesToVenues(
                features = response.features.orEmpty(),
                searchLat = searchLat,
                searchLon = searchLon,
                maxRadiusMeters = LIVE_SEARCH_MAX_RADIUS_METERS,
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon,
                isExplicitUserQuery = true
            )
            PhotonFallbackOutcome(venues = mapped, anyRequestSucceeded = true)
        } catch (ce: CancellationException) {
            throw ce
        } catch (httpEx: HttpException) {
            logWarn("Photon live search HTTP error (q=$query): code=${httpEx.code()}")
            PhotonFallbackOutcome(venues = emptyList(), anyRequestSucceeded = false)
        } catch (e: Exception) {
            logWarn("Photon live search error (q=$query): ${e.javaClass.simpleName} - ${e.message}")
            PhotonFallbackOutcome(venues = emptyList(), anyRequestSucceeded = false)
        }
    }

    private suspend fun executeNominatimLiveSearch(
        query: String,
        viewbox: String,
        searchLat: Double,
        searchLon: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): NominatimSearchOutcome {
        return try {
            val places = nominatimApiService.searchPlaces(
                format = "json",
                query = query,
                viewbox = viewbox,
                bounded = 1,
                limit = NOMINATIM_LIMIT
            )
            val mapped = mapNominatimPlacesToVenues(
                places = places,
                searchLat = searchLat,
                searchLon = searchLon,
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
            logWarn(
                "Nominatim live search (q=$query) raw=${places.size} mapped=${mapped.size}"
            )
            NominatimSearchOutcome(venues = mapped, succeeded = true)
        } catch (ce: CancellationException) {
            throw ce
        } catch (httpEx: HttpException) {
            logWarn("Nominatim HTTP error (q=$query): code=${httpEx.code()} message=${httpEx.message()}")
            NominatimSearchOutcome(venues = emptyList(), succeeded = false)
        } catch (e: Exception) {
            logWarn("Nominatim failure (q=$query): ${e.javaClass.simpleName} - ${e.message}")
            NominatimSearchOutcome(venues = emptyList(), succeeded = false)
        }
    }

    private fun buildNominatimViewbox(latitude: Double, longitude: Double): String {
        val deltaLat = NOMINATIM_VIEWBOX_DELTA_LAT
        val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.2)
        val deltaLon = deltaLat / cosLat

        val left = (longitude - deltaLon).coerceIn(-180.0, 180.0)
        val right = (longitude + deltaLon).coerceIn(-180.0, 180.0)
        val top = (latitude + deltaLat).coerceIn(-90.0, 90.0)
        val bottom = (latitude - deltaLat).coerceIn(-90.0, 90.0)

        return String.format(Locale.US, "%.6f,%.6f,%.6f,%.6f", left, top, right, bottom)
    }

    private fun mapNominatimPlacesToVenues(
        places: List<NominatimPlace>,
        searchLat: Double,
        searchLon: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): List<SportVenue> {
        val seenIds = HashSet<String>()
        val venues = mutableListOf<SportVenue>()

        for (place in places) {
            val lat = place.lat?.trim()?.toDoubleOrNull() ?: continue
            val lon = place.lon?.trim()?.toDoubleOrNull() ?: continue
            if (!lat.isFinite() || !lon.isFinite()) continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue

            val distanceFromSearch = computeDistanceMeters(searchLat, searchLon, lat, lon)
            if (distanceFromSearch > LIVE_SEARCH_MAX_RADIUS_METERS) continue

            val osmClass = place.osmClass?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val osmTypeTag = place.osmTypeTag?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val hasDirectSportTag = osmClass == "sport" ||
                (osmClass == "leisure" && osmTypeTag in VALID_SPORT_LEISURE_TAGS)

            if (osmClass in EXCLUDED_NOMINATIM_CLASSES && !hasDirectSportTag) continue

            val resolvedName = place.name?.trim()?.takeIf { it.isNotBlank() }
                ?: place.displayName
                    ?.split(',')
                    ?.firstOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                ?: continue

            val dedupKey = when {
                place.osmId != null && place.osmId != 0L ->
                    "${place.osmType.orEmpty().lowercase(Locale.ROOT)}_${place.osmId}"
                place.placeId != null && place.placeId != 0L ->
                    "place_${place.placeId}"
                else ->
                    "${normalizeVenueName(resolvedName)}_${(lat * 10000).toInt()}_${(lon * 10000).toInt()}"
            }
            if (!seenIds.add(dedupKey)) continue

            val sportTag = if (osmClass == "sport") osmTypeTag else ""
            val leisureTag = if (osmClass == "leisure") osmTypeTag else ""
            val category = classifyVenueCategory(
                name = resolvedName,
                sportTag = sportTag,
                leisureTag = leisureTag
            )
            val distanceFromOrigin = computeDistanceMeters(
                startLat = distanceOriginLat,
                startLon = distanceOriginLon,
                endLat = lat,
                endLon = lon
            )

            venues.add(
                SportVenue(
                    id = "nominatim_$dedupKey",
                    name = resolvedName,
                    category = category,
                    latitude = lat,
                    longitude = lon,
                    address = place.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Data alamat belum lengkap di OpenStreetMap",
                    sportType = resolveSportTypeLabel(
                        category = category,
                        name = resolvedName,
                        sportTag = sportTag,
                        leisureTag = leisureTag
                    ),
                    distanceMeters = distanceFromOrigin,
                    isOpenHint = "Jam operasional mengikuti lokasi",
                    source = VenueSource.OSM
                )
            )
        }

        return venues.sortedBy { it.distanceMeters }
    }

    private fun mapPhotonFeaturesToVenues(
        features: List<PhotonFeature>,
        searchLat: Double,
        searchLon: Double,
        maxRadiusMeters: Double,
        distanceOriginLat: Double,
        distanceOriginLon: Double,
        isExplicitUserQuery: Boolean
    ): List<SportVenue> {
        val seenOsmIds = HashSet<String>()
        val uniqueVenues = mutableListOf<SportVenue>()

        for (feature in features) {
            val coords = feature.geometry?.coordinates
            if (coords == null || coords.size < 2) continue
            val lon = coords[0]
            val lat = coords[1]
            if (!lat.isFinite() || !lon.isFinite()) continue

            val distanceFromSearch = computeDistanceMeters(searchLat, searchLon, lat, lon)
            if (distanceFromSearch > maxRadiusMeters) continue

            val props = feature.properties ?: continue
            val rawName = props.name?.trim().orEmpty()
            if (rawName.isBlank()) continue

            if (!isRelevantPhotonFeature(props, rawName, isExplicitUserQuery)) continue

            val osmKey = props.osmKey?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val osmValue = props.osmValue?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val sportTag = if (osmKey == "sport") osmValue else ""
            val leisureTag = if (osmKey == "leisure") osmValue else ""

            val osmDedupKey = if (props.osmId != null && props.osmId != 0L) {
                "${props.osmType.orEmpty().lowercase(Locale.ROOT)}_${props.osmId}"
            } else {
                ""
            }
            if (osmDedupKey.isNotBlank() && !seenOsmIds.add(osmDedupKey)) continue

            val normRawName = normalizeVenueName(rawName)
            val isSpatialDuplicate = uniqueVenues.any { existing ->
                val sameName = normalizeVenueName(existing.name) == normRawName
                val veryClose = computeDistanceMeters(
                    existing.latitude,
                    existing.longitude,
                    lat,
                    lon
                ) < CROSS_SOURCE_DEDUP_NAME_RADIUS_METERS
                sameName && veryClose
            }
            if (isSpatialDuplicate) continue

            val category = classifyVenueCategory(
                name = rawName,
                sportTag = sportTag,
                leisureTag = leisureTag
            )
            val distanceFromUser = computeDistanceMeters(
                startLat = distanceOriginLat,
                startLon = distanceOriginLon,
                endLat = lat,
                endLon = lon
            )

            val idSuffix = osmDedupKey.ifBlank {
                "${normRawName.hashCode()}_${(lat * 10000).toInt()}_${(lon * 10000).toInt()}"
            }

            uniqueVenues.add(
                SportVenue(
                    id = "photon_$idSuffix",
                    name = rawName,
                    category = category,
                    latitude = lat,
                    longitude = lon,
                    address = buildAddressFromPhoton(props),
                    sportType = resolveSportTypeLabel(
                        category = category,
                        name = rawName,
                        sportTag = sportTag,
                        leisureTag = leisureTag
                    ),
                    distanceMeters = distanceFromUser,
                    isOpenHint = "Jam operasional mengikuti lokasi",
                    source = VenueSource.OSM
                )
            )
        }

        return uniqueVenues.sortedBy { it.distanceMeters }
    }

    private fun isRelevantPhotonFeature(
        props: PhotonProperties,
        name: String,
        isExplicitUserQuery: Boolean
    ): Boolean {
        val osmKey = props.osmKey?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val osmValue = props.osmValue?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val nameLower = name.lowercase(Locale.ROOT)

        val hasDirectSportTag = osmKey == "sport" ||
            (osmKey == "leisure" && osmValue in VALID_SPORT_LEISURE_TAGS)

        if (osmKey in EXCLUDED_PHOTON_KEYS && !hasDirectSportTag) return false
        if (osmKey == "amenity" && osmValue in EXCLUDED_NON_SPORT_AMENITIES) {
            return false
        }

        if (!hasDirectSportTag) {
            if (nameLower.startsWith("jalan ") ||
                nameLower.startsWith("jl.") ||
                nameLower.startsWith("jl ") ||
                nameLower.startsWith("gang ") ||
                nameLower.startsWith("gg.") ||
                "parkir" in nameLower ||
                "halte" in nameLower ||
                "warung" in nameLower ||
                "warkop" in nameLower ||
                "masjid" in nameLower ||
                "mushola" in nameLower
            ) {
                return false
            }
        }

        if (isExplicitUserQuery) {
            return true
        }

        return hasDirectSportTag || PHOTON_RELEVANT_NAME_HINTS.any { hint -> hint in nameLower }
    }

    private fun buildAddressFromPhoton(props: PhotonProperties): String {
        val street = listOfNotNull(
            props.street?.trim()?.takeIf { it.isNotBlank() },
            props.houseNumber?.trim()?.takeIf { it.isNotBlank() }?.let { "No. $it" }
        ).joinToString(" ")

        val parts = listOfNotNull(
            street.takeIf { it.isNotBlank() },
            props.district?.trim()?.takeIf { it.isNotBlank() }
                ?: props.locality?.trim()?.takeIf { it.isNotBlank() },
            props.city?.trim()?.takeIf { it.isNotBlank() }
                ?: props.county?.trim()?.takeIf { it.isNotBlank() },
            props.state?.trim()?.takeIf { it.isNotBlank() }
        ).distinct()

        return if (parts.isNotEmpty()) {
            parts.joinToString(", ")
        } else {
            "Data alamat belum lengkap di OpenStreetMap"
        }
    }

    private fun buildOverpassQuery(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): String {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lonStr = String.format(Locale.US, "%.6f", longitude)
        return "[out:json][timeout:15];(" +
            "nw(around:$radiusMeters,$latStr,$lonStr)[\"leisure\"~\"^(pitch|sports_centre|stadium|fitness_centre|track|swimming_pool)$\"];" +
            "nw(around:$radiusMeters,$latStr,$lonStr)[\"sport\"~\"futsal|soccer|badminton|tennis|padel|fitness|running|basketball|volleyball\"];" +
            ");out center 50;"
    }

    private fun mapOverpassElementsToVenues(
        elements: List<OverpassElement>,
        distanceOriginLat: Double,
        distanceOriginLon: Double
    ): List<SportVenue> {
        val seenKeys = HashSet<String>()
        val candidates = mutableListOf<CandidateVenue>()

        for (element in elements) {
            val type = element.type?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val elementKey = "${type}_${element.id}"
            if (element.id == 0L || !seenKeys.add(elementKey)) continue

            val lat = element.lat ?: element.center?.lat ?: continue
            val lon = element.lon ?: element.center?.lon ?: continue
            if (!lat.isFinite() || !lon.isFinite()) continue

            val tags = element.tags.orEmpty()
            if (!isRelevantSportElement(tags)) continue

            val rawName = tags["name"]?.trim().orEmpty()
            val sportTag = tags["sport"]?.trim().orEmpty()
            val leisureTag = tags["leisure"]?.trim().orEmpty()

            val category = classifyVenueCategory(
                name = rawName,
                sportTag = sportTag,
                leisureTag = leisureTag
            )
            val resolvedName = rawName.ifBlank {
                generateDefaultName(category = category, sportTag = sportTag, leisureTag = leisureTag)
            }
            val distanceMeters = computeDistanceMeters(
                startLat = distanceOriginLat,
                startLon = distanceOriginLon,
                endLat = lat,
                endLon = lon
            )

            val venue = SportVenue(
                id = "osm_$elementKey",
                name = resolvedName,
                category = category,
                latitude = lat,
                longitude = lon,
                address = buildAddressFromTags(tags),
                sportType = resolveSportTypeLabel(
                    category = category,
                    name = rawName,
                    sportTag = sportTag,
                    leisureTag = leisureTag
                ),
                distanceMeters = distanceMeters,
                isOpenHint = formatOpeningHoursHint(tags["opening_hours"]),
                source = VenueSource.OSM
            )
            candidates.add(CandidateVenue(venue = venue, hasExplicitName = rawName.isNotBlank()))
        }

        // Prioritaskan elemen yang memiliki nama eksplisit, lalu hilangkan duplikat titik identik
        val sortedCandidates = candidates.sortedWith(
            compareByDescending<CandidateVenue> { it.hasExplicitName }
                .thenBy { it.venue.distanceMeters }
        )

        val uniqueVenues = mutableListOf<SportVenue>()
        for (candidate in sortedCandidates) {
            val candidateNorm = normalizeVenueName(candidate.venue.name)
            val isSpatialDuplicate = uniqueVenues.any { existing ->
                val sameName = normalizeVenueName(existing.name) == candidateNorm
                val dist = computeDistanceMeters(
                    existing.latitude,
                    existing.longitude,
                    candidate.venue.latitude,
                    candidate.venue.longitude
                )
                (sameName && dist < CROSS_SOURCE_DEDUP_NAME_RADIUS_METERS) ||
                    (!candidate.hasExplicitName && dist < CROSS_SOURCE_DEDUP_STRICT_RADIUS_METERS)
            }
            if (!isSpatialDuplicate) {
                uniqueVenues.add(candidate.venue)
            }
        }

        return uniqueVenues.sortedBy { it.distanceMeters }
    }

    /**
     * Menyaring elemen OSM yang tidak relevan (mis. jalan raya biasa, halte, parkiran, toko biasa).
     */
    private fun isRelevantSportElement(tags: Map<String, String>): Boolean {
        val leisure = tags["leisure"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val sport = tags["sport"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val nameLower = tags["name"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val hasDirectSportTag = sport.isNotEmpty() || leisure in VALID_SPORT_LEISURE_TAGS

        if (tags.containsKey("highway") && !hasDirectSportTag) return false
        if (tags.containsKey("railway") || tags.containsKey("route") || tags.containsKey("boundary")) {
            return false
        }
        if ((tags.containsKey("public_transport") || tags.containsKey("waterway") || tags.containsKey("place")) &&
            !hasDirectSportTag
        ) {
            return false
        }

        val amenity = tags["amenity"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (!hasDirectSportTag && amenity in EXCLUDED_NON_SPORT_AMENITIES) return false
        if (!hasDirectSportTag && (tags.containsKey("shop") || tags.containsKey("office"))) {
            return false
        }

        if (!hasDirectSportTag) {
            if (nameLower.startsWith("jalan ") ||
                nameLower.startsWith("jl.") ||
                nameLower.startsWith("jl ") ||
                nameLower.startsWith("gang ") ||
                nameLower.startsWith("gg.") ||
                "parkir" in nameLower ||
                "upacara" in nameLower ||
                "halte" in nameLower ||
                "warung" in nameLower ||
                "warkop" in nameLower ||
                "kost" in nameLower ||
                "kos " in nameLower ||
                "masjid" in nameLower ||
                "mushola" in nameLower ||
                "toko " in nameLower
            ) {
                return false
            }
        }

        return hasDirectSportTag || nameLower.isNotBlank()
    }

    /**
     * Klasifikasi kategori lapangan dengan prioritas ketat:
     * `FUTSAL` diprioritaskan paling pertama jika `sport` atau `name` mengandung `"futsal"`,
     * diikuti `SOCCER_MINI`, `BADMINTON_GOR`, `TENNIS_PADEL`, `GYM_FITNESS`, dan `RUNNING_PARK`.
     */
    private fun classifyVenueCategory(
        name: String,
        sportTag: String,
        leisureTag: String
    ): VenueCategory {
        val nameLower = name.lowercase(Locale.ROOT)
        val sportLower = sportTag.lowercase(Locale.ROOT)
        val leisureLower = leisureTag.lowercase(Locale.ROOT)
        val combined = "$nameLower $sportLower $leisureLower"

        return when {
            "futsal" in sportLower || "futsal" in nameLower -> VenueCategory.FUTSAL

            "mini soccer" in combined ||
                "minisoccer" in combined ||
                "soccer" in combined ||
                "football" in combined ||
                "sepak bola" in combined ||
                "sepakbola" in combined ||
                "stadion" in combined ||
                "stadium" in combined -> VenueCategory.SOCCER_MINI

            "badminton" in combined ||
                "bulutangkis" in combined ||
                "bulu tangkis" in combined ||
                "gor " in nameLower ||
                nameLower.startsWith("gor") ||
                "sport center" in nameLower ||
                "sports centre" in nameLower -> VenueCategory.BADMINTON_GOR

            "padel" in combined ||
                "tennis" in combined ||
                "tenis" in combined -> VenueCategory.TENNIS_PADEL

            "fitness" in combined ||
                "gym" in combined ||
                "fitness_centre" in combined ||
                "weight" in combined ||
                "crossfit" in combined ||
                "pilates" in combined ||
                "yoga" in combined -> VenueCategory.GYM_FITNESS

            "running" in combined ||
                "track" in combined ||
                "jogging" in combined ||
                "athletics" in combined ||
                "taman" in combined ||
                "park" in combined ||
                "swimming_pool" in combined ||
                "renang" in combined -> VenueCategory.RUNNING_PARK

            leisureLower == "sports_centre" -> VenueCategory.BADMINTON_GOR
            leisureLower == "pitch" -> VenueCategory.SOCCER_MINI
            else -> VenueCategory.RUNNING_PARK
        }
    }

    private fun generateDefaultName(
        category: VenueCategory,
        sportTag: String,
        leisureTag: String
    ): String {
        val normalizedSport = sportTag.lowercase(Locale.ROOT)
        return when {
            "futsal" in normalizedSport -> "Lapangan Futsal"
            "basketball" in normalizedSport -> "Lapangan Basket"
            "volleyball" in normalizedSport -> "Lapangan Voli"
            "soccer" in normalizedSport || "football" in normalizedSport -> "Lapangan Sepak Bola"
            "badminton" in normalizedSport -> "Lapangan Badminton"
            "padel" in normalizedSport -> "Lapangan Padel"
            "tennis" in normalizedSport -> "Lapangan Tenis"
            "swimming" in normalizedSport || leisureTag == "swimming_pool" -> "Kolam Renang & Akuatik"
            category == VenueCategory.FUTSAL -> "Lapangan Futsal"
            category == VenueCategory.SOCCER_MINI -> "Lapangan Bola & Mini Soccer"
            category == VenueCategory.GYM_FITNESS -> "Pusat Gym & Fitness"
            category == VenueCategory.RUNNING_PARK -> "Lintasan Lari & Olahraga"
            category == VenueCategory.BADMINTON_GOR -> "GOR & Sport Centre"
            category == VenueCategory.TENNIS_PADEL -> "Lapangan Tenis & Padel"
            else -> "Lapangan Olahraga"
        }
    }

    private fun resolveSportTypeLabel(
        category: VenueCategory,
        name: String,
        sportTag: String,
        leisureTag: String
    ): String {
        val lower = "${sportTag.lowercase(Locale.ROOT)} ${name.lowercase(Locale.ROOT)}"
        return when {
            "futsal" in lower -> "Futsal"
            "mini soccer" in lower || "minisoccer" in lower -> "Mini Soccer"
            "soccer" in lower || "football" in lower || "sepak bola" in lower -> "Sepak Bola"
            "badminton" in lower || "bulutangkis" in lower || "bulu tangkis" in lower -> "Badminton"
            "padel" in lower -> "Padel"
            "tennis" in lower || "tenis" in lower -> "Tenis"
            "basketball" in lower || "basket" in lower -> "Basket"
            "volleyball" in lower || "voli" in lower -> "Voli"
            "fitness" in lower || "gym" in lower || leisureTag == "fitness_centre" -> "Gym & Fitness"
            "running" in lower || "jogging" in lower || leisureTag == "track" -> "Lari & Jogging"
            "swimming" in lower || "renang" in lower || leisureTag == "swimming_pool" -> "Renang"
            else -> category.displayName
        }
    }

    private fun buildAddressFromTags(tags: Map<String, String>): String {
        val fullAddress = tags["addr:full"]?.trim()
        if (!fullAddress.isNullOrBlank()) return fullAddress

        val street = listOfNotNull(
            tags["addr:street"]?.trim()?.takeIf { it.isNotBlank() },
            tags["addr:housenumber"]?.trim()?.takeIf { it.isNotBlank() }?.let { "No. $it" }
        ).joinToString(" ")

        val areaParts = listOfNotNull(
            street.takeIf { it.isNotBlank() },
            tags["addr:suburb"]?.trim()?.takeIf { it.isNotBlank() }
                ?: tags["addr:village"]?.trim()?.takeIf { it.isNotBlank() },
            tags["addr:city"]?.trim()?.takeIf { it.isNotBlank() }
                ?: tags["addr:district"]?.trim()?.takeIf { it.isNotBlank() }
        )

        return if (areaParts.isNotEmpty()) {
            areaParts.joinToString(", ")
        } else {
            "Data alamat belum lengkap di OpenStreetMap"
        }
    }

    private fun formatOpeningHoursHint(rawOpeningHours: String?): String {
        val value = rawOpeningHours?.trim().orEmpty()
        if (value.isBlank()) return "Jam operasional mengikuti lokasi"
        return when {
            value.equals("24/7", ignoreCase = true) -> "Buka 24 Jam"
            else -> "Jam buka: $value"
        }
    }

    private fun buildFallbackRoute(
        originLat: Double,
        originLon: Double,
        destinationLat: Double,
        destinationLon: Double
    ): VenueRouteInfo {
        val distanceMeters = haversineDistanceMeters(
            originLat,
            originLon,
            destinationLat,
            destinationLon
        ).coerceAtLeast(10.0)
        val durationSeconds = estimateDurationSeconds(distanceMeters)

        return VenueRouteInfo(
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            routePoints = listOf(
                RoutePoint(latitude = originLat, longitude = originLon),
                RoutePoint(latitude = destinationLat, longitude = destinationLon)
            ),
            isFallbackStraightLine = true
        )
    }

    private fun computeDistanceMeters(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): Double {
        return runCatching {
            val result = FloatArray(1)
            Location.distanceBetween(startLat, startLon, endLat, endLon, result)
            result[0].toDouble()
        }.getOrElse {
            haversineDistanceMeters(startLat, startLon, endLat, endLon)
        }
    }

    private fun haversineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(max(0.0, 1.0 - a)))
        return earthRadiusMeters * c
    }

    private fun estimateDurationSeconds(distanceMeters: Double): Double {
        // Asumsi kecepatan rata-rata kendaraan perkotaan ~28 km/jam (~7.8 m/detik)
        return (distanceMeters / 7.8).coerceAtLeast(60.0)
    }

    private fun logWarn(message: String) {
        runCatching { Log.w(LOG_TAG, message) }
    }

    private data class CandidateVenue(
        val venue: SportVenue,
        val hasExplicitName: Boolean
    )

    private data class FirestoreFetchOutcome(
        val venues: List<AdminVenue>,
        val succeeded: Boolean
    )

    private data class PhotonKeywordResult(
        val keyword: String,
        val succeeded: Boolean,
        val features: List<PhotonFeature>
    )

    private data class PhotonFallbackOutcome(
        val venues: List<SportVenue>,
        val anyRequestSucceeded: Boolean
    )

    private data class NominatimSearchOutcome(
        val venues: List<SportVenue>,
        val succeeded: Boolean
    )

    companion object {
        private const val LOG_TAG = "AktivFitOverpass"
        private const val FIRESTORE_TIMEOUT_MS = 7_000L
        private const val FIRESTORE_MAX_RADIUS_METERS = 25_000.0
        private const val MIN_SEARCH_RADIUS_METERS = 3000
        private const val MAX_SEARCH_RADIUS_METERS = 5_000
        private const val PHOTON_MAX_RADIUS_METERS = 15_000.0
        private const val LIVE_SEARCH_MAX_RADIUS_METERS = 25_000.0
        private const val PHOTON_LIMIT_PER_KEYWORD = 15
        private const val NOMINATIM_LIMIT = 10
        private const val NOMINATIM_VIEWBOX_DELTA_LAT = 0.225
        private const val CROSS_SOURCE_DEDUP_NAME_RADIUS_METERS = 100.0
        private const val CROSS_SOURCE_DEDUP_STRICT_RADIUS_METERS = 30.0

        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
        )

        private val PHOTON_SPORT_KEYWORDS = listOf(
            "futsal",
            "lapangan",
            "stadion",
            "gor",
            "gym"
        )

        private val PHOTON_RELEVANT_NAME_HINTS = listOf(
            "futsal",
            "lapangan",
            "stadion",
            "stadium",
            "gor",
            "gym",
            "fitness",
            "badminton",
            "bulutangkis",
            "padel",
            "tenis",
            "tennis",
            "soccer",
            "sport",
            "arena",
            "gelanggang",
            "kolam renang"
        )

        private val EXCLUDED_PHOTON_KEYS = setOf(
            "highway",
            "railway",
            "boundary",
            "waterway",
            "place",
            "public_transport",
            "shop",
            "office"
        )

        private val EXCLUDED_NOMINATIM_CLASSES = setOf(
            "highway",
            "railway",
            "boundary",
            "waterway",
            "place"
        )

        const val EMPTY_AREA_FRIENDLY_MESSAGE =
            "Belum ada fasilitas olahraga terdata di area ini. Geser peta ke pusat kota terdekat lalu ketuk 'Telusuri area ini', atau cari langsung di Google Maps."

        private val VALID_SPORT_LEISURE_TAGS = setOf(
            "pitch",
            "sports_centre",
            "stadium",
            "fitness_centre",
            "track",
            "swimming_pool"
        )

        private val EXCLUDED_NON_SPORT_AMENITIES = setOf(
            "parking",
            "restaurant",
            "cafe",
            "fast_food",
            "fuel",
            "bank",
            "atm",
            "pharmacy",
            "clinic",
            "hospital",
            "place_of_worship",
            "school",
            "kindergarten",
            "college",
            "university",
            "bus_station",
            "toilets",
            "marketplace",
            "police",
            "post_office"
        )
    }
}

package com.example.aktivfit.data.repository

import android.location.Location
import com.example.aktivfit.data.remote.OsrmApiService
import com.example.aktivfit.data.remote.OverpassApiService
import com.example.aktivfit.data.remote.OverpassElement
import com.example.aktivfit.data.remote.OverpassResponse
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueRouteInfo
import com.example.aktivfit.domain.model.VenueSource
import com.example.aktivfit.domain.repository.VenueRepository
import com.example.aktivfit.domain.repository.VenueSearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Implementasi [VenueRepository] berbasis ekosistem 100% gratis:
 * - Overpass API (server utama `overpass-api.de` + mirror cadangan `overpass.kumi.systems`)
 *   untuk mencari lapangan & fasilitas olahraga nyata di Indonesia tanpa data fiktif.
 * - OSRM Routing API untuk menghitung jalur, jarak, dan estimasi waktu tempuh.
 */
class OsmVenueRepository(
    private val overpassApiService: OverpassApiService,
    private val osrmApiService: OsrmApiService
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

        val response = executeOverpassWithMirrorFallback(query)
            ?: return@withContext VenueSearchResult(
                venues = emptyList(),
                errorMessage = "Server OpenStreetMap sedang sibuk atau koneksi terbatas. Geser peta atau coba ketuk 'Telusuri area ini' kembali."
            )

        val mappedVenues = mapOverpassElementsToVenues(
            elements = response.elements.orEmpty(),
            distanceOriginLat = distanceOriginLat,
            distanceOriginLon = distanceOriginLon
        )

        if (mappedVenues.isNotEmpty()) {
            VenueSearchResult(
                venues = mappedVenues,
                infoMessage = null,
                errorMessage = null
            )
        } else {
            VenueSearchResult(
                venues = emptyList(),
                infoMessage = EMPTY_AREA_FRIENDLY_MESSAGE,
                errorMessage = null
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
     * Mencoba server Overpass utama terlebih dahulu; bila timeout/429/error,
     * otomatis mencoba server mirror cadangan `overpass.kumi.systems`.
     */
    private suspend fun executeOverpassWithMirrorFallback(query: String): OverpassResponse? {
        for (endpoint in OVERPASS_ENDPOINTS) {
            try {
                return overpassApiService.queryNearbySportVenues(
                    url = endpoint,
                    query = query
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Lanjut ke mirror cadangan berikutnya
            }
        }
        return null
    }

    private fun buildOverpassQuery(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): String {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lonStr = String.format(Locale.US, "%.6f", longitude)
        return """
            [out:json][timeout:20];
            (
              nwr(around:$radiusMeters,$latStr,$lonStr)["leisure"~"^(pitch|sports_centre|stadium|fitness_centre|track|swimming_pool)$"];
              nwr(around:$radiusMeters,$latStr,$lonStr)["sport"~"futsal|soccer|badminton|tennis|padel|fitness|running|basketball|volleyball",i];
              nwr(around:$radiusMeters,$latStr,$lonStr)["name"~"futsal|mini soccer|minisoccer|badminton|bulutangkis|gor |gym|fitness|stadion|lapangan|padel|tenis|sport center",i];
            );
            out center 60;
        """.trimIndent()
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
            val isSpatialDuplicate = uniqueVenues.any { existing ->
                val sameName = existing.name.equals(candidate.venue.name, ignoreCase = true)
                val veryClose = computeDistanceMeters(
                    existing.latitude,
                    existing.longitude,
                    candidate.venue.latitude,
                    candidate.venue.longitude
                ) < 30.0
                (sameName && veryClose) || (!candidate.hasExplicitName && veryClose)
            }
            if (!isSpatialDuplicate) {
                uniqueVenues.add(candidate.venue)
            }
        }

        return uniqueVenues.sortedBy { it.distanceMeters }
    }

    /**
     * Menyaring elemen OSM yang tidak relevan (mis. jalan raya biasa seperti "Jl. Stadion"
     * atau "Jl. Lapangan Bola", halte bus, tempat parkir, restoran, toko biasa) yang ikut
     * tertangkap oleh query berbasis tag `name`.
     */
    private fun isRelevantSportElement(tags: Map<String, String>): Boolean {
        val leisure = tags["leisure"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val sport = tags["sport"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val nameLower = tags["name"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val hasDirectSportTag = sport.isNotEmpty() || leisure in VALID_SPORT_LEISURE_TAGS

        // Tolak jalan raya, jalur kereta, batas wilayah, sungai, halte/transportasi umum
        if (tags.containsKey("highway") && !hasDirectSportTag) return false
        if (tags.containsKey("railway") || tags.containsKey("route") || tags.containsKey("boundary")) {
            return false
        }
        if ((tags.containsKey("public_transport") || tags.containsKey("waterway") || tags.containsKey("place")) &&
            !hasDirectSportTag
        ) {
            return false
        }

        // Tolak amenity/toko/kantor non-olahraga yang hanya kebetulan bernama "Lapangan ..." atau "GOR ..."
        val amenity = tags["amenity"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (!hasDirectSportTag && amenity in EXCLUDED_NON_SPORT_AMENITIES) return false
        if (!hasDirectSportTag && (tags.containsKey("shop") || tags.containsKey("office"))) {
            return false
        }

        // Tolak nama jalan/parkiran/upacara tanpa tag sport/leisure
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

    private data class CandidateVenue(
        val venue: SportVenue,
        val hasExplicitName: Boolean
    )

    companion object {
        private const val MIN_SEARCH_RADIUS_METERS = 3000
        private const val MAX_SEARCH_RADIUS_METERS = 10_000

        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )

        const val EMPTY_AREA_FRIENDLY_MESSAGE =
            "Belum ada fasilitas olahraga terdata di area ini. Geser peta ke area lain lalu ketuk 'Telusuri area ini'."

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

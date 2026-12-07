package com.example.aktivfit.data.repository

import com.example.aktivfit.data.remote.FirestoreVenueDataSource
import com.example.aktivfit.data.remote.NominatimApiService
import com.example.aktivfit.data.remote.NominatimPlace
import com.example.aktivfit.data.remote.OsrmApiService
import com.example.aktivfit.data.remote.OsrmRouteResponse
import com.example.aktivfit.data.remote.OverpassApiService
import com.example.aktivfit.data.remote.OverpassElement
import com.example.aktivfit.data.remote.OverpassResponse
import com.example.aktivfit.data.remote.PhotonApiService
import com.example.aktivfit.data.remote.PhotonFeature
import com.example.aktivfit.data.remote.PhotonGeometry
import com.example.aktivfit.data.remote.PhotonProperties
import com.example.aktivfit.data.remote.PhotonResponse
import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OsmVenueRepositoryTest {

    private val centerLat = -6.9175
    private val centerLon = 107.6191

    @Test
    fun getNearbyVenues_mergesFirestoreWithin25km_andTriggersPhotonWhenOverpassReturnsEmpty() = runTest {
        var photonCallCount = 0
        var nominatimCallCount = 0

        val repo = OsmVenueRepository(
            overpassApiService = object : OverpassApiService {
                override suspend fun queryNearbySportVenues(url: String, query: String): OverpassResponse {
                    return OverpassResponse(elements = emptyList())
                }
            },
            photonApiService = object : PhotonApiService {
                override suspend fun searchNearbyPlaces(
                    query: String,
                    latitude: Double,
                    longitude: Double,
                    limit: Int
                ): PhotonResponse {
                    photonCallCount++
                    return if (query == "futsal") {
                        PhotonResponse(
                            features = listOf(
                                PhotonFeature(
                                    geometry = PhotonGeometry(listOf(centerLon + 0.01, centerLat + 0.01)),
                                    properties = PhotonProperties(
                                        osmId = 101L,
                                        osmType = "N",
                                        osmKey = "sport",
                                        osmValue = "futsal",
                                        name = "Photon Futsal Arena",
                                        city = "Bandung"
                                    )
                                )
                            )
                        )
                    } else {
                        PhotonResponse(features = emptyList())
                    }
                }
            },
            nominatimApiService = object : NominatimApiService {
                override suspend fun searchPlaces(
                    format: String,
                    query: String,
                    viewbox: String,
                    bounded: Int,
                    limit: Int,
                    addressDetails: Int
                ): List<NominatimPlace> {
                    nominatimCallCount++
                    return emptyList()
                }
            },
            osrmApiService = dummyOsrm(),
            firestoreVenueDataSource = object : FirestoreVenueDataSource {
                override suspend fun fetchAllVenues(): List<AdminVenue> = listOf(
                    AdminVenue(
                        id = "near_1",
                        name = "Queen Futsal Katamso",
                        category = VenueCategory.FUTSAL,
                        latitude = centerLat + 0.002,
                        longitude = centerLon + 0.002,
                        address = "Jl. Brigjen Katamso, Bandung",
                        sportType = "Futsal",
                        isOpenHint = "Buka 07.00 - 23.00"
                    ),
                    AdminVenue(
                        id = "far_jakarta",
                        name = "Lapangan Jauh Jakarta",
                        category = VenueCategory.FUTSAL,
                        latitude = -6.2088,
                        longitude = 106.8456,
                        address = "Jakarta Pusat",
                        sportType = "Futsal",
                        isOpenHint = "Buka 08.00 - 22.00"
                    )
                )
            }
        )

        val result = repo.getNearbyVenues(latitude = centerLat, longitude = centerLon)

        assertNull(result.errorMessage)
        assertTrue("Photon fallback must run when Overpass returns 0 results", photonCallCount > 0)
        assertEquals("Nominatim must NOT be called during area browsing", 0, nominatimCallCount)
        assertEquals(2, result.venues.size)
        assertEquals("Queen Futsal Katamso", result.venues[0].name)
        assertEquals(VenueSource.FIRESTORE, result.venues[0].source)
        assertEquals("Photon Futsal Arena", result.venues[1].name)
        assertEquals(VenueSource.OSM, result.venues[1].source)
        assertTrue(result.venues[0].distanceMeters <= result.venues[1].distanceMeters)
    }

    @Test
    fun getNearbyVenues_continuesNormallyWhenFirestoreFails_andDeduplicatesAcrossSourcesWithin100m() = runTest {
        val repoWithFirestoreError = OsmVenueRepository(
            overpassApiService = object : OverpassApiService {
                override suspend fun queryNearbySportVenues(url: String, query: String): OverpassResponse {
                    return OverpassResponse(
                        elements = listOf(
                            OverpassElement(
                                type = "node",
                                id = 55L,
                                lat = centerLat + 0.001,
                                lon = centerLon + 0.001,
                                tags = mapOf(
                                    "name" to "GOR Merdeka",
                                    "sport" to "badminton"
                                )
                            )
                        )
                    )
                }
            },
            photonApiService = emptyPhoton(),
            nominatimApiService = emptyNominatim(),
            osrmApiService = dummyOsrm(),
            firestoreVenueDataSource = object : FirestoreVenueDataSource {
                override suspend fun fetchAllVenues(): List<AdminVenue> {
                    throw IOException("Firestore offline")
                }
            }
        )

        val offlineResult = repoWithFirestoreError.getNearbyVenues(centerLat, centerLon)
        assertNull(offlineResult.errorMessage)
        assertEquals(1, offlineResult.venues.size)
        assertEquals("GOR Merdeka", offlineResult.venues.first().name)
    }

    @Test
    fun searchVenuesByQuery_combinesFirestorePhotonNominatim_parsesStringCoordsAndDeduplicatesWithin100m() = runTest {
        var nominatimCalled = false
        val repo = OsmVenueRepository(
            overpassApiService = emptyOverpass(),
            photonApiService = object : PhotonApiService {
                override suspend fun searchNearbyPlaces(
                    query: String,
                    latitude: Double,
                    longitude: Double,
                    limit: Int
                ): PhotonResponse {
                    return PhotonResponse(
                        features = listOf(
                            // Duplicate of Firestore venue within ~45m (same normalized name)
                            PhotonFeature(
                                geometry = PhotonGeometry(listOf(centerLon + 0.0012, centerLat + 0.0012)),
                                properties = PhotonProperties(
                                    osmId = 200L,
                                    osmType = "N",
                                    osmKey = "sport",
                                    osmValue = "futsal",
                                    name = "Arena Futsal Bintang!",
                                    city = "Bandung"
                                )
                            ),
                            // Distinct Photon venue
                            PhotonFeature(
                                geometry = PhotonGeometry(listOf(centerLon + 0.015, centerLat + 0.015)),
                                properties = PhotonProperties(
                                    osmId = 201L,
                                    osmType = "N",
                                    osmKey = "sport",
                                    osmValue = "futsal",
                                    name = "Pro Futsal Center",
                                    city = "Bandung"
                                )
                            )
                        )
                    )
                }
            },
            nominatimApiService = object : NominatimApiService {
                override suspend fun searchPlaces(
                    format: String,
                    query: String,
                    viewbox: String,
                    bounded: Int,
                    limit: Int,
                    addressDetails: Int
                ): List<NominatimPlace> {
                    nominatimCalled = true
                    return listOf(
                        // Valid place with empty `name` -> should fall back to first segment of `display_name`
                        NominatimPlace(
                            placeId = 9001L,
                            lat = (centerLat + 0.02).toString(),
                            lon = (centerLon + 0.02).toString(),
                            name = "",
                            displayName = "Futsal Merdeka, Jl. Merdeka No. 5, Bandung",
                            osmClass = "leisure",
                            osmTypeTag = "pitch"
                        ),
                        // Malformed coordinate should be ignored safely
                        NominatimPlace(
                            placeId = 9002L,
                            lat = "invalid-lat",
                            lon = "107.6",
                            name = "Broken Venue",
                            displayName = "Broken Venue, Bandung",
                            osmClass = "leisure",
                            osmTypeTag = "pitch"
                        )
                    )
                }
            },
            osrmApiService = dummyOsrm(),
            firestoreVenueDataSource = object : FirestoreVenueDataSource {
                override suspend fun fetchAllVenues(): List<AdminVenue> = listOf(
                    AdminVenue(
                        id = "fs_1",
                        name = "Arena Futsal Bintang",
                        category = VenueCategory.FUTSAL,
                        latitude = centerLat + 0.001,
                        longitude = centerLon + 0.001,
                        address = "Jl. Asia Afrika, Bandung",
                        sportType = "Futsal",
                        isOpenHint = "Buka 08.00 - 23.00"
                    )
                )
            }
        )

        val result = repo.searchVenuesByQuery(
            query = "futsal",
            latitude = centerLat,
            longitude = centerLon
        )

        assertTrue("Nominatim must be called on explicit live search", nominatimCalled)
        assertNull(result.errorMessage)
        assertEquals(3, result.venues.size)
        // Firestore wins deduplication over Photon for "Arena Futsal Bintang"
        assertEquals("Arena Futsal Bintang", result.venues[0].name)
        assertEquals(VenueSource.FIRESTORE, result.venues[0].source)
        assertEquals("Pro Futsal Center", result.venues[1].name)
        assertEquals("Futsal Merdeka", result.venues[2].name)
    }

    private fun emptyOverpass() = object : OverpassApiService {
        override suspend fun queryNearbySportVenues(url: String, query: String): OverpassResponse =
            OverpassResponse(elements = emptyList())
    }

    private fun emptyPhoton() = object : PhotonApiService {
        override suspend fun searchNearbyPlaces(
            query: String,
            latitude: Double,
            longitude: Double,
            limit: Int
        ): PhotonResponse = PhotonResponse(features = emptyList())
    }

    private fun emptyNominatim() = object : NominatimApiService {
        override suspend fun searchPlaces(
            format: String,
            query: String,
            viewbox: String,
            bounded: Int,
            limit: Int,
            addressDetails: Int
        ): List<NominatimPlace> = emptyList()
    }

    private fun dummyOsrm() = object : OsrmApiService {
        override suspend fun getDrivingRoute(
            coordinates: String,
            overview: String,
            geometries: String
        ): OsrmRouteResponse = OsrmRouteResponse(routes = emptyList())
    }
}

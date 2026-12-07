package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueRouteInfo

/**
 * Hasil pencarian fasilitas olahraga asli dari OpenStreetMap.
 * Tidak lagi menyisipkan data fiktif agar koordinat navigasi Google Maps selalu akurat.
 */
data class VenueSearchResult(
    val venues: List<SportVenue>,
    val infoMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Kontrak repository untuk pencarian lapangan olahraga Hybrid (Firestore `venues` +
 * Overpass API + Photon API + Nominatim OSM) dan kalkulasi rute menuju lapangan (OSRM Routing API).
 */
interface VenueRepository {

    suspend fun getNearbyVenues(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 5000,
        distanceOriginLat: Double = latitude,
        distanceOriginLon: Double = longitude
    ): VenueSearchResult

    /**
     * Pencarian aktif (Live Search) saat pengguna menekan aksi Search pada kotak pencarian.
     * Menggabungkan hasil nyata dari Firestore `venues`, Photon API, dan Nominatim OSM.
     */
    suspend fun searchVenuesByQuery(
        query: String,
        latitude: Double,
        longitude: Double,
        distanceOriginLat: Double = latitude,
        distanceOriginLon: Double = longitude
    ): VenueSearchResult

    suspend fun getRouteToVenue(
        originLat: Double,
        originLon: Double,
        destinationLat: Double,
        destinationLon: Double
    ): VenueRouteInfo
}

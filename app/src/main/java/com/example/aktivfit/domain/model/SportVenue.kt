package com.example.aktivfit.domain.model

/**
 * Sumber data lapangan olahraga nyata:
 * - [FIRESTORE]: Data terverifikasi yang dikelola Admin di Cloud Firestore (`venues`).
 * - [OSM]: Data komunitas OpenStreetMap (Overpass / Photon / Nominatim).
 */
enum class VenueSource(val label: String) {
    FIRESTORE("Terverifikasi AktivFit"),
    OSM("OpenStreetMap")
}

/**
 * Model domain lapangan & fasilitas olahraga terdekat di sekitar lokasi pengguna.
 */
data class SportVenue(
    val id: String,
    val name: String,
    val category: VenueCategory,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val sportType: String,
    val distanceMeters: Double,
    val isOpenHint: String,
    val source: VenueSource = VenueSource.OSM
)

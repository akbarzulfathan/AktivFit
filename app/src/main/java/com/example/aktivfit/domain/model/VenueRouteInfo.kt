package com.example.aktivfit.domain.model

/**
 * Informasi rute dari posisi pengguna menuju lapangan olahraga yang dipilih.
 * Jika layanan OSRM tidak terjangkau, sistem menyediakan fallback garis lurus 2 titik
 * dengan estimasi jarak Haversine & waktu tempuh.
 */
data class VenueRouteInfo(
    val distanceMeters: Double,
    val durationSeconds: Double,
    val routePoints: List<RoutePoint>,
    val isFallbackStraightLine: Boolean
)

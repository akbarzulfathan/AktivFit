package com.example.aktivfit.domain.model

/**
 * Titik koordinat GPS tunggal pada rute pelacakan olahraga outdoor.
 */
data class RoutePoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L
)

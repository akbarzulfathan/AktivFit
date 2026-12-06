package com.example.aktivfit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource

/**
 * Entitas Room tabel `workouts` untuk menyimpan riwayat sesi latihan secara offline-first.
 */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val sportName: String,
    val isOutdoor: Boolean,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val avgPaceSecPerKm: Int,
    val caloriesBurned: Int,
    val avgHeartRate: Int?,
    val routePoints: List<RoutePoint>,
    val source: String,
    val startedAt: Long,
    val finishedAt: Long,
    val isSyncedToCloud: Boolean
)

fun WorkoutEntity.toDomain(): WorkoutSession = WorkoutSession(
    id = id,
    userId = userId,
    sportName = sportName,
    isOutdoor = isOutdoor,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    avgPaceSecPerKm = avgPaceSecPerKm,
    caloriesBurned = caloriesBurned,
    avgHeartRate = avgHeartRate,
    routePoints = routePoints,
    source = WorkoutSource.fromName(source),
    startedAt = startedAt,
    finishedAt = finishedAt,
    isSyncedToCloud = isSyncedToCloud
)

fun WorkoutSession.toEntity(): WorkoutEntity = WorkoutEntity(
    id = id,
    userId = userId,
    sportName = sportName,
    isOutdoor = isOutdoor,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    avgPaceSecPerKm = avgPaceSecPerKm,
    caloriesBurned = caloriesBurned,
    avgHeartRate = avgHeartRate,
    routePoints = routePoints,
    source = source.name,
    startedAt = startedAt,
    finishedAt = finishedAt,
    isSyncedToCloud = isSyncedToCloud
)

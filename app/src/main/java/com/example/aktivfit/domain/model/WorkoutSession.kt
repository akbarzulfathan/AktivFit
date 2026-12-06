package com.example.aktivfit.domain.model

/**
 * Sumber pencatatan sesi latihan untuk mendukung pelacakan GPS, timer indoor,
 * pemindaian OCR smartwatch, maupun input manual.
 */
enum class WorkoutSource {
    GPS_TRACKING,
    INDOOR_TIMER,
    OCR_SCAN,
    MANUAL;

    companion object {
        fun fromName(raw: String?): WorkoutSource {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: GPS_TRACKING
        }
    }
}

/**
 * Model domain satu sesi latihan lengkap yang disimpan di Room dan disinkronkan ke Firestore.
 */
data class WorkoutSession(
    val id: String = "",
    val userId: String = "",
    val sportName: String = "",
    val isOutdoor: Boolean = true,
    val durationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val avgPaceSecPerKm: Int = 0,
    val caloriesBurned: Int = 0,
    val avgHeartRate: Int? = null,
    val routePoints: List<RoutePoint> = emptyList(),
    val source: WorkoutSource = WorkoutSource.GPS_TRACKING,
    val startedAt: Long = 0L,
    val finishedAt: Long = 0L,
    val isSyncedToCloud: Boolean = false
)

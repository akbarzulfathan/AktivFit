package com.example.aktivfit.domain.model

import androidx.compose.runtime.Immutable

/**
 * Representasi satu sesi harian/mingguan di dalam sebuah [CoachingProgram].
 */
@Immutable
data class CoachingSession(
    val id: String,
    val programId: String,
    val dayNumber: Int,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val isCompleted: Boolean = false
)

/**
 * Model domain program latihan terstruktur (coaching) harian/mingguan.
 */
@Immutable
data class CoachingProgram(
    val id: String,
    val title: String,
    val subtitle: String,
    val sportCategory: String,
    val difficulty: String,
    val durationLabel: String,
    val sessions: List<CoachingSession>
) {
    val totalSessionsCount: Int
        get() = sessions.size

    val completedSessionsCount: Int
        get() = sessions.count { it.isCompleted }

    val progressFraction: Float
        get() = if (sessions.isEmpty()) {
            0f
        } else {
            completedSessionsCount.toFloat() / sessions.size.toFloat()
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

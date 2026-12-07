package com.example.aktivfit.domain.analytics

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Filter rentang periode untuk halaman Riwayat & Analitik Olahraga.
 */
enum class AnalyticsPeriodFilter(val label: String) {
    LAST_7_DAYS("7 Hari"),
    LAST_30_DAYS("30 Hari"),
    ALL("Semua")
}

/**
 * Filter sumber pencatatan latihan pada halaman Riwayat & Analitik.
 */
enum class WorkoutSourceFilter(val label: String) {
    ALL("Semua"),
    GPS("GPS"),
    INDOOR("Indoor"),
    OCR("OCR");

    fun matches(source: WorkoutSource): Boolean = when (this) {
        ALL -> true
        GPS -> source == WorkoutSource.GPS_TRACKING
        INDOOR -> source == WorkoutSource.INDOOR_TIMER
        OCR -> source == WorkoutSource.OCR_SCAN
    }
}

/**
 * Ringkasan metrik teragregasi berdasarkan periode dan/atau sumber latihan.
 */
@Immutable
data class PeriodMetricsSummary(
    val totalSessions: Int = 0,
    val totalCalories: Int = 0,
    val totalDurationSeconds: Long = 0L,
    val totalDistanceMeters: Double = 0.0,
    val averageDurationSeconds: Long = 0L
)

/**
 * Titik data tren harian untuk grafik 7 hari terakhir (label Bahasa Indonesia `Sen`–`Min`).
 */
@Immutable
data class DailyTrendPoint(
    val date: LocalDate,
    val dayLabel: String,
    val totalCalories: Int,
    val totalDurationSeconds: Long,
    val sessionCount: Int
)

/**
 * Proporsi distribusi jenis olahraga untuk kartu distribusi analitik.
 */
@Immutable
data class SportDistributionItem(
    val sportName: String,
    val sessionCount: Int,
    val percentage: Float,
    val totalCalories: Int
)

/**
 * Ringkasan aktivitas khusus hari ini untuk Dashboard (`HomeScreen`).
 */
@Immutable
data class TodayWorkoutSummary(
    val sessionCount: Int = 0,
    val totalCalories: Int = 0,
    val totalDurationSeconds: Long = 0L,
    val totalDistanceMeters: Double = 0.0,
    val latestAvgHeartRate: Int? = null
)

/**
 * Utilitas Kotlin murni untuk menghitung seluruh analitik riwayat latihan:
 * - Filter periode (`7 Hari`, `30 Hari`, `Semua`) & filter sumber (`Semua`, `GPS`, `Indoor`, `OCR`)
 * - Ringkasan metrik periode (sesi, kalori, durasi, jarak, rata-rata durasi)
 * - Data grafik tren 7 hari terakhir (label hari Bahasa Indonesia `Sen`–`Min`)
 * - Distribusi jenis olahraga (jumlah sesi, proporsi persentase, total kalori)
 * - Perhitungan Streak Harian dan ringkasan khusus Hari Ini
 *
 * Seluruh fungsi menerima `nowMillis` dan `zoneId` (default waktu saat ini & zona lokal)
 * agar perhitungan selalu konsisten dan 100% deterministik saat diuji dengan unit test.
 */
object WorkoutAnalyticsCalculator {

    private val indonesiaLocale = Locale("in", "ID")

    /**
     * Memfilter daftar sesi latihan berdasarkan [period] dan [sourceFilter],
     * lalu mengurutkan dari sesi terbaru (`startedAt DESC`).
     */
    fun filterWorkouts(
        workouts: List<WorkoutSession>,
        period: AnalyticsPeriodFilter = AnalyticsPeriodFilter.ALL,
        sourceFilter: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WorkoutSession> {
        val today = toLocalDate(nowMillis, zoneId)
        val startDate: LocalDate? = when (period) {
            AnalyticsPeriodFilter.LAST_7_DAYS -> today.minusDays(6L)
            AnalyticsPeriodFilter.LAST_30_DAYS -> today.minusDays(29L)
            AnalyticsPeriodFilter.ALL -> null
        }

        return workouts
            .asSequence()
            .filter { sourceFilter.matches(it.source) }
            .filter { session ->
                if (startDate == null) {
                    true
                } else {
                    val sessionDate = sessionDate(session, zoneId)
                    sessionDate != null && !sessionDate.isBefore(startDate) && !sessionDate.isAfter(today)
                }
            }
            .sortedByDescending { effectiveTimestamp(it) }
            .toList()
    }

    /**
     * Menghitung ringkasan metrik berdasarkan filter [period] dan [sourceFilter].
     */
    fun calculatePeriodSummary(
        workouts: List<WorkoutSession>,
        period: AnalyticsPeriodFilter = AnalyticsPeriodFilter.ALL,
        sourceFilter: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodMetricsSummary {
        val filtered = filterWorkouts(
            workouts = workouts,
            period = period,
            sourceFilter = sourceFilter,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        return summarizeFilteredWorkouts(filtered)
    }

    /**
     * Menghitung ringkasan metrik dari daftar sesi yang sudah terfilter.
     */
    fun summarizeFilteredWorkouts(filteredWorkouts: List<WorkoutSession>): PeriodMetricsSummary {
        if (filteredWorkouts.isEmpty()) return PeriodMetricsSummary()

        val totalSessions = filteredWorkouts.size
        val totalCalories = filteredWorkouts.sumOf { it.caloriesBurned.coerceAtLeast(0) }
        val totalDurationSeconds = filteredWorkouts.sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val totalDistanceMeters = filteredWorkouts.sumOf { it.distanceMeters.coerceAtLeast(0.0) }
        val averageDurationSeconds = totalDurationSeconds / totalSessions

        return PeriodMetricsSummary(
            totalSessions = totalSessions,
            totalCalories = totalCalories,
            totalDurationSeconds = totalDurationSeconds,
            totalDistanceMeters = totalDistanceMeters,
            averageDurationSeconds = averageDurationSeconds
        )
    }

    /**
     * Menghasilkan tepat 7 titik tren harian untuk 7 hari terakhir (dari H-6 sampai hari ini)
     * dengan label hari Bahasa Indonesia (`Sen`–`Min`), total kalori, dan total durasi harian.
     */
    fun calculateLast7DaysTrend(
        workouts: List<WorkoutSession>,
        sourceFilter: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DailyTrendPoint> {
        val today = toLocalDate(nowMillis, zoneId)
        val startDate = today.minusDays(6L)

        val groupedByDate = workouts
            .asSequence()
            .filter { sourceFilter.matches(it.source) }
            .mapNotNull { session ->
                val date = sessionDate(session, zoneId) ?: return@mapNotNull null
                if (date.isBefore(startDate) || date.isAfter(today)) return@mapNotNull null
                date to session
            }
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            )

        return (0L..6L).map { offset ->
            val date = startDate.plusDays(offset)
            val sessionsOnDate = groupedByDate[date].orEmpty()
            DailyTrendPoint(
                date = date,
                dayLabel = indonesianShortDayLabel(date.dayOfWeek),
                totalCalories = sessionsOnDate.sumOf { it.caloriesBurned.coerceAtLeast(0) },
                totalDurationSeconds = sessionsOnDate.sumOf { it.durationSeconds.coerceAtLeast(0L) },
                sessionCount = sessionsOnDate.size
            )
        }
    }

    /**
     * Menghitung distribusi jenis olahraga (nama olahraga, jumlah sesi, persentase proporsi,
     * dan total kalori) diurutkan dari frekuensi sesi terbanyak lalu kalori tertinggi.
     */
    fun calculateSportDistribution(
        workouts: List<WorkoutSession>,
        maxItems: Int = 5
    ): List<SportDistributionItem> {
        if (workouts.isEmpty() || maxItems <= 0) return emptyList()

        val totalSessions = workouts.size
        val grouped = workouts.groupBy { session ->
            session.sportName.trim().ifBlank { "Olahraga" }.lowercase(indonesiaLocale)
        }

        return grouped.values
            .map { group ->
                val displayName = group
                    .map { it.sportName.trim() }
                    .firstOrNull { it.isNotBlank() }
                    ?: "Olahraga"
                val count = group.size
                val calories = group.sumOf { it.caloriesBurned.coerceAtLeast(0) }
                SportDistributionItem(
                    sportName = displayName,
                    sessionCount = count,
                    percentage = count.toFloat() / totalSessions.toFloat(),
                    totalCalories = calories
                )
            }
            .sortedWith(
                compareByDescending<SportDistributionItem> { it.sessionCount }
                    .thenByDescending { it.totalCalories }
                    .thenBy { it.sportName.lowercase(indonesiaLocale) }
            )
            .take(maxItems)
    }

    /**
     * Menghitung **Streak Harian** (jumlah hari kalender berturut-turut pengguna berolahraga
     * hingga hari ini, atau hingga kemarin apabila hari ini belum berolahraga).
     */
    fun calculateDailyStreak(
        workouts: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (workouts.isEmpty()) return 0

        val today = toLocalDate(nowMillis, zoneId)
        val activeDates = workouts
            .mapNotNull { sessionDate(it, zoneId) }
            .filterNot { it.isAfter(today) }
            .toSet()

        if (activeDates.isEmpty()) return 0

        val anchorDate = when {
            today in activeDates -> today
            today.minusDays(1L) in activeDates -> today.minusDays(1L)
            else -> return 0
        }

        var streak = 0
        var cursor = anchorDate
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1L)
        }
        return streak
    }

    /**
     * Menghitung ringkasan khusus **Hari Ini** untuk Dashboard (`HomeScreen`).
     */
    fun calculateTodaySummary(
        workouts: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TodayWorkoutSummary {
        val today = toLocalDate(nowMillis, zoneId)
        val todayWorkouts = workouts
            .filter { sessionDate(it, zoneId) == today }
            .sortedByDescending { effectiveTimestamp(it) }

        if (todayWorkouts.isEmpty()) return TodayWorkoutSummary()

        return TodayWorkoutSummary(
            sessionCount = todayWorkouts.size,
            totalCalories = todayWorkouts.sumOf { it.caloriesBurned.coerceAtLeast(0) },
            totalDurationSeconds = todayWorkouts.sumOf { it.durationSeconds.coerceAtLeast(0L) },
            totalDistanceMeters = todayWorkouts.sumOf { it.distanceMeters.coerceAtLeast(0.0) },
            latestAvgHeartRate = todayWorkouts.firstNotNullOfOrNull { hr ->
                hr.avgHeartRate?.takeIf { it > 0 }
            }
        )
    }

    /**
     * Label singkat hari Bahasa Indonesia (`Sen`–`Min`).
     */
    fun indonesianShortDayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Min"
    }

    private fun effectiveTimestamp(session: WorkoutSession): Long {
        return when {
            session.startedAt > 0L -> session.startedAt
            session.finishedAt > 0L -> session.finishedAt
            else -> 0L
        }
    }

    private fun sessionDate(session: WorkoutSession, zoneId: ZoneId): LocalDate? {
        val timestamp = effectiveTimestamp(session)
        if (timestamp <= 0L) return null
        return toLocalDate(timestamp, zoneId)
    }

    private fun toLocalDate(epochMillis: Long, zoneId: ZoneId): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
    }
}

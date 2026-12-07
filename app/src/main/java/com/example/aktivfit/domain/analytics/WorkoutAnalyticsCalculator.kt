package com.example.aktivfit.domain.analytics

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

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
 * Periode laporan untuk fitur Unduh Laporan Riwayat (PDF & CSV).
 */
enum class ReportPeriod(
    val label: String,
    val subtitle: String
) {
    WEEKLY("Mingguan", "7 hari terakhir"),
    MONTHLY("Bulanan", "Bulan berjalan"),
    YEARLY("Tahunan", "Tahun berjalan")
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
 * Titik agregasi aktivitas bulanan untuk grafik perbandingan 6 atau 12 bulan terakhir.
 */
@Immutable
data class MonthlyActivityPoint(
    val year: Int,
    val month: Int,
    val yearMonthLabel: String,
    val fullMonthLabel: String,
    val sessionCount: Int = 0,
    val totalCalories: Int = 0,
    val totalDurationSeconds: Long = 0L,
    val totalDistanceMeters: Double = 0.0
)

/**
 * Ringkasan perbandingan langsung antara bulan berjalan dan bulan sebelumnya.
 * Nilai delta bernilai `0` saat kedua bulan nol, dan `null` saat bulan lalu `0`
 * sedangkan bulan berjalan `> 0` (ditampilkan sebagai tren baru tanpa pembagian nol).
 */
@Immutable
data class MonthlyComparisonSummary(
    val currentMonth: MonthlyActivityPoint,
    val previousMonth: MonthlyActivityPoint,
    val caloriesDeltaPercent: Int?,
    val durationDeltaPercent: Int?,
    val distanceDeltaPercent: Int?,
    val sessionsDeltaPercent: Int?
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
 * - Agregasi & perbandingan bulanan (6 Bulan / 12 Bulan terakhir & Bulan Ini vs Bulan Lalu)
 * - Filter periode laporan ekspor (Mingguan, Bulanan, Tahunan)
 * - Distribusi jenis olahraga (jumlah sesi, proporsi persentase, total kalori)
 * - Perhitungan Streak Harian dan ringkasan khusus Hari Ini
 *
 * Seluruh fungsi menerima `nowMillis` dan `zoneId` / `timeZone` secara eksplisit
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
     * Memfilter daftar sesi latihan untuk periode laporan unduhan:
     * - [ReportPeriod.WEEKLY]: 7 hari terakhir (`today - 6 hari` s.d. `today`)
     * - [ReportPeriod.MONTHLY]: bulan berjalan (`tanggal 1 bulan ini` s.d. `today`)
     * - [ReportPeriod.YEARLY]: tahun berjalan (`1 Januari tahun ini` s.d. `today`)
     */
    fun filterWorkoutsForReport(
        workouts: List<WorkoutSession>,
        reportPeriod: ReportPeriod,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<WorkoutSession> {
        val zoneId = timeZone.toZoneId()
        val today = toLocalDate(nowMillis, zoneId)
        val startDate = when (reportPeriod) {
            ReportPeriod.WEEKLY -> today.minusDays(6L)
            ReportPeriod.MONTHLY -> YearMonth.from(today).atDay(1)
            ReportPeriod.YEARLY -> LocalDate.of(today.year, 1, 1)
        }

        return workouts
            .asSequence()
            .filter { session ->
                val date = sessionDate(session, zoneId)
                date != null && !date.isBefore(startDate) && !date.isAfter(today)
            }
            .sortedByDescending { effectiveTimestamp(it) }
            .toList()
    }

    /**
     * Menghasilkan label rentang tanggal ramah Bahasa Indonesia untuk pratinjau & header laporan.
     */
    fun formatReportPeriodRangeLabel(
        reportPeriod: ReportPeriod,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val zoneId = timeZone.toZoneId()
        val today = toLocalDate(nowMillis, zoneId)
        return when (reportPeriod) {
            ReportPeriod.WEEKLY -> {
                val start = today.minusDays(6L)
                if (start.monthValue == today.monthValue && start.year == today.year) {
                    "${start.dayOfMonth} – ${today.dayOfMonth} ${indonesianShortMonthLabel(today.monthValue)} ${today.year}"
                } else if (start.year == today.year) {
                    "${start.dayOfMonth} ${indonesianShortMonthLabel(start.monthValue)} – ${today.dayOfMonth} ${indonesianShortMonthLabel(today.monthValue)} ${today.year}"
                } else {
                    "${start.dayOfMonth} ${indonesianShortMonthLabel(start.monthValue)} ${start.year} – ${today.dayOfMonth} ${indonesianShortMonthLabel(today.monthValue)} ${today.year}"
                }
            }

            ReportPeriod.MONTHLY -> {
                "${indonesianFullMonthLabel(today.monthValue)} ${today.year}"
            }

            ReportPeriod.YEARLY -> {
                "Tahun ${today.year} (Jan – ${indonesianShortMonthLabel(today.monthValue)} ${today.year})"
            }
        }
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
     * Menghitung agregasi aktivitas bulanan untuk [monthsCount] bulan terakhir (mis. 6 atau 12 bulan)
     * berakhir pada bulan dari [nowMillis] menggunakan `YearMonth.minusMonths(...)` yang aman
     * melewati pergantian tahun.
     */
    fun calculateMonthlyTrend(
        workouts: List<WorkoutSession>,
        monthsCount: Int = 6,
        sourceFilter: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<MonthlyActivityPoint> {
        val safeMonthsCount = monthsCount.coerceAtLeast(1)
        val zoneId = timeZone.toZoneId()
        val today = toLocalDate(nowMillis, zoneId)
        val currentYearMonth = YearMonth.from(today)
        val startYearMonth = currentYearMonth.minusMonths((safeMonthsCount - 1).toLong())

        val groupedByMonth = workouts
            .asSequence()
            .filter { sourceFilter.matches(it.source) }
            .mapNotNull { session ->
                val date = sessionDate(session, zoneId) ?: return@mapNotNull null
                if (date.isAfter(today)) return@mapNotNull null
                val ym = YearMonth.from(date)
                if (ym.isBefore(startYearMonth) || ym.isAfter(currentYearMonth)) return@mapNotNull null
                ym to session
            }
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            )

        return (0 until safeMonthsCount).map { idx ->
            val ym = startYearMonth.plusMonths(idx.toLong())
            val sessionsInMonth = groupedByMonth[ym].orEmpty()
            MonthlyActivityPoint(
                year = ym.year,
                month = ym.monthValue,
                yearMonthLabel = indonesianShortMonthLabel(ym.monthValue),
                fullMonthLabel = "${indonesianFullMonthLabel(ym.monthValue)} ${ym.year}",
                sessionCount = sessionsInMonth.size,
                totalCalories = sessionsInMonth.sumOf { it.caloriesBurned.coerceAtLeast(0) },
                totalDurationSeconds = sessionsInMonth.sumOf { it.durationSeconds.coerceAtLeast(0L) },
                totalDistanceMeters = sessionsInMonth.sumOf { it.distanceMeters.coerceAtLeast(0.0) }
            )
        }
    }

    /**
     * Menghitung agregasi bulanan untuk tahun kalender berjalan (Januari s.d. bulan berjalan
     * dari [nowMillis]), digunakan khusus pada rekap tabel bulanan Laporan Tahunan PDF.
     */
    fun calculateCalendarYearMonthlyBreakdown(
        workouts: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<MonthlyActivityPoint> {
        val zoneId = timeZone.toZoneId()
        val today = toLocalDate(nowMillis, zoneId)
        return calculateMonthlyTrend(
            workouts = workouts,
            monthsCount = today.monthValue,
            sourceFilter = WorkoutSourceFilter.ALL,
            nowMillis = nowMillis,
            timeZone = timeZone
        )
    }

    /**
     * Menghitung perbandingan langsung antara **Bulan Ini** dan **Bulan Lalu** beserta
     * persentase delta masing-masing metrik secara aman tanpa risiko pembagian nol.
     */
    fun calculateMonthlyComparison(
        workouts: List<WorkoutSession>,
        sourceFilter: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlyComparisonSummary {
        val twoMonths = calculateMonthlyTrend(
            workouts = workouts,
            monthsCount = 2,
            sourceFilter = sourceFilter,
            nowMillis = nowMillis,
            timeZone = timeZone
        )
        val previousMonth = twoMonths[0]
        val currentMonth = twoMonths[1]

        return MonthlyComparisonSummary(
            currentMonth = currentMonth,
            previousMonth = previousMonth,
            caloriesDeltaPercent = calculateDeltaPercent(
                current = currentMonth.totalCalories.toDouble(),
                previous = previousMonth.totalCalories.toDouble()
            ),
            durationDeltaPercent = calculateDeltaPercent(
                current = currentMonth.totalDurationSeconds.toDouble(),
                previous = previousMonth.totalDurationSeconds.toDouble()
            ),
            distanceDeltaPercent = calculateDeltaPercent(
                current = currentMonth.totalDistanceMeters,
                previous = previousMonth.totalDistanceMeters
            ),
            sessionsDeltaPercent = calculateDeltaPercent(
                current = currentMonth.sessionCount.toDouble(),
                previous = previousMonth.sessionCount.toDouble()
            )
        )
    }

    /**
     * Menghitung persentase perubahan secara aman terhadap nilai sebelumnya `0`:
     * - Keduanya `<= 0` -> `0` (netral 0%)
     * - Sebelumnya `<= 0` dan saat ini `> 0` -> `null` (menandakan metrik baru, tanpa bagi nol)
     * - Sebelumnya `> 0` -> pembulatan terdekat dari `((current - previous) / previous) * 100`
     */
    internal fun calculateDeltaPercent(current: Double, previous: Double): Int? {
        if (previous <= 0.0) {
            return if (current <= 0.0) 0 else null
        }
        return (((current - previous) / previous) * 100.0).roundToInt()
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

    /**
     * Label singkat bulan Bahasa Indonesia (`Jan`–`Des`).
     */
    fun indonesianShortMonthLabel(month: Int): String = when (month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Apr"
        5 -> "Mei"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Agu"
        9 -> "Sep"
        10 -> "Okt"
        11 -> "Nov"
        12 -> "Des"
        else -> "-"
    }

    /**
     * Label lengkap bulan Bahasa Indonesia (`Januari`–`Desember`).
     */
    fun indonesianFullMonthLabel(month: Int): String = when (month) {
        1 -> "Januari"
        2 -> "Februari"
        3 -> "Maret"
        4 -> "April"
        5 -> "Mei"
        6 -> "Juni"
        7 -> "Juli"
        8 -> "Agustus"
        9 -> "September"
        10 -> "Oktober"
        11 -> "November"
        12 -> "Desember"
        else -> "-"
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

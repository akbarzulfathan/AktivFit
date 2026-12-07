package com.example.aktivfit.domain.analytics

import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WorkoutAnalyticsCalculatorTest {

    private val testZone: ZoneId = ZoneId.of("Asia/Jakarta")

    // Minggu, 6 Desember 2026 pukul 18:00 WIB (agar urutan 7 hari: Sen..Min mudah diverifikasi)
    private val fixedToday: LocalDate = LocalDate.of(2026, 12, 6)
    private val fixedNowMillis: Long = epochMillis(fixedToday, hour = 18, minute = 0)

    @Test
    fun `calculatePeriodSummary computes metrics accurately for 7 days, 30 days, and all`() {
        val workouts = listOf(
            // Hari ini (masuk 7 hari, 30 hari, semua)
            session(
                id = "w1",
                sportName = "Lari",
                durationSeconds = 1800L,
                caloriesBurned = 320,
                distanceMeters = 5000.0,
                source = WorkoutSource.GPS_TRACKING,
                date = fixedToday,
                hour = 7
            ),
            // 3 hari lalu (masuk 7 hari, 30 hari, semua)
            session(
                id = "w2",
                sportName = "Badminton",
                durationSeconds = 2400L,
                caloriesBurned = 280,
                distanceMeters = 0.0,
                source = WorkoutSource.INDOOR_TIMER,
                date = fixedToday.minusDays(3),
                hour = 19
            ),
            // 15 hari lalu (masuk 30 hari & semua, di luar 7 hari)
            session(
                id = "w3",
                sportName = "Bersepeda",
                durationSeconds = 3600L,
                caloriesBurned = 450,
                distanceMeters = 18500.0,
                source = WorkoutSource.OCR_SCAN,
                date = fixedToday.minusDays(15),
                hour = 6
            ),
            // 45 hari lalu (hanya masuk semua)
            session(
                id = "w4",
                sportName = "Yoga",
                durationSeconds = 1200L,
                caloriesBurned = 100,
                distanceMeters = 0.0,
                source = WorkoutSource.MANUAL,
                date = fixedToday.minusDays(45),
                hour = 8
            )
        )

        val summary7Days = WorkoutAnalyticsCalculator.calculatePeriodSummary(
            workouts = workouts,
            period = AnalyticsPeriodFilter.LAST_7_DAYS,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )
        assertEquals(2, summary7Days.totalSessions)
        assertEquals(600, summary7Days.totalCalories)
        assertEquals(4200L, summary7Days.totalDurationSeconds)
        assertEquals(5000.0, summary7Days.totalDistanceMeters, 0.01)
        assertEquals(2100L, summary7Days.averageDurationSeconds)

        val summary30Days = WorkoutAnalyticsCalculator.calculatePeriodSummary(
            workouts = workouts,
            period = AnalyticsPeriodFilter.LAST_30_DAYS,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )
        assertEquals(3, summary30Days.totalSessions)
        assertEquals(1050, summary30Days.totalCalories)
        assertEquals(7800L, summary30Days.totalDurationSeconds)
        assertEquals(23500.0, summary30Days.totalDistanceMeters, 0.01)
        assertEquals(2600L, summary30Days.averageDurationSeconds)

        val summaryAll = WorkoutAnalyticsCalculator.calculatePeriodSummary(
            workouts = workouts,
            period = AnalyticsPeriodFilter.ALL,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )
        assertEquals(4, summaryAll.totalSessions)
        assertEquals(1150, summaryAll.totalCalories)
        assertEquals(9000L, summaryAll.totalDurationSeconds)
        assertEquals(23500.0, summaryAll.totalDistanceMeters, 0.01)
        assertEquals(2250L, summaryAll.averageDurationSeconds)

        // Filter sumber OCR saja pada periode Semua
        val summaryOcr = WorkoutAnalyticsCalculator.calculatePeriodSummary(
            workouts = workouts,
            period = AnalyticsPeriodFilter.ALL,
            sourceFilter = WorkoutSourceFilter.OCR,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )
        assertEquals(1, summaryOcr.totalSessions)
        assertEquals(450, summaryOcr.totalCalories)
    }

    @Test
    fun `calculateLast7DaysTrend returns 7 ordered days with Indonesian labels and aggregated totals`() {
        val workouts = listOf(
            // Senin (H-6): 2 sesi pada hari yang sama
            session(
                id = "mon1",
                sportName = "Lari",
                durationSeconds = 1200L,
                caloriesBurned = 200,
                date = fixedToday.minusDays(6),
                hour = 6
            ),
            session(
                id = "mon2",
                sportName = "Yoga",
                durationSeconds = 900L,
                caloriesBurned = 80,
                date = fixedToday.minusDays(6),
                hour = 19
            ),
            // Kamis (H-3)
            session(
                id = "thu1",
                sportName = "Gym",
                durationSeconds = 2700L,
                caloriesBurned = 350,
                date = fixedToday.minusDays(3),
                hour = 17
            ),
            // Minggu (Hari ini)
            session(
                id = "sun1",
                sportName = "Lari",
                durationSeconds = 1800L,
                caloriesBurned = 310,
                date = fixedToday,
                hour = 7
            ),
            // Di luar rentang 7 hari (H-7) tidak boleh masuk
            session(
                id = "old",
                sportName = "Lari",
                durationSeconds = 3600L,
                caloriesBurned = 600,
                date = fixedToday.minusDays(7),
                hour = 7
            )
        )

        val trend = WorkoutAnalyticsCalculator.calculateLast7DaysTrend(
            workouts = workouts,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )

        assertEquals(7, trend.size)
        assertEquals(listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"), trend.map { it.dayLabel })

        // Senin: gabungan 2 sesi
        assertEquals(280, trend[0].totalCalories)
        assertEquals(2100L, trend[0].totalDurationSeconds)
        assertEquals(2, trend[0].sessionCount)

        // Selasa & Rabu: kosong
        assertEquals(0, trend[1].totalCalories)
        assertEquals(0L, trend[1].totalDurationSeconds)
        assertEquals(0, trend[1].sessionCount)
        assertEquals(0, trend[2].totalCalories)

        // Kamis
        assertEquals(350, trend[3].totalCalories)
        assertEquals(2700L, trend[3].totalDurationSeconds)
        assertEquals(1, trend[3].sessionCount)

        // Minggu (hari ini)
        assertEquals(310, trend[6].totalCalories)
        assertEquals(1800L, trend[6].totalDurationSeconds)
        assertEquals(1, trend[6].sessionCount)
    }

    @Test
    fun `calculateSportDistribution sorts by session count and computes accurate proportions`() {
        val workouts = listOf(
            session(id = "1", sportName = "Lari", caloriesBurned = 300, date = fixedToday),
            session(id = "2", sportName = "lari", caloriesBurned = 250, date = fixedToday.minusDays(1)),
            session(id = "3", sportName = "Lari", caloriesBurned = 200, date = fixedToday.minusDays(2)),
            session(id = "4", sportName = "Badminton", caloriesBurned = 400, date = fixedToday.minusDays(3)),
            session(id = "5", sportName = "Badminton", caloriesBurned = 350, date = fixedToday.minusDays(4)),
            session(id = "6", sportName = "Yoga", caloriesBurned = 120, date = fixedToday.minusDays(5))
        )

        val distribution = WorkoutAnalyticsCalculator.calculateSportDistribution(workouts, maxItems = 5)

        assertEquals(3, distribution.size)
        assertEquals("Lari", distribution[0].sportName)
        assertEquals(3, distribution[0].sessionCount)
        assertEquals(750, distribution[0].totalCalories)
        assertEquals(0.5f, distribution[0].percentage, 0.001f)

        assertEquals("Badminton", distribution[1].sportName)
        assertEquals(2, distribution[1].sessionCount)
        assertEquals(750, distribution[1].totalCalories)
        assertEquals(2f / 6f, distribution[1].percentage, 0.001f)

        assertEquals("Yoga", distribution[2].sportName)
        assertEquals(1, distribution[2].sessionCount)
        assertEquals(120, distribution[2].totalCalories)
        assertEquals(1f / 6f, distribution[2].percentage, 0.001f)
    }

    @Test
    fun `calculateDailyStreak counts consecutive days ending today and collapses duplicate days`() {
        val workouts = listOf(
            session(id = "d0a", sportName = "Lari", date = fixedToday, hour = 7),
            session(id = "d0b", sportName = "Yoga", date = fixedToday, hour = 17),
            session(id = "d1", sportName = "Gym", date = fixedToday.minusDays(1), hour = 18),
            session(id = "d2", sportName = "Lari", date = fixedToday.minusDays(2), hour = 6),
            // Gap di H-3, sehingga H-4 tidak ikut terhitung
            session(id = "d4", sportName = "Futsal", date = fixedToday.minusDays(4), hour = 20)
        )

        val streak = WorkoutAnalyticsCalculator.calculateDailyStreak(
            workouts = workouts,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )

        assertEquals(3, streak)
    }

    @Test
    fun `calculateDailyStreak remains active when last workout was yesterday`() {
        val workouts = listOf(
            session(id = "d1", sportName = "Lari", date = fixedToday.minusDays(1), hour = 7),
            session(id = "d2", sportName = "Badminton", date = fixedToday.minusDays(2), hour = 19)
        )

        val streak = WorkoutAnalyticsCalculator.calculateDailyStreak(
            workouts = workouts,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )

        assertEquals(2, streak)
    }

    @Test
    fun `calculateDailyStreak returns zero when empty or broken for two days`() {
        assertEquals(
            0,
            WorkoutAnalyticsCalculator.calculateDailyStreak(
                workouts = emptyList(),
                nowMillis = fixedNowMillis,
                zoneId = testZone
            )
        )

        val brokenWorkouts = listOf(
            session(id = "d2", sportName = "Lari", date = fixedToday.minusDays(2), hour = 7),
            session(id = "d3", sportName = "Lari", date = fixedToday.minusDays(3), hour = 7)
        )
        assertEquals(
            0,
            WorkoutAnalyticsCalculator.calculateDailyStreak(
                workouts = brokenWorkouts,
                nowMillis = fixedNowMillis,
                zoneId = testZone
            )
        )
    }

    @Test
    fun `calculateTodaySummary aggregates only today sessions and picks latest heart rate`() {
        val workouts = listOf(
            session(
                id = "today_morning",
                sportName = "Lari",
                durationSeconds = 1800L,
                caloriesBurned = 300,
                distanceMeters = 5200.0,
                avgHeartRate = 148,
                date = fixedToday,
                hour = 6
            ),
            session(
                id = "today_evening",
                sportName = "Treadmill",
                durationSeconds = 1200L,
                caloriesBurned = 210,
                distanceMeters = 2800.0,
                avgHeartRate = 156,
                date = fixedToday,
                hour = 17
            ),
            session(
                id = "yesterday",
                sportName = "Bersepeda",
                durationSeconds = 3600L,
                caloriesBurned = 500,
                distanceMeters = 20000.0,
                avgHeartRate = 140,
                date = fixedToday.minusDays(1),
                hour = 8
            )
        )

        val todaySummary = WorkoutAnalyticsCalculator.calculateTodaySummary(
            workouts = workouts,
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )

        assertEquals(2, todaySummary.sessionCount)
        assertEquals(510, todaySummary.totalCalories)
        assertEquals(3000L, todaySummary.totalDurationSeconds)
        assertEquals(8000.0, todaySummary.totalDistanceMeters, 0.01)
        assertEquals(156, todaySummary.latestAvgHeartRate)

        val emptyToday = WorkoutAnalyticsCalculator.calculateTodaySummary(
            workouts = emptyList(),
            nowMillis = fixedNowMillis,
            zoneId = testZone
        )
        assertEquals(0, emptyToday.sessionCount)
        assertNull(emptyToday.latestAvgHeartRate)
    }

    private fun session(
        id: String,
        sportName: String,
        durationSeconds: Long = 1800L,
        caloriesBurned: Int = 250,
        distanceMeters: Double = 0.0,
        avgHeartRate: Int? = null,
        source: WorkoutSource = WorkoutSource.GPS_TRACKING,
        date: LocalDate,
        hour: Int = 8,
        minute: Int = 0
    ): WorkoutSession {
        val started = epochMillis(date, hour, minute)
        return WorkoutSession(
            id = id,
            userId = "test-user",
            sportName = sportName,
            isOutdoor = source == WorkoutSource.GPS_TRACKING,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            avgPaceSecPerKm = 0,
            caloriesBurned = caloriesBurned,
            avgHeartRate = avgHeartRate,
            routePoints = emptyList(),
            source = source,
            startedAt = started,
            finishedAt = started + durationSeconds * 1000L,
            isSyncedToCloud = true
        )
    }

    private fun epochMillis(date: LocalDate, hour: Int, minute: Int): Long {
        return LocalDateTime.of(date.year, date.month, date.dayOfMonth, hour, minute)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
    }
}

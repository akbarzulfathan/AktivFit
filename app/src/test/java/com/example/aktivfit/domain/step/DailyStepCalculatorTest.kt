package com.example.aktivfit.domain.step

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyStepCalculatorTest {

    @Test
    fun `first sensor reading establishes baseline with zero daily steps`() {
        val snapshot = DailyStepCalculator.computeNextSnapshot(
            previous = null,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 14_250L
        )

        assertEquals("2026-12-07", snapshot.dateKey)
        assertEquals(0, snapshot.accumulatedSteps)
        assertEquals(14_250L, snapshot.lastSensorRawValue)
    }

    @Test
    fun `same day increasing sensor values accumulate exact delta`() {
        val initial = DailyStepSnapshot(
            dateKey = "2026-12-07",
            accumulatedSteps = 320,
            lastSensorRawValue = 10_000L
        )

        val afterWalk = DailyStepCalculator.computeNextSnapshot(
            previous = initial,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 10_485L
        )
        assertEquals("2026-12-07", afterWalk.dateKey)
        assertEquals(805, afterWalk.accumulatedSteps)
        assertEquals(10_485L, afterWalk.lastSensorRawValue)

        // Pembacaan ulang dengan nilai sama tidak menambah langkah ganda
        val stationary = DailyStepCalculator.computeNextSnapshot(
            previous = afterWalk,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 10_485L
        )
        assertEquals(805, stationary.accumulatedSteps)
        assertEquals(10_485L, stationary.lastSensorRawValue)
    }

    @Test
    fun `local day rollover resets accumulated steps to zero and sets new baseline`() {
        val yesterday = DailyStepSnapshot(
            dateKey = "2026-12-06",
            accumulatedSteps = 7_850,
            lastSensorRawValue = 42_000L
        )

        val firstReadingToday = DailyStepCalculator.computeNextSnapshot(
            previous = yesterday,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 42_120L
        )
        assertEquals("2026-12-07", firstReadingToday.dateKey)
        assertEquals(0, firstReadingToday.accumulatedSteps)
        assertEquals(42_120L, firstReadingToday.lastSensorRawValue)

        // Langkah berikutnya di hari baru dihitung normal dari patokan baru
        val secondReadingToday = DailyStepCalculator.computeNextSnapshot(
            previous = firstReadingToday,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 42_370L
        )
        assertEquals(250, secondReadingToday.accumulatedSteps)
        assertEquals(42_370L, secondReadingToday.lastSensorRawValue)
    }

    @Test
    fun `device reboot on same day preserves previous steps and adds post-reboot raw steps`() {
        val beforeReboot = DailyStepSnapshot(
            dateKey = "2026-12-07",
            accumulatedSteps = 3_400,
            lastSensorRawValue = 28_900L
        )

        // Setelah reboot, sensor mulai lagi dari 0 dan kini melaporkan 180 langkah
        val afterReboot = DailyStepCalculator.computeNextSnapshot(
            previous = beforeReboot,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 180L
        )
        assertEquals("2026-12-07", afterReboot.dateKey)
        assertEquals(3_580, afterReboot.accumulatedSteps)
        assertEquals(180L, afterReboot.lastSensorRawValue)

        // Langkah lanjutan pasca-reboot tetap terakumulasi normal
        val laterAfterReboot = DailyStepCalculator.computeNextSnapshot(
            previous = afterReboot,
            currentDateKey = "2026-12-07",
            currentSensorRaw = 430L
        )
        assertEquals(3_830, laterAfterReboot.accumulatedSteps)
        assertEquals(430L, laterAfterReboot.lastSensorRawValue)
    }

    @Test
    fun `resolveDisplayedSteps returns zero for stale date and persisted count for today`() {
        val stale = DailyStepSnapshot(
            dateKey = "2026-12-06",
            accumulatedSteps = 5_100,
            lastSensorRawValue = 20_000L
        )
        val today = DailyStepSnapshot(
            dateKey = "2026-12-07",
            accumulatedSteps = 2_450,
            lastSensorRawValue = 22_450L
        )

        assertEquals(0, DailyStepCalculator.resolveDisplayedSteps(stale, "2026-12-07"))
        assertEquals(2_450, DailyStepCalculator.resolveDisplayedSteps(today, "2026-12-07"))
        assertEquals(0, DailyStepCalculator.resolveDisplayedSteps(null, "2026-12-07"))
    }

    @Test
    fun `estimateWalkingDistanceMeters computes realistic distance with default and custom height`() {
        assertEquals(0.0, DailyStepCalculator.estimateWalkingDistanceMeters(0), 0.001)
        assertEquals(740.0, DailyStepCalculator.estimateWalkingDistanceMeters(1_000), 0.1)
        assertEquals(
            705.5,
            DailyStepCalculator.estimateWalkingDistanceMeters(steps = 1_000, heightCm = 170.0),
            0.1
        )
    }
}

package com.example.aktivfit.data.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrWorkoutParserTest {

    @Test
    fun `parse smartwatch english running summary extracts all metrics`() {
        val sampleText = """
            09:41
            Outdoor Run
            Time 00:32:15
            Distance 5.25 km
            Calories 348 kcal
            Avg HR 152 bpm
            Pace 6'08"
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals("Lari", draft.sportName)
        assertEquals(32L * 60L + 15L, draft.durationSeconds)
        assertEquals(5250.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(348, draft.caloriesBurned)
        assertEquals(152, draft.avgHeartRate)
        assertEquals(6 * 60 + 8, draft.avgPaceSecPerKm)
        assertEquals(4, draft.detectedMetricsCount)
    }

    @Test
    fun `parse indonesian format with comma decimal and kkal`() {
        val sampleText = """
            Treadmill Indoor
            Waktu: 45 mnt
            Jarak 6,40 km
            410 kkal
            Detak Jantung 144 bpm
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals("Treadmill", draft.sportName)
        assertEquals(45L * 60L, draft.durationSeconds)
        assertEquals(6400.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(410, draft.caloriesBurned)
        assertEquals(144, draft.avgHeartRate)
        // Pace otomatis dihitung: 2700 / 6.4 = 421.875 -> 422 sec/km
        assertEquals(422, draft.avgPaceSecPerKm)
        assertEquals(4, draft.detectedMetricsCount)
    }

    @Test
    fun `parse distance in meters and pulse heart rate`() {
        val sampleText = """
            Cycling Session
            Duration
            1:10:00
            3500 m
            Calories 520
            Pulse 138
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals("Bersepeda", draft.sportName)
        assertEquals(70L * 60L, draft.durationSeconds)
        assertEquals(3500.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(520, draft.caloriesBurned)
        assertEquals(138, draft.avgHeartRate)
    }

    @Test
    fun `parse avoids status bar clock when labeled duration exists`() {
        val sampleText = """
            20:15
            Running
            Duration 28:30
            5.0 km
            Pace 5:42 /km
            HR 148
            310 cal
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals(28L * 60L + 30L, draft.durationSeconds)
        assertEquals(5000.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(310, draft.caloriesBurned)
        assertEquals(148, draft.avgHeartRate)
        assertEquals(5 * 60 + 42, draft.avgPaceSecPerKm)
    }

    @Test
    fun `parse avoids status bar clock even without explicit duration label`() {
        val sampleText = """
            08:30
            35:20
            5,00 km
            290 kcal
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals(35L * 60L + 20L, draft.durationSeconds)
        assertEquals(5000.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(290, draft.caloriesBurned)
        assertNull(draft.avgHeartRate)
    }

    @Test
    fun `parse empty text returns clean fallback draft`() {
        val draft = OcrWorkoutParser.parse("   \n  ")

        assertEquals("", draft.rawText)
        assertNull(draft.durationSeconds)
        assertNull(draft.distanceMeters)
        assertNull(draft.caloriesBurned)
        assertNull(draft.avgHeartRate)
        assertNull(draft.avgPaceSecPerKm)
        assertEquals(0, draft.detectedMetricsCount)
        assertTrue(draft.confidenceSummary.isNotBlank())
    }
}

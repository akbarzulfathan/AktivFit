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
    fun `parse Huawei Health outdoor cycling screenshot extracts exact metrics`() {
        val huaweiHealthText = """
            21:18
            7,54
            km
            Bersepeda di luar ruangan
            20/11/2026, 21.07
            Durasi
            00:23.06
            Kecepatan rata-rata
            19,58 km/j
            Total kalori
            212 kkal
            Kalori aktif
            181 kkal
            Rerata denyut jantung
            143 bpm
            Total ketinggian
            4,3 m
            Total turun
            4,3 m
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(huaweiHealthText)

        assertEquals("Bersepeda", draft.sportName)
        assertEquals(1386L, draft.durationSeconds) // 0 jam 23 menit 06 detik
        assertEquals(7540.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(212, draft.caloriesBurned)
        assertEquals(143, draft.avgHeartRate)
        assertEquals(4, draft.detectedMetricsCount)
    }

    @Test
    fun `parse prioritizes total calories over active calories and average bpm over max bpm regardless of order`() {
        val sampleText = """
            Outdoor Run
            20/11/2026, 21.07
            Durasi
            00.41.15
            Kalori aktif
            315 kkal
            Total kalori
            382 kkal
            Denyut jantung maksimum
            179 bpm
            Rata-rata denyut jantung
            151 bpm
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals("Lari", draft.sportName)
        assertEquals(41L * 60L + 15L, draft.durationSeconds)
        assertEquals(382, draft.caloriesBurned)
        assertEquals(151, draft.avgHeartRate)
    }

    @Test
    fun `parse ignores speed units and elevation meters as distance`() {
        val sampleText = """
            Bersepeda di luar ruangan
            20/11/2026, 21.07
            Kecepatan rata-rata
            19,58 km/j
            Max Speed 32.4 km/h
            Top 35 kmh
            Total ketinggian
            145 m
            Elevation gain
            120 m
            Total turun
            140 m
            Total kalori 210 kkal
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(sampleText)

        assertEquals("Bersepeda", draft.sportName)
        assertNull(draft.distanceMeters)
        assertNull(draft.durationSeconds)
        assertEquals(210, draft.caloriesBurned)
    }

    @Test
    fun `spatial reconstruction merges close value-unit pairs while preserving two-column separation`() {
        val lines = listOf(
            // Hero metric: angka besar "7,54" + satuan kecil "km" sejajar baseline dan berdekatan
            SpatialTextLine(text = "7,54", left = 40, top = 100, right = 220, bottom = 190),
            SpatialTextLine(text = "km", left = 232, top = 154, right = 290, bottom = 188),
            // Judul olahraga
            SpatialTextLine(text = "Bersepeda di luar ruangan", left = 40, top = 220, right = 480, bottom = 256),
            // Tata letak 2 kolom: kiri Total kalori / 212 kkal, kanan Kalori aktif / 181 kkal
            SpatialTextLine(text = "Total kalori", left = 40, top = 340, right = 250, bottom = 372),
            SpatialTextLine(text = "Kalori aktif", left = 560, top = 340, right = 760, bottom = 372),
            SpatialTextLine(text = "212", left = 40, top = 384, right = 120, bottom = 432),
            SpatialTextLine(text = "kkal", left = 130, top = 404, right = 198, bottom = 432),
            SpatialTextLine(text = "181", left = 560, top = 384, right = 635, bottom = 432),
            SpatialTextLine(text = "kkal", left = 645, top = 404, right = 710, bottom = 432),
            // Baris detak jantung
            SpatialTextLine(text = "Rerata denyut jantung", left = 40, top = 500, right = 390, bottom = 532),
            SpatialTextLine(text = "143", left = 40, top = 544, right = 115, bottom = 592),
            SpatialTextLine(text = "bpm", left = 126, top = 564, right = 196, bottom = 592),
            // Durasi
            SpatialTextLine(text = "Durasi", left = 40, top = 660, right = 160, bottom = 692),
            SpatialTextLine(text = "00:23.06", left = 40, top = 704, right = 240, bottom = 752)
        )

        val reconstructed = MlKitOcrProcessor.reconstructSpatialText(lines)
        val reconstructedLines = reconstructed.split("\n")

        assertTrue(reconstructedLines.contains("7,54 km"))
        assertTrue(reconstructedLines.contains("212 kkal"))
        assertTrue(reconstructedLines.contains("181 kkal"))
        assertTrue(reconstructedLines.contains("143 bpm"))
        // Pastikan kolom kiri dan kanan tidak tergabung ke baris yang sama
        assertTrue(reconstructedLines.none { it.contains("Total kalori") && it.contains("Kalori aktif") })
        assertTrue(reconstructedLines.none { it.contains("212") && it.contains("181") })

        // Hasil rekonstruksi spasial diparsing tepat oleh OcrWorkoutParser
        val draft = OcrWorkoutParser.parse(reconstructed)
        assertEquals("Bersepeda", draft.sportName)
        assertEquals(7540.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(1386L, draft.durationSeconds)
        assertEquals(212, draft.caloriesBurned)
        assertEquals(143, draft.avgHeartRate)
    }

    @Test
    fun `parse Huawei Health screenshot without km unit resolves exact distance via hero metric and top standalone fallback`() {
        val huaweiWithoutKm = """
            21:18
            7,54
            Bersepeda di luar ruangan
            20/11/2026, 21.07
            Durasi
            00:23.06
            Kecepatan rata-rata
            19,58 km/j
            Total kalori
            212 kkal
            Rerata denyut jantung
            143 bpm
            Total ketinggian
            4,3 m
        """.trimIndent()

        // Fallback 1: dengan heroNumericLine dari ML Kit
        val draftWithHero = OcrWorkoutParser.parse(
            rawText = huaweiWithoutKm,
            heroNumericLine = "7,54"
        )
        assertEquals("Bersepeda", draftWithHero.sportName)
        assertEquals(7540.0, draftWithHero.distanceMeters ?: 0.0, 0.5)
        assertEquals(1386L, draftWithHero.durationSeconds)
        assertEquals(212, draftWithHero.caloriesBurned)
        assertEquals(143, draftWithHero.avgHeartRate)
        assertEquals(4, draftWithHero.detectedMetricsCount)

        // Fallback 2: tanpa heroNumericLine (mengandalkan deteksi baris atas standalone)
        val draftWithoutHero = OcrWorkoutParser.parse(
            rawText = huaweiWithoutKm,
            heroNumericLine = null
        )
        assertEquals("Bersepeda", draftWithoutHero.sportName)
        assertEquals(7540.0, draftWithoutHero.distanceMeters ?: 0.0, 0.5)
        assertEquals(1386L, draftWithoutHero.durationSeconds)
        assertEquals(212, draftWithoutHero.caloriesBurned)
        assertEquals(143, draftWithoutHero.avgHeartRate)
    }

    @Test
    fun `extractHeroNumericLine identifies large decimal distance when km unit is missing`() {
        val linesWithoutKm = listOf(
            SpatialTextLine(text = "21:18", left = 40, top = 20, right = 130, bottom = 52),
            SpatialTextLine(text = "7,54", left = 40, top = 100, right = 230, bottom = 196),
            SpatialTextLine(text = "Bersepeda di luar ruangan", left = 40, top = 220, right = 480, bottom = 256),
            SpatialTextLine(text = "20/11/2026, 21.07", left = 40, top = 266, right = 310, bottom = 296),
            SpatialTextLine(text = "Durasi", left = 40, top = 340, right = 160, bottom = 372),
            SpatialTextLine(text = "00:23.06", left = 40, top = 384, right = 240, bottom = 426),
            SpatialTextLine(text = "Kecepatan rata-rata", left = 40, top = 460, right = 340, bottom = 492),
            SpatialTextLine(text = "19,58 km/j", left = 40, top = 504, right = 240, bottom = 540),
            SpatialTextLine(text = "Total kalori", left = 40, top = 580, right = 240, bottom = 612),
            SpatialTextLine(text = "212 kkal", left = 40, top = 624, right = 200, bottom = 660),
            SpatialTextLine(text = "Rerata denyut jantung", left = 40, top = 700, right = 390, bottom = 732),
            SpatialTextLine(text = "143 bpm", left = 40, top = 744, right = 200, bottom = 780),
            SpatialTextLine(text = "Total ketinggian", left = 40, top = 820, right = 300, bottom = 852),
            SpatialTextLine(text = "4,3 m", left = 40, top = 864, right = 140, bottom = 898)
        )

        val heroLine = MlKitOcrProcessor.extractHeroNumericLine(linesWithoutKm)
        val reconstructed = MlKitOcrProcessor.reconstructSpatialText(linesWithoutKm)

        assertEquals("7,54", heroLine)

        val draft = OcrWorkoutParser.parse(reconstructed, heroNumericLine = heroLine)
        assertEquals("Bersepeda", draft.sportName)
        assertEquals(7540.0, draft.distanceMeters ?: 0.0, 0.5)
        assertEquals(1386L, draft.durationSeconds)
        assertEquals(212, draft.caloriesBurned)
        assertEquals(143, draft.avgHeartRate)
    }

    @Test
    fun `parse estimates distance from average speed multiplied by duration when distance text is missing`() {
        val huaweiWithoutDistance = """
            21:18
            Bersepeda di luar ruangan
            20/11/2026, 21.07
            Durasi
            00:23.06
            Kecepatan rata-rata
            19,58 km/j
            Kecepatan maksimum
            34,20 km/j
            Total kalori
            212 kkal
            Rerata denyut jantung
            143 bpm
            Total ketinggian
            4,3 m
        """.trimIndent()

        val draft = OcrWorkoutParser.parse(huaweiWithoutDistance)

        // 19.58 km/j * (1386 / 3600) jam = 7.5383 km = 7538.3 meter
        assertEquals("Bersepeda", draft.sportName)
        assertEquals(1386L, draft.durationSeconds)
        assertEquals(7538.3, draft.distanceMeters ?: 0.0, 2.0)
        assertEquals(212, draft.caloriesBurned)
        assertEquals(143, draft.avgHeartRate)
        assertEquals(4, draft.detectedMetricsCount)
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

package com.example.aktivfit.data.export

import com.example.aktivfit.domain.analytics.ReportPeriod
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class WorkoutReportExporterTest {

    private val jakartaZone = ZoneId.of("Asia/Jakarta")
    private val jakartaTimeZone = TimeZone.getTimeZone("Asia/Jakarta")
    private val fixedNowMillis = LocalDateTime.of(2026, 12, 7, 10, 30)
        .atZone(jakartaZone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun `suggestFileName generates expected Indonesian filenames for weekly, monthly, and yearly reports`() {
        assertEquals(
            "AktivFit_Laporan_Mingguan_2026-12-07.pdf",
            WorkoutReportExporter.suggestFileName(
                period = ReportPeriod.WEEKLY,
                format = ReportFormat.PDF,
                nowMillis = fixedNowMillis,
                timeZone = jakartaTimeZone
            )
        )
        assertEquals(
            "AktivFit_Laporan_Bulanan_2026-12.pdf",
            WorkoutReportExporter.suggestFileName(
                period = ReportPeriod.MONTHLY,
                format = ReportFormat.PDF,
                nowMillis = fixedNowMillis,
                timeZone = jakartaTimeZone
            )
        )
        assertEquals(
            "AktivFit_Laporan_Tahunan_2026.csv",
            WorkoutReportExporter.suggestFileName(
                period = ReportPeriod.YEARLY,
                format = ReportFormat.CSV,
                nowMillis = fixedNowMillis,
                timeZone = jakartaTimeZone
            )
        )
    }

    @Test
    fun `generateCsvContent writes UTF-8 BOM, exact header, formatted metrics, and RFC 4180 escaping`() {
        val started = LocalDateTime.of(2026, 11, 20, 21, 7)
            .atZone(jakartaZone)
            .toInstant()
            .toEpochMilli()

        val sessions = listOf(
            WorkoutSession(
                id = "w1",
                userId = "u1",
                sportName = "Bersepeda, Luar Ruangan",
                isOutdoor = true,
                durationSeconds = 1386L,
                distanceMeters = 7540.0,
                avgPaceSecPerKm = 184,
                caloriesBurned = 212,
                avgHeartRate = 143,
                source = WorkoutSource.OCR_SCAN,
                startedAt = started,
                finishedAt = started + 1386_000L
            ),
            WorkoutSession(
                id = "w2",
                userId = "u1",
                sportName = "Yoga",
                isOutdoor = false,
                durationSeconds = 1800L,
                distanceMeters = 0.0,
                avgPaceSecPerKm = 0,
                caloriesBurned = 140,
                avgHeartRate = null,
                source = WorkoutSource.INDOOR_TIMER,
                startedAt = started - 86_400_000L,
                finishedAt = started - 86_400_000L + 1800_000L
            )
        )

        val csv = WorkoutReportExporter.generateCsvContent(
            workouts = sessions,
            timeZone = jakartaTimeZone
        )

        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertEquals(3, lines.size)
        assertEquals(
            "Tanggal,Waktu,Olahraga,Sumber,Durasi,Jarak (km),Pace (min/km),Kalori (kcal),Detak Jantung (bpm)",
            lines[0]
        )
        assertEquals(
            "20/11/2026,21:07,\"Bersepeda, Luar Ruangan\",OCR,00:23:06,7.54,3:04,212,143",
            lines[1]
        )
        assertEquals(
            "19/11/2026,21:07,Yoga,Indoor,00:30:00,0.00,-,140,-",
            lines[2]
        )
    }
}

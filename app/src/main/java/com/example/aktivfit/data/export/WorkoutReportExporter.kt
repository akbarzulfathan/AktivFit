package com.example.aktivfit.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.toColorInt
import com.example.aktivfit.domain.analytics.MonthlyActivityPoint
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.ReportPeriod
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.ui.utils.formatCompactDuration
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatElapsedTime
import com.example.aktivfit.ui.utils.formatIndonesianInt
import com.example.aktivfit.ui.utils.formatPace
import com.example.aktivfit.ui.utils.shortBadgeLabel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Format berkas ekspor laporan riwayat latihan.
 */
enum class ReportFormat(
    val title: String,
    val subtitle: String,
    val mimeType: String,
    val extension: String
) {
    PDF(
        title = "PDF (Laporan Rapi)",
        subtitle = "Dokumen A4 siap cetak dengan ringkasan & tabel lengkap",
        mimeType = "application/pdf",
        extension = "pdf"
    ),
    CSV(
        title = "CSV (Excel / Spreadsheet)",
        subtitle = "Format UTF-8 siap buka langsung di Microsoft Excel",
        mimeType = "text/csv",
        extension = "csv"
    )
}

/**
 * Payload lengkap untuk menghasilkan berkas laporan PDF atau CSV.
 */
data class WorkoutReportRequest(
    val period: ReportPeriod,
    val format: ReportFormat,
    val userDisplayName: String,
    val workouts: List<WorkoutSession>,
    val summary: PeriodMetricsSummary,
    val periodRangeLabel: String,
    val monthlyBreakdown: List<MonthlyActivityPoint> = emptyList(),
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val timeZone: TimeZone = TimeZone.getDefault()
)

/**
 * Generator laporan riwayat aktivitas latihan 100% native Android tanpa library eksternal:
 * - **PDF:** Menggunakan `android.graphics.pdf.PdfDocument` ukuran A4 (`595 x 842` pt) berlatar
 *   putih dengan teks gelap ramah cetak, multi-halaman otomatis, dan rekap per bulan khusus
 *   periode Tahunan.
 * - **CSV:** Menggunakan UTF-8 dengan BOM (`\uFEFF`) dan escaping RFC 4180 agar karakter
 *   Bahasa Indonesia serta kolom langsung rapi saat dibuka di Microsoft Excel.
 */
@Singleton
class WorkoutReportExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Menulis berkas laporan sesuai [request] ke [uri] pilihan pengguna di `Dispatchers.IO`.
     */
    suspend fun exportToUri(
        uri: Uri,
        request: WorkoutReportRequest
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Tidak dapat membuka lokasi penyimpanan yang dipilih.")
            stream.use { outputStream ->
                when (request.format) {
                    ReportFormat.PDF -> writePdfToOutputStream(request, outputStream)
                    ReportFormat.CSV -> writeCsvToOutputStream(request, outputStream)
                }
            }
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
        }
    }

    private fun writeCsvToOutputStream(
        request: WorkoutReportRequest,
        outputStream: OutputStream
    ) {
        val csvContent = generateCsvContent(
            workouts = request.workouts,
            timeZone = request.timeZone
        )
        outputStream.write(csvContent.toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()
    }

    private fun writePdfToOutputStream(
        request: WorkoutReportRequest,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        var currentPage: PdfDocument.Page? = null
        var pageNumber = 0
        var cursorY = MARGIN_TOP

        // Selalu berlatar putih dengan teks gelap (ramah cetak meski Dark Mode aktif)
        val colorTextPrimary = "#1E293B".toColorInt()
        val colorTextSecondary = "#64748B".toColorInt()
        val colorAccentTeal = "#0D9488".toColorInt()
        val colorAccentTint = "#F0FDFA".toColorInt()
        val colorTableHeaderBg = "#0D9488".toColorInt()
        val colorZebraRow = "#F8FAFC".toColorInt()
        val colorBorder = "#CBD5E1".toColorInt()
        val colorDivider = "#E2E8F0".toColorInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextPrimary
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextPrimary
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextSecondary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextSecondary
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextPrimary
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextPrimary
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tableCellSecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextSecondary
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextSecondary
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = colorBorder
        }

        val zoneId = request.timeZone.toZoneId()
        val printedAtText = Instant.ofEpochMilli(request.generatedAtMillis)
            .atZone(zoneId)
            .format(PDF_PRINT_DATE_FORMATTER)
        val safeUserName = request.userDisplayName.trim().ifBlank { "Pengguna AktivFit" }

        fun drawFooter(canvas: Canvas, pageIdx: Int) {
            strokePaint.color = colorDivider
            val lineY = PAGE_HEIGHT - MARGIN_BOTTOM + 10f
            canvas.drawLine(MARGIN_HORIZONTAL, lineY, PAGE_WIDTH - MARGIN_HORIZONTAL, lineY, strokePaint)
            canvas.drawText(
                "AktivFit • Laporan ${request.period.label}",
                MARGIN_HORIZONTAL,
                PAGE_HEIGHT - 18f,
                footerPaint
            )
            val pageText = "Halaman $pageIdx"
            val pageTextWidth = footerPaint.measureText(pageText)
            canvas.drawText(
                pageText,
                PAGE_WIDTH - MARGIN_HORIZONTAL - pageTextWidth,
                PAGE_HEIGHT - 18f,
                footerPaint
            )
        }

        fun startNewPage(isContinuation: Boolean): Canvas {
            currentPage?.let { page ->
                drawFooter(page.canvas, pageNumber)
                pdfDocument.finishPage(page)
                currentPage = null
            }
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val newPage = pdfDocument.startPage(pageInfo)
            currentPage = newPage
            val canvas = newPage.canvas
            // Latar putih murni agar ramah cetak di mode apa pun
            canvas.drawColor(Color.WHITE)

            if (isContinuation) {
                fillPaint.color = colorAccentTeal
                canvas.drawRect(MARGIN_HORIZONTAL, MARGIN_TOP, MARGIN_HORIZONTAL + 4f, MARGIN_TOP + 22f, fillPaint)
                canvas.drawText(
                    truncateToWidth(
                        "Laporan Aktivitas AktivFit — ${request.period.label} (${request.periodRangeLabel})",
                        sectionTitlePaint,
                        CONTENT_WIDTH - 12f
                    ),
                    MARGIN_HORIZONTAL + 10f,
                    MARGIN_TOP + 15f,
                    sectionTitlePaint
                )
                strokePaint.color = colorDivider
                canvas.drawLine(
                    MARGIN_HORIZONTAL,
                    MARGIN_TOP + 28f,
                    PAGE_WIDTH - MARGIN_HORIZONTAL,
                    MARGIN_TOP + 28f,
                    strokePaint
                )
                cursorY = MARGIN_TOP + 42f
            } else {
                cursorY = MARGIN_TOP
            }
            return canvas
        }

        fun drawWorkoutTableHeader(canvas: Canvas) {
            fillPaint.color = colorTableHeaderBg
            val rect = RectF(MARGIN_HORIZONTAL, cursorY, PAGE_WIDTH - MARGIN_HORIZONTAL, cursorY + TABLE_HEADER_HEIGHT)
            canvas.drawRoundRect(rect, 4f, 4f, fillPaint)

            var colX = MARGIN_HORIZONTAL + CELL_PAD_X
            val textY = cursorY + 14.5f
            WORKOUT_COLUMNS.forEach { col ->
                canvas.drawText(
                    truncateToWidth(col.title, tableHeaderPaint, col.width - CELL_PAD_X * 2f),
                    colX,
                    textY,
                    tableHeaderPaint
                )
                colX += col.width
            }
            cursorY += TABLE_HEADER_HEIGHT + 2f
        }

        fun drawMonthlyTableHeader(canvas: Canvas) {
            fillPaint.color = colorTableHeaderBg
            val rect = RectF(MARGIN_HORIZONTAL, cursorY, PAGE_WIDTH - MARGIN_HORIZONTAL, cursorY + TABLE_HEADER_HEIGHT)
            canvas.drawRoundRect(rect, 4f, 4f, fillPaint)

            var colX = MARGIN_HORIZONTAL + CELL_PAD_X
            val textY = cursorY + 14.5f
            MONTHLY_COLUMNS.forEach { col ->
                canvas.drawText(
                    truncateToWidth(col.title, tableHeaderPaint, col.width - CELL_PAD_X * 2f),
                    colX,
                    textY,
                    tableHeaderPaint
                )
                colX += col.width
            }
            cursorY += TABLE_HEADER_HEIGHT + 2f
        }

        try {
            var canvas = startNewPage(isContinuation = false)

            // 1. Header Utama Halaman 1
            fillPaint.color = colorAccentTeal
            canvas.drawRoundRect(
                RectF(MARGIN_HORIZONTAL, cursorY, MARGIN_HORIZONTAL + 5f, cursorY + 46f),
                2.5f,
                2.5f,
                fillPaint
            )

            canvas.drawText(
                "Laporan Aktivitas AktivFit",
                MARGIN_HORIZONTAL + 14f,
                cursorY + 18f,
                titlePaint
            )
            canvas.drawText(
                truncateToWidth(
                    "Periode ${request.period.label} • ${request.periodRangeLabel}",
                    subtitlePaint,
                    CONTENT_WIDTH - 16f
                ),
                MARGIN_HORIZONTAL + 14f,
                cursorY + 33f,
                subtitlePaint
            )
            canvas.drawText(
                truncateToWidth(
                    "Pengguna: $safeUserName  |  Dicetak: $printedAtText",
                    subtitlePaint,
                    CONTENT_WIDTH - 16f
                ),
                MARGIN_HORIZONTAL + 14f,
                cursorY + 46f,
                subtitlePaint
            )
            cursorY += 62f

            // 2. Kotak Ringkasan 4 Metrik
            val summaryCards = listOf(
                "Total Sesi" to "${formatIndonesianInt(request.summary.totalSessions)} sesi",
                "Total Kalori" to "${formatIndonesianInt(request.summary.totalCalories)} kcal",
                "Total Durasi" to formatCompactDuration(request.summary.totalDurationSeconds),
                "Total Jarak" to "${formatDistanceKm(request.summary.totalDistanceMeters)} km"
            )
            val cardGap = 10f
            val cardWidth = (CONTENT_WIDTH - cardGap * 3f) / 4f
            val cardHeight = 48f

            summaryCards.forEachIndexed { idx, (label, value) ->
                val left = MARGIN_HORIZONTAL + idx * (cardWidth + cardGap)
                val rect = RectF(left, cursorY, left + cardWidth, cursorY + cardHeight)
                fillPaint.color = colorAccentTint
                canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
                strokePaint.color = colorBorder
                canvas.drawRoundRect(rect, 6f, 6f, strokePaint)

                canvas.drawText(
                    truncateToWidth(label, metricLabelPaint, cardWidth - 16f),
                    left + 8f,
                    cursorY + 17f,
                    metricLabelPaint
                )
                canvas.drawText(
                    truncateToWidth(value, metricValuePaint, cardWidth - 16f),
                    left + 8f,
                    cursorY + 36f,
                    metricValuePaint
                )
            }
            cursorY += cardHeight + 22f

            // 3. Rekap Perbandingan Per Bulan (Khusus Periode Tahunan)
            if (request.period == ReportPeriod.YEARLY && request.monthlyBreakdown.isNotEmpty()) {
                canvas.drawText(
                    "Rekap Perbandingan Per Bulan",
                    MARGIN_HORIZONTAL,
                    cursorY,
                    sectionTitlePaint
                )
                cursorY += 10f
                drawMonthlyTableHeader(canvas)

                request.monthlyBreakdown.forEachIndexed { idx, monthPoint ->
                    if (cursorY + ROW_HEIGHT > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        canvas = startNewPage(isContinuation = true)
                        canvas.drawText(
                            "Rekap Perbandingan Per Bulan (Lanjutan)",
                            MARGIN_HORIZONTAL,
                            cursorY,
                            sectionTitlePaint
                        )
                        cursorY += 10f
                        drawMonthlyTableHeader(canvas)
                    }

                    if (idx % 2 == 1) {
                        fillPaint.color = colorZebraRow
                        canvas.drawRect(
                            MARGIN_HORIZONTAL,
                            cursorY,
                            PAGE_WIDTH - MARGIN_HORIZONTAL,
                            cursorY + ROW_HEIGHT,
                            fillPaint
                        )
                    }

                    val rowValues = listOf(
                        monthPoint.fullMonthLabel,
                        "${formatIndonesianInt(monthPoint.sessionCount)} sesi",
                        "${formatIndonesianInt(monthPoint.totalCalories)} kcal",
                        formatCompactDuration(monthPoint.totalDurationSeconds),
                        "${formatDistanceKm(monthPoint.totalDistanceMeters)} km"
                    )
                    var colX = MARGIN_HORIZONTAL + CELL_PAD_X
                    val textY = cursorY + 13.5f
                    MONTHLY_COLUMNS.forEachIndexed { colIdx, col ->
                        val paint = if (colIdx == 0) tableCellPaint else tableCellSecondaryPaint
                        canvas.drawText(
                            truncateToWidth(rowValues[colIdx], paint, col.width - CELL_PAD_X * 2f),
                            colX,
                            textY,
                            paint
                        )
                        colX += col.width
                    }

                    strokePaint.color = colorDivider
                    canvas.drawLine(
                        MARGIN_HORIZONTAL,
                        cursorY + ROW_HEIGHT,
                        PAGE_WIDTH - MARGIN_HORIZONTAL,
                        cursorY + ROW_HEIGHT,
                        strokePaint
                    )
                    cursorY += ROW_HEIGHT
                }
                cursorY += 20f
            }

            // 4. Tabel Daftar Riwayat Latihan Lengkap (Multi-halaman otomatis)
            if (cursorY + TABLE_HEADER_HEIGHT + ROW_HEIGHT + 24f > PAGE_HEIGHT - MARGIN_BOTTOM) {
                canvas = startNewPage(isContinuation = true)
            }

            canvas.drawText(
                "Daftar Riwayat Latihan (${request.workouts.size} sesi)",
                MARGIN_HORIZONTAL,
                cursorY,
                sectionTitlePaint
            )
            cursorY += 10f
            drawWorkoutTableHeader(canvas)

            request.workouts.forEachIndexed { idx, session ->
                if (cursorY + ROW_HEIGHT > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    canvas = startNewPage(isContinuation = true)
                    drawWorkoutTableHeader(canvas)
                }

                if (idx % 2 == 1) {
                    fillPaint.color = colorZebraRow
                    canvas.drawRect(
                        MARGIN_HORIZONTAL,
                        cursorY,
                        PAGE_WIDTH - MARGIN_HORIZONTAL,
                        cursorY + ROW_HEIGHT,
                        fillPaint
                    )
                }

                val ts = effectiveTimestamp(session)
                val dateTimeText = if (ts > 0L) {
                    Instant.ofEpochMilli(ts).atZone(zoneId).format(PDF_ROW_DATE_FORMATTER)
                } else {
                    "-"
                }
                val distanceText = if (session.distanceMeters > 0.0) {
                    "${formatDistanceKm(session.distanceMeters)} km"
                } else {
                    "-"
                }
                val hrText = session.avgHeartRate?.takeIf { it > 0 }?.let { "$it bpm" } ?: "-"

                val values = listOf(
                    dateTimeText,
                    session.sportName.ifBlank { "Olahraga" },
                    session.source.shortBadgeLabel(),
                    formatElapsedTime(session.durationSeconds),
                    distanceText,
                    "${formatIndonesianInt(session.caloriesBurned)} kcal",
                    hrText
                )

                var colX = MARGIN_HORIZONTAL + CELL_PAD_X
                val textY = cursorY + 13.5f
                WORKOUT_COLUMNS.forEachIndexed { colIdx, col ->
                    val paint = if (colIdx == 1) tableCellPaint else tableCellSecondaryPaint
                    canvas.drawText(
                        truncateToWidth(values[colIdx], paint, col.width - CELL_PAD_X * 2f),
                        colX,
                        textY,
                        paint
                    )
                    colX += col.width
                }

                strokePaint.color = colorDivider
                canvas.drawLine(
                    MARGIN_HORIZONTAL,
                    cursorY + ROW_HEIGHT,
                    PAGE_WIDTH - MARGIN_HORIZONTAL,
                    cursorY + ROW_HEIGHT,
                    strokePaint
                )
                cursorY += ROW_HEIGHT
            }

            // Tutup halaman terakhir sebelum menulis stream
            currentPage?.let { page ->
                drawFooter(page.canvas, pageNumber)
                pdfDocument.finishPage(page)
                currentPage = null
            }

            pdfDocument.writeTo(outputStream)
            outputStream.flush()
        } finally {
            currentPage?.let { danglingPage ->
                runCatching { pdfDocument.finishPage(danglingPage) }
                currentPage = null
            }
            pdfDocument.close()
        }
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        val safeText = text.trim()
        if (safeText.isEmpty() || maxWidth <= 0f) return ""
        if (paint.measureText(safeText) <= maxWidth) return safeText

        val ellipsis = "…"
        val ellipsisWidth = paint.measureText(ellipsis)
        val availableWidth = (maxWidth - ellipsisWidth).coerceAtLeast(0f)
        val count = paint.breakText(safeText, true, availableWidth, null)
        return if (count <= 0) ellipsis else safeText.substring(0, count).trimEnd() + ellipsis
    }

    private data class PdfColumn(
        val title: String,
        val width: Float
    )

    companion object {
        private const val UTF8_BOM = "\uFEFF"
        private const val CSV_HEADER =
            "Tanggal,Waktu,Olahraga,Sumber,Durasi,Jarak (km),Pace (min/km),Kalori (kcal),Detak Jantung (bpm)"

        // Ukuran halaman A4 dalam satuan PostScript point (72 dpi)
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN_HORIZONTAL = 36f
        private const val MARGIN_TOP = 36f
        private const val MARGIN_BOTTOM = 44f
        private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_HORIZONTAL * 2f // 523 pt
        private const val TABLE_HEADER_HEIGHT = 22f
        private const val ROW_HEIGHT = 20f
        private const val CELL_PAD_X = 5f

        private val INDONESIA_LOCALE = Locale("in", "ID")
        private val CSV_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy", INDONESIA_LOCALE)
        private val CSV_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", INDONESIA_LOCALE)
        private val PDF_PRINT_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", INDONESIA_LOCALE)
        private val PDF_ROW_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yy HH:mm", INDONESIA_LOCALE)
        private val FILE_WEEKLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        private val FILE_MONTHLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
        private val FILE_YEARLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy", Locale.US)

        // Total lebar kolom = 523 pt (pas dengan CONTENT_WIDTH)
        private val WORKOUT_COLUMNS = listOf(
            PdfColumn("Tanggal", 88f),
            PdfColumn("Olahraga", 118f),
            PdfColumn("Sumber", 56f),
            PdfColumn("Durasi", 66f),
            PdfColumn("Jarak", 66f),
            PdfColumn("Kalori", 72f),
            PdfColumn("BPM", 57f)
        )

        // Total lebar kolom = 523 pt (pas dengan CONTENT_WIDTH)
        private val MONTHLY_COLUMNS = listOf(
            PdfColumn("Bulan", 143f),
            PdfColumn("Sesi", 76f),
            PdfColumn("Total Kalori", 104f),
            PdfColumn("Total Durasi", 100f),
            PdfColumn("Total Jarak", 100f)
        )

        /**
         * Menghasilkan saran nama file otomatis sesuai periode dan format, contoh:
         * - `AktivFit_Laporan_Mingguan_2026-12-07.pdf`
         * - `AktivFit_Laporan_Bulanan_2026-12.pdf`
         * - `AktivFit_Laporan_Tahunan_2026.pdf`
         */
        fun suggestFileName(
            period: ReportPeriod,
            format: ReportFormat,
            nowMillis: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault()
        ): String {
            val zonedDate = Instant.ofEpochMilli(nowMillis).atZone(timeZone.toZoneId())
            val periodTag = when (period) {
                ReportPeriod.WEEKLY -> "Mingguan_${zonedDate.format(FILE_WEEKLY_FORMATTER)}"
                ReportPeriod.MONTHLY -> "Bulanan_${zonedDate.format(FILE_MONTHLY_FORMATTER)}"
                ReportPeriod.YEARLY -> "Tahunan_${zonedDate.format(FILE_YEARLY_FORMATTER)}"
            }
            return "AktivFit_Laporan_${periodTag}.${format.extension}"
        }

        /**
         * Menghasilkan isi CSV UTF-8 dengan BOM (`\uFEFF`) dan header standar laporan AktivFit.
         * Dibuat Kotlin murni agar mudah diverifikasi dengan JVM unit test.
         */
        fun generateCsvContent(
            workouts: List<WorkoutSession>,
            timeZone: TimeZone = TimeZone.getDefault()
        ): String {
            val zoneId = timeZone.toZoneId()
            val builder = StringBuilder()
            builder.append(UTF8_BOM)
            builder.append(CSV_HEADER).append("\r\n")

            workouts.forEach { session ->
                val ts = effectiveTimestamp(session)
                val zoned = if (ts > 0L) Instant.ofEpochMilli(ts).atZone(zoneId) else null
                val dateText = zoned?.format(CSV_DATE_FORMATTER) ?: "-"
                val timeText = zoned?.format(CSV_TIME_FORMATTER) ?: "-"
                val sportText = session.sportName.ifBlank { "Olahraga" }
                val sourceText = csvSourceLabel(session.source)
                val durationText = formatElapsedTime(session.durationSeconds)
                val distanceText = formatDistanceKm(session.distanceMeters)
                val paceText = if (session.avgPaceSecPerKm > 0 && session.distanceMeters > 0.0) {
                    formatPace(session.avgPaceSecPerKm)
                } else {
                    "-"
                }
                val caloriesText = session.caloriesBurned.coerceAtLeast(0).toString()
                val hrText = session.avgHeartRate?.takeIf { it > 0 }?.toString() ?: "-"

                val row = listOf(
                    dateText,
                    timeText,
                    sportText,
                    sourceText,
                    durationText,
                    distanceText,
                    paceText,
                    caloriesText,
                    hrText
                ).joinToString(",") { escapeCsvField(it) }

                builder.append(row).append("\r\n")
            }

            return builder.toString()
        }

        private fun csvSourceLabel(source: WorkoutSource): String = when (source) {
            WorkoutSource.GPS_TRACKING -> "GPS"
            WorkoutSource.INDOOR_TIMER -> "Indoor"
            WorkoutSource.OCR_SCAN -> "OCR"
            WorkoutSource.MANUAL -> "Manual"
        }

        private fun escapeCsvField(value: String): String {
            val needsQuoting = value.contains(',') ||
                value.contains('"') ||
                value.contains('\n') ||
                value.contains('\r')
            if (!needsQuoting) return value
            return "\"" + value.replace("\"", "\"\"") + "\""
        }

        private fun effectiveTimestamp(session: WorkoutSession): Long {
            return when {
                session.startedAt > 0L -> session.startedAt
                session.finishedAt > 0L -> session.finishedAt
                else -> 0L
            }
        }
    }
}

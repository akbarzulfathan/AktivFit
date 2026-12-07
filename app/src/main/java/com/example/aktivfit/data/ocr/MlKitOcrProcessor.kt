package com.example.aktivfit.data.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Representasi Kotlin murni dari satu baris teks hasil OCR beserta kotak batas spasialnya.
 * Dipisahkan dari `android.graphics.Rect` dan `Text.Line` agar logika penyusunan spasial
 * dan ekstraksi hero metric dapat diuji langsung melalui unit test JVM.
 */
internal data class SpatialTextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * Hasil lengkap pengenalan teks ML Kit yang menggabungkan teks terstruktur spasial
 * serta kandidat angka utama (*hero metric*) berukuran font jauh lebih besar dari teks lain.
 */
data class OcrRecognitionOutput(
    val reconstructedText: String,
    val heroNumericLine: String? = null
)

/**
 * Mesin pengenal teks on-device berbasis Google ML Kit Text Recognition.
 * Menggunakan [InputImage.fromFilePath] agar orientasi EXIF foto kamera maupun galeri
 * otomatis disesuaikan sebelum diproses, lalu menyusun ulang teks berbasis posisi spasial
 * `boundingBox` agar pasangan angka besar + satuan kecil (`7,54` + `km`, `212` + `kkal`,
 * `143` + `bpm`) berada pada satu baris logis tanpa mencampur kolom kiri dan kanan,
 * sekaligus mengekstrak kandidat angka utama (*hero metric*) jika satuan `km` terlalu kecil/redup.
 */
@Singleton
class MlKitOcrProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromFile(file: File): Result<String> {
        return recognizeDetailedFromFile(file).map { it.reconstructedText }
    }

    suspend fun recognizeFromUri(uri: Uri): Result<String> {
        return recognizeDetailedFromUri(uri).map { it.reconstructedText }
    }

    suspend fun recognizeDetailedFromFile(file: File): Result<OcrRecognitionOutput> {
        return recognizeDetailedFromUri(Uri.fromFile(file))
    }

    suspend fun recognizeDetailedFromUri(uri: Uri): Result<OcrRecognitionOutput> =
        withContext(Dispatchers.IO) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val recognitionOutput = processInputImage(inputImage)
                Result.success(recognitionOutput)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(
                    Exception(
                        e.localizedMessage?.ifBlank { null }
                            ?: "Gagal memproses gambar dengan ML Kit OCR."
                    )
                )
            }
        }

    private suspend fun processInputImage(inputImage: InputImage): OcrRecognitionOutput =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    if (continuation.isActive) {
                        continuation.resume(extractSpatiallyOrderedOutput(visionText))
                    }
                }
                .addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(exception)
                    }
                }
                .addOnCanceledListener {
                    if (continuation.isActive) {
                        continuation.cancel()
                    }
                }
        }

    private fun extractSpatiallyOrderedOutput(visionText: Text): OcrRecognitionOutput {
        val spatialLines = visionText.textBlocks
            .asSequence()
            .flatMap { it.lines.asSequence() }
            .mapNotNull { line ->
                val cleaned = line.text.trim()
                val box = line.boundingBox
                if (cleaned.isEmpty() || box == null) return@mapNotNull null
                SpatialTextLine(
                    text = cleaned,
                    left = box.left,
                    top = box.top,
                    right = box.right,
                    bottom = box.bottom
                )
            }
            .toList()

        if (spatialLines.isEmpty()) {
            return OcrRecognitionOutput(
                reconstructedText = visionText.text,
                heroNumericLine = null
            )
        }

        val reconstructedText = reconstructSpatialText(spatialLines).ifBlank { visionText.text }
        val heroNumericLine = extractHeroNumericLine(spatialLines)
        return OcrRecognitionOutput(
            reconstructedText = reconstructedText,
            heroNumericLine = heroNumericLine
        )
    }

    internal companion object {
        private const val HERO_HEIGHT_MULTIPLIER = 1.5f
        private val HERO_DECIMAL_LINE_REGEX = Regex(
            """^\s*(\d{1,3}[.,]\d{1,2})(?:\s*(?:km|kilometer|kilometers))?\s*$""",
            RegexOption.IGNORE_CASE
        )
        private val HERO_DISALLOWED_TOKEN_REGEX = Regex(
            """(?i)(?::|/|km\s*/|kmh|kph|mph|kcal|kkal|cal|kal|bpm|ketinggian|elevasi|elevation|kecepatan|speed|pace|durasi|duration|waktu|time|%)"""
        )

        private data class SpatialSegment(
            val text: String,
            val left: Int,
            val top: Int,
            val right: Int,
            val bottom: Int
        ) {
            val height: Int get() = (bottom - top).coerceAtLeast(1)
            val centerX: Float get() = (left + right) / 2f
        }

        private data class VisualRow(
            val lines: MutableList<SpatialTextLine>,
            var top: Int,
            var bottom: Int
        ) {
            val height: Int get() = (bottom - top).coerceAtLeast(1)
            val centerY: Float get() = (top + bottom) / 2f
        }

        /**
         * Mengidentifikasi kandidat baris angka utama (*hero metric*) yang memiliki tinggi
         * `boundingBox.height()` jauh lebih besar dari mayoritas baris teks (>= 1.5x median)
         * dan berisi angka desimal jarak yang valid (mis. `7,54` di kiri atas Huawei Health
         * ketika satuan `km` kecil di sebelahnya gagal terbaca oleh ML Kit).
         */
        internal fun extractHeroNumericLine(lines: List<SpatialTextLine>): String? {
            val validLines = lines
                .map { it.copy(text = it.text.trim()) }
                .filter { it.text.isNotEmpty() }
            if (validLines.size < 2) return null

            val sortedHeights = validLines.map { it.height }.sorted()
            val mid = sortedHeights.size / 2
            val medianHeight = if (sortedHeights.size % 2 == 1) {
                sortedHeights[mid].toFloat()
            } else {
                (sortedHeights[mid - 1] + sortedHeights[mid]) / 2f
            }
            val minHeroHeight = medianHeight * HERO_HEIGHT_MULTIPLIER

            val bestCandidate = validLines
                .asSequence()
                .filter { line -> line.height >= minHeroHeight }
                .filter { line -> !HERO_DISALLOWED_TOKEN_REGEX.containsMatchIn(line.text) }
                .mapNotNull { line ->
                    val match = HERO_DECIMAL_LINE_REGEX.matchEntire(line.text) ?: return@mapNotNull null
                    val numeric = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                        ?: return@mapNotNull null
                    if (numeric !in 0.1..250.0) return@mapNotNull null
                    line
                }
                .sortedWith(
                    compareByDescending<SpatialTextLine> { it.height }
                        .thenBy { it.top }
                        .thenBy { it.left }
                )
                .firstOrNull()

            return bestCandidate?.text
        }

        /**
         * Menyusun ulang daftar baris teks OCR berdasarkan kedekatan vertikal (overlap/center/baseline)
         * dan batas jarak horizontal agar:
         * 1. Pasangan nilai + satuan berdekatan (`7,54` + `km`, `212` + `kkal`, `143` + `bpm`)
         *    tergabung dalam satu baris logis berurutan kiri ke kanan.
         * 2. Tata letak 2 kolom berjauhan (mis. `Total kalori` di kiri dan `Kalori aktif` di kanan)
         *    TIDAK digabung ke baris yang sama dan tetap menjaga pasangan label-nilai per kolom.
         */
        internal fun reconstructSpatialText(lines: List<SpatialTextLine>): String {
            val validLines = lines
                .map { it.copy(text = it.text.trim()) }
                .filter { it.text.isNotEmpty() }
            if (validLines.isEmpty()) return ""

            // 1. Urutkan awal dari atas ke bawah (tie-breaker kiri ke kanan) lalu kelompokkan per baris visual
            val sortedByTop = validLines.sortedWith(
                compareBy<SpatialTextLine> { it.top }.thenBy { it.left }
            )

            val visualRows = mutableListOf<VisualRow>()
            for (line in sortedByTop) {
                val matchingRow = visualRows.lastOrNull { row ->
                    isSameVisualRow(row, line)
                }
                if (matchingRow != null) {
                    matchingRow.lines.add(line)
                    matchingRow.top = min(matchingRow.top, line.top)
                    matchingRow.bottom = max(matchingRow.bottom, line.bottom)
                } else {
                    visualRows.add(
                        VisualRow(
                            lines = mutableListOf(line),
                            top = line.top,
                            bottom = line.bottom
                        )
                    )
                }
            }

            // 2. Dalam setiap baris visual, urutkan kiri -> kanan dan pisahkan segmen yang jarak horizontalnya jauh
            val segmentedRows: List<List<SpatialSegment>> = visualRows
                .sortedBy { it.top }
                .map { row -> buildHorizontalSegments(row.lines) }
                .filter { it.isNotEmpty() }

            // 3. Jika beberapa baris berurutan membentuk blok multi-kolom (mis. kartu 2 kolom Huawei Health),
            //    baca kolom demi kolom agar setiap label tetap tepat berada di atas nilainya sendiri.
            val orderedOutput = mutableListOf<String>()
            var rowIndex = 0
            while (rowIndex < segmentedRows.size) {
                val currentRow = segmentedRows[rowIndex]
                if (currentRow.size < 2) {
                    orderedOutput.add(currentRow.first().text)
                    rowIndex++
                    continue
                }

                // Kumpulkan baris berurutan yang membentuk band multi-kolom berdekatan secara vertikal
                val band = mutableListOf(currentRow)
                var cursor = rowIndex + 1
                while (cursor < segmentedRows.size) {
                    val prevRow = band.last()
                    val nextRow = segmentedRows[cursor]
                    val prevBottom = prevRow.maxOf { it.bottom }
                    val prevMaxHeight = prevRow.maxOf { it.height }
                    val nextTop = nextRow.minOf { it.top }
                    val verticalGap = nextTop - prevBottom
                    val verticallyClose = verticalGap <= max(prevMaxHeight * 2.6f, 24f)

                    if (verticallyClose && nextRow.size >= 2 && alignsWithColumns(prevRow, nextRow)) {
                        band.add(nextRow)
                        cursor++
                    } else {
                        break
                    }
                }

                if (band.size >= 2) {
                    emitMultiColumnBand(band, orderedOutput)
                } else {
                    // Satu baris multi-kolom berdiri sendiri: tetap pisahkan ke baris tersendiri
                    currentRow.forEach { orderedOutput.add(it.text) }
                }
                rowIndex = cursor
            }

            return orderedOutput.joinToString("\n")
        }

        private fun isSameVisualRow(row: VisualRow, candidate: SpatialTextLine): Boolean {
            val overlap = min(row.bottom, candidate.bottom) - max(row.top, candidate.top)
            val minHeight = min(row.height, candidate.height).coerceAtLeast(1)
            val maxHeight = max(row.height, candidate.height).coerceAtLeast(1)

            // Tumpang tindih vertikal signifikan terhadap tinggi elemen terkecil (mis. angka besar + satuan kecil)
            if (overlap > 0 && overlap >= minHeight * 0.35f) {
                return true
            }

            // Pusat vertikal sangat berdekatan
            if (abs(row.centerY - candidate.centerY) <= maxHeight * 0.42f) {
                return true
            }

            // Baseline (sisi bawah) sejajar untuk pasangan font besar + satuan kecil (mis. "7,54" & "km")
            if (abs(row.bottom - candidate.bottom) <= maxHeight * 0.30f &&
                candidate.top < row.bottom
            ) {
                return true
            }

            return false
        }

        private fun buildHorizontalSegments(rowLines: List<SpatialTextLine>): List<SpatialSegment> {
            val sorted = rowLines.sortedWith(
                compareBy<SpatialTextLine> { it.left }.thenBy { it.top }
            )
            val segments = mutableListOf<SpatialSegment>()

            var accText = StringBuilder(sorted.first().text)
            var accLeft = sorted.first().left
            var accTop = sorted.first().top
            var accRight = sorted.first().right
            var accBottom = sorted.first().bottom
            var prevLine = sorted.first()

            for (i in 1 until sorted.size) {
                val nextLine = sorted[i]
                val horizontalGap = nextLine.left - accRight
                val maxLineHeight = max(prevLine.height, nextLine.height).coerceAtLeast(1)
                val minLineHeight = min(prevLine.height, nextLine.height).coerceAtLeast(1)

                // Batas jarak horizontal adaptif: cukup longgar untuk pasangan nilai+satuan berdekatan
                // ("7,54" + "km", "212" + "kkal", "143" + "bpm"), tetapi cukup ketat untuk memisahkan
                // dua kolom yang berjauhan ("Total kalori" di kiri vs "Kalori aktif" di kanan).
                val maxAllowedGap = max(
                    minLineHeight * 1.9f,
                    maxLineHeight * 1.35f
                ).coerceAtLeast(12f)

                if (horizontalGap <= maxAllowedGap) {
                    accText.append(' ').append(nextLine.text)
                    accLeft = min(accLeft, nextLine.left)
                    accTop = min(accTop, nextLine.top)
                    accRight = max(accRight, nextLine.right)
                    accBottom = max(accBottom, nextLine.bottom)
                } else {
                    segments.add(
                        SpatialSegment(
                            text = accText.toString(),
                            left = accLeft,
                            top = accTop,
                            right = accRight,
                            bottom = accBottom
                        )
                    )
                    accText = StringBuilder(nextLine.text)
                    accLeft = nextLine.left
                    accTop = nextLine.top
                    accRight = nextLine.right
                    accBottom = nextLine.bottom
                }
                prevLine = nextLine
            }

            segments.add(
                SpatialSegment(
                    text = accText.toString(),
                    left = accLeft,
                    top = accTop,
                    right = accRight,
                    bottom = accBottom
                )
            )
            return segments
        }

        private fun alignsWithColumns(
            prevRow: List<SpatialSegment>,
            nextRow: List<SpatialSegment>
        ): Boolean {
            return nextRow.all { candidate ->
                prevRow.any { anchor ->
                    val horizontalOverlap = min(anchor.right, candidate.right) - max(anchor.left, candidate.left)
                    val leftAligned = abs(anchor.left - candidate.left) <= max(anchor.height, candidate.height) * 1.8f
                    horizontalOverlap > 0 || leftAligned
                }
            }
        }

        private fun emitMultiColumnBand(
            band: List<List<SpatialSegment>>,
            output: MutableList<String>
        ) {
            // Definisikan kolom berdasarkan baris pertama band (sudah terurut kiri -> kanan)
            val columnAnchors = band.first().map { it.left to it.right }.toMutableList()
            val columns = MutableList(columnAnchors.size) { mutableListOf<SpatialSegment>() }

            for (row in band) {
                for (segment in row) {
                    var bestColIndex = 0
                    var bestScore = Float.NEGATIVE_INFINITY
                    for (colIdx in columnAnchors.indices) {
                        val (colLeft, colRight) = columnAnchors[colIdx]
                        val overlap = min(colRight, segment.right) - max(colLeft, segment.left)
                        val colCenter = (colLeft + colRight) / 2f
                        val score = if (overlap > 0) {
                            10_000f + overlap.toFloat()
                        } else {
                            -abs(colCenter - segment.centerX)
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestColIndex = colIdx
                        }
                    }
                    columns[bestColIndex].add(segment)
                    val (colLeft, colRight) = columnAnchors[bestColIndex]
                    columnAnchors[bestColIndex] = min(colLeft, segment.left) to max(colRight, segment.right)
                }
            }

            for (col in columns) {
                col.sortedBy { it.top }.forEach { output.add(it.text) }
            }
        }
    }
}

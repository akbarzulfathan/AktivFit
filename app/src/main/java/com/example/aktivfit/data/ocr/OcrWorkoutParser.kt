package com.example.aktivfit.data.ocr

import com.example.aktivfit.domain.model.OcrWorkoutDraft
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Parser Kotlin murni (tanpa dependensi Android) untuk mengekstrak metrik olahraga dari teks OCR
 * layar smartwatch, treadmill, sepeda statis, atau alat kebugaran lainnya.
 * Mendukung format Bahasa Indonesia & Inggris serta tanda desimal titik (`.`) maupun koma (`,`).
 */
object OcrWorkoutParser {

    private val DURATION_LABEL_REGEX = Regex(
        """(?i)\b(time|duration|elapsed|moving\s*time|total\s*time|workout\s*time|waktu|durasi|lama)\b"""
    )
    private val DISTANCE_LABEL_REGEX = Regex(
        """(?i)\b(distance|dist|jarak)\b"""
    )
    private val CALORIES_LABEL_REGEX = Regex(
        """(?i)\b(calories|calorie|active\s*cal(?:ories)?|total\s*cal(?:ories)?|kalori|kkal|burned|energi|energy)\b"""
    )
    private val HEART_RATE_LABEL_REGEX = Regex(
        """(?i)\b(avg\.?\s*hr|heart\s*rate|pulse|hr|detak\s*jantung|detak|denyut|nadi)\b"""
    )
    private val PACE_LABEL_REGEX = Regex(
        """(?i)\b(avg\.?\s*pace|pace|kecepatan)\b"""
    )

    // Pola durasi
    private val HMS_REGEX = Regex("""(?<!\d)(\d{1,2}):([0-5]\d):([0-5]\d)(?!\d)""")
    private val MS_REGEX = Regex("""(?<!\d)(\d{1,3}):([0-5]\d)(?!\d)""")
    private val CLOCK_AM_PM_REGEX = Regex("""(?i)(?<!\d)\d{1,2}:[0-5]\d\s*(am|pm)\b""")
    private val HOUR_MIN_TEXT_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,2})\s*(?:h|hr|hrs|hour|hours|j|jam)\s*(\d{1,2})\s*(?:m|min|mins|mnt|menit)?\b"""
    )
    private val MIN_ONLY_TEXT_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3})\s*(?:min|mins|minute|minutes|mnt|menit)\b(?!\s*/\s*(?:km|mi))"""
    )

    // Pola pace
    private val PACE_QUOTE_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,2})\s*['’′]\s*([0-5]\d)\s*(?:["”″]|'')?(?:\s*/\s*(?:km|mi))?"""
    )
    private val PACE_SLASH_KM_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,2}):([0-5]\d)\s*(?:/\s*km|min\s*/\s*km|mnt\s*/\s*km)"""
    )
    private val PACE_LABELED_MS_REGEX = Regex(
        """(?i)\b(?:avg\.?\s*pace|pace)\b[^0-9\n]{0,12}(\d{1,2})[:'’′]([0-5]\d)"""
    )

    // Pola jarak
    private val DISTANCE_KM_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3}(?:[.,]\d{1,3})?)\s*(?:km|kilometer|kilometers)\b"""
    )
    private val DISTANCE_M_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3}(?:[.,]\d{3})+|\d{2,5})\s*(?:m|meter|meters)\b(?!\s*(?:in|nt|enit|ax|ph|i))"""
    )

    // Pola kalori
    private val CALORIES_UNIT_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,5}(?:[.,]\d{1,3})?)\s*(?:kcal|kkal|cals|cal|kal)\b"""
    )
    private val CALORIES_LABELED_REGEX = Regex(
        """(?i)\b(?:active\s*cal(?:ories)?|total\s*cal(?:ories)?|calories|calorie|kalori|kkal|burned)\b[^0-9\n]{0,12}(\d{1,5}(?:[.,]\d{1,3})?)"""
    )

    // Pola detak jantung
    private val HR_BPM_REGEX = Regex(
        """(?i)(?<!\d)(\d{2,3})\s*bpm\b"""
    )
    private val HR_LABELED_REGEX = Regex(
        """(?i)\b(?:avg\.?\s*hr|heart\s*rate|pulse|hr|detak\s*jantung|denyut|nadi)\b[^0-9\n]{0,12}(\d{2,3})\b"""
    )

    private val STANDALONE_NUMBER_REGEX = Regex("""(?<!\d)(\d{1,5}(?:[.,]\d{1,3})?)(?!\d)""")

    fun parse(rawText: String): OcrWorkoutDraft {
        val cleanedRaw = rawText.trim()
        if (cleanedRaw.isBlank()) {
            return OcrWorkoutDraft(
                rawText = "",
                sportName = "Lari",
                confidenceSummary = "Tidak ada teks terbaca. Silakan isi manual atau pindai ulang."
            )
        }

        val lines = cleanedRaw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val normalizedText = lines.joinToString("\n")

        val detectedSport = detectSportName(normalizedText)
        val explicitPaceSec = parsePaceSecPerKm(lines, normalizedText)
        val durationSeconds = parseDurationSeconds(lines, normalizedText)
        val distanceMeters = parseDistanceMeters(lines, normalizedText)
        val caloriesBurned = parseCalories(lines, normalizedText)
        val avgHeartRate = parseHeartRate(lines, normalizedText)

        val resolvedPaceSec = explicitPaceSec ?: computePaceSecPerKm(
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters
        )

        val draft = OcrWorkoutDraft(
            rawText = cleanedRaw,
            sportName = detectedSport,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            caloriesBurned = caloriesBurned,
            avgHeartRate = avgHeartRate,
            avgPaceSecPerKm = resolvedPaceSec
        )

        return draft.copy(
            confidenceSummary = buildConfidenceSummary(draft)
        )
    }

    fun computePaceSecPerKm(durationSeconds: Long?, distanceMeters: Double?): Int? {
        if (durationSeconds == null || durationSeconds <= 0L) return null
        if (distanceMeters == null || distanceMeters < 50.0) return null
        val distanceKm = distanceMeters / 1000.0
        val pace = (durationSeconds.toDouble() / distanceKm).roundToInt()
        return pace.takeIf { it in 90..3600 }
    }

    private fun detectSportName(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            "treadmill" in lower -> "Treadmill"
            "cycling" in lower ||
                "indoor bike" in lower ||
                "outdoor bike" in lower ||
                "bike" in lower ||
                "spin" in lower ||
                "sepeda" in lower -> "Bersepeda"

            "walk" in lower ||
                "jalan" in lower ||
                "hiking" in lower -> "Jalan"

            "gym" in lower ||
                "strength" in lower ||
                "weight" in lower ||
                "elliptical" in lower ||
                "rowing" in lower ||
                "hiit" in lower ||
                "crossfit" in lower ||
                "fitness" in lower -> "Gym"

            "run" in lower ||
                "lari" in lower ||
                "jog" in lower ||
                "marathon" in lower -> "Lari"

            else -> "Lari"
        }
    }

    private fun parseDurationSeconds(lines: List<String>, fullText: String): Long? {
        // 1. Prioritas tertinggi: baris dengan label Waktu/Time/Duration + HH:MM:SS atau MM:SS
        //    (baik di baris yang sama maupun di baris tepat setelah/sebelum label)
        for (i in lines.indices) {
            val line = lines[i]
            if (!DURATION_LABEL_REGEX.containsMatchIn(line)) continue
            if (PACE_LABEL_REGEX.containsMatchIn(line)) continue

            extractDurationFromLine(line)?.let { return it }
            if (i + 1 < lines.size) {
                val nextLine = lines[i + 1]
                if (!isPaceLine(nextLine)) {
                    extractDurationFromLine(nextLine)?.let { return it }
                }
            }
            if (i > 0) {
                val prevLine = lines[i - 1]
                if (!isPaceLine(prevLine) && !CLOCK_AM_PM_REGEX.containsMatchIn(prevLine)) {
                    extractDurationFromLine(prevLine)?.let { return it }
                }
            }
        }

        // 2. Pola HH:MM:SS di mana saja (sangat kecil kemungkinannya berupa jam dinding)
        HMS_REGEX.find(fullText)?.let { match ->
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val s = match.groupValues[3].toLongOrNull() ?: 0L
            val total = h * 3600L + m * 60L + s
            if (total > 0L) return total
        }

        // 3. Pola eksplisit "1h 20m" / "1j 20m" atau "45 min" / "45 mnt"
        HOUR_MIN_TEXT_REGEX.find(fullText)?.let { match ->
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val total = h * 3600L + m * 60L
            if (total > 0L) return total
        }

        MIN_ONLY_TEXT_REGEX.find(fullText)?.let { match ->
            val m = match.groupValues[1].toLongOrNull() ?: 0L
            if (m in 1L..600L) return m * 60L
        }

        // 4. Fallback MM:SS yang bukan pace dan bukan jam status bar (AM/PM atau baris jam paling atas)
        val msCandidates = mutableListOf<Pair<Int, Long>>()
        for (i in lines.indices) {
            val line = lines[i]
            if (isPaceLine(line) || CLOCK_AM_PM_REGEX.containsMatchIn(line)) continue
            MS_REGEX.findAll(line).forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val total = minutes * 60L + seconds
                if (total > 0L) {
                    msCandidates.add(i to total)
                }
            }
        }

        if (msCandidates.isEmpty()) return null
        // Jika ada lebih dari 1 kandidat MM:SS dan kandidat pertama berada di baris paling atas (baris 0)
        // yang sering kali adalah jam sistem smartwatch (mis. "09:41"), prioritaskan kandidat berikutnya.
        if (msCandidates.size > 1 && msCandidates.first().first == 0) {
            val firstLine = lines[0]
            val looksLikeStatusBarClock = firstLine.length <= 8 && !DURATION_LABEL_REGEX.containsMatchIn(firstLine)
            if (looksLikeStatusBarClock) {
                return msCandidates[1].second
            }
        }
        return msCandidates.first().second
    }

    private fun extractDurationFromLine(line: String): Long? {
        HMS_REGEX.find(line)?.let { match ->
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val s = match.groupValues[3].toLongOrNull() ?: 0L
            val total = h * 3600L + m * 60L + s
            if (total > 0L) return total
        }
        HOUR_MIN_TEXT_REGEX.find(line)?.let { match ->
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val total = h * 3600L + m * 60L
            if (total > 0L) return total
        }
        MIN_ONLY_TEXT_REGEX.find(line)?.let { match ->
            val m = match.groupValues[1].toLongOrNull() ?: 0L
            if (m in 1L..600L) return m * 60L
        }
        if (!isPaceLine(line) && !CLOCK_AM_PM_REGEX.containsMatchIn(line)) {
            MS_REGEX.find(line)?.let { match ->
                val m = match.groupValues[1].toLongOrNull() ?: 0L
                val s = match.groupValues[2].toLongOrNull() ?: 0L
                val total = m * 60L + s
                if (total > 0L) return total
            }
        }
        return null
    }

    private fun isPaceLine(line: String): Boolean {
        return PACE_LABEL_REGEX.containsMatchIn(line) ||
            PACE_SLASH_KM_REGEX.containsMatchIn(line) ||
            line.contains("/km", ignoreCase = true) ||
            line.contains("/mi", ignoreCase = true)
    }

    private fun parseDistanceMeters(lines: List<String>, fullText: String): Double? {
        // 1. Pola eksplisit km ("5.25 km", "5,25 km") — hindari "/km"
        DISTANCE_KM_REGEX.findAll(fullText).forEach { match ->
            val startIndex = match.range.first
            val prefix = if (startIndex > 0) fullText.substring(maxOf(0, startIndex - 3), startIndex) else ""
            if (!prefix.contains('/') && !prefix.contains(':') && !prefix.contains('\'')) {
                val km = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = false)
                if (km != null && km > 0.0 && km <= 300.0) {
                    return km * 1000.0
                }
            }
        }

        // 2. Pola eksplisit meter ("3500 m", "3.500 m")
        DISTANCE_M_REGEX.findAll(fullText).forEach { match ->
            val meters = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)
            if (meters != null && meters >= 50.0 && meters <= 300_000.0) {
                return meters
            }
        }

        // 3. Label Distance / Jarak diikuti angka pada baris yang sama atau baris berikutnya (asumsi km)
        for (i in lines.indices) {
            val line = lines[i]
            if (!DISTANCE_LABEL_REGEX.containsMatchIn(line)) continue
            val candidateTexts = buildList {
                add(line.substringAfter(DISTANCE_LABEL_REGEX.find(line)?.value.orEmpty(), ""))
                if (i + 1 < lines.size) add(lines[i + 1])
            }
            for (candidate in candidateTexts) {
                val numMatch = STANDALONE_NUMBER_REGEX.find(candidate) ?: continue
                val value = parseFlexibleDecimal(numMatch.groupValues[1], allowThousandDot = false)
                if (value != null && value > 0.0) {
                    return if (value <= 150.0) value * 1000.0 else value
                }
            }
        }

        return null
    }

    private fun parseCalories(lines: List<String>, fullText: String): Int? {
        // 1. Pola satuan eksplisit: "320 kcal", "320 kkal", "320 cal"
        CALORIES_UNIT_REGEX.find(fullText)?.let { match ->
            val value = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)?.roundToInt()
            if (value != null && value in 5..15_000) return value
        }

        // 2. Pola label satu baris: "Calories 320", "Kalori: 320"
        CALORIES_LABELED_REGEX.find(fullText)?.let { match ->
            val value = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)?.roundToInt()
            if (value != null && value in 5..15_000) return value
        }

        // 3. Pola multi-baris: baris label "Calories"/"Kalori" diikuti angka di baris berikutnya atau sebelumnya
        for (i in lines.indices) {
            val line = lines[i]
            if (!CALORIES_LABEL_REGEX.containsMatchIn(line)) continue
            if (i + 1 < lines.size) {
                extractIntegerMetric(lines[i + 1], 5..15_000)?.let { return it }
            }
            if (i > 0) {
                extractIntegerMetric(lines[i - 1], 5..15_000)?.let { return it }
            }
        }

        return null
    }

    private fun parseHeartRate(lines: List<String>, fullText: String): Int? {
        // 1. Pola satuan eksplisit: "142 bpm"
        HR_BPM_REGEX.find(fullText)?.let { match ->
            val bpm = match.groupValues[1].toIntOrNull()
            if (bpm != null && bpm in 35..230) return bpm
        }

        // 2. Pola label satu baris: "HR 142", "Pulse 142", "Avg HR: 142"
        HR_LABELED_REGEX.find(fullText)?.let { match ->
            val bpm = match.groupValues[1].toIntOrNull()
            if (bpm != null && bpm in 35..230) return bpm
        }

        // 3. Pola multi-baris: baris label "Heart Rate"/"HR"/"Pulse" + angka di baris sebelah
        for (i in lines.indices) {
            val line = lines[i]
            if (!HEART_RATE_LABEL_REGEX.containsMatchIn(line)) continue
            if (i + 1 < lines.size) {
                extractIntegerMetric(lines[i + 1], 35..230)?.let { return it }
            }
            if (i > 0) {
                extractIntegerMetric(lines[i - 1], 35..230)?.let { return it }
            }
        }

        return null
    }

    private fun parsePaceSecPerKm(lines: List<String>, fullText: String): Int? {
        // 1. Pola "5'30"" atau "5'30"/km"
        PACE_QUOTE_REGEX.find(fullText)?.let { match ->
            val min = match.groupValues[1].toIntOrNull() ?: 0
            val sec = match.groupValues[2].toIntOrNull() ?: 0
            val total = min * 60 + sec
            if (total in 90..1800) return total
        }

        // 2. Pola "5:30 /km" atau "5:30/km"
        PACE_SLASH_KM_REGEX.find(fullText)?.let { match ->
            val min = match.groupValues[1].toIntOrNull() ?: 0
            val sec = match.groupValues[2].toIntOrNull() ?: 0
            val total = min * 60 + sec
            if (total in 90..1800) return total
        }

        // 3. Pola berlabel "Pace 5:30" (satu baris atau multi-baris)
        PACE_LABELED_MS_REGEX.find(fullText)?.let { match ->
            val min = match.groupValues[1].toIntOrNull() ?: 0
            val sec = match.groupValues[2].toIntOrNull() ?: 0
            val total = min * 60 + sec
            if (total in 90..1800) return total
        }

        for (i in lines.indices) {
            if (!PACE_LABEL_REGEX.containsMatchIn(lines[i])) continue
            if (i + 1 < lines.size) {
                MS_REGEX.find(lines[i + 1])?.let { match ->
                    val min = match.groupValues[1].toIntOrNull() ?: 0
                    val sec = match.groupValues[2].toIntOrNull() ?: 0
                    val total = min * 60 + sec
                    if (total in 90..1800) return total
                }
            }
        }

        return null
    }

    private fun extractIntegerMetric(line: String, validRange: IntRange): Int? {
        if (line.contains(':') || line.contains('/')) return null
        val match = STANDALONE_NUMBER_REGEX.find(line) ?: return null
        val value = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)?.roundToInt()
        return value?.takeIf { it in validRange }
    }

    private fun parseFlexibleDecimal(raw: String, allowThousandDot: Boolean): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val hasDot = '.' in trimmed
        val hasComma = ',' in trimmed

        val normalized = when {
            hasDot && hasComma -> {
                val lastDot = trimmed.lastIndexOf('.')
                val lastComma = trimmed.lastIndexOf(',')
                if (lastComma > lastDot) {
                    // Format Indonesia/Eropa: "1.250,5"
                    trimmed.replace(".", "").replace(',', '.')
                } else {
                    // Format Inggris: "1,250.5"
                    trimmed.replace(",", "")
                }
            }

            hasComma -> {
                val parts = trimmed.split(',')
                if (allowThousandDot && parts.size == 2 && parts[1].length == 3) {
                    // Contoh "3,500 m" atau "1,200 kcal"
                    trimmed.replace(",", "")
                } else {
                    // Contoh "5,25 km"
                    trimmed.replace(',', '.')
                }
            }

            hasDot -> {
                val parts = trimmed.split('.')
                if (allowThousandDot && parts.size == 2 && parts[1].length == 3) {
                    // Contoh "3.500 m" atau "1.200 kcal"
                    trimmed.replace(".", "")
                } else {
                    trimmed
                }
            }

            else -> trimmed
        }

        return normalized.toDoubleOrNull()
    }

    private fun buildConfidenceSummary(draft: OcrWorkoutDraft): String {
        val count = draft.detectedMetricsCount
        return when (count) {
            4 -> "4 dari 4 metrik utama terdeteksi otomatis. Periksa sebelum menyimpan."
            3 -> "3 dari 4 metrik utama terdeteksi otomatis. Anda dapat melengkapi sisanya."
            2 -> "2 dari 4 metrik terdeteksi. Silakan lengkapi atau koreksi metrik lainnya."
            1 -> "1 dari 4 metrik terdeteksi. Lengkapi data lainnya secara manual."
            else -> "Metrik belum terbaca otomatis. Periksa teks mentah atau isi secara manual."
        }
    }
}

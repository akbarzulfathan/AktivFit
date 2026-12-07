package com.example.aktivfit.data.ocr

import com.example.aktivfit.domain.model.OcrWorkoutDraft
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Parser Kotlin murni (tanpa dependensi Android) untuk mengekstrak metrik olahraga dari teks OCR
 * layar smartwatch, aplikasi kebugaran (Huawei Health, Strava, dll.), treadmill, atau sepeda statis.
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
        """(?i)\b(calories|calorie|active\s*cal(?:ories)?|total\s*cal(?:ories)?|kalori\s*aktif|total\s*kalori|kalori\s*total|kalori|kkal|burned|energi|energy)\b"""
    )
    private val TOTAL_CALORIES_LABEL_REGEX = Regex(
        """(?i)\b(total\s*kalori|kalori\s*total|total\s*cal(?:ories)?)\b"""
    )
    private val ACTIVE_CALORIES_LABEL_REGEX = Regex(
        """(?i)\b(kalori\s*aktif|active\s*cal(?:ories)?)\b"""
    )
    private val HEART_RATE_LABEL_REGEX = Regex(
        """(?i)\b(avg\.?\s*hr|heart\s*rate|pulse|hr|detak\s*jantung|detak|denyut\s*jantung|denyut|nadi)\b"""
    )
    private val AVG_HR_KEYWORD_REGEX = Regex(
        """(?i)\b(rerata|rata[\s-]*rata|avg\.?|average|mean)\b"""
    )
    private val MAX_OR_MIN_HR_KEYWORD_REGEX = Regex(
        """(?i)\b(maksimum|maks\.?|max\.?|maximum|peak|puncak|minimum|min\.?|istirahat|resting)\b"""
    )
    private val PACE_LABEL_REGEX = Regex(
        """(?i)\b(avg\.?\s*pace|pace)\b"""
    )
    private val SPEED_LABEL_REGEX = Regex(
        """(?i)\b(kecepatan|speed|avg\.?\s*speed|max\.?\s*speed)\b"""
    )
    private val ELEVATION_KEYWORD_REGEX = Regex(
        """(?i)\b(ketinggian|turun|naik|elevasi|elevation|gain|loss|altitude|ascent|descent|climb)\b"""
    )
    private val DATE_TOKEN_REGEX = Regex(
        """(?<!\d)(?:\d{1,2}[/-]\d{1,2}[/-]\d{2,4}|\d{4}[/-]\d{1,2}[/-]\d{1,2})(?!\d)"""
    )
    private val DATE_WITH_TIME_REGEX = Regex(
        """(?<!\d)\d{1,2}[/-]\d{1,2}[/-]\d{2,4}[\s,.-]+\d{1,2}[:.]\d{2}(?!\d)"""
    )

    // Pola durasi: 3 segmen fleksibel (titik dua maupun titik, mis. 00:23.06, 01:05:30, 00.23.06)
    private val HMS_REGEX = Regex("""(?<!\d)(\d{1,2})[:.]([0-5]\d)[:.]([0-5]\d)(?!\d)""")
    private val MS_REGEX = Regex("""(?<!\d)(\d{1,3}):([0-5]\d)(?!\d)""")
    private val CLOCK_AM_PM_REGEX = Regex("""(?i)(?<!\d)\d{1,2}[:.][0-5]\d\s*(am|pm)\b""")
    private val STATUS_BAR_CLOCK_REGEX = Regex("""^\s*([01]?\d|2[0-3])[:.][0-5]\d\s*$""")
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

    // Pola jarak: dukung km sebaris maupun tepat di baris berikutnya, dan kecualikan kecepatan (km/j, km/h, kmh)
    private val DISTANCE_KM_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3}(?:[.,]\d{1,3})?)[ \t]*(?:\r?\n[ \t]*)?(?<!/)(?:km|kilometer|kilometers)\b(?![ \t]*/[ \t]*(?:j|h|jam|hr)\b)(?![ \t]+(?:j|h|jam|hr)\b)"""
    )
    private val SPEED_UNIT_REGEX = Regex(
        """(?i)\b(?:km\s*/\s*(?:j|h|jam|hr)|kmh|kph|mph|m\s*/\s*s)\b"""
    )
    private val DISTANCE_M_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3}(?:[.,]\d{3})+|\d{1,5}(?:[.,]\d{1,2})?)\s*(?:m|meter|meters)\b(?!\s*(?:/|in|nt|enit|ax|ph|i))"""
    )

    // Pola kalori
    private val CALORIES_UNIT_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,5}(?:[.,]\d{1,3})?)\s*(?:kcal|kkal|cals|cal|kal)\b"""
    )
    private val CALORIES_LABELED_REGEX = Regex(
        """(?i)\b(?:total\s*kalori|kalori\s*total|kalori\s*aktif|active\s*cal(?:ories)?|total\s*cal(?:ories)?|calories|calorie|kalori|kkal|burned)\b[^0-9\n]{0,12}(\d{1,5}(?:[.,]\d{1,3})?)"""
    )

    // Pola detak jantung
    private val HR_BPM_REGEX = Regex(
        """(?i)(?<!\d)(\d{2,3})\s*bpm\b"""
    )
    private val HR_LABELED_REGEX = Regex(
        """(?i)\b(?:avg\.?\s*hr|heart\s*rate|pulse|hr|detak\s*jantung|denyut\s*jantung|denyut|nadi)\b[^0-9\n]{0,16}(\d{2,3})\b"""
    )

    private val STANDALONE_NUMBER_REGEX = Regex("""(?<!\d)(\d{1,5}(?:[.,]\d{1,3})?)(?!\d)""")
    private val STANDALONE_DECIMAL_LINE_REGEX = Regex("""^\s*(\d{1,3})([.,])(\d{1,2})\s*$""")
    private val SPEED_KMH_VALUE_REGEX = Regex(
        """(?i)(?<!\d)(\d{1,3}(?:[.,]\d{1,2})?)\s*(?:km\s*/\s*(?:j|h|jam|hr)|kmh|kph)\b"""
    )
    private val MAX_SPEED_KEYWORD_REGEX = Regex(
        """(?i)\b(maksimum|maks\.?|max\.?|maximum|top|peak|puncak)\b"""
    )

    private const val MIN_FALLBACK_DISTANCE_KM = 0.1
    private const val MAX_FALLBACK_DISTANCE_KM = 250.0
    private const val TOP_LINES_FALLBACK_LIMIT = 4

    private data class ScoredMetric(
        val priority: Int,
        val order: Int,
        val value: Int
    )

    private data class ScoredDoubleMetric(
        val priority: Int,
        val order: Int,
        val value: Double
    )

    fun parse(
        rawText: String,
        heroNumericLine: String? = null
    ): OcrWorkoutDraft {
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
        val distanceMeters = parseDistanceMeters(
            lines = lines,
            fullText = normalizedText,
            heroNumericLine = heroNumericLine,
            durationSeconds = durationSeconds
        )
        val caloriesBurned = parseCalories(lines)
        val avgHeartRate = parseHeartRate(lines)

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
        // 1. Prioritas tertinggi: baris dengan label Durasi/Duration/Waktu/Time
        //    (baik di baris yang sama maupun di baris tepat setelah/sebelum label)
        for (i in lines.indices) {
            val line = lines[i]
            if (!DURATION_LABEL_REGEX.containsMatchIn(line)) continue
            if (isPaceOrSpeedLine(line)) continue

            extractDurationFromLine(line)?.let { return it }
            if (i + 1 < lines.size) {
                val nextLine = lines[i + 1]
                if (!isPaceOrSpeedLine(nextLine) && !isDateOrTimestampLine(nextLine)) {
                    extractDurationFromLine(nextLine)?.let { return it }
                }
            }
            if (i > 0) {
                val prevLine = lines[i - 1]
                if (!isPaceOrSpeedLine(prevLine) &&
                    !CLOCK_AM_PM_REGEX.containsMatchIn(prevLine) &&
                    !isDateOrTimestampLine(prevLine)
                ) {
                    extractDurationFromLine(prevLine)?.let { return it }
                }
            }
        }

        // 2. Pola 3 segmen HH:MM:SS / HH:MM.SS / HH.MM.SS di mana saja (hindari baris tanggal/pace)
        for (line in lines) {
            if (isPaceOrSpeedLine(line) || isDateOrTimestampLine(line)) continue
            extractHmsDuration(line)?.let { return it }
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

        // 4. Fallback MM:SS (hanya titik dua, bukan titik seperti jam "21.07" atau angka desimal)
        //    yang bukan pace, bukan tanggal/jam perangkat, dan bukan jam status bar paling atas.
        val msCandidates = mutableListOf<Pair<Int, Long>>()
        for (i in lines.indices) {
            val line = lines[i]
            if (isPaceOrSpeedLine(line) ||
                CLOCK_AM_PM_REGEX.containsMatchIn(line) ||
                isDateOrTimestampLine(line)
            ) {
                continue
            }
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
        if (msCandidates.size > 1 && msCandidates.first().first == 0) {
            val firstLine = lines[0]
            val looksLikeStatusBarClock =
                STATUS_BAR_CLOCK_REGEX.matches(firstLine) &&
                    !DURATION_LABEL_REGEX.containsMatchIn(firstLine)
            if (looksLikeStatusBarClock) {
                return msCandidates[1].second
            }
        }
        return msCandidates.first().second
    }

    private fun extractHmsDuration(line: String): Long? {
        val match = HMS_REGEX.find(line) ?: return null
        val h = match.groupValues[1].toLongOrNull() ?: 0L
        val m = match.groupValues[2].toLongOrNull() ?: 0L
        val s = match.groupValues[3].toLongOrNull() ?: 0L
        val total = h * 3600L + m * 60L + s
        return total.takeIf { it > 0L }
    }

    private fun extractDurationFromLine(line: String): Long? {
        extractHmsDuration(line)?.let { return it }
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
        if (!isPaceOrSpeedLine(line) &&
            !CLOCK_AM_PM_REGEX.containsMatchIn(line) &&
            !isDateOrTimestampLine(line)
        ) {
            MS_REGEX.find(line)?.let { match ->
                val m = match.groupValues[1].toLongOrNull() ?: 0L
                val s = match.groupValues[2].toLongOrNull() ?: 0L
                val total = m * 60L + s
                if (total > 0L) return total
            }
        }
        return null
    }

    private fun isPaceOrSpeedLine(line: String): Boolean {
        return PACE_LABEL_REGEX.containsMatchIn(line) ||
            SPEED_LABEL_REGEX.containsMatchIn(line) ||
            PACE_SLASH_KM_REGEX.containsMatchIn(line) ||
            SPEED_UNIT_REGEX.containsMatchIn(line) ||
            line.contains("/km", ignoreCase = true) ||
            line.contains("/mi", ignoreCase = true)
    }

    private fun isDateOrTimestampLine(line: String): Boolean {
        return DATE_TOKEN_REGEX.containsMatchIn(line) || DATE_WITH_TIME_REGEX.containsMatchIn(line)
    }

    private fun parseDistanceMeters(
        lines: List<String>,
        fullText: String,
        heroNumericLine: String?,
        durationSeconds: Long?
    ): Double? {
        // 1. Pola eksplisit km sebaris maupun lintas 1 baris ("7,54 km", "7,54\nkm")
        //    Wajib mengecualikan kecepatan ("km/j", "km/h", "kmh") dan pace ("/km")
        DISTANCE_KM_REGEX.findAll(fullText).forEach { match ->
            val startIndex = match.range.first
            val prefix = if (startIndex > 0) fullText.substring(maxOf(0, startIndex - 3), startIndex) else ""
            if (prefix.contains('/') || prefix.contains(':') || prefix.contains('\'')) {
                return@forEach
            }

            val lineIndex = lineIndexAtCharOffset(fullText, startIndex)
            val currentLine = lines.getOrNull(lineIndex).orEmpty()
            val prevLine = lines.getOrNull(lineIndex - 1).orEmpty()

            if (SPEED_UNIT_REGEX.containsMatchIn(currentLine)) return@forEach
            val isSpeedContext = (SPEED_LABEL_REGEX.containsMatchIn(currentLine) ||
                SPEED_LABEL_REGEX.containsMatchIn(prevLine)) &&
                !DISTANCE_LABEL_REGEX.containsMatchIn(currentLine) &&
                !DISTANCE_LABEL_REGEX.containsMatchIn(prevLine)
            if (isSpeedContext) return@forEach

            val km = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = false)
            if (km != null && km > 0.0 && km <= 300.0) {
                return km * 1000.0
            }
        }

        // 2. Pola eksplisit meter ("3500 m", "3.500 m") per baris — WAJIB abaikan elevasi/ketinggian
        for (i in lines.indices) {
            val line = lines[i]
            val prevLine = lines.getOrNull(i - 1).orEmpty()
            if (ELEVATION_KEYWORD_REGEX.containsMatchIn(line) ||
                ELEVATION_KEYWORD_REGEX.containsMatchIn(prevLine)
            ) {
                continue
            }
            if (SPEED_UNIT_REGEX.containsMatchIn(line)) continue

            DISTANCE_M_REGEX.findAll(line).forEach { match ->
                val meters = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)
                if (meters != null && meters >= 50.0 && meters <= 300_000.0) {
                    return meters
                }
            }
        }

        // 3. Label Distance / Jarak diikuti angka pada baris yang sama atau baris berikutnya (asumsi km)
        for (i in lines.indices) {
            val line = lines[i]
            if (!DISTANCE_LABEL_REGEX.containsMatchIn(line)) continue
            if (ELEVATION_KEYWORD_REGEX.containsMatchIn(line)) continue
            val candidateTexts = buildList {
                add(line.substringAfter(DISTANCE_LABEL_REGEX.find(line)?.value.orEmpty(), ""))
                if (i + 1 < lines.size) add(lines[i + 1])
            }
            for (candidate in candidateTexts) {
                if (SPEED_UNIT_REGEX.containsMatchIn(candidate) ||
                    ELEVATION_KEYWORD_REGEX.containsMatchIn(candidate)
                ) {
                    continue
                }
                val numMatch = STANDALONE_NUMBER_REGEX.find(candidate) ?: continue
                val value = parseFlexibleDecimal(numMatch.groupValues[1], allowThousandDot = false)
                if (value != null && value > 0.0) {
                    return if (value <= 150.0) value * 1000.0 else value
                }
            }
        }

        // Fallback 1: Kandidat angka utama (Hero Metric) dari ML Kit saat satuan "km" terlewat
        parseHeroDistanceKm(heroNumericLine)?.let { km ->
            return km * 1000.0
        }

        // Fallback 2: Angka desimal standalone di 4 baris teratas (prioritas format koma seperti "7,54")
        parseTopLinesStandaloneDistanceKm(lines)?.let { km ->
            return km * 1000.0
        }

        // Fallback 3: Estimasi otomatis Kecepatan rata-rata (km/j atau km/h) × Durasi
        estimateDistanceKmFromSpeedAndDuration(lines, durationSeconds)?.let { km ->
            return km * 1000.0
        }

        return null
    }

    private fun parseHeroDistanceKm(heroNumericLine: String?): Double? {
        val candidate = heroNumericLine?.trim().orEmpty()
        if (candidate.isEmpty()) return null
        if (isDisallowedDistanceFallbackLine(candidate)) return null

        val match = STANDALONE_DECIMAL_LINE_REGEX.matchEntire(candidate) ?: return null
        val rawNumber = "${match.groupValues[1]}${match.groupValues[2]}${match.groupValues[3]}"
        val km = parseFlexibleDecimal(rawNumber, allowThousandDot = false) ?: return null
        return km.takeIf { it in MIN_FALLBACK_DISTANCE_KM..MAX_FALLBACK_DISTANCE_KM }
    }

    private fun parseTopLinesStandaloneDistanceKm(lines: List<String>): Double? {
        val topLines = lines.take(TOP_LINES_FALLBACK_LIMIT)
        val candidates = mutableListOf<ScoredDoubleMetric>()

        for (i in topLines.indices) {
            val line = topLines[i]
            val prevLine = lines.getOrNull(i - 1).orEmpty()

            if (isDisallowedDistanceFallbackLine(line)) continue
            if (isNonDistanceMetricLabelLine(prevLine)) continue

            val match = STANDALONE_DECIMAL_LINE_REGEX.matchEntire(line) ?: continue
            val integerPart = match.groupValues[1]
            val separator = match.groupValues[2]
            val fractionPart = match.groupValues[3]

            // Hindari salah tafsir jam 24-jam berformat titik di baris paling atas (mis. "09.41" / "21.07")
            if (separator == "." && i == 0 && integerPart.length == 2 && fractionPart.length == 2) {
                val hours = integerPart.toIntOrNull()
                val minutes = fractionPart.toIntOrNull()
                if (hours != null && hours in 0..23 && minutes != null && minutes in 0..59) {
                    continue
                }
            }

            val km = parseFlexibleDecimal("$integerPart$separator$fractionPart", allowThousandDot = false)
                ?: continue
            if (km !in MIN_FALLBACK_DISTANCE_KM..MAX_FALLBACK_DISTANCE_KM) continue

            val priority = when {
                separator == "," -> 1 // Prioritas tertinggi: format desimal koma Indonesia ("7,54")
                fractionPart.length == 2 -> 2 // Desimal 2 digit bertitik ("7.54")
                else -> 3
            }
            candidates.add(ScoredDoubleMetric(priority = priority, order = i, value = km))
        }

        return candidates
            .minWithOrNull(compareBy<ScoredDoubleMetric> { it.priority }.thenBy { it.order })
            ?.value
    }

    private fun estimateDistanceKmFromSpeedAndDuration(
        lines: List<String>,
        durationSeconds: Long?
    ): Double? {
        if (durationSeconds == null || durationSeconds <= 0L) return null

        val speedCandidates = mutableListOf<ScoredDoubleMetric>()
        var order = 0

        for (i in lines.indices) {
            val line = lines[i]
            val prevLine = lines.getOrNull(i - 1).orEmpty()

            val isMaxSpeedContext = MAX_SPEED_KEYWORD_REGEX.containsMatchIn(line) ||
                (MAX_SPEED_KEYWORD_REGEX.containsMatchIn(prevLine) &&
                    SPEED_LABEL_REGEX.containsMatchIn(prevLine))
            if (isMaxSpeedContext) continue

            val isAvgSpeedContext = AVG_HR_KEYWORD_REGEX.containsMatchIn(line) ||
                (AVG_HR_KEYWORD_REGEX.containsMatchIn(prevLine) &&
                    SPEED_LABEL_REGEX.containsMatchIn(prevLine))
            val isSpeedLabelContext = SPEED_LABEL_REGEX.containsMatchIn(line) ||
                SPEED_LABEL_REGEX.containsMatchIn(prevLine)

            SPEED_KMH_VALUE_REGEX.findAll(line).forEach { match ->
                val speedKmh = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = false)
                    ?: return@forEach
                if (speedKmh !in 1.0..120.0) return@forEach
                val priority = when {
                    isAvgSpeedContext -> 1
                    isSpeedLabelContext -> 2
                    else -> 3
                }
                speedCandidates.add(
                    ScoredDoubleMetric(
                        priority = priority,
                        order = order++,
                        value = speedKmh
                    )
                )
            }
        }

        val averageSpeedKmh = speedCandidates
            .minWithOrNull(compareBy<ScoredDoubleMetric> { it.priority }.thenBy { it.order })
            ?.value ?: return null

        val estimatedKm = averageSpeedKmh * (durationSeconds.toDouble() / 3600.0)
        return estimatedKm.takeIf { it in MIN_FALLBACK_DISTANCE_KM..MAX_FALLBACK_DISTANCE_KM }
    }

    private fun isDisallowedDistanceFallbackLine(line: String): Boolean {
        return line.contains(':') ||
            line.contains('/') ||
            isDateOrTimestampLine(line) ||
            CLOCK_AM_PM_REGEX.containsMatchIn(line) ||
            isPaceOrSpeedLine(line) ||
            ELEVATION_KEYWORD_REGEX.containsMatchIn(line) ||
            CALORIES_LABEL_REGEX.containsMatchIn(line) ||
            CALORIES_UNIT_REGEX.containsMatchIn(line) ||
            HEART_RATE_LABEL_REGEX.containsMatchIn(line) ||
            HR_BPM_REGEX.containsMatchIn(line) ||
            DURATION_LABEL_REGEX.containsMatchIn(line)
    }

    private fun isNonDistanceMetricLabelLine(line: String): Boolean {
        if (line.isBlank()) return false
        return SPEED_LABEL_REGEX.containsMatchIn(line) ||
            ELEVATION_KEYWORD_REGEX.containsMatchIn(line) ||
            CALORIES_LABEL_REGEX.containsMatchIn(line) ||
            HEART_RATE_LABEL_REGEX.containsMatchIn(line) ||
            DURATION_LABEL_REGEX.containsMatchIn(line) ||
            PACE_LABEL_REGEX.containsMatchIn(line)
    }

    private fun parseCalories(lines: List<String>): Int? {
        val candidates = mutableListOf<ScoredMetric>()
        var order = 0

        fun addCandidate(priority: Int, rawValue: Int?) {
            if (rawValue != null && rawValue in 5..15_000) {
                candidates.add(ScoredMetric(priority = priority, order = order++, value = rawValue))
            }
        }

        for (i in lines.indices) {
            val line = lines[i]
            val prevLine = lines.getOrNull(i - 1).orEmpty()
            val combinedContext = "$prevLine $line"

            val isTotalContext = TOTAL_CALORIES_LABEL_REGEX.containsMatchIn(line) ||
                TOTAL_CALORIES_LABEL_REGEX.containsMatchIn(prevLine)
            val isActiveContext = !isTotalContext && (
                ACTIVE_CALORIES_LABEL_REGEX.containsMatchIn(line) ||
                    ACTIVE_CALORIES_LABEL_REGEX.containsMatchIn(prevLine)
                )

            // 1. Nilai dengan satuan eksplisit kcal/kkal/cal/kal di baris ini
            CALORIES_UNIT_REGEX.findAll(line).forEach { match ->
                val value = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)?.roundToInt()
                val priority = when {
                    isTotalContext -> 1
                    isActiveContext -> 3
                    else -> 2
                }
                addCandidate(priority, value)
            }

            // 2. Pola label + angka pada satu baris yang sama (mis. "Total kalori 212", "Calories 520")
            CALORIES_LABELED_REGEX.find(line)?.let { match ->
                val value = parseFlexibleDecimal(match.groupValues[1], allowThousandDot = true)?.roundToInt()
                val priority = when {
                    TOTAL_CALORIES_LABEL_REGEX.containsMatchIn(line) -> 1
                    ACTIVE_CALORIES_LABEL_REGEX.containsMatchIn(line) -> 3
                    else -> 2
                }
                addCandidate(priority, value)
            }

            // 3. Pola multi-baris: baris ini label kalori dan baris berikutnya angka tanpa satuan
            if (CALORIES_LABEL_REGEX.containsMatchIn(line)) {
                val labelPriority = when {
                    TOTAL_CALORIES_LABEL_REGEX.containsMatchIn(line) -> 1
                    ACTIVE_CALORIES_LABEL_REGEX.containsMatchIn(line) -> 3
                    else -> 2
                }
                if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1]
                    if (!CALORIES_UNIT_REGEX.containsMatchIn(nextLine)) {
                        extractIntegerMetric(nextLine, 5..15_000)?.let {
                            addCandidate(labelPriority, it)
                        }
                    }
                }
                if (i > 0 && !CALORIES_LABEL_REGEX.containsMatchIn(prevLine) &&
                    !CALORIES_UNIT_REGEX.containsMatchIn(prevLine) &&
                    !isDateOrTimestampLine(prevLine) &&
                    !SPEED_UNIT_REGEX.containsMatchIn(prevLine) &&
                    !ELEVATION_KEYWORD_REGEX.containsMatchIn(combinedContext)
                ) {
                    extractIntegerMetric(prevLine, 5..15_000)?.let {
                        addCandidate(labelPriority + 2, it)
                    }
                }
            }
        }

        return candidates
            .minWithOrNull(compareBy<ScoredMetric> { it.priority }.thenBy { it.order })
            ?.value
    }

    private fun parseHeartRate(lines: List<String>): Int? {
        val candidates = mutableListOf<ScoredMetric>()
        var order = 0

        fun addCandidate(priority: Int, bpm: Int?) {
            if (bpm != null && bpm in 35..230) {
                candidates.add(ScoredMetric(priority = priority, order = order++, value = bpm))
            }
        }

        for (i in lines.indices) {
            val line = lines[i]
            val prevLine = lines.getOrNull(i - 1).orEmpty()

            val isMaxOrMinContext = MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(line) ||
                (MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(prevLine) &&
                    HEART_RATE_LABEL_REGEX.containsMatchIn(prevLine))
            val isAvgContext = !isMaxOrMinContext && (
                AVG_HR_KEYWORD_REGEX.containsMatchIn(line) ||
                    (AVG_HR_KEYWORD_REGEX.containsMatchIn(prevLine) &&
                        HEART_RATE_LABEL_REGEX.containsMatchIn(prevLine))
                )

            // 1. Pola satuan eksplisit "143 bpm"
            HR_BPM_REGEX.findAll(line).forEach { match ->
                val bpm = match.groupValues[1].toIntOrNull()
                val priority = when {
                    isAvgContext -> 1
                    isMaxOrMinContext -> 4
                    else -> 2
                }
                addCandidate(priority, bpm)
            }

            // 2. Pola label satu baris: "Avg HR 143", "Pulse 138", "HR 148"
            HR_LABELED_REGEX.find(line)?.let { match ->
                val bpm = match.groupValues[1].toIntOrNull()
                val priority = when {
                    AVG_HR_KEYWORD_REGEX.containsMatchIn(line) &&
                        !MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(line) -> 1
                    MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(line) -> 4
                    else -> 2
                }
                addCandidate(priority, bpm)
            }

            // 3. Pola multi-baris: baris label "Rerata denyut jantung" / "Heart Rate" + angka di baris sebelah
            if (HEART_RATE_LABEL_REGEX.containsMatchIn(line)) {
                val labelPriority = when {
                    AVG_HR_KEYWORD_REGEX.containsMatchIn(line) &&
                        !MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(line) -> 1
                    MAX_OR_MIN_HR_KEYWORD_REGEX.containsMatchIn(line) -> 4
                    else -> 2
                }
                if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1]
                    if (!HR_BPM_REGEX.containsMatchIn(nextLine)) {
                        extractIntegerMetric(nextLine, 35..230)?.let {
                            addCandidate(labelPriority, it)
                        }
                    }
                }
                if (i > 0 && !HEART_RATE_LABEL_REGEX.containsMatchIn(prevLine) &&
                    !HR_BPM_REGEX.containsMatchIn(prevLine) &&
                    !isDateOrTimestampLine(prevLine)
                ) {
                    extractIntegerMetric(prevLine, 35..230)?.let {
                        addCandidate(labelPriority + 2, it)
                    }
                }
            }
        }

        return candidates
            .minWithOrNull(compareBy<ScoredMetric> { it.priority }.thenBy { it.order })
            ?.value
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

    private fun lineIndexAtCharOffset(text: String, charOffset: Int): Int {
        var lineIndex = 0
        val limit = charOffset.coerceAtMost(text.length)
        for (idx in 0 until limit) {
            if (text[idx] == '\n') lineIndex++
        }
        return lineIndex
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

package com.example.aktivfit.ui.screens.ocr

import android.net.Uri
import com.example.aktivfit.data.ocr.OcrWorkoutParser
import java.util.Locale

/**
 * Fase alur layar Smart OCR Scan.
 */
enum class OcrScanPhase {
    CAMERA,
    REVIEW
}

/**
 * State immutable untuk fitur Smart OCR Scan (Sesi 7).
 */
data class OcrScanUiState(
    val phase: OcrScanPhase = OcrScanPhase.CAMERA,
    val isProcessingOcr: Boolean = false,
    val isSaving: Boolean = false,
    val isSavedSuccess: Boolean = false,
    val isFlashEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val cameraUnavailableMessage: String? = null,
    val capturedImageUri: Uri? = null,
    val rawText: String = "",
    val detectedMetricsCount: Int = 0,
    val confidenceSummary: String = "",
    val selectedSportName: String = "Lari",
    val durationMinutesInput: String = "",
    val durationSecondsInput: String = "",
    val distanceKmInput: String = "",
    val caloriesInput: String = "",
    val heartRateInput: String = "",
    val explicitPaceSecPerKm: Int? = null,
    val isRawTextExpanded: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val messageNonce: Long = 0L
) {
    val parsedDurationSeconds: Long
        get() {
            val mins = durationMinutesInput.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val secs = durationSecondsInput.trim().toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
            return mins * 60L + secs
        }

    val parsedDistanceMeters: Double
        get() {
            val normalized = distanceKmInput.trim().replace(',', '.')
            val km = normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            return km * 1000.0
        }

    val parsedCalories: Int
        get() = caloriesInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0

    val parsedHeartRate: Int?
        get() = heartRateInput.trim().toIntOrNull()?.takeIf { it in 35..230 }

    val resolvedPaceSecPerKm: Int
        get() = OcrWorkoutParser.computePaceSecPerKm(
            durationSeconds = parsedDurationSeconds.takeIf { it > 0L },
            distanceMeters = parsedDistanceMeters.takeIf { it > 0.0 }
        ) ?: explicitPaceSecPerKm ?: 0

    val formattedPaceDisplay: String?
        get() {
            val paceSec = resolvedPaceSecPerKm
            if (paceSec <= 0) return null
            val min = paceSec / 60
            val sec = paceSec % 60
            return String.format(Locale.US, "%d'%02d\" /km", min, sec)
        }

    val canSave: Boolean
        get() = !isSaving && !isProcessingOcr && (
            parsedDurationSeconds > 0L || parsedDistanceMeters > 0.0 || parsedCalories > 0
            )

    companion object {
        val SPORT_OPTIONS = listOf(
            "Lari",
            "Jalan",
            "Treadmill",
            "Bersepeda",
            "Gym",
            "Lainnya"
        )
    }
}

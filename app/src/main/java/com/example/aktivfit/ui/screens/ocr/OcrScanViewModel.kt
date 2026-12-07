package com.example.aktivfit.ui.screens.ocr

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.ocr.MlKitOcrProcessor
import com.example.aktivfit.data.ocr.OcrWorkoutParser
import com.example.aktivfit.domain.model.OcrWorkoutDraft
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import javax.inject.Inject

/**
 * ViewModel untuk mengelola pemindaian OCR on-device (CameraX + ML Kit),
 * konfirmasi/koreksi metrik latihan, serta penyimpanan ke [WorkoutRepository].
 */
@HiltViewModel
class OcrScanViewModel @Inject constructor(
    private val ocrProcessor: MlKitOcrProcessor,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OcrScanUiState())
    val uiState: StateFlow<OcrScanUiState> = _uiState.asStateFlow()

    fun onFlashAvailabilityChanged(hasFlash: Boolean) {
        _uiState.update { state ->
            state.copy(
                hasFlashUnit = hasFlash,
                isFlashEnabled = if (hasFlash) state.isFlashEnabled else false
            )
        }
    }

    fun onToggleFlash() {
        _uiState.update { state ->
            if (!state.hasFlashUnit) state else state.copy(isFlashEnabled = !state.isFlashEnabled)
        }
    }

    fun onCameraUnavailable(message: String?) {
        _uiState.update { it.copy(cameraUnavailableMessage = message) }
    }

    fun onImageCaptureError(message: String) {
        _uiState.update {
            it.copy(
                isProcessingOcr = false,
                snackbarMessage = message,
                messageNonce = it.messageNonce + 1
            )
        }
    }

    fun onPhotoCaptured(file: File) {
        processOcrInput(previewUri = Uri.fromFile(file)) {
            ocrProcessor.recognizeDetailedFromFile(file)
        }
    }

    fun onGalleryImageSelected(uri: Uri) {
        processOcrInput(previewUri = uri) {
            ocrProcessor.recognizeDetailedFromUri(uri)
        }
    }

    private fun processOcrInput(
        previewUri: Uri,
        recognize: suspend () -> Result<com.example.aktivfit.data.ocr.OcrRecognitionOutput>
    ) {
        if (_uiState.value.isProcessingOcr) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessingOcr = true,
                    isSavedSuccess = false,
                    errorMessage = null,
                    snackbarMessage = null
                )
            }
            try {
                val ocrResult = recognize()
                ocrResult.onSuccess { output ->
                    val draft = withContext(Dispatchers.Default) {
                        OcrWorkoutParser.parse(
                            rawText = output.reconstructedText,
                            heroNumericLine = output.heroNumericLine
                        )
                    }
                    applyDraftToReview(uri = previewUri, draft = draft)
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isProcessingOcr = false,
                            snackbarMessage = throwable.message
                                ?: "Gagal membaca gambar. Coba foto ulang dengan pencahayaan lebih jelas.",
                            messageNonce = it.messageNonce + 1
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessingOcr = false,
                        snackbarMessage = e.message
                            ?: "Terjadi kesalahan saat memproses gambar OCR.",
                        messageNonce = it.messageNonce + 1
                    )
                }
            }
        }
    }

    private fun applyDraftToReview(uri: Uri, draft: OcrWorkoutDraft) {
        val totalDuration = draft.durationSeconds ?: 0L
        val minutesText = if (totalDuration > 0L) (totalDuration / 60L).toString() else ""
        val secondsText = if (totalDuration > 0L) (totalDuration % 60L).toString() else ""
        val distanceKmText = draft.distanceMeters
            ?.takeIf { it > 0.0 }
            ?.let { meters -> String.format(Locale.US, "%.2f", meters / 1000.0) }
            .orEmpty()
        val caloriesText = draft.caloriesBurned?.takeIf { it > 0 }?.toString().orEmpty()
        val heartRateText = draft.avgHeartRate?.takeIf { it > 0 }?.toString().orEmpty()
        val resolvedSport = if (draft.sportName in OcrScanUiState.SPORT_OPTIONS) {
            draft.sportName
        } else {
            "Lari"
        }

        _uiState.update {
            it.copy(
                phase = OcrScanPhase.REVIEW,
                isProcessingOcr = false,
                isFlashEnabled = false,
                capturedImageUri = uri,
                rawText = draft.rawText,
                detectedMetricsCount = draft.detectedMetricsCount,
                confidenceSummary = draft.confidenceSummary,
                selectedSportName = resolvedSport,
                durationMinutesInput = minutesText,
                durationSecondsInput = secondsText,
                distanceKmInput = distanceKmText,
                caloriesInput = caloriesText,
                heartRateInput = heartRateText,
                explicitPaceSecPerKm = draft.avgPaceSecPerKm,
                isRawTextExpanded = false,
                errorMessage = null
            )
        }
    }

    fun onSelectSport(sportName: String) {
        _uiState.update { it.copy(selectedSportName = sportName, errorMessage = null) }
    }

    fun onDurationMinutesChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(durationMinutesInput = filtered, errorMessage = null) }
    }

    fun onDurationSecondsChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(2)
        val numeric = filtered.toIntOrNull()
        val safeValue = if (numeric != null && numeric > 59) "59" else filtered
        _uiState.update { it.copy(durationSecondsInput = safeValue, errorMessage = null) }
    }

    fun onDistanceKmChange(value: String) {
        val cleaned = buildString {
            var hasSeparator = false
            for (ch in value) {
                if (ch.isDigit()) {
                    append(ch)
                } else if ((ch == '.' || ch == ',') && !hasSeparator) {
                    append(ch)
                    hasSeparator = true
                }
            }
        }.take(7)
        _uiState.update { it.copy(distanceKmInput = cleaned, errorMessage = null) }
    }

    fun onCaloriesChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(caloriesInput = filtered, errorMessage = null) }
    }

    fun onHeartRateChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(heartRateInput = filtered, errorMessage = null) }
    }

    fun onToggleRawTextExpanded() {
        _uiState.update { it.copy(isRawTextExpanded = !it.isRawTextExpanded) }
    }

    fun onRescan() {
        _uiState.update { state ->
            OcrScanUiState(
                phase = OcrScanPhase.CAMERA,
                hasFlashUnit = state.hasFlashUnit,
                cameraUnavailableMessage = state.cameraUnavailableMessage
            )
        }
    }

    fun onSaveWorkout() {
        val current = _uiState.value
        if (current.isSaving || current.isProcessingOcr) return

        val durationSec = current.parsedDurationSeconds
        val distanceMeters = current.parsedDistanceMeters
        val calories = current.parsedCalories
        val heartRateText = current.heartRateInput.trim()
        val heartRate = current.parsedHeartRate

        if (durationSec <= 0L && distanceMeters <= 0.0 && calories <= 0) {
            _uiState.update {
                it.copy(
                    errorMessage = "Isi minimal salah satu metrik (Durasi, Jarak, atau Kalori) sebelum menyimpan."
                )
            }
            return
        }

        if (heartRateText.isNotEmpty() && heartRate == null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Detak jantung harus berada di rentang 35–230 bpm."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val now = System.currentTimeMillis()
                val startedAt = (now - durationSec * 1000L).coerceAtLeast(1L)
                val session = WorkoutSession(
                    sportName = current.selectedSportName.ifBlank { "Lari" },
                    isOutdoor = false,
                    durationSeconds = durationSec,
                    distanceMeters = distanceMeters,
                    avgPaceSecPerKm = current.resolvedPaceSecPerKm,
                    caloriesBurned = calories,
                    avgHeartRate = heartRate,
                    routePoints = emptyList(),
                    source = WorkoutSource.OCR_SCAN,
                    startedAt = startedAt,
                    finishedAt = now
                )

                val saveResult = workoutRepository.saveWorkout(session)
                saveResult.onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isSavedSuccess = true,
                            snackbarMessage = "Hasil scan berhasil disimpan ke Riwayat Latihan!",
                            messageNonce = it.messageNonce + 1
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.message
                                ?: "Gagal menyimpan riwayat latihan. Silakan coba lagi."
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message
                            ?: "Gagal menyimpan riwayat latihan. Silakan coba lagi."
                    )
                }
            }
        }
    }
}

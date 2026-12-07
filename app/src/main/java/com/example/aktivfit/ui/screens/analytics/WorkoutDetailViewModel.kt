package com.example.aktivfit.ui.screens.analytics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State immutable untuk layar Detail Riwayat Latihan (`WorkoutDetailScreen`).
 */
@Immutable
data class WorkoutDetailUiState(
    val isLoading: Boolean = true,
    val session: WorkoutSession? = null,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel layar Detail Sesi Latihan (`workout_detail/{workoutId}`).
 * Mengamati data sesi secara reaktif dari Room/Firestore dan menangani penghapusan permanen.
 */
@HiltViewModel
class WorkoutDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val workoutId: String =
        savedStateHandle.get<String>(ARG_WORKOUT_ID).orEmpty().trim()

    private val _uiState = MutableStateFlow(WorkoutDetailUiState())
    val uiState: StateFlow<WorkoutDetailUiState> = _uiState.asStateFlow()

    init {
        observeWorkoutDetail()
    }

    private fun observeWorkoutDetail() {
        if (workoutId.isBlank()) {
            _uiState.value = WorkoutDetailUiState(
                isLoading = false,
                session = null,
                errorMessage = "ID sesi latihan tidak valid."
            )
            return
        }

        viewModelScope.launch {
            workoutRepository.observeWorkouts()
                .map { sessions -> sessions.firstOrNull { it.id == workoutId } }
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Gagal memuat detail latihan."
                        )
                    }
                }
                .collect { session ->
                    _uiState.update { current ->
                        if (current.isDeleted) {
                            current
                        } else {
                            current.copy(
                                isLoading = false,
                                session = session,
                                errorMessage = if (session == null && !current.isDeleting) {
                                    "Sesi latihan tidak ditemukan atau sudah dihapus."
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
        }
    }

    fun deleteWorkout() {
        val currentSessionId = _uiState.value.session?.id?.ifBlank { workoutId } ?: workoutId
        if (currentSessionId.isBlank() || _uiState.value.isDeleting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, errorMessage = null) }
            workoutRepository.deleteWorkout(currentSessionId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            isDeleted = true
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            errorMessage = throwable.message
                                ?: "Gagal menghapus riwayat latihan. Coba lagi."
                        )
                    }
                }
        }
    }

    companion object {
        const val ARG_WORKOUT_ID = "workoutId"
    }
}

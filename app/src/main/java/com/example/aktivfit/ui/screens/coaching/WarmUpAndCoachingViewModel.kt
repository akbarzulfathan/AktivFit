package com.example.aktivfit.ui.screens.coaching

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk [WarmUpAndCoachingScreen].
 * Mengelola daftar pemanasan offline-first, timer hitung mundur berbasis coroutine yang aman
 * terhadap lifecycle, serta persistensi checklist program coaching di Room.
 */
@HiltViewModel
class WarmUpAndCoachingViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val initialSportArg: String? = savedStateHandle
        .get<String>(ARG_SPORT_CATEGORY)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    private val _uiState = MutableStateFlow(
        WarmUpAndCoachingUiState(requestedSportFilter = initialSportArg)
    )
    val uiState: StateFlow<WarmUpAndCoachingUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var timerJob: Job? = null
    private var initialFilterApplied = false

    init {
        observeContent()
    }

    fun observeContent() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            combine(
                catalogRepository.observeWarmUps(),
                catalogRepository.observeCoachingPrograms()
            ) { warmUps, programs ->
                warmUps to programs
            }
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message
                                ?: "Gagal memuat data pemanasan & program coaching."
                        )
                    }
                }
                .collect { (warmUps, programs) ->
                    _uiState.update { current ->
                        val resolvedFilter = resolveSportFilter(
                            currentFilter = current.selectedSportFilter,
                            requestedArg = current.requestedSportFilter,
                            warmUps = warmUps
                        )
                        initialFilterApplied = true

                        val updatedState = current.copy(
                            warmUps = warmUps,
                            coachingPrograms = programs,
                            selectedSportFilter = resolvedFilter,
                            expandedProgramIds = current.expandedProgramIds.ifEmpty {
                                programs.firstOrNull()?.id?.let { setOf(it) }.orEmpty()
                            },
                            isLoading = false,
                            errorMessage = null
                        )

                        val filteredList = updatedState.filteredWarmUps
                        val currentTimer = updatedState.timerState
                        val matchingWarmUp = filteredList.find { it.id == currentTimer.activeWarmUpId }
                        val nextTimerState = when {
                            filteredList.isEmpty() -> WarmUpTimerState()
                            matchingWarmUp != null -> currentTimer
                            else -> createTimerFor(filteredList.first())
                        }
                        if (matchingWarmUp == null && currentTimer.isRunning) {
                            timerJob?.cancel()
                        }

                        updatedState.copy(timerState = nextTimerState)
                    }
                }
        }
    }

    fun onSelectTab(tab: CoachingTab) {
        if (tab != CoachingTab.WARM_UP && _uiState.value.timerState.isRunning) {
            pauseTimer()
        }
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onSelectSportFilter(filter: String) {
        timerJob?.cancel()
        _uiState.update { current ->
            val updated = current.copy(selectedSportFilter = filter)
            val firstWarmUp = updated.filteredWarmUps.firstOrNull()
            updated.copy(
                timerState = firstWarmUp?.let(::createTimerFor) ?: WarmUpTimerState()
            )
        }
    }

    fun onSelectWarmUp(warmUp: WarmUpItem) {
        timerJob?.cancel()
        _uiState.update { it.copy(timerState = createTimerFor(warmUp)) }
    }

    fun onToggleStartPauseTimer() {
        val current = _uiState.value
        val active = current.activeWarmUp ?: return
        val timer = current.timerState

        if (timer.isRunning) {
            pauseTimer()
        } else {
            val baseTimer = if (timer.activeWarmUpId != active.id || timer.remainingSeconds <= 0) {
                createTimerFor(active)
            } else {
                timer
            }
            startTimer(baseTimer)
        }
    }

    fun onResetTimer() {
        timerJob?.cancel()
        val active = _uiState.value.activeWarmUp ?: return
        _uiState.update { it.copy(timerState = createTimerFor(active)) }
    }

    fun onNextWarmUp() {
        timerJob?.cancel()
        val state = _uiState.value
        val list = state.filteredWarmUps
        if (list.isEmpty()) return
        val currentIndex = state.activeWarmUpIndex
        val nextIndex = if (currentIndex < 0 || currentIndex + 1 >= list.size) {
            0
        } else {
            currentIndex + 1
        }
        val nextItem = list[nextIndex]
        _uiState.update { it.copy(timerState = createTimerFor(nextItem)) }
    }

    fun onToggleProgramExpanded(programId: String) {
        _uiState.update { current ->
            val nextSet = if (programId in current.expandedProgramIds) {
                current.expandedProgramIds - programId
            } else {
                current.expandedProgramIds + programId
            }
            current.copy(expandedProgramIds = nextSet)
        }
    }

    fun onToggleCoachingSession(programId: String, sessionId: String, completed: Boolean) {
        viewModelScope.launch {
            catalogRepository.toggleCoachingSession(
                programId = programId,
                sessionId = sessionId,
                isCompleted = completed
            )
        }
    }

    fun onResetCoachingProgram(programId: String) {
        viewModelScope.launch {
            catalogRepository.resetCoachingProgram(programId)
        }
    }

    private fun startTimer(initialTimer: WarmUpTimerState) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                timerState = initialTimer.copy(
                    isRunning = true,
                    isCompleted = false
                )
            )
        }

        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                var reachedZero = false
                _uiState.update { state ->
                    val current = state.timerState
                    if (!current.isRunning) return@update state
                    val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    reachedZero = nextRemaining == 0
                    state.copy(
                        timerState = current.copy(
                            remainingSeconds = nextRemaining,
                            isRunning = !reachedZero,
                            isCompleted = reachedZero
                        )
                    )
                }
                if (reachedZero) break
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        _uiState.update { state ->
            state.copy(timerState = state.timerState.copy(isRunning = false))
        }
    }

    private fun createTimerFor(warmUp: WarmUpItem): WarmUpTimerState {
        val duration = warmUp.durationSeconds.coerceAtLeast(10)
        return WarmUpTimerState(
            activeWarmUpId = warmUp.id,
            totalSeconds = duration,
            remainingSeconds = duration,
            isRunning = false,
            isCompleted = false
        )
    }

    private fun resolveSportFilter(
        currentFilter: String,
        requestedArg: String?,
        warmUps: List<WarmUpItem>
    ): String {
        if (initialFilterApplied || requestedArg.isNullOrBlank()) {
            return currentFilter
        }
        val available = warmUps
            .map { it.sportCategory.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val exactMatch = available.firstOrNull { it.equals(requestedArg, ignoreCase = true) }
        if (exactMatch != null) return exactMatch

        val partialMatch = available.firstOrNull {
            it.contains(requestedArg, ignoreCase = true) ||
                requestedArg.contains(it, ignoreCase = true)
        }
        return partialMatch ?: FILTER_ALL_SPORTS
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val ARG_SPORT_CATEGORY = "sportCategory"
    }
}

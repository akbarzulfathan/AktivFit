package com.example.aktivfit.ui.screens.coaching

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.CoachingProgram
import com.example.aktivfit.domain.model.WarmUpItem

const val FILTER_ALL_SPORTS = "Semua"

enum class CoachingTab(val label: String) {
    WARM_UP("Pemanasan"),
    COACHING("Program Coaching")
}

/**
 * State timer hitung mundur interaktif untuk gerakan pemanasan aktif.
 */
@Immutable
data class WarmUpTimerState(
    val activeWarmUpId: String? = null,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false
) {
    val progressFraction: Float
        get() = if (totalSeconds <= 0) {
            0f
        } else {
            ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat())
                .coerceIn(0f, 1f)
        }
}

/**
 * State antarmuka untuk [WarmUpAndCoachingScreen].
 */
@Immutable
data class WarmUpAndCoachingUiState(
    val selectedTab: CoachingTab = CoachingTab.WARM_UP,
    val warmUps: List<WarmUpItem> = emptyList(),
    val coachingPrograms: List<CoachingProgram> = emptyList(),
    val selectedSportFilter: String = FILTER_ALL_SPORTS,
    val requestedSportFilter: String? = null,
    val timerState: WarmUpTimerState = WarmUpTimerState(),
    val expandedProgramIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val availableSportFilters: List<String>
        get() {
            val dynamicSports = warmUps
                .map { it.sportCategory.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            return listOf(FILTER_ALL_SPORTS) + dynamicSports
        }

    val filteredWarmUps: List<WarmUpItem>
        get() {
            if (selectedSportFilter == FILTER_ALL_SPORTS) return warmUps
            val filtered = warmUps.filter { item ->
                item.sportCategory.equals(selectedSportFilter, ignoreCase = true) ||
                    item.sportCategory.contains(selectedSportFilter, ignoreCase = true) ||
                    selectedSportFilter.contains(item.sportCategory, ignoreCase = true)
            }
            return filtered.ifEmpty { warmUps }
        }

    val activeWarmUp: WarmUpItem?
        get() {
            val list = filteredWarmUps
            if (list.isEmpty()) return null
            return list.find { it.id == timerState.activeWarmUpId } ?: list.first()
        }

    val activeWarmUpIndex: Int
        get() {
            val active = activeWarmUp ?: return -1
            return filteredWarmUps.indexOfFirst { it.id == active.id }
        }
}

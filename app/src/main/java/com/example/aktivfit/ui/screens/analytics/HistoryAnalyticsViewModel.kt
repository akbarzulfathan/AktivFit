package com.example.aktivfit.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.WorkoutAnalyticsCalculator
import com.example.aktivfit.domain.analytics.WorkoutSourceFilter
import com.example.aktivfit.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk layar Riwayat & Analitik Olahraga (`HistoryAnalyticsScreen`).
 * Mengamati [WorkoutRepository.observeWorkouts] secara real-time dan menghitung seluruh
 * metrik analitik melalui [WorkoutAnalyticsCalculator].
 */
@HiltViewModel
class HistoryAnalyticsViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val selectedPeriodFlow = MutableStateFlow(AnalyticsPeriodFilter.LAST_7_DAYS)
    private val selectedSourceFlow = MutableStateFlow(WorkoutSourceFilter.ALL)
    private val selectedChartMetricFlow = MutableStateFlow(TrendChartMetric.CALORIES)
    private val selectedBarIndexFlow = MutableStateFlow<Int?>(null)

    private val _uiState = MutableStateFlow(HistoryAnalyticsUiState())
    val uiState: StateFlow<HistoryAnalyticsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeAnalytics()
    }

    fun observeAnalytics() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            combine(
                workoutRepository.observeWorkouts(),
                selectedPeriodFlow,
                selectedSourceFlow,
                selectedChartMetricFlow,
                selectedBarIndexFlow
            ) { allWorkouts, period, source, chartMetric, selectedBarIdx ->
                val nowMillis = System.currentTimeMillis()
                val filteredWorkouts = WorkoutAnalyticsCalculator.filterWorkouts(
                    workouts = allWorkouts,
                    period = period,
                    sourceFilter = source,
                    nowMillis = nowMillis
                )
                val periodSummary = WorkoutAnalyticsCalculator.summarizeFilteredWorkouts(
                    filteredWorkouts = filteredWorkouts
                )
                val dailyTrend = WorkoutAnalyticsCalculator.calculateLast7DaysTrend(
                    workouts = allWorkouts,
                    sourceFilter = source,
                    nowMillis = nowMillis
                )
                val distribution = WorkoutAnalyticsCalculator.calculateSportDistribution(
                    workouts = filteredWorkouts,
                    maxItems = MAX_DISTRIBUTION_ITEMS
                )
                val dailyStreak = WorkoutAnalyticsCalculator.calculateDailyStreak(
                    workouts = allWorkouts,
                    nowMillis = nowMillis
                )
                val validBarIndex = selectedBarIdx?.takeIf { it in dailyTrend.indices }

                HistoryAnalyticsUiState(
                    isLoading = false,
                    errorMessage = null,
                    selectedPeriod = period,
                    selectedSource = source,
                    selectedChartMetric = chartMetric,
                    selectedBarIndex = validBarIndex,
                    periodSummary = periodSummary,
                    dailyTrend = dailyTrend,
                    sportDistribution = distribution,
                    workouts = filteredWorkouts,
                    hasAnyRecordedWorkouts = allWorkouts.isNotEmpty(),
                    dailyStreak = dailyStreak
                )
            }
                .catch { throwable ->
                    emit(
                        _uiState.value.copy(
                            isLoading = false,
                            errorMessage = throwable.message
                                ?: "Gagal memuat riwayat dan analitik latihan."
                        )
                    )
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    fun onSelectPeriod(period: AnalyticsPeriodFilter) {
        selectedPeriodFlow.value = period
    }

    fun onSelectSource(source: WorkoutSourceFilter) {
        selectedSourceFlow.value = source
        selectedBarIndexFlow.value = null
    }

    fun onSelectChartMetric(metric: TrendChartMetric) {
        selectedChartMetricFlow.value = metric
    }

    fun onSelectBarIndex(index: Int) {
        selectedBarIndexFlow.value = if (selectedBarIndexFlow.value == index) null else index
    }

    fun onResetFilters() {
        selectedPeriodFlow.value = AnalyticsPeriodFilter.ALL
        selectedSourceFlow.value = WorkoutSourceFilter.ALL
        selectedBarIndexFlow.value = null
    }

    private companion object {
        const val MAX_DISTRIBUTION_ITEMS = 5
    }
}

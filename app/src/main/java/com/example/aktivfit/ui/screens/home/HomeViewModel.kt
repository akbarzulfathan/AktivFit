package com.example.aktivfit.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.WorkoutAnalyticsCalculator
import com.example.aktivfit.domain.repository.CatalogRepository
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
 * ViewModel layar Beranda (Dashboard) yang mengobservasi data latihan nyata pengguna dari
 * [WorkoutRepository] serta rekomendasi produk dari [CatalogRepository] secara reaktif.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeDashboard()
    }

    private fun observeDashboard() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            combine(
                workoutRepository.observeWorkouts(),
                catalogRepository.observeShopProducts().catch { emit(emptyList()) },
                searchQueryFlow
            ) { workouts, products, query ->
                val nowMillis = System.currentTimeMillis()
                val todaySummary = WorkoutAnalyticsCalculator.calculateTodaySummary(
                    workouts = workouts,
                    nowMillis = nowMillis
                )
                val weeklySummary = WorkoutAnalyticsCalculator.calculatePeriodSummary(
                    workouts = workouts,
                    period = AnalyticsPeriodFilter.LAST_7_DAYS,
                    nowMillis = nowMillis
                )
                val dailyStreak = WorkoutAnalyticsCalculator.calculateDailyStreak(
                    workouts = workouts,
                    nowMillis = nowMillis
                )
                val recentWorkouts = workouts.take(MAX_RECENT_WORKOUTS)

                HomeUiState.Success(
                    todaySummary = todaySummary,
                    weeklySummary = weeklySummary,
                    totalAllTimeSessions = workouts.size,
                    dailyStreak = dailyStreak,
                    recentWorkouts = recentWorkouts,
                    searchQuery = query,
                    recommendedProducts = products.take(MAX_RECOMMENDED_PRODUCTS)
                ) as HomeUiState
            }
                .catch { throwable ->
                    emit(
                        HomeUiState.Error(
                            message = throwable.message
                                ?: "Gagal memuat ringkasan kebugaran harian."
                        )
                    )
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onRetry() {
        viewModelScope.launch {
            runCatching { workoutRepository.syncPendingWorkouts() }
            observeDashboard()
        }
    }

    private companion object {
        const val MAX_RECENT_WORKOUTS = 3
        const val MAX_RECOMMENDED_PRODUCTS = 6
    }
}

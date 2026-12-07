package com.example.aktivfit.ui.screens.home

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.TodayWorkoutSummary
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.WorkoutSession

/**
 * Representasi state antarmuka layar Beranda (Dashboard) AktivFit berbasis data latihan asli
 * milik pengguna yang sedang login.
 */
@Immutable
sealed interface HomeUiState {
    data object Loading : HomeUiState

    @Immutable
    data class Success(
        val todaySummary: TodayWorkoutSummary = TodayWorkoutSummary(),
        val weeklySummary: PeriodMetricsSummary = PeriodMetricsSummary(),
        val totalAllTimeSessions: Int = 0,
        val dailyStreak: Int = 0,
        val recentWorkouts: List<WorkoutSession> = emptyList(),
        val searchQuery: String = "",
        val recommendedProducts: List<ShopProduct> = emptyList(),
        val todaySteps: Int = 0,
        val isStepSensorAvailable: Boolean = true,
        val isStepPermissionGranted: Boolean = true
    ) : HomeUiState

    @Immutable
    data class Error(
        val message: String
    ) : HomeUiState
}

package com.example.aktivfit.ui.screens.analytics

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.DailyTrendPoint
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.SportDistributionItem
import com.example.aktivfit.domain.analytics.WorkoutSourceFilter
import com.example.aktivfit.domain.model.WorkoutSession

/**
 * Pilihan metrik yang ditampilkan pada grafik batang tren 7 hari.
 */
enum class TrendChartMetric(val label: String) {
    CALORIES("Kalori"),
    DURATION("Durasi")
}

/**
 * State immutable untuk layar Riwayat & Analitik Olahraga (`HistoryAnalyticsScreen`).
 */
@Immutable
data class HistoryAnalyticsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedPeriod: AnalyticsPeriodFilter = AnalyticsPeriodFilter.LAST_7_DAYS,
    val selectedSource: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
    val selectedChartMetric: TrendChartMetric = TrendChartMetric.CALORIES,
    val selectedBarIndex: Int? = null,
    val periodSummary: PeriodMetricsSummary = PeriodMetricsSummary(),
    val dailyTrend: List<DailyTrendPoint> = emptyList(),
    val sportDistribution: List<SportDistributionItem> = emptyList(),
    val workouts: List<WorkoutSession> = emptyList(),
    val hasAnyRecordedWorkouts: Boolean = false,
    val dailyStreak: Int = 0
)

package com.example.aktivfit.ui.screens.analytics

import androidx.compose.runtime.Immutable
import com.example.aktivfit.data.export.ReportFormat
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.DailyTrendPoint
import com.example.aktivfit.domain.analytics.MonthlyActivityPoint
import com.example.aktivfit.domain.analytics.MonthlyComparisonSummary
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.ReportPeriod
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
 * Pilihan rentang jumlah bulan pada grafik Perbandingan Bulanan.
 */
enum class MonthlyRangeOption(
    val monthsCount: Int,
    val label: String
) {
    SIX_MONTHS(6, "6 Bulan"),
    TWELVE_MONTHS(12, "12 Bulan")
}

/**
 * Pilihan metrik yang ditampilkan pada grafik batang Perbandingan Bulanan.
 */
enum class MonthlyChartMetric(val label: String) {
    CALORIES("Kalori"),
    DURATION("Durasi"),
    DISTANCE("Jarak"),
    SESSIONS("Sesi")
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
    val selectedMonthlyRange: MonthlyRangeOption = MonthlyRangeOption.SIX_MONTHS,
    val selectedMonthlyMetric: MonthlyChartMetric = MonthlyChartMetric.CALORIES,
    val selectedMonthlyBarIndex: Int? = null,
    val monthlyTrend: List<MonthlyActivityPoint> = emptyList(),
    val monthlyComparison: MonthlyComparisonSummary? = null,
    val sportDistribution: List<SportDistributionItem> = emptyList(),
    val workouts: List<WorkoutSession> = emptyList(),
    val hasAnyRecordedWorkouts: Boolean = false,
    val dailyStreak: Int = 0,
    val userDisplayName: String = "Pengguna AktivFit",
    val isExportSheetVisible: Boolean = false,
    val selectedReportPeriod: ReportPeriod = ReportPeriod.MONTHLY,
    val selectedReportFormat: ReportFormat = ReportFormat.PDF,
    val exportPreviewSummary: PeriodMetricsSummary = PeriodMetricsSummary(),
    val exportPreviewRangeLabel: String = "",
    val isExporting: Boolean = false,
    val exportFeedbackMessage: String? = null,
    val exportFeedbackNonce: Long = 0L
)

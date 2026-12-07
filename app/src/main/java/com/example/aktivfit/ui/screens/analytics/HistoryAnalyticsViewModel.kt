package com.example.aktivfit.ui.screens.analytics

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.export.ReportFormat
import com.example.aktivfit.data.export.WorkoutReportExporter
import com.example.aktivfit.data.export.WorkoutReportRequest
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.ReportPeriod
import com.example.aktivfit.domain.analytics.WorkoutAnalyticsCalculator
import com.example.aktivfit.domain.analytics.WorkoutSourceFilter
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.repository.AuthRepository
import com.example.aktivfit.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone
import javax.inject.Inject

/**
 * ViewModel untuk layar Riwayat & Analitik Olahraga (`HistoryAnalyticsScreen`).
 * Mengamati [WorkoutRepository.observeWorkouts] secara real-time, menghitung seluruh
 * metrik analitik harian & bulanan melalui [WorkoutAnalyticsCalculator], serta mengelola
 * ekspor laporan PDF/CSV melalui [WorkoutReportExporter].
 */
@HiltViewModel
class HistoryAnalyticsViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val authRepository: AuthRepository,
    private val workoutReportExporter: WorkoutReportExporter
) : ViewModel() {

    private data class AnalyticsSelection(
        val period: AnalyticsPeriodFilter = AnalyticsPeriodFilter.LAST_7_DAYS,
        val source: WorkoutSourceFilter = WorkoutSourceFilter.ALL,
        val chartMetric: TrendChartMetric = TrendChartMetric.CALORIES,
        val selectedBarIndex: Int? = null,
        val monthlyRange: MonthlyRangeOption = MonthlyRangeOption.SIX_MONTHS,
        val monthlyMetric: MonthlyChartMetric = MonthlyChartMetric.CALORIES,
        val selectedMonthlyBarIndex: Int? = null
    )

    private data class ExportSelection(
        val isSheetVisible: Boolean = false,
        val reportPeriod: ReportPeriod = ReportPeriod.MONTHLY,
        val reportFormat: ReportFormat = ReportFormat.PDF,
        val isExporting: Boolean = false,
        val feedbackMessage: String? = null,
        val feedbackNonce: Long = 0L
    )

    private val selectionFlow = MutableStateFlow(AnalyticsSelection())
    private val exportFlow = MutableStateFlow(ExportSelection())

    private val _uiState = MutableStateFlow(HistoryAnalyticsUiState())
    val uiState: StateFlow<HistoryAnalyticsUiState> = _uiState.asStateFlow()

    private var latestAllWorkouts: List<WorkoutSession> = emptyList()
    private var observeJob: Job? = null

    init {
        observeAnalytics()
    }

    fun observeAnalytics() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val userNameFlow = authRepository.observeCurrentUserProfile()
                .map { profile -> profile?.displayNameOrFallback ?: DEFAULT_USER_NAME }
                .catch { emit(DEFAULT_USER_NAME) }

            combine(
                workoutRepository.observeWorkouts(),
                userNameFlow,
                selectionFlow,
                exportFlow
            ) { allWorkouts, userName, selection, exportState ->
                latestAllWorkouts = allWorkouts
                val nowMillis = System.currentTimeMillis()
                val timeZone = TimeZone.getDefault()

                val filteredWorkouts = WorkoutAnalyticsCalculator.filterWorkouts(
                    workouts = allWorkouts,
                    period = selection.period,
                    sourceFilter = selection.source,
                    nowMillis = nowMillis
                )
                val periodSummary = WorkoutAnalyticsCalculator.summarizeFilteredWorkouts(
                    filteredWorkouts = filteredWorkouts
                )
                val dailyTrend = WorkoutAnalyticsCalculator.calculateLast7DaysTrend(
                    workouts = allWorkouts,
                    sourceFilter = selection.source,
                    nowMillis = nowMillis
                )
                val monthlyTrend = WorkoutAnalyticsCalculator.calculateMonthlyTrend(
                    workouts = allWorkouts,
                    monthsCount = selection.monthlyRange.monthsCount,
                    sourceFilter = selection.source,
                    nowMillis = nowMillis,
                    timeZone = timeZone
                )
                val monthlyComparison = WorkoutAnalyticsCalculator.calculateMonthlyComparison(
                    workouts = allWorkouts,
                    sourceFilter = selection.source,
                    nowMillis = nowMillis,
                    timeZone = timeZone
                )
                val distribution = WorkoutAnalyticsCalculator.calculateSportDistribution(
                    workouts = filteredWorkouts,
                    maxItems = MAX_DISTRIBUTION_ITEMS
                )
                val dailyStreak = WorkoutAnalyticsCalculator.calculateDailyStreak(
                    workouts = allWorkouts,
                    nowMillis = nowMillis
                )

                val reportWorkouts = WorkoutAnalyticsCalculator.filterWorkoutsForReport(
                    workouts = allWorkouts,
                    reportPeriod = exportState.reportPeriod,
                    nowMillis = nowMillis,
                    timeZone = timeZone
                )
                val exportPreviewSummary = WorkoutAnalyticsCalculator.summarizeFilteredWorkouts(
                    filteredWorkouts = reportWorkouts
                )
                val exportPreviewRangeLabel = WorkoutAnalyticsCalculator.formatReportPeriodRangeLabel(
                    reportPeriod = exportState.reportPeriod,
                    nowMillis = nowMillis,
                    timeZone = timeZone
                )

                val validBarIndex = selection.selectedBarIndex?.takeIf { it in dailyTrend.indices }
                val validMonthlyBarIndex =
                    selection.selectedMonthlyBarIndex?.takeIf { it in monthlyTrend.indices }

                HistoryAnalyticsUiState(
                    isLoading = false,
                    errorMessage = null,
                    selectedPeriod = selection.period,
                    selectedSource = selection.source,
                    selectedChartMetric = selection.chartMetric,
                    selectedBarIndex = validBarIndex,
                    periodSummary = periodSummary,
                    dailyTrend = dailyTrend,
                    selectedMonthlyRange = selection.monthlyRange,
                    selectedMonthlyMetric = selection.monthlyMetric,
                    selectedMonthlyBarIndex = validMonthlyBarIndex,
                    monthlyTrend = monthlyTrend,
                    monthlyComparison = monthlyComparison,
                    sportDistribution = distribution,
                    workouts = filteredWorkouts,
                    hasAnyRecordedWorkouts = allWorkouts.isNotEmpty(),
                    dailyStreak = dailyStreak,
                    userDisplayName = userName,
                    isExportSheetVisible = exportState.isSheetVisible,
                    selectedReportPeriod = exportState.reportPeriod,
                    selectedReportFormat = exportState.reportFormat,
                    exportPreviewSummary = exportPreviewSummary,
                    exportPreviewRangeLabel = exportPreviewRangeLabel,
                    isExporting = exportState.isExporting,
                    exportFeedbackMessage = exportState.feedbackMessage,
                    exportFeedbackNonce = exportState.feedbackNonce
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
        selectionFlow.update { it.copy(period = period) }
    }

    fun onSelectSource(source: WorkoutSourceFilter) {
        selectionFlow.update {
            it.copy(
                source = source,
                selectedBarIndex = null,
                selectedMonthlyBarIndex = null
            )
        }
    }

    fun onSelectChartMetric(metric: TrendChartMetric) {
        selectionFlow.update { it.copy(chartMetric = metric) }
    }

    fun onSelectBarIndex(index: Int) {
        selectionFlow.update { state ->
            state.copy(selectedBarIndex = if (state.selectedBarIndex == index) null else index)
        }
    }

    fun onSelectMonthlyRange(range: MonthlyRangeOption) {
        selectionFlow.update {
            it.copy(
                monthlyRange = range,
                selectedMonthlyBarIndex = null
            )
        }
    }

    fun onSelectMonthlyMetric(metric: MonthlyChartMetric) {
        selectionFlow.update { it.copy(monthlyMetric = metric) }
    }

    fun onSelectMonthlyBarIndex(index: Int) {
        selectionFlow.update { state ->
            state.copy(
                selectedMonthlyBarIndex = if (state.selectedMonthlyBarIndex == index) null else index
            )
        }
    }

    fun onResetFilters() {
        selectionFlow.update {
            it.copy(
                period = AnalyticsPeriodFilter.ALL,
                source = WorkoutSourceFilter.ALL,
                selectedBarIndex = null,
                selectedMonthlyBarIndex = null
            )
        }
    }

    fun onOpenExportSheet() {
        exportFlow.update { it.copy(isSheetVisible = true) }
    }

    fun onDismissExportSheet() {
        exportFlow.update { state ->
            if (state.isExporting) state else state.copy(isSheetVisible = false)
        }
    }

    fun onSelectReportPeriod(period: ReportPeriod) {
        exportFlow.update { it.copy(reportPeriod = period) }
    }

    fun onSelectReportFormat(format: ReportFormat) {
        exportFlow.update { it.copy(reportFormat = format) }
    }

    fun buildSuggestedExportFileName(): String {
        val current = exportFlow.value
        return WorkoutReportExporter.suggestFileName(
            period = current.reportPeriod,
            format = current.reportFormat
        )
    }

    fun exportReportToUri(uri: Uri, format: ReportFormat) {
        if (exportFlow.value.isExporting) return

        val period = exportFlow.value.reportPeriod
        val userName = _uiState.value.userDisplayName
        val allWorkoutsSnapshot = latestAllWorkouts

        viewModelScope.launch {
            exportFlow.update { it.copy(isExporting = true) }

            val nowMillis = System.currentTimeMillis()
            val timeZone = TimeZone.getDefault()
            val reportWorkouts = WorkoutAnalyticsCalculator.filterWorkoutsForReport(
                workouts = allWorkoutsSnapshot,
                reportPeriod = period,
                nowMillis = nowMillis,
                timeZone = timeZone
            )

            if (reportWorkouts.isEmpty()) {
                exportFlow.update { state ->
                    state.copy(
                        isExporting = false,
                        feedbackMessage = "Tidak ada sesi latihan pada periode ${period.label} untuk diunduh.",
                        feedbackNonce = state.feedbackNonce + 1L
                    )
                }
                return@launch
            }

            val summary = WorkoutAnalyticsCalculator.summarizeFilteredWorkouts(reportWorkouts)
            val rangeLabel = WorkoutAnalyticsCalculator.formatReportPeriodRangeLabel(
                reportPeriod = period,
                nowMillis = nowMillis,
                timeZone = timeZone
            )
            val monthlyBreakdown = if (period == ReportPeriod.YEARLY) {
                WorkoutAnalyticsCalculator.calculateCalendarYearMonthlyBreakdown(
                    workouts = allWorkoutsSnapshot,
                    nowMillis = nowMillis,
                    timeZone = timeZone
                )
            } else {
                emptyList()
            }

            val request = WorkoutReportRequest(
                period = period,
                format = format,
                userDisplayName = userName,
                workouts = reportWorkouts,
                summary = summary,
                periodRangeLabel = rangeLabel,
                monthlyBreakdown = monthlyBreakdown,
                generatedAtMillis = nowMillis,
                timeZone = timeZone
            )

            val result = workoutReportExporter.exportToUri(uri = uri, request = request)
            result.onSuccess {
                exportFlow.update { state ->
                    state.copy(
                        isExporting = false,
                        isSheetVisible = false,
                        feedbackMessage = "Laporan ${period.label} (${format.extension.uppercase()}) berhasil disimpan.",
                        feedbackNonce = state.feedbackNonce + 1L
                    )
                }
            }.onFailure { throwable ->
                exportFlow.update { state ->
                    state.copy(
                        isExporting = false,
                        feedbackMessage = "Gagal menyimpan laporan: ${
                            throwable.localizedMessage?.ifBlank { null }
                                ?: "Periksa ruang penyimpanan dan coba lagi."
                        }",
                        feedbackNonce = state.feedbackNonce + 1L
                    )
                }
            }
        }
    }

    fun onConsumeExportFeedback() {
        exportFlow.update { it.copy(feedbackMessage = null) }
    }

    private companion object {
        const val MAX_DISTRIBUTION_ITEMS = 5
        const val DEFAULT_USER_NAME = "Pengguna AktivFit"
    }
}

package com.example.aktivfit.ui.screens.analytics

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.data.export.ReportFormat
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.DailyTrendPoint
import com.example.aktivfit.domain.analytics.MonthlyActivityPoint
import com.example.aktivfit.domain.analytics.MonthlyComparisonSummary
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.ReportPeriod
import com.example.aktivfit.domain.analytics.SportDistributionItem
import com.example.aktivfit.domain.analytics.WorkoutAnalyticsCalculator
import com.example.aktivfit.domain.analytics.WorkoutSourceFilter
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.formatCompactDuration
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatIndonesianDateTime
import com.example.aktivfit.ui.utils.formatIndonesianInt
import com.example.aktivfit.ui.utils.formatPace
import com.example.aktivfit.ui.utils.shortBadgeLabel
import com.example.aktivfit.ui.utils.sportIconFor
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Layar penuh Riwayat & Analitik Olahraga (`history_analytics`).
 * Menampilkan filter periode & sumber, ringkasan analitik, grafik tren 7 hari berbasis
 * Native Compose `Canvas`, perbandingan bulanan (Bulan Ini vs Bulan Lalu & grafik 6/12 bulan),
 * fitur unduh laporan PDF/CSV, distribusi olahraga, serta daftar riwayat latihan terurut terbaru.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryAnalyticsScreen(
    onNavigateBack: () -> Unit,
    onWorkoutClick: (String) -> Unit,
    onStartWorkoutCatalog: () -> Unit,
    onOpenOcrScan: () -> Unit,
    deletedFeedbackMessage: String? = null,
    onConsumeDeletedFeedback: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HistoryAnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // 2 launcher CreateDocument terpisah untuk MIME type PDF dan CSV (tanpa izin storage)
    val pdfDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportFormat.PDF.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportReportToUri(uri = uri, format = ReportFormat.PDF)
        }
    }

    val csvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportFormat.CSV.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportReportToUri(uri = uri, format = ReportFormat.CSV)
        }
    }

    LaunchedEffect(deletedFeedbackMessage) {
        val message = deletedFeedbackMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            onConsumeDeletedFeedback()
        }
    }

    LaunchedEffect(uiState.exportFeedbackNonce) {
        val message = uiState.exportFeedbackMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            viewModel.onConsumeExportFeedback()
        }
    }

    HistoryAnalyticsScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onSelectPeriod = viewModel::onSelectPeriod,
        onSelectSource = viewModel::onSelectSource,
        onSelectChartMetric = viewModel::onSelectChartMetric,
        onSelectBarIndex = viewModel::onSelectBarIndex,
        onSelectMonthlyRange = viewModel::onSelectMonthlyRange,
        onSelectMonthlyMetric = viewModel::onSelectMonthlyMetric,
        onSelectMonthlyBarIndex = viewModel::onSelectMonthlyBarIndex,
        onOpenExportSheet = viewModel::onOpenExportSheet,
        onResetFilters = viewModel::onResetFilters,
        onWorkoutClick = onWorkoutClick,
        onStartWorkoutCatalog = onStartWorkoutCatalog,
        onOpenOcrScan = onOpenOcrScan,
        onRetry = viewModel::observeAnalytics,
        modifier = modifier
    )

    if (uiState.isExportSheetVisible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissExportSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = AktivFitTheme.colors.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            ExportReportSheetContent(
                selectedPeriod = uiState.selectedReportPeriod,
                selectedFormat = uiState.selectedReportFormat,
                previewSummary = uiState.exportPreviewSummary,
                previewRangeLabel = uiState.exportPreviewRangeLabel,
                isExporting = uiState.isExporting,
                onSelectPeriod = viewModel::onSelectReportPeriod,
                onSelectFormat = viewModel::onSelectReportFormat,
                onConfirmDownload = {
                    val suggestedFileName = viewModel.buildSuggestedExportFileName()
                    when (uiState.selectedReportFormat) {
                        ReportFormat.PDF -> pdfDocumentLauncher.launch(suggestedFileName)
                        ReportFormat.CSV -> csvDocumentLauncher.launch(suggestedFileName)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryAnalyticsScreenContent(
    uiState: HistoryAnalyticsUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onSelectPeriod: (AnalyticsPeriodFilter) -> Unit,
    onSelectSource: (WorkoutSourceFilter) -> Unit,
    onSelectChartMetric: (TrendChartMetric) -> Unit,
    onSelectBarIndex: (Int) -> Unit,
    onSelectMonthlyRange: (MonthlyRangeOption) -> Unit,
    onSelectMonthlyMetric: (MonthlyChartMetric) -> Unit,
    onSelectMonthlyBarIndex: (Int) -> Unit,
    onOpenExportSheet: () -> Unit,
    onResetFilters: () -> Unit,
    onWorkoutClick: (String) -> Unit,
    onStartWorkoutCatalog: () -> Unit,
    onOpenOcrScan: () -> Unit,
    onRetry: () -> Unit,
    animateCharts: Boolean = true,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Riwayat & Analitik",
                            style = MaterialTheme.typography.titleLarge,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = "Pantau konsistensi dan progres latihan Anda",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = extendedColors.textPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenExportSheet,
                        enabled = !uiState.isLoading && uiState.errorMessage == null
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Unduh Laporan",
                            tint = extendedColors.accentTeal
                        )
                    }
                    StreakBadgePill(
                        streakDays = uiState.dailyStreak,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = extendedColors.textPrimary
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = extendedColors.textPrimary,
                    actionColor = extendedColors.accentTeal,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = extendedColors.accentTeal)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Menyiapkan analitik latihan...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }

            uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Gagal memuat analitik",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(text = "Coba Lagi")
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Filter Periode & Sumber
                    item(key = "analytics_filters") {
                        AnalyticsFilterSection(
                            selectedPeriod = uiState.selectedPeriod,
                            selectedSource = uiState.selectedSource,
                            onSelectPeriod = onSelectPeriod,
                            onSelectSource = onSelectSource
                        )
                    }

                    // 2. Kartu Ringkasan Analitik
                    item(key = "analytics_summary_card") {
                        AnalyticsSummaryCard(
                            summary = uiState.periodSummary,
                            periodLabel = uiState.selectedPeriod.label,
                            dailyStreak = uiState.dailyStreak
                        )
                    }

                    // 3. Grafik Tren 7 Hari (Native Compose Canvas)
                    item(key = "analytics_7day_chart") {
                        SevenDayTrendChartCard(
                            dailyTrend = uiState.dailyTrend,
                            selectedMetric = uiState.selectedChartMetric,
                            selectedBarIndex = uiState.selectedBarIndex,
                            onSelectMetric = onSelectChartMetric,
                            onSelectBarIndex = onSelectBarIndex,
                            animateBars = animateCharts
                        )
                    }

                    // 4. Perbandingan Bulanan (Ringkasan Bulan Ini vs Bulan Lalu + Grafik 6/12 Bulan)
                    item(key = "analytics_monthly_comparison") {
                        MonthlyComparisonSection(
                            comparison = uiState.monthlyComparison,
                            monthlyTrend = uiState.monthlyTrend,
                            selectedRange = uiState.selectedMonthlyRange,
                            selectedMetric = uiState.selectedMonthlyMetric,
                            selectedBarIndex = uiState.selectedMonthlyBarIndex,
                            onSelectRange = onSelectMonthlyRange,
                            onSelectMetric = onSelectMonthlyMetric,
                            onSelectBarIndex = onSelectMonthlyBarIndex,
                            animateBars = animateCharts
                        )
                    }

                    // 5. Kartu Distribusi Olahraga
                    if (uiState.sportDistribution.isNotEmpty()) {
                        item(key = "analytics_sport_distribution") {
                            SportDistributionCard(
                                items = uiState.sportDistribution,
                                animateBars = animateCharts
                            )
                        }
                    }

                    // 6. Header Daftar Riwayat Latihan
                    item(key = "analytics_history_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Riwayat Latihan",
                                style = MaterialTheme.typography.titleMedium,
                                color = extendedColors.textPrimary
                            )
                            Text(
                                text = "${uiState.workouts.size} sesi",
                                style = AktivFitNumericStyles.metricUnit,
                                color = extendedColors.textSecondary
                            )
                        }
                    }

                    if (uiState.workouts.isEmpty()) {
                        item(key = "analytics_empty_state") {
                            HistoryEmptyStateCard(
                                hasAnyRecordedWorkouts = uiState.hasAnyRecordedWorkouts,
                                onResetFilters = onResetFilters,
                                onStartWorkoutCatalog = onStartWorkoutCatalog,
                                onOpenOcrScan = onOpenOcrScan
                            )
                        }
                    } else {
                        items(
                            items = uiState.workouts,
                            key = { it.id }
                        ) { session ->
                            WorkoutHistoryItemCard(
                                session = session,
                                onClick = { onWorkoutClick(session.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakBadgePill(
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val isActive = streakDays > 0
    val accent = if (isActive) extendedColors.statusPositive else extendedColors.textSecondary
    val bg = if (isActive) {
        extendedColors.statusPositiveContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.3f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Whatshot,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "$streakDays Hari",
            style = AktivFitNumericStyles.badgeLabel,
            color = accent
        )
    }
}

@Composable
private fun AnalyticsFilterSection(
    selectedPeriod: AnalyticsPeriodFilter,
    selectedSource: WorkoutSourceFilter,
    onSelectPeriod: (AnalyticsPeriodFilter) -> Unit,
    onSelectSource: (WorkoutSourceFilter) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Filter periode: 7 Hari, 30 Hari, Semua
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsPeriodFilter.entries.forEach { period ->
                val selected = selectedPeriod == period
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPeriod(period) },
                    label = {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = extendedColors.accentTealContainer,
                        selectedLabelColor = extendedColors.accentTeal,
                        containerColor = extendedColors.glassSurface,
                        labelColor = extendedColors.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = extendedColors.glassBorder,
                        selectedBorderColor = extendedColors.accentTeal.copy(alpha = 0.5f)
                    )
                )
            }
        }

        // Filter sumber: Semua, GPS, Indoor, OCR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkoutSourceFilter.entries.forEach { source ->
                val selected = selectedSource == source
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSource(source) },
                    label = {
                        Text(
                            text = source.label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = extendedColors.statusInfoContainer,
                        selectedLabelColor = extendedColors.statusInfo,
                        containerColor = extendedColors.glassSurface,
                        labelColor = extendedColors.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = extendedColors.glassBorder,
                        selectedBorderColor = extendedColors.statusInfo.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
private fun AnalyticsSummaryCard(
    summary: PeriodMetricsSummary,
    periodLabel: String,
    dailyStreak: Int
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ringkasan ($periodLabel)",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = if (summary.totalSessions > 0) {
                        "Rata-rata ${formatCompactDuration(summary.averageDurationSeconds)} per sesi"
                    } else {
                        "Belum ada sesi tercatat di periode ini"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
            }
            StreakBadgePill(streakDays = dailyStreak)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricTile(
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                label = "Total Sesi",
                value = "${formatIndonesianInt(summary.totalSessions)} sesi",
                accent = extendedColors.accentTeal,
                container = extendedColors.accentTealContainer,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricTile(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "Total Kalori",
                value = "${formatIndonesianInt(summary.totalCalories)} kcal",
                accent = extendedColors.statusWarning,
                container = extendedColors.statusWarningContainer,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricTile(
                icon = Icons.Rounded.Timer,
                label = "Total Durasi",
                value = formatCompactDuration(summary.totalDurationSeconds),
                accent = extendedColors.statusPositive,
                container = extendedColors.statusPositiveContainer,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricTile(
                icon = Icons.Rounded.Route,
                label = "Total Jarak",
                value = "${formatDistanceKm(summary.totalDistanceMeters)} km",
                accent = extendedColors.statusInfo,
                container = extendedColors.statusInfoContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = extendedColors.glassBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = AktivFitNumericStyles.metricMedium,
            color = extendedColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Grafik batang tren 7 hari terakhir berbasis Native Compose `Canvas` (tanpa library chart).
 * Mendukung animasi tinggi batang, toggle metrik Kalori / Durasi, garis referensi halus,
 * label hari `Sen`–`Min`, dan nilai interaktif saat batang diketuk.
 */
@Composable
private fun SevenDayTrendChartCard(
    dailyTrend: List<DailyTrendPoint>,
    selectedMetric: TrendChartMetric,
    selectedBarIndex: Int?,
    onSelectMetric: (TrendChartMetric) -> Unit,
    onSelectBarIndex: (Int) -> Unit,
    animateBars: Boolean
) {
    val extendedColors = AktivFitTheme.colors
    val safeTrend = if (dailyTrend.size == 7) {
        dailyTrend
    } else {
        WorkoutAnalyticsCalculator.calculateLast7DaysTrend(emptyList())
    }

    val rawValues = safeTrend.map { point ->
        when (selectedMetric) {
            TrendChartMetric.CALORIES -> point.totalCalories.toFloat()
            TrendChartMetric.DURATION -> (point.totalDurationSeconds / 60f)
        }
    }
    val maxValue = (rawValues.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val hasChartData = rawValues.any { it > 0f }

    val highlightedIndex = selectedBarIndex?.takeIf { it in safeTrend.indices }
        ?: safeTrend.indexOfLast {
            if (selectedMetric == TrendChartMetric.CALORIES) it.totalCalories > 0
            else it.totalDurationSeconds > 0L
        }.takeIf { it >= 0 }

    val animatedRatios = rawValues.mapIndexed { idx, value ->
        val targetRatio = if (hasChartData) (value / maxValue).coerceIn(0f, 1f) else 0f
        if (animateBars) {
            val anim by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = tween(
                    durationMillis = 520,
                    delayMillis = idx * 35,
                    easing = FastOutSlowInEasing
                ),
                label = "trend_bar_$idx"
            )
            anim
        } else {
            targetRatio
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tren 7 Hari Terakhir",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
            }

            // Toggle metrik Kalori / Durasi
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TrendChartMetric.entries.forEach { metric ->
                    val active = metric == selectedMetric
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) extendedColors.accentTealContainer else Color.Transparent
                            )
                            .clickable(role = Role.Button) { onSelectMetric(metric) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = metric.label,
                            style = AktivFitNumericStyles.badgeLabel,
                            color = if (active) extendedColors.accentTeal else extendedColors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tooltip interaktif untuk batang yang diketuk / terbaru aktif
        val activePoint = highlightedIndex?.let { safeTrend[it] }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (activePoint != null && hasChartData) {
                        extendedColors.accentTealContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activePoint != null && hasChartData) {
                val metricText = when (selectedMetric) {
                    TrendChartMetric.CALORIES ->
                        "${formatIndonesianInt(activePoint.totalCalories)} kcal"
                    TrendChartMetric.DURATION ->
                        formatCompactDuration(activePoint.totalDurationSeconds)
                }
                Text(
                    text = "${activePoint.dayLabel} • ${activePoint.sessionCount} sesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.textSecondary
                )
                Text(
                    text = metricText,
                    style = AktivFitNumericStyles.metricSmall,
                    color = extendedColors.accentTeal
                )
            } else {
                Text(
                    text = "Ketuk batang hari untuk melihat detail nilai harian",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Native Compose Canvas untuk 7 batang animasi + garis referensi halus
        val accentTeal = extendedColors.accentTeal
        val accentMuted = extendedColors.accentTeal.copy(alpha = 0.45f)
        val gridLineColor = extendedColors.chartGridLine
        val emptyBarColor = extendedColors.progressTrack

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .pointerInput(safeTrend.size) {
                    detectTapGestures { offset ->
                        if (size.width > 0 && safeTrend.isNotEmpty()) {
                            val slotWidth = size.width.toFloat() / safeTrend.size.toFloat()
                            val tappedIndex = (offset.x / slotWidth)
                                .toInt()
                                .coerceIn(0, safeTrend.lastIndex)
                            onSelectBarIndex(tappedIndex)
                        }
                    }
                }
        ) {
            val chartTop = 8.dp.toPx()
            val chartBottom = size.height - 4.dp.toPx()
            val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)

            // 3 garis referensi horizontal halus
            val gridRatios = listOf(0f, 0.5f, 1f)
            gridRatios.forEach { ratio ->
                val y = chartBottom - (chartHeight * ratio)
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val count = safeTrend.size
            val slotWidth = size.width / count.toFloat()
            val barWidth = (slotWidth * 0.46f).coerceIn(14.dp.toPx(), 28.dp.toPx())
            val cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            val minPlaceholderHeight = 6.dp.toPx()

            for (i in 0 until count) {
                val ratio = animatedRatios[i]
                val isSelected = highlightedIndex == i
                val barLeft = i * slotWidth + (slotWidth - barWidth) / 2f

                // Track latar tipis untuk setiap kolom
                drawRoundRect(
                    color = emptyBarColor.copy(alpha = 0.42f),
                    topLeft = Offset(barLeft, chartTop),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = cornerRadius
                )

                if (ratio > 0.005f) {
                    val barHeight = (chartHeight * ratio).coerceAtLeast(minPlaceholderHeight)
                    val barTop = chartBottom - barHeight
                    drawRoundRect(
                        color = if (isSelected) accentTeal else accentMuted,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Label hari Bahasa Indonesia (Sen - Min) yang juga bisa diketuk
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            safeTrend.forEachIndexed { idx, point ->
                val isSelected = highlightedIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { onSelectBarIndex(idx) }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            extendedColors.accentTeal
                        } else {
                            extendedColors.textSecondary
                        }
                    )
                }
            }
        }
    }
}

/**
 * Bagian **Perbandingan Bulanan** berisi:
 * 1. Ringkasan Bulan Ini vs Bulan Lalu dengan badge persentase tren (`+...%` / `Baru` aksen Teal,
 *    `-...%` aksen Rose, atau `0%` netral).
 * 2. Grafik Batang Komparasi Bulanan (Native Compose `Canvas`) mendukung rentang 6 / 12 Bulan
 *    dan metrik Kalori / Durasi / Jarak / Sesi, responsif tanpa tabrakan label di layar HP.
 */
@Composable
fun MonthlyComparisonSection(
    comparison: MonthlyComparisonSummary?,
    monthlyTrend: List<MonthlyActivityPoint>,
    selectedRange: MonthlyRangeOption,
    selectedMetric: MonthlyChartMetric,
    selectedBarIndex: Int?,
    onSelectRange: (MonthlyRangeOption) -> Unit,
    onSelectMetric: (MonthlyChartMetric) -> Unit,
    onSelectBarIndex: (Int) -> Unit,
    animateBars: Boolean = true,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val safeMonthlyTrend = remember(monthlyTrend, selectedRange) {
        if (monthlyTrend.isNotEmpty()) {
            monthlyTrend
        } else {
            WorkoutAnalyticsCalculator.calculateMonthlyTrend(
                workouts = emptyList(),
                monthsCount = selectedRange.monthsCount
            )
        }
    }
    val safeComparison = comparison ?: WorkoutAnalyticsCalculator.calculateMonthlyComparison(emptyList())

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Kartu 1: Ringkasan Bulan Ini vs Bulan Lalu
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(extendedColors.accentTealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perbandingan Bulanan",
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary
                    )
                    Text(
                        text = "${safeComparison.currentMonth.fullMonthLabel} vs ${safeComparison.previousMonth.fullMonthLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthlyDeltaMetricTile(
                    label = "Kalori",
                    currentValue = "${formatIndonesianInt(safeComparison.currentMonth.totalCalories)} kcal",
                    previousValue = "Lalu: ${formatIndonesianInt(safeComparison.previousMonth.totalCalories)} kcal",
                    deltaPercent = safeComparison.caloriesDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
                MonthlyDeltaMetricTile(
                    label = "Durasi",
                    currentValue = formatCompactDuration(safeComparison.currentMonth.totalDurationSeconds),
                    previousValue = "Lalu: ${formatCompactDuration(safeComparison.previousMonth.totalDurationSeconds)}",
                    deltaPercent = safeComparison.durationDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthlyDeltaMetricTile(
                    label = "Jarak",
                    currentValue = "${formatDistanceKm(safeComparison.currentMonth.totalDistanceMeters)} km",
                    previousValue = "Lalu: ${formatDistanceKm(safeComparison.previousMonth.totalDistanceMeters)} km",
                    deltaPercent = safeComparison.distanceDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
                MonthlyDeltaMetricTile(
                    label = "Sesi",
                    currentValue = "${formatIndonesianInt(safeComparison.currentMonth.sessionCount)} sesi",
                    previousValue = "Lalu: ${formatIndonesianInt(safeComparison.previousMonth.sessionCount)} sesi",
                    deltaPercent = safeComparison.sessionsDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Kartu 2: Grafik Batang Komparasi Bulanan (6 Bulan / 12 Bulan & 4 Metrik)
        MonthlyBarChartCard(
            monthlyTrend = safeMonthlyTrend,
            selectedRange = selectedRange,
            selectedMetric = selectedMetric,
            selectedBarIndex = selectedBarIndex,
            onSelectRange = onSelectRange,
            onSelectMetric = onSelectMetric,
            onSelectBarIndex = onSelectBarIndex,
            animateBars = animateBars
        )
    }
}

@Composable
private fun MonthlyDeltaMetricTile(
    label: String,
    currentValue: String,
    previousValue: String,
    deltaPercent: Int?,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = extendedColors.glassBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MonthlyDeltaBadge(deltaPercent = deltaPercent)
        }
        Text(
            text = currentValue,
            style = AktivFitNumericStyles.metricMedium,
            color = extendedColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = previousValue,
            style = AktivFitNumericStyles.metricUnit,
            color = extendedColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthlyDeltaBadge(deltaPercent: Int?) {
    val extendedColors = AktivFitTheme.colors

    val (text, tint, container, icon) = when {
        deltaPercent == null -> Quadruple(
            "Baru",
            extendedColors.accentTeal,
            extendedColors.accentTealContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )

        deltaPercent > 0 -> Quadruple(
            "+$deltaPercent%",
            extendedColors.accentTeal,
            extendedColors.accentTealContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )

        deltaPercent < 0 -> Quadruple(
            "$deltaPercent%",
            extendedColors.heartRateRose,
            extendedColors.heartRateRoseContainer,
            Icons.AutoMirrored.Rounded.TrendingDown
        )

        else -> Quadruple(
            "0%",
            extendedColors.textSecondary,
            MaterialTheme.colorScheme.surfaceVariant,
            null
        )
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            style = AktivFitNumericStyles.badgeLabel,
            color = tint,
            maxLines = 1
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun MonthlyBarChartCard(
    monthlyTrend: List<MonthlyActivityPoint>,
    selectedRange: MonthlyRangeOption,
    selectedMetric: MonthlyChartMetric,
    selectedBarIndex: Int?,
    onSelectRange: (MonthlyRangeOption) -> Unit,
    onSelectMetric: (MonthlyChartMetric) -> Unit,
    onSelectBarIndex: (Int) -> Unit,
    animateBars: Boolean
) {
    val extendedColors = AktivFitTheme.colors

    val rawValues = monthlyTrend.map { point ->
        when (selectedMetric) {
            MonthlyChartMetric.CALORIES -> point.totalCalories.toFloat()
            MonthlyChartMetric.DURATION -> point.totalDurationSeconds / 60f
            MonthlyChartMetric.DISTANCE -> (point.totalDistanceMeters / 1000.0).toFloat()
            MonthlyChartMetric.SESSIONS -> point.sessionCount.toFloat()
        }
    }
    val maxValue = (rawValues.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val hasChartData = rawValues.any { it > 0f }

    val currentMonthIndex = monthlyTrend.lastIndex
    val activeDetailIndex = selectedBarIndex?.takeIf { it in monthlyTrend.indices }
        ?: currentMonthIndex.takeIf { it >= 0 }

    val animatedRatios = rawValues.mapIndexed { idx, value ->
        val targetRatio = if (hasChartData) (value / maxValue).coerceIn(0f, 1f) else 0f
        if (animateBars) {
            val anim by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = tween(
                    durationMillis = 520,
                    delayMillis = idx * 25,
                    easing = FastOutSlowInEasing
                ),
                label = "monthly_bar_$idx"
            )
            anim
        } else {
            targetRatio
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        // Header + Toggle 6 Bulan / 12 Bulan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Grafik Bulanan",
                style = MaterialTheme.typography.titleMedium,
                color = extendedColors.textPrimary
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MonthlyRangeOption.entries.forEach { range ->
                    val active = range == selectedRange
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) extendedColors.accentTealContainer else Color.Transparent
                            )
                            .clickable(role = Role.Button) { onSelectRange(range) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = range.label,
                            style = AktivFitNumericStyles.badgeLabel,
                            color = if (active) extendedColors.accentTeal else extendedColors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pilihan 4 metrik: Kalori / Durasi / Jarak / Sesi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MonthlyChartMetric.entries.forEach { metric ->
                val active = metric == selectedMetric
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (active) {
                                extendedColors.accentTealContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (active) {
                                extendedColors.accentTeal.copy(alpha = 0.55f)
                            } else {
                                extendedColors.glassBorder
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(role = Role.Button) { onSelectMetric(metric) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = metric.label,
                        style = AktivFitNumericStyles.badgeLabel,
                        color = if (active) extendedColors.accentTeal else extendedColors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Kartu detail interaktif saat salah satu batang bulan diketuk (default: bulan berjalan)
        val detailPoint = activeDetailIndex?.let { monthlyTrend[it] }
        if (detailPoint != null) {
            val isCurrentMonth = activeDetailIndex == currentMonthIndex
            val primaryValue = when (selectedMetric) {
                MonthlyChartMetric.CALORIES -> "${formatIndonesianInt(detailPoint.totalCalories)} kcal"
                MonthlyChartMetric.DURATION -> formatCompactDuration(detailPoint.totalDurationSeconds)
                MonthlyChartMetric.DISTANCE -> "${formatDistanceKm(detailPoint.totalDistanceMeters)} km"
                MonthlyChartMetric.SESSIONS -> "${formatIndonesianInt(detailPoint.sessionCount)} sesi"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.accentTealContainer.copy(alpha = 0.48f))
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCurrentMonth) {
                            "${detailPoint.fullMonthLabel} (Bulan Ini)"
                        } else {
                            detailPoint.fullMonthLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = extendedColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = primaryValue,
                        style = AktivFitNumericStyles.metricSmall,
                        color = extendedColors.accentTeal
                    )
                }
                Text(
                    text = "${detailPoint.sessionCount} sesi • ${formatIndonesianInt(detailPoint.totalCalories)} kcal • ${formatCompactDuration(detailPoint.totalDurationSeconds)} • ${formatDistanceKm(detailPoint.totalDistanceMeters)} km",
                    style = AktivFitNumericStyles.metricUnit,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Area grafik responsif: mode 12 Bulan scrollable horizontal dengan slot minimum 40.dp
        // agar label Jan–Des tidak pernah saling bertumpuk pada layar HP standar.
        val accentTeal = extendedColors.accentTeal
        val currentMonthBarColor = extendedColors.accentTeal.copy(alpha = 0.78f)
        val regularBarColor = extendedColors.accentTeal.copy(alpha = 0.38f)
        val gridLineColor = extendedColors.chartGridLine
        val emptyBarColor = extendedColors.progressTrack

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = this.maxWidth
            val minSlotWidth = if (monthlyTrend.size > 6) 40.dp else 44.dp
            val neededWidth = minSlotWidth * monthlyTrend.size
            val isHorizontallyScrollable = neededWidth > availableWidth
            val chartWidth = if (isHorizontallyScrollable) neededWidth else availableWidth
            val horizontalScrollState = rememberScrollState()

            LaunchedEffect(selectedRange, monthlyTrend.size, isHorizontallyScrollable) {
                if (isHorizontallyScrollable) {
                    horizontalScrollState.scrollTo(horizontalScrollState.maxValue)
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                val scrollModifier = if (isHorizontallyScrollable) {
                    Modifier.horizontalScroll(horizontalScrollState)
                } else {
                    Modifier
                }

                Box(modifier = Modifier.fillMaxWidth().then(scrollModifier)) {
                    Column(modifier = Modifier.width(chartWidth)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .pointerInput(monthlyTrend.size) {
                                    detectTapGestures { offset ->
                                        if (size.width > 0 && monthlyTrend.isNotEmpty()) {
                                            val slotWidth =
                                                size.width.toFloat() / monthlyTrend.size.toFloat()
                                            val tappedIndex = (offset.x / slotWidth)
                                                .toInt()
                                                .coerceIn(0, monthlyTrend.lastIndex)
                                            onSelectBarIndex(tappedIndex)
                                        }
                                    }
                                }
                        ) {
                            val chartTop = 8.dp.toPx()
                            val chartBottom = size.height - 4.dp.toPx()
                            val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)

                            // 3 garis panduan horizontal halus
                            listOf(0f, 0.5f, 1f).forEach { ratio ->
                                val y = chartBottom - (chartHeight * ratio)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val count = monthlyTrend.size
                            val slotWidth = size.width / count.toFloat()
                            val barWidth = (slotWidth * 0.48f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                            val cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            val minPlaceholderHeight = 6.dp.toPx()

                            for (i in 0 until count) {
                                val ratio = animatedRatios[i]
                                val isSelected = activeDetailIndex == i
                                val isCurrentMonth = i == currentMonthIndex
                                val barLeft = i * slotWidth + (slotWidth - barWidth) / 2f

                                // Track latar tipis
                                drawRoundRect(
                                    color = emptyBarColor.copy(alpha = 0.42f),
                                    topLeft = Offset(barLeft, chartTop),
                                    size = Size(barWidth, chartHeight),
                                    cornerRadius = cornerRadius
                                )

                                if (ratio > 0.005f) {
                                    val barHeight =
                                        (chartHeight * ratio).coerceAtLeast(minPlaceholderHeight)
                                    val barTop = chartBottom - barHeight
                                    val barColor = when {
                                        isSelected -> accentTeal
                                        isCurrentMonth -> currentMonthBarColor
                                        else -> regularBarColor
                                    }
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(barLeft, barTop),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = cornerRadius
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Label bulan singkat (Jul–Des / Jan–Des) tanpa bertumpuk
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            monthlyTrend.forEachIndexed { idx, point ->
                                val isSelected = activeDetailIndex == idx
                                val isCurrentMonth = idx == currentMonthIndex
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) {
                                                extendedColors.accentTealContainer.copy(alpha = 0.5f)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable(role = Role.Button) { onSelectBarIndex(idx) }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = point.yearMonthLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected || isCurrentMonth) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        color = when {
                                            isSelected -> extendedColors.accentTeal
                                            isCurrentMonth -> extendedColors.textPrimary
                                            else -> extendedColors.textSecondary
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (isHorizontallyScrollable) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Geser ke kiri/kanan untuk melihat seluruh 12 bulan",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Konten `ModalBottomSheet` **"Unduh Laporan Riwayat"** yang mendukung pemilihan periode
 * (`Mingguan`, `Bulanan`, `Tahunan`), pratinjau langsung metrik periode terpilih, pemilihan format
 * (`PDF` & `CSV`), serta tombol aksi unduh dengan penanganan 0 sesi dan status loading.
 */
@Composable
fun ExportReportSheetContent(
    selectedPeriod: ReportPeriod,
    selectedFormat: ReportFormat,
    previewSummary: PeriodMetricsSummary,
    previewRangeLabel: String,
    isExporting: Boolean,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onSelectFormat: (ReportFormat) -> Unit,
    onConfirmDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val hasSessions = previewSummary.totalSessions > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Bottom Sheet
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "Unduh Laporan Riwayat",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "Pilih periode dan format file yang ingin disimpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
            }
        }

        // 1. Pilihan Periode Laporan
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Periode Laporan",
                style = MaterialTheme.typography.labelLarge,
                color = extendedColors.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    val selected = period == selectedPeriod
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) {
                                    extendedColors.accentTealContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) {
                                    extendedColors.accentTeal
                                } else {
                                    extendedColors.glassBorder
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = !isExporting, role = Role.Button) {
                                onSelectPeriod(period)
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) extendedColors.accentTeal else extendedColors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = period.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 2. Kartu Pratinjau Langsung Periode Terpilih
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pratinjau ${selectedPeriod.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = previewRangeLabel.ifBlank { selectedPeriod.subtitle },
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportPreviewStatItem(
                    label = "Total Sesi",
                    value = "${formatIndonesianInt(previewSummary.totalSessions)} sesi",
                    modifier = Modifier.weight(1f)
                )
                ExportPreviewStatItem(
                    label = "Total Kalori",
                    value = "${formatIndonesianInt(previewSummary.totalCalories)} kcal",
                    modifier = Modifier.weight(1f)
                )
                ExportPreviewStatItem(
                    label = "Total Jarak",
                    value = "${formatDistanceKm(previewSummary.totalDistanceMeters)} km",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Pilihan Format File (PDF / CSV)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Format File",
                style = MaterialTheme.typography.labelLarge,
                color = extendedColors.textPrimary
            )
            ReportFormat.entries.forEach { format ->
                val selected = format == selectedFormat
                val icon = when (format) {
                    ReportFormat.PDF -> Icons.Rounded.PictureAsPdf
                    ReportFormat.CSV -> Icons.Rounded.TableChart
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) {
                                extendedColors.accentTealContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) {
                                extendedColors.accentTeal
                            } else {
                                extendedColors.glassBorder
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isExporting, role = Role.Button) {
                            onSelectFormat(format)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    extendedColors.accentTeal.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) extendedColors.accentTeal else extendedColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = format.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = format.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary
                        )
                    }

                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Terpilih",
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Pesan ramah bila belum ada sesi pada periode terpilih
        if (!hasSessions) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.statusWarningContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = extendedColors.statusWarning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Belum ada sesi latihan pada periode ${selectedPeriod.label.lowercase()} untuk diunduh. Pilih periode lain atau catat latihan terlebih dahulu.",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textPrimary
                )
            }
        }

        // 4. Tombol Unduh Laporan
        Button(
            onClick = onConfirmDownload,
            enabled = hasSessions && !isExporting,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "Menyimpan laporan...")
            } else {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Unduh Laporan")
            }
        }
    }
}

@Composable
private fun ExportPreviewStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extendedColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = AktivFitNumericStyles.metricSmall,
            color = extendedColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SportDistributionCard(
    items: List<SportDistributionItem>,
    animateBars: Boolean
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Distribusi Olahraga",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary
        )
        Text(
            text = "Proporsi jenis olahraga yang paling sering dilakukan",
            style = MaterialTheme.typography.labelSmall,
            color = extendedColors.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEachIndexed { index, item ->
                val percentText = "${(item.percentage * 100f).roundToInt()}%"
                val progress = if (animateBars) {
                    val animated by animateFloatAsState(
                        targetValue = item.percentage.coerceIn(0f, 1f),
                        animationSpec = tween(
                            durationMillis = 550,
                            delayMillis = index * 50,
                            easing = FastOutSlowInEasing
                        ),
                        label = "sport_dist_$index"
                    )
                    animated
                } else {
                    item.percentage.coerceIn(0f, 1f)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(extendedColors.accentTealContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = sportIconFor(item.sportName),
                                    contentDescription = null,
                                    tint = extendedColors.accentTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = item.sportName,
                                style = MaterialTheme.typography.labelLarge,
                                color = extendedColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = "${item.sessionCount} sesi • ${formatIndonesianInt(item.totalCalories)} kcal • $percentText",
                            style = AktivFitNumericStyles.metricUnit,
                            color = extendedColors.textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(extendedColors.progressTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(extendedColors.accentTeal)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu satu baris riwayat sesi latihan (digunakan di `HistoryAnalyticsScreen`).
 */
@Composable
fun WorkoutHistoryItemCard(
    session: WorkoutSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIconFor(session.sportName),
                    contentDescription = session.sportName,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = session.sportName.ifBlank { "Olahraga" },
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    WorkoutSourceBadge(source = session.source)
                }

                Text(
                    text = formatIndonesianDateTime(
                        if (session.startedAt > 0L) session.startedAt else session.finishedAt
                    ),
                    style = AktivFitNumericStyles.metricUnit,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Ikon status sinkronisasi cloud
            Icon(
                imageVector = if (session.isSyncedToCloud) {
                    Icons.Rounded.CloudDone
                } else {
                    Icons.Rounded.CloudOff
                },
                contentDescription = if (session.isSyncedToCloud) {
                    "Tersinkron ke Cloud"
                } else {
                    "Belum tersinkron ke Cloud"
                },
                tint = if (session.isSyncedToCloud) {
                    extendedColors.statusPositive
                } else {
                    extendedColors.statusWarning
                },
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Baris metrik ringkas: Durasi, Kalori, Jarak/Pace (bila > 0), Detak Jantung (bila ada)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutMetricInline(
                icon = Icons.Rounded.Timer,
                text = formatCompactDuration(session.durationSeconds),
                tint = extendedColors.accentTeal
            )
            WorkoutMetricInline(
                icon = Icons.Rounded.LocalFireDepartment,
                text = "${formatIndonesianInt(session.caloriesBurned)} kcal",
                tint = extendedColors.statusWarning
            )
            if (session.distanceMeters > 0.0) {
                WorkoutMetricInline(
                    icon = Icons.Rounded.Route,
                    text = "${formatDistanceKm(session.distanceMeters)} km",
                    tint = extendedColors.statusInfo
                )
            }
            if (session.avgPaceSecPerKm > 0 && session.distanceMeters > 0.0) {
                WorkoutMetricInline(
                    icon = Icons.Rounded.Speed,
                    text = "${formatPace(session.avgPaceSecPerKm)}/km",
                    tint = extendedColors.statusPositive
                )
            }
            val hr = session.avgHeartRate
            if (hr != null && hr > 0) {
                WorkoutMetricInline(
                    icon = Icons.Rounded.Favorite,
                    text = "$hr BPM",
                    tint = extendedColors.heartRateRose
                )
            }
        }
    }
}

@Composable
private fun WorkoutSourceBadge(source: WorkoutSource) {
    val extendedColors = AktivFitTheme.colors
    val (accent, container) = when (source) {
        WorkoutSource.GPS_TRACKING -> extendedColors.accentTeal to extendedColors.accentTealContainer
        WorkoutSource.INDOOR_TIMER -> extendedColors.statusSleep to extendedColors.statusSleepContainer
        WorkoutSource.OCR_SCAN -> extendedColors.statusInfo to extendedColors.statusInfoContainer
        WorkoutSource.MANUAL -> extendedColors.textSecondary to MaterialTheme.colorScheme.surfaceVariant
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = source.shortBadgeLabel(),
            style = AktivFitNumericStyles.badgeLabel,
            color = accent
        )
    }
}

@Composable
private fun WorkoutMetricInline(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    val extendedColors = AktivFitTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = AktivFitNumericStyles.metricSmall,
            color = extendedColors.textPrimary
        )
    }
}

@Composable
private fun HistoryEmptyStateCard(
    hasAnyRecordedWorkouts: Boolean,
    onResetFilters: () -> Unit,
    onStartWorkoutCatalog: () -> Unit,
    onOpenOcrScan: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (hasAnyRecordedWorkouts) {
                    "Tidak ada sesi pada filter ini"
                } else {
                    "Belum ada riwayat latihan"
                },
                style = MaterialTheme.typography.titleMedium,
                color = extendedColors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (hasAnyRecordedWorkouts) {
                    "Ubah filter periode atau sumber pencatatan untuk melihat sesi olahraga lainnya."
                } else {
                    "Mulai sesi olahraga dengan pelacakan GPS/timer atau pindai layar smartwatch Anda menggunakan Smart OCR."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (hasAnyRecordedWorkouts) {
                Button(
                    onClick = onResetFilters,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "Tampilkan Semua Riwayat")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartWorkoutCatalog,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Mulai Olahraga",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenOcrScan,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Scan OCR",
                            color = extendedColors.accentTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun previewSampleMonthlyTrend(): List<MonthlyActivityPoint> = listOf(
    MonthlyActivityPoint(2026, 7, "Jul", "Juli 2026", 8, 2450, 14_400L, 32_000.0),
    MonthlyActivityPoint(2026, 8, "Agu", "Agustus 2026", 10, 3120, 18_900L, 41_500.0),
    MonthlyActivityPoint(2026, 9, "Sep", "September 2026", 7, 2180, 12_600L, 28_400.0),
    MonthlyActivityPoint(2026, 10, "Okt", "Oktober 2026", 12, 3680, 21_600L, 49_200.0),
    MonthlyActivityPoint(2026, 11, "Nov", "November 2026", 9, 2900, 17_100L, 38_000.0),
    MonthlyActivityPoint(2026, 12, "Des", "Desember 2026", 11, 3480, 16_200L, 45_600.0)
)

private fun previewSampleMonthlyComparison(): MonthlyComparisonSummary {
    val trend = previewSampleMonthlyTrend()
    return MonthlyComparisonSummary(
        currentMonth = trend[5],
        previousMonth = trend[4],
        caloriesDeltaPercent = 20,
        durationDeltaPercent = -5,
        distanceDeltaPercent = 20,
        sessionsDeltaPercent = 22
    )
}

private fun previewPopulatedAnalyticsState(): HistoryAnalyticsUiState {
    val sampleDate = LocalDate.of(2026, 12, 6)
    val sampleWorkouts = listOf(
        previewSampleGpsWorkout(),
        WorkoutSession(
            id = "preview-indoor-2",
            userId = "preview-user",
            sportName = "Badminton",
            isOutdoor = false,
            durationSeconds = 3000L,
            distanceMeters = 0.0,
            avgPaceSecPerKm = 0,
            caloriesBurned = 390,
            avgHeartRate = 141,
            source = WorkoutSource.INDOOR_TIMER,
            startedAt = 1796425200000L,
            finishedAt = 1796428200000L,
            isSyncedToCloud = true
        ),
        WorkoutSession(
            id = "preview-ocr-3",
            userId = "preview-user",
            sportName = "Treadmill",
            isOutdoor = false,
            durationSeconds = 1800L,
            distanceMeters = 4100.0,
            avgPaceSecPerKm = 439,
            caloriesBurned = 295,
            avgHeartRate = 149,
            source = WorkoutSource.OCR_SCAN,
            startedAt = 1796338800000L,
            finishedAt = 1796340600000L,
            isSyncedToCloud = false
        )
    )

    val trend = listOf(
        DailyTrendPoint(sampleDate.minusDays(6), "Sen", 280, 1800L, 1),
        DailyTrendPoint(sampleDate.minusDays(5), "Sel", 0, 0L, 0),
        DailyTrendPoint(sampleDate.minusDays(4), "Rab", 340, 2100L, 1),
        DailyTrendPoint(sampleDate.minusDays(3), "Kam", 295, 1800L, 1),
        DailyTrendPoint(sampleDate.minusDays(2), "Jum", 410, 2700L, 2),
        DailyTrendPoint(sampleDate.minusDays(1), "Sab", 390, 3000L, 1),
        DailyTrendPoint(sampleDate, "Min", 368, 2145L, 1)
    )

    return HistoryAnalyticsUiState(
        isLoading = false,
        selectedPeriod = AnalyticsPeriodFilter.LAST_7_DAYS,
        selectedSource = WorkoutSourceFilter.ALL,
        selectedChartMetric = TrendChartMetric.CALORIES,
        selectedBarIndex = 6,
        periodSummary = WorkoutAnalyticsCalculator.summarizeFilteredWorkouts(sampleWorkouts),
        dailyTrend = trend,
        monthlyTrend = previewSampleMonthlyTrend(),
        monthlyComparison = previewSampleMonthlyComparison(),
        sportDistribution = WorkoutAnalyticsCalculator.calculateSportDistribution(sampleWorkouts),
        workouts = sampleWorkouts,
        hasAnyRecordedWorkouts = true,
        dailyStreak = 5
    )
}

private fun previewEmptyAnalyticsState(): HistoryAnalyticsUiState {
    val sampleDate = LocalDate.of(2026, 12, 6)
    val emptyTrend = (0L..6L).map { offset ->
        val d = sampleDate.minusDays(6L - offset)
        DailyTrendPoint(
            date = d,
            dayLabel = WorkoutAnalyticsCalculator.indonesianShortDayLabel(d.dayOfWeek),
            totalCalories = 0,
            totalDurationSeconds = 0L,
            sessionCount = 0
        )
    }
    return HistoryAnalyticsUiState(
        isLoading = false,
        dailyTrend = emptyTrend,
        hasAnyRecordedWorkouts = false,
        dailyStreak = 0
    )
}

@Preview(
    name = "HistoryAnalyticsScreen - Data Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun HistoryAnalyticsPopulatedLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HistoryAnalyticsScreenContent(
                uiState = previewPopulatedAnalyticsState(),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectPeriod = {},
                onSelectSource = {},
                onSelectChartMetric = {},
                onSelectBarIndex = {},
                onSelectMonthlyRange = {},
                onSelectMonthlyMetric = {},
                onSelectMonthlyBarIndex = {},
                onOpenExportSheet = {},
                onResetFilters = {},
                onWorkoutClick = {},
                onStartWorkoutCatalog = {},
                onOpenOcrScan = {},
                onRetry = {},
                animateCharts = false
            )
        }
    }
}

@Preview(
    name = "HistoryAnalyticsScreen - Data Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryAnalyticsPopulatedDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HistoryAnalyticsScreenContent(
                uiState = previewPopulatedAnalyticsState(),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectPeriod = {},
                onSelectSource = {},
                onSelectChartMetric = {},
                onSelectBarIndex = {},
                onSelectMonthlyRange = {},
                onSelectMonthlyMetric = {},
                onSelectMonthlyBarIndex = {},
                onOpenExportSheet = {},
                onResetFilters = {},
                onWorkoutClick = {},
                onStartWorkoutCatalog = {},
                onOpenOcrScan = {},
                onRetry = {},
                animateCharts = false
            )
        }
    }
}

@Preview(
    name = "HistoryAnalyticsScreen - Empty Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun HistoryAnalyticsEmptyLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HistoryAnalyticsScreenContent(
                uiState = previewEmptyAnalyticsState(),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectPeriod = {},
                onSelectSource = {},
                onSelectChartMetric = {},
                onSelectBarIndex = {},
                onSelectMonthlyRange = {},
                onSelectMonthlyMetric = {},
                onSelectMonthlyBarIndex = {},
                onOpenExportSheet = {},
                onResetFilters = {},
                onWorkoutClick = {},
                onStartWorkoutCatalog = {},
                onOpenOcrScan = {},
                onRetry = {},
                animateCharts = false
            )
        }
    }
}

@Preview(
    name = "HistoryAnalyticsScreen - Empty Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryAnalyticsEmptyDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HistoryAnalyticsScreenContent(
                uiState = previewEmptyAnalyticsState(),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectPeriod = {},
                onSelectSource = {},
                onSelectChartMetric = {},
                onSelectBarIndex = {},
                onSelectMonthlyRange = {},
                onSelectMonthlyMetric = {},
                onSelectMonthlyBarIndex = {},
                onOpenExportSheet = {},
                onResetFilters = {},
                onWorkoutClick = {},
                onStartWorkoutCatalog = {},
                onOpenOcrScan = {},
                onRetry = {},
                animateCharts = false
            )
        }
    }
}

@Preview(
    name = "Perbandingan Bulanan - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun MonthlyComparisonSectionLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                MonthlyComparisonSection(
                    comparison = previewSampleMonthlyComparison(),
                    monthlyTrend = previewSampleMonthlyTrend(),
                    selectedRange = MonthlyRangeOption.SIX_MONTHS,
                    selectedMetric = MonthlyChartMetric.CALORIES,
                    selectedBarIndex = 5,
                    onSelectRange = {},
                    onSelectMetric = {},
                    onSelectBarIndex = {},
                    animateBars = false
                )
            }
        }
    }
}

@Preview(
    name = "Perbandingan Bulanan - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun MonthlyComparisonSectionDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                MonthlyComparisonSection(
                    comparison = previewSampleMonthlyComparison(),
                    monthlyTrend = previewSampleMonthlyTrend(),
                    selectedRange = MonthlyRangeOption.SIX_MONTHS,
                    selectedMetric = MonthlyChartMetric.CALORIES,
                    selectedBarIndex = 5,
                    onSelectRange = {},
                    onSelectMetric = {},
                    onSelectBarIndex = {},
                    animateBars = false
                )
            }
        }
    }
}

@Preview(
    name = "BottomSheet Unduh Laporan - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun ExportReportSheetLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ExportReportSheetContent(
                selectedPeriod = ReportPeriod.MONTHLY,
                selectedFormat = ReportFormat.PDF,
                previewSummary = PeriodMetricsSummary(
                    totalSessions = 11,
                    totalCalories = 3480,
                    totalDurationSeconds = 16_200L,
                    totalDistanceMeters = 45_600.0,
                    averageDurationSeconds = 1472L
                ),
                previewRangeLabel = "Desember 2026",
                isExporting = false,
                onSelectPeriod = {},
                onSelectFormat = {},
                onConfirmDownload = {},
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Preview(
    name = "BottomSheet Unduh Laporan - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ExportReportSheetDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ExportReportSheetContent(
                selectedPeriod = ReportPeriod.YEARLY,
                selectedFormat = ReportFormat.CSV,
                previewSummary = PeriodMetricsSummary(
                    totalSessions = 84,
                    totalCalories = 26_920,
                    totalDurationSeconds = 148_500L,
                    totalDistanceMeters = 312_400.0,
                    averageDurationSeconds = 1767L
                ),
                previewRangeLabel = "Tahun 2026 (Jan – Des 2026)",
                isExporting = false,
                onSelectPeriod = {},
                onSelectFormat = {},
                onConfirmDownload = {},
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

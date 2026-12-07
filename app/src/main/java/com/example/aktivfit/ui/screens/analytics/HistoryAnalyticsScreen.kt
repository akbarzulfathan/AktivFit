package com.example.aktivfit.ui.screens.analytics

import android.content.res.Configuration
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.aktivfit.domain.analytics.AnalyticsPeriodFilter
import com.example.aktivfit.domain.analytics.DailyTrendPoint
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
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
 * Native Compose `Canvas`, distribusi olahraga, serta daftar riwayat latihan terurut terbaru.
 */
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

    LaunchedEffect(deletedFeedbackMessage) {
        val message = deletedFeedbackMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            onConsumeDeletedFeedback()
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
        onResetFilters = viewModel::onResetFilters,
        onWorkoutClick = onWorkoutClick,
        onStartWorkoutCatalog = onStartWorkoutCatalog,
        onOpenOcrScan = onOpenOcrScan,
        onRetry = viewModel::observeAnalytics,
        modifier = modifier
    )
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

                    // 4. Kartu Distribusi Olahraga
                    if (uiState.sportDistribution.isNotEmpty()) {
                        item(key = "analytics_sport_distribution") {
                            SportDistributionCard(
                                items = uiState.sportDistribution,
                                animateBars = animateCharts
                            )
                        }
                    }

                    // 5. Header Daftar Riwayat Latihan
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

package com.example.aktivfit.ui.screens.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.aktivfit.data.local.DefaultCatalogData
import com.example.aktivfit.domain.analytics.PeriodMetricsSummary
import com.example.aktivfit.domain.analytics.TodayWorkoutSummary
import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.domain.step.DailyStepCalculator
import com.example.aktivfit.ui.components.DailyTargetProgressRing
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.components.MetricAccentTone
import com.example.aktivfit.ui.components.MetricStatCard
import com.example.aktivfit.ui.screens.analytics.WorkoutHistoryItemCard
import com.example.aktivfit.ui.screens.analytics.previewSampleGpsWorkout
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.CustomTabHelper
import com.example.aktivfit.ui.utils.formatCompactDuration
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatIndonesianInt
import com.example.aktivfit.ui.utils.formatRupiah
import kotlin.math.roundToInt

private const val DEFAULT_DAILY_CALORIE_GOAL = UserProfile.DEFAULT_DAILY_CALORIE_GOAL

private fun hasActivityRecognitionPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        true
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenShopTab: () -> Unit = {},
    onOpenOcrScan: () -> Unit = {},
    onOpenHistoryAnalytics: () -> Unit = {},
    onOpenActivityTab: () -> Unit = {},
    onWorkoutClick: (String) -> Unit = {},
    deletedFeedbackMessage: String? = null,
    onConsumeDeletedFeedback: () -> Unit = {},
    userProfile: UserProfile? = null,
    onOpenAdminDashboard: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()

    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onStepPermissionResult(
            granted || hasActivityRecognitionPermission(context)
        )
    }

    LaunchedEffect(context) {
        viewModel.onStepPermissionResult(hasActivityRecognitionPermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onStepPermissionResult(hasActivityRecognitionPermission(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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

    HomeScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        isDarkTheme = isDarkTheme,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onToggleTheme = onToggleTheme,
        onProfileClick = onProfileClick,
        onOpenShopTab = onOpenShopTab,
        onOpenOcrScan = onOpenOcrScan,
        onOpenHistoryAnalytics = onOpenHistoryAnalytics,
        onOpenActivityTab = onOpenActivityTab,
        onWorkoutClick = onWorkoutClick,
        onProductClick = { product ->
            CustomTabHelper.openUrl(
                context = context,
                url = product.affiliateUrl,
                toolbarColor = toolbarColor,
                isDarkTheme = isDarkTheme
            )
        },
        onRequestStepPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            } else {
                viewModel.onStepPermissionResult(true)
            }
        },
        onRetry = viewModel::onRetry,
        userProfile = userProfile,
        onOpenAdminDashboard = onOpenAdminDashboard,
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    isDarkTheme: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onProfileClick: () -> Unit,
    onRetry: () -> Unit,
    onOpenShopTab: () -> Unit = {},
    onOpenOcrScan: () -> Unit = {},
    onOpenHistoryAnalytics: () -> Unit = {},
    onOpenActivityTab: () -> Unit = {},
    onWorkoutClick: (String) -> Unit = {},
    onProductClick: (ShopProduct) -> Unit = {},
    onRequestStepPermission: () -> Unit = {},
    userProfile: UserProfile? = null,
    onOpenAdminDashboard: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    animateProgressRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (uiState) {
            HomeUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = extendedColors.accentTeal)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Memuat ringkasan kebugaran...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textSecondary
                    )
                }
            }

            is HomeUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tidak dapat memuat data",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.message,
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

            is HomeUiState.Success -> {
                val query = uiState.searchQuery.trim()
                val dailyCalorieTarget = (userProfile?.dailyCalorieGoal ?: DEFAULT_DAILY_CALORIE_GOAL)
                    .coerceIn(150, 3_000)
                val dailyStepTarget = (userProfile?.dailyStepGoal ?: UserProfile.DEFAULT_DAILY_STEP_GOAL)
                    .coerceIn(1_000, 100_000)
                val fitnessGoal = userProfile?.fitnessGoal
                    ?.takeIf { it.isNotBlank() }
                    ?: FitnessGoalOptions.MAINTAIN_FITNESS

                val showTargetRing = query.isBlank() ||
                    "target kalori langkah harian progress".contains(query, ignoreCase = true)
                val showStepsCard = query.isBlank() ||
                    "langkah step jalan kaki sensor target harian".contains(query, ignoreCase = true)
                val showCaloriesCard = query.isBlank() ||
                    "kalori terbakar kcal".contains(query, ignoreCase = true)
                val showDurationCard = query.isBlank() ||
                    "durasi waktu latihan".contains(query, ignoreCase = true)
                val showDistanceCard = query.isBlank() ||
                    "jarak tempuh km gps".contains(query, ignoreCase = true)
                val showStreakCard = query.isBlank() ||
                    "streak harian sesi konsisten".contains(query, ignoreCase = true)
                val showRecentSection = query.isBlank() ||
                    "aktivitas terakhir riwayat analitik".contains(query, ignoreCase = true) ||
                    uiState.recentWorkouts.any {
                        it.sportName.contains(query, ignoreCase = true)
                    }
                val showOcrQuickCard = query.isBlank() ||
                    "scan ocr smartwatch treadmill alat pindai".contains(query, ignoreCase = true)
                val showShopRecommendations = uiState.recommendedProducts.isNotEmpty() && (
                    query.isBlank() ||
                        "toko rekomendasi belanja perlengkapan".contains(query, ignoreCase = true) ||
                        uiState.recommendedProducts.any {
                            it.name.contains(query, ignoreCase = true) ||
                                it.category.contains(query, ignoreCase = true)
                        }
                    )
                val hasAnySummaryCard = showCaloriesCard || showDurationCard ||
                    showDistanceCard || showStreakCard

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = contentPadding.calculateTopPadding() + 12.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Header profil, search bar, toggle tema (dipertahankan)
                    item(key = "home_top_bar") {
                        HomeTopBar(
                            searchQuery = uiState.searchQuery,
                            onSearchQueryChange = onSearchQueryChange,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            userInitials = userProfile?.initials ?: "AF",
                            userPhotoUrl = userProfile?.photoUrl.orEmpty(),
                            onProfileClick = onProfileClick
                        )
                    }

                    // 2. Sapaan pengguna + chip streak nyata
                    item(key = "home_greeting_header") {
                        GreetingAndStreakHeader(
                            userName = userProfile?.displayNameOrFallback ?: "Atlet AktivFit",
                            dailyStreak = uiState.dailyStreak,
                            todaySessions = uiState.todaySummary.sessionCount,
                            onStreakChipClick = onOpenHistoryAnalytics
                        )
                    }

                    // Banner Panel Admin khusus role Admin (dipertahankan)
                    if (userProfile?.isAdmin == true && onOpenAdminDashboard != null) {
                        item(key = "home_admin_banner") {
                            HomeAdminBanner(onClick = onOpenAdminDashboard)
                        }
                    }

                    // 3. Kartu akses cepat Smart OCR Scan (Sesi 7 — dipertahankan)
                    if (showOcrQuickCard) {
                        item(key = "home_ocr_quick_card") {
                            HomeOcrQuickScanCard(onClick = onOpenOcrScan)
                        }
                    }

                    // 4. Progress Ring Target Kalori & Target Langkah Harian (data asli profil)
                    if (showTargetRing) {
                        item(key = "home_daily_target_ring") {
                            DailyCalorieTargetSection(
                                todayCalories = uiState.todaySummary.totalCalories,
                                targetCalories = dailyCalorieTarget,
                                targetSteps = dailyStepTarget,
                                fitnessGoal = fitnessGoal,
                                todaySessions = uiState.todaySummary.sessionCount,
                                animateOnStart = animateProgressRing,
                                onClick = onOpenHistoryAnalytics
                            )
                        }
                    }

                    // 4b. Kartu Penghitung Langkah Harian Otomatis (Sensor Perangkat)
                    if (showStepsCard) {
                        item(key = "home_daily_steps_card") {
                            HomeDailyStepsCard(
                                todaySteps = uiState.todaySteps,
                                dailyStepGoal = dailyStepTarget,
                                userHeightCm = userProfile?.heightCm ?: 0.0,
                                isSensorAvailable = uiState.isStepSensorAvailable,
                                isPermissionGranted = uiState.isStepPermissionGranted,
                                animateProgress = animateProgressRing,
                                onRequestPermission = onRequestStepPermission
                            )
                        }
                    }

                    // 5. Kartu Ringkasan Data Asli Pengguna (ketuk -> HistoryAnalyticsScreen)
                    if (hasAnySummaryCard) {
                        item(key = "home_metrics_title") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ringkasan Aktivitas Hari Ini",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extendedColors.textPrimary
                                )
                                TextButton(
                                    onClick = onOpenHistoryAnalytics,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Analitik",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extendedColors.accentTeal
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                        contentDescription = "Buka Analitik",
                                        tint = extendedColors.accentTeal,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        if (showCaloriesCard || showDurationCard) {
                            item(key = "home_metrics_row_1") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (showCaloriesCard) {
                                        MetricStatCard(
                                            title = "Kalori Terbakar",
                                            value = "${formatIndonesianInt(uiState.todaySummary.totalCalories)} kcal",
                                            statusBadge = "${uiState.todaySummary.sessionCount} sesi",
                                            subtitle = "7 hari: ${formatIndonesianInt(uiState.weeklySummary.totalCalories)} kcal",
                                            icon = Icons.Rounded.LocalFireDepartment,
                                            accentTone = MetricAccentTone.WARNING,
                                            onClick = onOpenHistoryAnalytics,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (showDurationCard) {
                                        MetricStatCard(
                                            title = "Durasi Latihan",
                                            value = formatCompactDuration(uiState.todaySummary.totalDurationSeconds),
                                            statusBadge = "Hari Ini",
                                            subtitle = "7 hari: ${formatCompactDuration(uiState.weeklySummary.totalDurationSeconds)}",
                                            icon = Icons.Rounded.Timer,
                                            accentTone = MetricAccentTone.TEAL,
                                            onClick = onOpenHistoryAnalytics,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        if (showDistanceCard || showStreakCard) {
                            item(key = "home_metrics_row_2") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (showDistanceCard) {
                                        MetricStatCard(
                                            title = "Jarak Tempuh",
                                            value = "${formatDistanceKm(uiState.todaySummary.totalDistanceMeters)} km",
                                            statusBadge = "Hari Ini",
                                            subtitle = "7 hari: ${formatDistanceKm(uiState.weeklySummary.totalDistanceMeters)} km",
                                            icon = Icons.Rounded.Route,
                                            accentTone = MetricAccentTone.INFO,
                                            onClick = onOpenHistoryAnalytics,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (showStreakCard) {
                                        val streakBadge = when {
                                            uiState.dailyStreak >= 7 -> "Luar Biasa"
                                            uiState.dailyStreak >= 3 -> "Konsisten"
                                            uiState.dailyStreak > 0 -> "Aktif"
                                            else -> "Mulai Yuk"
                                        }
                                        MetricStatCard(
                                            title = "Streak Harian",
                                            value = "${uiState.dailyStreak} Hari",
                                            statusBadge = streakBadge,
                                            subtitle = "Total ${uiState.totalAllTimeSessions} sesi tercatat",
                                            icon = Icons.Rounded.Whatshot,
                                            accentTone = MetricAccentTone.POSITIVE,
                                            onClick = onOpenHistoryAnalytics,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Bagian "Aktivitas Terakhir" (2-3 sesi terbaru + tombol Lihat Semua)
                    if (showRecentSection) {
                        item(key = "home_recent_workouts") {
                            HomeRecentWorkoutsSection(
                                recentWorkouts = uiState.recentWorkouts,
                                onSeeAllClick = onOpenHistoryAnalytics,
                                onWorkoutClick = onWorkoutClick,
                                onStartWorkoutClick = onOpenActivityTab
                            )
                        }
                    }

                    // 7. Bilah Rekomendasi Toko (Sesi 4 — dipertahankan)
                    if (showShopRecommendations) {
                        item(key = "home_shop_recommendations") {
                            HomeShopRecommendationStrip(
                                products = uiState.recommendedProducts,
                                onSeeAllClick = onOpenShopTab,
                                onProductClick = onProductClick
                            )
                        }
                    }

                    if (!showTargetRing && !showStepsCard && !hasAnySummaryCard && !showRecentSection && !showShopRecommendations) {
                        item(key = "home_search_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Metrik tidak ditemukan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extendedColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Coba kata kunci lain seperti \"Langkah\", \"Kalori\", \"Durasi\", \"Jarak\", \"Streak\", atau \"Aktivitas\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extendedColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 12.dp
                )
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = extendedColors.textPrimary,
                actionColor = extendedColors.accentTeal,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    userInitials: String,
    userPhotoUrl: String = "",
    onProfileClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search bar minimalis
        Row(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(extendedColors.glassSurface)
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari metrik",
                tint = extendedColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Cari aktivitas atau metrik...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = extendedColors.textPrimary
                    ),
                    cursorBrush = SolidColor(extendedColors.accentTeal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = extendedColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Tombol toggle cepat Mode Terang / Gelap
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(extendedColors.glassSurface)
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(role = Role.Button, onClick = onToggleTheme),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isDarkTheme) {
                    "Ubah ke Mode Terang"
                } else {
                    "Ubah ke Mode Gelap"
                },
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(22.dp)
            )
        }

        // Avatar profil kecil
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(extendedColors.accentTealContainer)
                .border(
                    width = 1.5.dp,
                    color = extendedColors.accentTeal,
                    shape = CircleShape
                )
                .clickable(role = Role.Button, onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userInitials,
                style = MaterialTheme.typography.labelLarge,
                color = extendedColors.accentTeal
            )
            if (userPhotoUrl.isNotBlank()) {
                AsyncImage(
                    model = userPhotoUrl,
                    contentDescription = "Profil pengguna",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HomeAdminBanner(
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.statusWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = extendedColors.statusWarning,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Panel Admin (Kelola Konten)",
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Kelola olahraga, pemanasan, dan produk toko",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Panel Admin",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun HomeOcrQuickScanCard(
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Scan Layar Smartwatch / Alat",
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Catat durasi, jarak, kalori & HR otomatis via OCR",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Smart OCR Scan",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun GreetingAndStreakHeader(
    userName: String,
    dailyStreak: Int,
    todaySessions: Int,
    onStreakChipClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val subtitle = when {
        todaySessions > 0 ->
            "Hebat! Anda sudah menyelesaikan $todaySessions sesi olahraga hari ini."
        dailyStreak > 0 ->
            "Pertahankan streak $dailyStreak hari berturut-turut dengan sesi latihan hari ini!"
        else ->
            "Ayo mulai sesi olahraga pertamamu hari ini dan bangun konsistensi."
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Halo, $userName!",
            style = MaterialTheme.typography.headlineLarge,
            color = extendedColors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textSecondary
        )

        Spacer(modifier = Modifier.height(4.dp))

        val isStreakActive = dailyStreak > 0
        val statusColor = if (isStreakActive) {
            extendedColors.statusPositive
        } else {
            extendedColors.accentTeal
        }
        val statusContainerColor = if (isStreakActive) {
            extendedColors.statusPositiveContainer
        } else {
            extendedColors.accentTealContainer
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(statusContainerColor)
                .border(
                    width = 1.dp,
                    color = statusColor.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(50)
                )
                .clickable(role = Role.Button, onClick = onStreakChipClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Whatshot,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isStreakActive) {
                    "Streak Aktif: $dailyStreak Hari Berturut-turut"
                } else {
                    "Lihat Riwayat & Analitik Olahraga"
                },
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyCalorieTargetSection(
    todayCalories: Int,
    targetCalories: Int,
    targetSteps: Int,
    fitnessGoal: String,
    todaySessions: Int,
    animateOnStart: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 20.dp, horizontal = 16.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DailyTargetProgressRing(
                currentValue = todayCalories,
                targetValue = targetCalories.coerceAtLeast(150),
                title = "Target Kalori Hari Ini",
                unitLabel = "kcal",
                animateOnStart = animateOnStart
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Ringkasan Target Langkah Harian & Tujuan Kebugaran dari UserProfile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(extendedColors.accentTealContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "Target Langkah",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = "${formatIndonesianInt(targetSteps)} /hari",
                            style = AktivFitNumericStyles.badgeLabel,
                            color = extendedColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = extendedColors.statusInfo,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "Tujuan Utama",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = fitnessGoal,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (todaySessions > 0) {
                    "$todaySessions sesi tercatat hari ini • Ketuk untuk lihat analitik"
                } else {
                    "Belum ada kalori tercatat hari ini • Ketuk untuk lihat analitik"
                },
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
        }
    }
}

@Composable
private fun HomeDailyStepsCard(
    todaySteps: Int,
    dailyStepGoal: Int,
    userHeightCm: Double,
    isSensorAvailable: Boolean,
    isPermissionGranted: Boolean,
    animateProgress: Boolean,
    onRequestPermission: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val safeGoal = dailyStepGoal.coerceAtLeast(1_000)
    val safeSteps = todaySteps.coerceAtLeast(0)
    val rawFraction = (safeSteps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val percentage = ((safeSteps.toFloat() / safeGoal.toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 999)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(
            durationMillis = if (animateProgress) 650 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "daily_steps_progress"
    )
    val estimatedDistanceMeters = DailyStepCalculator.estimateWalkingDistanceMeters(
        steps = safeSteps,
        heightCm = userHeightCm
    )
    val remainingSteps = (safeGoal - safeSteps).coerceAtLeast(0)

    val badgeLabel: String
    val badgeColor: androidx.compose.ui.graphics.Color
    val badgeContainer: androidx.compose.ui.graphics.Color
    when {
        !isSensorAvailable -> {
            badgeLabel = "Tidak Tersedia"
            badgeColor = extendedColors.textSecondary
            badgeContainer = MaterialTheme.colorScheme.surfaceVariant
        }

        !isPermissionGranted -> {
            badgeLabel = "Perlu Izin"
            badgeColor = extendedColors.statusWarning
            badgeContainer = extendedColors.statusWarningContainer
        }

        safeSteps >= safeGoal -> {
            badgeLabel = "Tercapai • $percentage%"
            badgeColor = extendedColors.statusPositive
            badgeContainer = extendedColors.statusPositiveContainer
        }

        else -> {
            badgeLabel = "$percentage%"
            badgeColor = extendedColors.accentTeal
            badgeContainer = extendedColors.accentTealContainer
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSensorAvailable) {
                            extendedColors.accentTealContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSensorAvailable) {
                        Icons.AutoMirrored.Rounded.DirectionsWalk
                    } else {
                        Icons.Rounded.SensorsOff
                    },
                    contentDescription = null,
                    tint = if (isSensorAvailable) {
                        extendedColors.accentTeal
                    } else {
                        extendedColors.textSecondary
                    },
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Langkah Hari Ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = if (isSensorAvailable && isPermissionGranted) {
                        "Penghitung otomatis dari sensor perangkat"
                    } else {
                        "Target harian ${formatIndonesianInt(safeGoal)} langkah"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = AktivFitNumericStyles.badgeLabel,
                    color = badgeColor,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            !isSensorAvailable -> {
                Text(
                    text = "Sensor langkah tidak tersedia di perangkat ini",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Anda tetap dapat mencatat jalan kaki atau lari melalui pelacakan GPS maupun Smart OCR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            !isPermissionGranted -> {
                Text(
                    text = "Izinkan akses aktivitas fisik agar langkah harian Anda terhitung otomatis di latar belakang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestPermission,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aktifkan Penghitung Langkah",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatIndonesianInt(safeSteps),
                            style = AktivFitNumericStyles.metricLarge,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = "/ ${formatIndonesianInt(safeGoal)} langkah",
                            style = AktivFitNumericStyles.metricUnit,
                            color = extendedColors.textSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Text(
                        text = "≈ ${formatDistanceKm(estimatedDistanceMeters)} km",
                        style = AktivFitNumericStyles.metricSmall,
                        color = extendedColors.accentTeal,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(extendedColors.progressTrack)
                ) {
                    if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (safeSteps >= safeGoal) {
                                        extendedColors.statusPositive
                                    } else {
                                        extendedColors.accentTeal
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (remainingSteps == 0) {
                            "Target langkah harian tercapai!"
                        } else {
                            "Sisa ${formatIndonesianInt(remainingSteps)} langkah lagi"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remainingSteps == 0) {
                            extendedColors.statusPositive
                        } else {
                            extendedColors.textSecondary
                        }
                    )
                    Text(
                        text = "Estimasi jalan kaki",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeRecentWorkoutsSection(
    recentWorkouts: List<WorkoutSession>,
    onSeeAllClick: () -> Unit,
    onWorkoutClick: (String) -> Unit,
    onStartWorkoutClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aktivitas Terakhir",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "Riwayat latihan terbaru milik Anda",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            TextButton(
                onClick = onSeeAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.accentTeal
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = "Lihat semua riwayat latihan",
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (recentWorkouts.isEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extendedColors.accentTealContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Belum ada sesi tercatat",
                            style = MaterialTheme.typography.titleSmall,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = "Mulai olahraga atau pindai hasil smartwatch Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                    }
                    Button(
                        onClick = onStartWorkoutClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Mulai",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                recentWorkouts.forEach { session ->
                    WorkoutHistoryItemCard(
                        session = session,
                        onClick = { onWorkoutClick(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeShopRecommendationStrip(
    products: List<ShopProduct>,
    onSeeAllClick: () -> Unit,
    onProductClick: (ShopProduct) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Rekomendasi Toko",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "Perlengkapan olahraga pilihan untukmu",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            TextButton(
                onClick = onSeeAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.accentTeal
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = "Lihat semua produk toko",
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = products,
                key = { it.id }
            ) { product ->
                HomeRecommendedProductCard(
                    product = product,
                    onClick = { onProductClick(product) }
                )
            }
        }
    }
}

@Composable
private fun HomeRecommendedProductCard(
    product: ShopProduct,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.width(164.dp),
        contentPadding = PaddingValues(10.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (product.imageUrl.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        HomeProductImageFallback()
                    },
                    error = {
                        HomeProductImageFallback()
                    }
                )
            } else {
                HomeProductImageFallback()
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = product.name,
            style = MaterialTheme.typography.labelLarge,
            color = extendedColors.textPrimary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = extendedColors.textSecondary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = product.storeName.ifBlank { "Toko Mitra" },
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = formatRupiah(product.price),
            style = AktivFitNumericStyles.metricSmall,
            color = extendedColors.accentTeal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeProductImageFallback() {
    val extendedColors = AktivFitTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(extendedColors.accentTealContainer.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ShoppingBag,
            contentDescription = null,
            tint = extendedColors.accentTeal,
            modifier = Modifier.size(26.dp)
        )
    }
}

private fun previewHomeSuccessState(): HomeUiState.Success = HomeUiState.Success(
    todaySummary = TodayWorkoutSummary(
        sessionCount = 1,
        totalCalories = 368,
        totalDurationSeconds = 2145L,
        totalDistanceMeters = 5420.0,
        latestAvgHeartRate = 152
    ),
    weeklySummary = PeriodMetricsSummary(
        totalSessions = 5,
        totalCalories = 1840,
        totalDurationSeconds = 11400L,
        totalDistanceMeters = 19250.0,
        averageDurationSeconds = 2280L
    ),
    totalAllTimeSessions = 14,
    dailyStreak = 4,
    recentWorkouts = listOf(
        previewSampleGpsWorkout(),
        WorkoutSession(
            id = "home-preview-2",
            userId = "preview-user",
            sportName = "Badminton",
            isOutdoor = false,
            durationSeconds = 2700L,
            caloriesBurned = 340,
            source = WorkoutSource.INDOOR_TIMER,
            startedAt = 1796425200000L,
            finishedAt = 1796427900000L,
            isSyncedToCloud = true
        )
    ),
    recommendedProducts = DefaultCatalogData.shopProducts.take(4),
    todaySteps = 6_420,
    isStepSensorAvailable = true,
    isStepPermissionGranted = true
)

@Preview(
    name = "HomeScreen - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun HomeScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                uiState = previewHomeSuccessState(),
                snackbarHostState = remember { SnackbarHostState() },
                isDarkTheme = false,
                onSearchQueryChange = {},
                onToggleTheme = {},
                onProfileClick = {},
                onRetry = {},
                userProfile = UserProfile(
                    name = "Raka Pratama",
                    fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS,
                    dailyStepGoal = 10_000,
                    dailyCalorieGoal = 600,
                    isOnboardingCompleted = true
                ),
                animateProgressRing = false
            )
        }
    }
}

@Preview(
    name = "HomeScreen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HomeScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                uiState = previewHomeSuccessState(),
                snackbarHostState = remember { SnackbarHostState() },
                isDarkTheme = true,
                onSearchQueryChange = {},
                onToggleTheme = {},
                onProfileClick = {},
                onRetry = {},
                userProfile = UserProfile(
                    name = "Raka Pratama",
                    fitnessGoal = FitnessGoalOptions.LOSE_WEIGHT,
                    dailyStepGoal = 10_000,
                    dailyCalorieGoal = 600,
                    isOnboardingCompleted = true
                ),
                animateProgressRing = false
            )
        }
    }
}

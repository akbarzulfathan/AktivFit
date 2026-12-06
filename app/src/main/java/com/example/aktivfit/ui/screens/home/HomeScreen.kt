package com.example.aktivfit.ui.screens.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.aktivfit.data.repository.MockDashboardRepository
import com.example.aktivfit.domain.model.DashboardSummary
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.ui.components.DailyTargetProgressRing
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.components.HeartRateCurveChart
import com.example.aktivfit.ui.components.HeartRatePoint
import com.example.aktivfit.ui.components.MetricAccentTone
import com.example.aktivfit.ui.components.MetricStatCard
import com.example.aktivfit.ui.theme.AktivFitTheme

@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onProfileClick: () -> Unit,
    userProfile: UserProfile? = null,
    onOpenAdminDashboard: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        isDarkTheme = isDarkTheme,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onToggleTheme = onToggleTheme,
        onProfileClick = onProfileClick,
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
    isDarkTheme: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onProfileClick: () -> Unit,
    onRetry: () -> Unit,
    userProfile: UserProfile? = null,
    onOpenAdminDashboard: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    animateProgressRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    when (uiState) {
        HomeUiState.Loading -> {
            Column(
                modifier = modifier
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
                modifier = modifier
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
            val summary = uiState.summary
            val query = uiState.searchQuery.trim()
            val heartRatePoints = remember(summary.heartRateHistory) {
                summary.heartRateHistory.map { reading ->
                    HeartRatePoint(label = reading.timeLabel, bpm = reading.bpm)
                }
            }

            val showStepsCard = query.isBlank() ||
                "langkah target harian".contains(query, ignoreCase = true)
            val showSleepCard = query.isBlank() ||
                "kualitas tidur sleep ${summary.sleepStatusBadge}".contains(query, ignoreCase = true)
            val showYogaCard = query.isBlank() ||
                "durasi yoga mindfulness".contains(query, ignoreCase = true)
            val showRecoveryCard = query.isBlank() ||
                "skor pemulihan recovery ${summary.recoveryStatusBadge}".contains(query, ignoreCase = true)
            val showHeartRateCard = query.isBlank() ||
                "detak jantung bpm heart rate".contains(query, ignoreCase = true)

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "home_top_bar") {
                    HomeTopBar(
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        userInitials = userProfile?.initials ?: summary.userInitials,
                        userPhotoUrl = userProfile?.photoUrl.orEmpty(),
                        onProfileClick = onProfileClick
                    )
                }

                item(key = "home_greeting_header") {
                    GreetingAndDeviceHeader(
                        summary = summary,
                        overrideUserName = userProfile?.displayNameOrFallback
                    )
                }

                if (userProfile?.isAdmin == true && onOpenAdminDashboard != null) {
                    item(key = "home_admin_banner") {
                        HomeAdminBanner(onClick = onOpenAdminDashboard)
                    }
                }

                if (showStepsCard) {
                    item(key = "home_daily_target_ring") {
                        DailyTargetSection(
                            currentSteps = summary.currentSteps,
                            targetSteps = userProfile?.dailyStepTarget ?: summary.targetSteps,
                            animateOnStart = animateProgressRing
                        )
                    }
                }

                val hasAnyWellnessMetric = showSleepCard || showYogaCard || showRecoveryCard || showHeartRateCard
                if (hasAnyWellnessMetric) {
                    item(key = "home_metrics_title") {
                        Text(
                            text = "Metrik Kebugaran Hari Ini",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary
                        )
                    }

                    if (showSleepCard || showYogaCard) {
                        item(key = "home_metrics_row_1") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (showSleepCard) {
                                    MetricStatCard(
                                        title = "Kualitas Tidur",
                                        value = summary.sleepDurationText,
                                        statusBadge = summary.sleepStatusBadge,
                                        subtitle = summary.sleepSubtitle,
                                        icon = Icons.Rounded.Bedtime,
                                        accentTone = MetricAccentTone.SLEEP,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (showYogaCard) {
                                    MetricStatCard(
                                        title = "Durasi Yoga",
                                        value = summary.yogaDurationText,
                                        statusBadge = summary.yogaStatusBadge,
                                        subtitle = summary.yogaSubtitle,
                                        icon = Icons.Rounded.SelfImprovement,
                                        accentTone = MetricAccentTone.TEAL,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (showRecoveryCard || showHeartRateCard) {
                        item(key = "home_metrics_row_2") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (showRecoveryCard) {
                                    MetricStatCard(
                                        title = "Skor Pemulihan",
                                        value = "${summary.recoveryScorePercent}%",
                                        statusBadge = summary.recoveryStatusBadge,
                                        subtitle = summary.recoverySubtitle,
                                        icon = Icons.Rounded.Bolt,
                                        accentTone = MetricAccentTone.POSITIVE,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (showHeartRateCard) {
                                    MetricStatCard(
                                        title = "Detak Jantung",
                                        value = "${summary.currentHeartRateBpm} BPM",
                                        statusBadge = summary.heartRateStatusBadge,
                                        subtitle = summary.heartRateSubtitle,
                                        icon = Icons.Rounded.Favorite,
                                        accentTone = MetricAccentTone.ROSE,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (showHeartRateCard) {
                        item(key = "home_heart_rate_chart") {
                            HeartRateCurveChart(
                                points = heartRatePoints,
                                title = "Kurva Detak Jantung"
                            )
                        }
                    }
                }

                if (!showStepsCard && !hasAnyWellnessMetric) {
                    item(key = "home_search_empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Metrik tidak ditemukan",
                                style = MaterialTheme.typography.titleMedium,
                                color = extendedColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Coba kata kunci lain seperti \"Tidur\", \"Yoga\", \"Pemulihan\", atau \"Detak Jantung\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textSecondary
                            )
                        }
                    }
                }
            }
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
                        text = "Cari metrik kesehatan...",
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
private fun GreetingAndDeviceHeader(
    summary: DashboardSummary,
    overrideUserName: String? = null
) {
    val extendedColors = AktivFitTheme.colors
    val greetingName = overrideUserName?.takeIf { it.isNotBlank() } ?: summary.userName

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Halo, $greetingName!",
            style = MaterialTheme.typography.headlineLarge,
            color = extendedColors.textPrimary
        )
        Text(
            text = summary.greetingSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textSecondary
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Chip status koneksi smartwatch
        val statusColor = if (summary.isSmartwatchConnected) {
            extendedColors.statusPositive
        } else {
            extendedColors.textSecondary
        }
        val statusContainerColor = if (summary.isSmartwatchConnected) {
            extendedColors.statusPositiveContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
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
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color = statusColor, shape = CircleShape)
            )
            Icon(
                imageVector = Icons.Rounded.Watch,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "${summary.smartwatchLabel} (${summary.smartwatchBatteryPercent}%)",
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyTargetSection(
    currentSteps: Int,
    targetSteps: Int,
    animateOnStart: Boolean
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 22.dp, horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DailyTargetProgressRing(
                currentValue = currentSteps,
                targetValue = targetSteps,
                title = "Target Harian",
                unitLabel = "langkah",
                animateOnStart = animateOnStart
            )
        }
    }
}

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
                uiState = HomeUiState.Success(
                    summary = MockDashboardRepository.defaultDashboardSummary()
                ),
                isDarkTheme = false,
                onSearchQueryChange = {},
                onToggleTheme = {},
                onProfileClick = {},
                onRetry = {},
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
                uiState = HomeUiState.Success(
                    summary = MockDashboardRepository.defaultDashboardSummary()
                ),
                isDarkTheme = true,
                onSearchQueryChange = {},
                onToggleTheme = {},
                onProfileClick = {},
                onRetry = {},
                animateProgressRing = false
            )
        }
    }
}

package com.example.aktivfit.ui.screens.coaching

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.data.local.DefaultCatalogData
import com.example.aktivfit.domain.model.CoachingProgram
import com.example.aktivfit.domain.model.CoachingSession
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.formatCountdownSeconds

/**
 * Layar Pemanasan Interaktif & Program Coaching (tanpa Bottom Bar, dengan tombol kembali).
 */
@Composable
fun WarmUpAndCoachingScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WarmUpAndCoachingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WarmUpAndCoachingScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSelectTab = viewModel::onSelectTab,
        onSelectSportFilter = viewModel::onSelectSportFilter,
        onSelectWarmUp = viewModel::onSelectWarmUp,
        onToggleStartPauseTimer = viewModel::onToggleStartPauseTimer,
        onResetTimer = viewModel::onResetTimer,
        onNextWarmUp = viewModel::onNextWarmUp,
        onToggleProgramExpanded = viewModel::onToggleProgramExpanded,
        onToggleCoachingSession = viewModel::onToggleCoachingSession,
        onResetCoachingProgram = viewModel::onResetCoachingProgram,
        onRetry = viewModel::observeContent,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarmUpAndCoachingScreenContent(
    uiState: WarmUpAndCoachingUiState,
    onNavigateBack: () -> Unit,
    onSelectTab: (CoachingTab) -> Unit,
    onSelectSportFilter: (String) -> Unit,
    onSelectWarmUp: (WarmUpItem) -> Unit,
    onToggleStartPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onNextWarmUp: () -> Unit,
    onToggleProgramExpanded: (String) -> Unit,
    onToggleCoachingSession: (programId: String, sessionId: String, completed: Boolean) -> Unit,
    onResetCoachingProgram: (programId: String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Pemanasan & Coaching",
                            style = MaterialTheme.typography.titleLarge,
                            color = extendedColors.textPrimary
                        )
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                SecondaryTabRow(
                    selectedTabIndex = uiState.selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = extendedColors.accentTeal,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(uiState.selectedTab.ordinal),
                            height = 3.dp,
                            color = extendedColors.accentTeal
                        )
                    }
                ) {
                    CoachingTab.entries.forEach { tab ->
                        val selected = uiState.selectedTab == tab
                        Tab(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) {
                                        extendedColors.accentTeal
                                    } else {
                                        extendedColors.textSecondary
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = extendedColors.accentTeal)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Menyiapkan panduan latihan...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textSecondary
                    )
                }
            }

            uiState.errorMessage != null && uiState.warmUps.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Gagal memuat panduan",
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

            uiState.selectedTab == CoachingTab.WARM_UP -> {
                WarmUpTabContent(
                    uiState = uiState,
                    onSelectSportFilter = onSelectSportFilter,
                    onSelectWarmUp = onSelectWarmUp,
                    onToggleStartPauseTimer = onToggleStartPauseTimer,
                    onResetTimer = onResetTimer,
                    onNextWarmUp = onNextWarmUp,
                    contentPadding = innerPadding
                )
            }

            else -> {
                CoachingProgramsTabContent(
                    programs = uiState.coachingPrograms,
                    expandedProgramIds = uiState.expandedProgramIds,
                    onToggleExpanded = onToggleProgramExpanded,
                    onToggleSession = onToggleCoachingSession,
                    onResetProgram = onResetCoachingProgram,
                    contentPadding = innerPadding
                )
            }
        }
    }
}

@Composable
private fun WarmUpTabContent(
    uiState: WarmUpAndCoachingUiState,
    onSelectSportFilter: (String) -> Unit,
    onSelectWarmUp: (WarmUpItem) -> Unit,
    onToggleStartPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onNextWarmUp: () -> Unit,
    contentPadding: PaddingValues
) {
    val extendedColors = AktivFitTheme.colors
    val filteredWarmUps = uiState.filteredWarmUps
    val activeWarmUp = uiState.activeWarmUp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "warmup_filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.availableSportFilters.forEach { sportFilter ->
                    val selected = uiState.selectedSportFilter.equals(sportFilter, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSportFilter(sportFilter) },
                        label = {
                            Text(
                                text = sportFilter,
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
        }

        if (activeWarmUp != null) {
            item(key = "warmup_interactive_timer") {
                InteractiveWarmUpTimerCard(
                    warmUp = activeWarmUp,
                    timerState = uiState.timerState,
                    currentPosition = (uiState.activeWarmUpIndex + 1).coerceAtLeast(1),
                    totalCount = filteredWarmUps.size,
                    hasNext = filteredWarmUps.size > 1,
                    onToggleStartPause = onToggleStartPauseTimer,
                    onReset = onResetTimer,
                    onNext = onNextWarmUp
                )
            }
        }

        item(key = "warmup_list_title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Gerakan Pemanasan",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "${filteredWarmUps.size} gerakan",
                    style = AktivFitNumericStyles.metricUnit,
                    color = extendedColors.textSecondary
                )
            }
        }

        if (filteredWarmUps.isEmpty()) {
            item(key = "warmup_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada gerakan pemanasan",
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Coba pilih kategori olahraga lain atau tampilkan semua gerakan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textSecondary
                    )
                }
            }
        } else {
            itemsIndexed(
                items = filteredWarmUps,
                key = { _, item -> item.id }
            ) { index, item ->
                val isSelected = item.id == activeWarmUp?.id
                WarmUpListItemCard(
                    orderNumber = index + 1,
                    warmUp = item,
                    isSelected = isSelected,
                    onClick = { onSelectWarmUp(item) }
                )
            }
        }
    }
}

@Composable
private fun InteractiveWarmUpTimerCard(
    warmUp: WarmUpItem,
    timerState: WarmUpTimerState,
    currentPosition: Int,
    totalCount: Int,
    hasNext: Boolean,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onNext: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = timerState.progressFraction,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "warmup_timer_progress"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(extendedColors.accentTealContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = warmUp.sportCategory.ifBlank { "Umum" },
                        style = AktivFitNumericStyles.badgeLabel,
                        color = extendedColors.accentTeal
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = warmUp.difficulty,
                        style = AktivFitNumericStyles.badgeLabel,
                        color = extendedColors.textSecondary
                    )
                }
            }

            Text(
                text = "Gerakan $currentPosition/$totalCount",
                style = AktivFitNumericStyles.metricUnit,
                color = extendedColors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = warmUp.title,
            style = MaterialTheme.typography.headlineSmall,
            color = extendedColors.textPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = warmUp.instructions.ifBlank {
                "Ikuti gerakan dengan napas teratur dan tempo terkontrol hingga waktu selesai."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textSecondary
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Tampilan Timer Hitung Mundur Interaktif
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = formatCountdownSeconds(timerState.remainingSeconds),
                style = AktivFitNumericStyles.metricHero,
                color = if (timerState.isCompleted) {
                    extendedColors.statusPositive
                } else {
                    extendedColors.accentTeal
                }
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (timerState.isCompleted) {
                    extendedColors.statusPositive
                } else {
                    extendedColors.accentTeal
                },
                trackColor = extendedColors.progressTrack,
                strokeCap = StrokeCap.Round
            )

            if (timerState.isCompleted) {
                Text(
                    text = "Selesai! Lanjutkan ke gerakan berikutnya.",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.statusPositive,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = if (timerState.isRunning) {
                        "Timer berjalan — jaga ritme napasmu"
                    } else {
                        "Durasi target ${warmUp.durationSeconds} detik"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = extendedColors.textPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Ulangi timer",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Ulangi", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = onToggleStartPause,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) {
                        Icons.Rounded.Pause
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        timerState.isRunning -> "Jeda"
                        timerState.isCompleted -> "Mulai Lagi"
                        timerState.remainingSeconds < timerState.totalSeconds -> "Lanjutkan"
                        else -> "Mulai"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (hasNext) {
                OutlinedButton(
                    onClick = onNext,
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.accentTeal
                    )
                ) {
                    Text(text = "Lanjut", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Gerakan berikutnya",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WarmUpListItemCard(
    orderNumber: Int,
    warmUp: WarmUpItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = extendedColors.accentTeal,
                        shape = RoundedCornerShape(20.dp)
                    )
                } else {
                    Modifier
                }
            ),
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            extendedColors.accentTeal
                        } else {
                            extendedColors.accentTealContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = orderNumber.toString(),
                    style = AktivFitNumericStyles.metricSmall,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        extendedColors.accentTeal
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = warmUp.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = warmUp.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${warmUp.durationSeconds}d",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun CoachingProgramsTabContent(
    programs: List<CoachingProgram>,
    expandedProgramIds: Set<String>,
    onToggleExpanded: (String) -> Unit,
    onToggleSession: (programId: String, sessionId: String, completed: Boolean) -> Unit,
    onResetProgram: (programId: String) -> Unit,
    contentPadding: PaddingValues
) {
    val extendedColors = AktivFitTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "coaching_intro") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Program Latihan Terstruktur",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "Centang setiap sesi yang selesai — progresmu tersimpan otomatis di perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }
        }

        itemsIndexed(
            items = programs,
            key = { _, program -> program.id }
        ) { _, program ->
            CoachingProgramCard(
                program = program,
                isExpanded = program.id in expandedProgramIds,
                onToggleExpanded = { onToggleExpanded(program.id) },
                onToggleSession = { session, completed ->
                    onToggleSession(program.id, session.id, completed)
                },
                onResetProgram = { onResetProgram(program.id) }
            )
        }
    }
}

@Composable
private fun CoachingProgramCard(
    program: CoachingProgram,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleSession: (CoachingSession, Boolean) -> Unit,
    onResetProgram: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = program.progressFraction,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "coaching_program_progress"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggleExpanded),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(extendedColors.accentTealContainer)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = program.sportCategory,
                            style = AktivFitNumericStyles.badgeLabel,
                            color = extendedColors.accentTeal
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = program.difficulty,
                            style = AktivFitNumericStyles.badgeLabel,
                            color = extendedColors.textSecondary
                        )
                    }
                }

                Text(
                    text = program.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = program.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            Icon(
                imageVector = if (isExpanded) {
                    Icons.Rounded.ExpandLess
                } else {
                    Icons.Rounded.ExpandMore
                },
                contentDescription = if (isExpanded) "Tutup daftar sesi" else "Buka daftar sesi",
                tint = extendedColors.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${program.completedSessionsCount}/${program.totalSessionsCount} sesi selesai",
                style = AktivFitNumericStyles.metricUnit,
                color = extendedColors.textSecondary
            )
            Text(
                text = "${program.progressPercent}%",
                style = AktivFitNumericStyles.metricSmall,
                color = if (program.progressPercent == 100) {
                    extendedColors.statusPositive
                } else {
                    extendedColors.accentTeal
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = if (program.progressPercent == 100) {
                extendedColors.statusPositive
            } else {
                extendedColors.accentTeal
            },
            trackColor = extendedColors.progressTrack,
            strokeCap = StrokeCap.Round
        )

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = extendedColors.glassBorder)

                program.sessions.forEach { session ->
                    CoachingSessionRow(
                        session = session,
                        onToggle = { onToggleSession(session, !session.isCompleted) }
                    )
                }

                if (program.completedSessionsCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onResetProgram) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = extendedColors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ulangi Progres",
                                style = MaterialTheme.typography.labelMedium,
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
private fun CoachingSessionRow(
    session: CoachingSession,
    onToggle: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (session.isCompleted) {
                    extendedColors.statusPositiveContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                }
            )
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (session.isCompleted) {
                Icons.Rounded.CheckCircle
            } else {
                Icons.Rounded.RadioButtonUnchecked
            },
            contentDescription = if (session.isCompleted) "Sesi selesai" else "Tandai selesai",
            tint = if (session.isCompleted) {
                extendedColors.statusPositive
            } else {
                extendedColors.textSecondary
            },
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hari ${session.dayNumber} • ${session.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (session.isCompleted) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${session.durationMinutes} mnt",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.accentTeal
                )
            }

            Text(
                text = session.description,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )
        }
    }
}

private fun sampleCoachingUiState(tab: CoachingTab = CoachingTab.WARM_UP): WarmUpAndCoachingUiState {
    val warmUps = DefaultCatalogData.warmUps
    val first = warmUps.first()
    val programs = DefaultCatalogData.coachingPrograms.mapIndexed { idx, program ->
        if (idx == 0) {
            program.copy(
                sessions = program.sessions.mapIndexed { sIdx, s ->
                    s.copy(isCompleted = sIdx < 2)
                }
            )
        } else {
            program
        }
    }
    return WarmUpAndCoachingUiState(
        selectedTab = tab,
        warmUps = warmUps,
        coachingPrograms = programs,
        timerState = WarmUpTimerState(
            activeWarmUpId = first.id,
            totalSeconds = first.durationSeconds,
            remainingSeconds = 28,
            isRunning = false
        ),
        expandedProgramIds = setOf(programs.first().id),
        isLoading = false
    )
}

@Preview(
    name = "WarmUpAndCoaching - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun WarmUpAndCoachingLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WarmUpAndCoachingScreenContent(
                uiState = sampleCoachingUiState(CoachingTab.WARM_UP),
                onNavigateBack = {},
                onSelectTab = {},
                onSelectSportFilter = {},
                onSelectWarmUp = {},
                onToggleStartPauseTimer = {},
                onResetTimer = {},
                onNextWarmUp = {},
                onToggleProgramExpanded = {},
                onToggleCoachingSession = { _, _, _ -> },
                onResetCoachingProgram = {},
                onRetry = {}
            )
        }
    }
}

@Preview(
    name = "WarmUpAndCoaching - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun WarmUpAndCoachingDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WarmUpAndCoachingScreenContent(
                uiState = sampleCoachingUiState(CoachingTab.COACHING),
                onNavigateBack = {},
                onSelectTab = {},
                onSelectSportFilter = {},
                onSelectWarmUp = {},
                onToggleStartPauseTimer = {},
                onResetTimer = {},
                onNextWarmUp = {},
                onToggleProgramExpanded = {},
                onToggleCoachingSession = { _, _, _ -> },
                onResetCoachingProgram = {},
                onRetry = {}
            )
        }
    }
}

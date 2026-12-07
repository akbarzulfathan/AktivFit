package com.example.aktivfit.ui.screens.activity

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.data.local.DefaultCatalogData
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.sportIconFor
import kotlinx.coroutines.launch

private const val TRACKING_COMING_SOON_MESSAGE =
    "Siap dilacak — fitur Pelacakan GPS & Timer akan aktif di Sesi 5"

/**
 * Layar tab Aktivitas yang menampilkan katalog olahraga offline-first, akses cepat
 * Pemanasan & Coaching, filter kategori, serta detail olahraga.
 */
@Composable
fun SportCatalogScreen(
    onOpenWarmUpAndCoaching: (sportCategory: String?) -> Unit,
    onStartWorkout: ((SportItem) -> Unit)? = null,
    onOpenOcrScan: () -> Unit = {},
    onOpenHistoryAnalytics: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: SportCatalogViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    SportCatalogScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSelectCategory = viewModel::onSelectCategory,
        onSelectSport = viewModel::onSelectSport,
        onDismissDetail = viewModel::onDismissDetail,
        onRetry = viewModel::observeSports,
        onOpenWarmUpBanner = { onOpenWarmUpAndCoaching(null) },
        onOpenOcrBanner = onOpenOcrScan,
        onOpenHistoryBanner = onOpenHistoryAnalytics,
        onOpenSportWarmUp = { sport ->
            viewModel.onDismissDetail()
            onOpenWarmUpAndCoaching(sport.name)
        },
        onStartWorkout = { sport ->
            viewModel.onDismissDetail()
            if (onStartWorkout != null) {
                onStartWorkout(sport)
            } else {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "${sport.name}: $TRACKING_COMING_SOON_MESSAGE"
                    )
                }
            }
        },
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportCatalogScreenContent(
    uiState: SportCatalogUiState,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (SportCategoryFilter) -> Unit,
    onSelectSport: (SportItem) -> Unit,
    onDismissDetail: () -> Unit,
    onRetry: () -> Unit,
    onOpenWarmUpBanner: () -> Unit,
    onOpenSportWarmUp: (SportItem) -> Unit,
    onStartWorkout: (SportItem) -> Unit,
    onOpenOcrBanner: () -> Unit = {},
    onOpenHistoryBanner: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            uiState.isLoading -> {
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
                        text = "Memuat katalog olahraga...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textSecondary
                    )
                }
            }

            uiState.errorMessage != null && uiState.sports.isEmpty() -> {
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
                            text = "Gagal memuat olahraga",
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
                val filteredSports = uiState.filteredSports

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = contentPadding.calculateTopPadding() + 14.dp,
                        bottom = contentPadding.calculateBottomPadding() + 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(
                        key = "sport_catalog_header",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Aktivitas & Olahraga",
                                style = MaterialTheme.typography.headlineLarge,
                                color = extendedColors.textPrimary
                            )
                            Text(
                                text = "Pilih olahraga favoritmu atau mulai dengan pemanasan terpandu.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textSecondary
                            )
                        }
                    }

                    item(
                        key = "sport_warmup_banner",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        WarmUpCoachingBanner(onClick = onOpenWarmUpBanner)
                    }

                    item(
                        key = "sport_ocr_banner",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        SmartOcrQuickBanner(onClick = onOpenOcrBanner)
                    }

                    item(
                        key = "sport_history_banner",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        HistoryAnalyticsQuickBanner(onClick = onOpenHistoryBanner)
                    }

                    item(
                        key = "sport_search_bar",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        CatalogSearchBar(
                            query = uiState.searchQuery,
                            placeholder = "Cari olahraga (Lari, Padel, Yoga...)",
                            onQueryChange = onSearchQueryChange
                        )
                    }

                    item(
                        key = "sport_filter_chips",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SportCategoryFilter.entries.forEach { category ->
                                val selected = uiState.selectedCategory == category
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCategory(category) },
                                    label = {
                                        Text(
                                            text = category.label,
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

                    if (filteredSports.isEmpty()) {
                        item(
                            key = "sport_empty_state",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Olahraga tidak ditemukan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extendedColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Coba ubah kata kunci pencarian atau pilih kategori \"Semua\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extendedColors.textSecondary
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredSports,
                            key = { it.id }
                        ) { sport ->
                            SportCatalogCard(
                                sport = sport,
                                onClick = { onSelectSport(sport) }
                            )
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

    val selectedSport = uiState.selectedSportForDetail
    if (selectedSport != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissDetail,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = extendedColors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            SportDetailBottomSheetContent(
                sport = selectedSport,
                onViewWarmUp = { onOpenSportWarmUp(selectedSport) },
                onStartWorkout = { onStartWorkout(selectedSport) }
            )
        }
    }
}

@Composable
private fun HistoryAnalyticsQuickBanner(
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.statusInfoContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.statusInfo.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = extendedColors.statusInfo,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Riwayat & Analitik Olahraga",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Lihat tren 7 hari, streak harian, distribusi & peta rute",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Riwayat & Analitik",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun WarmUpCoachingBanner(
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Pemanasan & Program Coaching",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Timer pemanasan interaktif & checklist latihan harian",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Pemanasan dan Program Coaching",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SmartOcrQuickBanner(
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Scan Layar Smartwatch / Alat",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Foto layar smartwatch atau treadmill untuk catat latihan otomatis",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Smart OCR Scan",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CatalogSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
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
            contentDescription = "Cari",
            tint = extendedColors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = extendedColors.textPrimary
                ),
                cursorBrush = SolidColor(extendedColors.accentTeal),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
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
}

@Composable
private fun SportCatalogCard(
    sport: SportItem,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val badgeBg = if (sport.isOutdoor) {
        extendedColors.statusPositiveContainer
    } else {
        extendedColors.statusInfoContainer
    }
    val badgeText = if (sport.isOutdoor) {
        extendedColors.statusPositive
    } else {
        extendedColors.statusInfo
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIconFor(sport.name, sport.category),
                    contentDescription = sport.name,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (sport.isOutdoor) "Outdoor" else "Indoor",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = badgeText
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = sport.name,
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = extendedColors.heartRateRose,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${sport.caloriesPerMinute} kcal/mnt",
                style = AktivFitNumericStyles.metricUnit,
                color = extendedColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = sport.description.ifBlank { "Latihan ${sport.category} untuk menjaga kebugaran." },
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SportDetailBottomSheetContent(
    sport: SportItem,
    onViewWarmUp: () -> Unit,
    onStartWorkout: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val badgeBg = if (sport.isOutdoor) {
        extendedColors.statusPositiveContainer
    } else {
        extendedColors.statusInfoContainer
    }
    val badgeText = if (sport.isOutdoor) {
        extendedColors.statusPositive
    } else {
        extendedColors.statusInfo
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIconFor(sport.name, sport.category),
                    contentDescription = sport.name,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = sport.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = extendedColors.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (sport.category.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(extendedColors.accentTealContainer)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = sport.category,
                                style = AktivFitNumericStyles.badgeLabel,
                                color = extendedColors.accentTeal
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeBg)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (sport.isOutdoor) "Outdoor" else "Indoor",
                            style = AktivFitNumericStyles.badgeLabel,
                            color = badgeText
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(
                    text = "Estimasi Kalori",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${sport.caloriesPerMinute} kcal/mnt",
                    style = AktivFitNumericStyles.metricSmall,
                    color = extendedColors.heartRateRose
                )
            }

            GlassCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(
                    text = "Target 30 Menit",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "~${sport.caloriesPerMinute * 30} kcal",
                    style = AktivFitNumericStyles.metricSmall,
                    color = extendedColors.accentTeal
                )
            }
        }

        Text(
            text = sport.description.ifBlank {
                "Siapkan tubuhmu dengan pemanasan singkat sebelum memulai sesi ${sport.name}."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onViewWarmUp,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = extendedColors.accentTeal
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Lihat Pemanasan",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onStartWorkout,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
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
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mulai Latihan",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(
    name = "SportCatalogScreen - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun SportCatalogScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SportCatalogScreenContent(
                uiState = SportCatalogUiState(
                    sports = DefaultCatalogData.sports,
                    isLoading = false
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onSearchQueryChange = {},
                onSelectCategory = {},
                onSelectSport = {},
                onDismissDetail = {},
                onRetry = {},
                onOpenWarmUpBanner = {},
                onOpenSportWarmUp = {},
                onStartWorkout = {}
            )
        }
    }
}

@Preview(
    name = "SportCatalogScreen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SportCatalogScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SportCatalogScreenContent(
                uiState = SportCatalogUiState(
                    sports = DefaultCatalogData.sports,
                    isLoading = false
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onSearchQueryChange = {},
                onSelectCategory = {},
                onSelectSport = {},
                onDismissDetail = {},
                onRetry = {},
                onOpenWarmUpBanner = {},
                onOpenSportWarmUp = {},
                onStartWorkout = {}
            )
        }
    }
}

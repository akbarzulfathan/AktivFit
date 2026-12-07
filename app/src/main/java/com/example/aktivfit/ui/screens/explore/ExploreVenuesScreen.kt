package com.example.aktivfit.ui.screens.explore

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.data.repository.OsmVenueRepository
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueRouteInfo
import com.example.aktivfit.domain.model.VenueSource
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Layar Eksplorasi Lapangan & Fasilitas Olahraga Terdekat berbasis OpenStreetMap (`osmdroid`),
 * Overpass API (data asli + mirror cadangan), OSRM Routing API, tombol "Telusuri area ini",
 * serta Intent Navigasi Google Maps (100% gratis tanpa API Key).
 */
@Composable
fun ExploreVenuesScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: ExploreVenuesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val granted = ExploreVenuesViewModel.hasLocationPermission(context)
        viewModel.onLocationPermissionResult(granted)
    }

    val requestLocationPermission: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = message)
        viewModel.onSnackbarShown()
    }

    ExploreVenuesScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRequestLocationPermission = requestLocationPermission,
        onOpenAppSettings = { openExploreAppSettings(context) },
        onExploreDefaultArea = viewModel::onExploreWithDefaultLocation,
        onRefreshArea = viewModel::onRefreshArea,
        onUserMovedMap = viewModel::onUserMovedMap,
        onSearchThisArea = viewModel::onSearchThisArea,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSearchSubmit = viewModel::onSubmitSearch,
        onSelectCategory = viewModel::onSelectCategory,
        onToggleViewMode = viewModel::onToggleViewMode,
        onSelectVenue = { venue -> viewModel.onSelectVenue(venue, openDetailSheet = true) },
        onDismissDetailSheet = viewModel::onDismissDetailSheet,
        onRecenterMap = viewModel::onRecenterMap,
        onViewRoute = viewModel::onViewRoute,
        onClearActiveRoute = viewModel::onClearActiveRoute,
        onNavigateExternal = { venue ->
            val launched = launchGoogleMapsNavigation(context, venue)
            if (!launched) {
                viewModel.onShowMessage(
                    "Tidak ditemukan aplikasi peta atau browser untuk membuka navigasi."
                )
            }
        },
        onSearchGoogleMaps = {
            val launched = launchGoogleMapsSearch(
                context = context,
                centerLat = uiState.effectiveSearchCenterLat,
                centerLon = uiState.effectiveSearchCenterLon,
                rawQuery = uiState.searchQuery,
                selectedCategory = uiState.selectedCategory
            )
            if (!launched) {
                viewModel.onShowMessage(
                    "Tidak ditemukan aplikasi Google Maps atau browser untuk membuka pencarian."
                )
            }
        },
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreVenuesScreenContent(
    uiState: ExploreVenuesUiState,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onExploreDefaultArea: () -> Unit,
    onRefreshArea: () -> Unit,
    onUserMovedMap: (Double, Double, Int) -> Unit,
    onSearchThisArea: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectCategory: (VenueCategory) -> Unit,
    onToggleViewMode: (ExploreViewMode) -> Unit,
    onSelectVenue: (SportVenue) -> Unit,
    onDismissDetailSheet: () -> Unit,
    onRecenterMap: () -> Unit,
    onViewRoute: (SportVenue) -> Unit,
    onClearActiveRoute: () -> Unit,
    onNavigateExternal: (SportVenue) -> Unit,
    onSearchGoogleMaps: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val extendedColors = AktivFitTheme.colors
    val filteredVenues = uiState.filteredVenues
    val bottomBarSpace = contentPadding.calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (uiState.showLocationPermissionGate) {
            LocationPermissionGateContent(
                hasRequestedBefore = uiState.hasRequestedLocationPermission,
                onRequestPermission = onRequestLocationPermission,
                onExploreDefaultArea = onExploreDefaultArea,
                onOpenAppSettings = onOpenAppSettings,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = bottomBarSpace)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = bottomBarSpace)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Header + Refresh + Toggle Peta/Daftar
                ExploreTopHeader(
                    venueCount = filteredVenues.size,
                    isLoading = uiState.isLoadingVenues || uiState.isLoadingLocation,
                    hasRealGps = uiState.hasRealGpsLocation,
                    viewMode = uiState.viewMode,
                    onRefreshClick = onRefreshArea,
                    onToggleViewMode = onToggleViewMode
                )

                // 2. Kolom Pencarian Nama/Alamat Lapangan (mendukung Live Search + ImeAction.Search)
                ExploreSearchBar(
                    query = uiState.searchQuery,
                    isLoading = uiState.isLoadingVenues,
                    onQueryChange = onSearchQueryChange,
                    onSearchSubmit = onSearchSubmit
                )

                // 3. Barisan Filter Chip Kategori Olahraga (dengan kategori khusus Futsal)
                CategoryFilterRow(
                    selectedCategory = uiState.selectedCategory,
                    onSelectCategory = onSelectCategory
                )

                // 4. Banner Info Ramah (area default / catatan sinyal GPS / hasil Live Search)
                if (!uiState.infoBannerMessage.isNullOrBlank()) {
                    ExploreInfoBanner(
                        message = uiState.infoBannerMessage,
                        showEnableLocationAction = !uiState.isLocationPermissionGranted,
                        onEnableLocationClick = onRequestLocationPermission
                    )
                }

                // 5. Area Utama: Peta Interaktif atau Daftar Lapangan
                when (uiState.viewMode) {
                    ExploreViewMode.MAP -> {
                        ExploreMapModeContent(
                            uiState = uiState,
                            filteredVenues = filteredVenues,
                            onUserMovedMap = onUserMovedMap,
                            onSearchThisArea = onSearchThisArea,
                            onSelectVenue = onSelectVenue,
                            onRecenterMap = onRecenterMap,
                            onClearActiveRoute = onClearActiveRoute,
                            onNavigateExternal = onNavigateExternal,
                            onSearchGoogleMaps = onSearchGoogleMaps,
                            onSearchSubmit = onSearchSubmit,
                            onRefreshArea = onRefreshArea,
                            onResetFilters = {
                                onSearchQueryChange("")
                                onSelectCategory(VenueCategory.ALL)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }

                    ExploreViewMode.LIST -> {
                        ExploreListModeContent(
                            uiState = uiState,
                            filteredVenues = filteredVenues,
                            onSelectVenue = onSelectVenue,
                            onViewRoute = onViewRoute,
                            onNavigateExternal = onNavigateExternal,
                            onSearchGoogleMaps = onSearchGoogleMaps,
                            onSearchSubmit = onSearchSubmit,
                            onRefreshArea = onRefreshArea,
                            onSwitchToMap = { onToggleViewMode(ExploreViewMode.MAP) },
                            onResetFilters = {
                                onSearchQueryChange("")
                                onSelectCategory(VenueCategory.ALL)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }

        // Snackbar pesan ramah (fallback rute / info navigasi)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarSpace + 12.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = extendedColors.cardSurface,
                contentColor = extendedColors.textPrimary,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }

    // ModalBottomSheet Detail Lapangan
    val selectedVenue = uiState.selectedVenue
    if (uiState.showDetailSheet && selectedVenue != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val routeForSelected = if (uiState.activeRouteVenue?.id == selectedVenue.id) {
            uiState.activeRouteInfo
        } else {
            null
        }

        ModalBottomSheet(
            onDismissRequest = onDismissDetailSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = extendedColors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            VenueDetailSheetContent(
                venue = selectedVenue,
                routeInfo = routeForSelected,
                isLoadingRoute = uiState.isLoadingRoute,
                onViewRouteClick = { onViewRoute(selectedVenue) },
                onNavigateClick = { onNavigateExternal(selectedVenue) }
            )
        }
    }
}

@Composable
private fun LocationPermissionGateContent(
    hasRequestedBefore: Boolean,
    onRequestPermission: () -> Unit,
    onExploreDefaultArea: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Box(
        modifier = modifier.padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(extendedColors.accentTealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "Temukan Lapangan Terdekat",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Izinkan AktivFit membaca lokasi Anda agar kami dapat menampilkan lapangan futsal, mini soccer, GOR badminton, gym, taman lari, hingga padel asli terdekat beserta rute.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extendedColors.accentTeal,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Izinkan Akses Lokasi",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onExploreDefaultArea,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extendedColors.glassBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = extendedColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Jelajah Area Default",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.textPrimary
                    )
                }

                if (hasRequestedBefore) {
                    TextButton(onClick = onOpenAppSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = extendedColors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buka Pengaturan Izin Aplikasi",
                            style = MaterialTheme.typography.labelMedium,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreTopHeader(
    venueCount: Int,
    isLoading: Boolean,
    hasRealGps: Boolean,
    viewMode: ExploreViewMode,
    onRefreshClick: () -> Unit,
    onToggleViewMode: (ExploreViewMode) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Eksplor Lapangan",
                style = MaterialTheme.typography.headlineSmall,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = when {
                isLoading -> "Mencari fasilitas olahraga sekitar..."
                hasRealGps -> "$venueCount lokasi terdata di area peta"
                else -> "$venueCount lokasi • Area Default"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onRefreshClick,
                enabled = !isLoading,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extendedColors.glassSurfaceHighlight,
                    contentColor = extendedColors.accentTeal
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = extendedColors.accentTeal
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Segarkan area saat ini",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExploreViewModeToggle(
                viewMode = viewMode,
                onToggleViewMode = onToggleViewMode
            )
        }
    }
}

@Composable
private fun ExploreViewModeToggle(
    viewMode: ExploreViewMode,
    onToggleViewMode: (ExploreViewMode) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(extendedColors.glassSurface)
            .border(1.dp, extendedColors.glassBorder, RoundedCornerShape(14.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ViewModeSegment(
            label = "Peta",
            icon = Icons.Rounded.Map,
            selected = viewMode == ExploreViewMode.MAP,
            onClick = { onToggleViewMode(ExploreViewMode.MAP) }
        )
        ViewModeSegment(
            label = "Daftar",
            icon = Icons.AutoMirrored.Rounded.List,
            selected = viewMode == ExploreViewMode.LIST,
            onClick = { onToggleViewMode(ExploreViewMode.LIST) }
        )
    }
}

@Composable
private fun ViewModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val containerColor = if (selected) {
        extendedColors.accentTealContainer
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
    }
    val contentColor = if (selected) {
        extendedColors.accentTeal
    } else {
        extendedColors.textSecondary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ExploreSearchBar(
    query: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val triggerSearch = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onSearchSubmit()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(extendedColors.glassSurfaceHighlight)
            .border(1.dp, extendedColors.glassBorder, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = extendedColors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Cari futsal, mini soccer, GOR, gym...",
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { triggerSearch() }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hapus pencarian",
                    tint = extendedColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            FilledTonalIconButton(
                onClick = triggerSearch,
                enabled = !isLoading,
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(11.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extendedColors.accentTealContainer,
                    contentColor = extendedColors.accentTeal
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = extendedColors.accentTeal
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Jalankan pencarian lapangan",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: VenueCategory,
    onSelectCategory: (VenueCategory) -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VenueCategory.entries.forEach { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(category) },
                label = {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIconFor(category),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = extendedColors.glassSurface,
                    labelColor = extendedColors.textSecondary,
                    iconColor = extendedColors.textSecondary,
                    selectedContainerColor = extendedColors.accentTealContainer,
                    selectedLabelColor = extendedColors.accentTeal,
                    selectedLeadingIconColor = extendedColors.accentTeal
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = extendedColors.glassBorder,
                    selectedBorderColor = extendedColors.accentTeal.copy(alpha = 0.55f)
                )
            )
        }
    }
}

@Composable
private fun ExploreInfoBanner(
    message: String,
    showEnableLocationAction: Boolean,
    onEnableLocationClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(extendedColors.statusInfoContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = extendedColors.statusInfo,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = extendedColors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (showEnableLocationAction) {
            TextButton(
                onClick = onEnableLocationClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text(
                    text = "Aktifkan",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.statusInfo,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ExploreMapModeContent(
    uiState: ExploreVenuesUiState,
    filteredVenues: List<SportVenue>,
    onUserMovedMap: (Double, Double, Int) -> Unit,
    onSearchThisArea: () -> Unit,
    onSelectVenue: (SportVenue) -> Unit,
    onRecenterMap: () -> Unit,
    onClearActiveRoute: () -> Unit,
    onNavigateExternal: (SportVenue) -> Unit,
    onSearchGoogleMaps: () -> Unit,
    onSearchSubmit: () -> Unit,
    onRefreshArea: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val horizontalListState = rememberLazyListState()

    LaunchedEffect(uiState.selectedVenue?.id, filteredVenues) {
        val selectedId = uiState.selectedVenue?.id ?: return@LaunchedEffect
        val index = filteredVenues.indexOfFirst { it.id == selectedId }
        if (index >= 0) {
            horizontalListState.animateScrollToItem(index)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Peta interaktif OpenStreetMap + tombol "Telusuri area ini" + indikator loading ringkas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            OsmExploreMap(
                userLocation = uiState.userLocation,
                venues = filteredVenues,
                selectedVenueId = uiState.selectedVenue?.id,
                routePoints = uiState.activeRouteInfo?.routePoints.orEmpty(),
                recenterToken = uiState.recenterToken,
                focusVenueToken = uiState.focusVenueToken,
                focusRouteToken = uiState.focusRouteToken,
                onVenueMarkerClick = onSelectVenue,
                onRecenterClick = onRecenterMap,
                onUserMovedMap = onUserMovedMap,
                modifier = Modifier.fillMaxSize()
            )

            // Tombol pil mengambang "Telusuri area ini" (seperti Google Maps)
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.showSearchThisAreaButton &&
                    !uiState.isLoadingVenues &&
                    !uiState.isLoadingRoute,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                SearchThisAreaPillButton(onClick = onSearchThisArea)
            }

            // Indikator loading ringkas di atas tengah peta saat pencarian / kalkulasi rute berlangsung
            if (uiState.isLoadingVenues || uiState.isLoadingRoute) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(extendedColors.glassSurfaceHighlight)
                        .border(1.dp, extendedColors.glassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = extendedColors.accentTeal
                    )
                    Text(
                        text = if (uiState.isLoadingRoute) {
                            "Menghitung rute..."
                        } else if (!uiState.activeLiveSearchQuery.isNullOrBlank() || uiState.searchQuery.isNotBlank()) {
                            "Mencari lapangan..."
                        } else {
                            "Menelusuri area ini..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Kartu ringkasan rute aktif (jika pengguna memilih "Lihat Rute")
        val activeRoute = uiState.activeRouteInfo
        val activeRouteVenue = uiState.activeRouteVenue
        if (activeRoute != null && activeRouteVenue != null) {
            ActiveRouteSummaryCard(
                venue = activeRouteVenue,
                routeInfo = activeRoute,
                onNavigateClick = { onNavigateExternal(activeRouteVenue) },
                onClearClick = onClearActiveRoute
            )
        }

        // Strip kartu horizontal lapangan terdekat di bawah peta
        when {
            uiState.isLoadingVenues && filteredVenues.isEmpty() -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = extendedColors.accentTeal
                        )
                        Text(
                            text = "Mengambil data lapangan dari AktivFit & OpenStreetMap...",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }

            uiState.errorMessage != null && filteredVenues.isEmpty() -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshArea,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, extendedColors.glassBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = "Coba Lagi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extendedColors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            GoogleMapsSearchQuickButton(
                                onClick = onSearchGoogleMaps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            )
                        }
                    }
                }
            }

            uiState.venues.isEmpty() -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = extendedColors.accentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (!uiState.activeLiveSearchQuery.isNullOrBlank()) {
                                    "Belum ditemukan hasil untuk \"${uiState.activeLiveSearchQuery}\" di area ini."
                                } else {
                                    OsmVenueRepository.EMPTY_AREA_FRIENDLY_MESSAGE
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extendedColors.textSecondary
                            )
                        }
                        GoogleMapsSearchQuickButton(
                            onClick = onSearchGoogleMaps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        )
                    }
                }
            }

            filteredVenues.isEmpty() -> {
                val canRunOnlineSearch = uiState.searchQuery.isNotBlank() &&
                    !uiState.isShowingLiveSearchResults
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tidak ada lapangan yang cocok dengan filter kategori atau kata kunci saat ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extendedColors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onResetFilters) {
                                Text(
                                    text = "Reset",
                                    color = extendedColors.accentTeal,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canRunOnlineSearch) {
                                OutlinedButton(
                                    onClick = onSearchSubmit,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, extendedColors.accentTeal),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = extendedColors.accentTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Cari Online",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extendedColors.accentTeal,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            GoogleMapsSearchQuickButton(
                                onClick = onSearchGoogleMaps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            )
                        }
                    }
                }
            }

            else -> {
                LazyRow(
                    state = horizontalListState,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(
                        items = filteredVenues,
                        key = { it.id }
                    ) { venue ->
                        val isSelected = venue.id == uiState.selectedVenue?.id
                        HorizontalVenueCard(
                            venue = venue,
                            isSelected = isSelected,
                            onClick = { onSelectVenue(venue) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleMapsSearchQuickButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = extendedColors.accentTeal,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Map,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Cari di Google Maps",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SearchThisAreaPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = extendedColors.accentTeal,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, extendedColors.cardSurface.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Telusuri area ini",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ActiveRouteSummaryCard(
    venue: SportVenue,
    routeInfo: VenueRouteInfo,
    onNavigateClick: () -> Unit,
    onClearClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Rute ke ${venue.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val suffix = if (routeInfo.isFallbackStraightLine) " • Estimasi lurus" else ""
                Text(
                    text = "${formatVenueDistance(routeInfo.distanceMeters)} • ${formatDurationMinutes(routeInfo.durationSeconds)}$suffix",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.accentTeal
                )
            }

            FilledTonalIconButton(
                onClick = onNavigateClick,
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extendedColors.accentTeal,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "Navigasi Google Maps",
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onClearClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup rute",
                    tint = extendedColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HorizontalVenueCard(
    venue: SportVenue,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier
            .width(256.dp)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = extendedColors.accentTeal,
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) {
                            extendedColors.heartRateRoseContainer
                        } else {
                            extendedColors.accentTealContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(venue.category),
                    contentDescription = null,
                    tint = if (isSelected) {
                        extendedColors.heartRateRose
                    } else {
                        extendedColors.accentTeal
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = venue.category.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formatVenueDistance(venue.distanceMeters),
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.accentTeal
                )
            }

            Text(
                text = "Est. ${estimateTravelMinutesText(venue.distanceMeters)}",
                style = AktivFitNumericStyles.badgeLabel,
                color = extendedColors.textSecondary
            )
        }
    }
}

@Composable
private fun ExploreListModeContent(
    uiState: ExploreVenuesUiState,
    filteredVenues: List<SportVenue>,
    onSelectVenue: (SportVenue) -> Unit,
    onViewRoute: (SportVenue) -> Unit,
    onNavigateExternal: (SportVenue) -> Unit,
    onSearchGoogleMaps: () -> Unit,
    onSearchSubmit: () -> Unit,
    onRefreshArea: () -> Unit,
    onSwitchToMap: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    when {
        uiState.isLoadingVenues && filteredVenues.isEmpty() -> {
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = extendedColors.accentTeal)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Mencari lapangan olahraga terdekat...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
        }

        uiState.errorMessage != null && filteredVenues.isEmpty() -> {
            Column(
                modifier = modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRefreshArea,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Muat Ulang",
                        color = extendedColors.accentTeal
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoogleMapsSearchQuickButton(
                    onClick = onSearchGoogleMaps,
                    modifier = Modifier.height(42.dp)
                )
            }
        }

        uiState.venues.isEmpty() -> {
            Column(
                modifier = modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (!uiState.activeLiveSearchQuery.isNullOrBlank()) {
                        "Belum ditemukan hasil untuk \"${uiState.activeLiveSearchQuery}\" di area ini."
                    } else {
                        OsmVenueRepository.EMPTY_AREA_FRIENDLY_MESSAGE
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                GoogleMapsSearchQuickButton(
                    onClick = onSearchGoogleMaps,
                    modifier = Modifier.height(44.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSwitchToMap,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extendedColors.glassBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = extendedColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Buka Peta & Geser Area",
                        color = extendedColors.textPrimary
                    )
                }
            }
        }

        filteredVenues.isEmpty() -> {
            val canRunOnlineSearch = uiState.searchQuery.isNotBlank() &&
                !uiState.isShowingLiveSearchResults
            Column(
                modifier = modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Belum ada lapangan yang cocok dengan filter atau kata kunci Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (canRunOnlineSearch) {
                    Button(
                        onClick = onSearchSubmit,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extendedColors.accentTeal,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Cari \"${uiState.searchQuery.trim()}\" Online")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                GoogleMapsSearchQuickButton(
                    onClick = onSearchGoogleMaps,
                    modifier = Modifier.height(42.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onResetFilters) {
                    Text(
                        text = "Tampilkan Semua Kategori",
                        color = extendedColors.accentTeal
                    )
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = filteredVenues,
                    key = { it.id }
                ) { venue ->
                    VenueListItemCard(
                        venue = venue,
                        isSelected = venue.id == uiState.selectedVenue?.id,
                        onCardClick = { onSelectVenue(venue) },
                        onRouteClick = { onViewRoute(venue) },
                        onNavigateClick = { onNavigateExternal(venue) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VenueListItemCard(
    venue: SportVenue,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onRouteClick: () -> Unit,
    onNavigateClick: () -> Unit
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
        onClick = onCardClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(venue.category),
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = venue.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatVenueDistance(venue.distanceMeters),
                        style = AktivFitNumericStyles.badgeLabel,
                        color = extendedColors.accentTeal
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VenueTagBadge(
                        text = venue.category.displayName,
                        containerColor = extendedColors.accentTealContainer,
                        contentColor = extendedColors.accentTeal
                    )
                    Text(
                        text = "• ${estimateTravelMinutesText(venue.distanceMeters)}",
                        style = AktivFitNumericStyles.badgeLabel,
                        color = extendedColors.textSecondary
                    )
                }

                Text(
                    text = venue.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = extendedColors.glassBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRouteClick,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, extendedColors.accentTeal.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Lihat Rute",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.accentTeal,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onNavigateClick,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extendedColors.accentTeal,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Navigasi",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VenueDetailSheetContent(
    venue: SportVenue,
    routeInfo: VenueRouteInfo?,
    isLoadingRoute: Boolean,
    onViewRouteClick: () -> Unit,
    onNavigateClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(venue.category),
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VenueTagBadge(
                        text = venue.category.displayName,
                        containerColor = extendedColors.accentTealContainer,
                        contentColor = extendedColors.accentTeal
                    )
                    val (sourceBg, sourceFg) = when (venue.source) {
                        VenueSource.FIRESTORE ->
                            extendedColors.statusInfoContainer to extendedColors.statusInfo
                        VenueSource.OSM ->
                            extendedColors.statusPositiveContainer to extendedColors.statusPositive
                    }
                    VenueTagBadge(
                        text = venue.source.label,
                        containerColor = sourceBg,
                        contentColor = sourceFg
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val shownDistance = routeInfo?.distanceMeters ?: venue.distanceMeters
            val shownDuration = routeInfo?.let { formatDurationMinutes(it.durationSeconds) }
                ?: estimateTravelMinutesText(venue.distanceMeters)

            DetailMetricTile(
                icon = Icons.Rounded.Directions,
                label = if (routeInfo != null) "Jarak Rute" else "Jarak dari Anda",
                value = formatVenueDistance(shownDistance),
                modifier = Modifier.weight(1f)
            )
            DetailMetricTile(
                icon = Icons.Rounded.AccessTime,
                label = "Estimasi Tempuh",
                value = shownDuration,
                modifier = Modifier.weight(1f)
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailInfoRow(
                    icon = Icons.Rounded.Place,
                    label = "Alamat / Area",
                    value = venue.address
                )
                DetailInfoRow(
                    icon = Icons.Rounded.Sports,
                    label = "Fasilitas",
                    value = venue.sportType
                )
                DetailInfoRow(
                    icon = Icons.Rounded.AccessTime,
                    label = "Operasional",
                    value = venue.isOpenHint
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onViewRouteClick,
                enabled = !isLoadingRoute,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, extendedColors.accentTeal)
            ) {
                if (isLoadingRoute) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = extendedColors.accentTeal
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLoadingRoute) "Memuat..." else "Lihat Rute",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.accentTeal,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onNavigateClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extendedColors.accentTeal,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Navigasi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DetailMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = AktivFitNumericStyles.metricMedium,
            color = extendedColors.textPrimary
        )
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val extendedColors = AktivFitTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = extendedColors.textSecondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textPrimary
            )
        }
    }
}

@Composable
private fun VenueTagBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun categoryIconFor(category: VenueCategory): ImageVector {
    return when (category) {
        VenueCategory.ALL -> Icons.Rounded.Sports
        VenueCategory.FUTSAL -> Icons.Rounded.SportsSoccer
        VenueCategory.SOCCER_MINI -> Icons.Rounded.SportsSoccer
        VenueCategory.BADMINTON_GOR -> Icons.Rounded.SportsTennis
        VenueCategory.GYM_FITNESS -> Icons.Rounded.FitnessCenter
        VenueCategory.RUNNING_PARK -> Icons.AutoMirrored.Rounded.DirectionsRun
        VenueCategory.TENNIS_PADEL -> Icons.Rounded.SportsTennis
    }
}

private fun formatVenueDistance(distanceMeters: Double): String {
    val safe = distanceMeters.coerceAtLeast(0.0)
    return if (safe < 1000.0) {
        "${safe.roundToInt()} m"
    } else {
        String.format(Locale("in", "ID"), "%.1f km", safe / 1000.0)
    }
}

private fun formatDurationMinutes(durationSeconds: Double): String {
    val totalMinutes = ceil(durationSeconds.coerceAtLeast(60.0) / 60.0).toInt()
    return if (totalMinutes < 60) {
        "$totalMinutes mnt"
    } else {
        val hours = totalMinutes / 60
        val remainingMinutes = totalMinutes % 60
        if (remainingMinutes == 0) "${hours}j" else "${hours}j ${remainingMinutes}m"
    }
}

private fun estimateTravelMinutesText(distanceMeters: Double): String {
    val estimatedSeconds = (distanceMeters.coerceAtLeast(0.0) / 7.8).coerceAtLeast(60.0)
    return formatDurationMinutes(estimatedSeconds)
}

/**
 * Membuka navigasi turn-by-turn di aplikasi Google Maps bawaan perangkat tanpa API Key,
 * dengan fallback aman ke URL browser Google Maps Directions.
 * Format koordinat WAJIB menggunakan [Locale.US] agar desimal selalu memakai titik.
 */
private fun launchGoogleMapsNavigation(
    context: Context,
    venue: SportVenue
): Boolean {
    val coordinates = String.format(
        Locale.US,
        "%.6f,%.6f",
        venue.latitude,
        venue.longitude
    )

    val googleMapsNavIntent = Intent(
        Intent.ACTION_VIEW,
        "google.navigation:q=$coordinates".toUri()
    ).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val openedMapsApp = runCatching {
        context.startActivity(googleMapsNavIntent)
        true
    }.getOrDefault(false)

    if (openedMapsApp) return true

    val browserFallbackIntent = Intent(
        Intent.ACTION_VIEW,
        "https://www.google.com/maps/dir/?api=1&destination=$coordinates".toUri()
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return runCatching {
        context.startActivity(browserFallbackIntent)
        true
    }.getOrDefault(false)
}

/**
 * Menentukan teks query yang tidak pernah kosong untuk pencarian Google Maps.
 * Jika kotak pencarian kosong, gunakan label kategori aktif (mis. `"futsal"`) atau
 * default `"lapangan olahraga"` bila kategori masih `ALL`.
 */
internal fun resolveGoogleMapsSearchQuery(
    rawQuery: String,
    selectedCategory: VenueCategory
): String {
    val trimmed = rawQuery.trim()
    if (trimmed.isNotBlank()) return trimmed
    return when (selectedCategory) {
        VenueCategory.ALL -> "lapangan olahraga"
        else -> selectedCategory.displayName.lowercase(Locale.ROOT)
    }
}

/**
 * Membuka pencarian cepat di Google Maps via Intent Android standar 100% gratis tanpa API Key:
 * `geo:{centerLat},{centerLon}?q={encodedQuery}` (format [Locale.US]) dengan fallback browser
 * `https://www.google.com/maps/search/?api=1&query={encodedQuery}` di dalam `runCatching`.
 */
private fun launchGoogleMapsSearch(
    context: Context,
    centerLat: Double,
    centerLon: Double,
    rawQuery: String,
    selectedCategory: VenueCategory
): Boolean {
    val effectiveQuery = resolveGoogleMapsSearchQuery(
        rawQuery = rawQuery,
        selectedCategory = selectedCategory
    )
    val encodedQuery = Uri.encode(effectiveQuery)
    val coordinates = String.format(
        Locale.US,
        "%.6f,%.6f",
        centerLat,
        centerLon
    )

    val geoIntent = Intent(
        Intent.ACTION_VIEW,
        "geo:$coordinates?q=$encodedQuery".toUri()
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val openedMapsApp = runCatching {
        context.startActivity(geoIntent)
        true
    }.getOrDefault(false)

    if (openedMapsApp) return true

    val browserFallbackIntent = Intent(
        Intent.ACTION_VIEW,
        "https://www.google.com/maps/search/?api=1&query=$encodedQuery".toUri()
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return runCatching {
        context.startActivity(browserFallbackIntent)
        true
    }.getOrDefault(false)
}

private fun openExploreAppSettings(context: Context) {
    runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun samplePreviewVenues(): List<SportVenue> = listOf(
    SportVenue(
        id = "preview_1",
        name = "Arena Futsal Nusantara",
        category = VenueCategory.FUTSAL,
        latitude = -6.205,
        longitude = 106.841,
        address = "Jl. Sudirman Kav. 18, Jakarta",
        sportType = "Futsal",
        distanceMeters = 640.0,
        isOpenHint = "Buka 07.00 - 23.00",
        source = VenueSource.FIRESTORE
    ),
    SportVenue(
        id = "preview_2",
        name = "GOR Badminton Senayan",
        category = VenueCategory.BADMINTON_GOR,
        latitude = -6.212,
        longitude = 106.849,
        address = "Jl. Asia Afrika No. 12, Jakarta Pusat",
        sportType = "Badminton",
        distanceMeters = 1280.0,
        isOpenHint = "Buka 06.00 - 22.00",
        source = VenueSource.OSM
    ),
    SportVenue(
        id = "preview_3",
        name = "Taman Jogging Menteng",
        category = VenueCategory.RUNNING_PARK,
        latitude = -6.196,
        longitude = 106.830,
        address = "Jl. HOS. Cokroaminoto, Menteng",
        sportType = "Lari & Jogging",
        distanceMeters = 2150.0,
        isOpenHint = "Buka 24 Jam",
        source = VenueSource.OSM
    )
)

@Preview(
    name = "ExploreVenuesScreen - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun ExploreVenuesScreenLightPreview() {
    val sampleVenues = samplePreviewVenues()
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ExploreVenuesScreenContent(
                uiState = ExploreVenuesUiState(
                    isLocationPermissionGranted = true,
                    hasRealGpsLocation = true,
                    venues = sampleVenues,
                    selectedVenue = sampleVenues.first(),
                    showSearchThisAreaButton = true,
                    activeRouteVenue = sampleVenues.first(),
                    activeRouteInfo = VenueRouteInfo(
                        distanceMeters = 850.0,
                        durationSeconds = 240.0,
                        routePoints = listOf(
                            RoutePoint(-6.2088, 106.8456),
                            RoutePoint(-6.205, 106.841)
                        ),
                        isFallbackStraightLine = false
                    )
                ),
                onRequestLocationPermission = {},
                onOpenAppSettings = {},
                onExploreDefaultArea = {},
                onRefreshArea = {},
                onUserMovedMap = { _, _, _ -> },
                onSearchThisArea = {},
                onSearchQueryChange = {},
                onSearchSubmit = {},
                onSelectCategory = {},
                onToggleViewMode = {},
                onSelectVenue = {},
                onDismissDetailSheet = {},
                onRecenterMap = {},
                onViewRoute = {},
                onClearActiveRoute = {},
                onNavigateExternal = {},
                onSearchGoogleMaps = {}
            )
        }
    }
}

@Preview(
    name = "ExploreVenuesScreen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ExploreVenuesScreenDarkPreview() {
    val sampleVenues = samplePreviewVenues()
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ExploreVenuesScreenContent(
                uiState = ExploreVenuesUiState(
                    isLocationPermissionGranted = true,
                    hasRealGpsLocation = true,
                    venues = sampleVenues,
                    selectedCategory = VenueCategory.FUTSAL,
                    viewMode = ExploreViewMode.MAP,
                    showSearchThisAreaButton = true,
                    selectedVenue = sampleVenues.first()
                ),
                onRequestLocationPermission = {},
                onOpenAppSettings = {},
                onExploreDefaultArea = {},
                onRefreshArea = {},
                onUserMovedMap = { _, _, _ -> },
                onSearchThisArea = {},
                onSearchQueryChange = {},
                onSearchSubmit = {},
                onSelectCategory = {},
                onToggleViewMode = {},
                onSelectVenue = {},
                onDismissDetailSheet = {},
                onRecenterMap = {},
                onViewRoute = {},
                onClearActiveRoute = {},
                onNavigateExternal = {},
                onSearchGoogleMaps = {}
            )
        }
    }
}

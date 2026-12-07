package com.example.aktivfit.ui.screens.analytics

import android.content.Context
import android.content.res.Configuration as AndroidConfiguration
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatElapsedTime
import com.example.aktivfit.ui.utils.formatIndonesianDateTime
import com.example.aktivfit.ui.utils.formatIndonesianInt
import com.example.aktivfit.ui.utils.formatIndonesianTime
import com.example.aktivfit.ui.utils.formatPace
import com.example.aktivfit.ui.utils.fullDisplayLabel
import com.example.aktivfit.ui.utils.sportIconFor
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

private const val DETAIL_OSMDROID_USER_AGENT = "AktivFitSportTracker/1.0"
private const val MINI_MAP_DEFAULT_ZOOM = 15.5

private val DetailOsmStandardTileSource = XYTileSource(
    "AktivFitOsmStandard",
    0,
    19,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors"
)

/**
 * Subkelas [MapView] non-interaktif untuk peta mini rute agar gestur scroll vertikal pada
 * [LazyColumn] tidak pernah bentrok dengan pan/zoom peta.
 */
private class NonInteractiveMiniMapView(context: Context) : MapView(context) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false
}

private class MiniRouteMapHolder(
    val mapView: MapView,
    val routePolyline: Polyline,
    val startMarker: Marker,
    val endMarker: Marker
) {
    var lastAppliedDarkMode: Boolean? = null
    var lastAppliedAccentColor: Int = 0
    var lastRenderedRouteHash: Int = 0
    var layoutListener: View.OnLayoutChangeListener? = null
    var isReleased: Boolean = false
}

/**
 * Layar penuh Detail Riwayat Latihan (`workout_detail/{workoutId}`).
 * Menampilkan peta mini rute `osmdroid` (untuk sesi dengan >= 2 titik GPS),
 * seluruh metrik sesi, status sinkronisasi cloud, serta tombol Hapus Latihan dengan konfirmasi.
 */
@Composable
fun WorkoutDetailScreen(
    onNavigateBack: () -> Unit,
    onDeletedSuccess: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onDeletedSuccess("Riwayat latihan berhasil dihapus")
        }
    }

    WorkoutDetailScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onConfirmDelete = viewModel::deleteWorkout,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreenContent(
    uiState: WorkoutDetailUiState,
    onNavigateBack: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detail Sesi Latihan",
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
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = extendedColors.textPrimary
                )
            )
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
                            text = "Memuat detail sesi...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }

            uiState.session == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Detail Tidak Tersedia",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.errorMessage
                                ?: "Sesi latihan tidak ditemukan atau telah dihapus.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateBack,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(text = "Kembali")
                        }
                    }
                }
            }

            else -> {
                val session = uiState.session
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header ringkas jenis olahraga, sumber pencatatan, dan status sinkronisasi
                    item(key = "detail_header") {
                        WorkoutDetailHeaderCard(session = session)
                    }

                    // Peta Rute Mini khusus sesi yang memiliki minimal 2 titik rute GPS
                    if (session.routePoints.size >= 2) {
                        item(key = "detail_mini_map") {
                            WorkoutMiniRouteSection(
                                routePoints = session.routePoints,
                                distanceMeters = session.distanceMeters
                            )
                        }
                    }

                    // Metrik lengkap sesi latihan
                    item(key = "detail_metrics") {
                        WorkoutDetailMetricsCard(session = session)
                    }

                    // Informasi jadwal mulai & selesai
                    item(key = "detail_schedule") {
                        WorkoutDetailScheduleCard(session = session)
                    }

                    if (uiState.errorMessage != null) {
                        item(key = "detail_error_banner") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = uiState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extendedColors.heartRateRose
                                )
                            }
                        }
                    }

                    // Tombol Hapus Latihan
                    item(key = "detail_delete_action") {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            enabled = !uiState.isDeleting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = extendedColors.heartRateRose
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = extendedColors.heartRateRose.copy(alpha = 0.5f)
                            )
                        ) {
                            if (uiState.isDeleting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = extendedColors.heartRateRose
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "Menghapus Latihan...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Hapus Latihan",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isDeleting) showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = extendedColors.textPrimary,
            textContentColor = extendedColors.textSecondary,
            title = {
                Text(
                    text = "Hapus Riwayat Latihan?",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Data sesi latihan ini akan dihapus permanen dari perangkat dan riwayat akun Anda. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extendedColors.heartRateRose,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "Hapus")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false }
                ) {
                    Text(
                        text = "Batal",
                        color = extendedColors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun WorkoutDetailHeaderCard(
    session: WorkoutSession
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIconFor(session.sportName),
                    contentDescription = session.sportName,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = session.sportName.ifBlank { "Olahraga" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Badge sumber pencatatan lengkap
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(extendedColors.accentTealContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = session.source.fullDisplayLabel(),
                            style = AktivFitNumericStyles.badgeLabel,
                            color = extendedColors.accentTeal
                        )
                    }

                    // Status sinkronisasi cloud
                    val syncColor = if (session.isSyncedToCloud) {
                        extendedColors.statusPositive
                    } else {
                        extendedColors.statusWarning
                    }
                    val syncBg = if (session.isSyncedToCloud) {
                        extendedColors.statusPositiveContainer
                    } else {
                        extendedColors.statusWarningContainer
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(syncBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (session.isSyncedToCloud) {
                                Icons.Rounded.CloudDone
                            } else {
                                Icons.Rounded.CloudOff
                            },
                            contentDescription = null,
                            tint = syncColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (session.isSyncedToCloud) "Tersinkron" else "Lokal",
                            style = AktivFitNumericStyles.badgeLabel,
                            color = syncColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutMiniRouteSection(
    routePoints: List<RoutePoint>,
    distanceMeters: Double
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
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
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Peta Rute Latihan",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
            }
            Text(
                text = "${formatDistanceKm(distanceMeters)} km • ${routePoints.size} titik",
                style = AktivFitNumericStyles.metricUnit,
                color = extendedColors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OsmMiniRouteMap(
            routePoints = routePoints,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        )
    }
}

/**
 * Komponen peta mini rute berbasis `osmdroid` untuk layar Detail Sesi Latihan.
 * Menerapkan seluruh pengaman stabilitas Sesi 5 & 6:
 * - `XYTileSource("AktivFitOsmStandard", ...)`
 * - `userAgentValue = "AktivFitSportTracker/1.0"`
 * - `setDestroyMode(false)` dan `onDetach()` hanya di `onRelease`
 * - `TilesOverlay.INVERT_COLORS` saat Dark Mode
 * - Cek `width > 0 && height > 0` dalam `runCatching` sebelum `zoomToBoundingBox`
 * - Non-interaktif agar tidak bentrok dengan scroll vertikal layar
 * - Placeholder aman saat `LocalInspectionMode.current == true`.
 */
@Composable
fun OsmMiniRouteMap(
    routePoints: List<RoutePoint>,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val isDarkTheme = extendedColors.isDark
    val accentTealArgb = extendedColors.accentTeal.toArgb()
    val startDotArgb = extendedColors.statusPositive.toArgb()
    val markerBorderArgb = extendedColors.cardSurface.toArgb()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = extendedColors.glassBorder,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        if (LocalInspectionMode.current) {
            MiniRoutePreviewPlaceholder(modifier = Modifier.fillMaxSize())
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var mapHolder by remember { mutableStateOf<MiniRouteMapHolder?>(null) }

            // Hanya kelola onResume / onPause di sini; onDetach HANYA di onRelease AndroidView
            DisposableEffect(lifecycleOwner, mapHolder) {
                val holder = mapHolder
                val mapView = holder?.mapView
                if (holder != null && !holder.isReleased &&
                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    runCatching { mapView?.onResume() }
                }
                val observer = LifecycleEventObserver { _, event ->
                    if (holder == null || holder.isReleased) return@LifecycleEventObserver
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> runCatching { mapView?.onResume() }
                        Lifecycle.Event.ON_PAUSE -> runCatching { mapView?.onPause() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    createMiniRouteMapHolder(
                        context = context,
                        accentTealArgb = accentTealArgb,
                        startDotArgb = startDotArgb,
                        markerBorderArgb = markerBorderArgb,
                        isDarkTheme = isDarkTheme
                    ).also { holder ->
                        mapHolder = holder
                    }.mapView
                },
                update = { mapView ->
                    val holder = mapHolder ?: return@AndroidView
                    if (holder.isReleased) return@AndroidView

                    runCatching {
                        if (mapView.tileProvider?.tileSource?.name() != DetailOsmStandardTileSource.name()) {
                            mapView.setTileSource(DetailOsmStandardTileSource)
                        }
                    }

                    if (holder.lastAppliedDarkMode != isDarkTheme) {
                        runCatching {
                            mapView.overlayManager.tilesOverlay.setColorFilter(
                                if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
                            )
                        }
                        holder.lastAppliedDarkMode = isDarkTheme
                    }

                    if (holder.lastAppliedAccentColor != accentTealArgb) {
                        runCatching {
                            holder.routePolyline.outlinePaint.color = accentTealArgb
                            holder.startMarker.icon = createRouteEndpointDrawable(
                                context = mapView.context,
                                fillColorArgb = startDotArgb,
                                strokeColorArgb = markerBorderArgb
                            )
                            holder.endMarker.icon = createRouteEndpointDrawable(
                                context = mapView.context,
                                fillColorArgb = accentTealArgb,
                                strokeColorArgb = markerBorderArgb
                            )
                        }
                        holder.lastAppliedAccentColor = accentTealArgb
                    }

                    val routeHash = routePoints.hashCode()
                    if (holder.lastRenderedRouteHash != routeHash) {
                        holder.lastRenderedRouteHash = routeHash
                        val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                        runCatching {
                            holder.routePolyline.setPoints(geoPoints)
                            if (geoPoints.size >= 2) {
                                holder.startMarker.position = geoPoints.first()
                                holder.startMarker.isEnabled = true
                                holder.endMarker.position = geoPoints.last()
                                holder.endMarker.isEnabled = true
                            } else {
                                holder.startMarker.isEnabled = false
                                holder.endMarker.isEnabled = false
                            }
                        }

                        fitMiniMapToRouteSafely(holder = holder, geoPoints = geoPoints)
                    }

                    runCatching { mapView.invalidate() }
                },
                onRelease = { mapView ->
                    val holder = mapHolder
                    holder?.isReleased = true
                    holder?.layoutListener?.let { listener ->
                        runCatching { mapView.removeOnLayoutChangeListener(listener) }
                    }
                    holder?.layoutListener = null
                    mapHolder = null
                    runCatching {
                        mapView.onPause()
                        mapView.onDetach()
                    }
                }
            )
        }

        // Legenda ringkas Mulai -> Selesai di pojok kiri bawah peta
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(extendedColors.glassSurfaceHighlight)
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(extendedColors.statusPositive)
                )
                Text(
                    text = "Mulai",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.textPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(extendedColors.accentTeal)
                )
                Text(
                    text = "Selesai",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.textPrimary
                )
            }
        }
    }
}

private fun createMiniRouteMapHolder(
    context: Context,
    accentTealArgb: Int,
    startDotArgb: Int,
    markerBorderArgb: Int,
    isDarkTheme: Boolean
): MiniRouteMapHolder {
    val osmConfig = Configuration.getInstance()
    val currentUa = osmConfig.userAgentValue
    if (currentUa.isNullOrBlank() ||
        currentUa.contains("com.example", ignoreCase = true) ||
        currentUa.contains("osmdroid", ignoreCase = true)
    ) {
        osmConfig.userAgentValue = DETAIL_OSMDROID_USER_AGENT
    }

    val density = context.resources.displayMetrics.density
    val mapView = NonInteractiveMiniMapView(context).apply {
        setDestroyMode(false)
        setUseDataConnection(true)
        setTileSource(DetailOsmStandardTileSource)
        setMultiTouchControls(false)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isTilesScaledToDpi = true
        minZoomLevel = 4.0
        maxZoomLevel = 19.0
        controller.setZoom(MINI_MAP_DEFAULT_ZOOM)
        overlayManager.tilesOverlay.setColorFilter(
            if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
        )
        onResume()
    }

    val routePolyline = Polyline(mapView).apply {
        outlinePaint.color = accentTealArgb
        outlinePaint.strokeWidth = 5.5f * density
        outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
        outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
        outlinePaint.isAntiAlias = true
    }

    val startMarker = Marker(mapView).apply {
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        infoWindow = null
        icon = createRouteEndpointDrawable(context, startDotArgb, markerBorderArgb)
        isEnabled = false
    }

    val endMarker = Marker(mapView).apply {
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        infoWindow = null
        icon = createRouteEndpointDrawable(context, accentTealArgb, markerBorderArgb)
        isEnabled = false
    }

    mapView.overlays.add(routePolyline)
    mapView.overlays.add(startMarker)
    mapView.overlays.add(endMarker)

    return MiniRouteMapHolder(
        mapView = mapView,
        routePolyline = routePolyline,
        startMarker = startMarker,
        endMarker = endMarker
    ).apply {
        lastAppliedDarkMode = isDarkTheme
        lastAppliedAccentColor = accentTealArgb
    }
}

private fun fitMiniMapToRouteSafely(
    holder: MiniRouteMapHolder,
    geoPoints: List<GeoPoint>
) {
    if (geoPoints.isEmpty()) return
    val mapView = holder.mapView

    fun applyZoom() {
        if (holder.isReleased || !mapView.isAttachedToWindow) return
        val boundingBox = runCatching { BoundingBox.fromGeoPointsSafe(geoPoints) }.getOrNull()
        val hasValidSize = mapView.width > 0 && mapView.height > 0
        val hasArea = boundingBox != null &&
            (boundingBox.latNorth > boundingBox.latSouth || boundingBox.lonEast > boundingBox.lonWest)

        if (hasValidSize && boundingBox != null && hasArea) {
            val paddingPx = (44f * mapView.resources.displayMetrics.density).toInt().coerceAtLeast(28)
            runCatching {
                mapView.zoomToBoundingBox(boundingBox, false, paddingPx)
            }.onFailure {
                runCatching {
                    mapView.controller?.setZoom(MINI_MAP_DEFAULT_ZOOM)
                    mapView.controller?.setCenter(boundingBox.centerWithDateLine)
                }
            }
        } else {
            runCatching {
                val center = boundingBox?.centerWithDateLine ?: geoPoints.first()
                mapView.controller?.setZoom(MINI_MAP_DEFAULT_ZOOM)
                mapView.controller?.setCenter(center)
            }
        }
        runCatching { mapView.invalidate() }
    }

    mapView.post {
        if (holder.isReleased) return@post
        if (mapView.width > 0 && mapView.height > 0) {
            applyZoom()
        } else {
            holder.layoutListener?.let { old ->
                runCatching { mapView.removeOnLayoutChangeListener(old) }
            }
            val oneShotListener = object : View.OnLayoutChangeListener {
                override fun onLayoutChange(
                    v: View,
                    left: Int,
                    top: Int,
                    right: Int,
                    bottom: Int,
                    oldLeft: Int,
                    oldTop: Int,
                    oldRight: Int,
                    oldBottom: Int
                ) {
                    if (v.width > 0 && v.height > 0) {
                        v.removeOnLayoutChangeListener(this)
                        if (holder.layoutListener === this) {
                            holder.layoutListener = null
                        }
                        v.post { applyZoom() }
                    }
                }
            }
            holder.layoutListener = oneShotListener
            mapView.addOnLayoutChangeListener(oneShotListener)
        }
    }
}

private fun createRouteEndpointDrawable(
    context: Context,
    fillColorArgb: Int,
    strokeColorArgb: Int
): GradientDrawable {
    val density = context.resources.displayMetrics.density
    val diameterPx = (14f * density).toInt().coerceAtLeast(12)
    val strokePx = (2.5f * density).toInt().coerceAtLeast(2)
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColorArgb)
        setStroke(strokePx, strokeColorArgb)
        setSize(diameterPx, diameterPx)
    }
}

@Composable
private fun MiniRoutePreviewPlaceholder(
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val gridColor = extendedColors.chartGridLine
    val accentTeal = extendedColors.accentTeal
    val startColor = extendedColors.statusPositive
    val borderColor = extendedColors.cardSurface

    Canvas(modifier = modifier) {
        val step = 28.dp.toPx()
        var x = step
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += step
        }

        val start = Offset(size.width * 0.18f, size.height * 0.72f)
        val end = Offset(size.width * 0.80f, size.height * 0.28f)
        val routePath = Path().apply {
            moveTo(start.x, start.y)
            lineTo(size.width * 0.36f, size.height * 0.45f)
            lineTo(size.width * 0.56f, size.height * 0.54f)
            lineTo(end.x, end.y)
        }
        drawPath(
            path = routePath,
            color = accentTeal,
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = borderColor, radius = 7.dp.toPx(), center = start)
        drawCircle(color = startColor, radius = 4.5.dp.toPx(), center = start)
        drawCircle(color = borderColor, radius = 7.dp.toPx(), center = end)
        drawCircle(color = accentTeal, radius = 4.5.dp.toPx(), center = end)
    }
}

@Composable
private fun WorkoutDetailMetricsCard(
    session: WorkoutSession
) {
    val extendedColors = AktivFitTheme.colors
    val hasDistance = session.distanceMeters > 0.0
    val hasPace = session.avgPaceSecPerKm > 0
    val hasHeartRate = (session.avgHeartRate ?: 0) > 0

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = "Ringkasan Metrik",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailMetricTile(
                icon = Icons.Rounded.Timer,
                label = "Durasi",
                value = formatElapsedTime(session.durationSeconds),
                accentColor = extendedColors.accentTeal,
                containerColor = extendedColors.accentTealContainer,
                modifier = Modifier.weight(1f)
            )
            DetailMetricTile(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "Kalori Terbakar",
                value = "${formatIndonesianInt(session.caloriesBurned)} kcal",
                accentColor = extendedColors.statusWarning,
                containerColor = extendedColors.statusWarningContainer,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasDistance || hasPace) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailMetricTile(
                    icon = Icons.Rounded.Route,
                    label = "Jarak Tempuh",
                    value = if (hasDistance) "${formatDistanceKm(session.distanceMeters)} km" else "-",
                    accentColor = extendedColors.statusInfo,
                    containerColor = extendedColors.statusInfoContainer,
                    modifier = Modifier.weight(1f)
                )
                DetailMetricTile(
                    icon = Icons.Rounded.Speed,
                    label = "Pace Rata-Rata",
                    value = if (hasPace) "${formatPace(session.avgPaceSecPerKm)} /km" else "--:--",
                    accentColor = extendedColors.statusPositive,
                    containerColor = extendedColors.statusPositiveContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (hasHeartRate) {
            Spacer(modifier = Modifier.height(12.dp))
            DetailMetricTile(
                icon = Icons.Rounded.Favorite,
                label = "Detak Jantung Rata-Rata",
                value = "${session.avgHeartRate} BPM",
                accentColor = extendedColors.heartRateRose,
                containerColor = extendedColors.heartRateRoseContainer,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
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
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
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

@Composable
private fun WorkoutDetailScheduleCard(
    session: WorkoutSession
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = "Waktu Pelaksanaan",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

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
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Mulai",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
            Text(
                text = formatIndonesianDateTime(session.startedAt),
                style = AktivFitNumericStyles.metricSmall,
                color = extendedColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = extendedColors.glassBorder)
        Spacer(modifier = Modifier.height(10.dp))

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
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Selesai",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
            Text(
                text = if (session.finishedAt > 0L) {
                    "${formatIndonesianDateTime(session.finishedAt)} (${formatIndonesianTime(session.finishedAt)})"
                        .substringBefore(" (")
                } else {
                    "-"
                },
                style = AktivFitNumericStyles.metricSmall,
                color = extendedColors.textPrimary
            )
        }
    }
}

internal fun previewSampleGpsWorkout(): WorkoutSession = WorkoutSession(
    id = "preview-gps-1",
    userId = "preview-user",
    sportName = "Lari Pagi",
    isOutdoor = true,
    durationSeconds = 2145L,
    distanceMeters = 5420.0,
    avgPaceSecPerKm = 395,
    caloriesBurned = 368,
    avgHeartRate = 152,
    routePoints = listOf(
        RoutePoint(-6.2088, 106.8456, 1796511600000L),
        RoutePoint(-6.2072, 106.8471, 1796512200000L),
        RoutePoint(-6.2055, 106.8490, 1796513000000L)
    ),
    source = WorkoutSource.GPS_TRACKING,
    startedAt = 1796511600000L,
    finishedAt = 1796513745000L,
    isSyncedToCloud = true
)

@Preview(
    name = "WorkoutDetailScreen - Light",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_NO
)
@Composable
private fun WorkoutDetailScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WorkoutDetailScreenContent(
                uiState = WorkoutDetailUiState(
                    isLoading = false,
                    session = previewSampleGpsWorkout()
                ),
                onNavigateBack = {},
                onConfirmDelete = {}
            )
        }
    }
}

@Preview(
    name = "WorkoutDetailScreen - Dark",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_YES
)
@Composable
private fun WorkoutDetailScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WorkoutDetailScreenContent(
                uiState = WorkoutDetailUiState(
                    isLoading = false,
                    session = previewSampleGpsWorkout()
                ),
                onNavigateBack = {},
                onConfirmDelete = {}
            )
        }
    }
}

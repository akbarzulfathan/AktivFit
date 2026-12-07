package com.example.aktivfit.ui.screens.workout

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration as AndroidConfiguration
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

private const val OSMDROID_USER_AGENT = "AktivFitSportTracker/1.0"
private val DEFAULT_INITIAL_GEO_POINT = GeoPoint(-6.2088, 106.8456) // Jakarta (fallback aman sebelum sinyal GPS)
private const val DEFAULT_INITIAL_ZOOM = 15.0
private const val ACTIVE_TRACKING_ZOOM = 17.2

private val AktivFitOsmStandardTileSource = XYTileSource(
    "AktivFitOsmStandard",
    0,
    19,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors"
)

/**
 * Holder internal untuk menjaga satu instance [Polyline] dan [Marker] yang dipakai ulang
 * pada [MapView] sehingga tidak ada penumpukan `overlays.add(...)` di setiap rekomposisi
 * serta mencegah pemanggilan API pada [MapView] yang sudah dilepas.
 */
private class OsmOverlayHolder(
    val mapView: MapView,
    val routePolyline: Polyline,
    val currentLocationMarker: Marker
) {
    var hasCenteredOnFirstFix: Boolean = false
    var lastHandledRecenterToken: Int = 0
    var lastAppliedDarkMode: Boolean? = null
    var lastAppliedAccentColor: Int = 0
    var isReleased: Boolean = false
}

/**
 * Komponen peta OpenStreetMap reusable berbasis `osmdroid` untuk menampilkan rute pelacakan
 * secara real-time, penanda posisi terkini, tombol recenter, serta dukungan otomatis Light/Dark Mode.
 *
 * Saat dijalankan pada Compose Preview (`LocalInspectionMode.current == true`), komponen otomatis
 * merender placeholder peta yang rapi agar Preview Android Studio tidak crash.
 */
@Composable
fun OsmWorkoutMap(
    routePoints: List<RoutePoint>,
    isGpsSignalReady: Boolean,
    autoFollowLocation: Boolean,
    recenterToken: Int,
    onRecenterClick: () -> Unit,
    onUserPanMap: () -> Unit,
    modifier: Modifier = Modifier,
    currentLocation: RoutePoint? = null
) {
    val extendedColors = AktivFitTheme.colors
    val isDarkTheme = extendedColors.isDark
    val accentTealArgb = extendedColors.accentTeal.toArgb()
    val markerBorderArgb = extendedColors.cardSurface.toArgb()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(extendedColors.cardSurface)
            .border(
                width = 1.dp,
                color = extendedColors.glassBorder,
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        if (LocalInspectionMode.current) {
            OsmPreviewPlaceholder(modifier = Modifier.fillMaxSize())
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var overlayHolder by remember { mutableStateOf<OsmOverlayHolder?>(null) }

            // Hanya kelola onResume / onPause di sini; onDetach hanya dijalankan di onRelease AndroidView
            DisposableEffect(lifecycleOwner, overlayHolder) {
                val holder = overlayHolder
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
                    createConfiguredMapView(
                        context = context,
                        accentTealArgb = accentTealArgb,
                        markerBorderArgb = markerBorderArgb,
                        isDarkTheme = isDarkTheme,
                        onUserPanMap = onUserPanMap
                    ).also { holder ->
                        overlayHolder = holder
                    }.mapView
                },
                update = { mapView ->
                    val holder = overlayHolder ?: return@AndroidView
                    if (holder.isReleased) return@AndroidView

                    // 1. Pastikan tile source tetap AktivFitOsmStandard tanpa reload berulang
                    runCatching {
                        if (mapView.tileProvider?.tileSource?.name() != AktivFitOsmStandardTileSource.name()) {
                            mapView.setTileSource(AktivFitOsmStandardTileSource)
                        }
                    }

                    // 2. Adaptasi filter warna tile untuk Dark Mode / Light Mode
                    if (holder.lastAppliedDarkMode != isDarkTheme) {
                        runCatching {
                            mapView.overlayManager.tilesOverlay.setColorFilter(
                                if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
                            )
                        }
                        holder.lastAppliedDarkMode = isDarkTheme
                    }

                    // 2. Perbarui warna Polyline & ikon Marker bila tema berubah
                    if (holder.lastAppliedAccentColor != accentTealArgb) {
                        runCatching {
                            holder.routePolyline.outlinePaint.color = accentTealArgb
                            holder.currentLocationMarker.icon = createLocationDotDrawable(
                                context = mapView.context,
                                fillColorArgb = accentTealArgb,
                                strokeColorArgb = markerBorderArgb
                            )
                        }
                        holder.lastAppliedAccentColor = accentTealArgb
                    }

                    // 3. Perbarui titik rute (aman meski kosong) & posisi marker terkini
                    val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                    runCatching {
                        holder.routePolyline.setPoints(geoPoints)
                    }

                    val activePoint = geoPoints.lastOrNull()
                        ?: currentLocation?.let { GeoPoint(it.latitude, it.longitude) }
                    val recenterRequested = recenterToken != holder.lastHandledRecenterToken

                    if (activePoint != null) {
                        runCatching {
                            holder.currentLocationMarker.position = activePoint
                            holder.currentLocationMarker.isEnabled = true
                        }

                        when {
                            !holder.hasCenteredOnFirstFix -> {
                                holder.hasCenteredOnFirstFix = true
                                holder.lastHandledRecenterToken = recenterToken
                                moveCameraSafely(
                                    holder = holder,
                                    target = activePoint,
                                    zoom = ACTIVE_TRACKING_ZOOM,
                                    animate = false
                                )
                            }

                            recenterRequested -> {
                                holder.lastHandledRecenterToken = recenterToken
                                moveCameraSafely(
                                    holder = holder,
                                    target = activePoint,
                                    zoom = ACTIVE_TRACKING_ZOOM,
                                    animate = true
                                )
                            }

                            autoFollowLocation -> {
                                moveCameraSafely(
                                    holder = holder,
                                    target = activePoint,
                                    zoom = null,
                                    animate = true
                                )
                            }
                        }
                    } else {
                        runCatching {
                            holder.currentLocationMarker.isEnabled = false
                        }
                        if (recenterRequested) {
                            holder.lastHandledRecenterToken = recenterToken
                            moveCameraSafely(
                                holder = holder,
                                target = DEFAULT_INITIAL_GEO_POINT,
                                zoom = DEFAULT_INITIAL_ZOOM,
                                animate = true
                            )
                        }
                    }

                    runCatching { mapView.invalidate() }
                },
                onRelease = { mapView ->
                    overlayHolder?.isReleased = true
                    overlayHolder = null
                    runCatching {
                        mapView.onPause()
                        mapView.onDetach()
                    }
                }
            )
        }

        // Badge indikator sinyal GPS di kiri atas peta
        GpsSignalBadge(
            isGpsSignalReady = isGpsSignalReady,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )

        // Tombol recenter kamera di kanan bawah peta
        FilledTonalIconButton(
            onClick = onRecenterClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(44.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = extendedColors.glassSurfaceHighlight,
                contentColor = if (autoFollowLocation) {
                    extendedColors.accentTeal
                } else {
                    extendedColors.textPrimary
                }
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = "Pusatkan lokasi",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Menggerakkan kamera [MapView] secara aman di Main Thread hanya ketika [MapView] masih aktif
 * dan sudah terpasang ke jendela (`isAttachedToWindow`).
 */
private fun moveCameraSafely(
    holder: OsmOverlayHolder,
    target: GeoPoint,
    zoom: Double?,
    animate: Boolean
) {
    val mapView = holder.mapView
    mapView.post {
        if (holder.isReleased || !mapView.isAttachedToWindow) return@post
        runCatching {
            val controller = mapView.controller ?: return@runCatching
            if (animate) {
                if (zoom != null) {
                    controller.animateTo(target, zoom, 450L)
                } else {
                    controller.animateTo(target)
                }
            } else {
                if (zoom != null) {
                    controller.setZoom(zoom)
                }
                controller.setCenter(target)
            }
            mapView.invalidate()
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
private fun createConfiguredMapView(
    context: Context,
    accentTealArgb: Int,
    markerBorderArgb: Int,
    isDarkTheme: Boolean,
    onUserPanMap: () -> Unit
): OsmOverlayHolder {
    // Pastikan User-Agent osmdroid unik, tanpa "com.example" maupun "osmdroid"
    val osmConfig = Configuration.getInstance()
    val currentUa = osmConfig.userAgentValue
    if (currentUa.isNullOrBlank() ||
        currentUa.contains("com.example", ignoreCase = true) ||
        currentUa.contains("osmdroid", ignoreCase = true)
    ) {
        osmConfig.userAgentValue = OSMDROID_USER_AGENT
    }

    val density = context.resources.displayMetrics.density
    val mapView = MapView(context).apply {
        // WAJIB false pada Jetpack Compose AndroidView agar transisi NavHost tidak memicu
        // self-destroy (mWriter=null / Polyline mOutline=null) saat view sementara ter-detach.
        setDestroyMode(false)
        setUseDataConnection(true)
        setTileSource(AktivFitOsmStandardTileSource)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isTilesScaledToDpi = true
        minZoomLevel = 4.0
        maxZoomLevel = 19.0
        controller.setZoom(DEFAULT_INITIAL_ZOOM)
        controller.setCenter(DEFAULT_INITIAL_GEO_POINT)
        overlayManager.tilesOverlay.setColorFilter(
            if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
        )
        // Deteksi geseran manual oleh jari pengguna tanpa terpicu oleh animateTo programatik
        setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_MOVE) {
                onUserPanMap()
            }
            false
        }
        onResume()
    }

    val routePolyline = Polyline(mapView).apply {
        outlinePaint.color = accentTealArgb
        outlinePaint.strokeWidth = 6f * density
        outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
        outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
        outlinePaint.isAntiAlias = true
    }

    val locationMarker = Marker(mapView).apply {
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        title = "Posisi Anda"
        infoWindow = null
        icon = createLocationDotDrawable(
            context = context,
            fillColorArgb = accentTealArgb,
            strokeColorArgb = markerBorderArgb
        )
        isEnabled = false
    }

    // Daftarkan satu kali saja saat factory agar overlay tidak pernah terduplikasi
    mapView.overlays.add(routePolyline)
    mapView.overlays.add(locationMarker)

    return OsmOverlayHolder(
        mapView = mapView,
        routePolyline = routePolyline,
        currentLocationMarker = locationMarker
    ).apply {
        lastAppliedDarkMode = isDarkTheme
        lastAppliedAccentColor = accentTealArgb
    }
}

private fun createLocationDotDrawable(
    context: Context,
    fillColorArgb: Int,
    strokeColorArgb: Int
): GradientDrawable {
    val density = context.resources.displayMetrics.density
    val diameterPx = (18f * density).toInt().coerceAtLeast(16)
    val strokePx = (3f * density).toInt().coerceAtLeast(2)
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColorArgb)
        setStroke(strokePx, strokeColorArgb)
        setSize(diameterPx, diameterPx)
    }
}

@Composable
private fun GpsSignalBadge(
    isGpsSignalReady: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val statusColor = if (isGpsSignalReady) {
        extendedColors.statusPositive
    } else {
        extendedColors.statusWarning
    }
    val statusBg = if (isGpsSignalReady) {
        extendedColors.statusPositiveContainer
    } else {
        extendedColors.statusWarningContainer
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(extendedColors.glassSurfaceHighlight)
            .border(
                width = 1.dp,
                color = extendedColors.glassBorder,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(statusBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isGpsSignalReady) {
                    Icons.Rounded.GpsFixed
                } else {
                    Icons.Rounded.GpsNotFixed
                },
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = if (isGpsSignalReady) "GPS Terkunci" else "Mencari Sinyal GPS...",
            style = AktivFitNumericStyles.badgeLabel,
            color = extendedColors.textPrimary
        )
    }
}

@Composable
private fun OsmPreviewPlaceholder(
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val gridColor = extendedColors.chartGridLine
    val accentTeal = extendedColors.accentTeal
    val glowTeal = extendedColors.accentTealGlow
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
    val markerBorder = extendedColors.cardSurface

    Box(
        modifier = modifier.background(surfaceBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += step
            }

            // Simulasi garis rute Polyline aksen Teal
            val routePath = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.72f)
                lineTo(size.width * 0.34f, size.height * 0.54f)
                lineTo(size.width * 0.52f, size.height * 0.58f)
                lineTo(size.width * 0.68f, size.height * 0.36f)
                lineTo(size.width * 0.76f, size.height * 0.28f)
            }
            drawPath(
                path = routePath,
                color = accentTeal,
                style = Stroke(
                    width = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val endPoint = Offset(size.width * 0.76f, size.height * 0.28f)
            drawCircle(color = glowTeal, radius = 16.dp.toPx(), center = endPoint)
            drawCircle(color = markerBorder, radius = 9.dp.toPx(), center = endPoint)
            drawCircle(color = accentTeal, radius = 6.dp.toPx(), center = endPoint)
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(extendedColors.glassSurfaceHighlight)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "OpenStreetMap (osmdroid)",
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Preview(
    name = "OsmWorkoutMap - Light",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_NO
)
@Composable
private fun OsmWorkoutMapLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            val recenter = remember { mutableIntStateOf(0) }
            OsmWorkoutMap(
                routePoints = emptyList(),
                isGpsSignalReady = true,
                autoFollowLocation = true,
                recenterToken = recenter.intValue,
                onRecenterClick = {},
                onUserPanMap = {},
                modifier = Modifier
                    .padding(16.dp)
                    .height(260.dp)
            )
        }
    }
}

@Preview(
    name = "OsmWorkoutMap - Dark",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_YES
)
@Composable
private fun OsmWorkoutMapDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            val recenter = remember { mutableIntStateOf(0) }
            OsmWorkoutMap(
                routePoints = emptyList(),
                isGpsSignalReady = false,
                autoFollowLocation = true,
                recenterToken = recenter.intValue,
                onRecenterClick = {},
                onUserPanMap = {},
                modifier = Modifier
                    .padding(16.dp)
                    .height(260.dp)
            )
        }
    }
}

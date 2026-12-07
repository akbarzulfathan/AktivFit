package com.example.aktivfit.ui.screens.explore

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration as AndroidConfiguration
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueSource
import com.example.aktivfit.ui.theme.AktivFitTheme
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val OSMDROID_USER_AGENT = "AktivFitSportTracker/1.0"
private val DEFAULT_EXPLORE_GEO_POINT = GeoPoint(-6.2088, 106.8456)
private const val DEFAULT_EXPLORE_ZOOM = 14.5
private const val FOCUSED_VENUE_ZOOM = 16.0
private const val MIN_VIEWPORT_RADIUS_METERS = 3000
private const val MAX_VIEWPORT_RADIUS_METERS = 10_000
private const val DEFAULT_VIEWPORT_RADIUS_METERS = 5000
private const val PROGRAMMATIC_CAMERA_COOLDOWN_MS = 850L

private val AktivFitExploreTileSource = XYTileSource(
    "AktivFitOsmStandard",
    0,
    19,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors"
)

/**
 * Holder internal untuk menjaga instance [MapView], [Polyline] rute, [Marker] posisi pengguna,
 * daftar [Marker] venue terpisah, serta status gestur manual pengguna agar tombol
 * "Telusuri area ini" hanya terpanggil oleh geseran/zoom manual pengguna.
 */
private class ExploreOsmHolder(
    val mapView: MapView,
    val routePolyline: Polyline,
    val userLocationMarker: Marker
) {
    val venueMarkers: MutableList<Marker> = mutableListOf()
    var lastAppliedDarkMode: Boolean? = null
    var lastAppliedThemeSignature: Int = 0
    var lastRenderedVenueKey: String = ""
    var lastRenderedRouteKey: String = ""
    var hasInitializedCamera: Boolean = false
    var lastHandledRecenterToken: Int = 0
    var lastHandledFocusVenueToken: Int = 0
    var lastHandledFocusRouteToken: Int = 0
    var defaultVenuePinDrawable: Drawable? = null
    var selectedVenuePinDrawable: Drawable? = null
    var isReleased: Boolean = false

    // Status deteksi geseran manual pengguna (untuk fitur "Telusuri area ini")
    var isFingerDown: Boolean = false
    var touchDownX: Float = 0f
    var touchDownY: Float = 0f
    var userGestureArmed: Boolean = false
    var ignoreProgrammaticUntilMs: Long = 0L
    var onUserMovedMapCallback: (Double, Double, Int) -> Unit = { _, _, _ -> }
}

/**
 * Komponen peta OpenStreetMap interaktif berbasis `osmdroid` untuk layar Eksplorasi Lapangan.
 * Menerapkan seluruh pengaman stabilitas Jetpack Compose AndroidView:
 * - `setDestroyMode(false)` & `onDetach()` hanya pada `onRelease`
 * - Dark mode adaptif dengan `TilesOverlay.INVERT_COLORS`
 * - Seluruh pembaruan overlay & kamera dijalankan di `mapView.post` + `runCatching` dengan guard
 *   `!isReleased && isAttachedToWindow`
 * - `setOnMarkerClickListener` mengembalikan `true` agar InfoWindow putih bawaan tidak muncul
 * - Deteksi pergerakan peta manual (`MapListener` + `MotionEvent`) untuk fitur "Telusuri area ini".
 */
@Composable
fun OsmExploreMap(
    userLocation: RoutePoint,
    venues: List<SportVenue>,
    selectedVenueId: String?,
    routePoints: List<RoutePoint>,
    recenterToken: Int,
    focusVenueToken: Int,
    focusRouteToken: Int,
    onVenueMarkerClick: (SportVenue) -> Unit,
    onRecenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onUserMovedMap: (centerLat: Double, centerLon: Double, estimatedRadiusMeters: Int) -> Unit = { _, _, _ -> },
    showRecenterButton: Boolean = true
) {
    val extendedColors = AktivFitTheme.colors
    val isDarkTheme = extendedColors.isDark
    val accentTealArgb = extendedColors.accentTeal.toArgb()
    val highlightRoseArgb = extendedColors.heartRateRose.toArgb()
    val markerBorderArgb = extendedColors.cardSurface.toArgb()
    val latestOnVenueMarkerClick by rememberUpdatedState(onVenueMarkerClick)
    val latestOnUserMovedMap by rememberUpdatedState(onUserMovedMap)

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
            OsmExplorePreviewPlaceholder(
                hasRoute = routePoints.size >= 2,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var holderState by remember { mutableStateOf<ExploreOsmHolder?>(null) }

            // Hanya kelola onResume / onPause di sini; onDetach hanya dijalankan di onRelease AndroidView
            DisposableEffect(lifecycleOwner, holderState) {
                val holder = holderState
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
                    createExploreMapHolder(
                        context = context,
                        initialLocation = userLocation,
                        accentTealArgb = accentTealArgb,
                        highlightRoseArgb = highlightRoseArgb,
                        markerBorderArgb = markerBorderArgb,
                        isDarkTheme = isDarkTheme,
                        onUserMovedMap = { lat, lon, radius ->
                            latestOnUserMovedMap(lat, lon, radius)
                        }
                    ).also { createdHolder ->
                        holderState = createdHolder
                    }.mapView
                },
                update = { mapView ->
                    val holder = holderState ?: return@AndroidView
                    if (holder.isReleased) return@AndroidView

                    holder.onUserMovedMapCallback = latestOnUserMovedMap

                    val venuesSnapshot = venues.toList()
                    val routeSnapshot = routePoints.toList()
                    val selectedIdSnapshot = selectedVenueId
                    val userGeoPoint = GeoPoint(userLocation.latitude, userLocation.longitude)
                    val themeSignature = 31 * accentTealArgb + 17 * highlightRoseArgb + markerBorderArgb

                    mapView.post {
                        if (holder.isReleased || !mapView.isAttachedToWindow) return@post
                        runCatching {
                            // 1. Pastikan tile source tetap konsisten tanpa reload berulang
                            if (mapView.tileProvider?.tileSource?.name() != AktivFitExploreTileSource.name()) {
                                mapView.setTileSource(AktivFitExploreTileSource)
                            }

                            // 2. Adaptasi filter warna Dark / Light Mode
                            if (holder.lastAppliedDarkMode != isDarkTheme) {
                                mapView.overlayManager.tilesOverlay.setColorFilter(
                                    if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
                                )
                                holder.lastAppliedDarkMode = isDarkTheme
                            }

                            // 3. Perbarui warna overlay & cache ikon pin bila tema berubah
                            val themeChanged = holder.lastAppliedThemeSignature != themeSignature
                            if (themeChanged) {
                                holder.routePolyline.outlinePaint.color = accentTealArgb
                                holder.userLocationMarker.icon = createUserDotDrawable(
                                    context = mapView.context,
                                    fillColorArgb = accentTealArgb,
                                    strokeColorArgb = markerBorderArgb
                                )
                                holder.defaultVenuePinDrawable = createVenuePinDrawable(
                                    context = mapView.context,
                                    fillColorArgb = accentTealArgb,
                                    strokeColorArgb = markerBorderArgb,
                                    isSelected = false
                                )
                                holder.selectedVenuePinDrawable = createVenuePinDrawable(
                                    context = mapView.context,
                                    fillColorArgb = highlightRoseArgb,
                                    strokeColorArgb = markerBorderArgb,
                                    isSelected = true
                                )
                                holder.lastAppliedThemeSignature = themeSignature
                            }

                            // 4. Perbarui posisi marker pengguna (tanpa pernah menghapusnya)
                            holder.userLocationMarker.position = userGeoPoint
                            holder.userLocationMarker.isEnabled = true

                            // 5. Perbarui garis rute OSRM (tanpa menghapus overlay lain)
                            val routeKey = buildString {
                                append(routeSnapshot.size)
                                routeSnapshot.firstOrNull()?.let {
                                    append(':').append(it.latitude).append(',').append(it.longitude)
                                }
                                routeSnapshot.lastOrNull()?.let {
                                    append(':').append(it.latitude).append(',').append(it.longitude)
                                }
                            }
                            if (routeKey != holder.lastRenderedRouteKey) {
                                val routeGeoPoints = routeSnapshot.map {
                                    GeoPoint(it.latitude, it.longitude)
                                }
                                holder.routePolyline.setPoints(routeGeoPoints)
                                holder.lastRenderedRouteKey = routeKey
                            }

                            // 6. Perbarui marker venue secara aman tanpa menghapus marker pengguna/rute
                            val venueKey = buildString {
                                append(selectedIdSnapshot.orEmpty())
                                append('|')
                                for (venue in venuesSnapshot) {
                                    append(venue.id)
                                    append('@')
                                    append(venue.latitude)
                                    append(',')
                                    append(venue.longitude)
                                    append(';')
                                }
                            }
                            if (themeChanged || venueKey != holder.lastRenderedVenueKey) {
                                if (holder.venueMarkers.isNotEmpty()) {
                                    mapView.overlays.removeAll(holder.venueMarkers)
                                    holder.venueMarkers.clear()
                                }

                                // Pastikan marker terpilih digambar terakhir agar tampil di paling atas
                                val orderedVenues = venuesSnapshot.sortedBy {
                                    if (it.id == selectedIdSnapshot) 1 else 0
                                }
                                for (venue in orderedVenues) {
                                    val isSelected = venue.id == selectedIdSnapshot
                                    val marker = Marker(mapView).apply {
                                        position = GeoPoint(venue.latitude, venue.longitude)
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                        title = venue.name
                                        infoWindow = null
                                        icon = if (isSelected) {
                                            holder.selectedVenuePinDrawable
                                        } else {
                                            holder.defaultVenuePinDrawable
                                        }
                                        setOnMarkerClickListener { _, _ ->
                                            // Cegah klik marker dianggap sebagai geseran manual peta
                                            holder.userGestureArmed = false
                                            latestOnVenueMarkerClick(venue)
                                            // WAJIB true agar InfoWindow putih bawaan osmdroid tidak muncul
                                            true
                                        }
                                    }
                                    holder.venueMarkers.add(marker)
                                    mapView.overlays.add(marker)
                                }
                                holder.lastRenderedVenueKey = venueKey
                            }

                            // 7. Penanganan kamera programatik (selalu suppress trigger "Telusuri area ini")
                            val recenterRequested = recenterToken != holder.lastHandledRecenterToken
                            val focusVenueRequested = focusVenueToken != holder.lastHandledFocusVenueToken
                            val focusRouteRequested = focusRouteToken != holder.lastHandledFocusRouteToken

                            when {
                                !holder.hasInitializedCamera -> {
                                    holder.hasInitializedCamera = true
                                    holder.lastHandledRecenterToken = recenterToken
                                    holder.lastHandledFocusVenueToken = focusVenueToken
                                    holder.lastHandledFocusRouteToken = focusRouteToken
                                    suppressProgrammaticCameraMove(holder)
                                    mapView.controller?.setZoom(DEFAULT_EXPLORE_ZOOM)
                                    mapView.controller?.setCenter(userGeoPoint)
                                }

                                focusRouteRequested && routeSnapshot.size >= 2 -> {
                                    holder.lastHandledFocusRouteToken = focusRouteToken
                                    suppressProgrammaticCameraMove(holder)
                                    zoomToRouteSafely(
                                        mapView = mapView,
                                        routePoints = routeSnapshot,
                                        fallbackCenter = userGeoPoint
                                    )
                                }

                                focusVenueRequested -> {
                                    holder.lastHandledFocusVenueToken = focusVenueToken
                                    val targetVenue = venuesSnapshot.firstOrNull { it.id == selectedIdSnapshot }
                                    if (targetVenue != null) {
                                        suppressProgrammaticCameraMove(holder)
                                        mapView.controller?.animateTo(
                                            GeoPoint(targetVenue.latitude, targetVenue.longitude),
                                            FOCUSED_VENUE_ZOOM,
                                            420L
                                        )
                                    }
                                }

                                recenterRequested -> {
                                    holder.lastHandledRecenterToken = recenterToken
                                    suppressProgrammaticCameraMove(holder)
                                    mapView.controller?.animateTo(
                                        userGeoPoint,
                                        DEFAULT_EXPLORE_ZOOM,
                                        450L
                                    )
                                }
                            }

                            mapView.invalidate()
                        }
                    }
                },
                onRelease = { mapView ->
                    holderState?.isReleased = true
                    holderState?.venueMarkers?.clear()
                    holderState = null
                    runCatching {
                        mapView.onPause()
                        mapView.onDetach()
                    }
                }
            )
        }

        if (showRecenterButton) {
            FilledTonalIconButton(
                onClick = onRecenterClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(44.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extendedColors.glassSurfaceHighlight,
                    contentColor = extendedColors.accentTeal
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Pusatkan ke lokasi saya",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun suppressProgrammaticCameraMove(holder: ExploreOsmHolder) {
    holder.userGestureArmed = false
    holder.ignoreProgrammaticUntilMs = SystemClock.elapsedRealtime() + PROGRAMMATIC_CAMERA_COOLDOWN_MS
}

private fun notifyViewportMovedByUser(holder: ExploreOsmHolder) {
    val mapView = holder.mapView
    if (holder.isReleased || !mapView.isAttachedToWindow) return
    if (!holder.userGestureArmed) return
    if (SystemClock.elapsedRealtime() < holder.ignoreProgrammaticUntilMs) return

    runCatching {
        val center = mapView.mapCenter ?: return@runCatching
        val lat = center.latitude
        val lon = center.longitude
        if (!lat.isFinite() || !lon.isFinite()) return@runCatching

        val estimatedRadius = estimateViewportRadiusMeters(mapView)
        holder.onUserMovedMapCallback(lat, lon, estimatedRadius)
    }
}

/**
 * Mengestimasi radius area layar peta saat ini (dalam meter) dari [MapView.getBoundingBox],
 * dibatasi aman antara 3.000 m hingga 10.000 m agar query Overpass tetap cepat dan bebas timeout.
 */
private fun estimateViewportRadiusMeters(mapView: MapView): Int {
    return runCatching {
        if (mapView.width <= 0 || mapView.height <= 0) {
            return@runCatching DEFAULT_VIEWPORT_RADIUS_METERS
        }
        val box = mapView.boundingBox ?: return@runCatching DEFAULT_VIEWPORT_RADIUS_METERS
        val center = mapView.mapCenter ?: return@runCatching DEFAULT_VIEWPORT_RADIUS_METERS

        val latDist = FloatArray(1)
        val lonDist = FloatArray(1)
        Location.distanceBetween(center.latitude, center.longitude, box.latNorth, center.longitude, latDist)
        Location.distanceBetween(center.latitude, center.longitude, center.latitude, box.lonEast, lonDist)

        val rawRadius = max(latDist[0], lonDist[0]).roundToInt()
        rawRadius.coerceIn(MIN_VIEWPORT_RADIUS_METERS, MAX_VIEWPORT_RADIUS_METERS)
    }.getOrDefault(DEFAULT_VIEWPORT_RADIUS_METERS)
}

private fun zoomToRouteSafely(
    mapView: MapView,
    routePoints: List<RoutePoint>,
    fallbackCenter: GeoPoint
) {
    val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
    val boundingBox = runCatching { BoundingBox.fromGeoPointsSafe(geoPoints) }.getOrNull()
    val hasValidSize = mapView.width > 0 && mapView.height > 0
    val hasArea = boundingBox != null &&
        (boundingBox.latNorth > boundingBox.latSouth || boundingBox.lonEast > boundingBox.lonWest)

    if (hasValidSize && boundingBox != null && hasArea) {
        val paddingPx = (48f * mapView.resources.displayMetrics.density).toInt().coerceAtLeast(32)
        runCatching {
            mapView.zoomToBoundingBox(boundingBox, true, paddingPx)
        }.onFailure {
            mapView.controller?.animateTo(boundingBox.centerWithDateLine, DEFAULT_EXPLORE_ZOOM, 420L)
        }
    } else {
        val center = boundingBox?.centerWithDateLine ?: fallbackCenter
        mapView.controller?.animateTo(center, DEFAULT_EXPLORE_ZOOM, 420L)
    }
}

@SuppressLint("ClickableViewAccessibility")
private fun createExploreMapHolder(
    context: Context,
    initialLocation: RoutePoint,
    accentTealArgb: Int,
    highlightRoseArgb: Int,
    markerBorderArgb: Int,
    isDarkTheme: Boolean,
    onUserMovedMap: (Double, Double, Int) -> Unit
): ExploreOsmHolder {
    val osmConfig = Configuration.getInstance()
    val currentUa = osmConfig.userAgentValue
    if (currentUa.isNullOrBlank() ||
        currentUa.contains("com.example", ignoreCase = true) ||
        currentUa.contains("osmdroid", ignoreCase = true)
    ) {
        osmConfig.userAgentValue = OSMDROID_USER_AGENT
    }

    val density = context.resources.displayMetrics.density
    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    val initialPoint = if (initialLocation.latitude != 0.0 || initialLocation.longitude != 0.0) {
        GeoPoint(initialLocation.latitude, initialLocation.longitude)
    } else {
        DEFAULT_EXPLORE_GEO_POINT
    }

    val mapView = MapView(context).apply {
        setDestroyMode(false)
        setUseDataConnection(true)
        setTileSource(AktivFitExploreTileSource)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isTilesScaledToDpi = true
        minZoomLevel = 4.0
        maxZoomLevel = 19.0
        controller.setZoom(DEFAULT_EXPLORE_ZOOM)
        controller.setCenter(initialPoint)
        overlayManager.tilesOverlay.setColorFilter(
            if (isDarkTheme) TilesOverlay.INVERT_COLORS else null
        )
        onResume()
    }

    val routePolyline = Polyline(mapView).apply {
        outlinePaint.color = accentTealArgb
        outlinePaint.strokeWidth = 6f * density
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
        outlinePaint.isAntiAlias = true
    }

    val userMarker = Marker(mapView).apply {
        position = initialPoint
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        title = "Lokasi Anda"
        infoWindow = null
        icon = createUserDotDrawable(
            context = context,
            fillColorArgb = accentTealArgb,
            strokeColorArgb = markerBorderArgb
        )
        setOnMarkerClickListener { _, _ -> true }
    }

    // Tambahkan overlay dasar sekali saja di factory agar selalu terjaga saat filter venue berubah
    mapView.overlays.add(routePolyline)
    mapView.overlays.add(userMarker)

    val themeSignature = 31 * accentTealArgb + 17 * highlightRoseArgb + markerBorderArgb
    val holder = ExploreOsmHolder(
        mapView = mapView,
        routePolyline = routePolyline,
        userLocationMarker = userMarker
    ).apply {
        lastAppliedDarkMode = isDarkTheme
        lastAppliedThemeSignature = themeSignature
        onUserMovedMapCallback = onUserMovedMap
        ignoreProgrammaticUntilMs = SystemClock.elapsedRealtime() + PROGRAMMATIC_CAMERA_COOLDOWN_MS
        defaultVenuePinDrawable = createVenuePinDrawable(
            context = context,
            fillColorArgb = accentTealArgb,
            strokeColorArgb = markerBorderArgb,
            isSelected = false
        )
        selectedVenuePinDrawable = createVenuePinDrawable(
            context = context,
            fillColorArgb = highlightRoseArgb,
            strokeColorArgb = markerBorderArgb,
            isSelected = true
        )
    }

    // Deteksi sentuhan & geseran manual pengguna (ACTION_MOVE / ACTION_UP) agar kamera otomatis tidak memicu tombol
    mapView.setOnTouchListener { _, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                holder.isFingerDown = true
                holder.touchDownX = event.x
                holder.touchDownY = event.y
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                holder.isFingerDown = true
                holder.userGestureArmed = true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!holder.userGestureArmed) {
                    val movedEnough = abs(event.x - holder.touchDownX) > touchSlop ||
                        abs(event.y - holder.touchDownY) > touchSlop ||
                        event.pointerCount > 1
                    if (movedEnough) {
                        holder.userGestureArmed = true
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                holder.isFingerDown = false
                if (holder.userGestureArmed) {
                    mapView.postDelayed(
                        {
                            if (!holder.isFingerDown) {
                                notifyViewportMovedByUser(holder)
                            }
                        },
                        260L
                    )
                }
            }
        }
        false
    }

    // Dengarkan perubahan scroll & zoom peta dengan debounce agar tidak membanjiri state
    mapView.addMapListener(
        DelayedMapListener(
            object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    notifyViewportMovedByUser(holder)
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    notifyViewportMovedByUser(holder)
                    return false
                }
            },
            250L
        )
    )

    return holder
}

private fun createUserDotDrawable(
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

/**
 * Menggambar ikon pin lokasi bergaya modern minimalis untuk marker lapangan olahraga.
 * Marker terpilih digambar lebih besar dan kontras agar mudah dikenali di peta.
 */
private fun createVenuePinDrawable(
    context: Context,
    fillColorArgb: Int,
    strokeColorArgb: Int,
    isSelected: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val widthDp = if (isSelected) 36f else 28f
    val heightDp = if (isSelected) 44f else 34f
    val widthPx = (widthDp * density).toInt().coerceAtLeast(24)
    val heightPx = (heightDp * density).toInt().coerceAtLeast(30)

    val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val centerX = widthPx / 2f
    val headRadius = widthPx * 0.40f
    val headCenterY = headRadius + 2f * density
    val tipY = heightPx - 2f * density

    val pinPath = AndroidPath().apply {
        moveTo(centerX, tipY)
        cubicTo(
            centerX - headRadius * 0.45f,
            headCenterY + headRadius * 1.1f,
            centerX - headRadius,
            headCenterY + headRadius * 0.45f,
            centerX - headRadius,
            headCenterY
        )
        arcTo(
            centerX - headRadius,
            headCenterY - headRadius,
            centerX + headRadius,
            headCenterY + headRadius,
            180f,
            180f,
            false
        )
        cubicTo(
            centerX + headRadius,
            headCenterY + headRadius * 0.45f,
            centerX + headRadius * 0.45f,
            headCenterY + headRadius * 1.1f,
            centerX,
            tipY
        )
        close()
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColorArgb
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.6f else 2.0f) * density
        color = strokeColorArgb
        strokeJoin = Paint.Join.ROUND
    }
    val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = strokeColorArgb
    }

    canvas.drawPath(pinPath, fillPaint)
    canvas.drawPath(pinPath, strokePaint)
    canvas.drawCircle(centerX, headCenterY, headRadius * 0.34f, innerDotPaint)

    return bitmap.toDrawable(context.resources)
}

@Composable
private fun OsmExplorePreviewPlaceholder(
    hasRoute: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val gridColor = extendedColors.chartGridLine
    val accentTeal = extendedColors.accentTeal
    val glowTeal = extendedColors.accentTealGlow
    val roseHighlight = extendedColors.heartRateRose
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

            val userPos = Offset(size.width * 0.48f, size.height * 0.56f)
            val selectedPin = Offset(size.width * 0.72f, size.height * 0.34f)
            val pinA = Offset(size.width * 0.25f, size.height * 0.38f)
            val pinB = Offset(size.width * 0.66f, size.height * 0.72f)

            if (hasRoute) {
                val routePath = Path().apply {
                    moveTo(userPos.x, userPos.y)
                    lineTo(size.width * 0.54f, size.height * 0.44f)
                    lineTo(size.width * 0.65f, size.height * 0.42f)
                    lineTo(selectedPin.x, selectedPin.y)
                }
                drawPath(
                    path = routePath,
                    color = accentTeal,
                    style = Stroke(
                        width = 4.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            listOf(pinA, pinB).forEach { center ->
                drawCircle(color = markerBorder, radius = 9.dp.toPx(), center = center)
                drawCircle(color = accentTeal, radius = 6.5.dp.toPx(), center = center)
            }

            drawCircle(
                color = roseHighlight.copy(alpha = 0.24f),
                radius = 16.dp.toPx(),
                center = selectedPin
            )
            drawCircle(color = markerBorder, radius = 11.dp.toPx(), center = selectedPin)
            drawCircle(color = roseHighlight, radius = 8.dp.toPx(), center = selectedPin)

            drawCircle(color = glowTeal, radius = 15.dp.toPx(), center = userPos)
            drawCircle(color = markerBorder, radius = 8.dp.toPx(), center = userPos)
            drawCircle(color = accentTeal, radius = 5.5.dp.toPx(), center = userPos)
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
                text = "OpenStreetMap • Overpass & OSRM",
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
        }
    }
}

@Preview(
    name = "OsmExploreMap - Light",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_NO
)
@Composable
private fun OsmExploreMapLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OsmExploreMap(
                userLocation = RoutePoint(-6.2088, 106.8456),
                venues = listOf(
                    SportVenue(
                        id = "v1",
                        name = "Arena Futsal Senayan",
                        category = VenueCategory.FUTSAL,
                        latitude = -6.212,
                        longitude = 106.849,
                        address = "Jl. Asia Afrika",
                        sportType = "Futsal",
                        distanceMeters = 620.0,
                        isOpenHint = "Buka 06.00 - 22.00",
                        source = VenueSource.OSM
                    )
                ),
                selectedVenueId = "v1",
                routePoints = listOf(
                    RoutePoint(-6.2088, 106.8456),
                    RoutePoint(-6.212, 106.849)
                ),
                recenterToken = 0,
                focusVenueToken = 0,
                focusRouteToken = 0,
                onVenueMarkerClick = {},
                onRecenterClick = {},
                modifier = Modifier
                    .padding(16.dp)
                    .height(260.dp)
            )
        }
    }
}

@Preview(
    name = "OsmExploreMap - Dark",
    showBackground = true,
    uiMode = AndroidConfiguration.UI_MODE_NIGHT_YES
)
@Composable
private fun OsmExploreMapDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OsmExploreMap(
                userLocation = RoutePoint(-6.2088, 106.8456),
                venues = emptyList(),
                selectedVenueId = null,
                routePoints = emptyList(),
                recenterToken = 0,
                focusVenueToken = 0,
                focusRouteToken = 0,
                onVenueMarkerClick = {},
                onRecenterClick = {},
                modifier = Modifier
                    .padding(16.dp)
                    .height(260.dp)
            )
        }
    }
}

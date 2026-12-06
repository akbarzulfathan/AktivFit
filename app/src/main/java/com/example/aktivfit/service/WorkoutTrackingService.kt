package com.example.aktivfit.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.aktivfit.MainActivity
import com.example.aktivfit.R
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatElapsedTime
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Service pelacakan latihan real-time (Timer presisi + FusedLocationProviderClient GPS).
 *
 * Pengaman Android 14–15 (`targetSdk 35`):
 * - `startForegroundService()` & `ServiceCompat.startForeground(..., FOREGROUND_SERVICE_TYPE_LOCATION)`
 *   HANYA dipanggil bila izin lokasi sudah diberikan.
 * - Untuk mode Indoor tanpa izin lokasi, service dijalankan via `startService()` biasa tanpa
 *   `startForeground()` (hanya menampilkan notifikasi reguler bila `POST_NOTIFICATIONS` diizinkan)
 *   agar bebas `SecurityException` maupun `ForegroundServiceDidNotStartInTimeException`.
 */
@AndroidEntryPoint
class WorkoutTrackingService : Service() {

    @Inject
    lateinit var stateHolder: WorkoutTrackingStateHolder

    @Inject
    lateinit var fusedLocationClient: FusedLocationProviderClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var timerJob: Job? = null
    private var locationCallback: LocationCallback? = null
    private var isLocationUpdatesActive = false
    private var isRunningInForeground = false

    private var accumulatedElapsedMs: Long = 0L
    private var segmentStartRealtimeMs: Long = 0L
    private var totalDistanceMeters: Double = 0.0
    private var lastAcceptedPoint: RoutePoint? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sportName = intent.getStringExtra(EXTRA_SPORT_NAME).orEmpty().ifBlank { "Lari" }
                val isOutdoor = intent.getBooleanExtra(EXTRA_IS_OUTDOOR, true)
                val caloriesPerMin = intent.getIntExtra(EXTRA_CALORIES_PER_MIN, 8).coerceAtLeast(1)
                val startedAsForeground = intent.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false)
                handleStartWorkout(
                    sportName = sportName,
                    isOutdoor = isOutdoor,
                    caloriesPerMin = caloriesPerMin,
                    startedAsForeground = startedAsForeground
                )
            }

            ACTION_PAUSE -> handlePauseWorkout()
            ACTION_RESUME -> handleResumeWorkout()
            ACTION_FINISH -> handleFinishWorkout()
            ACTION_STOP_AND_RESET -> handleStopAndReset()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopLocationUpdates()
        timerJob?.cancel()
        timerJob = null
        clearNotifications()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleStartWorkout(
        sportName: String,
        isOutdoor: Boolean,
        caloriesPerMin: Int,
        startedAsForeground: Boolean
    ) {
        stopLocationUpdates()
        timerJob?.cancel()

        accumulatedElapsedMs = 0L
        segmentStartRealtimeMs = SystemClock.elapsedRealtime()
        totalDistanceMeters = 0.0
        lastAcceptedPoint = null

        stateHolder.markStarted(
            sportName = sportName,
            isOutdoor = isOutdoor,
            caloriesPerMinute = caloriesPerMin,
            startedAtMillis = System.currentTimeMillis()
        )

        val notification = buildTrackingNotification(stateHolder.state.value)
        if (startedAsForeground && hasLocationPermission(this)) {
            promoteToLocationForeground(notification)
        } else {
            isRunningInForeground = false
            postRegularNotificationIfPermitted(notification)
        }

        startPrecisionTimer()
        if (isOutdoor && hasLocationPermission(this)) {
            startLocationUpdates()
        }
    }

    private fun handlePauseWorkout() {
        if (stateHolder.state.value.status != WorkoutTrackingStatus.RUNNING) return

        accumulatedElapsedMs += (SystemClock.elapsedRealtime() - segmentStartRealtimeMs).coerceAtLeast(0L)
        timerJob?.cancel()
        timerJob = null
        stopLocationUpdates()

        stateHolder.markPaused()
        refreshNotification()
    }

    private fun handleResumeWorkout() {
        val current = stateHolder.state.value
        if (current.status != WorkoutTrackingStatus.PAUSED) return

        segmentStartRealtimeMs = SystemClock.elapsedRealtime()
        // Reset anchor agar tidak menjumlahkan garis lurus selama jeda
        lastAcceptedPoint = null

        stateHolder.markResumed()
        refreshNotification()

        startPrecisionTimer()
        if (current.isOutdoor && hasLocationPermission(this)) {
            startLocationUpdates()
        }
    }

    private fun handleFinishWorkout() {
        if (stateHolder.state.value.status == WorkoutTrackingStatus.RUNNING) {
            accumulatedElapsedMs += (SystemClock.elapsedRealtime() - segmentStartRealtimeMs).coerceAtLeast(0L)
            syncCurrentMetrics()
        }
        stopLocationUpdates()
        timerJob?.cancel()
        timerJob = null

        stateHolder.markFinished()
        stopServiceAndNotifications()
    }

    private fun handleStopAndReset() {
        stopLocationUpdates()
        timerJob?.cancel()
        timerJob = null

        accumulatedElapsedMs = 0L
        segmentStartRealtimeMs = 0L
        totalDistanceMeters = 0.0
        lastAcceptedPoint = null

        stateHolder.reset()
        stopServiceAndNotifications()
    }

    private fun startPrecisionTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                syncCurrentMetrics()
                refreshNotification()
                delay(TIMER_TICK_MS)
            }
        }
    }

    private fun syncCurrentMetrics() {
        val current = stateHolder.state.value
        val runningSegmentMs = if (current.status == WorkoutTrackingStatus.RUNNING) {
            (SystemClock.elapsedRealtime() - segmentStartRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        val totalElapsedSeconds = (accumulatedElapsedMs + runningSegmentMs) / 1000L
        val calories = ((totalElapsedSeconds / 60.0) * current.caloriesPerMinute)
            .roundToInt()
            .coerceAtLeast(0)
        val paceSecPerKm = calculatePaceSecPerKm(
            elapsedSeconds = totalElapsedSeconds,
            distanceMeters = totalDistanceMeters,
            isOutdoor = current.isOutdoor
        )
        stateHolder.updateTimerMetrics(
            elapsedSeconds = totalElapsedSeconds,
            caloriesBurned = calories,
            paceSecPerKm = paceSecPerKm
        )
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (isLocationUpdatesActive || !hasLocationPermission(this)) return

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            LOCATION_INTERVAL_MS
        )
            .setMinUpdateIntervalMillis(LOCATION_FASTEST_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_METERS)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    processIncomingLocation(location)
                }
            }
        }
        locationCallback = callback
        isLocationUpdatesActive = true

        // Ambil posisi awal cepat jika cukup akurat agar peta segera terpusat
        runCatching {
            fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                if (lastLoc != null &&
                    lastLoc.hasAccuracy() &&
                    lastLoc.accuracy <= INITIAL_LAST_LOCATION_ACCURACY_METERS &&
                    stateHolder.state.value.status == WorkoutTrackingStatus.RUNNING &&
                    stateHolder.state.value.routePoints.isEmpty()
                ) {
                    val now = System.currentTimeMillis()
                    val firstPoint = RoutePoint(
                        latitude = lastLoc.latitude,
                        longitude = lastLoc.longitude,
                        timestamp = now
                    )
                    lastAcceptedPoint = firstPoint
                    stateHolder.appendRoutePoint(
                        point = firstPoint,
                        totalDistanceMeters = totalDistanceMeters,
                        paceSecPerKm = stateHolder.state.value.currentPaceSecPerKm
                    )
                }
            }
        }

        runCatching {
            fusedLocationClient.requestLocationUpdates(
                request,
                callback,
                Looper.getMainLooper()
            )
        }.onFailure {
            isLocationUpdatesActive = false
            locationCallback = null
        }
    }

    private fun stopLocationUpdates() {
        val callback = locationCallback
        if (callback != null) {
            runCatching { fusedLocationClient.removeLocationUpdates(callback) }
        }
        locationCallback = null
        isLocationUpdatesActive = false
    }

    private fun processIncomingLocation(location: Location) {
        val currentState = stateHolder.state.value
        if (currentState.status != WorkoutTrackingStatus.RUNNING || !currentState.isOutdoor) return

        // Filter akurasi GPS agar tidak loncat/drift
        if (!location.hasAccuracy() || location.accuracy > MAX_ACCEPTABLE_ACCURACY_METERS) {
            return
        }

        stateHolder.markGpsReady()

        val now = if (location.time > 0L) location.time else System.currentTimeMillis()
        val incomingPoint = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            timestamp = now
        )

        val previous = lastAcceptedPoint
        if (previous == null) {
            lastAcceptedPoint = incomingPoint
            stateHolder.appendRoutePoint(
                point = incomingPoint,
                totalDistanceMeters = totalDistanceMeters,
                paceSecPerKm = currentState.currentPaceSecPerKm
            )
            return
        }

        val distanceResult = FloatArray(1)
        Location.distanceBetween(
            previous.latitude,
            previous.longitude,
            incomingPoint.latitude,
            incomingPoint.longitude,
            distanceResult
        )
        val deltaMeters = distanceResult[0]

        // Abaikan jitter kecil saat pengguna diam
        if (deltaMeters < MIN_MOVEMENT_DELTA_METERS) return

        // Filter loncatan GPS ekstrem yang tidak wajar
        val deltaSeconds = ((now - previous.timestamp).coerceAtLeast(1000L)) / 1000.0
        val impliedSpeedMps = deltaMeters / deltaSeconds
        if (deltaMeters > MAX_SINGLE_JUMP_METERS || impliedSpeedMps > MAX_PLAUSIBLE_SPEED_MPS) {
            return
        }

        totalDistanceMeters += deltaMeters
        lastAcceptedPoint = incomingPoint

        val updatedPace = calculatePaceSecPerKm(
            elapsedSeconds = currentState.elapsedSeconds,
            distanceMeters = totalDistanceMeters,
            isOutdoor = true
        )

        stateHolder.appendRoutePoint(
            point = incomingPoint,
            totalDistanceMeters = totalDistanceMeters,
            paceSecPerKm = updatedPace
        )
    }

    private fun calculatePaceSecPerKm(
        elapsedSeconds: Long,
        distanceMeters: Double,
        isOutdoor: Boolean
    ): Int {
        if (!isOutdoor || elapsedSeconds <= 0L || distanceMeters < MIN_DISTANCE_FOR_PACE_METERS) {
            return 0
        }
        val km = distanceMeters / 1000.0
        return (elapsedSeconds / km).roundToInt().coerceIn(60, 3600)
    }

    private fun promoteToLocationForeground(notification: Notification) {
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                foregroundType
            )
            isRunningInForeground = true
        }.onFailure {
            isRunningInForeground = false
            postRegularNotificationIfPermitted(notification)
        }
    }

    private fun refreshNotification() {
        val state = stateHolder.state.value
        if (state.status != WorkoutTrackingStatus.RUNNING &&
            state.status != WorkoutTrackingStatus.PAUSED
        ) {
            return
        }
        val notification = buildTrackingNotification(state)
        postRegularNotificationIfPermitted(notification)
    }

    @SuppressLint("MissingPermission")
    private fun postRegularNotificationIfPermitted(notification: Notification) {
        if (!hasNotificationPermission(this)) return
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun stopServiceAndNotifications() {
        if (isRunningInForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isRunningInForeground = false
        }
        clearNotifications()
        stopSelf()
    }

    private fun clearNotifications() {
        runCatching {
            NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Pelacakan Latihan AktivFit",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Menampilkan durasi, jarak, dan estimasi kalori saat sesi latihan berlangsung."
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildTrackingNotification(state: ActiveWorkoutState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPaused = state.status == WorkoutTrackingStatus.PAUSED
        val toggleAction = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (isPaused) "Lanjut" else "Jeda"
        val toggleIntent = Intent(this, WorkoutTrackingService::class.java).apply {
            action = toggleAction
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            REQ_TOGGLE_PAUSE,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusPrefix = if (isPaused) "Dijeda" else "Sedang Berjalan"
        val elapsedFormatted = formatElapsedTime(state.elapsedSeconds)
        val details = if (state.isOutdoor) {
            "$elapsedFormatted • ${formatDistanceKm(state.distanceMeters)} km • ${state.caloriesBurned} kcal"
        } else {
            "$elapsedFormatted • ${state.caloriesBurned} kcal"
        }

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${state.sportName} ($statusPrefix)")
            .setContentText(details)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(
                0,
                toggleLabel,
                togglePendingIntent
            )
            .build()
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "aktivfit_workout_channel"
        private const val NOTIFICATION_ID = 5001

        private const val REQ_OPEN_APP = 5100
        private const val REQ_TOGGLE_PAUSE = 5101

        const val ACTION_START = "com.example.aktivfit.service.ACTION_START"
        const val ACTION_PAUSE = "com.example.aktivfit.service.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.aktivfit.service.ACTION_RESUME"
        const val ACTION_FINISH = "com.example.aktivfit.service.ACTION_FINISH"
        const val ACTION_STOP_AND_RESET = "com.example.aktivfit.service.ACTION_STOP_AND_RESET"

        private const val EXTRA_SPORT_NAME = "extra_sport_name"
        private const val EXTRA_IS_OUTDOOR = "extra_is_outdoor"
        private const val EXTRA_CALORIES_PER_MIN = "extra_calories_per_min"
        private const val EXTRA_STARTED_AS_FOREGROUND = "extra_started_as_foreground"

        private const val TIMER_TICK_MS = 1_000L
        private const val LOCATION_INTERVAL_MS = 3_000L
        private const val LOCATION_FASTEST_INTERVAL_MS = 2_000L
        private const val MIN_UPDATE_DISTANCE_METERS = 2f
        private const val INITIAL_LAST_LOCATION_ACCURACY_METERS = 35f
        private const val MAX_ACCEPTABLE_ACCURACY_METERS = 25f
        private const val MIN_MOVEMENT_DELTA_METERS = 2.5f
        private const val MAX_SINGLE_JUMP_METERS = 120f
        private const val MAX_PLAUSIBLE_SPEED_MPS = 35.0
        private const val MIN_DISTANCE_FOR_PACE_METERS = 20.0

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun startWorkout(
            context: Context,
            sportName: String,
            isOutdoor: Boolean,
            caloriesPerMinute: Int
        ) {
            val useForegroundLocation = hasLocationPermission(context)
            val intent = Intent(context, WorkoutTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SPORT_NAME, sportName)
                putExtra(EXTRA_IS_OUTDOOR, isOutdoor)
                putExtra(EXTRA_CALORIES_PER_MIN, caloriesPerMinute)
                putExtra(EXTRA_STARTED_AS_FOREGROUND, useForegroundLocation)
            }
            if (useForegroundLocation) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                // Mode Indoor tanpa izin lokasi: jalankan service reguler agar aman di API 34–35
                context.startService(intent)
            }
        }

        fun pauseWorkout(context: Context) {
            sendCommand(context, ACTION_PAUSE)
        }

        fun resumeWorkout(context: Context) {
            sendCommand(context, ACTION_RESUME)
        }

        fun finishWorkout(context: Context) {
            sendCommand(context, ACTION_FINISH)
        }

        fun stopAndReset(context: Context) {
            sendCommand(context, ACTION_STOP_AND_RESET)
        }

        private fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, WorkoutTrackingService::class.java).apply {
                this.action = action
            }
            runCatching { context.startService(intent) }
        }
    }
}

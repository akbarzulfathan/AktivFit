package com.example.aktivfit.ui.screens.workout

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.domain.repository.WorkoutRepository
import com.example.aktivfit.service.WorkoutTrackingService
import com.example.aktivfit.service.WorkoutTrackingStateHolder
import com.example.aktivfit.service.WorkoutTrackingStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk [ActiveWorkoutScreen].
 * Mengamati [WorkoutTrackingStateHolder], mengontrol [WorkoutTrackingService], memuat posisi GPS
 * awal secara aman sebelum sesi dimulai, serta menyimpan sesi latihan ke Room & Firestore melalui
 * [WorkoutRepository].
 */
@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val stateHolder: WorkoutTrackingStateHolder,
    private val workoutRepository: WorkoutRepository,
    private val fusedLocationClient: FusedLocationProviderClient,
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val sportNameArg: String = savedStateHandle
        .get<String>(ARG_SPORT_NAME)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "Lari"

    private val caloriesPerMinArg: Int = savedStateHandle
        .get<Int>(ARG_CALORIES_PER_MIN)
        ?.coerceAtLeast(1)
        ?: 8

    private val isOutdoorArg: Boolean = savedStateHandle
        .get<Boolean>(ARG_IS_OUTDOOR)
        ?: true

    private var locationCancellationTokenSource: CancellationTokenSource? = null
    private var isFetchingInitialLocation: Boolean = false

    private val _uiState = MutableStateFlow(
        ActiveWorkoutUiState(
            workoutState = stateHolder.state.value,
            isLocationPermissionGranted = WorkoutTrackingService.hasLocationPermission(appContext),
            isNotificationPermissionGranted = WorkoutTrackingService.hasNotificationPermission(appContext)
        )
    )
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    init {
        stateHolder.prepareSession(
            sportName = sportNameArg,
            isOutdoor = isOutdoorArg,
            caloriesPerMinute = caloriesPerMinArg
        )
        observeTrackingState()
        if (isOutdoorArg && WorkoutTrackingService.hasLocationPermission(appContext)) {
            fetchOneShotLocation(showFeedbackIfUnavailable = false)
        }
    }

    override fun onCleared() {
        locationCancellationTokenSource?.cancel()
        locationCancellationTokenSource = null
        super.onCleared()
    }

    private fun observeTrackingState() {
        viewModelScope.launch {
            stateHolder.state.collect { activeState ->
                _uiState.update { current ->
                    current.copy(
                        workoutState = activeState,
                        showSummaryDialog = if (activeState.status == WorkoutTrackingStatus.FINISHED) {
                            true
                        } else {
                            current.showSummaryDialog
                        }
                    )
                }
            }
        }
    }

    fun refreshPermissionStatus() {
        val locationGranted = WorkoutTrackingService.hasLocationPermission(appContext)
        val notificationGranted = WorkoutTrackingService.hasNotificationPermission(appContext)
        _uiState.update { current ->
            current.copy(
                isLocationPermissionGranted = locationGranted,
                isNotificationPermissionGranted = notificationGranted
            )
        }
        val state = _uiState.value
        if (state.workoutState.isOutdoor && locationGranted && state.effectiveCurrentLocation == null) {
            fetchOneShotLocation(showFeedbackIfUnavailable = false)
        }
    }

    fun onPermissionsEvaluated(
        locationGranted: Boolean,
        notificationGranted: Boolean
    ) {
        _uiState.update { current ->
            current.copy(
                isLocationPermissionGranted = locationGranted,
                isNotificationPermissionGranted = notificationGranted,
                hasRequestedPermissions = true
            )
        }
        if (_uiState.value.workoutState.isOutdoor && locationGranted) {
            fetchOneShotLocation(showFeedbackIfUnavailable = false)
        }
    }

    fun onStartWorkout() {
        refreshPermissionStatus()
        val current = _uiState.value
        if (current.requiresLocationBeforeStart) return

        val state = current.workoutState
        WorkoutTrackingService.startWorkout(
            context = appContext,
            sportName = state.sportName.ifBlank { sportNameArg },
            isOutdoor = state.isOutdoor,
            caloriesPerMinute = state.caloriesPerMinute.coerceAtLeast(1)
        )
    }

    fun onPauseWorkout() {
        WorkoutTrackingService.pauseWorkout(appContext)
    }

    fun onResumeWorkout() {
        WorkoutTrackingService.resumeWorkout(appContext)
    }

    fun onRequestFinishWorkout() {
        _uiState.update { it.copy(showFinishConfirmDialog = true) }
    }

    fun onDismissFinishDialog() {
        _uiState.update { it.copy(showFinishConfirmDialog = false) }
    }

    fun onConfirmFinishWorkout() {
        _uiState.update {
            it.copy(
                showFinishConfirmDialog = false,
                showSummaryDialog = true
            )
        }
        WorkoutTrackingService.finishWorkout(appContext)
    }

    fun onRequestNavigateBack() {
        val current = _uiState.value
        when {
            current.isSaving -> return
            current.isSessionActive -> {
                _uiState.update { it.copy(showExitConfirmDialog = true) }
            }

            current.showSummaryDialog -> {
                _uiState.update { it.copy(showExitConfirmDialog = true) }
            }

            else -> {
                stateHolder.reset()
                _uiState.update { it.copy(isCompletedAndShouldClose = true) }
            }
        }
    }

    fun onDismissExitDialog() {
        _uiState.update { it.copy(showExitConfirmDialog = false) }
    }

    fun onConfirmExitAndDiscard() {
        WorkoutTrackingService.stopAndReset(appContext)
        stateHolder.reset()
        _uiState.update {
            it.copy(
                showExitConfirmDialog = false,
                showSummaryDialog = false,
                isCompletedAndShouldClose = true
            )
        }
    }

    fun onDiscardSummary() {
        WorkoutTrackingService.stopAndReset(appContext)
        stateHolder.reset()
        _uiState.update {
            it.copy(
                showSummaryDialog = false,
                saveErrorMessage = null,
                isCompletedAndShouldClose = true
            )
        }
    }

    fun onSaveWorkout() {
        val current = _uiState.value
        if (current.isSaving) return

        val snapshot = current.workoutState
        val finishedAt = System.currentTimeMillis()
        val startedAt = if (snapshot.startedAtMillis > 0L) {
            snapshot.startedAtMillis
        } else {
            (finishedAt - snapshot.elapsedSeconds * 1000L).coerceAtLeast(0L)
        }

        val session = WorkoutSession(
            sportName = snapshot.sportName.ifBlank { sportNameArg },
            isOutdoor = snapshot.isOutdoor,
            durationSeconds = snapshot.elapsedSeconds,
            distanceMeters = if (snapshot.isOutdoor) snapshot.distanceMeters else 0.0,
            avgPaceSecPerKm = if (snapshot.isOutdoor) snapshot.currentPaceSecPerKm else 0,
            caloriesBurned = snapshot.caloriesBurned,
            avgHeartRate = null,
            routePoints = if (snapshot.isOutdoor) snapshot.routePoints else emptyList(),
            source = if (snapshot.isOutdoor) WorkoutSource.GPS_TRACKING else WorkoutSource.INDOOR_TIMER,
            startedAt = startedAt,
            finishedAt = finishedAt
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveErrorMessage = null) }
            val result = workoutRepository.saveWorkout(session)
            result.fold(
                onSuccess = {
                    WorkoutTrackingService.stopAndReset(appContext)
                    stateHolder.reset()
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showSummaryDialog = false,
                            isCompletedAndShouldClose = true
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveErrorMessage = throwable.message
                                ?: "Gagal menyimpan sesi latihan. Silakan coba lagi."
                        )
                    }
                }
            )
        }
    }

    fun onRecenterMap() {
        val current = _uiState.value
        val activePoint = current.effectiveCurrentLocation
        if (activePoint != null) {
            _uiState.update { state ->
                state.copy(
                    autoFollowLocation = true,
                    recenterToken = state.recenterToken + 1
                )
            }
            return
        }

        // Belum ada titik GPS aktif: coba ambil lokasi secara aman, atau tampilkan Snackbar ramah
        fetchOneShotLocation(showFeedbackIfUnavailable = true)
    }

    fun onUserPanMap() {
        _uiState.update { current ->
            if (!current.autoFollowLocation) current else current.copy(autoFollowLocation = false)
        }
    }

    fun onClearSaveError() {
        _uiState.update { it.copy(saveErrorMessage = null) }
    }

    fun onSnackbarShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    @SuppressLint("MissingPermission")
    private fun fetchOneShotLocation(showFeedbackIfUnavailable: Boolean) {
        if (!WorkoutTrackingService.hasLocationPermission(appContext)) {
            if (showFeedbackIfUnavailable) {
                emitGpsUnavailableFallback()
            }
            return
        }

        if (isFetchingInitialLocation && !showFeedbackIfUnavailable) return
        isFetchingInitialLocation = true

        runCatching {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { lastLoc ->
                    if (lastLoc != null) {
                        isFetchingInitialLocation = false
                        applyAcquiredLocation(lastLoc, triggerRecenter = true)
                    } else {
                        requestFreshCurrentLocation(showFeedbackIfUnavailable)
                    }
                }
                .addOnFailureListener {
                    requestFreshCurrentLocation(showFeedbackIfUnavailable)
                }
        }.onFailure {
            isFetchingInitialLocation = false
            if (showFeedbackIfUnavailable) {
                emitGpsUnavailableFallback()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestFreshCurrentLocation(showFeedbackIfUnavailable: Boolean) {
        if (!WorkoutTrackingService.hasLocationPermission(appContext)) {
            isFetchingInitialLocation = false
            if (showFeedbackIfUnavailable) {
                emitGpsUnavailableFallback()
            }
            return
        }

        locationCancellationTokenSource?.cancel()
        val tokenSource = CancellationTokenSource()
        locationCancellationTokenSource = tokenSource

        runCatching {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            )
                .addOnSuccessListener { currentLoc ->
                    isFetchingInitialLocation = false
                    if (currentLoc != null) {
                        applyAcquiredLocation(currentLoc, triggerRecenter = true)
                    } else if (showFeedbackIfUnavailable) {
                        emitGpsUnavailableFallback()
                    }
                }
                .addOnFailureListener {
                    isFetchingInitialLocation = false
                    if (showFeedbackIfUnavailable) {
                        emitGpsUnavailableFallback()
                    }
                }
        }.onFailure {
            isFetchingInitialLocation = false
            if (showFeedbackIfUnavailable) {
                emitGpsUnavailableFallback()
            }
        }
    }

    private fun applyAcquiredLocation(
        location: Location,
        triggerRecenter: Boolean
    ) {
        val point = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            timestamp = location.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        stateHolder.markGpsReady()
        _uiState.update { current ->
            current.copy(
                previewLocation = point,
                autoFollowLocation = true,
                recenterToken = if (triggerRecenter) current.recenterToken + 1 else current.recenterToken
            )
        }
    }

    private fun emitGpsUnavailableFallback() {
        _uiState.update { current ->
            current.copy(
                autoFollowLocation = true,
                recenterToken = current.recenterToken + 1,
                snackbarMessage = GPS_UNAVAILABLE_MESSAGE
            )
        }
    }

    companion object {
        const val ARG_SPORT_NAME = "sportName"
        const val ARG_CALORIES_PER_MIN = "caloriesPerMin"
        const val ARG_IS_OUTDOOR = "isOutdoor"
        private const val GPS_UNAVAILABLE_MESSAGE =
            "Sinyal GPS belum ditemukan. Pastikan lokasi aktif."
    }
}

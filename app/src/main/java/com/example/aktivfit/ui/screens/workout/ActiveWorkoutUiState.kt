package com.example.aktivfit.ui.screens.workout

import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.service.ActiveWorkoutState
import com.example.aktivfit.service.WorkoutTrackingStatus

/**
 * Immutable UI State untuk layar pelacakan aktif [ActiveWorkoutScreen].
 */
data class ActiveWorkoutUiState(
    val workoutState: ActiveWorkoutState = ActiveWorkoutState(),
    val previewLocation: RoutePoint? = null,
    val isLocationPermissionGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = true,
    val hasRequestedPermissions: Boolean = false,
    val showFinishConfirmDialog: Boolean = false,
    val showExitConfirmDialog: Boolean = false,
    val showSummaryDialog: Boolean = false,
    val isSaving: Boolean = false,
    val saveErrorMessage: String? = null,
    val snackbarMessage: String? = null,
    val isCompletedAndShouldClose: Boolean = false,
    val autoFollowLocation: Boolean = true,
    val recenterToken: Int = 0
) {
    val isSessionActive: Boolean
        get() = workoutState.status == WorkoutTrackingStatus.RUNNING ||
            workoutState.status == WorkoutTrackingStatus.PAUSED

    val requiresLocationBeforeStart: Boolean
        get() = workoutState.isOutdoor && !isLocationPermissionGranted

    val effectiveCurrentLocation: RoutePoint?
        get() = workoutState.routePoints.lastOrNull() ?: previewLocation

    val isGpsReadyForDisplay: Boolean
        get() = workoutState.isGpsSignalReady || previewLocation != null
}

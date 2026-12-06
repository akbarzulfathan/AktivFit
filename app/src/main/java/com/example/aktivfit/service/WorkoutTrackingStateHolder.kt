package com.example.aktivfit.service

import com.example.aktivfit.domain.model.RoutePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Status siklus pelacakan sesi latihan aktif.
 */
enum class WorkoutTrackingStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

/**
 * State tunggal reaktif yang dibagikan antara [WorkoutTrackingService] dan `ActiveWorkoutViewModel`.
 */
data class ActiveWorkoutState(
    val status: WorkoutTrackingStatus = WorkoutTrackingStatus.IDLE,
    val sportName: String = "Lari",
    val isOutdoor: Boolean = true,
    val caloriesPerMinute: Int = 10,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentPaceSecPerKm: Int = 0,
    val caloriesBurned: Int = 0,
    val routePoints: List<RoutePoint> = emptyList(),
    val isGpsSignalReady: Boolean = false,
    val startedAtMillis: Long = 0L
)

/**
 * Pemegang state `@Singleton` yang di-inject Hilt agar komunikasi antara
 * [WorkoutTrackingService] dan `ActiveWorkoutViewModel` bersih dan reaktif tanpa Binder rumit.
 */
@Singleton
class WorkoutTrackingStateHolder @Inject constructor() {

    private val _state = MutableStateFlow(ActiveWorkoutState())
    val state: StateFlow<ActiveWorkoutState> = _state.asStateFlow()

    fun prepareSession(
        sportName: String,
        isOutdoor: Boolean,
        caloriesPerMinute: Int
    ) {
        val current = _state.value
        if (current.status == WorkoutTrackingStatus.RUNNING ||
            current.status == WorkoutTrackingStatus.PAUSED
        ) {
            return
        }
        _state.value = ActiveWorkoutState(
            status = WorkoutTrackingStatus.IDLE,
            sportName = sportName.ifBlank { "Olahraga" },
            isOutdoor = isOutdoor,
            caloriesPerMinute = caloriesPerMinute.coerceAtLeast(1)
        )
    }

    fun markStarted(
        sportName: String,
        isOutdoor: Boolean,
        caloriesPerMinute: Int,
        startedAtMillis: Long
    ) {
        _state.value = ActiveWorkoutState(
            status = WorkoutTrackingStatus.RUNNING,
            sportName = sportName.ifBlank { "Olahraga" },
            isOutdoor = isOutdoor,
            caloriesPerMinute = caloriesPerMinute.coerceAtLeast(1),
            elapsedSeconds = 0L,
            distanceMeters = 0.0,
            currentPaceSecPerKm = 0,
            caloriesBurned = 0,
            routePoints = emptyList(),
            isGpsSignalReady = !isOutdoor,
            startedAtMillis = startedAtMillis
        )
    }

    fun markPaused() {
        _state.update { current ->
            if (current.status == WorkoutTrackingStatus.RUNNING) {
                current.copy(status = WorkoutTrackingStatus.PAUSED)
            } else {
                current
            }
        }
    }

    fun markResumed() {
        _state.update { current ->
            if (current.status == WorkoutTrackingStatus.PAUSED) {
                current.copy(status = WorkoutTrackingStatus.RUNNING)
            } else {
                current
            }
        }
    }

    fun updateTimerMetrics(
        elapsedSeconds: Long,
        caloriesBurned: Int,
        paceSecPerKm: Int
    ) {
        _state.update { current ->
            current.copy(
                elapsedSeconds = elapsedSeconds,
                caloriesBurned = caloriesBurned,
                currentPaceSecPerKm = paceSecPerKm
            )
        }
    }

    fun markGpsReady() {
        _state.update { current ->
            if (current.isGpsSignalReady) current else current.copy(isGpsSignalReady = true)
        }
    }

    fun appendRoutePoint(
        point: RoutePoint,
        totalDistanceMeters: Double,
        paceSecPerKm: Int
    ) {
        _state.update { current ->
            current.copy(
                isGpsSignalReady = true,
                distanceMeters = totalDistanceMeters,
                currentPaceSecPerKm = paceSecPerKm,
                routePoints = current.routePoints + point
            )
        }
    }

    fun markFinished() {
        _state.update { current ->
            current.copy(status = WorkoutTrackingStatus.FINISHED)
        }
    }

    fun reset() {
        _state.value = ActiveWorkoutState()
    }
}

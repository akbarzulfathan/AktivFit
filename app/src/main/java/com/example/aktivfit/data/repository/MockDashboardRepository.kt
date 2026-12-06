package com.example.aktivfit.data.repository

import com.example.aktivfit.domain.model.DashboardSummary
import com.example.aktivfit.domain.model.HeartRateReading
import com.example.aktivfit.domain.repository.DashboardRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi sementara [DashboardRepository] berbasis data dummy realistis.
 * Akan digantikan oleh kombinasi Room + Firestore pada Sesi 8.
 */
@Singleton
class MockDashboardRepository @Inject constructor() : DashboardRepository {

    private val summaryFlow = MutableStateFlow(defaultDashboardSummary())

    override fun observeDashboardSummary(): Flow<DashboardSummary> = summaryFlow.asStateFlow()

    override suspend fun refreshDashboard() {
        delay(250L)
        summaryFlow.value = defaultDashboardSummary()
    }

    companion object {
        fun defaultDashboardSummary(): DashboardSummary = DashboardSummary(
            userName = "Raka",
            userInitials = "RK",
            greetingSubtitle = "Tetap bugar, setiap langkah kecil hari ini berarti besar!",
            smartwatchLabel = "Smartwatch Terkoneksi",
            smartwatchBatteryPercent = 82,
            isSmartwatchConnected = true,
            currentSteps = 10452,
            targetSteps = 12000,
            sleepDurationText = "7j 45m",
            sleepStatusBadge = "Baik",
            sleepSubtitle = "Target 8 jam",
            yogaDurationText = "45 m",
            yogaStatusBadge = "Tercapai",
            yogaSubtitle = "Mindfulness pagi",
            recoveryScorePercent = 82,
            recoveryStatusBadge = "Sangat Siap",
            recoverySubtitle = "Optimal berlatih",
            currentHeartRateBpm = 72,
            heartRateStatusBadge = "Normal",
            heartRateSubtitle = "Istirahat stabil",
            heartRateHistory = listOf(
                HeartRateReading(timeLabel = "06:00", bpm = 62),
                HeartRateReading(timeLabel = "08:30", bpm = 78),
                HeartRateReading(timeLabel = "10:00", bpm = 112),
                HeartRateReading(timeLabel = "12:30", bpm = 85),
                HeartRateReading(timeLabel = "15:00", bpm = 76),
                HeartRateReading(timeLabel = "18:00", bpm = 94),
                HeartRateReading(timeLabel = "21:00", bpm = 72)
            )
        )
    }
}

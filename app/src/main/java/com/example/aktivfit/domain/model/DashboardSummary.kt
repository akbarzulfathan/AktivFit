package com.example.aktivfit.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class HeartRateReading(
    val timeLabel: String,
    val bpm: Int
)

/**
 * Model domain murni untuk ringkasan metrik harian di layar Beranda (Dashboard).
 */
@Immutable
data class DashboardSummary(
    val userName: String,
    val userInitials: String,
    val greetingSubtitle: String,
    val smartwatchLabel: String,
    val smartwatchBatteryPercent: Int,
    val isSmartwatchConnected: Boolean,
    val currentSteps: Int,
    val targetSteps: Int,
    val sleepDurationText: String,
    val sleepStatusBadge: String,
    val sleepSubtitle: String,
    val yogaDurationText: String,
    val yogaStatusBadge: String,
    val yogaSubtitle: String,
    val recoveryScorePercent: Int,
    val recoveryStatusBadge: String,
    val recoverySubtitle: String,
    val currentHeartRateBpm: Int,
    val heartRateStatusBadge: String,
    val heartRateSubtitle: String,
    val heartRateHistory: List<HeartRateReading>
)

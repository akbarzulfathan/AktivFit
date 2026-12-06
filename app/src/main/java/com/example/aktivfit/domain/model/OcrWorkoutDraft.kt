package com.example.aktivfit.domain.model

/**
 * Draft hasil ekstraksi metrik olahraga dari pemindaian OCR layar smartwatch,
 * treadmill, sepeda statis, atau alat olahraga lainnya.
 */
data class OcrWorkoutDraft(
    val rawText: String = "",
    val sportName: String = "Lari",
    val durationSeconds: Long? = null,
    val distanceMeters: Double? = null,
    val caloriesBurned: Int? = null,
    val avgHeartRate: Int? = null,
    val avgPaceSecPerKm: Int? = null,
    val confidenceSummary: String = ""
) {
    /**
     * Jumlah metrik utama (Durasi, Jarak, Kalori, Detak Jantung) yang berhasil terdeteksi.
     */
    val detectedMetricsCount: Int
        get() = listOf(
            durationSeconds != null && durationSeconds > 0L,
            distanceMeters != null && distanceMeters > 0.0,
            caloriesBurned != null && caloriesBurned > 0,
            avgHeartRate != null && avgHeartRate > 0
        ).count { it }
}

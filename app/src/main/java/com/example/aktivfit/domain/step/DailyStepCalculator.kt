package com.example.aktivfit.domain.step

import java.time.LocalDate
import java.time.ZoneId

/**
 * Snapshot persisten penghitung langkah harian untuk satu tanggal lokal.
 *
 * @property dateKey Tanggal lokal berformat ISO `YYYY-MM-DD` (mis. `2026-12-07`).
 * @property accumulatedSteps Total langkah terakumulasi untuk [dateKey].
 * @property lastSensorRawValue Nilai kumulatif mentah terakhir dari `Sensor.TYPE_STEP_COUNTER`
 *   sejak perangkat terakhir menyala (null jika belum pernah ada pembacaan sensor).
 */
data class DailyStepSnapshot(
    val dateKey: String,
    val accumulatedSteps: Int,
    val lastSensorRawValue: Long?
)

/**
 * Kalkulator Kotlin murni untuk mengubah nilai kumulatif `Sensor.TYPE_STEP_COUNTER`
 * (yang terus bertambah sejak boot dan kembali ke 0 saat perangkat di-reboot)
 * menjadi jumlah langkah harian yang akurat.
 */
object DailyStepCalculator {

    private const val DEFAULT_STRIDE_LENGTH_METERS = 0.74
    private const val HEIGHT_TO_STRIDE_RATIO = 0.415

    /**
     * Menghitung snapshot langkah harian berikutnya berdasarkan pembacaan sensor kumulatif terbaru.
     *
     * Menangani 3 kondisi inti secara akurat:
     * 1. Hari sama & nilai sensor naik (`raw >= lastRaw`): `accumulated += raw - lastRaw`.
     * 2. Pergantian hari lokal (`dateKey != currentDateKey`): reset `accumulated = 0` dan
     *    jadikan `currentSensorRaw` sebagai patokan baru hari tersebut.
     * 3. Perangkat di-reboot di hari yang sama (`raw < lastRaw`): tambahkan `raw` ke
     *    `accumulated` tanpa menghapus langkah sebelum reboot.
     */
    fun computeNextSnapshot(
        previous: DailyStepSnapshot?,
        currentDateKey: String,
        currentSensorRaw: Long
    ): DailyStepSnapshot {
        val safeRaw = currentSensorRaw.coerceAtLeast(0L)

        // Pembacaan pertama kali: tetapkan patokan sensor tanpa menghitung langkah lama sejak boot
        if (previous == null) {
            return DailyStepSnapshot(
                dateKey = currentDateKey,
                accumulatedSteps = 0,
                lastSensorRawValue = safeRaw
            )
        }

        // Kondisi (b): Pergantian hari lokal -> reset hitungan harian & tetapkan patokan baru
        if (previous.dateKey != currentDateKey) {
            return DailyStepSnapshot(
                dateKey = currentDateKey,
                accumulatedSteps = 0,
                lastSensorRawValue = safeRaw
            )
        }

        val safePreviousSteps = previous.accumulatedSteps.coerceAtLeast(0)
        val lastRaw = previous.lastSensorRawValue
            ?: return DailyStepSnapshot(
                dateKey = currentDateKey,
                accumulatedSteps = safePreviousSteps,
                lastSensorRawValue = safeRaw
            )

        // Kondisi (c): HP di-reboot di hari yang sama -> nilai kumulatif sensor kembali kecil
        val delta = if (safeRaw < lastRaw) {
            safeRaw
        } else {
            // Kondisi (a): Hari sama & nilai sensor bertambah (atau tetap)
            safeRaw - lastRaw
        }

        val updatedSteps = (safePreviousSteps.toLong() + delta)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        return DailyStepSnapshot(
            dateKey = currentDateKey,
            accumulatedSteps = updatedSteps,
            lastSensorRawValue = safeRaw
        )
    }

    /**
     * Mengembalikan jumlah langkah harian yang aman ditampilkan untuk [currentDateKey]
     * berdasarkan snapshot tersimpan sebelum event sensor baru masuk.
     */
    fun resolveDisplayedSteps(
        snapshot: DailyStepSnapshot?,
        currentDateKey: String
    ): Int {
        if (snapshot == null || snapshot.dateKey != currentDateKey) {
            return 0
        }
        return snapshot.accumulatedSteps.coerceAtLeast(0)
    }

    /**
     * Mengestimasi jarak berjalan (dalam meter) dari jumlah langkah dan tinggi badan opsional (cm).
     */
    fun estimateWalkingDistanceMeters(
        steps: Int,
        heightCm: Double = 0.0
    ): Double {
        if (steps <= 0) return 0.0
        val strideMeters = if (heightCm in 120.0..230.0) {
            (heightCm * HEIGHT_TO_STRIDE_RATIO) / 100.0
        } else {
            DEFAULT_STRIDE_LENGTH_METERS
        }
        return steps * strideMeters
    }

    fun todayDateKey(zoneId: ZoneId = ZoneId.systemDefault()): String {
        return LocalDate.now(zoneId).toString()
    }
}

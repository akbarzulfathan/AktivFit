package com.example.aktivfit.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repositori penghitung langkah harian otomatis berbasis sensor perangkat.
 */
interface StepCounterRepository {

    /**
     * Mengembalikan `true` apabila perangkat memiliki hardware sensor `Sensor.TYPE_STEP_COUNTER`.
     */
    fun isSensorAvailable(): Boolean

    /**
     * Mengamati jumlah langkah harian pengguna secara reaktif.
     * Listener sensor hanya aktif selama [Flow] sedang dikoleksi untuk menghemat baterai.
     */
    fun observeTodaySteps(): Flow<Int>
}

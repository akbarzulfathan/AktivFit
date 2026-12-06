package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository riwayat latihan offline-first (Room + sinkronisasi Firestore).
 */
interface WorkoutRepository {

    /**
     * Mengamati riwayat latihan pengguna secara reaktif, terurut dari sesi terbaru.
     */
    fun observeWorkouts(): Flow<List<WorkoutSession>>

    /**
     * Menyimpan sesi latihan secara instan ke Room lalu menyinkronkannya ke Firestore.
     */
    suspend fun saveWorkout(session: WorkoutSession): Result<WorkoutSession>

    /**
     * Menghapus sesi latihan dari Room dan Firestore.
     */
    suspend fun deleteWorkout(workoutId: String): Result<Unit>

    /**
     * Menyinkronkan sesi latihan lokal yang belum terunggah ke Firestore.
     */
    suspend fun syncPendingWorkouts(): Result<Int>
}

package com.example.aktivfit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.aktivfit.data.local.db.entity.WorkoutEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO Room untuk akses riwayat latihan pengguna (terurut dari yang terbaru).
 */
@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workouts ORDER BY startedAt DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE userId = :userId ORDER BY startedAt DESC")
    fun observeWorkoutsByUser(userId: String): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE userId = :userId AND isSyncedToCloud = 0")
    suspend fun getUnsyncedWorkouts(userId: String): List<WorkoutEntity>

    @Query("SELECT id FROM workouts WHERE userId = :userId AND isSyncedToCloud = 0")
    suspend fun getUnsyncedWorkoutIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(workout: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(workouts: List<WorkoutEntity>)

    @Query("UPDATE workouts SET isSyncedToCloud = 1 WHERE id = :workoutId")
    suspend fun markSynced(workoutId: String)

    @Query("DELETE FROM workouts WHERE id = :workoutId")
    suspend fun deleteById(workoutId: String)
}

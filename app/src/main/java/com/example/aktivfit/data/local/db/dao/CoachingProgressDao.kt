package com.example.aktivfit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.aktivfit.data.local.db.entity.CoachingProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachingProgressDao {

    @Query("SELECT * FROM coaching_progress")
    fun observeAll(): Flow<List<CoachingProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CoachingProgressEntity)

    @Query("DELETE FROM coaching_progress WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)

    @Query("DELETE FROM coaching_progress WHERE programId = :programId")
    suspend fun deleteByProgramId(programId: String)
}

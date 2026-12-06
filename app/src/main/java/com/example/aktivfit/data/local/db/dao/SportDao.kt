package com.example.aktivfit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.aktivfit.data.local.db.entity.SportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SportDao {

    @Query("SELECT * FROM sports_cache ORDER BY createdAt DESC, name ASC")
    fun observeAll(): Flow<List<SportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SportEntity>)

    @Query("DELETE FROM sports_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<SportEntity>) {
        deleteAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

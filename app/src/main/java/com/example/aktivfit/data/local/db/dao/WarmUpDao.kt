package com.example.aktivfit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.aktivfit.data.local.db.entity.WarmUpEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WarmUpDao {

    @Query("SELECT * FROM warmups_cache ORDER BY createdAt DESC, title ASC")
    fun observeAll(): Flow<List<WarmUpEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WarmUpEntity>)

    @Query("DELETE FROM warmups_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<WarmUpEntity>) {
        deleteAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

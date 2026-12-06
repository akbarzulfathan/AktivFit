package com.example.aktivfit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.aktivfit.data.local.db.entity.ShopProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopProductDao {

    @Query("SELECT * FROM shop_products_cache ORDER BY createdAt DESC, name ASC")
    fun observeAll(): Flow<List<ShopProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ShopProductEntity>)

    @Query("DELETE FROM shop_products_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<ShopProductEntity>) {
        deleteAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

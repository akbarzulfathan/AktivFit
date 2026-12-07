package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository CRUD Admin untuk mengelola konten koleksi Firestore
 * (`sports`, `warmups`, `shop_products`, dan `venues`).
 */
interface AdminRepository {
    fun observeSports(): Flow<List<SportItem>>
    suspend fun saveSport(item: SportItem): Result<Unit>
    suspend fun deleteSport(id: String): Result<Unit>

    fun observeWarmUps(): Flow<List<WarmUpItem>>
    suspend fun saveWarmUp(item: WarmUpItem): Result<Unit>
    suspend fun deleteWarmUp(id: String): Result<Unit>

    fun observeShopProducts(): Flow<List<ShopProduct>>
    suspend fun saveShopProduct(item: ShopProduct): Result<Unit>
    suspend fun deleteShopProduct(id: String): Result<Unit>

    fun observeVenues(): Flow<List<AdminVenue>>
    suspend fun saveVenue(item: AdminVenue): Result<Unit>
    suspend fun deleteVenue(id: String): Result<Unit>
}

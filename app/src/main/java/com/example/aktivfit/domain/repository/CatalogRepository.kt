package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.CoachingProgram
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository offline-first untuk katalog olahraga, panduan pemanasan,
 * program coaching (beserta progres checklist lokal), dan produk toko.
 */
interface CatalogRepository {
    fun observeSports(): Flow<List<SportItem>>
    fun observeWarmUps(): Flow<List<WarmUpItem>>
    fun observeShopProducts(): Flow<List<ShopProduct>>
    fun observeCoachingPrograms(): Flow<List<CoachingProgram>>

    suspend fun toggleCoachingSession(
        programId: String,
        sessionId: String,
        isCompleted: Boolean
    )

    suspend fun resetCoachingProgram(programId: String)
}

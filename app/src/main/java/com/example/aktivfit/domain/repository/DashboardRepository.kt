package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.DashboardSummary
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk data ringkasan Beranda (Dashboard).
 * Mudah ditukar dari implementasi mock ke Room/Firestore pada sesi berikutnya.
 */
interface DashboardRepository {
    fun observeDashboardSummary(): Flow<DashboardSummary>
    suspend fun refreshDashboard()
}

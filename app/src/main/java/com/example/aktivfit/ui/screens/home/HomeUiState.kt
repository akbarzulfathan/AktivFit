package com.example.aktivfit.ui.screens.home

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.DashboardSummary
import com.example.aktivfit.domain.model.ShopProduct

/**
 * Representasi state antarmuka layar Beranda (Dashboard) AktivFit.
 */
@Immutable
sealed interface HomeUiState {
    data object Loading : HomeUiState

    @Immutable
    data class Success(
        val summary: DashboardSummary,
        val searchQuery: String = "",
        val recommendedProducts: List<ShopProduct> = emptyList()
    ) : HomeUiState

    @Immutable
    data class Error(
        val message: String
    ) : HomeUiState
}

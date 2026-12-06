package com.example.aktivfit.ui.screens.admin

import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem

enum class AdminTab(val label: String, val addButtonLabel: String) {
    SPORTS(label = "Olahraga", addButtonLabel = "Tambah Olahraga"),
    WARMUPS(label = "Pemanasan", addButtonLabel = "Tambah Pemanasan"),
    SHOP(label = "Toko", addButtonLabel = "Tambah Produk")
}

/**
 * State immutable untuk [AdminDashboardScreen] yang memantau 3 koleksi Firestore secara real-time.
 */
data class AdminUiState(
    val selectedTab: AdminTab = AdminTab.SPORTS,
    val sports: List<SportItem> = emptyList(),
    val warmUps: List<WarmUpItem> = emptyList(),
    val shopProducts: List<ShopProduct> = emptyList(),
    val isLoadingSports: Boolean = true,
    val isLoadingWarmUps: Boolean = true,
    val isLoadingShop: Boolean = true,
    val sportsError: String? = null,
    val warmUpsError: String? = null,
    val shopError: String? = null,
    val isSubmitting: Boolean = false,
    val snackbarMessage: String? = null
)

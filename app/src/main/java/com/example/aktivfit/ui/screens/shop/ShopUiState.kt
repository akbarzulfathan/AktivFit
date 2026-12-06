package com.example.aktivfit.ui.screens.shop

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.ShopProduct
import java.util.Locale

/**
 * Filter kategori produk toko perlengkapan olahraga pada [ShopScreen].
 */
enum class ShopCategoryFilter(val label: String) {
    ALL("Semua"),
    SHOES("Sepatu"),
    RACKET_AND_BALL("Raket & Bola"),
    APPAREL("Pakaian"),
    ACCESSORIES("Aksesoris"),
    SMARTWATCH("Smartwatch");

    fun matches(product: ShopProduct): Boolean {
        if (this == ALL) return true
        val token = "${product.category} ${product.name}".lowercase(Locale("in", "ID"))
        return when (this) {
            ALL -> true
            SHOES -> "sepatu" in token || "shoes" in token || "sneaker" in token
            RACKET_AND_BALL -> {
                "raket" in token || "bola" in token || "badminton" in token ||
                    "padel" in token || "futsal" in token || "kok" in token
            }

            APPAREL -> {
                "pakaian" in token || "jersey" in token || "kaos" in token ||
                    "baju" in token || "celana" in token || "jaket" in token || "apparel" in token
            }

            ACCESSORIES -> {
                "aksesoris" in token || "matras" in token || "botol" in token ||
                    "tas" in token || "grip" in token || "kaos kaki" in token || "handuk" in token
            }

            SMARTWATCH -> {
                "smartwatch" in token || "jam" in token || "watch" in token ||
                    "tracker" in token || "band" in token
            }
        }
    }
}

/**
 * State antarmuka untuk [ShopScreen].
 */
@Immutable
data class ShopUiState(
    val products: List<ShopProduct> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ShopCategoryFilter = ShopCategoryFilter.ALL,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val filteredProducts: List<ShopProduct>
        get() {
            val query = searchQuery.trim()
            return products.filter { product ->
                val matchesCategory = selectedCategory.matches(product)
                val matchesQuery = query.isEmpty() ||
                    product.name.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true) ||
                    product.storeName.contains(query, ignoreCase = true) ||
                    product.description.contains(query, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        }
}

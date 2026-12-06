package com.example.aktivfit.ui.screens.activity

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.SportItem
import java.util.Locale

/**
 * Filter kategori olahraga pada [SportCatalogScreen].
 */
enum class SportCategoryFilter(val label: String) {
    ALL("Semua"),
    CARDIO("Kardio"),
    RACKET_AND_TEAM("Raket & Tim"),
    STRENGTH_AND_FLEXIBILITY("Kekuatan & Fleksibilitas");

    fun matches(sport: SportItem): Boolean {
        if (this == ALL) return true
        val token = "${sport.category} ${sport.name}".lowercase(Locale("in", "ID"))
        return when (this) {
            ALL -> true
            CARDIO -> {
                "kardio" in token || "cardio" in token || "lari" in token ||
                    "jalan" in token || "sepeda" in token || "renang" in token
            }

            RACKET_AND_TEAM -> {
                "raket" in token || "tim" in token || "badminton" in token ||
                    "futsal" in token || "soccer" in token || "bola" in token ||
                    "padel" in token || "basket" in token || "tenis" in token
            }

            STRENGTH_AND_FLEXIBILITY -> {
                "kekuatan" in token || "fleksibilitas" in token || "gym" in token ||
                    "fitness" in token || "yoga" in token || "pilates" in token ||
                    "mobilitas" in token || "strength" in token
            }
        }
    }
}

/**
 * State antarmuka untuk [SportCatalogScreen].
 */
@Immutable
data class SportCatalogUiState(
    val sports: List<SportItem> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: SportCategoryFilter = SportCategoryFilter.ALL,
    val selectedSportForDetail: SportItem? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val filteredSports: List<SportItem>
        get() {
            val query = searchQuery.trim()
            return sports.filter { sport ->
                val matchesCategory = selectedCategory.matches(sport)
                val matchesQuery = query.isEmpty() ||
                    sport.name.contains(query, ignoreCase = true) ||
                    sport.category.contains(query, ignoreCase = true) ||
                    sport.description.contains(query, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        }
}

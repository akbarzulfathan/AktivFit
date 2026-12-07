package com.example.aktivfit.domain.model

/**
 * Model domain kategori olahraga yang dikelola di koleksi Firestore `sports`.
 */
data class SportItem(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val caloriesPerMinute: Int = 6,
    val description: String = "",
    val isOutdoor: Boolean = true,
    val imageUrl: String = "",
    val createdAt: Long = 0L
)

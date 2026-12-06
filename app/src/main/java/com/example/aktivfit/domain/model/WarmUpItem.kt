package com.example.aktivfit.domain.model

/**
 * Model domain panduan pemanasan yang dikelola di koleksi Firestore `warmups`.
 */
data class WarmUpItem(
    val id: String = "",
    val title: String = "",
    val sportCategory: String = "",
    val durationSeconds: Int = 60,
    val difficulty: String = "Pemula",
    val instructions: String = "",
    val videoUrl: String = "",
    val createdAt: Long = 0L
)

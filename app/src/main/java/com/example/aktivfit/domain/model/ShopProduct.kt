package com.example.aktivfit.domain.model

/**
 * Model domain produk rekomendasi toko olahraga yang dikelola di koleksi Firestore `shop_products`.
 */
data class ShopProduct(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val price: Long = 0L,
    val imageUrl: String = "",
    val storeName: String = "",
    val affiliateUrl: String = "",
    val description: String = "",
    val createdAt: Long = 0L
)

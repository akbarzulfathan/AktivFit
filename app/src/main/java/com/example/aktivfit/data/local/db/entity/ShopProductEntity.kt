package com.example.aktivfit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.aktivfit.domain.model.ShopProduct

/**
 * Entitas cache Room untuk koleksi Firestore `shop_products`.
 */
@Entity(tableName = "shop_products_cache")
data class ShopProductEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val category: String,
    val price: Long,
    val imageUrl: String,
    val storeName: String,
    val affiliateUrl: String,
    val description: String,
    val createdAt: Long
)

fun ShopProductEntity.toDomain(): ShopProduct = ShopProduct(
    id = id,
    name = name,
    category = category,
    price = price,
    imageUrl = imageUrl,
    storeName = storeName,
    affiliateUrl = affiliateUrl,
    description = description,
    createdAt = createdAt
)

fun ShopProduct.toEntity(): ShopProductEntity = ShopProductEntity(
    id = id,
    name = name,
    category = category,
    price = price,
    imageUrl = imageUrl,
    storeName = storeName,
    affiliateUrl = affiliateUrl,
    description = description,
    createdAt = createdAt
)

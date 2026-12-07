package com.example.aktivfit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.aktivfit.domain.model.SportItem

/**
 * Entitas cache Room untuk koleksi Firestore `sports`.
 */
@Entity(tableName = "sports_cache")
data class SportEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val category: String,
    val caloriesPerMinute: Int,
    val description: String,
    val isOutdoor: Boolean,
    val imageUrl: String = "",
    val createdAt: Long
)

fun SportEntity.toDomain(): SportItem = SportItem(
    id = id,
    name = name,
    category = category,
    caloriesPerMinute = caloriesPerMinute,
    description = description,
    isOutdoor = isOutdoor,
    imageUrl = imageUrl,
    createdAt = createdAt
)

fun SportItem.toEntity(): SportEntity = SportEntity(
    id = id,
    name = name,
    category = category,
    caloriesPerMinute = caloriesPerMinute,
    description = description,
    isOutdoor = isOutdoor,
    imageUrl = imageUrl,
    createdAt = createdAt
)

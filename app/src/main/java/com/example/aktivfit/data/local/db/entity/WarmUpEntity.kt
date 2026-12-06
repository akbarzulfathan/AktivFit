package com.example.aktivfit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.aktivfit.domain.model.WarmUpItem

/**
 * Entitas cache Room untuk koleksi Firestore `warmups`.
 */
@Entity(tableName = "warmups_cache")
data class WarmUpEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val sportCategory: String,
    val durationSeconds: Int,
    val difficulty: String,
    val instructions: String,
    val videoUrl: String,
    val createdAt: Long
)

fun WarmUpEntity.toDomain(): WarmUpItem = WarmUpItem(
    id = id,
    title = title,
    sportCategory = sportCategory,
    durationSeconds = durationSeconds,
    difficulty = difficulty,
    instructions = instructions,
    videoUrl = videoUrl,
    createdAt = createdAt
)

fun WarmUpItem.toEntity(): WarmUpEntity = WarmUpEntity(
    id = id,
    title = title,
    sportCategory = sportCategory,
    durationSeconds = durationSeconds,
    difficulty = difficulty,
    instructions = instructions,
    videoUrl = videoUrl,
    createdAt = createdAt
)

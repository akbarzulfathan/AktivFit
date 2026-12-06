package com.example.aktivfit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entitas Room untuk menyimpan status checklist penyelesaian sesi program coaching secara persisten.
 */
@Entity(tableName = "coaching_progress")
data class CoachingProgressEntity(
    @PrimaryKey
    val sessionId: String,
    val programId: String,
    val isCompleted: Boolean,
    val completedAt: Long
)

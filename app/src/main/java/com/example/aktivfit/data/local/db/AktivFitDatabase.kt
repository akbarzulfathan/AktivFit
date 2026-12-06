package com.example.aktivfit.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.aktivfit.data.local.db.converter.WorkoutTypeConverters
import com.example.aktivfit.data.local.db.dao.CoachingProgressDao
import com.example.aktivfit.data.local.db.dao.ShopProductDao
import com.example.aktivfit.data.local.db.dao.SportDao
import com.example.aktivfit.data.local.db.dao.WarmUpDao
import com.example.aktivfit.data.local.db.dao.WorkoutDao
import com.example.aktivfit.data.local.db.entity.CoachingProgressEntity
import com.example.aktivfit.data.local.db.entity.ShopProductEntity
import com.example.aktivfit.data.local.db.entity.SportEntity
import com.example.aktivfit.data.local.db.entity.WarmUpEntity
import com.example.aktivfit.data.local.db.entity.WorkoutEntity

/**
 * Database lokal Room utama untuk AktivFit.
 * Menyimpan cache offline katalog Firestore, progres checklist coaching, dan riwayat latihan pengguna.
 */
@Database(
    entities = [
        SportEntity::class,
        WarmUpEntity::class,
        ShopProductEntity::class,
        CoachingProgressEntity::class,
        WorkoutEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(WorkoutTypeConverters::class)
abstract class AktivFitDatabase : RoomDatabase() {
    abstract fun sportDao(): SportDao
    abstract fun warmUpDao(): WarmUpDao
    abstract fun shopProductDao(): ShopProductDao
    abstract fun coachingProgressDao(): CoachingProgressDao
    abstract fun workoutDao(): WorkoutDao
}

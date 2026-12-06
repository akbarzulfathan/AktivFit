package com.example.aktivfit.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.aktivfit.data.local.db.dao.CoachingProgressDao
import com.example.aktivfit.data.local.db.dao.ShopProductDao
import com.example.aktivfit.data.local.db.dao.SportDao
import com.example.aktivfit.data.local.db.dao.WarmUpDao
import com.example.aktivfit.data.local.db.entity.CoachingProgressEntity
import com.example.aktivfit.data.local.db.entity.ShopProductEntity
import com.example.aktivfit.data.local.db.entity.SportEntity
import com.example.aktivfit.data.local.db.entity.WarmUpEntity

/**
 * Database lokal Room utama untuk AktivFit.
 * Menyimpan cache offline katalog Firestore serta progres checklist program coaching pengguna.
 */
@Database(
    entities = [
        SportEntity::class,
        WarmUpEntity::class,
        ShopProductEntity::class,
        CoachingProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AktivFitDatabase : RoomDatabase() {
    abstract fun sportDao(): SportDao
    abstract fun warmUpDao(): WarmUpDao
    abstract fun shopProductDao(): ShopProductDao
    abstract fun coachingProgressDao(): CoachingProgressDao
}

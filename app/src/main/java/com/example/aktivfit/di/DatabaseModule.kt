package com.example.aktivfit.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.aktivfit.data.local.db.AktivFitDatabase
import com.example.aktivfit.data.local.db.dao.CoachingProgressDao
import com.example.aktivfit.data.local.db.dao.ShopProductDao
import com.example.aktivfit.data.local.db.dao.SportDao
import com.example.aktivfit.data.local.db.dao.WarmUpDao
import com.example.aktivfit.data.local.db.dao.WorkoutDao
import com.example.aktivfit.data.repository.OfflineFirstCatalogRepository
import com.example.aktivfit.data.repository.OfflineFirstWorkoutRepository
import com.example.aktivfit.domain.repository.CatalogRepository
import com.example.aktivfit.domain.repository.WorkoutRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val AKTIVFIT_DATABASE_NAME = "aktivfit_database"

/**
 * Migrasi aman versi 1 -> 2 untuk menambahkan tabel `workouts` tanpa menghapus cache Sesi 4.
 * Definisi kolom, tipe SQLite, dan constraint NOT NULL identik 100% dengan [WorkoutEntity].
 */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workouts` (
                `id` TEXT NOT NULL,
                `userId` TEXT NOT NULL,
                `sportName` TEXT NOT NULL,
                `isOutdoor` INTEGER NOT NULL,
                `durationSeconds` INTEGER NOT NULL,
                `distanceMeters` REAL NOT NULL,
                `avgPaceSecPerKm` INTEGER NOT NULL,
                `caloriesBurned` INTEGER NOT NULL,
                `avgHeartRate` INTEGER,
                `routePoints` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `startedAt` INTEGER NOT NULL,
                `finishedAt` INTEGER NOT NULL,
                `isSyncedToCloud` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

/**
 * Migrasi aman versi 2 -> 3 untuk menambahkan kolom `imageUrl` pada tabel `sports_cache`
 * tanpa menghapus data riwayat latihan (`workouts`) milik pengguna.
 */
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `sports_cache` ADD COLUMN `imageUrl` TEXT NOT NULL DEFAULT ''"
        )
    }
}

/**
 * Modul Hilt untuk penyediaan Room Database lokal, seluruh DAO, [CatalogRepository], dan [WorkoutRepository].
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAktivFitDatabase(
        @ApplicationContext context: Context
    ): AktivFitDatabase {
        return Room.databaseBuilder(
            context,
            AktivFitDatabase::class.java,
            AKTIVFIT_DATABASE_NAME
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
    }

    @Provides
    @Singleton
    fun provideSportDao(database: AktivFitDatabase): SportDao = database.sportDao()

    @Provides
    @Singleton
    fun provideWarmUpDao(database: AktivFitDatabase): WarmUpDao = database.warmUpDao()

    @Provides
    @Singleton
    fun provideShopProductDao(database: AktivFitDatabase): ShopProductDao =
        database.shopProductDao()

    @Provides
    @Singleton
    fun provideCoachingProgressDao(database: AktivFitDatabase): CoachingProgressDao =
        database.coachingProgressDao()

    @Provides
    @Singleton
    fun provideWorkoutDao(database: AktivFitDatabase): WorkoutDao = database.workoutDao()

    @Provides
    @Singleton
    fun provideCatalogRepository(
        firestore: FirebaseFirestore,
        sportDao: SportDao,
        warmUpDao: WarmUpDao,
        shopProductDao: ShopProductDao,
        coachingProgressDao: CoachingProgressDao
    ): CatalogRepository {
        return OfflineFirstCatalogRepository(
            firestore = firestore,
            sportDao = sportDao,
            warmUpDao = warmUpDao,
            shopProductDao = shopProductDao,
            coachingProgressDao = coachingProgressDao
        )
    }

    @Provides
    @Singleton
    fun provideWorkoutRepository(
        workoutDao: WorkoutDao,
        firestore: FirebaseFirestore,
        firebaseAuth: FirebaseAuth,
        gson: Gson
    ): WorkoutRepository {
        return OfflineFirstWorkoutRepository(
            workoutDao = workoutDao,
            firestore = firestore,
            firebaseAuth = firebaseAuth,
            gson = gson
        )
    }
}

package com.example.aktivfit.di

import android.content.Context
import androidx.room.Room
import com.example.aktivfit.data.local.db.AktivFitDatabase
import com.example.aktivfit.data.local.db.dao.CoachingProgressDao
import com.example.aktivfit.data.local.db.dao.ShopProductDao
import com.example.aktivfit.data.local.db.dao.SportDao
import com.example.aktivfit.data.local.db.dao.WarmUpDao
import com.example.aktivfit.data.repository.OfflineFirstCatalogRepository
import com.example.aktivfit.domain.repository.CatalogRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val AKTIVFIT_DATABASE_NAME = "aktivfit_database"

/**
 * Modul Hilt untuk penyediaan Room Database lokal, seluruh DAO, dan [CatalogRepository] offline-first.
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
            .fallbackToDestructiveMigration()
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
}

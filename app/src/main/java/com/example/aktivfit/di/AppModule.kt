package com.example.aktivfit.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.aktivfit.data.local.DataStoreThemePreferencesRepository
import com.example.aktivfit.data.local.ThemePreferencesRepository
import com.example.aktivfit.data.repository.MockDashboardRepository
import com.example.aktivfit.data.step.DeviceStepCounterRepository
import com.example.aktivfit.domain.repository.DashboardRepository
import com.example.aktivfit.domain.repository.StepCounterRepository
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val AKTIVFIT_PREFERENCES_NAME = "aktivfit_preferences"

/**
 * Modul Hilt utama tingkat aplikasi untuk AktivFit.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile(AKTIVFIT_PREFERENCES_NAME) }
        )
    }

    @Provides
    @Singleton
    fun provideThemePreferencesRepository(
        dataStore: DataStore<Preferences>
    ): ThemePreferencesRepository {
        return DataStoreThemePreferencesRepository(dataStore)
    }

    @Provides
    @Singleton
    fun provideDashboardRepository(): DashboardRepository {
        return MockDashboardRepository()
    }

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    @Provides
    @Singleton
    fun provideFusedLocationProviderClient(
        @ApplicationContext context: Context
    ): FusedLocationProviderClient {
        return LocationServices.getFusedLocationProviderClient(context)
    }

    @Provides
    @Singleton
    fun provideStepCounterRepository(
        @ApplicationContext context: Context,
        dataStore: DataStore<Preferences>
    ): StepCounterRepository {
        return DeviceStepCounterRepository(
            context = context,
            dataStore = dataStore
        )
    }
}

package com.example.aktivfit.di

import com.example.aktivfit.BuildConfig
import com.example.aktivfit.data.remote.FirebaseFirestoreVenueDataSource
import com.example.aktivfit.data.remote.FirestoreVenueDataSource
import com.example.aktivfit.data.remote.NominatimApiService
import com.example.aktivfit.data.remote.OsrmApiService
import com.example.aktivfit.data.remote.OverpassApiService
import com.example.aktivfit.data.remote.PhotonApiService
import com.example.aktivfit.data.repository.OsmVenueRepository
import com.example.aktivfit.domain.repository.VenueRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

private const val OVERPASS_BASE_URL = "https://overpass-api.de/"
private const val PHOTON_BASE_URL = "https://photon.komoot.io/"
private const val NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org/"
private const val OSRM_BASE_URL = "https://router.project-osrm.org/"
private const val AKTIVFIT_USER_AGENT = "AktivFitSportTracker/1.0"

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OverpassRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PhotonRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NominatimRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OsrmRetrofit

/**
 * Modul Hilt untuk lapisan jaringan Retrofit & OkHttp guna mengakses
 * Overpass API, Photon API, Nominatim OSM, OSRM Routing API, serta sumber Firestore `venues`
 * secara 100% gratis tanpa Google Maps API Key.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val userAgentInterceptor = Interceptor { chain ->
            val requestWithHeaders = chain.request().newBuilder()
                .header("User-Agent", AKTIVFIT_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            chain.proceed(requestWithHeaders)
        }

        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(userAgentInterceptor)

        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(loggingInterceptor)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    @OverpassRetrofit
    fun provideOverpassRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(OVERPASS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    @PhotonRetrofit
    fun providePhotonRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(PHOTON_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    @NominatimRetrofit
    fun provideNominatimRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(NOMINATIM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    @OsrmRetrofit
    fun provideOsrmRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(OSRM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideOverpassApiService(
        @OverpassRetrofit retrofit: Retrofit
    ): OverpassApiService {
        return retrofit.create(OverpassApiService::class.java)
    }

    @Provides
    @Singleton
    fun providePhotonApiService(
        @PhotonRetrofit retrofit: Retrofit
    ): PhotonApiService {
        return retrofit.create(PhotonApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideNominatimApiService(
        @NominatimRetrofit retrofit: Retrofit
    ): NominatimApiService {
        return retrofit.create(NominatimApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideOsrmApiService(
        @OsrmRetrofit retrofit: Retrofit
    ): OsrmApiService {
        return retrofit.create(OsrmApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideFirestoreVenueDataSource(
        firestore: FirebaseFirestore
    ): FirestoreVenueDataSource {
        return FirebaseFirestoreVenueDataSource(firestore = firestore)
    }

    @Provides
    @Singleton
    fun provideVenueRepository(
        overpassApiService: OverpassApiService,
        photonApiService: PhotonApiService,
        nominatimApiService: NominatimApiService,
        osrmApiService: OsrmApiService,
        firestoreVenueDataSource: FirestoreVenueDataSource
    ): VenueRepository {
        return OsmVenueRepository(
            overpassApiService = overpassApiService,
            photonApiService = photonApiService,
            nominatimApiService = nominatimApiService,
            osrmApiService = osrmApiService,
            firestoreVenueDataSource = firestoreVenueDataSource
        )
    }
}

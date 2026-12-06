package com.example.aktivfit.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API untuk OSRM Routing API gratis guna menghitung rute, jarak, dan estimasi waktu
 * menuju lapangan olahraga yang dipilih.
 *
 * Catatan penting: parameter [coordinates] wajib berformat `lon1,lat1;lon2,lat2` (Locale.US)
 * dan dikirim dengan `encoded = true` agar karakter `,` dan `;` tidak ter-encode.
 */
interface OsrmApiService {

    @GET("route/v1/driving/{coordinates}")
    suspend fun getDrivingRoute(
        @Path(value = "coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson"
    ): OsrmRouteResponse
}

data class OsrmRouteResponse(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("routes")
    val routes: List<OsrmRoute>? = null
)

data class OsrmRoute(
    @SerializedName("distance")
    val distance: Double? = null,
    @SerializedName("duration")
    val duration: Double? = null,
    @SerializedName("geometry")
    val geometry: OsrmGeometry? = null
)

data class OsrmGeometry(
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("coordinates")
    val coordinates: List<List<Double>>? = null
)

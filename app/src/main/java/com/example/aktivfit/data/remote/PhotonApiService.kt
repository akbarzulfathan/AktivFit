package com.example.aktivfit.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit API untuk Photon (Komoot) — mesin pencari geocoding 100% gratis berbasis data
 * nyata OpenStreetMap tanpa API Key. Digunakan sebagai fallback otomatis apabila seluruh
 * mirror Overpass API sedang penuh/timeout.
 */
interface PhotonApiService {

    @GET("api/")
    suspend fun searchNearbyPlaces(
        @Query("q") query: String,
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("limit") limit: Int = 15
    ): PhotonResponse
}

data class PhotonResponse(
    @SerializedName("features")
    val features: List<PhotonFeature>? = null
)

data class PhotonFeature(
    @SerializedName("geometry")
    val geometry: PhotonGeometry? = null,
    @SerializedName("properties")
    val properties: PhotonProperties? = null
)

data class PhotonGeometry(
    @SerializedName("coordinates")
    val coordinates: List<Double>? = null
)

data class PhotonProperties(
    @SerializedName("osm_id")
    val osmId: Long? = null,
    @SerializedName("osm_type")
    val osmType: String? = null,
    @SerializedName("osm_key")
    val osmKey: String? = null,
    @SerializedName("osm_value")
    val osmValue: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("street")
    val street: String? = null,
    @SerializedName("housenumber")
    val houseNumber: String? = null,
    @SerializedName("district")
    val district: String? = null,
    @SerializedName("locality")
    val locality: String? = null,
    @SerializedName("city")
    val city: String? = null,
    @SerializedName("county")
    val county: String? = null,
    @SerializedName("state")
    val state: String? = null
)

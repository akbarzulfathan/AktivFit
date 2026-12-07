package com.example.aktivfit.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

/**
 * Retrofit API untuk Nominatim OpenStreetMap (100% gratis tanpa API Key).
 * WAJIB hanya dipanggil saat pengguna secara eksplisit menekan aksi Search (Live Search)
 * dengan menyertakan header `User-Agent: AktivFitSportTracker/1.0`.
 */
interface NominatimApiService {

    @Headers(
        "User-Agent: AktivFitSportTracker/1.0",
        "Accept: application/json"
    )
    @GET("search")
    suspend fun searchPlaces(
        @Query("format") format: String = "json",
        @Query("q") query: String,
        @Query("viewbox") viewbox: String,
        @Query("bounded") bounded: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("addressdetails") addressDetails: Int = 1
    ): List<NominatimPlace>
}

data class NominatimPlace(
    @SerializedName("place_id")
    val placeId: Long? = null,
    @SerializedName("osm_type")
    val osmType: String? = null,
    @SerializedName("osm_id")
    val osmId: Long? = null,
    @SerializedName("lat")
    val lat: String? = null,
    @SerializedName("lon")
    val lon: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("display_name")
    val displayName: String? = null,
    @SerializedName("class")
    val osmClass: String? = null,
    @SerializedName("type")
    val osmTypeTag: String? = null
)

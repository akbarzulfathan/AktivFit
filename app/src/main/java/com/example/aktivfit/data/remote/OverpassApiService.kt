package com.example.aktivfit.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Retrofit API untuk Overpass API OpenStreetMap guna mengambil data fasilitas olahraga nyata
 * di sekitar koordinat pencarian tanpa API Key.
 * Mendukung server utama dan server mirror cadangan melalui parameter [@Url].
 */
interface OverpassApiService {

    @FormUrlEncoded
    @POST
    suspend fun queryNearbySportVenues(
        @Url url: String,
        @Field("data") query: String
    ): OverpassResponse
}

data class OverpassResponse(
    @SerializedName("elements")
    val elements: List<OverpassElement>? = null
)

data class OverpassElement(
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("id")
    val id: Long = 0L,
    @SerializedName("lat")
    val lat: Double? = null,
    @SerializedName("lon")
    val lon: Double? = null,
    @SerializedName("center")
    val center: OverpassCenter? = null,
    @SerializedName("tags")
    val tags: Map<String, String>? = null
)

data class OverpassCenter(
    @SerializedName("lat")
    val lat: Double? = null,
    @SerializedName("lon")
    val lon: Double? = null
)

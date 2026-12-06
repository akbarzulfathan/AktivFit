package com.example.aktivfit.data.local.db.converter

import androidx.room.TypeConverter
import com.example.aktivfit.domain.model.RoutePoint
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Konverter tipe Room berbasis Gson untuk menyimpan daftar [RoutePoint] sebagai JSON String.
 */
class WorkoutTypeConverters {

    private val gson = Gson()
    private val routePointListType = object : TypeToken<List<RoutePoint>>() {}.type

    @TypeConverter
    fun fromRoutePoints(points: List<RoutePoint>): String {
        if (points.isEmpty()) return "[]"
        return runCatching { gson.toJson(points, routePointListType) }.getOrDefault("[]")
    }

    @TypeConverter
    fun toRoutePoints(json: String?): List<RoutePoint> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            gson.fromJson<List<RoutePoint>>(json, routePointListType).orEmpty()
        }.getOrDefault(emptyList())
    }
}

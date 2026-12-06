package com.example.aktivfit.domain.model

import kotlin.math.pow

/**
 * Model domain profil pengguna yang disinkronkan dengan dokumen Firestore `users/{uid}`.
 */
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: UserRole = UserRole.USER,
    val heightCm: Int = 170,
    val weightKg: Double = 65.0,
    val age: Int = 25,
    val dailyStepTarget: Int = 10_000,
    val createdAt: Long = 0L
) {
    val isAdmin: Boolean
        get() = role == UserRole.ADMIN

    val displayNameOrFallback: String
        get() = name.trim().ifBlank {
            email.substringBefore("@").ifBlank { "Pengguna AktivFit" }
        }

    val initials: String
        get() {
            val parts = displayNameOrFallback
                .split(" ", ".", "_", "-")
                .filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "AF"
            }
        }

    /**
     * Menghitung Indeks Massa Tubuh (IMT / BMI) berdasarkan tinggi (cm) dan berat (kg).
     * Mengembalikan null jika tinggi atau berat tidak valid.
     */
    fun calculateBmi(): Double? {
        if (heightCm <= 0 || weightKg <= 0.0) return null
        val heightMeters = heightCm / 100.0
        return weightKg / heightMeters.pow(2)
    }

    fun bmiCategory(): BmiCategory {
        val bmi = calculateBmi() ?: return BmiCategory.UNKNOWN
        return when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi < 25.0 -> BmiCategory.NORMAL
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }
    }
}

enum class BmiCategory(val label: String) {
    UNDERWEIGHT("Berat Kurang"),
    NORMAL("Ideal"),
    OVERWEIGHT("Berat Berlebih"),
    OBESE("Obesitas"),
    UNKNOWN("Belum Tersedia")
}

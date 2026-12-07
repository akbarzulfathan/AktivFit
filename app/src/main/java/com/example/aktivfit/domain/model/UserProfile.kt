package com.example.aktivfit.domain.model

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pilihan jenis kelamin standar yang digunakan pada onboarding, profil, dan kalkulasi BMR.
 */
object GenderOptions {
    const val MALE = "Laki-laki"
    const val FEMALE = "Perempuan"

    val all: List<String> = listOf(MALE, FEMALE)
}

/**
 * Pilihan tujuan kebugaran standar pada onboarding, profil, dan rekomendasi target harian.
 */
object FitnessGoalOptions {
    const val LOSE_WEIGHT = "Menurunkan Berat Badan"
    const val MAINTAIN_FITNESS = "Menjaga Kebugaran"
    const val IMPROVE_STAMINA = "Meningkatkan Stamina"
    const val BUILD_MUSCLE = "Membentuk Otot"

    val all: List<String> = listOf(
        LOSE_WEIGHT,
        MAINTAIN_FITNESS,
        IMPROVE_STAMINA,
        BUILD_MUSCLE
    )
}

/**
 * Model domain profil pengguna yang disinkronkan dengan dokumen Firestore `users/{uid}`.
 * Seluruh field baru memiliki nilai default aman agar dokumen akun lama tetap terdeserialisasi rapi.
 */
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: UserRole = UserRole.USER,
    val gender: String = "",
    val age: Int = 0,
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val fitnessGoal: String = FitnessGoalOptions.MAINTAIN_FITNESS,
    val dailyStepGoal: Int = DEFAULT_DAILY_STEP_GOAL,
    val dailyCalorieGoal: Int = DEFAULT_DAILY_CALORIE_GOAL,
    val isOnboardingCompleted: Boolean = false,
    val createdAt: Long = 0L
) {
    val isAdmin: Boolean
        get() = role == UserRole.ADMIN

    /**
     * Alias kompatibilitas untuk referensi lama terhadap target langkah harian.
     */
    val dailyStepTarget: Int
        get() = dailyStepGoal

    val heightCmRounded: Int
        get() = heightCm.roundToInt().coerceAtLeast(0)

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
     * Mengembalikan null jika tinggi atau berat belum valid.
     */
    fun calculateBmi(): Double? {
        if (heightCm <= 0.0 || weightKg <= 0.0) return null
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

    companion object {
        const val DEFAULT_DAILY_STEP_GOAL = 8_000
        const val DEFAULT_DAILY_CALORIE_GOAL = 500
    }
}

enum class BmiCategory(val label: String) {
    UNDERWEIGHT("Berat Kurang"),
    NORMAL("Ideal"),
    OVERWEIGHT("Berat Berlebih"),
    OBESE("Obesitas"),
    UNKNOWN("Belum Tersedia")
}

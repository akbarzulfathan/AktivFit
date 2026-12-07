package com.example.aktivfit.domain.analytics

import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.GenderOptions
import kotlin.math.roundToInt

/**
 * Hasil kalkulasi rekomendasi target langkah & kalori aktif harian berdasarkan BMR Mifflin-St Jeor.
 */
data class DailyTargetRecommendation(
    val bmrKcal: Int,
    val recommendedDailyCalorieGoal: Int,
    val recommendedDailyStepGoal: Int,
    val explanation: String
)

/**
 * Kalkulator domain murni untuk menghitung rekomendasi target kalori aktif harian dan target langkah
 * menggunakan rumus BMR Mifflin-St Jeor serta penyesuaian tujuan kebugaran pengguna.
 */
object DailyTargetRecommendationCalculator {

    const val MIN_STEP_GOAL = 1_000
    const val MAX_STEP_GOAL = 30_000
    const val MIN_CALORIE_GOAL = 150
    const val MAX_CALORIE_GOAL = 3_000

    /**
     * Menghitung Basal Metabolic Rate (BMR) menggunakan rumus Mifflin-St Jeor:
     * - Laki-laki: 10 * berat(kg) + 6.25 * tinggi(cm) - 5 * usia + 5
     * - Perempuan: 10 * berat(kg) + 6.25 * tinggi(cm) - 5 * usia - 161
     */
    fun calculateMifflinStJeorBmr(
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double
    ): Double {
        val safeAge = age.coerceIn(10, 100)
        val safeWeight = weightKg.coerceIn(25.0, 250.0)
        val safeHeight = heightCm.coerceIn(100.0, 230.0)
        val base = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge)
        val genderOffset = when {
            gender.equals(GenderOptions.FEMALE, ignoreCase = true) -> -161.0
            gender.equals(GenderOptions.MALE, ignoreCase = true) -> 5.0
            else -> -78.0 // Nilai tengah aman bila jenis kelamin belum dipilih
        }
        return (base + genderOffset).coerceAtLeast(800.0)
    }

    /**
     * Menghitung rekomendasi target kalori aktif harian (`kcal`) dan langkah harian (`steps`).
     */
    fun calculate(
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String
    ): DailyTargetRecommendation {
        val bmr = calculateMifflinStJeorBmr(
            gender = gender,
            age = age,
            weightKg = weightKg,
            heightCm = heightCm
        )
        val bmrRounded = bmr.roundToInt()

        val (calorieFactor, baseSteps) = when (fitnessGoal) {
            FitnessGoalOptions.LOSE_WEIGHT -> 0.36 to 10_000
            FitnessGoalOptions.IMPROVE_STAMINA -> 0.38 to 11_000
            FitnessGoalOptions.BUILD_MUSCLE -> 0.30 to 8_000
            else -> 0.28 to 8_000 // Menjaga Kebugaran
        }

        // Penyesuaian ramah sendi untuk usia >= 55 tahun atau remaja < 16 tahun
        val ageStepAdjustment = when {
            age >= 60 -> -1_500
            age >= 50 -> -1_000
            age in 10..15 -> -1_000
            else -> 0
        }

        val rawCalories = (bmr * calorieFactor).roundToInt()
        val recommendedCalories = roundToStep(rawCalories, 50)
            .coerceIn(MIN_CALORIE_GOAL, MAX_CALORIE_GOAL)

        val rawSteps = baseSteps + ageStepAdjustment
        val recommendedSteps = roundToStep(rawSteps, 500)
            .coerceIn(MIN_STEP_GOAL, MAX_STEP_GOAL)

        val goalLabel = fitnessGoal.ifBlank { FitnessGoalOptions.MAINTAIN_FITNESS }
        val explanation = "BMR estimasi ~$bmrRounded kcal/hari (Mifflin-St Jeor). " +
            "Rekomendasi bakar aktif $recommendedCalories kcal & $recommendedSteps langkah/hari " +
            "untuk tujuan $goalLabel."

        return DailyTargetRecommendation(
            bmrKcal = bmrRounded,
            recommendedDailyCalorieGoal = recommendedCalories,
            recommendedDailyStepGoal = recommendedSteps,
            explanation = explanation
        )
    }

    private fun roundToStep(value: Int, step: Int): Int {
        if (step <= 1) return value
        return ((value + step / 2) / step) * step
    }
}

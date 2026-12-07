package com.example.aktivfit.domain.analytics

import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.GenderOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTargetRecommendationCalculatorTest {

    @Test
    fun `calculateMifflinStJeorBmr computes exact formula for male`() {
        // 10 * 70 + 6.25 * 175 - 5 * 25 + 5 = 700 + 1093.75 - 125 + 5 = 1673.75
        val bmr = DailyTargetRecommendationCalculator.calculateMifflinStJeorBmr(
            gender = GenderOptions.MALE,
            age = 25,
            weightKg = 70.0,
            heightCm = 175.0
        )
        assertEquals(1673.75, bmr, 0.01)
    }

    @Test
    fun `calculateMifflinStJeorBmr computes exact formula for female`() {
        // 10 * 55 + 6.25 * 160 - 5 * 28 - 161 = 550 + 1000 - 140 - 161 = 1249.0
        val bmr = DailyTargetRecommendationCalculator.calculateMifflinStJeorBmr(
            gender = GenderOptions.FEMALE,
            age = 28,
            weightKg = 55.0,
            heightCm = 160.0
        )
        assertEquals(1249.0, bmr, 0.01)
    }

    @Test
    fun `calculate returns higher calorie and step goals for weight loss than maintenance`() {
        val maintain = DailyTargetRecommendationCalculator.calculate(
            gender = GenderOptions.MALE,
            age = 26,
            weightKg = 72.0,
            heightCm = 175.0,
            fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS
        )
        val loseWeight = DailyTargetRecommendationCalculator.calculate(
            gender = GenderOptions.MALE,
            age = 26,
            weightKg = 72.0,
            heightCm = 175.0,
            fitnessGoal = FitnessGoalOptions.LOSE_WEIGHT
        )

        assertTrue(loseWeight.recommendedDailyCalorieGoal > maintain.recommendedDailyCalorieGoal)
        assertTrue(loseWeight.recommendedDailyStepGoal > maintain.recommendedDailyStepGoal)
        assertTrue(loseWeight.recommendedDailyCalorieGoal % 50 == 0)
        assertTrue(loseWeight.recommendedDailyStepGoal % 500 == 0)
    }

    @Test
    fun `calculate respects safe lower and upper bounds for extreme inputs`() {
        val low = DailyTargetRecommendationCalculator.calculate(
            gender = GenderOptions.FEMALE,
            age = 95,
            weightKg = 25.0,
            heightCm = 100.0,
            fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS
        )
        val high = DailyTargetRecommendationCalculator.calculate(
            gender = GenderOptions.MALE,
            age = 22,
            weightKg = 250.0,
            heightCm = 230.0,
            fitnessGoal = FitnessGoalOptions.IMPROVE_STAMINA
        )

        assertTrue(low.recommendedDailyCalorieGoal in 150..3_000)
        assertTrue(low.recommendedDailyStepGoal in 1_000..30_000)
        assertTrue(high.recommendedDailyCalorieGoal in 150..3_000)
        assertTrue(high.recommendedDailyStepGoal in 1_000..30_000)
        assertTrue(high.explanation.contains("Mifflin-St Jeor"))
    }
}

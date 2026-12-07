package com.example.aktivfit.ui.screens.onboarding

import androidx.compose.runtime.Immutable
import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.UserProfile

/**
 * State immutable untuk alur 2 langkah Onboarding Data Diri & Target Harian Pengguna Baru.
 */
@Immutable
data class OnboardingSetupUiState(
    val uid: String = "",
    val currentStep: Int = STEP_PERSONAL_INFO,
    val name: String = "",
    val gender: String = "",
    val ageText: String = "",
    val weightText: String = "",
    val heightText: String = "",
    val fitnessGoal: String = FitnessGoalOptions.MAINTAIN_FITNESS,
    val dailyStepGoalText: String = UserProfile.DEFAULT_DAILY_STEP_GOAL.toString(),
    val dailyStepGoalSlider: Int = UserProfile.DEFAULT_DAILY_STEP_GOAL,
    val dailyCalorieGoalText: String = UserProfile.DEFAULT_DAILY_CALORIE_GOAL.toString(),
    val dailyCalorieGoalSlider: Int = UserProfile.DEFAULT_DAILY_CALORIE_GOAL,
    val recommendationSummary: String? = null,
    val nameError: String? = null,
    val genderError: String? = null,
    val ageError: String? = null,
    val weightError: String? = null,
    val heightError: String? = null,
    val stepGoalError: String? = null,
    val calorieGoalError: String? = null,
    val isSaving: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
) {
    val isBusy: Boolean
        get() = isSaving || isLoggingOut

    companion object {
        const val STEP_PERSONAL_INFO = 1
        const val STEP_DAILY_TARGETS = 2
    }
}

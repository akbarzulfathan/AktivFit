package com.example.aktivfit.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.analytics.DailyTargetRecommendationCalculator
import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * ViewModel untuk layar [OnboardingSetupScreen] yang mengelola validasi biodata diri,
 * kalkulasi rekomendasi target BMR Mifflin-St Jeor, dan penyimpanan akhir ke Firestore.
 */
@HiltViewModel
class OnboardingSetupViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingSetupUiState())
    val uiState: StateFlow<OnboardingSetupUiState> = _uiState.asStateFlow()

    init {
        prefillFromCurrentUser()
    }

    private fun prefillFromCurrentUser() {
        viewModelScope.launch {
            val profile = authRepository.observeCurrentUserProfile().firstOrNull() ?: return@launch
            _uiState.update { state ->
                val resolvedStep = profile.dailyStepGoal.coerceIn(
                    DailyTargetRecommendationCalculator.MIN_STEP_GOAL,
                    DailyTargetRecommendationCalculator.MAX_STEP_GOAL
                )
                val resolvedCalorie = profile.dailyCalorieGoal.coerceIn(
                    DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL,
                    DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL
                )
                state.copy(
                    uid = profile.uid,
                    name = state.name.ifBlank { profile.name },
                    gender = state.gender.ifBlank { profile.gender },
                    ageText = state.ageText.ifBlank {
                        if (profile.age in 10..100) profile.age.toString() else ""
                    },
                    weightText = state.weightText.ifBlank {
                        if (profile.weightKg in 25.0..250.0) formatDecimalInput(profile.weightKg) else ""
                    },
                    heightText = state.heightText.ifBlank {
                        if (profile.heightCm in 100.0..230.0) formatDecimalInput(profile.heightCm) else ""
                    },
                    fitnessGoal = profile.fitnessGoal.ifBlank { FitnessGoalOptions.MAINTAIN_FITNESS },
                    dailyStepGoalText = resolvedStep.toString(),
                    dailyStepGoalSlider = resolvedStep,
                    dailyCalorieGoalText = resolvedCalorie.toString(),
                    dailyCalorieGoalSlider = resolvedCalorie
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, errorMessage = null) }
    }

    fun onGenderSelect(gender: String) {
        _uiState.update {
            it.copy(
                gender = gender,
                genderError = null,
                recommendationSummary = null,
                errorMessage = null
            )
        }
    }

    fun onAgeChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update {
            it.copy(
                ageText = filtered,
                ageError = null,
                recommendationSummary = null,
                errorMessage = null
            )
        }
    }

    fun onWeightChange(value: String) {
        val filtered = sanitizeDecimalInput(value, maxLength = 6)
        _uiState.update {
            it.copy(
                weightText = filtered,
                weightError = null,
                recommendationSummary = null,
                errorMessage = null
            )
        }
    }

    fun onHeightChange(value: String) {
        val filtered = sanitizeDecimalInput(value, maxLength = 6)
        _uiState.update {
            it.copy(
                heightText = filtered,
                heightError = null,
                recommendationSummary = null,
                errorMessage = null
            )
        }
    }

    fun onFitnessGoalSelect(goal: String) {
        _uiState.update {
            it.copy(
                fitnessGoal = goal,
                recommendationSummary = null,
                errorMessage = null
            )
        }
    }

    fun onStepGoalTextChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(6)
        val parsed = filtered.toIntOrNull()
        _uiState.update { state ->
            state.copy(
                dailyStepGoalText = filtered,
                dailyStepGoalSlider = parsed?.coerceIn(
                    DailyTargetRecommendationCalculator.MIN_STEP_GOAL,
                    DailyTargetRecommendationCalculator.MAX_STEP_GOAL
                ) ?: state.dailyStepGoalSlider,
                stepGoalError = null,
                errorMessage = null
            )
        }
    }

    fun onStepGoalSliderChange(steps: Int) {
        val clamped = steps.coerceIn(
            DailyTargetRecommendationCalculator.MIN_STEP_GOAL,
            DailyTargetRecommendationCalculator.MAX_STEP_GOAL
        )
        _uiState.update {
            it.copy(
                dailyStepGoalSlider = clamped,
                dailyStepGoalText = clamped.toString(),
                stepGoalError = null,
                errorMessage = null
            )
        }
    }

    fun onCalorieGoalTextChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(5)
        val parsed = filtered.toIntOrNull()
        _uiState.update { state ->
            state.copy(
                dailyCalorieGoalText = filtered,
                dailyCalorieGoalSlider = parsed?.coerceIn(
                    DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL,
                    DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL
                ) ?: state.dailyCalorieGoalSlider,
                calorieGoalError = null,
                errorMessage = null
            )
        }
    }

    fun onCalorieGoalSliderChange(calories: Int) {
        val clamped = calories.coerceIn(
            DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL,
            DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL
        )
        _uiState.update {
            it.copy(
                dailyCalorieGoalSlider = clamped,
                dailyCalorieGoalText = clamped.toString(),
                calorieGoalError = null,
                errorMessage = null
            )
        }
    }

    fun onNextToTargetsStep() {
        if (!validateStepOne()) return
        _uiState.update {
            it.copy(
                currentStep = OnboardingSetupUiState.STEP_DAILY_TARGETS,
                errorMessage = null
            )
        }
    }

    fun onBackToPersonalStep() {
        _uiState.update {
            it.copy(
                currentStep = OnboardingSetupUiState.STEP_PERSONAL_INFO,
                errorMessage = null
            )
        }
    }

    fun onCalculateAutoRecommendation() {
        val state = _uiState.value
        val age = state.ageText.trim().toIntOrNull()
        val weight = parseDecimal(state.weightText)
        val height = parseDecimal(state.heightText)

        if (state.gender.isBlank() ||
            age == null || age !in 10..100 ||
            weight == null || weight !in 25.0..250.0 ||
            height == null || height !in 100.0..230.0
        ) {
            _uiState.update {
                it.copy(
                    errorMessage = "Lengkapi data diri (jenis kelamin, usia, berat, tinggi) terlebih dahulu untuk menghitung rekomendasi otomatis."
                )
            }
            return
        }

        val recommendation = DailyTargetRecommendationCalculator.calculate(
            gender = state.gender,
            age = age,
            weightKg = weight,
            heightCm = height,
            fitnessGoal = state.fitnessGoal
        )

        _uiState.update {
            it.copy(
                dailyStepGoalSlider = recommendation.recommendedDailyStepGoal,
                dailyStepGoalText = recommendation.recommendedDailyStepGoal.toString(),
                dailyCalorieGoalSlider = recommendation.recommendedDailyCalorieGoal,
                dailyCalorieGoalText = recommendation.recommendedDailyCalorieGoal.toString(),
                recommendationSummary = recommendation.explanation,
                stepGoalError = null,
                calorieGoalError = null,
                errorMessage = null
            )
        }
    }

    fun onSubmitOnboarding() {
        val current = _uiState.value
        if (current.isBusy) return

        if (!validateStepOne()) {
            _uiState.update {
                it.copy(currentStep = OnboardingSetupUiState.STEP_PERSONAL_INFO)
            }
            return
        }

        val stepGoal = current.dailyStepGoalText.trim().toIntOrNull()
        val calorieGoal = current.dailyCalorieGoalText.trim().toIntOrNull()

        val stepError = when {
            stepGoal == null -> "Target langkah wajib diisi."
            stepGoal !in DailyTargetRecommendationCalculator.MIN_STEP_GOAL..DailyTargetRecommendationCalculator.MAX_STEP_GOAL ->
                "Target langkah harus antara 1.000 - 30.000 langkah."
            else -> null
        }
        val calorieError = when {
            calorieGoal == null -> "Target kalori wajib diisi."
            calorieGoal !in DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL..DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL ->
                "Target kalori harus antara 150 - 3.000 kcal."
            else -> null
        }

        if (stepError != null || calorieError != null) {
            _uiState.update {
                it.copy(
                    stepGoalError = stepError,
                    calorieGoalError = calorieError
                )
            }
            return
        }

        val age = current.ageText.trim().toInt()
        val weight = parseDecimal(current.weightText)!!
        val height = parseDecimal(current.heightText)!!

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val resolvedUid = current.uid.ifBlank {
                authRepository.observeCurrentUserProfile().firstOrNull()?.uid.orEmpty()
            }
            if (resolvedUid.isBlank()) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Sesi akun tidak ditemukan. Silakan masuk ulang."
                    )
                }
                return@launch
            }

            val result = authRepository.completeOnboarding(
                uid = resolvedUid,
                name = current.name.trim(),
                gender = current.gender,
                age = age,
                weightKg = weight,
                heightCm = height,
                fitnessGoal = current.fitnessGoal,
                dailyStepGoal = stepGoal!!,
                dailyCalorieGoal = calorieGoal!!
            )

            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isCompleted = true,
                        errorMessage = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = throwable.message
                            ?: "Gagal menyimpan data onboarding. Periksa koneksi lalu coba lagi."
                    )
                }
            }
        }
    }

    fun onLogout() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true, errorMessage = null) }
            authRepository.logout()
            _uiState.update { it.copy(isLoggingOut = false) }
        }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun validateStepOne(): Boolean {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        val age = current.ageText.trim().toIntOrNull()
        val weight = parseDecimal(current.weightText)
        val height = parseDecimal(current.heightText)

        val nameError = when {
            trimmedName.isEmpty() -> "Nama lengkap wajib diisi."
            trimmedName.length < 2 -> "Nama lengkap minimal 2 karakter."
            else -> null
        }
        val genderError = if (current.gender.isBlank()) {
            "Pilih jenis kelamin terlebih dahulu."
        } else {
            null
        }
        val ageError = when {
            age == null -> "Usia wajib diisi."
            age !in 10..100 -> "Usia harus antara 10 - 100 tahun."
            else -> null
        }
        val weightError = when {
            weight == null -> "Berat badan wajib diisi."
            weight !in 25.0..250.0 -> "Berat badan harus antara 25 - 250 kg."
            else -> null
        }
        val heightError = when {
            height == null -> "Tinggi badan wajib diisi."
            height !in 100.0..230.0 -> "Tinggi badan harus antara 100 - 230 cm."
            else -> null
        }

        val hasError = nameError != null ||
            genderError != null ||
            ageError != null ||
            weightError != null ||
            heightError != null

        if (hasError) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    genderError = genderError,
                    ageError = ageError,
                    weightError = weightError,
                    heightError = heightError
                )
            }
        }
        return !hasError
    }

    private fun parseDecimal(raw: String): Double? {
        return raw.trim().replace(',', '.').toDoubleOrNull()
    }

    private fun sanitizeDecimalInput(input: String, maxLength: Int): String {
        val sb = StringBuilder()
        var hasSeparator = false
        for (ch in input) {
            if (sb.length >= maxLength) break
            when {
                ch.isDigit() -> sb.append(ch)
                (ch == '.' || ch == ',') && !hasSeparator -> {
                    hasSeparator = true
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private fun formatDecimalInput(value: Double): String {
        val rounded = value.roundToInt().toDouble()
        return if (value == rounded) {
            rounded.toInt().toString()
        } else {
            value.toString()
        }
    }
}

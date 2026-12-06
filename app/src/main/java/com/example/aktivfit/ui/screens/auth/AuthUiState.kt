package com.example.aktivfit.ui.screens.auth

/**
 * State immutable untuk layar autentikasi ([LoginScreen] dan [RegisterScreen]).
 */
data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isGoogleLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val errorMessage: String? = null,
    val errorNonce: Long = 0L
) {
    val isBusy: Boolean
        get() = isLoading || isGoogleLoading
}

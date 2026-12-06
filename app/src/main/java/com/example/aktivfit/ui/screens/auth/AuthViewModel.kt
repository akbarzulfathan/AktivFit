package com.example.aktivfit.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.auth.GoogleSignInResult
import com.example.aktivfit.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk mengelola validasi input, login/registrasi email, dan Google Sign-In.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                confirmPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onToggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onLoginSubmit() {
        val current = _uiState.value
        if (current.isBusy) return

        val emailError = validateEmail(current.email)
        val passwordError = validateLoginPassword(current.password)

        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.loginWithEmail(
                email = current.email.trim(),
                password = current.password
            )
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, errorMessage = null) }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message
                            ?: "Gagal masuk. Periksa kembali email dan kata sandi Anda."
                    )
                }
            }
        }
    }

    fun onRegisterSubmit() {
        val current = _uiState.value
        if (current.isBusy) return

        val nameError = validateName(current.name)
        val emailError = validateEmail(current.email)
        val passwordError = validateRegisterPassword(current.password)
        val confirmError = validateConfirmPassword(current.password, current.confirmPassword)

        if (nameError != null || emailError != null || passwordError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.registerWithEmail(
                name = current.name.trim(),
                email = current.email.trim(),
                password = current.password
            )
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, errorMessage = null) }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message
                            ?: "Gagal mendaftarkan akun. Silakan coba lagi."
                    )
                }
            }
        }
    }

    fun onGoogleSignInStarted() {
        _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null) }
    }

    fun onGoogleSignInResult(result: GoogleSignInResult) {
        when (result) {
            GoogleSignInResult.Cancelled -> {
                _uiState.update { it.copy(isGoogleLoading = false) }
            }

            is GoogleSignInResult.Error -> {
                _uiState.update {
                    it.copy(
                        isGoogleLoading = false,
                        errorMessage = result.message
                    )
                }
            }

            is GoogleSignInResult.Success -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null) }
                    val authResult = authRepository.loginWithGoogle(result.idToken)
                    authResult.onSuccess {
                        _uiState.update { it.copy(isGoogleLoading = false, errorMessage = null) }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                isGoogleLoading = false,
                                errorMessage = throwable.message
                                    ?: "Gagal masuk dengan akun Google."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Nama lengkap wajib diisi."
            trimmed.length < 2 -> "Nama lengkap minimal 2 karakter."
            else -> null
        }
    }

    private fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Alamat email wajib diisi."
            !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches() -> "Format alamat email tidak valid."
            else -> null
        }
    }

    private fun validateLoginPassword(password: String): String? {
        return when {
            password.isEmpty() -> "Kata sandi wajib diisi."
            password.length < 6 -> "Kata sandi minimal 6 karakter."
            else -> null
        }
    }

    private fun validateRegisterPassword(password: String): String? {
        return when {
            password.isEmpty() -> "Kata sandi wajib diisi."
            password.length < 6 -> "Kata sandi minimal 6 karakter."
            else -> null
        }
    }

    private fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Konfirmasi kata sandi wajib diisi."
            confirmPassword != password -> "Konfirmasi kata sandi tidak cocok."
            else -> null
        }
    }
}

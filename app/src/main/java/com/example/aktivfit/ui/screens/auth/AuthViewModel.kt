package com.example.aktivfit.ui.screens.auth

import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.auth.GoogleSignInHelper
import com.example.aktivfit.data.auth.GoogleSignInResult
import com.example.aktivfit.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

/**
 * ViewModel untuk mengelola validasi input, login/registrasi email, dan Google Sign-In.
 * Menjadi satu-satunya sumber kebenaran untuk state loading (`isLoading` & `isGoogleLoading`).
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
            try {
                val result = authRepository.loginWithEmail(
                    email = current.email.trim(),
                    password = current.password
                )
                result.onSuccess {
                    _uiState.update { it.copy(errorMessage = null) }
                }.onFailure { throwable ->
                    showError(
                        throwable.message
                            ?: "Gagal masuk. Periksa kembali email dan kata sandi Anda."
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                showError(
                    e.message ?: "Gagal masuk. Periksa kembali email dan kata sandi Anda."
                )
            } finally {
                _uiState.update { it.copy(isLoading = false) }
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
            try {
                val result = authRepository.registerWithEmail(
                    name = current.name.trim(),
                    email = current.email.trim(),
                    password = current.password
                )
                result.onSuccess {
                    _uiState.update { it.copy(errorMessage = null) }
                }.onFailure { throwable ->
                    showError(
                        throwable.message
                            ?: "Gagal mendaftarkan akun. Silakan coba lagi."
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                showError(
                    e.message ?: "Gagal mendaftarkan akun. Silakan coba lagi."
                )
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * Alur tunggal Google Sign-In dengan satu sumber state [AuthUiState.isGoogleLoading].
     * Blok `finally` menjamin indikator loading selalu di-reset pada seluruh skenario
     * (sukses, batal, timeout, maupun error).
     */
    fun onGoogleSignInClick(context: Context) {
        if (_uiState.value.isBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null) }
            try {
                when (val credentialResult = GoogleSignInHelper.requestGoogleIdToken(context)) {
                    GoogleSignInResult.Cancelled -> {
                        showError("Login Google dibatalkan.")
                    }

                    is GoogleSignInResult.Error -> {
                        showError(credentialResult.message)
                    }

                    is GoogleSignInResult.Success -> {
                        val authResult = withTimeout(GOOGLE_AUTH_NETWORK_TIMEOUT_MS) {
                            authRepository.loginWithGoogle(credentialResult.idToken)
                        }
                        authResult.onSuccess {
                            _uiState.update { it.copy(errorMessage = null) }
                        }.onFailure { throwable ->
                            val msg = throwable.message?.takeIf { it.isNotBlank() }
                                ?: "Login Google gagal (${throwable.javaClass.simpleName})."
                            Log.d(GoogleSignInHelper.LOG_TAG, "[7] Error: $msg")
                            showError(msg)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                val msg =
                    "Koneksi ke server Google/Firebase terlalu lama (${e.javaClass.simpleName}). Periksa jaringan dan coba lagi."
                Log.d(GoogleSignInHelper.LOG_TAG, "[7] Error: $msg")
                showError(msg)
            } catch (ce: CancellationException) {
                Log.d(GoogleSignInHelper.LOG_TAG, "[7] Error: ViewModel coroutine cancelled")
                throw ce
            } catch (e: Exception) {
                val detail = e.message?.take(90).orEmpty()
                val suffix = if (detail.isNotBlank()) ": $detail" else ""
                val msg = "Login Google gagal (${e.javaClass.simpleName}$suffix)."
                Log.d(GoogleSignInHelper.LOG_TAG, "[7] Error: $msg")
                showError(msg)
            } finally {
                _uiState.update { it.copy(isGoogleLoading = false) }
            }
        }
    }

    private fun showError(message: String) {
        _uiState.update {
            it.copy(
                errorMessage = message,
                errorNonce = it.errorNonce + 1
            )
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

    private companion object {
        const val GOOGLE_AUTH_NETWORK_TIMEOUT_MS = 20_000L
    }
}

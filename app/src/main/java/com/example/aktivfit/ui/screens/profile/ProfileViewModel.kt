package com.example.aktivfit.ui.screens.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.local.ProfilePhotoStorage
import com.example.aktivfit.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk [ProfileScreen] yang mengelola pembaruan biodata, foto profil lokal + Firestore, dan logout.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val profilePhotoStorage: ProfilePhotoStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.observeCurrentUserProfile().collect { profile ->
                _uiState.update {
                    it.copy(
                        userProfile = profile,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onPhotoSelected(uri: Uri) {
        val currentProfile = _uiState.value.userProfile ?: return
        if (_uiState.value.isSavingPhoto) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPhoto = true, snackbarMessage = null) }
            val savedFileResult = profilePhotoStorage.saveProfilePhoto(
                uid = currentProfile.uid,
                sourceUri = uri
            )

            savedFileResult.onSuccess { localPhotoUri ->
                // Perbarui state lokal terlebih dahulu agar foto langsung tampil responsif.
                _uiState.update { state ->
                    state.copy(
                        userProfile = state.userProfile?.copy(photoUrl = localPhotoUri)
                    )
                }
                val syncResult = authRepository.updateProfilePhotoUrl(
                    uid = currentProfile.uid,
                    photoUrl = localPhotoUri
                )
                syncResult.onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingPhoto = false,
                            snackbarMessage = "Foto profil berhasil diperbarui."
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSavingPhoto = false,
                            snackbarMessage = throwable.message
                                ?: "Foto tersimpan lokal, namun gagal sinkron ke Firestore."
                        )
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSavingPhoto = false,
                        snackbarMessage = throwable.message
                            ?: "Gagal menyimpan foto profil. Silakan pilih gambar lain."
                    )
                }
            }
        }
    }

    fun onSaveProfile(
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ) {
        val currentProfile = _uiState.value.userProfile ?: return
        if (_uiState.value.isSavingProfile) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, snackbarMessage = null) }
            val result = authRepository.updateUserProfile(
                uid = currentProfile.uid,
                name = name.trim(),
                gender = gender.trim(),
                age = age,
                weightKg = weightKg,
                heightCm = heightCm,
                fitnessGoal = fitnessGoal,
                dailyStepGoal = dailyStepGoal,
                dailyCalorieGoal = dailyCalorieGoal
            )
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        snackbarMessage = "Profil & target harian berhasil disimpan."
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        snackbarMessage = throwable.message
                            ?: "Gagal memperbarui profil. Coba lagi."
                    )
                }
            }
        }
    }

    fun onLogout() {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            authRepository.logout()
            _uiState.update { it.copy(isLoggingOut = false) }
        }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}

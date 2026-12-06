package com.example.aktivfit.ui.screens.profile

import com.example.aktivfit.domain.model.UserProfile

/**
 * State immutable untuk layar [ProfileScreen].
 */
data class ProfileUiState(
    val userProfile: UserProfile? = null,
    val isLoading: Boolean = true,
    val isSavingProfile: Boolean = false,
    val isSavingPhoto: Boolean = false,
    val isLoggingOut: Boolean = false,
    val snackbarMessage: String? = null
)

package com.example.aktivfit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.data.local.ThemePreferencesRepository
import com.example.aktivfit.domain.model.ThemeMode
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Status sesi autentikasi tingkat aplikasi untuk menentukan tampilan Splash, Auth Graph, atau Main App.
 */
sealed interface AuthSessionState {
    data object Checking : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val userProfile: UserProfile) : AuthSessionState
}

/**
 * ViewModel tingkat aplikasi untuk mengamati preferensi tema persisten dan status sesi autentikasi real-time.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val themePreferencesRepository: ThemePreferencesRepository,
    authRepository: AuthRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ThemeMode.SYSTEM
        )

    val authSessionState: StateFlow<AuthSessionState> = authRepository
        .observeCurrentUserProfile()
        .map { profile ->
            if (profile != null) {
                AuthSessionState.Authenticated(profile)
            } else {
                AuthSessionState.Unauthenticated
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AuthSessionState.Checking
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferencesRepository.setThemeMode(mode)
        }
    }

    /**
     * Mengubah tema secara instan berdasarkan status tema gelap yang sedang aktif,
     * sehingga klik pertama dari mode [ThemeMode.SYSTEM] langsung beralih ke mode sebaliknya.
     */
    fun toggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(nextMode)
    }
}

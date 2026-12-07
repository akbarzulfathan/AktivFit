package com.example.aktivfit

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.domain.model.ThemeMode
import com.example.aktivfit.ui.navigation.AktivFitNavHost
import com.example.aktivfit.ui.theme.AktivFitTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartElapsedMs = SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            val isCheckingSession = mainViewModel.authSessionState.value is AuthSessionState.Checking
            val withinSafetyTimeout =
                (SystemClock.elapsedRealtime() - splashStartElapsedMs) < SPLASH_MAX_HOLD_MS
            isCheckingSession && withinSafetyTimeout
        }

        enableEdgeToEdge()
        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val authSessionState by mainViewModel.authSessionState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            AktivFitTheme(darkTheme = isDarkTheme) {
                AktivFitNavHost(
                    authSessionState = authSessionState,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { mainViewModel.toggleTheme(currentlyDark = isDarkTheme) },
                    onSelectThemeMode = mainViewModel::setThemeMode
                )
            }
        }
    }

    private companion object {
        const val SPLASH_MAX_HOLD_MS = 2_000L
    }
}

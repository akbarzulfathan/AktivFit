package com.example.aktivfit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.domain.model.ThemeMode
import com.example.aktivfit.ui.navigation.AktivFitNavHost
import com.example.aktivfit.ui.theme.AktivFitTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
}

package com.example.aktivfit

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AktivFitTheme {
                AktivFitRootShell()
            }
        }
    }
}

@Composable
private fun AktivFitRootShell(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard {
                Text(
                    text = "AktivFit",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AktivFitTheme.colors.accentTeal
                )
                Text(
                    text = "Fondasi arsitektur Hilt dan Design System siap digunakan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AktivFitTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Preview(
    name = "MainActivity Shell - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun AktivFitRootShellLightPreview() {
    AktivFitTheme(darkTheme = false) {
        AktivFitRootShell()
    }
}

@Preview(
    name = "MainActivity Shell - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun AktivFitRootShellDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        AktivFitRootShell()
    }
}

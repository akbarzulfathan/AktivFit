package com.example.aktivfit.ui.navigation

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.theme.AktivFitTheme

/**
 * Bottom Navigation Bar 5 tab bergaya bersih & adaptif Light/Dark AktivFit
 * dengan aksen Teal untuk tab aktif serta dukungan penuh edge-to-edge window insets.
 */
@Composable
fun AktivFitBottomBar(
    currentRoute: String?,
    onSelectDestination: (AktivFitDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = extendedColors.glassBorder
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = extendedColors.textPrimary,
            tonalElevation = 0.dp,
            windowInsets = NavigationBarDefaults.windowInsets
        ) {
            AktivFitDestination.entries.forEach { destination ->
                val isSelected = currentRoute == destination.route
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectDestination(destination) },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            contentDescription = destination.label
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = extendedColors.accentTeal,
                        selectedTextColor = extendedColors.accentTeal,
                        indicatorColor = extendedColors.accentTealContainer,
                        unselectedIconColor = extendedColors.textSecondary,
                        unselectedTextColor = extendedColors.textSecondary
                    )
                )
            }
        }
    }
}

@Preview(
    name = "AktivFitBottomBar - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun AktivFitBottomBarLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AktivFitBottomBar(
                currentRoute = AktivFitDestination.HOME.route,
                onSelectDestination = {}
            )
        }
    }
}

@Preview(
    name = "AktivFitBottomBar - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun AktivFitBottomBarDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AktivFitBottomBar(
                currentRoute = AktivFitDestination.HOME.route,
                onSelectDestination = {}
            )
        }
    }
}

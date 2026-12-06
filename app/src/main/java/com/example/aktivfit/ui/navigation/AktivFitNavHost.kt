package com.example.aktivfit.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.aktivfit.ui.screens.home.HomeScreen
import com.example.aktivfit.ui.screens.placeholder.FeaturePlaceholderScreen

/**
 * Kerangka navigasi utama AktivFit berbasis [Scaffold] + [NavHost] dengan 5 tab Bottom Navigation.
 */
@Composable
fun AktivFitNavHost(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val navigateToTab: (AktivFitDestination) -> Unit = { destination ->
        if (currentRoute != destination.route) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AktivFitBottomBar(
                currentRoute = currentRoute,
                onSelectDestination = navigateToTab
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AktivFitDestination.HOME.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(route = AktivFitDestination.HOME.route) {
                HomeScreen(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onProfileClick = { navigateToTab(AktivFitDestination.PROFILE) },
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.ACTIVITY.route) {
                FeaturePlaceholderScreen(
                    title = "Aktivitas & Olahraga",
                    description = "Pilihan multi-olahraga, pemanasan interaktif, coaching, dan live tracking GPS akan hadir di sini.",
                    sessionBadge = "Siap diisi di Sesi 4 & 5",
                    icon = AktivFitDestination.ACTIVITY.selectedIcon,
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.VENUES.route) {
                FeaturePlaceholderScreen(
                    title = "Lapangan & Jalur Lari",
                    description = "Pencarian lapangan olahraga terdekat dengan Google Maps dan pembuat rute lari akan hadir di sini.",
                    sessionBadge = "Siap diisi di Sesi 6",
                    icon = AktivFitDestination.VENUES.selectedIcon,
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.SHOP.route) {
                FeaturePlaceholderScreen(
                    title = "Toko Peralatan Olahraga",
                    description = "Katalog kurasi perlengkapan olahraga pilihan dan rekomendasi toko online akan hadir di sini.",
                    sessionBadge = "Siap diisi di Sesi 4",
                    icon = AktivFitDestination.SHOP.selectedIcon,
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.PROFILE.route) {
                FeaturePlaceholderScreen(
                    title = "Profil & Pengaturan",
                    description = "Pengelolaan biodata, foto profil, pengaturan tema terperinci, dan akun pengguna akan hadir di sini.",
                    sessionBadge = "Siap diisi di Sesi 3",
                    icon = AktivFitDestination.PROFILE.selectedIcon,
                    contentPadding = innerPadding
                )
            }
        }
    }
}

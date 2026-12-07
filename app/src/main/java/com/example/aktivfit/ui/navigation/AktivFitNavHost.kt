package com.example.aktivfit.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.aktivfit.AuthSessionState
import com.example.aktivfit.domain.model.ThemeMode
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.ui.screens.activity.SportCatalogScreen
import com.example.aktivfit.ui.screens.admin.AdminDashboardScreen
import com.example.aktivfit.ui.screens.analytics.HistoryAnalyticsScreen
import com.example.aktivfit.ui.screens.analytics.WorkoutDetailScreen
import com.example.aktivfit.ui.screens.analytics.WorkoutDetailViewModel
import com.example.aktivfit.ui.screens.auth.LoginScreen
import com.example.aktivfit.ui.screens.auth.RegisterScreen
import com.example.aktivfit.ui.screens.coaching.WarmUpAndCoachingScreen
import com.example.aktivfit.ui.screens.coaching.WarmUpAndCoachingViewModel
import com.example.aktivfit.ui.screens.explore.ExploreVenuesScreen
import com.example.aktivfit.ui.screens.home.HomeScreen
import com.example.aktivfit.ui.screens.ocr.OcrScanScreen
import com.example.aktivfit.ui.screens.onboarding.OnboardingSetupScreen
import com.example.aktivfit.ui.screens.profile.ProfileScreen
import com.example.aktivfit.ui.screens.shop.ShopScreen
import com.example.aktivfit.ui.screens.workout.ActiveWorkoutScreen
import com.example.aktivfit.ui.screens.workout.ActiveWorkoutViewModel
import com.example.aktivfit.ui.theme.AktivFitTheme

private const val ROUTE_AUTH_LOGIN = "auth_login"
private const val ROUTE_AUTH_REGISTER = "auth_register"
private const val ROUTE_ONBOARDING_SETUP = "onboarding_setup"
private const val ROUTE_ADMIN_DASHBOARD = "admin_dashboard"
private const val ROUTE_OCR_SCAN = "ocr_scan"
private const val ROUTE_HISTORY_ANALYTICS = "history_analytics"
private const val ROUTE_WORKOUT_DETAIL_BASE = "workout_detail"
private const val ROUTE_WORKOUT_DETAIL =
    "$ROUTE_WORKOUT_DETAIL_BASE/{${WorkoutDetailViewModel.ARG_WORKOUT_ID}}"
private const val KEY_WORKOUT_DELETED_MESSAGE = "workout_deleted_message"
private const val ROUTE_WARMUP_COACHING_BASE = "warmup_coaching"
private const val ROUTE_WARMUP_COACHING =
    "$ROUTE_WARMUP_COACHING_BASE?sport={${WarmUpAndCoachingViewModel.ARG_SPORT_CATEGORY}}"
private const val ROUTE_ACTIVE_WORKOUT_BASE = "active_workout"
private const val ROUTE_ACTIVE_WORKOUT =
    ROUTE_ACTIVE_WORKOUT_BASE +
        "?${ActiveWorkoutViewModel.ARG_SPORT_NAME}={${ActiveWorkoutViewModel.ARG_SPORT_NAME}}" +
        "&${ActiveWorkoutViewModel.ARG_CALORIES_PER_MIN}={${ActiveWorkoutViewModel.ARG_CALORIES_PER_MIN}}" +
        "&${ActiveWorkoutViewModel.ARG_IS_OUTDOOR}={${ActiveWorkoutViewModel.ARG_IS_OUTDOOR}}"

/**
 * Kerangka navigasi tingkat aplikasi AktivFit berbasis status sesi autentikasi dan peran pengguna.
 */
@Composable
fun AktivFitNavHost(
    authSessionState: AuthSessionState,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    when (authSessionState) {
        AuthSessionState.Checking -> {
            AktivFitSessionSplash(modifier = modifier)
        }

        AuthSessionState.Unauthenticated -> {
            AuthNavGraph(modifier = modifier)
        }

        is AuthSessionState.Authenticated -> {
            key(authSessionState.userProfile.uid) {
                MainAppNavHost(
                    userProfile = authSessionState.userProfile,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun AktivFitSessionSplash(
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(extendedColors.accentTealContainer)
                    .border(
                        width = 1.5.dp,
                        color = extendedColors.accentTeal.copy(alpha = 0.45f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                    contentDescription = "AktivFit",
                    tint = extendedColors.accentTeal,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "AktivFit",
                style = MaterialTheme.typography.headlineMedium,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Memeriksa sesi akun Anda...",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = extendedColors.accentTeal
            )
        }
    }
}

@Composable
private fun AuthNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_AUTH_LOGIN,
        modifier = modifier.fillMaxSize()
    ) {
        composable(route = ROUTE_AUTH_LOGIN) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(ROUTE_AUTH_REGISTER) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = ROUTE_AUTH_REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun MainAppNavHost(
    userProfile: UserProfile,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val bottomBarRoutes = AktivFitDestination.entries.map { it.route }.toSet()
    val showBottomBar = currentRoute in bottomBarRoutes
    val initialStartDestination = remember {
        if (userProfile.isOnboardingCompleted) {
            AktivFitDestination.HOME.route
        } else {
            ROUTE_ONBOARDING_SETUP
        }
    }

    // Jika status profil berubah menjadi belum onboarding (mis. dokumen baru sinkron),
    // arahkan ke onboarding_setup. Navigasi selesai ke HOME tetap hanya dipicu oleh
    // callback `onOnboardingCompleted` setelah `completeOnboarding(...)` sukses tersimpan.
    LaunchedEffect(userProfile.isOnboardingCompleted, currentRoute) {
        if (!userProfile.isOnboardingCompleted && currentRoute != null && currentRoute != ROUTE_ONBOARDING_SETUP) {
            navController.navigate(ROUTE_ONBOARDING_SETUP) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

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

    val openAdminDashboard: () -> Unit = {
        if (userProfile.isAdmin && currentRoute != ROUTE_ADMIN_DASHBOARD) {
            navController.navigate(ROUTE_ADMIN_DASHBOARD) {
                launchSingleTop = true
            }
        }
    }

    val openWarmUpAndCoaching: (String?) -> Unit = { sportCategory ->
        val trimmed = sportCategory?.trim().orEmpty()
        val route = if (trimmed.isNotEmpty()) {
            "$ROUTE_WARMUP_COACHING_BASE?sport=${Uri.encode(trimmed)}"
        } else {
            ROUTE_WARMUP_COACHING_BASE
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val openActiveWorkout: (com.example.aktivfit.domain.model.SportItem) -> Unit = { sport ->
        val encodedName = Uri.encode(sport.name.trim().ifEmpty { "Olahraga" })
        val safeCalories = sport.caloriesPerMinute.coerceAtLeast(1)
        val route = "$ROUTE_ACTIVE_WORKOUT_BASE" +
            "?${ActiveWorkoutViewModel.ARG_SPORT_NAME}=$encodedName" +
            "&${ActiveWorkoutViewModel.ARG_CALORIES_PER_MIN}=$safeCalories" +
            "&${ActiveWorkoutViewModel.ARG_IS_OUTDOOR}=${sport.isOutdoor}"
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val openOcrScan: () -> Unit = {
        if (currentRoute != ROUTE_OCR_SCAN) {
            navController.navigate(ROUTE_OCR_SCAN) {
                launchSingleTop = true
            }
        }
    }

    val openHistoryAnalytics: () -> Unit = {
        if (currentRoute != ROUTE_HISTORY_ANALYTICS) {
            navController.navigate(ROUTE_HISTORY_ANALYTICS) {
                launchSingleTop = true
            }
        }
    }

    val openWorkoutDetail: (String) -> Unit = { workoutId ->
        val cleanId = workoutId.trim()
        if (cleanId.isNotEmpty()) {
            navController.navigate("$ROUTE_WORKOUT_DETAIL_BASE/${Uri.encode(cleanId)}") {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                AktivFitBottomBar(
                    currentRoute = currentRoute,
                    onSelectDestination = navigateToTab
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialStartDestination,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(route = ROUTE_ONBOARDING_SETUP) {
                OnboardingSetupScreen(
                    onOnboardingCompleted = {
                        navController.navigate(AktivFitDestination.HOME.route) {
                            popUpTo(ROUTE_ONBOARDING_SETUP) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(route = AktivFitDestination.HOME.route) { entry ->
                val deletedMessage by entry.savedStateHandle
                    .getStateFlow<String?>(KEY_WORKOUT_DELETED_MESSAGE, null)
                    .collectAsStateWithLifecycle()

                HomeScreen(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onProfileClick = { navigateToTab(AktivFitDestination.PROFILE) },
                    onOpenShopTab = { navigateToTab(AktivFitDestination.SHOP) },
                    onOpenOcrScan = openOcrScan,
                    onOpenHistoryAnalytics = openHistoryAnalytics,
                    onOpenActivityTab = { navigateToTab(AktivFitDestination.ACTIVITY) },
                    onWorkoutClick = openWorkoutDetail,
                    deletedFeedbackMessage = deletedMessage,
                    onConsumeDeletedFeedback = {
                        entry.savedStateHandle[KEY_WORKOUT_DELETED_MESSAGE] = null
                    },
                    userProfile = userProfile,
                    onOpenAdminDashboard = if (userProfile.isAdmin) openAdminDashboard else null,
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.ACTIVITY.route) {
                SportCatalogScreen(
                    onOpenWarmUpAndCoaching = openWarmUpAndCoaching,
                    onStartWorkout = openActiveWorkout,
                    onOpenOcrScan = openOcrScan,
                    onOpenHistoryAnalytics = openHistoryAnalytics,
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.VENUES.route) {
                ExploreVenuesScreen(
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.SHOP.route) {
                ShopScreen(
                    contentPadding = innerPadding
                )
            }

            composable(route = AktivFitDestination.PROFILE.route) {
                ProfileScreen(
                    themeMode = themeMode,
                    onSelectThemeMode = onSelectThemeMode,
                    onOpenAdminDashboard = openAdminDashboard,
                    contentPadding = innerPadding
                )
            }

            composable(route = ROUTE_HISTORY_ANALYTICS) { entry ->
                val deletedMessage by entry.savedStateHandle
                    .getStateFlow<String?>(KEY_WORKOUT_DELETED_MESSAGE, null)
                    .collectAsStateWithLifecycle()

                HistoryAnalyticsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onWorkoutClick = openWorkoutDetail,
                    onStartWorkoutCatalog = {
                        navController.popBackStack()
                        navigateToTab(AktivFitDestination.ACTIVITY)
                    },
                    onOpenOcrScan = openOcrScan,
                    deletedFeedbackMessage = deletedMessage,
                    onConsumeDeletedFeedback = {
                        entry.savedStateHandle[KEY_WORKOUT_DELETED_MESSAGE] = null
                    }
                )
            }

            composable(
                route = ROUTE_WORKOUT_DETAIL,
                arguments = listOf(
                    navArgument(WorkoutDetailViewModel.ARG_WORKOUT_ID) {
                        type = NavType.StringType
                    }
                )
            ) {
                WorkoutDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onDeletedSuccess = { message ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(KEY_WORKOUT_DELETED_MESSAGE, message)
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = ROUTE_WARMUP_COACHING,
                arguments = listOf(
                    navArgument(WarmUpAndCoachingViewModel.ARG_SPORT_CATEGORY) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                WarmUpAndCoachingScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = ROUTE_ACTIVE_WORKOUT,
                arguments = listOf(
                    navArgument(ActiveWorkoutViewModel.ARG_SPORT_NAME) {
                        type = NavType.StringType
                        defaultValue = "Lari"
                    },
                    navArgument(ActiveWorkoutViewModel.ARG_CALORIES_PER_MIN) {
                        type = NavType.IntType
                        defaultValue = 8
                    },
                    navArgument(ActiveWorkoutViewModel.ARG_IS_OUTDOOR) {
                        type = NavType.BoolType
                        defaultValue = true
                    }
                )
            ) {
                ActiveWorkoutScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = ROUTE_OCR_SCAN) {
                OcrScanScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = ROUTE_ADMIN_DASHBOARD) {
                if (userProfile.isAdmin) {
                    AdminDashboardScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }
}

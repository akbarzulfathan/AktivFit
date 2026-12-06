package com.example.aktivfit.ui.screens.workout

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.service.ActiveWorkoutState
import com.example.aktivfit.service.WorkoutTrackingService
import com.example.aktivfit.service.WorkoutTrackingStatus
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.formatDistanceKm
import com.example.aktivfit.ui.utils.formatElapsedTime
import com.example.aktivfit.ui.utils.formatPace
import com.example.aktivfit.ui.utils.sportIconFor

/**
 * Layar Pelacakan Latihan Real-Time (Mode Outdoor dengan OpenStreetMap `osmdroid` & GPS,
 * serta Mode Indoor dengan fokus timer & estimasi kalori) lengkap dengan Runtime Permissions
 * dan Ringkasan Pasca-Latihan.
 */
@Composable
fun ActiveWorkoutScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveWorkoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val locationGranted = WorkoutTrackingService.hasLocationPermission(context)
        val notificationGranted = WorkoutTrackingService.hasNotificationPermission(context)
        viewModel.onPermissionsEvaluated(
            locationGranted = locationGranted,
            notificationGranted = notificationGranted
        )
    }

    val requestNeededPermissions: () -> Unit = {
        val permissions = buildList {
            if (uiState.workoutState.isOutdoor) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        } else {
            viewModel.refreshPermissionStatus()
        }
    }

    // Minta izin secara otomatis saat layar pertama kali dibuka jika belum lengkap
    LaunchedEffect(uiState.workoutState.isOutdoor) {
        viewModel.refreshPermissionStatus()
        val needsLocation = uiState.workoutState.isOutdoor &&
            !WorkoutTrackingService.hasLocationPermission(context)
        val needsNotification = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) &&
            !WorkoutTrackingService.hasNotificationPermission(context)
        if ((needsLocation || needsNotification) && !uiState.hasRequestedPermissions) {
            requestNeededPermissions()
        }
    }

    // Tampilkan Snackbar ramah (mis. ketika sinyal GPS belum ditemukan saat tombol recenter ditekan)
    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = message)
        viewModel.onSnackbarShown()
    }

    // Cek ulang izin saat pengguna kembali dari halaman Pengaturan Aplikasi
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.isCompletedAndShouldClose) {
        if (uiState.isCompletedAndShouldClose) {
            onNavigateBack()
        }
    }

    // Proteksi tombol kembali fisik/gestur saat sesi berjalan atau rekap sedang terbuka
    BackHandler(enabled = uiState.isSessionActive || uiState.showSummaryDialog) {
        viewModel.onRequestNavigateBack()
    }

    ActiveWorkoutScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = viewModel::onRequestNavigateBack,
        onRequestPermissions = requestNeededPermissions,
        onOpenAppSettings = { openAppSettings(context) },
        onStartWorkout = viewModel::onStartWorkout,
        onPauseWorkout = viewModel::onPauseWorkout,
        onResumeWorkout = viewModel::onResumeWorkout,
        onRequestFinish = viewModel::onRequestFinishWorkout,
        onDismissFinishDialog = viewModel::onDismissFinishDialog,
        onConfirmFinish = viewModel::onConfirmFinishWorkout,
        onDismissExitDialog = viewModel::onDismissExitDialog,
        onConfirmExitAndDiscard = viewModel::onConfirmExitAndDiscard,
        onSaveWorkout = viewModel::onSaveWorkout,
        onDiscardSummary = viewModel::onDiscardSummary,
        onClearSaveError = viewModel::onClearSaveError,
        onRecenterMap = viewModel::onRecenterMap,
        onUserPanMap = viewModel::onUserPanMap,
        modifier = modifier
    )
}

@Composable
fun ActiveWorkoutScreenContent(
    uiState: ActiveWorkoutUiState,
    onNavigateBack: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onStartWorkout: () -> Unit,
    onPauseWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onRequestFinish: () -> Unit,
    onDismissFinishDialog: () -> Unit,
    onConfirmFinish: () -> Unit,
    onDismissExitDialog: () -> Unit,
    onConfirmExitAndDiscard: () -> Unit,
    onSaveWorkout: () -> Unit,
    onDiscardSummary: () -> Unit,
    onClearSaveError: () -> Unit,
    onRecenterMap: () -> Unit,
    onUserPanMap: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val extendedColors = AktivFitTheme.colors
    val workoutState = uiState.workoutState

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header layar pelacakan
            WorkoutTopHeader(
                sportName = workoutState.sportName,
                isOutdoor = workoutState.isOutdoor,
                status = workoutState.status,
                onNavigateBack = onNavigateBack
            )

            // Banner non-blocking bila izin notifikasi ditolak di Android 13+
            if (!uiState.isNotificationPermissionGranted && !uiState.requiresLocationBeforeStart) {
                NotificationPermissionBanner(
                    onRequestPermission = onRequestPermissions,
                    onOpenSettings = onOpenAppSettings
                )
            }

            // Area konten utama: Outdoor (Peta osmdroid / Permission rationale) atau Indoor (Fokus Timer)
            if (workoutState.isOutdoor) {
                if (uiState.requiresLocationBeforeStart) {
                    LocationPermissionRequiredCard(
                        sportName = workoutState.sportName,
                        onRetryPermission = onRequestPermissions,
                        onOpenSettings = onOpenAppSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    OsmWorkoutMap(
                        routePoints = workoutState.routePoints,
                        currentLocation = uiState.effectiveCurrentLocation,
                        isGpsSignalReady = uiState.isGpsReadyForDisplay,
                        autoFollowLocation = uiState.autoFollowLocation,
                        recenterToken = uiState.recenterToken,
                        onRecenterClick = onRecenterMap,
                        onUserPanMap = onUserPanMap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                OutdoorMetricsGlassPanel(workoutState = workoutState)
            } else {
                IndoorFocusWorkoutPanel(
                    workoutState = workoutState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            // Kontrol bawah ergonomis
            WorkoutControlBar(
                status = workoutState.status,
                startEnabled = !uiState.requiresLocationBeforeStart,
                onStart = onStartWorkout,
                onPause = onPauseWorkout,
                onResume = onResumeWorkout,
                onFinish = onRequestFinish
            )
        }

        // Host Snackbar untuk umpan balik ramah (mis. GPS belum ditemukan)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 78.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = extendedColors.cardSurface,
                contentColor = extendedColors.textPrimary,
                actionColor = extendedColors.accentTeal,
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Dialog konfirmasi sebelum mengakhiri latihan
        if (uiState.showFinishConfirmDialog) {
            AlertDialog(
                onDismissRequest = onDismissFinishDialog,
                containerColor = extendedColors.cardSurface,
                titleContentColor = extendedColors.textPrimary,
                textContentColor = extendedColors.textSecondary,
                title = {
                    Text(
                        text = "Akhiri Sesi Latihan?",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = "Pelacakan ${workoutState.sportName} akan dihentikan dan ringkasan hasil latihan akan ditampilkan untuk disimpan.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmFinish,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extendedColors.heartRateRose,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(text = "Ya, Selesai")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissFinishDialog) {
                        Text(
                            text = "Lanjutkan Latihan",
                            color = extendedColors.accentTeal
                        )
                    }
                }
            )
        }

        // Dialog proteksi saat menekan tombol kembali sewaktu latihan berjalan
        if (uiState.showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = onDismissExitDialog,
                containerColor = extendedColors.cardSurface,
                titleContentColor = extendedColors.textPrimary,
                textContentColor = extendedColors.textSecondary,
                title = {
                    Text(
                        text = "Keluar dan Buang Sesi?",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = "Sesi latihan ini belum disimpan. Jika Anda keluar sekarang, progres latihan akan dibuang.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmExitAndDiscard,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extendedColors.heartRateRose,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(text = "Buang & Keluar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissExitDialog) {
                        Text(
                            text = "Tetap di Sini",
                            color = extendedColors.accentTeal
                        )
                    }
                }
            )
        }

        // Dialog Ringkasan Pasca-Latihan
        if (uiState.showSummaryDialog) {
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    usePlatformDefaultWidth = false
                )
            ) {
                WorkoutSummarySheetContent(
                    workoutState = workoutState,
                    isSaving = uiState.isSaving,
                    saveErrorMessage = uiState.saveErrorMessage,
                    onSaveWorkout = onSaveWorkout,
                    onDiscardWorkout = onDiscardSummary,
                    onDismissError = onClearSaveError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun WorkoutTopHeader(
    sportName: String,
    isOutdoor: Boolean,
    status: WorkoutTrackingStatus,
    onNavigateBack: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    val (statusLabel, statusBg, statusFg) = when (status) {
        WorkoutTrackingStatus.IDLE -> Triple(
            "Siap Mulai",
            extendedColors.statusInfoContainer,
            extendedColors.statusInfo
        )

        WorkoutTrackingStatus.RUNNING -> Triple(
            "Aktif",
            extendedColors.statusPositiveContainer,
            extendedColors.statusPositive
        )

        WorkoutTrackingStatus.PAUSED -> Triple(
            "Dijeda",
            extendedColors.statusWarningContainer,
            extendedColors.statusWarning
        )

        WorkoutTrackingStatus.FINISHED -> Triple(
            "Selesai",
            extendedColors.accentTealContainer,
            extendedColors.accentTeal
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(extendedColors.glassSurface)
                .border(1.dp, extendedColors.glassBorder, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                tint = extendedColors.textPrimary
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = sportName,
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isOutdoor) "Pelacakan Outdoor • GPS" else "Pelacakan Indoor • Timer",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(statusBg)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = statusLabel,
                style = AktivFitNumericStyles.badgeLabel,
                color = statusFg
            )
        }
    }
}

@Composable
private fun NotificationPermissionBanner(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = extendedColors.statusWarning,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Aktifkan notifikasi agar status timer tampil saat layar terkunci.",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRequestPermission,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Izinkan",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.accentTeal
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Pengaturan",
                    tint = extendedColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionRequiredCard(
    sportName: String,
    onRetryPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(extendedColors.heartRateRoseContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOff,
                    contentDescription = null,
                    tint = extendedColors.heartRateRose,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Izin Lokasi Diperlukan",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Aktifkan akses lokasi presisi agar AktivFit dapat merekam rute $sportName di peta OpenStreetMap, menghitung jarak tempuh, dan pace secara real-time.",
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.textPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pengaturan",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onRetryPermission,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = "Coba Lagi",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OutdoorMetricsGlassPanel(
    workoutState: ActiveWorkoutState
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Durasi utama HH:MM:SS dengan tabular numerals
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DURASI LATIHAN",
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatElapsedTime(workoutState.elapsedSeconds),
                style = AktivFitNumericStyles.metricHero,
                color = extendedColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = extendedColors.glassBorder)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CompactMetricColumn(
                icon = Icons.Rounded.Route,
                label = "Jarak",
                value = formatDistanceKm(workoutState.distanceMeters),
                unit = "km",
                accentColor = extendedColors.accentTeal,
                modifier = Modifier.weight(1f)
            )
            CompactMetricColumn(
                icon = Icons.Rounded.Speed,
                label = "Pace",
                value = formatPace(workoutState.currentPaceSecPerKm),
                unit = "min/km",
                accentColor = extendedColors.statusInfo,
                modifier = Modifier.weight(1f)
            )
            CompactMetricColumn(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "Kalori",
                value = workoutState.caloriesBurned.toString(),
                unit = "kcal",
                accentColor = extendedColors.heartRateRose,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun IndoorFocusWorkoutPanel(
    workoutState: ActiveWorkoutState,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val isRunning = workoutState.status == WorkoutTrackingStatus.RUNNING

    val pulseScale = if (isRunning) {
        val transition = rememberInfiniteTransition(label = "indoor_pulse")
        val animated by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "indoor_pulse_scale"
        )
        animated
    } else {
        1f
    }

    val (zoneLabel, zoneBg, zoneFg) = when {
        workoutState.status == WorkoutTrackingStatus.IDLE -> Triple(
            "Siap Memulai Sesi",
            extendedColors.statusInfoContainer,
            extendedColors.statusInfo
        )

        workoutState.status == WorkoutTrackingStatus.PAUSED -> Triple(
            "Istirahat Sejenak",
            extendedColors.statusWarningContainer,
            extendedColors.statusWarning
        )

        workoutState.caloriesPerMinute >= 10 -> Triple(
            "Zona Intensitas Tinggi",
            extendedColors.heartRateRoseContainer,
            extendedColors.heartRateRose
        )

        workoutState.caloriesPerMinute >= 6 -> Triple(
            "Zona Pembakaran Aktif",
            extendedColors.accentTealContainer,
            extendedColors.accentTeal
        )

        else -> Triple(
            "Zona Pemulihan & Mobilitas",
            extendedColors.statusPositiveContainer,
            extendedColors.statusPositive
        )
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        // Kartu fokus timer besar
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(92.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(extendedColors.accentTealGlow)
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(extendedColors.accentTealContainer)
                            .border(1.5.dp, extendedColors.accentTeal.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sportIconFor(workoutState.sportName),
                            contentDescription = workoutState.sportName,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(zoneBg)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = zoneLabel,
                        style = AktivFitNumericStyles.badgeLabel,
                        color = zoneFg
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "DURASI AKTIF",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.textSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatElapsedTime(workoutState.elapsedSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    color = extendedColors.textPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Timer tetap berjalan akurat meski layar dikunci.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Dua kartu metrik kalori & intensitas di bawah timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = extendedColors.heartRateRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Estimasi Kalori",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = workoutState.caloriesBurned.toString(),
                        style = AktivFitNumericStyles.metricLarge,
                        color = extendedColors.heartRateRose
                    )
                    Text(
                        text = "kcal",
                        style = AktivFitNumericStyles.metricUnit,
                        color = extendedColors.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            GlassCard(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Laju Pembakaran",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = workoutState.caloriesPerMinute.toString(),
                        style = AktivFitNumericStyles.metricLarge,
                        color = extendedColors.accentTeal
                    )
                    Text(
                        text = "kcal/mnt",
                        style = AktivFitNumericStyles.metricUnit,
                        color = extendedColors.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMetricColumn(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.textSecondary
            )
        }
        Text(
            text = value,
            style = AktivFitNumericStyles.metricMedium,
            color = extendedColors.textPrimary
        )
        Text(
            text = unit,
            style = AktivFitNumericStyles.metricUnit,
            color = extendedColors.textSecondary
        )
    }
}

@Composable
private fun WorkoutControlBar(
    status: WorkoutTrackingStatus,
    startEnabled: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    when (status) {
        WorkoutTrackingStatus.IDLE -> {
            Button(
                onClick = onStart,
                enabled = startEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mulai Latihan",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        WorkoutTrackingStatus.RUNNING, WorkoutTrackingStatus.PAUSED -> {
            val isPaused = status == WorkoutTrackingStatus.PAUSED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = if (isPaused) onResume else onPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPaused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extendedColors.statusWarningContainer
                        },
                        contentColor = if (isPaused) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            extendedColors.statusWarning
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPaused) "Lanjut" else "Jeda",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = onFinish,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extendedColors.heartRateRose,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Selesai",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        WorkoutTrackingStatus.FINISHED -> {
            // Rekap pasca-latihan sedang ditampilkan di dialog
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun WorkoutSummarySheetContent(
    workoutState: ActiveWorkoutState,
    isSaving: Boolean,
    saveErrorMessage: String?,
    onSaveWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = extendedColors.cardSurface,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(extendedColors.accentTealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ringkasan Latihan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = extendedColors.textPrimary
                    )
                    Text(
                        text = "${workoutState.sportName} • ${if (workoutState.isOutdoor) "Outdoor (GPS)" else "Indoor"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary
                    )
                }
            }

            HorizontalDivider(color = extendedColors.glassBorder)

            // Grid metrik ringkasan 2x2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatTile(
                    label = "Durasi Total",
                    value = formatElapsedTime(workoutState.elapsedSeconds),
                    unit = "jam:mnt:dtk",
                    valueColor = extendedColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Estimasi Kalori",
                    value = workoutState.caloriesBurned.toString(),
                    unit = "kcal",
                    valueColor = extendedColors.heartRateRose,
                    modifier = Modifier.weight(1f)
                )
            }

            if (workoutState.isOutdoor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStatTile(
                        label = "Jarak Tempuh",
                        value = formatDistanceKm(workoutState.distanceMeters),
                        unit = "km",
                        valueColor = extendedColors.accentTeal,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatTile(
                        label = "Pace Rata-rata",
                        value = formatPace(workoutState.currentPaceSecPerKm),
                        unit = "min/km",
                        valueColor = extendedColors.statusInfo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!saveErrorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extendedColors.heartRateRoseContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = saveErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError) {
                        Text(
                            text = "Tutup",
                            color = extendedColors.heartRateRose
                        )
                    }
                }
            }

            Text(
                text = "Data akan disimpan langsung ke perangkat (offline-first) dan disinkronkan otomatis ke akun Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDiscardWorkout,
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.heartRateRose
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Buang")
                }

                Button(
                    onClick = onSaveWorkout,
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Menyimpan...")
                    } else {
                        Text(
                            text = "Simpan Latihan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extendedColors.textSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = AktivFitNumericStyles.metricMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = unit,
            style = AktivFitNumericStyles.metricUnit,
            color = extendedColors.textSecondary
        )
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

// =============================================================================
// Preview Light & Dark Mode (Outdoor, Indoor, dan Ringkasan Pasca-Latihan)
// =============================================================================

private val sampleOutdoorState = ActiveWorkoutUiState(
    workoutState = ActiveWorkoutState(
        status = WorkoutTrackingStatus.RUNNING,
        sportName = "Lari",
        isOutdoor = true,
        caloriesPerMinute = 11,
        elapsedSeconds = 1945L,
        distanceMeters = 5240.0,
        currentPaceSecPerKm = 371,
        caloriesBurned = 357,
        routePoints = listOf(
            RoutePoint(-6.2088, 106.8456, 1_700_000_000_000L),
            RoutePoint(-6.2075, 106.8469, 1_700_000_030_000L)
        ),
        isGpsSignalReady = true
    ),
    isLocationPermissionGranted = true,
    isNotificationPermissionGranted = true
)

private val sampleIndoorState = ActiveWorkoutUiState(
    workoutState = ActiveWorkoutState(
        status = WorkoutTrackingStatus.RUNNING,
        sportName = "Yoga",
        isOutdoor = false,
        caloriesPerMinute = 5,
        elapsedSeconds = 1280L,
        distanceMeters = 0.0,
        currentPaceSecPerKm = 0,
        caloriesBurned = 107,
        isGpsSignalReady = true
    ),
    isLocationPermissionGranted = false,
    isNotificationPermissionGranted = true
)

@Preview(
    name = "ActiveWorkout Outdoor - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun ActiveWorkoutOutdoorLightPreview() {
    AktivFitTheme(darkTheme = false) {
        ActiveWorkoutScreenContent(
            uiState = sampleOutdoorState,
            onNavigateBack = {},
            onRequestPermissions = {},
            onOpenAppSettings = {},
            onStartWorkout = {},
            onPauseWorkout = {},
            onResumeWorkout = {},
            onRequestFinish = {},
            onDismissFinishDialog = {},
            onConfirmFinish = {},
            onDismissExitDialog = {},
            onConfirmExitAndDiscard = {},
            onSaveWorkout = {},
            onDiscardSummary = {},
            onClearSaveError = {},
            onRecenterMap = {},
            onUserPanMap = {}
        )
    }
}

@Preview(
    name = "ActiveWorkout Outdoor - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ActiveWorkoutOutdoorDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        ActiveWorkoutScreenContent(
            uiState = sampleOutdoorState,
            onNavigateBack = {},
            onRequestPermissions = {},
            onOpenAppSettings = {},
            onStartWorkout = {},
            onPauseWorkout = {},
            onResumeWorkout = {},
            onRequestFinish = {},
            onDismissFinishDialog = {},
            onConfirmFinish = {},
            onDismissExitDialog = {},
            onConfirmExitAndDiscard = {},
            onSaveWorkout = {},
            onDiscardSummary = {},
            onClearSaveError = {},
            onRecenterMap = {},
            onUserPanMap = {}
        )
    }
}

@Preview(
    name = "ActiveWorkout Indoor - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun ActiveWorkoutIndoorLightPreview() {
    AktivFitTheme(darkTheme = false) {
        ActiveWorkoutScreenContent(
            uiState = sampleIndoorState,
            onNavigateBack = {},
            onRequestPermissions = {},
            onOpenAppSettings = {},
            onStartWorkout = {},
            onPauseWorkout = {},
            onResumeWorkout = {},
            onRequestFinish = {},
            onDismissFinishDialog = {},
            onConfirmFinish = {},
            onDismissExitDialog = {},
            onConfirmExitAndDiscard = {},
            onSaveWorkout = {},
            onDiscardSummary = {},
            onClearSaveError = {},
            onRecenterMap = {},
            onUserPanMap = {}
        )
    }
}

@Preview(
    name = "ActiveWorkout Indoor - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ActiveWorkoutIndoorDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        ActiveWorkoutScreenContent(
            uiState = sampleIndoorState,
            onNavigateBack = {},
            onRequestPermissions = {},
            onOpenAppSettings = {},
            onStartWorkout = {},
            onPauseWorkout = {},
            onResumeWorkout = {},
            onRequestFinish = {},
            onDismissFinishDialog = {},
            onConfirmFinish = {},
            onDismissExitDialog = {},
            onConfirmExitAndDiscard = {},
            onSaveWorkout = {},
            onDiscardSummary = {},
            onClearSaveError = {},
            onRecenterMap = {},
            onUserPanMap = {}
        )
    }
}

@Preview(
    name = "WorkoutSummary - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun WorkoutSummaryLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WorkoutSummarySheetContent(
                workoutState = sampleOutdoorState.workoutState,
                isSaving = false,
                saveErrorMessage = null,
                onSaveWorkout = {},
                onDiscardWorkout = {},
                onDismissError = {},
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@Preview(
    name = "WorkoutSummary - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun WorkoutSummaryDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WorkoutSummarySheetContent(
                workoutState = sampleOutdoorState.workoutState,
                isSaving = false,
                saveErrorMessage = null,
                onSaveWorkout = {},
                onDiscardWorkout = {},
                onDismissError = {},
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

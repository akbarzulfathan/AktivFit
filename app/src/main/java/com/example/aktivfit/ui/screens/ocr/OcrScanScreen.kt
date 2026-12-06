package com.example.aktivfit.ui.screens.ocr

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import java.io.File

@Composable
fun OcrScanScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OcrScanViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCameraRef by remember { mutableStateOf<Camera?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onGalleryImageSelected(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onGalleryImageSelected(uri)
        }
    }

    val launchGalleryPicker: () -> Unit = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            legacyGalleryLauncher.launch("image/*")
        } catch (_: Exception) {
            legacyGalleryLauncher.launch("image/*")
        }
    }

    // Lepas seluruh binding kamera saat berpindah ke Fase 2 (REVIEW) agar hemat baterai & aman
    LaunchedEffect(uiState.phase) {
        if (uiState.phase == OcrScanPhase.REVIEW) {
            runCatching {
                boundCameraRef?.cameraControl?.enableTorch(false)
                cameraProviderRef?.unbindAll()
            }
            boundCameraRef = null
            imageCaptureRef = null
        }
    }

    // Sinkronkan status Flash/Torch ke kamera aktif
    LaunchedEffect(uiState.isFlashEnabled, boundCameraRef) {
        val camera = boundCameraRef ?: return@LaunchedEffect
        if (camera.cameraInfo.hasFlashUnit()) {
            runCatching { camera.cameraControl.enableTorch(uiState.isFlashEnabled) }
        }
    }

    LaunchedEffect(uiState.snackbarMessage, uiState.messageNonce) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                boundCameraRef?.cameraControl?.enableTorch(false)
                cameraProviderRef?.unbindAll()
            }
            boundCameraRef = null
            imageCaptureRef = null
        }
    }

    OcrScanScreenContent(
        uiState = uiState,
        hasCameraPermission = hasCameraPermission,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onRequestCameraPermission = {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        },
        onToggleFlash = viewModel::onToggleFlash,
        onCaptureClick = {
            val capture = imageCaptureRef
            if (capture == null) {
                viewModel.onImageCaptureError(
                    "Kamera belum siap. Gunakan tombol Galeri untuk memilih foto."
                )
            } else {
                capturePhotoToCache(
                    context = context,
                    imageCapture = capture,
                    onCaptured = viewModel::onPhotoCaptured,
                    onError = viewModel::onImageCaptureError
                )
            }
        },
        onPickFromGallery = launchGalleryPicker,
        onCameraBound = { provider, camera, capture ->
            cameraProviderRef = provider
            boundCameraRef = camera
            imageCaptureRef = capture
            viewModel.onCameraUnavailable(null)
            viewModel.onFlashAvailabilityChanged(camera.cameraInfo.hasFlashUnit())
        },
        onCameraBindFailed = { reason ->
            boundCameraRef = null
            imageCaptureRef = null
            viewModel.onFlashAvailabilityChanged(false)
            viewModel.onCameraUnavailable(reason)
        },
        onSelectSport = viewModel::onSelectSport,
        onDurationMinutesChange = viewModel::onDurationMinutesChange,
        onDurationSecondsChange = viewModel::onDurationSecondsChange,
        onDistanceKmChange = viewModel::onDistanceKmChange,
        onCaloriesChange = viewModel::onCaloriesChange,
        onHeartRateChange = viewModel::onHeartRateChange,
        onToggleRawTextExpanded = viewModel::onToggleRawTextExpanded,
        onRescan = viewModel::onRescan,
        onSaveWorkout = viewModel::onSaveWorkout,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrScanScreenContent(
    uiState: OcrScanUiState,
    hasCameraPermission: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onToggleFlash: () -> Unit,
    onCaptureClick: () -> Unit,
    onPickFromGallery: () -> Unit,
    onCameraBound: (ProcessCameraProvider, Camera, ImageCapture) -> Unit,
    onCameraBindFailed: (String) -> Unit,
    onSelectSport: (String) -> Unit,
    onDurationMinutesChange: (String) -> Unit,
    onDurationSecondsChange: (String) -> Unit,
    onDistanceKmChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onToggleRawTextExpanded: () -> Unit,
    onRescan: () -> Unit,
    onSaveWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (uiState.phase == OcrScanPhase.CAMERA) {
                            "Smart OCR Scan"
                        } else {
                            "Konfirmasi Hasil Scan"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = extendedColors.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = extendedColors.textPrimary,
                    actionColor = extendedColors.accentTeal,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.phase) {
                OcrScanPhase.CAMERA -> {
                    OcrCameraPhaseContent(
                        uiState = uiState,
                        hasCameraPermission = hasCameraPermission,
                        onRequestCameraPermission = onRequestCameraPermission,
                        onToggleFlash = onToggleFlash,
                        onCaptureClick = onCaptureClick,
                        onPickFromGallery = onPickFromGallery,
                        onCameraBound = onCameraBound,
                        onCameraBindFailed = onCameraBindFailed
                    )
                }

                OcrScanPhase.REVIEW -> {
                    OcrReviewPhaseContent(
                        uiState = uiState,
                        onSelectSport = onSelectSport,
                        onDurationMinutesChange = onDurationMinutesChange,
                        onDurationSecondsChange = onDurationSecondsChange,
                        onDistanceKmChange = onDistanceKmChange,
                        onCaloriesChange = onCaloriesChange,
                        onHeartRateChange = onHeartRateChange,
                        onToggleRawTextExpanded = onToggleRawTextExpanded,
                        onRescan = onRescan,
                        onSaveWorkout = onSaveWorkout,
                        onFinishNavigateBack = onNavigateBack
                    )
                }
            }

            if (uiState.isProcessingOcr) {
                OcrProcessingOverlay()
            }
        }
    }
}

@Composable
private fun OcrCameraPhaseContent(
    uiState: OcrScanUiState,
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit,
    onToggleFlash: () -> Unit,
    onCaptureClick: () -> Unit,
    onPickFromGallery: () -> Unit,
    onCameraBound: (ProcessCameraProvider, Camera, ImageCapture) -> Unit,
    onCameraBindFailed: (String) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val isInspection = LocalInspectionMode.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Area viewfinder kamera / izin kamera / fallback emulator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                !hasCameraPermission -> {
                    CameraPermissionRationaleCard(
                        onRequestPermission = onRequestCameraPermission,
                        onPickFromGallery = onPickFromGallery
                    )
                }

                uiState.cameraUnavailableMessage != null -> {
                    CameraUnavailableFallbackCard(
                        message = uiState.cameraUnavailableMessage,
                        onPickFromGallery = onPickFromGallery
                    )
                }

                else -> {
                    if (isInspection) {
                        CameraPreviewInspectionPlaceholder()
                    } else {
                        CameraXPreviewSurface(
                            onCameraBound = onCameraBound,
                            onCameraBindFailed = onCameraBindFailed,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Overlay bingkai pemindai sudut sporty aksen Teal
                    ScannerCornerFrameOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp)
                    )

                    // Panduan singkat di sisi atas viewfinder
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                            .border(
                                width = 1.dp,
                                color = extendedColors.accentTeal.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Arahkan ke layar smartwatch, treadmill, atau alat olahraga",
                            style = MaterialTheme.typography.labelMedium,
                            color = extendedColors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Kontrol bawah ergonomis: Flash/Torch, Ambil Foto & Pindai, dan Galeri
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val canUseFlash = hasCameraPermission &&
                    uiState.cameraUnavailableMessage == null &&
                    uiState.hasFlashUnit &&
                    !uiState.isProcessingOcr

                CameraControlSideButton(
                    icon = if (uiState.isFlashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    label = if (uiState.isFlashEnabled) "Flash Aktif" else "Flash",
                    enabled = canUseFlash,
                    isActive = uiState.isFlashEnabled,
                    onClick = onToggleFlash
                )

                val canCapture = hasCameraPermission &&
                    uiState.cameraUnavailableMessage == null &&
                    !uiState.isProcessingOcr

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = canCapture, onClick = onCaptureClick)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(
                                if (canCapture) {
                                    extendedColors.accentTealContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .border(
                                width = 2.5.dp,
                                color = if (canCapture) {
                                    extendedColors.accentTeal
                                } else {
                                    extendedColors.glassBorder
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canCapture) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        extendedColors.textSecondary.copy(alpha = 0.35f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Ambil Foto dan Pindai",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = "Ambil & Pindai",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canCapture) extendedColors.textPrimary else extendedColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                CameraControlSideButton(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Galeri",
                    enabled = !uiState.isProcessingOcr,
                    isActive = false,
                    onClick = onPickFromGallery
                )
            }
        }
    }
}

@Composable
private fun CameraControlSideButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        isActive -> extendedColors.accentTealContainer
        else -> extendedColors.glassSurfaceHighlight
    }
    val contentTint = when {
        !enabled -> extendedColors.textSecondary.copy(alpha = 0.5f)
        isActive -> extendedColors.accentTeal
        else -> extendedColors.textPrimary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(84.dp)
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(containerColor)
                .border(
                    width = 1.dp,
                    color = if (isActive) extendedColors.accentTeal else extendedColors.glassBorder,
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CameraXPreviewSurface(
    onCameraBound: (ProcessCameraProvider, Camera, ImageCapture) -> Unit,
    onCameraBindFailed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null

        val listener = Runnable {
            val providerResult = runCatching { cameraProviderFuture.get() }
            providerResult.onFailure {
                onCameraBindFailed(
                    "Kamera tidak tersedia pada perangkat ini. Anda tetap bisa memilih foto dari Galeri."
                )
            }.onSuccess { provider ->
                boundProvider = provider
                val bindResult = runCatching {
                    val previewUseCase = CameraXPreview.Builder().build().also { useCase ->
                        useCase.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA

                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA

                        else -> throw IllegalStateException("Tidak ada kamera terdeteksi.")
                    }

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        previewUseCase,
                        imageCapture
                    )
                    Triple(provider, camera, imageCapture)
                }

                bindResult.onSuccess { (camProvider, camera, capture) ->
                    onCameraBound(camProvider, camera, capture)
                }.onFailure {
                    onCameraBindFailed(
                        "Pratinjau kamera tidak dapat dimulai pada perangkat ini. Gunakan tombol Galeri di bawah."
                    )
                }
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching { boundProvider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun CameraPreviewInspectionPlaceholder() {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Watch,
            contentDescription = null,
            tint = extendedColors.accentTeal,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Pratinjau Kamera CameraX",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Mode pratinjau desain — kamera aktif saat dijalankan di perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ScannerCornerFrameOverlay(
    modifier: Modifier = Modifier
) {
    val accentTeal = AktivFitTheme.colors.accentTeal

    Canvas(modifier = modifier) {
        val strokeWidth = 4.dp.toPx()
        val cornerLen = minOf(size.width, size.height) * 0.14f
        val left = size.width * 0.08f
        val right = size.width * 0.92f
        val top = size.height * 0.18f
        val bottom = size.height * 0.82f

        // Kiri atas
        drawLine(accentTeal, Offset(left, top), Offset(left + cornerLen, top), strokeWidth, StrokeCap.Round)
        drawLine(accentTeal, Offset(left, top), Offset(left, top + cornerLen), strokeWidth, StrokeCap.Round)
        // Kanan atas
        drawLine(accentTeal, Offset(right - cornerLen, top), Offset(right, top), strokeWidth, StrokeCap.Round)
        drawLine(accentTeal, Offset(right, top), Offset(right, top + cornerLen), strokeWidth, StrokeCap.Round)
        // Kiri bawah
        drawLine(accentTeal, Offset(left, bottom - cornerLen), Offset(left, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accentTeal, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeWidth, StrokeCap.Round)
        // Kanan bawah
        drawLine(accentTeal, Offset(right - cornerLen, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accentTeal, Offset(right, bottom - cornerLen), Offset(right, bottom), strokeWidth, StrokeCap.Round)
    }
}

@Composable
private fun CameraPermissionRationaleCard(
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(extendedColors.accentTealContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = null,
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Izin Kamera untuk Pindai Cepat",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Aktifkan kamera untuk memotret layar smartwatch atau treadmill secara langsung. Anda juga tetap bisa memilih foto dari Galeri tanpa izin kamera.",
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Izinkan Kamera")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPickFromGallery,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, extendedColors.accentTeal.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = extendedColors.accentTeal),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Pilih dari Galeri")
        }
    }
}

@Composable
private fun CameraUnavailableFallbackCard(
    message: String,
    onPickFromGallery: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = extendedColors.accentTeal,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Kamera Tidak Tersedia",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onPickFromGallery,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Pilih Foto dari Galeri")
        }
    }
}

@Composable
private fun OcrReviewPhaseContent(
    uiState: OcrScanUiState,
    onSelectSport: (String) -> Unit,
    onDurationMinutesChange: (String) -> Unit,
    onDurationSecondsChange: (String) -> Unit,
    onDistanceKmChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onToggleRawTextExpanded: () -> Unit,
    onRescan: () -> Unit,
    onSaveWorkout: () -> Unit,
    onFinishNavigateBack: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val fieldShape = RoundedCornerShape(14.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        focusedLeadingIconColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder,
        errorBorderColor = extendedColors.heartRateRose,
        errorLabelColor = extendedColors.heartRateRose
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner konfirmasi berhasil tersimpan
        if (uiState.isSavedSuccess) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(extendedColors.statusPositiveContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extendedColors.statusPositive,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tersimpan ke Riwayat!",
                            style = MaterialTheme.typography.titleSmall,
                            color = extendedColors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sesi ${uiState.selectedSportName} dari Smart OCR telah dicatat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRescan,
                        shape = fieldShape,
                        border = BorderStroke(1.dp, extendedColors.glassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Pindai Lagi")
                    }
                    Button(
                        onClick = onFinishNavigateBack,
                        shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Selesai")
                    }
                }
            }
        }

        // Preview foto ringkas + status deteksi metrik
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = 1.dp,
                            color = extendedColors.glassBorder,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.capturedImageUri != null) {
                        AsyncImage(
                            model = uiState.capturedImageUri,
                            contentDescription = "Pratinjau foto hasil scan",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badgeBg = if (uiState.detectedMetricsCount >= 2) {
                        extendedColors.statusPositiveContainer
                    } else {
                        extendedColors.statusWarningContainer
                    }
                    val badgeText = if (uiState.detectedMetricsCount >= 2) {
                        extendedColors.statusPositive
                    } else {
                        extendedColors.statusWarning
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${uiState.detectedMetricsCount} / 4 Metrik Terdeteksi",
                            style = AktivFitNumericStyles.badgeLabel,
                            color = badgeText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = uiState.confidenceSummary.ifBlank {
                            "Periksa dan sesuaikan hasil pembacaan sebelum menyimpan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary
                    )
                }
            }
        }

        // Pilihan Jenis Olahraga
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Jenis Olahraga",
                style = MaterialTheme.typography.titleSmall,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OcrScanUiState.SPORT_OPTIONS.forEach { sport ->
                    val selected = uiState.selectedSportName == sport
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSport(sport) },
                        label = {
                            Text(
                                text = sport,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extendedColors.accentTealContainer,
                            selectedLabelColor = extendedColors.accentTeal,
                            containerColor = extendedColors.glassSurface,
                            labelColor = extendedColors.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extendedColors.glassBorder,
                            selectedBorderColor = extendedColors.accentTeal.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }

        // Form edit terstruktur di dalam GlassCard
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "Koreksi Metrik Latihan",
                style = MaterialTheme.typography.titleMedium,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pastikan angka hasil pembacaan ML Kit sudah sesuai sebelum disimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )

            if (!uiState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extendedColors.heartRateRoseContainer)
                        .border(
                            width = 1.dp,
                            color = extendedColors.heartRateRose.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = extendedColors.heartRateRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Durasi: Menit & Detik
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.durationMinutesInput,
                    onValueChange = onDurationMinutesChange,
                    label = { Text("Durasi (Menit)") },
                    placeholder = { Text("30") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    textStyle = AktivFitNumericStyles.metricSmall.copy(
                        color = extendedColors.textPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = textFieldColors,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = uiState.durationSecondsInput,
                    onValueChange = onDurationSecondsChange,
                    label = { Text("Detik") },
                    placeholder = { Text("00") },
                    singleLine = true,
                    textStyle = AktivFitNumericStyles.metricSmall.copy(
                        color = extendedColors.textPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = textFieldColors,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Jarak (km)
            OutlinedTextField(
                value = uiState.distanceKmInput,
                onValueChange = onDistanceKmChange,
                label = { Text("Jarak (km)") },
                placeholder = { Text("Contoh: 5.25") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Straighten,
                        contentDescription = null
                    )
                },
                suffix = { Text("km") },
                singleLine = true,
                textStyle = AktivFitNumericStyles.metricSmall.copy(
                    color = extendedColors.textPrimary
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = fieldShape,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Kalori & Detak Jantung
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.caloriesInput,
                    onValueChange = onCaloriesChange,
                    label = { Text("Kalori (kcal)") },
                    placeholder = { Text("320") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    textStyle = AktivFitNumericStyles.metricSmall.copy(
                        color = extendedColors.textPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = textFieldColors,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = uiState.heartRateInput,
                    onValueChange = onHeartRateChange,
                    label = { Text("Detak (bpm)") },
                    placeholder = { Text("142") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = extendedColors.heartRateRose
                        )
                    },
                    singleLine = true,
                    textStyle = AktivFitNumericStyles.metricSmall.copy(
                        color = extendedColors.textPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = textFieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            // Info pace otomatis bila durasi & jarak tersedia
            val paceText = uiState.formattedPaceDisplay
            if (paceText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extendedColors.accentTealContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Pace Rata-rata",
                            style = MaterialTheme.typography.labelMedium,
                            color = extendedColors.textPrimary
                        )
                    }
                    Text(
                        text = paceText,
                        style = AktivFitNumericStyles.metricSmall,
                        color = extendedColors.accentTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bagian expandable "Lihat Teks Mentah OCR"
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            onClick = onToggleRawTextExpanded
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Lihat Teks Mentah OCR",
                        style = MaterialTheme.typography.titleSmall,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (uiState.isRawTextExpanded) {
                        Icons.Rounded.ExpandLess
                    } else {
                        Icons.Rounded.ExpandMore
                    },
                    contentDescription = if (uiState.isRawTextExpanded) "Tutup teks mentah" else "Buka teks mentah",
                    tint = extendedColors.textSecondary
                )
            }

            AnimatedVisibility(visible = uiState.isRawTextExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = uiState.rawText.ifBlank { "(Tidak ada teks yang terbaca dari gambar)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }
        }

        // 2 Tombol Aksi: Pindai Ulang & Simpan ke Riwayat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRescan,
                enabled = !uiState.isSaving,
                shape = fieldShape,
                border = BorderStroke(1.dp, extendedColors.glassBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = extendedColors.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pindai Ulang",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onSaveWorkout,
                enabled = uiState.canSave && !uiState.isSavedSuccess,
                shape = fieldShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1.25f)
                    .height(52.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Menyimpan...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isSavedSuccess) "Tersimpan" else "Simpan ke Riwayat",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun OcrProcessingOverlay() {
    val extendedColors = AktivFitTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    color = extendedColors.accentTeal,
                    strokeWidth = 3.dp
                )
                Text(
                    text = "Memindai Metrik Olahraga...",
                    style = MaterialTheme.typography.titleSmall,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ML Kit sedang membaca durasi, jarak, kalori, dan detak jantung secara on-device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun capturePhotoToCache(
    context: Context,
    imageCapture: ImageCapture,
    onCaptured: (File) -> Unit,
    onError: (String) -> Unit
) {
    val photoFile = File(
        context.cacheDir,
        "aktivfit_ocr_${System.currentTimeMillis()}.jpg"
    )
    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
    val mainExecutor = ContextCompat.getMainExecutor(context)

    imageCapture.takePicture(
        outputOptions,
        mainExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onCaptured(photoFile)
            }

            override fun onError(exception: ImageCaptureException) {
                onError(
                    exception.localizedMessage?.ifBlank { null }
                        ?: "Gagal mengambil foto. Silakan coba lagi atau pilih dari Galeri."
                )
            }
        }
    )
}

@Preview(
    name = "OcrScanScreen Camera - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun OcrScanCameraLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OcrScanScreenContent(
                uiState = OcrScanUiState(
                    phase = OcrScanPhase.CAMERA,
                    hasFlashUnit = true
                ),
                hasCameraPermission = true,
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onRequestCameraPermission = {},
                onToggleFlash = {},
                onCaptureClick = {},
                onPickFromGallery = {},
                onCameraBound = { _, _, _ -> },
                onCameraBindFailed = {},
                onSelectSport = {},
                onDurationMinutesChange = {},
                onDurationSecondsChange = {},
                onDistanceKmChange = {},
                onCaloriesChange = {},
                onHeartRateChange = {},
                onToggleRawTextExpanded = {},
                onRescan = {},
                onSaveWorkout = {}
            )
        }
    }
}

@Preview(
    name = "OcrScanScreen Camera - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun OcrScanCameraDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OcrScanScreenContent(
                uiState = OcrScanUiState(
                    phase = OcrScanPhase.CAMERA,
                    hasFlashUnit = true,
                    isFlashEnabled = true
                ),
                hasCameraPermission = true,
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onRequestCameraPermission = {},
                onToggleFlash = {},
                onCaptureClick = {},
                onPickFromGallery = {},
                onCameraBound = { _, _, _ -> },
                onCameraBindFailed = {},
                onSelectSport = {},
                onDurationMinutesChange = {},
                onDurationSecondsChange = {},
                onDistanceKmChange = {},
                onCaloriesChange = {},
                onHeartRateChange = {},
                onToggleRawTextExpanded = {},
                onRescan = {},
                onSaveWorkout = {}
            )
        }
    }
}

@Preview(
    name = "OcrScanScreen Review - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun OcrScanReviewLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OcrScanScreenContent(
                uiState = OcrScanUiState(
                    phase = OcrScanPhase.REVIEW,
                    detectedMetricsCount = 4,
                    confidenceSummary = "4 dari 4 metrik utama terdeteksi otomatis. Periksa sebelum menyimpan.",
                    selectedSportName = "Treadmill",
                    durationMinutesInput = "32",
                    durationSecondsInput = "15",
                    distanceKmInput = "5.25",
                    caloriesInput = "348",
                    heartRateInput = "152",
                    rawText = "Treadmill\nTime 00:32:15\nDistance 5.25 km\nCalories 348 kcal\nAvg HR 152 bpm",
                    isRawTextExpanded = true
                ),
                hasCameraPermission = true,
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onRequestCameraPermission = {},
                onToggleFlash = {},
                onCaptureClick = {},
                onPickFromGallery = {},
                onCameraBound = { _, _, _ -> },
                onCameraBindFailed = {},
                onSelectSport = {},
                onDurationMinutesChange = {},
                onDurationSecondsChange = {},
                onDistanceKmChange = {},
                onCaloriesChange = {},
                onHeartRateChange = {},
                onToggleRawTextExpanded = {},
                onRescan = {},
                onSaveWorkout = {}
            )
        }
    }
}

@Preview(
    name = "OcrScanScreen Review - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun OcrScanReviewDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OcrScanScreenContent(
                uiState = OcrScanUiState(
                    phase = OcrScanPhase.REVIEW,
                    detectedMetricsCount = 3,
                    confidenceSummary = "3 dari 4 metrik utama terdeteksi otomatis. Anda dapat melengkapi sisanya.",
                    selectedSportName = "Lari",
                    durationMinutesInput = "45",
                    durationSecondsInput = "00",
                    distanceKmInput = "6.40",
                    caloriesInput = "410",
                    heartRateInput = "",
                    rawText = "Outdoor Run\nWaktu 45 mnt\nJarak 6,40 km\n410 kkal"
                ),
                hasCameraPermission = true,
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onRequestCameraPermission = {},
                onToggleFlash = {},
                onCaptureClick = {},
                onPickFromGallery = {},
                onCameraBound = { _, _, _ -> },
                onCameraBindFailed = {},
                onSelectSport = {},
                onDurationMinutesChange = {},
                onDurationSecondsChange = {},
                onDistanceKmChange = {},
                onCaloriesChange = {},
                onHeartRateChange = {},
                onToggleRawTextExpanded = {},
                onRescan = {},
                onSaveWorkout = {}
            )
        }
    }
}

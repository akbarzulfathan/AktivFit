package com.example.aktivfit.ui.screens.profile

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.aktivfit.domain.analytics.DailyTargetRecommendationCalculator
import com.example.aktivfit.domain.model.BmiCategory
import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.GenderOptions
import com.example.aktivfit.domain.model.ThemeMode
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.domain.model.UserRole
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri ->
        if (selectedUri != null) {
            viewModel.onPhotoSelected(selectedUri)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbarMessage()
        }
    }

    ProfileScreenContent(
        uiState = uiState,
        themeMode = themeMode,
        snackbarHostState = snackbarHostState,
        onPickPhotoClick = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onSaveProfile = viewModel::onSaveProfile,
        onSelectThemeMode = onSelectThemeMode,
        onOpenAdminDashboard = onOpenAdminDashboard,
        onLogoutConfirm = viewModel::onLogout,
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreenContent(
    uiState: ProfileUiState,
    themeMode: ThemeMode,
    snackbarHostState: SnackbarHostState,
    onPickPhotoClick: () -> Unit,
    onSaveProfile: (
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onLogoutConfirm: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.isLoading && uiState.userProfile == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = extendedColors.accentTeal)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Memuat profil pengguna...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
        } else {
            val profile = uiState.userProfile ?: UserProfile()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "profile_screen_title") {
                    Text(
                        text = "Profil & Pengaturan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = extendedColors.textPrimary
                    )
                }

                // Kartu Header Avatar, Nama, Email & Badge Role
                item(key = "profile_header_card") {
                    ProfileHeaderCard(
                        profile = profile,
                        isSavingPhoto = uiState.isSavingPhoto,
                        onPickPhotoClick = onPickPhotoClick
                    )
                }

                // Kartu Akses Khusus Admin
                if (profile.isAdmin) {
                    item(key = "profile_admin_card") {
                        AdminAccessCard(onOpenAdminDashboard = onOpenAdminDashboard)
                    }
                }

                // Kartu Biodata Fisik & IMT (BMI)
                item(key = "profile_biometrics_card") {
                    BiometricsAndBmiCard(
                        profile = profile,
                        isSavingProfile = uiState.isSavingProfile,
                        onEditClick = { showEditDialog = true }
                    )
                }

                // Kartu Pengaturan Mode Tema
                item(key = "profile_theme_card") {
                    ThemeSettingsCard(
                        selectedThemeMode = themeMode,
                        onSelectThemeMode = onSelectThemeMode
                    )
                }

                // Tombol Keluar (Logout)
                item(key = "profile_logout_button") {
                    OutlinedButton(
                        onClick = { showLogoutDialog = true },
                        enabled = !uiState.isLoggingOut,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = extendedColors.heartRateRose.copy(alpha = 0.55f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = extendedColors.heartRateRose
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (uiState.isLoggingOut) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = extendedColors.heartRateRose
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Sedang keluar...")
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Keluar dari Akun",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (showEditDialog) {
                EditProfileDialog(
                    profile = profile,
                    onDismiss = { showEditDialog = false },
                    onSave = { name, gender, age, weightKg, heightCm, fitnessGoal, dailyStepGoal, dailyCalorieGoal ->
                        showEditDialog = false
                        onSaveProfile(
                            name,
                            gender,
                            age,
                            weightKg,
                            heightCm,
                            fitnessGoal,
                            dailyStepGoal,
                            dailyCalorieGoal
                        )
                    }
                )
            }

            if (showLogoutDialog) {
                AlertDialog(
                    onDismissRequest = { showLogoutDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            text = "Keluar dari AktivFit?",
                            style = MaterialTheme.typography.titleLarge,
                            color = extendedColors.textPrimary
                        )
                    },
                    text = {
                        Text(
                            text = "Anda perlu masuk kembali untuk mengakses data profil dan kebugaran Anda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showLogoutDialog = false
                                onLogoutConfirm()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extendedColors.heartRateRose,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text(text = "Keluar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLogoutDialog = false }) {
                            Text(
                                text = "Batal",
                                color = extendedColors.textSecondary
                            )
                        }
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 8.dp)
        )
    }
}

@Composable
private fun ProfileHeaderCard(
    profile: UserProfile,
    isSavingPhoto: Boolean,
    onPickPhotoClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(extendedColors.accentTealContainer)
                        .border(
                            width = 2.dp,
                            color = extendedColors.accentTeal,
                            shape = CircleShape
                        )
                        .clickable(
                            enabled = !isSavingPhoto,
                            role = Role.Button,
                            onClick = onPickPhotoClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.initials,
                        style = MaterialTheme.typography.headlineSmall,
                        color = extendedColors.accentTeal,
                        fontWeight = FontWeight.Bold
                    )

                    if (profile.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.photoUrl,
                            contentDescription = "Foto profil ${profile.displayNameOrFallback}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }

                    if (isSavingPhoto) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = extendedColors.accentTeal
                            )
                        }
                    }
                }

                // Tombol badge kamera untuk Photo Picker
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape
                        )
                        .clickable(
                            enabled = !isSavingPhoto,
                            role = Role.Button,
                            onClick = onPickPhotoClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Ganti foto profil",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = profile.displayNameOrFallback,
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.email.ifBlank { "Email belum tersedia" },
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                val badgeBg = if (profile.isAdmin) {
                    extendedColors.statusWarningContainer
                } else {
                    extendedColors.accentTealContainer
                }
                val badgeFg = if (profile.isAdmin) {
                    extendedColors.statusWarning
                } else {
                    extendedColors.accentTeal
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (profile.isAdmin) {
                                Icons.Rounded.AdminPanelSettings
                            } else {
                                Icons.Rounded.VerifiedUser
                            },
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = profile.role.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Ketuk foto untuk ubah",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAccessCard(
    onOpenAdminDashboard: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
        onClick = onOpenAdminDashboard
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.statusWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = extendedColors.statusWarning,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Panel Admin (Kelola Konten)",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Kelola daftar olahraga, panduan pemanasan, dan produk toko di Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Buka Panel Admin",
                tint = extendedColors.accentTeal,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun BiometricsAndBmiCard(
    profile: UserProfile,
    isSavingProfile: Boolean,
    onEditClick: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val indonesianLocale = remember { Locale("in", "ID") }
    val stepFormatter = remember { NumberFormat.getIntegerInstance(indonesianLocale) }
    val bmiValue = profile.calculateBmi()
    val bmiCategory = profile.bmiCategory()

    val (bmiColor, bmiContainerColor) = when (bmiCategory) {
        BmiCategory.NORMAL -> extendedColors.statusPositive to extendedColors.statusPositiveContainer
        BmiCategory.UNDERWEIGHT -> extendedColors.statusInfo to extendedColors.statusInfoContainer
        BmiCategory.OVERWEIGHT -> extendedColors.statusWarning to extendedColors.statusWarningContainer
        BmiCategory.OBESE -> extendedColors.heartRateRose to extendedColors.heartRateRoseContainer
        BmiCategory.UNKNOWN -> extendedColors.textSecondary to MaterialTheme.colorScheme.surfaceVariant
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Data Fisik & Target",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = "Digunakan untuk estimasi kalori & target harian",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )
            }

            TextButton(
                onClick = onEditClick,
                enabled = !isSavingProfile
            ) {
                if (isSavingProfile) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = extendedColors.accentTeal
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Edit",
                        color = extendedColors.accentTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BiometricPill(
                label = "Tinggi Badan",
                value = if (profile.heightCm > 0.0) {
                    "${formatCompactDecimal(profile.heightCm, indonesianLocale)} cm"
                } else {
                    "-"
                },
                modifier = Modifier.weight(1f)
            )
            BiometricPill(
                label = "Berat Badan",
                value = if (profile.weightKg > 0.0) {
                    "${formatCompactDecimal(profile.weightKg, indonesianLocale)} kg"
                } else {
                    "-"
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BiometricPill(
                label = "Usia",
                value = if (profile.age > 0) "${profile.age} tahun" else "-",
                modifier = Modifier.weight(1f)
            )
            BiometricPill(
                label = "Jenis Kelamin",
                value = profile.gender.ifBlank { "-" },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        BiometricPill(
            label = "Tujuan Kebugaran",
            value = profile.fitnessGoal.ifBlank { FitnessGoalOptions.MAINTAIN_FITNESS },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BiometricPill(
                label = "Target Langkah",
                value = "${stepFormatter.format(profile.dailyStepGoal)} /hari",
                modifier = Modifier.weight(1f)
            )
            BiometricPill(
                label = "Target Kalori",
                value = "${stepFormatter.format(profile.dailyCalorieGoal)} kcal",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Ringkasan IMT (BMI)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .border(
                    width = 1.dp,
                    color = extendedColors.glassBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonitorHeart,
                    contentDescription = null,
                    tint = bmiColor,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Indeks Massa Tubuh (IMT)",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary
                    )
                    Text(
                        text = bmiValue?.let { String.format(indonesianLocale, "%.1f", it) } ?: "-",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bmiContainerColor)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = bmiCategory.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = bmiColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BiometricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extendedColors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = extendedColors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSettingsCard(
    selectedThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val options = remember {
        listOf(
            Triple(ThemeMode.SYSTEM, "Sistem", Icons.Rounded.SettingsBrightness),
            Triple(ThemeMode.LIGHT, "Terang", Icons.Rounded.LightMode),
            Triple(ThemeMode.DARK, "Gelap", Icons.Rounded.DarkMode)
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = "Tampilan Aplikasi",
            style = MaterialTheme.typography.titleMedium,
            color = extendedColors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pilih mode tema sesuai kenyamanan mata Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEachIndexed { index, (mode, label, icon) ->
                val isSelected = selectedThemeMode == mode
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelectThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = options.size
                    ),
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = extendedColors.accentTealContainer,
                        activeContentColor = extendedColors.accentTeal,
                        activeBorderColor = extendedColors.accentTeal,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = extendedColors.textSecondary,
                        inactiveBorderColor = extendedColors.glassBorder
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    var name by remember { mutableStateOf(profile.name) }
    var gender by remember { mutableStateOf(profile.gender) }
    var heightText by remember {
        mutableStateOf(
            if (profile.heightCm > 0.0) formatEditableDecimal(profile.heightCm) else ""
        )
    }
    var weightText by remember {
        mutableStateOf(
            if (profile.weightKg > 0.0) formatEditableDecimal(profile.weightKg) else ""
        )
    }
    var ageText by remember {
        mutableStateOf(if (profile.age > 0) profile.age.toString() else "")
    }
    var fitnessGoal by remember {
        mutableStateOf(profile.fitnessGoal.ifBlank { FitnessGoalOptions.MAINTAIN_FITNESS })
    }
    var stepGoalText by remember { mutableStateOf(profile.dailyStepGoal.toString()) }
    var calorieGoalText by remember { mutableStateOf(profile.dailyCalorieGoal.toString()) }
    var recommendationNote by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Edit Profil & Target",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Jenis Kelamin",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GenderOptions.all.forEach { option ->
                        val selected = gender == option
                        FilterChip(
                            selected = selected,
                            onClick = { gender = option; validationError = null },
                            label = {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extendedColors.accentTealContainer,
                                selectedLabelColor = extendedColors.accentTeal,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                labelColor = extendedColors.textSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = {
                            heightText = sanitizeProfileDecimal(it)
                            validationError = null
                        },
                        label = { Text("Tinggi (cm)") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = {
                            weightText = sanitizeProfileDecimal(it)
                            validationError = null
                        },
                        label = { Text("Berat (kg)") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = ageText,
                    onValueChange = {
                        ageText = it.filter { ch -> ch.isDigit() }.take(3)
                        validationError = null
                    },
                    label = { Text("Usia (tahun)") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Tujuan Kebugaran",
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FitnessGoalOptions.all.forEach { goal ->
                        val selected = fitnessGoal == goal
                        FilterChip(
                            selected = selected,
                            onClick = { fitnessGoal = goal; validationError = null },
                            label = {
                                Text(
                                    text = goal,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extendedColors.accentTealContainer,
                                selectedLabelColor = extendedColors.accentTeal,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                labelColor = extendedColors.textSecondary
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val parsedAge = ageText.trim().toIntOrNull()
                        val parsedWeight = weightText.trim().replace(',', '.').toDoubleOrNull()
                        val parsedHeight = heightText.trim().replace(',', '.').toDoubleOrNull()
                        if (parsedAge == null || parsedAge !in 10..100 ||
                            parsedWeight == null || parsedWeight !in 25.0..250.0 ||
                            parsedHeight == null || parsedHeight !in 100.0..230.0
                        ) {
                            validationError =
                                "Isi usia (10-100), berat (25-250 kg), & tinggi (100-230 cm) untuk rekomendasi otomatis."
                        } else {
                            val rec = DailyTargetRecommendationCalculator.calculate(
                                gender = gender,
                                age = parsedAge,
                                weightKg = parsedWeight,
                                heightCm = parsedHeight,
                                fitnessGoal = fitnessGoal
                            )
                            stepGoalText = rec.recommendedDailyStepGoal.toString()
                            calorieGoalText = rec.recommendedDailyCalorieGoal.toString()
                            recommendationNote = rec.explanation
                            validationError = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extendedColors.accentTeal),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.accentTeal
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hitung Rekomendasi Target",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (!recommendationNote.isNullOrBlank()) {
                    Text(
                        text = recommendationNote.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.accentTeal
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = {
                            stepGoalText = it.filter { ch -> ch.isDigit() }.take(6)
                            validationError = null
                        },
                        label = { Text("Target Langkah") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calorieGoalText,
                        onValueChange = {
                            calorieGoalText = it.filter { ch -> ch.isDigit() }.take(5)
                            validationError = null
                        },
                        label = { Text("Target Kalori") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val heightCm = heightText.trim().replace(',', '.').toDoubleOrNull()
                    val weightKg = weightText.trim().replace(',', '.').toDoubleOrNull()
                    val age = ageText.trim().toIntOrNull()
                    val dailyStepGoal = stepGoalText.trim().toIntOrNull()
                    val dailyCalorieGoal = calorieGoalText.trim().toIntOrNull()

                    validationError = when {
                        trimmedName.length < 2 -> "Nama lengkap minimal 2 karakter."
                        heightCm == null || heightCm !in 100.0..230.0 ->
                            "Tinggi badan harus antara 100 - 230 cm."
                        weightKg == null || weightKg !in 25.0..250.0 ->
                            "Berat badan harus antara 25 - 250 kg."
                        age == null || age !in 10..100 ->
                            "Usia harus antara 10 - 100 tahun."
                        dailyStepGoal == null || dailyStepGoal !in DailyTargetRecommendationCalculator.MIN_STEP_GOAL..DailyTargetRecommendationCalculator.MAX_STEP_GOAL ->
                            "Target langkah harian harus antara 1.000 - 30.000."
                        dailyCalorieGoal == null || dailyCalorieGoal !in DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL..DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL ->
                            "Target kalori harian harus antara 150 - 3.000 kcal."
                        else -> null
                    }

                    if (validationError == null &&
                        heightCm != null &&
                        weightKg != null &&
                        age != null &&
                        dailyStepGoal != null &&
                        dailyCalorieGoal != null
                    ) {
                        onSave(
                            trimmedName,
                            gender,
                            age,
                            weightKg,
                            heightCm,
                            fitnessGoal,
                            dailyStepGoal,
                            dailyCalorieGoal
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Batal",
                    color = extendedColors.textSecondary
                )
            }
        }
    )
}

private fun sanitizeProfileDecimal(input: String): String {
    val sb = StringBuilder()
    var hasSeparator = false
    for (ch in input) {
        if (sb.length >= 6) break
        when {
            ch.isDigit() -> sb.append(ch)
            (ch == '.' || ch == ',') && !hasSeparator -> {
                hasSeparator = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}

private fun formatEditableDecimal(value: Double): String {
    val rounded = value.roundToInt().toDouble()
    return if (value == rounded) rounded.toInt().toString() else value.toString()
}

private fun formatCompactDecimal(value: Double, locale: Locale): String {
    val rounded = value.roundToInt().toDouble()
    return if (value == rounded) {
        rounded.toInt().toString()
    } else {
        String.format(locale, "%.1f", value)
    }
}

@Preview(
    name = "ProfileScreen - Light (Member)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun ProfileScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreenContent(
                uiState = ProfileUiState(
                    userProfile = UserProfile(
                        uid = "uid_1",
                        name = "Rafli Pratama",
                        email = "rafli@aktivfit.id",
                        role = UserRole.USER,
                        gender = GenderOptions.MALE,
                        age = 24,
                        weightKg = 67.5,
                        heightCm = 173.0,
                        fitnessGoal = FitnessGoalOptions.IMPROVE_STAMINA,
                        dailyStepGoal = 12_000,
                        dailyCalorieGoal = 650,
                        isOnboardingCompleted = true
                    ),
                    isLoading = false
                ),
                themeMode = ThemeMode.LIGHT,
                snackbarHostState = remember { SnackbarHostState() },
                onPickPhotoClick = {},
                onSaveProfile = { _, _, _, _, _, _, _, _ -> },
                onSelectThemeMode = {},
                onOpenAdminDashboard = {},
                onLogoutConfirm = {}
            )
        }
    }
}

@Preview(
    name = "ProfileScreen - Dark (Admin)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ProfileScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreenContent(
                uiState = ProfileUiState(
                    userProfile = UserProfile(
                        uid = "uid_admin",
                        name = "Nadia Admin",
                        email = "admin@aktivfit.id",
                        role = UserRole.ADMIN,
                        gender = GenderOptions.FEMALE,
                        age = 28,
                        weightKg = 56.0,
                        heightCm = 165.0,
                        fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS,
                        dailyStepGoal = 10_000,
                        dailyCalorieGoal = 500,
                        isOnboardingCompleted = true
                    ),
                    isLoading = false
                ),
                themeMode = ThemeMode.DARK,
                snackbarHostState = remember { SnackbarHostState() },
                onPickPhotoClick = {},
                onSaveProfile = { _, _, _, _, _, _, _, _ -> },
                onSelectThemeMode = {},
                onOpenAdminDashboard = {},
                onLogoutConfirm = {}
            )
        }
    }
}

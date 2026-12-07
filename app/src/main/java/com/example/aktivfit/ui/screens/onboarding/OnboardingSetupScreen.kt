package com.example.aktivfit.ui.screens.onboarding

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.domain.analytics.DailyTargetRecommendationCalculator
import com.example.aktivfit.domain.model.FitnessGoalOptions
import com.example.aktivfit.domain.model.GenderOptions
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.formatIndonesianInt
import kotlin.math.roundToInt

private val STEP_PRESETS = listOf(5_000, 8_000, 10_000, 12_000)
private val CALORIE_PRESETS = listOf(300, 500, 750, 1_000)

/**
 * Layar Onboarding Data Diri & Target Harian untuk pengguna baru AktivFit.
 * Navigasi ke Beranda hanya dijalankan setelah [OnboardingSetupUiState.isCompleted] bernilai `true`.
 */
@Composable
fun OnboardingSetupScreen(
    onOnboardingCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingSetupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Nonaktifkan Back sistem di Langkah 1; di Langkah 2 kembali ke Langkah 1.
    BackHandler(enabled = true) {
        if (uiState.currentStep == OnboardingSetupUiState.STEP_DAILY_TARGETS && !uiState.isBusy) {
            viewModel.onBackToPersonalStep()
        }
    }

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) {
            onOnboardingCompleted()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            viewModel.clearErrorMessage()
        }
    }

    OnboardingSetupScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNameChange = viewModel::onNameChange,
        onGenderSelect = viewModel::onGenderSelect,
        onAgeChange = viewModel::onAgeChange,
        onWeightChange = viewModel::onWeightChange,
        onHeightChange = viewModel::onHeightChange,
        onFitnessGoalSelect = viewModel::onFitnessGoalSelect,
        onStepGoalTextChange = viewModel::onStepGoalTextChange,
        onStepGoalSliderChange = viewModel::onStepGoalSliderChange,
        onCalorieGoalTextChange = viewModel::onCalorieGoalTextChange,
        onCalorieGoalSliderChange = viewModel::onCalorieGoalSliderChange,
        onCalculateAutoRecommendation = viewModel::onCalculateAutoRecommendation,
        onNextStep = viewModel::onNextToTargetsStep,
        onPreviousStep = viewModel::onBackToPersonalStep,
        onSubmit = viewModel::onSubmitOnboarding,
        onLogoutConfirm = viewModel::onLogout,
        modifier = modifier
    )
}

@Composable
fun OnboardingSetupScreenContent(
    uiState: OnboardingSetupUiState,
    snackbarHostState: SnackbarHostState,
    onNameChange: (String) -> Unit,
    onGenderSelect: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onFitnessGoalSelect: (String) -> Unit,
    onStepGoalTextChange: (String) -> Unit,
    onStepGoalSliderChange: (Int) -> Unit,
    onCalorieGoalTextChange: (String) -> Unit,
    onCalorieGoalSliderChange: (Int) -> Unit,
    onCalculateAutoRecommendation: () -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onSubmit: () -> Unit,
    onLogoutConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Tombol Keluar Akun
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(extendedColors.accentTealContainer)
                            .border(
                                width = 1.dp,
                                color = extendedColors.accentTeal.copy(alpha = 0.4f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pengaturan Awal AktivFit",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Langkah ${uiState.currentStep} dari 2",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.accentTeal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = { showLogoutDialog = true },
                    enabled = !uiState.isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = extendedColors.heartRateRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Keluar Akun",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.heartRateRose,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Indikator Progres Langkah
            LinearProgressIndicator(
                progress = { if (uiState.currentStep == 1) 0.5f else 1f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = extendedColors.accentTeal,
                trackColor = extendedColors.progressTrack,
                strokeCap = StrokeCap.Round
            )

            AnimatedContent(
                targetState = uiState.currentStep,
                label = "onboarding_step_transition"
            ) { step ->
                if (step == OnboardingSetupUiState.STEP_PERSONAL_INFO) {
                    PersonalInfoStepCard(
                        uiState = uiState,
                        onNameChange = onNameChange,
                        onGenderSelect = onGenderSelect,
                        onAgeChange = onAgeChange,
                        onWeightChange = onWeightChange,
                        onHeightChange = onHeightChange,
                        onFitnessGoalSelect = onFitnessGoalSelect,
                        onNextStep = onNextStep
                    )
                } else {
                    DailyTargetsStepCard(
                        uiState = uiState,
                        onStepGoalTextChange = onStepGoalTextChange,
                        onStepGoalSliderChange = onStepGoalSliderChange,
                        onCalorieGoalTextChange = onCalorieGoalTextChange,
                        onCalorieGoalSliderChange = onCalorieGoalSliderChange,
                        onCalculateAutoRecommendation = onCalculateAutoRecommendation,
                        onPreviousStep = onPreviousStep,
                        onSubmit = onSubmit
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = extendedColors.textPrimary,
                actionColor = extendedColors.accentTeal,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Ganti atau Keluar Akun?",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Anda akan keluar dari akun ini dan kembali ke halaman masuk.",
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
                    Text(text = "Keluar Akun")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalInfoStepCard(
    uiState: OnboardingSetupUiState,
    onNameChange: (String) -> Unit,
    onGenderSelect: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onFitnessGoalSelect: (String) -> Unit,
    onNextStep: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder,
        errorBorderColor = extendedColors.heartRateRose,
        errorLabelColor = extendedColors.heartRateRose
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Lengkapi Data Diri Anda",
                style = MaterialTheme.typography.headlineMedium,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Data fisik membantu AktivFit menghitung estimasi kalori, IMT, dan rekomendasi target harian yang akurat.",
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    label = { Text("Nama Lengkap") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = extendedColors.accentTeal
                        )
                    },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { { Text(it) } },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Pilihan Jenis Kelamin
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Jenis Kelamin",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GenderOptionCard(
                            label = GenderOptions.MALE,
                            icon = Icons.Rounded.Male,
                            selected = uiState.gender == GenderOptions.MALE,
                            onClick = { onGenderSelect(GenderOptions.MALE) },
                            modifier = Modifier.weight(1f)
                        )
                        GenderOptionCard(
                            label = GenderOptions.FEMALE,
                            icon = Icons.Rounded.Female,
                            selected = uiState.gender == GenderOptions.FEMALE,
                            onClick = { onGenderSelect(GenderOptions.FEMALE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (uiState.genderError != null) {
                        Text(
                            text = uiState.genderError,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.heartRateRose
                        )
                    }
                }

                // Usia, Berat, Tinggi
                OutlinedTextField(
                    value = uiState.ageText,
                    onValueChange = onAgeChange,
                    label = { Text("Usia (tahun)") },
                    placeholder = { Text("Contoh: 25") },
                    isError = uiState.ageError != null,
                    supportingText = uiState.ageError?.let { { Text(it) } }
                        ?: { Text("Rentang 10 - 100 tahun") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.weightText,
                        onValueChange = onWeightChange,
                        label = { Text("Berat (kg)") },
                        placeholder = { Text("65,5") },
                        isError = uiState.weightError != null,
                        supportingText = uiState.weightError?.let { { Text(it) } }
                            ?: { Text("25 - 250 kg") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = uiState.heightText,
                        onValueChange = onHeightChange,
                        label = { Text("Tinggi (cm)") },
                        placeholder = { Text("170") },
                        isError = uiState.heightError != null,
                        supportingText = uiState.heightError?.let { { Text(it) } }
                            ?: { Text("100 - 230 cm") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tujuan Kebugaran
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tujuan Kebugaran Utama",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitnessGoalOptions.all.forEach { goal ->
                            val selected = uiState.fitnessGoal == goal
                            FilterChip(
                                selected = selected,
                                onClick = { onFitnessGoalSelect(goal) },
                                label = {
                                    Text(
                                        text = goal,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = extendedColors.accentTealContainer,
                                    selectedLabelColor = extendedColors.accentTeal,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    labelColor = extendedColors.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = extendedColors.glassBorder,
                                    selectedBorderColor = extendedColors.accentTeal
                                )
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onNextStep,
            enabled = !uiState.isBusy,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Lanjut ke Target Harian",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyTargetsStepCard(
    uiState: OnboardingSetupUiState,
    onStepGoalTextChange: (String) -> Unit,
    onStepGoalSliderChange: (Int) -> Unit,
    onCalorieGoalTextChange: (String) -> Unit,
    onCalorieGoalSliderChange: (Int) -> Unit,
    onCalculateAutoRecommendation: () -> Unit,
    onPreviousStep: () -> Unit,
    onSubmit: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder,
        errorBorderColor = extendedColors.heartRateRose,
        errorLabelColor = extendedColors.heartRateRose
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Atur Target Harian Anda",
                style = MaterialTheme.typography.headlineMedium,
                color = extendedColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Sesuaikan target langkah & kalori aktif harian, atau gunakan rekomendasi otomatis berbasis BMR Mifflin-St Jeor.",
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary
            )
        }

        // Kartu Rekomendasi Otomatis BMR
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onCalculateAutoRecommendation,
                    enabled = !uiState.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extendedColors.accentTeal),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.accentTeal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hitung Rekomendasi Otomatis",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!uiState.recommendationSummary.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(extendedColors.accentTealContainer.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = uiState.recommendationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textPrimary
                        )
                    }
                }
            }
        }

        // Kartu Target Langkah Harian
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Target Langkah Harian",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "${formatIndonesianInt(uiState.dailyStepGoalSlider)} langkah",
                        style = AktivFitNumericStyles.metricSmall,
                        color = extendedColors.accentTeal
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STEP_PRESETS.forEach { preset ->
                        val selected = uiState.dailyStepGoalText.toIntOrNull() == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onStepGoalSliderChange(preset) },
                            label = {
                                Text(
                                    text = formatIndonesianInt(preset),
                                    style = AktivFitNumericStyles.badgeLabel
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extendedColors.accentTealContainer,
                                selectedLabelColor = extendedColors.accentTeal,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                labelColor = extendedColors.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = extendedColors.glassBorder,
                                selectedBorderColor = extendedColors.accentTeal
                            )
                        )
                    }
                }

                Slider(
                    value = uiState.dailyStepGoalSlider.toFloat(),
                    onValueChange = { raw ->
                        val stepped = ((raw / 500f).roundToInt() * 500).coerceIn(
                            DailyTargetRecommendationCalculator.MIN_STEP_GOAL,
                            DailyTargetRecommendationCalculator.MAX_STEP_GOAL
                        )
                        onStepGoalSliderChange(stepped)
                    },
                    valueRange = DailyTargetRecommendationCalculator.MIN_STEP_GOAL.toFloat()..
                        DailyTargetRecommendationCalculator.MAX_STEP_GOAL.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = extendedColors.accentTeal,
                        activeTrackColor = extendedColors.accentTeal,
                        inactiveTrackColor = extendedColors.progressTrack
                    )
                )

                OutlinedTextField(
                    value = uiState.dailyStepGoalText,
                    onValueChange = onStepGoalTextChange,
                    label = { Text("Input Manual Target Langkah") },
                    suffix = { Text("langkah") },
                    isError = uiState.stepGoalError != null,
                    supportingText = uiState.stepGoalError?.let { { Text(it) } }
                        ?: { Text("Rentang 1.000 - 30.000 langkah/hari") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Kartu Target Kalori Harian
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = extendedColors.heartRateRose,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Target Kalori Harian",
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "${formatIndonesianInt(uiState.dailyCalorieGoalSlider)} kcal",
                        style = AktivFitNumericStyles.metricSmall,
                        color = extendedColors.heartRateRose
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CALORIE_PRESETS.forEach { preset ->
                        val selected = uiState.dailyCalorieGoalText.toIntOrNull() == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onCalorieGoalSliderChange(preset) },
                            label = {
                                Text(
                                    text = "${formatIndonesianInt(preset)} kcal",
                                    style = AktivFitNumericStyles.badgeLabel
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extendedColors.heartRateRoseContainer,
                                selectedLabelColor = extendedColors.heartRateRose,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                labelColor = extendedColors.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = extendedColors.glassBorder,
                                selectedBorderColor = extendedColors.heartRateRose
                            )
                        )
                    }
                }

                Slider(
                    value = uiState.dailyCalorieGoalSlider.toFloat(),
                    onValueChange = { raw ->
                        val stepped = ((raw / 50f).roundToInt() * 50).coerceIn(
                            DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL,
                            DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL
                        )
                        onCalorieGoalSliderChange(stepped)
                    },
                    valueRange = DailyTargetRecommendationCalculator.MIN_CALORIE_GOAL.toFloat()..
                        DailyTargetRecommendationCalculator.MAX_CALORIE_GOAL.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = extendedColors.heartRateRose,
                        activeTrackColor = extendedColors.heartRateRose,
                        inactiveTrackColor = extendedColors.progressTrack
                    )
                )

                OutlinedTextField(
                    value = uiState.dailyCalorieGoalText,
                    onValueChange = onCalorieGoalTextChange,
                    label = { Text("Input Manual Target Kalori") },
                    suffix = { Text("kcal") },
                    isError = uiState.calorieGoalError != null,
                    supportingText = uiState.calorieGoalError?.let { { Text(it) } }
                        ?: { Text("Rentang 150 - 3.000 kcal/hari") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Tombol Kembali & Simpan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onPreviousStep,
                enabled = !uiState.isBusy,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, extendedColors.glassBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = extendedColors.textPrimary
                ),
                modifier = Modifier
                    .height(54.dp)
                    .weight(0.36f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Kembali",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onSubmit,
                enabled = !uiState.isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(54.dp)
                    .weight(0.64f)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Menyimpan...",
                        style = MaterialTheme.typography.titleSmall
                    )
                } else {
                    Text(
                        text = "Simpan & Mulai AktivFit",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun GenderOptionCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val containerColor = if (selected) {
        extendedColors.accentTealContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = if (selected) extendedColors.accentTeal else extendedColors.glassBorder
    val contentColor = if (selected) extendedColors.accentTeal else extendedColors.textSecondary

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(width = 1.2.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) extendedColors.accentTeal else extendedColors.textPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Preview(
    name = "Onboarding Step 1 - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun OnboardingStep1LightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OnboardingSetupScreenContent(
                uiState = OnboardingSetupUiState(
                    currentStep = OnboardingSetupUiState.STEP_PERSONAL_INFO,
                    name = "Raka Pratama",
                    gender = GenderOptions.MALE,
                    ageText = "25",
                    weightText = "68",
                    heightText = "174",
                    fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNameChange = {},
                onGenderSelect = {},
                onAgeChange = {},
                onWeightChange = {},
                onHeightChange = {},
                onFitnessGoalSelect = {},
                onStepGoalTextChange = {},
                onStepGoalSliderChange = {},
                onCalorieGoalTextChange = {},
                onCalorieGoalSliderChange = {},
                onCalculateAutoRecommendation = {},
                onNextStep = {},
                onPreviousStep = {},
                onSubmit = {},
                onLogoutConfirm = {}
            )
        }
    }
}

@Preview(
    name = "Onboarding Step 2 - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun OnboardingStep2DarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OnboardingSetupScreenContent(
                uiState = OnboardingSetupUiState(
                    currentStep = OnboardingSetupUiState.STEP_DAILY_TARGETS,
                    name = "Raka Pratama",
                    gender = GenderOptions.MALE,
                    ageText = "25",
                    weightText = "68",
                    heightText = "174",
                    fitnessGoal = FitnessGoalOptions.LOSE_WEIGHT,
                    dailyStepGoalText = "10000",
                    dailyStepGoalSlider = 10_000,
                    dailyCalorieGoalText = "600",
                    dailyCalorieGoalSlider = 600,
                    recommendationSummary = "BMR estimasi ~1648 kcal/hari (Mifflin-St Jeor). Rekomendasi bakar aktif 600 kcal & 10000 langkah/hari untuk tujuan Menurunkan Berat Badan."
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNameChange = {},
                onGenderSelect = {},
                onAgeChange = {},
                onWeightChange = {},
                onHeightChange = {},
                onFitnessGoalSelect = {},
                onStepGoalTextChange = {},
                onStepGoalSliderChange = {},
                onCalorieGoalTextChange = {},
                onCalorieGoalSliderChange = {},
                onCalculateAutoRecommendation = {},
                onNextStep = {},
                onPreviousStep = {},
                onSubmit = {},
                onLogoutConfirm = {}
            )
        }
    }
}

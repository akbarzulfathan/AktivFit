package com.example.aktivfit.ui.screens.auth

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aktivfit.data.auth.GoogleSignInHelper
import com.example.aktivfit.data.auth.GoogleSignInResult
import com.example.aktivfit.data.auth.findActivity
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage, uiState.errorNonce) {
        val message = uiState.errorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    RegisterScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onToggleConfirmPasswordVisibility = viewModel::onToggleConfirmPasswordVisibility,
        onRegisterClick = viewModel::onRegisterSubmit,
        onGoogleSignInClick = {
            if (!uiState.isBusy) {
                val activity = context.findActivity()
                if (activity == null) {
                    viewModel.onGoogleSignInResult(
                        GoogleSignInResult.Error(
                            "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
                        )
                    )
                    return@RegisterScreenContent
                }
                viewModel.onGoogleSignInStarted()
                coroutineScope.launch {
                    var delivered = false
                    try {
                        val result = GoogleSignInHelper.requestGoogleIdToken(activity)
                        delivered = true
                        viewModel.onGoogleSignInResult(result)
                    } catch (ce: CancellationException) {
                        if (!delivered) {
                            viewModel.onGoogleSignInAborted("Login dibatalkan")
                        }
                        throw ce
                    } catch (_: Exception) {
                        delivered = true
                        viewModel.onGoogleSignInResult(
                            GoogleSignInResult.Error(
                                "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
                            )
                        )
                    } finally {
                        if (!delivered) {
                            viewModel.onGoogleSignInAborted()
                        }
                    }
                }
            }
        },
        onNavigateToLogin = onNavigateToLogin,
        modifier = modifier
    )
}

@Composable
fun RegisterScreenContent(
    uiState: AuthUiState,
    snackbarHostState: SnackbarHostState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onRegisterClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors
    val focusManager = LocalFocusManager.current
    val fieldShape = RoundedCornerShape(14.dp)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        focusedLeadingIconColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder,
        errorBorderColor = extendedColors.heartRateRose,
        errorLabelColor = extendedColors.heartRateRose
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AuthBrandHeader(
                title = "Mulai Hidup Lebih Aktif",
                subtitle = "Buat akun AktivFit untuk menyimpan progres olahraga, pemulihan, dan target harian."
            )

            Spacer(modifier = Modifier.height(24.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    text = "Daftar Akun Baru",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lengkapi data singkat di bawah ini untuk bergabung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.textSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (!uiState.errorMessage.isNullOrBlank()) {
                    AuthErrorBanner(message = uiState.errorMessage)
                    Spacer(modifier = Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    label = { Text("Nama Lengkap") },
                    placeholder = { Text("Contoh: Rafli Pratama") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null
                        )
                    },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { errorText ->
                        { Text(text = errorText) }
                    },
                    singleLine = true,
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    label = { Text("Email") },
                    placeholder = { Text("nama@email.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null
                        )
                    },
                    isError = uiState.emailError != null,
                    supportingText = uiState.emailError?.let { errorText ->
                        { Text(text = errorText) }
                    },
                    singleLine = true,
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.password,
                    onValueChange = onPasswordChange,
                    label = { Text("Kata Sandi") },
                    placeholder = { Text("Minimal 6 karakter") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onTogglePasswordVisibility) {
                            Icon(
                                imageVector = if (uiState.isPasswordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (uiState.isPasswordVisible) {
                                    "Sembunyikan kata sandi"
                                } else {
                                    "Tampilkan kata sandi"
                                }
                            )
                        }
                    },
                    visualTransformation = if (uiState.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    isError = uiState.passwordError != null,
                    supportingText = uiState.passwordError?.let { errorText ->
                        { Text(text = errorText) }
                    },
                    singleLine = true,
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = { Text("Konfirmasi Kata Sandi") },
                    placeholder = { Text("Ulangi kata sandi") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onToggleConfirmPasswordVisibility) {
                            Icon(
                                imageVector = if (uiState.isConfirmPasswordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (uiState.isConfirmPasswordVisible) {
                                    "Sembunyikan konfirmasi kata sandi"
                                } else {
                                    "Tampilkan konfirmasi kata sandi"
                                }
                            )
                        }
                    },
                    visualTransformation = if (uiState.isConfirmPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    isError = uiState.confirmPasswordError != null,
                    supportingText = uiState.confirmPasswordError?.let { errorText ->
                        { Text(text = errorText) }
                    },
                    singleLine = true,
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onRegisterClick()
                        }
                    ),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onRegisterClick()
                    },
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = "Mendaftarkan...")
                    } else {
                        Text(
                            text = "Daftar Sekarang",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = extendedColors.glassBorder
                    )
                    Text(
                        text = "atau",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = extendedColors.glassBorder
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        onGoogleSignInClick()
                    },
                    enabled = !uiState.isBusy,
                    shape = fieldShape,
                    border = BorderStroke(1.dp, extendedColors.glassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (uiState.isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = extendedColors.accentTeal
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = "Menghubungkan Google...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = extendedColors.accentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Masuk dengan Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Sudah punya akun?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
                TextButton(
                    onClick = onNavigateToLogin,
                    enabled = !uiState.isBusy
                ) {
                    Text(
                        text = "Masuk",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.accentTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Preview(
    name = "RegisterScreen - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun RegisterScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            RegisterScreenContent(
                uiState = AuthUiState(
                    name = "Rafli Pratama",
                    email = "rafli@aktivfit.id"
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNameChange = {},
                onEmailChange = {},
                onPasswordChange = {},
                onConfirmPasswordChange = {},
                onTogglePasswordVisibility = {},
                onToggleConfirmPasswordVisibility = {},
                onRegisterClick = {},
                onGoogleSignInClick = {},
                onNavigateToLogin = {}
            )
        }
    }
}

@Preview(
    name = "RegisterScreen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun RegisterScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            RegisterScreenContent(
                uiState = AuthUiState(
                    name = "Rafli Pratama",
                    email = "rafli@aktivfit.id"
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNameChange = {},
                onEmailChange = {},
                onPasswordChange = {},
                onConfirmPasswordChange = {},
                onTogglePasswordVisibility = {},
                onToggleConfirmPasswordVisibility = {},
                onRegisterClick = {},
                onGoogleSignInClick = {},
                onNavigateToLogin = {}
            )
        }
    }
}

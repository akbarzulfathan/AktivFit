package com.example.aktivfit.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.aktivfit.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Meng-unwrap [Context] (termasuk `ContextThemeWrapper` / Hilt `ViewComponentManager.FragmentContextWrapper`)
 * secara aman hingga menemukan instance [Activity] yang dibutuhkan oleh `CredentialManager`.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

/**
 * Hasil permintaan autentikasi Google Sign-In melalui Android Credential Manager.
 */
sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

/**
 * Helper untuk menjalankan alur Google Sign-In modern berbasis Credential Manager
 * menggunakan [GetSignInWithGoogleOption] (alur resmi tombol manual Android) dengan
 * batas waktu eksplisit agar tidak pernah menggantung di perangkat fisik (termasuk Xiaomi/HyperOS).
 */
object GoogleSignInHelper {

    const val LOG_TAG = "AktivFitGoogleAuth"
    private const val CREDENTIAL_DIALOG_TIMEOUT_MS = 25_000L

    suspend fun requestGoogleIdToken(context: Context): GoogleSignInResult {
        Log.d(LOG_TAG, "[1] Start")

        val activity = context.findActivity()
        if (activity == null) {
            val message = "Gagal membuka Google Sign-In: Activity tidak ditemukan (NullActivity)."
            Log.d(LOG_TAG, "[7] Error: $message")
            return GoogleSignInResult.Error(message)
        }

        val webClientId = runCatching {
            activity.getString(R.string.default_web_client_id).trim()
        }.getOrDefault("")

        if (webClientId.isBlank()) {
            val message =
                "Konfigurasi Google Sign-In belum lengkap: default_web_client_id kosong (MissingWebClientId)."
            Log.d(LOG_TAG, "[7] Error: $message")
            return GoogleSignInResult.Error(message)
        }

        Log.d(
            LOG_TAG,
            "[2] Activity & WebClientId OK (activity=${activity.javaClass.simpleName}, clientIdPrefix=${webClientId.take(12)}...)"
        )

        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val credentialManager = CredentialManager.create(activity)

        return try {
            Log.d(LOG_TAG, "[3] Calling CredentialManager")
            val response = withTimeout(CREDENTIAL_DIALOG_TIMEOUT_MS) {
                credentialManager.getCredential(
                    request = request,
                    context = activity
                )
            }

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken.trim()
                if (idToken.isBlank()) {
                    val message = "Token Google kosong (EmptyGoogleIdToken)."
                    Log.d(LOG_TAG, "[7] Error: $message")
                    GoogleSignInResult.Error(message)
                } else {
                    Log.d(LOG_TAG, "[4] ID Token OK (length=${idToken.length})")
                    GoogleSignInResult.Success(idToken = idToken)
                }
            } else {
                val credType = credential.type
                val message = "Jenis kredensial Google tidak dikenali ($credType)."
                Log.d(LOG_TAG, "[7] Error: $message")
                GoogleSignInResult.Error(message)
            }
        } catch (e: TimeoutCancellationException) {
            // WAJIB ditangani SEBELUM CancellationException karena TimeoutCancellationException adalah subkelasnya
            val message =
                "Dialog Google Sign-In tidak merespons dalam 25 detik (${e.javaClass.simpleName}). Pastikan Google Play Services aktif dan coba lagi."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        } catch (e: GetCredentialCancellationException) {
            Log.d(LOG_TAG, "[7] Error: Cancelled by user (${e.javaClass.simpleName})")
            GoogleSignInResult.Cancelled
        } catch (ce: CancellationException) {
            Log.d(LOG_TAG, "[7] Error: Coroutine cancelled (${ce.javaClass.simpleName})")
            throw ce
        } catch (e: NoCredentialException) {
            val detail = e.errorMessage?.toString()?.take(80).orEmpty()
            val suffix = if (detail.isNotBlank()) " - $detail" else ""
            val message =
                "Belum ada akun Google yang tersedia di perangkat ini (${e.javaClass.simpleName}$suffix)."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        } catch (e: GetCredentialProviderConfigurationException) {
            val message =
                "Layanan Credential Manager / Google Play Services belum siap (${e.javaClass.simpleName})."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        } catch (e: GetCredentialUnsupportedException) {
            val message =
                "Perangkat tidak mendukung Credential Manager Google (${e.javaClass.simpleName})."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        } catch (e: GoogleIdTokenParsingException) {
            val message =
                "Gagal membaca token Google Sign-In (${e.javaClass.simpleName})."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        } catch (e: GetCredentialException) {
            val rawMessage = e.errorMessage?.toString().orEmpty()
            if (rawMessage.contains("cancel", ignoreCase = true) ||
                e.type.contains("CANCELED", ignoreCase = true)
            ) {
                Log.d(LOG_TAG, "[7] Error: Cancelled (${e.javaClass.simpleName}: $rawMessage)")
                GoogleSignInResult.Cancelled
            } else {
                val shortReason = rawMessage.take(90).ifBlank { e.type }
                val message =
                    "Login Google gagal (${e.javaClass.simpleName}: $shortReason)."
                Log.d(LOG_TAG, "[7] Error: $message")
                GoogleSignInResult.Error(message)
            }
        } catch (e: Exception) {
            val shortReason = e.message?.take(90).orEmpty()
            val detail = if (shortReason.isNotBlank()) ": $shortReason" else ""
            val message = "Login Google gagal (${e.javaClass.simpleName}$detail)."
            Log.d(LOG_TAG, "[7] Error: $message")
            GoogleSignInResult.Error(message)
        }
    }
}

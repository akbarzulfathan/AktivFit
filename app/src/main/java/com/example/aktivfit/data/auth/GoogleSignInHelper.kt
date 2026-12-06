package com.example.aktivfit.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException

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
 * Helper untuk menjalankan alur Google Sign-In modern berbasis Credential Manager (`androidx.credentials` + `googleid`).
 */
object GoogleSignInHelper {

    suspend fun requestGoogleIdToken(context: Context): GoogleSignInResult {
        val activity = context.findActivity()
            ?: return GoogleSignInResult.Error(
                "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
            )

        val webClientId = resolveWebClientId(activity)
            ?: return GoogleSignInResult.Error(
                "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
            )

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(activity)

        return try {
            // Tidak memotong waktu interaksi pengguna saat memilih akun pada dialog CredentialManager
            val response = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInResult.Success(idToken = googleIdTokenCredential.idToken)
            } else {
                GoogleSignInResult.Error(
                    "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
                )
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error("Belum ada akun Google aktif di perangkat ini")
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInResult.Error(
                "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
            )
        } catch (e: GetCredentialException) {
            val rawMessage = e.errorMessage?.toString().orEmpty()
            if (rawMessage.contains("cancel", ignoreCase = true)) {
                GoogleSignInResult.Cancelled
            } else {
                GoogleSignInResult.Error(
                    "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
                )
            }
        } catch (_: Exception) {
            GoogleSignInResult.Error(
                "Login Google gagal. Pastikan akun Google & SHA-1 Firebase sudah aktif."
            )
        }
    }

    /**
     * Membaca resource string `default_web_client_id` yang dihasilkan oleh `google-services.json`
     * secara aman agar tidak gagal kompilasi maupun crash apabila resource belum ditemukan.
     */
    @android.annotation.SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(context: Context): String? {
        return try {
            val resourceId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resourceId == 0) {
                null
            } else {
                context.getString(resourceId).trim().takeIf { it.isNotBlank() }
            }
        } catch (_: Resources.NotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}

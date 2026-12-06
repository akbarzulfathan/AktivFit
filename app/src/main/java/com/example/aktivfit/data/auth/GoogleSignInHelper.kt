package com.example.aktivfit.data.auth

import android.content.Context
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

    suspend fun requestGoogleIdToken(activityContext: Context): GoogleSignInResult {
        val webClientId = resolveWebClientId(activityContext)
            ?: return GoogleSignInResult.Error(
                "Konfigurasi Google Sign-In belum tersedia (default_web_client_id tidak ditemukan)."
            )

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(activityContext)

        return try {
            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInResult.Success(idToken = googleIdTokenCredential.idToken)
            } else {
                GoogleSignInResult.Error("Jenis kredensial Google tidak dikenali.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error(
                "Tidak ada akun Google yang tersedia di perangkat ini. Silakan tambahkan akun Google terlebih dahulu."
            )
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInResult.Error("Gagal memproses token akun Google. Silakan coba lagi.")
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(
                e.errorMessage?.toString()?.ifBlank { null }
                    ?: "Gagal masuk dengan Google. Periksa koneksi dan konfigurasi akun Anda."
            )
        } catch (e: Exception) {
            GoogleSignInResult.Error(
                e.localizedMessage?.ifBlank { null }
                    ?: "Terjadi kesalahan saat masuk dengan Google."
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

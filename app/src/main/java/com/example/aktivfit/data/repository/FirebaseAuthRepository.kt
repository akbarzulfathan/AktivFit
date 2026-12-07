package com.example.aktivfit.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.aktivfit.data.auth.GoogleSignInHelper
import com.example.aktivfit.domain.model.UserProfile
import com.example.aktivfit.domain.model.UserRole
import com.example.aktivfit.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi [AuthRepository] berbasis Firebase Authentication dan Cloud Firestore (`users/{uid}`).
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCurrentUserProfile(): Flow<UserProfile?> {
        return observeAuthUser().flatMapLatest { firebaseUser ->
            if (firebaseUser == null) {
                flowOf(null)
            } else {
                observeUserDocumentWithFallback(firebaseUser)
            }
        }
    }

    private fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    /**
     * Memantau dokumen `users/{uid}` secara real-time.
     * Apabila dokumen belum ada atau gagal dimuat sementara, tetap mengembalikan fallback [UserProfile]
     * dari [FirebaseUser] (role default [UserRole.USER]) agar sesi tidak stuck di Checking atau kembali ke Login.
     */
    private fun observeUserDocumentWithFallback(firebaseUser: FirebaseUser): Flow<UserProfile> {
        val fallbackProfile = firebaseUser.toFallbackUserProfile()
        return callbackFlow {
            val docRef = firestore.collection(USERS_COLLECTION).document(firebaseUser.uid)
            val registration = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(fallbackProfile)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toUserProfile(fallbackProfile))
                } else {
                    trySend(fallbackProfile)
                }
            }
            awaitClose {
                registration.remove()
            }
        }.catch {
            emit(fallbackProfile)
        }
    }

    override suspend fun loginWithEmail(
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val authResult = firebaseAuth
                .signInWithEmailAndPassword(email.trim(), password)
                .await()
            val user = authResult.user
                ?: return@withContext Result.failure(
                    IllegalStateException("Akun tidak ditemukan setelah masuk.")
                )
            val profile = fetchOrCreateProfile(firebaseUser = user, overrideName = null)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    override suspend fun registerWithEmail(
        name: String,
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val trimmedName = name.trim()
            val trimmedEmail = email.trim()
            val authResult = firebaseAuth
                .createUserWithEmailAndPassword(trimmedEmail, password)
                .await()
            val user = authResult.user
                ?: return@withContext Result.failure(
                    IllegalStateException("Gagal membuat akun baru.")
                )

            runCatching {
                val request = userProfileChangeRequest {
                    displayName = trimmedName
                }
                user.updateProfile(request).await()
            }

            val defaultProfile = UserProfile(
                uid = user.uid,
                name = trimmedName,
                email = trimmedEmail,
                photoUrl = user.photoUrl?.toString().orEmpty(),
                role = UserRole.USER,
                heightCm = DEFAULT_HEIGHT_CM,
                weightKg = DEFAULT_WEIGHT_KG,
                age = DEFAULT_AGE,
                dailyStepTarget = DEFAULT_DAILY_STEP_TARGET,
                createdAt = System.currentTimeMillis()
            )

            runCatching {
                firestore.collection(USERS_COLLECTION)
                    .document(user.uid)
                    .set(defaultProfile.toFirestoreMap(), SetOptions.merge())
                    .await()
            }

            Result.success(defaultProfile)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    override suspend fun loginWithGoogle(idToken: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            try {
                withTimeout(GOOGLE_LOGIN_TIMEOUT_MS) {
                    val credential = GoogleAuthProvider.getCredential(idToken, null)
                    val authResult = firebaseAuth.signInWithCredential(credential).await()
                    val user = authResult.user
                        ?: return@withTimeout Result.failure(
                            IllegalStateException(
                                "Login Google gagal: akun Firebase kosong (NullFirebaseUser)."
                            )
                        )
                    Log.d(
                        GoogleSignInHelper.LOG_TAG,
                        "[5] FirebaseAuth OK (uid=${user.uid})"
                    )
                    val profile = fetchOrCreateProfile(firebaseUser = user, overrideName = null)
                    Log.d(
                        GoogleSignInHelper.LOG_TAG,
                        "[6] Firestore Profile OK (uid=${profile.uid}, role=${profile.role.name})"
                    )
                    Result.success(profile)
                }
            } catch (e: TimeoutCancellationException) {
                val message =
                    "Koneksi ke server Google/Firebase terlalu lama (${e.javaClass.simpleName}). Periksa jaringan dan coba lagi."
                Log.d(GoogleSignInHelper.LOG_TAG, "[7] Error: $message")
                Result.failure(Exception(message))
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val mapped = mapGoogleAuthError(e)
                Log.d(
                    GoogleSignInHelper.LOG_TAG,
                    "[7] Error: ${e.javaClass.simpleName} - ${e.message} -> $mapped"
                )
                Result.failure(Exception(mapped))
            }
        }

    override suspend fun updateUserProfile(
        uid: String,
        name: String,
        heightCm: Int,
        weightKg: Double,
        age: Int,
        dailyStepTarget: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmedName = name.trim()
            val docRef = firestore.collection(USERS_COLLECTION).document(uid)
            val updates = mutableMapOf<String, Any>(
                FIELD_UID to uid,
                FIELD_NAME to trimmedName,
                FIELD_HEIGHT_CM to heightCm,
                FIELD_WEIGHT_KG to weightKg,
                FIELD_AGE to age,
                FIELD_DAILY_STEP_TARGET to dailyStepTarget
            )

            val currentUser = firebaseAuth.currentUser
            if (currentUser != null && currentUser.uid == uid) {
                currentUser.email?.takeIf { it.isNotBlank() }?.let { email ->
                    updates[FIELD_EMAIL] = email
                }
                runCatching {
                    currentUser.updateProfile(
                        userProfileChangeRequest { displayName = trimmedName }
                    ).await()
                }
            }

            // Menggunakan merge agar field sensitif seperti `role` tidak pernah tertimpa dari client.
            docRef.set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                Exception("Gagal memperbarui profil. Periksa koneksi internet Anda.")
            )
        }
    }

    override suspend fun updateProfilePhotoUrl(
        uid: String,
        photoUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val docRef = firestore.collection(USERS_COLLECTION).document(uid)
            docRef.set(
                mapOf(
                    FIELD_UID to uid,
                    FIELD_PHOTO_URL to photoUrl
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                Exception("Foto tersimpan lokal, tetapi gagal menyinkronkan ke server.")
            )
        }
    }

    override suspend fun logout() {
        withContext(Dispatchers.IO) {
            firebaseAuth.signOut()
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private suspend fun fetchOrCreateProfile(
        firebaseUser: FirebaseUser,
        overrideName: String?
    ): UserProfile {
        val fallback = firebaseUser.toFallbackUserProfile(overrideName = overrideName)
        return runCatching {
            withTimeout(PROFILE_SYNC_TIMEOUT_MS) {
                val docRef = firestore.collection(USERS_COLLECTION).document(firebaseUser.uid)
                val snapshot = docRef.get().await()
                if (snapshot.exists()) {
                    snapshot.toUserProfile(fallback)
                } else {
                    docRef.set(fallback.toFirestoreMap(), SetOptions.merge()).await()
                    fallback
                }
            }
        }.getOrElse {
            fallback
        }
    }

    private fun FirebaseUser.toFallbackUserProfile(overrideName: String? = null): UserProfile {
        val resolvedName = overrideName?.trim()?.takeIf { it.isNotBlank() }
            ?: displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Pengguna AktivFit"

        return UserProfile(
            uid = uid,
            name = resolvedName,
            email = email.orEmpty(),
            photoUrl = photoUrl?.toString().orEmpty(),
            role = UserRole.USER,
            heightCm = DEFAULT_HEIGHT_CM,
            weightKg = DEFAULT_WEIGHT_KG,
            age = DEFAULT_AGE,
            dailyStepTarget = DEFAULT_DAILY_STEP_TARGET,
            createdAt = metadata?.creationTimestamp ?: System.currentTimeMillis()
        )
    }

    private fun DocumentSnapshot.toUserProfile(fallback: UserProfile): UserProfile {
        return UserProfile(
            uid = getString(FIELD_UID)?.ifBlank { fallback.uid } ?: fallback.uid,
            name = getString(FIELD_NAME)?.ifBlank { fallback.name } ?: fallback.name,
            email = getString(FIELD_EMAIL)?.ifBlank { fallback.email } ?: fallback.email,
            photoUrl = getString(FIELD_PHOTO_URL) ?: fallback.photoUrl,
            role = UserRole.fromFirestore(getString(FIELD_ROLE)),
            heightCm = (getLong(FIELD_HEIGHT_CM)?.toInt() ?: fallback.heightCm).coerceIn(80, 250),
            weightKg = (getDouble(FIELD_WEIGHT_KG) ?: getLong(FIELD_WEIGHT_KG)?.toDouble()
                ?: fallback.weightKg).coerceIn(20.0, 300.0),
            age = (getLong(FIELD_AGE)?.toInt() ?: fallback.age).coerceIn(10, 120),
            dailyStepTarget = (getLong(FIELD_DAILY_STEP_TARGET)?.toInt()
                ?: fallback.dailyStepTarget).coerceIn(1_000, 100_000),
            createdAt = getLong(FIELD_CREATED_AT) ?: fallback.createdAt
        )
    }

    private fun UserProfile.toFirestoreMap(): Map<String, Any> = mapOf(
        FIELD_UID to uid,
        FIELD_NAME to name,
        FIELD_EMAIL to email,
        FIELD_PHOTO_URL to photoUrl,
        FIELD_ROLE to role.firestoreValue,
        FIELD_HEIGHT_CM to heightCm,
        FIELD_WEIGHT_KG to weightKg,
        FIELD_AGE to age,
        FIELD_DAILY_STEP_TARGET to dailyStepTarget,
        FIELD_CREATED_AT to createdAt
    )

    private fun mapAuthError(throwable: Throwable): String {
        if (throwable is FirebaseNetworkException) {
            return "Koneksi internet bermasalah. Pastikan perangkat terhubung ke jaringan."
        }
        if (throwable is FirebaseAuthException) {
            return when (throwable.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Format alamat email tidak valid."
                "ERROR_WRONG_PASSWORD",
                "ERROR_INVALID_CREDENTIAL" -> "Email atau kata sandi tidak sesuai. Silakan periksa kembali."
                "ERROR_USER_NOT_FOUND" -> "Akun dengan email tersebut belum terdaftar."
                "ERROR_USER_DISABLED" -> "Akun ini telah dinonaktifkan. Hubungi administrator."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "Email sudah terdaftar. Silakan masuk menggunakan akun Anda."
                "ERROR_WEAK_PASSWORD" -> "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
                "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Silakan tunggu beberapa saat lagi."
                "ERROR_OPERATION_NOT_ALLOWED" -> "Metode autentikasi ini belum diaktifkan di Firebase."
                else -> throwable.localizedMessage?.ifBlank { null }
                    ?: "Autentikasi gagal. Silakan coba beberapa saat lagi."
            }
        }
        return throwable.localizedMessage?.ifBlank { null }
            ?: "Terjadi kesalahan. Silakan coba lagi."
    }

    private fun mapGoogleAuthError(throwable: Throwable): String {
        if (throwable is FirebaseNetworkException) {
            return "Koneksi internet bermasalah (FirebaseNetworkException). Pastikan perangkat terhubung ke jaringan."
        }
        if (throwable is FirebaseAuthException) {
            val code = throwable.errorCode.ifBlank { throwable.javaClass.simpleName }
            return when (throwable.errorCode) {
                "ERROR_USER_DISABLED" ->
                    "Akun ini telah dinonaktifkan ($code). Hubungi administrator."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Terlalu banyak percobaan ($code). Silakan tunggu beberapa saat lagi."
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Login Google belum diaktifkan di Firebase Console ($code)."
                "ERROR_INVALID_CREDENTIAL" ->
                    "Token Google tidak valid atau SHA-1/Web Client ID tidak cocok ($code)."
                "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                    "Email sudah terdaftar dengan metode masuk berbeda ($code)."
                else -> "Login Google gagal ($code)."
            }
        }
        val shortDetail = throwable.message?.take(80).orEmpty()
        val suffix = if (shortDetail.isNotBlank()) ": $shortDetail" else ""
        return "Login Google gagal (${throwable.javaClass.simpleName}$suffix)."
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_UID = "uid"
        const val FIELD_NAME = "name"
        const val FIELD_EMAIL = "email"
        const val FIELD_PHOTO_URL = "photoUrl"
        const val FIELD_ROLE = "role"
        const val FIELD_HEIGHT_CM = "heightCm"
        const val FIELD_WEIGHT_KG = "weightKg"
        const val FIELD_AGE = "age"
        const val FIELD_DAILY_STEP_TARGET = "dailyStepTarget"
        const val FIELD_CREATED_AT = "createdAt"

        const val DEFAULT_HEIGHT_CM = 170
        const val DEFAULT_WEIGHT_KG = 65.0
        const val DEFAULT_AGE = 25
        const val DEFAULT_DAILY_STEP_TARGET = 10_000

        const val GOOGLE_LOGIN_TIMEOUT_MS = 15_000L
        const val PROFILE_SYNC_TIMEOUT_MS = 6_000L
    }
}

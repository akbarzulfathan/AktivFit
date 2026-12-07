package com.example.aktivfit.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.aktivfit.data.auth.GoogleSignInHelper
import com.example.aktivfit.domain.model.FitnessGoalOptions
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicBoolean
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
     * - Jika dokumen eksis, deserialisasi dengan kompatibilitas penuh akun lama/Admin.
     * - Jika snapshot berasal dari cache lokal yang belum memiliki dokumen (`!exists && isFromCache`),
     *   tunggu respons server dengan batas waktu aman [OFFLINE_SNAPSHOT_TIMEOUT_MS] agar akun lama
     *   tidak mengalami flicker onboarding saat login di perangkat baru maupun macet saat offline.
     * - Jika server mengonfirmasi dokumen belum ada (`!exists && !isFromCache`), anggap pengguna baru
     *   (`isOnboardingCompleted = false`) sehingga langsung masuk ke onboarding.
     */
    private fun observeUserDocumentWithFallback(firebaseUser: FirebaseUser): Flow<UserProfile> {
        val offlineFallbackProfile = firebaseUser.toFallbackUserProfile(
            isOnboardingCompleted = true
        )
        val newAccountFallbackProfile = firebaseUser.toFallbackUserProfile(
            isOnboardingCompleted = false
        )

        return callbackFlow {
            val hasEmitted = AtomicBoolean(false)
            val offlineTimeoutJob = launch {
                delay(OFFLINE_SNAPSHOT_TIMEOUT_MS)
                if (hasEmitted.compareAndSet(false, true)) {
                    trySend(offlineFallbackProfile)
                }
            }

            val docRef = firestore.collection(USERS_COLLECTION).document(firebaseUser.uid)
            val registration = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    offlineTimeoutJob.cancel()
                    hasEmitted.set(true)
                    trySend(offlineFallbackProfile)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    offlineTimeoutJob.cancel()
                    hasEmitted.set(true)
                    trySend(snapshot.toUserProfile(offlineFallbackProfile))
                } else if (snapshot != null && !snapshot.metadata.isFromCache) {
                    // Server memastikan dokumen belum ada (pengguna baru mendaftar / login Google pertama kali)
                    offlineTimeoutJob.cancel()
                    hasEmitted.set(true)
                    trySend(newAccountFallbackProfile)
                }
                // Bila snapshot != null && !exists() && isFromCache:
                // tunggu snapshot server berikutnya atau offlineTimeoutJob bila perangkat benar-benar offline.
            }

            awaitClose {
                offlineTimeoutJob.cancel()
                registration.remove()
            }
        }.catch {
            emit(offlineFallbackProfile)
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

            val newUserProfile = UserProfile(
                uid = user.uid,
                name = trimmedName,
                email = trimmedEmail,
                photoUrl = user.photoUrl?.toString().orEmpty(),
                role = UserRole.USER,
                gender = "",
                age = 0,
                weightKg = 0.0,
                heightCm = 0.0,
                fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS,
                dailyStepGoal = UserProfile.DEFAULT_DAILY_STEP_GOAL,
                dailyCalorieGoal = UserProfile.DEFAULT_DAILY_CALORIE_GOAL,
                isOnboardingCompleted = false,
                createdAt = System.currentTimeMillis()
            )

            runCatching {
                firestore.collection(USERS_COLLECTION)
                    .document(user.uid)
                    .set(newUserProfile.toFirestoreMap(), SetOptions.merge())
                    .await()
            }

            Result.success(newUserProfile)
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
                        "[6] Firestore Profile OK (uid=${profile.uid}, role=${profile.role.name}, onboarding=${profile.isOnboardingCompleted})"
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
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ): Result<Unit> = saveProfileFields(
        uid = uid,
        name = name,
        gender = gender,
        age = age,
        weightKg = weightKg,
        heightCm = heightCm,
        fitnessGoal = fitnessGoal,
        dailyStepGoal = dailyStepGoal,
        dailyCalorieGoal = dailyCalorieGoal,
        markOnboardingCompleted = false
    )

    override suspend fun completeOnboarding(
        uid: String,
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ): Result<Unit> = saveProfileFields(
        uid = uid,
        name = name,
        gender = gender,
        age = age,
        weightKg = weightKg,
        heightCm = heightCm,
        fitnessGoal = fitnessGoal,
        dailyStepGoal = dailyStepGoal,
        dailyCalorieGoal = dailyCalorieGoal,
        markOnboardingCompleted = true
    )

    private suspend fun saveProfileFields(
        uid: String,
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int,
        markOnboardingCompleted: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmedName = name.trim()
            val trimmedGender = gender.trim()
            val resolvedGoal = fitnessGoal.trim().ifBlank { FitnessGoalOptions.MAINTAIN_FITNESS }
            val docRef = firestore.collection(USERS_COLLECTION).document(uid)
            val updates = mutableMapOf<String, Any>(
                FIELD_UID to uid,
                FIELD_NAME to trimmedName,
                FIELD_GENDER to trimmedGender,
                FIELD_AGE to age,
                FIELD_WEIGHT_KG to weightKg,
                FIELD_HEIGHT_CM to heightCm,
                FIELD_FITNESS_GOAL to resolvedGoal,
                FIELD_DAILY_STEP_GOAL to dailyStepGoal,
                FIELD_DAILY_STEP_TARGET to dailyStepGoal,
                FIELD_DAILY_CALORIE_GOAL to dailyCalorieGoal
            )
            if (markOnboardingCompleted) {
                updates[FIELD_IS_ONBOARDING_COMPLETED] = true
            }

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
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                Exception("Gagal menyimpan profil. Periksa koneksi internet Anda lalu coba lagi.")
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
        val newAccountProfile = firebaseUser.toFallbackUserProfile(
            overrideName = overrideName,
            isOnboardingCompleted = false
        )
        val offlineFallback = firebaseUser.toFallbackUserProfile(
            overrideName = overrideName,
            isOnboardingCompleted = true
        )
        return runCatching {
            withTimeout(PROFILE_SYNC_TIMEOUT_MS) {
                val docRef = firestore.collection(USERS_COLLECTION).document(firebaseUser.uid)
                val snapshot = docRef.get().await()
                if (snapshot.exists()) {
                    snapshot.toUserProfile(offlineFallback)
                } else {
                    docRef.set(newAccountProfile.toFirestoreMap(), SetOptions.merge()).await()
                    newAccountProfile
                }
            }
        }.getOrElse {
            offlineFallback
        }
    }

    private fun FirebaseUser.toFallbackUserProfile(
        overrideName: String? = null,
        isOnboardingCompleted: Boolean = true
    ): UserProfile {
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
            gender = "",
            age = 0,
            weightKg = 0.0,
            heightCm = 0.0,
            fitnessGoal = FitnessGoalOptions.MAINTAIN_FITNESS,
            dailyStepGoal = UserProfile.DEFAULT_DAILY_STEP_GOAL,
            dailyCalorieGoal = UserProfile.DEFAULT_DAILY_CALORIE_GOAL,
            isOnboardingCompleted = isOnboardingCompleted,
            createdAt = metadata?.creationTimestamp ?: System.currentTimeMillis()
        )
    }

    private fun DocumentSnapshot.toUserProfile(fallback: UserProfile): UserProfile {
        val resolvedRole = UserRole.fromFirestore(getString(FIELD_ROLE))
        val rawOnboardingFlag = getBoolean(FIELD_IS_ONBOARDING_COMPLETED)
        // Akun Admin dan akun lama (belum memiliki field `isOnboardingCompleted`) tidak diblokir.
        val resolvedOnboardingCompleted = when {
            resolvedRole == UserRole.ADMIN -> true
            rawOnboardingFlag != null -> rawOnboardingFlag
            else -> true
        }

        val rawHeight = getDouble(FIELD_HEIGHT_CM)
            ?: getLong(FIELD_HEIGHT_CM)?.toDouble()
            ?: fallback.heightCm
        val safeHeight = if (rawHeight > 0.0) rawHeight.coerceIn(80.0, 250.0) else 0.0

        val rawWeight = getDouble(FIELD_WEIGHT_KG)
            ?: getLong(FIELD_WEIGHT_KG)?.toDouble()
            ?: fallback.weightKg
        val safeWeight = if (rawWeight > 0.0) rawWeight.coerceIn(20.0, 300.0) else 0.0

        val rawAge = getLong(FIELD_AGE)?.toInt() ?: fallback.age
        val safeAge = if (rawAge > 0) rawAge.coerceIn(10, 120) else 0

        val rawStepGoal = getLong(FIELD_DAILY_STEP_GOAL)?.toInt()
            ?: getLong(FIELD_DAILY_STEP_TARGET)?.toInt()
            ?: fallback.dailyStepGoal
        val safeStepGoal = rawStepGoal.coerceIn(1_000, 100_000)

        val rawCalorieGoal = getLong(FIELD_DAILY_CALORIE_GOAL)?.toInt()
            ?: fallback.dailyCalorieGoal
        val safeCalorieGoal = rawCalorieGoal.coerceIn(150, 3_000)

        val resolvedFitnessGoal = getString(FIELD_FITNESS_GOAL)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: FitnessGoalOptions.MAINTAIN_FITNESS

        return UserProfile(
            uid = getString(FIELD_UID)?.ifBlank { fallback.uid } ?: fallback.uid,
            name = getString(FIELD_NAME)?.ifBlank { fallback.name } ?: fallback.name,
            email = getString(FIELD_EMAIL)?.ifBlank { fallback.email } ?: fallback.email,
            photoUrl = getString(FIELD_PHOTO_URL) ?: fallback.photoUrl,
            role = resolvedRole,
            gender = getString(FIELD_GENDER).orEmpty(),
            age = safeAge,
            weightKg = safeWeight,
            heightCm = safeHeight,
            fitnessGoal = resolvedFitnessGoal,
            dailyStepGoal = safeStepGoal,
            dailyCalorieGoal = safeCalorieGoal,
            isOnboardingCompleted = resolvedOnboardingCompleted,
            createdAt = getLong(FIELD_CREATED_AT) ?: fallback.createdAt
        )
    }

    private fun UserProfile.toFirestoreMap(): Map<String, Any> = mapOf(
        FIELD_UID to uid,
        FIELD_NAME to name,
        FIELD_EMAIL to email,
        FIELD_PHOTO_URL to photoUrl,
        FIELD_ROLE to role.firestoreValue,
        FIELD_GENDER to gender,
        FIELD_AGE to age,
        FIELD_WEIGHT_KG to weightKg,
        FIELD_HEIGHT_CM to heightCm,
        FIELD_FITNESS_GOAL to fitnessGoal,
        FIELD_DAILY_STEP_GOAL to dailyStepGoal,
        FIELD_DAILY_STEP_TARGET to dailyStepGoal,
        FIELD_DAILY_CALORIE_GOAL to dailyCalorieGoal,
        FIELD_IS_ONBOARDING_COMPLETED to isOnboardingCompleted,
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
        const val FIELD_GENDER = "gender"
        const val FIELD_AGE = "age"
        const val FIELD_WEIGHT_KG = "weightKg"
        const val FIELD_HEIGHT_CM = "heightCm"
        const val FIELD_FITNESS_GOAL = "fitnessGoal"
        const val FIELD_DAILY_STEP_GOAL = "dailyStepGoal"
        const val FIELD_DAILY_STEP_TARGET = "dailyStepTarget"
        const val FIELD_DAILY_CALORIE_GOAL = "dailyCalorieGoal"
        const val FIELD_IS_ONBOARDING_COMPLETED = "isOnboardingCompleted"
        const val FIELD_CREATED_AT = "createdAt"

        const val GOOGLE_LOGIN_TIMEOUT_MS = 15_000L
        const val PROFILE_SYNC_TIMEOUT_MS = 6_000L
        const val OFFLINE_SNAPSHOT_TIMEOUT_MS = 3_500L
    }
}

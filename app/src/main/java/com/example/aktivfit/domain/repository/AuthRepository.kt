package com.example.aktivfit.domain.repository

import com.example.aktivfit.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk autentikasi Firebase, sinkronisasi profil Firestore, dan manajemen sesi.
 */
interface AuthRepository {
    /**
     * Memantau profil pengguna yang sedang masuk secara real-time.
     * Memancarkan `null` apabila belum ada sesi autentikasi aktif.
     */
    fun observeCurrentUserProfile(): Flow<UserProfile?>

    suspend fun loginWithEmail(email: String, password: String): Result<UserProfile>

    suspend fun registerWithEmail(
        name: String,
        email: String,
        password: String
    ): Result<UserProfile>

    suspend fun loginWithGoogle(idToken: String): Result<UserProfile>

    suspend fun updateUserProfile(
        uid: String,
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ): Result<Unit>

    suspend fun completeOnboarding(
        uid: String,
        name: String,
        gender: String,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        fitnessGoal: String,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int
    ): Result<Unit>

    suspend fun updateProfilePhotoUrl(uid: String, photoUrl: String): Result<Unit>

    suspend fun logout()
}

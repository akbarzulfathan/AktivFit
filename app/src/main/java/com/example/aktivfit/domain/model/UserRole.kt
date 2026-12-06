package com.example.aktivfit.domain.model

/**
 * Peran pengguna di dalam ekosistem AktivFit untuk pengaturan akses berbasis peran (RBAC).
 */
enum class UserRole(val firestoreValue: String, val displayLabel: String) {
    USER(firestoreValue = "USER", displayLabel = "Member"),
    ADMIN(firestoreValue = "ADMIN", displayLabel = "Admin");

    companion object {
        fun fromFirestore(value: String?): UserRole {
            return when (value?.trim()?.uppercase()) {
                ADMIN.firestoreValue -> ADMIN
                else -> USER
            }
        }
    }
}

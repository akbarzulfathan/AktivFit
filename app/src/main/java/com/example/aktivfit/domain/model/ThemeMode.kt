package com.example.aktivfit.domain.model

/**
 * Mode tampilan tema aplikasi AktivFit yang disimpan secara persisten.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStoredValue(value: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}

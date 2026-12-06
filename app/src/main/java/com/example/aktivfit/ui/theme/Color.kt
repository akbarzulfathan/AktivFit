package com.example.aktivfit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =============================================================================
// Token Warna Baku AktivFit — Mode Terang (Light Mode)
// =============================================================================
val LightBackground = Color(0xFFF8FAFC)      // Soft Fresh White
val LightSurface = Color(0xFFFFFFFF)         // Pure White
val LightSurfaceVariant = Color(0xFFF1F5F9)  // Cool Mist Slate
val LightTextPrimary = Color(0xFF1E293B)     // Dark Slate
val LightTextSecondary = Color(0xFF64748B)   // Muted Slate
val LightAccentTeal = Color(0xFF0D9488)      // Accent Utama (Teal)
val LightAccentTealContainer = Color(0xFFCCFBF1)
val LightOnAccentTealContainer = Color(0xFF115E59)
val LightHeartRateRose = Color(0xFFE11D48)   // Heart Rate Accent (Rose)
val LightHeartRateRoseContainer = Color(0xFFFFE4E6)
val LightOnHeartRateRoseContainer = Color(0xFF9F1239)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)

// =============================================================================
// Token Warna Baku AktivFit — Mode Gelap (Dark Mode)
// =============================================================================
val DarkBackground = Color(0xFF090D16)       // Midnight Blue
val DarkSurface = Color(0xFF131B2E)          // Deep Navy
val DarkSurfaceVariant = Color(0xFF1E293B)   // Elevated Navy Slate
val DarkTextPrimary = Color(0xFFF8FAFC)      // Off White
val DarkTextSecondary = Color(0xFF94A3B8)    // Cool Gray
val DarkAccentTeal = Color(0xFF2DD4BF)       // Accent Utama (Teal)
val DarkAccentTealContainer = Color(0xFF134E4A)
val DarkOnAccentTealContainer = Color(0xFFCCFBF1)
val DarkHeartRateRose = Color(0xFFFB7185)    // Heart Rate Accent (Rose)
val DarkHeartRateRoseContainer = Color(0xFF4C0519)
val DarkOnHeartRateRoseContainer = Color(0xFFFFE4E6)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF1E293B)

// =============================================================================
// Token Semantik & Glassmorphism Turunan
// =============================================================================
private val LightGlassSurface = Color(0xD9FFFFFF)          // Putih semi-transparan (~85%)
private val LightGlassHighlight = Color(0xF5FFFFFF)        // Sorotan tipis sisi atas kartu
private val LightGlassBorder = Color(0xB8CBD5E1)           // Border tipis halus adaptif Light
private val LightProgressTrack = Color(0xFFE2E8F0)
private val LightChartGridLine = Color(0xFFE2E8F0)
private val LightStatusPositive = Color(0xFF059669)
private val LightStatusPositiveContainer = Color(0xFFD1FAE5)
private val LightStatusWarning = Color(0xFFD97706)
private val LightStatusWarningContainer = Color(0xFFFEF3C7)
private val LightStatusSleep = Color(0xFF4F46E5)
private val LightStatusSleepContainer = Color(0xFFE0E7FF)
private val LightStatusInfo = Color(0xFF0284C7)
private val LightStatusInfoContainer = Color(0xFFE0F2FE)

private val DarkGlassSurface = Color(0xCC131B2E)           // Deep Navy semi-transparan (~80%)
private val DarkGlassHighlight = Color(0xE01B2640)         // Sorotan lembut sisi atas kartu
private val DarkGlassBorder = Color(0x2E94A3B8)            // Border kaca tipis adaptif Dark
private val DarkProgressTrack = Color(0xFF1E293B)
private val DarkChartGridLine = Color(0xFF1E293B)
private val DarkStatusPositive = Color(0xFF34D399)
private val DarkStatusPositiveContainer = Color(0xFF064E3B)
private val DarkStatusWarning = Color(0xFFFBBF24)
private val DarkStatusWarningContainer = Color(0xFF451A03)
private val DarkStatusSleep = Color(0xFF818CF8)
private val DarkStatusSleepContainer = Color(0xFF1E1B4B)
private val DarkStatusInfo = Color(0xFF38BDF8)
private val DarkStatusInfoContainer = Color(0xFF0C4A6E)

/**
 * Kumpulan token warna kustom AktivFit di luar Material 3 ColorScheme standar,
 * termasuk token glassmorphism, cincin progres, grafik detak jantung, dan badge status.
 */
@Immutable
data class ExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentTeal: Color,
    val accentTealContainer: Color,
    val accentTealGlow: Color,
    val heartRateRose: Color,
    val heartRateRoseContainer: Color,
    val heartRateGradientStart: Color,
    val heartRateGradientEnd: Color,
    val glassSurface: Color,
    val glassSurfaceHighlight: Color,
    val glassBorder: Color,
    val progressTrack: Color,
    val chartGridLine: Color,
    val statusPositive: Color,
    val statusPositiveContainer: Color,
    val statusWarning: Color,
    val statusWarningContainer: Color,
    val statusSleep: Color,
    val statusSleepContainer: Color,
    val statusInfo: Color,
    val statusInfoContainer: Color
)

val LightExtendedColors = ExtendedColors(
    isDark = false,
    background = LightBackground,
    cardSurface = LightSurface,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    accentTeal = LightAccentTeal,
    accentTealContainer = LightAccentTealContainer,
    accentTealGlow = LightAccentTeal.copy(alpha = 0.22f),
    heartRateRose = LightHeartRateRose,
    heartRateRoseContainer = LightHeartRateRoseContainer,
    heartRateGradientStart = LightHeartRateRose.copy(alpha = 0.26f),
    heartRateGradientEnd = LightHeartRateRose.copy(alpha = 0.0f),
    glassSurface = LightGlassSurface,
    glassSurfaceHighlight = LightGlassHighlight,
    glassBorder = LightGlassBorder,
    progressTrack = LightProgressTrack,
    chartGridLine = LightChartGridLine,
    statusPositive = LightStatusPositive,
    statusPositiveContainer = LightStatusPositiveContainer,
    statusWarning = LightStatusWarning,
    statusWarningContainer = LightStatusWarningContainer,
    statusSleep = LightStatusSleep,
    statusSleepContainer = LightStatusSleepContainer,
    statusInfo = LightStatusInfo,
    statusInfoContainer = LightStatusInfoContainer
)

val DarkExtendedColors = ExtendedColors(
    isDark = true,
    background = DarkBackground,
    cardSurface = DarkSurface,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    accentTeal = DarkAccentTeal,
    accentTealContainer = DarkAccentTealContainer,
    accentTealGlow = DarkAccentTeal.copy(alpha = 0.36f),
    heartRateRose = DarkHeartRateRose,
    heartRateRoseContainer = DarkHeartRateRoseContainer,
    heartRateGradientStart = DarkHeartRateRose.copy(alpha = 0.32f),
    heartRateGradientEnd = DarkHeartRateRose.copy(alpha = 0.0f),
    glassSurface = DarkGlassSurface,
    glassSurfaceHighlight = DarkGlassHighlight,
    glassBorder = DarkGlassBorder,
    progressTrack = DarkProgressTrack,
    chartGridLine = DarkChartGridLine,
    statusPositive = DarkStatusPositive,
    statusPositiveContainer = DarkStatusPositiveContainer,
    statusWarning = DarkStatusWarning,
    statusWarningContainer = DarkStatusWarningContainer,
    statusSleep = DarkStatusSleep,
    statusSleepContainer = DarkStatusSleepContainer,
    statusInfo = DarkStatusInfo,
    statusInfoContainer = DarkStatusInfoContainer
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * Alias untuk konsistensi referensi aturan proyek (`LocalAktivFitColors.current`).
 */
val LocalAktivFitColors = LocalExtendedColors

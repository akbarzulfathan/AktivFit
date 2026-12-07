package com.example.aktivfit.ui.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.aktivfit.domain.model.WorkoutSource
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesiaLocale = Locale("in", "ID")
private val indonesianDateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", indonesiaLocale)
private val indonesianTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", indonesiaLocale)

/**
 * Memformat nominal harga ke format Rupiah rapi, misalnya `Rp 450.000`.
 */
fun formatRupiah(amount: Long): String {
    val numberFormat = NumberFormat.getNumberInstance(indonesiaLocale)
    val safeAmount = amount.coerceAtLeast(0L)
    return "Rp ${numberFormat.format(safeAmount)}"
}

/**
 * Memformat angka bulat dengan pemisah ribuan format Indonesia, misalnya `1.250`.
 */
fun formatIndonesianInt(value: Int): String {
    val numberFormat = NumberFormat.getIntegerInstance(indonesiaLocale)
    return numberFormat.format(value.coerceAtLeast(0))
}

/**
 * Memformat detik menjadi teks hitung mundur `MM:SS`, misalnya `00:45`.
 */
fun formatCountdownSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

/**
 * Memformat durasi latihan menjadi format `HH:MM:SS`, misalnya `00:42:18`.
 */
fun formatElapsedTime(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

/**
 * Memformat durasi secara ringkas dalam Bahasa Indonesia, misalnya `1j 25m`, `45 mnt`, atau `30 dtk`.
 */
fun formatCompactDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    if (safe == 0L) return "0 mnt"
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}j ${minutes}m"
        hours > 0L -> "${hours}j"
        minutes > 0L -> "$minutes mnt"
        else -> "$seconds dtk"
    }
}

/**
 * Memformat timestamp epoch milidetik ke format Indonesia `dd MMM yyyy • HH:mm`.
 */
fun formatIndonesianDateTime(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    if (epochMillis <= 0L) return "-"
    return Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(indonesianDateTimeFormatter)
}

/**
 * Memformat timestamp epoch milidetik ke format jam `HH:mm`.
 */
fun formatIndonesianTime(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    if (epochMillis <= 0L) return "-"
    return Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(indonesianTimeFormatter)
}

/**
 * Label singkat badge sumber pencatatan latihan (`GPS`, `Indoor`, `OCR`, `Manual`).
 */
fun WorkoutSource.shortBadgeLabel(): String = when (this) {
    WorkoutSource.GPS_TRACKING -> "GPS"
    WorkoutSource.INDOOR_TIMER -> "Indoor"
    WorkoutSource.OCR_SCAN -> "OCR"
    WorkoutSource.MANUAL -> "Manual"
}

/**
 * Label lengkap sumber pencatatan latihan dalam Bahasa Indonesia untuk tampilan detail.
 */
fun WorkoutSource.fullDisplayLabel(): String = when (this) {
    WorkoutSource.GPS_TRACKING -> "Pelacakan GPS"
    WorkoutSource.INDOOR_TIMER -> "Timer Indoor"
    WorkoutSource.OCR_SCAN -> "Smart OCR Scan"
    WorkoutSource.MANUAL -> "Input Manual"
}

/**
 * Memformat jarak dari meter menjadi kilometer dengan 2 angka desimal, misalnya `3.45`.
 */
fun formatDistanceKm(distanceMeters: Double): String {
    val km = (distanceMeters.coerceAtLeast(0.0)) / 1000.0
    return String.format(Locale.US, "%.2f", km)
}

/**
 * Memformat pace dalam detik/km menjadi format `M:SS`, atau `--:--` bila belum tersedia.
 */
fun formatPace(paceSecPerKm: Int): String {
    if (paceSecPerKm <= 0) return "--:--"
    val minutes = paceSecPerKm / 60
    val seconds = paceSecPerKm % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

/**
 * Mengembalikan ikon olahraga yang adaptif berdasarkan nama atau kategori olahraga.
 */
fun sportIconFor(sportName: String, category: String = ""): ImageVector {
    val key = "${sportName.lowercase(indonesiaLocale)} ${category.lowercase(indonesiaLocale)}"
    return when {
        "lari" in key || "run" in key || "jog" in key -> Icons.AutoMirrored.Rounded.DirectionsRun
        "jalan" in key || "walk" in key -> Icons.AutoMirrored.Rounded.DirectionsWalk
        "sepeda" in key || "cycl" in key || "bike" in key -> Icons.AutoMirrored.Rounded.DirectionsBike
        "badminton" in key || "padel" in key || "tenis" in key || "raket" in key -> Icons.Rounded.SportsTennis
        "futsal" in key || "soccer" in key || "bola" in key -> Icons.Rounded.SportsSoccer
        "basket" in key -> Icons.Rounded.SportsBasketball
        "gym" in key || "fitness" in key || "beban" in key || "kekuatan" in key -> Icons.Rounded.FitnessCenter
        "yoga" in key || "pilates" in key || "mobilitas" in key || "fleksibilitas" in key -> Icons.Rounded.SelfImprovement
        "renang" in key || "swim" in key -> Icons.Rounded.Pool
        else -> Icons.Rounded.Sports
    }
}

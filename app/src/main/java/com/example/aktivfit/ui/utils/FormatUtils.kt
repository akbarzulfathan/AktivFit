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
import java.text.NumberFormat
import java.util.Locale

private val indonesiaLocale = Locale("in", "ID")

/**
 * Memformat nominal harga ke format Rupiah rapi, misalnya `Rp 450.000`.
 */
fun formatRupiah(amount: Long): String {
    val numberFormat = NumberFormat.getNumberInstance(indonesiaLocale)
    val safeAmount = amount.coerceAtLeast(0L)
    return "Rp ${numberFormat.format(safeAmount)}"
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

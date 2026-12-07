package com.example.aktivfit.ui.utils

import java.util.Locale

/**
 * Tema warna gradien kategori olahraga untuk placeholder/error state saat perangkat offline
 * atau pratinjau Compose (`LocalInspectionMode`).
 */
enum class SportVisualTone {
    TEAL,
    INFO,
    POSITIVE,
    WARNING,
    SLEEP,
    ROSE
}

/**
 * Penyedia kurasi foto olahraga web yang stabil dan teroptimasi (`w=800&q=80`) untuk katalog olahraga.
 * Memprioritaskan URL kustom dari Admin jika tersedia, lalu memilih foto relevan berdasarkan nama/kategori.
 */
object SportImageProvider {

    private val indonesiaLocale = Locale("in", "ID")

    // URL foto olahraga beresolusi web teroptimasi (w=800&q=80)
    const val URL_RUNNING =
        "https://images.unsplash.com/photo-1476480862126-209bfaa8edc8?auto=format&fit=crop&w=800&q=80"
    const val URL_WALKING =
        "https://images.unsplash.com/photo-1538805060514-97d9cc17730c?auto=format&fit=crop&w=800&q=80"
    const val URL_FUTSAL =
        "https://images.unsplash.com/photo-1575361204480-aadea25e6e68?auto=format&fit=crop&w=800&q=80"
    const val URL_SOCCER =
        "https://images.unsplash.com/photo-1574629810360-7efbbe195018?auto=format&fit=crop&w=800&q=80"
    const val URL_BADMINTON =
        "https://images.unsplash.com/photo-1626224583764-f87db24ac4ea?auto=format&fit=crop&w=800&q=80"
    const val URL_CYCLING =
        "https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=800&q=80"
    const val URL_GYM =
        "https://images.unsplash.com/photo-1534438327276-14e5300c3a48?auto=format&fit=crop&w=800&q=80"
    const val URL_SWIMMING =
        "https://images.unsplash.com/photo-1530549387789-4c1017266635?auto=format&fit=crop&w=800&q=80"
    const val URL_YOGA =
        "https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?auto=format&fit=crop&w=800&q=80"
    const val URL_TENNIS_PADEL =
        "https://images.unsplash.com/photo-1554068865-24cecd4e34b8?auto=format&fit=crop&w=800&q=80"
    const val URL_BASKETBALL =
        "https://images.unsplash.com/photo-1546519638-68e109498ffc?auto=format&fit=crop&w=800&q=80"
    const val URL_GENERAL_SPORT =
        "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?auto=format&fit=crop&w=800&q=80"

    /**
     * Mengembalikan [customUrl] yang sudah dibersihkan jika diisi Admin dengan skema HTTP(S),
     * atau secara otomatis memilihkan foto olahraga paling relevan berdasarkan nama & kategori.
     */
    fun resolveSportImageUrl(
        sportName: String,
        category: String = "",
        customUrl: String = ""
    ): String {
        val trimmedCustom = customUrl.trim()
        if (trimmedCustom.startsWith("https://", ignoreCase = true) ||
            trimmedCustom.startsWith("http://", ignoreCase = true)
        ) {
            return trimmedCustom
        }

        val nameKey = sportName.lowercase(indonesiaLocale)
        val combinedKey = "$nameKey ${category.lowercase(indonesiaLocale)}"

        // Prioritaskan pencocokan spesifik pada nama olahraga terlebih dahulu
        return when {
            "futsal" in nameKey -> URL_FUTSAL
            "mini soccer" in nameKey || "sepak bola" in nameKey || "soccer" in nameKey || "football" in nameKey -> URL_SOCCER
            "badminton" in nameKey || "bulutangkis" in nameKey || "bulu tangkis" in nameKey -> URL_BADMINTON
            "padel" in nameKey || "tenis" in nameKey || "tennis" in nameKey -> URL_TENNIS_PADEL
            "basket" in nameKey -> URL_BASKETBALL
            "renang" in nameKey || "swim" in nameKey -> URL_SWIMMING
            "sepeda" in nameKey || "cycl" in nameKey || "bike" in nameKey || "gowes" in nameKey -> URL_CYCLING
            "yoga" in nameKey || "pilates" in nameKey || "stretch" in nameKey || "peregangan" in nameKey -> URL_YOGA
            "gym" in nameKey || "fitness" in nameKey || "beban" in nameKey || "angkat" in nameKey || "weight" in nameKey -> URL_GYM
            "jalan" in nameKey || "walk" in nameKey || "hiking" in nameKey -> URL_WALKING
            "lari" in nameKey || "jog" in nameKey || "run" in nameKey || "sprint" in nameKey || "maraton" in nameKey -> URL_RUNNING
            // Fallback berbasis kategori jika nama olahraga kustom
            "renang" in combinedKey || "air" in combinedKey -> URL_SWIMMING
            "raket" in combinedKey -> URL_BADMINTON
            "tim" in combinedKey || "bola" in combinedKey -> URL_SOCCER
            "fleksibilitas" in combinedKey || "mobilitas" in combinedKey -> URL_YOGA
            "kekuatan" in combinedKey || "otot" in combinedKey -> URL_GYM
            "kardio" in combinedKey -> URL_RUNNING
            else -> URL_GENERAL_SPORT
        }
    }

    /**
     * Memilih palet gradien sporty berbasis kategori olahraga untuk placeholder/error state.
     */
    fun resolveVisualTone(
        sportName: String,
        category: String = ""
    ): SportVisualTone {
        val key = "${sportName.lowercase(indonesiaLocale)} ${category.lowercase(indonesiaLocale)}"
        return when {
            "lari" in key || "jog" in key || "run" in key || "kardio" in key -> SportVisualTone.TEAL
            "futsal" in key || "soccer" in key || "bola" in key || "jalan" in key -> SportVisualTone.POSITIVE
            "badminton" in key || "padel" in key || "tenis" in key || "renang" in key -> SportVisualTone.INFO
            "basket" in key || "sepeda" in key -> SportVisualTone.WARNING
            "yoga" in key || "pilates" in key || "stretch" in key || "fleksibilitas" in key -> SportVisualTone.SLEEP
            "gym" in key || "fitness" in key || "beban" in key || "kekuatan" in key -> SportVisualTone.ROSE
            else -> SportVisualTone.TEAL
        }
    }
}

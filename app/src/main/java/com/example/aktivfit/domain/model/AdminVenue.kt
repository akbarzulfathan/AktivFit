package com.example.aktivfit.domain.model

/**
 * Model domain lapangan olahraga nyata yang disimpan pada koleksi Firestore `venues`
 * dan dikelola melalui Panel Admin (Kelola Lapangan).
 */
data class AdminVenue(
    val id: String = "",
    val name: String = "",
    val category: VenueCategory = VenueCategory.FUTSAL,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String = "",
    val sportType: String = "",
    val isOpenHint: String = "",
    val createdAt: Long = 0L
)

/**
 * Helper parsing koordinat tempel cepat format `lat, lng` (mis. salinan langsung dari Google Maps)
 * serta pemetaan nama enum [VenueCategory] dari Firestore secara aman.
 */
object VenueCoordinateParser {

    /**
     * Mem-parsing string koordinat berformat `"lat, lng"`, `"(-6.2088, 106.8456)"`,
     * atau dipisahkan spasi/titik koma jika tepat terdiri atas dua angka valid.
     * Mengembalikan pasangan `(latitude, longitude)` jika valid, atau `null` jika tidak valid.
     */
    fun parseLatLng(raw: String): Pair<Double, Double>? {
        val cleaned = raw
            .trim()
            .removePrefix("(")
            .removeSuffix(")")
            .trim()
        if (cleaned.isEmpty()) return null

        val parts = when {
            ',' in cleaned -> cleaned.split(',')
            ';' in cleaned -> cleaned.split(';')
            else -> cleaned.split(Regex("\\s+"))
        }.map { it.trim() }.filter { it.isNotEmpty() }

        if (parts.size != 2) return null

        val lat = parts[0].toDoubleOrNull() ?: return null
        val lon = parts[1].toDoubleOrNull() ?: return null

        if (!lat.isFinite() || !lon.isFinite()) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

        return lat to lon
    }

    /**
     * Mengonversi string kategori yang tersimpan di Firestore (nama enum [VenueCategory])
     * menjadi [VenueCategory] non-ALL secara aman.
     */
    fun parseStoredCategory(raw: String?): VenueCategory {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return VenueCategory.FUTSAL

        VenueCategory.entries
            .firstOrNull { it != VenueCategory.ALL && it.name.equals(trimmed, ignoreCase = true) }
            ?.let { return it }

        VenueCategory.entries
            .firstOrNull {
                it != VenueCategory.ALL &&
                    (it.displayName.equals(trimmed, ignoreCase = true) ||
                        it.shortLabel.equals(trimmed, ignoreCase = true))
            }
            ?.let { return it }

        return VenueCategory.FUTSAL
    }
}

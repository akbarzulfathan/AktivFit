package com.example.aktivfit.domain.model

/**
 * Kategori fasilitas & lapangan olahraga pada fitur Eksplorasi Lapangan Terdekat.
 */
enum class VenueCategory(
    val displayName: String,
    val shortLabel: String
) {
    ALL(
        displayName = "Semua",
        shortLabel = "Semua"
    ),
    FUTSAL(
        displayName = "Futsal",
        shortLabel = "Futsal"
    ),
    SOCCER_MINI(
        displayName = "Bola & Mini Soccer",
        shortLabel = "Bola"
    ),
    BADMINTON_GOR(
        displayName = "Badminton & GOR",
        shortLabel = "Badminton"
    ),
    GYM_FITNESS(
        displayName = "Gym & Fitness",
        shortLabel = "Gym"
    ),
    RUNNING_PARK(
        displayName = "Lari & Taman",
        shortLabel = "Lari & Taman"
    ),
    TENNIS_PADEL(
        displayName = "Tenis & Padel",
        shortLabel = "Tenis & Padel"
    )
}

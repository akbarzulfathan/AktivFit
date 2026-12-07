package com.example.aktivfit.data.remote

import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.VenueCoordinateParser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Kontrak sumber data lapangan nyata dari koleksi Cloud Firestore `venues`.
 */
interface FirestoreVenueDataSource {
    suspend fun fetchAllVenues(): List<AdminVenue>
}

/**
 * Implementasi produksi [FirestoreVenueDataSource] yang membaca dokumen koleksi `venues`
 * dari Cloud Firestore.
 */
class FirebaseFirestoreVenueDataSource(
    private val firestore: FirebaseFirestore
) : FirestoreVenueDataSource {

    override suspend fun fetchAllVenues(): List<AdminVenue> {
        val snapshot = firestore.collection(COLLECTION_VENUES).get().await()
        return snapshot.documents.mapNotNull { doc -> doc.toAdminVenueOrNull() }
    }

    private fun DocumentSnapshot.toAdminVenueOrNull(): AdminVenue? {
        val lat = getDouble("latitude") ?: return null
        val lon = getDouble("longitude") ?: return null
        if (!lat.isFinite() || !lon.isFinite()) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

        val name = getString("name")?.trim().orEmpty()
        if (name.isBlank()) return null

        val category = VenueCoordinateParser.parseStoredCategory(getString("category"))
        val sportType = getString("sportType")?.trim().orEmpty().ifBlank { category.displayName }

        return AdminVenue(
            id = getString("id")?.ifBlank { id } ?: id,
            name = name,
            category = category,
            latitude = lat,
            longitude = lon,
            address = getString("address")?.trim().orEmpty(),
            sportType = sportType,
            isOpenHint = getString("isOpenHint")?.trim().orEmpty(),
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    companion object {
        const val COLLECTION_VENUES = "venues"
    }
}

package com.example.aktivfit.data.repository

import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueCoordinateParser
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.domain.repository.AdminRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi [AdminRepository] menggunakan Cloud Firestore untuk operasi CRUD real-time
 * pada koleksi `sports`, `warmups`, `shop_products`, dan `venues`.
 */
@Singleton
class FirestoreAdminRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : AdminRepository {

    override fun observeSports(): Flow<List<SportItem>> = callbackFlow {
        val registration = firestore.collection(COLLECTION_SPORTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.map { it.toSportItem() }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveSport(item: SportItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val collection = firestore.collection(COLLECTION_SPORTS)
            val docRef = if (item.id.isBlank()) collection.document() else collection.document(item.id)
            val timestamp = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis()
            val payload = mapOf(
                "id" to docRef.id,
                "name" to item.name.trim(),
                "category" to item.category.trim(),
                "caloriesPerMinute" to item.caloriesPerMinute,
                "description" to item.description.trim(),
                "isOutdoor" to item.isOutdoor,
                "imageUrl" to item.imageUrl.trim(),
                "createdAt" to timestamp
            )
            docRef.set(payload).await()
            Unit
        }
    }

    override suspend fun deleteSport(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            firestore.collection(COLLECTION_SPORTS).document(id).delete().await()
            Unit
        }
    }

    override fun observeWarmUps(): Flow<List<WarmUpItem>> = callbackFlow {
        val registration = firestore.collection(COLLECTION_WARMUPS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.map { it.toWarmUpItem() }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveWarmUp(item: WarmUpItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val collection = firestore.collection(COLLECTION_WARMUPS)
            val docRef = if (item.id.isBlank()) collection.document() else collection.document(item.id)
            val timestamp = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis()
            val payload = mapOf(
                "id" to docRef.id,
                "title" to item.title.trim(),
                "sportCategory" to item.sportCategory.trim(),
                "durationSeconds" to item.durationSeconds,
                "difficulty" to item.difficulty.trim(),
                "instructions" to item.instructions.trim(),
                "videoUrl" to item.videoUrl.trim(),
                "createdAt" to timestamp
            )
            docRef.set(payload).await()
            Unit
        }
    }

    override suspend fun deleteWarmUp(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            firestore.collection(COLLECTION_WARMUPS).document(id).delete().await()
            Unit
        }
    }

    override fun observeShopProducts(): Flow<List<ShopProduct>> = callbackFlow {
        val registration = firestore.collection(COLLECTION_SHOP_PRODUCTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.map { it.toShopProduct() }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveShopProduct(item: ShopProduct): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val collection = firestore.collection(COLLECTION_SHOP_PRODUCTS)
                val docRef = if (item.id.isBlank()) {
                    collection.document()
                } else {
                    collection.document(item.id)
                }
                val timestamp = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis()
                val payload = mapOf(
                    "id" to docRef.id,
                    "name" to item.name.trim(),
                    "category" to item.category.trim(),
                    "price" to item.price,
                    "imageUrl" to item.imageUrl.trim(),
                    "storeName" to item.storeName.trim(),
                    "affiliateUrl" to item.affiliateUrl.trim(),
                    "description" to item.description.trim(),
                    "createdAt" to timestamp
                )
                docRef.set(payload).await()
                Unit
            }
        }

    override suspend fun deleteShopProduct(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            firestore.collection(COLLECTION_SHOP_PRODUCTS).document(id).delete().await()
            Unit
        }
    }

    override fun observeVenues(): Flow<List<AdminVenue>> = callbackFlow {
        val registration = firestore.collection(COLLECTION_VENUES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.mapNotNull { it.toAdminVenueOrNull() }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveVenue(item: AdminVenue): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val collection = firestore.collection(COLLECTION_VENUES)
            val docRef = if (item.id.isBlank()) collection.document() else collection.document(item.id)
            val timestamp = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis()
            val safeCategory = if (item.category == VenueCategory.ALL) {
                VenueCategory.FUTSAL
            } else {
                item.category
            }
            val payload = mapOf(
                "id" to docRef.id,
                "name" to item.name.trim(),
                "category" to safeCategory.name,
                "latitude" to item.latitude,
                "longitude" to item.longitude,
                "address" to item.address.trim(),
                "sportType" to item.sportType.trim().ifBlank { safeCategory.displayName },
                "isOpenHint" to item.isOpenHint.trim().ifBlank { "Jam operasional mengikuti lokasi" },
                "createdAt" to timestamp
            )
            docRef.set(payload).await()
            Unit
        }
    }

    override suspend fun deleteVenue(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            firestore.collection(COLLECTION_VENUES).document(id).delete().await()
            Unit
        }
    }

    private fun DocumentSnapshot.toSportItem(): SportItem = SportItem(
        id = getString("id")?.ifBlank { id } ?: id,
        name = getString("name").orEmpty(),
        category = getString("category").orEmpty(),
        caloriesPerMinute = getLong("caloriesPerMinute")?.toInt() ?: 6,
        description = getString("description").orEmpty(),
        isOutdoor = getBoolean("isOutdoor") ?: true,
        imageUrl = getString("imageUrl").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L
    )

    private fun DocumentSnapshot.toWarmUpItem(): WarmUpItem = WarmUpItem(
        id = getString("id")?.ifBlank { id } ?: id,
        title = getString("title").orEmpty(),
        sportCategory = getString("sportCategory").orEmpty(),
        durationSeconds = getLong("durationSeconds")?.toInt() ?: 60,
        difficulty = getString("difficulty")?.ifBlank { "Pemula" } ?: "Pemula",
        instructions = getString("instructions").orEmpty(),
        videoUrl = getString("videoUrl").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L
    )

    private fun DocumentSnapshot.toShopProduct(): ShopProduct = ShopProduct(
        id = getString("id")?.ifBlank { id } ?: id,
        name = getString("name").orEmpty(),
        category = getString("category").orEmpty(),
        price = getLong("price") ?: 0L,
        imageUrl = getString("imageUrl").orEmpty(),
        storeName = getString("storeName").orEmpty(),
        affiliateUrl = getString("affiliateUrl").orEmpty(),
        description = getString("description").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L
    )

    private fun DocumentSnapshot.toAdminVenueOrNull(): AdminVenue? {
        val lat = getDouble("latitude") ?: return null
        val lon = getDouble("longitude") ?: return null
        val category = VenueCoordinateParser.parseStoredCategory(getString("category"))
        return AdminVenue(
            id = getString("id")?.ifBlank { id } ?: id,
            name = getString("name").orEmpty(),
            category = category,
            latitude = lat,
            longitude = lon,
            address = getString("address").orEmpty(),
            sportType = getString("sportType")?.ifBlank { category.displayName }
                ?: category.displayName,
            isOpenHint = getString("isOpenHint").orEmpty(),
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    private companion object {
        const val COLLECTION_SPORTS = "sports"
        const val COLLECTION_WARMUPS = "warmups"
        const val COLLECTION_SHOP_PRODUCTS = "shop_products"
        const val COLLECTION_VENUES = "venues"
    }
}

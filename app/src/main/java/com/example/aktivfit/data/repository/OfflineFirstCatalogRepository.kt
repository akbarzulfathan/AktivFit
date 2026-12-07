package com.example.aktivfit.data.repository

import com.example.aktivfit.data.local.DefaultCatalogData
import com.example.aktivfit.data.local.db.dao.CoachingProgressDao
import com.example.aktivfit.data.local.db.dao.ShopProductDao
import com.example.aktivfit.data.local.db.dao.SportDao
import com.example.aktivfit.data.local.db.dao.WarmUpDao
import com.example.aktivfit.data.local.db.entity.CoachingProgressEntity
import com.example.aktivfit.data.local.db.entity.toDomain
import com.example.aktivfit.data.local.db.entity.toEntity
import com.example.aktivfit.domain.model.CoachingProgram
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.domain.repository.CatalogRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi [CatalogRepository] berbasis pola offline-first:
 * - Room Database bertindak sebagai sumber data lokal utama (Single Source of Truth) agar seluruh
 *   katalog tetap dapat dibuka saat offline.
 * - Cloud Firestore diamati secara real-time untuk menyinkronkan setiap penambahan, perubahan,
 *   atau penghapusan dari Admin ke Room secara transaksional tanpa menyebabkan kedipan UI.
 * - Jika koleksi Firestore masih kosong (cache Room kosong), repository otomatis menyajikan
 *   [DefaultCatalogData] berbahasa Indonesia sebagai fallback rapi.
 */
@Singleton
class OfflineFirstCatalogRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val sportDao: SportDao,
    private val warmUpDao: WarmUpDao,
    private val shopProductDao: ShopProductDao,
    private val coachingProgressDao: CoachingProgressDao
) : CatalogRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sportsSyncStarted = AtomicBoolean(false)
    private val warmUpsSyncStarted = AtomicBoolean(false)
    private val shopSyncStarted = AtomicBoolean(false)

    override fun observeSports(): Flow<List<SportItem>> {
        return sportDao.observeAll()
            .onStart { ensureSportsSync() }
            .map { entities ->
                if (entities.isEmpty()) {
                    DefaultCatalogData.sports
                } else {
                    entities.map { it.toDomain() }
                }
            }
            .distinctUntilChanged()
    }

    override fun observeWarmUps(): Flow<List<WarmUpItem>> {
        return warmUpDao.observeAll()
            .onStart { ensureWarmUpsSync() }
            .map { entities ->
                if (entities.isEmpty()) {
                    DefaultCatalogData.warmUps
                } else {
                    entities.map { it.toDomain() }
                }
            }
            .distinctUntilChanged()
    }

    override fun observeShopProducts(): Flow<List<ShopProduct>> {
        return shopProductDao.observeAll()
            .onStart { ensureShopProductsSync() }
            .map { entities ->
                if (entities.isEmpty()) {
                    DefaultCatalogData.shopProducts
                } else {
                    entities.map { it.toDomain() }
                }
            }
            .distinctUntilChanged()
    }

    override fun observeCoachingPrograms(): Flow<List<CoachingProgram>> {
        return coachingProgressDao.observeAll()
            .map { progressEntries ->
                val completedSessionIds = progressEntries
                    .filter { it.isCompleted }
                    .map { it.sessionId }
                    .toSet()

                DefaultCatalogData.coachingPrograms.map { program ->
                    program.copy(
                        sessions = program.sessions.map { session ->
                            session.copy(isCompleted = session.id in completedSessionIds)
                        }
                    )
                }
            }
            .distinctUntilChanged()
    }

    override suspend fun toggleCoachingSession(
        programId: String,
        sessionId: String,
        isCompleted: Boolean
    ) = withContext(Dispatchers.IO) {
        if (isCompleted) {
            coachingProgressDao.upsert(
                CoachingProgressEntity(
                    sessionId = sessionId,
                    programId = programId,
                    isCompleted = true,
                    completedAt = System.currentTimeMillis()
                )
            )
        } else {
            coachingProgressDao.deleteBySessionId(sessionId)
        }
    }

    override suspend fun resetCoachingProgram(programId: String) = withContext(Dispatchers.IO) {
        coachingProgressDao.deleteByProgramId(programId)
    }

    private fun ensureSportsSync() {
        if (!sportsSyncStarted.compareAndSet(false, true)) return
        runCatching {
            firestore.collection(COLLECTION_SPORTS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val items = snapshot.documents
                        .map { it.toSportItem() }
                        .filter { it.name.isNotBlank() }
                        .sortedByDescending { it.createdAt }

                    // Hindari menghapus cache Room jika snapshot kosong berasal dari cache lokal saat offline
                    if (!snapshot.metadata.isFromCache || items.isNotEmpty()) {
                        syncScope.launch {
                            runCatching {
                                sportDao.replaceAll(items.map { it.toEntity() })
                            }
                        }
                    }
                }
        }.onFailure {
            sportsSyncStarted.set(false)
        }
    }

    private fun ensureWarmUpsSync() {
        if (!warmUpsSyncStarted.compareAndSet(false, true)) return
        runCatching {
            firestore.collection(COLLECTION_WARMUPS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val items = snapshot.documents
                        .map { it.toWarmUpItem() }
                        .filter { it.title.isNotBlank() }
                        .sortedByDescending { it.createdAt }

                    if (!snapshot.metadata.isFromCache || items.isNotEmpty()) {
                        syncScope.launch {
                            runCatching {
                                warmUpDao.replaceAll(items.map { it.toEntity() })
                            }
                        }
                    }
                }
        }.onFailure {
            warmUpsSyncStarted.set(false)
        }
    }

    private fun ensureShopProductsSync() {
        if (!shopSyncStarted.compareAndSet(false, true)) return
        runCatching {
            firestore.collection(COLLECTION_SHOP_PRODUCTS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val items = snapshot.documents
                        .map { it.toShopProduct() }
                        .filter { it.name.isNotBlank() }
                        .sortedByDescending { it.createdAt }

                    if (!snapshot.metadata.isFromCache || items.isNotEmpty()) {
                        syncScope.launch {
                            runCatching {
                                shopProductDao.replaceAll(items.map { it.toEntity() })
                            }
                        }
                    }
                }
        }.onFailure {
            shopSyncStarted.set(false)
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

    private companion object {
        const val COLLECTION_SPORTS = "sports"
        const val COLLECTION_WARMUPS = "warmups"
        const val COLLECTION_SHOP_PRODUCTS = "shop_products"
    }
}

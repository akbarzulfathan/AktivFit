package com.example.aktivfit.data.repository

import com.example.aktivfit.data.local.db.dao.WorkoutDao
import com.example.aktivfit.data.local.db.entity.toDomain
import com.example.aktivfit.data.local.db.entity.toEntity
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.WorkoutSession
import com.example.aktivfit.domain.model.WorkoutSource
import com.example.aktivfit.domain.repository.WorkoutRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi [WorkoutRepository] offline-first:
 * - Room (`workouts`) adalah sumber kebenaran lokal sehingga penyimpanan langsung berhasil
 *   meskipun perangkat sedang offline.
 * - Setiap sesi latihan baru segera disinkronkan ke koleksi Firestore `workouts` dengan field
 *   `userId` dari pengguna aktif.
 * - Query Firestore hanya menggunakan `.whereEqualTo("userId", uid)` tanpa `.orderBy(...)` agar
 *   tidak memicu kebutuhan composite index; pengurutan terbaru dilakukan di Room [WorkoutDao].
 */
@Singleton
class OfflineFirstWorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
    private val gson: Gson
) : WorkoutRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncLock = Any()
    private val routeListType = object : TypeToken<List<RoutePoint>>() {}.type

    private var activeSyncedUserId: String? = null
    private var snapshotRegistration: ListenerRegistration? = null

    override fun observeWorkouts(): Flow<List<WorkoutSession>> {
        val currentUid = firebaseAuth.currentUser?.uid.orEmpty()
        val sourceFlow = if (currentUid.isNotBlank()) {
            workoutDao.observeWorkoutsByUser(currentUid)
                .onStart { ensureRemoteSync(currentUid) }
        } else {
            workoutDao.observeAllWorkouts()
        }

        return sourceFlow
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()
    }

    override suspend fun saveWorkout(session: WorkoutSession): Result<WorkoutSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val now = System.currentTimeMillis()
                val resolvedId = session.id.ifBlank { UUID.randomUUID().toString() }
                val resolvedUserId = firebaseAuth.currentUser?.uid
                    ?.takeIf { it.isNotBlank() }
                    ?: session.userId
                val resolvedStartedAt = if (session.startedAt > 0L) session.startedAt else now
                val resolvedFinishedAt = if (session.finishedAt > 0L) session.finishedAt else now

                val localSession = session.copy(
                    id = resolvedId,
                    userId = resolvedUserId,
                    startedAt = resolvedStartedAt,
                    finishedAt = resolvedFinishedAt,
                    isSyncedToCloud = false
                )

                // Simpan instan ke Room terlebih dahulu (offline-first)
                workoutDao.upsert(localSession.toEntity())

                // Sinkronisasi ke Firestore bila userId tersedia; gagal jaringan tidak membatalkan simpan lokal
                val synced = if (resolvedUserId.isNotBlank()) {
                    runCatching {
                        uploadWorkoutToFirestore(localSession)
                        workoutDao.markSynced(localSession.id)
                        true
                    }.getOrDefault(false)
                } else {
                    false
                }

                localSession.copy(isSyncedToCloud = synced)
            }
        }

    override suspend fun deleteWorkout(workoutId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                workoutDao.deleteById(workoutId)
                if (firebaseAuth.currentUser != null) {
                    runCatching {
                        firestore.collection(COLLECTION_WORKOUTS)
                            .document(workoutId)
                            .delete()
                            .await()
                    }
                }
                Unit
            }
        }

    override suspend fun syncPendingWorkouts(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = firebaseAuth.currentUser?.uid.orEmpty()
            if (uid.isBlank()) return@runCatching 0

            val pending = workoutDao.getUnsyncedWorkouts(uid)
            var syncedCount = 0
            for (entity in pending) {
                val session = entity.toDomain()
                val ok = runCatching {
                    uploadWorkoutToFirestore(session)
                    workoutDao.markSynced(session.id)
                    true
                }.getOrDefault(false)
                if (ok) syncedCount++
            }
            syncedCount
        }
    }

    private fun ensureRemoteSync(uid: String) {
        synchronized(syncLock) {
            if (activeSyncedUserId == uid && snapshotRegistration != null) return
            snapshotRegistration?.remove()
            activeSyncedUserId = uid

            snapshotRegistration = runCatching {
                firestore.collection(COLLECTION_WORKOUTS)
                    .whereEqualTo("userId", uid)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null || snapshot == null) return@addSnapshotListener
                        val remoteSessions = snapshot.documents
                            .mapNotNull { it.toWorkoutSession() }
                            .filter { it.id.isNotBlank() && it.sportName.isNotBlank() }

                        if (remoteSessions.isNotEmpty()) {
                            syncScope.launch {
                                runCatching {
                                    val unsyncedLocalIds = workoutDao.getUnsyncedWorkoutIds(uid).toSet()
                                    val toUpsert = remoteSessions
                                        .filterNot { it.id in unsyncedLocalIds }
                                        .map { it.copy(isSyncedToCloud = true).toEntity() }
                                    if (toUpsert.isNotEmpty()) {
                                        workoutDao.upsertAll(toUpsert)
                                    }
                                }
                            }
                        }
                    }
            }.getOrNull()
        }

        syncScope.launch {
            syncPendingWorkouts()
        }
    }

    private suspend fun uploadWorkoutToFirestore(session: WorkoutSession) {
        val routePointsPayload = session.routePoints.map { point ->
            mapOf(
                "latitude" to point.latitude,
                "longitude" to point.longitude,
                "timestamp" to point.timestamp
            )
        }
        val payload = hashMapOf<String, Any?>(
            "id" to session.id,
            "userId" to session.userId,
            "sportName" to session.sportName,
            "isOutdoor" to session.isOutdoor,
            "durationSeconds" to session.durationSeconds,
            "distanceMeters" to session.distanceMeters,
            "avgPaceSecPerKm" to session.avgPaceSecPerKm,
            "caloriesBurned" to session.caloriesBurned,
            "avgHeartRate" to session.avgHeartRate,
            "routePoints" to routePointsPayload,
            "source" to session.source.name,
            "startedAt" to session.startedAt,
            "finishedAt" to session.finishedAt
        )
        firestore.collection(COLLECTION_WORKOUTS)
            .document(session.id)
            .set(payload)
            .await()
    }

    private fun DocumentSnapshot.toWorkoutSession(): WorkoutSession? {
        val docId = getString("id")?.ifBlank { id } ?: id
        val sportName = getString("sportName").orEmpty()
        if (sportName.isBlank()) return null

        return WorkoutSession(
            id = docId,
            userId = getString("userId").orEmpty(),
            sportName = sportName,
            isOutdoor = getBoolean("isOutdoor") ?: true,
            durationSeconds = getLong("durationSeconds") ?: 0L,
            distanceMeters = getDouble("distanceMeters") ?: 0.0,
            avgPaceSecPerKm = getLong("avgPaceSecPerKm")?.toInt() ?: 0,
            caloriesBurned = getLong("caloriesBurned")?.toInt() ?: 0,
            avgHeartRate = getLong("avgHeartRate")?.toInt(),
            routePoints = parseRoutePoints(get("routePoints")),
            source = WorkoutSource.fromName(getString("source")),
            startedAt = getLong("startedAt") ?: 0L,
            finishedAt = getLong("finishedAt") ?: 0L,
            isSyncedToCloud = true
        )
    }

    private fun parseRoutePoints(raw: Any?): List<RoutePoint> {
        return when (raw) {
            is List<*> -> raw.mapNotNull { entry ->
                val map = entry as? Map<*, *> ?: return@mapNotNull null
                val lat = (map["latitude"] as? Number)?.toDouble() ?: return@mapNotNull null
                val lng = (map["longitude"] as? Number)?.toDouble() ?: return@mapNotNull null
                val ts = (map["timestamp"] as? Number)?.toLong() ?: 0L
                RoutePoint(latitude = lat, longitude = lng, timestamp = ts)
            }

            is String -> runCatching {
                gson.fromJson<List<RoutePoint>>(raw, routeListType).orEmpty()
            }.getOrDefault(emptyList())

            else -> emptyList()
        }
    }

    private companion object {
        const val COLLECTION_WORKOUTS = "workouts"
    }
}

package com.example.aktivfit.data.step

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.aktivfit.domain.repository.StepCounterRepository
import com.example.aktivfit.domain.step.DailyStepCalculator
import com.example.aktivfit.domain.step.DailyStepSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/**
 * Implementasi [StepCounterRepository] menggunakan `Sensor.TYPE_STEP_COUNTER` dan DataStore
 * Preferences untuk menyimpan snapshot harian (`dateKey`, `accumulatedSteps`, `lastSensorRawValue`).
 *
 * Listener sensor hanya didaftarkan selama [observeTodaySteps] dikoleksi (`callbackFlow` +
 * `awaitClose`) agar hemat baterai dan seluruh pembaruan DataStore diserialisasi dengan [Mutex].
 */
@Singleton
class DeviceStepCounterRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>
) : StepCounterRepository {

    private val sensorManager: SensorManager? by lazy {
        runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
    }

    private val stepCounterSensor: Sensor?
        get() = runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        }.getOrNull()

    private val persistMutex = Mutex()

    override fun isSensorAvailable(): Boolean {
        return stepCounterSensor != null
    }

    override fun observeTodaySteps(): Flow<Int> = callbackFlow {
        val todayKey = DailyStepCalculator.todayDateKey()
        val initialSnapshot = withContext(Dispatchers.IO) {
            readSnapshotFromDataStore()
        }
        val initialSteps = DailyStepCalculator.resolveDisplayedSteps(
            snapshot = initialSnapshot,
            currentDateKey = todayKey
        )
        // Segera kirim nilai langkah tersimpan hari ini (atau 0 saat berganti hari)
        // sebelum menunggu event onSensorChanged pertama agar UI tidak menampilkan 0 saat diam.
        trySend(initialSteps)

        val manager = sensorManager
        val sensor = stepCounterSensor
        if (manager == null || sensor == null) {
            awaitClose { }
            return@callbackFlow
        }

        val rawSensorChannel = Channel<Long>(capacity = Channel.CONFLATED)
        val processorJob = launch(Dispatchers.IO) {
            for (rawValue in rawSensorChannel) {
                val updatedSteps = persistMutex.withLock {
                    val currentDateKey = DailyStepCalculator.todayDateKey()
                    val currentSnapshot = readSnapshotFromDataStore()
                    val nextSnapshot = DailyStepCalculator.computeNextSnapshot(
                        previous = currentSnapshot,
                        currentDateKey = currentDateKey,
                        currentSensorRaw = rawValue
                    )
                    writeSnapshotToDataStore(nextSnapshot)
                    nextSnapshot.accumulatedSteps
                }
                trySend(updatedSteps)
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
                val rawFloat = event.values.firstOrNull() ?: return
                if (!rawFloat.isFinite() || rawFloat < 0f) return
                rawSensorChannel.trySend(rawFloat.roundToLong())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            manager.registerListener(
                listener,
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
        }.getOrDefault(false)

        if (!registered) {
            rawSensorChannel.close()
            processorJob.cancel()
        }

        awaitClose {
            rawSensorChannel.close()
            processorJob.cancel()
            runCatching {
                manager.unregisterListener(listener)
            }
        }
    }.distinctUntilChanged()

    private suspend fun readSnapshotFromDataStore(): DailyStepSnapshot? {
        val preferences = dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .first()

        val dateKey = preferences[KEY_STEP_DATE] ?: return null
        val accumulated = preferences[KEY_STEP_ACCUMULATED] ?: 0
        val lastRaw = preferences[KEY_STEP_LAST_RAW]
        return DailyStepSnapshot(
            dateKey = dateKey,
            accumulatedSteps = accumulated,
            lastSensorRawValue = lastRaw
        )
    }

    private suspend fun writeSnapshotToDataStore(snapshot: DailyStepSnapshot) {
        runCatching {
            dataStore.edit { preferences ->
                preferences[KEY_STEP_DATE] = snapshot.dateKey
                preferences[KEY_STEP_ACCUMULATED] = snapshot.accumulatedSteps
                val rawValue = snapshot.lastSensorRawValue
                if (rawValue != null) {
                    preferences[KEY_STEP_LAST_RAW] = rawValue
                } else {
                    preferences.remove(KEY_STEP_LAST_RAW)
                }
            }
        }
    }

    private companion object {
        val KEY_STEP_DATE = stringPreferencesKey("daily_step_date_key")
        val KEY_STEP_ACCUMULATED = intPreferencesKey("daily_step_accumulated")
        val KEY_STEP_LAST_RAW = longPreferencesKey("daily_step_last_sensor_raw")
    }
}

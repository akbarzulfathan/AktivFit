package com.example.aktivfit

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration
import java.io.File

@HiltAndroidApp
class AktivFitApp : Application() {

    override fun onCreate() {
        super.onCreate()
        initOsmdroidConfiguration()
    }

    private fun initOsmdroidConfiguration() {
        val osmdroidBasePath = File(cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTileCache = File(osmdroidBasePath, "tiles").apply { mkdirs() }
        val osmdroidPrefs = getSharedPreferences(OSMDROID_PREFS_NAME, MODE_PRIVATE)

        Configuration.getInstance().apply {
            // Muat preferensi terlebih dahulu agar tidak menimpa userAgentValue & cache path setelahnya
            load(this@AktivFitApp, osmdroidPrefs)
            userAgentValue = OSMDROID_USER_AGENT
            this.osmdroidBasePath = osmdroidBasePath
            this.osmdroidTileCache = osmdroidTileCache
        }
    }

    private companion object {
        const val OSMDROID_PREFS_NAME = "osmdroid"
        const val OSMDROID_USER_AGENT = "AktivFitSportTracker/1.0"
    }
}

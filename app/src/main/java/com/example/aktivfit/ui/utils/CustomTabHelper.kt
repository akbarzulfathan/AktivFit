package com.example.aktivfit.ui.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.ColorInt
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Utilitas pembuka tautan toko / afiliasi menggunakan Chrome Custom Tabs
 * dengan validasi skema URL (`http`/`https`), warna toolbar sesuai tema AktivFit,
 * dan fallback aman ke [Intent.ACTION_VIEW].
 */
object CustomTabHelper {

    fun isValidWebUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        val host = uri.host
        return (scheme == "http" || scheme == "https") && !host.isNullOrBlank()
    }

    /**
     * Membuka [url] melalui Chrome Custom Tabs. Mengembalikan `true` jika berhasil dibuka,
     * atau `false` jika URL tidak valid / tidak ada browser penangan yang tersedia.
     */
    fun openUrl(
        context: Context,
        url: String,
        @ColorInt toolbarColor: Int,
        isDarkTheme: Boolean = false
    ): Boolean {
        val trimmed = url.trim()
        if (!isValidWebUrl(trimmed)) return false
        val uri = Uri.parse(trimmed)

        val openedWithCustomTab = runCatching {
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setColorScheme(
                    if (isDarkTheme) {
                        CustomTabsIntent.COLOR_SCHEME_DARK
                    } else {
                        CustomTabsIntent.COLOR_SCHEME_LIGHT
                    }
                )
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build()

            if (context !is Activity) {
                customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            customTabsIntent.launchUrl(context, uri)
        }.isSuccess

        if (openedWithCustomTab) return true

        // Fallback aman ke browser standar perangkat
        return runCatching {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(fallbackIntent)
        }.isSuccess
    }
}

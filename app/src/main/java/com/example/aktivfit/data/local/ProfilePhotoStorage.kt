package com.example.aktivfit.data.local

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Menyimpan salinan foto profil terpilih ke internal storage aplikasi agar foto
 * tetap dapat dimuat secara offline dan aman meskipun Firebase Storage belum aktif.
 */
@Singleton
class ProfilePhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun saveProfilePhoto(uid: String, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeUid = uid.ifBlank { "user" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val directory = File(context.filesDir, PROFILE_PHOTOS_DIR).apply {
                    if (!exists()) mkdirs()
                }

                // Hapus salinan avatar lama milik pengguna yang sama agar penyimpanan tetap bersih.
                directory.listFiles { file ->
                    file.isFile && file.name.startsWith("avatar_${safeUid}_")
                }?.forEach { oldFile ->
                    runCatching { oldFile.delete() }
                }

                val targetFile = File(directory, "avatar_${safeUid}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IOException("Tidak dapat membaca file gambar yang dipilih.")

                Uri.fromFile(targetFile).toString()
            }
        }

    private companion object {
        const val PROFILE_PHOTOS_DIR = "profile_photos"
    }
}

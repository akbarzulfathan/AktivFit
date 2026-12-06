package com.example.aktivfit.data.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Mesin pengenal teks on-device berbasis Google ML Kit Text Recognition.
 * Menggunakan [InputImage.fromFilePath] agar orientasi EXIF foto kamera maupun galeri
 * otomatis disesuaikan sebelum diproses.
 */
@Singleton
class MlKitOcrProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromFile(file: File): Result<String> {
        return recognizeFromUri(Uri.fromFile(file))
    }

    suspend fun recognizeFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val inputImage = InputImage.fromFilePath(context, uri)
            val recognizedText = processInputImage(inputImage)
            Result.success(recognizedText)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                Exception(
                    e.localizedMessage?.ifBlank { null }
                        ?: "Gagal memproses gambar dengan ML Kit OCR."
                )
            )
        }
    }

    private suspend fun processInputImage(inputImage: InputImage): String =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    if (continuation.isActive) {
                        continuation.resume(visionText.text)
                    }
                }
                .addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(exception)
                    }
                }
                .addOnCanceledListener {
                    if (continuation.isActive) {
                        continuation.cancel()
                    }
                }
        }
}

package com.example.body

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { e ->
        if (cont.isActive) cont.resumeWithException(e)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

data class PdfLoadResult(
    val fileName: String,
    val pageCount: Int,
    val firstPageBitmap: Bitmap?,
    val extractedText: String
)

object MlKitVisionHelper {

    suspend fun scanBarcodes(bitmap: Bitmap): Result<List<String>> {
        return try {
            val scanner = BarcodeScanning.getClient()
            val image = InputImage.fromBitmap(bitmap, 0)
            val barcodes = scanner.process(image).awaitTask()
            val values = barcodes.mapNotNull { it.rawValue?.takeIf { v -> v.isNotBlank() } }
            Result.success(values)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun extractTextOcr(bitmap: Bitmap): Result<String> {
        return try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).awaitTask()
            Result.success(result.text.trim())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadPdfAndExtractText(context: Context, uri: Uri, maxPagesToOcr: Int = 3): Result<PdfLoadResult> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = resolveFileName(context, uri)
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open PDF descriptor."))
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val pageCount = renderer.pageCount
                        if (pageCount <= 0) {
                            return@withContext Result.failure(IllegalStateException("PDF contains 0 pages."))
                        }
                        var firstBitmap: Bitmap? = null
                        val ocrBuilder = StringBuilder()
                        val pagesToRead = minOf(pageCount, maxPagesToOcr)
                        for (i in 0 until pagesToRead) {
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    (page.width * 1.5f).toInt().coerceIn(480, 1440),
                                    (page.height * 1.5f).toInt().coerceIn(640, 1920),
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                if (i == 0) {
                                    firstBitmap = bmp
                                }
                                val ocr = extractTextOcr(bmp).getOrDefault("")
                                if (ocr.isNotBlank()) {
                                    ocrBuilder.appendLine("--- Page ${i + 1} ---").appendLine(ocr)
                                }
                            }
                        }
                        Result.success(
                            PdfLoadResult(
                                fileName = fileName,
                                pageCount = pageCount,
                                firstPageBitmap = firstBitmap,
                                extractedText = ocrBuilder.toString().trim()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "document.pdf"
            }
        }
        return uri.lastPathSegment ?: "document.pdf"
    }
}

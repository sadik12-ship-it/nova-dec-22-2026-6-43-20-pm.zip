package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.PendingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

sealed interface LoadedAttachment {
    data class ImagePayload(val bitmap: Bitmap, val displayName: String) : LoadedAttachment
    data class PdfPayload(val bytes: ByteArray, val displayName: String) : LoadedAttachment
    data class TextPayload(val text: String, val displayName: String, val mimeType: String) : LoadedAttachment
    data class ErrorPayload(val reason: String) : LoadedAttachment
}

object AttachmentLoader {
    private const val MAX_PDF_BYTES = 14L * 1024L * 1024L // Safe under 20MB Gemini inline limit
    private const val MAX_TEXT_CHARS = 40_000
    private const val MAX_IMAGE_DIM = 1280

    fun inspectUri(context: Context, uri: Uri, fallbackType: String): PendingAttachment {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: when (fallbackType) {
            "image" -> "image/jpeg"
            "pdf" -> "application/pdf"
            else -> "text/plain"
        }
        var name = if (fallbackType == "image") "Image" else "Document"
        var size = 0L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }

        val resolvedType = when {
            mime.startsWith("image/") -> "image"
            mime == "application/pdf" || name.endsWith(".pdf", ignoreCase = true) -> "pdf"
            else -> "file"
        }

        return PendingAttachment(
            uriString = uri.toString(),
            displayName = name,
            mimeType = mime,
            type = resolvedType,
            sizeBytes = size,
        )
    }

    suspend fun loadPayload(
        context: Context,
        attachment: PendingAttachment,
    ): LoadedAttachment = withContext(Dispatchers.IO) {
        val uri = Uri.parse(attachment.uriString)
        val resolver = context.contentResolver
        try {
            when (attachment.type) {
                "image" -> {
                    val bitmap = decodeScaledBitmap(context, uri)
                        ?: return@withContext LoadedAttachment.ErrorPayload("Could not read selected image.")
                    LoadedAttachment.ImagePayload(bitmap, attachment.displayName)
                }
                "pdf" -> {
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val read = stream.read(buf)
                            if (read == -1) break
                            total += read
                            if (total > MAX_PDF_BYTES) {
                                return@withContext LoadedAttachment.ErrorPayload(
                                    "PDF is larger than 14 MB. Please select a smaller PDF file.",
                                )
                            }
                            out.write(buf, 0, read)
                        }
                        out.toByteArray()
                    } ?: return@withContext LoadedAttachment.ErrorPayload("Could not open PDF file.")
                    LoadedAttachment.PdfPayload(bytes, attachment.displayName)
                }
                else -> {
                    val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        val sb = StringBuilder()
                        val buf = CharArray(4096)
                        while (sb.length < MAX_TEXT_CHARS) {
                            val read = reader.read(buf, 0, minOf(buf.size, MAX_TEXT_CHARS - sb.length))
                            if (read == -1) break
                            sb.append(buf, 0, read)
                        }
                        sb.toString()
                    } ?: return@withContext LoadedAttachment.ErrorPayload("Could not read selected file.")
                    LoadedAttachment.TextPayload(text, attachment.displayName, attachment.mimeType)
                }
            }
        } catch (e: Exception) {
            LoadedAttachment.ErrorPayload(e.localizedMessage ?: "Failed to load attachment.")
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / sample > MAX_IMAGE_DIM * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= MAX_IMAGE_DIM) return decoded
        val scale = MAX_IMAGE_DIM.toFloat() / maxSide.toFloat()
        val w = (decoded.width * scale).toInt().coerceAtLeast(1)
        val h = (decoded.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, w, h, true).also {
            if (it !== decoded) decoded.recycle()
        }
    }
}

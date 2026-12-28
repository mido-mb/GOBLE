package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import com.example.domain.model.AttachmentKind
import com.example.domain.model.PendingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

object AttachmentProcessor {
    const val MAX_FILE_BYTES = 4L * 1024L * 1024L // 4 MB limit
    const val MAX_VIDEO_BYTES = 50L * 1024L * 1024L // 50 MB limit for videos
    private const val MAX_IMAGE_DIM = 1280
    private const val MAX_VIDEO_THUMB_DIM = 720
    private const val MAX_TEXT_CHARS = 16_000

    suspend fun processImageUri(context: Context, uri: Uri): Result<PendingAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val name = queryFileName(context, uri) ?: "image.jpg"
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("تعذر قراءة الصورة")
                if (rawBytes.size > MAX_FILE_BYTES * 3) {
                    error("حجم الصورة كبير جداً")
                }
                val bitmap = decodeScaledBitmap(rawBytes, MAX_IMAGE_DIM)
                    ?: error("صيغة الصورة غير مدعومة")
                buildImageAttachment(context, bitmap, name)
            }
        }

    suspend fun processCameraBitmap(context: Context, bitmap: Bitmap): Result<PendingAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val scaled = scaleBitmap(bitmap, MAX_IMAGE_DIM)
                buildImageAttachment(context, scaled, "camera_${System.currentTimeMillis()}.jpg")
            }
        }

    private fun buildImageAttachment(context: Context, bitmap: Bitmap, fileName: String): PendingAttachment {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        val compressed = baos.toByteArray()
        val file = saveTempFile(context, fileName.substringBeforeLast('.') + ".jpg", compressed)
        val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        return PendingAttachment(
            id = UUID.randomUUID().toString(),
            kind = AttachmentKind.IMAGE,
            fileName = fileName,
            mimeType = "image/jpeg",
            sizeBytes = compressed.size.toLong(),
            previewBitmap = bitmap,
            imageBase64 = base64,
            localPath = file.absolutePath,
        )
    }

    suspend fun processDocumentUri(context: Context, uri: Uri): Result<PendingAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = queryFileName(context, uri) ?: "document"
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val lower = fileName.lowercase()
                if (mime.startsWith("video/")) {
                    return@runCatching processVideoInternal(context, uri, fileName, mime)
                }
                val size = queryFileSize(context, uri)
                if (size > MAX_FILE_BYTES) {
                    error("حجم الملف يتجاوز الحد المسموح (4 ميغابايت)")
                }

                when {
                    mime == "application/pdf" || lower.endsWith(".pdf") -> processPdf(context, uri, fileName)
                    lower.endsWith(".csv") || lower.endsWith(".xlsx") -> {
                        val analysis = SpreadsheetAnalyzer.analyzeUri(context, uri, fileName).getOrThrow()
                        val summary = SpreadsheetAnalyzer.formatSummaryForPrompt(analysis)
                        PendingAttachment(
                            id = UUID.randomUUID().toString(),
                            kind = AttachmentKind.SPREADSHEET,
                            fileName = fileName,
                            mimeType = mime,
                            sizeBytes = size,
                            extractedText = summary,
                        )
                    }
                    else -> {
                        val raw = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                            ?: error("تعذر قراءة الملف النصي")
                        if (raw.length.toLong() > MAX_FILE_BYTES) {
                            error("حجم الملف يتجاوز الحد المسموح")
                        }
                        val trimmed = if (raw.length > MAX_TEXT_CHARS) {
                            raw.take(MAX_TEXT_CHARS) + "\n… [تم اقتصاص الباقي]"
                        } else {
                            raw
                        }
                        PendingAttachment(
                            id = UUID.randomUUID().toString(),
                            kind = AttachmentKind.TEXT,
                            fileName = fileName,
                            mimeType = mime,
                            sizeBytes = size.coerceAtLeast(raw.toByteArray().size.toLong()),
                            extractedText = trimmed,
                        )
                    }
                }
            }
        }

    suspend fun processVideoUri(context: Context, uri: Uri): Result<PendingAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = queryFileName(context, uri) ?: "video.mp4"
                val mime = context.contentResolver.getType(uri) ?: "video/mp4"
                processVideoInternal(context, uri, fileName, mime)
            }
        }

    private fun processVideoInternal(
        context: Context,
        uri: Uri,
        fileName: String,
        mime: String,
    ): PendingAttachment {
        val size = queryFileSize(context, uri)
        if (size > MAX_VIDEO_BYTES) {
            error("حجم الفيديو يتجاوز الحد المسموح (50 ميغابايت)")
        }
        var thumb: Bitmap? = null
        var durationSec: Long? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            if (durMs != null && durMs > 0L) {
                durationSec = (durMs / 1000L).coerceAtLeast(1L)
            }
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame != null) {
                thumb = scaleBitmap(frame, MAX_VIDEO_THUMB_DIM)
            }
        } catch (_: Throwable) {
            // Thumbnail/metadata extraction is best-effort
        } finally {
            runCatching { retriever.release() }
        }
        val sizeMb = String.format(Locale.US, "%.1f", size / (1024f * 1024f))
        val durationPart = durationSec?.let { " (المدة: $it ث، الحجم: $sizeMb MB)" } ?: " (الحجم: $sizeMb MB)"
        return PendingAttachment(
            id = UUID.randomUUID().toString(),
            kind = AttachmentKind.VIDEO,
            fileName = fileName,
            mimeType = mime,
            sizeBytes = size,
            previewBitmap = thumb,
            extractedText = "فيديو مرفق باسم \"$fileName\"$durationPart.",
            localPath = uri.toString(),
        )
    }

    private fun processPdf(context: Context, uri: Uri, fileName: String): PendingAttachment {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("تعذر قراءة ملف PDF")
        if (bytes.size > MAX_FILE_BYTES) {
            error("حجم ملف PDF يتجاوز 4 ميغابايت")
        }
        val localFile = saveTempFile(context, fileName, bytes)
        var pageCount = 0
        var previewBitmap: Bitmap? = null
        runCatching {
            ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val scale = 2
                            val w = (page.width * scale).coerceAtMost(720)
                            val h = (page.height * scale).coerceAtMost(1000)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            previewBitmap = bmp
                        }
                    }
                }
            }
        }
        val firstPageB64 = previewBitmap?.let { bmp ->
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }
        return PendingAttachment(
            id = UUID.randomUUID().toString(),
            kind = AttachmentKind.PDF,
            fileName = fileName,
            mimeType = "image/jpeg", // First page preview rendered for multimodal inspection
            sizeBytes = bytes.size.toLong(),
            previewBitmap = previewBitmap,
            imageBase64 = firstPageB64,
            extractedText = "ملف PDF مرفق باسم \"$fileName\" (عدد الصفحات: $pageCount). الصورة المرفقة هي الصفحة الأولى للمعاينة.",
            pageCount = pageCount,
            localPath = localFile.absolutePath,
        )
    }

    private fun saveTempFile(context: Context, name: String, bytes: ByteArray): File {
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, "${System.currentTimeMillis()}_$safeName")
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return scaleBitmap(decoded, maxDim)
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    fun queryFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }
}

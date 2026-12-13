package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ProcessedPhotoResult(
    val localFilePath: String,
    val thumbnailBase64: String,
    val capturedAtShamsi: String
)

object WatermarkedPhotoHelper {
    private val bitmapCache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(16 * 1024)
        val cacheKb = (maxKb / 10).coerceIn(4 * 1024, 24 * 1024)
        object : LruCache<String, Bitmap>(cacheKb) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    @Volatile
    private var cachedWatermarkTypeface: Typeface? = null

    private fun cacheKey(base64: String): String =
        "${base64.length}:${base64.hashCode()}:${base64.take(24)}:${base64.takeLast(24)}"

    private fun cachedTypeface(context: Context): Typeface {
        cachedWatermarkTypeface?.let { return it }
        val loaded = try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        cachedWatermarkTypeface = loaded
        return loaded
    }

    suspend fun processAndSaveWatermarkedPhotoAsync(
        context: Context,
        sourceUri: Uri,
        caseNo: String,
        gpsCoords: String,
        itemLabel: String = "",
        customDateShamsi: String? = null
    ): ProcessedPhotoResult? = withContext(Dispatchers.IO) {
        processAndSaveWatermarkedPhoto(
            context = context,
            sourceUri = sourceUri,
            caseNo = caseNo,
            gpsCoords = gpsCoords,
            itemLabel = itemLabel,
            customDateShamsi = customDateShamsi
        )
    }

    fun processAndSaveWatermarkedPhoto(
        context: Context,
        sourceUri: Uri,
        caseNo: String,
        gpsCoords: String,
        itemLabel: String = "",
        customDateShamsi: String? = null
    ): ProcessedPhotoResult? {
        return try {
            val sampled = decodeSampledBitmap(context, sourceUri, 1280, 1280) ?: return null
            val rotated = rotateByExifIfNeeded(context, sourceUri, sampled)
            if (rotated !== sampled) sampled.recycle()

            val datePart = customDateShamsi?.takeIf { it.isNotBlank() } ?: ShamsiCalendar.todayShamsi()
            val timestampShamsi = "$datePart ${ShamsiCalendar.nowTimeStr()}"
            val watermarked = applyWatermark(context, rotated, caseNo, timestampShamsi, gpsCoords, itemLabel)
            if (rotated !== watermarked) rotated.recycle()

            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val file = File(dir, "insp_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                watermarked.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }

            val thumb = createScaledBitmapMax(watermarked, 540)
            val baos = ByteArrayOutputStream()
            var quality = 74
            thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            while (baos.size() > 75_000 && quality > 30) {
                baos.reset()
                quality -= 10
                thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            }
            if (thumb !== watermarked) thumb.recycle()
            watermarked.recycle()

            val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            ProcessedPhotoResult(
                localFilePath = file.absolutePath,
                thumbnailBase64 = base64,
                capturedAtShamsi = timestampShamsi
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeBase64Bitmap(base64: String, useCache: Boolean = true): Bitmap? {
        if (base64.isBlank()) return null
        val key = if (useCache) cacheKey(base64) else ""
        if (useCache) {
            bitmapCache.get(key)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null && useCache) {
                bitmapCache.put(key, bmp)
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun decodeBase64BitmapAsync(base64: String, useCache: Boolean = true): Bitmap? {
        if (base64.isBlank()) return null
        if (useCache) {
            bitmapCache.get(cacheKey(base64))?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        return withContext(Dispatchers.Default) {
            decodeBase64Bitmap(base64, useCache = useCache)
        }
    }

    @Composable
    fun rememberDecodedBase64Bitmap(base64: String): Bitmap? {
        val initial = if (base64.isBlank()) {
            null
        } else {
            bitmapCache.get(cacheKey(base64))?.takeUnless { it.isRecycled }
        }
        val state by produceState<Bitmap?>(initialValue = initial, key1 = base64) {
            if (base64.isBlank()) {
                value = null
            } else if (value == null || value?.isRecycled == true) {
                value = decodeBase64BitmapAsync(base64, useCache = true)
            }
        }
        return state
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > reqW * 2 || opts.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    private fun rotateByExifIfNeeded(context: Context, uri: Uri, source: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.preScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.preScale(-1f, 1f)
                }
                else -> return source
            }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } catch (_: Throwable) {
            source
        }
    }

    private fun createScaledBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
        val ratio = minOf(maxDim.toFloat() / src.width, maxDim.toFloat() / src.height, 1f)
        if (ratio >= 1f) return src
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun applyWatermark(
        context: Context,
        source: Bitmap,
        caseNo: String,
        timestampShamsi: String,
        gpsCoords: String,
        itemLabel: String
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val barHeight = (out.height * 0.14f).coerceIn(58f, 136f)
        val barPaint = Paint().apply {
            color = Color.argb(185, 15, 23, 42)
            style = Paint.Style.FILL
        }
        canvas.drawRect(Rect(0, (out.height - barHeight).toInt(), out.width, out.height), barPaint)

        val accentPaint = Paint().apply {
            color = Color.rgb(20, 184, 166)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, out.height - barHeight, out.width.toFloat(), out.height - barHeight + 4f, accentPaint)

        val tf = try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (barHeight * 0.27f).coerceIn(18f, 34f)
            typeface = tf
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            textSize = (barHeight * 0.23f).coerceIn(15f, 28f)
            typeface = tf
        }

        val tagPart = if (itemLabel.isNotBlank()) " [$itemLabel]" else ""
        val line1 = ShamsiCalendar.toPersianDigits("پرونده: $caseNo$tagPart  |  زمان: $timestampShamsi")
        val gpsText = if (gpsCoords.isNotBlank()) "GPS: $gpsCoords  |  پرهام ایمن پرداز جنوب" else "پرهام ایمن پرداز جنوب — مستند بازرسی ایمنی"
        val y1 = out.height - barHeight * 0.56f
        val y2 = out.height - barHeight * 0.18f
        canvas.drawText(line1, 20f, y1, textPaint)
        canvas.drawText(gpsText, 20f, y2, subPaint)
        return out
    }
}

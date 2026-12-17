package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Processes uploaded Company Stamp and Staff/Director Signature images into transparent PNG Base64 strings
 * bounded safely under 180KB for Firestore storage and high-clarity PDF rendering.
 */
object DigitalSealHelper {

    private const val MAX_DIM_PX = 420
    private const val MAX_BASE64_LEN = 180_000

    suspend fun processSealOrSignatureFromUri(
        context: Context,
        uri: Uri,
        removeLightBackground: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_DIM_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotation = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }

            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val res = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (res !== raw) raw.recycle()
                res
            } else raw

            val scale = (MAX_DIM_PX.toFloat() / max(rotated.width, rotated.height)).coerceAtMost(1f)
            val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = if (scale < 0.99f) {
                val s = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
                if (s !== rotated) rotated.recycle()
                s
            } else rotated

            val processed = if (removeLightBackground) {
                stripNearWhiteBackground(scaled)
            } else {
                scaled
            }

            val cropped = trimTransparentEdges(processed)
            if (cropped !== processed) processed.recycle()

            var current = cropped
            var encoded = compressPngBase64(current)
            // If large, downscale progressively to stay under Firestore rule cap
            var factor = 0.8f
            while (encoded.length > MAX_BASE64_LEN && max(current.width, current.height) > 120) {
                val nw = (current.width * factor).roundToInt().coerceAtLeast(80)
                val nh = (current.height * factor).roundToInt().coerceAtLeast(80)
                val smaller = Bitmap.createScaledBitmap(current, nw, nh, true)
                if (smaller !== current) current.recycle()
                current = smaller
                encoded = compressPngBase64(current)
                factor = 0.78f
            }
            current.recycle()

            if (encoded.length <= MAX_BASE64_LEN) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun processPartnerLogoFromUri(
        context: Context,
        uri: Uri,
        removeLightBackground: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        val maxDim = 220
        val maxLen = 28_000
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotation = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }
            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val res = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (res !== raw) raw.recycle()
                res
            } else raw

            val scale = (maxDim.toFloat() / max(rotated.width, rotated.height)).coerceAtMost(1f)
            val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = if (scale < 0.99f) {
                val s = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
                if (s !== rotated) rotated.recycle()
                s
            } else rotated

            val processed = if (removeLightBackground) {
                stripNearWhiteBackground(scaled)
            } else {
                scaled
            }
            val cropped = trimTransparentEdges(processed)
            if (cropped !== processed) processed.recycle()

            var current = cropped
            var encoded = if (removeLightBackground) compressPngBase64(current) else compressJpegBase64(current, 82)
            var factor = 0.78f
            while (encoded.length > maxLen && max(current.width, current.height) > 64) {
                val nw = (current.width * factor).roundToInt().coerceAtLeast(48)
                val nh = (current.height * factor).roundToInt().coerceAtLeast(48)
                val smaller = Bitmap.createScaledBitmap(current, nw, nh, true)
                if (smaller !== current) current.recycle()
                current = smaller
                encoded = if (removeLightBackground) compressPngBase64(current) else compressJpegBase64(current, 72)
                factor = 0.76f
            }
            if (encoded.length > maxLen) {
                encoded = compressJpegBase64(current, 68)
            }
            current.recycle()
            if (encoded.length <= maxLen) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Compresses full-page document/map images (project plans, company licenses) into high-clarity JPEG Base64
     * safely bounded under maxBase64Len (default 190KB) while keeping white background intact.
     */
    suspend fun processDocumentImageFromUri(
        context: Context,
        uri: Uri,
        maxDimPx: Int = 1280,
        maxBase64Len: Int = 190_000
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotation = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }

            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val res = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (res !== raw) raw.recycle()
                res
            } else raw

            val scale = (maxDimPx.toFloat() / max(rotated.width, rotated.height)).coerceAtMost(1f)
            val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = if (scale < 0.99f) {
                val s = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
                if (s !== rotated) rotated.recycle()
                s
            } else rotated

            // Composite over white background so transparent PNGs/CAD exports do not turn black in JPEG
            val whiteCanvasBmp = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888).also { out ->
                val c = android.graphics.Canvas(out)
                c.drawColor(android.graphics.Color.WHITE)
                c.drawBitmap(scaled, 0f, 0f, null)
            }
            if (whiteCanvasBmp !== scaled) scaled.recycle()

            var current = whiteCanvasBmp
            var encoded = compressJpegBase64(current, 84)
            for (q in intArrayOf(74, 62, 50)) {
                if (encoded.length <= maxBase64Len) break
                encoded = compressJpegBase64(current, q)
            }
            var factor = 0.8f
            while (encoded.length > maxBase64Len && max(current.width, current.height) > 360) {
                val nw = (current.width * factor).roundToInt().coerceAtLeast(240)
                val nh = (current.height * factor).roundToInt().coerceAtLeast(240)
                val smaller = Bitmap.createScaledBitmap(current, nw, nh, true)
                if (smaller !== current) current.recycle()
                current = smaller
                encoded = compressJpegBase64(current, 64)
                if (encoded.length > maxBase64Len) {
                    encoded = compressJpegBase64(current, 50)
                }
                factor = 0.78f
            }
            current.recycle()

            if (encoded.length <= maxBase64Len) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    private fun compressJpegBase64(bmp: Bitmap, quality: Int): String {
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(30, 95), baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeSealBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val clean = if (base64.startsWith("data:", ignoreCase = true) && base64.contains(",")) {
                base64.substringAfter(",")
            } else base64
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun stripNearWhiteBackground(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a < 16) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val saturation = maxC - minC
            // Neutral bright paper pixels become transparent; preserve colored stamp inks and dark pen strokes
            if (lum > 228 && saturation < 28) {
                pixels[i] = 0x00000000
            } else if (lum > 200 && saturation < 22) {
                val newAlpha = (((228 - lum) / 28f) * a).roundToInt().coerceIn(0, a)
                pixels[i] = (newAlpha shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (src !== out) src.recycle()
        return out
    }

    private fun trimTransparentEdges(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val a = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (a > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return src
        val pad = 4
        val left = (minX - pad).coerceAtLeast(0)
        val top = (minY - pad).coerceAtLeast(0)
        val right = (maxX + pad + 1).coerceAtMost(w)
        val bottom = (maxY + pad + 1).coerceAtMost(h)
        return Bitmap.createBitmap(src, left, top, (right - left).coerceAtLeast(1), (bottom - top).coerceAtLeast(1))
    }

    private fun compressPngBase64(bmp: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }
}

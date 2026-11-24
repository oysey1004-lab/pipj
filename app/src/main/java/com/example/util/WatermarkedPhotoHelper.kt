package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ProcessedPhotoResult(
    val localFilePath: String,
    val thumbnailBase64: String,
    val capturedAtShamsi: String
)

object WatermarkedPhotoHelper {

    fun processAndSaveWatermarkedPhoto(
        context: Context,
        sourceUri: Uri,
        caseNo: String,
        gpsCoords: String
    ): ProcessedPhotoResult? {
        val rawBitmap = decodeSampledBitmap(context, sourceUri, 1280, 1280) ?: return null
        val timestampShamsi = "${ShamsiCalendar.todayShamsi()} ${ShamsiCalendar.nowTimeStr()}"
        val watermarked = applyWatermark(context, rawBitmap, caseNo, timestampShamsi, gpsCoords)
        if (rawBitmap !== watermarked) rawBitmap.recycle()

        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "insp_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            watermarked.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }

        val thumb = createScaledBitmapMax(watermarked, 480)
        val baos = ByteArrayOutputStream()
        var quality = 72
        thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > 75_000 && quality > 30) {
            baos.reset()
            quality -= 10
            thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        if (thumb !== watermarked) thumb.recycle()
        watermarked.recycle()

        val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return ProcessedPhotoResult(
            localFilePath = file.absolutePath,
            thumbnailBase64 = base64,
            capturedAtShamsi = timestampShamsi
        )
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        var sample = 1
        while (opts.outWidth / sample > reqW * 2 || opts.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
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
        gpsCoords: String
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val barHeight = (out.height * 0.13f).coerceIn(54f, 120f)
        val barPaint = Paint().apply {
            color = Color.argb(175, 15, 23, 42)
            style = Paint.Style.FILL
        }
        canvas.drawRect(Rect(0, (out.height - barHeight).toInt(), out.width, out.height), barPaint)

        val tf = try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (barHeight * 0.30f).coerceIn(18f, 34f)
            typeface = tf
        }

        val line1 = ShamsiCalendar.toPersianDigits("پرونده: $caseNo  |  تاریخ: $timestampShamsi")
        val gpsText = if (gpsCoords.isNotBlank()) "GPS: $gpsCoords" else "شرکت پرهام ایمن پرداز جنوب"
        val y1 = out.height - barHeight * 0.56f
        val y2 = out.height - barHeight * 0.18f
        canvas.drawText(line1, 20f, y1, textPaint)
        canvas.drawText(gpsText, 20f, y2, textPaint)
        return out
    }
}

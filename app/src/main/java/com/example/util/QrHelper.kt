package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QrHelper {

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun buildCertificateVerifyPayload(trackingCode: String, caseOrCourseNo: String): String =
        "PARHAM-CERT|$trackingCode|$caseOrCourseNo"

    fun buildEquipmentQrPayload(qrCode: String): String =
        if (qrCode.startsWith("PARHAM-ASSET|")) qrCode else "PARHAM-ASSET|$qrCode"

    fun extractCertCodeFromScan(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("PARHAM-CERT|") ->
                trimmed.split("|").getOrNull(1)?.trim().orEmpty()
            else -> trimmed
        }
    }

    fun normalizeCertDocId(rawCode: String): String {
        val clean = rawCode.trim()
            .replace("PARHAM-CERT|", "")
            .substringBefore("|")
            .trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9_\\-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
        return clean.take(128)
    }
}

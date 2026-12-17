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

    fun buildCertificateVerifyPayload(
        trackingCode: String,
        caseOrCourseNo: String,
        portalBaseUrl: String = com.example.model.Workspace.DEFAULT_EXAM_PORTAL_URL
    ): String {
        val code = normalizeCertDocId(trackingCode).ifBlank { normalizeCertDocId(caseOrCourseNo) }
        val base = portalBaseUrl.trim().ifBlank { com.example.model.Workspace.DEFAULT_EXAM_PORTAL_URL }
        if (code.isBlank()) return base
        val encoded = try {
            java.net.URLEncoder.encode(code, "UTF-8")
        } catch (_: Exception) {
            code
        }
        return when {
            '?' in base -> "$base&verify=$encoded"
            base.endsWith(".html", ignoreCase = true) || base.endsWith(".htm", ignoreCase = true) -> "$base?verify=$encoded"
            else -> "${base.trimEnd('/')}/?verify=$encoded"
        }
    }

    fun buildEquipmentQrPayload(qrCode: String): String =
        if (qrCode.startsWith("PARHAM-ASSET|")) qrCode else "PARHAM-ASSET|$qrCode"

    fun extractCertCodeFromScan(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("PARHAM-CERT|")) {
            return trimmed.split("|").getOrNull(1)?.trim().orEmpty()
        }
        val verifyMatch = Regex("[?&#](?:verify|cert)=([^&#\\s]+)", RegexOption.IGNORE_CASE).find(trimmed)
        if (verifyMatch != null) {
            val rawVal = verifyMatch.groupValues[1]
            return try {
                java.net.URLDecoder.decode(rawVal, "UTF-8").trim()
            } catch (_: Exception) {
                rawVal.trim()
            }
        }
        return trimmed
    }

    fun normalizeCertDocId(rawCode: String): String {
        val extracted = extractCertCodeFromScan(rawCode)
        val normalizedDigits = buildString(extracted.length) {
            for (ch in extracted) {
                when (ch) {
                    in '۰'..'۹' -> append(('0'.code + (ch - '۰')).toChar())
                    in '٠'..'٩' -> append(('0'.code + (ch - '٠')).toChar())
                    else -> append(ch)
                }
            }
        }
        val clean = normalizedDigits.trim()
            .replace("PARHAM-CERT|", "", ignoreCase = true)
            .substringBefore("|")
            .trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9_\\-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
        return clean.take(128)
    }
}

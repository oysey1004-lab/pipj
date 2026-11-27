package com.example.util

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class CertFontOption(
    val id: String,
    val displayName: String,
    val isCustom: Boolean,
    val fileName: String = ""
)

/**
 * Manages built-in and user-imported (.ttf / .otf) fonts stored locally in app filesDir.
 * Used by both live Compose Canvas previews and exported PDF certificates.
 */
object CertificateFontManager {

    const val FONT_VAZIRMATN = "VAZIRMATN"
    const val FONT_SANS = "SANS"
    const val FONT_SERIF = "SERIF"
    const val FONT_MONOSPACE = "MONOSPACE"
    const val CUSTOM_PREFIX = "ttf:"

    private const val DIR_NAME = "custom_cert_fonts"
    private const val INDEX_FILE = "fonts_index.json"
    private const val MAX_FONT_BYTES = 15L * 1024L * 1024L

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    val builtInFonts: List<CertFontOption> = listOf(
        CertFontOption(id = FONT_VAZIRMATN, displayName = "وزیرمتن (پیش‌فرض)", isCustom = false),
        CertFontOption(id = FONT_SANS, displayName = "سانس سیستم", isCustom = false),
        CertFontOption(id = FONT_SERIF, displayName = "سریف کلاسیک", isCustom = false),
        CertFontOption(id = FONT_MONOSPACE, displayName = "تک‌عرض (Mono)", isCustom = false)
    )

    private fun fontsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    private fun indexFile(context: Context): File =
        File(fontsDir(context), INDEX_FILE)

    fun listCustomFonts(context: Context): List<CertFontOption> {
        val dir = fontsDir(context)
        val idxFile = indexFile(context)
        if (!idxFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(idxFile.readText())
            val out = mutableListOf<CertFontOption>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                val fileName = obj.optString("fileName").trim()
                if (id.isNotBlank() && fileName.isNotBlank() && File(dir, fileName).exists()) {
                    out += CertFontOption(
                        id = id,
                        displayName = name.ifBlank { fileName.substringBeforeLast('.') },
                        isCustom = true,
                        fileName = fileName
                    )
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun listAllFonts(context: Context): List<CertFontOption> =
        builtInFonts + listCustomFonts(context)

    fun extractDisplayName(context: Context, uri: Uri): String {
        val rawName = try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "فونت دلخواه"
        return rawName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "فونت دلخواه" }
    }

    fun isValidFontHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val isTtf = (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00)
        val tag = String(bytes, 0, 4, Charsets.US_ASCII)
        return isTtf || tag == "OTTO" || tag == "true" || tag == "typ1" || tag == "ttcf"
    }

    fun importFontFromUri(
        context: Context,
        uri: Uri,
        displayNameOverride: String? = null
    ): Result<CertFontOption> {
        return try {
            val dir = fontsDir(context)
            val tmpFile = File(dir, "tmp_${System.currentTimeMillis()}.font")
            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { out ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FONT_BYTES) {
                            throw IllegalArgumentException("حجم فایل فونت نباید بیشتر از ۱۵ مگابایت باشد.")
                        }
                        out.write(buf, 0, read)
                    }
                }
            } ?: return Result.failure(IllegalStateException("امکان خواندن فایل فونت وجود ندارد."))

            val header = ByteArray(12)
            val headerLen = tmpFile.inputStream().use { it.read(header) }
            if (headerLen < 12 || !isValidFontHeader(header)) {
                tmpFile.delete()
                return Result.failure(IllegalArgumentException("فایل انتخاب‌شده یک فونت معتبر TTF یا OTF نیست."))
            }

            val parsedTf = try {
                Typeface.createFromFile(tmpFile)
            } catch (_: Exception) {
                null
            }
            if (parsedTf == null) {
                tmpFile.delete()
                return Result.failure(IllegalArgumentException("سیستم قادر به بارگذاری این فایل فونت نبود."))
            }

            val ext = if (String(header, 0, 4, Charsets.US_ASCII) == "OTTO") "otf" else "ttf"
            val shortId = UUID.randomUUID().toString().replace("-", "").take(10)
            val fontId = "$CUSTOM_PREFIX$shortId"
            val destFileName = "font_$shortId.$ext"
            val destFile = File(dir, destFileName)
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }

            val cleanName = displayNameOverride?.trim()?.ifBlank { null }
                ?: extractDisplayName(context, uri)
            val current = listCustomFonts(context).toMutableList()
            val option = CertFontOption(
                id = fontId,
                displayName = cleanName,
                isCustom = true,
                fileName = destFileName
            )
            current.add(option)
            saveIndex(context, current)
            typefaceCache[fontId] = parsedTf
            Result.success(option)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteCustomFont(context: Context, fontId: String): Boolean {
        val dir = fontsDir(context)
        val current = listCustomFonts(context)
        val target = current.firstOrNull { it.id == fontId } ?: return false
        File(dir, target.fileName).delete()
        typefaceCache.remove(fontId)
        saveIndex(context, current.filterNot { it.id == fontId })
        return true
    }

    fun resolveTypeface(context: Context, fontKey: String?, fallback: Typeface): Typeface {
        val key = fontKey?.trim().orEmpty()
        if (key.isBlank() || key == FONT_VAZIRMATN) return fallback
        return when (key) {
            FONT_SANS -> Typeface.SANS_SERIF
            FONT_SERIF -> Typeface.SERIF
            FONT_MONOSPACE -> Typeface.MONOSPACE
            else -> {
                typefaceCache[key]?.let { return it }
                val custom = listCustomFonts(context).firstOrNull { it.id == key } ?: return fallback
                val file = File(fontsDir(context), custom.fileName)
                if (!file.exists()) return fallback
                return try {
                    Typeface.createFromFile(file)?.also { loaded ->
                        typefaceCache[key] = loaded
                    } ?: fallback
                } catch (_: Exception) {
                    fallback
                }
            }
        }
    }

    private fun saveIndex(context: Context, items: List<CertFontOption>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.displayName)
                    put("fileName", item.fileName)
                }
            )
        }
        indexFile(context).writeText(arr.toString())
    }
}

package com.example.util

import android.content.ContentValues
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.CourseAttendee
import com.example.model.TrainingCourse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL

object ExamMessagingHelper {

    fun normalizePhone(raw: String): String {
        val latin = ShamsiCalendar.toLatinDigits(raw).trim()
        if (latin.isBlank()) return ""

        val unscientified = if (latin.contains('e', ignoreCase = true) && latin.any { it.isDigit() }) {
            try {
                BigDecimal(latin.replace(",", "")).toPlainString()
            } catch (_: Exception) {
                latin
            }
        } else {
            latin
        }

        val cleaned = unscientified
            .replace(Regex("[\\s\\-()._]"), "")
            .let { str ->
                if (str.startsWith("+")) "+" + str.drop(1).filter { it.isDigit() }
                else str.filter { it.isDigit() }
            }

        if (cleaned.isBlank()) return ""
        return when {
            cleaned.startsWith("+989") && cleaned.length == 13 -> "0" + cleaned.substring(3)
            cleaned.startsWith("00989") && cleaned.length == 14 -> "0" + cleaned.substring(4)
            cleaned.startsWith("989") && cleaned.length == 12 -> "0" + cleaned.substring(2)
            cleaned.startsWith("9") && cleaned.length == 10 -> "0$cleaned"
            else -> cleaned
        }
    }

    fun toInternationalDigits(raw: String): String {
        val norm = normalizePhone(raw)
        if (norm.isBlank()) return ""
        val digitsOnly = norm.filter { it.isDigit() }
        return when {
            norm.startsWith("+") -> digitsOnly
            norm.startsWith("00") -> digitsOnly.drop(2)
            norm.startsWith("09") && digitsOnly.length == 11 -> "98" + digitsOnly.drop(1)
            norm.startsWith("0") && digitsOnly.length >= 10 -> "98" + digitsOnly.drop(1)
            else -> digitsOnly
        }
    }

    fun normalizeNationalId(raw: String): String {
        val latin = ShamsiCalendar.toLatinDigits(raw).trim()
        if (latin.isBlank()) return ""
        return latin
            .filter { it in '0'..'9' || it in 'a'..'z' || it in 'A'..'Z' || it == '_' || it == '-' }
            .take(40)
    }

    fun buildExamInviteMessage(
        course: TrainingCourse,
        attendee: CourseAttendee,
        examUrl: String,
        token: String
    ): String = buildString {
        appendLine("فراگیر گرامی ${attendee.name}")
        appendLine("دعوت‌نامه آزمون آنلاین دوره: ${course.title} (کد ${course.courseCode})")
        appendLine(
            ShamsiCalendar.toPersianDigits(
                "مدت آزمون: ${course.examDurationMinutes} دقیقه (${course.examQuestions.size} سوال)"
            )
        )
        appendLine("جهت ورود به صفحه آزمون روی لینک زیر بزنید:")
        appendLine(examUrl)
        append("کد اختصاصی ورود: $token")
    }

    fun buildSharedExamInviteMessage(
        course: TrainingCourse,
        examUrl: String,
        token: String
    ): String = buildString {
        appendLine("دعوت‌نامه آزمون آنلاین دوره: ${course.title} (کد ${course.courseCode})")
        appendLine(
            ShamsiCalendar.toPersianDigits(
                "مدت آزمون: ${course.examDurationMinutes} دقیقه (${course.examQuestions.size} سوال)"
            )
        )
        appendLine("فراگیران گرامی، جهت شرکت در آزمون روی لینک زیر بزنید و با وارد کردن «کد ملی» خود وارد شوید:")
        appendLine(examUrl)
        append("کد آزمون دوره: $token")
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun sendViaSms(context: Context, rawPhone: String, message: String): Boolean {
        val phone = normalizePhone(rawPhone)
        if (phone.isBlank()) {
            Toast.makeText(context, "ابتدا شماره موبایل فراگیر را وارد و ذخیره کنید.", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(phone)}")
                putExtra("sms_body", message)
            }
            context.startActivity(smsIntent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("sms:${Uri.encode(phone)}")).apply {
                    putExtra("sms_body", message)
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                copyToClipboard(context, "exam_sms", message)
                Toast.makeText(context, "برنامه پیامک یافت نشد؛ متن پیام در حافظه کپی شد.", Toast.LENGTH_LONG).show()
                false
            }
        }
    }

    fun sendViaWhatsApp(context: Context, rawPhone: String, message: String): Boolean {
        val intl = toInternationalDigits(rawPhone)
        if (intl.length < 10) {
            Toast.makeText(context, "شماره موبایل معتبر فراگیر برای واتساپ ثبت نشده است.", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val waUri = Uri.parse("https://wa.me/$intl?text=${Uri.encode(message)}")
            context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
            true
        } catch (_: Exception) {
            Toast.makeText(context, "امکان باز کردن واتساپ روی این دستگاه وجود ندارد؛ از دکمه شبکه‌های اجتماعی استفاده کنید.", Toast.LENGTH_LONG).show()
            false
        }
    }

    fun sendViaTelegram(
        context: Context,
        rawPhone: String,
        message: String,
        examUrl: String
    ): Boolean {
        val intl = toInternationalDigits(rawPhone)
        copyToClipboard(context, "exam_telegram", message)
        return try {
            val uri = if (intl.length >= 10) {
                Toast.makeText(context, "متن دعوت‌نامه کپی شد؛ در چت تلگرام فراگیر پیست و ارسال کنید.", Toast.LENGTH_LONG).show()
                Uri.parse("https://t.me/+$intl")
            } else {
                Uri.parse("https://t.me/share/url?url=${Uri.encode(examUrl)}&text=${Uri.encode(message)}")
            }
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: Exception) {
            Toast.makeText(context, "متن پیام در حافظه کپی شد؛ تلگرام یافت نشد.", Toast.LENGTH_LONG).show()
            false
        }
    }

    fun shareToSocialApps(
        context: Context,
        attendeeName: String,
        courseTitle: String,
        message: String
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "لینک آزمون آنلاین $courseTitle")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(
            Intent.createChooser(intent, "ارسال لینک آزمون برای $attendeeName (ایتا، روبیکا، بله، تلگرام، واتساپ)")
        )
    }

    suspend fun checkExamPortalReachable(rawBaseUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val urlStr = rawBaseUrl.trim()
        if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) {
            return@withContext false to "نشانی باید با https:// شروع شود."
        }
        var conn: HttpURLConnection? = null
        return@withContext try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 9000
                readTimeout = 9000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText().take(4000) }
                if (body.contains("سامانه آزمون آنلاین") || body.contains("publicExams")) {
                    true to "صفحه وب آزمون آنلاین فعال و آماده استفاده است (کد $code)."
                } else {
                    false to "آدرس باز شد (کد $code)، اما فایل صفحه آزمون (index.html) در آن یافت نشد."
                }
            } else if (code == 404) {
                false to "خطای ۴۰۴: هنوز صفحه وبی در این نشانی منتشر نشده است. اگر مخزن گیت‌هاب شما Private است، GitHub Pages روی مخزن خصوصی رایگان فعال نمی‌شود."
            } else {
                false to "خطا در دسترسی به صفحه وب (کد HTTP $code)."
            }
        } catch (e: Exception) {
            false to "عدم دسترسی به نشانی: ${e.localizedMessage ?: "اتصال اینترنت را بررسی کنید."}"
        } finally {
            conn?.disconnect()
        }
    }

    fun openPortalInBrowser(context: Context, rawUrl: String) {
        val url = rawUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            Toast.makeText(context, "آدرس معتبر با https:// وارد کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "مرورگر روی دستگاه یافت نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportExamPortalHtml(context: Context) {
        try {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "index.html")
            context.assets.open("exam_portal.html").use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, "index.html")
                        put(MediaStore.Downloads.MIME_TYPE, "text/html")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ParhamImenPardaz")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val dlUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (dlUri != null) {
                        resolver.openOutputStream(dlUri)?.use { out ->
                            FileInputStream(outFile).use { input -> input.copyTo(out) }
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(dlUri, values, null, null)
                    }
                } catch (_: Exception) {
                }
            }
            Toast.makeText(
                context,
                "فایل index.html در پوشه Downloads/ParhamImenPardaz ذخیره شد.",
                Toast.LENGTH_LONG
            ).show()
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "ذخیره / ارسال فایل index.html صفحه آزمون"))
        } catch (_: Exception) {
            Toast.makeText(context, "خطا در خروجی گرفتن فایل index.html", Toast.LENGTH_SHORT).show()
        }
    }
}

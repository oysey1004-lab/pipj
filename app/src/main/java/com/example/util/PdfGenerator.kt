package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.Client
import com.example.model.CourseAttendee
import com.example.model.InspectionCase
import com.example.model.ServiceTemplate
import com.example.model.TrainingCourse
import com.example.model.Workspace
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 34f

    private fun loadTypeface(context: Context): Typeface = try {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
    } catch (_: Exception) {
        Typeface.DEFAULT
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private class PdfWriter(val doc: PdfDocument, val tf: Typeface) {
        var pageNum = 1
        var page: PdfDocument.Page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = MARGIN

        val tealPaint = Paint().apply { color = Color.rgb(15, 118, 110); style = Paint.Style.FILL }
        val lightBoxPaint = Paint().apply { color = Color.rgb(241, 245, 249); style = Paint.Style.FILL }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = tf
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(204, 251, 241)
            textSize = 10f
            typeface = tf
        }
        val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 118, 110)
            textSize = 12f
            typeface = tf
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = tf
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
            typeface = tf
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - MARGIN - 24f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawHeader(companyName: String, docTitle: String, metaRight: String) {
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f), 10f, 10f, tealPaint)
            drawRtlText(companyName, titlePaint, PAGE_W - MARGIN * 2 - 24f, MARGIN + 12f, y + 10f)
            drawRtlText(docTitle, subtitlePaint, PAGE_W - MARGIN * 2 - 24f, MARGIN + 12f, y + 34f)
            drawLtrOrRightText(metaRight, subtitlePaint, MARGIN + 12f, y + 48f)
            y += 78f
        }

        fun drawRtlText(text: String, paint: TextPaint, width: Float, xLeft: Float, yTop: Float): Float {
            val clean = ShamsiCalendar.toPersianDigits(text)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(10))
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(2f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(xLeft, yTop)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawLtrOrRightText(text: String, paint: TextPaint, x: Float, yBaseline: Float) {
            canvas.drawText(ShamsiCalendar.toPersianDigits(text), x, yBaseline, paint)
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(32f)
            val h = drawRtlText(title, h2Paint, PAGE_W - MARGIN * 2, MARGIN, y)
            y += h + 3f
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, borderPaint)
            y += 8f
        }

        fun drawParagraph(text: String, paint: TextPaint = bodyPaint) {
            val w = PAGE_W - MARGIN * 2
            val clean = ShamsiCalendar.toPersianDigits(text)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, w.toInt())
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(2f, 1.2f)
                .build()
            ensureSpace(layout.height + 6f)
            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 6f
        }

        fun drawKeyValueBox(pairs: List<Pair<String, String>>) {
            val lines = pairs.filter { it.second.isNotBlank() }.map { "${it.first}: ${it.second}" }
            if (lines.isEmpty()) return
            val joined = lines.joinToString("\n")
            val w = PAGE_W - MARGIN * 2 - 20f
            val clean = ShamsiCalendar.toPersianDigits(joined)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, bodyPaint, w.toInt())
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(3f, 1.2f)
                .build()
            ensureSpace(layout.height + 20f)
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + layout.height + 16f), 8f, 8f, lightBoxPaint)
            canvas.save()
            canvas.translate(MARGIN + 10f, y + 8f)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 24f
        }

        fun drawSignatureBox(label: String, strokeData: String, boxRect: RectF) {
            canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)
            drawRtlText(label, mutedPaint, boxRect.width() - 12f, boxRect.left + 6f, boxRect.top + 6f)
            if (strokeData.isNotBlank()) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                val topOffset = boxRect.top + 24f
                val drawH = (boxRect.height() - 28f).coerceAtLeast(10f)
                val drawW = (boxRect.width() - 12f).coerceAtLeast(10f)
                for (stroke in strokeData.split("|")) {
                    val pts = stroke.split(";").mapNotNull { pair ->
                        val xy = pair.split(",")
                        if (xy.size == 2) {
                            val nx = xy[0].toFloatOrNull()
                            val ny = xy[1].toFloatOrNull()
                            if (nx != null && ny != null) nx to ny else null
                        } else null
                    }
                    if (pts.size >= 2) {
                        val path = Path()
                        path.moveTo(boxRect.left + 6f + pts[0].first * drawW, topOffset + pts[0].second * drawH)
                        for (i in 1 until pts.size) {
                            path.lineTo(boxRect.left + 6f + pts[i].first * drawW, topOffset + pts[i].second * drawH)
                        }
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }
        }

        fun finishAndSave(context: Context, fileName: String): File {
            doc.finishPage(page)
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()
            return outFile
        }
    }

    fun exportInvoicePdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        client: Client?,
        isProforma: Boolean
    ) {
        val tf = loadTypeface(context)
        val w = PdfWriter(PdfDocument(), tf)
        val docType = if (isProforma) "پیش‌فاکتور خدمات ایمنی و بازرسی" else "صورتحساب رسمی فروش خدمات"
        w.drawHeader(
            workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            docType,
            "شماره: ${caseItem.caseNo} | تاریخ: ${caseItem.dateShamsi}"
        )
        w.drawKeyValueBox(
            listOf(
                "فروشنده" to "${workspace.name} (شناسه ملی: ${workspace.nid.ifBlank { "-" }} | تلفن: ${workspace.phone.ifBlank { "-" }})",
                "خریدار / کارفرما" to "${caseItem.clientName} (تلفن: ${client?.phone.orEmpty().ifBlank { "-" }})",
                "نشانی کارفرما" to (client?.addr.orEmpty().ifBlank { "-" }),
                "موضوع خدمت" to "${caseItem.serviceName} — ${caseItem.description}"
            )
        )
        w.drawSectionTitle("شرح اقلام صورتحساب")
        caseItem.lineItems.forEachIndexed { idx, li ->
            val lineTotal = li.qty * li.unitPrice
            w.drawParagraph(
                "${idx + 1}. ${li.description} — تعداد: ${ShamsiCalendar.formatPlainNumber(li.qty)} × مبلغ واحد: ${ShamsiCalendar.formatRial(li.unitPrice)} = جمع: ${ShamsiCalendar.formatRial(lineTotal)}"
            )
        }
        w.drawKeyValueBox(
            listOf(
                "جمع کل قبل از تخفیف" to ShamsiCalendar.formatRial(caseItem.subTotal),
                "تخفیف" to ShamsiCalendar.formatRial(caseItem.discount),
                "مبلغ خالص مشمول" to ShamsiCalendar.formatRial(caseItem.netAmount),
                "مالیات بر ارزش افزوده" to ShamsiCalendar.formatRial(caseItem.vatAmount),
                "جمع کل قابل پرداخت" to ShamsiCalendar.formatRial(caseItem.totalAmount()),
                "به حروف" to "${ShamsiCalendar.numberToPersianWords(caseItem.totalAmount().toLong())} ریال",
                "پرداخت‌شده تاکنون" to ShamsiCalendar.formatRial(caseItem.paidAmount),
                "مانده قابل پرداخت" to ShamsiCalendar.formatRial(caseItem.balanceDue())
            )
        )
        if (workspace.bankInfo.isNotBlank()) {
            w.drawSectionTitle("اطلاعات حساب بانکی و شرایط")
            w.drawParagraph("شماره حساب / شبا: ${workspace.bankInfo}")
        }
        if (workspace.terms.isNotBlank()) {
            w.drawParagraph(workspace.terms, w.mutedPaint)
        }
        val file = w.finishAndSave(context, "invoice_${caseItem.caseNo.replace("/", "-")}.pdf")
        shareFile(context, file, "application/pdf", "اشتراک‌گذاری $docType")
    }

    fun exportContractPdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        client: Client?
    ) {
        val tf = loadTypeface(context)
        val w = PdfWriter(PdfDocument(), tf)
        w.drawHeader(
            workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            "قرارداد ارائه خدمات ارزیابی، بازرسی ایمنی و آموزش",
            "شماره پرونده: ${caseItem.caseNo} | تاریخ: ${caseItem.dateShamsi}"
        )
        w.drawSectionTitle("ماده ۱: طرفین قرارداد")
        w.drawKeyValueBox(
            listOf(
                "کارفرما" to "${caseItem.clientName} (شماره ثبت/ملی: ${client?.nid.orEmpty().ifBlank { "-" }} | تلفن: ${client?.phone.orEmpty().ifBlank { "-" }})",
                "نشانی کارفرما" to (client?.addr.orEmpty().ifBlank { "-" }),
                "پیمانکار (مجری)" to "${workspace.name} (شناسه ملی: ${workspace.nid.ifBlank { "-" }} | مجوز: ${workspace.lic.ifBlank { "-" }})",
                "نشانی مجری" to workspace.addr.ifBlank { "-" }
            )
        )
        w.drawSectionTitle("ماده ۲: موضوع و مبلغ قرارداد")
        w.drawParagraph("موضوع قرارداد عبارت است از انجام خدمات ${caseItem.serviceName} (${caseItem.description}) مطابق استانداردهای ملی و بین‌المللی ایمنی.")
        w.drawParagraph("مبلغ کل قرارداد با احتساب مالیات بر ارزش افزوده برابر با ${ShamsiCalendar.formatRial(caseItem.totalAmount())} (${ShamsiCalendar.numberToPersianWords(caseItem.totalAmount().toLong())} ریال) است.")
        w.drawSectionTitle("ماده ۳: تعهدات طرفین")
        w.drawParagraph("۱. کارفرما متعهد به تأمین دسترسی ایمن به محل، تجهیزات و مدارک فنی مورد نیاز بازرسی است.\n۲. مجری متعهد است بازرسی را توسط کارشناس ذی‌صلاح و با تجهیزات کالیبره انجام داده و گزارش فنی/گواهینامه را صادر نماید.")
        if (workspace.terms.isNotBlank()) w.drawParagraph(workspace.terms, w.mutedPaint)

        w.ensureSpace(100f)
        val boxY = w.y + 8f
        w.drawSignatureBox("امضاء و مهر کارفرما", caseItem.clientSignature, RectF(MARGIN, boxY, PAGE_W / 2f - 10f, boxY + 80f))
        w.drawSignatureBox("امضاء و مهر مجری", caseItem.inspectorSignature, RectF(PAGE_W / 2f + 10f, boxY, PAGE_W - MARGIN, boxY + 80f))
        val file = w.finishAndSave(context, "contract_${caseItem.caseNo.replace("/", "-")}.pdf")
        shareFile(context, file, "application/pdf", "اشتراک‌گذاری قرارداد")
    }

    fun exportInspectionReportPdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        service: ServiceTemplate?
    ) {
        val tf = loadTypeface(context)
        val w = PdfWriter(PdfDocument(), tf)
        w.drawHeader(
            workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            service?.reportTitle?.ifBlank { "گزارش بازرسی فنی ایمنی" } ?: "گزارش بازرسی فنی ایمنی",
            "کد رهگیری: ${caseItem.trackingCode.ifBlank { caseItem.caseNo }} | اعتبار تا: ${caseItem.validUntilShamsi.ifBlank { "-" }}"
        )
        w.drawKeyValueBox(
            listOf(
                "کارفرما" to caseItem.clientName,
                "شماره پرونده" to caseItem.caseNo,
                "بازرس / کارشناس" to caseItem.expertName.ifBlank { "-" },
                "تاریخ بازدید" to "${caseItem.visitDateShamsi.ifBlank { caseItem.dateShamsi }}  |  GPS: ${caseItem.gpsCoords.ifBlank { "-" }}",
                "نتیجه نهایی بازرسی" to caseItem.overallResult.ifBlank { "در دست بررسی" }
            )
        )
        if (caseItem.specs.isNotEmpty()) {
            w.drawSectionTitle("مشخصات فنی تجهیز / محل")
            w.drawKeyValueBox(caseItem.specs.entries.map { it.key to it.value })
        }
        if (caseItem.testResults.isNotEmpty()) {
            w.drawSectionTitle("نتایج اندازه‌گیری و آزمون‌های فنی")
            caseItem.testResults.forEach { tr ->
                val valStr = if (tr.operator == "manual") tr.manualResult else "${tr.measured} ${tr.unit} (حد: ${tr.operator} ${tr.limit})"
                val status = tr.evaluate().ifBlank { "ثبت‌نشده" }
                w.drawParagraph("• ${tr.label}: $valStr — وضعیت: $status")
            }
        }
        if (caseItem.checklistAnswers.isNotEmpty()) {
            w.drawSectionTitle("خلاصه چک‌لیست انطباق ایمنی")
            caseItem.checklistAnswers.forEach { (k, ans) ->
                val note = caseItem.checklistNotes[k].orEmpty()
                val noteSuffix = if (note.isNotBlank()) " ($note)" else ""
                w.drawParagraph("• بند $k: $ans$noteSuffix")
            }
        }
        if (caseItem.inspectorNote.isNotBlank()) {
            w.drawSectionTitle("نظریه کارشناس و توصیه‌های اصلاحی")
            w.drawParagraph(caseItem.inspectorNote)
        }

        w.ensureSpace(115f)
        val boxY = w.y + 8f
        val qrBmp = QrHelper.generateQrBitmap(
            QrHelper.buildCertificateVerifyPayload(caseItem.trackingCode.ifBlank { caseItem.caseNo }, caseItem.caseNo),
            160
        )
        if (qrBmp != null) {
            w.canvas.drawBitmap(qrBmp, null, Rect(MARGIN.toInt(), boxY.toInt(), (MARGIN + 84).toInt(), (boxY + 84).toInt()), null)
        }
        w.drawSignatureBox("امضاء بازرس", caseItem.inspectorSignature, RectF(MARGIN + 96f, boxY, PAGE_W / 2f + 45f, boxY + 84f))
        w.drawSignatureBox("تأیید نماینده کارفرما", caseItem.clientSignature, RectF(PAGE_W / 2f + 55f, boxY, PAGE_W - MARGIN, boxY + 84f))
        val file = w.finishAndSave(context, "report_${caseItem.caseNo.replace("/", "-")}.pdf")
        shareFile(context, file, "application/pdf", "اشتراک‌گذاری گزارش فنی")
    }

    fun exportCourseCertificatePdf(
        context: Context,
        workspace: Workspace,
        course: TrainingCourse,
        attendee: CourseAttendee
    ) {
        val tf = loadTypeface(context)
        val w = PdfWriter(PdfDocument(), tf)
        w.drawHeader(
            workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            "گواهینامه پایان دوره آموزشی ایمنی و بهداشت کار",
            "شماره گواهینامه: ${attendee.certNo.ifBlank { course.courseCode }}"
        )
        w.drawSectionTitle("تأییدیه موفقیت در دوره آموزشی")
        w.drawParagraph(
            "بدین‌وسیله گواهی می‌شود سرکار خانم / جناب آقای «${attendee.name}» با کد ملی «${attendee.nationalId.ifBlank { "-" }}» از شرکت «${attendee.clientName.ifBlank { "آزاد" }}» دوره آموزشی «${course.title}» را به مدت ${ShamsiCalendar.formatPlainNumber(course.durationHours)} ساعت در تاریخ ${course.periodShamsi.ifBlank { ShamsiCalendar.todayShamsi() }} با موفقیت گذرانده‌اند."
        )
        w.drawKeyValueBox(
            listOf(
                "کد دوره" to course.courseCode,
                "مدرس دوره" to course.instructorName.ifBlank { "-" },
                "نمره آزمون نظری" to ShamsiCalendar.formatPlainNumber(attendee.theoryScore),
                "نمره ارزیابی عملی" to ShamsiCalendar.formatPlainNumber(attendee.practicalScore),
                "میانگین کل" to ShamsiCalendar.formatPlainNumber(attendee.totalScore()),
                "تاریخ صدور" to attendee.issuedDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() },
                "مدت اعتبار" to "${ShamsiCalendar.formatPlainNumber(course.validMonths.toDouble())} ماه"
            )
        )
        w.ensureSpace(110f)
        val qrBmp = QrHelper.generateQrBitmap(
            QrHelper.buildCertificateVerifyPayload(attendee.certNo.ifBlank { attendee.attendeeId }, course.courseCode),
            180
        )
        if (qrBmp != null) {
            w.canvas.drawBitmap(qrBmp, null, Rect(MARGIN.toInt(), w.y.toInt(), (MARGIN + 90).toInt(), (w.y + 90).toInt()), null)
        }
        w.drawRtlText("مهر و امضاء مرکز آموزش ${workspace.name}", w.h2Paint, 280f, PAGE_W - MARGIN - 280f, w.y + 30f)
        val file = w.finishAndSave(context, "cert_${attendee.certNo.ifBlank { attendee.name }.replace(" ", "_")}.pdf")
        shareFile(context, file, "application/pdf", "اشتراک‌گذاری گواهینامه")
    }
}

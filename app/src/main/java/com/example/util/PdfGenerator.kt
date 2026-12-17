package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CasePhoto
import com.example.model.Client
import com.example.model.CourseAttendee
import com.example.model.CoursePartyInvoice
import com.example.model.DocumentSealScope
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.ServiceTemplate
import com.example.model.TrainingCourse
import com.example.model.Workspace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    internal const val PAGE_W = 595
    internal const val PAGE_H = 842
    private const val LAND_W = 842
    private const val LAND_H = 595
    internal const val MARGIN = 30f
    internal const val REPORT_HEADER_HEIGHT_PT = 68f
    internal const val REPORT_SIDEBAR_MM = 24f
    internal const val REPORT_SIDEBAR_WIDTH_PT = REPORT_HEADER_HEIGHT_PT
    internal const val REPORT_SIDEBAR_GAP_PT = 8f
    private val archiveIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedTypeface: Typeface? = null

    @Volatile
    private var cachedHeaderLogo: Bitmap? = null

    private fun loadHeaderLogoBitmap(context: Context): Bitmap? {
        cachedHeaderLogo?.takeUnless { it.isRecycled }?.let { return it }
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_company_hse_logo_header)?.also {
                cachedHeaderLogo = it
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun formatInspectionReportFooter(workspace: Workspace): String =
        workspace.reportFooterContactText()

    internal fun resolveOverallResultDisplayAndColor(rawResult: String): Pair<String, Int?> {
        val trimmed = rawResult.trim()
        val display = when (trimmed.uppercase()) {
            "PASS" -> "تأیید و منطبق با استاندارد"
            "FAIL" -> "عدم انطباق / نیازمند اصلاح"
            "CONDITIONAL" -> "مشروط به رفع نقص"
            else -> trimmed.ifBlank { "در حال ارزیابی" }
        }
        val color = when {
            display.isBlank() || display == "-" || display.contains("در حال") -> null
            display.contains("عدم انطباق") ||
                display.contains("مردود") ||
                display.contains("نامنطبق") ||
                trimmed.contains("fail", ignoreCase = true) -> Color.rgb(185, 28, 28)
            display.contains("مشروط") ||
                trimmed.contains("conditional", ignoreCase = true) -> Color.rgb(180, 83, 9)
            display.contains("تأیید") ||
                display.contains("منطبق") ||
                display.contains("قبول") ||
                trimmed.contains("pass", ignoreCase = true) -> Color.rgb(4, 120, 87)
            else -> null
        }
        return display to color
    }

    internal fun computeSidebarSlotRects(
        sidebarRect: RectF,
        logoCount: Int,
        innerPadX: Float = 6f,
        innerPadY: Float = 6f
    ): List<RectF> {
        if (logoCount <= 0) return emptyList()
        val usableTop = sidebarRect.top + innerPadY
        val usableBottom = (sidebarRect.bottom - innerPadY).coerceAtLeast(usableTop + 12f)
        val usableH = usableBottom - usableTop
        val slotH = usableH / logoCount.toFloat()
        val slotPadY = minOf(6f, slotH * 0.08f)
        val left = (sidebarRect.left + innerPadX).coerceAtMost(sidebarRect.right - 4f)
        val right = (sidebarRect.right - innerPadX).coerceAtLeast(left + 4f)
        return (0 until logoCount).map { idx ->
            val top = usableTop + idx * slotH + slotPadY
            val bottom = (usableTop + (idx + 1) * slotH - slotPadY).coerceAtLeast(top + 4f)
            RectF(left, top, right, bottom)
        }
    }

    internal fun loadTypeface(context: Context): Typeface {
        cachedTypeface?.let { return it }
        return try {
            (ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT).also {
                cachedTypeface = it
            }
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    internal fun saveToArchiveAndShare(
        context: Context,
        workspaceName: String,
        relativeDirSegments: List<String>,
        organizedFileName: String,
        file: File,
        chooserTitle: String
    ) {
        val appCtx = context.applicationContext
        val bytesSnapshot = runCatching { file.readBytes() }.getOrNull()
        archiveIoScope.launch {
            val savedRes = if (bytesSnapshot != null && bytesSnapshot.isNotEmpty()) {
                FullArchiveExporter.saveLiveDocumentBytes(
                    context = appCtx,
                    workspaceName = workspaceName,
                    relativeDirSegments = relativeDirSegments,
                    fileName = organizedFileName,
                    mimeType = "application/pdf",
                    bytes = bytesSnapshot
                )
            } else {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = appCtx,
                    workspaceName = workspaceName,
                    relativeDirSegments = relativeDirSegments,
                    fileName = organizedFileName,
                    mimeType = "application/pdf",
                    sourceFile = file
                )
            }
            withContext(Dispatchers.Main) {
                savedRes.onSuccess { dest ->
                    Toast.makeText(
                        appCtx,
                        "فایل PDF در پوشه $dest ذخیره شد.",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        appCtx,
                        "خطا در ذخیره خودکار PDF: ${err.message ?: "بررسی دسترسی پوشه"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        Handler(Looper.getMainLooper()).post {
            try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(viewIntent))
                }
                context.startActivity(chooser)
            } catch (_: Exception) {
                Toast.makeText(context, "خطا در باز کردن نمایشگر PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    internal data class TableCell(
        val text: String,
        val weight: Float,
        val center: Boolean = false,
        val textColor: Int? = null,
        val bgColor: Int? = null,
        val bold: Boolean = false
    )

    internal class PortraitPdfWriter(
        val doc: PdfDocument,
        val tf: Typeface,
        val headerTitle: String,
        val headerSub: String,
        val headerMeta: String,
        val footerRef: String,
        val primaryColor: Int = Color.rgb(6, 57, 138),
        val accentGold: Int = Color.rgb(224, 109, 6),
        val dottedBackground: Boolean = false,
        val repeatFullHeader: Boolean = false,
        val showRightSidebar: Boolean = false,
        val rightSidebarLogos: List<Bitmap> = emptyList(),
        val headerLogo: Bitmap? = null
    ) {
        val contentLeft: Float = MARGIN
        val contentRight: Float = if (showRightSidebar) {
            PAGE_W - MARGIN - REPORT_SIDEBAR_WIDTH_PT - REPORT_SIDEBAR_GAP_PT
        } else {
            PAGE_W - MARGIN
        }
        val contentWidth: Float = contentRight - contentLeft
        private val sidebarLeft: Float = PAGE_W - MARGIN - REPORT_SIDEBAR_WIDTH_PT
        private val sidebarRight: Float = PAGE_W - MARGIN
        private val sidebarTop: Float = MARGIN + 74f

        var pageNum = 1
        var page: PdfDocument.Page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = MARGIN
        var protectedQrRect: RectF? = null

        val primaryFill = Paint().apply { color = primaryColor; style = Paint.Style.FILL }
        val darkSlateFill = Paint().apply { color = Color.rgb(15, 23, 42); style = Paint.Style.FILL }
        val goldFill = Paint().apply { color = accentGold; style = Paint.Style.FILL }
        val lightBgPaint = Paint().apply {
            color = if (dottedBackground) Color.argb(135, 248, 250, 252) else Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val sidebarBgPaint = Paint().apply {
            color = Color.rgb(252, 253, 255)
            style = Paint.Style.FILL
        }
        val sidebarDividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val zebraPaint = Paint().apply {
            color = if (dottedBackground) Color.argb(165, 241, 245, 249) else Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val strongBorderPaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }

        val whiteTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val whiteSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            textSize = 9.5f
            typeface = tf
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.2f
            typeface = tf
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.2f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 8.4f
            typeface = tf
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 7.8f
            typeface = tf
        }
        val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.8f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }

        private val footerTextWidth: Float = PAGE_W - MARGIN * 2
        private val footerReserveH: Float = run {
            val sample = ShamsiCalendar.toPersianDigits("$footerRef   |   صفحه ۹۹۹")
            val layout = StaticLayout.Builder.obtain(sample, 0, sample.length, footerPaint, footerTextWidth.toInt().coerceAtLeast(24))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.2f, 1.1f)
                .build()
            maxOf(22f, layout.height.toFloat() + 10f)
        }
        private val sidebarBottom: Float = PAGE_H - MARGIN - footerReserveH - 6f

        init {
            if (dottedBackground) drawDottedPatternBackground()
            drawFullPageHeader()
            if (showRightSidebar) drawRightSidebar()
        }

        private fun drawDottedPatternBackground() {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    38,
                    Color.red(primaryColor),
                    Color.green(primaryColor),
                    Color.blue(primaryColor)
                )
                style = Paint.Style.FILL
            }
            val step = 10f
            val dotRadius = 0.95f
            val startX = 8f
            val endX = PAGE_W - 8f
            val startY = 8f
            val endY = PAGE_H - 8f
            var rowIdx = 0
            var py = startY
            while (py <= endY) {
                val xOffset = if (rowIdx % 2 == 1) step / 2f else 0f
                var px = startX + xOffset
                while (px <= endX) {
                    canvas.drawCircle(px, py, dotRadius, dotPaint)
                    px += step
                }
                py += step
                rowIdx++
            }
        }

        private fun drawDottedSecurityOverlay() {
            val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(38, 15, 23, 42)
                style = Paint.Style.FILL
            }
            val step = 10f
            val dotRadius = 0.85f
            val startX = 13f
            val endX = PAGE_W - 8f
            val startY = 13f
            val endY = PAGE_H - 8f
            val qrSafe = protectedQrRect
            var rowIdx = 0
            var py = startY
            while (py <= endY) {
                val xOffset = if (rowIdx % 2 == 1) step / 2f else 0f
                var px = startX + xOffset
                while (px <= endX) {
                    val inQr = qrSafe != null && qrSafe.contains(px, py)
                    if (!inQr) {
                        canvas.drawCircle(px, py, dotRadius, overlayPaint)
                    }
                    px += step
                }
                py += step
                rowIdx++
            }
        }

        private fun drawFullPageHeader() {
            val headerW = PAGE_W - MARGIN * 2
            val logoBoxSize = 56f
            val logoPadRight = 6f
            val hasLogo = headerLogo != null
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + REPORT_HEADER_HEIGHT_PT), 8f, 8f, primaryFill)
            // Gold accent stripe
            canvas.drawRect(
                MARGIN + 10f,
                y + REPORT_HEADER_HEIGHT_PT - 5f,
                PAGE_W - MARGIN - 10f,
                y + REPORT_HEADER_HEIGHT_PT - 2f,
                goldFill
            )
            if (headerLogo != null) {
                val logoBounds = RectF(
                    PAGE_W - MARGIN - logoPadRight - logoBoxSize,
                    y + 4f,
                    PAGE_W - MARGIN - logoPadRight,
                    y + 4f + logoBoxSize
                )
                val dest = fitBitmapRect(headerLogo.width, headerLogo.height, logoBounds)
                canvas.drawBitmap(headerLogo, null, dest, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            }
            val textReserveRight = if (hasLogo) logoBoxSize + logoPadRight + 10f else 12f
            val textWidth = (headerW - 12f - textReserveRight).coerceAtLeast(100f)
            drawStaticRtl(headerTitle, whiteTitlePaint, textWidth, MARGIN + 12f, y + 8f)
            drawStaticRtl(headerSub, whiteSubPaint, textWidth, MARGIN + 12f, y + 30f)
            drawStaticRtl(headerMeta, whiteSubPaint, textWidth, MARGIN + 12f, y + 46f)
            y += REPORT_HEADER_HEIGHT_PT + 10f
        }

        private fun drawContinuationHeader() {
            val headerW = PAGE_W - MARGIN * 2
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 28f), 5f, 5f, darkSlateFill)
            drawStaticRtl("$headerTitle — $headerSub", whiteSubPaint, headerW - 18f, MARGIN + 9f, y + 7f)
            y += 36f
        }

        private fun drawRightSidebar() {
            if (!showRightSidebar) return
            val rect = RectF(sidebarLeft, sidebarTop, sidebarRight, sidebarBottom)
            canvas.drawRoundRect(rect, 6f, 6f, if (dottedBackground) lightBgPaint else sidebarBgPaint)
            canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            val logos = rightSidebarLogos
            if (logos.isEmpty()) return
            val innerPadY = 6f
            val usableTop = rect.top + innerPadY
            val usableH = (rect.bottom - innerPadY - usableTop).coerceAtLeast(12f)
            val slotH = usableH / logos.size.toFloat()
            val slots = computeSidebarSlotRects(rect, logos.size, innerPadX = 6f, innerPadY = innerPadY)
            val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            logos.forEachIndexed { idx, bmp ->
                val slotRect = slots.getOrNull(idx) ?: return@forEachIndexed
                if (idx > 0) {
                    val dividerY = usableTop + idx * slotH
                    canvas.drawLine(rect.left + 8f, dividerY, rect.right - 8f, dividerY, sidebarDividerPaint)
                }
                val dest = fitBitmapRect(bmp.width, bmp.height, slotRect)
                canvas.drawBitmap(bmp, null, dest, bmpPaint)
            }
        }

        private fun drawFooter() {
            val fy = PAGE_H - MARGIN - footerReserveH + 4f
            canvas.drawLine(MARGIN, fy, PAGE_W - MARGIN, fy, borderPaint)
            drawStaticRtl(
                "$footerRef   |   صفحه ${ShamsiCalendar.toPersianDigits(pageNum.toString())}",
                footerPaint,
                footerTextWidth,
                MARGIN,
                fy + 4f
            )
            if (dottedBackground) drawDottedSecurityOverlay()
        }

        fun pageBodyStartY(): Float =
            MARGIN + (if (repeatFullHeader) REPORT_HEADER_HEIGHT_PT + 10f else 36f)

        fun usableBodyHeight(): Float =
            (PAGE_H - MARGIN - footerReserveH - 4f - pageBodyStartY()).coerceAtLeast(100f)

        fun remainingBodyBottom(): Float =
            PAGE_H - MARGIN - footerReserveH - 6f

        fun startNewPage() {
            drawFooter()
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            y = MARGIN
            protectedQrRect = null
            if (dottedBackground) drawDottedPatternBackground()
            if (repeatFullHeader) drawFullPageHeader() else drawContinuationHeader()
            if (showRightSidebar) drawRightSidebar()
        }

        fun ensureSpace(needed: Float) {
            val bodyStart = pageBodyStartY()
            if (y > bodyStart + 1f && y + needed > PAGE_H - MARGIN - footerReserveH - 4f) {
                startNewPage()
            }
        }

        fun drawStaticRtl(text: String, paint: TextPaint, width: Float, xLeft: Float, yTop: Float): Float {
            val clean = ShamsiCalendar.toPersianDigits(text)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(12))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.5f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(xLeft, yTop)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawStaticLtrOrCenter(text: String, paint: TextPaint, width: Float, xLeft: Float, yTop: Float, center: Boolean): Float {
            val clean = ShamsiCalendar.toPersianDigits(text)
            val align = if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(12))
                .setTextDirection(if (center) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setAlignment(align)
                .setLineSpacing(1.5f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(xLeft, yTop)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawSectionHeading(title: String, minFollowingSpace: Float = 38f) {
            ensureSpace(34f + minFollowingSpace.coerceAtLeast(0f))
            y += 4f
            canvas.drawRect(contentRight - 4f, y + 2f, contentRight, y + 18f, primaryFill)
            val h = drawStaticRtl(title, sectionPaint, contentWidth - 12f, contentLeft, y)
            y += maxOf(h, 18f) + 3f
            canvas.drawLine(contentLeft, y, contentRight, y, borderPaint)
            y += 7f
        }

        fun measureParagraphBoxHeight(text: String, paint: TextPaint = bodyPaint, fillBox: Boolean = false): Float {
            val w = contentWidth - if (fillBox) 18f else 0f
            val clean = ShamsiCalendar.toPersianDigits(text)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, w.toInt().coerceAtLeast(20))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.2f)
                .build()
            return if (fillBox) layout.height + 20f else layout.height + 6f
        }

        fun drawParagraphBox(text: String, paint: TextPaint = bodyPaint, fillBox: Boolean = false) {
            val w = contentWidth - if (fillBox) 18f else 0f
            val clean = ShamsiCalendar.toPersianDigits(text)
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, w.toInt().coerceAtLeast(20))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.2f)
                .build()
            ensureSpace(layout.height + 16f)
            if (fillBox) {
                val r = RectF(contentLeft, y, contentRight, y + layout.height + 14f)
                canvas.drawRoundRect(r, 6f, 6f, lightBgPaint)
                canvas.drawRoundRect(r, 6f, 6f, borderPaint)
                canvas.save()
                canvas.translate(contentLeft + 9f, y + 7f)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 20f
            } else {
                canvas.save()
                canvas.translate(contentLeft, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 6f
            }
        }

        fun drawTwoColumnInfoGrid(
            pairs: List<Pair<String, String>>,
            valueColors: Map<String, Int> = emptyMap()
        ) {
            val filtered = pairs.filter { it.second.isNotBlank() }
            if (filtered.isEmpty()) return
            val totalW = contentWidth
            val colW = totalW / 2f
            val rows = filtered.chunked(2)

            fun buildCellSeq(label: String, value: String, valueColor: Int?): CharSequence {
                val prefix = ShamsiCalendar.toPersianDigits("$label: ")
                val valClean = ShamsiCalendar.toPersianDigits(value)
                if (valueColor == null) return "$prefix$valClean"
                return SpannableStringBuilder().apply {
                    append(prefix)
                    val start = length
                    append(valClean)
                    setSpan(ForegroundColorSpan(valueColor), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(StyleSpan(Typeface.BOLD), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }

            for ((idx, rowPair) in rows.withIndex()) {
                val rightItem = rowPair[0]
                val leftItem = rowPair.getOrNull(1)
                val rSeq = buildCellSeq(rightItem.first, rightItem.second, valueColors[rightItem.first])
                val lSeq: CharSequence = leftItem?.let {
                    buildCellSeq(it.first, it.second, valueColors[it.first])
                } ?: ""

                val rLayout = StaticLayout.Builder.obtain(rSeq, 0, rSeq.length, bodyPaint, (colW - 14f).toInt().coerceAtLeast(10))
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                val lLayout = StaticLayout.Builder.obtain(lSeq, 0, lSeq.length, bodyPaint, (colW - 14f).toInt().coerceAtLeast(10))
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                val rowH = maxOf(rLayout.height, lLayout.height).toFloat() + 10f
                ensureSpace(rowH + 4f)

                val bg = if (idx % 2 == 0) lightBgPaint else zebraPaint
                val rightRect = RectF(contentLeft + colW, y, contentRight, y + rowH)
                val leftRect = RectF(contentLeft, y, contentLeft + colW, y + rowH)
                canvas.drawRect(rightRect, bg)
                canvas.drawRect(rightRect, borderPaint)
                canvas.drawRect(leftRect, bg)
                canvas.drawRect(leftRect, borderPaint)

                canvas.save(); canvas.translate(contentLeft + colW + 7f, y + 5f); rLayout.draw(canvas); canvas.restore()
                if (lSeq.isNotEmpty()) {
                    canvas.save(); canvas.translate(contentLeft + 7f, y + 5f); lLayout.draw(canvas); canvas.restore()
                }
                y += rowH
            }
            y += 8f
        }

        /**
         * Draws a true RTL bordered table where cells[0] is placed on the RIGHT side.
         */
        fun drawRtlTable(headers: List<TableCell>, rows: List<List<TableCell>>) {
            if (headers.isEmpty()) return
            val totalW = contentWidth
            val sumWeights = headers.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)

            fun measureAndDrawRow(cells: List<TableCell>, isHeader: Boolean, rowIndex: Int) {
                val cellLayouts = cells.mapIndexed { idx, cell ->
                    val w = totalW * ((headers.getOrNull(idx)?.weight ?: cell.weight) / sumWeights)
                    val innerW = (w - 10f).toInt().coerceAtLeast(10)
                    val paint = when {
                        isHeader -> tableHeaderTextPaint
                        cell.textColor != null -> TextPaint(if (cell.bold) boldBodyPaint else bodyPaint).apply { color = cell.textColor }
                        cell.bold -> boldBodyPaint
                        else -> bodyPaint
                    }
                    val txt = ShamsiCalendar.toPersianDigits(cell.text)
                    val align = if (cell.center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
                    val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, paint, innerW)
                        .setTextDirection(TextDirectionHeuristics.RTL)
                        .setAlignment(align)
                        .setLineSpacing(1f, 1.12f)
                        .build()
                    Triple(w, layout, cell)
                }
                val rowH = (cellLayouts.maxOfOrNull { it.second.height } ?: 14).toFloat() + 10f
                ensureSpace(rowH + 2f)

                var xRight = contentRight
                for ((w, layout, cell) in cellLayouts) {
                    val xLeft = xRight - w
                    val cellRect = RectF(xLeft, y, xRight, y + rowH)
                    val fill = when {
                        isHeader -> primaryFill
                        cell.bgColor != null -> Paint().apply { color = cell.bgColor; style = Paint.Style.FILL }
                        rowIndex % 2 == 1 -> zebraPaint
                        else -> lightBgPaint
                    }
                    canvas.drawRect(cellRect, fill)
                    canvas.drawRect(cellRect, borderPaint)
                    canvas.save()
                    canvas.translate(xLeft + 5f, y + (rowH - layout.height) / 2f)
                    layout.draw(canvas)
                    canvas.restore()
                    xRight = xLeft
                }
                y += rowH
            }

            measureAndDrawRow(headers, isHeader = true, rowIndex = -1)
            rows.forEachIndexed { idx, row ->
                measureAndDrawRow(row, isHeader = false, rowIndex = idx)
            }
            y += 8f
        }

        fun drawSignatureBox(
            label: String,
            strokeData: String,
            boxRect: RectF,
            digitalSigBase64: String = "",
            useDigitalSig: Boolean = true
        ) {
            canvas.drawRoundRect(boxRect, 6f, 6f, lightBgPaint)
            canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)
            drawStaticRtl(label, mutedPaint, boxRect.width() - 12f, boxRect.left + 6f, boxRect.top + 5f)
            val topOffset = boxRect.top + 22f
            val drawH = (boxRect.height() - 26f).coerceAtLeast(10f)
            val drawW = (boxRect.width() - 12f).coerceAtLeast(10f)

            if (useDigitalSig && digitalSigBase64.isNotBlank()) {
                DigitalSealHelper.decodeSealBitmap(digitalSigBase64)?.let { sigBmp ->
                    val dest = fitBitmapRect(
                        sigBmp.width,
                        sigBmp.height,
                        RectF(boxRect.left + 8f, topOffset, boxRect.right - 8f, topOffset + drawH)
                    )
                    canvas.drawBitmap(sigBmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }

            if (strokeData.isNotBlank()) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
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

        fun finishAndSave(context: Context, fileName: String, targetFile: File? = null): File {
            drawFooter()
            doc.finishPage(page)
            val outFile = if (targetFile != null) {
                targetFile.parentFile?.mkdirs()
                targetFile
            } else {
                val dir = File(context.filesDir, "exports").apply { mkdirs() }
                File(dir, fileName)
            }
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()
            return outFile
        }
    }

    internal fun fitBitmapRect(bmpW: Int, bmpH: Int, bounds: RectF): RectF {
        if (bmpW <= 0 || bmpH <= 0) return bounds
        val bw = bounds.width().coerceAtLeast(1f)
        val bh = bounds.height().coerceAtLeast(1f)
        val ratio = minOf(bw / bmpW.toFloat(), bh / bmpH.toFloat())
        val dw = bmpW * ratio
        val dh = bmpH * ratio
        val left = bounds.centerX() - dw / 2f
        val top = bounds.centerY() - dh / 2f
        return RectF(left, top, left + dw, top + dh)
    }

    internal fun drawCompanyStamp(
        canvas: Canvas,
        tf: Typeface,
        cx: Float,
        cy: Float,
        radius: Float,
        companyName: String,
        licenseNo: String,
        stampColor: Int,
        stampImageBase64: String = "",
        useDigitalStamp: Boolean = true
    ) {
        if (useDigitalStamp && stampImageBase64.isNotBlank()) {
            val stampBmp = DigitalSealHelper.decodeSealBitmap(stampImageBase64)
            if (stampBmp != null) {
                val targetBounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                val dest = fitBitmapRect(stampBmp.width, stampBmp.height, targetBounds)
                canvas.drawBitmap(stampBmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                return
            }
        }

        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawCircle(cx, cy, radius, outer)
        canvas.drawCircle(cx, cy, radius - 5f, inner)
        canvas.drawCircle(cx, cy, radius - 14f, inner)

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            textSize = 7.8f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            textSize = 6.8f
            typeface = tf
        }
        val txt = ShamsiCalendar.toPersianDigits(companyName.ifBlank { "پرهام ایمن پرداز جنوب" })
        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, namePaint, (radius * 1.45f).toInt().coerceAtLeast(30))
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save()
        canvas.translate(cx - radius * 0.72f, cy - layout.height / 2f - 4f)
        layout.draw(canvas)
        canvas.restore()

        val licTxt = ShamsiCalendar.toPersianDigits(if (licenseNo.isNotBlank()) "مجوز: $licenseNo" else "تأیید رسمی مرکز")
        val licLayout = StaticLayout.Builder.obtain(licTxt, 0, licTxt.length, subPaint, (radius * 1.45f).toInt().coerceAtLeast(30))
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save()
        canvas.translate(cx - radius * 0.72f, cy + radius * 0.35f)
        licLayout.draw(canvas)
        canvas.restore()
    }

    internal fun drawScopedSealFooter(
        w: PortraitPdfWriter,
        workspace: Workspace,
        scope: DocumentSealScope,
        isProforma: Boolean = false,
        useDigitalStamp: Boolean = true,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        sellerSignerNameFallback: String = "",
        thirdSignerNameFallback: String = "",
        directorSignerNameFallback: String = "",
        clientSignerNameFallback: String = "",
        sellerTitleOverride: String? = null,
        clientTitleOverride: String? = null,
        thirdTitleOverride: String? = null,
        allowStamp: Boolean = true,
        allowSellerSig: Boolean = true,
        stampFallbackColor: Int = Color.rgb(6, 57, 138)
    ) {
        val sealConfig = InvoiceSealLayoutConfig.fromJson(workspace.invoiceLayoutJson).forScope(scope)
        val effectiveProforma = scope.showProformaOption && isProforma
        val (sealTop, sealBottom) = InvoiceSealRenderer.measureUnifiedDocumentBounds(
            scope = scope,
            config = sealConfig,
            workspace = workspace,
            isProforma = effectiveProforma,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = inspectorStrokeData,
            clientStrokeData = clientStrokeData,
            thirdStrokeData = thirdStrokeData,
            expertDigitalSigBase64 = expertDigitalSigBase64,
            clientDigitalSigBase64 = clientDigitalSigBase64,
            sellerSignerNameFallback = sellerSignerNameFallback,
            thirdSignerNameFallback = thirdSignerNameFallback,
            directorSignerNameFallback = directorSignerNameFallback,
            clientSignerNameFallback = clientSignerNameFallback,
            sellerTitleOverride = sellerTitleOverride,
            clientTitleOverride = clientTitleOverride,
            thirdTitleOverride = thirdTitleOverride,
            allowStamp = allowStamp,
            allowSellerSig = allowSellerSig
        )
        val visibleSealH = (sealBottom - sealTop).coerceAtLeast(0f)
        if (visibleSealH > 0f) {
            val sealScale = (w.contentWidth / InvoiceSealRenderer.FOOTER_W).coerceIn(0.5f, 1f)
            w.ensureSpace(visibleSealH * sealScale + 8f)
            val footerTop = w.y + 4f - sealTop * sealScale
            w.canvas.save()
            w.canvas.translate(w.contentLeft, footerTop)
            if (sealScale < 0.999f) {
                w.canvas.scale(sealScale, sealScale)
            }
            InvoiceSealRenderer.drawUnifiedDocumentFooter(
                canvas = w.canvas,
                tf = w.tf,
                originX = 0f,
                originY = 0f,
                scope = scope,
                config = sealConfig,
                workspace = workspace,
                isProforma = effectiveProforma,
                useDigitalStamp = useDigitalStamp,
                inspectorStrokeData = inspectorStrokeData,
                clientStrokeData = clientStrokeData,
                thirdStrokeData = thirdStrokeData,
                expertDigitalSigBase64 = expertDigitalSigBase64,
                clientDigitalSigBase64 = clientDigitalSigBase64,
                sellerSignerNameFallback = sellerSignerNameFallback,
                thirdSignerNameFallback = thirdSignerNameFallback,
                directorSignerNameFallback = directorSignerNameFallback,
                clientSignerNameFallback = clientSignerNameFallback,
                sellerTitleOverride = sellerTitleOverride,
                clientTitleOverride = clientTitleOverride,
                thirdTitleOverride = thirdTitleOverride,
                allowStamp = allowStamp,
                allowSellerSig = allowSellerSig,
                stampFallbackColor = stampFallbackColor,
                isEditorPreview = false
            )
            w.canvas.restore()
            w.y = footerTop + sealBottom * sealScale + 6f
        }
    }

    // ==================== 1. INVOICE / PROFORMA PDF ====================

    fun exportInvoicePdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        client: Client?,
        isProforma: Boolean,
        useDigitalStamp: Boolean = true,
        inspectorSigBase64: String = "",
        docTitleOverride: String? = null,
        fileNamePrefix: String = "invoice",
        buyerNidOverride: String = "",
        buyerPhoneOverride: String = "",
        silentOutputFile: File? = null,
        archiveSubDirsOverride: List<String>? = null,
        archiveFileNameOverride: String? = null
    ): File? {
        val tf = loadTypeface(context)
        val docType = docTitleOverride ?: if (isProforma) "پیش‌فاکتور خدمات ایمنی و بازرسی" else "صورتحساب رسمی فروش خدمات"
        val dateLabel = if (isProforma) {
            "تاریخ صدور: ${caseItem.dateShamsi}   |   اعتبار پیش‌فاکتور: ${caseItem.pfUntilShamsi.ifBlank { "-" }}"
        } else {
            "تاریخ فاکتور: ${caseItem.invoiceDateShamsi.ifBlank { caseItem.dateShamsi }}   |   سررسید: ${caseItem.invoiceDueShamsi.ifBlank { "-" }}"
        }
        val poMeta = if (caseItem.poNumber.isNotBlank()) "   |   شماره سفارش: ${caseItem.poNumber}" else ""
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = docType,
            headerMeta = "شماره: ${caseItem.caseNo}   |   $dateLabel$poMeta",
            footerRef = "${workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" }} • صورتحساب ${caseItem.caseNo}"
        )

        val resolvedBuyerNid = client?.nid?.ifBlank { buyerNidOverride } ?: buyerNidOverride
        val resolvedBuyerPhone = client?.phone?.ifBlank { buyerPhoneOverride } ?: buyerPhoneOverride
        w.drawSectionHeading("مشخصات فروشنده و خریدار")
        w.drawTwoColumnInfoGrid(
            listOf(
                "فروشنده" to workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                "شناسه ملی / اقتصادی فروشنده" to "${workspace.nid.ifBlank { "-" }} / ${workspace.eco.ifBlank { "-" }}",
                "تلفن و مجوز فروشنده" to "${workspace.phone.ifBlank { "-" }} | ${workspace.lic.ifBlank { "-" }}",
                "نشانی فروشنده" to workspace.addr.ifBlank { "-" },
                "خریدار / کارفرما" to caseItem.clientName,
                "کد / شناسه ملی و شماره ثبت" to "${resolvedBuyerNid.ifBlank { "-" }} / ${client?.reg.orEmpty().ifBlank { "-" }}",
                "تلفن و رابط خریدار" to "${resolvedBuyerPhone.ifBlank { "-" }} (${client?.contact.orEmpty().ifBlank { "-" }})",
                "نشانی خریدار" to client?.addr.orEmpty().ifBlank { "-" }
            )
        )

        w.drawSectionHeading("شرح اقلام کالا و خدمات (${ShamsiCalendar.toPersianDigits(caseItem.lineItems.size.toString())} ردیف)")
        val headers = listOf(
            TableCell("ردیف", 0.5f, center = true),
            TableCell("شرح کالا / خدمات", 2.5f),
            TableCell("تعداد", 0.65f, center = true),
            TableCell("واحد", 0.7f, center = true),
            TableCell("فی (ریال)", 1.2f, center = true),
            TableCell(ShamsiCalendar.toPersianDigits("مالیات ${workspace.vatPercent.toInt()}٪"), 1.0f, center = true),
            TableCell("جمع کل (ریال)", 1.45f, center = true)
        )
        val rows = caseItem.lineItems.mapIndexed { idx, li ->
            val lineGross = li.qty * li.unitPrice
            val rowVat = if (li.vatApplicable && workspace.vatPercent > 0.0) {
                kotlin.math.round(lineGross * workspace.vatPercent / 100.0)
            } else 0.0
            val vatText = if (li.vatApplicable) ShamsiCalendar.formatRial(rowVat, "") else "معاف"
            listOf(
                TableCell((idx + 1).toString(), 0.5f, center = true),
                TableCell(li.description, 2.5f),
                TableCell(ShamsiCalendar.formatPlainNumber(li.qty), 0.65f, center = true),
                TableCell(li.unit.ifBlank { "عدد" }, 0.7f, center = true),
                TableCell(ShamsiCalendar.formatRial(li.unitPrice, ""), 1.2f, center = true),
                TableCell(vatText, 1.0f, center = true),
                TableCell(ShamsiCalendar.formatRial(lineGross + rowVat, ""), 1.45f, center = true, bold = true)
            )
        }
        w.drawRtlTable(headers, rows)

        w.drawSectionHeading("جمع‌بندی مالی و وضعیت تسویه")
        val summaryGrid = mutableListOf(
            "جمع کل قبل از تخفیف" to ShamsiCalendar.formatRial(caseItem.subTotal),
            "تخفیف" to ShamsiCalendar.formatRial(caseItem.discount),
            "مبلغ خالص" to ShamsiCalendar.formatRial(caseItem.netAmount),
            ShamsiCalendar.toPersianDigits("مالیات بر ارزش افزوده (${workspace.vatPercent.toInt()}٪)") to ShamsiCalendar.formatRial(caseItem.vatAmount),
            "جمع کل قابل پرداخت" to ShamsiCalendar.formatRial(caseItem.totalAmount()),
            "پرداخت‌شده تاکنون" to ShamsiCalendar.formatRial(caseItem.paidAmount),
            "مانده قابل پرداخت" to ShamsiCalendar.formatRial(caseItem.balanceDue()),
            "مبلغ کل به حروف" to "${ShamsiCalendar.numberToPersianWords(caseItem.totalAmount().toLong())} ریال"
        )
        if (caseItem.poNumber.isNotBlank()) summaryGrid += "شماره سفارش / قرارداد" to caseItem.poNumber
        if (caseItem.paymentTerms.isNotBlank()) summaryGrid += "شرایط پرداخت" to caseItem.paymentTerms
        w.drawTwoColumnInfoGrid(summaryGrid)

        if (caseItem.payments.isNotEmpty()) {
            w.drawSectionHeading("سوابق پرداخت و واریزی‌های ثبت‌شده")
            val payHeaders = listOf(
                TableCell("ردیف", 0.6f, center = true),
                TableCell("تاریخ", 1.3f, center = true),
                TableCell("روش پرداخت", 2.0f),
                TableCell("شماره پیگیری", 1.6f, center = true),
                TableCell("مبلغ (ریال)", 1.8f, center = true)
            )
            val payRows = caseItem.payments.mapIndexed { idx, p ->
                listOf(
                    TableCell((idx + 1).toString(), 0.6f, center = true),
                    TableCell(p.dateShamsi, 1.3f, center = true),
                    TableCell(p.method, 2.0f),
                    TableCell(p.refNo.ifBlank { "-" }, 1.6f, center = true),
                    TableCell(ShamsiCalendar.formatRial(p.amount, ""), 1.8f, center = true, bold = true)
                )
            }
            w.drawRtlTable(payHeaders, payRows)
        }

        if (workspace.bankInfo.isNotBlank()) {
            w.drawParagraphBox("اطلاعات واریز وجه / شماره حساب و شبا:\n${workspace.bankInfo}", w.boldBodyPaint, fillBox = true)
        }
        val combinedNotes = buildList {
            if (caseItem.financialNote.isNotBlank()) add("توضیحات فاکتور: ${caseItem.financialNote}")
            if (workspace.terms.isNotBlank()) add(workspace.terms)
        }.joinToString("\n")
        if (combinedNotes.isNotBlank()) {
            w.drawParagraphBox("شرایط و توضیحات:\n$combinedNotes", w.mutedPaint, fillBox = false)
        }

        drawScopedSealFooter(
            w = w,
            workspace = workspace,
            scope = DocumentSealScope.INVOICE,
            isProforma = isProforma,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = caseItem.inspectorSignature,
            clientStrokeData = caseItem.clientSignature,
            expertDigitalSigBase64 = inspectorSigBase64,
            sellerSignerNameFallback = workspace.directorName,
            clientSignerNameFallback = caseItem.clientName.ifBlank { client?.name.orEmpty() }
        )

        val fileName = "${fileNamePrefix}_${caseItem.caseNo.replace("/", "-")}.pdf"
        val file = w.finishAndSave(context, fileName, silentOutputFile)
        if (silentOutputFile == null) {
            val subDirs = archiveSubDirsOverride ?: listOf(
                FullArchiveExporter.DIR_INSPECTION_CASES,
                FullArchiveExporter.caseFolderName(caseItem),
                FullArchiveExporter.DIR_CASE_FINANCE
            )
            val organizedName = archiveFileNameOverride ?: FullArchiveExporter.caseFinancialFileName(
                if (isProforma) caseItem.copy(stage = 0) else caseItem.copy(stage = maxOf(caseItem.stage, 1))
            )
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = subDirs,
                organizedFileName = organizedName,
                file = file,
                chooserTitle = "مشاهده / اشتراک‌گذاری $docType"
            )
        }
        return file
    }

    fun exportCourseInvoicePdf(
        context: Context,
        workspace: Workspace,
        course: TrainingCourse,
        client: Client?,
        useDigitalStamp: Boolean = true,
        instructorSigBase64: String = "",
        partyInvoice: CoursePartyInvoice? = null,
        attendee: CourseAttendee? = null,
        silentOutputFile: File? = null
    ): File? {
        val inv = partyInvoice ?: course.allInvoices().firstOrNull()
        val isProforma = (inv?.invoiceStage ?: course.invoiceStage) == 0
        val invNo = inv?.invoiceNo?.ifBlank { "TRN-${course.courseCode}" }
            ?: course.invoiceNo.ifBlank { "TRN-${course.courseCode}" }
        val buyerName = inv?.partyName?.ifBlank { client?.name ?: attendee?.name ?: "متقاضیان دوره ${course.title}" }
            ?: course.clientName.ifBlank { client?.name ?: "متقاضیان دوره ${course.title}" }
        val buyerNid = inv?.nationalId?.ifBlank { attendee?.nationalId ?: client?.nid.orEmpty() }
            ?: attendee?.nationalId.orEmpty()
        val buyerPhone = inv?.phone?.ifBlank { attendee?.phone ?: client?.phone.orEmpty() }
            ?: attendee?.phone.orEmpty()

        val projected = InspectionCase(
            caseNo = invNo,
            clientId = inv?.clientId ?: course.clientId,
            clientName = buyerName,
            serviceCode = course.courseCode,
            serviceName = course.title,
            stage = inv?.invoiceStage ?: course.invoiceStage,
            dateShamsi = course.periodShamsi.ifBlank { ShamsiCalendar.todayShamsi() },
            pfUntilShamsi = inv?.pfUntilShamsi ?: course.pfUntilShamsi,
            invoiceDateShamsi = inv?.invoiceDateShamsi ?: course.invoiceDateShamsi,
            invoiceDueShamsi = inv?.invoiceDueShamsi ?: course.invoiceDueShamsi,
            poNumber = inv?.poNumber ?: course.poNumber,
            paymentTerms = inv?.paymentTerms ?: course.paymentTerms,
            financialNote = inv?.financialNote ?: course.financialNote,
            lineItems = inv?.lineItems ?: course.lineItems,
            discount = inv?.discount ?: course.discount,
            subTotal = inv?.subTotal ?: course.subTotal,
            netAmount = inv?.netAmount ?: course.netAmount,
            vatAmount = inv?.vatAmount ?: course.vatAmount,
            paidAmount = inv?.paidAmount ?: course.paidAmount,
            payments = inv?.payments ?: course.payments
        )
        val archiveSubDirs = listOf(
            FullArchiveExporter.DIR_TRAINING_COURSES,
            FullArchiveExporter.courseFolderName(course),
            FullArchiveExporter.DIR_COURSE_INVOICES
        )
        val archiveFileName = FullArchiveExporter.courseInvoiceFileName(invNo, buyerName, projected.stage)
        return exportInvoicePdf(
            context = context,
            workspace = workspace,
            caseItem = projected,
            client = client,
            isProforma = isProforma,
            useDigitalStamp = useDigitalStamp,
            inspectorSigBase64 = instructorSigBase64,
            docTitleOverride = if (isProforma) "پیش‌فاکتور خدمات آموزشی ایمنی" else "صورتحساب رسمی دوره آموزشی",
            fileNamePrefix = "course_invoice",
            buyerNidOverride = buyerNid,
            buyerPhoneOverride = buyerPhone,
            silentOutputFile = silentOutputFile,
            archiveSubDirsOverride = archiveSubDirs,
            archiveFileNameOverride = archiveFileName
        )
    }

    // ==================== 2. CONTRACT PDF ====================

    fun exportContractPdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        client: Client?,
        useDigitalStamp: Boolean = true,
        inspectorSigBase64: String = "",
        silentOutputFile: File? = null
    ): File? {
        val tf = loadTypeface(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "قرارداد ارائه خدمات مهندسی، بازرسی ایمنی و آموزش",
            headerMeta = "شماره قرارداد/پرونده: ${caseItem.caseNo}   |   تاریخ: ${caseItem.dateShamsi}",
            footerRef = "${workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" }} • قرارداد ${caseItem.caseNo}"
        )
        w.drawSectionHeading("ماده ۱: مشخصات طرفین قرارداد")
        w.drawTwoColumnInfoGrid(
            listOf(
                "کارفرما" to caseItem.clientName,
                "شناسه ملی / شماره ثبت کارفرما" to "${client?.nid.orEmpty().ifBlank { "-" }} / ${client?.reg.orEmpty().ifBlank { "-" }}",
                "تلفن و نماینده کارفرما" to "${client?.phone.orEmpty().ifBlank { "-" }} (${client?.contact.orEmpty().ifBlank { "-" }})",
                "نشانی کارفرما" to client?.addr.orEmpty().ifBlank { "-" },
                "مجری (پیمانکار)" to workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                "شناسه ملی و پروانه صلاحیت" to "${workspace.nid.ifBlank { "-" }} | ${workspace.lic.ifBlank { "-" }}",
                "تلفن مجری" to workspace.phone.ifBlank { "-" },
                "نشانی مجری" to workspace.addr.ifBlank { "-" }
            )
        )
        w.drawSectionHeading("ماده ۲: موضوع و مبلغ قرارداد")
        w.drawParagraphBox(
            "موضوع قرارداد عبارت است از انجام خدمات تخصصی ${caseItem.serviceName} (${caseItem.description.ifBlank { "مطابق سفارش کارفرما" }}) بر اساس استانداردهای ملی ایران (ISIRI)، مقررات ملی ساختمان و دستورالعمل‌های ایمنی کار.\n" +
                "مبلغ کل قرارداد با احتساب مالیات بر ارزش افزوده برابر با ${ShamsiCalendar.formatRial(caseItem.totalAmount())} (${ShamsiCalendar.numberToPersianWords(caseItem.totalAmount().toLong())} ریال) تعیین می‌گردد.",
            fillBox = true
        )
        w.drawSectionHeading("ماده ۳: تعهدات طرفین و شرایط اجرا")
        w.drawParagraphBox(
            "۱. کارفرما متعهد به تأمین دسترسی ایمن به تجهیزات، مدارک فنی و همراهی نماینده مطلع در زمان بازدید میدانی است.\n" +
                "۲. مجری متعهد است عملیات بازرسی و آزمون را توسط کارشناس ذی‌صلاح و با ابزارهای دارای گواهی کالیبراسیون معتبر انجام داده و گزارش فنی/گواهینامه را با کد رهگیری QR صادر نماید.\n" +
                "۳. در صورت مشاهده موارد عدم انطباق ایمنی، گواهینامه نهایی پس از رفع نواقص و تأیید مجدد صادر خواهد شد."
        )
        if (workspace.terms.isNotBlank()) w.drawParagraphBox(workspace.terms, w.mutedPaint)

        drawScopedSealFooter(
            w = w,
            workspace = workspace,
            scope = DocumentSealScope.SERVICE_CONTRACT,
            isProforma = false,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = caseItem.inspectorSignature,
            clientStrokeData = caseItem.clientSignature,
            expertDigitalSigBase64 = inspectorSigBase64,
            sellerSignerNameFallback = workspace.directorName,
            clientSignerNameFallback = caseItem.clientName.ifBlank { client?.name.orEmpty() }
        )
        val fileName = "contract_${caseItem.caseNo.replace("/", "-")}.pdf"
        val file = w.finishAndSave(context, fileName, silentOutputFile)
        if (silentOutputFile == null) {
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_INSPECTION_CASES,
                    FullArchiveExporter.caseFolderName(caseItem),
                    FullArchiveExporter.DIR_CASE_FINANCE
                ),
                organizedFileName = FullArchiveExporter.caseContractFileName(caseItem),
                file = file,
                chooserTitle = "مشاهده / اشتراک‌گذاری قرارداد"
            )
        }
        return file
    }

    // ==================== 3. TECHNICAL INSPECTION REPORT & CERTIFICATE PDF ====================

    fun exportInspectionReportPdf(
        context: Context,
        workspace: Workspace,
        caseItem: InspectionCase,
        service: ServiceTemplate?,
        client: Client? = null,
        equipment: List<EquipmentItem> = emptyList(),
        photos: List<CasePhoto> = emptyList(),
        projectPlans: List<com.example.model.CaseProjectPlan> = emptyList(),
        workspaceLicenses: List<com.example.model.InspectionLicenseItem> = emptyList(),
        useDigitalStamp: Boolean = true,
        inspectorSigBase64: String = "",
        silentOutputFile: File? = null
    ): File? {
        val tf = loadTypeface(context)
        val isFailed = caseItem.overallResult.contains("عدم انطباق") ||
            caseItem.overallResult.contains("مردود") ||
            caseItem.overallResult.contains("نامنطبق") ||
            caseItem.overallResult.contains("FAIL", ignoreCase = true)
        val primaryCol = if (isFailed) Color.rgb(153, 27, 27) else Color.rgb(6, 57, 138)

        val sidebarLogoBitmaps = workspace.normalizedReportSidebarLogos()
            .mapNotNull { DigitalSealHelper.decodeSealBitmap(it) }

        val headerLogoBmp = loadHeaderLogoBitmap(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = service?.reportTitle?.ifBlank { "گزارش بازرسی فنی و گواهی ایمنی" } ?: "گزارش بازرسی فنی و گواهی ایمنی",
            headerMeta = "کد رهگیری: ${caseItem.trackingCode.ifBlank { caseItem.caseNo }}   |   صدور: ${caseItem.issuedDateShamsi.ifBlank { caseItem.dateShamsi }}   |   اعتبار تا: ${caseItem.validUntilShamsi.ifBlank { "-" }}",
            footerRef = formatInspectionReportFooter(workspace),
            primaryColor = primaryCol,
            dottedBackground = true,
            repeatFullHeader = true,
            showRightSidebar = true,
            rightSidebarLogos = sidebarLogoBitmaps,
            headerLogo = headerLogoBmp
        )

        val linkedAsset = equipment.firstOrNull { it.id == caseItem.equipmentId }
        val (overallDisplay, overallColor) = resolveOverallResultDisplayAndColor(caseItem.overallResult)
        w.drawSectionHeading("اطلاعات عمومی پرونده و نتیجه نهایی")
        w.drawTwoColumnInfoGrid(
            pairs = listOf(
                "کارفرما / بهره‌بردار" to caseItem.clientName,
                "نتیجه نهایی ارزیابی" to overallDisplay,
                "شماره پرونده" to caseItem.caseNo,
                "کارشناس / بازرس" to caseItem.expertName.ifBlank { "-" },
                "تاریخ بازدید میدانی" to caseItem.visitDateShamsi.ifBlank { caseItem.dateShamsi },
                "مختصات جغرافیایی (GPS)" to caseItem.gpsCoords.ifBlank { "-" },
                "تجهیز / دارایی مرتبط" to (linkedAsset?.let { "${it.name} (QR: ${it.qrCode})" } ?: "-"),
                "نشانی محل پروژه / بازرسی" to (caseItem.projectAddress.ifBlank { "-" })
            ),
            valueColors = overallColor?.let { mapOf("نتیجه نهایی ارزیابی" to it) } ?: emptyMap()
        )

        val nonBlankSpecs = caseItem.specs.entries.filter { it.value.isNotBlank() }
        if (nonBlankSpecs.isNotEmpty()) {
            w.drawSectionHeading("مشخصات فنی محل / تجهیز مورد بازرسی")
            val specPairs = nonBlankSpecs.map { (k, v) ->
                val lbl = when (k) {
                    "equipmentTag" -> "شناسه / کد تجهیز اصلی"
                    else -> service?.specFields?.firstOrNull { it.key == k }?.label ?: k
                }
                lbl to v
            }
            w.drawTwoColumnInfoGrid(specPairs)
        }

        val usedInstruments = equipment.filter { it.id in caseItem.instrumentIds }
        if (usedInstruments.isNotEmpty()) {
            w.drawSectionHeading("تجهیزات اندازه‌گیری کالیبره‌شده")
            w.drawRtlTable(
                headers = listOf(
                    TableCell("نام دستگاه اندازه‌گیری", 2.4f),
                    TableCell("مدل / سریال", 1.8f, center = true),
                    TableCell("کد QR", 1.2f, center = true),
                    TableCell("اعتبار کالیبراسیون", 1.2f, center = true)
                ),
                rows = usedInstruments.map { inst ->
                    listOf(
                        TableCell(inst.name, 2.4f),
                        TableCell(inst.modelSerial.ifBlank { "-" }, 1.8f, center = true),
                        TableCell(inst.qrCode, 1.2f, center = true),
                        TableCell(inst.calibrationExpiryShamsi.ifBlank { "-" }, 1.2f, center = true, bold = true)
                    )
                }
            )
        }

        val printableTests = com.example.model.InspectionReportFilter.printableTests(caseItem.testResults)
        if (printableTests.isNotEmpty()) {
            val hasTestIdentifiers = printableTests.any { it.identifier.isNotBlank() }
            w.drawSectionHeading("جدول نتایج اندازه‌گیری و آزمون‌های فنی")
            val testHeaders = if (hasTestIdentifiers) {
                listOf(
                    TableCell("#", 0.4f, center = true),
                    TableCell("عنوان آزمون / پارامتر", 1.95f),
                    TableCell("شناسه تجهیز", 1.15f, center = true),
                    TableCell("مقدار اندازه‌گیری", 1.15f, center = true),
                    TableCell("حد مجاز استاندارد", 1.15f, center = true),
                    TableCell("وضعیت", 0.85f, center = true)
                )
            } else {
                listOf(
                    TableCell("#", 0.45f, center = true),
                    TableCell("عنوان آزمون / پارامتر", 2.5f),
                    TableCell("مقدار اندازه‌گیری", 1.3f, center = true),
                    TableCell("حد مجاز استاندارد", 1.3f, center = true),
                    TableCell("وضعیت", 0.9f, center = true)
                )
            }
            w.drawRtlTable(
                headers = testHeaders,
                rows = printableTests.mapIndexed { idx, tr ->
                    val ev = tr.evaluate()
                    val statusColor = when (ev) {
                        "قبول" -> Color.rgb(4, 120, 87)
                        "مردود" -> Color.rgb(185, 28, 28)
                        else -> Color.rgb(100, 116, 139)
                    }
                    val statusBg = when (ev) {
                        "قبول" -> Color.rgb(220, 252, 231)
                        "مردود" -> Color.rgb(254, 226, 226)
                        else -> null
                    }
                    val measuredDisplay = if (tr.operator.equals("manual", ignoreCase = true)) {
                        ev.ifBlank { tr.manualResult.ifBlank { "-" } }
                    } else {
                        if (tr.measured.isBlank()) "-" else "${tr.measured} ${tr.unit}".trim()
                    }
                    val limitDisplay = if (tr.operator.equals("manual", ignoreCase = true)) {
                        tr.limit.ifBlank { "کنترل کیفی" }
                    } else {
                        "${tr.operator} ${tr.limit} ${tr.unit}".trim()
                    }
                    val labelWithNote = if (tr.note.isNotBlank()) {
                        "${tr.label}\nمحل/توضیح: ${tr.note.trim()}"
                    } else {
                        tr.label
                    }
                    if (hasTestIdentifiers) {
                        listOf(
                            TableCell((idx + 1).toString(), 0.4f, center = true),
                            TableCell(labelWithNote, 1.95f),
                            TableCell(tr.identifier.ifBlank { "-" }, 1.15f, center = true, bold = true),
                            TableCell(measuredDisplay, 1.15f, center = true, bold = true),
                            TableCell(limitDisplay, 1.15f, center = true),
                            TableCell(ev.ifBlank { "-" }, 0.85f, center = true, textColor = statusColor, bgColor = statusBg, bold = true)
                        )
                    } else {
                        listOf(
                            TableCell((idx + 1).toString(), 0.45f, center = true),
                            TableCell(labelWithNote, 2.5f),
                            TableCell(measuredDisplay, 1.3f, center = true, bold = true),
                            TableCell(limitDisplay, 1.3f, center = true),
                            TableCell(ev.ifBlank { "-" }, 0.9f, center = true, textColor = statusColor, bgColor = statusBg, bold = true)
                        )
                    }
                }
            )
        }

        val printableChecklist = com.example.model.InspectionReportFilter.printableChecklistEntries(caseItem.checklistAnswers)
        if (printableChecklist.isNotEmpty()) {
            w.drawSectionHeading("جدول چک‌لیست انطباق ایمنی")
            val itemLookup = service?.sections.orEmpty().flatMap { it.items }.associateBy { it.code }
            val orderedRows = printableChecklist.map { (code, rawAns) ->
                val ans = com.example.model.InspectionReportFilter.normalizeChecklistAnswer(rawAns)
                val def = itemLookup[code]
                val note = caseItem.checklistNotes[code].orEmpty()
                val textDesc = buildString {
                    if (def != null) {
                        append(def.text)
                        if (def.standardRef.isNotBlank()) append(" (${def.standardRef})")
                    } else {
                        append("بند بازرسی $code")
                    }
                    if (note.isNotBlank()) append("\nتوضیح: $note")
                }
                val (stColor, stBg) = when (ans) {
                    "منطبق" -> Color.rgb(4, 120, 87) to Color.rgb(220, 252, 231)
                    "نامنطبق" -> Color.rgb(185, 28, 28) to Color.rgb(254, 226, 226)
                    else -> Color.rgb(180, 83, 9) to Color.rgb(254, 243, 199)
                }
                listOf(
                    TableCell(code, 0.7f, center = true, bold = true),
                    TableCell(textDesc, 4.1f),
                    TableCell(ans, 1.1f, center = true, textColor = stColor, bgColor = stBg, bold = true)
                )
            }
            w.drawRtlTable(
                headers = listOf(
                    TableCell("کد", 0.7f, center = true),
                    TableCell("شرح بند و مرجع استاندارد", 4.1f),
                    TableCell("وضعیت انطباق", 1.1f, center = true)
                ),
                rows = orderedRows
            )
        }

        if (caseItem.inspectorNote.isNotBlank()) {
            val noteBoxH = w.measureParagraphBoxHeight(caseItem.inspectorNote, w.bodyPaint, fillBox = true)
            val maxFollowH = (w.usableBodyHeight() - 40f).coerceAtLeast(48f)
            w.drawSectionHeading("نظریه کارشناس و توصیه‌های اصلاحی", minFollowingSpace = noteBoxH.coerceAtMost(maxFollowH))
            w.drawParagraphBox(caseItem.inspectorNote, w.bodyPaint, fillBox = true)
        }

        // Field Evidence Photos (2-column grid with captions), decoded chunk-by-chunk to minimize memory pressure
        val photosWithData = photos.filter { it.thumbnailBase64.isNotBlank() }
        if (photosWithData.isNotEmpty()) {
            w.drawSectionHeading("مستندات تصویری بازرسی میدانی (${ShamsiCalendar.toPersianDigits(photosWithData.size.toString())} تصویر)")
            val cellW = (w.contentWidth - 12f) / 2f
            val imgH = 132f
            photosWithData.chunked(2).forEach { pair ->
                val decodedChunk = pair.mapNotNull { ph ->
                    val bmp = WatermarkedPhotoHelper.decodeBase64Bitmap(ph.thumbnailBase64, useCache = false)
                    if (bmp != null) ph to bmp else null
                }
                if (decodedChunk.isNotEmpty()) {
                    w.ensureSpace(imgH + 34f)
                    decodedChunk.forEachIndexed { colIdx, (ph, bmp) ->
                        try {
                            val left = if (colIdx == 0) w.contentRight - cellW else w.contentLeft
                            val frameRect = RectF(left, w.y, left + cellW, w.y + imgH + 24f)
                            w.canvas.drawRoundRect(frameRect, 6f, 6f, w.lightBgPaint)
                            w.canvas.drawRoundRect(frameRect, 6f, 6f, w.borderPaint)
                            w.canvas.drawBitmap(
                                bmp,
                                null,
                                Rect((left + 4f).toInt(), (w.y + 4f).toInt(), (left + cellW - 4f).toInt(), (w.y + imgH).toInt()),
                                null
                            )
                            val cap = "${ph.caption.ifBlank { ph.itemKey }} | ${ph.capturedAtShamsi}"
                            w.drawStaticRtl(cap, w.mutedPaint, cellW - 10f, left + 5f, w.y + imgH + 4f)
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                    w.y += imgH + 32f
                }
            }
        }

        if (workspace.terms.isNotBlank()) {
            w.drawParagraphBox(workspace.terms, w.mutedPaint, fillBox = false)
        }

        // Protected QR Authenticity Verification Strip + Customizable Seal & Signature Footer
        val qrBmp = QrHelper.generateQrBitmap(
            QrHelper.buildCertificateVerifyPayload(
                caseItem.trackingCode.ifBlank { caseItem.caseNo },
                caseItem.caseNo,
                workspace.effectiveExamPortalBaseUrl()
            ),
            200
        )
        val reportSealCfg = InvoiceSealLayoutConfig.fromJson(workspace.invoiceLayoutJson)
            .forScope(DocumentSealScope.INSPECTION_REPORT)
        var stampedOnCertStrip = false
        if (qrBmp != null) {
            w.ensureSpace(78f)
            val qrStripRect = RectF(w.contentLeft, w.y + 4f, w.contentRight, w.y + 72f)
            w.canvas.drawRoundRect(qrStripRect, 6f, 6f, w.lightBgPaint)
            w.canvas.drawRoundRect(qrStripRect, 6f, 6f, w.borderPaint)
            val qrBitmapRect = Rect((w.contentLeft + 8).toInt(), (w.y + 10).toInt(), (w.contentLeft + 64).toInt(), (w.y + 66).toInt())
            w.canvas.drawBitmap(qrBmp, null, qrBitmapRect, null)
            w.protectedQrRect = RectF(
                qrBitmapRect.left - 2f,
                qrBitmapRect.top - 2f,
                qrBitmapRect.right + 2f,
                qrBitmapRect.bottom + 2f
            )
            w.drawStaticRtl(
                "تأیید اصالت گواهی / گزارش فنی با اسکن QR Code",
                w.boldBodyPaint,
                w.contentWidth - 84f,
                w.contentLeft + 74f,
                w.y + 14f
            )
            w.drawStaticRtl(
                "کد رهگیری: ${caseItem.trackingCode.ifBlank { caseItem.caseNo }}   |   شماره پرونده: ${caseItem.caseNo}   |   اعتبار تا: ${caseItem.validUntilShamsi.ifBlank { "-" }}",
                w.mutedPaint,
                w.contentWidth - 84f,
                w.contentLeft + 74f,
                w.y + 34f
            )
            if (reportSealCfg.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) {
                InvoiceSealRenderer.drawStampOverlayOnRect(
                    canvas = w.canvas,
                    tf = w.tf,
                    targetRect = qrStripRect,
                    config = reportSealCfg,
                    workspace = workspace,
                    useDigitalStamp = useDigitalStamp,
                    stampFallbackColor = primaryCol
                )
                stampedOnCertStrip = true
            }
            w.y += 76f
        }
        drawScopedSealFooter(
            w = w,
            workspace = workspace,
            scope = DocumentSealScope.INSPECTION_REPORT,
            isProforma = false,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = caseItem.inspectorSignature,
            clientStrokeData = caseItem.clientSignature,
            expertDigitalSigBase64 = inspectorSigBase64,
            sellerSignerNameFallback = caseItem.expertName,
            thirdSignerNameFallback = workspace.techDirectorName,
            clientSignerNameFallback = caseItem.clientName.ifBlank { client?.name.orEmpty() },
            allowStamp = !stampedOnCertStrip,
            stampFallbackColor = primaryCol
        )

        val appendices = resolveInspectionReportAppendices(
            workspace = workspace,
            caseItem = caseItem,
            client = client,
            projectPlans = projectPlans,
            workspaceLicenses = workspaceLicenses
        )
        appendices.forEach { appx ->
            val bmp = WatermarkedPhotoHelper.decodeBase64Bitmap(appx.imageBase64, useCache = false)
                ?: DigitalSealHelper.decodeSealBitmap(appx.imageBase64)
                ?: return@forEach
            try {
                w.startNewPage()
                w.drawSectionHeading(appx.heading)
                if (appx.subtitle.isNotBlank()) {
                    val subH = w.drawStaticRtl(appx.subtitle, w.mutedPaint, w.contentWidth, w.contentLeft, w.y)
                    w.y += subH + 6f
                }
                val bottomLimit = w.remainingBodyBottom()
                if (bottomLimit - w.y >= 80f) {
                    val frameRect = RectF(w.contentLeft, w.y, w.contentRight, bottomLimit)
                    w.canvas.drawRoundRect(frameRect, 6f, 6f, w.lightBgPaint)
                    w.canvas.drawRoundRect(frameRect, 6f, 6f, w.borderPaint)
                    val innerBounds = RectF(
                        frameRect.left + 8f,
                        frameRect.top + 8f,
                        frameRect.right - 8f,
                        frameRect.bottom - 8f
                    )
                    val dest = fitBitmapRect(bmp.width, bmp.height, innerBounds)
                    w.canvas.drawBitmap(
                        bmp,
                        null,
                        dest,
                        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                    )
                    w.y = bottomLimit
                }
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }

        val fileName = "report_${caseItem.caseNo.replace("/", "-")}.pdf"
        val file = w.finishAndSave(context, fileName, silentOutputFile)
        if (silentOutputFile == null) {
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_INSPECTION_CASES,
                    FullArchiveExporter.caseFolderName(caseItem),
                    FullArchiveExporter.DIR_CASE_CERTIFICATES
                ),
                organizedFileName = FullArchiveExporter.inspectionCertFileName(caseItem),
                file = file,
                chooserTitle = "مشاهده / اشتراک‌گذاری گزارش فنی"
            )
        }
        return file
    }

    // ==================== 4. LUXURY LANDSCAPE TRAINING CERTIFICATE PDF (SINGLE & BATCH) ====================

    private fun drawCourseCertificatePage(
        context: Context,
        canvas: Canvas,
        tf: Typeface,
        workspace: Workspace,
        course: TrainingCourse,
        attendee: CourseAttendee,
        useDigitalStamp: Boolean,
        instructorSigBase64: String
    ) {
        CertificateRenderer.drawCertificate(
            canvas = canvas,
            targetW = LAND_W.toFloat(),
            targetH = LAND_H.toFloat(),
            tf = tf,
            workspace = workspace,
            course = course,
            attendee = attendee,
            useDigitalStamp = useDigitalStamp,
            instructorSigBase64 = instructorSigBase64,
            fontResolver = { fontKey -> CertificateFontManager.resolveTypeface(context, fontKey, tf) }
        )
    }

    fun exportCourseCertificatePdf(
        context: Context,
        workspace: Workspace,
        course: TrainingCourse,
        attendee: CourseAttendee,
        useDigitalStamp: Boolean = true,
        instructorSigBase64: String = "",
        silentOutputFile: File? = null
    ): File? {
        val tf = loadTypeface(context)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(LAND_W, LAND_H, 1).create())
        drawCourseCertificatePage(
            context = context,
            canvas = page.canvas,
            tf = tf,
            workspace = workspace,
            course = course,
            attendee = attendee,
            useDigitalStamp = useDigitalStamp,
            instructorSigBase64 = instructorSigBase64
        )
        doc.finishPage(page)

        val certNo = attendee.certNo.ifBlank { "${workspace.certPrefix}-${course.courseCode}" }
        val fileName = "cert_${certNo.replace("/", "-").replace(" ", "_")}.pdf"
        val outFile = if (silentOutputFile != null) {
            silentOutputFile.parentFile?.mkdirs()
            silentOutputFile
        } else {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            File(dir, fileName)
        }
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        if (silentOutputFile == null) {
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_TRAINING_COURSES,
                    FullArchiveExporter.courseFolderName(course),
                    FullArchiveExporter.DIR_COURSE_CERTS
                ),
                organizedFileName = FullArchiveExporter.courseCertFileName(certNo, attendee.name),
                file = outFile,
                chooserTitle = "مشاهده / اشتراک‌گذاری گواهینامه"
            )
        }
        return outFile
    }

    fun exportBatchCertificatesPdf(
        context: Context,
        workspace: Workspace,
        course: TrainingCourse,
        attendees: List<CourseAttendee>,
        useDigitalStamp: Boolean = true,
        instructorSigBase64: String = "",
        silentOutputFile: File? = null
    ): File? {
        val issuedList = attendees.filter { it.certNo.isNotBlank() }
        if (issuedList.isEmpty()) {
            if (silentOutputFile == null) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "ابتدا گواهینامه‌ها را برای فراگیران صادر کنید.", Toast.LENGTH_SHORT).show()
                }
            }
            return null
        }
        val tf = loadTypeface(context)
        val doc = PdfDocument()
        issuedList.forEachIndexed { idx, att ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(LAND_W, LAND_H, idx + 1).create())
            drawCourseCertificatePage(
                context = context,
                canvas = page.canvas,
                tf = tf,
                workspace = workspace,
                course = course,
                attendee = att,
                useDigitalStamp = useDigitalStamp,
                instructorSigBase64 = instructorSigBase64
            )
            doc.finishPage(page)
        }
        val fileName = "certs_${course.courseCode.replace("/", "-")}_all_${issuedList.size}.pdf"
        val outFile = if (silentOutputFile != null) {
            silentOutputFile.parentFile?.mkdirs()
            silentOutputFile
        } else {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            File(dir, fileName)
        }
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        if (silentOutputFile == null) {
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_TRAINING_COURSES,
                    FullArchiveExporter.courseFolderName(course),
                    FullArchiveExporter.DIR_COURSE_CERTS
                ),
                organizedFileName = FullArchiveExporter.courseBatchCertFileName(course.courseCode, issuedList.size),
                file = outFile,
                chooserTitle = "مشاهده / چاپ گروهی ${ShamsiCalendar.toPersianDigits(issuedList.size.toString())} گواهینامه"
            )
        }
        return outFile
    }

    // ==================== 5. COURSE ATTENDANCE & GRADES ROSTER PDF ====================

    fun exportCourseRosterPdf(
        context: Context,
        workspace: Workspace,
        course: TrainingCourse,
        useDigitalStamp: Boolean = true,
        instructorSigBase64: String = "",
        silentOutputFile: File? = null
    ): File? {
        val tf = loadTypeface(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "صورتجلسه حضور و غیاب، ارزیابی و نمرات دوره آموزشی",
            headerMeta = "کد دوره: ${course.courseCode}   |   تاریخ برگزاری: ${course.periodShamsi.ifBlank { ShamsiCalendar.todayShamsi() }}   |   مدت: ${ShamsiCalendar.formatPlainNumber(course.durationHours)} ساعت",
            footerRef = "${workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" }} • لیست دوره ${course.courseCode}"
        )

        w.drawSectionHeading("مشخصات کلی دوره آموزشی")
        w.drawTwoColumnInfoGrid(
            listOf(
                "عنوان دوره" to course.title,
                "مدرس تخصصی" to course.instructorName.ifBlank { "-" },
                "محل برگزاری" to course.location.ifBlank { "-" },
                "نصاب قبولی / سقف غیبت" to "${ShamsiCalendar.formatPlainNumber(course.minPassingScore)} از ۱۰۰ | ${course.maxAbsences} جلسه",
                "تعداد کل جلسات" to "${course.totalSessions} جلسه",
                "تعداد فراگیران" to "${course.attendees.size} نفر"
            )
        )

        w.drawSectionHeading("جدول حضور، نمرات و وضعیت صدور گواهینامه")
        val headers = listOf(
            TableCell("#", 0.45f, center = true),
            TableCell("نام فراگیر و کد ملی", 2.2f),
            TableCell("شرکت / کارفرما", 1.5f),
            TableCell("حضور", 0.75f, center = true),
            TableCell("نظری", 0.65f, center = true),
            TableCell("عملی", 0.65f, center = true),
            TableCell("کل", 0.65f, center = true),
            TableCell("شماره گواهی / وضعیت", 1.55f, center = true)
        )
        val rows = course.attendees.mapIndexed { idx, att ->
            val presentCount = (1..course.totalSessions).count { s ->
                att.attendanceBySession["s$s"] == true || att.attendanceBySession[s.toString()] == true
            }
            val avg = att.totalScore()
            val absCount = att.absenceCount(course.totalSessions)
            val eligible = avg >= course.minPassingScore && absCount <= course.maxAbsences && (!course.requirePaymentForCert || course.isAttendeeSettled(att))
            val statusTxt = when {
                att.certNo.isNotBlank() -> att.certNo
                eligible -> "واجد شرایط صدور"
                else -> "عدم احراز / بدهکار"
            }
            val (stColor, stBg) = when {
                att.certNo.isNotBlank() -> Color.rgb(4, 120, 87) to Color.rgb(220, 252, 231)
                eligible -> Color.rgb(180, 83, 9) to Color.rgb(254, 243, 199)
                else -> Color.rgb(185, 28, 28) to Color.rgb(254, 226, 226)
            }
            listOf(
                TableCell((idx + 1).toString(), 0.45f, center = true),
                TableCell("${att.name}\n${att.nationalId.ifBlank { "-" }}", 2.2f, bold = true),
                TableCell(att.clientName.ifBlank { "-" }, 1.5f),
                TableCell("$presentCount از ${course.totalSessions}", 0.75f, center = true),
                TableCell(ShamsiCalendar.formatPlainNumber(att.theoryScore), 0.65f, center = true),
                TableCell(ShamsiCalendar.formatPlainNumber(att.practicalScore), 0.65f, center = true),
                TableCell(ShamsiCalendar.formatPlainNumber(avg), 0.65f, center = true, bold = true),
                TableCell(statusTxt, 1.55f, center = true, textColor = stColor, bgColor = stBg, bold = true)
            )
        }
        w.drawRtlTable(headers, rows)

        drawScopedSealFooter(
            w = w,
            workspace = workspace,
            scope = DocumentSealScope.COURSE_ROSTER,
            isProforma = false,
            useDigitalStamp = useDigitalStamp,
            expertDigitalSigBase64 = instructorSigBase64,
            clientDigitalSigBase64 = instructorSigBase64,
            sellerSignerNameFallback = workspace.directorName,
            clientSignerNameFallback = course.instructorName
        )

        val fileName = "roster_${course.courseCode.replace("/", "-")}.pdf"
        val file = w.finishAndSave(context, fileName, silentOutputFile)
        if (silentOutputFile == null) {
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_TRAINING_COURSES,
                    FullArchiveExporter.courseFolderName(course),
                    FullArchiveExporter.DIR_COURSE_ROSTER
                ),
                organizedFileName = FullArchiveExporter.courseRosterFileName(course.courseCode),
                file = file,
                chooserTitle = "مشاهده / اشتراک‌گذاری صورتجلسه دوره"
            )
        }
        return file
    }

    // ==================== 6. PRINTABLE EQUIPMENT QR ASSET TAG CARDS PDF ====================

    fun exportEquipmentQrCardsPdf(
        context: Context,
        workspace: Workspace,
        items: List<EquipmentItem>,
        silentOutputFile: File? = null
    ): File? {
        if (items.isEmpty()) {
            if (silentOutputFile == null) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "تجهیزی برای چاپ برچسب ثبت نشده است.", Toast.LENGTH_SHORT).show()
                }
            }
            return null
        }
        val tf = loadTypeface(context)
        val doc = PdfDocument()
        val orgName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42); textSize = 10.5f; typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 8.5f; typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85); textSize = 8.2f; typeface = tf
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 57, 138); textSize = 8.4f; typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val headerBg = Paint().apply { color = Color.rgb(6, 57, 138); style = Paint.Style.FILL }
        val cardBg = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        val cardBorder = Paint().apply { color = Color.rgb(148, 163, 184); style = Paint.Style.STROKE; strokeWidth = 1f }

        val gap = 14f
        val cols = 2
        val rowsPerPage = 4
        val perPage = cols * rowsPerPage
        val cardW = (PAGE_W - MARGIN * 2 - gap) / 2f
        val cardH = (PAGE_H - MARGIN * 2 - gap * (rowsPerPage - 1)) / rowsPerPage

        fun drawBoxText(c: Canvas, text: String, paint: TextPaint, x: Float, y: Float, w: Float, center: Boolean = false) {
            val clean = ShamsiCalendar.toPersianDigits(text)
            val align = if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            val l = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, w.toInt().coerceAtLeast(10))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(align)
                .setLineSpacing(1f, 1.12f)
                .build()
            c.save()
            c.translate(x, y)
            l.draw(c)
            c.restore()
        }

        items.chunked(perPage).forEachIndexed { pageIdx, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIdx + 1).create())
            val canvas = page.canvas
            chunk.forEachIndexed { i, eq ->
                val r = i / cols
                val c = i % cols
                val left = if (c == 0) PAGE_W - MARGIN - cardW else MARGIN
                val top = MARGIN + r * (cardH + gap)
                val rect = RectF(left, top, left + cardW, top + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, cardBg)
                canvas.drawRoundRect(rect, 8f, 8f, cardBorder)

                // Top header band
                val headRect = RectF(left, top, left + cardW, top + 24f)
                canvas.drawRoundRect(headRect, 8f, 8f, headerBg)
                canvas.drawRect(left, top + 14f, left + cardW, top + 24f, headerBg)
                drawBoxText(canvas, orgName, orgPaint, left + 8f, top + 5f, cardW - 16f, center = false)

                // QR on left inside card
                val qrSize = 96f
                val qrPayload = QrHelper.buildEquipmentQrPayload(eq.qrCode)
                val qrBmp = QrHelper.generateQrBitmap(qrPayload, 220)
                if (qrBmp != null) {
                    canvas.drawBitmap(
                        qrBmp,
                        null,
                        Rect((left + 10f).toInt(), (top + 32f).toInt(), (left + 10f + qrSize).toInt(), (top + 32f + qrSize).toInt()),
                        null
                    )
                }
                drawBoxText(canvas, eq.qrCode, codePaint, left + 6f, top + 132f, qrSize + 8f, center = true)

                // Info on right inside card
                val infoX = left + qrSize + 18f
                val infoW = cardW - qrSize - 26f
                drawBoxText(canvas, eq.name, titlePaint, infoX, top + 32f, infoW, center = false)
                val meta = buildString {
                    appendLine("نوع: ${eq.kindEnum().labelFa}")
                    if (eq.modelSerial.isNotBlank()) appendLine("سریال/مدل: ${eq.modelSerial}")
                    if (eq.clientName.isNotBlank()) appendLine("بهره‌بردار: ${eq.clientName}")
                    if (eq.locationTag.isNotBlank()) appendLine("محل: ${eq.locationTag}")
                    if (eq.calibrationExpiryShamsi.isNotBlank()) appendLine("کالیبراسیون تا: ${eq.calibrationExpiryShamsi}")
                    if (eq.lastInspectionDate.isNotBlank()) append("آخرین بازرسی: ${eq.lastInspectionDate}")
                }
                drawBoxText(canvas, meta.trimEnd(), metaPaint, infoX, top + 64f, infoW, center = false)
            }
            doc.finishPage(page)
        }

        val fileName = "qr_tags_${ShamsiCalendar.todayShamsi().replace("/", "-")}.pdf"
        val outFile = if (silentOutputFile != null) {
            silentOutputFile.parentFile?.mkdirs()
            silentOutputFile
        } else {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            File(dir, fileName)
        }
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        if (silentOutputFile == null) {
            val todaySafe = ShamsiCalendar.todayShamsi().replace("/", "-")
            saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_EQUIPMENT_QR),
                organizedFileName = "برچسب‌های_QR_تجهیزات_$todaySafe.pdf",
                file = outFile,
                chooserTitle = "چاپ برچسب‌های QR تجهیزات"
            )
        }
        return outFile
    }

    internal data class ReportAppendixPage(
        val heading: String,
        val subtitle: String,
        val imageBase64: String
    )

    internal fun resolveInspectionReportAppendices(
        workspace: Workspace,
        caseItem: InspectionCase,
        client: Client? = null,
        projectPlans: List<com.example.model.CaseProjectPlan> = emptyList(),
        workspaceLicenses: List<com.example.model.InspectionLicenseItem> = emptyList()
    ): List<ReportAppendixPage> {
        val list = mutableListOf<ReportAppendixPage>()
        if (caseItem.includeProjectPlanInReport) {
            val planSub = "شماره پرونده: ${caseItem.caseNo}   |   کارفرما: ${caseItem.clientName.ifBlank { client?.name.orEmpty() }}"
            val combinedPlans = buildList {
                if (caseItem.projectPlanImageBase64.isNotBlank()) {
                    add(caseItem.projectPlanTitle.trim() to caseItem.projectPlanImageBase64)
                }
                projectPlans
                    .filter { it.includeInReport && it.imageBase64.isNotBlank() }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                    .forEach { add(it.title.trim() to it.imageBase64) }
            }
            combinedPlans.forEachIndexed { idx, (rawTitle, b64) ->
                val heading = if (combinedPlans.size == 1) {
                    rawTitle.ifBlank { "پیوست: نقشه پروژه و پلان اجرایی" }
                } else {
                    val idxFa = ShamsiCalendar.toPersianDigits((idx + 1).toString())
                    if (rawTitle.isNotBlank()) "پیوست $idxFa: $rawTitle" else "پیوست $idxFa: نقشه پروژه و پلان اجرایی"
                }
                list += ReportAppendixPage(
                    heading = heading,
                    subtitle = planSub,
                    imageBase64 = b64
                )
            }
        }
        if (workspace.includeLicenseInInspectionReport && caseItem.includeCompanyLicenseInReport) {
            val combinedLicenses = buildList {
                if (workspace.inspectionLicenseImageBase64.isNotBlank()) {
                    add(
                        Triple(
                            "",
                            workspace.lic,
                            workspace.inspectionLicenseImageBase64
                        )
                    )
                }
                workspaceLicenses
                    .filter { it.includeInReport && it.imageBase64.isNotBlank() }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                    .forEach {
                        add(
                            Triple(
                                it.title.trim(),
                                it.licenseNo.trim().ifBlank { workspace.lic },
                                it.imageBase64
                            )
                        )
                    }
            }
            combinedLicenses.forEachIndexed { idx, (rawTitle, licNo, b64) ->
                val heading = when {
                    combinedLicenses.size == 1 && rawTitle.isBlank() ->
                        "پیوست: مجوز فعالیت و گواهینامه صلاحیت شرکت بازرسی"
                    combinedLicenses.size == 1 ->
                        "پیوست: $rawTitle"
                    else -> {
                        val idxFa = ShamsiCalendar.toPersianDigits((idx + 1).toString())
                        val totFa = ShamsiCalendar.toPersianDigits(combinedLicenses.size.toString())
                        val label = rawTitle.ifBlank { "مجوز فعالیت و گواهینامه صلاحیت شرکت بازرسی" }
                        "پیوست پایانی ($idxFa از $totFa): $label"
                    }
                }
                val licSub = buildString {
                    append(workspace.name.ifBlank { "شرکت بازرسی فنی" })
                    if (licNo.isNotBlank()) {
                        append("   |   شماره پروانه / گواهینامه صلاحیت: $licNo")
                    }
                }
                list += ReportAppendixPage(
                    heading = heading,
                    subtitle = licSub,
                    imageBase64 = b64
                )
            }
        }
        return list
    }
}

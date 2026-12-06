package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.model.CertElementKey
import com.example.model.CertElementSpec
import com.example.model.CertificateLayoutConfig
import com.example.model.CourseAttendee
import com.example.model.TrainingCourse
import com.example.model.Workspace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object CertificateRenderer {

    const val PAGE_W = 842f
    const val PAGE_H = 595f

    private var cachedQrPayload: String = ""
    private var cachedQrBitmap: Bitmap? = null
    private var cachedStampB64: String = ""
    private var cachedStampBitmap: Bitmap? = null
    private var cachedDirSigB64: String = ""
    private var cachedDirSigBitmap: Bitmap? = null
    private var cachedTechSigB64: String = ""
    private var cachedTechSigBitmap: Bitmap? = null
    private var cachedInstSigB64: String = ""
    private var cachedInstSigBitmap: Bitmap? = null

    private fun getCachedQr(payload: String): Bitmap? {
        if (payload != cachedQrPayload || cachedQrBitmap == null) {
            cachedQrPayload = payload
            cachedQrBitmap = QrHelper.generateQrBitmap(payload, 220)
        }
        return cachedQrBitmap
    }

    private fun getCachedStamp(b64: String): Bitmap? {
        if (b64.isBlank()) return null
        if (b64 != cachedStampB64 || cachedStampBitmap == null) {
            cachedStampB64 = b64
            cachedStampBitmap = DigitalSealHelper.decodeSealBitmap(b64)
        }
        return cachedStampBitmap
    }

    private fun getCachedDirSig(b64: String): Bitmap? {
        if (b64.isBlank()) return null
        if (b64 != cachedDirSigB64 || cachedDirSigBitmap == null) {
            cachedDirSigB64 = b64
            cachedDirSigBitmap = DigitalSealHelper.decodeSealBitmap(b64)
        }
        return cachedDirSigBitmap
    }

    private fun getCachedTechSig(b64: String): Bitmap? {
        if (b64.isBlank()) return null
        if (b64 != cachedTechSigB64 || cachedTechSigBitmap == null) {
            cachedTechSigB64 = b64
            cachedTechSigBitmap = DigitalSealHelper.decodeSealBitmap(b64)
        }
        return cachedTechSigBitmap
    }

    private fun getCachedInstSig(b64: String): Bitmap? {
        if (b64.isBlank()) return null
        if (b64 != cachedInstSigB64 || cachedInstSigBitmap == null) {
            cachedInstSigB64 = b64
            cachedInstSigBitmap = DigitalSealHelper.decodeSealBitmap(b64)
        }
        return cachedInstSigBitmap
    }

    fun drawCertificate(
        canvas: Canvas,
        targetW: Float,
        targetH: Float,
        tf: Typeface,
        workspace: Workspace,
        course: TrainingCourse,
        attendee: CourseAttendee,
        useDigitalStamp: Boolean,
        instructorSigBase64: String,
        layoutOverride: CertificateLayoutConfig? = null,
        selectedKey: CertElementKey? = null,
        isEditorPreview: Boolean = false,
        fontResolver: (String) -> Typeface = { tf }
    ) {
        if (targetW <= 0f || targetH <= 0f) return
        val templateTheme = course.templateStyle.uppercase().ifBlank { "BLACK_GOLD" }
        val config = layoutOverride ?: CertificateLayoutConfig.resolveFor(
            courseJson = course.certLayoutJson,
            workspaceDefaultJson = workspace.defaultCertLayoutJson,
            templateStyle = templateTheme
        )
        fun elementTf(key: CertElementKey): Typeface =
            fontResolver(config.effectiveFontKey(key))

        canvas.save()
        canvas.scale(targetW / PAGE_W, targetH / PAGE_H)

        when (templateTheme) {
            "BLACK_GOLD" -> drawBlackGoldBackground(canvas)
            else -> drawClassicVariantBackground(canvas, templateTheme)
        }

        val isBlackGold = templateTheme == "BLACK_GOLD"
        val primaryInk = when (templateTheme) {
            "BLACK_GOLD" -> Color.rgb(20, 20, 22)
            "MODERN" -> Color.rgb(15, 23, 42)
            "GOLD" -> Color.rgb(120, 53, 15)
            else -> Color.rgb(15, 118, 110)
        }
        val accentGold = Color.rgb(198, 146, 52)
        val darkInk = Color.rgb(24, 24, 27)
        val mutedInk = Color.rgb(82, 82, 91)

        val orgName = workspace.name.ifBlank { "شرکت پرهام ایمن پرداز جنوب" }
        val certNo = attendee.certNo.ifBlank { "${workspace.certPrefix}-${course.courseCode}" }
        val issueDate = attendee.issuedDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() }
        val expiryDate = ShamsiCalendar.addMonthsShamsi(issueDate, course.validMonths)

        fun drawTextInBox(
            text: String,
            paint: TextPaint,
            x: Float,
            y: Float,
            w: Float,
            align: Layout.Alignment
        ): Float {
            val clean = ShamsiCalendar.toPersianDigits(text)
            val l = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, w.toInt().coerceAtLeast(24))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(align)
                .setLineSpacing(2f, 1.22f)
                .build()
            canvas.save()
            canvas.translate(x, y)
            l.draw(canvas)
            canvas.restore()
            return l.height.toFloat()
        }

        fun drawScaledElement(key: CertElementKey, block: (CertElementSpec) -> Unit) {
            val spec = config.spec(key)
            if (!spec.visible) return
            val cx = spec.x * PAGE_W
            val cy = spec.y * PAGE_H
            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(spec.scale, spec.scale)
            block(spec)
            canvas.restore()

            if (selectedKey == key) {
                val hw = key.baseHalfW * PAGE_W * spec.scale
                val hh = key.baseHalfH * PAGE_H * spec.scale
                val box = RectF(cx - hw, cy - hh, cx + hw, cy + hh)
                val selFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(26, 212, 161, 75)
                    style = Paint.Style.FILL
                }
                val selStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(212, 140, 24)
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                    pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
                }
                val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(212, 140, 24)
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(box, 8f, 8f, selFill)
                canvas.drawRoundRect(box, 8f, 8f, selStroke)
                listOf(
                    box.left to box.top,
                    box.right to box.top,
                    box.left to box.bottom,
                    box.right to box.bottom
                ).forEach { (hx, hy) ->
                    canvas.drawCircle(hx, hy, 5f, handlePaint)
                }
            }
        }

        // 1. EN_TITLE ("CERTIFICATE")
        drawScaledElement(CertElementKey.EN_TITLE) { spec ->
            val enText = spec.customText.ifBlank { "CERTIFICATE" }
            val customKey = config.effectiveFontKey(CertElementKey.EN_TITLE)
            val enBaseTf = if (customKey.isBlank()) Typeface.SERIF else elementTf(CertElementKey.EN_TITLE)
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBlackGold) Color.rgb(20, 20, 22) else primaryInk
                textSize = 38f
                typeface = Typeface.create(enBaseTf, Typeface.NORMAL)
                letterSpacing = 0.24f
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            val baselineY = -(fm.ascent + fm.descent) / 2f
            canvas.drawText(enText, 0f, baselineY, paint)
        }

        // 2. FA_SUBTITLE
        drawScaledElement(CertElementKey.FA_SUBTITLE) { spec ->
            val subText = spec.customText.ifBlank {
                if (isBlackGold) "گواهینامه پایان دوره آموزشی تخصصی" else "گواهینامه پایان دوره آموزشی تخصصی ایمنی و HSE"
            }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBlackGold) Color.rgb(122, 86, 24) else primaryInk
                textSize = 18.5f
                typeface = Typeface.create(elementTf(CertElementKey.FA_SUBTITLE), Typeface.BOLD)
            }
            drawTextInBox(subText, paint, -200f, -15f, 400f, Layout.Alignment.ALIGN_CENTER)
        }

        // 3. COMPANY_HEADER
        drawScaledElement(CertElementKey.COMPANY_HEADER) { spec ->
            val onDarkBand = !isBlackGold && (spec.y * PAGE_H) in 40f..112f
            val headerTxt = spec.customText.ifBlank {
                buildString {
                    append(orgName)
                    if (workspace.lic.isNotBlank()) append("  |  مجوز مرکز: ${workspace.lic}")
                    append("\nشماره سریال گواهینامه: $certNo")
                }
            }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (onDarkBand) Color.WHITE else mutedInk
                textSize = 10.6f
                typeface = Typeface.create(elementTf(CertElementKey.COMPANY_HEADER), Typeface.BOLD)
            }
            drawTextInBox(headerTxt, paint, -215f, -20f, 430f, Layout.Alignment.ALIGN_CENTER)
        }

        // 4. ATTENDEE_NAME (independent & editable name text)
        drawScaledElement(CertElementKey.ATTENDEE_NAME) { spec ->
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 21f
                typeface = Typeface.create(elementTf(CertElementKey.ATTENDEE_NAME), Typeface.BOLD)
            }
            val nameDisplay = CertificateLayoutConfig.renderAttendeeName(spec.customText, attendee.name)
            drawTextInBox(nameDisplay, namePaint, -205f, -14f, 410f, Layout.Alignment.ALIGN_CENTER)
        }

        // 4b. NAME_DIVIDER_LINE (independent movable/scalable/customizable divider bar)
        drawScaledElement(CertElementKey.NAME_DIVIDER_LINE) { spec ->
            val styleKey = spec.customText.uppercase()
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                when (styleKey) {
                    "SOLID_DARK" -> {
                        color = Color.rgb(39, 39, 42)
                        strokeWidth = 2.4f
                    }
                    "DASHED" -> {
                        color = if (isBlackGold) Color.rgb(184, 139, 64) else primaryInk
                        strokeWidth = 2.1f
                        pathEffect = DashPathEffect(floatArrayOf(11f, 6f), 0f)
                    }
                    else -> {
                        shader = LinearGradient(
                            -195f, 0f, 195f, 0f,
                            intArrayOf(
                                Color.rgb(184, 139, 64),
                                Color.rgb(232, 196, 108),
                                Color.rgb(184, 139, 64)
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                        strokeWidth = 2.6f
                    }
                }
            }
            canvas.drawLine(-195f, 0f, 195f, 0f, barPaint)
        }

        // 5. BODY_TEXT (Editable main attestation text with dynamic placeholders)
        drawScaledElement(CertElementKey.BODY_TEXT) { spec ->
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(39, 39, 42)
                textSize = 11.4f
                typeface = elementTf(CertElementKey.BODY_TEXT)
            }
            val bodyText = CertificateLayoutConfig.renderBodyText(
                template = spec.customText,
                attendeeName = attendee.name,
                nationalId = attendee.nationalId,
                clientName = attendee.clientName,
                courseTitle = course.title,
                durationHoursText = ShamsiCalendar.formatPlainNumber(course.durationHours),
                periodOrDate = course.periodShamsi.ifBlank { issueDate },
                certNo = certNo,
                scoreText = "${ShamsiCalendar.formatPlainNumber(attendee.totalScore())}/۱۰۰"
            )
            drawTextInBox(bodyText, bodyPaint, -240f, -34f, 480f, Layout.Alignment.ALIGN_CENTER)
        }

        // 6. DETAILS_BAR (6-column weighted table with dynamic height to prevent overflow)
        drawScaledElement(CertElementKey.DETAILS_BAR) { _ ->
            val totalW = 498f
            val right = totalW / 2f
            val barTf = elementTf(CertElementKey.DETAILS_BAR)

            val headFill = Paint().apply {
                color = if (isBlackGold) Color.rgb(22, 22, 24) else primaryInk
                style = Paint.Style.FILL
            }
            val cellWhite = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
            val cellBorder = Paint().apply {
                color = if (isBlackGold) Color.rgb(208, 173, 102) else Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            val headTxtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBlackGold) Color.rgb(245, 222, 152) else Color.WHITE
                textSize = 9.0f
                typeface = Typeface.create(barTf, Typeface.BOLD)
            }
            val valTxtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 9.2f
                typeface = Typeface.create(barTf, Typeface.BOLD)
            }
            val cols = listOf(
                Triple("کد دوره", course.courseCode, 0.96f),
                Triple("ساعت آموزش", "${ShamsiCalendar.formatPlainNumber(course.durationHours)} ساعت", 0.86f),
                Triple("آزمون نظری", "${ShamsiCalendar.formatPlainNumber(attendee.theoryScore)}/۱۰۰", 0.82f),
                Triple("ارزیابی عملی", "${ShamsiCalendar.formatPlainNumber(attendee.practicalScore)}/۱۰۰", 0.84f),
                Triple("میانگین کل", "${ShamsiCalendar.formatPlainNumber(attendee.totalScore())}/۱۰۰", 0.82f),
                Triple("صدور / انقضاء", "$issueDate\nتا $expiryDate", 1.70f)
            )
            val totalWeight = cols.sumOf { it.third.toDouble() }.toFloat().coerceAtLeast(1f)

            data class MeasuredCol(
                val width: Float,
                val headLayout: StaticLayout,
                val valLayout: StaticLayout
            )

            val measured = cols.map { (label, value, weight) ->
                val colW = totalW * (weight / totalWeight)
                val innerW = (colW - 6f).toInt().coerceAtLeast(20)
                val cleanLabel = ShamsiCalendar.toPersianDigits(label)
                val cleanVal = ShamsiCalendar.toPersianDigits(value)
                val hLayout = StaticLayout.Builder.obtain(cleanLabel, 0, cleanLabel.length, headTxtPaint, innerW)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(1f, 1.08f)
                    .build()
                val vLayout = StaticLayout.Builder.obtain(cleanVal, 0, cleanVal.length, valTxtPaint, innerW)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(1f, 1.08f)
                    .build()
                MeasuredCol(colW, hLayout, vLayout)
            }

            val headH = maxOf(24f, (measured.maxOfOrNull { it.headLayout.height } ?: 14).toFloat() + 8f)
            val valH = maxOf(34f, (measured.maxOfOrNull { it.valLayout.height } ?: 16).toFloat() + 10f)
            val top = -(headH + valH) / 2f

            var xR = right
            measured.forEach { mCol ->
                val xL = xR - mCol.width
                canvas.drawRect(xL, top, xR, top + headH, headFill)
                canvas.drawRect(xL, top, xR, top + headH, cellBorder)
                canvas.save()
                canvas.clipRect(xL + 1f, top + 1f, xR - 1f, top + headH - 1f)
                canvas.translate(xL + 3f, top + (headH - mCol.headLayout.height) / 2f)
                mCol.headLayout.draw(canvas)
                canvas.restore()

                canvas.drawRect(xL, top + headH, xR, top + headH + valH, cellWhite)
                canvas.drawRect(xL, top + headH, xR, top + headH + valH, cellBorder)
                canvas.save()
                canvas.clipRect(xL + 1f, top + headH + 1f, xR - 1f, top + headH + valH - 1f)
                canvas.translate(xL + 3f, top + headH + (valH - mCol.valLayout.height) / 2f)
                mCol.valLayout.draw(canvas)
                canvas.restore()

                xR = xL
            }
        }

        // 7. QR_CODE
        drawScaledElement(CertElementKey.QR_CODE) { _ ->
            val qrBmp = getCachedQr(
                QrHelper.buildCertificateVerifyPayload(
                    certNo,
                    course.courseCode,
                    workspace.effectiveExamPortalBaseUrl()
                )
            )
            val box = RectF(-46f, -52f, 46f, 52f)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBlackGold) Color.rgb(198, 160, 88) else Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val qrCaption = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk; textSize = 8f; typeface = elementTf(CertElementKey.QR_CODE)
            }
            canvas.drawRoundRect(box, 7f, 7f, cardPaint)
            canvas.drawRoundRect(box, 7f, 7f, border)
            if (qrBmp != null) {
                canvas.drawBitmap(qrBmp, null, Rect(-38, -46, 38, 30), null)
            }
            drawTextInBox("استعلام اصالت آنلاین", qrCaption, -44f, 33f, 88f, Layout.Alignment.ALIGN_CENTER)
        }

        // 8. Signature lines & titles (completely detached from signature images)
        fun drawSignatureLineBlock(key: CertElementKey, defaultTitle: String, personName: String, customTitle: String) {
            val sigTf = elementTf(key)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(45, 45, 50)
                strokeWidth = 1.15f
            }
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk; textSize = 9.0f; typeface = Typeface.create(sigTf, Typeface.BOLD)
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk; textSize = 8.4f; typeface = sigTf
            }
            canvas.drawLine(-72f, -10f, 72f, -10f, linePaint)
            drawTextInBox(customTitle.ifBlank { defaultTitle }, labelPaint, -78f, -5f, 156f, Layout.Alignment.ALIGN_CENTER)
            drawTextInBox(personName, subPaint, -78f, 11f, 156f, Layout.Alignment.ALIGN_CENTER)
        }

        drawScaledElement(CertElementKey.INSTRUCTOR_SIG) { spec ->
            drawSignatureLineBlock(
                key = CertElementKey.INSTRUCTOR_SIG,
                defaultTitle = "مدرس تخصصی دوره",
                personName = course.instructorName.ifBlank { "هیأت علمی مرکز" },
                customTitle = spec.customText
            )
        }

        drawScaledElement(CertElementKey.TECH_DIRECTOR_SIG) { spec ->
            drawSignatureLineBlock(
                key = CertElementKey.TECH_DIRECTOR_SIG,
                defaultTitle = "مدیر فنی مرکز",
                personName = workspace.techDirectorName.ifBlank { "مسئول فنی" },
                customTitle = spec.customText
            )
        }

        drawScaledElement(CertElementKey.DIRECTOR_SIG) { spec ->
            drawSignatureLineBlock(
                key = CertElementKey.DIRECTOR_SIG,
                defaultTitle = "مدیریت و رئیس مرکز",
                personName = workspace.directorName.ifBlank { orgName },
                customTitle = spec.customText
            )
        }

        // 9. Standalone Signature Images (independently movable, NOT attached to lines/text)
        fun drawStandaloneSigImage(bmp: Bitmap?, placeholderLabel: String) {
            if (useDigitalStamp && bmp != null) {
                val dest = fitBitmapRect(bmp.width, bmp.height, RectF(-64f, -30f, 64f, 30f))
                canvas.drawBitmap(bmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            } else if (isEditorPreview) {
                val phStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(115, 110, 110, 120)
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
                }
                val phText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(145, 95, 95, 105)
                    textSize = 7.6f
                    typeface = tf
                }
                canvas.drawRoundRect(RectF(-56f, -20f, 56f, 20f), 6f, 6f, phStroke)
                drawTextInBox(placeholderLabel, phText, -54f, -7f, 108f, Layout.Alignment.ALIGN_CENTER)
            }
        }

        val resolvedInstructorSig = course.instructorSignatureBase64.ifBlank { instructorSigBase64 }
        drawScaledElement(CertElementKey.INSTRUCTOR_SIG_IMG) { _ ->
            drawStandaloneSigImage(getCachedInstSig(resolvedInstructorSig), "جایگاه امضای مدرس")
        }

        drawScaledElement(CertElementKey.TECH_DIRECTOR_SIG_IMG) { _ ->
            drawStandaloneSigImage(getCachedTechSig(workspace.techDirectorSignatureBase64), "جایگاه امضای مدیر فنی")
        }

        drawScaledElement(CertElementKey.DIRECTOR_SIG_IMG) { _ ->
            drawStandaloneSigImage(getCachedDirSig(workspace.directorSignatureBase64), "جایگاه امضای مدیریت")
        }

        // 10. COMPANY_STAMP (standalone movable)
        drawScaledElement(CertElementKey.COMPANY_STAMP) { _ ->
            drawSealAtOrigin(
                canvas = canvas,
                tf = tf,
                radius = 44f,
                companyName = orgName,
                licenseNo = workspace.lic,
                stampColor = if (isBlackGold) accentGold else primaryInk,
                stampBmp = if (useDigitalStamp) getCachedStamp(workspace.stampImageBase64) else null
            )
        }

        // Footer terms
        if (workspace.terms.isNotBlank()) {
            val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk; textSize = 8.2f; typeface = fontResolver(config.defaultFontKey)
            }
            val xStart = if (isBlackGold) 235f else 56f
            val wFoot = PAGE_W - xStart - 34f
            drawTextInBox(workspace.terms.replace("\n", " • "), footPaint, xStart, PAGE_H - 36f, wFoot, Layout.Alignment.ALIGN_CENTER)
        }

        canvas.restore()
    }

    private fun drawBlackGoldBackground(canvas: Canvas) {
        // Pure crisp white background
        canvas.drawRect(0f, 0f, PAGE_W, PAGE_H, Paint().apply { color = Color.WHITE })

        // Metallic outer gold frame along Top, Right, Bottom
        val borderThick = 13f
        val frameShader = LinearGradient(
            0f, 0f, PAGE_W, PAGE_H,
            intArrayOf(
                Color.rgb(174, 129, 44),
                Color.rgb(245, 217, 126),
                Color.rgb(206, 158, 60),
                Color.rgb(246, 223, 146),
                Color.rgb(162, 117, 36)
            ),
            floatArrayOf(0f, 0.28f, 0.52f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = frameShader; style = Paint.Style.FILL }
        // Top border
        canvas.drawRect(140f, 0f, PAGE_W, borderThick, framePaint)
        // Right border
        canvas.drawRect(PAGE_W - borderThick, 0f, PAGE_W, PAGE_H, framePaint)
        // Bottom border
        canvas.drawRect(140f, PAGE_H - borderThick, PAGE_W, PAGE_H, framePaint)

        // Soft cast shadow onto white paper behind the sweeping gold curve
        val shadowPath = Path().apply {
            moveTo(116f, 170f)
            cubicTo(94f, 325f, 142f, 470f, 268f, PAGE_H)
            lineTo(318f, PAGE_H)
            cubicTo(194f, 465f, 142f, 320f, 154f, 165f)
            close()
        }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                122f, 360f, 240f, 360f,
                Color.argb(46, 0, 0, 0),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(shadowPath, shadowPaint)

        // Charcoal secondary ribbon peeking at top-left and middle-left
        val charcoalPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(192f, 0f)
            cubicTo(118f, 145f, 70f, 295f, 134f, 455f)
            lineTo(205f, PAGE_H)
            lineTo(0f, PAGE_H)
            close()
        }
        canvas.drawPath(charcoalPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(46, 46, 48) })

        // Warm matte-gold sweeping curve from bottom up toward rosette seal
        val goldCurvePath = Path().apply {
            moveTo(106f, 195f)
            cubicTo(78f, 345f, 112f, 475f, 192f, PAGE_H)
            lineTo(254f, PAGE_H)
            cubicTo(154f, 470f, 112f, 342f, 128f, 192f)
            close()
        }
        val curveGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                100f, 210f, 230f, PAGE_H,
                intArrayOf(
                    Color.rgb(158, 126, 71),
                    Color.rgb(218, 187, 126),
                    Color.rgb(185, 148, 87)
                ),
                null,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(goldCurvePath, curveGoldPaint)

        // Subtle charcoal triangle slice between gold curve & obsidian wave near lower-left
        val innerGoldSlice = Path().apply {
            moveTo(108f, 222f)
            cubicTo(90f, 355f, 118f, 485f, 168f, PAGE_H)
            lineTo(222f, PAGE_H)
            cubicTo(148f, 482f, 108f, 352f, 122f, 222f)
            close()
        }
        canvas.drawPath(
            innerGoldSlice,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 110, 82, 34) }
        )

        // Deep obsidian black foreground curved sweep on far left
        val blackPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(154f, 0f)
            cubicTo(76f, 175f, 62f, 365f, 162f, PAGE_H)
            lineTo(0f, PAGE_H)
            close()
        }
        canvas.drawPath(blackPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 12, 14) })

        // Left Luxury Metallic Gold Scalloped Rosette Seal + Ribbons
        drawRosetteSeal(canvas, cx = 132f, cy = 160f, radius = 68f)

        // Top-right crisp minimalist architectural emblem
        drawTopRightEmblem(canvas, cx = 734f, cy = 48f)
    }

    private fun drawRosetteSeal(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        // Two angled V-notched ribbons hanging from bottom of seal
        fun drawRibbon(angleDeg: Float, offsetX: Float) {
            canvas.save()
            canvas.translate(cx + offsetX, cy + radius * 0.56f)
            canvas.rotate(angleDeg)
            val path = Path().apply {
                moveTo(-18f, 0f)
                lineTo(18f, 0f)
                lineTo(18f, 72f)
                lineTo(0f, 54f)
                lineTo(-18f, 72f)
                close()
            }
            val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    -18f, 0f, 18f, 72f,
                    intArrayOf(
                        Color.rgb(206, 158, 72),
                        Color.rgb(252, 236, 164),
                        Color.rgb(214, 169, 82)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val shadowRib = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 0, 0, 0) }
            canvas.save()
            canvas.translate(2f, 3f)
            canvas.drawPath(path, shadowRib)
            canvas.restore()
            canvas.drawPath(path, ribPaint)
            canvas.restore()
        }
        drawRibbon(24f, -20f)
        drawRibbon(-24f, 20f)

        // Scalloped outer badge (20 smooth rounded petals)
        val petals = 20
        val outerR = radius
        val valleyR = radius * 0.90f
        val scallopPath = Path()
        for (i in 0 until petals) {
            val a0 = (2.0 * PI * i / petals)
            val aMid = (2.0 * PI * (i + 0.5) / petals)
            val a1 = (2.0 * PI * (i + 1) / petals)
            val sx = cx + valleyR * cos(a0).toFloat()
            val sy = cy + valleyR * sin(a0).toFloat()
            val mx = cx + (outerR + 4.5f) * cos(aMid).toFloat()
            val my = cy + (outerR + 4.5f) * sin(aMid).toFloat()
            val ex = cx + valleyR * cos(a1).toFloat()
            val ey = cy + valleyR * sin(a1).toFloat()
            if (i == 0) scallopPath.moveTo(sx, sy)
            scallopPath.quadTo(mx, my, ex, ey)
        }
        scallopPath.close()

        val sweepColors = intArrayOf(
            Color.rgb(162, 114, 44),
            Color.rgb(249, 231, 158),
            Color.rgb(198, 146, 62),
            Color.rgb(138, 92, 32),
            Color.rgb(252, 238, 174),
            Color.rgb(186, 134, 54),
            Color.rgb(142, 96, 36),
            Color.rgb(245, 224, 146),
            Color.rgb(162, 114, 44)
        )
        val outerSweep = SweepGradient(cx, cy, sweepColors, null)
        canvas.drawPath(
            scallopPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = outerSweep; style = Paint.Style.FILL }
        )
        canvas.drawPath(
            scallopPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(122, 82, 24)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )

        // Embossed concentric bevel rings
        val bevelR = radius * 0.78f
        canvas.drawCircle(
            cx, cy, bevelR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(154, 106, 40) }
        )
        val innerSweep = SweepGradient(
            cx, cy,
            intArrayOf(
                Color.rgb(251, 235, 165),
                Color.rgb(174, 126, 52),
                Color.rgb(130, 86, 28),
                Color.rgb(250, 232, 158),
                Color.rgb(194, 144, 64),
                Color.rgb(138, 92, 32),
                Color.rgb(251, 235, 165)
            ),
            null
        ).apply {
            val m = Matrix()
            m.postRotate(35f, cx, cy)
            setLocalMatrix(m)
        }
        canvas.drawCircle(
            cx, cy, radius * 0.70f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = innerSweep }
        )
        canvas.drawCircle(
            cx, cy, radius * 0.70f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(126, 84, 24)
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        canvas.drawCircle(
            cx, cy, radius * 0.64f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 255, 244, 195)
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
            }
        )
    }

    private fun drawTopRightEmblem(canvas: Canvas, cx: Float, cy: Float) {
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 22, 24)
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 22, 24)
            style = Paint.Style.STROKE
            strokeWidth = 1.3f
        }
        // Center tall tower
        val centerTower = Path().apply {
            moveTo(cx - 5f, cy + 12f)
            lineTo(cx - 5f, cy - 14f)
            lineTo(cx + 4f, cy - 8f)
            lineTo(cx + 4f, cy + 12f)
            close()
        }
        canvas.drawPath(centerTower, ink)
        // Left smaller wing
        canvas.drawRect(cx - 11f, cy - 2f, cx - 6f, cy + 12f, ink)
        // Right lower wing
        canvas.drawRect(cx + 5f, cy - 4f, cx + 10f, cy + 12f, ink)
        // Subtle window stripes
        val winPaint = Paint().apply { color = Color.WHITE; strokeWidth = 0.9f }
        for (wy in -7..8 step 3) {
            canvas.drawLine(cx - 3f, cy + wy.toFloat(), cx + 2f, cy + wy.toFloat(), winPaint)
        }
        // Curved base horizon swoosh
        val baseArc = Path().apply {
            moveTo(cx - 17f, cy + 14f)
            quadTo(cx, cy + 9f, cx + 17f, cy + 14f)
        }
        canvas.drawPath(baseArc, stroke)
    }

    private fun drawClassicVariantBackground(canvas: Canvas, templateTheme: String) {
        val (primaryCol, secondaryCol, bgPaperCol) = when (templateTheme) {
            "MODERN" -> Triple(Color.rgb(15, 23, 42), Color.rgb(2, 132, 199), Color.rgb(248, 250, 252))
            "GOLD" -> Triple(Color.rgb(120, 53, 15), Color.rgb(217, 119, 6), Color.rgb(255, 253, 244))
            else -> Triple(Color.rgb(15, 118, 110), Color.rgb(217, 119, 6), Color.rgb(255, 252, 245))
        }
        canvas.drawRect(0f, 0f, PAGE_W, PAGE_H, Paint().apply { color = bgPaperCol })
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryCol; style = Paint.Style.STROKE; strokeWidth = 4f }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryCol; style = Paint.Style.STROKE; strokeWidth = 1.6f }
        val fineBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryCol; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        canvas.drawRect(20f, 20f, PAGE_W - 20f, PAGE_H - 20f, outerBorder)
        canvas.drawRect(28f, 28f, PAGE_W - 28f, PAGE_H - 28f, innerBorder)
        canvas.drawRect(33f, 33f, PAGE_W - 33f, PAGE_H - 33f, fineBorder)

        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryCol; style = Paint.Style.FILL }
        listOf(28f to 28f, (PAGE_W - 28f) to 28f, 28f to (PAGE_H - 28f), (PAGE_W - 28f) to (PAGE_H - 28f)).forEach { (x, y) ->
            canvas.drawCircle(x, y, 6f, cornerPaint)
        }
        canvas.drawRoundRect(RectF(46f, 42f, PAGE_W - 46f, 110f), 8f, 8f, Paint().apply { color = primaryCol })
        canvas.drawRect(56f, 104f, PAGE_W - 56f, 107f, cornerPaint)
    }

    private fun drawSealAtOrigin(
        canvas: Canvas,
        tf: Typeface,
        radius: Float,
        companyName: String,
        licenseNo: String,
        stampColor: Int,
        stampBmp: Bitmap?
    ) {
        if (stampBmp != null) {
            val dest = fitBitmapRect(
                stampBmp.width,
                stampBmp.height,
                RectF(-radius * 1.15f, -radius * 1.15f, radius * 1.15f, radius * 1.15f)
            )
            canvas.drawBitmap(stampBmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            return
        }
        canvas.save()
        canvas.rotate(-8f)
        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; style = Paint.Style.STROKE; strokeWidth = 2.4f; alpha = 215
        }
        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; style = Paint.Style.STROKE; strokeWidth = 1.1f; alpha = 205
        }
        val fillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; style = Paint.Style.FILL; alpha = 18
        }
        canvas.drawCircle(0f, 0f, radius, fillBg)
        canvas.drawCircle(0f, 0f, radius, outerRing)
        canvas.drawCircle(0f, 0f, radius - 5f, innerRing)
        canvas.drawCircle(0f, 0f, radius * 0.56f, innerRing)

        val topPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; textSize = 7.6f; typeface = Typeface.create(tf, Typeface.BOLD); alpha = 230
        }
        val centerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; textSize = 8.4f; typeface = Typeface.create(tf, Typeface.BOLD); alpha = 235
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor; textSize = 6.5f; typeface = tf; alpha = 210
        }
        val boxW = (radius * 1.55f).toInt().coerceAtLeast(30)
        val sealTopLabel = "مهر رسمی و تأییدیه"
        val lTop = StaticLayout.Builder.obtain(sealTopLabel, 0, sealTopLabel.length, topPaint, boxW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save(); canvas.translate(-boxW / 2f, -radius * 0.44f); lTop.draw(canvas); canvas.restore()

        val shortName = companyName.take(24)
        val lMid = StaticLayout.Builder.obtain(shortName, 0, shortName.length, centerPaint, boxW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save(); canvas.translate(-boxW / 2f, -lMid.height / 2f); lMid.draw(canvas); canvas.restore()

        val bot = if (licenseNo.isNotBlank()) ShamsiCalendar.toPersianDigits("مجوز: $licenseNo") else "HSE CERTIFIED"
        val lBot = StaticLayout.Builder.obtain(bot, 0, bot.length, subPaint, boxW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save(); canvas.translate(-boxW / 2f, radius * 0.25f); lBot.draw(canvas); canvas.restore()

        canvas.restore()
    }

    private fun fitBitmapRect(srcW: Int, srcH: Int, bounds: RectF): RectF {
        if (srcW <= 0 || srcH <= 0) return bounds
        val ratio = minOf(bounds.width() / srcW.toFloat(), bounds.height() / srcH.toFloat())
        val dw = srcW * ratio
        val dh = srcH * ratio
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        return RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)
    }

    fun hitTestElement(normX: Float, normY: Float, config: CertificateLayoutConfig): CertElementKey? {
        // Iterate in reverse visual priority so standalone movable stamps/signatures win over lines and background text
        val order = listOf(
            CertElementKey.COMPANY_STAMP,
            CertElementKey.DIRECTOR_SIG_IMG,
            CertElementKey.TECH_DIRECTOR_SIG_IMG,
            CertElementKey.INSTRUCTOR_SIG_IMG,
            CertElementKey.QR_CODE,
            CertElementKey.DIRECTOR_SIG,
            CertElementKey.TECH_DIRECTOR_SIG,
            CertElementKey.INSTRUCTOR_SIG,
            CertElementKey.NAME_DIVIDER_LINE,
            CertElementKey.ATTENDEE_NAME,
            CertElementKey.EN_TITLE,
            CertElementKey.FA_SUBTITLE,
            CertElementKey.COMPANY_HEADER,
            CertElementKey.DETAILS_BAR,
            CertElementKey.BODY_TEXT
        )
        return order.firstOrNull { key ->
            val s = config.spec(key)
            if (!s.visible) false
            else {
                val hw = key.baseHalfW * s.scale
                val hh = key.baseHalfH * s.scale
                normX in (s.x - hw)..(s.x + hw) && normY in (s.y - hh)..(s.y + hh)
            }
        }
    }
}

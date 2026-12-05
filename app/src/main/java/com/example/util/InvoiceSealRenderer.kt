package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealElementSpec
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.Workspace

/**
 * Shared WYSIWYG renderer for stamp and signature footer elements across all exported PDFs.
 */
object InvoiceSealRenderer {

    const val FOOTER_W = 535f
    const val FOOTER_H = 165f

    private const val HSE_NAVY = 0xFF06398A.toInt()
    private const val HSE_AMBER = 0xFFE06D06.toInt()

    /**
     * Returns (minTop, maxBottom) inside [0f .. FOOTER_H] actually occupied by visible elements
     * in exported PDF mode, preventing false page breaks caused by empty top/bottom margin padding.
     */
    fun measureVisibleVerticalBounds(
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        isProforma: Boolean,
        useDigitalStamp: Boolean,
        expertDigitalSigBase64: String = "",
        allowStamp: Boolean = true,
        allowSellerSig: Boolean = true
    ): Pair<Float, Float> {
        val sealsAllowed = useDigitalStamp && (!isProforma || config.showSealsOnProforma)
        val tops = mutableListOf<Float>()
        val bottoms = mutableListOf<Float>()

        InvoiceSealElementKey.entries.forEach { key ->
            val spec = config.spec(key)
            if (!spec.visible) return@forEach
            val cy = spec.y * FOOTER_H
            when (key) {
                InvoiceSealElementKey.SELLER_BOX,
                InvoiceSealElementKey.CLIENT_BOX,
                InvoiceSealElementKey.THIRD_BOX -> {
                    val hh = FOOTER_H * 0.27f * spec.scale
                    tops += cy - hh
                    bottoms += cy + hh
                }
                InvoiceSealElementKey.COMPANY_STAMP -> if (sealsAllowed && allowStamp) {
                    val r = 38f * spec.scale
                    tops += cy - r
                    bottoms += cy + r
                }
                InvoiceSealElementKey.SELLER_SIG_IMG -> if (sealsAllowed && allowSellerSig) {
                    val sig = resolveSellerSigBase64(config.sellerSigSource, workspace, expertDigitalSigBase64)
                    if (sig.isNotBlank()) {
                        val hh = FOOTER_H * 0.18f * spec.scale
                        tops += cy - hh
                        bottoms += cy + hh
                    }
                }
                InvoiceSealElementKey.TECH_SIG_IMG -> if (sealsAllowed && allowSellerSig) {
                    val sig = workspace.techDirectorSignatureBase64.ifBlank { expertDigitalSigBase64 }
                    if (sig.isNotBlank()) {
                        val hh = FOOTER_H * 0.18f * spec.scale
                        tops += cy - hh
                        bottoms += cy + hh
                    }
                }
            }
        }
        if (tops.isEmpty() || bottoms.isEmpty()) return 0f to 0f
        return tops.min() to bottoms.max()
    }

    fun drawFooter(
        canvas: Canvas,
        tf: Typeface,
        originX: Float,
        originY: Float,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        isProforma: Boolean,
        useDigitalStamp: Boolean,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        sellerFallbackTitle: String = "مهر و امضاء فروشنده / مجری",
        clientFallbackTitle: String = "تأیید و امضاء خریدار / کارفرما",
        thirdFallbackTitle: String = "تأیید واحد مالی / حسابداری",
        allowStamp: Boolean = true,
        allowSellerSig: Boolean = true,
        stampFallbackColor: Int = HSE_NAVY,
        selectedKey: InvoiceSealElementKey? = null,
        isEditorPreview: Boolean = false
    ) {
        val sealsAllowed = useDigitalStamp && (!isProforma || config.showSealsOnProforma)
        val compactBoxes = config.spec(InvoiceSealElementKey.THIRD_BOX).visible

        if (isEditorPreview) {
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(75, 148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
                pathEffect = DashPathEffect(floatArrayOf(3f, 5f), 0f)
            }
            canvas.drawRect(originX + 2f, originY + 2f, originX + FOOTER_W - 2f, originY + FOOTER_H - 2f, framePaint)
            canvas.drawLine(originX + FOOTER_W / 2f, originY + 2f, originX + FOOTER_W / 2f, originY + FOOTER_H - 2f, gridPaint)
            canvas.drawLine(originX + 2f, originY + FOOTER_H / 2f, originX + FOOTER_W - 2f, originY + FOOTER_H / 2f, gridPaint)
        }

        val drawOrder = listOf(
            InvoiceSealElementKey.SELLER_BOX,
            InvoiceSealElementKey.THIRD_BOX,
            InvoiceSealElementKey.CLIENT_BOX,
            InvoiceSealElementKey.COMPANY_STAMP,
            InvoiceSealElementKey.SELLER_SIG_IMG,
            InvoiceSealElementKey.TECH_SIG_IMG
        )

        drawOrder.forEach { key ->
            val spec = config.spec(key)
            if (!spec.visible) return@forEach

            val cx = originX + spec.x * FOOTER_W
            val cy = originY + spec.y * FOOTER_H

            when (key) {
                InvoiceSealElementKey.SELLER_BOX -> {
                    val box = boxRect(cx, cy, spec, compactBoxes)
                    val title = spec.customText.ifBlank { sellerFallbackTitle }
                    drawPartyBox(canvas, tf, box, title, spec.scale, inspectorStrokeData)
                }

                InvoiceSealElementKey.CLIENT_BOX -> {
                    val box = boxRect(cx, cy, spec, compactBoxes)
                    val title = spec.customText.ifBlank { clientFallbackTitle }
                    drawPartyBox(canvas, tf, box, title, spec.scale, clientStrokeData)
                    if (clientStrokeData.isBlank() && clientDigitalSigBase64.isNotBlank() && sealsAllowed) {
                        val sigBounds = RectF(
                            box.left + 10f,
                            box.top + 22f * spec.scale,
                            box.right - 10f,
                            box.bottom - 6f
                        )
                        drawSigImage(canvas, clientDigitalSigBase64, sigBounds, alpha = 255)
                    }
                }

                InvoiceSealElementKey.THIRD_BOX -> {
                    val box = boxRect(cx, cy, spec, compactBoxes = true)
                    val title = spec.customText.ifBlank { thirdFallbackTitle }
                    drawPartyBox(canvas, tf, box, title, spec.scale, thirdStrokeData)
                }

                InvoiceSealElementKey.COMPANY_STAMP -> {
                    if (sealsAllowed && allowStamp) {
                        val radius = 38f * spec.scale
                        drawStamp(
                            canvas = canvas,
                            tf = tf,
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            companyName = workspace.name,
                            licenseNo = workspace.lic,
                            stampImageBase64 = workspace.stampImageBase64,
                            useVectorFallback = true,
                            stampColorRgb = stampFallbackColor,
                            alpha = 255
                        )
                    } else if (isEditorPreview && key == selectedKey) {
                        val r = 38f * spec.scale
                        drawPlaceholderBox(
                            canvas = canvas,
                            tf = tf,
                            bounds = RectF(cx - r, cy - r, cx + r, cy + r),
                            label = if (!useDigitalStamp) "مهر (در پیش‌نمایش مخفی)" else "مهر در این سند خاموش است",
                            color = Color.rgb(100, 116, 139)
                        )
                    }
                }

                InvoiceSealElementKey.SELLER_SIG_IMG -> {
                    val sigB64 = resolveSellerSigBase64(config.sellerSigSource, workspace, expertDigitalSigBase64)
                    val bounds = sigRect(cx, cy, spec)
                    if (sealsAllowed && allowSellerSig) {
                        if (sigB64.isNotBlank()) {
                            drawSigImage(canvas, sigB64, bounds, alpha = 255)
                        } else if (isEditorPreview) {
                            drawPlaceholderBox(canvas, tf, bounds, "امضای اول / مدیریت", HSE_NAVY)
                        }
                    } else if (isEditorPreview && key == selectedKey) {
                        drawPlaceholderBox(
                            canvas = canvas,
                            tf = tf,
                            bounds = bounds,
                            label = if (!useDigitalStamp) "امضا مخفی" else "در این سند خاموش",
                            color = Color.rgb(100, 116, 139)
                        )
                    }
                }

                InvoiceSealElementKey.TECH_SIG_IMG -> {
                    val sigB64 = workspace.techDirectorSignatureBase64.ifBlank { expertDigitalSigBase64 }
                    val bounds = sigRect(cx, cy, spec)
                    if (sealsAllowed && allowSellerSig) {
                        if (sigB64.isNotBlank()) {
                            drawSigImage(canvas, sigB64, bounds, alpha = 255)
                        } else if (isEditorPreview) {
                            drawPlaceholderBox(canvas, tf, bounds, "امضای مدیر فنی / کارشناس", HSE_AMBER)
                        }
                    } else if (isEditorPreview && key == selectedKey) {
                        drawPlaceholderBox(
                            canvas = canvas,
                            tf = tf,
                            bounds = bounds,
                            label = if (!useDigitalStamp) "امضای فنی مخفی" else "در این سند خاموش",
                            color = Color.rgb(100, 116, 139)
                        )
                    }
                }
            }

            if (isEditorPreview && key == selectedKey) {
                val selRect = selectionBounds(cx, cy, key, spec, compactBoxes)
                val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = HSE_NAVY
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                }
                canvas.drawRoundRect(selRect, 6f, 6f, selPaint)
            }
        }
    }

    fun resolveSellerSigBase64(
        source: String,
        workspace: Workspace,
        expertSigBase64: String
    ): String = when (source) {
        "DIRECTOR" -> workspace.directorSignatureBase64
        "TECH_DIRECTOR" -> workspace.techDirectorSignatureBase64
        "EXPERT" -> expertSigBase64
        else -> workspace.directorSignatureBase64.ifBlank { expertSigBase64 }
    }

    private fun boxRect(cx: Float, cy: Float, spec: InvoiceSealElementSpec, compactBoxes: Boolean): RectF {
        val ratio = if (compactBoxes) 0.155f else 0.21f
        val hw = FOOTER_W * ratio * spec.scale
        val hh = FOOTER_H * 0.27f * spec.scale
        return RectF(cx - hw, cy - hh, cx + hw, cy + hh)
    }

    private fun sigRect(cx: Float, cy: Float, spec: InvoiceSealElementSpec): RectF {
        val hw = FOOTER_W * 0.115f * spec.scale
        val hh = FOOTER_H * 0.18f * spec.scale
        return RectF(cx - hw, cy - hh, cx + hw, cy + hh)
    }

    private fun selectionBounds(
        cx: Float,
        cy: Float,
        key: InvoiceSealElementKey,
        spec: InvoiceSealElementSpec,
        compactBoxes: Boolean
    ): RectF = when (key) {
        InvoiceSealElementKey.SELLER_BOX,
        InvoiceSealElementKey.CLIENT_BOX -> boxRect(cx, cy, spec, compactBoxes)
        InvoiceSealElementKey.THIRD_BOX -> boxRect(cx, cy, spec, compactBoxes = true)
        InvoiceSealElementKey.COMPANY_STAMP -> {
            val r = 38f * spec.scale + 4f
            RectF(cx - r, cy - r, cx + r, cy + r)
        }
        InvoiceSealElementKey.SELLER_SIG_IMG,
        InvoiceSealElementKey.TECH_SIG_IMG -> sigRect(cx, cy, spec)
    }

    private fun drawPartyBox(
        canvas: Canvas,
        tf: Typeface,
        boxRect: RectF,
        title: String,
        scale: Float,
        strokeData: String
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(boxRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = (8.2f * scale).coerceIn(6f, 15f)
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val labelW = (boxRect.width() - 10f).toInt().coerceAtLeast(24)
        val txt = ShamsiCalendar.toPersianDigits(title)
        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, titlePaint, labelW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(boxRect.left + 5f, boxRect.top + 5f * scale)
        layout.draw(canvas)
        canvas.restore()

        if (strokeData.isNotBlank()) {
            val topOffset = boxRect.top + 22f * scale
            val drawH = (boxRect.height() - 26f * scale).coerceAtLeast(10f)
            val drawW = (boxRect.width() - 12f).coerceAtLeast(10f)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                style = Paint.Style.STROKE
                strokeWidth = (2f * scale).coerceIn(1f, 3.5f)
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

    private fun drawStamp(
        canvas: Canvas,
        tf: Typeface,
        cx: Float,
        cy: Float,
        radius: Float,
        companyName: String,
        licenseNo: String,
        stampImageBase64: String,
        useVectorFallback: Boolean,
        stampColorRgb: Int,
        alpha: Int
    ) {
        val bmp = if (stampImageBase64.isNotBlank()) DigitalSealHelper.decodeSealBitmap(stampImageBase64) else null
        if (bmp != null) {
            val targetBounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            val dest = fitRect(bmp.width, bmp.height, targetBounds)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = alpha
            }
            canvas.drawBitmap(bmp, null, dest, paint)
            return
        }
        val stampColor = Color.argb(alpha, Color.red(stampColorRgb), Color.green(stampColorRgb), Color.blue(stampColorRgb))
        if (!useVectorFallback && alpha == 255) return

        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawCircle(cx, cy, radius, outer)
        canvas.drawCircle(cx, cy, (radius - 5f).coerceAtLeast(8f), inner)
        canvas.drawCircle(cx, cy, (radius - 13f).coerceAtLeast(4f), inner)

        val scaleRatio = (radius / 38f).coerceIn(0.55f, 1.8f)
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            textSize = 7.6f * scaleRatio
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            textSize = 6.5f * scaleRatio
            typeface = tf
        }
        val boxW = (radius * 1.45f).toInt().coerceAtLeast(24)
        val txt = ShamsiCalendar.toPersianDigits(companyName.ifBlank { "پرهام ایمن پرداز جنوب" })
        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, namePaint, boxW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(cx - radius * 0.72f, cy - layout.height / 2f - 4f * scaleRatio)
        layout.draw(canvas)
        canvas.restore()

        val licTxt = ShamsiCalendar.toPersianDigits(if (licenseNo.isNotBlank()) "مجوز: $licenseNo" else "تأیید رسمی مرکز")
        val licLayout = StaticLayout.Builder.obtain(licTxt, 0, licTxt.length, subPaint, boxW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(cx - radius * 0.72f, cy + radius * 0.34f)
        licLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawSigImage(canvas: Canvas, base64: String, bounds: RectF, alpha: Int) {
        val bmp = DigitalSealHelper.decodeSealBitmap(base64) ?: return
        val dest = fitRect(bmp.width, bmp.height, bounds)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            this.alpha = alpha
        }
        canvas.drawBitmap(bmp, null, dest, paint)
    }

    private fun drawPlaceholderBox(
        canvas: Canvas,
        tf: Typeface,
        bounds: RectF,
        label: String,
        color: Int
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(150, Color.red(color), Color.green(color), Color.blue(color))
            style = Paint.Style.STROKE
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        canvas.drawRoundRect(bounds, 5f, 5f, stroke)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(180, Color.red(color), Color.green(color), Color.blue(color))
            textSize = 7.4f
            typeface = tf
        }
        val layout = StaticLayout.Builder.obtain(label, 0, label.length, tp, bounds.width().toInt().coerceAtLeast(24))
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(bounds.left, bounds.centerY() - layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun fitRect(bmpW: Int, bmpH: Int, bounds: RectF): RectF {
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
}

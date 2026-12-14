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
import com.example.model.DocumentSealScope
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealElementSpec
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.UnifiedInspectionSignatureSlot
import com.example.model.Workspace

/**
 * Shared WYSIWYG renderer for stamp and signature footer elements across all exported PDFs.
 */
object InvoiceSealRenderer {

    const val FOOTER_W = 535f
    const val FOOTER_H = 165f
    const val UNIFIED_BOX_LEFT = 4f
    const val UNIFIED_BOX_RIGHT = FOOTER_W - 4f
    const val UNIFIED_BOX_TOP = 18f
    const val UNIFIED_BOX_BOTTOM = 132f

    const val STUDIO_CERT_TOTAL_H = 260f
    const val STUDIO_CERT_ZONE_TOP = 6f
    const val STUDIO_CERT_ZONE_BOTTOM = 84f
    const val STUDIO_CERT_SIG_TOP = 95f
    const val STUDIO_CERT_SPLIT_Y = 89f

    private const val HSE_NAVY = 0xFF06398A.toInt()
    private const val HSE_AMBER = 0xFFE06D06.toInt()

    const val BASE_SIG_W = 104f
    const val BASE_SIG_H = 42f

    fun unifiedBoxHeight(unifiedBoxScale: Float = 1f): Float =
        (UNIFIED_BOX_BOTTOM - UNIFIED_BOX_TOP) * unifiedBoxScale.coerceIn(0.70f, 1.65f)

    /**
     * Computes the unified signature frame rectangle respecting [unifiedBoxScale].
     */
    fun unifiedBoxRect(
        originX: Float,
        originY: Float,
        unifiedBoxScale: Float = 1f,
        edgeToEdge: Boolean = false
    ): RectF {
        val boxH = unifiedBoxHeight(unifiedBoxScale)
        val leftInset = if (edgeToEdge) 0f else UNIFIED_BOX_LEFT
        val rightEdge = if (edgeToEdge) FOOTER_W else UNIFIED_BOX_RIGHT
        return RectF(
            originX + leftInset,
            originY + UNIFIED_BOX_TOP,
            originX + rightEdge,
            originY + UNIFIED_BOX_TOP + boxH
        )
    }

    /**
     * Computes dynamic total canvas height for the unified inspection studio preview canvas.
     */
    fun studioCertTotalHeight(config: InvoiceSealLayoutConfig): Float {
        val boxBottomInStage = STUDIO_CERT_SIG_TOP + UNIFIED_BOX_TOP + unifiedBoxHeight(config.unifiedBoxScale)
        return maxOf(STUDIO_CERT_TOTAL_H, boxBottomInStage + 24f)
    }

    fun studioTotalHeight(scope: DocumentSealScope, config: InvoiceSealLayoutConfig): Float =
        if (scope == DocumentSealScope.INSPECTION_REPORT) {
            studioCertTotalHeight(config)
        } else {
            val boxBottom = UNIFIED_BOX_TOP + unifiedBoxHeight(config.unifiedBoxScale)
            maxOf(FOOTER_H, boxBottom + 22f)
        }

    /**
     * Computes a fixed-aspect centered signature box at `[BASE_SIG_W * sigScale] x [BASE_SIG_H * sigScale]`,
     * never stretching up to match a wider/taller outer container box (only clamping down if container is smaller).
     */
    fun centeredSigBox(
        bounds: RectF,
        sigScale: Float = 1f,
        baseW: Float = BASE_SIG_W,
        baseH: Float = BASE_SIG_H
    ): RectF {
        val s = sigScale.coerceIn(0.45f, 2.0f)
        val desiredW = baseW * s
        val desiredH = baseH * s
        val maxW = bounds.width().coerceAtLeast(16f)
        val maxH = bounds.height().coerceAtLeast(12f)
        val fitRatio = minOf(1f, maxW / desiredW, maxH / desiredH)
        val w = desiredW * fitRatio
        val h = desiredH * fitRatio
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        return RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }

    /**
     * Computes RTL-ordered equal column rectangles inside [boxRect] (col 0 on right, last col on left).
     */
    fun computeUnifiedColumnRects(boxRect: RectF, count: Int): List<RectF> {
        if (count <= 0) return emptyList()
        val colW = boxRect.width() / count.toFloat()
        return (0 until count).map { idx ->
            val right = boxRect.right - idx * colW
            val left = right - colW
            RectF(left, boxRect.top, right, boxRect.bottom)
        }
    }

    /**
     * Measures vertical bounds for the unified single-box signature strip + optional stamp overlay for any document scope.
     */
    fun measureUnifiedDocumentBounds(
        scope: DocumentSealScope = DocumentSealScope.INSPECTION_REPORT,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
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
        allowSellerSig: Boolean = true
    ): Pair<Float, Float> {
        val sealsAllowed = useDigitalStamp && (!(scope.showProformaOption && isProforma) || config.showSealsOnProforma)
        val slots = config.resolveUnifiedSlots(
            scope = scope,
            workspace = workspace,
            isProforma = isProforma,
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
            allowSellerSig = allowSellerSig,
            isEditorPreview = false
        )
        val tops = mutableListOf<Float>()
        val bottoms = mutableListOf<Float>()
        if (slots.isNotEmpty()) {
            tops += UNIFIED_BOX_TOP
            bottoms += UNIFIED_BOX_TOP + unifiedBoxHeight(config.unifiedBoxScale)
        }
        val stampSpec = config.spec(InvoiceSealElementKey.COMPANY_STAMP)
        val attachToCert = scope == DocumentSealScope.INSPECTION_REPORT &&
            config.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE
        val drawStampInFooter = sealsAllowed &&
            allowStamp &&
            stampSpec.visible &&
            !attachToCert
        if (drawStampInFooter) {
            val cy = stampSpec.y * FOOTER_H
            val r = 38f * stampSpec.scale
            tops += cy - r
            bottoms += cy + r
        }
        if (tops.isEmpty() || bottoms.isEmpty()) return 0f to 0f
        return tops.min() to bottoms.max()
    }

    /**
     * Measures vertical bounds for the unified single-box signature strip + optional stamp overlay.
     */
    fun measureUnifiedInspectionBounds(
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        useDigitalStamp: Boolean,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        allowStamp: Boolean = true,
        allowSellerSig: Boolean = true
    ): Pair<Float, Float> = measureUnifiedDocumentBounds(
        scope = DocumentSealScope.INSPECTION_REPORT,
        config = config,
        workspace = workspace,
        isProforma = false,
        useDigitalStamp = useDigitalStamp,
        inspectorStrokeData = inspectorStrokeData,
        clientStrokeData = clientStrokeData,
        thirdStrokeData = thirdStrokeData,
        expertDigitalSigBase64 = expertDigitalSigBase64,
        clientDigitalSigBase64 = clientDigitalSigBase64,
        allowStamp = allowStamp,
        allowSellerSig = allowSellerSig
    )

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
                    drawPartyBox(canvas, tf, box, title, spec.sigScale, inspectorStrokeData)
                }

                InvoiceSealElementKey.CLIENT_BOX -> {
                    val box = boxRect(cx, cy, spec, compactBoxes)
                    val title = spec.customText.ifBlank { clientFallbackTitle }
                    drawPartyBox(canvas, tf, box, title, spec.sigScale, clientStrokeData)
                    if (clientStrokeData.isBlank() && clientDigitalSigBase64.isNotBlank() && sealsAllowed) {
                        val availBounds = RectF(
                            box.left + 8f,
                            box.top + 22f,
                            box.right - 8f,
                            (box.bottom - 6f).coerceAtLeast(box.top + 34f)
                        )
                        val sigBounds = centeredSigBox(availBounds, sigScale = spec.sigScale)
                        drawSigImage(canvas, clientDigitalSigBase64, sigBounds, alpha = 255)
                    }
                }

                InvoiceSealElementKey.THIRD_BOX -> {
                    val box = boxRect(cx, cy, spec, compactBoxes = true)
                    val title = spec.customText.ifBlank { thirdFallbackTitle }
                    drawPartyBox(canvas, tf, box, title, spec.sigScale, thirdStrokeData)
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

    /**
     * Renders ONE unified signature frame divided dynamically into equal RTL columns with dashed vertical lines,
     * showing each role's title, optional digital/drawn signature (or blank manual signing space), signer name,
     * and movable company stamp overlay across all 9 document scopes.
     */
    fun drawUnifiedDocumentFooter(
        canvas: Canvas,
        tf: Typeface,
        originX: Float,
        originY: Float,
        scope: DocumentSealScope = DocumentSealScope.INSPECTION_REPORT,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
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
        stampFallbackColor: Int = HSE_NAVY,
        isEditorPreview: Boolean = false,
        highlightStamp: Boolean = false
    ) {
        val sealsAllowed = useDigitalStamp && (!(scope.showProformaOption && isProforma) || config.showSealsOnProforma)
        val slots = config.resolveUnifiedSlots(
            scope = scope,
            workspace = workspace,
            isProforma = isProforma,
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
            allowSellerSig = allowSellerSig,
            isEditorPreview = isEditorPreview
        )
        if (slots.isNotEmpty()) {
            val boxRect = unifiedBoxRect(
                originX = originX,
                originY = originY,
                unifiedBoxScale = config.unifiedBoxScale,
                edgeToEdge = !isEditorPreview
            )
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(236, 255, 255, 255)
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 1.15f
            }
            canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)

            val colRects = computeUnifiedColumnRects(boxRect, slots.size)
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }
            val colW = boxRect.width() / slots.size.toFloat()
            for (k in 1 until slots.size) {
                val dx = boxRect.left + k * colW
                canvas.drawLine(dx, boxRect.top + 8f, dx, boxRect.bottom - 8f, dividerPaint)
            }

            val titleSize = if (slots.size >= 4) 7.4f else 8.3f
            val nameSize = if (slots.size >= 4) 6.9f else 7.5f
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = titleSize
                typeface = Typeface.create(tf, Typeface.BOLD)
            }
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = nameSize
                typeface = tf
            }
            val headerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(226, 232, 240)
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            }

            slots.forEachIndexed { idx, slot ->
                val cr = colRects[idx]
                val labelW = (cr.width() - 14f).toInt().coerceAtLeast(24)
                val txt = ShamsiCalendar.toPersianDigits(slot.title)
                val titleLayout = StaticLayout.Builder.obtain(txt, 0, txt.length, titlePaint, labelW)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .build()
                canvas.save()
                canvas.translate(cr.left + 7f, cr.top + 6f)
                titleLayout.draw(canvas)
                canvas.restore()

                val sigAreaTop = maxOf(cr.top + 24f, cr.top + 6f + titleLayout.height + 5f)
                canvas.drawLine(cr.left + 12f, sigAreaTop - 3f, cr.right - 12f, sigAreaTop - 3f, headerLinePaint)

                val cleanName = slot.signerName.trim()
                val sigAreaBottom = if (cleanName.isNotBlank()) {
                    val namePers = ShamsiCalendar.toPersianDigits(cleanName)
                    val nameLayout = StaticLayout.Builder.obtain(namePers, 0, namePers.length, namePaint, labelW)
                        .setTextDirection(TextDirectionHeuristics.RTL)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .build()
                    val nameTop = (cr.bottom - 5f - nameLayout.height).coerceAtLeast(sigAreaTop + 10f)
                    canvas.save()
                    canvas.translate(cr.left + 7f, nameTop)
                    nameLayout.draw(canvas)
                    canvas.restore()
                    (nameTop - 3f).coerceAtLeast(sigAreaTop + 12f)
                } else {
                    (cr.bottom - 6f).coerceAtLeast(sigAreaTop + 12f)
                }

                val availBounds = RectF(cr.left + 8f, sigAreaTop, cr.right - 8f, sigAreaBottom)
                val targetSigRect = centeredSigBox(availBounds, sigScale = slot.sigScale)
                when {
                    slot.strokeData.isNotBlank() -> {
                        drawStrokeDataIntoRect(canvas, targetSigRect, slot.strokeData, strokeScale = slot.sigScale)
                    }
                    slot.imageBase64.isNotBlank() -> {
                        drawSigImage(canvas, slot.imageBase64, targetSigRect, alpha = 255)
                    }
                    slot.isPreviewPlaceholder && isEditorPreview -> {
                        val phW = minOf(targetSigRect.width() * 0.85f, maxOf(42f, 64f * slot.sigScale)).coerceAtLeast(36f)
                        val phH = minOf(targetSigRect.height() * 0.82f, maxOf(22f, 28f * slot.sigScale)).coerceAtLeast(18f)
                        val phRect = RectF(
                            targetSigRect.centerX() - phW / 2f,
                            targetSigRect.centerY() - phH / 2f,
                            targetSigRect.centerX() + phW / 2f,
                            targetSigRect.centerY() + phH / 2f
                        )
                        drawPlaceholderBox(canvas, tf, phRect, "امضای دیجیتال", Color.rgb(100, 116, 139))
                    }
                }
            }
        }

        val stampSpec = config.spec(InvoiceSealElementKey.COMPANY_STAMP)
        val attachToCert = scope == DocumentSealScope.INSPECTION_REPORT &&
            config.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE
        val drawStampHere = sealsAllowed &&
            allowStamp &&
            stampSpec.visible &&
            !attachToCert
        if (drawStampHere) {
            val cx = originX + stampSpec.x * FOOTER_W
            val cy = originY + stampSpec.y * FOOTER_H
            val radius = 38f * stampSpec.scale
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
                alpha = 238
            )
            if (isEditorPreview && highlightStamp) {
                drawStampSelectionOutline(canvas, cx, cy, radius)
            }
        }
    }

    /**
     * Backward-compatible wrapper rendering the unified inspection report footer.
     */
    fun drawUnifiedInspectionFooter(
        canvas: Canvas,
        tf: Typeface,
        originX: Float,
        originY: Float,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        useDigitalStamp: Boolean,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        allowStamp: Boolean = true,
        allowSellerSig: Boolean = true,
        stampFallbackColor: Int = HSE_NAVY,
        isEditorPreview: Boolean = false,
        highlightStamp: Boolean = false
    ) {
        drawUnifiedDocumentFooter(
            canvas = canvas,
            tf = tf,
            originX = originX,
            originY = originY,
            scope = DocumentSealScope.INSPECTION_REPORT,
            config = config,
            workspace = workspace,
            isProforma = false,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = inspectorStrokeData,
            clientStrokeData = clientStrokeData,
            thirdStrokeData = thirdStrokeData,
            expertDigitalSigBase64 = expertDigitalSigBase64,
            clientDigitalSigBase64 = clientDigitalSigBase64,
            allowStamp = allowStamp,
            allowSellerSig = allowSellerSig,
            stampFallbackColor = stampFallbackColor,
            isEditorPreview = isEditorPreview,
            highlightStamp = highlightStamp
        )
    }

    /**
     * Draws unified studio preview for ANY document scope:
     * for [DocumentSealScope.INSPECTION_REPORT] shows top QR certificate strip + bottom unified box;
     * for all other 8 scopes shows the unified signature box with draggable company stamp overlay.
     */
    fun drawUnifiedStudioPreview(
        canvas: Canvas,
        tf: Typeface,
        scope: DocumentSealScope = DocumentSealScope.INSPECTION_REPORT,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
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
        stampFallbackColor: Int = HSE_NAVY
    ) {
        // Subtle dotted sheet backdrop
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 6, 57, 138)
            style = Paint.Style.FILL
        }
        val totalH = studioTotalHeight(scope, config)
        var dy = 8f
        while (dy < totalH) {
            var dx = 8f
            while (dx < FOOTER_W) {
                canvas.drawCircle(dx, dy, 0.85f, dotPaint)
                dx += 14f
            }
            dy += 14f
        }

        if (scope != DocumentSealScope.INSPECTION_REPORT) {
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }
            canvas.drawRect(2f, 2f, FOOTER_W - 2f, totalH - 2f, framePaint)
            drawUnifiedDocumentFooter(
                canvas = canvas,
                tf = tf,
                originX = 0f,
                originY = 0f,
                scope = scope,
                config = config,
                workspace = workspace,
                isProforma = isProforma,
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
                allowStamp = true,
                allowSellerSig = true,
                stampFallbackColor = stampFallbackColor,
                isEditorPreview = true,
                highlightStamp = true
            )
            return
        }

        // Top Certificate / QR verification zone preview for INSPECTION_REPORT
        val certRect = RectF(4f, STUDIO_CERT_ZONE_TOP, FOOTER_W - 4f, STUDIO_CERT_ZONE_BOTTOM)
        val certBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(240, 248, 250, 252)
            style = Paint.Style.FILL
        }
        val certBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (config.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) HSE_NAVY else Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = if (config.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) 1.5f else 1.0f
        }
        canvas.drawRoundRect(certRect, 7f, 7f, certBg)
        canvas.drawRoundRect(certRect, 7f, 7f, certBorder)

        val qrBox = RectF(certRect.left + 10f, certRect.top + 11f, certRect.left + 64f, certRect.bottom - 11f)
        val qrStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        canvas.drawRoundRect(qrBox, 4f, 4f, qrStroke)
        val qrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val qrLbl = StaticLayout.Builder.obtain("QR", 0, 2, qrTp, qrBox.width().toInt().coerceAtLeast(16))
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save()
        canvas.translate(qrBox.left, qrBox.centerY() - qrLbl.height / 2f)
        qrLbl.draw(canvas)
        canvas.restore()

        val certHeadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val certSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7.8f
            typeface = tf
        }
        val textW = (certRect.width() - 88f).toInt().coerceAtLeast(40)
        val headTxt = "بخش گواهینامه و کد اصالت (QR)"
        val headLayout = StaticLayout.Builder.obtain(headTxt, 0, headTxt.length, certHeadPaint, textW)
            .setTextDirection(TextDirectionHeuristics.RTL).build()
        canvas.save()
        canvas.translate(qrBox.right + 12f, certRect.top + 16f)
        headLayout.draw(canvas)
        canvas.restore()

        val subTxt = "می‌توانید مهر را برای الصاق روی گواهینامه به این بخش بکشید"
        val subLayout = StaticLayout.Builder.obtain(subTxt, 0, subTxt.length, certSubPaint, textW)
            .setTextDirection(TextDirectionHeuristics.RTL).build()
        canvas.save()
        canvas.translate(qrBox.right + 12f, certRect.top + 38f)
        subLayout.draw(canvas)
        canvas.restore()

        // Split guide line
        val splitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        canvas.drawLine(8f, STUDIO_CERT_SPLIT_Y, FOOTER_W - 8f, STUDIO_CERT_SPLIT_Y, splitPaint)

        // Bottom unified signature footer zone
        drawUnifiedDocumentFooter(
            canvas = canvas,
            tf = tf,
            originX = 0f,
            originY = STUDIO_CERT_SIG_TOP,
            scope = DocumentSealScope.INSPECTION_REPORT,
            config = config,
            workspace = workspace,
            isProforma = false,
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
            allowStamp = true,
            allowSellerSig = true,
            stampFallbackColor = stampFallbackColor,
            isEditorPreview = true,
            highlightStamp = true
        )

        // If stamp is attached onto the CERTIFICATE zone, draw it over the top certificate strip
        val stampSpec = config.spec(InvoiceSealElementKey.COMPANY_STAMP)
        if (useDigitalStamp && stampSpec.visible && config.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) {
            val cx = stampSpec.x * FOOTER_W
            val cy = STUDIO_CERT_ZONE_TOP + stampSpec.y * (STUDIO_CERT_ZONE_BOTTOM - STUDIO_CERT_ZONE_TOP)
            val radius = 34f * stampSpec.scale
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
                alpha = 238
            )
            drawStampSelectionOutline(canvas, cx, cy, radius)
        }
    }

    /**
     * Backward-compatible wrapper for inspection report studio preview canvas.
     */
    fun drawUnifiedInspectionStudioPreview(
        canvas: Canvas,
        tf: Typeface,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        useDigitalStamp: Boolean,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        stampFallbackColor: Int = HSE_NAVY
    ) {
        drawUnifiedStudioPreview(
            canvas = canvas,
            tf = tf,
            scope = DocumentSealScope.INSPECTION_REPORT,
            config = config,
            workspace = workspace,
            isProforma = false,
            useDigitalStamp = useDigitalStamp,
            inspectorStrokeData = inspectorStrokeData,
            clientStrokeData = clientStrokeData,
            thirdStrokeData = thirdStrokeData,
            expertDigitalSigBase64 = expertDigitalSigBase64,
            clientDigitalSigBase64 = clientDigitalSigBase64,
            stampFallbackColor = stampFallbackColor
        )
    }

    /**
     * Renders the movable company stamp directly onto an arbitrary target rectangle (e.g., QR certificate strip).
     */
    fun drawStampOverlayOnRect(
        canvas: Canvas,
        tf: Typeface,
        targetRect: RectF,
        config: InvoiceSealLayoutConfig,
        workspace: Workspace,
        useDigitalStamp: Boolean,
        stampFallbackColor: Int = HSE_NAVY
    ) {
        if (!useDigitalStamp) return
        val stampSpec = config.spec(InvoiceSealElementKey.COMPANY_STAMP)
        if (!stampSpec.visible) return
        val scaleToPdf = (targetRect.width() / FOOTER_W).coerceIn(0.6f, 1.15f)
        val cx = targetRect.left + stampSpec.x * targetRect.width()
        val cy = targetRect.top + stampSpec.y * targetRect.height()
        val radius = 34f * stampSpec.scale * scaleToPdf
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
            alpha = 235
        )
    }

    private fun drawStampSelectionOutline(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val selRect = RectF(cx - radius - 4f, cy - radius - 4f, cx + radius + 4f, cy + radius + 4f)
        val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = HSE_NAVY
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        canvas.drawRoundRect(selRect, 8f, 8f, selPaint)
    }

    private fun drawStrokeDataIntoRect(
        canvas: Canvas,
        bounds: RectF,
        strokeData: String,
        strokeScale: Float = 1.0f
    ) {
        if (strokeData.isBlank()) return
        val drawW = bounds.width().coerceAtLeast(10f)
        val drawH = bounds.height().coerceAtLeast(10f)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.STROKE
            strokeWidth = (2f * strokeScale).coerceIn(1.1f, 3.5f)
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
                path.moveTo(bounds.left + pts[0].first * drawW, bounds.top + pts[0].second * drawH)
                for (i in 1 until pts.size) {
                    path.lineTo(bounds.left + pts[i].first * drawW, bounds.top + pts[i].second * drawH)
                }
                canvas.drawPath(path, strokePaint)
            }
        }
    }

    private fun drawPartyBox(
        canvas: Canvas,
        tf: Typeface,
        boxRect: RectF,
        title: String,
        sigScale: Float,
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
            textSize = 8.2f
            typeface = Typeface.create(tf, Typeface.BOLD)
        }
        val labelW = (boxRect.width() - 10f).toInt().coerceAtLeast(24)
        val txt = ShamsiCalendar.toPersianDigits(title)
        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, titlePaint, labelW)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(boxRect.left + 5f, boxRect.top + 5f)
        layout.draw(canvas)
        canvas.restore()

        if (strokeData.isNotBlank()) {
            val sigRect = RectF(
                boxRect.left + 6f,
                boxRect.top + 22f,
                boxRect.right - 6f,
                (boxRect.bottom - 4f).coerceAtLeast(boxRect.top + 32f)
            )
            val target = centeredSigBox(sigRect, sigScale = sigScale)
            drawStrokeDataIntoRect(canvas, target, strokeData, sigScale)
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

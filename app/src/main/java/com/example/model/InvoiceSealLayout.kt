package com.example.model

import org.json.JSONObject
import kotlin.math.roundToInt

enum class DocumentSealScope(
    val labelFa: String,
    val defaultSellerTitle: String,
    val defaultClientTitle: String,
    val defaultThirdTitle: String,
    val showProformaOption: Boolean = false
) {
    INVOICE(
        labelFa = "پیش‌فاکتور / فاکتور",
        defaultSellerTitle = "مهر و امضاء فروشنده / مجری",
        defaultClientTitle = "تأیید و امضاء خریدار / کارفرما",
        defaultThirdTitle = "تأیید واحد مالی / حسابداری",
        showProformaOption = true
    ),
    SERVICE_CONTRACT(
        labelFa = "قرارداد خدمات",
        defaultSellerTitle = "امضاء و مهر مجری",
        defaultClientTitle = "امضاء و مهر کارفرما",
        defaultThirdTitle = "تأیید ناظر فنی / مالی"
    ),
    INSPECTION_REPORT(
        labelFa = "گزارش فنی بازرسی",
        defaultSellerTitle = "امضاء بازرس مسئول",
        defaultClientTitle = "تأیید نماینده کارفرما",
        defaultThirdTitle = "تأیید مدیر فنی"
    ),
    COURSE_ROSTER(
        labelFa = "صورتجلسه حضور و نمرات",
        defaultSellerTitle = "تأیید واحد آموزش و مدیریت",
        defaultClientTitle = "امضاء مدرس دوره",
        defaultThirdTitle = "ناظر آزمون"
    ),
    PROGRESS_STATEMENT(
        labelFa = "صورت‌وضعیت کارکرد پیمان",
        defaultSellerTitle = "مدیرعامل / مجری",
        defaultClientTitle = "تأیید کارفرما / دستگاه نظارت",
        defaultThirdTitle = "امور مالی / حسابداری"
    ),
    OFFICIAL_LETTER(
        labelFa = "نامه رسمی دبیرخانه",
        defaultSellerTitle = "با تقدیم احترام — مدیرعامل",
        defaultClientTitle = "گیرنده / رونوشت",
        defaultThirdTitle = "دبیرخانه"
    ),
    PAYROLL_SLIP(
        labelFa = "فیش حقوقی پرسنل",
        defaultSellerTitle = "تأیید امور مالی / اداری",
        defaultClientTitle = "امضای دریافت‌کننده حقوق",
        defaultThirdTitle = "مدیرعامل"
    ),
    PAYROLL_SUMMARY(
        labelFa = "لیست ماهانه حقوق",
        defaultSellerTitle = "تأیید نهایی: مدیرعامل",
        defaultClientTitle = "تنظیم و رسیدگی: امور مالی و اداری",
        defaultThirdTitle = "بازبینی مدیریت"
    ),
    MEETING_MINUTES(
        labelFa = "صورتجلسه رسمی",
        defaultSellerTitle = "تأیید و ابلاغ: مدیرعامل",
        defaultClientTitle = "دبیر جلسه / نماینده حاضرین",
        defaultThirdTitle = "مدیر پروژه"
    )
}

enum class InvoiceSealElementKey(
    val labelFa: String,
    val supportsCustomText: Boolean = false,
    val baseHalfW: Float,
    val baseHalfH: Float
) {
    SELLER_BOX("کادر و عنوان اول (صادرکننده / مجری)", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    CLIENT_BOX("کادر و عنوان دوم (کارفرما / مدرس / دریافت‌کننده)", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    THIRD_BOX("کادر سوم (امور مالی / نظارت / مدیر فنی)", supportsCustomText = true, baseHalfW = 0.16f, baseHalfH = 0.27f),
    COMPANY_STAMP("مهر شرکت (مستقل)", supportsCustomText = false, baseHalfW = 0.085f, baseHalfH = 0.25f),
    SELLER_SIG_IMG("امضای اول / مدیریت (مستقل)", supportsCustomText = false, baseHalfW = 0.115f, baseHalfH = 0.18f),
    TECH_SIG_IMG("امضای دوم / کارشناس یا مدیر فنی (اختیاری)", supportsCustomText = false, baseHalfW = 0.115f, baseHalfH = 0.18f)
}

data class InvoiceSealElementSpec(
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
    val customText: String = "",
    val sigScale: Float = 1f
) {
    fun clamped(): InvoiceSealElementSpec = copy(
        x = x.coerceIn(0.06f, 0.94f),
        y = y.coerceIn(0.10f, 0.90f),
        scale = scale.coerceIn(0.45f, 2.0f),
        sigScale = sigScale.coerceIn(0.45f, 2.0f)
    )
}

data class UnifiedInspectionSignatureSlot(
    val key: String, // INSPECTOR | TECH_DIRECTOR | DIRECTOR | CLIENT
    val title: String,
    val strokeData: String = "",
    val imageBase64: String = "",
    val isPreviewPlaceholder: Boolean = false,
    val sigScale: Float = 1f
)

data class InvoiceSealLayoutConfig(
    val elements: Map<InvoiceSealElementKey, InvoiceSealElementSpec>,
    val showSealsOnProforma: Boolean = true,
    val sellerSigSource: String = "AUTO", // AUTO | DIRECTOR | TECH_DIRECTOR | EXPERT
    val stampAttachment: String = STAMP_ATTACH_SIGNATURES, // SIGNATURES | CERTIFICATE
    val alwaysShowClientSlot: Boolean = false,
    val includeDirectorSig: Boolean = false,
    val unifiedBoxScale: Float = 1f,
    val docLayouts: Map<DocumentSealScope, InvoiceSealLayoutConfig> = emptyMap()
) {
    fun spec(key: InvoiceSealElementKey): InvoiceSealElementSpec =
        elements[key] ?: default().elements.getValue(key)

    fun withUpdated(
        key: InvoiceSealElementKey,
        transform: (InvoiceSealElementSpec) -> InvoiceSealElementSpec
    ): InvoiceSealLayoutConfig {
        val current = spec(key)
        return copy(elements = elements + (key to transform(current).clamped()))
    }

    fun forScope(scope: DocumentSealScope): InvoiceSealLayoutConfig =
        if (scope == DocumentSealScope.INVOICE) {
            copy(docLayouts = emptyMap())
        } else {
            docLayouts[scope] ?: defaultForScope(scope)
        }

    fun withScope(scope: DocumentSealScope, scopeConfig: InvoiceSealLayoutConfig): InvoiceSealLayoutConfig {
        val clean = scopeConfig.copy(docLayouts = emptyMap())
        return if (scope == DocumentSealScope.INVOICE) {
            copy(
                elements = clean.elements,
                showSealsOnProforma = clean.showSealsOnProforma,
                sellerSigSource = clean.sellerSigSource,
                stampAttachment = clean.stampAttachment,
                alwaysShowClientSlot = clean.alwaysShowClientSlot,
                includeDirectorSig = clean.includeDirectorSig,
                unifiedBoxScale = clean.unifiedBoxScale.coerceIn(0.70f, 1.65f)
            )
        } else {
            copy(docLayouts = docLayouts + (scope to clean.copy(unifiedBoxScale = clean.unifiedBoxScale.coerceIn(0.70f, 1.65f))))
        }
    }

    fun resolveUnifiedInspectionSlots(
        workspace: Workspace,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        allowSellerSig: Boolean = true,
        isEditorPreview: Boolean = false
    ): List<UnifiedInspectionSignatureSlot> {
        val sealsAllowed = useDigitalStamp
        val slots = mutableListOf<UnifiedInspectionSignatureSlot>()

        val sellerBoxSpec = spec(InvoiceSealElementKey.SELLER_BOX)
        val thirdBoxSpec = spec(InvoiceSealElementKey.THIRD_BOX)
        val directorSpec = spec(InvoiceSealElementKey.SELLER_SIG_IMG)
        val clientBoxSpec = spec(InvoiceSealElementKey.CLIENT_BOX)

        val inspectorDigital = if (sealsAllowed && allowSellerSig) expertDigitalSigBase64 else ""
        val hasInspector = inspectorStrokeData.isNotBlank() || inspectorDigital.isNotBlank()
        if (sellerBoxSpec.visible && hasInspector) {
            slots += UnifiedInspectionSignatureSlot(
                key = "INSPECTOR",
                title = sellerBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultSellerTitle },
                strokeData = inspectorStrokeData,
                imageBase64 = if (inspectorStrokeData.isBlank()) inspectorDigital else "",
                sigScale = sellerBoxSpec.sigScale
            )
        }

        val techDigital = if (sealsAllowed && allowSellerSig) workspace.techDirectorSignatureBase64 else ""
        val hasTech = thirdStrokeData.isNotBlank() || techDigital.isNotBlank()
        if (thirdBoxSpec.visible && hasTech) {
            slots += UnifiedInspectionSignatureSlot(
                key = "TECH_DIRECTOR",
                title = thirdBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultThirdTitle },
                strokeData = thirdStrokeData,
                imageBase64 = if (thirdStrokeData.isBlank()) techDigital else "",
                sigScale = thirdBoxSpec.sigScale
            )
        }

        val directorDigital = if (sealsAllowed && allowSellerSig) workspace.directorSignatureBase64 else ""
        val directorEnabled = includeDirectorSig || sellerSigSource == "DIRECTOR" || sellerSigSource == "AUTO"
        if (directorEnabled && directorDigital.isNotBlank()) {
            slots += UnifiedInspectionSignatureSlot(
                key = "DIRECTOR",
                title = directorSpec.customText.ifBlank { "تأیید مدیرعامل" },
                imageBase64 = directorDigital,
                sigScale = directorSpec.scale
            )
        }

        val clientDigital = if (sealsAllowed) clientDigitalSigBase64 else ""
        val hasClient = clientStrokeData.isNotBlank() || clientDigital.isNotBlank()
        if (clientBoxSpec.visible && (hasClient || alwaysShowClientSlot)) {
            slots += UnifiedInspectionSignatureSlot(
                key = "CLIENT",
                title = clientBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultClientTitle },
                strokeData = clientStrokeData,
                imageBase64 = if (clientStrokeData.isBlank()) clientDigital else "",
                sigScale = clientBoxSpec.sigScale
            )
        }

        if (slots.isEmpty()) {
            if (sealsAllowed && allowSellerSig && workspace.directorSignatureBase64.isNotBlank() &&
                (includeDirectorSig || sellerSigSource == "DIRECTOR" || sellerSigSource == "AUTO" || !sellerBoxSpec.visible)
            ) {
                slots += UnifiedInspectionSignatureSlot(
                    key = "DIRECTOR",
                    title = directorSpec.customText.ifBlank { "تأیید مدیرعامل" },
                    imageBase64 = workspace.directorSignatureBase64,
                    sigScale = directorSpec.scale
                )
            } else if (isEditorPreview) {
                if (sellerBoxSpec.visible) {
                    slots += UnifiedInspectionSignatureSlot(
                        key = "INSPECTOR",
                        title = sellerBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultSellerTitle },
                        isPreviewPlaceholder = true,
                        sigScale = sellerBoxSpec.sigScale
                    )
                }
                if (thirdBoxSpec.visible && workspace.techDirectorSignatureBase64.isNotBlank()) {
                    slots += UnifiedInspectionSignatureSlot(
                        key = "TECH_DIRECTOR",
                        title = thirdBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultThirdTitle },
                        imageBase64 = if (sealsAllowed && allowSellerSig) workspace.techDirectorSignatureBase64 else "",
                        isPreviewPlaceholder = !sealsAllowed,
                        sigScale = thirdBoxSpec.sigScale
                    )
                }
                if (clientBoxSpec.visible) {
                    slots += UnifiedInspectionSignatureSlot(
                        key = "CLIENT",
                        title = clientBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultClientTitle },
                        isPreviewPlaceholder = true,
                        sigScale = clientBoxSpec.sigScale
                    )
                }
                if (slots.isEmpty()) {
                    slots += UnifiedInspectionSignatureSlot(
                        key = "INSPECTOR",
                        title = sellerBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultSellerTitle },
                        isPreviewPlaceholder = true,
                        sigScale = sellerBoxSpec.sigScale
                    )
                }
            } else if (sellerBoxSpec.visible || thirdBoxSpec.visible || clientBoxSpec.visible) {
                slots += UnifiedInspectionSignatureSlot(
                    key = "INSPECTOR",
                    title = sellerBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultSellerTitle },
                    sigScale = sellerBoxSpec.sigScale
                )
            }
        } else if (isEditorPreview && slots.size == 1 && clientBoxSpec.visible && slots[0].key != "CLIENT") {
            // In designer preview, show a second sample slot when only 1 signature is active so dashed splitting is visible
            slots += UnifiedInspectionSignatureSlot(
                key = "CLIENT",
                title = clientBoxSpec.customText.ifBlank { DocumentSealScope.INSPECTION_REPORT.defaultClientTitle },
                isPreviewPlaceholder = true,
                sigScale = clientBoxSpec.sigScale
            )
        }
        return slots
    }

    fun toJson(): String {
        val root = writeScopeJson(this)
        if (docLayouts.isNotEmpty()) {
            val docsObj = JSONObject()
            docLayouts.forEach { (scope, subCfg) ->
                if (scope != DocumentSealScope.INVOICE) {
                    val clean = subCfg.copy(docLayouts = emptyMap())
                    if (clean != defaultForScope(scope)) {
                        docsObj.put(scope.name, writeScopeJson(clean))
                    }
                }
            }
            if (docsObj.length() > 0) {
                root.put("docLayouts", docsObj)
            }
        }
        return root.toString()
    }

    companion object {
        const val STAMP_ATTACH_SIGNATURES = "SIGNATURES"
        const val STAMP_ATTACH_CERTIFICATE = "CERTIFICATE"

        private fun normalizeStampAttachment(raw: String?): String =
            if (raw == STAMP_ATTACH_CERTIFICATE) STAMP_ATTACH_CERTIFICATE else STAMP_ATTACH_SIGNATURES

        private fun round3(v: Float): Double = (v * 1000f).roundToInt() / 1000.0

        private fun writeScopeJson(cfg: InvoiceSealLayoutConfig): JSONObject {
            val obj = JSONObject()
            obj.put("showSealsOnProforma", cfg.showSealsOnProforma)
            obj.put("sellerSigSource", cfg.sellerSigSource)
            if (cfg.stampAttachment != STAMP_ATTACH_SIGNATURES) {
                obj.put("stampAttachment", cfg.stampAttachment)
            }
            if (cfg.alwaysShowClientSlot) {
                obj.put("alwaysShowClientSlot", true)
            }
            if (cfg.includeDirectorSig) {
                obj.put("includeDirectorSig", true)
            }
            if (kotlin.math.abs(cfg.unifiedBoxScale - 1.0f) > 0.002f) {
                obj.put("unifiedBoxScale", round3(cfg.unifiedBoxScale.coerceIn(0.70f, 1.65f)))
            }
            cfg.elements.forEach { (key, spec) ->
                val eObj = JSONObject()
                eObj.put("x", round3(spec.x))
                eObj.put("y", round3(spec.y))
                eObj.put("scale", round3(spec.scale))
                eObj.put("visible", spec.visible)
                if (spec.customText.isNotBlank()) eObj.put("text", spec.customText)
                if (kotlin.math.abs(spec.sigScale - 1.0f) > 0.002f) {
                    eObj.put("sigScale", round3(spec.sigScale))
                }
                obj.put(key.name, eObj)
            }
            return obj
        }

        private fun parseSingleScope(root: JSONObject, base: InvoiceSealLayoutConfig): InvoiceSealLayoutConfig {
            val merged = base.elements.toMutableMap()
            InvoiceSealElementKey.entries.forEach { key ->
                if (root.has(key.name)) {
                    val obj = root.optJSONObject(key.name)
                    if (obj != null) {
                        val d = base.spec(key)
                        merged[key] = InvoiceSealElementSpec(
                            x = obj.optDouble("x", d.x.toDouble()).toFloat(),
                            y = obj.optDouble("y", d.y.toDouble()).toFloat(),
                            scale = obj.optDouble("scale", d.scale.toDouble()).toFloat(),
                            visible = obj.optBoolean("visible", d.visible),
                            customText = obj.optString("text", d.customText),
                            sigScale = obj.optDouble("sigScale", d.sigScale.toDouble()).toFloat()
                        ).clamped()
                    }
                }
            }
            return InvoiceSealLayoutConfig(
                elements = merged,
                showSealsOnProforma = root.optBoolean("showSealsOnProforma", base.showSealsOnProforma),
                sellerSigSource = root.optString("sellerSigSource", base.sellerSigSource),
                stampAttachment = normalizeStampAttachment(
                    if (root.has("stampAttachment")) root.optString("stampAttachment", base.stampAttachment) else base.stampAttachment
                ),
                alwaysShowClientSlot = root.optBoolean("alwaysShowClientSlot", base.alwaysShowClientSlot),
                includeDirectorSig = root.optBoolean("includeDirectorSig", base.includeDirectorSig),
                unifiedBoxScale = root.optDouble("unifiedBoxScale", base.unifiedBoxScale.toDouble()).toFloat().coerceIn(0.70f, 1.65f)
            )
        }

        fun default(): InvoiceSealLayoutConfig = InvoiceSealLayoutConfig(
            elements = mapOf(
                InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(
                    x = 0.65f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = true,
                    customText = "مهر و امضاء فروشنده / مجری"
                ),
                InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(
                    x = 0.19f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = true,
                    customText = "تأیید و امضاء خریدار / کارفرما"
                ),
                InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(
                    x = 0.50f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = false,
                    customText = "تأیید واحد مالی / حسابداری"
                ),
                InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(
                    x = 0.84f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = true
                ),
                InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(
                    x = 0.66f,
                    y = 0.54f,
                    scale = 1.0f,
                    visible = true
                ),
                InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(
                    x = 0.48f,
                    y = 0.54f,
                    scale = 0.90f,
                    visible = false
                )
            ),
            showSealsOnProforma = true,
            sellerSigSource = "AUTO"
        )

        fun defaultForScope(scope: DocumentSealScope): InvoiceSealLayoutConfig = when (scope) {
            DocumentSealScope.INVOICE -> default()

            DocumentSealScope.SERVICE_CONTRACT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.68f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 1.0f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.86f, 0.50f, 1.0f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.68f, 0.55f, 1.0f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.55f, 0.90f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.INSPECTION_REPORT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.66f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 0.95f, true, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.66f, 0.56f, 0.95f, false, "تأیید مدیرعامل"),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, true)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "EXPERT",
                stampAttachment = STAMP_ATTACH_SIGNATURES,
                alwaysShowClientSlot = false,
                includeDirectorSig = false
            )

            DocumentSealScope.COURSE_ROSTER -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.68f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.48f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.86f, 0.50f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.68f, 0.56f, 0.95f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.48f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.PROGRESS_STATEMENT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.80f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 1.0f, true, scope.defaultThirdTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.18f, 0.50f, 1.0f, true, scope.defaultClientTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.89f, 0.50f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.79f, 0.56f, 0.90f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.OFFICIAL_LETTER -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, false, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.45f, 0.50f, 1.0f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.24f, 0.56f, 1.0f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.56f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.PAYROLL_SLIP -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.74f, 0.50f, 0.95f, false, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.22f, 0.50f, 0.95f, false, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.16f, 0.50f, 0.92f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.74f, 0.56f, 0.90f, false),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.50f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.PAYROLL_SUMMARY -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.86f, 0.50f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.72f, 0.56f, 0.95f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )

            DocumentSealScope.MEETING_MINUTES -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultSellerTitle),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, false, scope.defaultClientTitle),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.86f, 0.50f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.24f, 0.56f, 0.95f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.55f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR"
            )
        }

        fun fromJson(json: String?): InvoiceSealLayoutConfig {
            val base = default()
            if (json.isNullOrBlank()) return base
            return try {
                val root = JSONObject(json)
                val invoiceCfg = parseSingleScope(root, base)
                val docMap = mutableMapOf<DocumentSealScope, InvoiceSealLayoutConfig>()
                val docsObj = root.optJSONObject("docLayouts")
                if (docsObj != null) {
                    DocumentSealScope.entries.forEach { scope ->
                        if (scope != DocumentSealScope.INVOICE && docsObj.has(scope.name)) {
                            val subObj = docsObj.optJSONObject(scope.name)
                            if (subObj != null) {
                                docMap[scope] = parseSingleScope(subObj, defaultForScope(scope))
                            }
                        }
                    }
                }
                invoiceCfg.copy(docLayouts = docMap)
            } catch (_: Exception) {
                base
            }
        }

        fun hitTestElement(
            normX: Float,
            normY: Float,
            config: InvoiceSealLayoutConfig
        ): InvoiceSealElementKey? {
            val compactBoxes = config.spec(InvoiceSealElementKey.THIRD_BOX).visible
            val priority = listOf(
                InvoiceSealElementKey.COMPANY_STAMP,
                InvoiceSealElementKey.SELLER_SIG_IMG,
                InvoiceSealElementKey.TECH_SIG_IMG,
                InvoiceSealElementKey.SELLER_BOX,
                InvoiceSealElementKey.CLIENT_BOX,
                InvoiceSealElementKey.THIRD_BOX
            )
            return priority.firstOrNull { key ->
                val s = config.spec(key)
                val halfW = when {
                    compactBoxes && (key == InvoiceSealElementKey.SELLER_BOX || key == InvoiceSealElementKey.CLIENT_BOX || key == InvoiceSealElementKey.THIRD_BOX) -> 0.155f
                    else -> key.baseHalfW
                }
                s.visible &&
                    kotlin.math.abs(normX - s.x) <= halfW * s.scale.coerceAtLeast(0.75f) &&
                    kotlin.math.abs(normY - s.y) <= key.baseHalfH * s.scale.coerceAtLeast(0.75f)
            }
        }
    }
}

package com.example.model

import org.json.JSONObject
import kotlin.math.roundToInt

enum class DocumentSealScope(
    val labelFa: String,
    val defaultSellerTitle: String,
    val defaultClientTitle: String,
    val defaultThirdTitle: String,
    val primaryRoleLabel: String,
    val thirdRoleLabel: String,
    val clientRoleLabel: String,
    val supportsTechAutoName: Boolean = false,
    val showProformaOption: Boolean = false
) {
    INVOICE(
        labelFa = "پیش‌فاکتور / فاکتور",
        defaultSellerTitle = "مهر و امضاء فروشنده / مجری",
        defaultClientTitle = "تأیید و امضاء خریدار / کارفرما",
        defaultThirdTitle = "تأیید واحد مالی / حسابداری",
        primaryRoleLabel = "فروشنده / صادرکننده",
        thirdRoleLabel = "واحد مالی / حسابداری",
        clientRoleLabel = "خریدار / کارفرما",
        supportsTechAutoName = false,
        showProformaOption = true
    ),
    SERVICE_CONTRACT(
        labelFa = "قرارداد خدمات",
        defaultSellerTitle = "امضاء و مهر مجری",
        defaultClientTitle = "امضاء و مهر کارفرما",
        defaultThirdTitle = "تأیید ناظر فنی / مالی",
        primaryRoleLabel = "مجری / پیمانکار",
        thirdRoleLabel = "ناظر فنی / مالی",
        clientRoleLabel = "کارفرما / طرف دوم",
        supportsTechAutoName = true
    ),
    INSPECTION_REPORT(
        labelFa = "گزارش فنی بازرسی",
        defaultSellerTitle = "امضاء بازرس مسئول",
        defaultClientTitle = "تأیید نماینده کارفرما",
        defaultThirdTitle = "تأیید مدیر فنی",
        primaryRoleLabel = "بازرس مسئول",
        thirdRoleLabel = "مدیر فنی",
        clientRoleLabel = "نماینده کارفرما",
        supportsTechAutoName = true
    ),
    COURSE_ROSTER(
        labelFa = "صورتجلسه حضور و نمرات",
        defaultSellerTitle = "تأیید واحد آموزش و مدیریت",
        defaultClientTitle = "امضاء مدرس دوره",
        defaultThirdTitle = "ناظر آزمون",
        primaryRoleLabel = "واحد آموزش و مدیریت",
        thirdRoleLabel = "ناظر آزمون",
        clientRoleLabel = "مدرس دوره",
        supportsTechAutoName = true
    ),
    PROGRESS_STATEMENT(
        labelFa = "صورت‌وضعیت کارکرد پیمان",
        defaultSellerTitle = "مدیرعامل / مجری",
        defaultClientTitle = "تأیید کارفرما / دستگاه نظارت",
        defaultThirdTitle = "امور مالی / حسابداری",
        primaryRoleLabel = "مجری / پیمانکار",
        thirdRoleLabel = "امور مالی / حسابداری",
        clientRoleLabel = "کارفرما / دستگاه نظارت",
        supportsTechAutoName = false
    ),
    OFFICIAL_LETTER(
        labelFa = "نامه رسمی دبیرخانه",
        defaultSellerTitle = "با تقدیم احترام — مدیرعامل",
        defaultClientTitle = "گیرنده / رونوشت",
        defaultThirdTitle = "دبیرخانه",
        primaryRoleLabel = "امضاکننده نامه / مدیرعامل",
        thirdRoleLabel = "دبیرخانه",
        clientRoleLabel = "گیرنده / رونوشت",
        supportsTechAutoName = false
    ),
    PAYROLL_SLIP(
        labelFa = "فیش حقوقی پرسنل",
        defaultSellerTitle = "تأیید امور مالی / اداری",
        defaultClientTitle = "امضای دریافت‌کننده حقوق",
        defaultThirdTitle = "مدیرعامل",
        primaryRoleLabel = "امور مالی / اداری",
        thirdRoleLabel = "تأیید ثانویه",
        clientRoleLabel = "دریافت‌کننده حقوق",
        supportsTechAutoName = false
    ),
    PAYROLL_SUMMARY(
        labelFa = "لیست ماهانه حقوق",
        defaultSellerTitle = "تأیید نهایی: مدیرعامل",
        defaultClientTitle = "تنظیم و رسیدگی: امور مالی و اداری",
        defaultThirdTitle = "بازبینی مدیریت",
        primaryRoleLabel = "تأیید نهایی (مدیرعامل)",
        thirdRoleLabel = "بازبینی مدیریت",
        clientRoleLabel = "تنظیم و رسیدگی (مالی)",
        supportsTechAutoName = false
    ),
    MEETING_MINUTES(
        labelFa = "صورتجلسه رسمی",
        defaultSellerTitle = "تأیید و ابلاغ: مدیرعامل",
        defaultClientTitle = "دبیر جلسه / نماینده حاضرین",
        defaultThirdTitle = "مدیر پروژه",
        primaryRoleLabel = "تأیید و ابلاغ (مدیرعامل)",
        thirdRoleLabel = "مدیر پروژه",
        clientRoleLabel = "دبیر جلسه / حاضرین",
        supportsTechAutoName = false
    )
}

enum class InvoiceSealElementKey(
    val labelFa: String,
    val supportsCustomText: Boolean = false,
    val baseHalfW: Float,
    val baseHalfH: Float
) {
    SELLER_BOX("ستون اول (صادرکننده / بازرس)", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    CLIENT_BOX("ستون مقابل (کارفرما / مدرس / گیرنده)", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    THIRD_BOX("ستون میانی (مدیر فنی / امور مالی / ناظر)", supportsCustomText = true, baseHalfW = 0.16f, baseHalfH = 0.27f),
    COMPANY_STAMP("مهر شرکت (مستقل)", supportsCustomText = false, baseHalfW = 0.085f, baseHalfH = 0.25f),
    SELLER_SIG_IMG("ستون مستقل مدیرعامل", supportsCustomText = true, baseHalfW = 0.115f, baseHalfH = 0.18f),
    TECH_SIG_IMG("امضای دوم / کارشناس یا مدیر فنی (اختیاری)", supportsCustomText = false, baseHalfW = 0.115f, baseHalfH = 0.18f)
}

data class InvoiceSealElementSpec(
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
    val customText: String = "",
    val sigScale: Float = 1f,
    val showSignature: Boolean = true,
    val signerName: String = ""
) {
    fun clamped(): InvoiceSealElementSpec = copy(
        x = x.coerceIn(0.06f, 0.94f),
        y = y.coerceIn(0.10f, 0.90f),
        scale = scale.coerceIn(0.45f, 2.0f),
        sigScale = sigScale.coerceIn(0.45f, 2.0f),
        customText = customText.take(80),
        signerName = signerName.take(80)
    )
}

data class UnifiedInspectionSignatureSlot(
    val key: String, // INSPECTOR | SELLER | TECH_DIRECTOR | DIRECTOR | CLIENT
    val title: String,
    val signerName: String = "",
    val showSignature: Boolean = true,
    val strokeData: String = "",
    val imageBase64: String = "",
    val isPreviewPlaceholder: Boolean = false,
    val sigScale: Float = 1f
)

data class ResolvedSignerNames(
    val sellerAutoName: String = "",
    val thirdAutoName: String = "",
    val directorAutoName: String = "",
    val clientAutoName: String = ""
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

    fun resolveAutoSignerNames(
        scope: DocumentSealScope,
        workspace: Workspace,
        sellerSignerNameFallback: String = "",
        thirdSignerNameFallback: String = "",
        directorSignerNameFallback: String = "",
        clientSignerNameFallback: String = ""
    ): ResolvedSignerNames {
        val sellerAuto = when {
            scope == DocumentSealScope.INSPECTION_REPORT -> sellerSignerNameFallback.trim()
            sellerSigSource == "EXPERT" -> sellerSignerNameFallback.trim().ifBlank { workspace.directorName.trim() }
            sellerSigSource == "TECH_DIRECTOR" -> thirdSignerNameFallback.trim().ifBlank { workspace.techDirectorName.trim() }
            scope == DocumentSealScope.PAYROLL_SLIP -> sellerSignerNameFallback.trim()
            else -> sellerSignerNameFallback.trim().ifBlank { workspace.directorName.trim() }
        }
        val thirdAuto = if (scope.supportsTechAutoName) {
            thirdSignerNameFallback.trim().ifBlank { workspace.techDirectorName.trim() }
        } else {
            thirdSignerNameFallback.trim()
        }
        val directorAuto = directorSignerNameFallback.trim().ifBlank { workspace.directorName.trim() }
        val clientAuto = clientSignerNameFallback.trim()
        return ResolvedSignerNames(
            sellerAutoName = sellerAuto,
            thirdAutoName = thirdAuto,
            directorAutoName = directorAuto,
            clientAutoName = clientAuto
        )
    }

    fun resolveUnifiedSlots(
        scope: DocumentSealScope = DocumentSealScope.INSPECTION_REPORT,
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
        allowSellerSig: Boolean = true,
        isEditorPreview: Boolean = false
    ): List<UnifiedInspectionSignatureSlot> {
        val sealsAllowed = useDigitalStamp && (!(scope.showProformaOption && isProforma) || showSealsOnProforma)
        val slots = mutableListOf<UnifiedInspectionSignatureSlot>()

        val sellerBoxSpec = spec(InvoiceSealElementKey.SELLER_BOX)
        val thirdBoxSpec = spec(InvoiceSealElementKey.THIRD_BOX)
        val directorSpec = spec(InvoiceSealElementKey.SELLER_SIG_IMG)
        val clientBoxSpec = spec(InvoiceSealElementKey.CLIENT_BOX)

        val autoNames = resolveAutoSignerNames(
            scope = scope,
            workspace = workspace,
            sellerSignerNameFallback = sellerSignerNameFallback,
            thirdSignerNameFallback = thirdSignerNameFallback,
            directorSignerNameFallback = directorSignerNameFallback,
            clientSignerNameFallback = clientSignerNameFallback
        )

        // 1. Primary Issuer / Inspector / Seller column
        if (sellerBoxSpec.visible) {
            val sigAllowed = sealsAllowed && allowSellerSig && sellerBoxSpec.showSignature
            var stroke = ""
            var img = ""
            if (sigAllowed) {
                if (scope == DocumentSealScope.INSPECTION_REPORT) {
                    stroke = inspectorStrokeData
                    img = if (stroke.isBlank()) expertDigitalSigBase64 else ""
                } else {
                    when (sellerSigSource) {
                        "EXPERT" -> {
                            stroke = inspectorStrokeData
                            img = if (stroke.isBlank()) expertDigitalSigBase64 else ""
                        }
                        "TECH_DIRECTOR" -> {
                            img = workspace.techDirectorSignatureBase64
                        }
                        "DIRECTOR" -> {
                            img = workspace.directorSignatureBase64
                        }
                        else -> { // AUTO
                            img = workspace.directorSignatureBase64
                            if (img.isBlank()) {
                                stroke = inspectorStrokeData
                                if (stroke.isBlank()) img = expertDigitalSigBase64
                            }
                        }
                    }
                }
            }
            val effectiveName = sellerBoxSpec.signerName.trim().ifBlank { autoNames.sellerAutoName }
            slots += UnifiedInspectionSignatureSlot(
                key = if (scope == DocumentSealScope.INSPECTION_REPORT) "INSPECTOR" else "SELLER",
                title = sellerBoxSpec.customText.ifBlank { sellerTitleOverride ?: scope.defaultSellerTitle },
                signerName = effectiveName,
                showSignature = sellerBoxSpec.showSignature,
                strokeData = stroke,
                imageBase64 = img,
                isPreviewPlaceholder = isEditorPreview && sellerBoxSpec.showSignature && stroke.isBlank() && img.isBlank(),
                sigScale = sellerBoxSpec.sigScale
            )
        }

        // 2. Third / Technical Director / Finance / Audit column
        if (thirdBoxSpec.visible) {
            val sigAllowed = sealsAllowed && allowSellerSig && thirdBoxSpec.showSignature
            val stroke = if (sigAllowed) thirdStrokeData else ""
            val img = if (sigAllowed && stroke.isBlank() && scope.supportsTechAutoName) {
                workspace.techDirectorSignatureBase64
            } else {
                ""
            }
            val effectiveName = thirdBoxSpec.signerName.trim().ifBlank { autoNames.thirdAutoName }
            slots += UnifiedInspectionSignatureSlot(
                key = "TECH_DIRECTOR",
                title = thirdBoxSpec.customText.ifBlank { thirdTitleOverride ?: scope.defaultThirdTitle },
                signerName = effectiveName,
                showSignature = thirdBoxSpec.showSignature,
                strokeData = stroke,
                imageBase64 = img,
                isPreviewPlaceholder = isEditorPreview && thirdBoxSpec.showSignature && stroke.isBlank() && img.isBlank(),
                sigScale = thirdBoxSpec.sigScale
            )
        }

        // 3. Dedicated Managing Director column (when enabled via includeDirectorSig)
        if (includeDirectorSig) {
            val sigAllowed = sealsAllowed && allowSellerSig && directorSpec.showSignature
            val img = if (sigAllowed) workspace.directorSignatureBase64 else ""
            val effectiveName = directorSpec.signerName.trim().ifBlank { autoNames.directorAutoName }
            val dirScale = if (kotlin.math.abs(directorSpec.sigScale - 1.0f) > 0.002f) {
                directorSpec.sigScale
            } else {
                directorSpec.scale
            }
            slots += UnifiedInspectionSignatureSlot(
                key = "DIRECTOR",
                title = directorSpec.customText.ifBlank { "تأیید مدیرعامل" },
                signerName = effectiveName,
                showSignature = directorSpec.showSignature,
                strokeData = "",
                imageBase64 = img,
                isPreviewPlaceholder = isEditorPreview && directorSpec.showSignature && img.isBlank(),
                sigScale = dirScale
            )
        }

        // 4. Client / Counterparty / Instructor / Recipient column
        if (clientBoxSpec.visible) {
            val sigAllowed = sealsAllowed && clientBoxSpec.showSignature
            val stroke = if (sigAllowed) clientStrokeData else ""
            val img = if (sigAllowed && stroke.isBlank()) clientDigitalSigBase64 else ""
            val effectiveName = clientBoxSpec.signerName.trim().ifBlank { autoNames.clientAutoName }
            slots += UnifiedInspectionSignatureSlot(
                key = "CLIENT",
                title = clientBoxSpec.customText.ifBlank { clientTitleOverride ?: scope.defaultClientTitle },
                signerName = effectiveName,
                showSignature = clientBoxSpec.showSignature,
                strokeData = stroke,
                imageBase64 = img,
                isPreviewPlaceholder = isEditorPreview && clientBoxSpec.showSignature && stroke.isBlank() && img.isBlank(),
                sigScale = clientBoxSpec.sigScale
            )
        }

        return slots
    }

    fun resolveUnifiedInspectionSlots(
        workspace: Workspace,
        useDigitalStamp: Boolean = true,
        inspectorStrokeData: String = "",
        clientStrokeData: String = "",
        thirdStrokeData: String = "",
        expertDigitalSigBase64: String = "",
        clientDigitalSigBase64: String = "",
        sellerSignerNameFallback: String = "",
        clientSignerNameFallback: String = "",
        allowSellerSig: Boolean = true,
        isEditorPreview: Boolean = false
    ): List<UnifiedInspectionSignatureSlot> = resolveUnifiedSlots(
        scope = DocumentSealScope.INSPECTION_REPORT,
        workspace = workspace,
        useDigitalStamp = useDigitalStamp,
        inspectorStrokeData = inspectorStrokeData,
        clientStrokeData = clientStrokeData,
        thirdStrokeData = thirdStrokeData,
        expertDigitalSigBase64 = expertDigitalSigBase64,
        clientDigitalSigBase64 = clientDigitalSigBase64,
        sellerSignerNameFallback = sellerSignerNameFallback,
        clientSignerNameFallback = clientSignerNameFallback,
        allowSellerSig = allowSellerSig,
        isEditorPreview = isEditorPreview
    )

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
                eObj.put("showSignature", spec.showSignature)
                if (spec.customText.isNotBlank()) eObj.put("text", spec.customText)
                if (spec.signerName.isNotBlank()) eObj.put("signerName", spec.signerName)
                if (kotlin.math.abs(spec.sigScale - 1.0f) > 0.002f) {
                    eObj.put("sigScale", round3(spec.sigScale))
                }
                obj.put(key.name, eObj)
            }
            return obj
        }

        private fun parseSingleScope(
            root: JSONObject,
            base: InvoiceSealLayoutConfig,
            scope: DocumentSealScope = DocumentSealScope.INVOICE
        ): InvoiceSealLayoutConfig {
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
                            sigScale = obj.optDouble("sigScale", d.sigScale.toDouble()).toFloat(),
                            showSignature = obj.optBoolean("showSignature", d.showSignature),
                            signerName = obj.optString("signerName", d.signerName)
                        ).clamped()
                    }
                }
            }
            // Legacy migration: if non-inspection scope saved SELLER_SIG_IMG.visible=false without explicit SELLER_BOX.showSignature, preserve signature visibility
            val sellerBoxObj = root.optJSONObject(InvoiceSealElementKey.SELLER_BOX.name)
            val sellerSigObj = root.optJSONObject(InvoiceSealElementKey.SELLER_SIG_IMG.name)
            if (scope != DocumentSealScope.INSPECTION_REPORT &&
                sellerBoxObj != null && !sellerBoxObj.has("showSignature") &&
                sellerSigObj != null && sellerSigObj.has("visible")
            ) {
                val curSeller = merged[InvoiceSealElementKey.SELLER_BOX] ?: base.spec(InvoiceSealElementKey.SELLER_BOX)
                merged[InvoiceSealElementKey.SELLER_BOX] = curSeller.copy(
                    showSignature = sellerSigObj.optBoolean("visible", curSeller.showSignature)
                )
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
                    customText = DocumentSealScope.INVOICE.defaultSellerTitle,
                    showSignature = true
                ),
                InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(
                    x = 0.19f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = true,
                    customText = DocumentSealScope.INVOICE.defaultClientTitle,
                    showSignature = true
                ),
                InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(
                    x = 0.50f,
                    y = 0.50f,
                    scale = 1.0f,
                    visible = false,
                    customText = DocumentSealScope.INVOICE.defaultThirdTitle,
                    showSignature = true
                ),
                InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(
                    x = 0.84f,
                    y = 0.52f,
                    scale = 0.95f,
                    visible = true
                ),
                InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(
                    x = 0.66f,
                    y = 0.54f,
                    scale = 1.0f,
                    visible = false,
                    customText = "تأیید مدیرعامل",
                    showSignature = true
                ),
                InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(
                    x = 0.48f,
                    y = 0.54f,
                    scale = 0.90f,
                    visible = false
                )
            ),
            showSealsOnProforma = true,
            sellerSigSource = "AUTO",
            includeDirectorSig = false
        )

        fun defaultForScope(scope: DocumentSealScope): InvoiceSealLayoutConfig = when (scope) {
            DocumentSealScope.INVOICE -> default()

            DocumentSealScope.SERVICE_CONTRACT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.68f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 1.0f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.68f, 0.55f, 1.0f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.55f, 0.90f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.INSPECTION_REPORT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.66f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 0.95f, true, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.66f, 0.56f, 0.95f, false, "تأیید مدیرعامل", showSignature = true),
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
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.68f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.20f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.48f, 0.50f, 0.95f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.68f, 0.56f, 0.95f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.48f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.PROGRESS_STATEMENT -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.80f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 1.0f, true, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.18f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.79f, 0.56f, 0.90f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.OFFICIAL_LETTER -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, false, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.50f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.24f, 0.56f, 1.0f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.56f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.PAYROLL_SLIP -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.74f, 0.50f, 0.95f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.22f, 0.50f, 0.95f, true, scope.defaultClientTitle, showSignature = false),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.92f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.74f, 0.56f, 0.90f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.50f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.PAYROLL_SUMMARY -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 0.95f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.72f, 0.56f, 0.95f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )

            DocumentSealScope.MEETING_MINUTES -> InvoiceSealLayoutConfig(
                elements = mapOf(
                    InvoiceSealElementKey.SELLER_BOX to InvoiceSealElementSpec(0.24f, 0.50f, 1.0f, true, scope.defaultSellerTitle, showSignature = true),
                    InvoiceSealElementKey.CLIENT_BOX to InvoiceSealElementSpec(0.72f, 0.50f, 1.0f, true, scope.defaultClientTitle, showSignature = true),
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.50f, 0.50f, 0.95f, false, scope.defaultThirdTitle, showSignature = true),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.84f, 0.52f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.24f, 0.56f, 0.95f, false, "تأیید مدیرعامل", showSignature = true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.55f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "DIRECTOR",
                includeDirectorSig = false
            )
        }

        fun fromJson(json: String?): InvoiceSealLayoutConfig {
            val base = default()
            if (json.isNullOrBlank()) return base
            return try {
                val root = JSONObject(json)
                val invoiceCfg = parseSingleScope(root, base, DocumentSealScope.INVOICE)
                val docMap = mutableMapOf<DocumentSealScope, InvoiceSealLayoutConfig>()
                val docsObj = root.optJSONObject("docLayouts")
                if (docsObj != null) {
                    DocumentSealScope.entries.forEach { scope ->
                        if (scope != DocumentSealScope.INVOICE && docsObj.has(scope.name)) {
                            val subObj = docsObj.optJSONObject(scope.name)
                            if (subObj != null) {
                                docMap[scope] = parseSingleScope(subObj, defaultForScope(scope), scope)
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

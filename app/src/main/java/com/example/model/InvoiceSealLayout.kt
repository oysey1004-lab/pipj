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
    val customText: String = ""
) {
    fun clamped(): InvoiceSealElementSpec = copy(
        x = x.coerceIn(0.06f, 0.94f),
        y = y.coerceIn(0.10f, 0.90f),
        scale = scale.coerceIn(0.45f, 2.0f)
    )
}

data class InvoiceSealLayoutConfig(
    val elements: Map<InvoiceSealElementKey, InvoiceSealElementSpec>,
    val showSealsOnProforma: Boolean = true,
    val sellerSigSource: String = "AUTO", // AUTO | DIRECTOR | TECH_DIRECTOR | EXPERT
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
                sellerSigSource = clean.sellerSigSource
            )
        } else {
            copy(docLayouts = docLayouts + (scope to clean))
        }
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
        private fun round3(v: Float): Double = (v * 1000f).roundToInt() / 1000.0

        private fun writeScopeJson(cfg: InvoiceSealLayoutConfig): JSONObject {
            val obj = JSONObject()
            obj.put("showSealsOnProforma", cfg.showSealsOnProforma)
            obj.put("sellerSigSource", cfg.sellerSigSource)
            cfg.elements.forEach { (key, spec) ->
                val eObj = JSONObject()
                eObj.put("x", round3(spec.x))
                eObj.put("y", round3(spec.y))
                eObj.put("scale", round3(spec.scale))
                eObj.put("visible", spec.visible)
                if (spec.customText.isNotBlank()) eObj.put("text", spec.customText)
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
                            customText = obj.optString("text", d.customText)
                        ).clamped()
                    }
                }
            }
            return InvoiceSealLayoutConfig(
                elements = merged,
                showSealsOnProforma = root.optBoolean("showSealsOnProforma", base.showSealsOnProforma),
                sellerSigSource = root.optString("sellerSigSource", base.sellerSigSource)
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
                    InvoiceSealElementKey.THIRD_BOX to InvoiceSealElementSpec(0.49f, 0.50f, 0.95f, false, scope.defaultThirdTitle),
                    InvoiceSealElementKey.COMPANY_STAMP to InvoiceSealElementSpec(0.85f, 0.50f, 0.95f, true),
                    InvoiceSealElementKey.SELLER_SIG_IMG to InvoiceSealElementSpec(0.66f, 0.56f, 0.95f, true),
                    InvoiceSealElementKey.TECH_SIG_IMG to InvoiceSealElementSpec(0.49f, 0.56f, 0.85f, false)
                ),
                showSealsOnProforma = true,
                sellerSigSource = "EXPERT"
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

package com.example.model

import org.json.JSONObject

enum class InvoiceSealElementKey(
    val labelFa: String,
    val supportsCustomText: Boolean = false,
    val baseHalfW: Float,
    val baseHalfH: Float
) {
    SELLER_BOX("کادر و عنوان فروشنده / مجری", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    CLIENT_BOX("کادر و عنوان تأیید کارفرما / خریدار", supportsCustomText = true, baseHalfW = 0.21f, baseHalfH = 0.28f),
    COMPANY_STAMP("مهر شرکت (مستقل)", supportsCustomText = false, baseHalfW = 0.085f, baseHalfH = 0.25f),
    SELLER_SIG_IMG("امضای فروشنده / مدیریت (مستقل)", supportsCustomText = false, baseHalfW = 0.115f, baseHalfH = 0.18f),
    TECH_SIG_IMG("امضای کارشناس / مدیر فنی (اختیاری)", supportsCustomText = false, baseHalfW = 0.115f, baseHalfH = 0.18f)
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
    val sellerSigSource: String = "AUTO" // AUTO | DIRECTOR | TECH_DIRECTOR | EXPERT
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

    fun toJson(): String {
        val root = JSONObject()
        root.put("showSealsOnProforma", showSealsOnProforma)
        root.put("sellerSigSource", sellerSigSource)
        elements.forEach { (key, spec) ->
            val obj = JSONObject()
            obj.put("x", spec.x.toDouble())
            obj.put("y", spec.y.toDouble())
            obj.put("scale", spec.scale.toDouble())
            obj.put("visible", spec.visible)
            if (spec.customText.isNotBlank()) obj.put("text", spec.customText)
            root.put(key.name, obj)
        }
        return root.toString()
    }

    companion object {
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

        fun fromJson(json: String?): InvoiceSealLayoutConfig {
            val base = default()
            if (json.isNullOrBlank()) return base
            return try {
                val root = JSONObject(json)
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
                InvoiceSealLayoutConfig(
                    elements = merged,
                    showSealsOnProforma = root.optBoolean("showSealsOnProforma", true),
                    sellerSigSource = root.optString("sellerSigSource", "AUTO")
                )
            } catch (_: Exception) {
                base
            }
        }

        fun hitTestElement(
            normX: Float,
            normY: Float,
            config: InvoiceSealLayoutConfig
        ): InvoiceSealElementKey? {
            // Check foreground stamps/signatures first so they are easy to select over boxes
            val priority = listOf(
                InvoiceSealElementKey.COMPANY_STAMP,
                InvoiceSealElementKey.SELLER_SIG_IMG,
                InvoiceSealElementKey.TECH_SIG_IMG,
                InvoiceSealElementKey.SELLER_BOX,
                InvoiceSealElementKey.CLIENT_BOX
            )
            return priority.firstOrNull { key ->
                val s = config.spec(key)
                s.visible &&
                    kotlin.math.abs(normX - s.x) <= key.baseHalfW * s.scale.coerceAtLeast(0.75f) &&
                    kotlin.math.abs(normY - s.y) <= key.baseHalfH * s.scale.coerceAtLeast(0.75f)
            }
        }
    }
}

package com.example.model

import org.json.JSONObject

enum class CertElementKey(
    val labelFa: String,
    val supportsCustomText: Boolean = false,
    val baseHalfW: Float,
    val baseHalfH: Float
) {
    EN_TITLE("تیتر انگلیسی (CERTIFICATE)", supportsCustomText = true, baseHalfW = 0.22f, baseHalfH = 0.055f),
    FA_SUBTITLE("تیتر فارسی گواهینامه", supportsCustomText = true, baseHalfW = 0.24f, baseHalfH = 0.040f),
    COMPANY_HEADER("نام مرکز، مجوز و سریال", supportsCustomText = true, baseHalfW = 0.26f, baseHalfH = 0.042f),
    ATTENDEE_NAME("نام فراگیر و خط طلایی", supportsCustomText = false, baseHalfW = 0.25f, baseHalfH = 0.055f),
    BODY_TEXT("متن اصلی گواهینامه", supportsCustomText = false, baseHalfW = 0.29f, baseHalfH = 0.072f),
    DETAILS_BAR("جدول نمرات، کد و تاریخ", supportsCustomText = false, baseHalfW = 0.30f, baseHalfH = 0.058f),
    QR_CODE("کد QR استعلام اصالت", supportsCustomText = false, baseHalfW = 0.068f, baseHalfH = 0.095f),
    INSTRUCTOR_SIG("خط و امضای مدرس", supportsCustomText = true, baseHalfW = 0.115f, baseHalfH = 0.072f),
    DIRECTOR_SIG("خط و امضای مدیریت", supportsCustomText = true, baseHalfW = 0.115f, baseHalfH = 0.072f),
    COMPANY_STAMP("مهر رسمی شرکت", supportsCustomText = false, baseHalfW = 0.072f, baseHalfH = 0.095f)
}

data class CertElementSpec(
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
    val customText: String = ""
) {
    fun clamped(): CertElementSpec = copy(
        x = x.coerceIn(0.08f, 0.94f),
        y = y.coerceIn(0.07f, 0.93f),
        scale = scale.coerceIn(0.55f, 1.75f)
    )
}

data class CertificateLayoutConfig(
    val elements: Map<CertElementKey, CertElementSpec>
) {
    fun spec(key: CertElementKey): CertElementSpec =
        elements[key] ?: default().elements.getValue(key)

    fun withUpdated(key: CertElementKey, transform: (CertElementSpec) -> CertElementSpec): CertificateLayoutConfig {
        val current = spec(key)
        return copy(elements = elements + (key to transform(current).clamped()))
    }

    fun toJson(): String {
        val root = JSONObject()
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
        fun default(): CertificateLayoutConfig = CertificateLayoutConfig(
            mapOf(
                CertElementKey.EN_TITLE to CertElementSpec(x = 0.59f, y = 0.145f, scale = 1.0f, visible = true, customText = "CERTIFICATE"),
                CertElementKey.FA_SUBTITLE to CertElementSpec(x = 0.60f, y = 0.235f, scale = 1.0f, visible = true, customText = "گواهینامه پایان دوره آموزشی تخصصی"),
                CertElementKey.COMPANY_HEADER to CertElementSpec(x = 0.60f, y = 0.305f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.ATTENDEE_NAME to CertElementSpec(x = 0.60f, y = 0.420f, scale = 1.0f, visible = true),
                CertElementKey.BODY_TEXT to CertElementSpec(x = 0.60f, y = 0.540f, scale = 1.0f, visible = true),
                CertElementKey.DETAILS_BAR to CertElementSpec(x = 0.60f, y = 0.675f, scale = 1.0f, visible = true),
                CertElementKey.QR_CODE to CertElementSpec(x = 0.345f, y = 0.835f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG to CertElementSpec(x = 0.545f, y = 0.840f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG to CertElementSpec(x = 0.785f, y = 0.840f, scale = 1.0f, visible = true),
                CertElementKey.COMPANY_STAMP to CertElementSpec(x = 0.885f, y = 0.775f, scale = 1.0f, visible = true)
            )
        )

        fun classicDefault(): CertificateLayoutConfig = CertificateLayoutConfig(
            mapOf(
                CertElementKey.EN_TITLE to CertElementSpec(x = 0.50f, y = 0.11f, scale = 0.85f, visible = false, customText = "CERTIFICATE"),
                CertElementKey.FA_SUBTITLE to CertElementSpec(x = 0.50f, y = 0.245f, scale = 1.0f, visible = true, customText = "گواهینامه پایان دوره آموزشی تخصصی ایمنی و HSE"),
                CertElementKey.COMPANY_HEADER to CertElementSpec(x = 0.50f, y = 0.145f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.ATTENDEE_NAME to CertElementSpec(x = 0.50f, y = 0.34f, scale = 1.0f, visible = true),
                CertElementKey.BODY_TEXT to CertElementSpec(x = 0.50f, y = 0.45f, scale = 1.0f, visible = true),
                CertElementKey.DETAILS_BAR to CertElementSpec(x = 0.50f, y = 0.585f, scale = 1.08f, visible = true),
                CertElementKey.QR_CODE to CertElementSpec(x = 0.155f, y = 0.785f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG to CertElementSpec(x = 0.44f, y = 0.785f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG to CertElementSpec(x = 0.74f, y = 0.785f, scale = 1.0f, visible = true),
                CertElementKey.COMPANY_STAMP to CertElementSpec(x = 0.865f, y = 0.76f, scale = 1.0f, visible = true)
            )
        )

        fun fromJson(json: String?, templateStyle: String = "BLACK_GOLD"): CertificateLayoutConfig {
            val base = if (templateStyle.equals("BLACK_GOLD", true)) default() else classicDefault()
            if (json.isNullOrBlank()) return base
            return try {
                val root = JSONObject(json)
                val merged = base.elements.toMutableMap()
                CertElementKey.entries.forEach { key ->
                    if (root.has(key.name)) {
                        val obj = root.optJSONObject(key.name)
                        if (obj != null) {
                            val d = base.spec(key)
                            merged[key] = CertElementSpec(
                                x = obj.optDouble("x", d.x.toDouble()).toFloat(),
                                y = obj.optDouble("y", d.y.toDouble()).toFloat(),
                                scale = obj.optDouble("scale", d.scale.toDouble()).toFloat(),
                                visible = obj.optBoolean("visible", d.visible),
                                customText = obj.optString("text", d.customText)
                            ).clamped()
                        }
                    }
                }
                CertificateLayoutConfig(merged)
            } catch (_: Exception) {
                base
            }
        }

        fun resolveFor(
            courseJson: String?,
            workspaceDefaultJson: String?,
            templateStyle: String = "BLACK_GOLD"
        ): CertificateLayoutConfig {
            val effective = when {
                !courseJson.isNullOrBlank() -> courseJson
                !workspaceDefaultJson.isNullOrBlank() -> workspaceDefaultJson
                else -> null
            }
            return fromJson(effective, templateStyle)
        }
    }
}

package com.example.model

import org.json.JSONObject

enum class CertElementKey(
    val labelFa: String,
    val supportsCustomText: Boolean = false,
    val supportsFont: Boolean = false,
    val baseHalfW: Float,
    val baseHalfH: Float
) {
    EN_TITLE("تیتر انگلیسی (CERTIFICATE)", supportsCustomText = true, supportsFont = true, baseHalfW = 0.22f, baseHalfH = 0.055f),
    FA_SUBTITLE("تیتر فارسی گواهینامه", supportsCustomText = true, supportsFont = true, baseHalfW = 0.24f, baseHalfH = 0.040f),
    COMPANY_HEADER("نام مرکز، مجوز و سریال", supportsCustomText = true, supportsFont = true, baseHalfW = 0.26f, baseHalfH = 0.042f),
    ATTENDEE_NAME("نام فراگیر", supportsCustomText = true, supportsFont = true, baseHalfW = 0.25f, baseHalfH = 0.036f),
    NAME_DIVIDER_LINE("خط زیر نام (خط تیره)", supportsCustomText = false, supportsFont = false, baseHalfW = 0.24f, baseHalfH = 0.018f),
    BODY_TEXT("متن اصلی گواهینامه", supportsCustomText = true, supportsFont = true, baseHalfW = 0.29f, baseHalfH = 0.072f),
    DETAILS_BAR("جدول نمرات، کد و تاریخ", supportsCustomText = false, supportsFont = true, baseHalfW = 0.30f, baseHalfH = 0.058f),
    QR_CODE("کد QR استعلام اصالت", supportsCustomText = false, supportsFont = true, baseHalfW = 0.064f, baseHalfH = 0.090f),
    INSTRUCTOR_SIG("خط و عنوان مدرس", supportsCustomText = true, supportsFont = true, baseHalfW = 0.095f, baseHalfH = 0.036f),
    TECH_DIRECTOR_SIG("خط و عنوان مدیر فنی", supportsCustomText = true, supportsFont = true, baseHalfW = 0.095f, baseHalfH = 0.036f),
    DIRECTOR_SIG("خط و عنوان مدیریت", supportsCustomText = true, supportsFont = true, baseHalfW = 0.095f, baseHalfH = 0.036f),
    INSTRUCTOR_SIG_IMG("امضای مدرس (مستقل)", supportsCustomText = false, supportsFont = false, baseHalfW = 0.082f, baseHalfH = 0.056f),
    TECH_DIRECTOR_SIG_IMG("امضای مدیر فنی (مستقل)", supportsCustomText = false, supportsFont = false, baseHalfW = 0.082f, baseHalfH = 0.056f),
    DIRECTOR_SIG_IMG("امضای مدیریت (مستقل)", supportsCustomText = false, supportsFont = false, baseHalfW = 0.082f, baseHalfH = 0.056f),
    COMPANY_STAMP("مهر شرکت (مستقل)", supportsCustomText = false, supportsFont = false, baseHalfW = 0.068f, baseHalfH = 0.092f)
}

data class CertElementSpec(
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
    val customText: String = "",
    val fontKey: String = ""
) {
    fun clamped(): CertElementSpec = copy(
        x = x.coerceIn(0.06f, 0.95f),
        y = y.coerceIn(0.06f, 0.94f),
        scale = scale.coerceIn(0.50f, 1.85f)
    )
}

data class CertificateLayoutConfig(
    val elements: Map<CertElementKey, CertElementSpec>,
    val defaultFontKey: String = ""
) {
    fun spec(key: CertElementKey): CertElementSpec =
        elements[key] ?: default().elements.getValue(key)

    fun effectiveFontKey(key: CertElementKey): String =
        spec(key).fontKey.ifBlank { defaultFontKey }

    fun withUpdated(key: CertElementKey, transform: (CertElementSpec) -> CertElementSpec): CertificateLayoutConfig {
        val current = spec(key)
        return copy(elements = elements + (key to transform(current).clamped()))
    }

    fun applyFontToAllTextElements(fontKey: String): CertificateLayoutConfig {
        val updated = elements.mapValues { (key, spec) ->
            if (key.supportsFont) spec.copy(fontKey = "") else spec
        }
        return copy(elements = updated, defaultFontKey = fontKey)
    }

    fun toJson(): String {
        val root = JSONObject()
        if (defaultFontKey.isNotBlank()) {
            root.put("defaultFont", defaultFontKey)
        }
        elements.forEach { (key, spec) ->
            val obj = JSONObject()
            obj.put("x", spec.x.toDouble())
            obj.put("y", spec.y.toDouble())
            obj.put("scale", spec.scale.toDouble())
            obj.put("visible", spec.visible)
            if (spec.customText.isNotBlank()) obj.put("text", spec.customText)
            if (spec.fontKey.isNotBlank()) obj.put("font", spec.fontKey)
            root.put(key.name, obj)
        }
        return root.toString()
    }

    companion object {
        const val DEFAULT_BODY_TEMPLATE =
            "بدین‌وسیله گواهی می‌شود جناب آقای / سرکار خانم «{نام}» با کد ملی «{کد_ملی}» معرفی‌شده از سوی «{شرکت}»، " +
                "دوره آموزشی تخصصی «{دوره}» را به مدت {مدت} ساعت آموزشی در تاریخ {تاریخ} با موفقیت به پایان رسانده و امتیاز استاندارد لازم را کسب نموده‌اند."

        fun renderAttendeeName(template: String, attendeeName: String): String {
            val cleanName = attendeeName.ifBlank { "نام و نام خانوادگی فراگیر" }
            if (template.isBlank()) return cleanName
            return if (template.contains("{نام}")) {
                template.replace("{نام}", attendeeName.ifBlank { "فراگیر" })
            } else {
                template
            }
        }

        fun renderBodyText(
            template: String,
            attendeeName: String,
            nationalId: String,
            clientName: String,
            courseTitle: String,
            durationHoursText: String,
            periodOrDate: String,
            certNo: String,
            scoreText: String
        ): String {
            val base = template.ifBlank { DEFAULT_BODY_TEMPLATE }
            return base
                .replace("{نام}", attendeeName.ifBlank { "فراگیر" })
                .replace("{کد_ملی}", nationalId.ifBlank { "-" })
                .replace("{شرکت}", clientName.ifBlank { "متقاضی آزاد" })
                .replace("{دوره}", courseTitle)
                .replace("{مدت}", durationHoursText)
                .replace("{تاریخ}", periodOrDate)
                .replace("{شماره}", certNo)
                .replace("{نمره}", scoreText)
        }

        fun default(): CertificateLayoutConfig = CertificateLayoutConfig(
            mapOf(
                CertElementKey.EN_TITLE to CertElementSpec(x = 0.59f, y = 0.135f, scale = 1.0f, visible = true, customText = "CERTIFICATE"),
                CertElementKey.FA_SUBTITLE to CertElementSpec(x = 0.60f, y = 0.220f, scale = 1.0f, visible = true, customText = "گواهینامه پایان دوره آموزشی تخصصی"),
                CertElementKey.COMPANY_HEADER to CertElementSpec(x = 0.60f, y = 0.288f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.ATTENDEE_NAME to CertElementSpec(x = 0.60f, y = 0.376f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.NAME_DIVIDER_LINE to CertElementSpec(x = 0.60f, y = 0.422f, scale = 1.0f, visible = true, customText = "GOLD"),
                CertElementKey.BODY_TEXT to CertElementSpec(x = 0.60f, y = 0.510f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.DETAILS_BAR to CertElementSpec(x = 0.60f, y = 0.640f, scale = 1.0f, visible = true),
                CertElementKey.QR_CODE to CertElementSpec(x = 0.315f, y = 0.820f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG to CertElementSpec(x = 0.475f, y = 0.870f, scale = 1.0f, visible = true),
                CertElementKey.TECH_DIRECTOR_SIG to CertElementSpec(x = 0.665f, y = 0.870f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG to CertElementSpec(x = 0.855f, y = 0.870f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG_IMG to CertElementSpec(x = 0.475f, y = 0.790f, scale = 1.0f, visible = true),
                CertElementKey.TECH_DIRECTOR_SIG_IMG to CertElementSpec(x = 0.665f, y = 0.790f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG_IMG to CertElementSpec(x = 0.855f, y = 0.790f, scale = 1.0f, visible = true),
                CertElementKey.COMPANY_STAMP to CertElementSpec(x = 0.765f, y = 0.745f, scale = 1.0f, visible = true)
            )
        )

        fun classicDefault(): CertificateLayoutConfig = CertificateLayoutConfig(
            mapOf(
                CertElementKey.EN_TITLE to CertElementSpec(x = 0.50f, y = 0.11f, scale = 0.85f, visible = false, customText = "CERTIFICATE"),
                CertElementKey.FA_SUBTITLE to CertElementSpec(x = 0.50f, y = 0.240f, scale = 1.0f, visible = true, customText = "گواهینامه پایان دوره آموزشی تخصصی ایمنی و HSE"),
                CertElementKey.COMPANY_HEADER to CertElementSpec(x = 0.50f, y = 0.145f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.ATTENDEE_NAME to CertElementSpec(x = 0.50f, y = 0.318f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.NAME_DIVIDER_LINE to CertElementSpec(x = 0.50f, y = 0.362f, scale = 1.0f, visible = true, customText = "GOLD"),
                CertElementKey.BODY_TEXT to CertElementSpec(x = 0.50f, y = 0.445f, scale = 1.0f, visible = true, customText = ""),
                CertElementKey.DETAILS_BAR to CertElementSpec(x = 0.50f, y = 0.575f, scale = 1.05f, visible = true),
                CertElementKey.QR_CODE to CertElementSpec(x = 0.140f, y = 0.800f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG to CertElementSpec(x = 0.365f, y = 0.840f, scale = 1.0f, visible = true),
                CertElementKey.TECH_DIRECTOR_SIG to CertElementSpec(x = 0.585f, y = 0.840f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG to CertElementSpec(x = 0.805f, y = 0.840f, scale = 1.0f, visible = true),
                CertElementKey.INSTRUCTOR_SIG_IMG to CertElementSpec(x = 0.365f, y = 0.760f, scale = 1.0f, visible = true),
                CertElementKey.TECH_DIRECTOR_SIG_IMG to CertElementSpec(x = 0.585f, y = 0.760f, scale = 1.0f, visible = true),
                CertElementKey.DIRECTOR_SIG_IMG to CertElementSpec(x = 0.805f, y = 0.760f, scale = 1.0f, visible = true),
                CertElementKey.COMPANY_STAMP to CertElementSpec(x = 0.700f, y = 0.720f, scale = 1.0f, visible = true)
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
                                customText = obj.optString("text", d.customText),
                                fontKey = obj.optString("font", d.fontKey)
                            ).clamped()
                        }
                    }
                }
                // Legacy compatibility: if saved JSON predates NAME_DIVIDER_LINE, anchor line cleanly below ATTENDEE_NAME
                if (root.has(CertElementKey.ATTENDEE_NAME.name) && !root.has(CertElementKey.NAME_DIVIDER_LINE.name)) {
                    val savedAtt = merged.getValue(CertElementKey.ATTENDEE_NAME)
                    merged[CertElementKey.NAME_DIVIDER_LINE] = CertElementSpec(
                        x = savedAtt.x,
                        y = savedAtt.y + 0.027f * savedAtt.scale,
                        scale = savedAtt.scale,
                        visible = savedAtt.visible,
                        customText = "GOLD"
                    ).clamped()
                }
                val defFont = root.optString("defaultFont", "")
                CertificateLayoutConfig(merged, defaultFontKey = defFont)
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

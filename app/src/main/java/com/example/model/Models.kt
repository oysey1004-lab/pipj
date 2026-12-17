package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

inline fun <reified T : Enum<T>> safeEnumOf(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

// ==================== ENUMS ====================

enum class UserRole(val labelFa: String, val shortLabelFa: String) {
    ADMIN("مدیرعامل / مدیر سیستم", "مدیرعامل"),
    ACCOUNTANT("حسابدار / مالی", "حسابدار"),
    PROJECT_MANAGER("سرپرست پیمان / پروژه", "سرپرست پیمان"),
    ADMIN_OFFICER("مسئول امور اداری و دفتری", "امور اداری"),
    INSPECTOR("بازرس / کارشناس ایمنی", "کارشناس"),
    INSTRUCTOR("مدرس دوره آموزشی", "مدرس")
}

enum class StaffPermission(val labelFa: String, val groupFa: String) {
    DASHBOARD("داشبورد و استعلام گواهینامه", "عمومی"),
    CASES_VIEW("مشاهده پرونده‌های بازرسی", "بازرسی فنی"),
    CASE_FINANCE("ایجاد پرونده، فاکتور و دریافت‌ها", "بازرسی فنی"),
    CASE_FIELD("نتایج میدانی، چک‌لیست و عدم انطباق", "بازرسی فنی"),
    CONTRACTING_OPS("قراردادها، فهرست‌بها و گزارش روزانه", "پیمانکاری"),
    CONTRACTING_FINANCE("تأیید مالی صورت‌وضعیت و سپرده‌ها", "پیمانکاری"),
    COURSES_VIEW("مشاهده دوره‌های آموزشی", "آموزش"),
    COURSE_MANAGE("مدیریت دوره، ثبت‌نام، فاکتور و گواهینامه", "آموزش"),
    COURSE_TEACH("حضور و غیاب و نمرات تئوری/عملی", "آموزش"),
    LETTERS_MEETINGS("دبیرخانه، نامه‌ها و صورتجلسات", "اداری و منابع انسانی"),
    OFFICE_TASKS("مدیریت کارتابل وظایف اداری", "اداری و منابع انسانی"),
    LEAVE_SELF("ثبت و پیگیری مرخصی شخصی", "اداری و منابع انسانی"),
    REVIEW_LEAVES("تأیید / رد مرخصی همکاران", "اداری و منابع انسانی"),
    PAYROLL("محاسبه و صدور لیست حقوق", "مالی و حسابداری"),
    ACCOUNTING("حسابداری دوبل، چک، خرید و تنخواه‌داری", "مالی و حسابداری"),
    PETTY_CASH_SELF("مشاهده گردش تنخواه شخصی", "مالی و حسابداری"),
    CLIENTS_MANAGE("افزودن و ویرایش کارفرمایان", "پایه و تنظیمات"),
    EQUIPMENT_LAB("مدیریت تجهیزات کالیبره و کارفرما", "پایه و تنظیمات"),
    EQUIPMENT_OFFICE("مدیریت اموال و تحویل تجهیزات اداری", "پایه و تنظیمات"),
    SERVICES_SETTINGS("فرم‌ساز، تنظیمات شرکت، مهر و پشتیبان", "پایه و تنظیمات"),
    TEAM_MANAGE("مدیریت پرسنل، نقش‌ها و کد دعوت", "پایه و تنظیمات");

    companion object {
        fun defaultsForRole(role: UserRole): Set<StaffPermission> = when (role) {
            UserRole.ADMIN -> entries.toSet()
            UserRole.ACCOUNTANT -> setOf(
                DASHBOARD, CASES_VIEW, CASE_FINANCE, CONTRACTING_FINANCE,
                COURSES_VIEW, COURSE_MANAGE, PAYROLL, ACCOUNTING,
                CLIENTS_MANAGE, LEAVE_SELF, PETTY_CASH_SELF
            )
            UserRole.PROJECT_MANAGER -> setOf(
                CONTRACTING_OPS, OFFICE_TASKS, LEAVE_SELF, PETTY_CASH_SELF
            )
            UserRole.ADMIN_OFFICER -> setOf(
                LETTERS_MEETINGS, OFFICE_TASKS, EQUIPMENT_OFFICE, LEAVE_SELF
            )
            UserRole.INSPECTOR -> setOf(
                CASES_VIEW, CASE_FIELD, PETTY_CASH_SELF, LEAVE_SELF
            )
            UserRole.INSTRUCTOR -> setOf(
                COURSES_VIEW, COURSE_TEACH, PETTY_CASH_SELF, LEAVE_SELF
            )
        }

        fun defaultsForRoles(roles: Collection<UserRole>): Set<StaffPermission> {
            if (roles.isEmpty()) return defaultsForRole(UserRole.INSPECTOR)
            val acc = linkedSetOf<StaffPermission>()
            roles.forEach { acc += defaultsForRole(it) }
            return acc
        }
    }
}

enum class CommissionMode(val labelFa: String) {
    PERCENT_GROSS("درصد از مبلغ ناخالص"),
    PERCENT_NET("درصد از خالص پس از کسر هزینه"),
    FIXED("مبلغ ثابت هر پرونده"),
    HOURLY("ساعتی"),
    PER_STUDENT("به ازای هر فراگیر"),
    NONE("بدون کارمزد")
}

enum class CostCenter(val labelFa: String) {
    INSPECTION("مرکز هزینه بازرسی"),
    TRAINING("مرکز هزینه آموزش"),
    CONTRACTING("مرکز هزینه پیمانکاری"),
    GENERAL("عمومی و ستادی")
}

enum class EquipmentKind(val labelFa: String) {
    LAB_INSTRUMENT("تجهیز کالیبراسیون شرکت"),
    CLIENT_ASSET("تجهیز / دارایی کارفرما"),
    OFFICE_ASSET("اموال اداری و تجهیز دفتر")
}

enum class CourseStatus(val labelFa: String) {
    PLANNED("برنامه‌ریزی شده"),
    ONGOING("در حال برگزاری"),
    COMPLETED("خاتمه‌یافته")
}

enum class NcStatus(val labelFa: String) {
    OPEN("باز"),
    FIXED("رفع‌شده (در انتظار تأیید)"),
    CLOSED("بسته و تأیید شده")
}

enum class ChequeDirection(val labelFa: String) {
    IN("دریافتنی"),
    OUT("پرداختنی")
}

enum class ChequeStatus(val labelFa: String) {
    PENDING("در جریان"),
    CASHED("وصول / پاس شده"),
    BOUNCED("برگشتی"),
    ENDORSED("خرج‌شده"),
    VOID("ابطال")
}

enum class PettyCashType(val labelFa: String) {
    ADVANCE("پرداخت تنخواه"),
    EXPENSE("هزینه میدانی"),
    SETTLEMENT("تسویه تنخواه")
}

// ==================== EMBEDDED SUB-MODELS ====================

@Keep
@IgnoreExtraProperties
data class LineItem(
    val description: String = "",
    val qty: Double = 1.0,
    val unit: String = "عدد",
    val unitPrice: Double = 0.0,
    val vatApplicable: Boolean = true,
    val moadianServiceId: String = ""
) {
    fun lineTotal(): Double = (qty.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0))

    fun toMap(): Map<String, Any> = buildMap {
        put("description", description)
        put("qty", qty)
        put("unit", unit.ifBlank { "عدد" })
        put("unitPrice", unitPrice)
        put("vatApplicable", vatApplicable)
        if (moadianServiceId.isNotBlank()) put("moadianServiceId", moadianServiceId.trim())
    }
}

data class InvoiceTotals(
    val subTotal: Double,
    val discount: Double,
    val netAmount: Double,
    val taxableNet: Double,
    val exemptNet: Double,
    val vatAmount: Double,
    val grandTotal: Double
)

fun computeInvoiceTotals(
    items: List<LineItem>,
    discount: Double,
    vatPercent: Double
): InvoiceTotals {
    val subTotal = items.sumOf { (it.qty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
    val effDisc = discount.coerceIn(0.0, subTotal)
    val net = (subTotal - effDisc).coerceAtLeast(0.0)
    val taxableGross = items.filter { it.vatApplicable }
        .sumOf { (it.qty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
    val factor = if (subTotal > 0.0) net / subTotal else 0.0
    val taxableNet = kotlin.math.round(taxableGross * factor)
    val exemptNet = (net - taxableNet).coerceAtLeast(0.0)
    val vat = if (vatPercent > 0.0 && taxableNet > 0.0) {
        kotlin.math.round(taxableNet * vatPercent / 100.0)
    } else 0.0
    return InvoiceTotals(
        subTotal = subTotal,
        discount = effDisc,
        netAmount = net,
        taxableNet = taxableNet,
        exemptNet = exemptNet,
        vatAmount = vat,
        grandTotal = net + vat
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    val dateShamsi: String = "",
    val amount: Double = 0.0,
    val method: String = "واریز بانکی",
    val refNo: String = "",
    val bankAccountId: String = ""
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("dateShamsi", dateShamsi)
        put("amount", amount)
        put("method", method)
        put("refNo", refNo)
        if (bankAccountId.isNotBlank()) put("bankAccountId", bankAccountId)
    }
}

@Keep
@IgnoreExtraProperties
data class TestResultItem(
    val label: String = "",
    val unit: String = "",
    val operator: String = "<=",
    val limit: String = "",
    val measured: String = "",
    val manualResult: String = "",
    val equipTypeFilter: String = "",
    val identifier: String = "",
    val note: String = ""
) {
    fun evaluate(): String {
        if (operator.equals("manual", ignoreCase = true)) {
            return InspectionReportFilter.normalizeManualResult(manualResult)
        }
        val m = com.example.util.ShamsiCalendar.parseDoubleOrNull(measured) ?: return ""
        val l = com.example.util.ShamsiCalendar.parseDoubleOrNull(limit) ?: return ""
        val ok = when (operator.trim()) {
            "<=" -> m <= l
            ">=" -> m >= l
            "<" -> m < l
            ">" -> m > l
            "==" -> m == l
            else -> true
        }
        return if (ok) "قبول" else "مردود"
    }

    fun hasEnteredValue(): Boolean {
        return if (operator.equals("manual", ignoreCase = true)) {
            InspectionReportFilter.normalizeManualResult(manualResult).isNotBlank()
        } else {
            measured.trim().isNotBlank()
        }
    }

    fun displayTitle(): String {
        val cleanId = identifier.trim()
        return if (cleanId.isNotBlank()) "${label.trim()} — شناسه: $cleanId" else label.trim()
    }

    fun ncSourceKey(): String {
        val cleanLabel = label.trim()
        val cleanId = identifier.trim()
        return if (cleanId.isBlank()) {
            cleanLabel.take(160)
        } else {
            "$cleanLabel [شناسه: $cleanId]".take(160)
        }
    }

    fun toMap(): Map<String, Any> = mapOf(
        "label" to label,
        "unit" to unit,
        "operator" to operator,
        "limit" to limit,
        "measured" to measured,
        "manualResult" to manualResult,
        "equipTypeFilter" to equipTypeFilter,
        "identifier" to identifier,
        "note" to note
    )
}

object InspectionReportFilter {
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val TRAILING_DIGITS_CAPTURE_REGEX = Regex("^(.*?)([0-9۰-۹٠-٩]+)$")
    private val TRAILING_DIGITS_ONLY_REGEX = Regex("[0-9۰-۹٠-٩]+$")

    private val LEGACY_LABEL_ALIASES: Map<String, String> by lazy {
        mapOf(
            normalizeLabelKey("تست نجات اضطراری (Blackout / UPS / چرخ دستی / شیر دستی)") to
                "تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)"
        )
    }

    fun normalizeManualResult(raw: String): String {
        val cleaned = raw.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(WHITESPACE_REGEX, " ")
        if (cleaned.isBlank()) return ""
        return when (cleaned.lowercase()) {
            "قبول", "تایید", "تأیید", "منطبق", "pass", "ok", "true" -> "قبول"
            "مردود", "رد", "نامنطبق", "fail", "false" -> "مردود"
            "عدم شمول", "غیرمرتبط", "na", "n/a" -> "عدم شمول"
            else -> cleaned
        }
    }

    private fun toLatinDigitsRaw(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun toPersianDigitsRaw(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '0'..'9' -> sb.append(('۰'.code + (ch.code - '0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeIdentifierKey(raw: String): String =
        toLatinDigitsRaw(raw.trim())
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(WHITESPACE_REGEX, " ")
            .lowercase()

    fun suggestNextEquipmentIdentifier(
        currentIdentifier: String,
        existingIdentifiers: Collection<String>
    ): String {
        val used = existingIdentifiers.map { normalizeIdentifierKey(it) }.filter { it.isNotBlank() }.toSet()
        val base = currentIdentifier.trim()
        if (base.isBlank()) {
            var n = 2
            while (n <= 500) {
                val candidate = "مورد ${toPersianDigitsRaw(n.toString())}"
                if (normalizeIdentifierKey(candidate) !in used) return candidate
                n++
            }
            return "مورد ${toPersianDigitsRaw((used.size + 2).toString())}"
        }
        val trailingMatch = TRAILING_DIGITS_CAPTURE_REGEX.find(base)
        if (trailingMatch != null) {
            val prefix = trailingMatch.groupValues[1]
            val numRaw = trailingMatch.groupValues[2]
            val usesPersian = numRaw.any { it in '۰'..'۹' }
            val padWidth = if (numRaw.startsWith("0") || numRaw.startsWith("۰") || numRaw.startsWith("٠")) numRaw.length else 0
            val startNum = toLatinDigitsRaw(numRaw).toIntOrNull() ?: 1
            var nextNum = startNum + 1
            while (nextNum <= startNum + 500) {
                val rawDigits = if (padWidth > 1) nextNum.toString().padStart(padWidth, '0') else nextNum.toString()
                val formattedDigits = if (usesPersian) toPersianDigitsRaw(rawDigits) else rawDigits
                val candidate = "$prefix$formattedDigits"
                if (normalizeIdentifierKey(candidate) !in used) return candidate
                nextNum++
            }
        }
        val useLatinStyle = base.any { it in 'A'..'Z' || it in 'a'..'z' } && base.none { it in '\u0600'..'\u06FF' }
        val sep = if (base.endsWith("-") || base.endsWith("_") || base.endsWith(" ")) "" else if (useLatinStyle) "-" else " "
        var seq = 2
        while (seq <= 500) {
            val suffix = if (useLatinStyle) seq.toString() else toPersianDigitsRaw(seq.toString())
            val candidate = "$base$sep$suffix"
            if (normalizeIdentifierKey(candidate) !in used) return candidate
            seq++
        }
        return "$base$sep${toPersianDigitsRaw((used.size + 2).toString())}"
    }

    fun expandEquipmentIdentifiers(
        baseIdentifier: String,
        count: Int,
        existingIdentifiers: Collection<String> = emptyList()
    ): List<String> {
        val safeCount = count.coerceIn(1, 20)
        val cleanBase = baseIdentifier.trim()
        if (safeCount == 1) {
            return listOf(cleanBase)
        }
        val tracking = existingIdentifiers.toMutableList()
        val result = ArrayList<String>(safeCount)
        if (cleanBase.isBlank()) {
            var n = 1
            while (result.size < safeCount && n <= 500) {
                val cand = "مورد ${toPersianDigitsRaw(n.toString())}"
                val key = normalizeIdentifierKey(cand)
                if (tracking.none { normalizeIdentifierKey(it) == key }) {
                    result += cand
                    tracking += cand
                }
                n++
            }
            return result
        }
        val hasTrailingDigits = TRAILING_DIGITS_ONLY_REGEX.containsMatchIn(cleanBase)
        val initialCandidate = if (hasTrailingDigits) {
            cleanBase
        } else {
            val useLatinStyle = cleanBase.any { it in 'A'..'Z' || it in 'a'..'z' } && cleanBase.none { it in '\u0600'..'\u06FF' }
            val sep = if (cleanBase.endsWith("-") || cleanBase.endsWith("_") || cleanBase.endsWith(" ")) "" else if (useLatinStyle) "-" else " "
            val firstDigit = if (useLatinStyle) "1" else "۱"
            "$cleanBase$sep$firstDigit"
        }
        var current = initialCandidate
        if (tracking.any { normalizeIdentifierKey(it) == normalizeIdentifierKey(current) }) {
            current = suggestNextEquipmentIdentifier(current, tracking)
        }
        result += current
        tracking += current
        while (result.size < safeCount) {
            val next = suggestNextEquipmentIdentifier(current, tracking)
            result += next
            tracking += next
            current = next
        }
        return result
    }

    fun normalizeLabelKey(raw: String): String =
        raw.trim().replace('ي', 'ی').replace('ك', 'ک').replace(WHITESPACE_REGEX, " ")

    fun canonicalLabel(raw: String): String {
        val norm = normalizeLabelKey(raw)
        return LEGACY_LABEL_ALIASES[norm] ?: raw.trim()
    }

    fun canonicalLabelKey(raw: String): String {
        val norm = normalizeLabelKey(raw)
        val mapped = LEGACY_LABEL_ALIASES[norm]
        return if (mapped != null) normalizeLabelKey(mapped) else norm
    }

    fun mergeTemplateTestsPreservingDuplicates(
        sourceList: List<TestResultItem>,
        stdTests: List<TestTemplateDef>
    ): List<TestResultItem> {
        val uniqueStdTests = stdTests.distinctBy { normalizeLabelKey(it.label) }
        if (sourceList.isEmpty()) {
            return uniqueStdTests.map { st ->
                TestResultItem(
                    label = st.label,
                    unit = st.unit,
                    operator = st.operator,
                    limit = st.defaultLimit,
                    equipTypeFilter = st.equipTypeFilter
                )
            }
        }
        val stdByLabel = uniqueStdTests.associateBy { normalizeLabelKey(it.label) }
        val enrichedExisting = sourceList.map { prev ->
            val canonKey = canonicalLabelKey(prev.label)
            val st = stdByLabel[canonKey]
            val cleanManual = if (prev.operator.equals("manual", ignoreCase = true)) {
                normalizeManualResult(prev.manualResult)
            } else {
                prev.manualResult.trim()
            }
            val cleanMeasured = prev.measured.trim()
            val aliasLabel = LEGACY_LABEL_ALIASES[normalizeLabelKey(prev.label)]
            val migratedLabel = st?.label ?: aliasLabel ?: prev.label
            val migrated = if (st != null) {
                prev.copy(
                    label = migratedLabel,
                    unit = st.unit.ifBlank { prev.unit },
                    operator = st.operator.ifBlank { prev.operator },
                    limit = prev.limit.ifBlank { st.defaultLimit },
                    equipTypeFilter = st.equipTypeFilter.ifBlank { prev.equipTypeFilter },
                    measured = cleanMeasured,
                    manualResult = cleanManual
                )
            } else {
                prev.copy(
                    label = migratedLabel,
                    measured = cleanMeasured,
                    manualResult = cleanManual
                )
            }
            migrated to (migratedLabel != prev.label)
        }
        // If legacy alias collided with an already-existing canonical row with the same identifier,
        // collapse the legacy duplicate safely without losing user input or multi-equipment duplicates.
        val canonicalKeysAlreadyEntered = enrichedExisting
            .filter { (row, wasMigrated) -> !wasMigrated && row.hasEnteredValue() }
            .map { (row, _) -> normalizeLabelKey(row.label) to normalizeIdentifierKey(row.identifier) }
            .toSet()

        val dedupedFromAliases = enrichedExisting.filter { (row, wasMigrated) ->
            if (!wasMigrated) return@filter true
            val pair = normalizeLabelKey(row.label) to normalizeIdentifierKey(row.identifier)
            if (pair in canonicalKeysAlreadyEntered) {
                // Canonical row already holds a value for this equipment slot; drop legacy ghost row.
                false
            } else {
                true
            }
        }.map { it.first }

        val nonBlankLabelKeys = dedupedFromAliases
            .filter { row ->
                row.hasEnteredValue() ||
                    row.identifier.trim().isNotBlank() ||
                    row.note.trim().isNotBlank()
            }
            .map { normalizeLabelKey(it.label) }
            .toSet()

        val seenEmptyLabels = HashSet<String>()
        val collapsedExisting = dedupedFromAliases.filter { row ->
            val isBlankRow = !row.hasEnteredValue() &&
                row.identifier.trim().isBlank() &&
                row.note.trim().isBlank()
            if (isBlankRow) {
                val key = normalizeLabelKey(row.label)
                key !in nonBlankLabelKeys && seenEmptyLabels.add(key)
            } else {
                true
            }
        }
        val existingLabels = collapsedExisting.map { normalizeLabelKey(it.label) }.toSet()
        val missingStandard = uniqueStdTests
            .filter { normalizeLabelKey(it.label) !in existingLabels }
            .map { st ->
                TestResultItem(
                    label = st.label,
                    unit = st.unit,
                    operator = st.operator,
                    limit = st.defaultLimit,
                    equipTypeFilter = st.equipTypeFilter
                )
            }
        return collapsedExisting + missingStandard
    }

    fun duplicateTestResultWithNextIdentifier(
        allTests: List<TestResultItem>,
        targetIndex: Int
    ): List<TestResultItem> {
        if (targetIndex !in allTests.indices) return allTests
        val target = allTests[targetIndex]
        val targetKey = normalizeLabelKey(target.label)
        val existingSameLabelIds = allTests
            .filter { normalizeLabelKey(it.label) == targetKey }
            .map { it.identifier }
        val nextId = suggestNextEquipmentIdentifier(target.identifier, existingSameLabelIds)
        val clone = target.copy(
            measured = "",
            manualResult = "",
            identifier = nextId
        )
        val mutable = allTests.toMutableList()
        mutable.add(targetIndex + 1, clone)
        return mutable
    }

    fun distinctEvaluatedIdentifiers(tests: List<TestResultItem>): List<String> {
        val seenKeys = LinkedHashSet<String>()
        val result = ArrayList<String>()
        tests.forEach { t ->
            val clean = t.identifier.trim()
            if (clean.isNotBlank()) {
                val key = normalizeIdentifierKey(clean)
                if (seenKeys.add(key)) {
                    result += clean
                }
            }
        }
        return result
    }

    fun printableTests(tests: List<TestResultItem>): List<TestResultItem> =
        tests.filter { it.hasEnteredValue() }

    fun normalizeChecklistAnswer(raw: String): String {
        val normalized = raw.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace("\u200c", " ")
            .replace(WHITESPACE_REGEX, " ")
        if (normalized.isBlank()) return ""
        return when (normalized.lowercase()) {
            "منطبق", "قبول", "تایید", "تأیید", "pass", "ok" -> "منطبق"
            "نامنطبق", "عدم انطباق", "مردود", "رد", "fail" -> "نامنطبق"
            "عدم شمول", "غیرمرتبط", "na", "n/a" -> "عدم شمول"
            else -> normalized
        }
    }

    fun isPrintableChecklistAnswer(answer: String): Boolean {
        val normalized = normalizeChecklistAnswer(answer)
        if (normalized.isBlank()) return false
        return normalized != "عدم شمول"
    }

    fun printableChecklistEntries(answers: Map<String, String>): List<Map.Entry<String, String>> =
        answers.entries.filter { isPrintableChecklistAnswer(it.value) }

    fun matchesUsageFilter(
        itemFilter: String,
        selectedUsageFilter: String,
        showAll: Boolean = false
    ): Boolean {
        val selected = selectedUsageFilter.trim()
        if (showAll || selected.isBlank()) return true
        if (itemFilter.isBlank()) return false
        return itemFilter.split(",").any { it.trim().equals(selected, ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceSubItem(
    val name: String = "",
    val price: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf("name" to name, "price" to price)
}

@Keep
@IgnoreExtraProperties
data class SpecFieldDef(
    val key: String = "",
    val label: String = "",
    val fieldType: String = "text", // text, sel, combo
    val options: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "key" to key,
        "label" to label,
        "fieldType" to fieldType,
        "options" to options
    )
}

@Keep
@IgnoreExtraProperties
data class TestTemplateDef(
    val label: String = "",
    val unit: String = "",
    val operator: String = "<=",
    val defaultLimit: String = "",
    val equipTypeFilter: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "label" to label,
        "unit" to unit,
        "operator" to operator,
        "defaultLimit" to defaultLimit,
        "equipTypeFilter" to equipTypeFilter
    )
}

@Keep
@IgnoreExtraProperties
data class ChecklistItemDef(
    val code: String = "",
    val text: String = "",
    val standardRef: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "code" to code,
        "text" to text,
        "standardRef" to standardRef
    )
}

@Keep
@IgnoreExtraProperties
data class ChecklistSectionDef(
    val title: String = "",
    val equipTypeFilter: String = "",
    val items: List<ChecklistItemDef> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "equipTypeFilter" to equipTypeFilter,
        "items" to items.map { it.toMap() }
    )
}

@Keep
@IgnoreExtraProperties
data class ExamQuestion(
    val id: String = "",
    val prompt: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val points: Double = 10.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "prompt" to prompt,
        "options" to options,
        "correctIndex" to correctIndex,
        "points" to points
    )
}

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    val token: String = "",
    val attemptNumber: Int = 1,
    val status: String = "OPEN", // OPEN | SUBMITTED | GRADED | REVOKED
    val answers: List<Int> = emptyList(),
    val score: Double = 0.0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 0,
    val createdAtShamsi: String = "",
    val submittedAtShamsi: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "token" to token,
        "attemptNumber" to attemptNumber,
        "status" to status,
        "answers" to answers,
        "score" to score,
        "correctCount" to correctCount,
        "totalQuestions" to totalQuestions,
        "createdAtShamsi" to createdAtShamsi,
        "submittedAtShamsi" to submittedAtShamsi
    )
}

internal fun normalizeDigitsForMatch(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in '0'..'9' -> sb.append(ch)
        }
    }
    return sb.toString()
}

@Keep
@IgnoreExtraProperties
data class CourseAttendee(
    val attendeeId: String = "",
    val name: String = "",
    val nationalId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val phone: String = "",
    val tuitionFee: Double = 0.0,
    val feePaid: Boolean = false,
    val theoryScore: Double = 0.0,
    val practicalScore: Double = 0.0,
    val attendanceBySession: Map<String, Boolean> = emptyMap(),
    val certNo: String = "",
    val issuedDateShamsi: String = "",
    val activeExamToken: String = "",
    val examAttempts: List<ExamAttempt> = emptyList(),
    val examScoreEditedManually: Boolean = false
) {
    fun isFreelance(): Boolean = clientId.isBlank() && clientName.isBlank()
    fun isCompanySponsored(): Boolean = !isFreelance()
    fun totalScore(): Double = (theoryScore + practicalScore) / 2.0
    fun absenceCount(totalSessions: Int): Int {
        if (totalSessions <= 0) return 0
        val present = attendanceBySession.values.count { it }
        return (totalSessions - present).coerceAtLeast(0)
    }

    fun latestAttempt(): ExamAttempt? =
        examAttempts.maxByOrNull { it.attemptNumber }

    fun toMap(): Map<String, Any> = mapOf(
        "attendeeId" to attendeeId,
        "name" to name,
        "nationalId" to nationalId,
        "clientId" to clientId,
        "clientName" to clientName,
        "phone" to phone,
        "tuitionFee" to tuitionFee,
        "feePaid" to feePaid,
        "theoryScore" to theoryScore,
        "practicalScore" to practicalScore,
        "attendanceBySession" to attendanceBySession,
        "certNo" to certNo,
        "issuedDateShamsi" to issuedDateShamsi,
        "activeExamToken" to activeExamToken,
        "examAttempts" to examAttempts.map { it.toMap() },
        "examScoreEditedManually" to examScoreEditedManually
    )
}

@Keep
@IgnoreExtraProperties
data class CourseExpense(
    val title: String = "",
    val amount: Double = 0.0,
    val dateShamsi: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "amount" to amount,
        "dateShamsi" to dateShamsi
    )
}

@Keep
@IgnoreExtraProperties
data class CaseExpense(
    val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val dateShamsi: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "amount" to amount,
        "dateShamsi" to dateShamsi
    )
}

@Keep
@IgnoreExtraProperties
data class JournalLine(
    val accountCode: String = "",
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    val description: String = "",
    val tafziliId: String = "",
    val tafziliType: String = "",
    val tafziliName: String = ""
) {
    fun toMap(): Map<String, Any> {
        val m = mutableMapOf<String, Any>(
            "accountCode" to accountCode,
            "debit" to debit,
            "credit" to credit,
            "description" to description
        )
        if (tafziliId.isNotBlank()) m["tafziliId"] = tafziliId.take(128)
        if (tafziliType.isNotBlank()) m["tafziliType"] = tafziliType.take(40)
        if (tafziliName.isNotBlank()) m["tafziliName"] = tafziliName.take(200)
        return m
    }
}

@Keep
@IgnoreExtraProperties
data class NcLogItem(
    val dateShamsi: String = "",
    val author: String = "",
    val note: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "dateShamsi" to dateShamsi,
        "author" to author,
        "note" to note
    )
}

// ==================== TOP-LEVEL FIRESTORE ENTITIES ====================

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeWorkspaceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Workspace(
    @DocumentId val id: String = "",
    val name: String = "",
    val nid: String = "",
    val eco: String = "",
    val reg: String = "",
    val phone: String = "",
    val post: String = "",
    val addr: String = "",
    val lic: String = "",
    val email: String = "",
    val web: String = "",
    val bankInfo: String = "",
    val terms: String = "",
    val vatPercent: Double = 10.0,
    val defaultCommPercent: Double = 25.0,
    val certPrefix: String = "PIP",
    val certNextSeq: Int = 1001,
    val certIncludeYear: Boolean = true,
    val lockDateShamsi: String = "",
    val directorName: String = "",
    val directorSignatureBase64: String = "",
    val techDirectorName: String = "",
    val techDirectorSignatureBase64: String = "",
    val stampImageBase64: String = "",
    val inspectionLicenseImageBase64: String = "",
    val includeLicenseInInspectionReport: Boolean = true,
    val useDigitalStampOnPdf: Boolean = true,
    val defaultCertLayoutJson: String = "",
    val invoiceLayoutJson: String = "",
    val fiscalConfigJson: String = "",
    val reportSidebarLogos: List<String> = emptyList(),
    val examPortalBaseUrl: String = DEFAULT_EXAM_PORTAL_URL,
    val ownerUid: String = "",
    val lastInviteId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val accountantUids: List<String> = emptyList(),
    val projectManagerUids: List<String> = emptyList(),
    val adminOfficerUids: List<String> = emptyList(),
    val inspectorUids: List<String> = emptyList(),
    val instructorUids: List<String> = emptyList(),
    val memberPermissions: Map<String, List<String>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_EXAM_PORTAL_URL = "https://oysey1004-lab.github.io/pipj/"
        const val MAX_REPORT_SIDEBAR_LOGOS = 12
    }

    fun effectiveExamPortalBaseUrl(): String =
        examPortalBaseUrl.trim().ifBlank { DEFAULT_EXAM_PORTAL_URL }

    fun effectiveWebsite(): String =
        web.trim().ifBlank { effectiveExamPortalBaseUrl() }

    fun reportFooterContactText(): String {
        val parts = buildList {
            val cleanAddr = addr.trim()
            val cleanPhone = phone.trim()
            val cleanWeb = effectiveWebsite()
            if (cleanAddr.isNotBlank()) add("نشانی: $cleanAddr")
            if (cleanPhone.isNotBlank()) add("تلفن: $cleanPhone")
            if (cleanWeb.isNotBlank()) add("وب‌سایت: $cleanWeb")
        }
        return if (parts.isNotEmpty()) parts.joinToString("  •  ") else "گزارش فنی و گواهینامه ایمنی"
    }

    fun normalizedReportSidebarLogos(): List<String> =
        reportSidebarLogos.map { it.trim() }.filter { it.isNotBlank() }.take(MAX_REPORT_SIDEBAR_LOGOS)

    fun buildExamUrl(token: String): String {
        val base = effectiveExamPortalBaseUrl().trimEnd('/')
        return "$base/?token=$token"
    }

    fun buildWebAppUrl(inviteCode: String = ""): String {
        val base = effectiveExamPortalBaseUrl().trimEnd('/')
        val clean = inviteCode.trim().uppercase()
        return if (clean.isNotBlank()) "$base/app.html?invite=$clean" else "$base/app.html"
    }

    fun rolesForUid(uid: String): Set<UserRole> {
        if (uid.isBlank()) return emptySet()
        val set = linkedSetOf<UserRole>()
        if (uid == ownerUid || uid in adminUids) set += UserRole.ADMIN
        if (uid in accountantUids) set += UserRole.ACCOUNTANT
        if (uid in projectManagerUids) set += UserRole.PROJECT_MANAGER
        if (uid in adminOfficerUids) set += UserRole.ADMIN_OFFICER
        if (uid in inspectorUids) set += UserRole.INSPECTOR
        if (uid in instructorUids) set += UserRole.INSTRUCTOR
        if (set.isEmpty() && uid in memberUids) set += UserRole.INSPECTOR
        return set
    }

    fun permissionsForUid(uid: String): Set<StaffPermission> {
        if (uid.isBlank()) return emptySet()
        val roles = rolesForUid(uid)
        if (uid == ownerUid || UserRole.ADMIN in roles) return StaffPermission.entries.toSet()
        val customRaw = memberPermissions[uid]
        if (customRaw != null) {
            return customRaw.mapNotNull { key ->
                StaffPermission.entries.firstOrNull { it.name.equals(key.trim(), ignoreCase = true) }
            }.toSet()
        }
        return StaffPermission.defaultsForRoles(roles)
    }

    fun hasPermission(uid: String, perm: StaffPermission): Boolean = perm in permissionsForUid(uid)

    fun roleForUid(uid: String): UserRole =
        UserRole.entries.firstOrNull { it in rolesForUid(uid) } ?: UserRole.INSPECTOR

    fun rolesLabelForUid(uid: String, compact: Boolean = false): String {
        val list = UserRole.entries.filter { it in rolesForUid(uid) }
        if (list.isEmpty()) return if (compact) UserRole.INSPECTOR.shortLabelFa else UserRole.INSPECTOR.labelFa
        return list.joinToString(" • ") { if (compact) it.shortLabelFa else it.labelFa }
    }

    fun financeUids(): List<String> {
        val base = (listOf(ownerUid) + adminUids).toMutableSet()
        val allCandidates = (accountantUids + memberPermissions.keys).distinct()
        allCandidates.forEach { uid ->
            if (uid.isBlank()) return@forEach
            val custom = memberPermissions[uid]
            val hasFinLedgers = if (custom != null) {
                StaffPermission.ACCOUNTING.name in custom || StaffPermission.PAYROLL.name in custom
            } else {
                uid in accountantUids
            }
            if (hasFinLedgers) base += uid
        }
        return base.filter { it.isNotBlank() }.distinct()
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceInvite(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val workspaceName: String = "",
    val role: String = UserRole.INSPECTOR.name,
    val createdByUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = safeEnumOf(role, UserRole.INSPECTOR)
}

@Keep
@IgnoreExtraProperties
data class Client(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val name: String = "",
    val nid: String = "",
    val eco: String = "",
    val reg: String = "",
    val phone: String = "",
    val post: String = "",
    val addr: String = "",
    val contact: String = "",
    val personType: String = "LEGAL", // LEGAL (حقوقی) | NATURAL (حقیقی)
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val nid: String = "",
    val phone: String = "",
    val bankAccount: String = "",
    val role: String = UserRole.INSPECTOR.name,
    val roles: List<String> = emptyList(),
    val useCustomPermissions: Boolean = false,
    val customPermissions: List<String> = emptyList(),
    val commissionMode: String = CommissionMode.PERCENT_GROSS.name,
    val commissionRate: Double = 25.0,
    val partnerSharePercent: Double = 0.0,
    val pettyCashBalance: Double = 0.0,
    val signatureImageBase64: String = "",
    val active: Boolean = true,
    // HR & Payroll profile fields (all default-safe for backward compatibility)
    val personnelCode: String = "",
    val insuranceNo: String = "",
    val hireDateShamsi: String = "",
    val employmentType: String = "FULL_TIME", // FULL_TIME | PART_TIME | PROJECT | CONSULTANT
    val baseSalary: Double = 0.0,
    val housingAllowance: Double = 0.0,
    val foodAllowance: Double = 0.0,
    val childAllowance: Double = 0.0,
    val annualLeaveDays: Int = 26,
    val insured: Boolean = true,
    // Extended SSO & Labor Law identity fields for Tamin Disk & Salary Tax exports
    val fatherName: String = "",
    val birthCertNo: String = "",
    val birthDateShamsi: String = "",
    val issuanceCity: String = "",
    val gender: String = "MALE", // MALE | FEMALE
    val nationality: String = "IR",
    val married: Boolean = false,
    val childrenCount: Int = 0,
    val ssoJobCode: String = "",
    val ssoJobTitle: String = "",
    val endDateShamsi: String = "",
    val dailyWageMode: Boolean = false,
    val maritalAllowance: Double = 0.0,
    val sanavatMonthlyReserve: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnums(): List<UserRole> {
        val parsed = roles.mapNotNull { raw ->
            UserRole.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }.distinct()
        val base = parsed.ifEmpty { listOf(safeEnumOf(role, UserRole.INSPECTOR)) }
        return UserRole.entries.filter { it in base }
    }

    fun customPermissionEnums(): Set<StaffPermission> =
        customPermissions.mapNotNull { raw ->
            StaffPermission.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }.toSet()

    fun effectivePermissionEnums(): Set<StaffPermission> {
        val r = roleEnums()
        if (UserRole.ADMIN in r) return StaffPermission.entries.toSet()
        return if (useCustomPermissions) customPermissionEnums() else StaffPermission.defaultsForRoles(r)
    }

    fun roleEnum(): UserRole = roleEnums().firstOrNull() ?: safeEnumOf(role, UserRole.INSPECTOR)

    fun hasRole(target: UserRole): Boolean = target in roleEnums()

    fun rolesLabelFa(compact: Boolean = false): String =
        roleEnums().joinToString(" • ") { if (compact) it.shortLabelFa else it.labelFa }

    fun withRoles(selected: Collection<UserRole>): StaffMember {
        val ordered = UserRole.entries.filter { it in selected }.ifEmpty { listOf(roleEnum()) }
        return copy(
            role = ordered.first().name,
            roles = ordered.map { it.name }
        )
    }

    fun commModeEnum(): CommissionMode = safeEnumOf(commissionMode, CommissionMode.PERCENT_GROSS)
    fun employmentTypeEnum(): EmploymentType = safeEnumOf(employmentType, EmploymentType.FULL_TIME)
}

@Keep
@IgnoreExtraProperties
data class ServiceTemplate(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val code: String = "",
    val name: String = "",
    val category: String = CostCenter.INSPECTION.name,
    val reportTitle: String = "",
    val subItems: List<ServiceSubItem> = emptyList(),
    val specFields: List<SpecFieldDef> = emptyList(),
    val tests: List<TestTemplateDef> = emptyList(),
    val sections: List<ChecklistSectionDef> = emptyList(),
    val customDefined: Boolean = false,
    val moadianServiceId: String = "",
    val vatExempt: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): CostCenter = safeEnumOf(category, CostCenter.INSPECTION)
    fun defaultPrice(): Double = subItems.sumOf { it.price }
}

@Keep
@IgnoreExtraProperties
data class EquipmentItem(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val qrCode: String = "",
    val name: String = "",
    val modelSerial: String = "",
    val equipmentKind: String = EquipmentKind.CLIENT_ASSET.name,
    val serviceCode: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val locationTag: String = "",
    val calibrationExpiryShamsi: String = "",
    val lastInspectionDate: String = "",
    val lastInspectionResult: String = "",
    val assetTag: String = "",
    val custodianStaffId: String = "",
    val custodianName: String = "",
    val handoverDateShamsi: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun kindEnum(): EquipmentKind = safeEnumOf(equipmentKind, EquipmentKind.CLIENT_ASSET)
}

@Keep
@IgnoreExtraProperties
data class InspectionCase(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val caseNo: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val serviceCode: String = "",
    val serviceName: String = "",
    val costCenter: String = CostCenter.INSPECTION.name,
    val stage: Int = 0, // 0: پیش‌فاکتور, 1: تأیید/فاکتور, 2: اعزام, 3: اجرا و ثبت, 4: مدرک صادر شد
    val dateShamsi: String = "",
    val timeStr: String = "",
    val pfUntilShamsi: String = "",
    val invoiceDateShamsi: String = "",
    val invoiceDueShamsi: String = "",
    val poNumber: String = "",
    val paymentTerms: String = "",
    val financialNote: String = "",
    val description: String = "",
    val lineItems: List<LineItem> = emptyList(),
    val discount: Double = 0.0,
    val subTotal: Double = 0.0,
    val netAmount: Double = 0.0,
    val vatAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val payments: List<PaymentRecord> = emptyList(),
    val expertId: String = "",
    val expertUid: String = "",
    val expertName: String = "",
    val visitDateShamsi: String = "",
    val projectAddress: String = "",
    val gpsCoords: String = "",
    val kind: String = "",
    val equipTypeFilter: String = "",
    val equipmentId: String = "",
    val specs: Map<String, String> = emptyMap(),
    val instrumentIds: List<String> = emptyList(),
    val testResults: List<TestResultItem> = emptyList(),
    val checklistAnswers: Map<String, String> = emptyMap(),
    val checklistNotes: Map<String, String> = emptyMap(),
    val inspectorNote: String = "",
    val overallResult: String = "",
    val trackingCode: String = "",
    val issuedDateShamsi: String = "",
    val validUntilShamsi: String = "",
    val commissionAmount: Double = 0.0,
    val fieldExpenseAmount: Double = 0.0,
    val caseExpenses: List<CaseExpense> = emptyList(),
    val hoursWorked: Double = 0.0,
    val inspectorSignature: String = "",
    val clientSignature: String = "",
    val projectPlanImageBase64: String = "",
    val projectPlanTitle: String = "",
    val includeProjectPlanInReport: Boolean = true,
    val includeCompanyLicenseInReport: Boolean = true,
    val renewed: Boolean = false,
    val contractId: String = "",
    val contractCode: String = "",
    val contractTitle: String = "",
    val moadianInvoiceType: Int = 1, // 1: نوع اول، 2: نوع دوم
    val moadianSubject: Int = 1, // 1: اصلی، 2: اصلاحی، 3: ابطالی، 4: برگشت
    val moadianSettlement: Int = 1, // 1: نقد، 2: نسیه، 3: نقد/نسیه
    val moadianTaxId: String = "",
    val moadianRefTaxId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalAmount(): Double = netAmount + vatAmount
    fun balanceDue(): Double = (totalAmount() - paidAmount).coerceAtLeast(0.0)
    fun costCenterEnum(): CostCenter = safeEnumOf(costCenter, CostCenter.INSPECTION)
    fun isContractMode(): Boolean = contractId.isNotBlank()
    fun effectiveFieldExpenses(): Double =
        if (caseExpenses.isNotEmpty()) caseExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
        else fieldExpenseAmount.coerceAtLeast(0.0)
    fun totalProjectCosts(): Double =
        commissionAmount.coerceAtLeast(0.0) + effectiveFieldExpenses()
}

@Keep
@IgnoreExtraProperties
data class CasePhoto(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val caseId: String = "",
    val itemKey: String = "",
    val caption: String = "",
    val gpsCoords: String = "",
    val capturedAtShamsi: String = "",
    val localFilePath: String = "",
    val thumbnailBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InspectionLicenseItem(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val title: String = "",
    val licenseNo: String = "",
    val imageBase64: String = "",
    val includeInReport: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CaseProjectPlan(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val caseId: String = "",
    val title: String = "",
    val imageBase64: String = "",
    val includeInReport: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoursePartyInvoice(
    val id: String = "",
    val partyType: String = "CLIENT", // CLIENT | ATTENDEE | CUSTOM
    val clientId: String = "",
    val attendeeId: String = "",
    val partyName: String = "",
    val nationalId: String = "",
    val phone: String = "",
    val invoiceNo: String = "",
    val invoiceStage: Int = 0, // 0: پیش‌فاکتور، 1: فاکتور رسمی
    val pfUntilShamsi: String = "",
    val invoiceDateShamsi: String = "",
    val invoiceDueShamsi: String = "",
    val poNumber: String = "",
    val paymentTerms: String = "",
    val financialNote: String = "",
    val lineItems: List<LineItem> = emptyList(),
    val discount: Double = 0.0,
    val subTotal: Double = 0.0,
    val netAmount: Double = 0.0,
    val vatAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val payments: List<PaymentRecord> = emptyList(),
    val moadianInvoiceType: Int = 1,
    val moadianSubject: Int = 1,
    val moadianSettlement: Int = 1,
    val moadianTaxId: String = "",
    val moadianRefTaxId: String = ""
) {
    fun totalAmount(): Double = netAmount + vatAmount
    fun balanceDue(): Double = (totalAmount() - paidAmount).coerceAtLeast(0.0)
    fun isSettled(): Boolean = invoiceStage >= 1 && totalAmount() > 0.0 && paidAmount >= totalAmount() - 0.5
    fun matchesAttendee(att: CourseAttendee): Boolean = when (partyType) {
        "ATTENDEE" -> (attendeeId.isNotBlank() && att.attendeeId == attendeeId) ||
            (normalizeDigitsForMatch(nationalId).isNotEmpty() &&
                normalizeDigitsForMatch(att.nationalId) == normalizeDigitsForMatch(nationalId))
        "CLIENT" -> (clientId.isNotBlank() && att.clientId == clientId) ||
            (partyName.isNotBlank() && att.clientName.trim().equals(partyName.trim(), ignoreCase = true))
        else -> false
    }
    fun partyKey(): String = when (partyType) {
        "CLIENT" -> if (clientId.isNotBlank()) "CLIENT:$clientId" else "CLIENT_NAME:${partyName.trim()}"
        "ATTENDEE" -> if (attendeeId.isNotBlank()) "ATTENDEE:$attendeeId" else "ATTENDEE_NAME:${partyName.trim()}"
        else -> "CUSTOM:${id.ifBlank { partyName.trim() }}"
    }

    fun toMap(): Map<String, Any> = buildMap {
        put("id", id)
        put("partyType", partyType)
        put("clientId", clientId)
        put("attendeeId", attendeeId)
        put("partyName", partyName)
        put("nationalId", nationalId)
        put("phone", phone)
        put("invoiceNo", invoiceNo)
        put("invoiceStage", invoiceStage)
        put("pfUntilShamsi", pfUntilShamsi)
        put("invoiceDateShamsi", invoiceDateShamsi)
        put("invoiceDueShamsi", invoiceDueShamsi)
        put("poNumber", poNumber)
        put("paymentTerms", paymentTerms)
        put("financialNote", financialNote)
        put("lineItems", lineItems.map { it.toMap() })
        put("discount", discount)
        put("subTotal", subTotal)
        put("netAmount", netAmount)
        put("vatAmount", vatAmount)
        put("paidAmount", paidAmount)
        put("payments", payments.map { it.toMap() })
        put("moadianInvoiceType", moadianInvoiceType)
        put("moadianSubject", moadianSubject)
        put("moadianSettlement", moadianSettlement)
        if (moadianTaxId.isNotBlank()) put("moadianTaxId", moadianTaxId)
        if (moadianRefTaxId.isNotBlank()) put("moadianRefTaxId", moadianRefTaxId)
    }
}

enum class CourseFeeSplitMode(val labelFa: String) {
    CUSTOM("مبلغ دلخواه برای هر طرف"),
    EQUAL("تقسیم مساوی"),
    PROPORTIONAL("به نسبت تعداد فراگیر")
}

data class CourseFeeSplitAllocation(
    val partyType: String = "CLIENT", // CLIENT | ATTENDEE | CUSTOM
    val clientId: String = "",
    val attendeeId: String = "",
    val partyName: String = "",
    val nationalId: String = "",
    val phone: String = "",
    val attendeeCount: Int = 1,
    val amount: Double = 0.0,
    val vatApplicable: Boolean = true
) {
    fun partyKey(): String = when (partyType) {
        "CLIENT" -> if (clientId.isNotBlank()) "CLIENT:$clientId" else "CLIENT_NAME:${partyName.trim()}"
        "ATTENDEE" -> if (attendeeId.isNotBlank()) "ATTENDEE:$attendeeId" else "ATTENDEE_NAME:${partyName.trim()}"
        else -> "CUSTOM:${partyName.trim()}"
    }
}

fun distributeAmountExact(totalAmount: Double, weights: List<Double>): List<Double> {
    if (weights.isEmpty()) return emptyList()
    val safeTotal = kotlin.math.round(totalAmount.coerceAtLeast(0.0)).toLong()
    if (safeTotal <= 0L) return List(weights.size) { 0.0 }
    val cleanWeights = weights.map { it.coerceAtLeast(0.0) }
    val weightSum = cleanWeights.sum()
    if (weightSum <= 0.0) {
        val n = weights.size
        val base = safeTotal / n
        val rem = safeTotal - base * n
        return List(n) { idx -> (if (idx == n - 1) base + rem else base).toDouble() }
    }
    var allocated = 0L
    return cleanWeights.mapIndexed { idx, w ->
        if (idx == cleanWeights.lastIndex) {
            (safeTotal - allocated).coerceAtLeast(0L).toDouble()
        } else {
            val part = kotlin.math.floor(safeTotal * (w / weightSum)).toLong()
            allocated += part
            part.toDouble()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class TrainingCourse(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val courseCode: String = "",
    val title: String = "",
    val durationHours: Double = 8.0,
    val periodShamsi: String = "",
    val location: String = "",
    val instructorId: String = "",
    val instructorUid: String = "",
    val instructorName: String = "",
    val instructorSignatureBase64: String = "",
    val minPassingScore: Double = 70.0,
    val maxAbsences: Int = 1,
    val validMonths: Int = 12,
    val requirePaymentForCert: Boolean = true,
    val totalSessions: Int = 2,
    val sessionDates: List<String> = emptyList(),
    val attendees: List<CourseAttendee> = emptyList(),
    val courseExpenses: List<CourseExpense> = emptyList(),
    val instructorFee: Double = 0.0,
    val templateStyle: String = "BLACK_GOLD",
    val certLayoutJson: String = "",
    val examDurationMinutes: Int = 30,
    val examQuestions: List<ExamQuestion> = emptyList(),
    val sharedExamToken: String = "",
    val status: String = CourseStatus.PLANNED.name,
    val clientId: String = "",
    val clientName: String = "",
    val invoiceNo: String = "",
    val invoiceStage: Int = 0, // 0: پیش‌فاکتور، 1: فاکتور رسمی قطعی
    val pfUntilShamsi: String = "",
    val invoiceDateShamsi: String = "",
    val invoiceDueShamsi: String = "",
    val poNumber: String = "",
    val paymentTerms: String = "",
    val financialNote: String = "",
    val lineItems: List<LineItem> = emptyList(),
    val discount: Double = 0.0,
    val subTotal: Double = 0.0,
    val netAmount: Double = 0.0,
    val vatAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val payments: List<PaymentRecord> = emptyList(),
    val courseInvoices: List<CoursePartyInvoice> = emptyList(),
    val contractId: String = "",
    val contractCode: String = "",
    val contractTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): CourseStatus = safeEnumOf(status, CourseStatus.PLANNED)
    fun isContractMode(): Boolean = contractId.isNotBlank()
    fun totalTuition(): Double = attendees.sumOf { it.tuitionFee }
    fun collectedTuition(): Double = attendees.filter { isAttendeeSettled(it) }.sumOf { it.tuitionFee }
    fun freelanceTotalTuition(): Double = attendees.filter { it.isFreelance() }.sumOf { it.tuitionFee }
    fun freelanceCollectedTuition(): Double = attendees.filter { it.isFreelance() && isAttendeeSettled(it) }.sumOf { it.tuitionFee }
    fun totalExpenses(): Double = courseExpenses.sumOf { it.amount } + instructorFee

    fun isAttendeeSettled(att: CourseAttendee): Boolean {
        if (att.feePaid) return true
        val finalized = allInvoices().filter { it.invoiceStage >= 1 && it.totalAmount() > 0.0 }
        return when {
            att.isCompanySponsored() -> finalized.any { it.partyType == "CLIENT" && it.matchesAttendee(att) && it.isSettled() }
            else -> finalized.any { it.partyType == "ATTENDEE" && it.matchesAttendee(att) && it.isSettled() }
        }
    }

    fun syncAttendeesWithInvoices(
        sourceAttendees: List<CourseAttendee> = attendees,
        invoices: List<CoursePartyInvoice> = allInvoices(),
        touchedInvoice: CoursePartyInvoice? = null,
        allowMarkPaid: Boolean = true
    ): List<CourseAttendee> {
        val finalizedInvoices = invoices.filter { it.invoiceStage >= 1 && it.totalAmount() > 0.0 }
        return sourceAttendees.map { att ->
            val cleanAtt = if (att.isCompanySponsored() && att.tuitionFee != 0.0) {
                att.copy(tuitionFee = 0.0)
            } else att

            if (touchedInvoice != null) {
                if (!touchedInvoice.matchesAttendee(cleanAtt)) {
                    cleanAtt
                } else {
                    val partyFinalized = finalizedInvoices.filter { it.partyKey() == touchedInvoice.partyKey() }
                    val allSettled = partyFinalized.isNotEmpty() && partyFinalized.all { it.isSettled() }
                    if (allSettled) {
                        if (allowMarkPaid) cleanAtt.copy(feePaid = true) else cleanAtt
                    } else {
                        cleanAtt.copy(feePaid = false)
                    }
                }
            } else {
                val matching = finalizedInvoices.filter { inv ->
                    (cleanAtt.isCompanySponsored() && inv.partyType == "CLIENT" && inv.matchesAttendee(cleanAtt)) ||
                        (cleanAtt.isFreelance() && inv.partyType == "ATTENDEE" && inv.matchesAttendee(cleanAtt))
                }
                if (matching.isNotEmpty() && matching.all { it.isSettled() } && allowMarkPaid) {
                    cleanAtt.copy(feePaid = true)
                } else {
                    cleanAtt
                }
            }
        }
    }

    fun allInvoices(): List<CoursePartyInvoice> {
        if (courseInvoices.isNotEmpty()) return courseInvoices
        val hasLegacy = lineItems.isNotEmpty() || netAmount > 0.0 || vatAmount > 0.0 || paidAmount > 0.0 || invoiceStage >= 1
        if (!hasLegacy) return emptyList()
        return listOf(
            CoursePartyInvoice(
                id = "legacy_main",
                partyType = if (clientId.isNotBlank()) "CLIENT" else "CUSTOM",
                clientId = clientId,
                attendeeId = "",
                partyName = clientName.ifBlank { "متقاضیان دوره $title" },
                invoiceNo = invoiceNo.ifBlank { "TRN-INV-$courseCode" },
                invoiceStage = invoiceStage,
                pfUntilShamsi = pfUntilShamsi,
                invoiceDateShamsi = invoiceDateShamsi,
                invoiceDueShamsi = invoiceDueShamsi,
                poNumber = poNumber,
                paymentTerms = paymentTerms,
                financialNote = financialNote,
                lineItems = lineItems,
                discount = discount,
                subTotal = subTotal,
                netAmount = netAmount,
                vatAmount = vatAmount,
                paidAmount = paidAmount,
                payments = payments
            )
        )
    }

    fun nextPartyInvoiceNo(): String {
        val base = "TRN-INV-${courseCode.ifBlank { "CRS" }}"
        val existing = allInvoices().map { it.invoiceNo }.toSet()
        var idx = allInvoices().size + 1
        while ("$base-$idx" in existing) idx++
        return "$base-$idx"
    }

    fun totalInvoicesNet(): Double = allInvoices().sumOf { it.netAmount }
    fun totalInvoicesVat(): Double = allInvoices().sumOf { it.vatAmount }
    fun totalInvoicesGross(): Double = allInvoices().sumOf { it.totalAmount() }
    fun totalInvoicesPaid(): Double = allInvoices().sumOf { it.paidAmount }
    fun totalInvoicesBalanceDue(): Double = allInvoices().sumOf { it.balanceDue() }
    fun hasAnyFinalizedOrPaidInvoice(): Boolean = allInvoices().any { it.invoiceStage >= 1 || it.paidAmount > 0.0 }

    fun invoiceTotalAmount(): Double = if (courseInvoices.isNotEmpty()) totalInvoicesGross() else netAmount + vatAmount
    fun invoiceBalanceDue(): Double = if (courseInvoices.isNotEmpty()) totalInvoicesBalanceDue() else (invoiceTotalAmount() - paidAmount).coerceAtLeast(0.0)
    fun effectiveRevenue(): Double {
        val finalizedInvoices = allInvoices().filter { it.invoiceStage >= 1 }
        val finalizedNet = finalizedInvoices.sumOf { it.netAmount }
        if (courseInvoices.isEmpty()) {
            return if (finalizedNet > 0.0) finalizedNet else totalTuition()
        }
        val uninvoicedFreelance = attendees
            .filter { att ->
                att.isFreelance() && finalizedInvoices.none { inv -> inv.matchesAttendee(att) }
            }
            .sumOf { it.tuitionFee }
        return if (finalizedNet > 0.0) finalizedNet + uninvoicedFreelance else totalTuition()
    }
    fun netProfit(): Double = effectiveRevenue() - totalExpenses()

    fun computeNormalizedScore(answers: List<Int>): Triple<Double, Int, Int> {
        if (examQuestions.isEmpty()) return Triple(0.0, 0, 0)
        var totalPts = 0.0
        var earnedPts = 0.0
        var correctCount = 0
        examQuestions.forEachIndexed { idx, q ->
            val pts = q.points.coerceAtLeast(1.0)
            totalPts += pts
            val selected = answers.getOrNull(idx) ?: -1
            if (selected == q.correctIndex) {
                earnedPts += pts
                correctCount++
            }
        }
        val pct = if (totalPts > 0.0) ((earnedPts / totalPts) * 100.0).coerceIn(0.0, 100.0) else 0.0
        val rounded = kotlin.math.round(pct * 10.0) / 10.0
        return Triple(rounded, correctCount, examQuestions.size)
    }
}

@Keep
@IgnoreExtraProperties
data class NonConformity(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val caseId: String = "",
    val caseNo: String = "",
    val clientName: String = "",
    val equipmentId: String = "",
    val source: String = "",
    val description: String = "",
    val note: String = "",
    val dueDateShamsi: String = "",
    val status: String = NcStatus.OPEN.name,
    val fixNote: String = "",
    val fixPhotoThumb: String = "",
    val logs: List<NcLogItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): NcStatus = safeEnumOf(status, NcStatus.OPEN)
}

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val entryNo: Int = 0,
    val dateShamsi: String = "",
    val timeStr: String = "",
    val memo: String = "",
    val refNo: String = "",
    val costCenter: String = CostCenter.GENERAL.name,
    val staffId: String = "",
    val supplierId: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val lines: List<JournalLine> = emptyList(),
    val voided: Boolean = false,
    val reversalOfId: String = "",
    val closingEntry: Boolean = false,
    val bankAccountId: String = "",
    val attachmentBase64: String = "",
    val attachmentTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun costCenterEnum(): CostCenter = safeEnumOf(costCenter, CostCenter.GENERAL)
}

@Keep
@IgnoreExtraProperties
data class ChequeItem(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val direction: String = ChequeDirection.IN.name,
    val chequeNo: String = "",
    val partyName: String = "",
    val amount: Double = 0.0,
    val dueDateShamsi: String = "",
    val status: String = ChequeStatus.PENDING.name,
    val caseId: String = "",
    val endorsedTo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun directionEnum(): ChequeDirection = safeEnumOf(direction, ChequeDirection.IN)
    fun statusEnum(): ChequeStatus = safeEnumOf(status, ChequeStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val name: String = "",
    val phone: String = "",
    val personType: String = "LEGAL", // LEGAL | NATURAL
    val nid: String = "",
    val eco: String = "",
    val reg: String = "",
    val post: String = "",
    val addr: String = "",
    val vatSubject: Boolean = true,
    val subcontractor: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TafziliPartyType(val labelFa: String) {
    PARTNER("شریک / سهامدار"),
    CLIENT("کارفرما / مشتری"),
    SUPPLIER("تأمین‌کننده / پیمانکار جزء"),
    STAFF("پرسنل / کارشناس"),
    OTHER("سایر اشخاص")
}

@Keep
@IgnoreExtraProperties
data class TafziliParty(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val partyType: String = TafziliPartyType.PARTNER.name,
    val code: String = "",
    val name: String = "",
    val personType: String = "NATURAL", // LEGAL | NATURAL
    val nid: String = "",
    val eco: String = "",
    val phone: String = "",
    val bankAccount: String = "",
    val note: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun partyTypeEnum(): TafziliPartyType = safeEnumOf(partyType, TafziliPartyType.OTHER)
}

@Keep
@IgnoreExtraProperties
data class PurchaseInvoice(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val dateShamsi: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val invoiceNo: String = "",
    val accountCode: String = "5300",
    val costCenter: String = CostCenter.GENERAL.name,
    val contractId: String = "",
    val contractCode: String = "",
    val amount: Double = 0.0,
    val vatAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val officialInvoice: Boolean = true,
    val vatCreditEligible: Boolean = true,
    val moadianTaxId: String = "",
    val withholdingTaxAmount: Double = 0.0,
    val bankAccountId: String = "",
    val description: String = "",
    val attachmentBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalAmount(): Double = (amount + vatAmount - withholdingTaxAmount).coerceAtLeast(0.0)
    fun grossWithVat(): Double = amount + vatAmount
    fun balanceDue(): Double = (totalAmount() - paidAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class PettyCashTx(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val staffId: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val caseId: String = "",
    val courseId: String = "",
    val txType: String = PettyCashType.EXPENSE.name,
    val amount: Double = 0.0,
    val description: String = "",
    val dateShamsi: String = "",
    val approved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): PettyCashType = safeEnumOf(txType, PettyCashType.EXPENSE)
}

@Keep
@IgnoreExtraProperties
data class PublicCertificate(
    @DocumentId val id: String = "",
    val certCode: String = "",
    val certType: String = "TRAINING", // TRAINING | INSPECTION
    val workspaceId: String = "",
    val workspaceName: String = "",
    val holderName: String = "",
    val clientName: String = "",
    val title: String = "",
    val issuedDateShamsi: String = "",
    val validUntilShamsi: String = "",
    val scoreOrResult: String = "",
    val durationOrRef: String = "",
    val revoked: Boolean = false,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicExamQuestion(
    val id: String = "",
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val points: Double = 10.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "prompt" to prompt,
        "options" to options,
        "points" to points
    )
}

@Keep
@IgnoreExtraProperties
data class PublicExam(
    @DocumentId val id: String = "",
    val examToken: String = "",
    val sessionMode: String = "INDIVIDUAL", // INDIVIDUAL | SHARED
    val workspaceId: String = "",
    val workspaceName: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val attendeeId: String = "",
    val attendeeName: String = "",
    val attendeeNationalId: String = "",
    val attemptNumber: Int = 1,
    val durationMinutes: Int = 30,
    val minPassingScore: Double = 70.0,
    val questions: List<PublicExamQuestion> = emptyList(),
    val status: String = "OPEN", // OPEN | SUBMITTED | GRADED | REVOKED
    val submitted: Boolean = false,
    val answers: List<Int> = emptyList(),
    val score: Double = 0.0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 0,
    val gradedByUid: String = "",
    val createdAtShamsi: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicExamParticipant(
    @DocumentId val id: String = "",
    val examToken: String = "",
    val nationalId: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val courseId: String = "",
    val attendeeId: String = "",
    val attendeeName: String = "",
    val attemptNumber: Int = 1,
    val status: String = "OPEN", // OPEN | SUBMITTED | GRADED | REVOKED
    val submitted: Boolean = false,
    val answers: List<Int> = emptyList(),
    val score: Double = 0.0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 0,
    val gradedByUid: String = "",
    val createdAtShamsi: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun nextCaseSequence(existing: List<InspectionCase>, year: Int): Int {
    val prefix = "P-$year-"
    val maxSeq = existing.mapNotNull { c ->
        val clean = com.example.util.ShamsiCalendar.toLatinDigits(c.caseNo).trim()
        if (clean.startsWith(prefix)) {
            clean.removePrefix(prefix).toIntOrNull()
        } else {
            Regex("(\\d+)$").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
    }.maxOrNull() ?: 100
    return maxOf(maxSeq + 1, 101)
}

fun nextCourseSequence(existing: List<TrainingCourse>, year: Int): Int {
    val prefix = "TRN-$year-"
    val maxSeq = existing.mapNotNull { c ->
        val clean = com.example.util.ShamsiCalendar.toLatinDigits(c.courseCode).trim()
        if (clean.startsWith(prefix)) {
            clean.removePrefix(prefix).toIntOrNull()
        } else {
            Regex("(\\d+)$").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
    }.maxOrNull() ?: 100
    return maxOf(maxSeq + 1, 101)
}

data class DeletedStaffFinancialSummary(
    val staffId: String,
    val displayName: String,
    val inspectionCommission: Double,
    val instructorFee: Double,
    val pettyCashRemaining: Double
)

object StaffSelector {
    fun activeStaffOrFallback(staff: List<StaffMember>): List<StaffMember> {
        val active = staff.filter { it.active }
        return active.ifEmpty { staff }
    }

    fun inspectorsForCases(
        staff: List<StaffMember>,
        preserveSelectedId: String = ""
    ): List<StaffMember> {
        val active = activeStaffOrFallback(staff)
        val inspectors = active.filter { it.hasRole(UserRole.INSPECTOR) }
        val base = inspectors.ifEmpty { active }
        if (preserveSelectedId.isBlank() || base.any { it.id == preserveSelectedId }) return base
        val extra = staff.firstOrNull { it.id == preserveSelectedId }
        return if (extra != null) listOf(extra) + base else base
    }

    fun instructorsForCourses(
        staff: List<StaffMember>,
        preserveSelectedId: String = ""
    ): List<StaffMember> {
        val active = activeStaffOrFallback(staff)
        val instructors = active.filter { it.hasRole(UserRole.INSTRUCTOR) }
        val base = instructors.ifEmpty { active }
        if (preserveSelectedId.isBlank() || base.any { it.id == preserveSelectedId }) return base
        val extra = staff.firstOrNull { it.id == preserveSelectedId }
        return if (extra != null) listOf(extra) + base else base
    }

    fun projectManagersForContracts(
        staff: List<StaffMember>,
        preserveSelectedId: String = ""
    ): List<StaffMember> {
        val active = activeStaffOrFallback(staff)
        val managers = active.filter {
            it.hasRole(UserRole.PROJECT_MANAGER) || it.hasRole(UserRole.ADMIN)
        }
        val base = managers.ifEmpty { active }
        if (preserveSelectedId.isBlank() || base.any { it.id == preserveSelectedId }) return base
        val extra = staff.firstOrNull { it.id == preserveSelectedId }
        return if (extra != null) listOf(extra) + base else base
    }

    fun officeStaff(
        staff: List<StaffMember>,
        preserveSelectedId: String = ""
    ): List<StaffMember> {
        val active = activeStaffOrFallback(staff)
        if (preserveSelectedId.isBlank() || active.any { it.id == preserveSelectedId }) return active
        val extra = staff.firstOrNull { it.id == preserveSelectedId }
        return if (extra != null) listOf(extra) + active else active
    }

    fun collectDeletedStaffSummaries(
        staff: List<StaffMember>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        pettyCash: List<PettyCashTx>
    ): List<DeletedStaffFinancialSummary> {
        val existingIds = staff.map { it.id }.toSet()
        val orphanIds = linkedSetOf<String>()
        cases.filter { it.expertId.isNotBlank() && it.expertId !in existingIds && it.commissionAmount != 0.0 }
            .forEach { orphanIds += it.expertId }
        courses.filter { it.instructorId.isNotBlank() && it.instructorId !in existingIds && it.instructorFee != 0.0 }
            .forEach { orphanIds += it.instructorId }
        pettyCash.filter { it.staffId.isNotBlank() && it.staffId !in existingIds && it.approved }
            .forEach { orphanIds += it.staffId }

        return orphanIds.mapNotNull { id ->
            val comm = cases.filter { it.expertId == id }.sumOf { it.commissionAmount }
            val instFee = courses.filter { it.instructorId == id }.sumOf { it.instructorFee }
            val adv = pettyCash.filter { it.staffId == id && it.approved && it.typeEnum() == PettyCashType.ADVANCE }.sumOf { it.amount }
            val exp = pettyCash.filter { it.staffId == id && it.approved && it.typeEnum() == PettyCashType.EXPENSE }.sumOf { it.amount }
            val set = pettyCash.filter { it.staffId == id && it.approved && it.typeEnum() == PettyCashType.SETTLEMENT }.sumOf { it.amount }
            val remain = adv - exp - set
            if (comm == 0.0 && instFee == 0.0 && remain == 0.0) return@mapNotNull null
            val name = cases.firstOrNull { it.expertId == id }?.expertName?.takeIf { it.isNotBlank() }
                ?: courses.firstOrNull { it.instructorId == id }?.instructorName?.takeIf { it.isNotBlank() }
                ?: pettyCash.firstOrNull { it.staffId == id }?.staffName?.takeIf { it.isNotBlank() }
                ?: "همکار حذف‌شده"
            DeletedStaffFinancialSummary(
                staffId = id,
                displayName = name,
                inspectionCommission = comm,
                instructorFee = instFee,
                pettyCashRemaining = remain
            )
        }
    }
}



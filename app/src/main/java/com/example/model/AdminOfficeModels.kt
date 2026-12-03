package com.example.model

import androidx.annotation.Keep
import com.example.util.ShamsiCalendar
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.round

// ==================== ADMIN, SECRETARIAT & HR ENUMS ====================

enum class LetterType(val labelFa: String, val codeSymbolFa: String) {
    OUTGOING("نامه صادره", "ص"),
    INCOMING("نامه وارده", "و"),
    INTERNAL("مکاتبه داخلی", "د")
}

enum class LetterPriority(val labelFa: String) {
    NORMAL("عادی"),
    URGENT("فوری / آنی"),
    CONFIDENTIAL("محرمانه")
}

enum class LetterStatus(val labelFa: String) {
    DRAFT("پیش‌نویس"),
    SENT("ارسال‌شده / صادره"),
    RECEIVED("ثبت وارده / ارجاع‌شده"),
    REPLIED("پاسخ داده‌شده"),
    ARCHIVED("بایگانی‌شده")
}

enum class EmploymentType(val labelFa: String) {
    FULL_TIME("تمام‌وقت (رسمی / قراردادی)"),
    PART_TIME("پاره‌وقت"),
    PROJECT("پروژه‌ای / کارگاهی"),
    CONSULTANT("مشاور / حق‌الزحمه")
}

enum class LeaveMissionType(val labelFa: String) {
    ANNUAL_LEAVE("مرخصی استحقاقی"),
    SICK_LEAVE("مرخصی استعلاجی"),
    UNPAID_LEAVE("مرخصی بدون حقوق"),
    MISSION("مأموریت اداری / میدانی")
}

enum class LeaveApprovalStatus(val labelFa: String) {
    PENDING("در انتظار تأیید مدیریت"),
    APPROVED("تأیید شده"),
    REJECTED("رد شده")
}

enum class PayrollStatus(val labelFa: String) {
    DRAFT("پیش‌نویس محاسبه"),
    FINALIZED("تأیید نهایی و سند خورده")
}

enum class TaskPriority(val labelFa: String) {
    LOW("کم"),
    MEDIUM("متوسط"),
    HIGH("زیاد"),
    URGENT("فوری")
}

enum class OfficeTaskStatus(val labelFa: String) {
    TODO("در صف انجام"),
    IN_PROGRESS("در حال پیگیری"),
    DONE("انجام‌شده")
}

enum class ErpLinkType(val labelFa: String) {
    NONE("بدون ارجاع"),
    CONTRACT("پیمان / پروژه"),
    CASE("پرونده بازرسی"),
    COURSE("دوره آموزشی")
}

// ==================== TOP-LEVEL ADMIN & SECRETARIAT ENTITIES ====================

@Keep
@IgnoreExtraProperties
data class OfficeLetter(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val letterType: String = LetterType.OUTGOING.name,
    val letterNo: String = "",
    val dateShamsi: String = "",
    val subject: String = "",
    val partyType: String = "CLIENT", // CLIENT | SUPPLIER | CUSTOM
    val partyId: String = "",
    val partyName: String = "",
    val attachmentsCount: Int = 0,
    val attachmentDesc: String = "",
    val priority: String = LetterPriority.NORMAL.name,
    val status: String = LetterStatus.DRAFT.name,
    val assignedToStaffId: String = "",
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val referralNote: String = "",
    val linkType: String = ErpLinkType.NONE.name,
    val linkedId: String = "",
    val linkedTitle: String = "",
    val bodyText: String = "",
    val scanImageBase64: String = "",
    val includeCeoSignature: Boolean = true,
    val includeStamp: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): LetterType = safeEnumOf(letterType, LetterType.OUTGOING)
    fun priorityEnum(): LetterPriority = safeEnumOf(priority, LetterPriority.NORMAL)
    fun statusEnum(): LetterStatus = safeEnumOf(status, LetterStatus.DRAFT)
    fun linkTypeEnum(): ErpLinkType = safeEnumOf(linkType, ErpLinkType.NONE)
}

@Keep
@IgnoreExtraProperties
data class LeaveMissionRequest(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val staffId: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val requestType: String = LeaveMissionType.ANNUAL_LEAVE.name,
    val startDateShamsi: String = "",
    val endDateShamsi: String = "",
    val durationDays: Double = 1.0,
    val durationHours: Double = 0.0,
    val reason: String = "",
    val linkedContractId: String = "",
    val linkedContractCode: String = "",
    val linkedCaseId: String = "",
    val status: String = LeaveApprovalStatus.PENDING.name,
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): LeaveMissionType = safeEnumOf(requestType, LeaveMissionType.ANNUAL_LEAVE)
    fun statusEnum(): LeaveApprovalStatus = safeEnumOf(status, LeaveApprovalStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class PayrollSlip(
    val staffId: String = "",
    val staffName: String = "",
    val personnelCode: String = "",
    val bankAccount: String = "",
    val costCenter: String = CostCenter.GENERAL.name,
    val contractId: String = "",
    val contractCode: String = "",
    val workedDays: Int = 30,
    val baseSalary: Double = 0.0,
    val housingAllowance: Double = 0.0,
    val foodAllowance: Double = 0.0,
    val childAllowance: Double = 0.0,
    val overtimePay: Double = 0.0,
    val missionPay: Double = 0.0,
    val commissionAndTeachingPay: Double = 0.0,
    val settledCommissionPay: Double = 0.0,
    val grossPay: Double = 0.0,
    val insured: Boolean = true,
    val employeeInsurance: Double = 0.0,
    val employerInsurance: Double = 0.0,
    val taxDeduction: Double = 0.0,
    val advanceDeduction: Double = 0.0,
    val otherDeductions: Double = 0.0,
    val netPayable: Double = 0.0,
    val note: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "staffId" to staffId,
        "staffName" to staffName,
        "personnelCode" to personnelCode,
        "bankAccount" to bankAccount,
        "costCenter" to costCenter,
        "contractId" to contractId,
        "contractCode" to contractCode,
        "workedDays" to workedDays,
        "baseSalary" to baseSalary,
        "housingAllowance" to housingAllowance,
        "foodAllowance" to foodAllowance,
        "childAllowance" to childAllowance,
        "overtimePay" to overtimePay,
        "missionPay" to missionPay,
        "commissionAndTeachingPay" to commissionAndTeachingPay,
        "settledCommissionPay" to settledCommissionPay,
        "grossPay" to grossPay,
        "insured" to insured,
        "employeeInsurance" to employeeInsurance,
        "employerInsurance" to employerInsurance,
        "taxDeduction" to taxDeduction,
        "advanceDeduction" to advanceDeduction,
        "otherDeductions" to otherDeductions,
        "netPayable" to netPayable,
        "note" to note
    )
}

@Keep
@IgnoreExtraProperties
data class PayrollRun(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val yearShamsi: Int = 1405,
    val monthShamsi: Int = 1,
    val periodLabel: String = "1405/01",
    val issueDateShamsi: String = "",
    val defaultCostCenter: String = CostCenter.GENERAL.name,
    val defaultContractId: String = "",
    val defaultContractCode: String = "",
    val status: String = PayrollStatus.DRAFT.name,
    val settleCommissionsInPayroll: Boolean = false,
    val bankDisbursed: Boolean = false,
    val bankDisbursedDateShamsi: String = "",
    val slips: List<PayrollSlip> = emptyList(),
    val journalEntryId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): PayrollStatus = safeEnumOf(status, PayrollStatus.DRAFT)
    fun costCenterEnum(): CostCenter = safeEnumOf(defaultCostCenter, CostCenter.GENERAL)
    fun totalGross(): Double = slips.sumOf { it.grossPay }
    fun totalEmployeeInsurance(): Double = slips.sumOf { it.employeeInsurance }
    fun totalEmployerInsurance(): Double = slips.sumOf { it.employerInsurance }
    fun totalTax(): Double = slips.sumOf { it.taxDeduction }
    fun totalAdvanceOffset(): Double = slips.sumOf { it.advanceDeduction }
    fun totalNetPayable(): Double = slips.sumOf { it.netPayable }
}

@Keep
@IgnoreExtraProperties
data class MeetingResolution(
    val resolutionId: String = "",
    val text: String = "",
    val assigneeName: String = "",
    val dueDateShamsi: String = "",
    val done: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "resolutionId" to resolutionId,
        "text" to text,
        "assigneeName" to assigneeName,
        "dueDateShamsi" to dueDateShamsi,
        "done" to done
    )
}

@Keep
@IgnoreExtraProperties
data class MeetingMinutes(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val minuteNo: String = "",
    val title: String = "",
    val dateShamsi: String = "",
    val timeStr: String = "",
    val location: String = "",
    val attendeesText: String = "",
    val agenda: String = "",
    val summaryNotes: String = "",
    val resolutions: List<MeetingResolution> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficeTask(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = OfficeTaskStatus.TODO.name,
    val assigneeId: String = "",
    val assigneeUid: String = "",
    val assigneeName: String = "",
    val dueDateShamsi: String = "",
    val linkType: String = ErpLinkType.NONE.name,
    val linkedId: String = "",
    val linkedTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): TaskPriority = safeEnumOf(priority, TaskPriority.MEDIUM)
    fun statusEnum(): OfficeTaskStatus = safeEnumOf(status, OfficeTaskStatus.TODO)
    fun linkTypeEnum(): ErpLinkType = safeEnumOf(linkType, ErpLinkType.NONE)
}

// ==================== PURE SECRETARIAT & PAYROLL MATH ====================

fun nextOfficeLetterNumber(
    existing: List<OfficeLetter>,
    letterType: LetterType,
    year: Int = ShamsiCalendar.currentShamsiYear()
): String {
    val prefix = "$year/${letterType.codeSymbolFa}/"
    val maxSeq = existing
        .filter { it.typeEnum() == letterType }
        .mapNotNull { letter ->
            val clean = ShamsiCalendar.toLatinDigits(letter.letterNo).trim()
            if (clean.startsWith(prefix)) {
                clean.removePrefix(prefix).toIntOrNull()
            } else {
                Regex("(\\d+)$").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }
        }.maxOrNull() ?: 100
    return "$prefix${maxOf(maxSeq + 1, 101)}"
}

fun nextMinuteNumber(
    existing: List<MeetingMinutes>,
    year: Int = ShamsiCalendar.currentShamsiYear()
): String {
    val prefix = "MTG-$year-"
    val maxSeq = existing.mapNotNull { m ->
        val clean = ShamsiCalendar.toLatinDigits(m.minuteNo).trim()
        if (clean.startsWith(prefix)) clean.removePrefix(prefix).toIntOrNull()
        else Regex("(\\d+)$").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }.maxOrNull() ?: 100
    return "$prefix${maxOf(maxSeq + 1, 101)}"
}

fun computeProgressiveIranPayrollTax(taxableMonthlyRial: Double): Double {
    // Simplified configurable monthly Iranian progressive payroll tax brackets (Rial)
    // Exempt threshold: 144,000,000 Rial/month (~14.4M Toman)
    val exempt = 144_000_000.0
    if (taxableMonthlyRial <= exempt) return 0.0
    val brackets = listOf(
        144_000_000.0 to 198_000_000.0 to 0.10,
        198_000_000.0 to 320_000_000.0 to 0.15,
        320_000_000.0 to 440_000_000.0 to 0.20,
        440_000_000.0 to Double.MAX_VALUE to 0.30
    )
    var tax = 0.0
    for ((range, rate) in brackets) {
        val (low, high) = range
        if (taxableMonthlyRial > low) {
            val slice = minOf(taxableMonthlyRial, high) - low
            tax += slice * rate
        }
    }
    return round(tax)
}

fun computePayrollSlip(
    staff: StaffMember,
    workedDays: Int = 30,
    overtimePay: Double = 0.0,
    missionPay: Double = 0.0,
    commissionAndTeachingPay: Double = 0.0,
    settleCommissions: Boolean = false,
    advanceDeduction: Double = 0.0,
    otherDeductions: Double = 0.0,
    overrideTaxDeduction: Double? = null,
    costCenter: CostCenter = CostCenter.GENERAL,
    contractId: String = "",
    contractCode: String = ""
): PayrollSlip {
    val safeDays = workedDays.coerceIn(0, 31)
    val dayFactor = safeDays / 30.0
    val earnedBase = round(staff.baseSalary.coerceAtLeast(0.0) * dayFactor)
    val earnedHousing = round(staff.housingAllowance.coerceAtLeast(0.0) * dayFactor)
    val earnedFood = round(staff.foodAllowance.coerceAtLeast(0.0) * dayFactor)
    val earnedChild = round(staff.childAllowance.coerceAtLeast(0.0) * dayFactor)
    val safeOvertime = overtimePay.coerceAtLeast(0.0)
    val safeMission = missionPay.coerceAtLeast(0.0)
    val safeComm = commissionAndTeachingPay.coerceAtLeast(0.0)
    val settledComm = if (settleCommissions) safeComm else 0.0

    val gross = earnedBase + earnedHousing + earnedFood + earnedChild + safeOvertime + safeMission + safeComm
    // SSO insurable base excludes child allowance & mission/reimbursements per standard practice
    val insurable = (earnedBase + earnedHousing + earnedFood + safeOvertime).coerceAtLeast(0.0)
    val empIns = if (staff.insured && insurable > 0.0) round(insurable * 0.07) else 0.0
    val emplrIns = if (staff.insured && insurable > 0.0) round(insurable * 0.23) else 0.0
    val taxable = (gross - settledComm - empIns).coerceAtLeast(0.0)
    val tax = (overrideTaxDeduction ?: computeProgressiveIranPayrollTax(taxable)).coerceAtLeast(0.0)
    val advDed = advanceDeduction.coerceAtLeast(0.0)
    val otherDed = otherDeductions.coerceAtLeast(0.0)
    val net = (gross - empIns - tax - advDed - otherDed).coerceAtLeast(0.0)

    return PayrollSlip(
        staffId = staff.id,
        staffName = staff.name,
        personnelCode = staff.personnelCode,
        bankAccount = staff.bankAccount,
        costCenter = costCenter.name,
        contractId = contractId,
        contractCode = contractCode,
        workedDays = safeDays,
        baseSalary = earnedBase,
        housingAllowance = earnedHousing,
        foodAllowance = earnedFood,
        childAllowance = earnedChild,
        overtimePay = safeOvertime,
        missionPay = safeMission,
        commissionAndTeachingPay = safeComm,
        settledCommissionPay = settledComm,
        grossPay = gross,
        insured = staff.insured,
        employeeInsurance = empIns,
        employerInsurance = emplrIns,
        taxDeduction = tax,
        advanceDeduction = advDed,
        otherDeductions = otherDed,
        netPayable = net
    )
}

fun buildPayrollJournalLines(
    run: PayrollRun,
    payDirectlyFromBank: Boolean = false
): List<JournalLine> {
    val lines = mutableListOf<JournalLine>()
    val totalSalaryExpense = run.slips.sumOf { (it.grossPay - it.settledCommissionPay).coerceAtLeast(0.0) }
    val totalSettledComm = run.slips.sumOf { it.settledCommissionPay.coerceAtLeast(0.0) }
    val totalEmployerIns = run.slips.sumOf { it.employerInsurance.coerceAtLeast(0.0) }
    val totalStatutory = run.slips.sumOf { (it.employeeInsurance + it.employerInsurance + it.taxDeduction + it.otherDeductions).coerceAtLeast(0.0) }
    val totalAdvance = run.slips.sumOf { it.advanceDeduction.coerceAtLeast(0.0) }
    val totalNet = run.slips.sumOf { it.netPayable.coerceAtLeast(0.0) }

    val expectedDebits = totalSalaryExpense + totalSettledComm + totalEmployerIns
    val expectedCredits = totalStatutory + totalAdvance + totalNet
    val diff = expectedDebits - expectedCredits
    val adjustedNet = (totalNet + diff).coerceAtLeast(0.0)

    if (totalSalaryExpense > 0.0) {
        lines += JournalLine("5110", debit = totalSalaryExpense, description = "هزینه حقوق و دستمزد پرسنل (${run.periodLabel})")
    }
    if (totalSettledComm > 0.0) {
        lines += JournalLine("2100", debit = totalSettledComm, description = "تسویه کارمزد/حق‌التدریس در لیست حقوق (${run.periodLabel})")
    }
    if (totalEmployerIns > 0.0) {
        lines += JournalLine("5120", debit = totalEmployerIns, description = "بیمه تأمین اجتماعی سهم کارفرما ۲۳٪ (${run.periodLabel})")
    }
    if (totalStatutory > 0.0) {
        lines += JournalLine("2400", credit = totalStatutory, description = "بیمه ۳۰٪، مالیات حقوق و کسورات قانونی (${run.periodLabel})")
    }
    if (totalAdvance > 0.0) {
        lines += JournalLine("1500", credit = totalAdvance, description = "کسر مساعده / تسویه تنخواه از حقوق (${run.periodLabel})")
    }
    if (adjustedNet > 0.0) {
        val creditAcct = if (payDirectlyFromBank) "1100" else "2120"
        val creditDesc = if (payDirectlyFromBank) "پرداخت مستقیم خالص حقوق از بانک (${run.periodLabel})" else "حقوق پرداختنی خالص پرسنل (${run.periodLabel})"
        lines += JournalLine(creditAcct, credit = adjustedNet, description = creditDesc)
    }
    return lines
}

fun buildPayrollDisbursementJournalLines(run: PayrollRun): List<JournalLine> {
    val totalNet = run.totalNetPayable().coerceAtLeast(0.0)
    if (totalNet <= 0.0) return emptyList()
    return listOf(
        JournalLine("2120", debit = totalNet, description = "تسویه حقوق پرداختنی پرسنل (${run.periodLabel})"),
        JournalLine("1100", credit = totalNet, description = "واریز حقوق پرسنل از بانک (${run.periodLabel})")
    )
}

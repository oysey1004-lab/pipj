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
    val leaveWithoutPayDays: Int = 0,
    val sickLeaveDays: Int = 0,
    val baseSalary: Double = 0.0,
    val housingAllowance: Double = 0.0,
    val foodAllowance: Double = 0.0,
    val childAllowance: Double = 0.0,
    val maritalAllowance: Double = 0.0,
    val overtimePay: Double = 0.0,
    val missionPay: Double = 0.0,
    val sanavatPay: Double = 0.0,
    val eidiPay: Double = 0.0,
    val eidiTax: Double = 0.0,
    val commissionAndTeachingPay: Double = 0.0,
    val settledCommissionPay: Double = 0.0,
    val grossPay: Double = 0.0,
    val insurableWage: Double = 0.0,
    val insured: Boolean = true,
    val employeeInsurance: Double = 0.0,
    val employerInsurance: Double = 0.0,
    val employerBaseIns: Double = 0.0,
    val employerUnempIns: Double = 0.0,
    val taxDeduction: Double = 0.0,
    val advanceDeduction: Double = 0.0,
    val loanInstallmentDeduction: Double = 0.0,
    val loanId: String = "",
    val supplementaryInsuranceDeduction: Double = 0.0,
    val otherDeductions: Double = 0.0,
    val netPayable: Double = 0.0,
    val note: String = ""
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("staffId", staffId)
        put("staffName", staffName)
        put("personnelCode", personnelCode)
        put("bankAccount", bankAccount)
        put("costCenter", costCenter)
        put("contractId", contractId)
        put("contractCode", contractCode)
        put("workedDays", workedDays)
        put("leaveWithoutPayDays", leaveWithoutPayDays)
        put("sickLeaveDays", sickLeaveDays)
        put("baseSalary", baseSalary)
        put("housingAllowance", housingAllowance)
        put("foodAllowance", foodAllowance)
        put("childAllowance", childAllowance)
        put("maritalAllowance", maritalAllowance)
        put("overtimePay", overtimePay)
        put("missionPay", missionPay)
        put("sanavatPay", sanavatPay)
        put("eidiPay", eidiPay)
        put("eidiTax", eidiTax)
        put("commissionAndTeachingPay", commissionAndTeachingPay)
        put("settledCommissionPay", settledCommissionPay)
        put("grossPay", grossPay)
        put("insurableWage", insurableWage)
        put("insured", insured)
        put("employeeInsurance", employeeInsurance)
        put("employerInsurance", employerInsurance)
        put("employerBaseIns", employerBaseIns)
        put("employerUnempIns", employerUnempIns)
        put("taxDeduction", taxDeduction)
        put("advanceDeduction", advanceDeduction)
        put("loanInstallmentDeduction", loanInstallmentDeduction)
        if (loanId.isNotBlank()) put("loanId", loanId)
        put("supplementaryInsuranceDeduction", supplementaryInsuranceDeduction)
        put("otherDeductions", otherDeductions)
        put("netPayable", netPayable)
        put("note", note)
    }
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
    val bankAccountId: String = "",
    val slips: List<PayrollSlip> = emptyList(),
    val journalEntryId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): PayrollStatus = safeEnumOf(status, PayrollStatus.DRAFT)
    fun costCenterEnum(): CostCenter = safeEnumOf(defaultCostCenter, CostCenter.GENERAL)
    fun totalGross(): Double = slips.sumOf { it.grossPay }
    fun totalSanavat(): Double = slips.sumOf { it.sanavatPay }
    fun totalEidi(): Double = slips.sumOf { it.eidiPay }
    fun totalLoanDeduction(): Double = slips.sumOf { it.loanInstallmentDeduction }
    fun totalInsurableWage(): Double = slips.sumOf { it.insurableWage }
    fun totalEmployeeInsurance(): Double = slips.sumOf { it.employeeInsurance }
    fun totalEmployerInsurance(): Double = slips.sumOf { it.employerInsurance }
    fun totalTax(): Double = slips.sumOf { it.taxDeduction + it.eidiTax }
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

fun computeProgressiveIranPayrollTax(
    taxableMonthlyRial: Double,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): Double {
    val exempt = fiscalConfig.monthlySalaryTaxExemptRial.coerceAtLeast(0.0)
    if (taxableMonthlyRial <= exempt) return 0.0
    var tax = 0.0
    for (b in fiscalConfig.salaryTaxBrackets) {
        val low = b.fromMonthlyRial.coerceAtLeast(0.0)
        val high = if (b.toMonthlyRial <= 0.0) Double.MAX_VALUE else b.toMonthlyRial
        if (taxableMonthlyRial > low && high > low) {
            val slice = minOf(taxableMonthlyRial, high) - low
            tax += slice * b.rate.coerceIn(0.0, 1.0)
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
    contractCode: String = "",
    sanavatPay: Double = 0.0,
    eidiPay: Double = 0.0,
    loanInstallmentDeduction: Double = 0.0,
    loanId: String = "",
    supplementaryInsuranceDeduction: Double = 0.0,
    leaveWithoutPayDays: Int = 0,
    sickLeaveDays: Int = 0,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): PayrollSlip {
    val safeDays = workedDays.coerceIn(0, 31)
    val dayFactor = safeDays / 30.0
    val earnedBase = round(staff.baseSalary.coerceAtLeast(0.0) * dayFactor)
    val earnedHousing = round(staff.housingAllowance.coerceAtLeast(0.0) * dayFactor)
    val earnedFood = round(staff.foodAllowance.coerceAtLeast(0.0) * dayFactor)
    val earnedChild = round(staff.childAllowance.coerceAtLeast(0.0) * dayFactor)
    val earnedMarital = round(staff.maritalAllowance.coerceAtLeast(0.0) * dayFactor)
    val safeOvertime = overtimePay.coerceAtLeast(0.0)
    val safeMission = missionPay.coerceAtLeast(0.0)
    val safeSanavat = sanavatPay.coerceAtLeast(0.0)
    val safeEidi = eidiPay.coerceAtLeast(0.0)
    val safeComm = commissionAndTeachingPay.coerceAtLeast(0.0)
    val settledComm = if (settleCommissions) safeComm else 0.0

    val gross = earnedBase + earnedHousing + earnedFood + earnedChild + earnedMarital +
        safeOvertime + safeMission + safeSanavat + safeEidi + safeComm

    // SSO insurable wage excludes child allowance, mission reimbursements, sanavat & eidi, and is capped at 7x statutory daily minimum wage
    val rawInsurable = (earnedBase + earnedHousing + earnedFood + earnedMarital + safeOvertime).coerceAtLeast(0.0)
    val ssoMonthlyCap = if (fiscalConfig.ssoMinDailyWageRial > 0.0 && safeDays > 0) {
        round(fiscalConfig.ssoMinDailyWageRial * fiscalConfig.ssoMaxWageMultiplier * safeDays)
    } else Double.MAX_VALUE
    val insurable = minOf(rawInsurable, ssoMonthlyCap).coerceAtLeast(0.0)

    val empIns = if (staff.insured && insurable > 0.0) round(insurable * fiscalConfig.ssoEmployeeRate) else 0.0
    val emplrBase = if (staff.insured && insurable > 0.0) round(insurable * fiscalConfig.ssoEmployerRate) else 0.0
    val emplrUnemp = if (staff.insured && insurable > 0.0) round(insurable * fiscalConfig.ssoUnemploymentRate) else 0.0
    val emplrIns = emplrBase + emplrUnemp

    // Regular salary taxable income (Sanavat exempt under Art. 91; Eidi has separate statutory Eidi exemption = monthlySalaryTaxExemptRial)
    val taxableRegular = (gross - safeSanavat - safeEidi - settledComm - empIns).coerceAtLeast(0.0)
    val regTax = (overrideTaxDeduction ?: computeProgressiveIranPayrollTax(taxableRegular, fiscalConfig)).coerceAtLeast(0.0)
    val eidiTax = if (safeEidi > fiscalConfig.eidiTaxExemptRial) {
        round((safeEidi - fiscalConfig.eidiTaxExemptRial) * 0.10)
    } else 0.0

    val advDed = advanceDeduction.coerceAtLeast(0.0)
    val loanDed = loanInstallmentDeduction.coerceAtLeast(0.0)
    val suppInsDed = supplementaryInsuranceDeduction.coerceAtLeast(0.0)
    val otherDed = otherDeductions.coerceAtLeast(0.0)
    val net = (gross - empIns - regTax - eidiTax - advDed - loanDed - suppInsDed - otherDed).coerceAtLeast(0.0)

    return PayrollSlip(
        staffId = staff.id,
        staffName = staff.name,
        personnelCode = staff.personnelCode,
        bankAccount = staff.bankAccount,
        costCenter = costCenter.name,
        contractId = contractId,
        contractCode = contractCode,
        workedDays = safeDays,
        leaveWithoutPayDays = leaveWithoutPayDays.coerceAtLeast(0),
        sickLeaveDays = sickLeaveDays.coerceAtLeast(0),
        baseSalary = earnedBase,
        housingAllowance = earnedHousing,
        foodAllowance = earnedFood,
        childAllowance = earnedChild,
        maritalAllowance = earnedMarital,
        overtimePay = safeOvertime,
        missionPay = safeMission,
        sanavatPay = safeSanavat,
        eidiPay = safeEidi,
        eidiTax = eidiTax,
        commissionAndTeachingPay = safeComm,
        settledCommissionPay = settledComm,
        grossPay = gross,
        insurableWage = insurable,
        insured = staff.insured,
        employeeInsurance = empIns,
        employerInsurance = emplrIns,
        employerBaseIns = emplrBase,
        employerUnempIns = emplrUnemp,
        taxDeduction = regTax,
        advanceDeduction = advDed,
        loanInstallmentDeduction = loanDed,
        loanId = loanId,
        supplementaryInsuranceDeduction = suppInsDed,
        otherDeductions = otherDed,
        netPayable = net
    )
}

fun buildPayrollJournalLines(
    run: PayrollRun,
    payDirectlyFromBank: Boolean = false,
    bankAccountCode: String = "1100"
): List<JournalLine> {
    val lines = mutableListOf<JournalLine>()
    val totalSanavatAndEidi = run.slips.sumOf { (it.sanavatPay + it.eidiPay).coerceAtLeast(0.0) }
    val totalSalaryExpense = run.slips.sumOf {
        (it.grossPay - it.settledCommissionPay - it.sanavatPay - it.eidiPay).coerceAtLeast(0.0)
    }
    val totalSettledComm = run.slips.sumOf { it.settledCommissionPay.coerceAtLeast(0.0) }
    val totalEmployerIns = run.slips.sumOf { it.employerInsurance.coerceAtLeast(0.0) }

    val totalSso30 = run.slips.sumOf { (it.employeeInsurance + it.employerInsurance).coerceAtLeast(0.0) }
    val totalSalaryTax = run.slips.sumOf { (it.taxDeduction + it.eidiTax).coerceAtLeast(0.0) }
    val totalOtherStat = run.slips.sumOf { (it.supplementaryInsuranceDeduction + it.otherDeductions).coerceAtLeast(0.0) }
    val totalLoanDed = run.slips.sumOf { it.loanInstallmentDeduction.coerceAtLeast(0.0) }
    val totalAdvance = run.slips.sumOf { it.advanceDeduction.coerceAtLeast(0.0) }
    val totalNet = run.slips.sumOf { it.netPayable.coerceAtLeast(0.0) }

    val expectedDebits = totalSalaryExpense + totalSanavatAndEidi + totalSettledComm + totalEmployerIns
    val expectedCredits = totalSso30 + totalSalaryTax + totalOtherStat + totalLoanDed + totalAdvance + totalNet
    val diff = expectedDebits - expectedCredits
    val adjustedNet = (totalNet + diff).coerceAtLeast(0.0)

    if (totalSalaryExpense > 0.0) {
        lines += JournalLine("5110", debit = totalSalaryExpense, description = "هزینه حقوق و دستمزد پرسنل (${run.periodLabel})")
    }
    if (totalSanavatAndEidi > 0.0) {
        lines += JournalLine("5115", debit = totalSanavatAndEidi, description = "هزینه عیدی، پاداش و سنوات پرسنل (${run.periodLabel})")
    }
    if (totalSettledComm > 0.0) {
        lines += JournalLine("2100", debit = totalSettledComm, description = "تسویه کارمزد/حق‌التدریس در لیست حقوق (${run.periodLabel})")
    }
    if (totalEmployerIns > 0.0) {
        lines += JournalLine("5120", debit = totalEmployerIns, description = "بیمه تأمین اجتماعی سهم کارفرما ۲۳٪ (${run.periodLabel})")
    }
    if (totalSso30 > 0.0) {
        lines += JournalLine("2410", credit = totalSso30, description = "حق بیمه تأمین اجتماعی ۳۰٪ پرداختنی (${run.periodLabel})")
    }
    if (totalSalaryTax > 0.0) {
        lines += JournalLine("2310", credit = totalSalaryTax, description = "مالیات حقوق و عیدی پرداختنی (${run.periodLabel})")
    }
    if (totalOtherStat > 0.0) {
        lines += JournalLine("2400", credit = totalOtherStat, description = "بیمه تکمیلی و سایر کسورات قانونی (${run.periodLabel})")
    }
    if (totalLoanDed > 0.0) {
        lines += JournalLine("1600", credit = totalLoanDed, description = "کسر قسط وام پرسنلی از حقوق (${run.periodLabel})")
    }
    if (totalAdvance > 0.0) {
        lines += JournalLine("1500", credit = totalAdvance, description = "کسر مساعده / تسویه تنخواه از حقوق (${run.periodLabel})")
    }
    if (adjustedNet > 0.0) {
        val creditAcct = if (payDirectlyFromBank) bankAccountCode.ifBlank { "1100" } else "2120"
        val creditDesc = if (payDirectlyFromBank) "پرداخت مستقیم خالص حقوق از بانک (${run.periodLabel})" else "حقوق پرداختنی خالص پرسنل (${run.periodLabel})"
        lines += JournalLine(creditAcct, credit = adjustedNet, description = creditDesc)
    }
    return lines
}

fun buildPayrollDisbursementJournalLines(
    run: PayrollRun,
    bankAccountCode: String = "1100"
): List<JournalLine> {
    val totalNet = run.totalNetPayable().coerceAtLeast(0.0)
    if (totalNet <= 0.0) return emptyList()
    return listOf(
        JournalLine("2120", debit = totalNet, description = "تسویه حقوق پرداختنی پرسنل (${run.periodLabel})"),
        JournalLine(bankAccountCode.ifBlank { "1100" }, credit = totalNet, description = "واریز حقوق پرسنل از بانک (${run.periodLabel})")
    )
}

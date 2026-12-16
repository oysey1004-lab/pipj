package com.example.model

import androidx.annotation.Keep
import com.example.util.ShamsiCalendar
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.round

// ==================== CONTRACTING ENUMS ====================

enum class ContractType(val labelFa: String) {
    LUMP_SUM("مقطوع (Lump Sum)"),
    UNIT_PRICE_BOQ("فهرست‌بها با ضریب (BOQ)"),
    MAN_HOUR_HSE("نفر-ساعت / حجمی HSE"),
    MAINTENANCE("نگهداری و راهبری")
}

enum class ContractServiceDomain(val labelFa: String, val defaultCostCenter: CostCenter) {
    CONTRACTING("پیمانکاری و اجرای پروژه", CostCenter.CONTRACTING),
    INSPECTION("ارزیابی ایمنی و بازرسی (پیمانی / ستاد)", CostCenter.INSPECTION),
    TRAINING("آموزش و دوره‌های ایمنی (پیمانی / ستاد)", CostCenter.TRAINING),
    MIXED("پیمان جامع (چندبخشی)", CostCenter.CONTRACTING)
}

enum class ContractStatus(val labelFa: String) {
    DRAFT("پیش‌نویس"),
    ACTIVE("در حال اجرا"),
    SUSPENDED("متوقف / تعلیق"),
    COMPLETED("خاتمه یافته"),
    SETTLED("تسویه قطعی")
}

enum class GuaranteeType(val labelFa: String) {
    TENDER("ضمانت‌نامه شرکت در مناقصه"),
    PERFORMANCE("ضمانت‌نامه حسن انجام تعهدات"),
    ADVANCE_PAYMENT("ضمانت‌نامه پیش‌پرداخت"),
    RETENTION_RELEASE("ضمانت‌نامه استرداد کسور وجه‌الضمان")
}

enum class StatementStatus(val labelFa: String) {
    DRAFT("پیش‌نویس کارگاه"),
    SUBMITTED("ارسال شده به کارفرما"),
    APPROVED("تأیید شده و ثبت‌شده در دفتر کل")
}

enum class SubcontractStatus(val labelFa: String) {
    ACTIVE("فعال"),
    COMPLETED("تکمیل‌شده"),
    CANCELLED("لغو شده")
}

// ==================== EMBEDDED CONTRACTING MODELS ====================

@Keep
@IgnoreExtraProperties
data class ContractBoqItem(
    val itemId: String = "",
    val rowCode: String = "",
    val description: String = "",
    val unit: String = "دستگاه / واحد",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0
) {
    fun totalAmount(coefficient: Double = 1.0): Double =
        round(quantity.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0) * coefficient.coerceAtLeast(0.0))

    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "rowCode" to rowCode,
        "description" to description,
        "unit" to unit.ifBlank { "واحد" },
        "quantity" to quantity,
        "unitPrice" to unitPrice
    )
}

@Keep
@IgnoreExtraProperties
data class ContractAddendum(
    val addendumId: String = "",
    val addendumNo: String = "",
    val dateShamsi: String = "",
    val title: String = "",
    val amountDelta: Double = 0.0,
    val newEndDateShamsi: String = "",
    val description: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "addendumId" to addendumId,
        "addendumNo" to addendumNo,
        "dateShamsi" to dateShamsi,
        "title" to title,
        "amountDelta" to amountDelta,
        "newEndDateShamsi" to newEndDateShamsi,
        "description" to description
    )
}

@Keep
@IgnoreExtraProperties
data class ContractGuarantee(
    val guaranteeId: String = "",
    val guaranteeType: String = GuaranteeType.PERFORMANCE.name,
    val bankName: String = "",
    val guaranteeNo: String = "",
    val amount: Double = 0.0,
    val issueDateShamsi: String = "",
    val expiryDateShamsi: String = "",
    val released: Boolean = false,
    val note: String = ""
) {
    fun typeEnum(): GuaranteeType = safeEnumOf(guaranteeType, GuaranteeType.PERFORMANCE)

    fun toMap(): Map<String, Any> = mapOf(
        "guaranteeId" to guaranteeId,
        "guaranteeType" to guaranteeType,
        "bankName" to bankName,
        "guaranteeNo" to guaranteeNo,
        "amount" to amount,
        "issueDateShamsi" to issueDateShamsi,
        "expiryDateShamsi" to expiryDateShamsi,
        "released" to released,
        "note" to note
    )
}

@Keep
@IgnoreExtraProperties
data class StatementBoqLine(
    val boqItemId: String = "",
    val rowCode: String = "",
    val description: String = "",
    val unit: String = "",
    val contractQty: Double = 0.0,
    val unitPrice: Double = 0.0,
    val prevCumulativeQty: Double = 0.0,
    val currentPeriodQty: Double = 0.0
) {
    fun totalCumulativeQty(): Double = (prevCumulativeQty.coerceAtLeast(0.0) + currentPeriodQty.coerceAtLeast(0.0))

    fun prevCumulativeAmount(coefficient: Double = 1.0): Double =
        round(prevCumulativeQty.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0) * coefficient.coerceAtLeast(0.0))

    fun currentPeriodAmount(coefficient: Double = 1.0): Double =
        round(currentPeriodQty.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0) * coefficient.coerceAtLeast(0.0))

    fun totalCumulativeAmount(coefficient: Double = 1.0): Double =
        round(totalCumulativeQty() * unitPrice.coerceAtLeast(0.0) * coefficient.coerceAtLeast(0.0))

    fun physicalProgressPercent(): Double =
        if (contractQty > 0.0) ((totalCumulativeQty() / contractQty) * 100.0).coerceAtLeast(0.0) else 0.0

    fun toMap(): Map<String, Any> = mapOf(
        "boqItemId" to boqItemId,
        "rowCode" to rowCode,
        "description" to description,
        "unit" to unit,
        "contractQty" to contractQty,
        "unitPrice" to unitPrice,
        "prevCumulativeQty" to prevCumulativeQty,
        "currentPeriodQty" to currentPeriodQty
    )
}

@Keep
@IgnoreExtraProperties
data class DailySitePhoto(
    val photoId: String = "",
    val caption: String = "",
    val gpsCoords: String = "",
    val capturedAtShamsi: String = "",
    val thumbnailBase64: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "photoId" to photoId,
        "caption" to caption,
        "gpsCoords" to gpsCoords,
        "capturedAtShamsi" to capturedAtShamsi,
        "thumbnailBase64" to thumbnailBase64
    )
}

// ==================== TOP-LEVEL CONTRACTING FIRESTORE ENTITIES ====================

@Keep
@IgnoreExtraProperties
data class ContractProject(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val contractCode: String = "",
    val title: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val subject: String = "",
    val projectAddress: String = "",
    val gpsCoords: String = "",
    val managerId: String = "",
    val managerName: String = "",
    val contractType: String = ContractType.UNIT_PRICE_BOQ.name,
    val signedDateShamsi: String = "",
    val startDateShamsi: String = "",
    val endDateShamsi: String = "",
    val status: String = ContractStatus.ACTIVE.name,
    val initialAmount: Double = 0.0,
    val boqCoefficient: Double = 1.0,
    val prepaymentPercent: Double = 0.0,
    val prepaymentReceived: Double = 0.0,
    val performanceRetentionPercent: Double = 10.0,
    val insuranceRetentionPercent: Double = 5.0,
    val withholdingTaxPercent: Double = 0.0,
    val vatSubject: Boolean = true,
    val vatPercent: Double = 10.0,
    val boqItems: List<ContractBoqItem> = emptyList(),
    val addenda: List<ContractAddendum> = emptyList(),
    val guarantees: List<ContractGuarantee> = emptyList(),
    val serviceDomain: String = ContractServiceDomain.CONTRACTING.name,
    val costCenter: String = CostCenter.CONTRACTING.name,
    val setadTenderNo: String = "",
    val ssoWorkshopCode: String = "",
    val ssoContractRowCode: String = "",
    val ssoCoefficient: Double = 16.67,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ContractType = safeEnumOf(contractType, ContractType.UNIT_PRICE_BOQ)
    fun statusEnum(): ContractStatus = safeEnumOf(status, ContractStatus.ACTIVE)
    fun serviceDomainEnum(): ContractServiceDomain = safeEnumOf(serviceDomain, ContractServiceDomain.CONTRACTING)
    fun costCenterEnum(): CostCenter = safeEnumOf(costCenter, serviceDomainEnum().defaultCostCenter)

    fun boqTotalAmount(): Double =
        boqItems.sumOf { it.totalAmount(boqCoefficient) }

    fun baseContractAmount(): Double =
        if (initialAmount > 0.0) initialAmount else boqTotalAmount()

    fun addendaTotalAmount(): Double =
        addenda.sumOf { it.amountDelta }

    fun effectiveTotalAmount(): Double =
        (baseContractAmount() + addendaTotalAmount()).coerceAtLeast(0.0)

    fun effectiveEndDateShamsi(): String =
        addenda.mapNotNull { it.newEndDateShamsi.trim().takeIf { d -> d.isNotBlank() } }.lastOrNull()
            ?: endDateShamsi

    fun effectiveVatPercent(): Double = if (vatSubject) vatPercent.coerceAtLeast(0.0) else 0.0
}

@Keep
@IgnoreExtraProperties
data class ProgressStatement(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val contractTitle: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val statementNo: Int = 1,
    val statementCode: String = "",
    val isFinal: Boolean = false,
    val periodFromShamsi: String = "",
    val periodToShamsi: String = "",
    val statementDateShamsi: String = "",
    val boqLines: List<StatementBoqLine> = emptyList(),
    val boqCoefficient: Double = 1.0,
    val grossAmount: Double = 0.0,
    val prevCumulativeGross: Double = 0.0,
    val adjustmentAmount: Double = 0.0,
    val vatPercent: Double = 10.0,
    val vatAmount: Double = 0.0,
    val prepaymentDeduction: Double = 0.0,
    val performanceRetention: Double = 0.0,
    val insuranceRetention: Double = 0.0,
    val taxDeduction: Double = 0.0,
    val penaltyDeduction: Double = 0.0,
    val netPayable: Double = 0.0,
    val status: String = StatementStatus.DRAFT.name,
    val approvedByUid: String = "",
    val approvedDateShamsi: String = "",
    val journalPosted: Boolean = false,
    val paidAmount: Double = 0.0,
    val payments: List<PaymentRecord> = emptyList(),
    val performanceRetentionReleased: Boolean = false,
    val performanceReleaseDateShamsi: String = "",
    val performanceReleasedAmount: Double = 0.0,
    val insuranceRetentionReleased: Boolean = false,
    val insuranceReleaseDateShamsi: String = "",
    val insuranceClearanceNo: String = "",
    val insuranceReleasedAmount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): StatementStatus = safeEnumOf(status, StatementStatus.DRAFT)
    fun grossWithAdjustment(): Double = (grossAmount + adjustmentAmount).coerceAtLeast(0.0)
    fun grossPlusVat(): Double = (grossWithAdjustment() + vatAmount).coerceAtLeast(0.0)
    fun totalDeductions(): Double =
        (prepaymentDeduction + performanceRetention + insuranceRetention + taxDeduction + penaltyDeduction).coerceAtLeast(0.0)
    fun balanceDue(): Double = (netPayable - paidAmount).coerceAtLeast(0.0)
    fun totalCumulativeGross(): Double = (prevCumulativeGross + grossAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class SubcontractAgreement(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val subcontractCode: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val scopeTitle: String = "",
    val totalAmount: Double = 0.0,
    val retentionPercent: Double = 10.0,
    val insuranceRetentionPercent: Double = 0.0,
    val startDateShamsi: String = "",
    val endDateShamsi: String = "",
    val status: String = SubcontractStatus.ACTIVE.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SubcontractStatus = safeEnumOf(status, SubcontractStatus.ACTIVE)
}

@Keep
@IgnoreExtraProperties
data class SubcontractStatement(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val subcontractId: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val statementNo: Int = 1,
    val dateShamsi: String = "",
    val description: String = "",
    val grossAmount: Double = 0.0,
    val retentionAmount: Double = 0.0,
    val otherDeductions: Double = 0.0,
    val netPayable: Double = 0.0,
    val paidAmount: Double = 0.0,
    val payments: List<PaymentRecord> = emptyList(),
    val journalPosted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun balanceDue(): Double = (netPayable - paidAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class DailySiteLog(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val dateShamsi: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val weather: String = "صاف / عادی",
    val manpowerCount: Int = 0,
    val activeEquipmentIds: List<String> = emptyList(),
    val activeEquipmentNames: List<String> = emptyList(),
    val workSummary: String = "",
    val dailyProgressPercent: Double = 0.0,
    val delaysAndObstacles: String = "",
    val ptwPermitsCount: Int = 0,
    val ptwNotes: String = "",
    val photos: List<DailySitePhoto> = emptyList(),
    val ncId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ContractPnlSummary(
    val contractTotalAmount: Double = 0.0,
    val cumulativeApprovedGross: Double = 0.0,
    val cumulativeApprovedVat: Double = 0.0,
    val cumulativeNetPayable: Double = 0.0,
    val totalCashCollected: Double = 0.0,
    val pendingClientReceivable: Double = 0.0,
    val heldPerformanceRetention: Double = 0.0,
    val heldInsuranceRetention: Double = 0.0,
    val subcontractCosts: Double = 0.0,
    val linkedPurchaseCosts: Double = 0.0,
    val allocatedPayrollCosts: Double = 0.0,
    val directContractExpenses: Double = 0.0,
    val totalCosts: Double = 0.0,
    val netProfit: Double = 0.0,
    val financialProgressPercent: Double = 0.0,
    val linkedCasesCosts: Double = 0.0,
    val linkedCoursesCosts: Double = 0.0
)

// ==================== PURE CONTRACTING CALCULATIONS & JOURNALS ====================

fun nextContractSequence(existing: List<ContractProject>, year: Int): Int {
    val prefix = "CNT-$year-"
    val maxSeq = existing.mapNotNull { c ->
        val clean = ShamsiCalendar.toLatinDigits(c.contractCode).trim()
        if (clean.startsWith(prefix)) {
            clean.removePrefix(prefix).toIntOrNull()
        } else {
            Regex("(\\d+)$").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
    }.maxOrNull() ?: 100
    return maxOf(maxSeq + 1, 101)
}

fun nextContractCode(existing: List<ContractProject>, year: Int = ShamsiCalendar.currentShamsiYear()): String =
    "CNT-$year-${nextContractSequence(existing, year)}"

data class StatementComputedNumbers(
    val grossAmount: Double,
    val prevCumulativeGross: Double,
    val vatAmount: Double,
    val prepaymentDeduction: Double,
    val performanceRetention: Double,
    val insuranceRetention: Double,
    val taxDeduction: Double,
    val netPayable: Double
)

fun computeProgressStatementNumbers(
    contract: ContractProject,
    boqLines: List<StatementBoqLine>,
    manualGrossAmount: Double,
    adjustmentAmount: Double,
    penaltyDeduction: Double,
    overridePrepayment: Double? = null,
    overridePerfRetention: Double? = null,
    overrideInsRetention: Double? = null,
    overrideTaxDeduction: Double? = null
): StatementComputedNumbers {
    val coeff = contract.boqCoefficient.coerceAtLeast(0.0)
    val boqGross = boqLines.sumOf { it.currentPeriodAmount(coeff) }
    val prevCum = boqLines.sumOf { it.prevCumulativeAmount(coeff) }
    val effGross = if (boqLines.isNotEmpty() && boqLines.any { it.currentPeriodQty > 0.0 }) {
        boqGross
    } else {
        manualGrossAmount.coerceAtLeast(0.0)
    }
    val baseWithAdj = (effGross + adjustmentAmount).coerceAtLeast(0.0)
    val vatPct = contract.effectiveVatPercent()
    val vatAmt = if (vatPct > 0.0) round(baseWithAdj * vatPct / 100.0) else 0.0
    val prepay = overridePrepayment ?: round(baseWithAdj * contract.prepaymentPercent.coerceAtLeast(0.0) / 100.0)
    val perfRet = overridePerfRetention ?: round(baseWithAdj * contract.performanceRetentionPercent.coerceAtLeast(0.0) / 100.0)
    val insRet = overrideInsRetention ?: round(baseWithAdj * contract.insuranceRetentionPercent.coerceAtLeast(0.0) / 100.0)
    val taxDed = overrideTaxDeduction ?: round(baseWithAdj * contract.withholdingTaxPercent.coerceAtLeast(0.0) / 100.0)
    val deductions = prepay + perfRet + insRet + taxDed + penaltyDeduction.coerceAtLeast(0.0)
    val net = (baseWithAdj + vatAmt - deductions).coerceAtLeast(0.0)
    return StatementComputedNumbers(
        grossAmount = effGross,
        prevCumulativeGross = prevCum,
        vatAmount = vatAmt,
        prepaymentDeduction = prepay,
        performanceRetention = perfRet,
        insuranceRetention = insRet,
        taxDeduction = taxDed,
        netPayable = net
    )
}

fun buildPrevCumulativeQtyMap(
    existingStatements: List<ProgressStatement>,
    excludeStatementId: String = ""
): Map<String, Double> {
    val map = mutableMapOf<String, Double>()
    existingStatements
        .filter { it.id != excludeStatementId }
        .forEach { st ->
            st.boqLines.forEach { line ->
                val key = line.boqItemId.ifBlank { line.description }
                map[key] = (map[key] ?: 0.0) + line.currentPeriodQty.coerceAtLeast(0.0)
            }
        }
    return map
}

fun buildStatementApprovalJournalLines(statement: ProgressStatement): List<JournalLine> {
    val baseRevenue = statement.grossWithAdjustment()
    val vat = statement.vatAmount.coerceAtLeast(0.0)
    val perfRet = statement.performanceRetention.coerceAtLeast(0.0)
    val insRet = statement.insuranceRetention.coerceAtLeast(0.0)
    val prepay = statement.prepaymentDeduction.coerceAtLeast(0.0)
    val taxWithheld = statement.taxDeduction.coerceAtLeast(0.0)
    val penalty = statement.penaltyDeduction.coerceAtLeast(0.0)
    val netAr = statement.netPayable.coerceAtLeast(0.0)
    val totalCreditsExpected = baseRevenue + vat
    val sumNonArDebits = perfRet + insRet + prepay + taxWithheld + penalty
    val adjustedAr = if (netAr + sumNonArDebits != totalCreditsExpected) {
        (totalCreditsExpected - sumNonArDebits).coerceAtLeast(0.0)
    } else netAr

    val lines = mutableListOf<JournalLine>()
    val cId = statement.clientId
    val cType = if (cId.isNotBlank()) "CLIENT" else ""
    val cName = statement.clientName
    if (adjustedAr > 0.0) {
        lines += JournalLine("1200", debit = adjustedAr, description = "مطالبات صورت‌وضعیت ${statement.statementCode} (${statement.clientName})", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (perfRet > 0.0) {
        lines += JournalLine("1250", debit = perfRet, description = "سپرده حسن انجام کار نزد کارفرما - ${statement.contractCode}", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (insRet > 0.0) {
        lines += JournalLine("1260", debit = insRet, description = "سپرده بیمه ماده ۳۸ نزد کارفرما - ${statement.contractCode}", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (prepay > 0.0) {
        lines += JournalLine("2260", debit = prepay, description = "استرداد پیش‌پرداخت صورت‌وضعیت ${statement.statementCode}", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (taxWithheld > 0.0) {
        lines += JournalLine("1450", debit = taxWithheld, description = "پیش‌پرداخت مالیات تکلیفی مکسوره صورت‌وضعیت ${statement.statementCode}", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (penalty > 0.0) {
        lines += JournalLine("5350", debit = penalty, description = "جرائم و کسورات غیرقابل‌استرداد صورت‌وضعیت ${statement.statementCode}", tafziliId = cId, tafziliType = cType, tafziliName = cName)
    }
    if (baseRevenue > 0.0) {
        lines += JournalLine("4300", credit = baseRevenue, description = "درآمد پیمان ${statement.contractCode} - ${statement.statementCode}")
    }
    if (vat > 0.0) {
        lines += JournalLine("2300", credit = vat, description = "ارزش افزوده صورت‌وضعیت ${statement.statementCode}")
    }
    return lines
}

fun buildStatementPaymentJournalLines(
    statement: ProgressStatement,
    amount: Double,
    method: String
): List<JournalLine> = listOf(
    JournalLine("1100", debit = amount, description = "دریافت وجه صورت‌وضعیت ${statement.statementCode} ($method)"),
    JournalLine(
        "1200",
        credit = amount,
        description = "تسویه حساب دریافتنی ${statement.clientName} - ${statement.contractCode}",
        tafziliId = statement.clientId,
        tafziliType = if (statement.clientId.isNotBlank()) "CLIENT" else "",
        tafziliName = statement.clientName
    )
)

fun buildPrepaymentReceiptJournalLines(
    contract: ContractProject,
    amount: Double
): List<JournalLine> = listOf(
    JournalLine("1100", debit = amount, description = "دریافت پیش‌پرداخت پیمان ${contract.contractCode}"),
    JournalLine(
        "2260",
        credit = amount,
        description = "پیش‌دریافت پیمان از ${contract.clientName}",
        tafziliId = contract.clientId,
        tafziliType = if (contract.clientId.isNotBlank()) "CLIENT" else "",
        tafziliName = contract.clientName
    )
)

fun buildRetentionReleaseJournalLines(
    statement: ProgressStatement,
    isInsuranceRetention: Boolean,
    amount: Double,
    clearanceNo: String = ""
): List<JournalLine> {
    val accountCode = if (isInsuranceRetention) "1260" else "1250"
    val label = if (isInsuranceRetention) {
        "آزادسازی سپرده بیمه ماده ۳۸${if (clearanceNo.isNotBlank()) " (مفاصاحساب $clearanceNo)" else ""}"
    } else {
        "آزادسازی سپرده حسن انجام کار"
    }
    return listOf(
        JournalLine("1100", debit = amount, description = "$label - ${statement.contractCode}"),
        JournalLine(
            accountCode,
            credit = amount,
            description = "$label (${statement.statementCode})",
            tafziliId = statement.clientId,
            tafziliType = if (statement.clientId.isNotBlank()) "CLIENT" else "",
            tafziliName = statement.clientName
        )
    )
}

fun buildSubcontractStatementJournalLines(subStmt: SubcontractStatement): List<JournalLine> {
    val gross = subStmt.grossAmount.coerceAtLeast(0.0)
    val withheld = (subStmt.retentionAmount + subStmt.otherDeductions).coerceAtLeast(0.0)
    val net = (gross - withheld).coerceAtLeast(0.0)
    val sId = subStmt.supplierId
    val sType = if (sId.isNotBlank()) "SUPPLIER" else ""
    val sName = subStmt.supplierName
    val lines = mutableListOf(
        JournalLine("5150", debit = gross, description = "کارکرد پیمانکار جزء ${subStmt.supplierName} (${subStmt.contractCode})", tafziliId = sId, tafziliType = sType, tafziliName = sName)
    )
    if (net > 0.0) {
        lines += JournalLine("2250", credit = net, description = "بدهی خالص به پیمانکار جزء ${subStmt.supplierName}", tafziliId = sId, tafziliType = sType, tafziliName = sName)
    }
    if (withheld > 0.0) {
        lines += JournalLine("2400", credit = withheld, description = "کسورات / سپرده پیمانکار جزء ${subStmt.supplierName}", tafziliId = sId, tafziliType = sType, tafziliName = sName)
    }
    return lines
}

fun buildSubcontractPaymentJournalLines(subStmt: SubcontractStatement, amount: Double): List<JournalLine> = listOf(
    JournalLine(
        "2250",
        debit = amount,
        description = "پرداخت به پیمانکار جزء ${subStmt.supplierName} (${subStmt.contractCode})",
        tafziliId = subStmt.supplierId,
        tafziliType = if (subStmt.supplierId.isNotBlank()) "SUPPLIER" else "",
        tafziliName = subStmt.supplierName
    ),
    JournalLine("1100", credit = amount, description = "پرداخت بانکی صورت‌وضعیت پیمانکار جزء #${subStmt.statementNo}")
)

fun computeContractPnl(
    contract: ContractProject,
    statements: List<ProgressStatement>,
    subcontractStatements: List<SubcontractStatement>,
    purchases: List<PurchaseInvoice>,
    payrollRuns: List<PayrollRun>,
    journals: List<JournalEntry>,
    linkedCases: List<InspectionCase> = emptyList(),
    linkedCourses: List<TrainingCourse> = emptyList()
): ContractPnlSummary {
    val approved = statements.filter { it.statusEnum() == StatementStatus.APPROVED }
    val rev = approved.sumOf { it.grossWithAdjustment() }
    val vat = approved.sumOf { it.vatAmount }
    val netPay = approved.sumOf { it.netPayable }
    val collected = approved.sumOf { it.paidAmount } +
        approved.sumOf { (if (it.performanceRetentionReleased) it.performanceReleasedAmount else 0.0) + (if (it.insuranceRetentionReleased) it.insuranceReleasedAmount else 0.0) }
    val pendingAr = approved.sumOf { it.balanceDue() }
    val heldPerf = approved.sumOf { if (it.performanceRetentionReleased) 0.0 else it.performanceRetention }
    val heldIns = approved.sumOf { if (it.insuranceRetentionReleased) 0.0 else it.insuranceRetention }

    val subCosts = subcontractStatements.sumOf { it.grossAmount }
    val purCosts = purchases.filter { it.contractId == contract.id }.sumOf { it.amount }
    val payrollCosts = payrollRuns
        .filter { it.statusEnum() == PayrollStatus.FINALIZED }
        .flatMap { it.slips }
        .filter { it.contractId == contract.id }
        .sumOf { it.grossPay + it.employerInsurance - it.settledCommissionPay }

    val contractCases = linkedCases.filter { it.contractId == contract.id }
    val contractCourses = linkedCourses.filter { it.contractId == contract.id }
    val casesCosts = contractCases.sumOf { it.commissionAmount.coerceAtLeast(0.0) + it.effectiveFieldExpenses() }
    val coursesCosts = contractCourses.sumOf { it.totalExpenses().coerceAtLeast(0.0) }
    val linkedOpRefs = buildSet {
        contractCases.forEach { if (it.caseNo.isNotBlank()) add(it.caseNo) }
        contractCourses.forEach { if (it.courseCode.isNotBlank()) add(it.courseCode) }
    }

    // Direct manual contracting expenses logged in JournalEntry with contractId == contract.id (excluding 5150 subcontracts, 5110/5120 payroll, purchases, and linked case/course auto-journals)
    val directManualExp = journals
        .filter { !it.voided && it.contractId == contract.id && it.refNo !in linkedOpRefs }
        .sumOf { j ->
            j.lines.filter { l ->
                l.accountCode.startsWith("5") &&
                    l.accountCode !in setOf("5110", "5120", "5150", "5350") &&
                    !j.refNo.startsWith("PUR-")
            }.sumOf { it.debit - it.credit }
        } + approved.sumOf { it.penaltyDeduction }

    val totalCosts = (subCosts + purCosts + payrollCosts + directManualExp + casesCosts + coursesCosts).coerceAtLeast(0.0)
    val contractTotal = contract.effectiveTotalAmount()
    val finPct = if (contractTotal > 0.0) ((rev / contractTotal) * 100.0).coerceIn(0.0, 200.0) else 0.0

    return ContractPnlSummary(
        contractTotalAmount = contractTotal,
        cumulativeApprovedGross = rev,
        cumulativeApprovedVat = vat,
        cumulativeNetPayable = netPay,
        totalCashCollected = collected,
        pendingClientReceivable = pendingAr,
        heldPerformanceRetention = heldPerf,
        heldInsuranceRetention = heldIns,
        subcontractCosts = subCosts,
        linkedPurchaseCosts = purCosts,
        allocatedPayrollCosts = payrollCosts,
        directContractExpenses = directManualExp,
        totalCosts = totalCosts,
        netProfit = rev - totalCosts,
        financialProgressPercent = finPct,
        linkedCasesCosts = casesCosts,
        linkedCoursesCosts = coursesCosts
    )
}

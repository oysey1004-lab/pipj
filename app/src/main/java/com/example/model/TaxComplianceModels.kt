package com.example.model

import androidx.annotation.Keep
import com.example.data.AccountNature
import com.example.data.DefaultTemplates
import com.example.util.ShamsiCalendar
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.round

// ==================== FISCAL YEAR CONFIGURATION ====================

data class TaxBracket(
    val fromMonthlyRial: Double = 0.0,
    val toMonthlyRial: Double = 0.0, // 0 or <=0 means infinity
    val rate: Double = 0.0
)

data class FiscalYearConfig(
    val fiscalYear: Int = 1405,
    val vatPercent: Double = 10.0,
    val ssoMinDailyWageRial: Double = 3_463_656.0,
    val ssoMaxWageMultiplier: Double = 7.0,
    val ssoEmployeeRate: Double = 0.07,
    val ssoEmployerRate: Double = 0.20,
    val ssoUnemploymentRate: Double = 0.03,
    val monthlySalaryTaxExemptRial: Double = 144_000_000.0,
    val eidiTaxExemptRial: Double = 144_000_000.0,
    val corporateTaxRate: Double = 0.25,
    val withholdingTax104Rate: Double = 0.03,
    val ssoWorkshopCode: String = "",
    val ssoBranchCode: String = "",
    val moadianMemoryId: String = "",
    val salaryTaxBrackets: List<TaxBracket> = defaultBrackets()
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("fiscalYear", fiscalYear)
        obj.put("vatPercent", vatPercent)
        obj.put("ssoMinDailyWageRial", ssoMinDailyWageRial)
        obj.put("ssoMaxWageMultiplier", ssoMaxWageMultiplier)
        obj.put("ssoEmployeeRate", ssoEmployeeRate)
        obj.put("ssoEmployerRate", ssoEmployerRate)
        obj.put("ssoUnemploymentRate", ssoUnemploymentRate)
        obj.put("monthlySalaryTaxExemptRial", monthlySalaryTaxExemptRial)
        obj.put("eidiTaxExemptRial", eidiTaxExemptRial)
        obj.put("corporateTaxRate", corporateTaxRate)
        obj.put("withholdingTax104Rate", withholdingTax104Rate)
        obj.put("ssoWorkshopCode", ssoWorkshopCode)
        obj.put("ssoBranchCode", ssoBranchCode)
        obj.put("moadianMemoryId", moadianMemoryId)
        val arr = JSONArray()
        salaryTaxBrackets.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("fromMonthlyRial", b.fromMonthlyRial)
                    put("toMonthlyRial", b.toMonthlyRial)
                    put("rate", b.rate)
                }
            )
        }
        obj.put("salaryTaxBrackets", arr)
        return obj.toString()
    }

    companion object {
        fun defaultBrackets(): List<TaxBracket> = listOf(
            TaxBracket(144_000_000.0, 198_000_000.0, 0.10),
            TaxBracket(198_000_000.0, 320_000_000.0, 0.15),
            TaxBracket(320_000_000.0, 440_000_000.0, 0.20),
            TaxBracket(440_000_000.0, 0.0, 0.30)
        )

        fun default(): FiscalYearConfig = FiscalYearConfig()

        fun fromJson(raw: String?): FiscalYearConfig {
            if (raw.isNullOrBlank()) return default()
            return runCatching {
                val obj = JSONObject(raw)
                val bracketsArr = obj.optJSONArray("salaryTaxBrackets")
                val parsedBrackets = if (bracketsArr != null && bracketsArr.length() > 0) {
                    (0 until bracketsArr.length()).mapNotNull { i ->
                        val bo = bracketsArr.optJSONObject(i) ?: return@mapNotNull null
                        TaxBracket(
                            fromMonthlyRial = bo.optDouble("fromMonthlyRial", 0.0),
                            toMonthlyRial = bo.optDouble("toMonthlyRial", 0.0),
                            rate = bo.optDouble("rate", 0.0)
                        )
                    }.ifEmpty { defaultBrackets() }
                } else {
                    defaultBrackets()
                }
                FiscalYearConfig(
                    fiscalYear = obj.optInt("fiscalYear", 1405),
                    vatPercent = obj.optDouble("vatPercent", 10.0),
                    ssoMinDailyWageRial = obj.optDouble("ssoMinDailyWageRial", 3_463_656.0),
                    ssoMaxWageMultiplier = obj.optDouble("ssoMaxWageMultiplier", 7.0),
                    ssoEmployeeRate = obj.optDouble("ssoEmployeeRate", 0.07),
                    ssoEmployerRate = obj.optDouble("ssoEmployerRate", 0.20),
                    ssoUnemploymentRate = obj.optDouble("ssoUnemploymentRate", 0.03),
                    monthlySalaryTaxExemptRial = obj.optDouble("monthlySalaryTaxExemptRial", 144_000_000.0),
                    eidiTaxExemptRial = obj.optDouble("eidiTaxExemptRial", 144_000_000.0),
                    corporateTaxRate = obj.optDouble("corporateTaxRate", 0.25),
                    withholdingTax104Rate = obj.optDouble("withholdingTax104Rate", 0.03),
                    ssoWorkshopCode = obj.optString("ssoWorkshopCode", ""),
                    ssoBranchCode = obj.optString("ssoBranchCode", ""),
                    moadianMemoryId = obj.optString("moadianMemoryId", ""),
                    salaryTaxBrackets = parsedBrackets
                )
            }.getOrElse { default() }
        }
    }
}

// ==================== TOP-LEVEL FINANCE COMPLIANCE ENTITIES ====================

@Keep
@IgnoreExtraProperties
data class BankAccount(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val accountCode: String = "1101", // 1101..1109 mapped in ledger
    val bankName: String = "",
    val branchName: String = "",
    val branchCode: String = "",
    val accountNumber: String = "",
    val sheba: String = "",
    val cardNumber: String = "",
    val openingBalance: Double = 0.0,
    val posTerminal: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(): String = buildString {
        append(bankName.ifBlank { "حساب بانکی" })
        if (accountCode.isNotBlank()) append(" ($accountCode)")
        if (accountNumber.isNotBlank()) append(" • $accountNumber")
    }
}

@Keep
@IgnoreExtraProperties
data class StaffLoan(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val grantDateShamsi: String = "",
    val principalAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val installmentCount: Int = 12,
    val paidInstallments: Int = 0,
    val monthlyInstallment: Double = 0.0,
    val startPeriodLabel: String = "",
    val bankAccountId: String = "",
    val status: String = "ACTIVE", // ACTIVE | SETTLED
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun settled(): Boolean = status.equals("SETTLED", ignoreCase = true) || remainingAmount <= 0.5
    fun nextInstallmentAmount(): Double = minOf(monthlyInstallment, remainingAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class FixedAsset(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val financeUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val assetTag: String = "",
    val name: String = "",
    val categoryCode: String = "1700",
    val purchaseDateShamsi: String = "",
    val purchaseCost: Double = 0.0,
    val salvageValue: Double = 0.0,
    val usefulLifeYears: Int = 5,
    val depreciationMethod: String = "STRAIGHT_LINE", // STRAIGHT_LINE | DECLINING_BALANCE
    val annualRatePercent: Double = 20.0,
    val accumulatedDepreciation: Double = 0.0,
    val lastDepreciationYear: Int = 0,
    val costCenter: String = CostCenter.GENERAL.name,
    val disposed: Boolean = false,
    val disposedDateShamsi: String = "",
    val disposalProceeds: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun netBookValue(): Double = (purchaseCost - accumulatedDepreciation).coerceAtLeast(0.0)
}

// ==================== LABOR LAW HELPERS (EIDI, SANAVAT, DEPRECIATION) ====================

fun computeEidiAmount(
    baseSalaryMonthlyRial: Double,
    workedMonths: Double,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): Double {
    val safeBase = baseSalaryMonthlyRial.coerceAtLeast(0.0)
    val safeMonths = workedMonths.coerceIn(0.0, 12.0)
    if (safeBase <= 0.0 || safeMonths <= 0.0) return 0.0
    val twoMonthsWage = safeBase * 2.0 * (safeMonths / 12.0)
    val threeTimesMinCap = fiscalConfig.ssoMinDailyWageRial * 30.0 * 3.0 * (safeMonths / 12.0)
    return round(minOf(twoMonthsWage, threeTimesMinCap))
}

fun computeEidiTax(
    eidiAmount: Double,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): Double {
    val excess = (eidiAmount - fiscalConfig.eidiTaxExemptRial).coerceAtLeast(0.0)
    return round(excess * 0.10)
}

fun computeSanavatAmount(
    baseSalaryMonthlyRial: Double,
    workedMonths: Double
): Double {
    val safeBase = baseSalaryMonthlyRial.coerceAtLeast(0.0)
    val safeMonths = workedMonths.coerceAtLeast(0.0)
    return round(safeBase * (safeMonths / 12.0))
}

fun computeAssetAnnualDepreciation(asset: FixedAsset, targetYear: Int): Double {
    if (asset.disposed || asset.purchaseCost <= 0.0) return 0.0
    if (asset.lastDepreciationYear >= targetYear) return 0.0
    val purchYear = ShamsiCalendar.toLatinDigits(asset.purchaseDateShamsi).take(4).toIntOrNull() ?: targetYear
    if (targetYear < purchYear) return 0.0
    val maxDepreciable = (asset.purchaseCost - asset.salvageValue).coerceAtLeast(0.0)
    val remaining = (maxDepreciable - asset.accumulatedDepreciation).coerceAtLeast(0.0)
    if (remaining <= 0.0) return 0.0

    val fullYearDep = if (asset.depreciationMethod.equals("DECLINING_BALANCE", ignoreCase = true)) {
        val nbv = (asset.purchaseCost - asset.accumulatedDepreciation).coerceAtLeast(0.0)
        round(nbv * (asset.annualRatePercent.coerceIn(0.0, 100.0) / 100.0))
    } else {
        val life = asset.usefulLifeYears.coerceAtLeast(1)
        round(maxDepreciable / life.toDouble())
    }
    val factor = if (purchYear == targetYear) {
        val purchMonth = ShamsiCalendar.toLatinDigits(asset.purchaseDateShamsi).split("/").getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: 1
        ((13 - purchMonth).coerceIn(1, 12)) / 12.0
    } else 1.0
    return minOf(remaining, round(fullYearDep * factor)).coerceAtLeast(0.0)
}

fun buildDepreciationJournalLines(assets: List<FixedAsset>, targetYear: Int): List<JournalLine> {
    val totalDep = assets.sumOf { computeAssetAnnualDepreciation(it, targetYear) }
    if (totalDep <= 0.0) return emptyList()
    return listOf(
        JournalLine("5700", debit = totalDep, description = "هزینه استهلاک دارایی‌های ثابت سال $targetYear"),
        JournalLine("1790", credit = totalDep, description = "استهلاک انباشته دارایی‌های ثابت سال $targetYear")
    )
}

fun buildStaffLoanGrantJournalLines(loan: StaffLoan, bankAccountCode: String = "1101"): List<JournalLine> {
    val amt = loan.principalAmount.coerceAtLeast(0.0)
    if (amt <= 0.0) return emptyList()
    return listOf(
        JournalLine(
            accountCode = "1600",
            debit = amt,
            description = "پرداخت وام پرسنلی به ${loan.staffName}",
            tafziliId = loan.staffId,
            tafziliType = if (loan.staffId.isNotBlank()) "STAFF" else "",
            tafziliName = loan.staffName
        ),
        JournalLine(bankAccountCode.ifBlank { "1101" }, credit = amt, description = "واریز وام پرسنلی ${loan.staffName}")
    )
}

// ==================== MOADIAN (سامانه مؤدیان) INTERMEDIARY EXPORT MODELS ====================

data class MoadianInvoiceRow(
    val sourceKind: String, // CASE | COURSE | CONTRACT
    val sourceId: String,
    val invoiceNo: String,
    val dateShamsi: String,
    val invoiceType: Int, // 1: Type 1 (Legal/Official), 2: Type 2 (B2C)
    val invoicePattern: Int, // 1: Sales, 7: Contracting/Services
    val subject: Int, // 1: Main, 2: Correction, 3: Cancel, 4: Return
    val settlementMethod: Int, // 1: Cash, 2: Credit, 3: Mixed
    val taxId: String,
    val refTaxId: String,
    val buyerName: String,
    val buyerPersonType: String, // LEGAL | NATURAL
    val buyerNationalId: String,
    val buyerEconomicCode: String,
    val buyerPostalCode: String,
    val itemCode: String,
    val itemDescription: String,
    val qty: Double,
    val unit: String,
    val unitPrice: Double,
    val discount: Double,
    val netAmount: Double,
    val vatRate: Double,
    val vatAmount: Double,
    val totalAmount: Double,
    val warnings: List<String> = emptyList()
)

fun shamsiQuarter(dateShamsi: String): Int {
    val clean = ShamsiCalendar.toLatinDigits(dateShamsi).trim()
    val month = clean.split("/").getOrNull(1)?.toIntOrNull() ?: return 1
    return when {
        month <= 3 -> 1
        month <= 6 -> 2
        month <= 9 -> 3
        else -> 4
    }
}

fun shamsiYearOf(dateShamsi: String): Int? =
    ShamsiCalendar.toLatinDigits(dateShamsi).trim().take(4).toIntOrNull()

fun buildMoadianInvoiceRows(
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    contracts: List<ContractProject>,
    statementsByContract: Map<String, List<ProgressStatement>>,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default(),
    yearFilter: Int? = null,
    quarterFilter: Int? = null
): List<MoadianInvoiceRow> {
    val clientById = clients.associateBy { it.id }
    val serviceByCode = services.associateBy { it.code }
    val rows = mutableListOf<MoadianInvoiceRow>()

    fun matchesDate(dateStr: String): Boolean {
        if (yearFilter == null && quarterFilter == null) return true
        val y = shamsiYearOf(dateStr) ?: return false
        if (yearFilter != null && y != yearFilter) return false
        if (quarterFilter != null && shamsiQuarter(dateStr) != quarterFilter) return false
        return true
    }

    fun buyerWarnings(invType: Int, nid: String, eco: String, post: String, serviceId: String): List<String> {
        val w = mutableListOf<String>()
        if (serviceId.isBlank()) w += "شناسه خدمت ۱۳ رقمی سامانه مؤدیان خالی است"
        if (invType == 1) {
            if (nid.isBlank()) w += "شناسه/کد ملی خریدار ثبت نشده است"
            if (eco.isBlank()) w += "کد اقتصادی خریدار ثبت نشده است"
            if (post.isBlank()) w += "کد پستی خریدار ثبت نشده است"
        }
        return w
    }

    // 1. Inspection Cases (stage >= 1 = Official Invoice)
    cases.filter { it.stage >= 1 }.forEach { c ->
        val dateStr = c.invoiceDateShamsi.ifBlank { c.dateShamsi }
        if (!matchesDate(dateStr)) return@forEach
        val client = clientById[c.clientId]
        val svc = serviceByCode[c.serviceCode]
        val nid = ShamsiCalendar.toLatinDigits(client?.nid.orEmpty())
        val eco = ShamsiCalendar.toLatinDigits(client?.eco.orEmpty())
        val post = ShamsiCalendar.toLatinDigits(client?.post.orEmpty())
        val items = c.lineItems.ifEmpty {
            listOf(LineItem(description = c.serviceName.ifBlank { "خدمات بازرسی فنی" }, qty = 1.0, unitPrice = c.netAmount, vatApplicable = c.vatAmount > 0.0))
        }
        val totalGross = items.sumOf { it.lineTotal() }
        val discountFactor = if (totalGross > 0.0) (c.discount / totalGross).coerceIn(0.0, 1.0) else 0.0
        val vatPct = if (c.netAmount > 0.0 && c.vatAmount > 0.0) round((c.vatAmount / c.netAmount) * 100.0) else fiscalConfig.vatPercent
        items.forEachIndexed { idx, li ->
            val lineGross = li.lineTotal()
            val lineDisc = round(lineGross * discountFactor)
            val lineNet = (lineGross - lineDisc).coerceAtLeast(0.0)
            val lineVat = if (li.vatApplicable && c.vatAmount > 0.0) round(lineNet * vatPct / 100.0) else 0.0
            val sid = li.moadianServiceId.ifBlank { svc?.moadianServiceId.orEmpty() }
            rows += MoadianInvoiceRow(
                sourceKind = "CASE",
                sourceId = c.id,
                invoiceNo = c.caseNo,
                dateShamsi = dateStr,
                invoiceType = c.moadianInvoiceType.coerceIn(1, 2),
                invoicePattern = 1,
                subject = c.moadianSubject.coerceIn(1, 4),
                settlementMethod = c.moadianSettlement.coerceIn(1, 3),
                taxId = c.moadianTaxId,
                refTaxId = c.moadianRefTaxId,
                buyerName = c.clientName,
                buyerPersonType = client?.personType ?: "LEGAL",
                buyerNationalId = nid,
                buyerEconomicCode = eco,
                buyerPostalCode = post,
                itemCode = sid,
                itemDescription = li.description.ifBlank { c.serviceName },
                qty = li.qty,
                unit = li.unit,
                unitPrice = li.unitPrice,
                discount = lineDisc,
                netAmount = lineNet,
                vatRate = if (lineVat > 0.0) vatPct else 0.0,
                vatAmount = lineVat,
                totalAmount = lineNet + lineVat,
                warnings = if (idx == 0) buyerWarnings(c.moadianInvoiceType, nid, eco, post, sid) else if (sid.isBlank()) listOf("شناسه خدمت خالی است") else emptyList()
            )
        }
    }

    // 2. Training Courses (Finalized Party Invoices)
    val trainingSvc = serviceByCode["training"]
    courses.forEach { crs ->
        crs.allInvoices().filter { it.invoiceStage >= 1 && it.totalAmount() > 0.0 }.forEach { inv ->
            val dateStr = inv.invoiceDateShamsi.ifBlank { crs.periodShamsi }
            if (!matchesDate(dateStr)) return@forEach
            val client = if (inv.clientId.isNotBlank()) clientById[inv.clientId] else null
            val nid = ShamsiCalendar.toLatinDigits(client?.nid?.ifBlank { inv.nationalId } ?: inv.nationalId)
            val eco = ShamsiCalendar.toLatinDigits(client?.eco.orEmpty())
            val post = ShamsiCalendar.toLatinDigits(client?.post.orEmpty())
            val isNatural = inv.partyType == "ATTENDEE" || client?.personType == "NATURAL"
            val effType = if (isNatural && eco.isBlank()) 2 else inv.moadianInvoiceType.coerceIn(1, 2)
            val items = inv.lineItems.ifEmpty {
                listOf(LineItem(description = "دوره آموزشی ${crs.title}", qty = 1.0, unitPrice = inv.netAmount, vatApplicable = inv.vatAmount > 0.0))
            }
            val totalGross = items.sumOf { it.lineTotal() }
            val discountFactor = if (totalGross > 0.0) (inv.discount / totalGross).coerceIn(0.0, 1.0) else 0.0
            val vatPct = if (inv.netAmount > 0.0 && inv.vatAmount > 0.0) round((inv.vatAmount / inv.netAmount) * 100.0) else fiscalConfig.vatPercent
            items.forEachIndexed { idx, li ->
                val lineGross = li.lineTotal()
                val lineDisc = round(lineGross * discountFactor)
                val lineNet = (lineGross - lineDisc).coerceAtLeast(0.0)
                val lineVat = if (li.vatApplicable && inv.vatAmount > 0.0) round(lineNet * vatPct / 100.0) else 0.0
                val sid = li.moadianServiceId.ifBlank { trainingSvc?.moadianServiceId.orEmpty() }
                rows += MoadianInvoiceRow(
                    sourceKind = "COURSE",
                    sourceId = "${crs.id}:${inv.id}",
                    invoiceNo = inv.invoiceNo.ifBlank { "${crs.courseCode}-${inv.id}" },
                    dateShamsi = dateStr,
                    invoiceType = effType,
                    invoicePattern = 1,
                    subject = inv.moadianSubject.coerceIn(1, 4),
                    settlementMethod = inv.moadianSettlement.coerceIn(1, 3),
                    taxId = inv.moadianTaxId,
                    refTaxId = inv.moadianRefTaxId,
                    buyerName = inv.partyName,
                    buyerPersonType = if (isNatural) "NATURAL" else "LEGAL",
                    buyerNationalId = nid,
                    buyerEconomicCode = eco,
                    buyerPostalCode = post,
                    itemCode = sid,
                    itemDescription = li.description.ifBlank { crs.title },
                    qty = li.qty,
                    unit = li.unit,
                    unitPrice = li.unitPrice,
                    discount = lineDisc,
                    netAmount = lineNet,
                    vatRate = if (lineVat > 0.0) vatPct else 0.0,
                    vatAmount = lineVat,
                    totalAmount = lineNet + lineVat,
                    warnings = if (idx == 0) buyerWarnings(effType, nid, eco, post, sid) else emptyList()
                )
            }
        }
    }

    // 3. Contracting Approved Progress Statements (Pattern 7 - پیمانکاری)
    val contractById = contracts.associateBy { it.id }
    statementsByContract.values.flatten().filter { it.statusEnum() == StatementStatus.APPROVED }.forEach { st ->
        val dateStr = st.approvedDateShamsi.ifBlank { st.statementDateShamsi }
        if (!matchesDate(dateStr)) return@forEach
        val contract = contractById[st.contractId]
        val client = clientById[st.clientId.ifBlank { contract?.clientId.orEmpty() }]
        val nid = ShamsiCalendar.toLatinDigits(client?.nid.orEmpty())
        val eco = ShamsiCalendar.toLatinDigits(client?.eco.orEmpty())
        val post = ShamsiCalendar.toLatinDigits(client?.post.orEmpty())
        val net = st.grossWithAdjustment()
        val vat = st.vatAmount
        val vatPct = if (net > 0.0 && vat > 0.0) round((vat / net) * 100.0) else 0.0
        rows += MoadianInvoiceRow(
            sourceKind = "CONTRACT",
            sourceId = st.id,
            invoiceNo = st.statementCode.ifBlank { "PS-${st.statementNo}" },
            dateShamsi = dateStr,
            invoiceType = 1,
            invoicePattern = 7, // الگوی پیمانکاری
            subject = 1,
            settlementMethod = 2,
            taxId = "",
            refTaxId = "",
            buyerName = st.clientName.ifBlank { contract?.clientName.orEmpty() },
            buyerPersonType = client?.personType ?: "LEGAL",
            buyerNationalId = nid,
            buyerEconomicCode = eco,
            buyerPostalCode = post,
            itemCode = contract?.contractCode.orEmpty(),
            itemDescription = "صورت‌وضعیت کارکرد #${st.statementNo} پیمان ${st.contractTitle.ifBlank { st.contractCode }}",
            qty = 1.0,
            unit = "صورت‌وضعیت",
            unitPrice = net,
            discount = 0.0,
            netAmount = net,
            vatRate = vatPct,
            vatAmount = vat,
            totalAmount = net + vat,
            warnings = buyerWarnings(1, nid, eco, post, contract?.contractCode.orEmpty())
        )
    }
    return rows.sortedByDescending { it.dateShamsi }
}

// ==================== QUARTERLY 169 & VAT SUMMARY ====================

data class Quarterly169Row(
    val side: String, // SALE | PURCHASE | CONTRACTING
    val docNo: String,
    val dateShamsi: String,
    val partyName: String,
    val personType: String,
    val nationalId: String,
    val economicCode: String,
    val postalCode: String,
    val netAmount: Double,
    val vatAmount: Double,
    val withholdingTax: Double,
    val officialInvoice: Boolean,
    val vatCreditEligible: Boolean
)

data class Quarterly169Summary(
    val year: Int,
    val quarter: Int,
    val salesRows: List<Quarterly169Row>,
    val purchaseRows: List<Quarterly169Row>,
    val totalSalesNet: Double,
    val totalSalesVat: Double,
    val totalPurchasesNet: Double,
    val totalInputVatCredit: Double,
    val netVatPayable: Double,
    val totalWithholdingAsset1450: Double,
    val totalWithholdingPayable2320: Double
)

fun buildQuarterly169Summary(
    year: Int,
    quarter: Int,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    contracts: List<ContractProject>,
    statementsByContract: Map<String, List<ProgressStatement>>,
    purchases: List<PurchaseInvoice>,
    clients: List<Client>,
    suppliers: List<Supplier>
): Quarterly169Summary {
    val clientById = clients.associateBy { it.id }
    val supplierById = suppliers.associateBy { it.id }
    val contractById = contracts.associateBy { it.id }

    fun inPeriod(d: String): Boolean = shamsiYearOf(d) == year && shamsiQuarter(d) == quarter

    val salesRows = mutableListOf<Quarterly169Row>()
    var totalWithholdingAsset = 0.0

    cases.filter { it.stage >= 1 && inPeriod(it.invoiceDateShamsi.ifBlank { it.dateShamsi }) }.forEach { c ->
        val cli = clientById[c.clientId]
        salesRows += Quarterly169Row(
            side = "SALE",
            docNo = c.caseNo,
            dateShamsi = c.invoiceDateShamsi.ifBlank { c.dateShamsi },
            partyName = c.clientName,
            personType = cli?.personType ?: "LEGAL",
            nationalId = cli?.nid.orEmpty(),
            economicCode = cli?.eco.orEmpty(),
            postalCode = cli?.post.orEmpty(),
            netAmount = c.netAmount,
            vatAmount = c.vatAmount,
            withholdingTax = 0.0,
            officialInvoice = true,
            vatCreditEligible = false
        )
    }

    courses.forEach { crs ->
        crs.allInvoices().filter { it.invoiceStage >= 1 && it.totalAmount() > 0.0 }.forEach { inv ->
            val d = inv.invoiceDateShamsi.ifBlank { crs.periodShamsi }
            if (!inPeriod(d)) return@forEach
            val cli = if (inv.clientId.isNotBlank()) clientById[inv.clientId] else null
            salesRows += Quarterly169Row(
                side = "SALE",
                docNo = inv.invoiceNo.ifBlank { crs.courseCode },
                dateShamsi = d,
                partyName = inv.partyName,
                personType = cli?.personType ?: if (inv.partyType == "ATTENDEE") "NATURAL" else "LEGAL",
                nationalId = cli?.nid?.ifBlank { inv.nationalId } ?: inv.nationalId,
                economicCode = cli?.eco.orEmpty(),
                postalCode = cli?.post.orEmpty(),
                netAmount = inv.netAmount,
                vatAmount = inv.vatAmount,
                withholdingTax = 0.0,
                officialInvoice = true,
                vatCreditEligible = false
            )
        }
    }

    statementsByContract.values.flatten().filter { it.statusEnum() == StatementStatus.APPROVED }.forEach { st ->
        val d = st.approvedDateShamsi.ifBlank { st.statementDateShamsi }
        if (!inPeriod(d)) return@forEach
        val cnt = contractById[st.contractId]
        val cli = clientById[st.clientId.ifBlank { cnt?.clientId.orEmpty() }]
        totalWithholdingAsset += st.taxDeduction
        salesRows += Quarterly169Row(
            side = "CONTRACTING",
            docNo = st.statementCode.ifBlank { "PS-${st.statementNo}" },
            dateShamsi = d,
            partyName = st.clientName.ifBlank { cnt?.clientName.orEmpty() },
            personType = cli?.personType ?: "LEGAL",
            nationalId = cli?.nid.orEmpty(),
            economicCode = cli?.eco.orEmpty(),
            postalCode = cli?.post.orEmpty(),
            netAmount = st.grossWithAdjustment(),
            vatAmount = st.vatAmount,
            withholdingTax = st.taxDeduction,
            officialInvoice = true,
            vatCreditEligible = false
        )
    }

    val purchaseRows = purchases.filter { inPeriod(it.dateShamsi) }.map { p ->
        val sup = supplierById[p.supplierId]
        Quarterly169Row(
            side = "PURCHASE",
            docNo = p.invoiceNo.ifBlank { p.id },
            dateShamsi = p.dateShamsi,
            partyName = p.supplierName.ifBlank { sup?.name.orEmpty() },
            personType = sup?.personType ?: "LEGAL",
            nationalId = sup?.nid.orEmpty(),
            economicCode = sup?.eco.orEmpty(),
            postalCode = sup?.post.orEmpty(),
            netAmount = p.amount,
            vatAmount = p.vatAmount,
            withholdingTax = p.withholdingTaxAmount,
            officialInvoice = p.officialInvoice,
            vatCreditEligible = p.vatCreditEligible && p.officialInvoice
        )
    }

    val totalSalesNet = salesRows.sumOf { it.netAmount }
    val totalSalesVat = salesRows.sumOf { it.vatAmount }
    val totalPurchasesNet = purchaseRows.sumOf { it.netAmount }
    val totalInputVatCredit = purchaseRows.filter { it.vatCreditEligible }.sumOf { it.vatAmount }
    val totalWithholdingPayable = purchaseRows.sumOf { it.withholdingTax }

    return Quarterly169Summary(
        year = year,
        quarter = quarter,
        salesRows = salesRows,
        purchaseRows = purchaseRows,
        totalSalesNet = totalSalesNet,
        totalSalesVat = totalSalesVat,
        totalPurchasesNet = totalPurchasesNet,
        totalInputVatCredit = totalInputVatCredit,
        netVatPayable = totalSalesVat - totalInputVatCredit,
        totalWithholdingAsset1450 = totalWithholdingAsset,
        totalWithholdingPayable2320 = totalWithholdingPayable
    )
}

// ==================== TAMIN (SSO) & SALARY TAX EXPORTS ====================

data class SsoMonthlyRow(
    val workshopCode: String,
    val contractRow: String,
    val year: Int,
    val month: Int,
    val personnelCode: String,
    val insuranceNo: String,
    val fullName: String,
    val fatherName: String,
    val nationalId: String,
    val birthCertNo: String,
    val issuanceCity: String,
    val birthDateShamsi: String,
    val hireDateShamsi: String,
    val endDateShamsi: String,
    val gender: String,
    val nationality: String,
    val jobCode: String,
    val jobTitle: String,
    val workedDays: Int,
    val dailyWage: Double,
    val monthlySalary: Double,
    val benefitsInsurable: Double,
    val totalInsurableWage: Double,
    val employeeShare7: Double,
    val employerShare20: Double,
    val unemploymentShare3: Double,
    val totalShare30: Double
)

fun buildSsoMonthlyRows(
    run: PayrollRun,
    staffList: List<StaffMember>,
    contracts: List<ContractProject>,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): List<SsoMonthlyRow> {
    val staffById = staffList.associateBy { it.id }
    val contractById = contracts.associateBy { it.id }
    return run.slips.filter { it.insured && it.workedDays > 0 }.map { s ->
        val st = staffById[s.staffId]
        val cnt = contractById[s.contractId.ifBlank { run.defaultContractId }]
        val workshop = cnt?.ssoWorkshopCode?.ifBlank { fiscalConfig.ssoWorkshopCode } ?: fiscalConfig.ssoWorkshopCode
        val rowCode = cnt?.ssoContractRowCode.orEmpty()
        val daily = if (s.workedDays > 0) round(s.baseSalary / s.workedDays.toDouble()) else 0.0
        val benefits = s.housingAllowance + s.foodAllowance + s.maritalAllowance + s.overtimePay
        val eBase = if (s.employerBaseIns > 0.0) s.employerBaseIns else round(s.insurableWage * fiscalConfig.ssoEmployerRate)
        val eUnemp = if (s.employerUnempIns > 0.0) s.employerUnempIns else round(s.insurableWage * fiscalConfig.ssoUnemploymentRate)
        SsoMonthlyRow(
            workshopCode = workshop,
            contractRow = rowCode,
            year = run.yearShamsi,
            month = run.monthShamsi,
            personnelCode = s.personnelCode.ifBlank { st?.personnelCode.orEmpty() },
            insuranceNo = st?.insuranceNo.orEmpty(),
            fullName = s.staffName,
            fatherName = st?.fatherName.orEmpty(),
            nationalId = st?.nid.orEmpty(),
            birthCertNo = st?.birthCertNo.orEmpty(),
            issuanceCity = st?.issuanceCity.orEmpty(),
            birthDateShamsi = st?.birthDateShamsi.orEmpty(),
            hireDateShamsi = st?.hireDateShamsi.orEmpty(),
            endDateShamsi = st?.endDateShamsi.orEmpty(),
            gender = if (st?.gender.equals("FEMALE", true)) "زن" else "مرد",
            nationality = st?.nationality?.ifBlank { "ایرانی" } ?: "ایرانی",
            jobCode = st?.ssoJobCode.orEmpty(),
            jobTitle = st?.ssoJobTitle.orEmpty(),
            workedDays = s.workedDays,
            dailyWage = daily,
            monthlySalary = s.baseSalary,
            benefitsInsurable = benefits,
            totalInsurableWage = s.insurableWage,
            employeeShare7 = s.employeeInsurance,
            employerShare20 = eBase,
            unemploymentShare3 = eUnemp,
            totalShare30 = s.employeeInsurance + eBase + eUnemp
        )
    }
}

data class SalaryTaxMonthlyRow(
    val year: Int,
    val month: Int,
    val nationalId: String,
    val fullName: String,
    val employmentType: String,
    val baseSalary: Double,
    val allowancesAndOvertime: Double,
    val sanavatExempt: Double,
    val eidiPay: Double,
    val eidiTax: Double,
    val taxableRegularSalary: Double,
    val regularSalaryTax: Double,
    val totalTax: Double,
    val bankAccount: String,
    val netPayable: Double
)

fun buildSalaryTaxMonthlyRows(
    run: PayrollRun,
    staffList: List<StaffMember>
): List<SalaryTaxMonthlyRow> {
    val staffById = staffList.associateBy { it.id }
    return run.slips.map { s ->
        val st = staffById[s.staffId]
        val taxable = (s.grossPay - s.sanavatPay - s.eidiPay - s.settledCommissionPay - s.employeeInsurance).coerceAtLeast(0.0)
        val allowances = s.housingAllowance + s.foodAllowance + s.childAllowance + s.maritalAllowance + s.overtimePay + s.missionPay
        SalaryTaxMonthlyRow(
            year = run.yearShamsi,
            month = run.monthShamsi,
            nationalId = st?.nid.orEmpty(),
            fullName = s.staffName,
            employmentType = st?.employmentTypeEnum()?.labelFa ?: "قراردادی",
            baseSalary = s.baseSalary,
            allowancesAndOvertime = allowances,
            sanavatExempt = s.sanavatPay,
            eidiPay = s.eidiPay,
            eidiTax = s.eidiTax,
            taxableRegularSalary = taxable,
            regularSalaryTax = s.taxDeduction,
            totalTax = s.taxDeduction + s.eidiTax,
            bankAccount = s.bankAccount.ifBlank { st?.bankAccount.orEmpty() },
            netPayable = s.netPayable
        )
    }
}

// ==================== MULTI-COLUMN TRIAL BALANCE & PARTY SUB-LEDGERS ====================

data class MultiColumnTrialBalanceRow(
    val code: String,
    val name: String,
    val nature: AccountNature,
    val openingDebit: Double,
    val openingCredit: Double,
    val turnoverDebit: Double,
    val turnoverCredit: Double,
    val totalDebit: Double,
    val totalCredit: Double,
    val endingDebit: Double,
    val endingCredit: Double
)

fun computeMultiColumnTrialBalance(
    journals: List<JournalEntry>,
    fromDateShamsi: String = "",
    toDateShamsi: String = ""
): List<MultiColumnTrialBalanceRow> {
    val cleanFrom = ShamsiCalendar.toLatinDigits(fromDateShamsi).trim()
    val cleanTo = ShamsiCalendar.toLatinDigits(toDateShamsi).trim()

    val openD = mutableMapOf<String, Double>()
    val openC = mutableMapOf<String, Double>()
    val turnD = mutableMapOf<String, Double>()
    val turnC = mutableMapOf<String, Double>()

    for (j in journals) {
        if (j.voided) continue
        val jDate = ShamsiCalendar.toLatinDigits(j.dateShamsi).trim()
        if (cleanTo.isNotBlank() && jDate > cleanTo) continue
        val isOpening = cleanFrom.isNotBlank() && jDate < cleanFrom
        for (l in j.lines) {
            if (isOpening) {
                openD[l.accountCode] = (openD[l.accountCode] ?: 0.0) + l.debit
                openC[l.accountCode] = (openC[l.accountCode] ?: 0.0) + l.credit
            } else {
                turnD[l.accountCode] = (turnD[l.accountCode] ?: 0.0) + l.debit
                turnC[l.accountCode] = (turnC[l.accountCode] ?: 0.0) + l.credit
            }
        }
    }

    val allCodes = (DefaultTemplates.chartOfAccounts.map { it.code } + openD.keys + openC.keys + turnD.keys + turnC.keys)
        .distinct()
        .sorted()

    return allCodes.mapNotNull { code ->
        val oD = openD[code] ?: 0.0
        val oC = openC[code] ?: 0.0
        val tD = turnD[code] ?: 0.0
        val tC = turnC[code] ?: 0.0
        val totD = oD + tD
        val totC = oC + tC
        if (totD == 0.0 && totC == 0.0) return@mapNotNull null
        val diff = totD - totC
        MultiColumnTrialBalanceRow(
            code = code,
            name = DefaultTemplates.accountName(code),
            nature = DefaultTemplates.accountNature(code),
            openingDebit = oD,
            openingCredit = oC,
            turnoverDebit = tD,
            turnoverCredit = tC,
            totalDebit = totD,
            totalCredit = totC,
            endingDebit = if (diff > 0.0) diff else 0.0,
            endingCredit = if (diff < 0.0) -diff else 0.0
        )
    }
}

data class PartySubLedgerRow(
    val partyType: String, // CLIENT | SUPPLIER | STAFF
    val partyId: String,
    val partyName: String,
    val nationalOrEcoCode: String,
    val totalDebit: Double,
    val totalCredit: Double,
    val netBalance: Double, // Positive = بدهکار (دریافتنی از طرف حساب), Negative = بستانکار (پرداختنی به طرف حساب)
    val balanceLabelFa: String
)

fun computePartySubLedgers(
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    contracts: List<ContractProject>,
    statementsByContract: Map<String, List<ProgressStatement>>,
    clients: List<Client>,
    suppliers: List<Supplier>,
    purchases: List<PurchaseInvoice>,
    subcontractStatements: List<SubcontractStatement>,
    staff: List<StaffMember>,
    pettyCash: List<PettyCashTx>,
    payrollRuns: List<PayrollRun>,
    staffLoans: List<StaffLoan> = emptyList()
): List<PartySubLedgerRow> {
    val rows = mutableListOf<PartySubLedgerRow>()

    // 1. Clients (بدهکار = صورت‌حساب/صورت‌وضعیت, بستانکار = پرداختی کارفرما)
    clients.forEach { cli ->
        var debit = 0.0
        var credit = 0.0
        cases.filter { it.clientId == cli.id && it.stage >= 1 }.forEach { c ->
            debit += c.totalAmount()
            credit += c.paidAmount
        }
        courses.forEach { crs ->
            crs.allInvoices().filter { it.clientId == cli.id && it.invoiceStage >= 1 }.forEach { inv ->
                debit += inv.totalAmount()
                credit += inv.paidAmount
            }
        }
        val cntIds = contracts.filter { it.clientId == cli.id }.map { it.id }.toSet()
        statementsByContract.values.flatten()
            .filter { (it.clientId == cli.id || it.contractId in cntIds) && it.statusEnum() == StatementStatus.APPROVED }
            .forEach { st ->
                debit += st.netPayable
                credit += st.paidAmount
            }
        if (debit > 0.0 || credit > 0.0) {
            val bal = debit - credit
            rows += PartySubLedgerRow(
                partyType = "CLIENT",
                partyId = cli.id,
                partyName = cli.name,
                nationalOrEcoCode = cli.nid.ifBlank { cli.eco },
                totalDebit = debit,
                totalCredit = credit,
                netBalance = bal,
                balanceLabelFa = if (abs(bal) < 1.0) "تسویه" else if (bal > 0) "بدهکار (طلب ما)" else "بستانکار (پیش‌دریافت)"
            )
        }
    }

    // 2. Suppliers & Subcontractors (بستانکار = فاکتور خرید/صورت‌وضعیت پیمانکار جزء, بدهکار = پرداخت به آن‌ها)
    suppliers.forEach { sup ->
        var debit = 0.0
        var credit = 0.0
        purchases.filter { it.supplierId == sup.id }.forEach { p ->
            credit += p.totalAmount()
            debit += p.paidAmount
        }
        subcontractStatements.filter { it.supplierId == sup.id }.forEach { sbs ->
            credit += sbs.netPayable
            debit += sbs.paidAmount
        }
        if (debit > 0.0 || credit > 0.0) {
            val bal = debit - credit
            rows += PartySubLedgerRow(
                partyType = "SUPPLIER",
                partyId = sup.id,
                partyName = sup.name,
                nationalOrEcoCode = sup.nid.ifBlank { sup.eco },
                totalDebit = debit,
                totalCredit = credit,
                netBalance = bal,
                balanceLabelFa = if (abs(bal) < 1.0) "تسویه" else if (bal < 0) "بستانکار (بدهی ما)" else "بدهکار (پیش‌پرداخت)"
            )
        }
    }

    // 3. Staff (وام + تنخواه در مقابل کارمزد/حقوق پرداختنی)
    val finalizedRuns = payrollRuns.filter { it.statusEnum() == PayrollStatus.FINALIZED }
    staff.forEach { st ->
        val loanRemain = staffLoans.filter { it.staffId == st.id && !it.settled() }.sumOf { it.remainingAmount }
        val adv = pettyCash.filter { it.staffId == st.id && it.approved && it.typeEnum() == PettyCashType.ADVANCE }.sumOf { it.amount }
        val expSet = pettyCash.filter { it.staffId == st.id && it.approved && it.typeEnum() != PettyCashType.ADVANCE }.sumOf { it.amount }
        val pettyRemain = adv - expSet
        val earnedComm = cases.filter { it.expertId == st.id }.sumOf { it.commissionAmount } +
            courses.filter { it.instructorId == st.id }.sumOf { it.instructorFee }
        val settledInPayroll = finalizedRuns.flatMap { it.slips }.filter { it.staffId == st.id }.sumOf { it.settledCommissionPay }
        val unpaidComm = (earnedComm - settledInPayroll).coerceAtLeast(0.0)
        val debit = loanRemain + pettyRemain.coerceAtLeast(0.0)
        val credit = unpaidComm + (-pettyRemain).coerceAtLeast(0.0)
        if (debit > 0.0 || credit > 0.0) {
            val bal = debit - credit
            rows += PartySubLedgerRow(
                partyType = "STAFF",
                partyId = st.id,
                partyName = st.name,
                nationalOrEcoCode = st.nid.ifBlank { st.personnelCode },
                totalDebit = debit,
                totalCredit = credit,
                netBalance = bal,
                balanceLabelFa = if (abs(bal) < 1.0) "تسویه" else if (bal > 0) "بدهکار (وام/تنخواه)" else "بستانکار (بستانکاری کارمزد)"
            )
        }
    }

    return rows
}

// ==================== BANK CSV IMPORT & RECONCILIATION ====================

data class BankStatementCsvRow(
    val rowIndex: Int,
    val dateShamsi: String,
    val description: String,
    val refNo: String,
    val debit: Double,  // برداشت از بانک
    val credit: Double  // واریز به بانک
)

data class BankReconcileMatch(
    val bankRow: BankStatementCsvRow,
    val matchedJournalId: String = "",
    val matchedEntryNo: Int = 0,
    val matchedMemo: String = "",
    val status: String = "UNMATCHED" // MATCHED | UNMATCHED
)

fun parseBankStatementCsv(rawCsv: String): List<BankStatementCsvRow> {
    val lines = rawCsv.lines().map { it.trimStart('\uFEFF').trim() }.filter { it.isNotBlank() }
    if (lines.isEmpty()) return emptyList()
    val delim = if (lines.first().contains('\t')) '\t' else if (lines.first().contains(';')) ';' else ','

    val firstCells = lines.first().split(delim).map { it.trim().trim('"') }
    val hasHeader = firstCells.any { c ->
        c.contains("تاریخ") || c.contains("شرح") || c.contains("بدهکار") || c.contains("بستانکار") ||
            c.contains("واریز") || c.contains("برداشت") || c.lowercase().contains("date")
    }

    var dateCol = 0
    var descCol = 1
    var refCol = 2
    var debitCol = 3
    var creditCol = 4
    if (hasHeader) {
        firstCells.forEachIndexed { idx, hRaw ->
            val h = hRaw.lowercase()
            when {
                h.contains("تاریخ") || h.contains("date") -> dateCol = idx
                h.contains("شرح") || h.contains("desc") -> descCol = idx
                h.contains("ارجاع") || h.contains("پیگیری") || h.contains("سند") || h.contains("ref") -> refCol = idx
                h.contains("بدهکار") || h.contains("برداشت") || h.contains("debit") -> debitCol = idx
                h.contains("بستانکار") || h.contains("واریز") || h.contains("credit") -> creditCol = idx
            }
        }
    }

    val startIdx = if (hasHeader) 1 else 0
    return lines.drop(startIdx).mapIndexedNotNull { idx, line ->
        val cols = line.split(delim).map { it.trim().trim('"') }
        val dAmt = ShamsiCalendar.parseAmount(cols.getOrNull(debitCol).orEmpty())
        val cAmt = ShamsiCalendar.parseAmount(cols.getOrNull(creditCol).orEmpty())
        if (dAmt <= 0.0 && cAmt <= 0.0) return@mapIndexedNotNull null
        BankStatementCsvRow(
            rowIndex = idx + 1,
            dateShamsi = ShamsiCalendar.toLatinDigits(cols.getOrNull(dateCol).orEmpty()),
            description = cols.getOrNull(descCol).orEmpty(),
            refNo = cols.getOrNull(refCol).orEmpty(),
            debit = dAmt,
            credit = cAmt
        )
    }
}

fun matchBankStatementRows(
    rows: List<BankStatementCsvRow>,
    journals: List<JournalEntry>,
    bankAccountCode: String = "110"
): List<BankReconcileMatch> {
    val activeJournals = journals.filter { !it.voided }
    val usedJournalIds = mutableSetOf<String>()
    return rows.map { br ->
        // Bank credit (واریز) corresponds to debit in ledger bank account; bank debit (برداشت) corresponds to credit in ledger bank account
        val match = activeJournals.firstOrNull { j ->
            if (j.id in usedJournalIds) return@firstOrNull false
            val dateOk = br.dateShamsi.isBlank() || j.dateShamsi == br.dateShamsi
            if (!dateOk) return@firstOrNull false
            j.lines.any { l ->
                val acctMatch = if (bankAccountCode.isBlank()) DefaultTemplates.isBankAccountCode(l.accountCode)
                else l.accountCode == bankAccountCode || (bankAccountCode == "110" && DefaultTemplates.isBankAccountCode(l.accountCode))
                acctMatch && (
                    (br.credit > 0.0 && abs(l.debit - br.credit) < 10.0) ||
                        (br.debit > 0.0 && abs(l.credit - br.debit) < 10.0)
                    )
            }
        }
        if (match != null) {
            usedJournalIds += match.id
            BankReconcileMatch(
                bankRow = br,
                matchedJournalId = match.id,
                matchedEntryNo = match.entryNo,
                matchedMemo = match.memo,
                status = "MATCHED"
            )
        } else {
            BankReconcileMatch(bankRow = br, status = "UNMATCHED")
        }
    }
}

// ==================== ANNUAL CORPORATE TAX DOSSIER & VALIDATION ====================

data class AnnualTaxDossierSummary(
    val fiscalYear: Int,
    val operatingRevenue: Double,
    val totalDeductibleExpenses: Double,
    val depreciationExpense: Double,
    val disallowedPenalties: Double,
    val accountingProfit: Double,
    val taxableProfit: Double,
    val statutoryTax25: Double,
    val prepaidWithholdingTax1450: Double,
    val netCorporateTaxPayable: Double,
    val vatOutputSales: Double,
    val vatInputCredit: Double,
    val netVatPayable: Double,
    val salaryTaxTotal: Double,
    val ssoTotal30: Double,
    val withholdingTax104Total: Double
)

fun computeAnnualTaxDossier(
    fiscalYear: Int,
    journals: List<JournalEntry>,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default()
): AnnualTaxDossierSummary {
    val yearStr = fiscalYear.toString()
    val yearJournals = journals.filter { !it.voided && !it.closingEntry && ShamsiCalendar.toLatinDigits(it.dateShamsi).startsWith(yearStr) }

    fun netForCode(code: String): Double {
        val nat = DefaultTemplates.accountNature(code)
        return yearJournals.sumOf { j ->
            j.lines.filter { it.accountCode == code }.sumOf { l ->
                if (nat == AccountNature.ASSET || nat == AccountNature.EXPENSE) l.debit - l.credit
                else l.credit - l.debit
            }
        }
    }

    val rev = yearJournals.sumOf { j ->
        j.lines.filter { DefaultTemplates.accountNature(it.accountCode) == AccountNature.REVENUE }
            .sumOf { it.credit - it.debit }
    }
    val allExp = yearJournals.sumOf { j ->
        j.lines.filter { DefaultTemplates.accountNature(it.accountCode) == AccountNature.EXPENSE }
            .sumOf { it.debit - it.credit }
    }
    val penalties = netForCode("5350").coerceAtLeast(0.0)
    val depreciation = netForCode("5700").coerceAtLeast(0.0)
    val deductibleExp = (allExp - penalties).coerceAtLeast(0.0)
    val accountingProfit = rev - allExp
    val taxableProfit = (rev - deductibleExp).coerceAtLeast(0.0)
    val statTax = round(taxableProfit * fiscalConfig.corporateTaxRate)
    val prepaid1450 = netForCode("1450").coerceAtLeast(0.0)
    val netTaxPayable = (statTax - prepaid1450).coerceAtLeast(0.0)

    val vatOut = netForCode("2300").coerceAtLeast(0.0)
    val vatIn = netForCode("1400").coerceAtLeast(0.0)

    return AnnualTaxDossierSummary(
        fiscalYear = fiscalYear,
        operatingRevenue = rev,
        totalDeductibleExpenses = deductibleExp,
        depreciationExpense = depreciation,
        disallowedPenalties = penalties,
        accountingProfit = accountingProfit,
        taxableProfit = taxableProfit,
        statutoryTax25 = statTax,
        prepaidWithholdingTax1450 = prepaid1450,
        netCorporateTaxPayable = netTaxPayable,
        vatOutputSales = vatOut,
        vatInputCredit = vatIn,
        netVatPayable = vatOut - vatIn,
        salaryTaxTotal = netForCode("2310").coerceAtLeast(0.0),
        ssoTotal30 = netForCode("2410").coerceAtLeast(0.0),
        withholdingTax104Total = netForCode("2320").coerceAtLeast(0.0)
    )
}

data class ComplianceIssue(
    val severity: String, // ERROR | WARNING
    val module: String,
    val title: String,
    val detail: String
)

fun validateTaxCompliance(
    clients: List<Client>,
    suppliers: List<Supplier>,
    cases: List<InspectionCase>,
    purchases: List<PurchaseInvoice>,
    staff: List<StaffMember>,
    payrollRuns: List<PayrollRun>,
    journals: List<JournalEntry>,
    moadianRows: List<MoadianInvoiceRow>
): List<ComplianceIssue> {
    val issues = mutableListOf<ComplianceIssue>()

    // 1. Unbalanced active journals
    journals.filter { !it.voided }.forEach { j ->
        val d = j.lines.sumOf { it.debit }
        val c = j.lines.sumOf { it.credit }
        if (abs(d - c) >= 1.0) {
            issues += ComplianceIssue(
                severity = "ERROR",
                module = "دفتر روزنامه",
                title = "عدم تراز سند #${j.entryNo}",
                detail = "اختلاف بدهکار و بستانکار در تاریخ ${j.dateShamsi}: ${ShamsiCalendar.formatRial(abs(d - c))}"
            )
        }
    }

    // 2. Legal clients with VAT invoices missing nid/eco/post
    val clientById = clients.associateBy { it.id }
    cases.filter { it.stage >= 1 && it.vatAmount > 0.0 }.mapNotNull { clientById[it.clientId] }.distinctBy { it.id }.forEach { cli ->
        val missing = buildList {
            if (cli.nid.isBlank()) add("شناسه/کد ملی")
            if (cli.eco.isBlank()) add("کد اقتصادی")
            if (cli.post.isBlank()) add("کد پستی")
        }
        if (missing.isNotEmpty()) {
            issues += ComplianceIssue(
                severity = "WARNING",
                module = "مودیان و فصلی ۱۶۹",
                title = "نقص هویت مالیاتی کارفرما: ${cli.name}",
                detail = "موارد خالی: ${missing.joinToString("، ")}"
            )
        }
    }

    // 3. Moadian service IDs
    val missingServiceRows = moadianRows.count { it.itemCode.isBlank() }
    if (missingServiceRows > 0) {
        issues += ComplianceIssue(
            severity = "WARNING",
            module = "سامانه مودیان",
            title = "$missingServiceRows ردیف فاکتور بدون شناسه خدمت ۱۳ رقمی",
            detail = "برای ارسال بی‌خطا به سامانه مودیان، شناسه خدمت استاندارد را در قالب خدمت یا آیتم فاکتور وارد کنید."
        )
    }

    // 4. Unofficial purchases claiming VAT credit
    purchases.filter { !it.officialInvoice && it.vatAmount > 0.0 }.forEach { p ->
        issues += ComplianceIssue(
            severity = "ERROR",
            module = "ارزش افزوده خرید",
            title = "ثبت مالیات ارزش افزوده روی خرید غیررسمی (${p.supplierName})",
            detail = "فاکتور شماره ${p.invoiceNo.ifBlank { p.dateShamsi }} رسمی نیست و اعتبار مالیات ارزش افزوده آن در ممیزی رد می‌شود."
        )
    }

    // 5. Suppliers missing Tax IDs on VAT purchases
    val supplierById = suppliers.associateBy { it.id }
    purchases.filter { it.officialInvoice }.mapNotNull { supplierById[it.supplierId] }.distinctBy { it.id }.forEach { sup ->
        if (sup.nid.isBlank() && sup.eco.isBlank()) {
            issues += ComplianceIssue(
                severity = "WARNING",
                module = "فصلی ۱۶۹ خرید",
                title = "نقص شناسه ملی/کد اقتصادی تأمین‌کننده: ${sup.name}",
                detail = "برای گزارش خرید فصلی ماده ۱۶۹ ثبت شناسه ملی یا کد اقتصادی الزامی است."
            )
        }
    }

    // 6. Insured payroll staff missing insuranceNo or nid
    val staffById = staff.associateBy { it.id }
    payrollRuns.flatMap { it.slips }.filter { it.insured }.mapNotNull { staffById[it.staffId] }.distinctBy { it.id }.forEach { st ->
        val missing = buildList {
            if (st.nid.isBlank()) add("کد ملی")
            if (st.insuranceNo.isBlank()) add("شماره بیمه")
            if (st.ssoJobCode.isBlank()) add("کد شغل تامین اجتماعی")
        }
        if (missing.isNotEmpty()) {
            issues += ComplianceIssue(
                severity = "WARNING",
                module = "بیمه تامین اجتماعی",
                title = "نقص پرونده بیمه‌ای پرسنل: ${st.name}",
                detail = "موارد مورد نیاز دیسکت بیمه: ${missing.joinToString("، ")}"
            )
        }
    }

    return issues
}

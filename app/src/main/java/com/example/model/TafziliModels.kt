package com.example.model

import com.example.data.DefaultTemplates
import com.example.util.ShamsiCalendar
import kotlin.math.abs

/**
 * Pure domain models & calculations for Floating Sub-Ledger (تفصیلی شناور).
 * Mirrors Web logic in docs/erp-math.mjs 1:1.
 */

val TAFZILI_SUGGESTED_ACCOUNTS: Set<String> = setOf(
    "1200", "1220", "1250", "1260", "1300",
    "1500", "1600",
    "2100", "2120", "2200", "2250", "2260", "2500",
    "3100", "3200"
)

fun isTafziliSuggestedAccount(accountCode: String): Boolean =
    accountCode.trim() in TAFZILI_SUGGESTED_ACCOUNTS

data class TafziliOption(
    val id: String,
    val type: String, // PARTNER | CLIENT | SUPPLIER | STAFF | OTHER
    val name: String,
    val code: String = "",
    val nid: String = "",
    val source: String = "TAFZILI" // TAFZILI | CLIENT | SUPPLIER | STAFF
) {
    fun typeLabelFa(): String = safeEnumOf(type, TafziliPartyType.OTHER).labelFa
}

data class TafziliLedgerSummary(
    val tafziliId: String,
    val tafziliType: String,
    val tafziliName: String,
    val code: String,
    val nid: String,
    val accountCodes: List<String>,
    val totalDebit: Double,
    val totalCredit: Double,
    val netBalance: Double, // Positive = بدهکار, Negative = بستانکار
    val movementCount: Int
) {
    val balanceStatusFa: String
        get() = when {
            abs(netBalance) < 1.0 -> "تسویه"
            netBalance > 0.0 -> "بدهکار"
            else -> "بستانکار"
        }
}

data class TafziliStatementRow(
    val entryNo: Int,
    val dateShamsi: String,
    val memo: String,
    val refNo: String,
    val accountCode: String,
    val accountName: String,
    val lineDescription: String,
    val debit: Double,
    val credit: Double,
    val runningBalance: Double
)

data class TafziliOpeningBalanceItem(
    val tafziliId: String,
    val tafziliType: String,
    val tafziliName: String,
    val accountCode: String,
    val isDebit: Boolean,
    val amount: Double,
    val description: String = ""
)

fun collectUnifiedTafziliOptions(
    tafziliParties: List<TafziliParty>,
    clients: List<Client>,
    suppliers: List<Supplier>,
    staff: List<StaffMember>,
    includeInactive: Boolean = false
): List<TafziliOption> {
    val seenIds = mutableSetOf<String>()
    val result = mutableListOf<TafziliOption>()

    tafziliParties
        .filter { includeInactive || it.active }
        .forEach { p ->
            if (p.id.isNotBlank() && seenIds.add(p.id)) {
                result += TafziliOption(
                    id = p.id,
                    type = p.partyType.ifBlank { TafziliPartyType.OTHER.name },
                    name = p.name,
                    code = p.code,
                    nid = p.nid.ifBlank { p.eco },
                    source = "TAFZILI"
                )
            }
        }

    clients.forEach { c ->
        if (c.id.isNotBlank() && seenIds.add(c.id)) {
            result += TafziliOption(
                id = c.id,
                type = TafziliPartyType.CLIENT.name,
                name = c.name,
                nid = c.nid.ifBlank { c.eco },
                source = "CLIENT"
            )
        }
    }

    suppliers.forEach { s ->
        if (s.id.isNotBlank() && seenIds.add(s.id)) {
            result += TafziliOption(
                id = s.id,
                type = TafziliPartyType.SUPPLIER.name,
                name = s.name,
                nid = s.nid.ifBlank { s.eco },
                source = "SUPPLIER"
            )
        }
    }

    staff
        .filter { includeInactive || it.active }
        .forEach { st ->
            if (st.id.isNotBlank() && seenIds.add(st.id)) {
                result += TafziliOption(
                    id = st.id,
                    type = TafziliPartyType.STAFF.name,
                    name = st.name,
                    code = st.personnelCode,
                    nid = st.nid,
                    source = "STAFF"
                )
            }
        }

    return result.sortedWith(compareBy({ it.type }, { it.name }))
}

fun computeTafziliLedgers(
    journals: List<JournalEntry>,
    options: List<TafziliOption> = emptyList(),
    partyTypeFilter: String = "",
    accountCodeFilter: String = "",
    cases: List<InspectionCase> = emptyList()
): List<TafziliLedgerSummary> {
    val optionById = options.associateBy { it.id }
    val caseIndex = buildCaseLookupIndex(cases)

    data class Acc(
        var type: String,
        var name: String,
        var debit: Double = 0.0,
        var credit: Double = 0.0,
        var count: Int = 0,
        val accounts: MutableSet<String> = linkedSetOf()
    )

    val map = linkedMapOf<String, Acc>()
    val cleanAcctFilter = accountCodeFilter.trim()

    journals.filter { !it.voided }.forEach { j ->
        j.lines.forEach { l ->
            val matchedCase = if (l.tafziliId.isBlank() && l.accountCode.trim() == "1200") {
                findMatchingCaseForJournal(j, caseIndex)
            } else null
            val resolvedFallbackId = resolveLegacyLineTafziliId(j, l, matchedCase)
            val tid = l.tafziliId.trim().ifBlank { resolvedFallbackId }
            if (tid.isEmpty()) return@forEach
            if (cleanAcctFilter.isNotEmpty() && l.accountCode != cleanAcctFilter) return@forEach

            val opt = optionById[tid]
            val resolvedFallbackType = when {
                l.tafziliType.isNotBlank() -> l.tafziliType
                opt != null -> opt.type
                matchedCase != null && matchedCase.clientId.trim() == tid -> TafziliPartyType.CLIENT.name
                j.staffId == tid && tid.isNotBlank() -> TafziliPartyType.STAFF.name
                j.supplierId == tid && tid.isNotBlank() -> TafziliPartyType.SUPPLIER.name
                else -> TafziliPartyType.OTHER.name
            }
            val resolvedName = l.tafziliName
                .ifBlank { opt?.name.orEmpty() }
                .ifBlank { matchedCase?.takeIf { it.clientId.trim() == tid }?.clientName.orEmpty() }
                .ifBlank { tid }

            val acc = map.getOrPut(tid) { Acc(type = resolvedFallbackType, name = resolvedName) }
            if (acc.name.isBlank() && resolvedName.isNotBlank()) acc.name = resolvedName
            if (acc.type.isBlank() && resolvedFallbackType.isNotBlank()) acc.type = resolvedFallbackType
            acc.debit += l.debit.coerceAtLeast(0.0)
            acc.credit += l.credit.coerceAtLeast(0.0)
            acc.count += 1
            if (l.accountCode.isNotBlank()) acc.accounts += l.accountCode
        }
    }

    val cleanTypeFilter = partyTypeFilter.trim().uppercase()
    return map.entries
        .map { (tid, acc) ->
            val opt = optionById[tid]
            TafziliLedgerSummary(
                tafziliId = tid,
                tafziliType = acc.type,
                tafziliName = acc.name,
                code = opt?.code.orEmpty(),
                nid = opt?.nid.orEmpty(),
                accountCodes = acc.accounts.sorted(),
                totalDebit = acc.debit,
                totalCredit = acc.credit,
                netBalance = acc.debit - acc.credit,
                movementCount = acc.count
            )
        }
        .filter { cleanTypeFilter.isEmpty() || it.tafziliType.equals(cleanTypeFilter, ignoreCase = true) }
        .sortedByDescending { abs(it.netBalance) }
}

private data class CaseMatchEntry(
    val caseItem: InspectionCase,
    val normalizedCaseNo: String,
    val memoRegex: Regex
)

private fun buildCaseLookupIndex(cases: List<InspectionCase>): List<CaseMatchEntry> =
    cases.mapNotNull { c ->
        if (c.clientId.isBlank()) return@mapNotNull null
        val cleanNo = ShamsiCalendar.toLatinDigits(c.caseNo).trim()
        if (cleanNo.isEmpty()) return@mapNotNull null
        CaseMatchEntry(
            caseItem = c,
            normalizedCaseNo = cleanNo,
            memoRegex = Regex("(^|[^A-Za-z0-9-])${Regex.escape(cleanNo)}($|[^A-Za-z0-9-])")
        )
    }

private fun findMatchingCaseForJournal(
    j: JournalEntry,
    caseIndex: List<CaseMatchEntry>
): InspectionCase? {
    if (caseIndex.isEmpty()) return null
    val refNorm = ShamsiCalendar.toLatinDigits(j.refNo).trim()
    val memoNorm = ShamsiCalendar.toLatinDigits(j.memo)
    if (refNorm.isNotEmpty()) {
        caseIndex.firstOrNull { it.normalizedCaseNo == refNorm }?.let { return it.caseItem }
    }
    return caseIndex.firstOrNull { it.memoRegex.containsMatchIn(memoNorm) }?.caseItem
}

private fun resolveLegacyLineTafziliId(
    j: JournalEntry,
    l: JournalLine,
    matchedCase: InspectionCase? = null
): String {
    if (l.tafziliId.isNotBlank()) return l.tafziliId.trim()
    return when (l.accountCode.trim()) {
        "1200" -> matchedCase?.clientId?.trim().orEmpty()
        "1500", "1600", "2100", "2120" -> j.staffId.trim()
        "2200", "2250", "5150", "2400" -> j.supplierId.trim()
        else -> ""
    }
}

fun computeTafziliStatement(
    journals: List<JournalEntry>,
    tafziliId: String,
    accountCodeFilter: String = "",
    fromDateShamsi: String = "",
    toDateShamsi: String = "",
    cases: List<InspectionCase> = emptyList()
): List<TafziliStatementRow> {
    val cleanId = tafziliId.trim()
    if (cleanId.isEmpty()) return emptyList()
    val cleanAcctFilter = accountCodeFilter.trim()
    val cleanFrom = ShamsiCalendar.toLatinDigits(fromDateShamsi).trim()
    val cleanTo = ShamsiCalendar.toLatinDigits(toDateShamsi).trim()
    val caseIndex = buildCaseLookupIndex(cases)

    val orderedJournals = journals
        .filter { !it.voided }
        .sortedWith(
            compareBy<JournalEntry> { ShamsiCalendar.toLatinDigits(it.dateShamsi).trim() }
                .thenBy { it.entryNo }
        )

    var running = 0.0
    val rows = mutableListOf<TafziliStatementRow>()

    for (j in orderedJournals) {
        val jDate = ShamsiCalendar.toLatinDigits(j.dateShamsi).trim()
        if (cleanFrom.isNotEmpty() && jDate < cleanFrom) continue
        if (cleanTo.isNotEmpty() && jDate > cleanTo) continue

        for (l in j.lines) {
            val matchedCase = if (l.tafziliId.isBlank() && l.accountCode.trim() == "1200") {
                findMatchingCaseForJournal(j, caseIndex)
            } else null
            val effectiveTid = l.tafziliId.trim().ifBlank { resolveLegacyLineTafziliId(j, l, matchedCase) }
            if (effectiveTid != cleanId) continue
            if (cleanAcctFilter.isNotEmpty() && l.accountCode != cleanAcctFilter) continue
            val d = l.debit.coerceAtLeast(0.0)
            val c = l.credit.coerceAtLeast(0.0)
            running += (d - c)
            rows += TafziliStatementRow(
                entryNo = j.entryNo,
                dateShamsi = j.dateShamsi,
                memo = j.memo,
                refNo = j.refNo,
                accountCode = l.accountCode,
                accountName = DefaultTemplates.accountName(l.accountCode),
                lineDescription = l.description,
                debit = d,
                credit = c,
                runningBalance = running
            )
        }
    }
    return rows
}

/**
 * Builds balanced invoice-accrual journal lines for an inspection case (single source of truth).
 */
fun buildCaseInvoiceJournalLines(
    caseItem: InspectionCase,
    resolvedCostCenter: CostCenter = caseItem.costCenterEnum()
): List<JournalLine> {
    val total = caseItem.totalAmount()
    if (total <= 0.0) return emptyList()
    val revAcc = when (resolvedCostCenter) {
        CostCenter.TRAINING -> "4200"
        CostCenter.CONTRACTING -> "4300"
        else -> "4100"
    }
    val cliType = if (caseItem.clientId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
    val lines = mutableListOf(
        JournalLine(
            accountCode = "1200",
            debit = total,
            credit = 0.0,
            description = "بدهکار کارفرما: ${caseItem.clientName}",
            tafziliId = caseItem.clientId,
            tafziliType = cliType,
            tafziliName = caseItem.clientName
        )
    )
    if (caseItem.netAmount > 0.0) {
        lines += JournalLine(revAcc, 0.0, caseItem.netAmount, "درآمد ${caseItem.serviceName}")
    }
    if (caseItem.vatAmount > 0.0) {
        lines += JournalLine("2300", 0.0, caseItem.vatAmount, "مالیات ارزش افزوده")
    }
    return if (lines.size >= 2) lines else emptyList()
}

/**
 * Returns true if an active (non-voided) invoice-accrual journal entry already exists for the case
 * (recognizing both new tafzili-tagged entries and legacy untagged entries matching caseNo).
 * Note: subtracts any active reversal entries (invoice reverted to proforma).
 */
fun hasActiveCaseInvoiceJournal(journals: List<JournalEntry>, caseItem: InspectionCase): Boolean {
    val cleanNo = ShamsiCalendar.toLatinDigits(caseItem.caseNo).trim()
    if (cleanNo.isEmpty()) return false
    val memoRegex = Regex("(^|[^A-Za-z0-9-])${Regex.escape(cleanNo)}($|[^A-Za-z0-9-])")
    var netInvoiceCount = 0
    for (j in journals) {
        if (j.voided) continue
        val refNorm = ShamsiCalendar.toLatinDigits(j.refNo).trim()
        val memoNorm = ShamsiCalendar.toLatinDigits(j.memo)
        val matchesCase = refNorm == cleanNo || memoRegex.containsMatchIn(memoNorm)
        if (!matchesCase) continue
        val hasArDebit = j.lines.any { it.accountCode == "1200" && it.debit > 0.0 }
        val hasRevCredit = j.lines.any { (it.accountCode == "4100" || it.accountCode == "4200" || it.accountCode == "4300") && it.credit > 0.0 }
        val hasArCredit = j.lines.any { it.accountCode == "1200" && it.credit > 0.0 }
        val hasRevDebit = j.lines.any { (it.accountCode == "4100" || it.accountCode == "4200" || it.accountCode == "4300") && it.debit > 0.0 }
        if (hasArDebit && hasRevCredit) {
            netInvoiceCount += 1
        } else if (hasArCredit && hasRevDebit) {
            netInvoiceCount -= 1
        }
    }
    return netInvoiceCount > 0
}

/**
 * Finds confirmed / active / paid cases (stage >= 1 or paidAmount > 0) whose invoice accrual
 * journal (1200 debit / 4100-4300 credit) is missing from the general ledger.
 */
fun findCasesMissingInvoiceJournal(
    cases: List<InspectionCase>,
    journals: List<JournalEntry>
): List<InspectionCase> = cases.filter { c ->
    (c.stage >= 1 || c.paidAmount > 0.0) &&
        c.totalAmount() > 0.0 &&
        !hasActiveCaseInvoiceJournal(journals, c)
}.sortedByDescending { it.caseNo }

/**
 * Builds a balanced compound opening-balance journal entry for 1 or more persons
 * automatically offset against Account 3400 (مانده افتتاحیه) — preserving existing COA!
 */
fun buildOpeningBalanceJournalLines(items: List<TafziliOpeningBalanceItem>): List<JournalLine> {
    val valid = items.filter {
        it.tafziliId.isNotBlank() && it.accountCode.isNotBlank() && it.amount > 0.0
    }
    if (valid.isEmpty()) return emptyList()

    val lines = mutableListOf<JournalLine>()
    var totalDebit = 0.0
    var totalCredit = 0.0

    for (item in valid) {
        val desc = item.description.ifBlank {
            val sideLabel = if (item.isDebit) "بدهکار" else "بستانکار"
            "مانده افتتاحیه $sideLabel: ${item.tafziliName}"
        }
        if (item.isDebit) {
            totalDebit += item.amount
            lines += JournalLine(
                accountCode = item.accountCode,
                debit = item.amount,
                credit = 0.0,
                description = desc,
                tafziliId = item.tafziliId,
                tafziliType = item.tafziliType,
                tafziliName = item.tafziliName
            )
        } else {
            totalCredit += item.amount
            lines += JournalLine(
                accountCode = item.accountCode,
                debit = 0.0,
                credit = item.amount,
                description = desc,
                tafziliId = item.tafziliId,
                tafziliType = item.tafziliType,
                tafziliName = item.tafziliName
            )
        }
    }

    val diff = totalDebit - totalCredit
    if (diff > 0.5) {
        // Need credit on 3400 to balance
        lines += JournalLine(
            accountCode = "3400",
            debit = 0.0,
            credit = diff,
            description = "طرف حساب مانده افتتاحیه اشخاص (۳۴۰۰)"
        )
    } else if (diff < -0.5) {
        // Need debit on 3400 to balance
        lines += JournalLine(
            accountCode = "3400",
            debit = -diff,
            credit = 0.0,
            description = "طرف حساب مانده افتتاحیه اشخاص (۳۴۰۰)"
        )
    } else if (lines.size == 1) {
        // Fallback safety (should never happen since single item implies |diff| > 0)
        return emptyList()
    }
    return lines
}

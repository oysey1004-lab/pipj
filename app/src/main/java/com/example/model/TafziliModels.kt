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
    accountCodeFilter: String = ""
): List<TafziliLedgerSummary> {
    val optionById = options.associateBy { it.id }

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
            val tid = l.tafziliId.trim()
            if (tid.isEmpty()) return@forEach
            if (cleanAcctFilter.isNotEmpty() && l.accountCode != cleanAcctFilter) return@forEach

            val opt = optionById[tid]
            val resolvedType = l.tafziliType.ifBlank { opt?.type ?: TafziliPartyType.OTHER.name }
            val resolvedName = l.tafziliName.ifBlank { opt?.name ?: tid }

            val acc = map.getOrPut(tid) { Acc(type = resolvedType, name = resolvedName) }
            if (acc.name.isBlank() && resolvedName.isNotBlank()) acc.name = resolvedName
            if (acc.type.isBlank() && resolvedType.isNotBlank()) acc.type = resolvedType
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

fun computeTafziliStatement(
    journals: List<JournalEntry>,
    tafziliId: String,
    accountCodeFilter: String = "",
    fromDateShamsi: String = "",
    toDateShamsi: String = ""
): List<TafziliStatementRow> {
    val cleanId = tafziliId.trim()
    if (cleanId.isEmpty()) return emptyList()
    val cleanAcctFilter = accountCodeFilter.trim()
    val cleanFrom = ShamsiCalendar.toLatinDigits(fromDateShamsi).trim()
    val cleanTo = ShamsiCalendar.toLatinDigits(toDateShamsi).trim()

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
            if (l.tafziliId.trim() != cleanId) continue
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

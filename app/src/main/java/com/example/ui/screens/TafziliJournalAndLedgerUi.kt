package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DefaultTemplates
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CostCenter
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TafziliLedgerSummary
import com.example.model.TafziliOption
import com.example.model.TafziliParty
import com.example.model.TafziliPartyType
import com.example.model.collectUnifiedTafziliOptions
import com.example.model.computeTafziliLedgers
import com.example.model.findCasesMissingInvoiceJournal
import com.example.model.isTafziliSuggestedAccount
import com.example.model.safeEnumOf
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import kotlin.math.abs

private data class DraftJournalRow(
    val uid: Int,
    val accountCode: String,
    val tafzili: TafziliOption? = null,
    val debitStr: String = "",
    val creditStr: String = "",
    val description: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MultiLineManualJournalDialog(
    defaultDate: String,
    contracts: List<ContractProject>,
    tafziliOptions: List<TafziliOption>,
    onDismiss: () -> Unit,
    onCreateNewParty: () -> Unit,
    onSave: (memo: String, cc: CostCenter, lines: List<JournalLine>, dateShamsi: String, contractId: String, contractCode: String) -> Unit
) {
    var memo by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(defaultDate) }
    var cc by remember { mutableStateOf(CostCenter.GENERAL) }
    var selectedContractId by remember { mutableStateOf("") }
    var expContract by remember { mutableStateOf(false) }
    var nextRowUid by remember { mutableStateOf(3) }
    val draftRows = remember {
        mutableStateListOf(
            DraftJournalRow(uid = 1, accountCode = "5300"),
            DraftJournalRow(uid = 2, accountCode = "1100")
        )
    }
    var pickerRowIndex by remember { mutableStateOf<Int?>(null) }

    val totalDebit = draftRows.sumOf { ShamsiCalendar.parseAmount(it.debitStr) }
    val totalCredit = draftRows.sumOf { ShamsiCalendar.parseAmount(it.creditStr) }
    val diff = abs(totalDebit - totalCredit)
    val validLines = draftRows.mapNotNull { row ->
        val d = ShamsiCalendar.parseAmount(row.debitStr)
        val c = ShamsiCalendar.parseAmount(row.creditStr)
        if (row.accountCode.isBlank() || (d <= 0.0 && c <= 0.0)) null
        else JournalLine(
            accountCode = row.accountCode,
            debit = d,
            credit = c,
            description = row.description.trim(),
            tafziliId = row.tafzili?.id.orEmpty(),
            tafziliType = row.tafzili?.type.orEmpty(),
            tafziliName = row.tafzili?.name.orEmpty()
        )
    }
    val canSubmit = memo.isNotBlank() && validLines.size >= 2 && totalDebit > 0.0 && diff < 1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت سند حسابداری (مرکب + تفصیلی شناور)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("شرح کلی سند *") },
                    modifier = Modifier.fillMaxWidth().testTag("manual_journal_memo")
                )
                ShamsiDateField(
                    value = dateStr,
                    label = "تاریخ سند (شمسی)",
                    onDateSelected = { dateStr = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("مرکز هزینه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CostCenter.entries.forEach { center ->
                        FilterChip(selected = cc == center, onClick = { cc = center }, label = { Text(center.labelFa) })
                    }
                }
                if (contracts.isNotEmpty() && cc == CostCenter.CONTRACTING) {
                    val cLabel = contracts.firstOrNull { it.id == selectedContractId }
                        ?.let { "${it.contractCode} - ${it.title}" } ?: "بدون اتصال به پیمان"
                    ExposedDropdownMenuBox(expanded = expContract, onExpandedChange = { expContract = it }) {
                        OutlinedTextField(
                            value = cLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("پیمان مرتبط (اختیاری)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expContract) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expContract, onDismissRequest = { expContract = false }) {
                            DropdownMenuItem(text = { Text("بدون اتصال به پیمان") }, onClick = { selectedContractId = ""; expContract = false })
                            contracts.forEach { cnt ->
                                DropdownMenuItem(
                                    text = { Text("${cnt.contractCode} — ${cnt.title}") },
                                    onClick = { selectedContractId = cnt.id; expContract = false }
                                )
                            }
                        }
                    }
                }

                draftRows.forEachIndexed { idx, row ->
                    var expAcct by remember(row.uid) { mutableStateOf(false) }
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ShamsiCalendar.toPersianDigits("ردیف ${idx + 1}"), fontWeight = FontWeight.Bold)
                                if (draftRows.size > 2) {
                                    IconButton(onClick = { draftRows.removeAt(idx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف ردیف", tint = FailCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            ExposedDropdownMenuBox(expanded = expAcct, onExpandedChange = { expAcct = it }) {
                                OutlinedTextField(
                                    value = "${row.accountCode} - ${DefaultTemplates.accountName(row.accountCode)}",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("حساب کل / معین") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAcct) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = expAcct, onDismissRequest = { expAcct = false }) {
                                    DefaultTemplates.chartOfAccounts.forEach { a ->
                                        DropdownMenuItem(
                                            text = { Text("${a.code} - ${a.name}") },
                                            onClick = {
                                                draftRows[idx] = row.copy(accountCode = a.code)
                                                expAcct = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { pickerRowIndex = idx },
                                modifier = Modifier.fillMaxWidth().testTag("journal_row_tafzili_btn_$idx")
                            ) {
                                Text(
                                    row.tafzili?.let { "تفصیلی: ${it.name} (${it.typeLabelFa()})" }
                                        ?: "انتخاب شخص / تفصیلی شناور (اختیاری)"
                                )
                            }
                            if (row.tafzili == null && isTafziliSuggestedAccount(row.accountCode)) {
                                Text(
                                    "توصیه: برای تفکیک مانده این حساب، شخص/طرف حساب را انتخاب کنید.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.debitStr,
                                    onValueChange = { v ->
                                        val clean = ShamsiCalendar.stripNumericSeparators(v)
                                        draftRows[idx] = row.copy(
                                            debitStr = clean,
                                            creditStr = if (ShamsiCalendar.parseAmount(clean) > 0) "" else row.creditStr
                                        )
                                    },
                                    label = { Text("بدهکار") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    visualTransformation = ThousandSeparatorVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = row.creditStr,
                                    onValueChange = { v ->
                                        val clean = ShamsiCalendar.stripNumericSeparators(v)
                                        draftRows[idx] = row.copy(
                                            creditStr = clean,
                                            debitStr = if (ShamsiCalendar.parseAmount(clean) > 0) "" else row.debitStr
                                        )
                                    },
                                    label = { Text("بستانکار") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    visualTransformation = ThousandSeparatorVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = row.description,
                                onValueChange = { draftRows[idx] = row.copy(description = it) },
                                label = { Text("شرح ردیف (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { draftRows.add(DraftJournalRow(uid = nextRowUid++, accountCode = "1100")) },
                    modifier = Modifier.fillMaxWidth().testTag("manual_journal_add_row_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن ردیف جدید")
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (canSubmit) PassEmerald.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "جمع بدهکار: ${ShamsiCalendar.formatRial(totalDebit)} | جمع بستانکار: ${ShamsiCalendar.formatRial(totalCredit)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (totalDebit > 0.0 && diff < 1.0) "سند تراز است ✓"
                            else "اختلاف تراز: ${ShamsiCalendar.formatRial(diff)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (totalDebit > 0.0 && diff < 1.0) PassEmerald else FailCrimson
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                onClick = {
                    val linked = if (cc == CostCenter.CONTRACTING) contracts.firstOrNull { it.id == selectedContractId } else null
                    onSave(memo, cc, validLines, dateStr, linked?.id.orEmpty(), linked?.contractCode.orEmpty())
                },
                modifier = Modifier.testTag("manual_journal_submit_btn")
            ) { Text("ثبت سند") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )

    pickerRowIndex?.let { idx ->
        TafziliPickerDialog(
            options = tafziliOptions,
            selectedId = draftRows.getOrNull(idx)?.tafzili?.id.orEmpty(),
            onDismiss = { pickerRowIndex = null },
            onCreateNewParty = {
                pickerRowIndex = null
                onCreateNewParty()
            },
            onSelect = { opt ->
                if (idx in draftRows.indices) draftRows[idx] = draftRows[idx].copy(tafzili = opt)
                pickerRowIndex = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingTafziliSubLedgerSection(
    viewModel: MainAppViewModel,
    workspaceName: String,
    journals: List<JournalEntry>,
    tafziliParties: List<TafziliParty>,
    clients: List<Client>,
    suppliers: List<Supplier>,
    staff: List<StaffMember>,
    cases: List<InspectionCase> = emptyList(),
    defaultDate: String
) {
    val unifiedOptions = remember(tafziliParties, clients, suppliers, staff) {
        collectUnifiedTafziliOptions(tafziliParties, clients, suppliers, staff, includeInactive = false)
    }
    var typeFilter by remember { mutableStateOf("") }
    var accountFilter by remember { mutableStateOf("") }
    var showPartyEditor by remember { mutableStateOf(false) }
    var editingParty by remember { mutableStateOf<TafziliParty?>(null) }
    var showOpeningWizard by remember { mutableStateOf(false) }
    var statementTarget by remember { mutableStateOf<TafziliLedgerSummary?>(null) }
    var deletePartyTarget by remember { mutableStateOf<TafziliParty?>(null) }

    val missingInvoiceCases = remember(cases, journals) {
        findCasesMissingInvoiceJournal(cases, journals)
    }
    val ledgers = remember(journals, unifiedOptions, typeFilter, accountFilter, cases) {
        computeTafziliLedgers(
            journals = journals,
            options = unifiedOptions,
            partyTypeFilter = typeFilter,
            accountCodeFilter = accountFilter,
            cases = cases
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (missingInvoiceCases.isNotEmpty() && viewModel.canAccessAccounting) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AmberSecondary.copy(alpha = 0.14f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("missing_invoice_repair_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(18.dp))
                        Text(
                            ShamsiCalendar.toPersianDigits("${missingInvoiceCases.size} پرونده فاقد سند صدور فاکتور است"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "این پرونده‌ها وارد مرحله اجرا یا دریافت وجه شده‌اند، ولی سند بدهکار شدن کارفرما در دفتر روزنامه ثبت نشده است. به همین دلیل ممکن است حساب مشتری بستانکار نمایش داده شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    missingInvoiceCases.take(6).forEach { c ->
                        Text(
                            ShamsiCalendar.toPersianDigits("• ${c.caseNo} — ${c.clientName.ifBlank { "بدون نام" }} (${ShamsiCalendar.formatRial(c.totalAmount())})"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (missingInvoiceCases.size > 6) {
                        Text(
                            ShamsiCalendar.toPersianDigits("و ${missingInvoiceCases.size - 6} پرونده دیگر..."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { viewModel.repairMissingCaseInvoiceJournals(missingInvoiceCases) },
                        modifier = Modifier.testTag("repair_missing_invoice_journals_btn")
                    ) {
                        Text("ثبت خودکار سند فاکتورهای جامانده")
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { editingParty = null; showPartyEditor = true },
                modifier = Modifier.testTag("tafzili_add_party_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("تعریف شخص تفصیلی")
            }
            OutlinedButton(
                onClick = { showOpeningWizard = true },
                enabled = unifiedOptions.isNotEmpty(),
                modifier = Modifier.testTag("tafzili_opening_balance_btn")
            ) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ثبت مانده افتتاحیه")
            }
            if (viewModel.canAccessAccounting) {
                OutlinedButton(
                    onClick = { viewModel.repairMissingCaseInvoiceJournals(missingInvoiceCases.ifEmpty { null }) },
                    modifier = Modifier.testTag("check_missing_invoice_journals_btn")
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (missingInvoiceCases.isNotEmpty())
                            ShamsiCalendar.toPersianDigits("ثبت فاکتورهای جامانده (${missingInvoiceCases.size})")
                        else
                            "بررسی اسناد فاکتورها"
                    )
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = typeFilter.isEmpty(), onClick = { typeFilter = "" }, label = { Text("همه گروه‌ها") })
            TafziliPartyType.entries.forEach { t ->
                FilterChip(selected = typeFilter == t.name, onClick = { typeFilter = t.name }, label = { Text(t.labelFa) })
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = accountFilter.isEmpty(), onClick = { accountFilter = "" }, label = { Text("همه حساب‌ها") })
            listOf("1200" to "دریافتنی ۱۲۰۰", "2100" to "کارشناسان ۲۱۰۰", "2200" to "پرداختنی ۲۲۰۰", "3100" to "سرمایه ۳۱۰۰", "3200" to "برداشت/جاری ۳۲۰۰").forEach { (code, lbl) ->
                FilterChip(selected = accountFilter == code, onClick = { accountFilter = code }, label = { Text(lbl) })
            }
        }

        if (ledgers.isEmpty()) {
            EmptyStateCard(
                Icons.Default.People,
                "گردش تفصیلی شناور ثبت نشده است",
                "برای مشاهده کاردکس مستقل اشخاص، شخص جدید تعریف کنید یا هنگام ثبت سند دستی، تفصیلی هر ردیف را انتخاب نمایید."
            )
        } else {
            ledgers.forEach { row ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { statementTarget = row }
                        .testTag("tafzili_ledger_card_${row.tafziliId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${row.tafziliName} (${safeEnumOf(row.tafziliType, TafziliPartyType.OTHER).labelFa})",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                ShamsiCalendar.toPersianDigits("${row.movementCount} گردش"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (row.accountCodes.isNotEmpty()) {
                            Text(
                                "حساب‌ها: ${row.accountCodes.joinToString("، ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "بدهکار: ${ShamsiCalendar.formatRial(row.totalDebit, "")} | بستانکار: ${ShamsiCalendar.formatRial(row.totalCredit, "")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        val rowMissing = missingInvoiceCases.any { c ->
                            (c.clientId.isNotBlank() && c.clientId == row.tafziliId) ||
                                (c.clientId.isBlank() && c.clientName.trim() == row.tafziliName.trim())
                        }
                        val balanceColor = when {
                            abs(row.netBalance) < 1.0 -> PassEmerald
                            row.netBalance > 1.0 -> MaterialTheme.colorScheme.primary
                            row.tafziliType.equals("CLIENT", ignoreCase = true) && rowMissing -> FailCrimson
                            row.tafziliType.equals("CLIENT", ignoreCase = true) -> AmberSecondary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                        Text(
                            "مانده (${row.balanceStatusFa}): ${ShamsiCalendar.formatRial(abs(row.netBalance))}  •  مشاهده گردش ←",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = balanceColor
                        )
                    }
                }
            }
        }

        if (tafziliParties.isNotEmpty()) {
            Text(
                "فهرست اشخاص تفصیلی تعریف‌شده (${ShamsiCalendar.toPersianDigits(tafziliParties.size.toString())})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
            tafziliParties.forEach { p ->
                Card(shape = MaterialTheme.shapes.small) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${p.name}${if (p.code.isNotBlank()) " (${p.code})" else ""}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${p.partyTypeEnum().labelFa}${if (p.nid.isNotBlank()) " • شناسه: ${p.nid}" else ""}${if (!p.active) " • غیرفعال" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingParty = p; showPartyEditor = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش طرف حساب", modifier = Modifier.size(18.dp))
                        }
                        if (viewModel.isAdmin) {
                            IconButton(onClick = { deletePartyTarget = p }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف طرف حساب", tint = FailCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPartyEditor) {
        TafziliPartyEditorDialog(
            initial = editingParty,
            onDismiss = { showPartyEditor = false; editingParty = null },
            onSave = { p ->
                viewModel.saveTafziliParty(p)
                showPartyEditor = false
                editingParty = null
            }
        )
    }

    if (showOpeningWizard) {
        BatchOpeningBalanceDialog(
            defaultDate = defaultDate,
            options = unifiedOptions,
            onDismiss = { showOpeningWizard = false },
            onCreateNewParty = {
                editingParty = null
                showPartyEditor = true
            },
            onConfirm = { d, m, items ->
                viewModel.postTafziliOpeningBalances(d, m, items)
                showOpeningWizard = false
            }
        )
    }

    statementTarget?.let { target ->
        val targetMissing = remember(missingInvoiceCases, target.tafziliId, target.tafziliName) {
            missingInvoiceCases.filter { c ->
                (c.clientId.isNotBlank() && c.clientId == target.tafziliId) ||
                    (c.clientName.isNotBlank() && c.clientName.trim() == target.tafziliName.trim())
            }
        }
        TafziliStatementDialog(
            workspaceName = workspaceName,
            tafziliId = target.tafziliId,
            tafziliName = target.tafziliName,
            tafziliType = target.tafziliType,
            journals = journals,
            cases = cases,
            initialAccountFilter = accountFilter,
            missingClientCases = if (viewModel.canAccessAccounting) targetMissing else emptyList(),
            onRepairMissingInvoices = { list -> viewModel.repairMissingCaseInvoiceJournals(list) },
            onDismiss = { statementTarget = null }
        )
    }

    deletePartyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletePartyTarget = null },
            title = { Text("حذف شخص تفصیلی") },
            text = { Text("آیا «${target.name}» از فهرست اشخاص تفصیلی حذف شود؟ اسناد قبلی در دفتر روزنامه حفظ خواهند شد.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteTafziliParty(target.id)
                    deletePartyTarget = null
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deletePartyTarget = null }) { Text("انصراف") } }
        )
    }
}

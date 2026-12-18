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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DefaultTemplates
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.TafziliOpeningBalanceItem
import com.example.model.TafziliOption
import com.example.model.TafziliParty
import com.example.model.TafziliPartyType
import com.example.model.computeTafziliStatement
import com.example.model.safeEnumOf
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import com.example.util.TaxComplianceExporter
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TafziliPickerDialog(
    options: List<TafziliOption>,
    selectedId: String,
    onDismiss: () -> Unit,
    onCreateNewParty: (() -> Unit)? = null,
    onSelect: (TafziliOption?) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("") }
    val filtered = remember(options, query, typeFilter) {
        val q = query.trim().lowercase()
        options.filter { opt ->
            val typeOk = typeFilter.isEmpty() || opt.type == typeFilter
            val queryOk = q.isEmpty() ||
                opt.name.lowercase().contains(q) ||
                opt.code.lowercase().contains(q) ||
                opt.nid.lowercase().contains(q)
            typeOk && queryOk
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب شخص / طرف حساب (تفصیلی شناور)") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("جستجوی نام، کد تفصیلی یا کد ملی") },
                    leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tafzili_picker_search")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = typeFilter.isEmpty(),
                        onClick = { typeFilter = "" },
                        label = { Text("همه (${options.size})") }
                    )
                    TafziliPartyType.entries.forEach { t ->
                        FilterChip(
                            selected = typeFilter == t.name,
                            onClick = { typeFilter = t.name },
                            label = { Text(t.labelFa) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedId.isNotBlank()) {
                        item(key = "__clear__") {
                            OutlinedButton(
                                onClick = { onSelect(null) },
                                modifier = Modifier.fillMaxWidth().testTag("tafzili_picker_clear")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("بدون تفصیلی (حذف انتخاب شخص)")
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { opt ->
                        val isSel = opt.id == selectedId
                        Card(
                            shape = MaterialTheme.shapes.small,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(opt) }
                                .testTag("tafzili_option_${opt.id}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(opt.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(opt.typeLabelFa(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                val sub = buildList {
                                    if (opt.code.isNotBlank()) add("کد: ${opt.code}")
                                    if (opt.nid.isNotBlank()) add("شناسه/کد ملی: ${opt.nid}")
                                }.joinToString(" | ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onCreateNewParty != null) {
                Button(
                    onClick = onCreateNewParty,
                    modifier = Modifier.testTag("tafzili_picker_add_party_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تعریف شخص جدید")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TafziliPartyEditorDialog(
    initial: TafziliParty? = null,
    onDismiss: () -> Unit,
    onSave: (TafziliParty) -> Unit
) {
    var partyType by remember(initial) { mutableStateOf(initial?.partyTypeEnum() ?: TafziliPartyType.PARTNER) }
    var code by remember(initial) { mutableStateOf(initial?.code.orEmpty()) }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var isNatural by remember(initial) { mutableStateOf((initial?.personType ?: "NATURAL") == "NATURAL") }
    var nid by remember(initial) { mutableStateOf(initial?.nid.orEmpty()) }
    var eco by remember(initial) { mutableStateOf(initial?.eco.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var bankAccount by remember(initial) { mutableStateOf(initial?.bankAccount.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "تعریف شخص / طرف حساب تفصیلی" else "ویرایش ${initial.name}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("گروه شخص:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TafziliPartyType.entries.forEach { t ->
                        FilterChip(
                            selected = partyType == t,
                            onClick = { partyType = t },
                            label = { Text(t.labelFa) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام شخص / شرکت / شریک *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tafzili_party_name_input")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("کد تفصیلی (اختیاری، مثلاً T-101)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isNatural) "شخص حقیقی" else "شخص حقوقی", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = !isNatural, onCheckedChange = { isNatural = !it })
                }
                OutlinedTextField(
                    value = nid,
                    onValueChange = { nid = it },
                    label = { Text(if (isNatural) "کد ملی" else "شناسه ملی") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = eco, onValueChange = { eco = it }, label = { Text("کد اقتصادی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankAccount, onValueChange = { bankAccount = it }, label = { Text("شماره حساب / شبا") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("فعال در لیست انتخاب تفصیلی", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val base = initial ?: TafziliParty()
                    onSave(
                        base.copy(
                            partyType = partyType.name,
                            code = code.trim(),
                            name = name.trim(),
                            personType = if (isNatural) "NATURAL" else "LEGAL",
                            nid = nid.trim(),
                            eco = eco.trim(),
                            phone = phone.trim(),
                            bankAccount = bankAccount.trim(),
                            note = note.trim(),
                            active = active
                        )
                    )
                },
                modifier = Modifier.testTag("tafzili_party_save_btn")
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

private data class OpeningDraftRow(
    val uid: Int,
    val tafzili: TafziliOption? = null,
    val accountCode: String = "1200",
    val isDebit: Boolean = true,
    val amountStr: String = "",
    val description: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchOpeningBalanceDialog(
    defaultDate: String,
    options: List<TafziliOption>,
    onDismiss: () -> Unit,
    onCreateNewParty: () -> Unit,
    onConfirm: (dateShamsi: String, memo: String, items: List<TafziliOpeningBalanceItem>) -> Unit
) {
    var dateStr by remember { mutableStateOf(defaultDate) }
    var memo by remember { mutableStateOf("سند مانده افتتاحیه اشخاص و تفصیلی شناور") }
    var nextRowUid by remember { mutableStateOf(2) }
    val rows = remember { mutableStateListOf(OpeningDraftRow(uid = 1)) }
    var pickerRowIndex by remember { mutableStateOf<Int?>(null) }

    val totalDebit = rows.filter { it.isDebit }.sumOf { ShamsiCalendar.parseAmount(it.amountStr) }
    val totalCredit = rows.filter { !it.isDebit }.sumOf { ShamsiCalendar.parseAmount(it.amountStr) }
    val netDiff = totalDebit - totalCredit
    val validItems = rows.mapNotNull { r ->
        val opt = r.tafzili ?: return@mapNotNull null
        val amt = ShamsiCalendar.parseAmount(r.amountStr)
        if (amt <= 0.0) null
        else TafziliOpeningBalanceItem(
            tafziliId = opt.id,
            tafziliType = opt.type,
            tafziliName = opt.name,
            accountCode = r.accountCode,
            isDebit = r.isDebit,
            amount = amt,
            description = r.description.trim()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت گروهی مانده افتتاحیه اشخاص") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "مانده بدهکار یا بستانکار ابتدای دوره هر شخص را وارد کنید؛ مابه‌التفاوت تراز به‌صورت خودکار در مقابل حساب ۳۴۰۰ (مانده افتتاحیه) ثبت می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ShamsiDateField(
                    value = dateStr,
                    label = "تاریخ سند افتتاحیه (شمسی)",
                    onDateSelected = { dateStr = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("شرح سند افتتاحیه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                rows.forEachIndexed { idx, row ->
                    var expAcct by remember(row.uid) { mutableStateOf(false) }
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ShamsiCalendar.toPersianDigits("ردیف ${idx + 1}"), fontWeight = FontWeight.Bold)
                                if (rows.size > 1) {
                                    IconButton(onClick = { rows.removeAt(idx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف ردیف", tint = FailCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { pickerRowIndex = idx },
                                modifier = Modifier.fillMaxWidth().testTag("opening_pick_tafzili_$idx")
                            ) {
                                Text(row.tafzili?.let { "${it.name} (${it.typeLabelFa()})" } ?: "انتخاب شخص / طرف حساب *")
                            }
                            ExposedDropdownMenuBox(expanded = expAcct, onExpandedChange = { expAcct = it }) {
                                OutlinedTextField(
                                    value = "${row.accountCode} - ${DefaultTemplates.accountName(row.accountCode)}",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("سرفصل حساب") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAcct) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = expAcct, onDismissRequest = { expAcct = false }) {
                                    DefaultTemplates.chartOfAccounts.filter { it.code != "3400" }.forEach { a ->
                                        DropdownMenuItem(
                                            text = { Text("${a.code} - ${a.name}") },
                                            onClick = {
                                                rows[idx] = row.copy(accountCode = a.code)
                                                expAcct = false
                                            }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = row.isDebit,
                                    onClick = { rows[idx] = row.copy(isDebit = true) },
                                    label = { Text("مانده بدهکار") }
                                )
                                FilterChip(
                                    selected = !row.isDebit,
                                    onClick = { rows[idx] = row.copy(isDebit = false) },
                                    label = { Text("مانده بستانکار") }
                                )
                            }
                            OutlinedTextField(
                                value = row.amountStr,
                                onValueChange = { rows[idx] = row.copy(amountStr = ShamsiCalendar.stripNumericSeparators(it)) },
                                label = { Text("مبلغ مانده (ریال)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                visualTransformation = ThousandSeparatorVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { rows.add(OpeningDraftRow(uid = nextRowUid++)) },
                    modifier = Modifier.fillMaxWidth().testTag("opening_add_row_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن ردیف شخص دیگر")
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("تراز خودکار در مقابل حساب ۳۴۰۰ (مانده افتتاحیه):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Text(
                            if (abs(netDiff) < 1.0) "ردیف‌ها بدون نیاز به مابه‌التفاوت متوازن هستند."
                            else if (netDiff > 0) "ردیف بستانکار ۳۴۰۰ به مبلغ ${ShamsiCalendar.formatRial(netDiff)} اضافه می‌شود."
                            else "ردیف بدهکار ۳۴۰۰ به مبلغ ${ShamsiCalendar.formatRial(-netDiff)} اضافه می‌شود.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = validItems.isNotEmpty(),
                onClick = { onConfirm(dateStr, memo, validItems) },
                modifier = Modifier.testTag("opening_submit_btn")
            ) { Text("ثبت سند افتتاحیه") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )

    pickerRowIndex?.let { idx ->
        TafziliPickerDialog(
            options = options,
            selectedId = rows.getOrNull(idx)?.tafzili?.id.orEmpty(),
            onDismiss = { pickerRowIndex = null },
            onCreateNewParty = {
                pickerRowIndex = null
                onCreateNewParty()
            },
            onSelect = { opt ->
                if (idx in rows.indices) rows[idx] = rows[idx].copy(tafzili = opt)
                pickerRowIndex = null
            }
        )
    }
}

@Composable
fun TafziliStatementDialog(
    workspaceName: String,
    tafziliId: String,
    tafziliName: String,
    tafziliType: String,
    journals: List<JournalEntry>,
    cases: List<InspectionCase> = emptyList(),
    initialAccountFilter: String = "",
    missingClientCases: List<InspectionCase> = emptyList(),
    onRepairMissingInvoices: ((List<InspectionCase>) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val typeLabel = safeEnumOf(tafziliType, TafziliPartyType.OTHER).labelFa
    val statementRows = remember(journals, tafziliId, initialAccountFilter, cases) {
        computeTafziliStatement(journals, tafziliId, accountCodeFilter = initialAccountFilter, cases = cases)
    }
    val totalDebit = statementRows.sumOf { it.debit }
    val totalCredit = statementRows.sumOf { it.credit }
    val net = totalDebit - totalCredit

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("گردش حساب: $tafziliName")
                Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("جمع بدهکار: ${ShamsiCalendar.formatRial(totalDebit)}", style = MaterialTheme.typography.bodySmall)
                        Text("جمع بستانکار: ${ShamsiCalendar.formatRial(totalCredit)}", style = MaterialTheme.typography.bodySmall)
                        val balStatus = when {
                            abs(net) < 1.0 -> "تسویه"
                            net > 0.0 -> "بدهکار"
                            else -> "بستانکار"
                        }
                        val balColor = when {
                            abs(net) < 1.0 -> PassEmerald
                            net > 0.0 -> MaterialTheme.colorScheme.primary
                            tafziliType.equals("CLIENT", ignoreCase = true) && missingClientCases.isNotEmpty() -> FailCrimson
                            tafziliType.equals("CLIENT", ignoreCase = true) -> AmberSecondary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                        Text(
                            "مانده نهایی ($balStatus): ${ShamsiCalendar.formatRial(abs(net))}",
                            fontWeight = FontWeight.Bold,
                            color = balColor
                        )
                    }
                }
                if (tafziliType.equals("CLIENT", ignoreCase = true) && (net < -1.0 || missingClientCases.isNotEmpty())) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AmberSecondary.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (missingClientCases.isNotEmpty()) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("علت مغایرت: برای ${missingClientCases.size} پرونده این مشتری، سند صدور فاکتور در دفتر روزنامه ثبت نشده است."),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                missingClientCases.take(5).forEach { c ->
                                    Text(
                                        ShamsiCalendar.toPersianDigits("• ${c.caseNo}: ${ShamsiCalendar.formatRial(c.totalAmount())}"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (onRepairMissingInvoices != null) {
                                    Button(
                                        onClick = { onRepairMissingInvoices(missingClientCases) },
                                        modifier = Modifier.padding(top = 4.dp).testTag("tafzili_dialog_repair_missing_btn")
                                    ) {
                                        Text("ثبت سند فاکتورهای جامانده")
                                    }
                                }
                            } else {
                                Text(
                                    "مانده بستانکار برای کارفرما معمولاً نشان‌دهنده پیش‌دریافت (واریز پیش از صدور سند فاکتور) است.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                if (statementRows.isEmpty()) {
                    Text("تراکنشی در دفتر روزنامه برای این شخص یافت نشد.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(statementRows) { row ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("سند #${row.entryNo} • ${row.dateShamsi}"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${row.accountCode} ${row.accountName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                val desc = listOf(row.memo, row.lineDescription).filter { it.isNotBlank() }.distinct().joinToString(" — ")
                                if (desc.isNotBlank()) {
                                    Text(desc, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "بدهکار: ${ShamsiCalendar.formatRial(row.debit, "")} | بستانکار: ${ShamsiCalendar.formatRial(row.credit, "")}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    val runTag = if (abs(row.runningBalance) < 1.0) "تسویه" else if (row.runningBalance > 0) "بد" else "بس"
                                    Text(
                                        "${ShamsiCalendar.formatRial(abs(row.runningBalance), "")} ($runTag)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = statementRows.isNotEmpty(),
                onClick = {
                    TaxComplianceExporter.exportTafziliStatementCsv(
                        context = context,
                        workspaceName = workspaceName,
                        partyName = tafziliName,
                        partyTypeLabel = typeLabel,
                        rows = statementRows
                    )
                },
                modifier = Modifier.testTag("tafzili_statement_export_csv_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("خروجی CSV")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

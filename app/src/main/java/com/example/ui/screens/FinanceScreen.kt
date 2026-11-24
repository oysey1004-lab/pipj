package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountingRepository
import com.example.data.DefaultTemplates
import com.example.model.ChequeDirection
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.CostCenter
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.PettyCashTx
import com.example.model.PettyCashType
import com.example.model.PurchaseInvoice
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ExcelHelper
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel

@Composable
fun FinanceScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    staff: List<StaffMember>,
    pettyCash: List<PettyCashTx>,
    journals: List<JournalEntry>,
    cheques: List<ChequeItem>,
    suppliers: List<Supplier>,
    purchases: List<PurchaseInvoice>
) {
    if (!viewModel.isFinanceUser) {
        FieldPettyCashOnlyView(
            viewModel = viewModel,
            staff = staff,
            pettyCash = pettyCash
        )
        return
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "خلاصه و مراکز هزینه",
        "دفتر روزنامه",
        "تراز و صورت‌های مالی",
        "چک‌ها",
        "تأمین‌کنندگان و خرید",
        "تنخواه و بستن سال"
    )
    val summary = remember(journals) { AccountingRepository.computeFinancialSummary(journals) }
    val trialBalance = remember(journals) { AccountingRepository.computeTrialBalance(journals) }

    var showManualJournal by remember { mutableStateOf(false) }
    var showNewCheque by remember { mutableStateOf(false) }
    var showNewSupplier by remember { mutableStateOf(false) }
    var showNewPurchase by remember { mutableStateOf(false) }
    var showNewPettyCash by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        when (selectedTab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تصویر کلی مالی شرکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بانک و صندوق (۱۱۰۰): ${ShamsiCalendar.formatRial(summary.bankBalance)}")
                            Text("حساب‌های دریافتنی (۱۲۰۰): ${ShamsiCalendar.formatRial(summary.receivables)}")
                            Text("اسناد دریافتنی (۱۳۰۰): ${ShamsiCalendar.formatRial(summary.receivablesCheques)}")
                            Text("بدهی به کارشناسان (۲۱۰۰): ${ShamsiCalendar.formatRial(summary.staffPayable)}")
                            Text("مالیات ارزش افزوده قابل پرداخت (خالص ۲۳۰۰-۱۴۰۰): ${ShamsiCalendar.formatRial(summary.vatPayable)}")
                            Text("سود خالص کل: ${ShamsiCalendar.formatRial(summary.netProfit)}", fontWeight = FontWeight.Bold, color = if (summary.netProfit >= 0) PassEmerald else FailCrimson)
                        }
                    }
                }
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تفکیک سود و زیان مراکز هزینه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بازرسی ایمنی — درآمد: ${ShamsiCalendar.formatRial(summary.inspectionRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.inspectionExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.inspectionRevenue - summary.inspectionExpenses)}")
                            Text("دوره‌های آموزشی — درآمد: ${ShamsiCalendar.formatRial(summary.trainingRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.trainingExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.trainingRevenue - summary.trainingExpenses)}")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { showManualJournal = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت سند دستی")
                        }
                        OutlinedButton(
                            onClick = { ExcelHelper.exportFinancialAndCasesWorkbook(context, cases, courses, journals) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خروجی Excel")
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(onClick = { showManualJournal = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت سند حسابداری جدید")
                    }
                }
                if (journals.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.AccountBalance, "دفتر روزنامه خالی است", "اسناد فروش، دریافت، کارمزد و هزینه‌ها به‌صورت خودکار اینجا ثبت می‌شوند.") }
                } else {
                    items(journals.sortedByDescending { it.entryNo }, key = { it.id }) { j ->
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("سند #${j.entryNo} • ${j.dateShamsi}"),
                                        fontWeight = FontWeight.Bold,
                                        color = if (j.voided) FailCrimson else MaterialTheme.colorScheme.primary
                                    )
                                    if (!j.voided && !j.closingEntry) {
                                        OutlinedButton(onClick = { viewModel.voidJournal(j) }) {
                                            Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("برگشت/ابطال")
                                        }
                                    } else if (j.voided) {
                                        Text("ابطال‌شده", color = FailCrimson, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text("${j.memo} (${j.costCenterEnum().labelFa})", style = MaterialTheme.typography.bodyMedium)
                                j.lines.forEach { l ->
                                    Text(
                                        "• ${l.accountCode} ${DefaultTemplates.accountName(l.accountCode)} — بدهکار: ${ShamsiCalendar.formatRial(l.debit, "")} | بستانکار: ${ShamsiCalendar.formatRial(l.credit, "")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ترازنامه خلاصه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("جمع دارایی‌ها: ${ShamsiCalendar.formatRial(summary.totalAssets)}")
                            Text("جمع بدهی‌ها: ${ShamsiCalendar.formatRial(summary.totalLiabilities)}")
                            Text("جمع حقوق صاحبان سهام: ${ShamsiCalendar.formatRial(summary.totalEquity)}")
                        }
                    }
                }
                item { Text("تراز آزمایشی کل حساب‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(trialBalance, key = { it.code }) { row ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${row.code} — ${row.name}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "گردش بدهکار: ${ShamsiCalendar.formatRial(row.totalDebit, "")} | بستانکار: ${ShamsiCalendar.formatRial(row.totalCredit, "")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(ShamsiCalendar.formatRial(row.netBalance), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            3 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(onClick = { showNewCheque = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت چک دریافتی / پرداختی جدید")
                    }
                }
                items(cheques.sortedBy { it.dueDateShamsi }, key = { it.id }) { ch ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ch.directionEnum().labelFa} • چک ${ch.chequeNo}", fontWeight = FontWeight.Bold)
                                Text(ch.statusEnum().labelFa, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                            Text("طرف حساب: ${ch.partyName} | سررسید: ${ShamsiCalendar.toPersianDigits(ch.dueDateShamsi)} | مبلغ: ${ShamsiCalendar.formatRial(ch.amount)}")
                            if (ch.statusEnum() == ChequeStatus.PENDING) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { viewModel.changeChequeStatus(ch, ChequeStatus.CASHED) }) { Text("وصول / پاس") }
                                    OutlinedButton(onClick = { viewModel.changeChequeStatus(ch, ChequeStatus.BOUNCED) }) { Text("برگشت") }
                                    if (ch.directionEnum() == ChequeDirection.IN) {
                                        OutlinedButton(onClick = { viewModel.changeChequeStatus(ch, ChequeStatus.ENDORSED, "تأمین‌کننده") }) { Text("خرج چک") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showNewSupplier = true }, modifier = Modifier.weight(1f)) { Text("تأمین‌کننده جدید") }
                        Button(onClick = { showNewPurchase = true }, enabled = suppliers.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("ثبت فاکتور خرید") }
                    }
                }
                items(purchases.sortedByDescending { it.dateShamsi }, key = { it.id }) { p ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${p.supplierName} • فاکتور ${p.invoiceNo.ifBlank { "-" }}", fontWeight = FontWeight.Bold)
                            Text("تاریخ: ${ShamsiCalendar.toPersianDigits(p.dateShamsi)} | حساب: ${DefaultTemplates.accountName(p.accountCode)} (${p.costCenter})")
                            Text("مبلغ: ${ShamsiCalendar.formatRial(p.amount)} + مالیات ورودی: ${ShamsiCalendar.formatRial(p.vatAmount)} = ${ShamsiCalendar.formatRial(p.totalAmount())}")
                        }
                    }
                }
            }

            5 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(onClick = { showNewPettyCash = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت پرداخت / تسویه تنخواه کارشناس")
                    }
                }
                items(pettyCash.sortedByDescending { it.dateShamsi }, key = { it.id }) { tx ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tx.staffName} — ${tx.typeEnum().labelFa}", fontWeight = FontWeight.Bold)
                                Text("${tx.description} (${ShamsiCalendar.toPersianDigits(tx.dateShamsi)})", style = MaterialTheme.typography.bodyMedium)
                                Text(ShamsiCalendar.formatRial(tx.amount), color = MaterialTheme.colorScheme.primary)
                            }
                            if (!tx.approved) {
                                Button(onClick = { viewModel.approvePettyCashExpense(tx) }) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تأیید و سند")
                                }
                            } else {
                                Text("تأییدشده ✓", color = PassEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (viewModel.isAdmin) {
                    item {
                        var lockDate by remember { mutableStateOf(workspace.lockDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() }) }
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = AmberSecondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("بستن سال مالی و قفل دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "تمام حساب‌های درآمد و هزینه به سود و زیان انباشته (۳۳۰۰) بسته شده و ثبت سند قبل از تاریخ قفل مسدود می‌شود.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                OutlinedTextField(value = lockDate, onValueChange = { lockDate = it }, label = { Text("تاریخ اختتامیه (شمسی)") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { viewModel.closeFiscalYear(lockDate) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("بستن سال مالی و قفل دوره")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualJournal) {
        ManualJournalDialog(onDismiss = { showManualJournal = false }) { memo, cc, debit, credit, amt, date ->
            viewModel.postManualJournal(memo, cc, debit, credit, amt, date)
            showManualJournal = false
        }
    }
    if (showNewCheque) {
        NewChequeDialog(onDismiss = { showNewCheque = false }) { dir, no, party, amt, due ->
            viewModel.createCheque(dir, no, party, amt, due)
            showNewCheque = false
        }
    }
    if (showNewSupplier) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewSupplier = false },
            title = { Text("تأمین‌کننده جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام تأمین‌کننده / فروشنده") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = { viewModel.saveSupplier(name, phone); showNewSupplier = false }) { Text("ثبت") }
            },
            dismissButton = { OutlinedButton(onClick = { showNewSupplier = false }) { Text("انصراف") } }
        )
    }
    if (showNewPurchase && suppliers.isNotEmpty()) {
        NewPurchaseDialog(suppliers = suppliers, onDismiss = { showNewPurchase = false }) { sup, invNo, acc, cc, amt, vat, paid ->
            viewModel.recordPurchase(sup, invNo, acc, cc, amt, vat, paid)
            showNewPurchase = false
        }
    }
    if (showNewPettyCash && staff.isNotEmpty()) {
        PettyCashSubmitDialog(staff = staff, allowAdvance = true, onDismiss = { showNewPettyCash = false }) { st, tp, amt, desc ->
            viewModel.submitPettyCash(st, tp, amt, desc)
            showNewPettyCash = false
        }
    }
}

@Composable
private fun FieldPettyCashOnlyView(
    viewModel: MainAppViewModel,
    staff: List<StaffMember>,
    pettyCash: List<PettyCashTx>
) {
    var showSubmit by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تنخواه و هزینه‌های میدانی من", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Button(onClick = { showSubmit = true }, enabled = staff.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("ثبت هزینه میدانی (ایاب‌ذهاب / ملزومات)")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(pettyCash.sortedByDescending { it.dateShamsi }, key = { it.id }) { tx ->
                Card(shape = MaterialTheme.shapes.small) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tx.staffName} • ${tx.typeEnum().labelFa}", fontWeight = FontWeight.Bold)
                            Text(tx.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(ShamsiCalendar.formatRial(tx.amount), fontWeight = FontWeight.Bold)
                            Text(if (tx.approved) "تأییدشده" else "در انتظار مالی", style = MaterialTheme.typography.labelSmall, color = if (tx.approved) PassEmerald else AmberSecondary)
                        }
                    }
                }
            }
        }
    }
    if (showSubmit && staff.isNotEmpty()) {
        PettyCashSubmitDialog(staff = staff, allowAdvance = false, onDismiss = { showSubmit = false }) { st, tp, amt, desc ->
            viewModel.submitPettyCash(st, tp, amt, desc)
            showSubmit = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualJournalDialog(
    onDismiss: () -> Unit,
    onSave: (String, CostCenter, String, String, Double, String) -> Unit
) {
    var memo by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(ShamsiCalendar.todayShamsi()) }
    var debitAcc by remember { mutableStateOf("5300") }
    var creditAcc by remember { mutableStateOf("1100") }
    var cc by remember { mutableStateOf(CostCenter.GENERAL) }
    var expD by remember { mutableStateOf(false) }
    var expC by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت سند حسابداری") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = memo, onValueChange = { memo = it }, label = { Text("شرح سند") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateStr, onValueChange = { dateStr = it }, label = { Text("تاریخ (شمسی)") }, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = expD, onExpandedChange = { expD = it }) {
                    OutlinedTextField(value = "$debitAcc - ${DefaultTemplates.accountName(debitAcc)}", onValueChange = {}, readOnly = true, label = { Text("حساب بدهکار") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expD) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = expD, onDismissRequest = { expD = false }) {
                        DefaultTemplates.chartOfAccounts.forEach { a -> DropdownMenuItem(text = { Text("${a.code} - ${a.name}") }, onClick = { debitAcc = a.code; expD = false }) }
                    }
                }
                ExposedDropdownMenuBox(expanded = expC, onExpandedChange = { expC = it }) {
                    OutlinedTextField(value = "$creditAcc - ${DefaultTemplates.accountName(creditAcc)}", onValueChange = {}, readOnly = true, label = { Text("حساب بستانکار") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expC) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = expC, onDismissRequest = { expC = false }) {
                        DefaultTemplates.chartOfAccounts.forEach { a -> DropdownMenuItem(text = { Text("${a.code} - ${a.name}") }, onClick = { creditAcc = a.code; expC = false }) }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = memo.isNotBlank() && ShamsiCalendar.parseAmount(amountStr) > 0, onClick = { onSave(memo, cc, debitAcc, creditAcc, ShamsiCalendar.parseAmount(amountStr), dateStr) }) { Text("ثبت سند") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun NewChequeDialog(onDismiss: () -> Unit, onSave: (ChequeDirection, String, String, Double, String) -> Unit) {
    var dir by remember { mutableStateOf(ChequeDirection.IN) }
    var no by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var amtStr by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(ShamsiCalendar.addDaysShamsi(ShamsiCalendar.todayShamsi(), 30)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت چک") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChequeDirection.entries.forEach { d ->
                        androidx.compose.material3.FilterChip(selected = dir == d, onClick = { dir = d }, label = { Text(d.labelFa) })
                    }
                }
                OutlinedTextField(value = no, onValueChange = { no = it }, label = { Text("شماره چک / صیادی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("طرف حساب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("تاریخ سررسید (شمسی)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = no.isNotBlank() && party.isNotBlank() && ShamsiCalendar.parseAmount(amtStr) > 0, onClick = { onSave(dir, no, party, ShamsiCalendar.parseAmount(amtStr), due) }) { Text("ثبت چک") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewPurchaseDialog(
    suppliers: List<Supplier>,
    onDismiss: () -> Unit,
    onSave: (Supplier, String, String, CostCenter, Double, Double, Boolean) -> Unit
) {
    var sup by remember { mutableStateOf(suppliers.first()) }
    var invNo by remember { mutableStateOf("") }
    var amtStr by remember { mutableStateOf("") }
    var vatStr by remember { mutableStateOf("0") }
    var paidNow by remember { mutableStateOf(true) }
    var expS by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت فاکتور خرید / هزینه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expS, onExpandedChange = { expS = it }) {
                    OutlinedTextField(value = sup.name, onValueChange = {}, readOnly = true, label = { Text("تأمین‌کننده") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expS) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = expS, onDismissRequest = { expS = false }) {
                        suppliers.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { sup = s; expS = false }) }
                    }
                }
                OutlinedTextField(value = invNo, onValueChange = { invNo = it }, label = { Text("شماره فاکتور") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("مبلغ خالص (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vatStr, onValueChange = { vatStr = it }, label = { Text("مالیات ورودی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = paidNow, onCheckedChange = { paidNow = it })
                    Text("پرداخت نقدی / بانکی در لحظه")
                }
            }
        },
        confirmButton = {
            Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0, onClick = { onSave(sup, invNo, "5200", CostCenter.GENERAL, ShamsiCalendar.parseAmount(amtStr), ShamsiCalendar.parseAmount(vatStr), paidNow) }) { Text("ثبت") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PettyCashSubmitDialog(
    staff: List<StaffMember>,
    allowAdvance: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffMember, PettyCashType, Double, String) -> Unit
) {
    var st by remember { mutableStateOf(staff.first()) }
    var tp by remember { mutableStateOf(if (allowAdvance) PettyCashType.ADVANCE else PettyCashType.EXPENSE) }
    var amtStr by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var expSt by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت تراکنش تنخواه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expSt, onExpandedChange = { expSt = it }) {
                    OutlinedTextField(value = st.name, onValueChange = {}, readOnly = true, label = { Text("کارشناس") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSt) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = expSt, onDismissRequest = { expSt = false }) {
                        staff.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { st = s; expSt = false }) }
                    }
                }
                if (allowAdvance) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PettyCashType.entries.forEach { t ->
                            androidx.compose.material3.FilterChip(selected = tp == t, onClick = { tp = t }, label = { Text(t.labelFa) })
                        }
                    }
                }
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح هزینه یا بابت") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0 && desc.isNotBlank(), onClick = { onSave(st, tp, ShamsiCalendar.parseAmount(amtStr), desc) }) { Text("ثبت") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.BankAccount
import com.example.model.ChequeDirection
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CostCenter
import com.example.model.FixedAsset
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.PayrollRun
import com.example.model.PettyCashTx
import com.example.model.PettyCashType
import com.example.model.ProgressStatement
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffLoan
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.computePartySubLedgers
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ExcelHelper
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel

@OptIn(ExperimentalLayoutApi::class)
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
    purchases: List<PurchaseInvoice>,
    contracts: List<ContractProject> = emptyList(),
    statementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
    subcontractStatementsMap: Map<String, List<SubcontractStatement>> = emptyMap(),
    clients: List<Client> = emptyList(),
    services: List<ServiceTemplate> = emptyList(),
    payrollRuns: List<PayrollRun> = emptyList(),
    bankAccounts: List<BankAccount> = emptyList(),
    fixedAssets: List<FixedAsset> = emptyList(),
    staffLoans: List<StaffLoan> = emptyList()
) {
    if (!viewModel.canAccessAccounting) {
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
        "تنخواه و بستن سال",
        "کارتکس اشخاص",
        "مالیاتی، بانک و انطباق"
    )
    val summary = remember(journals) { AccountingRepository.computeFinancialSummary(journals) }
    val trialBalance = remember(journals) { AccountingRepository.computeTrialBalance(journals) }

    var showVoidedJournals by remember { mutableStateOf(false) }
    var subLedgerFilter by remember { mutableIntStateOf(0) }
    var showManualJournal by remember { mutableStateOf(false) }
    var showNewCheque by remember { mutableStateOf(false) }
    var showNewSupplier by remember { mutableStateOf(false) }
    var showNewPurchase by remember { mutableStateOf(false) }
    var showNewPettyCash by remember { mutableStateOf(false) }

    var endorseTargetCheque by remember { mutableStateOf<ChequeItem?>(null) }
    var voidChequeTarget by remember { mutableStateOf<ChequeItem?>(null) }
    var deletePurchaseTarget by remember { mutableStateOf<PurchaseInvoice?>(null) }
    var reversePettyTarget by remember { mutableStateOf<PettyCashTx?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        when (selectedTab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تصویر کلی مالی شرکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بانک و صندوق (۱۱۰۰): ${ShamsiCalendar.formatRial(summary.bankBalance)}")
                            Text("حساب‌های دریافتنی و کارفرمایان (۱۲۰۰/۱۲۲۰): ${ShamsiCalendar.formatRial(summary.receivables)}")
                            Text("اسناد دریافتنی (۱۳۰۰): ${ShamsiCalendar.formatRial(summary.receivablesCheques)}")
                            Text("سپرده حسن انجام کار نزد کارفرما (۱۲۵۰): ${ShamsiCalendar.formatRial(summary.performanceRetentionHeld)}")
                            Text("سپرده بیمه ماده ۳۸ نزد کارفرما (۱۲۶۰): ${ShamsiCalendar.formatRial(summary.insuranceRetentionHeld)}")
                            Text("بدهی به کارشناسان (۲۱۰۰): ${ShamsiCalendar.formatRial(summary.staffPayable)}")
                            Text("حقوق و دستمزد پرداختنی (۲۱۲۰): ${ShamsiCalendar.formatRial(summary.salariesPayable)}")
                            Text("بدهی به پیمانکاران جزء (۲۲۵۰): ${ShamsiCalendar.formatRial(summary.subcontractorPayables)}")
                            Text("پیش‌دریافت پیمان‌ها (۲۲۶۰): ${ShamsiCalendar.formatRial(summary.prepaymentLiability)}")
                            Text("مالیات ارزش افزوده قابل پرداخت (خالص ۲۳۰۰-۱۴۰۰): ${ShamsiCalendar.formatRial(summary.vatPayable)}")
                            Text("سود خالص کل: ${ShamsiCalendar.formatRial(summary.netProfit)}", fontWeight = FontWeight.Bold, color = if (summary.netProfit >= 0) PassEmerald else FailCrimson)
                        }
                    }
                }
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تفکیک سود و زیان ۴ مرکز هزینه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بازرسی ایمنی — درآمد: ${ShamsiCalendar.formatRial(summary.inspectionRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.inspectionExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.inspectionRevenue - summary.inspectionExpenses)}")
                            Text("دوره‌های آموزشی — درآمد: ${ShamsiCalendar.formatRial(summary.trainingRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.trainingExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.trainingRevenue - summary.trainingExpenses)}")
                            Text("پیمانکاری و پروژه‌ها — درآمد: ${ShamsiCalendar.formatRial(summary.contractingRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.contractingExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.contractingRevenue - summary.contractingExpenses)}")
                            Text("عمومی و ستادی — درآمد: ${ShamsiCalendar.formatRial(summary.generalRevenue)} | هزینه: ${ShamsiCalendar.formatRial(summary.generalExpenses)} | سود: ${ShamsiCalendar.formatRial(summary.generalRevenue - summary.generalExpenses)}")
                        }
                    }
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(onClick = { showManualJournal = true }, modifier = Modifier.weight(1f).widthIn(min = 135.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت سند دستی")
                        }
                        OutlinedButton(
                            onClick = { ExcelHelper.exportFinancialAndCasesWorkbook(context, cases, courses, journals, workspaceName = workspace.name) },
                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خروجی Excel")
                        }
                    }
                }
            }

            1 -> {
                val visibleJournals = remember(journals, showVoidedJournals) {
                    journals.filter { showVoidedJournals || !it.voided }.sortedByDescending { it.entryNo }
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showManualJournal = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت سند حسابداری جدید")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("نمایش اسناد ابطالی در دفتر روزنامه", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = showVoidedJournals, onCheckedChange = { showVoidedJournals = it })
                            }
                        }
                    }
                    if (visibleJournals.isEmpty()) {
                        item { EmptyStateCard(Icons.Default.AccountBalance, "دفتر روزنامه خالی است", "اسناد فروش، دریافت، کارمزد و هزینه‌ها به‌صورت خودکار اینجا ثبت می‌شوند.") }
                    } else {
                        items(visibleJournals, key = { it.id }) { j ->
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
            }

            2 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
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
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(onClick = { viewModel.changeChequeStatus(ch, ChequeStatus.CASHED) }) { Text("وصول / پاس") }
                                    OutlinedButton(onClick = { viewModel.changeChequeStatus(ch, ChequeStatus.BOUNCED) }) { Text("برگشت") }
                                    if (ch.directionEnum() == ChequeDirection.IN) {
                                        OutlinedButton(onClick = { endorseTargetCheque = ch }) { Text("خرج چک") }
                                    }
                                    OutlinedButton(onClick = { voidChequeTarget = ch }) {
                                        Text("ابطال با سند", color = FailCrimson)
                                    }
                                }
                            } else if (ch.statusEnum() == ChequeStatus.VOID && viewModel.isAdmin) {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { viewModel.deleteCheque(ch) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = FailCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("حذف رکورد چک", color = FailCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(onClick = { showNewSupplier = true }, modifier = Modifier.weight(1f).widthIn(min = 135.dp)) { Text("تأمین‌کننده جدید") }
                        Button(onClick = { showNewPurchase = true }, enabled = suppliers.isNotEmpty(), modifier = Modifier.weight(1f).widthIn(min = 135.dp)) { Text("ثبت فاکتور خرید") }
                    }
                }
                items(purchases.sortedByDescending { it.dateShamsi }, key = { it.id }) { p ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${p.supplierName} • فاکتور ${p.invoiceNo.ifBlank { "-" }}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (viewModel.isAdmin) {
                                    IconButton(onClick = { deletePurchaseTarget = p }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف و برگشت سند خرید", tint = FailCrimson)
                                    }
                                }
                            }
                            Text("تاریخ: ${ShamsiCalendar.toPersianDigits(p.dateShamsi)} | حساب: ${DefaultTemplates.accountName(p.accountCode)} (${p.costCenter})")
                            Text("مبلغ: ${ShamsiCalendar.formatRial(p.amount)} + مالیات ورودی: ${ShamsiCalendar.formatRial(p.vatAmount)} = ${ShamsiCalendar.formatRial(p.totalAmount())}")
                            val flags = buildList {
                                add(if (p.officialInvoice) "فاکتور رسمی" else "غیررسمی")
                                if (p.vatCreditEligible && p.vatAmount > 0.0) add("اعتبار مالیاتی ۱۴۰۰")
                                if (p.withholdingTaxAmount > 0.0) add("تکلیفی ۲۳۲۰: ${ShamsiCalendar.formatRial(p.withholdingTaxAmount)}")
                                if (p.description.isNotBlank()) add(p.description)
                            }.joinToString(" • ")
                            Text(flags, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            5 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!tx.approved) {
                                    Button(onClick = { viewModel.approvePettyCashExpense(tx) }) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تأیید و سند")
                                    }
                                } else {
                                    Text("تأییدشده ✓", color = PassEmerald, fontWeight = FontWeight.Bold)
                                }
                                if (!tx.approved || viewModel.isAdmin) {
                                    IconButton(onClick = { reversePettyTarget = tx }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف / برگشت سند تنخواه", tint = FailCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
                if (viewModel.isAdmin) {
                    item {
                        var lockDate by remember(workspace.lockDateShamsi) {
                            mutableStateOf(workspace.lockDateShamsi.ifBlank { viewModel.effectiveDateShamsi() })
                        }
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = AmberSecondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("بستن سال مالی و قفل دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (workspace.lockDateShamsi.isNotBlank()) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."),
                                        color = AmberSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "تمام حساب‌های درآمد و هزینه به سود و زیان انباشته (۳۳۰۰) بسته شده و ثبت سند قبل از تاریخ قفل مسدود می‌شود.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                ShamsiDateField(
                                    value = lockDate,
                                    label = "تاریخ اختتامیه (شمسی)",
                                    onDateSelected = { lockDate = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = { viewModel.closeFiscalYear(lockDate) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("بستن سال مالی و قفل دوره")
                                }
                                if (workspace.lockDateShamsi.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { viewModel.unlockFiscalPeriod() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("باز کردن قفل دوره مالی")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            6 -> SubLedgersTab(
                subLedgerFilter = subLedgerFilter,
                onFilterChange = { subLedgerFilter = it },
                cases = cases,
                courses = courses,
                contracts = contracts,
                statementsMap = statementsMap,
                subcontractStatementsMap = subcontractStatementsMap,
                clients = clients,
                staff = staff,
                pettyCash = pettyCash,
                suppliers = suppliers,
                purchases = purchases,
                payrollRuns = payrollRuns,
                staffLoans = staffLoans
            )

            7 -> TaxAndComplianceTab(
                viewModel = viewModel,
                workspace = workspace,
                cases = cases,
                courses = courses,
                contracts = contracts,
                statementsMap = statementsMap,
                clients = clients,
                services = services,
                suppliers = suppliers,
                purchases = purchases,
                staff = staff,
                payrollRuns = payrollRuns,
                journals = journals,
                bankAccounts = bankAccounts,
                fixedAssets = fixedAssets
            )
        }
    }

    if (showManualJournal) {
        ManualJournalDialog(
            defaultDate = viewModel.effectiveDateShamsi(),
            contracts = contracts,
            onDismiss = { showManualJournal = false }
        ) { memo, cc, debit, credit, amt, date, contractId, contractCode ->
            viewModel.postManualJournal(memo, cc, debit, credit, amt, date, contractId, contractCode)
            showManualJournal = false
        }
    }
    if (showNewCheque) {
        NewChequeDialog(
            defaultDueDate = ShamsiCalendar.addDaysShamsi(viewModel.effectiveDateShamsi(), 30),
            onDismiss = { showNewCheque = false }
        ) { dir, no, party, amt, due ->
            viewModel.createCheque(dir, no, party, amt, due)
            showNewCheque = false
        }
    }
    if (showNewSupplier) {
        SupplierTaxEditorDialog(
            onDismiss = { showNewSupplier = false },
            onSave = { sup ->
                viewModel.saveSupplier(sup)
                showNewSupplier = false
            }
        )
    }
    if (showNewPurchase && suppliers.isNotEmpty()) {
        NewPurchaseDialog(
            suppliers = suppliers,
            contracts = contracts,
            bankAccounts = bankAccounts,
            onDismiss = { showNewPurchase = false }
        ) { sup, invNo, acc, cc, amt, vat, paid, contractId, contractCode, official, vatCred, moadianId, wht, bankId, bankCode, desc ->
            viewModel.recordPurchase(
                supplier = sup,
                invoiceNo = invNo,
                accountCode = acc,
                costCenter = cc,
                amount = amt,
                vatAmount = vat,
                paidNow = paid,
                contractId = contractId,
                contractCode = contractCode,
                officialInvoice = official,
                vatCreditEligible = vatCred,
                moadianTaxId = moadianId,
                withholdingTaxAmount = wht,
                bankAccountId = bankId,
                bankAccountCode = bankCode,
                description = desc
            )
            showNewPurchase = false
        }
    }
    if (showNewPettyCash && staff.isNotEmpty()) {
        PettyCashSubmitDialog(staff = staff, allowAdvance = true, onDismiss = { showNewPettyCash = false }) { st, tp, amt, desc ->
            viewModel.submitPettyCash(st, tp, amt, desc)
            showNewPettyCash = false
        }
    }
    endorseTargetCheque?.let { chq ->
        var recipient by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { endorseTargetCheque = null },
            title = { Text("خرج چک شماره ${chq.chequeNo}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("نام گیرنده / تأمین‌کننده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = recipient.isNotBlank(),
                    onClick = {
                        viewModel.changeChequeStatus(chq, ChequeStatus.ENDORSED, recipient.trim())
                        endorseTargetCheque = null
                    }
                ) { Text("ثبت خرج چک") }
            },
            dismissButton = { TextButton(onClick = { endorseTargetCheque = null }) { Text("انصراف") } }
        )
    }
    voidChequeTarget?.let { chq ->
        AlertDialog(
            onDismissRequest = { voidChequeTarget = null },
            title = { Text("ابطال چک با سند معکوس") },
            text = { Text("آیا چک شماره ${chq.chequeNo} به مبلغ ${ShamsiCalendar.formatRial(chq.amount)} ابطال و سند برگشتی آن در دفتر روزنامه ثبت شود؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.voidChequeWithReversal(chq)
                        voidChequeTarget = null
                    }
                ) { Text("ابطال و ثبت سند") }
            },
            dismissButton = { TextButton(onClick = { voidChequeTarget = null }) { Text("انصراف") } }
        )
    }
    deletePurchaseTarget?.let { pur ->
        AlertDialog(
            onDismissRequest = { deletePurchaseTarget = null },
            title = { Text("حذف فاکتور خرید و برگشت سند") },
            text = { Text("آیا فاکتور خرید از ${pur.supplierName} به مبلغ ${ShamsiCalendar.formatRial(pur.totalAmount())} حذف شده و سند برگشتی صادر شود؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.voidPurchaseAndDelete(pur)
                        deletePurchaseTarget = null
                    }
                ) { Text("حذف و ثبت سند برگشتی") }
            },
            dismissButton = { TextButton(onClick = { deletePurchaseTarget = null }) { Text("انصراف") } }
        )
    }
    reversePettyTarget?.let { tx ->
        AlertDialog(
            onDismissRequest = { reversePettyTarget = null },
            title = { Text("حذف / برگشت تراکنش تنخواه") },
            text = {
                Text(
                    if (tx.approved) "این تراکنش تنخواه تایید و سند شده است. با تأیید، سند معکوس در دفتر روزنامه ثبت و رکورد حذف می‌شود."
                    else "آیا درخواست تنخواه ${tx.staffName} به مبلغ ${ShamsiCalendar.formatRial(tx.amount)} حذف شود؟"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.reverseOrDeletePettyCash(tx)
                        reversePettyTarget = null
                    }
                ) { Text(if (tx.approved) "برگشت سند و حذف" else "حذف") }
            },
            dismissButton = { TextButton(onClick = { reversePettyTarget = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun SubLedgersTab(
    subLedgerFilter: Int,
    onFilterChange: (Int) -> Unit,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    contracts: List<ContractProject>,
    statementsMap: Map<String, List<ProgressStatement>>,
    subcontractStatementsMap: Map<String, List<SubcontractStatement>>,
    clients: List<Client>,
    staff: List<StaffMember>,
    pettyCash: List<PettyCashTx>,
    suppliers: List<Supplier>,
    purchases: List<PurchaseInvoice>,
    payrollRuns: List<PayrollRun>,
    staffLoans: List<StaffLoan>
) {
    val deletedSummaries = remember(staff, cases, courses, pettyCash) {
        StaffSelector.collectDeletedStaffSummaries(staff, cases, courses, pettyCash)
    }
    val subLedgers = remember(
        cases, courses, contracts, statementsMap, subcontractStatementsMap,
        clients, suppliers, purchases, staff, pettyCash, payrollRuns, staffLoans
    ) {
        computePartySubLedgers(
            cases = cases,
            courses = courses,
            contracts = contracts,
            statementsByContract = statementsMap,
            clients = clients,
            suppliers = suppliers,
            purchases = purchases,
            subcontractStatements = subcontractStatementsMap.values.flatten(),
            staff = staff,
            pettyCash = pettyCash,
            payrollRuns = payrollRuns,
            staffLoans = staffLoans
        )
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = subLedgerFilter == 0, onClick = { onFilterChange(0) }, label = { Text("کارتکس کارفرمایان") })
                FilterChip(selected = subLedgerFilter == 1, onClick = { onFilterChange(1) }, label = { Text("کارشناسان و مدرسین") })
                FilterChip(selected = subLedgerFilter == 2, onClick = { onFilterChange(2) }, label = { Text("تأمین‌کنندگان") })
                FilterChip(selected = subLedgerFilter == 3, onClick = { onFilterChange(3) }, label = { Text("تراز تفصیلی اشخاص (${subLedgers.size})") })
            }
        }
        when (subLedgerFilter) {
            0 -> {
                data class ClientBillEntry(val total: Double, val paid: Double)
                val entriesByClient = mutableMapOf<String, MutableList<ClientBillEntry>>()
                cases.filter { it.stage >= 1 }.forEach { c ->
                    val key = c.clientName.ifBlank { "سایر کارفرمایان" }
                    entriesByClient.getOrPut(key) { mutableListOf() }
                        .add(ClientBillEntry(c.totalAmount(), c.paidAmount))
                }
                courses.forEach { crs ->
                    crs.allInvoices()
                        .filter { it.invoiceStage >= 1 && it.totalAmount() > 0.0 }
                        .forEach { inv ->
                            val key = inv.partyName.ifBlank { "دوره ${crs.title}" }
                            entriesByClient.getOrPut(key) { mutableListOf() }
                                .add(ClientBillEntry(inv.totalAmount(), inv.paidAmount))
                        }
                }
                if (entriesByClient.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.People, "صورت‌حساب کارفرمایی وجود ندارد", "پس از تایید فاکتور پرونده‌ها یا دوره‌های آموزشی، مانده حساب هر کارفرما اینجا نمایش داده می‌شود.") }
                } else {
                    entriesByClient.forEach { (clientName, list) ->
                        val billed = list.sumOf { it.total }
                        val paid = list.sumOf { it.paid }
                        val due = (billed - paid).coerceAtLeast(0.0)
                        item(key = "cl_$clientName") {
                            Card(shape = MaterialTheme.shapes.small) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(clientName, fontWeight = FontWeight.Bold)
                                    Text(
                                        ShamsiCalendar.toPersianDigits("تعداد فاکتور: ${list.size}  |  جمع کل: ${ShamsiCalendar.formatRial(billed)}"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "دریافتی: ${ShamsiCalendar.formatRial(paid)}  |  مانده بدهی: ${ShamsiCalendar.formatRial(due)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (due > 0) FailCrimson else PassEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (staff.isEmpty() && deletedSummaries.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.People, "پرسنلی ثبت نشده است", "کارشناسان و مدرسین را از بخش مدیریت پرسنل تعریف کنید.") }
                } else {
                    items(staff, key = { "st_${it.id}" }) { st ->
                        val comm = cases.filter { it.expertId == st.id }.sumOf { it.commissionAmount }
                        val instFee = courses.filter { it.instructorId == st.id }.sumOf { it.instructorFee }
                        val adv = pettyCash.filter { it.staffId == st.id && it.approved && it.typeEnum() == PettyCashType.ADVANCE }.sumOf { it.amount }
                        val exp = pettyCash.filter { it.staffId == st.id && it.approved && it.typeEnum() == PettyCashType.EXPENSE }.sumOf { it.amount }
                        val set = pettyCash.filter { it.staffId == st.id && it.approved && it.typeEnum() == PettyCashType.SETTLEMENT }.sumOf { it.amount }
                        val pettyRemain = adv - exp - set
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "${st.name} (${st.rolesLabelFa(compact = true)})${if (!st.active) " • غیرفعال" else ""}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("کارمزد بازرسی: ${ShamsiCalendar.formatRial(comm)}  |  حق‌التدریس: ${ShamsiCalendar.formatRial(instFee)}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "مانده تنخواه نزد کارشناس: ${ShamsiCalendar.formatRial(pettyRemain)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (pettyRemain > 0) AmberSecondary else PassEmerald
                                )
                            }
                        }
                    }
                    items(deletedSummaries, key = { "del_st_${it.staffId}" }) { summary ->
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${summary.displayName} (حذف‌شده از پرسنل)", fontWeight = FontWeight.Bold)
                                Text(
                                    "کارمزد بازرسی: ${ShamsiCalendar.formatRial(summary.inspectionCommission)}  |  حق‌التدریس: ${ShamsiCalendar.formatRial(summary.instructorFee)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "مانده تنخواه تاریخی: ${ShamsiCalendar.formatRial(summary.pettyCashRemaining)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (summary.pettyCashRemaining > 0) AmberSecondary else PassEmerald
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                if (suppliers.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.People, "تأمین‌کننده‌ای ثبت نشده است", "از تب تأمین‌کنندگان و خرید، فروشندگان را ثبت کنید.") }
                } else {
                    val allSubStmts = subcontractStatementsMap.values.flatten()
                    items(suppliers, key = { "sup_${it.id}" }) { sup ->
                        val supPurchases = purchases.filter { it.supplierId == sup.id || it.supplierName == sup.name }
                        val supSubStmts = allSubStmts.filter { it.supplierId == sup.id || it.supplierName == sup.name }
                        val total = supPurchases.sumOf { it.totalAmount() } + supSubStmts.sumOf { it.netPayable }
                        val paid = supPurchases.sumOf { it.paidAmount } + supSubStmts.sumOf { it.paidAmount }
                        val due = (total - paid).coerceAtLeast(0.0)
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${sup.name} (${sup.phone.ifBlank { "-" }})", fontWeight = FontWeight.Bold)
                                Text(
                                    ShamsiCalendar.toPersianDigits("تعداد فاکتور/صورت‌وضعیت: ${supPurchases.size + supSubStmts.size} | جمع خرید/پیمان: ${ShamsiCalendar.formatRial(total)}"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "پرداختی: ${ShamsiCalendar.formatRial(paid)} | مانده بستانکاری فروشنده: ${ShamsiCalendar.formatRial(due)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (due > 0) FailCrimson else PassEmerald
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                if (subLedgers.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.People, "گردش تفصیلی اشخاص خالی است", "پس از صدور فاکتور، صورت‌وضعیت پیمانی، خرید یا وام پرسنلی، مانده تفصیلی اینجا نمایش داده می‌شود.") }
                } else {
                    items(subLedgers, key = { "${it.partyType}_${it.partyId}" }) { row ->
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${row.partyName} (${row.partyType})", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(row.nationalOrEcoCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "بدهکار: ${ShamsiCalendar.formatRial(row.totalDebit, "")} | بستانکار: ${ShamsiCalendar.formatRial(row.totalCredit, "")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${row.balanceLabelFa}: ${ShamsiCalendar.formatRial(kotlin.math.abs(row.netBalance))}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (row.netBalance >= 0) MaterialTheme.colorScheme.primary else FailCrimson
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldPettyCashOnlyView(
    viewModel: MainAppViewModel,
    staff: List<StaffMember>,
    pettyCash: List<PettyCashTx>
) {
    val myStaffIds = remember(staff, viewModel.currentUserId) {
        staff.filter { it.uid == viewModel.currentUserId }.map { it.id }.toSet()
    }
    val myPettyCash = remember(pettyCash, myStaffIds, viewModel.currentUserId) {
        pettyCash.filter {
            it.createdByUid == viewModel.currentUserId || it.staffId in myStaffIds
        }.sortedByDescending { it.dateShamsi }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("تنخواه و هزینه‌های میدانی من", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                "پرداخت، ثبت اسناد هزینه میدانی و تسویه تنخواه توسط واحد مالی (حسابدار یا مدیرعامل) انجام و تایید می‌شود. در این بخش وضعیت تنخواه‌های ثبت‌شده برای شما نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
        if (myPettyCash.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.AccountBalance,
                title = "تراکنش تنخواهی برای شما ثبت نشده است",
                subtitle = "تنخواه‌های پرداختی یا هزینه‌های میدانی پس از ثبت توسط واحد مالی اینجا نمایش داده می‌شوند."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(myPettyCash, key = { it.id }) { tx ->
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
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManualJournalDialog(
    defaultDate: String,
    contracts: List<ContractProject>,
    onDismiss: () -> Unit,
    onSave: (String, CostCenter, String, String, Double, String, String, String) -> Unit
) {
    var memo by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(defaultDate) }
    var debitAcc by remember { mutableStateOf("5300") }
    var creditAcc by remember { mutableStateOf("1100") }
    var cc by remember { mutableStateOf(CostCenter.GENERAL) }
    var selectedContractId by remember { mutableStateOf("") }
    var expD by remember { mutableStateOf(false) }
    var expC by remember { mutableStateOf(false) }
    var expContract by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت سند حسابداری") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = memo, onValueChange = { memo = it }, label = { Text("شرح سند") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                ShamsiDateField(
                    value = dateStr,
                    label = "تاریخ (شمسی)",
                    onDateSelected = { dateStr = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("مرکز هزینه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CostCenter.entries.forEach { center ->
                        FilterChip(
                            selected = cc == center,
                            onClick = { cc = center },
                            label = { Text(center.labelFa) }
                        )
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
            Button(
                enabled = memo.isNotBlank() && ShamsiCalendar.parseAmount(amountStr) > 0,
                onClick = {
                    val linked = if (cc == CostCenter.CONTRACTING) contracts.firstOrNull { it.id == selectedContractId } else null
                    onSave(
                        memo, cc, debitAcc, creditAcc,
                        ShamsiCalendar.parseAmount(amountStr), dateStr,
                        linked?.id.orEmpty(), linked?.contractCode.orEmpty()
                    )
                }
            ) { Text("ثبت سند") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewChequeDialog(
    defaultDueDate: String,
    onDismiss: () -> Unit,
    onSave: (ChequeDirection, String, String, Double, String) -> Unit
) {
    var dir by remember { mutableStateOf(ChequeDirection.IN) }
    var no by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var amtStr by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(defaultDueDate) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت چک") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChequeDirection.entries.forEach { d ->
                        androidx.compose.material3.FilterChip(selected = dir == d, onClick = { dir = d }, label = { Text(d.labelFa) })
                    }
                }
                OutlinedTextField(value = no, onValueChange = { no = it }, label = { Text("شماره چک / صیادی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("طرف حساب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                ShamsiDateField(
                    value = due,
                    label = "تاریخ سررسید (شمسی)",
                    onDateSelected = { due = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = no.isNotBlank() && party.isNotBlank() && ShamsiCalendar.parseAmount(amtStr) > 0, onClick = { onSave(dir, no, party, ShamsiCalendar.parseAmount(amtStr), due) }) { Text("ثبت چک") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewPurchaseDialog(
    suppliers: List<Supplier>,
    contracts: List<ContractProject>,
    bankAccounts: List<BankAccount> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        supplier: Supplier,
        invoiceNo: String,
        accountCode: String,
        costCenter: CostCenter,
        amount: Double,
        vatAmount: Double,
        paidNow: Boolean,
        contractId: String,
        contractCode: String,
        officialInvoice: Boolean,
        vatCreditEligible: Boolean,
        moadianTaxId: String,
        withholdingTaxAmount: Double,
        bankAccountId: String,
        bankAccountCode: String,
        description: String
    ) -> Unit
) {
    var sup by remember { mutableStateOf(suppliers.first()) }
    var invNo by remember { mutableStateOf("") }
    var amtStr by remember { mutableStateOf("") }
    var vatStr by remember { mutableStateOf("0") }
    var withholdingStr by remember { mutableStateOf("0") }
    var officialInvoice by remember { mutableStateOf(true) }
    var vatCreditEligible by remember { mutableStateOf(true) }
    var moadianTaxId by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var cc by remember { mutableStateOf(CostCenter.GENERAL) }
    var accCode by remember { mutableStateOf("5300") }
    var selectedContractId by remember { mutableStateOf("") }
    var paidNow by remember { mutableStateOf(true) }
    var selectedBank by remember(bankAccounts) { mutableStateOf(bankAccounts.firstOrNull { it.active }) }
    var expS by remember { mutableStateOf(false) }
    var expAcc by remember { mutableStateOf(false) }
    var expCnt by remember { mutableStateOf(false) }
    var expBank by remember { mutableStateOf(false) }
    val expenseAccounts = remember {
        DefaultTemplates.chartOfAccounts.filter { it.code.startsWith("5") || it.code == "1600" || it.code == "1700" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت فاکتور خرید / هزینه") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = expS, onExpandedChange = { expS = it }) {
                    OutlinedTextField(value = sup.name, onValueChange = {}, readOnly = true, label = { Text("تأمین‌کننده") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expS) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = expS, onDismissRequest = { expS = false }) {
                        suppliers.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { sup = s; expS = false }) }
                    }
                }
                OutlinedTextField(value = invNo, onValueChange = { invNo = it }, label = { Text("شماره فاکتور") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("شرح کالا / خدمت خریداری‌شده") }, modifier = Modifier.fillMaxWidth())
                Text("مرکز هزینه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CostCenter.entries.forEach { center ->
                        FilterChip(
                            selected = cc == center,
                            onClick = {
                                cc = center
                                if (center == CostCenter.CONTRACTING && accCode == "5300") accCode = "5150"
                                else if (center == CostCenter.TRAINING && accCode == "5300") accCode = "5200"
                            },
                            label = { Text(center.labelFa) }
                        )
                    }
                }
                if (contracts.isNotEmpty() && cc == CostCenter.CONTRACTING) {
                    val cLabel = contracts.firstOrNull { it.id == selectedContractId }
                        ?.let { "${it.contractCode} - ${it.title}" } ?: "انتخاب پیمان مرتبط (اختیاری)"
                    ExposedDropdownMenuBox(expanded = expCnt, onExpandedChange = { expCnt = it }) {
                        OutlinedTextField(
                            value = cLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("پیمان / پروژه مرتبط") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expCnt) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expCnt, onDismissRequest = { expCnt = false }) {
                            DropdownMenuItem(text = { Text("بدون اتصال به پیمان") }, onClick = { selectedContractId = ""; expCnt = false })
                            contracts.forEach { cnt ->
                                DropdownMenuItem(
                                    text = { Text("${cnt.contractCode} — ${cnt.title}") },
                                    onClick = { selectedContractId = cnt.id; expCnt = false }
                                )
                            }
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = expAcc, onExpandedChange = { expAcc = it }) {
                    OutlinedTextField(
                        value = "$accCode - ${DefaultTemplates.accountName(accCode)}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("سرفصل هزینه / دارایی") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAcc) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expAcc, onDismissRequest = { expAcc = false }) {
                        expenseAccounts.forEach { a ->
                            DropdownMenuItem(text = { Text("${a.code} - ${a.name}") }, onClick = { accCode = a.code; expAcc = false })
                        }
                    }
                }
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ خالص (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vatStr, onValueChange = { vatStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مالیات ورودی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = withholdingStr, onValueChange = { withholdingStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("کسور مالیات تکلیفی ماده ۱۰۴/۸۶ (۲۳۲۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("صورتحساب رسمی مورد قبول دارایی", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = officialInvoice, onCheckedChange = { officialInvoice = it })
                }
                if (officialInvoice) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("قابل تهاتر در اظهارنامه ارزش افزوده (۱۴۰۰)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = vatCreditEligible, onCheckedChange = { vatCreditEligible = it })
                    }
                    OutlinedTextField(value = moadianTaxId, onValueChange = { moadianTaxId = it }, label = { Text("شماره مالیاتی مؤدیان فروشنده (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = paidNow, onCheckedChange = { paidNow = it })
                    Text("پرداخت نقدی / بانکی در لحظه")
                }
                if (paidNow && bankAccounts.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expBank, onExpandedChange = { expBank = it }) {
                        OutlinedTextField(
                            value = selectedBank?.displayTitle() ?: "بانک پیش‌فرض (۱۱۰۰)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("حساب بانکی پرداخت") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expBank) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expBank, onDismissRequest = { expBank = false }) {
                            bankAccounts.filter { it.active }.forEach { b ->
                                DropdownMenuItem(text = { Text(b.displayTitle()) }, onClick = { selectedBank = b; expBank = false })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = ShamsiCalendar.parseAmount(amtStr) > 0,
                onClick = {
                    val linked = if (cc == CostCenter.CONTRACTING) contracts.firstOrNull { it.id == selectedContractId } else null
                    onSave(
                        sup, invNo, accCode, cc,
                        ShamsiCalendar.parseAmount(amtStr), ShamsiCalendar.parseAmount(vatStr),
                        paidNow, linked?.id.orEmpty(), linked?.contractCode.orEmpty(),
                        officialInvoice, vatCreditEligible, moadianTaxId.trim(),
                        ShamsiCalendar.parseAmount(withholdingStr),
                        selectedBank?.id.orEmpty(), selectedBank?.accountCode?.ifBlank { "1100" } ?: "1100",
                        description.trim()
                    )
                }
            ) { Text("ثبت") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PettyCashSubmitDialog(
    staff: List<StaffMember>,
    allowAdvance: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffMember, PettyCashType, Double, String) -> Unit
) {
    val staffOptions = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }
    var st by remember(staffOptions) { mutableStateOf(staffOptions.first()) }
    var tp by remember { mutableStateOf(if (allowAdvance) PettyCashType.ADVANCE else PettyCashType.EXPENSE) }
    var amtStr by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var expSt by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت تراکنش تنخواه") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = expSt, onExpandedChange = { expSt = it }) {
                    OutlinedTextField(
                        value = "${st.name} (${st.rolesLabelFa(compact = true)})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("کارشناس") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSt) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expSt, onDismissRequest = { expSt = false }) {
                        staffOptions.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.name} (${s.rolesLabelFa(compact = true)})") },
                                onClick = { st = s; expSt = false }
                            )
                        }
                    }
                }
                if (allowAdvance) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PettyCashType.entries.forEach { t ->
                            androidx.compose.material3.FilterChip(selected = tp == t, onClick = { tp = t }, label = { Text(t.labelFa) })
                        }
                    }
                }
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح هزینه یا بابت") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0 && desc.isNotBlank(), onClick = { onSave(st, tp, ShamsiCalendar.parseAmount(amtStr), desc) }) { Text("ثبت") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BankAccount
import com.example.model.BankReconcileMatch
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.FixedAsset
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.PayrollRun
import com.example.model.ProgressStatement
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.buildMoadianInvoiceRows
import com.example.model.buildQuarterly169Summary
import com.example.model.computeAnnualTaxDossier
import com.example.model.computeAssetAnnualDepreciation
import com.example.model.computeMultiColumnTrialBalance
import com.example.model.matchBankStatementRows
import com.example.model.parseBankStatementCsv
import com.example.model.validateTaxCompliance
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShamsiDateField
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaxAndComplianceTab(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    contracts: List<ContractProject>,
    statementsMap: Map<String, List<ProgressStatement>>,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    suppliers: List<Supplier>,
    purchases: List<PurchaseInvoice>,
    staff: List<StaffMember>,
    payrollRuns: List<PayrollRun>,
    journals: List<JournalEntry>,
    bankAccounts: List<BankAccount>,
    fixedAssets: List<FixedAsset>
) {
    val context = LocalContext.current
    val fiscalConfig = remember(workspace.fiscalConfigJson, workspace.vatPercent) { viewModel.fiscalConfig() }
    val currentYear = remember { ShamsiCalendar.currentShamsiYear() }

    var subSection by remember { mutableIntStateOf(0) } // 0: Moadian, 1: 169/VAT, 2: Banks, 3: Assets, 4: TrialBal & Dossier
    var selectedYear by remember(fiscalConfig.fiscalYear) { mutableIntStateOf(fiscalConfig.fiscalYear) }
    var selectedQuarter by remember { mutableStateOf<Int?>(null) } // null = All year
    var tbFromDate by remember { mutableStateOf("") }
    var tbToDate by remember { mutableStateOf("") }

    var editingBank by remember { mutableStateOf<BankAccount?>(null) }
    var editingAsset by remember { mutableStateOf<FixedAsset?>(null) }
    var showFiscalDialog by remember { mutableStateOf(false) }
    var reconcileBankCode by remember { mutableStateOf("110") }
    var reconcileMatches by remember { mutableStateOf<List<BankReconcileMatch>>(emptyList()) }

    val csvPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull().orEmpty()
            val parsed = parseBankStatementCsv(raw)
            reconcileMatches = matchBankStatementRows(parsed, journals, reconcileBankCode)
        }
    }

    val moadianRows = remember(cases, courses, contracts, statementsMap, clients, services, fiscalConfig, selectedYear, selectedQuarter) {
        buildMoadianInvoiceRows(cases, courses, contracts, statementsMap, clients, services, fiscalConfig, selectedYear, selectedQuarter)
    }
    val q169 = remember(selectedYear, selectedQuarter, cases, courses, contracts, statementsMap, purchases, clients, suppliers) {
        buildQuarterly169Summary(selectedYear, selectedQuarter ?: 1, cases, courses, contracts, statementsMap, purchases, clients, suppliers)
    }
    val multiColTb = remember(journals, tbFromDate, tbToDate) {
        computeMultiColumnTrialBalance(journals, tbFromDate, tbToDate)
    }
    val annualDossier = remember(selectedYear, journals, fiscalConfig) {
        computeAnnualTaxDossier(selectedYear, journals, fiscalConfig)
    }
    val complianceIssues = remember(clients, suppliers, cases, purchases, staff, payrollRuns, journals, moadianRows) {
        validateTaxCompliance(clients, suppliers, cases, purchases, staff, payrollRuns, journals, moadianRows)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subSection == 0, onClick = { subSection = 0 }, label = { Text("سامانه مؤدیان (${moadianRows.size})") })
                FilterChip(selected = subSection == 1, onClick = { subSection = 1 }, label = { Text("فصلی ۱۶۹ و ارزش افزوده") })
                FilterChip(selected = subSection == 2, onClick = { subSection = 2 }, label = { Text("بانک‌ها و مغایرت (${bankAccounts.size})") })
                FilterChip(selected = subSection == 3, onClick = { subSection = 3 }, label = { Text("اموال ثابت و استهلاک (${fixedAssets.size})") })
                FilterChip(selected = subSection == 4, onClick = { subSection = 4 }, label = { Text("تراز ۸ ستونی و اظهارنامه") })
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ShamsiCalendar.toPersianDigits("سال مالی ${fiscalConfig.fiscalYear} • ارزش افزوده ${fiscalConfig.vatPercent.toInt()}٪"), fontWeight = FontWeight.Bold)
                        Text(ShamsiCalendar.toPersianDigits("کد کارگاه بیمه: ${fiscalConfig.ssoWorkshopCode.ifBlank { "ثبت‌نشده" }} | حافظه مؤدیان: ${fiscalConfig.moadianMemoryId.ifBlank { "ثبت‌نشده" }}"), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { showFiscalDialog = true }, modifier = Modifier.testTag("open_fiscal_config_button")) {
                        Text("نرخ‌های قانونی")
                    }
                }
            }
        }

        when (subSection) {
            0 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("خروجی استاندارد واسط سامانه مؤدیان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(currentYear - 1, currentYear, currentYear + 1).distinct().forEach { yr ->
                                    FilterChip(selected = selectedYear == yr, onClick = { selectedYear = yr }, label = { Text(ShamsiCalendar.toPersianDigits(yr.toString())) })
                                }
                                FilterChip(selected = selectedQuarter == null, onClick = { selectedQuarter = null }, label = { Text("کل سال") })
                                (1..4).forEach { q ->
                                    FilterChip(selected = selectedQuarter == q, onClick = { selectedQuarter = q }, label = { Text("فصل $q") })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = moadianRows.isNotEmpty(),
                                    onClick = { viewModel.exportMoadianCsv(context, selectedYear, selectedQuarter) },
                                    modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("export_moadian_csv_button")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خروجی CSV واسط مؤدیان")
                                }
                                OutlinedButton(
                                    enabled = moadianRows.isNotEmpty(),
                                    onClick = { viewModel.exportMoadianXlsx(context, selectedYear, selectedQuarter) },
                                    modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("export_moadian_xlsx_button")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خروجی Excel مؤدیان")
                                }
                            }
                        }
                    }
                }
                if (moadianRows.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.ReceiptLong, "فاکتور صادره برای مؤدیان یافت نشد", "پس از قطعی‌کردن فاکتور پرونده، دوره یا تأیید صورت‌وضعیت پیمان، ردیف‌های استاندارد مؤدیان اینجا آماده خروجی می‌شوند.") }
                } else {
                    items(moadianRows, key = { "${it.sourceKind}_${it.sourceId}_${it.itemDescription}_${it.netAmount}" }) { r ->
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${r.invoiceNo} • ${r.buyerName}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(ShamsiCalendar.toPersianDigits(r.dateShamsi), style = MaterialTheme.typography.labelSmall)
                                }
                                Text("${r.itemDescription} | کد کالا/خدمت: ${r.itemCode.ifBlank { "خالی" }} | نوع ${r.invoiceType} / الگوی ${r.invoicePattern}", style = MaterialTheme.typography.bodySmall)
                                Text("خالص: ${ShamsiCalendar.formatRial(r.netAmount)} | ارزش افزوده: ${ShamsiCalendar.formatRial(r.vatAmount)} | جمع: ${ShamsiCalendar.formatRial(r.totalAmount)}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                                if (r.warnings.isNotEmpty()) {
                                    Text("هشدار: ${r.warnings.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = AmberSecondary)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("گزارش معاملات فصلی ماده ۱۶۹ و اظهارنامه ارزش افزوده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..4).forEach { q ->
                                    FilterChip(selected = (selectedQuarter ?: 1) == q, onClick = { selectedQuarter = q }, label = { Text("فصل $q") })
                                }
                            }
                            Text("جمع فروش و پیمان مشمول (${q169.salesRows.size} ردیف): ${ShamsiCalendar.formatRial(q169.totalSalesNet)}")
                            Text("مالیات ارزش افزوده فروش (۲۳۰۰): ${ShamsiCalendar.formatRial(q169.totalSalesVat)}")
                            Text("جمع خریدهای فصل (${q169.purchaseRows.size} ردیف): ${ShamsiCalendar.formatRial(q169.totalPurchasesNet)}")
                            Text("اعتبار مالیات ارزش افزوده خرید رسمی (۱۴۰۰): ${ShamsiCalendar.formatRial(q169.totalInputVatCredit)}")
                            Text("خالص ارزش افزوده قابل پرداخت / بستانکاری: ${ShamsiCalendar.formatRial(q169.netVatPayable)}", fontWeight = FontWeight.Bold, color = if (q169.netVatPayable >= 0) FailCrimson else PassEmerald)
                            Text("مالیات عملکرد مکسوره کارفرما (۱۴۵۰): ${ShamsiCalendar.formatRial(q169.totalWithholdingAsset1450)}", style = MaterialTheme.typography.bodySmall)
                            Text("مالیات تکلیفی ماده ۱۰۴ پرداختنی (۲۳۲۰): ${ShamsiCalendar.formatRial(q169.totalWithholdingPayable2320)}", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { viewModel.exportQuarterly169Csv(context, q169) }, modifier = Modifier.fillMaxWidth().testTag("export_q169_csv_button")) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("خروجی CSV معاملات فصلی ماده ۱۶۹")
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { editingBank = BankAccount() }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("new_bank_account_button")) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تعریف بانک / صندوق")
                        }
                        OutlinedButton(onClick = { csvPickerLauncher.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel", "*/*")) }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("import_bank_csv_button")) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مغایرت‌گیری صورت‌حساب CSV")
                        }
                    }
                }
                if (bankAccounts.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.AccountBalance, "حساب بانکی تفصیلی ثبت نشده است", "حساب‌های بانکی شرکت (۱۱۰۱ تا ۱۱۰۹) را تعریف کنید تا مانده دفتری و مغایرت بانکی تفکیک شود.") }
                } else {
                    items(bankAccounts, key = { it.id }) { bank ->
                        val ledgerMove = journals.filter { !it.voided }.flatMap { it.lines }
                            .filter { it.accountCode == bank.accountCode }
                            .sumOf { it.debit - it.credit }
                        val curBal = bank.openingBalance + ledgerMove
                        Card(shape = MaterialTheme.shapes.small) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${bank.accountCode} • ${bank.bankName} ${bank.branchName}", fontWeight = FontWeight.Bold)
                                    Text("شماره حساب: ${bank.accountNumber.ifBlank { "-" }} | شبا: ${bank.sheba.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                    Text("مانده دفتری: ${ShamsiCalendar.formatRial(curBal)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Row {
                                    OutlinedButton(onClick = { reconcileBankCode = bank.accountCode; csvPickerLauncher.launch(arrayOf("*/*")) }) { Text("مغایرت") }
                                    IconButton(onClick = { editingBank = bank }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش بانک") }
                                    if (viewModel.isAdmin) {
                                        IconButton(onClick = { viewModel.deleteBankAccount(bank.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف بانک", tint = FailCrimson) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (reconcileMatches.isNotEmpty()) {
                    item {
                        val matchedCnt = reconcileMatches.count { it.status == "MATCHED" }
                        Text("نتیجه مغایرت بانکی: $matchedCnt منطبق از ${reconcileMatches.size} ردیف صورت‌حساب", fontWeight = FontWeight.Bold)
                    }
                    items(reconcileMatches, key = { "${it.bankRow.rowIndex}_${it.bankRow.dateShamsi}_${it.bankRow.credit}_${it.bankRow.debit}" }) { m ->
                        val ok = m.status == "MATCHED"
                        Card(shape = MaterialTheme.shapes.small) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.bankRow.dateShamsi} • ${m.bankRow.description.ifBlank { m.bankRow.refNo }}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("واریز: ${ShamsiCalendar.formatRial(m.bankRow.credit)} | برداشت: ${ShamsiCalendar.formatRial(m.bankRow.debit)}", style = MaterialTheme.typography.labelSmall)
                                    if (ok) Text("تطبیق با سند #${m.matchedEntryNo}: ${m.matchedMemo}", style = MaterialTheme.typography.labelSmall, color = PassEmerald)
                                }
                                Icon(if (ok) Icons.Default.CheckCircle else Icons.Default.Warning, contentDescription = m.status, tint = if (ok) PassEmerald else AmberSecondary)
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { editingAsset = FixedAsset(purchaseDateShamsi = viewModel.effectiveDateShamsi()) }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("new_fixed_asset_button")) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت دارایی ثابت")
                        }
                        OutlinedButton(onClick = { viewModel.postAnnualDepreciation(selectedYear) }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("post_depreciation_button")) {
                            Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("سند استهلاک سال $selectedYear")
                        }
                    }
                }
                if (fixedAssets.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Business, "دارایی ثابتی ثبت نشده است", "تجهیزات کالیبراسیون، کامپیوتر، خودرو و اثاثیه شرکت را برای محاسبه استهلاک قانونی ماده ۱۴۹ ثبت کنید.") }
                } else {
                    items(fixedAssets, key = { it.id }) { asset ->
                        val nextDep = computeAssetAnnualDepreciation(asset, selectedYear)
                        Card(shape = MaterialTheme.shapes.small) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${asset.name} (${asset.assetTag.ifBlank { "-" }})", fontWeight = FontWeight.Bold)
                                    Text("بهای تمام‌شده: ${ShamsiCalendar.formatRial(asset.purchaseCost)} | استهلاک انباشته: ${ShamsiCalendar.formatRial(asset.accumulatedDepreciation)}", style = MaterialTheme.typography.bodySmall)
                                    Text("ارزش دفتری خالص: ${ShamsiCalendar.formatRial(asset.netBookValue())} | استهلاک سال $selectedYear: ${ShamsiCalendar.formatRial(nextDep)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Row {
                                    IconButton(onClick = { editingAsset = asset }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش دارایی") }
                                    if (viewModel.isAdmin) {
                                        IconButton(onClick = { viewModel.deleteFixedAsset(asset.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف دارایی", tint = FailCrimson) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(ShamsiCalendar.toPersianDigits("خلاصه کاربرگ اظهارنامه عملکرد سال $selectedYear (ماده ۱۰۵)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("درآمد عملیاتی: ${ShamsiCalendar.formatRial(annualDossier.operatingRevenue)}")
                            Text("هزینه‌های قابل قبول مالیاتی: ${ShamsiCalendar.formatRial(annualDossier.totalDeductibleExpenses)} (شامل استهلاک ${ShamsiCalendar.formatRial(annualDossier.depreciationExpense)})", style = MaterialTheme.typography.bodySmall)
                            Text("جرایم غیرقابل قبول برگشتی (۵۳۵۰): ${ShamsiCalendar.formatRial(annualDossier.disallowedPenalties)}", style = MaterialTheme.typography.bodySmall)
                            Text("سود مشمول مالیات: ${ShamsiCalendar.formatRial(annualDossier.taxableProfit)} | مالیات عملکرد ۲۵٪: ${ShamsiCalendar.formatRial(annualDossier.statutoryTax25)}")
                            Text("کسر مالیات مکسوره قبلی کارفرما (۱۴۵۰): ${ShamsiCalendar.formatRial(annualDossier.prepaidWithholdingTax1450)}", style = MaterialTheme.typography.bodySmall)
                            Text("مانده مالیات عملکرد قابل پرداخت: ${ShamsiCalendar.formatRial(annualDossier.netCorporateTaxPayable)}", fontWeight = FontWeight.Bold, color = FailCrimson)
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ShamsiDateField(value = tbFromDate, label = "تراز از تاریخ", onDateSelected = { tbFromDate = it }, modifier = Modifier.weight(1f))
                                ShamsiDateField(value = tbToDate, label = "تا تاریخ", onDateSelected = { tbToDate = it }, modifier = Modifier.weight(1f))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { viewModel.exportTrialBalanceCsv(context, multiColTb, selectedYear.toString()) }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("export_8col_tb_button")) {
                                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خروجی تراز ۸ ستونی")
                                }
                                OutlinedButton(onClick = { viewModel.exportAnnualTaxDossierCsv(context, annualDossier) }, modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("export_annual_tax_button")) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خروجی کاربرگ عملکرد")
                                }
                            }
                        }
                    }
                }
                if (complianceIssues.isNotEmpty()) {
                    item { Text("کنترل‌های پیش از ارسال و رفع مغایرت (${complianceIssues.size} مورد):", fontWeight = FontWeight.Bold) }
                    items(complianceIssues, key = { "${it.module}_${it.title}" }) { iss ->
                        val isErr = iss.severity == "ERROR"
                        Surface(color = (if (isErr) FailCrimson else AmberSecondary).copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${iss.module}: ${iss.title}", fontWeight = FontWeight.Bold, color = if (isErr) FailCrimson else AmberSecondary, style = MaterialTheme.typography.bodySmall)
                                Text(iss.detail, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                items(multiColTb, key = { it.code }) { r ->
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${r.code} — ${r.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("افتتاحیه بد/بس: ${ShamsiCalendar.formatRial(r.openingDebit, "")} / ${ShamsiCalendar.formatRial(r.openingCredit, "")} | گردش طی دوره: ${ShamsiCalendar.formatRial(r.turnoverDebit, "")} / ${ShamsiCalendar.formatRial(r.turnoverCredit, "")}", style = MaterialTheme.typography.labelSmall)
                            Text("مانده نهایی بد/بس: ${ShamsiCalendar.formatRial(r.endingDebit, "")} / ${ShamsiCalendar.formatRial(r.endingCredit, "")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    editingBank?.let { bank ->
        BankAccountEditorDialog(initial = bank, onDismiss = { editingBank = null }, onSave = { viewModel.saveBankAccount(it); editingBank = null })
    }
    editingAsset?.let { asset ->
        FixedAssetEditorDialog(initial = asset, defaultDate = viewModel.effectiveDateShamsi(), onDismiss = { editingAsset = null }, onSave = { viewModel.saveFixedAsset(it); editingAsset = null })
    }
    if (showFiscalDialog) {
        FiscalYearConfigDialog(initial = fiscalConfig, onDismiss = { showFiscalDialog = false }, onSave = { viewModel.saveFiscalConfig(it); showFiscalDialog = false })
    }
}

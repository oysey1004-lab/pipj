package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BankAccount
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.DocumentSealScope
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.LeaveApprovalStatus
import com.example.model.LeaveMissionRequest
import com.example.model.LetterType
import com.example.model.MeetingMinutes
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.OfficeTaskStatus
import com.example.model.PayrollRun
import com.example.model.PayrollSlip
import com.example.model.PayrollStatus
import com.example.model.StaffLoan
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.QrDisplayDialog
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ErpPdfGenerator
import com.example.util.PdfGenerator
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.example.viewmodel.MainAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOfficeScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    letters: List<OfficeLetter>,
    leaveRequests: List<LeaveMissionRequest>,
    payrollRuns: List<PayrollRun>,
    meetingMinutes: List<MeetingMinutes>,
    officeTasks: List<OfficeTask>,
    staff: List<StaffMember>,
    clients: List<Client>,
    suppliers: List<Supplier>,
    contracts: List<ContractProject>,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    equipment: List<EquipmentItem>,
    bankAccounts: List<BankAccount> = emptyList(),
    staffLoans: List<StaffLoan> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val availableTabs = remember(
        viewModel.canManageLettersAndOfficeAssets,
        viewModel.canManagePayroll,
        viewModel.canSubmitLeaveRequests,
        viewModel.canApproveLeaves,
        viewModel.canManageOfficeTasks,
        viewModel.canManageOfficeAssets
    ) {
        buildList {
            if (viewModel.canManageLettersAndOfficeAssets) add(0 to "دبیرخانه و نامه‌ها")
            if (viewModel.canManagePayroll || viewModel.canManageLettersAndOfficeAssets) {
                add(1 to if (viewModel.canManagePayroll) "پرسنل و حقوق" else "پرسنل و مرخصی")
            }
            if (viewModel.canSubmitLeaveRequests || viewModel.canApproveLeaves) {
                add(2 to "مرخصی و مأموریت")
            }
            if (viewModel.canManageLettersAndOfficeAssets || viewModel.canManageOfficeTasks || viewModel.canManageOfficeAssets) {
                add(3 to "صورتجلسات، وظایف و اموال")
            }
        }
    }
    var selectedTabId by remember { mutableIntStateOf(availableTabs.firstOrNull()?.first ?: 0) }
    LaunchedEffect(availableTabs) {
        if (availableTabs.isNotEmpty() && availableTabs.none { it.first == selectedTabId }) {
            selectedTabId = availableTabs.first().first
        }
    }

    val availableSubTabs = remember(
        viewModel.canManageLettersAndOfficeAssets,
        viewModel.canManageOfficeTasks,
        viewModel.canManageOfficeAssets
    ) {
        buildList {
            if (viewModel.canManageLettersAndOfficeAssets) add(0)
            if (viewModel.canManageOfficeTasks) add(1)
            if (viewModel.canManageOfficeAssets) add(2)
        }
    }

    var letterFilter by remember { mutableStateOf<LetterType?>(null) }
    var letterSearch by remember { mutableStateOf("") }
    var editingLetter by remember { mutableStateOf<OfficeLetter?>(null) }
    var showCreatePayroll by remember { mutableStateOf(false) }
    var showNewStaffLoan by remember { mutableStateOf(false) }
    var editingSlipPair by remember { mutableStateOf<Pair<PayrollRun, Int>?>(null) }
    var finalizeConfirmRun by remember { mutableStateOf<PayrollRun?>(null) }
    var disburseTargetRun by remember { mutableStateOf<PayrollRun?>(null) }
    var showNewLeaveDialog by remember { mutableStateOf(false) }
    var reviewLeaveTarget by remember { mutableStateOf<Pair<LeaveMissionRequest, Boolean>?>(null) }
    var adminSubTab by remember { mutableIntStateOf(availableSubTabs.firstOrNull() ?: 0) } // 0: Minutes, 1: Tasks, 2: Office Assets
    LaunchedEffect(availableSubTabs) {
        if (availableSubTabs.isNotEmpty() && adminSubTab !in availableSubTabs) {
            adminSubTab = availableSubTabs.first()
        }
    }
    var editingMinutes by remember { mutableStateOf<MeetingMinutes?>(null) }
    var editingTask by remember { mutableStateOf<OfficeTask?>(null) }
    var editingAsset by remember { mutableStateOf<EquipmentItem?>(null) }
    var qrAssetTarget by remember { mutableStateOf<EquipmentItem?>(null) }
    var sealEditorScope by remember { mutableStateOf<DocumentSealScope?>(null) }

    val officeAssets = remember(equipment) {
        equipment.filter { it.kindEnum() == EquipmentKind.OFFICE_ASSET }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = availableTabs.indexOfFirst { it.first == selectedTabId }.coerceAtLeast(0),
            edgePadding = 12.dp
        ) {
            availableTabs.forEach { (tabId, title) ->
                Tab(
                    selected = selectedTabId == tabId,
                    onClick = { selectedTabId = tabId },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTabId) {
            // ---------- TAB 0: SECRETARIAT & LETTERS ----------
            0 -> {
                val filteredLetters = remember(letters, letterFilter, letterSearch) {
                    letters.filter { l ->
                        val mType = letterFilter == null || l.typeEnum() == letterFilter
                        val q = letterSearch.trim()
                        val mQ = q.isEmpty() || l.letterNo.contains(q, true) || l.subject.contains(q, true) ||
                            l.partyName.contains(q, true) || l.assignedToName.contains(q, true)
                        mType && mQ
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingLetter = OfficeLetter(
                                    dateShamsi = viewModel.effectiveDateShamsi(),
                                    includeCeoSignature = true,
                                    includeStamp = true
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("new_office_letter_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ثبت نامه صادره / وارده / مکاتبه داخلی")
                        }
                        if (viewModel.canManageServicesAndSettings) {
                            OutlinedButton(
                                onClick = { sealEditorScope = DocumentSealScope.OFFICIAL_LETTER },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("open_letter_seal_layout_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تنظیم محل مهر و امضای نامه رسمی")
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = letterSearch,
                            onValueChange = { letterSearch = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text("جستجوی شماره اندیکاتور، موضوع، سازمان...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = letterFilter == null, onClick = { letterFilter = null }, label = { Text("همه (${letters.size})") })
                            LetterType.entries.forEach { lt ->
                                FilterChip(
                                    selected = letterFilter == lt,
                                    onClick = { letterFilter = if (letterFilter == lt) null else lt },
                                    label = { Text("${lt.labelFa} (${letters.count { it.typeEnum() == lt }})") }
                                )
                            }
                        }
                    }
                    if (filteredLetters.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Mail,
                                title = "نامه‌ای در دبیرخانه ثبت نشده است",
                                subtitle = "نامه‌های صادره روی سربرگ رسمی، نامه‌های وارده با تصویر اسکن، و ارجاعات داخلی را اینجا ثبت کنید."
                            )
                        }
                    } else {
                        items(filteredLetters, key = { it.id }) { letter ->
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("${letter.typeEnum().labelFa} • ${letter.letterNo}"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            ShamsiCalendar.toPersianDigits(letter.dateShamsi),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(letter.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("طرف مکاتبه: ${letter.partyName.ifBlank { "-" }}  |  وضعیت: ${letter.statusEnum().labelFa}", style = MaterialTheme.typography.bodySmall)
                                    if (letter.assignedToName.isNotBlank()) {
                                        Text("ارجاع به: ${letter.assignedToName} (${letter.referralNote.ifBlank { "جهت پیگیری" }})", style = MaterialTheme.typography.labelSmall, color = AmberSecondary)
                                    }
                                    if (letter.linkedTitle.isNotBlank()) {
                                        Text("مرتبط با: ${letter.linkedTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (letter.scanImageBase64.isNotBlank()) {
                                        val bmp = WatermarkedPhotoHelper.rememberDecodedBase64Bitmap(letter.scanImageBase64)
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "تصویر اسکن نامه",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { editingLetter = letter }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ویرایش / ارجاع")
                                        }
                                        Button(onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                ErpPdfGenerator.exportOfficialLetterPdf(
                                                    context = context,
                                                    workspace = workspace,
                                                    letter = letter,
                                                    useDigitalStamp = true
                                                )
                                            }
                                        }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("خروجی PDF سربرگ رسمی")
                                        }
                                        if (viewModel.isAdmin) {
                                            IconButton(onClick = { viewModel.deleteOfficeLetter(letter) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف نامه", tint = FailCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------- TAB 1: HR & PAYROLL ----------
            1 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (viewModel.canManagePayroll) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showCreatePayroll = true },
                                modifier = Modifier.weight(1f).testTag("new_payroll_run_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("محاسبه لیست حقوق ماهانه")
                            }
                            OutlinedButton(
                                onClick = { showNewStaffLoan = true },
                                modifier = Modifier.weight(1f).testTag("new_staff_loan_button")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت وام پرسنلی")
                            }
                        }
                        if (viewModel.canManageServicesAndSettings) {
                            OutlinedButton(
                                onClick = { sealEditorScope = DocumentSealScope.PAYROLL_SUMMARY },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("open_payroll_seal_layout_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تنظیم محل مهر و امضای فیش و لیست حقوق")
                            }
                        }
                    }
                    if (staffLoans.isNotEmpty()) {
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("وام‌های پرسنلی (${staffLoans.size} مورد)"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    staffLoans.forEach { ln ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits("${ln.staffName} • ${ln.paidInstallments}/${ln.installmentCount} قسط (${if (ln.settled()) "تسویه" else "جاری"})"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    "مانده: ${ShamsiCalendar.formatRial(ln.remainingAmount)} | قسط: ${ShamsiCalendar.formatRial(ln.monthlyInstallment)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (viewModel.isAdmin) {
                                                IconButton(onClick = { viewModel.deleteStaffLoan(ln.id) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف وام", tint = FailCrimson)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (payrollRuns.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Payments,
                                title = "لیست حقوقی صادر نشده است",
                                subtitle = "مبلغ حقوق پایه و مزایای پرسنل را در بخش «مدیریت > پرسنل» تکمیل کرده و لیست حقوق ماهانه را محاسبه کنید."
                            )
                        }
                    } else {
                        items(payrollRuns, key = { it.id }) { run ->
                            val finalized = run.statusEnum() == PayrollStatus.FINALIZED
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("لیست حقوق دوره ${run.periodLabel} (${run.slips.size} نفر)"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = (if (finalized) PassEmerald else AmberSecondary).copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                run.statusEnum().labelFa,
                                                color = if (finalized) PassEmerald else AmberSecondary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "جمع ناخالص: ${ShamsiCalendar.formatRial(run.totalGross())}  |  بیمه ۷٪+۲۳٪: ${ShamsiCalendar.formatRial(run.totalEmployeeInsurance() + run.totalEmployerInsurance())}  |  مالیات: ${ShamsiCalendar.formatRial(run.totalTax())}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "جمع خالص پرداختنی: ${ShamsiCalendar.formatRial(run.totalNetPayable())}" +
                                            if (run.bankDisbursed) "  •  واریز بانکی شد ✓ (${run.bankDisbursedDateShamsi})" else "",
                                        fontWeight = FontWeight.Bold,
                                        color = if (run.bankDisbursed) PassEmerald else MaterialTheme.colorScheme.primary
                                    )

                                    run.slips.forEachIndexed { idx, slip ->
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("${slip.staffName} (${slip.workedDays} روز)"),
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    Text(
                                                        "ناخالص: ${ShamsiCalendar.formatRial(slip.grossPay, "")} | خالص: ${ShamsiCalendar.formatRial(slip.netPayable)}",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                                Row {
                                                    if (!finalized) {
                                                        IconButton(onClick = { editingSlipPair = run to idx }) {
                                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش فیش")
                                                        }
                                                    }
                                                    IconButton(onClick = {
                                                        scope.launch(Dispatchers.IO) {
                                                            ErpPdfGenerator.exportPayrollSlipPdf(context, workspace, run, slip, true)
                                                        }
                                                    }) {
                                                        Icon(Icons.Default.PictureAsPdf, contentDescription = "فیش حقوقی PDF", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!finalized) {
                                            Button(onClick = { finalizeConfirmRun = run }, modifier = Modifier.testTag("finalize_payroll_${run.periodLabel}")) {
                                                Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تأیید نهایی و صدور سند حقوق")
                                            }
                                            if (viewModel.isAdmin) {
                                                OutlinedButton(
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                                    onClick = { viewModel.deletePayrollDraft(run) }
                                                ) { Text("حذف پیش‌نویس") }
                                            }
                                        } else if (!run.bankDisbursed) {
                                            Button(onClick = {
                                                if (bankAccounts.isNotEmpty()) disburseTargetRun = run
                                                else viewModel.disbursePayrollRun(run)
                                            }) {
                                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ثبت واریز بانکی (تسویه ۲۱۲۰)")
                                            }
                                        }
                                        OutlinedButton(onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                ErpPdfGenerator.exportPayrollRunSummaryPdf(context, workspace, run, true)
                                            }
                                        }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("خلاصه لیست حقوق PDF")
                                        }
                                        OutlinedButton(onClick = { viewModel.exportTaminSso(context, run) }) {
                                            Text("بیمه تأمین اجتماعی (DSKKAR/DSKWOR)")
                                        }
                                        OutlinedButton(onClick = { viewModel.exportSalaryTax(context, run) }) {
                                            Text("مالیات حقوق (WP/WS)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            "فهرست پرسنل و مانده مرخصی سالانه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(staff, key = { it.id }) { st ->
                        val remainLeave = viewModel.remainingAnnualLeaveDays(st)
                        Card(shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${st.name} (${st.rolesLabelFa(compact = true)})", fontWeight = FontWeight.Bold)
                                Text(
                                    ShamsiCalendar.toPersianDigits("کد پرسنلی: ${st.personnelCode.ifBlank { "-" }} | مانده مرخصی استحقاقی: $remainLeave روز از ${st.annualLeaveDays} روز"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // ---------- TAB 2: LEAVE & MISSION REQUESTS ----------
            2 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(onClick = { showNewLeaveDialog = true }, modifier = Modifier.fillMaxWidth().testTag("new_leave_request_button")) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت درخواست مرخصی / مأموریت")
                    }
                }
                if (staff.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            staff.filter { it.active }.forEach { st ->
                                val rem = viewModel.remainingAnnualLeaveDays(st)
                                Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("${st.name}: ${rem.toInt()} روز مانده"),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (leaveRequests.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.EventBusy,
                            title = "درخواست مرخصی یا مأموریتی ثبت نشده است",
                            subtitle = "درخواست‌های مرخصی استحقاقی/استعلاجی و مأموریت‌های اداری/کارگاهی برای تأیید مدیرعامل اینجا ثبت می‌شوند."
                        )
                    }
                } else {
                    items(leaveRequests, key = { it.id }) { req ->
                        val stColor = when (req.statusEnum()) {
                            LeaveApprovalStatus.PENDING -> AmberSecondary
                            LeaveApprovalStatus.APPROVED -> PassEmerald
                            LeaveApprovalStatus.REJECTED -> FailCrimson
                        }
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${req.staffName} — ${req.typeEnum().labelFa}", fontWeight = FontWeight.Bold)
                                    Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                        Text(req.statusEnum().labelFa, color = stColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Text(
                                    ShamsiCalendar.toPersianDigits("از ${req.startDateShamsi} تا ${req.endDateShamsi} (${req.durationDays} روز${if (req.durationHours > 0) " / ${req.durationHours} ساعت" else ""})"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(req.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (req.reviewNote.isNotBlank()) {
                                    Text("نظر مدیریت (${req.reviewedByName}): ${req.reviewNote}", style = MaterialTheme.typography.labelSmall, color = stColor)
                                }
                                if (viewModel.canApproveLeaves && req.statusEnum() == LeaveApprovalStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { reviewLeaveTarget = req to true }) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تأیید")
                                        }
                                        OutlinedButton(
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                            onClick = { reviewLeaveTarget = req to false }
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("رد درخواست")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------- TAB 3: MINUTES, TASKS & OFFICE ASSETS ----------
            3 -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (viewModel.canManageLettersAndOfficeAssets) {
                            FilterChip(selected = adminSubTab == 0, onClick = { adminSubTab = 0 }, label = { Text("صورتجلسات (${meetingMinutes.size})") })
                        }
                        if (viewModel.canManageOfficeTasks) {
                            FilterChip(selected = adminSubTab == 1, onClick = { adminSubTab = 1 }, label = { Text("کارتابل وظایف (${officeTasks.size})") })
                        }
                        if (viewModel.canManageOfficeAssets) {
                            FilterChip(selected = adminSubTab == 2, onClick = { adminSubTab = 2 }, label = { Text("اموال اداری (${officeAssets.size})") })
                        }
                    }
                }

                when (adminSubTab) {
                    0 -> {
                        if (viewModel.canManageLettersAndOfficeAssets) {
                            item {
                                Button(onClick = { editingMinutes = MeetingMinutes(dateShamsi = viewModel.effectiveDateShamsi()) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("ثبت صورتجلسه جدید")
                                }
                                if (viewModel.canManageServicesAndSettings) {
                                    OutlinedButton(
                                        onClick = { sealEditorScope = DocumentSealScope.MEETING_MINUTES },
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("open_minutes_seal_layout_button")
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تنظیم محل مهر و امضای صورتجلسه")
                                    }
                                }
                            }
                        }
                        if (meetingMinutes.isEmpty()) {
                            item { EmptyStateCard(Icons.Default.Groups, "صورتجلسه‌ای ثبت نشده است", "مصوبات و پیگیری جلسات شرکت و کارگاهی را اینجا مستندسازی و PDF کنید.") }
                        } else {
                            items(meetingMinutes, key = { it.id }) { m ->
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${m.minuteNo} — ${m.title}", fontWeight = FontWeight.Bold)
                                        Text(ShamsiCalendar.toPersianDigits("تاریخ: ${m.dateShamsi} ${m.timeStr} | مکان: ${m.location.ifBlank { "-" }}"), style = MaterialTheme.typography.bodySmall)
                                        if (m.resolutions.isNotEmpty()) {
                                            Text(ShamsiCalendar.toPersianDigits("مصوبات: ${m.resolutions.count { it.done }} از ${m.resolutions.size} انجام‌شده"), style = MaterialTheme.typography.labelSmall, color = PassEmerald)
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (viewModel.canManageLettersAndOfficeAssets) {
                                                OutlinedButton(onClick = { editingMinutes = m }) { Text("ویرایش") }
                                            }
                                            Button(onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    ErpPdfGenerator.exportMeetingMinutesPdf(context, workspace, m, true)
                                                }
                                            }) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("چاپ PDF صورتجلسه")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Button(onClick = { editingTask = OfficeTask(dueDateShamsi = viewModel.effectiveDateShamsi()) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تعریف وظیفه / پیگیری اداری جدید")
                            }
                        }
                        if (officeTasks.isEmpty()) {
                            item { EmptyStateCard(Icons.Default.AssignmentTurnedIn, "کارتابل وظایف خالی است", "پیگیری‌های اداری، بیمه، قراردادها و مصوبات را با مهلت و مسئول تعریف کنید.") }
                        } else {
                            items(officeTasks, key = { it.id }) { task ->
                                val st = task.statusEnum()
                                val stColor = when (st) {
                                    OfficeTaskStatus.TODO -> AmberSecondary
                                    OfficeTaskStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                                    OfficeTaskStatus.DONE -> PassEmerald
                                }
                                Card(shape = MaterialTheme.shapes.small) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(task.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                                Text(st.labelFa, color = stColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                        }
                                        Text(
                                            ShamsiCalendar.toPersianDigits("مسئول: ${task.assigneeName.ifBlank { "-" }} | اولویت: ${task.priorityEnum().labelFa} | مهلت: ${task.dueDateShamsi.ifBlank { "-" }}"),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OfficeTaskStatus.entries.forEach { target ->
                                                FilterChip(
                                                    selected = st == target,
                                                    onClick = { if (st != target) viewModel.updateOfficeTaskStatus(task, target) },
                                                    label = { Text(target.labelFa) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (viewModel.canManageOfficeAssets) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { editingAsset = EquipmentItem(equipmentKind = EquipmentKind.OFFICE_ASSET.name) }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("ثبت اموال و اثاثیه اداری (لپ‌تاپ، میز، پرینتر...)")
                                    }
                                    if (officeAssets.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, officeAssets)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("چاپ برچسب‌های QR اموال اداری (PDF)")
                                        }
                                    }
                                }
                            }
                        }
                        if (officeAssets.isEmpty()) {
                            item { EmptyStateCard(Icons.Default.Inventory2, "اموال اداری ثبت نشده است", "تجهیزات اداری شرکت را با پلاک اموال، تحویل‌گیرنده و کد QR ثبت کنید.") }
                        } else {
                            items(officeAssets, key = { it.id }) { asset ->
                                Card(shape = MaterialTheme.shapes.small) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(asset.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                ShamsiCalendar.toPersianDigits("پلاک: ${asset.assetTag.ifBlank { "-" }} | QR: ${asset.qrCode} | تحویل‌گیرنده: ${asset.custodianName.ifBlank { "-" }}"),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text("محل استقرار: ${asset.locationTag.ifBlank { "-" }} | تاریخ تحویل: ${ShamsiCalendar.toPersianDigits(asset.handoverDateShamsi.ifBlank { "-" })}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row {
                                            IconButton(onClick = { qrAssetTarget = asset }) {
                                                Icon(Icons.Default.QrCode2, contentDescription = "QR اموال")
                                            }
                                            if (viewModel.canManageOfficeAssets) {
                                                IconButton(onClick = { editingAsset = asset }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش اموال")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- MODAL DIALOGS ----------

    editingLetter?.let { letter ->
        OfficeLetterEditorDialog(
            initial = letter,
            clients = clients,
            suppliers = suppliers,
            staff = staff,
            contracts = contracts,
            cases = cases,
            courses = courses,
            onDismiss = { editingLetter = null },
            onSave = { saved ->
                viewModel.saveOfficeLetter(saved)
                editingLetter = null
            }
        )
    }

    if (showCreatePayroll) {
        PayrollRunCreatorDialog(
            contracts = contracts,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showCreatePayroll = false },
            onCreate = { yr, mo, cc, ctr, settleComm ->
                val slips = viewModel.buildInitialPayrollSlips(cc, ctr, settleComm)
                val run = PayrollRun(
                    yearShamsi = yr,
                    monthShamsi = mo,
                    periodLabel = "$yr/${mo.toString().padStart(2, '0')}",
                    issueDateShamsi = viewModel.effectiveDateShamsi(),
                    defaultCostCenter = cc.name,
                    defaultContractId = ctr?.id.orEmpty(),
                    defaultContractCode = ctr?.contractCode.orEmpty(),
                    settleCommissionsInPayroll = settleComm,
                    slips = slips
                )
                viewModel.savePayrollDraft(run)
                showCreatePayroll = false
            }
        )
    }

    editingSlipPair?.let { (run, idx) ->
        val slip = run.slips.getOrNull(idx)
        val staffObj = staff.firstOrNull { it.id == slip?.staffId } ?: StaffMember(id = slip?.staffId.orEmpty(), name = slip?.staffName.orEmpty())
        if (slip != null) {
            PayrollSlipEditorDialog(
                slip = slip,
                staffMember = staffObj,
                settleCommissions = run.settleCommissionsInPayroll,
                fiscalConfig = viewModel.fiscalConfig(),
                onDismiss = { editingSlipPair = null },
                onSave = { updatedSlip ->
                    val newSlips = run.slips.toMutableList().apply { set(idx, updatedSlip) }
                    viewModel.savePayrollDraft(run.copy(slips = newSlips))
                    editingSlipPair = null
                }
            )
        }
    }

    if (showNewStaffLoan) {
        StaffLoanEditorDialog(
            staff = staff,
            bankAccounts = bankAccounts,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showNewStaffLoan = false },
            onSave = { loan, postJournal, bankId, bankCode ->
                viewModel.saveStaffLoan(loan, postJournal, bankId, bankCode)
                showNewStaffLoan = false
            }
        )
    }

    finalizeConfirmRun?.let { run ->
        var payDirectlyFromBank by remember(run.id) { mutableStateOf(false) }
        var pickedBank by remember(run.id, bankAccounts) { mutableStateOf(bankAccounts.firstOrNull { it.active }) }
        AlertDialog(
            onDismissRequest = { finalizeConfirmRun = null },
            title = { Text("تأیید نهایی حقوق دوره ${run.periodLabel}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("با تأیید نهایی، سند هزینه حقوق (۵۱۱۰)، بیمه کارفرما (۵۱۲۰)، کسورات قانونی (۲۴۰۰)، کسر مساعده/وام (۱۵۰۰/۱۶۰۰) و حقوق پرداختنی در دفتر روزنامه ثبت می‌شود.")
                    Text("جمع خالص: ${ShamsiCalendar.formatRial(run.totalNetPayable())}", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = payDirectlyFromBank, onCheckedChange = { payDirectlyFromBank = it })
                        Text("پرداخت مستقیم خالص از بانک به‌جای ثبت در حقوق پرداختنی (۲۱۲۰)")
                    }
                    if (payDirectlyFromBank && bankAccounts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            bankAccounts.filter { it.active }.forEach { b ->
                                FilterChip(selected = pickedBank?.id == b.id, onClick = { pickedBank = b }, label = { Text(b.displayTitle()) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.finalizePayrollRun(
                        run = run,
                        payDirectlyFromBank = payDirectlyFromBank,
                        bankAccountId = pickedBank?.id.orEmpty(),
                        bankAccountCode = pickedBank?.accountCode?.ifBlank { "1100" } ?: "1100"
                    )
                    finalizeConfirmRun = null
                }) { Text("تأیید و ثبت سند حسابداری") }
            },
            dismissButton = { OutlinedButton(onClick = { finalizeConfirmRun = null }) { Text("انصراف") } }
        )
    }

    disburseTargetRun?.let { run ->
        var pickedBank by remember(run.id, bankAccounts) { mutableStateOf(bankAccounts.firstOrNull { it.active }) }
        AlertDialog(
            onDismissRequest = { disburseTargetRun = null },
            title = { Text("انتخاب حساب بانکی واریز حقوق") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("جمع خالص پرداختنی: ${ShamsiCalendar.formatRial(run.totalNetPayable())}", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        bankAccounts.filter { it.active }.forEach { b ->
                            FilterChip(selected = pickedBank?.id == b.id, onClick = { pickedBank = b }, label = { Text(b.displayTitle()) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.disbursePayrollRun(
                        run = run,
                        bankAccountId = pickedBank?.id.orEmpty(),
                        bankAccountCode = pickedBank?.accountCode?.ifBlank { "1100" } ?: "1100"
                    )
                    disburseTargetRun = null
                }) { Text("ثبت پرداخت بانکی") }
            },
            dismissButton = { OutlinedButton(onClick = { disburseTargetRun = null }) { Text("انصراف") } }
        )
    }

    if (showNewLeaveDialog) {
        LeaveRequestEditorDialog(
            staff = staff,
            contracts = contracts,
            currentUid = viewModel.currentUserId,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showNewLeaveDialog = false },
            onSubmit = { req ->
                viewModel.submitLeaveRequest(req)
                showNewLeaveDialog = false
            }
        )
    }

    reviewLeaveTarget?.let { (req, approve) ->
        var note by remember(req.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewLeaveTarget = null },
            title = { Text(if (approve) "تأیید درخواست ${req.staffName}" else "رد درخواست ${req.staffName}") },
            text = {
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیح / هامش مدیریت (اختیاری)") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = if (approve) PassEmerald else FailCrimson),
                    onClick = {
                        viewModel.reviewLeaveRequest(req, approve, note)
                        reviewLeaveTarget = null
                    }
                ) { Text(if (approve) "تأیید نهایی" else "رد درخواست") }
            },
            dismissButton = { OutlinedButton(onClick = { reviewLeaveTarget = null }) { Text("انصراف") } }
        )
    }

    editingMinutes?.let { min ->
        MeetingMinutesEditorDialog(
            initial = min,
            onDismiss = { editingMinutes = null },
            onSave = { saved ->
                viewModel.saveMeetingMinutes(saved)
                editingMinutes = null
            }
        )
    }

    editingTask?.let { t ->
        OfficeTaskEditorDialog(
            initial = t,
            staff = staff,
            contracts = contracts,
            onDismiss = { editingTask = null },
            onSave = { saved ->
                viewModel.saveOfficeTask(saved)
                editingTask = null
            }
        )
    }

    editingAsset?.let { asset ->
        OfficeAssetEditorDialog(
            initial = asset,
            staff = staff,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { editingAsset = null },
            onSave = { saved ->
                viewModel.saveEquipment(saved)
                editingAsset = null
            }
        )
    }

    qrAssetTarget?.let { asset ->
        QrDisplayDialog(
            title = "کد QR اموال اداری",
            qrPayload = "PARHAM-ASSET|${asset.qrCode}",
            subtitle = "${asset.name} | پلاک: ${asset.assetTag.ifBlank { "-" }} | تحویل‌گیرنده: ${asset.custodianName.ifBlank { "-" }}",
            onDismiss = { qrAssetTarget = null }
        )
    }

    val pickedSealScope = sealEditorScope
    if (pickedSealScope != null && viewModel.canManageServicesAndSettings) {
        InvoiceLayoutEditorDialog(
            workspace = workspace,
            initialScope = pickedSealScope,
            isAdmin = viewModel.isAdmin,
            onDismiss = { sealEditorScope = null },
            onSaveLayout = { json ->
                viewModel.saveWorkspaceInvoiceLayout(json)
                sealEditorScope = null
            },
            onSaveSeals = { stampB64, dirSigB64, techName, techSigB64 ->
                viewModel.saveWorkspaceCertificateSeals(stampB64, dirSigB64, techName, techSigB64)
            }
        )
    }
}

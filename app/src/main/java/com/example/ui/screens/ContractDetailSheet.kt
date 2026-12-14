package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.School
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Client
import com.example.model.ContractAddendum
import com.example.model.ContractBoqItem
import com.example.model.ContractGuarantee
import com.example.model.ContractPnlSummary
import com.example.model.ContractProject
import com.example.model.DailySiteLog
import com.example.model.DocumentSealScope
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.ProgressStatement
import com.example.model.StaffMember
import com.example.model.StatementStatus
import com.example.model.SubcontractAgreement
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.FullScreenModalDialog
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.StageBadge
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ErpPdfGenerator
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.example.viewmodel.MainAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContractDetailSheet(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    contract: ContractProject,
    statements: List<ProgressStatement>,
    subcontractStatements: List<SubcontractStatement>,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    clients: List<Client>,
    staff: List<StaffMember>,
    suppliers: List<Supplier>,
    equipment: List<EquipmentItem>,
    pnlSummary: ContractPnlSummary,
    onEditContract: () -> Unit,
    onOpenLinkedCase: (String) -> Unit = {},
    onOpenLinkedCourse: (String) -> Unit = {},
    onCreateLinkedCase: (ContractProject) -> Unit = {},
    onCreateLinkedCourse: (ContractProject) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSealLayoutEditor by remember { mutableStateOf(false) }
    val subcontracts by remember(contract.id) {
        viewModel.observeContractSubcontracts(contract.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val dailyLogs by remember(contract.id) {
        viewModel.observeContractDailyLogs(contract.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val linkedCases = remember(cases, contract.id) { cases.filter { it.contractId == contract.id } }
    val linkedCourses = remember(courses, contract.id) { courses.filter { it.contractId == contract.id } }
    val today = remember { ShamsiCalendar.todayShamsi() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "خلاصه و سود و زیان",
        "فهرست‌بها (BOQ)",
        "صورت‌وضعیت‌ها",
        "پیمانکاران جزء",
        "کارگاه و ضمانت‌نامه‌ها"
    )

    var showPrepaymentDialog by remember { mutableStateOf(false) }
    var showAddendumDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var editingBoqItem by remember { mutableStateOf<ContractBoqItem?>(null) }
    var editingStatement by remember { mutableStateOf<ProgressStatement?>(null) }
    var payStatementTarget by remember { mutableStateOf<ProgressStatement?>(null) }
    var releaseInsTarget by remember { mutableStateOf<ProgressStatement?>(null) }
    var showNewSubcontract by remember { mutableStateOf(false) }
    var newSubStmtTarget by remember { mutableStateOf<SubcontractAgreement?>(null) }
    var paySubStmtTarget by remember { mutableStateOf<SubcontractStatement?>(null) }
    var showNewDailyLog by remember { mutableStateOf(false) }
    var showNewGuarantee by remember { mutableStateOf(false) }
    var escalateLogTarget by remember { mutableStateOf<DailySiteLog?>(null) }

    val matchedClient = remember(clients, contract.clientId) {
        clients.firstOrNull { it.id == contract.clientId }
    }

    FullScreenModalDialog(onDismissRequest = onDismiss) { safeInsets ->
        Scaffold(
            contentWindowInsets = safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                ShamsiCalendar.toPersianDigits("${contract.contractCode} — ${contract.title}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${contract.clientName} • ${contract.statusEnum().labelFa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onEditContract, modifier = Modifier.testTag("edit_contract_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش پیمان")
                        }
                        if (viewModel.isAdmin) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف پیمان", tint = FailCrimson)
                            }
                        }
                    }
                )
            }
        ) { innerPad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad)
                    .consumeWindowInsets(innerPad)
                    .imePadding()
            ) {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                    }
                }

                when (selectedTab) {
                    // ---------- TAB 0: P&L + METADATA + ADDENDA ----------
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("گزارش لحظه‌ای سود و زیان پیمان (Contract P&L)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("مبلغ مؤثر پیمان (با الحاقیه‌ها): ${ShamsiCalendar.formatRial(pnlSummary.contractTotalAmount)}")
                                    Text("کارکرد ناخالص تاییدشده (درآمد ۴۳۰۰): ${ShamsiCalendar.formatRial(pnlSummary.cumulativeApprovedGross)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    Text("وصولی نقدی از کارفرما: ${ShamsiCalendar.formatRial(pnlSummary.totalCashCollected)} | مطالبات معوق: ${ShamsiCalendar.formatRial(pnlSummary.pendingClientReceivable)}")
                                    Text(
                                        "سپرده‌های نزد کارفرما — حسن انجام کار: ${ShamsiCalendar.formatRial(pnlSummary.heldPerformanceRetention)} | بیمه م۳۸: ${ShamsiCalendar.formatRial(pnlSummary.heldInsuranceRetention)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberSecondary
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text("هزینه پیمانکاران جزء (۵۱۵۰): ${ShamsiCalendar.formatRial(pnlSummary.subcontractCosts)}", style = MaterialTheme.typography.bodySmall)
                                    Text("خریدهای متصل به پروژه: ${ShamsiCalendar.formatRial(pnlSummary.linkedPurchaseCosts)}", style = MaterialTheme.typography.bodySmall)
                                    Text("حقوق و دستمزد تخصیصی: ${ShamsiCalendar.formatRial(pnlSummary.allocatedPayrollCosts)}", style = MaterialTheme.typography.bodySmall)
                                    if (pnlSummary.linkedCasesCosts > 0.0) {
                                        Text("هزینه پرونده‌های ارزیابی متصل: ${ShamsiCalendar.formatRial(pnlSummary.linkedCasesCosts)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (pnlSummary.linkedCoursesCosts > 0.0) {
                                        Text("هزینه دوره‌های آموزشی متصل: ${ShamsiCalendar.formatRial(pnlSummary.linkedCoursesCosts)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("سایر هزینه‌ها / مالیات تکلیفی و جرائم: ${ShamsiCalendar.formatRial(pnlSummary.directContractExpenses)}", style = MaterialTheme.typography.bodySmall)
                                    Text("جمع کل بهای تمام‌شده و هزینه‌ها: ${ShamsiCalendar.formatRial(pnlSummary.totalCosts)}", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "سود / زیان خالص پروژه: ${ShamsiCalendar.formatRial(pnlSummary.netProfit)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pnlSummary.netProfit >= 0) PassEmerald else FailCrimson
                                    )
                                }
                            }
                        }

                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("پرونده‌های ارزیابی و دوره‌های آموزشی ذیل پیمان", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (viewModel.canManageCaseFinance || viewModel.canCreateOrManageCourses) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (viewModel.canManageCaseFinance) {
                                                OutlinedButton(
                                                    onClick = { onCreateLinkedCase(contract) },
                                                    modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("contract_create_linked_case_button")
                                                ) {
                                                    Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("+ پرونده بازرسی ذیل پیمان")
                                                }
                                            }
                                            if (viewModel.canCreateOrManageCourses) {
                                                OutlinedButton(
                                                    onClick = { onCreateLinkedCourse(contract) },
                                                    modifier = Modifier.weight(1f).widthIn(min = 140.dp).testTag("contract_create_linked_course_button")
                                                ) {
                                                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("+ دوره آموزشی ذیل پیمان")
                                                }
                                            }
                                        }
                                    }
                                    if (linkedCases.isEmpty() && linkedCourses.isEmpty()) {
                                        Text(
                                            "هنوز پرونده بازرسی یا دوره آموزشی به این پیمان متصل نشده است.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        linkedCases.forEach { cs ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenLinkedCase(cs.id) }
                                                    .testTag("contract_linked_case_${cs.caseNo}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits("پرونده ${cs.caseNo} — ${cs.serviceName}"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            "کارشناس: ${cs.expertName.ifBlank { "-" }} | نتیجه: ${cs.overallResult.ifBlank { "در حال اجرا" }}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    StageBadge(cs.stage)
                                                }
                                            }
                                        }
                                        linkedCourses.forEach { crs ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenLinkedCourse(crs.id) }
                                                    .testTag("contract_linked_course_${crs.courseCode}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits("دوره ${crs.courseCode} — ${crs.title}"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits("مدرس: ${crs.instructorName.ifBlank { "-" }} | فراگیران: ${crs.attendees.size} نفر"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Text(
                                                        crs.statusEnum().labelFa,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("مشخصات قرارداد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("موضوع: ${contract.subject.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                    Text("حوزه: ${contract.serviceDomainEnum().labelFa} | مرکز هزینه: ${contract.costCenterEnum().labelFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    if (contract.setadTenderNo.isNotBlank()) {
                                        Text(ShamsiCalendar.toPersianDigits("شماره سامانه ستاد: ${contract.setadTenderNo}"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("نوع: ${contract.typeEnum().labelFa} | ضریب پیمان: ${contract.boqCoefficient}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "تاریخ انعقاد: ${contract.signedDateShamsi.ifBlank { "-" }} | شروع: ${contract.startDateShamsi.ifBlank { "-" }} | خاتمه: ${contract.effectiveEndDateShamsi().ifBlank { "-" }}"
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "پیش‌پرداخت: ${contract.prepaymentPercent}٪ (دریافت‌شده: ${ShamsiCalendar.formatRial(contract.prepaymentReceived)}) | حسن انجام کار: ${contract.performanceRetentionPercent}٪ | بیمه م۳۸: ${contract.insuranceRetentionPercent}٪"
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (contract.projectAddress.isNotBlank()) {
                                        Text("محل اجرا: ${contract.projectAddress}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (viewModel.canManageContractFinancials) {
                                        OutlinedButton(
                                            onClick = { showPrepaymentDialog = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("ثبت دریافت پیش‌پرداخت پیمان (سند ۱۱۰۰ / ۲۲۶۰)")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("الحاقیه‌ها و تغییرات (${contract.addenda.size})"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(onClick = { showAddendumDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("الحاقیه جدید")
                                }
                            }
                        }

                        items(contract.addenda, key = { it.addendumId.ifBlank { it.title } }) { add ->
                            Card(shape = MaterialTheme.shapes.small) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${add.addendumNo} — ${add.title}", fontWeight = FontWeight.Bold)
                                    Text("تاریخ: ${ShamsiCalendar.toPersianDigits(add.dateShamsi)} | تغییر مبلغ: ${ShamsiCalendar.formatRial(add.amountDelta)}", style = MaterialTheme.typography.bodySmall)
                                    if (add.newEndDateShamsi.isNotBlank()) {
                                        Text("تاریخ خاتمه جدید: ${ShamsiCalendar.toPersianDigits(add.newEndDateShamsi)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (add.description.isNotBlank()) {
                                        Text(add.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // ---------- TAB 1: BOQ ----------
                    1 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        editingBoqItem = ContractBoqItem(
                                            itemId = UUID.randomUUID().toString().take(8),
                                            rowCode = "${contract.boqItems.size + 1}"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("افزودن ردیف فهرست‌بها / شکست کار (BOQ)")
                                }
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "جمع برآورد BOQ (با ضریب ${contract.boqCoefficient}): ${ShamsiCalendar.formatRial(contract.boqTotalAmount())}"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(contract.boqItems, key = { it.itemId.ifBlank { it.rowCode + it.description } }) { row ->
                            Card(shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${row.rowCode}. ${row.description}", fontWeight = FontWeight.Bold)
                                        Text(
                                            ShamsiCalendar.toPersianDigits("${ShamsiCalendar.formatPlainNumber(row.quantity)} ${row.unit} × ${ShamsiCalendar.formatRial(row.unitPrice, "")} = ${ShamsiCalendar.formatRial(row.totalAmount(contract.boqCoefficient))}"),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingBoqItem = row }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش ردیف")
                                        }
                                        IconButton(onClick = {
                                            val updated = contract.copy(boqItems = contract.boqItems.filterNot { it.itemId == row.itemId && it.description == row.description })
                                            viewModel.saveContract(updated)
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف ردیف", tint = FailCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---------- TAB 2: PROGRESS STATEMENTS & RETENTIONS ----------
                    2 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(
                                onClick = {
                                    editingStatement = ProgressStatement(
                                        contractId = contract.id,
                                        contractCode = contract.contractCode,
                                        periodFromShamsi = viewModel.effectiveDateShamsi(),
                                        periodToShamsi = viewModel.effectiveDateShamsi(),
                                        statementDateShamsi = viewModel.effectiveDateShamsi()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("new_progress_statement_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("صدور صورت‌وضعیت جدید")
                            }
                            if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                OutlinedButton(
                                    onClick = { showSealLayoutEditor = true },
                                    modifier = Modifier.fillMaxWidth().testTag("open_statement_seal_layout_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تنظیم محل مهر و امضای صورت‌وضعیت")
                                }
                            }
                        }
                        items(statements.sortedByDescending { it.statementNo }, key = { it.id }) { st ->
                            val stColor = when (st.statusEnum()) {
                                StatementStatus.DRAFT -> MaterialTheme.colorScheme.secondary
                                StatementStatus.SUBMITTED -> AmberSecondary
                                StatementStatus.APPROVED -> PassEmerald
                            }
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("${st.statementCode}${if (st.isFinal) " (قطعی)" else ""}"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                st.statusEnum().labelFa,
                                                color = stColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        ShamsiCalendar.toPersianDigits("تاریخ: ${st.statementDateShamsi} (دوره ${st.periodFromShamsi} تا ${st.periodToShamsi})"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text("کارکرد دوره: ${ShamsiCalendar.formatRial(st.grossAmount)} | تعدیل: ${ShamsiCalendar.formatRial(st.adjustmentAmount)} | ارزش افزوده: ${ShamsiCalendar.formatRial(st.vatAmount)}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "کسورات — پیش‌پرداخت: ${ShamsiCalendar.formatRial(st.prepaymentDeduction, "")} | حسن انجام: ${ShamsiCalendar.formatRial(st.performanceRetention, "")} | بیمه م۳۸: ${ShamsiCalendar.formatRial(st.insuranceRetention, "")} | تکلیفی/جریمه: ${ShamsiCalendar.formatRial(st.taxDeduction + st.penaltyDeduction, "")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "خالص قابل دریافت: ${ShamsiCalendar.formatRial(st.netPayable)}  |  وصول‌شده: ${ShamsiCalendar.formatRial(st.paidAmount)}  |  مانده: ${ShamsiCalendar.formatRial(st.balanceDue())}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (st.balanceDue() > 0) AmberSecondary else PassEmerald,
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (st.statusEnum() != StatementStatus.APPROVED) {
                                            OutlinedButton(onClick = { editingStatement = st }) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ویرایش")
                                            }
                                            if (st.statusEnum() == StatementStatus.DRAFT) {
                                                OutlinedButton(onClick = { viewModel.saveProgressStatement(contract, st, submitToClient = true) }) {
                                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ارسال به کارفرما")
                                                }
                                            }
                                            if (viewModel.canManageContractFinancials) {
                                                Button(
                                                    onClick = { viewModel.approveProgressStatement(contract, st) },
                                                    modifier = Modifier.testTag("approve_statement_${st.statementCode}")
                                                ) {
                                                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("تأیید و سند")
                                                }
                                            }
                                        } else {
                                            if (viewModel.canManageContractFinancials && st.balanceDue() > 0.0) {
                                                Button(onClick = { payStatementTarget = st }) {
                                                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("دریافت وجه")
                                                }
                                            }
                                            if (viewModel.canManageContractFinancials && !st.performanceRetentionReleased && st.performanceRetention > 0.0) {
                                                OutlinedButton(onClick = { viewModel.releasePerformanceRetention(contract, st) }) {
                                                    Text("آزادسازی سپرده حسن انجام کار")
                                                }
                                            } else if (st.performanceRetentionReleased) {
                                                Text("سپرده حسن انجام کار آزاد شد ✓", style = MaterialTheme.typography.labelSmall, color = PassEmerald)
                                            }
                                            if (viewModel.canManageContractFinancials && !st.insuranceRetentionReleased && st.insuranceRetention > 0.0) {
                                                OutlinedButton(onClick = { releaseInsTarget = st }) {
                                                    Text("آزادسازی سپرده بیمه م۳۸")
                                                }
                                            } else if (st.insuranceRetentionReleased) {
                                                Text("سپرده بیمه (مفاصاحساب ${st.insuranceClearanceNo}) آزاد شد ✓", style = MaterialTheme.typography.labelSmall, color = PassEmerald)
                                            }
                                        }
                                        OutlinedButton(onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                ErpPdfGenerator.exportProgressStatementPdf(
                                                    context = context,
                                                    workspace = workspace,
                                                    contract = contract,
                                                    statement = st,
                                                    client = matchedClient,
                                                    useDigitalStamp = true
                                                )
                                            }
                                        }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("خروجی PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---------- TAB 3: SUBCONTRACTORS ----------
                    3 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(onClick = { showNewSubcontract = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت قرارداد پیمانکار جزء جدید")
                            }
                        }
                        items(subcontracts, key = { it.id }) { sub ->
                            val subStmts = subcontractStatements.filter { it.subcontractId == sub.id }.sortedByDescending { it.statementNo }
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${sub.supplierName} — ${sub.scopeTitle}", fontWeight = FontWeight.Bold)
                                    Text(
                                        ShamsiCalendar.toPersianDigits("کد: ${sub.subcontractCode} | مبلغ کل: ${ShamsiCalendar.formatRial(sub.totalAmount)} | سپرده: ${sub.retentionPercent}٪"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (viewModel.canManageContractFinancials) {
                                        OutlinedButton(onClick = { newSubStmtTarget = sub }) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ثبت صورت‌وضعیت پیمانکار جزء (سند ۵۱۵۰)")
                                        }
                                    }
                                    subStmts.forEach { ss ->
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(8.dp)) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits("صورت‌وضعیت #${ss.statementNo} (${ss.dateShamsi}) — ${ss.description}"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    "کارکرد: ${ShamsiCalendar.formatRial(ss.grossAmount)} | خالص پرداختنی: ${ShamsiCalendar.formatRial(ss.netPayable)} | پرداخت‌شده: ${ShamsiCalendar.formatRial(ss.paidAmount)}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                if (viewModel.canManageContractFinancials && ss.balanceDue() > 0.0) {
                                                    Button(onClick = { paySubStmtTarget = ss }) {
                                                        Text("پرداخت بانکی (${ShamsiCalendar.formatRial(ss.balanceDue())})")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---------- TAB 4: DAILY SITE LOGS & GUARANTEES ----------
                    4 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("ضمانت‌نامه‌های بانکی (${contract.guarantees.size})"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(onClick = { showNewGuarantee = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ضمانت‌نامه")
                                }
                            }
                        }
                        items(contract.guarantees, key = { it.guaranteeId.ifBlank { it.guaranteeNo } }) { g ->
                            val expiringSoon = !g.released && g.expiryDateShamsi.isNotBlank() &&
                                ShamsiCalendar.daysBetweenShamsi(today, g.expiryDateShamsi) <= 30
                            Card(shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${g.typeEnum().labelFa} (${g.bankName})", fontWeight = FontWeight.Bold)
                                        Text(
                                            ShamsiCalendar.toPersianDigits("شماره: ${g.guaranteeNo} | مبلغ: ${ShamsiCalendar.formatRial(g.amount)} | سررسید: ${g.expiryDateShamsi}"),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (expiringSoon) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("نزدیک به سررسید یا منقضی (نیاز به تمدید/ابطال)", style = MaterialTheme.typography.labelSmall, color = AmberSecondary)
                                            }
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        val updatedList = contract.guarantees.map { item ->
                                            if (item.guaranteeId == g.guaranteeId && item.guaranteeNo == g.guaranteeNo) item.copy(released = !item.released) else item
                                        }
                                        viewModel.saveContract(contract.copy(guarantees = updatedList))
                                    }) {
                                        Text(if (g.released) "آزادشده ✓" else "ثبت استرداد")
                                    }
                                }
                            }
                        }

                        item {
                            HorizontalDivider()
                            Spacer(Modifier.size(4.dp))
                            Button(
                                onClick = { showNewDailyLog = true },
                                modifier = Modifier.fillMaxWidth().testTag("new_daily_site_log_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت گزارش روزانه کارگاه (Daily Site Log)")
                            }
                        }
                        items(dailyLogs, key = { it.id }) { log ->
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("گزارش ${log.dateShamsi} • سرپرست: ${log.supervisorName.ifBlank { "-" }}"),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            ShamsiCalendar.toPersianDigits("نفرات: ${log.manpowerCount} | پیشرفت: ${log.dailyProgressPercent}٪"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(log.workSummary, style = MaterialTheme.typography.bodySmall)
                                    if (log.activeEquipmentNames.isNotEmpty()) {
                                        Text("ماشین‌آلات فعال: ${log.activeEquipmentNames.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (log.delaysAndObstacles.isNotBlank()) {
                                        Text("موانع / تأخیرات: ${log.delaysAndObstacles}", style = MaterialTheme.typography.bodySmall, color = AmberSecondary)
                                    }
                                    if (log.ptwPermitsCount > 0 || log.ptwNotes.isNotBlank()) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("مجوز کار PTW: ${log.ptwPermitsCount} مورد — ${log.ptwNotes}"),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (log.photos.isNotEmpty()) {
                                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            log.photos.forEach { ph ->
                                                val bmp = WatermarkedPhotoHelper.rememberDecodedBase64Bitmap(ph.thumbnailBase64)
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = ph.caption,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(90.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (log.ncId.isBlank()) {
                                        OutlinedButton(onClick = { escalateLogTarget = log }) {
                                            Icon(Icons.Default.ReportProblem, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ثبت عدم انطباق کارگاهی (ارسال به کارتابل NC)")
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PassEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("عدم انطباق در کارتابل NC ثبت شده است ✓", style = MaterialTheme.typography.labelSmall, color = PassEmerald)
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

    if (showPrepaymentDialog) {
        var amtStr by remember { mutableStateOf("") }
        var refNo by remember { mutableStateOf("") }
        var dateSh by remember { mutableStateOf(viewModel.effectiveDateShamsi()) }
        AlertDialog(
            onDismissRequest = { showPrepaymentDialog = false },
            title = { Text("دریافت پیش‌پرداخت پیمان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ پیش‌پرداخت (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("شماره فیش / ارجاع") }, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(value = dateSh, label = "تاریخ دریافت", onDateSelected = { dateSh = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0, onClick = {
                    viewModel.receiveContractPrepayment(contract, ShamsiCalendar.parseAmount(amtStr), dateSh, refNo)
                    showPrepaymentDialog = false
                }) { Text("ثبت دریافت و سند") }
            },
            dismissButton = { OutlinedButton(onClick = { showPrepaymentDialog = false }) { Text("انصراف") } }
        )
    }

    if (showAddendumDialog) {
        AddendumEditorDialog(
            defaultDate = viewModel.effectiveDateShamsi(),
            nextNo = "ADD-${contract.addenda.size + 1}",
            onDismiss = { showAddendumDialog = false },
            onSave = { add ->
                viewModel.saveContract(contract.copy(addenda = contract.addenda + add))
                showAddendumDialog = false
            }
        )
    }

    editingBoqItem?.let { item ->
        var code by remember(item.itemId) { mutableStateOf(item.rowCode) }
        var desc by remember(item.itemId) { mutableStateOf(item.description) }
        var unit by remember(item.itemId) { mutableStateOf(item.unit) }
        var qtyStr by remember(item.itemId) { mutableStateOf(item.quantity.toString()) }
        var priceStr by remember(item.itemId) { mutableStateOf(if (item.unitPrice > 0) item.unitPrice.toLong().toString() else "") }
        AlertDialog(
            onDismissRequest = { editingBoqItem = null },
            title = { Text("ردیف فهرست‌بها / شکست کار") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد ردیف") }, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("واحد") }, modifier = Modifier.weight(1.2f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح عملیات *") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مقدار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true), modifier = Modifier.weight(0.9f))
                        OutlinedTextField(value = priceStr, onValueChange = { priceStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("بهای واحد (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1.1f))
                    }
                }
            },
            confirmButton = {
                Button(enabled = desc.isNotBlank(), onClick = {
                    val savedRow = item.copy(
                        rowCode = code.trim(),
                        description = desc.trim(),
                        unit = unit.trim().ifBlank { "واحد" },
                        quantity = ShamsiCalendar.parseDoubleOrNull(qtyStr) ?: 1.0,
                        unitPrice = ShamsiCalendar.parseAmount(priceStr)
                    )
                    val idx = contract.boqItems.indexOfFirst { it.itemId == savedRow.itemId && savedRow.itemId.isNotBlank() }
                    val newList = if (idx >= 0) {
                        contract.boqItems.toMutableList().apply { set(idx, savedRow) }
                    } else {
                        contract.boqItems + savedRow
                    }
                    viewModel.saveContract(contract.copy(boqItems = newList))
                    editingBoqItem = null
                }) { Text("ذخیره") }
            },
            dismissButton = { OutlinedButton(onClick = { editingBoqItem = null }) { Text("انصراف") } }
        )
    }

    editingStatement?.let { st ->
        StatementEditorDialog(
            contract = contract,
            initial = st,
            existingStatements = statements,
            defaultDateShamsi = viewModel.effectiveDateShamsi(),
            canApproveImmediately = viewModel.canManageContractFinancials,
            onDismiss = { editingStatement = null },
            onSave = { built, submit, approveNow ->
                if (approveNow && viewModel.canManageContractFinancials) {
                    viewModel.saveProgressStatement(contract, built, submitToClient = true) { savedId ->
                        viewModel.approveProgressStatement(contract, built.copy(id = savedId, statementCode = built.statementCode.ifBlank { "${contract.contractCode}-PS-${(statements.maxOfOrNull { it.statementNo } ?: 0) + 1}" }))
                    }
                } else {
                    viewModel.saveProgressStatement(contract, built, submitToClient = submit)
                }
                editingStatement = null
            }
        )
    }

    payStatementTarget?.let { st ->
        var amtStr by remember(st.id) { mutableStateOf(st.balanceDue().toLong().toString()) }
        var method by remember(st.id) { mutableStateOf("واریز بانکی") }
        var refNo by remember(st.id) { mutableStateOf("") }
        var dateSh by remember(st.id) { mutableStateOf(viewModel.effectiveDateShamsi()) }
        AlertDialog(
            onDismissRequest = { payStatementTarget = null },
            title = { Text("دریافت وجه صورت‌وضعیت ${st.statementCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ دریافتی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("روش پرداخت") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("شماره پیگیری") }, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(value = dateSh, label = "تاریخ واریز", onDateSelected = { dateSh = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0, onClick = {
                    viewModel.recordStatementPayment(contract, st, ShamsiCalendar.parseAmount(amtStr), method, refNo, dateSh)
                    payStatementTarget = null
                }) { Text("ثبت دریافت و سند") }
            },
            dismissButton = { OutlinedButton(onClick = { payStatementTarget = null }) { Text("انصراف") } }
        )
    }

    releaseInsTarget?.let { st ->
        var clearanceNo by remember(st.id) { mutableStateOf("") }
        var dateSh by remember(st.id) { mutableStateOf(viewModel.effectiveDateShamsi()) }
        AlertDialog(
            onDismissRequest = { releaseInsTarget = null },
            title = { Text("آزادسازی سپرده بیمه ماده ۳۸") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مبلغ سپرده بیمه قابل آزادسازی: ${ShamsiCalendar.formatRial(st.insuranceRetention)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = clearanceNo, onValueChange = { clearanceNo = it }, label = { Text("شماره مفاصاحساب سازمان تأمین اجتماعی *") }, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(value = dateSh, label = "تاریخ آزادسازی", onDateSelected = { dateSh = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = clearanceNo.isNotBlank(), onClick = {
                    viewModel.releaseInsuranceRetention(contract, st, clearanceNo, dateSh)
                    releaseInsTarget = null
                }) { Text("آزادسازی و سند") }
            },
            dismissButton = { OutlinedButton(onClick = { releaseInsTarget = null }) { Text("انصراف") } }
        )
    }

    if (showNewSubcontract) {
        SubcontractEditorDialog(
            contract = contract,
            suppliers = suppliers,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showNewSubcontract = false },
            onSave = {
                viewModel.saveSubcontract(it)
                showNewSubcontract = false
            }
        )
    }

    newSubStmtTarget?.let { sub ->
        var dateSh by remember(sub.id) { mutableStateOf(viewModel.effectiveDateShamsi()) }
        var desc by remember(sub.id) { mutableStateOf("") }
        var grossStr by remember(sub.id) { mutableStateOf("") }
        var retStr by remember(sub.id) { mutableStateOf("0") }
        var otherStr by remember(sub.id) { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { newSubStmtTarget = null },
            title = { Text("صورت‌وضعیت پیمانکار جزء (${sub.supplierName})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = dateSh, label = "تاریخ", onDateSelected = { dateSh = it }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح کارکرد") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = grossStr, onValueChange = {
                        val clean = ShamsiCalendar.stripNumericSeparators(it)
                        grossStr = clean
                        val g = ShamsiCalendar.parseAmount(clean)
                        retStr = kotlin.math.round(g * sub.retentionPercent / 100.0).toLong().toString()
                    }, label = { Text("مبلغ ناخالص کارکرد (ریال) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = retStr, onValueChange = { retStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("کسر سپرده حسن انجام / بیمه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = otherStr, onValueChange = { otherStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("سایر کسورات / مساعده") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = ShamsiCalendar.parseAmount(grossStr) > 0, onClick = {
                    viewModel.recordSubcontractStatement(
                        contract = contract,
                        sub = sub,
                        dateShamsi = dateSh,
                        description = desc.trim(),
                        grossAmount = ShamsiCalendar.parseAmount(grossStr),
                        retentionAmount = ShamsiCalendar.parseAmount(retStr),
                        otherDeductions = ShamsiCalendar.parseAmount(otherStr)
                    )
                    newSubStmtTarget = null
                }) { Text("ثبت و سند ۵۱۵۰/۲۲۵۰") }
            },
            dismissButton = { OutlinedButton(onClick = { newSubStmtTarget = null }) { Text("انصراف") } }
        )
    }

    paySubStmtTarget?.let { ss ->
        var amtStr by remember(ss.id) { mutableStateOf(ss.balanceDue().toLong().toString()) }
        var refNo by remember(ss.id) { mutableStateOf("") }
        var dateSh by remember(ss.id) { mutableStateOf(viewModel.effectiveDateShamsi()) }
        AlertDialog(
            onDismissRequest = { paySubStmtTarget = null },
            title = { Text("پرداخت به پیمانکار جزء (${ss.supplierName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ پرداخت (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("شماره فیش بانکی") }, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(value = dateSh, label = "تاریخ پرداخت", onDateSelected = { dateSh = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = ShamsiCalendar.parseAmount(amtStr) > 0, onClick = {
                    viewModel.paySubcontractStatement(contract, ss, ShamsiCalendar.parseAmount(amtStr), "واریز بانکی", refNo, dateSh)
                    paySubStmtTarget = null
                }) { Text("پرداخت و سند ۲۲۵۰/۱۱۰۰") }
            },
            dismissButton = { OutlinedButton(onClick = { paySubStmtTarget = null }) { Text("انصراف") } }
        )
    }

    if (showNewDailyLog) {
        DailySiteLogDialog(
            contract = contract,
            staff = staff,
            equipment = equipment,
            defaultDateShamsi = viewModel.effectiveDateShamsi(),
            onDismiss = { showNewDailyLog = false },
            onSave = {
                viewModel.saveDailySiteLog(it)
                showNewDailyLog = false
            }
        )
    }

    if (showNewGuarantee) {
        GuaranteeEditorDialog(
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showNewGuarantee = false },
            onSave = { g ->
                viewModel.saveContract(contract.copy(guarantees = contract.guarantees + g))
                showNewGuarantee = false
            }
        )
    }

    escalateLogTarget?.let { log ->
        var desc by remember(log.id) { mutableStateOf(log.delaysAndObstacles.ifBlank { log.ptwNotes }) }
        var due by remember(log.id) { mutableStateOf(ShamsiCalendar.addDaysShamsi(viewModel.effectiveDateShamsi(), 7)) }
        AlertDialog(
            onDismissRequest = { escalateLogTarget = null },
            title = { Text("ثبت عدم انطباق کارگاهی (ارسال به NC)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح مغایرت ایمنی / فنی کارگاه *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(value = due, label = "مهلت اقدام اصلاحی", onDateSelected = { due = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = desc.isNotBlank(), onClick = {
                    viewModel.escalateDailyLogToNc(contract, log, desc, due)
                    escalateLogTarget = null
                }) { Text("ثبت در کارتابل NC") }
            },
            dismissButton = { OutlinedButton(onClick = { escalateLogTarget = null }) { Text("انصراف") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف پیمان ${contract.contractCode}", color = FailCrimson) },
            text = { Text("آیا این پیمان از سیستم حذف شود؟ (پیمان‌های دارای صورت‌وضعیت تأییدشده یا سند حسابداری قابل حذف نیستند.)") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.deleteContract(contract) {
                            showDeleteConfirm = false
                            onDismiss()
                        }
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") } }
        )
    }

    if (showSealLayoutEditor && (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance)) {
        InvoiceLayoutEditorDialog(
            workspace = workspace,
            initialScope = DocumentSealScope.PROGRESS_STATEMENT,
            sellerSignerNameFallback = contract.managerName,
            clientSignerNameFallback = contract.clientName,
            isAdmin = viewModel.isAdmin,
            onDismiss = { showSealLayoutEditor = false },
            onSaveLayout = { json ->
                viewModel.saveWorkspaceInvoiceLayout(json)
                showSealLayoutEditor = false
            },
            onSaveSeals = { stampB64, dirSigB64, techName, techSigB64 ->
                viewModel.saveWorkspaceCertificateSeals(stampB64, dirSigB64, techName, techSigB64)
            }
        )
    }
}

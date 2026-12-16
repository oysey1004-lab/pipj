package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.Client
import com.example.model.ContractBoqItem
import com.example.model.ContractPnlSummary
import com.example.model.ContractProject
import com.example.model.ContractServiceDomain
import com.example.model.ContractStatus
import com.example.model.ContractType
import com.example.model.CostCenter
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.ProgressStatement
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.StatementStatus
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContractingScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    contracts: List<ContractProject>,
    statementsMap: Map<String, List<ProgressStatement>>,
    subcontractStatementsMap: Map<String, List<SubcontractStatement>>,
    contractPnlMap: Map<String, ContractPnlSummary>,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    clients: List<Client>,
    staff: List<StaffMember>,
    suppliers: List<Supplier>,
    equipment: List<EquipmentItem>,
    pendingOpenContractId: String? = null,
    onPendingOpenContractConsumed: () -> Unit = {},
    onOpenLinkedCase: (String) -> Unit = {},
    onOpenLinkedCourse: (String) -> Unit = {},
    onCreateLinkedCase: (ContractProject) -> Unit = {},
    onCreateLinkedCourse: (ContractProject) -> Unit = {}
) {
    val today = remember { ShamsiCalendar.todayShamsi() }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ContractStatus?>(null) }
    var domainFilter by remember { mutableStateOf<ContractServiceDomain?>(null) }
    var onlySetadFilter by remember { mutableStateOf(false) }
    var editingContract by remember { mutableStateOf<ContractProject?>(null) }
    var selectedContractId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingOpenContractId, contracts) {
        val target = pendingOpenContractId?.takeIf { it.isNotBlank() }
        if (target != null && contracts.any { it.id == target }) {
            selectedContractId = target
            onPendingOpenContractConsumed()
        }
    }

    val filtered = remember(contracts, search, statusFilter, domainFilter, onlySetadFilter) {
        contracts.filter { c ->
            val matchStatus = statusFilter == null || c.statusEnum() == statusFilter
            val matchDomain = domainFilter == null || c.serviceDomainEnum() == domainFilter
            val matchSetad = !onlySetadFilter || c.setadTenderNo.isNotBlank()
            val q = search.trim()
            val matchQ = q.isEmpty() || c.title.contains(q, true) || c.contractCode.contains(q, true) ||
                c.clientName.contains(q, true) || c.managerName.contains(q, true) ||
                c.setadTenderNo.contains(q, true)
            matchStatus && matchDomain && matchSetad && matchQ
        }
    }

    val linkedCasesCountMap = remember(cases) {
        cases.filter { it.contractId.isNotBlank() }.groupingBy { it.contractId }.eachCount()
    }
    val linkedCoursesCountMap = remember(courses) {
        courses.filter { it.contractId.isNotBlank() }.groupingBy { it.contractId }.eachCount()
    }

    val totalEffectiveVolume = remember(contracts) { contracts.sumOf { it.effectiveTotalAmount() } }
    val totalHeldRetention = remember(statementsMap) {
        statementsMap.values.flatten()
            .filter { it.statusEnum() == StatementStatus.APPROVED }
            .sumOf {
                (if (it.performanceRetentionReleased) 0.0 else it.performanceRetention) +
                    (if (it.insuranceRetentionReleased) 0.0 else it.insuranceRetention)
            }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (viewModel.canEditContractingOps || viewModel.canManageContractFinancials) {
                FloatingActionButton(
                    onClick = {
                        editingContract = ContractProject(
                            signedDateShamsi = viewModel.effectiveDateShamsi(),
                            startDateShamsi = viewModel.effectiveDateShamsi(),
                            endDateShamsi = ShamsiCalendar.addMonthsShamsi(viewModel.effectiveDateShamsi(), 12),
                            vatSubject = true,
                            vatPercent = workspace.vatPercent,
                            performanceRetentionPercent = 10.0,
                            insuranceRetentionPercent = 5.0
                        )
                    },
                    modifier = Modifier.testTag("add_contract_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "پیمان جدید")
                }
            }
        }
    ) { innerPad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مدیریت پیمان‌ها، سامانه ستاد و اجرای پروژه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                ShamsiCalendar.toPersianDigits("پیمان‌های فعال: ${contracts.count { it.statusEnum() == ContractStatus.ACTIVE }} از ${contracts.size}"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (viewModel.canManageContractFinancials) {
                                Text(
                                    "حجم کل قراردادها: ${ShamsiCalendar.formatRial(totalEffectiveVolume)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "سپرده‌های نزد کارفرمایان: ${ShamsiCalendar.formatRial(totalHeldRetention)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("جستجوی کد پیمان، عنوان، شماره ستاد، کارفرما یا سرپرست...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contract_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text(ShamsiCalendar.toPersianDigits("همه (${contracts.size})")) }
                        )
                        ContractStatus.entries.forEach { st ->
                            val cnt = contracts.count { it.statusEnum() == st }
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st },
                                label = { Text(ShamsiCalendar.toPersianDigits("${st.labelFa} ($cnt)")) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = onlySetadFilter,
                            onClick = { onlySetadFilter = !onlySetadFilter },
                            label = { Text(ShamsiCalendar.toPersianDigits("سامانه ستاد (${contracts.count { it.setadTenderNo.isNotBlank() }})")) },
                            modifier = Modifier.testTag("filter_contracts_setad")
                        )
                        FilterChip(
                            selected = domainFilter == null,
                            onClick = { domainFilter = null },
                            label = { Text("همه حوزه‌ها") }
                        )
                        ContractServiceDomain.entries.forEach { dm ->
                            FilterChip(
                                selected = domainFilter == dm,
                                onClick = { domainFilter = if (domainFilter == dm) null else dm },
                                label = { Text(dm.labelFa) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Engineering,
                        title = "پیمانی ثبت نشده است",
                        subtitle = "برای ثبت قرارداد پیمانکاری، ارزیابی ایمنی پیمانی یا آموزش سامانه ستاد، دکمه + را بزنید."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { contract ->
                    val stmts = statementsMap[contract.id].orEmpty()
                    val pnl = contractPnlMap[contract.id]
                        ?: ContractPnlSummary(contractTotalAmount = contract.effectiveTotalAmount())
                    val linkedCaseCount = linkedCasesCountMap[contract.id] ?: 0
                    val linkedCourseCount = linkedCoursesCountMap[contract.id] ?: 0
                    val expiringGuarantees = contract.guarantees.count { g ->
                        !g.released && g.expiryDateShamsi.isNotBlank() &&
                            ShamsiCalendar.daysBetweenShamsi(today, g.expiryDateShamsi) <= 30
                    }
                    val statusColor = when (contract.statusEnum()) {
                        ContractStatus.ACTIVE -> PassEmerald
                        ContractStatus.DRAFT -> MaterialTheme.colorScheme.secondary
                        ContractStatus.SUSPENDED -> AmberSecondary
                        ContractStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                        ContractStatus.SETTLED -> PassEmerald
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedContractId = contract.id }
                            .testTag("contract_card_${contract.contractCode}"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("${contract.contractCode}  •  ${contract.title}"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "کارفرما: ${contract.clientName.ifBlank { "-" }}  |  سرپرست: ${contract.managerName.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        contract.statusEnum().labelFa,
                                        color = statusColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        contract.serviceDomainEnum().labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                if (contract.setadTenderNo.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("ستاد: ${contract.setadTenderNo}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    "نوع: ${contract.typeEnum().labelFa}  |  پایان: ${contract.effectiveEndDateShamsi().ifBlank { "-" }}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val progressFrac = (pnl.financialProgressPercent / 100.0).toFloat().coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "پیشرفت مالی تاییدشده: ${String.format("%.1f", pnl.financialProgressPercent)}٪"
                                        ),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        "مبلغ کل: ${ShamsiCalendar.formatRial(contract.effectiveTotalAmount())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progressFrac },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("${stmts.size} صورت‌وضعیت"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (linkedCaseCount > 0) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("• $linkedCaseCount پرونده ارزیابی"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (linkedCourseCount > 0) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("• $linkedCourseCount دوره آموزشی"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (viewModel.canManageContractFinancials) {
                                    Text(
                                        "سود ناخالص فعلی: ${ShamsiCalendar.formatRial(pnl.netProfit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pnl.netProfit >= 0) PassEmerald else FailCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (expiringGuarantees > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = AmberSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            ShamsiCalendar.toPersianDigits("$expiringGuarantees ضمانت‌نامه نزدیک سررسید"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingContract?.let { initial ->
        ContractEditorDialog(
            initial = initial,
            clients = clients,
            staff = staff,
            onDismiss = { editingContract = null },
            onSave = { saved ->
                viewModel.saveContract(saved) { id ->
                    editingContract = null
                    selectedContractId = id
                }
            }
        )
    }

    val liveSelected = contracts.firstOrNull { it.id == selectedContractId }
    if (liveSelected != null) {
        val livePnl = contractPnlMap[liveSelected.id] ?: viewModel.computeContractPnlFor(liveSelected)
        ContractDetailSheet(
            viewModel = viewModel,
            workspace = workspace,
            contract = liveSelected,
            statements = statementsMap[liveSelected.id].orEmpty(),
            subcontractStatements = subcontractStatementsMap[liveSelected.id].orEmpty(),
            cases = cases,
            courses = courses,
            clients = clients,
            staff = staff,
            suppliers = suppliers,
            equipment = equipment,
            pnlSummary = livePnl,
            onEditContract = { editingContract = liveSelected },
            onOpenLinkedCase = onOpenLinkedCase,
            onOpenLinkedCourse = onOpenLinkedCourse,
            onCreateLinkedCase = onCreateLinkedCase,
            onCreateLinkedCourse = onCreateLinkedCourse,
            onDismiss = { selectedContractId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContractEditorDialog(
    initial: ContractProject,
    clients: List<Client>,
    staff: List<StaffMember>,
    onDismiss: () -> Unit,
    onSave: (ContractProject) -> Unit
) {
    var contractCode by remember { mutableStateOf(initial.contractCode) }
    var title by remember { mutableStateOf(initial.title) }
    var selectedClientId by remember { mutableStateOf(initial.clientId) }
    var selectedClientName by remember { mutableStateOf(initial.clientName) }
    var selectedManagerId by remember { mutableStateOf(initial.managerId) }
    var selectedManagerName by remember { mutableStateOf(initial.managerName) }
    var contractType by remember { mutableStateOf(initial.typeEnum()) }
    var serviceDomain by remember { mutableStateOf(initial.serviceDomainEnum()) }
    var costCenter by remember { mutableStateOf(initial.costCenterEnum()) }
    var setadTenderNo by remember { mutableStateOf(initial.setadTenderNo) }
    var status by remember { mutableStateOf(initial.statusEnum()) }
    var subject by remember { mutableStateOf(initial.subject) }
    var projectAddress by remember { mutableStateOf(initial.projectAddress) }
    var gpsCoords by remember { mutableStateOf(initial.gpsCoords) }
    var signedDate by remember { mutableStateOf(initial.signedDateShamsi) }
    var startDate by remember { mutableStateOf(initial.startDateShamsi) }
    var endDate by remember { mutableStateOf(initial.endDateShamsi) }
    var initialAmountStr by remember { mutableStateOf(if (initial.initialAmount > 0) initial.initialAmount.toLong().toString() else "") }
    var boqCoeffStr by remember { mutableStateOf(initial.boqCoefficient.toString()) }
    var prepayPctStr by remember { mutableStateOf(initial.prepaymentPercent.toString()) }
    var perfRetPctStr by remember { mutableStateOf(initial.performanceRetentionPercent.toString()) }
    var insRetPctStr by remember { mutableStateOf(initial.insuranceRetentionPercent.toString()) }
    var taxPctStr by remember { mutableStateOf(initial.withholdingTaxPercent.toString()) }
    var vatSubject by remember { mutableStateOf(initial.vatSubject) }
    var vatPctStr by remember { mutableStateOf(initial.vatPercent.toString()) }
    var ssoWorkshopCode by remember { mutableStateOf(initial.ssoWorkshopCode) }
    var ssoContractRowCode by remember { mutableStateOf(initial.ssoContractRowCode) }
    var ssoCoefficientStr by remember { mutableStateOf(initial.ssoCoefficient.toString()) }

    val boqList = remember { mutableStateListOf<ContractBoqItem>().apply { addAll(initial.boqItems) } }
    var newBoqCode by remember { mutableStateOf("") }
    var newBoqDesc by remember { mutableStateOf("") }
    var newBoqUnit by remember { mutableStateOf("عدد / متر") }
    var newBoqQty by remember { mutableStateOf("1") }
    var newBoqPrice by remember { mutableStateOf("") }

    var clientMenu by remember { mutableStateOf(false) }
    var managerMenu by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }

    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "پیمان / پروژه جدید" else "ویرایش پیمان ${initial.contractCode}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان پیمان *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contract_title_input")
                )
                OutlinedTextField(
                    value = contractCode,
                    onValueChange = { contractCode = it },
                    label = { Text("کد پیمان (خالی = خودکار CNT-1405-...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = setadTenderNo,
                    onValueChange = { setadTenderNo = it },
                    label = { Text("شماره مناقصه / معامله در سامانه ستاد (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contract_setad_input")
                )

                Text("حوزه خدمت پیمان:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ContractServiceDomain.entries.forEach { dm ->
                        FilterChip(
                            selected = serviceDomain == dm,
                            onClick = {
                                serviceDomain = dm
                                costCenter = dm.defaultCostCenter
                            },
                            label = { Text(dm.labelFa) }
                        )
                    }
                }
                Text("مرکز هزینه ثبت سند حسابداری:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CostCenter.entries.forEach { cc ->
                        FilterChip(
                            selected = costCenter == cc,
                            onClick = { costCenter = cc },
                            label = { Text(cc.labelFa) }
                        )
                    }
                }

                if (clients.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = clientMenu, onExpandedChange = { clientMenu = it }) {
                        OutlinedTextField(
                            value = selectedClientName.ifBlank { "انتخاب کارفرما *" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("کارفرما *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(clientMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                            clients.forEach { cl ->
                                DropdownMenuItem(
                                    text = { Text(cl.name) },
                                    onClick = {
                                        selectedClientId = cl.id
                                        selectedClientName = cl.name
                                        clientMenu = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = selectedClientName,
                        onValueChange = { selectedClientName = it },
                        label = { Text("نام کارفرما *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = managerMenu, onExpandedChange = { managerMenu = it }) {
                        OutlinedTextField(
                            value = selectedManagerName.ifBlank { "انتخاب سرپرست کارگاه / پروژه" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("سرپرست پیمان / کارگاه") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(managerMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = managerMenu, onDismissRequest = { managerMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.name} (${st.rolesLabelFa(compact = true)})") },
                                    onClick = {
                                        selectedManagerId = st.id
                                        selectedManagerName = st.name
                                        managerMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = typeMenu, onExpandedChange = { typeMenu = it }) {
                    OutlinedTextField(
                        value = contractType.labelFa,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("نوع قرارداد") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                        ContractType.entries.forEach { t ->
                            DropdownMenuItem(text = { Text(t.labelFa) }, onClick = { contractType = t; typeMenu = false })
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ContractStatus.entries.forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.labelFa) })
                    }
                }

                ShamsiDateField(value = signedDate, label = "تاریخ انعقاد (شمسی)", onDateSelected = { signedDate = it }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = startDate, label = "شروع", onDateSelected = { startDate = it }, modifier = Modifier.weight(1f))
                    ShamsiDateField(value = endDate, label = "خاتمه", onDateSelected = { endDate = it }, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("موضوع و شرح قرارداد") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = projectAddress, onValueChange = { projectAddress = it }, label = { Text("محل اجرای پروژه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = gpsCoords, onValueChange = { gpsCoords = it }, label = { Text("مختصات GPS کارگاه (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("شرایط مالی و کسورات قانونی", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = initialAmountStr,
                        onValueChange = { initialAmountStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مبلغ پایه قرارداد (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = boqCoeffStr,
                        onValueChange = { boqCoeffStr = it },
                        label = { Text("ضریب پیمان") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prepayPctStr,
                        onValueChange = { prepayPctStr = it },
                        label = { Text("پیش‌پرداخت ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = perfRetPctStr,
                        onValueChange = { perfRetPctStr = it },
                        label = { Text("حسن انجام کار ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = insRetPctStr,
                        onValueChange = { insRetPctStr = it },
                        label = { Text("سپرده بیمه م۳۸ ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taxPctStr,
                        onValueChange = { taxPctStr = it },
                        label = { Text("مالیات تکلیفی ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = vatSubject, onCheckedChange = { vatSubject = it })
                    Text("مشمول ارزش افزوده", modifier = Modifier.weight(1f))
                    if (vatSubject) {
                        OutlinedTextField(
                            value = vatPctStr,
                            onValueChange = { vatPctStr = it },
                            label = { Text("نرخ ٪") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(88.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ssoWorkshopCode, onValueChange = { ssoWorkshopCode = it }, label = { Text("کد کارگاه بیمه پیمان") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ssoContractRowCode, onValueChange = { ssoContractRowCode = it }, label = { Text("ردیف پیمان م۳۸") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = ssoCoefficientStr,
                    onValueChange = { ssoCoefficientStr = it },
                    label = { Text("ضریب حق بیمه پیمانکاری (٪ - مثلاً ۷.۸ یا ۱۶.۶۷)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    ShamsiCalendar.toPersianDigits("فهرست مقادیر / ردیف‌های شکست کار (BOQ: ${boqList.size} ردیف)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                boqList.forEachIndexed { idx, row ->
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                ShamsiCalendar.toPersianDigits("${row.rowCode.ifBlank { "${idx + 1}" }}. ${row.description} (${ShamsiCalendar.formatPlainNumber(row.quantity)} ${row.unit})"),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { boqList.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف ردیف", tint = FailCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = newBoqCode, onValueChange = { newBoqCode = it }, label = { Text("کد ردیف") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = newBoqUnit, onValueChange = { newBoqUnit = it }, label = { Text("واحد") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = newBoqDesc, onValueChange = { newBoqDesc = it }, label = { Text("شرح ردیف BOQ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newBoqQty,
                        onValueChange = { newBoqQty = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مقدار") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = newBoqPrice,
                        onValueChange = { newBoqPrice = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("بهای واحد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedButton(
                        enabled = newBoqDesc.isNotBlank(),
                        onClick = {
                            boqList.add(
                                ContractBoqItem(
                                    itemId = UUID.randomUUID().toString().take(8),
                                    rowCode = newBoqCode.trim().ifBlank { "${boqList.size + 1}" },
                                    description = newBoqDesc.trim(),
                                    unit = newBoqUnit.trim().ifBlank { "واحد" },
                                    quantity = ShamsiCalendar.parseDoubleOrNull(newBoqQty) ?: 1.0,
                                    unitPrice = ShamsiCalendar.parseAmount(newBoqPrice)
                                )
                            )
                            newBoqCode = ""
                            newBoqDesc = ""
                            newBoqPrice = ""
                        }
                    ) { Text("افزودن") }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && selectedClientName.isNotBlank(),
                onClick = {
                    val saved = initial.copy(
                        contractCode = contractCode.trim(),
                        title = title.trim(),
                        clientId = selectedClientId,
                        clientName = selectedClientName.trim(),
                        managerId = selectedManagerId,
                        managerName = selectedManagerName.trim(),
                        contractType = contractType.name,
                        status = status.name,
                        subject = subject.trim(),
                        projectAddress = projectAddress.trim(),
                        gpsCoords = gpsCoords.trim(),
                        signedDateShamsi = signedDate.trim(),
                        startDateShamsi = startDate.trim(),
                        endDateShamsi = endDate.trim(),
                        initialAmount = ShamsiCalendar.parseAmount(initialAmountStr),
                        boqCoefficient = (ShamsiCalendar.parseDoubleOrNull(boqCoeffStr) ?: 1.0).coerceAtLeast(0.0),
                        prepaymentPercent = ShamsiCalendar.parseDoubleOrNull(prepayPctStr) ?: 0.0,
                        performanceRetentionPercent = ShamsiCalendar.parseDoubleOrNull(perfRetPctStr) ?: 10.0,
                        insuranceRetentionPercent = ShamsiCalendar.parseDoubleOrNull(insRetPctStr) ?: 5.0,
                        withholdingTaxPercent = ShamsiCalendar.parseDoubleOrNull(taxPctStr) ?: 0.0,
                        vatSubject = vatSubject,
                        vatPercent = ShamsiCalendar.parseDoubleOrNull(vatPctStr) ?: 10.0,
                        boqItems = boqList.toList(),
                        serviceDomain = serviceDomain.name,
                        costCenter = costCenter.name,
                        setadTenderNo = setadTenderNo.trim(),
                        ssoWorkshopCode = ssoWorkshopCode.trim(),
                        ssoContractRowCode = ssoContractRowCode.trim(),
                        ssoCoefficient = ShamsiCalendar.parseDoubleOrNull(ssoCoefficientStr) ?: 7.8
                    )
                    onSave(saved)
                },
                modifier = Modifier.testTag("save_contract_button")
            ) { Text("ذخیره پیمان") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

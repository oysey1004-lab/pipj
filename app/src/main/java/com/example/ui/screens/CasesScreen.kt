package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DefaultTemplates
import com.example.model.Client
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.InspectionReportFilter
import com.example.model.LineItem
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.DraftLineItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoiceLineItemsEditor
import com.example.ui.components.QuickLinePreset
import com.example.ui.components.ResultChip
import com.example.ui.components.StageBadge
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel

@Composable
fun CasesScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    cases: List<InspectionCase>,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    staff: List<StaffMember>,
    equipment: List<EquipmentItem>
) {
    var search by remember { mutableStateOf("") }
    var stageFilter by remember { mutableIntStateOf(-1) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedCase by remember { mutableStateOf<InspectionCase?>(null) }

    val filtered = remember(cases, search, stageFilter) {
        cases.filter { c ->
            (stageFilter == -1 || c.stage == stageFilter) &&
                (search.isBlank() || c.clientName.contains(search, true) ||
                    c.caseNo.contains(search, true) ||
                    c.serviceName.contains(search, true))
        }.sortedByDescending { it.dateShamsi }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (viewModel.isFinanceUser) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("new_case_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "ایجاد پرونده جدید")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("جستجوی شماره پرونده، کارفرما یا خدمت...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-1 to "همه", 0 to "پیش‌فاکتور", 1 to "تأیید/فاکتور", 2 to "اعزام", 3 to "اجرا", 4 to "صادرشده").forEach { (st, lbl) ->
                    FilterChip(
                        selected = stageFilter == st,
                        onClick = { stageFilter = st },
                        label = { Text(lbl) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Assignment,
                    title = "پرونده‌ای یافت نشد",
                    subtitle = if (viewModel.isFinanceUser) {
                        "برای شروع، از دکمه + پرونده بازرسی جدید بسازید."
                    } else {
                        "پرونده‌ای برای ثبت بازرسی میدانی یافت نشد."
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCase = item }
                                .testTag("case_card_${item.caseNo}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                    Text(
                                        ShamsiCalendar.toPersianDigits("${item.caseNo} • ${item.clientName}"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StageBadge(item.stage)
                                }
                                Text(
                                    "${item.serviceName}  •  تاریخ: ${ShamsiCalendar.toPersianDigits(item.dateShamsi)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (viewModel.isFinanceUser) {
                                        Text(
                                            "مبلغ: ${ShamsiCalendar.formatRial(item.totalAmount())} | مانده: ${ShamsiCalendar.formatRial(item.balanceDue())}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(
                                            "کارشناس: ${item.expertName.ifBlank { "تعیین‌نشده" }}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    if (item.overallResult.isNotBlank()) {
                                        ResultChip(item.overallResult)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && viewModel.isFinanceUser) {
        CreateCaseDialog(
            workspace = workspace,
            clients = clients,
            services = services,
            staff = staff,
            equipment = equipment,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showCreateDialog = false },
            onQuickCreateClient = { name ->
                viewModel.saveClient(Client(name = name))
            },
            onCreate = { cli, svc, desc, projAddr, lines, discount, expert, eqId, eqFilter, po, terms, pfUntil, invDue, finNote ->
                viewModel.createNewCase(
                    client = cli,
                    service = svc,
                    description = desc,
                    lineItems = lines,
                    discount = discount,
                    expert = expert,
                    equipmentId = eqId,
                    equipTypeFilter = eqFilter,
                    poNumber = po,
                    paymentTerms = terms,
                    pfUntilShamsi = pfUntil,
                    invoiceDueShamsi = invDue,
                    financialNote = finNote,
                    projectAddress = projAddr
                )
                showCreateDialog = false
            }
        )
    }

    val liveSelected = selectedCase?.let { sel -> cases.firstOrNull { it.id == sel.id } ?: sel }
    if (liveSelected != null) {
        CaseDetailSheet(
            viewModel = viewModel,
            workspace = workspace,
            caseItem = liveSelected,
            allCases = cases,
            client = clients.firstOrNull { it.id == liveSelected.clientId },
            service = services.firstOrNull { it.code == liveSelected.serviceCode },
            staff = staff,
            equipment = equipment,
            onDismiss = { selectedCase = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateCaseDialog(
    workspace: Workspace,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    staff: List<StaffMember>,
    equipment: List<EquipmentItem>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onQuickCreateClient: (String) -> Unit,
    onCreate: (Client, ServiceTemplate, String, String, List<LineItem>, Double, StaffMember?, String, String, String, String, String, String, String) -> Unit
) {
    var selectedClientId by remember { mutableStateOf(clients.firstOrNull()?.id.orEmpty()) }
    val selectedClient = clients.firstOrNull { it.id == selectedClientId } ?: clients.firstOrNull()
    var quickClientName by remember { mutableStateOf("") }
    var selectedServiceCode by remember { mutableStateOf(services.firstOrNull()?.code.orEmpty()) }
    val selectedService = services.firstOrNull { it.code == selectedServiceCode } ?: services.firstOrNull()
    val inspectorOptions = remember(staff) { StaffSelector.inspectorsForCases(staff) }
    var selectedExpertId by remember(inspectorOptions) { mutableStateOf(inspectorOptions.firstOrNull()?.id.orEmpty()) }
    val selectedExpert = inspectorOptions.firstOrNull { it.id == selectedExpertId } ?: inspectorOptions.firstOrNull()
    var selectedEquip by remember { mutableStateOf<EquipmentItem?>(null) }
    var equipTypeFilter by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var projectAddress by remember { mutableStateOf("") }

    var draftItems by remember {
        mutableStateOf(
            listOf(
                DraftLineItem(
                    key = DraftLineItem.nextKey(),
                    description = selectedService?.name ?: "خدمات بازرسی ایمنی",
                    qtyText = "1",
                    unit = if (selectedService?.category == "TRAINING") "دوره" else "دستگاه",
                    unitPriceText = (selectedService?.defaultPrice()?.toLong() ?: 18_000_000L).toString(),
                    vatApplicable = true
                )
            )
        )
    }
    var discountStr by remember { mutableStateOf("0") }
    var poNumber by remember { mutableStateOf("") }
    var pfUntilShamsi by remember(defaultDate) { mutableStateOf(ShamsiCalendar.addDaysShamsi(defaultDate, 15)) }
    var invoiceDueShamsi by remember(defaultDate) { mutableStateOf(ShamsiCalendar.addDaysShamsi(defaultDate, 30)) }
    var paymentTerms by remember { mutableStateOf("") }
    var financialNote by remember { mutableStateOf("") }

    var expandClient by remember { mutableStateOf(false) }
    var expandService by remember { mutableStateOf(false) }
    var expandExpert by remember { mutableStateOf(false) }
    var expandFilter by remember { mutableStateOf(false) }

    val presets = remember(selectedService) {
        selectedService?.subItems.orEmpty().map { sub ->
            QuickLinePreset(
                label = "+ ${sub.name}",
                lineItem = LineItem(
                    description = sub.name,
                    qty = 1.0,
                    unit = if (selectedService?.category == "TRAINING") "نفر" else "دستگاه",
                    unitPrice = sub.price,
                    vatApplicable = true
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ایجاد پرونده و پیش‌فاکتور جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (clients.isEmpty()) {
                    Text("هنوز کارفرمایی ثبت نشده است. نام کارفرما را بنویسید و سریع ثبت کنید:", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = quickClientName,
                            onValueChange = { quickClientName = it },
                            label = { Text("نام شرکت / کارفرما") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (quickClientName.isNotBlank()) {
                                    onQuickCreateClient(quickClientName.trim())
                                    quickClientName = ""
                                }
                            }
                        ) { Text("ثبت") }
                    }
                } else {
                    ExposedDropdownMenuBox(expanded = expandClient, onExpandedChange = { expandClient = it }) {
                        OutlinedTextField(
                            value = selectedClient?.name ?: "انتخاب کارفرما",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("کارفرما") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandClient) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expandClient, onDismissRequest = { expandClient = false }) {
                            clients.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedClientId = c.id; expandClient = false })
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = expandService, onExpandedChange = { expandService = it }) {
                    OutlinedTextField(
                        value = selectedService?.name ?: "انتخاب خدمت",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("خدمت ایمنی / آموزشی") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandService) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expandService, onDismissRequest = { expandService = false }) {
                        services.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.name) },
                                onClick = {
                                    selectedServiceCode = s.code
                                    equipTypeFilter = ""
                                    draftItems = listOf(
                                        DraftLineItem(
                                            key = DraftLineItem.nextKey(),
                                            description = s.name,
                                            qtyText = "1",
                                            unit = if (s.category == "TRAINING") "دوره" else "دستگاه",
                                            unitPriceText = s.defaultPrice().toLong().toString(),
                                            vatApplicable = true
                                        )
                                    )
                                    expandService = false
                                }
                            )
                        }
                    }
                }

                val filterOpts = DefaultTemplates.filterOptionsForService(selectedService?.code.orEmpty())
                if (filterOpts.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expandFilter, onExpandedChange = { expandFilter = it }) {
                        val label = filterOpts.firstOrNull { it.first == equipTypeFilter }?.second ?: "همه بخش‌ها"
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("نوع کاربری / تجهیز (فیلتر هوشمند چک‌لیست)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandFilter) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expandFilter, onDismissRequest = { expandFilter = false }) {
                            filterOpts.forEach { (k, v) ->
                                DropdownMenuItem(text = { Text(v) }, onClick = { equipTypeFilter = k; expandFilter = false })
                            }
                        }
                    }
                }
                if (selectedService != null) {
                    val activeTestsCount = selectedService.tests.count {
                        InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, equipTypeFilter, false)
                    }
                    val activeSections = selectedService.sections.filter {
                        InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, equipTypeFilter, false)
                    }
                    val activeChecksCount = activeSections.sumOf { it.items.size }
                    val guideText = DefaultTemplates.usageGuidanceFor(selectedService.code, equipTypeFilter)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    "دامنه قالب انتخابی: ${selectedService.specFields.size} مشخصه فنی • $activeTestsCount آزمون • $activeChecksCount بند چک‌لیست (${activeSections.size} بخش)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (guideText.isNotBlank()) {
                                Text(guideText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = expandExpert, onExpandedChange = { expandExpert = it }) {
                    OutlinedTextField(
                        value = selectedExpert?.name ?: "تعیین کارشناس",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("کارشناس / بازرس مسئول") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandExpert) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expandExpert, onDismissRequest = { expandExpert = false }) {
                        inspectorOptions.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.name} (${st.rolesLabelFa(compact = true)})") },
                                onClick = { selectedExpertId = st.id; expandExpert = false }
                            )
                        }
                    }
                }

                val clientAssets = equipment.filter { it.kindEnum() == EquipmentKind.CLIENT_ASSET && (selectedClient == null || it.clientId.isBlank() || it.clientId == selectedClient?.id) }
                if (clientAssets.isNotEmpty()) {
                    var expandEq by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expandEq, onExpandedChange = { expandEq = it }) {
                        OutlinedTextField(
                            value = selectedEquip?.let { "${it.name} (${it.qrCode})" } ?: "انتخاب تجهیز کارفرما (اختیاری)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تجهیز QR مرتبط") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandEq) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expandEq, onDismissRequest = { expandEq = false }) {
                            clientAssets.forEach { eq ->
                                DropdownMenuItem(text = { Text("${eq.name} • ${eq.qrCode}") }, onClick = { selectedEquip = eq; expandEq = false })
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = projectAddress,
                    onValueChange = { projectAddress = it },
                    label = { Text("نشانی محل پروژه / بازرسی (درج در گواهینامه)") },
                    modifier = Modifier.fillMaxWidth().testTag("create_case_project_address_input")
                )
                if (!selectedClient?.addr.isNullOrBlank()) {
                    androidx.compose.material3.TextButton(
                        onClick = { projectAddress = selectedClient?.addr.orEmpty() }
                    ) {
                        Text("کپی از نشانی شرکت (${selectedClient?.name.orEmpty()})")
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح پروژه / توضیحات پرونده") },
                    modifier = Modifier.fillMaxWidth()
                )

                InvoiceLineItemsEditor(
                    draftItems = draftItems,
                    onItemsChange = { draftItems = it },
                    discountText = discountStr,
                    onDiscountChange = { discountStr = it },
                    vatPercent = workspace.vatPercent,
                    poNumber = poNumber,
                    onPoNumberChange = { poNumber = it },
                    pfUntilShamsi = pfUntilShamsi,
                    onPfUntilChange = { pfUntilShamsi = it },
                    invoiceDueShamsi = invoiceDueShamsi,
                    onInvoiceDueChange = { invoiceDueShamsi = it },
                    paymentTerms = paymentTerms,
                    onPaymentTermsChange = { paymentTerms = it },
                    financialNote = financialNote,
                    onFinancialNoteChange = { financialNote = it },
                    presets = presets
                )
            }
        },
        confirmButton = {
            Button(
                enabled = selectedClient != null && selectedService != null && draftItems.isNotEmpty(),
                onClick = {
                    val cli = selectedClient ?: return@Button
                    val svc = selectedService ?: return@Button
                    val items = draftItems.map { it.toLineItem() }
                    val disc = ShamsiCalendar.parseAmount(discountStr).coerceAtLeast(0.0)
                    onCreate(
                        cli,
                        svc,
                        description,
                        projectAddress,
                        items,
                        disc,
                        selectedExpert,
                        selectedEquip?.id.orEmpty(),
                        equipTypeFilter,
                        poNumber,
                        paymentTerms,
                        pfUntilShamsi,
                        invoiceDueShamsi,
                        financialNote
                    )
                },
                modifier = Modifier.testTag("confirm_create_case_button")
            ) { Text("ایجاد پرونده و پیش‌فاکتور") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

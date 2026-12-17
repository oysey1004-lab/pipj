package com.example.ui.screens

import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ChecklistItemDef
import com.example.model.ChecklistSectionDef
import com.example.model.ChequeItem
import com.example.model.Client
import com.example.model.CommissionMode
import com.example.model.ContractProject
import com.example.model.CostCenter
import com.example.model.EmploymentType
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.InspectionLicenseItem
import com.example.model.JournalEntry
import com.example.model.LeaveMissionRequest
import com.example.model.MeetingMinutes
import com.example.model.NcStatus
import com.example.model.NonConformity
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.PettyCashTx
import com.example.model.PurchaseInvoice
import com.example.model.ServiceSubItem
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.StaffPermission
import com.example.model.StaffSelector
import com.example.model.Supplier
import com.example.model.TestTemplateDef
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.model.WorkspaceInvite
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullScreenModalDialog
import com.example.ui.components.QrDisplayDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.ui.theme.SteelTertiary
import com.example.util.BackupHelper
import com.example.util.CertificateFontManager
import com.example.util.DigitalSealHelper
import com.example.util.ExamMessagingHelper
import com.example.util.FullArchiveExporter
import com.example.util.PdfGenerator
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.example.viewmodel.MainAppViewModel
import com.example.viewmodel.SessionViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun ManageScreen(
    viewModel: MainAppViewModel,
    sessionViewModel: SessionViewModel,
    workspace: Workspace,
    allWorkspaces: List<Workspace>,
    userEmail: String,
    myInvites: List<WorkspaceInvite>,
    clients: List<Client>,
    equipment: List<EquipmentItem>,
    cases: List<InspectionCase>,
    nonConformities: List<NonConformity>,
    staff: List<StaffMember>,
    services: List<ServiceTemplate>,
    courses: List<TrainingCourse> = emptyList(),
    pettyCash: List<PettyCashTx> = emptyList(),
    journals: List<JournalEntry> = emptyList(),
    cheques: List<ChequeItem> = emptyList(),
    suppliers: List<Supplier> = emptyList(),
    purchases: List<PurchaseInvoice> = emptyList(),
    contracts: List<ContractProject> = emptyList(),
    officeLetters: List<OfficeLetter> = emptyList(),
    meetingMinutes: List<MeetingMinutes> = emptyList(),
    officeTasks: List<OfficeTask> = emptyList(),
    leaveRequests: List<LeaveMissionRequest> = emptyList(),
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val availableTabs = remember(
        viewModel.canManageClients,
        viewModel.canManageLabEquipment,
        viewModel.canManageOfficeAssets,
        viewModel.canEditCaseFieldInspection,
        viewModel.canEditContractingOps,
        viewModel.canManageTeam,
        viewModel.canManagePayroll,
        viewModel.canAccessAccounting,
        viewModel.isAdmin,
        viewModel.canManageServicesAndSettings
    ) {
        buildList {
            if (viewModel.canManageClients) add(0 to "کارفرمایان")
            if (viewModel.canManageLabEquipment || viewModel.canManageOfficeAssets || viewModel.canEditCaseFieldInspection) {
                add(1 to "تجهیزات و اموال")
            }
            if (viewModel.canEditCaseFieldInspection || viewModel.canEditContractingOps) {
                add(2 to "عدم انطباق (NC)")
            }
            if (viewModel.isAdmin || viewModel.canManageTeam || viewModel.canManagePayroll || viewModel.canAccessAccounting) {
                add(3 to "پرسنل و تیم")
            }
            if (viewModel.canManageServicesAndSettings) {
                add(4 to "فرم‌ساز خدمات")
                add(5 to "تنظیمات شرکت")
            }
        }
    }
    var selectedTabId by remember { mutableIntStateOf(availableTabs.firstOrNull()?.first ?: 0) }
    LaunchedEffect(availableTabs) {
        if (availableTabs.isNotEmpty() && availableTabs.none { it.first == selectedTabId }) {
            selectedTabId = availableTabs.first().first
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (availableTabs.isNotEmpty()) {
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
        }

        when (selectedTabId) {
            0 -> ClientsTab(viewModel = viewModel, clients = clients, cases = cases)
            1 -> EquipmentTab(
                viewModel = viewModel,
                workspace = workspace,
                equipment = equipment,
                clients = clients,
                services = services,
                cases = cases,
                staff = staff
            )
            2 -> NonConformitiesTab(viewModel = viewModel, nonConformities = nonConformities)
            3 -> StaffAndTeamTab(
                viewModel = viewModel,
                sessionViewModel = sessionViewModel,
                workspace = workspace,
                staff = staff,
                cases = cases,
                courses = courses,
                pettyCash = pettyCash,
                myInvites = myInvites,
                onShowMessage = onShowMessage
            )
            4 -> ServicesBuilderTab(
                viewModel = viewModel,
                sessionViewModel = sessionViewModel,
                workspace = workspace,
                services = services
            )
            5 -> CompanySettingsTab(
                viewModel = viewModel,
                sessionViewModel = sessionViewModel,
                workspace = workspace,
                allWorkspaces = allWorkspaces,
                userEmail = userEmail,
                clients = clients,
                equipment = equipment,
                cases = cases,
                nonConformities = nonConformities,
                staff = staff,
                services = services,
                courses = courses,
                pettyCash = pettyCash,
                journals = journals,
                cheques = cheques,
                suppliers = suppliers,
                purchases = purchases,
                contracts = contracts,
                officeLetters = officeLetters,
                meetingMinutes = meetingMinutes,
                officeTasks = officeTasks,
                leaveRequests = leaveRequests,
                darkTheme = darkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onShowMessage = onShowMessage,
                onSignOut = onSignOut
            )
        }
    }
}

// ==================== TAB 0: CLIENTS ====================

@Composable
private fun ClientsTab(
    viewModel: MainAppViewModel,
    clients: List<Client>,
    cases: List<InspectionCase>
) {
    var search by remember { mutableStateOf("") }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var deleteClientTarget by remember { mutableStateOf<Client?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(clients, search) {
        clients.filter {
            search.isBlank() || it.name.contains(search, true) ||
                it.nid.contains(search, true) || it.phone.contains(search, true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("جستجوی کارفرما، شناسه ملی یا تلفن...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        editingClient = Client()
                        showDialog = true
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_client_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزودن کارفرما")
                    Spacer(Modifier.width(4.dp))
                    Text("کارفرما")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Business,
                    title = "کارفرمایی یافت نشد",
                    subtitle = "برای صدور پیش‌فاکتور و پرونده بازرسی، مشخصات کارفرمایان را ثبت کنید."
                )
            }
        } else {
            items(filtered, key = { it.id }) { client ->
                val clientCases = cases.filter { it.clientId == client.id }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(client.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    "شناسه ملی: ${client.nid.ifBlank { "-" }}  •  تلفن: ${client.phone.ifBlank { "-" }}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (client.contact.isNotBlank() || client.addr.isNotBlank()) {
                                Text(
                                    "رابط: ${client.contact.ifBlank { "-" }} | ${client.addr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                ShamsiCalendar.toPersianDigits("تعداد پرونده‌ها: ${clientCases.size}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingClient = client
                                showDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش کارفرما")
                            }
                            if (viewModel.isAdmin) {
                                IconButton(onClick = { deleteClientTarget = client }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف کارفرما", tint = FailCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        editingClient?.let { editClient ->
            ClientEditorDialog(
                initial = editClient,
                onDismiss = { showDialog = false },
                onSave = {
                    viewModel.saveClient(it)
                    showDialog = false
                }
            )
        }
    }

    deleteClientTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteClientTarget = null },
            title = { Text("حذف کارفرما") },
            text = { Text("آیا کارفرما «${target.name}» از فهرست حذف شود؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.deleteClient(target)
                        deleteClientTarget = null
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteClientTarget = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ClientEditorDialog(
    initial: Client,
    onDismiss: () -> Unit,
    onSave: (Client) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var nid by remember { mutableStateOf(initial.nid) }
    var eco by remember { mutableStateOf(initial.eco) }
    var reg by remember { mutableStateOf(initial.reg) }
    var phone by remember { mutableStateOf(initial.phone) }
    var post by remember { mutableStateOf(initial.post) }
    var addr by remember { mutableStateOf(initial.addr) }
    var contact by remember { mutableStateOf(initial.contact) }
    var personType by remember { mutableStateOf(initial.personType.ifBlank { "LEGAL" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "کارفرمای جدید" else "ویرایش کارفرما", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام شرکت / کارفرما *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = personType == "LEGAL", onClick = { personType = "LEGAL" }, label = { Text("شخص حقوقی") })
                    FilterChip(selected = personType == "NATURAL", onClick = { personType = "NATURAL" }, label = { Text("شخص حقیقی") })
                }
                OutlinedTextField(value = nid, onValueChange = { nid = it }, label = { Text("شناسه / کد ملی") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eco, onValueChange = { eco = it }, label = { Text("کد اقتصادی") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reg, onValueChange = { reg = it }, label = { Text("شماره ثبت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن تماس") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("نام نماینده / مسئول HSE") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = post, onValueChange = { post = it }, label = { Text("کد پستی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("آدرس کامل") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            personType = personType,
                            nid = nid.trim(),
                            eco = eco.trim(),
                            reg = reg.trim(),
                            phone = phone.trim(),
                            post = post.trim(),
                            addr = addr.trim(),
                            contact = contact.trim()
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("ذخیره") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

// ==================== TAB 1: EQUIPMENT & QR ====================

@Composable
private fun EquipmentTab(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    equipment: List<EquipmentItem>,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    cases: List<InspectionCase>,
    staff: List<StaffMember> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filterKind by remember { mutableStateOf<EquipmentKind?>(null) }
    var editingEq by remember { mutableStateOf<EquipmentItem?>(null) }
    var deleteEqTarget by remember { mutableStateOf<EquipmentItem?>(null) }
    var showQrFor by remember { mutableStateOf<EquipmentItem?>(null) }
    var historyEq by remember { mutableStateOf<EquipmentItem?>(null) }
    var showScanner by remember { mutableStateOf(false) }

    val filtered = remember(equipment, filterKind) {
        equipment.filter { filterKind == null || it.kindEnum() == filterKind }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (viewModel.canManageLabEquipment || viewModel.canManageOfficeAssets) {
                        Button(
                            onClick = {
                                val defKind = if (viewModel.canManageLabEquipment) {
                                    EquipmentKind.CLIENT_ASSET.name
                                } else {
                                    EquipmentKind.OFFICE_ASSET.name
                                }
                                editingEq = EquipmentItem(
                                    equipmentKind = defKind,
                                    qrCode = "EQ-${UUID.randomUUID().toString().take(6).uppercase()}"
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("add_equipment_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت تجهیز / مال جدید")
                        }
                    }
                    OutlinedButton(
                        onClick = { showScanner = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("اسکن و مقایسه سابقه")
                    }
                }
                if (filtered.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, filtered)
                                viewModel.archiveEquipmentQrNow()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_equipment_qr_cards_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(ShamsiCalendar.toPersianDigits("چاپ برچسب‌های QR تجهیزات (${filtered.size} مورد PDF)"))
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterKind == null, onClick = { filterKind = null }, label = { Text("همه") })
                FilterChip(
                    selected = filterKind == EquipmentKind.CLIENT_ASSET,
                    onClick = { filterKind = EquipmentKind.CLIENT_ASSET },
                    label = { Text("تجهیزات کارفرما") }
                )
                FilterChip(
                    selected = filterKind == EquipmentKind.LAB_INSTRUMENT,
                    onClick = { filterKind = EquipmentKind.LAB_INSTRUMENT },
                    label = { Text("تجهیزات کالیبراسیون شرکت") }
                )
                FilterChip(
                    selected = filterKind == EquipmentKind.OFFICE_ASSET,
                    onClick = { filterKind = EquipmentKind.OFFICE_ASSET },
                    label = { Text("اموال اداری") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Build,
                    title = "تجهیز یا مالی ثبت نشده است",
                    subtitle = "تجهیزات کالیبره شرکت، دارایی‌های کارفرما و اموال اداری/تحویلی پرسنل را با کد QR ثبت کنید."
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val eqCases = cases.filter { it.equipmentId == item.id }.sortedByDescending { it.dateShamsi }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${item.kindEnum().labelFa}  •  QR: ${item.qrCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row {
                                IconButton(onClick = { historyEq = item }) {
                                    Icon(Icons.Default.History, contentDescription = "سوابق و مقایسه")
                                }
                                IconButton(onClick = { showQrFor = item }) {
                                    Icon(Icons.Default.QrCode2, contentDescription = "نمایش QR")
                                }
                                if (viewModel.canManageLabEquipment || (viewModel.canManageOfficeAssets && item.kindEnum() == EquipmentKind.OFFICE_ASSET)) {
                                    IconButton(onClick = { editingEq = item }) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                                    }
                                }
                                if (viewModel.isAdmin) {
                                    IconButton(onClick = { deleteEqTarget = item }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف تجهیز", tint = FailCrimson)
                                    }
                                }
                            }
                        }
                        if (item.kindEnum() == EquipmentKind.OFFICE_ASSET) {
                            val assetParts = buildList {
                                if (item.assetTag.isNotBlank()) add("پلاک اموال: ${item.assetTag}")
                                if (item.custodianName.isNotBlank()) add("تحویل‌گیرنده: ${item.custodianName}")
                                if (item.handoverDateShamsi.isNotBlank()) add("تاریخ تحویل: ${item.handoverDateShamsi}")
                                if (item.locationTag.isNotBlank()) add("محل: ${item.locationTag}")
                            }
                            if (assetParts.isNotEmpty()) {
                                Text(
                                    ShamsiCalendar.toPersianDigits(assetParts.joinToString(" | ")),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelTertiary
                                )
                            }
                        } else if (item.clientName.isNotBlank() || item.locationTag.isNotBlank()) {
                            Text(
                                "کارفرما: ${item.clientName.ifBlank { "شرکت" }} | محل/سریال: ${item.locationTag.ifBlank { item.modelSerial }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (item.kindEnum() == EquipmentKind.LAB_INSTRUMENT && item.calibrationExpiryShamsi.isNotBlank()) {
                            Text(
                                ShamsiCalendar.toPersianDigits("اعتبار کالیبراسیون: ${item.calibrationExpiryShamsi}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberSecondary
                            )
                        }
                        if (eqCases.isNotEmpty()) {
                            Text(
                                ShamsiCalendar.toPersianDigits("${eqCases.size} سابقه بازرسی — آخرین نتیجه: ${item.lastInspectionResult.ifBlank { eqCases.first().overallResult }}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    editingEq?.let { eqTarget ->
        EquipmentEditorDialog(
            initial = eqTarget,
            clients = clients,
            services = services,
            staff = staff,
            allowAllKinds = viewModel.canManageLabEquipment,
            onDismiss = { editingEq = null },
            onSave = {
                viewModel.saveEquipment(it)
                editingEq = null
            }
        )
    }

    showQrFor?.let { eq ->
        QrDisplayDialog(
            title = "شناسه QR تجهیز",
            qrPayload = "PARHAM-ASSET|${eq.qrCode}",
            subtitle = "${eq.name} (${eq.clientName.ifBlank { "تجهیز شرکت" }})",
            onDismiss = { showQrFor = null }
        )
    }

    historyEq?.let { eq ->
        EquipmentHistoryDialog(
            eq = eq,
            eqCases = cases.filter { it.equipmentId == eq.id }.sortedByDescending { it.dateShamsi },
            onDismiss = { historyEq = null }
        )
    }

    if (showScanner) {
        QrScannerDialog(
            onDismiss = { showScanner = false },
            onCodeScanned = { code ->
                showScanner = false
                val clean = code.removePrefix("PARHAM-ASSET|").trim()
                val match = equipment.firstOrNull {
                    it.qrCode.isNotBlank() && (it.qrCode.equals(clean, true) || code.contains(it.qrCode))
                }
                if (match != null) historyEq = match
            }
        )
    }

    deleteEqTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteEqTarget = null },
            title = { Text("حذف تجهیز") },
            text = { Text("آیا تجهیز «${target.name}» با کد QR ${target.qrCode} حذف شود؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.deleteEquipment(target)
                        deleteEqTarget = null
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteEqTarget = null }) { Text("انصراف") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EquipmentEditorDialog(
    initial: EquipmentItem,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    staff: List<StaffMember> = emptyList(),
    allowAllKinds: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (EquipmentItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var modelSerial by remember { mutableStateOf(initial.modelSerial) }
    var qrCode by remember { mutableStateOf(initial.qrCode) }
    var kind by remember {
        mutableStateOf(
            if (!allowAllKinds) EquipmentKind.OFFICE_ASSET else initial.kindEnum()
        )
    }
    var selectedClientId by remember { mutableStateOf(initial.clientId) }
    var selectedServiceCode by remember { mutableStateOf(initial.serviceCode) }
    var locationTag by remember { mutableStateOf(initial.locationTag) }
    var calExpiry by remember { mutableStateOf(initial.calibrationExpiryShamsi) }
    var assetTag by remember { mutableStateOf(initial.assetTag) }
    var custodianStaffId by remember { mutableStateOf(initial.custodianStaffId) }
    var handoverDateShamsi by remember { mutableStateOf(initial.handoverDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() }) }
    var clientMenu by remember { mutableStateOf(false) }
    var svcMenu by remember { mutableStateOf(false) }
    var custodianMenu by remember { mutableStateOf(false) }
    val activeStaff = remember(staff) { StaffSelector.officeStaff(staff, custodianStaffId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "ثبت تجهیز جدید" else "ویرایش تجهیز", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام تجهیز / دستگاه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = modelSerial, onValueChange = { modelSerial = it }, label = { Text("مدل / شماره سریال") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qrCode, onValueChange = { qrCode = it }, label = { Text("کد QR یکتا") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EquipmentKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            enabled = allowAllKinds || k == EquipmentKind.OFFICE_ASSET,
                            onClick = { kind = k },
                            label = { Text(k.labelFa) }
                        )
                    }
                }

                if (kind == EquipmentKind.CLIENT_ASSET && clients.isNotEmpty()) {
                    val cName = clients.firstOrNull { it.id == selectedClientId }?.name ?: "انتخاب کارفرما"
                    ExposedDropdownMenuBox(expanded = clientMenu, onExpandedChange = { clientMenu = it }) {
                        OutlinedTextField(
                            value = cName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("کارفرما") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                            clients.forEach { cl ->
                                DropdownMenuItem(
                                    text = { Text(cl.name) },
                                    onClick = {
                                        selectedClientId = cl.id
                                        clientMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (kind == EquipmentKind.OFFICE_ASSET) {
                    OutlinedTextField(
                        value = assetTag,
                        onValueChange = { assetTag = it },
                        label = { Text("کد پلاک اموال") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val custName = activeStaff.firstOrNull { it.id == custodianStaffId }?.name ?: "بدون تحویل‌گیرنده"
                    ExposedDropdownMenuBox(expanded = custodianMenu, onExpandedChange = { custodianMenu = it }) {
                        OutlinedTextField(
                            value = custName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تحویل‌گیرنده / جمع‌دار") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custodianMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = custodianMenu, onDismissRequest = { custodianMenu = false }) {
                            DropdownMenuItem(text = { Text("بدون تحویل‌گیرنده") }, onClick = { custodianStaffId = ""; custodianMenu = false })
                            activeStaff.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.name) },
                                    onClick = {
                                        custodianStaffId = st.id
                                        custodianMenu = false
                                    }
                                )
                            }
                        }
                    }
                    ShamsiDateField(
                        value = handoverDateShamsi,
                        label = "تاریخ تحویل اموال (شمسی)",
                        onDateSelected = { handoverDateShamsi = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (kind != EquipmentKind.OFFICE_ASSET && services.isNotEmpty()) {
                    val sName = services.firstOrNull { it.code == selectedServiceCode }?.name ?: "نوع بازرسی مرتبط"
                    ExposedDropdownMenuBox(expanded = svcMenu, onExpandedChange = { svcMenu = it }) {
                        OutlinedTextField(
                            value = sName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("رسته مرتبط") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = svcMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = svcMenu, onDismissRequest = { svcMenu = false }) {
                            services.forEach { sv ->
                                DropdownMenuItem(
                                    text = { Text(sv.name) },
                                    onClick = {
                                        selectedServiceCode = sv.code
                                        svcMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(value = locationTag, onValueChange = { locationTag = it }, label = { Text("محل استقرار / اتاق / کارخانه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (kind == EquipmentKind.LAB_INSTRUMENT) {
                    ShamsiDateField(
                        value = calExpiry,
                        label = "تاریخ انقضای کالیبراسیون (شمسی)",
                        onDateSelected = { calExpiry = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clName = if (kind == EquipmentKind.CLIENT_ASSET) {
                        clients.firstOrNull { it.id == selectedClientId }?.name.orEmpty()
                    } else ""
                    val custObj = if (kind == EquipmentKind.OFFICE_ASSET) {
                        activeStaff.firstOrNull { it.id == custodianStaffId }
                    } else null
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            modelSerial = modelSerial.trim(),
                            qrCode = qrCode.trim(),
                            equipmentKind = kind.name,
                            serviceCode = if (kind == EquipmentKind.OFFICE_ASSET) "" else selectedServiceCode,
                            clientId = if (kind == EquipmentKind.CLIENT_ASSET) selectedClientId else "",
                            clientName = clName,
                            locationTag = locationTag.trim(),
                            calibrationExpiryShamsi = calExpiry.trim(),
                            assetTag = if (kind == EquipmentKind.OFFICE_ASSET) assetTag.trim() else "",
                            custodianStaffId = custObj?.id.orEmpty(),
                            custodianName = custObj?.name.orEmpty(),
                            handoverDateShamsi = if (kind == EquipmentKind.OFFICE_ASSET) handoverDateShamsi.trim() else ""
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("ذخیره") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun EquipmentHistoryDialog(
    eq: EquipmentItem,
    eqCases: List<InspectionCase>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سوابق و مقایسه تجهیز: ${eq.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    ShamsiCalendar.toPersianDigits("کد QR: ${eq.qrCode}  |  سریال: ${eq.modelSerial.ifBlank { "-" }}"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (eqCases.isEmpty()) {
                    Text("هنوز پرونده بازرسی به این تجهیز متصل نشده است.")
                } else {
                    eqCases.forEachIndexed { idx, c ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (idx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("${c.caseNo} — ${c.dateShamsi} (${c.overallResult.ifBlank { "در جریان" }})"),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                c.testResults.filter { it.hasEnteredValue() }.forEach { tr ->
                                    val valStr = if (tr.operator == "manual") tr.manualResult else "${tr.measured} ${tr.unit}".trim()
                                    Text(
                                        ShamsiCalendar.toPersianDigits("• ${tr.displayTitle()}: $valStr [${tr.evaluate()}]"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("بستن") } }
    )
}

// ==================== TAB 2: NON-CONFORMITIES (NC) ====================

@Composable
private fun NonConformitiesTab(
    viewModel: MainAppViewModel,
    nonConformities: List<NonConformity>
) {
    var statusFilter by remember { mutableStateOf<NcStatus?>(null) }
    var editingNc by remember { mutableStateOf<NonConformity?>(null) }
    var deleteNcTarget by remember { mutableStateOf<NonConformity?>(null) }

    val filtered = remember(nonConformities, statusFilter) {
        nonConformities.filter { statusFilter == null || it.statusEnum() == statusFilter }
            .sortedByDescending { it.dueDateShamsi }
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
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("همه") })
                NcStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.labelFa) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.ReportProblem,
                    title = "مورد عدم انطباقی ثبت نشده",
                    subtitle = "هر بند نامنطبق یا آزمون مردود در بازرسی میدانی به‌صورت خودکار وارد کارتابل پیگیری NC می‌شود."
                )
            }
        } else {
            items(filtered, key = { it.id }) { nc ->
                val st = nc.statusEnum()
                val stColor = when (st) {
                    NcStatus.OPEN -> FailCrimson
                    NcStatus.FIXED -> AmberSecondary
                    NcStatus.CLOSED -> PassEmerald
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                ShamsiCalendar.toPersianDigits("${nc.caseNo} — ${nc.clientName}"),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    st.labelFa,
                                    color = stColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(nc.source, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                        Text(nc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            ShamsiCalendar.toPersianDigits("مهلت اقدام اصلاحی: ${nc.dueDateShamsi}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberSecondary
                        )
                        if (nc.fixNote.isNotBlank()) {
                            Text("شرح اصلاحیه: ${nc.fixNote}", style = MaterialTheme.typography.bodySmall, color = PassEmerald)
                        }
                        if (nc.fixPhotoThumb.isNotBlank()) {
                            val bmp = WatermarkedPhotoHelper.rememberDecodedBase64Bitmap(nc.fixPhotoThumb)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "تصویر مستند رفع عدم انطباق",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { editingNc = nc },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ثبت اقدام اصلاحی / تغییر وضعیت")
                            }
                            if (viewModel.isAdmin) {
                                IconButton(onClick = { deleteNcTarget = nc }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف NC", tint = FailCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingNc?.let { nc ->
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var newStatus by remember(nc.id) { mutableStateOf(nc.statusEnum()) }
        var fixNote by remember(nc.id) { mutableStateOf(nc.fixNote) }
        var fixThumb by remember(nc.id) { mutableStateOf(nc.fixPhotoThumb) }

        val pickPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val processed = WatermarkedPhotoHelper.processAndSaveWatermarkedPhotoAsync(
                        context = context,
                        sourceUri = uri,
                        caseNo = "NC-${nc.caseNo}",
                        gpsCoords = "",
                        itemLabel = nc.source,
                        customDateShamsi = viewModel.effectiveDateShamsi()
                    )
                    if (processed != null) {
                        fixThumb = processed.thumbnailBase64
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { editingNc = null },
            title = { Text("پیگیری عدم انطباق", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(nc.source, fontWeight = FontWeight.Bold)
                    NcStatus.entries.forEach { st ->
                        FilterChip(
                            selected = newStatus == st,
                            onClick = { newStatus = st },
                            label = { Text(st.labelFa) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = fixNote,
                        onValueChange = { fixNote = it },
                        label = { Text("توضیح اقدام اصلاحی / تأیید بازرس") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            pickPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (fixThumb.isBlank()) "پیوست عکس پس از اصلاح" else "عکس اصلاحیه انتخاب شد ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateNcStatus(nc, newStatus, fixNote.trim(), fixThumb)
                    editingNc = null
                }) { Text("ثبت تغییرات") }
            },
            dismissButton = { OutlinedButton(onClick = { editingNc = null }) { Text("انصراف") } }
        )
    }

    deleteNcTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteNcTarget = null },
            title = { Text("حذف عدم انطباق") },
            text = { Text("آیا مورد عدم انطباق «${target.source}» مربوط به ${target.caseNo} حذف شود؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.deleteNonConformity(target)
                        deleteNcTarget = null
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteNcTarget = null }) { Text("انصراف") } }
        )
    }
}

// ==================== TAB 3: STAFF, COMMISSIONS & TEAM INVITES ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffAndTeamTab(
    viewModel: MainAppViewModel,
    sessionViewModel: SessionViewModel,
    workspace: Workspace,
    staff: List<StaffMember>,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    pettyCash: List<PettyCashTx>,
    myInvites: List<WorkspaceInvite>,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var editingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var deleteTarget by remember { mutableStateOf<StaffMember?>(null) }
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var inviteRole by remember { mutableStateOf(UserRole.INSPECTOR) }
    val filteredStaff = remember(staff, roleFilter) {
        if (roleFilter == null) staff else staff.filter { it.hasRole(roleFilter!!) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (viewModel.isAdmin) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("دعوت همکاران و مدیریت دسترسی تیم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "نقش کاربر جدید را انتخاب کرده و کد دعوت بسازید تا همکار شما با حساب گوگل به همین فضای کاری متصل شود (امکان افزودن نقش‌های بیشتر پس از عضویت وجود دارد).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UserRole.entries.forEach { role ->
                                FilterChip(
                                    selected = inviteRole == role,
                                    onClick = { inviteRole = role },
                                    label = { Text(role.labelFa) }
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { sessionViewModel.createInvite(workspace, inviteRole) },
                                modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("create_invite_button")
                            ) {
                                Text("ساخت کد دعوت")
                            }
                            OutlinedButton(
                                onClick = { sessionViewModel.syncTeamAccess(workspace) },
                                modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("همگام‌سازی دسترسی")
                            }
                            OutlinedButton(
                                onClick = { ExamMessagingHelper.openPortalInBrowser(context, workspace.buildWebAppUrl()) },
                                modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("open_web_erp_button")
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("نسخه تحت وب")
                            }
                        }
                        myInvites.filter { it.workspaceId == workspace.id && it.active }.forEach { inv ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.id, fontWeight = FontWeight.Bold)
                                        Text(inv.roleEnum().labelFa, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(inv.id))
                                            onShowMessage("کد دعوت ${inv.id} کپی شد.")
                                        }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "کپی کد دعوت")
                                        }
                                        IconButton(onClick = {
                                            val webUrl = workspace.buildWebAppUrl(inv.id)
                                            clipboard.setText(AnnotatedString(webUrl))
                                            onShowMessage("لینک ورود به نسخه وب با کد ${inv.id} کپی شد.")
                                        }) {
                                            Icon(Icons.Default.Link, contentDescription = "کپی لینک ورود نسخه وب")
                                        }
                                        TextButton(onClick = { sessionViewModel.deactivateInvite(inv.id) }) {
                                            Text("لغو", color = FailCrimson)
                                        }
                                    }
                                }
                            }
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
                    ShamsiCalendar.toPersianDigits("فهرست پرسنل و کارشناسان (${filteredStaff.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (viewModel.isAdmin) {
                    OutlinedButton(
                        onClick = { editingStaff = StaffMember() },
                        modifier = Modifier.testTag("add_staff_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("پرسنل جدید")
                    }
                }
            }
        }

        if (staff.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = roleFilter == null,
                        onClick = { roleFilter = null },
                        label = { Text(ShamsiCalendar.toPersianDigits("همه (${staff.size})")) }
                    )
                    UserRole.entries.forEach { r ->
                        val count = staff.count { it.hasRole(r) }
                        FilterChip(
                            selected = roleFilter == r,
                            onClick = { roleFilter = if (roleFilter == r) null else r },
                            label = { Text(ShamsiCalendar.toPersianDigits("${r.shortLabelFa} ($count)")) }
                        )
                    }
                }
            }
        }

        if (staff.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "پرسنلی ثبت نشده است",
                    subtitle = "اعضای تیم و نرخ کارمزد هر بازرس یا مدرس را از این بخش مدیریت کنید."
                )
            }
        } else if (filteredStaff.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "پرسنلی با این نقش یافت نشد",
                    subtitle = "فیلتر را روی «همه» قرار دهید یا از ویرایش پرسنل نقش‌های بیشتری به همکاران اختصاص دهید."
                )
            }
        } else {
            items(filteredStaff, key = { it.id }) { member ->
                val isOwnerAccount = member.uid.isNotBlank() && member.uid == workspace.ownerUid
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(member.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                if (!member.active) {
                                    Surface(
                                        color = FailCrimson.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            "غیرفعال",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FailCrimson,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                member.roleEnums().forEach { r ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            r.shortLabelFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (member.useCustomPermissions && UserRole.ADMIN !in member.roleEnums()) {
                                    Surface(
                                        color = AmberSecondary.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "دسترسی سفارشی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberSecondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            val contact = member.email.ifBlank { member.phone }
                            if (contact.isNotBlank()) {
                                Text(
                                    contact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                ShamsiCalendar.toPersianDigits("نحوه کارمزد: ${member.commModeEnum().labelFa} (${ShamsiCalendar.formatPlainNumber(member.commissionRate)})"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (viewModel.isAdmin || viewModel.canManagePayroll || viewModel.canAccessAccounting) {
                                IconButton(
                                    onClick = { editingStaff = member },
                                    modifier = Modifier.testTag("edit_staff_${member.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش پرسنل")
                                }
                            }
                            if (viewModel.isAdmin && !isOwnerAccount) {
                                IconButton(
                                    onClick = { deleteTarget = member },
                                    modifier = Modifier.testTag("delete_staff_${member.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف پرسنل", tint = FailCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingStaff?.let { stTarget ->
        StaffEditorDialog(
            initial = stTarget,
            isAdmin = viewModel.isAdmin,
            isWorkspaceOwner = stTarget.uid.isNotBlank() && stTarget.uid == workspace.ownerUid,
            onDismiss = { editingStaff = null },
            onSave = {
                viewModel.saveStaff(it)
                editingStaff = null
            }
        )
    }

    deleteTarget?.let { target ->
        val linkedCases = cases.count { it.expertId == target.id }
        val linkedCourses = courses.count { it.instructorId == target.id }
        val linkedPetty = pettyCash.count { it.staffId == target.id }
        val hasLinkedMember = target.uid.isNotBlank() &&
            target.uid in workspace.memberUids &&
            target.uid != workspace.ownerUid
        var revokeWorkspaceAccess by remember(target.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف پرسنل", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آیا از حذف «${target.name}» از فهرست پرسنل مطمئن هستید؟")
                    Text(
                        "سوابق پرونده‌ها، دوره‌های آموزشی و مانده تنخواه و کارمزدهای قبلی این همکار در گزارش‌های تاریخی حفظ می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (linkedCases > 0 || linkedCourses > 0 || linkedPetty > 0) {
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "سوابق متصل: $linkedCases پرونده بازرسی • $linkedCourses دوره آموزشی • $linkedPetty تراکنش تنخواه"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (hasLinkedMember) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = revokeWorkspaceAccess,
                                onCheckedChange = { revokeWorkspaceAccess = it }
                            )
                            Text(
                                "لغو همزمان دسترسی حساب گوگل این همکار به فضای کاری شرکت",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.deleteStaff(
                            staff = target,
                            revokeWorkspaceAccess = revokeWorkspaceAccess
                        )
                        deleteTarget = null
                    }
                ) { Text("حذف پرسنل") }
            },
            dismissButton = {
                OutlinedButton(onClick = { deleteTarget = null }) { Text("انصراف") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StaffEditorDialog(
    initial: StaffMember,
    isAdmin: Boolean,
    isWorkspaceOwner: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var nid by remember { mutableStateOf(initial.nid) }
    var bankAcc by remember { mutableStateOf(initial.bankAccount) }
    var selectedRoles by remember(initial.id, initial.roles, initial.role, isWorkspaceOwner) {
        mutableStateOf(
            initial.roleEnums().toSet().let { base ->
                if (isWorkspaceOwner) base + UserRole.ADMIN else base
            }
        )
    }
    var useCustomPermissions by remember(initial.id, initial.useCustomPermissions, isWorkspaceOwner) {
        mutableStateOf(if (isWorkspaceOwner) false else initial.useCustomPermissions)
    }
    var customPermissions by remember(initial.id, initial.customPermissions) {
        mutableStateOf(
            if (initial.useCustomPermissions) initial.customPermissionEnums()
            else StaffPermission.defaultsForRoles(initial.roleEnums())
        )
    }
    var commMode by remember { mutableStateOf(initial.commModeEnum()) }
    var commRate by remember {
        mutableStateOf(
            if (initial.commissionRate == initial.commissionRate.toLong().toDouble()) {
                initial.commissionRate.toLong().toString()
            } else {
                java.math.BigDecimal.valueOf(initial.commissionRate).stripTrailingZeros().toPlainString()
            }
        )
    }
    var partnerShare by remember { mutableStateOf(initial.partnerSharePercent.toString()) }
    var active by remember { mutableStateOf(initial.active) }
    var modeMenu by remember { mutableStateOf(false) }
    var sigBase64 by remember { mutableStateOf(initial.signatureImageBase64) }
    var autoRemoveWhiteBg by remember { mutableStateOf(true) }
    var isProcessingSig by remember { mutableStateOf(false) }
    var showHrFields by remember { mutableStateOf(initial.baseSalary > 0.0 || initial.personnelCode.isNotBlank()) }
    var personnelCode by remember { mutableStateOf(initial.personnelCode) }
    var insuranceNo by remember { mutableStateOf(initial.insuranceNo) }
    var hireDateShamsi by remember { mutableStateOf(initial.hireDateShamsi) }
    var employmentType by remember { mutableStateOf(initial.employmentTypeEnum()) }
    var baseSalaryStr by remember { mutableStateOf(if (initial.baseSalary > 0.0) initial.baseSalary.toLong().toString() else "0") }
    var housingAllowanceStr by remember { mutableStateOf(if (initial.housingAllowance > 0.0) initial.housingAllowance.toLong().toString() else "0") }
    var foodAllowanceStr by remember { mutableStateOf(if (initial.foodAllowance > 0.0) initial.foodAllowance.toLong().toString() else "0") }
    var childAllowanceStr by remember { mutableStateOf(if (initial.childAllowance > 0.0) initial.childAllowance.toLong().toString() else "0") }
    var annualLeaveDaysStr by remember { mutableStateOf(initial.annualLeaveDays.toString()) }
    var insured by remember { mutableStateOf(initial.insured) }
    var fatherName by remember { mutableStateOf(initial.fatherName) }
    var birthCertNo by remember { mutableStateOf(initial.birthCertNo) }
    var birthDateShamsi by remember { mutableStateOf(initial.birthDateShamsi) }
    var issuanceCity by remember { mutableStateOf(initial.issuanceCity) }
    var gender by remember { mutableStateOf(initial.gender.ifBlank { "MALE" }) }
    var nationality by remember { mutableStateOf(initial.nationality.ifBlank { "ایرانی" }) }
    var married by remember { mutableStateOf(initial.married) }
    var childrenCountStr by remember { mutableStateOf(initial.childrenCount.toString()) }
    var ssoJobCode by remember { mutableStateOf(initial.ssoJobCode) }
    var ssoJobTitle by remember { mutableStateOf(initial.ssoJobTitle) }
    var endDateShamsi by remember { mutableStateOf(initial.endDateShamsi) }
    var dailyWageMode by remember { mutableStateOf(initial.dailyWageMode) }
    var maritalAllowanceStr by remember { mutableStateOf(if (initial.maritalAllowance > 0.0) initial.maritalAllowance.toLong().toString() else "0") }
    var sanavatMonthlyReserveStr by remember { mutableStateOf(if (initial.sanavatMonthlyReserve > 0.0) initial.sanavatMonthlyReserve.toLong().toString() else "0") }

    val sigPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingSig = true
            scope.launch {
                val encoded = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingSig = false
                if (encoded != null) {
                    sigBase64 = encoded
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضا", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "پرسنل جدید" else "تنظیم نقش‌ها، کارمزد و مشخصات پرسنل", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isAdmin) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "در دسترسی حسابدار امکان ویرایش شبا، مدل و نرخ کارمزد، حقوق و امضا فعال است؛ تغییر نام، کد ملی و نقش‌ها توسط مدیرعامل انجام می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, enabled = isAdmin, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, enabled = isAdmin, label = { Text("تلفن") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nid, onValueChange = { nid = it }, enabled = isAdmin, label = { Text("کد ملی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("شماره شبا / کارت") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text(
                    "نقش‌های همکار (انتخاب یک یا چند نقش همزمان):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    UserRole.entries.forEach { r ->
                        val lockedOwnerAdmin = isWorkspaceOwner && r == UserRole.ADMIN
                        FilterChip(
                            selected = r in selectedRoles,
                            enabled = isAdmin && !lockedOwnerAdmin,
                            onClick = {
                                if (r in selectedRoles) {
                                    if (selectedRoles.size > 1) {
                                        selectedRoles = selectedRoles - r
                                    }
                                } else {
                                    selectedRoles = selectedRoles + r
                                }
                            },
                            label = { Text(r.labelFa) }
                        )
                    }
                }

                if (isAdmin && !isWorkspaceOwner && UserRole.ADMIN !in selectedRoles) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "دسترسی سفارشی برای این همکار",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (useCustomPermissions) {
                                            "فقط بخش‌های انتخاب‌شده زیر برای این همکار باز هستند."
                                        } else {
                                            "سطح دسترسی به‌صورت خودکار بر اساس نقش‌های بالا اعمال می‌شود."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = useCustomPermissions,
                                    onCheckedChange = { checked ->
                                        useCustomPermissions = checked
                                        if (checked && customPermissions.isEmpty()) {
                                            customPermissions = StaffPermission.defaultsForRoles(selectedRoles)
                                        }
                                    },
                                    modifier = Modifier.testTag("staff_custom_perms_switch")
                                )
                            }
                            if (useCustomPermissions) {
                                OutlinedButton(
                                    onClick = { customPermissions = StaffPermission.defaultsForRoles(selectedRoles) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("بارگذاری پیش‌فرض نقش‌های انتخاب‌شده")
                                }
                                val grouped = remember { StaffPermission.entries.groupBy { it.groupFa } }
                                grouped.forEach { (groupTitle, perms) ->
                                    Text(
                                        groupTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        perms.forEach { p ->
                                            val sel = p in customPermissions
                                            FilterChip(
                                                selected = sel,
                                                onClick = {
                                                    customPermissions = if (sel) customPermissions - p else customPermissions + p
                                                },
                                                label = { Text(p.labelFa, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.testTag("staff_perm_chip_${p.name}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = modeMenu, onExpandedChange = { modeMenu = it }) {
                    OutlinedTextField(
                        value = commMode.labelFa,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("مدل محاسبه کارمزد") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                        CommissionMode.entries.forEach { m ->
                            DropdownMenuItem(text = { Text(m.labelFa) }, onClick = { commMode = m; modeMenu = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = commRate,
                    onValueChange = { commRate = ShamsiCalendar.stripNumericSeparators(it) },
                    label = { Text("نرخ / درصد / مبلغ کارمزد") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partnerShare,
                    onValueChange = { partnerShare = it },
                    enabled = isAdmin,
                    label = { Text("سهم مشارکت (٪)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = active,
                        enabled = isAdmin && !isWorkspaceOwner,
                        onCheckedChange = { active = it }
                    )
                    Text("همکار فعال است")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                OutlinedButton(
                    onClick = { showHrFields = !showHrFields },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showHrFields) "بستن پرونده کارگزینی و حکم حقوق ▲" else "مشخصات کارگزینی، بیمه و حکم حقوق ▼")
                }
                if (showHrFields) {
                    OutlinedTextField(value = personnelCode, onValueChange = { personnelCode = it }, label = { Text("کد پرسنلی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = insuranceNo, onValueChange = { insuranceNo = it }, label = { Text("شماره بیمه تأمین اجتماعی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ShamsiDateField(
                        value = hireDateShamsi,
                        label = "تاریخ استخدام (شمسی)",
                        onDateSelected = { hireDateShamsi = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("نوع همکاری:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EmploymentType.entries.forEach { et ->
                            FilterChip(selected = employmentType == et, onClick = { employmentType = et }, label = { Text(et.labelFa) })
                        }
                    }
                    OutlinedTextField(
                        value = baseSalaryStr,
                        onValueChange = { baseSalaryStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("حقوق پایه ماهانه (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = housingAllowanceStr,
                        onValueChange = { housingAllowanceStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("حق مسکن (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = foodAllowanceStr,
                        onValueChange = { foodAllowanceStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("بن خواروبار (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = childAllowanceStr,
                        onValueChange = { childAllowanceStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("حق اولاد (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = annualLeaveDaysStr,
                        onValueChange = { annualLeaveDaysStr = it },
                        label = { Text("سقف مرخصی استحقاقی سالانه (روز)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maritalAllowanceStr,
                        onValueChange = { maritalAllowanceStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("حق تأهل ماهانه (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sanavatMonthlyReserveStr,
                        onValueChange = { sanavatMonthlyReserveStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("ذخیره سنوات ماهانه (ریال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("نام پدر") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = birthCertNo, onValueChange = { birthCertNo = it }, label = { Text("شماره شناسنامه") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShamsiDateField(value = birthDateShamsi, label = "تاریخ تولد", onDateSelected = { birthDateShamsi = it }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = issuanceCity, onValueChange = { issuanceCity = it }, label = { Text("محل صدور") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = gender == "MALE", onClick = { gender = "MALE" }, label = { Text("مرد") })
                        FilterChip(selected = gender == "FEMALE", onClick = { gender = "FEMALE" }, label = { Text("زن") })
                        OutlinedTextField(value = nationality, onValueChange = { nationality = it }, label = { Text("ملیت") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Switch(checked = married, onCheckedChange = { married = it })
                            Spacer(Modifier.width(6.dp))
                            Text("متأهل", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(value = childrenCountStr, onValueChange = { childrenCountStr = it }, label = { Text("تعداد فرزند") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ssoJobCode, onValueChange = { ssoJobCode = it }, label = { Text("کد شغل بیمه (۶ رقم)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ssoJobTitle, onValueChange = { ssoJobTitle = it }, label = { Text("عنوان شغلی لیست بیمه") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    ShamsiDateField(value = endDateShamsi, label = "تاریخ ترک کار (در صورت قطع همکاری)", onDateSelected = { endDateShamsi = it }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("محاسبه روزمزد (۲۹/۳۰/۳۱ روز واقعی)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = dailyWageMode, onCheckedChange = { dailyWageMode = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مشمول بیمه تأمین اجتماعی (۷٪/۲۳٪)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = insured, onCheckedChange = { insured = it })
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("تصویر امضای دیجیتال مدرس / کارشناس (جهت درج در PDF)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حذف پس‌زمینه سفید خودکار", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = autoRemoveWhiteBg, onCheckedChange = { autoRemoveWhiteBg = it })
                }
                val sigBmp = remember(sigBase64) { DigitalSealHelper.decodeSealBitmap(sigBase64) }
                if (sigBmp != null) {
                    Surface(
                        color = androidx.compose.ui.graphics.Color.White,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = sigBmp.asImageBitmap(),
                            contentDescription = "پیش‌نمایش امضای همکار",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(76.dp).padding(6.dp)
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            sigPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isProcessingSig,
                        modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isProcessingSig) "در حال پردازش..." else if (sigBase64.isBlank()) "بارگذاری امضا" else "تغییر امضا")
                    }
                    if (sigBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = { sigBase64 = "" },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson)
                        ) { Text("حذف") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveCustom = !isWorkspaceOwner && UserRole.ADMIN !in selectedRoles && useCustomPermissions
                    val saved = if (isAdmin) {
                        initial.copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            nid = nid.trim(),
                            bankAccount = bankAcc.trim(),
                            useCustomPermissions = effectiveCustom,
                            customPermissions = if (effectiveCustom) {
                                customPermissions.sortedBy { it.ordinal }.map { it.name }
                            } else emptyList(),
                            commissionMode = commMode.name,
                            commissionRate = ShamsiCalendar.parseDoubleOrNull(commRate) ?: 0.0,
                            partnerSharePercent = ShamsiCalendar.parseDoubleOrNull(partnerShare) ?: 0.0,
                            signatureImageBase64 = sigBase64,
                            active = active,
                            personnelCode = personnelCode.trim(),
                            insuranceNo = insuranceNo.trim(),
                            hireDateShamsi = hireDateShamsi.trim(),
                            employmentType = employmentType.name,
                            baseSalary = ShamsiCalendar.parseAmount(baseSalaryStr),
                            housingAllowance = ShamsiCalendar.parseAmount(housingAllowanceStr),
                            foodAllowance = ShamsiCalendar.parseAmount(foodAllowanceStr),
                            childAllowance = ShamsiCalendar.parseAmount(childAllowanceStr),
                            annualLeaveDays = ShamsiCalendar.toLatinDigits(annualLeaveDaysStr).toIntOrNull()?.coerceIn(0, 60) ?: 26,
                            insured = insured,
                            fatherName = fatherName.trim(),
                            birthCertNo = birthCertNo.trim(),
                            birthDateShamsi = birthDateShamsi.trim(),
                            issuanceCity = issuanceCity.trim(),
                            gender = gender,
                            nationality = nationality.trim(),
                            married = married,
                            childrenCount = ShamsiCalendar.toLatinDigits(childrenCountStr).toIntOrNull()?.coerceIn(0, 20) ?: 0,
                            ssoJobCode = ssoJobCode.trim(),
                            ssoJobTitle = ssoJobTitle.trim(),
                            endDateShamsi = endDateShamsi.trim(),
                            dailyWageMode = dailyWageMode,
                            maritalAllowance = ShamsiCalendar.parseAmount(maritalAllowanceStr),
                            sanavatMonthlyReserve = ShamsiCalendar.parseAmount(sanavatMonthlyReserveStr)
                        ).withRoles(selectedRoles)
                    } else {
                        initial.copy(
                            bankAccount = bankAcc.trim(),
                            commissionMode = commMode.name,
                            commissionRate = ShamsiCalendar.parseDoubleOrNull(commRate) ?: 0.0,
                            signatureImageBase64 = sigBase64,
                            personnelCode = personnelCode.trim(),
                            insuranceNo = insuranceNo.trim(),
                            hireDateShamsi = hireDateShamsi.trim(),
                            employmentType = employmentType.name,
                            baseSalary = ShamsiCalendar.parseAmount(baseSalaryStr),
                            housingAllowance = ShamsiCalendar.parseAmount(housingAllowanceStr),
                            foodAllowance = ShamsiCalendar.parseAmount(foodAllowanceStr),
                            childAllowance = ShamsiCalendar.parseAmount(childAllowanceStr),
                            annualLeaveDays = ShamsiCalendar.toLatinDigits(annualLeaveDaysStr).toIntOrNull()?.coerceIn(0, 60) ?: 26,
                            insured = insured,
                            fatherName = fatherName.trim(),
                            birthCertNo = birthCertNo.trim(),
                            birthDateShamsi = birthDateShamsi.trim(),
                            issuanceCity = issuanceCity.trim(),
                            gender = gender,
                            nationality = nationality.trim(),
                            married = married,
                            childrenCount = ShamsiCalendar.toLatinDigits(childrenCountStr).toIntOrNull()?.coerceIn(0, 20) ?: 0,
                            ssoJobCode = ssoJobCode.trim(),
                            ssoJobTitle = ssoJobTitle.trim(),
                            endDateShamsi = endDateShamsi.trim(),
                            dailyWageMode = dailyWageMode,
                            maritalAllowance = ShamsiCalendar.parseAmount(maritalAllowanceStr),
                            sanavatMonthlyReserve = ShamsiCalendar.parseAmount(sanavatMonthlyReserveStr)
                        ).withRoles(initial.roleEnums())
                    }
                    onSave(saved)
                },
                enabled = (if (isAdmin) name.isNotBlank() else true) && selectedRoles.isNotEmpty() && !isProcessingSig
            ) { Text("ذخیره") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

// ==================== TAB 4: CUSTOM SERVICE & CHECKLIST BUILDER ====================

@Composable
private fun ServicesBuilderTab(
    viewModel: MainAppViewModel,
    sessionViewModel: SessionViewModel,
    workspace: Workspace,
    services: List<ServiceTemplate>
) {
    var editingService by remember { mutableStateOf<ServiceTemplate?>(null) }
    var showRestoreServicesConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (viewModel.canManageServicesAndSettings) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            editingService = ServiceTemplate(
                                code = "custom_${UUID.randomUUID().toString().take(4)}",
                                category = CostCenter.INSPECTION.name,
                                subItems = listOf(ServiceSubItem("بازرسی استاندارد", 25_000_000.0)),
                                sections = listOf(ChecklistSectionDef("چک‌لیست عمومی", "", listOf(ChecklistItemDef("C-01", "بررسی ایمنی عمومی تجهیز", "استاندارد ملی"))))
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_custom_service_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ساخت خدمت و فرم چک‌لیست جدید (فرم‌ساز)")
                    }
                    if (viewModel.isAdmin) {
                        Button(
                            onClick = { viewModel.upgradeInspectionTemplatesOnly(forceOverwrite = true) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upgrade_inspection_templates_button")
                        ) {
                            Icon(Icons.Default.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("به‌روزرسانی تست‌ها و چک‌لیست‌های ارزیابی ایمنی")
                        }
                        OutlinedButton(
                            onClick = { showRestoreServicesConfirm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("بازگردانی کامل ۹ خدمت (شامل آموزش) به پیش‌فرض")
                        }
                    }
                }
            }
        }

        items(services, key = { it.id }) { svc ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(svc.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "${svc.categoryEnum().labelFa} • ${svc.subItems.size} تعرفه • ${svc.specFields.size} مشخصه فنی • ${svc.tests.size} آزمون • ${svc.sections.sumOf { it.items.size }} بند چک‌لیست"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (viewModel.canManageServicesAndSettings) {
                        IconButton(onClick = { editingService = svc }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش قالب خدمت")
                        }
                    }
                }
            }
        }
    }

    editingService?.let { svcTarget ->
        ServiceBuilderDialog(
            initial = svcTarget,
            onDismiss = { editingService = null },
            onSave = {
                viewModel.saveServiceTemplate(it)
                editingService = null
            }
        )
    }

    if (showRestoreServicesConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreServicesConfirm = false },
            title = { Text("بازگردانی خدمات و چک‌لیست‌های پیش‌فرض") },
            text = { Text("آیا ۹ خدمت استاندارد (چاه ارت، اعلام/اطفای حریق، لیفتراک و جرثقیل، آسانسور، مخازن تحت فشار، دیگ بخار، برق صنعتی و تابلوها، کار در ارتفاع و داربست، آموزش HSE) به حالت پیش‌فرض بازگردانده شود؟ پرونده‌های موجود دست‌نخورده می‌مانند.") },
            confirmButton = {
                Button(onClick = {
                    sessionViewModel.restoreDefaultServiceTemplates(workspace)
                    showRestoreServicesConfirm = false
                }) { Text("بازگردانی") }
            },
            dismissButton = { TextButton(onClick = { showRestoreServicesConfirm = false }) { Text("انصراف") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ServiceBuilderDialog(
    initial: ServiceTemplate,
    onDismiss: () -> Unit,
    onSave: (ServiceTemplate) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var reportTitle by remember { mutableStateOf(initial.reportTitle) }
    var category by remember { mutableStateOf(initial.categoryEnum()) }
    var moadianServiceId by remember { mutableStateOf(initial.moadianServiceId) }
    var vatExempt by remember { mutableStateOf(initial.vatExempt) }

    val subItems = remember { mutableStateListOf<ServiceSubItem>().apply { addAll(initial.subItems) } }
    val tests = remember { mutableStateListOf<TestTemplateDef>().apply { addAll(initial.tests) } }
    val checkSections = remember {
        mutableStateListOf<ChecklistSectionDef>().apply { addAll(initial.sections) }
    }

    var newSubName by remember { mutableStateOf("") }
    var newSubPrice by remember { mutableStateOf("") }
    var newTestLabel by remember { mutableStateOf("") }
    var newTestUnit by remember { mutableStateOf("") }
    var newTestLimit by remember { mutableStateOf("") }
    var newCheckText by remember { mutableStateOf("") }
    var newCheckStd by remember { mutableStateOf("") }

    FullScreenModalDialog(onDismissRequest = onDismiss) { safeInsets ->
        Scaffold(
            contentWindowInsets = safeInsets,
            topBar = {
                TopAppBar(
                    windowInsets = safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    title = {
                        Text(
                            "فرم‌ساز خدمت، آزمون و چک‌لیست",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بستن")
                        }
                    },
                    actions = {
                        Button(
                            onClick = {
                                val nonEmptySections = checkSections
                                    .filter { it.items.isNotEmpty() }
                                    .ifEmpty { initial.sections }
                                onSave(
                                    initial.copy(
                                        code = code.trim(),
                                        name = name.trim(),
                                        reportTitle = reportTitle.ifBlank { "گزارش فنی $name" }.trim(),
                                        category = category.name,
                                        moadianServiceId = moadianServiceId.trim(),
                                        vatExempt = vatExempt,
                                        subItems = subItems.toList(),
                                        specFields = initial.specFields,
                                        tests = tests.toList(),
                                        sections = nonEmptySections,
                                        customDefined = true
                                    )
                                )
                            },
                            enabled = name.isNotBlank() && code.isNotBlank(),
                            modifier = Modifier.padding(end = 8.dp)
                        ) { Text("ذخیره فرم") }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("عنوان خدمت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد یکتای خدمت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reportTitle, onValueChange = { reportTitle = it }, label = { Text("تیتر رسمی گزارش PDF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = moadianServiceId, onValueChange = { moadianServiceId = it }, label = { Text("شناسه ۱۳ رقمی کالا/خدمت سامانه مؤدیان") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("خدمت معاف از مالیات ارزش افزوده", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = vatExempt, onCheckedChange = { vatExempt = it })
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(CostCenter.INSPECTION, CostCenter.TRAINING).forEach { cc ->
                        FilterChip(selected = category == cc, onClick = { category = cc }, label = { Text(cc.labelFa) })
                    }
                }

                HorizontalDivider()
                Text("ردیف‌های تعرفه پیش‌فاکتور", fontWeight = FontWeight.Bold)
                subItems.forEachIndexed { idx, s ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.name} — ${ShamsiCalendar.formatRial(s.price)}", modifier = Modifier.weight(1f))
                        IconButton(onClick = { subItems.removeAt(idx) }) { Icon(Icons.Default.Delete, contentDescription = "حذف") }
                    }
                }
                OutlinedTextField(value = newSubName, onValueChange = { newSubName = it }, label = { Text("شرح تعرفه") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newSubPrice,
                        onValueChange = { newSubPrice = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مبلغ (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newSubName.isNotBlank()) {
                                subItems.add(ServiceSubItem(newSubName.trim(), ShamsiCalendar.parseAmount(newSubPrice)))
                                newSubName = ""; newSubPrice = ""
                            }
                        },
                        enabled = newSubName.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن ردیف")
                    }
                }

                HorizontalDivider()
                Text("آزمون‌های اندازه‌گیری و حد مجاز", fontWeight = FontWeight.Bold)
                tests.forEachIndexed { idx, t ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${t.label} (${t.operator} ${t.defaultLimit} ${t.unit})", modifier = Modifier.weight(1f))
                        IconButton(onClick = { tests.removeAt(idx) }) { Icon(Icons.Default.Delete, contentDescription = "حذف") }
                    }
                }
                OutlinedTextField(value = newTestLabel, onValueChange = { newTestLabel = it }, label = { Text("عنوان آزمون") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newTestUnit, onValueChange = { newTestUnit = it }, label = { Text("واحد") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newTestLimit, onValueChange = { newTestLimit = it }, label = { Text("حد مجاز <=") }, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            if (newTestLabel.isNotBlank()) {
                                tests.add(TestTemplateDef(newTestLabel.trim(), newTestUnit.trim(), "<=", newTestLimit.trim()))
                                newTestLabel = ""; newTestUnit = ""; newTestLimit = ""
                            }
                        },
                        enabled = newTestLabel.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن")
                    }
                }

                HorizontalDivider()
                val totalChecks = checkSections.sumOf { it.items.size }
                Text(
                    ShamsiCalendar.toPersianDigits("بندهای چک‌لیست انطباق ($totalChecks بند در ${checkSections.size} بخش)"),
                    fontWeight = FontWeight.Bold
                )
                checkSections.forEachIndexed { secIdx, sec ->
                    if (sec.title.isNotBlank()) {
                        Text(
                            text = if (sec.equipTypeFilter.isNotBlank()) "${sec.title} [فیلتر: ${sec.equipTypeFilter}]" else sec.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    sec.items.forEachIndexed { itemIdx, ci ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${ci.code}: ${ci.text} (${ci.standardRef})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            IconButton(
                                onClick = {
                                    val updatedItems = sec.items.toMutableList().apply { removeAt(itemIdx) }
                                    if (updatedItems.isEmpty()) {
                                        checkSections.removeAt(secIdx)
                                    } else {
                                        checkSections[secIdx] = sec.copy(items = updatedItems)
                                    }
                                }
                            ) { Icon(Icons.Default.Delete, contentDescription = "حذف") }
                        }
                    }
                }
                OutlinedTextField(value = newCheckText, onValueChange = { newCheckText = it }, label = { Text("شرح بند چک‌لیست جدید") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newCheckStd, onValueChange = { newCheckStd = it }, label = { Text("مرجع استاندارد") }, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            if (newCheckText.isNotBlank()) {
                                val nextCode = "C-${checkSections.sumOf { it.items.size } + 1}"
                                val newItem = ChecklistItemDef(nextCode, newCheckText.trim(), newCheckStd.ifBlank { "استاندارد ایمنی" }.trim())
                                val customIdx = checkSections.indexOfFirst { it.title == "موارد تکمیلی سفارشی" }
                                if (customIdx >= 0) {
                                    val curSec = checkSections[customIdx]
                                    checkSections[customIdx] = curSec.copy(items = curSec.items + newItem)
                                } else {
                                    checkSections.add(ChecklistSectionDef("موارد تکمیلی سفارشی", "", listOf(newItem)))
                                }
                                newCheckText = ""; newCheckStd = ""
                            }
                        },
                        enabled = newCheckText.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن")
                    }
                }
            }
        }
    }
}

// ==================== TAB 5: COMPANY SETTINGS & ACCOUNT ====================

private enum class ResetActionType(val title: String, val warning: String) {
    CASES_AND_NCS(
        "ریست و پاکسازی پرونده‌ها و عدم انطباق‌ها",
        "تمام پرونده‌های بازرسی، تصاویر میدانی و موارد عدم انطباق (NC) برای همیشه حذف می‌شوند."
    ),
    COURSES(
        "ریست و پاکسازی دوره‌های آموزشی",
        "تمام دوره‌های آموزشی، لیست فراگیران و سوابق گواهینامه‌های آموزشی حذف می‌شوند."
    ),
    CONTRACTING(
        "ریست و پاکسازی بخش پیمانکاری",
        "تمام قراردادهای پیمانکاری، صورت‌وضعیت‌ها، پیمانکاران جزء و گزارش‌های روزانه کارگاه حذف می‌شوند (اسناد مالی قبلی در دفتر روزنامه باقی می‌مانند)."
    ),
    ADMIN_OFFICE(
        "ریست و پاکسازی دبیرخانه و امور اداری",
        "تمام مکاتبات دبیرخانه، درخواست‌های مرخصی/مأموریت، صورتجلسات و وظایف اداری حذف می‌شوند."
    ),
    CLIENTS_AND_EQUIPMENT(
        "ریست و پاکسازی کارفرمایان و تجهیزات",
        "تمام اطلاعات کارفرمایان و تجهیزات دارای QR حذف می‌شوند."
    ),
    FINANCE(
        "ریست و پاکسازی بخش مالی",
        "تمام اسناد دفتر روزنامه ابطال، چک‌ها، فاکتورهای خرید، تأمین‌کنندگان و تنخواه پاکسازی و قفل دوره باز می‌شود."
    ),
    FACTORY_FULL(
        "بازنشانی کامل به تنظیمات کارخانه",
        "تمام اطلاعات عملیاتی، پرونده‌ها، پیمان‌ها، اداری، آموزش و اسناد مالی پاکسازی شده و تنظیمات شرکت و ۹ خدمت پایه به پیش‌فرض برمی‌گردند."
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanySettingsTab(
    viewModel: MainAppViewModel,
    sessionViewModel: SessionViewModel,
    workspace: Workspace,
    allWorkspaces: List<Workspace>,
    userEmail: String,
    clients: List<Client>,
    equipment: List<EquipmentItem>,
    cases: List<InspectionCase>,
    nonConformities: List<NonConformity>,
    staff: List<StaffMember>,
    services: List<ServiceTemplate>,
    courses: List<TrainingCourse>,
    pettyCash: List<PettyCashTx>,
    journals: List<JournalEntry>,
    cheques: List<ChequeItem>,
    suppliers: List<Supplier>,
    purchases: List<PurchaseInvoice>,
    contracts: List<ContractProject>,
    officeLetters: List<OfficeLetter>,
    meetingMinutes: List<MeetingMinutes>,
    officeTasks: List<OfficeTask>,
    leaveRequests: List<LeaveMissionRequest>,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(workspace.id, workspace.name) { mutableStateOf(workspace.name) }
    var nid by remember(workspace.id, workspace.nid) { mutableStateOf(workspace.nid) }
    var eco by remember(workspace.id, workspace.eco) { mutableStateOf(workspace.eco) }
    var reg by remember(workspace.id, workspace.reg) { mutableStateOf(workspace.reg) }
    var phone by remember(workspace.id, workspace.phone) { mutableStateOf(workspace.phone) }
    var web by remember(workspace.id, workspace.web) { mutableStateOf(workspace.web) }
    var addr by remember(workspace.id, workspace.addr) { mutableStateOf(workspace.addr) }
    var lic by remember(workspace.id, workspace.lic) { mutableStateOf(workspace.lic) }
    var bankInfo by remember(workspace.id, workspace.bankInfo) { mutableStateOf(workspace.bankInfo) }
    var vatPercent by remember(workspace.id, workspace.vatPercent) { mutableStateOf(workspace.vatPercent.toString()) }
    var defaultComm by remember(workspace.id, workspace.defaultCommPercent) { mutableStateOf(workspace.defaultCommPercent.toString()) }
    var certPrefix by remember(workspace.id, workspace.certPrefix) { mutableStateOf(workspace.certPrefix) }
    var terms by remember(workspace.id, workspace.terms) { mutableStateOf(workspace.terms) }
    var directorName by remember(workspace.id, workspace.directorName) { mutableStateOf(workspace.directorName) }
    var directorSignatureBase64 by remember(workspace.id, workspace.directorSignatureBase64) { mutableStateOf(workspace.directorSignatureBase64) }
    var techDirectorName by remember(workspace.id, workspace.techDirectorName) { mutableStateOf(workspace.techDirectorName) }
    var techDirectorSignatureBase64 by remember(workspace.id, workspace.techDirectorSignatureBase64) { mutableStateOf(workspace.techDirectorSignatureBase64) }
    var stampImageBase64 by remember(workspace.id, workspace.stampImageBase64) { mutableStateOf(workspace.stampImageBase64) }
    var inspectionLicenseImageBase64 by remember(workspace.id, workspace.inspectionLicenseImageBase64) {
        mutableStateOf(workspace.inspectionLicenseImageBase64)
    }
    var includeLicenseInInspectionReport by remember(workspace.id, workspace.includeLicenseInInspectionReport) {
        mutableStateOf(workspace.includeLicenseInInspectionReport)
    }
    val licensesState by viewModel.inspectionLicensesState.collectAsStateWithLifecycle()
    val multiLicenses = (licensesState as? UiState.Success)?.data.orEmpty()
    var examPortalBaseUrl by remember(workspace.id, workspace.examPortalBaseUrl) { mutableStateOf(workspace.effectiveExamPortalBaseUrl()) }
    var autoRemoveWhiteBg by remember { mutableStateOf(true) }
    var isProcessingSeal by remember { mutableStateOf(false) }

    var showRestoreSettingsConfirm by remember { mutableStateOf(false) }
    var showInvoiceLayoutEditor by remember { mutableStateOf(false) }
    var showReportLogosDialog by remember { mutableStateOf(false) }
    var showFiscalConfigDialog by remember { mutableStateOf(false) }
    var pendingResetAction by remember { mutableStateOf<ResetActionType?>(null) }

    val fallbackTf = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }
    var fontRevision by remember { mutableIntStateOf(0) }
    val customCertFonts = remember(context, fontRevision) {
        CertificateFontManager.listCustomFonts(context)
    }
    var pendingTtfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingTtfName by remember { mutableStateOf("") }
    val manageTtfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingTtfName = CertificateFontManager.extractDisplayName(context, uri)
            pendingTtfUri = uri
        }
    }

    val stampPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingSeal = true
            scope.launch {
                val encoded = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingSeal = false
                if (encoded != null) {
                    stampImageBase64 = encoded
                    onShowMessage("تصویر مهر شرکت بارگذاری شد. برای ذخیره نهایی دکمه «ذخیره تنظیمات شرکت» را بزنید.")
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر مهر شرکت", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val directorSigPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingSeal = true
            scope.launch {
                val encoded = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingSeal = false
                if (encoded != null) {
                    directorSignatureBase64 = encoded
                    onShowMessage("تصویر امضای مدیرعامل بارگذاری شد. برای ذخیره نهایی دکمه «ذخیره تنظیمات شرکت» را بزنید.")
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضا", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val techDirectorSigPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingSeal = true
            scope.launch {
                val encoded = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingSeal = false
                if (encoded != null) {
                    techDirectorSignatureBase64 = encoded
                    onShowMessage("تصویر امضای مدیر فنی بارگذاری شد. برای ذخیره نهایی دکمه «ذخیره تنظیمات شرکت» را بزنید.")
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضای مدیر فنی", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val licensePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            isProcessingSeal = true
            viewModel.addWorkspaceLicensesFromUris(context, uris) { okCount, totalCount ->
                isProcessingSeal = false
                if (okCount > 0) {
                    onShowMessage("${ShamsiCalendar.toPersianDigits(okCount.toString())} مجوز شرکت بازرسی اضافه شد.")
                } else if (totalCount > 0) {
                    Toast.makeText(context, "خطا در پردازش تصاویر مجوز شرکت بازرسی", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val json = BackupHelper.buildWorkspaceBackupJson(
                workspace = workspace,
                clients = clients,
                staff = staff,
                services = services,
                equipment = equipment,
                cases = cases,
                courses = courses,
                nonConformities = nonConformities,
                pettyCash = pettyCash,
                journals = journals,
                cheques = cheques,
                suppliers = suppliers,
                purchases = purchases,
                contracts = contracts,
                officeLetters = officeLetters,
                meetingMinutes = meetingMinutes,
                officeTasks = officeTasks,
                leaveRequests = leaveRequests
            )
            val ok = BackupHelper.writeBackupToUri(context, uri, json)
            onShowMessage(if (ok) "فایل پشتیبان JSON با موفقیت ذخیره شد." else "خطا در ذخیره فایل پشتیبان")
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val payload = BackupHelper.parseBackupFromUri(context, uri)
            if (payload != null) {
                viewModel.importBackupPayload(payload)
            } else {
                Toast.makeText(context, "فایل پشتیبان نامعتبر است.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val archiveState by viewModel.archiveExportState.collectAsStateWithLifecycle()
    val liveArchiveStatus by viewModel.liveArchiveStatus.collectAsStateWithLifecycle()
    var archiveIncludeTimeSuffix by remember { mutableStateOf(false) }
    val pinnedLiveLabel by FullArchiveExporter.pinnedTreeLabelFlow.collectAsStateWithLifecycle()
    val activeMotherFolder by FullArchiveExporter.activeMotherFolderFlow.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(workspace.id, workspace.name) {
        FullArchiveExporter.refreshPinnedLabel(context, workspace.name)
    }
    var isVerifyingLiveFolder by remember { mutableStateOf(false) }
    val liveFolderPinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            isVerifyingLiveFolder = true
            scope.launch {
                val verifyRes = withContext(Dispatchers.IO) {
                    FullArchiveExporter.verifyAndPinLiveTreeUri(context, treeUri, workspaceName = workspace.name)
                }
                isVerifyingLiveFolder = false
                verifyRes.onSuccess { label ->
                    onShowMessage("پوشه ذخیره خودکار روی «$label» تأیید شد؛ همگام‌سازی فوری مدارک در این پوشه آغاز گردید...")
                    viewModel.syncAllToLiveFolderNow(
                        context = context,
                        useDigitalStamp = true
                    )
                }.onFailure { err ->
                    onShowMessage(err.message ?: "پوشه انتخاب‌شده قابل نوشتن نیست. لطفاً داخل حافظه داخلی یا Documents یک پوشه جدید بسازید.")
                }
            }
        }
    }
    val archiveFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.startFullArchiveExport(
                context = context,
                treeUri = treeUri,
                useDigitalStamp = true,
                includeTimeSuffix = archiveIncludeTimeSuffix
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account & Theme Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("حساب کاربری و ظاهر برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("ایمیل متصل: $userEmail", style = MaterialTheme.typography.bodyMedium)
                Text("فضای کاری متصل: ${workspace.name} (${workspace.id})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("نقش‌های شما در این شرکت: ${viewModel.userRolesLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حالت تاریک (شب)")
                    }
                    Switch(checked = darkTheme, onCheckedChange = onToggleDarkTheme)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = FailCrimson)
                    Spacer(Modifier.width(8.dp))
                    Text("خروج از حساب گوگل", color = FailCrimson)
                }
            }
        }

        // Single-workspace consolidation & cleanup (only offers permanent deletion of leftover extra workspaces)
        if (allWorkspaces.size > 1) {
            var pendingDeleteWs by remember { mutableStateOf<Workspace?>(null) }
            var pendingLeaveWs by remember { mutableStateOf<Workspace?>(null) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, AmberSecondary)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "یکپارچه‌سازی و حذف فضاهای کاری اضافی (تک‌فضایی کردن)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = AmberSecondary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "${allWorkspaces.size} فضای کاری",
                                color = AmberSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "بیش از یک فضای کاری در حساب شما وجود دارد. برای جلوگیری از اشغال فضای سرور و سردرگمی بین وب و اندروید، فضای اصلی فعلی را بررسی کرده و فضای اضافی/قدیمی را حذف دائمی کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    allWorkspaces.forEach { ws ->
                        val isCurr = ws.id == workspace.id
                        val isOwner = ws.ownerUid == viewModel.currentUserId
                        val isWsAdmin = UserRole.ADMIN in ws.rolesForUid(viewModel.currentUserId)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurr) PassEmerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ws.name.ifBlank { "بدون نام" },
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            "شناسه: ${ws.id} • اعضا: ${ws.memberUids.size} نفر",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        if (isCurr) "اصلی و فعال ✓" else "فضای اضافی",
                                        color = if (isCurr) PassEmerald else AmberSecondary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!isCurr) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { sessionViewModel.selectWorkspace(ws.id) }
                                        ) {
                                            Text("فعال‌سازی برای بررسی")
                                        }
                                        if (isOwner) {
                                            OutlinedButton(
                                                onClick = { pendingDeleteWs = ws },
                                                border = BorderStroke(1.dp, FailCrimson)
                                            ) {
                                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = FailCrimson, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("حذف دائمی از سرور", color = FailCrimson)
                                            }
                                        } else if (isWsAdmin) {
                                            OutlinedButton(
                                                onClick = { pendingLeaveWs = ws },
                                                border = BorderStroke(1.dp, FailCrimson)
                                            ) {
                                                Text("لغو عضویت", color = FailCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            pendingDeleteWs?.let { target ->
                AlertDialog(
                    onDismissRequest = { pendingDeleteWs = null },
                    title = { Text("حذف دائمی فضای کاری اضافی", fontWeight = FontWeight.Bold) },
                    text = {
                        Text(
                            "آیا از حذف دائمی فضای کاری «${target.name}» (${target.id}) و تمام پرونده‌ها و سوابق داخل آن از سرور مطمئن هستید؟ این عملیات برگشت‌پذیر نیست و پس از آن تنها فضای کاری اصلی فعلی («${workspace.name}») باقی می‌ماند."
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                pendingDeleteWs = null
                                sessionViewModel.deleteExtraWorkspace(target, workspace.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FailCrimson)
                        ) {
                            Text("بله، حذف دائمی از سرور")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDeleteWs = null }) { Text("انصراف") }
                    }
                )
            }
            pendingLeaveWs?.let { target ->
                AlertDialog(
                    onDismissRequest = { pendingLeaveWs = null },
                    title = { Text("لغو عضویت فضای کاری اضافی", fontWeight = FontWeight.Bold) },
                    text = {
                        Text("آیا از لغو عضویت خود در فضای کاری «${target.name}» مطمئن هستید؟")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                pendingLeaveWs = null
                                sessionViewModel.leaveExtraWorkspace(target)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FailCrimson)
                        ) {
                            Text("لغو عضویت")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingLeaveWs = null }) { Text("انصراف") }
                    }
                )
            }
        }

        // Company Profile Editor (Admin only editable)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مشخصات حقوقی، مالی و مهر گواهینامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, enabled = viewModel.isAdmin, label = { Text("نام رسمی شرکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nid, onValueChange = { nid = it }, enabled = viewModel.isAdmin, label = { Text("شناسه ملی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eco, onValueChange = { eco = it }, enabled = viewModel.isAdmin, label = { Text("کد اقتصادی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reg, onValueChange = { reg = it }, enabled = viewModel.isAdmin, label = { Text("شماره ثبت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lic, onValueChange = { lic = it }, enabled = viewModel.isAdmin, label = { Text("شماره صلاحیت / پروانه مرکز") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, enabled = viewModel.isAdmin, label = { Text("تلفن شرکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = web, onValueChange = { web = it }, enabled = viewModel.isAdmin, label = { Text("وب‌سایت شرکت") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("company_website_input"))
                OutlinedTextField(value = addr, onValueChange = { addr = it }, enabled = viewModel.isAdmin, label = { Text("آدرس") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankInfo, onValueChange = { bankInfo = it }, enabled = viewModel.isAdmin, label = { Text("مشخصات حساب بانکی و شبا (جهت درج در فاکتور)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vatPercent,
                        onValueChange = { vatPercent = it },
                        enabled = viewModel.isAdmin,
                        label = { Text("نرخ ارزش افزوده ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = defaultComm,
                        onValueChange = { defaultComm = it },
                        enabled = viewModel.isAdmin,
                        label = { Text("کارمزد پیش‌فرض ٪") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = certPrefix, onValueChange = { certPrefix = it }, enabled = viewModel.isAdmin, label = { Text("پیشوند سریال گواهینامه‌ها (مثلاً PIP)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = directorName, onValueChange = { directorName = it }, enabled = viewModel.isAdmin, label = { Text("نام مدیرعامل / مدیریت مرکز") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = techDirectorName, onValueChange = { techDirectorName = it }, enabled = viewModel.isAdmin, label = { Text("نام مدیر فنی امضاکننده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = examPortalBaseUrl, onValueChange = { examPortalBaseUrl = it }, enabled = viewModel.isAdmin, label = { Text("نشانی صفحه وب آزمون آنلاین دوره‌ها (URL)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = terms, onValueChange = { terms = it }, enabled = viewModel.isAdmin, label = { Text("شرایط و توضیحات انتهای گواهینامه و پیش‌فاکتور") }, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("فایل‌های مهر و امضای دیجیتال شرکت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (viewModel.isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حذف خودکار پس‌زمینه سفید هنگام بارگذاری مهر/امضا", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = autoRemoveWhiteBg, onCheckedChange = { autoRemoveWhiteBg = it })
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).widthIn(min = 135.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val stampBmp = remember(stampImageBase64) { DigitalSealHelper.decodeSealBitmap(stampImageBase64) }
                            if (stampBmp != null) {
                                Surface(color = androidx.compose.ui.graphics.Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        bitmap = stampBmp.asImageBitmap(),
                                        contentDescription = "مهر شرکت",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(72.dp).padding(4.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { stampPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                enabled = !isProcessingSeal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (stampImageBase64.isBlank()) "بارگذاری مهر شرکت" else "تغییر مهر شرکت")
                            }
                            if (stampImageBase64.isNotBlank()) {
                                TextButton(onClick = { stampImageBase64 = "" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("حذف مهر", color = FailCrimson)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f).widthIn(min = 135.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val dirBmp = remember(directorSignatureBase64) { DigitalSealHelper.decodeSealBitmap(directorSignatureBase64) }
                            if (dirBmp != null) {
                                Surface(color = androidx.compose.ui.graphics.Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        bitmap = dirBmp.asImageBitmap(),
                                        contentDescription = "امضای مدیرعامل",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(72.dp).padding(4.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { directorSigPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                enabled = !isProcessingSeal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (directorSignatureBase64.isBlank()) "بارگذاری امضای مدیر" else "تغییر امضای مدیر")
                            }
                            if (directorSignatureBase64.isNotBlank()) {
                                TextButton(onClick = { directorSignatureBase64 = "" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("حذف امضا", color = FailCrimson)
                                }
                            }
                        }
                    }

                    // Tech Director Signature Uploader
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val techBmp = remember(techDirectorSignatureBase64) { DigitalSealHelper.decodeSealBitmap(techDirectorSignatureBase64) }
                        if (techBmp != null) {
                            Surface(color = androidx.compose.ui.graphics.Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = techBmp.asImageBitmap(),
                                    contentDescription = "امضای مدیر فنی",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(72.dp).padding(4.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { techDirectorSigPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !isProcessingSeal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (techDirectorSignatureBase64.isBlank()) "بارگذاری امضای مدیر فنی" else "تغییر امضای مدیر فنی")
                        }
                        if (techDirectorSignatureBase64.isNotBlank()) {
                            TextButton(onClick = { techDirectorSignatureBase64 = "" }, modifier = Modifier.fillMaxWidth()) {
                                Text("حذف امضای مدیر فنی", color = FailCrimson)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    val totalLicCount = multiLicenses.size + if (inspectionLicenseImageBase64.isNotBlank()) 1 else 0
                    Text(
                        "مجوزهای شرکت بازرسی (ضمیمه انتهای گزارش فنی — ${ShamsiCalendar.toPersianDigits(totalLicCount.toString())} مورد)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (inspectionLicenseImageBase64.isBlank() && multiLicenses.isEmpty()) {
                        Text(
                            "هنوز تصویر مجوز فعالیت یا گواهینامه صلاحیت شرکت بازرسی بارگذاری نشده است. می‌توانید یک یا چند مجوز را هم‌زمان انتخاب کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (inspectionLicenseImageBase64.isNotBlank()) {
                        val legacyLicBmp = remember(inspectionLicenseImageBase64) {
                            WatermarkedPhotoHelper.decodeBase64Bitmap(inspectionLicenseImageBase64, useCache = false)
                                ?: DigitalSealHelper.decodeSealBitmap(inspectionLicenseImageBase64)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "مجوز ثبت‌شده قبلی (تنظیمات شرکت)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { inspectionLicenseImageBase64 = "" },
                                        modifier = Modifier.testTag("remove_company_license_button")
                                    ) {
                                        Text("حذف مجوز", color = FailCrimson)
                                    }
                                }
                                if (legacyLicBmp != null) {
                                    Surface(color = androidx.compose.ui.graphics.Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Image(
                                            bitmap = legacyLicBmp.asImageBitmap(),
                                            contentDescription = "تصویر مجوز شرکت بازرسی",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(110.dp).padding(4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    multiLicenses.forEachIndexed { idx, licItem ->
                        var editTitle by remember(licItem.id, licItem.title) { mutableStateOf(licItem.title) }
                        var editNo by remember(licItem.id, licItem.licenseNo) { mutableStateOf(licItem.licenseNo) }
                        val itemBmp = remember(licItem.id, licItem.imageBase64) {
                            WatermarkedPhotoHelper.decodeBase64Bitmap(licItem.imageBase64, useCache = false)
                                ?: DigitalSealHelper.decodeSealBitmap(licItem.imageBase64)
                        }
                        val isDirty = editTitle.trim() != licItem.title || editNo.trim() != licItem.licenseNo
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().testTag("workspace_license_card_${licItem.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "مجوز ${ShamsiCalendar.toPersianDigits((idx + 1).toString())}: ${licItem.title.ifBlank { "مجوز شرکت بازرسی" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = licItem.includeInReport,
                                        onCheckedChange = { checked ->
                                            viewModel.updateWorkspaceLicense(
                                                licenseId = licItem.id,
                                                title = editTitle.trim().ifBlank { "مجوز شرکت بازرسی" },
                                                licenseNo = editNo.trim(),
                                                includeInReport = checked
                                            )
                                        },
                                        modifier = Modifier.testTag("toggle_workspace_license_item_${licItem.id}")
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteWorkspaceLicense(licItem.id) },
                                        modifier = Modifier.testTag("delete_workspace_license_item_${licItem.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "حذف مجوز",
                                            tint = FailCrimson,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (itemBmp != null) {
                                    Surface(color = androidx.compose.ui.graphics.Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Image(
                                            bitmap = itemBmp.asImageBitmap(),
                                            contentDescription = licItem.title.ifBlank { "مجوز شرکت بازرسی" },
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(110.dp).padding(4.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = editTitle,
                                        onValueChange = { editTitle = it },
                                        label = { Text("عنوان مجوز") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    OutlinedTextField(
                                        value = editNo,
                                        onValueChange = { editNo = it },
                                        label = { Text("شماره مجوز") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (isDirty) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateWorkspaceLicense(
                                                licenseId = licItem.id,
                                                title = editTitle.trim().ifBlank { "مجوز شرکت بازرسی" },
                                                licenseNo = editNo.trim(),
                                                includeInReport = licItem.includeInReport
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("save_workspace_license_item_${licItem.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("ذخیره تغییرات مجوز")
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { licensePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isProcessingSeal,
                        modifier = Modifier.fillMaxWidth().testTag("upload_company_license_button")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن مجوز(های) شرکت بازرسی (تکی یا چندتایی)")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "افزودن خودکار مجوزهای شرکت به انتهای گزارش‌های فنی ارزیابی",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = includeLicenseInInspectionReport,
                            onCheckedChange = { includeLicenseInInspectionReport = it },
                            modifier = Modifier.testTag("toggle_include_license_in_report_switch")
                        )
                    }
                }

                if (viewModel.canManageServicesAndSettings) {
                    OutlinedButton(
                        onClick = { showInvoiceLayoutEditor = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manage_invoice_seal_layout_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("طراح محل مهر و امضای همه مستندات (۹ قالب PDF)")
                    }
                    OutlinedButton(
                        onClick = { showReportLogosDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manage_report_sidebar_logos_button")
                    ) {
                        Icon(Icons.Default.ViewSidebar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("لوگوهای کادر سمت راست گواهینامه ارزیابی ایمنی (${workspace.normalizedReportSidebarLogos().size})")
                    }
                }

                if (viewModel.isAdmin || viewModel.canAccessAccounting || viewModel.canManagePayroll || viewModel.canManageServicesAndSettings) {
                    val cfg = viewModel.fiscalConfig()
                    OutlinedButton(
                        onClick = { showFiscalConfigDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manage_fiscal_config_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تنظیم سال مالی ${cfg.fiscalYear}، نرخ بیمه، مالیات حقوق و مؤدیان")
                    }
                }

                if (viewModel.isAdmin) {
                    Button(
                        onClick = {
                            sessionViewModel.updateWorkspaceSettings(
                                workspace.id,
                                mapOf(
                                    "name" to name.trim(),
                                    "nid" to nid.trim(),
                                    "eco" to eco.trim(),
                                    "reg" to reg.trim(),
                                    "lic" to lic.trim(),
                                    "phone" to phone.trim(),
                                    "web" to web.trim(),
                                    "addr" to addr.trim(),
                                    "bankInfo" to bankInfo.trim(),
                                    "vatPercent" to (ShamsiCalendar.parseDoubleOrNull(vatPercent) ?: 10.0),
                                    "defaultCommPercent" to (ShamsiCalendar.parseDoubleOrNull(defaultComm) ?: 25.0),
                                    "certPrefix" to certPrefix.trim().ifBlank { "PIP" },
                                    "terms" to terms.trim(),
                                    "directorName" to directorName.trim(),
                                    "directorSignatureBase64" to directorSignatureBase64,
                                    "techDirectorName" to techDirectorName.trim(),
                                    "techDirectorSignatureBase64" to techDirectorSignatureBase64,
                                    "stampImageBase64" to stampImageBase64,
                                    "inspectionLicenseImageBase64" to inspectionLicenseImageBase64,
                                    "includeLicenseInInspectionReport" to includeLicenseInInspectionReport,
                                    "useDigitalStampOnPdf" to true,
                                    "examPortalBaseUrl" to examPortalBaseUrl.trim().ifBlank { Workspace.DEFAULT_EXAM_PORTAL_URL }
                                )
                            )
                            viewModel.archiveCompanySealsNow(
                                stampBase64 = stampImageBase64,
                                directorSigBase64 = directorSignatureBase64,
                                techDirectorSigBase64 = techDirectorSignatureBase64
                            )
                        },
                        enabled = !isProcessingSeal,
                        modifier = Modifier.fillMaxWidth().testTag("save_company_settings_button")
                    ) {
                        Text("ذخیره تنظیمات شرکت")
                    }
                    OutlinedButton(
                        onClick = { showRestoreSettingsConfirm = true },
                        modifier = Modifier.fillMaxWidth().testTag("restore_default_settings_button")
                    ) {
                        Icon(Icons.Default.RestorePage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بازگردانی تنظیمات به پیش‌فرض کارخانه")
                    }
                }
                if (viewModel.isAdmin || viewModel.canManageCaseFinance || viewModel.canCreateOrManageCourses) {
                    OutlinedButton(
                        onClick = { viewModel.syncAllCertificatesOnline() },
                        modifier = Modifier.fillMaxWidth().testTag("sync_public_certs_button")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("همگام‌سازی گواهینامه‌های صادرشده در استعلام آنلاین")
                    }
                }
            }
        }

        // Custom Certificate Fonts (.ttf / .otf)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("بانک فونت‌های گواهینامه آموزشی (.ttf)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "انواع فونت دلخواه (.ttf یا .otf مثل نستعلیق، بی‌نازنین، یکان و...) را به برنامه اضافه کنید تا در طراح و چاپ گواهینامه آموزشی قابل انتخاب باشند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        manageTtfPicker.launch(
                            arrayOf(
                                "font/ttf",
                                "font/otf",
                                "application/x-font-ttf",
                                "application/font-sfnt",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_add_ttf_font_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن فایل فونت TTF / OTF")
                }
                if (customCertFonts.isEmpty()) {
                    Text(
                        "هنوز فونت اختصاصی اضافه نشده است (پیش‌فرض: وزیرمتن).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customCertFonts.forEach { fontOpt ->
                        val previewFamily = remember(fontOpt.id, fontRevision) {
                            FontFamily(CertificateFontManager.resolveTypeface(context, fontOpt.id, fallbackTf))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        fontOpt.displayName,
                                        fontFamily = previewFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "نمونه گواهینامه پایان دوره با این فونت",
                                        fontFamily = previewFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (CertificateFontManager.deleteCustomFont(context, fontOpt.id)) {
                                            fontRevision++
                                            onShowMessage("فونت «${fontOpt.displayName}» حذف شد.")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف فونت", tint = FailCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Organized Full Document & Image Archive Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ذخیره پوشه‌بندی‌شده کلیه مدارک و تصاویر در گوشی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "کلیه گواهینامه‌های دوره‌های آموزشی، گزارش‌ها و گواهینامه‌های ارزیابی ایمنی، تمام فاکتورها و پیش‌فاکتورها، قراردادها، صورتجلسات، تصاویر بازرسی و عدم انطباق‌ها، برچسب‌های QR، اکسل جامع و مهر/امضاها با کدگذاری و نام‌گذاری فارسی در یک پوشه مادر ذخیره می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val issuedTrainingCerts = remember(courses) { courses.sumOf { crs -> crs.attendees.count { it.certNo.isNotBlank() } } }
                val rootPreview = remember(workspace.name, archiveIncludeTimeSuffix) {
                    FullArchiveExporter.rootFolderName(
                        workspaceName = workspace.name,
                        dateShamsi = ShamsiCalendar.todayShamsi(),
                        timeStr = if (archiveIncludeTimeSuffix) "۱۱۴۵" else ""
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "آمار آماده بایگانی: ${cases.size} پرونده • ${courses.size} دوره ($issuedTrainingCerts گواهینامه) • ${contracts.size} پیمان • ${officeLetters.size} نامه • ${equipment.size} تجهیز QR"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text("پوشه مادر: $rootPreview", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                        Text("  ├─ ${FullArchiveExporter.DIR_INSPECTION_CASES} / [کد_پرونده - کارفرما]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  ├─ ${FullArchiveExporter.DIR_TRAINING_COURSES} / [کد_دوره - عنوان]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  ├─ ${FullArchiveExporter.DIR_CONTRACTING} / [کد_پیمان - عنوان]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  ├─ ${FullArchiveExporter.DIR_ADMIN_OFFICE} / نامه‌ها، حقوق و صورتجلسات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  ├─ ${FullArchiveExporter.DIR_EQUIPMENT_QR} و ${FullArchiveExporter.DIR_REPORTS_DATA}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  └─ ${FullArchiveExporter.DIR_SEALS_SIGNATURES}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val defaultLiveRoot = remember(workspace.name) {
                    FullArchiveExporter.liveRootFolderName(workspace.name)
                }
                val liveRoot = activeMotherFolder.ifBlank { defaultLiveRoot }
                val isDirectSafMother = remember(pinnedLiveLabel, activeMotherFolder) {
                    FullArchiveExporter.isPinnedTreeDirectMotherFolder(context)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "ذخیره خودکار در پوشه مادر فعال است:",
                            style = MaterialTheme.typography.labelMedium,
                            color = PassEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (!pinnedLiveLabel.isNullOrBlank()) {
                                "هر گواهینامه، فاکتور، پیش‌فاکتور، قرارداد، تصویر بازرسی، عدم انطباق یا اکسل جدید بلافاصله هنگام صدور فقط داخل پوشه مادر متصل زیر پوشه‌بندی و ذخیره می‌شود (بدون ذخیره تکراری در Downloads)."
                            } else {
                                "هر گواهینامه، فاکتور، پیش‌فاکتور، قرارداد، تصویر بازرسی، عدم انطباق یا اکسل جدید بلافاصله هنگام صدور داخل پوشه مادر پیش‌فرض («Downloads/$liveRoot») یا پوشه مادر متصل زیر به‌روزرسانی و ذخیره می‌شود."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!pinnedLiveLabel.isNullOrBlank()) {
                            Text(
                                if (isDirectSafMother) {
                                    "پوشه مادر متصل (مستقیم بدون پوشه اضافه): $pinnedLiveLabel"
                                } else {
                                    "پوشه مادر انتخابی تأییدشده: $pinnedLiveLabel/$liveRoot"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                "راهنما: می‌توانید همان پوشه مادر قبلی یا یک پوشه دلخواه داخل حافظه داخلی/Documents را انتخاب کنید تا مدارک جدید مستقیم داخل آن پوشه‌بندی شوند.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (liveArchiveStatus.lastSavedDest.isNotBlank()) {
                            Text(
                                "آخرین ذخیره خودکار (${liveArchiveStatus.lastUpdatedAt}): ${liveArchiveStatus.lastSavedDest}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PassEmerald
                            )
                        }
                        if (liveArchiveStatus.lastError.isNotBlank()) {
                            Text(
                                "خطای اخیر ذخیره خودکار: ${liveArchiveStatus.lastError}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FailCrimson
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { liveFolderPinLauncher.launch(null) },
                                enabled = !isVerifyingLiveFolder,
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 148.dp)
                                    .testTag("pin_live_archive_folder_button")
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    when {
                                        isVerifyingLiveFolder -> "در حال بررسی دسترسی..."
                                        pinnedLiveLabel.isNullOrBlank() -> "انتخاب / اتصال پوشه مادر"
                                        else -> "تغییر پوشه مادر متصل"
                                    }
                                )
                            }
                            if (!pinnedLiveLabel.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        FullArchiveExporter.setPinnedLiveTreeUri(context, null)
                                        onShowMessage("اتصال پوشه انتخابی حذف شد؛ ذخیره خودکار در Downloads/$liveRoot ادامه خواهد یافت.")
                                    }
                                ) {
                                    Text("قطع اتصال پوشه")
                                }
                            }
                            if (liveRoot != defaultLiveRoot) {
                                OutlinedButton(
                                    onClick = {
                                        val def = FullArchiveExporter.resetActiveMotherFolderToDefault(context, workspace.name)
                                        onShowMessage("پوشه مادر فعال به نام پیش‌فرض «$def» بازگردانی شد.")
                                    }
                                ) {
                                    Text("بازگشت به پوشه پیش‌فرض")
                                }
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.syncAllToLiveFolderNow(
                                    context = context,
                                    useDigitalStamp = true
                                )
                            },
                            enabled = archiveState !is MainAppViewModel.ArchiveExportUiState.Running,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_live_archive_now_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("همگام‌سازی فوری کل مدارک در پوشه خودکار")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("افزودن ساعت به نام پوشه مادر (جلوگیری از تداخل)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = archiveIncludeTimeSuffix, onCheckedChange = { archiveIncludeTimeSuffix = it })
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            viewModel.startFullArchiveExport(
                                context = context,
                                treeUri = null,
                                useDigitalStamp = true,
                                includeTimeSuffix = archiveIncludeTimeSuffix
                            )
                        },
                        enabled = archiveState !is MainAppViewModel.ArchiveExportUiState.Running,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 148.dp)
                            .testTag("archive_save_downloads_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره یکجای کل مدارک در Downloads")
                    }
                    OutlinedButton(
                        onClick = { archiveFolderLauncher.launch(null) },
                        enabled = archiveState !is MainAppViewModel.ArchiveExportUiState.Running,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 148.dp)
                            .testTag("archive_pick_folder_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("خروجی یکجا در پوشه دلخواه")
                    }
                }
            }
        }

        // JSON Backup & Restore
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("پشتیبان‌گیری و بازیابی اطلاعات (JSON)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "از کل اطلاعات شرکت (کارفرمایان، تجهیزات، پرونده‌ها، دوره‌ها و اسناد مالی) خروجی JSON تهیه کنید یا فایل پشتیبان قبلی را بازیابی نمایید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val fn = "parham_backup_${ShamsiCalendar.todayShamsi().replace("/", "-")}.json"
                            exportBackupLauncher.launch(fn)
                        },
                        modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                    ) {
                        Text("خروجی پشتیبان")
                    }
                    if (viewModel.isAdmin) {
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                        ) {
                            Text("بازیابی از فایل")
                        }
                    }
                }
            }
        }

        // Granular Section & Full Factory Reset (Admin only)
        if (viewModel.isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = FailCrimson.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = FailCrimson)
                        Spacer(Modifier.width(8.dp))
                        Text("مدیریت و ریست بخش‌های اطلاعاتی و مالی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FailCrimson)
                    }
                    Text(
                        "برای پاکسازی داده‌های آزمایشی یا شروع دوره جدید، می‌توانید هر بخش را به‌صورت مجزا یا کل برنامه را بازنشانی کنید. برای جلوگیری از خطا، تأیید تایپ کلمه «تایید» لازم است.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    ResetActionType.entries.forEach { action ->
                        if (action == ResetActionType.FACTORY_FULL) {
                            Button(
                                onClick = { pendingResetAction = action },
                                colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(action.title)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { pendingResetAction = action },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(action.title)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFiscalConfigDialog) {
        FiscalYearConfigDialog(
            initial = viewModel.fiscalConfig(),
            onDismiss = { showFiscalConfigDialog = false },
            onSave = { cfg ->
                viewModel.saveFiscalConfig(cfg)
                showFiscalConfigDialog = false
            }
        )
    }

    if (showRestoreSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreSettingsConfirm = false },
            title = { Text("بازگردانی تنظیمات پیش‌فرض") },
            text = { Text("نرخ مالیات (۱۰٪)، کارمزد پیش‌فرض (۲۵٪)، پیشوند گواهینامه (PIP) و متن استاندارد شرایط به حالت پیش‌فرض بازمی‌گردد و ۹ خدمت استاندارد نیز همگام‌سازی می‌شوند.") },
            confirmButton = {
                Button(onClick = {
                    sessionViewModel.restoreDefaultCompanySettings(workspace.id)
                    sessionViewModel.restoreDefaultServiceTemplates(workspace)
                    showRestoreSettingsConfirm = false
                }) { Text("بازگردانی") }
            },
            dismissButton = { TextButton(onClick = { showRestoreSettingsConfirm = false }) { Text("انصراف") } }
        )
    }

    pendingResetAction?.let { action ->
        var confirmWord by remember(action) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingResetAction = null },
            title = { Text(action.title, color = FailCrimson, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(action.warning)
                    OutlinedTextField(
                        value = confirmWord,
                        onValueChange = { confirmWord = it },
                        label = { Text("برای اجرا کلمه «تایید» را بنویسید") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmWord.trim() == "تایید",
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        when (action) {
                            ResetActionType.CASES_AND_NCS -> viewModel.resetCasesAndNcsSection()
                            ResetActionType.COURSES -> viewModel.resetCoursesSection()
                            ResetActionType.CONTRACTING -> viewModel.resetContractingSection()
                            ResetActionType.ADMIN_OFFICE -> viewModel.resetAdminOfficeSection()
                            ResetActionType.CLIENTS_AND_EQUIPMENT -> viewModel.resetClientsAndEquipmentSection()
                            ResetActionType.FINANCE -> viewModel.resetFinanceSection()
                            ResetActionType.FACTORY_FULL -> viewModel.resetEntireWorkspaceToFactory()
                        }
                        pendingResetAction = null
                    }
                ) { Text("اجرای ریست") }
            },
            dismissButton = { TextButton(onClick = { pendingResetAction = null }) { Text("انصراف") } }
        )
    }

    if (showInvoiceLayoutEditor) {
        com.example.ui.components.InvoiceLayoutEditorDialog(
            workspace = workspace,
            isProforma = false,
            isAdmin = viewModel.isAdmin,
            onDismiss = { showInvoiceLayoutEditor = false },
            onSaveLayout = { json ->
                viewModel.saveWorkspaceInvoiceLayout(json)
                showInvoiceLayoutEditor = false
            },
            onSaveSeals = { stampB64, dirSigB64, techName, techSigB64 ->
                stampImageBase64 = stampB64
                directorSignatureBase64 = dirSigB64
                techDirectorName = techName
                techDirectorSignatureBase64 = techSigB64
                viewModel.saveWorkspaceCertificateSeals(stampB64, dirSigB64, techName, techSigB64)
            }
        )
    }

    if (showReportLogosDialog && (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance)) {
        com.example.ui.components.ReportSidebarLogosDialog(
            initialLogos = workspace.normalizedReportSidebarLogos(),
            onDismiss = { showReportLogosDialog = false },
            onSave = { logos ->
                viewModel.saveReportSidebarLogos(logos)
                showReportLogosDialog = false
            }
        )
    }

    if (pendingTtfUri != null) {
        val uriToImport = pendingTtfUri!!
        AlertDialog(
            onDismissRequest = { pendingTtfUri = null },
            title = { Text("افزودن فونت جدید (.ttf)") },
            text = {
                OutlinedTextField(
                    value = pendingTtfName,
                    onValueChange = { pendingTtfName = it.take(60) },
                    label = { Text("نام نمایشی فونت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nameSnapshot = pendingTtfName
                        pendingTtfUri = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                CertificateFontManager.importFontFromUri(context, uriToImport, nameSnapshot)
                            }
                            res.onSuccess { opt ->
                                fontRevision++
                                onShowMessage("فونت «${opt.displayName}» به بانک فونت‌های گواهینامه اضافه شد.")
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "خطا در افزودن فونت", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) { Text("ثبت فونت") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTtfUri = null }) { Text("انصراف") }
            }
        )
    }

    when (val st = archiveState) {
        is MainAppViewModel.ArchiveExportUiState.Running -> {
            val total = st.progress.total.coerceAtLeast(1)
            val fraction = (st.progress.current.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FolderCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("در حال بایگانی کلیه مدارک...", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "مرحله ${st.progress.current} از $total (${(fraction * 100).toInt()}٪)"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(st.progress.currentLabel, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "لطفاً تا پایان ساخت فایل‌های PDF و تصاویر صبر کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {}
            )
        }
        is MainAppViewModel.ArchiveExportUiState.Completed -> {
            val r = st.result
            AlertDialog(
                onDismissRequest = { viewModel.dismissArchiveExportState() },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PassEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("بایگانی کامل مدارک ذخیره شد", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("مسیر پوشه مادر:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                r.destinationLabel,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "• مجموع فایل‌های ذخیره‌شده: ${r.totalFilesWritten} فایل" +
                                    (if (r.failedFilesCount > 0) " (${r.failedFilesCount} ناموفق)" else "")
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• پرونده‌های ارزیابی ایمنی: ${r.caseCount} پوشه"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• دوره‌های آموزشی: ${r.courseCount} پوشه (${r.trainingCertCount} گواهینامه)"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• فاکتورها و پیش‌فاکتورهای PDF: ${r.invoiceDocCount} سند"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• پیمان‌های پیمانکاری: ${r.contractCount} پوشه"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• نامه‌های دبیرخانه و لیست‌های حقوق: ${r.letterCount} نامه • ${r.payrollRunCount} لیست حقوق"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• تصاویر بازرسی و عدم انطباق: ${r.photoCount} تصویر"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits("• مهر و امضاهای دیجیتال: ${r.sealCount} تصویر"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissArchiveExportState() }) { Text("تأیید و بستن") }
                }
            )
        }
        is MainAppViewModel.ArchiveExportUiState.Failed -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissArchiveExportState() },
                title = { Text("خطا در بایگانی مدارک", color = FailCrimson, fontWeight = FontWeight.Bold) },
                text = { Text(st.errorMessage, style = MaterialTheme.typography.bodySmall) },
                confirmButton = {
                    Button(onClick = { viewModel.dismissArchiveExportState() }) { Text("متوجه شدم") }
                }
            )
        }
        MainAppViewModel.ArchiveExportUiState.Idle -> Unit
    }
}

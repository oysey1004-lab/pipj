package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DefaultTemplates
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.DocumentSealScope
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.InspectionReportFilter
import com.example.model.LineItem
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.TestResultItem
import com.example.model.Workspace
import com.example.ui.components.DraftLineItem
import com.example.ui.components.FullScreenModalDialog
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.InvoiceLineItemsEditor
import com.example.ui.components.InvoiceLineItemsPreviewList
import com.example.ui.components.QrDisplayDialog
import com.example.ui.components.QuickLinePreset
import com.example.ui.components.ResultChip
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.StageBadge
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.PdfGenerator
import com.example.util.QrHelper
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.example.viewmodel.MainAppViewModel
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaseDetailSheet(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    caseItem: InspectionCase,
    allCases: List<InspectionCase> = emptyList(),
    client: Client?,
    service: ServiceTemplate?,
    staff: List<StaffMember>,
    equipment: List<EquipmentItem>,
    contracts: List<ContractProject> = emptyList(),
    onNavigateToContract: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    var selectedTab by remember(caseItem.id, viewModel.canManageCaseFinance, viewModel.canEditCaseFieldInspection) {
        mutableIntStateOf(
            when {
                !viewModel.canManageCaseFinance -> 1
                !viewModel.canEditCaseFieldInspection -> 0
                caseItem.stage >= 2 -> 1
                else -> 0
            }
        )
    }
    val photos by remember(caseItem.id) { viewModel.observeCasePhotos(caseItem.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Mutable field execution state
    var equipTypeFilter by remember(caseItem.id) { mutableStateOf(caseItem.equipTypeFilter) }
    var showAllFiltered by remember { mutableStateOf(false) }
    var gpsCoords by remember(caseItem.id) { mutableStateOf(caseItem.gpsCoords) }
    var selectedEquipId by remember(caseItem.id) { mutableStateOf(caseItem.equipmentId) }
    val specsMap = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.specs) } }
    val selectedInstruments = remember(caseItem.id) { mutableStateMapOf<String, Boolean>().apply { caseItem.instrumentIds.forEach { put(it, true) } } }
    val testList = remember(caseItem.id) {
        mutableStateOf<List<TestResultItem>>(emptyList())
    }
    LaunchedEffect(caseItem.id, service?.tests) {
        val currentSnapshot = testList.value
        val sourceList = if (currentSnapshot.isNotEmpty()) currentSnapshot else caseItem.testResults
        val byLabel = sourceList.associateBy { it.label.trim() }
        val stdTests = service?.tests.orEmpty()
        val stdOrdered = stdTests.map { st ->
            val prev = byLabel[st.label.trim()]
            if (prev != null) {
                prev.copy(
                    unit = st.unit.ifBlank { prev.unit },
                    operator = st.operator.ifBlank { prev.operator },
                    limit = prev.limit.ifBlank { st.defaultLimit },
                    equipTypeFilter = st.equipTypeFilter
                )
            } else {
                TestResultItem(
                    label = st.label,
                    unit = st.unit,
                    operator = st.operator,
                    limit = st.defaultLimit,
                    equipTypeFilter = st.equipTypeFilter
                )
            }
        }
        val stdLabels = stdTests.map { it.label.trim() }.toSet()
        val customExtras = sourceList.filter { it.label.trim() !in stdLabels }
        testList.value = stdOrdered + customExtras
    }
    val checkAnswers = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.checklistAnswers) } }
    val checkNotes = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.checklistNotes) } }
    var inspectorNote by remember(caseItem.id) { mutableStateOf(caseItem.inspectorNote) }
    var projectAddress by remember(caseItem.id, caseItem.projectAddress) { mutableStateOf(caseItem.projectAddress) }
    var hoursWorkedStr by remember(caseItem.id) { mutableStateOf(if (caseItem.hoursWorked > 0) caseItem.hoursWorked.toString() else "4") }
    var fieldExpenseStr by remember(caseItem.id) { mutableStateOf(if (caseItem.fieldExpenseAmount > 0) caseItem.fieldExpenseAmount.toLong().toString() else "0") }
    var inspectorSig by remember(caseItem.id) { mutableStateOf(caseItem.inspectorSignature) }
    var clientSig by remember(caseItem.id) { mutableStateOf(caseItem.clientSignature) }
    var validUntilShamsi by remember(caseItem.id, caseItem.validUntilShamsi) {
        mutableStateOf(
            caseItem.validUntilShamsi.ifBlank {
                ShamsiCalendar.addMonthsShamsi(viewModel.effectiveDateShamsi(), 12)
            }
        )
    }

    val scope = rememberCoroutineScope()
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showEditFinancialsDialog by remember { mutableStateOf(false) }
    var showInvoiceLayoutEditor by remember { mutableStateOf(false) }
    var sealEditorInitialScope by remember { mutableStateOf(DocumentSealScope.INVOICE) }
    var showDispatchDialog by remember { mutableStateOf(false) }
    var sigTarget by remember { mutableStateOf<String?>(null) } // "inspector" or "client"
    var showQrModal by remember { mutableStateOf(false) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPhotoItemKey by rememberSaveable { mutableStateOf("camera") }
    var pendingPhotoCaption by rememberSaveable { mutableStateOf("عکس میدانی ${caseItem.caseNo}") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var voidPaymentIdx by remember { mutableStateOf<Int?>(null) }
    var showRevertInvoiceConfirm by remember { mutableStateOf(false) }
    var showDeleteCaseConfirm by remember { mutableStateOf(false) }
    var showLinkContractDialog by remember { mutableStateOf(false) }
    var showConvertToContractDialog by remember { mutableStateOf(false) }
    var useDigitalStampOnExport by remember(caseItem.id, workspace.useDigitalStampOnPdf) {
        mutableStateOf(workspace.useDigitalStampOnPdf)
    }
    val expertDigitalSig = remember(staff, caseItem.expertId, caseItem.expertUid) {
        staff.firstOrNull {
            (caseItem.expertId.isNotBlank() && it.id == caseItem.expertId) ||
                (caseItem.expertUid.isNotBlank() && it.uid == caseItem.expertUid)
        }?.signatureImageBase64.orEmpty()
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        gpsCoords = String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)
                    }
                }
            } catch (_: SecurityException) {
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            val itemKey = pendingPhotoItemKey
            val cap = pendingPhotoCaption
            scope.launch {
                val res = WatermarkedPhotoHelper.processAndSaveWatermarkedPhotoAsync(
                    context = context,
                    sourceUri = uri,
                    caseNo = caseItem.caseNo,
                    gpsCoords = gpsCoords,
                    itemLabel = if (itemKey == "general" || itemKey == "camera") "" else itemKey,
                    customDateShamsi = viewModel.effectiveDateShamsi()
                )
                isProcessingPhoto = false
                if (res != null) {
                    viewModel.addCasePhoto(
                        caseItem.id, itemKey, cap,
                        gpsCoords, res.localFilePath, res.thumbnailBase64, res.capturedAtShamsi
                    )
                } else {
                    Toast.makeText(context, "خطا در پردازش یا خواندن تصویر انتخاب‌شده", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        pendingCameraUriStr = null
        if (ok && uri != null) {
            isProcessingPhoto = true
            val itemKey = pendingPhotoItemKey
            val cap = pendingPhotoCaption
            scope.launch {
                val res = WatermarkedPhotoHelper.processAndSaveWatermarkedPhotoAsync(
                    context = context,
                    sourceUri = uri,
                    caseNo = caseItem.caseNo,
                    gpsCoords = gpsCoords,
                    itemLabel = if (itemKey == "general" || itemKey == "camera") "" else itemKey,
                    customDateShamsi = viewModel.effectiveDateShamsi()
                )
                isProcessingPhoto = false
                if (res != null) {
                    viewModel.addCasePhoto(
                        caseItem.id, itemKey, cap,
                        gpsCoords, res.localFilePath, res.thumbnailBase64, res.capturedAtShamsi
                    )
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر دوربین", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCameraSafely(itemKey: String = "camera", caption: String = "عکس میدانی ${caseItem.caseNo}") {
        pendingPhotoItemKey = itemKey
        pendingPhotoCaption = caption
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "cap_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        } catch (e: Throwable) {
            pendingCameraUriStr = null
            Toast.makeText(context, "خطا در باز کردن دوربین: ${e.localizedMessage ?: "عدم دسترسی"}", Toast.LENGTH_LONG).show()
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            launchCameraSafely(pendingPhotoItemKey, pendingPhotoCaption)
        } else {
            Toast.makeText(context, "دسترسی دوربین برای تصویربرداری میدانی لازم است.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestCameraCapture(itemKey: String = "camera", caption: String = "عکس میدانی ${caseItem.caseNo}") {
        pendingPhotoItemKey = itemKey
        pendingPhotoCaption = caption
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraSafely(itemKey, caption)
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    FullScreenModalDialog(onDismissRequest = onDismiss) { safeInsets ->
        Scaffold(
            contentWindowInsets = safeInsets,
            topBar = {
                TopAppBar(
                    windowInsets = safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    title = {
                        Column {
                            Text(
                                ShamsiCalendar.toPersianDigits("${caseItem.caseNo} — ${caseItem.clientName}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(caseItem.serviceName, style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    },
                    actions = {
                        StageBadge(caseItem.stage)
                        Spacer(Modifier.width(8.dp))
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
            ) {
                if (viewModel.canManageCaseFinance) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("مالی، قرارداد و PDF") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("بازرسی میدانی، عکس و امضاء") })
                    }
                }

                if (selectedTab == 0 && viewModel.canManageCaseFinance) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Stage stepper actions
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("گردش کار ۵ مرحله‌ای پرونده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (caseItem.stage == 0 && viewModel.canManageCaseFinance) {
                                            Button(
                                                onClick = { viewModel.confirmAndInvoiceCase(caseItem) },
                                                modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("confirm_invoice_button")
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("تأیید و صدور فاکتور")
                                            }
                                        }
                                        if (caseItem.stage <= 2 || (viewModel.canManageCaseFinance && caseItem.stage <= 3)) {
                                            OutlinedButton(
                                                onClick = { showDispatchDialog = true },
                                                modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                            ) {
                                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (caseItem.stage <= 2) "اعزام کارشناس" else "تغییر کارشناس")
                                            }
                                        }
                                    }
                                    Text(
                                        "کارشناس مسئول: ${caseItem.expertName.ifBlank { "تعیین‌نشده" }}  |  تاریخ بازدید: ${ShamsiCalendar.toPersianDigits(caseItem.visitDateShamsi.ifBlank { "-" })}  |  انقضاء: ${ShamsiCalendar.toPersianDigits(caseItem.validUntilShamsi.ifBlank { "-" })}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedTextField(
                                        value = projectAddress,
                                        onValueChange = { projectAddress = it },
                                        label = { Text("نشانی محل پروژه / بازرسی (درج در گواهینامه)") },
                                        modifier = Modifier.fillMaxWidth().testTag("overview_case_project_address_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ShamsiDateField(
                                            value = validUntilShamsi,
                                            label = "تاریخ انقضای گواهینامه (شمسی)",
                                            onDateSelected = { validUntilShamsi = it },
                                            modifier = Modifier.weight(1f).testTag("overview_case_valid_until_input")
                                        )
                                        OutlinedButton(
                                            onClick = { viewModel.updateCaseValidUntil(caseItem, validUntilShamsi, projectAddress) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("save_case_valid_until_button")
                                        ) {
                                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ذخیره مشخصات")
                                        }
                                    }
                                    if (caseItem.stage >= 4) {
                                        OutlinedButton(
                                            onClick = { viewModel.renewInspectionCase(caseItem) },
                                            enabled = !caseItem.renewed,
                                            modifier = Modifier.fillMaxWidth().testTag("renew_case_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (caseItem.renewed) "تمدید دوره‌ای سالانه قبلاً ایجاد شده ✓" else "تمدید دوره‌ای سالانه (ایجاد پرونده جدید)")
                                        }
                                    }
                                }
                            }
                        }

                        // Dual-mode execution: Normal (Invoice) vs Contract / Setad
                        item {
                            val matchedContract = contracts.firstOrNull { it.id == caseItem.contractId }
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            if (caseItem.isContractMode()) "حالت اجرا: پیمانی / سامانه ستاد" else "حالت اجرا: عادی (فاکتوری)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (caseItem.isContractMode()) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("متصل به پیمان: ${caseItem.contractCode} — ${caseItem.contractTitle}"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (matchedContract?.setadTenderNo?.isNotBlank() == true) {
                                            Text(
                                                ShamsiCalendar.toPersianDigits("شماره مناقصه / سامانه ستاد: ${matchedContract.setadTenderNo}"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (viewModel.canAccessContracting) {
                                                Button(
                                                    onClick = { onNavigateToContract(caseItem.contractId) },
                                                    modifier = Modifier.testTag("open_linked_contract_button")
                                                ) {
                                                    Icon(Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("مشاهده پیمان")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { showLinkContractDialog = true },
                                                enabled = contracts.isNotEmpty(),
                                                modifier = Modifier.testTag("change_case_contract_button")
                                            ) {
                                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تغییر پیمان")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.linkCaseToContract(caseItem, null) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                                modifier = Modifier.testTag("unlink_case_contract_button")
                                            ) {
                                                Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("حالت عادی (قطع اتصال)")
                                            }
                                        }
                                    } else {
                                        Text(
                                            "این پرونده به‌صورت عادی و با پیش‌فاکتور/فاکتور مستقیم اجرا می‌شود. در صورت ارائه از طریق قرارداد یا مناقصه ستاد می‌توانید آن را به پیمان متصل یا تبدیل کنید.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = { showLinkContractDialog = true },
                                                enabled = contracts.isNotEmpty(),
                                                modifier = Modifier.testTag("link_case_to_contract_button")
                                            ) {
                                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("اتصال به پیمان موجود")
                                            }
                                            Button(
                                                onClick = { showConvertToContractDialog = true },
                                                modifier = Modifier.testTag("convert_case_to_contract_button")
                                            ) {
                                                Icon(Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تبدیل به پیمان ستاد")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (viewModel.canManageCaseFinance) {
                            item {
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("خلاصه مالی و اقلام فاکتور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (caseItem.stage == 0) {
                                                TextButton(
                                                    onClick = { showEditFinancialsDialog = true },
                                                    modifier = Modifier.testTag("edit_case_financials_button")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ویرایش اقلام")
                                                }
                                            }
                                        }
                                        InvoiceLineItemsPreviewList(
                                            lineItems = caseItem.lineItems,
                                            vatPercent = workspace.vatPercent,
                                            discount = caseItem.discount,
                                            subTotal = caseItem.subTotal,
                                            netAmount = caseItem.netAmount,
                                            vatAmount = caseItem.vatAmount,
                                            paidAmount = caseItem.paidAmount,
                                            poNumber = caseItem.poNumber,
                                            paymentTerms = caseItem.paymentTerms,
                                            pfUntilShamsi = caseItem.pfUntilShamsi,
                                            invoiceDateShamsi = caseItem.invoiceDateShamsi,
                                            invoiceDueShamsi = caseItem.invoiceDueShamsi,
                                            financialNote = caseItem.financialNote
                                        )
                                        if (caseItem.commissionAmount > 0) {
                                            Text("کارمزد کارشناس محاسبه‌شده: ${ShamsiCalendar.formatRial(caseItem.commissionAmount)}", color = AmberSecondary)
                                        }
                                        if (caseItem.stage >= 1) {
                                            Button(
                                                onClick = { showPaymentDialog = true },
                                                modifier = Modifier.fillMaxWidth().testTag("record_payment_button")
                                            ) {
                                                Icon(Icons.Default.Payment, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("ثبت دریافت وجه از کارفرما")
                                            }
                                        } else {
                                            Text(
                                                "برای ثبت دریافت وجه و صدور سند، ابتدا «تأیید و صدور فاکتور» را بزنید.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                    if (caseItem.payments.isNotEmpty()) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text("سوابق دریافت وجه ثبت‌شده:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        caseItem.payments.forEachIndexed { idx, pay ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("${pay.dateShamsi} • ${pay.method} (${pay.refNo.ifBlank { "-" }})"),
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    Text(
                                                        ShamsiCalendar.formatRial(pay.amount),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PassEmerald
                                                    )
                                                }
                                                IconButton(onClick = { voidPaymentIdx = idx }) {
                                                    Icon(Icons.Default.Undo, contentDescription = "ابطال دریافت", tint = FailCrimson)
                                                }
                                            }
                                        }
                                    }

                                    if (caseItem.stage >= 1) {
                                        OutlinedButton(
                                            onClick = { showRevertInvoiceConfirm = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Undo, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("برگشت فاکتور به پیش‌فاکتور (با سند معکوس)", color = AmberSecondary)
                                        }
                                    }
                                    if (viewModel.isAdmin && caseItem.stage == 0 && caseItem.paidAmount <= 0.0) {
                                        OutlinedButton(
                                            onClick = { showDeleteCaseConfirm = true },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("حذف پیش‌نویس پرونده")
                                        }
                                    }
                                }
                            }
                        }
                    }

                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("اسناد PDF و کد اصالت QR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "چاپ مهر و امضای دیجیتال روی خروجی‌های PDF",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = useDigitalStampOnExport,
                                            onCheckedChange = { useDigitalStampOnExport = it }
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportInvoicePdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        caseItem = caseItem,
                                                        client = client,
                                                        isProforma = caseItem.stage == 0,
                                                        useDigitalStamp = useDigitalStampOnExport,
                                                        inspectorSigBase64 = expertDigitalSig
                                                    )
                                                    viewModel.archiveCaseInvoiceNow(caseItem)
                                                }
                                            },
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (caseItem.stage == 0) "PDF پیش‌فاکتور" else "PDF فاکتور")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportContractPdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        caseItem = caseItem,
                                                        client = client,
                                                        useDigitalStamp = useDigitalStampOnExport,
                                                        inspectorSigBase64 = expertDigitalSig
                                                    )
                                                    viewModel.archiveCaseContractNow(caseItem)
                                                }
                                            },
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF قرارداد")
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportInspectionReportPdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        caseItem = caseItem,
                                                        service = service,
                                                        client = client,
                                                        equipment = equipment,
                                                        photos = photos,
                                                        useDigitalStamp = useDigitalStampOnExport,
                                                        inspectorSigBase64 = expertDigitalSig
                                                    )
                                                    viewModel.archiveCaseReportNow(caseItem)
                                                }
                                            },
                                            modifier = Modifier.weight(1f).widthIn(min = 160.dp)
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF گزارش فنی و گواهی")
                                        }
                                        if (caseItem.trackingCode.isNotBlank()) {
                                            OutlinedButton(onClick = { showQrModal = true }) {
                                                Icon(Icons.Default.QrCode2, contentDescription = "QR")
                                                Spacer(Modifier.width(4.dp))
                                                Text("QR اصالت")
                                            }
                                        }
                                    }
                                    if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                        OutlinedButton(
                                            onClick = {
                                                sealEditorInitialScope = DocumentSealScope.INVOICE
                                                showInvoiceLayoutEditor = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("open_case_invoice_layout_editor_button")
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تنظیم محل مهر و امضا (فاکتور / قرارداد / گزارش)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Field Inspection Execution
                    val canEditField = viewModel.canEditCaseFieldInspection
                    val filterOpts = DefaultTemplates.filterOptionsForService(caseItem.serviceCode)
                    val missingStandardTests = service?.tests.orEmpty().filter { st ->
                        testList.value.none { it.label == st.label }
                    }
                    val visibleTests = testList.value.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
                        InspectionReportFilter.matchesUsageFilter(t.equipTypeFilter, equipTypeFilter, showAllFiltered)
                    }
                    val visibleSections = service?.sections.orEmpty().filter { sec ->
                        InspectionReportFilter.matchesUsageFilter(sec.equipTypeFilter, equipTypeFilter, showAllFiltered)
                    }

                    val totalInspectItems = visibleTests.size + visibleSections.sumOf { it.items.size }
                    val completedTests = visibleTests.count { (_, t) ->
                        if (t.operator == "manual") t.manualResult.isNotBlank() else t.measured.isNotBlank()
                    }
                    val completedChecks = visibleSections.sumOf { sec ->
                        sec.items.count { ci -> !checkAnswers[ci.code].isNullOrBlank() }
                    }
                    val completedCount = completedTests + completedChecks
                    val progressRatio = if (totalInspectItems > 0) completedCount.toFloat() / totalInspectItems.toFloat() else 1f
                    val previousEquipCase = remember(selectedEquipId, allCases, caseItem.id) {
                        if (selectedEquipId.isBlank()) null
                        else allCases
                            .filter { it.equipmentId == selectedEquipId && it.id != caseItem.id }
                            .sortedByDescending { it.dateShamsi }
                            .firstOrNull()
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!canEditField) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "حالت فقط-خواندنی: ثبت نتایج بازرسی میدانی، عکس و امضاء در سطح دسترسی کارشناس بازرس یا مدیر قرار دارد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        // Completion Progress Card
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("پیشرفت تکمیل بازرسی میدانی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            ShamsiCalendar.toPersianDigits("$completedCount از $totalInspectItems (${(progressRatio * 100).toInt()}٪)"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (progressRatio >= 1f) PassEmerald else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progressRatio.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }

                        // Previous Equipment Inspection Comparison Card
                        if (previousEquipCase != null) {
                            item {
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "مقایسه با دوره قبل تجهیز (${previousEquipCase.caseNo})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            ShamsiCalendar.toPersianDigits("تاریخ دوره قبل: ${previousEquipCase.dateShamsi}  |  نتیجه: ${previousEquipCase.overallResult.ifBlank { "ثبت‌نشده" }}"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val prevTestsByLabel = previousEquipCase.testResults.associateBy { it.label }
                                        val comparable = testList.value.mapNotNull { cur ->
                                            val prev = prevTestsByLabel[cur.label]
                                            if (prev != null && (prev.measured.isNotBlank() || prev.manualResult.isNotBlank())) cur to prev else null
                                        }.take(4)
                                        comparable.forEach { (cur, prev) ->
                                            val prevValStr = if (prev.operator == "manual") prev.manualResult else "${prev.measured} ${prev.unit}"
                                            val prevNum = ShamsiCalendar.parseDoubleOrNull(prev.measured)
                                            val curNum = ShamsiCalendar.parseDoubleOrNull(cur.measured)
                                            val deltaStr = if (prevNum != null && curNum != null) {
                                                val diff = curNum - prevNum
                                                val sign = if (diff > 0) "+" else ""
                                                " (تغییر: ${sign}${String.format(Locale.US, "%.2f", diff)})"
                                            } else ""
                                            Text(
                                                ShamsiCalendar.toPersianDigits("• ${cur.label}: قبلی $prevValStr$deltaStr"),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // GPS, Filter, & Calibrated Instruments
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("اطلاعات میدانی و فیلتر هوشمند", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "مختصات GPS: ${gpsCoords.ifBlank { "ثبت‌نشده" }}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            enabled = canEditField,
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    try {
                                                        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                                            if (loc != null) gpsCoords = String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)
                                                        }
                                                    } catch (_: SecurityException) {}
                                                } else {
                                                    locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ثبت GPS")
                                        }
                                    }

                                    if (filterOpts.isNotEmpty()) {
                                        var exp by remember { mutableStateOf(false) }
                                        ExposedDropdownMenuBox(expanded = exp && canEditField, onExpandedChange = { if (canEditField) exp = it }) {
                                            val curLbl = filterOpts.firstOrNull { it.first == equipTypeFilter }?.second ?: "همه بخش‌ها"
                                            OutlinedTextField(
                                                value = curLbl,
                                                onValueChange = {},
                                                readOnly = true,
                                                enabled = canEditField,
                                                label = { Text("نوع کاربری / تجهیز (فیلتر آزمون و چک‌لیست)") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(exp && canEditField) },
                                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            )
                                            ExposedDropdownMenu(expanded = exp && canEditField, onDismissRequest = { exp = false }) {
                                                filterOpts.forEach { (k, v) ->
                                                    DropdownMenuItem(text = { Text(v) }, onClick = { equipTypeFilter = k; exp = false })
                                                }
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("show_all_usage_sections_checkbox")
                                        ) {
                                            Checkbox(
                                                checked = showAllFiltered,
                                                onCheckedChange = { showAllFiltered = it }
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "نمایش همه بخش‌ها (تست‌ها و چک‌لیست‌های سایر کاربری‌ها)",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        val activeKey = if (showAllFiltered) "" else equipTypeFilter
                                        val activeLbl = filterOpts.firstOrNull { it.first == activeKey }?.second ?: "همه بخش‌ها"
                                        val activeCheckTotal = visibleSections.sumOf { it.items.size }
                                        val guideNote = DefaultTemplates.usageGuidanceFor(caseItem.serviceCode, activeKey)
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "دامنه فعال ($activeLbl): ${visibleTests.size} آزمون • $activeCheckTotal بند چک‌لیست در ${visibleSections.size} بخش"
                                                    ),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (guideNote.isNotBlank()) {
                                                    Text(
                                                        guideNote,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val labInstruments = equipment.filter { it.kindEnum() == EquipmentKind.LAB_INSTRUMENT }
                                    if (labInstruments.isNotEmpty()) {
                                        val refDateLatin = ShamsiCalendar.toLatinDigits(
                                            caseItem.visitDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() }
                                        ).trim()
                                        Text("تجهیزات اندازه‌گیری کالیبره‌شده استفاده‌شده:", style = MaterialTheme.typography.labelLarge)
                                        labInstruments.forEach { inst ->
                                            val expLatin = ShamsiCalendar.toLatinDigits(inst.calibrationExpiryShamsi).trim()
                                            val isExpired = expLatin.length >= 8 && expLatin < refDateLatin
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Checkbox(
                                                    checked = selectedInstruments[inst.id] == true,
                                                    enabled = canEditField,
                                                    onCheckedChange = { selectedInstruments[inst.id] = it }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${inst.name} (اعتبار: ${ShamsiCalendar.toPersianDigits(inst.calibrationExpiryShamsi.ifBlank { "-" })})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isExpired) FailCrimson else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (isExpired) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                Icons.Default.Warning,
                                                                contentDescription = "هشدار انقضای کالیبراسیون",
                                                                tint = FailCrimson,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                "کالیبراسیون منقضی شده است",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = FailCrimson,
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

                        // Spec Fields
                        if (service?.specFields?.isNotEmpty() == true) {
                            item {
                                var specsExpanded by rememberSaveable(caseItem.id, service.code) {
                                    mutableStateOf(true)
                                }
                                val filledSpecCount = service.specFields.count { !specsMap[it.key].isNullOrBlank() }
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { specsExpanded = !specsExpanded },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "مشخصات فنی تجهیز / سایت",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "$filledSpecCount از ${service.specFields.size} مشخصه تکمیل‌شده"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (filledSpecCount > 0) PassEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (specsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (specsExpanded) "بستن مشخصات فنی" else "باز کردن مشخصات فنی"
                                            )
                                        }
                                        AnimatedVisibility(visible = specsExpanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                service.specFields.forEach { sf ->
                                                    val curVal = specsMap[sf.key].orEmpty()
                                                    when {
                                                        sf.fieldType == "sel" && sf.options.isNotEmpty() -> {
                                                            var selExpanded by remember(sf.key) { mutableStateOf(false) }
                                                            ExposedDropdownMenuBox(
                                                                expanded = selExpanded && canEditField,
                                                                onExpandedChange = { if (canEditField) selExpanded = it }
                                                            ) {
                                                                OutlinedTextField(
                                                                    value = curVal,
                                                                    onValueChange = {},
                                                                    readOnly = true,
                                                                    enabled = canEditField,
                                                                    label = { Text(sf.label) },
                                                                    placeholder = { Text("انتخاب کنید...") },
                                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(selExpanded && canEditField) },
                                                                    singleLine = true,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                                )
                                                                ExposedDropdownMenu(
                                                                    expanded = selExpanded && canEditField,
                                                                    onDismissRequest = { selExpanded = false }
                                                                ) {
                                                                    if (curVal.isNotBlank()) {
                                                                        DropdownMenuItem(
                                                                            text = { Text("— پاک کردن انتخاب —", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                            onClick = {
                                                                                specsMap.remove(sf.key)
                                                                                selExpanded = false
                                                                            }
                                                                        )
                                                                    }
                                                                    sf.options.forEach { opt ->
                                                                        DropdownMenuItem(
                                                                            text = { Text(opt) },
                                                                            onClick = {
                                                                                specsMap[sf.key] = opt
                                                                                selExpanded = false
                                                                            }
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        sf.fieldType == "combo" && sf.options.isNotEmpty() -> {
                                                            var comboExpanded by remember(sf.key) { mutableStateOf(false) }
                                                            ExposedDropdownMenuBox(
                                                                expanded = comboExpanded && canEditField,
                                                                onExpandedChange = { if (canEditField) comboExpanded = it }
                                                            ) {
                                                                OutlinedTextField(
                                                                    value = curVal,
                                                                    onValueChange = { if (canEditField) specsMap[sf.key] = it },
                                                                    readOnly = !canEditField,
                                                                    enabled = canEditField,
                                                                    label = { Text(sf.label) },
                                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(comboExpanded && canEditField) },
                                                                    singleLine = true,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                                                                )
                                                                ExposedDropdownMenu(
                                                                    expanded = comboExpanded && canEditField,
                                                                    onDismissRequest = { comboExpanded = false }
                                                                ) {
                                                                    sf.options.forEach { opt ->
                                                                        DropdownMenuItem(
                                                                            text = { Text(opt) },
                                                                            onClick = {
                                                                                specsMap[sf.key] = opt
                                                                                comboExpanded = false
                                                                            }
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            OutlinedTextField(
                                                                value = curVal,
                                                                onValueChange = { if (canEditField) specsMap[sf.key] = it },
                                                                enabled = canEditField,
                                                                label = { Text(sf.label) },
                                                                singleLine = true,
                                                                modifier = Modifier.fillMaxWidth()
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

                        // Dynamic Filtered Tests
                        if (missingStandardTests.isNotEmpty() && canEditField) {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        val appended = missingStandardTests.map { st ->
                                            TestResultItem(
                                                label = st.label,
                                                unit = st.unit,
                                                operator = st.operator,
                                                limit = st.defaultLimit,
                                                equipTypeFilter = st.equipTypeFilter
                                            )
                                        }
                                        testList.value = testList.value + appended
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("append_missing_standard_tests_button")
                                ) {
                                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "افزودن ${missingStandardTests.size} آزمون جدید استاندارد به این پرونده"
                                        )
                                    )
                                }
                            }
                        }
                        if (visibleTests.isNotEmpty()) {
                            item {
                                Text("نتایج اندازه‌گیری و آزمون‌ها (${ShamsiCalendar.toPersianDigits(visibleTests.size.toString())} مورد)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(visibleTests, key = { "${it.first}_${it.second.label}" }) { (origIdx, test) ->
                                val prevReading = previousEquipCase?.testResults
                                    ?.firstOrNull { it.label.trim() == test.label.trim() }
                                    ?.takeIf { it.measured.isNotBlank() || it.manualResult.isNotBlank() }
                                Card(shape = MaterialTheme.shapes.small) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(test.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                                if (prevReading != null) {
                                                    val prevStr = if (prevReading.operator == "manual") {
                                                        prevReading.manualResult
                                                    } else {
                                                        "${prevReading.measured} ${prevReading.unit}".trim()
                                                    }
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("دوره قبل (${previousEquipCase?.dateShamsi.orEmpty()}): $prevStr"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            ResultChip(test.evaluate())
                                        }
                                        if (test.operator == "manual") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf("قبول", "مردود").forEach { opt ->
                                                    FilterChip(
                                                        selected = test.manualResult == opt,
                                                        enabled = canEditField,
                                                        onClick = {
                                                            if (!canEditField) return@FilterChip
                                                            val mutable = testList.value.toMutableList()
                                                            mutable[origIdx] = test.copy(manualResult = opt)
                                                            testList.value = mutable
                                                        },
                                                        label = { Text(opt) }
                                                    )
                                                }
                                            }
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(
                                                    value = test.measured,
                                                    onValueChange = { v ->
                                                        if (!canEditField) return@OutlinedTextField
                                                        val mutable = testList.value.toMutableList()
                                                        mutable[origIdx] = test.copy(measured = v)
                                                        testList.value = mutable
                                                    },
                                                    enabled = canEditField,
                                                    label = { Text(if (test.unit.isNotBlank()) "مقدار (${test.unit})" else "مقدار") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier.weight(1.2f)
                                                )
                                                OutlinedTextField(
                                                    value = test.limit,
                                                    onValueChange = { l ->
                                                        if (!canEditField) return@OutlinedTextField
                                                        val mutable = testList.value.toMutableList()
                                                        mutable[origIdx] = test.copy(limit = l)
                                                        testList.value = mutable
                                                    },
                                                    enabled = canEditField,
                                                    label = { Text("حد (${test.operator})") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier.weight(0.9f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Batch checklist helper buttons
                        if (visibleSections.isNotEmpty() && canEditField) {
                            item {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            visibleSections.flatMap { it.items }.forEach { ci ->
                                                checkAnswers[ci.code] = "منطبق"
                                            }
                                        },
                                        modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                    ) {
                                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp), tint = PassEmerald)
                                        Spacer(Modifier.width(4.dp))
                                        Text("همه منطبق ✓")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            visibleSections.flatMap { it.items }.forEach { ci ->
                                                checkAnswers.remove(ci.code)
                                            }
                                        },
                                        modifier = Modifier.weight(0.75f).widthIn(min = 110.dp)
                                    ) {
                                        Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("پاک کردن")
                                    }
                                }
                            }
                        }

                        // Dynamic Filtered Checklist Sections
                        visibleSections.forEach { sec ->
                            val secAnswered = sec.items.count { !checkAnswers[it.code].isNullOrBlank() }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            sec.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            ShamsiCalendar.toPersianDigits("$secAnswered از ${sec.items.size} بند تکمیل‌شده"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (secAnswered == sec.items.size) PassEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (canEditField) {
                                        TextButton(
                                            onClick = {
                                                sec.items.forEach { ci -> checkAnswers[ci.code] = "منطبق" }
                                            }
                                        ) {
                                            Text("همه منطبق ✓", color = PassEmerald, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                            items(sec.items, key = { it.code }) { itemDef ->
                                val ans = checkAnswers[itemDef.code].orEmpty()
                                val itemPhotoCount = photos.count { it.itemKey == itemDef.code }
                                Card(shape = MaterialTheme.shapes.small) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                "${itemDef.code}: ${itemDef.text}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (canEditField) {
                                                IconButton(
                                                    onClick = { requestCameraCapture(itemDef.code, "بند ${itemDef.code}: ${itemDef.text.take(36)}") }
                                                ) {
                                                    Icon(
                                                        Icons.Default.AddAPhoto,
                                                        contentDescription = "عکس مستند بند ${itemDef.code}",
                                                        tint = if (itemPhotoCount > 0) PassEmerald else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                        if (itemDef.standardRef.isNotBlank()) {
                                            Text(
                                                ShamsiCalendar.toPersianDigits(
                                                    "مرجع: ${itemDef.standardRef}" + if (itemPhotoCount > 0) "  •  $itemPhotoCount تصویر پیوست" else ""
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf("منطبق" to PassEmerald, "نامنطبق" to FailCrimson, "عدم شمول" to AmberSecondary).forEach { (opt, _) ->
                                                FilterChip(
                                                    selected = ans == opt,
                                                    enabled = canEditField,
                                                    onClick = { if (canEditField) checkAnswers[itemDef.code] = opt },
                                                    label = { Text(opt) }
                                                )
                                            }
                                        }
                                        if (ans == "نامنطبق") {
                                            OutlinedTextField(
                                                value = checkNotes[itemDef.code].orEmpty(),
                                                onValueChange = { if (canEditField) checkNotes[itemDef.code] = it },
                                                enabled = canEditField,
                                                label = { Text("شرح نقص برای ثبت خودکار NC") },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Watermarked Photos Section
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("مستندات تصویری با واترمارک تاریخ و GPS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (isProcessingPhoto) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        Text("در حال پردازش و درج واترمارک تاریخ و GPS...", style = MaterialTheme.typography.labelSmall)
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { requestCameraCapture("camera", "عکس میدانی ${caseItem.caseNo}") },
                                            enabled = canEditField && !isProcessingPhoto,
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("دوربین میدانی")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pendingPhotoItemKey = "general"
                                                pendingPhotoCaption = "مستند بازرسی ${caseItem.caseNo}"
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            enabled = canEditField && !isProcessingPhoto,
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("انتخاب از گالری")
                                        }
                                    }
                                    if (photos.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(photos, key = { it.id }) { ph ->
                                                val bmp = remember(ph.thumbnailBase64) { WatermarkedPhotoHelper.decodeBase64Bitmap(ph.thumbnailBase64) }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(104.dp)) {
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = ph.caption,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp))
                                                        )
                                                    } else {
                                                        Box(Modifier.size(96.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)))
                                                    }
                                                    Text(ph.caption.ifBlank { ph.itemKey }, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                                    Text(ShamsiCalendar.toPersianDigits(ph.capturedAtShamsi), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Notes, Hours, Signatures & Final Save / Issue
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("جمع‌بندی، ساعت کار و امضاهای دیجیتال", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = inspectorNote,
                                        onValueChange = { if (canEditField) inspectorNote = it },
                                        enabled = canEditField,
                                        label = { Text("نظریه کارشناس و توصیه‌های اصلاحی") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = hoursWorkedStr,
                                            onValueChange = { if (canEditField) hoursWorkedStr = it },
                                            enabled = canEditField,
                                            label = { Text("ساعت کارکرد") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (canEditField && viewModel.canManageCaseFinance) {
                                            OutlinedTextField(
                                                value = fieldExpenseStr,
                                                onValueChange = { fieldExpenseStr = it },
                                                label = { Text("هزینه میدانی (ریال)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            enabled = canEditField,
                                            onClick = { sigTarget = "inspector" },
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (inspectorSig.isNotBlank()) "امضای بازرس ✓" else "امضای بازرس")
                                        }
                                        OutlinedButton(
                                            enabled = canEditField,
                                            onClick = { sigTarget = "client" },
                                            modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                        ) {
                                            Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (clientSig.isNotBlank()) "امضای کارفرما ✓" else "امضای کارفرما")
                                        }
                                    }

                                    if (canEditField && viewModel.canManageCaseFinance) {
                                        OutlinedTextField(
                                            value = projectAddress,
                                            onValueChange = { projectAddress = it },
                                            label = { Text("نشانی محل پروژه / محل بازرسی (درج در گواهینامه)") },
                                            modifier = Modifier.fillMaxWidth().testTag("case_project_address_input")
                                        )
                                        if (!client?.addr.isNullOrBlank()) {
                                            TextButton(
                                                onClick = { projectAddress = client?.addr.orEmpty() }
                                            ) {
                                                Text("کپی از نشانی کارفرما (${client?.name.orEmpty()})")
                                            }
                                        }

                                        ShamsiDateField(
                                            value = validUntilShamsi,
                                            label = "تاریخ انقضای گواهینامه (شمسی)",
                                            onDateSelected = { validUntilShamsi = it },
                                            modifier = Modifier.fillMaxWidth().testTag("case_valid_until_input")
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (canEditField && viewModel.canManageCaseFinance) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.saveFieldInspection(
                                                        caseItem = caseItem,
                                                        gpsCoords = gpsCoords,
                                                        equipTypeFilter = equipTypeFilter,
                                                        equipmentId = selectedEquipId,
                                                        specs = specsMap.filterValues { it.isNotBlank() }.toMap(),
                                                        instrumentIds = selectedInstruments.filterValues { it }.keys.toList(),
                                                        testResults = testList.value,
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = ShamsiCalendar.parseAmount(fieldExpenseStr),
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = false,
                                                        validUntilShamsi = validUntilShamsi,
                                                        projectAddress = projectAddress
                                                    )
                                                },
                                                modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                            ) { Text("ذخیره موقت") }

                                            Button(
                                                onClick = {
                                                    viewModel.saveFieldInspection(
                                                        caseItem = caseItem,
                                                        gpsCoords = gpsCoords,
                                                        equipTypeFilter = equipTypeFilter,
                                                        equipmentId = selectedEquipId,
                                                        specs = specsMap.filterValues { it.isNotBlank() }.toMap(),
                                                        instrumentIds = selectedInstruments.filterValues { it }.keys.toList(),
                                                        testResults = testList.value,
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = ShamsiCalendar.parseAmount(fieldExpenseStr),
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = true,
                                                        validUntilShamsi = validUntilShamsi,
                                                        projectAddress = projectAddress
                                                    )
                                                },
                                                modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("issue_certificate_button")
                                            ) { Text("تأیید و صدور گواهی") }
                                        } else if (canEditField) {
                                            Button(
                                                onClick = {
                                                    viewModel.saveFieldInspection(
                                                        caseItem = caseItem,
                                                        gpsCoords = gpsCoords,
                                                        equipTypeFilter = equipTypeFilter,
                                                        equipmentId = selectedEquipId,
                                                        specs = specsMap.filterValues { it.isNotBlank() }.toMap(),
                                                        instrumentIds = selectedInstruments.filterValues { it }.keys.toList(),
                                                        testResults = testList.value,
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = 0.0,
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = false,
                                                        validUntilShamsi = caseItem.validUntilShamsi,
                                                        projectAddress = caseItem.projectAddress
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth().testTag("save_field_inspection_button")
                                            ) { Text("ذخیره گزارش بازرسی میدانی") }
                                        }
                                    }
                                    if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                        OutlinedButton(
                                            onClick = {
                                                sealEditorInitialScope = DocumentSealScope.INSPECTION_REPORT
                                                showInvoiceLayoutEditor = true
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("open_case_report_seal_layout_button")
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تنظیم محل مهر و امضای گزارش فنی")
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

    if (showPaymentDialog && viewModel.canManageCaseFinance) {
        var amtStr by remember { mutableStateOf(caseItem.balanceDue().toLong().toString()) }
        var method by remember { mutableStateOf("واریز بانکی") }
        var ref by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("ثبت دریافت وجه") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("مبلغ دریافتی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("روش پرداخت (واریز / کارتخوان / نقد)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("شماره پیگیری") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.recordCasePayment(caseItem, ShamsiCalendar.parseAmount(amtStr), method, ref)
                    showPaymentDialog = false
                }) { Text("ثبت دریافت") }
            },
            dismissButton = { OutlinedButton(onClick = { showPaymentDialog = false }) { Text("انصراف") } }
        )
    }

    if (showDispatchDialog && viewModel.canManageCaseFinance) {
        val inspectorOptions = remember(staff, caseItem.expertId) {
            StaffSelector.inspectorsForCases(staff, preserveSelectedId = caseItem.expertId)
        }
        val currentExpertMissing = caseItem.expertId.isNotBlank() && staff.none { it.id == caseItem.expertId }
        var visitDate by remember { mutableStateOf(caseItem.visitDateShamsi.ifBlank { ShamsiCalendar.todayShamsi() }) }
        var pickedExpert by remember(inspectorOptions, caseItem.expertId) {
            mutableStateOf(
                when {
                    caseItem.expertId.isNotBlank() -> inspectorOptions.firstOrNull { it.id == caseItem.expertId }
                    else -> inspectorOptions.firstOrNull()
                }
            )
        }
        var exp by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDispatchDialog = false },
            title = { Text(if (caseItem.stage <= 2) "اعزام کارشناس" else "تغییر کارشناس مسئول") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (viewModel.canManageCaseFinance && inspectorOptions.isNotEmpty()) {
                        val fieldValue = pickedExpert?.let { "${it.name} (${it.rolesLabelFa(compact = true)})" }
                            ?: if (currentExpertMissing && caseItem.expertName.isNotBlank()) {
                                "${caseItem.expertName} (پرسنل حذف‌شده — انتخاب کارشناس جدید)"
                            } else {
                                "انتخاب کارشناس"
                            }
                        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                            OutlinedTextField(
                                value = fieldValue,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("کارشناس") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(exp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                inspectorOptions.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text("${st.name} (${st.rolesLabelFa(compact = true)})") },
                                        onClick = { pickedExpert = st; exp = false }
                                    )
                                }
                            }
                        }
                    }
                    ShamsiDateField(
                        value = visitDate,
                        label = "تاریخ بازدید (شمسی)",
                        onDateSelected = { visitDate = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.assignInspectorAndDispatch(caseItem, pickedExpert, visitDate)
                    showDispatchDialog = false
                }) { Text(if (caseItem.stage <= 2) "ثبت اعزام" else "ذخیره کارشناس") }
            },
            dismissButton = { OutlinedButton(onClick = { showDispatchDialog = false }) { Text("انصراف") } }
        )
    }

    if (sigTarget != null) {
        val isInsp = sigTarget == "inspector"
        SignaturePadDialog(
            title = if (isInsp) "امضای دیجیتال بازرس" else "امضای دیجیتال نماینده کارفرما",
            initialData = if (isInsp) inspectorSig else clientSig,
            onDismiss = { sigTarget = null },
            onSave = { serialized ->
                if (isInsp) inspectorSig = serialized else clientSig = serialized
                sigTarget = null
            }
        )
    }

    if (showQrModal && viewModel.canManageCaseFinance) {
        QrDisplayDialog(
            title = "کد رهگیری و اصالت گواهینامه",
            qrPayload = QrHelper.buildCertificateVerifyPayload(
                caseItem.trackingCode,
                caseItem.caseNo,
                workspace.effectiveExamPortalBaseUrl()
            ),
            subtitle = "کد رهگیری: ${caseItem.trackingCode}\nکارفرما: ${caseItem.clientName}\nاعتبار تا: ${caseItem.validUntilShamsi}",
            onDismiss = { showQrModal = false }
        )
    }

    voidPaymentIdx?.let { idx ->
        val targetPay = caseItem.payments.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { voidPaymentIdx = null },
            title = { Text("ابطال دریافت وجه") },
            text = {
                Text(
                    if (targetPay != null) "آیا دریافت مبلغ ${ShamsiCalendar.formatRial(targetPay.amount)} ابطال شده و سند برگشتی در دفتر روزنامه ثبت شود؟"
                    else "آیا از ابطال این دریافت مطمئن هستید؟"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.voidCasePayment(caseItem, idx)
                        voidPaymentIdx = null
                    }
                ) { Text("ابطال و ثبت سند برگشت") }
            },
            dismissButton = { TextButton(onClick = { voidPaymentIdx = null }) { Text("انصراف") } }
        )
    }

    if (showRevertInvoiceConfirm) {
        AlertDialog(
            onDismissRequest = { showRevertInvoiceConfirm = false },
            title = { Text("برگشت فاکتور به پیش‌فاکتور") },
            text = { Text("آیا فاکتور پرونده ${caseItem.caseNo} با ثبت سند حسابداری معکوس به مرحله پیش‌فاکتور بازگردد؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.revertCaseInvoiceToProforma(caseItem)
                        showRevertInvoiceConfirm = false
                    }
                ) { Text("تأیید و برگشت") }
            },
            dismissButton = { TextButton(onClick = { showRevertInvoiceConfirm = false }) { Text("انصراف") } }
        )
    }

    if (showDeleteCaseConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCaseConfirm = false },
            title = { Text("حذف پرونده") },
            text = { Text("آیا از حذف دائمی پیش‌نویس پرونده ${caseItem.caseNo} و تصاویر آن مطمئن هستید؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        showDeleteCaseConfirm = false
                        viewModel.deleteCaseSafely(caseItem, onDismiss)
                    }
                ) { Text("حذف دائمی") }
            },
            dismissButton = { TextButton(onClick = { showDeleteCaseConfirm = false }) { Text("انصراف") } }
        )
    }

    if (showEditFinancialsDialog && viewModel.canManageCaseFinance) {
        EditCaseFinancialsDialog(
            workspace = workspace,
            caseItem = caseItem,
            service = service,
            onDismiss = { showEditFinancialsDialog = false },
            onSave = { desc, items, disc, po, terms, pfUntil, invDue, finNote ->
                viewModel.updateCaseFinancials(
                    caseItem = caseItem,
                    description = desc,
                    lineItems = items,
                    discount = disc,
                    poNumber = po,
                    paymentTerms = terms,
                    pfUntilShamsi = pfUntil,
                    invoiceDueShamsi = invDue,
                    financialNote = finNote
                )
                showEditFinancialsDialog = false
            }
        )
    }

    if (showInvoiceLayoutEditor && (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance)) {
        InvoiceLayoutEditorDialog(
            workspace = workspace,
            initialScope = sealEditorInitialScope,
            isProforma = caseItem.stage == 0,
            expertDigitalSigBase64 = expertDigitalSig,
            inspectorStrokeData = inspectorSig,
            clientStrokeData = clientSig,
            isAdmin = viewModel.isAdmin,
            onDismiss = { showInvoiceLayoutEditor = false },
            onSaveLayout = { json ->
                viewModel.saveWorkspaceInvoiceLayout(json)
                showInvoiceLayoutEditor = false
            },
            onSaveSeals = { stampB64, dirSigB64, techName, techSigB64 ->
                viewModel.saveWorkspaceCertificateSeals(stampB64, dirSigB64, techName, techSigB64)
            }
        )
    }
    if (showLinkContractDialog && viewModel.canManageCaseFinance) {
        var pickedId by remember(caseItem.contractId, contracts) {
            mutableStateOf(caseItem.contractId.ifBlank { contracts.firstOrNull()?.id.orEmpty() })
        }
        var expCnt by remember { mutableStateOf(false) }
        val pickedContract = contracts.firstOrNull { it.id == pickedId }
        AlertDialog(
            onDismissRequest = { showLinkContractDialog = false },
            title = { Text("اتصال پرونده به پیمان", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "پیمان مورد نظر را برای اتصال به پرونده ${caseItem.caseNo} انتخاب کنید. هزینه‌ها و گزارش مالی این پرونده در محاسبه سود و زیان پیمان منظور خواهد شد.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    ExposedDropdownMenuBox(expanded = expCnt, onExpandedChange = { expCnt = it }) {
                        val txt = pickedContract?.let {
                            val st = if (it.setadTenderNo.isNotBlank()) " • ستاد ${it.setadTenderNo}" else ""
                            "${it.contractCode}$st — ${it.title}"
                        } ?: "انتخاب پیمان"
                        OutlinedTextField(
                            value = txt,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("پیمان") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expCnt) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expCnt, onDismissRequest = { expCnt = false }) {
                            contracts.forEach { c ->
                                val st = if (c.setadTenderNo.isNotBlank()) " (ستاد ${c.setadTenderNo})" else ""
                                DropdownMenuItem(
                                    text = { Text("${c.contractCode} — ${c.title}$st") },
                                    onClick = { pickedId = c.id; expCnt = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = pickedContract != null,
                    onClick = {
                        viewModel.linkCaseToContract(caseItem, pickedContract)
                        showLinkContractDialog = false
                    }
                ) { Text("ثبت اتصال") }
            },
            dismissButton = { OutlinedButton(onClick = { showLinkContractDialog = false }) { Text("انصراف") } }
        )
    }

    if (showConvertToContractDialog && viewModel.canManageCaseFinance) {
        var setadNo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showConvertToContractDialog = false },
            title = { Text("تبدیل پرونده به پیمان (سامانه ستاد)", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "یک پیمان جدید با کارفرما، نشانی و ردیف‌های BOQ این پرونده ایجاد و به‌طور خودکار به پرونده ${caseItem.caseNo} متصل می‌شود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = setadNo,
                        onValueChange = { setadNo = it },
                        label = { Text("شماره مناقصه / نیاز سامانه ستاد (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("convert_case_setad_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createContractFromCase(caseItem, setadNo) { newCid ->
                            if (viewModel.canAccessContracting) {
                                onNavigateToContract(newCid)
                            }
                        }
                        showConvertToContractDialog = false
                    },
                    modifier = Modifier.testTag("confirm_convert_case_contract_button")
                ) { Text("ایجاد و اتصال پیمان") }
            },
            dismissButton = { OutlinedButton(onClick = { showConvertToContractDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun EditCaseFinancialsDialog(
    workspace: Workspace,
    caseItem: InspectionCase,
    service: ServiceTemplate?,
    onDismiss: () -> Unit,
    onSave: (String, List<LineItem>, Double, String, String, String, String, String) -> Unit
) {
    var description by remember(caseItem.id) { mutableStateOf(caseItem.description) }
    var draftItems by remember(caseItem.id) {
        mutableStateOf(
            if (caseItem.lineItems.isNotEmpty()) {
                caseItem.lineItems.map { DraftLineItem.fromLineItem(it) }
            } else {
                listOf(
                    DraftLineItem(
                        key = DraftLineItem.nextKey(),
                        description = caseItem.serviceName,
                        qtyText = "1",
                        unit = "دستگاه",
                        unitPriceText = caseItem.subTotal.toLong().toString(),
                        vatApplicable = caseItem.vatAmount > 0.0
                    )
                )
            }
        )
    }
    var discountStr by remember(caseItem.id) { mutableStateOf(caseItem.discount.toLong().toString()) }
    var poNumber by remember(caseItem.id) { mutableStateOf(caseItem.poNumber) }
    var pfUntilShamsi by remember(caseItem.id) { mutableStateOf(caseItem.pfUntilShamsi) }
    var invoiceDueShamsi by remember(caseItem.id) { mutableStateOf(caseItem.invoiceDueShamsi) }
    var paymentTerms by remember(caseItem.id) { mutableStateOf(caseItem.paymentTerms) }
    var financialNote by remember(caseItem.id) { mutableStateOf(caseItem.financialNote) }

    val presets = remember(service) {
        service?.subItems.orEmpty().map { sub ->
            QuickLinePreset(
                label = "+ ${sub.name}",
                lineItem = LineItem(
                    description = sub.name,
                    qty = 1.0,
                    unit = if (service?.category == "TRAINING") "نفر" else "دستگاه",
                    unitPrice = sub.price,
                    vatApplicable = true
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش اقلام و جزئیات پیش‌فاکتور ${caseItem.caseNo}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح پروژه / محل بازرسی") },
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
                enabled = draftItems.isNotEmpty(),
                onClick = {
                    onSave(
                        description,
                        draftItems.map { it.toLineItem() },
                        ShamsiCalendar.parseAmount(discountStr).coerceAtLeast(0.0),
                        poNumber,
                        paymentTerms,
                        pfUntilShamsi,
                        invoiceDueShamsi,
                        financialNote
                    )
                }
            ) { Text("ذخیره تغییرات") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

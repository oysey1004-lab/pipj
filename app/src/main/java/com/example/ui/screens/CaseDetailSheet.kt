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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewSidebar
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.LineItem
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.TestResultItem
import com.example.model.Workspace
import com.example.model.hasActiveCaseInvoiceJournal
import com.example.ui.components.DraftLineItem
import com.example.ui.components.FullScreenModalDialog
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.InvoiceLineItemsEditor
import com.example.ui.components.InvoiceLineItemsPreviewList
import com.example.ui.components.QrDisplayDialog
import com.example.ui.components.QuickLinePreset
import com.example.ui.components.ReportSidebarLogosDialog
import com.example.ui.components.ResultChip
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.StageBadge
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.DigitalSealHelper
import com.example.util.PdfGenerator
import com.example.util.QrHelper
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.example.viewmodel.MainAppViewModel
import com.example.viewmodel.UiState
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
    val projectPlans by remember(caseItem.id) { viewModel.observeCaseProjectPlans(caseItem.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val workspaceLicensesState by viewModel.inspectionLicensesState.collectAsStateWithLifecycle()
    val workspaceLicenses = (workspaceLicensesState as? UiState.Success)?.data.orEmpty()
    val journalsState by viewModel.journalsState.collectAsStateWithLifecycle()
    val allJournals = (journalsState as? UiState.Success)?.data.orEmpty()
    val isMissingInvoiceJournal = remember(caseItem, allJournals) {
        caseItem.stage >= 1 && caseItem.totalAmount() > 0.0 && !hasActiveCaseInvoiceJournal(allJournals, caseItem)
    }

    // Mutable field execution state
    var equipTypeFilter by remember(caseItem.id) {
        mutableStateOf(
            if (caseItem.serviceCode == "elevator") {
                DefaultTemplates.resolveElevatorFilterForSpecs(
                    caseItem.equipTypeFilter,
                    caseItem.specs["equipmentType"].orEmpty(),
                    caseItem.specs["inspectionKind"].orEmpty()
                )
            } else {
                caseItem.equipTypeFilter
            }
        )
    }
    var showAllFiltered by remember { mutableStateOf(false) }
    var gpsCoords by remember(caseItem.id) { mutableStateOf(caseItem.gpsCoords) }
    var selectedEquipId by remember(caseItem.id) { mutableStateOf(caseItem.equipmentId) }
    val specsMap = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.specs) } }
    val selectedInstruments = remember(caseItem.id) { mutableStateMapOf<String, Boolean>().apply { caseItem.instrumentIds.forEach { put(it, true) } } }
    val testList = remember(caseItem.id) {
        mutableStateListOf<TestResultItem>()
    }
    LaunchedEffect(caseItem.id, service?.tests) {
        val currentSnapshot = testList.toList()
        val sourceList = if (currentSnapshot.isNotEmpty()) currentSnapshot else caseItem.testResults
        val stdTests = service?.tests.orEmpty()
        val merged = InspectionReportFilter.mergeTemplateTestsPreservingDuplicates(sourceList, stdTests)
        testList.clear()
        testList.addAll(merged)
    }
    var selectedIdentifierFilter by remember(caseItem.id) { mutableStateOf("") }
    var showAddEquipmentTestsDialog by remember { mutableStateOf(false) }
    val checkAnswers = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.checklistAnswers) } }
    val checkNotes = remember(caseItem.id) { mutableStateMapOf<String, String>().apply { putAll(caseItem.checklistNotes) } }
    var inspectorNote by remember(caseItem.id) { mutableStateOf(caseItem.inspectorNote) }
    var projectAddress by remember(caseItem.id, caseItem.projectAddress) { mutableStateOf(caseItem.projectAddress) }
    var hoursWorkedStr by remember(caseItem.id) { mutableStateOf(if (caseItem.hoursWorked > 0) caseItem.hoursWorked.toString() else "4") }
    var fieldExpenseStr by remember(caseItem.id, caseItem.fieldExpenseAmount) { mutableStateOf(if (caseItem.fieldExpenseAmount > 0) caseItem.fieldExpenseAmount.toLong().toString() else "0") }
    var inspectorSig by remember(caseItem.id) { mutableStateOf(caseItem.inspectorSignature) }
    var clientSig by remember(caseItem.id) { mutableStateOf(caseItem.clientSignature) }
    var projectPlanBase64 by remember(caseItem.id, caseItem.projectPlanImageBase64) { mutableStateOf(caseItem.projectPlanImageBase64) }
    var projectPlanTitle by remember(caseItem.id, caseItem.projectPlanTitle) { mutableStateOf(caseItem.projectPlanTitle) }
    var includeProjectPlanInReport by remember(caseItem.id, caseItem.includeProjectPlanInReport) { mutableStateOf(caseItem.includeProjectPlanInReport) }
    var includeCompanyLicenseInReport by remember(caseItem.id, caseItem.includeCompanyLicenseInReport) { mutableStateOf(caseItem.includeCompanyLicenseInReport) }
    var isProcessingPlan by remember { mutableStateOf(false) }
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
    var showReportLogosDialog by remember { mutableStateOf(false) }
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
    var showAddCaseExpenseDialog by remember { mutableStateOf(false) }
    var deleteCaseExpenseIdx by remember { mutableStateOf<Int?>(null) }
    var showEditCommissionDialog by remember { mutableStateOf(false) }
    var showMoadianEditor by remember { mutableStateOf(false) }
    val expertDigitalSig = remember(staff, caseItem.expertId, caseItem.expertUid) {
        staff.firstOrNull {
            (caseItem.expertId.isNotBlank() && it.id == caseItem.expertId) ||
                (caseItem.expertUid.isNotBlank() && it.uid == caseItem.expertUid)
        }?.signatureImageBase64.orEmpty()
    }

    fun buildLiveDraftCase(): InspectionCase {
        val snapshotTests = if (testList.isNotEmpty()) testList.toList() else caseItem.testResults
        val snapshotChecks = checkAnswers.entries
            .mapNotNull { (k, v) ->
                val norm = InspectionReportFilter.normalizeChecklistAnswer(v)
                if (norm.isBlank()) null else k to norm
            }
            .toMap()
        val hasTestFail = snapshotTests.any { it.evaluate() == "مردود" }
        val hasCheckFail = snapshotChecks.values.any { it == "نامنطبق" }
        val liveOverall = if (hasTestFail || hasCheckFail) {
            "عدم انطباق / نیازمند اصلاح"
        } else if (snapshotTests.any { it.hasEnteredValue() } || snapshotChecks.isNotEmpty()) {
            "تأیید و منطبق با استاندارد"
        } else {
            caseItem.overallResult
        }
        return caseItem.copy(
            gpsCoords = gpsCoords,
            equipTypeFilter = equipTypeFilter,
            equipmentId = selectedEquipId,
            specs = specsMap.filterValues { it.isNotBlank() }.toMap(),
            instrumentIds = selectedInstruments.filterValues { it }.keys.toList(),
            testResults = snapshotTests,
            checklistAnswers = snapshotChecks,
            checklistNotes = checkNotes.toMap(),
            inspectorNote = inspectorNote,
            projectAddress = projectAddress.trim(),
            validUntilShamsi = validUntilShamsi.trim().ifBlank { caseItem.validUntilShamsi },
            inspectorSignature = inspectorSig,
            clientSignature = clientSig,
            projectPlanImageBase64 = projectPlanBase64,
            projectPlanTitle = projectPlanTitle.trim(),
            includeProjectPlanInReport = includeProjectPlanInReport,
            includeCompanyLicenseInReport = includeCompanyLicenseInReport,
            overallResult = liveOverall
        )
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

    val projectPlanPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            isProcessingPlan = true
            viewModel.addCaseProjectPlansFromUris(context, caseItem.id, uris) { okCount, totalCount ->
                isProcessingPlan = false
                if (okCount > 0) {
                    Toast.makeText(
                        context,
                        "${ShamsiCalendar.toPersianDigits(okCount.toString())} نقشه به پرونده اضافه شد.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (totalCount > 0) {
                    Toast.makeText(context, "خطا در پردازش تصاویر نقشه پروژه", Toast.LENGTH_SHORT).show()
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
                                        } else if (isMissingInvoiceJournal && viewModel.canAccessAccounting) {
                                            Button(
                                                onClick = { viewModel.repairMissingCaseInvoiceJournals(listOf(caseItem)) },
                                                colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary),
                                                modifier = Modifier.weight(1f).widthIn(min = 155.dp).testTag("post_missing_invoice_journal_button")
                                            ) {
                                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("ثبت سند فاکتور جامانده")
                                            }
                                        }
                                        if (caseItem.stage <= 2 || viewModel.canManageCaseFinance) {
                                            OutlinedButton(
                                                onClick = { showDispatchDialog = true },
                                                modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("dispatch_or_change_expert_button")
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
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "کارمزد کارشناس (${caseItem.expertName.ifBlank { "تعیین‌نشده" }})",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        ShamsiCalendar.formatRial(caseItem.commissionAmount),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AmberSecondary
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = { showEditCommissionDialog = true },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("edit_case_commission_button")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ویرایش کارمزد")
                                                }
                                            }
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

                            item {
                                val totalCaseExpenses = caseItem.effectiveFieldExpenses()
                                val netCaseProfit = caseItem.netAmount - caseItem.commissionAmount - totalCaseExpenses
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.AttachMoney, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Text(
                                                    ShamsiCalendar.toPersianDigits("هزینه‌های اجرایی پروژه (${caseItem.caseExpenses.size} مورد)"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { showAddCaseExpenseDialog = true },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("add_case_expense_button")
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("افزودن هزینه")
                                            }
                                        }
                                        if (caseItem.caseExpenses.isNotEmpty()) {
                                            caseItem.caseExpenses.forEachIndexed { idx, expItem ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(expItem.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits(expItem.dateShamsi.ifBlank { "-" }),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            ShamsiCalendar.formatRial(expItem.amount),
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        IconButton(
                                                            onClick = { deleteCaseExpenseIdx = idx },
                                                            modifier = Modifier.testTag("delete_case_expense_$idx")
                                                        ) {
                                                            Icon(Icons.Default.Delete, contentDescription = "حذف هزینه", tint = FailCrimson)
                                                        }
                                                    }
                                                }
                                                if (idx < caseItem.caseExpenses.lastIndex) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                                }
                                            }
                                        } else if (caseItem.fieldExpenseAmount > 0.0) {
                                            Text(
                                                "هزینه میدانی ثبت‌شده فعلی: ${ShamsiCalendar.formatRial(caseItem.fieldExpenseAmount)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                "هنوز هزینه‌ای برای این پروژه ثبت نشده است. از دکمه «افزودن هزینه» برای ثبت هزینه‌های ایاب و ذهاب، ابزار مصرفی یا سایر هزینه‌ها استفاده کنید.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        HorizontalDivider()
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("جمع هزینه‌های پروژه:", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                ShamsiCalendar.formatRial(totalCaseExpenses),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("سود خالص پرونده (پس از کارمزد و هزینه):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                ShamsiCalendar.formatRial(netCaseProfit),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (netCaseProfit >= 0) PassEmerald else FailCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("اسناد PDF و کد اصالت QR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                                                        useDigitalStamp = true,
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
                                                        useDigitalStamp = true,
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
                                                val draftCase = buildLiveDraftCase()
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportInspectionReportPdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        caseItem = draftCase,
                                                        service = service,
                                                        client = client,
                                                        equipment = equipment,
                                                        photos = photos,
                                                        useDigitalStamp = true,
                                                        inspectorSigBase64 = expertDigitalSig,
                                                        projectPlans = projectPlans,
                                                        workspaceLicenses = workspaceLicenses
                                                    )
                                                    viewModel.archiveCaseReportNow(draftCase)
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
                                        if ((caseItem.trackingCode.isNotBlank() || caseItem.stage >= 4) && viewModel.canManageCaseFinance) {
                                            OutlinedButton(
                                                onClick = { viewModel.publishSingleCaseCertificateOnline(caseItem) },
                                                modifier = Modifier.testTag("sync_case_cert_online_button")
                                            ) {
                                                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ثبت استعلام آنلاین")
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
                                        OutlinedButton(
                                            onClick = { showReportLogosDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("open_case_report_logos_button")
                                        ) {
                                            Icon(Icons.Default.ViewSidebar, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("لوگوهای کادر سمت راست گواهینامه (${workspace.normalizedReportSidebarLogos().size})")
                                        }
                                        OutlinedButton(
                                            onClick = { showMoadianEditor = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("open_case_moadian_editor_button")
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("اطلاعات سامانه مؤدیان" + if (caseItem.moadianTaxId.isNotBlank()) " (${caseItem.moadianTaxId.take(10)}...)" else "")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Field Inspection Execution
                    val canEditField = viewModel.canEditCaseFieldInspection
                    val filterOpts = remember(caseItem.serviceCode) {
                        DefaultTemplates.filterOptionsForService(caseItem.serviceCode)
                    }
                    val stdLabels = remember(service?.tests) {
                        service?.tests.orEmpty().map { InspectionReportFilter.normalizeLabelKey(it.label) }.toSet()
                    }
                    val missingStandardTests by remember(service?.tests) {
                        derivedStateOf {
                            val existingKeys = testList.map { InspectionReportFilter.normalizeLabelKey(it.label) }.toSet()
                            service?.tests.orEmpty()
                                .distinctBy { InspectionReportFilter.normalizeLabelKey(it.label) }
                                .filter { st -> InspectionReportFilter.normalizeLabelKey(st.label) !in existingKeys }
                        }
                    }
                    val usageFilteredTests by remember(equipTypeFilter, showAllFiltered) {
                        derivedStateOf {
                            testList.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
                                InspectionReportFilter.matchesUsageFilter(t.equipTypeFilter, equipTypeFilter, showAllFiltered)
                            }
                        }
                    }
                    val hiddenEnteredTests by remember(equipTypeFilter, showAllFiltered) {
                        derivedStateOf {
                            if (showAllFiltered || equipTypeFilter.isBlank()) {
                                emptyList()
                            } else {
                                testList.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
                                    !InspectionReportFilter.matchesUsageFilter(t.equipTypeFilter, equipTypeFilter, false) &&
                                        t.hasEnteredValue()
                                }
                            }
                        }
                    }
                    val distinctIdentifiers by remember(usageFilteredTests) {
                        derivedStateOf {
                            InspectionReportFilter.distinctEvaluatedIdentifiers(usageFilteredTests.map { it.second })
                        }
                    }
                    val effectiveIdFilterKey by remember(distinctIdentifiers, selectedIdentifierFilter) {
                        derivedStateOf {
                            val targetKey = InspectionReportFilter.normalizeIdentifierKey(selectedIdentifierFilter)
                            if (targetKey.isNotBlank() && distinctIdentifiers.any { InspectionReportFilter.normalizeIdentifierKey(it) == targetKey }) {
                                targetKey
                            } else {
                                ""
                            }
                        }
                    }
                    val visibleTests by remember(usageFilteredTests, effectiveIdFilterKey) {
                        derivedStateOf {
                            if (effectiveIdFilterKey.isBlank()) {
                                usageFilteredTests
                            } else {
                                usageFilteredTests.filter { (_, t) ->
                                    InspectionReportFilter.normalizeIdentifierKey(t.identifier) == effectiveIdFilterKey
                                }
                            }
                        }
                    }
                    val visibleSections = remember(service?.sections, equipTypeFilter, showAllFiltered) {
                        service?.sections.orEmpty().filter { sec ->
                            InspectionReportFilter.matchesUsageFilter(sec.equipTypeFilter, equipTypeFilter, showAllFiltered)
                        }
                    }
                    val labelCounts by remember {
                        derivedStateOf {
                            testList.groupingBy { InspectionReportFilter.normalizeLabelKey(it.label) }.eachCount()
                        }
                    }
                    val totalInspectItems by remember(usageFilteredTests, visibleSections) {
                        derivedStateOf { usageFilteredTests.size + visibleSections.sumOf { it.items.size } }
                    }
                    val completedCount by remember(usageFilteredTests, visibleSections) {
                        derivedStateOf {
                            val completedTests = usageFilteredTests.count { (_, t) -> t.hasEnteredValue() }
                            val completedChecks = visibleSections.sumOf { sec ->
                                sec.items.count { ci -> !checkAnswers[ci.code].isNullOrBlank() }
                            }
                            completedTests + completedChecks
                        }
                    }
                    val progressRatio = if (totalInspectItems > 0) completedCount.toFloat() / totalInspectItems.toFloat() else 1f
                    val previousEquipCase = remember(selectedEquipId, allCases, caseItem.id) {
                        if (selectedEquipId.isBlank()) null
                        else allCases
                            .filter { it.equipmentId == selectedEquipId && it.id != caseItem.id }
                            .sortedByDescending { it.dateShamsi }
                            .firstOrNull()
                    }
                    val prevTestsLookup = remember(previousEquipCase) {
                        previousEquipCase?.testResults.orEmpty().filter { it.hasEnteredValue() }
                    }
                    val prevByLabelAndId = remember(prevTestsLookup) {
                        prevTestsLookup.associateBy {
                            InspectionReportFilter.canonicalLabelKey(it.label) to
                                InspectionReportFilter.normalizeIdentifierKey(it.identifier)
                        }
                    }
                    val prevByLabelOnly = remember(prevTestsLookup) {
                        prevTestsLookup.associateBy { InspectionReportFilter.canonicalLabelKey(it.label) }
                    }
                    val photoCountByKey = remember(photos) {
                        photos.groupingBy { it.itemKey }.eachCount()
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
                                        val comparable = testList.mapNotNull { cur ->
                                            val curLabel = InspectionReportFilter.canonicalLabelKey(cur.label)
                                            val curIdKey = InspectionReportFilter.normalizeIdentifierKey(cur.identifier)
                                            val prev = if (curIdKey.isNotBlank()) {
                                                prevByLabelAndId[curLabel to curIdKey] ?: prevByLabelOnly[curLabel]
                                            } else {
                                                prevByLabelOnly[curLabel]
                                            }
                                            if (prev != null) cur to prev else null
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
                                                ShamsiCalendar.toPersianDigits("• ${cur.displayTitle()}: قبلی $prevValStr$deltaStr"),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // GPS, Equipment Tag, Filter, & Calibrated Instruments
                        item {
                            val clientAssets = remember(equipment, caseItem.clientId) {
                                equipment.filter {
                                    it.kindEnum() == EquipmentKind.CLIENT_ASSET &&
                                        (it.clientId.isBlank() || it.clientId == caseItem.clientId)
                                }
                            }
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("اطلاعات میدانی، تجهیز و فیلتر هوشمند", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

                                    if (clientAssets.isNotEmpty()) {
                                        var eqExpanded by remember { mutableStateOf(false) }
                                        val pickedEq = clientAssets.firstOrNull { it.id == selectedEquipId }
                                        ExposedDropdownMenuBox(
                                            expanded = eqExpanded && canEditField,
                                            onExpandedChange = { if (canEditField) eqExpanded = it }
                                        ) {
                                            OutlinedTextField(
                                                value = pickedEq?.let { "${it.name} (${it.qrCode})" } ?: "— انتخاب تجهیز ثبت‌شده (اختیاری) —",
                                                onValueChange = {},
                                                readOnly = true,
                                                enabled = canEditField,
                                                label = { Text("تجهیز / دارایی اصلی کارفرما") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(eqExpanded && canEditField) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                    .testTag("case_client_equipment_selector")
                                            )
                                            ExposedDropdownMenu(
                                                expanded = eqExpanded && canEditField,
                                                onDismissRequest = { eqExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("— بدون تجهیز متصل —") },
                                                    onClick = { selectedEquipId = ""; eqExpanded = false }
                                                )
                                                clientAssets.forEach { eq ->
                                                    DropdownMenuItem(
                                                        text = { Text("${eq.name} • ${eq.qrCode}") },
                                                        onClick = { selectedEquipId = eq.id; eqExpanded = false }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = specsMap["equipmentTag"].orEmpty(),
                                        onValueChange = { v ->
                                            if (!canEditField) return@OutlinedTextField
                                            if (v.isBlank()) specsMap.remove("equipmentTag") else specsMap["equipmentTag"] = v
                                        },
                                        enabled = canEditField,
                                        label = { Text("شناسه / کد پلاک تجهیز یا سامانه اصلی (درج در گزارش)") },
                                        placeholder = { Text("مثلاً: POST-01، تابلو اصلی کارگاه ۲ یا جرثقیل C-04") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("case_primary_equipment_tag_input")
                                    )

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
                                                    DropdownMenuItem(
                                                        text = { Text(v) },
                                                        onClick = {
                                                            equipTypeFilter = k
                                                            if (caseItem.serviceCode == "elevator" && k.isNotBlank()) {
                                                                val synced = DefaultTemplates.syncElevatorSpecsForFilter(k, specsMap.toMap())
                                                                synced.forEach { (sk, sv) -> if (sv.isNotBlank()) specsMap[sk] = sv }
                                                            }
                                                            exp = false
                                                        }
                                                    )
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
                                                        "دامنه فعال ($activeLbl): ${usageFilteredTests.size} آزمون • $activeCheckTotal بند چک‌لیست در ${visibleSections.size} بخش"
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
                                                val onElevatorSpecUpdated: (String) -> Unit = { changedKey ->
                                                    if (caseItem.serviceCode == "elevator" && (changedKey == "equipmentType" || changedKey == "inspectionKind")) {
                                                        val resolvedFilter = DefaultTemplates.resolveElevatorFilterForSpecs(
                                                            equipTypeFilter,
                                                            specsMap["equipmentType"].orEmpty(),
                                                            specsMap["inspectionKind"].orEmpty()
                                                        )
                                                        if (resolvedFilter != equipTypeFilter) {
                                                            equipTypeFilter = resolvedFilter
                                                        }
                                                        val stdPreset = DefaultTemplates.standardPresetForElevatorFilter(resolvedFilter)
                                                        if (stdPreset.isNotBlank() && DefaultTemplates.isAutoElevatorStandardPreset(specsMap["appliedStandard"].orEmpty())) {
                                                            specsMap["appliedStandard"] = stdPreset
                                                        }
                                                    }
                                                }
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
                                                                                onElevatorSpecUpdated(sf.key)
                                                                                selExpanded = false
                                                                            }
                                                                        )
                                                                    }
                                                                    sf.options.forEach { opt ->
                                                                        DropdownMenuItem(
                                                                            text = { Text(opt) },
                                                                            onClick = {
                                                                                specsMap[sf.key] = opt
                                                                                onElevatorSpecUpdated(sf.key)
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
                                                                    onValueChange = {
                                                                        if (canEditField) {
                                                                            specsMap[sf.key] = it
                                                                            onElevatorSpecUpdated(sf.key)
                                                                        }
                                                                    },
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
                                                                                onElevatorSpecUpdated(sf.key)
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

                        // Dynamic Filtered Tests + Multi-Equipment Controls
                        if (hiddenEnteredTests.isNotEmpty()) {
                            item {
                                val hiddenFails = hiddenEnteredTests.count { (_, t) -> t.evaluate() == "مردود" }
                                Surface(
                                    color = (if (hiddenFails > 0) FailCrimson else AmberSecondary).copy(alpha = 0.14f),
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, (if (hiddenFails > 0) FailCrimson else AmberSecondary).copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits(
                                                "توجه: ${hiddenEnteredTests.size} آزمون دارای مقدار در فیلتر/بخش‌های دیگر ثبت شده است" +
                                                    if (hiddenFails > 0) " ($hiddenFails مورد مردود)" else ""
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (hiddenFails > 0) FailCrimson else AmberSecondary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { showAllFiltered = true },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("نمایش همه بخش‌ها") }
                                            if (canEditField) {
                                                OutlinedButton(
                                                    onClick = {
                                                        hiddenEnteredTests.forEach { (idx, t) ->
                                                            if (idx in testList.indices) {
                                                                testList[idx] = t.copy(measured = "", manualResult = "")
                                                            }
                                                        }
                                                    },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("پاک کردن موارد خارج از فیلتر") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                                        testList.addAll(appended)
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
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                ShamsiCalendar.toPersianDigits(
                                                    "نتایج اندازه‌گیری و آزمون‌ها (${visibleTests.size} مورد)"
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (distinctIdentifiers.isNotEmpty()) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "${distinctIdentifiers.size} شناسه تجهیز ثبت‌شده — برای افزودن تابلو/RCD/چاه ارت بیشتر از «افزودن مجدد» استفاده کنید."
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (canEditField) {
                                            OutlinedButton(
                                                onClick = { showAddEquipmentTestsDialog = true },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("open_add_equipment_tests_dialog_button")
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = "افزودن تجهیز یا تکرار آزمون",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("افزودن مجدد / تجهیز")
                                            }
                                        }
                                    }
                                    if (distinctIdentifiers.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item {
                                                FilterChip(
                                                    selected = effectiveIdFilterKey.isBlank(),
                                                    onClick = { selectedIdentifierFilter = "" },
                                                    label = {
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits(
                                                                "همه موارد (${usageFilteredTests.size})"
                                                            )
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("identifier_filter_chip_all")
                                                )
                                            }
                                            items(distinctIdentifiers, key = { InspectionReportFilter.normalizeIdentifierKey(it) }) { idLabel ->
                                                val idKey = InspectionReportFilter.normalizeIdentifierKey(idLabel)
                                                val idCount = usageFilteredTests.count { (_, t) ->
                                                    InspectionReportFilter.normalizeIdentifierKey(t.identifier) == idKey
                                                }
                                                FilterChip(
                                                    selected = effectiveIdFilterKey == idKey,
                                                    onClick = {
                                                        selectedIdentifierFilter = if (effectiveIdFilterKey == idKey) "" else idLabel
                                                    },
                                                    label = {
                                                        Text(ShamsiCalendar.toPersianDigits("$idLabel ($idCount)"))
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (visibleTests.isNotEmpty()) {
                            items(visibleTests, key = { "test_row_${it.first}_${it.second.label}" }) { (origIdx, test) ->
                                val curLabel = InspectionReportFilter.canonicalLabelKey(test.label)
                                val curIdKey = InspectionReportFilter.normalizeIdentifierKey(test.identifier)
                                val prevReading = if (prevTestsLookup.isEmpty()) null else if (curIdKey.isNotBlank()) {
                                    prevByLabelAndId[curLabel to curIdKey] ?: prevByLabelOnly[curLabel]
                                } else {
                                    prevByLabelOnly[curLabel]
                                }
                                val canRemoveRow = canEditField &&
                                    ((labelCounts[InspectionReportFilter.normalizeLabelKey(test.label)] ?: 0) > 1 ||
                                        InspectionReportFilter.normalizeLabelKey(test.label) !in stdLabels)
                                TestResultRowCard(
                                    origIdx = origIdx,
                                    test = test,
                                    prevReading = prevReading,
                                    previousDateShamsi = previousEquipCase?.dateShamsi.orEmpty(),
                                    canEditField = canEditField,
                                    canRemoveRow = canRemoveRow,
                                    onUpdate = { updated ->
                                        if (origIdx in testList.indices) testList[origIdx] = updated
                                    },
                                    onDuplicate = {
                                        if (testList.size >= 200) {
                                            Toast.makeText(context, "حداکثر ۲۰۰ ردیف آزمون در هر پرونده مجاز است.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val updatedList = InspectionReportFilter.duplicateTestResultWithNextIdentifier(testList.toList(), origIdx)
                                            testList.clear()
                                            testList.addAll(updatedList)
                                            selectedIdentifierFilter = ""
                                        }
                                    },
                                    onRemove = {
                                        if (origIdx in testList.indices) {
                                            testList.removeAt(origIdx)
                                        }
                                    }
                                )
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
                                val ans = InspectionReportFilter.normalizeChecklistAnswer(checkAnswers[itemDef.code].orEmpty())
                                val noteText = checkNotes[itemDef.code].orEmpty()
                                val itemPhotoCount = photoCountByKey[itemDef.code] ?: 0
                                ChecklistItemRowCard(
                                    itemDef = itemDef,
                                    ans = ans,
                                    noteText = noteText,
                                    itemPhotoCount = itemPhotoCount,
                                    canEditField = canEditField,
                                    onAnswerToggle = { opt ->
                                        if (ans == opt) {
                                            checkAnswers.remove(itemDef.code)
                                        } else {
                                            checkAnswers[itemDef.code] = opt
                                        }
                                    },
                                    onNoteChange = { checkNotes[itemDef.code] = it },
                                    onTakePhoto = {
                                        requestCameraCapture(itemDef.code, "بند ${itemDef.code}: ${itemDef.text.take(36)}")
                                    }
                                )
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
                                                val bmp = WatermarkedPhotoHelper.rememberDecodedBase64Bitmap(ph.thumbnailBase64)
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

                        // Project Maps / Plans Attachment & Company Licenses Appendix Controls
                        item {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val totalPlanCount = projectPlans.size + if (projectPlanBase64.isNotBlank()) 1 else 0
                                    Text(
                                        "نقشه‌های پروژه (${ShamsiCalendar.toPersianDigits(totalPlanCount.toString())} مورد) و پیوست مجوزهای شرکت",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isProcessingPlan) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        Text("در حال پردازش و فشرده‌سازی نقشه‌های پروژه...", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (projectPlanBase64.isBlank() && projectPlans.isEmpty()) {
                                        Text(
                                            "هنوز نقشه پروژه یا پلان سایت برای این پرونده الصاق نشده است. می‌توانید یک یا چند نقشه را هم‌زمان انتخاب کنید.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (projectPlanBase64.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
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
                                                        "نقشه ثبت‌شده قبلی (پرونده)",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (canEditField) {
                                                        TextButton(
                                                            onClick = { projectPlanBase64 = "" },
                                                            modifier = Modifier.testTag("case_remove_project_plan_button")
                                                        ) {
                                                            Text("حذف نقشه", color = FailCrimson)
                                                        }
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = projectPlanTitle,
                                                    onValueChange = { if (canEditField) projectPlanTitle = it },
                                                    enabled = canEditField,
                                                    label = { Text("عنوان نقشه / پلان موقعیت") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth().testTag("case_project_plan_title_input")
                                                )
                                                val planBmp = remember(projectPlanBase64) {
                                                    WatermarkedPhotoHelper.decodeBase64Bitmap(projectPlanBase64, useCache = false)
                                                        ?: DigitalSealHelper.decodeSealBitmap(projectPlanBase64)
                                                }
                                                if (planBmp != null) {
                                                    Surface(
                                                        color = Color.White,
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Image(
                                                            bitmap = planBmp.asImageBitmap(),
                                                            contentDescription = projectPlanTitle.ifBlank { "نقشه پروژه" },
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.fillMaxWidth().height(150.dp).padding(6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    projectPlans.forEachIndexed { idx, planItem ->
                                        var editTitle by remember(planItem.id, planItem.title) { mutableStateOf(planItem.title) }
                                        val planBmp = remember(planItem.id, planItem.imageBase64) {
                                            WatermarkedPhotoHelper.decodeBase64Bitmap(planItem.imageBase64, useCache = false)
                                                ?: DigitalSealHelper.decodeSealBitmap(planItem.imageBase64)
                                        }
                                        val isDirty = editTitle.trim() != planItem.title
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth().testTag("case_project_plan_card_${planItem.id}")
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
                                                        "نقشه ${ShamsiCalendar.toPersianDigits((idx + 1).toString())}: ${planItem.title.ifBlank { "نقشه / پلان پروژه" }}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Switch(
                                                        checked = planItem.includeInReport,
                                                        onCheckedChange = { checked ->
                                                            if (canEditField) {
                                                                viewModel.updateCaseProjectPlan(
                                                                    caseId = caseItem.id,
                                                                    planId = planItem.id,
                                                                    title = editTitle.trim().ifBlank { "نقشه پروژه" },
                                                                    includeInReport = checked
                                                                )
                                                            }
                                                        },
                                                        enabled = canEditField,
                                                        modifier = Modifier.testTag("case_toggle_project_plan_item_${planItem.id}")
                                                    )
                                                    if (canEditField) {
                                                        IconButton(
                                                            onClick = { viewModel.deleteCaseProjectPlan(caseItem.id, planItem.id) },
                                                            modifier = Modifier.testTag("case_delete_project_plan_item_${planItem.id}")
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Delete,
                                                                contentDescription = "حذف نقشه پروژه",
                                                                tint = FailCrimson,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (planBmp != null) {
                                                    Surface(
                                                        color = Color.White,
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Image(
                                                            bitmap = planBmp.asImageBitmap(),
                                                            contentDescription = planItem.title.ifBlank { "نقشه پروژه" },
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.fillMaxWidth().height(150.dp).padding(6.dp)
                                                        )
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = editTitle,
                                                    onValueChange = { if (canEditField) editTitle = it },
                                                    enabled = canEditField,
                                                    label = { Text("عنوان نقشه / پلان موقعیت") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                if (isDirty && canEditField) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            viewModel.updateCaseProjectPlan(
                                                                caseId = caseItem.id,
                                                                planId = planItem.id,
                                                                title = editTitle.trim().ifBlank { "نقشه پروژه" },
                                                                includeInReport = planItem.includeInReport
                                                            )
                                                        },
                                                        modifier = Modifier.fillMaxWidth().testTag("case_save_project_plan_item_${planItem.id}")
                                                    ) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("ذخیره عنوان نقشه")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { projectPlanPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        enabled = canEditField && !isProcessingPlan,
                                        modifier = Modifier.fillMaxWidth().testTag("case_upload_project_plan_button")
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("افزودن نقشه / پلان پروژه (تکی یا چندتایی)")
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "درج نقشه‌های فعال پرونده در انتهای گزارش فنی ارزیابی",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = includeProjectPlanInReport,
                                            onCheckedChange = { if (canEditField) includeProjectPlanInReport = it },
                                            enabled = canEditField,
                                            modifier = Modifier.testTag("case_include_project_plan_switch")
                                        )
                                    }
                                    HorizontalDivider()
                                    val activeLicenseCount = workspaceLicenses.count { it.includeInReport && it.imageBase64.isNotBlank() } +
                                        if (workspace.inspectionLicenseImageBase64.isNotBlank()) 1 else 0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "افزودن مجوزهای شرکت بازرسی به انتهای گزارش فنی",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            val licStatusText = when {
                                                activeLicenseCount == 0 -> "هیچ مجوزی در تنظیمات شرکت بارگذاری نشده است"
                                                !workspace.includeLicenseInInspectionReport -> "درج خودکار در تنظیمات شرکت غیرفعال است"
                                                else -> "${ShamsiCalendar.toPersianDigits(activeLicenseCount.toString())} مجوز شرکت آماده پیوست ✓"
                                            }
                                            Text(
                                                licStatusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (activeLicenseCount > 0 && workspace.includeLicenseInInspectionReport) PassEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = includeCompanyLicenseInReport,
                                            onCheckedChange = { if (canEditField) includeCompanyLicenseInReport = it },
                                            enabled = canEditField,
                                            modifier = Modifier.testTag("case_include_company_license_switch")
                                        )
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = hoursWorkedStr,
                                            onValueChange = { if (canEditField) hoursWorkedStr = it },
                                            enabled = canEditField,
                                            label = { Text("ساعت کارکرد") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (viewModel.canManageCaseFinance && caseItem.caseExpenses.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { showAddCaseExpenseDialog = true },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                                    .testTag("field_tab_add_case_expense_button")
                                            ) {
                                                Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    ShamsiCalendar.toPersianDigits("هزینه‌ها: ${ShamsiCalendar.formatRial(caseItem.effectiveFieldExpenses())}"),
                                                    maxLines = 1
                                                )
                                            }
                                        } else if (canEditField && viewModel.canManageCaseFinance) {
                                            OutlinedTextField(
                                                value = fieldExpenseStr,
                                                onValueChange = { fieldExpenseStr = ShamsiCalendar.stripNumericSeparators(it) },
                                                label = { Text("هزینه میدانی (ریال)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                visualTransformation = ThousandSeparatorVisualTransformation(),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (viewModel.canManageCaseFinance) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { showAddCaseExpenseDialog = true },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ثبت هزینه پروژه")
                                            }
                                            OutlinedButton(
                                                onClick = { showEditCommissionDialog = true },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("field_tab_edit_commission_button")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("کارمزد: ${ShamsiCalendar.formatRial(caseItem.commissionAmount)}", maxLines = 1)
                                            }
                                        }
                                    }
                                    val reportSealCfg = remember(workspace.invoiceLayoutJson) {
                                        InvoiceSealLayoutConfig.fromJson(workspace.invoiceLayoutJson)
                                            .forScope(DocumentSealScope.INSPECTION_REPORT)
                                    }
                                    val activeSealSlots = remember(
                                        reportSealCfg,
                                        workspace.techDirectorSignatureBase64,
                                        workspace.directorSignatureBase64,
                                        caseItem.expertName,
                                        caseItem.clientName,
                                        inspectorSig,
                                        clientSig,
                                        expertDigitalSig
                                    ) {
                                        reportSealCfg.resolveUnifiedInspectionSlots(
                                            workspace = workspace,
                                            useDigitalStamp = true,
                                            inspectorStrokeData = inspectorSig,
                                            clientStrokeData = clientSig,
                                            expertDigitalSigBase64 = expertDigitalSig,
                                            sellerSignerNameFallback = caseItem.expertName,
                                            clientSignerNameFallback = caseItem.clientName,
                                            isEditorPreview = false
                                        )
                                    }
                                    val stampSpec = reportSealCfg.spec(InvoiceSealElementKey.COMPANY_STAMP)
                                    val stampPlaceLabel = when {
                                        !stampSpec.visible -> "مهر: مخفی"
                                        reportSealCfg.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE ->
                                            "مهر: الصاق روی گواهینامه ✓"
                                        else -> "مهر: الصاق روی امضاها ✓"
                                    }

                                    // Cleanly organized Signature & Seal Panel for Inspection Evaluation
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("inspection_seals_signatures_card")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Draw,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        "بخش مهر و امضاهای بازرسی و گواهینامه",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("${activeSealSlots.size} امضای فعال"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                "در گواهینامه خروجی، فقط یک کادر یکپارچه چاپ می‌شود و بر اساس امضاهای واردشده با خط‌چین عمودی تقسیم می‌گردد.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                InspectionSignatureTile(
                                                    title = "امضای بازرس مسئول",
                                                    strokeData = inspectorSig,
                                                    fallbackStatus = if (expertDigitalSig.isNotBlank()) "امضای پروفایل کارشناس ✓" else "ثبت نشده",
                                                    enabled = canEditField,
                                                    onEdit = { sigTarget = "inspector" },
                                                    onClear = { inspectorSig = "" },
                                                    editButtonTag = "case_inspector_signature_button",
                                                    modifier = Modifier.weight(1f).widthIn(min = 148.dp)
                                                )
                                                InspectionSignatureTile(
                                                    title = "امضای نماینده کارفرما",
                                                    strokeData = clientSig,
                                                    fallbackStatus = "ثبت نشده",
                                                    enabled = canEditField,
                                                    onEdit = { sigTarget = "client" },
                                                    onClear = { clientSig = "" },
                                                    editButtonTag = "case_client_signature_button",
                                                    modifier = Modifier.weight(1f).widthIn(min = 148.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            stampPlaceLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            "مدیر فنی: ${if (workspace.techDirectorSignatureBase64.isNotBlank()) "ثبت‌شده ✓" else "ثبت نشده"}  •  مدیرعامل: ${if (workspace.directorSignatureBase64.isNotBlank()) "ثبت‌شده ✓" else "ندارد"}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                                        TextButton(
                                                            onClick = {
                                                                sealEditorInitialScope = DocumentSealScope.INSPECTION_REPORT
                                                                showInvoiceLayoutEditor = true
                                                            },
                                                            modifier = Modifier.testTag("open_case_report_seal_layout_button")
                                                        ) {
                                                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("چیدمان و مهر")
                                                        }
                                                    }
                                                }
                                            }

                                            if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                                OutlinedButton(
                                                    onClick = { showReportLogosDialog = true },
                                                    modifier = Modifier.fillMaxWidth().testTag("open_case_field_report_logos_button")
                                                ) {
                                                    Icon(Icons.Default.ViewSidebar, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("لوگوهای کادر سمت راست گواهینامه (${workspace.normalizedReportSidebarLogos().size})")
                                                }
                                            }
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
                                                        testResults = testList.toList(),
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = ShamsiCalendar.parseAmount(fieldExpenseStr),
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = false,
                                                        validUntilShamsi = validUntilShamsi,
                                                        projectAddress = projectAddress,
                                                        projectPlanImageBase64 = projectPlanBase64,
                                                        projectPlanTitle = projectPlanTitle,
                                                        includeProjectPlanInReport = includeProjectPlanInReport,
                                                        includeCompanyLicenseInReport = includeCompanyLicenseInReport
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
                                                        testResults = testList.toList(),
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = ShamsiCalendar.parseAmount(fieldExpenseStr),
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = true,
                                                        validUntilShamsi = validUntilShamsi,
                                                        projectAddress = projectAddress,
                                                        projectPlanImageBase64 = projectPlanBase64,
                                                        projectPlanTitle = projectPlanTitle,
                                                        includeProjectPlanInReport = includeProjectPlanInReport,
                                                        includeCompanyLicenseInReport = includeCompanyLicenseInReport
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
                                                        testResults = testList.toList(),
                                                        checklistAnswers = checkAnswers.toMap(),
                                                        checklistNotes = checkNotes.toMap(),
                                                        inspectorNote = inspectorNote,
                                                        hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: 0.0,
                                                        fieldExpense = 0.0,
                                                        inspectorSig = inspectorSig,
                                                        clientSig = clientSig,
                                                        issueCertificate = false,
                                                        validUntilShamsi = caseItem.validUntilShamsi,
                                                        projectAddress = caseItem.projectAddress,
                                                        projectPlanImageBase64 = projectPlanBase64,
                                                        projectPlanTitle = projectPlanTitle,
                                                        includeProjectPlanInReport = includeProjectPlanInReport,
                                                        includeCompanyLicenseInReport = includeCompanyLicenseInReport
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth().testTag("save_field_inspection_button")
                                            ) { Text("ذخیره گزارش بازرسی میدانی") }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val draftCase = buildLiveDraftCase()
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportInspectionReportPdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        caseItem = draftCase,
                                                        service = service,
                                                        client = client,
                                                        equipment = equipment,
                                                        photos = photos,
                                                        useDigitalStamp = true,
                                                        inspectorSigBase64 = expertDigitalSig,
                                                        projectPlans = projectPlans,
                                                        workspaceLicenses = workspaceLicenses
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("field_tab_preview_pdf_button")
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("پیش‌نمایش و چاپ PDF گزارش فنی / گواهینامه")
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
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ دریافتی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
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
            sellerSignerNameFallback = caseItem.expertName,
            clientSignerNameFallback = caseItem.clientName,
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
    if (showReportLogosDialog && (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance)) {
        ReportSidebarLogosDialog(
            initialLogos = workspace.normalizedReportSidebarLogos(),
            onDismiss = { showReportLogosDialog = false },
            onSave = { logos ->
                viewModel.saveReportSidebarLogos(logos)
                showReportLogosDialog = false
            }
        )
    }
    if (showMoadianEditor) {
        CaseMoadianEditorDialog(
            caseItem = caseItem,
            onDismiss = { showMoadianEditor = false },
            onSave = { invType, subj, settl, taxId, refTaxId ->
                viewModel.updateCaseMoadianFields(caseItem, invType, subj, settl, taxId, refTaxId)
                showMoadianEditor = false
            }
        )
    }

    if (showAddCaseExpenseDialog && viewModel.canManageCaseFinance) {
        var expTitle by remember { mutableStateOf("") }
        var expAmt by remember { mutableStateOf("") }
        var expDate by remember { mutableStateOf(viewModel.effectiveDateShamsi()) }
        AlertDialog(
            onDismissRequest = { showAddCaseExpenseDialog = false },
            title = { Text("ثبت هزینه پروژه (${caseItem.caseNo})") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = expTitle,
                        onValueChange = { expTitle = it },
                        label = { Text("شرح هزینه (ایاب و ذهاب / ابزار / اسکان...)") },
                        modifier = Modifier.fillMaxWidth().testTag("case_expense_title_input")
                    )
                    OutlinedTextField(
                        value = expAmt,
                        onValueChange = { expAmt = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مبلغ (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("case_expense_amount_input")
                    )
                    ShamsiDateField(
                        value = expDate,
                        label = "تاریخ هزینه (شمسی)",
                        onDateSelected = { expDate = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = expTitle.isNotBlank() && ShamsiCalendar.parseAmount(expAmt) > 0,
                    onClick = {
                        viewModel.addCaseExpense(caseItem, expTitle.trim(), ShamsiCalendar.parseAmount(expAmt), expDate)
                        showAddCaseExpenseDialog = false
                    },
                    modifier = Modifier.testTag("save_case_expense_button")
                ) { Text("ثبت و صدور سند") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddCaseExpenseDialog = false }) { Text("انصراف") }
            }
        )
    }

    deleteCaseExpenseIdx?.let { idx ->
        val targetExp = caseItem.caseExpenses.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { deleteCaseExpenseIdx = null },
            title = { Text("حذف هزینه پروژه") },
            text = {
                Text(
                    if (targetExp != null) {
                        "آیا هزینه «${targetExp.title}» به مبلغ ${ShamsiCalendar.formatRial(targetExp.amount)} حذف و در صورت دسترسی حسابداری سند برگشتی ثبت شود؟"
                    } else "آیا از حذف این هزینه مطمئن هستید؟"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        viewModel.removeCaseExpense(caseItem, idx)
                        deleteCaseExpenseIdx = null
                    }
                ) { Text("حذف هزینه") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCaseExpenseIdx = null }) { Text("انصراف") }
            }
        )
    }

    if (showEditCommissionDialog && viewModel.canManageCaseFinance) {
        val matchedExpert = staff.firstOrNull {
            (caseItem.expertId.isNotBlank() && it.id == caseItem.expertId) ||
                (caseItem.expertUid.isNotBlank() && it.uid == caseItem.expertUid)
        }
        val autoSuggested = DefaultTemplates.computeCommission(
            staff = matchedExpert,
            netAmount = caseItem.netAmount,
            fieldExpenses = caseItem.effectiveFieldExpenses(),
            hoursWorked = ShamsiCalendar.parseDoubleOrNull(hoursWorkedStr) ?: caseItem.hoursWorked,
            defaultCommPercent = workspace.defaultCommPercent
        )
        var commStr by remember(caseItem.id, caseItem.commissionAmount) {
            mutableStateOf(if (caseItem.commissionAmount > 0) caseItem.commissionAmount.toLong().toString() else "0")
        }
        AlertDialog(
            onDismissRequest = { showEditCommissionDialog = false },
            title = { Text("ویرایش کارمزد کارشناس") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "کارشناس: ${caseItem.expertName.ifBlank { "تعیین‌نشده" }}\nمبلغ خالص فروش: ${ShamsiCalendar.formatRial(caseItem.netAmount)}\nهزینه‌های پروژه: ${ShamsiCalendar.formatRial(caseItem.effectiveFieldExpenses())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = commStr,
                        onValueChange = { commStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مبلغ کارمزد کارشناس (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("case_commission_amount_input")
                    )
                    OutlinedButton(
                        onClick = { commStr = autoSuggested.toLong().toString() },
                        modifier = Modifier.fillMaxWidth().testTag("recompute_case_commission_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("محاسبه خودکار طبق تعرفه (${ShamsiCalendar.formatRial(autoSuggested)})")
                    }
                    Text(
                        "امکان ویرایش کارمزد در تمام مراحل (حتی پس از صدور گواهینامه نهایی) فعال است و در صورت وجود سند قبلی، تعدیل حسابداری به صورت خودکار ثبت می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCaseCommission(caseItem, ShamsiCalendar.parseAmount(commStr))
                        showEditCommissionDialog = false
                    },
                    modifier = Modifier.testTag("save_case_commission_button")
                ) { Text("ذخیره کارمزد") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEditCommissionDialog = false }) { Text("انصراف") }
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

    if (showAddEquipmentTestsDialog && viewModel.canEditCaseFieldInspection) {
        val testSnapshot = remember { testList.toList() }
        val basePackTests = remember(service?.tests, equipTypeFilter, showAllFiltered, testSnapshot) {
            val stdFiltered = service?.tests.orEmpty().filter { st ->
                InspectionReportFilter.matchesUsageFilter(st.equipTypeFilter, equipTypeFilter, showAllFiltered)
            }.map { st ->
                TestResultItem(
                    label = st.label,
                    unit = st.unit,
                    operator = st.operator,
                    limit = st.defaultLimit,
                    equipTypeFilter = st.equipTypeFilter
                )
            }
            if (stdFiltered.isNotEmpty()) stdFiltered
            else testSnapshot.distinctBy { it.label.trim() }.map { it.copy(measured = "", manualResult = "", identifier = "", note = "") }
        }
        val singleTestTemplates = remember(service?.tests, testSnapshot) {
            val combined = LinkedHashMap<String, TestResultItem>()
            service?.tests.orEmpty().forEach { st ->
                combined.putIfAbsent(
                    st.label.trim(),
                    TestResultItem(
                        label = st.label,
                        unit = st.unit,
                        operator = st.operator,
                        limit = st.defaultLimit,
                        equipTypeFilter = st.equipTypeFilter
                    )
                )
            }
            testSnapshot.forEach { t ->
                combined.putIfAbsent(t.label.trim(), t.copy(measured = "", manualResult = "", identifier = "", note = ""))
            }
            combined.values.toList()
        }
        var addMode by remember { mutableStateOf(if (basePackTests.isNotEmpty()) "SINGLE" else "CUSTOM") }
        var selectedSingleIdx by remember { mutableIntStateOf(0) }
        var singleDropdownExpanded by remember { mutableStateOf(false) }
        var baseIdentifier by remember { mutableStateOf("") }
        var commonNote by remember { mutableStateOf("") }
        var repeatCount by remember { mutableIntStateOf(1) }
        var customLabel by remember { mutableStateOf("") }
        var customUnit by remember { mutableStateOf("") }
        var customOp by remember { mutableStateOf("<=") }
        var customOpExpanded by remember { mutableStateOf(false) }
        var customLimit by remember { mutableStateOf("") }

        val existingIds = remember(testSnapshot, selectedSingleIdx, addMode, singleTestTemplates) {
            if (addMode == "SINGLE" && selectedSingleIdx in singleTestTemplates.indices) {
                val lbl = singleTestTemplates[selectedSingleIdx].label.trim()
                testSnapshot.filter { it.label.trim() == lbl }.map { it.identifier }
            } else {
                testSnapshot.map { it.identifier }
            }
        }
        val previewIds = remember(baseIdentifier, repeatCount, existingIds) {
            InspectionReportFilter.expandEquipmentIdentifiers(baseIdentifier, repeatCount, existingIds)
        }

        AlertDialog(
            onDismissRequest = { showAddEquipmentTestsDialog = false },
            title = { Text("افزودن مجدد تجهیز / آزمون جدید", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "برای ارزیابی چند تجهیز هم‌نام (مانند چند تابلو برق، کلید RCD، چاه ارت کمکی یا جرثقیل)، شناسه و تعداد را مشخص کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (singleTestTemplates.isNotEmpty()) {
                            FilterChip(
                                selected = addMode == "SINGLE",
                                onClick = { addMode = "SINGLE" },
                                label = { Text("یک آزمون مشخص") }
                            )
                        }
                        if (basePackTests.isNotEmpty()) {
                            FilterChip(
                                selected = addMode == "PACK",
                                onClick = { addMode = "PACK" },
                                label = {
                                    Text(ShamsiCalendar.toPersianDigits("بسته بخش فعال (${basePackTests.size})"))
                                }
                            )
                        }
                        FilterChip(
                            selected = addMode == "CUSTOM",
                            onClick = { addMode = "CUSTOM" },
                            label = { Text("آزمون سفارشی") }
                        )
                    }

                    when (addMode) {
                        "SINGLE" -> {
                            val picked = singleTestTemplates.getOrNull(selectedSingleIdx)
                            ExposedDropdownMenuBox(
                                expanded = singleDropdownExpanded,
                                onExpandedChange = { singleDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = picked?.label ?: "انتخاب آزمون",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("انتخاب آزمون جهت افزودن مجدد") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(singleDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = singleDropdownExpanded,
                                    onDismissRequest = { singleDropdownExpanded = false }
                                ) {
                                    singleTestTemplates.forEachIndexed { i, tpl ->
                                        DropdownMenuItem(
                                            text = { Text(tpl.label) },
                                            onClick = { selectedSingleIdx = i; singleDropdownExpanded = false }
                                        )
                                    }
                                }
                            }
                        }
                        "PACK" -> {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "تمام ${basePackTests.size} آزمونِ فیلتر فعال برای هر شناسه جدید تکرار می‌شود."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        "CUSTOM" -> {
                            OutlinedTextField(
                                value = customLabel,
                                onValueChange = { customLabel = it },
                                label = { Text("عنوان تجهیز / آزمون سفارشی *") },
                                placeholder = { Text("مثلاً: مقاومت عایقی فیدر پمپ") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("custom_test_label_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExposedDropdownMenuBox(
                                    expanded = customOpExpanded,
                                    onExpandedChange = { customOpExpanded = it },
                                    modifier = Modifier.weight(0.9f)
                                ) {
                                    OutlinedTextField(
                                        value = if (customOp == "manual") "چشمی/کیفی" else customOp,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("نوع ارزیابی") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(customOpExpanded) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = customOpExpanded,
                                        onDismissRequest = { customOpExpanded = false }
                                    ) {
                                        listOf("<=", ">=", "<", ">", "==", "manual").forEach { op ->
                                            DropdownMenuItem(
                                                text = { Text(if (op == "manual") "چشمی / کیفی (manual)" else op) },
                                                onClick = { customOp = op; customOpExpanded = false }
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = customUnit,
                                    onValueChange = { customUnit = it },
                                    label = { Text("واحد") },
                                    placeholder = { Text("Ω / mA") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            if (customOp != "manual") {
                                OutlinedTextField(
                                    value = customLimit,
                                    onValueChange = { customLimit = ShamsiCalendar.stripNumericSeparators(it) },
                                    label = { Text("حد مجاز استاندارد") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = baseIdentifier,
                        onValueChange = { baseIdentifier = it },
                        label = { Text("شناسه تجهیز / پیشوند تگ") },
                        placeholder = { Text("مثلاً: تابلو MDF یا RCD یا چاه ارت کمکی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("batch_equipment_identifier_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تعداد تکرار:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (repeatCount > 1) repeatCount-- },
                                enabled = repeatCount > 1,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("-") }
                            Text(
                                ShamsiCalendar.toPersianDigits(repeatCount.toString()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { if (repeatCount < 20) repeatCount++ },
                                enabled = repeatCount < 20,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("+") }
                        }
                    }

                    if (previewIds.any { it.isNotBlank() }) {
                        Text(
                            ShamsiCalendar.toPersianDigits("پیش‌نمایش شناسه‌ها: ${previewIds.filter { it.isNotBlank() }.joinToString("، ")}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = commonNote,
                        onValueChange = { commonNote = it },
                        label = { Text("محل استقرار / توضیح مشترک (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val canConfirm = addMode != "CUSTOM" || customLabel.trim().isNotEmpty()
                Button(
                    enabled = canConfirm,
                    onClick = {
                        val filterTag = if (showAllFiltered) "" else equipTypeFilter
                        val templatesToAdd: List<TestResultItem> = when (addMode) {
                            "SINGLE" -> listOfNotNull(singleTestTemplates.getOrNull(selectedSingleIdx))
                            "PACK" -> basePackTests
                            else -> listOf(
                                TestResultItem(
                                    label = customLabel.trim(),
                                    unit = customUnit.trim(),
                                    operator = customOp,
                                    limit = customLimit.trim(),
                                    equipTypeFilter = filterTag
                                )
                            )
                        }
                        val generatedRows = previewIds.flatMap { idTag ->
                            templatesToAdd.map { tpl ->
                                tpl.copy(
                                    measured = "",
                                    manualResult = "",
                                    identifier = idTag,
                                    note = commonNote.trim(),
                                    equipTypeFilter = tpl.equipTypeFilter.ifBlank { filterTag }
                                )
                            }
                        }
                        val remainingCapacity = (200 - testList.size).coerceAtLeast(0)
                        if (generatedRows.size > remainingCapacity) {
                            Toast.makeText(
                                context,
                                "حداکثر ۲۰۰ ردیف آزمون در هر پرونده مجاز است؛ ${remainingCapacity} ردیف اضافه شد.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        if (remainingCapacity > 0 && generatedRows.isNotEmpty()) {
                            testList.addAll(generatedRows.take(remainingCapacity))
                            selectedIdentifierFilter = ""
                        }
                        showAddEquipmentTestsDialog = false
                    },
                    modifier = Modifier.testTag("confirm_add_equipment_tests_button")
                ) { Text("افزودن به پرونده") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddEquipmentTestsDialog = false }) { Text("انصراف") }
            }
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

@Composable
private fun InspectionSignatureTile(
    title: String,
    strokeData: String,
    fallbackStatus: String,
    enabled: Boolean,
    onEdit: () -> Unit,
    onClear: () -> Unit,
    editButtonTag: String,
    modifier: Modifier = Modifier
) {
    val parsedStrokes = remember(strokeData) {
        if (strokeData.isBlank()) {
            emptyList()
        } else {
            strokeData.split("|").mapNotNull { seg ->
                val pts = seg.split(";").mapNotNull { pair ->
                    val xy = pair.split(",")
                    if (xy.size == 2) {
                        val x = xy[0].toFloatOrNull()
                        val y = xy[1].toFloatOrNull()
                        if (x != null && y != null) x to y else null
                    } else null
                }
                if (pts.size >= 2) pts else null
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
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
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (parsedStrokes.isNotEmpty()) {
                    Text(
                        "ثبت‌شده ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = PassEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (parsedStrokes.isNotEmpty()) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clickable(enabled = enabled, onClick = onEdit)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (parsedStrokes.isNotEmpty()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            val inkColor = Color(0xFF0F172A)
                            for (pts in parsedStrokes) {
                                val path = Path().apply {
                                    moveTo(pts[0].first * size.width, pts[0].second * size.height)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    } else {
                        Text(
                            fallbackStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = enabled,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).testTag(editButtonTag)
                ) {
                    Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (parsedStrokes.isNotEmpty()) "ویرایش" else "امضا")
                }
                if (enabled && parsedStrokes.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "پاک کردن $title",
                            tint = FailCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TestResultRowCard(
    origIdx: Int,
    test: TestResultItem,
    prevReading: TestResultItem?,
    previousDateShamsi: String,
    canEditField: Boolean,
    canRemoveRow: Boolean,
    onUpdate: (TestResultItem) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit
) {
    val evalLabel = test.evaluate()
    val normalizedManual = if (test.operator.equals("manual", ignoreCase = true)) {
        InspectionReportFilter.normalizeManualResult(test.manualResult)
    } else ""
    Card(shape = MaterialTheme.shapes.small) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(test.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    if (test.identifier.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "شناسه تجهیز: ${test.identifier.trim()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (prevReading != null) {
                        val prevStr = if (prevReading.operator.equals("manual", ignoreCase = true)) {
                            prevReading.evaluate().ifBlank { prevReading.manualResult }
                        } else {
                            "${prevReading.measured} ${prevReading.unit}".trim()
                        }
                        val prevTagSuffix = if (prevReading.identifier.isNotBlank()) " [${prevReading.identifier}]" else ""
                        Text(
                            ShamsiCalendar.toPersianDigits("دوره قبل ($previousDateShamsi)$prevTagSuffix: $prevStr"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                ResultChip(evalLabel)
            }
            OutlinedTextField(
                value = test.identifier,
                onValueChange = { idVal -> if (canEditField) onUpdate(test.copy(identifier = idVal)) },
                enabled = canEditField,
                label = { Text("شناسه تجهیز / کد نقطه") },
                placeholder = { Text("مثلاً: تابلو MDP-01، RCD-2 یا چاه ارت کمکی ۱") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_identifier_input_$origIdx")
            )
            OutlinedTextField(
                value = test.note,
                onValueChange = { noteVal -> if (canEditField) onUpdate(test.copy(note = noteVal)) },
                enabled = canEditField,
                label = { Text("محل استقرار / توضیح تجهیز (اختیاری)") },
                placeholder = { Text("مثلاً: سوله تولید - راهرو شمالی") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_note_input_$origIdx")
            )
            if (test.operator.equals("manual", ignoreCase = true)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("قبول", "مردود").forEach { opt ->
                        val isSelected = normalizedManual == opt
                        FilterChip(
                            selected = isSelected,
                            enabled = canEditField,
                            onClick = {
                                if (!canEditField) return@FilterChip
                                val nextVal = if (isSelected) "" else opt
                                onUpdate(test.copy(manualResult = nextVal))
                            },
                            label = { Text(opt) },
                            modifier = Modifier.testTag("manual_test_chip_${origIdx}_$opt")
                        )
                    }
                    if (canEditField && normalizedManual.isNotBlank()) {
                        TextButton(
                            onClick = { onUpdate(test.copy(manualResult = "")) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("clear_manual_test_button_$origIdx")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "پاک کردن نتیجه آزمون", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("پاک کردن")
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = test.measured,
                        onValueChange = { v ->
                            if (!canEditField) return@OutlinedTextField
                            onUpdate(test.copy(measured = ShamsiCalendar.stripNumericSeparators(v)))
                        },
                        enabled = canEditField,
                        label = { Text(if (test.unit.isNotBlank()) "مقدار (${test.unit})" else "مقدار") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = test.limit,
                        onValueChange = { l ->
                            if (!canEditField) return@OutlinedTextField
                            onUpdate(test.copy(limit = ShamsiCalendar.stripNumericSeparators(l)))
                        },
                        enabled = canEditField,
                        label = { Text("حد (${test.operator})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            if (canEditField) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("duplicate_test_button_$origIdx")
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "افزودن مجدد این تجهیز",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن مجدد این تجهیز")
                    }
                    if (canRemoveRow) {
                        TextButton(
                            onClick = onRemove,
                            colors = ButtonDefaults.textButtonColors(contentColor = FailCrimson),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("remove_test_button_$origIdx")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "حذف ردیف تکراری",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("حذف")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistItemRowCard(
    itemDef: com.example.model.ChecklistItemDef,
    ans: String,
    noteText: String,
    itemPhotoCount: Int,
    canEditField: Boolean,
    onAnswerToggle: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onTakePhoto: () -> Unit
) {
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
                    IconButton(onClick = onTakePhoto) {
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
                listOf("منطبق", "نامنطبق", "عدم شمول").forEach { opt ->
                    FilterChip(
                        selected = ans == opt,
                        enabled = canEditField,
                        onClick = { if (canEditField) onAnswerToggle(opt) },
                        label = { Text(opt) }
                    )
                }
            }
            if (ans == "نامنطبق") {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (canEditField) onNoteChange(it) },
                    enabled = canEditField,
                    label = { Text("شرح نقص برای ثبت خودکار NC") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


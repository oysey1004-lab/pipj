package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CourseAttendee
import com.example.model.CoursePartyInvoice
import com.example.model.CourseStatus
import com.example.model.DocumentSealScope
import com.example.model.PublicExam
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.nextCourseSequence
import com.example.ui.components.CertificateLayoutEditorDialog
import com.example.ui.components.CourseExamManagerDialog
import com.example.ui.components.CourseFeeSplitDialog
import com.example.ui.components.CourseMultiPartyInvoicesCard
import com.example.ui.components.CoursePartyInvoiceEditorDialog
import com.example.ui.components.CoursePartyPaymentDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullScreenModalDialog
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import android.widget.Toast
import com.example.util.ExamMessagingHelper
import com.example.util.ExcelHelper
import com.example.util.PdfGenerator
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun CoursesScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    courses: List<TrainingCourse>,
    publicExams: List<PublicExam> = emptyList(),
    clients: List<Client>,
    staff: List<StaffMember>,
    contracts: List<ContractProject> = emptyList(),
    pendingOpenCourseId: String? = null,
    onPendingOpenCourseConsumed: () -> Unit = {},
    pendingCreateForContract: ContractProject? = null,
    onPendingCreateConsumed: () -> Unit = {},
    onNavigateToContract: (String) -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var onlyContractFilter by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var preselectedContract by remember { mutableStateOf<ContractProject?>(null) }
    var selectedCourse by remember { mutableStateOf<TrainingCourse?>(null) }

    LaunchedEffect(pendingOpenCourseId, courses) {
        if (!pendingOpenCourseId.isNullOrBlank()) {
            val found = courses.firstOrNull { it.id == pendingOpenCourseId }
            if (found != null) {
                selectedCourse = found
                onPendingOpenCourseConsumed()
            }
        }
    }

    LaunchedEffect(pendingCreateForContract) {
        if (pendingCreateForContract != null) {
            preselectedContract = pendingCreateForContract
            showCreate = true
            onPendingCreateConsumed()
        }
    }

    val filteredCourses = remember(courses, search, onlyContractFilter) {
        courses.filter { crs ->
            (!onlyContractFilter || crs.isContractMode()) &&
                (search.isBlank() || crs.title.contains(search, true) ||
                    crs.courseCode.contains(search, true) ||
                    crs.clientName.contains(search, true) ||
                    crs.contractCode.contains(search, true) ||
                    crs.contractTitle.contains(search, true))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (viewModel.canCreateOrManageCourses) {
                FloatingActionButton(
                    onClick = {
                        preselectedContract = null
                        showCreate = true
                    },
                    modifier = Modifier.testTag("new_course_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "تعریف دوره آموزشی جدید")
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
            if (courses.isNotEmpty() && (contracts.isNotEmpty() || courses.any { it.isContractMode() })) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("جستجوی کد، عنوان دوره یا کد پیمان...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !onlyContractFilter,
                        onClick = { onlyContractFilter = false },
                        label = { Text("همه دوره‌ها") }
                    )
                    FilterChip(
                        selected = onlyContractFilter,
                        onClick = { onlyContractFilter = true },
                        label = { Text("پیمانی / ستاد") },
                        leadingIcon = { Icon(Icons.Default.Engineering, contentDescription = null) },
                        modifier = Modifier.testTag("filter_courses_contract_chip")
                    )
                }
            }

            if (filteredCourses.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = if (courses.isEmpty()) "هنوز دوره آموزشی ثبت نشده" else "دوره‌ای با این فیلتر یافت نشد",
                    subtitle = if (viewModel.canCreateOrManageCourses) {
                        "دوره‌های عمومی، شرکتی یا پیمانی (سامانه ستاد) را تعریف کنید، حضور و غیاب و نمره نظری/عملی بگیرید و گواهینامه QR صادر نمایید."
                    } else {
                        "هنوز دوره آموزشی برای ثبت حضور و غیاب و نمرات فراگیران تعریف نشده است."
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredCourses, key = { it.id }) { crs ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCourse = crs },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${crs.courseCode} • ${crs.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            crs.statusEnum().labelFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (crs.isContractMode()) {
                                    val linkedCnt = contracts.firstOrNull { it.id == crs.contractId }
                                    val setadTxt = linkedCnt?.setadTenderNo?.takeIf { it.isNotBlank() }?.let { " • ستاد: $it" }.orEmpty()
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("پیمانی: ${crs.contractCode}$setadTxt — ${crs.contractTitle}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "مدرس: ${crs.instructorName.ifBlank { "-" }}  |  مدت: ${crs.durationHours.toInt()} ساعت  |  فراگیران: ${crs.attendees.size} نفر"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (viewModel.canCreateOrManageCourses) {
                                    Text(
                                        "درآمد دوره: ${ShamsiCalendar.formatRial(crs.effectiveRevenue())}  |  سود خالص دوره: ${ShamsiCalendar.formatRial(crs.netProfit())}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (crs.netProfit() >= 0) PassEmerald else FailCrimson
                                    )
                                    val crsInvs = crs.allInvoices()
                                    if (crsInvs.isNotEmpty()) {
                                        val finalizedCount = crsInvs.count { it.invoiceStage >= 1 }
                                        val draftCount = crsInvs.size - finalizedCount
                                        val statusTxt = buildList {
                                            if (finalizedCount > 0) add("$finalizedCount فاکتور رسمی")
                                            if (draftCount > 0) add("$draftCount پیش‌فاکتور")
                                        }.joinToString(" + ")
                                        Text(
                                            ShamsiCalendar.toPersianDigits(
                                                "$statusTxt • جمع: ${ShamsiCalendar.formatRial(crs.totalInvoicesGross())} | مانده: ${ShamsiCalendar.formatRial(crs.totalInvoicesBalanceDue())}"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (crs.totalInvoicesBalanceDue() > 0) AmberSecondary else PassEmerald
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

    if (showCreate && viewModel.canCreateOrManageCourses) {
        CreateCourseDialog(
            staff = staff,
            existingCourses = courses,
            contracts = contracts,
            preselectedContract = preselectedContract,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = {
                showCreate = false
                preselectedContract = null
            },
            onSave = { crs ->
                viewModel.saveCourse(crs)
                showCreate = false
                preselectedContract = null
            }
        )
    }

    val liveCourse = selectedCourse?.let { sel -> courses.firstOrNull { it.id == sel.id } ?: sel }
    if (liveCourse != null) {
        CourseDetailDialog(
            viewModel = viewModel,
            workspace = workspace,
            course = liveCourse,
            publicExams = publicExams,
            clients = clients,
            staff = staff,
            contracts = contracts,
            onNavigateToContract = { cid ->
                selectedCourse = null
                onNavigateToContract(cid)
            },
            onDismiss = { selectedCourse = null }
        )
    }
}

private val certTemplateOptions = listOf(
    "BLACK_GOLD" to "طلایی-مشکی مدرن (طرح لوکس)",
    "CLASSIC" to "کلاسیک فیروزه‌ای-طلایی",
    "MODERN" to "مدرن سرمه‌ای",
    "GOLD" to "لوکس طلایی"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateCourseDialog(
    staff: List<StaffMember>,
    existingCourses: List<TrainingCourse>,
    contracts: List<ContractProject> = emptyList(),
    preselectedContract: ContractProject? = null,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (TrainingCourse) -> Unit
) {
    val yr = ShamsiCalendar.currentShamsiYear()
    var contractMode by remember(preselectedContract) { mutableStateOf(preselectedContract != null) }
    var selectedContractId by remember(preselectedContract, contracts) {
        mutableStateOf(preselectedContract?.id ?: contracts.firstOrNull()?.id.orEmpty())
    }
    val selectedContract = if (contractMode) {
        contracts.firstOrNull { it.id == selectedContractId } ?: preselectedContract
    } else null
    var expandContract by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("TRN-$yr-${nextCourseSequence(existingCourses, yr)}") }
    var hoursStr by remember { mutableStateOf("16") }
    var period by remember { mutableStateOf(defaultDate) }
    var location by remember(preselectedContract) {
        mutableStateOf(preselectedContract?.projectAddress?.ifBlank { "سالن آموزش شرکت پرهام" } ?: "سالن آموزش شرکت پرهام")
    }
    val instructorOptions = remember(staff) { StaffSelector.instructorsForCourses(staff) }
    var instructor by remember(instructorOptions) { mutableStateOf(instructorOptions.firstOrNull()) }
    var minScoreStr by remember { mutableStateOf("70") }
    var maxAbsStr by remember { mutableStateOf("1") }
    var sessionsStr by remember { mutableStateOf("2") }
    var instructorFeeStr by remember { mutableStateOf("0") }
    var requirePayment by remember(preselectedContract) { mutableStateOf(preselectedContract == null) }
    var templateStyle by remember { mutableStateOf("BLACK_GOLD") }
    var expInst by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (contractMode) "تعریف دوره آموزشی ذیل پیمان" else "تعریف دوره آموزشی ایمنی",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("حالت اجرای دوره:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !contractMode,
                        onClick = {
                            contractMode = false
                            requirePayment = true
                        },
                        label = { Text("عادی (شهریه / فاکتور)") },
                        modifier = Modifier.testTag("course_mode_normal_chip")
                    )
                    FilterChip(
                        selected = contractMode,
                        onClick = {
                            contractMode = true
                            requirePayment = false
                            val picked = contracts.firstOrNull { it.id == selectedContractId } ?: contracts.firstOrNull()
                            if (picked != null) {
                                selectedContractId = picked.id
                                if (picked.projectAddress.isNotBlank()) location = picked.projectAddress
                            }
                        },
                        enabled = contracts.isNotEmpty() || preselectedContract != null,
                        label = { Text("پیمانی / سامانه ستاد") },
                        modifier = Modifier.testTag("course_mode_contract_chip")
                    )
                }
                if (contractMode && selectedContract != null) {
                    ExposedDropdownMenuBox(expanded = expandContract, onExpandedChange = { expandContract = it }) {
                        val txt = buildString {
                            append(selectedContract.contractCode)
                            if (selectedContract.setadTenderNo.isNotBlank()) append(" • ستاد ${selectedContract.setadTenderNo}")
                            append(" — ${selectedContract.title}")
                        }
                        OutlinedTextField(
                            value = txt,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("پیمان مرتبط") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandContract) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expandContract, onDismissRequest = { expandContract = false }) {
                            contracts.forEach { cnt ->
                                val st = if (cnt.setadTenderNo.isNotBlank()) " (ستاد ${cnt.setadTenderNo})" else ""
                                DropdownMenuItem(
                                    text = { Text("${cnt.contractCode} — ${cnt.title}$st") },
                                    onClick = {
                                        selectedContractId = cnt.id
                                        if (cnt.projectAddress.isNotBlank()) location = cnt.projectAddress
                                        expandContract = false
                                    }
                                )
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "در حالت پیمانی، حق‌التدریس و هزینه‌های این دوره به‌صورت خودکار در سود و زیان پیمان (${selectedContract.contractCode}) لحاظ می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان دوره (مثلاً کار در ارتفاع)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد دوره") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hoursStr, onValueChange = { hoursStr = it }, label = { Text("ساعت دوره") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sessionsStr, onValueChange = { sessionsStr = it }, label = { Text("تعداد جلسات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                ShamsiDateField(
                    value = period,
                    label = "تاریخ برگزاری (شمسی)",
                    onDateSelected = { period = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل برگزاری") }, modifier = Modifier.fillMaxWidth())

                if (instructorOptions.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expInst, onExpandedChange = { expInst = it }) {
                        OutlinedTextField(
                            value = instructor?.let { "${it.name} (${it.rolesLabelFa(compact = true)})" } ?: "انتخاب مدرس",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("مدرس دوره") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expInst) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expInst, onDismissRequest = { expInst = false }) {
                            instructorOptions.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.name} (${st.rolesLabelFa(compact = true)})") },
                                    onClick = { instructor = st; expInst = false }
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minScoreStr, onValueChange = { minScoreStr = it }, label = { Text("حد نصاب نمره") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxAbsStr, onValueChange = { maxAbsStr = it }, label = { Text("حداکثر غیبت") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = instructorFeeStr, onValueChange = { instructorFeeStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("حق‌التدریس مدرس (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())

                Text("طرح و تم گواهینامه PDF:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    certTemplateOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = templateStyle == key,
                            onClick = { templateStyle = key },
                            label = { Text(label) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = requirePayment, onCheckedChange = { requirePayment = it })
                    Spacer(Modifier.width(8.dp))
                    Text("قفل صدور گواهینامه در صورت عدم تسویه شهریه")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && code.isNotBlank() && (!contractMode || selectedContract != null),
                onClick = {
                    val totSess = ShamsiCalendar.parseIntOrNull(sessionsStr)?.coerceIn(1, 30) ?: 2
                    onSave(
                        TrainingCourse(
                            courseCode = code.trim(),
                            title = title.trim(),
                            clientId = selectedContract?.clientId.orEmpty(),
                            clientName = selectedContract?.clientName.orEmpty(),
                            durationHours = ShamsiCalendar.parseDoubleOrNull(hoursStr) ?: 8.0,
                            periodShamsi = period,
                            location = location,
                            instructorId = instructor?.id.orEmpty(),
                            instructorUid = instructor?.uid.orEmpty(),
                            instructorName = instructor?.name.orEmpty(),
                            instructorSignatureBase64 = instructor?.signatureImageBase64.orEmpty(),
                            minPassingScore = ShamsiCalendar.parseDoubleOrNull(minScoreStr) ?: 70.0,
                            maxAbsences = ShamsiCalendar.parseIntOrNull(maxAbsStr) ?: 1,
                            totalSessions = totSess,
                            sessionDates = (1..totSess).map { "جلسه $it" },
                            instructorFee = ShamsiCalendar.parseAmount(instructorFeeStr),
                            requirePaymentForCert = requirePayment,
                            templateStyle = templateStyle,
                            status = CourseStatus.ONGOING.name,
                            contractId = selectedContract?.id.orEmpty(),
                            contractCode = selectedContract?.contractCode.orEmpty(),
                            contractTitle = selectedContract?.title.orEmpty()
                        )
                    )
                }
            ) { Text(if (contractMode) "ایجاد دوره ذیل پیمان" else "ایجاد دوره") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CourseDetailDialog(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    course: TrainingCourse,
    publicExams: List<PublicExam>,
    clients: List<Client>,
    staff: List<StaffMember>,
    contracts: List<ContractProject> = emptyList(),
    onNavigateToContract: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAddAttendee by remember { mutableStateOf(false) }
    var showCompanyExcelDialog by remember { mutableStateOf(false) }
    var excelTargetClient by remember(clients) { mutableStateOf(clients.firstOrNull()) }
    var excelCustomCompany by remember { mutableStateOf("") }
    var showAddExpense by remember { mutableStateOf(false) }
    var editAttendee by remember { mutableStateOf<CourseAttendee?>(null) }
    var deleteAttendeeTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var showDeleteCourseConfirm by remember { mutableStateOf(false) }
    var showLayoutEditor by remember { mutableStateOf(false) }
    var showEditInstructor by remember { mutableStateOf(false) }
    var showExamManager by remember { mutableStateOf(false) }
    var showFeeSplitDialog by remember { mutableStateOf(false) }
    var showPartyInvoiceEditor by remember { mutableStateOf(false) }
    var editingPartyInvoice by remember { mutableStateOf<CoursePartyInvoice?>(null) }
    var preselectedInvoiceAttendee by remember { mutableStateOf<CourseAttendee?>(null) }
    var showInvoiceLayoutEditor by remember { mutableStateOf(false) }
    var sealEditorInitialScope by remember { mutableStateOf(DocumentSealScope.INVOICE) }
    var paymentTargetInvoice by remember { mutableStateOf<CoursePartyInvoice?>(null) }
    var voidPaymentTarget by remember { mutableStateOf<Pair<CoursePartyInvoice, Int>?>(null) }
    var revertTargetInvoice by remember { mutableStateOf<CoursePartyInvoice?>(null) }
    var deleteDraftTarget by remember { mutableStateOf<CoursePartyInvoice?>(null) }
    var showLinkContractDialog by remember { mutableStateOf(false) }
    var showConvertToContractDialog by remember { mutableStateOf(false) }
    var useDigitalStampOnExport by remember(course.id, workspace.useDigitalStampOnPdf) {
        mutableStateOf(workspace.useDigitalStampOnPdf)
    }

    val instructorSigBase64 = remember(staff, course.instructorId, course.instructorUid, course.instructorSignatureBase64) {
        course.instructorSignatureBase64.ifBlank {
            staff.firstOrNull {
                (course.instructorId.isNotBlank() && it.id == course.instructorId) ||
                    (course.instructorUid.isNotBlank() && it.uid == course.instructorUid)
            }?.signatureImageBase64.orEmpty()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val imported = ExcelHelper.importAttendeesFromUri(
                context = context,
                uri = uri,
                defaultTuition = 0.0,
                targetClient = excelTargetClient,
                customCompanyName = excelCustomCompany,
                clients = clients
            )
            val companyLabel = excelTargetClient?.name?.ifBlank { excelCustomCompany.trim() }
                ?: excelCustomCompany.trim()
            viewModel.importCompanyAttendeesFromExcel(course, imported, companyLabel)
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
                            Text(course.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${course.courseCode} • مدرس: ${course.instructorName}", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت") }
                    },
                    actions = {
                        if (viewModel.isAdmin) {
                            IconButton(onClick = { showDeleteCourseConfirm = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف دوره آموزشی", tint = FailCrimson)
                            }
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Course P&L, Template Style & Actions (Finance/Admin) or Read-Only Summary (Instructor)
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (viewModel.canCreateOrManageCourses) {
                                Text("گزارش مالی و سودآوری دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                val freeTotal = course.freelanceTotalTuition()
                                if (freeTotal > 0.0 || course.allInvoices().isEmpty()) {
                                    Text(
                                        "جمع شهریه فراگیران آزاد: ${ShamsiCalendar.formatRial(freeTotal)} (وصول‌شده: ${ShamsiCalendar.formatRial(course.freelanceCollectedTuition())})"
                                    )
                                }
                                val finalizedNet = course.allInvoices().filter { it.invoiceStage >= 1 }.sumOf { it.netAmount }
                                val draftNet = course.allInvoices().filter { it.invoiceStage == 0 }.sumOf { it.netAmount }
                                if (finalizedNet > 0.0 || course.totalInvoicesPaid() > 0.0) {
                                    Text("خالص فاکتورهای رسمی دوره: ${ShamsiCalendar.formatRial(finalizedNet)} (وصول‌شده فاکتورها: ${ShamsiCalendar.formatRial(course.totalInvoicesPaid())})")
                                }
                                if (draftNet > 0.0) {
                                    Text(
                                        "مبلغ پیش‌فاکتورهای ثبت‌شده: ${ShamsiCalendar.formatRial(draftNet)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("حق‌التدریس + هزینه‌های برگزاری: ${ShamsiCalendar.formatRial(course.totalExpenses())}")
                                Text(
                                    "سود خالص دوره: ${ShamsiCalendar.formatRial(course.netProfit())}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (course.netProfit() >= 0) PassEmerald else FailCrimson
                                )
                                OutlinedButton(
                                    onClick = { showEditInstructor = true },
                                    modifier = Modifier.fillMaxWidth().testTag("edit_course_instructor_button")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تغییر مدرس و حق‌التدریس (${course.instructorName.ifBlank { "تعیین‌نشده" }})")
                                }
                                Text("قالب گواهینامه PDF دوره:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    certTemplateOptions.forEach { (key, label) ->
                                        FilterChip(
                                            selected = course.templateStyle.equals(key, true),
                                            onClick = { viewModel.updateCourseTemplateStyle(course, key) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showLayoutEditor = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_cert_layout_editor_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تنظیم و جابجایی چیدمان گواهینامه (پیش‌نمایش زنده)")
                                }
                                Button(
                                    onClick = { showExamManager = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_course_exam_manager_button")
                                ) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "مدیریت آزمون آنلاین و ساخت لینک فراگیران (${course.examQuestions.size} سوال)"
                                        )
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { showAddAttendee = true },
                                        modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("add_single_attendee_button")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("افزودن فراگیر")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (excelTargetClient == null && clients.isNotEmpty()) {
                                                excelTargetClient = clients.firstOrNull()
                                            }
                                            showCompanyExcelDialog = true
                                        },
                                        modifier = Modifier.weight(1f).widthIn(min = 135.dp).testTag("open_company_excel_import_button")
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("اکسل نفرات شرکت")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "چاپ مهر شرکت و امضای دیجیتال مدرس/مدیریت روی خروجی PDF",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = useDigitalStampOnExport,
                                        onCheckedChange = { useDigitalStampOnExport = it }
                                    )
                                }

                                val issuedCount = course.attendees.count { it.certNo.isNotBlank() }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { viewModel.issueAllEligibleCertificates(course) },
                                        enabled = course.attendees.isNotEmpty(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .widthIn(min = 135.dp)
                                            .testTag("batch_issue_certs_button")
                                    ) {
                                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("صدور گروهی واجدین")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                PdfGenerator.exportBatchCertificatesPdf(
                                                    context = context,
                                                    workspace = workspace,
                                                    course = course,
                                                    attendees = course.attendees,
                                                    useDigitalStamp = useDigitalStampOnExport,
                                                    instructorSigBase64 = instructorSigBase64
                                                )
                                                viewModel.archiveCourseBatchCertsNow(course)
                                            }
                                        },
                                        enabled = issuedCount > 0,
                                        modifier = Modifier
                                            .weight(1f)
                                            .widthIn(min = 135.dp)
                                            .testTag("batch_export_certs_pdf_button")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(ShamsiCalendar.toPersianDigits("PDF گروهی ($issuedCount)"))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            PdfGenerator.exportCourseRosterPdf(
                                                context = context,
                                                workspace = workspace,
                                                course = course,
                                                useDigitalStamp = useDigitalStampOnExport,
                                                instructorSigBase64 = instructorSigBase64
                                            )
                                            viewModel.archiveCourseRosterNow(course)
                                        }
                                    },
                                    enabled = course.attendees.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("چاپ PDF صورتجلسه حضور و نمرات دوره")
                                }
                                if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                    OutlinedButton(
                                        onClick = {
                                            sealEditorInitialScope = DocumentSealScope.COURSE_ROSTER
                                            showInvoiceLayoutEditor = true
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("open_course_roster_seal_layout_button")
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تنظیم محل مهر و امضای صورتجلسه")
                                    }
                                }
                                OutlinedButton(onClick = { showAddExpense = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ثبت هزینه سالن / پذیرایی / جزوه")
                                }
                            } else {
                                Text("حضور و غیاب و ثبت نمرات دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "تاریخ: ${course.periodShamsi.ifBlank { "-" }}  |  مدت: ${course.durationHours.toInt()} ساعت  |  تعداد جلسات: ${course.totalSessions}"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (course.location.isNotBlank()) {
                                    Text(
                                        "محل برگزاری: ${course.location}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Dual-mode execution: Normal vs Contract / Setad + Multi-Client Invoices (Finance Users)
                if (viewModel.canCreateOrManageCourses) {
                    item {
                        val matchedContract = contracts.firstOrNull { it.id == course.contractId }
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        if (course.isContractMode()) "حالت اجرا: پیمانی / سامانه ستاد" else "حالت اجرا: عادی (فاکتوری)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (course.isContractMode()) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("متصل به پیمان: ${course.contractCode} — ${course.contractTitle}"),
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
                                                onClick = { onNavigateToContract(course.contractId) },
                                                modifier = Modifier.testTag("open_course_linked_contract_button")
                                            ) {
                                                Icon(Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("مشاهده پیمان")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { showLinkContractDialog = true },
                                            enabled = contracts.isNotEmpty()
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تغییر پیمان")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.linkCourseToContract(course, null) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson)
                                        ) {
                                            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("حالت عادی (قطع اتصال)")
                                        }
                                    }
                                } else {
                                    Text(
                                        "این دوره به‌صورت عادی (شهریه/فاکتور مستقیم) برگزار می‌شود. در صورت ارائه از طریق قرارداد یا مناقصه ستاد می‌توانید آن را به پیمان متصل یا تبدیل کنید.",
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
                                            modifier = Modifier.testTag("link_course_to_contract_button")
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("اتصال به پیمان موجود")
                                        }
                                        Button(
                                            onClick = { showConvertToContractDialog = true },
                                            modifier = Modifier.testTag("convert_course_to_contract_button")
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

                    item {
                        CourseMultiPartyInvoicesCard(
                            workspace = workspace,
                            course = course,
                            onOpenFeeSplit = { showFeeSplitDialog = true },
                            onAddInvoice = {
                                editingPartyInvoice = null
                                preselectedInvoiceAttendee = null
                                showPartyInvoiceEditor = true
                            },
                            onEditInvoice = { inv ->
                                editingPartyInvoice = inv
                                preselectedInvoiceAttendee = null
                                showPartyInvoiceEditor = true
                            },
                            onConfirmInvoice = { inv ->
                                viewModel.confirmAndInvoiceCourseParty(course, inv.id)
                            },
                            onConfirmAllDrafts = {
                                viewModel.confirmAllDraftCourseInvoices(course)
                            },
                            onDeleteDraftInvoice = { inv ->
                                deleteDraftTarget = inv
                            },
                            onOpenPaymentDialog = { inv ->
                                paymentTargetInvoice = inv
                            },
                            onVoidPayment = { inv, payIdx ->
                                voidPaymentTarget = inv to payIdx
                            },
                            onRevertInvoice = { inv ->
                                revertTargetInvoice = inv
                            },
                            onExportPdf = { inv ->
                                val linkedClient = clients.firstOrNull {
                                    (inv.clientId.isNotBlank() && it.id == inv.clientId) ||
                                        (inv.partyType == "CLIENT" && inv.partyName.isNotBlank() && it.name.trim().equals(inv.partyName.trim(), true))
                                }
                                val linkedAttendee = course.attendees.firstOrNull {
                                    (inv.attendeeId.isNotBlank() && it.attendeeId == inv.attendeeId) ||
                                        (inv.nationalId.isNotBlank() && ExamMessagingHelper.normalizeNationalId(it.nationalId) == ExamMessagingHelper.normalizeNationalId(inv.nationalId))
                                }
                                scope.launch(Dispatchers.IO) {
                                    PdfGenerator.exportCourseInvoicePdf(
                                        context = context,
                                        workspace = workspace,
                                        course = course,
                                        client = linkedClient,
                                        useDigitalStamp = useDigitalStampOnExport,
                                        instructorSigBase64 = instructorSigBase64,
                                        partyInvoice = inv,
                                        attendee = linkedAttendee
                                    )
                                    viewModel.archiveCoursePartyInvoiceNow(course, inv)
                                }
                            },
                            onOpenLayoutEditor = {
                                if (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance) {
                                    sealEditorInitialScope = DocumentSealScope.INVOICE
                                    showInvoiceLayoutEditor = true
                                }
                            }
                        )
                    }
                }

                if (course.attendees.isNotEmpty() && viewModel.canEditCourseAttendanceAndScores) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                ShamsiCalendar.toPersianDigits("ثبت سریع حضور همه فراگیران:"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (1..course.totalSessions).forEach { sessIdx ->
                                    OutlinedButton(
                                        onClick = { viewModel.markAllAttendeesPresentForSession(course, sessIdx) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(ShamsiCalendar.toPersianDigits("حاضر همه ج$sessIdx"))
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        ShamsiCalendar.toPersianDigits("فهرست فراگیران (${course.attendees.size} نفر) • حد نصاب: ${course.minPassingScore.toInt()} • سقف غیبت: ${course.maxAbsences}"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(course.attendees, key = { it.attendeeId }) { att ->
                    val abs = att.absenceCount(course.totalSessions)
                    val score = att.totalScore()
                    val isSettled = course.isAttendeeSettled(att)
                    val isCompanyAtt = att.isCompanySponsored()
                    val lockedReason = when {
                        abs > course.maxAbsences -> "غیبت بیش از حد مجاز ($abs)"
                        score < course.minPassingScore -> "نمره کل (${score.toInt()}) زیر حد نصاب"
                        course.requirePaymentForCert && !isSettled -> if (isCompanyAtt) "فاکتور شرکت تسویه نشده" else "شهریه تسویه نشده"
                        else -> null
                    }
                    Card(shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val typeSubtitle = if (isCompanyAtt) {
                                        "کد ملی: ${att.nationalId.ifBlank { "-" }} • شرکت: ${att.clientName}"
                                    } else {
                                        "کد ملی: ${att.nationalId.ifBlank { "-" }} • فراگیر آزاد"
                                    }
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            typeSubtitle + if (att.phone.isNotBlank()) " • موبایل: ${att.phone}" else ""
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (viewModel.canEditCourseAttendanceAndScores) {
                                        OutlinedButton(onClick = { editAttendee = att }) {
                                            Text(
                                                if (!viewModel.canCreateOrManageCourses) "ویرایش نمره"
                                                else if (isCompanyAtt) "نمره / ویرایش"
                                                else "نمره / شهریه"
                                            )
                                        }
                                    }
                                    if (viewModel.canCreateOrManageCourses) {
                                        IconButton(onClick = { deleteAttendeeTarget = att }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف فراگیر", tint = FailCrimson)
                                        }
                                    }
                                }
                            }

                            // Session attendance chips
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                (1..course.totalSessions).forEach { sessIdx ->
                                    val key = "s$sessIdx"
                                    val present = att.attendanceBySession[key] == true
                                    FilterChip(
                                        selected = present,
                                        enabled = viewModel.canEditCourseAttendanceAndScores,
                                        onClick = {
                                            viewModel.toggleAttendeeSessionAttendance(course, att.attendeeId, sessIdx)
                                        },
                                        label = { Text(ShamsiCalendar.toPersianDigits("ج$sessIdx")) }
                                    )
                                }
                            }

                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    buildString {
                                        append("نظری: ${att.theoryScore.toInt()} | عملی: ${att.practicalScore.toInt()} | میانگین: ${score.toInt()}")
                                        if (viewModel.canCreateOrManageCourses && !isCompanyAtt) {
                                            append(" | شهریه آزاد: ${ShamsiCalendar.formatRial(att.tuitionFee)} (${if (isSettled) "تسویه ✓" else "بدهکار"})")
                                        }
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            if (viewModel.canCreateOrManageCourses) {
                                if (isCompanyAtt) {
                                    Text(
                                        text = if (isSettled) {
                                            "تسویه شهریه از طریق فاکتور شرکت (${att.clientName}) ✓"
                                        } else {
                                            "وضعیت مالی: منتظر تسویه فاکتور شرکت (${att.clientName})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSettled) PassEmerald else AmberSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    val existingAttInv = course.allInvoices().firstOrNull {
                                        it.partyType == "ATTENDEE" && it.matchesAttendee(att)
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (existingAttInv == null) {
                                            OutlinedButton(
                                                onClick = {
                                                    editingPartyInvoice = null
                                                    preselectedInvoiceAttendee = att
                                                    showPartyInvoiceEditor = true
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("صدور فاکتور فراگیر آزاد")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    if (existingAttInv.invoiceStage == 0) {
                                                        editingPartyInvoice = existingAttInv
                                                        preselectedInvoiceAttendee = null
                                                        showPartyInvoiceEditor = true
                                                    } else {
                                                        paymentTargetInvoice = existingAttInv
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    when {
                                                        existingAttInv.isSettled() -> "فاکتور ${existingAttInv.invoiceNo} (تسویه ✓)"
                                                        existingAttInv.invoiceStage >= 1 -> "فاکتور ${existingAttInv.invoiceNo} (دریافت وجه)"
                                                        else -> "پیش‌فاکتور ${existingAttInv.invoiceNo}"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                val latestOnlineExam = publicExams
                                    .filter { it.courseId == course.id && it.attendeeId == att.attendeeId }
                                    .maxByOrNull { it.attemptNumber }
                                val latestAtt = att.latestAttempt()
                                val examStatus = latestOnlineExam?.status ?: latestAtt?.status
                                if (examStatus != null || att.examScoreEditedManually) {
                                    val (examText, examColor) = when {
                                        examStatus == "OPEN" -> ShamsiCalendar.toPersianDigits("آزمون آنلاین: لینک فعال (نوبت ${latestOnlineExam?.attemptNumber ?: latestAtt?.attemptNumber ?: 1})") to AmberSecondary
                                        examStatus == "SUBMITTED" -> "آزمون آنلاین: پاسخ ارسال‌شده (در حال ثبت نمره)" to AmberSecondary
                                        examStatus == "GRADED" && att.examScoreEditedManually -> ShamsiCalendar.toPersianDigits("آزمون آنلاین تکمیل‌شده (نمره با ویرایش دستی مدرس/مدیر)") to MaterialTheme.colorScheme.primary
                                        examStatus == "GRADED" -> ShamsiCalendar.toPersianDigits("آزمون آنلاین تکمیل‌شده (${latestAtt?.correctCount ?: latestOnlineExam?.correctCount ?: 0}/${latestAtt?.totalQuestions ?: latestOnlineExam?.totalQuestions ?: course.examQuestions.size} صحیح)") to PassEmerald
                                        att.examScoreEditedManually -> "نمره با ویرایش دستی مدرس/مدیر" to MaterialTheme.colorScheme.primary
                                        else -> "لینک آزمون لغوشده" to MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = examText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = examColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (att.certNo.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    PdfGenerator.exportCourseCertificatePdf(
                                                        context = context,
                                                        workspace = workspace,
                                                        course = course,
                                                        attendee = att,
                                                        useDigitalStamp = useDigitalStampOnExport,
                                                        instructorSigBase64 = instructorSigBase64
                                                    )
                                                    viewModel.archiveCourseCertNow(course, att)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF گواهینامه (${att.certNo})")
                                        }
                                    } else if (viewModel.canCreateOrManageCourses) {
                                        Button(
                                            onClick = { viewModel.updateCourseAttendeesAndIssueCert(course, course.attendees, att.attendeeId) },
                                            enabled = lockedReason == null,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(if (lockedReason == null) Icons.Default.Verified else Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(lockedReason ?: "صدور گواهینامه QR")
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

    if (showCompanyExcelDialog && viewModel.canCreateOrManageCourses) {
        var expExcelClient by remember { mutableStateOf(false) }
        val resolvedExcelCompany = excelTargetClient?.name?.ifBlank { excelCustomCompany.trim() }
            ?: excelCustomCompany.trim()
        AlertDialog(
            onDismissRequest = { showCompanyExcelDialog = false },
            title = { Text("بارگذاری اکسل فراگیران هر شرکت", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "ابتدا شرکت (کارفرما) را انتخاب کنید و فایل اکسل یا CSV نفرات آن شرکت را آپلود نمایید. نفرات شرکتی نیازی به ثبت شهریه فردی ندارند و با فاکتور شرکت تسویه می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (clients.isNotEmpty()) {
                        ExposedDropdownMenuBox(expanded = expExcelClient, onExpandedChange = { expExcelClient = it }) {
                            OutlinedTextField(
                                value = excelTargetClient?.name ?: "وارد کردن نام شرکت دلخواه",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("انتخاب شرکت / کارفرما") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expExcelClient) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = expExcelClient, onDismissRequest = { expExcelClient = false }) {
                                clients.forEach { cl ->
                                    DropdownMenuItem(
                                        text = { Text(cl.name) },
                                        onClick = {
                                            excelTargetClient = cl
                                            excelCustomCompany = ""
                                            expExcelClient = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("نام شرکت دلخواه (ثبت‌نشده در فهرست)") },
                                    onClick = {
                                        excelTargetClient = null
                                        expExcelClient = false
                                    }
                                )
                            }
                        }
                    }
                    if (excelTargetClient == null) {
                        OutlinedTextField(
                            value = excelCustomCompany,
                            onValueChange = { excelCustomCompany = it },
                            label = { Text("نام شرکت / کارفرما") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedButton(
                        enabled = resolvedExcelCompany.isNotBlank(),
                        onClick = {
                            ExcelHelper.exportAttendeeSampleXlsx(
                                context = context,
                                courseTitle = course.title,
                                targetCompanyName = resolvedExcelCompany,
                                workspaceName = workspace.name
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("download_sample_excel_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (resolvedExcelCompany.isNotBlank()) {
                                "دانلود نمونه اکسل «$resolvedExcelCompany» (XLSX)"
                            } else {
                                "دانلود فایل نمونه اکسل (XLSX)"
                            }
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            "نکته: برای ثبت فراگیر آزاد نیازی به فایل اکسل نیست؛ نفرات آزاد را مستقیماً از دکمه «افزودن فراگیر» همراه با مبلغ شهریه ثبت کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = resolvedExcelCompany.isNotBlank(),
                    onClick = {
                        showCompanyExcelDialog = false
                        importLauncher.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            )
                        )
                    }
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("انتخاب فایل اکسل")
                }
            },
            dismissButton = { OutlinedButton(onClick = { showCompanyExcelDialog = false }) { Text("بستن") } }
        )
    }

    if (showEditInstructor && viewModel.canCreateOrManageCourses) {
        val instOptions = remember(staff, course.instructorId) {
            StaffSelector.instructorsForCourses(staff, preserveSelectedId = course.instructorId)
        }
        val currentMissing = course.instructorId.isNotBlank() && staff.none { it.id == course.instructorId }
        var pickedInst by remember(instOptions, course.instructorId) {
            mutableStateOf(
                when {
                    course.instructorId.isNotBlank() -> instOptions.firstOrNull { it.id == course.instructorId }
                    else -> instOptions.firstOrNull()
                }
            )
        }
        var feeStr by remember(course.id, course.instructorFee) {
            mutableStateOf(if (course.instructorFee > 0.0) course.instructorFee.toLong().toString() else "0")
        }
        var expInstEdit by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEditInstructor = false },
            title = { Text("تغییر مدرس و حق‌التدریس دوره", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (instOptions.isNotEmpty()) {
                        val fieldLabel = pickedInst?.let { "${it.name} (${it.rolesLabelFa(compact = true)})" }
                            ?: if (currentMissing && course.instructorName.isNotBlank()) {
                                "${course.instructorName} (پرسنل حذف‌شده — انتخاب مدرس جدید)"
                            } else {
                                "انتخاب مدرس"
                            }
                        ExposedDropdownMenuBox(expanded = expInstEdit, onExpandedChange = { expInstEdit = it }) {
                            OutlinedTextField(
                                value = fieldLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("مدرس دوره") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expInstEdit) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = expInstEdit, onDismissRequest = { expInstEdit = false }) {
                                instOptions.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text("${st.name} (${st.rolesLabelFa(compact = true)})") },
                                        onClick = { pickedInst = st; expInstEdit = false }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "هیچ پرسنلی در فهرست فعلی نیست؛ نام فعلی مدرس (${course.instructorName.ifBlank { "-" }}) حفظ می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = feeStr,
                        onValueChange = { feeStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("حق‌التدریس مدرس (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val targetInst = pickedInst ?: if (course.instructorId.isNotBlank()) {
                        StaffMember(
                            id = course.instructorId,
                            uid = course.instructorUid,
                            name = course.instructorName,
                            signatureImageBase64 = course.instructorSignatureBase64
                        )
                    } else null
                    viewModel.updateCourseInstructor(
                        course = course,
                        instructor = targetInst,
                        instructorFee = ShamsiCalendar.parseAmount(feeStr)
                    )
                    showEditInstructor = false
                }) { Text("ذخیره") }
            },
            dismissButton = { OutlinedButton(onClick = { showEditInstructor = false }) { Text("انصراف") } }
        )
    }

    if (showAddAttendee && viewModel.canCreateOrManageCourses) {
        var name by remember { mutableStateOf("") }
        var nid by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var isFreelanceMode by remember(clients) { mutableStateOf(clients.isEmpty()) }
        var selectedAttClient by remember(clients) { mutableStateOf(clients.firstOrNull()) }
        var comp by remember { mutableStateOf("") }
        var expAttClient by remember { mutableStateOf(false) }
        var feeStr by remember { mutableStateOf("5000000") }
        var openInvoiceAfterAdd by remember { mutableStateOf(false) }
        val resolvedCompanyName = if (isFreelanceMode) "" else (selectedAttClient?.name ?: comp.trim())
        val canSubmitAdd = name.isNotBlank() && (isFreelanceMode || resolvedCompanyName.isNotBlank())

        AlertDialog(
            onDismissRequest = { showAddAttendee = false },
            title = { Text("افزودن فراگیر", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("نوع فراگیر:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = !isFreelanceMode,
                            onClick = {
                                isFreelanceMode = false
                                if (selectedAttClient == null && clients.isNotEmpty()) {
                                    selectedAttClient = clients.firstOrNull()
                                }
                            },
                            label = { Text("معرفی‌شده از شرکت") }
                        )
                        FilterChip(
                            selected = isFreelanceMode,
                            onClick = { isFreelanceMode = true },
                            label = { Text("فراگیر آزاد") }
                        )
                    }

                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nid, onValueChange = { nid = it }, label = { Text("کد ملی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره موبایل (جهت پیامک/شبکه‌ها)") }, placeholder = { Text("09123456789") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())

                    if (!isFreelanceMode) {
                        if (clients.isNotEmpty()) {
                            ExposedDropdownMenuBox(expanded = expAttClient, onExpandedChange = { expAttClient = it }) {
                                OutlinedTextField(
                                    value = selectedAttClient?.name ?: "نام دلخواه شرکت",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("انتخاب کارفرما / شرکت") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAttClient) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = expAttClient, onDismissRequest = { expAttClient = false }) {
                                    clients.forEach { cl ->
                                        DropdownMenuItem(
                                            text = { Text(cl.name) },
                                            onClick = {
                                                selectedAttClient = cl
                                                comp = ""
                                                expAttClient = false
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("سایر / نام دلخواه شرکت") },
                                        onClick = {
                                            selectedAttClient = null
                                            expAttClient = false
                                        }
                                    )
                                }
                            }
                        }
                        if (selectedAttClient == null) {
                            OutlinedTextField(value = comp, onValueChange = { comp = it }, label = { Text("نام شرکت / کارفرما") }, modifier = Modifier.fillMaxWidth())
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                "شهریه نفرات شرکتی از طریق فاکتور شرکت محاسبه و تسویه می‌شود و نیازی به درج شهریه فردی نیست.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = feeStr,
                            onValueChange = { feeStr = ShamsiCalendar.stripNumericSeparators(it) },
                            label = { Text("شهریه فراگیر آزاد (ریال)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = ThousandSeparatorVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (viewModel.canCreateOrManageCourses) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = openInvoiceAfterAdd, onCheckedChange = { openInvoiceAfterAdd = it })
                                Text("بلافاصله پیش‌فاکتور این فراگیر باز شود", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSubmitAdd,
                    onClick = {
                        val att = CourseAttendee(
                            attendeeId = UUID.randomUUID().toString().take(8),
                            name = name.trim(),
                            nationalId = ExamMessagingHelper.normalizeNationalId(nid),
                            phone = ExamMessagingHelper.normalizePhone(phone),
                            clientId = if (isFreelanceMode) "" else selectedAttClient?.id.orEmpty(),
                            clientName = if (isFreelanceMode) "" else resolvedCompanyName,
                            tuitionFee = if (isFreelanceMode) ShamsiCalendar.parseAmount(feeStr) else 0.0
                        )
                        viewModel.updateCourseAttendeesAndIssueCert(course, course.attendees + att)
                        showAddAttendee = false
                        if (isFreelanceMode && openInvoiceAfterAdd && viewModel.canCreateOrManageCourses) {
                            editingPartyInvoice = null
                            preselectedInvoiceAttendee = att
                            showPartyInvoiceEditor = true
                        }
                    }
                ) { Text("ثبت") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddAttendee = false }) { Text("انصراف") } }
        )
    }

    editAttendee?.let { target ->
        var nameStr by remember(target.attendeeId) { mutableStateOf(target.name) }
        var nidStr by remember(target.attendeeId) { mutableStateOf(target.nationalId) }
        var phoneStr by remember(target.attendeeId) { mutableStateOf(target.phone) }
        var isEditFreelance by remember(target.attendeeId) { mutableStateOf(target.isFreelance()) }
        var selectedEditClient by remember(target.attendeeId, clients) {
            mutableStateOf(
                clients.firstOrNull {
                    (target.clientId.isNotBlank() && it.id == target.clientId) ||
                        (target.clientName.isNotBlank() && it.name.trim().equals(target.clientName.trim(), true))
                }
            )
        }
        var compStr by remember(target.attendeeId) { mutableStateOf(target.clientName) }
        var expEditClient by remember { mutableStateOf(false) }
        var feeStr by remember(target.attendeeId) {
            mutableStateOf(
                target.tuitionFee.toLong().takeIf { it > 0L }?.toString() ?: "5000000"
            )
        }
        var theoryStr by remember(target.attendeeId) { mutableStateOf(target.theoryScore.toInt().toString()) }
        var practicalStr by remember(target.attendeeId) { mutableStateOf(target.practicalScore.toInt().toString()) }
        var feePaid by remember(target.attendeeId) { mutableStateOf(course.isAttendeeSettled(target)) }
        val resolvedEditComp = if (isEditFreelance) "" else (selectedEditClient?.name ?: compStr.trim())

        AlertDialog(
            onDismissRequest = { editAttendee = null },
            title = {
                Text(
                    if (viewModel.canCreateOrManageCourses) "مشخصات، نمرات و مالی — ${target.name}"
                    else "ویرایش نمره — ${target.name}"
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (viewModel.canCreateOrManageCourses) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = !isEditFreelance,
                                onClick = {
                                    isEditFreelance = false
                                    if (selectedEditClient == null && compStr.isBlank() && clients.isNotEmpty()) {
                                        selectedEditClient = clients.firstOrNull()
                                    }
                                },
                                label = { Text("معرفی‌شده از شرکت") }
                            )
                            FilterChip(
                                selected = isEditFreelance,
                                onClick = { isEditFreelance = true },
                                label = { Text("فراگیر آزاد") }
                            )
                        }
                        OutlinedTextField(value = nameStr, onValueChange = { nameStr = it }, label = { Text("نام و نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nidStr, onValueChange = { nidStr = it }, label = { Text("کد ملی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phoneStr, onValueChange = { phoneStr = it }, label = { Text("شماره موبایل فراگیر") }, placeholder = { Text("09123456789") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        if (!isEditFreelance) {
                            if (clients.isNotEmpty()) {
                                ExposedDropdownMenuBox(expanded = expEditClient, onExpandedChange = { expEditClient = it }) {
                                    OutlinedTextField(
                                        value = selectedEditClient?.name ?: "نام دلخواه شرکت",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("کارفرما / شرکت") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expEditClient) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(expanded = expEditClient, onDismissRequest = { expEditClient = false }) {
                                        clients.forEach { cl ->
                                            DropdownMenuItem(
                                                text = { Text(cl.name) },
                                                onClick = {
                                                    selectedEditClient = cl
                                                    compStr = cl.name
                                                    expEditClient = false
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("سایر / نام دلخواه شرکت") },
                                            onClick = {
                                                selectedEditClient = null
                                                compStr = ""
                                                expEditClient = false
                                            }
                                        )
                                    }
                                }
                            }
                            if (selectedEditClient == null) {
                                OutlinedTextField(value = compStr, onValueChange = { compStr = it }, label = { Text("نام شرکت / کارفرما") }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = theoryStr, onValueChange = { theoryStr = it }, label = { Text("نمره نظری (۰-۱۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = practicalStr, onValueChange = { practicalStr = it }, label = { Text("نمره عملی (۰-۱۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    if (viewModel.canCreateOrManageCourses) {
                        if (isEditFreelance) {
                            OutlinedTextField(
                                value = feeStr,
                                onValueChange = { feeStr = ShamsiCalendar.stripNumericSeparators(it) },
                                label = { Text("شهریه فردی فراگیر آزاد (ریال)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                visualTransformation = ThousandSeparatorVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = feePaid, onCheckedChange = { feePaid = it })
                                Text("شهریه فراگیر آزاد تسویه شده است")
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    "شهریه نفرات شرکتی در فاکتور شرکت منظور می‌شود. پس از دریافت مبلغ فاکتور شرکت، وضعیت نفرات به‌طور خودکار تسویه می‌گردد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = feePaid, onCheckedChange = { feePaid = it })
                                Text("تأیید تسویه از طریق فاکتور شرکت", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = if (viewModel.canCreateOrManageCourses) {
                        nameStr.isNotBlank() && (isEditFreelance || resolvedEditComp.isNotBlank())
                    } else true,
                    onClick = {
                        val parsedTheory = ShamsiCalendar.parseDoubleOrNull(theoryStr) ?: target.theoryScore
                        val parsedPractical = ShamsiCalendar.parseDoubleOrNull(practicalStr) ?: target.practicalScore
                        if (viewModel.canCreateOrManageCourses) {
                            viewModel.updateAttendeeFullDetails(
                                course = course,
                                attendeeId = target.attendeeId,
                                name = nameStr,
                                nationalId = nidStr,
                                client = if (isEditFreelance) null else selectedEditClient,
                                customClientName = if (isEditFreelance) "" else resolvedEditComp,
                                phone = phoneStr,
                                tuitionFee = if (isEditFreelance) ShamsiCalendar.parseAmount(feeStr) else 0.0,
                                theoryScore = parsedTheory,
                                practicalScore = parsedPractical,
                                feePaid = feePaid
                            )
                        } else {
                            viewModel.updateAttendeeScoresOnly(
                                course = course,
                                attendeeId = target.attendeeId,
                                theoryScore = parsedTheory,
                                practicalScore = parsedPractical
                            )
                        }
                        editAttendee = null
                    }
                ) { Text("ذخیره") }
            },
            dismissButton = { OutlinedButton(onClick = { editAttendee = null }) { Text("انصراف") } }
        )
    }

    if (showAddExpense && viewModel.canCreateOrManageCourses) {
        var expTitle by remember { mutableStateOf("") }
        var expAmt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddExpense = false },
            title = { Text("ثبت هزینه برگزاری دوره") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("شرح هزینه (سالن / پذیرایی / جزوه)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = expAmt, onValueChange = { expAmt = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = expTitle.isNotBlank() && ShamsiCalendar.parseAmount(expAmt) > 0,
                    onClick = {
                        viewModel.addCourseExpense(course, expTitle.trim(), ShamsiCalendar.parseAmount(expAmt))
                        showAddExpense = false
                    }
                ) { Text("ثبت و صدور سند") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddExpense = false }) { Text("انصراف") } }
        )
    }

    if (viewModel.canCreateOrManageCourses) {
        deleteAttendeeTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteAttendeeTarget = null },
                title = { Text("حذف فراگیر") },
                text = { Text("آیا «${target.name}» از فهرست فراگیران این دوره حذف شود؟") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                        onClick = {
                            viewModel.updateCourseAttendeesAndIssueCert(
                                course,
                                course.attendees.filterNot { it.attendeeId == target.attendeeId }
                            )
                            deleteAttendeeTarget = null
                        }
                    ) { Text("حذف") }
                },
                dismissButton = { TextButton(onClick = { deleteAttendeeTarget = null }) { Text("انصراف") } }
            )
        }
    }

    if (showDeleteCourseConfirm && viewModel.isAdmin) {
        AlertDialog(
            onDismissRequest = { showDeleteCourseConfirm = false },
            title = { Text("حذف دوره آموزشی") },
            text = { Text("آیا از حذف دائمی دوره «${course.title}» مطمئن هستید؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                    onClick = {
                        showDeleteCourseConfirm = false
                        viewModel.deleteCourse(course, onDismiss)
                    }
                ) { Text("حذف دائمی") }
            },
            dismissButton = { TextButton(onClick = { showDeleteCourseConfirm = false }) { Text("انصراف") } }
        )
    }

    if (showLayoutEditor && viewModel.canCreateOrManageCourses) {
        CertificateLayoutEditorDialog(
            workspace = workspace,
            course = course,
            useDigitalStamp = useDigitalStampOnExport,
            instructorSigBase64 = instructorSigBase64,
            isAdmin = viewModel.isAdmin,
            onDismiss = { showLayoutEditor = false },
            onSaveCourseLayout = { newStyle, layoutJson, courseInstructorSig ->
                viewModel.updateCourseCertLayout(course, newStyle, layoutJson, courseInstructorSig)
                showLayoutEditor = false
            },
            onSaveWorkspaceDefault = { layoutJson ->
                viewModel.saveWorkspaceDefaultCertLayout(layoutJson)
            },
            onSaveWorkspaceSeals = { stampB64, dirSigB64, techName, techSigB64 ->
                viewModel.saveWorkspaceCertificateSeals(stampB64, dirSigB64, techName, techSigB64)
            }
        )
    }

    if (showInvoiceLayoutEditor && (viewModel.canManageServicesAndSettings || viewModel.canManageCaseFinance)) {
        InvoiceLayoutEditorDialog(
            workspace = workspace,
            initialScope = sealEditorInitialScope,
            isProforma = course.allInvoices().none { it.invoiceStage >= 1 },
            expertDigitalSigBase64 = instructorSigBase64,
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

    if (showExamManager && viewModel.canCreateOrManageCourses) {
        CourseExamManagerDialog(
            viewModel = viewModel,
            workspace = workspace,
            course = course,
            publicExams = publicExams,
            onDismiss = { showExamManager = false }
        )
    }

    if (showFeeSplitDialog && viewModel.canCreateOrManageCourses) {
        CourseFeeSplitDialog(
            workspace = workspace,
            course = course,
            clients = clients,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showFeeSplitDialog = false },
            onApplySplit = { allocs, prefix, pfUntil, due, terms, note ->
                viewModel.applyCourseFeeSplitInvoices(
                    course = course,
                    allocations = allocs,
                    lineDescriptionPrefix = prefix,
                    pfUntilShamsi = pfUntil,
                    invoiceDueShamsi = due,
                    paymentTerms = terms,
                    financialNote = note
                )
                showFeeSplitDialog = false
            }
        )
    }

    if (showPartyInvoiceEditor && viewModel.canCreateOrManageCourses) {
        CoursePartyInvoiceEditorDialog(
            workspace = workspace,
            course = course,
            clients = clients,
            existingInvoice = editingPartyInvoice,
            defaultDate = viewModel.effectiveDateShamsi(),
            preselectedAttendee = preselectedInvoiceAttendee,
            onDismiss = {
                showPartyInvoiceEditor = false
                editingPartyInvoice = null
                preselectedInvoiceAttendee = null
            },
            onSave = { pType, selectedClient, attendeeId, partyName, nid, phone, items, discount, po, terms, pfUntil, invDue, note ->
                viewModel.saveCoursePartyInvoice(
                    course = course,
                    existingInvoiceId = editingPartyInvoice?.id,
                    partyType = pType,
                    client = selectedClient,
                    attendeeId = attendeeId,
                    partyName = partyName,
                    nationalId = nid,
                    phone = phone,
                    lineItems = items,
                    discount = discount,
                    poNumber = po,
                    paymentTerms = terms,
                    pfUntilShamsi = pfUntil,
                    invoiceDueShamsi = invDue,
                    financialNote = note
                )
                showPartyInvoiceEditor = false
                editingPartyInvoice = null
                preselectedInvoiceAttendee = null
            }
        )
    }

    if (viewModel.canCreateOrManageCourses) {
        paymentTargetInvoice?.let { inv ->
            CoursePartyPaymentDialog(
                invoice = inv,
                onDismiss = { paymentTargetInvoice = null },
                onSave = { amount, method, refNo, autoMarkPaid ->
                    viewModel.recordCoursePartyPayment(
                        course = course,
                        invoiceId = inv.id,
                        amount = amount,
                        method = method,
                        refNo = refNo,
                        autoMarkLinkedAttendeesPaid = autoMarkPaid
                    )
                    paymentTargetInvoice = null
                }
            )
        }

        voidPaymentTarget?.let { (inv, idx) ->
            val target = inv.payments.getOrNull(idx)
            AlertDialog(
                onDismissRequest = { voidPaymentTarget = null },
                title = { Text("ابطال دریافت وجه — ${inv.partyName}") },
                text = {
                    Text(
                        if (target != null) "آیا دریافت ${ShamsiCalendar.formatRial(target.amount)} (${target.method}) با ثبت سند برگشتی در دفتر روزنامه ابطال شود؟"
                        else "آیا این دریافت ابطال شود؟"
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                        onClick = {
                            viewModel.voidCoursePartyPayment(course, inv.id, idx)
                            voidPaymentTarget = null
                        }
                    ) { Text("ابطال دریافت") }
                },
                dismissButton = { TextButton(onClick = { voidPaymentTarget = null }) { Text("انصراف") } }
            )
        }

        revertTargetInvoice?.let { inv ->
            AlertDialog(
                onDismissRequest = { revertTargetInvoice = null },
                title = { Text("برگشت فاکتور «${inv.partyName}» به پیش‌فاکتور") },
                text = {
                    Text(
                        if (inv.paidAmount > 0.0) {
                            "برای این فاکتور دریافت وجه ثبت شده است. ابتدا دریافت‌های ثبت‌شده آن را ابطال کنید و سپس فاکتور را برگردانید."
                        } else {
                            "آیا فاکتور رسمی ${inv.invoiceNo} با صدور سند برگشتی در دفتر روزنامه به مرحله پیش‌فاکتور برگردد؟"
                        }
                    )
                },
                confirmButton = {
                    if (inv.paidAmount <= 0.0) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                            onClick = {
                                viewModel.revertCoursePartyInvoiceToProforma(course, inv.id)
                                revertTargetInvoice = null
                            }
                        ) { Text("تأیید برگشت") }
                    }
                },
                dismissButton = { TextButton(onClick = { revertTargetInvoice = null }) { Text("بستن") } }
            )
        }

        deleteDraftTarget?.let { inv ->
            AlertDialog(
                onDismissRequest = { deleteDraftTarget = null },
                title = { Text("حذف پیش‌فاکتور") },
                text = { Text("آیا پیش‌فاکتور ${inv.invoiceNo} مربوط به «${inv.partyName}» حذف شود؟") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                        onClick = {
                            viewModel.deleteCoursePartyInvoice(course, inv.id)
                            deleteDraftTarget = null
                        }
                    ) { Text("حذف پیش‌فاکتور") }
                },
                dismissButton = { TextButton(onClick = { deleteDraftTarget = null }) { Text("انصراف") } }
            )
        }
    }

    if (showLinkContractDialog && viewModel.canCreateOrManageCourses) {
        var pickedId by remember(course.contractId, contracts) {
            mutableStateOf(course.contractId.ifBlank { contracts.firstOrNull()?.id.orEmpty() })
        }
        var expCnt by remember { mutableStateOf(false) }
        val pickedContract = contracts.firstOrNull { it.id == pickedId }
        AlertDialog(
            onDismissRequest = { showLinkContractDialog = false },
            title = { Text("اتصال دوره آموزشی به پیمان", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "پیمان مورد نظر را برای اتصال به دوره «${course.title}» انتخاب کنید. هزینه‌ها و حق‌التدریس این دوره در گزارش سود و زیان پیمان لحاظ خواهد شد.",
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
                        viewModel.linkCourseToContract(course, pickedContract)
                        showLinkContractDialog = false
                    }
                ) { Text("ثبت اتصال") }
            },
            dismissButton = { OutlinedButton(onClick = { showLinkContractDialog = false }) { Text("انصراف") } }
        )
    }

    if (showConvertToContractDialog && viewModel.canCreateOrManageCourses) {
        var setadNo by remember { mutableStateOf("") }
        val matchedClient = remember(course.clientId, course.clientName, clients) {
            clients.firstOrNull {
                (course.clientId.isNotBlank() && it.id == course.clientId) ||
                    (course.clientName.isNotBlank() && it.name.trim().equals(course.clientName.trim(), true))
            }
        }
        AlertDialog(
            onDismissRequest = { showConvertToContractDialog = false },
            title = { Text("تبدیل دوره به پیمان آموزشی (ستاد)", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "یک پیمان آموزشی با مشخصات دوره «${course.title}» ایجاد شده و به‌طور خودکار به این دوره متصل می‌گردد.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = setadNo,
                        onValueChange = { setadNo = it },
                        label = { Text("شماره مناقصه / نیاز سامانه ستاد (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("convert_course_setad_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createContractFromCourse(course, matchedClient, setadNo) { newCid ->
                            if (viewModel.canAccessContracting) {
                                onNavigateToContract(newCid)
                            }
                        }
                        showConvertToContractDialog = false
                    },
                    modifier = Modifier.testTag("confirm_convert_course_contract_button")
                ) { Text("ایجاد و اتصال پیمان") }
            },
            dismissButton = { OutlinedButton(onClick = { showConvertToContractDialog = false }) { Text("انصراف") } }
        )
    }
}

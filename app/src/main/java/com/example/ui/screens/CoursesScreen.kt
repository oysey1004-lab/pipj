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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Client
import com.example.model.CourseAttendee
import com.example.model.CourseStatus
import com.example.model.LineItem
import com.example.model.PublicExam
import com.example.model.StaffMember
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.nextCourseSequence
import com.example.ui.components.CertificateLayoutEditorDialog
import com.example.ui.components.CourseExamManagerDialog
import com.example.ui.components.DraftLineItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoiceLayoutEditorDialog
import com.example.ui.components.InvoiceLineItemsEditor
import com.example.ui.components.InvoiceLineItemsPreviewList
import com.example.ui.components.QuickLinePreset
import com.example.ui.components.ShamsiDateField
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import android.widget.Toast
import com.example.util.ExamMessagingHelper
import com.example.util.ExcelHelper
import com.example.util.PdfGenerator
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import java.util.UUID

@Composable
fun CoursesScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    courses: List<TrainingCourse>,
    publicExams: List<PublicExam> = emptyList(),
    clients: List<Client>,
    staff: List<StaffMember>
) {
    var showCreate by remember { mutableStateOf(false) }
    var selectedCourse by remember { mutableStateOf<TrainingCourse?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (viewModel.isFinanceUser || viewModel.userRole == com.example.model.UserRole.INSTRUCTOR) {
                FloatingActionButton(
                    onClick = { showCreate = true },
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
            if (courses.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "هنوز دوره آموزشی ثبت نشده",
                    subtitle = "دوره‌های عمومی یا چندکارفرمایی (کار در ارتفاع، HSE، ایمنی برق و...) را تعریف کنید، حضور و غیاب و نمره نظری/عملی بگیرید و گواهینامه QR صادر نمایید."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(courses, key = { it.id }) { crs ->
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
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "مدرس: ${crs.instructorName.ifBlank { "-" }}  |  مدت: ${crs.durationHours.toInt()} ساعت  |  فراگیران: ${crs.attendees.size} نفر"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (viewModel.isFinanceUser) {
                                    Text(
                                        "درآمد دوره: ${ShamsiCalendar.formatRial(crs.effectiveRevenue())}  |  سود خالص دوره: ${ShamsiCalendar.formatRial(crs.netProfit())}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (crs.netProfit() >= 0) PassEmerald else FailCrimson
                                    )
                                    if (crs.invoiceTotalAmount() > 0.0) {
                                        val invKind = if (crs.invoiceStage >= 1) "فاکتور رسمی" else "پیش‌فاکتور"
                                        Text(
                                            ShamsiCalendar.toPersianDigits(
                                                "$invKind ${crs.invoiceNo.ifBlank { crs.courseCode }}: ${ShamsiCalendar.formatRial(crs.invoiceTotalAmount())} | مانده: ${ShamsiCalendar.formatRial(crs.invoiceBalanceDue())}"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (crs.invoiceBalanceDue() > 0) AmberSecondary else PassEmerald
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

    if (showCreate) {
        CreateCourseDialog(
            staff = staff,
            existingCourses = courses,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showCreate = false },
            onSave = { crs ->
                viewModel.saveCourse(crs)
                showCreate = false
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
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (TrainingCourse) -> Unit
) {
    val yr = ShamsiCalendar.currentShamsiYear()
    var title by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("TRN-$yr-${nextCourseSequence(existingCourses, yr)}") }
    var hoursStr by remember { mutableStateOf("16") }
    var period by remember { mutableStateOf(defaultDate) }
    var location by remember { mutableStateOf("سالن آموزش شرکت پرهام") }
    var instructor by remember(staff) { mutableStateOf(staff.firstOrNull()) }
    var minScoreStr by remember { mutableStateOf("70") }
    var maxAbsStr by remember { mutableStateOf("1") }
    var sessionsStr by remember { mutableStateOf("2") }
    var instructorFeeStr by remember { mutableStateOf("0") }
    var requirePayment by remember { mutableStateOf(true) }
    var templateStyle by remember { mutableStateOf("BLACK_GOLD") }
    var expInst by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعریف دوره آموزشی ایمنی", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

                if (staff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expInst, onExpandedChange = { expInst = it }) {
                        OutlinedTextField(
                            value = instructor?.name ?: "انتخاب مدرس",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("مدرس دوره") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expInst) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expInst, onDismissRequest = { expInst = false }) {
                            staff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { instructor = st; expInst = false })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minScoreStr, onValueChange = { minScoreStr = it }, label = { Text("حد نصاب نمره") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxAbsStr, onValueChange = { maxAbsStr = it }, label = { Text("حداکثر غیبت") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = instructorFeeStr, onValueChange = { instructorFeeStr = it }, label = { Text("حق‌التدریس مدرس (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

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
                enabled = title.isNotBlank() && code.isNotBlank(),
                onClick = {
                    val totSess = ShamsiCalendar.parseIntOrNull(sessionsStr)?.coerceIn(1, 30) ?: 2
                    onSave(
                        TrainingCourse(
                            courseCode = code.trim(),
                            title = title.trim(),
                            durationHours = ShamsiCalendar.parseDoubleOrNull(hoursStr) ?: 8.0,
                            periodShamsi = period,
                            location = location,
                            instructorId = instructor?.id.orEmpty(),
                            instructorUid = instructor?.uid.orEmpty(),
                            instructorName = instructor?.name.orEmpty(),
                            minPassingScore = ShamsiCalendar.parseDoubleOrNull(minScoreStr) ?: 70.0,
                            maxAbsences = ShamsiCalendar.parseIntOrNull(maxAbsStr) ?: 1,
                            totalSessions = totSess,
                            sessionDates = (1..totSess).map { "جلسه $it" },
                            instructorFee = ShamsiCalendar.parseAmount(instructorFeeStr),
                            requirePaymentForCert = requirePayment,
                            templateStyle = templateStyle,
                            status = CourseStatus.ONGOING.name
                        )
                    )
                }
            ) { Text("ایجاد دوره") }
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
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    var showAddAttendee by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }
    var editAttendee by remember { mutableStateOf<CourseAttendee?>(null) }
    var deleteAttendeeTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var showDeleteCourseConfirm by remember { mutableStateOf(false) }
    var showLayoutEditor by remember { mutableStateOf(false) }
    var showExamManager by remember { mutableStateOf(false) }
    var showInvoiceEditor by remember { mutableStateOf(false) }
    var showInvoiceLayoutEditor by remember { mutableStateOf(false) }
    var showInvoicePaymentDialog by remember { mutableStateOf(false) }
    var voidPaymentIdx by remember { mutableStateOf<Int?>(null) }
    var showRevertInvoiceConfirm by remember { mutableStateOf(false) }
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
            val imported = ExcelHelper.importAttendeesFromUri(context, uri, 5_000_000.0)
            if (imported.isNotEmpty()) {
                viewModel.updateCourseAttendeesAndIssueCert(course, course.attendees + imported)
                val withMobile = imported.count { it.phone.isNotBlank() }
                Toast.makeText(
                    context,
                    ShamsiCalendar.toPersianDigits("${imported.size} فراگیر وارد شد ($withMobile نفر دارای شماره موبایل)."),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(context, "ردیف معتبری در فایل اکسل یا CSV یافت نشد.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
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
                    .consumeWindowInsets(padding)
                    .imePadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Course P&L, Template Style & Actions
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (viewModel.isFinanceUser) {
                                Text("گزارش مالی و سودآوری دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("جمع شهریه فراگیران: ${ShamsiCalendar.formatRial(course.totalTuition())} (وصول‌شده فراگیران: ${ShamsiCalendar.formatRial(course.collectedTuition())})")
                                if (course.invoiceStage >= 1 && course.invoiceTotalAmount() > 0.0) {
                                    Text("مبلغ خالص فاکتور رسمی دوره: ${ShamsiCalendar.formatRial(course.netAmount)} (وصول‌شده فاکتور: ${ShamsiCalendar.formatRial(course.paidAmount)})")
                                }
                                Text("حق‌التدریس + هزینه‌های برگزاری: ${ShamsiCalendar.formatRial(course.totalExpenses())}")
                                Text(
                                    "سود خالص دوره: ${ShamsiCalendar.formatRial(course.netProfit())}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (course.netProfit() >= 0) PassEmerald else FailCrimson
                                )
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
                                Button(onClick = { showAddAttendee = true }, modifier = Modifier.weight(1f).widthIn(min = 135.dp)) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("افزودن فراگیر")
                                }
                                OutlinedButton(
                                    onClick = {
                                        importLauncher.launch(
                                            arrayOf(
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).widthIn(min = 135.dp)
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ورود از Excel/CSV")
                                }
                            }
                            OutlinedButton(
                                onClick = { ExcelHelper.exportAttendeeSampleXlsx(context, course.title) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("download_sample_excel_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("دانلود فایل نمونه اکسل بارگذاری نفرات (XLSX)")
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
                                        PdfGenerator.exportBatchCertificatesPdf(
                                            context = context,
                                            workspace = workspace,
                                            course = course,
                                            attendees = course.attendees,
                                            useDigitalStamp = useDigitalStampOnExport,
                                            instructorSigBase64 = instructorSigBase64
                                        )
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
                                    PdfGenerator.exportCourseRosterPdf(
                                        context = context,
                                        workspace = workspace,
                                        course = course,
                                        useDigitalStamp = useDigitalStampOnExport,
                                        instructorSigBase64 = instructorSigBase64
                                    )
                                },
                                enabled = course.attendees.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("چاپ PDF صورتجلسه حضور و نمرات دوره")
                            }
                            if (viewModel.isFinanceUser) {
                                OutlinedButton(onClick = { showAddExpense = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ثبت هزینه سالن / پذیرایی / جزوه")
                                }
                            }
                        }
                    }
                }

                // Course Proforma & Official Invoicing Section (Finance Users)
                if (viewModel.isFinanceUser) {
                    item {
                        val linkedClient = clients.firstOrNull {
                            (course.clientId.isNotBlank() && it.id == course.clientId) ||
                                (course.clientName.isNotBlank() && it.name == course.clientName)
                        }
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("پیش‌فاکتور و فاکتور رسمی دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Surface(
                                        color = if (course.invoiceStage >= 1) PassEmerald.copy(alpha = 0.16f) else AmberSecondary.copy(alpha = 0.16f),
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            when {
                                                course.invoiceStage >= 1 -> "فاکتور رسمی"
                                                course.lineItems.isNotEmpty() -> "پیش‌فاکتور"
                                                else -> "تنظیم‌نشده"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (course.invoiceStage >= 1) PassEmerald else AmberSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (course.lineItems.isNotEmpty() || course.invoiceTotalAmount() > 0.0) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "شماره: ${course.invoiceNo.ifBlank { "TRN-INV-${course.courseCode}" }}  |  کارفرما / طرف حساب: ${course.clientName.ifBlank { "متقاضیان دوره" }}"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    InvoiceLineItemsPreviewList(
                                        lineItems = course.lineItems,
                                        vatPercent = workspace.vatPercent,
                                        discount = course.discount,
                                        subTotal = course.subTotal,
                                        netAmount = course.netAmount,
                                        vatAmount = course.vatAmount,
                                        paidAmount = course.paidAmount,
                                        poNumber = course.poNumber,
                                        paymentTerms = course.paymentTerms,
                                        pfUntilShamsi = course.pfUntilShamsi,
                                        invoiceDateShamsi = course.invoiceDateShamsi,
                                        invoiceDueShamsi = course.invoiceDueShamsi,
                                        financialNote = course.financialNote
                                    )
                                    if (course.payments.isNotEmpty()) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text("سوابق دریافت وجه فاکتور دوره:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        course.payments.forEachIndexed { idx, pay ->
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
                                } else {
                                    Text(
                                        "برای صدور پیش‌فاکتور یا فاکتور رسمی با ستون‌های تعداد، واحد، تخفیف، شماره سفارش و مالیات ارزش افزوده قابل تیک زدن، اقلام دوره را تنظیم کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (course.invoiceStage == 0) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { showInvoiceEditor = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .widthIn(min = 135.dp)
                                                .testTag("edit_course_invoice_button")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (course.lineItems.isEmpty()) "تنظیم پیش‌فاکتور" else "ویرایش اقلام")
                                        }
                                        if (course.lineItems.isNotEmpty() && course.invoiceTotalAmount() > 0.0) {
                                            Button(
                                                onClick = { viewModel.confirmAndInvoiceCourse(course) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .widthIn(min = 135.dp)
                                                    .testTag("confirm_course_invoice_button")
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تأیید و صدور فاکتور")
                                            }
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { showInvoicePaymentDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("record_course_payment_button")
                                    ) {
                                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("ثبت دریافت وجه فاکتور دوره")
                                    }
                                    OutlinedButton(
                                        onClick = { showRevertInvoiceConfirm = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("برگشت به پیش‌فاکتور (صدور سند معکوس)")
                                    }
                                }

                                if (course.lineItems.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            PdfGenerator.exportCourseInvoicePdf(
                                                context = context,
                                                workspace = workspace,
                                                course = course,
                                                client = linkedClient,
                                                useDigitalStamp = useDigitalStampOnExport,
                                                instructorSigBase64 = instructorSigBase64
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("export_course_invoice_pdf_button")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (course.invoiceStage >= 1) "چاپ PDF فاکتور رسمی دوره"
                                            else "چاپ PDF پیش‌فاکتور دوره"
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showInvoiceLayoutEditor = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_course_invoice_layout_editor_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تنظیم و جابجایی مهر و امضای پیش‌فاکتور و فاکتور")
                                }
                            }
                        }
                    }
                }

                if (course.attendees.isNotEmpty()) {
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
                    val lockedReason = when {
                        abs > course.maxAbsences -> "غیبت بیش از حد مجاز ($abs)"
                        score < course.minPassingScore -> "نمره کل (${score.toInt()}) زیر حد نصاب"
                        course.requirePaymentForCert && !att.feePaid -> "شهریه تسویه نشده"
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
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "کد ملی: ${att.nationalId.ifBlank { "-" }} • شرکت: ${att.clientName.ifBlank { "آزاد" }}" +
                                                if (att.phone.isNotBlank()) " • موبایل: ${att.phone}" else ""
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = { editAttendee = att }) { Text("نمره / مالی") }
                                    if (viewModel.isFinanceUser) {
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
                                        onClick = {
                                            val updatedMap = att.attendanceBySession.toMutableMap().apply { put(key, !present) }
                                            val newList = course.attendees.map {
                                                if (it.attendeeId == att.attendeeId) it.copy(attendanceBySession = updatedMap) else it
                                            }
                                            viewModel.updateCourseAttendeesAndIssueCert(course, newList)
                                        },
                                        label = { Text(ShamsiCalendar.toPersianDigits("ج$sessIdx")) }
                                    )
                                }
                            }

                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    "نظری: ${att.theoryScore.toInt()} | عملی: ${att.practicalScore.toInt()} | میانگین: ${score.toInt()} | شهریه: ${ShamsiCalendar.formatRial(att.tuitionFee)} (${if (att.feePaid) "تسویه ✓" else "بدهکار"})"
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )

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
                                            PdfGenerator.exportCourseCertificatePdf(
                                                context = context,
                                                workspace = workspace,
                                                course = course,
                                                attendee = att,
                                                useDigitalStamp = useDigitalStampOnExport,
                                                instructorSigBase64 = instructorSigBase64
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF گواهینامه (${att.certNo})")
                                    }
                                } else {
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

    if (showAddAttendee) {
        var name by remember { mutableStateOf("") }
        var nid by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var comp by remember { mutableStateOf(clients.firstOrNull()?.name.orEmpty()) }
        var feeStr by remember { mutableStateOf("5000000") }
        AlertDialog(
            onDismissRequest = { showAddAttendee = false },
            title = { Text("افزودن فراگیر") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nid, onValueChange = { nid = it }, label = { Text("کد ملی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره موبایل (جهت پیامک/شبکه‌ها)") }, placeholder = { Text("09123456789") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = comp, onValueChange = { comp = it }, label = { Text("شرکت / کارفرما") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = feeStr, onValueChange = { feeStr = it }, label = { Text("شهریه (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val att = CourseAttendee(
                            attendeeId = UUID.randomUUID().toString().take(8),
                            name = name.trim(),
                            nationalId = ShamsiCalendar.toLatinDigits(nid.trim()),
                            phone = ExamMessagingHelper.normalizePhone(phone),
                            clientName = comp.trim(),
                            tuitionFee = ShamsiCalendar.parseAmount(feeStr)
                        )
                        viewModel.updateCourseAttendeesAndIssueCert(course, course.attendees + att)
                        showAddAttendee = false
                    }
                ) { Text("ثبت") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddAttendee = false }) { Text("انصراف") } }
        )
    }

    editAttendee?.let { target ->
        var phoneStr by remember(target.attendeeId) { mutableStateOf(target.phone) }
        var theoryStr by remember(target.attendeeId) { mutableStateOf(target.theoryScore.toInt().toString()) }
        var practicalStr by remember(target.attendeeId) { mutableStateOf(target.practicalScore.toInt().toString()) }
        var feePaid by remember(target.attendeeId) { mutableStateOf(target.feePaid) }
        AlertDialog(
            onDismissRequest = { editAttendee = null },
            title = { Text("نمرات، موبایل و تسویه — ${target.name}") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = phoneStr, onValueChange = { phoneStr = it }, label = { Text("شماره موبایل فراگیر") }, placeholder = { Text("09123456789") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = theoryStr, onValueChange = { theoryStr = it }, label = { Text("نمره آزمون نظری (۰ تا ۱۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = practicalStr, onValueChange = { practicalStr = it }, label = { Text("نمره ارزیابی عملی (۰ تا ۱۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    if (viewModel.isFinanceUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = feePaid, onCheckedChange = { feePaid = it })
                            Text("شهریه تسویه شده است")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateAttendeeManualScores(
                        course = course,
                        attendeeId = target.attendeeId,
                        theoryScore = ShamsiCalendar.parseDoubleOrNull(theoryStr) ?: target.theoryScore,
                        practicalScore = ShamsiCalendar.parseDoubleOrNull(practicalStr) ?: target.practicalScore,
                        feePaid = feePaid,
                        phone = phoneStr
                    )
                    editAttendee = null
                }) { Text("ذخیره") }
            },
            dismissButton = { OutlinedButton(onClick = { editAttendee = null }) { Text("انصراف") } }
        )
    }

    if (showAddExpense) {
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
                    OutlinedTextField(value = expAmt, onValueChange = { expAmt = it }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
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

    if (showDeleteCourseConfirm) {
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

    if (showLayoutEditor) {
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

    if (showInvoiceLayoutEditor) {
        InvoiceLayoutEditorDialog(
            workspace = workspace,
            isProforma = course.invoiceStage == 0,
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

    if (showExamManager) {
        CourseExamManagerDialog(
            viewModel = viewModel,
            workspace = workspace,
            course = course,
            publicExams = publicExams,
            onDismiss = { showExamManager = false }
        )
    }

    if (showInvoiceEditor) {
        CourseInvoiceEditorDialog(
            workspace = workspace,
            course = course,
            clients = clients,
            defaultDate = viewModel.effectiveDateShamsi(),
            onDismiss = { showInvoiceEditor = false },
            onSave = { selectedClient, customName, items, discount, po, terms, pfUntil, invDue, note ->
                viewModel.saveCourseInvoice(
                    course = course,
                    client = selectedClient,
                    customClientName = customName,
                    lineItems = items,
                    discount = discount,
                    poNumber = po,
                    paymentTerms = terms,
                    pfUntilShamsi = pfUntil,
                    invoiceDueShamsi = invDue,
                    financialNote = note
                )
                showInvoiceEditor = false
            }
        )
    }

    if (showInvoicePaymentDialog) {
        CoursePaymentDialog(
            balance = course.invoiceBalanceDue(),
            onDismiss = { showInvoicePaymentDialog = false },
            onSave = { amount, method, refNo ->
                viewModel.recordCourseInvoicePayment(course, amount, method, refNo)
                showInvoicePaymentDialog = false
            }
        )
    }

    voidPaymentIdx?.let { idx ->
        val target = course.payments.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { voidPaymentIdx = null },
            title = { Text("ابطال دریافت وجه فاکتور دوره") },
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
                        viewModel.voidCourseInvoicePayment(course, idx)
                        voidPaymentIdx = null
                    }
                ) { Text("ابطال دریافت") }
            },
            dismissButton = { TextButton(onClick = { voidPaymentIdx = null }) { Text("انصراف") } }
        )
    }

    if (showRevertInvoiceConfirm) {
        AlertDialog(
            onDismissRequest = { showRevertInvoiceConfirm = false },
            title = { Text("برگشت فاکتور دوره به پیش‌فاکتور") },
            text = {
                Text(
                    if (course.paidAmount > 0.0) {
                        "برای این فاکتور دریافت وجه ثبت شده است. ابتدا دریافت‌های ثبت‌شده را ابطال کنید و سپس فاکتور را برگردانید."
                    } else {
                        "آیا فاکتور رسمی این دوره با صدور سند برگشتی در دفتر روزنامه به مرحله پیش‌فاکتور برگردد؟"
                    }
                )
            },
            confirmButton = {
                if (course.paidAmount <= 0.0) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                        onClick = {
                            viewModel.revertCourseInvoiceToProforma(course)
                            showRevertInvoiceConfirm = false
                        }
                    ) { Text("تأیید برگشت") }
                }
            },
            dismissButton = { TextButton(onClick = { showRevertInvoiceConfirm = false }) { Text("بستن") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseInvoiceEditorDialog(
    workspace: Workspace,
    course: TrainingCourse,
    clients: List<Client>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (Client?, String, List<LineItem>, Double, String, String, String, String, String) -> Unit
) {
    var selectedClient by remember(course.id, clients) {
        mutableStateOf(
            clients.firstOrNull {
                (course.clientId.isNotBlank() && it.id == course.clientId) ||
                    (course.clientName.isNotBlank() && it.name == course.clientName)
            }
        )
    }
    var customClientName by remember(course.id) {
        mutableStateOf(course.clientName.ifBlank { "متقاضیان دوره ${course.title}" })
    }
    var expClient by remember { mutableStateOf(false) }

    var draftItems by remember(course.id) {
        mutableStateOf(
            if (course.lineItems.isNotEmpty()) {
                course.lineItems.map { DraftLineItem.fromLineItem(it) }
            } else {
                val count = course.attendees.size.coerceAtLeast(1)
                val avgFee = if (course.attendees.isNotEmpty()) {
                    (course.totalTuition() / count).toDouble()
                } else 5_000_000.0
                listOf(
                    DraftLineItem(
                        key = DraftLineItem.nextKey(),
                        description = "برگزاری دوره آموزشی ${course.title} (${course.durationHours.toInt()} ساعت)",
                        qtyText = count.toString(),
                        unit = "نفر",
                        unitPriceText = avgFee.toLong().toString(),
                        vatApplicable = true
                    )
                )
            }
        )
    }
    var discountStr by remember(course.id) { mutableStateOf(course.discount.toLong().toString()) }
    var poNumber by remember(course.id) { mutableStateOf(course.poNumber) }
    var pfUntilShamsi by remember(course.id) {
        mutableStateOf(course.pfUntilShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(defaultDate, 15) })
    }
    var invoiceDueShamsi by remember(course.id) { mutableStateOf(course.invoiceDueShamsi) }
    var paymentTerms by remember(course.id) { mutableStateOf(course.paymentTerms) }
    var financialNote by remember(course.id) { mutableStateOf(course.financialNote) }

    val presets = remember(course) {
        val list = mutableListOf<QuickLinePreset>()
        if (course.attendees.isNotEmpty()) {
            val totalAtt = course.attendees.size
            val avgFee = (course.totalTuition() / totalAtt).coerceAtLeast(0.0)
            list += QuickLinePreset(
                label = "کل فراگیران (${totalAtt} نفر)",
                lineItem = LineItem(
                    description = "شهریه دوره آموزشی ${course.title}",
                    qty = totalAtt.toDouble(),
                    unit = "نفر",
                    unitPrice = avgFee,
                    vatApplicable = true
                )
            )
            course.attendees
                .filter { it.clientName.isNotBlank() }
                .groupBy { it.clientName.trim() }
                .forEach { (compName, members) ->
                    val compAvg = members.sumOf { it.tuitionFee } / members.size
                    list += QuickLinePreset(
                        label = "$compName (${members.size} نفر)",
                        lineItem = LineItem(
                            description = "شهریه دوره ${course.title} — معرفی‌شدگان $compName",
                            qty = members.size.toDouble(),
                            unit = "نفر",
                            unitPrice = compAvg,
                            vatApplicable = true
                        )
                    )
                }
        }
        list += QuickLinePreset(
            label = "دوره شرکتی (۱ دوره)",
            lineItem = LineItem(
                description = "قرارداد برگزاری اختصاصی دوره ${course.title} (${course.durationHours.toInt()} ساعت)",
                qty = 1.0,
                unit = "دوره",
                unitPrice = course.totalTuition().takeIf { it > 0.0 } ?: 50_000_000.0,
                vatApplicable = true
            )
        )
        list
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اقلام پیش‌فاکتور دوره ${course.courseCode}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = expClient, onExpandedChange = { expClient = it }) {
                    OutlinedTextField(
                        value = selectedClient?.name ?: "طرف حساب دلخواه / فراگیران آزاد",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("کارفرما / خریدار حقوقی") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expClient) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expClient, onDismissRequest = { expClient = false }) {
                        DropdownMenuItem(
                            text = { Text("طرف حساب دلخواه / فراگیران آزاد") },
                            onClick = {
                                selectedClient = null
                                expClient = false
                            }
                        )
                        clients.forEach { cl ->
                            DropdownMenuItem(
                                text = { Text(cl.name) },
                                onClick = {
                                    selectedClient = cl
                                    customClientName = cl.name
                                    expClient = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customClientName,
                    onValueChange = { customClientName = it },
                    label = { Text("نام خریدار درج‌شده روی فاکتور") },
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
                        selectedClient,
                        customClientName,
                        draftItems.map { it.toLineItem() },
                        ShamsiCalendar.parseAmount(discountStr).coerceAtLeast(0.0),
                        poNumber,
                        paymentTerms,
                        pfUntilShamsi,
                        invoiceDueShamsi,
                        financialNote
                    )
                }
            ) { Text("ذخیره پیش‌فاکتور") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoursePaymentDialog(
    balance: Double,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit
) {
    var amountStr by remember(balance) { mutableStateOf(balance.toLong().coerceAtLeast(0L).toString()) }
    var method by remember { mutableStateOf("واریز به حساب بانکی") }
    var refNo by remember { mutableStateOf("") }
    val methods = listOf("واریز به حساب بانکی", "چک", "کارتخوان", "نقدی")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت دریافت وجه فاکتور دوره", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("مانده قابل دریافت: ${ShamsiCalendar.formatRial(balance)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("مبلغ دریافتی (ریال)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    methods.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text("شماره پیگیری / چک") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = ShamsiCalendar.parseAmount(amountStr) > 0,
                onClick = { onSave(ShamsiCalendar.parseAmount(amountStr), method, refNo) }
            ) { Text("ثبت دریافت و سند") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

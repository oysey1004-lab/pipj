package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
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
import com.example.model.PublicExam
import com.example.model.StaffMember
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.components.CertificateLayoutEditorDialog
import com.example.ui.components.CourseExamManagerDialog
import com.example.ui.components.EmptyStateCard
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
                .padding(16.dp)
        ) {
            if (courses.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "هنوز دوره آموزشی ثبت نشده",
                    subtitle = "دوره‌های عمومی یا چندکارفرمایی (کار در ارتفاع، HSE، ایمنی برق و...) را تعریف کنید، حضور و غیاب و نمره نظری/عملی بگیرید و گواهینامه QR صادر نمایید."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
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
                                        "درآمد شهریه: ${ShamsiCalendar.formatRial(crs.totalTuition())}  |  سود خالص دوره: ${ShamsiCalendar.formatRial(crs.netProfit())}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (crs.netProfit() >= 0) PassEmerald else FailCrimson
                                    )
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
            existingCount = courses.size,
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
    existingCount: Int,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (TrainingCourse) -> Unit
) {
    val yr = ShamsiCalendar.currentShamsiYear()
    var title by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("TRN-$yr-${existingCount + 101}") }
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
                    val totSess = sessionsStr.toIntOrNull()?.coerceIn(1, 30) ?: 2
                    onSave(
                        TrainingCourse(
                            courseCode = code.trim(),
                            title = title.trim(),
                            durationHours = hoursStr.toDoubleOrNull() ?: 8.0,
                            periodShamsi = period,
                            location = location,
                            instructorId = instructor?.id.orEmpty(),
                            instructorUid = instructor?.uid.orEmpty(),
                            instructorName = instructor?.name.orEmpty(),
                            minPassingScore = minScoreStr.toDoubleOrNull() ?: 70.0,
                            maxAbsences = maxAbsStr.toIntOrNull() ?: 1,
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

@OptIn(ExperimentalMaterial3Api::class)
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
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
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
                    .imePadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Course P&L, Template Style & Actions
                item {
                    Card(shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (viewModel.isFinanceUser) {
                                Text("گزارش مالی و سودآوری دوره", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("جمع شهریه فراگیران: ${ShamsiCalendar.formatRial(course.totalTuition())} (وصول‌شده: ${ShamsiCalendar.formatRial(course.collectedTuition())})")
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { showAddAttendee = true }, modifier = Modifier.weight(1f)) {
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
                                    modifier = Modifier.weight(1f)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { viewModel.issueAllEligibleCertificates(course) },
                                    enabled = course.attendees.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

    if (editAttendee != null) {
        val target = editAttendee!!
        var phoneStr by remember(target.attendeeId) { mutableStateOf(target.phone) }
        var theoryStr by remember(target.attendeeId) { mutableStateOf(target.theoryScore.toInt().toString()) }
        var practicalStr by remember(target.attendeeId) { mutableStateOf(target.practicalScore.toInt().toString()) }
        var feePaid by remember(target.attendeeId) { mutableStateOf(target.feePaid) }
        AlertDialog(
            onDismissRequest = { editAttendee = null },
            title = { Text("نمرات، موبایل و تسویه — ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        theoryScore = theoryStr.toDoubleOrNull() ?: target.theoryScore,
                        practicalScore = practicalStr.toDoubleOrNull() ?: target.practicalScore,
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

    if (deleteAttendeeTarget != null) {
        val target = deleteAttendeeTarget!!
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

    if (showExamManager) {
        CourseExamManagerDialog(
            viewModel = viewModel,
            workspace = workspace,
            course = course,
            publicExams = publicExams,
            onDismiss = { showExamManager = false }
        )
    }
}

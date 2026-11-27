package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CourseAttendee
import com.example.model.ExamQuestion
import com.example.model.PublicExam
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ExamMessagingHelper
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseExamManagerDialog(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    course: TrainingCourse,
    publicExams: List<PublicExam>,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val canManageExam = viewModel.isFinanceUser || viewModel.userRole == UserRole.INSTRUCTOR
    val sharedParticipantsMap by viewModel.sharedExamParticipantsState.collectAsStateWithLifecycle()
    val sharedParticipants = remember(sharedParticipantsMap, course.sharedExamToken) {
        sharedParticipantsMap[course.sharedExamToken].orEmpty()
    }

    var selectedTab by remember { mutableIntStateOf(if (course.examQuestions.isEmpty()) 0 else 1) }

    // Editable question bank state synced when course updates from server
    var durationStr by remember(course.id, course.examDurationMinutes) {
        mutableStateOf(course.examDurationMinutes.toString())
    }
    val questions = remember(course.id, course.examQuestions) {
        mutableStateListOf<ExamQuestion>().apply { addAll(course.examQuestions) }
    }
    var editingQuestionIndex by remember { mutableStateOf<Int?>(null) }
    var showQuestionDialog by remember { mutableStateOf(false) }

    var retakeTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var showRegenerateSharedConfirm by remember { mutableStateOf(false) }
    var scoreEditTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var phoneEditTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var nidEditTarget by remember { mutableStateOf<CourseAttendee?>(null) }
    var shareTarget by remember { mutableStateOf<Pair<CourseAttendee, String>?>(null) }
    var showBatchDispatch by remember { mutableStateOf(false) }
    var qrPreviewData by remember { mutableStateOf<Pair<String, String>?>(null) }

    val scope = rememberCoroutineScope()
    var portalUrlInput by remember(workspace.id, workspace.examPortalBaseUrl) {
        mutableStateOf(workspace.effectiveExamPortalBaseUrl())
    }
    var checkingPortal by remember { mutableStateOf(false) }
    var portalCheckResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val hasUnsavedExamChanges = remember(
        durationStr,
        questions.toList(),
        course.examDurationMinutes,
        course.examQuestions
    ) {
        (ShamsiCalendar.parseIntOrNull(durationStr) ?: course.examDurationMinutes) != course.examDurationMinutes ||
            questions.toList() != course.examQuestions
    }

    val courseExams = remember(publicExams, course.id) {
        publicExams.filter { it.courseId == course.id }
    }

    val sharedToken = course.sharedExamToken.trim()
    val sharedExamUrl = remember(workspace.examPortalBaseUrl, sharedToken) {
        if (sharedToken.isBlank()) "" else workspace.buildExamUrl(sharedToken)
    }
    val sharedInviteMsg = remember(course, sharedExamUrl, sharedToken) {
        if (sharedToken.isBlank()) "" else ExamMessagingHelper.buildSharedExamInviteMessage(course, sharedExamUrl, sharedToken)
    }

    fun buildInviteMessage(attendee: CourseAttendee, token: String): String {
        val url = workspace.buildExamUrl(token)
        return if (token == sharedToken && sharedToken.isNotBlank()) {
            ExamMessagingHelper.buildSharedExamInviteMessage(course, url, token)
        } else {
            ExamMessagingHelper.buildExamInviteMessage(course, attendee, url, token)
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
                            Text("مدیریت آزمون آنلاین", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${course.title} (${course.courseCode})",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.syncCourseExamSubmissions(course) },
                            modifier = Modifier.testTag("sync_exam_submissions_topbar_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = "همگام‌سازی نتایج آنلاین")
                        }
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
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(ShamsiCalendar.toPersianDigits("سوالات (${questions.size})"), maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(ShamsiCalendar.toPersianDigits("لینک و نتایج (${course.attendees.size})"), maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("تنظیمات وب", maxLines = 1) }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "تنظیمات بانک سوالات و کلید آزمون",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = durationStr,
                                                onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                                                enabled = canManageExam,
                                                label = { Text("مدت آزمون (دقیقه)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("مجموع امتیاز: ${questions.sumOf { it.points }.toInt()}"),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "نمره نهایی به ۱۰۰ تراز می‌شود",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }

                                        if (hasUnsavedExamChanges) {
                                            Surface(
                                                color = AmberSecondary.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "تغییرات سوالات یا زمان آزمون هنوز ذخیره نشده است؛ پیش از ساخت لینک فراگیران، ذخیره را بزنید.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AmberSecondary,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }

                                        if (canManageExam) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        editingQuestionIndex = null
                                                        showQuestionDialog = true
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("add_exam_question_button")
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("افزودن سوال")
                                                }
                                                Button(
                                                    onClick = {
                                                        val dur = ShamsiCalendar.parseIntOrNull(durationStr)?.coerceIn(1, 600) ?: 30
                                                        viewModel.saveCourseExamConfig(course, dur, questions.toList())
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("save_exam_config_button")
                                                ) {
                                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ذخیره سوالات")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (questions.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.Quiz,
                                        title = "هنوز سوالی تعریف نشده است",
                                        subtitle = "سوالات چهارگزینه‌ای و پاسخ صحیح هر سوال را از قبل تعریف و ذخیره کنید تا برای هر فراگیر لینک آزمون ساخته شود."
                                    )
                                }
                            } else {
                                itemsIndexed(questions, key = { idx, q -> "${q.id}_$idx" }) { idx, q ->
                                    Card(shape = MaterialTheme.shapes.small) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits("سوال ${idx + 1}: ${q.prompt}"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        ShamsiCalendar.toPersianDigits("${q.points.toInt()} امتیاز"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            q.options.forEachIndexed { optIdx, optText ->
                                                val isCorrect = optIdx == q.correctIndex
                                                Surface(
                                                    color = if (isCorrect) PassEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                    border = if (isCorrect) BorderStroke(1.dp, PassEmerald) else null,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits("${optIdx + 1}) $optText"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (isCorrect) PassEmerald else MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isCorrect) {
                                                            Icon(
                                                                Icons.Default.CheckCircle,
                                                                contentDescription = "گزینه صحیح",
                                                                tint = PassEmerald,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (canManageExam) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            editingQuestionIndex = idx
                                                            showQuestionDialog = true
                                                        }
                                                    ) {
                                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("ویرایش")
                                                    }
                                                    TextButton(onClick = { questions.removeAt(idx) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, tint = FailCrimson, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("حذف", color = FailCrimson)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val validNidCount = course.attendees.count {
                            ExamMessagingHelper.normalizeNationalId(it.nationalId).isNotBlank()
                        }
                        val missingNidCount = (course.attendees.size - validNidCount).coerceAtLeast(0)

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Card(shape = MaterialTheme.shapes.medium) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "لینک کلی آزمون دوره (ورود فراگیران با کد ملی)",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            "یک لینک واحد برای تمام فراگیران این دوره ساخته می‌شود تا آن را یکجا در گروه کلاس یا پیامک بفرستید. هر فراگیر با وارد کردن «کد ملی» خود وارد آزمون شده، نامش شناسایی و نمره‌اش خودکار ثبت می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (course.examQuestions.isEmpty()) {
                                            Surface(
                                                color = FailCrimson.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "ابتدا از تب «سوالات»، سوالات آزمون و پاسخ صحیح را تعریف و ذخیره کنید.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = FailCrimson,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                        if (course.attendees.isNotEmpty() && missingNidCount > 0) {
                                            Surface(
                                                color = AmberSecondary.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "$missingNidCount نفر از ${course.attendees.size} فراگیر هنوز کد ملی ندارند. برای ورود با کد ملی، روی ردیف «کد ملی» در کارت هر فراگیر بزنید."
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AmberSecondary,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }

                                        if (sharedToken.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            "کد لینک کلی: $sharedToken",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            ShamsiCalendar.toPersianDigits("${sharedParticipants.size} نفر مجاز"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PassEmerald,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Text(
                                                        text = sharedExamUrl,
                                                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        ExamMessagingHelper.shareToSocialApps(
                                                            context = context,
                                                            attendeeName = "فراگیران دوره",
                                                            courseTitle = course.title,
                                                            message = sharedInviteMsg
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("share_shared_exam_link_button")
                                                ) {
                                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ارسال یکجا به گروه / شبکه‌ها", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(sharedInviteMsg))
                                                        Toast.makeText(context, "دعوت‌نامه و لینک کلی کپی شد", Toast.LENGTH_SHORT).show()
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier.testTag("copy_shared_exam_link_button")
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "کپی متن و لینک کلی", modifier = Modifier.size(18.dp))
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        qrPreviewData = sharedExamUrl to "لینک کلی دوره ${course.title} (ورود با کد ملی) — کد: $sharedToken"
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier.testTag("qr_shared_exam_link_button")
                                                ) {
                                                    Icon(Icons.Default.QrCode2, contentDescription = "QR لینک کلی", modifier = Modifier.size(18.dp))
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { viewModel.syncCourseExamSubmissions(course) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("sync_course_exams_button")
                                                ) {
                                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("دریافت نتایج")
                                                }
                                                if (canManageExam) {
                                                    OutlinedButton(
                                                        onClick = { viewModel.issueSharedCourseExamLink(course, forceRegenerate = false) },
                                                        enabled = course.attendees.isNotEmpty() && course.examQuestions.isNotEmpty(),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("issue_bulk_exam_links_button")
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("همگام‌سازی لیست")
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (course.attendees.isNotEmpty()) {
                                                    OutlinedButton(
                                                        onClick = { showBatchDispatch = true },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("open_batch_exam_dispatch_button")
                                                    ) {
                                                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("ارسال پیامک به شماره‌ها", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                if (canManageExam) {
                                                    TextButton(
                                                        onClick = { showRegenerateSharedConfirm = true },
                                                        enabled = course.examQuestions.isNotEmpty()
                                                    ) {
                                                        Text("لینک کلی جدید", color = MaterialTheme.colorScheme.secondary)
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { viewModel.syncCourseExamSubmissions(course) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("sync_course_exams_button")
                                                ) {
                                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("دریافت نتایج")
                                                }
                                                if (canManageExam) {
                                                    Button(
                                                        onClick = { viewModel.issueSharedCourseExamLink(course) },
                                                        enabled = course.attendees.isNotEmpty() && course.examQuestions.isNotEmpty(),
                                                        modifier = Modifier
                                                            .weight(1.4f)
                                                            .testTag("issue_bulk_exam_links_button")
                                                    ) {
                                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("ساخت لینک کلی دوره")
                                                    }
                                                }
                                            }
                                            val hasAnyIssuedLink = course.attendees.any {
                                                it.activeExamToken.isNotBlank() || !it.latestAttempt()?.token.isNullOrBlank()
                                            }
                                            if (hasAnyIssuedLink) {
                                                OutlinedButton(
                                                    onClick = { showBatchDispatch = true },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("open_batch_exam_dispatch_button")
                                                ) {
                                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("ارسال پیامک / شبکه‌ها (لینک‌های قبلی)")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (course.attendees.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.Link,
                                        title = "فراگیری در این دوره ثبت نشده است",
                                        subtitle = "ابتدا فراگیران را در صفحه جزئیات دوره اضافه کنید تا بتوانید لینک کلی آزمون بسازید."
                                    )
                                }
                            } else {
                                items(course.attendees, key = { it.attendeeId }) { att ->
                                    val normNid = remember(att.nationalId) {
                                        ExamMessagingHelper.normalizeNationalId(att.nationalId)
                                    }
                                    val liveSharedParticipant = remember(sharedParticipants, normNid, att.attendeeId) {
                                        sharedParticipants.firstOrNull {
                                            (normNid.isNotBlank() && it.nationalId == normNid) || it.attendeeId == att.attendeeId
                                        }
                                    }
                                    val liveServerExam = remember(courseExams, att.attendeeId, att.activeExamToken) {
                                        courseExams
                                            .filter { it.attendeeId == att.attendeeId }
                                            .maxByOrNull { it.attemptNumber }
                                    }
                                    val latestAttempt = att.latestAttempt()
                                    val effectiveToken = when {
                                        sharedToken.isNotBlank() && normNid.isNotBlank() -> sharedToken
                                        else -> att.activeExamToken
                                            .ifBlank { liveServerExam?.examToken.orEmpty() }
                                            .ifBlank { latestAttempt?.token.orEmpty() }
                                    }
                                    val effectiveStatus = when {
                                        liveSharedParticipant != null &&
                                            (latestAttempt == null || liveSharedParticipant.attemptNumber >= latestAttempt.attemptNumber) ->
                                            liveSharedParticipant.status
                                        liveServerExam != null &&
                                            (latestAttempt == null || liveServerExam.attemptNumber >= latestAttempt.attemptNumber) ->
                                            liveServerExam.status
                                        latestAttempt != null -> latestAttempt.status
                                        else -> "NONE"
                                    }
                                    val attemptNum = maxOf(
                                        liveSharedParticipant?.attemptNumber ?: 0,
                                        liveServerExam?.attemptNumber ?: 0,
                                        latestAttempt?.attemptNumber ?: 0
                                    ).coerceAtLeast(if (liveSharedParticipant != null) 1 else 0)

                                    val (statusLabel, statusColor) = when {
                                        sharedToken.isNotBlank() && normNid.isBlank() ->
                                            "نیاز به ثبت کد ملی" to FailCrimson
                                        sharedToken.isNotBlank() && liveSharedParticipant == null && effectiveStatus == "NONE" ->
                                            "در انتظار همگام‌سازی لینک کلی" to AmberSecondary
                                        effectiveStatus == "OPEN" -> ShamsiCalendar.toPersianDigits(
                                            if (sharedToken.isNotBlank()) "آماده ورود با کد ملی (نوبت $attemptNum)"
                                            else "لینک فعال (نوبت $attemptNum) — منتظر آزمون"
                                        ) to AmberSecondary
                                        effectiveStatus == "SUBMITTED" ->
                                            ShamsiCalendar.toPersianDigits("ارسال شده (نوبت $attemptNum) — در حال تصحیح...") to AmberSecondary
                                        effectiveStatus == "GRADED" -> {
                                            val corr = liveSharedParticipant?.correctCount
                                                ?: latestAttempt?.correctCount
                                                ?: liveServerExam?.correctCount
                                                ?: 0
                                            val tot = liveSharedParticipant?.totalQuestions
                                                ?: latestAttempt?.totalQuestions
                                                ?: liveServerExam?.totalQuestions
                                                ?: course.examQuestions.size
                                            ShamsiCalendar.toPersianDigits("آزمون تکمیل‌شده (نوبت $attemptNum): $corr از $tot صحیح") to PassEmerald
                                        }
                                        effectiveStatus == "REVOKED" ->
                                            ShamsiCalendar.toPersianDigits("نوبت $attemptNum لغو شده") to FailCrimson
                                        else -> "هنوز لینک آزمون صادر نشده" to MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Card(shape = MaterialTheme.shapes.small) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(att.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        att.clientName.ifBlank { "متقاضی آزاد" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .clickable(enabled = canManageExam) { nidEditTarget = att }
                                                            .padding(vertical = 3.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Badge,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = if (normNid.isNotBlank()) MaterialTheme.colorScheme.primary else FailCrimson
                                                        )
                                                        Text(
                                                            text = if (normNid.isNotBlank()) {
                                                                ShamsiCalendar.toPersianDigits("کد ملی: ${att.nationalId}")
                                                            } else {
                                                                "کد ملی ثبت نشده (برای افزودن لمس کنید)"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (normNid.isNotBlank()) MaterialTheme.colorScheme.primary else FailCrimson
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .clickable(enabled = canManageExam) { phoneEditTarget = att }
                                                            .padding(vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Phone,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = if (att.phone.isNotBlank()) MaterialTheme.colorScheme.primary else AmberSecondary
                                                        )
                                                        Text(
                                                            text = if (att.phone.isNotBlank()) {
                                                                ShamsiCalendar.toPersianDigits("موبایل: ${att.phone}")
                                                            } else {
                                                                "شماره موبایل ثبت نشده (برای افزودن لمس کنید)"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (att.phone.isNotBlank()) MaterialTheme.colorScheme.primary else AmberSecondary
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    color = statusColor.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        statusLabel,
                                                        color = statusColor,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "نمره نظری: ${att.theoryScore.toInt()}  |  عملی: ${att.practicalScore.toInt()}  |  معدل کل: ${att.totalScore().toInt()}"
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (att.examScoreEditedManually) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            "ویرایش دستی",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (att.examAttempts.isNotEmpty()) {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "سوابق نوبت‌ها: " + att.examAttempts.joinToString(" ، ") { a ->
                                                            val st = when (a.status) {
                                                                "GRADED" -> "${a.score.toInt()} از ۱۰۰"
                                                                "OPEN" -> "باز"
                                                                "SUBMITTED" -> "ارسال‌شده"
                                                                else -> "لغو"
                                                            }
                                                            "نوبت ${a.attemptNumber} ($st)"
                                                        }
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            if (canManageExam) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (sharedToken.isNotBlank()) {
                                                        when {
                                                            normNid.isBlank() -> {
                                                                Button(
                                                                    onClick = { nidEditTarget = att },
                                                                    modifier = Modifier.weight(1f)
                                                                ) {
                                                                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("ثبت کد ملی برای ورود")
                                                                }
                                                            }
                                                            liveSharedParticipant == null && effectiveStatus == "NONE" -> {
                                                                Button(
                                                                    onClick = { viewModel.issueSharedCourseExamLink(course) },
                                                                    enabled = course.examQuestions.isNotEmpty(),
                                                                    modifier = Modifier.weight(1f)
                                                                ) {
                                                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("فعال‌سازی روی لینک کلی")
                                                                }
                                                            }
                                                            effectiveStatus in setOf("SUBMITTED", "GRADED", "REVOKED") -> {
                                                                Button(
                                                                    onClick = { retakeTarget = att },
                                                                    enabled = course.examQuestions.isNotEmpty(),
                                                                    modifier = Modifier.weight(1f)
                                                                ) {
                                                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("برگزاری مجدد (مجزا)")
                                                                }
                                                            }
                                                            else -> {
                                                                OutlinedButton(
                                                                    onClick = { retakeTarget = att },
                                                                    enabled = course.examQuestions.isNotEmpty(),
                                                                    modifier = Modifier.weight(1f)
                                                                ) {
                                                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("بازنشانی نوبت جدید")
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        val isFirstIssue = att.examAttempts.isEmpty() && liveServerExam == null
                                                        Button(
                                                            onClick = {
                                                                if (isFirstIssue) {
                                                                    viewModel.issueAttendeeExamLink(course, att)
                                                                } else {
                                                                    retakeTarget = att
                                                                }
                                                            },
                                                            enabled = course.examQuestions.isNotEmpty(),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                if (isFirstIssue) Icons.Default.Link else Icons.Default.Refresh,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(if (isFirstIssue) "ساخت لینک اختصاصی" else "برگزاری مجدد (مجزا)")
                                                        }
                                                    }
                                                    OutlinedButton(
                                                        onClick = { scoreEditTarget = att }
                                                    ) {
                                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("ویرایش نمره")
                                                    }
                                                }
                                            }

                                            if (effectiveToken.isNotBlank()) {
                                                val examUrl = workspace.buildExamUrl(effectiveToken)
                                                val inviteMsg = buildInviteMessage(att, effectiveToken)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (att.phone.isNotBlank()) {
                                                                ExamMessagingHelper.sendViaSms(context, att.phone, inviteMsg)
                                                            } else {
                                                                shareTarget = att to effectiveToken
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("پیامک", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { shareTarget = att to effectiveToken },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("شبکه‌ها", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(examUrl))
                                                            Toast.makeText(context, "لینک آزمون کپی شد", Toast.LENGTH_SHORT).show()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی لینک", modifier = Modifier.size(16.dp))
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            qrPreviewData = examUrl to "${att.name} — کد: $effectiveToken"
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Default.QrCode2, contentDescription = "نمایش QR لینک آزمون", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("نشانی پورتال اینترنتی آزمون", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "فراگیران بدون نیاز به نصب اپلیکیشن یا ورود به حساب گوگل، از طریق مرورگر گوشی یا رایانه وارد این صفحه شده، با وارد کردن کد ملی خود در زمان مقرر به سوالات پاسخ می‌دهند و دکمه «اتمام و ثبت نهایی» را می‌زنند.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = portalUrlInput,
                                        onValueChange = { portalUrlInput = it },
                                        enabled = viewModel.isAdmin,
                                        label = { Text("آدرس پایه صفحه وب آزمون (URL)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "نمونه لینک کلی دوره:\n${portalUrlInput.trimEnd('/')}/?token=CRS-EXAMPLE123",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (viewModel.isAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { portalUrlInput = Workspace.DEFAULT_EXAM_PORTAL_URL },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("آدرس پیش‌فرض")
                                            }
                                            Button(
                                                onClick = { viewModel.updateExamPortalBaseUrl(portalUrlInput) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("ذخیره نشانی")
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = !checkingPortal,
                                            onClick = {
                                                checkingPortal = true
                                                portalCheckResult = null
                                                scope.launch {
                                                    portalCheckResult = ExamMessagingHelper.checkExamPortalReachable(portalUrlInput)
                                                    checkingPortal = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (checkingPortal) "در حال بررسی..." else "تست آنلاین پورتال")
                                        }
                                        OutlinedButton(
                                            onClick = { ExamMessagingHelper.openPortalInBrowser(context, portalUrlInput) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("باز کردن در مرورگر")
                                        }
                                    }

                                    portalCheckResult?.let { (ok, msg) ->
                                        Surface(
                                            color = (if (ok) PassEmerald else FailCrimson).copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (ok) PassEmerald else FailCrimson,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { ExamMessagingHelper.exportExamPortalHtml(context) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("خروجی / اشتراک‌گذاری فایل index.html صفحه آزمون")
                                    }
                                }
                            }

                            Card(shape = MaterialTheme.shapes.medium) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "راهنمای رفع خطای ۴۰۴ صفحه آزمون در مرورگر",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberSecondary
                                    )
                                    Text(
                                        "۱. اگر مخزن گیت‌هاب شما Private (خصوصی) است، سرویس رایگان GitHub Pages روی مخزن خصوصی فعال نمی‌شود و خطای ۴۰۴ می‌دهد.\n" +
                                            "۲. برای رفع فوری بدون عمومی کردن سورس برنامه: فایل index.html را با دکمه بالا ذخیره کنید، یک مخزن Public جدید در گیت‌هاب با نام oysey1004-lab.github.io بسازید، فقط فایل index.html را در آن آپلود کرده و از Settings → Pages شاخه main را فعال کنید؛ سپس آدرس https://oysey1004-lab.github.io/ را در کادر بالا ذخیره کنید.\n" +
                                            "۳. همچنین می‌توانید پوشه docs را روی سرویس رایگان Netlify Drop یا Firebase Hosting آپلود کرده و لینک آن را در کادر بالا ثبت کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuestionDialog) {
        val initialQ = editingQuestionIndex?.let { questions.getOrNull(it) }
        QuestionEditorDialog(
            initial = initialQ ?: ExamQuestion(id = "q_${UUID.randomUUID().toString().take(6)}"),
            onDismiss = { showQuestionDialog = false },
            onSave = { savedQ ->
                val idx = editingQuestionIndex
                if (idx != null && idx in questions.indices) {
                    questions[idx] = savedQ
                } else {
                    questions.add(savedQ)
                }
                showQuestionDialog = false
            }
        )
    }

    retakeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { retakeTarget = null },
            title = { Text("برگزاری مجدد آزمون برای ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    ShamsiCalendar.toPersianDigits(
                        if (sharedToken.isNotBlank()) {
                            "وضعیت آزمون «${target.name}» روی لینک کلی دوره به نوبت جدید بازنشانی می‌شود تا بتواند با همان کد ملی مجدداً آزمون بدهد (سایر فراگیران تغییری نمی‌کنند). پس از ثبت نهایی، نمره جدید جایگزین نمره قبلی می‌شود."
                        } else {
                            "لینک قبلی این فراگیر غیرفعال شده و یک لینک اختصاصی نوبت جدید فقط برای «${target.name}» ساخته می‌شود (سایر فراگیران تغییری نمی‌کنند). پس از اتمام آزمون مجدد، نمره نظری جدید جایگزین نمره قبلی می‌شود."
                        }
                    ),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        retakeTarget = null
                        viewModel.issueAttendeeExamLink(course, target)
                    }
                ) { Text(if (sharedToken.isNotBlank()) "فعال‌سازی نوبت مجدد" else "ساخت لینک نوبت جدید") }
            },
            dismissButton = {
                OutlinedButton(onClick = { retakeTarget = null }) { Text("انصراف") }
            }
        )
    }

    if (showRegenerateSharedConfirm) {
        AlertDialog(
            onDismissRequest = { showRegenerateSharedConfirm = false },
            title = { Text("ساخت لینک کلی جدید برای دوره", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "لینک کلی قبلی این دوره ($sharedToken) غیرفعال شده و یک لینک جدید با ورود کد ملی برای همه فراگیران ساخته می‌شود.",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRegenerateSharedConfirm = false
                        viewModel.issueSharedCourseExamLink(course, forceRegenerate = true)
                    }
                ) { Text("ساخت لینک جدید") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRegenerateSharedConfirm = false }) { Text("انصراف") }
            }
        )
    }

    scoreEditTarget?.let { target ->
        var theoryStr by remember(target.attendeeId) { mutableStateOf(target.theoryScore.toInt().toString()) }
        var practicalStr by remember(target.attendeeId) { mutableStateOf(target.practicalScore.toInt().toString()) }
        var feePaid by remember(target.attendeeId) { mutableStateOf(target.feePaid) }
        AlertDialog(
            onDismissRequest = { scoreEditTarget = null },
            title = { Text("ویرایش نمره — ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = theoryStr,
                        onValueChange = { theoryStr = it },
                        label = { Text("نمره آزمون نظری (۰ تا ۱۰۰)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = practicalStr,
                        onValueChange = { practicalStr = it },
                        label = { Text("نمره ارزیابی عملی (۰ تا ۱۰۰)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (viewModel.isFinanceUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = feePaid, onCheckedChange = { feePaid = it })
                            Text(
                                if (target.isFreelance()) {
                                    "شهریه فراگیر آزاد تسویه شده است"
                                } else {
                                    "تأیید تسویه از طریق فاکتور شرکت (${target.clientName})"
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateAttendeeManualScores(
                            course = course,
                            attendeeId = target.attendeeId,
                            theoryScore = ShamsiCalendar.parseDoubleOrNull(theoryStr) ?: target.theoryScore,
                            practicalScore = ShamsiCalendar.parseDoubleOrNull(practicalStr) ?: target.practicalScore,
                            feePaid = feePaid
                        )
                        scoreEditTarget = null
                    }
                ) { Text("ذخیره نمره") }
            },
            dismissButton = {
                OutlinedButton(onClick = { scoreEditTarget = null }) { Text("انصراف") }
            }
        )
    }

    phoneEditTarget?.let { target ->
        var phoneInput by remember(target.attendeeId) { mutableStateOf(target.phone) }
        AlertDialog(
            onDismissRequest = { phoneEditTarget = null },
            title = { Text("شماره موبایل — ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("شماره موبایل فراگیر") },
                        placeholder = { Text("09123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateAttendeePhone(course, target.attendeeId, phoneInput)
                        phoneEditTarget = null
                    }
                ) { Text("ذخیره موبایل") }
            },
            dismissButton = {
                OutlinedButton(onClick = { phoneEditTarget = null }) { Text("انصراف") }
            }
        )
    }

    nidEditTarget?.let { target ->
        var nidInput by remember(target.attendeeId) { mutableStateOf(target.nationalId) }
        AlertDialog(
            onDismissRequest = { nidEditTarget = null },
            title = { Text("کد ملی — ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "فراگیر هنگام باز کردن لینک کلی دوره، با وارد کردن همین کد ملی وارد آزمون می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nidInput,
                        onValueChange = { nidInput = it },
                        label = { Text("کد ملی فراگیر") },
                        placeholder = { Text("0012345678") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateAttendeeNationalId(course, target.attendeeId, nidInput)
                        nidEditTarget = null
                    }
                ) { Text("ذخیره کد ملی") }
            },
            dismissButton = {
                OutlinedButton(onClick = { nidEditTarget = null }) { Text("انصراف") }
            }
        )
    }

    shareTarget?.let { (targetAtt, targetToken) ->
        val liveAtt = course.attendees.firstOrNull { it.attendeeId == targetAtt.attendeeId } ?: targetAtt
        val examUrl = workspace.buildExamUrl(targetToken)
        SendExamInviteDialog(
            attendee = liveAtt,
            course = course,
            examUrl = examUrl,
            token = targetToken,
            isSharedLink = (targetToken == sharedToken && sharedToken.isNotBlank()),
            canEditPhone = canManageExam,
            onSavePhone = { newPhone ->
                viewModel.updateAttendeePhone(course, liveAtt.attendeeId, newPhone)
            },
            onDismiss = { shareTarget = null }
        )
    }

    if (showBatchDispatch) {
        BatchExamDispatchDialog(
            course = course,
            workspace = workspace,
            publicExams = courseExams,
            onDismiss = { showBatchDispatch = false }
        )
    }

    qrPreviewData?.let { (payload, subtitle) ->
        QrDisplayDialog(
            title = "رمزینه QR ورود به آزمون",
            qrPayload = payload,
            subtitle = subtitle,
            onDismiss = { qrPreviewData = null }
        )
    }
}

@Composable
private fun SendExamInviteDialog(
    attendee: CourseAttendee,
    course: TrainingCourse,
    examUrl: String,
    token: String,
    isSharedLink: Boolean,
    canEditPhone: Boolean,
    onSavePhone: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var phoneInput by remember(attendee.attendeeId, attendee.phone) { mutableStateOf(attendee.phone) }
    val cleanPhone = ExamMessagingHelper.normalizePhone(phoneInput)
    val inviteMsg = if (isSharedLink) {
        ExamMessagingHelper.buildSharedExamInviteMessage(course, examUrl, token)
    } else {
        ExamMessagingHelper.buildExamInviteMessage(course, attendee, examUrl, token)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ارسال لینک آزمون — ${attendee.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        enabled = canEditPhone,
                        label = { Text("شماره موبایل فراگیر") },
                        placeholder = { Text("09123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (canEditPhone && cleanPhone != attendee.phone) {
                        Button(onClick = { onSavePhone(phoneInput) }) {
                            Text("ذخیره")
                        }
                    }
                }

                Button(
                    onClick = {
                        if (canEditPhone && cleanPhone.isNotBlank() && cleanPhone != attendee.phone) {
                            onSavePhone(cleanPhone)
                        }
                        ExamMessagingHelper.sendViaSms(context, phoneInput, inviteMsg)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ارسال پیامک (SMS) به شماره موبایل")
                }

                OutlinedButton(
                    onClick = {
                        if (canEditPhone && cleanPhone.isNotBlank() && cleanPhone != attendee.phone) {
                            onSavePhone(cleanPhone)
                        }
                        ExamMessagingHelper.sendViaWhatsApp(context, phoneInput, inviteMsg)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ارسال مستقیم در واتساپ (به همین شماره)")
                }

                OutlinedButton(
                    onClick = {
                        if (canEditPhone && cleanPhone.isNotBlank() && cleanPhone != attendee.phone) {
                            onSavePhone(cleanPhone)
                        }
                        ExamMessagingHelper.sendViaTelegram(context, phoneInput, inviteMsg, examUrl)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ارسال در تلگرام (به همین شماره)")
                }

                OutlinedButton(
                    onClick = {
                        ExamMessagingHelper.shareToSocialApps(context, attendee.name, course.title, inviteMsg)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("سایر شبکه‌های اجتماعی (ایتا، روبیکا، بله، ...)")
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(inviteMsg))
                        Toast.makeText(context, "متن کامل دعوت‌نامه و لینک کپی شد.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("کپی متن دعوت‌نامه و لینک")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

@Composable
private fun BatchExamDispatchDialog(
    course: TrainingCourse,
    workspace: Workspace,
    publicExams: List<PublicExam>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sentIds = remember { mutableStateListOf<String>() }
    val sharedToken = course.sharedExamToken.trim()

    val dispatchItems = remember(course.attendees, publicExams, sharedToken) {
        course.attendees.mapNotNull { att ->
            if (sharedToken.isNotBlank()) {
                att to sharedToken
            } else {
                val liveServerExam = publicExams
                    .filter { it.attendeeId == att.attendeeId }
                    .maxByOrNull { it.attemptNumber }
                val token = att.activeExamToken
                    .ifBlank { liveServerExam?.examToken.orEmpty() }
                    .ifBlank { att.latestAttempt()?.token.orEmpty() }
                if (token.isBlank()) null else att to token
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (sharedToken.isNotBlank()) "ارسال لینک کلی آزمون دوره" else "ارسال گروهی لینک آزمون",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sharedToken.isNotBlank()) {
                    val sharedUrl = workspace.buildExamUrl(sharedToken)
                    val sharedMsg = ExamMessagingHelper.buildSharedExamInviteMessage(course, sharedUrl, sharedToken)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("ارسال یکجا برای کل کلاس (لینک واحد)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        ExamMessagingHelper.shareToSocialApps(context, "همه فراگیران", course.title, sharedMsg)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ارسال به گروه")
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(sharedMsg))
                                        Toast.makeText(context, "متن و لینک کلی کپی شد", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "کپی", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                } else {
                    Text(
                        ShamsiCalendar.toPersianDigits(
                            "چون لینک هر فراگیر اختصاصی و یکتاست، با لمس دکمه هر نفر، پیام اختصاصی همان فراگیر در پیامک یا شبکه اجتماعی آماده ارسال می‌شود (${sentIds.size} از ${dispatchItems.size} ارسال شده)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                dispatchItems.forEach { (att, token) ->
                    val examUrl = workspace.buildExamUrl(token)
                    val inviteMsg = if (sharedToken.isNotBlank() && token == sharedToken) {
                        ExamMessagingHelper.buildSharedExamInviteMessage(course, examUrl, token)
                    } else {
                        ExamMessagingHelper.buildExamInviteMessage(course, att, examUrl, token)
                    }
                    val isSent = att.attendeeId in sentIds

                    Card(shape = MaterialTheme.shapes.small) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (att.phone.isNotBlank()) ShamsiCalendar.toPersianDigits(att.phone) else "بدون شماره موبایل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (att.phone.isNotBlank()) MaterialTheme.colorScheme.primary else AmberSecondary
                                    )
                                }
                                if (isSent) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "ارسال شد", tint = PassEmerald, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (ExamMessagingHelper.sendViaSms(context, att.phone, inviteMsg)) {
                                            if (!isSent) sentIds.add(att.attendeeId)
                                        }
                                    },
                                    enabled = att.phone.isNotBlank(),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("پیامک", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (ExamMessagingHelper.sendViaWhatsApp(context, att.phone, inviteMsg)) {
                                            if (!isSent) sentIds.add(att.attendeeId)
                                        }
                                    },
                                    enabled = att.phone.isNotBlank(),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("واتساپ", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        ExamMessagingHelper.shareToSocialApps(context, att.name, course.title, inviteMsg)
                                        if (!isSent) sentIds.add(att.attendeeId)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("شبکه‌ها", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("بستن") }
        }
    )
}

@Composable
private fun QuestionEditorDialog(
    initial: ExamQuestion,
    onDismiss: () -> Unit,
    onSave: (ExamQuestion) -> Unit
) {
    var prompt by remember { mutableStateOf(initial.prompt) }
    var opt0 by remember { mutableStateOf(initial.options.getOrElse(0) { "" }) }
    var opt1 by remember { mutableStateOf(initial.options.getOrElse(1) { "" }) }
    var opt2 by remember { mutableStateOf(initial.options.getOrElse(2) { "" }) }
    var opt3 by remember { mutableStateOf(initial.options.getOrElse(3) { "" }) }
    var correctIdx by remember { mutableIntStateOf(initial.correctIndex.coerceIn(0, 3)) }
    var pointsStr by remember { mutableStateOf(initial.points.toInt().toString()) }

    val optionsList = listOf(opt0, opt1, opt2, opt3)
    val canSave = prompt.isNotBlank() && optionsList.all { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("طراحی سوال چهارگزینه‌ای", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("متن سوال *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsStr,
                    onValueChange = { pointsStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("امتیاز سوال") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    "گزینه‌ها را بنویسید و گزینه صحیح را علامت بزنید:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                @Composable
                fun OptionRow(index: Int, value: String, onValueChange: (String) -> Unit) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { correctIdx = index },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = correctIdx == index, onClick = { correctIdx = index })
                        OutlinedTextField(
                            value = value,
                            onValueChange = onValueChange,
                            label = { Text(ShamsiCalendar.toPersianDigits("گزینه ${index + 1}")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OptionRow(0, opt0) { opt0 = it }
                OptionRow(1, opt1) { opt1 = it }
                OptionRow(2, opt2) { opt2 = it }
                OptionRow(3, opt3) { opt3 = it }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        initial.copy(
                            prompt = prompt.trim(),
                            options = optionsList.map { it.trim() },
                            correctIndex = correctIdx,
                            points = (ShamsiCalendar.parseDoubleOrNull(pointsStr) ?: 10.0).coerceAtLeast(1.0)
                        )
                    )
                }
            ) { Text("ثبت سوال") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

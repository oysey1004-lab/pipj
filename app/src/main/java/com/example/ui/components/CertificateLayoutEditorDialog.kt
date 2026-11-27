package com.example.ui.components

import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CertElementKey
import com.example.model.CertificateLayoutConfig
import com.example.model.CourseAttendee
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.ui.theme.FailCrimson
import com.example.util.CertificateFontManager
import com.example.util.CertificateRenderer
import com.example.util.DigitalSealHelper
import com.example.util.ShamsiCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val editorTemplateOptions = listOf(
    "BLACK_GOLD" to "طلایی-مشکی مدرن",
    "CLASSIC" to "کلاسیک فیروزه‌ای",
    "MODERN" to "مدرن سرمه‌ای",
    "GOLD" to "لوکس طلایی"
)

private val bodyPlaceholders = listOf(
    "{نام}" to "نام فراگیر",
    "{کد_ملی}" to "کد ملی",
    "{شرکت}" to "شرکت",
    "{دوره}" to "عنوان دوره",
    "{مدت}" to "مدت ساعت",
    "{تاریخ}" to "تاریخ دوره",
    "{شماره}" to "شماره گواهی",
    "{نمره}" to "نمره کل"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CertificateLayoutEditorDialog(
    workspace: Workspace,
    course: TrainingCourse,
    useDigitalStamp: Boolean,
    instructorSigBase64: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSaveCourseLayout: (templateStyle: String, layoutJson: String, courseInstructorSigBase64: String) -> Unit,
    onSaveWorkspaceDefault: (layoutJson: String) -> Unit,
    onSaveWorkspaceSeals: (
        stampImageBase64: String,
        directorSignatureBase64: String,
        techDirectorName: String,
        techDirectorSignatureBase64: String
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tf = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    var templateStyle by remember(course.id) {
        mutableStateOf(course.templateStyle.ifBlank { "BLACK_GOLD" })
    }
    var config by remember(course.id) {
        mutableStateOf(
            CertificateLayoutConfig.resolveFor(
                courseJson = course.certLayoutJson,
                workspaceDefaultJson = workspace.defaultCertLayoutJson,
                templateStyle = course.templateStyle.ifBlank { "BLACK_GOLD" }
            )
        )
    }
    var selectedKey by remember { mutableStateOf(CertElementKey.BODY_TEXT) }

    // Editable seal & signature assets right inside Template Settings
    var stampB64 by remember(workspace.id, workspace.stampImageBase64) {
        mutableStateOf(workspace.stampImageBase64)
    }
    var directorSigB64 by remember(workspace.id, workspace.directorSignatureBase64) {
        mutableStateOf(workspace.directorSignatureBase64)
    }
    var techDirectorName by remember(workspace.id, workspace.techDirectorName) {
        mutableStateOf(workspace.techDirectorName)
    }
    var techDirectorSigB64 by remember(workspace.id, workspace.techDirectorSignatureBase64) {
        mutableStateOf(workspace.techDirectorSignatureBase64)
    }
    var courseInstructorSigB64 by remember(course.id, course.instructorSignatureBase64, instructorSigBase64) {
        mutableStateOf(course.instructorSignatureBase64.ifBlank { instructorSigBase64 })
    }
    var showSealsPanel by remember { mutableStateOf(false) }
    var showFontsPanel by remember { mutableStateOf(false) }
    var autoRemoveWhiteBg by remember { mutableStateOf(true) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var previewDigitalStamp by remember(useDigitalStamp) { mutableStateOf(true) }

    var fontRevision by remember { mutableIntStateOf(0) }
    val availableFonts = remember(context, fontRevision) {
        CertificateFontManager.listAllFonts(context)
    }
    var pendingFontUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFontName by remember { mutableStateOf("") }
    var applyImportedFontToWholeCert by remember { mutableStateOf(true) }

    val ttfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingFontName = CertificateFontManager.extractDisplayName(context, uri)
            pendingFontUri = uri
        }
    }

    val stampPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val enc = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingImage = false
                if (enc != null) {
                    stampB64 = enc
                    selectedKey = CertElementKey.COMPANY_STAMP
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر مهر", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val directorSigPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val enc = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingImage = false
                if (enc != null) {
                    directorSigB64 = enc
                    selectedKey = CertElementKey.DIRECTOR_SIG_IMG
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضای مدیریت", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val techSigPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val enc = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingImage = false
                if (enc != null) {
                    techDirectorSigB64 = enc
                    selectedKey = CertElementKey.TECH_DIRECTOR_SIG_IMG
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضای مدیر فنی", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val instructorSigPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val enc = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingImage = false
                if (enc != null) {
                    courseInstructorSigB64 = enc
                    selectedKey = CertElementKey.INSTRUCTOR_SIG_IMG
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضای مدرس", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val previewWorkspace = remember(workspace, stampB64, directorSigB64, techDirectorName, techDirectorSigB64) {
        workspace.copy(
            stampImageBase64 = stampB64,
            directorSignatureBase64 = directorSigB64,
            techDirectorName = techDirectorName,
            techDirectorSignatureBase64 = techDirectorSigB64
        )
    }
    val previewCourse = remember(course, templateStyle, courseInstructorSigB64) {
        course.copy(
            templateStyle = templateStyle,
            instructorSignatureBase64 = courseInstructorSigB64
        )
    }

    val sampleAttendee = remember(course.attendees) {
        course.attendees.firstOrNull() ?: CourseAttendee(
            attendeeId = "preview",
            name = "نام نمونه فراگیر",
            nationalId = "۰۰۱۲۳۴۵۶۷۸",
            clientName = "شرکت نمونه کارفرما",
            theoryScore = 92.0,
            practicalScore = 96.0,
            certNo = "${workspace.certPrefix}-${course.courseCode}-001",
            issuedDateShamsi = ShamsiCalendar.todayShamsi()
        )
    }

    val latestConfig by rememberUpdatedState(config)
    val latestSelected by rememberUpdatedState(selectedKey)

    fun saveAllSealsIfChanged() {
        if (!isAdmin) return
        val changed = stampB64 != workspace.stampImageBase64 ||
            directorSigB64 != workspace.directorSignatureBase64 ||
            techDirectorName != workspace.techDirectorName ||
            techDirectorSigB64 != workspace.techDirectorSignatureBase64
        if (changed) {
            onSaveWorkspaceSeals(stampB64, directorSigB64, techDirectorName, techDirectorSigB64)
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
                                "طراحی قالب، متن و مهر/امضاهای گواهینامه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "مهر، امضاها، خطوط و متن‌ها کاملاً مستقل و قابل جابجایی هستند",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بستن طراح گواهینامه")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                config = if (templateStyle.equals("BLACK_GOLD", true)) {
                                    CertificateLayoutConfig.default()
                                } else {
                                    CertificateLayoutConfig.classicDefault()
                                }
                            },
                            modifier = Modifier.testTag("reset_cert_layout_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "بازگردانی چیدمان پیش‌فرض")
                        }
                    }
                )
            }
        ) { padding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
            ) {
                val previewMaxHeight = (maxHeight * 0.27f).coerceIn(120.dp, 235.dp)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Interactive live A4 Landscape Preview
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = previewMaxHeight)
                            .aspectRatio(CertificateRenderer.PAGE_W / CertificateRenderer.PAGE_H)
                            .shadow(6.dp, RoundedCornerShape(10.dp))
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White)
                                    .pointerInput(Unit) {
                                        detectTapGestures { offset ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val hit = CertificateRenderer.hitTestElement(
                                                offset.x / w,
                                                offset.y / h,
                                                latestConfig
                                            )
                                            if (hit != null) {
                                                selectedKey = hit
                                            }
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        var draggingKey: CertElementKey? = null
                                        detectDragGestures(
                                            onDragStart = { startOffset ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val hit = CertificateRenderer.hitTestElement(
                                                    startOffset.x / w,
                                                    startOffset.y / h,
                                                    latestConfig
                                                )
                                                if (hit != null) {
                                                    selectedKey = hit
                                                    draggingKey = hit
                                                } else {
                                                    draggingKey = latestSelected
                                                }
                                            },
                                            onDragEnd = { draggingKey = null },
                                            onDragCancel = { draggingKey = null },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val target = draggingKey ?: latestSelected
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                config = latestConfig.withUpdated(target) { cur ->
                                                    cur.copy(
                                                        x = cur.x + dragAmount.x / w,
                                                        y = cur.y + dragAmount.y / h
                                                    )
                                                }
                                            }
                                        )
                                    }
                            ) {
                                drawIntoCanvas { canvas ->
                                    // Read fontRevision so canvas invalidates when custom TTF fonts change
                                    val rev = fontRevision
                                    CertificateRenderer.drawCertificate(
                                        canvas = canvas.nativeCanvas,
                                        targetW = size.width,
                                        targetH = size.height,
                                        tf = tf,
                                        workspace = previewWorkspace,
                                        course = previewCourse,
                                        attendee = sampleAttendee,
                                        useDigitalStamp = previewDigitalStamp,
                                        instructorSigBase64 = courseInstructorSigB64,
                                        layoutOverride = config,
                                        selectedKey = selectedKey,
                                        isEditorPreview = true,
                                        fontResolver = { fontKey ->
                                            rev.let { CertificateFontManager.resolveTypeface(context, fontKey, tf) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Element selection chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CertElementKey.entries.forEach { key ->
                        val spec = config.spec(key)
                        FilterChip(
                            selected = selectedKey == key,
                            onClick = { selectedKey = key },
                            leadingIcon = {
                                Icon(
                                    if (spec.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(key.labelFa, maxLines = 1) }
                        )
                    }
                }

                // Scrollable Inspector + Seals Panel + Save Actions
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Template Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        editorTemplateOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = templateStyle.equals(key, true),
                                onClick = {
                                    templateStyle = key
                                    if (course.certLayoutJson.isBlank() && workspace.defaultCertLayoutJson.isBlank()) {
                                        config = if (key == "BLACK_GOLD") CertificateLayoutConfig.default() else CertificateLayoutConfig.classicDefault()
                                    }
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    // Active element inspector card
                    val activeSpec = config.spec(selectedKey)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    selectedKey.labelFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("نمایش", style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = activeSpec.visible,
                                        onCheckedChange = { vis ->
                                            config = config.withUpdated(selectedKey) { it.copy(visible = vis) }
                                        }
                                    )
                                }
                            }

                            // Precision 4-way nudge + coordinate display
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "موقعیت: افقی ${(activeSpec.x * 100).roundToInt()}٪ • عمودی ${(activeSpec.y * 100).roundToInt()}٪"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(x = it.x - 0.015f) } },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "انتقال به چپ")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(y = it.y - 0.015f) } },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "انتقال به بالا")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(y = it.y + 0.015f) } },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "انتقال به پایین")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(x = it.x + 0.015f) } },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "انتقال به راست")
                                        }
                                    }
                                }
                            }

                            // Scale Slider
                            Column {
                                Text(
                                    ShamsiCalendar.toPersianDigits("اندازه و مقیاس المان: ${(activeSpec.scale * 100).roundToInt()}٪"),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = activeSpec.scale,
                                    onValueChange = { sc ->
                                        config = config.withUpdated(selectedKey) { it.copy(scale = sc) }
                                    },
                                    valueRange = 0.50f..1.85f
                                )
                            }

                            if (selectedKey == CertElementKey.NAME_DIVIDER_LINE) {
                                Text(
                                    "سبک و شکل خط زیر نام (خط تیره):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val curLineStyle = activeSpec.customText.uppercase().ifBlank { "GOLD" }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "GOLD" to "طلایی متالیک",
                                        "SOLID_DARK" to "تیره پیوسته",
                                        "DASHED" to "خط‌چین"
                                    ).forEach { (styleId, label) ->
                                        FilterChip(
                                            selected = curLineStyle == styleId,
                                            onClick = {
                                                config = config.withUpdated(CertElementKey.NAME_DIVIDER_LINE) {
                                                    it.copy(customText = styleId)
                                                }
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text(
                                    "می‌توانید این خط را مستقلاً با لمس یا دکمه‌های جهت جابجا کنید، طول آن را با مقیاس تغییر دهید یا با کلید نمایش پنهان کنید.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (selectedKey.supportsFont) {
                                Text(
                                    "فونت این بخش:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = activeSpec.fontKey.isBlank(),
                                        onClick = {
                                            config = config.withUpdated(selectedKey) { it.copy(fontKey = "") }
                                        },
                                        label = { Text("پیروی از فونت کل") }
                                    )
                                    availableFonts.forEach { fontOpt ->
                                        val chipFamily = remember(fontOpt.id, fontRevision) {
                                            FontFamily(CertificateFontManager.resolveTypeface(context, fontOpt.id, tf))
                                        }
                                        FilterChip(
                                            selected = activeSpec.fontKey == fontOpt.id,
                                            onClick = {
                                                config = config.withUpdated(selectedKey) { it.copy(fontKey = fontOpt.id) }
                                            },
                                            label = {
                                                Text(fontOpt.displayName, fontFamily = chipFamily, maxLines = 1)
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedKey.supportsCustomText) {
                                val maxChars = if (selectedKey == CertElementKey.BODY_TEXT) 650 else 160
                                OutlinedTextField(
                                    value = activeSpec.customText,
                                    onValueChange = { txt ->
                                        config = config.withUpdated(selectedKey) { it.copy(customText = txt.take(maxChars)) }
                                    },
                                    label = {
                                        Text(
                                            when (selectedKey) {
                                                CertElementKey.BODY_TEXT -> "متن اصلی گواهینامه (خالی = متن خودکار پیش‌فرض)"
                                                CertElementKey.ATTENDEE_NAME -> "متن یا قالب نام فراگیر (خالی = نام خودکار فراگیر)"
                                                else -> "متن دلخواه (خالی = متن خودکار پیش‌فرض)"
                                            }
                                        )
                                    },
                                    minLines = if (selectedKey == CertElementKey.BODY_TEXT) 3 else 1,
                                    maxLines = if (selectedKey == CertElementKey.BODY_TEXT) 6 else 2,
                                    singleLine = selectedKey != CertElementKey.COMPANY_HEADER && selectedKey != CertElementKey.BODY_TEXT,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cert_custom_text_input")
                                )

                                if (selectedKey == CertElementKey.ATTENDEE_NAME) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AssistChip(
                                            onClick = {
                                                config = config.withUpdated(CertElementKey.ATTENDEE_NAME) { cur ->
                                                    val base = cur.customText.trim()
                                                    val updated = when {
                                                        base.isBlank() -> "جناب آقای / سرکار خانم {نام}"
                                                        base.contains("{نام}") -> base
                                                        else -> "$base {نام}"
                                                    }
                                                    cur.copy(customText = updated.take(160))
                                                }
                                            },
                                            label = { Text("درج نام خودکار {نام}") }
                                        )
                                        if (activeSpec.customText.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    config = config.withUpdated(CertElementKey.ATTENDEE_NAME) { it.copy(customText = "") }
                                                }
                                            ) {
                                                Text("بازگشت به نام خودکار", color = FailCrimson)
                                            }
                                        }
                                    }
                                    Text(
                                        "می‌توانید پیشوند دلخواه (مثل «مهندس {نام}») بنویسید یا یک متن اختصاصی جایگزین نام کنید.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (selectedKey == CertElementKey.BODY_TEXT) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                config = config.withUpdated(CertElementKey.BODY_TEXT) {
                                                    it.copy(customText = CertificateLayoutConfig.DEFAULT_BODY_TEMPLATE)
                                                }
                                            },
                                            modifier = Modifier.testTag("load_default_body_text_button")
                                        ) {
                                            Text("درج متن پیش‌فرض برای ویرایش")
                                        }
                                        if (activeSpec.customText.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    config = config.withUpdated(CertElementKey.BODY_TEXT) { it.copy(customText = "") }
                                                }
                                            ) {
                                                Text("بازگشت به حالت خودکار", color = FailCrimson)
                                            }
                                        }
                                    }
                                    Text(
                                        "افزودن متغیر خودکار به متن (با لمس اضافه می‌شود):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        bodyPlaceholders.forEach { (token, desc) ->
                                            AssistChip(
                                                onClick = {
                                                    config = config.withUpdated(CertElementKey.BODY_TEXT) { cur ->
                                                        val base = cur.customText.ifBlank { CertificateLayoutConfig.DEFAULT_BODY_TEMPLATE }
                                                        cur.copy(customText = "$base $token".take(650))
                                                    }
                                                },
                                                label = { Text("$desc $token") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Custom TTF/OTF Font Manager & Global Certificate Typography Card
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "فونت‌های متن گواهینامه (افزودن فایل .ttf)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { showFontsPanel = !showFontsPanel },
                                    modifier = Modifier.testTag("toggle_cert_fonts_panel")
                                ) {
                                    Icon(
                                        if (showFontsPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "باز و بسته کردن بخش فونت‌ها"
                                    )
                                }
                            }

                            Text(
                                "فونت پیش‌فرض کل متن گواهینامه:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(
                                    onClick = {
                                        ttfPicker.launch(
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
                                    leadingIcon = {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("افزودن .ttf") }
                                )
                                availableFonts.forEach { fontOpt ->
                                    val selected = config.defaultFontKey == fontOpt.id ||
                                        (config.defaultFontKey.isBlank() && fontOpt.id == CertificateFontManager.FONT_VAZIRMATN)
                                    val chipFamily = remember(fontOpt.id, fontRevision) {
                                        FontFamily(CertificateFontManager.resolveTypeface(context, fontOpt.id, tf))
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val targetId = if (fontOpt.id == CertificateFontManager.FONT_VAZIRMATN) "" else fontOpt.id
                                            config = config.applyFontToAllTextElements(targetId)
                                        },
                                        label = { Text(fontOpt.displayName, fontFamily = chipFamily, maxLines = 1) }
                                    )
                                }
                            }

                            if (showFontsPanel) {
                                HorizontalDivider()
                                OutlinedButton(
                                    onClick = {
                                        ttfPicker.launch(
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
                                        .height(48.dp)
                                        .testTag("add_ttf_font_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("افزودن فایل فونت TTF / OTF از حافظه")
                                }

                                val customFonts = availableFonts.filter { it.isCustom }
                                if (customFonts.isEmpty()) {
                                    Text(
                                        "هنوز فونت TTF اختصاصی به برنامه اضافه نشده است. می‌توانید فونت‌هایی مثل نستعلیق، بی‌نازنین، یکان یا شبنم (.ttf) را اضافه کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    customFonts.forEach { fontOpt ->
                                        val previewFamily = remember(fontOpt.id, fontRevision) {
                                            FontFamily(CertificateFontManager.resolveTypeface(context, fontOpt.id, tf))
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
                                                        "نمونه متن گواهینامه با این فونت",
                                                        fontFamily = previewFamily,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { config = config.applyFontToAllTextElements(fontOpt.id) }
                                                ) {
                                                    Text("اعمال روی کل گواهینامه")
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (CertificateFontManager.deleteCustomFont(context, fontOpt.id)) {
                                                            config = config.copy(
                                                                defaultFontKey = if (config.defaultFontKey == fontOpt.id) "" else config.defaultFontKey,
                                                                elements = config.elements.mapValues { (_, sp) ->
                                                                    if (sp.fontKey == fontOpt.id) sp.copy(fontKey = "") else sp
                                                                }
                                                            )
                                                            fontRevision++
                                                            Toast.makeText(context, "فونت حذف شد.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف فونت", tint = FailCrimson)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Upload & Manage Seals and Signatures directly in Certificate Template Settings
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "بارگذاری مهر شرکت و امضاهای قالب گواهینامه",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { showSealsPanel = !showSealsPanel },
                                    modifier = Modifier.testTag("toggle_cert_seals_panel")
                                ) {
                                    Icon(
                                        if (showSealsPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "باز و بسته کردن بخش مهر و امضا"
                                    )
                                }
                            }

                            if (showSealsPanel) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "نمایش مهر و امضا در پیش‌نمایش زنده",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Switch(checked = previewDigitalStamp, onCheckedChange = { previewDigitalStamp = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "حذف خودکار پس‌زمینه سفید هنگام بارگذاری",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Switch(checked = autoRemoveWhiteBg, onCheckedChange = { autoRemoveWhiteBg = it })
                                }

                                if (isAdmin) {
                                    OutlinedTextField(
                                        value = techDirectorName,
                                        onValueChange = { techDirectorName = it.take(160) },
                                        label = { Text("نام مدیر فنی امضاکننده") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                HorizontalDivider()

                                // Row 1: Company Stamp & Director Signature
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    SealSlotCard(
                                        title = "مهر شرکت",
                                        base64 = stampB64,
                                        enabled = isAdmin && !isProcessingImage,
                                        onUpload = { stampPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        onRemove = { stampB64 = "" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SealSlotCard(
                                        title = "امضای مدیریت",
                                        base64 = directorSigB64,
                                        enabled = isAdmin && !isProcessingImage,
                                        onUpload = { directorSigPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        onRemove = { directorSigB64 = "" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Row 2: Tech Director Signature & Course Instructor Signature
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    SealSlotCard(
                                        title = "امضای مدیر فنی",
                                        base64 = techDirectorSigB64,
                                        enabled = isAdmin && !isProcessingImage,
                                        onUpload = { techSigPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        onRemove = { techDirectorSigB64 = "" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SealSlotCard(
                                        title = "امضای مدرس دوره",
                                        base64 = courseInstructorSigB64,
                                        enabled = !isProcessingImage,
                                        onUpload = { instructorSigPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        onRemove = { courseInstructorSigB64 = "" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (!isAdmin) {
                                    Text(
                                        "نکته: مهر شرکت و امضای مدیریت/مدیر فنی فقط توسط مدیر سیستم قابل تغییر است؛ امضای مدرس این دوره را می‌توانید بارگذاری کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons
                    Button(
                        onClick = {
                            saveAllSealsIfChanged()
                            onSaveCourseLayout(templateStyle, config.toJson(), courseInstructorSigB64)
                        },
                        enabled = !isProcessingImage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_course_cert_layout_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره قالب، متن و مهر/امضاها")
                    }

                    if (isAdmin) {
                        OutlinedButton(
                            onClick = {
                                saveAllSealsIfChanged()
                                onSaveWorkspaceDefault(config.toJson())
                            },
                            enabled = !isProcessingImage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_workspace_cert_layout_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره به عنوان پیش‌فرض تمام دوره‌های شرکت")
                        }
                    }

                    Spacer(Modifier.navigationBarsPadding().height(36.dp))
                }
                }
            }
        }
    }

    if (pendingFontUri != null) {
        val uriToImport = pendingFontUri!!
        AlertDialog(
            onDismissRequest = { pendingFontUri = null },
            title = { Text("ثبت فونت جدید (.ttf)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pendingFontName,
                        onValueChange = { pendingFontName = it.take(60) },
                        label = { Text("نام نمایشی فونت در برنامه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "بلافاصله روی کل متن گواهینامه اعمال شود",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = applyImportedFontToWholeCert,
                            onCheckedChange = { applyImportedFontToWholeCert = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nameSnapshot = pendingFontName
                        val applyAll = applyImportedFontToWholeCert
                        pendingFontUri = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                CertificateFontManager.importFontFromUri(context, uriToImport, nameSnapshot)
                            }
                            result.onSuccess { opt ->
                                fontRevision++
                                if (applyAll) {
                                    config = config.applyFontToAllTextElements(opt.id)
                                } else if (selectedKey.supportsFont) {
                                    config = config.withUpdated(selectedKey) { it.copy(fontKey = opt.id) }
                                }
                                Toast.makeText(context, "فونت «${opt.displayName}» اضافه شد.", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "خطا در افزودن فونت", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("افزودن فونت")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFontUri = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun SealSlotCard(
    title: String,
    base64: String,
    enabled: Boolean,
    onUpload: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp = remember(base64) { DigitalSealHelper.decodeSealBitmap(base64) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (bmp != null) {
                Surface(color = Color.White, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(4.dp)
                    )
                }
            }
            OutlinedButton(
                onClick = onUpload,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (bmp == null) "بارگذاری" else "تغییر", maxLines = 1)
            }
            if (bmp != null && enabled) {
                TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = FailCrimson, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حذف", color = FailCrimson, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

package com.example.ui.components

import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CertElementKey
import com.example.model.CertificateLayoutConfig
import com.example.model.CourseAttendee
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.util.CertificateRenderer
import com.example.util.ShamsiCalendar
import kotlin.math.roundToInt

private val editorTemplateOptions = listOf(
    "BLACK_GOLD" to "طلایی-مشکی مدرن",
    "CLASSIC" to "کلاسیک فیروزه‌ای",
    "MODERN" to "مدرن سرمه‌ای",
    "GOLD" to "لوکس طلایی"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificateLayoutEditorDialog(
    workspace: Workspace,
    course: TrainingCourse,
    useDigitalStamp: Boolean,
    instructorSigBase64: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSaveCourseLayout: (templateStyle: String, layoutJson: String) -> Unit,
    onSaveWorkspaceDefault: (layoutJson: String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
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
    var selectedKey by remember { mutableStateOf(CertElementKey.ATTENDEE_NAME) }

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "طراحی و جابجایی چیدمان گواهینامه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "لمس و کشیدن روی پیش‌نمایش برای جابجایی هر بخش",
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive live A4 Landscape Preview
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 265.dp)
                            .aspectRatio(CertificateRenderer.PAGE_W / CertificateRenderer.PAGE_H)
                            .shadow(6.dp, RoundedCornerShape(10.dp))
                    ) {
                        // Force LTR coordinates for drag/tap matching native Android Canvas pixels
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
                                    CertificateRenderer.drawCertificate(
                                        canvas = canvas.nativeCanvas,
                                        targetW = size.width,
                                        targetH = size.height,
                                        tf = tf,
                                        workspace = workspace,
                                        course = course.copy(templateStyle = templateStyle),
                                        attendee = sampleAttendee,
                                        useDigitalStamp = useDigitalStamp,
                                        instructorSigBase64 = instructorSigBase64,
                                        layoutOverride = config,
                                        selectedKey = selectedKey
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

                // Controls pane (scrollable so small screens never clip bottom save buttons)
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
                                    // Reset EN_TITLE visibility sensibly if default was untouched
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        "موقعیت: افقی ${(activeSpec.x * 100).roundToInt()}٪ • عمودی ${(activeSpec.y * 100).roundToInt()}٪"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(x = it.x - 0.015f) } },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "انتقال به چپ")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(y = it.y - 0.015f) } },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "انتقال به بالا")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(y = it.y + 0.015f) } },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "انتقال به پایین")
                                        }
                                        FilledTonalIconButton(
                                            onClick = { config = config.withUpdated(selectedKey) { it.copy(x = it.x + 0.015f) } },
                                            modifier = Modifier.size(40.dp)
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
                                    valueRange = 0.55f..1.75f
                                )
                            }

                            if (selectedKey.supportsCustomText) {
                                OutlinedTextField(
                                    value = activeSpec.customText,
                                    onValueChange = { txt ->
                                        config = config.withUpdated(selectedKey) { it.copy(customText = txt.take(160)) }
                                    },
                                    label = { Text("متن دلخواه (خالی = متن خودکار پیش‌فرض)") },
                                    singleLine = selectedKey != CertElementKey.COMPANY_HEADER,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Action Buttons
                    Button(
                        onClick = { onSaveCourseLayout(templateStyle, config.toJson()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_course_cert_layout_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره چیدمان و قالب برای این دوره")
                    }

                    if (isAdmin) {
                        OutlinedButton(
                            onClick = { onSaveWorkspaceDefault(config.toJson()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_workspace_cert_layout_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره به عنوان چیدمان پیش‌فرض تمام دوره‌های شرکت")
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

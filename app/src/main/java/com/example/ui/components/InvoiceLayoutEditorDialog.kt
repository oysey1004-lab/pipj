package com.example.ui.components

import android.graphics.Typeface
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DocumentSealScope
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.Workspace
import com.example.ui.theme.FailCrimson
import com.example.util.DigitalSealHelper
import com.example.util.InvoiceSealRenderer
import com.example.util.ShamsiCalendar
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val sellerSigSourceOptions = listOf(
    "AUTO" to "خودکار (مدیریت یا کارشناس)",
    "DIRECTOR" to "فقط امضای مدیریت",
    "TECH_DIRECTOR" to "فقط امضای مدیر فنی",
    "EXPERT" to "فقط امضای کارشناس/مدرس"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceLayoutEditorDialog(
    workspace: Workspace,
    initialScope: DocumentSealScope = DocumentSealScope.INVOICE,
    isProforma: Boolean = false,
    expertDigitalSigBase64: String = "",
    inspectorStrokeData: String = "",
    clientStrokeData: String = "",
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSaveLayout: (invoiceLayoutJson: String) -> Unit,
    onSaveSeals: (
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

    var rootConfig by remember(workspace.id, workspace.invoiceLayoutJson) {
        mutableStateOf(InvoiceSealLayoutConfig.fromJson(workspace.invoiceLayoutJson))
    }
    var activeScope by remember(initialScope) { mutableStateOf(initialScope) }
    val activeConfig = remember(rootConfig, activeScope) { rootConfig.forScope(activeScope) }

    fun updateActiveScope(transform: (InvoiceSealLayoutConfig) -> InvoiceSealLayoutConfig) {
        val current = rootConfig.forScope(activeScope)
        rootConfig = rootConfig.withScope(activeScope, transform(current))
    }

    var selectedKey by remember { mutableStateOf(InvoiceSealElementKey.COMPANY_STAMP) }
    var previewAsProforma by remember(isProforma) { mutableStateOf(isProforma) }
    var previewDigitalStamp by remember(workspace.id) {
        mutableStateOf(workspace.useDigitalStampOnPdf)
    }

    var stampB64 by remember(workspace.id, workspace.stampImageBase64) {
        mutableStateOf(workspace.stampImageBase64)
    }
    var directorSigB64 by remember(workspace.id, workspace.directorSignatureBase64) {
        mutableStateOf(workspace.directorSignatureBase64)
    }
    var techDirectorSigB64 by remember(workspace.id, workspace.techDirectorSignatureBase64) {
        mutableStateOf(workspace.techDirectorSignatureBase64)
    }
    var showSealsPanel by remember { mutableStateOf(false) }
    var autoRemoveWhiteBg by remember { mutableStateOf(true) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val stampPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val enc = DigitalSealHelper.processSealOrSignatureFromUri(context, uri, autoRemoveWhiteBg)
                isProcessingImage = false
                if (enc != null) {
                    stampB64 = enc
                    selectedKey = InvoiceSealElementKey.COMPANY_STAMP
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
                    selectedKey = InvoiceSealElementKey.SELLER_SIG_IMG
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
                    selectedKey = InvoiceSealElementKey.TECH_SIG_IMG
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر امضای مدیر فنی", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val previewWorkspace = remember(workspace, stampB64, directorSigB64, techDirectorSigB64) {
        workspace.copy(
            stampImageBase64 = stampB64,
            directorSignatureBase64 = directorSigB64,
            techDirectorSignatureBase64 = techDirectorSigB64
        )
    }

    val latestRootConfig by rememberUpdatedState(rootConfig)
    val latestActiveScope by rememberUpdatedState(activeScope)
    val latestActiveConfig by rememberUpdatedState(activeConfig)
    val latestSelected by rememberUpdatedState(selectedKey)

    fun saveSealsIfChanged() {
        if (!isAdmin) return
        val changed = stampB64 != workspace.stampImageBase64 ||
            directorSigB64 != workspace.directorSignatureBase64 ||
            techDirectorSigB64 != workspace.techDirectorSignatureBase64
        if (changed) {
            onSaveSeals(stampB64, directorSigB64, workspace.techDirectorName, techDirectorSigB64)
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
                                "طراح محل مهر و امضا — ${activeScope.labelFa}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "مکان، مقیاس، نمایش و عنوان مهر و امضاهای هر سند کاملاً قابل تنظیم است",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بستن ویرایشگر مهر اسناد")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val def = InvoiceSealLayoutConfig.defaultForScope(activeScope)
                                updateActiveScope { def }
                            },
                            modifier = Modifier.testTag("reset_invoice_seal_layout_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "بازگردانی چیدمان پیش‌فرض این سند")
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
                val previewMaxHeight = (maxHeight * 0.24f).coerceIn(110.dp, 195.dp)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Document Scope Selector Bar (All 9 Document Types)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DocumentSealScope.entries.forEach { docScope ->
                            FilterChip(
                                selected = activeScope == docScope,
                                onClick = { activeScope = docScope },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text(docScope.labelFa, maxLines = 1) },
                                modifier = Modifier.testTag("seal_scope_chip_${docScope.name.lowercase()}")
                            )
                        }
                    }

                    // Live WYSIWYG Footer Zone Preview
                    Box(
                        modifier = Modifier
                            .widthIn(max = 580.dp)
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
                                .aspectRatio(InvoiceSealRenderer.FOOTER_W / InvoiceSealRenderer.FOOTER_H)
                                .shadow(5.dp, RoundedCornerShape(10.dp))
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
                                                val hit = InvoiceSealLayoutConfig.hitTestElement(
                                                    offset.x / w,
                                                    offset.y / h,
                                                    latestActiveConfig
                                                )
                                                if (hit != null) selectedKey = hit
                                            }
                                        }
                                        .pointerInput(Unit) {
                                            var draggingKey: InvoiceSealElementKey? = null
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                                    val hit = InvoiceSealLayoutConfig.hitTestElement(
                                                        startOffset.x / w,
                                                        startOffset.y / h,
                                                        latestActiveConfig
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
                                                    val curScope = latestActiveScope
                                                    val curCfg = latestRootConfig.forScope(curScope)
                                                    val updatedScope = curCfg.withUpdated(target) { cur ->
                                                        cur.copy(
                                                            x = cur.x + dragAmount.x / w,
                                                            y = cur.y + dragAmount.y / h
                                                        )
                                                    }
                                                    rootConfig = latestRootConfig.withScope(curScope, updatedScope)
                                                }
                                            )
                                        }
                                ) {
                                    drawIntoCanvas { canvas ->
                                        val nc = canvas.nativeCanvas
                                        nc.save()
                                        nc.scale(
                                            size.width / InvoiceSealRenderer.FOOTER_W,
                                            size.height / InvoiceSealRenderer.FOOTER_H
                                        )
                                        InvoiceSealRenderer.drawFooter(
                                            canvas = nc,
                                            tf = tf,
                                            originX = 0f,
                                            originY = 0f,
                                            config = activeConfig,
                                            workspace = previewWorkspace,
                                            isProforma = activeScope.showProformaOption && previewAsProforma,
                                            useDigitalStamp = previewDigitalStamp,
                                            inspectorStrokeData = inspectorStrokeData,
                                            clientStrokeData = clientStrokeData,
                                            expertDigitalSigBase64 = expertDigitalSigBase64,
                                            sellerFallbackTitle = activeScope.defaultSellerTitle,
                                            clientFallbackTitle = activeScope.defaultClientTitle,
                                            thirdFallbackTitle = activeScope.defaultThirdTitle,
                                            selectedKey = selectedKey,
                                            isEditorPreview = true
                                        )
                                        nc.restore()
                                    }
                                }
                            }
                        }
                    }

                    // Element selection chips with per-element visibility indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InvoiceSealElementKey.entries.forEach { key ->
                            val spec = activeConfig.spec(key)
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

                    // Scrollable controls
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val activeSpec = activeConfig.spec(selectedKey)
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
                                        Text(
                                            if (activeSpec.visible) "نمایش فعال" else "مخفی (اختیاری)",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Switch(
                                            checked = activeSpec.visible,
                                            onCheckedChange = { vis ->
                                                updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(visible = vis) } }
                                            }
                                        )
                                    }
                                }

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
                                                onClick = { updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(x = it.x - 0.02f) } } },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "انتقال به چپ")
                                            }
                                            FilledTonalIconButton(
                                                onClick = { updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(y = it.y - 0.025f) } } },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                            ) {
                                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "انتقال به بالا")
                                            }
                                            FilledTonalIconButton(
                                                onClick = { updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(y = it.y + 0.025f) } } },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                            ) {
                                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "انتقال به پایین")
                                            }
                                            FilledTonalIconButton(
                                                onClick = { updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(x = it.x + 0.02f) } } },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(44.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "انتقال به راست")
                                            }
                                        }
                                    }
                                }

                                Column {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("اندازه و مقیاس: ${(activeSpec.scale * 100).roundToInt()}٪"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Slider(
                                        value = activeSpec.scale,
                                        onValueChange = { sc ->
                                            updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(scale = sc) } }
                                        },
                                        valueRange = 0.45f..2.0f
                                    )
                                }

                                if (selectedKey.supportsCustomText) {
                                    OutlinedTextField(
                                        value = activeSpec.customText,
                                        onValueChange = { txt ->
                                            updateActiveScope { c -> c.withUpdated(selectedKey) { it.copy(customText = txt.take(80)) } }
                                        },
                                        label = { Text("عنوان کادر (خالی = عنوان پیش‌فرض سند)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("invoice_seal_custom_title_input")
                                    )
                                }
                            }
                        }

                        // Signature Source & Scope Options
                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("تنظیمات امضا و پیش‌نمایش (${activeScope.labelFa})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (activeScope.showProformaOption) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { updateActiveScope { it.copy(showSealsOnProforma = !it.showSealsOnProforma) } },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "درج مهر و امضای دیجیتال روی پیش‌فاکتورها (در فاکتور رسمی همیشه طبق تیک المان‌ها چاپ می‌شود)",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Switch(
                                            checked = activeConfig.showSealsOnProforma,
                                            onCheckedChange = { checked ->
                                                updateActiveScope { it.copy(showSealsOnProforma = checked) }
                                            },
                                            modifier = Modifier.testTag("invoice_proforma_seals_switch")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { previewAsProforma = !previewAsProforma },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "پیش‌نمایش در حالت پیش‌فاکتور",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Switch(
                                            checked = previewAsProforma,
                                            onCheckedChange = { previewAsProforma = it },
                                            modifier = Modifier.testTag("invoice_preview_proforma_switch")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { previewDigitalStamp = !previewDigitalStamp },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "نمایش مهر و امضای دیجیتال در پیش‌نمایش",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (!previewDigitalStamp) {
                                            Text(
                                                "مهر و امضای دیجیتال در پیش‌نمایش خاموش است",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Switch(
                                        checked = previewDigitalStamp,
                                        onCheckedChange = { previewDigitalStamp = it },
                                        modifier = Modifier.testTag("invoice_preview_digital_stamp_switch")
                                    )
                                }
                                Text("منبع تصویر امضای اول (صادرکننده / مجری):", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    sellerSigSourceOptions.forEach { (srcKey, srcLabel) ->
                                        FilterChip(
                                            selected = activeConfig.sellerSigSource == srcKey,
                                            onClick = { updateActiveScope { it.copy(sellerSigSource = srcKey) } },
                                            label = { Text(srcLabel, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }

                        // Seal Images Management (Admin)
                        Card(shape = MaterialTheme.shapes.medium) {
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
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "بارگذاری یا تغییر تصاویر مهر و امضا",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(onClick = { showSealsPanel = !showSealsPanel }) {
                                        Icon(
                                            if (showSealsPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "باز و بسته کردن پنل بارگذاری مهر و امضا"
                                        )
                                    }
                                }
                                if (showSealsPanel) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("حذف خودکار پس‌زمینه سفید هنگام بارگذاری", style = MaterialTheme.typography.bodySmall)
                                        Switch(checked = autoRemoveWhiteBg, onCheckedChange = { autoRemoveWhiteBg = it })
                                    }
                                    HorizontalDivider()
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        InvoiceSealSlotCard(
                                            title = "مهر شرکت",
                                            base64 = stampB64,
                                            enabled = isAdmin && !isProcessingImage,
                                            onUpload = { stampPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            onRemove = { stampB64 = "" },
                                            modifier = Modifier.weight(1f).widthIn(min = 100.dp)
                                        )
                                        InvoiceSealSlotCard(
                                            title = "امضای مدیریت",
                                            base64 = directorSigB64,
                                            enabled = isAdmin && !isProcessingImage,
                                            onUpload = { directorSigPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            onRemove = { directorSigB64 = "" },
                                            modifier = Modifier.weight(1f).widthIn(min = 100.dp)
                                        )
                                        InvoiceSealSlotCard(
                                            title = "امضای مدیر فنی",
                                            base64 = techDirectorSigB64,
                                            enabled = isAdmin && !isProcessingImage,
                                            onUpload = { techSigPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            onRemove = { techDirectorSigB64 = "" },
                                            modifier = Modifier.weight(1f).widthIn(min = 100.dp)
                                        )
                                    }
                                    if (!isAdmin) {
                                        Text(
                                            "نکته: تغییر تصاویر مهر شرکت و امضا فقط توسط مدیر سیستم انجام می‌شود؛ چیدمان و نمایش مهر روی اسناد برای حسابدار نیز قابل تنظیم است.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                saveSealsIfChanged()
                                onSaveLayout(rootConfig.toJson())
                            },
                            enabled = !isProcessingImage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_invoice_seal_layout_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره چیدمان مهر و امضای همه مستندات")
                        }
                        Spacer(Modifier.height(36.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceSealSlotCard(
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
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            if (bmp != null) {
                Surface(color = Color.White, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(3.dp)
                    )
                }
            }
            OutlinedButton(
                onClick = onUpload,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (bmp == null) "آپلود" else "تغییر", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            if (bmp != null && enabled) {
                TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = FailCrimson, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("حذف", color = FailCrimson, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

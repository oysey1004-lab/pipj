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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.FilterChipDefaults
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
import com.example.ui.theme.PassEmerald
import com.example.util.DigitalSealHelper
import com.example.util.InvoiceSealRenderer
import com.example.util.ShamsiCalendar
import kotlinx.coroutines.launch
import kotlin.math.abs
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
    sellerSignerNameFallback: String = "",
    thirdSignerNameFallback: String = "",
    directorSignerNameFallback: String = "",
    clientSignerNameFallback: String = "",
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

    var previewAsProforma by remember(isProforma) { mutableStateOf(isProforma) }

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
                                "طراح کادر یکپارچه مهر و امضا — ${activeScope.labelFa}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "کادر یکپارچه، نمایش جداگانه کادر/امضای هر فرد، نام امضاکننده و مکان مهر",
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
                val isInspection = activeScope == DocumentSealScope.INSPECTION_REPORT
                val previewMaxHeight = if (isInspection) {
                    (maxHeight * 0.30f).coerceIn(145.dp, 240.dp)
                } else {
                    (maxHeight * 0.25f).coerceIn(120.dp, 210.dp)
                }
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

                    // Live Unified WYSIWYG Footer Zone Preview (ALL 9 scopes)
                    Box(
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val studioTotalH = InvoiceSealRenderer.studioTotalHeight(activeScope, activeConfig)
                        val canvasRatio = InvoiceSealRenderer.FOOTER_W / studioTotalH
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = previewMaxHeight)
                                .aspectRatio(canvasRatio)
                                .shadow(5.dp, RoundedCornerShape(10.dp))
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.White)
                                        .pointerInput(activeScope) {
                                            detectTapGestures { offset ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val curScope = latestActiveScope
                                                val curCfg = latestActiveConfig
                                                val curTotalH = InvoiceSealRenderer.studioTotalHeight(curScope, curCfg)
                                                val nx = (offset.x / w).coerceIn(0.06f, 0.94f)
                                                val py = (offset.y / h) * curTotalH
                                                if (curScope == DocumentSealScope.INSPECTION_REPORT) {
                                                    val nextAttach = if (py < InvoiceSealRenderer.STUDIO_CERT_SPLIT_Y) {
                                                        InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE
                                                    } else {
                                                        InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES
                                                    }
                                                    val nextNormY = if (nextAttach == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) {
                                                        (py - InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP) /
                                                            (InvoiceSealRenderer.STUDIO_CERT_ZONE_BOTTOM - InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP)
                                                    } else {
                                                        (py - InvoiceSealRenderer.STUDIO_CERT_SIG_TOP) / InvoiceSealRenderer.FOOTER_H
                                                    }
                                                    updateActiveScope { c ->
                                                        c.copy(stampAttachment = nextAttach)
                                                            .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { sp ->
                                                                sp.copy(x = nx, y = nextNormY)
                                                            }
                                                    }
                                                } else {
                                                    val nextNormY = (py / InvoiceSealRenderer.FOOTER_H).coerceIn(0.10f, 0.90f)
                                                    updateActiveScope { c ->
                                                        c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { sp ->
                                                            sp.copy(x = nx, y = nextNormY)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .pointerInput(activeScope) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val curScope = latestActiveScope
                                                val curCfg = latestRootConfig.forScope(curScope)
                                                val sp = curCfg.spec(InvoiceSealElementKey.COMPANY_STAMP)
                                                val curTotalH = InvoiceSealRenderer.studioTotalHeight(curScope, curCfg)
                                                val curPx = sp.x * InvoiceSealRenderer.FOOTER_W
                                                val nextPx = (curPx + dragAmount.x * (InvoiceSealRenderer.FOOTER_W / w))
                                                    .coerceIn(0.06f * InvoiceSealRenderer.FOOTER_W, 0.94f * InvoiceSealRenderer.FOOTER_W)

                                                val updatedScope = if (curScope == DocumentSealScope.INSPECTION_REPORT) {
                                                    val curPy = if (curCfg.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) {
                                                        InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP +
                                                            sp.y * (InvoiceSealRenderer.STUDIO_CERT_ZONE_BOTTOM - InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP)
                                                    } else {
                                                        InvoiceSealRenderer.STUDIO_CERT_SIG_TOP + sp.y * InvoiceSealRenderer.FOOTER_H
                                                    }
                                                    val nextPy = (curPy + dragAmount.y * (curTotalH / h))
                                                        .coerceIn(10f, curTotalH - 12f)
                                                    val nextAttach = if (nextPy < InvoiceSealRenderer.STUDIO_CERT_SPLIT_Y) {
                                                        InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE
                                                    } else {
                                                        InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES
                                                    }
                                                    val nextNormY = if (nextAttach == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE) {
                                                        (nextPy - InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP) /
                                                            (InvoiceSealRenderer.STUDIO_CERT_ZONE_BOTTOM - InvoiceSealRenderer.STUDIO_CERT_ZONE_TOP)
                                                    } else {
                                                        (nextPy - InvoiceSealRenderer.STUDIO_CERT_SIG_TOP) / InvoiceSealRenderer.FOOTER_H
                                                    }
                                                    curCfg.copy(stampAttachment = nextAttach)
                                                        .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { cur ->
                                                            cur.copy(x = nextPx / InvoiceSealRenderer.FOOTER_W, y = nextNormY)
                                                        }
                                                } else {
                                                    val curPy = sp.y * InvoiceSealRenderer.FOOTER_H
                                                    val nextPy = (curPy + dragAmount.y * (curTotalH / h))
                                                        .coerceIn(10f, curTotalH - 12f)
                                                    val nextNormY = (nextPy / InvoiceSealRenderer.FOOTER_H).coerceIn(0.10f, 0.90f)
                                                    curCfg.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { cur ->
                                                        cur.copy(x = nextPx / InvoiceSealRenderer.FOOTER_W, y = nextNormY)
                                                    }
                                                }
                                                rootConfig = latestRootConfig.withScope(curScope, updatedScope)
                                            }
                                        }
                                ) {
                                    drawIntoCanvas { canvas ->
                                        val nc = canvas.nativeCanvas
                                        nc.save()
                                        nc.scale(
                                            size.width / InvoiceSealRenderer.FOOTER_W,
                                            size.height / studioTotalH
                                        )
                                        InvoiceSealRenderer.drawUnifiedStudioPreview(
                                            canvas = nc,
                                            tf = tf,
                                            scope = activeScope,
                                            config = activeConfig,
                                            workspace = previewWorkspace,
                                            isProforma = activeScope.showProformaOption && previewAsProforma,
                                            useDigitalStamp = true,
                                            inspectorStrokeData = inspectorStrokeData,
                                            clientStrokeData = clientStrokeData,
                                            expertDigitalSigBase64 = expertDigitalSigBase64,
                                            sellerSignerNameFallback = sellerSignerNameFallback,
                                            thirdSignerNameFallback = thirdSignerNameFallback,
                                            directorSignerNameFallback = directorSignerNameFallback,
                                            clientSignerNameFallback = clientSignerNameFallback
                                        )
                                        nc.restore()
                                    }
                                }
                            }
                        }
                    }

                    // Scrollable Controls
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val stampSpec = activeConfig.spec(InvoiceSealElementKey.COMPANY_STAMP)
                        val attachToCert = isInspection &&
                            activeConfig.stampAttachment == InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE

                        // 1. Movable / Attachable Company Stamp Card
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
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
                                        "مهر شرکت (مکان، اندازه و نمایش)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (stampSpec.visible) "مهر فعال" else "مهر مخفی",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Switch(
                                            checked = stampSpec.visible,
                                            onCheckedChange = { vis ->
                                                updateActiveScope { c ->
                                                    c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(visible = vis) }
                                                }
                                            },
                                            modifier = Modifier.testTag("cert_stamp_visible_switch")
                                        )
                                    }
                                }

                                Text(
                                    "مهر را روی بوم بالا بکشید یا از دکمه‌های جایگذاری سریع زیر استفاده کنید:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isInspection) {
                                        FilterChip(
                                            selected = attachToCert,
                                            onClick = {
                                                updateActiveScope { c ->
                                                    c.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE)
                                                        .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) {
                                                            it.copy(x = 0.55f, y = 0.50f, visible = true)
                                                        }
                                                }
                                            },
                                            label = { Text("الصاق روی گواهینامه (بخش QR)") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("cert_stamp_attach_certificate_chip")
                                        )
                                    }
                                    FilterChip(
                                        selected = !attachToCert && stampSpec.x >= 0.65f,
                                        onClick = {
                                            updateActiveScope { c ->
                                                c.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES)
                                                    .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) {
                                                        it.copy(x = 0.84f, y = 0.52f, visible = true)
                                                    }
                                            }
                                        },
                                        label = { Text(if (isInspection) "روی امضای بازرس" else "سمت راست کادر") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cert_stamp_attach_inspector_chip")
                                    )
                                    FilterChip(
                                        selected = !attachToCert && stampSpec.x in 0.34f..0.64f,
                                        onClick = {
                                            updateActiveScope { c ->
                                                c.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES)
                                                    .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) {
                                                        it.copy(x = 0.50f, y = 0.52f, visible = true)
                                                    }
                                            }
                                        },
                                        label = { Text("وسط کادر امضاها") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cert_stamp_attach_center_chip")
                                    )
                                    FilterChip(
                                        selected = !attachToCert && stampSpec.x < 0.34f,
                                        onClick = {
                                            updateActiveScope { c ->
                                                c.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES)
                                                    .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) {
                                                        it.copy(x = 0.16f, y = 0.52f, visible = true)
                                                    }
                                            }
                                        },
                                        label = { Text("سمت چپ کادر") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cert_stamp_attach_left_chip")
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val locLabel = if (attachToCert) "روی گواهینامه" else "روی کادر امضاها"
                                    Text(
                                        ShamsiCalendar.toPersianDigits(
                                            "محل: $locLabel • X=${(stampSpec.x * 100).roundToInt()}٪ • Y=${(stampSpec.y * 100).roundToInt()}٪"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    updateActiveScope { c ->
                                                        c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = it.x - 0.03f) }
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                                            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "انتقال مهر به چپ") }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    updateActiveScope { c ->
                                                        c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(y = it.y - 0.04f) }
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                                            ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "انتقال مهر به بالا") }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    updateActiveScope { c ->
                                                        c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(y = it.y + 0.04f) }
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                                            ) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "انتقال مهر به پایین") }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    updateActiveScope { c ->
                                                        c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = it.x + 0.03f) }
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                                            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "انتقال مهر به راست") }
                                        }
                                    }
                                }

                                Column {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("اندازه مهر: ${(stampSpec.scale * 100).roundToInt()}٪"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Slider(
                                        value = stampSpec.scale,
                                        onValueChange = { sc ->
                                            updateActiveScope { c ->
                                                c.withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(scale = sc) }
                                            }
                                        },
                                        valueRange = 0.45f..2.0f
                                    )
                                }
                            }
                        }

                        // 2. Unified Signature Box Settings & 4 Signer Slot Cards
                        val sellerSpec = activeConfig.spec(InvoiceSealElementKey.SELLER_BOX)
                        val thirdSpec = activeConfig.spec(InvoiceSealElementKey.THIRD_BOX)
                        val dirSpec = activeConfig.spec(InvoiceSealElementKey.SELLER_SIG_IMG)
                        val clientSpec = activeConfig.spec(InvoiceSealElementKey.CLIENT_BOX)
                        val autoNames = remember(
                            activeScope,
                            activeConfig.sellerSigSource,
                            previewWorkspace,
                            sellerSignerNameFallback,
                            thirdSignerNameFallback,
                            directorSignerNameFallback,
                            clientSignerNameFallback
                        ) {
                            activeConfig.resolveAutoSignerNames(
                                scope = activeScope,
                                workspace = previewWorkspace,
                                sellerSignerNameFallback = sellerSignerNameFallback,
                                thirdSignerNameFallback = thirdSignerNameFallback,
                                directorSignerNameFallback = directorSignerNameFallback,
                                clientSignerNameFallback = clientSignerNameFallback
                            )
                        }

                        Card(shape = MaterialTheme.shapes.medium) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "کادر امضای یکپارچه و تنظیم امضاکنندگان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "تمامی اسناد دارای کادر امضای یکپارچه با خط‌چین عمودی هستند. برای هر فرد می‌توانید «کادر امضا» (جهت امضای دستی روی برگه) و «خود امضا» (امضای دیجیتال) را جداگانه فعال یا مخفی کرده و نام فرد را ویرایش کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Column {
                                    Text(
                                        ShamsiCalendar.toPersianDigits("ارتفاع کادر یکپارچه امضاها: ${(activeConfig.unifiedBoxScale * 100).roundToInt()}٪"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Slider(
                                        value = activeConfig.unifiedBoxScale,
                                        onValueChange = { bs ->
                                            updateActiveScope { it.copy(unifiedBoxScale = bs.coerceIn(0.70f, 1.65f)) }
                                        },
                                        valueRange = 0.70f..1.65f,
                                        modifier = Modifier.testTag("cert_unified_box_scale_slider")
                                    )
                                }

                                if (activeScope.showProformaOption) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { updateActiveScope { it.copy(showSealsOnProforma = !it.showSealsOnProforma) } },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "درج مهر و امضای دیجیتال روی پیش‌فاکتورها",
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

                                if (!isInspection) {
                                    Text("منبع تصویر امضای ستون اول (${activeScope.primaryRoleLabel}):", style = MaterialTheme.typography.labelMedium)
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        sellerSigSourceOptions.forEach { (srcKey, srcLabel) ->
                                            FilterChip(
                                                selected = activeConfig.sellerSigSource == srcKey,
                                                onClick = { updateActiveScope { it.copy(sellerSigSource = srcKey) } },
                                                label = { Text(srcLabel, maxLines = 1) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider()

                                // Slot 1: Primary Issuer / Inspector / Seller
                                UnifiedSignerSlotEditorCard(
                                    slotTag = "seller",
                                    roleLabel = activeScope.primaryRoleLabel,
                                    defaultTitle = activeScope.defaultSellerTitle,
                                    boxVisible = sellerSpec.visible,
                                    showSignature = sellerSpec.showSignature,
                                    customTitle = sellerSpec.customText,
                                    signerName = sellerSpec.signerName,
                                    autoResolvedName = autoNames.sellerAutoName,
                                    sigScale = sellerSpec.sigScale,
                                    onToggleBox = { nextVis ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(visible = nextVis) }
                                        }
                                    },
                                    onToggleSignature = { nextSig ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(showSignature = nextSig) }
                                        }
                                    },
                                    onTitleChange = { txt ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(customText = txt.take(80)) }
                                        }
                                    },
                                    onSignerNameChange = { nm ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(signerName = nm.take(80)) }
                                        }
                                    },
                                    onSigScaleChange = { sc ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(sigScale = sc) }
                                        }
                                    }
                                )

                                // Slot 2: Technical Director / Finance / Audit
                                UnifiedSignerSlotEditorCard(
                                    slotTag = "third",
                                    roleLabel = activeScope.thirdRoleLabel,
                                    defaultTitle = activeScope.defaultThirdTitle,
                                    boxVisible = thirdSpec.visible,
                                    showSignature = thirdSpec.showSignature,
                                    customTitle = thirdSpec.customText,
                                    signerName = thirdSpec.signerName,
                                    autoResolvedName = autoNames.thirdAutoName,
                                    sigScale = thirdSpec.sigScale,
                                    onToggleBox = { nextVis ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(visible = nextVis) }
                                        }
                                    },
                                    onToggleSignature = { nextSig ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(showSignature = nextSig) }
                                        }
                                    },
                                    onTitleChange = { txt ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(customText = txt.take(80)) }
                                        }
                                    },
                                    onSignerNameChange = { nm ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(signerName = nm.take(80)) }
                                        }
                                    },
                                    onSigScaleChange = { sc ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(sigScale = sc) }
                                        }
                                    }
                                )

                                // Slot 3: Dedicated Managing Director column
                                val effectiveDirScale = if (abs(dirSpec.sigScale - 1.0f) > 0.002f) {
                                    dirSpec.sigScale
                                } else {
                                    dirSpec.scale
                                }
                                UnifiedSignerSlotEditorCard(
                                    slotTag = "director",
                                    roleLabel = "مدیرعامل (ستون مستقل)",
                                    defaultTitle = "تأیید مدیرعامل",
                                    boxVisible = activeConfig.includeDirectorSig,
                                    showSignature = dirSpec.showSignature,
                                    customTitle = dirSpec.customText,
                                    signerName = dirSpec.signerName,
                                    autoResolvedName = autoNames.directorAutoName,
                                    sigScale = effectiveDirScale,
                                    onToggleBox = { nextVis ->
                                        updateActiveScope { c ->
                                            c.copy(includeDirectorSig = nextVis)
                                                .withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(visible = nextVis) }
                                        }
                                    },
                                    onToggleSignature = { nextSig ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(showSignature = nextSig) }
                                        }
                                    },
                                    onTitleChange = { txt ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(customText = txt.take(80)) }
                                        }
                                    },
                                    onSignerNameChange = { nm ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(signerName = nm.take(80)) }
                                        }
                                    },
                                    onSigScaleChange = { sc ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) {
                                                it.copy(sigScale = sc, scale = sc)
                                            }
                                        }
                                    }
                                )

                                // Slot 4: Client / Counterparty / Instructor / Recipient
                                UnifiedSignerSlotEditorCard(
                                    slotTag = "client",
                                    roleLabel = activeScope.clientRoleLabel,
                                    defaultTitle = activeScope.defaultClientTitle,
                                    boxVisible = clientSpec.visible,
                                    showSignature = clientSpec.showSignature,
                                    customTitle = clientSpec.customText,
                                    signerName = clientSpec.signerName,
                                    autoResolvedName = autoNames.clientAutoName,
                                    sigScale = clientSpec.sigScale,
                                    onToggleBox = { nextVis ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(visible = nextVis) }
                                        }
                                    },
                                    onToggleSignature = { nextSig ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(showSignature = nextSig) }
                                        }
                                    },
                                    onTitleChange = { txt ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(customText = txt.take(80)) }
                                        }
                                    },
                                    onSignerNameChange = { nm ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(signerName = nm.take(80)) }
                                        }
                                    },
                                    onSigScaleChange = { sc ->
                                        updateActiveScope { c ->
                                            c.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(sigScale = sc) }
                                        }
                                    }
                                )
                            }
                        }

                        // 3. Seal Images Management (Admin)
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
                                            "نکته: تغییر تصاویر مهر شرکت و امضا فقط توسط مدیر سیستم انجام می‌شود؛ چیدمان و نمایش مهر و کادرهای امضا برای کارشناس/حسابدار نیز قابل تنظیم است.",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedSignerSlotEditorCard(
    slotTag: String,
    roleLabel: String,
    defaultTitle: String,
    boxVisible: Boolean,
    showSignature: Boolean,
    customTitle: String,
    signerName: String,
    autoResolvedName: String,
    sigScale: Float,
    onToggleBox: (Boolean) -> Unit,
    onToggleSignature: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onSignerNameChange: (String) -> Unit,
    onSigScaleChange: (Float) -> Unit
) {
    val badgeText = when {
        !boxVisible -> "کادر مخفی"
        showSignature -> "کادر + امضای دیجیتال ✓"
        else -> "کادر خالی (امضای دستی)"
    }
    val badgeBg = when {
        !boxVisible -> MaterialTheme.colorScheme.surfaceVariant
        showSignature -> PassEmerald.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = when {
        !boxVisible -> MaterialTheme.colorScheme.onSurfaceVariant
        showSignature -> PassEmerald
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (boxVisible) 0.34f else 0.18f),
        border = BorderStroke(
            width = 1.dp,
            color = if (boxVisible) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("signer_slot_card_$slotTag")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    roleLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Dual Independent Toggle Buttons (48dp touch targets)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = boxVisible,
                    onClick = { onToggleBox(!boxVisible) },
                    leadingIcon = {
                        Icon(
                            if (boxVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (boxVisible) "کادر امضا: پدیدار ✓" else "کادر امضا: مخفی",
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 135.dp)
                        .heightIn(min = 48.dp)
                        .testTag("signer_box_toggle_$slotTag")
                )
                FilterChip(
                    selected = boxVisible && showSignature,
                    enabled = boxVisible,
                    onClick = { onToggleSignature(!showSignature) },
                    leadingIcon = {
                        Icon(
                            if (showSignature) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (showSignature) "خود امضا: دیجیتال ✓" else "خود امضا: خالی (دستی)",
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PassEmerald.copy(alpha = 0.16f),
                        selectedLabelColor = PassEmerald
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 135.dp)
                        .heightIn(min = 48.dp)
                        .testTag("signer_sig_toggle_$slotTag")
                )
            }

            OutlinedTextField(
                value = customTitle,
                onValueChange = onTitleChange,
                label = { Text("عنوان جایگاه") },
                placeholder = { Text(defaultTitle) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signer_title_input_$slotTag")
            )

            OutlinedTextField(
                value = signerName,
                onValueChange = onSignerNameChange,
                label = { Text("نام فرد امضاکننده (قابل ویرایش)") },
                placeholder = {
                    Text(
                        if (autoResolvedName.isNotBlank()) "خودکار: $autoResolvedName"
                        else "نام و نام خانوادگی (اختیاری)"
                    )
                },
                trailingIcon = {
                    if (signerName.isNotBlank()) {
                        IconButton(onClick = { onSignerNameChange("") }) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "بازگشت به نام خودکار")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signer_name_input_$slotTag")
            )

            if (boxVisible) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        ShamsiCalendar.toPersianDigits("اندازه امضا: ${(sigScale * 100).roundToInt()}٪"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = sigScale,
                        onValueChange = onSigScaleChange,
                        valueRange = 0.45f..2.0f,
                        modifier = Modifier.testTag("signer_sig_scale_slider_$slotTag")
                    )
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

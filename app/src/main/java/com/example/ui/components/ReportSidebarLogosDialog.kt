package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Workspace
import com.example.ui.theme.FailCrimson
import com.example.util.DigitalSealHelper
import kotlinx.coroutines.launch

@Composable
fun ReportSidebarLogosDialog(
    initialLogos: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var draftLogos by remember(initialLogos) {
        mutableStateOf(
            initialLogos.map { it.trim() }.filter { it.isNotBlank() }.take(Workspace.MAX_REPORT_SIDEBAR_LOGOS)
        )
    }
    var removeLightBackground by remember { mutableStateOf(true) }
    var isProcessing by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(Workspace.MAX_REPORT_SIDEBAR_LOGOS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remaining = Workspace.MAX_REPORT_SIDEBAR_LOGOS - draftLogos.size
        if (remaining <= 0) {
            Toast.makeText(
                context,
                "حداکثر ${Workspace.MAX_REPORT_SIDEBAR_LOGOS} لوگو قابل ثبت است.",
                Toast.LENGTH_SHORT
            ).show()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isProcessing = true
            try {
                val added = mutableListOf<String>()
                for (uri in uris.take(remaining)) {
                    val encoded = DigitalSealHelper.processPartnerLogoFromUri(
                        context = context,
                        uri = uri,
                        removeLightBackground = removeLightBackground
                    )
                    if (!encoded.isNullOrBlank()) {
                        added.add(encoded)
                    }
                }
                if (added.isNotEmpty()) {
                    draftLogos = (draftLogos + added).take(Workspace.MAX_REPORT_SIDEBAR_LOGOS)
                    Toast.makeText(context, "${added.size} لوگو به کادر اضافه شد.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر انتخاب‌شده.", Toast.LENGTH_SHORT).show()
                }
            } finally {
                isProcessing = false
            }
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "لوگوهای کادر سمت راست گواهینامه (هم‌اندازه ارتفاع هدر)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "لوگوها در همه صفحات گواهینامه ارزیابی ایمنی، زیر هدر در کادر روشن با پس‌زمینه نقطه‌چین در سمت راست به عرض ۲۴ میلی‌متر (هم‌اندازه ارتفاع هدر) از بالا به پایین به صورت مساوی تقسیم و چاپ می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "حذف خودکار پس‌زمینه سفید هنگام افزودن",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = removeLightBackground,
                        onCheckedChange = { removeLightBackground = it },
                        modifier = Modifier.testTag("report_logos_remove_bg_switch")
                    )
                }

                OutlinedButton(
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isProcessing && draftLogos.size < Workspace.MAX_REPORT_SIDEBAR_LOGOS,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_report_sidebar_logo_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "افزودن لوگو", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن لوگوی شرکت (${draftLogos.size} از ${Workspace.MAX_REPORT_SIDEBAR_LOGOS})")
                }

                if (isProcessing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 220.dp, max = 420.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live light-background sidebar preview matching header height (24mm)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "پیش‌نمایش کادر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .width(68.dp)
                                .fillMaxHeight()
                        ) {
                            if (draftLogos.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "۲۴ میلی‌متر\n(هم‌اندازه هدر)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                    draftLogos.forEachIndexed { idx, encoded ->
                                        val bmp = remember(encoded) { DigitalSealHelper.decodeSealBitmap(encoded) }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp, horizontal = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "پیش‌نمایش لوگوی ${idx + 1}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        if (idx < draftLogos.lastIndex) {
                                            HorizontalDivider(color = Color(0xFFE2E8F0))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Ordered editor list
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (draftLogos.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "هنوز لوگویی اضافه نشده است. برای افزودن لوگوی شرکت‌ها دکمه بالا را لمس کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            draftLogos.forEachIndexed { idx, encoded ->
                                val bmp = remember(encoded) { DigitalSealHelper.decodeSealBitmap(encoded) }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = Color(0xFFFCFDFE),
                                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.size(width = 52.dp, height = 40.dp)
                                        ) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "لوگوی شماره ${idx + 1}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize().padding(3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            "جایگاه ${idx + 1} از بالا",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val copy = draftLogos.toMutableList()
                                                    val item = copy.removeAt(idx)
                                                    copy.add(idx - 1, item)
                                                    draftLogos = copy
                                                }
                                            },
                                            enabled = idx > 0,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "انتقال به بالا")
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < draftLogos.lastIndex) {
                                                    val copy = draftLogos.toMutableList()
                                                    val item = copy.removeAt(idx)
                                                    copy.add(idx + 1, item)
                                                    draftLogos = copy
                                                }
                                            },
                                            enabled = idx < draftLogos.lastIndex,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "انتقال به پایین")
                                        }
                                        IconButton(
                                            onClick = {
                                                draftLogos = draftLogos.filterIndexed { i, _ -> i != idx }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف لوگو", tint = FailCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_report_logos_button")
                    ) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = { onSave(draftLogos) },
                        enabled = !isProcessing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_report_logos_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره لوگوها")
                    }
                }
            }
        }
    }
}

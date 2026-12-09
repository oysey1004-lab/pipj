package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.ContractAddendum
import com.example.model.ContractBoqItem
import com.example.model.ContractGuarantee
import com.example.model.ContractProject
import com.example.model.DailySiteLog
import com.example.model.DailySitePhoto
import com.example.model.EquipmentItem
import com.example.model.GuaranteeType
import com.example.model.ProgressStatement
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.StatementBoqLine
import com.example.model.SubcontractAgreement
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.buildPrevCumulativeQtyMap
import com.example.model.computeProgressStatementNumbers
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import com.example.util.WatermarkedPhotoHelper
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatementEditorDialog(
    contract: ContractProject,
    initial: ProgressStatement,
    existingStatements: List<ProgressStatement>,
    defaultDateShamsi: String,
    canApproveImmediately: Boolean,
    onDismiss: () -> Unit,
    onSave: (statement: ProgressStatement, submitToClient: Boolean, approveImmediately: Boolean) -> Unit
) {
    val prevQtyMap = remember(existingStatements, initial.id) {
        buildPrevCumulativeQtyMap(existingStatements, excludeStatementId = initial.id)
    }
    val initialLines = remember(contract.id, initial.id) {
        if (initial.boqLines.isNotEmpty()) {
            initial.boqLines
        } else {
            contract.boqItems.map { b ->
                StatementBoqLine(
                    boqItemId = b.itemId,
                    rowCode = b.rowCode,
                    description = b.description,
                    unit = b.unit,
                    contractQty = b.quantity,
                    unitPrice = b.unitPrice,
                    prevCumulativeQty = prevQtyMap[b.itemId.ifBlank { b.description }] ?: 0.0,
                    currentPeriodQty = 0.0
                )
            }
        }
    }
    val qtyInputs = remember(initial.id, initialLines) {
        mutableStateMapOf<Int, String>().apply {
            initialLines.forEachIndexed { idx, l ->
                put(idx, if (l.currentPeriodQty > 0.0) l.currentPeriodQty.toString() else "")
            }
        }
    }
    var manualGrossStr by remember { mutableStateOf(if (initial.grossAmount > 0 && initialLines.isEmpty()) initial.grossAmount.toLong().toString() else "") }
    var periodFrom by remember { mutableStateOf(initial.periodFromShamsi.ifBlank { defaultDateShamsi }) }
    var periodTo by remember { mutableStateOf(initial.periodToShamsi.ifBlank { defaultDateShamsi }) }
    var stmtDate by remember { mutableStateOf(initial.statementDateShamsi.ifBlank { defaultDateShamsi }) }
    var isFinal by remember { mutableStateOf(initial.isFinal) }
    var adjStr by remember { mutableStateOf(if (initial.adjustmentAmount != 0.0) initial.adjustmentAmount.toLong().toString() else "0") }
    var penaltyStr by remember { mutableStateOf(if (initial.penaltyDeduction > 0.0) initial.penaltyDeduction.toLong().toString() else "0") }
    var note by remember { mutableStateOf(initial.note) }
    var useCustomOverrides by remember { mutableStateOf(false) }
    var prepayOverrideStr by remember { mutableStateOf("") }
    var perfOverrideStr by remember { mutableStateOf("") }
    var insOverrideStr by remember { mutableStateOf("") }
    var taxOverrideStr by remember { mutableStateOf("") }

    val updatedLines = initialLines.mapIndexed { idx, l ->
        val q = ShamsiCalendar.parseDoubleOrNull(qtyInputs[idx].orEmpty()) ?: 0.0
        l.copy(currentPeriodQty = q.coerceAtLeast(0.0))
    }
    val computed = computeProgressStatementNumbers(
        contract = contract,
        boqLines = updatedLines,
        manualGrossAmount = ShamsiCalendar.parseAmount(manualGrossStr),
        adjustmentAmount = ShamsiCalendar.parseAmount(adjStr),
        penaltyDeduction = ShamsiCalendar.parseAmount(penaltyStr),
        overridePrepayment = if (useCustomOverrides && prepayOverrideStr.isNotBlank()) ShamsiCalendar.parseAmount(prepayOverrideStr) else null,
        overridePerfRetention = if (useCustomOverrides && perfOverrideStr.isNotBlank()) ShamsiCalendar.parseAmount(perfOverrideStr) else null,
        overrideInsRetention = if (useCustomOverrides && insOverrideStr.isNotBlank()) ShamsiCalendar.parseAmount(insOverrideStr) else null,
        overrideTaxDeduction = if (useCustomOverrides && taxOverrideStr.isNotBlank()) ShamsiCalendar.parseAmount(taxOverrideStr) else null
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id.isBlank()) "صدور صورت‌وضعیت پیمان ${contract.contractCode}"
                else "ویرایش ${initial.statementCode}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = periodFrom, label = "از تاریخ", onDateSelected = { periodFrom = it }, modifier = Modifier.weight(1f))
                    ShamsiDateField(value = periodTo, label = "تا تاریخ", onDateSelected = { periodTo = it }, modifier = Modifier.weight(1f))
                }
                ShamsiDateField(value = stmtDate, label = "تاریخ صورت‌وضعیت", onDateSelected = { stmtDate = it }, modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFinal, onCheckedChange = { isFinal = it })
                    Text("صورت‌وضعیت قطعی (نهایی پیمان)")
                }

                if (updatedLines.isNotEmpty()) {
                    Text(
                        ShamsiCalendar.toPersianDigits("اقلام کارکرد دوره از فهرست‌بها (ضریب ${contract.boqCoefficient}):"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    updatedLines.forEachIndexed { idx, line ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("${line.rowCode}. ${line.description} (${line.unit})"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    ShamsiCalendar.toPersianDigits("پیمان: ${ShamsiCalendar.formatPlainNumber(line.contractQty)} | تجمعی قبلی: ${ShamsiCalendar.formatPlainNumber(line.prevCumulativeQty)} | فی: ${ShamsiCalendar.formatRial(line.unitPrice, "")}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = qtyInputs[idx].orEmpty(),
                                    onValueChange = { qtyInputs[idx] = ShamsiCalendar.stripNumericSeparators(it) },
                                    label = { Text("کارکرد این دوره (${line.unit})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = manualGrossStr,
                    onValueChange = { manualGrossStr = ShamsiCalendar.stripNumericSeparators(it) },
                    label = { Text(if (updatedLines.isEmpty()) "مبلغ ناخالص کارکرد دوره (ریال) *" else "مبلغ ناخالص دستی (در صورت صفر بودن BOQ)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("statement_manual_gross_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adjStr,
                        onValueChange = { adjStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("تعدیل تاییدشده (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = penaltyStr,
                        onValueChange = { penaltyStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("جرایم / خسارات") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("اصلاح دستی کسورات محاسبه‌شده", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = useCustomOverrides, onCheckedChange = { useCustomOverrides = it })
                }
                if (useCustomOverrides) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = prepayOverrideStr, onValueChange = { prepayOverrideStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("کسر پیش‌پرداخت") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = perfOverrideStr, onValueChange = { perfOverrideStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("حسن انجام کار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = insOverrideStr, onValueChange = { insOverrideStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("سپرده بیمه م۳۸") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = taxOverrideStr, onValueChange = { taxOverrideStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مالیات تکلیفی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("خلاصه محاسبه خودکار:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Text("ناخالص کارکرد: ${ShamsiCalendar.formatRial(computed.grossAmount)}", style = MaterialTheme.typography.labelSmall)
                        Text("ارزش افزوده: ${ShamsiCalendar.formatRial(computed.vatAmount)}", style = MaterialTheme.typography.labelSmall)
                        Text("سپرده حسن انجام کار (${contract.performanceRetentionPercent}٪): ${ShamsiCalendar.formatRial(computed.performanceRetention)}", style = MaterialTheme.typography.labelSmall)
                        Text("سپرده بیمه م۳۸ (${contract.insuranceRetentionPercent}٪): ${ShamsiCalendar.formatRial(computed.insuranceRetention)}", style = MaterialTheme.typography.labelSmall)
                        Text("استهلاک پیش‌پرداخت: ${ShamsiCalendar.formatRial(computed.prepaymentDeduction)}", style = MaterialTheme.typography.labelSmall)
                        Text("خالص قابل دریافت از کارفرما: ${ShamsiCalendar.formatRial(computed.netPayable)}", fontWeight = FontWeight.Bold, color = PassEmerald, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات صورت‌وضعیت") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val built = initial.copy(
                periodFromShamsi = periodFrom,
                periodToShamsi = periodTo,
                statementDateShamsi = stmtDate,
                isFinal = isFinal,
                boqLines = updatedLines,
                boqCoefficient = contract.boqCoefficient,
                grossAmount = computed.grossAmount,
                prevCumulativeGross = computed.prevCumulativeGross,
                adjustmentAmount = ShamsiCalendar.parseAmount(adjStr),
                vatPercent = contract.effectiveVatPercent(),
                vatAmount = computed.vatAmount,
                prepaymentDeduction = computed.prepaymentDeduction,
                performanceRetention = computed.performanceRetention,
                insuranceRetention = computed.insuranceRetention,
                taxDeduction = computed.taxDeduction,
                penaltyDeduction = ShamsiCalendar.parseAmount(penaltyStr),
                netPayable = computed.netPayable,
                note = note.trim()
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        enabled = computed.grossAmount > 0.0,
                        onClick = { onSave(built, false, false) }
                    ) { Text("پیش‌نویس") }
                    Button(
                        enabled = computed.grossAmount > 0.0,
                        onClick = { onSave(built, true, false) },
                        modifier = Modifier.testTag("submit_statement_button")
                    ) { Text("ارسال به کارفرما") }
                }
                if (canApproveImmediately) {
                    Button(
                        enabled = computed.grossAmount > 0.0,
                        onClick = { onSave(built, true, true) }
                    ) { Text("تأیید قطعی و صدور سند حسابداری") }
                }
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SubcontractEditorDialog(
    contract: ContractProject,
    suppliers: List<Supplier>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (SubcontractAgreement) -> Unit
) {
    var supMenu by remember { mutableStateOf(false) }
    var selectedSup by remember { mutableStateOf(suppliers.firstOrNull()) }
    var customSupName by remember { mutableStateOf("") }
    var scopeTitle by remember { mutableStateOf("") }
    var totalStr by remember { mutableStateOf("") }
    var retPctStr by remember { mutableStateOf("10") }
    var insRetPctStr by remember { mutableStateOf("0") }
    var startDate by remember { mutableStateOf(defaultDate) }
    var endDate by remember { mutableStateOf(contract.effectiveEndDateShamsi()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قرارداد پیمانکار جزء", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (suppliers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = supMenu, onExpandedChange = { supMenu = it }) {
                        OutlinedTextField(
                            value = selectedSup?.name ?: "انتخاب پیمانکار جزء / تأمین‌کننده",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("پیمانکار جزء *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(supMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = supMenu, onDismissRequest = { supMenu = false }) {
                            suppliers.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedSup = s; supMenu = false })
                            }
                        }
                    }
                } else {
                    OutlinedTextField(value = customSupName, onValueChange = { customSupName = it }, label = { Text("نام پیمانکار جزء *") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = scopeTitle, onValueChange = { scopeTitle = it }, label = { Text("موضوع عملیات پیمانکاری *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = totalStr,
                    onValueChange = { totalStr = ShamsiCalendar.stripNumericSeparators(it) },
                    label = { Text("مبلغ کل قرارداد (ریال)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = retPctStr, onValueChange = { retPctStr = it }, label = { Text("سپرده حسن انجام ٪") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = insRetPctStr, onValueChange = { insRetPctStr = it }, label = { Text("سپرده بیمه ٪") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = startDate, label = "شروع", onDateSelected = { startDate = it }, modifier = Modifier.weight(1f))
                    ShamsiDateField(value = endDate, label = "خاتمه", onDateSelected = { endDate = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val supName = selectedSup?.name ?: customSupName.trim()
            Button(
                enabled = supName.isNotBlank() && scopeTitle.isNotBlank(),
                onClick = {
                    onSave(
                        SubcontractAgreement(
                            contractId = contract.id,
                            contractCode = contract.contractCode,
                            subcontractCode = "${contract.contractCode}-SUB-${UUID.randomUUID().toString().take(3).uppercase()}",
                            supplierId = selectedSup?.id.orEmpty(),
                            supplierName = supName,
                            scopeTitle = scopeTitle.trim(),
                            totalAmount = ShamsiCalendar.parseAmount(totalStr),
                            retentionPercent = ShamsiCalendar.parseDoubleOrNull(retPctStr) ?: 10.0,
                            insuranceRetentionPercent = ShamsiCalendar.parseDoubleOrNull(insRetPctStr) ?: 0.0,
                            startDateShamsi = startDate,
                            endDateShamsi = endDate,
                            note = note.trim()
                        )
                    )
                }
            ) { Text("ثبت پیمانکار جزء") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DailySiteLogDialog(
    contract: ContractProject,
    staff: List<StaffMember>,
    equipment: List<EquipmentItem>,
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (DailySiteLog) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }

    var dateShamsi by remember { mutableStateOf(defaultDateShamsi) }
    var supervisorId by remember { mutableStateOf(contract.managerId.ifBlank { activeStaff.firstOrNull()?.id.orEmpty() }) }
    var supervisorName by remember { mutableStateOf(contract.managerName.ifBlank { activeStaff.firstOrNull()?.name.orEmpty() }) }
    var supMenu by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf("صاف / عادی") }
    var manpowerStr by remember { mutableStateOf("6") }
    var progressStr by remember { mutableStateOf("") }
    var workSummary by remember { mutableStateOf("") }
    var delays by remember { mutableStateOf("") }
    var ptwCountStr by remember { mutableStateOf("0") }
    var ptwNotes by remember { mutableStateOf("") }
    var gpsCoords by remember { mutableStateOf(contract.gpsCoords) }
    val selectedEquipIds = remember { mutableStateMapOf<String, Boolean>() }
    val photos = remember { mutableStateListOf<DailySitePhoto>() }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) gpsCoords = String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)
                }
            } catch (_: SecurityException) {
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val res = WatermarkedPhotoHelper.processAndSaveWatermarkedPhotoAsync(
                    context = context,
                    sourceUri = uri,
                    caseNo = contract.contractCode,
                    gpsCoords = gpsCoords,
                    itemLabel = "گزارش روزانه کارگاه",
                    customDateShamsi = dateShamsi
                )
                isProcessingPhoto = false
                if (res != null) {
                    photos.add(
                        DailySitePhoto(
                            photoId = UUID.randomUUID().toString().take(8),
                            caption = "تصویر کارگاهی ${contract.contractCode}",
                            gpsCoords = gpsCoords,
                            capturedAtShamsi = res.capturedAtShamsi,
                            thumbnailBase64 = res.thumbnailBase64
                        )
                    )
                } else {
                    Toast.makeText(context, "خطا در پردازش تصویر", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        pendingCameraUriStr = null
        if (ok && uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val res = WatermarkedPhotoHelper.processAndSaveWatermarkedPhotoAsync(
                    context = context,
                    sourceUri = uri,
                    caseNo = contract.contractCode,
                    gpsCoords = gpsCoords,
                    itemLabel = "گزارش روزانه کارگاه",
                    customDateShamsi = dateShamsi
                )
                isProcessingPhoto = false
                if (res != null) {
                    photos.add(
                        DailySitePhoto(
                            photoId = UUID.randomUUID().toString().take(8),
                            caption = "عکس دوربین کارگاه ${contract.contractCode}",
                            gpsCoords = gpsCoords,
                            capturedAtShamsi = res.capturedAtShamsi,
                            thumbnailBase64 = res.thumbnailBase64
                        )
                    )
                }
            }
        }
    }

    fun launchCamera() {
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "site_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        } catch (t: Throwable) {
            pendingCameraUriStr = null
            Toast.makeText(context, "خطا در باز کردن دوربین: ${t.localizedMessage ?: ""}", Toast.LENGTH_SHORT).show()
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("گزارش روزانه کارگاه (${contract.contractCode})", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShamsiDateField(value = dateShamsi, label = "تاریخ گزارش", onDateSelected = { dateShamsi = it }, modifier = Modifier.fillMaxWidth())
                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = supMenu, onExpandedChange = { supMenu = it }) {
                        OutlinedTextField(
                            value = supervisorName.ifBlank { "انتخاب سرپرست" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("سرپرست / تنظیم‌کننده") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(supMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = supMenu, onDismissRequest = { supMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { supervisorId = st.id; supervisorName = st.name; supMenu = false })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weather, onValueChange = { weather = it }, label = { Text("وضعیت جوی") }, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = manpowerStr, onValueChange = { manpowerStr = it }, label = { Text("نفرات کارگاه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = progressStr, onValueChange = { progressStr = it }, label = { Text("پیشرفت فیزیکی روزانه ٪") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ptwCountStr, onValueChange = { ptwCountStr = it }, label = { Text("تعداد مجوز کار PTW") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = workSummary, onValueChange = { workSummary = it }, label = { Text("شرح عملیات انجام‌شده امروز *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = delays, onValueChange = { delays = it }, label = { Text("تأخیرات / موانع / مغایرت‌های کارگاهی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ptwNotes, onValueChange = { ptwNotes = it }, label = { Text("نکات ایمنی HSE و PTW") }, modifier = Modifier.fillMaxWidth())

                if (equipment.isNotEmpty()) {
                    Text("ماشین‌آلات و تجهیزات فعال در کارگاه:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        equipment.take(16).forEach { eq ->
                            val sel = selectedEquipIds[eq.id] == true
                            FilterChip(
                                selected = sel,
                                onClick = { selectedEquipIds[eq.id] = !sel },
                                label = { Text(eq.name) }
                            )
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = gpsCoords, onValueChange = { gpsCoords = it }, label = { Text("موقعیت GPS") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            try {
                                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                    if (loc != null) gpsCoords = String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)
                                }
                            } catch (_: SecurityException) {
                            }
                        } else {
                            locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }) {
                        Icon(Icons.Default.LocationOn, contentDescription = "ثبت GPS")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        enabled = !isProcessingPhoto,
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                launchCamera()
                            } else {
                                camPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("عکس کارگاه (واترمارک)")
                    }
                    OutlinedButton(
                        enabled = !isProcessingPhoto,
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("از گالری")
                    }
                }
                if (photos.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        photos.forEach { ph ->
                            val bmp = remember(ph.thumbnailBase64) { WatermarkedPhotoHelper.decodeBase64Bitmap(ph.thumbnailBase64) }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = ph.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = workSummary.isNotBlank() && !isProcessingPhoto,
                onClick = {
                    val activeEq = equipment.filter { selectedEquipIds[it.id] == true }
                    onSave(
                        DailySiteLog(
                            contractId = contract.id,
                            contractCode = contract.contractCode,
                            dateShamsi = dateShamsi,
                            supervisorId = supervisorId,
                            supervisorName = supervisorName,
                            weather = weather.trim(),
                            manpowerCount = manpowerStr.toIntOrNull() ?: 0,
                            activeEquipmentIds = activeEq.map { it.id },
                            activeEquipmentNames = activeEq.map { it.name },
                            workSummary = workSummary.trim(),
                            dailyProgressPercent = ShamsiCalendar.parseDoubleOrNull(progressStr) ?: 0.0,
                            delaysAndObstacles = delays.trim(),
                            ptwPermitsCount = ptwCountStr.toIntOrNull() ?: 0,
                            ptwNotes = ptwNotes.trim(),
                            photos = photos.toList()
                        )
                    )
                },
                modifier = Modifier.testTag("save_daily_site_log_button")
            ) { Text("ثبت گزارش") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuaranteeEditorDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (ContractGuarantee) -> Unit
) {
    var gType by remember { mutableStateOf(GuaranteeType.PERFORMANCE) }
    var bankName by remember { mutableStateOf("") }
    var guaranteeNo by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var issueDate by remember { mutableStateOf(defaultDate) }
    var expiryDate by remember { mutableStateOf(ShamsiCalendar.addMonthsShamsi(defaultDate, 12)) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت ضمانت‌نامه بانکی پیمان", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GuaranteeType.entries.forEach { t ->
                        FilterChip(selected = gType == t, onClick = { gType = t }, label = { Text(t.labelFa) })
                    }
                }
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("نام بانک / مؤسسه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = guaranteeNo, onValueChange = { guaranteeNo = it }, label = { Text("شماره سپام / ضمانت‌نامه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = issueDate, label = "صدور", onDateSelected = { issueDate = it }, modifier = Modifier.weight(1f))
                    ShamsiDateField(value = expiryDate, label = "سررسید", onDateSelected = { expiryDate = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = bankName.isNotBlank() && guaranteeNo.isNotBlank() && ShamsiCalendar.parseAmount(amountStr) > 0,
                onClick = {
                    onSave(
                        ContractGuarantee(
                            guaranteeId = UUID.randomUUID().toString().take(8),
                            guaranteeType = gType.name,
                            bankName = bankName.trim(),
                            guaranteeNo = guaranteeNo.trim(),
                            amount = ShamsiCalendar.parseAmount(amountStr),
                            issueDateShamsi = issueDate,
                            expiryDateShamsi = expiryDate,
                            released = false,
                            note = note.trim()
                        )
                    )
                }
            ) { Text("ثبت ضمانت‌نامه") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
internal fun AddendumEditorDialog(
    defaultDate: String,
    nextNo: String,
    onDismiss: () -> Unit,
    onSave: (ContractAddendum) -> Unit
) {
    var addNo by remember { mutableStateOf(nextNo) }
    var title by remember { mutableStateOf("") }
    var dateShamsi by remember { mutableStateOf(defaultDate) }
    var deltaStr by remember { mutableStateOf("") }
    var isReduction by remember { mutableStateOf(false) }
    var newEndDate by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت الحاقیه / تغییر مقادیر پیمان", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = addNo, onValueChange = { addNo = it }, label = { Text("شماره الحاقیه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الحاقیه / ابلاغیه *") }, modifier = Modifier.fillMaxWidth())
                ShamsiDateField(value = dateShamsi, label = "تاریخ ابلاغ", onDateSelected = { dateShamsi = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deltaStr, onValueChange = { deltaStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مبلغ تغییر (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isReduction, onCheckedChange = { isReduction = it })
                    Text("کاهش مبلغ پیمان (کسر از مبلغ)")
                }
                ShamsiDateField(value = newEndDate, label = "تاریخ خاتمه جدید (در صورت تمدید)", onDateSelected = { newEndDate = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح الحاقیه") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val amt = ShamsiCalendar.parseAmount(deltaStr)
                    onSave(
                        ContractAddendum(
                            addendumId = UUID.randomUUID().toString().take(8),
                            addendumNo = addNo.trim(),
                            dateShamsi = dateShamsi,
                            title = title.trim(),
                            amountDelta = if (isReduction) -amt else amt,
                            newEndDateShamsi = newEndDate.trim(),
                            description = desc.trim()
                        )
                    )
                }
            ) { Text("ثبت الحاقیه") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

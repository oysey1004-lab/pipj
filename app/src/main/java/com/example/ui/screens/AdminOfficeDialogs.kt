package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.model.CostCenter
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.ErpLinkType
import com.example.model.FiscalYearConfig
import com.example.model.InspectionCase
import com.example.model.LeaveMissionRequest
import com.example.model.LeaveMissionType
import com.example.model.LetterPriority
import com.example.model.LetterStatus
import com.example.model.LetterType
import com.example.model.MeetingMinutes
import com.example.model.MeetingResolution
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.PayrollSlip
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.Supplier
import com.example.model.TaskPriority
import com.example.model.TrainingCourse
import com.example.model.computePayrollSlip
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

private suspend fun encodeCompressedScanBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return@withContext null
        var sample = 1
        while (opts.outWidth / sample > 1100 || opts.outHeight / sample > 1100) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        val ratio = minOf(950f / bmp.width, 950f / bmp.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt().coerceAtLeast(1), (bmp.height * ratio).toInt().coerceAtLeast(1), true)
        } else bmp
        if (scaled !== bmp) bmp.recycle()
        val baos = ByteArrayOutputStream()
        var q = 75
        scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
        while (baos.size() > 160_000 && q > 25) {
            baos.reset()
            q -= 10
            scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
        }
        scaled.recycle()
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    } catch (_: Throwable) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OfficeLetterEditorDialog(
    initial: OfficeLetter,
    clients: List<Client>,
    suppliers: List<Supplier>,
    staff: List<StaffMember>,
    contracts: List<ContractProject>,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    onDismiss: () -> Unit,
    onSave: (OfficeLetter) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }

    var letterType by remember { mutableStateOf(initial.typeEnum()) }
    var letterNo by remember { mutableStateOf(initial.letterNo) }
    var dateShamsi by remember { mutableStateOf(initial.dateShamsi) }
    var subject by remember { mutableStateOf(initial.subject) }
    var partyType by remember { mutableStateOf(initial.partyType) }
    var partyId by remember { mutableStateOf(initial.partyId) }
    var partyName by remember { mutableStateOf(initial.partyName) }
    var priority by remember { mutableStateOf(initial.priorityEnum()) }
    var status by remember { mutableStateOf(initial.statusEnum()) }
    var attachCountStr by remember { mutableStateOf(initial.attachmentsCount.toString()) }
    var attachDesc by remember { mutableStateOf(initial.attachmentDesc) }
    var assignedStaffId by remember { mutableStateOf(initial.assignedToStaffId) }
    var assignedStaffUid by remember { mutableStateOf(initial.assignedToUid) }
    var assignedStaffName by remember { mutableStateOf(initial.assignedToName) }
    var referralNote by remember { mutableStateOf(initial.referralNote) }
    var linkType by remember { mutableStateOf(initial.linkTypeEnum()) }
    var linkedId by remember { mutableStateOf(initial.linkedId) }
    var linkedTitle by remember { mutableStateOf(initial.linkedTitle) }
    var bodyText by remember { mutableStateOf(initial.bodyText) }
    var scanBase64 by remember { mutableStateOf(initial.scanImageBase64) }
    var includeCeoSig by remember { mutableStateOf(initial.includeCeoSignature) }
    var includeStamp by remember { mutableStateOf(initial.includeStamp) }

    var partyMenu by remember { mutableStateOf(false) }
    var staffMenu by remember { mutableStateOf(false) }
    var linkMenu by remember { mutableStateOf(false) }
    var isProcessingScan by remember { mutableStateOf(false) }

    val scanPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessingScan = true
            scope.launch {
                val enc = encodeCompressedScanBase64(context, uri)
                isProcessingScan = false
                if (enc != null) scanBase64 = enc
                else Toast.makeText(context, "خطا در فشرده‌سازی تصویر اسکن", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "ثبت مکاتبه / نامه دبیرخانه" else "ویرایش نامه ${initial.letterNo}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LetterType.entries.forEach { t ->
                        FilterChip(selected = letterType == t, onClick = { letterType = t }, label = { Text(t.labelFa) })
                    }
                }
                OutlinedTextField(value = letterNo, onValueChange = { letterNo = it }, label = { Text("شماره اندیکاتور (خالی = خودکار 1405/${letterType.codeSymbolFa}/...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ShamsiDateField(value = dateShamsi, label = "تاریخ نامه", onDateSelected = { dateShamsi = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("موضوع نامه *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("letter_subject_input"))

                Text("طرف مکاتبه (گیرنده / فرستنده):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = partyType == "CLIENT", onClick = { partyType = "CLIENT" }, label = { Text("کارفرما") })
                    FilterChip(selected = partyType == "SUPPLIER", onClick = { partyType = "SUPPLIER" }, label = { Text("تأمین‌کننده / پیمانکار") })
                    FilterChip(selected = partyType == "CUSTOM", onClick = { partyType = "CUSTOM"; partyId = "" }, label = { Text("سازمان دیگر (دستی)") })
                }
                if (partyType == "CLIENT" && clients.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = partyMenu, onExpandedChange = { partyMenu = it }) {
                        OutlinedTextField(value = partyName.ifBlank { "انتخاب کارفرما" }, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(partyMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = partyMenu, onDismissRequest = { partyMenu = false }) {
                            clients.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { partyId = c.id; partyName = c.name; partyMenu = false })
                            }
                        }
                    }
                } else if (partyType == "SUPPLIER" && suppliers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = partyMenu, onExpandedChange = { partyMenu = it }) {
                        OutlinedTextField(value = partyName.ifBlank { "انتخاب تأمین‌کننده" }, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(partyMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = partyMenu, onDismissRequest = { partyMenu = false }) {
                            suppliers.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { partyId = s.id; partyName = s.name; partyMenu = false })
                            }
                        }
                    }
                } else {
                    OutlinedTextField(value = partyName, onValueChange = { partyName = it }, label = { Text("نام سازمان / مخاطب *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LetterPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.labelFa) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LetterStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.labelFa) })
                    }
                }

                Text("عطف / اتصال به بخش‌های عملیاتی (ERP):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ErpLinkType.entries.forEach { lt ->
                        FilterChip(selected = linkType == lt, onClick = { linkType = lt; if (lt == ErpLinkType.NONE) { linkedId = ""; linkedTitle = "" } }, label = { Text(lt.labelFa) })
                    }
                }
                if (linkType != ErpLinkType.NONE) {
                    ExposedDropdownMenuBox(expanded = linkMenu, onExpandedChange = { linkMenu = it }) {
                        OutlinedTextField(value = linkedTitle.ifBlank { "انتخاب مورد مرتبط" }, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(linkMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = linkMenu, onDismissRequest = { linkMenu = false }) {
                            when (linkType) {
                                ErpLinkType.CONTRACT -> contracts.forEach { c ->
                                    DropdownMenuItem(text = { Text("${c.contractCode} - ${c.title}") }, onClick = { linkedId = c.id; linkedTitle = "${c.contractCode} - ${c.title}"; linkMenu = false })
                                }
                                ErpLinkType.CASE -> cases.forEach { cs ->
                                    DropdownMenuItem(text = { Text("${cs.caseNo} - ${cs.clientName}") }, onClick = { linkedId = cs.id; linkedTitle = "${cs.caseNo} - ${cs.clientName}"; linkMenu = false })
                                }
                                ErpLinkType.COURSE -> courses.forEach { crs ->
                                    DropdownMenuItem(text = { Text("${crs.courseCode} - ${crs.title}") }, onClick = { linkedId = crs.id; linkedTitle = "${crs.courseCode} - ${crs.title}"; linkMenu = false })
                                }
                                ErpLinkType.NONE -> Unit
                            }
                        }
                    }
                }

                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = staffMenu, onExpandedChange = { staffMenu = it }) {
                        OutlinedTextField(
                            value = assignedStaffName.ifBlank { "ارجاع به همکار (اختیاری)" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("مسئول پیگیری / ارجاع") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = staffMenu, onDismissRequest = { staffMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { assignedStaffId = st.id; assignedStaffUid = st.uid; assignedStaffName = st.name; staffMenu = false })
                            }
                        }
                    }
                }
                OutlinedTextField(value = referralNote, onValueChange = { referralNote = it }, label = { Text("هامش / دستور ارجاع دبیرخانه") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = attachCountStr, onValueChange = { attachCountStr = it }, label = { Text("تعداد پیوست") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = attachDesc, onValueChange = { attachDesc = it }, label = { Text("شرح پیوست") }, modifier = Modifier.weight(1.3f))
                }
                OutlinedTextField(value = bodyText, onValueChange = { bodyText = it }, label = { Text("متن کامل نامه (برای چاپ روی سربرگ رسمی)") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    enabled = !isProcessingScan,
                    onClick = { scanPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (scanBase64.isBlank()) "پیوست تصویر اسکن نامه وارده/مستند" else "تصویر اسکن پیوست شد ✓")
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("درج امضای مدیرعامل در خروجی PDF", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = includeCeoSig, onCheckedChange = { includeCeoSig = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("درج مهر رسمی شرکت در خروجی PDF", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = includeStamp, onCheckedChange = { includeStamp = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = subject.isNotBlank() && !isProcessingScan,
                onClick = {
                    onSave(
                        initial.copy(
                            letterType = letterType.name,
                            letterNo = letterNo.trim(),
                            dateShamsi = dateShamsi.trim(),
                            subject = subject.trim(),
                            partyType = partyType,
                            partyId = partyId,
                            partyName = partyName.trim(),
                            priority = priority.name,
                            status = status.name,
                            attachmentsCount = attachCountStr.toIntOrNull() ?: 0,
                            attachmentDesc = attachDesc.trim(),
                            assignedToStaffId = assignedStaffId,
                            assignedToUid = assignedStaffUid,
                            assignedToName = assignedStaffName,
                            referralNote = referralNote.trim(),
                            linkType = linkType.name,
                            linkedId = linkedId,
                            linkedTitle = linkedTitle,
                            bodyText = bodyText.trim(),
                            scanImageBase64 = scanBase64,
                            includeCeoSignature = includeCeoSig,
                            includeStamp = includeStamp
                        )
                    )
                },
                modifier = Modifier.testTag("save_office_letter_button")
            ) { Text("ثبت نامه") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PayrollRunCreatorDialog(
    contracts: List<ContractProject>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onCreate: (year: Int, month: Int, costCenter: CostCenter, contract: ContractProject?, settleCommissions: Boolean) -> Unit
) {
    val parts = remember(defaultDate) { defaultDate.split("/") }
    var yearStr by remember { mutableStateOf(parts.getOrNull(0) ?: "1405") }
    var monthStr by remember { mutableStateOf(parts.getOrNull(1) ?: "1") }
    var costCenter by remember { mutableStateOf(CostCenter.GENERAL) }
    var selectedContract by remember { mutableStateOf<ContractProject?>(null) }
    var settleComm by remember { mutableStateOf(false) }
    var contractMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("محاسبه لیست حقوق ماهانه جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("سال شمسی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = monthStr, onValueChange = { monthStr = it }, label = { Text("ماه (۱ تا ۱۲)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Text("مرکز هزینه پیش‌فرض سند حقوق:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CostCenter.entries.forEach { cc ->
                        FilterChip(selected = costCenter == cc, onClick = { costCenter = cc }, label = { Text(cc.labelFa) })
                    }
                }
                if (costCenter == CostCenter.CONTRACTING && contracts.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = contractMenu, onExpandedChange = { contractMenu = it }) {
                        OutlinedTextField(
                            value = selectedContract?.let { "${it.contractCode} - ${it.title}" } ?: "تخصیص به پیمان (اختیاری)",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(contractMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = contractMenu, onDismissRequest = { contractMenu = false }) {
                            contracts.forEach { c ->
                                DropdownMenuItem(text = { Text("${c.contractCode} - ${c.title}") }, onClick = { selectedContract = c; contractMenu = false })
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = settleComm, onCheckedChange = { settleComm = it })
                    Text("تسویه بدهی کارمزد و حق‌التدریس معوق (حساب ۲۱۰۰) در همین فیش حقوق")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val yr = ShamsiCalendar.toLatinDigits(yearStr).toIntOrNull() ?: ShamsiCalendar.currentShamsiYear()
                val mo = (ShamsiCalendar.toLatinDigits(monthStr).toIntOrNull() ?: 1).coerceIn(1, 12)
                onCreate(yr, mo, costCenter, selectedContract, settleComm)
            }) { Text("ساخت پیش‌نویس حقوق") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
internal fun PayrollSlipEditorDialog(
    slip: PayrollSlip,
    staffMember: StaffMember,
    settleCommissions: Boolean,
    fiscalConfig: FiscalYearConfig = FiscalYearConfig.default(),
    onDismiss: () -> Unit,
    onSave: (PayrollSlip) -> Unit
) {
    var workedDaysStr by remember { mutableStateOf(slip.workedDays.toString()) }
    var overtimeStr by remember { mutableStateOf(slip.overtimePay.toLong().toString()) }
    var missionStr by remember { mutableStateOf(slip.missionPay.toLong().toString()) }
    var commStr by remember { mutableStateOf(slip.commissionAndTeachingPay.toLong().toString()) }
    var sanavatStr by remember { mutableStateOf(slip.sanavatPay.toLong().toString()) }
    var eidiStr by remember { mutableStateOf(slip.eidiPay.toLong().toString()) }
    var loanDedStr by remember { mutableStateOf(slip.loanInstallmentDeduction.toLong().toString()) }
    var suppInsStr by remember { mutableStateOf(slip.supplementaryInsuranceDeduction.toLong().toString()) }
    var advanceStr by remember { mutableStateOf(slip.advanceDeduction.toLong().toString()) }
    var otherDedStr by remember { mutableStateOf(slip.otherDeductions.toLong().toString()) }
    var manualTaxToggle by remember { mutableStateOf(false) }
    var taxStr by remember { mutableStateOf(slip.taxDeduction.toLong().toString()) }
    var note by remember { mutableStateOf(slip.note) }
    var showEidiSanavatHelper by remember { mutableStateOf(false) }

    val preview = computePayrollSlip(
        staff = staffMember,
        workedDays = ShamsiCalendar.toLatinDigits(workedDaysStr).toIntOrNull() ?: 30,
        overtimePay = ShamsiCalendar.parseAmount(overtimeStr),
        missionPay = ShamsiCalendar.parseAmount(missionStr),
        commissionAndTeachingPay = ShamsiCalendar.parseAmount(commStr),
        settleCommissions = settleCommissions,
        advanceDeduction = ShamsiCalendar.parseAmount(advanceStr),
        otherDeductions = ShamsiCalendar.parseAmount(otherDedStr),
        overrideTaxDeduction = if (manualTaxToggle) ShamsiCalendar.parseAmount(taxStr) else null,
        costCenter = runCatching { CostCenter.valueOf(slip.costCenter) }.getOrDefault(CostCenter.GENERAL),
        contractId = slip.contractId,
        contractCode = slip.contractCode,
        sanavatPay = ShamsiCalendar.parseAmount(sanavatStr),
        eidiPay = ShamsiCalendar.parseAmount(eidiStr),
        loanInstallmentDeduction = ShamsiCalendar.parseAmount(loanDedStr),
        loanId = slip.loanId,
        supplementaryInsuranceDeduction = ShamsiCalendar.parseAmount(suppInsStr),
        leaveWithoutPayDays = slip.leaveWithoutPayDays,
        sickLeaveDays = slip.sickLeaveDays,
        fiscalConfig = fiscalConfig
    ).copy(note = note.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش فیش حقوق: ${slip.staffName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = workedDaysStr, onValueChange = { workedDaysStr = it }, label = { Text("روز کارکرد (۰-۳۱)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = overtimeStr, onValueChange = { overtimeStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("اضافه‌کاری") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = missionStr, onValueChange = { missionStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("فوق‌العاده مأموریت") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = commStr, onValueChange = { commStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("کارمزد / حق‌التدریس") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sanavatStr, onValueChange = { sanavatStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("سنوات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = eidiStr, onValueChange = { eidiStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("عیدی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { showEidiSanavatHelper = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("محاسبه خودکار عیدی و سنوات قانونی")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = loanDedStr, onValueChange = { loanDedStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("قسط وام (۱۶۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = suppInsStr, onValueChange = { suppInsStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("بیمه تکمیلی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = advanceStr, onValueChange = { advanceStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("کسر مساعده (۱۵۰۰)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = otherDedStr, onValueChange = { otherDedStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("سایر کسورات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("ورود دستی مالیات حقوق", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = manualTaxToggle, onCheckedChange = { manualTaxToggle = it })
                }
                if (manualTaxToggle) {
                    OutlinedTextField(value = taxStr, onValueChange = { taxStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("مالیات حقوق (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات فیش") }, modifier = Modifier.fillMaxWidth())
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("ناخالص: ${ShamsiCalendar.formatRial(preview.grossPay)}", style = MaterialTheme.typography.labelSmall)
                        Text("بیمه ۷٪ کارمند: ${ShamsiCalendar.formatRial(preview.employeeInsurance)} | ۲۳٪ کارفرما: ${ShamsiCalendar.formatRial(preview.employerInsurance)}", style = MaterialTheme.typography.labelSmall)
                        Text("مالیات حقوق: ${ShamsiCalendar.formatRial(preview.taxDeduction)} | مالیات عیدی: ${ShamsiCalendar.formatRial(preview.eidiTax)}", style = MaterialTheme.typography.labelSmall)
                        if (preview.loanInstallmentDeduction > 0.0) {
                            Text("کسر قسط وام پرسنلی: ${ShamsiCalendar.formatRial(preview.loanInstallmentDeduction)}", style = MaterialTheme.typography.labelSmall)
                        }
                        Text("خالص پرداختی: ${ShamsiCalendar.formatRial(preview.netPayable)}", fontWeight = FontWeight.Bold, color = PassEmerald, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(preview) }) { Text("ذخیره تغییرات فیش") } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )

    if (showEidiSanavatHelper) {
        EidiSanavatHelperDialog(
            staffMember = staffMember,
            fiscalConfig = fiscalConfig,
            onDismiss = { showEidiSanavatHelper = false },
            onApply = { eidi, sanavat ->
                eidiStr = eidi.toLong().toString()
                sanavatStr = sanavat.toLong().toString()
                showEidiSanavatHelper = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LeaveRequestEditorDialog(
    staff: List<StaffMember>,
    contracts: List<ContractProject>,
    currentUid: String,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSubmit: (LeaveMissionRequest) -> Unit
) {
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }
    val me = remember(activeStaff, currentUid) { activeStaff.firstOrNull { it.uid == currentUid } ?: activeStaff.firstOrNull() }
    var selectedStaff by remember { mutableStateOf(me) }
    var reqType by remember { mutableStateOf(LeaveMissionType.ANNUAL_LEAVE) }
    var startDate by remember { mutableStateOf(defaultDate) }
    var endDate by remember { mutableStateOf(defaultDate) }
    var daysStr by remember { mutableStateOf("1") }
    var hoursStr by remember { mutableStateOf("0") }
    var reason by remember { mutableStateOf("") }
    var linkedContract by remember { mutableStateOf<ContractProject?>(null) }
    var staffMenu by remember { mutableStateOf(false) }
    var contractMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت درخواست مرخصی / مأموریت", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = staffMenu, onExpandedChange = { staffMenu = it }) {
                        OutlinedTextField(value = selectedStaff?.name ?: "انتخاب همکار", onValueChange = {}, readOnly = true, label = { Text("متقاضی") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = staffMenu, onDismissRequest = { staffMenu = false }) {
                            activeStaff.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedStaff = s; staffMenu = false }) }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LeaveMissionType.entries.forEach { t ->
                        FilterChip(selected = reqType == t, onClick = { reqType = t }, label = { Text(t.labelFa) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = startDate, label = "از تاریخ", onDateSelected = { startDate = it }, modifier = Modifier.weight(1f))
                    ShamsiDateField(value = endDate, label = "تا تاریخ", onDateSelected = { endDate = it }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = daysStr, onValueChange = { daysStr = it }, label = { Text("تعداد روز") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hoursStr, onValueChange = { hoursStr = it }, label = { Text("یا ساعت (مرخصی ساعتی)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                if (reqType == LeaveMissionType.MISSION && contracts.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = contractMenu, onExpandedChange = { contractMenu = it }) {
                        OutlinedTextField(value = linkedContract?.let { "${it.contractCode} - ${it.title}" } ?: "پیمان مرتبط (اختیاری)", onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(contractMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = contractMenu, onDismissRequest = { contractMenu = false }) {
                            contracts.forEach { c -> DropdownMenuItem(text = { Text("${c.contractCode} - ${c.title}") }, onClick = { linkedContract = c; contractMenu = false }) }
                        }
                    }
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("علت / شرح مأموریت *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = reason.isNotBlank() && selectedStaff != null,
                onClick = {
                    val st = selectedStaff!!
                    onSubmit(
                        LeaveMissionRequest(
                            staffId = st.id,
                            staffUid = st.uid,
                            staffName = st.name,
                            requestType = reqType.name,
                            startDateShamsi = startDate,
                            endDateShamsi = endDate,
                            durationDays = ShamsiCalendar.parseDoubleOrNull(daysStr) ?: 1.0,
                            durationHours = ShamsiCalendar.parseDoubleOrNull(hoursStr) ?: 0.0,
                            reason = reason.trim(),
                            linkedContractId = linkedContract?.id.orEmpty(),
                            linkedContractCode = linkedContract?.contractCode.orEmpty()
                        )
                    )
                }
            ) { Text("ارسال به مدیریت") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
internal fun MeetingMinutesEditorDialog(
    initial: MeetingMinutes,
    onDismiss: () -> Unit,
    onSave: (MeetingMinutes) -> Unit
) {
    var minuteNo by remember { mutableStateOf(initial.minuteNo) }
    var title by remember { mutableStateOf(initial.title) }
    var dateShamsi by remember { mutableStateOf(initial.dateShamsi) }
    var timeStr by remember { mutableStateOf(initial.timeStr) }
    var location by remember { mutableStateOf(initial.location) }
    var attendees by remember { mutableStateOf(initial.attendeesText) }
    var agenda by remember { mutableStateOf(initial.agenda) }
    var summaryNotes by remember { mutableStateOf(initial.summaryNotes) }
    val resolutions = remember { mutableStateListOf<MeetingResolution>().apply { addAll(initial.resolutions) } }
    var newResText by remember { mutableStateOf("") }
    var newResAssignee by remember { mutableStateOf("") }
    var newResDue by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "صورتجلسه جدید" else "ویرایش صورتجلسه ${initial.minuteNo}", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان جلسه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minuteNo, onValueChange = { minuteNo = it }, label = { Text("شماره صورتجلسه (خالی = خودکار MTG-1405-...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(value = dateShamsi, label = "تاریخ جلسه", onDateSelected = { dateShamsi = it }, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = timeStr, onValueChange = { timeStr = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("مکان برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = attendees, onValueChange = { attendees = it }, label = { Text("حاضرین جلسه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = agenda, onValueChange = { agenda = it }, label = { Text("دستور جلسه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summaryNotes, onValueChange = { summaryNotes = it }, label = { Text("خلاصه مذاکرات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                HorizontalDivider()
                Text("مصوبات و اقدامات تکلیفی:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                resolutions.forEachIndexed { idx, res ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = res.done, onCheckedChange = { resolutions[idx] = res.copy(done = it) })
                            Text("${res.text} (${res.assigneeName.ifBlank { "-" }})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { resolutions.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف مصوبه", tint = FailCrimson, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                OutlinedTextField(value = newResText, onValueChange = { newResText = it }, label = { Text("متن مصوبه جدید") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newResAssignee, onValueChange = { newResAssignee = it }, label = { Text("مسئول") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newResDue, onValueChange = { newResDue = it }, label = { Text("مهلت") }, modifier = Modifier.weight(0.8f))
                    OutlinedButton(enabled = newResText.isNotBlank(), onClick = {
                        resolutions.add(MeetingResolution(UUID.randomUUID().toString().take(8), newResText.trim(), newResAssignee.trim(), newResDue.trim(), false))
                        newResText = ""
                        newResAssignee = ""
                    }) { Text("افزودن") }
                }
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank(), onClick = {
                onSave(
                    initial.copy(
                        minuteNo = minuteNo.trim(),
                        title = title.trim(),
                        dateShamsi = dateShamsi.trim(),
                        timeStr = timeStr.trim(),
                        location = location.trim(),
                        attendeesText = attendees.trim(),
                        agenda = agenda.trim(),
                        summaryNotes = summaryNotes.trim(),
                        resolutions = resolutions.toList()
                    )
                )
            }) { Text("ثبت صورتجلسه") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OfficeTaskEditorDialog(
    initial: OfficeTask,
    staff: List<StaffMember>,
    contracts: List<ContractProject>,
    onDismiss: () -> Unit,
    onSave: (OfficeTask) -> Unit
) {
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }
    var title by remember { mutableStateOf(initial.title) }
    var desc by remember { mutableStateOf(initial.description) }
    var priority by remember { mutableStateOf(initial.priorityEnum()) }
    var assigneeId by remember { mutableStateOf(initial.assigneeId) }
    var assigneeUid by remember { mutableStateOf(initial.assigneeUid) }
    var assigneeName by remember { mutableStateOf(initial.assigneeName) }
    var dueDate by remember { mutableStateOf(initial.dueDateShamsi) }
    var linkedContract by remember { mutableStateOf(contracts.firstOrNull { it.id == initial.linkedId }) }
    var staffMenu by remember { mutableStateOf(false) }
    var contractMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("وظیفه / پیگیری اداری جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان وظیفه *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.labelFa) })
                    }
                }
                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = staffMenu, onExpandedChange = { staffMenu = it }) {
                        OutlinedTextField(value = assigneeName.ifBlank { "انتخاب مسئول انجام" }, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = staffMenu, onDismissRequest = { staffMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { assigneeId = st.id; assigneeUid = st.uid; assigneeName = st.name; staffMenu = false })
                            }
                        }
                    }
                }
                ShamsiDateField(value = dueDate, label = "مهلت انجام", onDateSelected = { dueDate = it }, modifier = Modifier.fillMaxWidth())
                if (contracts.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = contractMenu, onExpandedChange = { contractMenu = it }) {
                        OutlinedTextField(value = linkedContract?.let { "${it.contractCode} - ${it.title}" } ?: "پیمان مرتبط (اختیاری)", onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(contractMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = contractMenu, onDismissRequest = { contractMenu = false }) {
                            contracts.forEach { c -> DropdownMenuItem(text = { Text("${c.contractCode} - ${c.title}") }, onClick = { linkedContract = c; contractMenu = false }) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank(), onClick = {
                onSave(
                    initial.copy(
                        title = title.trim(),
                        description = desc.trim(),
                        priority = priority.name,
                        assigneeId = assigneeId,
                        assigneeUid = assigneeUid,
                        assigneeName = assigneeName,
                        dueDateShamsi = dueDate,
                        linkType = if (linkedContract != null) ErpLinkType.CONTRACT.name else ErpLinkType.NONE.name,
                        linkedId = linkedContract?.id.orEmpty(),
                        linkedTitle = linkedContract?.let { "${it.contractCode} - ${it.title}" }.orEmpty()
                    )
                )
            }) { Text("ثبت وظیفه") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfficeAssetEditorDialog(
    initial: EquipmentItem,
    staff: List<StaffMember>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (EquipmentItem) -> Unit
) {
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }
    var name by remember { mutableStateOf(initial.name) }
    var modelSerial by remember { mutableStateOf(initial.modelSerial) }
    var assetTag by remember { mutableStateOf(initial.assetTag) }
    var qrCode by remember { mutableStateOf(initial.qrCode.ifBlank { "OFC-${UUID.randomUUID().toString().take(5).uppercase()}" }) }
    var custodianId by remember { mutableStateOf(initial.custodianStaffId) }
    var custodianName by remember { mutableStateOf(initial.custodianName) }
    var handoverDate by remember { mutableStateOf(initial.handoverDateShamsi.ifBlank { defaultDate }) }
    var locationTag by remember { mutableStateOf(initial.locationTag) }
    var staffMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "ثبت اموال و اثاثیه اداری جدید" else "ویرایش اموال اداری", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام مال / دستگاه اداری (لپ‌تاپ، پرینتر، میز...) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = assetTag, onValueChange = { assetTag = it }, label = { Text("پلاک اموال (جمع‌داری)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = qrCode, onValueChange = { qrCode = it }, label = { Text("کد QR اموال") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = modelSerial, onValueChange = { modelSerial = it }, label = { Text("مدل / شماره سریال کارخانه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = staffMenu, onExpandedChange = { staffMenu = it }) {
                        OutlinedTextField(value = custodianName.ifBlank { "تحویل‌گیرنده / امین اموال" }, onValueChange = {}, readOnly = true, label = { Text("تحویل‌گیرنده (مسئول نگهداری)") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = staffMenu, onDismissRequest = { staffMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { custodianId = st.id; custodianName = st.name; staffMenu = false })
                            }
                        }
                    }
                }
                ShamsiDateField(value = handoverDate, label = "تاریخ تحویل اموال", onDateSelected = { handoverDate = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = locationTag, onValueChange = { locationTag = it }, label = { Text("واحد / محل استقرار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                onSave(
                    initial.copy(
                        name = name.trim(),
                        modelSerial = modelSerial.trim(),
                        assetTag = assetTag.trim(),
                        qrCode = qrCode.trim(),
                        equipmentKind = EquipmentKind.OFFICE_ASSET.name,
                        custodianStaffId = custodianId,
                        custodianName = custodianName,
                        handoverDateShamsi = handoverDate,
                        locationTag = locationTag.trim()
                    )
                )
            }) { Text("ذخیره اموال") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

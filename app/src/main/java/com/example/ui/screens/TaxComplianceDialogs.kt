package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BankAccount
import com.example.model.CostCenter
import com.example.model.FiscalYearConfig
import com.example.model.FixedAsset
import com.example.model.InspectionCase
import com.example.model.StaffLoan
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.Supplier
import com.example.model.computeEidiAmount
import com.example.model.computeEidiTax
import com.example.model.computeSanavatAmount
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BankAccountEditorDialog(
    initial: BankAccount,
    onDismiss: () -> Unit,
    onSave: (BankAccount) -> Unit
) {
    var code by remember { mutableStateOf(initial.accountCode.ifBlank { "1101" }) }
    var bankName by remember { mutableStateOf(initial.bankName) }
    var branchName by remember { mutableStateOf(initial.branchName) }
    var branchCode by remember { mutableStateOf(initial.branchCode) }
    var accountNumber by remember { mutableStateOf(initial.accountNumber) }
    var sheba by remember { mutableStateOf(initial.sheba) }
    var cardNumber by remember { mutableStateOf(initial.cardNumber) }
    var openingStr by remember { mutableStateOf(if (initial.openingBalance > 0) initial.openingBalance.toLong().toString() else "0") }
    var posTerminal by remember { mutableStateOf(initial.posTerminal) }
    var active by remember { mutableStateOf(initial.active) }
    val bankCodes = listOf("1101", "1102", "1103", "1104", "1105", "1106", "1107", "1108", "1109")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "تعریف حساب بانکی / صندوق جدید" else "ویرایش حساب ${initial.bankName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کد معین بانک / صندوق (۱۱۰۰ کل):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    bankCodes.forEach { c ->
                        FilterChip(selected = code == c, onClick = { code = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("نام بانک یا صندوق *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("bank_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = branchName, onValueChange = { branchName = it }, label = { Text("نام شعبه") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = branchCode, onValueChange = { branchCode = it }, label = { Text("کد شعبه") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("شماره حساب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sheba, onValueChange = { sheba = it }, label = { Text("شماره شبا (IR...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cardNumber, onValueChange = { cardNumber = it }, label = { Text("شماره کارت / پایانه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = openingStr,
                    onValueChange = { openingStr = ShamsiCalendar.stripNumericSeparators(it) },
                    label = { Text("مانده افتتاحیه اولیه (ریال)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("حساب تجاری / متصل به دستگاه کارت‌خوان (POS)")
                    Switch(checked = posTerminal, onCheckedChange = { posTerminal = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("حساب فعال است")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = bankName.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            accountCode = code,
                            bankName = bankName.trim(),
                            branchName = branchName.trim(),
                            branchCode = branchCode.trim(),
                            accountNumber = accountNumber.trim(),
                            sheba = sheba.trim().uppercase(),
                            cardNumber = cardNumber.trim(),
                            openingBalance = ShamsiCalendar.parseAmount(openingStr),
                            posTerminal = posTerminal,
                            active = active
                        )
                    )
                },
                modifier = Modifier.testTag("save_bank_account_button")
            ) { Text("ذخیره بانک") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FixedAssetEditorDialog(
    initial: FixedAsset,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (FixedAsset) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var tag by remember { mutableStateOf(initial.assetTag) }
    var purchaseDate by remember { mutableStateOf(initial.purchaseDateShamsi.ifBlank { defaultDate }) }
    var costStr by remember { mutableStateOf(if (initial.purchaseCost > 0) initial.purchaseCost.toLong().toString() else "") }
    var salvageStr by remember { mutableStateOf(if (initial.salvageValue > 0) initial.salvageValue.toLong().toString() else "0") }
    var lifeStr by remember { mutableStateOf(initial.usefulLifeYears.toString()) }
    var method by remember { mutableStateOf(initial.depreciationMethod.ifBlank { "STRAIGHT_LINE" }) }
    var rateStr by remember { mutableStateOf(initial.annualRatePercent.toString()) }
    var accDepStr by remember { mutableStateOf(if (initial.accumulatedDepreciation > 0) initial.accumulatedDepreciation.toLong().toString() else "0") }
    var cc by remember { mutableStateOf(runCatching { CostCenter.valueOf(initial.costCenter) }.getOrDefault(CostCenter.GENERAL)) }
    var note by remember { mutableStateOf(initial.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "ثبت دارایی ثابت / تجهیز سرمایه‌ای" else "ویرایش دارایی ${initial.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام دارایی (تجهیز آزمون، خودرو، سیستم...) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("asset_name_input"))
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("شماره پلاک اموال") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ShamsiDateField(value = purchaseDate, label = "تاریخ خرید / بهره‌برداری", onDateSelected = { purchaseDate = it }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costStr,
                        onValueChange = { costStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("بهای تمام‌شده (ریال) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salvageStr,
                        onValueChange = { salvageStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("ارزش اسقاط (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("روش استهلاک (ماده ۱۴۹ قانون مالیات‌ها):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = method == "STRAIGHT_LINE", onClick = { method = "STRAIGHT_LINE" }, label = { Text("خط مستقیم") })
                    FilterChip(selected = method == "DECLINING_BALANCE", onClick = { method = "DECLINING_BALANCE" }, label = { Text("نزولی") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lifeStr, onValueChange = { lifeStr = it }, label = { Text("عمر مفید (سال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rateStr, onValueChange = { rateStr = it }, label = { Text("نرخ استهلاک ٪") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                if (initial.id.isNotBlank()) {
                    OutlinedTextField(
                        value = accDepStr,
                        onValueChange = { accDepStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("استهلاک انباشته تاکنون") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CostCenter.entries.forEach { center ->
                        FilterChip(selected = cc == center, onClick = { cc = center }, label = { Text(center.labelFa) })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && ShamsiCalendar.parseAmount(costStr) > 0.0,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            assetTag = tag.trim(),
                            purchaseDateShamsi = purchaseDate.trim(),
                            purchaseCost = ShamsiCalendar.parseAmount(costStr),
                            salvageValue = ShamsiCalendar.parseAmount(salvageStr),
                            usefulLifeYears = (ShamsiCalendar.toLatinDigits(lifeStr).toIntOrNull() ?: 5).coerceIn(1, 100),
                            depreciationMethod = method,
                            annualRatePercent = (ShamsiCalendar.parseDoubleOrNull(rateStr) ?: 20.0).coerceIn(0.0, 100.0),
                            accumulatedDepreciation = ShamsiCalendar.parseAmount(accDepStr),
                            costCenter = cc.name,
                            note = note.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_fixed_asset_button")
            ) { Text("ثبت دارایی") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupplierTaxEditorDialog(
    initial: Supplier = Supplier(),
    onDismiss: () -> Unit,
    onSave: (Supplier) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var personType by remember { mutableStateOf(initial.personType.ifBlank { "LEGAL" }) }
    var nid by remember { mutableStateOf(initial.nid) }
    var eco by remember { mutableStateOf(initial.eco) }
    var reg by remember { mutableStateOf(initial.reg) }
    var post by remember { mutableStateOf(initial.post) }
    var addr by remember { mutableStateOf(initial.addr) }
    var vatSubject by remember { mutableStateOf(initial.vatSubject) }
    var subcontractor by remember { mutableStateOf(initial.subcontractor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "تأمین‌کننده / پیمانکار جدید" else "ویرایش ${initial.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام شخص / شرکت فروشنده *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("supplier_name_input"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = personType == "LEGAL", onClick = { personType = "LEGAL" }, label = { Text("شخص حقوقی") })
                    FilterChip(selected = personType == "NATURAL", onClick = { personType = "NATURAL" }, label = { Text("شخص حقیقی") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nid, onValueChange = { nid = it }, label = { Text("شناسه / کد ملی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = eco, onValueChange = { eco = it }, label = { Text("کد اقتصادی (۱۶۹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = post, onValueChange = { post = it }, label = { Text("کد پستی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = reg, onValueChange = { reg = it }, label = { Text("شماره ثبت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("نشانی کامل") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("مشمول ارزش افزوده / مؤدی")
                    Switch(checked = vatSubject, onCheckedChange = { vatSubject = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("پیمانکار جزء (مشمول ماده ۱۰۴/۳۸)")
                    Switch(checked = subcontractor, onCheckedChange = { subcontractor = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            personType = personType,
                            nid = nid.trim(),
                            eco = eco.trim(),
                            reg = reg.trim(),
                            post = post.trim(),
                            addr = addr.trim(),
                            vatSubject = vatSubject,
                            subcontractor = subcontractor
                        )
                    )
                },
                modifier = Modifier.testTag("save_supplier_button")
            ) { Text("ثبت فروشنده") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffLoanEditorDialog(
    staff: List<StaffMember>,
    bankAccounts: List<BankAccount>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (loan: StaffLoan, postJournal: Boolean, bankId: String, bankCode: String) -> Unit
) {
    val activeStaff = remember(staff) { StaffSelector.activeStaffOrFallback(staff) }
    var pickedStaff by remember(activeStaff) { mutableStateOf(activeStaff.firstOrNull()) }
    var grantDate by remember { mutableStateOf(defaultDate) }
    var principalStr by remember { mutableStateOf("") }
    var countStr by remember { mutableStateOf("10") }
    var note by remember { mutableStateOf("") }
    var postJournal by remember { mutableStateOf(true) }
    var pickedBank by remember(bankAccounts) { mutableStateOf(bankAccounts.firstOrNull { it.active }) }
    var staffMenu by remember { mutableStateOf(false) }
    var bankMenu by remember { mutableStateOf(false) }

    val principal = ShamsiCalendar.parseAmount(principalStr)
    val cnt = (ShamsiCalendar.toLatinDigits(countStr).toIntOrNull() ?: 1).coerceIn(1, 120)
    val instAmt = if (principal > 0) kotlin.math.round(principal / cnt.toDouble()) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت وام / مساعده قسطی پرسنل", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeStaff.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = staffMenu, onExpandedChange = { staffMenu = it }) {
                        OutlinedTextField(value = pickedStaff?.name ?: "انتخاب همکار *", onValueChange = {}, readOnly = true, label = { Text("پرسنل") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = staffMenu, onDismissRequest = { staffMenu = false }) {
                            activeStaff.forEach { st ->
                                DropdownMenuItem(text = { Text(st.name) }, onClick = { pickedStaff = st; staffMenu = false })
                            }
                        }
                    }
                }
                ShamsiDateField(value = grantDate, label = "تاریخ پرداخت وام", onDateSelected = { grantDate = it }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principalStr,
                        onValueChange = { principalStr = ShamsiCalendar.stripNumericSeparators(it) },
                        label = { Text("مبلغ کل وام (ریال) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        modifier = Modifier.weight(1.3f).testTag("loan_principal_input")
                    )
                    OutlinedTextField(value = countStr, onValueChange = { countStr = it }, label = { Text("تعداد قسط") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                }
                if (instAmt > 0) {
                    Text("مبلغ هر قسط ماهانه (کسر خودکار از حقوق): ${ShamsiCalendar.formatRial(instAmt)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                if (bankAccounts.isNotEmpty() && postJournal) {
                    ExposedDropdownMenuBox(expanded = bankMenu, onExpandedChange = { bankMenu = it }) {
                        OutlinedTextField(value = pickedBank?.displayTitle() ?: "بانک پیش‌فرض (۱۱۰۱)", onValueChange = {}, readOnly = true, label = { Text("بانک پرداخت‌کننده") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bankMenu) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = bankMenu, onDismissRequest = { bankMenu = false }) {
                            bankAccounts.filter { it.active }.forEach { b ->
                                DropdownMenuItem(text = { Text(b.displayTitle()) }, onClick = { pickedBank = b; bankMenu = false })
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = postJournal, onCheckedChange = { postJournal = it })
                    Text("صدور سند خودکار (بدهکار ۱۶۰۰ / بستانکار بانک)", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = pickedStaff != null && principal > 0.0,
                onClick = {
                    val st = pickedStaff!!
                    onSave(
                        StaffLoan(
                            staffId = st.id,
                            staffName = st.name,
                            grantDateShamsi = grantDate,
                            principalAmount = principal,
                            remainingAmount = principal,
                            installmentCount = cnt,
                            paidInstallments = 0,
                            monthlyInstallment = instAmt,
                            startPeriodLabel = grantDate.take(7),
                            bankAccountId = pickedBank?.id.orEmpty(),
                            status = "ACTIVE",
                            note = note.trim()
                        ),
                        postJournal,
                        pickedBank?.id.orEmpty(),
                        pickedBank?.accountCode?.ifBlank { "1101" } ?: "1101"
                    )
                },
                modifier = Modifier.testTag("save_staff_loan_button")
            ) { Text("ثبت وام") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun FiscalYearConfigDialog(
    initial: FiscalYearConfig,
    onDismiss: () -> Unit,
    onSave: (FiscalYearConfig) -> Unit
) {
    var yearStr by remember { mutableStateOf(initial.fiscalYear.toString()) }
    var vatStr by remember { mutableStateOf(initial.vatPercent.toString()) }
    var minWageStr by remember { mutableStateOf(initial.ssoMinDailyWageRial.toLong().toString()) }
    var salaryExStr by remember { mutableStateOf(initial.monthlySalaryTaxExemptRial.toLong().toString()) }
    var eidiExStr by remember { mutableStateOf(initial.eidiTaxExemptRial.toLong().toString()) }
    var workshopCode by remember { mutableStateOf(initial.ssoWorkshopCode) }
    var branchCode by remember { mutableStateOf(initial.ssoBranchCode) }
    var moadianId by remember { mutableStateOf(initial.moadianMemoryId) }
    var corpTaxStr by remember { mutableStateOf((initial.corporateTaxRate * 100.0).toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("پارامترهای قانونی مالیات، بیمه و سامانه مؤدیان", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("سال مالی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = vatStr, onValueChange = { vatStr = it }, label = { Text("نرخ ارزش افزوده ٪") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = minWageStr, onValueChange = { minWageStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("حداقل دستمزد روزانه تأمین اجتماعی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = salaryExStr, onValueChange = { salaryExStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("معافیت ماهانه مالیات حقوق (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eidiExStr, onValueChange = { eidiExStr = ShamsiCalendar.stripNumericSeparators(it) }, label = { Text("معافیت سالانه عیدی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandSeparatorVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = workshopCode, onValueChange = { workshopCode = it }, label = { Text("کد کارگاه بیمه") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = branchCode, onValueChange = { branchCode = it }, label = { Text("کد شعبه بیمه") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = moadianId, onValueChange = { moadianId = it }, label = { Text("شناسه یکتای حافظه مالیاتی (مؤدیان)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = corpTaxStr, onValueChange = { corpTaxStr = it }, label = { Text("نرخ مالیات عملکرد ٪ (ماده ۱۰۵)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val vat = (ShamsiCalendar.parseDoubleOrNull(vatStr) ?: initial.vatPercent).coerceIn(0.0, 100.0)
                    val corp = ((ShamsiCalendar.parseDoubleOrNull(corpTaxStr) ?: 25.0) / 100.0).coerceIn(0.0, 1.0)
                    onSave(
                        initial.copy(
                            fiscalYear = ShamsiCalendar.toLatinDigits(yearStr).toIntOrNull() ?: initial.fiscalYear,
                            vatPercent = vat,
                            ssoMinDailyWageRial = ShamsiCalendar.parseAmount(minWageStr).takeIf { it > 0 } ?: initial.ssoMinDailyWageRial,
                            monthlySalaryTaxExemptRial = ShamsiCalendar.parseAmount(salaryExStr),
                            eidiTaxExemptRial = ShamsiCalendar.parseAmount(eidiExStr),
                            ssoWorkshopCode = workshopCode.trim(),
                            ssoBranchCode = branchCode.trim(),
                            moadianMemoryId = moadianId.trim(),
                            corporateTaxRate = corp
                        )
                    )
                },
                modifier = Modifier.testTag("save_fiscal_config_button")
            ) { Text("ذخیره تنظیمات مالیاتی") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaseMoadianEditorDialog(
    caseItem: InspectionCase,
    onDismiss: () -> Unit,
    onSave: (invoiceType: Int, subject: Int, settlement: Int, taxId: String, refTaxId: String) -> Unit
) {
    var invType by remember { mutableIntStateOf(caseItem.moadianInvoiceType.coerceIn(1, 2)) }
    var subject by remember { mutableIntStateOf(caseItem.moadianSubject.coerceIn(1, 4)) }
    var settlement by remember { mutableIntStateOf(caseItem.moadianSettlement.coerceIn(1, 3)) }
    var taxId by remember { mutableStateOf(caseItem.moadianTaxId) }
    var refTaxId by remember { mutableStateOf(caseItem.moadianRefTaxId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مشخصات سامانه مؤدیان (${caseItem.caseNo})", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نوع صورتحساب:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = invType == 1, onClick = { invType = 1 }, label = { Text("نوع اول (حقوقی / با کد اقتصادی)") })
                    FilterChip(selected = invType == 2, onClick = { invType = 2 }, label = { Text("نوع دوم (مصرف‌کننده نهایی)") })
                }
                Text("موضوع صورتحساب:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "اصلی", 2 to "اصلاحی", 3 to "ابطالی", 4 to "برگشت از فروش").forEach { (code, lbl) ->
                        FilterChip(selected = subject == code, onClick = { subject = code }, label = { Text(lbl) })
                    }
                }
                Text("روش تسویه:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "نقدی", 2 to "نسیه", 3 to "نقد/نسیه").forEach { (code, lbl) ->
                        FilterChip(selected = settlement == code, onClick = { settlement = code }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = taxId, onValueChange = { taxId = it }, label = { Text("شماره منحصر به فرد مالیاتی (۲۲ کاراکتری - پس از ارسال)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (subject > 1) {
                    OutlinedTextField(value = refTaxId, onValueChange = { refTaxId = it }, label = { Text("شماره مالیاتی صورتحساب مرجع *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(invType, subject, settlement, taxId, refTaxId) }, modifier = Modifier.testTag("save_case_moadian_button")) { Text("ذخیره") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun EidiSanavatHelperDialog(
    staffMember: StaffMember,
    fiscalConfig: FiscalYearConfig,
    onDismiss: () -> Unit,
    onApply: (eidi: Double, sanavat: Double) -> Unit
) {
    var monthsStr by remember { mutableStateOf("12") }
    val months = (ShamsiCalendar.parseDoubleOrNull(monthsStr) ?: 12.0).coerceIn(0.0, 12.0)
    val eidi = computeEidiAmount(staffMember.baseSalary, months, fiscalConfig)
    val eidiTax = computeEidiTax(eidi, fiscalConfig)
    val sanavat = computeSanavatAmount(staffMember.baseSalary, months)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("محاسبه عیدی و سنوات قانونی: ${staffMember.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("حقوق پایه مبنا: ${ShamsiCalendar.formatRial(staffMember.baseSalary)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = monthsStr, onValueChange = { monthsStr = it }, label = { Text("تعداد ماه کارکرد (۰ تا ۱۲)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
                Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("عیدی قانونی (دو برابر پایه تا سقف ۳ برابر حداقل دستمزد):", style = MaterialTheme.typography.labelSmall)
                        Text(ShamsiCalendar.formatRial(eidi), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("مالیات عیدی (۱۰٪ مازاد معافیت سالانه): ${ShamsiCalendar.formatRial(eidiTax)}", style = MaterialTheme.typography.labelSmall)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Text("سنوات پایان کار (یک ماه حقوق پایه به ازای هر سال - معاف از مالیات و بیمه):", style = MaterialTheme.typography.labelSmall)
                        Text(ShamsiCalendar.formatRial(sanavat), fontWeight = FontWeight.Bold, color = PassEmerald)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(eidi, sanavat) }) { Text("اعمال در فیش حقوق") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("بستن") } }
    )
}

package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LineItem
import com.example.model.computeInvoiceTotals
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import kotlin.math.round

val INVOICE_UNIT_PRESETS = listOf(
    "عدد",
    "دستگاه",
    "نفر",
    "ساعت",
    "روز",
    "جلسه",
    "دوره",
    "مورد",
    "پروژه",
    "مترمربع",
    "بسته"
)

val PAYMENT_TERMS_PRESETS = listOf(
    "نقدی همزمان با صدور",
    "۵۰٪ پیش‌پرداخت و ۵۰٪ تحویل گواهی",
    "۳۰ روزه پس از صدور فاکتور",
    "تسویه کامل قبل از صدور گواهینامه"
)

@Immutable
data class DraftLineItem(
    val key: Long,
    val description: String = "",
    val qtyText: String = "1",
    val unit: String = "عدد",
    val unitPriceText: String = "0",
    val vatApplicable: Boolean = true
) {
    fun toLineItem(): LineItem = LineItem(
        description = description.trim(),
        qty = ShamsiCalendar.parseAmount(qtyText).coerceAtLeast(0.0),
        unit = unit.trim().ifBlank { "عدد" },
        unitPrice = ShamsiCalendar.parseAmount(unitPriceText).coerceAtLeast(0.0),
        vatApplicable = vatApplicable
    )

    companion object {
        private var seq = 1L
        fun nextKey(): Long = seq++

        fun fromLineItem(item: LineItem): DraftLineItem = DraftLineItem(
            key = nextKey(),
            description = item.description,
            qtyText = ShamsiCalendar.toLatinDigits(ShamsiCalendar.formatPlainNumber(item.qty)).ifBlank { "1" },
            unit = item.unit.ifBlank { "عدد" },
            unitPriceText = item.unitPrice.toLong().toString(),
            vatApplicable = item.vatApplicable
        )
    }
}

@Immutable
data class QuickLinePreset(
    val label: String,
    val lineItem: LineItem
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceLineItemsEditor(
    draftItems: List<DraftLineItem>,
    onItemsChange: (List<DraftLineItem>) -> Unit,
    discountText: String,
    onDiscountChange: (String) -> Unit,
    vatPercent: Double,
    poNumber: String,
    onPoNumberChange: (String) -> Unit,
    pfUntilShamsi: String,
    onPfUntilChange: (String) -> Unit,
    invoiceDueShamsi: String,
    onInvoiceDueChange: (String) -> Unit,
    paymentTerms: String,
    onPaymentTermsChange: (String) -> Unit,
    financialNote: String,
    onFinancialNoteChange: (String) -> Unit,
    presets: List<QuickLinePreset> = emptyList(),
    readOnly: Boolean = false
) {
    val lineItems = remember(draftItems) { draftItems.map { it.toLineItem() } }
    val discountVal = remember(discountText) { ShamsiCalendar.parseAmount(discountText).coerceAtLeast(0.0) }
    val totals = remember(lineItems, discountVal, vatPercent) {
        computeInvoiceTotals(lineItems, discountVal, vatPercent)
    }
    val allVatChecked = draftItems.isNotEmpty() && draftItems.all { it.vatApplicable }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick presets (service subItems, attendee tuition, etc.)
        if (!readOnly && presets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "افزودن سریع از تعرفه‌ها / محاسبه خودکار:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = {
                                val next = DraftLineItem.fromLineItem(preset.lineItem)
                                val cleaned = if (draftItems.size == 1 &&
                                    draftItems.first().description.isBlank() &&
                                    ShamsiCalendar.parseAmount(draftItems.first().unitPriceText) == 0.0
                                ) {
                                    listOf(next)
                                } else {
                                    draftItems + next
                                }
                                onItemsChange(cleaned)
                            },
                            label = { Text(ShamsiCalendar.toPersianDigits(preset.label)) }
                        )
                    }
                }
            }
        }

        // Master VAT toggle & Add Row button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                ShamsiCalendar.toPersianDigits("اقلام پیش‌فاکتور / فاکتور (${draftItems.size} ردیف)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (!readOnly) {
                TextButton(
                    onClick = {
                        val target = !allVatChecked
                        onItemsChange(draftItems.map { it.copy(vatApplicable = target) })
                    }
                ) {
                    Icon(
                        if (allVatChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        ShamsiCalendar.toPersianDigits(
                            if (allVatChecked) "حذف مالیات همه" else "تیک مالیات همه (${vatPercent.toInt()}٪)"
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        draftItems.forEachIndexed { idx, row ->
            val itemObj = row.toLineItem()
            val rowGross = itemObj.lineTotal()
            val rowVat = if (row.vatApplicable && vatPercent > 0.0) {
                round(rowGross * vatPercent / 100.0)
            } else 0.0

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.small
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
                            ShamsiCalendar.toPersianDigits("ردیف ${idx + 1}"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!readOnly && draftItems.size > 1) {
                            IconButton(
                                onClick = {
                                    onItemsChange(draftItems.filterIndexed { i, _ -> i != idx })
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "حذف ردیف",
                                    tint = FailCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = row.description,
                        onValueChange = { txt ->
                            if (!readOnly) {
                                onItemsChange(draftItems.mapIndexed { i, it ->
                                    if (i == idx) it.copy(description = txt) else it
                                })
                            }
                        },
                        readOnly = readOnly,
                        label = { Text("شرح کالا / خدمت ایمنی و آموزشی") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = row.qtyText,
                            onValueChange = { txt ->
                                if (!readOnly) {
                                    val clean = ShamsiCalendar.stripNumericSeparators(txt)
                                    onItemsChange(draftItems.mapIndexed { i, it ->
                                        if (i == idx) it.copy(qtyText = clean) else it
                                    })
                                }
                            },
                            readOnly = readOnly,
                            label = { Text("تعداد") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            visualTransformation = ThousandSeparatorVisualTransformation(allowDecimal = true),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )

                        var unitMenuExpanded by remember(row.key) { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = unitMenuExpanded && !readOnly,
                            onExpandedChange = { if (!readOnly) unitMenuExpanded = it },
                            modifier = Modifier.weight(1.1f)
                        ) {
                            OutlinedTextField(
                                value = row.unit,
                                onValueChange = { txt ->
                                    if (!readOnly) {
                                        onItemsChange(draftItems.mapIndexed { i, it ->
                                            if (i == idx) it.copy(unit = txt) else it
                                        })
                                    }
                                },
                                readOnly = readOnly,
                                label = { Text("واحد") },
                                singleLine = true,
                                trailingIcon = {
                                    if (!readOnly) ExposedDropdownMenuDefaults.TrailingIcon(unitMenuExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = unitMenuExpanded && !readOnly,
                                onDismissRequest = { unitMenuExpanded = false }
                            ) {
                                INVOICE_UNIT_PRESETS.forEach { presetUnit ->
                                    DropdownMenuItem(
                                        text = { Text(presetUnit) },
                                        onClick = {
                                            onItemsChange(draftItems.mapIndexed { i, it ->
                                                if (i == idx) it.copy(unit = presetUnit) else it
                                            })
                                            unitMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = row.unitPriceText,
                        onValueChange = { txt ->
                            if (!readOnly) {
                                val clean = ShamsiCalendar.stripNumericSeparators(txt)
                                onItemsChange(draftItems.mapIndexed { i, it ->
                                    if (i == idx) it.copy(unitPriceText = clean) else it
                                })
                            }
                        },
                        readOnly = readOnly,
                        label = { Text("مبلغ واحد (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = row.vatApplicable,
                                enabled = !readOnly,
                                onCheckedChange = { checked ->
                                    onItemsChange(draftItems.mapIndexed { i, it ->
                                        if (i == idx) it.copy(vatApplicable = checked) else it
                                    })
                                }
                            )
                            Text(
                                ShamsiCalendar.toPersianDigits("مشمول مالیات ارزش افزوده (${vatPercent.toInt()}٪)"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.extraSmall,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "جمع ردیف: ${ShamsiCalendar.formatRial(rowGross)}  |  مالیات ردیف: ${if (row.vatApplicable) ShamsiCalendar.formatRial(rowVat) else "معاف"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "جمع نهایی ردیف: ${ShamsiCalendar.formatRial(rowGross + rowVat)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (!readOnly) {
            OutlinedButton(
                onClick = {
                    onItemsChange(
                        draftItems + DraftLineItem(
                            key = DraftLineItem.nextKey(),
                            description = "",
                            qtyText = "1",
                            unit = draftItems.lastOrNull()?.unit ?: "عدد",
                            unitPriceText = "0",
                            vatApplicable = true
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_invoice_line_item_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("افزودن ردیف جدید به فاکتور")
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 330.dp
            if (isNarrow) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { if (!readOnly) onDiscountChange(ShamsiCalendar.stripNumericSeparators(it)) },
                        readOnly = readOnly,
                        label = { Text("تخفیف کل (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = poNumber,
                        onValueChange = { if (!readOnly) onPoNumberChange(it) },
                        readOnly = readOnly,
                        label = { Text("شماره سفارش / قرارداد (PO)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ShamsiDateField(
                        value = pfUntilShamsi,
                        label = "اعتبار پیش‌فاکتور",
                        onDateSelected = { if (!readOnly) onPfUntilChange(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ShamsiDateField(
                        value = invoiceDueShamsi,
                        label = "سررسید پرداخت",
                        onDateSelected = { if (!readOnly) onInvoiceDueChange(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { if (!readOnly) onDiscountChange(ShamsiCalendar.stripNumericSeparators(it)) },
                            readOnly = readOnly,
                            label = { Text("تخفیف کل (ریال)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = ThousandSeparatorVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = poNumber,
                            onValueChange = { if (!readOnly) onPoNumberChange(it) },
                            readOnly = readOnly,
                            label = { Text("شماره سفارش / قرارداد (PO)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShamsiDateField(
                            value = pfUntilShamsi,
                            label = "اعتبار پیش‌فاکتور",
                            onDateSelected = { if (!readOnly) onPfUntilChange(it) },
                            modifier = Modifier.weight(1f)
                        )
                        ShamsiDateField(
                            value = invoiceDueShamsi,
                            label = "سررسید پرداخت",
                            onDateSelected = { if (!readOnly) onInvoiceDueChange(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Payment terms + presets
        OutlinedTextField(
            value = paymentTerms,
            onValueChange = { if (!readOnly) onPaymentTermsChange(it) },
            readOnly = readOnly,
            label = { Text("شرایط پرداخت و تسویه") },
            modifier = Modifier.fillMaxWidth()
        )
        if (!readOnly) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PAYMENT_TERMS_PRESETS.forEach { preset ->
                    AssistChip(
                        onClick = { onPaymentTermsChange(preset) },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = financialNote,
            onValueChange = { if (!readOnly) onFinancialNoteChange(it) },
            readOnly = readOnly,
            label = { Text("توضیحات مالی / یادداشت فاکتور") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Live Totals Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("خلاصه محاسبه فاکتور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                SummaryRow("جمع کل اقلام:", ShamsiCalendar.formatRial(totals.subTotal))
                if (totals.discount > 0.0) {
                    SummaryRow("تخفیف:", "- ${ShamsiCalendar.formatRial(totals.discount)}")
                }
                SummaryRow("مبلغ خالص مشمول مالیات:", ShamsiCalendar.formatRial(totals.taxableNet))
                if (totals.exemptNet > 0.0) {
                    SummaryRow("مبلغ خالص معاف از مالیات:", ShamsiCalendar.formatRial(totals.exemptNet))
                }
                SummaryRow(
                    ShamsiCalendar.toPersianDigits("مالیات بر ارزش افزوده (${vatPercent.toInt()}٪):"),
                    ShamsiCalendar.formatRial(totals.vatAmount)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("جمع کل قابل پرداخت:", fontWeight = FontWeight.Bold)
                    Text(
                        ShamsiCalendar.formatRial(totals.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PassEmerald
                    )
                }
                Text(
                    "به حروف: ${ShamsiCalendar.numberToPersianWords(totals.grandTotal.toLong())} ریال",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun InvoiceLineItemsPreviewList(
    lineItems: List<LineItem>,
    vatPercent: Double,
    discount: Double,
    subTotal: Double,
    netAmount: Double,
    vatAmount: Double,
    paidAmount: Double,
    poNumber: String = "",
    paymentTerms: String = "",
    pfUntilShamsi: String = "",
    invoiceDateShamsi: String = "",
    invoiceDueShamsi: String = "",
    financialNote: String = ""
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (poNumber.isNotBlank()) {
            Text(
                ShamsiCalendar.toPersianDigits("شماره سفارش / قرارداد: $poNumber"),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
        if (invoiceDateShamsi.isNotBlank() || invoiceDueShamsi.isNotBlank() || pfUntilShamsi.isNotBlank()) {
            val dateLine = buildList {
                if (pfUntilShamsi.isNotBlank()) add("اعتبار پیش‌فاکتور: $pfUntilShamsi")
                if (invoiceDateShamsi.isNotBlank()) add("صدور فاکتور: $invoiceDateShamsi")
                if (invoiceDueShamsi.isNotBlank()) add("سررسید: $invoiceDueShamsi")
            }.joinToString("  |  ")
            Text(
                ShamsiCalendar.toPersianDigits(dateLine),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (lineItems.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            Text("اقلام و تعرفه‌ها:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            lineItems.forEachIndexed { idx, li ->
                val lineTot = li.lineTotal()
                val rowVat = if (li.vatApplicable && vatPercent > 0.0) round(lineTot * vatPercent / 100.0) else 0.0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            ShamsiCalendar.toPersianDigits("${idx + 1}. ${li.description.ifBlank { "-" }}"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                ShamsiCalendar.toPersianDigits(
                                    "${ShamsiCalendar.formatPlainNumber(li.qty)} ${li.unit.ifBlank { "عدد" }} × ${ShamsiCalendar.formatRial(li.unitPrice, "")}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (li.vatApplicable) {
                                    ShamsiCalendar.toPersianDigits("مالیات ${vatPercent.toInt()}٪: ${ShamsiCalendar.formatRial(rowVat, "")}")
                                } else {
                                    "معاف از مالیات"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (li.vatApplicable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "جمع ردیف (با مالیات): ${ShamsiCalendar.formatRial(lineTot + rowVat)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
        }

        if (subTotal > 0.0 && discount > 0.0) {
            SummaryRow("جمع کل قبل از تخفیف:", ShamsiCalendar.formatRial(subTotal))
            SummaryRow("تخفیف:", "- ${ShamsiCalendar.formatRial(discount)}")
        }
        SummaryRow("مبلغ خالص:", ShamsiCalendar.formatRial(netAmount))
        SummaryRow(
            ShamsiCalendar.toPersianDigits("مالیات بر ارزش افزوده (${vatPercent.toInt()}٪):"),
            ShamsiCalendar.formatRial(vatAmount)
        )
        val total = netAmount + vatAmount
        val balance = (total - paidAmount).coerceAtLeast(0.0)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("جمع کل:", fontWeight = FontWeight.Bold)
            Text(ShamsiCalendar.formatRial(total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Text(
            "دریافتی تاکنون: ${ShamsiCalendar.formatRial(paidAmount)}  |  مانده: ${ShamsiCalendar.formatRial(balance)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (balance > 0) FailCrimson else PassEmerald,
            fontWeight = FontWeight.SemiBold
        )
        if (paymentTerms.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                "شرایط پرداخت: $paymentTerms",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (financialNote.isNotBlank()) {
            Text(
                "یادداشت مالی: $financialNote",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

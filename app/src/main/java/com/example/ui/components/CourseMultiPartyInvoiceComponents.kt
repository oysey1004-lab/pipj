package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Client
import com.example.model.CourseAttendee
import com.example.model.CourseFeeSplitAllocation
import com.example.model.CourseFeeSplitMode
import com.example.model.CoursePartyInvoice
import com.example.model.LineItem
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.distributeAmountExact
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.ShamsiCalendar
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseMultiPartyInvoicesCard(
    workspace: Workspace,
    course: TrainingCourse,
    onOpenFeeSplit: () -> Unit,
    onAddInvoice: () -> Unit,
    onEditInvoice: (CoursePartyInvoice) -> Unit,
    onConfirmInvoice: (CoursePartyInvoice) -> Unit,
    onConfirmAllDrafts: () -> Unit,
    onDeleteDraftInvoice: (CoursePartyInvoice) -> Unit,
    onOpenPaymentDialog: (CoursePartyInvoice) -> Unit,
    onVoidPayment: (CoursePartyInvoice, Int) -> Unit,
    onRevertInvoice: (CoursePartyInvoice) -> Unit,
    onExportPdf: (CoursePartyInvoice) -> Unit,
    onOpenLayoutEditor: () -> Unit
) {
    val invoices = remember(course) { course.allInvoices() }
    val draftReadyCount = invoices.count { it.invoiceStage == 0 && it.totalAmount() > 0.0 }

    Card(shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "فاکتورهای کارفرمایان و فراگیران دوره",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        ShamsiCalendar.toPersianDigits("${invoices.size} فاکتور"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (invoices.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "جمع کل فاکتورها (با مالیات): ${ShamsiCalendar.formatRial(course.totalInvoicesGross())}"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "خالص کل: ${ShamsiCalendar.formatRial(course.totalInvoicesNet())}  |  مالیات کل: ${ShamsiCalendar.formatRial(course.totalInvoicesVat())}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            ShamsiCalendar.toPersianDigits(
                                "وصولی کل: ${ShamsiCalendar.formatRial(course.totalInvoicesPaid())}  |  مانده کل: ${ShamsiCalendar.formatRial(course.totalInvoicesBalanceDue())}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (course.totalInvoicesBalanceDue() > 0.0) AmberSecondary else PassEmerald
                        )
                    }
                }
            } else {
                Text(
                    "می‌توانید مبلغ کل دوره را بین چند شرکت (کارفرما) و فراگیر تقسیم کنید یا برای هرکدام فاکتور جداگانه با مبلغ، تعداد، واحد و مالیات بر ارزش افزوده اختصاصی صادر نمایید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenFeeSplit,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 140.dp)
                        .testTag("open_course_fee_splitter_button")
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تقسیم مبلغ کل دوره")
                }
                OutlinedButton(
                    onClick = onAddInvoice,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 140.dp)
                        .testTag("add_course_party_invoice_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن فاکتور جدید")
                }
            }

            if (draftReadyCount >= 2) {
                OutlinedButton(
                    onClick = onConfirmAllDrafts,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_all_course_drafts_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = PassEmerald)
                    Spacer(Modifier.width(6.dp))
                    Text(ShamsiCalendar.toPersianDigits("تأیید و صدور یکجای $draftReadyCount پیش‌فاکتور"))
                }
            }

            invoices.forEachIndexed { invIndex, inv ->
                val partyTypeLabel = when (inv.partyType) {
                    "CLIENT" -> "شرکت / کارفرما"
                    "ATTENDEE" -> {
                        val linked = course.attendees.firstOrNull { it.attendeeId == inv.attendeeId }
                        if (linked != null && linked.isCompanySponsored()) "فراگیر (${linked.clientName})" else "فراگیر آزاد"
                    }
                    else -> "طرف حساب"
                }
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        if (inv.partyType == "CLIENT") Icons.Default.Business else Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        inv.partyName.ifBlank { "طرف حساب ${invIndex + 1}" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    ShamsiCalendar.toPersianDigits(
                                        buildString {
                                            append("${inv.invoiceNo.ifBlank { "پیش‌فاکتور" }} • $partyTypeLabel")
                                            if (inv.nationalId.isNotBlank()) append(" • شناسه/ملی: ${inv.nationalId}")
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (inv.invoiceStage >= 1) PassEmerald.copy(alpha = 0.16f) else AmberSecondary.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    if (inv.invoiceStage >= 1) "فاکتور رسمی" else "پیش‌فاکتور",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inv.invoiceStage >= 1) PassEmerald else AmberSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        InvoiceLineItemsPreviewList(
                            lineItems = inv.lineItems,
                            vatPercent = workspace.vatPercent,
                            discount = inv.discount,
                            subTotal = inv.subTotal,
                            netAmount = inv.netAmount,
                            vatAmount = inv.vatAmount,
                            paidAmount = inv.paidAmount,
                            poNumber = inv.poNumber,
                            paymentTerms = inv.paymentTerms,
                            pfUntilShamsi = inv.pfUntilShamsi,
                            invoiceDateShamsi = inv.invoiceDateShamsi,
                            invoiceDueShamsi = inv.invoiceDueShamsi,
                            financialNote = inv.financialNote
                        )

                        if (inv.payments.isNotEmpty()) {
                            HorizontalDivider()
                            Text("سوابق پرداخت این فاکتور:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            inv.payments.forEachIndexed { payIdx, pay ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ShamsiCalendar.toPersianDigits("${pay.dateShamsi} • ${pay.method} (${pay.refNo.ifBlank { "-" }})"),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            ShamsiCalendar.formatRial(pay.amount),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = PassEmerald
                                        )
                                    }
                                    IconButton(onClick = { onVoidPayment(inv, payIdx) }) {
                                        Icon(Icons.Default.Undo, contentDescription = "ابطال دریافت", tint = FailCrimson)
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (inv.invoiceStage == 0) {
                                OutlinedButton(
                                    onClick = { onEditInvoice(inv) },
                                    modifier = Modifier.weight(1f).widthIn(min = 120.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ویرایش اقلام")
                                }
                                if (inv.lineItems.isNotEmpty() && inv.totalAmount() > 0.0) {
                                    Button(
                                        onClick = { onConfirmInvoice(inv) },
                                        modifier = Modifier.weight(1f).widthIn(min = 120.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("صدور فاکتور")
                                    }
                                }
                                if (inv.paidAmount <= 0.0) {
                                    IconButton(onClick = { onDeleteDraftInvoice(inv) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف پیش‌فاکتور", tint = FailCrimson)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onOpenPaymentDialog(inv) },
                                    modifier = Modifier.weight(1f).widthIn(min = 125.dp)
                                ) {
                                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("دریافت وجه")
                                }
                                OutlinedButton(
                                    onClick = { onRevertInvoice(inv) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FailCrimson),
                                    modifier = Modifier.weight(1f).widthIn(min = 125.dp)
                                ) {
                                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("برگشت به پیش‌فاکتور")
                                }
                            }
                            if (inv.lineItems.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onExportPdf(inv) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (inv.invoiceStage >= 1) "PDF فاکتور رسمی" else "PDF پیش‌فاکتور")
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenLayoutEditor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_course_invoice_layout_editor_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تنظیم و جابجایی مهر و امضای پیش‌فاکتور و فاکتور")
            }
        }
    }
}

private data class SplitRowDraft(
    val uid: String = UUID.randomUUID().toString().take(8),
    val partyType: String, // CLIENT | ATTENDEE | CUSTOM
    val clientId: String,
    val attendeeId: String,
    val partyName: String,
    val nationalId: String,
    val phone: String,
    val attendeeCount: Int,
    val amountText: String,
    val vatApplicable: Boolean,
    val isLockedFinalized: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseFeeSplitDialog(
    workspace: Workspace,
    course: TrainingCourse,
    clients: List<Client>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onApplySplit: (
        allocations: List<CourseFeeSplitAllocation>,
        linePrefix: String,
        pfUntil: String,
        dueDate: String,
        terms: String,
        note: String
    ) -> Unit
) {
    val existingInvoices = remember(course) { course.allInvoices() }
    val initialTotal = remember(course) {
        course.totalInvoicesNet().takeIf { it > 0.0 }
            ?: course.freelanceTotalTuition().takeIf { it > 0.0 }
            ?: course.totalTuition().takeIf { it > 0.0 }
            ?: 10_000_000.0
    }
    var totalTargetText by remember(course.id) { mutableStateOf(initialTotal.toLong().toString()) }
    var splitMode by remember { mutableStateOf(CourseFeeSplitMode.EQUAL) }
    var linePrefix by remember(course.id) { mutableStateOf("سهم برگزاری دوره آموزشی ${course.title}") }
    var pfUntil by remember(course.id) { mutableStateOf(ShamsiCalendar.addDaysShamsi(defaultDate, 15)) }
    var dueDate by remember(course.id) { mutableStateOf("") }
    var terms by remember(course.id) { mutableStateOf("") }
    var note by remember(course.id) { mutableStateOf("") }

    var rows by remember(course.id, existingInvoices) {
        mutableStateOf(
            buildInitialSplitRows(
                course = course,
                clients = clients,
                existingInvoices = existingInvoices,
                initialTotal = initialTotal
            )
        )
    }

    var expAddClient by remember { mutableStateOf(false) }
    var expAddAttendee by remember { mutableStateOf(false) }
    var customPartyName by remember { mutableStateOf("") }

    fun recalculateRows(mode: CourseFeeSplitMode, totalAmt: Double, currentRows: List<SplitRowDraft>): List<SplitRowDraft> {
        val finalizedSum = currentRows.filter { it.isLockedFinalized }.sumOf { ShamsiCalendar.parseAmount(it.amountText) }
        val distributable = (totalAmt - finalizedSum).coerceAtLeast(0.0)
        val editable = currentRows.filterNot { it.isLockedFinalized }
        if (editable.isEmpty() || mode == CourseFeeSplitMode.CUSTOM) return currentRows

        val weights = when (mode) {
            CourseFeeSplitMode.EQUAL -> List(editable.size) { 1.0 }
            CourseFeeSplitMode.PROPORTIONAL -> editable.map { it.attendeeCount.coerceAtLeast(1).toDouble() }
            CourseFeeSplitMode.CUSTOM -> List(editable.size) { 1.0 }
        }
        val shares = distributeAmountExact(distributable, weights)
        var editIdx = 0
        return currentRows.map { row ->
            if (row.isLockedFinalized) row
            else row.copy(amountText = shares[editIdx++].toLong().toString())
        }
    }

    val targetTotal = ShamsiCalendar.parseAmount(totalTargetText)
    val allocatedTotal = rows.sumOf { ShamsiCalendar.parseAmount(it.amountText) }
    val remaining = targetTotal - allocatedTotal

    FullScreenModalDialog(onDismissRequest = onDismiss) { safeInsets ->
        Scaffold(
            contentWindowInsets = safeInsets,
            topBar = {
                TopAppBar(
                    windowInsets = safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    title = {
                        Column {
                            Text(
                                "تقسیم مبلغ دوره بین کارفرمایان و فراگیران",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${course.courseCode} • ${course.title}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بستن") }
                    }
                )
            },
            bottomBar = {
                val editableValid = rows.filter { !it.isLockedFinalized && ShamsiCalendar.parseAmount(it.amountText) > 0.0 }
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    ) {
                        HorizontalDivider()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(
                                enabled = editableValid.isNotEmpty(),
                                onClick = {
                                    val allocs = editableValid.map { r ->
                                        CourseFeeSplitAllocation(
                                            partyType = r.partyType,
                                            clientId = r.clientId,
                                            attendeeId = r.attendeeId,
                                            partyName = r.partyName,
                                            nationalId = r.nationalId,
                                            phone = r.phone,
                                            attendeeCount = r.attendeeCount,
                                            amount = ShamsiCalendar.parseAmount(r.amountText),
                                            vatApplicable = r.vatApplicable
                                        )
                                    }
                                    onApplySplit(allocs, linePrefix, pfUntil, dueDate, terms, note)
                                },
                                modifier = Modifier
                                    .widthIn(max = 620.dp)
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("apply_course_fee_split_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(ShamsiCalendar.toPersianDigits("ثبت و صدور ${editableValid.size} پیش‌فاکتور جداگانه"))
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                Card(shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalTargetText,
                            onValueChange = {
                                val clean = ShamsiCalendar.stripNumericSeparators(it)
                                totalTargetText = clean
                                if (splitMode != CourseFeeSplitMode.CUSTOM) {
                                    rows = recalculateRows(splitMode, ShamsiCalendar.parseAmount(clean), rows)
                                }
                            },
                            label = { Text("مبلغ کل دوره برای تقسیم (ریال — خالص قبل از مالیات)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = ThousandSeparatorVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("split_total_amount_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val freelanceSum = course.freelanceTotalTuition()
                            if (freelanceSum > 0.0) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        totalTargetText = freelanceSum.toLong().toString()
                                        if (splitMode != CourseFeeSplitMode.CUSTOM) {
                                            rows = recalculateRows(splitMode, freelanceSum, rows)
                                        }
                                    },
                                    label = { Text("جمع شهریه آزاد (${ShamsiCalendar.formatRial(freelanceSum)})") }
                                )
                            }
                            listOf(10_000_000L to "۱۰ میلیون", 50_000_000L to "۵۰ میلیون", 100_000_000L to "۱۰۰ میلیون").forEach { (presetAmt, lbl) ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        totalTargetText = presetAmt.toString()
                                        if (splitMode != CourseFeeSplitMode.CUSTOM) {
                                            rows = recalculateRows(splitMode, presetAmt.toDouble(), rows)
                                        }
                                    },
                                    label = { Text("$lbl ریال") }
                                )
                            }
                        }

                        Text("نحوه تقسیم بین طرف‌حساب‌ها:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CourseFeeSplitMode.entries.forEach { m ->
                                FilterChip(
                                    selected = splitMode == m,
                                    onClick = {
                                        splitMode = m
                                        if (m != CourseFeeSplitMode.CUSTOM) {
                                            rows = recalculateRows(m, ShamsiCalendar.parseAmount(totalTargetText), rows)
                                        }
                                    },
                                    label = { Text(m.labelFa) }
                                )
                            }
                        }
                        if (splitMode != CourseFeeSplitMode.CUSTOM) {
                            OutlinedButton(
                                onClick = { rows = recalculateRows(splitMode, ShamsiCalendar.parseAmount(totalTargetText), rows) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("محاسبه مجدد و توزیع دقیق بین طرف‌حساب‌ها")
                            }
                        }
                    }
                }

                // Add Company / Attendee / Custom Buyer
                Card(shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("افزودن کارفرما یا فراگیر به تقسیم هزینه:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (clients.isNotEmpty()) {
                            ExposedDropdownMenuBox(expanded = expAddClient, onExpandedChange = { expAddClient = it }) {
                                OutlinedTextField(
                                    value = "افزودن شرکت / کارفرما از فهرست...",
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAddClient) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = expAddClient, onDismissRequest = { expAddClient = false }) {
                                    clients.forEach { cl ->
                                        val already = rows.any { it.partyType == "CLIENT" && (it.clientId == cl.id || it.partyName == cl.name) }
                                        DropdownMenuItem(
                                            text = { Text(if (already) "${cl.name} (در فهرست است)" else cl.name) },
                                            onClick = {
                                                if (!already) {
                                                    val attCount = course.attendees.count {
                                                        it.clientId == cl.id || it.clientName.trim().equals(cl.name.trim(), true)
                                                    }.coerceAtLeast(1)
                                                    val nextList = rows + SplitRowDraft(
                                                        partyType = "CLIENT",
                                                        clientId = cl.id,
                                                        attendeeId = "",
                                                        partyName = cl.name,
                                                        nationalId = cl.nid,
                                                        phone = cl.phone,
                                                        attendeeCount = attCount,
                                                        amountText = "0",
                                                        vatApplicable = true
                                                    )
                                                    rows = recalculateRows(splitMode, targetTotal, nextList)
                                                }
                                                expAddClient = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (course.attendees.isNotEmpty()) {
                            val sortedSplitAttendees = remember(course.attendees) {
                                course.attendees.sortedByDescending { it.isFreelance() }
                            }
                            ExposedDropdownMenuBox(expanded = expAddAttendee, onExpandedChange = { expAddAttendee = it }) {
                                OutlinedTextField(
                                    value = "افزودن فراگیر آزاد / مشخص از همین دوره...",
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAddAttendee) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = expAddAttendee, onDismissRequest = { expAddAttendee = false }) {
                                    sortedSplitAttendees.forEach { att ->
                                        val already = rows.any { it.partyType == "ATTENDEE" && it.attendeeId == att.attendeeId }
                                        val roleTag = if (att.isFreelance()) "فراگیر آزاد" else "شرکت: ${att.clientName}"
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    ShamsiCalendar.toPersianDigits(
                                                        "${att.name} ($roleTag)${if (already) " ✓" else ""}"
                                                    )
                                                )
                                            },
                                            onClick = {
                                                if (!already) {
                                                    val nextList = rows + SplitRowDraft(
                                                        partyType = "ATTENDEE",
                                                        clientId = "",
                                                        attendeeId = att.attendeeId,
                                                        partyName = att.name,
                                                        nationalId = att.nationalId,
                                                        phone = att.phone,
                                                        attendeeCount = 1,
                                                        amountText = att.tuitionFee.toLong().coerceAtLeast(0L).toString(),
                                                        vatApplicable = true
                                                    )
                                                    rows = recalculateRows(splitMode, targetTotal, nextList)
                                                }
                                                expAddAttendee = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customPartyName,
                                onValueChange = { customPartyName = it },
                                label = { Text("نام کارفرما / شخص دلخواه") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                enabled = customPartyName.isNotBlank(),
                                onClick = {
                                    val nextList = rows + SplitRowDraft(
                                        partyType = "CUSTOM",
                                        clientId = "",
                                        attendeeId = "",
                                        partyName = customPartyName.trim(),
                                        nationalId = "",
                                        phone = "",
                                        attendeeCount = 1,
                                        amountText = "0",
                                        vatApplicable = true
                                    )
                                    rows = recalculateRows(splitMode, targetTotal, nextList)
                                    customPartyName = ""
                                }
                            ) { Text("افزودن") }
                        }
                    }
                }

                // Party rows
                if (rows.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Business,
                        title = "طرف‌حسابی انتخاب نشده",
                        subtitle = "از کادر بالا شرکت‌ها یا فراگیران دوره را اضافه کنید تا مبلغ کل بین آن‌ها تقسیم شود."
                    )
                } else {
                    rows.forEachIndexed { idx, row ->
                        OutlinedCard(shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            row.partyName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val sub = when {
                                            row.isLockedFinalized -> "فاکتور رسمی قطعی (بدون تغییر)"
                                            row.partyType == "CLIENT" -> ShamsiCalendar.toPersianDigits("شرکت / کارفرما • ${row.attendeeCount} فراگیر")
                                            row.partyType == "ATTENDEE" -> ShamsiCalendar.toPersianDigits("فراگیر • کد ملی: ${row.nationalId.ifBlank { "-" }}")
                                            else -> "طرف حساب سفارشی"
                                        }
                                        Text(
                                            sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (row.isLockedFinalized) PassEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!row.isLockedFinalized) {
                                        IconButton(onClick = {
                                            val next = rows.toMutableList().apply { removeAt(idx) }
                                            rows = recalculateRows(splitMode, targetTotal, next)
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "حذف از تقسیم", tint = FailCrimson)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = row.amountText,
                                        onValueChange = { newVal ->
                                            val clean = ShamsiCalendar.stripNumericSeparators(newVal)
                                            splitMode = CourseFeeSplitMode.CUSTOM
                                            rows = rows.mapIndexed { i, r -> if (i == idx) r.copy(amountText = clean) else r }
                                        },
                                        enabled = !row.isLockedFinalized,
                                        label = { Text("سهم مبلغ خالص (ریال)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        visualTransformation = ThousandSeparatorVisualTransformation(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = row.vatApplicable,
                                            enabled = !row.isLockedFinalized,
                                            onCheckedChange = { chk ->
                                                rows = rows.mapIndexed { i, r -> if (i == idx) r.copy(vatApplicable = chk) else r }
                                            }
                                        )
                                        Text(
                                            ShamsiCalendar.toPersianDigits("مالیات ${workspace.vatPercent.toInt()}٪"),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Balance Validation Card
                Surface(
                    color = when {
                        kotlin.math.abs(remaining) < 1.0 -> PassEmerald.copy(alpha = 0.14f)
                        remaining > 0.0 -> AmberSecondary.copy(alpha = 0.14f)
                        else -> FailCrimson.copy(alpha = 0.14f)
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "مبلغ هدف: ${ShamsiCalendar.formatRial(targetTotal)}   |   جمع تخصیص‌یافته: ${ShamsiCalendar.formatRial(allocatedTotal)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when {
                                kotlin.math.abs(remaining) < 1.0 -> "کل مبلغ دوره به‌صورت دقیق و بدون اختلاف تقسیم شده است ✓"
                                remaining > 0.0 -> "مانده توزیع‌نشده: ${ShamsiCalendar.formatRial(remaining)}"
                                else -> "مجموع سهم‌ها به اندازه ${ShamsiCalendar.formatRial(-remaining)} بیشتر از مبلغ هدف است."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                kotlin.math.abs(remaining) < 1.0 -> PassEmerald
                                remaining > 0.0 -> AmberSecondary
                                else -> FailCrimson
                            }
                        )
                    }
                }

                // Shared Terms & Dates
                OutlinedTextField(
                    value = linePrefix,
                    onValueChange = { linePrefix = it },
                    label = { Text("عنوان شرح ردیف در پیش‌فاکتورها") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField(
                        value = pfUntil,
                        label = "اعتبار پیش‌فاکتور",
                        onDateSelected = { pfUntil = it },
                        modifier = Modifier.weight(1f)
                    )
                    ShamsiDateField(
                        value = dueDate,
                        label = "سررسید پرداخت",
                        onDateSelected = { dueDate = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = terms,
                    onValueChange = { terms = it },
                    label = { Text("شرایط پرداخت (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیحات فاکتور (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
                }
            }
        }
    }
}

private fun buildInitialSplitRows(
    course: TrainingCourse,
    clients: List<Client>,
    existingInvoices: List<CoursePartyInvoice>,
    initialTotal: Double
): List<SplitRowDraft> {
    val result = mutableListOf<SplitRowDraft>()
    val seenKeys = mutableSetOf<String>()

    // 1. Preserve existing invoices (finalized locked, drafts editable)
    existingInvoices.forEach { inv ->
        val key = inv.partyKey()
        if (key !in seenKeys) {
            seenKeys += key
            val count = if (inv.partyType == "CLIENT") {
                course.attendees.count {
                    (inv.clientId.isNotBlank() && it.clientId == inv.clientId) ||
                        it.clientName.trim().equals(inv.partyName.trim(), true)
                }.coerceAtLeast(1)
            } else 1
            result += SplitRowDraft(
                partyType = inv.partyType,
                clientId = inv.clientId,
                attendeeId = inv.attendeeId,
                partyName = inv.partyName,
                nationalId = inv.nationalId,
                phone = inv.phone,
                attendeeCount = count,
                amountText = inv.netAmount.toLong().coerceAtLeast(0L).toString(),
                vatApplicable = inv.vatAmount > 0.0 || inv.lineItems.any { it.vatApplicable },
                isLockedFinalized = inv.invoiceStage >= 1
            )
        }
    }

    // 2. Discover distinct employer companies represented in course attendees
    val companyGroups = course.attendees
        .filter { it.clientId.isNotBlank() || it.clientName.isNotBlank() }
        .groupBy { att ->
            val matchedClient = clients.firstOrNull {
                (att.clientId.isNotBlank() && it.id == att.clientId) ||
                    (att.clientName.isNotBlank() && it.name.trim().equals(att.clientName.trim(), true))
            }
            if (matchedClient != null) "CLIENT:${matchedClient.id}" else "CLIENT_NAME:${att.clientName.trim()}"
        }

    companyGroups.forEach { (key, members) ->
        if (key !in seenKeys) {
            seenKeys += key
            val first = members.first()
            val matchedClient = clients.firstOrNull {
                (first.clientId.isNotBlank() && it.id == first.clientId) ||
                    (first.clientName.isNotBlank() && it.name.trim().equals(first.clientName.trim(), true))
            }
            result += SplitRowDraft(
                partyType = "CLIENT",
                clientId = matchedClient?.id ?: first.clientId,
                attendeeId = "",
                partyName = matchedClient?.name ?: first.clientName.trim(),
                nationalId = matchedClient?.nid.orEmpty(),
                phone = matchedClient?.phone.orEmpty(),
                attendeeCount = members.size,
                amountText = members.sumOf { it.tuitionFee }.toLong().toString(),
                vatApplicable = true
            )
        }
    }

    // 3. Individual attendees with no company assigned
    course.attendees
        .filter { it.clientId.isBlank() && it.clientName.isBlank() }
        .forEach { att ->
            val key = "ATTENDEE:${att.attendeeId}"
            if (key !in seenKeys) {
                seenKeys += key
                result += SplitRowDraft(
                    partyType = "ATTENDEE",
                    clientId = "",
                    attendeeId = att.attendeeId,
                    partyName = att.name,
                    nationalId = att.nationalId,
                    phone = att.phone,
                    attendeeCount = 1,
                    amountText = att.tuitionFee.toLong().toString(),
                    vatApplicable = true
                )
            }
        }

    // If freshly starting with equal split and zeroed rows, distribute initialTotal evenly
    if (existingInvoices.isEmpty() && result.isNotEmpty() && result.all { ShamsiCalendar.parseAmount(it.amountText) <= 0.0 }) {
        val shares = distributeAmountExact(initialTotal, List(result.size) { 1.0 })
        return result.mapIndexed { idx, r -> r.copy(amountText = shares[idx].toLong().toString()) }
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoursePartyInvoiceEditorDialog(
    workspace: Workspace,
    course: TrainingCourse,
    clients: List<Client>,
    existingInvoice: CoursePartyInvoice?,
    defaultDate: String,
    preselectedAttendee: CourseAttendee? = null,
    onDismiss: () -> Unit,
    onSave: (
        partyType: String,
        client: Client?,
        attendeeId: String,
        partyName: String,
        nationalId: String,
        phone: String,
        lineItems: List<LineItem>,
        discount: Double,
        poNumber: String,
        paymentTerms: String,
        pfUntilShamsi: String,
        invoiceDueShamsi: String,
        financialNote: String
    ) -> Unit
) {
    var partyType by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(
            when {
                preselectedAttendee != null -> "ATTENDEE"
                existingInvoice != null -> existingInvoice.partyType
                clients.isNotEmpty() -> "CLIENT"
                course.attendees.isNotEmpty() -> "ATTENDEE"
                else -> "CUSTOM"
            }
        )
    }
    var selectedClient by remember(existingInvoice?.id, preselectedAttendee?.attendeeId, clients) {
        mutableStateOf(
            if (existingInvoice != null) {
                clients.firstOrNull {
                    (existingInvoice.clientId.isNotBlank() && it.id == existingInvoice.clientId) ||
                        it.name.trim().equals(existingInvoice.partyName.trim(), true)
                }
            } else clients.firstOrNull()
        )
    }
    val sortedAttendees = remember(course.attendees) {
        course.attendees.sortedByDescending { it.isFreelance() }
    }
    var selectedAttendee by remember(existingInvoice?.id, preselectedAttendee?.attendeeId, course.attendees) {
        mutableStateOf(
            when {
                preselectedAttendee != null -> preselectedAttendee
                existingInvoice?.attendeeId?.isNotBlank() == true ->
                    course.attendees.firstOrNull { it.attendeeId == existingInvoice.attendeeId }
                else -> sortedAttendees.firstOrNull()
            }
        )
    }

    var buyerName by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(
            existingInvoice?.partyName
                ?: when (partyType) {
                    "CLIENT" -> selectedClient?.name.orEmpty()
                    "ATTENDEE" -> selectedAttendee?.name.orEmpty()
                    else -> "متقاضیان دوره ${course.title}"
                }
        )
    }
    var buyerNationalId by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(
            existingInvoice?.nationalId
                ?: when (partyType) {
                    "CLIENT" -> selectedClient?.nid.orEmpty()
                    "ATTENDEE" -> selectedAttendee?.nationalId.orEmpty()
                    else -> ""
                }
        )
    }
    var buyerPhone by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(
            existingInvoice?.phone
                ?: when (partyType) {
                    "CLIENT" -> selectedClient?.phone.orEmpty()
                    "ATTENDEE" -> selectedAttendee?.phone.orEmpty()
                    else -> ""
                }
        )
    }

    var expClient by remember { mutableStateOf(false) }
    var expAttendee by remember { mutableStateOf(false) }
    var hasEditedItems by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(existingInvoice != null)
    }

    fun defaultItemFor(nextType: String, cl: Client?, att: CourseAttendee?): DraftLineItem {
        val qtyDefault = when (nextType) {
            "ATTENDEE" -> 1
            "CLIENT" -> course.attendees.count {
                cl != null && (it.clientId == cl.id || it.clientName.trim().equals(cl.name.trim(), true))
            }.coerceAtLeast(1)
            else -> 1
        }
        val unitPriceDefault = when (nextType) {
            "ATTENDEE" -> att?.tuitionFee?.takeIf { it > 0.0 } ?: 5_000_000.0
            else -> 5_000_000.0
        }
        val descDefault = when (nextType) {
            "ATTENDEE" -> "شهریه دوره آموزشی ${course.title}" + (att?.name?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "")
            "CLIENT" -> "برگزاری دوره آموزشی ${course.title} (${course.durationHours.toInt()} ساعت)" +
                (cl?.name?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "")
            else -> "برگزاری دوره آموزشی ${course.title} (${course.durationHours.toInt()} ساعت)"
        }
        return DraftLineItem(
            key = DraftLineItem.nextKey(),
            description = descDefault,
            qtyText = qtyDefault.toString(),
            unit = if (nextType == "CUSTOM") "سهم" else "نفر",
            unitPriceText = unitPriceDefault.toLong().toString(),
            vatApplicable = true
        )
    }

    var draftItems by remember(existingInvoice?.id, preselectedAttendee?.attendeeId) {
        mutableStateOf(
            if (existingInvoice != null && existingInvoice.lineItems.isNotEmpty()) {
                existingInvoice.lineItems.map { DraftLineItem.fromLineItem(it) }
            } else {
                listOf(defaultItemFor(partyType, selectedClient, selectedAttendee))
            }
        )
    }

    var discountStr by remember(existingInvoice?.id) { mutableStateOf((existingInvoice?.discount ?: 0.0).toLong().toString()) }
    var poNumber by remember(existingInvoice?.id) { mutableStateOf(existingInvoice?.poNumber.orEmpty()) }
    var pfUntilShamsi by remember(existingInvoice?.id) {
        mutableStateOf(existingInvoice?.pfUntilShamsi?.ifBlank { ShamsiCalendar.addDaysShamsi(defaultDate, 15) } ?: ShamsiCalendar.addDaysShamsi(defaultDate, 15))
    }
    var invoiceDueShamsi by remember(existingInvoice?.id) { mutableStateOf(existingInvoice?.invoiceDueShamsi.orEmpty()) }
    var paymentTerms by remember(existingInvoice?.id) { mutableStateOf(existingInvoice?.paymentTerms.orEmpty()) }
    var financialNote by remember(existingInvoice?.id) { mutableStateOf(existingInvoice?.financialNote.orEmpty()) }

    val presets = remember(course, selectedClient, selectedAttendee, partyType) {
        val list = mutableListOf<QuickLinePreset>()
        if (partyType == "CLIENT" && selectedClient != null) {
            val members = course.attendees.filter {
                it.clientId == selectedClient!!.id || it.clientName.trim().equals(selectedClient!!.name.trim(), true)
            }
            if (members.isNotEmpty()) {
                val avgFee = members.sumOf { it.tuitionFee } / members.size
                list += QuickLinePreset(
                    label = "${selectedClient!!.name} (${members.size} نفر)",
                    lineItem = LineItem(
                        description = "شهریه دوره ${course.title} — معرفی‌شدگان ${selectedClient!!.name}",
                        qty = members.size.toDouble(),
                        unit = "نفر",
                        unitPrice = avgFee.takeIf { it > 0.0 } ?: 5_000_000.0,
                        vatApplicable = true
                    )
                )
            }
        }
        if (partyType == "ATTENDEE" && selectedAttendee != null) {
            list += QuickLinePreset(
                label = "شهریه ${selectedAttendee!!.name}",
                lineItem = LineItem(
                    description = "شهریه دوره آموزشی ${course.title} — ${selectedAttendee!!.name}",
                    qty = 1.0,
                    unit = "نفر",
                    unitPrice = selectedAttendee!!.tuitionFee.takeIf { it > 0.0 } ?: 5_000_000.0,
                    vatApplicable = true
                )
            )
        }
        if (course.freelanceTotalTuition() > 0.0) {
            val freeList = course.attendees.filter { it.isFreelance() }
            val avgFee = (course.freelanceTotalTuition() / freeList.size.coerceAtLeast(1)).coerceAtLeast(0.0)
            list += QuickLinePreset(
                label = "کل فراگیران آزاد (${freeList.size} نفر)",
                lineItem = LineItem(
                    description = "شهریه فراگیران آزاد دوره ${course.title}",
                    qty = freeList.size.toDouble(),
                    unit = "نفر",
                    unitPrice = avgFee,
                    vatApplicable = true
                )
            )
        }
        list += QuickLinePreset(
            label = "سهم قراردادی (۱ سهم)",
            lineItem = LineItem(
                description = "سهم قرارداد برگزاری دوره ${course.title}",
                qty = 1.0,
                unit = "سهم",
                unitPrice = 10_000_000.0,
                vatApplicable = true
            )
        )
        list
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existingInvoice == null) "صدور پیش‌فاکتور جدید — ${course.courseCode}"
                else "ویرایش پیش‌فاکتور ${existingInvoice.invoiceNo}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("نوع خریدار / طرف حساب:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = partyType == "CLIENT",
                        onClick = {
                            partyType = "CLIENT"
                            selectedClient?.let { cl ->
                                buyerName = cl.name
                                buyerNationalId = cl.nid
                                buyerPhone = cl.phone
                            }
                            if (!hasEditedItems) {
                                draftItems = listOf(defaultItemFor("CLIENT", selectedClient, selectedAttendee))
                            }
                        },
                        label = { Text("شرکت / کارفرما") }
                    )
                    FilterChip(
                        selected = partyType == "ATTENDEE",
                        onClick = {
                            partyType = "ATTENDEE"
                            selectedAttendee?.let { att ->
                                buyerName = att.name
                                buyerNationalId = att.nationalId
                                buyerPhone = att.phone
                            }
                            if (!hasEditedItems) {
                                draftItems = listOf(defaultItemFor("ATTENDEE", selectedClient, selectedAttendee))
                            }
                        },
                        label = { Text("فراگیر آزاد") }
                    )
                    FilterChip(
                        selected = partyType == "CUSTOM",
                        onClick = {
                            partyType = "CUSTOM"
                            if (!hasEditedItems) {
                                draftItems = listOf(defaultItemFor("CUSTOM", selectedClient, selectedAttendee))
                            }
                        },
                        label = { Text("طرف حساب دلخواه") }
                    )
                }

                if (partyType == "CLIENT") {
                    if (clients.isNotEmpty()) {
                        ExposedDropdownMenuBox(expanded = expClient, onExpandedChange = { expClient = it }) {
                            OutlinedTextField(
                                value = selectedClient?.name ?: "انتخاب کارفرما / شرکت",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("انتخاب شرکت") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expClient) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = expClient, onDismissRequest = { expClient = false }) {
                                clients.forEach { cl ->
                                    DropdownMenuItem(
                                        text = { Text(cl.name) },
                                        onClick = {
                                            selectedClient = cl
                                            buyerName = cl.name
                                            buyerNationalId = cl.nid
                                            buyerPhone = cl.phone
                                            if (!hasEditedItems) {
                                                draftItems = listOf(defaultItemFor("CLIENT", cl, selectedAttendee))
                                            }
                                            expClient = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "هنوز شرکتی ثبت نشده است؛ می‌توانید نام شرکت را پایین‌تر به‌صورت دستی وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (partyType == "ATTENDEE" && sortedAttendees.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expAttendee, onExpandedChange = { expAttendee = it }) {
                        OutlinedTextField(
                            value = selectedAttendee?.name ?: "انتخاب فراگیر",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("انتخاب فراگیر") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAttendee) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expAttendee, onDismissRequest = { expAttendee = false }) {
                            sortedAttendees.forEach { att ->
                                val tag = if (att.isFreelance()) "فراگیر آزاد" else "شرکت: ${att.clientName}"
                                DropdownMenuItem(
                                    text = { Text("${att.name} ($tag)") },
                                    onClick = {
                                        selectedAttendee = att
                                        buyerName = att.name
                                        buyerNationalId = att.nationalId
                                        buyerPhone = att.phone
                                        if (!hasEditedItems) {
                                            draftItems = listOf(defaultItemFor("ATTENDEE", selectedClient, att))
                                        }
                                        expAttendee = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text("نام خریدار درج‌شده روی فاکتور") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyerNationalId,
                        onValueChange = { buyerNationalId = it },
                        label = { Text("کد / شناسه ملی") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyerPhone,
                        onValueChange = { buyerPhone = it },
                        label = { Text("شماره تماس") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }

                InvoiceLineItemsEditor(
                    draftItems = draftItems,
                    onItemsChange = {
                        hasEditedItems = true
                        draftItems = it
                    },
                    discountText = discountStr,
                    onDiscountChange = { discountStr = it },
                    vatPercent = workspace.vatPercent,
                    poNumber = poNumber,
                    onPoNumberChange = { poNumber = it },
                    pfUntilShamsi = pfUntilShamsi,
                    onPfUntilChange = { pfUntilShamsi = it },
                    invoiceDueShamsi = invoiceDueShamsi,
                    onInvoiceDueChange = { invoiceDueShamsi = it },
                    paymentTerms = paymentTerms,
                    onPaymentTermsChange = { paymentTerms = it },
                    financialNote = financialNote,
                    onFinancialNoteChange = { financialNote = it },
                    presets = presets
                )
            }
        },
        confirmButton = {
            Button(
                enabled = draftItems.isNotEmpty() && buyerName.isNotBlank(),
                onClick = {
                    onSave(
                        partyType,
                        if (partyType == "CLIENT") selectedClient else null,
                        if (partyType == "ATTENDEE") selectedAttendee?.attendeeId.orEmpty() else "",
                        buyerName,
                        buyerNationalId,
                        buyerPhone,
                        draftItems.map { it.toLineItem() },
                        ShamsiCalendar.parseAmount(discountStr).coerceAtLeast(0.0),
                        poNumber,
                        paymentTerms,
                        pfUntilShamsi,
                        invoiceDueShamsi,
                        financialNote
                    )
                }
            ) { Text("ذخیره پیش‌فاکتور") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoursePartyPaymentDialog(
    invoice: CoursePartyInvoice,
    onDismiss: () -> Unit,
    onSave: (amount: Double, method: String, refNo: String, autoMarkPaid: Boolean) -> Unit
) {
    val balance = invoice.balanceDue()
    var amountStr by remember(invoice.id, balance) { mutableStateOf(balance.toLong().coerceAtLeast(0L).toString()) }
    var method by remember { mutableStateOf("واریز به حساب بانکی") }
    var refNo by remember { mutableStateOf("") }
    var autoMarkPaid by remember { mutableStateOf(true) }
    val methods = listOf("واریز به حساب بانکی", "چک", "کارتخوان", "نقدی")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("دریافت وجه — ${invoice.partyName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    ShamsiCalendar.toPersianDigits("فاکتور ${invoice.invoiceNo} • مانده قابل دریافت: ${ShamsiCalendar.formatRial(balance)}"),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = ShamsiCalendar.stripNumericSeparators(it) },
                    label = { Text("مبلغ دریافتی (ریال)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    methods.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text("شماره پیگیری / چک") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (invoice.partyType == "CLIENT" || invoice.partyType == "ATTENDEE") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoMarkPaid, onCheckedChange = { autoMarkPaid = it })
                        Text(
                            "در صورت تسویه کامل، وضعیت شهریه فراگیران مرتبط نیز «تسویه ✓» شود",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = ShamsiCalendar.parseAmount(amountStr) > 0,
                onClick = { onSave(ShamsiCalendar.parseAmount(amountStr), method, refNo, autoMarkPaid) }
            ) { Text("ثبت دریافت و سند") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

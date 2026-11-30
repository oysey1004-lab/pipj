package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountingRepository
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.NcStatus
import com.example.model.NonConformity
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.ui.components.CertificateVerifyDialog
import com.example.ui.components.KpiCard
import com.example.ui.components.QrScannerDialog
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.ui.theme.SteelTertiary
import com.example.util.ShamsiCalendar
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    db: FirebaseFirestore,
    workspace: Workspace,
    userRole: UserRole,
    userRolesLabel: String = userRole.labelFa,
    isFinanceUser: Boolean,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    nonConformities: List<NonConformity>,
    equipment: List<EquipmentItem>,
    journals: List<JournalEntry>,
    cheques: List<ChequeItem>,
    onNavigateCases: () -> Unit,
    onNavigateCourses: () -> Unit
) {
    val today = remember { ShamsiCalendar.todayShamsi() }
    val summary = remember(journals) { AccountingRepository.computeFinancialSummary(journals) }

    val activeCasesCount = cases.count { it.stage < 4 }
    val openNcCount = nonConformities.count { it.statusEnum() == NcStatus.OPEN }
    val overdueNc = nonConformities.filter { it.statusEnum() == NcStatus.OPEN && it.dueDateShamsi < today }
    val expiringCalibrations = equipment.filter {
        it.kindEnum() == EquipmentKind.LAB_INSTRUMENT &&
            it.calibrationExpiryShamsi.isNotBlank() &&
            ShamsiCalendar.daysBetweenShamsi(today, it.calibrationExpiryShamsi) <= 30
    }
    val dueCheques = cheques.filter {
        it.statusEnum() == ChequeStatus.PENDING &&
            ShamsiCalendar.daysBetweenShamsi(today, it.dueDateShamsi) <= 7
    }
    val expiringCerts = cases.filter {
        it.stage == 4 && !it.renewed && it.validUntilShamsi.isNotBlank() &&
            ShamsiCalendar.daysBetweenShamsi(today, it.validUntilShamsi) <= 30
    }

    var showQrScanner by remember { mutableStateOf(false) }
    var scannedLookupResult by remember { mutableStateOf<String?>(null) }
    var onlineVerifyCode by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                                    SteelTertiary
                                )
                            ),
                            shape = MaterialTheme.shapes.large
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    workspace.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    ShamsiCalendar.toPersianDigits("امروز $today  •  نقش: $userRolesLabel"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            FilledTonalButton(
                                onClick = { showQrScanner = true },
                                modifier = Modifier.testTag("dashboard_qr_scan_button")
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "اسکن QR")
                                Spacer(Modifier.width(6.dp))
                                Text("اسکن QR")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = onNavigateCases,
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("پرونده‌های فعال: $activeCasesCount"),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = onNavigateCourses,
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("دوره‌های آموزشی: ${courses.size}"),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = { onlineVerifyCode = "" },
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("استعلام اصالت گواهی", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // KPIs Row 1
        item {
            if (isFinanceUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "درآمد کل (بدون مالیات)",
                        value = ShamsiCalendar.formatRial(summary.totalRevenue),
                        subtitle = "سود خالص: ${ShamsiCalendar.formatRial(summary.netProfit)}",
                        icon = Icons.Default.TrendingUp,
                        accentColor = PassEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "موجودی بانک و صندوق",
                        value = ShamsiCalendar.formatRial(summary.bankBalance),
                        subtitle = "چک در جریان: ${ShamsiCalendar.formatRial(summary.receivablesCheques)}",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "پرونده‌های فعال",
                        value = "$activeCasesCount پرونده",
                        subtitle = "صادرشده: ${cases.count { it.stage == 4 }}",
                        icon = Icons.Default.Assignment,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "عدم انطباق‌های باز (NC)",
                        value = "$openNcCount مورد",
                        subtitle = "سررسید گذشته: ${overdueNc.size}",
                        icon = Icons.Default.ReportProblem,
                        accentColor = if (openNcCount > 0) AmberSecondary else PassEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // KPIs Row 2
        if (isFinanceUser) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "مطالبات از کارفرمایان",
                        value = ShamsiCalendar.formatRial(summary.receivables),
                        subtitle = "بدهی کارشناسان: ${ShamsiCalendar.formatRial(summary.staffPayable)}",
                        icon = Icons.Default.ReceiptLong,
                        accentColor = AmberSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "عدم انطباق و دوره‌ها",
                        value = "$openNcCount NC باز",
                        subtitle = "${courses.size} دوره آموزشی فعال",
                        icon = Icons.Default.School,
                        accentColor = SteelTertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Cost Center Revenue vs Expense Chart (Canvas)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "عملکرد مراکز هزینه (بازرسی در برابر آموزش)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        CostCenterBarChart(
                            inspRev = summary.inspectionRevenue,
                            inspExp = summary.inspectionExpenses,
                            trainRev = summary.trainingRevenue,
                            trainExp = summary.trainingExpenses
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "درآمد بازرسی: ${ShamsiCalendar.formatRial(summary.inspectionRevenue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "درآمد آموزش: ${ShamsiCalendar.formatRial(summary.trainingRevenue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelTertiary
                            )
                        }
                    }
                }
            }
        }

        // Actionable Alerts
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberSecondary)
                        Spacer(Modifier.width(8.dp))
                        Text("هشدارها و پیگیری‌های فوری", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (overdueNc.isEmpty() && expiringCalibrations.isEmpty() && dueCheques.isEmpty() && expiringCerts.isEmpty()) {
                        Text(
                            "همه چک‌ها، کالیبراسیون تجهیزات، عدم انطباق‌ها و گواهینامه‌ها در وضعیت مطلوب هستند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PassEmerald
                        )
                    } else {
                        overdueNc.take(4).forEach { nc ->
                            AlertLine(
                                color = FailCrimson,
                                text = "NC سررسید گذشته (${nc.dueDateShamsi}): ${nc.source} — ${nc.clientName}"
                            )
                        }
                        expiringCalibrations.take(4).forEach { eq ->
                            AlertLine(
                                color = AmberSecondary,
                                text = "کالیبراسیون نزدیک به انقضا (${eq.calibrationExpiryShamsi}): ${eq.name}"
                            )
                        }
                        if (isFinanceUser) {
                            dueCheques.take(4).forEach { ch ->
                                AlertLine(
                                    color = SteelTertiary,
                                    text = "چک ${ch.directionEnum().labelFa} سررسید ${ch.dueDateShamsi}: ${ch.partyName} (${ShamsiCalendar.formatRial(ch.amount)})"
                                )
                            }
                        }
                        expiringCerts.take(4).forEach { c ->
                            AlertLine(
                                color = MaterialTheme.colorScheme.primary,
                                text = "نیاز به تمدید سالانه (${c.validUntilShamsi}): ${c.clientName} — ${c.serviceName}"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onDismiss = { showQrScanner = false },
            onCodeScanned = { code ->
                showQrScanner = false
                if (code.startsWith("PARHAM-CERT|")) {
                    onlineVerifyCode = code
                    return@QrScannerDialog
                }
                val clean = code.removePrefix("PARHAM-ASSET|").removePrefix("PARHAM-CERT|").trim()
                val eqMatch = equipment.firstOrNull {
                    it.qrCode.isNotBlank() && (it.qrCode.equals(clean, ignoreCase = true) || code.contains(it.qrCode))
                }
                val caseMatch = cases.firstOrNull {
                    it.trackingCode.equals(clean, ignoreCase = true) ||
                        it.caseNo.equals(clean, ignoreCase = true) ||
                        code.contains(it.trackingCode.ifBlank { "__NONE__" })
                }
                val courseCertMatch = courses.firstNotNullOfOrNull { crs ->
                    crs.attendees.firstOrNull { it.certNo.isNotBlank() && (it.certNo == clean || code.contains(it.certNo)) }
                        ?.let { crs to it }
                }

                when {
                    eqMatch != null -> {
                        val eqCases = cases.filter { it.equipmentId == eqMatch.id }
                        val hist = if (eqCases.isEmpty()) "سابقه پرونده ثبت نشده"
                        else eqCases.joinToString("\n") { "• ${it.dateShamsi}: ${it.overallResult.ifBlank { "در جریان" }}" }
                        scannedLookupResult = "تجهیز شناسایی شد: ${eqMatch.name}\nکارفرما: ${eqMatch.clientName.ifBlank { "داخلی شرکت" }}\nموقعیت: ${eqMatch.locationTag}\nآخرین وضعیت: ${eqMatch.lastInspectionResult.ifBlank { "-" }}\n\nسوابق بازرسی:\n$hist"
                    }
                    caseMatch != null -> {
                        scannedLookupResult = "گواهینامه بازرسی معتبر است ✓\nشماره پرونده: ${caseMatch.caseNo}\nکد رهگیری: ${caseMatch.trackingCode}\nکارفرما: ${caseMatch.clientName}\nخدمت: ${caseMatch.serviceName}\nنتیجه: ${caseMatch.overallResult}\nتاریخ اعتبار: ${caseMatch.validUntilShamsi}"
                    }
                    courseCertMatch != null -> {
                        scannedLookupResult = "گواهینامه آموزشی معتبر است ✓\nدوره: ${courseCertMatch.first.title}\nفراگیر: ${courseCertMatch.second.name}\nشماره گواهی: ${courseCertMatch.second.certNo}\nتاریخ صدور: ${courseCertMatch.second.issuedDateShamsi}"
                    }
                    else -> {
                        onlineVerifyCode = code
                    }
                }
            }
        )
    }

    scannedLookupResult?.let { lookupText ->
        AlertDialog(
            onDismissRequest = { scannedLookupResult = null },
            title = { Text("نتیجه استعلام QR", fontWeight = FontWeight.Bold) },
            text = { Text(ShamsiCalendar.toPersianDigits(lookupText), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { Button(onClick = { scannedLookupResult = null }) { Text("تأیید") } }
        )
    }

    onlineVerifyCode?.let { verifyCode ->
        CertificateVerifyDialog(
            db = db,
            initialCode = verifyCode,
            localCases = cases,
            localCourses = courses,
            workspaceName = workspace.name,
            onDismiss = { onlineVerifyCode = null }
        )
    }
}

@Composable
private fun AlertLine(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(4.dp))
        )
        Text(
            text = ShamsiCalendar.toPersianDigits(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CostCenterBarChart(
    inspRev: Double,
    inspExp: Double,
    trainRev: Double,
    trainExp: Double
) {
    val maxVal = maxOf(inspRev, inspExp, trainRev, trainExp, 1.0).toFloat()
    val inspColor = MaterialTheme.colorScheme.primary
    val trainColor = SteelTertiary
    val expColor = AmberSecondary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val bars = listOf(
            inspRev.toFloat() to inspColor,
            inspExp.toFloat() to expColor,
            trainRev.toFloat() to trainColor,
            trainExp.toFloat() to expColor.copy(alpha = 0.7f)
        )
        val slotW = size.width / bars.size
        val barW = slotW * 0.48f
        bars.forEachIndexed { idx, (value, color) ->
            val h = ((value / maxVal) * (size.height - 14f)).coerceAtLeast(6f)
            val x = idx * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}

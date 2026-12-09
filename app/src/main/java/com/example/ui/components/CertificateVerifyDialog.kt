package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.OperationsRepository
import com.example.model.InspectionCase
import com.example.model.PublicCertificate
import com.example.model.TrainingCourse
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.PassEmerald
import com.example.util.QrHelper
import com.example.util.ShamsiCalendar
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun CertificateVerifyDialog(
    db: FirebaseFirestore,
    initialCode: String = "",
    localCases: List<InspectionCase> = emptyList(),
    localCourses: List<TrainingCourse> = emptyList(),
    workspaceName: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(db) { OperationsRepository(db) }

    var queryCode by remember { mutableStateOf(QrHelper.extractCertCodeFromScan(initialCode)) }
    var isSearching by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var lookupState by remember { mutableStateOf<VerifyUiState>(VerifyUiState.Idle) }

    fun performSearch(rawInput: String) {
        val cleaned = QrHelper.extractCertCodeFromScan(rawInput).trim()
        if (cleaned.isBlank()) return
        queryCode = cleaned
        isSearching = true
        scope.launch {
            val res = repo.verifyPublicCertificateOnline(cleaned)
            lookupState = when (res) {
                is OperationsRepository.PublicCertificateLookupResult.Found -> {
                    VerifyUiState.Verified(res.certificate, fromOnlineServer = res.fromServer, localOnly = false)
                }
                is OperationsRepository.PublicCertificateLookupResult.NotFound -> {
                    // Fallback search inside currently signed-in workspace records if passed
                    val normTarget = QrHelper.normalizeCertDocId(cleaned)
                    val localCase = localCases.firstOrNull {
                        QrHelper.normalizeCertDocId(it.trackingCode) == normTarget ||
                            QrHelper.normalizeCertDocId(it.caseNo) == normTarget
                    }
                    val localCourseAtt = localCourses.firstNotNullOfOrNull { crs ->
                        crs.attendees.firstOrNull { QrHelper.normalizeCertDocId(it.certNo) == normTarget }?.let { crs to it }
                    }
                    when {
                        localCourseAtt != null -> {
                            val (crs, att) = localCourseAtt
                            val iss = att.issuedDateShamsi.ifBlank { crs.periodShamsi }
                            VerifyUiState.Verified(
                                PublicCertificate(
                                    certCode = att.certNo,
                                    certType = "TRAINING",
                                    workspaceName = workspaceName.ifBlank { "پرهام ایمن پرداز جنوب" },
                                    holderName = att.name,
                                    clientName = att.clientName.ifBlank { "متقاضی آزاد" },
                                    title = crs.title,
                                    issuedDateShamsi = iss,
                                    validUntilShamsi = ShamsiCalendar.addMonthsShamsi(iss, crs.validMonths),
                                    scoreOrResult = "${ShamsiCalendar.formatPlainNumber(att.totalScore())} از ۱۰۰",
                                    durationOrRef = "${ShamsiCalendar.formatPlainNumber(crs.durationHours)} ساعت (${crs.courseCode})"
                                ),
                                fromOnlineServer = false,
                                localOnly = true
                            )
                        }
                        localCase != null -> {
                            VerifyUiState.Verified(
                                PublicCertificate(
                                    certCode = localCase.trackingCode.ifBlank { localCase.caseNo },
                                    certType = "INSPECTION",
                                    workspaceName = workspaceName.ifBlank { "پرهام ایمن پرداز جنوب" },
                                    holderName = localCase.clientName,
                                    clientName = localCase.clientName,
                                    title = localCase.serviceName,
                                    issuedDateShamsi = localCase.issuedDateShamsi.ifBlank { localCase.dateShamsi },
                                    validUntilShamsi = localCase.validUntilShamsi,
                                    scoreOrResult = localCase.overallResult,
                                    durationOrRef = "پرونده ${localCase.caseNo}"
                                ),
                                fromOnlineServer = false,
                                localOnly = true
                            )
                        }
                        else -> VerifyUiState.NotFound(cleaned)
                    }
                }
                is OperationsRepository.PublicCertificateLookupResult.Error -> VerifyUiState.Error(res.message, res.isConnectionError)
            }
            isSearching = false
        }
    }

    LaunchedEffect(initialCode) {
        if (initialCode.isNotBlank()) {
            performSearch(initialCode)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("استعلام آنلاین اصالت گواهینامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "شماره سریال گواهینامه یا کد رهگیری (مثال: PIP-1404-1001) را وارد کنید یا بارکد QR روی مدرک را اسکن نمایید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = queryCode,
                        onValueChange = { queryCode = it },
                        label = { Text("شماره سریال / کد رهگیری") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_cert_input")
                    )
                    IconButton(
                        onClick = { showQrScanner = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "اسکن QR گواهینامه", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Button(
                    onClick = { performSearch(queryCode) },
                    enabled = queryCode.isNotBlank() && !isSearching,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_cert_submit_button")
                ) {
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("در حال استعلام از سرور...")
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استعلام آنلاین اصالت مدرک")
                    }
                }

                when (val state = lookupState) {
                    VerifyUiState.Idle -> Unit
                    is VerifyUiState.Error -> {
                        Surface(
                            color = AmberSecondary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AmberSecondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                if (state.isConnectionError) {
                                    HorizontalDivider(color = AmberSecondary.copy(alpha = 0.35f))
                                    Text(
                                        "به دلیل استفاده از سرور خارجی، درصورتیکه خطا در ارتباط با سامانه ایجاد شد، از VPN مناسب استفاده بفرمایید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    is VerifyUiState.NotFound -> {
                        Surface(
                            color = FailCrimson.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Cancel, contentDescription = null, tint = FailCrimson)
                                    Spacer(Modifier.width(8.dp))
                                    Text("گواهینامه یافت نشد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FailCrimson)
                                }
                                Text(
                                    "مدرکی با سریال «${ShamsiCalendar.toPersianDigits(state.code)}» در سامانه ثبت نشده است یا هنوز توسط صادرکننده همگام‌سازی آنلاین نشده است.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    is VerifyUiState.Verified -> {
                        val cert = state.certificate
                        val statusColor = if (cert.revoked) FailCrimson else PassEmerald
                        Surface(
                            color = statusColor.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (cert.revoked) Icons.Default.Cancel else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = statusColor
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (cert.revoked) "هشدار: گواهینامه ابطال شده است" else "گواهینامه معتبر و تأیید شده",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                                if (state.localOnly) {
                                    Text(
                                        "یافت‌شده در پرونده‌های محلی شرکت (برای استعلام عمومی از تنظیمات شرکت همگام‌سازی کنید).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberSecondary
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(14.dp), tint = statusColor)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (state.fromOnlineServer) "استعلام زنده از سرور مرکزی" else "نمایش از حافظه موقت سرور",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                VerifyRow("نوع مدرک", if (cert.certType == "TRAINING") "گواهینامه دوره آموزشی" else "گواهینامه بازرسی فنی ایمنی")
                                VerifyRow("شماره سریال", cert.certCode)
                                VerifyRow(if (cert.certType == "TRAINING") "نام فراگیر" else "کارفرما / بهره‌بردار", cert.holderName)
                                if (cert.clientName.isNotBlank() && cert.clientName != cert.holderName) {
                                    VerifyRow("شرکت / سازمان", cert.clientName)
                                }
                                VerifyRow("عنوان دوره / خدمت", cert.title)
                                VerifyRow("نتیجه / امتیاز", cert.scoreOrResult.ifBlank { "-" })
                                if (cert.durationOrRef.isNotBlank()) VerifyRow("مرجع / مدت", cert.durationOrRef)
                                VerifyRow("تاریخ صدور", cert.issuedDateShamsi.ifBlank { "-" })
                                VerifyRow("اعتبار تا", cert.validUntilShamsi.ifBlank { "-" })
                                VerifyRow("صادرکننده", cert.workspaceName)

                                OutlinedButton(
                                    onClick = {
                                        val shareText = buildString {
                                            appendLine("استعلام آنلاین اصالت مدرک — ${cert.workspaceName}")
                                            appendLine("وضعیت: ${if (cert.revoked) "ابطال‌شده" else "معتبر و تأیید شده"}")
                                            appendLine("شماره سریال: ${cert.certCode}")
                                            appendLine("دارنده: ${cert.holderName}")
                                            appendLine("عنوان: ${cert.title}")
                                            appendLine("نتیجه: ${cert.scoreOrResult}")
                                            appendLine("تاریخ صدور: ${cert.issuedDateShamsi} | اعتبار تا: ${cert.validUntilShamsi}")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری نتیجه استعلام"))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("اشتراک‌گذاری گزارش استعلام")
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("بستن") }
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onDismiss = { showQrScanner = false },
            onCodeScanned = { raw ->
                showQrScanner = false
                performSearch(raw)
            }
        )
    }
}

@Composable
private fun VerifyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$label:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            ShamsiCalendar.toPersianDigits(value),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

private sealed class VerifyUiState {
    data object Idle : VerifyUiState()
    data class Verified(val certificate: PublicCertificate, val fromOnlineServer: Boolean, val localOnly: Boolean) : VerifyUiState()
    data class NotFound(val code: String) : VerifyUiState()
    data class Error(val message: String, val isConnectionError: Boolean = true) : VerifyUiState()
}

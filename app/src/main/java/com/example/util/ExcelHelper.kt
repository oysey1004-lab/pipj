package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.DefaultTemplates
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CourseAttendee
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.OfficeLetter
import com.example.model.PayrollRun
import com.example.model.ProgressStatement
import com.example.model.TrainingCourse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SheetData(
    val name: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

object ExcelHelper {

    private val archiveIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun exportAttendeeSampleXlsx(
        context: Context,
        courseTitle: String = "",
        targetCompanyName: String = "",
        workspaceName: String = ""
    ) {
        val cleanCompany = targetCompanyName.trim()
        val sampleSheet = if (cleanCompany.isNotBlank()) {
            SheetData(
                name = "نمونه_فراگیران_شرکت",
                headers = listOf(
                    "نام و نام خانوادگی",
                    "کد ملی",
                    "شماره موبایل"
                ),
                rows = listOf(
                    listOf("علی رضایی", "1810023456", "09161234567"),
                    listOf("مریم محمدی", "1810098765", "09169876543"),
                    listOf("حسین کریمی", "1820045678", "09123456789")
                )
            )
        } else {
            SheetData(
                name = "نمونه_فراگیران",
                headers = listOf(
                    "نام و نام خانوادگی",
                    "کد ملی",
                    "شرکت / کارفرما",
                    "شماره موبایل"
                ),
                rows = listOf(
                    listOf("علی رضایی", "1810023456", "پتروشیمی بندر امام", "09161234567"),
                    listOf("مریم محمدی", "1810098765", "پالایشگاه آبادان", "09169876543"),
                    listOf("حسین کریمی", "1820045678", "شرکت نفت و گاز جنوب", "09123456789")
                )
            )
        }
        val guideRows = if (cleanCompany.isNotBlank()) {
            listOf(
                listOf("A", "نام و نام خانوادگی", "الزامی", "نام کامل فراگیر معرفی‌شده از «$cleanCompany» (ردیف اول سرستون است)"),
                listOf("B", "کد ملی", "توصیه‌شده", "۱۰ رقم بدون خط تیره (جهت صدور گواهینامه و ورود به آزمون)"),
                listOf("C", "شماره موبایل", "توصیه‌شده", "شماره موبایل با 09 جهت ارسال لینک آزمون و پیامک"),
                listOf("-", "شهریه فردی", "نیاز ندارد", "نفرات شرکت «$cleanCompany» به‌طور خودکار با فاکتور این شرکت تسویه می‌شوند.")
            )
        } else {
            listOf(
                listOf("A", "نام و نام خانوادگی", "الزامی", "نام کامل فراگیر (ردیف اول به‌عنوان سرستون خودکار رد می‌شود)"),
                listOf("B", "کد ملی", "توصیه‌شده", "۱۰ رقم بدون خط تیره (روی گواهینامه و ورود آزمون استفاده می‌شود)"),
                listOf("C", "شرکت / کارفرما", "توصیه‌شده", "نام شرکت معرفی‌کننده؛ تسویه این نفرات از طریق فاکتور شرکت انجام می‌شود"),
                listOf("D", "شماره موبایل", "توصیه‌شده", "شماره موبایل با 09 (مثلاً 09123456789)"),
                listOf("-", "فراگیر آزاد", "ثبت تکی", "نفرات آزاد نیازی به فایل اکسل ندارند و با دکمه «افزودن فراگیر» همراه با شهریه ثبت می‌شوند.")
            )
        }
        val guideSheet = SheetData(
            name = "راهنمای_تکمیل",
            headers = listOf("ستون", "عنوان فارسی", "الزام", "توضیحات تکمیل"),
            rows = guideRows
        )
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeComp = cleanCompany.replace(Regex("[^\\w\\u0600-\\u06FF]+"), "_").trim('_').take(18)
        val safeCourse = courseTitle.replace(Regex("[^\\w\\u0600-\\u06FF]+"), "_").trim('_').take(20)
        val suffix = listOf(safeComp, safeCourse).filter { it.isNotBlank() }.joinToString("_")
        val fileName = if (suffix.isNotBlank()) "nemoneh_$suffix.xlsx" else "nemoneh_faragiran.xlsx"
        val organizedName = if (suffix.isNotBlank()) "نمونه_اکسل_فراگیران_$suffix.xlsx" else "نمونه_اکسل_فراگیران.xlsx"
        val file = File(dir, fileName)
        writeXlsxFile(file, listOf(sampleSheet, guideSheet))
        saveXlsxToArchiveAndShare(
            context = context,
            workspaceName = workspaceName,
            relativeDirSegments = listOf(FullArchiveExporter.DIR_REPORTS_DATA, "فایل‌های_نمونه_اکسل"),
            organizedFileName = organizedName,
            file = file,
            chooserTitle = "دریافت / اشتراک‌گذاری فایل نمونه اکسل فراگیران"
        )
    }

    fun exportCustomSheetsXlsx(
        context: Context,
        workspaceName: String,
        sheets: List<SheetData>,
        fileName: String,
        organizedFileName: String,
        chooserTitle: String,
        relativeDirSegments: List<String> = listOf(FullArchiveExporter.DIR_REPORTS_DATA, "گزارش‌های_مالیاتی_و_بیمه")
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        writeXlsxFile(file, sheets)
        saveXlsxToArchiveAndShare(
            context = context,
            workspaceName = workspaceName,
            relativeDirSegments = relativeDirSegments,
            organizedFileName = organizedFileName,
            file = file,
            chooserTitle = chooserTitle
        )
        return file
    }

    private fun saveXlsxToArchiveAndShare(
        context: Context,
        workspaceName: String,
        relativeDirSegments: List<String>,
        organizedFileName: String,
        file: File,
        chooserTitle: String
    ) {
        val appCtx = context.applicationContext
        val bytesSnapshot = runCatching { file.readBytes() }.getOrNull()
        archiveIoScope.launch {
            val savedRes = if (bytesSnapshot != null && bytesSnapshot.isNotEmpty()) {
                FullArchiveExporter.saveLiveDocumentBytes(
                    context = appCtx,
                    workspaceName = workspaceName,
                    relativeDirSegments = relativeDirSegments,
                    fileName = organizedFileName,
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    bytes = bytesSnapshot
                )
            } else {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = appCtx,
                    workspaceName = workspaceName,
                    relativeDirSegments = relativeDirSegments,
                    fileName = organizedFileName,
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    sourceFile = file
                )
            }
            withContext(Dispatchers.Main) {
                savedRes.onSuccess { dest ->
                    Toast.makeText(
                        appCtx,
                        "فایل اکسل در پوشه $dest ذخیره شد.",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        appCtx,
                        "خطا در ذخیره خودکار اکسل: ${err.message ?: "بررسی دسترسی پوشه"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: Exception) {
            Toast.makeText(context, "خطا در اشتراک‌گذاری فایل اکسل", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportFinancialAndCasesWorkbook(
        context: Context,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        journals: List<JournalEntry>,
        silentOutputFile: File? = null,
        workspaceName: String = "",
        contracts: List<ContractProject> = emptyList(),
        contractStatementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
        officeLetters: List<OfficeLetter> = emptyList(),
        payrollRuns: List<PayrollRun> = emptyList()
    ): File {
        val caseSheet = SheetData(
            name = "پرونده‌ها",
            headers = listOf("شماره پرونده", "کارفرما", "خدمت", "مرکز هزینه", "تاریخ", "مبلغ خالص", "مالیات", "جمع کل", "دریافتی", "مانده", "نتیجه"),
            rows = cases.map { c ->
                listOf(
                    c.caseNo, c.clientName, c.serviceName, c.costCenterEnum().labelFa, c.dateShamsi,
                    c.netAmount.toLong().toString(), c.vatAmount.toLong().toString(),
                    c.totalAmount().toLong().toString(), c.paidAmount.toLong().toString(),
                    c.balanceDue().toLong().toString(), c.overallResult
                )
            }
        )

        val courseRows = mutableListOf<List<String>>()
        for (crs in courses) {
            for (att in crs.attendees) {
                val settled = crs.isAttendeeSettled(att)
                val tuitionLabel = if (att.isCompanySponsored()) "با فاکتور شرکت" else att.tuitionFee.toLong().toString()
                val statusLabel = when {
                    att.isCompanySponsored() && settled -> "تسویه (شرکت)"
                    att.isCompanySponsored() -> "منتظر فاکتور شرکت"
                    settled -> "تسویه"
                    else -> "بدهکار"
                }
                courseRows += listOf(
                    crs.courseCode, crs.title, att.name, att.nationalId, att.clientName.ifBlank { "آزاد" }, att.phone,
                    tuitionLabel, statusLabel,
                    att.theoryScore.toString(), att.practicalScore.toString(), att.certNo
                )
            }
        }
        val courseSheet = SheetData(
            name = "فراگیران_آموزش",
            headers = listOf("کد دوره", "عنوان دوره", "نام فراگیر", "کد ملی", "شرکت / نوع", "شماره موبایل", "شهریه", "وضعیت مالی", "نظری", "عملی", "شماره گواهینامه"),
            rows = courseRows
        )

        val jrRows = mutableListOf<List<String>>()
        for (j in journals.filter { !it.voided }) {
            for (l in j.lines) {
                jrRows += listOf(
                    j.entryNo.toString(), j.dateShamsi, j.costCenterEnum().labelFa,
                    l.accountCode, DefaultTemplates.accountName(l.accountCode),
                    l.debit.toLong().toString(), l.credit.toLong().toString(), j.memo
                )
            }
        }
        val journalSheet = SheetData(
            name = "دفتر_روزنامه",
            headers = listOf("شماره سند", "تاریخ", "مرکز هزینه", "کد حساب", "نام حساب", "بدهکار", "بستانکار", "شرح"),
            rows = jrRows
        )

        val courseInvoiceRows = courses.flatMap { crs ->
            crs.allInvoices()
                .filter { it.totalAmount() > 0.0 || it.lineItems.isNotEmpty() }
                .map { inv ->
                    val kindLabel = when {
                        inv.invoiceStage >= 1 -> "فاکتور رسمی"
                        else -> "پیش‌فاکتور"
                    }
                    val partyLabel = when (inv.partyType) {
                        "ATTENDEE" -> "${inv.partyName} (فراگیر)"
                        else -> inv.partyName.ifBlank { "فراگیران دوره" }
                    }
                    listOf(
                        inv.invoiceNo.ifBlank { "TRN-${crs.courseCode}" },
                        crs.courseCode,
                        crs.title,
                        partyLabel,
                        kindLabel,
                        inv.poNumber,
                        inv.subTotal.toLong().toString(),
                        inv.discount.toLong().toString(),
                        inv.netAmount.toLong().toString(),
                        inv.vatAmount.toLong().toString(),
                        inv.totalAmount().toLong().toString(),
                        inv.paidAmount.toLong().toString(),
                        inv.balanceDue().toLong().toString()
                    )
                }
        }
        val sheets = mutableListOf(caseSheet, courseSheet, journalSheet)
        if (courseInvoiceRows.isNotEmpty()) {
            sheets += SheetData(
                name = "فاکتورهای_دوره",
                headers = listOf("شماره فاکتور", "کد دوره", "عنوان دوره", "کارفرما / فراگیر", "وضعیت", "شماره قرارداد", "جمع کل", "تخفیف", "خالص", "مالیات", "نهایی", "دریافتی", "مانده"),
                rows = courseInvoiceRows
            )
        }

        if (contracts.isNotEmpty()) {
            val contractById = contracts.associateBy { it.id }
            val stmtRows = contracts.flatMap { c ->
                val list = contractStatementsMap[c.id].orEmpty()
                if (list.isEmpty()) {
                    listOf(
                        listOf(
                            c.contractCode, c.title, c.clientName, c.statusEnum().labelFa, "-",
                            c.effectiveTotalAmount().toLong().toString(), "0", "0", "0", "0", "0"
                        )
                    )
                } else {
                    list.map { st ->
                        listOf(
                            c.contractCode,
                            c.title,
                            c.clientName,
                            st.statusEnum().labelFa,
                            st.statementCode,
                            st.grossWithAdjustment().toLong().toString(),
                            st.vatAmount.toLong().toString(),
                            st.performanceRetention.toLong().toString(),
                            st.insuranceRetention.toLong().toString(),
                            st.netPayable.toLong().toString(),
                            st.paidAmount.toLong().toString()
                        )
                    }
                }
            }
            sheets += SheetData(
                name = "پیمان_و_صورت_وضعیت",
                headers = listOf("کد پیمان", "عنوان پیمان", "کارفرما", "وضعیت", "صورت‌وضعیت", "مبلغ ناخالص/تعدیل", "ارزش افزوده", "حسن انجام کار", "بیمه ماده ۳۸", "خالص", "دریافتی"),
                rows = stmtRows
            )
        }

        if (officeLetters.isNotEmpty()) {
            sheets += SheetData(
                name = "دبیرخانه_نامه‌ها",
                headers = listOf("شماره نامه", "نوع", "تاریخ", "موضوع", "طرف مکاتبه", "اولویت", "وضعیت", "ارجاع به"),
                rows = officeLetters.map { l ->
                    listOf(
                        l.letterNo, l.typeEnum().labelFa, l.dateShamsi, l.subject,
                        l.partyName, l.priorityEnum().labelFa, l.statusEnum().labelFa, l.assignedToName
                    )
                }
            )
        }

        val payrollRows = payrollRuns.flatMap { run ->
            run.slips.map { s ->
                listOf(
                    run.periodLabel,
                    run.statusEnum().labelFa,
                    s.personnelCode,
                    s.staffName,
                    s.workedDays.toString(),
                    s.grossPay.toLong().toString(),
                    s.employeeInsurance.toLong().toString(),
                    s.employerInsurance.toLong().toString(),
                    s.taxDeduction.toLong().toString(),
                    s.advanceDeduction.toLong().toString(),
                    s.netPayable.toLong().toString()
                )
            }
        }
        if (payrollRows.isNotEmpty()) {
            sheets += SheetData(
                name = "حقوق_و_دستمزد",
                headers = listOf("دوره", "وضعیت", "کد پرسنلی", "نام همکار", "کارکرد(روز)", "ناخالص", "بیمه کارمند ۷٪", "بیمه کارفرما ۲۳٪", "مالیات", "مساعده/تنخواه", "خالص پرداختی"),
                rows = payrollRows
            )
        }

        val todaySafe = ShamsiCalendar.todayShamsi().replace("/", "-")
        val fileName = "parham_report_$todaySafe.xlsx"
        val file = if (silentOutputFile != null) {
            silentOutputFile.parentFile?.mkdirs()
            silentOutputFile
        } else {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            File(dir, fileName)
        }
        writeXlsxFile(file, sheets)
        if (silentOutputFile == null) {
            saveXlsxToArchiveAndShare(
                context = context,
                workspaceName = workspaceName,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_REPORTS_DATA),
                organizedFileName = "گزارش_جامع_اکسل_$todaySafe.xlsx",
                file = file,
                chooserTitle = "خروجی اکسل پرهام ایمن پرداز جنوب"
            )
        }
        return file
    }

    private fun isZipXlsxUri(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val path = uri.toString().lowercase()
        if (mime.contains("spreadsheet") || path.endsWith(".xlsx")) return true
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val sig = ByteArray(2)
                stream.read(sig) == 2 && sig[0] == 0x50.toByte() && sig[1] == 0x4B.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun importAttendeesFromUri(
        context: Context,
        uri: Uri,
        defaultTuition: Double = 0.0,
        targetClient: Client? = null,
        customCompanyName: String = "",
        clients: List<Client> = emptyList()
    ): List<CourseAttendee> {
        val rawRows: List<List<String>> = if (isZipXlsxUri(context, uri)) {
            readXlsxFirstSheet(context, uri)
        } else {
            readCsvRows(context, uri)
        }
        return parseAttendeeRows(
            rawRows = rawRows,
            defaultTuition = defaultTuition,
            targetClient = targetClient,
            customCompanyName = customCompanyName,
            clients = clients
        )
    }

    fun parseAttendeeRows(
        rawRows: List<List<String>>,
        defaultTuition: Double = 0.0,
        targetClient: Client? = null,
        customCompanyName: String = "",
        clients: List<Client> = emptyList()
    ): List<CourseAttendee> {
        if (rawRows.isEmpty()) return emptyList()

        val forcedCompanyName = targetClient?.name?.trim()?.ifBlank { customCompanyName.trim() }
            ?: customCompanyName.trim()
        val hasTargetCompany = forcedCompanyName.isNotBlank() || targetClient != null

        val firstRow = rawRows.first()
        val hasHeader = firstRow.any { cell ->
            val h = cell.trim().lowercase()
            h.contains("نام") || h.contains("موبایل") || h.contains("همراه") || h.contains("تلفن") ||
                h.contains("ملی") || h.contains("شرکت") || h.contains("کارفرما") || h.contains("شهریه") ||
                h == "name" || h.contains("national") || h.contains("mobile") || h.contains("phone") || h.contains("company")
        }

        // Dynamic column mapping if headers exist
        var nameCol = 0
        var nidCol = 1
        var compCol = 2
        var mobileCol = -1
        var phoneCol = if (hasTargetCompany && !hasHeader && firstRow.size <= 3) 2 else 3
        var tuitionCol = 4

        if (hasHeader) {
            compCol = -1
            phoneCol = -1
            tuitionCol = -1
            firstRow.forEachIndexed { idx, rawHeader ->
                val h = rawHeader.trim().lowercase()
                when {
                    h.contains("نام و") || h == "نام" || h.contains("فراگیر") || h == "name" -> nameCol = idx
                    h.contains("ملی") || h.contains("national") -> nidCol = idx
                    h.contains("شرکت") || h.contains("کارفرما") || h.contains("سازمان") || h.contains("company") -> compCol = idx
                    h.contains("موبایل") || h.contains("همراه") || h.contains("mobile") -> mobileCol = idx
                    h.contains("تلفن") || h.contains("تماس") || h.contains("phone") -> phoneCol = idx
                    h.contains("شهریه") || h.contains("مبلغ") || h.contains("tuition") || h.contains("fee") -> tuitionCol = idx
                }
            }
        }
        val effectiveMobileCol = if (mobileCol >= 0) mobileCol else phoneCol
        val startIndex = if (hasHeader) 1 else 0

        return rawRows.drop(startIndex).mapNotNull { cols ->
            val name = cols.getOrNull(nameCol)?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val nid = ExamMessagingHelper.normalizeNationalId(cols.getOrNull(nidCol)?.trim().orEmpty())

            val rawCompany = if (compCol >= 0) cols.getOrNull(compCol)?.trim().orEmpty() else ""
            val primaryMobile = if (effectiveMobileCol >= 0) {
                ExamMessagingHelper.normalizePhone(cols.getOrNull(effectiveMobileCol).orEmpty())
            } else ""
            val fallbackPhone = if (mobileCol >= 0 && phoneCol >= 0 && phoneCol != mobileCol) {
                ExamMessagingHelper.normalizePhone(cols.getOrNull(phoneCol).orEmpty())
            } else if (!hasHeader && hasTargetCompany && primaryMobile.isBlank()) {
                val c2 = ExamMessagingHelper.normalizePhone(cols.getOrNull(2).orEmpty())
                if (c2.startsWith("09") && c2.length >= 10) c2 else ""
            } else ""
            val phone = primaryMobile.ifBlank { fallbackPhone }

            val resolvedClient: Client?
            val resolvedCompanyName: String
            if (hasTargetCompany) {
                resolvedClient = targetClient ?: clients.firstOrNull {
                    it.name.trim().equals(forcedCompanyName, ignoreCase = true)
                }
                resolvedCompanyName = resolvedClient?.name?.ifBlank { forcedCompanyName } ?: forcedCompanyName
            } else {
                resolvedClient = if (rawCompany.isNotBlank()) {
                    clients.firstOrNull { it.name.trim().equals(rawCompany, ignoreCase = true) }
                } else null
                resolvedCompanyName = resolvedClient?.name?.ifBlank { rawCompany } ?: rawCompany
            }

            // Company attendees do NOT carry individual tuition; they settle with the company's invoice.
            val isCompanyRow = hasTargetCompany || resolvedClient != null || resolvedCompanyName.isNotBlank()
            val resolvedTuition = if (isCompanyRow) {
                0.0
            } else {
                val rawTuition = if (tuitionCol >= 0) {
                    ShamsiCalendar.toLatinDigits(cols.getOrNull(tuitionCol).orEmpty())
                } else ""
                ShamsiCalendar.parseAmount(rawTuition).takeIf { it > 0.0 } ?: defaultTuition
            }

            CourseAttendee(
                attendeeId = UUID.randomUUID().toString().take(8),
                name = name,
                nationalId = nid,
                clientId = resolvedClient?.id.orEmpty(),
                clientName = resolvedCompanyName,
                phone = phone,
                tuitionFee = resolvedTuition
            )
        }
    }

    private fun readCsvRows(context: Context, uri: Uri): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).forEachLine { line ->
                val clean = line.trimStart('\uFEFF').trim()
                if (clean.isNotBlank()) {
                    val delim = if (clean.contains('\t')) '\t' else if (clean.contains(';')) ';' else ','
                    rows += clean.split(delim).map { it.trim().trim('"') }
                }
            }
        }
        return rows
    }

    private fun colIndexFromCellRef(ref: String?): Int? {
        if (ref.isNullOrBlank()) return null
        var col = 0
        var hasLetters = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                hasLetters = true
                col = col * 26 + (ch.uppercaseChar().code - 'A'.code + 1)
            } else break
        }
        return if (hasLetters && col > 0) col - 1 else null
    }

    private fun readXlsxFirstSheet(context: Context, uri: Uri): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "xl/sharedStrings.xml" -> parseSharedStrings(zis.readBytes(), sharedStrings)
                        "xl/worksheets/sheet1.xml" -> sheetBytes = zis.readBytes()
                    }
                    entry = zis.nextEntry
                }
            }
        }
        val bytes = sheetBytes ?: return emptyList()
        val result = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var currentRow = mutableListOf<String>()
        var currentType = ""
        var currentColIdx: Int? = null
        var currentVal = StringBuilder()
        var inCell = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        inCell = true
                        currentType = parser.getAttributeValue(null, "t").orEmpty()
                        currentColIdx = colIndexFromCellRef(parser.getAttributeValue(null, "r"))
                        currentVal = StringBuilder()
                    }
                    "v", "t" -> if (inCell) {
                        currentVal.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "c" -> {
                        val rawVal = currentVal.toString()
                        val resolved = if (currentType == "s") {
                            sharedStrings.getOrNull(rawVal.toIntOrNull() ?: -1).orEmpty()
                        } else {
                            rawVal
                        }
                        val targetIdx = currentColIdx ?: currentRow.size
                        while (currentRow.size <= targetIdx) currentRow.add("")
                        currentRow[targetIdx] = resolved
                        inCell = false
                    }
                    "row" -> if (currentRow.any { it.isNotBlank() }) result.add(currentRow)
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSharedStrings(bytes: ByteArray, out: MutableList<String>) {
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var sb = StringBuilder()
        var inSi = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        sb = StringBuilder()
                    } else if (inSi && parser.name == "t") {
                        sb.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        inSi = false
                        out.add(sb.toString())
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun escXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun colRef(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            n--
            sb.append(('A'.code + (n % 26)).toChar())
            n /= 26
        }
        return sb.reverse().toString()
    }

    private fun writeXlsxFile(outFile: File, sheets: List<SheetData>) {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("") { i ->
                "<Override PartName=\"/xl/worksheets/sheet${i + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            }
            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>$sheetOverrides</Types>"""
            )
            put(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
            )
            val sheetEntries = sheets.mapIndexed { i, s ->
                "<sheet name=\"${escXml(s.name)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>"
            }.joinToString("")
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>$sheetEntries</sheets></workbook>"""
            )
            val relEntries = sheets.indices.joinToString("") { i ->
                "<Relationship Id=\"rId${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet${i + 1}.xml\"/>"
            }
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$relEntries</Relationships>"""
            )

            sheets.forEachIndexed { idx, sheet ->
                val allRows = listOf(sheet.headers) + sheet.rows
                val rowsXml = StringBuilder()
                allRows.forEachIndexed { rIdx, cols ->
                    rowsXml.append("<row r=\"${rIdx + 1}\">")
                    cols.forEachIndexed { cIdx, cellVal ->
                        val ref = "${colRef(cIdx)}${rIdx + 1}"
                        val latinNum = ShamsiCalendar.toLatinDigits(cellVal.trim())
                        val num = latinNum.toDoubleOrNull()?.takeIf { it.isFinite() }
                        val keepAsText = latinNum.startsWith("0") && latinNum != "0" && !latinNum.startsWith("0.")
                        if (num != null && rIdx > 0 && !keepAsText) {
                            rowsXml.append("<c r=\"$ref\"><v>$latinNum</v></c>")
                        } else {
                            rowsXml.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${escXml(cellVal)}</t></is></c>")
                        }
                    }
                    rowsXml.append("</row>")
                }
                put(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews><sheetData>$rowsXml</sheetData></worksheet>"""
                )
            }
        }
    }
}

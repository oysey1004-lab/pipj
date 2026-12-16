package com.example.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.AnnualTaxDossierSummary
import com.example.model.ContractProject
import com.example.model.FiscalYearConfig
import com.example.model.MoadianInvoiceRow
import com.example.model.MultiColumnTrialBalanceRow
import com.example.model.PayrollRun
import com.example.model.Quarterly169Summary
import com.example.model.SalaryTaxMonthlyRow
import com.example.model.SsoMonthlyRow
import com.example.model.StaffMember
import com.example.model.TafziliStatementRow
import com.example.model.Workspace
import com.example.model.buildSalaryTaxMonthlyRows
import com.example.model.buildSsoMonthlyRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.round

object TaxComplianceExporter {

    private val archiveIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun csvCell(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (clean.contains(',') || clean.contains('"') || clean.contains(';') || clean.contains('\t')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun toUtf8BomCsv(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",") { csvCell(it) }).append("\r\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { csvCell(it) }).append("\r\n")
        }
        return sb.toString()
    }

    private fun fmtAmt(v: Double): String = round(v).toLong().toString()

    // ==================== PURE BUILDERS (TESTABLE ON JVM) ====================

    fun moadianHeaders(): List<String> = listOf(
        "نوع صورتحساب",
        "الگوی صورتحساب",
        "موضوع صورتحساب",
        "روش تسویه",
        "شماره فاکتور داخلی",
        "تاریخ صدور (شمسی)",
        "کد رهگیری مالیاتی (TaxID)",
        "شماره مرجع (RefTaxID)",
        "نام خریدار",
        "نوع شخص (حقیقی/حقوقی)",
        "کد / شناسه ملی خریدار",
        "کد اقتصادی خریدار",
        "کد پستی خریدار",
        "شناسه ۱۳ رقمی کالا/خدمت",
        "شرح کالا یا خدمت",
        "تعداد",
        "واحد",
        "مبلغ واحد (ریال)",
        "تخفیف (ریال)",
        "مبلغ پس از تخفیف (ریال)",
        "نرخ مالیات ارزش افزوده (٪)",
        "مبلغ مالیات ارزش افزوده (ریال)",
        "مبلغ کل صورتحساب (ریال)"
    )

    fun moadianRowCells(r: MoadianInvoiceRow): List<String> = listOf(
        r.invoiceType.toString(),
        r.invoicePattern.toString(),
        r.subject.toString(),
        r.settlementMethod.toString(),
        r.invoiceNo,
        r.dateShamsi,
        r.taxId,
        r.refTaxId,
        r.buyerName,
        if (r.buyerPersonType == "NATURAL") "1" else "2",
        r.buyerNationalId,
        r.buyerEconomicCode,
        r.buyerPostalCode,
        r.itemCode,
        r.itemDescription,
        r.qty.toString(),
        r.unit,
        fmtAmt(r.unitPrice),
        fmtAmt(r.discount),
        fmtAmt(r.netAmount),
        fmtAmt(r.vatRate),
        fmtAmt(r.vatAmount),
        fmtAmt(r.totalAmount)
    )

    fun buildMoadianCsvString(rows: List<MoadianInvoiceRow>): String =
        toUtf8BomCsv(moadianHeaders(), rows.map(::moadianRowCells))

    fun buildQuarterly169CsvString(summary: Quarterly169Summary): String {
        val headers = listOf(
            "بخش (فروش/خرید/پیمانکاری)",
            "سال",
            "فصل",
            "شماره مدرک",
            "تاریخ",
            "نام طرف معامله",
            "نوع شخص",
            "شناسه / کد ملی",
            "کد اقتصادی",
            "کد پستی",
            "مبلغ خالص (ریال)",
            "مالیات ارزش افزوده (ریال)",
            "مالیات مکسوره/تکلیفی (ریال)",
            "فاکتور رسمی",
            "واجد اعتبار ارزش افزوده"
        )
        val rows = (summary.salesRows + summary.purchaseRows).map { r ->
            val sideFa = when (r.side) {
                "SALE" -> "فروش کالا و خدمات"
                "CONTRACTING" -> "درآمد پیمانکاری"
                else -> "خرید کالا و خدمات"
            }
            listOf(
                sideFa,
                summary.year.toString(),
                summary.quarter.toString(),
                r.docNo,
                r.dateShamsi,
                r.partyName,
                if (r.personType == "NATURAL") "حقیقی" else "حقوقی",
                r.nationalId,
                r.economicCode,
                r.postalCode,
                fmtAmt(r.netAmount),
                fmtAmt(r.vatAmount),
                fmtAmt(r.withholdingTax),
                if (r.officialInvoice) "بله" else "خیر",
                if (r.vatCreditEligible) "بله" else "خیر"
            )
        }
        return toUtf8BomCsv(headers, rows)
    }

    fun buildTaminDskkarCsvString(
        run: PayrollRun,
        rows: List<SsoMonthlyRow>,
        workspace: Workspace,
        fiscalConfig: FiscalYearConfig
    ): String {
        val headers = listOf(
            "DSW_ID (کد کارگاه)",
            "DSW_YY (سال)",
            "DSW_MM (ماه)",
            "DSW_LISTNO (شماره لیست)",
            "DSW_NAME (نام کارگاه)",
            "DSW_EMPLOYER (کارفرما/مدیرعامل)",
            "DSW_ADDRESS (نشانی)",
            "DSW_KIND (نرخ)",
            "DSW_PRATE (ردیف پیمان)",
            "DSW_TKOW (تعداد بیمه‌شدگان)",
            "DSW_TDAYS (جمع کارکرد)",
            "DSW_TROOZ (جمع مزد روزانه)",
            "DSW_TMAH (جمع مزد ماهانه)",
            "DSW_TMAZ (جمع مزایای مشمول)",
            "DSW_TMASH (جمع کل مشمول)",
            "DSW_TTOTL (جمع کل حقوق و مزایا)",
            "DSW_TBIME (بیمه سهم کارمند ۷٪)",
            "DSW_TKOSO (بیمه سهم کارفرما ۲۰٪)",
            "DSW_TBIKAR (بیمه بیکاری ۳٪)",
            "DSW_TSUM30 (جمع کل حق بیمه ۳۰٪)"
        )
        val workshopCode = rows.firstOrNull { it.workshopCode.isNotBlank() }?.workshopCode ?: fiscalConfig.ssoWorkshopCode
        val rowCode = rows.firstOrNull { it.contractRow.isNotBlank() }?.contractRow.orEmpty()
        val line = listOf(
            workshopCode,
            run.yearShamsi.toString(),
            run.monthShamsi.toString().padStart(2, '0'),
            "1",
            workspace.name,
            workspace.directorName.ifBlank { workspace.name },
            workspace.addr,
            "0",
            rowCode,
            rows.size.toString(),
            rows.sumOf { it.workedDays }.toString(),
            fmtAmt(rows.sumOf { it.dailyWage }),
            fmtAmt(rows.sumOf { it.monthlySalary }),
            fmtAmt(rows.sumOf { it.benefitsInsurable }),
            fmtAmt(rows.sumOf { it.totalInsurableWage }),
            fmtAmt(rows.sumOf { it.totalInsurableWage }),
            fmtAmt(rows.sumOf { it.employeeShare7 }),
            fmtAmt(rows.sumOf { it.employerShare20 }),
            fmtAmt(rows.sumOf { it.unemploymentShare3 }),
            fmtAmt(rows.sumOf { it.totalShare30 })
        )
        return toUtf8BomCsv(headers, listOf(line))
    }

    fun buildTaminDskworCsvString(rows: List<SsoMonthlyRow>): String {
        val headers = listOf(
            "DSW_ID (کد کارگاه)",
            "DSW_YY (سال)",
            "DSW_MM (ماه)",
            "DSW_LISTNO",
            "DSW_ID1 (شماره بیمه)",
            "DSW_FNAME (نام)",
            "DSW_LNAME (نام کامل)",
            "DSW_DNAME (نام پدر)",
            "DSW_IDNO (شماره شناسنامه)",
            "DSW_IDPLC (محل صدور)",
            "DSW_IDATE (تاریخ تولد)",
            "DSW_BDATE (تاریخ تولد شمسی)",
            "DSW_SEX (جنسیت)",
            "DSW_NAT (ملیت)",
            "DSW_OCP (عنوان شغل)",
            "DSW_SDATE (شروع کار)",
            "DSW_EDATE (ترک کار)",
            "DSW_DD (کارکرد روز)",
            "DSW_ROOZ (مزد روزانه)",
            "DSW_MAH (مزد ماهانه)",
            "DSW_MAZ (مزایای مشمول)",
            "DSW_MASH (جمع مشمول بیمه)",
            "DSW_TOTL (جمع حقوق)",
            "DSW_BIME (۷٪ کارمند)",
            "DSW_KARF (۲۰٪ کارفرما)",
            "DSW_BIKAR (۳٪ بیکاری)",
            "DSW_JOB (کد شغل)",
            "PER_NATCOD (کد ملی)"
        )
        val data = rows.map { r ->
            val parts = r.fullName.trim().split(" ", limit = 2)
            val firstName = parts.firstOrNull().orEmpty()
            val lastName = parts.getOrNull(1).orEmpty().ifBlank { r.fullName }
            listOf(
                r.workshopCode,
                r.year.toString(),
                r.month.toString().padStart(2, '0'),
                "1",
                r.insuranceNo,
                firstName,
                lastName,
                r.fatherName,
                r.birthCertNo,
                r.issuanceCity,
                r.birthDateShamsi,
                r.birthDateShamsi,
                r.gender,
                r.nationality,
                r.jobTitle,
                r.hireDateShamsi,
                r.endDateShamsi,
                r.workedDays.toString(),
                fmtAmt(r.dailyWage),
                fmtAmt(r.monthlySalary),
                fmtAmt(r.benefitsInsurable),
                fmtAmt(r.totalInsurableWage),
                fmtAmt(r.totalInsurableWage),
                fmtAmt(r.employeeShare7),
                fmtAmt(r.employerShare20),
                fmtAmt(r.unemploymentShare3),
                r.jobCode,
                r.nationalId
            )
        }
        return toUtf8BomCsv(headers, data)
    }

    fun buildSalaryTaxWpCsvString(
        run: PayrollRun,
        staffList: List<StaffMember>
    ): String {
        val staffById = staffList.associateBy { it.id }
        val headers = listOf(
            "کد ملی / کد فراگیر",
            "نام و نام خانوادگی",
            "ملیت",
            "مدرک/عنوان شغلی",
            "کد پرسنلی",
            "نوع استخدام",
            "تاریخ شروع به کار",
            "شماره بیمه",
            "نام پدر"
        )
        val data = run.slips.map { s ->
            val st = staffById[s.staffId]
            listOf(
                st?.nid.orEmpty(),
                s.staffName,
                st?.nationality?.ifBlank { "IR" } ?: "IR",
                st?.ssoJobTitle?.ifBlank { st.roleEnum().shortLabelFa } ?: "کارشناس",
                s.personnelCode.ifBlank { st?.personnelCode.orEmpty() },
                st?.employmentTypeEnum()?.labelFa ?: "قراردادی",
                st?.hireDateShamsi.orEmpty(),
                st?.insuranceNo.orEmpty(),
                st?.fatherName.orEmpty()
            )
        }
        return toUtf8BomCsv(headers, data)
    }

    fun buildSalaryTaxWsCsvString(rows: List<SalaryTaxMonthlyRow>): String {
        val headers = listOf(
            "سال",
            "ماه",
            "کد ملی",
            "نام همکار",
            "نوع استخدام",
            "حقوق پایه (ریال)",
            "مزایا و اضافه‌کار (ریال)",
            "سنوات معاف (ریال)",
            "عیدی (ریال)",
            "مالیات عیدی ۱۰٪ (ریال)",
            "خالص مشمول مالیات حقوق (ریال)",
            "مالیات حقوق ماده ۸۵ (ریال)",
            "جمع کل مالیات (ریال)",
            "شماره حساب/شبا",
            "خالص پرداختی (ریال)"
        )
        val data = rows.map { r ->
            listOf(
                r.year.toString(),
                r.month.toString().padStart(2, '0'),
                r.nationalId,
                r.fullName,
                r.employmentType,
                fmtAmt(r.baseSalary),
                fmtAmt(r.allowancesAndOvertime),
                fmtAmt(r.sanavatExempt),
                fmtAmt(r.eidiPay),
                fmtAmt(r.eidiTax),
                fmtAmt(r.taxableRegularSalary),
                fmtAmt(r.regularSalaryTax),
                fmtAmt(r.totalTax),
                r.bankAccount,
                fmtAmt(r.netPayable)
            )
        }
        return toUtf8BomCsv(headers, data)
    }

    fun buildTrialBalanceCsvString(rows: List<MultiColumnTrialBalanceRow>): String {
        val headers = listOf(
            "کد حساب",
            "نام حساب",
            "ابتدای دوره بدهکار",
            "ابتدای دوره بستانکار",
            "گردش طی دوره بدهکار",
            "گردش طی دوره بستانکار",
            "جمع بدهکار",
            "جمع بستانکار",
            "مانده پایان دوره بدهکار",
            "مانده پایان دوره بستانکار"
        )
        val data = rows.map { r ->
            listOf(
                r.code,
                r.name,
                fmtAmt(r.openingDebit),
                fmtAmt(r.openingCredit),
                fmtAmt(r.turnoverDebit),
                fmtAmt(r.turnoverCredit),
                fmtAmt(r.totalDebit),
                fmtAmt(r.totalCredit),
                fmtAmt(r.endingDebit),
                fmtAmt(r.endingCredit)
            )
        }
        return toUtf8BomCsv(headers, data)
    }

    fun buildAnnualTaxDossierCsvString(summary: AnnualTaxDossierSummary): String {
        val headers = listOf("ردیف اظهارنامه عملکرد سال ${summary.fiscalYear}", "شرح سرفصل مالیاتی", "مبلغ (ریال)")
        val rows = listOf(
            listOf("۱", "درآمد عملیاتی ناخالص (بازرسی، آموزش، پیمانکاری)", fmtAmt(summary.operatingRevenue)),
            listOf("۲", "هزینه‌های قابل قبول مالیاتی (با احتساب استهلاک)", fmtAmt(summary.totalDeductibleExpenses)),
            listOf("۳", "هزینه استهلاک دارایی‌های ثابت (حساب ۵۷۰۰)", fmtAmt(summary.depreciationExpense)),
            listOf("۴", "هزینه‌های غیرقابل قبول / جرائم برگشتی (حساب ۵۳۵۰)", fmtAmt(summary.disallowedPenalties)),
            listOf("۵", "سود (زیان) حسابداری", fmtAmt(summary.accountingProfit)),
            listOf("۶", "درآمد مشمول مالیات عملکرد", fmtAmt(summary.taxableProfit)),
            listOf("۷", "مالیات عملکرد قانونی (۲۵٪)", fmtAmt(summary.statutoryTax25)),
            listOf("۸", "کسر پیش‌پرداخت مالیات مکسوره نزد کارفرمایان (حساب ۱۴۵۰)", fmtAmt(summary.prepaidWithholdingTax1450)),
            listOf("۹", "مانده مالیات عملکرد پرداختنی سالانه", fmtAmt(summary.netCorporateTaxPayable)),
            listOf("۱۰", "جمع مالیات ارزش افزوده فروش (۲۳۰۰)", fmtAmt(summary.vatOutputSales)),
            listOf("۱۱", "جمع اعتبار ارزش افزوده خرید (۱۴۰۰)", fmtAmt(summary.vatInputCredit)),
            listOf("۱۲", "خالص مالیات ارزش افزوده پرداختنی/بستانکاری", fmtAmt(summary.netVatPayable)),
            listOf("۱۳", "جمع مالیات حقوق سالانه (۲۳۱۰)", fmtAmt(summary.salaryTaxTotal)),
            listOf("۱۴", "جمع حق بیمه تأمین اجتماعی ۳۰٪ سالانه (۲۴۱۰)", fmtAmt(summary.ssoTotal30)),
            listOf("۱۵", "جمع مالیات تکلیفی کسرشده ماده ۱۰۴ (۲۳۲۰)", fmtAmt(summary.withholdingTax104Total))
        )
        return toUtf8BomCsv(headers, rows)
    }

    fun buildTafziliStatementCsvString(
        partyName: String,
        partyTypeLabel: String,
        rows: List<TafziliStatementRow>
    ): String {
        val headers = listOf(
            "نام طرف حساب (تفصیلی)",
            "گروه شخص",
            "شماره سند",
            "تاریخ (شمسی)",
            "کد حساب",
            "نام حساب",
            "شرح سند / ردیف",
            "شماره مرجع",
            "بدهکار (ریال)",
            "بستانکار (ریال)",
            "مانده در گردش (ریال)",
            "تشخیص مانده"
        )
        val data = rows.map { r ->
            val desc = listOf(r.memo, r.lineDescription).filter { it.isNotBlank() }.distinct().joinToString(" — ")
            val balStatus = when {
                kotlin.math.abs(r.runningBalance) < 1.0 -> "تسویه"
                r.runningBalance > 0.0 -> "بدهکار"
                else -> "بستانکار"
            }
            listOf(
                partyName,
                partyTypeLabel,
                r.entryNo.toString(),
                r.dateShamsi,
                r.accountCode,
                r.accountName,
                desc,
                r.refNo,
                fmtAmt(r.debit),
                fmtAmt(r.credit),
                fmtAmt(kotlin.math.abs(r.runningBalance)),
                balStatus
            )
        }
        return toUtf8BomCsv(headers, data)
    }

    // ==================== ANDROID ARCHIVE + SHARE EXPORTERS ====================

    private fun saveCsvAndShare(
        context: Context,
        workspaceName: String,
        subFolderName: String,
        fileName: String,
        organizedFileName: String,
        csvContent: String,
        chooserTitle: String
    ) {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        val bytes = csvContent.toByteArray(Charsets.UTF_8)
        file.writeBytes(bytes)

        val appCtx = context.applicationContext
        archiveIoScope.launch {
            val savedRes = FullArchiveExporter.saveLiveDocumentBytes(
                context = appCtx,
                workspaceName = workspaceName,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_REPORTS_DATA, subFolderName),
                fileName = organizedFileName,
                mimeType = "text/csv",
                bytes = bytes
            )
            withContext(Dispatchers.Main) {
                savedRes.onSuccess { dest ->
                    Toast.makeText(appCtx, "فایل در پوشه $dest ذخیره شد.", Toast.LENGTH_LONG).show()
                }
            }
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: Exception) {
            Toast.makeText(context, "خطا در اشتراک‌گذاری فایل CSV", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportMoadianIntermediaryCsv(
        context: Context,
        workspaceName: String,
        rows: List<MoadianInvoiceRow>,
        periodTag: String
    ) {
        val safeTag = FullArchiveExporter.sanitizeSegment(periodTag, "1405")
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "سامانه_مودیان",
            fileName = "moadian_$safeTag.csv",
            organizedFileName = "خروجی_واسط_مودیان_$safeTag.csv",
            csvContent = buildMoadianCsvString(rows),
            chooserTitle = "خروجی CSV واسط سامانه مؤدیان"
        )
    }

    fun exportMoadianIntermediaryXlsx(
        context: Context,
        workspaceName: String,
        rows: List<MoadianInvoiceRow>,
        periodTag: String
    ) {
        val safeTag = FullArchiveExporter.sanitizeSegment(periodTag, "1405")
        val sheet = SheetData(
            name = "فاکتورهای_مودیان",
            headers = moadianHeaders(),
            rows = rows.map(::moadianRowCells)
        )
        ExcelHelper.exportCustomSheetsXlsx(
            context = context,
            workspaceName = workspaceName,
            sheets = listOf(sheet),
            fileName = "moadian_$safeTag.xlsx",
            organizedFileName = "خروجی_اکسل_واسط_مودیان_$safeTag.xlsx",
            chooserTitle = "خروجی اکسل واسط سامانه مؤدیان",
            relativeDirSegments = listOf(FullArchiveExporter.DIR_REPORTS_DATA, "سامانه_مودیان")
        )
    }

    fun exportQuarterly169Csv(
        context: Context,
        workspaceName: String,
        summary: Quarterly169Summary
    ) {
        val tag = "${summary.year}_Q${summary.quarter}"
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "گزارش_فصلی_۱۶۹",
            fileName = "fasli169_$tag.csv",
            organizedFileName = "گزارش_فصلی_ماده_۱۶۹_${summary.year}_فصل_${summary.quarter}.csv",
            csvContent = buildQuarterly169CsvString(summary),
            chooserTitle = "خروجی معاملات فصلی ماده ۱۶۹"
        )
    }

    fun exportTaminSsoCsv(
        context: Context,
        workspace: Workspace,
        run: PayrollRun,
        staffList: List<StaffMember>,
        contracts: List<ContractProject>,
        fiscalConfig: FiscalYearConfig
    ) {
        val rows = buildSsoMonthlyRows(run, staffList, contracts, fiscalConfig)
        val periodSafe = run.periodLabel.replace("/", "-")
        val dskkar = buildTaminDskkarCsvString(run, rows, workspace, fiscalConfig)
        val dskwor = buildTaminDskworCsvString(rows)
        val sheetKar = SheetData(
            name = "DSKKAR_کارگاه",
            headers = dskkar.lines().first().trimStart('\uFEFF').split(','),
            rows = dskkar.lines().drop(1).filter { it.isNotBlank() }.map { it.split(',') }
        )
        val sheetWor = SheetData(
            name = "DSKWOR_پرسنل",
            headers = dskwor.lines().first().trimStart('\uFEFF').split(','),
            rows = dskwor.lines().drop(1).filter { it.isNotBlank() }.map { it.split(',') }
        )
        // Save both DSKKAR CSV, DSKWOR CSV to Live Archive, and share combined XLSX + DSKWOR CSV
        val appCtx = context.applicationContext
        archiveIoScope.launch {
            FullArchiveExporter.saveLiveDocumentBytes(
                context = appCtx,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                fileName = "DSKKAR_${periodSafe}.csv",
                mimeType = "text/csv",
                bytes = dskkar.toByteArray(Charsets.UTF_8)
            )
            FullArchiveExporter.saveLiveDocumentBytes(
                context = appCtx,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                fileName = "DSKWOR_${periodSafe}.csv",
                mimeType = "text/csv",
                bytes = dskwor.toByteArray(Charsets.UTF_8)
            )
        }
        ExcelHelper.exportCustomSheetsXlsx(
            context = context,
            workspaceName = workspace.name,
            sheets = listOf(sheetKar, sheetWor),
            fileName = "tamin_sso_$periodSafe.xlsx",
            organizedFileName = "لیست_بیمه_تامین_اجتماعی_$periodSafe.xlsx",
            chooserTitle = "خروجی لیست بیمه تأمین اجتماعی (DSKKAR و DSKWOR)",
            relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL)
        )
    }

    fun exportSalaryTaxCsv(
        context: Context,
        workspaceName: String,
        run: PayrollRun,
        staffList: List<StaffMember>
    ) {
        val periodSafe = run.periodLabel.replace("/", "-")
        val wsRows = buildSalaryTaxMonthlyRows(run, staffList)
        val wpCsv = buildSalaryTaxWpCsvString(run, staffList)
        val wsCsv = buildSalaryTaxWsCsvString(wsRows)

        val appCtx = context.applicationContext
        archiveIoScope.launch {
            FullArchiveExporter.saveLiveDocumentBytes(
                context = appCtx,
                workspaceName = workspaceName,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                fileName = "WP_مشخصات_پرسنل_$periodSafe.csv",
                mimeType = "text/csv",
                bytes = wpCsv.toByteArray(Charsets.UTF_8)
            )
        }
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "مالیات_حقوق",
            fileName = "salary_tax_WS_$periodSafe.csv",
            organizedFileName = "WS_مالیات_حقوق_$periodSafe.csv",
            csvContent = wsCsv,
            chooserTitle = "خروجی مالیات حقوق (WP و WS)"
        )
    }

    fun exportMultiColumnTrialBalanceCsv(
        context: Context,
        workspaceName: String,
        rows: List<MultiColumnTrialBalanceRow>,
        periodTag: String
    ) {
        val safeTag = FullArchiveExporter.sanitizeSegment(periodTag, "1405")
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "تراز_آزمایشی",
            fileName = "trial_balance_8col_$safeTag.csv",
            organizedFileName = "تراز_آزمایشی_۸_ستونی_$safeTag.csv",
            csvContent = buildTrialBalanceCsvString(rows),
            chooserTitle = "خروجی تراز آزمایشی ۸ ستونی"
        )
    }

    fun exportAnnualTaxDossierCsv(
        context: Context,
        workspaceName: String,
        summary: AnnualTaxDossierSummary
    ) {
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "اظهارنامه_عملکرد",
            fileName = "annual_tax_${summary.fiscalYear}.csv",
            organizedFileName = "کاربرگ_اظهارنامه_عملکرد_${summary.fiscalYear}.csv",
            csvContent = buildAnnualTaxDossierCsvString(summary),
            chooserTitle = "خروجی کاربرگ اظهارنامه عملکرد (۲۵٪)"
        )
    }

    fun exportTafziliStatementCsv(
        context: Context,
        workspaceName: String,
        partyName: String,
        partyTypeLabel: String,
        rows: List<TafziliStatementRow>
    ) {
        val safeParty = FullArchiveExporter.sanitizeSegment(partyName, "tafzili")
        saveCsvAndShare(
            context = context,
            workspaceName = workspaceName,
            subFolderName = "دفتر_تفصیلی_شناور",
            fileName = "tafzili_${safeParty}.csv",
            organizedFileName = "گردش_حساب_${safeParty}.csv",
            csvContent = buildTafziliStatementCsvString(partyName, partyTypeLabel, rows),
            chooserTitle = "خروجی گردش حساب تفصیلی $partyName"
        )
    }
}

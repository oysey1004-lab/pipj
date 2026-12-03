package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.DailySiteLog
import com.example.model.MeetingMinutes
import com.example.model.OfficeLetter
import com.example.model.PayrollRun
import com.example.model.PayrollSlip
import com.example.model.ProgressStatement
import com.example.model.Workspace
import com.example.util.PdfGenerator.MARGIN
import com.example.util.PdfGenerator.PAGE_W
import com.example.util.PdfGenerator.PortraitPdfWriter
import com.example.util.PdfGenerator.TableCell
import java.io.File
import kotlin.math.roundToLong

object ErpPdfGenerator {

    private fun fmtMoney(v: Double): String =
        ShamsiCalendar.formatRial(v.roundToLong().toDouble(), "")

    private fun fmtQty(v: Double): String =
        ShamsiCalendar.formatPlainNumber(v)

    private fun fmtRial(v: Double): String =
        "${fmtMoney(v)} ریال"

    // ==================== 1. CONTRACTING PROGRESS STATEMENT PDF ====================

    fun exportProgressStatementPdf(
        context: Context,
        workspace: Workspace,
        contract: ContractProject,
        statement: ProgressStatement,
        client: Client?,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        silentOutputFile: File? = null
    ): File? {
        val tf = PdfGenerator.loadTypeface(context)
        val kindTitle = if (statement.isFinal) "صورت‌وضعیت قطعی کارکرد پیمان" else "صورت‌وضعیت موقت کارکرد پیمان"
        val periodMeta = if (statement.periodFromShamsi.isNotBlank() || statement.periodToShamsi.isNotBlank()) {
            "دوره کارکرد: ${statement.periodFromShamsi.ifBlank { "-" }} تا ${statement.periodToShamsi.ifBlank { "-" }}"
        } else {
            "تاریخ صورت‌وضعیت: ${statement.statementDateShamsi}"
        }
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = kindTitle,
            headerMeta = "پیمان: ${contract.contractCode}   |   شماره صورت‌وضعیت: ${statement.statementCode}   |   $periodMeta",
            footerRef = "کد پیمان: ${contract.contractCode} | صورت‌وضعیت: ${statement.statementCode}",
            primaryColor = Color.rgb(15, 118, 110)
        )

        w.drawSectionHeading("مشخصات پیمان و کارفرما")
        w.drawTwoColumnInfoGrid(
            listOf(
                "کد پیمان" to contract.contractCode,
                "نوع پیمان" to contract.typeEnum().labelFa,
                "عنوان پیمان" to contract.title,
                "شماره صورت‌وضعیت" to "${statement.statementCode} (${statement.statusEnum().labelFa})",
                "کارفرما" to (client?.name?.ifBlank { contract.clientName } ?: contract.clientName),
                "شناسه ملی کارفرما" to client?.nid.orEmpty(),
                "سرپرست کارگاه" to contract.managerName,
                "ضریب فهرست‌بها / پیمان" to ShamsiCalendar.toPersianDigits(contract.boqCoefficient.toString()),
                "محل اجرای پروژه" to contract.projectAddress,
                "تاریخ تأیید / ثبت" to statement.approvedDateShamsi.ifBlank { statement.statementDateShamsi }
            )
        )

        if (statement.boqLines.isNotEmpty()) {
            w.drawSectionHeading("ریز متره و مقایسه پیشرفت ردیف‌های فهرست مقادیر (BOQ)")
            val coeff = statement.boqCoefficient.coerceAtLeast(0.0)
            val headers = listOf(
                TableCell("ردیف", 0.7f, center = true),
                TableCell("شرح عملیات / آیتم", 2.5f),
                TableCell("واحد", 0.7f, center = true),
                TableCell("برآورد پیمان", 0.9f, center = true),
                TableCell("مبلغ واحد", 1.2f, center = true),
                TableCell("تجمعی قبلی", 0.9f, center = true),
                TableCell("کارکرد دوره", 0.9f, center = true),
                TableCell("تجمعی کل (ریال)", 1.5f, center = true),
                TableCell("پیشرفت", 0.8f, center = true)
            )
            val rows = statement.boqLines.mapIndexed { idx, line ->
                TableCell("", 1f)
                listOf(
                    TableCell(line.rowCode.ifBlank { (idx + 1).toString() }, 0.7f, center = true),
                    TableCell(line.description, 2.5f),
                    TableCell(line.unit, 0.7f, center = true),
                    TableCell(fmtQty(line.contractQty), 0.9f, center = true),
                    TableCell(fmtMoney(line.unitPrice), 1.2f, center = true),
                    TableCell(fmtQty(line.prevCumulativeQty), 0.9f, center = true),
                    TableCell(fmtQty(line.currentPeriodQty), 0.9f, center = true, bold = true),
                    TableCell(fmtMoney(line.totalCumulativeAmount(coeff)), 1.5f, center = true),
                    TableCell("${line.physicalProgressPercent().roundToLong()}٪", 0.8f, center = true)
                )
            }
            w.drawRtlTable(headers, rows)
        }

        w.drawSectionHeading("خلاصه مالی صورت‌وضعیت و کسور قانونی")
        val finHeaders = listOf(
            TableCell("شرح ردیف مالی", 3.2f),
            TableCell("مبلغ تجمعی / دوره (ریال)", 1.8f, center = true),
            TableCell("توضیحات", 1.8f)
        )
        val finRows = mutableListOf(
            listOf(
                TableCell("کارکرد ناخالص دوره جاری", 3.2f, bold = true),
                TableCell(fmtRial(statement.grossAmount), 1.8f, center = true, bold = true),
                TableCell("تجمعی قبلی: ${fmtRial(statement.prevCumulativeGross)}", 1.8f)
            )
        )
        if (statement.adjustmentAmount != 0.0) {
            finRows += listOf(
                TableCell("تعدیل مصوب پیمان", 3.2f),
                TableCell(fmtRial(statement.adjustmentAmount), 1.8f, center = true),
                TableCell("افزوده به کارکرد ناخالص دوره", 1.8f)
            )
        }
        if (statement.vatAmount > 0.0) {
            finRows += listOf(
                TableCell("مالیات بر ارزش افزوده (${statement.vatPercent.roundToLong()}٪)", 3.2f),
                TableCell(fmtRial(statement.vatAmount), 1.8f, center = true),
                TableCell("جمع با ارزش افزوده: ${fmtRial(statement.grossPlusVat())}", 1.8f)
            )
        }
        if (statement.prepaymentDeduction > 0.0) {
            finRows += listOf(
                TableCell("کسر استهلاک / استرداد پیش‌پرداخت", 3.2f, textColor = Color.rgb(185, 28, 28)),
                TableCell(fmtRial(statement.prepaymentDeduction), 1.8f, center = true, textColor = Color.rgb(185, 28, 28)),
                TableCell("تسویه پیش‌دریافت پیمان", 1.8f)
            )
        }
        if (statement.performanceRetention > 0.0) {
            finRows += listOf(
                TableCell("کسر سپرده حسن انجام کار (${contract.performanceRetentionPercent.roundToLong()}٪)", 3.2f, textColor = Color.rgb(180, 83, 9)),
                TableCell(fmtRial(statement.performanceRetention), 1.8f, center = true, textColor = Color.rgb(180, 83, 9)),
                TableCell(if (statement.performanceRetentionReleased) "آزاد شده در ${statement.performanceReleaseDateShamsi}" else "نگهداری نزد کارفرما", 1.8f)
            )
        }
        if (statement.insuranceRetention > 0.0) {
            finRows += listOf(
                TableCell("کسر سپرده بیمه تأمین اجتماعی ماده ۳۸ (${contract.insuranceRetentionPercent.roundToLong()}٪)", 3.2f, textColor = Color.rgb(180, 83, 9)),
                TableCell(fmtRial(statement.insuranceRetention), 1.8f, center = true, textColor = Color.rgb(180, 83, 9)),
                TableCell(
                    if (statement.insuranceRetentionReleased) "آزاد شده با مفاصاحساب ${statement.insuranceClearanceNo}" else "منوط به ارائه مفاصاحساب",
                    1.8f
                )
            )
        }
        if (statement.taxDeduction > 0.0) {
            finRows += listOf(
                TableCell("کسر مالیات تکلیفی", 3.2f, textColor = Color.rgb(185, 28, 28)),
                TableCell(fmtRial(statement.taxDeduction), 1.8f, center = true, textColor = Color.rgb(185, 28, 28)),
                TableCell("مالیات مکسوره توسط کارفرما", 1.8f)
            )
        }
        if (statement.penaltyDeduction > 0.0) {
            finRows += listOf(
                TableCell("جرائم / سایر کسورات", 3.2f, textColor = Color.rgb(185, 28, 28)),
                TableCell(fmtRial(statement.penaltyDeduction), 1.8f, center = true, textColor = Color.rgb(185, 28, 28)),
                TableCell("", 1.8f)
            )
        }
        finRows += listOf(
            TableCell("خالص قابل پرداخت صورت‌وضعیت", 3.2f, bold = true, bgColor = Color.rgb(209, 250, 229), textColor = Color.rgb(6, 95, 70)),
            TableCell(fmtRial(statement.netPayable), 1.8f, center = true, bold = true, bgColor = Color.rgb(209, 250, 229), textColor = Color.rgb(6, 95, 70)),
            TableCell("دریافتی تاکنون: ${fmtRial(statement.paidAmount)} | مانده: ${fmtRial(statement.balanceDue())}", 1.8f, bgColor = Color.rgb(209, 250, 229))
        )
        w.drawRtlTable(finHeaders, finRows)

        if (statement.note.isNotBlank()) {
            w.drawParagraphBox("توضیحات صورت‌وضعیت: ${statement.note}", fillBox = true)
        }

        w.ensureSpace(120f)
        val totalW = PAGE_W - MARGIN * 2
        val boxW = (totalW - 24f) / 3f
        val ySig = w.y + 8f
        w.drawSignatureBox("تأیید کارفرما / دستگاه نظارت", "", RectF(MARGIN, ySig, MARGIN + boxW, ySig + 86f))
        w.drawSignatureBox("امور مالی / حسابداری", "", RectF(MARGIN + boxW + 12f, ySig, MARGIN + boxW * 2 + 12f, ySig + 86f))
        w.drawSignatureBox(
            "مدیرعامل / مجری: ${workspace.directorName}",
            "",
            RectF(MARGIN + boxW * 2 + 24f, ySig, PAGE_W - MARGIN, ySig + 86f),
            digitalSigBase64 = workspace.directorSignatureBase64,
            useDigitalSig = useDigitalStamp
        )
        PdfGenerator.drawCompanyStamp(
            canvas = w.canvas,
            tf = tf,
            cx = MARGIN + boxW * 2.5f + 24f,
            cy = ySig + 52f,
            radius = 30f,
            companyName = workspace.name,
            licenseNo = workspace.lic,
            stampColor = Color.rgb(15, 118, 110),
            stampImageBase64 = workspace.stampImageBase64,
            useDigitalStamp = useDigitalStamp
        )
        w.y = ySig + 98f

        val safeCode = statement.statementCode.replace("/", "-")
        val outFile = w.finishAndSave(context, "statement_${contract.contractCode}_$safeCode.pdf", silentOutputFile)
        if (silentOutputFile == null) {
            PdfGenerator.saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(
                    FullArchiveExporter.DIR_CONTRACTING,
                    FullArchiveExporter.contractFolderName(contract),
                    FullArchiveExporter.DIR_CONTRACT_STATEMENTS
                ),
                organizedFileName = FullArchiveExporter.statementFileName(statement),
                file = outFile,
                chooserTitle = "صورت‌وضعیت ${statement.statementCode}"
            )
        }
        return outFile
    }

    // ==================== 2. OFFICIAL LETTERHEAD PDF ====================

    fun exportOfficialLetterPdf(
        context: Context,
        workspace: Workspace,
        letter: OfficeLetter,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        silentOutputFile: File? = null
    ): File? {
        val tf = PdfGenerator.loadTypeface(context)
        val kindMeta = "${letter.typeEnum().labelFa}   |   شماره نامه: ${letter.letterNo}   |   تاریخ: ${letter.dateShamsi}"
        val attachMeta = if (letter.attachmentsCount > 0) "پیوست: ${letter.attachmentsCount} برگ (${letter.attachmentDesc.ifBlank { "دارد" }})" else "پیوست: ندارد"
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "سربرگ رسمی دبیرخانه و مکاتبات سازمانی",
            headerMeta = "$kindMeta   |   $attachMeta",
            footerRef = listOfNotNull(
                workspace.addr.takeIf { it.isNotBlank() }?.let { "نشانی: $it" },
                workspace.phone.takeIf { it.isNotBlank() }?.let { "تلفن: $it" },
                workspace.nid.takeIf { it.isNotBlank() }?.let { "شناسه ملی: $it" }
            ).joinToString("  |  ").ifBlank { "دبیرخانه رسمی شرکت" },
            primaryColor = Color.rgb(30, 41, 59),
            accentGold = Color.rgb(180, 83, 9)
        )

        w.drawTwoColumnInfoGrid(
            listOf(
                "شماره ثبت دبیرخانه" to letter.letterNo,
                "تاریخ ثبت" to letter.dateShamsi,
                "طبقه / اولویت" to letter.priorityEnum().labelFa,
                "وضعیت" to letter.statusEnum().labelFa,
                "گیرنده / فرستنده" to letter.partyName,
                "پیوست" to if (letter.attachmentsCount > 0) "${letter.attachmentsCount} مورد ${letter.attachmentDesc}".trim() else "ندارد",
                "عطف / پرونده مرتبط" to letter.linkedTitle,
                "مسئول پیگیری / ارجاع" to letter.assignedToName
            )
        )

        w.drawSectionHeading("موضوع: ${letter.subject}")
        w.drawParagraphBox("باسمه تعالی", paint = w.boldBodyPaint)
        if (letter.partyName.isNotBlank()) {
            w.drawParagraphBox("حضور محترم ${letter.partyName}\nبا سلام و احترام؛", paint = w.boldBodyPaint)
        }
        val body = letter.bodyText.ifBlank { letter.referralNote.ifBlank { "بدینوسیله مراتب جهت استحضار و اقدام مقتضی به حضورتان ارسال می‌گردد." } }
        w.drawParagraphBox(body, fillBox = false)

        if (letter.referralNote.isNotBlank() && letter.bodyText.isNotBlank()) {
            w.drawParagraphBox("هامش / دستور ارجاع دبیرخانه: ${letter.referralNote}", fillBox = true)
        }

        w.ensureSpace(120f)
        val ySig = w.y + 12f
        val leftX = MARGIN + 10f
        w.drawSignatureBox(
            label = "با تقدیم احترام — ${workspace.directorName.ifBlank { "مدیرعامل" }}",
            strokeData = "",
            boxRect = RectF(leftX, ySig, leftX + 210f, ySig + 86f),
            digitalSigBase64 = workspace.directorSignatureBase64,
            useDigitalSig = letter.includeCeoSignature && useDigitalStamp
        )
        if (letter.includeStamp) {
            PdfGenerator.drawCompanyStamp(
                canvas = w.canvas,
                tf = tf,
                cx = leftX + 250f,
                cy = ySig + 44f,
                radius = 34f,
                companyName = workspace.name,
                licenseNo = workspace.lic,
                stampColor = Color.rgb(30, 64, 175),
                stampImageBase64 = workspace.stampImageBase64,
                useDigitalStamp = useDigitalStamp
            )
        }
        w.y = ySig + 98f

        val safeNo = letter.letterNo.replace("/", "-")
        val outFile = w.finishAndSave(context, "letter_$safeNo.pdf", silentOutputFile)
        if (silentOutputFile == null) {
            PdfGenerator.saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_LETTERS),
                organizedFileName = FullArchiveExporter.officeLetterFileName(letter),
                file = outFile,
                chooserTitle = "نامه رسمی ${letter.letterNo}"
            )
        }
        return outFile
    }

    // ==================== 3. PAYROLL SLIP & MONTHLY SUMMARY PDF ====================

    fun exportPayrollSlipPdf(
        context: Context,
        workspace: Workspace,
        run: PayrollRun,
        slip: PayrollSlip,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        silentOutputFile: File? = null
    ): File? {
        val tf = PdfGenerator.loadTypeface(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "فیش حقوق و مزایای پرسنل",
            headerMeta = "دوره پرداخت: ${run.periodLabel}   |   نام همکار: ${slip.staffName}   |   کد پرسنلی: ${slip.personnelCode.ifBlank { "-" }}",
            footerRef = "فیش حقوق دوره ${run.periodLabel} | ${slip.staffName}",
            primaryColor = Color.rgb(15, 118, 110)
        )

        w.drawTwoColumnInfoGrid(
            listOf(
                "نام و نام خانوادگی" to slip.staffName,
                "کد پرسنلی" to slip.personnelCode.ifBlank { "-" },
                "دوره ماهانه" to run.periodLabel,
                "روز کارکرد" to "${slip.workedDays} روز",
                "شماره حساب / شبا" to slip.bankAccount.ifBlank { "-" },
                "مرکز هزینه / پیمان" to (slip.contractCode.ifBlank { slip.costCenter }),
                "وضعیت بیمه" to if (slip.insured) "مشمول بیمه تأمین اجتماعی" else "معاف / غیردائم",
                "وضعیت لیست حقوق" to run.statusEnum().labelFa
            )
        )

        w.drawSectionHeading("جدول حقوق، مزایا و کسورات قانونی")
        val headers = listOf(
            TableCell("حقوق و مزایا (بستانکار)", 2.2f),
            TableCell("مبلغ (ریال)", 1.4f, center = true),
            TableCell("کسورات قانونی و بدهی", 2.2f),
            TableCell("مبلغ (ریال)", 1.4f, center = true)
        )
        val earnings = listOf(
            "حقوق پایه" to slip.baseSalary,
            "حق مسکن" to slip.housingAllowance,
            "بن خواروبار" to slip.foodAllowance,
            "حق اولاد و عائله" to slip.childAllowance,
            "اضافه‌کاری" to slip.overtimePay,
            "فوق‌العاده مأموریت" to slip.missionPay,
            "کارمزد و حق‌التدریس" to slip.commissionAndTeachingPay
        ).filter { it.second > 0.0 }
        val deductions = listOf(
            "بیمه تأمین اجتماعی (سهم کارمند ۷٪)" to slip.employeeInsurance,
            "مالیات بر درآمد حقوق" to slip.taxDeduction,
            "کسر مساعده / تسویه تنخواه" to slip.advanceDeduction,
            "سایر کسورات" to slip.otherDeductions
        ).filter { it.second > 0.0 }

        val maxRows = maxOf(earnings.size, deductions.size, 1)
        val rows = (0 until maxRows).map { i ->
            val e = earnings.getOrNull(i)
            val d = deductions.getOrNull(i)
            listOf(
                TableCell(e?.first.orEmpty(), 2.2f),
                TableCell(if (e != null) fmtMoney(e.second) else "", 1.4f, center = true),
                TableCell(d?.first.orEmpty(), 2.2f),
                TableCell(if (d != null) fmtMoney(d.second) else "", 1.4f, center = true)
            )
        }
        w.drawRtlTable(headers, rows)

        w.drawRtlTable(
            listOf(
                TableCell("جمع ناخالص حقوق و مزایا", 2.2f),
                TableCell("بیمه سهم کارفرما (۲۳٪)", 2.0f),
                TableCell("جمع کل کسورات", 1.8f),
                TableCell("خالص دریافتی (واریز بانکی)", 2.2f)
            ),
            listOf(
                listOf(
                    TableCell(fmtRial(slip.grossPay), 2.2f, center = true, bold = true),
                    TableCell(fmtRial(slip.employerInsurance), 2.0f, center = true),
                    TableCell(fmtRial(slip.employeeInsurance + slip.taxDeduction + slip.advanceDeduction + slip.otherDeductions), 1.8f, center = true),
                    TableCell(fmtRial(slip.netPayable), 2.2f, center = true, bold = true, bgColor = Color.rgb(209, 250, 229), textColor = Color.rgb(6, 95, 70))
                )
            )
        )

        if (useDigitalStamp && workspace.stampImageBase64.isNotBlank()) {
            w.ensureSpace(88f)
            PdfGenerator.drawCompanyStamp(
                canvas = w.canvas,
                tf = tf,
                cx = MARGIN + 70f,
                cy = w.y + 42f,
                radius = 30f,
                companyName = workspace.name,
                licenseNo = workspace.lic,
                stampColor = Color.rgb(15, 118, 110),
                stampImageBase64 = workspace.stampImageBase64,
                useDigitalStamp = true
            )
            w.y += 88f
        }

        val outFile = w.finishAndSave(context, "payslip_${run.periodLabel.replace("/", "-")}_${slip.staffId}.pdf", silentOutputFile)
        if (silentOutputFile == null) {
            PdfGenerator.saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                organizedFileName = FullArchiveExporter.payrollSlipFileName(run, slip),
                file = outFile,
                chooserTitle = "فیش حقوق ${slip.staffName} - ${run.periodLabel}"
            )
        }
        return outFile
    }

    fun exportPayrollRunSummaryPdf(
        context: Context,
        workspace: Workspace,
        run: PayrollRun,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        silentOutputFile: File? = null
    ): File? {
        val tf = PdfGenerator.loadTypeface(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "خلاصه لیست ماهانه حقوق و دستمزد پرسنل",
            headerMeta = "دوره: ${run.periodLabel}   |   تاریخ صدور: ${run.issueDateShamsi}   |   تعداد پرسنل: ${run.slips.size} نفر",
            footerRef = "لیست حقوق دوره ${run.periodLabel} | وضعیت: ${run.statusEnum().labelFa}",
            primaryColor = Color.rgb(15, 118, 110)
        )

        w.drawSectionHeading("جدول تفکیکی لیست حقوق ماهانه (${run.periodLabel})")
        val headers = listOf(
            TableCell("ردیف", 0.5f, center = true),
            TableCell("نام همکار", 1.8f),
            TableCell("کارکرد", 0.6f, center = true),
            TableCell("جمع ناخالص", 1.3f, center = true),
            TableCell("بیمه ۷٪", 1.0f, center = true),
            TableCell("بیمه ۲۳٪", 1.0f, center = true),
            TableCell("مالیات", 1.0f, center = true),
            TableCell("مساعده", 1.0f, center = true),
            TableCell("خالص پرداختی", 1.4f, center = true)
        )
        val rows = run.slips.mapIndexed { idx, s ->
            listOf(
                TableCell((idx + 1).toString(), 0.5f, center = true),
                TableCell(s.staffName, 1.8f),
                TableCell(s.workedDays.toString(), 0.6f, center = true),
                TableCell(fmtMoney(s.grossPay), 1.3f, center = true),
                TableCell(fmtMoney(s.employeeInsurance), 1.0f, center = true),
                TableCell(fmtMoney(s.employerInsurance), 1.0f, center = true),
                TableCell(fmtMoney(s.taxDeduction), 1.0f, center = true),
                TableCell(fmtMoney(s.advanceDeduction), 1.0f, center = true),
                TableCell(fmtMoney(s.netPayable), 1.4f, center = true, bold = true)
            )
        } + listOf(
            listOf(
                TableCell("جمع", 0.5f, center = true, bold = true),
                TableCell("کل پرسنل (${run.slips.size} نفر)", 1.8f, bold = true),
                TableCell("-", 0.6f, center = true),
                TableCell(fmtMoney(run.totalGross()), 1.3f, center = true, bold = true),
                TableCell(fmtMoney(run.totalEmployeeInsurance()), 1.0f, center = true, bold = true),
                TableCell(fmtMoney(run.totalEmployerInsurance()), 1.0f, center = true, bold = true),
                TableCell(fmtMoney(run.totalTax()), 1.0f, center = true, bold = true),
                TableCell(fmtMoney(run.totalAdvanceOffset()), 1.0f, center = true, bold = true),
                TableCell(fmtMoney(run.totalNetPayable()), 1.4f, center = true, bold = true, bgColor = Color.rgb(209, 250, 229))
            )
        )
        w.drawRtlTable(headers, rows)

        w.ensureSpace(105f)
        val totalW = PAGE_W - MARGIN * 2
        val boxW = (totalW - 14f) / 2f
        val ySig = w.y + 8f
        w.drawSignatureBox("تنظیم و رسیدگی: امور مالی و اداری", "", RectF(MARGIN, ySig, MARGIN + boxW, ySig + 80f))
        w.drawSignatureBox(
            "تأیید نهایی: ${workspace.directorName.ifBlank { "مدیرعامل" }}",
            "",
            RectF(MARGIN + boxW + 14f, ySig, PAGE_W - MARGIN, ySig + 80f),
            digitalSigBase64 = workspace.directorSignatureBase64,
            useDigitalSig = useDigitalStamp
        )
        PdfGenerator.drawCompanyStamp(
            canvas = w.canvas,
            tf = tf,
            cx = MARGIN + boxW * 1.5f + 14f,
            cy = ySig + 48f,
            radius = 28f,
            companyName = workspace.name,
            licenseNo = workspace.lic,
            stampColor = Color.rgb(15, 118, 110),
            stampImageBase64 = workspace.stampImageBase64,
            useDigitalStamp = useDigitalStamp
        )
        w.y = ySig + 92f

        val outFile = w.finishAndSave(context, "payroll_${run.periodLabel.replace("/", "-")}.pdf", silentOutputFile)
        if (silentOutputFile == null) {
            PdfGenerator.saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                organizedFileName = FullArchiveExporter.payrollRunFileName(run),
                file = outFile,
                chooserTitle = "لیست حقوق دوره ${run.periodLabel}"
            )
        }
        return outFile
    }

    // ==================== 4. MEETING MINUTES PDF ====================

    fun exportMeetingMinutesPdf(
        context: Context,
        workspace: Workspace,
        minutes: MeetingMinutes,
        useDigitalStamp: Boolean = workspace.useDigitalStampOnPdf,
        silentOutputFile: File? = null
    ): File? {
        val tf = PdfGenerator.loadTypeface(context)
        val w = PortraitPdfWriter(
            doc = PdfDocument(),
            tf = tf,
            headerTitle = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            headerSub = "صورتجلسه رسمی",
            headerMeta = "شماره: ${minutes.minuteNo}   |   تاریخ: ${minutes.dateShamsi}   |   ساعت: ${minutes.timeStr.ifBlank { "-" }}",
            footerRef = "صورتجلسه ${minutes.minuteNo} | ${minutes.title}",
            primaryColor = Color.rgb(30, 41, 59)
        )

        w.drawTwoColumnInfoGrid(
            listOf(
                "شماره صورتجلسه" to minutes.minuteNo,
                "تاریخ و ساعت" to "${minutes.dateShamsi} ${minutes.timeStr}".trim(),
                "عنوان جلسه" to minutes.title,
                "مکان برگزاری" to minutes.location,
                "حاضرین در جلسه" to minutes.attendeesText
            )
        )

        if (minutes.agenda.isNotBlank()) {
            w.drawSectionHeading("دستور جلسه")
            w.drawParagraphBox(minutes.agenda, fillBox = true)
        }

        if (minutes.summaryNotes.isNotBlank()) {
            w.drawSectionHeading("خلاصه مذاکرات")
            w.drawParagraphBox(minutes.summaryNotes, fillBox = false)
        }

        if (minutes.resolutions.isNotEmpty()) {
            w.drawSectionHeading("مصوبات و اقدامات تکلیفی جلسه")
            val headers = listOf(
                TableCell("ردیف", 0.6f, center = true),
                TableCell("شرح مصوبه / اقدام", 3.4f),
                TableCell("مسئول پیگیری", 1.4f, center = true),
                TableCell("مهلت اجرا", 1.0f, center = true),
                TableCell("وضعیت", 0.9f, center = true)
            )
            val rows = minutes.resolutions.mapIndexed { idx, res ->
                listOf(
                    TableCell((idx + 1).toString(), 0.6f, center = true),
                    TableCell(res.text, 3.4f),
                    TableCell(res.assigneeName.ifBlank { "-" }, 1.4f, center = true),
                    TableCell(res.dueDateShamsi.ifBlank { "-" }, 1.0f, center = true),
                    TableCell(
                        if (res.done) "انجام‌شده" else "در جریان",
                        0.9f,
                        center = true,
                        textColor = if (res.done) Color.rgb(6, 95, 70) else Color.rgb(180, 83, 9)
                    )
                )
            }
            w.drawRtlTable(headers, rows)
        }

        w.ensureSpace(100f)
        val ySig = w.y + 8f
        w.drawSignatureBox(
            "تأیید و ابلاغ: ${workspace.directorName.ifBlank { "مدیرعامل" }}",
            "",
            RectF(MARGIN, ySig, MARGIN + 220f, ySig + 78f),
            digitalSigBase64 = workspace.directorSignatureBase64,
            useDigitalSig = useDigitalStamp
        )
        PdfGenerator.drawCompanyStamp(
            canvas = w.canvas,
            tf = tf,
            cx = PAGE_W - MARGIN - 55f,
            cy = ySig + 40f,
            radius = 30f,
            companyName = workspace.name,
            licenseNo = workspace.lic,
            stampColor = Color.rgb(30, 41, 59),
            stampImageBase64 = workspace.stampImageBase64,
            useDigitalStamp = useDigitalStamp
        )
        w.y = ySig + 90f

        val safeNo = minutes.minuteNo.replace("/", "-")
        val outFile = w.finishAndSave(context, "minutes_$safeNo.pdf", silentOutputFile)
        if (silentOutputFile == null) {
            PdfGenerator.saveToArchiveAndShare(
                context = context,
                workspaceName = workspace.name,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_MINUTES),
                organizedFileName = FullArchiveExporter.meetingMinutesFileName(minutes),
                file = outFile,
                chooserTitle = "صورتجلسه ${minutes.minuteNo}"
            )
        }
        return outFile
    }
}

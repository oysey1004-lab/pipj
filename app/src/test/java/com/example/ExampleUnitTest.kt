package com.example

import com.example.data.AccountingRepository
import com.example.data.DefaultTemplates
import com.example.data.WorkspaceRepository
import com.example.model.CaseExpense
import com.example.model.CasePhoto
import com.example.model.CertElementKey
import com.example.model.CertificateLayoutConfig
import com.example.model.ChecklistItemDef
import com.example.model.ChecklistSectionDef
import com.example.model.Client
import com.example.model.ContractAddendum
import com.example.model.ContractBoqItem
import com.example.model.ContractProject
import com.example.model.ContractServiceDomain
import com.example.model.CostCenter
import com.example.model.CourseAttendee
import com.example.model.CourseExpense
import com.example.model.CoursePartyInvoice
import com.example.model.DocumentSealScope
import com.example.model.ExamQuestion
import com.example.model.InspectionCase
import com.example.model.InspectionReportFilter
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.LetterType
import com.example.model.LineItem
import com.example.model.MeetingMinutes
import com.example.model.OfficeLetter
import com.example.model.PayrollRun
import com.example.model.PayrollStatus
import com.example.model.PettyCashTx
import com.example.model.PettyCashType
import com.example.model.ProgressStatement
import com.example.model.PurchaseInvoice
import com.example.model.ServiceSubItem
import com.example.model.ServiceTemplate
import com.example.model.SpecFieldDef
import com.example.model.StaffMember
import com.example.model.StaffSelector
import com.example.model.StatementBoqLine
import com.example.model.StatementStatus
import com.example.model.SubcontractStatement
import com.example.model.TestResultItem
import com.example.model.TestTemplateDef
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.model.buildPayrollDisbursementJournalLines
import com.example.model.buildPayrollJournalLines
import com.example.model.buildRetentionReleaseJournalLines
import com.example.model.buildStatementApprovalJournalLines
import com.example.model.buildSubcontractStatementJournalLines
import com.example.model.computeContractPnl
import com.example.model.computeInvoiceTotals
import com.example.model.computePayrollSlip
import com.example.model.computeProgressStatementNumbers
import com.example.model.distributeAmountExact
import com.example.model.nextCaseSequence
import com.example.model.nextContractCode
import com.example.model.nextCourseSequence
import com.example.model.nextMinuteNumber
import com.example.model.nextOfficeLetterNumber
import com.example.util.CertificateFontManager
import com.example.util.CloudProbeResult
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncKind
import com.example.util.CloudSyncTracker
import com.example.util.CollectionSyncSnapshot
import com.example.util.ExcelHelper
import com.example.util.ExamMessagingHelper
import com.example.util.FullArchiveExporter
import com.example.util.InvoiceSealRenderer
import com.example.util.NetworkTransportStatus
import com.example.util.ShamsiCalendar
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM local unit tests verifying domain math, invoicing, templates, and shared exam helpers.
 */
class ExampleUnitTest {

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `computeInvoiceTotals respects per-row vat toggle and unit qty`() {
    val items = listOf(
      LineItem(description = "بازرسی جرثقیل", qty = 2.0, unit = "دستگاه", unitPrice = 10_000_000.0, vatApplicable = true),
      LineItem(description = "ایاب و ذهاب معاف", qty = 1.0, unit = "مورد", unitPrice = 5_000_000.0, vatApplicable = false)
    )
    val totals = computeInvoiceTotals(items, discount = 0.0, vatPercent = 10.0)
    assertEquals(25_000_000.0, totals.subTotal, 0.01)
    assertEquals(25_000_000.0, totals.netAmount, 0.01)
    assertEquals(20_000_000.0, totals.taxableNet, 0.01)
    assertEquals(5_000_000.0, totals.exemptNet, 0.01)
    assertEquals(2_000_000.0, totals.vatAmount, 0.01)
    assertEquals(27_000_000.0, totals.grandTotal, 0.01)
  }

  @Test
  fun `computeInvoiceTotals clamps excessive discount and handles zero subtotal safely`() {
    val items = listOf(LineItem(description = "آموزش", qty = 0.0, unit = "نفر", unitPrice = 5_000_000.0, vatApplicable = true))
    val zeroTotals = computeInvoiceTotals(items, discount = 1_000_000.0, vatPercent = 10.0)
    assertEquals(0.0, zeroTotals.subTotal, 0.01)
    assertEquals(0.0, zeroTotals.netAmount, 0.01)
    assertEquals(0.0, zeroTotals.vatAmount, 0.01)
    assertEquals(0.0, zeroTotals.grandTotal, 0.01)

    val single = listOf(LineItem(description = "بازرسی", qty = 1.0, unit = "دستگاه", unitPrice = 10_000_000.0, vatApplicable = true))
    val overDiscount = computeInvoiceTotals(single, discount = 25_000_000.0, vatPercent = 10.0)
    assertEquals(10_000_000.0, overDiscount.discount, 0.01)
    assertEquals(0.0, overDiscount.netAmount, 0.01)
    assertEquals(0.0, overDiscount.grandTotal, 0.01)
  }

  @Test
  fun `persian decimal quantity and training course effective revenue compute cleanly`() {
    assertEquals(1.5, ShamsiCalendar.parseAmount("۱٫۵"), 0.001)
    assertEquals(85, ShamsiCalendar.parseIntOrNull("۸۵"))
    assertNull(ShamsiCalendar.parseDoubleOrNull("NaN"))
    assertNull(ShamsiCalendar.parseDoubleOrNull("   "))
    val course = TrainingCourse(
      courseCode = "TRN-1",
      title = "کار در ارتفاع",
      instructorFee = 3_000_000.0,
      attendees = listOf(CourseAttendee(name = "علی", tuitionFee = 4_000_000.0)),
      courseExpenses = listOf(CourseExpense(title = "پذیرایی", amount = 500_000.0)),
      invoiceStage = 1,
      netAmount = 10_000_000.0,
      vatAmount = 1_000_000.0
    )
    assertEquals(10_000_000.0, course.effectiveRevenue(), 0.01)
    assertEquals(6_500_000.0, course.netProfit(), 0.01)
  }

  @Test
  fun `nextCaseSequence and nextCourseSequence do not collide after deletions`() {
    val cases = listOf(
      InspectionCase(caseNo = "P-1404-101"),
      InspectionCase(caseNo = "P-1404-103")
    )
    assertEquals(104, nextCaseSequence(cases, 1404))
    assertEquals(101, nextCaseSequence(emptyList(), 1405))

    val courses = listOf(
      TrainingCourse(courseCode = "TRN-1404-102"),
      TrainingCourse(courseCode = "TRN-1404-105")
    )
    assertEquals(106, nextCourseSequence(courses, 1404))
  }

  @Test
  fun `safety inspection templates expanded while training template stays untouched`() {
    val services = DefaultTemplates.defaultServices("ws_test", "uid_test")
    val inspCodes = DefaultTemplates.inspectionServiceCodes()
    assertEquals(8, inspCodes.size)

    services.filter { it.code in inspCodes }.forEach { svc ->
      assertTrue("${svc.code} tests should be expanded (>=10)", svc.tests.size >= 10)
      val checklistCount = svc.sections.sumOf { it.items.size }
      assertTrue("${svc.code} checklist should be expanded (>=15)", checklistCount >= 15)
    }

    val training = services.first { it.code == "training" }
    assertEquals(2, training.tests.size)
    assertEquals(3, training.sections.sumOf { it.items.size })

    val pfTest = TestResultItem("ضریب توان", "", ">=", "۰٫۹", "۰٫۹۴")
    assertEquals("قبول", pfTest.evaluate())
  }

  @Test
  fun `shared exam national id normalization and invite message work cleanly`() {
    assertEquals("0012345678", ExamMessagingHelper.normalizeNationalId(" ۰۰۱۲۳۴۵۶۷۸ "))
    assertEquals("1234567890", ExamMessagingHelper.normalizeNationalId("123 456 7890"))
    assertEquals("", ExamMessagingHelper.normalizeNationalId("   "))

    val course = TrainingCourse(
      courseCode = "TRN-1404-200",
      title = "ایمنی کار در ارتفاع",
      examDurationMinutes = 25,
      examQuestions = listOf(
        ExamQuestion(prompt = "سوال ۱", options = listOf("الف", "ب"), correctIndex = 0)
      ),
      sharedExamToken = "CRS-SHARED123456"
    )
    val msg = ExamMessagingHelper.buildSharedExamInviteMessage(
      course = course,
      examUrl = "https://oysey1004-lab.github.io/pipj/?token=CRS-SHARED123456",
      token = "CRS-SHARED123456"
    )
    assertTrue(msg.contains("TRN-1404-200"))
    assertTrue(msg.contains("ایمنی کار در ارتفاع"))
    assertTrue(msg.contains("CRS-SHARED123456"))
    assertTrue(msg.contains("کد ملی"))
    assertTrue(msg.contains("https://oysey1004-lab.github.io/pipj/?token=CRS-SHARED123456"))
  }

  @Test
  fun `distributeAmountExact splits equal and proportional shares without rounding drift`() {
    val equalThree = distributeAmountExact(10_000_000.0, listOf(1.0, 1.0, 1.0))
    assertEquals(3, equalThree.size)
    assertEquals(10_000_000.0, equalThree.sum(), 0.01)
    assertEquals(3_333_333.0, equalThree[0], 0.01)
    assertEquals(3_333_333.0, equalThree[1], 0.01)
    assertEquals(3_333_334.0, equalThree[2], 0.01)

    val prop = distributeAmountExact(10_000_000.0, listOf(2.0, 1.0, 1.0))
    assertEquals(5_000_000.0, prop[0], 0.01)
    assertEquals(2_500_000.0, prop[1], 0.01)
    assertEquals(2_500_000.0, prop[2], 0.01)

    val zeroWeights = distributeAmountExact(100.0, listOf(0.0, 0.0, 0.0))
    assertEquals(100.0, zeroWeights.sum(), 0.01)
  }

  @Test
  fun `multi-party course invoices aggregate totals and preserve legacy fallback`() {
    val legacyCourse = TrainingCourse(
      courseCode = "TRN-1404-301",
      title = "کمک‌های اولیه",
      clientId = "c1",
      clientName = "پتروشیمی الف",
      invoiceNo = "TRN-INV-1404-301",
      invoiceStage = 1,
      netAmount = 10_000_000.0,
      vatAmount = 1_000_000.0,
      paidAmount = 4_000_000.0
    )
    val legacyList = legacyCourse.allInvoices()
    assertEquals(1, legacyList.size)
    assertEquals("legacy_main", legacyList.first().id)
    assertEquals(11_000_000.0, legacyCourse.invoiceTotalAmount(), 0.01)
    assertEquals(7_000_000.0, legacyCourse.invoiceBalanceDue(), 0.01)
    assertTrue(legacyCourse.hasAnyFinalizedOrPaidInvoice())

    val multiCourse = TrainingCourse(
      courseCode = "TRN-1404-302",
      title = "اطفاء حریق پیشرفته",
      instructorFee = 2_000_000.0,
      courseInvoices = listOf(
        CoursePartyInvoice(
          id = "inv1",
          partyType = "CLIENT",
          clientId = "c1",
          partyName = "شرکت اول",
          invoiceNo = "TRN-INV-TRN-1404-302-1",
          invoiceStage = 1,
          netAmount = 6_000_000.0,
          vatAmount = 600_000.0,
          paidAmount = 6_600_000.0
        ),
        CoursePartyInvoice(
          id = "inv2",
          partyType = "ATTENDEE",
          attendeeId = "a2",
          partyName = "سارا محمدی",
          invoiceNo = "TRN-INV-TRN-1404-302-2",
          invoiceStage = 0,
          netAmount = 4_000_000.0,
          vatAmount = 0.0,
          paidAmount = 0.0
        )
      )
    )
    assertEquals(2, multiCourse.allInvoices().size)
    assertEquals(10_000_000.0, multiCourse.totalInvoicesNet(), 0.01)
    assertEquals(600_000.0, multiCourse.totalInvoicesVat(), 0.01)
    assertEquals(10_600_000.0, multiCourse.totalInvoicesGross(), 0.01)
    assertEquals(6_600_000.0, multiCourse.totalInvoicesPaid(), 0.01)
    assertEquals(4_000_000.0, multiCourse.totalInvoicesBalanceDue(), 0.01)
    assertEquals(6_000_000.0, multiCourse.effectiveRevenue(), 0.01)
    assertEquals(4_000_000.0, multiCourse.netProfit(), 0.01)
    assertEquals("TRN-INV-TRN-1404-302-3", multiCourse.nextPartyInvoiceNo())
    assertTrue(multiCourse.hasAnyFinalizedOrPaidInvoice())
  }

  @Test
  fun `inspection report filter skips unmeasured tests and NA checklist entries`() {
    val tests = listOf(
      TestResultItem(label = "مقاومت عایق", unit = "MΩ", operator = ">=", limit = "100", measured = "250"),
      TestResultItem(label = "تست بدون مقدار", unit = "V", operator = "<=", limit = "50", measured = "   "),
      TestResultItem(label = "کنترل کیفی ثبت‌شده", operator = "manual", limit = "سالم", manualResult = "قبول"),
      TestResultItem(label = "کنترل کیفی خالی", operator = "manual", limit = "سالم", manualResult = "")
    )
    val printableTests = com.example.model.InspectionReportFilter.printableTests(tests)
    assertEquals(2, printableTests.size)
    assertEquals("مقاومت عایق", printableTests[0].label)
    assertEquals("کنترل کیفی ثبت‌شده", printableTests[1].label)

    val answers = linkedMapOf(
      "C-01" to "منطبق",
      "C-02" to "عدم شمول",
      "C-03" to "نامنطبق",
      "C-04" to "عدم\u200cشمول",
      "C-05" to "   ",
      "C-06" to "N/A"
    )
    val printableChecks = com.example.model.InspectionReportFilter.printableChecklistEntries(answers)
    assertEquals(listOf("C-01", "C-03"), printableChecks.map { it.key })
  }

  @Test
  fun `company vs freelance attendee settlement and invoice sync work cleanly`() {
    val companyAtt = CourseAttendee(
      attendeeId = "a_comp",
      name = "رضا حسینی",
      clientId = "c1",
      clientName = "پتروشیمی الف",
      tuitionFee = 2_000_000.0, // legacy stale value should be cleaned up on sync
      feePaid = false
    )
    val freelanceInvoiced = CourseAttendee(
      attendeeId = "a_free_inv",
      name = "مهدی کریمی",
      tuitionFee = 3_000_000.0,
      feePaid = false
    )
    val freelanceDirect = CourseAttendee(
      attendeeId = "a_free_dir",
      name = "نگار احمدی",
      tuitionFee = 2_500_000.0,
      feePaid = false
    )

    assertFalse(companyAtt.isFreelance())
    assertTrue(companyAtt.isCompanySponsored())
    assertTrue(freelanceInvoiced.isFreelance())
    assertFalse(freelanceInvoiced.isCompanySponsored())

    val settledCompanyInvoice = CoursePartyInvoice(
      id = "inv_c1",
      partyType = "CLIENT",
      clientId = "c1",
      partyName = "پتروشیمی الف",
      invoiceStage = 1,
      netAmount = 10_000_000.0,
      vatAmount = 1_000_000.0,
      paidAmount = 11_000_000.0
    )
    val unpaidCompanyInvoice = settledCompanyInvoice.copy(paidAmount = 5_000_000.0)
    val settledFreelanceInvoice = CoursePartyInvoice(
      id = "inv_a1",
      partyType = "ATTENDEE",
      attendeeId = "a_free_inv",
      partyName = "مهدی کریمی",
      invoiceStage = 1,
      netAmount = 3_000_000.0,
      vatAmount = 0.0,
      paidAmount = 3_000_000.0
    )

    val courseUnpaid = TrainingCourse(
      courseCode = "TRN-1404-401",
      attendees = listOf(companyAtt, freelanceInvoiced, freelanceDirect),
      courseInvoices = listOf(unpaidCompanyInvoice, settledFreelanceInvoice)
    )
    assertFalse(courseUnpaid.isAttendeeSettled(companyAtt))
    assertTrue(courseUnpaid.isAttendeeSettled(freelanceInvoiced))
    assertFalse(courseUnpaid.isAttendeeSettled(freelanceDirect))

    val coursePaid = courseUnpaid.copy(
      courseInvoices = listOf(settledCompanyInvoice, settledFreelanceInvoice)
    )
    assertTrue(coursePaid.isAttendeeSettled(companyAtt))

    // syncAttendeesWithInvoices zeroes company tuitionFee and marks settled attendees feePaid = true
    val synced = coursePaid.syncAttendeesWithInvoices()
    assertEquals(0.0, synced[0].tuitionFee, 0.01)
    assertTrue(synced[0].feePaid)
    assertEquals(3_000_000.0, synced[1].tuitionFee, 0.01)
    assertTrue(synced[1].feePaid)
    assertFalse(synced[2].feePaid)

    // Reverts feePaid when touched invoice becomes unsettled (e.g., voiding a payment)
    val reverted = courseUnpaid.syncAttendeesWithInvoices(
      sourceAttendees = synced,
      invoices = courseUnpaid.courseInvoices,
      touchedInvoice = unpaidCompanyInvoice,
      allowMarkPaid = false
    )
    assertFalse(reverted[0].feePaid)
    assertTrue(reverted[1].feePaid)

    // effectiveRevenue = finalized invoices net (10M + 3M) + uninvoiced freelance tuition (2.5M), no double-counting of freelanceInvoiced!
    val cleanedCourse = coursePaid.copy(attendees = synced)
    assertEquals(5_500_000.0, cleanedCourse.freelanceTotalTuition(), 0.01)
    assertEquals(3_000_000.0, cleanedCourse.freelanceCollectedTuition(), 0.01)
    assertEquals(15_500_000.0, cleanedCourse.effectiveRevenue(), 0.01)
  }

  @Test
  fun `parseAttendeeRows handles per-company headerless and headed sheets without assigning tuition to company attendees`() {
    val companyClient = Client(id = "c_oil", name = "پالایشگاه جنوب")

    // 1) Headerless 3-column sheet imported directly for a specific company
    val headerlessCompanyRows = listOf(
      listOf("علی رضایی", "۰۰۱۲۳۴۵۶۷۸", "۰۹۱۲۳۴۵۶۷۸۹"),
      listOf("زهرا مرادی", "۱۲۳۴۵۶۷۸۹۰", "09171234567")
    )
    val parsedHeaderless = ExcelHelper.parseAttendeeRows(
      rawRows = headerlessCompanyRows,
      defaultTuition = 5_000_000.0,
      targetClient = companyClient
    )
    assertEquals(2, parsedHeaderless.size)
    assertEquals("c_oil", parsedHeaderless[0].clientId)
    assertEquals("پالایشگاه جنوب", parsedHeaderless[0].clientName)
    assertEquals("0012345678", parsedHeaderless[0].nationalId)
    assertEquals("09123456789", parsedHeaderless[0].phone)
    assertEquals(0.0, parsedHeaderless[0].tuitionFee, 0.01)
    assertEquals(0.0, parsedHeaderless[1].tuitionFee, 0.01)

    // 2) Headed sheet containing a tuition column still forces tuitionFee = 0.0 for targeted company import
    val headedWithTuition = listOf(
      listOf("نام و نام خانوادگی", "کد ملی", "شماره موبایل", "شهریه"),
      listOf("حسن قاسمی", "2233445566", "09120001122", "4500000")
    )
    val parsedCustomCompany = ExcelHelper.parseAttendeeRows(
      rawRows = headedWithTuition,
      defaultTuition = 5_000_000.0,
      customCompanyName = "پالایشگاه جنوب",
      clients = listOf(companyClient)
    )
    assertEquals(1, parsedCustomCompany.size)
    assertEquals("c_oil", parsedCustomCompany[0].clientId)
    assertEquals(0.0, parsedCustomCompany[0].tuitionFee, 0.01)

    // 3) Mixed general sheet: blank company gets tuition, named company gets 0.0 tuition
    val mixedRows = listOf(
      listOf("نام و نام خانوادگی", "کد ملی", "نام شرکت / کارفرما", "موبایل", "شهریه"),
      listOf("فراگیر آزاد", "1111111111", "", "09121111111", "۳٬۲۰۰٬۰۰۰"),
      listOf("فراگیر سازمانی", "2222222222", "پالایشگاه جنوب", "09122222222", "۳٬۲۰۰٬۰۰۰")
    )
    val parsedMixed = ExcelHelper.parseAttendeeRows(
      rawRows = mixedRows,
      defaultTuition = 2_000_000.0,
      clients = listOf(companyClient)
    )
    assertEquals(2, parsedMixed.size)
    assertTrue(parsedMixed[0].isFreelance())
    assertEquals(3_200_000.0, parsedMixed[0].tuitionFee, 0.01)
    assertTrue(parsedMixed[1].isCompanySponsored())
    assertEquals("c_oil", parsedMixed[1].clientId)
    assertEquals(0.0, parsedMixed[1].tuitionFee, 0.01)
  }

  @Test
  fun `certificate name and divider line are independent with editable name and font resolution`() {
    val cfg = CertificateLayoutConfig.default()
    assertTrue(CertElementKey.ATTENDEE_NAME.supportsCustomText)
    assertTrue(CertElementKey.ATTENDEE_NAME.supportsFont)
    assertFalse(CertElementKey.NAME_DIVIDER_LINE.supportsCustomText)
    assertFalse(CertElementKey.NAME_DIVIDER_LINE.supportsFont)

    // Independent coordinates between name and divider line
    val movedName = cfg.withUpdated(CertElementKey.ATTENDEE_NAME) { it.copy(y = 0.30f, customText = "مهندس {نام}", fontKey = "ttf:nazanin") }
      .withUpdated(CertElementKey.NAME_DIVIDER_LINE) { it.copy(y = 0.48f, customText = "DASHED", visible = false) }
    assertEquals(0.30f, movedName.spec(CertElementKey.ATTENDEE_NAME).y, 0.001f)
    assertEquals(0.48f, movedName.spec(CertElementKey.NAME_DIVIDER_LINE).y, 0.001f)
    assertFalse(movedName.spec(CertElementKey.NAME_DIVIDER_LINE).visible)

    // Editable attendee name template rendering
    assertEquals("سارا احمدی", CertificateLayoutConfig.renderAttendeeName("", "سارا احمدی"))
    assertEquals("مهندس سارا احمدی", CertificateLayoutConfig.renderAttendeeName("مهندس {نام}", "سارا احمدی"))
    assertEquals("متن جایگزین", CertificateLayoutConfig.renderAttendeeName("متن جایگزین", "سارا احمدی"))

    // Per-element font override & global applyFontToAllTextElements
    assertEquals("ttf:nazanin", movedName.effectiveFontKey(CertElementKey.ATTENDEE_NAME))
    assertEquals("", movedName.effectiveFontKey(CertElementKey.BODY_TEXT))
    val allFontCfg = movedName.applyFontToAllTextElements("ttf:nastaliq")
    assertEquals("ttf:nastaliq", allFontCfg.effectiveFontKey(CertElementKey.ATTENDEE_NAME))
    assertEquals("ttf:nastaliq", allFontCfg.effectiveFontKey(CertElementKey.BODY_TEXT))
  }

  @Test
  fun `font header validator accepts TTF OTF TTC and rejects invalid files`() {
    assertTrue(CertificateFontManager.isValidFontHeader(byteArrayOf(0x00, 0x01, 0x00, 0x00, 0, 12, 0, 0, 0, 0, 0, 0)))
    assertTrue(CertificateFontManager.isValidFontHeader("OTTO\u0000\u000c\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray()))
    assertTrue(CertificateFontManager.isValidFontHeader("ttcf\u0000\u0001\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray()))
    assertFalse(CertificateFontManager.isValidFontHeader("%PDF-1.7\u0000\u0000\u0000\u0000".toByteArray()))
    assertFalse(CertificateFontManager.isValidFontHeader(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 13, 10, 26, 10, 0, 0, 0, 0)))
    assertFalse(CertificateFontManager.isValidFontHeader(byteArrayOf(0x00, 0x01, 0x00)))
  }

  @Test
  fun `invoice seal vertical bounds prevent premature page 2 overflow`() {
    val sealCfg = InvoiceSealLayoutConfig.default()
    val ws = Workspace(name = "پرهام")
    val (top, bottom) = InvoiceSealRenderer.measureVisibleVerticalBounds(
      config = sealCfg,
      workspace = ws,
      isProforma = false,
      useDigitalStamp = true
    )
    val actualHeight = bottom - top
    assertTrue("Visible height ($actualHeight) should be significantly less than FOOTER_H (165f)", actualHeight in 70f..110f)
  }

  @Test
  fun `full archive exporter builds clean Persian folder hierarchy and avoids filename collisions`() {
    val root = FullArchiveExporter.rootFolderName(
      workspaceName = "پرهام ایمن / جنوب:*?",
      dateShamsi = "1404/09/07",
      timeStr = "14:25"
    )
    assertFalse(root.contains('/'))
    assertFalse(root.contains('*'))
    assertTrue(root.startsWith("بایگانی_جامع_پرهام_ایمن_جنوب_1404-09-07_1425"))

    val inspCase = InspectionCase(
      caseNo = "P-1404-101",
      clientName = "پتروشیمی بندر امام",
      serviceName = "بازرسی جرثقیل سقفی",
      stage = 4,
      trackingCode = "PIP-1404-8821"
    )
    assertEquals("P-1404-101_-_پتروشیمی_بندر_امام_-_بازرسی_جرثقیل_سقفی", FullArchiveExporter.caseFolderName(inspCase))
    assertEquals("گواهینامه_و_گزارش_ارزیابی_P-1404-101_-_PIP-1404-8821.pdf", FullArchiveExporter.inspectionCertFileName(inspCase))
    assertEquals("فاکتور_رسمی_P-1404-101.pdf", FullArchiveExporter.caseFinancialFileName(inspCase))
    assertEquals("پیش_فاکتور_P-1404-101.pdf", FullArchiveExporter.caseFinancialFileName(inspCase.copy(stage = 0)))
    assertEquals("قرارداد_P-1404-101.pdf", FullArchiveExporter.caseContractFileName(inspCase))

    val crs = TrainingCourse(courseCode = "TRN-1404-205", title = "ایمنی کار در ارتفاع")
    assertEquals("TRN-1404-205_-_ایمنی_کار_در_ارتفاع", FullArchiveExporter.courseFolderName(crs))
    assertEquals("گواهینامه_PIP-1001_-_سارا_محمدی.pdf", FullArchiveExporter.courseCertFileName("PIP/1001", "سارا محمدی"))
    assertEquals("پیش_فاکتور_TRN-INV-1_-_پالایشگاه.pdf", FullArchiveExporter.courseInvoiceFileName("TRN-INV-1", "پالایشگاه", 0))
    assertEquals("فاکتور_رسمی_TRN-INV-2_-_علی_رضایی.pdf", FullArchiveExporter.courseInvoiceFileName("TRN-INV-2", "علی رضایی", 1))

    val photo = CasePhoto(itemKey = "E-01", caption = "تابلو برق اصلی", capturedAtShamsi = "1404/09/07")
    assertEquals("تصویر_۰۱_تابلو_برق_اصلی_1404-09-07.jpg", FullArchiveExporter.casePhotoFileName(1, photo))
    assertEquals("رفع_عدم_انطباق_۰۲_سیم_ارت.jpg", FullArchiveExporter.ncFixPhotoFileName(2, "سیم ارت"))

    val used = mutableSetOf<String>()
    assertEquals("گواهینامه.pdf", FullArchiveExporter.ensureUniqueFileName(used, "گواهینامه.pdf"))
    assertEquals("گواهینامه_۲.pdf", FullArchiveExporter.ensureUniqueFileName(used, "گواهینامه.pdf"))
    assertEquals("گواهینامه_۳.pdf", FullArchiveExporter.ensureUniqueFileName(used, "گواهینامه.pdf"))

    val liveRoot = FullArchiveExporter.liveRootFolderName("پرهام ایمن")
    assertEquals("بایگانی_اسناد_پرهام_ایمن", liveRoot)
    val relPath = FullArchiveExporter.buildOrganizedRelativePath(
      workspaceName = "پرهام ایمن",
      relativeDirSegments = listOf(FullArchiveExporter.DIR_INSPECTION_CASES, FullArchiveExporter.caseFolderName(inspCase), FullArchiveExporter.DIR_CASE_CERTIFICATES),
      fileName = FullArchiveExporter.inspectionCertFileName(inspCase)
    )
    assertEquals(
      "بایگانی_اسناد_پرهام_ایمن/۰۱_پرونده‌های_ارزیابی_ایمنی/P-1404-101_-_پتروشیمی_بندر_امام_-_بازرسی_جرثقیل_سقفی/۰۱_گواهینامه_و_گزارش_فنی/گواهینامه_و_گزارش_ارزیابی_P-1404-101_-_PIP-1404-8821.pdf",
      relPath
    )
  }

  @Test
  fun `strict usage filter hides untagged and other sections unless showAll is checked`() {
    assertTrue(InspectionReportFilter.matchesUsageFilter("hosp", "hosp", showAll = false))
    assertTrue(InspectionReportFilter.matchesUsageFilter("hosp, ind, pwr", "ind", showAll = false))
    assertFalse(InspectionReportFilter.matchesUsageFilter("", "hosp", showAll = false))
    assertFalse(InspectionReportFilter.matchesUsageFilter("fire, sprinkler", "hosp", showAll = false))
    // When showAll is checked or no usage filter is chosen, everything is shown
    assertTrue(InspectionReportFilter.matchesUsageFilter("", "hosp", showAll = true))
    assertTrue(InspectionReportFilter.matchesUsageFilter("fire", "hosp", showAll = true))
    assertTrue(InspectionReportFilter.matchesUsageFilter("", "", showAll = false))
    assertTrue(InspectionReportFilter.matchesUsageFilter("hosp", "", showAll = false))
  }

  @Test
  fun `every usage type across all 8 safety inspection services has comprehensive tests and checklists without duplicate codes`() {
    val templates = DefaultTemplates.defaultServices("ws_test", "uid_test").associateBy { it.code }
    val inspectionCodes = listOf("earthing", "fire", "lifting", "elevator", "pressure", "boilerroom", "electrical", "workatheight")
    var totalUsageCount = 0

    for (code in inspectionCodes) {
      val svc = templates[code]
      assertNotNull("Service $code must exist", svc)
      assertTrue("Service $code must define expanded specFields >= 9 (got ${svc!!.specFields.size})", svc.specFields.size >= 9)
      assertTrue("Service $code subItems (${svc.subItems.size}) must fit Firestore limit <= 100", svc.subItems.size <= 100)
      assertTrue("Service $code tests (${svc.tests.size}) must fit Firestore limit <= 200", svc.tests.size <= 200)
      assertTrue("Service $code sections (${svc.sections.size}) must fit Firestore limit <= 100", svc.sections.size <= 100)
      assertTrue(
        "Service $code default guidance must be non-blank",
        DefaultTemplates.usageGuidanceFor(code, "").isNotBlank()
      )

      val allCodes = svc.sections.flatMap { s -> s.items.map { it.code } }
      val duplicates = allCodes.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
      assertTrue("Service $code has duplicate checklist codes: $duplicates", duplicates.isEmpty())

      val opts = DefaultTemplates.filterOptionsForService(code).filter { it.first.isNotBlank() }
      assertTrue("Service $code should have multiple expanded usage options", opts.size >= 5)

      for ((usageKey, usageLabel) in opts) {
        totalUsageCount++
        assertTrue(
          "Service '$code' usage '$usageKey' ($usageLabel) must have non-blank standard guidance",
          DefaultTemplates.usageGuidanceFor(code, usageKey).isNotBlank()
        )
        val matchingTests = svc.tests.filter {
          InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, usageKey, showAll = false)
        }
        val matchingSections = svc.sections.filter {
          InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, usageKey, showAll = false)
        }
        val matchingItemsCount = matchingSections.sumOf { it.items.size }
        assertTrue(
          "Service '$code' usage '$usageKey' ($usageLabel) must have at least 10 matching tests (got ${matchingTests.size})",
          matchingTests.size >= 10
        )
        assertTrue(
          "Service '$code' usage '$usageKey' ($usageLabel) must have at least 2 matching checklist sections",
          matchingSections.size >= 2
        )
        assertTrue(
          "Service '$code' usage '$usageKey' ($usageLabel) must have at least 20 matching checklist items (got $matchingItemsCount)",
          matchingItemsCount >= 20
        )
      }
    }
    assertEquals(64, totalUsageCount)

    // Verify earthing expanded usage options & rich spec fields match reference + enhancements
    val earthing = templates["earthing"]!!
    val earthingUsageKeys = DefaultTemplates.filterOptionsForService("earthing").map { it.first }.toSet()
    assertTrue(earthingUsageKeys.containsAll(listOf("temp", "term", "res", "mine", "hosp", "proc", "pwr")))
    assertEquals(26, earthing.specFields.size)
    assertEquals(10, templates["boilerroom"]!!.specFields.size)
    assertEquals(12, templates["electrical"]!!.specFields.size)
    assertEquals(12, templates["workatheight"]!!.specFields.size)

    // Verify training service template was left completely untouched
    val training = templates["training"]
    assertNotNull(training)
    assertEquals(2, training!!.tests.size)
    assertEquals(1, training.sections.size)
    assertEquals(3, training.sections.first().items.size)
  }

  @Test
  fun `runtime template resolution recovers flattened customDefined and stale Firestore templates without losing custom tariffs or training`() {
    val stdDefaults = DefaultTemplates.defaultServices("ws1", "u1").associateBy { it.code }
    val stdElectrical = stdDefaults["electrical"]!!
    assertFalse(DefaultTemplates.inspectionServiceIsOutdated(stdElectrical, stdElectrical))

    // Simulate legacy Form-Builder edit on earthing: customDefined=true, tariff changed,
    // all sections flattened into 1 unfiltered section + 1 custom item + 1 custom test + custom title
    val customFlattenedEarthing = ServiceTemplate(
      id = "legacy_random_doc_id",
      workspaceId = "ws1",
      code = "earthing",
      name = "ارتینگ سفارشی شرکت",
      subItems = listOf(ServiceSubItem("تعرفه اختصاصی ارتینگ", 32_000_000.0)),
      specFields = listOf(SpecFieldDef("customSpec", "مشخصه سفارشی کارگاه", "text")),
      tests = listOf(
        TestTemplateDef("تست مقاومت سفارشی خط تولید", "Ω", "<=", "1.5", "")
      ),
      sections = listOf(
        ChecklistSectionDef(
          title = "چک‌لیست تخصصی ارتینگ",
          equipTypeFilter = "",
          items = listOf(
            ChecklistItemDef("C-CUSTOM-1", "بررسی ارت ربات خطوط مونتاژ", "IEC 60204")
          )
        )
      ),
      customDefined = true
    )

    assertTrue(DefaultTemplates.inspectionServiceIsOutdated(customFlattenedEarthing, stdDefaults["earthing"]!!))

    // Custom training template must remain untouched
    val customTraining = ServiceTemplate(
      id = "svc_training",
      workspaceId = "ws1",
      code = "training",
      name = "دوره HSE ویژه",
      category = CostCenter.TRAINING.name,
      subItems = listOf(ServiceSubItem("شهریه مصوب", 40_000_000.0)),
      tests = listOf(TestTemplateDef("نمره نهایی", "نمره", ">=", "80", "")),
      sections = listOf(ChecklistSectionDef("بخش آموزش", "", listOf(ChecklistItemDef("tr_x", "حضور کامل", "HSE")))),
      customDefined = true
    )

    val merged = DefaultTemplates.mergeWithInspectionDefaults(
      services = listOf(customFlattenedEarthing, customTraining),
      workspaceId = "ws1",
      uid = "u1"
    )

    // All 9 default services are present (including missing fire/lifting/pressure/etc.)
    assertEquals(9, merged.size)
    val resolvedEarthing = merged.first { it.code == "earthing" }
    assertEquals("legacy_random_doc_id", resolvedEarthing.id)
    assertEquals("ارتینگ سفارشی شرکت", resolvedEarthing.name)
    assertEquals(32_000_000.0, resolvedEarthing.subItems.first().price, 0.01)
    // Expanded specFields + customSpec preserved
    assertEquals(27, resolvedEarthing.specFields.size)
    assertTrue(resolvedEarthing.specFields.any { it.key == "customSpec" })
    // Standard filtered tests + custom test preserved
    assertTrue(resolvedEarthing.tests.size > stdDefaults["earthing"]!!.tests.size)
    assertTrue(resolvedEarthing.tests.any { it.label == "تست مقاومت سفارشی خط تولید" })
    // Standard multi-section usage filters + custom item section preserved
    assertTrue(resolvedEarthing.sections.any { it.equipTypeFilter.contains("hosp") })
    assertTrue(resolvedEarthing.sections.flatMap { it.items }.any { it.code == "C-CUSTOM-1" })
    assertFalse(DefaultTemplates.inspectionServiceIsOutdated(resolvedEarthing, stdDefaults["earthing"]!!))

    // Training stayed completely custom as edited
    val resolvedTraining = merged.first { it.code == "training" }
    assertEquals("دوره HSE ویژه", resolvedTraining.name)
    assertEquals(1, resolvedTraining.tests.size)
    assertEquals("tr_x", resolvedTraining.sections.first().items.first().code)
  }

  @Test
  fun `elevator and escalator template uses latest INSO standards, expanded tests, and atomic checklists`() {
    val allDefs = DefaultTemplates.defaultServices("ws_elev", "u_elev")
    val elevator = allDefs.first { it.code == "elevator" }
    assertEquals(15, elevator.specFields.size)
    assertTrue(elevator.specFields.any { it.key == "appliedStandard" && it.options.any { opt -> opt.contains("INSO 6303-20") } })
    assertTrue(elevator.specFields.any { it.key == "appliedStandard" && it.options.any { opt -> opt.contains("پیوست ث") } })
    assertTrue(elevator.specFields.any { it.key == "inspectionKind" })
    assertTrue(elevator.specFields.any { it.key == "trackingNoInso" })

    assertEquals(81, elevator.tests.size)
    assertTrue(elevator.tests.any { it.label.contains("UCM") && it.defaultLimit == "1200" })
    assertTrue(elevator.tests.any { it.label.contains("ACOP") })
    assertTrue(elevator.tests.any { it.label.contains("INSO 22517") })
    assertTrue(elevator.tests.any { it.label.contains("INSO 12961") })
    assertTrue(elevator.tests.any { it.label.contains("INSO 6303-3") })
    assertTrue(elevator.tests.any { it.label.contains("پیوست ث") && it.label.contains("6303-1") })

    assertEquals(18, elevator.sections.size)
    val allChecklistItems = elevator.sections.flatMap { it.items }
    assertEquals(159, allChecklistItems.size)
    assertTrue(allChecklistItems.all { it.text.isNotBlank() && it.standardRef.isNotBlank() })
    assertTrue(allChecklistItems.any { it.standardRef.contains("INSO 13836-1") })
    assertTrue(allChecklistItems.any { it.standardRef.contains("INSO 6303-20") })
    assertTrue(allChecklistItems.any { it.standardRef.contains("پیوست ث") })

    // Verify ZERO duplicate test labels, checklist item codes, or checklist item texts across ALL built-in services
    allDefs.filter { it.code in DefaultTemplates.inspectionServiceCodes() }.forEach { svc ->
      val testKeys = svc.tests.map { InspectionReportFilter.normalizeLabelKey(it.label) }
      assertEquals("Duplicate test labels in ${svc.code}", testKeys.size, testKeys.toSet().size)
      val items = svc.sections.flatMap { it.items }
      assertEquals("Duplicate item codes in ${svc.code}", items.size, items.map { it.code }.toSet().size)
      val itemTexts = items.map { InspectionReportFilter.normalizeLabelKey(it.text) }
      assertEquals("Duplicate item texts in ${svc.code}", itemTexts.size, itemTexts.toSet().size)
    }

    val elevOptions = DefaultTemplates.filterOptionsForService("elevator").filter { it.first.isNotBlank() }
    assertEquals(12, elevOptions.size)
    for ((usageKey, _) in elevOptions) {
      val testsCount = elevator.tests.count { InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, usageKey, false) }
      val itemsCount = elevator.sections
        .filter { InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, usageKey, false) }
        .sumOf { it.items.size }
      assertTrue("Elevator usage '$usageKey' tests must be >= 18 (got $testsCount)", testsCount >= 18)
      assertTrue("Elevator usage '$usageKey' atomic items must be >= 30 (got $itemsCount)", itemsCount >= 30)
      assertTrue(DefaultTemplates.usageGuidanceFor("elevator", usageKey).contains("INSO"))
    }

    // Periodic traction loads INSO 6303-1 Appendix Th (پیوست ث) and excludes INSO 6303-20 initial construction requirements
    val periodicTractionTests = elevator.tests.filter {
      InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, "traction_periodic", false)
    }
    val periodicTractionSections = elevator.sections.filter {
      InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, "traction_periodic", false)
    }
    assertTrue(periodicTractionTests.any { it.label.contains("پیوست ث INSO 6303-1") && it.label.contains("کابین خالی") })
    assertTrue(periodicTractionTests.any { it.label.contains("۵۰") || it.defaultLimit == "50" })
    assertFalse(periodicTractionTests.any { it.label.contains("UCM - INSO 6303-20") })
    assertFalse(periodicTractionTests.any { it.label.contains("ACOP - INSO 6303-20") })
    assertFalse(periodicTractionTests.any { it.label.contains("Headroom") })
    assertTrue(periodicTractionSections.any { it.title.startsWith("۸.") && it.title.contains("پیوست ث") })
    assertTrue(periodicTractionSections.any { it.title.startsWith("۸-ب.") && it.title.contains("پیوست ث") })
    assertFalse(periodicTractionSections.any { it.title.startsWith("۲-ب.") || it.title.startsWith("۶-ب.") || it.title.startsWith("۷-ب.") })

    // Periodic hydraulic & escalator load their dedicated periodic sections
    val periodicHydSections = elevator.sections.filter {
      InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, "hydraulic_periodic", false)
    }
    assertTrue(periodicHydSections.any { it.title.startsWith("۸-ج.") && it.title.contains("6303-2") })
    val periodicEscSections = elevator.sections.filter {
      InspectionReportFilter.matchesUsageFilter(it.equipTypeFilter, "escalator_periodic", false)
    }
    assertTrue(periodicEscSections.any { it.title.startsWith("۹-ب.") && it.title.contains("13836-2") })

    // Two-way sync between usage filter and elevator specs
    assertEquals(
      "traction_periodic",
      DefaultTemplates.resolveElevatorFilterForSpecs("traction", "آسانسور کششی (با موتورخانه)", "بازرسی ادواری سالانه")
    )
    assertEquals(
      "mrl",
      DefaultTemplates.resolveElevatorFilterForSpecs("traction_periodic", "آسانسور کششی MRL", "بازرسی اولیه (تأییدیه استاندارد)")
    )
    val syncedPeriodicSpecs = DefaultTemplates.syncElevatorSpecsForFilter("traction_periodic", emptyMap())
    assertEquals("آسانسور کششی (با موتورخانه)", syncedPeriodicSpecs["equipmentType"])
    assertEquals("بازرسی ادواری سالانه", syncedPeriodicSpecs["inspectionKind"])
    assertTrue(syncedPeriodicSpecs["appliedStandard"].orEmpty().contains("6303-1") && syncedPeriodicSpecs["appliedStandard"].orEmpty().contains("پیوست ث"))

    // Custom standard & major modification inspection kind are preserved
    val customSynced = DefaultTemplates.syncElevatorSpecsForFilter(
      "hydraulic_periodic",
      mapOf("inspectionKind" to "بازرسی پس از تعمیرات اساسی", "appliedStandard" to "استاندارد اختصاصی کارخانه")
    )
    assertEquals("بازرسی پس از تعمیرات اساسی", customSynced["inspectionKind"])
    assertEquals("استاندارد اختصاصی کارخانه", customSynced["appliedStandard"])

    val legacyElevator = ServiceTemplate(
      id = "svc_elevator",
      workspaceId = "ws_elev",
      code = "elevator",
      name = "آسانسور و پله‌برقی",
      subItems = listOf(ServiceSubItem("تعرفه قدیم", 29_000_000.0)),
      specFields = listOf(SpecFieldDef("equipmentType", "نوع تجهیز", "sel", listOf("آسانسور کششی"))),
      tests = listOf(TestTemplateDef("تست قدیمی", "mm", "<=", "10", "traction")),
      sections = listOf(
        ChecklistSectionDef("قدیمی", "traction", listOf(ChecklistItemDef("el1", "مورد تجمیعی قدیم", "ISIRI 6303")))
      )
    )
    assertTrue(DefaultTemplates.inspectionServiceIsOutdated(legacyElevator, elevator))
    val upgraded = DefaultTemplates.resolveEffectiveService(legacyElevator, "elevator", "ws_elev", "u_elev")!!
    assertEquals(82, upgraded.tests.size) // 81 INSO + 1 preserved custom test
    assertEquals(29_000_000.0, upgraded.subItems.first().price, 0.01)
    assertFalse(DefaultTemplates.inspectionServiceIsOutdated(upgraded, elevator))
  }

  @Test
  fun `inspection case projectAddress defaults cleanly and preserves project site address`() {
    val blankCase = InspectionCase(caseNo = "P-1404-204")
    assertEquals("", blankCase.projectAddress)

    val original = InspectionCase(
      caseNo = "P-1404-205",
      clientName = "پتروشیمی کارون",
      projectAddress = "ماهشهر، منطقه ویژه اقتصادی، سایت ۲، واحد الفین"
    )
    assertEquals("ماهشهر، منطقه ویژه اقتصادی، سایت ۲، واحد الفین", original.projectAddress)
    val copied = original.copy(stage = 4)
    assertEquals("ماهشهر، منطقه ویژه اقتصادی، سایت ۲، واحد الفین", copied.projectAddress)
  }

  @Test
  fun `live archive status flow and sanitized folder helpers initialize cleanly`() {
    val initialStatus = FullArchiveExporter.liveStatusFlow.value
    assertEquals("", initialStatus.lastSavedDest)
    assertEquals("", initialStatus.lastError)
    assertNull(FullArchiveExporter.pinnedTreeLabelFlow.value)

    assertEquals("مستندات_فنی_ایمنی", FullArchiveExporter.sanitizeSegment("مستندات/فنی: ایمنی*?"))
    assertEquals("۰۱_گواهینامه_و_گزارش_فنی", FullArchiveExporter.DIR_CASE_CERTIFICATES)
    assertEquals(
      "بایگانی_اسناد_پارس/۰۲_دوره‌های_آموزشی_و_گواهینامه‌ها/TRN-101_-_ارتفاع/۰۲_فاکتورها_و_پیش_فاکتورهای_دوره/فاکتور_رسمی_INV-1_-_کارفرما.pdf",
      FullArchiveExporter.buildOrganizedRelativePath(
        workspaceName = "پارس",
        relativeDirSegments = listOf(
          FullArchiveExporter.DIR_TRAINING_COURSES,
          FullArchiveExporter.courseFolderName(TrainingCourse(courseCode = "TRN-101", title = "ارتفاع")),
          FullArchiveExporter.DIR_COURSE_INVOICES
        ),
        fileName = FullArchiveExporter.courseInvoiceFileName("INV-1", "کارفرما", 1)
      )
    )
  }

  @Test
  fun `mother folder resolution reuses saved root folder and prevents duplicate nesting inside existing mother folder`() {
    assertEquals(
      "بایگانی_اسناد_پارس",
      FullArchiveExporter.resolveLiveMotherFolderName(null, "پارس")
    )
    assertEquals(
      "بایگانی_جامع_پارس_۱۴۰۴-۰۱-۲۰",
      FullArchiveExporter.resolveLiveMotherFolderName("بایگانی_جامع_پارس_۱۴۰۴-۰۱-۲۰", "پارس")
    )

    // Already inside an existing archive mother folder (by name or subfolders) -> direct writes (no nested folder)
    assertEquals(
      true to "",
      FullArchiveExporter.resolveSafTargetConfig(
        treeFolderName = "بایگانی_جامع_پارس_۱۴۰۴-۰۱-۲۰",
        hasArchiveSubDirs = false,
        activeRootFolder = "بایگانی_اسناد_پارس"
      )
    )
    assertEquals(
      true to "",
      FullArchiveExporter.resolveSafTargetConfig(
        treeFolderName = "اسناد_مادر_شرکت",
        hasArchiveSubDirs = true,
        activeRootFolder = "بایگانی_اسناد_پارس"
      )
    )
    // Inside a generic container folder (e.g., Documents/ایمنی) -> create active mother folder inside it
    assertEquals(
      false to "بایگانی_اسناد_پارس",
      FullArchiveExporter.resolveSafTargetConfig(
        treeFolderName = "ایمنی",
        hasArchiveSubDirs = false,
        activeRootFolder = "بایگانی_اسناد_پارس"
      )
    )
  }

  @Test
  fun `new case initial payload generated from any expanded service fits Firestore security rule constraints`() {
    val services = DefaultTemplates.defaultServices("ws_1", "uid_admin")
    val validCostCenters = setOf("INSPECTION", "TRAINING", "GENERAL")

    services.forEach { svc ->
      val resolved = DefaultTemplates.resolveEffectiveService(svc, svc.code, "ws_1", "uid_admin") ?: svc
      val initialTests = resolved.tests.take(200).map { t ->
        TestResultItem(
          label = t.label,
          unit = t.unit,
          operator = t.operator,
          limit = t.defaultLimit,
          equipTypeFilter = t.equipTypeFilter
        )
      }
      val c = InspectionCase(
        caseNo = "P-1405-107",
        clientId = "cli_sample_01",
        clientName = "شرکت نمونه ایمنی",
        serviceCode = resolved.code,
        serviceName = resolved.name,
        costCenter = resolved.category,
        stage = 0,
        dateShamsi = "1405/09/09",
        projectAddress = "اهواز، شهرک صنعتی شماره ۲، فاز ۱",
        testResults = initialTests
      )
      assertTrue("${svc.code} costCenter=${c.costCenter}", c.costCenter in validCostCenters)
      assertTrue("${svc.code} tests=${c.testResults.size}", c.testResults.size <= 200)
      assertTrue(c.caseNo.length in 1..60)
      assertTrue(c.clientId.length in 1..128)
      assertTrue(c.clientName.length in 1..200)
      assertTrue(c.serviceCode.length in 1..64)
      assertTrue(c.dateShamsi.length in 1..20)
      assertTrue(c.projectAddress.length <= 500)
    }
  }

  @Test
  fun `downloads fallback is disabled whenever a custom mother folder is pinned`() {
    assertFalse(FullArchiveExporter.shouldWriteDownloadsFallback(hasPinnedTree = true, sdkInt = 34))
    assertFalse(FullArchiveExporter.shouldWriteDownloadsFallback(hasPinnedTree = true, sdkInt = 29))
    assertTrue(FullArchiveExporter.shouldWriteDownloadsFallback(hasPinnedTree = false, sdkInt = 34))
    assertFalse(FullArchiveExporter.shouldWriteDownloadsFallback(hasPinnedTree = false, sdkInt = 28))
  }

  @Test
  fun `staff multi-role normalization and legacy single-role backward compatibility work cleanly`() {
    val legacy = StaffMember(id = "st_1", name = "مهندس رضایی", role = UserRole.INSPECTOR.name)
    assertEquals(listOf(UserRole.INSPECTOR), legacy.roleEnums())
    assertTrue(legacy.hasRole(UserRole.INSPECTOR))
    assertFalse(legacy.hasRole(UserRole.INSTRUCTOR))

    val multi = legacy.withRoles(setOf(UserRole.INSTRUCTOR, UserRole.ADMIN, UserRole.INSPECTOR))
    assertEquals(UserRole.ADMIN.name, multi.role)
    assertEquals(listOf("ADMIN", "INSPECTOR", "INSTRUCTOR"), multi.roles)
    assertTrue(multi.hasRole(UserRole.ADMIN))
    assertTrue(multi.hasRole(UserRole.INSPECTOR))
    assertTrue(multi.hasRole(UserRole.INSTRUCTOR))
    assertFalse(multi.hasRole(UserRole.ACCOUNTANT))
    assertEquals("مدیرعامل • کارشناس • مدرس", multi.rolesLabelFa(compact = true))
  }

  @Test
  fun `workspace rolesForUid resolves all simultaneous roles for multi-role members`() {
    val ws = Workspace(
      id = "ws_1",
      ownerUid = "uid_owner",
      memberUids = listOf("uid_owner", "uid_dual"),
      adminUids = listOf("uid_owner"),
      accountantUids = listOf("uid_dual"),
      inspectorUids = listOf("uid_owner", "uid_dual"),
      instructorUids = listOf("uid_owner")
    )
    assertEquals(
      setOf(UserRole.ADMIN, UserRole.INSPECTOR, UserRole.INSTRUCTOR),
      ws.rolesForUid("uid_owner")
    )
    assertEquals(UserRole.ADMIN, ws.roleForUid("uid_owner"))
    assertEquals(
      setOf(UserRole.ACCOUNTANT, UserRole.INSPECTOR),
      ws.rolesForUid("uid_dual")
    )
    assertEquals(UserRole.ACCOUNTANT, ws.roleForUid("uid_dual"))
  }

  @Test
  fun `staff selector filters active inspectors and instructors with safe fallback`() {
    val ceoDual = StaffMember(
      id = "st_ceo",
      name = "مهندس محمدی",
      active = true
    ).withRoles(setOf(UserRole.ADMIN, UserRole.INSPECTOR))
    val trainer = StaffMember(
      id = "st_teach",
      name = "دکتر کریمی",
      active = true
    ).withRoles(setOf(UserRole.INSTRUCTOR))
    val inactiveInspector = StaffMember(
      id = "st_old",
      name = "بازرس غیرفعال",
      active = false
    ).withRoles(setOf(UserRole.INSPECTOR))
    val all = listOf(ceoDual, trainer, inactiveInspector)

    val caseInspectors = StaffSelector.inspectorsForCases(all)
    assertEquals(listOf("st_ceo"), caseInspectors.map { it.id })

    val preserved = StaffSelector.inspectorsForCases(all, preserveSelectedId = "st_old")
    assertEquals(listOf("st_old", "st_ceo"), preserved.map { it.id })

    val courseInstructors = StaffSelector.instructorsForCourses(all)
    assertEquals(listOf("st_teach"), courseInstructors.map { it.id })

    // Fallback when nobody has INSTRUCTOR role yet
    val fallback = StaffSelector.instructorsForCourses(listOf(ceoDual))
    assertEquals(listOf("st_ceo"), fallback.map { it.id })
  }

  @Test
  fun `deleted staff historical commissions fees and petty cash are preserved in summaries`() {
    val activeStaff = listOf(StaffMember(id = "st_active", name = "همکار فعلی"))
    val cases = listOf(
      InspectionCase(id = "c1", expertId = "st_deleted", expertName = "بازرس سابق", commissionAmount = 2_500_000.0),
      InspectionCase(id = "c2", expertId = "st_active", expertName = "همکار فعلی", commissionAmount = 1_000_000.0)
    )
    val courses = listOf(
      TrainingCourse(id = "crs1", instructorId = "st_deleted", instructorName = "بازرس سابق", instructorFee = 3_000_000.0)
    )
    val petty = listOf(
      PettyCashTx(id = "pc1", staffId = "st_deleted", staffName = "بازرس سابق", txType = PettyCashType.ADVANCE.name, amount = 5_000_000.0, approved = true),
      PettyCashTx(id = "pc2", staffId = "st_deleted", staffName = "بازرس سابق", txType = PettyCashType.EXPENSE.name, amount = 1_500_000.0, approved = true)
    )
    val summaries = StaffSelector.collectDeletedStaffSummaries(activeStaff, cases, courses, petty)
    assertEquals(1, summaries.size)
    val s = summaries.first()
    assertEquals("st_deleted", s.staffId)
    assertEquals("بازرس سابق", s.displayName)
    assertEquals(2_500_000.0, s.inspectionCommission, 0.01)
    assertEquals(3_000_000.0, s.instructorFee, 0.01)
    assertEquals(3_500_000.0, s.pettyCashRemaining, 0.01)
  }

  @Test
  fun `invite code normalization handles persian digits invisible marks dashes and pasted message`() {
    assertEquals("PIP-A1B2C3", WorkspaceRepository.normalizeInviteCode("  pip-a1b2c3  "))
    assertEquals("PIP-123456", WorkspaceRepository.normalizeInviteCode("PIP-۱۲۳۴۵۶"))
    assertEquals("PIP-123ABC", WorkspaceRepository.normalizeInviteCode("pip\u200c\u2013١٢٣abc"))
    assertEquals(
      "PIP-9F8A2C",
      WorkspaceRepository.normalizeInviteCode("کد دعوت جدید ساخته شد: pip-9f8a2c")
    )
    assertEquals("PIP-AB12CD", WorkspaceRepository.normalizeInviteCode("PIP — AB 12 CD"))
    assertEquals("", WorkspaceRepository.normalizeInviteCode("   \u200c  "))
  }

  @Test
  fun `cloud sync retry backoff scales exponentially and caps at 30 seconds`() {
    assertEquals(2_000L, CloudSyncHelper.computeSyncRetryDelayMs(0L))
    assertEquals(4_000L, CloudSyncHelper.computeSyncRetryDelayMs(1L))
    assertEquals(8_000L, CloudSyncHelper.computeSyncRetryDelayMs(2L))
    assertEquals(16_000L, CloudSyncHelper.computeSyncRetryDelayMs(3L))
    assertEquals(30_000L, CloudSyncHelper.computeSyncRetryDelayMs(4L))
    assertEquals(30_000L, CloudSyncHelper.computeSyncRetryDelayMs(25L))
    assertEquals(2_000L, CloudSyncHelper.computeSyncRetryDelayMs(-3L))
  }

  @Test
  fun `summarizeCloudSyncStatus prioritizes checking, errors, pending writes, cache, and synced states`() {
    val unvalidatedVpnNet = NetworkTransportStatus(hasInternet = true, isValidated = false, isVpnActive = true)
    assertTrue(unvalidatedVpnNet.isOnline)
    assertFalse(unvalidatedVpnNet.summaryFa().contains("تایید نشد"))

    val offlineNet = NetworkTransportStatus(hasInternet = false, isValidated = false, isVpnActive = false)
    assertFalse(offlineNet.isOnline)

    val initialChecking = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = emptyMap(),
      queuedOfflineWrite = false,
      isCheckingServer = false,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.CHECKING, initialChecking.kind)

    val synced = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf(
        "cases" to CollectionSyncSnapshot("cases", isFromCache = false, hasPendingWrites = false, lastServerSyncEpochMs = 1_700_000_000_000L)
      ),
      queuedOfflineWrite = false,
      isCheckingServer = false,
      lastProbeLatencyMs = 120L,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.SYNCED, synced.kind)
    assertFalse(synced.hasPendingWrites)
    assertFalse(synced.isFromCache)
    assertEquals(120L, synced.lastProbeLatencyMs)
    assertTrue(synced.lastServerSyncTimeStr.isNotBlank())

    val pendingFromQueue = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf(
        "cases" to CollectionSyncSnapshot("cases", isFromCache = false, hasPendingWrites = false)
      ),
      queuedOfflineWrite = true,
      isCheckingServer = false,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.PENDING_UPLOAD, pendingFromQueue.kind)
    assertTrue(pendingFromQueue.hasPendingWrites)

    val cacheOnly = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf(
        "cases" to CollectionSyncSnapshot("cases", isFromCache = true, hasPendingWrites = false)
      ),
      queuedOfflineWrite = false,
      isCheckingServer = false,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.CACHE_ONLY, cacheOnly.kind)
    assertTrue(cacheOnly.isFromCache)

    // Transient UNAVAILABLE blip on a stream stays non-alarming (PENDING_UPLOAD / CACHE_ONLY)
    val transientUnavailable = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf(
        "cases" to CollectionSyncSnapshot("cases", isFromCache = true, lastError = "ارتباط برقرار نشد", lastErrorCode = "UNAVAILABLE")
      ),
      queuedOfflineWrite = true,
      isCheckingServer = false,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.PENDING_UPLOAD, transientUnavailable.kind)
    assertEquals("UNAVAILABLE", transientUnavailable.lastErrorCode)
    assertEquals(1, transientUnavailable.affectedStreamsCount)

    // Fatal permission error triggers SYNC_ERROR
    val fatalPermError = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf(
        "cases" to CollectionSyncSnapshot("cases", isFromCache = true, lastError = "دسترسی رد شد", lastErrorCode = "PERMISSION_DENIED")
      ),
      queuedOfflineWrite = false,
      isCheckingServer = false,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.SYNC_ERROR, fatalPermError.kind)
    assertEquals("PERMISSION_DENIED", fatalPermError.lastErrorCode)

    val forcedCheck = CloudSyncHelper.summarizeCloudSyncStatus(
      snapshots = mapOf("cases" to CollectionSyncSnapshot("cases", lastError = "خطا", lastErrorCode = "PERMISSION_DENIED")),
      queuedOfflineWrite = true,
      isCheckingServer = true,
      lastProbeLatencyMs = null,
      explicitProbeError = null,
      networkStatus = unvalidatedVpnNet
    )
    assertEquals(CloudSyncKind.CHECKING, forcedCheck.kind)
  }

  @Test
  fun `cloudSyncTracker transitions cleanly across snapshot, offline write, transient error, explicit probe, and recovery`() {
    val tracker = CloudSyncTracker()
    assertEquals(CloudSyncKind.CHECKING, tracker.status.value.kind)

    tracker.reportSnapshot("cases", isFromCache = false, hasPendingWrites = false)
    assertEquals(CloudSyncKind.SYNCED, tracker.status.value.kind)

    tracker.reportQueuedOfflineWrite()
    assertEquals(CloudSyncKind.PENDING_UPLOAD, tracker.status.value.kind)
    assertTrue(tracker.status.value.hasPendingWrites)

    val unavailableErr = IllegalStateException("UNAVAILABLE: network unreachable")
    assertTrue(CloudSyncHelper.isRetryableFirestoreError(unavailableErr))
    assertFalse(CloudSyncHelper.isRetryableFirestoreError(CancellationException("cancelled")))

    // Transient stream error keeps PENDING_UPLOAD without triggering an alarming SYNC_ERROR banner
    tracker.reportStreamError("cases", unavailableErr)
    assertEquals(CloudSyncKind.PENDING_UPLOAD, tracker.status.value.kind)
    assertEquals("UNAVAILABLE", tracker.status.value.lastErrorCode)

    // Explicit manual probe failure reports SYNC_ERROR; successful probe clears it
    tracker.reportProbeResult(CloudProbeResult.NetworkOrVpnBlocked("پاسخی از سرور فایربیس دریافت نشد"))
    assertEquals(CloudSyncKind.SYNC_ERROR, tracker.status.value.kind)
    assertEquals("پاسخی از سرور فایربیس دریافت نشد", tracker.status.value.lastErrorMessage)

    tracker.reportProbeResult(CloudProbeResult.Synced(latencyMs = 85L, pendingFlushed = true))
    assertEquals(CloudSyncKind.SYNCED, tracker.status.value.kind)
    assertFalse(tracker.status.value.hasPendingWrites)
    assertNull(tracker.status.value.lastErrorMessage)
    assertEquals(85L, tracker.status.value.lastProbeLatencyMs)
  }

  @Test
  fun `progress statement BOQ calculations deductions retentions and approval journals balance cleanly`() {
    val existingContracts = listOf(ContractProject(contractCode = "CNT-1405-101"))
    assertEquals("CNT-1405-102", nextContractCode(existingContracts, 1405))

    val contract = ContractProject(
      id = "cnt_1",
      contractCode = "CNT-1405-102",
      title = "پروژه ارتینگ و حفاظت صنعتی پالایشگاه",
      clientId = "cli_1",
      clientName = "پالایشگاه نفت جنوب",
      boqCoefficient = 1.2,
      prepaymentPercent = 10.0,
      performanceRetentionPercent = 10.0,
      insuranceRetentionPercent = 5.0,
      withholdingTaxPercent = 3.0,
      vatSubject = true,
      vatPercent = 10.0,
      boqItems = listOf(
        ContractBoqItem("b1", "01", "اجرای چاه ارت", "حلقه", 10.0, 5_000_000.0)
      ),
      addenda = listOf(
        ContractAddendum("a1", "الحاقیه ۱", "1405/02/10", "افزایش محدوده", 20_000_000.0, "1405/12/20")
      )
    )
    assertEquals(60_000_000.0, contract.boqTotalAmount(), 0.01)
    assertEquals(80_000_000.0, contract.effectiveTotalAmount(), 0.01)
    assertEquals("1405/12/20", contract.effectiveEndDateShamsi())

    val boqLines = listOf(
      StatementBoqLine(
        boqItemId = "b1",
        rowCode = "01",
        description = "اجرای چاه ارت",
        unit = "حلقه",
        contractQty = 10.0,
        unitPrice = 5_000_000.0,
        prevCumulativeQty = 2.0,
        currentPeriodQty = 3.0
      )
    )
    val computed = computeProgressStatementNumbers(
      contract = contract,
      boqLines = boqLines,
      manualGrossAmount = 0.0,
      adjustmentAmount = 2_000_000.0,
      penaltyDeduction = 500_000.0
    )
    // 3 * 5,000,000 * 1.2 = 18,000,000; + 2,000,000 adj = 20,000,000
    assertEquals(18_000_000.0, computed.grossAmount, 0.01)
    assertEquals(12_000_000.0, computed.prevCumulativeGross, 0.01)
    assertEquals(2_000_000.0, computed.vatAmount, 0.01)
    assertEquals(2_000_000.0, computed.prepaymentDeduction, 0.01)
    assertEquals(2_000_000.0, computed.performanceRetention, 0.01)
    assertEquals(1_000_000.0, computed.insuranceRetention, 0.01)
    assertEquals(600_000.0, computed.taxDeduction, 0.01)
    // Net = 20M + 2M VAT - (2M + 2M + 1M + 0.6M + 0.5M) = 15,900,000
    assertEquals(15_900_000.0, computed.netPayable, 0.01)

    val stmt = ProgressStatement(
      id = "ps_1",
      contractId = "cnt_1",
      contractCode = "CNT-1405-102",
      clientName = "پالایشگاه نفت جنوب",
      statementCode = "CNT-1405-102-PS01",
      grossAmount = computed.grossAmount,
      adjustmentAmount = 2_000_000.0,
      vatAmount = computed.vatAmount,
      prepaymentDeduction = computed.prepaymentDeduction,
      performanceRetention = computed.performanceRetention,
      insuranceRetention = computed.insuranceRetention,
      taxDeduction = computed.taxDeduction,
      penaltyDeduction = 500_000.0,
      netPayable = computed.netPayable,
      status = StatementStatus.APPROVED.name
    )
    val approvalLines = buildStatementApprovalJournalLines(stmt)
    val totalDebit = approvalLines.sumOf { it.debit }
    val totalCredit = approvalLines.sumOf { it.credit }
    assertEquals(22_000_000.0, totalDebit, 0.01)
    assertEquals(totalDebit, totalCredit, 0.01)
    assertEquals(2_000_000.0, approvalLines.first { it.accountCode == "1250" }.debit, 0.01)
    assertEquals(1_000_000.0, approvalLines.first { it.accountCode == "1260" }.debit, 0.01)

    val relLines = buildRetentionReleaseJournalLines(stmt, isInsuranceRetention = true, amount = 1_000_000.0, clearanceNo = "MF-9981")
    assertEquals(relLines.sumOf { it.debit }, relLines.sumOf { it.credit }, 0.01)
    assertEquals("1100", relLines[0].accountCode)
    assertEquals("1260", relLines[1].accountCode)
  }

  @Test
  fun `subcontract journal and contract pnl aggregate revenue retentions and costs accurately`() {
    val contract = ContractProject(
      id = "cnt_pnl",
      contractCode = "CNT-1405-200",
      initialAmount = 100_000_000.0
    )
    val stmt = ProgressStatement(
      id = "ps_a",
      contractId = "cnt_pnl",
      grossAmount = 40_000_000.0,
      vatAmount = 4_000_000.0,
      performanceRetention = 4_000_000.0,
      insuranceRetention = 2_000_000.0,
      penaltyDeduction = 500_000.0,
      netPayable = 37_500_000.0,
      paidAmount = 20_000_000.0,
      status = StatementStatus.APPROVED.name
    )
    val subStmt = SubcontractStatement(
      id = "sub_s1",
      contractId = "cnt_pnl",
      contractCode = "CNT-1405-200",
      supplierName = "پیمانکار حفر چاه",
      grossAmount = 15_000_000.0,
      retentionAmount = 1_500_000.0,
      otherDeductions = 0.0,
      netPayable = 13_500_000.0
    )
    val subLines = buildSubcontractStatementJournalLines(subStmt)
    assertEquals(15_000_000.0, subLines.sumOf { it.debit }, 0.01)
    assertEquals(15_000_000.0, subLines.sumOf { it.credit }, 0.01)
    assertEquals(13_500_000.0, subLines.first { it.accountCode == "2250" }.credit, 0.01)

    val purchase = PurchaseInvoice(id = "pur_1", contractId = "cnt_pnl", amount = 5_000_000.0)
    val manualExp = JournalEntry(
      id = "je_exp",
      costCenter = CostCenter.CONTRACTING.name,
      contractId = "cnt_pnl",
      lines = listOf(
        JournalLine("5300", debit = 1_000_000.0),
        JournalLine("1100", credit = 1_000_000.0)
      )
    )
    val pnl = computeContractPnl(
      contract = contract,
      statements = listOf(stmt),
      subcontractStatements = listOf(subStmt),
      purchases = listOf(purchase),
      payrollRuns = emptyList(),
      journals = listOf(manualExp)
    )
    assertEquals(40_000_000.0, pnl.cumulativeApprovedGross, 0.01)
    assertEquals(40.0, pnl.financialProgressPercent, 0.01)
    assertEquals(4_000_000.0, pnl.heldPerformanceRetention, 0.01)
    assertEquals(2_000_000.0, pnl.heldInsuranceRetention, 0.01)
    assertEquals(17_500_000.0, pnl.pendingClientReceivable, 0.01)
    assertEquals(15_000_000.0, pnl.subcontractCosts, 0.01)
    assertEquals(5_000_000.0, pnl.linkedPurchaseCosts, 0.01)
    assertEquals(1_500_000.0, pnl.directContractExpenses, 0.01) // 1M manual + 0.5M penalty
    assertEquals(21_500_000.0, pnl.totalCosts, 0.01)
    assertEquals(18_500_000.0, pnl.netProfit, 0.01)
  }

  @Test
  fun `office letter numbering, payroll SSO and progressive tax calculations, and balanced payroll journals work cleanly`() {
    val letters = listOf(
      OfficeLetter(letterType = LetterType.OUTGOING.name, letterNo = "1405/ص/101"),
      OfficeLetter(letterType = LetterType.INCOMING.name, letterNo = "1405/و/104")
    )
    assertEquals("1405/ص/102", nextOfficeLetterNumber(letters, LetterType.OUTGOING, 1405))
    assertEquals("1405/و/105", nextOfficeLetterNumber(letters, LetterType.INCOMING, 1405))
    assertEquals("MTG-1405-101", nextMinuteNumber(emptyList<MeetingMinutes>(), 1405))

    val staff = StaffMember(
      id = "st_hr1",
      name = "مهندس علیرضا رضایی",
      personnelCode = "P-109",
      baseSalary = 120_000_000.0,
      housingAllowance = 20_000_000.0,
      foodAllowance = 20_000_000.0,
      childAllowance = 10_000_000.0,
      insured = true
    )
    val slip = computePayrollSlip(
      staff = staff,
      workedDays = 30,
      overtimePay = 10_000_000.0,
      missionPay = 5_000_000.0,
      commissionAndTeachingPay = 8_000_000.0,
      settleCommissions = true,
      advanceDeduction = 10_000_000.0
    )
    // gross = 120 + 20 + 20 + 10 + 10 + 5 + 8 = 193,000,000
    assertEquals(193_000_000.0, slip.grossPay, 0.01)
    assertEquals(8_000_000.0, slip.settledCommissionPay, 0.01)
    // insurable = 120 + 20 + 20 + 10 = 170,000,000 -> 7% = 11,900,000 ; 23% = 39,100,000
    assertEquals(11_900_000.0, slip.employeeInsurance, 0.01)
    assertEquals(39_100_000.0, slip.employerInsurance, 0.01)
    // taxable = 193M - 8M settledComm - 11.9M empIns = 173,100,000 -> 10% above 144M = 2,910,000
    assertEquals(2_910_000.0, slip.taxDeduction, 0.01)
    // net = 193M - 11.9M - 2.91M - 10M = 168,190,000
    assertEquals(168_190_000.0, slip.netPayable, 0.01)

    val run = PayrollRun(
      id = "pr_1405_01",
      periodLabel = "1405/01",
      status = PayrollStatus.FINALIZED.name,
      slips = listOf(slip)
    )
    val payrollLines = buildPayrollJournalLines(run, payDirectlyFromBank = false)
    assertEquals(payrollLines.sumOf { it.debit }, payrollLines.sumOf { it.credit }, 0.01)
    assertTrue(payrollLines.sumOf { it.debit } > 0.0)
    assertEquals(168_190_000.0, payrollLines.first { it.accountCode == "2120" }.credit, 0.01)
    assertEquals(8_000_000.0, payrollLines.first { it.accountCode == "2100" }.debit, 0.01)

    val disbLines = buildPayrollDisbursementJournalLines(run)
    assertEquals(168_190_000.0, disbLines.sumOf { it.debit }, 0.01)
    assertEquals(disbLines.sumOf { it.debit }, disbLines.sumOf { it.credit }, 0.01)
  }

  @Test
  fun `six-role workspace resolution and four-cost-center financial summary integrate all modules`() {
    val ws = Workspace(
      id = "ws_erp",
      ownerUid = "uid_ceo",
      memberUids = listOf("uid_ceo", "uid_pm", "uid_hr"),
      adminUids = listOf("uid_ceo"),
      projectManagerUids = listOf("uid_pm"),
      adminOfficerUids = listOf("uid_hr"),
      inspectorUids = listOf("uid_pm")
    )
    assertEquals(setOf(UserRole.PROJECT_MANAGER, UserRole.INSPECTOR), ws.rolesForUid("uid_pm"))
    assertEquals(setOf(UserRole.ADMIN_OFFICER), ws.rolesForUid("uid_hr"))

    val journals = listOf(
      JournalEntry(
        id = "j_cnt",
        costCenter = CostCenter.CONTRACTING.name,
        lines = listOf(
          JournalLine("1200", debit = 85_000_000.0),
          JournalLine("1250", debit = 10_000_000.0),
          JournalLine("1260", debit = 5_000_000.0),
          JournalLine("4300", credit = 100_000_000.0)
        )
      ),
      JournalEntry(
        id = "j_gen",
        costCenter = CostCenter.GENERAL.name,
        lines = listOf(
          JournalLine("5110", debit = 30_000_000.0),
          JournalLine("2120", credit = 30_000_000.0)
        )
      )
    )
    val summary = AccountingRepository.computeFinancialSummary(journals)
    assertEquals(100_000_000.0, summary.contractingRevenue, 0.01)
    assertEquals(30_000_000.0, summary.generalExpenses, 0.01)
    assertEquals(10_000_000.0, summary.performanceRetentionHeld, 0.01)
    assertEquals(5_000_000.0, summary.insuranceRetentionHeld, 0.01)
    assertEquals(30_000_000.0, summary.salariesPayable, 0.01)
    assertEquals(70_000_000.0, summary.netProfit, 0.01)
  }

  @Test
  fun `dual-mode inspection cases and courses roll up into contract P&L without double counting journals`() {
    val contract = ContractProject(
      id = "cnt_dual",
      contractCode = "CNT-1405-505",
      title = "پیمان ارزیابی ایمنی و آموزش کار در ارتفاع",
      serviceDomain = ContractServiceDomain.INSPECTION.name,
      costCenter = CostCenter.INSPECTION.name,
      setadTenderNo = "ST-1405-9988",
      initialAmount = 200_000_000.0
    )
    assertEquals(ContractServiceDomain.INSPECTION, contract.serviceDomainEnum())
    assertEquals(CostCenter.INSPECTION, contract.costCenterEnum())
    assertTrue(contract.setadTenderNo.isNotBlank())

    val linkedCase = InspectionCase(
      id = "case_cnt1",
      caseNo = "P-1405-110",
      contractId = "cnt_dual",
      contractCode = "CNT-1405-505",
      contractTitle = contract.title,
      commissionAmount = 12_000_000.0,
      fieldExpenseAmount = 3_000_000.0
    )
    val normalCase = InspectionCase(
      id = "case_norm",
      caseNo = "P-1405-111",
      commissionAmount = 50_000_000.0
    )
    assertTrue(linkedCase.isContractMode())
    assertFalse(normalCase.isContractMode())

    val linkedCourse = TrainingCourse(
      id = "crs_cnt1",
      courseCode = "TRN-1405-202",
      contractId = "cnt_dual",
      contractCode = "CNT-1405-505",
      contractTitle = contract.title,
      instructorFee = 8_000_000.0,
      courseExpenses = listOf(CourseExpense(title = "پذیرایی", amount = 2_000_000.0))
    )
    val normalCourse = TrainingCourse(id = "crs_norm", courseCode = "TRN-1405-203", instructorFee = 10_000_000.0)
    assertTrue(linkedCourse.isContractMode())
    assertFalse(normalCourse.isContractMode())

    // Auto journals generated by linked case/course share refNo == caseNo/courseCode and must be deduplicated
    val caseCommJournal = JournalEntry(
      id = "j_case_comm",
      refNo = "P-1405-110",
      costCenter = CostCenter.INSPECTION.name,
      contractId = "cnt_dual",
      lines = listOf(JournalLine("5100", debit = 12_000_000.0), JournalLine("2100", credit = 12_000_000.0))
    )
    val courseExpJournal = JournalEntry(
      id = "j_crs_exp",
      refNo = "TRN-1405-202",
      costCenter = CostCenter.INSPECTION.name,
      contractId = "cnt_dual",
      lines = listOf(JournalLine("5100", debit = 2_000_000.0), JournalLine("1100", credit = 2_000_000.0))
    )
    val directMiscJournal = JournalEntry(
      id = "j_cnt_misc",
      refNo = "EXP-99",
      costCenter = CostCenter.INSPECTION.name,
      contractId = "cnt_dual",
      lines = listOf(JournalLine("5300", debit = 4_000_000.0), JournalLine("1100", credit = 4_000_000.0))
    )

    val pnl = computeContractPnl(
      contract = contract,
      statements = emptyList(),
      subcontractStatements = emptyList(),
      purchases = emptyList(),
      payrollRuns = emptyList(),
      journals = listOf(caseCommJournal, courseExpJournal, directMiscJournal),
      linkedCases = listOf(linkedCase, normalCase),
      linkedCourses = listOf(linkedCourse, normalCourse)
    )
    assertEquals(15_000_000.0, pnl.linkedCasesCosts, 0.01)
    assertEquals(10_000_000.0, pnl.linkedCoursesCosts, 0.01)
    assertEquals(4_000_000.0, pnl.directContractExpenses, 0.01)
    assertEquals(29_000_000.0, pnl.totalCosts, 0.01)
  }

  @Test
  fun `9-scope seal layout supports all 9 scopes, third box hit testing, and vertical bounds`() {
    assertEquals(9, DocumentSealScope.entries.size)

    val base = InvoiceSealLayoutConfig.default()
    val stmtScope = base.forScope(DocumentSealScope.PROGRESS_STATEMENT)
      .withUpdated(InvoiceSealElementKey.THIRD_BOX) {
        it.copy(visible = true, x = 0.48f, customText = "امور مالی و ذی‌حسابی")
      }
    val letterScope = base.forScope(DocumentSealScope.OFFICIAL_LETTER)
      .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = 0.36f, y = 0.55f) }
    val updated = base
      .withScope(DocumentSealScope.PROGRESS_STATEMENT, stmtScope)
      .withScope(DocumentSealScope.OFFICIAL_LETTER, letterScope)

    val rtStmt = updated.forScope(DocumentSealScope.PROGRESS_STATEMENT)
    assertTrue(rtStmt.spec(InvoiceSealElementKey.THIRD_BOX).visible)
    assertEquals("امور مالی و ذی‌حسابی", rtStmt.spec(InvoiceSealElementKey.THIRD_BOX).customText)
    assertEquals(0.36f, updated.forScope(DocumentSealScope.OFFICIAL_LETTER).spec(InvoiceSealElementKey.COMPANY_STAMP).x, 0.001f)

    // Hit testing recognizes compact 3-box mode
    assertEquals(
      InvoiceSealElementKey.THIRD_BOX,
      InvoiceSealLayoutConfig.hitTestElement(0.48f, 0.50f, rtStmt)
    )

    // Vertical bounds remain valid with THIRD_BOX enabled
    val (top, bottom) = InvoiceSealRenderer.measureVisibleVerticalBounds(
      config = rtStmt,
      workspace = Workspace(name = "پرهام"),
      isProforma = false,
      useDigitalStamp = true
    )
    assertTrue(bottom > top)
  }

  @Test
  fun `TestResultItem identifier, note, ncSourceKey, and serialization preserve multi-equipment tracking`() {
    val base = TestResultItem(
      label = "تست عملکرد کلید محافظ جان (RCD)",
      unit = "ms",
      operator = "<=",
      limit = "300",
      measured = "340",
      identifier = "RCD-02",
      note = "تابلو طبقات دوم"
    )
    assertEquals("تست عملکرد کلید محافظ جان (RCD) — شناسه: RCD-02", base.displayTitle())
    assertEquals("تست عملکرد کلید محافظ جان (RCD) [شناسه: RCD-02]", base.ncSourceKey())
    assertEquals("مردود", base.evaluate())

    val serialized = base.toMap()
    assertEquals("RCD-02", serialized["identifier"])
    assertEquals("تابلو طبقات دوم", serialized["note"])

    val untagged = base.copy(identifier = "   ")
    assertEquals("تست عملکرد کلید محافظ جان (RCD)", untagged.displayTitle())
    assertEquals("تست عملکرد کلید محافظ جان (RCD)", untagged.ncSourceKey())

    val huge = base.copy(identifier = "A".repeat(250))
    assertTrue(huge.ncSourceKey().length <= 160)
  }

  @Test
  fun `suggestNextEquipmentIdentifier and expandEquipmentIdentifiers handle digits, Persian text, and collisions`() {
    assertEquals("مورد ۲", InspectionReportFilter.suggestNextEquipmentIdentifier("", emptyList()))
    assertEquals(
      "MDP-03",
      InspectionReportFilter.suggestNextEquipmentIdentifier("MDP-01", listOf("MDP-01", "mdp-02"))
    )
    assertEquals(
      "چاه ارت کمکی ۲",
      InspectionReportFilter.suggestNextEquipmentIdentifier("چاه ارت کمکی ۱", listOf("چاه ارت کمکی 1"))
    )
    assertEquals(
      "تابلو فرعی ۲",
      InspectionReportFilter.suggestNextEquipmentIdentifier("تابلو فرعی", emptyList())
    )

    val expandedPanels = InspectionReportFilter.expandEquipmentIdentifiers("تابلو برق", 3, emptyList())
    assertEquals(listOf("تابلو برق ۱", "تابلو برق ۲", "تابلو برق ۳"), expandedPanels)

    val expandedRcd = InspectionReportFilter.expandEquipmentIdentifiers("RCD-01", 3, listOf("RCD-02"))
    assertEquals(listOf("RCD-01", "RCD-03", "RCD-04"), expandedRcd)

    assertEquals(listOf("POST-A"), InspectionReportFilter.expandEquipmentIdentifiers("POST-A", 1, listOf("POST-A")))
  }

  @Test
  fun `mergeTemplateTestsPreservingDuplicates and duplicateTestResultWithNextIdentifier keep multiple units intact`() {
    val existing = listOf(
      TestResultItem(label = "مقاومت چاه ارت", unit = "Ω", operator = "<=", limit = "2", measured = "1.4", identifier = "چاه اصلی"),
      TestResultItem(label = "مقاومت چاه ارت", unit = "Ω", operator = "<=", limit = "2", measured = "1.9", identifier = "چاه ارت کمکی ۱")
    )
    val std = listOf(
      TestTemplateDef(label = "مقاومت چاه ارت", unit = "Ω", operator = "<=", defaultLimit = "2"),
      TestTemplateDef(label = "تست عملکرد کلید محافظ جان (RCD)", unit = "ms", operator = "<=", defaultLimit = "300")
    )

    val merged = InspectionReportFilter.mergeTemplateTestsPreservingDuplicates(existing, std)
    assertEquals(3, merged.size)
    assertEquals("چاه اصلی", merged[0].identifier)
    assertEquals("1.4", merged[0].measured)
    assertEquals("چاه ارت کمکی ۱", merged[1].identifier)
    assertEquals("1.9", merged[1].measured)
    assertEquals("تست عملکرد کلید محافظ جان (RCD)", merged[2].label)

    val duplicated = InspectionReportFilter.duplicateTestResultWithNextIdentifier(merged, 1)
    assertEquals(4, duplicated.size)
    assertEquals("چاه ارت کمکی ۲", duplicated[2].identifier)
    assertEquals("", duplicated[2].measured)
    assertEquals("چاه ارت کمکی ۱", duplicated[1].identifier)
    assertEquals("1.9", duplicated[1].measured)

    val distinctIds = InspectionReportFilter.distinctEvaluatedIdentifiers(duplicated)
    assertEquals(listOf("چاه اصلی", "چاه ارت کمکی ۱", "چاه ارت کمکی ۲"), distinctIds)

    // Redundant empty duplicates collapse while rows with values/identifiers/notes remain intact
    val dirtyWithEmptyDupes = listOf(
      TestResultItem(label = "مقاومت چاه ارت", unit = "Ω", operator = "<=", limit = "2", measured = "", identifier = ""),
      TestResultItem(label = "مقاومت چاه  ارت", unit = "Ω", operator = "<=", limit = "2", measured = "", identifier = ""),
      TestResultItem(label = "تست عملکرد کلید محافظ جان (RCD)", unit = "ms", operator = "<=", limit = "300", measured = "250", identifier = ""),
      TestResultItem(label = "تست عملکرد کلید محافظ جان (RCD)", unit = "ms", operator = "<=", limit = "300", measured = "280", identifier = "RCD-2")
    )
    val cleaned = InspectionReportFilter.mergeTemplateTestsPreservingDuplicates(dirtyWithEmptyDupes, std)
    assertEquals(3, cleaned.size)
    assertEquals(1, cleaned.count { InspectionReportFilter.normalizeLabelKey(it.label) == "مقاومت چاه ارت" })
    assertEquals(2, cleaned.count { InspectionReportFilter.normalizeLabelKey(it.label) == "تست عملکرد کلید محافظ جان (RCD)" })
  }

  @Test
  fun `thousand separator formatting and input stripping handle integers decimals and persian digits`() {
    assertEquals("۱٬۲۵۰٬۰۰۰ ریال", ShamsiCalendar.formatRial(1_250_000.0))
    assertEquals("-۱٬۲۵۰٬۰۰۰ ریال", ShamsiCalendar.formatRial(-1_250_000.0))
    assertEquals("۰ ریال", ShamsiCalendar.formatRial(0.0))

    assertEquals("۱٬۲۵۰٬۰۰۰", ShamsiCalendar.formatPlainNumber(1_250_000.0))
    assertEquals("۱۲٬۵۰۰.۵", ShamsiCalendar.formatPlainNumber(12_500.5))
    assertEquals("-۱۲٬۵۰۰.۷۵", ShamsiCalendar.formatPlainNumber(-12_500.75))

    assertEquals("12500000", ShamsiCalendar.stripNumericSeparators("12,500,000"))
    assertEquals("۱۲۵۰۰.۵", ShamsiCalendar.stripNumericSeparators("۱۲٬۵۰۰.۵"))
    assertEquals(12_500_000.0, ShamsiCalendar.parseAmount("12,500,000"), 0.01)
    assertEquals(12_500.5, ShamsiCalendar.parseAmount("۱۲٬۵۰۰٫۵"), 0.01)
  }

  @Test
  fun `resolveSingleActiveWorkspace selects deterministically by activeWorkspaceId, adminLock, and timestamps`() {
    val wsOld = Workspace(
      id = "ws_a",
      name = "قدیمی",
      createdAt = com.google.firebase.Timestamp(100L, 0),
      updatedAt = com.google.firebase.Timestamp(200L, 0)
    )
    val wsNew = Workspace(
      id = "ws_b",
      name = "جدید",
      createdAt = com.google.firebase.Timestamp(300L, 0),
      updatedAt = com.google.firebase.Timestamp(500L, 0)
    )
    val wsLock = Workspace(
      id = "ws_c",
      name = "قفل",
      createdAt = com.google.firebase.Timestamp(150L, 0),
      updatedAt = com.google.firebase.Timestamp(250L, 0)
    )
    val all = listOf(wsOld, wsNew, wsLock)

    // Priority 1: saved activeWorkspaceId
    assertEquals(
      "ws_a",
      com.example.viewmodel.SessionViewModel.resolveSingleActiveWorkspace(all, "ws_a", "ws_c")?.id
    )
    // Priority 2: adminLock workspaceId when activeWorkspaceId missing or invalid
    assertEquals(
      "ws_c",
      com.example.viewmodel.SessionViewModel.resolveSingleActiveWorkspace(all, "", "ws_c")?.id
    )
    assertEquals(
      "ws_c",
      com.example.viewmodel.SessionViewModel.resolveSingleActiveWorkspace(all, "ws_deleted", "ws_c")?.id
    )
    // Priority 3: newest updatedAt, then createdAt
    assertEquals(
      "ws_b",
      com.example.viewmodel.SessionViewModel.resolveSingleActiveWorkspace(all, "", "")?.id
    )
    assertNull(
      com.example.viewmodel.SessionViewModel.resolveSingleActiveWorkspace(emptyList(), "ws_a", "ws_c")
    )
  }

  @Test
  fun `safety certificate sidebar width matches header height, footer contact text, and logo normalization behave accurately`() {
    assertEquals(
      com.example.util.PdfGenerator.REPORT_HEADER_HEIGHT_PT,
      com.example.util.PdfGenerator.REPORT_SIDEBAR_WIDTH_PT,
      0.01f
    )
    assertEquals(68f, com.example.util.PdfGenerator.REPORT_SIDEBAR_WIDTH_PT, 0.01f)
    assertEquals(24f, com.example.util.PdfGenerator.REPORT_SIDEBAR_MM, 0.01f)

    val ws = Workspace(
      name = "پرهام ایمن پرداز جنوب",
      addr = "اهواز، کیانپارس، خیابان ۲ غربی",
      phone = "061-33334444",
      web = "https://pipj.ir",
      examPortalBaseUrl = "https://oysey1004-lab.github.io/pipj/",
      reportSidebarLogos = (1..15).map { "  logo_$it  " } + listOf("", "   ")
    )
    val footer = com.example.util.PdfGenerator.formatInspectionReportFooter(ws)
    assertTrue(footer.contains("اهواز، کیانپارس، خیابان ۲ غربی"))
    assertTrue(footer.contains("061-33334444"))
    assertTrue(footer.contains("https://pipj.ir"))
    assertFalse(footer.contains("پرهام ایمن پرداز جنوب"))
    assertFalse(footer.contains("کد رهگیری"))

    val fallbackFooter = ws.copy(web = "").reportFooterContactText()
    assertTrue(fallbackFooter.contains("https://oysey1004-lab.github.io/pipj/"))

    val cleanLogos = ws.normalizedReportSidebarLogos()
    assertEquals(Workspace.MAX_REPORT_SIDEBAR_LOGOS, cleanLogos.size)
    assertEquals("logo_1", cleanLogos.first())
    assertEquals("logo_12", cleanLogos.last())
  }

  @Test
  fun `unified inspection slots resolve dynamically across 1 to 4 signatures and respect stamp attachment bounds`() {
    val cfg = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT)
    assertEquals(InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES, cfg.stampAttachment)
    assertFalse(cfg.alwaysShowClientSlot)
    assertFalse(cfg.includeDirectorSig)

    val emptyWs = Workspace(name = "پرهام ایمن پرداز جنوب")
    // Default inspection config enables Inspector + Tech Director + Client unified compartments
    val defaultSlots = cfg.resolveUnifiedInspectionSlots(workspace = emptyWs, isEditorPreview = false)
    assertEquals(listOf("INSPECTOR", "TECH_DIRECTOR", "CLIENT"), defaultSlots.map { it.key })

    // Hiding THIRD_BOX & CLIENT_BOX frames narrows down to 1 slot (Inspector only)
    val oneSlotCfg = cfg
      .withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(visible = false) }
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(visible = false) }
    val oneSlots = oneSlotCfg.resolveUnifiedInspectionSlots(workspace = emptyWs, isEditorPreview = false)
    assertEquals(listOf("INSPECTOR"), oneSlots.map { it.key })

    // Inspector + Tech Director (client frame hidden) -> 2 slots
    val techWs = emptyWs.copy(techDirectorSignatureBase64 = "ZmFrZV90ZWNo", directorSignatureBase64 = "ZmFrZV9kaXI=")
    val twoSlotCfg = cfg.withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(visible = false) }
    val twoSlots = twoSlotCfg.resolveUnifiedInspectionSlots(
      workspace = techWs,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6",
      isEditorPreview = false
    )
    assertEquals(listOf("INSPECTOR", "TECH_DIRECTOR"), twoSlots.map { it.key })

    // Inspector + Tech Director + Client -> 3 slots
    val threeSlots = cfg.resolveUnifiedInspectionSlots(
      workspace = techWs,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6",
      clientStrokeData = "0.2,0.3;0.7,0.8",
      isEditorPreview = false
    )
    assertEquals(listOf("INSPECTOR", "TECH_DIRECTOR", "CLIENT"), threeSlots.map { it.key })

    // Enabling includeDirectorSig -> 4 slots
    val fourCfg = cfg.copy(includeDirectorSig = true)
    val fourSlots = fourCfg.resolveUnifiedInspectionSlots(
      workspace = techWs,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6",
      clientStrokeData = "0.2,0.3;0.7,0.8",
      isEditorPreview = false
    )
    assertEquals(listOf("INSPECTOR", "TECH_DIRECTOR", "DIRECTOR", "CLIENT"), fourSlots.map { it.key })

    // Bounds check: CERTIFICATE attachment excludes footer stamp overhang
    val certAttachedCfg = cfg.copy(
      stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE
    ).withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = 0.50f, y = 0.90f, scale = 1.4f, visible = true) }
    val (sigTop, sigBottom) = InvoiceSealRenderer.measureUnifiedInspectionBounds(
      config = certAttachedCfg.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES),
      workspace = techWs,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6"
    )
    val (certTop, certBottom) = InvoiceSealRenderer.measureUnifiedInspectionBounds(
      config = certAttachedCfg,
      workspace = techWs,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6"
    )
    assertTrue(sigBottom > certBottom)
    assertEquals(InvoiceSealRenderer.UNIFIED_BOX_TOP, certTop, 0.01f)
    assertEquals(InvoiceSealRenderer.UNIFIED_BOX_BOTTOM, certBottom, 0.01f)
    assertTrue(sigTop <= certTop)
  }

  @Test
  fun `sigScale and unifiedBoxScale propagate independently per role without coupling to box size`() {
    val ws = Workspace(name = "پرهام ایمن پرداز جنوب", techDirectorSignatureBase64 = "dGVjaA==", directorSignatureBase64 = "ZGly")
    val base = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT)
      .copy(unifiedBoxScale = 1.55f, includeDirectorSig = true)
      .withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(scale = 1.85f, sigScale = 0.65f) }
      .withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(scale = 0.70f, sigScale = 1.45f) }
      .withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(scale = 1.30f) }
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(scale = 1.60f, sigScale = 0.80f) }

    val slots = base.resolveUnifiedInspectionSlots(
      workspace = ws,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6",
      clientStrokeData = "0.2,0.3;0.8,0.8",
      isEditorPreview = false
    )
    assertEquals(listOf("INSPECTOR", "TECH_DIRECTOR", "DIRECTOR", "CLIENT"), slots.map { it.key })
    assertEquals(0.65f, slots[0].sigScale, 0.002f)
    assertEquals(1.45f, slots[1].sigScale, 0.002f)
    assertEquals(1.30f, slots[2].sigScale, 0.002f)
    assertEquals(0.80f, slots[3].sigScale, 0.002f)

    // measureUnifiedInspectionBounds increases when unifiedBoxScale increases
    val smallBounds = InvoiceSealRenderer.measureUnifiedInspectionBounds(
      config = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT).copy(unifiedBoxScale = 0.75f, stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE),
      workspace = ws,
      useDigitalStamp = true
    )
    val largeBounds = InvoiceSealRenderer.measureUnifiedInspectionBounds(
      config = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT).copy(unifiedBoxScale = 1.60f, stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE),
      workspace = ws,
      useDigitalStamp = true
    )
    assertTrue((largeBounds.second - largeBounds.first) > (smallBounds.second - smallBounds.first) + 40f)
  }

  @Test
  fun `manual test evaluation normalization, cleared values, Blackout alias dedupe, and checklist normalization`() {
    // Manual PASS normalization & evaluation (never falls back to measured or stale status)
    val manualPass = TestResultItem(
      label = "تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)",
      operator = "manual",
      limit = "عملکرد کامل",
      measured = "مردود",
      manualResult = "قبول"
    )
    assertTrue(manualPass.hasEnteredValue())
    assertEquals("قبول", manualPass.evaluate())
    assertEquals("قبول", InspectionReportFilter.normalizeManualResult("PASS"))
    assertEquals("مردود", InspectionReportFilter.normalizeManualResult("نامنطبق"))
    assertEquals("عدم شمول", InspectionReportFilter.normalizeManualResult("N/A"))

    // Clearing manualResult ensures evaluate() is blank even if measured previously held "مردود"
    val clearedManual = manualPass.copy(manualResult = "")
    assertFalse(clearedManual.hasEnteredValue())
    assertEquals("", clearedManual.evaluate())

    // Clearing numeric measured ensures evaluate() is blank even if manualResult previously held "مردود"
    val clearedNumeric = TestResultItem(
      label = "مقاومت عایق",
      operator = ">=",
      limit = "1",
      measured = "   ",
      manualResult = "مردود"
    )
    assertFalse(clearedNumeric.hasEnteredValue())
    assertEquals("", clearedNumeric.evaluate())

    // Legacy "Blackout" alias merges into canonical template without leaving a ghost duplicate row
    val legacyLabel = "تست نجات اضطراری (Blackout / UPS / چرخ دستی / شیر دستی)"
    val canonicalLabel = "تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)"
    assertEquals(canonicalLabel, InspectionReportFilter.canonicalLabel(legacyLabel))

    val merged = InspectionReportFilter.mergeTemplateTestsPreservingDuplicates(
      sourceList = listOf(
        TestResultItem(label = legacyLabel, operator = "manual", manualResult = "PASS"),
        TestResultItem(label = canonicalLabel, operator = "manual", manualResult = "")
      ),
      stdTests = listOf(
        TestTemplateDef(label = canonicalLabel, operator = "manual", defaultLimit = "عملکرد کامل", equipTypeFilter = "traction")
      )
    )
    assertEquals(1, merged.size)
    assertEquals(canonicalLabel, merged[0].label)
    assertEquals("قبول", merged[0].manualResult)
    assertEquals("قبول", merged[0].evaluate())

    // Legacy checklist codes normalize to Persian labels cleanly
    assertEquals("منطبق", InspectionReportFilter.normalizeChecklistAnswer("PASS"))
    assertEquals("نامنطبق", InspectionReportFilter.normalizeChecklistAnswer("FAIL"))
    assertEquals("عدم شمول", InspectionReportFilter.normalizeChecklistAnswer("NA"))
  }

  @Test
  fun `inspection case itemized expenses feed effective totals and contract pnl`() {
    val legacyOnlyCase = InspectionCase(
      id = "c_leg",
      commissionAmount = 4_000_000.0,
      fieldExpenseAmount = 1_200_000.0,
      caseExpenses = emptyList()
    )
    assertEquals(1_200_000.0, legacyOnlyCase.effectiveFieldExpenses(), 0.01)
    assertEquals(5_200_000.0, legacyOnlyCase.totalProjectCosts(), 0.01)

    val itemizedCase = InspectionCase(
      id = "c_item",
      contractId = "ct_1",
      caseNo = "P-1404-20",
      commissionAmount = 8_500_000.0,
      fieldExpenseAmount = 500_000.0,
      caseExpenses = listOf(
        CaseExpense(id = "e1", title = "ایاب و ذهاب", amount = 900_000.0, dateShamsi = "1404/10/01"),
        CaseExpense(id = "e2", title = "تجهیزات مصرفی", amount = 600_000.0, dateShamsi = "1404/10/02")
      )
    )
    assertEquals(1_500_000.0, itemizedCase.effectiveFieldExpenses(), 0.01)
    assertEquals(10_000_000.0, itemizedCase.totalProjectCosts(), 0.01)

    val contract = ContractProject(id = "ct_1", initialAmount = 50_000_000.0)
    val pnl = computeContractPnl(
      contract = contract,
      statements = listOf(
        ProgressStatement(
          id = "st_1",
          contractId = "ct_1",
          status = StatementStatus.APPROVED.name,
          grossAmount = 40_000_000.0,
          netPayable = 40_000_000.0,
          paidAmount = 40_000_000.0
        )
      ),
      subcontractStatements = emptyList(),
      purchases = emptyList(),
      payrollRuns = emptyList(),
      journals = emptyList(),
      linkedCases = listOf(itemizedCase),
      linkedCourses = emptyList()
    )
    assertEquals(10_000_000.0, pnl.totalCosts, 0.01)
    assertEquals(30_000_000.0, pnl.netProfit, 0.01)
  }

  @Test
  fun `all 9 scopes support unified frame, dual box vs signature toggles, editable auto names, and legacy migration`() {
    val ws = Workspace(
      name = "پرهام ایمن پرداز جنوب",
      directorName = "مهندس رضایی",
      techDirectorName = "مهندس کاظمی",
      directorSignatureBase64 = "ZmFrZV9kaXI=",
      techDirectorSignatureBase64 = "ZmFrZV90ZWNo"
    )

    // All 9 DocumentSealScope defaults resolve unified signature slots cleanly
    DocumentSealScope.entries.forEach { scope ->
      val cfg = InvoiceSealLayoutConfig.defaultForScope(scope)
      val slots = cfg.resolveUnifiedSlots(
        scope = scope,
        workspace = ws,
        sellerSignerNameFallback = if (scope == DocumentSealScope.INSPECTION_REPORT) "مهندس احمدی" else "",
        clientSignerNameFallback = "کارفرمای نمونه"
      )
      assertTrue("Scope ${scope.name} should have at least 1 active unified column", slots.isNotEmpty())
    }

    // Dual toggle: visible = true & showSignature = false renders clean compartment + name with blank signature space for manual wet-ink signing
    val invCfg = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INVOICE)
      .withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(visible = true, showSignature = false) }
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(visible = true, showSignature = true, signerName = "نماینده سفارشی") }

    val autoNames = invCfg.resolveAutoSignerNames(
      scope = DocumentSealScope.INVOICE,
      workspace = ws,
      clientSignerNameFallback = "خریدار الف"
    )
    assertEquals("مهندس رضایی", autoNames.sellerAutoName)
    assertEquals("خریدار الف", autoNames.clientAutoName)

    val slots = invCfg.resolveUnifiedSlots(
      scope = DocumentSealScope.INVOICE,
      workspace = ws,
      clientDigitalSigBase64 = "Y2xpZW50",
      clientSignerNameFallback = "خریدار الف"
    )
    assertEquals(2, slots.size)
    assertFalse(slots[0].showSignature)
    assertEquals("", slots[0].imageBase64)
    assertEquals("مهندس رضایی", slots[0].signerName)
    assertTrue(slots[1].showSignature)
    assertEquals("Y2xpZW50", slots[1].imageBase64)
    assertEquals("نماینده سفارشی", slots[1].signerName)
  }

  @Test
  fun `qr helper normalizes persian digits urls and fallback case tracking codes`() {
    assertEquals("PIP-P-1405-112", com.example.util.QrHelper.normalizeCertDocId("PIP-P-1405-112"))
    assertEquals("PIP-P-1405-112", com.example.util.QrHelper.normalizeCertDocId("pip-p-۱۴۰۵-۱۱۲"))
    assertEquals(
      "PIP-P-1405-112",
      com.example.util.QrHelper.normalizeCertDocId("https://oysey1004-lab.github.io/pipj/?verify=pip-p-1405-112")
    )
    assertEquals(
      "PIP-1405-404",
      com.example.util.QrHelper.normalizeCertDocId("PARHAM-CERT|pip/۱۴۰۵-۴۰۴|P-1405-101")
    )
    val url = com.example.util.QrHelper.buildCertificateVerifyPayload(
      trackingCode = "pip-p-۱۴۰۵-۱۱۲",
      caseOrCourseNo = "P-1405-112"
    )
    assertEquals("https://oysey1004-lab.github.io/pipj/?verify=PIP-P-1405-112", url)
  }

  @Test
  fun `partner withdrawal 3200 preserves balance sheet equation without double negation`() {
    val journals = listOf(
      JournalEntry(
        id = "j1", entryNo = 1, dateShamsi = "1405/01/01", memo = "سرمایه اولیه",
        lines = listOf(
          JournalLine("1100", 2_000_000_000.0, 0.0),
          JournalLine("3100", 0.0, 2_000_000_000.0)
        )
      ),
      JournalEntry(
        id = "j2", entryNo = 2, dateShamsi = "1405/09/25", memo = "برداشت شریک ۱۰۰ میلیون تومان",
        lines = listOf(
          JournalLine("3200", 1_000_000_000.0, 0.0, tafziliId = "st_1", tafziliType = "PARTNER", tafziliName = "شریک الف"),
          JournalLine("1100", 0.0, 1_000_000_000.0)
        )
      )
    )
    val summary = AccountingRepository.computeFinancialSummary(journals)
    assertEquals(1_000_000_000.0, summary.totalAssets, 0.01)
    assertEquals(0.0, summary.totalLiabilities, 0.01)
    assertEquals(1_000_000_000.0, summary.totalEquity, 0.01)
    assertEquals(summary.totalAssets, summary.totalLiabilities + summary.totalEquity, 0.01)
  }

  @Test
  fun `missing case invoice accrual detection matches Panah Sanat Part scenario and settles to zero after repair`() {
    val c108 = InspectionCase(
      id = "c108", caseNo = "P-1405-108", clientId = "cli_panah", clientName = "پناه صنعت پارت",
      serviceName = "ارزیابی ایمنی", costCenter = "INSPECTION", stage = 4,
      netAmount = 440_956_818.0, vatAmount = 44_095_682.0, paidAmount = 485_052_500.0
    )
    val c110 = InspectionCase(
      id = "c110", caseNo = "P-1405-110", clientId = "cli_panah", clientName = "پناه صنعت پارت",
      serviceName = "ارزیابی ایمنی", costCenter = "INSPECTION", stage = 4,
      netAmount = 258_500_000.0, vatAmount = 25_850_000.0, paidAmount = 284_350_000.0
    )
    val c1 = InspectionCase(
      id = "c1", caseNo = "P-1405-1", clientId = "cli_other", clientName = "مشتری دیگر",
      stage = 1, netAmount = 10_000_000.0
    )
    val c10 = InspectionCase(
      id = "c10", caseNo = "P-1405-10", clientId = "cli_other", clientName = "مشتری دیگر",
      stage = 1, netAmount = 20_000_000.0
    )
    val onlyReceipts = listOf(
      JournalEntry(
        id = "j83", entryNo = 83, dateShamsi = "1405/09/25",
        memo = "دریافت وجه بابت پرونده P-1405-108 (واریز بانکی) — پناه صنعت پارت", refNo = "P-1405-108",
        lines = listOf(
          JournalLine("1100", 485_052_500.0, 0.0),
          JournalLine("1200", 0.0, 485_052_500.0, tafziliId = "cli_panah", tafziliType = "CLIENT", tafziliName = "پناه صنعت پارت")
        )
      ),
      JournalEntry(
        id = "j84", entryNo = 84, dateShamsi = "1405/09/25",
        memo = "دریافت وجه بابت پرونده P-1405-110 (واریز بانکی) — پناه صنعت پارت", refNo = "P-1405-110",
        lines = listOf(
          JournalLine("1100", 284_350_000.0, 0.0),
          JournalLine("1200", 0.0, 284_350_000.0, tafziliId = "cli_panah", tafziliType = "CLIENT", tafziliName = "پناه صنعت پارت")
        )
      ),
      // Accrual for P-1405-10 must NOT false-match P-1405-1
      JournalEntry(
        id = "j90", entryNo = 90, dateShamsi = "1405/09/25",
        memo = "تأیید و صدور فاکتور پرونده P-1405-10", refNo = "",
        lines = listOf(
          JournalLine("1200", 20_000_000.0, 0.0),
          JournalLine("4100", 0.0, 20_000_000.0)
        )
      )
    )

    // Before repair: P-1405-108, P-1405-110, and P-1405-1 are flagged; P-1405-10 is not
    val missing = com.example.model.findCasesMissingInvoiceJournal(listOf(c108, c110, c1, c10), onlyReceipts)
    assertEquals(listOf("P-1405-110", "P-1405-108", "P-1405-1"), missing.map { it.caseNo })

    // Reversed invoice is detected as missing again
    val withReversal = onlyReceipts + JournalEntry(
      id = "j91", entryNo = 91, dateShamsi = "1405/09/26", memo = "ابطال فاکتور P-1405-10", refNo = "P-1405-10",
      lines = listOf(
        JournalLine("4100", 20_000_000.0, 0.0),
        JournalLine("1200", 0.0, 20_000_000.0)
      )
    )
    assertFalse(com.example.model.hasActiveCaseInvoiceJournal(withReversal, c10))

    // Client starts at -769,402,500 (creditor)
    val stmtBefore = com.example.model.computeTafziliStatement(onlyReceipts, "cli_panah")
    assertEquals(-769_402_500.0, stmtBefore.last().runningBalance, 0.01)

    // After repairing with buildCaseInvoiceJournalLines, client settles to 0
    val repairedJournals = onlyReceipts + listOf(
      JournalEntry(
        id = "j_fix_108", entryNo = 92, dateShamsi = "1405/09/25",
        memo = "تأیید و صدور فاکتور پرونده P-1405-108", refNo = "P-1405-108",
        lines = com.example.model.buildCaseInvoiceJournalLines(c108, CostCenter.INSPECTION)
      ),
      JournalEntry(
        id = "j_fix_110", entryNo = 93, dateShamsi = "1405/09/25",
        memo = "تأیید و صدور فاکتور پرونده P-1405-110", refNo = "P-1405-110",
        lines = com.example.model.buildCaseInvoiceJournalLines(c110, CostCenter.INSPECTION)
      )
    )
    assertTrue(com.example.model.hasActiveCaseInvoiceJournal(repairedJournals, c108))
    assertTrue(com.example.model.hasActiveCaseInvoiceJournal(repairedJournals, c110))
    val stmtAfter = com.example.model.computeTafziliStatement(repairedJournals, "cli_panah")
    assertEquals(0.0, stmtAfter.last().runningBalance, 0.01)
  }

  @Test
  fun `tafzili statement falls back to legacy staffId and supplierId journal headers`() {
    val journals = listOf(
      JournalEntry(
        id = "j_staff", entryNo = 1, dateShamsi = "1405/09/01", memo = "پرداخت تنخواه قدیمی", staffId = "st_legacy",
        lines = listOf(
          JournalLine("1500", 5_000_000.0, 0.0),
          JournalLine("1100", 0.0, 5_000_000.0)
        )
      ),
      JournalEntry(
        id = "j_sup", entryNo = 2, dateShamsi = "1405/09/02", memo = "خرید قدیمی", supplierId = "sup_legacy",
        lines = listOf(
          JournalLine("5100", 8_000_000.0, 0.0),
          JournalLine("2200", 0.0, 8_000_000.0)
        )
      )
    )
    val staffStmt = com.example.model.computeTafziliStatement(journals, "st_legacy")
    assertEquals(1, staffStmt.size)
    assertEquals(5_000_000.0, staffStmt.first().runningBalance, 0.01)

    val supStmt = com.example.model.computeTafziliStatement(journals, "sup_legacy")
    assertEquals(1, supStmt.size)
    assertEquals(-8_000_000.0, supStmt.first().runningBalance, 0.01)
  }

  @Test
  fun `untagged legacy 1200 invoice accrual journal auto-links to case clientId and settles balance to zero`() {
    val c108 = InspectionCase(
      id = "c108", caseNo = "P-1405-108", clientId = "cli_panah", clientName = "پناه صنعت پارت",
      serviceName = "ارزیابی ایمنی", stage = 4, netAmount = 440_956_818.0, vatAmount = 44_095_682.0, paidAmount = 485_052_500.0
    )
    val journals = listOf(
      // Legacy untagged invoice accrual with Persian digits in memo
      JournalEntry(
        id = "j_legacy_inv", entryNo = 50, dateShamsi = "1405/09/20",
        memo = "صدور فاکتور پرونده P-۱۴۰۵-۱۰۸", refNo = "",
        lines = listOf(
          JournalLine("1200", 485_052_500.0, 0.0),
          JournalLine("4100", 0.0, 440_956_818.0),
          JournalLine("2300", 0.0, 44_095_682.0)
        )
      ),
      // Tagged receipt credit
      JournalEntry(
        id = "j83", entryNo = 83, dateShamsi = "1405/09/25",
        memo = "دریافت وجه پرونده P-1405-108", refNo = "P-1405-108",
        lines = listOf(
          JournalLine("1100", 485_052_500.0, 0.0),
          JournalLine("1200", 0.0, 485_052_500.0, tafziliId = "cli_panah", tafziliType = "CLIENT", tafziliName = "پناه صنعت پارت")
        )
      )
    )
    // Accrual exists -> must NOT ask to post a duplicate invoice journal
    assertTrue(com.example.model.hasActiveCaseInvoiceJournal(journals, c108))
    assertTrue(com.example.model.findCasesMissingInvoiceJournal(listOf(c108), journals).isEmpty())

    // Passing cases links the untagged 1200 debit automatically and settles client to 0
    val ledgers = com.example.model.computeTafziliLedgers(journals = journals, cases = listOf(c108))
    val panah = ledgers.first { it.tafziliId == "cli_panah" }
    assertEquals(0.0, panah.netBalance, 0.01)
    assertEquals(2, panah.movementCount)

    val stmt = com.example.model.computeTafziliStatement(journals = journals, tafziliId = "cli_panah", cases = listOf(c108))
    assertEquals(2, stmt.size)
    assertEquals(0.0, stmt.last().runningBalance, 0.01)
  }
}

package com.example

import android.content.Context
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultTemplates
import com.example.model.CourseAttendee
import com.example.model.CourseExpense
import com.example.model.CoursePartyInvoice
import com.example.model.DocumentSealScope
import com.example.model.ExamQuestion
import com.example.model.InvoiceSealElementKey
import com.example.model.InvoiceSealLayoutConfig
import com.example.model.InspectionCase
import com.example.model.LineItem
import com.example.model.TestResultItem
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.model.computeInvoiceTotals
import com.example.model.distributeAmountExact
import com.example.model.nextCaseSequence
import com.example.model.nextCourseSequence
import com.example.util.ExamMessagingHelper
import com.example.util.InvoiceSealRenderer
import com.example.util.PdfGenerator
import com.example.util.ShamsiCalendar
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("پرهام ایمن پرداز جنوب", appName)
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
  fun `invoice seal layout config roundtrips json with optional visibility and movable coords`() {
    val custom = InvoiceSealLayoutConfig.default()
      .copy(showSealsOnProforma = false, sellerSigSource = "TECH_DIRECTOR")
      .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) {
        it.copy(x = 0.25f, y = 0.80f, scale = 1.4f, visible = false)
      }
      .withUpdated(InvoiceSealElementKey.SELLER_BOX) {
        it.copy(customText = "مهر و تأیید واحد فروش")
      }
    val parsed = InvoiceSealLayoutConfig.fromJson(custom.toJson())
    assertFalse(parsed.showSealsOnProforma)
    assertEquals("TECH_DIRECTOR", parsed.sellerSigSource)
    val stamp = parsed.spec(InvoiceSealElementKey.COMPANY_STAMP)
    assertFalse(stamp.visible)
    assertEquals(0.25f, stamp.x, 0.001f)
    assertEquals(0.80f, stamp.y, 0.001f)
    assertEquals(1.4f, stamp.scale, 0.001f)
    assertEquals("مهر و تأیید واحد فروش", parsed.spec(InvoiceSealElementKey.SELLER_BOX).customText)
  }

  @Test
  fun `9-scope seal layout preserves legacy json and round-trips third box settings cleanly`() {
    assertEquals(9, DocumentSealScope.entries.size)
    val legacyJson = """{"showSealsOnProforma":false,"sellerSigSource":"EXPERT","COMPANY_STAMP":{"x":0.25,"y":0.62,"scale":1.35,"visible":true}}"""
    val parsedLegacy = InvoiceSealLayoutConfig.fromJson(legacyJson)
    assertFalse(parsedLegacy.showSealsOnProforma)
    assertEquals("EXPERT", parsedLegacy.sellerSigSource)
    assertEquals(0.25f, parsedLegacy.spec(InvoiceSealElementKey.COMPANY_STAMP).x, 0.001f)
    assertEquals(
      InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.OFFICIAL_LETTER).spec(InvoiceSealElementKey.COMPANY_STAMP).x,
      parsedLegacy.forScope(DocumentSealScope.OFFICIAL_LETTER).spec(InvoiceSealElementKey.COMPANY_STAMP).x,
      0.001f
    )

    val stmtScope = parsedLegacy.forScope(DocumentSealScope.PROGRESS_STATEMENT)
      .withUpdated(InvoiceSealElementKey.THIRD_BOX) {
        it.copy(visible = true, x = 0.48f, customText = "امور مالی و ذی‌حسابی")
      }
    val letterScope = parsedLegacy.forScope(DocumentSealScope.OFFICIAL_LETTER)
      .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = 0.36f, y = 0.55f) }
    val updated = parsedLegacy
      .withScope(DocumentSealScope.PROGRESS_STATEMENT, stmtScope)
      .withScope(DocumentSealScope.OFFICIAL_LETTER, letterScope)

    val json = updated.toJson()
    assertTrue("Serialized invoiceLayoutJson (${json.length}) must fit Firestore 16KB limit", json.length < 16000)

    val roundTrip = InvoiceSealLayoutConfig.fromJson(json)
    val rtStmt = roundTrip.forScope(DocumentSealScope.PROGRESS_STATEMENT)
    assertTrue(rtStmt.spec(InvoiceSealElementKey.THIRD_BOX).visible)
    assertEquals("امور مالی و ذی‌حسابی", rtStmt.spec(InvoiceSealElementKey.THIRD_BOX).customText)
    assertEquals(0.36f, roundTrip.forScope(DocumentSealScope.OFFICIAL_LETTER).spec(InvoiceSealElementKey.COMPANY_STAMP).x, 0.001f)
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
    // Only finalized invoices count toward effectiveRevenue
    assertEquals(6_000_000.0, multiCourse.effectiveRevenue(), 0.01)
    assertEquals(4_000_000.0, multiCourse.netProfit(), 0.01)
    assertEquals("TRN-INV-TRN-1404-302-3", multiCourse.nextPartyInvoiceNo())
    assertTrue(multiCourse.hasAnyFinalizedOrPaidInvoice())
  }

  @Test
  fun `certificate header-matched sidebar divides vertical slots evenly from top to bottom`() {
    val box = RectF(497f, 104f, 565f, 796f)
    assertTrue(PdfGenerator.computeSidebarSlotRects(box, 0).isEmpty())

    val slots = PdfGenerator.computeSidebarSlotRects(box, 4)
    assertEquals(4, slots.size)
    val expectedHeight = slots[0].height()
    slots.forEachIndexed { idx, r ->
      assertTrue(r.left > box.left && r.right < box.right)
      assertTrue(r.top >= box.top && r.bottom <= box.bottom)
      assertEquals(expectedHeight, r.height(), 0.2f)
      if (idx > 0) {
        assertTrue("Slot $idx should appear below slot ${idx - 1}", r.top > slots[idx - 1].bottom)
      }
    }
  }

  @Test
  fun `certificate header logo drawable decodes with transparent exterior and white scalloped border`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.ic_company_hse_logo_header)
    assertTrue("ic_company_hse_logo_header should decode cleanly", bmp != null && bmp.width > 100 && bmp.height > 100)
    bmp!!
    val cornerPixel = bmp.getPixel(0, 0)
    assertEquals("Outer corner should be transparent", 0, android.graphics.Color.alpha(cornerPixel))
    val borderSample = bmp.getPixel(bmp.width / 2, (bmp.height * 19) / 512)
    assertTrue("Scalloped border should be opaque", android.graphics.Color.alpha(borderSample) > 200)
    assertTrue(
      "Scalloped border should be white (high R/G/B) so it stands out on the blue header",
      android.graphics.Color.red(borderSample) > 235 &&
        android.graphics.Color.green(borderSample) > 235 &&
        android.graphics.Color.blue(borderSample) > 235
    )
    assertEquals(PdfGenerator.REPORT_HEADER_HEIGHT_PT, PdfGenerator.REPORT_SIDEBAR_WIDTH_PT, 0.01f)
  }

  @Test
  fun `unified inspection report stamp attachment and options survive JSON round-trip and render RTL dashed columns`() {
    val inspCfg = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT)
      .copy(
        stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE,
        alwaysShowClientSlot = true,
        includeDirectorSig = true
      )
      .withUpdated(InvoiceSealElementKey.COMPANY_STAMP) { it.copy(x = 0.25f, y = 0.45f, scale = 1.15f, visible = true) }
    val root = InvoiceSealLayoutConfig.default().withScope(DocumentSealScope.INSPECTION_REPORT, inspCfg)
    val reparsed = InvoiceSealLayoutConfig.fromJson(root.toJson()).forScope(DocumentSealScope.INSPECTION_REPORT)

    assertEquals(InvoiceSealLayoutConfig.STAMP_ATTACH_CERTIFICATE, reparsed.stampAttachment)
    assertTrue(reparsed.alwaysShowClientSlot)
    assertTrue(reparsed.includeDirectorSig)
    assertEquals(0.25f, reparsed.spec(InvoiceSealElementKey.COMPANY_STAMP).x, 0.002f)
    assertEquals(0.45f, reparsed.spec(InvoiceSealElementKey.COMPANY_STAMP).y, 0.002f)

    // Verify equal RTL column geometry inside one single unified box
    val box = RectF(
      InvoiceSealRenderer.UNIFIED_BOX_LEFT,
      InvoiceSealRenderer.UNIFIED_BOX_TOP,
      InvoiceSealRenderer.UNIFIED_BOX_RIGHT,
      InvoiceSealRenderer.UNIFIED_BOX_BOTTOM
    )
    val cols3 = InvoiceSealRenderer.computeUnifiedColumnRects(box, 3)
    assertEquals(3, cols3.size)
    assertEquals(box.right, cols3[0].right, 0.01f)
    assertEquals(box.left, cols3[2].left, 0.01f)
    assertEquals(cols3[0].left, cols3[1].right, 0.01f)
    assertEquals(cols3[0].width(), cols3[1].width(), 0.01f)
    assertEquals(cols3[1].width(), cols3[2].width(), 0.01f)

    // Render unified footer, studio composite preview, and certificate QR strip stamp overlay onto Bitmaps
    val ws = Workspace(name = "پرهام ایمن پرداز جنوب", lic = "3006", useDigitalStampOnPdf = true)
    val bmpFooter = android.graphics.Bitmap.createBitmap(560, 200, android.graphics.Bitmap.Config.ARGB_8888)
    val cFooter = android.graphics.Canvas(bmpFooter)
    InvoiceSealRenderer.drawUnifiedInspectionFooter(
      canvas = cFooter,
      tf = android.graphics.Typeface.DEFAULT,
      originX = 10f,
      originY = 10f,
      config = reparsed.copy(stampAttachment = InvoiceSealLayoutConfig.STAMP_ATTACH_SIGNATURES),
      workspace = ws,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.6,0.7",
      clientStrokeData = "0.2,0.3;0.8,0.8"
    )
    InvoiceSealRenderer.drawStampOverlayOnRect(
      canvas = cFooter,
      tf = android.graphics.Typeface.DEFAULT,
      targetRect = RectF(10f, 10f, 540f, 90f),
      config = reparsed,
      workspace = ws,
      useDigitalStamp = true
    )

    val bmpStudio = android.graphics.Bitmap.createBitmap(
      InvoiceSealRenderer.FOOTER_W.toInt(),
      InvoiceSealRenderer.STUDIO_CERT_TOTAL_H.toInt(),
      android.graphics.Bitmap.Config.ARGB_8888
    )
    InvoiceSealRenderer.drawUnifiedInspectionStudioPreview(
      canvas = android.graphics.Canvas(bmpStudio),
      tf = android.graphics.Typeface.DEFAULT,
      config = reparsed,
      workspace = ws,
      useDigitalStamp = true,
      inspectorStrokeData = "0.1,0.2;0.5,0.6"
    )
    assertTrue(bmpFooter.width == 560 && bmpStudio.height == InvoiceSealRenderer.STUDIO_CERT_TOTAL_H.toInt())
  }

  @Test
  fun `centeredSigBox stays constant across outer box sizes and scales cleanly with sigScale`() {
    val smallContainer = RectF(0f, 0f, 200f, 100f)
    val largeContainer = RectF(0f, 0f, 520f, 180f)

    val boxSmallContainer = InvoiceSealRenderer.centeredSigBox(smallContainer, sigScale = 1.0f)
    val boxLargeContainer = InvoiceSealRenderer.centeredSigBox(largeContainer, sigScale = 1.0f)
    assertEquals(InvoiceSealRenderer.BASE_SIG_W, boxSmallContainer.width(), 0.01f)
    assertEquals(InvoiceSealRenderer.BASE_SIG_H, boxSmallContainer.height(), 0.01f)
    assertEquals(boxSmallContainer.width(), boxLargeContainer.width(), 0.01f)
    assertEquals(boxSmallContainer.height(), boxLargeContainer.height(), 0.01f)

    val scaledDown = InvoiceSealRenderer.centeredSigBox(largeContainer, sigScale = 0.6f)
    val scaledUp = InvoiceSealRenderer.centeredSigBox(largeContainer, sigScale = 1.5f)
    assertEquals(InvoiceSealRenderer.BASE_SIG_W * 0.6f, scaledDown.width(), 0.01f)
    assertEquals(InvoiceSealRenderer.BASE_SIG_W * 1.5f, scaledUp.width(), 0.01f)
    assertTrue(scaledUp.height() > scaledDown.height())

    val tinyContainer = RectF(0f, 0f, 90f, 36f)
    val clampedFit = InvoiceSealRenderer.centeredSigBox(tinyContainer, sigScale = 1.6f)
    assertTrue(clampedFit.width() <= tinyContainer.width() + 0.01f)
    assertTrue(clampedFit.height() <= tinyContainer.height() + 0.01f)

    val tallCfg = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT)
      .copy(unifiedBoxScale = 1.60f)
    assertTrue(InvoiceSealRenderer.studioCertTotalHeight(tallCfg) > InvoiceSealRenderer.STUDIO_CERT_TOTAL_H)

    // JSON round-trip & clamping across unified inspection & classic scopes
    val inspCustom = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INSPECTION_REPORT)
      .copy(unifiedBoxScale = 1.55f, includeDirectorSig = true)
      .withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(scale = 1.85f, sigScale = 0.65f) }
      .withUpdated(InvoiceSealElementKey.THIRD_BOX) { it.copy(scale = 0.70f, sigScale = 1.45f) }
      .withUpdated(InvoiceSealElementKey.SELLER_SIG_IMG) { it.copy(scale = 1.30f) }
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(scale = 1.60f, sigScale = 0.80f) }
    val invCustom = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INVOICE)
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(scale = 1.90f, sigScale = 0.55f) }

    val rt = InvoiceSealLayoutConfig.fromJson(
      InvoiceSealLayoutConfig.default()
        .withScope(DocumentSealScope.INSPECTION_REPORT, inspCustom)
        .withScope(DocumentSealScope.INVOICE, invCustom)
        .toJson()
    )
    val rtInsp = rt.forScope(DocumentSealScope.INSPECTION_REPORT)
    assertEquals(1.55f, rtInsp.unifiedBoxScale, 0.002f)
    assertEquals(0.65f, rtInsp.spec(InvoiceSealElementKey.SELLER_BOX).sigScale, 0.002f)
    assertEquals(1.45f, rtInsp.spec(InvoiceSealElementKey.THIRD_BOX).sigScale, 0.002f)
    assertEquals(1.30f, rtInsp.spec(InvoiceSealElementKey.SELLER_SIG_IMG).scale, 0.002f)
    assertEquals(0.80f, rtInsp.spec(InvoiceSealElementKey.CLIENT_BOX).sigScale, 0.002f)
    assertEquals(1.90f, rt.forScope(DocumentSealScope.INVOICE).spec(InvoiceSealElementKey.CLIENT_BOX).scale, 0.002f)
    assertEquals(0.55f, rt.forScope(DocumentSealScope.INVOICE).spec(InvoiceSealElementKey.CLIENT_BOX).sigScale, 0.002f)

    val rtClamped = InvoiceSealLayoutConfig.fromJson(
      inspCustom.copy(unifiedBoxScale = 3.5f)
        .withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(sigScale = 5.0f) }
        .toJson()
    )
    assertEquals(1.65f, rtClamped.unifiedBoxScale, 0.002f)
    assertEquals(2.0f, rtClamped.spec(InvoiceSealElementKey.SELLER_BOX).sigScale, 0.002f)
  }

  @Test
  fun `WatermarkedPhotoHelper decodeBase64Bitmap caches when useCache is true and returns fresh instance when false`() {
    val src = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
    src.eraseColor(android.graphics.Color.BLUE)
    val baos = java.io.ByteArrayOutputStream()
    src.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
    val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)

    val cached1 = com.example.util.WatermarkedPhotoHelper.decodeBase64Bitmap(b64, useCache = true)
    val cached2 = com.example.util.WatermarkedPhotoHelper.decodeBase64Bitmap(b64, useCache = true)
    assertTrue(cached1 != null && cached1 === cached2)

    val uncached = com.example.util.WatermarkedPhotoHelper.decodeBase64Bitmap(b64, useCache = false)
    assertTrue(uncached != null && uncached !== cached1)
    assertNull(com.example.util.WatermarkedPhotoHelper.decodeBase64Bitmap("   "))
  }

  @Test
  fun `inspection report final result colors match status and unified signature box aligns edge-to-edge`() {
    val (failText, failColor) = PdfGenerator.resolveOverallResultDisplayAndColor("عدم انطباق / نیازمند اصلاح")
    assertEquals("عدم انطباق / نیازمند اصلاح", failText)
    assertEquals(android.graphics.Color.rgb(185, 28, 28), failColor)

    val (rawFailText, rawFailColor) = PdfGenerator.resolveOverallResultDisplayAndColor("FAIL")
    assertEquals("عدم انطباق / نیازمند اصلاح", rawFailText)
    assertEquals(android.graphics.Color.rgb(185, 28, 28), rawFailColor)

    val (passText, passColor) = PdfGenerator.resolveOverallResultDisplayAndColor("تأیید و منطبق با استاندارد")
    assertEquals("تأیید و منطبق با استاندارد", passText)
    assertEquals(android.graphics.Color.rgb(4, 120, 87), passColor)

    val (pendingText, pendingColor) = PdfGenerator.resolveOverallResultDisplayAndColor("")
    assertEquals("در حال ارزیابی", pendingText)
    assertNull(pendingColor)

    val exportedBox = InvoiceSealRenderer.unifiedBoxRect(originX = 0f, originY = 0f, unifiedBoxScale = 1f, edgeToEdge = true)
    assertEquals(0f, exportedBox.left, 0.001f)
    assertEquals(InvoiceSealRenderer.FOOTER_W, exportedBox.right, 0.001f)
  }

  @Test
  fun `dual box vs signature toggles, signerName, and legacy migration survive JSON round-trip`() {
    val ws = Workspace(
      name = "پرهام ایمن پرداز جنوب",
      directorName = "مهندس رضایی",
      techDirectorName = "مهندس کاظمی",
      directorSignatureBase64 = "ZmFrZV9kaXI=",
      techDirectorSignatureBase64 = "ZmFrZV90ZWNo"
    )
    val invCfg = InvoiceSealLayoutConfig.defaultForScope(DocumentSealScope.INVOICE)
      .withUpdated(InvoiceSealElementKey.SELLER_BOX) { it.copy(visible = true, showSignature = false) }
      .withUpdated(InvoiceSealElementKey.CLIENT_BOX) { it.copy(visible = true, showSignature = true, signerName = "نماینده سفارشی") }

    val rtInv = InvoiceSealLayoutConfig.fromJson(invCfg.toJson()).forScope(DocumentSealScope.INVOICE)
    val slots = rtInv.resolveUnifiedSlots(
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

    val migrated = InvoiceSealLayoutConfig.fromJson(
      """{"SELLER_BOX":{"x":0.65,"y":0.5,"scale":1.0,"visible":true},"SELLER_SIG_IMG":{"x":0.66,"y":0.54,"scale":1.0,"visible":false}}"""
    )
    assertFalse(migrated.spec(InvoiceSealElementKey.SELLER_BOX).showSignature)
  }

  @Test
  fun `resolveInspectionReportAppendices orders project plan before company license and respects toggles`() {
    val sampleBmp = android.graphics.Bitmap.createBitmap(120, 80, android.graphics.Bitmap.Config.ARGB_8888)
    sampleBmp.eraseColor(android.graphics.Color.rgb(20, 90, 160))
    val baos = java.io.ByteArrayOutputStream()
    sampleBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos)
    val sampleJpegB64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)

    val ws = Workspace(
      name = "پرهام ایمن پرداز جنوب",
      lic = "3006",
      inspectionLicenseImageBase64 = sampleJpegB64,
      includeLicenseInInspectionReport = true
    )
    val caseBase = InspectionCase(
      caseNo = "P-1405-777",
      clientName = "پتروشیمی الف",
      serviceName = "بازرسی ارتینگ",
      overallResult = "تأیید و منطبق با استاندارد",
      projectPlanImageBase64 = sampleJpegB64,
      projectPlanTitle = "نقشه جانمایی چاه ارت",
      includeProjectPlanInReport = true,
      includeCompanyLicenseInReport = true
    )

    val both = PdfGenerator.resolveInspectionReportAppendices(ws, caseBase)
    assertEquals(2, both.size)
    assertEquals("نقشه جانمایی چاه ارت", both[0].heading)
    assertTrue(both[0].subtitle.contains("P-1405-777"))
    assertTrue(both[1].heading.contains("مجوز فعالیت"))
    assertTrue(both[1].subtitle.contains("3006"))

    val decodedPlan = com.example.util.WatermarkedPhotoHelper.decodeBase64Bitmap(both[0].imageBase64, useCache = false)
    assertTrue(decodedPlan != null && decodedPlan.width == 120 && decodedPlan.height == 80)

    val defaultHeading = PdfGenerator.resolveInspectionReportAppendices(ws, caseBase.copy(projectPlanTitle = ""))
    assertEquals("پیوست: نقشه پروژه و پلان اجرایی", defaultHeading[0].heading)

    val planDisabled = PdfGenerator.resolveInspectionReportAppendices(ws, caseBase.copy(includeProjectPlanInReport = false))
    assertEquals(1, planDisabled.size)
    assertTrue(planDisabled[0].heading.contains("مجوز فعالیت"))

    val wsLicDisabled = PdfGenerator.resolveInspectionReportAppendices(ws.copy(includeLicenseInInspectionReport = false), caseBase)
    assertEquals(1, wsLicDisabled.size)
    assertEquals("نقشه جانمایی چاه ارت", wsLicDisabled[0].heading)

    val caseLicDisabled = PdfGenerator.resolveInspectionReportAppendices(ws, caseBase.copy(includeCompanyLicenseInReport = false))
    assertEquals(1, caseLicDisabled.size)
    assertEquals("نقشه جانمایی چاه ارت", caseLicDisabled[0].heading)

    val none = PdfGenerator.resolveInspectionReportAppendices(
      ws.copy(includeLicenseInInspectionReport = false),
      caseBase.copy(includeProjectPlanInReport = false)
    )
    assertTrue(none.isEmpty())
  }

  @Test
  fun `resolveInspectionReportAppendices supports multiple plans and licenses with sortOrder and per-item toggles`() {
    val ws = Workspace(
      name = "پرهام ایمن پرداز جنوب",
      lic = "3006",
      inspectionLicenseImageBase64 = "bGVnYWN5X2xpYw==",
      includeLicenseInInspectionReport = true
    )
    val caseBase = InspectionCase(
      caseNo = "P-1405-888",
      clientName = "فولاد جنوب",
      projectPlanImageBase64 = "bGVnYWN5X3BsYW4=",
      projectPlanTitle = "پلان سایت قدیم",
      includeProjectPlanInReport = true,
      includeCompanyLicenseInReport = true
    )
    val plans = listOf(
      com.example.model.CaseProjectPlan(
        id = "p2",
        title = "نقشه طبقه دوم",
        imageBase64 = "cGxhbjI=",
        sortOrder = 2,
        includeInReport = true
      ),
      com.example.model.CaseProjectPlan(
        id = "p_hidden",
        title = "نقشه پیش‌نویس مخفی",
        imageBase64 = "cGxhbl9oaWRkZW4=",
        sortOrder = 0,
        includeInReport = false
      ),
      com.example.model.CaseProjectPlan(
        id = "p1",
        title = "نقشه طبقه اول",
        imageBase64 = "cGxhbjE=",
        sortOrder = 1,
        includeInReport = true
      )
    )
    val licenses = listOf(
      com.example.model.InspectionLicenseItem(
        id = "l2",
        title = "گواهینامه تایید صلاحیت ۱۷۰۲۰",
        licenseNo = "17020-A",
        imageBase64 = "bGljMg==",
        sortOrder = 2,
        includeInReport = true
      ),
      com.example.model.InspectionLicenseItem(
        id = "l_off",
        title = "مجوز منقضی",
        imageBase64 = "bGljX29mZg==",
        sortOrder = 0,
        includeInReport = false
      ),
      com.example.model.InspectionLicenseItem(
        id = "l1",
        title = "پروانه بازرسی اداره کار",
        licenseNo = "9901",
        imageBase64 = "bGljMQ==",
        sortOrder = 1,
        includeInReport = true
      )
    )

    val pages = PdfGenerator.resolveInspectionReportAppendices(ws, caseBase, null, plans, licenses)
    assertEquals(6, pages.size)
    // 3 plans first: legacy + sortOrder 1 + sortOrder 2
    assertTrue(pages[0].heading.contains("۱") && pages[0].heading.contains("پلان سایت قدیم"))
    assertTrue(pages[1].heading.contains("۲") && pages[1].heading.contains("نقشه طبقه اول"))
    assertTrue(pages[2].heading.contains("۳") && pages[2].heading.contains("نقشه طبقه دوم"))
    // 3 licenses after: legacy + sortOrder 1 + sortOrder 2
    assertTrue(pages[3].heading.contains("۱ از ۳"))
    assertTrue(pages[4].heading.contains("۲ از ۳") && pages[4].heading.contains("اداره کار"))
    assertTrue(pages[4].subtitle.contains("9901"))
    assertTrue(pages[5].heading.contains("۳ از ۳") && pages[5].heading.contains("۱۷۰۲۰"))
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
}


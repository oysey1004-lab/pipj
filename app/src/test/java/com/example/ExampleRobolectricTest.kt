package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.CourseAttendee
import com.example.model.CourseExpense
import com.example.model.LineItem
import com.example.model.TrainingCourse
import com.example.model.computeInvoiceTotals
import com.example.util.ShamsiCalendar
import org.junit.Assert.assertEquals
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
}

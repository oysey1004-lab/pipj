package com.example

import com.example.data.AccountingRepository
import com.example.data.DefaultTemplates
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CostCenter
import com.example.model.FiscalYearConfig
import com.example.model.FixedAsset
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.PayrollRun
import com.example.model.PayrollStatus
import com.example.model.ProgressStatement
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffLoan
import com.example.model.StaffMember
import com.example.model.StatementStatus
import com.example.model.Supplier
import com.example.model.TafziliOpeningBalanceItem
import com.example.model.TafziliParty
import com.example.model.TafziliPartyType
import com.example.model.Workspace
import com.example.model.buildDepreciationJournalLines
import com.example.model.buildMoadianInvoiceRows
import com.example.model.buildOpeningBalanceJournalLines
import com.example.model.buildPayrollDisbursementJournalLines
import com.example.model.buildPayrollJournalLines
import com.example.model.buildQuarterly169Summary
import com.example.model.buildSalaryTaxMonthlyRows
import com.example.model.buildSsoMonthlyRows
import com.example.model.buildStaffLoanGrantJournalLines
import com.example.model.collectUnifiedTafziliOptions
import com.example.model.computeAnnualTaxDossier
import com.example.model.computeAssetAnnualDepreciation
import com.example.model.computeEidiAmount
import com.example.model.computeEidiTax
import com.example.model.computeMultiColumnTrialBalance
import com.example.model.computePartySubLedgers
import com.example.model.computePayrollSlip
import com.example.model.computeSanavatAmount
import com.example.model.computeTafziliLedgers
import com.example.model.computeTafziliStatement
import com.example.model.matchBankStatementRows
import com.example.model.parseBankStatementCsv
import com.example.model.validateTaxCompliance
import com.example.util.TaxComplianceExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.round

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaxComplianceAndPayrollTest {

    private fun assertBalanced(lines: List<JournalLine>) {
        assertTrue("Expected >= 2 journal lines", lines.size >= 2)
        val totalDebit = lines.sumOf { it.debit }
        val totalCredit = lines.sumOf { it.credit }
        assertTrue("Total debit ($totalDebit) should be positive", totalDebit > 0.0)
        assertTrue("Journal not balanced: D=$totalDebit C=$totalCredit", abs(totalDebit - totalCredit) < 1.0)
    }

    @Test
    fun `fiscal config serialization, eidi cap, sanavat, 7x sso ceiling, and staff loan deduction`() {
        val original = FiscalYearConfig(
            fiscalYear = 1405,
            vatPercent = 10.0,
            ssoMinDailyWageRial = 3_463_656.0,
            ssoMaxWageMultiplier = 7.0,
            eidiTaxExemptRial = 144_000_000.0,
            ssoWorkshopCode = "1234567890"
        )
        val parsed = FiscalYearConfig.fromJson(original.toJson())
        assertEquals(1405, parsed.fiscalYear)
        assertEquals(7.0, parsed.ssoMaxWageMultiplier, 0.001)
        assertEquals("1234567890", parsed.ssoWorkshopCode)

        // Eidi capped at 3x monthly minimum wage (3,463,656 * 30 * 3)
        val eidi = computeEidiAmount(200_000_000.0, 12.0, parsed)
        val expectedCap = 3_463_656.0 * 30.0 * 3.0
        assertEquals(expectedCap, eidi, 0.5)
        assertEquals(round((eidi - 144_000_000.0) * 0.10), computeEidiTax(eidi, parsed), 0.5)
        assertEquals(75_000_000.0, computeSanavatAmount(150_000_000.0, 6.0), 0.5)

        val highEarner = StaffMember(
            id = "st_hi",
            name = "مهندس کمالی",
            personnelCode = "101",
            baseSalary = 800_000_000.0,
            housingAllowance = 20_000_000.0,
            foodAllowance = 14_000_000.0,
            childAllowance = 10_000_000.0,
            maritalAllowance = 5_000_000.0,
            insured = true
        )
        val slip = computePayrollSlip(
            staff = highEarner,
            workedDays = 30,
            sanavatPay = 50_000_000.0,
            eidiPay = 244_000_000.0,
            loanInstallmentDeduction = 15_000_000.0,
            loanId = "loan_1",
            fiscalConfig = parsed
        )
        val expectedMaxInsurable = 3_463_656.0 * 7.0 * 30.0
        assertEquals(expectedMaxInsurable, slip.insurableWage, 0.5)
        assertEquals(round(expectedMaxInsurable * 0.07), slip.employeeInsurance, 0.5)
        assertEquals(round(expectedMaxInsurable * 0.20), slip.employerBaseIns, 0.5)
        assertEquals(round(expectedMaxInsurable * 0.03), slip.employerUnempIns, 0.5)
        assertEquals(round((244_000_000.0 - 144_000_000.0) * 0.10), slip.eidiTax, 0.5)

        val run = PayrollRun(periodLabel = "1405/12", slips = listOf(slip))
        val accrualLines = buildPayrollJournalLines(run, payDirectlyFromBank = false, bankAccountCode = "1102")
        assertBalanced(accrualLines)
        assertTrue(accrualLines.any { it.accountCode == "5115" && abs(it.debit - 294_000_000.0) < 0.5 })
        assertTrue(accrualLines.any { it.accountCode == "1600" && abs(it.credit - 15_000_000.0) < 0.5 })

        val disbLines = buildPayrollDisbursementJournalLines(run, bankAccountCode = "1102")
        assertBalanced(disbLines)
        assertEquals("1102", disbLines[1].accountCode)
        assertTrue(DefaultTemplates.isBankAccountCode("1102"))
        assertFalse(DefaultTemplates.isBankAccountCode("1200"))
    }

    @Test
    fun `fixed assets art 149 depreciation, 1790 contra-asset net summary, and staff loan grant`() {
        val straightAsset = FixedAsset(
            id = "ast_1",
            name = "دستگاه ارت‌تستر",
            purchaseDateShamsi = "1405/07/01",
            purchaseCost = 120_000_000.0,
            salvageValue = 0.0,
            usefulLifeYears = 5,
            depreciationMethod = "STRAIGHT_LINE"
        )
        assertEquals(12_000_000.0, computeAssetAnnualDepreciation(straightAsset, 1405), 0.5)

        val decliningAsset = FixedAsset(
            id = "ast_2",
            name = "لپ‌تاپ مهندسی",
            purchaseDateShamsi = "1404/01/01",
            purchaseCost = 100_000_000.0,
            depreciationMethod = "DECLINING_BALANCE",
            annualRatePercent = 30.0,
            accumulatedDepreciation = 30_000_000.0,
            lastDepreciationYear = 1404
        )
        assertEquals(21_000_000.0, computeAssetAnnualDepreciation(decliningAsset, 1405), 0.5)
        assertEquals(0.0, computeAssetAnnualDepreciation(decliningAsset, 1404), 0.5)

        val depLines = buildDepreciationJournalLines(listOf(straightAsset, decliningAsset), 1405)
        assertBalanced(depLines)
        assertEquals("5700", depLines[0].accountCode)
        assertEquals("1790", depLines[1].accountCode)
        assertEquals(33_000_000.0, depLines[0].debit, 0.5)

        val loanLines = buildStaffLoanGrantJournalLines(StaffLoan(staffName = "علی", principalAmount = 50_000_000.0), "1101")
        assertBalanced(loanLines)
        assertEquals("1101", loanLines[1].accountCode)

        val summary = AccountingRepository.computeFinancialSummary(
            listOf(
                JournalEntry(
                    id = "j1",
                    costCenter = CostCenter.GENERAL.name,
                    lines = listOf(
                        JournalLine("1700", debit = 220_000_000.0),
                        JournalLine("1101", credit = 220_000_000.0)
                    )
                ),
                JournalEntry(
                    id = "j2",
                    costCenter = CostCenter.GENERAL.name,
                    lines = depLines
                )
            )
        )
        assertEquals(220_000_000.0 - 33_000_000.0, summary.fixedAssetsNet, 0.5)
    }

    @Test
    fun `moadian csv, quarterly 169, sso dskkar dskwor, wp ws, 8col tb, subledgers, bank reconcile, annual tax dossier`() {
        val clients = listOf(Client(id = "cli_1", name = "پتروشیمی الف", personType = "LEGAL", nid = "10100123456", eco = "411112222333", post = "7711111111"))
        val suppliers = listOf(Supplier(id = "sup_1", name = "تأمین تجهیزات ب", personType = "LEGAL", nid = "10200999888", eco = "411223334444", post = "1112223334"))
        val services = listOf(ServiceTemplate(code = "earthing", moadianServiceId = "2330001234567"))
        val cases = listOf(
            InspectionCase(
                id = "cas_1",
                caseNo = "P-1405-101",
                stage = 1,
                dateShamsi = "1405/02/15",
                clientId = "cli_1",
                clientName = "پتروشیمی الف",
                serviceCode = "earthing",
                serviceName = "بازرسی ارت",
                netAmount = 100_000_000.0,
                vatAmount = 10_000_000.0,
                paidAmount = 60_000_000.0,
                expertId = "st_1",
                commissionAmount = 20_000_000.0
            )
        )
        val contracts = listOf(
            ContractProject(
                id = "cnt_1",
                contractCode = "CNT-1405-1",
                clientId = "cli_1",
                clientName = "پتروشیمی الف",
                ssoWorkshopCode = "1234567890",
                ssoContractRowCode = "001"
            )
        )
        val statements = mapOf(
            "cnt_1" to listOf(
                ProgressStatement(
                    id = "ps_1",
                    contractId = "cnt_1",
                    clientId = "cli_1",
                    clientName = "پتروشیمی الف",
                    statementCode = "PS-1",
                    statementNo = 1,
                    approvedDateShamsi = "1405/03/20",
                    status = StatementStatus.APPROVED.name,
                    grossAmount = 200_000_000.0,
                    vatAmount = 20_000_000.0,
                    taxDeduction = 6_000_000.0,
                    netPayable = 214_000_000.0,
                    paidAmount = 100_000_000.0
                )
            )
        )
        val purchases = listOf(
            PurchaseInvoice(
                id = "pur_1",
                dateShamsi = "1405/02/20",
                supplierId = "sup_1",
                supplierName = "تأمین تجهیزات ب",
                invoiceNo = "INV-9",
                amount = 50_000_000.0,
                vatAmount = 5_000_000.0,
                withholdingTaxAmount = 1_500_000.0,
                paidAmount = 53_500_000.0,
                officialInvoice = true,
                vatCreditEligible = true
            ),
            PurchaseInvoice(
                id = "pur_2",
                dateShamsi = "1405/02/25",
                supplierId = "sup_1",
                supplierName = "تأمین تجهیزات ب",
                invoiceNo = "INV-10",
                amount = 10_000_000.0,
                vatAmount = 1_000_000.0,
                officialInvoice = false,
                vatCreditEligible = false
            )
        )

        val mRows = buildMoadianInvoiceRows(cases, emptyList(), contracts, statements, clients, services, yearFilter = 1405, quarterFilter = 1)
        assertEquals(2, mRows.size)
        assertEquals(7, mRows.first { it.sourceKind == "CONTRACT" }.invoicePattern)
        val mCsv = TaxComplianceExporter.buildMoadianCsvString(mRows)
        assertTrue(mCsv.startsWith("\uFEFF"))
        assertTrue(mCsv.contains("2330001234567"))

        val q169 = buildQuarterly169Summary(1405, 1, cases, emptyList(), contracts, statements, purchases, clients, suppliers)
        assertEquals(300_000_000.0, q169.totalSalesNet, 0.5)
        assertEquals(30_000_000.0, q169.totalSalesVat, 0.5)
        assertEquals(5_000_000.0, q169.totalInputVatCredit, 0.5)
        assertEquals(25_000_000.0, q169.netVatPayable, 0.5)
        assertEquals(6_000_000.0, q169.totalWithholdingAsset1450, 0.5)
        assertEquals(1_500_000.0, q169.totalWithholdingPayable2320, 0.5)
        assertTrue(TaxComplianceExporter.buildQuarterly169CsvString(q169).contains("پتروشیمی الف"))

        val staff = listOf(StaffMember(id = "st_1", name = "رضا کریمی", nid = "1234567890", insuranceNo = "99887766", ssoJobCode = "2149", baseSalary = 150_000_000.0, insured = true))
        val slip = computePayrollSlip(staff.first(), contractId = "cnt_1")
        val run = PayrollRun(yearShamsi = 1405, monthShamsi = 1, periodLabel = "1405/01", status = PayrollStatus.FINALIZED.name, defaultContractId = "cnt_1", slips = listOf(slip))
        val ssoRows = buildSsoMonthlyRows(run, staff, contracts)
        assertEquals(1, ssoRows.size)
        assertEquals("1234567890", ssoRows.first().workshopCode)
        assertTrue(TaxComplianceExporter.buildTaminDskkarCsvString(run, ssoRows, Workspace(name = "شرکت ایمن"), FiscalYearConfig.default()).contains("1234567890"))
        assertTrue(TaxComplianceExporter.buildTaminDskworCsvString(ssoRows).contains("99887766"))
        val wsRows = buildSalaryTaxMonthlyRows(run, staff)
        assertTrue(TaxComplianceExporter.buildSalaryTaxWpCsvString(run, staff).contains("1234567890"))
        assertTrue(TaxComplianceExporter.buildSalaryTaxWsCsvString(wsRows).contains("رضا کریمی"))

        val journals = listOf(
            JournalEntry(id = "j1", entryNo = 1, dateShamsi = "1405/01/05", lines = listOf(JournalLine("1101", debit = 500_000_000.0), JournalLine("3100", credit = 500_000_000.0))),
            JournalEntry(id = "j2", entryNo = 2, dateShamsi = "1405/02/10", lines = listOf(JournalLine("1101", debit = 100_000_000.0), JournalLine("4100", credit = 100_000_000.0))),
            JournalEntry(id = "j3", entryNo = 3, dateShamsi = "1405/02/15", lines = listOf(JournalLine("5350", debit = 10_000_000.0), JournalLine("1450", debit = 5_000_000.0), JournalLine("5110", debit = 25_000_000.0), JournalLine("1101", credit = 40_000_000.0)))
        )
        val tb8 = computeMultiColumnTrialBalance(journals, "1405/02/01", "1405/12/29")
        val bankTb = tb8.first { it.code == "1101" }
        assertEquals(500_000_000.0, bankTb.openingDebit, 0.5)
        assertEquals(100_000_000.0, bankTb.turnoverDebit, 0.5)
        assertEquals(40_000_000.0, bankTb.turnoverCredit, 0.5)
        assertEquals(560_000_000.0, bankTb.endingDebit, 0.5)
        assertTrue(TaxComplianceExporter.buildTrialBalanceCsvString(tb8).contains("1101"))

        val subLedgers = computePartySubLedgers(
            cases = cases,
            courses = emptyList(),
            contracts = contracts,
            statementsByContract = statements,
            clients = clients,
            suppliers = suppliers,
            purchases = purchases,
            subcontractStatements = emptyList(),
            staff = staff,
            pettyCash = emptyList(),
            payrollRuns = listOf(run),
            staffLoans = listOf(StaffLoan(id = "l1", staffId = "st_1", remainingAmount = 10_000_000.0, status = "ACTIVE"))
        )
        val cliRow = subLedgers.first { it.partyType == "CLIENT" }
        assertEquals(110_000_000.0 + 214_000_000.0 - 60_000_000.0 - 100_000_000.0, cliRow.netBalance, 0.5)
        val stRow = subLedgers.first { it.partyType == "STAFF" }
        assertEquals(10_000_000.0, stRow.totalDebit, 0.5)
        assertEquals(20_000_000.0, stRow.totalCredit, 0.5)

        val parsedBank = parseBankStatementCsv("تاریخ\tشرح\tارجاع\tبدهکار\tبستانکار\n1405/02/10\tواریز کارفرما\tREF1\t0\t100000000\n1405/02/19\tکارمزد\tREF2\t250000\t0")
        assertEquals(2, parsedBank.size)
        val rec = matchBankStatementRows(parsedBank, journals, "1101")
        assertEquals("MATCHED", rec[0].status)
        assertEquals(2, rec[0].matchedEntryNo)
        assertEquals("UNMATCHED", rec[1].status)

        val dossier = computeAnnualTaxDossier(1405, journals)
        assertEquals(100_000_000.0, dossier.operatingRevenue, 0.5)
        assertEquals(10_000_000.0, dossier.disallowedPenalties, 0.5)
        assertEquals(25_000_000.0, dossier.totalDeductibleExpenses, 0.5)
        assertEquals(75_000_000.0, dossier.taxableProfit, 0.5)
        assertEquals(18_750_000.0, dossier.statutoryTax25, 0.5)
        assertEquals(5_000_000.0, dossier.prepaidWithholdingTax1450, 0.5)
        assertEquals(13_750_000.0, dossier.netCorporateTaxPayable, 0.5)
        assertTrue(TaxComplianceExporter.buildAnnualTaxDossierCsvString(dossier).contains("13750000"))

        val issues = validateTaxCompliance(clients, suppliers, cases, purchases, staff, listOf(run), journals, mRows)
        assertTrue(issues.any { it.severity == "ERROR" && it.module == "ارزش افزوده خرید" })
    }

    @Test
    fun `floating sub-ledger coa preservation, unified options, statement running balance, 3400 opening balance, and csv`() {
        // Ensure COA was not altered with 2150 and existing 3400 is present
        assertFalse(DefaultTemplates.chartOfAccounts.any { it.code == "2150" })
        assertTrue(DefaultTemplates.chartOfAccounts.any { it.code == "3400" })

        val tafziliParties = listOf(
            TafziliParty(id = "tp_ahmadi", partyType = TafziliPartyType.PARTNER.name, name = "مهندس احمدی", code = "T-101", nid = "0011223344", active = true),
            TafziliParty(id = "tp_taghizadeh", partyType = TafziliPartyType.SUPPLIER.name, name = "مهندس تقی زاده", code = "T-102", active = true),
            TafziliParty(id = "tp_inactive", partyType = TafziliPartyType.OTHER.name, name = "شخص غیرفعال", active = false)
        )
        val clients = listOf(
            Client(id = "tp_ahmadi", name = "مهندس احمدی تکراری"),
            Client(id = "cli_foolad", name = "فولاد خوزستان", nid = "10420111222")
        )
        val suppliers = listOf(Supplier(id = "sup_pipe", name = "لوله و اتصالات جنوب"))
        val staff = listOf(
            StaffMember(id = "st_active", name = "سارا محمدی", personnelCode = "201", active = true),
            StaffMember(id = "st_inactive", name = "همکار بازنشسته", active = false)
        )

        val options = collectUnifiedTafziliOptions(tafziliParties, clients, suppliers, staff)
        assertFalse(options.any { it.id == "tp_inactive" })
        assertFalse(options.any { it.id == "st_inactive" })
        assertEquals(1, options.count { it.id == "tp_ahmadi" })
        assertEquals(TafziliPartyType.PARTNER.name, options.first { it.id == "tp_ahmadi" }.type)
        assertTrue(options.any { it.id == "cli_foolad" && it.type == TafziliPartyType.CLIENT.name })
        assertTrue(options.any { it.id == "sup_pipe" && it.type == TafziliPartyType.SUPPLIER.name })
        assertTrue(options.any { it.id == "st_active" && it.type == TafziliPartyType.STAFF.name })

        // Opening balances auto-balanced against 3400
        val singleOpen = buildOpeningBalanceJournalLines(
            listOf(
                TafziliOpeningBalanceItem("tp_ahmadi", "PARTNER", "مهندس احمدی", "1200", isDebit = true, amount = 50_000_000.0)
            )
        )
        assertBalanced(singleOpen)
        assertEquals("3400", singleOpen[1].accountCode)
        assertEquals(50_000_000.0, singleOpen[1].credit, 0.5)

        val multiOpen = buildOpeningBalanceJournalLines(
            listOf(
                TafziliOpeningBalanceItem("tp_ahmadi", "PARTNER", "مهندس احمدی", "1200", isDebit = true, amount = 50_000_000.0),
                TafziliOpeningBalanceItem("tp_taghizadeh", "SUPPLIER", "مهندس تقی زاده", "2200", isDebit = false, amount = 30_000_000.0)
            )
        )
        assertBalanced(multiOpen)
        val offset = multiOpen.first { it.accountCode == "3400" }
        assertEquals(20_000_000.0, offset.credit, 0.5)

        val journals = listOf(
            JournalEntry(
                id = "j_open",
                entryNo = 1,
                dateShamsi = "1405/01/01",
                memo = "سند افتتاحیه اشخاص",
                refNo = "OPEN-1405",
                voided = false,
                lines = multiOpen
            ),
            JournalEntry(
                id = "j_pay_ahmadi",
                entryNo = 2,
                dateShamsi = "1405/02/10",
                memo = "وصول بخشی از بدهی مهندس احمدی",
                refNo = "REC-12",
                voided = false,
                lines = listOf(
                    JournalLine("1101", debit = 15_000_000.0),
                    JournalLine("1200", credit = 15_000_000.0, tafziliId = "tp_ahmadi", tafziliType = "PARTNER", tafziliName = "مهندس احمدی")
                )
            ),
            JournalEntry(
                id = "j_voided",
                entryNo = 3,
                dateShamsi = "1405/02/15",
                memo = "سند باطل‌شده",
                voided = true,
                lines = listOf(
                    JournalLine("1200", debit = 99_999_999.0, tafziliId = "tp_ahmadi", tafziliType = "PARTNER", tafziliName = "مهندس احمدی"),
                    JournalLine("4100", credit = 99_999_999.0)
                )
            )
        )

        val ledgers = computeTafziliLedgers(journals, options)
        val ahmadi = ledgers.first { it.tafziliId == "tp_ahmadi" }
        val taghi = ledgers.first { it.tafziliId == "tp_taghizadeh" }
        assertEquals(35_000_000.0, ahmadi.netBalance, 0.5)
        assertEquals("بدهکار", ahmadi.balanceStatusFa)
        assertEquals(2, ahmadi.movementCount)
        assertEquals(-30_000_000.0, taghi.netBalance, 0.5)
        assertEquals("بستانکار", taghi.balanceStatusFa)

        assertEquals(1, computeTafziliLedgers(journals, options, partyTypeFilter = "PARTNER").size)
        assertEquals(1, computeTafziliLedgers(journals, options, accountCodeFilter = "2200").size)

        val stmtAhmadi = computeTafziliStatement(journals, "tp_ahmadi")
        assertEquals(2, stmtAhmadi.size)
        assertEquals(50_000_000.0, stmtAhmadi[0].runningBalance, 0.5)
        assertEquals(35_000_000.0, stmtAhmadi[1].runningBalance, 0.5)

        val stmtFiltered = computeTafziliStatement(journals, "tp_ahmadi", fromDateShamsi = "1405/02/01", toDateShamsi = "1405/02/28")
        assertEquals(1, stmtFiltered.size)
        assertEquals(2, stmtFiltered[0].entryNo)

        val csv = TaxComplianceExporter.buildTafziliStatementCsvString("مهندس احمدی", "شریک / سهامدار", stmtAhmadi)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("مهندس احمدی"))
        assertTrue(csv.contains("50000000"))
        assertTrue(csv.contains("35000000"))
        assertTrue(csv.contains("بدهکار"))
    }
}

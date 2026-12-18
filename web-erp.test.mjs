import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import {
  ALL_PERMISSION_KEYS,
  CHART_OF_ACCOUNTS,
  DOCUMENT_SEAL_SCOPES,
  MAX_REPORT_SIDEBAR_LOGOS,
  PERMISSION_DEFS,
  ROLE_DEFAULT_PERMISSIONS,
  SEAL_ELEMENT_KEYS,
  addMonthsShamsi,
  buildCaseInvoiceJournalLines,
  buildCertificateVerifyUrl,
  buildCsvContent,
  buildOpeningBalanceJournalLines,
  buildPayrollDisbursementJournalLines,
  buildPayrollJournalLines,
  buildRetentionReleaseJournalLines,
  buildStatementApprovalJournalLines,
  buildSubcontractPaymentJournalLines,
  buildSubcontractStatementJournalLines,
  canonicalTestLabel,
  collectUnifiedTafziliOptions,
  computeCaseOverallResult,
  computeCommission,
  computeContractPnl,
  computeFinanceUids,
  computeFinancialStatements,
  computeFinancialSummary,
  computeInvoiceTotals,
  computePayrollSlip,
  computePermissions,
  computeProgressStatementNumbers,
  computeTafziliLedgers,
  computeTafziliStatement,
  computeTrialBalance,
  defaultCertLayout,
  defaultPermissionsForRoles,
  defaultPublicSiteData,
  defaultSealConfigForScope,
  distinctTestIdentifiers,
  distributeAmountExact,
  duplicateTestResultRow,
  effectiveCaseFieldExpenses,
  effectiveContractTotal,
  estimatePublicSiteBytes,
  evaluateTestItem,
  evaluateTestValue,
  expandEquipmentIdentifiers,
  extractCertCodeFromScan,
  findCasesMissingInvoiceJournal,
  formatGroupedNumericInput,
  formatInspectionReportFooter,
  formatPlainNumber,
  formatRial,
  generateQrSvg,
  gregorianToJalali,
  hasActiveCaseInvoiceJournal,
  hasEnteredTestValue,
  imageDataUrlFromBase64,
  isBankAccountCode,
  isJournalBalanced,
  isPrintableChecklistAnswer,
  mergeTemplateTests,
  moveReportSidebarLogo,
  nextCaseNo,
  nextContractCode,
  nextCourseCode,
  nextJournalEntryNo,
  nextLetterNumber,
  normalizeCertDocId,
  normalizeChecklistAnswer,
  normalizeDocId,
  normalizeIdentifierKey,
  normalizeInviteCode,
  normalizeManualResult,
  normalizePublicSitePayload,
  normalizeReportSidebarLogos,
  normalizeTestLabelKey,
  normalizeWhatsappNumber,
  parseCertLayout,
  parseNum,
  parseRosterCsv,
  parseSealLayouts,
  permissionsForUid,
  remainingAnnualLeaveDays,
  resolveAutoSignerNames,
  resolveInspectionAppendicesList,
  resolveSealConfig,
  resolveSingleActiveWorkspace,
  resolveUnifiedInspectionSlots,
  resolveUnifiedSlots,
  rolesForUid,
  serializeSealLayouts,
  suggestNextEquipmentIdentifier,
  summarizeWebSyncState,
  syncAttendeesWithInvoices,
  toLatinDigits,
  toPersianDigits
} from "./docs/erp-math.mjs";
import {
  INSPECTION_SERVICE_CODES,
  defaultServices,
  filterOptionsForService,
  isAutoElevatorStandardPreset,
  matchesUsageFilter,
  mergeWithInspectionDefaults,
  resolveEffectiveService,
  resolveElevatorFilterForSpecs,
  standardPresetForElevatorFilter,
  syncElevatorSpecsForFilter,
  usageGuidanceFor
} from "./docs/erp-templates.mjs";
import {
  DEFAULT_FISCAL_CONFIG,
  buildAnnualTaxDossierCsvString,
  buildDepreciationJournalLines,
  buildMoadianCsvString,
  buildMoadianInvoiceRows,
  buildQuarterly169CsvString,
  buildQuarterly169Summary,
  buildSalaryTaxMonthlyRows,
  buildSalaryTaxWpCsvString,
  buildSalaryTaxWsCsvString,
  buildSsoMonthlyRows,
  buildStaffLoanGrantJournalLines,
  buildTaminDskkarCsvString,
  buildTaminDskworCsvString,
  buildTafziliStatementCsvString,
  buildTrialBalanceCsvString,
  computeAnnualTaxDossier,
  computeAssetAnnualDepreciation,
  computeEidiAmount,
  computeEidiTax,
  computeMultiColumnTrialBalance,
  computePartySubLedgers,
  computeSanavatAmount,
  matchBankStatementRows,
  parseBankStatementCsv,
  parseFiscalConfig,
  serializeFiscalConfig,
  validateTaxCompliance
} from "./docs/erp-tax-compliance.mjs";

test("Shamsi calendar conversion, month addition, and digit helpers", () => {
  assert.deepEqual(gregorianToJalali(2026, 3, 21), [1405, 1, 1]);
  assert.equal(addMonthsShamsi("1405/01/31", 6), "1405/07/30");
  assert.equal(addMonthsShamsi("1405/06/31", 6), "1405/12/29"); // 1405 is non-leap
  assert.equal(toPersianDigits("1405-01"), "۱۴۰۵-۰۱");
  assert.equal(toLatinDigits("۱۲٬۳۴۵"), "12345");
  assert.equal(parseNum("۱۲٬۵۰۰٬۰۰۰"), 12500000);
  assert.equal(formatRial(1250000), "۱٬۲۵۰٬۰۰۰ ریال");
  assert.equal(formatRial(-1250000), "-۱٬۲۵۰٬۰۰۰ ریال");
  assert.equal(formatPlainNumber(1250000), "۱٬۲۵۰٬۰۰۰");
  assert.equal(formatPlainNumber(12500.5), "۱۲٬۵۰۰.۵");
  assert.equal(formatPlainNumber(-12500.75), "-۱۲٬۵۰۰.۷۵");

  assert.equal(formatGroupedNumericInput("1250000"), "1,250,000");
  assert.equal(formatGroupedNumericInput("۱۲٬۵۰۰٬۰۰۰"), "12,500,000");
  assert.equal(formatGroupedNumericInput("12500.50", true), "12,500.50");
  assert.equal(formatGroupedNumericInput("۱۲۵۰۰٫", true), "12,500.");
  assert.equal(formatGroupedNumericInput("-2500000", false), "-2,500,000");
  assert.equal(formatGroupedNumericInput(""), "");
});

test("Invite code and Firestore doc ID normalization handle Persian digits and special chars", () => {
  assert.equal(normalizeInviteCode("  \u200Fpip - a1b2c3  "), "PIP-A1B2C3");
  assert.equal(normalizeInviteCode("کد دعوت: PIP-۱۲۳۴۵۶"), "PIP-123456");
  assert.equal(normalizeInviteCode("INV-xyz9"), "INV-XYZ9");
  assert.equal(normalizeInviteCode(""), "");

  assert.equal(normalizeDocId("۰۰۱۲۳۴۵۶۷۸"), "0012345678");
  assert.equal(normalizeDocId("PIP/1405-88 : تست!"), "PIP_1405-88");
  assert.equal(normalizeDocId("   ", "fallback_id"), "fallback_id");
});

test("RBAC permissions enforce 6-role parity across Android & Web", () => {
  const ws = {
    ownerUid: "u_admin",
    memberUids: ["u_admin", "u_acc", "u_pm", "u_ao", "u_insp", "u_inst"],
    adminUids: ["u_admin"],
    accountantUids: ["u_acc"],
    projectManagerUids: ["u_pm"],
    adminOfficerUids: ["u_ao"],
    inspectorUids: ["u_insp"],
    instructorUids: ["u_inst"]
  };

  assert.deepEqual(rolesForUid(ws, "u_admin"), ["ADMIN"]);
  const pInsp = computePermissions(ws, "u_insp");
  assert.equal(pInsp.canAccessCases, true);
  assert.equal(pInsp.canEditCaseField, true);
  assert.equal(pInsp.canEditCaseFinance, false);
  assert.equal(pInsp.canAccessCourses, false);
  assert.equal(pInsp.canAccessAccounting, false);

  const pInst = computePermissions(ws, "u_inst");
  assert.equal(pInst.canAccessCourses, true);
  assert.equal(pInst.canGradeAndTakeAttendance, true);
  assert.equal(pInst.canManageCourses, false);
  assert.equal(pInst.canAccessCases, false);
  assert.equal(pInst.canAccessDashboard, false);

  const pPm = computePermissions(ws, "u_pm");
  assert.equal(pPm.canAccessContracting, true);
  assert.equal(pPm.canApproveStatements, false);
  assert.equal(pPm.canAccessAccounting, false);

  const pAo = computePermissions(ws, "u_ao");
  assert.equal(pAo.canAccessAdminOffice, true);
  assert.equal(pAo.canManageLettersAndMeetings, true);
  assert.equal(pAo.canAccessPayroll, false);
  assert.equal(pAo.canReviewLeaves, false);

  const pAcc = computePermissions(ws, "u_acc");
  assert.equal(pAcc.canAccessAccounting, true);
  assert.equal(pAcc.canApproveStatements, true);
  assert.equal(pAcc.canAccessPayroll, true);
  assert.equal(pAcc.canAccessCases, true);
});

test("Double-entry accounting trial balance, financial statements & 4-cost-center summary", () => {
  const journals = [
    {
      entryNo: 1,
      costCenter: "INSPECTION",
      voided: false,
      lines: [
        { accountCode: "1100", debit: 11000000, credit: 0 },
        { accountCode: "4100", debit: 0, credit: 10000000 },
        { accountCode: "2300", debit: 0, credit: 1000000 }
      ]
    },
    {
      entryNo: 2,
      costCenter: "CONTRACTING",
      voided: false,
      lines: [
        { accountCode: "1200", debit: 9500000, credit: 0 },
        { accountCode: "1250", debit: 1000000, credit: 0 },
        { accountCode: "1260", debit: 500000, credit: 0 },
        { accountCode: "4300", debit: 0, credit: 10000000 },
        { accountCode: "2300", debit: 0, credit: 1000000 }
      ]
    },
    {
      entryNo: 3,
      costCenter: "TRAINING",
      voided: false,
      lines: [
        { accountCode: "5100", debit: 2500000, credit: 0 },
        { accountCode: "1100", debit: 0, credit: 2500000 }
      ]
    },
    {
      entryNo: 4,
      costCenter: "GENERAL",
      voided: true, // ignored
      lines: [
        { accountCode: "5400", debit: 99999999, credit: 0 },
        { accountCode: "1100", debit: 0, credit: 99999999 }
      ]
    }
  ];

  assert.equal(isJournalBalanced(journals[0].lines), true);
  assert.equal(isJournalBalanced([{ accountCode: "1100", debit: 100, credit: 0 }, { accountCode: "4100", debit: 0, credit: 50 }]), false);

  const tb = computeTrialBalance(journals);
  assert.ok(tb.some((r) => r.code === "1250" && r.netBalance === 1000000));

  const sum = computeFinancialSummary(journals);
  assert.equal(sum.bankBalance, 8500000);
  assert.equal(sum.inspectionRevenue, 10000000);
  assert.equal(sum.contractingRevenue, 10000000);
  assert.equal(sum.trainingExpenses, 2500000);
  assert.equal(sum.performanceRetentionHeld, 1000000);
  assert.equal(sum.insuranceRetentionHeld, 500000);
  assert.equal(sum.netProfit, 17500000);

  const stmts = computeFinancialStatements(journals);
  assert.equal(stmts.totalRevenue, 20000000);
  assert.equal(stmts.totalExpense, 2500000);
  assert.equal(stmts.netProfit, 17500000);
  assert.equal(stmts.totalAssets, stmts.totalLiabilities + stmts.totalEquity);
});

test("Contracting progress statements, retention, subcontract journals, and P&L calculations", () => {
  const contract = {
    id: "cnt_1",
    contractCode: "CNT-1405-101",
    clientName: "شرکت ملی حفاری",
    initialAmount: 100000000,
    boqCoefficient: 1.2,
    prepaymentPercent: 0,
    performanceRetentionPercent: 10,
    insuranceRetentionPercent: 5,
    withholdingTaxPercent: 3,
    vatSubject: true,
    vatPercent: 10,
    addenda: [{ amountDelta: 20000000 }]
  };

  assert.equal(effectiveContractTotal(contract), 120000000);

  const calc = computeProgressStatementNumbers(contract, [], 50000000, 0, 0);
  assert.equal(calc.grossAmount, 50000000);
  assert.equal(calc.vatAmount, 5000000);
  assert.equal(calc.performanceRetention, 5000000);
  assert.equal(calc.insuranceRetention, 2500000);
  assert.equal(calc.taxDeduction, 1500000);
  assert.equal(calc.netPayable, 46000000);

  const stmt = {
    statementCode: "CNT-1405-101-S1",
    contractCode: contract.contractCode,
    clientName: contract.clientName,
    status: "APPROVED",
    ...calc,
    paidAmount: 20000000
  };

  const lines = buildStatementApprovalJournalLines(stmt);
  assert.equal(isJournalBalanced(lines), true);

  const perfRel = buildRetentionReleaseJournalLines(stmt, false, 5000000);
  const insRel = buildRetentionReleaseJournalLines(stmt, true, 2500000, "MF-1405-11");
  assert.equal(isJournalBalanced(perfRel), true);
  assert.equal(isJournalBalanced(insRel), true);

  const subStmt = { supplierName: "پیمانکار جزء جنوب", contractCode: contract.contractCode, statementNo: 1, grossAmount: 5000000, retentionAmount: 500000, otherDeductions: 100000 };
  const subLines = buildSubcontractStatementJournalLines(subStmt);
  const subPayLines = buildSubcontractPaymentJournalLines(subStmt, 4400000);
  assert.equal(isJournalBalanced(subLines), true);
  assert.equal(isJournalBalanced(subPayLines), true);

  const pnl = computeContractPnl(
    contract,
    [stmt],
    [{ grossAmount: 5000000 }],
    [{ contractId: "cnt_1", amount: 3000000 }],
    [],
    [],
    [{ contractId: "cnt_1", caseNo: "P-1405-101", commissionAmount: 2000000, fieldExpenseAmount: 500000 }],
    [{ contractId: "cnt_1", courseCode: "TRN-1405-101", instructorFee: 1000000, courseExpenses: [{ amount: 500000 }] }]
  );
  assert.equal(pnl.cumulativeApprovedGross, 50000000);
  assert.equal(pnl.totalCashCollected, 20000000);
  assert.equal(pnl.pendingClientReceivable, 26000000);
  assert.equal(pnl.heldPerformanceRetention, 5000000);
  assert.equal(pnl.heldInsuranceRetention, 2500000);
  // Costs: 5M sub + 3M pur + 2.5M cases + 1.5M courses = 12M (1.5M withholding tax is booked to 1450 prepaid asset)
  assert.equal(pnl.totalCosts, 12000000);
  assert.equal(pnl.netProfit, 38000000);
});

test("Payroll slip and balanced accrual & disbursement journal entry generation", () => {
  const staff = {
    id: "st_1",
    name: "علی رضایی",
    personnelCode: "104",
    baseSalary: 120000000,
    housingAllowance: 20000000,
    foodAllowance: 14000000,
    childAllowance: 10000000,
    insured: true
  };
  const slip = computePayrollSlip(staff, { workedDays: 30, commissionAndTeachingPay: 10000000, settleCommissions: true });
  assert.equal(slip.grossPay, 174000000);
  assert.equal(slip.employeeInsurance, Math.round(154000000 * 0.07));
  assert.equal(slip.employerInsurance, Math.round(154000000 * 0.23));

  const run = { periodLabel: "1405/01", slips: [slip] };
  const lines = buildPayrollJournalLines(run, false);
  const disbLines = buildPayrollDisbursementJournalLines(run);
  assert.equal(isJournalBalanced(lines), true);
  assert.equal(isJournalBalanced(disbLines), true);
});

test("9-scope seal layout defaults, legacy JSON compatibility, serialization, cert layout, and QR SVG", () => {
  assert.equal(DOCUMENT_SEAL_SCOPES.length, 9);
  assert.equal(SEAL_ELEMENT_KEYS.length, 6);

  // Legacy flat invoice-only JSON backward compatibility
  const legacyJson = JSON.stringify({
    showSealsOnProforma: false,
    sellerSigSource: "TECH_DIRECTOR",
    COMPANY_STAMP: { x: 0.25, y: 0.62, scale: 1.4, visible: true }
  });
  const parsedLegacy = parseSealLayouts(legacyJson);
  assert.equal(parsedLegacy.INVOICE.showSealsOnProforma, false);
  assert.equal(parsedLegacy.INVOICE.sellerSigSource, "TECH_DIRECTOR");
  assert.equal(parsedLegacy.INVOICE.elements.COMPANY_STAMP.x, 0.25);
  assert.equal(parsedLegacy.OFFICIAL_LETTER.elements.COMPANY_STAMP.x, defaultSealConfigForScope("OFFICIAL_LETTER").elements.COMPANY_STAMP.x);

  // Multi-scope edit & round-trip fits under Firestore 16KB rule
  parsedLegacy.OFFICIAL_LETTER.elements.COMPANY_STAMP.x = 0.333;
  parsedLegacy.PROGRESS_STATEMENT.elements.THIRD_BOX.visible = true;
  parsedLegacy.PROGRESS_STATEMENT.elements.THIRD_BOX.customText = "امور مالی و ذی‌حسابی";
  const serialized = serializeSealLayouts(parsedLegacy);
  assert.ok(serialized.length < 16000);
  const roundTrip = resolveSealConfig({ invoiceLayoutJson: serialized }, "PROGRESS_STATEMENT");
  assert.equal(roundTrip.elements.THIRD_BOX.visible, true);
  assert.equal(roundTrip.elements.THIRD_BOX.customText, "امور مالی و ذی‌حسابی");
  assert.equal(resolveSealConfig({ invoiceLayoutJson: serialized }, "OFFICIAL_LETTER").elements.COMPANY_STAMP.x, 0.333);

  // Certificate layout defaults & merge
  const certCfg = parseCertLayout(JSON.stringify({ showScore: false, headerTitle: "گواهینامه ویژه HSE" }));
  assert.equal(certCfg.showScore, false);
  assert.equal(certCfg.headerTitle, "گواهینامه ویژه HSE");
  assert.equal(certCfg.showQr, defaultCertLayout().showQr);

  // Scannable QR SVG generation (handles ASCII URLs and UTF-8 text safely)
  const svg = generateQrSvg("https://oysey1004-lab.github.io/pipj/?verify=PIP-1405-101", 110);
  assert.ok(svg.startsWith("<svg "));
  assert.ok(svg.includes('width="110"'));
  assert.ok(svg.includes("<path d="));
  const faSvg = generateQrSvg("تجهیز EQ-101 پرهام");
  assert.ok(faSvg.startsWith("<svg "));
});

test("Sequence generators, test evaluator, and commissions", () => {
  assert.equal(nextCaseNo([{ caseNo: "P-1405-104" }], 1405), "P-1405-105");
  assert.equal(nextCourseCode([], 1405), "TRN-1405-101");
  assert.equal(nextContractCode([{ contractCode: "CNT-1405-109" }], 1405), "CNT-1405-110");
  assert.equal(nextLetterNumber([{ letterType: "OUTGOING", letterNo: "1405/ص/102" }], "OUTGOING", 1405), "1405/ص/103");
  assert.equal(nextJournalEntryNo([{ entryNo: 4 }, { entryNo: 9 }]), 10);
  assert.equal(evaluateTestValue("4.5", "2", "6"), "PASS");
  assert.equal(evaluateTestValue("8.5", "2", "6"), "FAIL");
  assert.equal(computeCommission({ commissionMode: "PERCENT_GROSS", commissionRate: 30 }, 10000000), 3000000);
});

test("21-permission granular RBAC, custom per-user overrides, and financeUids computation", () => {
  assert.equal(PERMISSION_DEFS.length, 21);
  assert.equal(ALL_PERMISSION_KEYS.length, 21);
  assert.equal(ROLE_DEFAULT_PERMISSIONS.ADMIN.length, 21);

  const combined = defaultPermissionsForRoles(["INSPECTOR", "ADMIN_OFFICER"]);
  assert.ok(combined.includes("CASE_FIELD"));
  assert.ok(combined.includes("LETTERS_MEETINGS"));
  assert.ok(combined.includes("EQUIPMENT_OFFICE"));
  assert.equal(combined.includes("ACCOUNTING"), false);

  const ws = {
    ownerUid: "u_owner",
    adminUids: ["u_owner"],
    accountantUids: ["u_acc"],
    inspectorUids: ["u_insp", "u_custom_fin"],
    memberUids: ["u_owner", "u_acc", "u_insp", "u_custom_fin", "u_staff_custom"],
    memberPermissions: {
      u_custom_fin: ["DASHBOARD", "CASES_VIEW", "CASE_FINANCE", "ACCOUNTING"]
    }
  };
  const staff = [
    {
      id: "st_c",
      uid: "u_staff_custom",
      useCustomPermissions: true,
      customPermissions: ["COURSES_VIEW", "COURSE_MANAGE", "PAYROLL", "REVIEW_LEAVES"]
    }
  ];

  // workspace.memberPermissions overrides role defaults
  const customPerms = permissionsForUid(ws, "u_custom_fin", staff);
  assert.deepEqual(customPerms, ["DASHBOARD", "CASES_VIEW", "CASE_FINANCE", "ACCOUNTING"]);
  const compCustom = computePermissions(ws, "u_custom_fin", staff);
  assert.equal(compCustom.hasCustomPermissions, true);
  assert.equal(compCustom.canEditCaseFinance, true);
  assert.equal(compCustom.canEditCaseField, false);
  assert.equal(compCustom.canAccessAccounting, true);
  assert.equal(compCustom.canCustomizeSeals, true);

  // staff.useCustomPermissions fallback when workspace.memberPermissions has no entry
  const compStaff = computePermissions(ws, "u_staff_custom", staff);
  assert.equal(compStaff.hasCustomPermissions, true);
  assert.equal(compStaff.canManageCourses, true);
  assert.equal(compStaff.canManagePayroll, true);
  assert.equal(compStaff.canReviewLeaves, true);
  assert.equal(compStaff.canEditCaseField, false);

  // computeFinanceUids includes owner, admin, accountant, and any custom ACCOUNTING/PAYROLL user
  const finUids = computeFinanceUids(ws, staff);
  assert.ok(finUids.includes("u_owner"));
  assert.ok(finUids.includes("u_acc"));
  assert.ok(finUids.includes("u_custom_fin"));
  assert.ok(finUids.includes("u_staff_custom"));
  assert.equal(finUids.includes("u_insp"), false);
});

test("9 built-in HSE service templates, usage filters, and effective resolution", () => {
  const defs = defaultServices();
  assert.equal(defs.length, 9);
  for (const code of INSPECTION_SERVICE_CODES) {
    const svc = defs.find((s) => s.code === code);
    assert.ok(svc, `missing built-in service ${code}`);
    assert.ok(Array.isArray(svc.sections) && svc.sections.length > 0);
    assert.ok(Array.isArray(svc.specFields) && svc.specFields.length > 0);
    assert.ok(Array.isArray(svc.tests) && svc.tests.length > 0);
  }
  assert.ok(defs.some((s) => s.code === "training"));

  // Legacy workspace doc (only custom tariff price, customDefined != true) inherits built-in checklist/tests
  const wsServices = [
    { id: "svc_earth", code: "earthing", name: "تست ارتینگ سفارشی", subItems: [{ name: "چاه ارت", price: 99000000 }] },
    {
      id: "svc_custom",
      code: "earthing_ignored_test",
      name: "قالب اختصاصی"
    }
  ];
  const resolvedEarth = resolveEffectiveService("earthing", wsServices);
  assert.equal(resolvedEarth.subItems[0].price, 99000000);
  assert.ok(resolvedEarth.sections.length >= 3);
  assert.ok(resolvedEarth.tests.length >= 2);

  // Explicit customDefined template overrides built-in sections completely
  const overrideWs = [
    {
      id: "svc_lift",
      code: "lifting",
      name: "جرثقیل اختصاصی",
      customDefined: true,
      sections: [{ title: "فقط یک بخش", items: [{ code: "X1", text: "بند آزمایشی" }] }],
      tests: [],
      specFields: []
    }
  ];
  const resolvedLift = resolveEffectiveService("lifting", overrideWs);
  assert.equal(resolvedLift.sections.length, 1);

  const merged = mergeWithInspectionDefaults(wsServices);
  assert.equal(merged.length, 10); // 1 custom + 9 built-ins (earthing deduplicated)

  assert.ok(filterOptionsForService("earthing").length >= 10);
  assert.ok(usageGuidanceFor("earthing", "hosp").includes("IEC 60364-7-710"));
  assert.equal(matchesUsageFilter("hosp,ind", "hosp", false), true);
  assert.equal(matchesUsageFilter("proc,term", "hosp", false), false);
  assert.equal(matchesUsageFilter("proc,term", "hosp", true), true);
  assert.equal(matchesUsageFilter("", "", false), true);
  assert.equal(matchesUsageFilter("", "hosp", false), false);

  // Zero duplicate test labels, checklist codes, or checklist texts across ALL 8 inspection templates
  for (const code of INSPECTION_SERVICE_CODES) {
    const svc = defs.find((s) => s.code === code);
    const tKeys = svc.tests.map((t) => normalizeTestLabelKey(t.label));
    assert.equal(new Set(tKeys).size, tKeys.length, `duplicate test label in ${code}`);
    const items = svc.sections.flatMap((s) => s.items);
    assert.equal(new Set(items.map((i) => i.code)).size, items.length, `duplicate item code in ${code}`);
    const iTexts = items.map((i) => normalizeTestLabelKey(i.text));
    assert.equal(new Set(iTexts).size, iTexts.length, `duplicate item text in ${code}`);
  }

  const elev = defs.find((s) => s.code === "elevator");
  assert.equal(elev.specFields.length, 15);
  assert.equal(elev.tests.length, 81);
  assert.equal(elev.sections.length, 18);
  const elevItems = elev.sections.flatMap((s) => s.items);
  assert.equal(elevItems.length, 159);
  assert.equal(new Set(elevItems.map((i) => i.code)).size, 159);
  assert.ok(elev.tests.some((t) => t.label.includes("UCM") && t.defaultLimit === "1200"));
  assert.ok(elev.tests.some((t) => t.label.includes("INSO 22517")));
  assert.ok(elev.tests.some((t) => t.label.includes("پیوست ث") && t.label.includes("6303-1")));
  const elevFilterOpts = filterOptionsForService("elevator").filter(([k]) => !!k);
  assert.equal(elevFilterOpts.length, 12);
  for (const [usageKey] of elevFilterOpts) {
    const tCount = elev.tests.filter((t) => matchesUsageFilter(t.equipTypeFilter, usageKey, false)).length;
    const iCount = elev.sections
      .filter((s) => matchesUsageFilter(s.equipTypeFilter, usageKey, false))
      .reduce((acc, s) => acc + s.items.length, 0);
    assert.ok(tCount >= 18, `expected >= 18 tests for elevator:${usageKey}, got ${tCount}`);
    assert.ok(iCount >= 30, `expected >= 30 atomic items for elevator:${usageKey}, got ${iCount}`);
    assert.ok(usageGuidanceFor("elevator", usageKey).includes("INSO"));
  }

  // Periodic traction loads INSO 6303-1 Appendix Th and excludes 6303-20 initial construction tests/sections
  const perTracTests = elev.tests.filter((t) => matchesUsageFilter(t.equipTypeFilter, "traction_periodic", false));
  const perTracSections = elev.sections.filter((s) => matchesUsageFilter(s.equipTypeFilter, "traction_periodic", false));
  assert.ok(perTracTests.some((t) => t.label.includes("پیوست ث INSO 6303-1")));
  assert.equal(perTracTests.some((t) => t.label.includes("UCM - INSO 6303-20")), false);
  assert.equal(perTracTests.some((t) => t.label.includes("ACOP - INSO 6303-20")), false);
  assert.ok(perTracSections.some((s) => s.title.startsWith("۸.") && s.title.includes("پیوست ث")));
  assert.ok(perTracSections.some((s) => s.title.startsWith("۸-ب.") && s.title.includes("پیوست ث")));
  assert.equal(perTracSections.some((s) => s.title.startsWith("۲-ب.") || s.title.startsWith("۶-ب.") || s.title.startsWith("۷-ب.")), false);

  // Two-way sync helpers between elevator usageFilter & specs
  assert.equal(
    resolveElevatorFilterForSpecs("traction", "آسانسور کششی (با موتورخانه)", "بازرسی ادواری سالانه"),
    "traction_periodic"
  );
  assert.equal(
    resolveElevatorFilterForSpecs("traction_periodic", "آسانسور کششی MRL", "بازرسی اولیه (تأییدیه استاندارد)"),
    "mrl"
  );
  const syncedSpecs = syncElevatorSpecsForFilter("traction_periodic", {});
  assert.equal(syncedSpecs.equipmentType, "آسانسور کششی (با موتورخانه)");
  assert.equal(syncedSpecs.inspectionKind, "بازرسی ادواری سالانه");
  assert.equal(isAutoElevatorStandardPreset(standardPresetForElevatorFilter("traction_periodic")), true);
  assert.equal(
    syncElevatorSpecsForFilter("hydraulic_periodic", {
      inspectionKind: "بازرسی پس از تعمیرات اساسی",
      appliedStandard: "استاندارد خاص کارفرما"
    }).appliedStandard,
    "استاندارد خاص کارفرما"
  );
});

test("Operator-based test evaluation, itemized VAT math, exact splitting, CSV & annual leave", () => {
  assert.equal(evaluateTestValue("۱.۸", "<=", "2"), "PASS");
  assert.equal(evaluateTestValue("2.5", "<=", "2"), "FAIL");
  assert.equal(evaluateTestValue("4.9", "<", "5"), "PASS");
  assert.equal(evaluateTestValue("75", ">=", "70"), "PASS");
  assert.equal(evaluateTestValue("65", ">=", "70"), "FAIL");
  assert.equal(evaluateTestValue("10", ">", "10"), "FAIL");
  assert.equal(evaluateTestValue("220", "=", "220"), "PASS");
  assert.equal(evaluateTestValue("مطلوب", "manual", ""), "مطلوب");

  assert.deepEqual(evaluateTestItem({ operator: "<=", limit: "2", measured: "1.5" }), { status: "PASS", labelFa: "قبول" });
  assert.deepEqual(evaluateTestItem({ operator: ">=", limit: "1", measured: "0.4" }), { status: "FAIL", labelFa: "مردود" });
  assert.deepEqual(evaluateTestItem({ operator: "manual", manualResult: "عایق سالم است" }), { status: "MANUAL", labelFa: "عایق سالم است" });

  // Mixed VATable & VAT-exempt lines with discount proportionally allocated
  const totals = computeInvoiceTotals(
    [
      { qty: 1, unitPrice: 10000000, vatApplicable: true },
      { qty: 2, unitPrice: 5000000, vatApplicable: false }
    ],
    2000000,
    10
  );
  assert.equal(totals.subTotal, 20000000);
  assert.equal(totals.netAmount, 18000000);
  assert.equal(totals.taxableNet, 9000000);
  assert.equal(totals.exemptNet, 9000000);
  assert.equal(totals.vatAmount, 900000);
  assert.equal(totals.grandTotal, 18900000);

  // Exact proportional split sum invariant
  const shares = distributeAmountExact([1, 1, 1], 10000);
  assert.deepEqual(shares, [3334, 3333, 3333]);
  assert.equal(shares.reduce((a, b) => a + b, 0), 10000);

  // Sync attendees with course invoices (supports both id and attendeeId)
  const synced = syncAttendeesWithInvoices(
    [
      { id: "a1", fullName: "نفر اول", feePaid: false },
      { attendeeId: "a2", fullName: "نفر دوم", feePaid: true }
    ],
    [
      { attendeeIds: ["a1"], netAmount: 1000000, vatAmount: 100000, paidAmount: 1100000 },
      { attendeeIds: ["a2"], netAmount: 1000000, vatAmount: 100000, paidAmount: 500000 }
    ]
  );
  assert.equal(synced[0].feePaid, true);
  assert.equal(synced[1].feePaid, false);

  // CSV roster parse & export build
  const csvSample = "\uFEFFنام و نام خانوادگی,کدملی,تلفن,سازمان,پرداخت,غیبت,تئوری,عملی\nزهرا کریمی,۰۰۱۲۳۴۵۶۷۸,۰۹۱۲۱۱۱۲۲۳۳,فولاد,بله,۱,۹۲,۸۸\n";
  const parsed = parseRosterCsv(csvSample);
  assert.equal(parsed.length, 1);
  assert.equal(parsed[0].fullName, "زهرا کریمی");
  assert.equal(parsed[0].nationalId, "0012345678");
  assert.equal(parsed[0].feePaid, true);
  assert.equal(parsed[0].absentSessions, 1);
  assert.equal(parsed[0].theoryScore, 92);
  assert.equal(parsed[0].practicalScore, 88);

  const builtCsv = buildCsvContent(["ستون ۱", "ستون ۲"], [["الف, ب", "۱۲۳"]]);
  assert.ok(builtCsv.startsWith("\uFEFF"));
  assert.ok(builtCsv.includes('"الف, ب",۱۲۳'));

  // Annual leave remaining days calculation
  const leaveRes = remainingAnnualLeaveDays(
    { id: "st_1", uid: "u_1", annualLeaveDays: 26 },
    [
      { staffId: "st_1", requestType: "ANNUAL_LEAVE", status: "APPROVED", startDateShamsi: "1405/02/10", durationDays: 3 },
      { staffUid: "u_1", leaveType: "استحقاقی", status: "APPROVED", fromDate: "1405/03/01", days: 2 },
      { staffId: "st_1", requestType: "SICK_LEAVE", status: "APPROVED", startDateShamsi: "1405/03/05", durationDays: 5 },
      { staffId: "st_1", requestType: "ANNUAL_LEAVE", status: "PENDING", startDateShamsi: "1405/04/01", durationDays: 4 },
      { staffId: "st_1", requestType: "ANNUAL_LEAVE", status: "APPROVED", startDateShamsi: "1404/11/01", durationDays: 6 }
    ],
    1405
  );
  assert.equal(leaveRes.quota, 26);
  assert.equal(leaveRes.used, 5);
  assert.equal(leaveRes.remaining, 21);
});

test("Public certificate QR verification URLs, legacy payload parsing, and doc ID normalization", () => {
  assert.equal(
    buildCertificateVerifyUrl("pip-1405/1001"),
    "https://oysey1004-lab.github.io/pipj/?verify=PIP-1405-1001"
  );
  assert.equal(
    buildCertificateVerifyUrl("PIP-1405-1001", "https://example.com/portal/index.html"),
    "https://example.com/portal/index.html?verify=PIP-1405-1001"
  );
  assert.equal(
    buildCertificateVerifyUrl("PIP-1405-1001", "https://example.com/portal?mode=public"),
    "https://example.com/portal?mode=public&verify=PIP-1405-1001"
  );

  // Extract from pipj.ir URL QR payloads, legacy github.io / PARHAM-CERT payloads, and Persian digits
  assert.equal(
    extractCertCodeFromScan("https://pipj.ir/?verify=PIP-1405-1001"),
    "PIP-1405-1001"
  );
  assert.equal(
    extractCertCodeFromScan("https://oysey1004-lab.github.io/pipj/?verify=PIP-1405-1001"),
    "PIP-1405-1001"
  );
  assert.equal(
    extractCertCodeFromScan("https://oysey1004-lab.github.io/pipj/app.html?cert=PIP-1405-202"),
    "PIP-1405-202"
  );
  assert.equal(
    extractCertCodeFromScan("PARHAM-CERT|PIP-1405-303|TRN-1405-101"),
    "PIP-1405-303"
  );
  assert.equal(normalizeCertDocId("PARHAM-CERT|pip/۱۴۰۵-۴۰۴|P-1405-101"), "PIP-1405-404");
  assert.equal(normalizeCertDocId("https://pipj.ir/?verify=pip_1405-99"), "PIP_1405-99");
});

test("Public website showcase defaults, extended CMS fields, WhatsApp normalization & size estimation", () => {
  assert.equal(normalizeWhatsappNumber("09161112233"), "989161112233");
  assert.equal(normalizeWhatsappNumber("۰۹۱۶ ۱۱۱ ۲۲۳۳"), "989161112233");
  assert.equal(normalizeWhatsappNumber("+98 916 111 2233"), "989161112233");
  assert.equal(normalizeWhatsappNumber("00989161112233"), "989161112233");
  assert.equal(normalizeWhatsappNumber("9161112233"), "989161112233");
  assert.equal(normalizeWhatsappNumber("123"), "");

  const def = defaultPublicSiteData({
    name: "پرهام ایمن پرداز جنوب",
    phone: "061-33334444",
    email: "info@pipj.ir",
    addr: "اهواز",
    post: "6134611111",
    reg: "3006",
    lic: "HSE-99",
    web: "https://pipj.ir"
  });
  assert.equal(def.siteId, "main");
  assert.equal(def.companyName, "پرهام ایمن پرداز جنوب");
  assert.equal(def.publicPhone, "061-33334444");
  assert.equal(def.publicPostalCode, "6134611111");
  assert.equal(def.publicWebsite, "https://pipj.ir");
  assert.ok(def.publicRegInfo.includes("3006") && def.publicRegInfo.includes("HSE-99"));
  assert.ok(def.heroTitle.length > 10);
  assert.ok(def.brandSubtitle.length > 5);
  assert.equal(def.erpLoginLabel, "ورود همکاران (ERP)");
  assert.equal(def.services.length, 9);
  assert.equal(def.aboutPillars.length, 4);
  assert.equal(def.processSteps.length, 4);
  assert.equal(def.faqs.length, 4);
  assert.equal(def.visibility.showErpLogin, true);
  assert.equal(def.visibility.showVerifyBox, true);
  assert.equal(def.visibility.showContact, true);

  const oversizedProjects = Array.from({ length: 40 }, (_, i) => ({
    id: `p_${i}`,
    title: `پروژه ${i}`,
    domain: "بازرسی فنی",
    sector: "نفت و گاز",
    year: "۱۴۰۴",
    scopeSummary: "تست و بازرسی"
  }));
  const clean = normalizePublicSitePayload(
    {
      companyName: "  ",
      heroTitle: "عنوان سفارشی صفحه اول",
      brandSubtitle: "زیرعنوان جدید برند",
      erpLoginLabel: "ورود پرسنل شرکت",
      publicMobile: "09161112233",
      publicWhatsapp: "09161112233",
      publicTelegram: "@parham_hse",
      publicInstagram: "parham.hse",
      publicPostalCode: "6134699999",
      publicRegInfo: "ثبت ۳۰۰۶ • گواهینامه ایمنی",
      seoTitle: "عنوان سئو سفارشی",
      seoDescription: "توضیحات متا سئو",
      servicesTitle: "خدمات ۹ گانه بازرسی",
      visibility: { showErpLogin: false, showExamBox: false, showGallery: false },
      projects: [...oversizedProjects, { title: "" }],
      gallery: [{ title: "empty" }, { title: "valid", imageBase64: "AAA" }],
      clientLogos: [{ name: "شرکت الف", imageBase64: "BBB" }, { name: "", imageBase64: "" }],
      services: [
        { title: "خدمت تستی اول", category: "INSPECTION", bullets: ["بند ۱", "بند ۲"] },
        { title: "" }
      ],
      faqs: [
        { question: "سوال اول؟", answer: "پاسخ اول" },
        { question: "ناقص", answer: "" }
      ]
    },
    { name: "شرکت پرهام ایمن پرداز جنوب" }
  );

  assert.equal(clean.companyName, "شرکت پرهام ایمن پرداز جنوب");
  assert.equal(clean.heroTitle, "عنوان سفارشی صفحه اول");
  assert.equal(clean.brandSubtitle, "زیرعنوان جدید برند");
  assert.equal(clean.erpLoginLabel, "ورود پرسنل شرکت");
  assert.equal(clean.publicMobile, "09161112233");
  assert.equal(clean.publicTelegram, "@parham_hse");
  assert.equal(clean.publicInstagram, "parham.hse");
  assert.equal(clean.publicPostalCode, "6134699999");
  assert.equal(clean.publicRegInfo, "ثبت ۳۰۰۶ • گواهینامه ایمنی");
  assert.equal(clean.seoTitle, "عنوان سئو سفارشی");
  assert.equal(clean.seoDescription, "توضیحات متا سئو");
  assert.equal(clean.servicesTitle, "خدمات ۹ گانه بازرسی");
  assert.equal(clean.visibility.showErpLogin, false);
  assert.equal(clean.visibility.showExamBox, false);
  assert.equal(clean.visibility.showGallery, false);
  assert.equal(clean.visibility.showServices, true);
  assert.equal(clean.projects.length, 25);
  assert.equal(clean.gallery.length, 1);
  assert.equal(clean.clientLogos.length, 1);
  assert.equal(clean.services.length, 1);
  assert.equal(clean.faqs.length, 1);
  assert.ok(estimatePublicSiteBytes(clean) > 200);
});

test("Multi-equipment identifiers, duplicate rows, batch expansion, and cross-platform test evaluation", () => {
  assert.equal(suggestNextEquipmentIdentifier("", []), "مورد ۲");
  assert.equal(suggestNextEquipmentIdentifier("MDP-01", ["MDP-01", "mdp-02"]), "MDP-03");
  assert.equal(suggestNextEquipmentIdentifier("چاه ارت کمکی ۱", ["چاه ارت کمکی 1"]), "چاه ارت کمکی ۲");

  assert.deepEqual(expandEquipmentIdentifiers("تابلو برق", 3, []), ["تابلو برق ۱", "تابلو برق ۲", "تابلو برق ۳"]);
  assert.deepEqual(expandEquipmentIdentifiers("RCD-01", 3, ["RCD-02"]), ["RCD-01", "RCD-03", "RCD-04"]);

  const rows = [
    { label: "تست RCD", operator: "<=", limit: "300", measured: "210", value: "210", identifier: "RCD-01", note: "طبقه اول" }
  ];
  const dup = duplicateTestResultRow(rows, 0);
  assert.equal(dup.length, 2);
  assert.equal(dup[1].identifier, "RCD-02");
  assert.equal(dup[1].value, "");
  assert.equal(dup[1].measured, "");
  assert.equal(dup[0].measured, "210");

  assert.deepEqual(distinctTestIdentifiers(dup), ["RCD-01", "RCD-02"]);
  assert.equal(evaluateTestItem({ operator: "<=", measured: "210", limit: "300" }).status, "PASS");
  assert.equal(evaluateTestItem({ operator: "manual", manualResult: "مردود" }).status, "FAIL");

  // mergeTemplateTests collapses redundant empty duplicates while preserving entered rows & identifiers
  const stdMerge = [
    { label: "مقاومت چاه ارت", unit: "Ω", operator: "<=", defaultLimit: "2", equipTypeFilter: "ind" },
    { label: "تست RCD", unit: "ms", operator: "<=", defaultLimit: "300", equipTypeFilter: "ind" }
  ];
  const merged = mergeTemplateTests(
    [
      { label: "مقاومت چاه ارت", value: "", identifier: "" },
      { label: "مقاومت چاه  ارت", value: "", identifier: "" },
      { label: "تست RCD", value: "210", measured: "210", identifier: "RCD-01" },
      { label: "تست RCD", value: "250", measured: "250", identifier: "RCD-02" }
    ],
    stdMerge
  );
  assert.equal(merged.length, 3);
  assert.equal(merged.filter((r) => normalizeTestLabelKey(r.label) === "مقاومت چاه ارت").length, 1);
  assert.equal(merged.filter((r) => normalizeTestLabelKey(r.label) === "تست RCD").length, 2);
});

test("summarizeWebSyncState accurately reflects server sync, cache-only, pending writes, offline, and listener errors", () => {
  assert.equal(summarizeWebSyncState({}, true, false).kind, "CACHE_ONLY");
  assert.equal(summarizeWebSyncState({ cases: { fromCache: true, hasPendingWrites: false, error: "" } }, true, false).mode, "pending");
  assert.equal(summarizeWebSyncState({ cases: { fromCache: false, hasPendingWrites: true, error: "" } }, true, false).kind, "PENDING_UPLOAD");
  assert.equal(summarizeWebSyncState({ cases: { fromCache: false, hasPendingWrites: false, error: "" } }, true, false).kind, "SYNCED");
  assert.equal(summarizeWebSyncState({ cases: { fromCache: false, hasPendingWrites: false, error: "" } }, false, false).kind, "OFFLINE");
  const errState = summarizeWebSyncState({
    workspaces: { fromCache: false, hasPendingWrites: false, error: "" },
    cases: { fromCache: true, hasPendingWrites: false, error: "permission-denied" }
  }, true, false);
  assert.equal(errState.kind, "ERROR");
  assert.equal(errState.mode, "offline");
  assert.equal(errState.errorMessage, "permission-denied");
});

test("resolveSingleActiveWorkspace resolves deterministically across activeWorkspaceId, adminLock, and timestamps", () => {
  const wsList = [
    { id: "ws_a", name: "فضای قدیم", createdAt: { seconds: 100 }, updatedAt: { seconds: 200 } },
    { id: "ws_b", name: "فضای جدید", createdAt: { seconds: 300 }, updatedAt: { seconds: 500 } },
    { id: "ws_c", name: "فضای قفل ادمین", createdAt: { seconds: 150 }, updatedAt: { seconds: 250 } }
  ];

  // Priority 1: saved activeWorkspaceId
  assert.equal(resolveSingleActiveWorkspace(wsList, "ws_a", "ws_c")?.id, "ws_a");

  // Priority 2: adminLock.workspaceId when activeWorkspaceId missing/invalid
  assert.equal(resolveSingleActiveWorkspace(wsList, "", "ws_c")?.id, "ws_c");
  assert.equal(resolveSingleActiveWorkspace(wsList, "ws_deleted", "ws_c")?.id, "ws_c");

  // Priority 3: newest updatedAt, then createdAt, then id
  assert.equal(resolveSingleActiveWorkspace(wsList, "", "")?.id, "ws_b");
  assert.equal(
    resolveSingleActiveWorkspace(
      [
        { id: "ws_z", updatedAt: 1000, createdAt: 100 },
        { id: "ws_m", updatedAt: 1000, createdAt: 200 }
      ],
      "",
      ""
    )?.id,
    "ws_m"
  );
  assert.equal(resolveSingleActiveWorkspace([], "ws_a", "ws_c"), null);
});

test("inspection report header-matched logo list normalization, reordering, and contact footer formatting", () => {
  assert.equal(MAX_REPORT_SIDEBAR_LOGOS, 12);
  const raw = Array.from({ length: 15 }, (_, i) => `  logo_${i + 1}  `).concat(["", "   "]);
  const normalized = normalizeReportSidebarLogos(raw);
  assert.equal(normalized.length, 12);
  assert.equal(normalized[0], "logo_1");
  assert.equal(normalized[11], "logo_12");

  const movedDown = moveReportSidebarLogo(["A", "B", "C"], 0, 1);
  assert.deepEqual(movedDown, ["B", "A", "C"]);
  const movedUp = moveReportSidebarLogo(movedDown, 2, -1);
  assert.deepEqual(movedUp, ["B", "C", "A"]);

  const footer = formatInspectionReportFooter({
    name: "پرهام ایمن پرداز جنوب",
    addr: "اهواز، کیانپارس",
    phone: "061-33334444",
    web: "https://pipj.ir"
  });
  assert.ok(footer.includes("اهواز، کیانپارس"));
  assert.ok(footer.includes("۰۶۱-۳۳۳۳۴۴۴۴"));
  assert.ok(footer.includes("https://pipj.ir"));
  assert.ok(!footer.includes("پرهام ایمن پرداز جنوب"));

  const fallbackFooter = formatInspectionReportFooter({ examPortalBaseUrl: "https://oysey1004-lab.github.io/pipj/" });
  assert.ok(fallbackFooter.includes("https://oysey1004-lab.github.io/pipj/"));
});

test("unified inspection report signature slots resolve dynamically (1..4) and serialize stampAttachment", () => {
  const def = defaultSealConfigForScope("INSPECTION_REPORT");
  assert.equal(def.stampAttachment, "SIGNATURES");
  assert.equal(def.includeDirectorSig, false);
  assert.equal(def.elements.SELLER_BOX.visible, true);
  assert.equal(def.elements.THIRD_BOX.visible, true);
  assert.equal(def.elements.CLIENT_BOX.visible, true);

  const ws = {
    name: "پرهام ایمن پرداز جنوب",
    techDirectorName: "مهندس فنی نمونه",
    directorName: "مدیرعامل نمونه",
    techDirectorSignatureBase64: "dGVjaA==",
    directorSignatureBase64: "ZGly"
  };

  // Default INSPECTION_REPORT keeps 3 compartments (Inspector, Tech Director, Client) so manual wet-ink boxes appear even without strokes
  const defaultSlots = resolveUnifiedInspectionSlots(def, ws, {
    sellerSignerNameFallback: "بازرس الف",
    clientSignerNameFallback: "کارفرمای ب",
    isEditorPreview: false
  });
  assert.deepEqual(defaultSlots.map((s) => s.key), ["INSPECTOR", "TECH_DIRECTOR", "CLIENT"]);
  assert.equal(defaultSlots[0].signerName, "بازرس الف");
  assert.equal(defaultSlots[1].signerName, "مهندس فنی نمونه");
  assert.equal(defaultSlots[2].signerName, "کارفرمای ب");

  // Hiding THIRD_BOX & CLIENT_BOX narrows to 1 inspector slot
  const minCfg = {
    ...def,
    elements: {
      ...def.elements,
      THIRD_BOX: { ...def.elements.THIRD_BOX, visible: false },
      CLIENT_BOX: { ...def.elements.CLIENT_BOX, visible: false }
    }
  };
  const minSlots = resolveUnifiedInspectionSlots(minCfg, { name: "تست" }, { isEditorPreview: false });
  assert.deepEqual(minSlots.map((s) => s.key), ["INSPECTOR"]);

  // Adding includeDirectorSig expands to 4 slots; turning off showSignature preserves compartment but omits image/stroke
  const fourCfg = {
    ...def,
    includeDirectorSig: true,
    elements: {
      ...def.elements,
      THIRD_BOX: { ...def.elements.THIRD_BOX, showSignature: false, signerName: "مسئول فنی اختصاصی" }
    }
  };
  const fourSlots = resolveUnifiedInspectionSlots(fourCfg, ws, {
    expertSigStroke: "0.1,0.2;0.6,0.7",
    clientSigStroke: "0.2,0.3;0.7,0.8",
    isEditorPreview: false
  });
  assert.deepEqual(fourSlots.map((s) => s.key), ["INSPECTOR", "TECH_DIRECTOR", "DIRECTOR", "CLIENT"]);
  assert.equal(fourSlots[0].strokeData, "0.1,0.2;0.6,0.7");
  assert.equal(fourSlots[1].showSignature, false);
  assert.equal(fourSlots[1].imageBase64, "");
  assert.equal(fourSlots[1].signerName, "مسئول فنی اختصاصی");
  assert.equal(fourSlots[2].imageBase64, "ZGly");
  assert.equal(fourSlots[3].strokeData, "0.2,0.3;0.7,0.8");

  // JSON round-trip preserves CERTIFICATE attachment, showSignature, signerName, includeDirectorSig, and stamp coordinates
  const layouts = parseSealLayouts("");
  layouts.INSPECTION_REPORT = {
    ...fourCfg,
    stampAttachment: "CERTIFICATE",
    alwaysShowClientSlot: true,
    elements: {
      ...fourCfg.elements,
      COMPANY_STAMP: { ...fourCfg.elements.COMPANY_STAMP, x: 0.28, y: 0.44, scale: 1.15, visible: true }
    }
  };
  const json = serializeSealLayouts(layouts);
  const parsed = parseSealLayouts(json);
  const rt = parsed.INSPECTION_REPORT;
  assert.equal(rt.stampAttachment, "CERTIFICATE");
  assert.equal(rt.alwaysShowClientSlot, true);
  assert.equal(rt.includeDirectorSig, true);
  assert.equal(rt.elements.THIRD_BOX.showSignature, false);
  assert.equal(rt.elements.THIRD_BOX.signerName, "مسئول فنی اختصاصی");
  assert.ok(Math.abs(rt.elements.COMPANY_STAMP.x - 0.28) < 0.002);
  assert.ok(Math.abs(rt.elements.COMPANY_STAMP.y - 0.44) < 0.002);
});

test("independent signature sigScale and unifiedBoxScale clamp, propagate per role, and survive JSON round-trip", () => {
  const layouts = parseSealLayouts("");
  const insp = layouts.INSPECTION_REPORT;
  assert.equal(insp.unifiedBoxScale, 1.0);
  assert.equal(insp.elements.SELLER_BOX.sigScale, 1.0);

  const customized = {
    ...insp,
    includeDirectorSig: true,
    unifiedBoxScale: 1.55,
    elements: {
      ...insp.elements,
      SELLER_BOX: { ...insp.elements.SELLER_BOX, scale: 1.85, sigScale: 0.65 },
      THIRD_BOX: { ...insp.elements.THIRD_BOX, scale: 0.70, sigScale: 1.45 },
      SELLER_SIG_IMG: { ...insp.elements.SELLER_SIG_IMG, scale: 1.30 },
      CLIENT_BOX: { ...insp.elements.CLIENT_BOX, scale: 1.60, sigScale: 0.80 }
    }
  };
  layouts.INSPECTION_REPORT = customized;
  layouts.INVOICE = {
    ...layouts.INVOICE,
    elements: {
      ...layouts.INVOICE.elements,
      CLIENT_BOX: { ...layouts.INVOICE.elements.CLIENT_BOX, scale: 1.90, sigScale: 0.55 }
    }
  };

  const json = serializeSealLayouts(layouts);
  const parsed = parseSealLayouts(json);
  const rtInsp = parsed.INSPECTION_REPORT;
  assert.ok(Math.abs(rtInsp.unifiedBoxScale - 1.55) < 0.002);
  assert.ok(Math.abs(rtInsp.elements.SELLER_BOX.scale - 1.85) < 0.002);
  assert.ok(Math.abs(rtInsp.elements.SELLER_BOX.sigScale - 0.65) < 0.002);
  assert.ok(Math.abs(rtInsp.elements.THIRD_BOX.sigScale - 1.45) < 0.002);
  assert.ok(Math.abs(rtInsp.elements.SELLER_SIG_IMG.scale - 1.30) < 0.002);
  assert.ok(Math.abs(rtInsp.elements.CLIENT_BOX.sigScale - 0.80) < 0.002);
  assert.ok(Math.abs(parsed.INVOICE.elements.CLIENT_BOX.scale - 1.90) < 0.002);
  assert.ok(Math.abs(parsed.INVOICE.elements.CLIENT_BOX.sigScale - 0.55) < 0.002);

  const slots = resolveUnifiedInspectionSlots(
    rtInsp,
    { name: "تست", techDirectorSignatureBase64: "dGVjaA==", directorSignatureBase64: "ZGly" },
    { expertSigStroke: "0.1,0.2;0.5,0.6", clientSigStroke: "0.2,0.3;0.7,0.8", isEditorPreview: false }
  );
  assert.deepEqual(slots.map((s) => s.key), ["INSPECTOR", "TECH_DIRECTOR", "DIRECTOR", "CLIENT"]);
  assert.ok(Math.abs(slots[0].sigScale - 0.65) < 0.002);
  assert.ok(Math.abs(slots[1].sigScale - 1.45) < 0.002);
  assert.ok(Math.abs(slots[2].sigScale - 1.30) < 0.002);
  assert.ok(Math.abs(slots[3].sigScale - 0.80) < 0.002);
});

test("manual test evaluation, clearing stale FAIL, Blackout alias migration, checklist normalization & print parity", () => {
  // Manual result with PASS / قبول
  const passItem = { operator: "manual", manualResult: "قبول", value: "", status: "FAIL" };
  assert.equal(normalizeManualResult("PASS"), "قبول");
  assert.equal(normalizeManualResult("نامنطبق"), "مردود");
  assert.equal(normalizeManualResult("N/A"), "عدم شمول");
  assert.equal(hasEnteredTestValue(passItem), true);
  assert.deepEqual(evaluateTestItem(passItem), { status: "PASS", labelFa: "قبول" });

  // Clearing manualResult or measured value ignores stale status="FAIL"
  const clearedManual = { operator: "manual", manualResult: "", value: "", status: "FAIL" };
  assert.equal(hasEnteredTestValue(clearedManual), false);
  assert.deepEqual(evaluateTestItem(clearedManual), { status: null, labelFa: "" });

  const clearedNumeric = { operator: "<=", limit: "2", measured: "", value: "", status: "FAIL" };
  assert.equal(hasEnteredTestValue(clearedNumeric), false);
  assert.deepEqual(evaluateTestItem(clearedNumeric), { status: null, labelFa: "" });

  // Legacy "Blackout" alias migrates to canonical label and collapses ghost duplicates without reappearing as مردود
  const legacyBlackoutLabel = "تست نجات اضطراری (Blackout / UPS / چرخ دستی / شیر دستی)";
  const canonicalLabel = "تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)";
  assert.equal(canonicalTestLabel(legacyBlackoutLabel), canonicalLabel);

  const mergedBlackout = mergeTemplateTests(
    [
      { label: legacyBlackoutLabel, operator: "manual", manualResult: "قبول", status: "FAIL" },
      { label: canonicalLabel, operator: "manual", manualResult: "", value: "", status: "FAIL" }
    ],
    [{ label: canonicalLabel, operator: "manual", defaultLimit: "عملکرد کامل", equipTypeFilter: "traction" }]
  );
  assert.equal(mergedBlackout.length, 1);
  assert.equal(mergedBlackout[0].label, canonicalLabel);
  assert.equal(mergedBlackout[0].manualResult, "قبول");
  assert.equal(mergedBlackout[0].status, "PASS");

  // Checklist normalization & printable filtering
  assert.equal(normalizeChecklistAnswer("PASS"), "منطبق");
  assert.equal(normalizeChecklistAnswer("FAIL"), "نامنطبق");
  assert.equal(normalizeChecklistAnswer("NA"), "عدم شمول");
  assert.equal(isPrintableChecklistAnswer("PASS"), true);
  assert.equal(isPrintableChecklistAnswer("عدم شمول"), false);
  assert.equal(isPrintableChecklistAnswer("NA"), false);

  // Overall case result respects cleared items and fails on مردود / نامنطبق
  assert.equal(computeCaseOverallResult([passItem], { C1: "PASS" }), "تأیید و منطبق با استاندارد");
  assert.equal(computeCaseOverallResult([clearedManual], { C1: "منطبق" }), "تأیید و منطبق با استاندارد");
  assert.equal(computeCaseOverallResult([clearedManual], { C1: "عدم شمول" }), "");
  assert.equal(computeCaseOverallResult([passItem], { C1: "FAIL" }), "عدم انطباق / نیازمند اصلاح");
  assert.equal(computeCaseOverallResult([{ operator: "manual", manualResult: "مردود" }], {}), "عدم انطباق / نیازمند اصلاح");

  // Print stylesheet & studio report isolate modal from page chrome, prevent sidebar overlap, and sync failure/filter logic
  const css = fs.readFileSync("./docs/styles-erp.css", "utf8");
  assert.ok(css.includes("body:has(#modalBackdrop.open) > :not(#modalBackdrop)"));
  assert.ok(css.includes("body.printing-modal > :not(#modalBackdrop)"));
  assert.ok(css.includes(".cert-report-shell.cert-theme-fail"));
  assert.ok(css.includes("body.printing-cert-report .cert-print-layout-table > tbody > tr > td.cert-print-body-cell"));
  assert.ok(css.includes("padding: 0 27.5mm 0 0 !important"));
  assert.ok(css.includes("body.printing-cert-report::before"));
  assert.ok(css.includes("body.printing-cert-report.printing-cert-fail::before"));
  assert.ok(css.includes("body.printing-landscape-cert"));

  const studioJs = fs.readFileSync("./docs/erp-docs-studio.js", "utf8");
  assert.ok(studioJs.includes("hasEnteredTestValue(t)"));
  assert.ok(studioJs.includes("isPrintableChecklistAnswer(v)"));
  assert.ok(studioJs.includes("cert-theme-fail"));
  assert.ok(studioJs.includes("function renderCertHeaderHtml("));
  assert.ok(!studioJs.slice(studioJs.indexOf("function renderCertHeaderHtml("), studioJs.indexOf("function renderA4HeaderHtml(")).includes("شناسه ملی"));
  assert.ok(studioJs.includes("printing-cert-fail"));
  assert.ok(studioJs.includes("baseSizePx: 74"));

  const appJs = fs.readFileSync("./docs/app.js", "utf8");
  assert.ok(!appJs.includes('scoreOrResult: caseItem.overallResult || "PASS"'));
  assert.ok(!appJs.includes('lastInspectionResult || "PASS"'));

  const indexHtml = fs.readFileSync("./docs/index.html", "utf8");
  assert.ok(indexHtml.includes("INSO 6303-1"));
  assert.ok(indexHtml.includes("dispScoreRes"));
});

test("InspectionCase itemized project expenses and unrestricted commission editing parity", () => {
  // effectiveCaseFieldExpenses prioritizes itemized caseExpenses when non-empty, else falls back to flat fieldExpenseAmount
  assert.equal(effectiveCaseFieldExpenses({ fieldExpenseAmount: 1200000 }), 1200000);
  assert.equal(
    effectiveCaseFieldExpenses({
      fieldExpenseAmount: 500000,
      caseExpenses: [
        { id: "e1", title: "ایاب و ذهاب", amount: 800000, dateShamsi: "1404/10/01" },
        { id: "e2", title: "تجهیزات مصرفی", amount: 450000, dateShamsi: "1404/10/02" }
      ]
    }),
    1250000
  );

  // Linked case expenses & edited commission feed into Contract P&L
  const pnl = computeContractPnl(
    { id: "ct1", initialAmount: 100000000, boqItems: [], addenda: [] },
    [{ status: "APPROVED", grossAmount: 50000000, vatAmount: 0, netPayable: 50000000, paidAmount: 50000000 }],
    [],
    [],
    [],
    [],
    [
      {
        id: "c1",
        contractId: "ct1",
        caseNo: "P-1404-10",
        commissionAmount: 9000000,
        fieldExpenseAmount: 1250000,
        caseExpenses: [
          { id: "e1", title: "ایاب و ذهاب", amount: 800000 },
          { id: "e2", title: "ابزار", amount: 450000 }
        ]
      }
    ],
    []
  );
  assert.equal(pnl.totalCosts, 10250000);
  assert.equal(pnl.netProfit, 39750000);

  // Web app actions & modals support caseExpenses and editing commission up to stage 4
  const appJs = fs.readFileSync("./docs/app.js", "utf8");
  assert.ok(appJs.includes('"caseExpenses"'));
  assert.ok(appJs.includes("async addCaseExpense("));
  assert.ok(appJs.includes("async removeCaseExpense("));
  assert.ok(appJs.includes("async updateCaseCommission("));

  const modalsJs = fs.readFileSync("./docs/erp-modals.js", "utf8");
  assert.ok(modalsJs.includes('id="cfEditCommBtn"'));
  assert.ok(modalsJs.includes('id="cfAddExpBtn"'));
  assert.ok(modalsJs.includes("data-del-caseexp"));
});

test("All 9 document scopes use unified frame, per-signer dual toggles, editable auto names, and remove global PDF stamp switch", () => {
  const ws = {
    name: "پرهام ایمن پرداز جنوب",
    directorName: "مهندس رضایی",
    techDirectorName: "مهندس کاظمی",
    directorSignatureBase64: "ZGly",
    techDirectorSignatureBase64: "dGVjaA=="
  };

  // Every one of the 9 scopes produces unified signature slots
  for (const scopeDef of DOCUMENT_SEAL_SCOPES) {
    const cfg = defaultSealConfigForScope(scopeDef.key);
    const slots = resolveUnifiedSlots(scopeDef.key, cfg, ws, {
      sellerSignerNameFallback: scopeDef.key === "INSPECTION_REPORT" ? "مهندس احمدی" : "",
      clientSignerNameFallback: "کارفرمای نمونه"
    });
    assert.ok(slots.length >= 1, `expected >= 1 unified slot for ${scopeDef.key}`);
  }

  // Dual toggle test: frame visible=true & showSignature=false keeps slot + auto/custom signerName for wet ink without drawing digital sig
  const invCfg = defaultSealConfigForScope("INVOICE");
  invCfg.elements.SELLER_BOX.visible = true;
  invCfg.elements.SELLER_BOX.showSignature = false;
  invCfg.elements.CLIENT_BOX.visible = true;
  invCfg.elements.CLIENT_BOX.showSignature = true;
  invCfg.elements.CLIENT_BOX.signerName = "نماینده سفارشی";

  const autoNames = resolveAutoSignerNames("INVOICE", invCfg, ws, { clientSignerNameFallback: "خریدار الف" });
  assert.equal(autoNames.sellerAutoName, "مهندس رضایی");
  assert.equal(autoNames.clientAutoName, "خریدار الف");

  const dualSlots = resolveUnifiedSlots("INVOICE", invCfg, ws, {
    clientDigitalSigBase64: "Y2xpZW50",
    clientSignerNameFallback: "خریدار الف"
  });
  assert.equal(dualSlots.length, 2);
  assert.equal(dualSlots[0].showSignature, false);
  assert.equal(dualSlots[0].imageBase64, "");
  assert.equal(dualSlots[0].signerName, "مهندس رضایی");
  assert.equal(dualSlots[1].showSignature, true);
  assert.equal(dualSlots[1].imageBase64, "Y2xpZW50");
  assert.equal(dualSlots[1].signerName, "نماینده سفارشی");

  // Legacy migration: SELLER_SIG_IMG.visible=false maps to SELLER_BOX.showSignature=false
  const migrated = parseSealLayouts(JSON.stringify({
    SELLER_BOX: { x: 0.65, y: 0.5, scale: 1, visible: true },
    SELLER_SIG_IMG: { x: 0.66, y: 0.54, scale: 1, visible: false }
  }));
  assert.equal(migrated.INVOICE.elements.SELLER_BOX.showSignature, false);

  // Global digital stamp toggle removed from Web settings & PDF studio uses unified frame everywhere
  const viewsJs = fs.readFileSync("./docs/erp-views.js", "utf8");
  assert.equal(viewsJs.includes("wsUseDigitalStamp"), false);
  const appJs = fs.readFileSync("./docs/app.js", "utf8");
  assert.equal(appJs.includes("wsUseDigitalStamp"), false);
  const studioJs = fs.readFileSync("./docs/erp-docs-studio.js", "utf8");
  assert.ok(studioJs.includes("cert-unified-sig-box"));
  assert.ok(studioJs.includes("data-toggle-box"));
  assert.ok(studioJs.includes("data-toggle-sig"));
  assert.ok(studioJs.includes("data-slot-name"));
  assert.equal(studioJs.includes("renderPartyBoxHtml"), false);
});

test("Fiscal config, Eidi, Sanavat, 7x SSO cap, staff loan deduction, and bank sub-ledgers", () => {
  const cfg = parseFiscalConfig(serializeFiscalConfig({ fiscalYear: 1405, vatPercent: 10, ssoMinDailyWageRial: 3463656, eidiTaxExemptRial: 144000000 }));
  assert.equal(cfg.fiscalYear, 1405);
  assert.equal(cfg.ssoMaxWageMultiplier, 7);

  // Eidi capped at 3x monthly minimum wage (3,463,656 * 90 = 311,729,040)
  const eidi = computeEidiAmount(200000000, 12, cfg);
  assert.equal(eidi, 3463656 * 30 * 3);
  assert.equal(computeEidiTax(eidi, cfg), Math.round((eidi - 144000000) * 0.1));
  assert.equal(computeSanavatAmount(150000000, 6), 75000000);

  // High-earning employee hits 7x SSO daily wage cap (3,463,656 * 7 * 30 = 727,367,760)
  const highStaff = {
    id: "st_hi",
    name: "مهندس کمالی",
    personnelCode: "101",
    baseSalary: 800000000,
    housingAllowance: 20000000,
    foodAllowance: 14000000,
    childAllowance: 10000000,
    maritalAllowance: 5000000,
    insured: true
  };
  const slip = computePayrollSlip(highStaff, {
    workedDays: 30,
    sanavatPay: 50000000,
    eidiPay: 244000000,
    loanInstallmentDeduction: 15000000,
    loanId: "loan_1",
    fiscalConfig: cfg
  });
  assert.equal(slip.insurableWage, 3463656 * 7 * 30);
  assert.equal(slip.employeeInsurance, Math.round(slip.insurableWage * 0.07));
  assert.equal(slip.employerBaseIns, Math.round(slip.insurableWage * 0.2));
  assert.equal(slip.employerUnempIns, Math.round(slip.insurableWage * 0.03));
  assert.equal(slip.eidiTax, Math.round((244000000 - 144000000) * 0.1));
  assert.equal(slip.loanInstallmentDeduction, 15000000);

  const run = { periodLabel: "1405/12", slips: [slip] };
  const jLines = buildPayrollJournalLines(run, false, "1102");
  assert.equal(isJournalBalanced(jLines), true);
  assert.ok(jLines.some((l) => l.accountCode === "5115" && l.debit === 294000000));
  assert.ok(jLines.some((l) => l.accountCode === "1600" && l.credit === 15000000));

  const disbLines = buildPayrollDisbursementJournalLines(run, "1102");
  assert.equal(isJournalBalanced(disbLines), true);
  assert.equal(disbLines[1].accountCode, "1102");
  assert.equal(isBankAccountCode("1102"), true);
  assert.equal(isBankAccountCode("1100"), true);
  assert.equal(isBankAccountCode("1200"), false);
});

test("Fixed assets Art. 149 depreciation, 1790 contra-asset summary, and staff loan grant", () => {
  const straightAsset = {
    id: "ast_1",
    name: "دستگاه ارت‌تستر",
    purchaseDateShamsi: "1405/07/01", // 6 months remaining in year 1405 (13-7=6 -> 6/12)
    purchaseCost: 120000000,
    salvageValue: 0,
    usefulLifeYears: 5,
    depreciationMethod: "STRAIGHT_LINE",
    accumulatedDepreciation: 0,
    lastDepreciationYear: 0,
    disposed: false
  };
  assert.equal(computeAssetAnnualDepreciation(straightAsset, 1405), 12000000);

  const dbAsset = {
    id: "ast_2",
    name: "لپ‌تاپ مهندسی",
    purchaseDateShamsi: "1404/01/01",
    purchaseCost: 100000000,
    salvageValue: 0,
    depreciationMethod: "DECLINING_BALANCE",
    annualRatePercent: 30,
    accumulatedDepreciation: 30000000,
    lastDepreciationYear: 1404,
    disposed: false
  };
  assert.equal(computeAssetAnnualDepreciation(dbAsset, 1405), 21000000);
  assert.equal(computeAssetAnnualDepreciation(dbAsset, 1404), 0);

  const depLines = buildDepreciationJournalLines([straightAsset, dbAsset], 1405);
  assert.equal(isJournalBalanced(depLines), true);
  assert.equal(depLines[0].accountCode, "5700");
  assert.equal(depLines[1].accountCode, "1790");
  assert.equal(depLines[0].debit, 33000000);

  const loanLines = buildStaffLoanGrantJournalLines({ staffName: "علی", principalAmount: 50000000 }, "1101");
  assert.equal(isJournalBalanced(loanLines), true);
  assert.equal(loanLines[1].accountCode, "1101");

  const summary = computeFinancialSummary([
    { voided: false, costCenter: "GENERAL", lines: [{ accountCode: "1700", debit: 220000000, credit: 0 }, { accountCode: "1101", debit: 0, credit: 220000000 }] },
    { voided: false, costCenter: "GENERAL", lines: depLines }
  ]);
  assert.equal(summary.fixedAssetsNet, 220000000 - 33000000);
});

test("Moadian export, Quarterly 169, SSO DSKKAR/DSKWOR, WP/WS, 8-col TB, Sub-ledgers, Bank Reconcile & Annual Tax Dossier", () => {
  const clients = [{ id: "cli_1", name: "پتروشیمی الف", personType: "LEGAL", nid: "10100123456", eco: "411112222333", post: "7711111111" }];
  const suppliers = [{ id: "sup_1", name: "تأمین تجهیزات ب", personType: "LEGAL", nid: "10200999888", eco: "411223334444", post: "1112223334" }];
  const services = [{ code: "earthing", moadianServiceId: "2330001234567" }, { code: "training", moadianServiceId: "2330007654321" }];
  const cases = [{
    id: "cas_1",
    caseNo: "P-1405-101",
    stage: 1,
    dateShamsi: "1405/02/15",
    clientId: "cli_1",
    clientName: "پتروشیمی الف",
    serviceCode: "earthing",
    serviceName: "بازرسی ارت",
    netAmount: 100000000,
    vatAmount: 10000000,
    paidAmount: 60000000,
    discount: 0,
    expertId: "st_1",
    commissionAmount: 20000000
  }];
  const contracts = [{ id: "cnt_1", contractCode: "CNT-1405-1", clientId: "cli_1", clientName: "پتروشیمی الف", ssoWorkshopCode: "1234567890", ssoContractRowCode: "001" }];
  const statements = [{
    id: "ps_1",
    contractId: "cnt_1",
    clientId: "cli_1",
    clientName: "پتروشیمی الف",
    statementCode: "PS-1",
    statementNo: 1,
    approvedDateShamsi: "1405/03/20",
    status: "APPROVED",
    grossAmount: 200000000,
    adjustmentAmount: 0,
    vatAmount: 20000000,
    taxDeduction: 6000000,
    netPayable: 214000000,
    paidAmount: 100000000
  }];
  const purchases = [
    { id: "pur_1", dateShamsi: "1405/02/20", supplierId: "sup_1", supplierName: "تأمین تجهیزات ب", invoiceNo: "INV-9", amount: 50000000, vatAmount: 5000000, withholdingTaxAmount: 1500000, paidAmount: 53500000, officialInvoice: true, vatCreditEligible: true },
    { id: "pur_2", dateShamsi: "1405/02/25", supplierId: "sup_1", supplierName: "تأمین تجهیزات ب", invoiceNo: "INV-10", amount: 10000000, vatAmount: 1000000, withholdingTaxAmount: 0, paidAmount: 0, officialInvoice: false, vatCreditEligible: false }
  ];

  // Moadian
  const mRows = buildMoadianInvoiceRows({ cases, contracts, progressStatements: statements, clients, services, yearFilter: 1405, quarterFilter: 1 });
  assert.equal(mRows.length, 2);
  assert.equal(mRows.find((r) => r.sourceKind === "CONTRACT").invoicePattern, 7);
  const mCsv = buildMoadianCsvString(mRows);
  assert.ok(mCsv.startsWith("\uFEFF"));
  assert.ok(mCsv.includes("2330001234567"));

  // Quarterly 169
  const q169 = buildQuarterly169Summary({ year: 1405, quarter: 1, cases, contracts, progressStatements: statements, purchases, clients, suppliers });
  assert.equal(q169.totalSalesNet, 300000000);
  assert.equal(q169.totalSalesVat, 30000000);
  assert.equal(q169.totalInputVatCredit, 5000000); // pur_2 excluded because officialInvoice === false
  assert.equal(q169.netVatPayable, 25000000);
  assert.equal(q169.totalWithholdingAsset1450, 6000000);
  assert.equal(q169.totalWithholdingPayable2320, 1500000);
  assert.ok(buildQuarterly169CsvString(q169).includes("پتروشیمی الف"));

  // SSO & Salary Tax exports
  const staff = [{ id: "st_1", name: "رضا کریمی", nid: "1234567890", insuranceNo: "99887766", ssoJobCode: "2149", baseSalary: 150000000, insured: true }];
  const slip = computePayrollSlip(staff[0], { contractId: "cnt_1" });
  const run = { yearShamsi: 1405, monthShamsi: 1, periodLabel: "1405/01", status: "FINALIZED", defaultContractId: "cnt_1", slips: [slip] };
  const ssoRows = buildSsoMonthlyRows(run, staff, contracts);
  assert.equal(ssoRows.length, 1);
  assert.equal(ssoRows[0].workshopCode, "1234567890");
  assert.ok(buildTaminDskkarCsvString(run, ssoRows, { name: "شرکت ایمن" }).includes("1234567890"));
  assert.ok(buildTaminDskworCsvString(ssoRows).includes("99887766"));
  const wsRows = buildSalaryTaxMonthlyRows(run, staff);
  assert.equal(wsRows.length, 1);
  assert.ok(buildSalaryTaxWpCsvString(run, staff).includes("1234567890"));
  assert.ok(buildSalaryTaxWsCsvString(wsRows).includes("رضا کریمی"));

  // 8-column trial balance
  const journals = [
    { id: "j1", entryNo: 1, dateShamsi: "1405/01/05", voided: false, lines: [{ accountCode: "1101", debit: 500000000, credit: 0 }, { accountCode: "3100", debit: 0, credit: 500000000 }] },
    { id: "j2", entryNo: 2, dateShamsi: "1405/02/10", voided: false, lines: [{ accountCode: "1101", debit: 100000000, credit: 0 }, { accountCode: "4100", debit: 0, credit: 100000000 }] },
    { id: "j3", entryNo: 3, dateShamsi: "1405/02/15", voided: false, lines: [{ accountCode: "5350", debit: 10000000, credit: 0 }, { accountCode: "1450", debit: 5000000, credit: 0 }, { accountCode: "5110", debit: 25000000, credit: 0 }, { accountCode: "1101", debit: 0, credit: 40000000 }] }
  ];
  const tb8 = computeMultiColumnTrialBalance(journals, "1405/02/01", "1405/12/29");
  const bankTb = tb8.find((r) => r.code === "1101");
  assert.equal(bankTb.openingDebit, 500000000);
  assert.equal(bankTb.turnoverDebit, 100000000);
  assert.equal(bankTb.turnoverCredit, 40000000);
  assert.equal(bankTb.endingDebit, 560000000);
  assert.ok(buildTrialBalanceCsvString(tb8).includes("1101"));

  // Party sub-ledgers
  const subLedgers = computePartySubLedgers({
    cases,
    contracts,
    progressStatements: statements,
    clients,
    suppliers,
    purchases,
    staff,
    payrollRuns: [run],
    staffLoans: [{ id: "l1", staffId: "st_1", remainingAmount: 10000000, status: "ACTIVE" }]
  });
  const cliRow = subLedgers.find((r) => r.partyType === "CLIENT");
  assert.equal(cliRow.netBalance, 110000000 + 214000000 - 60000000 - 100000000);
  const stRow = subLedgers.find((r) => r.partyType === "STAFF");
  assert.equal(stRow.totalDebit, 10000000);
  assert.equal(stRow.totalCredit, 20000000);

  // Bank statement CSV parsing & reconciliation
  const bankCsv = "\uFEFFتاریخ,شرح,ارجاع,بدهکار,بستانکار\n1405/02/10,واریز کارفرما,REF1,0,100,000,000\n1405/02/19,برداشت کارمزد بانکی,REF2,250000,0";
  const parsedBank = parseBankStatementCsv("تاریخ\tشرح\tارجاع\tبدهکار\tبستانکار\n1405/02/10\tواریز کارفرما\tREF1\t0\t100000000\n1405/02/19\tکارمزد\tREF2\t250000\t0");
  assert.equal(parsedBank.length, 2);
  const rec = matchBankStatementRows(parsedBank, journals, "1101");
  assert.equal(rec[0].status, "MATCHED");
  assert.equal(rec[0].matchedEntryNo, 2);
  assert.equal(rec[1].status, "UNMATCHED");
  assert.ok(bankCsv.length > 0);

  // Annual Tax Dossier (25% rate minus 1450 prepaid, adding back 5350 disallowed penalty)
  const dossier = computeAnnualTaxDossier(1405, journals);
  assert.equal(dossier.operatingRevenue, 100000000);
  assert.equal(dossier.disallowedPenalties, 10000000);
  assert.equal(dossier.totalDeductibleExpenses, 25000000);
  assert.equal(dossier.taxableProfit, 75000000);
  assert.equal(dossier.statutoryTax25, 18750000);
  assert.equal(dossier.prepaidWithholdingTax1450, 5000000);
  assert.equal(dossier.netCorporateTaxPayable, 13750000);
  assert.ok(buildAnnualTaxDossierCsvString(dossier).includes("13750000"));

  // Compliance validation catches pur_2 unofficial VAT purchase
  const issues = validateTaxCompliance({ clients, suppliers, cases, purchases, staff, payrollRuns: [run], journals, moadianRows: mRows });
  assert.ok(issues.some((i) => i.severity === "ERROR" && i.module === "ارزش افزوده خرید"));
});

test("Floating Sub-Ledger (تفصیلی شناور): COA preservation, unified picker, statements, opening balance 3400, and CSV", () => {
  // COA constraint: account 2150 must NOT be added, existing 3400 must exist
  assert.equal(CHART_OF_ACCOUNTS.some((a) => a.code === "2150"), false);
  assert.equal(CHART_OF_ACCOUNTS.some((a) => a.code === "3400"), true);

  const tafziliParties = [
    { id: "tp_ahmadi", partyType: "PARTNER", name: "مهندس احمدی", code: "T-101", nid: "0011223344", active: true },
    { id: "tp_taghizadeh", partyType: "SUPPLIER", name: "مهندس تقی زاده", code: "T-102", active: true },
    { id: "tp_inactive", partyType: "OTHER", name: "شخص غیرفعال", active: false }
  ];
  const clients = [
    { id: "tp_ahmadi", name: "مهندس احمدی تکراری" }, // duplicate ID should be deduplicated in favor of tafziliParties
    { id: "cli_foolad", name: "فولاد خوزستان", nid: "10420111222" }
  ];
  const suppliers = [{ id: "sup_pipe", name: "لوله و اتصالات جنوب" }];
  const staff = [
    { id: "st_active", name: "سارا محمدی", personnelCode: "201", active: true },
    { id: "st_inactive", name: "همکار بازنشسته", active: false }
  ];

  const options = collectUnifiedTafziliOptions({ tafziliParties, clients, suppliers, staff });
  assert.equal(options.some((o) => o.id === "tp_inactive"), false);
  assert.equal(options.some((o) => o.id === "st_inactive"), false);
  assert.equal(options.filter((o) => o.id === "tp_ahmadi").length, 1);
  assert.equal(options.find((o) => o.id === "tp_ahmadi").type, "PARTNER");
  assert.ok(options.some((o) => o.id === "cli_foolad" && o.type === "CLIENT"));
  assert.ok(options.some((o) => o.id === "sup_pipe" && o.type === "SUPPLIER"));
  assert.ok(options.some((o) => o.id === "st_active" && o.type === "STAFF"));

  // Batch Opening Balance Wizard: single-person and multi-person auto-balance against account 3400
  const singleOpenLines = buildOpeningBalanceJournalLines([
    { tafziliId: "tp_ahmadi", tafziliType: "PARTNER", tafziliName: "مهندس احمدی", accountCode: "1200", isDebit: true, amount: 50000000 }
  ]);
  assert.equal(isJournalBalanced(singleOpenLines), true);
  assert.equal(singleOpenLines.length, 2);
  assert.equal(singleOpenLines[1].accountCode, "3400");
  assert.equal(singleOpenLines[1].credit, 50000000);

  const multiOpenLines = buildOpeningBalanceJournalLines([
    { tafziliId: "tp_ahmadi", tafziliType: "PARTNER", tafziliName: "مهندس احمدی", accountCode: "1200", isDebit: true, amount: 50000000 },
    { tafziliId: "tp_taghizadeh", tafziliType: "SUPPLIER", tafziliName: "مهندس تقی زاده", accountCode: "2200", isDebit: false, amount: 30000000 }
  ]);
  assert.equal(isJournalBalanced(multiOpenLines), true);
  const offset3400 = multiOpenLines.find((l) => l.accountCode === "3400");
  assert.ok(offset3400);
  assert.equal(offset3400.credit, 20000000);

  const journals = [
    {
      id: "j_open",
      entryNo: 1,
      dateShamsi: "1405/01/01",
      memo: "سند افتتاحیه اشخاص",
      refNo: "OPEN-1405",
      voided: false,
      lines: multiOpenLines
    },
    {
      id: "j_pay_ahmadi",
      entryNo: 2,
      dateShamsi: "1405/02/10",
      memo: "وصول بخشی از بدهی مهندس احمدی",
      refNo: "REC-12",
      voided: false,
      lines: [
        { accountCode: "1101", debit: 15000000, credit: 0 },
        { accountCode: "1200", debit: 0, credit: 15000000, tafziliId: "tp_ahmadi", tafziliType: "PARTNER", tafziliName: "مهندس احمدی" }
      ]
    },
    {
      id: "j_voided",
      entryNo: 3,
      dateShamsi: "1405/02/15",
      memo: "سند باطل‌شده",
      voided: true,
      lines: [
        { accountCode: "1200", debit: 99999999, credit: 0, tafziliId: "tp_ahmadi", tafziliType: "PARTNER", tafziliName: "مهندس احمدی" },
        { accountCode: "4100", debit: 0, credit: 99999999 }
      ]
    }
  ];

  // Ledger summary per person & filters
  const ledgersAll = computeTafziliLedgers({ journals, options });
  const ahmadiSum = ledgersAll.find((r) => r.tafziliId === "tp_ahmadi");
  const taghiSum = ledgersAll.find((r) => r.tafziliId === "tp_taghizadeh");
  assert.equal(ahmadiSum.netBalance, 35000000);
  assert.equal(ahmadiSum.balanceStatusFa, "بدهکار");
  assert.equal(ahmadiSum.movementCount, 2);
  assert.equal(taghiSum.netBalance, -30000000);
  assert.equal(taghiSum.balanceStatusFa, "بستانکار");

  assert.equal(computeTafziliLedgers({ journals, options, partyTypeFilter: "PARTNER" }).length, 1);
  assert.equal(computeTafziliLedgers({ journals, options, accountCodeFilter: "2200" }).length, 1);

  // Chronological statement & running balance
  const stmtAhmadi = computeTafziliStatement({ journals, tafziliId: "tp_ahmadi" });
  assert.equal(stmtAhmadi.length, 2);
  assert.equal(stmtAhmadi[0].runningBalance, 50000000);
  assert.equal(stmtAhmadi[1].runningBalance, 35000000);

  const stmtDateFiltered = computeTafziliStatement({
    journals,
    tafziliId: "tp_ahmadi",
    fromDateShamsi: "1405/02/01",
    toDateShamsi: "1405/02/28"
  });
  assert.equal(stmtDateFiltered.length, 1);
  assert.equal(stmtDateFiltered[0].entryNo, 2);

  // CSV statement export
  const csv = buildTafziliStatementCsvString("مهندس احمدی", "شریک / سهامدار", stmtAhmadi);
  assert.ok(csv.startsWith("\uFEFF"));
  assert.ok(csv.includes("مهندس احمدی"));
  assert.ok(csv.includes("50000000"));
  assert.ok(csv.includes("35000000"));
  assert.ok(csv.includes("بدهکار"));
});

test("imageDataUrlFromBase64 sniffs JPEG, PNG, WEBP, GIF and preserves existing data URIs", () => {
  assert.equal(imageDataUrlFromBase64(""), "");
  assert.equal(imageDataUrlFromBase64("data:image/jpeg;base64,ABC"), "data:image/jpeg;base64,ABC");
  assert.equal(imageDataUrlFromBase64("/9j/4AAQSkZJRg=="), "data:image/jpeg;base64,/9j/4AAQSkZJRg==");
  assert.equal(imageDataUrlFromBase64("iVBORw0KGgoAAAANS"), "data:image/png;base64,iVBORw0KGgoAAAANS");
  assert.equal(imageDataUrlFromBase64("UklGRh4AAABXRUJQ"), "data:image/webp;base64,UklGRh4AAABXRUJQ");
  assert.equal(imageDataUrlFromBase64("R0lGODlhAQABAIAAAP"), "data:image/gif;base64,R0lGODlhAQABAIAAAP");
  assert.equal(imageDataUrlFromBase64("unknownStub", "image/jpeg"), "data:image/jpeg;base64,unknownStub");
});

test("resolveInspectionAppendicesList orders multiple plans and licenses and respects per-item and master toggles", () => {
  const workspace = {
    name: "شرکت بازرسی پرهام",
    lic: "3006",
    inspectionLicenseImageBase64: "bGVnYWN5X2xpYw==",
    includeLicenseInInspectionReport: true
  };
  const caseItem = {
    caseNo: "P-1405-55",
    projectPlanImageBase64: "bGVnYWN5X3BsYW4=",
    projectPlanTitle: "پلان اصلی",
    includeProjectPlanInReport: true,
    includeCompanyLicenseInReport: true
  };
  const projectPlans = [
    { id: "pl_2", title: "نقشه زون ۲", imageBase64: "cDI=", sortOrder: 2, includeInReport: true },
    { id: "pl_off", title: "نقشه مخفی", imageBase64: "cG9mZg==", sortOrder: 0, includeInReport: false },
    { id: "pl_1", title: "نقشه زون ۱", imageBase64: "cDE=", sortOrder: 1, includeInReport: true }
  ];
  const workspaceLicenses = [
    { id: "lc_2", title: "گواهینامه ایزو ۱۷۰۲۰", licenseNo: "ISO-22", imageBase64: "bDI=", sortOrder: 2, includeInReport: true },
    { id: "lc_off", title: "مجوز غیرفعال", imageBase64: "bG9mZg==", sortOrder: 0, includeInReport: false },
    { id: "lc_1", title: "مجوز اداره کار", licenseNo: "3006-W", imageBase64: "bDE=", sortOrder: 1, includeInReport: true }
  ];

  const out = resolveInspectionAppendicesList({ workspace, caseItem, projectPlans, workspaceLicenses });
  assert.equal(out.plans.length, 3);
  assert.equal(out.plans[0].title, "پلان اصلی");
  assert.equal(out.plans[1].title, "نقشه زون ۱");
  assert.equal(out.plans[2].title, "نقشه زون ۲");

  assert.equal(out.licenses.length, 3);
  assert.ok(out.licenses[0].heading.includes("۱ از ۳"));
  assert.equal(out.licenses[1].title, "مجوز اداره کار");
  assert.equal(out.licenses[1].licenseNo, "3006-W");
  assert.equal(out.licenses[2].title, "گواهینامه ایزو ۱۷۰۲۰");

  const offAll = resolveInspectionAppendicesList({
    workspace: { ...workspace, includeLicenseInInspectionReport: false },
    caseItem: { ...caseItem, includeProjectPlanInReport: false },
    projectPlans,
    workspaceLicenses
  });
  assert.equal(offAll.plans.length, 0);
  assert.equal(offAll.licenses.length, 0);
});

test("Partner withdrawal 3200 preserves Balance Sheet equation in both computeFinancialSummary and computeFinancialStatements", () => {
  const journals = [
    {
      id: "j1", entryNo: 1, dateShamsi: "1405/01/01", voided: false,
      lines: [
        { accountCode: "1100", debit: 2000000000, credit: 0 },
        { accountCode: "3100", debit: 0, credit: 2000000000 }
      ]
    },
    {
      id: "j2", entryNo: 2, dateShamsi: "1405/09/25", voided: false,
      lines: [
        { accountCode: "3200", debit: 1000000000, credit: 0 },
        { accountCode: "1100", debit: 0, credit: 1000000000 }
      ]
    }
  ];
  const summary = computeFinancialSummary(journals);
  assert.equal(summary.totalAssets, 1000000000);
  assert.equal(summary.totalLiabilities, 0);
  assert.equal(summary.totalEquity, 1000000000);
  assert.equal(summary.totalAssets, summary.totalLiabilities + summary.totalEquity);

  const fsRes = computeFinancialStatements(journals);
  assert.equal(fsRes.totalAssets, 1000000000);
  assert.equal(fsRes.totalEquity, 1000000000);
  assert.equal(fsRes.totalAssets, fsRes.totalLiabilities + fsRes.totalEquity);
});

test("Case invoice accrual helpers detect missing journals with word boundaries, reversal netting, and settle tafzili to zero", () => {
  const c108 = {
    id: "c108", caseNo: "P-1405-108", clientId: "cli_panah", clientName: "پناه صنعت پارت",
    serviceName: "ارزیابی ایمنی", costCenter: "INSPECTION", stage: 4,
    netAmount: 440956818, vatAmount: 44095682, paidAmount: 485052500
  };
  const c1 = { id: "c1", caseNo: "P-1405-1", clientId: "cli_other", stage: 1, netAmount: 10000000, vatAmount: 0 };
  const c10 = { id: "c10", caseNo: "P-1405-10", clientId: "cli_other", stage: 1, netAmount: 20000000, vatAmount: 0 };

  const journals = [
    {
      id: "j83", entryNo: 83, dateShamsi: "1405/09/25", voided: false,
      memo: "دریافت وجه پرونده P-1405-108", refNo: "P-1405-108",
      lines: [
        { accountCode: "1100", debit: 485052500, credit: 0 },
        { accountCode: "1200", debit: 0, credit: 485052500, tafziliId: "cli_panah", tafziliType: "CLIENT", tafziliName: "پناه صنعت پارت" }
      ]
    },
    {
      id: "j90", entryNo: 90, dateShamsi: "1405/09/25", voided: false,
      memo: "تأیید فاکتور پرونده P-1405-10", refNo: "",
      lines: [
        { accountCode: "1200", debit: 20000000, credit: 0 },
        { accountCode: "4100", debit: 0, credit: 20000000 }
      ]
    }
  ];

  const missing = findCasesMissingInvoiceJournal([c108, c1, c10], journals);
  assert.deepEqual(missing.map((c) => c.caseNo), ["P-1405-108", "P-1405-1"]);

  const fixLines = buildCaseInvoiceJournalLines(c108, "INSPECTION");
  assert.equal(isJournalBalanced(fixLines), true);
  assert.equal(fixLines[0].tafziliId, "cli_panah");

  const repaired = [...journals, { id: "j_fix", entryNo: 91, dateShamsi: "1405/09/25", voided: false, memo: "فاکتور P-1405-108", refNo: "P-1405-108", lines: fixLines }];
  assert.equal(hasActiveCaseInvoiceJournal(repaired, c108), true);
  const stmt = computeTafziliStatement({ journals: repaired, tafziliId: "cli_panah" });
  assert.equal(stmt[stmt.length - 1].runningBalance, 0);

  // Reversal entry reduces net accrual count to 0
  const reversed = [...repaired, {
    id: "j_rev", entryNo: 92, dateShamsi: "1405/09/26", voided: false, memo: "ابطال P-1405-108", refNo: "P-1405-108",
    lines: [
      { accountCode: "4100", debit: 440956818, credit: 0 },
      { accountCode: "1200", debit: 0, credit: 440956818 }
    ]
  }];
  assert.equal(hasActiveCaseInvoiceJournal(reversed, c108), false);
});

test("Untagged legacy 1200 invoice accrual journal auto-links to case clientId (with Persian digits) and settles to zero", () => {
  const c108 = {
    id: "c108", caseNo: "P-1405-108", clientId: "cli_panah", clientName: "پناه صنعت پارت",
    stage: 4, netAmount: 440956818, vatAmount: 44095682, paidAmount: 485052500
  };
  const journals = [
    {
      id: "j_leg", entryNo: 50, dateShamsi: "1405/09/20", voided: false,
      memo: "صدور فاکتور پرونده P-۱۴۰۵-۱۰۸", refNo: "",
      lines: [
        { accountCode: "1200", debit: 485052500, credit: 0 },
        { accountCode: "4100", debit: 0, credit: 440956818 },
        { accountCode: "2300", debit: 0, credit: 44095682 }
      ]
    },
    {
      id: "j83", entryNo: 83, dateShamsi: "1405/09/25", voided: false,
      memo: "دریافت وجه پرونده P-1405-108", refNo: "P-1405-108",
      lines: [
        { accountCode: "1100", debit: 485052500, credit: 0 },
        { accountCode: "1200", debit: 0, credit: 485052500, tafziliId: "cli_panah", tafziliType: "CLIENT", tafziliName: "پناه صنعت پارت" }
      ]
    }
  ];
  assert.equal(hasActiveCaseInvoiceJournal(journals, c108), true);
  assert.equal(findCasesMissingInvoiceJournal([c108], journals).length, 0);

  const ledgers = computeTafziliLedgers({ journals, cases: [c108] });
  const panah = ledgers.find((r) => r.tafziliId === "cli_panah");
  assert.equal(panah.netBalance, 0);
  assert.equal(panah.movementCount, 2);

  const stmt = computeTafziliStatement({ journals, tafziliId: "cli_panah", cases: [c108] });
  assert.equal(stmt.length, 2);
  assert.equal(stmt[stmt.length - 1].runningBalance, 0);
});






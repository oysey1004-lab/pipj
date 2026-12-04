import { test } from "node:test";
import assert from "node:assert/strict";
import {
  addMonthsShamsi,
  buildPayrollJournalLines,
  buildStatementApprovalJournalLines,
  computeCommission,
  computeContractPnl,
  computeFinancialSummary,
  computePayrollSlip,
  computePermissions,
  computeProgressStatementNumbers,
  computeTrialBalance,
  effectiveContractTotal,
  evaluateTestValue,
  formatRial,
  gregorianToJalali,
  isJournalBalanced,
  nextCaseNo,
  nextContractCode,
  nextCourseCode,
  nextJournalEntryNo,
  nextLetterNumber,
  normalizeInviteCode,
  parseNum,
  rolesForUid,
  toLatinDigits,
  toPersianDigits
} from "./docs/erp-math.mjs";

test("Shamsi calendar conversion, month addition, and digit helpers", () => {
  assert.deepEqual(gregorianToJalali(2026, 3, 21), [1405, 1, 1]);
  assert.equal(addMonthsShamsi("1405/01/31", 6), "1405/07/30");
  assert.equal(addMonthsShamsi("1405/06/31", 6), "1405/12/29"); // 1405 is non-leap
  assert.equal(toPersianDigits("1405-01"), "۱۴۰۵-۰۱");
  assert.equal(toLatinDigits("۱۲٬۳۴۵"), "12345");
  assert.equal(parseNum("۱۲٬۵۰۰٬۰۰۰"), 12500000);
  assert.equal(formatRial(1250000), "۱٬۲۵۰٬۰۰۰ ریال");
});

test("Invite code normalization handles Persian digits, RTL marks, and prefixes", () => {
  assert.equal(normalizeInviteCode("  \u200Fpip - a1b2c3  "), "PIP-A1B2C3");
  assert.equal(normalizeInviteCode("کد دعوت: PIP-۱۲۳۴۵۶"), "PIP-123456");
  assert.equal(normalizeInviteCode("INV-xyz9"), "INV-XYZ9");
  assert.equal(normalizeInviteCode(""), "");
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

test("Double-entry accounting trial balance & 4-cost-center financial summary", () => {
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
});

test("Contracting progress statements, approval journal balance, and P&L calculations", () => {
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
  // Costs: 5M sub + 3M pur + 2.5M cases + 1.5M courses + 1.5M tax = 13.5M
  assert.equal(pnl.totalCosts, 13500000);
  assert.equal(pnl.netProfit, 36500000);
});

test("Payroll slip and balanced journal entry generation", () => {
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

  const lines = buildPayrollJournalLines({ periodLabel: "1405/01", slips: [slip] }, false);
  assert.equal(isJournalBalanced(lines), true);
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

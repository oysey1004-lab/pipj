// Pure domain logic, Shamsi calendar, RBAC, and double-entry accounting math
// Mirrored with Parham Imen Pardaz Jonoub Android Kotlin models for 100% parity.

export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyCT83xhc5lUBpBPI8i4g44c2XGY2HXtr8Y",
  authDomain: "gen-lang-client-0350100910.firebaseapp.com",
  projectId: "gen-lang-client-0350100910",
  storageBucket: "gen-lang-client-0350100910.firebasestorage.app",
  messagingSenderId: "58255693358"
};

export const FIRESTORE_DATABASE_ID = "ai-studio-android-59e6a630-f5d8-4876-bc03-49a655a6f5cb";

export const PERSIAN_DIGITS = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"];

export function toPersianDigits(input) {
  return String(input == null ? "" : input).replace(/[0-9]/g, (d) => PERSIAN_DIGITS[Number(d)]);
}

export function toLatinDigits(input) {
  return String(input == null ? "" : input)
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .replace(/٫/g, ".")
    .replace(/[,٬\s]/g, (m, offset, str) => (m === " " ? " " : ""));
}

export function parseNum(raw, fallback = 0) {
  const cleaned = toLatinDigits(String(raw == null ? "" : raw)).replace(/[,\s]/g, "").trim();
  if (!cleaned) return fallback;
  const n = Number(cleaned);
  return Number.isFinite(n) ? n : fallback;
}

export function escHtml(str) {
  return String(str == null ? "" : str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function gregorianToJalali(gy, gm, gd) {
  const gdm = [0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334];
  const gy2 = gm > 2 ? gy + 1 : gy;
  let days =
    355666 +
    365 * gy +
    Math.floor((gy2 + 3) / 4) -
    Math.floor((gy2 + 99) / 100) +
    Math.floor((gy2 + 399) / 400) +
    gd +
    gdm[gm - 1];
  let jy = -1595 + 33 * Math.floor(days / 12053);
  days %= 12053;
  jy += 4 * Math.floor(days / 1461);
  days %= 1461;
  if (days > 365) {
    jy += Math.floor((days - 1) / 365);
    days = (days - 1) % 365;
  }
  const jm = days < 186 ? 1 + Math.floor(days / 31) : 7 + Math.floor((days - 186) / 30);
  const jd = 1 + (days < 186 ? days % 31 : (days - 186) % 30);
  return [jy, jm, jd];
}

export function isLeapJalali(jy) {
  const breaks = [-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178];
  let jp = breaks[0];
  let jump = 0;
  for (let i = 1; i < breaks.length; i++) {
    const jm = breaks[i];
    jump = jm - jp;
    if (jy < jm) break;
    jp = jm;
  }
  let n = jy - jp;
  if (jump - n < 6) n = n - jump + Math.floor((jump + 4) / 33) * 33;
  let leap = ((n + 1) % 33 - 1) % 4;
  if (leap === -1) leap = 4;
  return leap === 0;
}

export function daysInJalaliMonth(jy, jm) {
  if (jm <= 6) return 31;
  if (jm <= 11) return 30;
  return isLeapJalali(jy) ? 30 : 29;
}

export function addMonthsShamsi(dateStr, months) {
  const parts = toLatinDigits(dateStr).split("/");
  if (parts.length !== 3) return dateStr;
  let y = parseInt(parts[0], 10);
  let m = parseInt(parts[1], 10) + months;
  let d = parseInt(parts[2], 10);
  if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) return dateStr;
  while (m > 12) {
    m -= 12;
    y += 1;
  }
  while (m < 1) {
    m += 12;
    y -= 1;
  }
  const maxD = daysInJalaliMonth(y, m);
  if (d > maxD) d = maxD;
  return `${String(y).padStart(4, "0")}/${String(m).padStart(2, "0")}/${String(d).padStart(2, "0")}`;
}

export function todayShamsi(now = new Date()) {
  const [jy, jm, jd] = gregorianToJalali(now.getFullYear(), now.getMonth() + 1, now.getDate());
  return `${String(jy).padStart(4, "0")}/${String(jm).padStart(2, "0")}/${String(jd).padStart(2, "0")}`;
}

export function nowTimeStr(now = new Date()) {
  return `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;
}

export function currentShamsiYear(now = new Date()) {
  return Number(todayShamsi(now).slice(0, 4)) || 1405;
}

export function formatRial(amount, suffix = " ریال") {
  const val = Number(amount) || 0;
  const absRounded = Math.round(Math.abs(val));
  const formatted = absRounded.toString().replace(/\B(?=(\d{3})+(?!\d))/g, "٬");
  const sign = val < 0 ? "-" : "";
  return toPersianDigits(`${sign}${formatted}${suffix}`);
}

export function formatPlainNumber(value) {
  const val = Number(value) || 0;
  const rounded = Math.round(val * 100) / 100;
  if (rounded === Math.trunc(rounded)) {
    return toPersianDigits(String(Math.trunc(rounded)).replace(/\B(?=(\d{3})+(?!\d))/g, "٬"));
  }
  return toPersianDigits(rounded.toFixed(2).replace(/\.?0+$/, ""));
}

export function newDocId(prefix = "doc") {
  let rnd = "";
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    rnd = crypto.randomUUID().replace(/-/g, "").slice(0, 12);
  } else {
    rnd = Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-4);
  }
  return `${prefix}_${rnd}`;
}

export function normalizeInviteCode(raw) {
  if (!raw || !String(raw).trim()) return "";
  let out = "";
  for (const ch of String(raw)) {
    const code = ch.charCodeAt(0);
    if (code >= 0x06f0 && code <= 0x06f9) {
      out += String.fromCharCode(48 + (code - 0x06f0));
    } else if (code >= 0x0660 && code <= 0x0669) {
      out += String.fromCharCode(48 + (code - 0x0660));
    } else if (
      /[\u200B-\u200F\u202A-\u202E\u2066-\u2069\uFEFF]/.test(ch)
    ) {
      continue;
    } else if (/[\u2010-\u2015\u2212ـ]/.test(ch)) {
      out += "-";
    } else {
      out += ch;
    }
  }
  const cleaned = out.replace(/\s*-\s*/g, "-").trim();
  const match = cleaned.match(/(?:PIP|INV)[_-][A-Za-z0-9_-]{4,64}/i);
  const candidate = match ? match[0] : cleaned.replace(/\s+/g, "");
  return candidate.toUpperCase();
}

export function isValidFirestoreId(id) {
  return typeof id === "string" && id.length >= 1 && id.length <= 128 && /^[a-zA-Z0-9_\-]+$/.test(id);
}

// ==================== ROLES & PERMISSIONS ====================

export const USER_ROLES = [
  { key: "ADMIN", labelFa: "مدیر سیستم / مدیرعامل", shortLabelFa: "مدیر", wsArrayKey: "adminUids" },
  { key: "ACCOUNTANT", labelFa: "حسابدار / امور مالی", shortLabelFa: "مالی", wsArrayKey: "accountantUids" },
  { key: "PROJECT_MANAGER", labelFa: "سرپرست پروژه / پیمان", shortLabelFa: "پیمان", wsArrayKey: "projectManagerUids" },
  { key: "ADMIN_OFFICER", labelFa: "امور اداری / دبیرخانه", shortLabelFa: "اداری", wsArrayKey: "adminOfficerUids" },
  { key: "INSPECTOR", labelFa: "بازرس / کارشناس فنی", shortLabelFa: "بازرس", wsArrayKey: "inspectorUids" },
  { key: "INSTRUCTOR", labelFa: "مدرس دوره آموزشی", shortLabelFa: "مدرس", wsArrayKey: "instructorUids" }
];

export function roleMeta(roleKey) {
  return USER_ROLES.find((r) => r.key === roleKey) || USER_ROLES[4];
}

export function rolesForUid(workspace, uid) {
  if (!workspace || !uid) return [];
  const list = [];
  if (uid === workspace.ownerUid || (Array.isArray(workspace.adminUids) && workspace.adminUids.includes(uid))) {
    list.push("ADMIN");
  }
  if (Array.isArray(workspace.accountantUids) && workspace.accountantUids.includes(uid)) list.push("ACCOUNTANT");
  if (Array.isArray(workspace.projectManagerUids) && workspace.projectManagerUids.includes(uid)) list.push("PROJECT_MANAGER");
  if (Array.isArray(workspace.adminOfficerUids) && workspace.adminOfficerUids.includes(uid)) list.push("ADMIN_OFFICER");
  if (Array.isArray(workspace.inspectorUids) && workspace.inspectorUids.includes(uid)) list.push("INSPECTOR");
  if (Array.isArray(workspace.instructorUids) && workspace.instructorUids.includes(uid)) list.push("INSTRUCTOR");
  if (list.length === 0 && Array.isArray(workspace.memberUids) && workspace.memberUids.includes(uid)) {
    list.push("INSPECTOR");
  }
  return list;
}

export function rolesLabelFa(roles, compact = false) {
  if (!roles || roles.length === 0) return compact ? "بازرس" : "بازرس / کارشناس فنی";
  return roles.map((r) => (compact ? roleMeta(r).shortLabelFa : roleMeta(r).labelFa)).join(" • ");
}

export function computePermissions(workspace, uid) {
  const roles = rolesForUid(workspace, uid);
  const isAdmin = roles.includes("ADMIN");
  const isAccountant = roles.includes("ACCOUNTANT");
  const isFinance = isAdmin || isAccountant;
  const isProjectManager = isAdmin || roles.includes("PROJECT_MANAGER");
  const isAdminOfficer = isAdmin || roles.includes("ADMIN_OFFICER");
  const isInspector = isAdmin || roles.includes("INSPECTOR");
  const isInstructor = isAdmin || roles.includes("INSTRUCTOR");

  return {
    roles,
    isAdmin,
    isAccountant,
    isFinance,
    isProjectManager,
    isAdminOfficer,
    isInspector,
    isInstructor,
    canAccessDashboard: isFinance || isProjectManager || isAdminOfficer,
    canAccessCases: isFinance || isInspector,
    canEditCaseFinance: isFinance,
    canEditCaseField: isFinance || isInspector,
    canAccessContracting: isFinance || isProjectManager,
    canApproveStatements: isFinance,
    canAccessCourses: isFinance || isInstructor,
    canManageCourses: isFinance,
    canGradeAndTakeAttendance: isFinance || isInstructor,
    canAccessAdminOffice: true, // Everyone can submit leave requests & view assigned office tasks
    canManageLettersAndMeetings: isFinance || isAdminOfficer,
    canReviewLeaves: isAdmin,
    canAccessPayroll: isFinance,
    canAccessAccounting: isFinance,
    canAccessManage: isFinance || isProjectManager || isAdminOfficer || isInspector
  };
}

// ==================== COST CENTERS & ACCOUNTS ====================

export const COST_CENTERS = [
  { key: "INSPECTION", labelFa: "بازرسی و ایمنی", color: "#0f766e" },
  { key: "TRAINING", labelFa: "آموزش و دوره‌ها", color: "#2563eb" },
  { key: "CONTRACTING", labelFa: "عملیات پیمانکاری", color: "#d97706" },
  { key: "GENERAL", labelFa: "عمومی و اداری", color: "#64748b" }
];

export const CASE_STAGES = [
  { step: 0, labelFa: "پیش‌فاکتور", colorClass: "badge-amber" },
  { step: 1, labelFa: "تأیید و صدور فاکتور", colorClass: "badge-blue" },
  { step: 2, labelFa: "اعزام کارشناس", colorClass: "badge-purple" },
  { step: 3, labelFa: "ثبت نتایج و امضا", colorClass: "badge-teal" },
  { step: 4, labelFa: "صدور گواهینامه QR", colorClass: "badge-emerald" }
];

export const CHART_OF_ACCOUNTS = [
  { code: "1100", name: "بانک / صندوق", nature: "ASSET" },
  { code: "1200", name: "حساب‌های دریافتنی", nature: "ASSET" },
  { code: "1220", name: "دریافتنی صورت‌وضعیت کارکرد", nature: "ASSET" },
  { code: "1250", name: "سپرده حسن انجام کار نزد کارفرما", nature: "ASSET" },
  { code: "1260", name: "سپرده بیمه ماده ۳۸ نزد کارفرما", nature: "ASSET" },
  { code: "1300", name: "اسناد دریافتنی (چک)", nature: "ASSET" },
  { code: "1400", name: "مالیات ورودی (خرید)", nature: "ASSET" },
  { code: "1500", name: "تنخواه‌گردان کارشناسان", nature: "ASSET" },
  { code: "2100", name: "بدهی به کارشناسان / مدرسین", nature: "LIABILITY" },
  { code: "2120", name: "حقوق پرداختنی پرسنل", nature: "LIABILITY" },
  { code: "2200", name: "حساب‌های پرداختنی تأمین‌کنندگان", nature: "LIABILITY" },
  { code: "2250", name: "پرداختنی پیمانکاران جزء", nature: "LIABILITY" },
  { code: "2260", name: "پیش‌دریافت پیمان‌ها", nature: "LIABILITY" },
  { code: "2300", name: "مالیات بر ارزش افزوده فروش", nature: "LIABILITY" },
  { code: "2400", name: "کسورات قانونی (مالیات و بیمه)", nature: "LIABILITY" },
  { code: "2500", name: "اسناد پرداختنی", nature: "LIABILITY" },
  { code: "3100", name: "سرمایه", nature: "EQUITY" },
  { code: "3200", name: "برداشت شرکا", nature: "EQUITY" },
  { code: "3300", name: "سود (زیان) انباشته", nature: "EQUITY" },
  { code: "3400", name: "مانده افتتاحیه", nature: "EQUITY" },
  { code: "4100", name: "درآمد خدمات بازرسی و ایمنی", nature: "REVENUE" },
  { code: "4200", name: "درآمد دوره‌های آموزشی", nature: "REVENUE" },
  { code: "4300", name: "درآمد عملیات پیمانکاری", nature: "REVENUE" },
  { code: "5100", name: "کارمزد کارشناسان و حق‌التدریس", nature: "EXPENSE" },
  { code: "5110", name: "حقوق و دستمزد و مزایای پرسنل", nature: "EXPENSE" },
  { code: "5120", name: "بیمه سهم کارفرما (۲۳٪)", nature: "EXPENSE" },
  { code: "5150", name: "هزینه پیمانکاران جزء", nature: "EXPENSE" },
  { code: "5200", name: "هزینه تجهیزات و کالیبراسیون", nature: "EXPENSE" },
  { code: "5300", name: "هزینه‌های عمومی و برگزاری دوره", nature: "EXPENSE" },
  { code: "5350", name: "هزینه مالیات تکلیفی و جرائم پیمان", nature: "EXPENSE" },
  { code: "5400", name: "اجاره و آب‌وبرق", nature: "EXPENSE" },
  { code: "5500", name: "حمل و ایاب‌ذهاب", nature: "EXPENSE" },
  { code: "5600", name: "تبلیغات و بازاریابی", nature: "EXPENSE" }
];

export function resolveAccountName(code) {
  return CHART_OF_ACCOUNTS.find((a) => a.code === code)?.name || `حساب ${code}`;
}

export function resolveAccountNature(code) {
  return CHART_OF_ACCOUNTS.find((a) => a.code === code)?.nature || "EXPENSE";
}

export function computeCommission(staff, netAmount, fieldExpenses = 0, hoursWorked = 0, studentCount = 0, defaultCommPercent = 25) {
  if (!staff) return Math.round((Number(netAmount) || 0) * (Number(defaultCommPercent) || 25) / 100);
  const rate = Number(staff.commissionRate) || 0;
  const net = Number(netAmount) || 0;
  const fExp = Number(fieldExpenses) || 0;
  switch (staff.commissionMode) {
    case "PERCENT_GROSS":
      return Math.round((net * rate) / 100);
    case "PERCENT_NET":
      return Math.round((Math.max(0, net - fExp) * rate) / 100);
    case "FIXED":
      return rate;
    case "HOURLY":
      return Math.round((Number(hoursWorked) || 0) * rate);
    case "PER_STUDENT":
      return Math.round((Number(studentCount) || 0) * rate);
    case "NONE":
      return 0;
    default:
      return Math.round((net * rate) / 100);
  }
}

export function evaluateTestValue(rawValue, minLimit, maxLimit) {
  const num = parseNum(rawValue, NaN);
  const minN = parseNum(minLimit, NaN);
  const maxN = parseNum(maxLimit, NaN);
  if (!Number.isFinite(num)) return null;
  if (Number.isFinite(minN) && num < minN) return "FAIL";
  if (Number.isFinite(maxN) && num > maxN) return "FAIL";
  if (Number.isFinite(minN) || Number.isFinite(maxN)) return "PASS";
  return null;
}

// ==================== ACCOUNTING & TRIAL BALANCE ====================

export function computeTrialBalance(journals = []) {
  const debits = new Map();
  const credits = new Map();
  for (const j of journals) {
    if (j.voided) continue;
    const lines = Array.isArray(j.lines) ? j.lines : [];
    for (const l of lines) {
      const code = String(l.accountCode || "");
      if (!code) continue;
      debits.set(code, (debits.get(code) || 0) + (Number(l.debit) || 0));
      credits.set(code, (credits.get(code) || 0) + (Number(l.credit) || 0));
    }
  }
  const codes = Array.from(new Set([...CHART_OF_ACCOUNTS.map((a) => a.code), ...debits.keys(), ...credits.keys()])).sort();
  return codes
    .map((code) => {
      const totalDebit = debits.get(code) || 0;
      const totalCredit = credits.get(code) || 0;
      if (totalDebit === 0 && totalCredit === 0) return null;
      const nature = resolveAccountNature(code);
      const netBalance =
        nature === "ASSET" || nature === "EXPENSE" ? totalDebit - totalCredit : totalCredit - totalDebit;
      return { code, name: resolveAccountName(code), nature, totalDebit, totalCredit, netBalance };
    })
    .filter(Boolean);
}

export function computeFinancialSummary(journals = []) {
  const tb = computeTrialBalance(journals);
  const bal = (code) => tb.find((r) => r.code === code)?.netBalance || 0;
  const totalRevenue = tb.filter((r) => r.nature === "REVENUE").reduce((s, r) => s + r.netBalance, 0);
  const totalExpenses = tb.filter((r) => r.nature === "EXPENSE").reduce((s, r) => s + r.netBalance, 0);

  const byCcRev = { INSPECTION: 0, TRAINING: 0, CONTRACTING: 0, GENERAL: 0 };
  const byCcExp = { INSPECTION: 0, TRAINING: 0, CONTRACTING: 0, GENERAL: 0 };

  for (const j of journals) {
    if (j.voided) continue;
    const cc = byCcRev[j.costCenter] !== undefined ? j.costCenter : "GENERAL";
    for (const l of j.lines || []) {
      const nat = resolveAccountNature(l.accountCode);
      if (nat === "REVENUE") {
        byCcRev[cc] += (Number(l.credit) || 0) - (Number(l.debit) || 0);
      } else if (nat === "EXPENSE") {
        byCcExp[cc] += (Number(l.debit) || 0) - (Number(l.credit) || 0);
      }
    }
  }

  const totalAssets = tb.filter((r) => r.nature === "ASSET").reduce((s, r) => s + r.netBalance, 0);
  const totalLiabilities = tb.filter((r) => r.nature === "LIABILITY").reduce((s, r) => s + r.netBalance, 0);
  const netProfit = totalRevenue - totalExpenses;
  const totalEquity = bal("3100") + bal("3300") + bal("3400") - bal("3200") + netProfit;

  return {
    bankBalance: bal("1100"),
    receivables: bal("1200") + bal("1220"),
    receivablesCheques: bal("1300"),
    payables: bal("2200"),
    staffPayable: bal("2100"),
    vatPayable: bal("2300") - bal("1400"),
    totalRevenue,
    inspectionRevenue: byCcRev.INSPECTION,
    trainingRevenue: byCcRev.TRAINING,
    contractingRevenue: byCcRev.CONTRACTING,
    generalRevenue: byCcRev.GENERAL,
    totalExpenses,
    inspectionExpenses: byCcExp.INSPECTION,
    trainingExpenses: byCcExp.TRAINING,
    contractingExpenses: byCcExp.CONTRACTING,
    generalExpenses: byCcExp.GENERAL,
    performanceRetentionHeld: bal("1250"),
    insuranceRetentionHeld: bal("1260"),
    subcontractorPayables: bal("2250"),
    salariesPayable: bal("2120"),
    prepaymentLiability: bal("2260"),
    netProfit,
    totalAssets,
    totalLiabilities,
    totalEquity
  };
}

export function isJournalBalanced(lines = []) {
  if (!Array.isArray(lines) || lines.length < 2) return false;
  const d = lines.reduce((s, l) => s + (Number(l.debit) || 0), 0);
  const c = lines.reduce((s, l) => s + (Number(l.credit) || 0), 0);
  return d > 0 && Math.abs(d - c) < 1.0;
}

// ==================== CONTRACTING MATH & P&L ====================

export function effectiveContractTotal(contract) {
  if (!contract) return 0;
  const coeff = Math.max(0, Number(contract.boqCoefficient) || 1);
  const boqSum = (contract.boqItems || []).reduce(
    (s, it) => s + Math.round(Math.max(0, Number(it.quantity) || 0) * Math.max(0, Number(it.unitPrice) || 0) * coeff),
    0
  );
  const base = (Number(contract.initialAmount) || 0) > 0 ? Number(contract.initialAmount) : boqSum;
  const addenda = (contract.addenda || []).reduce((s, a) => s + (Number(a.amountDelta) || 0), 0);
  return Math.max(0, base + addenda);
}

export function computeProgressStatementNumbers(
  contract,
  boqLines = [],
  manualGrossAmount = 0,
  adjustmentAmount = 0,
  penaltyDeduction = 0
) {
  const coeff = Math.max(0, Number(contract?.boqCoefficient) || 1);
  const boqGross = boqLines.reduce(
    (s, l) => s + Math.round(Math.max(0, Number(l.currentPeriodQty) || 0) * Math.max(0, Number(l.unitPrice) || 0) * coeff),
    0
  );
  const prevCum = boqLines.reduce(
    (s, l) => s + Math.round(Math.max(0, Number(l.prevCumulativeQty) || 0) * Math.max(0, Number(l.unitPrice) || 0) * coeff),
    0
  );
  const hasBoqCurrent = boqLines.some((l) => (Number(l.currentPeriodQty) || 0) > 0);
  const grossAmount = hasBoqCurrent ? boqGross : Math.max(0, Number(manualGrossAmount) || 0);
  const baseWithAdj = Math.max(0, grossAmount + (Number(adjustmentAmount) || 0));
  const vatPct = contract?.vatSubject === false ? 0 : Math.max(0, Number(contract?.vatPercent ?? 10));
  const vatAmount = vatPct > 0 ? Math.round((baseWithAdj * vatPct) / 100) : 0;
  const prepaymentDeduction = Math.round((baseWithAdj * Math.max(0, Number(contract?.prepaymentPercent) || 0)) / 100);
  const performanceRetention = Math.round((baseWithAdj * Math.max(0, Number(contract?.performanceRetentionPercent) || 0)) / 100);
  const insuranceRetention = Math.round((baseWithAdj * Math.max(0, Number(contract?.insuranceRetentionPercent) || 0)) / 100);
  const taxDeduction = Math.round((baseWithAdj * Math.max(0, Number(contract?.withholdingTaxPercent) || 0)) / 100);
  const netPayable = Math.max(
    0,
    baseWithAdj + vatAmount - (prepaymentDeduction + performanceRetention + insuranceRetention + taxDeduction + Math.max(0, Number(penaltyDeduction) || 0))
  );
  return {
    grossAmount,
    prevCumulativeGross: prevCum,
    vatAmount,
    prepaymentDeduction,
    performanceRetention,
    insuranceRetention,
    taxDeduction,
    netPayable
  };
}

export function buildStatementApprovalJournalLines(st) {
  const baseRev = Math.max(0, (Number(st.grossAmount) || 0) + (Number(st.adjustmentAmount) || 0));
  const vat = Math.max(0, Number(st.vatAmount) || 0);
  const perfRet = Math.max(0, Number(st.performanceRetention) || 0);
  const insRet = Math.max(0, Number(st.insuranceRetention) || 0);
  const prepay = Math.max(0, Number(st.prepaymentDeduction) || 0);
  const taxAndPenalty = Math.max(0, (Number(st.taxDeduction) || 0) + (Number(st.penaltyDeduction) || 0));
  const netAr = Math.max(0, Number(st.netPayable) || 0);
  const totalCredits = baseRev + vat;
  const nonArDebits = perfRet + insRet + prepay + taxAndPenalty;
  const adjustedAr = netAr + nonArDebits !== totalCredits ? Math.max(0, totalCredits - nonArDebits) : netAr;

  const lines = [];
  if (adjustedAr > 0) lines.push({ accountCode: "1200", debit: adjustedAr, credit: 0, description: `مطالبات صورت‌وضعیت ${st.statementCode} (${st.clientName})` });
  if (perfRet > 0) lines.push({ accountCode: "1250", debit: perfRet, credit: 0, description: `سپرده حسن انجام کار نزد کارفرما - ${st.contractCode}` });
  if (insRet > 0) lines.push({ accountCode: "1260", debit: insRet, credit: 0, description: `سپرده بیمه ماده ۳۸ نزد کارفرما - ${st.contractCode}` });
  if (prepay > 0) lines.push({ accountCode: "2260", debit: prepay, credit: 0, description: `استرداد پیش‌پرداخت صورت‌وضعیت ${st.statementCode}` });
  if (taxAndPenalty > 0) lines.push({ accountCode: "5350", debit: taxAndPenalty, credit: 0, description: `مالیات تکلیفی و جرائم ${st.statementCode}` });
  if (baseRev > 0) lines.push({ accountCode: "4300", debit: 0, credit: baseRev, description: `درآمد پیمان ${st.contractCode} - ${st.statementCode}` });
  if (vat > 0) lines.push({ accountCode: "2300", debit: 0, credit: vat, description: `ارزش افزوده صورت‌وضعیت ${st.statementCode}` });
  return lines;
}

export function computeContractPnl(contract, statements = [], subStmts = [], purchases = [], payrollRuns = [], journals = [], linkedCases = [], linkedCourses = []) {
  const approved = statements.filter((s) => s.status === "APPROVED");
  const cumulativeApprovedGross = approved.reduce((s, x) => s + Math.max(0, (Number(x.grossAmount) || 0) + (Number(x.adjustmentAmount) || 0)), 0);
  const cumulativeApprovedVat = approved.reduce((s, x) => s + (Number(x.vatAmount) || 0), 0);
  const cumulativeNetPayable = approved.reduce((s, x) => s + (Number(x.netPayable) || 0), 0);
  const totalCashCollected = approved.reduce(
    (s, x) =>
      s +
      (Number(x.paidAmount) || 0) +
      (x.performanceRetentionReleased ? Number(x.performanceReleasedAmount) || 0 : 0) +
      (x.insuranceRetentionReleased ? Number(x.insuranceReleasedAmount) || 0 : 0),
    0
  );
  const pendingClientReceivable = approved.reduce((s, x) => s + Math.max(0, (Number(x.netPayable) || 0) - (Number(x.paidAmount) || 0)), 0);
  const heldPerformanceRetention = approved.reduce((s, x) => s + (x.performanceRetentionReleased ? 0 : Number(x.performanceRetention) || 0), 0);
  const heldInsuranceRetention = approved.reduce((s, x) => s + (x.insuranceRetentionReleased ? 0 : Number(x.insuranceRetention) || 0), 0);

  const subcontractCosts = subStmts.reduce((s, x) => s + (Number(x.grossAmount) || 0), 0);
  const linkedPurchaseCosts = purchases.filter((p) => p.contractId === contract.id).reduce((s, p) => s + (Number(p.amount) || 0), 0);
  const allocatedPayrollCosts = payrollRuns
    .filter((r) => r.status === "FINALIZED")
    .flatMap((r) => r.slips || [])
    .filter((sl) => sl.contractId === contract.id)
    .reduce((s, sl) => s + (Number(sl.grossPay) || 0) + (Number(sl.employerInsurance) || 0) - (Number(sl.settledCommissionPay) || 0), 0);

  const contractCases = linkedCases.filter((c) => c.contractId === contract.id);
  const contractCourses = linkedCourses.filter((c) => c.contractId === contract.id);
  const linkedCasesCosts = contractCases.reduce((s, c) => s + Math.max(0, Number(c.commissionAmount) || 0) + Math.max(0, Number(c.fieldExpenseAmount) || 0), 0);
  const linkedCoursesCosts = contractCourses.reduce(
    (s, c) => s + Math.max(0, (Number(c.instructorFee) || 0) + (c.courseExpenses || []).reduce((es, e) => es + (Number(e.amount) || 0), 0)),
    0
  );
  const linkedRefs = new Set([
    ...contractCases.map((c) => c.caseNo).filter(Boolean),
    ...contractCourses.map((c) => c.courseCode).filter(Boolean)
  ]);

  const directContractExpenses =
    journals
      .filter((j) => !j.voided && j.contractId === contract.id && !linkedRefs.has(j.refNo))
      .reduce((s, j) => {
        return (
          s +
          (j.lines || [])
            .filter((l) => String(l.accountCode || "").startsWith("5") && !["5110", "5120", "5150", "5350"].includes(l.accountCode) && !String(j.refNo || "").startsWith("PUR-"))
            .reduce((ls, l) => ls + (Number(l.debit) || 0) - (Number(l.credit) || 0), 0)
        );
      }, 0) + approved.reduce((s, a) => s + (Number(a.penaltyDeduction) || 0) + (Number(a.taxDeduction) || 0), 0);

  const totalCosts = Math.max(0, subcontractCosts + linkedPurchaseCosts + allocatedPayrollCosts + directContractExpenses + linkedCasesCosts + linkedCoursesCosts);
  const contractTotalAmount = effectiveContractTotal(contract);
  const financialProgressPercent = contractTotalAmount > 0 ? Math.min(200, Math.max(0, (cumulativeApprovedGross / contractTotalAmount) * 100)) : 0;

  return {
    contractTotalAmount,
    cumulativeApprovedGross,
    cumulativeApprovedVat,
    cumulativeNetPayable,
    totalCashCollected,
    pendingClientReceivable,
    heldPerformanceRetention,
    heldInsuranceRetention,
    subcontractCosts,
    linkedPurchaseCosts,
    allocatedPayrollCosts,
    directContractExpenses,
    totalCosts,
    netProfit: cumulativeApprovedGross - totalCosts,
    financialProgressPercent,
    linkedCasesCosts,
    linkedCoursesCosts
  };
}

// ==================== PAYROLL MATH ====================

export function computeProgressiveIranPayrollTax(taxableMonthlyRial) {
  const exempt = 144000000;
  if (taxableMonthlyRial <= exempt) return 0;
  const brackets = [
    [144000000, 198000000, 0.1],
    [198000000, 320000000, 0.15],
    [320000000, 440000000, 0.2],
    [440000000, Number.MAX_SAFE_INTEGER, 0.3]
  ];
  let tax = 0;
  for (const [low, high, rate] of brackets) {
    if (taxableMonthlyRial > low) {
      tax += (Math.min(taxableMonthlyRial, high) - low) * rate;
    }
  }
  return Math.round(tax);
}

export function computePayrollSlip(staff, opts = {}) {
  const workedDays = Math.min(31, Math.max(0, parseInt(opts.workedDays ?? 30, 10) || 0));
  const factor = workedDays / 30;
  const baseSalary = Math.round(Math.max(0, Number(staff.baseSalary) || 0) * factor);
  const housingAllowance = Math.round(Math.max(0, Number(staff.housingAllowance) || 0) * factor);
  const foodAllowance = Math.round(Math.max(0, Number(staff.foodAllowance) || 0) * factor);
  const childAllowance = Math.round(Math.max(0, Number(staff.childAllowance) || 0) * factor);
  const overtimePay = Math.max(0, Number(opts.overtimePay) || 0);
  const missionPay = Math.max(0, Number(opts.missionPay) || 0);
  const commissionAndTeachingPay = Math.max(0, Number(opts.commissionAndTeachingPay) || 0);
  const settledCommissionPay = opts.settleCommissions ? commissionAndTeachingPay : 0;

  const grossPay = baseSalary + housingAllowance + foodAllowance + childAllowance + overtimePay + missionPay + commissionAndTeachingPay;
  const insurable = Math.max(0, baseSalary + housingAllowance + foodAllowance + overtimePay);
  const insured = staff.insured !== false;
  const employeeInsurance = insured && insurable > 0 ? Math.round(insurable * 0.07) : 0;
  const employerInsurance = insured && insurable > 0 ? Math.round(insurable * 0.23) : 0;
  const taxable = Math.max(0, grossPay - settledCommissionPay - employeeInsurance);
  const taxDeduction = opts.overrideTaxDeduction != null ? Math.max(0, Number(opts.overrideTaxDeduction) || 0) : computeProgressiveIranPayrollTax(taxable);
  const advanceDeduction = Math.max(0, Number(opts.advanceDeduction) || 0);
  const otherDeductions = Math.max(0, Number(opts.otherDeductions) || 0);
  const netPayable = Math.max(0, grossPay - employeeInsurance - taxDeduction - advanceDeduction - otherDeductions);

  return {
    staffId: staff.id,
    staffName: staff.name || "",
    personnelCode: staff.personnelCode || "",
    bankAccount: staff.bankAccount || "",
    costCenter: opts.costCenter || "GENERAL",
    contractId: opts.contractId || "",
    contractCode: opts.contractCode || "",
    workedDays,
    baseSalary,
    housingAllowance,
    foodAllowance,
    childAllowance,
    overtimePay,
    missionPay,
    commissionAndTeachingPay,
    settledCommissionPay,
    grossPay,
    insured,
    employeeInsurance,
    employerInsurance,
    taxDeduction,
    advanceDeduction,
    otherDeductions,
    netPayable,
    note: opts.note || ""
  };
}

export function buildPayrollJournalLines(run, payDirectlyFromBank = false) {
  const slips = run.slips || [];
  const totalSalary = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.grossPay) || 0) - (Number(sl.settledCommissionPay) || 0)), 0);
  const totalSettledComm = slips.reduce((s, sl) => s + Math.max(0, Number(sl.settledCommissionPay) || 0), 0);
  const totalEmployerIns = slips.reduce((s, sl) => s + Math.max(0, Number(sl.employerInsurance) || 0), 0);
  const totalStatutory = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.employeeInsurance) || 0) + (Number(sl.employerInsurance) || 0) + (Number(sl.taxDeduction) || 0) + (Number(sl.otherDeductions) || 0)), 0);
  const totalAdvance = slips.reduce((s, sl) => s + Math.max(0, Number(sl.advanceDeduction) || 0), 0);
  const totalNet = slips.reduce((s, sl) => s + Math.max(0, Number(sl.netPayable) || 0), 0);

  const expectedDebits = totalSalary + totalSettledComm + totalEmployerIns;
  const expectedCredits = totalStatutory + totalAdvance + totalNet;
  const adjustedNet = Math.max(0, totalNet + (expectedDebits - expectedCredits));

  const lines = [];
  if (totalSalary > 0) lines.push({ accountCode: "5110", debit: totalSalary, credit: 0, description: `هزینه حقوق و دستمزد پرسنل (${run.periodLabel})` });
  if (totalSettledComm > 0) lines.push({ accountCode: "2100", debit: totalSettledComm, credit: 0, description: `تسویه کارمزد/حق‌التدریس در لیست حقوق (${run.periodLabel})` });
  if (totalEmployerIns > 0) lines.push({ accountCode: "5120", debit: totalEmployerIns, credit: 0, description: `بیمه تأمین اجتماعی سهم کارفرما ۲۳٪ (${run.periodLabel})` });
  if (totalStatutory > 0) lines.push({ accountCode: "2400", debit: 0, credit: totalStatutory, description: `بیمه ۳۰٪، مالیات حقوق و کسورات قانونی (${run.periodLabel})` });
  if (totalAdvance > 0) lines.push({ accountCode: "1500", debit: 0, credit: totalAdvance, description: `کسر مساعده / تسویه تنخواه از حقوق (${run.periodLabel})` });
  if (adjustedNet > 0) {
    lines.push({
      accountCode: payDirectlyFromBank ? "1100" : "2120",
      debit: 0,
      credit: adjustedNet,
      description: payDirectlyFromBank ? `پرداخت مستقیم خالص حقوق از بانک (${run.periodLabel})` : `حقوق پرداختنی خالص پرسنل (${run.periodLabel})`
    });
  }
  return lines;
}

// ==================== SEQUENCE GENERATORS ====================

function maxSeqFromList(list, field, prefix) {
  let max = 100;
  for (const item of list || []) {
    const clean = toLatinDigits(item?.[field] || "").trim();
    if (clean.startsWith(prefix)) {
      const n = parseInt(clean.slice(prefix.length), 10);
      if (Number.isFinite(n) && n > max) max = n;
    } else {
      const m = clean.match(/(\d+)$/);
      if (m) {
        const n = parseInt(m[1], 10);
        if (Number.isFinite(n) && n > max) max = n;
      }
    }
  }
  return Math.max(max + 1, 101);
}

export function nextCaseNo(existingCases, year = currentShamsiYear()) {
  const prefix = `P-${year}-`;
  return `${prefix}${maxSeqFromList(existingCases, "caseNo", prefix)}`;
}

export function nextCourseCode(existingCourses, year = currentShamsiYear()) {
  const prefix = `TRN-${year}-`;
  return `${prefix}${maxSeqFromList(existingCourses, "courseCode", prefix)}`;
}

export function nextContractCode(existingContracts, year = currentShamsiYear()) {
  const prefix = `CNT-${year}-`;
  return `${prefix}${maxSeqFromList(existingContracts, "contractCode", prefix)}`;
}

export function nextLetterNumber(existingLetters, letterType = "OUTGOING", year = currentShamsiYear()) {
  const sym = letterType === "INCOMING" ? "و" : letterType === "INTERNAL" ? "د" : "ص";
  const prefix = `${year}/${sym}/`;
  const filtered = (existingLetters || []).filter((l) => l.letterType === letterType);
  return `${prefix}${maxSeqFromList(filtered, "letterNo", prefix)}`;
}

export function nextMinuteNumber(existingMinutes, year = currentShamsiYear()) {
  const prefix = `MTG-${year}-`;
  return `${prefix}${maxSeqFromList(existingMinutes, "minuteNo", prefix)}`;
}

export function nextJournalEntryNo(existingJournals) {
  let max = 0;
  for (const j of existingJournals || []) {
    const n = Number(j.entryNo) || 0;
    if (n > max) max = n;
  }
  return max + 1;
}

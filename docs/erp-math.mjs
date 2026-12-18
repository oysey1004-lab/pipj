// Pure domain logic, Shamsi calendar, RBAC, and double-entry accounting math
// Mirrored with Parham Imen Pardaz Jonoub Android Kotlin models for 100% parity.

export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyCT83xhc5lUBpBPI8i4g44c2XGY2HXtr8Y",
  authDomain: "gen-lang-client-0350100910.firebaseapp.com",
  projectId: "gen-lang-client-0350100910",
  storageBucket: "gen-lang-client-0350100910.firebasestorage.app",
  messagingSenderId: "58255693358"
};

export const GOOGLE_WEB_CLIENT_ID =
  "58255693358-s1f89pt2ude6n3nkpc27l47q3eukqeng.apps.googleusercontent.com";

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

export function imageDataUrlFromBase64(b64, defaultMime = "image/png") {
  const s = String(b64 || "").trim();
  if (!s) return "";
  if (s.startsWith("data:")) return s;
  let mime = defaultMime;
  if (s.startsWith("/9j/")) mime = "image/jpeg";
  else if (s.startsWith("iVBORw0")) mime = "image/png";
  else if (s.startsWith("UklGR")) mime = "image/webp";
  else if (s.startsWith("R0lGOD")) mime = "image/gif";
  return `data:${mime};base64,${s}`;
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

export function addDaysShamsi(dateStr, days) {
  const parts = toLatinDigits(dateStr).split("/");
  if (parts.length !== 3) return dateStr;
  let y = parseInt(parts[0], 10);
  let m = parseInt(parts[1], 10);
  let d = parseInt(parts[2], 10) + (Number(days) || 0);
  if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) return dateStr;
  while (d > daysInJalaliMonth(y, m)) {
    d -= daysInJalaliMonth(y, m);
    m += 1;
    if (m > 12) {
      m = 1;
      y += 1;
    }
  }
  while (d < 1) {
    m -= 1;
    if (m < 1) {
      m = 12;
      y -= 1;
    }
    d += daysInJalaliMonth(y, m);
  }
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
  const sign = rounded < 0 ? "-" : "";
  const absVal = Math.abs(rounded);
  if (absVal === Math.trunc(absVal)) {
    return toPersianDigits(sign + String(Math.trunc(absVal)).replace(/\B(?=(\d{3})+(?!\d))/g, "٬"));
  }
  const fixed = absVal.toFixed(2).replace(/\.?0+$/, "");
  const [intPart, fracPart] = fixed.split(".");
  const groupedInt = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, "٬");
  return toPersianDigits(fracPart ? `${sign}${groupedInt}.${fracPart}` : `${sign}${groupedInt}`);
}

export function formatGroupedNumericInput(raw, allowDecimal = false) {
  const s = String(raw == null ? "" : raw).trim();
  if (!s) return "";
  let normalized = "";
  for (const ch of s) {
    const code = ch.charCodeAt(0);
    if (code >= 0x06f0 && code <= 0x06f9) normalized += String.fromCharCode(48 + (code - 0x06f0));
    else if (code >= 0x0660 && code <= 0x0669) normalized += String.fromCharCode(48 + (code - 0x0660));
    else if (ch === "٫") normalized += ".";
    else if (ch === "," || ch === "٬" || ch === " ") continue;
    else normalized += ch;
  }
  const neg = normalized.startsWith("-") ? "-" : "";
  const body = neg ? normalized.slice(1) : normalized;
  let intDigits = "";
  let fracDigits = "";
  let hasDot = false;
  for (const ch of body) {
    if (ch >= "0" && ch <= "9") {
      if (hasDot) fracDigits += ch;
      else intDigits += ch;
    } else if (allowDecimal && ch === "." && !hasDot) {
      hasDot = true;
    }
  }
  if (!intDigits && !hasDot) return neg;
  if (intDigits.length > 1) {
    intDigits = intDigits.replace(/^0+(?=\d)/, "");
  }
  if (!intDigits && hasDot) intDigits = "0";
  const groupedInt = intDigits.replace(/\B(?=(\d{3})+(?!\d))/g, ",");
  return hasDot ? `${neg}${groupedInt}.${fracDigits}` : `${neg}${groupedInt}`;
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

export const DEFAULT_PORTAL_BASE_URL = "https://oysey1004-lab.github.io/pipj/";

export function normalizeDocId(raw, fallback = "") {
  const ascii = toLatinDigits(String(raw == null ? "" : raw))
    .trim()
    .replace(/[^a-zA-Z0-9_\-]+/g, "_")
    .replace(/_+/g, "_")
    .replace(/^[_-]+|[_-]+$/g, "")
    .slice(0, 120);
  return ascii || fallback;
}

export function extractCertCodeFromScan(raw) {
  const trimmed = String(raw == null ? "" : raw).trim();
  if (!trimmed) return "";
  if (trimmed.startsWith("PARHAM-CERT|")) {
    return (trimmed.split("|")[1] || "").trim();
  }
  const verifyMatch = trimmed.match(/[?&#](?:verify|cert)=([^&#\s]+)/i);
  if (verifyMatch && verifyMatch[1]) {
    try {
      return decodeURIComponent(verifyMatch[1]).trim();
    } catch (_) {
      return verifyMatch[1].trim();
    }
  }
  if (/^https?:\/\//i.test(trimmed)) {
    const cleanedUrl = trimmed.replace(/[?#].*$/, "").replace(/\/+$/, "");
    const lastSeg = cleanedUrl.split("/").pop() || "";
    if (lastSeg && !/\.html?$/i.test(lastSeg)) {
      try {
        return decodeURIComponent(lastSeg).trim();
      } catch (_) {
        return lastSeg.trim();
      }
    }
  }
  return trimmed;
}

export function normalizeCertDocId(rawCode) {
  const extracted = extractCertCodeFromScan(rawCode);
  return toLatinDigits(extracted)
    .replace(/^PARHAM-CERT\|/i, "")
    .split("|")[0]
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9_\-]/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 128);
}

export function buildCertificateVerifyUrl(certCode, portalBaseUrl = DEFAULT_PORTAL_BASE_URL) {
  const code = normalizeCertDocId(certCode);
  const rawBase = String(portalBaseUrl || "").trim() || DEFAULT_PORTAL_BASE_URL;
  if (!code) return rawBase;
  if (rawBase.includes("?")) {
    return `${rawBase}&verify=${encodeURIComponent(code)}`;
  }
  if (/\.html?$/i.test(rawBase)) {
    return `${rawBase}?verify=${encodeURIComponent(code)}`;
  }
  return `${rawBase.replace(/\/+$/, "")}/?verify=${encodeURIComponent(code)}`;
}

// ==================== ROLES & GRANULAR 21 PERMISSIONS ====================

export const USER_ROLES = [
  { key: "ADMIN", labelFa: "مدیر سیستم / مدیرعامل", shortLabelFa: "مدیر", wsArrayKey: "adminUids" },
  { key: "ACCOUNTANT", labelFa: "حسابدار / امور مالی", shortLabelFa: "مالی", wsArrayKey: "accountantUids" },
  { key: "PROJECT_MANAGER", labelFa: "سرپرست پروژه / پیمان", shortLabelFa: "پیمان", wsArrayKey: "projectManagerUids" },
  { key: "ADMIN_OFFICER", labelFa: "امور اداری / دبیرخانه", shortLabelFa: "اداری", wsArrayKey: "adminOfficerUids" },
  { key: "INSPECTOR", labelFa: "بازرس / کارشناس فنی", shortLabelFa: "بازرس", wsArrayKey: "inspectorUids" },
  { key: "INSTRUCTOR", labelFa: "مدرس دوره آموزشی", shortLabelFa: "مدرس", wsArrayKey: "instructorUids" }
];

export const PERMISSION_DEFS = [
  { key: "DASHBOARD", labelFa: "داشبورد و استعلام گواهینامه", groupFa: "عمومی" },
  { key: "CASES_VIEW", labelFa: "مشاهده پرونده‌های بازرسی", groupFa: "بازرسی فنی" },
  { key: "CASE_FINANCE", labelFa: "ایجاد پرونده، فاکتور و دریافت‌ها", groupFa: "بازرسی فنی" },
  { key: "CASE_FIELD", labelFa: "نتایج میدانی، چک‌لیست و عدم انطباق", groupFa: "بازرسی فنی" },
  { key: "CONTRACTING_OPS", labelFa: "قراردادها، فهرست‌بها و گزارش روزانه", groupFa: "پیمانکاری" },
  { key: "CONTRACTING_FINANCE", labelFa: "تأیید مالی صورت‌وضعیت و سپرده‌ها", groupFa: "پیمانکاری" },
  { key: "COURSES_VIEW", labelFa: "مشاهده دوره‌های آموزشی", groupFa: "آموزش" },
  { key: "COURSE_MANAGE", labelFa: "مدیریت دوره، ثبت‌نام، فاکتور و گواهینامه", groupFa: "آموزش" },
  { key: "COURSE_TEACH", labelFa: "حضور و غیاب و نمرات تئوری/عملی", groupFa: "آموزش" },
  { key: "LETTERS_MEETINGS", labelFa: "دبیرخانه، نامه‌ها و صورتجلسات", groupFa: "اداری و منابع انسانی" },
  { key: "OFFICE_TASKS", labelFa: "مدیریت کارتابل وظایف اداری", groupFa: "اداری و منابع انسانی" },
  { key: "LEAVE_SELF", labelFa: "ثبت و پیگیری مرخصی شخصی", groupFa: "اداری و منابع انسانی" },
  { key: "REVIEW_LEAVES", labelFa: "تأیید / رد مرخصی همکاران", groupFa: "اداری و منابع انسانی" },
  { key: "PAYROLL", labelFa: "محاسبه و صدور لیست حقوق", groupFa: "مالی و حسابداری" },
  { key: "ACCOUNTING", labelFa: "حسابداری دوبل، چک، خرید و تنخواه‌داری", groupFa: "مالی و حسابداری" },
  { key: "PETTY_CASH_SELF", labelFa: "مشاهده گردش تنخواه شخصی", groupFa: "مالی و حسابداری" },
  { key: "CLIENTS_MANAGE", labelFa: "افزودن و ویرایش کارفرمایان", groupFa: "پایه و تنظیمات" },
  { key: "EQUIPMENT_LAB", labelFa: "مدیریت تجهیزات کالیبره و کارفرما", groupFa: "پایه و تنظیمات" },
  { key: "EQUIPMENT_OFFICE", labelFa: "مدیریت اموال و تحویل تجهیزات اداری", groupFa: "پایه و تنظیمات" },
  { key: "SERVICES_SETTINGS", labelFa: "فرم‌ساز، تنظیمات شرکت، مهر و پشتیبان", groupFa: "پایه و تنظیمات" },
  { key: "TEAM_MANAGE", labelFa: "مدیریت پرسنل، نقش‌ها و کد دعوت", groupFa: "پایه و تنظیمات" }
];

export const ALL_PERMISSION_KEYS = PERMISSION_DEFS.map((p) => p.key);

export const ROLE_DEFAULT_PERMISSIONS = {
  ADMIN: [...ALL_PERMISSION_KEYS],
  ACCOUNTANT: [
    "DASHBOARD", "CASES_VIEW", "CASE_FINANCE", "CONTRACTING_FINANCE",
    "COURSES_VIEW", "COURSE_MANAGE", "PAYROLL", "ACCOUNTING",
    "CLIENTS_MANAGE", "LEAVE_SELF", "PETTY_CASH_SELF"
  ],
  PROJECT_MANAGER: [
    "CONTRACTING_OPS", "OFFICE_TASKS", "LEAVE_SELF", "PETTY_CASH_SELF"
  ],
  ADMIN_OFFICER: [
    "LETTERS_MEETINGS", "OFFICE_TASKS", "EQUIPMENT_OFFICE", "LEAVE_SELF"
  ],
  INSPECTOR: [
    "CASES_VIEW", "CASE_FIELD", "PETTY_CASH_SELF", "LEAVE_SELF"
  ],
  INSTRUCTOR: [
    "COURSES_VIEW", "COURSE_TEACH", "PETTY_CASH_SELF", "LEAVE_SELF"
  ]
};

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

export function defaultPermissionsForRoles(roles = []) {
  if (!Array.isArray(roles) || roles.length === 0) {
    return [...ROLE_DEFAULT_PERMISSIONS.INSPECTOR];
  }
  const set = new Set();
  for (const r of roles) {
    const defs = ROLE_DEFAULT_PERMISSIONS[r] || ROLE_DEFAULT_PERMISSIONS.INSPECTOR;
    for (const p of defs) set.add(p);
  }
  return ALL_PERMISSION_KEYS.filter((k) => set.has(k));
}

export function permissionsForUid(workspace, uid, staffList = []) {
  if (!workspace || !uid) return [];
  const roles = rolesForUid(workspace, uid);
  if (uid === workspace.ownerUid || roles.includes("ADMIN")) {
    return [...ALL_PERMISSION_KEYS];
  }
  const mp = workspace.memberPermissions;
  if (mp && typeof mp === "object" && Array.isArray(mp[uid])) {
    const valid = new Set(mp[uid].map((x) => String(x || "").trim().toUpperCase()));
    return ALL_PERMISSION_KEYS.filter((k) => valid.has(k));
  }
  const staffMatch = Array.isArray(staffList) ? staffList.find((s) => s.uid === uid && s.useCustomPermissions) : null;
  if (staffMatch && Array.isArray(staffMatch.customPermissions)) {
    const valid = new Set(staffMatch.customPermissions.map((x) => String(x || "").trim().toUpperCase()));
    return ALL_PERMISSION_KEYS.filter((k) => valid.has(k));
  }
  return defaultPermissionsForRoles(roles);
}

export function computeFinanceUids(workspace, staffList = []) {
  if (!workspace) return [];
  const set = new Set([
    ...(workspace.ownerUid ? [workspace.ownerUid] : []),
    ...(Array.isArray(workspace.adminUids) ? workspace.adminUids : []),
    ...(Array.isArray(workspace.accountantUids) ? workspace.accountantUids : [])
  ]);
  const memberList = Array.isArray(workspace.memberUids) ? workspace.memberUids : [];
  for (const uid of memberList) {
    const perms = permissionsForUid(workspace, uid, staffList);
    if (perms.includes("ACCOUNTING") || perms.includes("PAYROLL")) set.add(uid);
  }
  const mp = workspace.memberPermissions || {};
  for (const [uid, list] of Object.entries(mp)) {
    if (Array.isArray(list) && (list.includes("ACCOUNTING") || list.includes("PAYROLL"))) set.add(uid);
  }
  return Array.from(set).filter(Boolean);
}

export function computePermissions(workspace, uid, staffList = []) {
  const roles = rolesForUid(workspace, uid);
  const perms = permissionsForUid(workspace, uid, staffList);
  const permSet = new Set(perms);
  const has = (k) => permSet.has(k);

  const isAdmin = roles.includes("ADMIN");
  const isAccountant = roles.includes("ACCOUNTANT");
  const isProjectManager = isAdmin || roles.includes("PROJECT_MANAGER");
  const isAdminOfficer = isAdmin || roles.includes("ADMIN_OFFICER");
  const isInspector = isAdmin || roles.includes("INSPECTOR");
  const isInstructor = isAdmin || roles.includes("INSTRUCTOR");
  const hasCustomPermissions = Boolean(
    !isAdmin &&
      uid &&
      ((workspace?.memberPermissions && Array.isArray(workspace.memberPermissions[uid])) ||
        (Array.isArray(staffList) && staffList.some((s) => s.uid === uid && s.useCustomPermissions)))
  );

  const canViewDashboard = has("DASHBOARD");
  const canViewCases = has("CASES_VIEW") || has("CASE_FINANCE") || has("CASE_FIELD");
  const canEditCaseFinance = has("CASE_FINANCE");
  const canEditCaseField = has("CASE_FIELD");
  const canContractOps = has("CONTRACTING_OPS");
  const canContractFinance = has("CONTRACTING_FINANCE");
  const canViewCourses = has("COURSES_VIEW") || has("COURSE_MANAGE") || has("COURSE_TEACH");
  const canManageCourses = has("COURSE_MANAGE");
  const canTeachCourses = has("COURSE_TEACH");
  const canLettersMeetings = has("LETTERS_MEETINGS");
  const canManageTasks = has("OFFICE_TASKS");
  const canRequestSelfLeave = has("LEAVE_SELF");
  const canReviewLeaves = has("REVIEW_LEAVES");
  const canManagePayroll = has("PAYROLL");
  const canAccessAccounting = has("ACCOUNTING");
  const canPettyCashSelf = has("PETTY_CASH_SELF");
  const canManageClients = has("CLIENTS_MANAGE");
  const canManageLabEquipment = has("EQUIPMENT_LAB");
  const canManageOfficeEquipment = has("EQUIPMENT_OFFICE");
  const canManageServicesAndSettings = has("SERVICES_SETTINGS");
  const canManageTeam = has("TEAM_MANAGE");

  return {
    roles,
    permissions: perms,
    permSet,
    has,
    hasCustomPermissions,
    isAdmin,
    isAccountant,
    isFinance: isAdmin || canAccessAccounting || canEditCaseFinance || canContractFinance,
    isProjectManager,
    isAdminOfficer,
    isInspector,
    isInstructor,

    // Granular flags (all 21 capabilities)
    canViewDashboard,
    canViewCases,
    canEditCaseFinance,
    canEditCaseField,
    canContractOps,
    canContractFinance,
    canViewCourses,
    canManageCourses,
    canTeachCourses,
    canLettersMeetings,
    canManageTasks,
    canRequestSelfLeave,
    canReviewLeaves,
    canManagePayroll,
    canAccessAccounting,
    canPettyCashSelf,
    canManageClients,
    canManageLabEquipment,
    canManageOfficeEquipment,
    canManageServicesAndSettings,
    canManageTeam,

    // Composite navigation & compatibility flags
    canAccessDashboard: canViewDashboard,
    canAccessCases: canViewCases,
    canAccessContracting: canContractOps || canContractFinance,
    canApproveStatements: canContractFinance,
    canAccessCourses: canViewCourses,
    canGradeAndTakeAttendance: canManageCourses || canTeachCourses,
    canAccessAdminOffice: canLettersMeetings || canManageTasks || canRequestSelfLeave || canReviewLeaves,
    canManageLettersAndMeetings: canLettersMeetings,
    canAccessPayroll: canManagePayroll,
    canAccessAccountingOrSelfPettyCash: canAccessAccounting || canPettyCashSelf,
    canCustomizeSeals: canManageServicesAndSettings || canEditCaseFinance,
    canAccessManage:
      canManageClients ||
      canManageLabEquipment ||
      canManageOfficeEquipment ||
      canManageServicesAndSettings ||
      canManageTeam ||
      canEditCaseField
  };
}

// ==================== COST CENTERS & ACCOUNTS ====================

export const COST_CENTERS = [
  { key: "INSPECTION", labelFa: "بازرسی و ایمنی", color: "#06398a" },
  { key: "TRAINING", labelFa: "آموزش و دوره‌ها", color: "#158017" },
  { key: "CONTRACTING", labelFa: "عملیات پیمانکاری", color: "#e06d06" },
  { key: "GENERAL", labelFa: "عمومی و اداری", color: "#475569" }
];

export const CASE_STAGES = [
  { step: 0, labelFa: "پیش‌فاکتور", colorClass: "badge-amber" },
  { step: 1, labelFa: "تأیید و صدور فاکتور", colorClass: "badge-blue" },
  { step: 2, labelFa: "اعزام کارشناس", colorClass: "badge-purple" },
  { step: 3, labelFa: "ثبت نتایج و امضا", colorClass: "badge-teal" },
  { step: 4, labelFa: "صدور گواهینامه QR", colorClass: "badge-emerald" }
];

export const CHART_OF_ACCOUNTS = [
  { code: "1100", name: "بانک / صندوق (کل)", nature: "ASSET" },
  { code: "1101", name: "حساب بانکی تجاری اصلی", nature: "ASSET" },
  { code: "1102", name: "حساب بانکی ۲ / کارت‌خوان", nature: "ASSET" },
  { code: "1103", name: "صندوق شرکت", nature: "ASSET" },
  { code: "1200", name: "حساب‌های دریافتنی", nature: "ASSET" },
  { code: "1220", name: "دریافتنی صورت‌وضعیت کارکرد", nature: "ASSET" },
  { code: "1250", name: "سپرده حسن انجام کار نزد کارفرما", nature: "ASSET" },
  { code: "1260", name: "سپرده بیمه ماده ۳۸ نزد کارفرما", nature: "ASSET" },
  { code: "1300", name: "اسناد دریافتنی (چک)", nature: "ASSET" },
  { code: "1400", name: "مالیات ارزش افزوده ورودی (خرید)", nature: "ASSET" },
  { code: "1450", name: "پیش‌پرداخت مالیات عملکرد (مکسوره کارفرما)", nature: "ASSET" },
  { code: "1500", name: "تنخواه‌گردان کارشناسان", nature: "ASSET" },
  { code: "1600", name: "وام پرسنلی دریافتنی", nature: "ASSET" },
  { code: "1700", name: "دارایی‌های ثابت مشهود و تجهیزات", nature: "ASSET" },
  { code: "1790", name: "استهلاک انباشته دارایی‌های ثابت", nature: "ASSET" },
  { code: "2100", name: "بدهی به کارشناسان / مدرسین", nature: "LIABILITY" },
  { code: "2120", name: "حقوق پرداختنی پرسنل", nature: "LIABILITY" },
  { code: "2200", name: "حساب‌های پرداختنی تأمین‌کنندگان", nature: "LIABILITY" },
  { code: "2250", name: "پرداختنی پیمانکاران جزء", nature: "LIABILITY" },
  { code: "2260", name: "پیش‌دریافت پیمان‌ها", nature: "LIABILITY" },
  { code: "2300", name: "مالیات بر ارزش افزوده فروش", nature: "LIABILITY" },
  { code: "2310", name: "مالیات حقوق پرداختنی", nature: "LIABILITY" },
  { code: "2320", name: "مالیات تکلیفی کسرشده پرداختنی (ماده ۸۶/۱۰۴)", nature: "LIABILITY" },
  { code: "2400", name: "سایر کسورات قانونی و بیمه تکمیلی", nature: "LIABILITY" },
  { code: "2410", name: "حق بیمه تأمین اجتماعی پرداختنی (۳۰٪)", nature: "LIABILITY" },
  { code: "2420", name: "ذخیره سنوات و عیدی پرسنل", nature: "LIABILITY" },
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
  { code: "5115", name: "هزینه عیدی، پاداش و سنوات پرسنل", nature: "EXPENSE" },
  { code: "5120", name: "بیمه سهم کارفرما (۲۳٪)", nature: "EXPENSE" },
  { code: "5150", name: "هزینه پیمانکاران جزء", nature: "EXPENSE" },
  { code: "5200", name: "هزینه تجهیزات و کالیبراسیون", nature: "EXPENSE" },
  { code: "5300", name: "هزینه‌های عمومی و برگزاری دوره", nature: "EXPENSE" },
  { code: "5350", name: "هزینه جرائم پیمان و مالیات تکلیفی", nature: "EXPENSE" },
  { code: "5400", name: "اجاره و آب‌وبرق", nature: "EXPENSE" },
  { code: "5500", name: "حمل و ایاب‌ذهاب", nature: "EXPENSE" },
  { code: "5600", name: "تبلیغات و بازاریابی", nature: "EXPENSE" },
  { code: "5700", name: "هزینه استهلاک دارایی‌های ثابت", nature: "EXPENSE" }
];

export function isBankAccountCode(code) {
  const clean = String(code || "").trim();
  return clean.startsWith("110") && clean.length === 4;
}

export function resolveAccountName(code) {
  const found = CHART_OF_ACCOUNTS.find((a) => a.code === code)?.name;
  if (found) return found;
  if (isBankAccountCode(code)) return `حساب بانکی ${code}`;
  return `حساب ${code}`;
}

export function resolveAccountNature(code) {
  const found = CHART_OF_ACCOUNTS.find((a) => a.code === code)?.nature;
  if (found) return found;
  const c = String(code || "").trim();
  if (c.startsWith("1")) return "ASSET";
  if (c.startsWith("2")) return "LIABILITY";
  if (c.startsWith("3")) return "EQUITY";
  if (c.startsWith("4")) return "REVENUE";
  return "EXPENSE";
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

export function evaluateTestValue(rawValue, operatorOrMin, limitOrMax) {
  const op = String(operatorOrMin || "").trim();
  const isOp = ["<=", "<", ">=", ">", "=", "==", "manual"].includes(op);
  if (isOp) {
    if (op === "manual") {
      const s = String(rawValue == null ? "" : rawValue).trim();
      return s ? s : null;
    }
    const m = parseNum(rawValue, NaN);
    const l = parseNum(limitOrMax, NaN);
    if (!Number.isFinite(m) || !Number.isFinite(l)) return null;
    if (op === "<=") return m <= l ? "PASS" : "FAIL";
    if (op === "<") return m < l ? "PASS" : "FAIL";
    if (op === ">=") return m >= l ? "PASS" : "FAIL";
    if (op === ">") return m > l ? "PASS" : "FAIL";
    if (op === "=" || op === "==") return m === l ? "PASS" : "FAIL";
    return null;
  }
  const num = parseNum(rawValue, NaN);
  const minN = parseNum(operatorOrMin, NaN);
  const maxN = parseNum(limitOrMax, NaN);
  if (!Number.isFinite(num)) return null;
  if (Number.isFinite(minN) && num < minN) return "FAIL";
  if (Number.isFinite(maxN) && num > maxN) return "FAIL";
  if (Number.isFinite(minN) || Number.isFinite(maxN)) return "PASS";
  return null;
}

export function normalizeManualResult(raw) {
  const cleaned = String(raw == null ? "" : raw)
    .trim()
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/\u200c/g, " ")
    .replace(/\s+/g, " ");
  if (!cleaned) return "";
  switch (cleaned.toLowerCase()) {
    case "قبول":
    case "تایید":
    case "تأیید":
    case "منطبق":
    case "pass":
    case "ok":
    case "true":
      return "قبول";
    case "مردود":
    case "رد":
    case "نامنطبق":
    case "fail":
    case "false":
      return "مردود";
    case "عدم شمول":
    case "غیرمرتبط":
    case "na":
    case "n/a":
      return "عدم شمول";
    default:
      return cleaned;
  }
}

export function normalizeChecklistAnswer(raw) {
  const normalized = String(raw == null ? "" : raw)
    .trim()
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/\u200c/g, " ")
    .replace(/\s+/g, " ");
  if (!normalized) return "";
  switch (normalized.toLowerCase()) {
    case "منطبق":
    case "قبول":
    case "تایید":
    case "تأیید":
    case "pass":
    case "ok":
      return "منطبق";
    case "نامنطبق":
    case "عدم انطباق":
    case "مردود":
    case "رد":
    case "fail":
      return "نامنطبق";
    case "عدم شمول":
    case "غیرمرتبط":
    case "na":
    case "n/a":
      return "عدم شمول";
    default:
      return normalized;
  }
}

export function isPrintableChecklistAnswer(answer) {
  const normalized = normalizeChecklistAnswer(answer);
  if (!normalized) return false;
  return normalized !== "عدم شمول";
}

export function evaluateTestItem(testItem) {
  if (!testItem) return { status: null, labelFa: "" };
  const op = String(testItem.operator || "").trim().toLowerCase();
  if (op === "manual") {
    const rawManual = testItem.manualResult !== undefined ? testItem.manualResult : testItem.value;
    const manual = normalizeManualResult(rawManual);
    if (!manual) return { status: null, labelFa: "" };
    if (manual === "قبول") return { status: "PASS", labelFa: "قبول" };
    if (manual === "مردود") return { status: "FAIL", labelFa: "مردود" };
    if (manual === "عدم شمول") return { status: "NA", labelFa: "عدم شمول" };
    return { status: "MANUAL", labelFa: manual };
  }
  const rawVal = String(testItem.measured ?? testItem.value ?? "").trim();
  if (!rawVal) return { status: null, labelFa: "" };
  const res = op
    ? evaluateTestValue(rawVal, op, testItem.limit ?? testItem.defaultLimit ?? testItem.maxLimit)
    : evaluateTestValue(rawVal, testItem.minLimit, testItem.maxLimit);
  if (res === "PASS") return { status: "PASS", labelFa: "قبول" };
  if (res === "FAIL") return { status: "FAIL", labelFa: "مردود" };
  return { status: null, labelFa: "" };
}

export function hasEnteredTestValue(testItem) {
  if (!testItem) return false;
  const op = String(testItem.operator || "").trim().toLowerCase();
  if (op === "manual") {
    const rawManual = testItem.manualResult !== undefined ? testItem.manualResult : testItem.value;
    return Boolean(normalizeManualResult(rawManual));
  }
  return Boolean(String(testItem.measured ?? testItem.value ?? "").trim());
}

export function testNcSourceKey(testItem) {
  const label = canonicalTestLabel(testItem?.label || "");
  const cleanId = String(testItem?.identifier || "").trim();
  if (!cleanId) return label.slice(0, 160);
  return `${label} [شناسه: ${cleanId}]`.slice(0, 160);
}

export function computeCaseOverallResult(tests = [], checklistAnswers = {}) {
  const hasTestFail = (Array.isArray(tests) ? tests : []).some((t) => evaluateTestItem(t).status === "FAIL");
  const normChecks = Object.values(checklistAnswers || {}).map((v) => normalizeChecklistAnswer(v));
  const hasCheckFail = normChecks.some((v) => v === "نامنطبق");
  if (hasTestFail || hasCheckFail) return "عدم انطباق / نیازمند اصلاح";
  const hasAnyEntered =
    (Array.isArray(tests) ? tests : []).some((t) => hasEnteredTestValue(t)) ||
    normChecks.some((v) => v === "منطبق");
  return hasAnyEntered ? "تأیید و منطبق با استاندارد" : "";
}

export function normalizeIdentifierKey(raw) {
  return toLatinDigits(String(raw == null ? "" : raw).trim())
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/\s+/g, " ")
    .toLowerCase();
}

export function suggestNextEquipmentIdentifier(currentIdentifier, existingIdentifiers = []) {
  const used = new Set(
    (existingIdentifiers || [])
      .map((x) => normalizeIdentifierKey(x))
      .filter(Boolean)
  );
  const base = String(currentIdentifier == null ? "" : currentIdentifier).trim();
  if (!base) {
    for (let n = 2; n <= 500; n++) {
      const candidate = `مورد ${toPersianDigits(n)}`;
      if (!used.has(normalizeIdentifierKey(candidate))) return candidate;
    }
    return `مورد ${toPersianDigits(used.size + 2)}`;
  }
  const trailingMatch = /^(.*?)([0-9۰-۹٠-٩]+)$/.exec(base);
  if (trailingMatch) {
    const prefix = trailingMatch[1];
    const numRaw = trailingMatch[2];
    const usesPersian = /[۰-۹]/.test(numRaw);
    const padWidth = /^[0۰٠]/.test(numRaw) ? numRaw.length : 0;
    const startNum = parseInt(toLatinDigits(numRaw), 10) || 1;
    for (let nextNum = startNum + 1; nextNum <= startNum + 500; nextNum++) {
      const rawDigits = padWidth > 1 ? String(nextNum).padStart(padWidth, "0") : String(nextNum);
      const formattedDigits = usesPersian ? toPersianDigits(rawDigits) : rawDigits;
      const candidate = `${prefix}${formattedDigits}`;
      if (!used.has(normalizeIdentifierKey(candidate))) return candidate;
    }
  }
  const useLatinStyle = /[A-Za-z]/.test(base) && !/[\u0600-\u06FF]/.test(base);
  const sep = /[-_\s]$/.test(base) ? "" : useLatinStyle ? "-" : " ";
  for (let seq = 2; seq <= 500; seq++) {
    const suffix = useLatinStyle ? String(seq) : toPersianDigits(seq);
    const candidate = `${base}${sep}${suffix}`;
    if (!used.has(normalizeIdentifierKey(candidate))) return candidate;
  }
  return `${base}${sep}${toPersianDigits(used.size + 2)}`;
}

export function expandEquipmentIdentifiers(baseIdentifier, count = 1, existingIdentifiers = []) {
  const safeCount = Math.min(20, Math.max(1, Number(count) || 1));
  const cleanBase = String(baseIdentifier == null ? "" : baseIdentifier).trim();
  if (safeCount === 1) return [cleanBase];

  const tracking = [...(existingIdentifiers || [])];
  const result = [];
  if (!cleanBase) {
    let n = 1;
    while (result.length < safeCount && n <= 500) {
      const cand = `مورد ${toPersianDigits(n)}`;
      const key = normalizeIdentifierKey(cand);
      if (!tracking.some((x) => normalizeIdentifierKey(x) === key)) {
        result.push(cand);
        tracking.push(cand);
      }
      n++;
    }
    return result;
  }
  const hasTrailingDigits = /[0-9۰-۹٠-٩]+$/.test(cleanBase);
  let current = hasTrailingDigits
    ? cleanBase
    : (() => {
        const useLatinStyle = /[A-Za-z]/.test(cleanBase) && !/[\u0600-\u06FF]/.test(cleanBase);
        const sep = /[-_\s]$/.test(cleanBase) ? "" : useLatinStyle ? "-" : " ";
        return `${cleanBase}${sep}${useLatinStyle ? "1" : "۱"}`;
      })();
  if (tracking.some((x) => normalizeIdentifierKey(x) === normalizeIdentifierKey(current))) {
    current = suggestNextEquipmentIdentifier(current, tracking);
  }
  result.push(current);
  tracking.push(current);
  while (result.length < safeCount) {
    const next = suggestNextEquipmentIdentifier(current, tracking);
    result.push(next);
    tracking.push(next);
    current = next;
  }
  return result;
}

export function normalizeTestLabelKey(raw) {
  return String(raw == null ? "" : raw)
    .trim()
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/\s+/g, " ");
}

export const LEGACY_TEST_ALIASES = {
  [normalizeTestLabelKey("تست نجات اضطراری (Blackout / UPS / چرخ دستی / شیر دستی)")]:
    "تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)"
};

export function canonicalTestLabel(raw) {
  const norm = normalizeTestLabelKey(raw);
  return LEGACY_TEST_ALIASES[norm] || String(raw == null ? "" : raw).trim();
}

export function canonicalTestLabelKey(raw) {
  return normalizeTestLabelKey(canonicalTestLabel(raw));
}

export function mergeTemplateTests(sourceList = [], stdTests = []) {
  const uniqueStd = [];
  const stdByLabel = new Map();
  for (const st of Array.isArray(stdTests) ? stdTests : []) {
    const key = canonicalTestLabelKey(st?.label);
    if (!key || stdByLabel.has(key)) continue;
    stdByLabel.set(key, st);
    uniqueStd.push(st);
  }
  const mapTemplateRow = (st) => ({
    key: st.key || st.label,
    label: st.label,
    unit: st.unit || "",
    operator: st.operator || "",
    defaultLimit: st.defaultLimit || st.limit || "",
    limit: st.limit || st.defaultLimit || "",
    minLimit: st.minLimit || "",
    maxLimit: st.maxLimit || "",
    value: "",
    measured: "",
    status: "",
    manualResult: "",
    identifier: "",
    note: "",
    equipTypeFilter: st.equipTypeFilter || ""
  });
  if (!Array.isArray(sourceList) || !sourceList.length) {
    return uniqueStd.map(mapTemplateRow);
  }
  const enriched = sourceList.map((t) => {
    const rawLabel = String(t?.label || "").trim();
    const canonKey = canonicalTestLabelKey(rawLabel);
    const st = stdByLabel.get(canonKey);
    const aliasLabel = LEGACY_TEST_ALIASES[normalizeTestLabelKey(rawLabel)];
    const migratedLabel = st?.label || aliasLabel || rawLabel;
    const wasMigrated = migratedLabel !== rawLabel;

    const op = String(t?.operator || st?.operator || "").trim();
    const isManual = op.toLowerCase() === "manual";
    let cleanManual = "";
    let cleanVal = "";
    let cleanMeasured = "";
    if (isManual) {
      // Only migrate legacy status into manualResult when manualResult/value were never present on disk
      const rawManual =
        t?.manualResult !== undefined
          ? t.manualResult
          : t?.value !== undefined
            ? t.value
            : t?.status || "";
      cleanManual = normalizeManualResult(rawManual);
      cleanVal = cleanManual;
    } else {
      const rawMeas = String(t?.measured ?? t?.value ?? "").trim();
      cleanMeasured = rawMeas;
      cleanVal = rawMeas;
    }

    const curLimit = t?.limit || t?.defaultLimit || st?.defaultLimit || t?.maxLimit || t?.minLimit || "";
    const row = {
      ...(st || {}),
      ...(t || {}),
      key: st?.key || t?.key || migratedLabel || "",
      label: migratedLabel,
      unit: st?.unit || t?.unit || "",
      operator: op,
      defaultLimit: t?.defaultLimit || curLimit,
      limit: curLimit,
      minLimit: t?.minLimit ?? st?.minLimit ?? "",
      maxLimit: t?.maxLimit ?? st?.maxLimit ?? "",
      value: cleanVal,
      measured: cleanMeasured,
      manualResult: cleanManual,
      identifier: String(t?.identifier || ""),
      note: String(t?.note || ""),
      equipTypeFilter: st?.equipTypeFilter || t?.equipTypeFilter || ""
    };
    const ev = evaluateTestItem(row);
    row.status = ev.status === "PASS" || ev.status === "FAIL" || ev.status === "NA" ? ev.status : "";
    return { row, wasMigrated };
  });

  // Drop legacy-aliased ghost rows when an existing canonical row already holds a value for the same identifier
  const canonicalKeysEntered = new Set(
    enriched
      .filter(({ row, wasMigrated }) => !wasMigrated && hasEnteredTestValue(row))
      .map(({ row }) => `${normalizeTestLabelKey(row.label)}||${normalizeIdentifierKey(row.identifier)}`)
  );
  const dedupedAliases = enriched
    .filter(({ row, wasMigrated }) => {
      if (!wasMigrated) return true;
      const pair = `${normalizeTestLabelKey(row.label)}||${normalizeIdentifierKey(row.identifier)}`;
      return !canonicalKeysEntered.has(pair);
    })
    .map(({ row }) => row);

  const nonBlankKeys = new Set(
    dedupedAliases
      .filter((row) =>
        hasEnteredTestValue(row) ||
        Boolean(String(row.identifier || "").trim()) ||
        Boolean(String(row.note || "").trim())
      )
      .map((row) => normalizeTestLabelKey(row.label))
  );

  const seenEmpty = new Set();
  const collapsed = dedupedAliases.filter((row) => {
    const hasExtra =
      Boolean(String(row.identifier || "").trim()) ||
      Boolean(String(row.note || "").trim());
    if (!hasEnteredTestValue(row) && !hasExtra) {
      const k = normalizeTestLabelKey(row.label);
      if (nonBlankKeys.has(k) || seenEmpty.has(k)) return false;
      seenEmpty.add(k);
    }
    return true;
  });
  const existingKeys = new Set(collapsed.map((row) => normalizeTestLabelKey(row.label)));
  const missing = uniqueStd
    .filter((st) => !existingKeys.has(normalizeTestLabelKey(st.label)))
    .map(mapTemplateRow);
  return [...collapsed, ...missing];
}

export function duplicateTestResultRow(allTests = [], targetIndex) {
  if (!Array.isArray(allTests) || targetIndex < 0 || targetIndex >= allTests.length) return allTests;
  const target = allTests[targetIndex];
  const targetKey = normalizeTestLabelKey(target.label || "");
  const sameLabelIds = allTests
    .filter((t) => normalizeTestLabelKey(t.label || "") === targetKey)
    .map((t) => t.identifier || "");
  const nextId = suggestNextEquipmentIdentifier(target.identifier || "", sameLabelIds);
  const clone = {
    ...target,
    value: "",
    measured: "",
    manualResult: "",
    status: "",
    identifier: nextId
  };
  const copy = allTests.slice();
  copy.splice(targetIndex + 1, 0, clone);
  return copy;
}

export function distinctTestIdentifiers(tests = []) {
  const seen = new Set();
  const out = [];
  for (const t of tests || []) {
    const clean = String(t?.identifier || "").trim();
    if (!clean) continue;
    const key = normalizeIdentifierKey(clean);
    if (!seen.has(key)) {
      seen.add(key);
      out.push(clean);
    }
  }
  return out;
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
  const totalEquity = bal("3100") + bal("3300") + bal("3400") + bal("3200") + netProfit;

  const bankAgg = tb.filter((r) => isBankAccountCode(r.code)).reduce((s, r) => s + r.netBalance, 0);

  return {
    bankBalance: bankAgg,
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
    withholdingTaxAsset: bal("1450"),
    staffLoansReceivable: bal("1600"),
    fixedAssetsNet: Math.max(0, bal("1700") + bal("1790")),
    salaryTaxPayable: bal("2310"),
    withholdingTaxPayable: bal("2320"),
    ssoPayable: bal("2410"),
    sanavatReserve: bal("2420"),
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
  const taxWithheld = Math.max(0, Number(st.taxDeduction) || 0);
  const penalty = Math.max(0, Number(st.penaltyDeduction) || 0);
  const taxAndPenalty = taxWithheld + penalty;
  const netAr = Math.max(0, Number(st.netPayable) || 0);
  const totalCredits = baseRev + vat;
  const nonArDebits = perfRet + insRet + prepay + taxAndPenalty;
  const adjustedAr = netAr + nonArDebits !== totalCredits ? Math.max(0, totalCredits - nonArDebits) : netAr;

  const clientTaf = st.clientId
    ? { tafziliId: st.clientId, tafziliType: "CLIENT", tafziliName: st.clientName || "" }
    : {};

  const lines = [];
  if (adjustedAr > 0) lines.push({ accountCode: "1200", debit: adjustedAr, credit: 0, description: `مطالبات صورت‌وضعیت ${st.statementCode} (${st.clientName})`, ...clientTaf });
  if (perfRet > 0) lines.push({ accountCode: "1250", debit: perfRet, credit: 0, description: `سپرده حسن انجام کار نزد کارفرما - ${st.contractCode}`, ...clientTaf });
  if (insRet > 0) lines.push({ accountCode: "1260", debit: insRet, credit: 0, description: `سپرده بیمه ماده ۳۸ نزد کارفرما - ${st.contractCode}`, ...clientTaf });
  if (prepay > 0) lines.push({ accountCode: "2260", debit: prepay, credit: 0, description: `استرداد پیش‌پرداخت صورت‌وضعیت ${st.statementCode}`, ...clientTaf });
  if (taxWithheld > 0) lines.push({ accountCode: "1450", debit: taxWithheld, credit: 0, description: `پیش‌پرداخت مالیات تکلیفی مکسوره صورت‌وضعیت ${st.statementCode}`, ...clientTaf });
  if (penalty > 0) lines.push({ accountCode: "5350", debit: penalty, credit: 0, description: `جرائم و کسورات غیرقابل‌استرداد صورت‌وضعیت ${st.statementCode}` });
  if (baseRev > 0) lines.push({ accountCode: "4300", debit: 0, credit: baseRev, description: `درآمد پیمان ${st.contractCode} - ${st.statementCode}` });
  if (vat > 0) lines.push({ accountCode: "2300", debit: 0, credit: vat, description: `ارزش افزوده صورت‌وضعیت ${st.statementCode}` });
  return lines;
}

export function buildRetentionReleaseJournalLines(st, isInsuranceRetention, amount, clearanceNo = "") {
  const amt = Math.max(0, Number(amount) || 0);
  if (amt <= 0) return [];
  const accountCode = isInsuranceRetention ? "1260" : "1250";
  const label = isInsuranceRetention
    ? `آزادسازی سپرده بیمه ماده ۳۸${clearanceNo ? ` (مفاصاحساب ${clearanceNo})` : ""}`
    : "آزادسازی سپرده حسن انجام کار";
  const clientTaf = st.clientId
    ? { tafziliId: st.clientId, tafziliType: "CLIENT", tafziliName: st.clientName || "" }
    : {};
  return [
    { accountCode: "1100", debit: amt, credit: 0, description: `${label} - ${st.contractCode || ""}` },
    { accountCode, debit: 0, credit: amt, description: `${label} (${st.statementCode || ""})`, ...clientTaf }
  ];
}

export function buildSubcontractStatementJournalLines(subStmt) {
  const gross = Math.max(0, Number(subStmt.grossAmount) || 0);
  const withheld = Math.max(0, (Number(subStmt.retentionAmount) || 0) + (Number(subStmt.otherDeductions) || 0));
  const net = Math.max(0, gross - withheld);
  const supTaf = subStmt.supplierId
    ? { tafziliId: subStmt.supplierId, tafziliType: "SUPPLIER", tafziliName: subStmt.supplierName || "" }
    : {};
  const lines = [
    { accountCode: "5150", debit: gross, credit: 0, description: `کارکرد پیمانکار جزء ${subStmt.supplierName || ""} (${subStmt.contractCode || ""})`, ...supTaf }
  ];
  if (net > 0) lines.push({ accountCode: "2250", debit: 0, credit: net, description: `بدهی خالص به پیمانکار جزء ${subStmt.supplierName || ""}`, ...supTaf });
  if (withheld > 0) lines.push({ accountCode: "2400", debit: 0, credit: withheld, description: `کسورات / سپرده پیمانکار جزء ${subStmt.supplierName || ""}`, ...supTaf });
  return lines;
}

export function buildSubcontractPaymentJournalLines(subStmt, amount) {
  const amt = Math.max(0, Number(amount) || 0);
  if (amt <= 0) return [];
  const supTaf = subStmt.supplierId
    ? { tafziliId: subStmt.supplierId, tafziliType: "SUPPLIER", tafziliName: subStmt.supplierName || "" }
    : {};
  return [
    { accountCode: "2250", debit: amt, credit: 0, description: `پرداخت به پیمانکار جزء ${subStmt.supplierName || ""} (${subStmt.contractCode || ""})`, ...supTaf },
    { accountCode: "1100", debit: 0, credit: amt, description: `پرداخت بانکی صورت‌وضعیت پیمانکار جزء #${subStmt.statementNo || 1}` }
  ];
}

export function effectiveCaseFieldExpenses(c) {
  if (Array.isArray(c?.caseExpenses) && c.caseExpenses.length > 0) {
    return c.caseExpenses.reduce((s, e) => s + Math.max(0, Number(e?.amount) || 0), 0);
  }
  return Math.max(0, Number(c?.fieldExpenseAmount) || 0);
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
  const linkedCasesCosts = contractCases.reduce((s, c) => s + Math.max(0, Number(c.commissionAmount) || 0) + effectiveCaseFieldExpenses(c), 0);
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
      }, 0) + approved.reduce((s, a) => s + (Number(a.penaltyDeduction) || 0), 0);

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

const DEFAULT_PAYROLL_TAX_BRACKETS = [
  { fromMonthlyRial: 144000000, toMonthlyRial: 198000000, rate: 0.1 },
  { fromMonthlyRial: 198000000, toMonthlyRial: 320000000, rate: 0.15 },
  { fromMonthlyRial: 320000000, toMonthlyRial: 440000000, rate: 0.2 },
  { fromMonthlyRial: 440000000, toMonthlyRial: 0, rate: 0.3 }
];

export function computeProgressiveIranPayrollTax(taxableMonthlyRial, fiscalConfig = null) {
  const exempt = Number(fiscalConfig?.monthlySalaryTaxExemptRial ?? 144000000);
  if (taxableMonthlyRial <= exempt) return 0;
  const brackets =
    Array.isArray(fiscalConfig?.salaryTaxBrackets) && fiscalConfig.salaryTaxBrackets.length > 0
      ? fiscalConfig.salaryTaxBrackets
      : DEFAULT_PAYROLL_TAX_BRACKETS;
  let tax = 0;
  for (const b of brackets) {
    const low = Number(b.fromMonthlyRial) || 0;
    const high = (Number(b.toMonthlyRial) || 0) <= 0 ? Number.MAX_SAFE_INTEGER : Number(b.toMonthlyRial);
    const rate = Number(b.rate) || 0;
    if (taxableMonthlyRial > low) {
      tax += (Math.min(taxableMonthlyRial, high) - low) * rate;
    }
  }
  return Math.round(tax);
}

export function computePayrollSlip(staff, opts = {}) {
  const fc = opts.fiscalConfig || null;
  const workedDays = Math.min(31, Math.max(0, parseInt(opts.workedDays ?? 30, 10) || 0));
  const leaveWithoutPayDays = Math.max(0, parseInt(opts.leaveWithoutPayDays ?? 0, 10) || 0);
  const sickLeaveDays = Math.max(0, parseInt(opts.sickLeaveDays ?? 0, 10) || 0);
  const factor = workedDays / 30;
  const baseSalary = Math.round(Math.max(0, Number(staff.baseSalary) || 0) * factor);
  const housingAllowance = Math.round(Math.max(0, Number(staff.housingAllowance) || 0) * factor);
  const foodAllowance = Math.round(Math.max(0, Number(staff.foodAllowance) || 0) * factor);
  const childAllowance = Math.round(Math.max(0, Number(staff.childAllowance) || 0) * factor);
  const maritalAllowance = Math.round(Math.max(0, Number(staff.maritalAllowance) || 0) * factor);
  const overtimePay = Math.max(0, Number(opts.overtimePay) || 0);
  const missionPay = Math.max(0, Number(opts.missionPay) || 0);
  const commissionAndTeachingPay = Math.max(0, Number(opts.commissionAndTeachingPay) || 0);
  const sanavatPay = Math.max(0, Number(opts.sanavatPay) || 0);
  const eidiPay = Math.max(0, Number(opts.eidiPay) || 0);
  const settledCommissionPay = opts.settleCommissions ? commissionAndTeachingPay : 0;

  const grossPay =
    baseSalary +
    housingAllowance +
    foodAllowance +
    childAllowance +
    maritalAllowance +
    overtimePay +
    missionPay +
    commissionAndTeachingPay +
    sanavatPay +
    eidiPay;

  const rawInsurable = Math.max(0, baseSalary + housingAllowance + foodAllowance + maritalAllowance + overtimePay);
  const minDaily = Number(fc?.ssoMinDailyWageRial ?? 3463656);
  const maxMult = Number(fc?.ssoMaxWageMultiplier ?? 7);
  const ssoCeiling = workedDays > 0 && minDaily > 0 ? minDaily * maxMult * workedDays : Number.MAX_SAFE_INTEGER;
  const insurableWage = Math.min(rawInsurable, ssoCeiling);

  const insured = staff.insured !== false;
  const empRate = Number(fc?.ssoEmployeeRate ?? 0.07);
  const erBaseRate = Number(fc?.ssoEmployerRate ?? 0.2);
  const erUnempRate = Number(fc?.ssoUnemploymentRate ?? 0.03);
  const employeeInsurance = insured && insurableWage > 0 ? Math.round(insurableWage * empRate) : 0;
  const employerBaseIns = insured && insurableWage > 0 ? Math.round(insurableWage * erBaseRate) : 0;
  const employerUnempIns = insured && insurableWage > 0 ? Math.round(insurableWage * erUnempRate) : 0;
  const employerInsurance = employerBaseIns + employerUnempIns;

  const taxableRegular = Math.max(0, grossPay - sanavatPay - eidiPay - settledCommissionPay - employeeInsurance);
  const taxDeduction =
    opts.overrideTaxDeduction != null
      ? Math.max(0, Number(opts.overrideTaxDeduction) || 0)
      : computeProgressiveIranPayrollTax(taxableRegular, fc);

  const eidiExempt = Number(fc?.eidiTaxExemptRial ?? 144000000);
  const eidiTax = eidiPay > 0 ? Math.round(Math.max(0, eidiPay - eidiExempt) * 0.1) : 0;

  const advanceDeduction = Math.max(0, Number(opts.advanceDeduction) || 0);
  const loanInstallmentDeduction = Math.max(0, Number(opts.loanInstallmentDeduction) || 0);
  const supplementaryInsuranceDeduction = Math.max(0, Number(opts.supplementaryInsuranceDeduction) || 0);
  const otherDeductions = Math.max(0, Number(opts.otherDeductions) || 0);

  const netPayable = Math.max(
    0,
    grossPay -
      employeeInsurance -
      taxDeduction -
      eidiTax -
      advanceDeduction -
      loanInstallmentDeduction -
      supplementaryInsuranceDeduction -
      otherDeductions
  );

  return {
    staffId: staff.id,
    staffName: staff.name || "",
    personnelCode: staff.personnelCode || "",
    bankAccount: staff.bankAccount || "",
    costCenter: opts.costCenter || "GENERAL",
    contractId: opts.contractId || "",
    contractCode: opts.contractCode || "",
    workedDays,
    leaveWithoutPayDays,
    sickLeaveDays,
    baseSalary,
    housingAllowance,
    foodAllowance,
    childAllowance,
    maritalAllowance,
    overtimePay,
    missionPay,
    commissionAndTeachingPay,
    settledCommissionPay,
    sanavatPay,
    eidiPay,
    eidiTax,
    grossPay,
    insured,
    insurableWage,
    employeeInsurance,
    employerBaseIns,
    employerUnempIns,
    employerInsurance,
    taxDeduction,
    advanceDeduction,
    loanInstallmentDeduction,
    loanId: opts.loanId || "",
    supplementaryInsuranceDeduction,
    otherDeductions,
    netPayable,
    note: opts.note || ""
  };
}

export function buildPayrollJournalLines(run, payDirectlyFromBank = false, bankAccountCode = "1100") {
  const slips = run.slips || [];
  const totalRegularSalary = slips.reduce(
    (s, sl) => s + Math.max(0, (Number(sl.grossPay) || 0) - (Number(sl.settledCommissionPay) || 0) - (Number(sl.sanavatPay) || 0) - (Number(sl.eidiPay) || 0)),
    0
  );
  const totalSanavatEidi = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.sanavatPay) || 0) + (Number(sl.eidiPay) || 0)), 0);
  const totalSettledComm = slips.reduce((s, sl) => s + Math.max(0, Number(sl.settledCommissionPay) || 0), 0);
  const totalEmployerIns = slips.reduce((s, sl) => s + Math.max(0, Number(sl.employerInsurance) || 0), 0);

  const totalSso30 = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.employeeInsurance) || 0) + (Number(sl.employerInsurance) || 0)), 0);
  const totalSalaryTax = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.taxDeduction) || 0) + (Number(sl.eidiTax) || 0)), 0);
  const totalOtherLegal = slips.reduce((s, sl) => s + Math.max(0, (Number(sl.supplementaryInsuranceDeduction) || 0) + (Number(sl.otherDeductions) || 0)), 0);
  const totalLoanRepay = slips.reduce((s, sl) => s + Math.max(0, Number(sl.loanInstallmentDeduction) || 0), 0);
  const totalAdvance = slips.reduce((s, sl) => s + Math.max(0, Number(sl.advanceDeduction) || 0), 0);
  const totalNet = slips.reduce((s, sl) => s + Math.max(0, Number(sl.netPayable) || 0), 0);

  const expectedDebits = totalRegularSalary + totalSanavatEidi + totalSettledComm + totalEmployerIns;
  const expectedCredits = totalSso30 + totalSalaryTax + totalOtherLegal + totalLoanRepay + totalAdvance + totalNet;
  const adjustedNet = Math.max(0, totalNet + (expectedDebits - expectedCredits));
  const bankCode = String(bankAccountCode || "").trim() || "1100";

  const lines = [];
  if (totalRegularSalary > 0) lines.push({ accountCode: "5110", debit: totalRegularSalary, credit: 0, description: `هزینه حقوق و دستمزد پرسنل (${run.periodLabel})` });
  if (totalSanavatEidi > 0) lines.push({ accountCode: "5115", debit: totalSanavatEidi, credit: 0, description: `هزینه عیدی و سنوات پرداختی (${run.periodLabel})` });
  if (totalSettledComm > 0) lines.push({ accountCode: "2100", debit: totalSettledComm, credit: 0, description: `تسویه کارمزد/حق‌التدریس در لیست حقوق (${run.periodLabel})` });
  if (totalEmployerIns > 0) lines.push({ accountCode: "5120", debit: totalEmployerIns, credit: 0, description: `بیمه تأمین اجتماعی سهم کارفرما ۲۳٪ (${run.periodLabel})` });
  if (totalSso30 > 0) lines.push({ accountCode: "2410", debit: 0, credit: totalSso30, description: `حق بیمه تأمین اجتماعی ۳۰٪ پرداختنی (${run.periodLabel})` });
  if (totalSalaryTax > 0) lines.push({ accountCode: "2310", debit: 0, credit: totalSalaryTax, description: `مالیات حقوق و عیدی پرداختنی (${run.periodLabel})` });
  if (totalOtherLegal > 0) lines.push({ accountCode: "2400", debit: 0, credit: totalOtherLegal, description: `بیمه تکمیلی و سایر کسورات (${run.periodLabel})` });
  if (totalLoanRepay > 0) lines.push({ accountCode: "1600", debit: 0, credit: totalLoanRepay, description: `بازپرداخت اقساط وام پرسنلی (${run.periodLabel})` });
  if (totalAdvance > 0) lines.push({ accountCode: "1500", debit: 0, credit: totalAdvance, description: `کسر مساعده / تسویه تنخواه از حقوق (${run.periodLabel})` });
  if (adjustedNet > 0) {
    lines.push({
      accountCode: payDirectlyFromBank ? bankCode : "2120",
      debit: 0,
      credit: adjustedNet,
      description: payDirectlyFromBank ? `پرداخت مستقیم خالص حقوق از بانک (${run.periodLabel})` : `حقوق پرداختنی خالص پرسنل (${run.periodLabel})`
    });
  }
  return lines;
}

export function buildPayrollDisbursementJournalLines(run, bankAccountCode = "1100") {
  const totalNet = (run.slips || []).reduce((s, x) => s + Math.max(0, Number(x.netPayable) || 0), 0);
  if (totalNet <= 0) return [];
  const bankCode = String(bankAccountCode || "").trim() || "1100";
  return [
    { accountCode: "2120", debit: totalNet, credit: 0, description: `تسویه حقوق پرداختنی پرسنل (${run.periodLabel})` },
    { accountCode: bankCode, debit: 0, credit: totalNet, description: `واریز حقوق پرسنل از بانک (${run.periodLabel})` }
  ];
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

// ==================== MULTI-DOCUMENT SEAL & CERTIFICATE LAYOUTS ====================

export const DOCUMENT_SEAL_SCOPES = [
  { key: "INVOICE", labelFa: "پیش‌فاکتور / فاکتور", defaultSellerTitle: "مهر و امضاء فروشنده / مجری", defaultClientTitle: "تأیید و امضاء خریدار / کارفرما", defaultThirdTitle: "تأیید واحد مالی / حسابداری", primaryRoleLabel: "فروشنده / صادرکننده", thirdRoleLabel: "واحد مالی / حسابداری", clientRoleLabel: "خریدار / کارفرما", supportsTechAutoName: false, showProformaOption: true },
  { key: "SERVICE_CONTRACT", labelFa: "قرارداد خدمات", defaultSellerTitle: "امضاء و مهر مجری", defaultClientTitle: "امضاء و مهر کارفرما", defaultThirdTitle: "تأیید ناظر فنی / مالی", primaryRoleLabel: "مجری / پیمانکار", thirdRoleLabel: "ناظر فنی / مالی", clientRoleLabel: "کارفرما / طرف دوم", supportsTechAutoName: true, showProformaOption: false },
  { key: "INSPECTION_REPORT", labelFa: "گزارش فنی بازرسی", defaultSellerTitle: "امضاء بازرس مسئول", defaultClientTitle: "تأیید نماینده کارفرما", defaultThirdTitle: "تأیید مدیر فنی", primaryRoleLabel: "بازرس مسئول", thirdRoleLabel: "مدیر فنی", clientRoleLabel: "نماینده کارفرما", supportsTechAutoName: true, showProformaOption: false },
  { key: "COURSE_ROSTER", labelFa: "صورتجلسه حضور و نمرات", defaultSellerTitle: "تأیید واحد آموزش و مدیریت", defaultClientTitle: "امضاء مدرس دوره", defaultThirdTitle: "ناظر آزمون", primaryRoleLabel: "واحد آموزش و مدیریت", thirdRoleLabel: "ناظر آزمون", clientRoleLabel: "مدرس دوره", supportsTechAutoName: true, showProformaOption: false },
  { key: "PROGRESS_STATEMENT", labelFa: "صورت‌وضعیت کارکرد پیمان", defaultSellerTitle: "مدیرعامل / مجری", defaultClientTitle: "تأیید کارفرما / دستگاه نظارت", defaultThirdTitle: "امور مالی / حسابداری", primaryRoleLabel: "مجری / پیمانکار", thirdRoleLabel: "امور مالی / حسابداری", clientRoleLabel: "کارفرما / دستگاه نظارت", supportsTechAutoName: false, showProformaOption: false },
  { key: "OFFICIAL_LETTER", labelFa: "نامه رسمی دبیرخانه", defaultSellerTitle: "با تقدیم احترام — مدیرعامل", defaultClientTitle: "گیرنده / رونوشت", defaultThirdTitle: "دبیرخانه", primaryRoleLabel: "امضاکننده نامه / مدیرعامل", thirdRoleLabel: "دبیرخانه", clientRoleLabel: "گیرنده / رونوشت", supportsTechAutoName: false, showProformaOption: false },
  { key: "PAYROLL_SLIP", labelFa: "فیش حقوقی پرسنل", defaultSellerTitle: "تأیید امور مالی / اداری", defaultClientTitle: "امضای دریافت‌کننده حقوق", defaultThirdTitle: "مدیرعامل", primaryRoleLabel: "امور مالی / اداری", thirdRoleLabel: "تأیید ثانویه", clientRoleLabel: "دریافت‌کننده حقوق", supportsTechAutoName: false, showProformaOption: false },
  { key: "PAYROLL_SUMMARY", labelFa: "لیست ماهانه حقوق", defaultSellerTitle: "تأیید نهایی: مدیرعامل", defaultClientTitle: "تنظیم و رسیدگی: امور مالی و اداری", defaultThirdTitle: "بازبینی مدیریت", primaryRoleLabel: "تأیید نهایی (مدیرعامل)", thirdRoleLabel: "بازبینی مدیریت", clientRoleLabel: "تنظیم و رسیدگی (مالی)", supportsTechAutoName: false, showProformaOption: false },
  { key: "MEETING_MINUTES", labelFa: "صورتجلسه رسمی", defaultSellerTitle: "تأیید و ابلاغ: مدیرعامل", defaultClientTitle: "دبیر جلسه / نماینده حاضرین", defaultThirdTitle: "مدیر پروژه", primaryRoleLabel: "تأیید و ابلاغ (مدیرعامل)", thirdRoleLabel: "مدیر پروژه", clientRoleLabel: "دبیر جلسه / حاضرین", supportsTechAutoName: false, showProformaOption: false }
];

export const SEAL_ELEMENT_KEYS = [
  { key: "SELLER_BOX", labelFa: "ستون اول (صادرکننده / بازرس)", supportsCustomText: true, baseHalfW: 0.21, baseHalfH: 0.28 },
  { key: "CLIENT_BOX", labelFa: "ستون مقابل (کارفرما / مدرس / گیرنده)", supportsCustomText: true, baseHalfW: 0.21, baseHalfH: 0.28 },
  { key: "THIRD_BOX", labelFa: "ستون میانی (مدیر فنی / امور مالی / ناظر)", supportsCustomText: true, baseHalfW: 0.16, baseHalfH: 0.27 },
  { key: "COMPANY_STAMP", labelFa: "مهر شرکت (مستقل)", supportsCustomText: false, baseHalfW: 0.085, baseHalfH: 0.25 },
  { key: "SELLER_SIG_IMG", labelFa: "ستون مستقل مدیرعامل", supportsCustomText: true, baseHalfW: 0.115, baseHalfH: 0.18 },
  { key: "TECH_SIG_IMG", labelFa: "امضای دوم / کارشناس یا مدیر فنی (اختیاری)", supportsCustomText: false, baseHalfW: 0.115, baseHalfH: 0.18 }
];

function clampSealSpec(spec) {
  return {
    x: Math.min(0.94, Math.max(0.06, Number(spec.x) || 0.5)),
    y: Math.min(0.90, Math.max(0.10, Number(spec.y) || 0.5)),
    scale: Math.min(2.0, Math.max(0.45, Number(spec.scale) || 1.0)),
    sigScale: Math.min(2.0, Math.max(0.45, Number(spec.sigScale) || 1.0)),
    visible: spec.visible !== false,
    showSignature: spec.showSignature !== undefined ? !!spec.showSignature : true,
    customText: String(spec.customText ?? spec.text ?? "").slice(0, 80),
    signerName: String(spec.signerName ?? "").slice(0, 80)
  };
}

export function defaultSealConfigForScope(scopeKey = "INVOICE") {
  const meta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === scopeKey) || DOCUMENT_SEAL_SCOPES[0];
  const mk = (x, y, scale, visible, customText = "", sigScale = 1.0, showSignature = true, signerName = "") => ({
    x,
    y,
    scale,
    sigScale,
    visible,
    showSignature,
    customText,
    signerName
  });
  const map = {
    INVOICE: {
      showSealsOnProforma: true,
      sellerSigSource: "AUTO",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.65, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.19, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.50, 0.50, 1.0, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.66, 0.54, 1.0, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.48, 0.54, 0.90, false)
      }
    },
    SERVICE_CONTRACT: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.68, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.20, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.50, 0.50, 1.0, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.68, 0.55, 1.0, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.49, 0.55, 0.90, false)
      }
    },
    INSPECTION_REPORT: {
      showSealsOnProforma: true,
      sellerSigSource: "EXPERT",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.66, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.20, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.49, 0.50, 0.95, true, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.66, 0.56, 0.95, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.49, 0.56, 0.85, true)
      }
    },
    COURSE_ROSTER: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.68, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.20, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.48, 0.50, 0.95, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.68, 0.56, 0.95, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.48, 0.56, 0.85, false)
      }
    },
    PROGRESS_STATEMENT: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.80, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        THIRD_BOX: mk(0.49, 0.50, 1.0, true, meta.defaultThirdTitle, 1.0, true),
        CLIENT_BOX: mk(0.18, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.79, 0.56, 0.90, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.49, 0.56, 0.85, false)
      }
    },
    OFFICIAL_LETTER: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.24, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.72, 0.50, 1.0, false, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.50, 0.50, 0.95, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.50, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.24, 0.56, 1.0, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.56, 0.56, 0.85, false)
      }
    },
    PAYROLL_SLIP: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.74, 0.50, 0.95, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.22, 0.50, 0.95, true, meta.defaultClientTitle, 1.0, false),
        THIRD_BOX: mk(0.50, 0.50, 0.95, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.92, true),
        SELLER_SIG_IMG: mk(0.74, 0.56, 0.90, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.50, 0.56, 0.85, false)
      }
    },
    PAYROLL_SUMMARY: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.72, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.24, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.49, 0.50, 0.95, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.72, 0.56, 0.95, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.49, 0.56, 0.85, false)
      }
    },
    MEETING_MINUTES: {
      showSealsOnProforma: true,
      sellerSigSource: "DIRECTOR",
      stampAttachment: "SIGNATURES",
      alwaysShowClientSlot: false,
      includeDirectorSig: false,
      unifiedBoxScale: 1.0,
      elements: {
        SELLER_BOX: mk(0.24, 0.50, 1.0, true, meta.defaultSellerTitle, 1.0, true),
        CLIENT_BOX: mk(0.72, 0.50, 1.0, true, meta.defaultClientTitle, 1.0, true),
        THIRD_BOX: mk(0.50, 0.50, 0.95, false, meta.defaultThirdTitle, 1.0, true),
        COMPANY_STAMP: mk(0.84, 0.52, 0.95, true),
        SELLER_SIG_IMG: mk(0.24, 0.56, 0.95, false, "تأیید مدیرعامل", 1.0, true),
        TECH_SIG_IMG: mk(0.55, 0.56, 0.85, false)
      }
    }
  };
  return map[scopeKey] || map.INVOICE;
}

function normalizeStampAttachment(raw) {
  return raw === "CERTIFICATE" ? "CERTIFICATE" : "SIGNATURES";
}

function mergeSingleScopeObj(rawObj, fallback, scopeKey = "INVOICE") {
  if (!rawObj || typeof rawObj !== "object") return { ...fallback };
  const elements = {};
  for (const kMeta of SEAL_ELEMENT_KEYS) {
    const def = fallback.elements[kMeta.key];
    const r = rawObj[kMeta.key];
    elements[kMeta.key] = r && typeof r === "object"
      ? clampSealSpec({
          x: r.x ?? def.x,
          y: r.y ?? def.y,
          scale: r.scale ?? def.scale,
          sigScale: r.sigScale ?? def.sigScale ?? 1.0,
          visible: r.visible !== undefined ? !!r.visible : def.visible,
          showSignature: r.showSignature !== undefined ? !!r.showSignature : (def.showSignature !== false),
          text: r.text !== undefined ? r.text : (r.customText !== undefined ? r.customText : def.customText),
          signerName: r.signerName !== undefined ? r.signerName : (def.signerName ?? "")
        })
      : { ...def };
  }
  // Legacy migration: preserve SELLER_SIG_IMG.visible=false on non-inspection docs as SELLER_BOX.showSignature
  const rawSeller = rawObj.SELLER_BOX;
  const rawSellerSig = rawObj.SELLER_SIG_IMG;
  if (
    scopeKey !== "INSPECTION_REPORT" &&
    rawSeller && typeof rawSeller === "object" && rawSeller.showSignature === undefined &&
    rawSellerSig && typeof rawSellerSig === "object" && rawSellerSig.visible !== undefined
  ) {
    elements.SELLER_BOX = { ...elements.SELLER_BOX, showSignature: !!rawSellerSig.visible };
  }
  const rawBoxScale = Number(rawObj.unifiedBoxScale ?? fallback.unifiedBoxScale ?? 1.0) || 1.0;
  return {
    showSealsOnProforma: rawObj.showSealsOnProforma !== undefined ? !!rawObj.showSealsOnProforma : fallback.showSealsOnProforma,
    sellerSigSource: rawObj.sellerSigSource || fallback.sellerSigSource || "AUTO",
    stampAttachment: normalizeStampAttachment(rawObj.stampAttachment ?? fallback.stampAttachment),
    alwaysShowClientSlot: rawObj.alwaysShowClientSlot !== undefined ? !!rawObj.alwaysShowClientSlot : !!fallback.alwaysShowClientSlot,
    includeDirectorSig: rawObj.includeDirectorSig !== undefined ? !!rawObj.includeDirectorSig : !!fallback.includeDirectorSig,
    unifiedBoxScale: Math.min(1.65, Math.max(0.70, rawBoxScale)),
    elements
  };
}

export function resolveAutoSignerNames(scopeKey = "INSPECTION_REPORT", cfg = null, workspace = {}, opts = {}) {
  const scopeMeta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === scopeKey) || DOCUMENT_SEAL_SCOPES[0];
  const sellerSigSource = cfg?.sellerSigSource || "AUTO";
  const dirWs = String(workspace?.directorName || "").trim();
  const techWs = String(workspace?.techDirectorName || "").trim();
  const sellerFb = String(opts.sellerSignerName ?? opts.sellerSignerNameFallback ?? "").trim();
  const thirdFb = String(opts.thirdSignerName ?? opts.thirdSignerNameFallback ?? "").trim();
  const directorFb = String(opts.directorSignerName ?? opts.directorSignerNameFallback ?? "").trim();
  const clientFb = String(opts.clientSignerName ?? opts.clientSignerNameFallback ?? "").trim();

  let sellerAutoName = "";
  if (scopeKey === "INSPECTION_REPORT") {
    sellerAutoName = sellerFb;
  } else if (sellerSigSource === "EXPERT") {
    sellerAutoName = sellerFb || dirWs;
  } else if (sellerSigSource === "TECH_DIRECTOR") {
    sellerAutoName = thirdFb || techWs;
  } else if (scopeKey === "PAYROLL_SLIP") {
    sellerAutoName = sellerFb;
  } else {
    sellerAutoName = sellerFb || dirWs;
  }

  const thirdAutoName = scopeMeta.supportsTechAutoName ? (thirdFb || techWs) : thirdFb;
  const directorAutoName = directorFb || dirWs;
  const clientAutoName = clientFb;
  return { sellerAutoName, thirdAutoName, directorAutoName, clientAutoName };
}

export function resolveUnifiedSlots(scopeKey = "INSPECTION_REPORT", cfg = null, workspace = {}, opts = {}) {
  const scopeMeta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === scopeKey) || DOCUMENT_SEAL_SCOPES[0];
  const safeCfg = cfg || defaultSealConfigForScope(scopeMeta.key);
  const els = safeCfg.elements || {};
  const useDigitalStamp = opts.useDigitalStamp !== undefined ? !!opts.useDigitalStamp : true;
  const isProforma = !!opts.isProforma;
  const sealsAllowed = useDigitalStamp && (!(scopeMeta.showProformaOption && isProforma) || safeCfg.showSealsOnProforma !== false);
  const allowSellerSig = opts.allowSellerSig !== false;
  const isEditorPreview = !!opts.isEditorPreview;

  const inspectorStrokeData = String(opts.expertSigStroke ?? opts.inspectorStrokeData ?? "").trim();
  const clientStrokeData = String(opts.clientSigStroke ?? opts.clientStrokeData ?? "").trim();
  const thirdStrokeData = String(opts.thirdStrokeData ?? "").trim();
  const expertDigitalSigBase64 = String(opts.expertDigitalSigBase64 ?? "").trim();
  const clientDigitalSigBase64 = String(opts.clientDigitalSigBase64 ?? "").trim();

  const sellerBoxSpec = els.SELLER_BOX || { visible: true, showSignature: true, customText: scopeMeta.defaultSellerTitle, signerName: "", sigScale: 1.0 };
  const thirdBoxSpec = els.THIRD_BOX || { visible: false, showSignature: true, customText: scopeMeta.defaultThirdTitle, signerName: "", sigScale: 1.0 };
  const directorSpec = els.SELLER_SIG_IMG || { visible: false, showSignature: true, customText: "تأیید مدیرعامل", signerName: "", scale: 1.0, sigScale: 1.0 };
  const clientBoxSpec = els.CLIENT_BOX || { visible: true, showSignature: true, customText: scopeMeta.defaultClientTitle, signerName: "", sigScale: 1.0 };

  const clampSigS = (v) => Math.min(2.0, Math.max(0.45, Number(v) || 1.0));
  const autoNames = resolveAutoSignerNames(scopeMeta.key, safeCfg, workspace, opts);
  const slots = [];

  // 1. Primary Issuer / Inspector / Seller column
  if (sellerBoxSpec.visible !== false) {
    const showSig = sellerBoxSpec.showSignature !== false;
    const sigAllowed = sealsAllowed && allowSellerSig && showSig;
    let stroke = "";
    let img = "";
    if (sigAllowed) {
      if (scopeMeta.key === "INSPECTION_REPORT") {
        stroke = inspectorStrokeData;
        img = stroke ? "" : expertDigitalSigBase64;
      } else {
        const src = safeCfg.sellerSigSource || "AUTO";
        if (src === "EXPERT") {
          stroke = inspectorStrokeData;
          img = stroke ? "" : expertDigitalSigBase64;
        } else if (src === "TECH_DIRECTOR") {
          img = String(workspace?.techDirectorSignatureBase64 || "").trim();
        } else if (src === "DIRECTOR") {
          img = String(workspace?.directorSignatureBase64 || "").trim();
        } else {
          img = String(workspace?.directorSignatureBase64 || "").trim();
          if (!img) {
            stroke = inspectorStrokeData;
            if (!stroke) img = expertDigitalSigBase64;
          }
        }
      }
    }
    const effectiveName = String(sellerBoxSpec.signerName || "").trim() || autoNames.sellerAutoName;
    slots.push({
      key: scopeMeta.key === "INSPECTION_REPORT" ? "INSPECTOR" : "SELLER",
      title: sellerBoxSpec.customText || opts.sellerTitleOverride || scopeMeta.defaultSellerTitle,
      signerName: effectiveName,
      showSignature: showSig,
      strokeData: stroke,
      imageBase64: img,
      isPreviewPlaceholder: isEditorPreview && showSig && !stroke && !img,
      sigScale: clampSigS(sellerBoxSpec.sigScale)
    });
  }

  // 2. Third / Technical Director / Finance / Audit column
  if (thirdBoxSpec.visible !== false) {
    const showSig = thirdBoxSpec.showSignature !== false;
    const sigAllowed = sealsAllowed && allowSellerSig && showSig;
    const stroke = sigAllowed ? thirdStrokeData : "";
    const img = (sigAllowed && !stroke && scopeMeta.supportsTechAutoName)
      ? String(workspace?.techDirectorSignatureBase64 || "").trim()
      : "";
    const effectiveName = String(thirdBoxSpec.signerName || "").trim() || autoNames.thirdAutoName;
    slots.push({
      key: "TECH_DIRECTOR",
      title: thirdBoxSpec.customText || opts.thirdTitleOverride || scopeMeta.defaultThirdTitle,
      signerName: effectiveName,
      showSignature: showSig,
      strokeData: stroke,
      imageBase64: img,
      isPreviewPlaceholder: isEditorPreview && showSig && !stroke && !img,
      sigScale: clampSigS(thirdBoxSpec.sigScale)
    });
  }

  // 3. Independent Managing Director column
  if (safeCfg.includeDirectorSig) {
    const showSig = directorSpec.showSignature !== false;
    const sigAllowed = sealsAllowed && allowSellerSig && showSig;
    const img = sigAllowed ? String(workspace?.directorSignatureBase64 || "").trim() : "";
    const effectiveName = String(directorSpec.signerName || "").trim() || autoNames.directorAutoName;
    const rawSigScale = Number(directorSpec.sigScale);
    const dirSigScale = Number.isFinite(rawSigScale) && Math.abs(rawSigScale - 1.0) > 0.002
      ? clampSigS(rawSigScale)
      : clampSigS(directorSpec.scale);
    slots.push({
      key: "DIRECTOR",
      title: directorSpec.customText || "تأیید مدیرعامل",
      signerName: effectiveName,
      showSignature: showSig,
      strokeData: "",
      imageBase64: img,
      isPreviewPlaceholder: isEditorPreview && showSig && !img,
      sigScale: dirSigScale
    });
  }

  // 4. Client / Counterparty / Instructor / Recipient column
  if (clientBoxSpec.visible !== false) {
    const showSig = clientBoxSpec.showSignature !== false;
    const sigAllowed = sealsAllowed && showSig;
    const stroke = sigAllowed ? clientStrokeData : "";
    const img = (sigAllowed && !stroke) ? clientDigitalSigBase64 : "";
    const effectiveName = String(clientBoxSpec.signerName || "").trim() || autoNames.clientAutoName;
    slots.push({
      key: "CLIENT",
      title: clientBoxSpec.customText || opts.clientTitleOverride || scopeMeta.defaultClientTitle,
      signerName: effectiveName,
      showSignature: showSig,
      strokeData: stroke,
      imageBase64: img,
      isPreviewPlaceholder: isEditorPreview && showSig && !stroke && !img,
      sigScale: clampSigS(clientBoxSpec.sigScale)
    });
  }

  return slots;
}

export function resolveUnifiedInspectionSlots(cfg, workspace = {}, opts = {}) {
  return resolveUnifiedSlots("INSPECTION_REPORT", cfg, workspace, opts);
}

export function parseSealLayouts(jsonStr) {
  const result = {};
  let parsed = null;
  try {
    if (jsonStr && typeof jsonStr === "string" && jsonStr.trim()) {
      parsed = JSON.parse(jsonStr);
    }
  } catch (_) {
    parsed = null;
  }
  result.INVOICE = mergeSingleScopeObj(parsed, defaultSealConfigForScope("INVOICE"), "INVOICE");
  const docLayouts = parsed?.docLayouts && typeof parsed.docLayouts === "object" ? parsed.docLayouts : {};
  for (const s of DOCUMENT_SEAL_SCOPES) {
    if (s.key === "INVOICE") continue;
    result[s.key] = mergeSingleScopeObj(docLayouts[s.key], defaultSealConfigForScope(s.key), s.key);
  }
  return result;
}

export function resolveSealConfig(workspace, scopeKey = "INVOICE") {
  const all = parseSealLayouts(workspace?.invoiceLayoutJson || "");
  return all[scopeKey] || defaultSealConfigForScope(scopeKey);
}

function scopeCfgToJsonObj(cfg) {
  const out = {
    showSealsOnProforma: cfg.showSealsOnProforma !== false,
    sellerSigSource: cfg.sellerSigSource || "AUTO"
  };
  if (cfg.stampAttachment === "CERTIFICATE") {
    out.stampAttachment = "CERTIFICATE";
  }
  if (cfg.alwaysShowClientSlot) {
    out.alwaysShowClientSlot = true;
  }
  if (cfg.includeDirectorSig) {
    out.includeDirectorSig = true;
  }
  const round3 = (n) => Math.round((Number(n) || 0) * 1000) / 1000;
  const uBoxScale = Math.min(1.65, Math.max(0.70, Number(cfg.unifiedBoxScale) || 1.0));
  if (Math.abs(uBoxScale - 1.0) > 0.002) {
    out.unifiedBoxScale = round3(uBoxScale);
  }
  for (const kMeta of SEAL_ELEMENT_KEYS) {
    const s = clampSealSpec(cfg.elements?.[kMeta.key] || {});
    const obj = {
      x: round3(s.x),
      y: round3(s.y),
      scale: round3(s.scale),
      visible: s.visible,
      showSignature: s.showSignature !== false
    };
    if (s.customText) obj.text = s.customText;
    if (s.signerName) obj.signerName = s.signerName;
    if (Math.abs(s.sigScale - 1.0) > 0.002) obj.sigScale = round3(s.sigScale);
    out[kMeta.key] = obj;
  }
  return out;
}

export function serializeSealLayouts(allLayouts) {
  const invCfg = allLayouts?.INVOICE || defaultSealConfigForScope("INVOICE");
  const root = scopeCfgToJsonObj(invCfg);
  const docLayouts = {};
  for (const s of DOCUMENT_SEAL_SCOPES) {
    if (s.key === "INVOICE") continue;
    const sub = allLayouts?.[s.key];
    if (!sub) continue;
    const subJson = scopeCfgToJsonObj(sub);
    const defJson = scopeCfgToJsonObj(defaultSealConfigForScope(s.key));
    if (JSON.stringify(subJson) !== JSON.stringify(defJson)) {
      docLayouts[s.key] = subJson;
    }
  }
  if (Object.keys(docLayouts).length > 0) {
    root.docLayouts = docLayouts;
  }
  return JSON.stringify(root);
}

export const CERT_TEMPLATE_STYLES = [
  { key: "BLACK_GOLD", labelFa: "کلاسیک مشکی و طلایی" },
  { key: "ROYAL_NAVY", labelFa: "سرمه‌ای و طلایی رسمی" },
  { key: "EMERALD_MODERN", labelFa: "سبز مدرن HSE" },
  { key: "CRIMSON_PARCHMENT", labelFa: "زرشکی کلاسیک" }
];

export function defaultCertLayout() {
  return {
    bismillah: "باسمه تعالی",
    headerTitle: "گواهینامه پایان دوره آموزشی تخصصی",
    subTitle: "مرکز آموزش ایمنی، بهداشت و محیط زیست (HSE)",
    bodyPrefix: "بدینوسیله گواهی می‌شود جناب آقای / سرکار خانم",
    showQr: true,
    showStamp: true,
    showDirectorSig: true,
    showInstructorSig: true,
    showScore: true
  };
}

export function parseCertLayout(jsonStr) {
  const def = defaultCertLayout();
  try {
    if (!jsonStr) return def;
    const parsed = typeof jsonStr === "string" ? JSON.parse(jsonStr) : jsonStr;
    return { ...def, ...(parsed || {}) };
  } catch (_) {
    return def;
  }
}

export function computeFinancialStatements(journals = []) {
  const tb = computeTrialBalance(journals);
  const revenues = tb.filter((r) => r.nature === "REVENUE");
  const expenses = tb.filter((r) => r.nature === "EXPENSE");
  const assets = tb.filter((r) => r.nature === "ASSET");
  const liabilities = tb.filter((r) => r.nature === "LIABILITY");
  const equities = tb.filter((r) => r.nature === "EQUITY");
  const totalRevenue = revenues.reduce((s, r) => s + r.netBalance, 0);
  const totalExpense = expenses.reduce((s, r) => s + r.netBalance, 0);
  const netProfit = totalRevenue - totalExpense;
  const totalAssets = assets.reduce((s, r) => s + r.netBalance, 0);
  const totalLiabilities = liabilities.reduce((s, r) => s + r.netBalance, 0);
  const baseEquity = equities.reduce((s, r) => s + r.netBalance, 0);
  return {
    revenues,
    expenses,
    totalRevenue,
    totalExpense,
    netProfit,
    assets,
    liabilities,
    equities,
    totalAssets,
    totalLiabilities,
    totalEquity: baseEquity + netProfit
  };
}

// ==================== PURE-JS SCANNABLE QR CODE SVG GENERATOR (Byte Mode, ECC L, v1-v5) ====================

const QR_VERSIONS = [
  null,
  { size: 21, totalCodewords: 26, dataCodewords: 19, eccLen: 7, align: [] },
  { size: 25, totalCodewords: 44, dataCodewords: 34, eccLen: 10, align: [6, 18] },
  { size: 29, totalCodewords: 70, dataCodewords: 55, eccLen: 15, align: [6, 22] },
  { size: 33, totalCodewords: 100, dataCodewords: 80, eccLen: 20, align: [6, 26] },
  { size: 37, totalCodewords: 134, dataCodewords: 108, eccLen: 26, align: [6, 30] },
  { size: 41, totalCodewords: 172, dataCodewords: 136, eccLen: 36, align: [6, 34] } // single-block L v6 fits up to 134 UTF-8 bytes
];

const QR_EXP = new Uint8Array(512);
const QR_LOG = new Uint8Array(256);
(() => {
  let x = 1;
  for (let i = 0; i < 255; i++) {
    QR_EXP[i] = x;
    QR_EXP[i + 255] = x;
    QR_LOG[x] = i;
    x <<= 1;
    if (x & 0x100) x ^= 0x11d;
  }
})();

function qrGfMul(a, b) {
  if (a === 0 || b === 0) return 0;
  return QR_EXP[QR_LOG[a] + QR_LOG[b]];
}

function qrRsGenPoly(deg) {
  let poly = [1];
  for (let i = 0; i < deg; i++) {
    const next = new Array(poly.length + 1).fill(0);
    const root = QR_EXP[i];
    for (let j = 0; j < poly.length; j++) {
      next[j] ^= poly[j];
      next[j + 1] ^= qrGfMul(poly[j], root);
    }
    poly = next;
  }
  return poly;
}

function qrRsEcc(data, eccLen) {
  const gen = qrRsGenPoly(eccLen);
  const res = new Uint8Array(data.length + eccLen);
  res.set(data, 0);
  for (let i = 0; i < data.length; i++) {
    const factor = res[i];
    if (factor !== 0) {
      for (let j = 0; j < gen.length; j++) {
        res[i + j] ^= qrGfMul(gen[j], factor);
      }
    }
  }
  return Array.from(res.slice(data.length));
}

function qrUtf8Bytes(str) {
  if (typeof TextEncoder !== "undefined") {
    return Array.from(new TextEncoder().encode(String(str || "")));
  }
  const s = unescape(encodeURIComponent(String(str || "")));
  return Array.from(s, (ch) => ch.charCodeAt(0));
}

export function generateQrSvg(text, pxSize = 96) {
  const rawBytes = qrUtf8Bytes(text || "-").slice(0, 134);
  let verIdx = 1;
  while (verIdx < QR_VERSIONS.length && QR_VERSIONS[verIdx].dataCodewords - 2 < rawBytes.length) {
    verIdx++;
  }
  if (verIdx >= QR_VERSIONS.length) verIdx = QR_VERSIONS.length - 1;
  const spec = QR_VERSIONS[verIdx];
  const maxBytes = spec.dataCodewords - 2;
  const payload = rawBytes.slice(0, maxBytes);

  const bits = [];
  const pushBits = (val, count) => {
    for (let i = count - 1; i >= 0; i--) bits.push((val >> i) & 1);
  };
  pushBits(0b0100, 4); // Byte mode
  pushBits(payload.length, 8);
  for (const b of payload) pushBits(b, 8);
  const capBits = spec.dataCodewords * 8;
  pushBits(0, Math.min(4, capBits - bits.length));
  while (bits.length % 8 !== 0) bits.push(0);
  const padBytes = [0xec, 0x11];
  let pi = 0;
  while (bits.length < capBits) {
    pushBits(padBytes[pi % 2], 8);
    pi++;
  }

  const dataWords = [];
  for (let i = 0; i < bits.length; i += 8) {
    let w = 0;
    for (let b = 0; b < 8; b++) w = (w << 1) | bits[i + b];
    dataWords.push(w);
  }
  const eccWords = qrRsEcc(dataWords, spec.eccLen);
  const allWords = [...dataWords, ...eccWords];

  const n = spec.size;
  const mat = Array.from({ length: n }, () => Array(n).fill(null));
  const reserved = Array.from({ length: n }, () => Array(n).fill(false));

  const setFixed = (r, c, v) => {
    if (r >= 0 && r < n && c >= 0 && c < n) {
      mat[r][c] = v ? 1 : 0;
      reserved[r][c] = true;
    }
  };
  const placeFinder = (r0, c0) => {
    for (let dr = -1; dr <= 7; dr++) {
      for (let dc = -1; dc <= 7; dc++) {
        const r = r0 + dr;
        const c = c0 + dc;
        if (r < 0 || r >= n || c < 0 || c >= n) continue;
        const inOuter = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
        const onRing = dr === 0 || dr === 6 || dc === 0 || dc === 6;
        const inCenter = dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4;
        setFixed(r, c, inOuter && (onRing || inCenter));
      }
    }
  };
  placeFinder(0, 0);
  placeFinder(0, n - 7);
  placeFinder(n - 7, 0);

  // Timing patterns
  for (let i = 8; i < n - 8; i++) {
    setFixed(6, i, i % 2 === 0);
    setFixed(i, 6, i % 2 === 0);
  }
  // Dark module & alignment pattern
  setFixed(n - 8, 8, true);
  if (spec.align.length >= 2) {
    const ar = spec.align[1];
    const ac = spec.align[1];
    for (let dr = -2; dr <= 2; dr++) {
      for (let dc = -2; dc <= 2; dc++) {
        const onBox = Math.abs(dr) === 2 || Math.abs(dc) === 2 || (dr === 0 && dc === 0);
        setFixed(ar + dr, ac + dc, onBox);
      }
    }
  }
  // Reserve format info cells
  for (let i = 0; i < 9; i++) {
    if (i !== 6) {
      reserved[8][i] = true;
      reserved[i][8] = true;
    }
  }
  for (let i = 0; i < 8; i++) {
    reserved[8][n - 1 - i] = true;
    reserved[n - 1 - i][8] = true;
  }

  // Place data+ecc bits using mask 0 ((r + c) % 2 === 0)
  const bitStream = [];
  for (const w of allWords) {
    for (let b = 7; b >= 0; b--) bitStream.push((w >> b) & 1);
  }
  let bi = 0;
  let dirUp = true;
  for (let col = n - 1; col > 0; col -= 2) {
    if (col === 6) col--;
    for (let rowStep = 0; rowStep < n; rowStep++) {
      const r = dirUp ? n - 1 - rowStep : rowStep;
      for (const dc of [0, -1]) {
        const c = col + dc;
        if (!reserved[r][c]) {
          const bit = bi < bitStream.length ? bitStream[bi++] : 0;
          mat[r][c] = bit ^ ((r + c) % 2 === 0 ? 1 : 0);
        }
      }
    }
    dirUp = !dirUp;
  }

  // Format bits for ECC Level L (01) + Mask 0 (000) -> 15-bit BCH(15,5) masked with 101010000010010 = 0x77c4
  const fmtBits = 0x77c4;
  const fCoords1 = [
    [8, 0], [8, 1], [8, 2], [8, 3], [8, 4], [8, 5], [8, 7], [8, 8],
    [7, 8], [5, 8], [4, 8], [3, 8], [2, 8], [1, 8], [0, 8]
  ];
  const fCoords2 = [
    [n - 1, 8], [n - 2, 8], [n - 3, 8], [n - 4, 8], [n - 5, 8], [n - 6, 8], [n - 7, 8],
    [8, n - 8], [8, n - 7], [8, n - 6], [8, n - 5], [8, n - 4], [8, n - 3], [8, n - 2], [8, n - 1]
  ];
  for (let i = 0; i < 15; i++) {
    const bit = (fmtBits >> (14 - i)) & 1;
    mat[fCoords1[i][0]][fCoords1[i][1]] = bit;
    mat[fCoords2[i][0]][fCoords2[i][1]] = bit;
  }

  const quiet = 2;
  const total = n + quiet * 2;
  let paths = "";
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n; c++) {
      if (mat[r][c] === 1) {
        paths += `M${c + quiet},${r + quiet}h1v1h-1z`;
      }
    }
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${pxSize}" height="${pxSize}" viewBox="0 0 ${total} ${total}" shape-rendering="crispEdges"><rect width="${total}" height="${total}" fill="#fff"/><path d="${paths}" fill="#0b1733"/></svg>`;
}

// ==================== INVOICING, SPLITTING, CSV & LEAVE HELPERS ====================

export function computeInvoiceTotals(items = [], discount = 0, vatPercent = 10, defaultVatApplicable = true) {
  let subTotal = 0;
  let taxableGross = 0;
  for (const it of items || []) {
    const rowTot = Math.max(0, Number(it.qty) || 0) * Math.max(0, Number(it.unitPrice) || 0);
    subTotal += rowTot;
    const lineVat = it.vatApplicable !== undefined ? Boolean(it.vatApplicable) : Boolean(defaultVatApplicable);
    if (lineVat) taxableGross += rowTot;
  }
  const effDisc = Math.max(0, Math.min(subTotal, Number(discount) || 0));
  const netAmount = Math.max(0, subTotal - effDisc);
  const factor = subTotal > 0 ? netAmount / subTotal : 0;
  const taxableNet = Math.round(taxableGross * factor);
  const exemptNet = Math.max(0, netAmount - taxableNet);
  const vp = Math.max(0, Number(vatPercent) || 0);
  const vatAmount = vp > 0 && taxableNet > 0 ? Math.round((taxableNet * vp) / 100) : 0;
  return {
    subTotal,
    discount: effDisc,
    netAmount,
    taxableNet,
    exemptNet,
    vatAmount,
    grandTotal: netAmount + vatAmount
  };
}

export function distributeAmountExact(weights = [], total = 0) {
  const cleanWeights = weights.map((w) => Math.max(0, Number(w) || 0));
  const sumW = cleanWeights.reduce((a, b) => a + b, 0);
  const t = Math.round(Number(total) || 0);
  if (!cleanWeights.length || sumW <= 0 || t <= 0) {
    return cleanWeights.map(() => 0);
  }
  const exact = cleanWeights.map((w) => (w / sumW) * t);
  const floors = exact.map((x) => Math.floor(x));
  let rem = t - floors.reduce((a, b) => a + b, 0);
  const order = exact
    .map((x, idx) => ({ idx, frac: x - floors[idx] }))
    .sort((a, b) => b.frac - a.frac);
  for (let i = 0; i < rem; i++) {
    floors[order[i % order.length].idx] += 1;
  }
  return floors;
}

export function syncAttendeesWithInvoices(attendees = [], courseInvoices = []) {
  const paidByAttendee = new Map();
  for (const inv of courseInvoices || []) {
    const ids = Array.isArray(inv.attendeeIds) ? inv.attendeeIds : [];
    const total = Math.max(0, Number(inv.netAmount || 0) + Number(inv.vatAmount || 0));
    const paid = Math.max(0, Number(inv.paidAmount || 0));
    const isSettled = total > 0 && paid >= total;
    for (const aid of ids) {
      if (isSettled) paidByAttendee.set(aid, true);
      else if (!paidByAttendee.has(aid)) paidByAttendee.set(aid, false);
    }
  }
  return (attendees || []).map((a) => {
    const aid = a.attendeeId || a.id;
    if (!aid || !paidByAttendee.has(aid)) return a;
    return { ...a, feePaid: Boolean(paidByAttendee.get(aid)) };
  });
}

export function parseRosterCsv(text = "") {
  const cleaned = String(text || "").replace(/^\uFEFF/, "").replace(/\r\n/g, "\n").replace(/\r/g, "\n");
  const lines = cleaned.split("\n").map((l) => l.trim()).filter(Boolean);
  if (!lines.length) return [];
  const splitLine = (line) => {
    const sep = line.includes(";") && !line.includes(",") ? ";" : line.includes("\t") ? "\t" : ",";
    return line.split(sep).map((c) => c.trim().replace(/^"|"$/g, ""));
  };
  const firstCols = splitLine(lines[0]);
  const hasHeader = /نام|name|national|کد/i.test(firstCols[0] || "");
  const start = hasHeader ? 1 : 0;
  const rows = [];
  for (let i = start; i < lines.length; i++) {
    const cols = splitLine(lines[i]);
    const fullName = (cols[0] || "").trim();
    if (!fullName) continue;
    rows.push({
      id: newDocId("att"),
      fullName,
      nationalId: toLatinDigits(cols[1] || "").trim(),
      phone: toLatinDigits(cols[2] || "").trim(),
      company: (cols[3] || "").trim(),
      feePaid: ["1", "true", "yes", "بله", "پرداخت", "تسویه"].includes(String(cols[4] || "").trim().toLowerCase()),
      absentSessions: Math.max(0, parseInt(toLatinDigits(cols[5] || "0"), 10) || 0),
      theoryScore: Number(toLatinDigits(cols[6] || "0")) || 0,
      practicalScore: Number(toLatinDigits(cols[7] || "0")) || 0
    });
  }
  return rows;
}

export function buildCsvContent(headers = [], rows = []) {
  const esc = (v) => {
    const s = String(v == null ? "" : v);
    return /[",\n\r;]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
  };
  const lines = [headers.map(esc).join(",")];
  for (const r of rows) {
    lines.push((Array.isArray(r) ? r : []).map(esc).join(","));
  }
  return "\uFEFF" + lines.join("\r\n");
}

export function exportTableToCsv(headers = [], rows = [], filename = "export.csv") {
  const csv = buildCsvContent(headers, rows);
  if (typeof document === "undefined" || typeof Blob === "undefined") return csv;
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  setTimeout(() => {
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  }, 100);
  return csv;
}

export function remainingAnnualLeaveDays(staffMember, leaveRequests = [], shamsiYear = currentShamsiYear()) {
  const quota = Math.max(0, Number(staffMember?.annualLeaveDays ?? 26));
  const yPrefix = `${shamsiYear}/`;
  const used = (leaveRequests || [])
    .filter((l) => {
      const sameStaff =
        (staffMember?.id && l.staffId === staffMember.id) ||
        (staffMember?.uid && l.staffUid === staffMember.uid);
      const isAnnual = l.requestType
        ? l.requestType === "ANNUAL_LEAVE"
        : (l.leaveType || "استحقاقی") === "استحقاقی";
      const approved = l.status === "APPROVED";
      const startD = String(l.startDateShamsi || l.fromDate || "");
      const endD = String(l.endDateShamsi || l.toDate || "");
      const inYear = !shamsiYear || startD.startsWith(yPrefix) || endD.startsWith(yPrefix);
      return sameStaff && isAnnual && approved && inYear;
    })
    .reduce((sum, l) => sum + Math.max(0, Number(l.durationDays ?? l.days) || 0), 0);
  return { quota, used, remaining: Math.max(0, quota - used) };
}

export const DEFAULT_SITE_STANDARDS = [
  "NFPA 10 / 13 / 70E / 72",
  "IEC 60364 & IEC 60079 (Ex)",
  "IEEE 80 / 1100",
  "ASME Sec I & VIII / API 510",
  "INSO 6303-20 / 13836-1 (EN 81 / EN 115)",
  "EN 12811 / EN 795 (Scafftag)",
  "OSHA 1926 / مبحث ۳ و ۱۳ مقررات ملی"
].join("\n");

export const DEFAULT_SITE_PILLARS = [
  {
    title: "تجهیزات اندازه‌گیری کالیبره",
    desc: "انجام تست‌های ارت، ترموگرافی، ضخامت‌سنجی التراسونیک و ارتعاش با مستندات کالیبراسیون معتبر."
  },
  {
    title: "مدیریت ریشه عدم انطباق (NC)",
    desc: "ارائه گزارش مغایرت‌های فنی همراه با مستندسازی تصویری، اولویت‌بندی ریسک و پیگیری تا رفع کامل نقص."
  },
  {
    title: "آموزش و آزمون آنلاین کد ملی",
    desc: "برگزاری دوره‌های HSE کارگاهی و سنجش آنلاین فراگیران با ثبت خودکار نمره و صدور گواهینامه دیجیتال."
  },
  {
    title: "آمادگی مناقصات و سامانه ستاد",
    desc: "اجرای قراردادهای پیمانکاری HSE، صورت‌وضعیت فهرست‌بها و تامین تجهیزات ایمنی مطابق ضوابط کارفرمایان."
  }
];

export const DEFAULT_SITE_PROCESS = [
  {
    step: "۱",
    title: "ثبت نیاز و مشاوره فنی",
    desc: "تعیین دقیق کاربری سایت، نوع تجهیزات، استاندارد مرجع و زمان اعزام تیم مهندسی."
  },
  {
    step: "۲",
    title: "بازرسی میدانی و آزمون کالیبره",
    desc: "اجرای چک‌لیست استاندارد و اندازه‌گیری دقیق مقادیر با دستگاه‌های دارای گواهی کالیبراسیون."
  },
  {
    step: "۳",
    title: "گزارش فنی و رفع عدم انطباق",
    desc: "تحویل گزارش کامل مهندسی به همراه فهرست موارد اصلاحی (NC) و پشتیبانی تا رفع نهایی."
  },
  {
    step: "۴",
    title: "صدور گواهینامه QR آنلاین",
    desc: "ثبت مدرک در پرتال شرکت و امکان استعلام آنی اصالت توسط کارفرما و بازرسان قانونی."
  }
];

export const DEFAULT_SITE_SERVICES = [
  {
    id: "svc_earthing",
    icon: "⚡",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "تست و بازرسی سیستم ارتینگ، هم‌بندی و صاعقه‌گیر",
    bullets: [
      "سنجش مقاومت چاه ارت و هم‌بندی در ۱۳ کاربری تخصصی (بیمارستانی IT، پتروشیمی و Ex، اسکله و پایانه نفتی، دیتاسنتر، نیروگاه، کارخانه و جایگاه سوخت)",
      "تست عملکرد کلید محافظ جان (RCD)، امپدانس حلقه خطا و تفاوت N-PE",
      "بازرسی صاعقه‌گیر و هم‌بندی الکترواستاتیک بازوهای بارگیری و مخازن"
    ],
    standards: "IEC 60364 • IEEE 80 • ISGOTT • مبحث ۱۳",
    inquiryLabel: "بازرسی سیستم ارتینگ، هم‌بندی و صاعقه‌گیر"
  },
  {
    id: "svc_fire",
    icon: "🔥",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "بازرسی سیستم‌های اعلام و اطفاء حریق و ایمنی ساختمان",
    bullets: [
      "تست دتکتورهای دود، حرارت و شعله، آژیر و باتری بک‌آپ پنل اعلام حریق",
      "ارزیابی پمپ‌خانه آتش‌نشانی، اسپرینکلر، جعبه F-Box و تست هیدرواستاتیک کپسول‌ها",
      "ممیزی سیستم اطفاء گازی (FM200 / CO2)، فوم تانک‌فارم و مسیرهای خروج اضطراری"
    ],
    standards: "NFPA 10 / 13 / 20 / 72 • مبحث ۳",
    inquiryLabel: "بازرسی سیستم‌های اعلام و اطفاء حریق"
  },
  {
    id: "svc_lifting",
    icon: "🏗️",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "بازرسی فنی جرثقیل، لیفتراک، تاورکرین و ادوات باربرداری",
    bullets: [
      "تست بار استاتیک و دینامیک ۱۲۵٪، اندازه‌گیری خیز تیر و بررسی لیمیت‌سوئیچ‌ها",
      "بازرسی جرثقیل سقفی، دروازه‌ای، بازویی، موبایل، تاورکرین و تله‌هندلر",
      "تست لیفتراک، ریچتراک و کنترل سلامت اسلینگ، سیم‌بکسل، زنجیر و شگل‌ها"
    ],
    standards: "ASME B30 • CMAA 70 • EN 13000 • ISIRI 11103",
    inquiryLabel: "بازرسی فنی جرثقیل، لیفتراک و ادوات باربرداری"
  },
  {
    id: "svc_elevator",
    icon: "🛗",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "بازرسی ایمنی آسانسور، بالابر کارگاهی و پله‌برقی",
    bullets: [
      "آزمون عملکرد پاراشوت، گاورنر، UCM، تعلیق سیم‌بکسل و قفل‌های ایمنی درب طبقات",
      "بازرسی آسانسور کششی، MRL، هیدرولیک، باربر، کارگاهی، غذابر و پله‌برقی",
      "کنترل هم‌ترازی توقف، شانه و دامنه پله‌برقی، حفاظت اضافه بار و نجات اضطراری"
    ],
    standards: "INSO 6303-20 / 6303-2 / 6303-3 • INSO 13836-1 / 22517 • مبحث ۱۵",
    inquiryLabel: "بازرسی ایمنی آسانسور و پله‌برقی"
  },
  {
    id: "svc_pressure",
    icon: "🛢️",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "بازرسی ظروف تحت فشار، دیگ بخار، اتوکلاو و مخازن",
    bullets: [
      "ضخامت‌سنجی التراسونیک (UT / NDT) مخازن هوای فشرده، LPG، کرایوژنیک و مخازن ذخیره",
      "تست کالیبراسیون شیر اطمینان (PSV)، کنترلر سطح آب و اینترلاک ایمنی دیگ بخار",
      "ارزیابی اتوکلاوهای بیمارستانی/صنعتی و مبدل‌های حرارتی پوسته و لوله"
    ],
    standards: "ASME Sec I & VIII • API 510 / 653 • ISIRI 7911",
    inquiryLabel: "بازرسی مخازن تحت فشار، دیگ بخار و اتوکلاو"
  },
  {
    id: "svc_boiler",
    icon: "⚙️",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "بازرسی ایمنی موتورخانه، چیلر، برج خنک‌کن و قطار گاز",
    bullets: [
      "کنترل ایمنی مشعل، پرشرسوئیچ مین/ماکس گاز، دتکتور نشت و فتوسل شعله",
      "ممیزی دیگ‌های بخار و آبگرم، Flow Switch، ترموستات حدی و منبع انبساط",
      "ارزیابی پمپ‌خانه، حفاظ کوپلینگ‌ها، کدبندی کلکتور و عایق‌کاری ایمن"
    ],
    standards: "NFPA 85 • ASHRAE 15 • مبحث ۱۴ و ۱۷",
    inquiryLabel: "بازرسی ایمنی موتورخانه و تأسیسات حرارتی"
  },
  {
    id: "svc_elec_ex",
    icon: "🔌",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "ایمنی برق صنعتی، ترموگرافی و تجهیزات ضدانفجار Ex",
    bullets: [
      "ترموگرافی مادون قرمز تابلوهای توزیع LV، سلول‌های فشار متوسط MV، MCC و VFD",
      "بازرسی تأسیسات ضدانفجار Ex d / Ex e در پالایشگاه و پتروشیمی و دستورالعمل LOTO",
      "بررسی دیزل‌ژنراتور، ATS، اتاق باتری UPS و نیروگاه‌های خورشیدی DC"
    ],
    standards: "IEC 60079 • IEC 61439 • NFPA 70E",
    inquiryLabel: "ایمنی برق صنعتی، ترموگرافی و مناطق ضدانفجار Ex"
  },
  {
    id: "svc_height",
    icon: "🪜",
    badge: "بازرسی فنی",
    category: "INSPECTION",
    title: "ایمنی کار در ارتفاع، داربست Scafftag، لایف‌لاین و راپل",
    bullets: [
      "بازرسی مهندسی داربست فلزی، مهاربندی سازه و صدور تگ ایمنی Scafftag",
      "آزمون خطوط حیات (لایف‌لاین افقی/عمودی)، نقاط انکر ۲۲ کیلونیوتن و هارنس",
      "ممیزی کلایمر برقی، بالابر نفربر متحرک (MEWP) و تجهیزات کار با طناب"
    ],
    standards: "EN 12811 • EN 795 • OSHA 1926.451 • ISO 22846",
    inquiryLabel: "ایمنی کار در ارتفاع، داربست و لایف‌لاین"
  },
  {
    id: "svc_training_contract",
    icon: "🎓",
    badge: "آموزش و پیمانکاری",
    category: "TRAINING CONTRACTING",
    title: "آموزش تخصصی HSE، آزمون آنلاین و پیمانکاری ایمنی (ستاد)",
    bullets: [
      "برگزاری دوره‌های عمومی و تخصصی HSE، برق، کار در ارتفاع، اطفاء حریق و LOTO",
      "آزمون آنلاین زمان‌بندی‌شده با کد ملی و صدور گواهینامه QR قابل استعلام عمومی",
      "اجرای پیمان‌های تأمین نیروی HSE، نصب ارت/اعلام و اطفاء حریق و پروژه‌های سامانه ستاد"
    ],
    standards: "گواهی معتبر QR • قراردادهای فهرست‌بها و ستاد",
    inquiryLabel: "دوره‌های آموزشی HSE و پیمانکاری تخصصی"
  }
];

export const DEFAULT_SITE_FAQS = [
  {
    id: "faq_1",
    question: "چگونه می‌توانیم اصالت گواهینامه آموزشی یا گواهی ارزیابی ایمنی را تأیید کنیم؟",
    answer:
      "بارکد QR چاپ‌شده روی برگه گواهینامه را اسکن کنید یا شماره سریال مدرک را در کادر «استعلام آنی اصالت گواهینامه» در بالای همین صفحه وارد نمایید تا مشخصات، تاریخ اعتبار و وضعیت ابطال یا صحت به‌صورت لحظه‌ای و بدون نیاز به ورود نمایش داده شود."
  },
  {
    id: "faq_2",
    question: "تست ارتینگ، صاعقه‌گیر و ایمنی برق شامل چه بخش‌هایی است؟",
    answer:
      "تیم بازرسی برق شرکت متناسب با کاربری محیط (بیمارستانی IT، مناطق ضدانفجار پتروشیمی، اسکله نفتی، صنعتی، نیروگاهی، دیتاسنتر و ساختمانی) مقاومت چاه ارت، تداوم هم‌بندی اصلی و اضافی، عملکرد کلیدهای RCD، امپدانس حلقه خطا و ترموگرافی تابلوها را اندازه‌گیری و گزارش می‌کند."
  },
  {
    id: "faq_3",
    question: "مدارک مورد نیاز برای تست جرثقیل، لیفتراک و ظروف تحت فشار چیست؟",
    answer:
      "در بازدید میدانی اطلاعات پلاک تجهیز، ظرفیت نامی (SWL یا فشار کاری)، سوابق تعمیرات و بار استاندارد جهت آزمون ۱۲۵٪ یا تست ضخامت‌سنجی التراسونیک بررسی می‌شود و تگ/گزارش سلامت تجهیز با تاریخ سررسید دوره‌ای صادر می‌گردد."
  },
  {
    id: "faq_4",
    question: "آیا شرکت پرهام ایمن پرداز جنوب در مناقصات سامانه ستاد ایران و پیمان‌های HSE شرکت می‌کند؟",
    answer:
      "بله؛ شرکت دارای ساختار کامل پیمانکاری پروژه‌های HSE، صورت‌وضعیت فهرست‌بها، ضمانت‌نامه‌ها و دفترچه گزارش روزانه سایت است و آماده عقد قرارداد با شرکت‌های دولتی، نفتی و خصوصی است."
  }
];

export function normalizeWhatsappNumber(raw) {
  const digits = toLatinDigits(String(raw || "")).replace(/[^0-9]/g, "");
  if (!digits) return "";
  let n = digits;
  if (n.startsWith("00") && n.length > 10) n = n.slice(2);
  if (n.startsWith("0") && n.length === 11) n = "98" + n.slice(1);
  else if (n.startsWith("9") && n.length === 10) n = "98" + n;
  return n.length >= 10 && n.length <= 15 ? n : "";
}

export const DEFAULT_SITE_VISIBILITY = {
  showErpLogin: true,
  showVerifyBox: true,
  showExamBox: true,
  showStandards: true,
  showAbout: true,
  showServices: true,
  showProjects: true,
  showGallery: true,
  showClients: true,
  showProcess: true,
  showFaq: true,
  showContact: true
};

export function defaultPublicSiteData(workspace = {}) {
  const companyName = String(workspace?.name || "شرکت پرهام ایمن پرداز جنوب").trim().slice(0, 200);
  const wsPhone = String(workspace?.phone || "").trim().slice(0, 80);
  const wsEmail = String(workspace?.email || "info@pipj.ir").trim().slice(0, 160);
  const wsAddr = String(workspace?.addr || "خوزستان، اهواز — خدمات بازرسی و پیمانکاری در سراسر کشور").trim().slice(0, 500);
  const wsWeb = String(workspace?.web || DEFAULT_PORTAL_BASE_URL).trim().slice(0, 200);
  const wsPost = String(workspace?.post || "").trim().slice(0, 40);
  const wsRegParts = [
    workspace?.reg ? `شماره ثبت ${workspace.reg}` : "شماره ثبت ۳۰۰۶",
    workspace?.lic ? `گواهینامه صلاحیت ${workspace.lic}` : ""
  ].filter(Boolean);
  return {
    siteId: "main",
    companyName,
    brandSubtitle: "شماره ثبت ۳۰۰۶ • بازرسی فنی، آموزش HSE و پیمانکاری تخصصی",
    erpLoginLabel: "ورود همکاران (ERP)",
    heroKicker: "شماره ثبت ۳۰۰۶ • مرجع تخصصی HSE، بازرسی فنی و ایمنی صنعتی ایران",
    heroTitle: "بازرسی فنی تجهیزات صنعتی، مهندسی ایمنی برق و ارتینگ، آموزش HSE و پیمانکاری تخصصی",
    tagline:
      "همراه مطمئن صنایع نفت، گاز، پتروشیمی، نیروگاه‌ها، فولاد و مراکز درمانی کشور در بازرسی فنی، ایمنی صنعتی، آموزش تخصصی HSE و پیمانکاری ستاد.",
    heroPrimaryCta: "درخواست مشاوره و بازرسی فنی",
    heroSecondaryCta: "مشاهده فهرست خدمات تخصصی",
    heroBannerBase64: "",
    heroBannerCaption: "بازرسی فنی با دستگاه‌های کالیبره و گزارش‌دهی دیجیتال یکپارچه",
    heroBannerBadge: "ISIRI • NFPA • IEC • ASME • EN",
    verifyTitle: "استعلام آنی اصالت گواهینامه",
    verifyBadge: "بدون نیاز به ورود",
    verifyDesc: "شماره سریال روی گواهینامه آموزشی یا گواهی ارزیابی ایمنی را وارد کنید یا بارکد QR مدرک را اسکن نمایید:",
    examBoxTitle: "ورود فراگیران به آزمون آنلاین HSE",
    examBoxBadge: "کد آزمون دوره",
    examBoxDesc: "اگر کد جلسه آزمون آنلاین را از مدرس دریافت کرده‌اید، برای شروع آزمون زمان‌بندی‌شده وارد شوید:",
    aboutKicker: "درباره شرکت پرهام ایمن پرداز جنوب",
    aboutTitle: "تلفیق مهندسی میدانی HSE، بازرسی دقیق تجهیزات و فناوری هوشمند استعلام",
    aboutText:
      "شرکت پرهام ایمن پرداز جنوب (شماره ثبت ۳۰۰۶) با تکیه بر کارشناسان مجرب ایمنی صنعتی، برق، مکانیک و بهداشت حرفه‌ای، خدمات جامع ممیزی، بازرسی فنی و آزمون دوره‌ای تجهیزات کارگاهی، آموزش نیروی انسانی و پیمانکاری تخصصی پروژه‌های ایمن‌سازی را مطابق آخرین استانداردهای ملی و بین‌المللی ارائه می‌دهد.",
    aboutPhoto1Base64: "",
    aboutPhoto1Caption: "بازرسی فنی پایپینگ، مخازن و تست‌های غیرمخرب",
    aboutPhoto2Base64: "",
    aboutPhoto2Caption: "آموزش عملی ایمنی کار در ارتفاع و ارزیابی مهارتی",
    standardsText: DEFAULT_SITE_STANDARDS,
    aboutPillars: DEFAULT_SITE_PILLARS.map((p) => ({ ...p })),
    servicesKicker: "حوزه‌های تخصصی فعالیت",
    servicesTitle: "خدمات بازرسی فنی، ایمنی صنعتی، آموزش HSE و پیمانکاری",
    servicesDesc: "پوشش کامل ۹ سرفصل اصلی بازرسی و ایمنی با چک‌لیست‌های تخصصی منطبق بر آخرین ویرایش استانداردهای ملی و بین‌المللی",
    services: DEFAULT_SITE_SERVICES.map((s) => ({ ...s, bullets: [...s.bullets] })),
    projectsKicker: "سوابق اجرایی و پروژه‌ها",
    projectsTitle: "گزیده پروژه‌ها و تجربیات اجرایی (اطلاعات عمومی و غیرمحرمانه)",
    projectsDesc: "نمونه‌ای از زمینه‌های اجرای بازرسی فنی، آموزش پرسنل و پیمانکاری HSE در صنایع مختلف کشور",
    galleryKicker: "مستندات تصویری و مشتریان",
    galleryTitle: "گزارش تصویری فعالیت‌ها، تجهیزات و شرکای صنعتی",
    galleryDesc: "تصاویر میدانی بازرسی‌ها، کارگاه‌های آموزشی، مستندات معرفی و کارفرمایانی که به خدمات ما اعتماد کرده‌اند",
    clientsTitle: "سازمان‌ها، صنایع و کارفرمایان همکار",
    clientsDesc: "ارائه خدمات در طیف گسترده‌ای از صنایع نفت و گاز، پتروشیمی، فولاد، نیروگاه‌ها، مراکز درمانی و مجتمع‌های عمرانی",
    faqKicker: "فرآیند کار و سوالات متداول",
    faqTitle: "نحوه انجام خدمات و پاسخ به پرسش‌های پرتکرار",
    processSteps: DEFAULT_SITE_PROCESS.map((st) => ({ ...st })),
    faqs: DEFAULT_SITE_FAQS.map((f) => ({ ...f })),
    privacyNotice:
      "تعهد محرمانگی اطلاعات کارفرمایان: مطابق استانداردهای حرفه‌ای و قراردادهای عدم افشا (NDA)، در وب‌سایت عمومی تنها عناوین کلی و دستاوردهای فنی منتشر شده و هیچ‌گونه مبلغ قرارداد، گزارش عدم انطباق داخلی یا اطلاعات شخصی پرسنل نمایش داده نمی‌شود.",
    contactKicker: "اطلاعات تماس رسمی",
    contactTitle: "ارتباط با واحد مهندسی، آموزش و بازرگانی",
    contactSubtitle: "برای هماهنگی بازدید کارشناسی، دریافت پیش‌فاکتور رسمی یا دعوت به مناقصه از راه‌های زیر در ارتباط باشید:",
    inquiryTitle: "تنظیم سریع درخواست استعلام قیمت / مشاوره",
    inquirySubtitle: "مشخصات اولیه درخواست را انتخاب کنید تا متن رسمی آن برای ارسال مستقیم از طریق واتساپ، ایمیل یا کپی در نامه‌نگاری آماده شود:",
    footerAbout:
      "ارائه‌دهنده خدمات تخصصی مهندسی ایمنی، بازرسی فنی تجهیزات صنعتی، برگزاری دوره‌های آموزشی HSE، پیمانکاری تخصصی و سامانه شفاف استعلام اصالت گواهینامه‌های QR.",
    footerCopyright: "© تمامی حقوق متعلق به شرکت پرهام ایمن پرداز جنوب است.",
    footerNote: "طراحی شده منطبق بر استانداردهای شفافیت، امنیت داده و دسترسی‌پذیری",
    seoTitle: "شرکت پرهام ایمن پرداز جنوب | بازرسی فنی، ایمنی صنعتی، ارتینگ، آموزش HSE و پیمانکاری تخصصی",
    seoDescription:
      "شرکت پرهام ایمن پرداز جنوب (ثبت ۳۰۰۶)؛ مرجع تخصصی بازرسی فنی تجهیزات صنعتی، آموزش تخصصی HSE، پیمانکاری ستاد و سامانه استعلام آنلاین گواهینامه QR.",
    seoKeywords:
      "بازرسی فنی، ایمنی صنعتی، تست ارتینگ و صاعقه‌گیر، تست جرثقیل و لیفتراک، مخازن تحت فشار، اعلام و اطفاء حریق، آموزش HSE، پیمانکاری ستاد، استعلام گواهینامه QR",
    publicPhone: wsPhone,
    publicMobile: wsPhone,
    publicEmail: wsEmail,
    publicWhatsapp: wsPhone,
    publicWebsite: wsWeb,
    publicTelegram: "",
    publicInstagram: "",
    publicAddress: wsAddr,
    publicPostalCode: wsPost,
    publicRegInfo: wsRegParts.join(" • "),
    workingHours: "شنبه تا چهارشنبه ۸:۰۰ الی ۱۷:۰۰ • پنج‌شنبه ۸:۰۰ الی ۱۳:۰۰",
    statsProjectsCount: "۱۸۰+",
    statsProjectsLabel: "پروژه و بازرسی صنعتی اجراشده",
    statsCertsCount: "۴۵۰۰+",
    statsCertsLabel: "گواهینامه معتبر قابل استعلام QR",
    statsYearsCount: "۱۰+ سال",
    statsYearsLabel: "تجربه مهندسی HSE و بازرسی",
    visibility: { ...DEFAULT_SITE_VISIBILITY },
    projects: [],
    gallery: [],
    clientLogos: []
  };
}

export function normalizePublicSitePayload(raw = {}, workspace = {}) {
  const def = defaultPublicSiteData(workspace);
  const clip = (val, max, fb = "") => {
    const s = String(val == null ? fb : val).trim();
    return (s || fb).slice(0, max);
  };
  const clipExact = (val, max, fb = "") => {
    if (val === undefined || val === null) return String(fb || "").trim().slice(0, max);
    return String(val).trim().slice(0, max);
  };

  const projects = (Array.isArray(raw.projects) ? raw.projects : [])
    .slice(0, 25)
    .map((p, idx) => ({
      id: clip(p?.id || `proj_${idx + 1}`, 64),
      title: clip(p?.title || "", 200),
      domain: clip(p?.domain || "بازرسی فنی", 60),
      sector: clip(p?.sector || "صنایع کشور", 100),
      year: clip(p?.year || "۱۴۰۴", 20),
      scopeSummary: clip(p?.scopeSummary || "", 600)
    }))
    .filter((p) => p.title.length > 0);

  const gallery = (Array.isArray(raw.gallery) ? raw.gallery : [])
    .slice(0, 24)
    .map((g, idx) => ({
      id: clip(g?.id || `gal_${idx + 1}`, 64),
      title: clip(g?.title || "مستند تصویری", 160),
      category: clip(g?.category || "بازرسی فنی میدانی", 80),
      imageBase64: String(g?.imageBase64 || "").trim().slice(0, 180000)
    }))
    .filter((g) => g.imageBase64.length > 0);

  const clientLogos = (Array.isArray(raw.clientLogos) ? raw.clientLogos : [])
    .slice(0, 36)
    .map((l, idx) => ({
      id: clip(l?.id || `logo_${idx + 1}`, 64),
      name: clip(l?.name || "", 120),
      imageBase64: String(l?.imageBase64 || "").trim().slice(0, 120000)
    }))
    .filter((l) => l.name.length > 0 || l.imageBase64.length > 0);

  const aboutPillars = (Array.isArray(raw.aboutPillars) ? raw.aboutPillars : def.aboutPillars)
    .slice(0, 8)
    .map((pl) => ({
      title: clip(pl?.title || "", 120),
      desc: clip(pl?.desc || "", 320)
    }))
    .filter((pl) => pl.title.length > 0);

  const processSteps = (Array.isArray(raw.processSteps) ? raw.processSteps : def.processSteps)
    .slice(0, 8)
    .map((st, idx) => ({
      step: clip(st?.step || toPersianDigits(idx + 1), 12),
      title: clip(st?.title || "", 120),
      desc: clip(st?.desc || "", 320)
    }))
    .filter((st) => st.title.length > 0);

  const services = (Array.isArray(raw.services) ? raw.services : def.services)
    .slice(0, 24)
    .map((s, idx) => ({
      id: clip(s?.id || `svc_${idx + 1}`, 64),
      icon: clip(s?.icon || "🛡️", 16),
      badge: clip(s?.badge || "بازرسی فنی", 40),
      category: clip(s?.category || "INSPECTION", 48),
      title: clip(s?.title || "", 180),
      bullets: (Array.isArray(s?.bullets) ? s.bullets : [])
        .slice(0, 6)
        .map((b) => String(b || "").trim().slice(0, 280))
        .filter(Boolean),
      standards: clipExact(s?.standards, 180, ""),
      inquiryLabel: clip(s?.inquiryLabel || s?.title || "", 180)
    }))
    .filter((s) => s.title.length > 0);

  const faqs = (Array.isArray(raw.faqs) ? raw.faqs : def.faqs)
    .slice(0, 24)
    .map((f, idx) => ({
      id: clip(f?.id || `faq_${idx + 1}`, 64),
      question: clip(f?.question || "", 260),
      answer: clip(f?.answer || "", 1200)
    }))
    .filter((f) => f.question.length > 0 && f.answer.length > 0);

  const rawVis = raw.visibility && typeof raw.visibility === "object" ? raw.visibility : {};
  const visibility = {};
  for (const key of Object.keys(DEFAULT_SITE_VISIBILITY)) {
    visibility[key] = rawVis[key] !== undefined ? Boolean(rawVis[key]) : DEFAULT_SITE_VISIBILITY[key];
  }

  return {
    siteId: "main",
    companyName: clip(raw.companyName, 200, def.companyName),
    brandSubtitle: clip(raw.brandSubtitle, 200, def.brandSubtitle),
    erpLoginLabel: clip(raw.erpLoginLabel, 60, def.erpLoginLabel),
    heroKicker: clip(raw.heroKicker, 240, def.heroKicker),
    heroTitle: clip(raw.heroTitle, 320, def.heroTitle),
    tagline: clip(raw.tagline, 300, def.tagline),
    heroPrimaryCta: clip(raw.heroPrimaryCta, 100, def.heroPrimaryCta),
    heroSecondaryCta: clip(raw.heroSecondaryCta, 100, def.heroSecondaryCta),
    heroBannerBase64: clipExact(raw.heroBannerBase64, 160000, ""),
    heroBannerCaption: clip(raw.heroBannerCaption, 240, def.heroBannerCaption),
    heroBannerBadge: clip(raw.heroBannerBadge, 80, def.heroBannerBadge),
    verifyTitle: clip(raw.verifyTitle, 120, def.verifyTitle),
    verifyBadge: clip(raw.verifyBadge, 60, def.verifyBadge),
    verifyDesc: clip(raw.verifyDesc, 300, def.verifyDesc),
    examBoxTitle: clip(raw.examBoxTitle, 120, def.examBoxTitle),
    examBoxBadge: clip(raw.examBoxBadge, 60, def.examBoxBadge),
    examBoxDesc: clip(raw.examBoxDesc, 300, def.examBoxDesc),
    aboutKicker: clip(raw.aboutKicker, 120, def.aboutKicker),
    aboutTitle: clip(raw.aboutTitle, 300, def.aboutTitle),
    aboutText: clip(raw.aboutText, 4000, def.aboutText),
    aboutPhoto1Base64: clipExact(raw.aboutPhoto1Base64, 140000, ""),
    aboutPhoto1Caption: clip(raw.aboutPhoto1Caption, 200, def.aboutPhoto1Caption),
    aboutPhoto2Base64: clipExact(raw.aboutPhoto2Base64, 140000, ""),
    aboutPhoto2Caption: clip(raw.aboutPhoto2Caption, 200, def.aboutPhoto2Caption),
    standardsText: clipExact(raw.standardsText, 800, def.standardsText),
    aboutPillars,
    servicesKicker: clip(raw.servicesKicker, 120, def.servicesKicker),
    servicesTitle: clip(raw.servicesTitle, 240, def.servicesTitle),
    servicesDesc: clip(raw.servicesDesc, 400, def.servicesDesc),
    services,
    projectsKicker: clip(raw.projectsKicker, 120, def.projectsKicker),
    projectsTitle: clip(raw.projectsTitle, 240, def.projectsTitle),
    projectsDesc: clip(raw.projectsDesc, 400, def.projectsDesc),
    galleryKicker: clip(raw.galleryKicker, 120, def.galleryKicker),
    galleryTitle: clip(raw.galleryTitle, 240, def.galleryTitle),
    galleryDesc: clip(raw.galleryDesc, 400, def.galleryDesc),
    clientsTitle: clip(raw.clientsTitle, 200, def.clientsTitle),
    clientsDesc: clip(raw.clientsDesc, 400, def.clientsDesc),
    faqKicker: clip(raw.faqKicker, 120, def.faqKicker),
    faqTitle: clip(raw.faqTitle, 240, def.faqTitle),
    processSteps,
    faqs,
    privacyNotice: clip(raw.privacyNotice, 800, def.privacyNotice),
    contactKicker: clip(raw.contactKicker, 120, def.contactKicker),
    contactTitle: clip(raw.contactTitle, 240, def.contactTitle),
    contactSubtitle: clip(raw.contactSubtitle, 400, def.contactSubtitle),
    inquiryTitle: clip(raw.inquiryTitle, 160, def.inquiryTitle),
    inquirySubtitle: clip(raw.inquirySubtitle, 320, def.inquirySubtitle),
    footerAbout: clip(raw.footerAbout, 600, def.footerAbout),
    footerCopyright: clip(raw.footerCopyright, 240, def.footerCopyright),
    footerNote: clip(raw.footerNote, 240, def.footerNote),
    seoTitle: clip(raw.seoTitle, 200, def.seoTitle),
    seoDescription: clip(raw.seoDescription, 500, def.seoDescription),
    seoKeywords: clip(raw.seoKeywords, 1000, def.seoKeywords),
    publicPhone: clipExact(raw.publicPhone, 80, def.publicPhone),
    publicMobile: clipExact(raw.publicMobile, 80, def.publicMobile),
    publicEmail: clipExact(raw.publicEmail, 160, def.publicEmail),
    publicWhatsapp: clipExact(raw.publicWhatsapp, 80, def.publicWhatsapp),
    publicWebsite: clipExact(raw.publicWebsite, 200, def.publicWebsite),
    publicTelegram: clipExact(raw.publicTelegram, 160, ""),
    publicInstagram: clipExact(raw.publicInstagram, 160, ""),
    publicAddress: clip(raw.publicAddress, 500, def.publicAddress),
    publicPostalCode: clipExact(raw.publicPostalCode, 40, def.publicPostalCode),
    publicRegInfo: clipExact(raw.publicRegInfo, 200, def.publicRegInfo),
    workingHours: clip(raw.workingHours, 160, def.workingHours),
    statsProjectsCount: clip(raw.statsProjectsCount, 40, def.statsProjectsCount),
    statsProjectsLabel: clip(raw.statsProjectsLabel, 80, def.statsProjectsLabel),
    statsCertsCount: clip(raw.statsCertsCount, 40, def.statsCertsCount),
    statsCertsLabel: clip(raw.statsCertsLabel, 80, def.statsCertsLabel),
    statsYearsCount: clip(raw.statsYearsCount, 40, def.statsYearsCount),
    statsYearsLabel: clip(raw.statsYearsLabel, 80, def.statsYearsLabel),
    visibility,
    projects,
    gallery,
    clientLogos
  };
}

export function estimatePublicSiteBytes(payload) {
  const json = JSON.stringify(payload || {});
  if (typeof TextEncoder !== "undefined") {
    return new TextEncoder().encode(json).length;
  }
  return json.length * 2;
}

export function summarizeWebSyncState(snapshotsMap = {}, isOnline = true, isChecking = false) {
  const entries = Object.entries(snapshotsMap || {})
    .filter(([, v]) => v && typeof v === "object")
    .map(([key, v]) => ({ key, ...v }));
  const errEntries = entries.filter((e) => typeof e.error === "string" && e.error.trim().length > 0);
  const pendingCount = entries.filter((e) => Boolean(e.hasPendingWrites)).length;
  const serverConfirmedCount = entries.filter((e) => !e.fromCache && !e.error).length;
  const cacheOnlyCount = entries.filter((e) => Boolean(e.fromCache)).length;
  const firstErr = errEntries[0] || null;

  if (firstErr) {
    return {
      mode: "offline",
      kind: "ERROR",
      label: "خطا در همگام‌سازی ابری",
      errorMessage: firstErr.error,
      errorKey: firstErr.key,
      errorCount: errEntries.length,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  if (isOnline === false) {
    return {
      mode: "offline",
      kind: "OFFLINE",
      label: "حالت آفلاین (ذخیره موقت مرورگر)",
      errorMessage: "",
      errorKey: "",
      errorCount: 0,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  if (isChecking) {
    return {
      mode: "pending",
      kind: "CHECKING",
      label: "در حال همگام‌سازی با سرور...",
      errorMessage: "",
      errorKey: "",
      errorCount: 0,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  if (pendingCount > 0) {
    return {
      mode: "pending",
      kind: "PENDING_UPLOAD",
      label: "در حال ارسال تغییرات به سرور...",
      errorMessage: "",
      errorKey: "",
      errorCount: 0,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  if (entries.length === 0 || serverConfirmedCount === 0) {
    return {
      mode: "pending",
      kind: "CACHE_ONLY",
      label: "در انتظار تایید سرور ابری...",
      errorMessage: "",
      errorKey: "",
      errorCount: 0,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  if (cacheOnlyCount > 0) {
    return {
      mode: "pending",
      kind: "PARTIAL_CACHE",
      label: "بخشی از داده‌ها در انتظار همگام‌سازی...",
      errorMessage: "",
      errorKey: "",
      errorCount: 0,
      pendingCount,
      serverConfirmedCount,
      cacheOnlyCount
    };
  }
  return {
    mode: "online",
    kind: "SYNCED",
    label: "همگام‌سازی ابری فعال ✓",
    errorMessage: "",
    errorKey: "",
    errorCount: 0,
    pendingCount,
    serverConfirmedCount,
    cacheOnlyCount
  };
}

function workspaceTimestampMillis(ts) {
  if (!ts) return 0;
  if (typeof ts === "number") return Number.isFinite(ts) ? ts : 0;
  if (typeof ts.toMillis === "function") {
    try { return ts.toMillis() || 0; } catch (_) { return 0; }
  }
  if (typeof ts.seconds === "number") {
    return ts.seconds * 1000 + Math.floor((Number(ts.nanoseconds) || 0) / 1e6);
  }
  if (typeof ts._seconds === "number") {
    return ts._seconds * 1000;
  }
  return 0;
}

export function resolveSingleActiveWorkspace(workspaces = [], activeWorkspaceId = "", adminLockWorkspaceId = "") {
  const list = Array.isArray(workspaces) ? workspaces.filter((w) => w && w.id) : [];
  if (list.length === 0) return null;
  if (activeWorkspaceId) {
    const exact = list.find((w) => w.id === activeWorkspaceId);
    if (exact) return exact;
  }
  if (adminLockWorkspaceId) {
    const locked = list.find((w) => w.id === adminLockWorkspaceId);
    if (locked) return locked;
  }
  const sorted = [...list].sort((a, b) => {
    const uDiff = workspaceTimestampMillis(b.updatedAt) - workspaceTimestampMillis(a.updatedAt);
    if (uDiff !== 0) return uDiff;
    const cDiff = workspaceTimestampMillis(b.createdAt) - workspaceTimestampMillis(a.createdAt);
    if (cDiff !== 0) return cDiff;
    return String(a.id).localeCompare(String(b.id));
  });
  return sorted[0] || null;
}

export const MAX_REPORT_SIDEBAR_LOGOS = 12;

export function normalizeReportSidebarLogos(logos = []) {
  if (!Array.isArray(logos)) return [];
  return logos
    .map((item) => String(item == null ? "" : item).trim())
    .filter((item) => item.length > 0 && item.length <= 40000)
    .slice(0, MAX_REPORT_SIDEBAR_LOGOS);
}

export function moveReportSidebarLogo(logos = [], index = 0, delta = 0) {
  const list = normalizeReportSidebarLogos(logos);
  const target = index + delta;
  if (index < 0 || index >= list.length || target < 0 || target >= list.length || delta === 0) {
    return list;
  }
  const copy = [...list];
  const [moved] = copy.splice(index, 1);
  copy.splice(target, 0, moved);
  return copy;
}

export function formatInspectionReportFooter(workspace = {}) {
  const addr = String(workspace?.addr || "").trim();
  const phone = String(workspace?.phone || "").trim();
  const web = String(workspace?.web || "").trim() || String(workspace?.examPortalBaseUrl || "").trim() || "https://oysey1004-lab.github.io/pipj/";
  const parts = [];
  if (addr) parts.push(`نشانی: ${addr}`);
  if (phone) parts.push(`تلفن: ${toPersianDigits(phone)}`);
  if (web) parts.push(`وب‌سایت: ${web}`);
  return parts.length ? parts.join("  •  ") : "گزارش فنی و گواهینامه ایمنی";
}

// ==================== FLOATING SUB-LEDGER (تفصیلی شناور) ====================

export const TAFZILI_PARTY_TYPES = [
  { key: "PARTNER", labelFa: "شریک / سهامدار" },
  { key: "CLIENT", labelFa: "کارفرما / مشتری" },
  { key: "SUPPLIER", labelFa: "تأمین‌کننده / پیمانکار جزء" },
  { key: "STAFF", labelFa: "پرسنل / کارشناس" },
  { key: "OTHER", labelFa: "سایر اشخاص" }
];

export const TAFZILI_SUGGESTED_ACCOUNTS = new Set([
  "1200", "1220", "1250", "1260", "1300",
  "1500", "1600",
  "2100", "2120", "2200", "2250", "2260", "2500",
  "3100", "3200"
]);

export function isTafziliSuggestedAccount(accountCode) {
  return TAFZILI_SUGGESTED_ACCOUNTS.has(String(accountCode || "").trim());
}

export function tafziliTypeLabelFa(type) {
  const found = TAFZILI_PARTY_TYPES.find((t) => t.key === String(type || "").toUpperCase());
  return found ? found.labelFa : "سایر اشخاص";
}

export function collectUnifiedTafziliOptions({
  tafziliParties = [],
  clients = [],
  suppliers = [],
  staff = [],
  includeInactive = false
} = {}) {
  const seenIds = new Set();
  const result = [];

  (tafziliParties || []).forEach((p) => {
    if (!p || !p.id) return;
    if (!includeInactive && p.active === false) return;
    if (seenIds.has(p.id)) return;
    seenIds.add(p.id);
    result.push({
      id: p.id,
      type: p.partyType || "OTHER",
      name: p.name || "",
      code: p.code || "",
      nid: p.nid || p.eco || "",
      source: "TAFZILI"
    });
  });

  (clients || []).forEach((c) => {
    if (!c || !c.id || seenIds.has(c.id)) return;
    seenIds.add(c.id);
    result.push({
      id: c.id,
      type: "CLIENT",
      name: c.name || "",
      code: "",
      nid: c.nid || c.eco || "",
      source: "CLIENT"
    });
  });

  (suppliers || []).forEach((s) => {
    if (!s || !s.id || seenIds.has(s.id)) return;
    seenIds.add(s.id);
    result.push({
      id: s.id,
      type: "SUPPLIER",
      name: s.name || "",
      code: "",
      nid: s.nid || s.eco || "",
      source: "SUPPLIER"
    });
  });

  (staff || []).forEach((st) => {
    if (!st || !st.id) return;
    if (!includeInactive && st.active === false) return;
    if (seenIds.has(st.id)) return;
    seenIds.add(st.id);
    result.push({
      id: st.id,
      type: "STAFF",
      name: st.name || "",
      code: st.personnelCode || "",
      nid: st.nid || "",
      source: "STAFF"
    });
  });

  return result.sort((a, b) => {
    const tc = String(a.type).localeCompare(String(b.type));
    return tc !== 0 ? tc : String(a.name).localeCompare(String(b.name), "fa");
  });
}

function buildCaseLookupIndex(cases = []) {
  return (cases || [])
    .filter((c) => c && String(c.clientId || "").trim() && String(c.caseNo || "").trim())
    .map((c) => {
      const normalizedCaseNo = toLatinDigits(String(c.caseNo || "")).trim();
      return {
        caseItem: c,
        normalizedCaseNo,
        memoRe: new RegExp(`(^|[^A-Za-z0-9-])${escapeRegExp(normalizedCaseNo)}($|[^A-Za-z0-9-])`)
      };
    });
}

function findMatchingCaseForJournal(j, caseIndex = []) {
  if (!caseIndex.length || !j) return null;
  const refNorm = toLatinDigits(String(j.refNo || "")).trim();
  const memoNorm = toLatinDigits(String(j.memo || ""));
  if (refNorm) {
    const byRef = caseIndex.find((e) => e.normalizedCaseNo === refNorm);
    if (byRef) return byRef.caseItem;
  }
  const byMemo = caseIndex.find((e) => e.memoRe.test(memoNorm));
  return byMemo ? byMemo.caseItem : null;
}

function resolveLegacyLineTafziliId(j, l, matchedCase = null) {
  const explicit = String(l?.tafziliId || "").trim();
  if (explicit) return explicit;
  const code = String(l?.accountCode || "").trim();
  if (code === "1200") return String(matchedCase?.clientId || "").trim();
  if (code === "1500" || code === "1600" || code === "2100" || code === "2120") return String(j?.staffId || "").trim();
  if (code === "2200" || code === "2250" || code === "5150" || code === "2400") return String(j?.supplierId || "").trim();
  return "";
}

export function computeTafziliLedgers({
  journals = [],
  options = [],
  partyTypeFilter = "",
  accountCodeFilter = "",
  cases = []
} = {}) {
  const optionById = new Map((options || []).map((o) => [o.id, o]));
  const caseIndex = buildCaseLookupIndex(cases);
  const map = new Map();
  const cleanAcctFilter = String(accountCodeFilter || "").trim();

  (journals || []).filter((j) => j && !j.voided).forEach((j) => {
    (j.lines || []).forEach((l) => {
      const matchedCase = (!String(l?.tafziliId || "").trim() && String(l?.accountCode || "").trim() === "1200")
        ? findMatchingCaseForJournal(j, caseIndex)
        : null;
      const tid = resolveLegacyLineTafziliId(j, l, matchedCase);
      if (!tid) return;
      if (cleanAcctFilter && String(l.accountCode || "").trim() !== cleanAcctFilter) return;

      const opt = optionById.get(tid);
      const resolvedType = String(l.tafziliType || "").trim()
        || opt?.type
        || (matchedCase && String(matchedCase.clientId || "").trim() === tid ? "CLIENT" : "")
        || (j.staffId === tid ? "STAFF" : "")
        || (j.supplierId === tid ? "SUPPLIER" : "")
        || "OTHER";
      const resolvedName = String(l.tafziliName || "").trim()
        || opt?.name
        || (matchedCase && String(matchedCase.clientId || "").trim() === tid ? matchedCase.clientName || "" : "")
        || tid;

      let acc = map.get(tid);
      if (!acc) {
        acc = { type: resolvedType, name: resolvedName, debit: 0, credit: 0, count: 0, accounts: new Set() };
        map.set(tid, acc);
      }
      if (!acc.name && resolvedName) acc.name = resolvedName;
      if (!acc.type && resolvedType) acc.type = resolvedType;
      acc.debit += Math.max(0, Number(l.debit) || 0);
      acc.credit += Math.max(0, Number(l.credit) || 0);
      acc.count += 1;
      if (l.accountCode) acc.accounts.add(String(l.accountCode).trim());
    });
  });

  const cleanType = String(partyTypeFilter || "").trim().toUpperCase();
  const rows = [];
  for (const [tid, acc] of map.entries()) {
    const opt = optionById.get(tid);
    const netBalance = acc.debit - acc.credit;
    const balanceStatusFa = Math.abs(netBalance) < 1 ? "تسویه" : netBalance > 0 ? "بدهکار" : "بستانکار";
    const row = {
      tafziliId: tid,
      tafziliType: acc.type,
      tafziliName: acc.name,
      code: opt?.code || "",
      nid: opt?.nid || "",
      accountCodes: Array.from(acc.accounts).sort(),
      totalDebit: acc.debit,
      totalCredit: acc.credit,
      netBalance,
      balanceStatusFa,
      movementCount: acc.count
    };
    if (!cleanType || String(row.tafziliType).toUpperCase() === cleanType) {
      rows.push(row);
    }
  }
  return rows.sort((a, b) => Math.abs(b.netBalance) - Math.abs(a.netBalance));
}

export function computeTafziliStatement({
  journals = [],
  tafziliId,
  accountCodeFilter = "",
  fromDateShamsi = "",
  toDateShamsi = "",
  cases = []
} = {}) {
  const cleanId = String(tafziliId || "").trim();
  if (!cleanId) return [];
  const cleanAcct = String(accountCodeFilter || "").trim();
  const cleanFrom = toLatinDigits(String(fromDateShamsi || "")).trim();
  const cleanTo = toLatinDigits(String(toDateShamsi || "")).trim();
  const caseIndex = buildCaseLookupIndex(cases);

  const ordered = (journals || [])
    .filter((j) => j && !j.voided)
    .sort((a, b) => {
      const da = toLatinDigits(String(a.dateShamsi || "")).trim();
      const db = toLatinDigits(String(b.dateShamsi || "")).trim();
      const dc = da.localeCompare(db);
      return dc !== 0 ? dc : (Number(a.entryNo) || 0) - (Number(b.entryNo) || 0);
    });

  let running = 0;
  const rows = [];
  for (const j of ordered) {
    const jd = toLatinDigits(String(j.dateShamsi || "")).trim();
    if (cleanFrom && jd < cleanFrom) continue;
    if (cleanTo && jd > cleanTo) continue;

    for (const l of j.lines || []) {
      const matchedCase = (!String(l?.tafziliId || "").trim() && String(l?.accountCode || "").trim() === "1200")
        ? findMatchingCaseForJournal(j, caseIndex)
        : null;
      const effectiveTid = resolveLegacyLineTafziliId(j, l, matchedCase);
      if (effectiveTid !== cleanId) continue;
      if (cleanAcct && String(l.accountCode || "").trim() !== cleanAcct) continue;
      const d = Math.max(0, Number(l.debit) || 0);
      const c = Math.max(0, Number(l.credit) || 0);
      running += (d - c);
      rows.push({
        entryNo: Number(j.entryNo) || 0,
        dateShamsi: j.dateShamsi || "",
        memo: j.memo || "",
        refNo: j.refNo || "",
        accountCode: l.accountCode || "",
        accountName: resolveAccountName(l.accountCode),
        lineDescription: l.description || "",
        debit: d,
        credit: c,
        runningBalance: running
      });
    }
  }
  return rows;
}

export function buildOpeningBalanceJournalLines(items = []) {
  const valid = (items || []).filter(
    (it) => it && String(it.tafziliId || "").trim() && String(it.accountCode || "").trim() && Number(it.amount) > 0
  );
  if (valid.length === 0) return [];

  const lines = [];
  let totalDebit = 0;
  let totalCredit = 0;

  for (const item of valid) {
    const amt = Math.max(0, Number(item.amount) || 0);
    const sideLabel = item.isDebit ? "بدهکار" : "بستانکار";
    const desc = String(item.description || "").trim() || `مانده افتتاحیه ${sideLabel}: ${item.tafziliName || ""}`;
    const line = {
      accountCode: String(item.accountCode).trim(),
      debit: item.isDebit ? amt : 0,
      credit: item.isDebit ? 0 : amt,
      description: desc,
      tafziliId: String(item.tafziliId).trim(),
      tafziliType: String(item.tafziliType || "OTHER").trim(),
      tafziliName: String(item.tafziliName || "").trim()
    };
    if (item.isDebit) totalDebit += amt;
    else totalCredit += amt;
    lines.push(line);
  }

  const diff = totalDebit - totalCredit;
  if (diff > 0.5) {
    lines.push({
      accountCode: "3400",
      debit: 0,
      credit: diff,
      description: "طرف حساب مانده افتتاحیه اشخاص (۳۴۰۰)"
    });
  } else if (diff < -0.5) {
    lines.push({
      accountCode: "3400",
      debit: -diff,
      credit: 0,
      description: "طرف حساب مانده افتتاحیه اشخاص (۳۴۰۰)"
    });
  } else if (lines.length === 1) {
    return [];
  }
  return lines;
}

export function resolveInspectionAppendicesList({
  workspace = {},
  caseItem = {},
  projectPlans = [],
  workspaceLicenses = []
} = {}) {
  const plans = [];
  if (caseItem?.includeProjectPlanInReport !== false) {
    const rawPlans = [];
    if (String(caseItem?.projectPlanImageBase64 || "").trim()) {
      rawPlans.push({
        title: String(caseItem.projectPlanTitle || "").trim(),
        imageBase64: String(caseItem.projectPlanImageBase64).trim()
      });
    }
    const sortedPlans = [...(projectPlans || [])]
      .filter((p) => p && p.includeInReport !== false && String(p.imageBase64 || "").trim())
      .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0) || String(a.id || "").localeCompare(String(b.id || "")));
    for (const p of sortedPlans) {
      rawPlans.push({
        title: String(p.title || "").trim(),
        imageBase64: String(p.imageBase64).trim()
      });
    }
    rawPlans.forEach((p, idx) => {
      const heading = rawPlans.length === 1
        ? `پیوست ۱: نقشه پروژه${p.title ? ` — ${p.title}` : ""}`
        : `پیوست ${toPersianDigits(idx + 1)}: ${p.title || "نقشه پروژه"}`;
      plans.push({
        heading,
        title: p.title || "نقشه پروژه",
        imageBase64: p.imageBase64
      });
    });
  }

  const licenses = [];
  if (workspace?.includeLicenseInInspectionReport !== false && caseItem?.includeCompanyLicenseInReport !== false) {
    const rawLicenses = [];
    if (String(workspace?.inspectionLicenseImageBase64 || "").trim()) {
      rawLicenses.push({
        title: "",
        licenseNo: String(workspace?.lic || "").trim(),
        imageBase64: String(workspace.inspectionLicenseImageBase64).trim()
      });
    }
    const sortedLicenses = [...(workspaceLicenses || [])]
      .filter((l) => l && l.includeInReport !== false && String(l.imageBase64 || "").trim())
      .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0) || String(a.id || "").localeCompare(String(b.id || "")));
    for (const l of sortedLicenses) {
      rawLicenses.push({
        title: String(l.title || "").trim(),
        licenseNo: String(l.licenseNo || "").trim() || String(workspace?.lic || "").trim(),
        imageBase64: String(l.imageBase64).trim()
      });
    }
    rawLicenses.forEach((l, idx) => {
      const wsSuffix = workspace?.name ? ` (${workspace.name})` : "";
      const heading = rawLicenses.length === 1
        ? (l.title ? `پیوست پایانی: ${l.title}` : `پیوست پایانی: مجوز رسمی شرکت بازرسی${wsSuffix}`)
        : `پیوست پایانی (${toPersianDigits(idx + 1)} از ${toPersianDigits(rawLicenses.length)}): ${l.title || "مجوز رسمی شرکت بازرسی"}`;
      licenses.push({
        heading,
        title: l.title || "مجوز رسمی شرکت بازرسی",
        licenseNo: l.licenseNo,
        imageBase64: l.imageBase64
      });
    });
  }

  return { plans, licenses };
}

function escapeRegExp(str) {
  return String(str || "").replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

export function buildCaseInvoiceJournalLines(caseItem, resolvedCostCenter) {
  if (!caseItem) return [];
  const net = Math.max(0, Number(caseItem.netAmount) || 0);
  const vat = Math.max(0, Number(caseItem.vatAmount) || 0);
  const total = net + vat;
  if (total <= 0) return [];
  const cc = String(resolvedCostCenter || caseItem.costCenter || "INSPECTION").toUpperCase();
  const revAcc = cc === "TRAINING" ? "4200" : cc === "CONTRACTING" ? "4300" : "4100";
  const cliTaf = caseItem.clientId
    ? { tafziliId: caseItem.clientId, tafziliType: "CLIENT", tafziliName: caseItem.clientName || "" }
    : {};
  const lines = [
    {
      accountCode: "1200",
      debit: total,
      credit: 0,
      description: `بدهکار کارفرما: ${caseItem.clientName || ""}`,
      ...cliTaf
    }
  ];
  if (net > 0) {
    lines.push({
      accountCode: revAcc,
      debit: 0,
      credit: net,
      description: `درآمد ${caseItem.serviceName || caseItem.caseNo || ""}`
    });
  }
  if (vat > 0) {
    lines.push({
      accountCode: "2300",
      debit: 0,
      credit: vat,
      description: "مالیات ارزش افزوده"
    });
  }
  return lines.length >= 2 ? lines : [];
}

export function hasActiveCaseInvoiceJournal(journals = [], caseItem) {
  const cleanNo = toLatinDigits(String(caseItem?.caseNo || "")).trim();
  if (!cleanNo) return false;
  const memoRe = new RegExp(`(^|[^A-Za-z0-9-])${escapeRegExp(cleanNo)}($|[^A-Za-z0-9-])`);
  let netInvoiceCount = 0;
  for (const j of journals || []) {
    if (!j || j.voided) continue;
    const refNorm = toLatinDigits(String(j.refNo || "")).trim();
    const memoNorm = toLatinDigits(String(j.memo || ""));
    const matchesCase = refNorm === cleanNo || memoRe.test(memoNorm);
    if (!matchesCase) continue;
    const lines = j.lines || [];
    const hasArDebit = lines.some((l) => l.accountCode === "1200" && Number(l.debit) > 0);
    const hasRevCredit = lines.some((l) => (l.accountCode === "4100" || l.accountCode === "4200" || l.accountCode === "4300") && Number(l.credit) > 0);
    const hasArCredit = lines.some((l) => l.accountCode === "1200" && Number(l.credit) > 0);
    const hasRevDebit = lines.some((l) => (l.accountCode === "4100" || l.accountCode === "4200" || l.accountCode === "4300") && Number(l.debit) > 0);
    if (hasArDebit && hasRevCredit) {
      netInvoiceCount += 1;
    } else if (hasArCredit && hasRevDebit) {
      netInvoiceCount -= 1;
    }
  }
  return netInvoiceCount > 0;
}

export function findCasesMissingInvoiceJournal(cases = [], journals = []) {
  return (cases || [])
    .filter((c) => {
      if (!c) return false;
      const total = Math.max(0, Number(c.netAmount) || 0) + Math.max(0, Number(c.vatAmount) || 0);
      const progressed = (Number(c.stage) || 0) >= 1 || (Number(c.paidAmount) || 0) > 0;
      return progressed && total > 0 && !hasActiveCaseInvoiceJournal(journals, c);
    })
    .sort((a, b) => String(b.caseNo || "").localeCompare(String(a.caseNo || "")));
}




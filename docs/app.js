// Firebase SDK modules are loaded dynamically inside bootErp() from local vendor files with CDN fallback
let initializeApp;
let GoogleAuthProvider, EmailAuthProvider, getAuth, getRedirectResult, onAuthStateChanged, signInWithCredential, signInWithPopup, signInWithRedirect, signInWithEmailAndPassword, createUserWithEmailAndPassword, sendPasswordResetEmail, updateProfile, linkWithCredential, updatePassword, signOut;
let arrayUnion, collection, deleteDoc, doc, enableNetwork, getDoc, getDocFromServer, getDocs, getDocsFromServer, initializeFirestore, persistentLocalCache, persistentMultipleTabManager, query, serverTimestamp, setDoc, updateDoc, waitForPendingWrites, where, onSnapshot;

import {
  DEFAULT_SITE_FAQS,
  DEFAULT_SITE_SERVICES,
  DEFAULT_SITE_VISIBILITY,
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  GOOGLE_WEB_CLIENT_ID,
  addDaysShamsi,
  addMonthsShamsi,
  buildCaseInvoiceJournalLines,
  buildPayrollDisbursementJournalLines,
  buildPayrollJournalLines,
  buildOpeningBalanceJournalLines,
  buildRetentionReleaseJournalLines,
  buildStatementApprovalJournalLines,
  buildSubcontractPaymentJournalLines,
  buildSubcontractStatementJournalLines,
  canonicalTestLabel,
  computeCaseOverallResult,
  computeCommission,
  computeFinanceUids,
  computeFinancialStatements,
  computePayrollSlip,
  computePermissions,
  computeTrialBalance,
  currentShamsiYear,
  defaultPublicSiteData,
  effectiveCaseFieldExpenses,
  escHtml,
  estimatePublicSiteBytes,
  evaluateTestItem,
  exportTableToCsv,
  extractCertCodeFromScan,
  findCasesMissingInvoiceJournal,
  hasActiveCaseInvoiceJournal,
  isJournalBalanced,
  isValidFirestoreId,
  newDocId,
  nextCaseNo,
  nextJournalEntryNo,
  normalizeCertDocId,
  normalizeChecklistAnswer,
  normalizeDocId,
  normalizeInviteCode,
  normalizeManualResult,
  normalizePublicSitePayload,
  normalizeWhatsappNumber,
  nowTimeStr,
  parseNum,
  resolveSingleActiveWorkspace,
  roleMeta,
  rolesForUid,
  rolesLabelFa,
  summarizeWebSyncState,
  testNcSourceKey,
  toLatinDigits,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";

import { mergeWithInspectionDefaults } from "./erp-templates.mjs";

import {
  renderAccountingView,
  renderAdminOfficeView,
  renderCasesView,
  renderContractingView,
  renderCoursesView,
  renderDashboardView,
  renderManageView
} from "./erp-views.js";

import {
  closeModal,
  openModal,
  showBankAccountModal,
  showBatchOpeningBalanceModal,
  showCaseDetailModal,
  showContractDetailModal,
  showCourseDetailModal,
  showCreateCaseModal,
  showCreateChequeModal,
  showCreateClientModal,
  showCreateContractModal,
  showCreateCourseModal,
  showCreateJournalModal,
  showCreateLeaveModal,
  showCreateLetterModal,
  showCreateMeetingModal,
  showCreateNcModal,
  showCreatePettyCashModal,
  showCreatePurchaseModal,
  showCreateSupplierModal,
  showCreateTaskModal,
  showEditClientModal,
  showEditEquipmentModal,
  showEditLetterModal,
  showEditMeetingModal,
  showEditServiceTemplateModal,
  showEditStaffModal,
  showEditSupplierModal,
  showFiscalConfigModal,
  showFixedAssetModal,
  showPayrollRunModal,
  showPublicClientLogoModal,
  showPublicFaqModal,
  showPublicGalleryModal,
  showPublicProjectModal,
  showPublicServiceModal,
  showSetLockDateModal,
  showStaffLoanModal,
  showTafziliPartyModal,
  showTafziliStatementModal,
  showVerifyCertificateModal
} from "./erp-modals.js";

import {
  buildAnnualTaxDossierCsvString,
  buildDepreciationJournalLines,
  buildMoadianCsvString,
  buildMoadianInvoiceRows,
  buildQuarterly169CsvString,
  buildQuarterly169Summary,
  buildSalaryTaxWpCsvString,
  buildSalaryTaxWsCsvString,
  buildSalaryTaxMonthlyRows,
  buildSsoMonthlyRows,
  buildStaffLoanGrantJournalLines,
  buildTaminDskkarCsvString,
  buildTaminDskworCsvString,
  buildTrialBalanceCsvString,
  computeAnnualTaxDossier,
  computeAssetAnnualDepreciation,
  computeMultiColumnTrialBalance,
  downloadCsvFile,
  downloadMoadianExcelXml,
  matchBankStatementRows,
  parseBankStatementCsv,
  parseFiscalConfig,
  serializeFiscalConfig
} from "./erp-tax-compliance.mjs";

import {
  fileToCompressedPngOrJpegBase64,
  printEquipmentQrSheet,
  printMeetingMinutes,
  printOfficialLetter,
  printPayrollRunSummary,
  showCertLayoutDesignerModal,
  showReportSidebarLogosModal,
  showSealLayoutStudioModal
} from "./erp-docs-studio.js";

// ==================== FIREBASE INITIALIZATION ====================

let app = null;
let auth = null;
let db = null;

// ==================== APPLICATION STATE ====================

const state = {
  user: null,
  uid: "",
  userProfile: null,
  userProfileLoaded: false,
  workspaces: [],
  workspacesLoaded: false,
  adminLockWorkspaceId: "",
  workspace: null,
  perm: computePermissions(null, ""),
  activeNav: "DASHBOARD",
  clients: [],
  staff: [],
  services: [],
  equipment: [],
  cases: [],
  courses: [],
  nonConformities: [],
  pettyCash: [],
  contracts: [],
  officeLetters: [],
  leaveRequests: [],
  meetingMinutes: [],
  officeTasks: [],
  payrollRuns: [],
  journals: [],
  cheques: [],
  suppliers: [],
  purchases: [],
  bankAccounts: [],
  staffLoans: [],
  fixedAssets: [],
  tafziliParties: [],
  inspectionLicenses: [],
  invites: [],
  publicSite: null,
  contractSubCache: {},
  ui: {
    caseSearch: "",
    caseModeFilter: "ALL",
    caseStageFilter: -1,
    contractSearch: "",
    contractDomainFilter: "ALL",
    courseSearch: "",
    courseModeFilter: "ALL",
    adminSubTab: "LETTERS",
    accSubTab: "JOURNALS",
    accSearch: "",
    accCcFilter: "ALL",
    subLedgerFilter: "FLOATING",
    tafziliTypeFilter: "",
    tafziliAcctFilter: "",
    taxSubTab: "MOADIAN",
    taxYear: currentShamsiYear(),
    taxQuarter: 0,
    tbFrom: "",
    tbTo: "",
    reconcileBankCode: "110",
    reconcileMatches: [],
    manageSubTab: "TEAM"
  },
  pendingInviteCode: "",
  pendingVerifyCode: "",
  pendingDisplayName: "",
  authMode: "LOGIN",
  authNotice: "",
  authBusy: false,
  authError: "",
  wsLoading: false,
  wsSlowHint: false,
  wsLoadError: "",
  netDiagBusy: false,
  netDiagResult: "",
  syncMeta: {
    snapshots: {},
    isChecking: false,
    lastServerSyncTimeStr: "",
    lastCheckMessage: ""
  }
};

let unsubscribers = [];
let userUnsub = null;
let wsUnsub = null;
let wsSlowTimer = null;

// Capture ?invite=PIP-XXXXXX and ?verify=PIP-1405-1001 cleanly
(function captureUrlParams() {
  const params = new URLSearchParams(window.location.search);
  const rawVerify = params.get("verify") || params.get("cert") || "";
  const cleanedVerify = extractCertCodeFromScan(rawVerify);
  if (cleanedVerify) {
    state.pendingVerifyCode = cleanedVerify;
  }
  const raw = params.get("invite") || params.get("code") || "";
  const norm = normalizeInviteCode(raw);
  if (norm) {
    state.pendingInviteCode = norm;
    try {
      sessionStorage.setItem("pip_pending_invite", norm);
    } catch (_) {}
  } else {
    try {
      const saved = sessionStorage.getItem("pip_pending_invite");
      if (saved) state.pendingInviteCode = normalizeInviteCode(saved);
    } catch (_) {}
  }
})();

// ==================== UI UTILITIES ====================

function toast(msg) {
  if (!msg) return;
  const box = document.getElementById("toastContainer");
  if (!box) return;
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => el.remove(), 4200);
}

window.addEventListener("unhandledrejection", (ev) => {
  const msg = ev?.reason?.message;
  if (msg) toast(msg);
});

function setSyncStatus(mode, text) {
  const dot = document.getElementById("syncDot");
  const lbl = document.getElementById("syncText");
  if (!dot || !lbl) return;
  dot.className = "sync-dot" + (mode === "offline" ? " offline" : mode === "pending" ? " pending" : "");
  lbl.textContent = text;
}

function getWebSyncSummary() {
  return summarizeWebSyncState(
    state.syncMeta?.snapshots || {},
    typeof navigator === "undefined" ? true : navigator.onLine !== false,
    Boolean(state.syncMeta?.isChecking)
  );
}

function refreshSyncStatusDom() {
  if (!state.user || !state.workspace) return;
  const sum = getWebSyncSummary();
  setSyncStatus(sum.mode, sum.label);
}

function recordCollectionSync(key, snap, errMsg = "") {
  if (!state.syncMeta) {
    state.syncMeta = { snapshots: {}, isChecking: false, lastServerSyncTimeStr: "", lastCheckMessage: "" };
  }
  const prev = state.syncMeta.snapshots[key] || {};
  if (errMsg) {
    state.syncMeta.snapshots[key] = {
      fromCache: prev.fromCache ?? true,
      hasPendingWrites: prev.hasPendingWrites ?? false,
      error: String(errMsg)
    };
  } else if (snap) {
    const fromCache = Boolean(snap.metadata?.fromCache);
    const hasPendingWrites = Boolean(snap.metadata?.hasPendingWrites);
    state.syncMeta.snapshots[key] = {
      fromCache,
      hasPendingWrites,
      error: ""
    };
    if (!fromCache && !hasPendingWrites) {
      state.syncMeta.lastServerSyncTimeStr = nowTimeStr();
    }
  }
  refreshSyncStatusDom();
}

window.addEventListener("online", () => {
  if (db) {
    enableNetwork?.(db).catch(() => {});
  }
  if (state.user && state.workspace) refreshSyncStatusDom();
  else setSyncStatus("online", "متصل به سرور ابری");
});
window.addEventListener("offline", () => {
  if (state.user && state.workspace) refreshSyncStatusDom();
  else setSyncStatus("offline", "حالت آفلاین (ذخیره موقت مرورگر)");
});

document.getElementById("modalCloseBtn")?.addEventListener("click", closeModal);
document.getElementById("modalBackdrop")?.addEventListener("click", (e) => {
  if (e.target.id === "modalBackdrop") closeModal();
});

// ==================== WORKSPACE HELPERS ====================

function financeUidsOf(ws) {
  return computeFinanceUids(ws, state.staff, state.uid);
}

function memberUidsOf(ws) {
  if (!ws) return [state.uid].filter(Boolean);
  return Array.from(new Set([...(ws.memberUids || []), state.uid].filter(Boolean))).slice(0, 100);
}

function refreshPermissions() {
  state.perm = computePermissions(state.workspace, state.uid, state.staff);
  return state.perm;
}

function ensurePeriodUnlocked(dateShamsi) {
  const lock = state.workspace?.lockDateShamsi || "";
  if (lock && dateShamsi && dateShamsi <= lock) {
    throw new Error(`دوره مالی تا تاریخ ${toPersianDigits(lock)} قفل شده است و ثبت سند در آن مجاز نیست.`);
  }
}

function stripUndefined(obj) {
  const out = {};
  for (const [k, v] of Object.entries(obj || {})) {
    if (v !== undefined) out[k] = v;
  }
  return out;
}

function pickKeys(obj, allowedKeys) {
  const out = {};
  for (const k of allowedKeys) {
    if (obj[k] !== undefined) out[k] = obj[k];
  }
  return out;
}

async function ensureUserProfile(user) {
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    const displayName = (user.displayName || state.pendingDisplayName || user.email?.split("@")[0] || "کاربر پرهام").slice(0, 120);
    await setDoc(ref, {
      userId: user.uid,
      displayName,
      email: (user.email || "").slice(0, 200),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
}

async function joinWorkspaceByInvite(rawCode) {
  const code = normalizeInviteCode(rawCode);
  if (!code || !isValidFirestoreId(code)) {
    throw new Error("فرمت کد دعوت معتبر نیست (مثال: PIP-A1B2C3).");
  }
  const user = auth.currentUser;
  if (!user) throw new Error("ابتدا وارد حساب کاربری خود شوید.");
  const uid = user.uid;

  const invSnap = await getDoc(doc(db, "workspaceInvites", code));
  if (!invSnap.exists()) throw new Error("کد دعوت یافت نشد یا نامعتبر است.");
  const invite = invSnap.data();
  if (!invite.active) throw new Error("این کد دعوت توسط مدیر غیرفعال شده است.");

  await ensureUserProfile(user);

  const wsRef = doc(db, "workspaces", invite.workspaceId);
  let wsSnap = null;
  try {
    wsSnap = await getDoc(wsRef);
  } catch (err) {
    wsSnap = null;
  }

  const existingWs = wsSnap && wsSnap.exists() ? wsSnap.data() : null;
  if (!existingWs || !(existingWs.memberUids || []).includes(uid)) {
    const roleArrayField = roleMeta(invite.role).wsArrayKey || "inspectorUids";
    await updateDoc(wsRef, {
      lastInviteId: code,
      memberUids: arrayUnion(uid),
      [roleArrayField]: arrayUnion(uid),
      updatedAt: serverTimestamp()
    });
  }

  const freshWsSnap = await getDoc(wsRef);
  if (!freshWsSnap.exists()) throw new Error("فضای کاری شرکت یافت نشد.");
  const ws = { id: freshWsSnap.id, ...freshWsSnap.data() };

  const safeName = (user.displayName || state.pendingDisplayName || user.email?.split("@")[0] || "همکار جدید").slice(0, 160);
  state.pendingDisplayName = "";
  const safeEmail = (user.email || "").slice(0, 200);
  const effectiveRoles = rolesForUid(ws, uid);
  const rolesToWrite = effectiveRoles.length ? effectiveRoles : [invite.role || "INSPECTOR"];
  const primaryRole = rolesToWrite[0];

  const staffRef = doc(db, "workspaces", ws.id, "staff", `st_${uid}`);
  const stSnap = await getDoc(staffRef);
  if (!stSnap.exists()) {
    await setDoc(staffRef, {
      workspaceId: ws.id,
      memberUids: ws.memberUids && ws.memberUids.length ? ws.memberUids : [uid],
      createdByUid: uid,
      uid,
      name: safeName,
      email: safeEmail,
      role: primaryRole,
      roles: rolesToWrite,
      commissionMode: "PERCENT_GROSS",
      commissionRate: 0,
      partnerSharePercent: 0,
      pettyCashBalance: 0,
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  } else {
    const existingName = (stSnap.data().name || "").trim();
    await updateDoc(staffRef, {
      memberUids: ws.memberUids && ws.memberUids.length ? ws.memberUids : [uid],
      name: (existingName || safeName).slice(0, 160),
      email: safeEmail,
      role: primaryRole,
      roles: rolesToWrite,
      active: true,
      updatedAt: serverTimestamp()
    });
  }

  await updateDoc(doc(db, "users", uid), {
    activeWorkspaceId: ws.id,
    updatedAt: serverTimestamp()
  });

  state.pendingInviteCode = "";
  try {
    sessionStorage.removeItem("pip_pending_invite");
  } catch (_) {}
  return ws.id;
}

// ==================== FIRESTORE SUBSCRIPTIONS ====================

function clearSubcollections() {
  unsubscribers.forEach((u) => { try { u(); } catch (_) {} });
  unsubscribers = [];
  state.inspectionLicenses = [];
  if (state.syncMeta?.snapshots) {
    const next = {};
    if (state.syncMeta.snapshots.workspaces) next.workspaces = state.syncMeta.snapshots.workspaces;
    if (state.syncMeta.snapshots.userProfile) next.userProfile = state.syncMeta.snapshots.userProfile;
    state.syncMeta.snapshots = next;
  }
}

let listenerModeKey = "";

function listenerSignatureForPerm(perm) {
  return `${perm.canAccessAccounting ? 1 : 0}:${perm.canManagePayroll ? 1 : 0}:${perm.isAdmin ? 1 : 0}`;
}

function subscribeWorkspaceData() {
  clearSubcollections();
  const ws = state.workspace;
  const uid = state.uid;
  if (!ws || !uid) return;

  const wsId = ws.id;
  const perm = refreshPermissions();
  listenerModeKey = listenerSignatureForPerm(perm);

  const listenMemberCol = (colName, stateKey, onLoaded = null) => {
    const q = query(collection(db, "workspaces", wsId, colName), where("memberUids", "array-contains", uid));
    const u = onSnapshot(
      q,
      { includeMetadataChanges: true },
      (snap) => {
        state[stateKey] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        if (onLoaded) onLoaded();
        recordCollectionSync(colName, snap);
        renderApp();
      },
      (err) => {
        console.warn(`Listener ${colName}:`, err?.message);
        recordCollectionSync(colName, null, err?.message || `خطا در دریافت ${colName}`);
      }
    );
    unsubscribers.push(u);
  };

  const listenFinanceCol = (colName, stateKey) => {
    const q = query(collection(db, "workspaces", wsId, colName), where("financeUids", "array-contains", uid));
    const u = onSnapshot(
      q,
      { includeMetadataChanges: true },
      (snap) => {
        state[stateKey] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        recordCollectionSync(colName, snap);
        renderApp();
      },
      (err) => {
        console.warn(`Finance listener ${colName}:`, err?.message);
        recordCollectionSync(colName, null, err?.message || `خطا در دریافت ${colName}`);
      }
    );
    unsubscribers.push(u);
  };

  listenMemberCol("clients", "clients");
  listenMemberCol("staff", "staff", () => {
    const nextPerm = refreshPermissions();
    const nextKey = listenerSignatureForPerm(nextPerm);
    if (nextKey !== listenerModeKey) {
      setTimeout(() => subscribeWorkspaceData(), 0);
    }
  });
  listenMemberCol("services", "services");
  listenMemberCol("equipment", "equipment");
  listenMemberCol("cases", "cases");
  listenMemberCol("courses", "courses");
  listenMemberCol("nonConformities", "nonConformities");
  listenMemberCol("pettyCash", "pettyCash");
  listenMemberCol("contracts", "contracts");
  listenMemberCol("officeLetters", "officeLetters");
  listenMemberCol("leaveRequests", "leaveRequests");
  listenMemberCol("meetingMinutes", "meetingMinutes");
  listenMemberCol("officeTasks", "officeTasks");
  listenMemberCol("inspectionLicenses", "inspectionLicenses");

  if (perm.canAccessAccounting) {
    listenFinanceCol("journalEntries", "journals");
    listenFinanceCol("cheques", "cheques");
    listenFinanceCol("suppliers", "suppliers");
    listenFinanceCol("purchases", "purchases");
    listenFinanceCol("bankAccounts", "bankAccounts");
    listenFinanceCol("fixedAssets", "fixedAssets");
    listenFinanceCol("tafziliParties", "tafziliParties");
  } else {
    state.journals = [];
    state.cheques = [];
    state.suppliers = [];
    state.purchases = [];
    state.bankAccounts = [];
    state.fixedAssets = [];
    state.tafziliParties = [];
  }

  if (perm.canManagePayroll) {
    listenFinanceCol("payrollRuns", "payrollRuns");
  } else {
    state.payrollRuns = [];
  }

  if (perm.canAccessAccounting || perm.canManagePayroll) {
    listenFinanceCol("staffLoans", "staffLoans");
  } else {
    state.staffLoans = [];
  }

  if (perm.isAdmin) {
    const qInv = query(collection(db, "workspaceInvites"), where("createdByUid", "==", uid));
    unsubscribers.push(
      onSnapshot(qInv, (snap) => {
        state.invites = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderApp();
      })
    );
    getDocFromServer(doc(db, "publicSites", "main"))
      .catch(() => getDoc(doc(db, "publicSites", "main")))
      .then((snap) => {
        state.publicSite = snap.exists()
          ? normalizePublicSitePayload(snap.data(), ws)
          : defaultPublicSiteData(ws);
        renderApp();
      })
      .catch(() => {
        if (!state.publicSite) state.publicSite = defaultPublicSiteData(ws);
      });
  } else {
    state.invites = [];
    state.publicSite = null;
  }

  const allowedNavs = getNavItems(perm).map((n) => n.key);
  if (!allowedNavs.includes(state.activeNav)) {
    state.activeNav = allowedNavs[0] || "CASES";
  }
}

// ==================== ACTIONS (STRICT FIRESTORE RULES PARITY) ====================

const WS_ADMIN_UPDATABLE_KEYS = [
  "name", "nid", "eco", "reg", "phone", "post", "addr", "lic", "email", "web",
  "bankInfo", "terms", "vatPercent", "defaultCommPercent", "certPrefix", "certNextSeq",
  "certIncludeYear", "lockDateShamsi", "directorName", "directorSignatureBase64",
  "techDirectorName", "techDirectorSignatureBase64", "stampImageBase64",
  "inspectionLicenseImageBase64", "includeLicenseInInspectionReport",
  "useDigitalStampOnPdf", "defaultCertLayoutJson", "invoiceLayoutJson", "fiscalConfigJson",
  "reportSidebarLogos", "examPortalBaseUrl"
];

const CASE_FINANCE_ONLY_KEYS = [
  "memberUids", "caseNo", "clientId", "clientName", "serviceCode", "serviceName",
  "costCenter", "stage", "dateShamsi", "timeStr", "pfUntilShamsi",
  "invoiceDateShamsi", "invoiceDueShamsi", "poNumber", "paymentTerms", "financialNote",
  "description", "lineItems", "discount", "subTotal", "netAmount", "vatAmount",
  "paidAmount", "payments", "expertId", "expertUid", "expertName", "visitDateShamsi", "projectAddress", "kind",
  "trackingCode", "issuedDateShamsi", "validUntilShamsi", "commissionAmount",
  "fieldExpenseAmount", "caseExpenses", "contractId", "contractCode", "contractTitle",
  "moadianInvoiceType", "moadianSubject", "moadianSettlement", "moadianTaxId", "moadianRefTaxId", "renewed"
];

const CASE_INSPECTOR_UPDATABLE_KEYS = [
  "visitDateShamsi", "gpsCoords", "equipTypeFilter", "equipmentId",
  "specs", "instrumentIds", "testResults", "checklistAnswers", "checklistNotes",
  "inspectorNote", "overallResult", "hoursWorked", "inspectorSignature", "clientSignature",
  "projectPlanImageBase64", "projectPlanTitle", "includeProjectPlanInReport", "includeCompanyLicenseInReport"
];

const CASE_FINANCE_UPDATABLE_KEYS = Array.from(new Set([...CASE_FINANCE_ONLY_KEYS, ...CASE_INSPECTOR_UPDATABLE_KEYS]));

const CONTRACT_UPDATABLE_KEYS = [
  "contractCode", "title", "clientId", "clientName", "subject", "projectAddress", "gpsCoords",
  "managerId", "managerName", "contractType", "serviceDomain", "costCenter", "setadTenderNo",
  "ssoWorkshopCode", "ssoContractRowCode", "ssoCoefficient",
  "signedDateShamsi", "startDateShamsi", "endDateShamsi", "status", "initialAmount", "boqCoefficient",
  "prepaymentPercent", "prepaymentReceived", "performanceRetentionPercent", "insuranceRetentionPercent",
  "withholdingTaxPercent", "vatSubject", "vatPercent", "boqItems", "addenda", "guarantees"
];

const COURSE_FINANCE_UPDATABLE_KEYS = [
  "courseCode", "title", "durationHours", "periodShamsi", "location",
  "instructorId", "instructorUid", "instructorName", "instructorSignatureBase64",
  "minPassingScore", "maxAbsences", "validMonths", "requirePaymentForCert",
  "totalSessions", "sessionDates", "attendees", "courseExpenses", "instructorFee",
  "templateStyle", "certLayoutJson", "examDurationMinutes", "examQuestions", "sharedExamToken",
  "status", "clientId", "clientName", "invoiceNo", "invoiceStage", "pfUntilShamsi",
  "invoiceDateShamsi", "invoiceDueShamsi", "poNumber", "paymentTerms", "financialNote",
  "lineItems", "discount", "subTotal", "netAmount", "vatAmount", "paidAmount", "payments",
  "courseInvoices", "contractId", "contractCode", "contractTitle"
];

const actions = {
  toast,

  // ---- Workspace Settings, Seal Studio & Backup ----
  async saveSealLayouts(jsonStr) {
    const clean = String(jsonStr || "").slice(0, 16000);
    await updateDoc(doc(db, "workspaces", state.workspace.id), {
      invoiceLayoutJson: clean,
      updatedAt: serverTimestamp()
    });
    state.workspace.invoiceLayoutJson = clean;
    toast("تنظیمات محل مهر و امضا ذخیره شد و در خروجی‌های PDF اعمال می‌شود ✓");
  },

  async saveReportSidebarLogos(logos) {
    const clean = (Array.isArray(logos) ? logos : [])
      .map((s) => String(s || "").trim())
      .filter((s) => s.length > 0 && s.length <= 40000)
      .slice(0, 12);
    await updateDoc(doc(db, "workspaces", state.workspace.id), {
      reportSidebarLogos: clean,
      updatedAt: serverTimestamp()
    });
    state.workspace.reportSidebarLogos = clean;
    toast(clean.length ? "لوگوهای کادر سمت راست گواهینامه ذخیره شد ✓" : "لوگوهای کادر گواهینامه پاک شد ✓");
  },

  async updateWorkspaceAdmin(fields) {
    const clean = pickKeys(fields || {}, WS_ADMIN_UPDATABLE_KEYS);
    if (clean.certNextSeq !== undefined) {
      clean.certNextSeq = Math.max(1, Math.min(10000000, Math.floor(Number(clean.certNextSeq) || 1001)));
    }
    if (clean.vatPercent !== undefined) {
      clean.vatPercent = Math.max(0, Math.min(100, Number(clean.vatPercent) || 0));
    }
    if (clean.defaultCommPercent !== undefined) {
      clean.defaultCommPercent = Math.max(0, Math.min(100, Number(clean.defaultCommPercent) || 0));
    }
    if (clean.certPrefix !== undefined) {
      clean.certPrefix = String(clean.certPrefix || "PIP").trim().slice(0, 30) || "PIP";
    }
    if (clean.lockDateShamsi !== undefined) {
      clean.lockDateShamsi = String(clean.lockDateShamsi || "").trim().slice(0, 20);
    }
    if (clean.examPortalBaseUrl !== undefined) {
      clean.examPortalBaseUrl = String(clean.examPortalBaseUrl || "").trim().slice(0, 300);
    }
    if (clean.defaultCertLayoutJson !== undefined) {
      clean.defaultCertLayoutJson = String(clean.defaultCertLayoutJson || "").slice(0, 16000);
    }
    if (clean.invoiceLayoutJson !== undefined) {
      clean.invoiceLayoutJson = String(clean.invoiceLayoutJson || "").slice(0, 16000);
    }
    if (clean.stampImageBase64 !== undefined) {
      clean.stampImageBase64 = String(clean.stampImageBase64 || "").slice(0, 250000);
    }
    if (clean.directorSignatureBase64 !== undefined) {
      clean.directorSignatureBase64 = String(clean.directorSignatureBase64 || "").slice(0, 250000);
    }
    if (clean.techDirectorSignatureBase64 !== undefined) {
      clean.techDirectorSignatureBase64 = String(clean.techDirectorSignatureBase64 || "").slice(0, 250000);
    }
    if (clean.inspectionLicenseImageBase64 !== undefined) {
      clean.inspectionLicenseImageBase64 = String(clean.inspectionLicenseImageBase64 || "").slice(0, 250000);
    }
    if (clean.includeLicenseInInspectionReport !== undefined) {
      clean.includeLicenseInInspectionReport = Boolean(clean.includeLicenseInInspectionReport);
    }
    await updateDoc(doc(db, "workspaces", state.workspace.id), {
      ...stripUndefined(clean),
      updatedAt: serverTimestamp()
    });
    Object.assign(state.workspace, clean);
    toast("تنظیمات شرکت با موفقیت ذخیره شد ✓");
  },

  async setLockDate(dateStr) {
    const clean = toLatinDigits(String(dateStr || "")).trim().slice(0, 20);
    await actions.updateWorkspaceAdmin({ lockDateShamsi: clean });
    toast(clean ? `دوره مالی تا ${toPersianDigits(clean)} قفل شد.` : "قفل دوره مالی باز شد.");
  },

  exportJsonBackup() {
    const payload = {
      exportedAt: new Date().toISOString(),
      exportedAtShamsi: todayShamsi(),
      workspace: state.workspace,
      clients: state.clients,
      staff: state.staff,
      services: state.services,
      equipment: state.equipment,
      cases: state.cases,
      courses: state.courses,
      nonConformities: state.nonConformities,
      pettyCash: state.pettyCash,
      contracts: state.contracts,
      officeLetters: state.officeLetters,
      leaveRequests: state.leaveRequests,
      meetingMinutes: state.meetingMinutes,
      officeTasks: state.officeTasks,
      payrollRuns: state.payrollRuns,
      journals: state.journals,
      cheques: state.cheques,
      suppliers: state.suppliers,
      purchases: state.purchases,
      bankAccounts: state.bankAccounts,
      staffLoans: state.staffLoans,
      fixedAssets: state.fixedAssets,
      tafziliParties: state.tafziliParties
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `parham-backup-${todayShamsi().replace(/\//g, "-")}.json`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    toast("فایل پشتیبان JSON دانلود شد ✓");
  },

  // ---- Cases ----
  async createCase(c) {
    const ws = state.workspace;
    const id = newDocId("case");
    await setDoc(doc(db, "workspaces", ws.id, "cases", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      caseNo: (c.caseNo || nextCaseNo(state.cases)).slice(0, 60),
      clientId: c.clientId,
      clientName: String(c.clientName || "").slice(0, 200),
      serviceCode: String(c.serviceCode || "").slice(0, 64),
      serviceName: c.serviceName || c.serviceCode,
      costCenter: c.costCenter || "INSPECTION",
      stage: Number.isInteger(c.stage) ? c.stage : 0,
      dateShamsi: (c.dateShamsi || todayShamsi()).slice(0, 20),
      timeStr: nowTimeStr(),
      pfUntilShamsi: addMonthsShamsi(todayShamsi(), 1),
      invoiceDateShamsi: "",
      invoiceDueShamsi: "",
      poNumber: "",
      paymentTerms: "",
      financialNote: "",
      description: c.description || "",
      lineItems: (c.lineItems || []).slice(0, 100),
      discount: Number(c.discount) || 0,
      subTotal: Number(c.subTotal) || 0,
      netAmount: Number(c.netAmount) || 0,
      vatAmount: Number(c.vatAmount) || 0,
      paidAmount: 0,
      payments: [],
      expertId: c.expertId || "",
      expertUid: c.expertUid || "",
      expertName: c.expertName || "",
      projectAddress: String(c.projectAddress || "").slice(0, 500),
      kind: "",
      equipTypeFilter: "",
      equipmentId: "",
      specs: c.specs || {},
      instrumentIds: c.instrumentIds || [],
      testResults: (c.testResults || []).slice(0, 200),
      projectPlanImageBase64: String(c.projectPlanImageBase64 || "").slice(0, 250000),
      projectPlanTitle: String(c.projectPlanTitle || "").trim().slice(0, 240),
      includeProjectPlanInReport: c.includeProjectPlanInReport !== false,
      includeCompanyLicenseInReport: c.includeCompanyLicenseInReport !== false,
      renewed: false,
      contractId: c.contractId || "",
      contractCode: c.contractCode || "",
      contractTitle: c.contractTitle || "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`پرونده ${c.caseNo} ثبت شد.`);
  },

  async updateCaseField(caseId, payload, originalCase) {
    const ws = state.workspace;
    const perm = state.perm;
    if (!perm.canEditCaseField && !perm.canEditCaseFinance) {
      throw new Error("شما مجوز ثبت نتایج فنی یا ویرایش این پرونده را ندارید.");
    }
    const cleanPayload = { ...(payload || {}) };
    const normalizedTests = Array.isArray(cleanPayload.testResults)
      ? cleanPayload.testResults.slice(0, 200).map((tr) => {
          const cleanLabel = canonicalTestLabel(tr?.label || "");
          const op = String(tr?.operator || "").trim();
          const isManual = op.toLowerCase() === "manual";
          if (isManual) {
            const rawManual = tr?.manualResult !== undefined ? tr.manualResult : tr?.value;
            const cleanManual = normalizeManualResult(rawManual);
            const ev = evaluateTestItem({ ...tr, label: cleanLabel, operator: "manual", manualResult: cleanManual, value: cleanManual });
            return {
              ...tr,
              label: cleanLabel,
              operator: op || "manual",
              measured: "",
              manualResult: cleanManual,
              value: cleanManual,
              status: ev.status === "PASS" || ev.status === "FAIL" || ev.status === "NA" ? ev.status : ""
            };
          }
          const cleanMeasured = String(tr?.measured ?? tr?.value ?? "").trim();
          const ev = evaluateTestItem({ ...tr, label: cleanLabel, operator: op, measured: cleanMeasured, value: cleanMeasured });
          return {
            ...tr,
            label: cleanLabel,
            measured: cleanMeasured,
            value: cleanMeasured,
            manualResult: "",
            status: ev.status === "PASS" || ev.status === "FAIL" ? ev.status : ""
          };
        })
      : [];
    if (Array.isArray(cleanPayload.testResults)) {
      cleanPayload.testResults = normalizedTests;
    }

    const normalizedChecks = {};
    if (cleanPayload.checklistAnswers && typeof cleanPayload.checklistAnswers === "object") {
      Object.entries(cleanPayload.checklistAnswers).forEach(([k, v]) => {
        const norm = normalizeChecklistAnswer(v);
        if (norm) normalizedChecks[k] = norm;
      });
      cleanPayload.checklistAnswers = normalizedChecks;
    }

    if (cleanPayload.overallResult !== "مشروط به رفع نقص" && cleanPayload.overallResult !== "CONDITIONAL") {
      cleanPayload.overallResult =
        computeCaseOverallResult(normalizedTests, normalizedChecks) ||
        (cleanPayload.overallResult === "PASS"
          ? "تأیید و منطبق با استاندارد"
          : cleanPayload.overallResult === "FAIL"
            ? "عدم انطباق / نیازمند اصلاح"
            : String(cleanPayload.overallResult || ""));
    } else {
      cleanPayload.overallResult = "مشروط به رفع نقص";
    }
    if (cleanPayload.projectPlanImageBase64 !== undefined) {
      cleanPayload.projectPlanImageBase64 = String(cleanPayload.projectPlanImageBase64 || "").slice(0, 250000);
    }
    if (cleanPayload.projectPlanTitle !== undefined) {
      cleanPayload.projectPlanTitle = String(cleanPayload.projectPlanTitle || "").trim().slice(0, 240);
    }
    if (cleanPayload.includeProjectPlanInReport !== undefined) {
      cleanPayload.includeProjectPlanInReport = Boolean(cleanPayload.includeProjectPlanInReport);
    }
    if (cleanPayload.includeCompanyLicenseInReport !== undefined) {
      cleanPayload.includeCompanyLicenseInReport = Boolean(cleanPayload.includeCompanyLicenseInReport);
    }

    const allowedStage = Number(originalCase.stage) < 3 ? 3 : Number(originalCase.stage);
    let updatePayload;
    if (perm.canEditCaseFinance && perm.canEditCaseField) {
      updatePayload = {
        ...pickKeys(cleanPayload, CASE_FINANCE_UPDATABLE_KEYS),
        updatedAt: serverTimestamp()
      };
    } else if (perm.canEditCaseField) {
      updatePayload = {
        stage: allowedStage,
        ...pickKeys(cleanPayload, CASE_INSPECTOR_UPDATABLE_KEYS),
        updatedAt: serverTimestamp()
      };
    } else {
      throw new Error("برای ثبت نتایج میدانی و فنی پرونده، دسترسی «ثبت نتایج فنی و چک‌لیست بازرسی» لازم است.");
    }
    await updateDoc(doc(db, "workspaces", ws.id, "cases", caseId), stripUndefined(updatePayload));

    // Bidirectional NC reconciliation (matches Android MainAppViewModel.saveFieldInspection)
    if (perm.canEditCaseField || perm.canContractOps) {
      try {
        const today = todayShamsi();
        const due = addDaysShamsi(today, 14);
        const inspectorAuthor = originalCase?.expertName || state.userProfile?.name || "بازرس";
        const equipmentId = String(cleanPayload.equipmentId || originalCase?.equipmentId || "");
        const existingNcs = (state.nonConformities || []).filter((n) => n.caseId === caseId);
        const failedTests = normalizedTests.filter((t) => evaluateTestItem(t).status === "FAIL");
        const failedTestMap = new Map(failedTests.map((t) => [testNcSourceKey(t), t]));
        const testSourceKeySet = new Set(normalizedTests.map((t) => testNcSourceKey(t)));
        const checkNotes = cleanPayload.checklistNotes || originalCase?.checklistNotes || {};
        const nonCompliantEntries = Object.entries(normalizedChecks).filter(([, v]) => v === "نامنطبق");

        for (const tr of failedTests) {
          const srcKey = testNcSourceKey(tr);
          const idSuffix = String(tr.identifier || "").trim() ? ` (شناسه تجهیز: ${String(tr.identifier).trim()})` : "";
          const desc = String(tr.operator || "").trim().toLowerCase() === "manual"
            ? `نتیجه آزمون چشمی/عملکردی «${tr.label}»${idSuffix} به صورت «مردود» ثبت شده است.`
            : `مقدار ثبت‌شده (${tr.measured} ${tr.unit || ""})${idSuffix} خارج از حد مجاز (${tr.operator} ${tr.limit}) است.`;
          const existing = existingNcs.find((n) => n.source === srcKey);
          if (!existing) {
            const ncId = newDocId("nc");
            await setDoc(doc(db, "workspaces", ws.id, "nonConformities", ncId), {
              workspaceId: ws.id,
              memberUids: memberUidsOf(ws),
              createdByUid: state.uid,
              caseId,
              caseNo: String(originalCase?.caseNo || "").slice(0, 60),
              clientName: String(originalCase?.clientName || "").slice(0, 200),
              equipmentId: equipmentId.slice(0, 128),
              source: srcKey,
              description: desc.slice(0, 1000),
              dueDateShamsi: due,
              status: "OPEN",
              logs: [{ dateShamsi: today, authorName: inspectorAuthor, note: "ثبت خودکار هنگام بازرسی میدانی" }],
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp()
            });
          } else if (existing.status === "CLOSED") {
            const logs = [...(Array.isArray(existing.logs) ? existing.logs : []), {
              dateShamsi: today,
              authorName: inspectorAuthor,
              note: "بازگشایی خودکار پس از تکرار مغایرت در گزارش بازرسی"
            }].slice(-100);
            await updateDoc(doc(db, "workspaces", ws.id, "nonConformities", existing.id), {
              status: "OPEN",
              note: desc.slice(0, 500),
              dueDateShamsi: existing.dueDateShamsi || due,
              logs,
              updatedAt: serverTimestamp()
            });
          }
        }

        for (const [key] of nonCompliantEntries) {
          const src = `بند چک‌لیست ${key}`.slice(0, 160);
          const desc = String(checkNotes[key] || "").trim() || "عدم انطباق ثبت‌شده در چک‌لیست";
          const existing = existingNcs.find((n) => n.source === src);
          if (!existing) {
            const ncId = newDocId("nc");
            await setDoc(doc(db, "workspaces", ws.id, "nonConformities", ncId), {
              workspaceId: ws.id,
              memberUids: memberUidsOf(ws),
              createdByUid: state.uid,
              caseId,
              caseNo: String(originalCase?.caseNo || "").slice(0, 60),
              clientName: String(originalCase?.clientName || "").slice(0, 200),
              equipmentId: equipmentId.slice(0, 128),
              source: src,
              description: desc.slice(0, 1000),
              dueDateShamsi: due,
              status: "OPEN",
              logs: [{ dateShamsi: today, authorName: inspectorAuthor, note: "ثبت خودکار از چک‌لیست" }],
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp()
            });
          } else if (existing.status === "CLOSED") {
            const logs = [...(Array.isArray(existing.logs) ? existing.logs : []), {
              dateShamsi: today,
              authorName: inspectorAuthor,
              note: "بازگشایی خودکار پس از ثبت مجدد عدم انطباق در چک‌لیست"
            }].slice(-100);
            await updateDoc(doc(db, "workspaces", ws.id, "nonConformities", existing.id), {
              status: "OPEN",
              note: desc.slice(0, 500),
              dueDateShamsi: existing.dueDateShamsi || due,
              logs,
              updatedAt: serverTimestamp()
            });
          }
        }

        for (const nc of existingNcs.filter((n) => n.status !== "CLOSED")) {
          const isReconciledTest = testSourceKeySet.has(nc.source) && !failedTestMap.has(nc.source);
          const checkCode = String(nc.source || "").startsWith("بند چک‌لیست ")
            ? String(nc.source).slice("بند چک‌لیست ".length).trim()
            : null;
          const isReconciledCheck = checkCode != null && normalizedChecks[checkCode] !== "نامنطبق";
          if (isReconciledTest || isReconciledCheck) {
            const autoFixNote = String(nc.fixNote || "").trim() || `رفع عدم انطباق تأییدشده در گزارش بازرسی میدانی (${today})`;
            const logs = [...(Array.isArray(nc.logs) ? nc.logs : []), {
              dateShamsi: today,
              authorName: inspectorAuthor,
              note: "بسته‌شدن خودکار پس از رفع نقص در گزارش بازرسی"
            }].slice(-100);
            await updateDoc(doc(db, "workspaces", ws.id, "nonConformities", nc.id), {
              status: "CLOSED",
              fixNote: autoFixNote.slice(0, 500),
              logs,
              updatedAt: serverTimestamp()
            });
          }
        }
      } catch (ncErr) {
        console.warn("NC auto-sync warning:", ncErr);
      }
    }
  },

  async updateCaseFinance(caseId, fields) {
    const perm = state.perm;
    if (!perm.canEditCaseFinance) {
      throw new Error("شما مجوز ویرایش مالی یا صدور گواهینامه پرونده را ندارید.");
    }
    const allowedKeys = perm.canEditCaseField ? CASE_FINANCE_UPDATABLE_KEYS : CASE_FINANCE_ONLY_KEYS;
    const clean = pickKeys(fields || {}, allowedKeys);
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId), {
      ...stripUndefined(clean),
      updatedAt: serverTimestamp()
    });
    toast("اطلاعات پرونده به‌روزرسانی شد.");
  },

  async addCaseExpense(caseItem, title, amount, dateShamsi = "") {
    const perm = state.perm;
    if (!perm.canEditCaseFinance) {
      throw new Error("ثبت هزینه پروژه نیازمند دسترسی امور مالی پرونده‌ها است.");
    }
    const cleanTitle = String(title || "").trim().slice(0, 200);
    const cleanAmt = Math.max(0, Number(amount) || 0);
    if (!cleanTitle || cleanAmt <= 0) {
      throw new Error("شرح و مبلغ معتبر برای هزینه پروژه وارد کنید.");
    }
    const expDate = String(dateShamsi || "").trim() || todayShamsi();
    if (perm.canAccessAccounting) ensurePeriodUnlocked(expDate);
    const ws = state.workspace;
    const liveCase = (state.cases || []).find((c) => c.id === caseItem.id) || caseItem;
    const existingList = Array.isArray(liveCase.caseExpenses) ? [...liveCase.caseExpenses] : [];
    const baseList = existingList.length === 0 && (Number(liveCase.fieldExpenseAmount) || 0) > 0
      ? [{
          id: "cexp_legacy",
          title: "هزینه میدانی ثبت‌شده قبلی",
          amount: Number(liveCase.fieldExpenseAmount),
          dateShamsi: liveCase.visitDateShamsi || expDate
        }]
      : existingList;
    const nextEx = [
      ...baseList,
      { id: newDocId("cexp"), title: cleanTitle, amount: cleanAmt, dateShamsi: expDate }
    ].slice(0, 100);
    const nextTotal = nextEx.reduce((s, e) => s + Math.max(0, Number(e.amount) || 0), 0);
    await updateDoc(doc(db, "workspaces", ws.id, "cases", liveCase.id), {
      caseExpenses: nextEx,
      fieldExpenseAmount: nextTotal,
      updatedAt: serverTimestamp()
    });
    if (perm.canAccessAccounting) {
      const matchedCt = (state.contracts || []).find((ct) => ct.id === liveCase.contractId);
      await actions.postJournalEntry({
        dateShamsi: expDate,
        memo: `هزینه پروژه پرونده ${liveCase.caseNo}: ${cleanTitle}`,
        costCenter: liveCase.contractId ? (matchedCt?.costCenter || liveCase.costCenter || "INSPECTION") : (liveCase.costCenter || "INSPECTION"),
        lines: [
          { accountCode: "5300", debit: cleanAmt, credit: 0, description: cleanTitle },
          { accountCode: "1100", debit: 0, credit: cleanAmt, description: `پرداخت از بانک/صندوق (${liveCase.caseNo})` }
        ],
        refNo: liveCase.caseNo,
        contractId: liveCase.contractId || "",
        contractCode: liveCase.contractCode || ""
      });
    }
    caseItem.caseExpenses = nextEx;
    caseItem.fieldExpenseAmount = nextTotal;
    toast("هزینه پروژه در پرونده ثبت شد.");
    return nextEx;
  },

  async removeCaseExpense(caseItem, index) {
    const perm = state.perm;
    if (!perm.canEditCaseFinance) {
      throw new Error("حذف هزینه پروژه نیازمند دسترسی امور مالی پرونده‌ها است.");
    }
    const ws = state.workspace;
    const liveCase = (state.cases || []).find((c) => c.id === caseItem.id) || caseItem;
    const existingList = Array.isArray(liveCase.caseExpenses) ? [...liveCase.caseExpenses] : [];
    const target = existingList[index];
    if (!target) return existingList;
    const targetAmt = Math.max(0, Number(target.amount) || 0);
    const today = todayShamsi();
    if (perm.canAccessAccounting && targetAmt > 0) ensurePeriodUnlocked(today);
    const nextEx = existingList.filter((_, i) => i !== index);
    const nextTotal = nextEx.reduce((s, e) => s + Math.max(0, Number(e.amount) || 0), 0);
    await updateDoc(doc(db, "workspaces", ws.id, "cases", liveCase.id), {
      caseExpenses: nextEx,
      fieldExpenseAmount: nextTotal,
      updatedAt: serverTimestamp()
    });
    if (perm.canAccessAccounting && targetAmt > 0) {
      const matchedCt = (state.contracts || []).find((ct) => ct.id === liveCase.contractId);
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `برگشت/حذف هزینه پروژه پرونده ${liveCase.caseNo}: ${target.title}`,
        costCenter: liveCase.contractId ? (matchedCt?.costCenter || liveCase.costCenter || "INSPECTION") : (liveCase.costCenter || "INSPECTION"),
        lines: [
          { accountCode: "1100", debit: targetAmt, credit: 0, description: `برگشت هزینه ${liveCase.caseNo}` },
          { accountCode: "5300", debit: 0, credit: targetAmt, description: target.title || "هزینه پروژه" }
        ],
        refNo: liveCase.caseNo,
        contractId: liveCase.contractId || "",
        contractCode: liveCase.contractCode || ""
      });
    }
    caseItem.caseExpenses = nextEx;
    caseItem.fieldExpenseAmount = nextTotal;
    toast("هزینه پروژه حذف شد.");
    return nextEx;
  },

  async updateCaseCommission(caseItem, newCommission) {
    const perm = state.perm;
    if (!perm.canEditCaseFinance) {
      throw new Error("ویرایش کارمزد کارشناس نیازمند دسترسی امور مالی پرونده‌ها است.");
    }
    const cleanComm = Math.max(0, Number(newCommission) || 0);
    const ws = state.workspace;
    const liveCase = (state.cases || []).find((c) => c.id === caseItem.id) || caseItem;
    const oldComm = Math.max(0, Number(liveCase.commissionAmount) || 0);
    const today = todayShamsi();
    const hasAccrual = (state.journals || []).some(
      (j) => !j.voided && j.refNo === liveCase.caseNo && (j.lines || []).some((l) => l.accountCode === "2100" || l.accountCode === "5100")
    );
    if (perm.canAccessAccounting && (hasAccrual || Number(liveCase.stage) >= 4)) {
      ensurePeriodUnlocked(today);
    }
    await updateDoc(doc(db, "workspaces", ws.id, "cases", liveCase.id), {
      commissionAmount: cleanComm,
      updatedAt: serverTimestamp()
    });
    if (perm.canAccessAccounting) {
      const matchedCt = (state.contracts || []).find((ct) => ct.id === liveCase.contractId);
      const cc = liveCase.contractId ? (matchedCt?.costCenter || liveCase.costCenter || "INSPECTION") : (liveCase.costCenter || "INSPECTION");
      const staffTaf = liveCase.expertId
        ? { tafziliId: liveCase.expertId, tafziliType: "STAFF", tafziliName: liveCase.expertName || "" }
        : {};
      if (!hasAccrual && Number(liveCase.stage) >= 4 && cleanComm > 0) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `شناسایی کارمزد کارشناس (${liveCase.expertName || ""}) بابت ${liveCase.caseNo}`,
          costCenter: cc,
          lines: [
            { accountCode: "5100", debit: cleanComm, credit: 0, description: "هزینه کارمزد", ...staffTaf },
            { accountCode: "2100", debit: 0, credit: cleanComm, description: liveCase.expertName || "کارشناس", ...staffTaf }
          ],
          refNo: liveCase.caseNo,
          staffId: liveCase.expertId || "",
          contractId: liveCase.contractId || "",
          contractCode: liveCase.contractCode || ""
        });
      } else if (hasAccrual) {
        const delta = cleanComm - oldComm;
        if (delta > 0.5) {
          await actions.postJournalEntry({
            dateShamsi: today,
            memo: `تعدیل افزایشی کارمزد کارشناس (${liveCase.expertName || ""}) بابت ${liveCase.caseNo}`,
            costCenter: cc,
            lines: [
              { accountCode: "5100", debit: delta, credit: 0, description: "تعدیل هزینه کارمزد", ...staffTaf },
              { accountCode: "2100", debit: 0, credit: delta, description: liveCase.expertName || "کارشناس", ...staffTaf }
            ],
            refNo: liveCase.caseNo,
            staffId: liveCase.expertId || "",
            contractId: liveCase.contractId || "",
            contractCode: liveCase.contractCode || ""
          });
        } else if (delta < -0.5) {
          const absDelta = -delta;
          await actions.postJournalEntry({
            dateShamsi: today,
            memo: `تعدیل کاهشی کارمزد کارشناس (${liveCase.expertName || ""}) بابت ${liveCase.caseNo}`,
            costCenter: cc,
            lines: [
              { accountCode: "2100", debit: absDelta, credit: 0, description: liveCase.expertName || "کارشناس", ...staffTaf },
              { accountCode: "5100", debit: 0, credit: absDelta, description: "تعدیل هزینه کارمزد", ...staffTaf }
            ],
            refNo: liveCase.caseNo,
            staffId: liveCase.expertId || "",
            contractId: liveCase.contractId || "",
            contractCode: liveCase.contractCode || ""
          });
        }
      }
    }
    caseItem.commissionAmount = cleanComm;
    toast("کارمزد کارشناس ذخیره و به‌روزرسانی شد.");
    return cleanComm;
  },

  async deleteCase(caseId) {
    const wsId = state.workspace.id;
    const uid = state.uid;
    try {
      const phSnap = await getDocs(query(collection(db, "workspaces", wsId, "cases", caseId, "photos"), where("memberUids", "array-contains", uid)));
      await Promise.all(phSnap.docs.map((d) => deleteDoc(d.ref)));
    } catch (_) {}
    try {
      const plSnap = await getDocs(query(collection(db, "workspaces", wsId, "cases", caseId, "projectPlans"), where("memberUids", "array-contains", uid)));
      await Promise.all(plSnap.docs.map((d) => deleteDoc(d.ref)));
    } catch (_) {}
    await deleteDoc(doc(db, "workspaces", wsId, "cases", caseId));
    toast("پرونده حذف شد.");
  },

  async renewCase(caseItem) {
    const newNo = nextCaseNo(state.cases);
    await actions.createCase({
      caseNo: newNo,
      dateShamsi: todayShamsi(),
      clientId: caseItem.clientId,
      clientName: caseItem.clientName,
      serviceCode: caseItem.serviceCode,
      serviceName: caseItem.serviceName,
      costCenter: caseItem.costCenter || "INSPECTION",
      lineItems: caseItem.lineItems || [],
      discount: Number(caseItem.discount) || 0,
      subTotal: Number(caseItem.subTotal) || Number(caseItem.netAmount) || 0,
      netAmount: Number(caseItem.netAmount) || 0,
      vatAmount: Number(caseItem.vatAmount) || 0,
      expertId: caseItem.expertId || "",
      expertUid: caseItem.expertUid || "",
      expertName: caseItem.expertName || "",
      projectAddress: caseItem.projectAddress || "",
      description: `تمدید سالانه پرونده ${caseItem.caseNo}`,
      specs: caseItem.specs || {},
      instrumentIds: caseItem.instrumentIds || [],
      testResults: (caseItem.testResults || []).map((t) => ({ ...t, value: "", measured: "", manualResult: "", status: "" })),
      contractId: caseItem.contractId || "",
      contractCode: caseItem.contractCode || "",
      contractTitle: caseItem.contractTitle || ""
    });
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseItem.id), {
      renewed: true,
      updatedAt: serverTimestamp()
    });
    toast(`پرونده تمدید با شماره ${newNo} ایجاد شد ✓`);
  },

  // ---- Accounting Journals ----
  async postJournalEntry({ dateShamsi, memo, costCenter, lines, refNo = "", staffId = "", contractId = "", contractCode = "", bankAccountId = "" }) {
    const d = dateShamsi || todayShamsi();
    ensurePeriodUnlocked(d);
    if (!isJournalBalanced(lines)) throw new Error("سند حسابداری تراز نیست.");
    const ws = state.workspace;
    const id = newDocId("je");
    const entryNo = nextJournalEntryNo(state.journals);
    const payload = {
      workspaceId: ws.id,
      financeUids: financeUidsOf(ws),
      createdByUid: state.uid,
      entryNo,
      dateShamsi: d.slice(0, 20),
      timeStr: nowTimeStr(),
      memo: String(memo || "سند حسابداری").slice(0, 400),
      refNo: String(refNo || "").slice(0, 80),
      costCenter: ["INSPECTION", "TRAINING", "CONTRACTING", "GENERAL"].includes(costCenter) ? costCenter : "GENERAL",
      staffId: String(staffId || "").slice(0, 128),
      supplierId: "",
      lines: lines.slice(0, 50).map((l) => {
        const cleanLine = {
          accountCode: String(l.accountCode || "").slice(0, 20),
          debit: Math.max(0, Number(l.debit) || 0),
          credit: Math.max(0, Number(l.credit) || 0),
          description: String(l.description || "").slice(0, 300)
        };
        if (l.tafziliId && String(l.tafziliId).trim()) {
          cleanLine.tafziliId = String(l.tafziliId).trim().slice(0, 128);
          if (l.tafziliType) cleanLine.tafziliType = String(l.tafziliType).trim().slice(0, 32);
          if (l.tafziliName) cleanLine.tafziliName = String(l.tafziliName).trim().slice(0, 200);
        }
        return cleanLine;
      }),
      voided: false,
      closingEntry: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (contractId) payload.contractId = String(contractId).slice(0, 128);
    if (contractCode) payload.contractCode = String(contractCode).slice(0, 60);
    if (bankAccountId) payload.bankAccountId = String(bankAccountId).slice(0, 128);
    await setDoc(doc(db, "workspaces", ws.id, "journalEntries", id), payload);
    toast(`سند حسابداری #${toPersianDigits(entryNo)} ثبت شد.`);
    return id;
  },

  async saveTafziliParty(party) {
    try {
      const ws = state.workspace;
      const isEdit = !!(party && party.id);
      const id = isEdit ? party.id : newDocId("taf");
      const name = String(party?.name || "").trim().slice(0, 200);
      if (!name) return toast("نام شخص تفصیلی الزامی است.");
      const allowedTypes = ["PARTNER", "CLIENT", "SUPPLIER", "STAFF", "OTHER"];
      const partyType = allowedTypes.includes(party?.partyType) ? party.partyType : "OTHER";
      const payload = {
        workspaceId: ws.id,
        financeUids: financeUidsOf(ws),
        createdByUid: state.uid,
        partyType,
        code: String(party?.code || "").trim().slice(0, 40),
        name,
        personType: party?.personType === "LEGAL" ? "LEGAL" : "NATURAL",
        nid: toLatinDigits(String(party?.nid || "")).trim().slice(0, 40),
        eco: toLatinDigits(String(party?.eco || "")).trim().slice(0, 40),
        phone: toLatinDigits(String(party?.phone || "")).trim().slice(0, 60),
        bankAccount: String(party?.bankAccount || "").trim().slice(0, 80),
        note: String(party?.note || "").trim().slice(0, 400),
        active: party?.active !== false,
        updatedAt: serverTimestamp()
      };
      if (isEdit) {
        await updateDoc(doc(db, "workspaces", ws.id, "tafziliParties", id), payload);
      } else {
        await setDoc(doc(db, "workspaces", ws.id, "tafziliParties", id), {
          ...payload,
          createdAt: serverTimestamp()
        });
      }
      toast(`طرف حساب تفصیلی «${name}» ذخیره شد ✓`);
    } catch (e) {
      toast(e.message);
    }
  },

  async deleteTafziliParty(partyId) {
    try {
      await deleteDoc(doc(db, "workspaces", state.workspace.id, "tafziliParties", partyId));
      toast("طرف حساب تفصیلی حذف شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async postTafziliOpeningBalances(dateShamsi, memo, items) {
    try {
      const lines = buildOpeningBalanceJournalLines(items);
      if (lines.length < 2) return toast("حداقل یک ردیف معتبر وارد کنید.");
      await actions.postJournalEntry({
        dateShamsi: dateShamsi || todayShamsi(),
        memo: String(memo || "سند مانده افتتاحیه اشخاص و تفصیلی شناور").trim(),
        costCenter: "GENERAL",
        lines,
        refNo: "OPEN-TAF"
      });
      toast("سند مانده افتتاحیه اشخاص (در مقابل حساب ۳۴۰۰) ثبت شد ✓");
    } catch (e) {
      toast(e.message);
    }
  },

  async saveFiscalConfig(cfg) {
    const cleanJson = serializeFiscalConfig(cfg);
    const upd = {
      fiscalConfigJson: cleanJson,
      updatedAt: serverTimestamp()
    };
    if (state.perm.isAdmin && cfg?.vatPercent !== undefined) {
      upd.vatPercent = Math.max(0, Math.min(100, Number(cfg.vatPercent) || 0));
    }
    await updateDoc(doc(db, "workspaces", state.workspace.id), upd);
    state.workspace.fiscalConfigJson = cleanJson;
    if (upd.vatPercent !== undefined) state.workspace.vatPercent = upd.vatPercent;
    toast("تنظیمات سال مالی، مالیات و بیمه ذخیره شد ✓");
  },

  async saveBankAccount(b) {
    const ws = state.workspace;
    const isEdit = !!(b && b.id);
    const id = isEdit ? b.id : newDocId("bank");
    const payload = {
      financeUids: financeUidsOf(ws),
      accountCode: toLatinDigits(String(b.accountCode || "1101")).trim().slice(0, 20),
      bankName: String(b.bankName || "").trim().slice(0, 160),
      branchName: String(b.branchName || "").trim().slice(0, 120),
      branchCode: toLatinDigits(String(b.branchCode || "")).trim().slice(0, 40),
      accountNumber: toLatinDigits(String(b.accountNumber || "")).trim().slice(0, 60),
      sheba: toLatinDigits(String(b.sheba || "")).trim().slice(0, 40),
      cardNumber: toLatinDigits(String(b.cardNumber || "")).trim().slice(0, 40),
      openingBalance: Math.max(0, Number(b.openingBalance) || 0),
      posTerminal: Boolean(b.posTerminal),
      active: b.active !== false,
      updatedAt: serverTimestamp()
    };
    if (isEdit) {
      await updateDoc(doc(db, "workspaces", ws.id, "bankAccounts", id), payload);
      toast(`حساب بانکی «${payload.bankName}» به‌روزرسانی شد ✓`);
    } else {
      await setDoc(doc(db, "workspaces", ws.id, "bankAccounts", id), {
        workspaceId: ws.id,
        createdByUid: state.uid,
        ...payload,
        createdAt: serverTimestamp()
      });
      toast(`حساب بانکی «${payload.bankName}» ثبت شد ✓`);
    }
  },

  async deleteBankAccount(id) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "bankAccounts", id));
    toast("حساب بانکی حذف شد.");
  },

  async saveFixedAsset(a) {
    try {
      const ws = state.workspace;
      const isEdit = !!(a && a.id);
      const id = isEdit ? a.id : newDocId("ast");
      const purchaseDateShamsi = toLatinDigits(String(a.purchaseDateShamsi || todayShamsi())).trim().slice(0, 20);
      const costCenter = ["INSPECTION", "TRAINING", "CONTRACTING", "GENERAL"].includes(a.costCenter) ? a.costCenter : "GENERAL";
      const purchaseCost = Math.max(0, Number(a.purchaseCost) || 0);
      const payload = {
        financeUids: financeUidsOf(ws),
        assetTag: String(a.assetTag || "").trim().slice(0, 60),
        name: String(a.name || "").trim().slice(0, 200),
        categoryCode: String(a.categoryCode || "1700").trim().slice(0, 20),
        purchaseDateShamsi,
        purchaseCost,
        salvageValue: Math.max(0, Number(a.salvageValue) || 0),
        usefulLifeYears: Math.max(1, Math.min(100, Math.floor(Number(a.usefulLifeYears) || 5))),
        depreciationMethod: a.depreciationMethod === "DECLINING_BALANCE" ? "DECLINING_BALANCE" : "STRAIGHT_LINE",
        annualRatePercent: Math.max(0, Math.min(100, Number(a.annualRatePercent) || 20)),
        accumulatedDepreciation: Math.max(0, Number(a.accumulatedDepreciation) || 0),
        lastDepreciationYear: Math.max(0, Math.min(2000, Math.floor(Number(a.lastDepreciationYear) || 0))),
        costCenter,
        disposed: Boolean(a.disposed),
        disposedDateShamsi: String(a.disposedDateShamsi || "").slice(0, 20),
        disposalProceeds: Math.max(0, Number(a.disposalProceeds) || 0),
        note: String(a.note || "").trim().slice(0, 400),
        updatedAt: serverTimestamp()
      };
      if (isEdit) {
        await updateDoc(doc(db, "workspaces", ws.id, "fixedAssets", id), stripUndefined(payload));
        toast(`دارایی ثابت «${payload.name}» به‌روزرسانی شد ✓`);
      } else {
        if (a.postJournal && purchaseCost > 0) {
          await actions.postJournalEntry({
            dateShamsi: purchaseDateShamsi,
            memo: `خرید دارایی ثابت: ${payload.name} (${payload.assetTag || id})`,
            costCenter,
            lines: [
              { accountCode: "1700", debit: purchaseCost, credit: 0, description: payload.name },
              { accountCode: "1100", debit: 0, credit: purchaseCost, description: `پرداخت بابت خرید ${payload.name}` }
            ],
            refNo: payload.assetTag || id
          });
        }
        await setDoc(doc(db, "workspaces", ws.id, "fixedAssets", id), stripUndefined({
          workspaceId: ws.id,
          createdByUid: state.uid,
          ...payload,
          createdAt: serverTimestamp()
        }));
        toast(`دارایی ثابت «${payload.name}» ثبت شد ✓`);
      }
    } catch (e) {
      toast(e.message);
    }
  },

  async deleteFixedAsset(id) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "fixedAssets", id));
    toast("دارایی ثابت حذف شد.");
  },

  async postAnnualDepreciation(targetYear) {
    try {
      const y = Math.floor(Number(targetYear) || currentShamsiYear());
      const depDate = `${y}/12/29`;
      ensurePeriodUnlocked(depDate);
      const assets = state.fixedAssets || [];
      const lines = buildDepreciationJournalLines(assets, y);
      if (lines.length < 2) {
        return toast(`دارایی استهلاک‌پذیری برای سال ${toPersianDigits(y)} یافت نشد یا استهلاک این سال قبلاً ثبت شده است.`);
      }
      await actions.postJournalEntry({
        dateShamsi: depDate,
        memo: `ثبت هزینه استهلاک سالانه دارایی‌های ثابت ماده ۱۴۹ — سال ${toPersianDigits(y)}`,
        costCenter: "GENERAL",
        lines,
        refNo: `DEP-${y}`
      });
      for (const a of assets) {
        const amt = computeAssetAnnualDepreciation(a, y);
        if (amt > 0) {
          await updateDoc(doc(db, "workspaces", state.workspace.id, "fixedAssets", a.id), {
            accumulatedDepreciation: (Number(a.accumulatedDepreciation) || 0) + amt,
            lastDepreciationYear: y,
            updatedAt: serverTimestamp()
          });
        }
      }
      toast(`سند استهلاک سال ${toPersianDigits(y)} صادر و انباشته دارایی‌ها به‌روزرسانی شد ✓`);
    } catch (e) {
      toast(e.message);
    }
  },

  async saveStaffLoan(loan) {
    try {
      const ws = state.workspace;
      const isEdit = !!(loan && loan.id);
      const id = isEdit ? loan.id : newDocId("loan");
      if (isEdit) {
        const remainingAmount = Math.max(0, Number(loan.remainingAmount) || 0);
        await updateDoc(doc(db, "workspaces", ws.id, "staffLoans", id), {
          financeUids: financeUidsOf(ws),
          remainingAmount,
          installmentCount: Math.max(1, Math.min(120, Math.floor(Number(loan.installmentCount) || 1))),
          paidInstallments: Math.max(0, Math.min(120, Math.floor(Number(loan.paidInstallments) || 0))),
          monthlyInstallment: Math.max(0, Number(loan.monthlyInstallment) || 0),
          status: remainingAmount <= 0 ? "SETTLED" : "ACTIVE",
          note: String(loan.note || "").trim().slice(0, 400),
          updatedAt: serverTimestamp()
        });
        toast("وام پرسنلی به‌روزرسانی شد ✓");
      } else {
        const principalAmount = Math.max(0, Number(loan.principalAmount) || 0);
        const remainingAmount = Math.max(0, Number(loan.remainingAmount ?? principalAmount) || 0);
        const grantDateShamsi = toLatinDigits(String(loan.grantDateShamsi || todayShamsi())).trim().slice(0, 20);
        if (loan.postJournal && state.perm.canAccessAccounting) {
          const jLines = buildStaffLoanGrantJournalLines(loan, loan.bankAccountCode || "1100");
          if (jLines.length >= 2) {
            await actions.postJournalEntry({
              dateShamsi: grantDateShamsi,
              memo: `پرداخت وام پرسنلی به ${loan.staffName || ""}`,
              costCenter: "GENERAL",
              lines: jLines,
              refNo: `LOAN-${id}`,
              staffId: loan.staffId || "",
              bankAccountId: loan.bankAccountId || ""
            });
          }
        }
        await setDoc(doc(db, "workspaces", ws.id, "staffLoans", id), stripUndefined({
          workspaceId: ws.id,
          financeUids: financeUidsOf(ws),
          createdByUid: state.uid,
          staffId: loan.staffId,
          staffName: String(loan.staffName || "").slice(0, 160),
          grantDateShamsi,
          principalAmount,
          remainingAmount,
          installmentCount: Math.max(1, Math.min(120, Math.floor(Number(loan.installmentCount) || 12))),
          paidInstallments: Math.max(0, Math.min(120, Math.floor(Number(loan.paidInstallments) || 0))),
          monthlyInstallment: Math.max(0, Number(loan.monthlyInstallment) || 0),
          startPeriodLabel: String(loan.startPeriodLabel || "").slice(0, 20),
          bankAccountId: String(loan.bankAccountId || "").slice(0, 128),
          status: remainingAmount <= 0 ? "SETTLED" : "ACTIVE",
          note: String(loan.note || "").trim().slice(0, 400),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        }));
        toast(`وام پرسنلی «${loan.staffName}» ثبت شد ✓`);
      }
    } catch (e) {
      toast(e.message);
    }
  },

  async deleteStaffLoan(id) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "staffLoans", id));
    toast("وام پرسنلی حذف شد.");
  },

  async confirmCaseInvoice(caseItem) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const linkedContract = caseItem.contractId ? (state.contracts || []).find((ct) => ct.id === caseItem.contractId) : null;
      const resolvedCc = linkedContract?.costCenter || caseItem.costCenter || "INSPECTION";
      const lines = buildCaseInvoiceJournalLines(caseItem, resolvedCc);
      if (lines.length >= 2 && !hasActiveCaseInvoiceJournal(state.journals || [], caseItem)) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `تأیید و صدور فاکتور پرونده ${caseItem.caseNo} - ${caseItem.clientName}`,
          costCenter: resolvedCc,
          lines,
          refNo: caseItem.caseNo,
          contractId: caseItem.contractId || "",
          contractCode: caseItem.contractCode || ""
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseItem.id), {
        stage: Math.max(1, Number(caseItem.stage) || 1),
        invoiceDateShamsi: caseItem.invoiceDateShamsi || today,
        updatedAt: serverTimestamp()
      });
      toast("پیش‌فاکتور تأیید و فاکتور صادر شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async repairMissingCaseInvoiceJournals() {
    try {
      const missing = findCasesMissingInvoiceJournal(state.cases || [], state.journals || []);
      if (!missing.length) {
        const totalChecked = (state.cases || []).filter((c) => ((Number(c.stage) || 0) >= 1 || (Number(c.paidAmount) || 0) > 0) && ((Number(c.netAmount) || 0) + (Number(c.vatAmount) || 0) > 0)).length;
        toast(`همه ${toPersianDigits(totalChecked)} پرونده فعال/پرداخت‌شده دارای سند فاکتور در دفتر روزنامه هستند (اسناد قدیمی بدون تفصیلی به‌صورت خودکار متصل می‌شوند).`);
        return;
      }
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      let fixed = 0;
      let failed = 0;
      for (const c of missing) {
        try {
          const linkedContract = c.contractId ? (state.contracts || []).find((ct) => ct.id === c.contractId) : null;
          const resolvedCc = linkedContract?.costCenter || c.costCenter || "INSPECTION";
          const lines = buildCaseInvoiceJournalLines(c, resolvedCc);
          if (lines.length < 2) continue;
          const invDate = c.invoiceDateShamsi || c.dateShamsi || today;
          const effDate = state.workspace?.lockDateShamsi && invDate <= state.workspace.lockDateShamsi ? today : invDate;
          await actions.postJournalEntry({
            dateShamsi: effDate,
            memo: `صدور فاکتور پرونده ${c.caseNo} (${c.clientName || ""})`,
            costCenter: resolvedCc,
            lines,
            refNo: c.caseNo,
            contractId: c.contractId || "",
            contractCode: c.contractCode || ""
          });
          fixed++;
          if (!c.invoiceDateShamsi) {
            await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", c.id), {
              stage: Math.max(1, Number(c.stage) || 1),
              invoiceDateShamsi: effDate,
              updatedAt: serverTimestamp()
            });
          }
        } catch {
          failed++;
        }
      }
      toast(`${toPersianDigits(fixed)} سند فاکتور جامانده ثبت شد${failed ? ` (${toPersianDigits(failed)} مورد ناموفق)` : ""}.`);
    } catch (e) {
      toast(e.message);
    }
  },

  async recordCasePayment(caseItem, amount, method, refNo = "") {
    try {
      const payAmt = Number(amount) || 0;
      if (payAmt <= 0) {
        toast("مبلغ دریافتی باید بیشتر از صفر باشد.");
        return;
      }
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const linkedContract = caseItem.contractId ? (state.contracts || []).find((ct) => ct.id === caseItem.contractId) : null;
      const resolvedCc = linkedContract?.costCenter || caseItem.costCenter || "INSPECTION";
      const invoiceLines = buildCaseInvoiceJournalLines(caseItem, resolvedCc);
      let autoInvoiced = false;
      if (invoiceLines.length >= 2 && !hasActiveCaseInvoiceJournal(state.journals || [], caseItem)) {
        await actions.postJournalEntry({
          dateShamsi: caseItem.invoiceDateShamsi || caseItem.dateShamsi || today,
          memo: `تأیید و صدور فاکتور پرونده ${caseItem.caseNo} - ${caseItem.clientName}`,
          costCenter: resolvedCc,
          lines: invoiceLines,
          refNo: caseItem.caseNo,
          contractId: caseItem.contractId || "",
          contractCode: caseItem.contractCode || ""
        });
        autoInvoiced = true;
      }
      const cliTaf = caseItem.clientId
        ? { tafziliId: caseItem.clientId, tafziliType: "CLIENT", tafziliName: caseItem.clientName || "" }
        : {};
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `دریافت وجه پرونده ${caseItem.caseNo} (${method})`,
        costCenter: resolvedCc,
        lines: [
          { accountCode: "1100", debit: payAmt, credit: 0, description: `واریز به بانک بابت ${caseItem.caseNo}` },
          { accountCode: "1200", debit: 0, credit: payAmt, description: `تسویه بدهی ${caseItem.clientName}`, ...cliTaf }
        ],
        refNo: caseItem.caseNo,
        contractId: caseItem.contractId || "",
        contractCode: caseItem.contractCode || ""
      });
      const nextPaid = (Number(caseItem.paidAmount) || 0) + payAmt;
      const payments = [...(caseItem.payments || []), { amount: payAmt, dateShamsi: today, method, refNo: String(refNo || "").slice(0, 80) }];
      const patch = {
        paidAmount: nextPaid,
        payments,
        updatedAt: serverTimestamp()
      };
      if (autoInvoiced) {
        patch.stage = Math.max(1, Number(caseItem.stage) || 1);
        patch.invoiceDateShamsi = caseItem.invoiceDateShamsi || today;
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseItem.id), patch);
      toast(autoInvoiced ? "سند فاکتور جامانده و دریافت وجه با موفقیت ثبت شد." : "دریافت وجه و سند بانکی ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async upsertPublicCertificate(payload) {
    const code = normalizeCertDocId(payload.certCode);
    if (!code || code.length < 3) {
      throw new Error("کد گواهینامه برای ثبت استعلام آنلاین معتبر نیست.");
    }
    const certType = payload.certType === "TRAINING" ? "TRAINING" : "INSPECTION";
    const workspaceName = (String(payload.workspaceName || state.workspace?.name || "").trim() || "شرکت بازرسی فنی").slice(0, 160);
    const clientName = String(payload.clientName || "").trim().slice(0, 200);
    const holderName = (String(payload.holderName || "").trim() || clientName || "دارنده گواهینامه").slice(0, 200);
    const title = (String(payload.title || "").trim() || (certType === "TRAINING" ? "گواهینامه دوره آموزشی" : "گزارش بازرسی فنی و گواهی ایمنی")).slice(0, 240);
    const issuedDateShamsi = (String(payload.issuedDateShamsi || "").trim() || todayShamsi()).slice(0, 24);
    const validUntilShamsi = String(payload.validUntilShamsi || "").trim().slice(0, 24);
    const pubRef = doc(db, "publicCertificates", code);
    const existing = await getDoc(pubRef);
    const mutableFields = {
      certCode: code,
      certType,
      workspaceName,
      holderName,
      clientName,
      title,
      issuedDateShamsi,
      validUntilShamsi,
      scoreOrResult: String(payload.scoreOrResult || "").trim().slice(0, 120),
      durationOrRef: String(payload.durationOrRef || "").trim().slice(0, 120),
      revoked: Boolean(payload.revoked),
      updatedAt: serverTimestamp()
    };
    if (existing.exists()) {
      await updateDoc(pubRef, mutableFields);
    } else {
      await setDoc(pubRef, {
        ...mutableFields,
        workspaceId: state.workspace.id,
        createdByUid: state.uid,
        createdAt: serverTimestamp()
      });
    }
    return code;
  },

  async issueCaseCertificate(caseItem) {
    try {
      const ws = state.workspace;
      const seq = Number(ws.certNextSeq || 1001);
      const yearPrefix = ws.certIncludeYear ? `${currentShamsiYear()}-` : "";
      const rawCode = caseItem.trackingCode || `${ws.certPrefix || "PIP"}-${yearPrefix}${seq}`;
      const code = normalizeCertDocId(rawCode) || `PIP-${seq}`;
      const issued = caseItem.issuedDateShamsi || todayShamsi();
      const validUntil = caseItem.validUntilShamsi || addMonthsShamsi(issued, 12);

      await actions.upsertPublicCertificate({
        certCode: code,
        certType: "INSPECTION",
        workspaceName: ws.name,
        holderName: caseItem.clientName || caseItem.serviceName || "بازرسی فنی",
        clientName: caseItem.clientName || "",
        title: caseItem.serviceName || "بازرسی و ارزیابی ایمنی",
        issuedDateShamsi: issued,
        validUntilShamsi: validUntil,
        scoreOrResult: caseItem.overallResult === "PASS"
          ? "تأیید و منطبق با استاندارد"
          : caseItem.overallResult === "FAIL"
            ? "عدم انطباق / نیازمند اصلاح"
            : caseItem.overallResult === "CONDITIONAL"
              ? "مشروط به رفع نقص"
              : (caseItem.overallResult || "تأیید و منطبق با استاندارد"),
        durationOrRef: caseItem.caseNo ? `پرونده ${caseItem.caseNo}` : "",
        revoked: false
      });

      const exp = state.staff.find((s) => s.id === caseItem.expertId);
      const fieldExp = effectiveCaseFieldExpenses(caseItem);
      const autoComm = computeCommission(exp, caseItem.netAmount, fieldExp, caseItem.hoursWorked || 4, 0, ws.defaultCommPercent);
      const comm = (Number(caseItem.commissionAmount) || 0) > 0 ? Number(caseItem.commissionAmount) : autoComm;
      await updateDoc(doc(db, "workspaces", ws.id, "cases", caseItem.id), {
        stage: 4,
        trackingCode: code,
        issuedDateShamsi: issued,
        validUntilShamsi: validUntil,
        commissionAmount: comm,
        updatedAt: serverTimestamp()
      });
      const hasAccrual = (state.journals || []).some(
        (j) => !j.voided && j.refNo === caseItem.caseNo && (j.lines || []).some((l) => l.accountCode === "2100" || l.accountCode === "5100")
      );
      if (state.perm.canAccessAccounting && comm > 0 && !hasAccrual) {
        const staffTaf = caseItem.expertId
          ? { tafziliId: caseItem.expertId, tafziliType: "STAFF", tafziliName: caseItem.expertName || "" }
          : {};
        await actions.postJournalEntry({
          dateShamsi: todayShamsi(),
          memo: `شناسایی کارمزد کارشناس (${caseItem.expertName || ""}) بابت ${caseItem.caseNo}`,
          costCenter: caseItem.costCenter || "INSPECTION",
          lines: [
            { accountCode: "5100", debit: comm, credit: 0, description: "هزینه کارمزد", ...staffTaf },
            { accountCode: "2100", debit: 0, credit: comm, description: caseItem.expertName || "کارشناس", ...staffTaf }
          ],
          refNo: caseItem.caseNo,
          staffId: caseItem.expertId || "",
          contractId: caseItem.contractId || "",
          contractCode: caseItem.contractCode || ""
        }).catch(() => {});
      }
      if (!caseItem.trackingCode) {
        const nextSeq = Math.floor(seq) + 1;
        await updateDoc(doc(db, "workspaces", ws.id), {
          certNextSeq: nextSeq,
          updatedAt: serverTimestamp()
        });
        ws.certNextSeq = nextSeq;
      }
      toast(`گواهینامه QR با کد ${code} صادر و در استعلام آنلاین ثبت شد.`);
      return code;
    } catch (e) {
      toast(e.message);
      return null;
    }
  },

  async loadCasePhotos(caseId) {
    const q = query(
      collection(db, "workspaces", state.workspace.id, "cases", caseId, "photos"),
      where("memberUids", "array-contains", state.uid)
    );
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  },

  async addCasePhoto(caseId, ph) {
    const ws = state.workspace;
    const id = newDocId("ph");
    await setDoc(doc(db, "workspaces", ws.id, "cases", caseId, "photos", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      caseId,
      itemKey: ph.itemKey || "field",
      caption: (ph.caption || "").slice(0, 400),
      gpsCoords: (ph.gpsCoords || "").slice(0, 80),
      capturedAtShamsi: ph.capturedAtShamsi || todayShamsi(),
      localFilePath: "web-upload",
      thumbnailBase64: (ph.thumbnailBase64 || "").slice(0, 250000),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("عکس واترمارک‌دار در پرونده ذخیره شد.");
  },

  async updateCasePhotoCaption(caseId, photoId, caption) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId, "photos", photoId), {
      caption: String(caption || "").slice(0, 400),
      updatedAt: serverTimestamp()
    });
    toast("شرح تصویر ذخیره شد.");
  },

  async deleteCasePhoto(caseId, photoId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId, "photos", photoId));
    toast("تصویر حذف شد.");
  },

  async loadCaseProjectPlans(caseId) {
    const q = query(
      collection(db, "workspaces", state.workspace.id, "cases", caseId, "projectPlans"),
      where("memberUids", "array-contains", state.uid)
    );
    const snap = await getDocs(q);
    return snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0) || String(a.id || "").localeCompare(String(b.id || "")));
  },

  async addCaseProjectPlan(caseId, plan) {
    const ws = state.workspace;
    const id = newDocId("pln");
    await setDoc(doc(db, "workspaces", ws.id, "cases", caseId, "projectPlans", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      caseId,
      title: String(plan?.title || "نقشه / پلان پروژه").trim().slice(0, 240),
      imageBase64: String(plan?.imageBase64 || "").slice(0, 250000),
      sortOrder: Math.max(0, Math.floor(Number(plan?.sortOrder) || 0)),
      includeInReport: plan?.includeInReport !== false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    return id;
  },

  async updateCaseProjectPlan(caseId, planId, upd) {
    const payload = { updatedAt: serverTimestamp() };
    if (upd.title !== undefined) payload.title = String(upd.title || "").trim().slice(0, 240);
    if (upd.includeInReport !== undefined) payload.includeInReport = Boolean(upd.includeInReport);
    if (upd.sortOrder !== undefined) payload.sortOrder = Math.max(0, Math.floor(Number(upd.sortOrder) || 0));
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId, "projectPlans", planId), payload);
  },

  async deleteCaseProjectPlan(caseId, planId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId, "projectPlans", planId));
    toast("نقشه پروژه حذف شد.");
  },

  async addWorkspaceLicense(item) {
    const ws = state.workspace;
    const id = newDocId("lic");
    await setDoc(doc(db, "workspaces", ws.id, "inspectionLicenses", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      title: String(item?.title || "مجوز شرکت بازرسی").trim().slice(0, 240),
      licenseNo: String(item?.licenseNo || "").trim().slice(0, 120),
      imageBase64: String(item?.imageBase64 || "").slice(0, 250000),
      sortOrder: Math.max(0, Math.floor(Number(item?.sortOrder) || 0)),
      includeInReport: item?.includeInReport !== false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    return id;
  },

  async updateWorkspaceLicense(licenseId, upd) {
    const payload = { updatedAt: serverTimestamp() };
    if (upd.title !== undefined) payload.title = String(upd.title || "").trim().slice(0, 240);
    if (upd.licenseNo !== undefined) payload.licenseNo = String(upd.licenseNo || "").trim().slice(0, 120);
    if (upd.includeInReport !== undefined) payload.includeInReport = Boolean(upd.includeInReport);
    if (upd.sortOrder !== undefined) payload.sortOrder = Math.max(0, Math.floor(Number(upd.sortOrder) || 0));
    await updateDoc(doc(db, "workspaces", state.workspace.id, "inspectionLicenses", licenseId), payload);
  },

  async deleteWorkspaceLicense(licenseId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "inspectionLicenses", licenseId));
    toast("مجوز شرکت بازرسی حذف شد.");
  },

  // ---- Contracting & Subcontracts ----
  async saveContract(ct) {
    const ws = state.workspace;
    const id = newDocId("cnt");
    await setDoc(doc(db, "workspaces", ws.id, "contracts", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...pickKeys(ct, CONTRACT_UPDATABLE_KEYS),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`پیمان ${ct.contractCode} ثبت شد.`);
  },

  async updateContract(contractId, upd) {
    const clean = pickKeys(upd || {}, CONTRACT_UPDATABLE_KEYS);
    await updateDoc(doc(db, "workspaces", state.workspace.id, "contracts", contractId), {
      ...stripUndefined(clean),
      updatedAt: serverTimestamp()
    });
    toast("اطلاعات پیمان به‌روزرسانی شد.");
  },

  async loadContractSubcollections(contractId) {
    const wsId = state.workspace.id;
    const uid = state.uid;
    const fetchSub = async (subName) => {
      const snap = await getDocs(
        query(collection(db, "workspaces", wsId, "contracts", contractId, subName), where("memberUids", "array-contains", uid))
      );
      return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    };
    const [statements, subcontracts, subcontractStatements, dailyLogs] = await Promise.all([
      fetchSub("statements"),
      fetchSub("subcontracts"),
      fetchSub("subcontractStatements"),
      fetchSub("dailyLogs")
    ]);
    const bundle = { statements, subcontracts, subcontractStatements, dailyLogs };
    state.contractSubCache[contractId] = bundle;
    return bundle;
  },

  async saveProgressStatement(contract, stmt) {
    const ws = state.workspace;
    const id = newDocId("stmt");
    await setDoc(doc(db, "workspaces", ws.id, "contracts", contract.id, "statements", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      contractId: contract.id,
      contractCode: contract.contractCode,
      contractTitle: contract.title,
      clientId: contract.clientId || "",
      clientName: contract.clientName || "",
      statementNo: Math.max(1, Math.floor(Number(stmt.statementNo) || 1)),
      statementCode: stmt.statementCode,
      statementDateShamsi: stmt.statementDateShamsi || todayShamsi(),
      boqLines: (stmt.boqLines || []).slice(0, 200),
      boqCoefficient: contract.boqCoefficient || 1,
      grossAmount: Number(stmt.grossAmount) || 0,
      prevCumulativeGross: Number(stmt.prevCumulativeGross) || 0,
      adjustmentAmount: Number(stmt.adjustmentAmount) || 0,
      vatPercent: contract.vatPercent || 10,
      vatAmount: Number(stmt.vatAmount) || 0,
      prepaymentDeduction: Number(stmt.prepaymentDeduction) || 0,
      performanceRetention: Number(stmt.performanceRetention) || 0,
      insuranceRetention: Number(stmt.insuranceRetention) || 0,
      taxDeduction: Number(stmt.taxDeduction) || 0,
      penaltyDeduction: Number(stmt.penaltyDeduction) || 0,
      netPayable: Number(stmt.netPayable) || 0,
      status: "DRAFT",
      journalPosted: false,
      paidAmount: 0,
      payments: [],
      performanceRetentionReleased: false,
      insuranceRetentionReleased: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("صورت‌وضعیت ثبت شد.");
  },

  async approveProgressStatement(contract, stmt) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const lines = buildStatementApprovalJournalLines(stmt);
      if (lines.length >= 2) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `تأیید صورت‌وضعیت #${stmt.statementNo} پیمان ${contract.contractCode}`,
          costCenter: contract.costCenter || "CONTRACTING",
          lines,
          refNo: stmt.statementCode || contract.contractCode,
          contractId: contract.id,
          contractCode: contract.contractCode
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "contracts", contract.id, "statements", stmt.id), {
        status: "APPROVED",
        approvedByUid: state.uid,
        approvedDateShamsi: today,
        journalPosted: true,
        updatedAt: serverTimestamp()
      });
      toast("صورت‌وضعیت تأیید و سند درآمد پیمان ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async recordStatementPayment(contract, stmt, amount, method = "حواله کارفرما", refNo = "") {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const cliTaf = contract.clientId
        ? { tafziliId: contract.clientId, tafziliType: "CLIENT", tafziliName: contract.clientName || "" }
        : {};
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `دریافت وجه صورت‌وضعیت #${stmt.statementNo} پیمان ${contract.contractCode}`,
        costCenter: contract.costCenter || "CONTRACTING",
        lines: [
          { accountCode: "1100", debit: amount, credit: 0, description: `واریز وجه صورت‌وضعیت ${stmt.statementCode}` },
          { accountCode: "1200", debit: 0, credit: amount, description: `تسویه مطالبات ${contract.clientName}`, ...cliTaf }
        ],
        refNo: stmt.statementCode || contract.contractCode,
        contractId: contract.id,
        contractCode: contract.contractCode
      });
      const nextPaid = (Number(stmt.paidAmount) || 0) + amount;
      const payments = [...(stmt.payments || []), { amount, dateShamsi: today, method, refNo: String(refNo || "").slice(0, 80) }];
      await updateDoc(doc(db, "workspaces", state.workspace.id, "contracts", contract.id, "statements", stmt.id), {
        paidAmount: nextPaid,
        payments,
        updatedAt: serverTimestamp()
      });
      toast("دریافت وجه صورت‌وضعیت ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async saveSubcontract(contract, sc) {
    const ws = state.workspace;
    const id = newDocId("sub");
    await setDoc(doc(db, "workspaces", ws.id, "contracts", contract.id, "subcontracts", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      contractId: contract.id,
      contractCode: contract.contractCode,
      supplierId: sc.supplierId,
      supplierName: sc.supplierName || "",
      scopeTitle: String(sc.scopeTitle || "").slice(0, 240),
      contractAmount: Math.max(0, Number(sc.contractAmount) || 0),
      retentionPercent: Math.max(0, Math.min(100, Number(sc.retentionPercent) || 0)),
      status: sc.status || "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("قرارداد پیمانکار جزء ثبت شد.");
  },

  async saveSubcontractStatement(contract, sc, ss) {
    try {
      const d = ss.dateShamsi || todayShamsi();
      ensurePeriodUnlocked(d);
      const ws = state.workspace;
      const id = newDocId("subst");
      const gross = Math.max(0, Number(ss.grossAmount) || 0);
      if (gross <= 0) throw new Error("مبلغ ناخالص کارکرد باید بزرگتر از صفر باشد.");
      const subStmt = {
        workspaceId: ws.id,
        memberUids: memberUidsOf(ws),
        createdByUid: state.uid,
        contractId: contract.id,
        contractCode: contract.contractCode,
        subcontractId: sc.id,
        supplierId: sc.supplierId,
        supplierName: sc.supplierName || "",
        statementNo: Math.max(1, Math.floor(Number(ss.statementNo) || 1)),
        dateShamsi: d,
        grossAmount: gross,
        retentionAmount: Math.max(0, Number(ss.retentionAmount) || 0),
        otherDeductions: Math.max(0, Number(ss.otherDeductions) || 0),
        netPayable: Math.max(0, Number(ss.netPayable) || 0),
        paidAmount: 0,
        payments: [],
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      const lines = buildSubcontractStatementJournalLines(subStmt);
      if (lines.length >= 2) {
        await actions.postJournalEntry({
          dateShamsi: d,
          memo: `صورت‌وضعیت #${subStmt.statementNo} پیمانکار جزء ${sc.supplierName} (${contract.contractCode})`,
          costCenter: contract.costCenter || "CONTRACTING",
          lines,
          refNo: `${contract.contractCode}-SUB-${subStmt.statementNo}`,
          contractId: contract.id,
          contractCode: contract.contractCode
        });
      }
      await setDoc(doc(db, "workspaces", ws.id, "contracts", contract.id, "subcontractStatements", id), subStmt);
      toast("کارکرد پیمانکار جزء و سند هزینه ۵۱۵۰ ثبت شد ✓");
    } catch (e) {
      toast(e.message);
    }
  },

  async paySubcontractStatement(contract, ss, amount, method = "حواله بانکی", refNo = "") {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const lines = buildSubcontractPaymentJournalLines(ss, amount);
      if (lines.length >= 2) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `پرداخت به پیمانکار جزء ${ss.supplierName} (${contract.contractCode})`,
          costCenter: contract.costCenter || "CONTRACTING",
          lines,
          refNo: `${contract.contractCode}-SUB-${ss.statementNo || 1}`,
          contractId: contract.id,
          contractCode: contract.contractCode
        });
      }
      const nextPaid = (Number(ss.paidAmount) || 0) + amount;
      const payments = [...(ss.payments || []), { amount, dateShamsi: today, method, refNo: String(refNo || "").slice(0, 80) }];
      await updateDoc(doc(db, "workspaces", state.workspace.id, "contracts", contract.id, "subcontractStatements", ss.id), {
        paidAmount: nextPaid,
        payments,
        updatedAt: serverTimestamp()
      });
      toast("پرداخت به پیمانکار جزء و سند حسابداری ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async releaseContractRetention(contract, stmt, isInsurance, clearanceNo = "", overrideAmount = null) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const relAmt = overrideAmount != null
        ? Math.max(0, Number(overrideAmount) || 0)
        : Math.max(0, Number(isInsurance ? stmt.insuranceRetention : stmt.performanceRetention) || 0);
      if (relAmt <= 0) return toast("مبلغی برای آزادسازی وجود ندارد.");
      const lines = buildRetentionReleaseJournalLines(stmt, isInsurance, relAmt, clearanceNo);
      if (lines.length >= 2) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `${isInsurance ? "آزادسازی سپرده بیمه ماده ۳۸" : "آزادسازی سپرده حسن انجام کار"} پیمان ${contract.contractCode}`,
          costCenter: contract.costCenter || "CONTRACTING",
          lines,
          refNo: clearanceNo || stmt.statementCode || contract.contractCode,
          contractId: contract.id,
          contractCode: contract.contractCode
        });
      }
      const upd = isInsurance
        ? { insuranceRetentionReleased: true, insuranceReleasedAmount: relAmt, insuranceClearanceNo: String(clearanceNo || "").slice(0, 80), updatedAt: serverTimestamp() }
        : { performanceRetentionReleased: true, performanceReleasedAmount: relAmt, updatedAt: serverTimestamp() };
      await updateDoc(doc(db, "workspaces", state.workspace.id, "contracts", contract.id, "statements", stmt.id), upd);
      toast("سپرده با موفقیت آزاد و به بانک واریز شد ✓");
    } catch (e) {
      toast(e.message);
    }
  },

  async addDailySiteLog(contract, lg) {
    const ws = state.workspace;
    const id = newDocId("log");
    await setDoc(doc(db, "workspaces", ws.id, "contracts", contract.id, "dailyLogs", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      contractId: contract.id,
      contractCode: contract.contractCode,
      dateShamsi: lg.dateShamsi || todayShamsi(),
      supervisorName: state.user?.displayName || "",
      manpowerCount: lg.manpowerCount || 0,
      workSummary: String(lg.workSummary || "").slice(0, 2000),
      safetyNotes: String(lg.safetyNotes || "").slice(0, 1000),
      photos: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("گزارش روزانه کارگاه ثبت شد.");
  },

  async escalateLogToNc(contract, log) {
    const desc = [log.workSummary, log.safetyNotes].filter(Boolean).join(" — ").slice(0, 1000);
    await actions.createNc({
      caseId: contract.id,
      caseNo: contract.contractCode,
      clientName: contract.clientName || contract.title,
      source: "گزارش روزانه پیمان",
      dueDateShamsi: addMonthsShamsi(todayShamsi(), 1),
      description: desc || "گزارش عدم انطباق کارگاهی"
    });
  },

  async deleteDailyLog(contractId, logId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "contracts", contractId, "dailyLogs", logId));
    toast("گزارش روزانه حذف شد.");
  },

  // ---- Training Courses & Online Exam ----
  async saveCourse(crs) {
    const ws = state.workspace;
    const id = newDocId("crs");
    await setDoc(doc(db, "workspaces", ws.id, "courses", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...pickKeys(crs, COURSE_FINANCE_UPDATABLE_KEYS),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`دوره ${crs.courseCode} ایجاد شد.`);
  },

  async updateCourseFinance(courseId, fields) {
    const clean = pickKeys(fields || {}, COURSE_FINANCE_UPDATABLE_KEYS);
    await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", courseId), {
      ...stripUndefined(clean),
      updatedAt: serverTimestamp()
    });
    toast("اطلاعات دوره به‌روزرسانی شد.");
  },

  async updateCourseAttendeesFinance(courseId, attendees) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", courseId), {
      attendees: (attendees || []).slice(0, 300),
      updatedAt: serverTimestamp()
    });
    toast("فهرست فراگیران به‌روزرسانی شد.");
  },

  async updateCourseAttendanceAndGrades(courseId, attendees, canManage = false) {
    // When user is only INSTRUCTOR, rule requires updating ONLY ['attendees', 'updatedAt'] with same list length
    await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", courseId), {
      attendees: (attendees || []).slice(0, 300),
      updatedAt: serverTimestamp()
    });
    toast("حضور و غیاب و نمرات فراگیران ثبت شد.");
  },

  async issueCourseCertificate(course, attIdx) {
    try {
      const ws = state.workspace;
      const attendees = JSON.parse(JSON.stringify(course.attendees || []));
      const att = attendees[attIdx];
      if (!att) return null;

      const attendeeName = att.name || att.fullName || "";
      const seq = Number(ws.certNextSeq || 1001);
      const yearPrefix = ws.certIncludeYear ? `${currentShamsiYear()}-` : "";
      const existingNo = att.certNumber || att.certNo || "";
      const rawCode = existingNo || `${ws.certPrefix || "PIP"}-${yearPrefix}${seq}`;
      const certCode = normalizeCertDocId(rawCode) || `PIP-${seq}`;
      const issued = att.issuedDate || att.issuedDateShamsi || todayShamsi();
      const validUntil = addMonthsShamsi(issued, Number(course.validMonths) || 12);
      const avg = Math.round((((Number(att.theoryScore) || 0) + (Number(att.practicalScore) || 0)) / 2) * 10) / 10;

      await actions.upsertPublicCertificate({
        certCode,
        certType: "TRAINING",
        workspaceName: ws.name,
        holderName: attendeeName,
        clientName: att.clientName || course.clientName || "",
        title: course.title || "",
        issuedDateShamsi: issued,
        validUntilShamsi: validUntil,
        scoreOrResult: `${avg}`,
        durationOrRef: `${course.durationHours || 8} ساعت (${course.courseCode || ""})`,
        revoked: false
      });

      const isNew = !existingNo;
      attendees[attIdx] = {
        ...att,
        name: attendeeName,
        certIssued: true,
        certificateIssued: true,
        certNumber: certCode,
        certNo: certCode,
        issuedDate: issued,
        issuedDateShamsi: issued
      };
      await updateDoc(doc(db, "workspaces", ws.id, "courses", course.id), {
        attendees,
        updatedAt: serverTimestamp()
      });
      if (isNew) {
        const nextSeq = Math.floor(seq) + 1;
        await updateDoc(doc(db, "workspaces", ws.id), {
          certNextSeq: nextSeq,
          updatedAt: serverTimestamp()
        });
        ws.certNextSeq = nextSeq;
      }
      toast(`گواهینامه ${attendeeName} با کد ${certCode} صادر و در استعلام آنلاین ثبت شد.`);
      return attendees;
    } catch (e) {
      toast(e.message);
      return null;
    }
  },

  async syncPublicExam(course) {
    try {
      const ws = state.workspace;
      const questions = (course.examQuestions || []).filter((q) => q.prompt && Array.isArray(q.options) && q.options.length >= 2);
      if (!questions.length) {
        toast("ابتدا حداقل یک سؤال در بانک سؤالات آزمون ثبت کنید.");
        return null;
      }
      let token = normalizeDocId(course.sharedExamToken || "", "");
      if (token.length < 6) {
        token = `EXM_${newDocId("").replace(/^_/, "").toUpperCase()}`;
      }
      const durationMinutes = Math.max(1, Math.min(600, Math.floor(Number(course.examDurationMinutes) || 20)));
      const minPassingScore = Math.max(0, Math.min(100, Number(course.minPassingScore) || 70));
      const examRef = doc(db, "publicExams", token);
      const exSnap = await getDoc(examRef);

      if (!exSnap.exists()) {
        await setDoc(examRef, {
          examToken: token,
          sessionMode: "SHARED",
          workspaceId: ws.id,
          workspaceName: ws.name,
          memberUids: memberUidsOf(ws),
          createdByUid: state.uid,
          courseId: course.id,
          courseCode: String(course.courseCode || "").slice(0, 60),
          courseTitle: String(course.title || "").slice(0, 200),
          attendeeId: "SHARED",
          attendeeName: String(course.title || "").slice(0, 200),
          attemptNumber: 1,
          durationMinutes,
          minPassingScore,
          questions: questions.slice(0, 200),
          status: "OPEN",
          submitted: false,
          answers: [],
          score: 0,
          correctCount: 0,
          totalQuestions: questions.length,
          createdAtShamsi: todayShamsi(),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      } else {
        await updateDoc(examRef, {
          status: "OPEN",
          questions: questions.slice(0, 200),
          totalQuestions: questions.length,
          durationMinutes,
          minPassingScore,
          memberUids: memberUidsOf(ws),
          updatedAt: serverTimestamp()
        });
      }

      // Sync individual National-ID participant records for enrolled attendees
      for (const att of course.attendees || []) {
        const normNid = normalizeDocId(att.nationalId || "", "").slice(0, 40);
        if (!normNid || !isValidFirestoreId(normNid)) continue;
        const partRef = doc(db, "publicExams", token, "participants", normNid);
        const pSnap = await getDoc(partRef);
        if (!pSnap.exists()) {
          await setDoc(partRef, {
            examToken: token,
            nationalId: normNid,
            workspaceId: ws.id,
            memberUids: memberUidsOf(ws),
            createdByUid: state.uid,
            courseId: course.id,
            attendeeId: String(att.attendeeId || normNid).slice(0, 128),
            attendeeName: String(att.name || "").slice(0, 200),
            attemptNumber: 1,
            status: "OPEN",
            submitted: false,
            answers: [],
            score: 0,
            correctCount: 0,
            totalQuestions: questions.length,
            createdAtShamsi: todayShamsi(),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
        }
      }

      await updateDoc(doc(db, "workspaces", ws.id, "courses", course.id), {
        sharedExamToken: token,
        examDurationMinutes: durationMinutes,
        updatedAt: serverTimestamp()
      });
      toast(`آزمون آنلاین دوره با کد ${token} منتشر شد ✓`);
      return token;
    } catch (e) {
      toast(e.message);
      return null;
    }
  },

  async pullExamSubmissions(course) {
    try {
      if (!course.sharedExamToken) return null;
      const questions = course.examQuestions || [];
      const totalQ = questions.length;
      if (!totalQ) return null;
      const q = query(
        collection(db, "publicExams", course.sharedExamToken, "participants"),
        where("memberUids", "array-contains", state.uid)
      );
      const snap = await getDocs(q);
      const attendees = JSON.parse(JSON.stringify(course.attendees || []));
      let updatedCount = 0;

      for (const pDoc of snap.docs) {
        const p = pDoc.data();
        if (!p.submitted) continue;
        const ans = Array.isArray(p.answers) ? p.answers : [];
        let correctCount = 0;
        questions.forEach((question, qi) => {
          if (Number(ans[qi]) === Number(question.correctIndex)) correctCount++;
        });
        const score = Math.round((correctCount / totalQ) * 1000) / 10;

        await updateDoc(doc(db, "publicExams", course.sharedExamToken, "participants", pDoc.id), {
          status: "GRADED",
          score,
          correctCount,
          totalQuestions: totalQ,
          gradedByUid: state.uid,
          updatedAt: serverTimestamp()
        });

        const idx = attendees.findIndex(
          (a) => (a.attendeeId && a.attendeeId === p.attendeeId) || normalizeDocId(a.nationalId || "", "") === p.nationalId
        );
        if (idx >= 0) {
          attendees[idx].theoryScore = score;
          updatedCount++;
        }
      }

      if (updatedCount > 0) {
        await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", course.id), {
          attendees,
          updatedAt: serverTimestamp()
        });
      }
      toast(updatedCount > 0 ? `نمره تئوری ${toPersianDigits(updatedCount)} فراگیر همگام‌سازی و تصحیح شد ✓` : "پاسخ‌نامه جدیدی ثبت نشده است.");
      return attendees;
    } catch (e) {
      toast(e.message);
      return null;
    }
  },

  // ---- Office Letters, Leave Requests, Meetings, Tasks & Payroll ----
  async createOfficeLetter(l) {
    const ws = state.workspace;
    const id = newDocId("let");
    await setDoc(doc(db, "workspaces", ws.id, "officeLetters", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...l,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`نامه ${l.letterNo} در دبیرخانه ثبت شد.`);
  },

  async updateOfficeLetter(letterId, upd) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "officeLetters", letterId), {
      ...stripUndefined(upd),
      updatedAt: serverTimestamp()
    });
    toast("مکاتبه به‌روزرسانی شد.");
  },

  async createLeaveRequest(lv) {
    const ws = state.workspace;
    const id = newDocId("lv");
    const me = state.staff.find((s) => s.uid === state.uid);
    await setDoc(doc(db, "workspaces", ws.id, "leaveRequests", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      staffId: me?.id || `st_${state.uid}`,
      staffUid: state.uid,
      staffName: me?.name || state.user?.displayName || "همکار",
      requestType: lv.requestType,
      startDateShamsi: lv.startDateShamsi,
      endDateShamsi: lv.endDateShamsi,
      durationDays: lv.durationDays,
      reason: lv.reason,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("درخواست مرخصی/مأموریت ثبت شد.");
  },

  async reviewLeaveRequest(reqId, decision) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "leaveRequests", reqId), {
      status: decision,
      reviewedByUid: state.uid,
      reviewedByName: state.user?.displayName || "مدیر",
      updatedAt: serverTimestamp()
    });
    toast(decision === "APPROVED" ? "درخواست تأیید شد." : "درخواست رد شد.");
  },

  async createMeetingMinutes(m) {
    const ws = state.workspace;
    const id = newDocId("mtg");
    await setDoc(doc(db, "workspaces", ws.id, "meetingMinutes", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...m,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast("صورتجلسه ثبت شد.");
  },

  async updateMeetingMinutes(minuteId, upd) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "meetingMinutes", minuteId), {
      ...stripUndefined(upd),
      updatedAt: serverTimestamp()
    });
    toast("صورتجلسه و مصوبات ذخیره شد.");
  },

  async createOfficeTask(t) {
    const ws = state.workspace;
    const id = newDocId("tsk");
    await setDoc(doc(db, "workspaces", ws.id, "officeTasks", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...t,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast("وظیفه اداری ثبت شد.");
  },

  async cycleOfficeTask(taskId, nextStatus) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "officeTasks", taskId), {
      status: nextStatus,
      updatedAt: serverTimestamp()
    });
    toast("وضعیت وظیفه تغییر یافت.");
  },

  async createDraftPayrollRun() {
    const activeStaff = state.staff.filter((s) => s.active);
    if (!activeStaff.length) return toast("پرسنل فعالی برای محاسبه حقوق وجود ندارد.");
    const today = todayShamsi();
    const y = Number(today.slice(0, 4)) || 1405;
    const m = Number(today.slice(5, 7)) || 1;
    const periodLabel = `${y}/${String(m).padStart(2, "0")}`;
    const ws = state.workspace;
    const fiscalConfig = parseFiscalConfig(ws?.fiscalConfigJson, ws?.vatPercent);
    const slips = activeStaff.map((s) => {
      const activeLoan = (state.staffLoans || []).find(
        (ln) => ln.staffId === s.id && ln.status === "ACTIVE" && (Number(ln.remainingAmount) || 0) > 0
      );
      const autoLoanInstallment = activeLoan
        ? Math.min(Number(activeLoan.remainingAmount) || 0, Number(activeLoan.monthlyInstallment) || 0)
        : 0;
      return computePayrollSlip(s, {
        fiscalConfig,
        loanInstallmentDeduction: autoLoanInstallment,
        loanId: activeLoan?.id || ""
      });
    });
    const id = newDocId("pay");
    await setDoc(doc(db, "workspaces", ws.id, "payrollRuns", id), {
      workspaceId: ws.id,
      financeUids: financeUidsOf(ws),
      createdByUid: state.uid,
      yearShamsi: y,
      monthShamsi: m,
      periodLabel,
      issueDateShamsi: today,
      defaultCostCenter: "GENERAL",
      status: "DRAFT",
      settleCommissionsInPayroll: false,
      bankDisbursed: false,
      slips,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`پیش‌نویس حقوق دوره ${toPersianDigits(periodLabel)} ساخته شد.`);
  },

  async updatePayrollRun(runId, upd) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "payrollRuns", runId), {
      ...stripUndefined(upd),
      updatedAt: serverTimestamp()
    });
    toast("فیش‌های حقوق به‌روزرسانی شد.");
  },

  async finalizePayrollRun(pr, bankAccountCode = "1100", bankAccountId = "") {
    try {
      if (pr.status === "FINALIZED") {
        toast("این لیست حقوق قبلاً نهایی شده است.");
        return;
      }
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const lines = buildPayrollJournalLines(pr, false, bankAccountCode || "1100");
      let jeId = "";
      if (lines.length >= 2) {
        jeId = await actions.postJournalEntry({
          dateShamsi: today,
          memo: `ثبت سند حقوق پرسنل دوره ${pr.periodLabel}`,
          costCenter: pr.defaultCostCenter || "GENERAL",
          lines,
          refNo: `PAY-${pr.periodLabel}`,
          bankAccountId: bankAccountId || ""
        });
      }
      for (const sl of pr.slips || []) {
        const deduct = Math.max(0, Number(sl.loanInstallmentDeduction) || 0);
        if (deduct > 0) {
          const loan = sl.loanId
            ? (state.staffLoans || []).find((ln) => ln.id === sl.loanId)
            : (state.staffLoans || []).find((ln) => ln.staffId === sl.staffId && ln.status === "ACTIVE" && (Number(ln.remainingAmount) || 0) > 0);
          if (loan && loan.status === "ACTIVE") {
            const nextRem = Math.max(0, (Number(loan.remainingAmount) || 0) - deduct);
            await updateDoc(doc(db, "workspaces", state.workspace.id, "staffLoans", loan.id), {
              financeUids: financeUidsOf(state.workspace),
              remainingAmount: nextRem,
              paidInstallments: Math.min(120, (Number(loan.paidInstallments) || 0) + 1),
              status: nextRem <= 0 ? "SETTLED" : "ACTIVE",
              updatedAt: serverTimestamp()
            });
          }
        }
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "payrollRuns", pr.id), stripUndefined({
        status: "FINALIZED",
        journalEntryId: jeId,
        bankAccountId: bankAccountId ? String(bankAccountId).slice(0, 128) : undefined,
        updatedAt: serverTimestamp()
      }));
      toast("لیست حقوق نهایی و سند حسابداری آن ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async disbursePayrollRun(run, bankAccountCode = "1100", bankAccountId = "") {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const resolvedBankCode = bankAccountCode && bankAccountCode !== "1100"
        ? bankAccountCode
        : ((state.bankAccounts || []).find((b) => b.id === (bankAccountId || run.bankAccountId))?.accountCode || "1100");
      const lines = buildPayrollDisbursementJournalLines(run, resolvedBankCode);
      if (lines.length >= 2) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `پرداخت بانکی حقوق پرسنل دوره ${run.periodLabel}`,
          costCenter: run.defaultCostCenter || "GENERAL",
          lines,
          refNo: `PAY-BANK-${run.periodLabel}`,
          bankAccountId: bankAccountId || run.bankAccountId || ""
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "payrollRuns", run.id), stripUndefined({
        bankDisbursed: true,
        disbursedDateShamsi: today,
        bankAccountId: (bankAccountId || run.bankAccountId) ? String(bankAccountId || run.bankAccountId).slice(0, 128) : undefined,
        updatedAt: serverTimestamp()
      }));
      toast("پرداخت بانکی حقوق ثبت و سند تسویه صادر شد ✓");
    } catch (e) {
      toast(e.message);
    }
  },

  // ---- Journals, Cheques, Suppliers, Purchases & Petty Cash ----
  async voidAndReverseJournal(je) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const revLines = (je.lines || []).map((l) => {
        const rev = {
          accountCode: l.accountCode,
          debit: Number(l.credit) || 0,
          credit: Number(l.debit) || 0,
          description: `برگشت سند #${je.entryNo}`
        };
        if (l.tafziliId) {
          rev.tafziliId = l.tafziliId;
          if (l.tafziliType) rev.tafziliType = l.tafziliType;
          if (l.tafziliName) rev.tafziliName = l.tafziliName;
        }
        return rev;
      });
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `سند اصلاحی/برگشت بابت سند #${je.entryNo}: ${je.memo}`,
        costCenter: je.costCenter || "GENERAL",
        lines: revLines,
        refNo: je.refNo || ""
      });
      await updateDoc(doc(db, "workspaces", state.workspace.id, "journalEntries", je.id), {
        voided: true,
        updatedAt: serverTimestamp()
      });
      toast("سند ابطال و سند برگشتی معکوس صادر شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async createCheque(ch) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const ws = state.workspace;
      const id = newDocId("chq");
      const amount = Math.max(0, Number(ch.amount) || 0);
      if (amount <= 0) return toast("مبلغ چک باید بیشتر از صفر باشد.");
      const dir = ch.direction === "OUT" ? "OUT" : "IN";
      const lines = dir === "IN"
        ? [
            { accountCode: "1300", debit: amount, credit: 0, description: `دریافت چک #${ch.chequeNo} از ${ch.partyName}` },
            { accountCode: "1200", debit: 0, credit: amount, description: `بابت طلب از ${ch.partyName}` }
          ]
        : [
            { accountCode: "2200", debit: amount, credit: 0, description: `پرداخت چک #${ch.chequeNo} به ${ch.partyName}` },
            { accountCode: "2500", debit: 0, credit: amount, description: `اسناد پرداختنی #${ch.chequeNo}` }
          ];
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `ثبت چک ${dir === "IN" ? "دریافتی" : "پرداختی"} #${ch.chequeNo} (${ch.partyName})`,
        costCenter: "GENERAL",
        lines,
        refNo: `CHQ-${ch.chequeNo}`
      });
      await setDoc(doc(db, "workspaces", ws.id, "cheques", id), {
        workspaceId: ws.id,
        financeUids: financeUidsOf(ws),
        createdByUid: state.uid,
        direction: dir,
        chequeNo: String(ch.chequeNo || "").slice(0, 60),
        partyName: String(ch.partyName || "").slice(0, 200),
        amount,
        dueDateShamsi: String(ch.dueDateShamsi || today).slice(0, 20),
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      toast("چک و سند انتظامی آن ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async updateChequeStatus(chqId, status) {
    try {
      const chq = state.cheques.find((c) => c.id === chqId);
      if (!chq) return;
      if (chq.status !== "PENDING" || status === "PENDING") {
        toast("تغییر وضعیت فقط برای چک‌های در جریان مجاز است.");
        return;
      }
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const amt = Number(chq.amount) || 0;
      let lines = [];
      if (chq.direction === "IN" && status === "CASHED") {
        lines = [
          { accountCode: "1100", debit: amt, credit: 0, description: `وصول چک #${chq.chequeNo}` },
          { accountCode: "1300", debit: 0, credit: amt, description: `تسویه اسناد دریافتنی #${chq.chequeNo}` }
        ];
      } else if (chq.direction === "IN" && (status === "BOUNCED" || status === "VOID")) {
        lines = [
          { accountCode: "1200", debit: amt, credit: 0, description: `${status === "VOID" ? "ابطال" : "برگشت"} چک #${chq.chequeNo}` },
          { accountCode: "1300", debit: 0, credit: amt, description: `خروج از اسناد دریافتنی #${chq.chequeNo}` }
        ];
      } else if (chq.direction === "OUT" && status === "CASHED") {
        lines = [
          { accountCode: "2500", debit: amt, credit: 0, description: `پاس شدن چک پرداختی #${chq.chequeNo}` },
          { accountCode: "1100", debit: 0, credit: amt, description: `برداشت از بانک بابت چک #${chq.chequeNo}` }
        ];
      } else if (chq.direction === "OUT" && status === "VOID") {
        lines = [
          { accountCode: "2500", debit: amt, credit: 0, description: `ابطال چک پرداختی #${chq.chequeNo}` },
          { accountCode: "2200", debit: 0, credit: amt, description: `برگشت به حساب‌های پرداختنی #${chq.chequeNo}` }
        ];
      }
      if (lines.length === 2 && amt > 0) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `تغییر وضعیت چک #${chq.chequeNo} به ${status}`,
          costCenter: "GENERAL",
          lines,
          refNo: `CHQ-${chq.chequeNo}`
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "cheques", chqId), {
        status,
        updatedAt: serverTimestamp()
      });
      toast("وضعیت چک و سند حسابداری به‌روزرسانی شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async createSupplier(sp) {
    const ws = state.workspace;
    const id = newDocId("sup");
    await setDoc(doc(db, "workspaces", ws.id, "suppliers", id), stripUndefined({
      workspaceId: ws.id,
      financeUids: financeUidsOf(ws),
      createdByUid: state.uid,
      name: String(sp.name || "").trim().slice(0, 200),
      phone: String(sp.phone || "").trim().slice(0, 60),
      personType: sp.personType === "NATURAL" ? "NATURAL" : "LEGAL",
      nid: toLatinDigits(String(sp.nid || "")).trim().slice(0, 40),
      eco: toLatinDigits(String(sp.eco || "")).trim().slice(0, 40),
      reg: toLatinDigits(String(sp.reg || "")).trim().slice(0, 40),
      post: toLatinDigits(String(sp.post || "")).trim().slice(0, 40),
      addr: String(sp.addr || "").trim().slice(0, 400),
      vatSubject: sp.vatSubject !== false,
      subcontractor: Boolean(sp.subcontractor),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`تأمین‌کننده «${sp.name}» ثبت شد.`);
  },

  async updateSupplier(supplierId, sp) {
    const ws = state.workspace;
    await updateDoc(doc(db, "workspaces", ws.id, "suppliers", supplierId), stripUndefined({
      financeUids: financeUidsOf(ws),
      name: String(sp.name || "").trim().slice(0, 200),
      phone: String(sp.phone || "").trim().slice(0, 60),
      personType: sp.personType === "NATURAL" ? "NATURAL" : "LEGAL",
      nid: toLatinDigits(String(sp.nid || "")).trim().slice(0, 40),
      eco: toLatinDigits(String(sp.eco || "")).trim().slice(0, 40),
      reg: toLatinDigits(String(sp.reg || "")).trim().slice(0, 40),
      post: toLatinDigits(String(sp.post || "")).trim().slice(0, 40),
      addr: String(sp.addr || "").trim().slice(0, 400),
      vatSubject: sp.vatSubject !== false,
      subcontractor: Boolean(sp.subcontractor),
      updatedAt: serverTimestamp()
    }));
    toast("مشخصات مالیاتی تأمین‌کننده به‌روزرسانی شد ✓");
  },

  async createPurchase(p) {
    try {
      const d = p.dateShamsi || todayShamsi();
      ensurePeriodUnlocked(d);
      const ws = state.workspace;
      const id = newDocId("pur");
      const amount = Math.max(0, Number(p.amount) || 0);
      const vatAmount = Math.max(0, Number(p.vatAmount) || 0);
      const withholdingTaxAmount = Math.max(0, Number(p.withholdingTaxAmount) || 0);
      const officialInvoice = p.officialInvoice !== false;
      const vatCreditEligible = officialInvoice && p.vatCreditEligible !== false;
      const netPayable = Math.max(0, amount + vatAmount - withholdingTaxAmount);
      const payNow = !!p.payImmediately;
      const bankCode = (payNow && p.bankAccountCode) ? p.bankAccountCode : "1100";
      const supTaf = p.supplierId
        ? { tafziliId: p.supplierId, tafziliType: "SUPPLIER", tafziliName: p.supplierName || "" }
        : {};
      const lines = [];
      if (vatAmount > 0 && vatCreditEligible) {
        lines.push({ accountCode: p.accountCode || "5300", debit: amount, credit: 0, description: `خرید / هزینه ${p.invoiceNo || p.supplierName}`, ...supTaf });
        lines.push({ accountCode: "1400", debit: vatAmount, credit: 0, description: `مالیات ارزش افزوده خرید (${p.supplierName})`, ...supTaf });
      } else {
        lines.push({ accountCode: p.accountCode || "5300", debit: amount + vatAmount, credit: 0, description: `خرید / هزینه ${p.invoiceNo || p.supplierName}`, ...supTaf });
      }
      if (withholdingTaxAmount > 0) {
        lines.push({ accountCode: "2320", debit: 0, credit: withholdingTaxAmount, description: `مالیات تکلیفی ماده ۱۰۴ (${p.supplierName})`, ...supTaf });
      }
      if (netPayable > 0) {
        lines.push({
          accountCode: payNow ? bankCode : "2200",
          debit: 0,
          credit: netPayable,
          description: payNow ? `پرداخت نقدی فاکتور خرید ${p.supplierName}` : `بدهی به ${p.supplierName}`,
          ...(payNow ? {} : supTaf)
        });
      }
      await actions.postJournalEntry({
        dateShamsi: d,
        memo: `ثبت فاکتور خرید ${p.invoiceNo || ""} از ${p.supplierName}`,
        costCenter: p.costCenter || "GENERAL",
        lines,
        refNo: `PUR-${p.invoiceNo || id}`,
        contractId: p.contractId || "",
        contractCode: p.contractCode || "",
        bankAccountId: payNow ? (p.bankAccountId || "") : ""
      });
      await setDoc(doc(db, "workspaces", ws.id, "purchases", id), stripUndefined({
        workspaceId: ws.id,
        financeUids: financeUidsOf(ws),
        createdByUid: state.uid,
        dateShamsi: d,
        supplierId: p.supplierId,
        supplierName: p.supplierName || "",
        invoiceNo: String(p.invoiceNo || "").slice(0, 60),
        accountCode: p.accountCode || "5300",
        costCenter: p.costCenter || "GENERAL",
        contractId: p.contractId || "",
        contractCode: p.contractCode || "",
        amount,
        vatAmount,
        paidAmount: payNow ? netPayable : 0,
        officialInvoice,
        vatCreditEligible,
        moadianTaxId: p.moadianTaxId ? toLatinDigits(String(p.moadianTaxId)).slice(0, 64) : undefined,
        withholdingTaxAmount,
        bankAccountId: payNow && p.bankAccountId ? String(p.bankAccountId).slice(0, 128) : undefined,
        description: p.description ? String(p.description).slice(0, 500) : undefined,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      }));
      toast("فاکتور خرید و سند هزینه آن ثبت شد ✓");
    } catch (e) {
      toast(e.message);
    }
  },

  async payPurchase(purId, due) {
    try {
      const p = state.purchases.find((x) => x.id === purId);
      if (!p) return;
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const tot = Math.max(0, (Number(p.amount) || 0) + (Number(p.vatAmount) || 0) - (Number(p.withholdingTaxAmount) || 0));
      const payAmt = Math.max(0, Number(due) || tot - (Number(p.paidAmount) || 0));
      const bankCode = (state.bankAccounts || []).find((b) => b.id === p.bankAccountId)?.accountCode || "1100";
      const supTaf = p.supplierId
        ? { tafziliId: p.supplierId, tafziliType: "SUPPLIER", tafziliName: p.supplierName || "" }
        : {};
      if (payAmt > 0) {
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `تسویه فاکتور خرید ${p.invoiceNo || ""} - ${p.supplierName}`,
          costCenter: p.costCenter || "GENERAL",
          lines: [
            { accountCode: "2200", debit: payAmt, credit: 0, description: `تسویه حساب ${p.supplierName}`, ...supTaf },
            { accountCode: bankCode, debit: 0, credit: payAmt, description: `پرداخت از بانک بابت خرید ${p.invoiceNo || ""}` }
          ],
          refNo: `PUR-PAY-${p.invoiceNo || purId}`,
          contractId: p.contractId || "",
          contractCode: p.contractCode || "",
          bankAccountId: p.bankAccountId || ""
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "purchases", purId), {
        financeUids: financeUidsOf(state.workspace),
        paidAmount: Math.min(tot, (Number(p.paidAmount) || 0) + payAmt),
        updatedAt: serverTimestamp()
      });
      toast("تسویه فاکتور خرید و سند بانکی ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async createPettyCash(tx) {
    try {
      const d = tx.dateShamsi || todayShamsi();
      const ws = state.workspace;
      const id = newDocId("pt");
      const amount = Math.max(0, Number(tx.amount) || 0);
      const approved = !!state.perm.isFinance;
      const staffTaf = tx.staffId
        ? { tafziliId: tx.staffId, tafziliType: "STAFF", tafziliName: tx.staffName || "" }
        : {};
      if (approved && amount > 0) {
        ensurePeriodUnlocked(d);
        const lines = tx.txType === "ADVANCE"
          ? [
              { accountCode: "1500", debit: amount, credit: 0, description: `شارژ تنخواه ${tx.staffName}`, ...staffTaf },
              { accountCode: "1100", debit: 0, credit: amount, description: `پرداخت از بانک به تنخواه ${tx.staffName}` }
            ]
          : tx.txType === "SETTLEMENT"
            ? [
                { accountCode: "1100", debit: amount, credit: 0, description: `بازگشت تنخواه ${tx.staffName}` },
                { accountCode: "1500", debit: 0, credit: amount, description: `تسویه تنخواه ${tx.staffName}`, ...staffTaf }
              ]
            : [
                { accountCode: "5500", debit: amount, credit: 0, description: tx.description || `هزینه تنخواه ${tx.staffName}` },
                { accountCode: "1500", debit: 0, credit: amount, description: `کسر از تنخواه ${tx.staffName}`, ...staffTaf }
              ];
        await actions.postJournalEntry({
          dateShamsi: d,
          memo: `تنخواه (${tx.txType}) ${tx.staffName}: ${tx.description || ""}`,
          costCenter: "GENERAL",
          lines,
          refNo: `PT-${id}`
        });
      }
      await setDoc(doc(db, "workspaces", ws.id, "pettyCash", id), {
        workspaceId: ws.id,
        memberUids: memberUidsOf(ws),
        createdByUid: state.uid,
        staffId: tx.staffId,
        staffUid: tx.staffUid || "",
        staffName: tx.staffName,
        txType: tx.txType || "EXPENSE",
        amount,
        description: String(tx.description || "").slice(0, 400),
        dateShamsi: d,
        approved,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      toast("تراکنش تنخواه ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async approvePettyCash(tx) {
    try {
      const d = tx.dateShamsi || todayShamsi();
      ensurePeriodUnlocked(d);
      const amount = Math.max(0, Number(tx.amount) || 0);
      const staffTaf = tx.staffId
        ? { tafziliId: tx.staffId, tafziliType: "STAFF", tafziliName: tx.staffName || "" }
        : {};
      if (amount > 0) {
        const lines = tx.txType === "ADVANCE"
          ? [
              { accountCode: "1500", debit: amount, credit: 0, description: `شارژ تنخواه ${tx.staffName}`, ...staffTaf },
              { accountCode: "1100", debit: 0, credit: amount, description: `پرداخت از بانک به ${tx.staffName}` }
            ]
          : tx.txType === "SETTLEMENT"
            ? [
                { accountCode: "1100", debit: amount, credit: 0, description: `بازگشت تنخواه ${tx.staffName}` },
                { accountCode: "1500", debit: 0, credit: amount, description: `تسویه تنخواه ${tx.staffName}`, ...staffTaf }
              ]
            : [
                { accountCode: "5500", debit: amount, credit: 0, description: tx.description || `هزینه تنخواه ${tx.staffName}` },
                { accountCode: "1500", debit: 0, credit: amount, description: `کسر از تنخواه ${tx.staffName}`, ...staffTaf }
              ];
        await actions.postJournalEntry({
          dateShamsi: d,
          memo: `تأیید تنخواه ${tx.staffName}: ${tx.description || ""}`,
          costCenter: "GENERAL",
          lines,
          refNo: `PT-${tx.id}`
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "pettyCash", tx.id), {
        approved: true,
        updatedAt: serverTimestamp()
      });
      toast("تنخواه تأیید و سند آن ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  // ---- Clients, Equipment, NC, Templates & Team ----
  async createClient(cl) {
    const ws = state.workspace;
    const id = newDocId("cl");
    await setDoc(doc(db, "workspaces", ws.id, "clients", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...pickKeys(cl, ["name", "nid", "eco", "reg", "phone", "post", "addr", "contact", "personType"]),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`کارفرما «${cl.name}» ثبت شد.`);
  },

  async updateClient(clientId, cl) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "clients", clientId), {
      ...stripUndefined(pickKeys(cl, ["name", "nid", "eco", "reg", "phone", "post", "addr", "contact", "personType"])),
      updatedAt: serverTimestamp()
    });
    toast("اطلاعات کارفرما به‌روزرسانی شد.");
  },

  async deleteClient(clientId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "clients", clientId));
    toast("کارفرما حذف شد.");
  },

  async saveEquipment(eq) {
    const ws = state.workspace;
    const id = newDocId("eq");
    await setDoc(doc(db, "workspaces", ws.id, "equipment", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...pickKeys(eq, [
        "qrCode", "name", "modelSerial", "equipmentKind", "serviceCode", "clientId", "clientName",
        "locationTag", "calibrationExpiryShamsi", "assetTag", "custodianStaffId", "custodianName", "handoverDateShamsi"
      ]),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`تجهیز / مال «${eq.name}» ثبت شد.`);
  },

  async updateEquipment(eqId, eq, onlyOffice = false) {
    const allowed = onlyOffice
      ? ["qrCode", "name", "modelSerial", "locationTag", "assetTag", "custodianStaffId", "custodianName", "handoverDateShamsi"]
      : [
          "qrCode", "name", "modelSerial", "equipmentKind", "serviceCode", "clientId", "clientName",
          "locationTag", "calibrationExpiryShamsi", "assetTag", "custodianStaffId", "custodianName", "handoverDateShamsi"
        ];
    await updateDoc(doc(db, "workspaces", state.workspace.id, "equipment", eqId), {
      ...stripUndefined(pickKeys(eq, allowed)),
      updatedAt: serverTimestamp()
    });
    toast("مشخصات تجهیز / مال به‌روزرسانی شد.");
  },

  async updateEquipmentInspectionStatus(eqId, lastInspectionDate, lastInspectionResult) {
    if (!eqId) return;
    await updateDoc(doc(db, "workspaces", state.workspace.id, "equipment", eqId), {
      lastInspectionDate: String(lastInspectionDate || todayShamsi()).slice(0, 20),
      lastInspectionResult: String(lastInspectionResult || "تأیید و منطبق با استاندارد").slice(0, 40),
      updatedAt: serverTimestamp()
    });
  },

  async deleteEquipment(eqId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "equipment", eqId));
    toast("تجهیز / مال حذف شد.");
  },

  async createNc(nc) {
    const ws = state.workspace;
    const id = newDocId("nc");
    await setDoc(doc(db, "workspaces", ws.id, "nonConformities", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      caseId: nc.caseId,
      caseNo: String(nc.caseNo || "").slice(0, 60),
      clientName: String(nc.clientName || "").slice(0, 200),
      source: String(nc.source || "گزارش بازرسی").slice(0, 160),
      description: String(nc.description || "").slice(0, 1000),
      dueDateShamsi: String(nc.dueDateShamsi || addMonthsShamsi(todayShamsi(), 1)).slice(0, 20),
      status: "OPEN",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("عدم انطباق در کارتابل ثبت شد.");
  },

  async advanceNcStatus(nc) {
    const next = nc.status === "OPEN" ? "FIXED" : "CLOSED";
    await updateDoc(doc(db, "workspaces", state.workspace.id, "nonConformities", nc.id), {
      status: next,
      updatedAt: serverTimestamp()
    });
    toast(`وضعیت عدم انطباق به ${next} تغییر یافت.`);
  },

  async saveServiceTemplate(svc) {
    const ws = state.workspace;
    const id = newDocId("svc");
    await setDoc(doc(db, "workspaces", ws.id, "services", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      code: String(svc.code || id).slice(0, 64),
      name: String(svc.name || "خدمت جدید").slice(0, 160),
      category: ["INSPECTION", "TRAINING", "CONTRACTING", "GENERAL"].includes(svc.category) ? svc.category : "INSPECTION",
      reportTitle: svc.reportTitle || "",
      moadianServiceId: toLatinDigits(String(svc.moadianServiceId || "")).trim().slice(0, 40),
      vatExempt: Boolean(svc.vatExempt),
      subItems: (svc.subItems || []).slice(0, 100),
      specFields: svc.specFields || [],
      tests: (svc.tests || []).slice(0, 200),
      sections: (svc.sections || []).slice(0, 100),
      customDefined: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`قالب خدمت «${svc.name}» ایجاد شد.`);
  },

  async updateServiceTemplate(svcId, svc) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "services", svcId), {
      code: String(svc.code || svcId).slice(0, 64),
      name: String(svc.name || "خدمت").slice(0, 160),
      category: ["INSPECTION", "TRAINING", "CONTRACTING", "GENERAL"].includes(svc.category) ? svc.category : "INSPECTION",
      reportTitle: svc.reportTitle || "",
      moadianServiceId: toLatinDigits(String(svc.moadianServiceId || "")).trim().slice(0, 40),
      vatExempt: Boolean(svc.vatExempt),
      subItems: (svc.subItems || []).slice(0, 100),
      specFields: svc.specFields || [],
      tests: (svc.tests || []).slice(0, 200),
      sections: (svc.sections || []).slice(0, 100),
      customDefined: true,
      updatedAt: serverTimestamp()
    });
    toast(`قالب خدمت «${svc.name}» ذخیره شد ✓`);
  },

  async deleteServiceTemplate(svcId) {
    await deleteDoc(doc(db, "workspaces", state.workspace.id, "services", svcId));
    toast("قالب خدمت حذف شد.");
  },

  async seedMissingDefaultServices() {
    const ws = state.workspace;
    const merged = mergeWithInspectionDefaults(state.services);
    const existingCodes = new Set((state.services || []).map((s) => s.code));
    let created = 0;
    for (const svc of merged) {
      if (!existingCodes.has(svc.code)) {
        const id = newDocId("svc");
        await setDoc(doc(db, "workspaces", ws.id, "services", id), stripUndefined({
          workspaceId: ws.id,
          memberUids: memberUidsOf(ws),
          createdByUid: state.uid,
          code: String(svc.code).slice(0, 64),
          name: String(svc.name).slice(0, 160),
          category: ["INSPECTION", "TRAINING", "CONTRACTING", "GENERAL"].includes(svc.category) ? svc.category : "INSPECTION",
          reportTitle: svc.reportTitle || "",
          subItems: (svc.subItems || []).slice(0, 100),
          specFields: svc.specFields || [],
          tests: (svc.tests || []).slice(0, 200),
          sections: (svc.sections || []).slice(0, 100),
          customDefined: false,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        }));
        created++;
      }
    }
    toast(created > 0 ? `${toPersianDigits(created)} قالب استاندارد با موفقیت اضافه شد ✓` : "تمام ۹ قالب استاندارد از قبل موجود است.");
  },

  async createInvite(roleKey) {
    const ws = state.workspace;
    const rand = Math.random().toString(36).slice(2, 8).toUpperCase();
    const code = `PIP-${rand}`;
    await setDoc(doc(db, "workspaceInvites", code), {
      workspaceId: ws.id,
      workspaceName: ws.name,
      role: roleKey,
      createdByUid: state.uid,
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`کد دعوت ${code} ساخته شد.`);
  },

  async deactivateInvite(code) {
    await updateDoc(doc(db, "workspaceInvites", code), {
      active: false,
      updatedAt: serverTimestamp()
    });
    toast(`کد دعوت ${code} لغو شد.`);
  },

  async updateStaffMember(st, upd) {
    const ws = state.workspace;
    const perm = state.perm;
    const isSelf = st.uid && st.uid === state.uid;
    let allowedStaffKeys = [];
    if (perm.isAdmin) {
      allowedStaffKeys = [
        "name", "email", "nid", "phone", "bankAccount", "signatureImageBase64",
        "role", "roles", "useCustomPermissions", "customPermissions",
        "commissionMode", "commissionRate", "partnerSharePercent", "pettyCashBalance", "active",
        "personnelCode", "insuranceNo", "hireDateShamsi", "employmentType",
        "baseSalary", "housingAllowance", "foodAllowance", "childAllowance", "annualLeaveDays", "insured",
        "fatherName", "birthCertNo", "birthDateShamsi", "issuanceCity", "gender", "nationality",
        "married", "childrenCount", "ssoJobCode", "ssoJobTitle", "endDateShamsi",
        "dailyWageMode", "maritalAllowance", "sanavatMonthlyReserve"
      ];
    } else if (perm.canManagePayroll) {
      allowedStaffKeys = [
        "bankAccount", "signatureImageBase64", "commissionMode", "commissionRate",
        "pettyCashBalance", "personnelCode", "insuranceNo", "hireDateShamsi", "employmentType",
        "baseSalary", "housingAllowance", "foodAllowance", "childAllowance", "annualLeaveDays", "insured",
        "fatherName", "birthCertNo", "birthDateShamsi", "issuanceCity", "gender", "nationality",
        "married", "childrenCount", "ssoJobCode", "ssoJobTitle", "endDateShamsi",
        "dailyWageMode", "maritalAllowance", "sanavatMonthlyReserve"
      ];
    } else if (isSelf) {
      allowedStaffKeys = ["name", "phone", "email", "signatureImageBase64"];
    } else {
      throw new Error("مجوز ویرایش مشخصات این همکار را ندارید.");
    }

    const cleanStaffUpd = pickKeys(upd, allowedStaffKeys);
    if (cleanStaffUpd.customPermissions && Array.isArray(cleanStaffUpd.customPermissions)) {
      cleanStaffUpd.customPermissions = cleanStaffUpd.customPermissions.slice(0, 30);
    }
    if (cleanStaffUpd.annualLeaveDays !== undefined) {
      cleanStaffUpd.annualLeaveDays = Math.max(0, Math.min(365, Math.floor(Number(cleanStaffUpd.annualLeaveDays) || 0)));
    }
    if (cleanStaffUpd.childrenCount !== undefined) {
      cleanStaffUpd.childrenCount = Math.max(0, Math.min(20, Math.floor(Number(cleanStaffUpd.childrenCount) || 0)));
    }
    if (cleanStaffUpd.gender !== undefined) {
      cleanStaffUpd.gender = cleanStaffUpd.gender === "FEMALE" ? "FEMALE" : "MALE";
    }
    if (cleanStaffUpd.signatureImageBase64 !== undefined) {
      cleanStaffUpd.signatureImageBase64 = String(cleanStaffUpd.signatureImageBase64 || "").slice(0, 250000);
    }

    await updateDoc(doc(db, "workspaces", ws.id, "staff", st.id), {
      ...stripUndefined(cleanStaffUpd),
      updatedAt: serverTimestamp()
    });

    if (perm.isAdmin && st.uid && (upd.roles || upd.useCustomPermissions !== undefined)) {
      const wsUpdate = { updatedAt: serverTimestamp() };
      if (upd.roles) {
        for (const r of ["ADMIN", "ACCOUNTANT", "PROJECT_MANAGER", "ADMIN_OFFICER", "INSPECTOR", "INSTRUCTOR"]) {
          const key = roleMeta(r).wsArrayKey;
          const curr = new Set(ws[key] || []);
          if (upd.roles.includes(r)) curr.add(st.uid);
          else if (r !== "ADMIN" || st.uid !== ws.ownerUid) curr.delete(st.uid);
          wsUpdate[key] = Array.from(curr);
        }
      }
      if (upd.useCustomPermissions !== undefined) {
        const nextMemberPerms = { ...(ws.memberPermissions || {}) };
        if (upd.useCustomPermissions) {
          nextMemberPerms[st.uid] = Array.isArray(upd.customPermissions) ? upd.customPermissions.slice(0, 30) : [];
        } else {
          delete nextMemberPerms[st.uid];
        }
        wsUpdate.memberPermissions = nextMemberPerms;
      }
      await updateDoc(doc(db, "workspaces", ws.id), wsUpdate);
    }
    toast("مشخصات و سطح دسترسی همکار به‌روزرسانی شد ✓");
  },

  async verifyPublicCertificate(rawInput) {
    const dashId = normalizeCertDocId(rawInput);
    const underscoreId = normalizeDocId(extractCertCodeFromScan(rawInput), "").toUpperCase();
    const candidates = Array.from(new Set([dashId, underscoreId].filter((x) => x && isValidFirestoreId(x))));
    let serverError = null;
    for (const id of candidates) {
      try {
        const snap = await Promise.race([
          getDocFromServer(doc(db, "publicCertificates", id)),
          new Promise((_, reject) =>
            setTimeout(() => reject(new Error("خطا در برقراری ارتباط با سامانه استعلام (پاسخی از سرور دریافت نشد).")), 15000)
          )
        ]);
        if (snap.exists()) {
          return { found: true, code: id, source: "ONLINE", data: snap.data() };
        }
      } catch (e) {
        serverError = e;
        try {
          const cacheSnap = await getDoc(doc(db, "publicCertificates", id));
          if (cacheSnap.exists()) {
            return { found: true, code: id, source: "ONLINE", data: cacheSnap.data() };
          }
        } catch (_) {}
      }
    }

    // Fallback search in local workspace cases/courses if not yet published online
    const target = dashId || underscoreId;
    if (target) {
      const localCase = (state.cases || []).find(
        (c) => normalizeCertDocId(c.trackingCode) === target || normalizeCertDocId(c.caseNo) === target
      );
      if (localCase && (localCase.trackingCode || localCase.stage >= 4)) {
        return {
          found: true,
          code: target,
          source: "LOCAL",
          data: {
            certCode: localCase.trackingCode || localCase.caseNo,
            certType: "INSPECTION",
            workspaceName: state.workspace?.name || "",
            holderName: localCase.clientName || "",
            clientName: localCase.clientName || "",
            title: localCase.serviceName || "بازرسی فنی",
            issuedDateShamsi: localCase.issuedDateShamsi || localCase.dateShamsi || "",
            validUntilShamsi: localCase.validUntilShamsi || "",
            scoreOrResult: localCase.overallResult || "",
            durationOrRef: localCase.caseNo ? `پرونده ${localCase.caseNo}` : "",
            revoked: false
          }
        };
      }
      for (const crs of state.courses || []) {
        const att = (crs.attendees || []).find(
          (a) => normalizeCertDocId(a.certNumber || a.certNo || "") === target
        );
        if (att) {
          const avg = Math.round((((Number(att.theoryScore) || 0) + (Number(att.practicalScore) || 0)) / 2) * 10) / 10;
          const issued = att.issuedDate || att.issuedDateShamsi || "";
          return {
            found: true,
            code: target,
            source: "LOCAL",
            data: {
              certCode: att.certNumber || att.certNo || target,
              certType: "TRAINING",
              workspaceName: state.workspace?.name || "",
              holderName: att.name || att.fullName || "",
              clientName: att.clientName || crs.clientName || "",
              title: crs.title || "",
              issuedDateShamsi: issued,
              validUntilShamsi: issued ? addMonthsShamsi(issued, Number(crs.validMonths) || 12) : "",
              scoreOrResult: `${avg}`,
              durationOrRef: `${crs.durationHours || 8} ساعت (${crs.courseCode || ""})`,
              revoked: false
            }
          };
        }
      }
    }
    if (serverError) {
      throw serverError;
    }
    return { found: false, code: dashId || String(rawInput || "").trim(), data: null };
  },

  async syncAllCertificatesOnline() {
    try {
      const ws = state.workspace;
      if (!ws) return 0;
      let count = 0;
      for (const c of state.cases || []) {
        const rawCode = c.trackingCode || (c.stage >= 4 ? c.caseNo : "");
        if (!rawCode) continue;
        const issued = c.issuedDateShamsi || c.dateShamsi || todayShamsi();
        await actions.upsertPublicCertificate({
          certCode: rawCode,
          certType: "INSPECTION",
          workspaceName: ws.name,
          holderName: c.clientName || c.serviceName || "بازرسی فنی",
          clientName: c.clientName || "",
          title: c.serviceName || "بازرسی و ارزیابی ایمنی",
          issuedDateShamsi: issued,
          validUntilShamsi: c.validUntilShamsi || addMonthsShamsi(issued, 12),
          scoreOrResult: c.overallResult === "PASS"
            ? "تأیید و منطبق با استاندارد"
            : c.overallResult === "FAIL"
              ? "عدم انطباق / نیازمند اصلاح"
              : c.overallResult === "CONDITIONAL"
                ? "مشروط به رفع نقص"
                : (c.overallResult || "تأیید و منطبق با استاندارد"),
          durationOrRef: c.caseNo ? `پرونده ${c.caseNo}` : "",
          revoked: false
        });
        count += 1;
      }
      for (const crs of state.courses || []) {
        for (const att of crs.attendees || []) {
          const rawCode = att.certNumber || att.certNo || "";
          if (!rawCode && !att.certIssued && !att.certificateIssued) continue;
          const code = rawCode || `${ws.certPrefix || "PIP"}-${crs.courseCode}-${count + 1}`;
          const issued = att.issuedDate || att.issuedDateShamsi || todayShamsi();
          const avg = Math.round((((Number(att.theoryScore) || 0) + (Number(att.practicalScore) || 0)) / 2) * 10) / 10;
          await actions.upsertPublicCertificate({
            certCode: code,
            certType: "TRAINING",
            workspaceName: ws.name,
            holderName: att.name || att.fullName || "",
            clientName: att.clientName || crs.clientName || "",
            title: crs.title || "",
            issuedDateShamsi: issued,
            validUntilShamsi: addMonthsShamsi(issued, Number(crs.validMonths) || 12),
            scoreOrResult: `${avg}`,
            durationOrRef: `${crs.durationHours || 8} ساعت (${crs.courseCode || ""})`,
            revoked: false
          });
          count += 1;
        }
      }
      toast(`${toPersianDigits(count)} گواهینامه در سامانه استعلام آنلاین همگام‌سازی شد ✓`);
      return count;
    } catch (e) {
      toast(e?.message || "خطا در همگام‌سازی گواهینامه‌ها");
      return 0;
    }
  },

  async savePublicSite(draft) {
    const ws = state.workspace;
    if (!ws || !state.perm.isAdmin) throw new Error("فقط مدیر سیستم مجاز به ویرایش وب‌سایت عمومی است.");
    const clean = normalizePublicSitePayload(draft, ws);
    const bytes = estimatePublicSiteBytes(clean);
    if (bytes > 800000) {
      throw new Error(`حجم داده‌های سایت (${Math.round(bytes / 1024)} KB) از سقف ۷۸۰ کیلوبایت بیشتر است؛ لطفاً برخی تصاویر یا لوگوها را کاهش دهید.`);
    }
    const siteRef = doc(db, "publicSites", "main");
    let existingSnap;
    try {
      existingSnap = await getDocFromServer(siteRef);
    } catch (_) {
      existingSnap = await getDoc(siteRef);
    }
    if (existingSnap.exists()) {
      const ex = existingSnap.data();
      if (ex.workspaceId && ex.workspaceId !== ws.id) {
        await deleteDoc(siteRef);
        await setDoc(siteRef, {
          ...clean,
          workspaceId: ws.id,
          createdByUid: state.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      } else {
        const { siteId: _omit, ...updatable } = clean;
        await updateDoc(siteRef, {
          ...updatable,
          updatedAt: serverTimestamp()
        });
      }
    } else {
      await setDoc(siteRef, {
        ...clean,
        workspaceId: ws.id,
        createdByUid: state.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
    state.publicSite = clean;
    toast("محتوای وب‌سایت عمومی شرکت با موفقیت منتشر شد ✓");
    renderApp();
  },

  async switchActiveWorkspace(wsId) {
    const target = state.workspaces.find((w) => w.id === wsId);
    if (!target) return toast("فضای کاری انتخاب‌شده یافت نشد.");
    try {
      await ensureUserProfile(auth.currentUser);
      await updateDoc(doc(db, "users", state.uid), { activeWorkspaceId: target.id, updatedAt: serverTimestamp() });
      state.userProfile = { ...(state.userProfile || {}), activeWorkspaceId: target.id };
      reconcileActiveWorkspace(true);
      renderApp();
      toast(`فضای کاری روی «${target.name}» قرار گرفت ✓`);
    } catch (err) {
      toast(err?.message || "خطا در تغییر فضای کاری فعال");
    }
  },

  async deleteExtraWorkspace(wsId) {
    const target = state.workspaces.find((w) => w.id === wsId);
    if (!target) return toast("فضای کاری مورد نظر یافت نشد.");
    if (target.id === state.workspace?.id) {
      return toast("امکان حذف فضای کاری فعال فعلی وجود ندارد.");
    }
    if (target.ownerUid !== state.uid) {
      return toast("فقط سازنده و مالک اصلی فضای کاری می‌تواند آن را از سرور حذف کند.");
    }
    const uid = state.uid;
    const wsRef = doc(db, "workspaces", wsId);
    try {
      const deleteDocsSnap = async (snap) => {
        const refs = snap.docs.map((d) => d.ref);
        for (let i = 0; i < refs.length; i += 25) {
          await Promise.all(refs.slice(i, i + 25).map((r) => deleteDoc(r)));
        }
      };

      const casesSnap = await getDocs(query(collection(db, "workspaces", wsId, "cases"), where("memberUids", "array-contains", uid)));
      for (const cDoc of casesSnap.docs) {
        const phSnap = await getDocs(query(collection(db, "workspaces", wsId, "cases", cDoc.id, "photos"), where("memberUids", "array-contains", uid)));
        await deleteDocsSnap(phSnap);
        const plSnap = await getDocs(query(collection(db, "workspaces", wsId, "cases", cDoc.id, "projectPlans"), where("memberUids", "array-contains", uid)));
        await deleteDocsSnap(plSnap);
      }
      await deleteDocsSnap(casesSnap);

      const contractsSnap = await getDocs(query(collection(db, "workspaces", wsId, "contracts"), where("memberUids", "array-contains", uid)));
      for (const ctDoc of contractsSnap.docs) {
        for (const subCol of ["statements", "subcontracts", "subcontractStatements", "dailyLogs"]) {
          const subSnap = await getDocs(query(collection(db, "workspaces", wsId, "contracts", ctDoc.id, subCol), where("memberUids", "array-contains", uid)));
          await deleteDocsSnap(subSnap);
        }
      }
      await deleteDocsSnap(contractsSnap);

      const memberCols = [
        "clients", "staff", "services", "equipment", "courses",
        "nonConformities", "pettyCash", "officeLetters",
        "leaveRequests", "meetingMinutes", "officeTasks", "inspectionLicenses"
      ];
      for (const col of memberCols) {
        const snap = await getDocs(query(collection(db, "workspaces", wsId, col), where("memberUids", "array-contains", uid)));
        await deleteDocsSnap(snap);
      }

      const financeCols = ["cheques", "suppliers", "purchases", "payrollRuns"];
      for (const col of financeCols) {
        try {
          const snap = await getDocs(query(collection(db, "workspaces", wsId, col), where("financeUids", "array-contains", uid)));
          await deleteDocsSnap(snap);
        } catch (_) {}
      }

      const invSnap = await getDocs(query(collection(db, "workspaceInvites"), where("createdByUid", "==", uid)));
      const wsInvRefs = invSnap.docs.filter((d) => d.data()?.workspaceId === wsId).map((d) => d.ref);
      for (let i = 0; i < wsInvRefs.length; i += 25) {
        await Promise.all(wsInvRefs.slice(i, i + 25).map((r) => deleteDoc(r)));
      }

      const examsSnap = await getDocs(query(collection(db, "publicExams"), where("memberUids", "array-contains", uid)));
      for (const exDoc of examsSnap.docs) {
        if (exDoc.data()?.workspaceId !== wsId) continue;
        const partSnap = await getDocs(query(collection(db, "publicExams", exDoc.id, "participants"), where("memberUids", "array-contains", uid)));
        await deleteDocsSnap(partSnap);
        await deleteDoc(exDoc.ref);
      }

      try {
        const siteRef = doc(db, "publicSites", "main");
        const siteSnap = await getDocFromServer(siteRef).catch(() => getDoc(siteRef));
        if (siteSnap.exists() && siteSnap.data()?.workspaceId === wsId) {
          await deleteDoc(siteRef);
        }
      } catch (_) {}

      await deleteDoc(wsRef);
      if (state.workspace?.id) {
        await ensureUserProfile(auth.currentUser);
        await updateDoc(doc(db, "users", uid), {
          activeWorkspaceId: state.workspace.id,
          updatedAt: serverTimestamp()
        });
      }
      state.workspaces = state.workspaces.filter((w) => w.id !== wsId);
      renderApp();
      toast("فضای کاری اضافی با موفقیت از سرور حذف شد و سامانه یکپارچه گردید ✓");
    } catch (err) {
      toast(err?.message || "خطا در حذف فضای کاری اضافی");
    }
  },

  async leaveExtraWorkspace(wsId) {
    const target = state.workspaces.find((w) => w.id === wsId);
    if (!target) return toast("فضای کاری مورد نظر یافت نشد.");
    if (target.id === state.workspace?.id) {
      return toast("امکان لغو عضویت از فضای کاری فعال فعلی وجود ندارد.");
    }
    const uid = state.uid;
    try {
      const nextMembers = (target.memberUids || []).filter((x) => x !== uid);
      const nextAdmins = (target.adminUids || []).filter((x) => x !== uid);
      const nextAccountants = (target.accountantUids || []).filter((x) => x !== uid);
      const nextProjectManagers = (target.projectManagerUids || []).filter((x) => x !== uid);
      const nextAdminOfficers = (target.adminOfficerUids || []).filter((x) => x !== uid);
      const nextInspectors = (target.inspectorUids || []).filter((x) => x !== uid);
      const nextInstructors = (target.instructorUids || []).filter((x) => x !== uid);
      await updateDoc(doc(db, "workspaces", wsId), {
        memberUids: nextMembers,
        adminUids: nextAdmins,
        accountantUids: nextAccountants,
        projectManagerUids: nextProjectManagers,
        adminOfficerUids: nextAdminOfficers,
        inspectorUids: nextInspectors,
        instructorUids: nextInstructors,
        updatedAt: serverTimestamp()
      });
      if (state.workspace?.id) {
        await ensureUserProfile(auth.currentUser);
        await updateDoc(doc(db, "users", uid), {
          activeWorkspaceId: state.workspace.id,
          updatedAt: serverTimestamp()
        });
      }
      state.workspaces = state.workspaces.filter((w) => w.id !== wsId);
      renderApp();
      toast("عضویت شما در فضای کاری اضافی لغو شد ✓");
    } catch (err) {
      toast(err?.message || "خطا در لغو عضویت فضای کاری");
    }
  }
};

// ==================== NAVIGATION & MAIN RENDERING ====================

function getNavItems(perm) {
  const items = [];
  if (perm.canAccessDashboard) items.push({ key: "DASHBOARD", label: "داشبورد", icon: "📊" });
  if (perm.canAccessCases) items.push({ key: "CASES", label: "بازرسی و پرونده", icon: "🛡️" });
  if (perm.canAccessContracting) items.push({ key: "CONTRACTING", label: "پیمانکاری / ستاد", icon: "🏗️" });
  if (perm.canAccessCourses) items.push({ key: "COURSES", label: "آموزش و آزمون", icon: "🎓" });
  if (perm.canAccessAdminOffice) items.push({ key: "ADMIN_HR", label: "اداری و پرسنل", icon: "📁" });
  if (perm.canAccessAccountingOrSelfPettyCash) items.push({ key: "ACCOUNTING", label: "مالی و حسابداری", icon: "💰" });
  if (perm.canAccessManage) items.push({ key: "MANAGE", label: "مدیریت و تنظیمات", icon: "⚙️" });
  return items;
}

function showJoinWorkspaceModal() {
  openModal(
    "اتصال به فضای کاری دیگر با کد دعوت",
    `
      <div class="field"><label>کد دعوت (مثال: PIP-A1B2C3) *</label>
        <input class="input input-ltr" id="joinWsCodeInp" placeholder="PIP-XXXXXX" style="text-align:center;font-weight:700;" />
      </div>
    `,
    `<button class="btn btn-outline" id="jwCancel">انصراف</button><button class="btn btn-primary" id="jwConfirm">اتصال به فضای کاری</button>`
  );
  document.getElementById("jwCancel").onclick = closeModal;
  document.getElementById("jwConfirm").onclick = async () => {
    const code = document.getElementById("joinWsCodeInp").value;
    if (!code.trim()) return toast("کد دعوت را وارد کنید.");
    try {
      await joinWorkspaceByInvite(code);
      closeModal();
      toast("به فضای کاری جدید متصل شدید ✓");
    } catch (e) {
      toast(e.message);
    }
  };
}

async function isAuthHandlerReachable(timeoutMs = 3500) {
  const ctrl = typeof AbortController !== "undefined" ? new AbortController() : null;
  const timer = ctrl ? setTimeout(() => ctrl.abort(), timeoutMs) : null;
  try {
    await fetch(`https://${FIREBASE_CONFIG.authDomain}/__/auth/handler`, {
      mode: "no-cors",
      cache: "no-store",
      signal: ctrl?.signal
    });
    return true;
  } catch (_) {
    return false;
  } finally {
    if (timer) clearTimeout(timer);
  }
}

function mapAuthErrorFa(err) {
  const code = err?.code || "";
  switch (code) {
    case "auth/too-many-requests":
      return "تعداد تلاش‌ها زیاد بود؛ چند دقیقه دیگر دوباره تلاش کنید.";
    case "auth/unauthorized-domain":
      return `دامنه ${window.location.hostname} در Firebase Authentication ← Settings ← Authorized domains ثبت نشده است.`;
    case "auth/network-request-failed":
      return "خطا در برقراری ارتباط شبکه با سرور احراز هویت. اتصال اینترنت یا فیلترشکن خود را بررسی کنید.";
    case "auth/popup-closed-by-user":
    case "auth/cancelled-popup-request":
      return "پنجره ورود گوگل قبل از تکمیل بسته شد.";
    case "auth/invalid-credential":
    case "auth/wrong-password":
    case "auth/user-not-found":
      return "ایمیل یا رمز عبور اشتباه است. نکته مهم: اگر قبلاً فقط با دکمه گوگل وارد می‌شدید و هنوز برای سامانه رمز عبور نساخته‌اید، از دکمه «فراموشی / ساخت رمز عبور» استفاده کنید (رمز جیمیل گوگل با رمز سامانه یکی نیست).";
    case "auth/email-already-in-use":
      return "این ایمیل قبلاً ثبت شده است؛ اگر رمز عبور ندارید از «فراموشی رمز عبور» استفاده کنید.";
    case "auth/weak-password":
      return "رمز عبور باید حداقل ۶ کاراکتر باشد.";
    case "auth/invalid-email":
      return "فرمت ایمیل واردشده معتبر نیست.";
    case "auth/user-disabled":
      return "این حساب کاربری غیرفعال شده است.";
    case "auth/missing-email":
      return "لطفاً ابتدا ایمیل خود را وارد کنید.";
    case "auth/requires-recent-login":
      return "برای تغییر امنیت حساب، یک بار از سامانه خارج شده و مجدد وارد شوید.";
    case "auth/operation-not-allowed":
      return "روش ورود Email/Password در Firebase Authentication ← Sign-in method هنوز فعال نشده است.";
    default:
      return err?.message || "خطا در ورود به حساب کاربری.";
  }
}

async function runConnectionDiagnostics() {
  state.netDiagBusy = true;
  state.netDiagResult = "در حال بررسی اتصال مستقیم به سرورهای فایربیس...";
  renderAuthOrOnboarding();

  const checkUrl = async (label, url, opts = {}) => {
    const ctrl = typeof AbortController !== "undefined" ? new AbortController() : null;
    const t = ctrl ? setTimeout(() => ctrl.abort(), 5000) : null;
    const started = Date.now();
    try {
      const res = await fetch(url, { cache: "no-store", signal: ctrl?.signal, ...opts });
      const ms = Date.now() - started;
      return `${label}: متصل ✓ (${res.status} - ${ms}ms)`;
    } catch (e) {
      const msg = e?.name === "AbortError" ? "پاسخ دریافت نشد (Timeout)" : (e?.message || "قطع");
      return `${label}: ناموفق ✕ (${msg})`;
    } finally {
      if (t) clearTimeout(t);
    }
  };

  const results = await Promise.all([
    checkUrl("پایگاه‌داده مستقیم (Firestore)", `https://firestore.googleapis.com/v1/projects/${FIREBASE_CONFIG.projectId}/databases/${FIRESTORE_DATABASE_ID}/documents/publicSites/main`),
    checkUrl("سرویس احراز هویت (Identity)", `https://identitytoolkit.googleapis.com/v1/projects?key=${encodeURIComponent(FIREBASE_CONFIG.apiKey)}`)
  ]);

  state.netDiagBusy = false;
  state.netDiagResult = results.join("\n");
  renderAuthOrOnboarding();
}

function showSetAccountPasswordModal() {
  const user = auth?.currentUser;
  if (!user) return toast("ابتدا وارد حساب خود شوید.");
  const hasPasswordProvider = (user.providerData || []).some((p) => p?.providerId === "password");
  openModal(
    hasPasswordProvider ? "تغییر رمز عبور حساب (ورود با ایمیل)" : "تنظیم رمز عبور برای ورود با ایمیل",
    `
      <div class="alert alert-teal" style="margin-bottom:12px;">
        با تنظیم رمز عبور برای ایمیل <strong dir="ltr">${escHtml(user.email || "-")}</strong>، از این به بعد می‌توانید علاوه بر دکمه گوگل، مستقیم با ایمیل و رمز عبور نیز وارد سامانه شوید.
      </div>
      <div class="field">
        <label>رمز عبور جدید (حداقل ۶ کاراکتر) *</label>
        <input class="input input-ltr" id="accPassInp1" type="password" autocomplete="new-password" placeholder="حداقل ۶ کاراکتر" />
      </div>
      <div class="field">
        <label>تکرار رمز عبور جدید *</label>
        <input class="input input-ltr" id="accPassInp2" type="password" autocomplete="new-password" placeholder="تکرار رمز عبور" />
      </div>
    `,
    `<button class="btn btn-outline" id="accPassCancel">انصراف</button><button class="btn btn-primary" id="accPassSave">ذخیره رمز عبور</button>`
  );
  document.getElementById("accPassCancel").onclick = closeModal;
  document.getElementById("accPassSave").onclick = async () => {
    const p1 = document.getElementById("accPassInp1").value || "";
    const p2 = document.getElementById("accPassInp2").value || "";
    if (p1.length < 6) return toast("رمز عبور باید حداقل ۶ کاراکتر باشد.");
    if (p1 !== p2) return toast("رمز عبور و تکرار آن یکسان نیستند.");
    if (!user.email) return toast("این حساب فاقد ایمیل است.");
    const btn = document.getElementById("accPassSave");
    if (btn) btn.disabled = true;
    try {
      if (hasPasswordProvider) {
        await updatePassword(user, p1);
      } else {
        try {
          const cred = EmailAuthProvider.credential(user.email, p1);
          await linkWithCredential(user, cred);
        } catch (linkErr) {
          if (linkErr?.code === "auth/provider-already-linked") {
            await updatePassword(user, p1);
          } else {
            throw linkErr;
          }
        }
      }
      closeModal();
      toast("رمز عبور با موفقیت تنظیم شد؛ اکنون ورود بدون گوگل فعال است ✓");
    } catch (err) {
      toast(mapAuthErrorFa(err));
      if (btn) btn.disabled = false;
    }
  };
}

function mountDirectGoogleButton() {
  const wrap = document.getElementById("gisGoogleBtnWrap");
  if (!wrap) return;
  const initGis = () => {
    const g = window.google?.accounts?.id;
    if (!g || !GOOGLE_WEB_CLIENT_ID) return false;
    try {
      g.initialize({
        client_id: GOOGLE_WEB_CLIENT_ID,
        use_fedcm_for_prompt: false,
        callback: async (response) => {
          if (!response?.credential) return;
          state.authBusy = true;
          state.authError = "";
          state.authNotice = "";
          renderAuthOrOnboarding();
          try {
            const cred = GoogleAuthProvider.credential(response.credential);
            await signInWithCredential(auth, cred);
          } catch (err) {
            state.authBusy = false;
            state.authError = mapAuthErrorFa(err);
            renderAuthOrOnboarding();
          }
        }
      });
      wrap.innerHTML = "";
      g.renderButton(wrap, {
        theme: "filled_blue",
        size: "large",
        shape: "pill",
        text: "signin_with",
        locale: "fa",
        width: 280
      });
      return true;
    } catch (_) {
      return false;
    }
  };
  if (!initGis()) {
    let attempts = 0;
    const t = setInterval(() => {
      attempts += 1;
      if (initGis()) {
        clearInterval(t);
      } else if (attempts >= 8) {
        clearInterval(t);
        if (!wrap.querySelector("iframe")) {
          wrap.innerHTML = `<span class="muted" style="font-size:0.78rem;">دکمه یک‌کلیکی گوگل بدون VPN در دسترس نیست.</span>`;
        }
      }
    }, 450);
  }
}

function renderAuthOrOnboarding() {
  document.getElementById("appShell").style.display = "none";
  const authBox = document.getElementById("authContainer");
  authBox.style.display = "block";

  if (!state.user) {
    setSyncStatus("offline", "در انتظار ورود");
    const mode = state.authMode || "LOGIN";
    authBox.innerHTML = `
      <div class="card">
        <div class="badge badge-teal">نسخه تحت وب سامانه ERP شرکت • مسیر پرسرعت</div>
        <h1 class="page-title" style="margin-top:10px;">
          ${mode === "REGISTER" ? "ثبت‌نام همکار جدید" : mode === "RESET" ? "ساخت یا بازیابی رمز عبور" : "ورود همکاران و مدیران"}
        </h1>
        <p class="muted">
          ${mode === "REGISTER"
            ? "مشخصات خود را وارد کنید و کد دعوت دریافت‌شده از مدیر (مانند PIP-XXXXXX) را بنویسید:"
            : mode === "RESET"
              ? "ایمیل (یا جیمیل) خود را وارد کنید تا لینک ساخت/تغییر رمز عبور برایتان ارسال شود. اگر قبلاً فقط با گوگل وارد می‌شدید، همین روش برای شما رمز عبور می‌سازد:"
              : "با ایمیل و رمز عبور سامانه (بدون نیاز به فیلترشکن) یا با حساب گوگل وارد شوید:"}
        </p>
        ${state.pendingInviteCode ? `
          <div class="alert alert-emerald">
            کد دعوت <strong>${escHtml(state.pendingInviteCode)}</strong> شناسایی شد؛ بلافاصله پس از ورود به شرکت متصل می‌شوید.
          </div>
        ` : ""}
        ${state.authNotice ? `<div class="alert alert-emerald">${escHtml(state.authNotice)}</div>` : ""}
        ${state.authError ? `<div class="alert alert-crimson">${escHtml(state.authError)}</div>` : ""}

        ${mode === "LOGIN" ? `
          <form id="emailLoginForm" style="margin-top:10px;">
            <div class="field">
              <label>ایمیل سازمانی یا جیمیل</label>
              <input class="input input-ltr" id="emailLoginInp" type="email" required autocomplete="username" placeholder="name@gmail.com" value="${escHtml(state.lastEnteredEmail || "")}" />
            </div>
            <div class="field">
              <label>رمز عبور سامانه</label>
              <input class="input input-ltr" id="passLoginInp" type="password" required autocomplete="current-password" placeholder="••••••" />
            </div>
            <button type="submit" class="btn btn-primary" id="emailLoginSubmitBtn" style="width:100%;min-height:48px;font-size:1rem;" ${state.authBusy ? "disabled" : ""}>
              ${state.authBusy ? "در حال بررسی و ورود..." : "ورود با ایمیل و رمز عبور"}
            </button>
          </form>
          <div style="display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap;margin:10px 0 4px;">
            <button type="button" class="btn btn-outline btn-sm" id="switchToRegBtn">ثبت‌نام با کد دعوت</button>
            <button type="button" class="btn btn-outline btn-sm" id="switchToResetBtn">فراموشی / ساخت رمز عبور</button>
          </div>
        ` : mode === "REGISTER" ? `
          <form id="emailRegForm" style="margin-top:10px;">
            <div class="field">
              <label>نام و نام خانوادگی *</label>
              <input class="input" id="regNameInp" type="text" required placeholder="مثال: علی رضایی" />
            </div>
            <div class="field">
              <label>ایمیل *</label>
              <input class="input input-ltr" id="regEmailInp" type="email" required autocomplete="email" placeholder="name@example.com" />
            </div>
            <div class="field">
              <label>رمز عبور (حداقل ۶ کاراکتر) *</label>
              <input class="input input-ltr" id="regPassInp" type="password" required minlength="6" autocomplete="new-password" placeholder="حداقل ۶ کاراکتر" />
            </div>
            <div class="field">
              <label>کد دعوت همکاران (اختیاری - مثال: PIP-A1B2C3)</label>
              <input class="input input-ltr" id="regInviteInp" style="text-align:center;font-weight:700;" placeholder="PIP-XXXXXX" value="${escHtml(state.pendingInviteCode || "")}" />
            </div>
            <button type="submit" class="btn btn-primary" style="width:100%;min-height:48px;font-size:1rem;" ${state.authBusy ? "disabled" : ""}>
              ${state.authBusy ? "در حال ساخت حساب..." : "ثبت‌نام و ورود به سامانه"}
            </button>
          </form>
          <div style="margin:10px 0 4px;text-align:center;">
            <button type="button" class="btn btn-outline btn-sm" id="switchToLoginBtn" style="width:100%;">حساب دارید؟ بازگشت به ورود</button>
          </div>
        ` : `
          <form id="emailResetForm" style="margin-top:10px;">
            <div class="field">
              <label>ایمیل یا جیمیل حساب کاربری *</label>
              <input class="input input-ltr" id="resetEmailInp" type="email" required placeholder="name@gmail.com" value="${escHtml(state.lastEnteredEmail || "")}" />
            </div>
            <button type="submit" class="btn btn-primary" style="width:100%;min-height:46px;" ${state.authBusy ? "disabled" : ""}>
              ${state.authBusy ? "در حال ارسال..." : "ارسال ایمیل ساخت / بازیابی رمز عبور"}
            </button>
          </form>
          <div style="margin:10px 0 4px;text-align:center;">
            <button type="button" class="btn btn-outline btn-sm" id="switchToLoginBtn" style="width:100%;">بازگشت به صفحه ورود</button>
          </div>
        `}

        <div style="display:flex;align-items:center;gap:10px;margin:14px 0 10px;">
          <div style="flex:1;height:1px;background:var(--border);"></div>
          <span class="muted" style="font-size:0.78rem;">یا ورود از طریق گوگل</span>
          <div style="flex:1;height:1px;background:var(--border);"></div>
        </div>

        <div id="gisGoogleBtnWrap" style="display:flex;justify-content:center;align-items:center;min-height:36px;margin-top:8px;">
          <span class="muted" style="font-size:0.76rem;">در حال بررسی ورود سریع گوگل...</span>
        </div>

        <div style="margin-top:14px;text-align:center;">
          <a href="./index.html" class="muted" style="font-size:0.84rem;">فراگیر هستید؟ ورود به صفحه آزمون آنلاین ←</a>
        </div>
      </div>
    `;

    mountDirectGoogleButton();

    document.getElementById("switchToRegBtn")?.addEventListener("click", () => {
      state.authMode = "REGISTER";
      state.authError = "";
      state.authNotice = "";
      renderAuthOrOnboarding();
    });
    document.getElementById("switchToResetBtn")?.addEventListener("click", () => {
      const typed = document.getElementById("emailLoginInp")?.value?.trim();
      if (typed) state.lastEnteredEmail = typed;
      state.authMode = "RESET";
      state.authError = "";
      state.authNotice = "";
      renderAuthOrOnboarding();
    });
    document.getElementById("switchToLoginBtn")?.addEventListener("click", () => {
      state.authMode = "LOGIN";
      state.authError = "";
      state.authNotice = "";
      renderAuthOrOnboarding();
    });

    document.getElementById("emailLoginForm")?.addEventListener("submit", async (e) => {
      e.preventDefault();
      const email = document.getElementById("emailLoginInp").value.trim();
      const pass = document.getElementById("passLoginInp").value || "";
      state.lastEnteredEmail = email;
      if (!email || !pass) return;
      state.authBusy = true;
      state.authError = "";
      state.authNotice = "";
      renderAuthOrOnboarding();
      try {
        await signInWithEmailAndPassword(auth, email, pass);
      } catch (err) {
        state.authBusy = false;
        state.authError = mapAuthErrorFa(err);
        renderAuthOrOnboarding();
      }
    });

    document.getElementById("emailRegForm")?.addEventListener("submit", async (e) => {
      e.preventDefault();
      const name = document.getElementById("regNameInp").value.trim();
      const email = document.getElementById("regEmailInp").value.trim();
      const pass = document.getElementById("regPassInp").value || "";
      const rawInv = document.getElementById("regInviteInp").value || "";
      const normInv = normalizeInviteCode(rawInv);
      if (normInv) {
        state.pendingInviteCode = normInv;
        try { sessionStorage.setItem("pip_pending_invite", normInv); } catch (_) {}
      }
      state.authBusy = true;
      state.authError = "";
      state.authNotice = "";
      state.pendingDisplayName = name;
      renderAuthOrOnboarding();
      try {
        const cred = await createUserWithEmailAndPassword(auth, email, pass);
        if (name && cred?.user) {
          await updateProfile(cred.user, { displayName: name }).catch(() => {});
        }
      } catch (err) {
        state.pendingDisplayName = "";
        state.authBusy = false;
        state.authError = mapAuthErrorFa(err);
        renderAuthOrOnboarding();
      }
    });

    document.getElementById("emailResetForm")?.addEventListener("submit", async (e) => {
      e.preventDefault();
      const email = document.getElementById("resetEmailInp").value.trim();
      state.lastEnteredEmail = email;
      if (!email) return;
      state.authBusy = true;
      state.authError = "";
      state.authNotice = "";
      renderAuthOrOnboarding();
      try {
        await sendPasswordResetEmail(auth, email);
        state.authBusy = false;
        state.authMode = "LOGIN";
        state.authNotice = "لینک ساخت / تغییر رمز عبور به ایمیل شما ارسال شد؛ پوشه Inbox و Spam را بررسی کنید، رمز دلخواه را ثبت کرده و سپس با همین ایمیل وارد شوید.";
        renderAuthOrOnboarding();
      } catch (err) {
        state.authBusy = false;
        state.authError = mapAuthErrorFa(err);
        renderAuthOrOnboarding();
      }
    });

    return;
  }

  if (state.wsLoading || state.wsLoadError || !state.userProfileLoaded || !state.workspacesLoaded) {
    setSyncStatus(state.wsLoadError ? "offline" : "pending", state.wsLoadError ? "خطا در دریافت فضای کاری" : "در حال دریافت فضای کاری...");
    authBox.innerHTML = `
      <div class="card">
        <div class="section-header" style="margin-bottom:8px;">
          <div>
            <div class="badge ${state.wsLoadError ? "badge-amber" : "badge-teal"}">
              ${state.wsLoadError ? "اختلال در ارتباط با پایگاه‌داده" : "احراز هویت موفق ✓"}
            </div>
            <h2 class="page-title" style="margin-top:8px;">
              ${state.wsLoadError ? "دریافت اطلاعات فضای کاری انجام نشد" : "در حال دریافت اطلاعات فضای کاری..."}
            </h2>
            <div class="muted">${escHtml(state.user.email || state.user.displayName)}</div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button class="btn btn-outline btn-sm" id="wsLoadSetPassBtn">🔑 رمز عبور</button>
            <button class="btn btn-outline btn-sm" id="wsLoadLogoutBtn">خروج</button>
          </div>
        </div>
        ${state.wsLoadError ? `<div class="alert alert-crimson">${escHtml(state.wsLoadError)}</div>` : ""}
        ${state.wsSlowHint && !state.wsLoadError ? `
          <div class="alert alert-amber">
            دریافت اطلاعات از سرور کمی طولانی شد. می‌توانید اتصال اینترنت را بررسی کرده یا دکمه «تلاش مجدد» را بزنید.
          </div>
        ` : ""}
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
          <button type="button" class="btn btn-primary" id="wsRetryLoadBtn">تلاش مجدد اتصال</button>
          <button type="button" class="btn btn-outline" id="wsDiagBtn" ${state.netDiagBusy ? "disabled" : ""}>
            ${state.netDiagBusy ? "در حال تست..." : "بررسی وضعیت اتصال سرور"}
          </button>
        </div>
        ${state.netDiagResult ? `
          <pre dir="ltr" style="margin-top:10px;padding:10px;border-radius:10px;background:#0f172a;color:#e2e8f0;font-size:0.75rem;white-space:pre-wrap;text-align:left;">${escHtml(state.netDiagResult)}</pre>
        ` : ""}
      </div>
    `;
    document.getElementById("wsLoadSetPassBtn").onclick = showSetAccountPasswordModal;
    document.getElementById("wsLoadLogoutBtn").onclick = () => signOut(auth);
    document.getElementById("wsDiagBtn").onclick = runConnectionDiagnostics;
    document.getElementById("wsRetryLoadBtn").onclick = () => {
      if (state.user) startWorkspaceSubscription(state.user);
    };
    return;
  }

  setSyncStatus("online", "احراز هویت انجام شد ✓");
  authBox.innerHTML = `
    <div class="card">
      <div class="section-header" style="margin-bottom:6px;">
        <div>
          <h2 class="page-title">پیوستن به فضای کاری شرکت</h2>
          <div class="muted">${escHtml(state.user.email || state.user.displayName)}</div>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          <button class="btn btn-outline btn-sm" id="onboardSetPassBtn">🔑 رمز عبور</button>
          <button class="btn btn-outline btn-sm" id="logoutBtn">خروج از حساب</button>
        </div>
      </div>
      ${state.authError ? `<div class="alert alert-crimson">${escHtml(state.authError)}</div>` : ""}
      <p class="muted">
        کد دعوت دریافت‌شده از مدیر سیستم (مانند <strong style="direction:ltr;">PIP-A1B2C3</strong>) را وارد کنید تا متناسب با نقش شما وارد نرم‌افزار شوید:
      </p>
      <div class="field">
        <label>کد دعوت همکاران</label>
        <input class="input input-ltr" id="onboardInviteInp" style="text-align:center;font-weight:700;" placeholder="PIP-XXXXXX" value="${escHtml(state.pendingInviteCode || "")}" />
      </div>
      <button class="btn btn-primary" id="joinInviteBtn" style="width:100%;" ${state.authBusy ? "disabled" : ""}>
        ${state.authBusy ? "در حال اتصال و دریافت اطلاعات..." : "تأیید کد دعوت و ورود به سامانه"}
      </button>
    </div>
  `;

  document.getElementById("onboardSetPassBtn").onclick = showSetAccountPasswordModal;
  document.getElementById("logoutBtn").onclick = () => signOut(auth);
  document.getElementById("joinInviteBtn").onclick = async () => {
    const code = document.getElementById("onboardInviteInp").value;
    state.authBusy = true;
    state.authError = "";
    renderAuthOrOnboarding();
    try {
      await joinWorkspaceByInvite(code);
      toast("با موفقیت به فضای کاری شرکت متصل شدید ✓");
    } catch (err) {
      state.authError = err?.message || "خطا در پیوستن با کد دعوت";
    } finally {
      state.authBusy = false;
      renderAuthOrOnboarding();
    }
  };
}

function renderApp() {
  if (!state.user || !state.workspace) {
    renderAuthOrOnboarding();
    return;
  }

  document.getElementById("authContainer").style.display = "none";
  document.getElementById("appShell").style.display = "flex";

  const ws = state.workspace;
  const perm = state.perm;
  document.getElementById("hdrWorkspaceName").textContent = ws.name || "پرهام ایمن پرداز جنوب";
  document.getElementById("hdrUserMeta").textContent = `${state.user.displayName || state.user.email} • ${rolesLabelFa(perm.roles, true)}`;

  const syncSummary = getWebSyncSummary();
  const topActions = document.getElementById("topbarActions");
  topActions.innerHTML = `
    <button type="button" class="sync-pill" id="syncStatusPill" title="بررسی وضعیت همگام‌سازی و فضای کاری">
      <span class="sync-dot ${syncSummary.mode === "offline" ? "offline" : syncSummary.mode === "pending" ? "pending" : ""}" id="syncDot"></span>
      <span id="syncText">${escHtml(syncSummary.label)}</span>
    </button>
    ${state.workspaces.length > 1 ? `
      <button type="button" class="btn btn-sm" id="topbarMultiWsWarnBtn" style="background:rgba(245,158,11,0.22);border:1px solid rgba(245,158,11,0.55);color:#fef3c7;">
        ⚠️ ${toPersianDigits(state.workspaces.length)} فضای کاری (یکپارچه‌سازی)
      </button>
    ` : ""}
    <button class="btn btn-ghost btn-sm" id="topbarPasswordBtn">🔑 رمز عبور</button>
    <button class="btn btn-ghost btn-sm" id="topbarSignOutBtn">خروج</button>
    <button class="btn btn-ghost btn-sm erp-mobile-menu-btn" id="erpMobileMenuBtn" type="button" aria-label="منوی دسترسی کامل">منو ☰</button>
  `;

  document.getElementById("syncStatusPill").onclick = showWebSyncDiagnosticsModal;
  document.getElementById("topbarSignOutBtn").onclick = () => signOut(auth);
  document.getElementById("topbarPasswordBtn").onclick = showSetAccountPasswordModal;
  document.getElementById("topbarMultiWsWarnBtn")?.addEventListener("click", () => {
    state.activeNav = "MANAGE";
    state.ui.manageTab = "SETTINGS";
    renderApp();
  });

  const navItems = getNavItems(perm);
  if (!navItems.some((n) => n.key === state.activeNav)) {
    state.activeNav = navItems[0]?.key || "CASES";
  }

  document.getElementById("sidebarNav").innerHTML = navItems
    .map((n) => `<button class="nav-item ${state.activeNav === n.key ? "active" : ""}" data-nav="${n.key}"><span>${n.icon}</span><span>${n.label}</span></button>`)
    .join("");

  document.getElementById("bottomNav").innerHTML = navItems
    .map((n) => `<button class="bottom-nav-btn ${state.activeNav === n.key ? "active" : ""}" data-nav="${n.key}"><span>${n.icon}</span><span>${n.label}</span></button>`)
    .join("");

  const mobileDrawer = document.getElementById("erpMobileDrawer");
  if (mobileDrawer) {
    mobileDrawer.classList.remove("open");
    mobileDrawer.innerHTML = `
      ${navItems.map((n) => `<button type="button" class="erp-drawer-item ${state.activeNav === n.key ? "active" : ""}" data-nav="${n.key}"><span>${n.icon} ${n.label}</span><span>${state.activeNav === n.key ? "فعال" : "←"}</span></button>`).join("")}
      ${perm.isAdmin ? `<button type="button" class="erp-drawer-item" id="drawerWebsiteShortcut"><span>🌐 مدیریت و ویرایش سایت عمومی</span><span>←</span></button>` : ""}
      <button type="button" class="erp-drawer-item" id="drawerPasswordShortcut"><span>🔑 تنظیم / تغییر رمز عبور</span><span>←</span></button>
      <a class="erp-drawer-item" href="./index.html" target="_blank" rel="noopener"><span>🔗 مشاهده وب‌سایت عمومی شرکت</span><span>↗</span></a>
    `;
  }

  const mobileMenuBtn = document.getElementById("erpMobileMenuBtn");
  if (mobileMenuBtn && mobileDrawer) {
    mobileMenuBtn.onclick = () => mobileDrawer.classList.toggle("open");
  }
  const drawerPassBtn = document.getElementById("drawerPasswordShortcut");
  if (drawerPassBtn) {
    drawerPassBtn.onclick = () => {
      mobileDrawer?.classList.remove("open");
      showSetAccountPasswordModal();
    };
  }
  const drawerWebBtn = document.getElementById("drawerWebsiteShortcut");
  if (drawerWebBtn) {
    drawerWebBtn.onclick = () => {
      state.activeNav = "MANAGE";
      state.ui.manageSubTab = "WEBSITE";
      mobileDrawer?.classList.remove("open");
      renderApp();
    };
  }

  const main = document.getElementById("mainView");
  switch (state.activeNav) {
    case "DASHBOARD":
      main.innerHTML = renderDashboardView(state, actions);
      break;
    case "CASES":
      main.innerHTML = renderCasesView(state);
      break;
    case "CONTRACTING":
      main.innerHTML = renderContractingView(state);
      break;
    case "COURSES":
      main.innerHTML = renderCoursesView(state);
      break;
    case "ADMIN_HR":
      main.innerHTML = renderAdminOfficeView(state);
      break;
    case "ACCOUNTING":
      main.innerHTML = renderAccountingView(state);
      break;
    case "MANAGE":
      main.innerHTML = renderManageView(state);
      break;
    default:
      main.innerHTML = renderDashboardView(state, actions);
  }

  bindMainViewEvents();
}

function bindMainViewEvents() {
  document.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.onclick = () => {
      state.activeNav = btn.dataset.nav;
      document.getElementById("erpMobileDrawer")?.classList.remove("open");
      renderApp();
    };
  });

  const bindSearchInput = (id, setter) => {
    const inp = document.getElementById(id);
    if (!inp) return;
    inp.oninput = () => {
      const start = inp.selectionStart;
      const end = inp.selectionEnd;
      setter(inp.value);
      renderApp();
      const fresh = document.getElementById(id);
      if (fresh) {
        fresh.focus();
        try {
          if (start != null && end != null) fresh.setSelectionRange(start, end);
        } catch (_) {}
      }
    };
  };
  bindSearchInput("caseSearchInput", (v) => { state.ui.caseSearch = v; });
  bindSearchInput("contractSearchInput", (v) => { state.ui.contractSearch = v; });
  bindSearchInput("courseSearchInput", (v) => { state.ui.courseSearch = v; });
  bindSearchInput("accSearchInput", (v) => { state.ui.accSearch = v; });

  // Filter chips
  document.querySelectorAll("[data-case-mode]").forEach((b) => { b.onclick = () => { state.ui.caseModeFilter = b.dataset.caseMode; renderApp(); }; });
  document.querySelectorAll("[data-case-stage]").forEach((b) => { b.onclick = () => { state.ui.caseStageFilter = Number(b.dataset.caseStage); renderApp(); }; });
  document.querySelectorAll("[data-contract-domain]").forEach((b) => { b.onclick = () => { state.ui.contractDomainFilter = b.dataset.contractDomain; renderApp(); }; });
  document.querySelectorAll("[data-course-mode]").forEach((b) => { b.onclick = () => { state.ui.courseModeFilter = b.dataset.courseMode; renderApp(); }; });
  document.querySelectorAll("[data-admin-tab]").forEach((b) => { b.onclick = () => { state.ui.adminSubTab = b.dataset.adminTab; renderApp(); }; });
  document.querySelectorAll("[data-acc-tab]").forEach((b) => {
    b.onclick = () => {
      state.ui.accSubTab = b.dataset.accTab;
      if ((b.dataset.accTab === "SUB_LEDGERS" || b.dataset.accTab === "TAX") && (state.contracts || []).length) {
        const missing = state.contracts.filter((c) => !state.contractSubCache?.[c.id]);
        if (missing.length) {
          Promise.all(missing.map((c) => actions.loadContractSubcollections(c.id).catch(() => null))).then(() => renderApp());
        }
      }
      renderApp();
    };
  });
  document.querySelectorAll("[data-acc-cc]").forEach((b) => { b.onclick = () => { state.ui.accCcFilter = b.dataset.accCc; renderApp(); }; });
  document.querySelectorAll("[data-subledger-filter]").forEach((b) => { b.onclick = () => { state.ui.subLedgerFilter = b.dataset.subledgerFilter; renderApp(); }; });
  document.querySelectorAll("[data-tax-tab]").forEach((b) => { b.onclick = () => { state.ui.taxSubTab = b.dataset.taxTab; renderApp(); }; });
  document.querySelectorAll("[data-tax-year]").forEach((sel) => { sel.onchange = () => { state.ui.taxYear = Number(sel.value) || currentShamsiYear(); renderApp(); }; });
  document.querySelectorAll("[data-tax-quarter]").forEach((sel) => { sel.onchange = () => { state.ui.taxQuarter = Number(sel.value) || 0; renderApp(); }; });
  document.querySelectorAll("[data-manage-tab]").forEach((b) => { b.onclick = () => { state.ui.manageSubTab = b.dataset.manageTab; renderApp(); }; });

  // Open Detail Modals
  document.querySelectorAll("[data-open-case]").forEach((el) => {
    el.onclick = () => {
      const c = state.cases.find((x) => x.id === el.dataset.openCase);
      if (c) showCaseDetailModal({ ...c }, state, actions);
    };
  });
  document.querySelectorAll("[data-open-contract]").forEach((el) => {
    el.onclick = () => {
      const ct = state.contracts.find((x) => x.id === el.dataset.openContract);
      if (ct) showContractDetailModal({ ...ct }, state, actions);
    };
  });
  document.querySelectorAll("[data-open-course]").forEach((el) => {
    el.onclick = () => {
      const crs = state.courses.find((x) => x.id === el.dataset.openCourse);
      if (crs) showCourseDetailModal({ ...crs }, state, actions);
    };
  });

  // Seal Layout Studio triggers
  document.querySelectorAll("[data-open-seal-studio]").forEach((b) => {
    b.onclick = () => showSealLayoutStudioModal(state, actions, b.dataset.openSealStudio || "INVOICE");
  });

  // Primary Action buttons
  document.querySelectorAll("[data-act]").forEach((btn) => {
    btn.onclick = async () => {
      switch (btn.dataset.act) {
        case "new-case": return showCreateCaseModal(state, actions);
        case "new-contract": return showCreateContractModal(state, actions);
        case "new-course": return showCreateCourseModal(state, actions);
        case "new-letter": return showCreateLetterModal(state, actions);
        case "new-leave": return showCreateLeaveModal(state, actions);
        case "new-meeting": return showCreateMeetingModal(state, actions);
        case "new-task": return showCreateTaskModal(state, actions);
        case "new-payroll": return actions.createDraftPayrollRun();
        case "new-journal": return showCreateJournalModal(state, actions);
        case "new-tafzili-party": return showTafziliPartyModal(null, state, actions);
        case "new-tafzili-opening": return showBatchOpeningBalanceModal(state, actions);
        case "repair-missing-case-invoices": return actions.repairMissingCaseInvoiceJournals();
        case "new-cheque": return showCreateChequeModal(state, actions);
        case "new-supplier": return showCreateSupplierModal(state, actions);
        case "new-purchase": return showCreatePurchaseModal(state, actions);
        case "new-petty": return showCreatePettyCashModal(state, actions);
        case "new-client": return showCreateClientModal(actions);
        case "new-equipment": return showEditEquipmentModal(null, state, actions);
        case "new-nc": return showCreateNcModal(state, actions);
        case "new-service-template": return showEditServiceTemplateModal(null, state, actions);
        case "set-lock-date": return showSetLockDateModal(state, actions);
        case "open-cert-designer": return showCertLayoutDesignerModal(state, actions, null);
        case "manage-report-sidebar-logos": return showReportSidebarLogosModal(state, actions, () => renderApp());
        case "verify-cert": return showVerifyCertificateModal(state, actions);
        case "sync-public-certs": return actions.syncAllCertificatesOnline();
        case "export-json-backup": return actions.exportJsonBackup();
        case "seed-default-services": return actions.seedMissingDefaultServices();
        case "export-cases-csv": {
          exportTableToCsv(
            ["شماره پرونده", "تاریخ", "کارفرما", "خدمت", "مرحله", "کارشناس", "خالص", "ارزش افزوده", "جمع کل", "دریافتی", "نتیجه"],
            state.cases.map((c) => [
              c.caseNo, c.dateShamsi, c.clientName, c.serviceName || c.serviceCode, c.stage,
              c.expertName || "", Number(c.netAmount) || 0, Number(c.vatAmount) || 0,
              (Number(c.netAmount) || 0) + (Number(c.vatAmount) || 0), Number(c.paidAmount) || 0, c.overallResult || ""
            ]),
            `cases-${todayShamsi().replace(/\//g, "-")}.csv`
          );
          return toast("فایل CSV پرونده‌ها دانلود شد ✓");
        }
        case "export-journals-csv": {
          exportTableToCsv(
            ["شماره سند", "تاریخ", "مرکز هزینه", "شرح", "عطف", "جمع بدهکار", "جمع بستانکار", "وضعیت"],
            state.journals.map((j) => [
              j.entryNo, j.dateShamsi, j.costCenter, j.memo, j.refNo || "",
              (j.lines || []).reduce((s, l) => s + (Number(l.debit) || 0), 0),
              (j.lines || []).reduce((s, l) => s + (Number(l.credit) || 0), 0),
              j.voided ? "ابطال شده" : "قطعی"
            ]),
            `journals-${todayShamsi().replace(/\//g, "-")}.csv`
          );
          return toast("فایل CSV اسناد حسابداری دانلود شد ✓");
        }
        case "export-trial-csv": {
          const tb = computeTrialBalance(state.journals);
          exportTableToCsv(
            ["کد حساب", "عنوان حساب", "طبیعت", "گردش بدهکار", "گردش بستانکار", "مانده بدهکار", "مانده بستانکار"],
            tb.map((r) => [
              r.code, r.name, r.nature, r.totalDebit, r.totalCredit,
              r.netBalance > 0 ? r.netBalance : 0, r.netBalance < 0 ? Math.abs(r.netBalance) : 0
            ]),
            `trial-balance-${todayShamsi().replace(/\//g, "-")}.csv`
          );
          return toast("فایل CSV تراز آزمایشی دانلود شد ✓");
        }
        case "export-statements-csv": {
          const fs = computeFinancialStatements(state.journals);
          exportTableToCsv(
            ["بخش", "کد حساب", "عنوان حساب", "مبلغ (ریال)"],
            [
              ...fs.revenues.map((r) => ["درآمد", r.code, r.name, r.netBalance]),
              ["درآمد", "", "جمع درآمدها", fs.totalRevenue],
              ...fs.expenses.map((r) => ["هزینه", r.code, r.name, r.netBalance]),
              ["هزینه", "", "جمع هزینه‌ها", fs.totalExpense],
              ["سود/زیان", "", "سود (زیان) خالص دوره", fs.netProfit],
              ...fs.assets.map((r) => ["دارایی", r.code, r.name, r.netBalance]),
              ["دارایی", "", "جمع دارایی‌ها", fs.totalAssets],
              ...fs.liabilities.map((r) => ["بدهی", r.code, r.name, r.netBalance]),
              ...fs.equities.map((r) => ["حقوق صاحبان سهام", r.code, r.name, r.netBalance]),
              ["بدهی و سرمایه", "", "جمع بدهی‌ها و حقوق صاحبان سهام", fs.totalLiabilities + fs.totalEquity]
            ],
            `financial-statements-${todayShamsi().replace(/\//g, "-")}.csv`
          );
          return toast("فایل CSV صورت‌های مالی دانلود شد ✓");
        }
        case "print-all-eq-qr": return printEquipmentQrSheet(state.equipment, state);
        case "open-fiscal-config": return showFiscalConfigModal(state, actions);
        case "new-bank": return showBankAccountModal(null, state, actions);
        case "new-asset": return showFixedAssetModal(null, state, actions);
        case "post-depreciation": return actions.postAnnualDepreciation(state.ui.taxYear || currentShamsiYear());
        case "new-loan": return showStaffLoanModal(null, state, actions);
        case "export-moadian-csv": {
          const fiscalConfig = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
          const allStatements = Object.values(state.contractSubCache || {}).flatMap((x) => x.statements || []);
          const y = Number(state.ui.taxYear) || fiscalConfig.fiscalYear || currentShamsiYear();
          const q = Number(state.ui.taxQuarter) || 0;
          const rows = buildMoadianInvoiceRows({
            cases: state.cases,
            courses: state.courses,
            contracts: state.contracts,
            progressStatements: allStatements,
            clients: state.clients,
            services: state.services,
            fiscalConfig,
            yearFilter: y,
            quarterFilter: q > 0 ? q : null
          });
          downloadCsvFile(buildMoadianCsvString(rows), `moadian-${y}${q > 0 ? `-Q${q}` : ""}.csv`);
          return toast("فایل CSV واسط سامانه مؤدیان دانلود شد ✓");
        }
        case "export-moadian-xls": {
          const fiscalConfig = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
          const allStatements = Object.values(state.contractSubCache || {}).flatMap((x) => x.statements || []);
          const y = Number(state.ui.taxYear) || fiscalConfig.fiscalYear || currentShamsiYear();
          const q = Number(state.ui.taxQuarter) || 0;
          const rows = buildMoadianInvoiceRows({
            cases: state.cases,
            courses: state.courses,
            contracts: state.contracts,
            progressStatements: allStatements,
            clients: state.clients,
            services: state.services,
            fiscalConfig,
            yearFilter: y,
            quarterFilter: q > 0 ? q : null
          });
          downloadMoadianExcelXml(rows, `moadian-${y}${q > 0 ? `-Q${q}` : ""}.xls`);
          return toast("فایل اکسل (XLS) واسط سامانه مؤدیان دانلود شد ✓");
        }
        case "export-q169-csv": {
          const fiscalConfig = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
          const allStatements = Object.values(state.contractSubCache || {}).flatMap((x) => x.statements || []);
          const y = Number(state.ui.taxYear) || fiscalConfig.fiscalYear || currentShamsiYear();
          const q = Number(state.ui.taxQuarter) > 0 ? Number(state.ui.taxQuarter) : 1;
          const summary = buildQuarterly169Summary({
            year: y,
            quarter: q,
            cases: state.cases,
            courses: state.courses,
            contracts: state.contracts,
            progressStatements: allStatements,
            purchases: state.purchases,
            clients: state.clients,
            suppliers: state.suppliers
          });
          downloadCsvFile(buildQuarterly169CsvString(summary), `q169-${y}-Q${q}.csv`);
          return toast("فایل CSV معاملات فصلی ۱۶۹ دانلود شد ✓");
        }
        case "export-8col-tb-csv": {
          const tb8 = computeMultiColumnTrialBalance(state.journals, state.ui.tbFrom || "", state.ui.tbTo || "");
          downloadCsvFile(buildTrialBalanceCsvString(tb8), `trial-balance-8col-${todayShamsi().replace(/\//g, "-")}.csv`);
          return toast("فایل CSV تراز آزمایشی ۸ ستونی دانلود شد ✓");
        }
        case "export-annual-tax-csv": {
          const fiscalConfig = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
          const y = Number(state.ui.taxYear) || fiscalConfig.fiscalYear || currentShamsiYear();
          const dossier = computeAnnualTaxDossier(y, state.journals, fiscalConfig);
          downloadCsvFile(buildAnnualTaxDossierCsvString(dossier), `annual-tax-dossier-${y}.csv`);
          return toast("فایل CSV پرونده اظهارنامه عملکرد دانلود شد ✓");
        }
        case "create-invite": {
          const role = document.getElementById("inviteRoleSelect")?.value || "INSPECTOR";
          return actions.createInvite(role);
        }
        case "sync-team":
          return toast("تغییرات دسترسی همکاران فعال است.");
        case "save-ws-settings": {
          const syncToPublic = !!document.getElementById("wsSyncPublicSite")?.checked;
          const wsFields = {
            name: document.getElementById("wsName")?.value?.trim() || state.workspace.name,
            nid: document.getElementById("wsNid")?.value?.trim() || "",
            reg: document.getElementById("wsReg")?.value?.trim() || "",
            eco: document.getElementById("wsEco")?.value?.trim() || "",
            phone: document.getElementById("wsPhone")?.value?.trim() || "",
            post: document.getElementById("wsPost")?.value?.trim() || "",
            lic: document.getElementById("wsLic")?.value?.trim() || "",
            email: document.getElementById("wsEmail")?.value?.trim() || "",
            web: document.getElementById("wsWeb")?.value?.trim() || "",
            addr: document.getElementById("wsAddr")?.value?.trim() || "",
            bankInfo: document.getElementById("wsBank")?.value?.trim() || "",
            terms: document.getElementById("wsTerms")?.value?.trim() || "",
            vatPercent: parseNum(document.getElementById("wsVat")?.value, 10),
            defaultCommPercent: parseNum(document.getElementById("wsComm")?.value, 25),
            certPrefix: document.getElementById("wsCertPrefix")?.value?.trim() || "PIP",
            certNextSeq: parseInt(toLatinDigits(document.getElementById("wsCertSeq")?.value || "1001"), 10) || 1001,
            lockDateShamsi: toLatinDigits(document.getElementById("wsLockDate")?.value?.trim() || ""),
            examPortalBaseUrl: document.getElementById("wsExamUrl")?.value?.trim() || "",
            directorName: document.getElementById("wsDirName")?.value?.trim() || "",
            techDirectorName: document.getElementById("wsTechName")?.value?.trim() || "",
            certIncludeYear: !!document.getElementById("wsCertYear")?.checked,
            includeLicenseInInspectionReport: document.getElementById("wsIncludeLicReport") ? !!document.getElementById("wsIncludeLicReport").checked : (state.workspace.includeLicenseInInspectionReport !== false),
            useDigitalStampOnPdf: true
          };
          await actions.updateWorkspaceAdmin(wsFields);
          if (syncToPublic && state.perm.isAdmin) {
            try {
              const baseSite = state.publicSite
                ? normalizePublicSitePayload(state.publicSite, state.workspace)
                : defaultPublicSiteData(state.workspace);
              const regParts = [
                wsFields.reg ? `شماره ثبت ${wsFields.reg}` : "",
                wsFields.lic ? `گواهینامه صلاحیت ${wsFields.lic}` : ""
              ].filter(Boolean);
              const syncedSite = {
                ...baseSite,
                companyName: wsFields.name || baseSite.companyName,
                publicPhone: wsFields.phone || baseSite.publicPhone,
                publicMobile: baseSite.publicMobile || wsFields.phone || "",
                publicWhatsapp: baseSite.publicWhatsapp || normalizeWhatsappNumber(wsFields.phone) || wsFields.phone || "",
                publicEmail: wsFields.email || baseSite.publicEmail,
                publicWebsite: wsFields.web || baseSite.publicWebsite,
                publicAddress: wsFields.addr || baseSite.publicAddress,
                publicPostalCode: wsFields.post || baseSite.publicPostalCode,
                publicRegInfo: regParts.length ? regParts.join(" • ") : baseSite.publicRegInfo
              };
              await actions.savePublicSite(syncedSite);
            } catch (syncErr) {
              toast("تنظیمات شرکت ذخیره شد اما همگام‌سازی سایت عمومی با خطا مواجه شد: " + (syncErr?.message || ""));
            }
          }
          return;
        }
        case "sync-contact-from-workspace": {
          capturePublicSiteFormToState();
          const ws = state.workspace || {};
          const curr = normalizePublicSitePayload(state.publicSite || defaultPublicSiteData(ws), ws);
          const regParts = [
            ws.reg ? `شماره ثبت ${ws.reg}` : "",
            ws.lic ? `گواهینامه صلاحیت ${ws.lic}` : ""
          ].filter(Boolean);
          state.publicSite = {
            ...curr,
            companyName: ws.name || curr.companyName,
            publicPhone: ws.phone || curr.publicPhone,
            publicMobile: ws.phone || curr.publicMobile,
            publicWhatsapp: ws.phone ? (curr.publicWhatsapp || ws.phone) : curr.publicWhatsapp,
            publicEmail: ws.email || curr.publicEmail,
            publicWebsite: ws.web || curr.publicWebsite,
            publicAddress: ws.addr || curr.publicAddress,
            publicPostalCode: ws.post || curr.publicPostalCode,
            publicRegInfo: regParts.length ? regParts.join(" • ") : curr.publicRegInfo
          };
          renderApp();
          return toast("مشخصات تماس شرکت از تنظیمات فراخوانی شد؛ برای انتشار دکمه ذخیره را بزنید.");
        }
        case "save-public-site": {
          capturePublicSiteFormToState();
          return actions.savePublicSite(state.publicSite);
        }
        case "reset-public-site-defaults": {
          const prev = normalizePublicSitePayload(state.publicSite || {}, state.workspace);
          const fresh = defaultPublicSiteData(state.workspace);
          state.publicSite = {
            ...fresh,
            projects: prev.projects,
            gallery: prev.gallery,
            clientLogos: prev.clientLogos
          };
          renderApp();
          return toast("متن‌های وب‌سایت به مقادیر پیش‌فرض بازگردانی شد؛ برای انتشار ذخیره را بزنید.");
        }
        case "add-public-pillar": {
          capturePublicSiteFormToState();
          const list = [...(state.publicSite.aboutPillars || [])];
          if (list.length >= 8) return toast("حداکثر ۸ کارت مزیت قابل ثبت است.");
          list.push({ title: "مزیت جدید شرکت", desc: "توضیح کوتاه مزیت را اینجا بنویسید." });
          state.publicSite.aboutPillars = list;
          renderApp();
          return toast("کارت مزیت اضافه شد.");
        }
        case "add-public-step": {
          capturePublicSiteFormToState();
          const list = [...(state.publicSite.processSteps || [])];
          if (list.length >= 8) return toast("حداکثر ۸ گام قابل ثبت است.");
          list.push({ step: toPersianDigits(list.length + 1), title: "گام جدید", desc: "شرح کوتاه این مرحله را وارد کنید." });
          state.publicSite.processSteps = list;
          renderApp();
          return toast("گام جدید اضافه شد.");
        }
        case "reset-public-services": {
          capturePublicSiteFormToState();
          state.publicSite.services = DEFAULT_SITE_SERVICES.map((s) => ({ ...s, bullets: [...s.bullets] }));
          renderApp();
          return toast("۹ خدمت تخصصی پیش‌فرض در پیش‌نویس بارگذاری شد.");
        }
        case "add-public-service": {
          capturePublicSiteFormToState();
          return showPublicServiceModal(null, (svc) => {
            if ((state.publicSite.services || []).length >= 24) {
              return toast("حداکثر ۲۴ خدمت قابل ثبت در سایت عمومی است.");
            }
            state.publicSite.services = [...(state.publicSite.services || []), svc];
            renderApp();
            toast("خدمت جدید اضافه شد؛ برای انتشار دکمه ذخیره را بزنید.");
          });
        }
        case "reset-public-faqs": {
          capturePublicSiteFormToState();
          state.publicSite.faqs = DEFAULT_SITE_FAQS.map((f) => ({ ...f }));
          renderApp();
          return toast("سوالات متداول پیش‌فرض در پیش‌نویس بارگذاری شد.");
        }
        case "add-public-faq": {
          capturePublicSiteFormToState();
          return showPublicFaqModal(null, (faq) => {
            if ((state.publicSite.faqs || []).length >= 24) {
              return toast("حداکثر ۲۴ سوال متداول قابل ثبت است.");
            }
            state.publicSite.faqs = [...(state.publicSite.faqs || []), faq];
            renderApp();
            toast("سوال متداول اضافه شد؛ برای انتشار دکمه ذخیره را بزنید.");
          });
        }
        case "add-public-project": {
          capturePublicSiteFormToState();
          return showPublicProjectModal(null, (proj) => {
            if ((state.publicSite.projects || []).length >= 25) {
              return toast("حداکثر ۲۵ پروژه قابل ثبت در سایت عمومی است.");
            }
            state.publicSite.projects = [...(state.publicSite.projects || []), proj];
            renderApp();
            toast("پروژه به پیش‌نویس اضافه شد؛ برای انتشار دکمه ذخیره را بزنید.");
          });
        }
        case "add-public-gallery": {
          capturePublicSiteFormToState();
          return showPublicGalleryModal((item) => {
            if ((state.publicSite.gallery || []).length >= 24) {
              return toast("حداکثر ۲۴ تصویر گالری قابل ثبت است.");
            }
            state.publicSite.gallery = [...(state.publicSite.gallery || []), item];
            renderApp();
            toast("تصویر اضافه شد؛ برای انتشار در سایت دکمه ذخیره را بزنید.");
          });
        }
        case "add-public-logo": {
          capturePublicSiteFormToState();
          return showPublicClientLogoModal((logo) => {
            if ((state.publicSite.clientLogos || []).length >= 36) {
              return toast("حداکثر ۳۶ لوگوی مشتری قابل ثبت است.");
            }
            state.publicSite.clientLogos = [...(state.publicSite.clientLogos || []), logo];
            renderApp();
            toast("لوگو اضافه شد؛ برای انتشار در سایت دکمه ذخیره را بزنید.");
          });
        }
      }
    };
  });

  function capturePublicSiteFormToState() {
    state.publicSite = normalizePublicSitePayload(state.publicSite || defaultPublicSiteData(state.workspace), state.workspace);
    const val = (id) => document.getElementById(id)?.value;
    const chk = (id, fb) => {
      const el = document.getElementById(id);
      return el ? Boolean(el.checked) : fb;
    };
    if (document.getElementById("pubSiteName") || document.getElementById("pubSitePhone")) {
      const baseVis = state.publicSite.visibility || DEFAULT_SITE_VISIBILITY;
      const existingPillars = state.publicSite.aboutPillars || [];
      const pillarCount = Math.max(existingPillars.length, 4);
      const aboutPillars = Array.from({ length: Math.min(8, pillarCount) }, (_, i) => {
        const t = val(`pubPillarTitle_${i}`);
        const d = val(`pubPillarDesc_${i}`);
        if (t === undefined && !existingPillars[i]) return null;
        return {
          title: t ?? existingPillars[i]?.title ?? "",
          desc: d ?? existingPillars[i]?.desc ?? ""
        };
      }).filter((p) => p && String(p.title || "").trim().length > 0);

      const existingSteps = state.publicSite.processSteps || [];
      const stepCount = Math.max(existingSteps.length, 4);
      const processSteps = Array.from({ length: Math.min(8, stepCount) }, (_, i) => {
        const t = val(`pubStepTitle_${i}`);
        const d = val(`pubStepDesc_${i}`);
        if (t === undefined && !existingSteps[i]) return null;
        return {
          step: toPersianDigits(i + 1),
          title: t ?? existingSteps[i]?.title ?? "",
          desc: d ?? existingSteps[i]?.desc ?? ""
        };
      }).filter((st) => st && String(st.title || "").trim().length > 0);

      state.publicSite = {
        ...state.publicSite,
        companyName: val("pubSiteName") ?? state.publicSite.companyName,
        brandSubtitle: val("pubBrandSub") ?? state.publicSite.brandSubtitle,
        erpLoginLabel: val("pubErpLoginLabel") ?? state.publicSite.erpLoginLabel,
        heroKicker: val("pubHeroKicker") ?? state.publicSite.heroKicker,
        heroTitle: val("pubHeroTitle") ?? state.publicSite.heroTitle,
        tagline: val("pubSiteTagline") ?? state.publicSite.tagline,
        heroPrimaryCta: val("pubHeroCta1") ?? state.publicSite.heroPrimaryCta,
        heroSecondaryCta: val("pubHeroCta2") ?? state.publicSite.heroSecondaryCta,
        heroBannerCaption: val("pubHeroBannerCaption") ?? state.publicSite.heroBannerCaption,
        heroBannerBadge: val("pubHeroBannerBadge") ?? state.publicSite.heroBannerBadge,
        verifyTitle: val("pubVerifyTitle") ?? state.publicSite.verifyTitle,
        verifyBadge: val("pubVerifyBadge") ?? state.publicSite.verifyBadge,
        verifyDesc: val("pubVerifyDesc") ?? state.publicSite.verifyDesc,
        examBoxTitle: val("pubExamBoxTitle") ?? state.publicSite.examBoxTitle,
        examBoxBadge: val("pubExamBoxBadge") ?? state.publicSite.examBoxBadge,
        examBoxDesc: val("pubExamBoxDesc") ?? state.publicSite.examBoxDesc,
        aboutKicker: val("pubAboutKicker") ?? state.publicSite.aboutKicker,
        aboutTitle: val("pubAboutTitle") ?? state.publicSite.aboutTitle,
        aboutText: val("pubSiteAbout") ?? state.publicSite.aboutText,
        aboutPhoto1Caption: val("pubAboutPhoto1Cap") ?? state.publicSite.aboutPhoto1Caption,
        aboutPhoto2Caption: val("pubAboutPhoto2Cap") ?? state.publicSite.aboutPhoto2Caption,
        standardsText: val("pubStandardsText") ?? state.publicSite.standardsText,
        aboutPillars,
        servicesKicker: val("pubServicesKicker") ?? state.publicSite.servicesKicker,
        servicesTitle: val("pubServicesTitle") ?? state.publicSite.servicesTitle,
        servicesDesc: val("pubServicesDesc") ?? state.publicSite.servicesDesc,
        projectsKicker: val("pubProjectsKicker") ?? state.publicSite.projectsKicker,
        projectsTitle: val("pubProjectsTitle") ?? state.publicSite.projectsTitle,
        projectsDesc: val("pubProjectsDesc") ?? state.publicSite.projectsDesc,
        privacyNotice: val("pubPrivacyNotice") ?? state.publicSite.privacyNotice,
        galleryKicker: val("pubGalleryKicker") ?? state.publicSite.galleryKicker,
        galleryTitle: val("pubGalleryTitle") ?? state.publicSite.galleryTitle,
        galleryDesc: val("pubGalleryDesc") ?? state.publicSite.galleryDesc,
        clientsTitle: val("pubClientsTitle") ?? state.publicSite.clientsTitle,
        clientsDesc: val("pubClientsDesc") ?? state.publicSite.clientsDesc,
        faqKicker: val("pubFaqKicker") ?? state.publicSite.faqKicker,
        faqTitle: val("pubFaqTitle") ?? state.publicSite.faqTitle,
        processSteps,
        contactKicker: val("pubContactKicker") ?? state.publicSite.contactKicker,
        contactTitle: val("pubContactTitle") ?? state.publicSite.contactTitle,
        contactSubtitle: val("pubContactSubtitle") ?? state.publicSite.contactSubtitle,
        inquiryTitle: val("pubInquiryTitle") ?? state.publicSite.inquiryTitle,
        inquirySubtitle: val("pubInquirySubtitle") ?? state.publicSite.inquirySubtitle,
        footerAbout: val("pubFooterAbout") ?? state.publicSite.footerAbout,
        footerCopyright: val("pubFooterCopyright") ?? state.publicSite.footerCopyright,
        footerNote: val("pubFooterNote") ?? state.publicSite.footerNote,
        seoTitle: val("pubSeoTitle") ?? state.publicSite.seoTitle,
        seoDescription: val("pubSeoDesc") ?? state.publicSite.seoDescription,
        seoKeywords: val("pubSiteKeywords") ?? state.publicSite.seoKeywords,
        publicPhone: val("pubSitePhone") ?? state.publicSite.publicPhone,
        publicMobile: val("pubSiteMobile") ?? state.publicSite.publicMobile,
        publicWhatsapp: val("pubSiteWhatsapp") ?? state.publicSite.publicWhatsapp,
        publicEmail: val("pubSiteEmail") ?? state.publicSite.publicEmail,
        publicWebsite: val("pubSiteWebsite") ?? state.publicSite.publicWebsite,
        publicPostalCode: val("pubSitePostalCode") ?? state.publicSite.publicPostalCode,
        publicRegInfo: val("pubSiteRegInfo") ?? state.publicSite.publicRegInfo,
        publicTelegram: val("pubSiteTelegram") ?? state.publicSite.publicTelegram,
        publicInstagram: val("pubSiteInstagram") ?? state.publicSite.publicInstagram,
        statsProjectsCount: val("pubSiteStatProj") ?? state.publicSite.statsProjectsCount,
        statsProjectsLabel: val("pubStatProjLbl") ?? state.publicSite.statsProjectsLabel,
        statsCertsCount: val("pubSiteStatCerts") ?? state.publicSite.statsCertsCount,
        statsCertsLabel: val("pubStatCertsLbl") ?? state.publicSite.statsCertsLabel,
        statsYearsCount: val("pubSiteStatYears") ?? state.publicSite.statsYearsCount,
        statsYearsLabel: val("pubStatYearsLbl") ?? state.publicSite.statsYearsLabel,
        publicAddress: val("pubSiteAddress") ?? state.publicSite.publicAddress,
        workingHours: val("pubSiteHours") ?? state.publicSite.workingHours,
        visibility: {
          showErpLogin: chk("visErpLogin", baseVis.showErpLogin),
          showVerifyBox: chk("visVerifyBox", baseVis.showVerifyBox),
          showExamBox: chk("visExamBox", baseVis.showExamBox),
          showStandards: chk("visStandards", baseVis.showStandards),
          showAbout: chk("visAbout", baseVis.showAbout),
          showServices: chk("visServices", baseVis.showServices),
          showProjects: chk("visProjects", baseVis.showProjects),
          showGallery: chk("visGallery", baseVis.showGallery),
          showClients: chk("visClients", baseVis.showClients),
          showProcess: chk("visProcess", baseVis.showProcess),
          showFaq: chk("visFaq", baseVis.showFaq),
          showContact: chk("visContact", baseVis.showContact)
        }
      };
    }
  }

  const bindSiteImgUpload = (inputId, fieldKey, maxDim, maxChars, label) => {
    const inp = document.getElementById(inputId);
    if (!inp) return;
    inp.onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        capturePublicSiteFormToState();
        const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: false, maxDim, maxChars });
        state.publicSite[fieldKey] = base64;
        renderApp();
        toast(`${label} بارگذاری شد؛ برای انتشار دکمه ذخیره را بزنید.`);
      } catch (err) {
        toast(err?.message || "خطا در پردازش تصویر");
      }
    };
  };
  bindSiteImgUpload("pubHeroBannerFile", "heroBannerBase64", 760, 95000, "بنر اصلی صفحه اول");
  bindSiteImgUpload("pubAboutPhoto1File", "aboutPhoto1Base64", 680, 85000, "تصویر ۱ درباره ما");
  bindSiteImgUpload("pubAboutPhoto2File", "aboutPhoto2Base64", 680, 85000, "تصویر ۲ درباره ما");

  document.querySelectorAll("[data-clear-site-img]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      state.publicSite[b.dataset.clearSiteImg] = "";
      renderApp();
    };
  });

  document.querySelectorAll("[data-edit-pub-service]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.editPubService);
      const curr = (state.publicSite?.services || [])[idx];
      if (!curr) return;
      showPublicServiceModal(curr, (updated) => {
        const next = [...(state.publicSite.services || [])];
        next[idx] = updated;
        state.publicSite.services = next;
        renderApp();
      });
    };
  });
  document.querySelectorAll("[data-del-pub-service]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubService);
      state.publicSite.services = (state.publicSite?.services || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-edit-pub-faq]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.editPubFaq);
      const curr = (state.publicSite?.faqs || [])[idx];
      if (!curr) return;
      showPublicFaqModal(curr, (updated) => {
        const next = [...(state.publicSite.faqs || [])];
        next[idx] = updated;
        state.publicSite.faqs = next;
        renderApp();
      });
    };
  });
  document.querySelectorAll("[data-del-pub-faq]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubFaq);
      state.publicSite.faqs = (state.publicSite?.faqs || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-edit-pub-project]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.editPubProject);
      const curr = (state.publicSite?.projects || [])[idx];
      if (!curr) return;
      showPublicProjectModal(curr, (updated) => {
        const next = [...(state.publicSite.projects || [])];
        next[idx] = updated;
        state.publicSite.projects = next;
        renderApp();
      });
    };
  });
  document.querySelectorAll("[data-del-pub-project]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubProject);
      state.publicSite.projects = (state.publicSite?.projects || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-del-pub-gallery]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubGallery);
      state.publicSite.gallery = (state.publicSite?.gallery || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-del-pub-pillar]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubPillar);
      state.publicSite.aboutPillars = (state.publicSite?.aboutPillars || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-del-pub-step]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubStep);
      state.publicSite.processSteps = (state.publicSite?.processSteps || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });
  document.querySelectorAll("[data-del-pub-logo]").forEach((b) => {
    b.onclick = () => {
      capturePublicSiteFormToState();
      const idx = Number(b.dataset.delPubLogo);
      state.publicSite.clientLogos = (state.publicSite?.clientLogos || []).filter((_, i) => i !== idx);
      renderApp();
    };
  });

  // Workspace Stamp & Signatures Uploaders (Manage > Settings)
  const bindWsImgUpload = (inputId, fieldKey, label) => {
    const inp = document.getElementById(inputId);
    if (!inp) return;
    inp.onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: true, maxDim: 520 });
        await actions.updateWorkspaceAdmin({ [fieldKey]: base64 });
        toast(`${label} ذخیره شد ✓`);
        renderApp();
      } catch (err) {
        toast(err?.message || "خطا در پردازش تصویر");
      }
    };
  };
  bindWsImgUpload("wsUploadStamp", "stampImageBase64", "تصویر مهر شرکت");
  bindWsImgUpload("wsUploadDirSig", "directorSignatureBase64", "امضای مدیرعامل");
  bindWsImgUpload("wsUploadTechSig", "techDirectorSignatureBase64", "امضای مدیر فنی");
  const wsLicInp = document.getElementById("wsUploadCompanyLic");
  if (wsLicInp) {
    wsLicInp.onchange = async (e) => {
      const files = Array.from(e.target.files || []);
      e.target.value = "";
      if (!files.length) return;
      let added = 0;
      const baseIdx = (state.inspectionLicenses || []).length;
      for (let i = 0; i < files.length; i++) {
        try {
          const f = files[i];
          const { base64 } = await fileToCompressedPngOrJpegBase64(f, {
            removeWhiteBg: false,
            maxDim: 1280,
            maxChars: 190000
          });
          const rawName = String(f.name || "").replace(/\.[^.]+$/, "").trim();
          await actions.addWorkspaceLicense({
            title: rawName || `مجوز شرکت بازرسی ${toPersianDigits(baseIdx + i + 1)}`,
            licenseNo: "",
            imageBase64: base64,
            sortOrder: baseIdx + i + 1,
            includeInReport: true
          });
          added += 1;
        } catch (_) {}
      }
      if (added > 0) {
        toast(`${toPersianDigits(added)} مجوز شرکت بازرسی اضافه شد ✓`);
        renderApp();
      } else {
        toast("خطا در پردازش تصاویر مجوز شرکت بازرسی");
      }
    };
  }
  const wsRemLicBtn = document.getElementById("wsRemoveCompanyLic");
  if (wsRemLicBtn) {
    wsRemLicBtn.onclick = async () => {
      await actions.updateWorkspaceAdmin({ inspectionLicenseImageBase64: "" });
      toast("تصویر مجوز قدیمی شرکت بازرسی حذف شد.");
      renderApp();
    };
  }
  document.querySelectorAll("[data-save-ws-lic]").forEach((b) => {
    b.onclick = async () => {
      const licId = b.dataset.saveWsLic;
      const titleEl = document.querySelector(`.ws-lic-title[data-ws-lic-id="${licId}"]`);
      const noEl = document.querySelector(`.ws-lic-no[data-ws-lic-id="${licId}"]`);
      const chkEl = document.querySelector(`[data-toggle-ws-lic="${licId}"]`);
      await actions.updateWorkspaceLicense(licId, {
        title: titleEl?.value?.trim() || "مجوز شرکت بازرسی",
        licenseNo: noEl?.value?.trim() || "",
        includeInReport: chkEl ? !!chkEl.checked : true
      });
      toast("مشخصات مجوز ذخیره شد ✓");
    };
  });
  document.querySelectorAll("[data-toggle-ws-lic]").forEach((chk) => {
    chk.onchange = async () => {
      const licId = chk.dataset.toggleWsLic;
      await actions.updateWorkspaceLicense(licId, { includeInReport: !!chk.checked });
      toast(chk.checked ? "مجوز در گزارش فنی درج می‌شود." : "مجوز از گزارش فنی پنهان شد.");
    };
  });
  document.querySelectorAll("[data-del-ws-lic]").forEach((b) => {
    b.onclick = async () => {
      if (!confirm("آیا از حذف این مجوز اطمینان دارید؟")) return;
      await actions.deleteWorkspaceLicense(b.dataset.delWsLic);
    };
  });

  // Inline row actions
  document.querySelectorAll("[data-open-letter]").forEach((b) => {
    b.onclick = () => {
      const l = state.officeLetters.find((x) => x.id === b.dataset.openLetter);
      if (l) showEditLetterModal({ ...l }, state, actions);
    };
  });
  document.querySelectorAll("[data-print-letter]").forEach((b) => {
    b.onclick = () => {
      const l = state.officeLetters.find((x) => x.id === b.dataset.printLetter);
      if (l) printOfficialLetter(l, state, actions);
    };
  });
  document.querySelectorAll("[data-review-leave]").forEach((b) => {
    b.onclick = () => actions.reviewLeaveRequest(b.dataset.reviewLeave, b.dataset.decision);
  });
  document.querySelectorAll("[data-open-meeting]").forEach((b) => {
    b.onclick = () => {
      const m = state.meetingMinutes.find((x) => x.id === b.dataset.openMeeting);
      if (m) showEditMeetingModal({ ...m }, state, actions);
    };
  });
  document.querySelectorAll("[data-print-meeting]").forEach((b) => {
    b.onclick = () => {
      const m = state.meetingMinutes.find((x) => x.id === b.dataset.printMeeting);
      if (m) printMeetingMinutes(m, state, actions);
    };
  });
  document.querySelectorAll("[data-cycle-task]").forEach((b) => {
    b.onclick = () => actions.cycleOfficeTask(b.dataset.cycleTask, b.dataset.next);
  });
  document.querySelectorAll("[data-open-payroll]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.openPayroll);
      if (pr) showPayrollRunModal({ ...pr }, state, actions);
    };
  });
  document.querySelectorAll("[data-print-payroll]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.printPayroll);
      if (pr) printPayrollRunSummary(pr, state, actions);
    };
  });
  document.querySelectorAll("[data-finalize-payroll]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.finalizePayroll);
      if (pr) actions.finalizePayrollRun(pr);
    };
  });
  document.querySelectorAll("[data-disburse-payroll]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.disbursePayroll);
      if (pr) actions.disbursePayrollRun(pr);
    };
  });
  document.querySelectorAll("[data-export-dskkar]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.exportDskkar);
      if (!pr) return;
      const fc = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
      const rows = buildSsoMonthlyRows(pr, state.staff, state.contracts, fc);
      downloadCsvFile(buildTaminDskkarCsvString(pr, rows, state.workspace, fc), `DSKKAR-${pr.periodLabel.replace(/\//g, "-")}.csv`);
      toast("فایل کارگاه بیمه تأمین اجتماعی (DSKKAR) دانلود شد ✓");
    };
  });
  document.querySelectorAll("[data-export-dskwor]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.exportDskwor);
      if (!pr) return;
      const fc = parseFiscalConfig(state.workspace?.fiscalConfigJson, state.workspace?.vatPercent);
      const rows = buildSsoMonthlyRows(pr, state.staff, state.contracts, fc);
      downloadCsvFile(buildTaminDskworCsvString(rows), `DSKWOR-${pr.periodLabel.replace(/\//g, "-")}.csv`);
      toast("فایل پرسنل بیمه تأمین اجتماعی (DSKWOR) دانلود شد ✓");
    };
  });
  document.querySelectorAll("[data-export-wp]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.exportWp);
      if (!pr) return;
      downloadCsvFile(buildSalaryTaxWpCsvString(pr, state.staff), `WP-${pr.periodLabel.replace(/\//g, "-")}.csv`);
      toast("فایل مشخصات حقوق دارایی (WP) دانلود شد ✓");
    };
  });
  document.querySelectorAll("[data-export-ws]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.exportWs);
      if (!pr) return;
      const rows = buildSalaryTaxMonthlyRows(pr, state.staff);
      downloadCsvFile(buildSalaryTaxWsCsvString(rows), `WS-${pr.periodLabel.replace(/\//g, "-")}.csv`);
      toast("فایل مالیات حقوق دارایی (WS) دانلود شد ✓");
    };
  });
  document.querySelectorAll("[data-edit-loan]").forEach((b) => {
    b.onclick = () => {
      const ln = (state.staffLoans || []).find((x) => x.id === b.dataset.editLoan);
      if (ln) showStaffLoanModal(ln, state, actions);
    };
  });
  document.querySelectorAll("[data-del-loan]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این وام پرسنلی اطمینان دارید؟")) actions.deleteStaffLoan(b.dataset.delLoan);
    };
  });
  document.querySelectorAll("[data-edit-bank]").forEach((b) => {
    b.onclick = () => {
      const bk = (state.bankAccounts || []).find((x) => x.id === b.dataset.editBank);
      if (bk) showBankAccountModal(bk, state, actions);
    };
  });
  document.querySelectorAll("[data-del-bank]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این حساب بانکی اطمینان دارید؟")) actions.deleteBankAccount(b.dataset.delBank);
    };
  });
  document.querySelectorAll("[data-edit-asset]").forEach((b) => {
    b.onclick = () => {
      const ast = (state.fixedAssets || []).find((x) => x.id === b.dataset.editAsset);
      if (ast) showFixedAssetModal(ast, state, actions);
    };
  });
  document.querySelectorAll("[data-del-asset]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این دارایی ثابت اطمینان دارید؟")) actions.deleteFixedAsset(b.dataset.delAsset);
    };
  });
  document.querySelectorAll("[data-edit-supplier]").forEach((b) => {
    b.onclick = () => {
      const sp = (state.suppliers || []).find((x) => x.id === b.dataset.editSupplier);
      if (sp) showEditSupplierModal(sp, state, actions);
    };
  });
  document.querySelectorAll("[data-tafzili-type]").forEach((b) => {
    b.onclick = () => {
      state.ui.tafziliTypeFilter = b.dataset.tafziliType || "";
      renderApp();
    };
  });
  const subLedgerAcctFilter = document.getElementById("subLedgerAcctFilter");
  if (subLedgerAcctFilter) {
    subLedgerAcctFilter.onchange = () => {
      state.ui.tafziliAcctFilter = subLedgerAcctFilter.value || "";
      renderApp();
    };
  }
  document.querySelectorAll("[data-open-tafzili-stmt]").forEach((b) => {
    b.onclick = () => {
      showTafziliStatementModal({
        tafziliId: b.dataset.openTafziliStmt,
        tafziliName: b.dataset.tafziliName || "",
        tafziliType: b.dataset.tafziliType || "OTHER",
        accountFilter: state.ui.tafziliAcctFilter || ""
      }, state, actions);
    };
  });
  document.querySelectorAll("[data-edit-tafzili]").forEach((b) => {
    b.onclick = () => {
      const tp = (state.tafziliParties || []).find((x) => x.id === b.dataset.editTafzili);
      if (tp) showTafziliPartyModal(tp, state, actions);
    };
  });
  document.querySelectorAll("[data-delete-tafzili]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا این شخص تفصیلی حذف شود؟ اسناد حسابداری قبلی در دفتر روزنامه حفظ خواهند شد.")) {
        actions.deleteTafziliParty(b.dataset.deleteTafzili);
      }
    };
  });
  const taxReconcileBank = document.getElementById("taxReconcileBank");
  if (taxReconcileBank) {
    taxReconcileBank.onchange = () => {
      state.ui.reconcileBankCode = taxReconcileBank.value || "110";
      renderApp();
    };
  }
  const taxBankCsvInp = document.getElementById("taxBankCsvInp");
  if (taxBankCsvInp) {
    taxBankCsvInp.onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        const text = await f.text();
        const rows = parseBankStatementCsv(text);
        state.ui.reconcileMatches = matchBankStatementRows(rows, state.journals, state.ui.reconcileBankCode || "110");
        renderApp();
        toast(`${toPersianDigits(rows.length)} ردیف از صورت‌حساب بانکی با اسناد تطبیق داده شد ✓`);
      } catch (err) {
        toast(err?.message || "خطا در خواندن فایل CSV بانکی");
      }
    };
  }
  bindSearchInput("taxTbFrom", (v) => { state.ui.tbFrom = toLatinDigits(v); });
  bindSearchInput("taxTbTo", (v) => { state.ui.tbTo = toLatinDigits(v); });
  document.querySelectorAll("[data-void-journal]").forEach((b) => {
    b.onclick = () => {
      const je = state.journals.find((j) => j.id === b.dataset.voidJournal);
      if (je && confirm("آیا سند ابطال و سند برگشتی معکوس ثبت شود؟")) actions.voidAndReverseJournal(je);
    };
  });
  document.querySelectorAll("[data-cheque-status]").forEach((b) => {
    b.onclick = () => actions.updateChequeStatus(b.dataset.chequeStatus, b.dataset.status);
  });
  document.querySelectorAll("[data-pay-purchase]").forEach((b) => {
    b.onclick = () => actions.payPurchase(b.dataset.payPurchase, parseNum(b.dataset.due, 0));
  });
  document.querySelectorAll("[data-approve-petty]").forEach((b) => {
    b.onclick = () => {
      const tx = state.pettyCash.find((x) => x.id === b.dataset.approvePetty);
      if (tx) actions.approvePettyCash(tx);
    };
  });
  document.querySelectorAll("[data-edit-client]").forEach((b) => {
    b.onclick = () => {
      const cl = state.clients.find((x) => x.id === b.dataset.editClient);
      if (cl) showEditClientModal(cl, state, actions);
    };
  });
  document.querySelectorAll("[data-delete-client]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این کارفرما اطمینان دارید؟")) actions.deleteClient(b.dataset.deleteClient);
    };
  });
  document.querySelectorAll("[data-edit-equipment]").forEach((b) => {
    b.onclick = () => {
      const eq = state.equipment.find((x) => x.id === b.dataset.editEquipment);
      if (eq) showEditEquipmentModal(eq, state, actions);
    };
  });
  document.querySelectorAll("[data-delete-equipment]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این تجهیز / مال اطمینان دارید؟")) actions.deleteEquipment(b.dataset.deleteEquipment);
    };
  });
  document.querySelectorAll("[data-print-eq-qr]").forEach((b) => {
    b.onclick = () => {
      const eq = state.equipment.find((x) => x.id === b.dataset.printEqQr);
      if (eq) printEquipmentQrSheet([eq], state);
    };
  });
  document.querySelectorAll("[data-advance-nc]").forEach((b) => {
    b.onclick = () => {
      const nc = state.nonConformities.find((n) => n.id === b.dataset.advanceNc);
      if (nc) actions.advanceNcStatus(nc);
    };
  });
  document.querySelectorAll("[data-edit-service]").forEach((b) => {
    b.onclick = () => {
      const allSvcs = mergeWithInspectionDefaults(state.services);
      const svc = allSvcs.find((s) => (b.dataset.editServiceId && s.id === b.dataset.editServiceId) || s.code === b.dataset.editService);
      if (svc) showEditServiceTemplateModal(svc, state, actions);
    };
  });
  document.querySelectorAll("[data-delete-service]").forEach((b) => {
    b.onclick = () => {
      if (confirm("آیا از حذف این قالب خدمت اطمینان دارید؟")) actions.deleteServiceTemplate(b.dataset.deleteService);
    };
  });
  document.querySelectorAll("[data-copy-invite-code]").forEach((b) => {
    b.onclick = () => {
      const code = b.dataset.copyInviteCode;
      if (navigator.clipboard?.writeText) {
        navigator.clipboard.writeText(code).catch(() => {});
      }
      toast(`کد دعوت ${code} کپی شد.`);
    };
  });
  document.querySelectorAll("[data-copy-invite-link]").forEach((b) => {
    b.onclick = () => {
      const url = `${window.location.origin}${window.location.pathname}?invite=${encodeURIComponent(b.dataset.copyInviteLink)}`;
      if (navigator.clipboard?.writeText) {
        navigator.clipboard.writeText(url).catch(() => {});
      }
      toast("لینک ورود مستقیم به نسخه وب کپی شد ✓");
    };
  });
  document.querySelectorAll("[data-deactivate-invite]").forEach((b) => {
    b.onclick = () => actions.deactivateInvite(b.dataset.deactivateInvite);
  });
  document.querySelectorAll("[data-edit-staff]").forEach((b) => {
    b.onclick = () => {
      const st = state.staff.find((s) => s.id === b.dataset.editStaff);
      if (st) showEditStaffModal(st, state, actions);
    };
  });
  document.querySelectorAll("[data-switch-ws]").forEach((b) => {
    b.onclick = () => actions.switchActiveWorkspace(b.dataset.switchWs);
  });
  document.querySelectorAll("[data-delete-extra-ws]").forEach((b) => {
    b.onclick = () => {
      const target = state.workspaces.find((w) => w.id === b.dataset.deleteExtraWs);
      const wsLabel = target?.name || b.dataset.deleteExtraWs;
      if (confirm(`آیا از حذف دائمی فضای کاری «${wsLabel}» از سرور مطمئن هستید؟ این عملیات برگشت‌پذیر نیست و پس از آن تنها فضای کاری اصلی فعلی («${state.workspace?.name || ""}») باقی می‌ماند.`)) {
        actions.deleteExtraWorkspace(b.dataset.deleteExtraWs);
      }
    };
  });
  document.querySelectorAll("[data-leave-extra-ws]").forEach((b) => {
    b.onclick = () => {
      const target = state.workspaces.find((w) => w.id === b.dataset.leaveExtraWs);
      const wsLabel = target?.name || b.dataset.leaveExtraWs;
      if (confirm(`آیا از لغو عضویت خود در فضای کاری «${wsLabel}» مطمئن هستید؟`)) {
        actions.leaveExtraWorkspace(b.dataset.leaveExtraWs);
      }
    };
  });
}

// ==================== DIRECT CLOUD SYNC & BOOT LISTENER ====================

let lastSyncedActiveWsPref = "";

function reconcileActiveWorkspace(forceResubscribe = false) {
  if (!state.userProfileLoaded || !state.workspacesLoaded) {
    return false;
  }
  if (!state.workspaces || state.workspaces.length === 0) {
    state.workspace = null;
    state.perm = computePermissions(null, state.uid, []);
    return false;
  }
  const activeId = state.userProfile?.activeWorkspaceId || "";
  const chosen = resolveSingleActiveWorkspace(state.workspaces, activeId, state.adminLockWorkspaceId);
  if (!chosen) return false;
  const prevId = state.workspace?.id;
  state.workspace = chosen;

  const shouldPersistActivePref =
    state.uid &&
    auth?.currentUser &&
    lastSyncedActiveWsPref !== chosen.id &&
    (!activeId || !state.workspaces.some((w) => w.id === activeId) || (state.workspaces.length === 1 && activeId !== chosen.id));
  if (shouldPersistActivePref) {
    lastSyncedActiveWsPref = chosen.id;
    ensureUserProfile(auth.currentUser)
      .then(() => updateDoc(doc(db, "users", state.uid), { activeWorkspaceId: chosen.id, updatedAt: serverTimestamp() }))
      .catch(() => { lastSyncedActiveWsPref = ""; });
  }

  const nextPerm = refreshPermissions();
  const nextSig = listenerSignatureForPerm(nextPerm);
  if (forceResubscribe || chosen.id !== prevId || nextSig !== listenerModeKey) {
    subscribeWorkspaceData();
    return true;
  }
  return false;
}

async function forceCloudResync() {
  if (!db || !state.user || !state.workspace) return;
  const wsId = state.workspace.id;
  state.syncMeta.isChecking = true;
  state.syncMeta.lastCheckMessage = "";
  refreshSyncStatusDom();
  if (document.getElementById("wsSyncForceBtn")) showWebSyncDiagnosticsModal();
  const started = Date.now();
  try {
    await enableNetwork(db);
    await Promise.race([
      waitForPendingWrites(db),
      new Promise((_, reject) => setTimeout(() => reject(new Error("ارسال تغییرات محلی طول کشید؛ اتصال اینترنت یا فیلترشکن را بررسی کنید.")), 12000))
    ]);
    await Promise.race([
      Promise.all([
        getDocFromServer(doc(db, "workspaces", wsId)),
        getDocsFromServer(query(collection(db, "workspaces", wsId, "cases"), where("memberUids", "array-contains", state.uid)))
      ]),
      new Promise((_, reject) => setTimeout(() => reject(new Error("پاسخی از سرور فایربیس دریافت نشد (Timeout).")), 15000))
    ]);
    state.syncMeta.lastServerSyncTimeStr = nowTimeStr();
    state.syncMeta.lastCheckMessage = `اتصال با سرور تایید شد (${toPersianDigits(Date.now() - started)} میلی‌ثانیه) ✓`;
    subscribeWorkspaceData();
    toast("همگام‌سازی ابری با موفقیت انجام شد ✓");
  } catch (err) {
    state.syncMeta.lastCheckMessage = err?.message || "خطا در ارتباط با سرور فایربیس";
    toast(state.syncMeta.lastCheckMessage);
  } finally {
    state.syncMeta.isChecking = false;
    refreshSyncStatusDom();
    if (document.getElementById("wsSyncForceBtn")) showWebSyncDiagnosticsModal();
  }
}

function showWebSyncDiagnosticsModal() {
  const ws = state.workspace;
  const sum = getWebSyncSummary();
  const statusAlertClass = sum.mode === "offline" ? "alert-crimson" : sum.mode === "pending" ? "alert-amber" : "alert-emerald";
  openModal(
    "وضعیت همگام‌سازی ابری و تطبیق دستگاه‌ها",
    `
      <div class="alert ${statusAlertClass}" style="margin-bottom:12px;">
        <strong>${escHtml(sum.label)}</strong>
        ${sum.errorMessage ? `<div dir="ltr" style="margin-top:6px;font-size:0.78rem;">${escHtml(sum.errorMessage)}</div>` : ""}
      </div>
      <div style="display:flex;flex-direction:column;gap:8px;font-size:0.86rem;">
        <div><strong>حساب فعال (ایمیل):</strong> <span dir="ltr">${escHtml(state.user?.email || "-")}</span></div>
        <div><strong>شناسه کاربری (UID):</strong> <span dir="ltr" style="font-family:monospace;">${escHtml(state.uid || "-")}</span></div>
        <div><strong>فضای کاری فعال:</strong> ${escHtml(ws?.name || "-")}</div>
        <div><strong>شناسه فضای کاری (Workspace ID):</strong> <span dir="ltr" style="font-family:monospace;">${escHtml(ws?.id || "-")}</span></div>
        <div><strong>تعداد تغییرات در صف ارسال:</strong> ${toPersianDigits(sum.pendingCount)} مورد</div>
        <div><strong>کلکسیون‌های همگام با سرور:</strong> ${toPersianDigits(sum.serverConfirmedCount)} ${sum.cacheOnlyCount ? `(و ${toPersianDigits(sum.cacheOnlyCount)} مورد در انتظار سرور)` : ""}</div>
        ${state.syncMeta?.lastServerSyncTimeStr ? `<div><strong>آخرین تایید سرور:</strong> ${toPersianDigits(state.syncMeta.lastServerSyncTimeStr)}</div>` : ""}
        ${state.workspaces.length > 1 ? `<div class="alert alert-amber">شما به ${toPersianDigits(state.workspaces.length)} فضای کاری متصل هستید. مطمئن شوید فضای کاری بالا با اپ اندروید یکسان است.</div>` : ""}
        ${state.syncMeta?.lastCheckMessage ? `<div class="alert alert-teal">${escHtml(state.syncMeta.lastCheckMessage)}</div>` : ""}
      </div>
      <div class="alert alert-teal" style="margin-top:12px;font-size:0.82rem;">
        برای اینکه تغییرات میان اپ اندروید و وب‌سایت همگام باشند، <strong>ایمیل حساب گوگل</strong> و <strong>شناسه فضای کاری</strong> بالا باید در هر دو دستگاه یکسان بوده و اتصال اینترنت/VPN برقرار باشد.
      </div>
    `,
    `
      <button type="button" class="btn btn-outline" id="wsSyncCloseBtn">بستن</button>
      <button type="button" class="btn btn-primary" id="wsSyncForceBtn" ${state.syncMeta?.isChecking ? "disabled" : ""}>
        ${state.syncMeta?.isChecking ? "در حال همگام‌سازی..." : "همگام‌سازی فوری با سرور"}
      </button>
    `
  );
  document.getElementById("wsSyncCloseBtn").onclick = closeModal;
  document.getElementById("wsSyncForceBtn").onclick = forceCloudResync;
}

function importWithTimeout(url, ms = 6000) {
  return Promise.race([
    import(url),
    new Promise((_, reject) => {
      let host = url;
      try {
        host = new URL(url, window.location.href).hostname;
      } catch (_) {}
      setTimeout(() => reject(new Error(`مهلت اتصال به ${host} به پایان رسید.`)), ms);
    })
  ]);
}

const FIREBASE_CDN_SOURCES = [
  {
    key: "local",
    app: "./vendor/firebase/firebase-app.js",
    auth: "./vendor/firebase/firebase-auth.js",
    firestore: "./vendor/firebase/firebase-firestore.js",
    timeoutMs: 6000
  },
  {
    key: "gstatic",
    app: "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js",
    auth: "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js",
    firestore: "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js",
    timeoutMs: 6500
  }
];

function orderedFirebaseSources() {
  return FIREBASE_CDN_SOURCES;
}

async function loadFirebaseAuthCore() {
  const sources = orderedFirebaseSources();
  let lastErr = null;
  for (let i = 0; i < sources.length; i += 1) {
    const src = sources[i];
    const statusEl = document.getElementById("bootStatusText");
    if (statusEl && i > 0) {
      statusEl.textContent = "در حال اتصال از مسیر پشتیبان...";
    }
    try {
      const [appMod, authMod] = await Promise.all([
        importWithTimeout(src.app, src.timeoutMs),
        importWithTimeout(src.auth, src.timeoutMs)
      ]);
      return { src, appMod, authMod };
    } catch (err) {
      lastErr = err;
    }
  }
  throw lastErr || new Error("بارگذاری ماژول‌های فایربیس انجام نشد.");
}

let activeCdnSource = FIREBASE_CDN_SOURCES[0];
let firestoreInitPromise = null;

function ensureFirestore() {
  if (db) return Promise.resolve(db);
  if (firestoreInitPromise) return firestoreInitPromise;
  firestoreInitPromise = (async () => {
    const fsMod = await importWithTimeout(activeCdnSource.firestore, 12000);
    ({
      arrayUnion,
      collection,
      deleteDoc,
      doc,
      enableNetwork,
      getDoc,
      getDocFromServer,
      getDocs,
      getDocsFromServer,
      initializeFirestore,
      persistentLocalCache,
      persistentMultipleTabManager,
      query,
      serverTimestamp,
      setDoc,
      updateDoc,
      waitForPendingWrites,
      where,
      onSnapshot
    } = fsMod);

    try {
      db = initializeFirestore(
        app,
        {
          experimentalAutoDetectLongPolling: true,
          localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() })
        },
        FIRESTORE_DATABASE_ID
      );
    } catch (_) {
      db = initializeFirestore(app, { experimentalAutoDetectLongPolling: true }, FIRESTORE_DATABASE_ID);
    }
    return db;
  })();
  return firestoreInitPromise;
}

async function startWorkspaceSubscription(user) {
  if (userUnsub) { userUnsub(); userUnsub = null; }
  if (wsUnsub) { wsUnsub(); wsUnsub = null; }
  if (wsSlowTimer) { clearTimeout(wsSlowTimer); wsSlowTimer = null; }
  clearSubcollections();
  state.syncMeta = { snapshots: {}, isChecking: false, lastServerSyncTimeStr: "", lastCheckMessage: "" };

  state.wsLoading = true;
  state.wsSlowHint = false;
  state.wsLoadError = "";
  state.userProfile = null;
  state.userProfileLoaded = false;
  state.workspaces = [];
  state.workspacesLoaded = false;
  state.adminLockWorkspaceId = "";
  lastSyncedActiveWsPref = "";
  renderAuthOrOnboarding();

  wsSlowTimer = setTimeout(() => {
    if ((state.wsLoading || !state.userProfileLoaded || !state.workspacesLoaded) && state.user) {
      state.wsSlowHint = true;
      renderAuthOrOnboarding();
    }
  }, 7000);

  try {
    await ensureFirestore();
  } catch (fsErr) {
    if (wsSlowTimer) { clearTimeout(wsSlowTimer); wsSlowTimer = null; }
    state.wsLoading = false;
    state.userProfileLoaded = true;
    state.workspacesLoaded = true;
    state.wsLoadError = fsErr?.message || "خطا در بارگذاری پایگاه‌داده ابری";
    renderAuthOrOnboarding();
    return;
  }

  getDocFromServer(doc(db, "appConfig", "adminLock"))
    .catch(() => getDoc(doc(db, "appConfig", "adminLock")))
    .then((lockSnap) => {
      if (lockSnap.exists()) {
        state.adminLockWorkspaceId = lockSnap.data()?.workspaceId || "";
        if (state.userProfileLoaded && state.workspacesLoaded && reconcileActiveWorkspace(false)) {
          renderApp();
        }
      }
    })
    .catch(() => {});

  const userDocRef = doc(db, "users", user.uid);
  userUnsub = onSnapshot(
    userDocRef,
    { includeMetadataChanges: true },
    (snap) => {
      state.userProfile = snap.exists() ? snap.data() : null;
      state.userProfileLoaded = true;
      recordCollectionSync("userProfile", snap);
      if (state.workspacesLoaded) {
        state.wsLoading = false;
        reconcileActiveWorkspace(false);
        renderApp();
      }
    },
    (err) => {
      state.userProfileLoaded = true;
      recordCollectionSync("userProfile", null, err?.message || "خطا در دریافت پروفایل کاربر");
      if (state.workspacesLoaded) {
        state.wsLoading = false;
        reconcileActiveWorkspace(false);
        renderApp();
      }
    }
  );

  // Force a fresh server read of userProfile so stale IndexedDB cache cannot point to an old workspace
  getDocFromServer(userDocRef)
    .then((freshProfileSnap) => {
      if (state.uid !== user.uid) return;
      const freshData = freshProfileSnap.exists() ? freshProfileSnap.data() : null;
      state.userProfile = freshData;
      state.userProfileLoaded = true;
      recordCollectionSync("userProfile", freshProfileSnap);
      if (state.workspacesLoaded && reconcileActiveWorkspace(false)) {
        renderApp();
      }
    })
    .catch(() => {});

  const wsQuery = query(collection(db, "workspaces"), where("memberUids", "array-contains", user.uid));
  wsUnsub = onSnapshot(
    wsQuery,
    { includeMetadataChanges: true },
    async (snap) => {
      if (wsSlowTimer) { clearTimeout(wsSlowTimer); wsSlowTimer = null; }
      state.workspacesLoaded = true;
      state.wsLoading = false;
      state.wsSlowHint = false;
      state.wsLoadError = "";
      state.workspaces = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      recordCollectionSync("workspaces", snap);

      if (state.pendingInviteCode) {
        const pending = state.pendingInviteCode;
        state.pendingInviteCode = "";
        try {
          sessionStorage.removeItem("pip_pending_invite");
        } catch (_) {}
        try {
          await joinWorkspaceByInvite(pending);
          toast("با کد دعوت به فضای کاری متصل شدید ✓");
          return;
        } catch (err) {
          state.authError = err?.message || "خطا در اتصال با کد دعوت";
        }
      }

      if (state.userProfileLoaded) {
        reconcileActiveWorkspace(false);
        renderApp();
        if (state.pendingVerifyCode && state.workspace) {
          const pendingCode = state.pendingVerifyCode;
          state.pendingVerifyCode = "";
          showVerifyCertificateModal(state, actions, pendingCode);
        }
      }
    },
    (err) => {
      if (wsSlowTimer) { clearTimeout(wsSlowTimer); wsSlowTimer = null; }
      state.workspacesLoaded = true;
      state.wsLoading = false;
      state.wsSlowHint = false;
      state.wsLoadError = err?.message || "خطا در دریافت اطلاعات فضای کاری";
      recordCollectionSync("workspaces", null, state.wsLoadError);
      renderApp();
    }
  );

  // Force a fresh server read of workspaces list so deleted/updated workspaces reflect immediately
  getDocsFromServer(wsQuery)
    .then((freshWsSnap) => {
      if (state.uid !== user.uid) return;
      state.workspacesLoaded = true;
      state.wsLoading = false;
      state.wsLoadError = "";
      state.workspaces = freshWsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
      recordCollectionSync("workspaces", freshWsSnap);
      if (state.userProfileLoaded && reconcileActiveWorkspace(false)) {
        renderApp();
      }
    })
    .catch(() => {});
}

function renderBootFailure(err) {
  setSyncStatus("offline", "خطا در اتصال ابری");
  const authBox = document.getElementById("authContainer");
  if (!authBox) return;
  authBox.style.display = "block";
  authBox.innerHTML = `
    <div class="card">
      <div class="badge badge-amber">اختلال در برقراری اتصال ابری</div>
      <h1 class="page-title" style="margin-top:10px;">امکان اتصال به سرورهای احراز هویت و پایگاه‌داده برقرار نشد</h1>
      <p class="muted">
        لطفاً اتصال اینترنت را بررسی کرده و دوباره تلاش کنید.
      </p>
      <div class="alert alert-crimson" dir="ltr" style="font-size:0.78rem;word-break:break-word;">
        ${escHtml(err?.message || "Network or Firebase SDK load failure")}
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button class="btn btn-primary" id="retryBootBtn">تلاش مجدد</button>
        <button class="btn btn-outline" id="hardReloadBootBtn">بارگذاری تازه صفحه</button>
        <a href="./index.html" class="btn btn-outline">بازگشت به وب‌سایت عمومی</a>
      </div>
    </div>
  `;
  document.getElementById("retryBootBtn")?.addEventListener("click", () => bootErp());
  document.getElementById("hardReloadBootBtn")?.addEventListener("click", () => {
    window.location.replace(`${window.location.pathname}?nocache=${Date.now()}${window.location.hash}`);
  });
}

async function bootErp() {
  window.__erpBooted = true;
  setSyncStatus("pending", "در حال اتصال به سرور ابری...");
  try {
    const { src, appMod, authMod } = await loadFirebaseAuthCore();
    activeCdnSource = src;
    ({ initializeApp } = appMod);
    ({
      GoogleAuthProvider,
      EmailAuthProvider,
      getAuth,
      getRedirectResult,
      onAuthStateChanged,
      signInWithCredential,
      signInWithPopup,
      signInWithRedirect,
      signInWithEmailAndPassword,
      createUserWithEmailAndPassword,
      sendPasswordResetEmail,
      updateProfile,
      linkWithCredential,
      updatePassword,
      signOut
    } = authMod);

    app = initializeApp(FIREBASE_CONFIG);
    auth = getAuth(app);
    auth.languageCode = "fa";

    // Preload Firestore module in the background without blocking login UI
    ensureFirestore().catch(() => {});

    getRedirectResult(auth).catch((err) => {
      if (err && err.message) {
        state.authError = mapAuthErrorFa(err);
      }
    });

    let hasAuthHint = false;
    try {
      hasAuthHint = localStorage.getItem("pip_auth_hint") === "1";
    } catch (_) {}

    let initialAuthResolved = false;
    const authFallbackTimer = setTimeout(() => {
      if (!initialAuthResolved && !state.user && !state.pendingVerifyCode) {
        renderAuthOrOnboarding();
      }
    }, hasAuthHint ? 1800 : 250);

    onAuthStateChanged(auth, async (user) => {
      initialAuthResolved = true;
      clearTimeout(authFallbackTimer);
      if (userUnsub) { userUnsub(); userUnsub = null; }
      if (wsUnsub) { wsUnsub(); wsUnsub = null; }
      if (wsSlowTimer) { clearTimeout(wsSlowTimer); wsSlowTimer = null; }
      clearSubcollections();

      state.user = user;
      state.uid = user ? user.uid : "";
      state.authBusy = false;

      try {
        if (user) localStorage.setItem("pip_auth_hint", "1");
        else localStorage.removeItem("pip_auth_hint");
      } catch (_) {}

      if (!user) {
        if (state.pendingVerifyCode) {
          window.location.replace(`./index.html?verify=${encodeURIComponent(state.pendingVerifyCode)}`);
          return;
        }
        state.wsLoading = false;
        state.wsSlowHint = false;
        state.wsLoadError = "";
        state.workspaces = [];
        state.workspace = null;
        state.perm = computePermissions(null, "", []);
        renderApp();
        return;
      }

      await startWorkspaceSubscription(user);
    });
  } catch (err) {
    renderBootFailure(err);
  }
}

bootErp();

import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  GoogleAuthProvider,
  getAuth,
  getRedirectResult,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  arrayUnion,
  collection,
  doc,
  getDoc,
  getDocs,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  onSnapshot
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

import {
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  addMonthsShamsi,
  buildPayrollJournalLines,
  buildStatementApprovalJournalLines,
  computeCommission,
  computePayrollSlip,
  computePermissions,
  currentShamsiYear,
  escHtml,
  isJournalBalanced,
  isValidFirestoreId,
  newDocId,
  nextJournalEntryNo,
  normalizeInviteCode,
  nowTimeStr,
  parseNum,
  roleMeta,
  rolesForUid,
  rolesLabelFa,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";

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
  showCaseDetailModal,
  showContractDetailModal,
  showCourseDetailModal,
  showCreateCaseModal,
  showCreateClientModal,
  showCreateContractModal,
  showCreateCourseModal,
  showCreateJournalModal,
  showCreateLeaveModal,
  showCreateLetterModal,
  showCreateMeetingModal,
  showCreateTaskModal,
  showEditStaffModal
} from "./erp-modals.js";

// ==================== FIREBASE INITIALIZATION ====================

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
auth.languageCode = "fa";

let db;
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

// ==================== APPLICATION STATE ====================

const state = {
  user: null,
  uid: "",
  userProfile: null,
  workspaces: [],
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
  invites: [],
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
    manageSubTab: "TEAM"
  },
  pendingInviteCode: "",
  authBusy: false,
  authError: ""
};

let unsubscribers = [];
let userUnsub = null;
let wsUnsub = null;

// Capture ?invite=PIP-XXXXXX cleanly
(function captureUrlInvite() {
  const params = new URLSearchParams(window.location.search);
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
  const box = document.getElementById("toastContainer");
  if (!box) return;
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => el.remove(), 4200);
}

function setSyncStatus(mode, text) {
  const dot = document.getElementById("syncDot");
  const lbl = document.getElementById("syncText");
  if (!dot || !lbl) return;
  dot.className = "sync-dot" + (mode === "offline" ? " offline" : mode === "pending" ? " pending" : "");
  lbl.textContent = text;
}

window.addEventListener("online", () => setSyncStatus("online", "متصل به سرور ابری"));
window.addEventListener("offline", () => setSyncStatus("offline", "حالت آفلاین (ذخیره موقت مرورگر)"));

document.getElementById("modalCloseBtn").onclick = closeModal;
document.getElementById("modalBackdrop").addEventListener("click", (e) => {
  if (e.target.id === "modalBackdrop") closeModal();
});

// ==================== WORKSPACE HELPERS ====================

function financeUidsOf(ws) {
  if (!ws) return [state.uid].filter(Boolean);
  return Array.from(new Set([ws.ownerUid, ...(ws.adminUids || []), ...(ws.accountantUids || [])].filter(Boolean)));
}

function memberUidsOf(ws) {
  if (!ws) return [state.uid].filter(Boolean);
  return Array.from(new Set([...(ws.memberUids || []), state.uid].filter(Boolean))).slice(0, 100);
}

function ensurePeriodUnlocked(dateShamsi) {
  const lock = state.workspace?.lockDateShamsi || "";
  if (lock && dateShamsi <= lock) {
    throw new Error(`دوره مالی تا تاریخ ${toPersianDigits(lock)} قفل شده است و ثبت سند در آن مجاز نیست.`);
  }
}

function stripUndefined(obj) {
  const out = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined) out[k] = v;
  }
  return out;
}

async function ensureUserProfile(user) {
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    const displayName = (user.displayName || user.email?.split("@")[0] || "کاربر پرهام").slice(0, 120);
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
  if (!user) throw new Error("ابتدا با حساب گوگل خود وارد شوید.");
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
    // Non-member permission denied before joining is expected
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

  const safeName = (user.displayName || user.email?.split("@")[0] || "همکار جدید").slice(0, 160);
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
}

function subscribeWorkspaceData() {
  clearSubcollections();
  const ws = state.workspace;
  const uid = state.uid;
  if (!ws || !uid) return;

  const wsId = ws.id;
  const perm = computePermissions(ws, uid);
  state.perm = perm;

  const listenMemberCol = (colName, stateKey) => {
    const q = query(collection(db, "workspaces", wsId, colName), where("memberUids", "array-contains", uid));
    const u = onSnapshot(
      q,
      { includeMetadataChanges: true },
      (snap) => {
        state[stateKey] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        const pending = snap.metadata.hasPendingWrites;
        if (!navigator.onLine) setSyncStatus("offline", "حالت آفلاین");
        else if (pending) setSyncStatus("pending", "در حال همگام‌سازی...");
        else setSyncStatus("online", "همگام‌سازی ابری فعال ✓");
        renderApp();
      },
      (err) => console.warn(`Listener ${colName}:`, err?.message)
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
        renderApp();
      },
      (err) => console.warn(`Finance listener ${colName}:`, err?.message)
    );
    unsubscribers.push(u);
  };

  listenMemberCol("clients", "clients");
  listenMemberCol("staff", "staff");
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

  if (perm.isFinance) {
    listenFinanceCol("journalEntries", "journals");
    listenFinanceCol("cheques", "cheques");
    listenFinanceCol("suppliers", "suppliers");
    listenFinanceCol("purchases", "purchases");
    listenFinanceCol("payrollRuns", "payrollRuns");
  } else {
    state.journals = [];
    state.cheques = [];
    state.suppliers = [];
    state.purchases = [];
    state.payrollRuns = [];
  }

  if (perm.isAdmin) {
    const qInv = query(collection(db, "workspaceInvites"), where("createdByUid", "==", uid));
    unsubscribers.push(
      onSnapshot(qInv, (snap) => {
        state.invites = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderApp();
      })
    );
  } else {
    state.invites = [];
  }

  // Pick a valid initial nav tab for the user's role
  const allowedNavs = getNavItems(perm).map((n) => n.key);
  if (!allowedNavs.includes(state.activeNav)) {
    state.activeNav = allowedNavs[0] || "CASES";
  }
}

// ==================== ACTIONS (STRICT FIRESTORE RULES PARITY) ====================

const actions = {
  toast,

  async createCase(c) {
    const ws = state.workspace;
    const id = newDocId("case");
    await setDoc(doc(db, "workspaces", ws.id, "cases", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      caseNo: c.caseNo || "P-CASE",
      clientId: c.clientId,
      clientName: c.clientName,
      serviceCode: c.serviceCode,
      serviceName: c.serviceName || c.serviceCode,
      costCenter: c.costCenter || "INSPECTION",
      stage: c.stage || 0,
      dateShamsi: c.dateShamsi || todayShamsi(),
      timeStr: nowTimeStr(),
      pfUntilShamsi: addMonthsShamsi(todayShamsi(), 1),
      invoiceDateShamsi: "",
      invoiceDueShamsi: "",
      poNumber: "",
      paymentTerms: "",
      financialNote: "",
      description: c.description || "",
      lineItems: c.lineItems || [],
      discount: 0,
      subTotal: Number(c.subTotal) || 0,
      netAmount: Number(c.netAmount) || 0,
      vatAmount: Number(c.vatAmount) || 0,
      paidAmount: 0,
      payments: [],
      expertId: c.expertId || "",
      expertUid: c.expertUid || "",
      expertName: c.expertName || "",
      projectAddress: c.projectAddress || "",
      kind: "",
      equipTypeFilter: "",
      equipmentId: "",
      testResults: c.testResults || [],
      renewed: false,
      contractId: c.contractId || "",
      contractCode: c.contractCode || "",
      contractTitle: c.contractTitle || "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`پرونده ${c.caseNo} ثبت شد.`);
  },

  async updateCaseField(caseId, payload, originalCase) {
    const ws = state.workspace;
    const allowedStage = Number(originalCase.stage) < 3 ? 3 : Number(originalCase.stage);
    const updatePayload = state.perm.canEditCaseFinance
      ? { ...payload, updatedAt: serverTimestamp() }
      : {
          stage: allowedStage,
          visitDateShamsi: payload.visitDateShamsi,
          gpsCoords: payload.gpsCoords,
          equipmentId: payload.equipmentId,
          testResults: payload.testResults,
          checklistAnswers: payload.checklistAnswers,
          inspectorNote: payload.inspectorNote,
          overallResult: payload.overallResult,
          hoursWorked: payload.hoursWorked,
          inspectorSignature: payload.inspectorSignature,
          clientSignature: payload.clientSignature,
          updatedAt: serverTimestamp()
        };
    await updateDoc(doc(db, "workspaces", ws.id, "cases", caseId), updatePayload);
  },

  async updateCaseFinance(caseId, fields) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseId), {
      ...fields,
      updatedAt: serverTimestamp()
    });
    toast("اطلاعات پرونده به‌روزرسانی شد.");
  },

  async postJournalEntry({ dateShamsi, memo, costCenter, lines, refNo = "", contractId = "", contractCode = "" }) {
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
      dateShamsi: d,
      timeStr: nowTimeStr(),
      memo: String(memo || "").slice(0, 400),
      refNo: String(refNo || "").slice(0, 80),
      costCenter: costCenter || "GENERAL",
      staffId: "",
      supplierId: "",
      lines,
      voided: false,
      closingEntry: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (contractId) payload.contractId = contractId;
    if (contractCode) payload.contractCode = contractCode;
    await setDoc(doc(db, "workspaces", ws.id, "journalEntries", id), payload);
    toast(`سند حسابداری #${toPersianDigits(entryNo)} ثبت شد.`);
    return id;
  },

  async confirmCaseInvoice(caseItem) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const net = Math.max(0, Number(caseItem.netAmount) || 0);
      const vat = Math.max(0, Number(caseItem.vatAmount) || 0);
      const total = net + vat;
      if (total > 0 && !caseItem.contractId) {
        const lines = [
          { accountCode: "1200", debit: total, credit: 0, description: `مطالبات پرونده ${caseItem.caseNo} (${caseItem.clientName})` }
        ];
        if (net > 0) lines.push({ accountCode: "4100", debit: 0, credit: net, description: `درآمد خدمات بازرسی ${caseItem.caseNo}` });
        if (vat > 0) lines.push({ accountCode: "2300", debit: 0, credit: vat, description: `ارزش افزوده پرونده ${caseItem.caseNo}` });
        await actions.postJournalEntry({
          dateShamsi: today,
          memo: `تأیید و صدور فاکتور پرونده ${caseItem.caseNo} - ${caseItem.clientName}`,
          costCenter: caseItem.costCenter || "INSPECTION",
          lines,
          refNo: caseItem.caseNo,
          contractId: caseItem.contractId || "",
          contractCode: caseItem.contractCode || ""
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseItem.id), {
        stage: Math.max(1, Number(caseItem.stage) || 1),
        invoiceDateShamsi: today,
        updatedAt: serverTimestamp()
      });
      toast("پیش‌فاکتور تأیید و فاکتور صادر شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async recordCasePayment(caseItem, amount, method) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `دریافت وجه پرونده ${caseItem.caseNo} (${method})`,
        costCenter: caseItem.costCenter || "INSPECTION",
        lines: [
          { accountCode: "1100", debit: amount, credit: 0, description: `واریز به بانک بابت ${caseItem.caseNo}` },
          { accountCode: "1200", debit: 0, credit: amount, description: `تسویه بدهی ${caseItem.clientName}` }
        ],
        refNo: caseItem.caseNo,
        contractId: caseItem.contractId || "",
        contractCode: caseItem.contractCode || ""
      });
      const nextPaid = (Number(caseItem.paidAmount) || 0) + amount;
      const payments = [...(caseItem.payments || []), { amount, dateShamsi: today, method, refNo: "" }];
      await updateDoc(doc(db, "workspaces", state.workspace.id, "cases", caseItem.id), {
        paidAmount: nextPaid,
        payments,
        updatedAt: serverTimestamp()
      });
      toast("دریافت وجه و سند بانکی ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async issueCaseCertificate(caseItem) {
    try {
      const ws = state.workspace;
      const seq = Number(ws.certNextSeq || 1001);
      const yearPrefix = ws.certIncludeYear ? `${currentShamsiYear()}-` : "";
      const code = caseItem.trackingCode || `${ws.certPrefix || "PIP"}-${yearPrefix}${seq}`;
      const issued = todayShamsi();
      const validUntil = addMonthsShamsi(issued, 12);

      await setDoc(doc(db, "publicCertificates", code), {
        certCode: code,
        certType: "INSPECTION",
        workspaceId: ws.id,
        workspaceName: ws.name,
        createdByUid: state.uid,
        holderName: caseItem.serviceName || "بازرسی فنی",
        clientName: caseItem.clientName,
        title: `${caseItem.serviceName} (${caseItem.caseNo})`,
        issuedDateShamsi: issued,
        validUntilShamsi: validUntil,
        scoreOrResult: caseItem.overallResult || "PASS",
        durationOrRef: caseItem.caseNo,
        revoked: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });

      const exp = state.staff.find((s) => s.id === caseItem.expertId);
      const comm = computeCommission(exp, caseItem.netAmount, caseItem.fieldExpenseAmount || 0, caseItem.hoursWorked || 4, 0, ws.defaultCommPercent);
      await updateDoc(doc(db, "workspaces", ws.id, "cases", caseItem.id), {
        stage: 4,
        trackingCode: code,
        issuedDateShamsi: issued,
        validUntilShamsi: validUntil,
        commissionAmount: comm,
        updatedAt: serverTimestamp()
      });
      if (!caseItem.trackingCode) {
        await updateDoc(doc(db, "workspaces", ws.id), {
          certNextSeq: Math.floor(seq) + 1,
          updatedAt: serverTimestamp()
        });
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

  async saveContract(ct) {
    const ws = state.workspace;
    const id = newDocId("cnt");
    await setDoc(doc(db, "workspaces", ws.id, "contracts", id), stripUndefined({
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...ct,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    toast(`پیمان ${ct.contractCode} ثبت شد.`);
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
      statementNo: stmt.statementNo,
      statementCode: stmt.statementCode,
      statementDateShamsi: stmt.statementDateShamsi || todayShamsi(),
      boqLines: [],
      boqCoefficient: contract.boqCoefficient || 1,
      grossAmount: Number(stmt.grossAmount) || 0,
      prevCumulativeGross: Number(stmt.prevCumulativeGross) || 0,
      adjustmentAmount: 0,
      vatPercent: contract.vatPercent || 10,
      vatAmount: Number(stmt.vatAmount) || 0,
      prepaymentDeduction: Number(stmt.prepaymentDeduction) || 0,
      performanceRetention: Number(stmt.performanceRetention) || 0,
      insuranceRetention: Number(stmt.insuranceRetention) || 0,
      taxDeduction: Number(stmt.taxDeduction) || 0,
      penaltyDeduction: 0,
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

  async recordStatementPayment(contract, stmt, amount) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      await actions.postJournalEntry({
        dateShamsi: today,
        memo: `دریافت وجه صورت‌وضعیت #${stmt.statementNo} پیمان ${contract.contractCode}`,
        costCenter: contract.costCenter || "CONTRACTING",
        lines: [
          { accountCode: "1100", debit: amount, credit: 0, description: `واریز وجه صورت‌وضعیت ${stmt.statementCode}` },
          { accountCode: "1200", debit: 0, credit: amount, description: `تسویه مطالبات ${contract.clientName}` }
        ],
        refNo: stmt.statementCode || contract.contractCode,
        contractId: contract.id,
        contractCode: contract.contractCode
      });
      const nextPaid = (Number(stmt.paidAmount) || 0) + amount;
      const payments = [...(stmt.payments || []), { amount, dateShamsi: today, method: "حواله کارفرما", refNo: "" }];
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
      workSummary: lg.workSummary,
      photos: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("گزارش روزانه کارگاه ثبت شد.");
  },

  async saveCourse(crs) {
    const ws = state.workspace;
    const id = newDocId("crs");
    await setDoc(doc(db, "workspaces", ws.id, "courses", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...crs,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`دوره ${crs.courseCode} ایجاد شد.`);
  },

  async updateCourseAttendeesFinance(courseId, attendees) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", courseId), {
      attendees,
      updatedAt: serverTimestamp()
    });
    toast("فهرست فراگیران به‌روزرسانی شد.");
  },

  async updateCourseAttendanceAndGrades(courseId, attendees) {
    // Strictly updates ONLY ['attendees', 'updatedAt'] so INSTRUCTOR rule passes seamlessly!
    await updateDoc(doc(db, "workspaces", state.workspace.id, "courses", courseId), {
      attendees,
      updatedAt: serverTimestamp()
    });
    toast("حضور و غیاب و نمرات فراگیران ثبت شد.");
  },

  async createOfficeLetter(l) {
    const ws = state.workspace;
    const id = newDocId("let");
    await setDoc(doc(db, "workspaces", ws.id, "officeLetters", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...l,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`نامه ${l.letterNo} در دبیرخانه ثبت شد.`);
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
    await setDoc(doc(db, "workspaces", ws.id, "meetingMinutes", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...m,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast("صورتجلسه ثبت شد.");
  },

  async createOfficeTask(t) {
    const ws = state.workspace;
    const id = newDocId("tsk");
    await setDoc(doc(db, "workspaces", ws.id, "officeTasks", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...t,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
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
    const slips = activeStaff.map((s) => computePayrollSlip(s));
    const ws = state.workspace;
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

  async finalizePayrollRun(pr) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const lines = buildPayrollJournalLines(pr, false);
      let jeId = "";
      if (lines.length >= 2) {
        jeId = await actions.postJournalEntry({
          dateShamsi: today,
          memo: `ثبت سند حقوق پرسنل دوره ${pr.periodLabel}`,
          costCenter: pr.defaultCostCenter || "GENERAL",
          lines,
          refNo: `PAY-${pr.periodLabel}`
        });
      }
      await updateDoc(doc(db, "workspaces", state.workspace.id, "payrollRuns", pr.id), {
        status: "FINALIZED",
        journalEntryId: jeId,
        updatedAt: serverTimestamp()
      });
      toast("لیست حقوق نهایی و سند حسابداری آن ثبت شد.");
    } catch (e) {
      toast(e.message);
    }
  },

  async voidAndReverseJournal(je) {
    try {
      const today = todayShamsi();
      ensurePeriodUnlocked(today);
      const revLines = (je.lines || []).map((l) => ({
        accountCode: l.accountCode,
        debit: Number(l.credit) || 0,
        credit: Number(l.debit) || 0,
        description: `برگشت سند #${je.entryNo}`
      }));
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

  async createClient(cl) {
    const ws = state.workspace;
    const id = newDocId("cl");
    await setDoc(doc(db, "workspaces", ws.id, "clients", id), {
      workspaceId: ws.id,
      memberUids: memberUidsOf(ws),
      createdByUid: state.uid,
      ...cl,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    toast(`کارفرما «${cl.name}» ثبت شد.`);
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
    await updateDoc(doc(db, "workspaces", ws.id, "staff", st.id), {
      ...upd,
      updatedAt: serverTimestamp()
    });
    // Also sync workspace role arrays if user has linked uid
    if (st.uid && upd.roles) {
      const wsUpdate = { updatedAt: serverTimestamp() };
      for (const r of ["ADMIN", "ACCOUNTANT", "PROJECT_MANAGER", "ADMIN_OFFICER", "INSPECTOR", "INSTRUCTOR"]) {
        const key = roleMeta(r).wsArrayKey;
        const curr = new Set(ws[key] || []);
        if (upd.roles.includes(r)) curr.add(st.uid);
        else if (r !== "ADMIN" || st.uid !== ws.ownerUid) curr.delete(st.uid);
        wsUpdate[key] = Array.from(curr);
      }
      await updateDoc(doc(db, "workspaces", ws.id), wsUpdate);
    }
    toast("مشخصات و نقش همکار به‌روزرسانی شد.");
  },

  async advanceNcStatus(nc) {
    const next = nc.status === "OPEN" ? "FIXED" : "CLOSED";
    await updateDoc(doc(db, "workspaces", state.workspace.id, "nonConformities", nc.id), {
      status: next,
      updatedAt: serverTimestamp()
    });
    toast(`وضعیت عدم انطباق به ${next} تغییر یافت.`);
  },

  async updateChequeStatus(chqId, status) {
    await updateDoc(doc(db, "workspaces", state.workspace.id, "cheques", chqId), {
      status,
      updatedAt: serverTimestamp()
    });
    toast("وضعیت چک به‌روزرسانی شد.");
  },

  async payPurchase(purId, due) {
    const p = state.purchases.find((x) => x.id === purId);
    if (!p) return;
    await updateDoc(doc(db, "workspaces", state.workspace.id, "purchases", purId), {
      paidAmount: (Number(p.amount) || 0) + (Number(p.vatAmount) || 0),
      updatedAt: serverTimestamp()
    });
    toast("تسویه فاکتور خرید ثبت شد.");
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
  if (perm.canAccessAccounting) items.push({ key: "ACCOUNTING", label: "مالی و حسابداری", icon: "💰" });
  if (perm.canAccessManage) items.push({ key: "MANAGE", label: "مدیریت و دعوت", icon: "⚙️" });
  return items;
}

function renderAuthOrOnboarding() {
  document.getElementById("appShell").style.display = "none";
  const authBox = document.getElementById("authContainer");
  authBox.style.display = "block";

  if (!state.user) {
    setSyncStatus("offline", "در انتظار ورود");
    authBox.innerHTML = `
      <div class="card">
        <div class="badge badge-teal">نسخه تحت وب سامانه ERP شرکت</div>
        <h1 class="page-title" style="margin-top:10px;">ورود همکاران و مدیران</h1>
        <p class="muted">
          برای استفاده از پنل تحت وب «پرهام ایمن پرداز جنوب»، با حساب گوگل خود وارد شوید و در صورت عضویت جدید، کد دعوت (مثلاً <strong style="direction:ltr;">PIP-XXXXXX</strong>) را وارد کنید.
        </p>
        ${state.pendingInviteCode ? `
          <div class="alert alert-emerald">
            کد دعوت <strong>${escHtml(state.pendingInviteCode)}</strong> شناسایی شد؛ بلافاصله پس از ورود با گوگل به شرکت متصل می‌شوید.
          </div>
        ` : ""}
        ${state.authError ? `<div class="alert alert-crimson">${escHtml(state.authError)}</div>` : ""}
        <button class="btn btn-primary" id="googleLoginBtn" style="width:100%;" ${state.authBusy ? "disabled" : ""}>
          ${state.authBusy ? "در حال انتقال به گوگل..." : "ورود با حساب گوگل (Google Sign-In)"}
        </button>
        <div style="margin-top:14px;text-align:center;">
          <a href="./index.html" class="muted" style="font-size:0.84rem;">فراگیر هستید؟ ورود به صفحه آزمون آنلاین ←</a>
        </div>
      </div>
    `;
    document.getElementById("googleLoginBtn").onclick = async () => {
      state.authBusy = true;
      state.authError = "";
      renderAuthOrOnboarding();
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      try {
        await signInWithPopup(auth, provider);
      } catch (err) {
        if (err?.code === "auth/popup-blocked" || err?.code === "auth/operation-not-supported-in-this-environment") {
          await signInWithRedirect(auth, provider);
          return;
        }
        state.authBusy = false;
        state.authError = err?.message || "خطا در ورود با حساب گوگل. از فعال بودن دامنه در Firebase Authentication مطمئن شوید.";
        renderAuthOrOnboarding();
      }
    };
    return;
  }

  // Signed in, but needs workspace or wants to join with invite code
  setSyncStatus("online", "متصل به گوگل ✓");
  authBox.innerHTML = `
    <div class="card">
      <div class="section-header" style="margin-bottom:6px;">
        <div>
          <h2 class="page-title">پیوستن به فضای کاری شرکت</h2>
          <div class="muted">${escHtml(state.user.email || state.user.displayName)}</div>
        </div>
        <button class="btn btn-outline btn-sm" id="logoutBtn">خروج از حساب</button>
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

  // Topbar actions (workspace switcher / invite join / logout)
  const topActions = document.getElementById("topbarActions");
  topActions.innerHTML = `
    <span class="sync-pill" id="syncStatusPill">
      <span class="sync-dot" id="syncDot"></span>
      <span id="syncText">${navigator.onLine ? "همگام‌سازی ابری فعال ✓" : "حالت آفلاین"}</span>
    </span>
    ${state.workspaces.length > 1 ? `
      <select class="select" id="wsSwitcher" style="width:auto;min-height:36px;padding:4px 10px;font-size:0.82rem;">
        ${state.workspaces.map((w) => `<option value="${escHtml(w.id)}" ${w.id === ws.id ? "selected" : ""}>${escHtml(w.name)}</option>`).join("")}
      </select>
    ` : ""}
    <button class="btn btn-ghost btn-sm" id="topbarJoinCodeBtn">+ کد دعوت</button>
    <button class="btn btn-ghost btn-sm" id="topbarSignOutBtn">خروج</button>
  `;

  document.getElementById("topbarSignOutBtn").onclick = () => signOut(auth);
  document.getElementById("topbarJoinCodeBtn").onclick = () => {
    const code = prompt("کد دعوت فضای کاری دیگر را وارد کنید (PIP-XXXXXX):");
    if (code) {
      joinWorkspaceByInvite(code)
        .then(() => toast("به فضای کاری جدید متصل شدید."))
        .catch((e) => toast(e.message));
    }
  };
  const sw = document.getElementById("wsSwitcher");
  if (sw) {
    sw.onchange = async () => {
      const target = state.workspaces.find((w) => w.id === sw.value);
      if (target) {
        state.workspace = target;
        subscribeWorkspaceData();
        renderApp();
        await updateDoc(doc(db, "users", state.uid), { activeWorkspaceId: target.id, updatedAt: serverTimestamp() });
      }
    };
  }

  // Navigation items
  const navItems = getNavItems(perm);
  if (!navItems.some((n) => n.key === state.activeNav)) {
    state.activeNav = navItems[0]?.key || "CASES";
  }

  document.getElementById("sidebarNav").innerHTML = navItems
    .map((n) => `<button class="nav-item ${state.activeNav === n.key ? "active" : ""}" data-nav="${n.key}"><span>${n.icon}</span><span>${n.label}</span></button>`)
    .join("");

  document.getElementById("bottomNav").innerHTML = navItems
    .slice(0, 5)
    .map((n) => `<button class="bottom-nav-btn ${state.activeNav === n.key ? "active" : ""}" data-nav="${n.key}"><span>${n.icon}</span><span>${n.label}</span></button>`)
    .join("");

  // Active Screen View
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
      renderApp();
    };
  });

  // Search inputs (preserve selection caret across re-render)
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

  // Filter chips
  document.querySelectorAll("[data-case-mode]").forEach((b) => { b.onclick = () => { state.ui.caseModeFilter = b.dataset.caseMode; renderApp(); }; });
  document.querySelectorAll("[data-case-stage]").forEach((b) => { b.onclick = () => { state.ui.caseStageFilter = Number(b.dataset.caseStage); renderApp(); }; });
  document.querySelectorAll("[data-contract-domain]").forEach((b) => { b.onclick = () => { state.ui.contractDomainFilter = b.dataset.contractDomain; renderApp(); }; });
  document.querySelectorAll("[data-course-mode]").forEach((b) => { b.onclick = () => { state.ui.courseModeFilter = b.dataset.courseMode; renderApp(); }; });
  document.querySelectorAll("[data-admin-tab]").forEach((b) => { b.onclick = () => { state.ui.adminSubTab = b.dataset.adminTab; renderApp(); }; });
  document.querySelectorAll("[data-acc-tab]").forEach((b) => { b.onclick = () => { state.ui.accSubTab = b.dataset.accTab; renderApp(); }; });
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

  // Action buttons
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
        case "new-client": return showCreateClientModal(actions);
        case "create-invite": {
          const role = document.getElementById("inviteRoleSelect")?.value || "INSPECTOR";
          return actions.createInvite(role);
        }
        case "sync-team":
          return toast("تغییرات دسترسی همکاران فعال است.");
        case "new-cheque": {
          const chequeNo = prompt("شماره چک:");
          const partyName = prompt("نام طرف حساب:");
          const amount = parseNum(prompt("مبلغ چک (ریال):", "0"), 0);
          if (!chequeNo || !partyName || amount <= 0) return;
          const dir = confirm("آیا چک دریافتی است؟ (OK = دریافتی، Cancel = پرداختی)") ? "IN" : "OUT";
          const id = newDocId("chq");
          await setDoc(doc(db, "workspaces", state.workspace.id, "cheques", id), {
            workspaceId: state.workspace.id,
            financeUids: financeUidsOf(state.workspace),
            createdByUid: state.uid,
            direction: dir,
            chequeNo,
            partyName,
            amount,
            dueDateShamsi: todayShamsi(),
            status: "PENDING",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("چک ثبت شد.");
        }
        case "new-supplier": {
          const name = prompt("نام تأمین‌کننده / پیمانکار جزء:");
          if (!name || !name.trim()) return;
          const id = newDocId("sup");
          await setDoc(doc(db, "workspaces", state.workspace.id, "suppliers", id), {
            workspaceId: state.workspace.id,
            financeUids: financeUidsOf(state.workspace),
            createdByUid: state.uid,
            name: name.trim(),
            phone: prompt("شماره تماس:", "") || "",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("تأمین‌کننده ثبت شد.");
        }
        case "new-purchase": {
          if (!state.suppliers.length) return toast("ابتدا یک تأمین‌کننده ثبت کنید.");
          const sup = state.suppliers[0];
          const amount = parseNum(prompt(`مبلغ خرید از ${sup.name} (ریال):`, "0"), 0);
          if (amount <= 0) return;
          const id = newDocId("pur");
          await setDoc(doc(db, "workspaces", state.workspace.id, "purchases", id), {
            workspaceId: state.workspace.id,
            financeUids: financeUidsOf(state.workspace),
            createdByUid: state.uid,
            dateShamsi: todayShamsi(),
            supplierId: sup.id,
            supplierName: sup.name,
            invoiceNo: "",
            accountCode: "5300",
            costCenter: "GENERAL",
            amount,
            vatAmount: 0,
            paidAmount: 0,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("فاکتور خرید ثبت شد.");
        }
        case "new-petty": {
          const st = state.staff[0];
          if (!st) return;
          const amt = parseNum(prompt(`مبلغ هزینه تنخواه ${st.name} (ریال):`, "0"), 0);
          if (amt <= 0) return;
          const id = newDocId("pt");
          await setDoc(doc(db, "workspaces", state.workspace.id, "pettyCash", id), {
            workspaceId: state.workspace.id,
            memberUids: memberUidsOf(state.workspace),
            createdByUid: state.uid,
            staffId: st.id,
            staffUid: st.uid || "",
            staffName: st.name,
            txType: "EXPENSE",
            amount: amt,
            description: prompt("شرح هزینه:", "هزینه اداری / میدانی") || "",
            dateShamsi: todayShamsi(),
            approved: state.perm.isFinance,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("تراکنش تنخواه ثبت شد.");
        }
        case "new-equipment": {
          const name = prompt("نام تجهیز یا مال اداری:");
          if (!name || !name.trim()) return;
          const qr = prompt("کد اموال / QR:", `EQ-${Date.now().toString().slice(-4)}`) || "EQ-100";
          const id = newDocId("eq");
          await setDoc(doc(db, "workspaces", state.workspace.id, "equipment", id), {
            workspaceId: state.workspace.id,
            memberUids: memberUidsOf(state.workspace),
            createdByUid: state.uid,
            qrCode: qr,
            name: name.trim(),
            equipmentKind: state.perm.isFinance ? "LAB_INSTRUMENT" : "OFFICE_ASSET",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("تجهیز / مال اداری ثبت شد.");
        }
        case "new-nc": {
          const c = state.cases[0];
          if (!c) return toast("ابتدا حداقل یک پرونده بازرسی ثبت شده باشد.");
          const desc = prompt(`شرح عدم انطباق برای پرونده ${c.caseNo}:`);
          if (!desc || !desc.trim()) return;
          const id = newDocId("nc");
          await setDoc(doc(db, "workspaces", state.workspace.id, "nonConformities", id), {
            workspaceId: state.workspace.id,
            memberUids: memberUidsOf(state.workspace),
            createdByUid: state.uid,
            caseId: c.id,
            caseNo: c.caseNo,
            clientName: c.clientName,
            source: "گزارش بازرسی",
            description: desc.trim(),
            dueDateShamsi: addMonthsShamsi(todayShamsi(), 1),
            status: "OPEN",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
          return toast("عدم انطباق ثبت شد.");
        }
      }
    };
  });

  // Inline row actions
  document.querySelectorAll("[data-review-leave]").forEach((b) => {
    b.onclick = () => actions.reviewLeaveRequest(b.dataset.reviewLeave, b.dataset.decision);
  });
  document.querySelectorAll("[data-cycle-task]").forEach((b) => {
    b.onclick = () => actions.cycleOfficeTask(b.dataset.cycleTask, b.dataset.next);
  });
  document.querySelectorAll("[data-finalize-payroll]").forEach((b) => {
    b.onclick = () => {
      const pr = state.payrollRuns.find((p) => p.id === b.dataset.finalizePayroll);
      if (pr) actions.finalizePayrollRun(pr);
    };
  });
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
  document.querySelectorAll("[data-advance-nc]").forEach((b) => {
    b.onclick = () => {
      const nc = state.nonConformities.find((n) => n.id === b.dataset.advanceNc);
      if (nc) actions.advanceNcStatus(nc);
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
  document.querySelectorAll("[data-open-letter]").forEach((b) => {
    b.onclick = () => {
      const l = state.officeLetters.find((x) => x.id === b.dataset.openLetter);
      if (!l) return;
      openModal(
        `نامه ${l.letterNo} — ${l.subject}`,
        `<p class="muted">تاریخ: ${toPersianDigits(l.dateShamsi)} • طرف: ${escHtml(l.partyName || "-")}</p><div style="white-space:pre-wrap;line-height:1.9;">${escHtml(l.bodyText || "-")}</div>`,
        `<button class="btn btn-outline" id="ltPrClose">بستن</button><button class="btn btn-primary" onclick="window.print()">چاپ</button>`
      );
      document.getElementById("ltPrClose").onclick = closeModal;
    };
  });
  document.querySelectorAll("[data-open-meeting]").forEach((b) => {
    b.onclick = () => {
      const m = state.meetingMinutes.find((x) => x.id === b.dataset.openMeeting);
      if (!m) return;
      openModal(
        `${m.minuteNo} — ${m.title}`,
        `<p class="muted">تاریخ: ${toPersianDigits(m.dateShamsi)} • حاضرین: ${escHtml(m.attendeesText || "-")}</p><div style="white-space:pre-wrap;line-height:1.9;">${escHtml(m.summaryNotes || "-")}</div>`,
        `<button class="btn btn-outline" id="mtPrClose">بستن</button>`
      );
      document.getElementById("mtPrClose").onclick = closeModal;
    };
  });
}

// ==================== AUTH STATE LISTENER ====================

getRedirectResult(auth).catch((err) => {
  if (err && err.message) {
    state.authError = err.message;
  }
});

onAuthStateChanged(auth, async (user) => {
  if (userUnsub) { userUnsub(); userUnsub = null; }
  if (wsUnsub) { wsUnsub(); wsUnsub = null; }
  clearSubcollections();

  state.user = user;
  state.uid = user ? user.uid : "";
  state.authBusy = false;

  if (!user) {
    state.workspaces = [];
    state.workspace = null;
    state.perm = computePermissions(null, "");
    renderApp();
    return;
  }

  // Subscribe user profile
  userUnsub = onSnapshot(doc(db, "users", user.uid), (snap) => {
    state.userProfile = snap.exists() ? snap.data() : null;
  });

  // Subscribe workspaces user belongs to
  const wsQuery = query(collection(db, "workspaces"), where("memberUids", "array-contains", user.uid));
  wsUnsub = onSnapshot(
    wsQuery,
    async (snap) => {
      state.workspaces = snap.docs.map((d) => ({ id: d.id, ...d.data() }));

      if (state.pendingInviteCode) {
        const pending = state.pendingInviteCode;
        state.pendingInviteCode = "";
        try {
          sessionStorage.removeItem("pip_pending_invite");
        } catch (_) {}
        try {
          await joinWorkspaceByInvite(pending);
          toast("با کد دعوت به فضای کاری متصل شدید ✓");
          return; // Snapshot will re-fire with new workspace
        } catch (err) {
          state.authError = err?.message || "خطا در اتصال با کد دعوت";
        }
      }

      if (state.workspaces.length > 0) {
        const activeId = state.userProfile?.activeWorkspaceId;
        const chosen = state.workspaces.find((w) => w.id === activeId) || state.workspaces[0];
        const prevId = state.workspace?.id;
        state.workspace = chosen;
        if (chosen.id !== prevId) {
          subscribeWorkspaceData();
        } else {
          state.perm = computePermissions(chosen, user.uid);
        }
      } else {
        state.workspace = null;
      }
      renderApp();
    },
    (err) => {
      state.authError = err?.message || "خطا در دریافت فضای کاری";
      renderApp();
    }
  );
});

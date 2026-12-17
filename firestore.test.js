const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ACCOUNTANT_UID = "acct_uid_002";
const INSPECTOR_UID = "insp_uid_003";
const INSTRUCTOR_UID = "inst_uid_004";
const OUTSIDER_UID = "outsider_uid_999";
const WS_ID = "ws_parham_01";
const INV_INSP_ID = "INV_INSP_ABC123";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureTs = () => new Date(Date.now() + 120000);

async function seedWorkspaceWithTeam() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTs(20000);
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [ACCOUNTANT_UID],
      inspectorUids: [INSPECTOR_UID],
      instructorUids: [INSTRUCTOR_UID],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("1. Unauthenticated users are completely blocked", async () => {
  await seedWorkspaceWithTeam();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ADMIN_UID).get());
  await assertFails(unauthDb.collection("workspaces").doc(WS_ID).get());
  await assertFails(
    unauthDb.collection("workspaces").doc(WS_ID).collection("cases").get()
  );
  await assertFails(
    unauthDb.collection("workspaces").doc(WS_ID).collection("journalEntries").get()
  );
});

test("2. UserProfile CRUD, immutability, and timestamp tampering defense", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "oysey1005@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastTs(10000);

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "مدیرعامل پرهام",
      email: "oysey1005@gmail.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).update({
      activeWorkspaceId: WS_ID,
      updatedAt: pastTs(1000),
    })
  );

  // Tampering createdAt fails
  await assertFails(
    adminDb.collection("users").doc(ADMIN_UID).update({
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );

  // Tampering future updatedAt fails
  await assertFails(
    adminDb.collection("users").doc(ADMIN_UID).update({
      displayName: "Tamper",
      updatedAt: futureTs(),
    })
  );

  // Another user cannot read or write ADMIN's profile
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(outsiderDb.collection("users").doc(ADMIN_UID).get());
});

test("3. Workspace create rejects @DocumentId 'id' and extra ghost fields; invite join enforces exact role", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(10000);

  // Rejects @DocumentId 'id' in payload
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).set({
      id: WS_ID,
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID],
      adminUids: [ADMIN_UID],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Solo workspace creation without atomic appConfig/adminLock fails
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [],
      inspectorUids: [],
      instructorUids: [],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid atomic workspace + global adminLock batch creation
  const lockBatch = adminDb.batch();
  lockBatch.set(adminDb.collection("workspaces").doc(WS_ID), {
    name: "پرهام ایمن پرداز جنوب",
    ownerUid: ADMIN_UID,
    memberUids: [ADMIN_UID],
    adminUids: [ADMIN_UID],
    accountantUids: [],
    inspectorUids: [],
    instructorUids: [],
    vatPercent: 10,
    defaultCommPercent: 25,
    certPrefix: "PIP",
    certNextSeq: 1001,
    certIncludeYear: true,
    createdAt: ts,
    updatedAt: ts,
  });
  lockBatch.set(adminDb.collection("appConfig").doc("adminLock"), {
    locked: true,
    adminUid: ADMIN_UID,
    workspaceId: WS_ID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(lockBatch.commit());

  // Second user on another device CANNOT create another workspace once adminLock exists
  const outsiderBatch = outsiderDb.batch();
  outsiderBatch.set(outsiderDb.collection("workspaces").doc("ws_attacker"), {
    name: "شرکت جعلی",
    ownerUid: OUTSIDER_UID,
    memberUids: [OUTSIDER_UID],
    adminUids: [OUTSIDER_UID],
    vatPercent: 10,
    defaultCommPercent: 25,
    certPrefix: "ATK",
    certNextSeq: 1001,
    certIncludeYear: true,
    createdAt: ts,
    updatedAt: ts,
  });
  outsiderBatch.set(outsiderDb.collection("appConfig").doc("adminLock"), {
    locked: true,
    adminUid: OUTSIDER_UID,
    workspaceId: "ws_attacker",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(outsiderBatch.commit());

  // Admin can update technical manager & certificate seals
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).update({
      techDirectorName: "مهندس فنی",
      techDirectorSignatureBase64: "b64_tech_sig",
      directorSignatureBase64: "b64_dir_sig",
      stampImageBase64: "b64_stamp",
      updatedAt: pastTs(5000),
    })
  );

  // Admin creates an INSPECTOR invite
  await assertSucceeds(
    adminDb.collection("workspaceInvites").doc(INV_INSP_ID).set({
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      role: "INSPECTOR",
      createdByUid: ADMIN_UID,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Uninvited / self-escalating join without valid invite fails
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).update({
      memberUids: [ADMIN_UID, OUTSIDER_UID],
      adminUids: [ADMIN_UID, OUTSIDER_UID],
      updatedAt: pastTs(1000),
    })
  );

  // Inspector cannot use INSPECTOR invite to escalate into adminUids
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).update({
      lastInviteId: INV_INSP_ID,
      memberUids: [ADMIN_UID, INSPECTOR_UID],
      adminUids: [ADMIN_UID, INSPECTOR_UID],
      updatedAt: pastTs(1000),
    })
  );

  // Unjoined colleague cannot read workspace before joining, but can update with valid invite and then read + create staff doc
  await assertFails(inspDb.collection("workspaces").doc(WS_ID).get());
  await assertSucceeds(inspDb.collection("workspaceInvites").doc(INV_INSP_ID).get());
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).update({
      lastInviteId: INV_INSP_ID,
      memberUids: [ADMIN_UID, INSPECTOR_UID],
      inspectorUids: [INSPECTOR_UID],
      updatedAt: pastTs(1000),
    })
  );
  await assertSucceeds(inspDb.collection("workspaces").doc(WS_ID).get());
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${INSPECTOR_UID}`).set({
      workspaceId: WS_ID,
      memberUids: [ADMIN_UID, INSPECTOR_UID],
      createdByUid: INSPECTOR_UID,
      uid: INSPECTOR_UID,
      name: "همکار بازرس",
      email: "insp@example.com",
      role: "INSPECTOR",
      commissionMode: "PERCENT_GROSS",
      commissionRate: 0,
      partnerSharePercent: 0,
      pettyCashBalance: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("4. InspectionCase field execution vs finance isolation and CasePhoto + NC", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(15000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1404-001",
      clientId: "cli_1",
      clientName: "پتروشیمی بندر امام",
      serviceCode: "earthing",
      serviceName: "ارتینگ و هم‌بندی",
      costCenter: "INSPECTION",
      stage: 2,
      dateShamsi: "1404/09/01",
      netAmount: 50000000,
      vatAmount: 5000000,
      paidAmount: 0,
      expertId: "staff_insp_1",
      expertUid: INSPECTOR_UID,
      expertName: "مهندس رضایی",
      projectAddress: "بندر ماهشهر، منطقه ویژه اقتصادی پتروشیمی، سایت ۳",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Mirrored Kotlin repository list query works for member, unfiltered query fails
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases")
      .where("memberUids", "array-contains", INSPECTOR_UID).get()
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").get()
  );

  // Outsider fails
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").get()
  );

  // Inspector updates field execution & signature (stage capped at 3)
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      stage: 3,
      visitDateShamsi: "1404/09/03",
      gpsCoords: "30.4321,49.0876",
      overallResult: "PASS",
      inspectorSignature: "0.1,0.2;0.5,0.6",
      updatedAt: pastTs(1000),
    })
  );

  // Inspector CANNOT alter financials, stage=4 certificate fields, projectAddress, fieldExpenseAmount, or caseExpenses
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      paidAmount: 55000000,
      commissionAmount: 40000000,
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      stage: 4,
      trackingCode: "PIP-1404-9999",
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      projectAddress: "نشانی تغییریافته توسط بازرس",
      fieldExpenseAmount: 500000,
      caseExpenses: [{ id: "cexp_1", title: "هزینه غیرمجاز", amount: 500000, dateShamsi: "1404/09/03" }],
      updatedAt: pastTs(900),
    })
  );

  // Accountant CAN record payment, commission, projectExpenses, projectAddress, issue stage 4 cert, and edit commission at stage 4
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      stage: 4,
      trackingCode: "PIP-1404-0001",
      paidAmount: 55000000,
      commissionAmount: 12500000,
      fieldExpenseAmount: 1800000,
      caseExpenses: [{ id: "cexp_1", title: "ایاب و ذهاب پروژه", amount: 1800000, dateShamsi: "1404/09/03" }],
      projectAddress: "بندر ماهشهر، سایت ۳، واحد الفین",
      updatedAt: pastTs(800),
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1").update({
      commissionAmount: 15000000,
      updatedAt: pastTs(700),
    })
  );

  // Inspector uploads watermarked CasePhoto thumbnail
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_1")
      .collection("photos").doc("ph_1").set({
        workspaceId: WS_ID,
        memberUids,
        createdByUid: INSPECTOR_UID,
        caseId: "case_1",
        itemKey: "e2",
        caption: "اتصال هم‌بندی شینه اصلی",
        gpsCoords: "30.4321,49.0876",
        capturedAtShamsi: "1404/09/03 10:15",
        thumbnailBase64: "data_base64_stub",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Inspector logs NonConformity
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("nonConformities").doc("nc_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      caseId: "case_1",
      caseNo: "P-1404-001",
      clientName: "پتروشیمی بندر امام",
      source: "مقاومت ارت چاه ۲",
      description: "مقاومت ۷.۵ اهم بالاتر از حد مجاز ۵ اهم",
      dueDateShamsi: "1404/09/15",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("5. Training course RBAC & PettyCash approval separation", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      courseCode: "TRN-1404-01",
      title: "کار در ارتفاع و هارنس",
      durationHours: 16,
      instructorId: "st_inst_1",
      instructorUid: INSTRUCTOR_UID,
      instructorName: "مهندس نادری",
      minPassingScore: 70,
      maxAbsences: 1,
      requirePaymentForCert: true,
      attendees: [
        { attendeeId: "att_1", name: "علی محمدی", attendanceBySession: {}, theoryScore: 0, practicalScore: 0, feePaid: false }
      ],
      status: "ONGOING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Instructor CAN update attendance & scores on existing attendees (same list length)
  await assertSucceeds(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_1").update({
      attendees: [
        { attendeeId: "att_1", name: "علی محمدی", attendanceBySession: { s1: true }, theoryScore: 85, practicalScore: 90, feePaid: false }
      ],
      updatedAt: pastTs(1000),
    })
  );

  // Instructor CANNOT add/delete attendees or alter status, layout, exam config, signature, or fees
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_1").update({
      attendees: [
        { attendeeId: "att_1", name: "علی محمدی", attendanceBySession: { s1: true }, theoryScore: 85, practicalScore: 90, feePaid: false },
        { attendeeId: "att_2", name: "فراگیر جدید غیرمجاز", attendanceBySession: {}, theoryScore: 0, practicalScore: 0, feePaid: false }
      ],
      updatedAt: pastTs(950),
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_1").update({
      status: "COMPLETED",
      certLayoutJson: "{\"elements\":[]}",
      updatedAt: pastTs(920),
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_1").update({
      instructorFee: 999999999,
      updatedAt: pastTs(900),
    })
  );

  // Inspector & Instructor CANNOT submit petty cash directly; Finance handles petty cash
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("pettyCash").doc("pc_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      staffId: "st_insp_1",
      staffUid: INSPECTOR_UID,
      staffName: "مهندس رضایی",
      txType: "EXPENSE",
      amount: 1200000,
      description: "کرایه رفت و برگشت سایت ماهشهر",
      dateShamsi: "1404/09/03",
      approved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("pettyCash").doc("pc_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      staffId: "st_insp_1",
      staffUid: INSPECTOR_UID,
      staffName: "مهندس رضایی",
      txType: "EXPENSE",
      amount: 1200000,
      description: "کرایه رفت و برگشت سایت ماهشهر",
      dateShamsi: "1404/09/03",
      approved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("pettyCash").doc("pc_1").update({
      approved: true,
      updatedAt: pastTs(800),
    })
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("pettyCash").doc("pc_1").update({
      approved: true,
      updatedAt: pastTs(700),
    })
  );
});

test("6. Strict finance isolation: JournalEntries, Cheques, Suppliers, Purchases", async () => {
  await seedWorkspaceWithTeam();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const ts = pastTs(10000);
  const financeUids = [ADMIN_UID, ACCOUNTANT_UID];

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      entryNo: 1,
      dateShamsi: "1404/09/03",
      memo: "شناسایی درآمد پرونده ارتینگ",
      costCenter: "INSPECTION",
      lines: [
        { accountCode: "1200", debit: 55000000, credit: 0 },
        { accountCode: "4100", debit: 0, credit: 50000000 },
        { accountCode: "2300", debit: 0, credit: 5000000 },
      ],
      voided: false,
      closingEntry: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Accountant list query with financeUids succeeds; unfiltered fails
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries")
      .where("financeUids", "array-contains", ACCOUNTANT_UID).get()
  );
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").get()
  );

  // Inspector and Instructor are completely blocked from reading/writing or scraping finance ledgers
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("journalEntries")
      .where("financeUids", "array-contains", ACCOUNTANT_UID).get()
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("journalEntries").get()
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_1").get()
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("cheques").get()
  );

  // Journal lines cannot be rewritten or deleted (audit trail); only voided can be set
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_1").update({
      memo: "تغییر غیرمجاز مبلغ",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_1").delete()
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_1").update({
      voided: true,
      updatedAt: pastTs(400),
    })
  );
});

test("7. PublicCertificates allow single-doc exact lookup, block listing, and restrict write ownership to Finance/Admin", async () => {
  await seedWorkspaceWithTeam();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(5000);

  // Inspector & Instructor CANNOT publish public certificates
  await assertFails(
    inspDb.collection("publicCertificates").doc("PIP-1405-1001").set({
      certCode: "PIP-1405-1001",
      certType: "INSPECTION",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      createdByUid: INSPECTOR_UID,
      holderName: "پتروشیمی مارون",
      title: "ارتینگ",
      issuedDateShamsi: "1405/01/15",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    instDb.collection("publicCertificates").doc("PIP-1405-1002").set({
      certCode: "PIP-1405-1002",
      certType: "TRAINING",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      createdByUid: INSTRUCTOR_UID,
      holderName: "علی محمدی",
      title: "کار در ارتفاع",
      issuedDateShamsi: "1405/01/15",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Accountant/Admin CAN publish public certificates
  await assertSucceeds(
    acctDb.collection("publicCertificates").doc("PIP-1405-1001").set({
      certCode: "PIP-1405-1001",
      certType: "TRAINING",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      createdByUid: ACCOUNTANT_UID,
      holderName: "علی محمدی",
      clientName: "پتروشیمی مارون",
      title: "کار در ارتفاع",
      issuedDateShamsi: "1405/01/15",
      validUntilShamsi: "1406/01/15",
      scoreOrResult: "92 از 100",
      durationOrRef: "16 ساعت",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unauthenticated exact-code lookup succeeds; listing blocked
  await assertSucceeds(unauthDb.collection("publicCertificates").doc("PIP-1405-1001").get());
  await assertFails(unauthDb.collection("publicCertificates").get());
  await assertFails(inspDb.collection("publicCertificates").get());

  // Outsider cannot forge or overwrite certificates
  await assertFails(
    outsiderDb.collection("publicCertificates").doc("PIP-1405-9999").set({
      certCode: "PIP-1405-9999",
      certType: "TRAINING",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      createdByUid: OUTSIDER_UID,
      holderName: "جعلی",
      title: "جعلی",
      issuedDateShamsi: "1405/01/15",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    outsiderDb.collection("publicCertificates").doc("PIP-1405-1001").update({
      revoked: true,
      updatedAt: pastTs(1000),
    })
  );

  // Admin can create and re-sync fallback inspection certificate code like PIP-P-1405-112
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(
    adminDb.collection("publicCertificates").doc("PIP-P-1405-112").set({
      certCode: "PIP-P-1405-112",
      certType: "INSPECTION",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      createdByUid: ADMIN_UID,
      holderName: "پتروشیمی جم",
      clientName: "پتروشیمی جم",
      title: "بازرسی فنی جرثقیل",
      issuedDateShamsi: "1405/09/15",
      validUntilShamsi: "1406/09/15",
      scoreOrResult: "تأیید و منطبق با استاندارد",
      durationOrRef: "پرونده P-1405-112",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("publicCertificates").doc("PIP-P-1405-112").update({
      validUntilShamsi: "1406/10/01",
      updatedAt: pastTs(1000),
    })
  );
  await assertSucceeds(unauthDb.collection("publicCertificates").doc("PIP-P-1405-112").get());
});

test("8. PublicExams allow single-token lookup, single-use student submission, and block tampering/scraping", async () => {
  await seedWorkspaceWithTeam();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(8000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];
  const token = "EXM-ABC123DEF456";

  // Pure Instructor cannot issue online exam links
  await assertFails(
    instDb.collection("publicExams").doc(token).set({
      examToken: token,
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      memberUids,
      createdByUid: INSTRUCTOR_UID,
      courseId: "crs_1",
      courseCode: "TRN-1404-01",
      courseTitle: "کار در ارتفاع",
      attendeeId: "att_1",
      attendeeName: "علی محمدی",
      attendeeNationalId: "1234567890",
      attemptNumber: 1,
      durationMinutes: 30,
      minPassingScore: 70,
      questions: [
        { id: "q1", prompt: "حداکثر وزن مجاز؟", options: ["۱۰۰", "۱۲۰", "۱۵۰", "۲۰۰"], points: 10 },
        { id: "q2", prompt: "ارتفاع الزامی؟", options: ["۱.۲", "۱.۸", "۲.۵", "۳"], points: 10 },
      ],
      status: "OPEN",
      submitted: false,
      answers: [],
      score: 0,
      correctCount: 0,
      totalQuestions: 2,
      createdAtShamsi: "1405/01/15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    acctDb.collection("publicExams").doc(token).set({
      examToken: token,
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      courseId: "crs_1",
      courseCode: "TRN-1404-01",
      courseTitle: "کار در ارتفاع",
      attendeeId: "att_1",
      attendeeName: "علی محمدی",
      attendeeNationalId: "1234567890",
      attemptNumber: 1,
      durationMinutes: 30,
      minPassingScore: 70,
      questions: [
        { id: "q1", prompt: "حداکثر وزن مجاز؟", options: ["۱۰۰", "۱۲۰", "۱۵۰", "۲۰۰"], points: 10 },
        { id: "q2", prompt: "ارتفاع الزامی؟", options: ["۱.۲", "۱.۸", "۲.۵", "۳"], points: 10 },
      ],
      status: "OPEN",
      submitted: false,
      answers: [],
      score: 0,
      correctCount: 0,
      totalQuestions: 2,
      createdAtShamsi: "1405/01/15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unauthenticated student can read exact token, cannot list collection
  await assertSucceeds(unauthDb.collection("publicExams").doc(token).get());
  await assertFails(unauthDb.collection("publicExams").get());
  await assertFails(outsiderDb.collection("publicExams").get());

  // Unauthenticated student cannot tamper with questions or score directly
  await assertFails(
    unauthDb.collection("publicExams").doc(token).update({
      submitted: true,
      status: "GRADED",
      score: 100,
      answers: [1, 1],
      submittedAt: pastTs(2000),
      updatedAt: pastTs(2000),
    })
  );

  // Valid single-use unauthenticated submission succeeds
  await assertSucceeds(
    unauthDb.collection("publicExams").doc(token).update({
      submitted: true,
      status: "SUBMITTED",
      answers: [0, 1],
      submittedAt: pastTs(1500),
      updatedAt: pastTs(1500),
    })
  );

  // Double-submission is blocked once submitted == true
  await assertFails(
    unauthDb.collection("publicExams").doc(token).update({
      submitted: true,
      status: "SUBMITTED",
      answers: [1, 1],
      submittedAt: pastTs(1000),
      updatedAt: pastTs(1000),
    })
  );

  // Finance/Admin grades the submitted exam (pure Instructor blocked from altering publicExams)
  await assertFails(
    instDb.collection("publicExams").doc(token).update({
      status: "GRADED",
      score: 50,
      correctCount: 1,
      totalQuestions: 2,
      gradedByUid: INSTRUCTOR_UID,
      updatedAt: pastTs(600),
    })
  );
  await assertSucceeds(
    acctDb.collection("publicExams").doc(token).update({
      status: "GRADED",
      score: 50,
      correctCount: 1,
      totalQuestions: 2,
      gradedByUid: ACCOUNTANT_UID,
      updatedAt: pastTs(500),
    })
  );
});

test("9. Shared course exam with National ID participants enforces single-doc lookup, single submit, and retake reset", async () => {
  await seedWorkspaceWithTeam();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(9000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];
  const sharedToken = "CRS-SHARED987654";
  const nid = "0012345678";

  await assertSucceeds(
    acctDb.collection("publicExams").doc(sharedToken).set({
      examToken: sharedToken,
      sessionMode: "SHARED",
      workspaceId: WS_ID,
      workspaceName: "پرهام ایمن پرداز جنوب",
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      courseId: "crs_1",
      courseCode: "TRN-1404-01",
      courseTitle: "کار در ارتفاع",
      attendeeId: "SHARED",
      attendeeName: "همه فراگیران دوره",
      attendeeNationalId: "",
      attemptNumber: 1,
      durationMinutes: 30,
      minPassingScore: 70,
      questions: [
        { id: "q1", prompt: "حداکثر وزن مجاز؟", options: ["۱۰۰", "۱۲۰", "۱۵۰", "۲۰۰"], points: 10 },
        { id: "q2", prompt: "ارتفاع الزامی؟", options: ["۱.۲", "۱.۸", "۲.۵", "۳"], points: 10 },
      ],
      status: "OPEN",
      submitted: false,
      answers: [],
      score: 0,
      correctCount: 0,
      totalQuestions: 2,
      createdAtShamsi: "1405/01/15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    acctDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).set({
      examToken: sharedToken,
      nationalId: nid,
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      courseId: "crs_1",
      attendeeId: "att_1",
      attendeeName: "علی محمدی",
      attemptNumber: 1,
      status: "OPEN",
      submitted: false,
      answers: [],
      score: 0,
      correctCount: 0,
      totalQuestions: 2,
      createdAtShamsi: "1405/01/15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unauthenticated attendee can look up exact National ID doc, CANNOT list participants
  await assertSucceeds(unauthDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).get());
  await assertFails(unauthDb.collection("publicExams").doc(sharedToken).collection("participants").get());
  await assertFails(outsiderDb.collection("publicExams").doc(sharedToken).collection("participants").get());

  // Unauthenticated student cannot write directly into parent SHARED doc
  await assertFails(
    unauthDb.collection("publicExams").doc(sharedToken).update({
      submitted: true,
      status: "SUBMITTED",
      answers: [0, 1],
      submittedAt: pastTs(3000),
      updatedAt: pastTs(3000),
    })
  );

  // Unauthenticated student cannot forge score on participant doc
  await assertFails(
    unauthDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      submitted: true,
      status: "GRADED",
      score: 100,
      answers: [0, 1],
      submittedAt: pastTs(2500),
      updatedAt: pastTs(2500),
    })
  );

  // Valid single-use submission by attendee using National ID succeeds
  await assertSucceeds(
    unauthDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      submitted: true,
      status: "SUBMITTED",
      answers: [1, 1],
      submittedAt: pastTs(2000),
      updatedAt: pastTs(2000),
    })
  );

  // Double-submission is blocked
  await assertFails(
    unauthDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      submitted: true,
      status: "SUBMITTED",
      answers: [0, 0],
      submittedAt: pastTs(1500),
      updatedAt: pastTs(1500),
    })
  );

  // Pure Instructor CANNOT alter/reset publicExam participants; Finance/Admin grades and resets retake
  await assertFails(
    instDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      status: "GRADED",
      score: 100,
      correctCount: 2,
      totalQuestions: 2,
      gradedByUid: INSTRUCTOR_UID,
      updatedAt: pastTs(1100),
    })
  );

  await assertSucceeds(
    acctDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      status: "GRADED",
      score: 100,
      correctCount: 2,
      totalQuestions: 2,
      gradedByUid: ACCOUNTANT_UID,
      updatedAt: pastTs(1000),
    })
  );

  await assertSucceeds(
    acctDb.collection("publicExams").doc(sharedToken).collection("participants").doc(nid).update({
      attemptNumber: 2,
      status: "OPEN",
      submitted: false,
      answers: [],
      score: 0,
      correctCount: 0,
      submittedAt: null,
      updatedAt: pastTs(500),
    })
  );

  // Member query aligned with OperationsRepository
  await assertSucceeds(
    instDb.collection("publicExams").doc(sharedToken).collection("participants")
      .where("memberUids", "array-contains", INSTRUCTOR_UID).get()
  );
});

test("10. Multi-client/attendee courseInvoices allow finance updates and block instructors/outsiders", async () => {
  await seedWorkspaceWithTeam();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_multi").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      courseCode: "TRN-1405-101",
      title: "ایمنی کار در ارتفاع پیشرفته",
      status: "ONGOING",
      courseInvoices: [
        {
          id: "inv_1",
          partyType: "CLIENT",
          clientId: "cli_1",
          partyName: "پتروشیمی مارون",
          invoiceNo: "TRN-INV-1405-101-1",
          invoiceStage: 0,
          netAmount: 6000000,
          vatAmount: 600000,
          paidAmount: 0
        },
        {
          id: "inv_2",
          partyType: "ATTENDEE",
          attendeeId: "att_5",
          partyName: "رضا کریمی",
          nationalId: "0012345678",
          invoiceNo: "TRN-INV-1405-101-2",
          invoiceStage: 1,
          netAmount: 4000000,
          vatAmount: 400000,
          paidAmount: 4400000
        }
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Accountant can update split courseInvoices
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_multi").update({
      courseInvoices: [
        {
          id: "inv_1",
          partyType: "CLIENT",
          clientId: "cli_1",
          partyName: "پتروشیمی مارون",
          invoiceNo: "TRN-INV-1405-101-1",
          invoiceStage: 1,
          netAmount: 6000000,
          vatAmount: 600000,
          paidAmount: 0
        }
      ],
      updatedAt: pastTs(500),
    })
  );

  // Instructor CANNOT tamper with courseInvoices
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_multi").update({
      courseInvoices: [],
      updatedAt: pastTs(400),
    })
  );

  // Outsider CANNOT read or write multi-client course
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_multi").get()
  );
});

test("11. Multi-role StaffMember CRUD, validation, and admin deletion", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  // Rejects invalid role inside roles array
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_bad").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      name: "همکار نامعتبر",
      role: "ADMIN",
      roles: ["ADMIN", "UNKNOWN_ROLE"],
      commissionMode: "PERCENT_GROSS",
      commissionRate: 25,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates multi-role StaffMember (CEO + Inspector + Instructor)
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      name: "مهندس سهرابی",
      phone: "09120000000",
      role: "ADMIN",
      roles: ["ADMIN", "INSPECTOR", "INSTRUCTOR"],
      commissionMode: "PERCENT_GROSS",
      commissionRate: 30,
      partnerSharePercent: 50,
      pettyCashBalance: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Accountant cannot overwrite roles or delete staff
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").update({
      roles: ["INSPECTOR"],
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").delete()
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").delete()
  );

  // Admin can update roles and delete StaffMember
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").update({
      role: "INSPECTOR",
      roles: ["INSPECTOR", "INSTRUCTOR"],
      updatedAt: pastTs(400),
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_multi").delete()
  );
});

test("12. Second-device invite join across all roles, non-existent staff probe, post-join observers, and remove-rejoin", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastTs(20000);

  // Full production-like workspace with optional fields populated
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [],
      inspectorUids: [],
      instructorUids: [],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      useDigitalStampOnPdf: true,
      terms: "شرایط و ضوابط استاندارد گواهینامه ایمنی",
      directorName: "مدیرعامل",
      directorSignatureBase64: "sig_dir_abc",
      techDirectorName: "مدیر فنی",
      techDirectorSignatureBase64: "sig_tech_abc",
      stampImageBase64: "stamp_abc",
      defaultCertLayoutJson: "{\"orientation\":\"PORTRAIT\"}",
      invoiceLayoutJson: "{\"showLogo\":true}",
      examPortalBaseUrl: "https://oysey1004-lab.github.io/pipj/",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("appConfig").doc("adminLock").set({
      locked: true,
      adminUid: ADMIN_UID,
      workspaceId: WS_ID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Admin creates invites for INSTRUCTOR, ACCOUNTANT, INSPECTOR, ADMIN
  const invites = [
    ["PIP-INST01", "INSTRUCTOR", INSTRUCTOR_UID],
    ["PIP-ACCT01", "ACCOUNTANT", ACCOUNTANT_UID],
    ["PIP-INSP01", "INSPECTOR", INSPECTOR_UID],
    ["PIP-ADMN01", "ADMIN", "second_admin_uid"],
  ];
  for (const [code, role] of invites) {
    await assertSucceeds(
      adminDb.collection("workspaceInvites").doc(code).set({
        workspaceId: WS_ID,
        workspaceName: "پرهام ایمن پرداز جنوب",
        role,
        createdByUid: ADMIN_UID,
        active: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  let currentMembers = [ADMIN_UID];
  for (const [code, role, uid] of invites) {
    const devDb = testEnv.authenticatedContext(uid).firestore();
    // 1. Check adminLock & invite lookup
    await assertSucceeds(devDb.collection("appConfig").doc("adminLock").get());
    await assertSucceeds(devDb.collection("workspaceInvites").doc(code).get());
    // 2. Ensure user profile works even with short fallback displayName
    await assertSucceeds(
      devDb.collection("users").doc(uid).set({
        userId: uid,
        displayName: "کاربر پرهام",
        email: "",
        createdAt: ts,
        updatedAt: ts,
      })
    );
    // 3. Pre-join workspace read is denied
    await assertFails(devDb.collection("workspaces").doc(WS_ID).get());

    // 4. Join workspace with invite
    currentMembers = [...currentMembers, uid];
    const roleField =
      role === "ADMIN"
        ? "adminUids"
        : role === "ACCOUNTANT"
          ? "accountantUids"
          : role === "INSPECTOR"
            ? "inspectorUids"
            : "instructorUids";
    const joinPayload = {
      lastInviteId: code,
      memberUids: currentMembers,
      [roleField]: role === "ADMIN" ? [ADMIN_UID, uid] : [uid],
      updatedAt: pastTs(500),
    };
    await assertSucceeds(devDb.collection("workspaces").doc(WS_ID).update(joinPayload));

    // 5. Post-join workspace get + non-existent staff/st_{uid} probe get + staff create with roles array
    await assertSucceeds(devDb.collection("workspaces").doc(WS_ID).get());
    await assertSucceeds(
      devDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${uid}`).get()
    );
    await assertSucceeds(
      devDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${uid}`).set({
        workspaceId: WS_ID,
        memberUids: currentMembers,
        createdByUid: uid,
        uid,
        name: "همکار جدید",
        email: "",
        role,
        roles: [role],
        commissionMode: "PERCENT_GROSS",
        commissionRate: 0,
        partnerSharePercent: 0,
        pettyCashBalance: 0,
        active: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );

    // 6. Sync activeWorkspaceId
    await assertSucceeds(
      devDb.collection("users").doc(uid).update({
        activeWorkspaceId: WS_ID,
        updatedAt: pastTs(300),
      })
    );

    // 7. Immediate MainAppViewModel list observers succeed without PERMISSION_DENIED
    for (const col of ["clients", "staff", "services", "equipment", "cases", "courses", "nonConformities", "pettyCash"]) {
      await assertSucceeds(
        devDb.collection("workspaces").doc(WS_ID).collection(col).where("memberUids", "array-contains", uid).get()
      );
    }
    await assertSucceeds(
      devDb.collection("publicExams").where("memberUids", "array-contains", uid).get()
    );
    if (role === "ADMIN" || role === "ACCOUNTANT") {
      for (const fcol of ["journalEntries", "cheques", "suppliers", "purchases"]) {
        await assertSucceeds(
          devDb.collection("workspaces").doc(WS_ID).collection(fcol).where("financeUids", "array-contains", uid).get()
        );
      }
    }
  }

  // 8. Admin revokes INSPECTOR access, then INSPECTOR rejoins using a fresh invite and reactivates st_{uid}
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const remainingMembers = currentMembers.filter((u) => u !== INSPECTOR_UID);
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).update({
      memberUids: remainingMembers,
      inspectorUids: [],
      updatedAt: pastTs(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${INSPECTOR_UID}`).update({
      memberUids: remainingMembers,
      active: false,
      updatedAt: pastTs(200),
    })
  );
  // Re-join workspace
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).update({
      lastInviteId: "PIP-INSP01",
      memberUids: currentMembers,
      inspectorUids: [INSPECTOR_UID],
      updatedAt: pastTs(100),
    })
  );
  // Self-escalation to ADMIN in staff doc must fail
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${INSPECTOR_UID}`).update({
      memberUids: currentMembers,
      role: "ADMIN",
      roles: ["ADMIN"],
      active: true,
      updatedAt: pastTs(50),
    })
  );
  // Valid self-reactivation with workspace-granted role succeeds
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("staff").doc(`st_${INSPECTOR_UID}`).update({
      memberUids: currentMembers,
      name: "همکار بازرس",
      email: "insp@example.com",
      role: "INSPECTOR",
      roles: ["INSPECTOR"],
      active: true,
      updatedAt: pastTs(50),
    })
  );
});

test("13. Pure Inspector vs Pure Instructor cross-domain isolation and equipment lastInspection guard", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("clients").doc("cli_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      name: "پالایشگاه آبادان",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("equipment").doc("eq_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      qrCode: "EQ-1001",
      name: "تجهیز بالابر",
      equipmentKind: "CLIENT_ASSET",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_iso").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1405-201",
      clientId: "cli_1",
      clientName: "پالایشگاه آبادان",
      serviceCode: "lifting",
      costCenter: "INSPECTION",
      stage: 2,
      dateShamsi: "1405/03/01",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_iso").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      courseCode: "TRN-1405-201",
      title: "جرثقیل ایمن",
      attendees: [{ attendeeId: "att_1", name: "سارا کرمی", attendanceBySession: {}, theoryScore: 0, practicalScore: 0, feePaid: false }],
      status: "ONGOING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Inspector CAN update lastInspectionDate/lastInspectionResult on equipment, CANNOT rename equipment or create equipment/clients/cases/courses
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("equipment").doc("eq_1").update({
      lastInspectionDate: "1405/03/05",
      lastInspectionResult: "تأیید و منطبق با استاندارد",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("equipment").doc("eq_1").update({
      name: "تغییر نام غیرمجاز",
      updatedAt: pastTs(450),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("clients").doc("cli_new").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      name: "کارفرمای جدید",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_new").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      caseNo: "P-1405-999",
      clientId: "cli_1",
      clientName: "پالایشگاه آبادان",
      serviceCode: "lifting",
      costCenter: "INSPECTION",
      stage: 0,
      dateShamsi: "1405/03/01",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_iso").update({
      attendees: [{ attendeeId: "att_1", name: "سارا کرمی", attendanceBySession: { s1: true }, theoryScore: 95, practicalScore: 95, feePaid: false }],
      updatedAt: pastTs(400),
    })
  );

  // Instructor CANNOT create courses or touch cases, photos, NCs, equipment, clients, or certNextSeq
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_new").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSTRUCTOR_UID,
      courseCode: "TRN-1405-999",
      title: "دوره غیرمجاز",
      attendees: [],
      status: "PLANNED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_iso").update({
      stage: 3,
      inspectorNote: "یادداشت مدرس",
      updatedAt: pastTs(350),
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_iso").collection("photos").doc("ph_x").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSTRUCTOR_UID,
      caseId: "case_iso",
      itemKey: "e1",
      capturedAtShamsi: "1405/03/05 12:00",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("equipment").doc("eq_1").update({
      lastInspectionDate: "1405/03/05",
      lastInspectionResult: "تأیید",
      updatedAt: pastTs(300),
    })
  );
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).update({
      certNextSeq: 1002,
      updatedAt: pastTs(250),
    })
  );
});

test("14. Dual-role Inspector + Instructor composes both permissions without granting Finance/Admin rights", async () => {
  const DUAL_UID = "dual_insp_inst_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTs(20000);
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID, DUAL_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [],
      inspectorUids: [DUAL_UID],
      instructorUids: [DUAL_UID],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const dualDb = testEnv.authenticatedContext(DUAL_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, DUAL_UID];

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_dual").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1405-301",
      clientId: "cli_1",
      clientName: "پتروشیمی رازی",
      serviceCode: "earthing",
      costCenter: "INSPECTION",
      stage: 2,
      dateShamsi: "1405/04/01",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_dual").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      courseCode: "TRN-1405-301",
      title: "ایمنی برق",
      attendees: [{ attendeeId: "att_1", name: "رضا نوری", attendanceBySession: {}, theoryScore: 0, practicalScore: 0, feePaid: false }],
      status: "ONGOING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allowed: Field inspection & photo + attendance & attendee grades
  await assertSucceeds(
    dualDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_dual").update({
      stage: 3,
      inspectorNote: "بازرسی انجام شد",
      inspectorSignature: "sig_dual",
      updatedAt: pastTs(500),
    })
  );
  await assertSucceeds(
    dualDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_dual").collection("photos").doc("ph_dual").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: DUAL_UID,
      caseId: "case_dual",
      itemKey: "e1",
      capturedAtShamsi: "1405/04/02 09:00",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    dualDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_dual").update({
      attendees: [{ attendeeId: "att_1", name: "رضا نوری", attendanceBySession: { s1: true }, theoryScore: 92, practicalScore: 88, feePaid: false }],
      updatedAt: pastTs(450),
    })
  );

  // Denied: Still blocked from Admin/Finance privileges
  await assertFails(
    dualDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_dual").update({
      stage: 4,
      trackingCode: "PIP-1405-1001",
      updatedAt: pastTs(400),
    })
  );
  await assertFails(
    dualDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_dual").update({
      status: "COMPLETED",
      instructorFee: 5000000,
      updatedAt: pastTs(350),
    })
  );
  await assertFails(
    dualDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_dual").get()
  );
});

test("15. Contracting & Admin/HR RBAC enforces 6-role boundaries and payroll isolation", async () => {
  const PM_UID = "pm_uid_005";
  const AO_UID = "ao_uid_006";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTs(20000);
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID, ACCOUNTANT_UID, PM_UID, AO_UID, INSPECTOR_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [ACCOUNTANT_UID],
      projectManagerUids: [PM_UID],
      adminOfficerUids: [AO_UID],
      inspectorUids: [INSPECTOR_UID],
      instructorUids: [],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const aoDb = testEnv.authenticatedContext(AO_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, PM_UID, AO_UID, INSPECTOR_UID];
  const financeUids = [ADMIN_UID, ACCOUNTANT_UID];

  // PM can create a ContractProject and DRAFT ProgressStatement & DailySiteLog
  await assertSucceeds(
    pmDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: PM_UID,
      contractCode: "CNT-1405-101",
      title: "پیمان بهسازی سیستم ارتینگ",
      contractType: "UNIT_PRICE_BOQ",
      status: "ACTIVE",
      initialAmount: 500000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    pmDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_1")
      .collection("statements").doc("ps_1").set({
        workspaceId: WS_ID,
        memberUids,
        createdByUid: PM_UID,
        contractId: "cnt_1",
        statementNo: 1,
        status: "DRAFT",
        grossAmount: 100000000,
        netPayable: 85000000,
        paidAmount: 0,
        performanceRetentionReleased: false,
        insuranceRetentionReleased: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );
  // PM CANNOT approve a ProgressStatement financially
  await assertFails(
    pmDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_1")
      .collection("statements").doc("ps_1").update({
        status: "APPROVED",
        journalPosted: true,
        updatedAt: pastTs(500),
      })
  );
  // Admin/Finance CAN approve the ProgressStatement
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_1")
      .collection("statements").doc("ps_1").update({
        status: "APPROVED",
        journalPosted: true,
        updatedAt: pastTs(450),
      })
  );
  // Inspector CANNOT create contracts, AdminOfficer CAN create office letters & OFFICE_ASSET equipment
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_insp").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      contractCode: "CNT-1405-999",
      title: "پیمان غیرمجاز",
      contractType: "LUMP_SUM",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aoDb.collection("workspaces").doc(WS_ID).collection("officeLetters").doc("ltr_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: AO_UID,
      letterType: "OUTGOING",
      letterNo: "1405/ص/101",
      subject: "ارسال مدارک مناقصه",
      priority: "NORMAL",
      status: "SENT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aoDb.collection("workspaces").doc(WS_ID).collection("equipment").doc("eq_office").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: AO_UID,
      qrCode: "ASSET-OFF-101",
      name: "لپ‌تاپ دبیرخانه",
      equipmentKind: "OFFICE_ASSET",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Leave request: Inspector can submit PENDING for self; only Admin can APPROVE
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("leaveRequests").doc("lv_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      staffUid: INSPECTOR_UID,
      staffName: "بازرس نمونه",
      requestType: "ANNUAL_LEAVE",
      startDateShamsi: "1405/03/10",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aoDb.collection("workspaces").doc(WS_ID).collection("leaveRequests").doc("lv_1").update({
      status: "APPROVED",
      updatedAt: pastTs(350),
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("leaveRequests").doc("lv_1").update({
      status: "APPROVED",
      reviewedByUid: ADMIN_UID,
      updatedAt: pastTs(300),
    })
  );

  // PayrollRuns are strictly isolated to Finance (Admin + Accountant)
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("payrollRuns").doc("pay_1405_03").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ADMIN_UID,
      yearShamsi: 1405,
      monthShamsi: 3,
      defaultCostCenter: "GENERAL",
      status: "DRAFT",
      slips: [{ staffId: "st_1", staffName: "همکار ۱", netPayable: 150000000 }],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aoDb.collection("workspaces").doc(WS_ID).collection("payrollRuns").doc("pay_1405_03").get()
  );
  await assertFails(
    pmDb.collection("workspaces").doc(WS_ID).collection("payrollRuns").doc("pay_1405_03").get()
  );
});

test("16. Dual-mode Contracting (Setad, ServiceDomain & Case/Course contract linking RBAC)", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTs(20000);
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [ACCOUNTANT_UID],
      inspectorUids: [INSPECTOR_UID],
      instructorUids: [INSTRUCTOR_UID],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_setad").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      contractCode: "CNT-1405-777",
      title: "پیمان آموزشی سامانه ستاد",
      contractType: "MAN_HOUR_HSE",
      serviceDomain: "TRAINING",
      costCenter: "TRAINING",
      setadTenderNo: "SETAD-1405-8811",
      status: "ACTIVE",
      initialAmount: 300000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Finance/Admin can create & link an InspectionCase to a contract
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_cnt_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1405-777",
      clientId: "cli_1",
      clientName: "شرکت نفت",
      serviceCode: "FIRE_INSPECTION",
      serviceName: "بازرسی سیستم اعلام حریق",
      costCenter: "INSPECTION",
      stage: 2,
      dateShamsi: "1405/03/15",
      contractId: "cnt_setad",
      contractCode: "CNT-1405-777",
      contractTitle: "پیمان آموزشی سامانه ستاد",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Inspector CANNOT alter contractId on an InspectionCase
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_cnt_1").update({
      contractId: "other_contract",
      updatedAt: pastTs(500),
    })
  );

  // Finance/Admin can create & link a TrainingCourse to a contract
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_cnt_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      courseCode: "TRN-1405-777",
      title: "دوره کار در ارتفاع پیمانی",
      status: "ONGOING",
      contractId: "cnt_setad",
      contractCode: "CNT-1405-777",
      contractTitle: "پیمان آموزشی سامانه ستاد",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Instructor CANNOT alter contractId on a TrainingCourse
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("courses").doc("crs_cnt_1").update({
      contractId: "",
      updatedAt: pastTs(450),
    })
  );
});

test("17. Public Website Showcase (/publicSites/{siteId} public get, blocked list, admin-only writes)", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTs(20000);
    await db.collection("workspaces").doc(WS_ID).set({
      name: "پرهام ایمن پرداز جنوب",
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID],
      adminUids: [ADMIN_UID],
      accountantUids: [ACCOUNTANT_UID],
      inspectorUids: [INSPECTOR_UID],
      instructorUids: [INSTRUCTOR_UID],
      vatPercent: 10,
      defaultCommPercent: 25,
      certPrefix: "PIP",
      certNextSeq: 1001,
      certIncludeYear: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const accDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const ts = pastTs(10000);

  const validDoc = {
    siteId: "main",
    workspaceId: WS_ID,
    createdByUid: ADMIN_UID,
    companyName: "شرکت پرهام ایمن پرداز جنوب",
    tagline: "مرجع تخصصی بازرسی فنی، ایمنی صنعتی و آموزش HSE",
    aboutText: "ارائه‌دهنده خدمات استاندارد مهندسی ایمنی و بازرسی تجهیزات صنعتی",
    seoKeywords: "بازرسی فنی، ایمنی صنعتی، ارتینگ، جرثقیل، آموزش HSE",
    publicPhone: "061-33334444",
    publicEmail: "info@pipj.ir",
    publicWhatsapp: "989161112233",
    publicAddress: "اهواز، منطقه صنعتی",
    workingHours: "شنبه تا چهارشنبه ۸ تا ۱۷",
    statsProjectsCount: "۱۸۰+",
    statsCertsCount: "۴۵۰۰+",
    statsYearsCount: "۱۰+",
    projects: [
      { id: "p1", title: "پایش ایمنی برق و ارتینگ واحد صنعتی", domain: "بازرسی فنی", sector: "نفت و گاز", year: "۱۴۰۴", scopeSummary: "بازرسی ارتینگ و ترموگرافی تابلوهای برق" }
    ],
    gallery: [
      { id: "g1", title: "تست ارتینگ سایت صنعتی", category: "بازرسی فنی", imageBase64: "AAAA" }
    ],
    clientLogos: [
      { id: "l1", name: "شرکت صنایع فولاد جنوب", imageBase64: "BBBB" }
    ],
    createdAt: ts,
    updatedAt: ts,
  };

  // Non-admin staff CANNOT create /publicSites/main
  await assertFails(inspDb.collection("publicSites").doc("main").set({ ...validDoc, createdByUid: INSPECTOR_UID }));
  await assertFails(accDb.collection("publicSites").doc("main").set({ ...validDoc, createdByUid: ACCOUNTANT_UID }));
  await assertFails(unauthDb.collection("publicSites").doc("main").set(validDoc));

  // Admin CAN create /publicSites/main
  await assertSucceeds(adminDb.collection("publicSites").doc("main").set(validDoc));

  // Unauthenticated public visitor CAN get /publicSites/main without login
  await assertSucceeds(unauthDb.collection("publicSites").doc("main").get());

  // Unauthenticated and non-admin listing MUST remain blocked
  await assertFails(unauthDb.collection("publicSites").get());
  await assertFails(instDb.collection("publicSites").get());

  // Unauthenticated or non-admin update/delete MUST fail
  await assertFails(
    unauthDb.collection("publicSites").doc("main").update({ companyName: "هک شده", updatedAt: pastTs(500) })
  );
  await assertFails(
    instDb.collection("publicSites").doc("main").update({ companyName: "تغییر غیرمجاز", updatedAt: pastTs(500) })
  );
  await assertFails(instDb.collection("publicSites").doc("main").delete());

  // Admin CANNOT mutate immutable workspaceId/createdAt on update
  await assertFails(
    adminDb.collection("publicSites").doc("main").update({ createdAt: pastTs(400), updatedAt: pastTs(300) })
  );

  // Admin CAN update showcase & full extended CMS/contact fields (remaining well within rules limits)
  await assertSucceeds(
    adminDb.collection("publicSites").doc("main").update({
      tagline: "مرجع تخصصی HSE و بازرسی فنی جنوب",
      brandSubtitle: "شماره ثبت ۳۰۰۶ • مرجع بازرسی فنی",
      erpLoginLabel: "ورود پرسنل و مدیران (ERP)",
      seoTitle: "پرهام ایمن پرداز جنوب | بازرسی فنی و HSE",
      seoDescription: "مرجع تخصصی بازرسی فنی و آموزش HSE در صنایع ایران",
      heroKicker: "بازرسی فنی و مهندسی HSE",
      heroTitle: "مرجع مهندسی بازرسی فنی و ایمنی صنایع کشور",
      heroPrimaryCta: "درخواست مشاوره",
      heroSecondaryCta: "مشاهده خدمات",
      heroBannerCaption: "بازرسی تجهیزات با دستگاه‌های کالیبره",
      heroBannerBadge: "ISIRI • NFPA • IEC",
      verifyTitle: "استعلام آنی گواهینامه",
      verifyBadge: "بدون نیاز به ورود",
      verifyDesc: "شماره سریال یا بارکد QR را وارد کنید.",
      examBoxTitle: "ورود به آزمون آنلاین HSE",
      examBoxBadge: "کد آزمون",
      examBoxDesc: "کد دریافتی از مدرس را وارد نمایید.",
      aboutKicker: "معرفی شرکت",
      aboutTitle: "درباره ما و استانداردها",
      standardsText: "IEC 60364\nNFPA 72",
      aboutPillars: [
        { title: "دقت فنی", desc: "اندازه‌گیری کالیبره" }
      ],
      servicesKicker: "خدمات تخصصی",
      servicesTitle: "خدمات بازرسی فنی و آموزشی",
      servicesDesc: "پوشش کامل ۹ سرفصل اصلی بازرسی",
      services: [
        {
          id: "s1",
          icon: "⚡",
          badge: "بازرسی فنی",
          category: "INSPECTION",
          title: "تست ارتینگ و صاعقه‌گیر",
          bullets: ["تست مقاومت ارت", "سنجش هم‌بندی"],
          standards: "IEC 60364",
          inquiryLabel: "تست ارتینگ و صاعقه‌گیر"
        }
      ],
      projectsKicker: "سوابق اجرایی",
      projectsTitle: "گزیده پروژه‌های عمومی",
      projectsDesc: "بدون افشای اطلاعات محرمانه",
      galleryKicker: "مستندات",
      galleryTitle: "گزارش تصویری فعالیت‌ها",
      galleryDesc: "تصاویر میدانی بازرسی‌ها",
      clientsTitle: "کارفرمایان همکار",
      clientsDesc: "صنایع نفت، گاز و پتروشیمی",
      faqKicker: "فرآیند و سوالات",
      faqTitle: "مراحل اجرا و پاسخ به سوالات",
      processSteps: [
        { step: "۱", title: "مشاوره", desc: "بررسی نیاز سایت" }
      ],
      faqs: [
        { id: "f1", question: "استعلام چگونه است؟", answer: "از صفحه اول بدون ورود." }
      ],
      contactKicker: "اطلاعات تماس رسمی",
      contactTitle: "ارتباط با واحد مهندسی و بازرگانی",
      contactSubtitle: "با ما در تماس باشید",
      inquiryTitle: "ارسال مستقیم درخواست استعلام",
      inquirySubtitle: "اتصال مستقیم به واتساپ و ایمیل شرکت",
      publicPhone: "061-33335555",
      publicMobile: "09161112233",
      publicWhatsapp: "989161112233",
      publicEmail: "info@pipj.ir",
      publicWebsite: "https://pipj.ir",
      publicPostalCode: "6134699999",
      publicRegInfo: "شماره ثبت ۳۰۰۶",
      publicTelegram: "@parham_hse",
      publicInstagram: "parham.hse",
      statsProjectsCount: "۲۰۰+",
      statsProjectsLabel: "پروژه اجراشده",
      statsCertsCount: "۵۰۰۰+",
      statsCertsLabel: "گواهینامه معتبر QR",
      statsYearsCount: "۱۲+",
      statsYearsLabel: "سال سابقه مهندسی",
      footerNote: "شفافیت و امنیت داده",
      visibility: { showErpLogin: true, showVerifyBox: true, showServices: true, showProjects: true, showFaq: true },
      projects: [
        { id: "p1", title: "پایش ایمنی برق و ارتینگ واحد صنعتی", domain: "بازرسی فنی", sector: "نفت و گاز", year: "۱۴۰۴", scopeSummary: "بازرسی ارتینگ و ترموگرافی تابلوهای برق" },
        { id: "p2", title: "آموزش ایمنی کار در ارتفاع", domain: "آموزش HSE", sector: "پتروشیمی", year: "۱۴۰۵", scopeSummary: "برگزاری دوره عملی و آزمون QR" }
      ],
      updatedAt: pastTs(200),
    })
  );
});

test("Workspace reportSidebarLogos update allowed for Admin and CASE_FINANCE, rejects >16 logos or outsiders", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).update({
      reportSidebarLogos: ["logo_a", "logo_b"],
      updatedAt: pastTs(100),
    })
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).update({
      reportSidebarLogos: ["logo_1", "logo_2", "logo_3"],
      updatedAt: pastTs(50),
    })
  );

  // Too many logos (>16) fails
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).update({
      reportSidebarLogos: Array.from({ length: 17 }, (_, i) => `logo_${i}`),
      updatedAt: pastTs(20),
    })
  );

  // Unprivileged inspector or outsider cannot update reportSidebarLogos
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).update({
      reportSidebarLogos: ["hijack"],
      updatedAt: pastTs(20),
    })
  );
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).update({
      reportSidebarLogos: ["hijack"],
      updatedAt: pastTs(20),
    })
  );
});

test("18. Tax compliance, Moadian, SSO, BankAccounts, StaffLoans, and FixedAssets strict isolation", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];
  const financeUids = [ADMIN_UID, ACCOUNTANT_UID];

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).update({
      fiscalConfigJson: JSON.stringify({ fiscalYear: 1405, vatPercent: 10, ssoMinDailyWageRial: 3463656 }),
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).update({
      fiscalConfigJson: "{\"fiscalYear\":1405}",
      updatedAt: pastTs(500),
    })
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("bankAccounts").doc("bnk_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      accountCode: "1101",
      bankName: "بانک ملت شعبه مرکزی",
      branchName: "مرکزی اهواز",
      branchCode: "3120",
      accountNumber: "1234567890",
      sheba: "IR120120000000001234567890",
      cardNumber: "6104337700001111",
      openingBalance: 150000000,
      posTerminal: false,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("bankAccounts")
      .where("financeUids", "array-contains", ACCOUNTANT_UID).get()
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("bankAccounts").doc("bnk_1").get()
  );
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("bankAccounts").doc("bnk_1").delete()
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("bankAccounts").doc("bnk_1").delete()
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("staffLoans").doc("lon_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      staffId: "st_insp_1",
      staffName: "مهندس رضایی",
      grantDateShamsi: "1405/01/15",
      principalAmount: 120000000,
      remainingAmount: 120000000,
      installmentCount: 12,
      paidInstallments: 0,
      monthlyInstallment: 10000000,
      startPeriodLabel: "1405/02",
      bankAccountId: "bnk_1",
      status: "ACTIVE",
      note: "وام ضروری",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("staffLoans").doc("lon_1").update({
      remainingAmount: 110000000,
      paidInstallments: 1,
      updatedAt: pastTs(300),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("staffLoans").doc("lon_1").get()
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("fixedAssets").doc("ast_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      assetTag: "AST-1405-01",
      name: "دستگاه تستر ارت کالیبره فلوک",
      categoryCode: "1700",
      purchaseDateShamsi: "1405/01/10",
      purchaseCost: 450000000,
      salvageValue: 50000000,
      usefulLifeYears: 5,
      depreciationMethod: "STRAIGHT_LINE",
      annualRatePercent: 20,
      accumulatedDepreciation: 0,
      lastDepreciationYear: 0,
      costCenter: "INSPECTION",
      disposed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("fixedAssets").doc("ast_1").update({
      accumulatedDepreciation: 80000000,
      lastDepreciationYear: 1405,
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).collection("fixedAssets").doc("ast_1").get()
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("suppliers").doc("sup_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      name: "فروشگاه تجهیزات ایمنی جنوب",
      phone: "06133334444",
      personType: "LEGAL",
      nid: "10860123456",
      eco: "411122223333",
      reg: "4500",
      post: "6134611111",
      addr: "اهواز",
      vatSubject: true,
      subcontractor: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("purchases").doc("pur_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      dateShamsi: "1405/01/20",
      supplierId: "sup_1",
      supplierName: "فروشگاه تجهیزات ایمنی جنوب",
      invoiceNo: "INV-9001",
      accountCode: "5100",
      costCenter: "INSPECTION",
      amount: 100000000,
      vatAmount: 10000000,
      paidAmount: 0,
      officialInvoice: true,
      vatCreditEligible: true,
      moadianTaxId: "A123456789012345678901",
      withholdingTaxAmount: 3000000,
      bankAccountId: "bnk_1",
      description: "خرید کپسول و تجهیزات تست",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      name: "حسین رضایی",
      role: "INSPECTOR",
      commissionMode: "PERCENT_GROSS",
      commissionRate: 25,
      active: true,
      fatherName: "محمد",
      birthCertNo: "1234",
      birthDateShamsi: "1370/02/15",
      issuanceCity: "اهواز",
      gender: "MALE",
      nationality: "IR",
      married: true,
      childrenCount: 2,
      ssoJobCode: "214910",
      ssoJobTitle: "بازرس فنی ایمنی",
      dailyWageMode: false,
      maritalAllowance: 5000000,
      sanavatMonthlyReserve: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("staff").doc("st_1").update({
      ssoJobCode: "214911",
      maritalAllowance: 6000000,
      updatedAt: pastTs(100),
    })
  );

  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("contracts").doc("cnt_sso_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      contractCode: "P-1405-99",
      title: "پیمان بازرسی ایمنی مجتمع",
      contractType: "LUMP_SUM",
      serviceDomain: "INSPECTION",
      costCenter: "INSPECTION",
      status: "ACTIVE",
      ssoWorkshopCode: "0123456789",
      ssoContractRowCode: "001",
      ssoCoefficient: 16.67,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Floating Sub-Ledger (tafziliParties) + JournalEntry per-line tafzili metadata
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("tafziliParties").doc("taf_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      partyType: "PARTNER",
      code: "P-101",
      name: "مهندس تقی‌زاده",
      personType: "NATURAL",
      nid: "1750011223",
      phone: "09161112233",
      note: "شریک اجرایی",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("tafziliParties").doc("taf_1").update({
      phone: "09169998877",
      updatedAt: pastTs(50),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("tafziliParties").doc("taf_1").get()
  );
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).collection("tafziliParties").doc("taf_2").set({
      workspaceId: WS_ID,
      financeUids: [OUTSIDER_UID],
      createdByUid: OUTSIDER_UID,
      partyType: "OTHER",
      name: "هکر",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    acctDb.collection("workspaces").doc(WS_ID).collection("journalEntries").doc("je_taf_1").set({
      workspaceId: WS_ID,
      financeUids,
      createdByUid: ACCOUNTANT_UID,
      entryNo: 99,
      dateShamsi: "1405/01/05",
      memo: "سند آزمایشی تفصیلی شناور",
      costCenter: "GENERAL",
      lines: [
        {
          accountCode: "1200",
          debit: 50000000,
          credit: 0,
          description: "بدهکار مهندس احمدی",
          tafziliId: "cli_1",
          tafziliType: "CLIENT",
          tafziliName: "مهندس احمدی",
        },
        {
          accountCode: "2200",
          debit: 0,
          credit: 50000000,
          description: "بستانکار مهندس تقی‌زاده",
          tafziliId: "taf_1",
          tafziliType: "PARTNER",
          tafziliName: "مهندس تقی‌زاده",
        },
      ],
      voided: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("15. Inspection report Project Plan & Company Inspection License fields enforce RBAC and caps", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const ts = pastTs(10000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  // Admin uploads company inspection license and toggles auto-append
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).update({
      inspectionLicenseImageBase64: "/9j/licenseStubBase64",
      includeLicenseInInspectionReport: true,
      updatedAt: pastTs(500),
    })
  );

  // Oversized license (> 250,000 chars) fails
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).update({
      inspectionLicenseImageBase64: "x".repeat(250001),
      updatedAt: pastTs(450),
    })
  );

  // Non-admin (accountant / inspector) cannot update workspace license
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).update({
      inspectionLicenseImageBase64: "/9j/hack",
      updatedAt: pastTs(400),
    })
  );

  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_plan_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1405-099",
      clientId: "cli_1",
      clientName: "پالایشگاه آبادان",
      serviceCode: "earthing",
      serviceName: "ارتینگ",
      costCenter: "INSPECTION",
      stage: 2,
      dateShamsi: "1405/02/01",
      netAmount: 10000000,
      vatAmount: 1000000,
      paidAmount: 0,
      expertId: "staff_insp_1",
      expertUid: INSPECTOR_UID,
      expertName: "مهندس رضایی",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Inspector attaches project plan & configures appendix toggles
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_plan_1").update({
      projectPlanImageBase64: "/9j/projectPlanStubBase64",
      projectPlanTitle: "نقشه جانمایی چاه‌های ارت",
      includeProjectPlanInReport: true,
      includeCompanyLicenseInReport: true,
      updatedAt: pastTs(300),
    })
  );

  // Oversized project plan (> 250,000 chars) or non-boolean toggle fails
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_plan_1").update({
      projectPlanImageBase64: "y".repeat(250001),
      updatedAt: pastTs(250),
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_plan_1").update({
      includeProjectPlanInReport: "yes",
      updatedAt: pastTs(250),
    })
  );
});

test("16. Multiple inspectionLicenses & case projectPlans subcollections enforce RBAC, 250KB caps, and case create allowlist", async () => {
  await seedWorkspaceWithTeam();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const inspDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const instDb = testEnv.authenticatedContext(INSTRUCTOR_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTs(9000);
  const memberUids = [ADMIN_UID, ACCOUNTANT_UID, INSPECTOR_UID, INSTRUCTOR_UID];

  // Admin creates, updates, and deletes multiple company licenses under inspectionLicenses
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      title: "پروانه تأیید صلاحیت اداره کار",
      licenseNo: "3006-1",
      imageBase64: "/9j/lic1",
      sortOrder: 1,
      includeInReport: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_2").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      title: "گواهینامه ISO/IEC 17020",
      licenseNo: "17020-2",
      imageBase64: "/9j/lic2",
      sortOrder: 2,
      includeInReport: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Team member can read; outsider cannot
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_1").get()
  );
  await assertFails(
    outsiderDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_1").get()
  );
  // Non-admin cannot create/update/delete inspectionLicenses
  await assertFails(
    acctDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_3").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ACCOUNTANT_UID,
      title: "مجوز غیرمجاز",
      imageBase64: "/9j/bad",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_1").update({
      title: "هک",
      updatedAt: pastTs(400),
    })
  );
  // Oversized (>250KB) fails
  await assertFails(
    adminDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_big").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      title: "بزرگ",
      imageBase64: "a".repeat(250001),
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_2").update({
      includeInReport: true,
      updatedAt: pastTs(350),
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("inspectionLicenses").doc("lic_2").delete()
  );

  // Creating a case WITH plan & license fields included succeeds
  await assertSucceeds(
    adminDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: ADMIN_UID,
      caseNo: "P-1405-555",
      clientId: "cli_1",
      clientName: "پالایشگاه فجر",
      serviceCode: "earthing",
      serviceName: "ارتینگ",
      costCenter: "INSPECTION",
      stage: 1,
      dateShamsi: "1405/03/01",
      netAmount: 15000000,
      vatAmount: 1500000,
      paidAmount: 0,
      projectPlanTitle: "نقشه کلی",
      includeProjectPlanInReport: true,
      includeCompanyLicenseInReport: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Inspector creates, updates, toggles, and deletes multiple projectPlans under the case
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").collection("projectPlans").doc("pln_1").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      caseId: "case_multi_1",
      title: "نقشه زون A",
      imageBase64: "/9j/plan1",
      sortOrder: 1,
      includeInReport: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").collection("projectPlans").doc("pln_1").update({
      title: "نقشه زون A ویرایش‌شده",
      includeInReport: false,
      updatedAt: pastTs(300),
    })
  );
  // Instructor lacks CASE_FIELD / CASE_FINANCE / ADMIN permission -> cannot write projectPlans
  await assertFails(
    instDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").collection("projectPlans").doc("pln_bad").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSTRUCTOR_UID,
      caseId: "case_multi_1",
      title: "غیرمجاز",
      imageBase64: "/9j/x",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Oversized plan (>250KB) fails
  await assertFails(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").collection("projectPlans").doc("pln_big").set({
      workspaceId: WS_ID,
      memberUids,
      createdByUid: INSPECTOR_UID,
      caseId: "case_multi_1",
      title: "نقشه حجیم",
      imageBase64: "b".repeat(250001),
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    inspDb.collection("workspaces").doc(WS_ID).collection("cases").doc("case_multi_1").collection("projectPlans").doc("pln_1").delete()
  );
});









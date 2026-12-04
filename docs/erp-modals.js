import {
  CASE_STAGES,
  CHART_OF_ACCOUNTS,
  COST_CENTERS,
  USER_ROLES,
  computeContractPnl,
  computePayrollSlip,
  computeProgressStatementNumbers,
  effectiveContractTotal,
  escHtml,
  evaluateTestValue,
  formatPlainNumber,
  formatRial,
  isJournalBalanced,
  nextCaseNo,
  nextContractCode,
  nextCourseCode,
  nextLetterNumber,
  nextMinuteNumber,
  parseNum,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";
import { createSignaturePad, processWatermarkedImageFile, renderStaticSignatureSvg } from "./erp-views.js";

// Helper to create modal controls cleanly
export function openModal(title, bodyHtml, footerHtml = "") {
  const backdrop = document.getElementById("modalBackdrop");
  document.getElementById("modalTitle").textContent = title;
  document.getElementById("modalBody").innerHTML = bodyHtml;
  document.getElementById("modalFooter").innerHTML = footerHtml;
  backdrop.classList.add("open");
}

export function closeModal() {
  document.getElementById("modalBackdrop").classList.remove("open");
  document.getElementById("modalBody").innerHTML = "";
  document.getElementById("modalFooter").innerHTML = "";
}

// ==================== CASE CREATE & DETAIL MODALS ====================

export function showCreateCaseModal(state, actions, preselectedContractId = "") {
  const { clients, services, contracts, cases, staff, workspace } = state;
  const activeClients = clients || [];
  const inspServices = (services || []).filter((s) => s.category === "INSPECTION" || !s.category);
  const activeContracts = (contracts || []).filter((c) => ["ACTIVE", "DRAFT"].includes(c.status));
  const nextNo = nextCaseNo(cases);

  openModal(
    "تشکیل پرونده بازرسی / ارزیابی ایمنی جدید",
    `
      <div class="grid-2">
        <div class="field">
          <label>شماره پرونده</label>
          <input class="input input-ltr" id="mcCaseNo" value="${escHtml(nextNo)}" />
        </div>
        <div class="field">
          <label>تاریخ تشکیل (شمسی)</label>
          <input class="input input-ltr" id="mcDate" value="${escHtml(todayShamsi())}" />
        </div>
      </div>
      <div class="grid-2">
        <div class="field">
          <label>کارفرما *</label>
          <select class="select" id="mcClient">
            <option value="">-- انتخاب کارفرما --</option>
            ${activeClients.map((cl) => `<option value="${escHtml(cl.id)}">${escHtml(cl.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>نوع خدمت و چک‌لیست استاندارد *</label>
          <select class="select" id="mcService">
            ${inspServices.map((s) => `<option value="${escHtml(s.code)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-2">
        <div class="field">
          <label>حالت اجرا (عادی / پیمانی)</label>
          <select class="select" id="mcContract">
            <option value="">عادی (مستقل / فاکتوری)</option>
            ${activeContracts.map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === preselectedContractId ? "selected" : ""}>پیمان ${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>کارشناس / بازرس مسئول</label>
          <select class="select" id="mcExpert">
            <option value="">-- بعداً تعیین شود --</option>
            ${staff.filter((s) => s.active).map((st) => `<option value="${escHtml(st.id)}">${escHtml(st.name)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-2">
        <div class="field">
          <label>مبلغ پایه خدمت (ریال)</label>
          <input class="input input-ltr" id="mcAmount" value="0" />
        </div>
        <div class="field">
          <label>آدرس محل اجرای بازرسی</label>
          <input class="input" id="mcAddress" placeholder="نشانی سایت یا کارگاه..." />
        </div>
      </div>
      <div class="field">
        <label>توضیحات</label>
        <textarea class="textarea" id="mcDesc" placeholder="شرح اجمالی پرونده..."></textarea>
      </div>
    `,
    `
      <button class="btn btn-outline" id="mcCancel">انصراف</button>
      <button class="btn btn-primary" id="mcSave">ثبت پرونده</button>
    `
  );

  const svcSelect = document.getElementById("mcService");
  const amtInput = document.getElementById("mcAmount");
  const syncDefaultPrice = () => {
    const svc = inspServices.find((s) => s.code === svcSelect.value);
    if (svc && Array.isArray(svc.subItems)) {
      const def = svc.subItems.reduce((s, it) => s + (Number(it.price) || 0), 0);
      amtInput.value = String(def);
    }
  };
  svcSelect.onchange = syncDefaultPrice;
  syncDefaultPrice();

  document.getElementById("mcCancel").onclick = closeModal;
  document.getElementById("mcSave").onclick = async () => {
    const clientId = document.getElementById("mcClient").value;
    if (!clientId) return actions.toast("لطفاً کارفرما را انتخاب کنید.");
    const svcCode = svcSelect.value;
    const svc = inspServices.find((s) => s.code === svcCode) || { code: svcCode, name: svcCode, subItems: [], tests: [] };
    const ctId = document.getElementById("mcContract").value;
    const ct = activeContracts.find((x) => x.id === ctId);
    const expId = document.getElementById("mcExpert").value;
    const exp = staff.find((s) => s.id === expId);
    const netAmount = Math.max(0, parseNum(amtInput.value, 0));
    const vatPct = ct ? 0 : Number(workspace.vatPercent || 10);
    const vatAmount = Math.round((netAmount * vatPct) / 100);
    const lineItems = (svc.subItems && svc.subItems.length)
      ? [{ title: svc.name, qty: 1, unitPrice: netAmount, total: netAmount }]
      : [{ title: svc.name || "خدمات بازرسی", qty: 1, unitPrice: netAmount, total: netAmount }];

    await actions.createCase({
      caseNo: document.getElementById("mcCaseNo").value.trim(),
      dateShamsi: document.getElementById("mcDate").value.trim(),
      clientId,
      clientName: activeClients.find((c) => c.id === clientId)?.name || "",
      serviceCode: svc.code,
      serviceName: svc.name || svc.code,
      costCenter: ct ? (ct.costCenter || "CONTRACTING") : "INSPECTION",
      stage: 0,
      lineItems,
      subTotal: netAmount,
      discount: 0,
      netAmount,
      vatAmount,
      paidAmount: 0,
      payments: [],
      expertId: exp ? exp.id : "",
      expertUid: exp ? exp.uid : "",
      expertName: exp ? exp.name : "",
      projectAddress: document.getElementById("mcAddress").value.trim(),
      description: document.getElementById("mcDesc").value.trim(),
      testResults: (svc.tests || []).map((t) => ({
        key: t.key || t.label,
        label: t.label,
        unit: t.unit || "",
        minLimit: t.minLimit || "",
        maxLimit: t.maxLimit || "",
        value: "",
        status: "",
        note: "",
        equipTypeFilter: t.equipTypeFilter || ""
      })),
      contractId: ct ? ct.id : "",
      contractCode: ct ? ct.contractCode : "",
      contractTitle: ct ? ct.title : ""
    });
    closeModal();
  };
}

export async function showCaseDetailModal(caseItem, state, actions) {
  const { services, equipment, staff, contracts, perm, workspace } = state;
  const template = (services || []).find((s) => s.code === caseItem.serviceCode) || null;
  let photos = await actions.loadCasePhotos(caseItem.id);
  let activeTab = perm.canEditCaseFinance ? (Number(caseItem.stage) <= 1 ? "FINANCE" : "FIELD") : "FIELD";
  let inspPad = null;
  let clientPad = null;

  const renderModal = () => {
    const st = CASE_STAGES.find((s) => s.step === Number(caseItem.stage)) || CASE_STAGES[0];
    const total = (Number(caseItem.netAmount) || 0) + (Number(caseItem.vatAmount) || 0);
    const balance = Math.max(0, total - (Number(caseItem.paidAmount) || 0));
    const tests = Array.isArray(caseItem.testResults) && caseItem.testResults.length
      ? caseItem.testResults
      : (template?.tests || []).map((t) => ({
          key: t.key || t.label,
          label: t.label,
          unit: t.unit || "",
          minLimit: t.minLimit || "",
          maxLimit: t.maxLimit || "",
          value: "",
          status: "",
          note: ""
        }));
    const sections = template?.sections || [];

    const tabsBar = perm.canEditCaseFinance
      ? `
        <div class="chips-row">
          <button class="chip ${activeTab === "FIELD" ? "active" : ""}" id="tabFieldBtn">۱. بازرسی میدانی، عکس و امضا</button>
          <button class="chip ${activeTab === "FINANCE" ? "active" : ""}" id="tabFinBtn">۲. مالی، اعزام و پیمان</button>
        </div>
      `
      : `<div class="alert alert-blue">حالت دسترسی بازرس: ثبت اطلاعات بازرسی میدانی، عکس واترمارک‌دار و امضا</div>`;

    const fieldHtml = `
      <div class="grid-3">
        <div class="field">
          <label>تاریخ بازدید میدانی</label>
          <input class="input input-ltr" id="cfVisitDate" value="${escHtml(caseItem.visitDateShamsi || todayShamsi())}" />
        </div>
        <div class="field">
          <label>مختصات GPS</label>
          <div style="display:flex;gap:6px;">
            <input class="input input-ltr" id="cfGps" value="${escHtml(caseItem.gpsCoords || "")}" placeholder="29.61,52.53" />
            <button class="btn btn-outline btn-sm" id="cfGpsBtn" type="button">GPS</button>
          </div>
        </div>
        <div class="field">
          <label>نتیجه کلی بازرسی</label>
          <select class="select" id="cfOverall">
            <option value="">-- انتخاب نتیجه --</option>
            <option value="PASS" ${caseItem.overallResult === "PASS" ? "selected" : ""}>تأیید و منطبق (PASS)</option>
            <option value="CONDITIONAL" ${caseItem.overallResult === "CONDITIONAL" ? "selected" : ""}>مشروط به رفع نقص</option>
            <option value="FAIL" ${caseItem.overallResult === "FAIL" ? "selected" : ""}>عدم انطباق (FAIL)</option>
          </select>
        </div>
      </div>

      <div class="grid-2">
        <div class="field">
          <label>تجهیز اصلی مورد بازرسی</label>
          <select class="select" id="cfEquipId">
            <option value="">-- انتخاب تجهیز --</option>
            ${equipment.map((eq) => `<option value="${escHtml(eq.id)}" ${eq.id === caseItem.equipmentId ? "selected" : ""}>${escHtml(eq.name)} (${escHtml(eq.qrCode)})</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>ساعت کار میدانی</label>
          <input class="input input-ltr" id="cfHours" value="${escHtml(caseItem.hoursWorked || 4)}" />
        </div>
      </div>

      ${tests.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:8px;">اندازه‌گیری‌ها و تست‌های فنی (${toPersianDigits(tests.length)})</strong>
          ${tests.map((t, idx) => `
            <div class="grid-3" style="border-bottom:1px solid var(--border);padding-bottom:8px;margin-bottom:8px;">
              <div>
                <strong style="font-size:0.86rem;">${escHtml(t.label)}</strong>
                <div class="muted" style="font-size:0.76rem;">حد مجاز: ${escHtml(t.minLimit || "-")} تا ${escHtml(t.maxLimit || "-")} ${escHtml(t.unit || "")}</div>
              </div>
              <input class="input input-ltr cf-test-val" data-idx="${idx}" placeholder="مقدار" value="${escHtml(t.value || "")}" />
              <select class="select cf-test-st" data-idx="${idx}">
                <option value="" ${!t.status ? "selected" : ""}>وضعیت تست</option>
                <option value="PASS" ${t.status === "PASS" ? "selected" : ""}>PASS (تأیید)</option>
                <option value="FAIL" ${t.status === "FAIL" ? "selected" : ""}>FAIL (مردود)</option>
              </select>
            </div>
          `).join("")}
        </div>
      ` : ""}

      ${sections.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:8px;">چک‌لیست استاندارد بازرسی</strong>
          ${sections.map((sec) => `
            <div style="margin-bottom:10px;">
              <div style="font-weight:700;color:var(--primary-dark);margin-bottom:6px;">${escHtml(sec.title)}</div>
              ${(sec.items || []).map((it) => {
                const ans = (caseItem.checklistAnswers || {})[it.key] || "";
                return `
                  <div class="list-row" style="padding:6px 0;border-bottom:1px dashed var(--border);">
                    <span style="font-size:0.85rem;flex:1;">${escHtml(it.text)}</span>
                    <select class="select cf-chk-ans" data-key="${escHtml(it.key)}" style="width:140px;min-height:36px;">
                      <option value="" ${!ans ? "selected" : ""}>--</option>
                      <option value="PASS" ${ans === "PASS" ? "selected" : ""}>انطباق (✓)</option>
                      <option value="FAIL" ${ans === "FAIL" ? "selected" : ""}>عدم انطباق (✕)</option>
                      <option value="NA" ${ans === "NA" ? "selected" : ""}>غیرمرتبط</option>
                    </select>
                  </div>
                `;
              }).join("")}
            </div>
          `).join("")}
        </div>
      ` : ""}

      <div class="field">
        <label>توضیحات فنی کارشناس</label>
        <textarea class="textarea" id="cfNote">${escHtml(caseItem.inspectorNote || "")}</textarea>
      </div>

      <div class="card" style="background:var(--surface-alt);">
        <div class="section-header" style="margin-bottom:8px;">
          <strong>عکس‌های واترمارک‌دار پرونده (${toPersianDigits(photos.length)})</strong>
          <label class="btn btn-outline btn-sm" style="cursor:pointer;">
            + افزودن عکس / دوربین
            <input type="file" accept="image/*" capture="environment" id="cfPhotoInput" style="display:none;" />
          </label>
        </div>
        <div class="photo-grid" id="cfPhotoGrid">
          ${photos.map((ph) => `
            <div class="photo-card">
              <img src="data:image/jpeg;base64,${escHtml(ph.thumbnailBase64)}" alt="${escHtml(ph.caption)}" />
              <div class="photo-meta">
                <div><strong>${escHtml(ph.caption || "مستندات")}</strong></div>
                <div class="muted">${toPersianDigits(ph.capturedAtShamsi || "")}</div>
              </div>
            </div>
          `).join("") || `<div class="muted">عکسی ثبت نشده است.</div>`}
        </div>
      </div>

      <div class="grid-2">
        <div>
          <div class="list-row" style="margin-bottom:6px;">
            <strong style="font-size:0.86rem;">امضای دیجیتال کارشناس / بازرس</strong>
            <button class="btn btn-outline btn-sm" type="button" id="clearInspSig">پاک کردن</button>
          </div>
          <div class="sig-box"><canvas class="sig-canvas" id="inspSigCanvas"></canvas></div>
        </div>
        <div>
          <div class="list-row" style="margin-bottom:6px;">
            <strong style="font-size:0.86rem;">امضای دیجیتال نماینده کارفرما</strong>
            <button class="btn btn-outline btn-sm" type="button" id="clearClientSig">پاک کردن</button>
          </div>
          <div class="sig-box"><canvas class="sig-canvas" id="clientSigCanvas"></canvas></div>
        </div>
      </div>
    `;

    const financeHtml = `
      <div class="kpi-grid">
        <div class="kpi-card"><div class="kpi-label">مرحله فعلی</div><div class="kpi-value">${st.labelFa}</div></div>
        <div class="kpi-card"><div class="kpi-label">جمع فاکتور (با ارزش افزوده)</div><div class="kpi-value">${formatRial(total)}</div></div>
        <div class="kpi-card"><div class="kpi-label">دریافتی</div><div class="kpi-value" style="color:var(--emerald);">${formatRial(caseItem.paidAmount)}</div></div>
        <div class="kpi-card"><div class="kpi-label">مانده بدهی</div><div class="kpi-value" style="color:var(--crimson);">${formatRial(balance)}</div></div>
      </div>

      <div class="card">
        <div class="section-header" style="margin-bottom:8px;">
          <strong>عملیات مالی، اعزام و پیمان</strong>
        </div>
        <div class="grid-2">
          <div class="field">
            <label>اعزام / تغییر کارشناس</label>
            <div style="display:flex;gap:6px;">
              <select class="select" id="cfAssignExpert">
                <option value="">-- انتخاب بازرس --</option>
                ${staff.filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}" ${s.id === caseItem.expertId ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
              </select>
              <button class="btn btn-outline btn-sm" id="cfDispatchBtn">اعزام</button>
            </div>
          </div>
          <div class="field">
            <label>اتصال / تغییر وضعیت پیمان (ستاد)</label>
            <div style="display:flex;gap:6px;">
              <select class="select" id="cfLinkContract">
                <option value="">حالت عادی (بدون پیمان)</option>
                ${contracts.map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === caseItem.contractId ? "selected" : ""}>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
              </select>
              <button class="btn btn-outline btn-sm" id="cfSaveContractLink">اعمال</button>
            </div>
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
          ${Number(caseItem.stage) === 0 ? `<button class="btn btn-primary" id="cfConfirmInvBtn">تأیید پیش‌فاکتور و ثبت سند فروش</button>` : ""}
          ${balance > 0 && Number(caseItem.stage) >= 1 ? `<button class="btn btn-emerald" id="cfRecordPayBtn">ثبت دریافت وجه</button>` : ""}
          ${Number(caseItem.stage) >= 3 ? `<button class="btn btn-amber" id="cfIssueCertBtn">صدور گواهینامه آنلاین QR</button>` : ""}
          <button class="btn btn-outline" id="cfPrintBtn">چاپ گزارش / فاکتور</button>
        </div>
        ${caseItem.trackingCode ? `<div class="alert alert-emerald" style="margin-top:10px;">کد رهگیری گواهینامه آنلاین: <strong style="direction:ltr;">${escHtml(caseItem.trackingCode)}</strong></div>` : ""}
      </div>
    `;

    openModal(
      `پرونده ${caseItem.caseNo} — ${caseItem.clientName}`,
      `${tabsBar}${activeTab === "FIELD" ? fieldHtml : financeHtml}`,
      activeTab === "FIELD"
        ? `<button class="btn btn-outline" id="cfClose">بستن</button><button class="btn btn-primary" id="cfSaveField">ذخیره اطلاعات بازرسی میدانی</button>`
        : `<button class="btn btn-outline" id="cfClose">بستن</button>`
    );

    document.getElementById("cfClose").onclick = closeModal;
    const fBtn = document.getElementById("tabFieldBtn");
    const finBtn = document.getElementById("tabFinBtn");
    if (fBtn) fBtn.onclick = () => { activeTab = "FIELD"; renderModal(); };
    if (finBtn) finBtn.onclick = () => { activeTab = "FINANCE"; renderModal(); };

    if (activeTab === "FIELD") {
      inspPad = createSignaturePad(document.getElementById("inspSigCanvas"), caseItem.inspectorSignature || "");
      clientPad = createSignaturePad(document.getElementById("clientSigCanvas"), caseItem.clientSignature || "");
      document.getElementById("clearInspSig").onclick = () => inspPad.clear();
      document.getElementById("clearClientSig").onclick = () => clientPad.clear();

      document.getElementById("cfGpsBtn").onclick = () => {
        if (!navigator.geolocation) return actions.toast("مرورگر از GPS پشتیبانی نمی‌کند.");
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            document.getElementById("cfGps").value = `${pos.coords.latitude.toFixed(5)},${pos.coords.longitude.toFixed(5)}`;
          },
          () => actions.toast("دسترسی موقعیت مکانی داده نشد.")
        );
      };

      document.querySelectorAll(".cf-test-val").forEach((inp) => {
        inp.addEventListener("input", () => {
          const i = Number(inp.dataset.idx);
          const t = tests[i];
          const autoSt = evaluateTestValue(inp.value, t.minLimit, t.maxLimit);
          const stSel = document.querySelector(`.cf-test-st[data-idx="${i}"]`);
          if (autoSt && stSel) stSel.value = autoSt;
        });
      });

      document.getElementById("cfPhotoInput").onchange = async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
          actions.toast("در حال آماده‌سازی و واترمارک عکس...");
          const processed = await processWatermarkedImageFile(file, {
            caseNo: caseItem.caseNo,
            itemLabel: caseItem.serviceName,
            dateShamsi: todayShamsi(),
            timeStr: new Date().toTimeString().slice(0, 5),
            gpsCoords: document.getElementById("cfGps").value.trim()
          });
          await actions.addCasePhoto(caseItem.id, {
            itemKey: "field",
            caption: `بازرسی ${caseItem.caseNo}`,
            gpsCoords: document.getElementById("cfGps").value.trim(),
            capturedAtShamsi: todayShamsi(),
            thumbnailBase64: processed.base64
          });
          photos = await actions.loadCasePhotos(caseItem.id);
          renderModal();
        } catch (err) {
          actions.toast(err.message || "خطا در آپلود تصویر");
        }
      };

      document.getElementById("cfSaveField").onclick = async () => {
        const updatedTests = tests.map((t, idx) => ({
          ...t,
          value: document.querySelector(`.cf-test-val[data-idx="${idx}"]`)?.value || "",
          status: document.querySelector(`.cf-test-st[data-idx="${idx}"]`)?.value || ""
        }));
        const checklistAnswers = { ...(caseItem.checklistAnswers || {}) };
        document.querySelectorAll(".cf-chk-ans").forEach((sel) => {
          if (sel.value) checklistAnswers[sel.dataset.key] = sel.value;
          else delete checklistAnswers[sel.dataset.key];
        });
        const newStage = Number(caseItem.stage) < 3 ? 3 : Number(caseItem.stage);
        const payload = {
          stage: newStage,
          visitDateShamsi: document.getElementById("cfVisitDate").value.trim() || todayShamsi(),
          gpsCoords: document.getElementById("cfGps").value.trim(),
          equipmentId: document.getElementById("cfEquipId").value,
          testResults: updatedTests,
          checklistAnswers,
          inspectorNote: document.getElementById("cfNote").value.trim(),
          overallResult: document.getElementById("cfOverall").value,
          hoursWorked: Math.max(0, parseNum(document.getElementById("cfHours").value, 0)),
          inspectorSignature: inspPad.serialize(),
          clientSignature: clientPad.serialize()
        };
        await actions.updateCaseField(caseItem.id, payload, caseItem);
        Object.assign(caseItem, payload);
        actions.toast("اطلاعات بازرسی میدانی ثبت شد.");
      };
    } else {
      document.getElementById("cfDispatchBtn").onclick = async () => {
        const expId = document.getElementById("cfAssignExpert").value;
        const exp = staff.find((s) => s.id === expId);
        if (!exp) return actions.toast("کارشناس را انتخاب کنید.");
        await actions.updateCaseFinance(caseItem.id, {
          expertId: exp.id,
          expertUid: exp.uid || "",
          expertName: exp.name,
          stage: Math.max(2, Number(caseItem.stage))
        });
        Object.assign(caseItem, { expertId: exp.id, expertName: exp.name, stage: Math.max(2, Number(caseItem.stage)) });
        renderModal();
      };

      document.getElementById("cfSaveContractLink").onclick = async () => {
        const ctId = document.getElementById("cfLinkContract").value;
        const ct = contracts.find((x) => x.id === ctId);
        const upd = {
          contractId: ct ? ct.id : "",
          contractCode: ct ? ct.contractCode : "",
          contractTitle: ct ? ct.title : "",
          costCenter: ct ? (ct.costCenter || "CONTRACTING") : "INSPECTION"
        };
        await actions.updateCaseFinance(caseItem.id, upd);
        Object.assign(caseItem, upd);
        renderModal();
      };

      const confBtn = document.getElementById("cfConfirmInvBtn");
      if (confBtn) {
        confBtn.onclick = async () => {
          await actions.confirmCaseInvoice(caseItem);
          caseItem.stage = 1;
          renderModal();
        };
      }

      const payBtn = document.getElementById("cfRecordPayBtn");
      if (payBtn) {
        payBtn.onclick = async () => {
          const amtStr = prompt(`مبلغ دریافتی (مانده فعلی: ${Math.round(balance)} ریال):`, String(Math.round(balance)));
          if (!amtStr) return;
          const amt = parseNum(amtStr, 0);
          if (amt <= 0) return actions.toast("مبلغ معتبر نیست.");
          await actions.recordCasePayment(caseItem, amt, "حواله / کارت‌خوان");
          caseItem.paidAmount = (Number(caseItem.paidAmount) || 0) + amt;
          renderModal();
        };
      }

      const certBtn = document.getElementById("cfIssueCertBtn");
      if (certBtn) {
        certBtn.onclick = async () => {
          const code = await actions.issueCaseCertificate(caseItem);
          if (code) {
            caseItem.trackingCode = code;
            caseItem.stage = 4;
            renderModal();
          }
        };
      }

      document.getElementById("cfPrintBtn").onclick = () => {
        const w = window.open("", "_blank");
        if (!w) return actions.toast("پنجره چاپ مسدود شد.");
        w.document.write(`
          <html lang="fa" dir="rtl"><head><meta charset="UTF-8"><title>گزارش پرونده ${escHtml(caseItem.caseNo)}</title>
          <style>body{font-family:Tahoma,sans-serif;padding:24px;line-height:1.8;}table{width:100%;border-collapse:collapse;margin-top:14px;}th,td{border:1px solid #cbd5e1;padding:8px;text-align:right;}</style>
          </head><body>
          <h2>${escHtml(workspace.name)} — گزارش پرونده ${escHtml(caseItem.caseNo)}</h2>
          <p>کارفرما: <strong>${escHtml(caseItem.clientName)}</strong> | خدمت: <strong>${escHtml(caseItem.serviceName)}</strong> | تاریخ: ${toPersianDigits(caseItem.visitDateShamsi || caseItem.dateShamsi)}</p>
          <p>کارشناس: ${escHtml(caseItem.expertName || "-")} | نتیجه: <strong>${escHtml(caseItem.overallResult || "-")}</strong></p>
          ${tests.length ? `<table><tr><th>تست</th><th>مقدار</th><th>وضعیت</th></tr>${tests.map((t) => `<tr><td>${escHtml(t.label)}</td><td>${escHtml(t.value || "-")}</td><td>${escHtml(t.status || "-")}</td></tr>`).join("")}</table>` : ""}
          <p style="margin-top:16px;">توضیحات فنی: ${escHtml(caseItem.inspectorNote || "-")}</p>
          <div style="display:flex;justify-content:space-between;margin-top:32px;">
            <div><div>امضای کارشناس:</div>${renderStaticSignatureSvg(caseItem.inspectorSignature)}</div>
            <div><div>امضای کارفرما:</div>${renderStaticSignatureSvg(caseItem.clientSignature)}</div>
          </div>
          <script>window.print();</script></body></html>
        `);
        w.document.close();
      };
    }
  };

  renderModal();
}

// ==================== CONTRACTING MODALS ====================

export function showCreateContractModal(state, actions) {
  const { clients, staff, contracts } = state;
  const nextCode = nextContractCode(contracts);

  openModal(
    "ثبت قرارداد پیمانکاری / مناقصه ستاد",
    `
      <div class="grid-2">
        <div class="field"><label>کد پیمان *</label><input class="input input-ltr" id="nctCode" value="${escHtml(nextCode)}" /></div>
        <div class="field"><label>شماره مناقصه سامانه ستاد</label><input class="input input-ltr" id="nctSetad" placeholder="اختیاری" /></div>
      </div>
      <div class="field"><label>عنوان قرارداد *</label><input class="input" id="nctTitle" placeholder="مثلاً اجرای خدمات ایمنی و بازرسی..." /></div>
      <div class="grid-2">
        <div class="field">
          <label>کارفرما</label>
          <select class="select" id="nctClient">
            <option value="">-- انتخاب کارفرما --</option>
            ${clients.map((c) => `<option value="${escHtml(c.id)}">${escHtml(c.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>حوزه خدمت پیمان</label>
          <select class="select" id="nctDomain">
            <option value="CONTRACTING">پیمانکاری و پروژه</option>
            <option value="INSPECTION">ارزیابی ایمنی و بازرسی (پیمانی/ستاد)</option>
            <option value="TRAINING">آموزش و دوره‌های ایمنی (پیمانی/ستاد)</option>
            <option value="MIXED">پیمان جامع چندبخشی</option>
          </select>
        </div>
      </div>
      <div class="grid-3">
        <div class="field">
          <label>نوع قرارداد</label>
          <select class="select" id="nctType">
            <option value="UNIT_PRICE_BOQ">فهرست‌بها با ضریب</option>
            <option value="LUMP_SUM">مقطوع (Lump Sum)</option>
            <option value="MAN_HOUR_HSE">نفر-ساعت / حجمی HSE</option>
            <option value="MAINTENANCE">نگهداری و راهبری</option>
          </select>
        </div>
        <div class="field"><label>مبلغ اولیه پیمان (ریال)</label><input class="input input-ltr" id="nctAmt" value="0" /></div>
        <div class="field"><label>ضریب فهرست‌بها</label><input class="input input-ltr" id="nctCoeff" value="1.0" /></div>
      </div>
      <div class="grid-3">
        <div class="field"><label>سپرده حسن انجام کار (٪)</label><input class="input input-ltr" id="nctPerf" value="10" /></div>
        <div class="field"><label>بیمه ماده ۳۸ (٪)</label><input class="input input-ltr" id="nctIns" value="5" /></div>
        <div class="field"><label>سرپرست پروژه</label>
          <select class="select" id="nctMgr">
            <option value="">-- انتخاب --</option>
            ${staff.filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
      </div>
    `,
    `<button class="btn btn-outline" id="nctCancel">انصراف</button><button class="btn btn-primary" id="nctSave">ثبت پیمان</button>`
  );

  document.getElementById("nctCancel").onclick = closeModal;
  document.getElementById("nctSave").onclick = async () => {
    const title = document.getElementById("nctTitle").value.trim();
    const code = document.getElementById("nctCode").value.trim();
    if (!title || !code) return actions.toast("کد و عنوان پیمان الزامی است.");
    const clId = document.getElementById("nctClient").value;
    const cl = clients.find((c) => c.id === clId);
    const mgrId = document.getElementById("nctMgr").value;
    const mgr = staff.find((s) => s.id === mgrId);
    const domain = document.getElementById("nctDomain").value;
    const cc = domain === "INSPECTION" ? "INSPECTION" : domain === "TRAINING" ? "TRAINING" : "CONTRACTING";
    await actions.saveContract({
      contractCode: code,
      title,
      clientId: cl ? cl.id : "",
      clientName: cl ? cl.name : "",
      managerId: mgr ? mgr.id : "",
      managerName: mgr ? mgr.name : "",
      contractType: document.getElementById("nctType").value,
      serviceDomain: domain,
      costCenter: cc,
      setadTenderNo: document.getElementById("nctSetad").value.trim(),
      signedDateShamsi: todayShamsi(),
      startDateShamsi: todayShamsi(),
      endDateShamsi: "",
      status: "ACTIVE",
      initialAmount: Math.max(0, parseNum(document.getElementById("nctAmt").value, 0)),
      boqCoefficient: Math.max(0, parseNum(document.getElementById("nctCoeff").value, 1)),
      prepaymentPercent: 0,
      prepaymentReceived: 0,
      performanceRetentionPercent: Math.max(0, parseNum(document.getElementById("nctPerf").value, 10)),
      insuranceRetentionPercent: Math.max(0, parseNum(document.getElementById("nctIns").value, 5)),
      withholdingTaxPercent: 0,
      vatSubject: true,
      vatPercent: 10,
      boqItems: [],
      addenda: [],
      guarantees: []
    });
    closeModal();
  };
}

export async function showContractDetailModal(contract, state, actions) {
  const { cases, courses, purchases, payrollRuns, journals, perm } = state;
  let sub = await actions.loadContractSubcollections(contract.id);
  let activeTab = "PNL";

  const renderModal = () => {
    const pnl = computeContractPnl(contract, sub.statements, sub.subcontractStatements, purchases, payrollRuns, journals, cases, courses);
    const linkedCases = cases.filter((c) => c.contractId === contract.id);
    const linkedCourses = courses.filter((c) => c.contractId === contract.id);

    const tabsHtml = `
      <div class="chips-row">
        <button class="chip ${activeTab === "PNL" ? "active" : ""}" data-ct-tab="PNL">خلاصه و سود و زیان</button>
        <button class="chip ${activeTab === "STMT" ? "active" : ""}" data-ct-tab="STMT">صورت‌وضعیت‌ها (${toPersianDigits(sub.statements.length)})</button>
        <button class="chip ${activeTab === "OPS" ? "active" : ""}" data-ct-tab="OPS">بازرسی و آموزش پیمان</button>
        <button class="chip ${activeTab === "LOGS" ? "active" : ""}" data-ct-tab="LOGS">گزارش روزانه (${toPersianDigits(sub.dailyLogs.length)})</button>
      </div>
    `;

    let body = "";
    if (activeTab === "PNL") {
      body = `
        <div class="kpi-grid">
          <div class="kpi-card"><div class="kpi-label">مبلغ مؤثر پیمان</div><div class="kpi-value">${formatRial(pnl.contractTotalAmount)}</div></div>
          <div class="kpi-card"><div class="kpi-label">درآمد تأییدشده (کارکرد)</div><div class="kpi-value" style="color:var(--primary);">${formatRial(pnl.cumulativeApprovedGross)}</div></div>
          <div class="kpi-card"><div class="kpi-label">بهای تمام‌شده پیمان</div><div class="kpi-value" style="color:var(--amber);">${formatRial(pnl.totalCosts)}</div></div>
          <div class="kpi-card"><div class="kpi-label">سود خالص پروژه</div><div class="kpi-value" style="color:${pnl.netProfit >= 0 ? "var(--emerald)" : "var(--crimson)"};">${formatRial(pnl.netProfit)}</div></div>
        </div>
        <div class="card" style="background:var(--surface-alt);">
          <div class="list-row"><span>مطالبات مانده از کارفرما:</span><strong>${formatRial(pnl.pendingClientReceivable)}</strong></div>
          <div class="list-row"><span>سپرده حسن انجام کار نزد کارفرما:</span><strong>${formatRial(pnl.heldPerformanceRetention)}</strong></div>
          <div class="list-row"><span>سپرده بیمه ماده ۳۸ نزد کارفرما:</span><strong>${formatRial(pnl.heldInsuranceRetention)}</strong></div>
          <div class="list-row"><span>هزینه پرونده‌های بازرسی مرتبط:</span><strong>${formatRial(pnl.linkedCasesCosts)}</strong></div>
          <div class="list-row"><span>هزینه دوره‌های آموزشی مرتبط:</span><strong>${formatRial(pnl.linkedCoursesCosts)}</strong></div>
        </div>
      `;
    } else if (activeTab === "STMT") {
      body = `
        <div class="section-header">
          <strong>صورت‌وضعیت‌های کارکرد</strong>
          <button class="btn btn-primary btn-sm" id="addStmtBtn">+ ثبت صورت‌وضعیت جدید</button>
        </div>
        ${sub.statements.map((st) => {
          const due = Math.max(0, (Number(st.netPayable) || 0) - (Number(st.paidAmount) || 0));
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>صورت‌وضعیت #${toPersianDigits(st.statementNo)} (${escHtml(st.statementCode || "")})</strong>
                  <div class="muted">${toPersianDigits(st.statementDateShamsi)} • ناخالص: ${formatRial(st.grossAmount)} • خالص قابل پرداخت: ${formatRial(st.netPayable)}</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  <span class="badge ${st.status === "APPROVED" ? "badge-emerald" : "badge-amber"}">${st.status === "APPROVED" ? "تأیید و سند خورده" : "پیش‌نویس"}</span>
                  ${perm.canApproveStatements && st.status !== "APPROVED" ? `<button class="btn btn-emerald btn-sm" data-approve-stmt="${escHtml(st.id)}">تأیید و ثبت سند</button>` : ""}
                  ${perm.canApproveStatements && st.status === "APPROVED" && due > 0 ? `<button class="btn btn-primary btn-sm" data-pay-stmt="${escHtml(st.id)}" data-due="${due}">دریافت وجه</button>` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("") || `<div class="muted">صورت‌وضعیتی ثبت نشده است.</div>`}
      `;
    } else if (activeTab === "OPS") {
      body = `
        <div class="section-header">
          <strong>پرونده‌های بازرسی (${toPersianDigits(linkedCases.length)}) و دوره‌های آموزشی (${toPersianDigits(linkedCourses.length)}) متصل به پیمان</strong>
          <div style="display:flex;gap:6px;">
            ${perm.canEditCaseFinance ? `<button class="btn btn-primary btn-sm" id="ctNewCase">+ بازرسی برای پیمان</button>` : ""}
            ${perm.canManageCourses ? `<button class="btn btn-outline btn-sm" id="ctNewCourse">+ دوره برای پیمان</button>` : ""}
          </div>
        </div>
        ${linkedCases.map((c) => `<div class="list-card"><div class="list-row"><strong>بازرسی ${escHtml(c.caseNo)}</strong><span>${escHtml(c.serviceName)}</span></div></div>`).join("")}
        ${linkedCourses.map((c) => `<div class="list-card"><div class="list-row"><strong>دوره ${escHtml(c.courseCode)}</strong><span>${escHtml(c.title)}</span></div></div>`).join("")}
        ${!linkedCases.length && !linkedCourses.length ? `<div class="muted">هنوز پرونده یا دوره‌ای به این پیمان متصل نشده است.</div>` : ""}
      `;
    } else if (activeTab === "LOGS") {
      body = `
        <div class="section-header">
          <strong>گزارش روزانه کارگاه و پیشرفت فیزیکی</strong>
          <button class="btn btn-primary btn-sm" id="addLogBtn">+ گزارش روزانه جدید</button>
        </div>
        ${sub.dailyLogs.map((lg) => `
          <div class="list-card">
            <div class="list-row">
              <strong>${toPersianDigits(lg.dateShamsi)} — ${escHtml(lg.supervisorName || "")}</strong>
              <span class="badge badge-teal">نیرو: ${toPersianDigits(lg.manpowerCount || 0)} نفر</span>
            </div>
            <div class="muted">${escHtml(lg.workSummary)}</div>
          </div>
        `).join("") || `<div class="muted">گزارش روزانه‌ای ثبت نشده است.</div>`}
      `;
    }

    openModal(`پیمان ${contract.contractCode} — ${contract.title}`, `${tabsHtml}${body}`, `<button class="btn btn-outline" id="ctClose">بستن</button>`);
    document.getElementById("ctClose").onclick = closeModal;
    document.querySelectorAll("[data-ct-tab]").forEach((btn) => {
      btn.onclick = () => { activeTab = btn.dataset.ctTab; renderModal(); };
    });

    const addStmtBtn = document.getElementById("addStmtBtn");
    if (addStmtBtn) {
      addStmtBtn.onclick = async () => {
        const grossStr = prompt("مبلغ کارکرد ناخالص این دوره (ریال):", "100000000");
        if (!grossStr) return;
        const gross = parseNum(grossStr, 0);
        if (gross <= 0) return;
        const nextNo = (sub.statements.reduce((m, s) => Math.max(m, Number(s.statementNo) || 0), 0)) + 1;
        const nums = computeProgressStatementNumbers(contract, [], gross, 0, 0);
        await actions.saveProgressStatement(contract, {
          statementNo: nextNo,
          statementCode: `ST-${contract.contractCode}-${nextNo}`,
          statementDateShamsi: todayShamsi(),
          status: "DRAFT",
          ...nums
        });
        sub = await actions.loadContractSubcollections(contract.id);
        renderModal();
      };
    }

    document.querySelectorAll("[data-approve-stmt]").forEach((btn) => {
      btn.onclick = async () => {
        const stmt = sub.statements.find((s) => s.id === btn.dataset.approveStmt);
        if (!stmt) return;
        await actions.approveProgressStatement(contract, stmt);
        sub = await actions.loadContractSubcollections(contract.id);
        renderModal();
      };
    });

    document.querySelectorAll("[data-pay-stmt]").forEach((btn) => {
      btn.onclick = async () => {
        const stmt = sub.statements.find((s) => s.id === btn.dataset.payStmt);
        const due = parseNum(btn.dataset.due, 0);
        const amtStr = prompt(`مبلغ واریزی بابت صورت‌وضعیت (مانده: ${Math.round(due)} ریال):`, String(Math.round(due)));
        if (!amtStr) return;
        const amt = parseNum(amtStr, 0);
        if (amt <= 0) return;
        await actions.recordStatementPayment(contract, stmt, amt);
        sub = await actions.loadContractSubcollections(contract.id);
        renderModal();
      };
    });

    const ctNewCase = document.getElementById("ctNewCase");
    if (ctNewCase) ctNewCase.onclick = () => showCreateCaseModal(state, actions, contract.id);

    const ctNewCourse = document.getElementById("ctNewCourse");
    if (ctNewCourse) ctNewCourse.onclick = () => showCreateCourseModal(state, actions, contract.id);

    const addLogBtn = document.getElementById("addLogBtn");
    if (addLogBtn) {
      addLogBtn.onclick = async () => {
        const summary = prompt("شرح فعالیت انجام‌شده امروز در کارگاه / سایت:");
        if (!summary || !summary.trim()) return;
        const mp = parseInt(prompt("تعداد نیروی کار فعال امروز:", "4") || "0", 10) || 0;
        await actions.addDailySiteLog(contract, {
          dateShamsi: todayShamsi(),
          workSummary: summary.trim(),
          manpowerCount: mp
        });
        sub = await actions.loadContractSubcollections(contract.id);
        renderModal();
      };
    }
  };

  renderModal();
}

// ==================== COURSES MODALS ====================

export function showCreateCourseModal(state, actions, preselectedContractId = "") {
  const { courses, staff, clients, contracts } = state;
  const nextCode = nextCourseCode(courses);
  const activeContracts = (contracts || []).filter((c) => ["ACTIVE", "DRAFT"].includes(c.status));

  openModal(
    "ایجاد دوره آموزشی جدید",
    `
      <div class="grid-2">
        <div class="field"><label>کد دوره *</label><input class="input input-ltr" id="crsCode" value="${escHtml(nextCode)}" /></div>
        <div class="field"><label>مدت دوره (ساعت)</label><input class="input input-ltr" id="crsHours" value="8" /></div>
      </div>
      <div class="field"><label>عنوان دوره آموزشی *</label><input class="input" id="crsTitle" placeholder="مثلاً ایمنی کار در ارتفاع / حریق و اطفا" /></div>
      <div class="grid-2">
        <div class="field">
          <label>مدرس دوره</label>
          <select class="select" id="crsInst">
            <option value="">-- انتخاب مدرس --</option>
            ${staff.filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>حالت اجرا (عادی / پیمانی)</label>
          <select class="select" id="crsContract">
            <option value="">دوره عادی / آزاد</option>
            ${activeContracts.map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === preselectedContractId ? "selected" : ""}>پیمان ${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-2">
        <div class="field"><label>کارفرما (اختیاری)</label>
          <select class="select" id="crsClient">
            <option value="">آزاد / بدون کارفرمای خاص</option>
            ${clients.map((c) => `<option value="${escHtml(c.id)}">${escHtml(c.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>تاریخ برگزاری</label><input class="input input-ltr" id="crsPeriod" value="${escHtml(todayShamsi())}" /></div>
      </div>
    `,
    `<button class="btn btn-outline" id="crsCancel">انصراف</button><button class="btn btn-primary" id="crsSave">ثبت دوره</button>`
  );

  document.getElementById("crsCancel").onclick = closeModal;
  document.getElementById("crsSave").onclick = async () => {
    const title = document.getElementById("crsTitle").value.trim();
    const code = document.getElementById("crsCode").value.trim();
    if (!title || !code) return actions.toast("کد و عنوان دوره الزامی است.");
    const inst = staff.find((s) => s.id === document.getElementById("crsInst").value);
    const cl = clients.find((c) => c.id === document.getElementById("crsClient").value);
    const ct = activeContracts.find((c) => c.id === document.getElementById("crsContract").value);
    await actions.saveCourse({
      courseCode: code,
      title,
      durationHours: Math.max(1, parseNum(document.getElementById("crsHours").value, 8)),
      periodShamsi: document.getElementById("crsPeriod").value.trim(),
      instructorId: inst ? inst.id : "",
      instructorUid: inst ? inst.uid || "" : "",
      instructorName: inst ? inst.name : "",
      clientId: cl ? cl.id : "",
      clientName: cl ? cl.name : "",
      contractId: ct ? ct.id : "",
      contractCode: ct ? ct.contractCode : "",
      contractTitle: ct ? ct.title : "",
      status: "PLANNED",
      totalSessions: 2,
      minPassingScore: 70,
      maxAbsences: 1,
      validMonths: 12,
      attendees: []
    });
    closeModal();
  };
}

export function showCourseDetailModal(course, state, actions) {
  const { perm } = state;
  const totalSess = Math.max(1, Number(course.totalSessions) || 2);
  const attendees = Array.isArray(course.attendees) ? JSON.parse(JSON.stringify(course.attendees)) : [];

  const renderModal = () => {
    openModal(
      `دوره ${course.courseCode} — ${course.title}`,
      `
        <div class="alert alert-blue">
          ${perm.canManageCourses
            ? "مدیریت دوره، حضور و غیاب و ویرایش نمرات فراگیران"
            : "دسترسی مدرس: حضور و غیاب جلسات و ویرایش نمره نظری و عملی فراگیران"}
        </div>
        <div class="section-header" style="margin-bottom:8px;">
          <strong>لیست فراگیران (${toPersianDigits(attendees.length)} نفر)</strong>
          ${perm.canManageCourses ? `<button class="btn btn-outline btn-sm" id="addAttBtn">+ افزودن فراگیر</button>` : ""}
        </div>
        ${attendees.length === 0 ? `<div class="muted">هنوز فراگیری به این دوره اضافه نشده است.</div>` : `
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>نام فراگیر</th>
                  <th>کد ملی</th>
                  <th>حضور جلسات (${toPersianDigits(totalSess)} جلسه)</th>
                  <th>نمره نظری</th>
                  <th>نمره عملی</th>
                </tr>
              </thead>
              <tbody>
                ${attendees.map((att, idx) => {
                  const pres = Array.isArray(att.attendance) ? att.attendance : [];
                  let checks = "";
                  for (let s = 0; s < totalSess; s++) {
                    const checked = pres[s] === true ? "checked" : "";
                    checks += `<label style="margin-left:6px;white-space:nowrap;"><input type="checkbox" class="att-sess-chk" data-att="${idx}" data-sess="${s}" ${checked} /> ج${toPersianDigits(s + 1)}</label>`;
                  }
                  return `
                    <tr>
                      <td><strong>${escHtml(att.name)}</strong></td>
                      <td style="direction:ltr;">${toPersianDigits(att.nationalId || "-")}</td>
                      <td>${checks}</td>
                      <td><input class="input input-ltr att-th" data-att="${idx}" style="width:76px;min-height:36px;" value="${escHtml(att.theoryScore ?? 0)}" /></td>
                      <td><input class="input input-ltr att-pr" data-att="${idx}" style="width:76px;min-height:36px;" value="${escHtml(att.practicalScore ?? 0)}" /></td>
                    </tr>
                  `;
                }).join("")}
              </tbody>
            </table>
          </div>
        `}
      `,
      `
        <button class="btn btn-outline" id="crsDClose">بستن</button>
        <button class="btn btn-primary" id="crsDSave">ذخیره حضور و غیاب و نمرات</button>
      `
    );

    document.getElementById("crsDClose").onclick = closeModal;

    const addAttBtn = document.getElementById("addAttBtn");
    if (addAttBtn) {
      addAttBtn.onclick = async () => {
        const name = prompt("نام و نام خانوادگی فراگیر:");
        if (!name || !name.trim()) return;
        const nid = prompt("کد ملی فراگیر:", "") || "";
        attendees.push({
          attendeeId: `att_${Date.now().toString(36)}`,
          name: name.trim(),
          nationalId: nid.trim(),
          phone: "",
          sponsorType: "FREELANCE",
          clientId: course.clientId || "",
          clientName: course.clientName || "",
          attendance: new Array(totalSess).fill(true),
          theoryScore: 0,
          practicalScore: 0,
          tuitionFee: 0,
          feePaid: false,
          certIssued: false,
          certNumber: "",
          issuedDate: ""
        });
        await actions.updateCourseAttendeesFinance(course.id, attendees);
        course.attendees = attendees;
        renderModal();
      };
    }

    document.getElementById("crsDSave").onclick = async () => {
      document.querySelectorAll(".att-sess-chk").forEach((chk) => {
        const aIdx = Number(chk.dataset.att);
        const sIdx = Number(chk.dataset.sess);
        if (!Array.isArray(attendees[aIdx].attendance)) {
          attendees[aIdx].attendance = new Array(totalSess).fill(false);
        }
        while (attendees[aIdx].attendance.length < totalSess) attendees[aIdx].attendance.push(false);
        attendees[aIdx].attendance[sIdx] = chk.checked;
      });
      document.querySelectorAll(".att-th").forEach((inp) => {
        attendees[Number(inp.dataset.att)].theoryScore = Math.min(100, Math.max(0, parseNum(inp.value, 0)));
      });
      document.querySelectorAll(".att-pr").forEach((inp) => {
        attendees[Number(inp.dataset.att)].practicalScore = Math.min(100, Math.max(0, parseNum(inp.value, 0)));
      });
      await actions.updateCourseAttendanceAndGrades(course.id, attendees, perm.canManageCourses);
      course.attendees = attendees;
      closeModal();
    };
  };

  renderModal();
}

// ==================== ADMIN, HR, ACCOUNTING & MANAGEMENT MODALS ====================

export function showCreateLetterModal(state, actions) {
  const { officeLetters } = state;
  openModal(
    "ثبت مکاتبه / نامه دبیرخانه",
    `
      <div class="grid-2">
        <div class="field">
          <label>نوع نامه</label>
          <select class="select" id="ltType">
            <option value="OUTGOING">نامه صادره</option>
            <option value="INCOMING">نامه وارده</option>
            <option value="INTERNAL">مکاتبه داخلی</option>
          </select>
        </div>
        <div class="field"><label>شماره نامه</label><input class="input input-ltr" id="ltNo" value="${escHtml(nextLetterNumber(officeLetters, "OUTGOING"))}" /></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>موضوع نامه *</label><input class="input" id="ltSubject" /></div>
        <div class="field"><label>گیرنده / فرستنده</label><input class="input" id="ltParty" /></div>
      </div>
      <div class="field"><label>متن نامه</label><textarea class="textarea" id="ltBody" style="min-height:140px;"></textarea></div>
    `,
    `<button class="btn btn-outline" id="ltCancel">انصراف</button><button class="btn btn-primary" id="ltSave">ثبت نامه</button>`
  );
  document.getElementById("ltType").onchange = (e) => {
    document.getElementById("ltNo").value = nextLetterNumber(officeLetters, e.target.value);
  };
  document.getElementById("ltCancel").onclick = closeModal;
  document.getElementById("ltSave").onclick = async () => {
    const subject = document.getElementById("ltSubject").value.trim();
    const letterNo = document.getElementById("ltNo").value.trim();
    if (!subject || !letterNo) return actions.toast("شماره و موضوع نامه الزامی است.");
    const lType = document.getElementById("ltType").value;
    await actions.createOfficeLetter({
      letterType: lType,
      letterNo,
      dateShamsi: todayShamsi(),
      subject,
      partyName: document.getElementById("ltParty").value.trim(),
      priority: "NORMAL",
      status: lType === "INCOMING" ? "RECEIVED" : "SENT",
      bodyText: document.getElementById("ltBody").value.trim()
    });
    closeModal();
  };
}

export function showCreateLeaveModal(state, actions) {
  openModal(
    "ثبت درخواست مرخصی / مأموریت",
    `
      <div class="field">
        <label>نوع درخواست</label>
        <select class="select" id="lvType">
          <option value="ANNUAL_LEAVE">مرخصی استحقاقی</option>
          <option value="SICK_LEAVE">مرخصی استعلاجی</option>
          <option value="UNPAID_LEAVE">مرخصی بدون حقوق</option>
          <option value="MISSION">مأموریت اداری / میدانی</option>
        </select>
      </div>
      <div class="grid-3">
        <div class="field"><label>از تاریخ</label><input class="input input-ltr" id="lvStart" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>تا تاریخ</label><input class="input input-ltr" id="lvEnd" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>مدت (روز)</label><input class="input input-ltr" id="lvDays" value="1" /></div>
      </div>
      <div class="field"><label>علت / شرح</label><textarea class="textarea" id="lvReason"></textarea></div>
    `,
    `<button class="btn btn-outline" id="lvCancel">انصراف</button><button class="btn btn-primary" id="lvSave">ارسال درخواست</button>`
  );
  document.getElementById("lvCancel").onclick = closeModal;
  document.getElementById("lvSave").onclick = async () => {
    await actions.createLeaveRequest({
      requestType: document.getElementById("lvType").value,
      startDateShamsi: document.getElementById("lvStart").value.trim() || todayShamsi(),
      endDateShamsi: document.getElementById("lvEnd").value.trim() || todayShamsi(),
      durationDays: Math.max(0.5, parseNum(document.getElementById("lvDays").value, 1)),
      reason: document.getElementById("lvReason").value.trim()
    });
    closeModal();
  };
}

export function showCreateMeetingModal(state, actions) {
  openModal(
    "ثبت صورتجلسه جدید",
    `
      <div class="grid-2">
        <div class="field"><label>شماره صورتجلسه</label><input class="input input-ltr" id="mtNo" value="${escHtml(nextMinuteNumber(state.meetingMinutes))}" /></div>
        <div class="field"><label>تاریخ</label><input class="input input-ltr" id="mtDate" value="${escHtml(todayShamsi())}" /></div>
      </div>
      <div class="field"><label>عنوان جلسه *</label><input class="input" id="mtTitle" /></div>
      <div class="field"><label>حاضرین</label><input class="input" id="mtAttendees" placeholder="اسامی حاضران..." /></div>
      <div class="field"><label>شرح و مصوبات</label><textarea class="textarea" id="mtSummary"></textarea></div>
    `,
    `<button class="btn btn-outline" id="mtCancel">انصراف</button><button class="btn btn-primary" id="mtSave">ثبت صورتجلسه</button>`
  );
  document.getElementById("mtCancel").onclick = closeModal;
  document.getElementById("mtSave").onclick = async () => {
    const title = document.getElementById("mtTitle").value.trim();
    if (!title) return actions.toast("عنوان جلسه الزامی است.");
    await actions.createMeetingMinutes({
      minuteNo: document.getElementById("mtNo").value.trim(),
      dateShamsi: document.getElementById("mtDate").value.trim() || todayShamsi(),
      title,
      attendeesText: document.getElementById("mtAttendees").value.trim(),
      summaryNotes: document.getElementById("mtSummary").value.trim(),
      resolutions: []
    });
    closeModal();
  };
}

export function showCreateTaskModal(state, actions) {
  openModal(
    "تعریف وظیفه و پیگیری اداری",
    `
      <div class="field"><label>عنوان وظیفه *</label><input class="input" id="tkTitle" /></div>
      <div class="grid-2">
        <div class="field"><label>مسئول انجام</label>
          <select class="select" id="tkAssignee">
            ${state.staff.filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>اولویت</label>
          <select class="select" id="tkPrio">
            <option value="MEDIUM">متوسط</option><option value="HIGH">زیاد</option><option value="URGENT">فوری</option><option value="LOW">کم</option>
          </select>
        </div>
      </div>
      <div class="field"><label>مهلت انجام (شمسی)</label><input class="input input-ltr" id="tkDue" value="${escHtml(todayShamsi())}" /></div>
      <div class="field"><label>توضیحات</label><textarea class="textarea" id="tkDesc"></textarea></div>
    `,
    `<button class="btn btn-outline" id="tkCancel">انصراف</button><button class="btn btn-primary" id="tkSave">ثبت وظیفه</button>`
  );
  document.getElementById("tkCancel").onclick = closeModal;
  document.getElementById("tkSave").onclick = async () => {
    const title = document.getElementById("tkTitle").value.trim();
    if (!title) return actions.toast("عنوان وظیفه الزامی است.");
    const st = state.staff.find((s) => s.id === document.getElementById("tkAssignee").value);
    await actions.createOfficeTask({
      title,
      priority: document.getElementById("tkPrio").value,
      status: "TODO",
      assigneeId: st ? st.id : "",
      assigneeUid: st ? st.uid || "" : "",
      assigneeName: st ? st.name : "",
      dueDateShamsi: document.getElementById("tkDue").value.trim(),
      description: document.getElementById("tkDesc").value.trim()
    });
    closeModal();
  };
}

export function showCreateJournalModal(state, actions) {
  openModal(
    "ثبت سند حسابداری دستی (دو ردیف تراز)",
    `
      <div class="grid-2">
        <div class="field"><label>تاریخ (شمسی)</label><input class="input input-ltr" id="jeDate" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>مرکز هزینه</label>
          <select class="select" id="jeCc">
            ${COST_CENTERS.map((c) => `<option value="${c.key}">${c.labelFa}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="field"><label>شرح سند *</label><input class="input" id="jeMemo" placeholder="مثلاً پرداخت قبض برق دفتر" /></div>
      <div class="grid-2">
        <div class="field"><label>حساب بدهکار</label>
          <select class="select" id="jeDebitAcct">
            ${CHART_OF_ACCOUNTS.map((a) => `<option value="${a.code}">${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>حساب بستانکار</label>
          <select class="select" id="jeCreditAcct">
            ${CHART_OF_ACCOUNTS.map((a) => `<option value="${a.code}">${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="field"><label>مبلغ سند (ریال) *</label><input class="input input-ltr" id="jeAmt" value="0" /></div>
    `,
    `<button class="btn btn-outline" id="jeCancel">انصراف</button><button class="btn btn-primary" id="jeSave">ثبت سند تراز</button>`
  );
  document.getElementById("jeDebitAcct").value = "5400";
  document.getElementById("jeCreditAcct").value = "1100";
  document.getElementById("jeCancel").onclick = closeModal;
  document.getElementById("jeSave").onclick = async () => {
    const memo = document.getElementById("jeMemo").value.trim();
    const amt = Math.max(0, parseNum(document.getElementById("jeAmt").value, 0));
    const dAcct = document.getElementById("jeDebitAcct").value;
    const cAcct = document.getElementById("jeCreditAcct").value;
    if (!memo || amt <= 0) return actions.toast("شرح و مبلغ معتبر الزامی است.");
    const lines = [
      { accountCode: dAcct, debit: amt, credit: 0, description: memo },
      { accountCode: cAcct, debit: 0, credit: amt, description: memo }
    ];
    if (!isJournalBalanced(lines)) return actions.toast("سند تراز نیست.");
    await actions.postJournalEntry({
      dateShamsi: document.getElementById("jeDate").value.trim() || todayShamsi(),
      memo,
      costCenter: document.getElementById("jeCc").value,
      lines
    });
    closeModal();
  };
}

export function showCreateClientModal(actions) {
  openModal(
    "ثبت کارفرمای جدید",
    `
      <div class="field"><label>نام شرکت / کارفرما *</label><input class="input" id="clName" /></div>
      <div class="grid-2">
        <div class="field"><label>تلفن</label><input class="input input-ltr" id="clPhone" /></div>
        <div class="field"><label>شناسه ملی / کد اقتصادی</label><input class="input input-ltr" id="clNid" /></div>
      </div>
      <div class="field"><label>نشانی</label><input class="input" id="clAddr" /></div>
    `,
    `<button class="btn btn-outline" id="clCancel">انصراف</button><button class="btn btn-primary" id="clSave">ثبت کارفرما</button>`
  );
  document.getElementById("clCancel").onclick = closeModal;
  document.getElementById("clSave").onclick = async () => {
    const name = document.getElementById("clName").value.trim();
    if (!name) return actions.toast("نام کارفرما الزامی است.");
    await actions.createClient({
      name,
      phone: document.getElementById("clPhone").value.trim(),
      nid: document.getElementById("clNid").value.trim(),
      addr: document.getElementById("clAddr").value.trim()
    });
    closeModal();
  };
}

export function showEditStaffModal(staffMember, state, actions) {
  const currentRoles = (staffMember.roles && staffMember.roles.length) ? staffMember.roles : [staffMember.role || "INSPECTOR"];
  openModal(
    `ویرایش پرسنل: ${staffMember.name}`,
    `
      <div class="field">
        <label>نقش‌های دسترسی کاربر (امکان انتخاب چند نقش هم‌زمان)</label>
        <div class="chips-row">
          ${USER_ROLES.map((r) => `
            <label class="chip" style="display:inline-flex;align-items:center;gap:6px;">
              <input type="checkbox" class="st-role-chk" value="${r.key}" ${currentRoles.includes(r.key) ? "checked" : ""} />
              ${r.labelFa}
            </label>
          `).join("")}
        </div>
      </div>
      <div class="grid-2">
        <div class="field"><label>حقوق پایه ماهانه (ریال)</label><input class="input input-ltr" id="stBaseSal" value="${escHtml(staffMember.baseSalary || 0)}" /></div>
        <div class="field"><label>درصد / مبلغ کارمزد</label><input class="input input-ltr" id="stCommRate" value="${escHtml(staffMember.commissionRate || 0)}" /></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>کد پرسنلی</label><input class="input input-ltr" id="stCode" value="${escHtml(staffMember.personnelCode || "")}" /></div>
        <div class="field"><label>شماره حساب / شبا</label><input class="input input-ltr" id="stBank" value="${escHtml(staffMember.bankAccount || "")}" /></div>
      </div>
      <label style="display:flex;align-items:center;gap:8px;margin-top:6px;">
        <input type="checkbox" id="stActive" ${staffMember.active !== false ? "checked" : ""} /> کاربر فعال باشد
      </label>
    `,
    `<button class="btn btn-outline" id="stCancel">انصراف</button><button class="btn btn-primary" id="stSave">ذخیره تغییرات</button>`
  );
  document.getElementById("stCancel").onclick = closeModal;
  document.getElementById("stSave").onclick = async () => {
    const selectedRoles = Array.from(document.querySelectorAll(".st-role-chk:checked")).map((c) => c.value);
    if (!selectedRoles.length) return actions.toast("حداقل یک نقش انتخاب کنید.");
    await actions.updateStaffMember(staffMember, {
      roles: selectedRoles,
      role: selectedRoles[0],
      baseSalary: Math.max(0, parseNum(document.getElementById("stBaseSal").value, 0)),
      commissionRate: Math.max(0, parseNum(document.getElementById("stCommRate").value, 0)),
      personnelCode: document.getElementById("stCode").value.trim(),
      bankAccount: document.getElementById("stBank").value.trim(),
      active: document.getElementById("stActive").checked
    });
    closeModal();
  };
}

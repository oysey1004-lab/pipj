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
  newDocId,
  nextCaseNo,
  nextContractCode,
  nextCourseCode,
  nextLetterNumber,
  nextMinuteNumber,
  parseNum,
  toLatinDigits,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";
import { createSignaturePad, processWatermarkedImageFile } from "./erp-views.js";
import {
  fileToCompressedPngOrJpegBase64,
  printCaseContract,
  printCaseInspectionReport,
  printCaseInvoice,
  printContractProject,
  printCoursePartyInvoice,
  printCourseRoster,
  printMeetingMinutes,
  printOfficialLetter,
  printPayrollRunSummary,
  printPayrollSlip,
  printProgressStatement,
  printTrainingCertificate,
  showCertLayoutDesignerModal,
  showSealLayoutStudioModal
} from "./erp-docs-studio.js";

// ==================== MODAL SHELL ====================

export function openModal(title, bodyHtml, footerHtml = "", wide = false) {
  const backdrop = document.getElementById("modalBackdrop");
  const panel = backdrop.querySelector(".modal-panel");
  if (panel) panel.style.maxWidth = wide ? "980px" : "";
  document.getElementById("modalTitle").textContent = title;
  document.getElementById("modalBody").innerHTML = bodyHtml;
  document.getElementById("modalFooter").innerHTML = footerHtml;
  backdrop.classList.add("open");
}

export function closeModal() {
  const backdrop = document.getElementById("modalBackdrop");
  const panel = backdrop.querySelector(".modal-panel");
  if (panel) panel.style.maxWidth = "";
  backdrop.classList.remove("open");
  document.getElementById("modalBody").innerHTML = "";
  document.getElementById("modalFooter").innerHTML = "";
}

// ==================== CASE CREATE, INVOICE EDITOR, PAYMENTS & DETAIL ====================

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
        <div class="field"><label>شماره پرونده</label><input class="input input-ltr" id="mcCaseNo" value="${escHtml(nextNo)}" /></div>
        <div class="field"><label>تاریخ تشکیل (شمسی)</label><input class="input input-ltr" id="mcDate" value="${escHtml(todayShamsi())}" /></div>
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
            ${(staff || []).filter((s) => s.active).map((st) => `<option value="${escHtml(st.id)}">${escHtml(st.name)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-2">
        <div class="field"><label>مبلغ پایه خدمت (ریال)</label><input class="input input-ltr" id="mcAmount" value="0" /></div>
        <div class="field"><label>آدرس محل اجرای بازرسی</label><input class="input" id="mcAddress" placeholder="نشانی سایت یا کارگاه..." /></div>
      </div>
      <div class="field"><label>توضیحات</label><textarea class="textarea" id="mcDesc" placeholder="شرح اجمالی پرونده..."></textarea></div>
    `,
    `<button class="btn btn-outline" id="mcCancel">انصراف</button><button class="btn btn-primary" id="mcSave">ثبت پرونده</button>`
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
    const svc = inspServices.find((s) => s.code === svcCode) || { code: svcCode, name: svcCode, subItems: [], tests: [], specFields: [] };
    const ctId = document.getElementById("mcContract").value;
    const ct = activeContracts.find((x) => x.id === ctId);
    const expId = document.getElementById("mcExpert").value;
    const exp = (staff || []).find((s) => s.id === expId);
    const netAmount = Math.max(0, parseNum(amtInput.value, 0));
    const vatPct = ct ? 0 : Number(workspace.vatPercent ?? 10);
    const vatAmount = Math.round((netAmount * vatPct) / 100);
    const lineItems = (svc.subItems && svc.subItems.length)
      ? svc.subItems.map((si) => ({
          title: si.title || svc.name,
          description: si.title || svc.name,
          qty: 1,
          unit: "مورد",
          unitPrice: svc.subItems.length === 1 ? netAmount : (Number(si.price) || 0),
          total: svc.subItems.length === 1 ? netAmount : (Number(si.price) || 0)
        }))
      : [{ title: svc.name || "خدمات بازرسی", description: svc.name || "خدمات بازرسی", qty: 1, unit: "مورد", unitPrice: netAmount, total: netAmount }];
    const specs = {};
    (svc.specFields || []).forEach((sf) => { if (sf.key) specs[sf.key] = ""; });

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
      expertUid: exp ? (exp.uid || "") : "",
      expertName: exp ? exp.name : "",
      projectAddress: document.getElementById("mcAddress").value.trim(),
      description: document.getElementById("mcDesc").value.trim(),
      specs,
      instrumentIds: [],
      testResults: (svc.tests || []).map((t) => ({
        key: t.key || t.label,
        label: t.label,
        unit: t.unit || "",
        minLimit: t.minLimit || t.defaultLimit || "",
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

export function showEditCaseInvoiceModal(caseItem, state, actions, backCb = null) {
  const { workspace } = state;
  let items = Array.isArray(caseItem.lineItems) && caseItem.lineItems.length
    ? JSON.parse(JSON.stringify(caseItem.lineItems))
    : [{ title: caseItem.serviceName || "خدمات بازرسی", description: caseItem.serviceName || "", qty: 1, unit: "مورد", unitPrice: Number(caseItem.netAmount) || 0, total: Number(caseItem.netAmount) || 0 }];
  let discount = Number(caseItem.discount) || 0;
  let applyVat = (Number(caseItem.vatAmount) || 0) > 0 || !caseItem.contractId;
  const vatRate = Number(workspace?.vatPercent ?? 10);

  const renderInv = () => {
    const subTotal = items.reduce((s, it) => s + Math.round((Number(it.qty) || 1) * (Number(it.unitPrice) || 0)), 0);
    const netAmount = Math.max(0, subTotal - Math.max(0, discount));
    const vatAmount = applyVat ? Math.round((netAmount * vatRate) / 100) : 0;
    const grandTotal = netAmount + vatAmount;

    openModal(
      `ویرایش فاکتور / ردیف‌های پرونده ${caseItem.caseNo}`,
      `
        <div class="section-header" style="margin-bottom:8px;">
          <strong>ردیف‌های خدمات و تعرفه‌ها</strong>
          <button type="button" class="btn btn-outline btn-sm" id="ciAddRow">+ ردیف جدید</button>
        </div>
        <div class="table-wrap" style="margin-bottom:10px;">
          <table>
            <thead><tr><th>شرح خدمت</th><th>تعداد</th><th>واحد</th><th>فی (ریال)</th><th>جمع</th><th></th></tr></thead>
            <tbody>
              ${items.map((it, i) => {
                const lineTot = Math.round((Number(it.qty) || 1) * (Number(it.unitPrice) || 0));
                return `
                  <tr>
                    <td><input class="input ci-desc" data-idx="${i}" value="${escHtml(it.description || it.title || "")}" /></td>
                    <td><input class="input input-ltr ci-qty" data-idx="${i}" style="width:70px;" value="${escHtml(it.qty || 1)}" /></td>
                    <td><input class="input ci-unit" data-idx="${i}" style="width:76px;" value="${escHtml(it.unit || "مورد")}" /></td>
                    <td><input class="input input-ltr ci-price" data-idx="${i}" style="width:120px;" value="${escHtml(it.unitPrice || 0)}" /></td>
                    <td><strong>${formatRial(lineTot, "")}</strong></td>
                    <td><button type="button" class="btn btn-outline btn-sm ci-del" data-idx="${i}" style="color:var(--crimson);">✕</button></td>
                  </tr>
                `;
              }).join("")}
            </tbody>
          </table>
        </div>
        <div class="grid-3">
          <div class="field"><label>تخفیف (ریال)</label><input class="input input-ltr" id="ciDiscount" value="${escHtml(discount)}" /></div>
          <div class="field"><label>شماره سفارش (PO)</label><input class="input input-ltr" id="ciPo" value="${escHtml(caseItem.poNumber || "")}" /></div>
          <div class="field"><label>اعتبار پیش‌فاکتور</label><input class="input input-ltr" id="ciPfUntil" value="${escHtml(caseItem.pfUntilShamsi || "")}" /></div>
          <div class="field"><label>تاریخ صدور فاکتور</label><input class="input input-ltr" id="ciInvDate" value="${escHtml(caseItem.invoiceDateShamsi || "")}" /></div>
          <div class="field"><label>سررسید پرداخت</label><input class="input input-ltr" id="ciInvDue" value="${escHtml(caseItem.invoiceDueShamsi || "")}" /></div>
          <div class="field" style="justify-content:center;">
            <label style="display:flex;align-items:center;gap:6px;margin-top:16px;">
              <input type="checkbox" id="ciVatChk" ${applyVat ? "checked" : ""} /> اعمال ${toPersianDigits(vatRate)}٪ ارزش افزوده
            </label>
          </div>
        </div>
        <div class="grid-2">
          <div class="field"><label>شرایط پرداخت</label><input class="input" id="ciTerms" value="${escHtml(caseItem.paymentTerms || "")}" /></div>
          <div class="field"><label>توضیحات مالی</label><input class="input" id="ciFinNote" value="${escHtml(caseItem.financialNote || "")}" /></div>
        </div>
        <div class="alert alert-blue">
          جمع ناخالص: <strong>${formatRial(subTotal)}</strong> • خالص پس از تخفیف: <strong>${formatRial(netAmount)}</strong> • مالیات: <strong>${formatRial(vatAmount)}</strong> • جمع کل: <strong>${formatRial(grandTotal)}</strong>
        </div>
      `,
      `
        <button class="btn btn-outline" id="ciCancel">انصراف</button>
        <button class="btn btn-primary" id="ciSave">ذخیره ردیف‌ها و مبالغ</button>
      `,
      true
    );

    const syncRows = () => {
      items = items.map((it, i) => {
        const desc = document.querySelector(`.ci-desc[data-idx="${i}"]`)?.value ?? it.description;
        const qty = Math.max(0.01, parseNum(document.querySelector(`.ci-qty[data-idx="${i}"]`)?.value, 1));
        const unit = document.querySelector(`.ci-unit[data-idx="${i}"]`)?.value || "مورد";
        const unitPrice = Math.max(0, parseNum(document.querySelector(`.ci-price[data-idx="${i}"]`)?.value, 0));
        return { title: desc, description: desc, qty, unit, unitPrice, total: Math.round(qty * unitPrice) };
      });
      discount = Math.max(0, parseNum(document.getElementById("ciDiscount")?.value, 0));
      applyVat = !!document.getElementById("ciVatChk")?.checked;
    };

    document.getElementById("ciAddRow").onclick = () => {
      syncRows();
      items.push({ title: "خدمت تکمیلی", description: "خدمت تکمیلی", qty: 1, unit: "مورد", unitPrice: 0, total: 0 });
      renderInv();
    };
    document.querySelectorAll(".ci-del").forEach((b) => {
      b.onclick = () => {
        syncRows();
        if (items.length <= 1) return actions.toast("حداقل یک ردیف الزامی است.");
        items.splice(Number(b.dataset.idx), 1);
        renderInv();
      };
    });
    document.getElementById("ciVatChk").onchange = () => { syncRows(); renderInv(); };
    document.getElementById("ciDiscount").onchange = () => { syncRows(); renderInv(); };
    document.getElementById("ciCancel").onclick = () => { if (backCb) backCb(); else closeModal(); };
    document.getElementById("ciSave").onclick = async () => {
      syncRows();
      const sTot = items.reduce((s, it) => s + (Number(it.total) || 0), 0);
      const net = Math.max(0, sTot - discount);
      const vat = applyVat ? Math.round((net * vatRate) / 100) : 0;
      const upd = {
        lineItems: items,
        subTotal: sTot,
        discount,
        netAmount: net,
        vatAmount: vat,
        poNumber: document.getElementById("ciPo").value.trim().slice(0, 120),
        pfUntilShamsi: document.getElementById("ciPfUntil").value.trim(),
        invoiceDateShamsi: document.getElementById("ciInvDate").value.trim(),
        invoiceDueShamsi: document.getElementById("ciInvDue").value.trim(),
        paymentTerms: document.getElementById("ciTerms").value.trim().slice(0, 300),
        financialNote: document.getElementById("ciFinNote").value.trim().slice(0, 1000)
      };
      await actions.updateCaseFinance(caseItem.id, upd);
      Object.assign(caseItem, upd);
      if (backCb) backCb(); else closeModal();
    };
  };

  renderInv();
}

function showRecordPaymentModal({ title, maxDue, history = [], onConfirm, onBack }) {
  openModal(
    title,
    `
      <div class="grid-3">
        <div class="field"><label>مبلغ دریافتی (ریال) *</label><input class="input input-ltr" id="rpAmt" value="${Math.round(maxDue)}" /></div>
        <div class="field"><label>روش پرداخت</label>
          <select class="select" id="rpMethod">
            <option value="حواله بانکی">حواله بانکی / شبا</option>
            <option value="کارت‌خوان">کارت‌خوان (POS)</option>
            <option value="چک">چک</option>
            <option value="نقد">نقد / صندوق</option>
          </select>
        </div>
        <div class="field"><label>شماره پیگیری / ارجاع</label><input class="input input-ltr" id="rpRef" placeholder="اختیاری" /></div>
      </div>
      ${history.length ? `
        <div class="table-wrap" style="margin-top:8px;">
          <table>
            <thead><tr><th>تاریخ</th><th>روش</th><th>شماره پیگیری</th><th>مبلغ</th></tr></thead>
            <tbody>
              ${history.map((p) => `<tr><td>${toPersianDigits(p.dateShamsi || "")}</td><td>${escHtml(p.method || "")}</td><td>${escHtml(p.refNo || "-")}</td><td>${formatRial(p.amount)}</td></tr>`).join("")}
            </tbody>
          </table>
        </div>
      ` : ""}
    `,
    `<button class="btn btn-outline" id="rpCancel">بازگشت</button><button class="btn btn-emerald" id="rpSave">ثبت دریافت و سند بانکی</button>`
  );
  document.getElementById("rpCancel").onclick = () => { if (onBack) onBack(); else closeModal(); };
  document.getElementById("rpSave").onclick = async () => {
    const amt = parseNum(document.getElementById("rpAmt").value, 0);
    if (amt <= 0) return;
    await onConfirm(amt, document.getElementById("rpMethod").value, document.getElementById("rpRef").value.trim());
    if (onBack) onBack(); else closeModal();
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
          minLimit: t.minLimit || t.defaultLimit || "",
          maxLimit: t.maxLimit || "",
          value: "",
          status: "",
          note: ""
        }));
    const sections = template?.sections || [];
    const specDefs = template?.specFields || [];
    const specsObj = caseItem.specs || {};
    const selectedInstSet = new Set(Array.isArray(caseItem.instrumentIds) ? caseItem.instrumentIds : []);
    const labInstruments = (equipment || []).filter((e) => e.equipmentKind === "LAB_INSTRUMENT");

    const tabsBar = perm.canEditCaseFinance
      ? `
        <div class="chips-row">
          <button class="chip ${activeTab === "FIELD" ? "active" : ""}" id="tabFieldBtn">۱. بازرسی میدانی، عکس و امضا</button>
          <button class="chip ${activeTab === "FINANCE" ? "active" : ""}" id="tabFinBtn">۲. مالی، چاپ PDF، اعزام و پیمان</button>
        </div>
      `
      : `<div class="alert alert-blue">حالت دسترسی بازرس: ثبت اطلاعات بازرسی میدانی، عکس واترمارک‌دار، مشخصات فنی و امضا</div>`;

    const fieldHtml = `
      <div class="grid-3">
        <div class="field"><label>تاریخ بازدید میدانی</label><input class="input input-ltr" id="cfVisitDate" value="${escHtml(caseItem.visitDateShamsi || todayShamsi())}" /></div>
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
            ${(equipment || []).map((eq) => `<option value="${escHtml(eq.id)}" ${eq.id === caseItem.equipmentId ? "selected" : ""}>${escHtml(eq.name)} (${escHtml(eq.qrCode)})</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>ساعت کار میدانی</label><input class="input input-ltr" id="cfHours" value="${escHtml(caseItem.hoursWorked || 4)}" /></div>
      </div>

      ${labInstruments.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:6px;font-size:0.86rem;">تجهیزات کالیبره مورداستفاده در این بازرسی:</strong>
          <div class="chips-row" style="margin-bottom:0;">
            ${labInstruments.map((inst) => `
              <label class="chip" style="display:inline-flex;align-items:center;gap:6px;">
                <input type="checkbox" class="cf-inst-chk" value="${escHtml(inst.id)}" ${selectedInstSet.has(inst.id) ? "checked" : ""} />
                ${escHtml(inst.name)} (${escHtml(inst.qrCode)})
              </label>
            `).join("")}
          </div>
        </div>
      ` : ""}

      ${specDefs.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:8px;">مشخصات فنی سیستم / تجهیز مورد ارزیابی</strong>
          <div class="grid-2">
            ${specDefs.map((sf) => `
              <div class="field" style="margin-bottom:6px;">
                <label>${escHtml(sf.label)}</label>
                <input class="input cf-spec-val" data-spec-key="${escHtml(sf.key)}" value="${escHtml(specsObj[sf.key] || "")}" />
              </div>
            `).join("")}
          </div>
        </div>
      ` : ""}

      ${tests.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:8px;">اندازه‌گیری‌ها و تست‌های فنی (${toPersianDigits(tests.length)})</strong>
          ${tests.map((t, idx) => `
            <div class="grid-3" style="border-bottom:1px solid var(--border);padding-bottom:8px;margin-bottom:8px;">
              <div>
                <strong style="font-size:0.86rem;">${escHtml(t.label)}</strong>
                <div class="muted" style="font-size:0.76rem;">حد مجاز: ${escHtml(t.minLimit || t.limit || "-")} تا ${escHtml(t.maxLimit || "-")} ${escHtml(t.unit || "")}</div>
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
                const ans = (caseItem.checklistAnswers || {})[it.key || it.code] || "";
                const k = it.key || it.code;
                return `
                  <div class="list-row" style="padding:6px 0;border-bottom:1px dashed var(--border);">
                    <span style="font-size:0.85rem;flex:1;">${escHtml(it.text)}</span>
                    <select class="select cf-chk-ans" data-key="${escHtml(k)}" style="width:140px;min-height:36px;">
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

      <div class="field"><label>توضیحات فنی کارشناس</label><textarea class="textarea" id="cfNote">${escHtml(caseItem.inspectorNote || "")}</textarea></div>

      <div class="card" style="background:var(--surface-alt);">
        <div class="section-header" style="margin-bottom:8px;">
          <strong>عکس‌های واترمارک‌دار پرونده (${toPersianDigits(photos.length)})</strong>
          <label class="btn btn-outline btn-sm" style="cursor:pointer;">
            + افزودن عکس / دوربین
            <input type="file" accept="image/*" capture="environment" id="cfPhotoInput" style="display:none;" />
          </label>
        </div>
        <div class="photo-grid" id="cfPhotoGrid">
          ${photos.map((ph) => {
            const canDelPh = perm.isAdmin || ph.createdByUid === state.uid;
            return `
              <div class="photo-card">
                <img src="data:image/jpeg;base64,${escHtml(ph.thumbnailBase64)}" alt="${escHtml(ph.caption)}" />
                <div class="photo-meta">
                  <div style="display:flex;gap:4px;align-items:center;margin-bottom:4px;">
                    <input class="input cf-ph-cap" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;font-size:0.78rem;padding:4px 6px;" value="${escHtml(ph.caption || "مستندات")}" />
                    <button type="button" class="btn btn-outline btn-sm cf-ph-save" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;padding:2px 8px;">ثبت</button>
                    ${canDelPh ? `<button type="button" class="btn btn-outline btn-sm cf-ph-del" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;padding:2px 8px;color:var(--crimson);">✕</button>` : ""}
                  </div>
                  <div class="muted">${toPersianDigits(ph.capturedAtShamsi || "")}</div>
                </div>
              </div>
            `;
          }).join("") || `<div class="muted">عکسی ثبت نشده است.</div>`}
        </div>
      </div>

      <div class="grid-2" style="margin-bottom:10px;">
        <div>
          <div class="list-row" style="margin-bottom:6px;"><strong style="font-size:0.86rem;">امضای دیجیتال کارشناس / بازرس</strong><button class="btn btn-outline btn-sm" type="button" id="clearInspSig">پاک کردن</button></div>
          <div class="sig-box"><canvas class="sig-canvas" id="inspSigCanvas"></canvas></div>
        </div>
        <div>
          <div class="list-row" style="margin-bottom:6px;"><strong style="font-size:0.86rem;">امضای دیجیتال نماینده کارفرما</strong><button class="btn btn-outline btn-sm" type="button" id="clearClientSig">پاک کردن</button></div>
          <div class="sig-box"><canvas class="sig-canvas" id="clientSigCanvas"></canvas></div>
        </div>
      </div>

      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button type="button" class="btn btn-outline btn-sm" id="cfPrintFieldRepBtn">چاپ گزارش فنی A4</button>
        ${perm.isFinance ? `<button type="button" class="btn btn-outline btn-sm" id="cfSealFieldRepBtn">تنظیم محل مهر گزارش</button>` : ""}
        <button type="button" class="btn btn-outline btn-sm" id="cfQuickNcBtn">+ ثبت عدم انطباق (NC)</button>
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
          <strong>عملیات مالی، اعزام، پیمان و صدور مستندات</strong>
          <button type="button" class="btn btn-outline btn-sm" id="cfEditInvBtn">ویرایش ردیف‌ها و مبالغ فاکتور</button>
        </div>
        <div class="grid-2">
          <div class="field">
            <label>اعزام / تغییر کارشناس</label>
            <div style="display:flex;gap:6px;">
              <select class="select" id="cfAssignExpert">
                <option value="">-- انتخاب بازرس --</option>
                ${(staff || []).filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}" ${s.id === caseItem.expertId ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
              </select>
              <button class="btn btn-outline btn-sm" id="cfDispatchBtn">اعزام</button>
            </div>
          </div>
          <div class="field">
            <label>اتصال / تغییر وضعیت پیمان (ستاد)</label>
            <div style="display:flex;gap:6px;">
              <select class="select" id="cfLinkContract">
                <option value="">حالت عادی (بدون پیمان)</option>
                ${(contracts || []).map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === caseItem.contractId ? "selected" : ""}>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
              </select>
              <button class="btn btn-outline btn-sm" id="cfSaveContractLink">اعمال</button>
            </div>
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
          ${Number(caseItem.stage) === 0 ? `<button class="btn btn-primary" id="cfConfirmInvBtn">تأیید پیش‌فاکتور و ثبت سند فروش</button>` : ""}
          ${balance > 0 && Number(caseItem.stage) >= 1 ? `<button class="btn btn-emerald" id="cfRecordPayBtn">ثبت دریافت وجه</button>` : ""}
          ${Number(caseItem.stage) >= 3 ? `<button class="btn btn-amber" id="cfIssueCertBtn">صدور گواهینامه آنلاین QR</button>` : ""}
          ${Number(caseItem.stage) >= 4 ? `<button class="btn btn-outline" id="cfRenewBtn">تمدید سالانه پرونده</button>` : ""}
          <button class="btn btn-outline" id="cfQuickNcBtn2">+ عدم انطباق (NC)</button>
        </div>

        <div class="chips-row" style="margin-top:12px;margin-bottom:0;">
          <button type="button" class="btn btn-primary btn-sm" id="cfPrintInvBtn">چاپ پیش‌فاکتور / فاکتور</button>
          <button type="button" class="btn btn-outline btn-sm" id="cfSealInvBtn">محل مهر فاکتور</button>
          <button type="button" class="btn btn-outline btn-sm" id="cfPrintCtrBtn">چاپ قرارداد خدمات</button>
          <button type="button" class="btn btn-outline btn-sm" id="cfSealCtrBtn">محل مهر قرارداد</button>
          <button type="button" class="btn btn-outline btn-sm" id="cfPrintBtn">چاپ گزارش فنی QR</button>
          ${perm.isAdmin ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" id="cfDelCaseBtn">حذف پرونده</button>` : ""}
        </div>

        ${caseItem.trackingCode ? `<div class="alert alert-emerald" style="margin-top:10px;">کد رهگیری گواهینامه آنلاین: <strong style="direction:ltr;">${escHtml(caseItem.trackingCode)}</strong> • اعتبار تا ${toPersianDigits(caseItem.validUntilShamsi || "-")}</div>` : ""}
      </div>
    `;

    openModal(
      `پرونده ${caseItem.caseNo} — ${caseItem.clientName}`,
      `${tabsBar}${activeTab === "FIELD" ? fieldHtml : financeHtml}`,
      activeTab === "FIELD"
        ? `<button class="btn btn-outline" id="cfClose">بستن</button><button class="btn btn-primary" id="cfSaveField">ذخیره اطلاعات بازرسی میدانی</button>`
        : `<button class="btn btn-outline" id="cfClose">بستن</button>`,
      true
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
          (pos) => { document.getElementById("cfGps").value = `${pos.coords.latitude.toFixed(5)},${pos.coords.longitude.toFixed(5)}`; },
          () => actions.toast("دسترسی موقعیت مکانی داده نشد.")
        );
      };

      document.querySelectorAll(".cf-test-val").forEach((inp) => {
        inp.addEventListener("input", () => {
          const i = Number(inp.dataset.idx);
          const t = tests[i];
          const autoSt = evaluateTestValue(inp.value, t.minLimit || t.limit, t.maxLimit);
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

      document.querySelectorAll(".cf-ph-save").forEach((b) => {
        b.onclick = async () => {
          const phId = b.dataset.phId;
          const cap = document.querySelector(`.cf-ph-cap[data-ph-id="${phId}"]`)?.value?.trim() || "";
          await actions.updateCasePhotoCaption(caseItem.id, phId, cap);
          photos = await actions.loadCasePhotos(caseItem.id);
          renderModal();
        };
      });
      document.querySelectorAll(".cf-ph-del").forEach((b) => {
        b.onclick = async () => {
          await actions.deleteCasePhoto(caseItem.id, b.dataset.phId);
          photos = await actions.loadCasePhotos(caseItem.id);
          renderModal();
        };
      });

      document.getElementById("cfPrintFieldRepBtn").onclick = () => {
        printCaseInspectionReport(caseItem, photos, state, actions, () => renderModal());
      };
      const sealFieldRepBtn = document.getElementById("cfSealFieldRepBtn");
      if (sealFieldRepBtn) {
        sealFieldRepBtn.onclick = () => showSealLayoutStudioModal(state, actions, "INSPECTION_REPORT", () => renderModal());
      }
      document.getElementById("cfQuickNcBtn").onclick = () => showCreateNcModal(state, actions, caseItem);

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
        const specsUpdated = { ...(caseItem.specs || {}) };
        document.querySelectorAll(".cf-spec-val").forEach((inp) => {
          specsUpdated[inp.dataset.specKey] = inp.value.trim();
        });
        const instrumentIds = Array.from(document.querySelectorAll(".cf-inst-chk:checked")).map((c) => c.value);
        const newStage = Number(caseItem.stage) < 3 ? 3 : Number(caseItem.stage);
        const payload = {
          stage: newStage,
          visitDateShamsi: document.getElementById("cfVisitDate").value.trim() || todayShamsi(),
          gpsCoords: document.getElementById("cfGps").value.trim(),
          equipmentId: document.getElementById("cfEquipId").value,
          instrumentIds,
          specs: specsUpdated,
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
      document.getElementById("cfEditInvBtn").onclick = () => showEditCaseInvoiceModal(caseItem, state, actions, () => renderModal());

      document.getElementById("cfDispatchBtn").onclick = async () => {
        const expId = document.getElementById("cfAssignExpert").value;
        const exp = (staff || []).find((s) => s.id === expId);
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
        const ct = (contracts || []).find((x) => x.id === ctId);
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
        payBtn.onclick = () => {
          showRecordPaymentModal({
            title: `ثبت دریافت وجه پرونده ${caseItem.caseNo}`,
            maxDue: balance,
            history: caseItem.payments || [],
            onConfirm: async (amt, method, refNo) => {
              await actions.recordCasePayment(caseItem, amt, method, refNo);
              caseItem.paidAmount = (Number(caseItem.paidAmount) || 0) + amt;
              caseItem.payments = [...(caseItem.payments || []), { amount: amt, dateShamsi: todayShamsi(), method, refNo }];
            },
            onBack: renderModal
          });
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

      const renewBtn = document.getElementById("cfRenewBtn");
      if (renewBtn) {
        renewBtn.onclick = async () => {
          await actions.renewCase(caseItem);
          closeModal();
        };
      }

      document.getElementById("cfQuickNcBtn2").onclick = () => showCreateNcModal(state, actions, caseItem);
      document.getElementById("cfPrintInvBtn").onclick = () => printCaseInvoice(caseItem, state, actions, renderModal);
      document.getElementById("cfSealInvBtn").onclick = () => showSealLayoutStudioModal(state, actions, "INVOICE", renderModal);
      document.getElementById("cfPrintCtrBtn").onclick = () => printCaseContract(caseItem, state, actions, renderModal);
      document.getElementById("cfSealCtrBtn").onclick = () => showSealLayoutStudioModal(state, actions, "SERVICE_CONTRACT", renderModal);
      document.getElementById("cfPrintBtn").onclick = () => printCaseInspectionReport(caseItem, photos, state, actions, renderModal);

      const delBtn = document.getElementById("cfDelCaseBtn");
      if (delBtn) {
        delBtn.onclick = async () => {
          if (!confirm(`آیا از حذف کامل پرونده ${caseItem.caseNo} اطمینان دارید؟`)) return;
          await actions.deleteCase(caseItem.id);
          closeModal();
        };
      }
    }
  };

  renderModal();
}

// ==================== CONTRACTING MODALS (FULL PARITY) ====================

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
        <div class="field"><label>کارفرما</label>
          <select class="select" id="nctClient">
            <option value="">-- انتخاب کارفرما --</option>
            ${(clients || []).map((c) => `<option value="${escHtml(c.id)}">${escHtml(c.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>حوزه خدمت پیمان</label>
          <select class="select" id="nctDomain">
            <option value="CONTRACTING">پیمانکاری و پروژه</option>
            <option value="INSPECTION">ارزیابی ایمنی و بازرسی (پیمانی/ستاد)</option>
            <option value="TRAINING">آموزش و دوره‌های ایمنی (پیمانی/ستاد)</option>
            <option value="MIXED">پیمان جامع چندبخشی</option>
          </select>
        </div>
      </div>
      <div class="grid-3">
        <div class="field"><label>نوع قرارداد</label>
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
            ${(staff || []).filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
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
    const cl = (clients || []).find((c) => c.id === clId);
    const mgrId = document.getElementById("nctMgr").value;
    const mgr = (staff || []).find((s) => s.id === mgrId);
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

function showEditContractModal(contract, state, actions, backCb) {
  const { clients, staff } = state;
  openModal(
    `ویرایش مشخصات پیمان ${contract.contractCode}`,
    `
      <div class="grid-3">
        <div class="field"><label>کد پیمان *</label><input class="input input-ltr" id="ectCode" value="${escHtml(contract.contractCode)}" /></div>
        <div class="field"><label>شماره مناقصه ستاد</label><input class="input input-ltr" id="ectSetad" value="${escHtml(contract.setadTenderNo || "")}" /></div>
        <div class="field"><label>وضعیت پیمان</label>
          <select class="select" id="ectStatus">
            <option value="DRAFT" ${contract.status === "DRAFT" ? "selected" : ""}>پیش‌نویس</option>
            <option value="ACTIVE" ${contract.status === "ACTIVE" ? "selected" : ""}>در حال اجرا</option>
            <option value="SUSPENDED" ${contract.status === "SUSPENDED" ? "selected" : ""}>تعلیق</option>
            <option value="COMPLETED" ${contract.status === "COMPLETED" ? "selected" : ""}>خاتمه‌یافته</option>
            <option value="SETTLED" ${contract.status === "SETTLED" ? "selected" : ""}>تسویه قطعی</option>
          </select>
        </div>
      </div>
      <div class="field"><label>عنوان قرارداد *</label><input class="input" id="ectTitle" value="${escHtml(contract.title)}" /></div>
      <div class="grid-2">
        <div class="field"><label>کارفرما</label>
          <select class="select" id="ectClient">
            <option value="">-- انتخاب کارفرما --</option>
            ${(clients || []).map((c) => `<option value="${escHtml(c.id)}" ${c.id === contract.clientId ? "selected" : ""}>${escHtml(c.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>سرپرست پروژه</label>
          <select class="select" id="ectMgr">
            <option value="">-- انتخاب --</option>
            ${(staff || []).filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}" ${s.id === contract.managerId ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-3">
        <div class="field"><label>مبلغ اولیه (ریال)</label><input class="input input-ltr" id="ectAmt" value="${escHtml(contract.initialAmount || 0)}" /></div>
        <div class="field"><label>ضریب فهرست‌بها</label><input class="input input-ltr" id="ectCoeff" value="${escHtml(contract.boqCoefficient || 1)}" /></div>
        <div class="field"><label>تاریخ شروع</label><input class="input input-ltr" id="ectStart" value="${escHtml(contract.startDateShamsi || "")}" /></div>
        <div class="field"><label>تاریخ پایان</label><input class="input input-ltr" id="ectEnd" value="${escHtml(contract.endDateShamsi || "")}" /></div>
        <div class="field"><label>حسن انجام کار (٪)</label><input class="input input-ltr" id="ectPerf" value="${escHtml(contract.performanceRetentionPercent ?? 10)}" /></div>
        <div class="field"><label>بیمه ماده ۳۸ (٪)</label><input class="input input-ltr" id="ectIns" value="${escHtml(contract.insuranceRetentionPercent ?? 5)}" /></div>
        <div class="field"><label>استرداد پیش‌پرداخت (٪)</label><input class="input input-ltr" id="ectPrep" value="${escHtml(contract.prepaymentPercent ?? 0)}" /></div>
        <div class="field"><label>مالیات تکلیفی (٪)</label><input class="input input-ltr" id="ectTax" value="${escHtml(contract.withholdingTaxPercent ?? 0)}" /></div>
        <div class="field"><label>ارزش افزوده (٪)</label><input class="input input-ltr" id="ectVat" value="${escHtml(contract.vatPercent ?? 10)}" /></div>
      </div>
      <div class="field"><label>آدرس سایت / محل اجرای پیمان</label><input class="input" id="ectAddr" value="${escHtml(contract.projectAddress || "")}" /></div>
    `,
    `<button class="btn btn-outline" id="ectCancel">بازگشت</button><button class="btn btn-primary" id="ectSave">ذخیره تغییرات پیمان</button>`,
    true
  );
  document.getElementById("ectCancel").onclick = backCb;
  document.getElementById("ectSave").onclick = async () => {
    const title = document.getElementById("ectTitle").value.trim();
    const code = document.getElementById("ectCode").value.trim();
    if (!title || !code) return actions.toast("کد و عنوان پیمان الزامی است.");
    const cl = (clients || []).find((c) => c.id === document.getElementById("ectClient").value);
    const mgr = (staff || []).find((s) => s.id === document.getElementById("ectMgr").value);
    const upd = {
      contractCode: code,
      title,
      status: document.getElementById("ectStatus").value,
      setadTenderNo: document.getElementById("ectSetad").value.trim(),
      clientId: cl ? cl.id : "",
      clientName: cl ? cl.name : "",
      managerId: mgr ? mgr.id : "",
      managerName: mgr ? mgr.name : "",
      initialAmount: Math.max(0, parseNum(document.getElementById("ectAmt").value, 0)),
      boqCoefficient: Math.max(0, parseNum(document.getElementById("ectCoeff").value, 1)),
      startDateShamsi: document.getElementById("ectStart").value.trim(),
      endDateShamsi: document.getElementById("ectEnd").value.trim(),
      performanceRetentionPercent: Math.max(0, Math.min(100, parseNum(document.getElementById("ectPerf").value, 10))),
      insuranceRetentionPercent: Math.max(0, Math.min(100, parseNum(document.getElementById("ectIns").value, 5))),
      prepaymentPercent: Math.max(0, Math.min(100, parseNum(document.getElementById("ectPrep").value, 0))),
      withholdingTaxPercent: Math.max(0, parseNum(document.getElementById("ectTax").value, 0)),
      vatPercent: Math.max(0, parseNum(document.getElementById("ectVat").value, 10)),
      projectAddress: document.getElementById("ectAddr").value.trim()
    };
    await actions.updateContract(contract.id, upd);
    Object.assign(contract, upd);
    backCb();
  };
}

function showCreateStatementModal(contract, prevStatements, actions, onDone) {
  const nextNo = prevStatements.reduce((m, s) => Math.max(m, Number(s.statementNo) || 0), 0) + 1;
  const boqItems = Array.isArray(contract.boqItems) ? contract.boqItems : [];

  openModal(
    `ثبت صورت‌وضعیت #${toPersianDigits(nextNo)} — پیمان ${contract.contractCode}`,
    `
      <div class="grid-3">
        <div class="field"><label>کد صورت‌وضعیت</label><input class="input input-ltr" id="nsCode" value="${escHtml(`ST-${contract.contractCode}-${nextNo}`)}" /></div>
        <div class="field"><label>تاریخ صورت‌وضعیت</label><input class="input input-ltr" id="nsDate" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>ضریب پیمان</label><input class="input input-ltr" disabled value="${escHtml(contract.boqCoefficient || 1)}" /></div>
      </div>
      ${boqItems.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:6px;">کارکرد ردیف‌های فهرست‌بها (BOQ) در این دوره:</strong>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ردیف</th><th>مقدار قرارداد</th><th>فی واحد</th><th>کارکرد این دوره</th></tr></thead>
              <tbody>
                ${boqItems.map((b, i) => `
                  <tr>
                    <td>${escHtml(b.title)}</td>
                    <td>${formatPlainNumber(b.quantity)} ${escHtml(b.unit || "")}</td>
                    <td>${formatRial(b.unitPrice, "")}</td>
                    <td><input class="input input-ltr ns-boq-qty" data-idx="${i}" style="width:90px;min-height:36px;" value="0" /></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>
        </div>
      ` : ""}
      <div class="grid-3">
        <div class="field"><label>یا مبلغ کارکرد ناخالص دستی (ریال)</label><input class="input input-ltr" id="nsManualGross" value="0" /></div>
        <div class="field"><label>تعدیل / مابه‌التفاوت (+)</label><input class="input input-ltr" id="nsAdj" value="0" /></div>
        <div class="field"><label>جریمه / کسر تأخیر (-)</label><input class="input input-ltr" id="nsPenalty" value="0" /></div>
      </div>
      <div class="alert alert-blue" id="nsPreview">خالص محاسبه‌شده پس از کسورات قانونی نمایش داده می‌شود.</div>
    `,
    `<button class="btn btn-outline" id="nsCancel">بازگشت</button><button class="btn btn-primary" id="nsSave">ثبت پیش‌نویس صورت‌وضعیت</button>`,
    true
  );

  const computeFromDom = () => {
    const boqLines = boqItems.map((b, i) => {
      const qty = Math.max(0, parseNum(document.querySelector(`.ns-boq-qty[data-idx="${i}"]`)?.value, 0));
      return { boqId: b.id || String(i), title: b.title, unit: b.unit || "واحد", unitPrice: Number(b.unitPrice) || 0, prevCumulativeQty: 0, currentPeriodQty: qty };
    });
    const manual = Math.max(0, parseNum(document.getElementById("nsManualGross").value, 0));
    const adj = parseNum(document.getElementById("nsAdj").value, 0);
    const pen = Math.max(0, parseNum(document.getElementById("nsPenalty").value, 0));
    const nums = computeProgressStatementNumbers(contract, boqLines, manual, adj, pen);
    return { boqLines: boqLines.filter((l) => l.currentPeriodQty > 0), adj, pen, nums };
  };

  const refreshPreview = () => {
    const { nums } = computeFromDom();
    document.getElementById("nsPreview").innerHTML =
      `ناخالص: <strong>${formatRial(nums.grossAmount)}</strong> • مالیات: <strong>${formatRial(nums.vatAmount)}</strong> • کسورات قانونی و سپرده: <strong>${formatRial(nums.performanceRetention + nums.insuranceRetention + nums.taxDeduction + nums.prepaymentDeduction)}</strong> • خالص قابل پرداخت: <strong>${formatRial(nums.netPayable)}</strong>`;
  };
  document.querySelectorAll(".ns-boq-qty, #nsManualGross, #nsAdj, #nsPenalty").forEach((el) => el.addEventListener("input", refreshPreview));

  document.getElementById("nsCancel").onclick = onDone;
  document.getElementById("nsSave").onclick = async () => {
    const { boqLines, adj, pen, nums } = computeFromDom();
    if (nums.grossAmount <= 0) return actions.toast("مبلغ کارکرد باید بیشتر از صفر باشد.");
    await actions.saveProgressStatement(contract, {
      statementNo: nextNo,
      statementCode: document.getElementById("nsCode").value.trim() || `ST-${contract.contractCode}-${nextNo}`,
      statementDateShamsi: document.getElementById("nsDate").value.trim() || todayShamsi(),
      boqLines,
      adjustmentAmount: adj,
      penaltyDeduction: pen,
      ...nums
    });
    onDone();
  };
}

export async function showContractDetailModal(contract, state, actions) {
  const { cases, courses, purchases, payrollRuns, journals, suppliers, perm } = state;
  let sub = await actions.loadContractSubcollections(contract.id);
  let activeTab = "PNL";

  const renderModal = () => {
    const pnl = computeContractPnl(contract, sub.statements, sub.subcontractStatements, purchases, payrollRuns, journals, cases, courses);
    const linkedCases = cases.filter((c) => c.contractId === contract.id);
    const linkedCourses = courses.filter((c) => c.contractId === contract.id);
    const boqItems = Array.isArray(contract.boqItems) ? contract.boqItems : [];
    const addenda = Array.isArray(contract.addenda) ? contract.addenda : [];
    const guarantees = Array.isArray(contract.guarantees) ? contract.guarantees : [];

    const tabsHtml = `
      <div class="list-row no-print" style="margin-bottom:8px;">
        <div class="chips-row" style="margin:0;">
          <button class="chip ${activeTab === "PNL" ? "active" : ""}" data-ct-tab="PNL">سود و زیان</button>
          <button class="chip ${activeTab === "STMT" ? "active" : ""}" data-ct-tab="STMT">صورت‌وضعیت (${toPersianDigits(sub.statements.length)})</button>
          <button class="chip ${activeTab === "BOQ" ? "active" : ""}" data-ct-tab="BOQ">فهرست‌بها و الحاقیه</button>
          <button class="chip ${activeTab === "SUB" ? "active" : ""}" data-ct-tab="SUB">پیمانکاران جزء (${toPersianDigits(sub.subcontracts.length)})</button>
          <button class="chip ${activeTab === "RET" ? "active" : ""}" data-ct-tab="RET">سپرده‌ها و تضامین</button>
          <button class="chip ${activeTab === "OPS" ? "active" : ""}" data-ct-tab="OPS">بازرسی و آموزش</button>
          <button class="chip ${activeTab === "LOGS" ? "active" : ""}" data-ct-tab="LOGS">گزارش روزانه (${toPersianDigits(sub.dailyLogs.length)})</button>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          <button type="button" class="btn btn-outline btn-sm" id="ctEditBtn">ویرایش پیمان</button>
          <button type="button" class="btn btn-outline btn-sm" id="ctPrintContractBtn">چاپ قرارداد</button>
          ${perm.isFinance ? `<button type="button" class="btn btn-outline btn-sm" id="ctSealStmtBtn">محل مهر</button>` : ""}
        </div>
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
          <div class="list-row"><span>هزینه پیمانکاران جزء:</span><strong>${formatRial(pnl.subcontractCosts)}</strong></div>
          <div class="list-row"><span>خریدها و هزینه مستقیم:</span><strong>${formatRial(pnl.linkedPurchaseCosts + pnl.directContractExpenses)}</strong></div>
          <div class="list-row"><span>پرونده‌های بازرسی / دوره‌های مرتبط:</span><strong>${formatRial(pnl.linkedCasesCosts + pnl.linkedCoursesCosts)}</strong></div>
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
                  <div class="muted">${toPersianDigits(st.statementDateShamsi)} • ناخالص: ${formatRial(st.grossAmount)} • خالص پرداختی: ${formatRial(st.netPayable)}</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
                  <span class="badge ${st.status === "APPROVED" ? "badge-emerald" : "badge-amber"}">${st.status === "APPROVED" ? "تأیید و سند خورده" : "پیش‌نویس"}</span>
                  <button class="btn btn-outline btn-sm" data-print-stmt="${escHtml(st.id)}">چاپ PDF</button>
                  ${perm.canApproveStatements && st.status !== "APPROVED" ? `<button class="btn btn-emerald btn-sm" data-approve-stmt="${escHtml(st.id)}">تأیید و ثبت سند</button>` : ""}
                  ${perm.canApproveStatements && st.status === "APPROVED" && due > 0 ? `<button class="btn btn-primary btn-sm" data-pay-stmt="${escHtml(st.id)}" data-due="${due}">دریافت وجه</button>` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("") || `<div class="muted">صورت‌وضعیتی ثبت نشده است.</div>`}
      `;
    } else if (activeTab === "BOQ") {
      body = `
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>ردیف‌های فهرست‌بها / برآورد مقادیر (BOQ)</strong>
            <button type="button" class="btn btn-primary btn-sm" id="ctAddBoqBtn">+ ردیف BOQ</button>
          </div>
          ${boqItems.length === 0 ? `<div class="muted">ردیف فهرست‌بهایی ثبت نشده است.</div>` : `
            <div class="table-wrap">
              <table>
                <thead><tr><th>کد</th><th>شرح عملیات</th><th>مقدار</th><th>واحد</th><th>بهای واحد</th><th></th></tr></thead>
                <tbody>
                  ${boqItems.map((b, i) => `
                    <tr>
                      <td>${escHtml(b.code || "-")}</td>
                      <td>${escHtml(b.title)}</td>
                      <td>${formatPlainNumber(b.quantity)}</td>
                      <td>${escHtml(b.unit || "واحد")}</td>
                      <td>${formatRial(b.unitPrice, "")}</td>
                      <td><button type="button" class="btn btn-outline btn-sm ct-del-boq" data-idx="${i}" style="color:var(--crimson);">✕</button></td>
                    </tr>
                  `).join("")}
                </tbody>
              </table>
            </div>
          `}
        </div>
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>الحاقیه‌ها و تغییرات مبلغ پیمان (${toPersianDigits(addenda.length)})</strong>
            <button type="button" class="btn btn-outline btn-sm" id="ctAddAddendumBtn">+ ثبت الحاقیه</button>
          </div>
          ${addenda.map((a, i) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <div><strong>${escHtml(a.title)}</strong> <span class="muted">(${toPersianDigits(a.dateShamsi || "")})</span></div>
              <div style="display:flex;gap:8px;align-items:center;">
                <strong>${formatRial(a.amountDelta)}</strong>
                <button type="button" class="btn btn-outline btn-sm ct-del-add" data-idx="${i}" style="color:var(--crimson);">✕</button>
              </div>
            </div>
          `).join("") || `<div class="muted">الحاقیه‌ای ثبت نشده است.</div>`}
        </div>
      `;
    } else if (activeTab === "SUB") {
      body = `
        <div class="section-header">
          <strong>قراردادها و کارکرد پیمانکاران جزء</strong>
          <button class="btn btn-primary btn-sm" id="ctAddSubBtn">+ قرارداد پیمانکار جزء</button>
        </div>
        ${sub.subcontracts.map((sc) => {
          const scStmts = sub.subcontractStatements.filter((ss) => ss.subcontractId === sc.id);
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(sc.scopeTitle)} — ${escHtml(sc.supplierName)}</strong>
                  <div class="muted">مبلغ پیمان جزء: ${formatRial(sc.contractAmount)} • حسن انجام کار: ${toPersianDigits(sc.retentionPercent || 10)}٪</div>
                </div>
                ${perm.isFinance ? `<button class="btn btn-outline btn-sm" data-add-sub-stmt="${escHtml(sc.id)}">+ ثبت کارکرد پیمانکار</button>` : ""}
              </div>
              ${scStmts.map((ss) => {
                const sDue = Math.max(0, (Number(ss.netPayable) || 0) - (Number(ss.paidAmount) || 0));
                return `
                  <div class="list-row" style="background:var(--surface-alt);padding:8px 10px;border-radius:10px;margin-top:4px;">
                    <span>کارکرد #${toPersianDigits(ss.statementNo)} (${toPersianDigits(ss.dateShamsi)}) — خالص: <strong>${formatRial(ss.netPayable)}</strong> • مانده: ${formatRial(sDue)}</span>
                    ${perm.isFinance && sDue > 0 ? `<button class="btn btn-emerald btn-sm" data-pay-sub-stmt="${escHtml(ss.id)}" data-due="${sDue}">پرداخت بانکی</button>` : `<span class="badge badge-emerald">تسویه ✓</span>`}
                  </div>
                `;
              }).join("")}
            </div>
          `;
        }).join("") || `<div class="muted">پیمانکار جزئی برای این پروژه ثبت نشده است.</div>`}
      `;
    } else if (activeTab === "RET") {
      const approvedStmts = sub.statements.filter((s) => s.status === "APPROVED");
      body = `
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>سپرده‌های کسرشده نزد کارفرما و آزادسازی</strong>
          </div>
          ${approvedStmts.map((st) => `
            <div class="list-card">
              <div class="list-row">
                <strong>صورت‌وضعیت #${toPersianDigits(st.statementNo)} (${escHtml(st.statementCode)})</strong>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  ${(Number(st.performanceRetention) || 0) > 0 ? (
                    st.performanceRetentionReleased
                      ? `<span class="badge badge-emerald">حسن انجام کار آزاد شد ✓</span>`
                      : (perm.isFinance ? `<button class="btn btn-outline btn-sm" data-rel-perf="${escHtml(st.id)}">آزادسازی حسن انجام کار (${formatRial(st.performanceRetention)})</button>` : `<span class="badge badge-amber">حسن انجام کار: ${formatRial(st.performanceRetention)}</span>`)
                  ) : ""}
                  ${(Number(st.insuranceRetention) || 0) > 0 ? (
                    st.insuranceRetentionReleased
                      ? `<span class="badge badge-emerald">بیمه ۳۸ آزاد شد ✓</span>`
                      : (perm.isFinance ? `<button class="btn btn-primary btn-sm" data-rel-ins="${escHtml(st.id)}">آزادسازی بیمه ۳۸ (${formatRial(st.insuranceRetention)})</button>` : `<span class="badge badge-amber">بیمه ۳۸: ${formatRial(st.insuranceRetention)}</span>`)
                  ) : ""}
                </div>
              </div>
            </div>
          `).join("") || `<div class="muted">صورت‌وضعیت تأییدشده‌ای با سپرده وجود ندارد.</div>`}
        </div>
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>ضمانت‌نامه‌های بانکی پیمان (${toPersianDigits(guarantees.length)})</strong>
            <button class="btn btn-outline btn-sm" id="ctAddGuarBtn">+ ضمانت‌نامه بانکی</button>
          </div>
          ${guarantees.map((g, i) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <div><strong>${escHtml(g.typeLabel || g.type)}</strong> — بانک ${escHtml(g.bankName || "-")} • مبلغ: ${formatRial(g.amount)} • سررسید: ${toPersianDigits(g.expiryDateShamsi || "-")}</div>
              <button class="btn btn-outline btn-sm ct-del-guar" data-idx="${i}" style="color:var(--crimson);">✕</button>
            </div>
          `).join("") || `<div class="muted">ضمانت‌نامه‌ای ثبت نشده است.</div>`}
        </div>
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
              <div style="display:flex;gap:6px;align-items:center;">
                <span class="badge badge-teal">نیرو: ${toPersianDigits(lg.manpowerCount || 0)} نفر</span>
                <button class="btn btn-outline btn-sm" data-log-nc="${escHtml(lg.id)}">ارسال به NC</button>
                ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-log="${escHtml(lg.id)}">✕</button>` : ""}
              </div>
            </div>
            <div class="muted">${escHtml(lg.workSummary)}</div>
            ${lg.safetyNotes ? `<div style="font-size:0.8rem;color:var(--amber);">نکات ایمنی HSE: ${escHtml(lg.safetyNotes)}</div>` : ""}
          </div>
        `).join("") || `<div class="muted">گزارش روزانه‌ای ثبت نشده است.</div>`}
      `;
    }

    openModal(`پیمان ${contract.contractCode} — ${contract.title}`, `${tabsHtml}${body}`, `<button class="btn btn-outline" id="ctClose">بستن</button>`, true);
    document.getElementById("ctClose").onclick = closeModal;
    document.getElementById("ctEditBtn").onclick = () => showEditContractModal(contract, state, actions, renderModal);
    document.getElementById("ctPrintContractBtn").onclick = () => printContractProject(contract, state, actions, renderModal);
    const sealStmtBtn = document.getElementById("ctSealStmtBtn");
    if (sealStmtBtn) sealStmtBtn.onclick = () => showSealLayoutStudioModal(state, actions, "PROGRESS_STATEMENT", renderModal);

    document.querySelectorAll("[data-ct-tab]").forEach((btn) => {
      btn.onclick = () => { activeTab = btn.dataset.ctTab; renderModal(); };
    });

    if (activeTab === "STMT") {
      const addStmtBtn = document.getElementById("addStmtBtn");
      if (addStmtBtn) {
        addStmtBtn.onclick = () => showCreateStatementModal(contract, sub.statements, actions, async () => {
          sub = await actions.loadContractSubcollections(contract.id);
          renderModal();
        });
      }
      document.querySelectorAll("[data-print-stmt]").forEach((b) => {
        b.onclick = () => {
          const st = sub.statements.find((s) => s.id === b.dataset.printStmt);
          if (st) printProgressStatement(contract, st, state, actions, renderModal);
        };
      });
      document.querySelectorAll("[data-approve-stmt]").forEach((btn) => {
        btn.onclick = async () => {
          const stmt = sub.statements.find((s) => s.id === btn.dataset.approveStmt);
          if (stmt) {
            await actions.approveProgressStatement(contract, stmt);
            sub = await actions.loadContractSubcollections(contract.id);
            renderModal();
          }
        };
      });
      document.querySelectorAll("[data-pay-stmt]").forEach((btn) => {
        btn.onclick = () => {
          const stmt = sub.statements.find((s) => s.id === btn.dataset.payStmt);
          const due = parseNum(btn.dataset.due, 0);
          showRecordPaymentModal({
            title: `دریافت وجه صورت‌وضعیت #${stmt.statementNo}`,
            maxDue: due,
            history: stmt.payments || [],
            onConfirm: async (amt, method, refNo) => {
              await actions.recordStatementPayment(contract, stmt, amt, method, refNo);
              sub = await actions.loadContractSubcollections(contract.id);
            },
            onBack: renderModal
          });
        };
      });
    } else if (activeTab === "BOQ") {
      document.getElementById("ctAddBoqBtn").onclick = () => {
        openModal(
          "افزودن ردیف فهرست‌بها (BOQ)",
          `
            <div class="grid-2">
              <div class="field"><label>کد ردیف</label><input class="input input-ltr" id="bqCode" value="${boqItems.length + 1}" /></div>
              <div class="field"><label>واحد</label><input class="input" id="bqUnit" value="واحد" /></div>
            </div>
            <div class="field"><label>شرح عملیات *</label><input class="input" id="bqTitle" /></div>
            <div class="grid-2">
              <div class="field"><label>مقدار *</label><input class="input input-ltr" id="bqQty" value="1" /></div>
              <div class="field"><label>بهای واحد (ریال) *</label><input class="input input-ltr" id="bqPrice" value="0" /></div>
            </div>
          `,
          `<button class="btn btn-outline" id="bqCan">انصراف</button><button class="btn btn-primary" id="bqSav">افزودن به پیمان</button>`
        );
        document.getElementById("bqCan").onclick = renderModal;
        document.getElementById("bqSav").onclick = async () => {
          const title = document.getElementById("bqTitle").value.trim();
          if (!title) return;
          const nextBoq = [...boqItems, {
            id: newDocId("boq"),
            code: document.getElementById("bqCode").value.trim(),
            title,
            unit: document.getElementById("bqUnit").value.trim() || "واحد",
            quantity: Math.max(0.01, parseNum(document.getElementById("bqQty").value, 1)),
            unitPrice: Math.max(0, parseNum(document.getElementById("bqPrice").value, 0))
          }];
          await actions.updateContract(contract.id, { boqItems: nextBoq });
          contract.boqItems = nextBoq;
          renderModal();
        };
      };
      document.querySelectorAll(".ct-del-boq").forEach((b) => {
        b.onclick = async () => {
          const nextBoq = boqItems.filter((_, i) => i !== Number(b.dataset.idx));
          await actions.updateContract(contract.id, { boqItems: nextBoq });
          contract.boqItems = nextBoq;
          renderModal();
        };
      });
      document.getElementById("ctAddAddendumBtn").onclick = () => {
        openModal(
          "ثبت الحاقیه تغییر مبلغ / مدت پیمان",
          `
            <div class="grid-2">
              <div class="field"><label>عنوان الحاقیه *</label><input class="input" id="adTitle" placeholder="الحاقیه شماره ۱" /></div>
              <div class="field"><label>تاریخ الحاقیه</label><input class="input input-ltr" id="adDate" value="${escHtml(todayShamsi())}" /></div>
            </div>
            <div class="field"><label>مبلغ افزایش/کاهش (ریال، برای کاهش منفی بزنید) *</label><input class="input input-ltr" id="adDelta" value="0" /></div>
            <div class="field"><label>توضیحات</label><input class="input" id="adNote" /></div>
          `,
          `<button class="btn btn-outline" id="adCan">انصراف</button><button class="btn btn-primary" id="adSav">ثبت الحاقیه</button>`
        );
        document.getElementById("adCan").onclick = renderModal;
        document.getElementById("adSav").onclick = async () => {
          const title = document.getElementById("adTitle").value.trim();
          if (!title) return;
          const nextAdd = [...addenda, {
            id: newDocId("add"),
            title,
            dateShamsi: document.getElementById("adDate").value.trim(),
            amountDelta: parseNum(document.getElementById("adDelta").value, 0),
            note: document.getElementById("adNote").value.trim()
          }];
          await actions.updateContract(contract.id, { addenda: nextAdd });
          contract.addenda = nextAdd;
          renderModal();
        };
      };
      document.querySelectorAll(".ct-del-add").forEach((b) => {
        b.onclick = async () => {
          const nextAdd = addenda.filter((_, i) => i !== Number(b.dataset.idx));
          await actions.updateContract(contract.id, { addenda: nextAdd });
          contract.addenda = nextAdd;
          renderModal();
        };
      });
    } else if (activeTab === "SUB") {
      document.getElementById("ctAddSubBtn").onclick = () => {
        if (!(suppliers || []).length) return actions.toast("ابتدا در بخش مالی یک تأمین‌کننده / پیمانکار جزء ثبت کنید.");
        openModal(
          "ثبت قرارداد پیمانکار جزء جدید",
          `
            <div class="field"><label>تأمین‌کننده / پیمانکار جزء *</label>
              <select class="select" id="sbSup">
                ${suppliers.map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>موضوع و شرح عملیات *</label><input class="input" id="sbScope" /></div>
            <div class="grid-2">
              <div class="field"><label>مبلغ کل قرارداد جزء (ریال)</label><input class="input input-ltr" id="sbAmt" value="0" /></div>
              <div class="field"><label>سپرده حسن انجام کار (٪)</label><input class="input input-ltr" id="sbRet" value="10" /></div>
            </div>
          `,
          `<button class="btn btn-outline" id="sbCan">انصراف</button><button class="btn btn-primary" id="sbSav">ثبت پیمان جزء</button>`
        );
        document.getElementById("sbCan").onclick = renderModal;
        document.getElementById("sbSav").onclick = async () => {
          const sup = suppliers.find((s) => s.id === document.getElementById("sbSup").value);
          const scopeTitle = document.getElementById("sbScope").value.trim();
          if (!sup || !scopeTitle) return actions.toast("تأمین‌کننده و شرح عملیات الزامی است.");
          await actions.saveSubcontract(contract, {
            supplierId: sup.id,
            supplierName: sup.name,
            scopeTitle,
            contractAmount: Math.max(0, parseNum(document.getElementById("sbAmt").value, 0)),
            retentionPercent: Math.max(0, Math.min(100, parseNum(document.getElementById("sbRet").value, 10))),
            status: "ACTIVE"
          });
          sub = await actions.loadContractSubcollections(contract.id);
          renderModal();
        };
      };
      document.querySelectorAll("[data-add-sub-stmt]").forEach((b) => {
        b.onclick = () => {
          const sc = sub.subcontracts.find((x) => x.id === b.dataset.addSubStmt);
          if (!sc) return;
          openModal(
            `ثبت کارکرد پیمانکار جزء — ${sc.supplierName}`,
            `
              <div class="grid-2">
                <div class="field"><label>مبلغ ناخالص کارکرد (ریال) *</label><input class="input input-ltr" id="ssGross" value="0" /></div>
                <div class="field"><label>تاریخ</label><input class="input input-ltr" id="ssDate" value="${escHtml(todayShamsi())}" /></div>
                <div class="field"><label>سپرده حسن انجام کار (ریال)</label><input class="input input-ltr" id="ssRet" value="0" /></div>
                <div class="field"><label>سایر کسورات (ریال)</label><input class="input input-ltr" id="ssDed" value="0" /></div>
              </div>
            `,
            `<button class="btn btn-outline" id="ssCan">انصراف</button><button class="btn btn-primary" id="ssSav">ثبت و صدور سند هزینه (۵۱۵۰)</button>`
          );
          document.getElementById("ssGross").oninput = (e) => {
            const g = parseNum(e.target.value, 0);
            document.getElementById("ssRet").value = String(Math.round((g * (Number(sc.retentionPercent) || 0)) / 100));
          };
          document.getElementById("ssCan").onclick = renderModal;
          document.getElementById("ssSav").onclick = async () => {
            const gross = parseNum(document.getElementById("ssGross").value, 0);
            const ret = Math.max(0, parseNum(document.getElementById("ssRet").value, 0));
            const ded = Math.max(0, parseNum(document.getElementById("ssDed").value, 0));
            if (gross <= 0) return actions.toast("مبلغ کارکرد باید بیشتر از صفر باشد.");
            await actions.saveSubcontractStatement(contract, sc, {
              dateShamsi: document.getElementById("ssDate").value.trim() || todayShamsi(),
              statementNo: sub.subcontractStatements.filter((x) => x.subcontractId === sc.id).length + 1,
              grossAmount: gross,
              retentionAmount: ret,
              otherDeductions: ded,
              netPayable: Math.max(0, gross - ret - ded)
            });
            sub = await actions.loadContractSubcollections(contract.id);
            renderModal();
          };
        };
      });
      document.querySelectorAll("[data-pay-sub-stmt]").forEach((b) => {
        b.onclick = () => {
          const ss = sub.subcontractStatements.find((x) => x.id === b.dataset.paySubStmt);
          const due = parseNum(b.dataset.due, 0);
          showRecordPaymentModal({
            title: `پرداخت به پیمانکار جزء ${ss.supplierName}`,
            maxDue: due,
            history: ss.payments || [],
            onConfirm: async (amt, method, refNo) => {
              await actions.paySubcontractStatement(contract, ss, amt, method, refNo);
              sub = await actions.loadContractSubcollections(contract.id);
            },
            onBack: renderModal
          });
        };
      });
    } else if (activeTab === "RET") {
      document.querySelectorAll("[data-rel-perf]").forEach((b) => {
        b.onclick = async () => {
          const st = sub.statements.find((s) => s.id === b.dataset.relPerf);
          if (st) {
            await actions.releaseContractRetention(contract, st, false, "");
            sub = await actions.loadContractSubcollections(contract.id);
            renderModal();
          }
        };
      });
      document.querySelectorAll("[data-rel-ins]").forEach((b) => {
        b.onclick = () => {
          const st = sub.statements.find((s) => s.id === b.dataset.relIns);
          if (!st) return;
          openModal(
            "آزادسازی سپرده بیمه ماده ۳۸",
            `
              <div class="field"><label>شماره مفاصاحساب تأمین اجتماعی</label><input class="input input-ltr" id="mfNo" placeholder="اختیاری" /></div>
              <div class="field"><label>مبلغ آزادسازی (ریال)</label><input class="input input-ltr" id="mfAmt" value="${Math.round(Number(st.insuranceRetention) || 0)}" /></div>
            `,
            `<button class="btn btn-outline" id="mfCan">انصراف</button><button class="btn btn-primary" id="mfSav">آزادسازی و صدور سند بانک</button>`
          );
          document.getElementById("mfCan").onclick = renderModal;
          document.getElementById("mfSav").onclick = async () => {
            const amt = parseNum(document.getElementById("mfAmt").value, 0);
            if (amt <= 0) return;
            await actions.releaseContractRetention(contract, st, true, document.getElementById("mfNo").value.trim(), amt);
            sub = await actions.loadContractSubcollections(contract.id);
            renderModal();
          };
        };
      });
      document.getElementById("ctAddGuarBtn").onclick = () => {
        openModal(
          "ثبت ضمانت‌نامه بانکی پیمان",
          `
            <div class="grid-2">
              <div class="field"><label>نوع ضمانت‌نامه</label>
                <select class="select" id="grType">
                  <option value="حسن انجام تعهدات">حسن انجام تعهدات</option>
                  <option value="پیش‌پرداخت">پیش‌پرداخت</option>
                  <option value="شرکت در مناقصه">شرکت در مناقصه</option>
                </select>
              </div>
              <div class="field"><label>نام بانک صادرکننده *</label><input class="input" id="grBank" /></div>
              <div class="field"><label>مبلغ ضمانت‌نامه (ریال)</label><input class="input input-ltr" id="grAmt" value="0" /></div>
              <div class="field"><label>تاریخ سررسید (شمسی)</label><input class="input input-ltr" id="grExp" value="${escHtml(todayShamsi())}" /></div>
            </div>
          `,
          `<button class="btn btn-outline" id="grCan">انصراف</button><button class="btn btn-primary" id="grSav">ثبت ضمانت‌نامه</button>`
        );
        document.getElementById("grCan").onclick = renderModal;
        document.getElementById("grSav").onclick = async () => {
          const bankName = document.getElementById("grBank").value.trim();
          if (!bankName) return;
          const nextG = [...guarantees, {
            id: newDocId("gr"),
            typeLabel: document.getElementById("grType").value,
            bankName,
            amount: Math.max(0, parseNum(document.getElementById("grAmt").value, 0)),
            expiryDateShamsi: document.getElementById("grExp").value.trim()
          }];
          await actions.updateContract(contract.id, { guarantees: nextG });
          contract.guarantees = nextG;
          renderModal();
        };
      };
      document.querySelectorAll(".ct-del-guar").forEach((b) => {
        b.onclick = async () => {
          const nextG = guarantees.filter((_, i) => i !== Number(b.dataset.idx));
          await actions.updateContract(contract.id, { guarantees: nextG });
          contract.guarantees = nextG;
          renderModal();
        };
      });
    } else if (activeTab === "OPS") {
      const ctNewCase = document.getElementById("ctNewCase");
      if (ctNewCase) ctNewCase.onclick = () => showCreateCaseModal(state, actions, contract.id);
      const ctNewCourse = document.getElementById("ctNewCourse");
      if (ctNewCourse) ctNewCourse.onclick = () => showCreateCourseModal(state, actions, contract.id);
    } else if (activeTab === "LOGS") {
      document.getElementById("addLogBtn").onclick = () => {
        openModal(
          "ثبت گزارش روزانه کارگاه و پیشرفت فیزیکی",
          `
            <div class="grid-2">
              <div class="field"><label>تاریخ گزارش</label><input class="input input-ltr" id="dlDate" value="${escHtml(todayShamsi())}" /></div>
              <div class="field"><label>تعداد نیروی کار فعال (نفر)</label><input class="input input-ltr" id="dlMp" value="4" /></div>
            </div>
            <div class="field"><label>شرح عملیات انجام‌شده امروز *</label><textarea class="textarea" id="dlSummary"></textarea></div>
            <div class="field"><label>ملاحظات ایمنی و HSE کارگاه</label><input class="input" id="dlSafety" placeholder="اختیاری..." /></div>
          `,
          `<button class="btn btn-outline" id="dlCan">انصراف</button><button class="btn btn-primary" id="dlSav">ثبت گزارش روزانه</button>`
        );
        document.getElementById("dlCan").onclick = renderModal;
        document.getElementById("dlSav").onclick = async () => {
          const workSummary = document.getElementById("dlSummary").value.trim();
          if (!workSummary) return actions.toast("شرح عملیات الزامی است.");
          await actions.addDailySiteLog(contract, {
            dateShamsi: document.getElementById("dlDate").value.trim() || todayShamsi(),
            manpowerCount: Math.max(0, parseInt(toLatinDigits(document.getElementById("dlMp").value), 10) || 0),
            workSummary,
            safetyNotes: document.getElementById("dlSafety").value.trim()
          });
          sub = await actions.loadContractSubcollections(contract.id);
          renderModal();
        };
      };
      document.querySelectorAll("[data-log-nc]").forEach((b) => {
        b.onclick = async () => {
          const lg = sub.dailyLogs.find((x) => x.id === b.dataset.logNc);
          if (lg) await actions.escalateLogToNc(contract, lg);
        };
      });
      document.querySelectorAll("[data-del-log]").forEach((b) => {
        b.onclick = async () => {
          await actions.deleteDailyLog(contract.id, b.dataset.delLog);
          sub = await actions.loadContractSubcollections(contract.id);
          renderModal();
        };
      });
    }
  };

  renderModal();
}

// ==================== COURSES, ONLINE EXAM MANAGER & CERTIFICATES ====================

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
        <div class="field"><label>مدرس دوره</label>
          <select class="select" id="crsInst">
            <option value="">-- انتخاب مدرس --</option>
            ${(staff || []).filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>حالت اجرا (عادی / پیمانی)</label>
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
            ${(clients || []).map((c) => `<option value="${escHtml(c.id)}">${escHtml(c.name)}</option>`).join("")}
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
    const inst = (staff || []).find((s) => s.id === document.getElementById("crsInst").value);
    const cl = (clients || []).find((c) => c.id === document.getElementById("crsClient").value);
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
      examDurationMinutes: 20,
      examQuestions: [],
      courseExpenses: [],
      courseInvoices: [],
      attendees: []
    });
    closeModal();
  };
}

function showAddEditAttendeeModal(course, existingAtt, idx, clients, actions, onDone) {
  openModal(
    existingAtt ? `ویرایش فراگیر: ${existingAtt.name}` : "افزودن فراگیر جدید",
    `
      <div class="grid-2">
        <div class="field"><label>نام و نام خانوادگی *</label><input class="input" id="atName" value="${escHtml(existingAtt?.name || "")}" /></div>
        <div class="field"><label>کد ملی *</label><input class="input input-ltr" id="atNid" value="${escHtml(existingAtt?.nationalId || "")}" /></div>
        <div class="field"><label>شماره موبایل</label><input class="input input-ltr" id="atPhone" value="${escHtml(existingAtt?.phone || "")}" /></div>
        <div class="field"><label>نوع ثبت‌نام</label>
          <select class="select" id="atSponsor">
            <option value="FREELANCE" ${existingAtt?.sponsorType !== "COMPANY" ? "selected" : ""}>آزاد (شهریه فردی)</option>
            <option value="COMPANY" ${existingAtt?.sponsorType === "COMPANY" ? "selected" : ""}>معرفی‌شده از طرف شرکت / کارفرما</option>
          </select>
        </div>
        <div class="field"><label>شرکت معرف (در صورت سازمانی)</label>
          <select class="select" id="atClient">
            <option value="">-- بدون شرکت --</option>
            ${(clients || []).map((c) => `<option value="${escHtml(c.id)}" ${c.id === (existingAtt?.clientId || course.clientId) ? "selected" : ""}>${escHtml(c.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>شهریه فردی (ریال)</label><input class="input input-ltr" id="atFee" value="${escHtml(existingAtt?.tuitionFee || 0)}" /></div>
      </div>
      <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="atPaid" ${existingAtt?.feePaid ? "checked" : ""} /> شهریه تسویه شده است</label>
    `,
    `<button class="btn btn-outline" id="atCan">بازگشت</button><button class="btn btn-primary" id="atSav">ذخیره فراگیر</button>`
  );
  document.getElementById("atCan").onclick = onDone;
  document.getElementById("atSav").onclick = async () => {
    const name = document.getElementById("atName").value.trim();
    if (!name) return actions.toast("نام فراگیر الزامی است.");
    const totalSess = Math.max(1, Number(course.totalSessions) || 2);
    const cl = (clients || []).find((c) => c.id === document.getElementById("atClient").value);
    const updatedAtt = {
      ...(existingAtt || {}),
      attendeeId: existingAtt?.attendeeId || `att_${Date.now().toString(36)}`,
      name,
      nationalId: toLatinDigits(document.getElementById("atNid").value.trim()),
      phone: document.getElementById("atPhone").value.trim(),
      sponsorType: document.getElementById("atSponsor").value,
      clientId: cl ? cl.id : "",
      clientName: cl ? cl.name : "",
      attendance: Array.isArray(existingAtt?.attendance) ? existingAtt.attendance : new Array(totalSess).fill(true),
      theoryScore: existingAtt?.theoryScore ?? 0,
      practicalScore: existingAtt?.practicalScore ?? 0,
      tuitionFee: Math.max(0, parseNum(document.getElementById("atFee").value, 0)),
      feePaid: document.getElementById("atPaid").checked,
      certIssued: existingAtt?.certIssued || false,
      certNumber: existingAtt?.certNumber || "",
      issuedDate: existingAtt?.issuedDate || ""
    };
    const nextList = JSON.parse(JSON.stringify(course.attendees || []));
    if (idx >= 0) nextList[idx] = updatedAtt;
    else nextList.push(updatedAtt);
    await actions.updateCourseAttendeesFinance(course.id, nextList);
    course.attendees = nextList;
    onDone();
  };
}

export function showCourseDetailModal(course, state, actions) {
  const { perm, clients, staff, contracts, workspace } = state;
  let activeTab = "ATT";

  const renderModal = () => {
    const totalSess = Math.max(1, Number(course.totalSessions) || 2);
    const attendees = Array.isArray(course.attendees) ? JSON.parse(JSON.stringify(course.attendees)) : [];
    const questions = Array.isArray(course.examQuestions) ? JSON.parse(JSON.stringify(course.examQuestions)) : [];
    const expenses = Array.isArray(course.courseExpenses) ? JSON.parse(JSON.stringify(course.courseExpenses)) : [];
    const invoices = Array.isArray(course.courseInvoices) ? JSON.parse(JSON.stringify(course.courseInvoices)) : [];
    const examPortalBase = (workspace?.examPortalBaseUrl || "https://oysey1004-lab.github.io/pipj/").replace(/\/+$/, "");

    const topTabs = perm.canManageCourses
      ? `
        <div class="list-row no-print" style="margin-bottom:8px;">
          <div class="chips-row" style="margin:0;">
            <button class="chip ${activeTab === "ATT" ? "active" : ""}" data-crs-tab="ATT">۱. فراگیران، نمرات و گواهینامه</button>
            <button class="chip ${activeTab === "FIN" ? "active" : ""}" data-crs-tab="FIN">۲. مشخصات، هزینه‌ها و فاکتورها</button>
            <button class="chip ${activeTab === "EXAM" ? "active" : ""}" data-crs-tab="EXAM">۳. بانک سؤالات و آزمون آنلاین (${toPersianDigits(questions.length)})</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button class="btn btn-outline btn-sm" id="crsPrintRosterBtn">چاپ صورتجلسه</button>
            <button class="btn btn-outline btn-sm" id="crsSealRosterBtn">محل مهر</button>
          </div>
        </div>
      `
      : `
        <div class="list-row" style="margin-bottom:8px;">
          <div class="alert alert-blue" style="margin:0;flex:1;">دسترسی مدرس: حضور و غیاب جلسات و ثبت نمرات نظری و عملی</div>
          <button class="btn btn-outline btn-sm" id="crsPrintRosterBtn">چاپ صورتجلسه حضور</button>
        </div>
      `;

    let body = "";
    if (!perm.canManageCourses || activeTab === "ATT") {
      body = `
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
                  <th>حضور (${toPersianDigits(totalSess)} جلسه)</th>
                  <th>نظری</th>
                  <th>عملی</th>
                  ${perm.canManageCourses ? `<th>گواهینامه و عملیات</th>` : ""}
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
                      <td><strong>${escHtml(att.name)}</strong>${att.clientName ? `<div class="muted" style="font-size:0.75rem;">${escHtml(att.clientName)}</div>` : ""}</td>
                      <td style="direction:ltr;">${toPersianDigits(att.nationalId || "-")}</td>
                      <td>${checks}</td>
                      <td><input class="input input-ltr att-th" data-att="${idx}" style="width:68px;min-height:36px;" value="${escHtml(att.theoryScore ?? 0)}" /></td>
                      <td><input class="input input-ltr att-pr" data-att="${idx}" style="width:68px;min-height:36px;" value="${escHtml(att.practicalScore ?? 0)}" /></td>
                      ${perm.canManageCourses ? `
                        <td>
                          <div style="display:flex;gap:4px;flex-wrap:wrap;">
                            <button class="btn btn-outline btn-sm" data-edit-att="${idx}">ویرایش</button>
                            ${att.certIssued
                              ? `<button class="btn btn-emerald btn-sm" data-print-cert="${idx}">چاپ گواهینامه</button>`
                              : `<button class="btn btn-primary btn-sm" data-issue-cert="${idx}">صدور گواهینامه</button>`}
                            <button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-att="${idx}">✕</button>
                          </div>
                        </td>
                      ` : ""}
                    </tr>
                  `;
                }).join("")}
              </tbody>
            </table>
          </div>
        `}
      `;
    } else if (activeTab === "FIN") {
      body = `
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>مشخصات اجرایی دوره، مدرس و امضای مدرس</strong>
            <button class="btn btn-primary btn-sm" id="crsSaveMetaBtn">ذخیره مشخصات دوره</button>
          </div>
          <div class="grid-3">
            <div class="field"><label>عنوان دوره *</label><input class="input" id="cmTitle" value="${escHtml(course.title)}" /></div>
            <div class="field"><label>تاریخ برگزاری</label><input class="input input-ltr" id="cmPeriod" value="${escHtml(course.periodShamsi || "")}" /></div>
            <div class="field"><label>مکان برگزاری</label><input class="input" id="cmLoc" value="${escHtml(course.location || "")}" /></div>
            <div class="field"><label>مدت (ساعت)</label><input class="input input-ltr" id="cmHours" value="${escHtml(course.durationHours || 8)}" /></div>
            <div class="field"><label>تعداد جلسات</label><input class="input input-ltr" id="cmSess" value="${escHtml(totalSess)}" /></div>
            <div class="field"><label>حداقل نمره قبولی</label><input class="input input-ltr" id="cmMinScore" value="${escHtml(course.minPassingScore || 70)}" /></div>
            <div class="field"><label>حق‌التدریس مدرس (ریال)</label><input class="input input-ltr" id="cmInstFee" value="${escHtml(course.instructorFee || 0)}" /></div>
            <div class="field"><label>وضعیت دوره</label>
              <select class="select" id="cmStatus">
                <option value="PLANNED" ${course.status === "PLANNED" ? "selected" : ""}>برنامه‌ریزی</option>
                <option value="ONGOING" ${course.status === "ONGOING" ? "selected" : ""}>در حال برگزاری</option>
                <option value="COMPLETED" ${course.status === "COMPLETED" ? "selected" : ""}>پایان‌یافته</option>
              </select>
            </div>
            <div class="field"><label>اتصال به پیمان (ستاد)</label>
              <select class="select" id="cmContract">
                <option value="">عادی / آزاد</option>
                ${(contracts || []).map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === course.contractId ? "selected" : ""}>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
              </select>
            </div>
          </div>
          <div class="list-row" style="margin-top:6px;">
            <span class="muted">امضای مدرس: ${course.instructorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"}</span>
            <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای مدرس<input type="file" accept="image/*" id="cmUploadInstSig" style="display:none;" /></label>
          </div>
        </div>

        <div class="card">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>فاکتورهای دوره (${toPersianDigits(invoices.length)})</strong>
            <button class="btn btn-primary btn-sm" id="crsAddInvBtn">+ صدور فاکتور دوره</button>
          </div>
          ${invoices.map((inv, idx) => {
            const gTot = (Number(inv.netAmount) || 0) + (Number(inv.vatAmount) || 0);
            const due = Math.max(0, gTot - (Number(inv.paidAmount) || 0));
            return `
              <div class="list-card">
                <div class="list-row">
                  <div>
                    <strong>${escHtml(inv.invoiceNo)} — ${escHtml(inv.partyName)}</strong>
                    <div class="muted">جمع: ${formatRial(gTot)} • مانده: ${formatRial(due)}</div>
                  </div>
                  <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    <button class="btn btn-outline btn-sm" data-print-cinv="${idx}">چاپ PDF</button>
                    ${due > 0 ? `<button class="btn btn-emerald btn-sm" data-pay-cinv="${idx}" data-due="${due}">ثبت دریافت</button>` : `<span class="badge badge-emerald">تسویه ✓</span>`}
                  </div>
                </div>
              </div>
            `;
          }).join("") || `<div class="muted">فاکتوری ثبت نشده است.</div>`}
        </div>

        <div class="card">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>هزینه‌های اجرایی دوره (${toPersianDigits(expenses.length)})</strong>
            <button class="btn btn-outline btn-sm" id="crsAddExpBtn">+ افزودن هزینه دوره</button>
          </div>
          ${expenses.map((ex, idx) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <span>${escHtml(ex.title)} (${toPersianDigits(ex.dateShamsi || "")})</span>
              <div style="display:flex;gap:6px;align-items:center;">
                <strong>${formatRial(ex.amount)}</strong>
                <button class="btn btn-outline btn-sm" data-del-cexp="${idx}" style="color:var(--crimson);">✕</button>
              </div>
            </div>
          `).join("") || `<div class="muted">هزینه‌ای ثبت نشده است.</div>`}
        </div>
      `;
    } else if (activeTab === "EXAM") {
      const shareUrl = course.sharedExamToken ? `${examPortalBase}/index.html?token=${encodeURIComponent(course.sharedExamToken)}` : "";
      body = `
        <div class="card" style="background:linear-gradient(135deg,#eef4fc,#ffffff);border-color:#bfdbfe;">
          <div class="section-header" style="margin-bottom:8px;">
            <div>
              <strong>مدیریت آزمون آنلاین و لینک عمومی فراگیران</strong>
              <div class="muted">${course.sharedExamToken ? `توکن فعال آزمون: <strong style="direction:ltr;">${escHtml(course.sharedExamToken)}</strong>` : "هنوز لینک آزمون عمومی منتشر نشده است."}</div>
            </div>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              <button class="btn btn-primary btn-sm" id="exPublishBtn">${course.sharedExamToken ? "همگام‌سازی و بروزرسانی آزمون" : "انتشار آزمون آنلاین"}</button>
              ${shareUrl ? `<button class="btn btn-outline btn-sm" id="exCopyLinkBtn">کپی لینک آزمون</button>` : ""}
              ${course.sharedExamToken ? `<button class="btn btn-emerald btn-sm" id="exPullResBtn">دریافت و تصحیح نمرات آنلاین</button>` : ""}
              <button class="btn btn-outline btn-sm" id="exDesignCertBtn">طراحی قالب گواهینامه</button>
            </div>
          </div>
          <div class="grid-2" style="margin-top:6px;">
            <div class="field" style="margin:0;"><label>مدت زمان آزمون (دقیقه)</label><input class="input input-ltr" id="exDurMin" value="${escHtml(course.examDurationMinutes || 20)}" /></div>
            <div class="field" style="margin:0;"><label>توضیح کوتاه لینک</label><input class="input input-ltr" readonly value="${escHtml(shareUrl || "پس از انتشار فعال می‌شود")}" /></div>
          </div>
        </div>

        <div class="card">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>بانک سؤالات تستی (${toPersianDigits(questions.length)} سؤال)</strong>
            <button class="btn btn-primary btn-sm" id="exAddQBtn">+ افزودن سؤال تستی</button>
          </div>
          ${questions.map((q, qi) => `
            <div class="list-card">
              <div class="list-row">
                <strong>${toPersianDigits(qi + 1)}. ${escHtml(q.prompt || q.question)}</strong>
                <button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-q="${qi}">حذف</button>
              </div>
              <div class="muted" style="font-size:0.8rem;">
                ${(q.options || []).map((opt, oi) => `<span style="margin-left:10px;${oi === Number(q.correctIndex) ? "color:var(--emerald);font-weight:700;" : ""}">${oi === Number(q.correctIndex) ? "✓ " : ""}${escHtml(opt)}</span>`).join("")}
              </div>
            </div>
          `).join("") || `<div class="muted">هنوز سؤالی برای آزمون آنلاین تعریف نشده است.</div>`}
        </div>
      `;
    }

    openModal(
      `دوره ${course.courseCode} — ${course.title}`,
      `${topTabs}${body}`,
      (!perm.canManageCourses || activeTab === "ATT")
        ? `<button class="btn btn-outline" id="crsDClose">بستن</button><button class="btn btn-primary" id="crsDSave">ذخیره حضور و غیاب و نمرات</button>`
        : `<button class="btn btn-outline" id="crsDClose">بستن</button>`,
      true
    );

    document.getElementById("crsDClose").onclick = closeModal;
    document.querySelectorAll("[data-crs-tab]").forEach((b) => {
      b.onclick = () => { activeTab = b.dataset.crsTab; renderModal(); };
    });
    document.getElementById("crsPrintRosterBtn").onclick = () => printCourseRoster(course, state, actions, renderModal);
    const sealRosterBtn = document.getElementById("crsSealRosterBtn");
    if (sealRosterBtn) sealRosterBtn.onclick = () => showSealLayoutStudioModal(state, actions, "COURSE_ROSTER", renderModal);

    if (!perm.canManageCourses || activeTab === "ATT") {
      const addAttBtn = document.getElementById("addAttBtn");
      if (addAttBtn) addAttBtn.onclick = () => showAddEditAttendeeModal(course, null, -1, clients, actions, renderModal);

      document.querySelectorAll("[data-edit-att]").forEach((b) => {
        b.onclick = () => {
          const i = Number(b.dataset.editAtt);
          showAddEditAttendeeModal(course, attendees[i], i, clients, actions, renderModal);
        };
      });
      document.querySelectorAll("[data-del-att]").forEach((b) => {
        b.onclick = async () => {
          const next = attendees.filter((_, i) => i !== Number(b.dataset.delAtt));
          await actions.updateCourseAttendeesFinance(course.id, next);
          course.attendees = next;
          renderModal();
        };
      });
      document.querySelectorAll("[data-issue-cert]").forEach((b) => {
        b.onclick = async () => {
          const i = Number(b.dataset.issueCert);
          const updated = await actions.issueCourseCertificate(course, i);
          if (updated) { course.attendees = updated; renderModal(); }
        };
      });
      document.querySelectorAll("[data-print-cert]").forEach((b) => {
        b.onclick = () => printTrainingCertificate(course, attendees[Number(b.dataset.printCert)], state, actions, renderModal);
      });

      document.getElementById("crsDSave").onclick = async () => {
        document.querySelectorAll(".att-sess-chk").forEach((chk) => {
          const aIdx = Number(chk.dataset.att);
          const sIdx = Number(chk.dataset.sess);
          if (!Array.isArray(attendees[aIdx].attendance)) attendees[aIdx].attendance = new Array(totalSess).fill(false);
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
    } else if (activeTab === "FIN") {
      document.getElementById("cmUploadInstSig").onchange = async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: true, maxDim: 480 });
        await actions.updateCourseFinance(course.id, { instructorSignatureBase64: base64 });
        course.instructorSignatureBase64 = base64;
        renderModal();
      };
      document.getElementById("crsSaveMetaBtn").onclick = async () => {
        const ct = (contracts || []).find((x) => x.id === document.getElementById("cmContract").value);
        const upd = {
          title: document.getElementById("cmTitle").value.trim() || course.title,
          periodShamsi: document.getElementById("cmPeriod").value.trim(),
          location: document.getElementById("cmLoc").value.trim(),
          durationHours: Math.max(1, parseNum(document.getElementById("cmHours").value, 8)),
          totalSessions: Math.max(1, parseInt(toLatinDigits(document.getElementById("cmSess").value), 10) || 2),
          minPassingScore: Math.min(100, Math.max(0, parseNum(document.getElementById("cmMinScore").value, 70))),
          instructorFee: Math.max(0, parseNum(document.getElementById("cmInstFee").value, 0)),
          status: document.getElementById("cmStatus").value,
          contractId: ct ? ct.id : "",
          contractCode: ct ? ct.contractCode : "",
          contractTitle: ct ? ct.title : ""
        };
        await actions.updateCourseFinance(course.id, upd);
        Object.assign(course, upd);
        renderModal();
      };
      document.getElementById("crsAddInvBtn").onclick = () => {
        openModal(
          `صدور فاکتور دوره ${course.courseCode}`,
          `
            <div class="grid-2">
              <div class="field"><label>طرف حساب / کارفرما *</label><input class="input" id="ciParty" value="${escHtml(course.clientName || "فراگیران آزاد")}" /></div>
              <div class="field"><label>شماره فاکتور</label><input class="input input-ltr" id="ciNo" value="${escHtml(`TRN-INV-${invoices.length + 1}`)}" /></div>
              <div class="field"><label>مبلغ خالص شهریه (ریال) *</label><input class="input input-ltr" id="ciNet" value="0" /></div>
              <div class="field"><label>ارزش افزوده (ریال)</label><input class="input input-ltr" id="ciVat" value="0" /></div>
            </div>
          `,
          `<button class="btn btn-outline" id="ciCan">انصراف</button><button class="btn btn-primary" id="ciSav">ثبت و صدور سند فروش</button>`
        );
        document.getElementById("ciCan").onclick = renderModal;
        document.getElementById("ciSav").onclick = async () => {
          const partyName = document.getElementById("ciParty").value.trim();
          const netAmount = Math.max(0, parseNum(document.getElementById("ciNet").value, 0));
          const vatAmount = Math.max(0, parseNum(document.getElementById("ciVat").value, 0));
          if (!partyName || netAmount <= 0) return;
          const inv = {
            id: newDocId("cinv"),
            invoiceNo: document.getElementById("ciNo").value.trim(),
            invoiceDateShamsi: todayShamsi(),
            invoiceStage: 1,
            partyName,
            netAmount,
            vatAmount,
            paidAmount: 0,
            lineItems: [{ title: `شهریه دوره ${course.title}`, qty: 1, unitPrice: netAmount, total: netAmount }]
          };
          const nextInvs = [...invoices, inv];
          await actions.updateCourseFinance(course.id, { courseInvoices: nextInvs });
          if (!course.contractId) {
            const lines = [{ accountCode: "1200", debit: netAmount + vatAmount, credit: 0, description: `شهریه دوره ${course.courseCode}` }];
            if (netAmount > 0) lines.push({ accountCode: "4200", debit: 0, credit: netAmount, description: `درآمد آموزش ${course.courseCode}` });
            if (vatAmount > 0) lines.push({ accountCode: "2300", debit: 0, credit: vatAmount, description: `ارزش افزوده آموزش` });
            await actions.postJournalEntry({ dateShamsi: todayShamsi(), memo: `فاکتور دوره ${course.courseCode} - ${partyName}`, costCenter: "TRAINING", lines, refNo: course.courseCode });
          }
          course.courseInvoices = nextInvs;
          renderModal();
        };
      };
      document.querySelectorAll("[data-print-cinv]").forEach((b) => {
        b.onclick = () => printCoursePartyInvoice(course, invoices[Number(b.dataset.printCinv)], state, actions, renderModal);
      });
      document.querySelectorAll("[data-pay-cinv]").forEach((b) => {
        b.onclick = () => {
          const idx = Number(b.dataset.payCinv);
          const inv = invoices[idx];
          const due = parseNum(b.dataset.due, 0);
          showRecordPaymentModal({
            title: `دریافت شهریه فاکتور ${inv.invoiceNo}`,
            maxDue: due,
            history: [],
            onConfirm: async (amt, method) => {
              await actions.postJournalEntry({
                dateShamsi: todayShamsi(),
                memo: `دریافت شهریه دوره ${course.courseCode} (${method})`,
                costCenter: course.contractId ? "CONTRACTING" : "TRAINING",
                lines: [
                  { accountCode: "1100", debit: amt, credit: 0, description: `واریز بانک ${inv.invoiceNo}` },
                  { accountCode: "1200", debit: 0, credit: amt, description: `تسویه بدهی ${inv.partyName}` }
                ],
                refNo: course.courseCode,
                contractId: course.contractId || "",
                contractCode: course.contractCode || ""
              });
              invoices[idx].paidAmount = (Number(inv.paidAmount) || 0) + amt;
              await actions.updateCourseFinance(course.id, { courseInvoices: invoices });
              course.courseInvoices = invoices;
            },
            onBack: renderModal
          });
        };
      });
      document.getElementById("crsAddExpBtn").onclick = () => {
        openModal(
          "ثبت هزینه اجرایی دوره",
          `
            <div class="field"><label>شرح هزینه *</label><input class="input" id="ceTitle" placeholder="پذیرایی، جزوه، سالن..." /></div>
            <div class="field"><label>مبلغ (ریال) *</label><input class="input input-ltr" id="ceAmt" value="0" /></div>
          `,
          `<button class="btn btn-outline" id="ceCan">انصراف</button><button class="btn btn-primary" id="ceSav">ثبت هزینه</button>`
        );
        document.getElementById("ceCan").onclick = renderModal;
        document.getElementById("ceSav").onclick = async () => {
          const title = document.getElementById("ceTitle").value.trim();
          const amount = Math.max(0, parseNum(document.getElementById("ceAmt").value, 0));
          if (!title || amount <= 0) return;
          const nextEx = [...expenses, { id: newDocId("cexp"), title, amount, dateShamsi: todayShamsi() }];
          await actions.updateCourseFinance(course.id, { courseExpenses: nextEx });
          await actions.postJournalEntry({
            dateShamsi: todayShamsi(),
            memo: `هزینه دوره ${course.courseCode}: ${title}`,
            costCenter: course.contractId ? "CONTRACTING" : "TRAINING",
            lines: [
              { accountCode: "5300", debit: amount, credit: 0, description: title },
              { accountCode: "1100", debit: 0, credit: amount, description: `پرداخت هزینه دوره ${course.courseCode}` }
            ],
            refNo: course.courseCode,
            contractId: course.contractId || "",
            contractCode: course.contractCode || ""
          });
          course.courseExpenses = nextEx;
          renderModal();
        };
      };
      document.querySelectorAll("[data-del-cexp]").forEach((b) => {
        b.onclick = async () => {
          const nextEx = expenses.filter((_, i) => i !== Number(b.dataset.delCexp));
          await actions.updateCourseFinance(course.id, { courseExpenses: nextEx });
          course.courseExpenses = nextEx;
          renderModal();
        };
      });
    } else if (activeTab === "EXAM") {
      document.getElementById("exDesignCertBtn").onclick = () => showCertLayoutDesignerModal(state, actions, course, renderModal);
      const copyBtn = document.getElementById("exCopyLinkBtn");
      if (copyBtn) {
        copyBtn.onclick = () => {
          const link = `${examPortalBase}/index.html?token=${encodeURIComponent(course.sharedExamToken)}`;
          navigator.clipboard?.writeText(link).catch(() => {});
          actions.toast("لینک آزمون آنلاین کپی شد ✓");
        };
      }
      document.getElementById("exPublishBtn").onclick = async () => {
        const dur = Math.min(600, Math.max(1, parseInt(toLatinDigits(document.getElementById("exDurMin").value), 10) || 20));
        course.examDurationMinutes = dur;
        const tok = await actions.syncPublicExam(course);
        if (tok) course.sharedExamToken = tok;
        renderModal();
      };
      const pullBtn = document.getElementById("exPullResBtn");
      if (pullBtn) {
        pullBtn.onclick = async () => {
          const updatedAtts = await actions.pullExamSubmissions(course);
          if (updatedAtts) {
            course.attendees = updatedAtts;
            renderModal();
          }
        };
      }
      document.getElementById("exAddQBtn").onclick = () => {
        openModal(
          "افزودن سؤال تستی به بانک آزمون",
          `
            <div class="field"><label>متن سؤال *</label><textarea class="textarea" id="eqPrompt"></textarea></div>
            <div class="grid-2">
              <div class="field"><label>گزینه ۱ *</label><input class="input" id="eqO1" /></div>
              <div class="field"><label>گزینه ۲ *</label><input class="input" id="eqO2" /></div>
              <div class="field"><label>گزینه ۳</label><input class="input" id="eqO3" /></div>
              <div class="field"><label>گزینه ۴</label><input class="input" id="eqO4" /></div>
            </div>
            <div class="field"><label>گزینه صحیح</label>
              <select class="select" id="eqAns">
                <option value="0">گزینه ۱</option><option value="1">گزینه ۲</option><option value="2">گزینه ۳</option><option value="3">گزینه ۴</option>
              </select>
            </div>
          `,
          `<button class="btn btn-outline" id="eqCan">انصراف</button><button class="btn btn-primary" id="eqSav">افزودن سؤال</button>`
        );
        document.getElementById("eqCan").onclick = renderModal;
        document.getElementById("eqSav").onclick = async () => {
          const promptTxt = document.getElementById("eqPrompt").value.trim();
          const opts = [0, 1, 2, 3].map((k) => document.getElementById(`eqO${k + 1}`).value.trim()).filter(Boolean);
          if (!promptTxt || opts.length < 2) return actions.toast("متن سؤال و حداقل دو گزینه الزامی است.");
          const correctIndex = Math.min(opts.length - 1, Math.max(0, Number(document.getElementById("eqAns").value) || 0));
          const nextQ = [...questions, { id: newDocId("q"), prompt: promptTxt, options: opts, correctIndex }];
          await actions.updateCourseFinance(course.id, { examQuestions: nextQ });
          course.examQuestions = nextQ;
          renderModal();
        };
      };
      document.querySelectorAll("[data-del-q]").forEach((b) => {
        b.onclick = async () => {
          const nextQ = questions.filter((_, i) => i !== Number(b.dataset.delQ));
          await actions.updateCourseFinance(course.id, { examQuestions: nextQ });
          course.examQuestions = nextQ;
          renderModal();
        };
      });
    }
  };

  renderModal();
}

// ==================== ADMIN OFFICE, HR & PAYROLL MODALS ====================

export function showCreateLetterModal(state, actions) {
  const { officeLetters } = state;
  openModal(
    "ثبت مکاتبه / نامه دبیرخانه",
    `
      <div class="grid-3">
        <div class="field"><label>نوع نامه</label>
          <select class="select" id="ltType">
            <option value="OUTGOING">نامه صادره</option>
            <option value="INCOMING">نامه وارده</option>
            <option value="INTERNAL">مکاتبه داخلی</option>
          </select>
        </div>
        <div class="field"><label>شماره نامه</label><input class="input input-ltr" id="ltNo" value="${escHtml(nextLetterNumber(officeLetters, "OUTGOING"))}" /></div>
        <div class="field"><label>طبقه‌بندی</label>
          <select class="select" id="ltPrio"><option value="NORMAL">عادی</option><option value="URGENT">فوری</option><option value="CONFIDENTIAL">محرمانه</option></select>
        </div>
      </div>
      <div class="grid-2">
        <div class="field"><label>موضوع نامه *</label><input class="input" id="ltSubject" /></div>
        <div class="field"><label>گیرنده / فرستنده</label><input class="input" id="ltParty" /></div>
      </div>
      <div class="field"><label>متن نامه</label><textarea class="textarea" id="ltBody" style="min-height:140px;"></textarea></div>
      <div class="chips-row">
        <label class="chip"><input type="checkbox" id="ltStamp" checked /> درج مهر شرکت در چاپ</label>
        <label class="chip"><input type="checkbox" id="ltSig" checked /> درج امضای مدیرعامل</label>
      </div>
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
      priority: document.getElementById("ltPrio").value,
      status: lType === "INCOMING" ? "RECEIVED" : "SENT",
      includeStamp: document.getElementById("ltStamp").checked,
      includeCeoSignature: document.getElementById("ltSig").checked,
      bodyText: document.getElementById("ltBody").value.trim()
    });
    closeModal();
  };
}

export function showEditLetterModal(letter, state, actions) {
  const { staff, perm } = state;
  const renderLt = () => {
    openModal(
      `ویرایش و چاپ نامه ${letter.letterNo}`,
      `
        <div class="grid-3">
          <div class="field"><label>وضعیت نامه</label>
            <select class="select" id="elStatus">
              <option value="DRAFT" ${letter.status === "DRAFT" ? "selected" : ""}>پیش‌نویس</option>
              <option value="SENT" ${letter.status === "SENT" ? "selected" : ""}>ارسال‌شده</option>
              <option value="RECEIVED" ${letter.status === "RECEIVED" ? "selected" : ""}>دریافت‌شده</option>
              <option value="REPLIED" ${letter.status === "REPLIED" ? "selected" : ""}>پاسخ‌داده‌شده</option>
              <option value="ARCHIVED" ${letter.status === "ARCHIVED" ? "selected" : ""}>بایگانی</option>
            </select>
          </div>
          <div class="field"><label>طبقه‌بندی</label>
            <select class="select" id="elPrio">
              <option value="NORMAL" ${letter.priority === "NORMAL" ? "selected" : ""}>عادی</option>
              <option value="URGENT" ${letter.priority === "URGENT" ? "selected" : ""}>فوری</option>
              <option value="CONFIDENTIAL" ${letter.priority === "CONFIDENTIAL" ? "selected" : ""}>محرمانه</option>
            </select>
          </div>
          <div class="field"><label>ارجاع داخلی به همکار</label>
            <select class="select" id="elRef">
              <option value="">-- بدون ارجاع --</option>
              ${(staff || []).map((s) => `<option value="${escHtml(s.name)}" ${s.name === letter.referralToName ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="grid-2">
          <div class="field"><label>موضوع نامه *</label><input class="input" id="elSubj" value="${escHtml(letter.subject)}" /></div>
          <div class="field"><label>طرف حساب</label><input class="input" id="elParty" value="${escHtml(letter.partyName || "")}" /></div>
        </div>
        <div class="field"><label>متن نامه</label><textarea class="textarea" id="elBody" style="min-height:150px;">${escHtml(letter.bodyText || "")}</textarea></div>
        <div class="list-row">
          <div class="chips-row" style="margin:0;">
            <label class="chip"><input type="checkbox" id="elStamp" ${letter.includeStamp !== false ? "checked" : ""} /> درج مهر</label>
            <label class="chip"><input type="checkbox" id="elSig" ${letter.includeCeoSignature !== false ? "checked" : ""} /> درج امضای مدیرعامل</label>
          </div>
          <label class="btn btn-outline btn-sm" style="cursor:pointer;">پیوست اسکن نامه<input type="file" accept="image/*" id="elScanFile" style="display:none;" /></label>
        </div>
      `,
      `
        <button class="btn btn-outline" id="elClose">بستن</button>
        ${perm.isFinance ? `<button class="btn btn-outline" id="elSealBtn">تنظیم محل مهر نامه</button>` : ""}
        <button class="btn btn-outline" id="elPrintBtn">چاپ رسمی نامه</button>
        <button class="btn btn-primary" id="elSaveBtn">ذخیره تغییرات</button>
      `,
      true
    );
    document.getElementById("elClose").onclick = closeModal;
    document.getElementById("elScanFile").onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: false, maxDim: 760 });
      await actions.updateOfficeLetter(letter.id, { scanImageBase64: base64 });
      letter.scanImageBase64 = base64;
      actions.toast("اسکن نامه پیوست شد.");
    };
    const collectUpd = () => ({
      status: document.getElementById("elStatus").value,
      priority: document.getElementById("elPrio").value,
      referralToName: document.getElementById("elRef").value,
      subject: document.getElementById("elSubj").value.trim() || letter.subject,
      partyName: document.getElementById("elParty").value.trim(),
      bodyText: document.getElementById("elBody").value.trim(),
      includeStamp: document.getElementById("elStamp").checked,
      includeCeoSignature: document.getElementById("elSig").checked
    });
    const sealBtn = document.getElementById("elSealBtn");
    if (sealBtn) sealBtn.onclick = () => showSealLayoutStudioModal(state, actions, "OFFICIAL_LETTER", renderLt);
    document.getElementById("elPrintBtn").onclick = () => {
      Object.assign(letter, collectUpd());
      printOfficialLetter(letter, state, actions, renderLt);
    };
    document.getElementById("elSaveBtn").onclick = async () => {
      const upd = collectUpd();
      await actions.updateOfficeLetter(letter.id, upd);
      Object.assign(letter, upd);
      closeModal();
    };
  };
  renderLt();
}

export function showCreateLeaveModal(state, actions) {
  openModal(
    "ثبت درخواست مرخصی / مأموریت",
    `
      <div class="field"><label>نوع درخواست</label>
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
      <div class="grid-2">
        <div class="field"><label>عنوان جلسه *</label><input class="input" id="mtTitle" /></div>
        <div class="field"><label>مکان برگزاری</label><input class="input" id="mtLoc" value="دفتر مرکزی شرکت" /></div>
      </div>
      <div class="field"><label>حاضرین</label><input class="input" id="mtAttendees" placeholder="اسامی حاضران..." /></div>
      <div class="field"><label>شرح مذاکرات</label><textarea class="textarea" id="mtSummary"></textarea></div>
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
      location: document.getElementById("mtLoc").value.trim(),
      title,
      attendeesText: document.getElementById("mtAttendees").value.trim(),
      summaryNotes: document.getElementById("mtSummary").value.trim(),
      resolutions: []
    });
    closeModal();
  };
}

export function showEditMeetingModal(minute, state, actions) {
  const { perm } = state;
  let resolutions = Array.isArray(minute.resolutions) ? JSON.parse(JSON.stringify(minute.resolutions)) : [];
  const renderMtg = () => {
    openModal(
      `صورتجلسه ${minute.minuteNo} — ${minute.title}`,
      `
        <div class="grid-2">
          <div class="field"><label>عنوان جلسه</label><input class="input" id="emTitle" value="${escHtml(minute.title)}" /></div>
          <div class="field"><label>مکان</label><input class="input" id="emLoc" value="${escHtml(minute.location || "")}" /></div>
        </div>
        <div class="field"><label>حاضرین</label><input class="input" id="emAtt" value="${escHtml(minute.attendeesText || "")}" /></div>
        <div class="field"><label>شرح مذاکرات</label><textarea class="textarea" id="emNotes">${escHtml(minute.summaryNotes || "")}</textarea></div>
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>مصوبات و تکالیف جلسه (${toPersianDigits(resolutions.length)})</strong>
            <button type="button" class="btn btn-outline btn-sm" id="emAddRes">+ مصوبه جدید</button>
          </div>
          ${resolutions.map((r, i) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <label style="display:flex;align-items:center;gap:6px;flex:1;">
                <input type="checkbox" class="em-res-done" data-idx="${i}" ${r.done ? "checked" : ""} />
                <span>${escHtml(r.text || r.title)} <span class="muted">(${escHtml(r.ownerName || "-")} • ${toPersianDigits(r.dueDateShamsi || "-")})</span></span>
              </label>
              <button type="button" class="btn btn-outline btn-sm em-res-del" data-idx="${i}" style="color:var(--crimson);">✕</button>
            </div>
          `).join("") || `<div class="muted">مصوبه‌ای اضافه نشده است.</div>`}
        </div>
      `,
      `
        <button class="btn btn-outline" id="emClose">بستن</button>
        ${perm.isFinance ? `<button class="btn btn-outline" id="emSealBtn">تنظیم محل مهر</button>` : ""}
        <button class="btn btn-outline" id="emPrintBtn">چاپ صورتجلسه</button>
        <button class="btn btn-primary" id="emSaveBtn">ذخیره تغییرات</button>
      `,
      true
    );
    document.getElementById("emClose").onclick = closeModal;
    document.querySelectorAll(".em-res-done").forEach((c) => {
      c.onchange = () => { resolutions[Number(c.dataset.idx)].done = c.checked; };
    });
    document.querySelectorAll(".em-res-del").forEach((b) => {
      b.onclick = () => { resolutions.splice(Number(b.dataset.idx), 1); renderMtg(); };
    });
    document.getElementById("emAddRes").onclick = () => {
      openModal(
        "افزودن مصوبه جلسه",
        `
          <div class="field"><label>شرح مصوبه *</label><input class="input" id="nrText" /></div>
          <div class="grid-2">
            <div class="field"><label>مسئول پیگیری</label><input class="input" id="nrOwner" /></div>
            <div class="field"><label>مهلت (شمسی)</label><input class="input input-ltr" id="nrDue" value="${escHtml(todayShamsi())}" /></div>
          </div>
        `,
        `<button class="btn btn-outline" id="nrCan">انصراف</button><button class="btn btn-primary" id="nrSav">افزودن مصوبه</button>`
      );
      document.getElementById("nrCan").onclick = renderMtg;
      document.getElementById("nrSav").onclick = () => {
        const text = document.getElementById("nrText").value.trim();
        if (!text) return;
        resolutions.push({
          text,
          ownerName: document.getElementById("nrOwner").value.trim(),
          dueDateShamsi: document.getElementById("nrDue").value.trim(),
          done: false
        });
        renderMtg();
      };
    };
    const collectMtg = () => ({
      title: document.getElementById("emTitle").value.trim() || minute.title,
      location: document.getElementById("emLoc").value.trim(),
      attendeesText: document.getElementById("emAtt").value.trim(),
      summaryNotes: document.getElementById("emNotes").value.trim(),
      resolutions
    });
    const sealBtn = document.getElementById("emSealBtn");
    if (sealBtn) sealBtn.onclick = () => showSealLayoutStudioModal(state, actions, "MEETING_MINUTES", renderMtg);
    document.getElementById("emPrintBtn").onclick = () => {
      Object.assign(minute, collectMtg());
      printMeetingMinutes(minute, state, actions, renderMtg);
    };
    document.getElementById("emSaveBtn").onclick = async () => {
      const upd = collectMtg();
      await actions.updateMeetingMinutes(minute.id, upd);
      Object.assign(minute, upd);
      closeModal();
    };
  };
  renderMtg();
}

export function showPayrollRunModal(run, state, actions) {
  const { staff, contracts } = state;
  const slips = Array.isArray(run.slips) ? JSON.parse(JSON.stringify(run.slips)) : [];

  const renderRun = () => {
    const totGross = slips.reduce((s, x) => s + (Number(x.grossPay) || 0), 0);
    const totNet = slips.reduce((s, x) => s + (Number(x.netPayable) || 0), 0);
    openModal(
      `فیش‌ها و جزئیات حقوق دوره ${toPersianDigits(run.periodLabel)}`,
      `
        <div class="alert alert-blue">
          جمع ناخالص: <strong>${formatRial(totGross)}</strong> • جمع خالص پرداختنی: <strong>${formatRial(totNet)}</strong>
        </div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>نام پرسنل</th><th>کارکرد</th><th>ناخالص</th><th>بیمه/مالیات</th><th>خالص دریافتی</th><th>عملیات</th></tr></thead>
            <tbody>
              ${slips.map((sl, i) => `
                <tr>
                  <td><strong>${escHtml(sl.staffName)}</strong></td>
                  <td>${toPersianDigits(sl.workedDays)} روز</td>
                  <td>${formatRial(sl.grossPay, "")}</td>
                  <td>${formatRial((Number(sl.employeeInsurance) || 0) + (Number(sl.taxDeduction) || 0), "")}</td>
                  <td><strong>${formatRial(sl.netPayable, "")}</strong></td>
                  <td>
                    <div style="display:flex;gap:4px;">
                      ${run.status === "DRAFT" ? `<button class="btn btn-outline btn-sm" data-edit-slip="${i}">ویرایش فیش</button>` : ""}
                      <button class="btn btn-outline btn-sm" data-print-slip="${i}">چاپ فیش</button>
                    </div>
                  </td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
      `,
      `
        <button class="btn btn-outline" id="prMClose">بستن</button>
        <button class="btn btn-outline" id="prMSealSum">محل مهر لیست حقوق</button>
        <button class="btn btn-outline" id="prMPrintSum">چاپ لیست تجمیعی</button>
        ${run.status === "DRAFT" ? `<button class="btn btn-emerald" id="prMFinalize">نهایی‌سازی و ثبت سند</button>` : ""}
        ${run.status === "FINALIZED" && !run.bankDisbursed ? `<button class="btn btn-primary" id="prMDisburse">پرداخت بانکی حقوق</button>` : ""}
      `,
      true
    );

    document.getElementById("prMClose").onclick = closeModal;
    document.getElementById("prMSealSum").onclick = () => showSealLayoutStudioModal(state, actions, "PAYROLL_SUMMARY", renderRun);
    document.getElementById("prMPrintSum").onclick = () => printPayrollRunSummary(run, state, actions, renderRun);

    const finBtn = document.getElementById("prMFinalize");
    if (finBtn) {
      finBtn.onclick = async () => {
        await actions.finalizePayrollRun(run);
        closeModal();
      };
    }
    const disBtn = document.getElementById("prMDisburse");
    if (disBtn) {
      disBtn.onclick = async () => {
        await actions.disbursePayrollRun(run);
        closeModal();
      };
    }

    document.querySelectorAll("[data-print-slip]").forEach((b) => {
      b.onclick = () => printPayrollSlip(run, slips[Number(b.dataset.printSlip)], state, actions, renderRun);
    });
    document.querySelectorAll("[data-edit-slip]").forEach((b) => {
      b.onclick = () => {
        const idx = Number(b.dataset.editSlip);
        const cur = slips[idx];
        const stMember = (staff || []).find((s) => s.id === cur.staffId) || { id: cur.staffId, name: cur.staffName, baseSalary: cur.baseSalary };
        openModal(
          `ویرایش فیش حقوقی — ${cur.staffName}`,
          `
            <div class="grid-3">
              <div class="field"><label>روز کارکرد</label><input class="input input-ltr" id="esDays" value="${escHtml(cur.workedDays)}" /></div>
              <div class="field"><label>اضافه‌کار (ریال)</label><input class="input input-ltr" id="esOt" value="${escHtml(cur.overtimePay || 0)}" /></div>
              <div class="field"><label>مأموریت (ریال)</label><input class="input input-ltr" id="esMis" value="${escHtml(cur.missionPay || 0)}" /></div>
              <div class="field"><label>کارمزد / حق‌التدریس</label><input class="input input-ltr" id="esComm" value="${escHtml(cur.commissionAndTeachingPay || 0)}" /></div>
              <div class="field"><label>کسر مساعده / تنخواه</label><input class="input input-ltr" id="esAdv" value="${escHtml(cur.advanceDeduction || 0)}" /></div>
              <div class="field"><label>سایر کسورات</label><input class="input input-ltr" id="esOth" value="${escHtml(cur.otherDeductions || 0)}" /></div>
            </div>
            <div class="field"><label>تخصیص هزینه حقوق به پیمان (اختیاری)</label>
              <select class="select" id="esCtr">
                <option value="">هزینه عمومی شرکت</option>
                ${(contracts || []).map((ct) => `<option value="${escHtml(ct.id)}" ${ct.id === cur.contractId ? "selected" : ""}>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
              </select>
            </div>
          `,
          `<button class="btn btn-outline" id="esCan">انصراف</button><button class="btn btn-primary" id="esSav">محاسبه مجدد و ذخیره فیش</button>`
        );
        document.getElementById("esCan").onclick = renderRun;
        document.getElementById("esSav").onclick = async () => {
          const ct = (contracts || []).find((x) => x.id === document.getElementById("esCtr").value);
          const recalc = computePayrollSlip(stMember, {
            workedDays: parseNum(document.getElementById("esDays").value, 30),
            overtimePay: parseNum(document.getElementById("esOt").value, 0),
            missionPay: parseNum(document.getElementById("esMis").value, 0),
            commissionAndTeachingPay: parseNum(document.getElementById("esComm").value, 0),
            advanceDeduction: parseNum(document.getElementById("esAdv").value, 0),
            otherDeductions: parseNum(document.getElementById("esOth").value, 0),
            contractId: ct ? ct.id : "",
            contractCode: ct ? ct.contractCode : "",
            costCenter: ct ? (ct.costCenter || "CONTRACTING") : "GENERAL"
          });
          slips[idx] = recalc;
          run.slips = slips;
          await actions.updatePayrollRun(run.id, { slips });
          renderRun();
        };
      };
    });
  };
  renderRun();
}

export function showCreateTaskModal(state, actions) {
  openModal(
    "تعریف وظیفه و پیگیری اداری",
    `
      <div class="field"><label>عنوان وظیفه *</label><input class="input" id="tkTitle" /></div>
      <div class="grid-2">
        <div class="field"><label>مسئول انجام</label>
          <select class="select" id="tkAssignee">
            ${(state.staff || []).filter((s) => s.active).map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>اولویت</label>
          <select class="select" id="tkPrio"><option value="MEDIUM">متوسط</option><option value="HIGH">زیاد</option><option value="URGENT">فوری</option><option value="LOW">کم</option></select>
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
    const st = (state.staff || []).find((s) => s.id === document.getElementById("tkAssignee").value);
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

// ==================== ACCOUNTING & MANAGEMENT CRUD MODALS ====================

export function showCreateJournalModal(state, actions) {
  openModal(
    "ثبت سند حسابداری دستی (دو ردیف تراز)",
    `
      <div class="grid-2">
        <div class="field"><label>تاریخ (شمسی)</label><input class="input input-ltr" id="jeDate" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>مرکز هزینه</label>
          <select class="select" id="jeCc">${COST_CENTERS.map((c) => `<option value="${c.key}">${c.labelFa}</option>`).join("")}</select>
        </div>
      </div>
      <div class="field"><label>شرح سند *</label><input class="input" id="jeMemo" placeholder="مثلاً پرداخت قبض برق دفتر" /></div>
      <div class="grid-2">
        <div class="field"><label>حساب بدهکار</label><select class="select" id="jeDebitAcct">${CHART_OF_ACCOUNTS.map((a) => `<option value="${a.code}">${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}</select></div>
        <div class="field"><label>حساب بستانکار</label><select class="select" id="jeCreditAcct">${CHART_OF_ACCOUNTS.map((a) => `<option value="${a.code}">${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}</select></div>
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
    await actions.postJournalEntry({ dateShamsi: document.getElementById("jeDate").value.trim() || todayShamsi(), memo, costCenter: document.getElementById("jeCc").value, lines });
    closeModal();
  };
}

export function showCreateChequeModal(state, actions) {
  openModal(
    "ثبت چک دریافتی / پرداختی جدید",
    `
      <div class="grid-2">
        <div class="field"><label>نوع چک</label>
          <select class="select" id="chDir"><option value="IN">چک دریافتی از کارفرما</option><option value="OUT">چک پرداختی شرکت</option></select>
        </div>
        <div class="field"><label>شماره صیاد / چک *</label><input class="input input-ltr" id="chNo" /></div>
        <div class="field"><label>نام طرف حساب *</label><input class="input" id="chParty" /></div>
        <div class="field"><label>تاریخ سررسید (شمسی)</label><input class="input input-ltr" id="chDue" value="${escHtml(todayShamsi())}" /></div>
      </div>
      <div class="field"><label>مبلغ چک (ریال) *</label><input class="input input-ltr" id="chAmt" value="0" /></div>
    `,
    `<button class="btn btn-outline" id="chCan">انصراف</button><button class="btn btn-primary" id="chSav">ثبت چک و صدور سند اسناد</button>`
  );
  document.getElementById("chCan").onclick = closeModal;
  document.getElementById("chSav").onclick = async () => {
    const chequeNo = document.getElementById("chNo").value.trim();
    const partyName = document.getElementById("chParty").value.trim();
    const amount = Math.max(0, parseNum(document.getElementById("chAmt").value, 0));
    if (!chequeNo || !partyName || amount <= 0) return actions.toast("شماره چک، طرف حساب و مبلغ معتبر الزامی است.");
    await actions.createCheque({
      direction: document.getElementById("chDir").value,
      chequeNo,
      partyName,
      amount,
      dueDateShamsi: document.getElementById("chDue").value.trim() || todayShamsi()
    });
    closeModal();
  };
}

export function showCreateSupplierModal(state, actions) {
  openModal(
    "ثبت تأمین‌کننده / پیمانکار جزء",
    `
      <div class="field"><label>نام تأمین‌کننده / پیمانکار جزء *</label><input class="input" id="spName" /></div>
      <div class="field"><label>شماره تماس</label><input class="input input-ltr" id="spPhone" /></div>
    `,
    `<button class="btn btn-outline" id="spCan">انصراف</button><button class="btn btn-primary" id="spSav">ثبت تأمین‌کننده</button>`
  );
  document.getElementById("spCan").onclick = closeModal;
  document.getElementById("spSav").onclick = async () => {
    const name = document.getElementById("spName").value.trim();
    if (!name) return actions.toast("نام تأمین‌کننده الزامی است.");
    await actions.createSupplier({ name, phone: document.getElementById("spPhone").value.trim() });
    closeModal();
  };
}

export function showCreatePurchaseModal(state, actions) {
  const { suppliers, contracts } = state;
  if (!(suppliers || []).length) {
    actions.toast("ابتدا یک تأمین‌کننده ثبت کنید.");
    return showCreateSupplierModal(state, actions);
  }
  const expAccounts = CHART_OF_ACCOUNTS.filter((a) => a.nature === "EXPENSE");
  openModal(
    "ثبت فاکتور خرید / هزینه شرکت",
    `
      <div class="grid-2">
        <div class="field"><label>تأمین‌کننده *</label>
          <select class="select" id="puSup">${suppliers.map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}</select>
        </div>
        <div class="field"><label>شماره فاکتور خرید</label><input class="input input-ltr" id="puNo" /></div>
        <div class="field"><label>تاریخ فاکتور</label><input class="input input-ltr" id="puDate" value="${escHtml(todayShamsi())}" /></div>
        <div class="field"><label>سرفصل هزینه</label>
          <select class="select" id="puAcct">${expAccounts.map((a) => `<option value="${a.code}">${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}</select>
        </div>
        <div class="field"><label>مرکز هزینه</label>
          <select class="select" id="puCc">${COST_CENTERS.map((c) => `<option value="${c.key}">${c.labelFa}</option>`).join("")}</select>
        </div>
        <div class="field"><label>تخصیص به پیمان (اختیاری)</label>
          <select class="select" id="puCtr">
            <option value="">هزینه عمومی / غیرپیمانی</option>
            ${(contracts || []).map((c) => `<option value="${escHtml(c.id)}">${escHtml(c.contractCode)} — ${escHtml(c.title)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>مبلغ اصل فاکتور (ریال) *</label><input class="input input-ltr" id="puAmt" value="0" /></div>
        <div class="field"><label>مالیات بر ارزش افزوده خرید (ریال)</label><input class="input input-ltr" id="puVat" value="0" /></div>
      </div>
      <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="puPaidNow" /> هم‌اکنون از بانک پرداخت شد</label>
    `,
    `<button class="btn btn-outline" id="puCan">انصراف</button><button class="btn btn-primary" id="puSav">ثبت خرید و سند حسابداری</button>`
  );
  document.getElementById("puAcct").value = "5300";
  document.getElementById("puCan").onclick = closeModal;
  document.getElementById("puSav").onclick = async () => {
    const sup = suppliers.find((s) => s.id === document.getElementById("puSup").value);
    const amount = Math.max(0, parseNum(document.getElementById("puAmt").value, 0));
    const vatAmount = Math.max(0, parseNum(document.getElementById("puVat").value, 0));
    if (!sup || amount <= 0) return actions.toast("تأمین‌کننده و مبلغ معتبر الزامی است.");
    const ct = (contracts || []).find((c) => c.id === document.getElementById("puCtr").value);
    await actions.createPurchase({
      supplierId: sup.id,
      supplierName: sup.name,
      dateShamsi: document.getElementById("puDate").value.trim() || todayShamsi(),
      invoiceNo: document.getElementById("puNo").value.trim(),
      accountCode: document.getElementById("puAcct").value,
      costCenter: ct ? (ct.costCenter || "CONTRACTING") : document.getElementById("puCc").value,
      contractId: ct ? ct.id : "",
      contractCode: ct ? ct.contractCode : "",
      amount,
      vatAmount,
      paidNow: document.getElementById("puPaidNow").checked
    });
    closeModal();
  };
}

export function showCreatePettyCashModal(state, actions) {
  const { staff } = state;
  if (!(staff || []).length) return actions.toast("پرسنلی یافت نشد.");
  openModal(
    "ثبت تراکنش تنخواه‌گردان",
    `
      <div class="grid-2">
        <div class="field"><label>کارشناس / پرسنل *</label>
          <select class="select" id="ptStaff">${staff.map((s) => `<option value="${escHtml(s.id)}">${escHtml(s.name)}</option>`).join("")}</select>
        </div>
        <div class="field"><label>نوع تراکنش</label>
          <select class="select" id="ptType">
            <option value="EXPENSE">هزینه از محل تنخواه</option>
            <option value="ADVANCE">پرداخت / شارژ تنخواه</option>
            <option value="SETTLEMENT">بازگشت / تسویه تنخواه</option>
          </select>
        </div>
        <div class="field"><label>مبلغ (ریال) *</label><input class="input input-ltr" id="ptAmt" value="0" /></div>
        <div class="field"><label>تاریخ</label><input class="input input-ltr" id="ptDate" value="${escHtml(todayShamsi())}" /></div>
      </div>
      <div class="field"><label>شرح تراکنش *</label><input class="input" id="ptDesc" placeholder="بابت ایاب‌ذهاب / ملزومات..." /></div>
    `,
    `<button class="btn btn-outline" id="ptCan">انصراف</button><button class="btn btn-primary" id="ptSav">ثبت تنخواه</button>`
  );
  document.getElementById("ptCan").onclick = closeModal;
  document.getElementById("ptSav").onclick = async () => {
    const st = staff.find((s) => s.id === document.getElementById("ptStaff").value);
    const amount = Math.max(0, parseNum(document.getElementById("ptAmt").value, 0));
    if (!st || amount <= 0) return actions.toast("پرسنل و مبلغ معتبر الزامی است.");
    await actions.createPettyCash({
      staffId: st.id,
      staffUid: st.uid || "",
      staffName: st.name,
      txType: document.getElementById("ptType").value,
      amount,
      dateShamsi: document.getElementById("ptDate").value.trim() || todayShamsi(),
      description: document.getElementById("ptDesc").value.trim()
    });
    closeModal();
  };
}

export function showEditClientModal(client, state, actions) {
  const isEdit = !!(client && client.id);
  openModal(
    isEdit ? `ویرایش کارفرما: ${client.name}` : "ثبت کارفرمای جدید",
    `
      <div class="grid-2">
        <div class="field"><label>نام شرکت / کارفرما *</label><input class="input" id="clName" value="${escHtml(client?.name || "")}" /></div>
        <div class="field"><label>رابط / نماینده</label><input class="input" id="clContact" value="${escHtml(client?.contact || "")}" /></div>
        <div class="field"><label>تلفن</label><input class="input input-ltr" id="clPhone" value="${escHtml(client?.phone || "")}" /></div>
        <div class="field"><label>شناسه ملی</label><input class="input input-ltr" id="clNid" value="${escHtml(client?.nid || "")}" /></div>
        <div class="field"><label>کد اقتصادی</label><input class="input input-ltr" id="clEco" value="${escHtml(client?.eco || "")}" /></div>
        <div class="field"><label>شماره ثبت</label><input class="input input-ltr" id="clReg" value="${escHtml(client?.reg || "")}" /></div>
        <div class="field"><label>کدپستی</label><input class="input input-ltr" id="clPost" value="${escHtml(client?.post || "")}" /></div>
      </div>
      <div class="field"><label>نشانی کامل</label><input class="input" id="clAddr" value="${escHtml(client?.addr || "")}" /></div>
    `,
    `<button class="btn btn-outline" id="clCancel">انصراف</button><button class="btn btn-primary" id="clSave">${isEdit ? "ذخیره تغییرات" : "ثبت کارفرما"}</button>`
  );
  document.getElementById("clCancel").onclick = closeModal;
  document.getElementById("clSave").onclick = async () => {
    const name = document.getElementById("clName").value.trim();
    if (!name) return actions.toast("نام کارفرما الزامی است.");
    const payload = {
      name,
      contact: document.getElementById("clContact").value.trim(),
      phone: document.getElementById("clPhone").value.trim(),
      nid: document.getElementById("clNid").value.trim(),
      eco: document.getElementById("clEco").value.trim(),
      reg: document.getElementById("clReg").value.trim(),
      post: document.getElementById("clPost").value.trim(),
      addr: document.getElementById("clAddr").value.trim()
    };
    if (isEdit) await actions.updateClient(client.id, payload);
    else await actions.createClient(payload);
    closeModal();
  };
}

export function showCreateClientModal(actions) {
  return showEditClientModal(null, { perm: { isFinance: true } }, actions);
}

export function showEditEquipmentModal(eq, state, actions) {
  const { perm, clients, staff } = state;
  const isEdit = !!(eq && eq.id);
  const onlyOffice = perm.isAdminOfficer && !perm.isFinance;
  const kindVal = onlyOffice ? "OFFICE_ASSET" : (eq?.equipmentKind || "LAB_INSTRUMENT");

  openModal(
    isEdit ? `ویرایش تجهیز / مال: ${eq.name}` : "ثبت تجهیز آزمایشگاهی یا مال اداری جدید",
    `
      <div class="grid-2">
        <div class="field"><label>نوع دارایی</label>
          <select class="select" id="eqKind" ${onlyOffice ? "disabled" : ""}>
            <option value="LAB_INSTRUMENT" ${kindVal === "LAB_INSTRUMENT" ? "selected" : ""}>تجهیز آزمایشگاهی و کالیبراسیون</option>
            <option value="CLIENT_ASSET" ${kindVal === "CLIENT_ASSET" ? "selected" : ""}>تجهیز کارفرما</option>
            <option value="OFFICE_ASSET" ${kindVal === "OFFICE_ASSET" ? "selected" : ""}>اموال و اثاثیه اداری</option>
          </select>
        </div>
        <div class="field"><label>کد QR / شناسه یکتا *</label><input class="input input-ltr" id="eqQr" value="${escHtml(eq?.qrCode || `EQ-${Date.now().toString().slice(-5)}`)}" /></div>
        <div class="field"><label>نام تجهیز یا مال *</label><input class="input" id="eqName" value="${escHtml(eq?.name || "")}" /></div>
        <div class="field"><label>مدل / شماره سریال</label><input class="input input-ltr" id="eqSerial" value="${escHtml(eq?.modelSerial || "")}" /></div>
        <div class="field"><label>محل استقرار</label><input class="input" id="eqLoc" value="${escHtml(eq?.locationTag || "")}" /></div>
        <div class="field"><label>پلاک اموال (اداری)</label><input class="input input-ltr" id="eqTag" value="${escHtml(eq?.assetTag || "")}" /></div>
        <div class="field"><label>تحویل‌گیرنده (اموال اداری)</label>
          <select class="select" id="eqCust">
            <option value="">-- بدون تحویل‌گیرنده --</option>
            ${(staff || []).map((s) => `<option value="${escHtml(s.id)}" ${s.id === eq?.custodianStaffId ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        ${!onlyOffice ? `
          <div class="field"><label>تاریخ انقضای کالیبراسیون</label><input class="input input-ltr" id="eqCalExp" value="${escHtml(eq?.calibrationExpiryShamsi || "")}" placeholder="1405/12/29" /></div>
          <div class="field"><label>کارفرمای مالک (برای تجهیز کارفرما)</label>
            <select class="select" id="eqCli">
              <option value="">-- متعلق به شرکت --</option>
              ${(clients || []).map((c) => `<option value="${escHtml(c.id)}" ${c.id === eq?.clientId ? "selected" : ""}>${escHtml(c.name)}</option>`).join("")}
            </select>
          </div>
        ` : `<div class="field"><label>تاریخ تحویل (شمسی)</label><input class="input input-ltr" id="eqHandover" value="${escHtml(eq?.handoverDateShamsi || todayShamsi())}" /></div>`}
      </div>
    `,
    `<button class="btn btn-outline" id="eqCan">انصراف</button><button class="btn btn-primary" id="eqSav">${isEdit ? "ذخیره تغییرات" : "ثبت تجهیز / مال"}</button>`
  );
  document.getElementById("eqCan").onclick = closeModal;
  document.getElementById("eqSav").onclick = async () => {
    const name = document.getElementById("eqName").value.trim();
    const qrCode = document.getElementById("eqQr").value.trim();
    if (!name || !qrCode) return actions.toast("نام و کد QR الزامی است.");
    const cust = (staff || []).find((s) => s.id === document.getElementById("eqCust").value);
    const payload = onlyOffice
      ? {
          equipmentKind: "OFFICE_ASSET",
          qrCode,
          name,
          modelSerial: document.getElementById("eqSerial").value.trim(),
          locationTag: document.getElementById("eqLoc").value.trim(),
          assetTag: document.getElementById("eqTag").value.trim(),
          custodianStaffId: cust ? cust.id : "",
          custodianName: cust ? cust.name : "",
          handoverDateShamsi: document.getElementById("eqHandover").value.trim()
        }
      : {
          equipmentKind: document.getElementById("eqKind").value,
          qrCode,
          name,
          modelSerial: document.getElementById("eqSerial").value.trim(),
          locationTag: document.getElementById("eqLoc").value.trim(),
          assetTag: document.getElementById("eqTag").value.trim(),
          custodianStaffId: cust ? cust.id : "",
          custodianName: cust ? cust.name : "",
          calibrationExpiryShamsi: document.getElementById("eqCalExp")?.value?.trim() || "",
          clientId: document.getElementById("eqCli")?.value || "",
          clientName: (clients || []).find((c) => c.id === document.getElementById("eqCli")?.value)?.name || ""
        };
    if (isEdit) await actions.updateEquipment(eq.id, payload, onlyOffice);
    else await actions.saveEquipment(payload);
    closeModal();
  };
}

export function showCreateNcModal(state, actions, preselectedCase = null) {
  const { cases } = state;
  if (!(cases || []).length) return actions.toast("ابتدا حداقل یک پرونده بازرسی ثبت شده باشد.");
  openModal(
    "ثبت مورد عدم انطباق (NC) جدید",
    `
      <div class="field"><label>پرونده مرتبط *</label>
        <select class="select" id="ncCase">
          ${cases.map((c) => `<option value="${escHtml(c.id)}" ${c.id === preselectedCase?.id ? "selected" : ""}>${escHtml(c.caseNo)} — ${escHtml(c.clientName)}</option>`).join("")}
        </select>
      </div>
      <div class="grid-2">
        <div class="field"><label>منشأ / رفرنس استاندارد</label><input class="input" id="ncSrc" value="گزارش بازرسی فنی" /></div>
        <div class="field"><label>مهلت رفع نقص (شمسی)</label><input class="input input-ltr" id="ncDue" value="${escHtml(todayShamsi())}" /></div>
      </div>
      <div class="field"><label>شرح دقیق عدم انطباق *</label><textarea class="textarea" id="ncDesc"></textarea></div>
    `,
    `<button class="btn btn-outline" id="ncCan">انصراف</button><button class="btn btn-primary" id="ncSav">ثبت عدم انطباق</button>`
  );
  document.getElementById("ncCan").onclick = closeModal;
  document.getElementById("ncSav").onclick = async () => {
    const c = cases.find((x) => x.id === document.getElementById("ncCase").value);
    const description = document.getElementById("ncDesc").value.trim();
    if (!c || !description) return actions.toast("پرونده و شرح عدم انطباق الزامی است.");
    await actions.createNc({
      caseId: c.id,
      caseNo: c.caseNo,
      clientName: c.clientName,
      source: document.getElementById("ncSrc").value.trim() || "گزارش بازرسی",
      dueDateShamsi: document.getElementById("ncDue").value.trim() || todayShamsi(),
      description
    });
    closeModal();
  };
}

export function showEditServiceTemplateModal(svc, state, actions) {
  const isEdit = !!(svc && svc.id);
  let draft = {
    code: svc?.code || `svc_${Date.now().toString(36).slice(-4)}`,
    name: svc?.name || "",
    category: svc?.category || "INSPECTION",
    reportTitle: svc?.reportTitle || "",
    subItems: JSON.parse(JSON.stringify(svc?.subItems || [{ title: "تعرفه پایه ارزیابی", price: 0 }])),
    specFields: JSON.parse(JSON.stringify(svc?.specFields || [])),
    tests: JSON.parse(JSON.stringify(svc?.tests || [])),
    sections: JSON.parse(JSON.stringify(svc?.sections || [{ title: "چک‌لیست عمومی", items: [] }]))
  };

  const renderTpl = () => {
    openModal(
      isEdit ? `فرم‌ساز و ویرایش قالب: ${draft.name}` : "ایجاد قالب خدمت و چک‌لیست جدید",
      `
        <div class="grid-3">
          <div class="field"><label>کد سیستمی خدمت *</label><input class="input input-ltr" id="svCode" value="${escHtml(draft.code)}" ${isEdit ? "readonly" : ""} /></div>
          <div class="field"><label>نام خدمت *</label><input class="input" id="svName" value="${escHtml(draft.name)}" /></div>
          <div class="field"><label>دسته‌بندی مرکز هزینه</label>
            <select class="select" id="svCat">
              <option value="INSPECTION" ${draft.category === "INSPECTION" ? "selected" : ""}>بازرسی و ایمنی</option>
              <option value="TRAINING" ${draft.category === "TRAINING" ? "selected" : ""}>آموزش</option>
              <option value="CONTRACTING" ${draft.category === "CONTRACTING" ? "selected" : ""}>پیمانکاری</option>
              <option value="GENERAL" ${draft.category === "GENERAL" ? "selected" : ""}>عمومی</option>
            </select>
          </div>
        </div>
        <div class="field"><label>عنوان گزارش فنی خروجی</label><input class="input" id="svRep" value="${escHtml(draft.reportTitle)}" /></div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>ردیف‌های تعرفه پیش‌فرض</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSub">+ تعرفه</button></div>
          ${draft.subItems.map((si, i) => `
            <div class="grid-3" style="margin-bottom:6px;">
              <input class="input sv-si-t" data-idx="${i}" value="${escHtml(si.title)}" placeholder="شرح ردیف" />
              <input class="input input-ltr sv-si-p" data-idx="${i}" value="${escHtml(si.price || 0)}" placeholder="مبلغ ریال" />
              <button type="button" class="btn btn-outline btn-sm sv-si-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
            </div>
          `).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>فیلدهای مشخصات فنی (${toPersianDigits(draft.specFields.length)})</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSpec">+ فیلد مشخصات</button></div>
          ${draft.specFields.map((sf, i) => `
            <div class="grid-3" style="margin-bottom:6px;">
              <input class="input input-ltr sv-sf-k" data-idx="${i}" value="${escHtml(sf.key)}" placeholder="key" />
              <input class="input sv-sf-l" data-idx="${i}" value="${escHtml(sf.label)}" placeholder="عنوان فیلد" />
              <button type="button" class="btn btn-outline btn-sm sv-sf-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
            </div>
          `).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>آیتم‌های تست و اندازه‌گیری (${toPersianDigits(draft.tests.length)})</strong><button type="button" class="btn btn-outline btn-sm" id="svAddTest">+ تست فنی</button></div>
          ${draft.tests.map((t, i) => `
            <div class="grid-3" style="margin-bottom:6px;">
              <input class="input sv-ts-l" data-idx="${i}" value="${escHtml(t.label)}" placeholder="عنوان تست" />
              <div style="display:flex;gap:4px;">
                <input class="input sv-ts-u" data-idx="${i}" value="${escHtml(t.unit || "")}" placeholder="واحد" />
                <input class="input input-ltr sv-ts-lim" data-idx="${i}" value="${escHtml(t.maxLimit || t.minLimit || "")}" placeholder="حد مجاز" />
              </div>
              <button type="button" class="btn btn-outline btn-sm sv-ts-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
            </div>
          `).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>بخش‌ها و بندهای چک‌لیست (${toPersianDigits(draft.sections.length)} بخش)</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSec">+ بخش چک‌لیست</button></div>
          ${draft.sections.map((sec, si) => `
            <div class="list-card" style="margin-bottom:8px;">
              <div style="display:flex;gap:6px;align-items:center;">
                <input class="input sv-sec-t" data-si="${si}" value="${escHtml(sec.title)}" style="flex:1;" />
                <button type="button" class="btn btn-outline btn-sm sv-add-chk" data-si="${si}">+ بند چک‌لیست</button>
                <button type="button" class="btn btn-outline btn-sm sv-del-sec" data-si="${si}" style="color:var(--crimson);">✕</button>
              </div>
              ${(sec.items || []).map((it, ii) => `
                <div style="display:flex;gap:6px;align-items:center;">
                  <input class="input input-ltr sv-chk-c" data-si="${si}" data-ii="${ii}" style="width:90px;min-height:36px;" value="${escHtml(it.code || it.key)}" />
                  <input class="input sv-chk-t" data-si="${si}" data-ii="${ii}" style="flex:1;min-height:36px;" value="${escHtml(it.text)}" />
                  <button type="button" class="btn btn-outline btn-sm sv-del-chk" data-si="${si}" data-ii="${ii}" style="color:var(--crimson);">✕</button>
                </div>
              `).join("")}
            </div>
          `).join("")}
        </div>
      `,
      `<button class="btn btn-outline" id="svCan">انصراف</button><button class="btn btn-primary" id="svSav">ذخیره قالب خدمت</button>`,
      true
    );

    const syncTpl = () => {
      draft.code = document.getElementById("svCode").value.trim();
      draft.name = document.getElementById("svName").value.trim();
      draft.category = document.getElementById("svCat").value;
      draft.reportTitle = document.getElementById("svRep").value.trim();
      draft.subItems = draft.subItems.map((_, i) => ({
        title: document.querySelector(`.sv-si-t[data-idx="${i}"]`)?.value?.trim() || "",
        price: Math.max(0, parseNum(document.querySelector(`.sv-si-p[data-idx="${i}"]`)?.value, 0))
      }));
      draft.specFields = draft.specFields.map((_, i) => ({
        key: document.querySelector(`.sv-sf-k[data-idx="${i}"]`)?.value?.trim() || `spec_${i}`,
        label: document.querySelector(`.sv-sf-l[data-idx="${i}"]`)?.value?.trim() || ""
      }));
      draft.tests = draft.tests.map((t, i) => ({
        ...t,
        label: document.querySelector(`.sv-ts-l[data-idx="${i}"]`)?.value?.trim() || "",
        unit: document.querySelector(`.sv-ts-u[data-idx="${i}"]`)?.value?.trim() || "",
        maxLimit: document.querySelector(`.sv-ts-lim[data-idx="${i}"]`)?.value?.trim() || ""
      }));
      draft.sections = draft.sections.map((sec, si) => ({
        ...sec,
        title: document.querySelector(`.sv-sec-t[data-si="${si}"]`)?.value?.trim() || sec.title,
        items: (sec.items || []).map((it, ii) => {
          const code = document.querySelector(`.sv-chk-c[data-si="${si}"][data-ii="${ii}"]`)?.value?.trim() || it.code;
          return {
            ...it,
            key: code,
            code,
            text: document.querySelector(`.sv-chk-t[data-si="${si}"][data-ii="${ii}"]`)?.value?.trim() || ""
          };
        })
      }));
    };

    document.getElementById("svAddSub").onclick = () => { syncTpl(); draft.subItems.push({ title: "ردیف تعرفه جدید", price: 0 }); renderTpl(); };
    document.querySelectorAll(".sv-si-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.subItems.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddSpec").onclick = () => { syncTpl(); draft.specFields.push({ key: `f_${draft.specFields.length + 1}`, label: "مشخصه جدید" }); renderTpl(); };
    document.querySelectorAll(".sv-sf-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.specFields.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddTest").onclick = () => { syncTpl(); draft.tests.push({ label: "اندازه‌گیری جدید", unit: "", maxLimit: "" }); renderTpl(); };
    document.querySelectorAll(".sv-ts-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.tests.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddSec").onclick = () => { syncTpl(); draft.sections.push({ title: "بخش جدید", items: [] }); renderTpl(); };
    document.querySelectorAll(".sv-del-sec").forEach((b) => { b.onclick = () => { syncTpl(); draft.sections.splice(Number(b.dataset.si), 1); renderTpl(); }; });
    document.querySelectorAll(".sv-add-chk").forEach((b) => {
      b.onclick = () => {
        syncTpl();
        const sec = draft.sections[Number(b.dataset.si)];
        sec.items.push({ key: `C-${Date.now().toString().slice(-3)}`, code: `C-${sec.items.length + 1}`, text: "بند بررسی جدید" });
        renderTpl();
      };
    });
    document.querySelectorAll(".sv-del-chk").forEach((b) => {
      b.onclick = () => { syncTpl(); draft.sections[Number(b.dataset.si)].items.splice(Number(b.dataset.ii), 1); renderTpl(); };
    });

    document.getElementById("svCan").onclick = closeModal;
    document.getElementById("svSav").onclick = async () => {
      syncTpl();
      if (!draft.code || !draft.name) return actions.toast("کد و نام خدمت الزامی است.");
      const payload = { ...draft, customDefined: true };
      if (isEdit) await actions.updateServiceTemplate(svc.id, payload);
      else await actions.saveServiceTemplate(payload);
      closeModal();
    };
  };

  renderTpl();
}

export function showSetLockDateModal(state, actions) {
  const cur = state.workspace?.lockDateShamsi || "";
  openModal(
    "مدیریت قفل دوره مالی",
    `
      <div class="alert alert-blue">ثبت یا ابطال هرگونه سند حسابداری در تاریخ‌های مساوی یا قبل از «تاریخ قفل دوره» متوقف می‌شود. برای باز کردن قفل، کادر را خالی بگذارید.</div>
      <div class="field"><label>تاریخ قفل دوره (شمسی — مثال: 1404/12/29)</label><input class="input input-ltr" id="lkDateInp" value="${escHtml(cur)}" placeholder="خالی = دوره باز" /></div>
    `,
    `<button class="btn btn-outline" id="lkCan">انصراف</button><button class="btn btn-primary" id="lkSav">اعمال تاریخ قفل</button>`
  );
  document.getElementById("lkCan").onclick = closeModal;
  document.getElementById("lkSav").onclick = async () => {
    await actions.setLockDate(toLatinDigits(document.getElementById("lkDateInp").value.trim()));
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
        <div class="field"><label>حق مسکن (ریال)</label><input class="input input-ltr" id="stHousing" value="${escHtml(staffMember.housingAllowance || 0)}" /></div>
        <div class="field"><label>بن خواروبار (ریال)</label><input class="input input-ltr" id="stFood" value="${escHtml(staffMember.foodAllowance || 0)}" /></div>
        <div class="field"><label>حق اولاد (ریال)</label><input class="input input-ltr" id="stChild" value="${escHtml(staffMember.childAllowance || 0)}" /></div>
        <div class="field"><label>شیوه کارمزد بازرسی</label>
          <select class="select" id="stCommMode">
            <option value="PERCENT_GROSS" ${staffMember.commissionMode === "PERCENT_GROSS" ? "selected" : ""}>درصد از کل فاکتور</option>
            <option value="PERCENT_NET" ${staffMember.commissionMode === "PERCENT_NET" ? "selected" : ""}>درصد از خالص</option>
            <option value="FIXED" ${staffMember.commissionMode === "FIXED" ? "selected" : ""}>مبلغ ثابت پرونده</option>
            <option value="HOURLY" ${staffMember.commissionMode === "HOURLY" ? "selected" : ""}>نفر-ساعت</option>
            <option value="PER_STUDENT" ${staffMember.commissionMode === "PER_STUDENT" ? "selected" : ""}>به ازای هر فراگیر</option>
            <option value="NONE" ${staffMember.commissionMode === "NONE" ? "selected" : ""}>بدون کارمزد</option>
          </select>
        </div>
        <div class="field"><label>درصد / مبلغ کارمزد</label><input class="input input-ltr" id="stCommRate" value="${escHtml(staffMember.commissionRate || 0)}" /></div>
        <div class="field"><label>کد پرسنلی</label><input class="input input-ltr" id="stCode" value="${escHtml(staffMember.personnelCode || "")}" /></div>
        <div class="field"><label>شماره حساب / شبا</label><input class="input input-ltr" id="stBank" value="${escHtml(staffMember.bankAccount || "")}" /></div>
      </div>
      <div class="chips-row">
        <label class="chip"><input type="checkbox" id="stInsured" ${staffMember.insured !== false ? "checked" : ""} /> مشمول بیمه تأمین اجتماعی</label>
        <label class="chip"><input type="checkbox" id="stActive" ${staffMember.active !== false ? "checked" : ""} /> کاربر فعال باشد</label>
      </div>
    `,
    `<button class="btn btn-outline" id="stCancel">انصراف</button><button class="btn btn-primary" id="stSave">ذخیره تغییرات</button>`,
    true
  );
  document.getElementById("stCancel").onclick = closeModal;
  document.getElementById("stSave").onclick = async () => {
    const selectedRoles = Array.from(document.querySelectorAll(".st-role-chk:checked")).map((c) => c.value);
    if (!selectedRoles.length) return actions.toast("حداقل یک نقش انتخاب کنید.");
    await actions.updateStaffMember(staffMember, {
      roles: selectedRoles,
      role: selectedRoles[0],
      baseSalary: Math.max(0, parseNum(document.getElementById("stBaseSal").value, 0)),
      housingAllowance: Math.max(0, parseNum(document.getElementById("stHousing").value, 0)),
      foodAllowance: Math.max(0, parseNum(document.getElementById("stFood").value, 0)),
      childAllowance: Math.max(0, parseNum(document.getElementById("stChild").value, 0)),
      commissionMode: document.getElementById("stCommMode").value,
      commissionRate: Math.max(0, parseNum(document.getElementById("stCommRate").value, 0)),
      personnelCode: document.getElementById("stCode").value.trim(),
      bankAccount: document.getElementById("stBank").value.trim(),
      insured: document.getElementById("stInsured").checked,
      active: document.getElementById("stActive").checked
    });
    closeModal();
  };
}

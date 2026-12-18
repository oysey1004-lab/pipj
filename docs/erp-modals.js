import {
  ALL_PERMISSION_KEYS,
  CASE_STAGES,
  CHART_OF_ACCOUNTS,
  COST_CENTERS,
  PERMISSION_DEFS,
  USER_ROLES,
  buildCertificateVerifyUrl,
  canonicalTestLabel,
  computeCaseOverallResult,
  computeCommission,
  computeContractPnl,
  computeInvoiceTotals,
  computePayrollSlip,
  computeProgressStatementNumbers,
  defaultPermissionsForRoles,
  distinctTestIdentifiers,
  distributeAmountExact,
  duplicateTestResultRow,
  effectiveCaseFieldExpenses,
  effectiveContractTotal,
  escHtml,
  evaluateTestItem,
  evaluateTestValue,
  expandEquipmentIdentifiers,
  exportTableToCsv,
  extractCertCodeFromScan,
  formatGroupedNumericInput,
  formatPlainNumber,
  formatRial,
  hasEnteredTestValue,
  imageDataUrlFromBase64,
  isJournalBalanced,
  mergeTemplateTests,
  newDocId,
  nextCaseNo,
  nextContractCode,
  nextCourseCode,
  nextLetterNumber,
  nextMinuteNumber,
  normalizeChecklistAnswer,
  normalizeIdentifierKey,
  normalizeManualResult,
  normalizeReportSidebarLogos,
  normalizeTestLabelKey,
  parseNum,
  parseRosterCsv,
  resolveSealConfig,
  resolveUnifiedInspectionSlots,
  syncAttendeesWithInvoices,
  TAFZILI_PARTY_TYPES,
  buildOpeningBalanceJournalLines,
  collectUnifiedTafziliOptions,
  computeTafziliStatement,
  isTafziliSuggestedAccount,
  tafziliTypeLabelFa,
  toLatinDigits,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";
import {
  filterOptionsForService,
  isAutoElevatorStandardPreset,
  matchesUsageFilter,
  mergeWithInspectionDefaults,
  resolveEffectiveService,
  resolveElevatorFilterForSpecs,
  standardPresetForElevatorFilter,
  syncElevatorSpecsForFilter,
  usageGuidanceFor
} from "./erp-templates.mjs";
import {
  DEFAULT_FISCAL_CONFIG,
  buildTafziliStatementCsvString,
  computeEidiAmount,
  computeSanavatAmount,
  downloadCsvFile,
  parseFiscalConfig
} from "./erp-tax-compliance.mjs";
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
  showReportSidebarLogosModal,
  showSealLayoutStudioModal
} from "./erp-docs-studio.js";

// ==================== MODAL SHELL ====================

function countSigNumChars(str) {
  let c = 0;
  for (const ch of String(str || "")) {
    if ((ch >= "0" && ch <= "9") || (ch >= "۰" && ch <= "۹") || (ch >= "٠" && ch <= "٩") || ch === "-" || ch === "." || ch === "٫") {
      c++;
    }
  }
  return c;
}

export function setFormattedNumericValue(el, rawVal) {
  if (!el) return;
  const allowDec = el.dataset?.decimal === "1";
  const formatted = formatGroupedNumericInput(rawVal == null ? "" : String(rawVal), allowDec);
  el.value = formatted;
}

export function attachThousandSeparatorInputs(root) {
  if (!root || typeof root.querySelectorAll !== "function") return;
  root.querySelectorAll("input.num-sep").forEach((el) => {
    const allowDec = el.dataset?.decimal === "1";
    if (!el.getAttribute("inputmode")) {
      el.setAttribute("inputmode", allowDec ? "decimal" : "numeric");
    }
    const initVal = formatGroupedNumericInput(el.value, allowDec);
    if (initVal !== el.value) el.value = initVal;
    if (el.dataset.numSepBound === "1") return;
    el.dataset.numSepBound = "1";
    el.addEventListener("input", () => {
      const selStart = typeof el.selectionStart === "number" ? el.selectionStart : el.value.length;
      const sigBefore = countSigNumChars(el.value.slice(0, selStart));
      const formatted = formatGroupedNumericInput(el.value, allowDec);
      if (formatted === el.value) return;
      el.value = formatted;
      if (document.activeElement === el && typeof el.setSelectionRange === "function") {
        let count = 0;
        let caret = 0;
        while (caret < formatted.length && count < sigBefore) {
          const ch = formatted[caret];
          if ((ch >= "0" && ch <= "9") || ch === "-" || ch === ".") count++;
          caret++;
        }
        try {
          el.setSelectionRange(caret, caret);
        } catch (_) {}
      }
    });
  });
}

export function openModal(title, bodyHtml, footerHtml = "", wide = false) {
  document.body.classList.remove("printing-cert-report", "printing-cert-fail", "printing-landscape-cert");
  document.body.classList.add("printing-modal");
  const backdrop = document.getElementById("modalBackdrop");
  const panel = backdrop.querySelector(".modal-panel");
  if (panel) panel.style.maxWidth = wide ? "980px" : "";
  document.getElementById("modalTitle").textContent = title;
  const bodyEl = document.getElementById("modalBody");
  bodyEl.innerHTML = bodyHtml;
  document.getElementById("modalFooter").innerHTML = footerHtml;
  attachThousandSeparatorInputs(bodyEl);
  backdrop.classList.add("open");
}

export function closeModal() {
  document.body.classList.remove("printing-cert-report", "printing-cert-fail", "printing-landscape-cert");
  document.body.classList.remove("printing-modal");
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
  const inspServices = mergeWithInspectionDefaults(services || []).filter((s) => s.category === "INSPECTION" || !s.category);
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
      <div class="field" id="mcFilterWrap" style="display:none;">
        <label>کاربری / زیرگروه تخصصی چک‌لیست (اختیاری)</label>
        <select class="select" id="mcEquipFilter"></select>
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
        <div class="field"><label>مبلغ پایه خدمت (ریال)</label><input class="input input-ltr num-sep" id="mcAmount" value="0" /></div>
        <div class="field"><label>آدرس محل اجرای بازرسی</label><input class="input" id="mcAddress" placeholder="نشانی سایت یا کارگاه..." /></div>
      </div>
      <div class="field"><label>توضیحات</label><textarea class="textarea" id="mcDesc" placeholder="شرح اجمالی پرونده..."></textarea></div>
    `,
    `<button class="btn btn-outline" id="mcCancel">انصراف</button><button class="btn btn-primary" id="mcSave">ثبت پرونده</button>`
  );

  const svcSelect = document.getElementById("mcService");
  const amtInput = document.getElementById("mcAmount");
  const filterWrap = document.getElementById("mcFilterWrap");
  const filterSel = document.getElementById("mcEquipFilter");
  const syncServiceMeta = () => {
    const svc = inspServices.find((s) => s.code === svcSelect.value);
    if (svc && Array.isArray(svc.subItems)) {
      const def = svc.subItems.reduce((s, it) => s + (Number(it.price) || 0), 0);
      setFormattedNumericValue(amtInput, def);
    }
    const fOpts = filterOptionsForService(svcSelect.value);
    if (fOpts.length) {
      filterWrap.style.display = "block";
      filterSel.innerHTML = fOpts.map(([k, lbl]) => `<option value="${escHtml(k)}">${escHtml(lbl)}</option>`).join("");
    } else {
      filterWrap.style.display = "none";
      filterSel.innerHTML = "";
    }
  };
  svcSelect.onchange = syncServiceMeta;
  syncServiceMeta();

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
    const lineItems = (svc.subItems && svc.subItems.length)
      ? svc.subItems.map((si) => {
          const tName = si.name || si.title || svc.name || "خدمات بازرسی";
          const uPrice = svc.subItems.length === 1 ? netAmount : (Number(si.price) || 0);
          return { title: tName, description: tName, qty: 1, unit: "مورد", unitPrice: uPrice, total: uPrice, vatApplicable: !ct };
        })
      : [{ title: svc.name || "خدمات بازرسی", description: svc.name || "خدمات بازرسی", qty: 1, unit: "مورد", unitPrice: netAmount, total: netAmount, vatApplicable: !ct }];
    const totals = computeInvoiceTotals(lineItems, 0, vatPct, !ct);
    const rawSpecs = {};
    (svc.specFields || []).forEach((sf) => { if (sf.key) rawSpecs[sf.key] = ""; });
    const chosenFilter = filterSel ? filterSel.value : "";
    const specs = (svc.code === "elevator" && chosenFilter)
      ? syncElevatorSpecsForFilter(chosenFilter, rawSpecs)
      : rawSpecs;

    await actions.createCase({
      caseNo: document.getElementById("mcCaseNo").value.trim(),
      dateShamsi: document.getElementById("mcDate").value.trim(),
      clientId,
      clientName: activeClients.find((c) => c.id === clientId)?.name || "",
      serviceCode: svc.code,
      serviceName: svc.name || svc.code,
      equipTypeFilter: chosenFilter,
      costCenter: ct ? (ct.costCenter || "CONTRACTING") : "INSPECTION",
      stage: 0,
      lineItems,
      subTotal: totals.subTotal,
      discount: 0,
      netAmount: totals.netAmount,
      vatAmount: totals.vatAmount,
      paidAmount: 0,
      payments: [],
      expertId: exp ? exp.id : "",
      expertUid: exp ? (exp.uid || "") : "",
      expertName: exp ? exp.name : "",
      projectAddress: document.getElementById("mcAddress").value.trim(),
      description: document.getElementById("mcDesc").value.trim(),
      specs,
      instrumentIds: [],
      testResults: mergeTemplateTests([], svc.tests || []),
      contractId: ct ? ct.id : "",
      contractCode: ct ? ct.contractCode : "",
      contractTitle: ct ? ct.title : ""
    });
    closeModal();
  };
}

export function showEditCaseInvoiceModal(caseItem, state, actions, backCb = null) {
  const { workspace } = state;
  const defaultVat = !caseItem.contractId;
  let items = Array.isArray(caseItem.lineItems) && caseItem.lineItems.length
    ? JSON.parse(JSON.stringify(caseItem.lineItems)).map((it) => ({
        ...it,
        vatApplicable: it.vatApplicable !== undefined ? Boolean(it.vatApplicable) : defaultVat
      }))
    : [{ title: caseItem.serviceName || "خدمات بازرسی", description: caseItem.serviceName || "", qty: 1, unit: "مورد", unitPrice: Number(caseItem.netAmount) || 0, total: Number(caseItem.netAmount) || 0, vatApplicable: defaultVat }];
  let discount = Number(caseItem.discount) || 0;
  let applyVat = (Number(caseItem.vatAmount) || 0) > 0 || !caseItem.contractId;
  const vatRate = Number(workspace?.vatPercent ?? 10);

  const renderInv = () => {
    const totals = computeInvoiceTotals(items, discount, applyVat ? vatRate : 0, defaultVat);

    openModal(
      `ویرایش فاکتور / ردیف‌های پرونده ${caseItem.caseNo}`,
      `
        <div class="section-header" style="margin-bottom:8px;">
          <strong>ردیف‌های خدمات و تعرفه‌ها</strong>
          <button type="button" class="btn btn-outline btn-sm" id="ciAddRow">+ ردیف جدید</button>
        </div>
        <div class="table-wrap" style="margin-bottom:10px;">
          <table>
            <thead><tr><th>شرح خدمت</th><th>تعداد</th><th>واحد</th><th>فی (ریال)</th><th>مالیات</th><th>جمع</th><th></th></tr></thead>
            <tbody>
              ${items.map((it, i) => {
                const lineTot = Math.round((Number(it.qty) || 1) * (Number(it.unitPrice) || 0));
                return `
                  <tr>
                    <td><input class="input ci-desc" data-idx="${i}" value="${escHtml(it.description || it.title || "")}" /></td>
                    <td><input class="input input-ltr num-sep ci-qty" data-decimal="1" data-idx="${i}" style="width:82px;" value="${escHtml(it.qty || 1)}" /></td>
                    <td><input class="input ci-unit" data-idx="${i}" style="width:72px;" value="${escHtml(it.unit || "مورد")}" /></td>
                    <td><input class="input input-ltr num-sep ci-price" data-idx="${i}" style="width:128px;" value="${escHtml(it.unitPrice || 0)}" /></td>
                    <td style="text-align:center;"><input type="checkbox" class="ci-vat" data-idx="${i}" ${it.vatApplicable !== false ? "checked" : ""} title="مشمول ارزش افزوده" /></td>
                    <td><strong>${formatRial(lineTot, "")}</strong></td>
                    <td><button type="button" class="btn btn-outline btn-sm ci-del" data-idx="${i}" style="color:var(--crimson);">✕</button></td>
                  </tr>
                `;
              }).join("")}
            </tbody>
          </table>
        </div>
        <div class="grid-3">
          <div class="field"><label>تخفیف (ریال)</label><input class="input input-ltr num-sep" id="ciDiscount" value="${escHtml(discount)}" /></div>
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
          جمع ناخالص: <strong>${formatRial(totals.subTotal)}</strong> • خالص: <strong>${formatRial(totals.netAmount)}</strong> (مشمول: ${formatRial(totals.taxableNet, "")} / معاف: ${formatRial(totals.exemptNet, "")}) • مالیات: <strong>${formatRial(totals.vatAmount)}</strong> • جمع کل: <strong>${formatRial(totals.grandTotal)}</strong>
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
        const desc = document.querySelector(`.ci-desc[data-idx="${i}"]`)?.value ?? (it.description || it.title);
        const qty = Math.max(0.01, parseNum(document.querySelector(`.ci-qty[data-idx="${i}"]`)?.value, 1));
        const unit = document.querySelector(`.ci-unit[data-idx="${i}"]`)?.value || "مورد";
        const unitPrice = Math.max(0, parseNum(document.querySelector(`.ci-price[data-idx="${i}"]`)?.value, 0));
        const vatApplicable = !!document.querySelector(`.ci-vat[data-idx="${i}"]`)?.checked;
        return { title: desc, description: desc, qty, unit, unitPrice, total: Math.round(qty * unitPrice), vatApplicable };
      });
      discount = Math.max(0, parseNum(document.getElementById("ciDiscount")?.value, 0));
      applyVat = !!document.getElementById("ciVatChk")?.checked;
    };

    document.getElementById("ciAddRow").onclick = () => {
      syncRows();
      items.push({ title: "خدمت تکمیلی", description: "خدمت تکمیلی", qty: 1, unit: "مورد", unitPrice: 0, total: 0, vatApplicable: defaultVat });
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
    document.querySelectorAll(".ci-vat").forEach((chk) => {
      chk.onchange = () => { syncRows(); renderInv(); };
    });
    document.getElementById("ciVatChk").onchange = () => { syncRows(); renderInv(); };
    document.getElementById("ciDiscount").onchange = () => { syncRows(); renderInv(); };
    document.getElementById("ciCancel").onclick = () => { if (backCb) backCb(); else closeModal(); };
    document.getElementById("ciSave").onclick = async () => {
      syncRows();
      const finalTotals = computeInvoiceTotals(items, discount, applyVat ? vatRate : 0, defaultVat);
      const upd = {
        lineItems: items,
        subTotal: finalTotals.subTotal,
        discount: finalTotals.discount,
        netAmount: finalTotals.netAmount,
        vatAmount: finalTotals.vatAmount,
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
        <div class="field"><label>مبلغ دریافتی (ریال) *</label><input class="input input-ltr num-sep" id="rpAmt" value="${Math.round(maxDue)}" /></div>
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
  const template = resolveEffectiveService(caseItem.serviceCode, services);
  let photos = await actions.loadCasePhotos(caseItem.id);
  let projectPlans = await actions.loadCaseProjectPlans(caseItem.id);
  const canField = Boolean(perm.canEditCaseField);
  const canFin = Boolean(perm.canEditCaseFinance);
  const canSeal = Boolean(perm.canCustomizeSeals);
  const canNc = canField || Boolean(perm.canContractOps);

  let activeTab = !canField && canFin
    ? "FINANCE"
    : (canFin && Number(caseItem.stage) <= 1 ? "FINANCE" : "FIELD");

  let usageFilter = caseItem.serviceCode === "elevator"
    ? resolveElevatorFilterForSpecs(
        caseItem.equipTypeFilter || "",
        caseItem.specs?.equipmentType || "",
        caseItem.specs?.inspectionKind || ""
      )
    : (caseItem.equipTypeFilter || "");
  let showAllSections = false;
  let draftVisitDate = caseItem.visitDateShamsi || todayShamsi();
  let draftGps = caseItem.gpsCoords || "";
  let draftOverall = caseItem.overallResult || "";
  let draftEquipmentId = caseItem.equipmentId || "";
  let draftHours = caseItem.hoursWorked || 4;
  let draftNote = caseItem.inspectorNote || "";
  let draftInstrumentSet = new Set(Array.isArray(caseItem.instrumentIds) ? caseItem.instrumentIds : []);
  let draftSpecs = { ...(caseItem.specs || {}) };
  let draftChecklist = {};
  Object.entries(caseItem.checklistAnswers || {}).forEach(([k, v]) => {
    const norm = normalizeChecklistAnswer(v);
    if (norm) draftChecklist[k] = norm;
  });
  let draftChecklistNotes = { ...(caseItem.checklistNotes || {}) };
  let draftInspSig = caseItem.inspectorSignature || "";
  let draftClientSig = caseItem.clientSignature || "";
  let draftPlanB64 = caseItem.projectPlanImageBase64 || "";
  let draftPlanTitle = caseItem.projectPlanTitle || "";
  let draftIncludePlan = caseItem.includeProjectPlanInReport !== false;
  let draftIncludeLic = caseItem.includeCompanyLicenseInReport !== false;

  let identifierFilter = "";
  let showBatchAddPanel = false;
  const tplTests = template?.tests || [];
  let draftTests = mergeTemplateTests(caseItem.testResults, tplTests);

  let inspPad = null;
  let clientPad = null;

  const isManualOverallChoice = (val) => val === "مشروط به رفع نقص" || val === "CONDITIONAL";
  const normalizeOverallDisplay = (val) => {
    if (val === "PASS") return "تأیید و منطبق با استاندارد";
    if (val === "FAIL") return "عدم انطباق / نیازمند اصلاح";
    if (val === "CONDITIONAL") return "مشروط به رفع نقص";
    return val || "";
  };
  draftOverall = normalizeOverallDisplay(draftOverall);

  const captureFieldDraft = () => {
    const vEl = document.getElementById("cfVisitDate");
    if (!vEl) return;
    draftVisitDate = vEl.value.trim();
    draftGps = document.getElementById("cfGps")?.value?.trim() ?? draftGps;
    draftOverall = normalizeOverallDisplay(document.getElementById("cfOverall")?.value ?? draftOverall);
    draftEquipmentId = document.getElementById("cfEquipId")?.value ?? draftEquipmentId;
    draftHours = document.getElementById("cfHours")?.value ?? draftHours;
    draftNote = document.getElementById("cfNote")?.value?.trim() ?? draftNote;
    draftInstrumentSet = new Set(Array.from(document.querySelectorAll(".cf-inst-chk:checked")).map((c) => c.value));
    const equipTagEl = document.getElementById("cfEquipTag");
    if (equipTagEl) {
      const tagVal = equipTagEl.value.trim();
      if (tagVal) draftSpecs.equipmentTag = tagVal;
      else delete draftSpecs.equipmentTag;
    }
    document.querySelectorAll(".cf-spec-val").forEach((inp) => {
      draftSpecs[inp.dataset.specKey] = inp.value;
    });
    document.querySelectorAll(".cf-test-id").forEach((inp) => {
      const idx = Number(inp.dataset.idx);
      if (draftTests[idx]) draftTests[idx].identifier = inp.value;
    });
    document.querySelectorAll(".cf-test-note").forEach((inp) => {
      const idx = Number(inp.dataset.idx);
      if (draftTests[idx]) draftTests[idx].note = inp.value;
    });
    document.querySelectorAll(".cf-test-lim").forEach((inp) => {
      const idx = Number(inp.dataset.idx);
      if (draftTests[idx]) draftTests[idx].limit = inp.value;
    });
    document.querySelectorAll(".cf-test-val").forEach((inp) => {
      const idx = Number(inp.dataset.idx);
      if (draftTests[idx]) {
        const cleanVal = inp.value.trim();
        draftTests[idx].value = cleanVal;
        draftTests[idx].measured = cleanVal;
        const ev = evaluateTestItem(draftTests[idx]);
        draftTests[idx].status = ev.status === "PASS" || ev.status === "FAIL" ? ev.status : "";
      }
    });
    document.querySelectorAll(".cf-test-manual").forEach((inp) => {
      const idx = Number(inp.dataset.idx);
      if (draftTests[idx]) {
        const normM = normalizeManualResult(inp.value);
        draftTests[idx].manualResult = normM;
        draftTests[idx].value = normM;
        const ev = evaluateTestItem(draftTests[idx]);
        draftTests[idx].status = ev.status === "PASS" || ev.status === "FAIL" || ev.status === "NA" ? ev.status : "";
      }
    });
    document.querySelectorAll(".cf-chk-ans").forEach((sel) => {
      const norm = normalizeChecklistAnswer(sel.value);
      if (norm) draftChecklist[sel.dataset.key] = norm;
      else delete draftChecklist[sel.dataset.key];
    });
    document.querySelectorAll(".cf-chk-note").forEach((inp) => {
      const val = inp.value.trim();
      if (val) draftChecklistNotes[inp.dataset.key] = val;
      else delete draftChecklistNotes[inp.dataset.key];
    });
    if (inspPad) draftInspSig = inspPad.serialize();
    if (clientPad) draftClientSig = clientPad.serialize();
    const planTitleEl = document.getElementById("cfPlanTitle");
    if (planTitleEl) draftPlanTitle = planTitleEl.value.trim();
    const incPlanEl = document.getElementById("cfIncludePlan");
    if (incPlanEl) draftIncludePlan = Boolean(incPlanEl.checked);
    const incLicEl = document.getElementById("cfIncludeLic");
    if (incLicEl) draftIncludeLic = Boolean(incLicEl.checked);
    if (!isManualOverallChoice(draftOverall)) {
      draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
    }
  };

  const buildLiveDraftCase = () => ({
    ...caseItem,
    visitDateShamsi: draftVisitDate || caseItem.visitDateShamsi || todayShamsi(),
    gpsCoords: draftGps,
    equipTypeFilter: usageFilter,
    equipmentId: draftEquipmentId,
    instrumentIds: Array.from(draftInstrumentSet),
    specs: { ...draftSpecs },
    testResults: draftTests.map((t) => ({ ...t })),
    checklistAnswers: { ...draftChecklist },
    checklistNotes: { ...draftChecklistNotes },
    inspectorNote: draftNote,
    overallResult: isManualOverallChoice(draftOverall)
      ? "مشروط به رفع نقص"
      : (computeCaseOverallResult(draftTests, draftChecklist) || draftOverall),
    hoursWorked: Math.max(0, parseNum(draftHours, 0)),
    inspectorSignature: draftInspSig,
    clientSignature: draftClientSig,
    projectPlanImageBase64: draftPlanB64,
    projectPlanTitle: draftPlanTitle,
    includeProjectPlanInReport: draftIncludePlan,
    includeCompanyLicenseInReport: draftIncludeLic
  });

  const openEditCommissionDialog = () => {
    const wsObj = state.workspace || workspace || {};
    const matchedExp = (staff || []).find(
      (s) => (caseItem.expertId && s.id === caseItem.expertId) || (caseItem.expertUid && s.uid === caseItem.expertUid)
    );
    const autoSuggested = computeCommission(
      matchedExp,
      caseItem.netAmount,
      effectiveCaseFieldExpenses(caseItem),
      parseNum(draftHours, caseItem.hoursWorked || 4),
      0,
      wsObj?.defaultCommPercent
    );
    openModal(
      `ویرایش کارمزد کارشناس (${caseItem.caseNo})`,
      `
        <div class="muted" style="margin-bottom:8px;">
          کارشناس: <strong>${escHtml(caseItem.expertName || "تعیین‌نشده")}</strong><br/>
          خالص فروش: ${formatRial(caseItem.netAmount)} • هزینه‌های پروژه: ${formatRial(effectiveCaseFieldExpenses(caseItem))}
        </div>
        <div class="field">
          <label>مبلغ کارمزد کارشناس (ریال)</label>
          <input class="input input-ltr num-sep" id="cfCommInput" value="${escHtml(Math.round(Number(caseItem.commissionAmount) || 0))}" />
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="cfCommAutoBtn">محاسبه خودکار طبق تعرفه (${formatRial(autoSuggested)})</button>
        <div class="alert alert-blue" style="margin-top:10px;margin-bottom:0;font-size:0.8rem;">
          ویرایش کارمزد تا آخرین مرحله (حتی پس از صدور گواهینامه نهایی) فعال است و در صورت وجود سند قبلی، تعدیل حسابداری خودکار ثبت می‌شود.
        </div>
      `,
      `<button type="button" class="btn btn-outline" id="cfCommCancel">انصراف</button><button type="button" class="btn btn-primary" id="cfCommSave">ذخیره کارمزد</button>`
    );
    document.getElementById("cfCommCancel").onclick = renderModal;
    document.getElementById("cfCommAutoBtn").onclick = () => {
      const inp = document.getElementById("cfCommInput");
      if (inp) inp.value = formatGroupedNumericInput(String(Math.round(autoSuggested)));
    };
    document.getElementById("cfCommSave").onclick = async () => {
      const nextVal = Math.max(0, parseNum(document.getElementById("cfCommInput").value, 0));
      await actions.updateCaseCommission(caseItem, nextVal);
      renderModal();
    };
  };

  const openAddCaseExpenseDialog = () => {
    openModal(
      `ثبت هزینه پروژه (${caseItem.caseNo})`,
      `
        <div class="field"><label>شرح هزینه *</label><input class="input" id="cfExpTitle" placeholder="ایاب و ذهاب، ابزار مصرفی، اسکان..." /></div>
        <div class="grid-2">
          <div class="field"><label>مبلغ (ریال) *</label><input class="input input-ltr num-sep" id="cfExpAmt" value="0" /></div>
          <div class="field"><label>تاریخ (شمسی)</label><input class="input input-ltr" id="cfExpDate" value="${escHtml(todayShamsi())}" /></div>
        </div>
      `,
      `<button type="button" class="btn btn-outline" id="cfExpCancel">انصراف</button><button type="button" class="btn btn-primary" id="cfExpSave">ثبت و صدور سند</button>`
    );
    document.getElementById("cfExpCancel").onclick = renderModal;
    document.getElementById("cfExpSave").onclick = async () => {
      const title = document.getElementById("cfExpTitle").value.trim();
      const amount = Math.max(0, parseNum(document.getElementById("cfExpAmt").value, 0));
      const expDate = document.getElementById("cfExpDate").value.trim() || todayShamsi();
      if (!title || amount <= 0) return actions.toast("شرح و مبلغ معتبر وارد کنید.");
      await actions.addCaseExpense(caseItem, title, amount, expDate);
      renderModal();
    };
  };

  const renderModal = () => {
    const st = CASE_STAGES.find((s) => s.step === Number(caseItem.stage)) || CASE_STAGES[0];
    const total = (Number(caseItem.netAmount) || 0) + (Number(caseItem.vatAmount) || 0);
    const balance = Math.max(0, total - (Number(caseItem.paidAmount) || 0));
    const sections = template?.sections || [];
    const specDefs = template?.specFields || [];
    const filterOpts = filterOptionsForService(caseItem.serviceCode);
    const guidance = usageGuidanceFor(caseItem.serviceCode, usageFilter);
    const usageFilteredTests = draftTests
      .map((t, idx) => ({ t, idx }))
      .filter(({ t }) => matchesUsageFilter(t.equipTypeFilter, usageFilter, showAllSections));
    const hiddenEnteredTests = !showAllSections && usageFilter
      ? draftTests
          .map((t, idx) => ({ t, idx }))
          .filter(({ t }) => !matchesUsageFilter(t.equipTypeFilter, usageFilter, false) && hasEnteredTestValue(t))
      : [];
    const distinctIds = distinctTestIdentifiers(usageFilteredTests.map((x) => x.t));
    const activeIdKey =
      identifierFilter && distinctIds.some((id) => normalizeIdentifierKey(id) === normalizeIdentifierKey(identifierFilter))
        ? normalizeIdentifierKey(identifierFilter)
        : "";
    const visibleTests = activeIdKey
      ? usageFilteredTests.filter(({ t }) => normalizeIdentifierKey(t.identifier) === activeIdKey)
      : usageFilteredTests;
    const stdLabelSet = new Set(tplTests.map((t) => normalizeTestLabelKey(canonicalTestLabel(t.label))));
    const labelCounts = new Map();
    draftTests.forEach((t) => {
      const lbl = normalizeTestLabelKey(t.label);
      labelCounts.set(lbl, (labelCounts.get(lbl) || 0) + 1);
    });
    const visibleSections = sections.filter((sec) => matchesUsageFilter(sec.equipTypeFilter, usageFilter, showAllSections));
    const labInstruments = (equipment || []).filter((e) => e.equipmentKind === "LAB_INSTRUMENT");
    const roAttr = canField ? "" : "disabled";

    const ws = state.workspace || workspace || {};
    const matchedExpert = (staff || []).find(
      (s) => (caseItem.expertId && s.id === caseItem.expertId) || (caseItem.expertUid && s.uid === caseItem.expertUid)
    );
    const expertDigitalSig = matchedExpert?.signatureImageBase64 || "";
    const reportSealCfg = resolveSealConfig(ws, "INSPECTION_REPORT");
    const stampSpec = reportSealCfg?.elements?.COMPANY_STAMP || { visible: true };
    const stampPlaceLabel = !stampSpec.visible
      ? "مهر: غیرفعال"
      : (reportSealCfg.stampAttachment === "CERTIFICATE" ? "مهر: الصاق روی گواهینامه ✓" : "مهر: الصاق روی امضاها ✓");
    const computeLiveSlotCount = (inspStroke, cliStroke) => resolveUnifiedInspectionSlots(reportSealCfg, ws, {
      useDigitalStamp: true,
      expertSigStroke: inspStroke,
      clientSigStroke: cliStroke,
      expertDigitalSigBase64: expertDigitalSig,
      sellerSignerName: caseItem.expertName || "",
      clientSignerName: caseItem.clientName || "",
      isEditorPreview: false
    }).length;
    const activeSlotCount = computeLiveSlotCount(draftInspSig, draftClientSig);
    const sidebarLogoCount = normalizeReportSidebarLogos(ws?.reportSidebarLogos || []).length;

    const tabsBar = canFin
      ? `
        <div class="chips-row">
          <button class="chip ${activeTab === "FIELD" ? "active" : ""}" id="tabFieldBtn">۱. بازرسی میدانی، عکس و امضا</button>
          <button class="chip ${activeTab === "FINANCE" ? "active" : ""}" id="tabFinBtn">۲. مالی، چاپ PDF، اعزام و پیمان</button>
        </div>
      `
      : `<div class="alert alert-blue">حالت دسترسی بازرس: ثبت اطلاعات بازرسی میدانی، عکس واترمارک‌دار، مشخصات فنی و امضا</div>`;

    const renderSpecInput = (sf, idx) => {
      const curVal = draftSpecs[sf.key] ?? "";
      const fType = sf.fieldType || "text";
      const opts = Array.isArray(sf.options) ? sf.options : [];
      if (fType === "sel" && opts.length) {
        const hasCur = curVal && opts.includes(curVal);
        return `
          <select class="select cf-spec-val" data-spec-key="${escHtml(sf.key)}" ${roAttr}>
            <option value="">-- انتخاب --</option>
            ${!hasCur && curVal ? `<option value="${escHtml(curVal)}" selected>${escHtml(curVal)}</option>` : ""}
            ${opts.map((o) => `<option value="${escHtml(o)}" ${o === curVal ? "selected" : ""}>${escHtml(o)}</option>`).join("")}
          </select>
        `;
      }
      if (fType === "combo" && opts.length) {
        const dlId = `dl_spec_${idx}`;
        return `
          <input class="input cf-spec-val" list="${dlId}" data-spec-key="${escHtml(sf.key)}" value="${escHtml(curVal)}" ${roAttr} />
          <datalist id="${dlId}">${opts.map((o) => `<option value="${escHtml(o)}"></option>`).join("")}</datalist>
        `;
      }
      return `<input class="input cf-spec-val" data-spec-key="${escHtml(sf.key)}" value="${escHtml(curVal)}" ${roAttr} />`;
    };

    const fieldHtml = `
      ${!canField ? `<div class="alert alert-amber">حالت مشاهده گزارش میدانی (ویرایش نیازمند دسترسی بازرسی فنی است)</div>` : ""}

      ${filterOpts.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <div class="grid-2" style="align-items:end;">
            <div class="field" style="margin-bottom:0;">
              <label>فیلتر کاربری / نوع سیستم (استاندارد)</label>
              <select class="select" id="cfUsageFilter" ${roAttr}>
                ${filterOpts.map(([k, lbl]) => `<option value="${escHtml(k)}" ${k === usageFilter ? "selected" : ""}>${escHtml(lbl)}</option>`).join("")}
              </select>
            </div>
            <label style="display:flex;align-items:center;gap:6px;margin-bottom:8px;">
              <input type="checkbox" id="cfShowAllSec" ${showAllSections ? "checked" : ""} /> نمایش همه بخش‌ها و تست‌ها (${toPersianDigits(sections.length)} بخش)
            </label>
          </div>
          ${guidance ? `<div class="alert alert-blue" style="margin-top:8px;margin-bottom:0;font-size:0.8rem;">${escHtml(guidance)}</div>` : ""}
        </div>
      ` : ""}

      <div class="grid-3">
        <div class="field"><label>تاریخ بازدید میدانی</label><input class="input input-ltr" id="cfVisitDate" value="${escHtml(draftVisitDate)}" ${roAttr} /></div>
        <div class="field">
          <label>مختصات GPS</label>
          <div style="display:flex;gap:6px;">
            <input class="input input-ltr" id="cfGps" value="${escHtml(draftGps)}" placeholder="29.61,52.53" ${roAttr} />
            ${canField ? `<button class="btn btn-outline btn-sm" id="cfGpsBtn" type="button">GPS</button>` : ""}
          </div>
        </div>
        <div class="field">
          <label>نتیجه کلی بازرسی (تعیین خودکار از آزمون‌ها و چک‌لیست)</label>
          <select class="select" id="cfOverall" ${roAttr}>
            <option value="" ${!draftOverall ? "selected" : ""}>-- در حال ارزیابی --</option>
            <option value="تأیید و منطبق با استاندارد" ${draftOverall === "تأیید و منطبق با استاندارد" ? "selected" : ""}>تأیید و منطبق با استاندارد (✓)</option>
            <option value="مشروط به رفع نقص" ${draftOverall === "مشروط به رفع نقص" ? "selected" : ""}>مشروط به رفع نقص</option>
            <option value="عدم انطباق / نیازمند اصلاح" ${draftOverall === "عدم انطباق / نیازمند اصلاح" ? "selected" : ""}>عدم انطباق / نیازمند اصلاح (✕)</option>
          </select>
        </div>
      </div>

      <div class="grid-3">
        <div class="field">
          <label>تجهیز اصلی مورد بازرسی</label>
          <select class="select" id="cfEquipId" ${roAttr}>
            <option value="">-- انتخاب تجهیز --</option>
            ${(equipment || []).map((eq) => `<option value="${escHtml(eq.id)}" ${eq.id === draftEquipmentId ? "selected" : ""}>${escHtml(eq.name)} (${escHtml(eq.qrCode)})</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>شناسه / کد پلاک تجهیز اصلی (درج در گزارش)</label>
          <input class="input" id="cfEquipTag" placeholder="مثلاً: POST-01، تابلو MDF-1" value="${escHtml(draftSpecs.equipmentTag || "")}" ${roAttr} />
        </div>
        <div class="field"><label>ساعت کار میدانی</label><input class="input input-ltr" id="cfHours" value="${escHtml(draftHours)}" ${roAttr} /></div>
      </div>

      ${canFin ? `
        <div class="card" style="background:var(--surface-alt);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:14px;flex-wrap:wrap;font-size:0.84rem;">
            <span>هزینه‌های پروژه (${toPersianDigits((caseItem.caseExpenses || []).length)} مورد): <strong>${formatRial(effectiveCaseFieldExpenses(caseItem))}</strong></span>
            <span>کارمزد کارشناس: <strong style="color:var(--amber);">${formatRial(Number(caseItem.commissionAmount) || 0)}</strong></span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" class="btn btn-outline btn-sm" id="cfFieldAddExpBtn">+ ثبت هزینه پروژه</button>
            <button type="button" class="btn btn-outline btn-sm" id="cfFieldEditCommBtn">ویرایش کارمزد</button>
          </div>
        </div>
      ` : ""}

      ${labInstruments.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong style="display:block;margin-bottom:6px;font-size:0.86rem;">تجهیزات کالیبره مورداستفاده در این بازرسی:</strong>
          <div class="chips-row" style="margin-bottom:0;">
            ${labInstruments.map((inst) => `
              <label class="chip" style="display:inline-flex;align-items:center;gap:6px;">
                <input type="checkbox" class="cf-inst-chk" value="${escHtml(inst.id)}" ${draftInstrumentSet.has(inst.id) ? "checked" : ""} ${roAttr} />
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
            ${specDefs.map((sf, i) => `
              <div class="field" style="margin-bottom:6px;">
                <label>${escHtml(sf.label)}</label>
                ${renderSpecInput(sf, i)}
              </div>
            `).join("")}
          </div>
        </div>
      ` : ""}

      <div class="card" style="background:var(--surface-alt);">
        <div class="section-header" style="margin-bottom:8px;flex-wrap:wrap;gap:8px;">
          <div>
            <strong>اندازه‌گیری‌ها و تست‌های فنی (${toPersianDigits(visibleTests.length)} مورد)</strong>
            ${distinctIds.length ? `<div class="muted" style="font-size:0.75rem;">${toPersianDigits(distinctIds.length)} شناسه تجهیز ثبت‌شده</div>` : ""}
          </div>
          ${canField ? `<button type="button" class="btn btn-outline btn-sm" id="cfToggleBatchAddBtn">+ افزودن مجدد / تجهیز جدید</button>` : ""}
        </div>

        ${distinctIds.length ? `
          <div class="chips-row" style="margin-bottom:10px;">
            <button type="button" class="chip cf-id-chip ${!activeIdKey ? "active" : ""}" data-id-val="">همه موارد (${toPersianDigits(usageFilteredTests.length)})</button>
            ${distinctIds.map((idLbl) => {
              const idKey = normalizeIdentifierKey(idLbl);
              const cnt = usageFilteredTests.filter(({ t }) => normalizeIdentifierKey(t.identifier) === idKey).length;
              return `<button type="button" class="chip cf-id-chip ${activeIdKey === idKey ? "active" : ""}" data-id-val="${escHtml(idLbl)}">${escHtml(idLbl)} (${toPersianDigits(cnt)})</button>`;
            }).join("")}
          </div>
        ` : ""}

        ${showBatchAddPanel && canField ? `
          <div id="cfBatchAddPanel" style="border:1px solid var(--primary);border-radius:8px;padding:10px;margin-bottom:12px;background:var(--surface);">
            <strong style="display:block;font-size:0.86rem;margin-bottom:8px;color:var(--primary-dark);">افزودن مجدد تجهیز (تابلو برق، RCD، چاه ارت کمکی و...) یا آزمون سفارشی</strong>
            <div class="grid-2">
              <div class="field" style="margin-bottom:6px;">
                <label>حالت افزودن</label>
                <select class="select" id="cfBatchMode">
                  ${(tplTests.length || draftTests.length) ? `<option value="SINGLE">تکرار یک آزمون مشخص</option>` : ""}
                  ${usageFilteredTests.length ? `<option value="PACK">بسته کامل آزمون‌های بخش فعال (${toPersianDigits(usageFilteredTests.length)} آزمون)</option>` : ""}
                  <option value="CUSTOM">تعریف آزمون / تجهیز سفارشی</option>
                </select>
              </div>
              <div class="field" id="cfBatchSingleWrap" style="margin-bottom:6px;">
                <label>انتخاب آزمون مرجع</label>
                <select class="select" id="cfBatchSingleIdx">
                  ${(tplTests.length ? tplTests : draftTests).map((bt, bi) => `<option value="${bi}">${escHtml(bt.label)}</option>`).join("")}
                </select>
              </div>
            </div>
            <div id="cfBatchCustomWrap" style="display:none;">
              <div class="grid-3">
                <div class="field" style="margin-bottom:6px;"><label>عنوان آزمون / تجهیز *</label><input class="input" id="cfBatchCustomLabel" placeholder="مثلاً: تست مقاومت عایقی فیدر" /></div>
                <div class="field" style="margin-bottom:6px;">
                  <label>نوع ارزیابی</label>
                  <select class="select" id="cfBatchCustomOp">
                    <option value="<=">&lt;=</option>
                    <option value=">=">&gt;=</option>
                    <option value="<">&lt;</option>
                    <option value=">">&gt;</option>
                    <option value="==">==</option>
                    <option value="manual">چشمی / کیفی (manual)</option>
                  </select>
                </div>
                <div class="field" style="margin-bottom:6px;"><label>واحد و حد مجاز</label><div style="display:flex;gap:4px;"><input class="input" id="cfBatchCustomUnit" placeholder="Ω/mA" style="width:45%;" /><input class="input input-ltr" id="cfBatchCustomLimit" placeholder="حد" style="width:55%;" /></div></div>
              </div>
            </div>
            <div class="grid-3">
              <div class="field" style="margin-bottom:6px;"><label>شناسه تجهیز / پیشوند تگ</label><input class="input" id="cfBatchBaseId" placeholder="مثلاً: تابلو MDF یا RCD یا چاه ارت کمکی" /></div>
              <div class="field" style="margin-bottom:6px;"><label>تعداد تکرار (۱ تا ۲۰)</label><input class="input input-ltr" type="number" min="1" max="20" id="cfBatchCount" value="1" /></div>
              <div class="field" style="margin-bottom:6px;"><label>محل استقرار / توضیح مشترک</label><input class="input" id="cfBatchNote" placeholder="اختیاری" /></div>
            </div>
            <div style="display:flex;gap:8px;justify-content:flex-end;margin-top:6px;">
              <button type="button" class="btn btn-outline btn-sm" id="cfBatchCancelBtn">انصراف</button>
              <button type="button" class="btn btn-primary btn-sm" id="cfBatchConfirmBtn">افزودن به لیست آزمون‌ها</button>
            </div>
          </div>
        ` : ""}

        ${hiddenEnteredTests.length ? `
          <div class="alert alert-amber" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
            <span style="font-size:0.82rem;">⚠️ <strong>${toPersianDigits(hiddenEnteredTests.length)}</strong> آزمون خارج از فیلتر فعلی دارای مقدار ثبت‌شده است و در گزارش چاپ می‌شود.</span>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              <button type="button" class="btn btn-outline btn-sm" id="cfShowAllHiddenBtn">نمایش همه بخش‌ها</button>
              ${canField ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" id="cfClearHiddenTestsBtn">پاک کردن موارد خارج از فیلتر</button>` : ""}
            </div>
          </div>
        ` : ""}

        ${visibleTests.length ? visibleTests.map(({ t, idx }) => {
          const isManual = String(t.operator || "").trim().toLowerCase() === "manual";
          const curLim = t.limit || t.defaultLimit || t.maxLimit || t.minLimit || "";
          const limText = isManual
            ? `کنترل چشمی / دستی: ${curLim || "-"}`
            : (t.operator && curLim)
              ? `حد مجاز: ${t.operator} ${curLim} ${t.unit || ""}`
              : `حد مجاز: ${t.minLimit || t.limit || "-"} تا ${t.maxLimit || "-"} ${t.unit || ""}`;
          const lblTrim = normalizeTestLabelKey(t.label);
          const canDelRow = canField && ((labelCounts.get(lblTrim) || 0) > 1 || !stdLabelSet.has(lblTrim));
          const ev = evaluateTestItem(t);
          const normManual = isManual ? normalizeManualResult(t.manualResult !== undefined ? t.manualResult : t.value) : "";
          const hasEntered = hasEnteredTestValue(t);
          const badgeCls = ev.status === "PASS"
            ? "badge-emerald"
            : ev.status === "FAIL"
              ? "badge-crimson"
              : ev.status === "NA"
                ? "badge-slate"
                : ev.labelFa
                  ? "badge-blue"
                  : "badge-slate";
          const badgeTxt = ev.labelFa || "ثبت نشده";
          return `
            <div style="border-bottom:1px solid var(--border);padding-bottom:10px;margin-bottom:10px;">
              <div class="list-row" style="margin-bottom:6px;gap:8px;flex-wrap:wrap;">
                <div>
                  <strong style="font-size:0.88rem;">${escHtml(t.label)}</strong>
                  ${t.identifier ? `<span class="badge badge-teal" style="margin-right:6px;">شناسه: ${escHtml(t.identifier)}</span>` : ""}
                  <span class="badge ${badgeCls} cf-test-badge" data-idx="${idx}" style="margin-right:6px;">${escHtml(badgeTxt)}</span>
                  <div class="muted" style="font-size:0.76rem;">${escHtml(limText)}</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  ${canField && hasEntered ? `<button type="button" class="btn btn-outline btn-sm cf-test-clear" data-idx="${idx}" style="color:var(--crimson);">پاک کردن</button>` : ""}
                  ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-test-dup" data-idx="${idx}">+ افزودن مجدد</button>` : ""}
                  ${canDelRow ? `<button type="button" class="btn btn-outline btn-sm cf-test-del" data-idx="${idx}" style="color:var(--crimson);">حذف</button>` : ""}
                </div>
              </div>
              <div class="grid-2" style="margin-bottom:6px;">
                <input class="input cf-test-id" data-idx="${idx}" placeholder="شناسه تجهیز / کد نقطه (مثلاً: MDP-01، RCD-2، چاه ارت کمکی ۱)" value="${escHtml(t.identifier || "")}" ${roAttr} />
                <input class="input cf-test-note" data-idx="${idx}" placeholder="محل استقرار / توضیح تجهیز (اختیاری)" value="${escHtml(t.note || "")}" ${roAttr} />
              </div>
              ${isManual ? `
                <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;">
                  <button type="button" class="chip cf-manual-chip ${normManual === "قبول" ? "active" : ""}" data-idx="${idx}" data-val="قبول" ${roAttr}>قبول ✓</button>
                  <button type="button" class="chip cf-manual-chip ${normManual === "مردود" ? "active" : ""}" data-idx="${idx}" data-val="مردود" ${roAttr}>مردود ✕</button>
                  <button type="button" class="chip cf-manual-chip ${normManual === "عدم شمول" ? "active" : ""}" data-idx="${idx}" data-val="عدم شمول" ${roAttr}>عدم شمول</button>
                  <input class="input cf-test-manual" data-idx="${idx}" style="flex:1;min-width:180px;min-height:38px;" placeholder="یا شرح مشاهده/نتیجه دستی (مثلاً: سالم و بدون نشتی)..." value="${escHtml(normManual)}" ${roAttr} />
                </div>
              ` : `
                <div class="grid-2" style="align-items:center;">
                  <input class="input input-ltr cf-test-val" data-idx="${idx}" placeholder="مقدار اندازه‌گیری (${escHtml(t.unit || "-")})" value="${escHtml(t.value ?? t.measured ?? "")}" ${roAttr} />
                  <input class="input input-ltr cf-test-lim" data-idx="${idx}" placeholder="حد مجاز (${escHtml(t.operator || "<=")})" value="${escHtml(curLim)}" ${roAttr} />
                </div>
              `}
            </div>
          `;
        }).join("") : `<div class="muted" style="font-size:0.84rem;">آزمونی مطابق فیلتر انتخابی یافت نشد؛ برای تعریف یا افزودن از «افزودن مجدد / تجهیز جدید» استفاده کنید.</div>`}
      </div>

      ${visibleSections.length ? `
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;flex-wrap:wrap;gap:8px;">
            <strong>چک‌لیست استاندارد بازرسی (${toPersianDigits(visibleSections.length)} بخش)</strong>
            ${canField ? `
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button type="button" class="btn btn-outline btn-sm" id="cfAllChkPassBtn" style="color:var(--emerald);">همه منطبق ✓</button>
                <button type="button" class="btn btn-outline btn-sm" id="cfAllChkClearBtn" style="color:var(--crimson);">پاک کردن همه</button>
              </div>
            ` : ""}
          </div>
          ${visibleSections.map((sec, secIdx) => {
            const secItems = sec.items || [];
            const passCnt = secItems.filter((it) => normalizeChecklistAnswer(draftChecklist[it.key || it.code]) === "منطبق").length;
            const failCnt = secItems.filter((it) => normalizeChecklistAnswer(draftChecklist[it.key || it.code]) === "نامنطبق").length;
            return `
              <div style="margin-bottom:12px;">
                <div class="list-row" style="margin-bottom:6px;gap:6px;flex-wrap:wrap;">
                  <div style="font-weight:700;color:var(--primary-dark);">${escHtml(sec.title)}</div>
                  <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                    <span class="badge badge-teal cf-sec-cnt" data-sec-idx="${secIdx}">✓ ${toPersianDigits(passCnt)} / ✕ ${toPersianDigits(failCnt)}</span>
                    ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-sec-pass" data-sec-idx="${secIdx}" style="min-height:30px;padding:2px 8px;color:var(--emerald);">تأیید بخش ✓</button>` : ""}
                    ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-sec-clear" data-sec-idx="${secIdx}" style="min-height:30px;padding:2px 8px;color:var(--crimson);">پاک</button>` : ""}
                  </div>
                </div>
                ${secItems.map((it) => {
                  const k = it.key || it.code;
                  const ans = normalizeChecklistAnswer(draftChecklist[k] || "");
                  const noteVal = draftChecklistNotes[k] || "";
                  return `
                    <div style="padding:6px 0;border-bottom:1px dashed var(--border);">
                      <div class="list-row" style="gap:8px;">
                        <div style="flex:1;">
                          <div style="font-size:0.85rem;">${it.code ? `<span class="muted" style="font-size:0.75rem;">[${escHtml(it.code)}]</span> ` : ""}${escHtml(it.text)}</div>
                          ${it.standardRef ? `<div class="muted" style="font-size:0.73rem;">مرجع: ${escHtml(it.standardRef)}</div>` : ""}
                        </div>
                        <select class="select cf-chk-ans" data-key="${escHtml(k)}" data-sec-idx="${secIdx}" style="width:146px;min-height:36px;" ${roAttr}>
                          <option value="" ${!ans ? "selected" : ""}>-- بدون پاسخ --</option>
                          <option value="منطبق" ${ans === "منطبق" ? "selected" : ""}>منطبق ✓</option>
                          <option value="نامنطبق" ${ans === "نامنطبق" ? "selected" : ""}>نامنطبق ✕</option>
                          <option value="عدم شمول" ${ans === "عدم شمول" ? "selected" : ""}>عدم شمول</option>
                        </select>
                      </div>
                      <input class="input cf-chk-note" data-key="${escHtml(k)}" style="margin-top:4px;min-height:32px;font-size:0.78rem;padding:4px 8px;" placeholder="مشاهده / توضیح بند (اختیاری)..." value="${escHtml(noteVal)}" ${roAttr} />
                    </div>
                  `;
                }).join("")}
              </div>
            `;
          }).join("")}
        </div>
      ` : ""}

      <div class="field"><label>توضیحات فنی کارشناس</label><textarea class="textarea" id="cfNote" ${roAttr}>${escHtml(draftNote)}</textarea></div>

      <div class="card" style="background:var(--surface-alt);">
        <div class="section-header" style="margin-bottom:8px;">
          <strong>عکس‌های واترمارک‌دار پرونده (${toPersianDigits(photos.length)})</strong>
          ${canField ? `
            <label class="btn btn-outline btn-sm" style="cursor:pointer;">
              + افزودن عکس / دوربین
              <input type="file" accept="image/*" capture="environment" id="cfPhotoInput" style="display:none;" />
            </label>
          ` : ""}
        </div>
        <div class="photo-grid" id="cfPhotoGrid">
          ${photos.map((ph) => {
            const canDelPh = perm.isAdmin || (canField && ph.createdByUid === state.uid);
            return `
              <div class="photo-card">
                <img src="data:image/jpeg;base64,${escHtml(ph.thumbnailBase64)}" alt="${escHtml(ph.caption)}" />
                <div class="photo-meta">
                  <div style="display:flex;gap:4px;align-items:center;margin-bottom:4px;">
                    <input class="input cf-ph-cap" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;font-size:0.78rem;padding:4px 6px;" value="${escHtml(ph.caption || "مستندات")}" ${roAttr} />
                    ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-ph-save" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;padding:2px 8px;">ثبت</button>` : ""}
                    ${canDelPh ? `<button type="button" class="btn btn-outline btn-sm cf-ph-del" data-ph-id="${escHtml(ph.id)}" style="min-height:32px;padding:2px 8px;color:var(--crimson);">✕</button>` : ""}
                  </div>
                  <div class="muted">${toPersianDigits(ph.capturedAtShamsi || "")}</div>
                </div>
              </div>
            `;
          }).join("") || `<div class="muted">عکسی ثبت نشده است.</div>`}
        </div>
      </div>

      <div class="card" style="background:var(--surface-alt);border:1px solid var(--border);margin-bottom:10px;">
        <div class="section-header" style="margin-bottom:8px;flex-wrap:wrap;gap:8px;">
          <div>
            <strong>نقشه‌های پروژه (${toPersianDigits(projectPlans.length + (draftPlanB64 ? 1 : 0))} مورد) و پیوست مجوزهای شرکت بازرسی</strong>
            <div class="muted" style="font-size:0.76rem;margin-top:2px;">
              می‌توانید چند نقشه/پلان را هم‌زمان انتخاب کنید تا به‌صورت صفحات مستقل در انتهای گزارش فنی چاپ شوند.
            </div>
          </div>
          ${canField ? `
            <label class="btn btn-outline btn-sm" style="cursor:pointer;">
              + افزودن نقشه / پلان پروژه (تکی یا چندتایی)
              <input type="file" accept="image/*" multiple id="cfPlanInput" style="display:none;" />
            </label>
          ` : ""}
        </div>
        ${draftPlanB64 ? `
          <div class="list-card" style="margin-bottom:8px;">
            <div class="section-header" style="margin-bottom:6px;">
              <strong>نقشه ثبت‌شده قبلی (پرونده)</strong>
              ${canField ? `<button type="button" class="btn btn-outline btn-sm" id="cfPlanDelBtn" style="color:var(--crimson);">حذف نقشه</button>` : ""}
            </div>
            <div class="field" style="margin-bottom:8px;">
              <label>عنوان / توضیح نقشه پروژه</label>
              <input class="input" id="cfPlanTitle" value="${escHtml(draftPlanTitle)}" placeholder="مثلاً: نقشه جانمایی چاه‌های ارت و مسیر کابل‌کشی کارگاه" ${roAttr} />
            </div>
            <div style="background:#fff;border:1px solid var(--border);border-radius:10px;padding:8px;text-align:center;">
              <img src="${escHtml(imageDataUrlFromBase64(draftPlanB64, "image/jpeg"))}" alt="نقشه پروژه" style="max-height:200px;max-width:100%;object-fit:contain;border-radius:6px;" />
            </div>
          </div>
        ` : `<input type="hidden" id="cfPlanTitle" value="${escHtml(draftPlanTitle)}" />`}
        ${projectPlans.map((pl, idx) => `
          <div class="list-card" style="margin-bottom:8px;">
            <div class="section-header" style="margin-bottom:6px;flex-wrap:wrap;gap:8px;">
              <strong>نقشه ${toPersianDigits(idx + 1)}: ${escHtml(pl.title || "نقشه پروژه")}</strong>
              <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
                <label class="chip" style="cursor:pointer;">
                  <input type="checkbox" class="cf-plan-inc" data-plan-id="${escHtml(pl.id)}" ${pl.includeInReport !== false ? "checked" : ""} ${canField ? "" : "disabled"} />
                  چاپ در گزارش
                </label>
                ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-plan-save" data-plan-id="${escHtml(pl.id)}">ذخیره عنوان</button>` : ""}
                ${canField ? `<button type="button" class="btn btn-outline btn-sm cf-plan-del" data-plan-id="${escHtml(pl.id)}" style="color:var(--crimson);">حذف</button>` : ""}
              </div>
            </div>
            <div class="field" style="margin-bottom:8px;">
              <label>عنوان / توضیح نقشه پروژه</label>
              <input class="input cf-plan-title-item" data-plan-id="${escHtml(pl.id)}" value="${escHtml(pl.title || "")}" ${roAttr} />
            </div>
            ${pl.imageBase64 ? `
              <div style="background:#fff;border:1px solid var(--border);border-radius:10px;padding:8px;text-align:center;">
                <img src="${escHtml(imageDataUrlFromBase64(pl.imageBase64, "image/jpeg"))}" alt="${escHtml(pl.title || "نقشه پروژه")}" style="max-height:200px;max-width:100%;object-fit:contain;border-radius:6px;" />
              </div>
            ` : ""}
          </div>
        `).join("")}
        ${!draftPlanB64 && !projectPlans.length ? `<div class="muted" style="margin-bottom:8px;">هنوز نقشه پروژه‌ای برای این پرونده پیوست نشده است.</div>` : ""}
        <div class="chips-row" style="gap:8px;">
          <label class="chip" style="cursor:pointer;">
            <input type="checkbox" id="cfIncludePlan" ${draftIncludePlan ? "checked" : ""} ${canField ? "" : "disabled"} />
            افزودن صفحات نقشه پروژه در انتهای گزارش فنی ارزیابی
          </label>
          <label class="chip" style="cursor:pointer;">
            <input type="checkbox" id="cfIncludeLic" ${draftIncludeLic ? "checked" : ""} ${canField ? "" : "disabled"} />
            افزودن مجوزهای شرکت بازرسی در انتهای گزارش فنی ارزیابی
            ${(() => {
              const activeLicCnt = (state.inspectionLicenses || []).filter((l) => l.includeInReport !== false && l.imageBase64).length +
                (workspace?.inspectionLicenseImageBase64 ? 1 : 0);
              if (activeLicCnt === 0) return " (در تنظیمات شرکت آپلود نشده)";
              if (workspace?.includeLicenseInInspectionReport === false) return " (در تنظیمات شرکت غیرفعال است)";
              return ` (${toPersianDigits(activeLicCnt)} مورد آماده ✓)`;
            })()}
          </label>
        </div>
      </div>

      <div class="card" style="background:var(--surface-alt);border:1px solid var(--border);margin-bottom:10px;">
        <div class="section-header" style="margin-bottom:6px;flex-wrap:wrap;gap:8px;">
          <div>
            <strong>بخش مهر و امضاهای بازرسی و گواهینامه</strong>
            <div class="muted" style="font-size:0.76rem;margin-top:2px;">
              در گواهینامه خروجی، فقط یک کادر یکپارچه چاپ می‌شود و بر اساس امضاهای واردشده با خط‌چین عمودی تقسیم می‌گردد.
            </div>
          </div>
          <span class="badge badge-teal" id="cfActiveSigCountBadge">${toPersianDigits(activeSlotCount)} امضای فعال</span>
        </div>

        <div class="grid-2" style="margin-bottom:10px;">
          <div style="background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:8px;">
            <div class="list-row" style="margin-bottom:6px;">
              <div>
                <strong style="font-size:0.84rem;">امضای بازرس مسئول</strong>
                ${expertDigitalSig ? `<div class="muted" style="font-size:0.72rem;">امضای پروفایل کارشناس موجود است ✓</div>` : ""}
              </div>
              ${canField ? `<button class="btn btn-outline btn-sm" type="button" id="clearInspSig">پاک کردن</button>` : ""}
            </div>
            <div class="sig-box"><canvas class="sig-canvas" id="inspSigCanvas"></canvas></div>
          </div>
          <div style="background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:8px;">
            <div class="list-row" style="margin-bottom:6px;">
              <strong style="font-size:0.84rem;">امضای نماینده کارفرما</strong>
              ${canField ? `<button class="btn btn-outline btn-sm" type="button" id="clearClientSig">پاک کردن</button>` : ""}
            </div>
            <div class="sig-box"><canvas class="sig-canvas" id="clientSigCanvas"></canvas></div>
          </div>
        </div>

        <div style="background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:8px 10px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:8px;">
          <div>
            <div style="font-weight:700;font-size:0.8rem;color:var(--primary-dark);">${escHtml(stampPlaceLabel)}</div>
            <div class="muted" style="font-size:0.74rem;">
              مدیر فنی: ${ws?.techDirectorSignatureBase64 ? "ثبت‌شده ✓" : "ثبت نشده"}  •  مدیرعامل: ${ws?.directorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"}
            </div>
          </div>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfSealFieldRepBtn">چیدمان و تنظیم مهر</button>` : ""}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" class="btn btn-primary btn-sm" id="cfPrintFieldRepBtn">چاپ گزارش فنی / گواهینامه A4</button>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfLogosFieldRepBtn">لوگوهای کادر سمت راست (${toPersianDigits(sidebarLogoCount)})</button>` : ""}
          ${canNc ? `<button type="button" class="btn btn-outline btn-sm" id="cfQuickNcBtn">+ ثبت عدم انطباق (NC)</button>` : ""}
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
          ${canNc ? `<button class="btn btn-outline" id="cfQuickNcBtn2">+ عدم انطباق (NC)</button>` : ""}
        </div>

        <div class="chips-row" style="margin-top:12px;margin-bottom:0;">
          <button type="button" class="btn btn-primary btn-sm" id="cfPrintInvBtn">چاپ پیش‌فاکتور / فاکتور</button>
          <button type="button" class="btn btn-outline btn-sm" id="cfMoadianBtn">مشخصات مؤدیان فاکتور</button>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfSealInvBtn">محل مهر فاکتور</button>` : ""}
          <button type="button" class="btn btn-outline btn-sm" id="cfPrintCtrBtn">چاپ قرارداد خدمات</button>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfSealCtrBtn">محل مهر قرارداد</button>` : ""}
          <button type="button" class="btn btn-outline btn-sm" id="cfPrintBtn">چاپ گزارش فنی QR</button>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfSealRepBtn">چیدمان مهر گواهینامه</button>` : ""}
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="cfLogosRepBtn">لوگوهای کادر سمت راست</button>` : ""}
          ${perm.isAdmin ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" id="cfDelCaseBtn">حذف پرونده</button>` : ""}
        </div>

        ${caseItem.trackingCode ? `<div class="alert alert-emerald" style="margin-top:10px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;"><span>کد رهگیری گواهینامه آنلاین: <strong style="direction:ltr;">${escHtml(caseItem.trackingCode)}</strong> • اعتبار تا ${toPersianDigits(caseItem.validUntilShamsi || "-")}</span><button type="button" class="btn btn-outline btn-sm" id="cfCopyVerifyLinkBtn">کپی لینک استعلام QR</button></div>` : ""}
      </div>

      ${(() => {
        const caseExps = Array.isArray(caseItem.caseExpenses) ? caseItem.caseExpenses : [];
        const totalCaseExp = effectiveCaseFieldExpenses(caseItem);
        const curComm = Math.max(0, Number(caseItem.commissionAmount) || 0);
        const netProfit = (Number(caseItem.netAmount) || 0) - curComm - totalCaseExp;
        return `
          <div class="card">
            <div class="section-header" style="margin-bottom:8px;">
              <div>
                <strong>کارمزد کارشناس و هزینه‌های اجرایی پروژه</strong>
                <div class="muted" style="font-size:0.76rem;">کارمزد در تمام مراحل (حتی پس از صدور گواهینامه نهایی) قابل ویرایش است</div>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button type="button" class="btn btn-outline btn-sm" id="cfEditCommBtn">ویرایش کارمزد</button>
                <button type="button" class="btn btn-primary btn-sm" id="cfAddExpBtn">+ افزودن هزینه پروژه</button>
              </div>
            </div>

            <div class="list-row" style="background:var(--surface-alt);border-radius:8px;padding:10px 12px;margin-bottom:10px;">
              <div>
                <div class="muted" style="font-size:0.78rem;">کارمزد کارشناس (${escHtml(caseItem.expertName || "تعیین‌نشده")})</div>
                <strong style="color:var(--amber);font-size:0.96rem;">${formatRial(curComm)}</strong>
              </div>
              <div style="text-align:left;">
                <div class="muted" style="font-size:0.78rem;">جمع هزینه‌های پروژه (${toPersianDigits(caseExps.length)} مورد)</div>
                <strong>${formatRial(totalCaseExp)}</strong>
              </div>
            </div>

            ${caseExps.length
              ? caseExps.map((ex, idx) => `
                <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
                  <span>${escHtml(ex.title)} <span class="muted">(${toPersianDigits(ex.dateShamsi || "")})</span></span>
                  <div style="display:flex;gap:6px;align-items:center;">
                    <strong>${formatRial(ex.amount)}</strong>
                    <button type="button" class="btn btn-outline btn-sm" data-del-caseexp="${idx}" style="color:var(--crimson);">✕</button>
                  </div>
                </div>
              `).join("")
              : (Number(caseItem.fieldExpenseAmount) || 0) > 0
                ? `<div class="muted" style="padding:4px 0;">هزینه میدانی ثبت‌شده فعلی: <strong>${formatRial(caseItem.fieldExpenseAmount)}</strong></div>`
                : `<div class="muted" style="padding:4px 0;">هزینه‌ای برای این پروژه ثبت نشده است.</div>`}

            <div class="list-row" style="margin-top:10px;padding-top:8px;border-top:1px solid var(--border);">
              <span class="muted">سود خالص پرونده (پس از کارمزد و هزینه‌ها):</span>
              <strong style="color:${netProfit >= 0 ? "var(--emerald)" : "var(--crimson)"};">${formatRial(netProfit)}</strong>
            </div>
          </div>
        `;
      })()}
    `;

    openModal(
      `پرونده ${caseItem.caseNo} — ${caseItem.clientName}`,
      `${tabsBar}${activeTab === "FIELD" ? fieldHtml : financeHtml}`,
      activeTab === "FIELD" && canField
        ? `<button class="btn btn-outline" id="cfClose">بستن</button><button class="btn btn-primary" id="cfSaveField">ذخیره اطلاعات بازرسی میدانی</button>`
        : `<button class="btn btn-outline" id="cfClose">بستن</button>`,
      true
    );

    document.getElementById("cfClose").onclick = closeModal;
    const fBtn = document.getElementById("tabFieldBtn");
    const finBtn = document.getElementById("tabFinBtn");
    if (fBtn) fBtn.onclick = () => { activeTab = "FIELD"; renderModal(); };
    if (finBtn) finBtn.onclick = () => { captureFieldDraft(); activeTab = "FINANCE"; renderModal(); };

    if (activeTab === "FIELD") {
      const inspCanvasEl = document.getElementById("inspSigCanvas");
      const clientCanvasEl = document.getElementById("clientSigCanvas");
      inspPad = createSignaturePad(inspCanvasEl, draftInspSig);
      clientPad = createSignaturePad(clientCanvasEl, draftClientSig);
      const refreshLiveSigBadge = () => {
        if (inspPad) draftInspSig = inspPad.serialize();
        if (clientPad) draftClientSig = clientPad.serialize();
        const badgeEl = document.getElementById("cfActiveSigCountBadge");
        if (badgeEl) {
          badgeEl.textContent = `${toPersianDigits(computeLiveSlotCount(draftInspSig, draftClientSig))} امضای فعال`;
        }
      };
      if (inspCanvasEl) inspCanvasEl.addEventListener("pointerup", () => setTimeout(refreshLiveSigBadge, 0));
      if (clientCanvasEl) clientCanvasEl.addEventListener("pointerup", () => setTimeout(refreshLiveSigBadge, 0));
      const clrInsp = document.getElementById("clearInspSig");
      if (clrInsp) clrInsp.onclick = () => { inspPad.clear(); draftInspSig = ""; refreshLiveSigBadge(); };
      const clrCli = document.getElementById("clearClientSig");
      if (clrCli) clrCli.onclick = () => { clientPad.clear(); draftClientSig = ""; refreshLiveSigBadge(); };

      const filterEl = document.getElementById("cfUsageFilter");
      if (filterEl) {
        filterEl.onchange = () => {
          captureFieldDraft();
          usageFilter = filterEl.value;
          if (caseItem.serviceCode === "elevator" && usageFilter) {
            draftSpecs = syncElevatorSpecsForFilter(usageFilter, draftSpecs);
          }
          renderModal();
        };
      }
      if (caseItem.serviceCode === "elevator") {
        ["equipmentType", "inspectionKind"].forEach((specKey) => {
          const specEl = document.querySelector(`.cf-spec-val[data-spec-key="${specKey}"]`);
          if (specEl) {
            specEl.onchange = () => {
              captureFieldDraft();
              const resolved = resolveElevatorFilterForSpecs(
                usageFilter,
                draftSpecs.equipmentType || "",
                draftSpecs.inspectionKind || ""
              );
              usageFilter = resolved;
              const stdPreset = standardPresetForElevatorFilter(resolved);
              if (stdPreset && isAutoElevatorStandardPreset(draftSpecs.appliedStandard || "")) {
                draftSpecs.appliedStandard = stdPreset;
              }
              renderModal();
            };
          }
        });
      }
      const showAllEl = document.getElementById("cfShowAllSec");
      if (showAllEl) {
        showAllEl.onchange = () => {
          captureFieldDraft();
          showAllSections = showAllEl.checked;
          renderModal();
        };
      }

      const gpsBtn = document.getElementById("cfGpsBtn");
      if (gpsBtn) {
        gpsBtn.onclick = () => {
          if (!navigator.geolocation) return actions.toast("مرورگر از GPS پشتیبانی نمی‌کند.");
          navigator.geolocation.getCurrentPosition(
            (pos) => { document.getElementById("cfGps").value = `${pos.coords.latitude.toFixed(5)},${pos.coords.longitude.toFixed(5)}`; },
            () => actions.toast("دسترسی موقعیت مکانی داده نشد.")
          );
        };
      }

      const syncOverallUi = () => {
        const ovEl = document.getElementById("cfOverall");
        if (!ovEl) return;
        if (!isManualOverallChoice(ovEl.value)) {
          const computed = computeCaseOverallResult(draftTests, draftChecklist);
          ovEl.value = computed;
          draftOverall = computed;
        }
      };

      const refreshTestRowUi = (idx) => {
        const t = draftTests[idx];
        if (!t) return;
        const ev = evaluateTestItem(t);
        const badge = document.querySelector(`.cf-test-badge[data-idx="${idx}"]`);
        if (badge) {
          badge.className = `badge ${ev.status === "PASS" ? "badge-emerald" : ev.status === "FAIL" ? "badge-crimson" : ev.status === "NA" ? "badge-slate" : ev.labelFa ? "badge-blue" : "badge-slate"} cf-test-badge`;
          badge.textContent = ev.labelFa || "ثبت نشده";
        }
        syncOverallUi();
      };

      const autoEvalRow = (idx) => {
        const t = draftTests[idx];
        if (!t) return;
        const valInp = document.querySelector(`.cf-test-val[data-idx="${idx}"]`);
        const limInp = document.querySelector(`.cf-test-lim[data-idx="${idx}"]`);
        const curVal = (valInp ? valInp.value : (t.measured ?? t.value ?? "")).trim();
        const curLim = limInp ? limInp.value : t.limit;
        t.value = curVal;
        t.measured = curVal;
        t.limit = curLim;
        const evaluated = evaluateTestItem(t);
        t.status = evaluated.status === "PASS" || evaluated.status === "FAIL" ? evaluated.status : "";
        refreshTestRowUi(idx);
      };

      document.querySelectorAll(".cf-test-val").forEach((inp) => {
        inp.addEventListener("input", () => autoEvalRow(Number(inp.dataset.idx)));
      });
      document.querySelectorAll(".cf-test-lim").forEach((inp) => {
        inp.addEventListener("input", () => autoEvalRow(Number(inp.dataset.idx)));
      });

      document.querySelectorAll(".cf-manual-chip").forEach((chip) => {
        chip.onclick = () => {
          const idx = Number(chip.dataset.idx);
          const t = draftTests[idx];
          if (!t) return;
          const clickedVal = chip.dataset.val || "";
          const curNorm = normalizeManualResult(t.manualResult !== undefined ? t.manualResult : t.value);
          const nextVal = curNorm === clickedVal ? "" : clickedVal;
          t.manualResult = nextVal;
          t.value = nextVal;
          const ev = evaluateTestItem(t);
          t.status = ev.status === "PASS" || ev.status === "FAIL" || ev.status === "NA" ? ev.status : "";
          const inp = document.querySelector(`.cf-test-manual[data-idx="${idx}"]`);
          if (inp) inp.value = nextVal;
          document.querySelectorAll(`.cf-manual-chip[data-idx="${idx}"]`).forEach((b) => {
            b.classList.toggle("active", b.dataset.val === nextVal && !!nextVal);
          });
          refreshTestRowUi(idx);
        };
      });

      document.querySelectorAll(".cf-test-manual").forEach((inp) => {
        inp.addEventListener("input", () => {
          const idx = Number(inp.dataset.idx);
          const t = draftTests[idx];
          if (!t) return;
          const normM = normalizeManualResult(inp.value);
          t.manualResult = normM;
          t.value = normM;
          const ev = evaluateTestItem(t);
          t.status = ev.status === "PASS" || ev.status === "FAIL" || ev.status === "NA" ? ev.status : "";
          document.querySelectorAll(`.cf-manual-chip[data-idx="${idx}"]`).forEach((b) => {
            b.classList.toggle("active", b.dataset.val === normM && !!normM);
          });
          refreshTestRowUi(idx);
        });
      });

      document.querySelectorAll(".cf-test-clear").forEach((btn) => {
        btn.onclick = () => {
          captureFieldDraft();
          const idx = Number(btn.dataset.idx);
          const t = draftTests[idx];
          if (!t) return;
          t.value = "";
          t.measured = "";
          t.manualResult = "";
          t.status = "";
          if (!isManualOverallChoice(draftOverall)) {
            draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          }
          renderModal();
        };
      });

      const showAllHiddenBtn = document.getElementById("cfShowAllHiddenBtn");
      if (showAllHiddenBtn) {
        showAllHiddenBtn.onclick = () => {
          captureFieldDraft();
          showAllSections = true;
          renderModal();
        };
      }
      const clearHiddenBtn = document.getElementById("cfClearHiddenTestsBtn");
      if (clearHiddenBtn) {
        clearHiddenBtn.onclick = () => {
          captureFieldDraft();
          hiddenEnteredTests.forEach(({ t }) => {
            t.value = "";
            t.measured = "";
            t.manualResult = "";
            t.status = "";
          });
          if (!isManualOverallChoice(draftOverall)) {
            draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          }
          actions.toast("مقادیر آزمون‌های خارج از فیلتر پاک شد.");
          renderModal();
        };
      }

      document.querySelectorAll(".cf-chk-ans").forEach((sel) => {
        sel.addEventListener("change", () => {
          const k = sel.dataset.key;
          const norm = normalizeChecklistAnswer(sel.value);
          if (norm) draftChecklist[k] = norm;
          else delete draftChecklist[k];
          const secIdx = Number(sel.dataset.secIdx);
          const sec = visibleSections[secIdx];
          if (sec) {
            const items = sec.items || [];
            const pCnt = items.filter((it) => normalizeChecklistAnswer(draftChecklist[it.key || it.code]) === "منطبق").length;
            const fCnt = items.filter((it) => normalizeChecklistAnswer(draftChecklist[it.key || it.code]) === "نامنطبق").length;
            const cntEl = document.querySelector(`.cf-sec-cnt[data-sec-idx="${secIdx}"]`);
            if (cntEl) cntEl.textContent = `✓ ${toPersianDigits(pCnt)} / ✕ ${toPersianDigits(fCnt)}`;
          }
          syncOverallUi();
        });
      });

      const allChkPassBtn = document.getElementById("cfAllChkPassBtn");
      if (allChkPassBtn) {
        allChkPassBtn.onclick = () => {
          captureFieldDraft();
          visibleSections.forEach((sec) => {
            (sec.items || []).forEach((it) => {
              draftChecklist[it.key || it.code] = "منطبق";
            });
          });
          if (!isManualOverallChoice(draftOverall)) draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          renderModal();
        };
      }
      const allChkClearBtn = document.getElementById("cfAllChkClearBtn");
      if (allChkClearBtn) {
        allChkClearBtn.onclick = () => {
          captureFieldDraft();
          visibleSections.forEach((sec) => {
            (sec.items || []).forEach((it) => {
              delete draftChecklist[it.key || it.code];
            });
          });
          if (!isManualOverallChoice(draftOverall)) draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          renderModal();
        };
      }
      document.querySelectorAll(".cf-sec-pass").forEach((b) => {
        b.onclick = () => {
          captureFieldDraft();
          const sec = visibleSections[Number(b.dataset.secIdx)];
          (sec?.items || []).forEach((it) => { draftChecklist[it.key || it.code] = "منطبق"; });
          if (!isManualOverallChoice(draftOverall)) draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          renderModal();
        };
      });
      document.querySelectorAll(".cf-sec-clear").forEach((b) => {
        b.onclick = () => {
          captureFieldDraft();
          const sec = visibleSections[Number(b.dataset.secIdx)];
          (sec?.items || []).forEach((it) => { delete draftChecklist[it.key || it.code]; });
          if (!isManualOverallChoice(draftOverall)) draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
          renderModal();
        };
      });

      document.querySelectorAll(".cf-id-chip").forEach((chip) => {
        chip.onclick = () => {
          captureFieldDraft();
          const chosen = chip.dataset.idVal || "";
          identifierFilter = normalizeIdentifierKey(identifierFilter) === normalizeIdentifierKey(chosen) ? "" : chosen;
          renderModal();
        };
      });

      document.querySelectorAll(".cf-test-dup").forEach((btn) => {
        btn.onclick = () => {
          captureFieldDraft();
          if (draftTests.length >= 200) {
            return actions.toast("حداکثر ۲۰۰ ردیف آزمون در هر پرونده مجاز است.");
          }
          const idx = Number(btn.dataset.idx);
          draftTests = duplicateTestResultRow(draftTests, idx);
          identifierFilter = "";
          renderModal();
        };
      });

      document.querySelectorAll(".cf-test-del").forEach((btn) => {
        btn.onclick = () => {
          captureFieldDraft();
          const idx = Number(btn.dataset.idx);
          if (idx >= 0 && idx < draftTests.length) {
            draftTests.splice(idx, 1);
            if (!isManualOverallChoice(draftOverall)) draftOverall = computeCaseOverallResult(draftTests, draftChecklist);
            renderModal();
          }
        };
      });

      const toggleBatchBtn = document.getElementById("cfToggleBatchAddBtn");
      if (toggleBatchBtn) {
        toggleBatchBtn.onclick = () => {
          captureFieldDraft();
          showBatchAddPanel = !showBatchAddPanel;
          renderModal();
        };
      }
      const batchCancelBtn = document.getElementById("cfBatchCancelBtn");
      if (batchCancelBtn) {
        batchCancelBtn.onclick = () => {
          captureFieldDraft();
          showBatchAddPanel = false;
          renderModal();
        };
      }
      const batchModeEl = document.getElementById("cfBatchMode");
      if (batchModeEl) {
        const syncBatchVisibility = () => {
          const m = batchModeEl.value;
          const sw = document.getElementById("cfBatchSingleWrap");
          const cw = document.getElementById("cfBatchCustomWrap");
          if (sw) sw.style.display = m === "SINGLE" ? "block" : "none";
          if (cw) cw.style.display = m === "CUSTOM" ? "block" : "none";
        };
        batchModeEl.onchange = syncBatchVisibility;
        syncBatchVisibility();
      }
      const batchConfirmBtn = document.getElementById("cfBatchConfirmBtn");
      if (batchConfirmBtn) {
        batchConfirmBtn.onclick = () => {
          captureFieldDraft();
          const mode = document.getElementById("cfBatchMode")?.value || "CUSTOM";
          const baseId = document.getElementById("cfBatchBaseId")?.value?.trim() || "";
          const count = Math.min(20, Math.max(1, parseInt(document.getElementById("cfBatchCount")?.value || "1", 10) || 1));
          const commonNote = document.getElementById("cfBatchNote")?.value?.trim() || "";
          const activeFilterTag = showAllSections ? "" : usageFilter;

          let templates = [];
          if (mode === "SINGLE") {
            const sIdx = Number(document.getElementById("cfBatchSingleIdx")?.value || 0);
            const pool = tplTests.length ? tplTests : draftTests;
            const picked = pool[sIdx];
            if (picked) {
              templates = [{
                key: picked.key || picked.label,
                label: picked.label,
                unit: picked.unit || "",
                operator: picked.operator || "<=",
                defaultLimit: picked.defaultLimit || picked.limit || "",
                limit: picked.limit || picked.defaultLimit || "",
                minLimit: picked.minLimit || "",
                maxLimit: picked.maxLimit || "",
                value: "",
                measured: "",
                manualResult: "",
                status: "",
                equipTypeFilter: picked.equipTypeFilter || activeFilterTag
              }];
            }
          } else if (mode === "PACK") {
            const seenLabels = new Set();
            templates = usageFilteredTests
              .map(({ t }) => t)
              .filter((t) => {
                const k = String(t.label || "").trim();
                if (!k || seenLabels.has(k)) return false;
                seenLabels.add(k);
                return true;
              })
              .map((t) => ({
                ...t,
                value: "",
                measured: "",
                manualResult: "",
                status: ""
              }));
          } else {
            const cLabel = document.getElementById("cfBatchCustomLabel")?.value?.trim() || "";
            if (!cLabel) return actions.toast("عنوان آزمون سفارشی را وارد کنید.");
            const cOp = document.getElementById("cfBatchCustomOp")?.value || "<=";
            const cUnit = document.getElementById("cfBatchCustomUnit")?.value?.trim() || "";
            const cLimit = document.getElementById("cfBatchCustomLimit")?.value?.trim() || "";
            templates = [{
              key: cLabel,
              label: cLabel,
              unit: cUnit,
              operator: cOp,
              defaultLimit: cLimit,
              limit: cLimit,
              minLimit: "",
              maxLimit: "",
              value: "",
              measured: "",
              manualResult: "",
              status: "",
              equipTypeFilter: activeFilterTag
            }];
          }

          const existingIds = mode === "SINGLE" && templates[0]
            ? draftTests.filter((x) => x.label === templates[0].label).map((x) => x.identifier || "")
            : draftTests.map((x) => x.identifier || "");
          const idTags = expandEquipmentIdentifiers(baseId, count, existingIds);
          const newRows = [];
          for (const tag of idTags) {
            for (const tpl of templates) {
              newRows.push({
                ...tpl,
                identifier: tag,
                note: commonNote
              });
            }
          }
          const cap = Math.max(0, 200 - draftTests.length);
          if (newRows.length > cap) {
            actions.toast(`حداکثر ۲۰۰ ردیف آزمون مجاز است؛ ${toPersianDigits(cap)} ردیف اضافه شد.`);
          }
          if (cap > 0 && newRows.length) {
            draftTests = [...draftTests, ...newRows.slice(0, cap)];
            identifierFilter = "";
            showBatchAddPanel = false;
            renderModal();
          }
        };
      }

      const photoInp = document.getElementById("cfPhotoInput");
      if (photoInp) {
        photoInp.onchange = async (e) => {
          const file = e.target.files?.[0];
          if (!file) return;
          try {
            captureFieldDraft();
            actions.toast("در حال آماده‌سازی و واترمارک عکس...");
            const processed = await processWatermarkedImageFile(file, {
              caseNo: caseItem.caseNo,
              itemLabel: caseItem.serviceName,
              dateShamsi: todayShamsi(),
              timeStr: new Date().toTimeString().slice(0, 5),
              gpsCoords: document.getElementById("cfGps")?.value?.trim() || ""
            });
            await actions.addCasePhoto(caseItem.id, {
              itemKey: "field",
              caption: `بازرسی ${caseItem.caseNo}`,
              gpsCoords: document.getElementById("cfGps")?.value?.trim() || "",
              capturedAtShamsi: todayShamsi(),
              thumbnailBase64: processed.base64
            });
            photos = await actions.loadCasePhotos(caseItem.id);
            renderModal();
          } catch (err) {
            actions.toast(err.message || "خطا در آپلود تصویر");
          }
        };
      }

      document.querySelectorAll(".cf-ph-save").forEach((b) => {
        b.onclick = async () => {
          captureFieldDraft();
          const phId = b.dataset.phId;
          const cap = document.querySelector(`.cf-ph-cap[data-ph-id="${phId}"]`)?.value?.trim() || "";
          await actions.updateCasePhotoCaption(caseItem.id, phId, cap);
          photos = await actions.loadCasePhotos(caseItem.id);
          renderModal();
        };
      });
      document.querySelectorAll(".cf-ph-del").forEach((b) => {
        b.onclick = async () => {
          captureFieldDraft();
          await actions.deleteCasePhoto(caseItem.id, b.dataset.phId);
          photos = await actions.loadCasePhotos(caseItem.id);
          renderModal();
        };
      });

      const planInp = document.getElementById("cfPlanInput");
      if (planInp) {
        planInp.onchange = async (e) => {
          const files = Array.from(e.target.files || []);
          e.target.value = "";
          if (!files.length) return;
          captureFieldDraft();
          actions.toast("در حال پردازش و الصاق نقشه‌های پروژه...");
          let added = 0;
          const baseIdx = projectPlans.length;
          for (let i = 0; i < files.length; i++) {
            try {
              const f = files[i];
              const { base64 } = await fileToCompressedPngOrJpegBase64(f, {
                removeWhiteBg: false,
                maxDim: 1280,
                maxChars: 190000
              });
              const rawName = String(f.name || "").replace(/\.[^.]+$/, "").trim();
              await actions.addCaseProjectPlan(caseItem.id, {
                title: rawName || `نقشه پروژه ${toPersianDigits(baseIdx + i + 1)}`,
                imageBase64: base64,
                sortOrder: baseIdx + i + 1,
                includeInReport: true
              });
              added += 1;
            } catch (_) {}
          }
          if (added > 0) {
            draftIncludePlan = true;
            projectPlans = await actions.loadCaseProjectPlans(caseItem.id);
            actions.toast(`${toPersianDigits(added)} نقشه به پرونده پیوست شد ✓`);
            renderModal();
          } else {
            actions.toast("خطا در پردازش تصاویر نقشه پروژه");
          }
        };
      }
      const planDelBtn = document.getElementById("cfPlanDelBtn");
      if (planDelBtn) {
        planDelBtn.onclick = () => {
          captureFieldDraft();
          draftPlanB64 = "";
          renderModal();
        };
      }
      document.querySelectorAll(".cf-plan-save").forEach((b) => {
        b.onclick = async () => {
          captureFieldDraft();
          const planId = b.dataset.planId;
          const titleEl = document.querySelector(`.cf-plan-title-item[data-plan-id="${planId}"]`);
          const incEl = document.querySelector(`.cf-plan-inc[data-plan-id="${planId}"]`);
          await actions.updateCaseProjectPlan(caseItem.id, planId, {
            title: titleEl?.value?.trim() || "نقشه پروژه",
            includeInReport: incEl ? !!incEl.checked : true
          });
          projectPlans = await actions.loadCaseProjectPlans(caseItem.id);
          actions.toast("عنوان نقشه ذخیره شد ✓");
          renderModal();
        };
      });
      document.querySelectorAll(".cf-plan-inc").forEach((chk) => {
        chk.onchange = async () => {
          captureFieldDraft();
          const planId = chk.dataset.planId;
          await actions.updateCaseProjectPlan(caseItem.id, planId, { includeInReport: !!chk.checked });
          projectPlans = await actions.loadCaseProjectPlans(caseItem.id);
        };
      });
      document.querySelectorAll(".cf-plan-del").forEach((b) => {
        b.onclick = async () => {
          captureFieldDraft();
          await actions.deleteCaseProjectPlan(caseItem.id, b.dataset.planId);
          projectPlans = await actions.loadCaseProjectPlans(caseItem.id);
          renderModal();
        };
      });

      const fieldAddExpBtn = document.getElementById("cfFieldAddExpBtn");
      if (fieldAddExpBtn) {
        fieldAddExpBtn.onclick = () => { captureFieldDraft(); openAddCaseExpenseDialog(); };
      }
      const fieldEditCommBtn = document.getElementById("cfFieldEditCommBtn");
      if (fieldEditCommBtn) {
        fieldEditCommBtn.onclick = () => { captureFieldDraft(); openEditCommissionDialog(); };
      }

      document.getElementById("cfPrintFieldRepBtn").onclick = () => {
        captureFieldDraft();
        printCaseInspectionReport(buildLiveDraftCase(), photos, state, actions, () => renderModal(), projectPlans);
      };
      const sealFieldRepBtn = document.getElementById("cfSealFieldRepBtn");
      if (sealFieldRepBtn) {
        sealFieldRepBtn.onclick = () => {
          captureFieldDraft();
          showSealLayoutStudioModal(state, actions, "INSPECTION_REPORT", () => renderModal(), {
            expertSigStroke: draftInspSig,
            clientSigStroke: draftClientSig,
            expertDigitalSigBase64: expertDigitalSig,
            sellerSignerName: caseItem.expertName || "",
            clientSignerName: caseItem.clientName || ""
          });
        };
      }
      const logosFieldRepBtn = document.getElementById("cfLogosFieldRepBtn");
      if (logosFieldRepBtn) {
        logosFieldRepBtn.onclick = () => showReportSidebarLogosModal(state, actions, () => renderModal());
      }
      const quickNcBtn = document.getElementById("cfQuickNcBtn");
      if (quickNcBtn) quickNcBtn.onclick = () => showCreateNcModal(state, actions, caseItem);

      const saveFieldBtn = document.getElementById("cfSaveField");
      if (saveFieldBtn) {
        saveFieldBtn.onclick = async () => {
          captureFieldDraft();
          const draftSnap = buildLiveDraftCase();
          const newStage = Number(caseItem.stage) < 3 ? 3 : Number(caseItem.stage);
          const payload = {
            stage: newStage,
            visitDateShamsi: draftSnap.visitDateShamsi,
            gpsCoords: draftSnap.gpsCoords,
            equipTypeFilter: draftSnap.equipTypeFilter,
            equipmentId: draftSnap.equipmentId,
            instrumentIds: draftSnap.instrumentIds,
            specs: draftSnap.specs,
            testResults: draftSnap.testResults,
            checklistAnswers: draftSnap.checklistAnswers,
            checklistNotes: draftSnap.checklistNotes,
            inspectorNote: draftSnap.inspectorNote,
            overallResult: draftSnap.overallResult,
            hoursWorked: draftSnap.hoursWorked,
            inspectorSignature: draftSnap.inspectorSignature,
            clientSignature: draftSnap.clientSignature,
            projectPlanImageBase64: draftSnap.projectPlanImageBase64,
            projectPlanTitle: draftSnap.projectPlanTitle,
            includeProjectPlanInReport: draftSnap.includeProjectPlanInReport,
            includeCompanyLicenseInReport: draftSnap.includeCompanyLicenseInReport
          };
          await actions.updateCaseField(caseItem.id, payload, caseItem);
          if (payload.equipmentId && payload.overallResult) {
            await actions.updateEquipmentInspectionStatus(payload.equipmentId, payload.visitDateShamsi, payload.overallResult).catch(() => {});
          }
          Object.assign(caseItem, payload);
          draftOverall = payload.overallResult;
          actions.toast("اطلاعات بازرسی میدانی ثبت شد.");
          renderModal();
        };
      }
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
      const copyVerifyBtn = document.getElementById("cfCopyVerifyLinkBtn");
      if (copyVerifyBtn) {
        copyVerifyBtn.onclick = () => {
          const link = buildCertificateVerifyUrl(caseItem.trackingCode, workspace?.examPortalBaseUrl);
          if (navigator.clipboard?.writeText) navigator.clipboard.writeText(link).catch(() => {});
          actions.toast("لینک استعلام آنلاین گواهینامه کپی شد ✓");
        };
      }

      const renewBtn = document.getElementById("cfRenewBtn");
      if (renewBtn) {
        renewBtn.onclick = async () => {
          await actions.renewCase(caseItem);
          closeModal();
        };
      }

      const quickNcBtn2 = document.getElementById("cfQuickNcBtn2");
      if (quickNcBtn2) quickNcBtn2.onclick = () => showCreateNcModal(state, actions, caseItem);
      document.getElementById("cfPrintInvBtn").onclick = () => printCaseInvoice(caseItem, state, actions, renderModal);
      const moadianBtn = document.getElementById("cfMoadianBtn");
      if (moadianBtn) moadianBtn.onclick = () => showCaseMoadianModal(caseItem, actions, renderModal);
      const sealInvBtn = document.getElementById("cfSealInvBtn");
      if (sealInvBtn) sealInvBtn.onclick = () => showSealLayoutStudioModal(state, actions, "INVOICE", renderModal, {
        expertSigStroke: caseItem.inspectorSignature || "",
        clientSigStroke: caseItem.clientSignature || "",
        sellerSignerName: state.workspace?.directorName || "",
        clientSignerName: caseItem.clientName || ""
      });
      document.getElementById("cfPrintCtrBtn").onclick = () => printCaseContract(caseItem, state, actions, renderModal);
      const sealCtrBtn = document.getElementById("cfSealCtrBtn");
      if (sealCtrBtn) sealCtrBtn.onclick = () => showSealLayoutStudioModal(state, actions, "SERVICE_CONTRACT", renderModal, {
        clientSigStroke: caseItem.clientSignature || "",
        sellerSignerName: state.workspace?.directorName || "",
        clientSignerName: caseItem.clientName || ""
      });
      document.getElementById("cfPrintBtn").onclick = () => printCaseInspectionReport(buildLiveDraftCase(), photos, state, actions, renderModal, projectPlans);
      const sealRepBtn = document.getElementById("cfSealRepBtn");
      if (sealRepBtn) {
        sealRepBtn.onclick = () => {
          const matchedExp = (staff || []).find(
            (s) => (caseItem.expertId && s.id === caseItem.expertId) || (caseItem.expertUid && s.uid === caseItem.expertUid)
          );
          showSealLayoutStudioModal(state, actions, "INSPECTION_REPORT", renderModal, {
            expertSigStroke: caseItem.inspectorSignature || "",
            clientSigStroke: caseItem.clientSignature || "",
            expertDigitalSigBase64: matchedExp?.signatureImageBase64 || "",
            sellerSignerName: caseItem.expertName || "",
            clientSignerName: caseItem.clientName || ""
          });
        };
      }
      const logosRepBtn = document.getElementById("cfLogosRepBtn");
      if (logosRepBtn) logosRepBtn.onclick = () => showReportSidebarLogosModal(state, actions, renderModal);

      const delBtn = document.getElementById("cfDelCaseBtn");
      if (delBtn) {
        delBtn.onclick = async () => {
          if (!confirm(`آیا از حذف کامل پرونده ${caseItem.caseNo} اطمینان دارید؟`)) return;
          await actions.deleteCase(caseItem.id);
          closeModal();
        };
      }

      const editCommBtn = document.getElementById("cfEditCommBtn");
      if (editCommBtn) {
        editCommBtn.onclick = openEditCommissionDialog;
      }

      const addExpBtn = document.getElementById("cfAddExpBtn");
      if (addExpBtn) {
        addExpBtn.onclick = openAddCaseExpenseDialog;
      }

      document.querySelectorAll("[data-del-caseexp]").forEach((b) => {
        b.onclick = async () => {
          const idx = Number(b.dataset.delCaseexp);
          const target = (caseItem.caseExpenses || [])[idx];
          if (target && !confirm(`حذف هزینه «${target.title}» (${formatRial(target.amount)})؟`)) return;
          await actions.removeCaseExpense(caseItem, idx);
          renderModal();
        };
      });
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
        <div class="field"><label>مبلغ اولیه پیمان (ریال)</label><input class="input input-ltr num-sep" id="nctAmt" value="0" /></div>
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
      <div class="grid-3">
        <div class="field"><label>کد کارگاه بیمه پیمان (SSO)</label><input class="input input-ltr" id="nctSsoWs" placeholder="مثال: 0123456789" /></div>
        <div class="field"><label>ردیف پیمان تأمین اجتماعی</label><input class="input input-ltr" id="nctSsoRow" placeholder="مثال: 001" /></div>
        <div class="field"><label>ضریب بیمه ماده ۳۸ (٪)</label><input class="input input-ltr" id="nctSsoCoeff" value="16.67" /></div>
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
      ssoWorkshopCode: document.getElementById("nctSsoWs").value.trim().slice(0, 60),
      ssoContractRowCode: document.getElementById("nctSsoRow").value.trim().slice(0, 60),
      ssoCoefficient: Math.max(0, Math.min(100, parseNum(document.getElementById("nctSsoCoeff").value, 16.67))),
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
        <div class="field"><label>مبلغ اولیه (ریال)</label><input class="input input-ltr num-sep" id="ectAmt" value="${escHtml(contract.initialAmount || 0)}" /></div>
        <div class="field"><label>ضریب فهرست‌بها</label><input class="input input-ltr" id="ectCoeff" value="${escHtml(contract.boqCoefficient || 1)}" /></div>
        <div class="field"><label>تاریخ شروع</label><input class="input input-ltr" id="ectStart" value="${escHtml(contract.startDateShamsi || "")}" /></div>
        <div class="field"><label>تاریخ پایان</label><input class="input input-ltr" id="ectEnd" value="${escHtml(contract.endDateShamsi || "")}" /></div>
        <div class="field"><label>حسن انجام کار (٪)</label><input class="input input-ltr" id="ectPerf" value="${escHtml(contract.performanceRetentionPercent ?? 10)}" /></div>
        <div class="field"><label>بیمه ماده ۳۸ (٪)</label><input class="input input-ltr" id="ectIns" value="${escHtml(contract.insuranceRetentionPercent ?? 5)}" /></div>
        <div class="field"><label>استرداد پیش‌پرداخت (٪)</label><input class="input input-ltr" id="ectPrep" value="${escHtml(contract.prepaymentPercent ?? 0)}" /></div>
        <div class="field"><label>مالیات تکلیفی (٪)</label><input class="input input-ltr" id="ectTax" value="${escHtml(contract.withholdingTaxPercent ?? 0)}" /></div>
        <div class="field"><label>ارزش افزوده (٪)</label><input class="input input-ltr" id="ectVat" value="${escHtml(contract.vatPercent ?? 10)}" /></div>
      </div>
      <div class="grid-3">
        <div class="field"><label>کد کارگاه بیمه پیمان (SSO)</label><input class="input input-ltr" id="ectSsoWs" value="${escHtml(contract.ssoWorkshopCode || "")}" /></div>
        <div class="field"><label>ردیف پیمان تأمین اجتماعی</label><input class="input input-ltr" id="ectSsoRow" value="${escHtml(contract.ssoContractRowCode || "")}" /></div>
        <div class="field"><label>ضریب بیمه ماده ۳۸ (٪)</label><input class="input input-ltr" id="ectSsoCoeff" value="${escHtml(contract.ssoCoefficient ?? 0)}" /></div>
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
      ssoWorkshopCode: document.getElementById("ectSsoWs").value.trim().slice(0, 60),
      ssoContractRowCode: document.getElementById("ectSsoRow").value.trim().slice(0, 60),
      ssoCoefficient: Math.max(0, Math.min(100, parseNum(document.getElementById("ectSsoCoeff").value, 0))),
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
                    <td><input class="input input-ltr num-sep ns-boq-qty" data-decimal="1" data-idx="${i}" style="width:98px;min-height:36px;" value="0" /></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>
        </div>
      ` : ""}
      <div class="grid-3">
        <div class="field"><label>یا مبلغ کارکرد ناخالص دستی (ریال)</label><input class="input input-ltr num-sep" id="nsManualGross" value="0" /></div>
        <div class="field"><label>تعدیل / مابه‌التفاوت (+)</label><input class="input input-ltr num-sep" id="nsAdj" value="0" /></div>
        <div class="field"><label>جریمه / کسر تأخیر (-)</label><input class="input input-ltr num-sep" id="nsPenalty" value="0" /></div>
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
  const canOps = Boolean(perm.canContractOps);
  const canFin = Boolean(perm.canContractFinance);
  const canSeal = Boolean(perm.canCustomizeSeals);
  const canAddLog = canOps || Boolean(perm.canEditCaseField);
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
          ${canOps ? `<button type="button" class="btn btn-outline btn-sm" id="ctEditBtn">ویرایش پیمان</button>` : ""}
          <button type="button" class="btn btn-outline btn-sm" id="ctPrintContractBtn">چاپ قرارداد</button>
          ${canSeal ? `<button type="button" class="btn btn-outline btn-sm" id="ctSealStmtBtn">محل مهر</button>` : ""}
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
          ${canOps ? `<button class="btn btn-primary btn-sm" id="addStmtBtn">+ ثبت صورت‌وضعیت جدید</button>` : ""}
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
                  ${canFin && st.status !== "APPROVED" ? `<button class="btn btn-emerald btn-sm" data-approve-stmt="${escHtml(st.id)}">تأیید و ثبت سند</button>` : ""}
                  ${canFin && st.status === "APPROVED" && due > 0 ? `<button class="btn btn-primary btn-sm" data-pay-stmt="${escHtml(st.id)}" data-due="${due}">دریافت وجه</button>` : ""}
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
            ${canOps ? `<button type="button" class="btn btn-primary btn-sm" id="ctAddBoqBtn">+ ردیف BOQ</button>` : ""}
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
                      <td>${canOps ? `<button type="button" class="btn btn-outline btn-sm ct-del-boq" data-idx="${i}" style="color:var(--crimson);">✕</button>` : ""}</td>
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
            ${canOps ? `<button type="button" class="btn btn-outline btn-sm" id="ctAddAddendumBtn">+ ثبت الحاقیه</button>` : ""}
          </div>
          ${addenda.map((a, i) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <div><strong>${escHtml(a.title)}</strong> <span class="muted">(${toPersianDigits(a.dateShamsi || "")})</span></div>
              <div style="display:flex;gap:8px;align-items:center;">
                <strong>${formatRial(a.amountDelta)}</strong>
                ${canOps ? `<button type="button" class="btn btn-outline btn-sm ct-del-add" data-idx="${i}" style="color:var(--crimson);">✕</button>` : ""}
              </div>
            </div>
          `).join("") || `<div class="muted">الحاقیه‌ای ثبت نشده است.</div>`}
        </div>
      `;
    } else if (activeTab === "SUB") {
      body = `
        <div class="section-header">
          <strong>قراردادها و کارکرد پیمانکاران جزء</strong>
          ${canOps ? `<button class="btn btn-primary btn-sm" id="ctAddSubBtn">+ قرارداد پیمانکار جزء</button>` : ""}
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
                ${canFin ? `<button class="btn btn-outline btn-sm" data-add-sub-stmt="${escHtml(sc.id)}">+ ثبت کارکرد پیمانکار</button>` : ""}
              </div>
              ${scStmts.map((ss) => {
                const sDue = Math.max(0, (Number(ss.netPayable) || 0) - (Number(ss.paidAmount) || 0));
                return `
                  <div class="list-row" style="background:var(--surface-alt);padding:8px 10px;border-radius:10px;margin-top:4px;">
                    <span>کارکرد #${toPersianDigits(ss.statementNo)} (${toPersianDigits(ss.dateShamsi)}) — خالص: <strong>${formatRial(ss.netPayable)}</strong> • مانده: ${formatRial(sDue)}</span>
                    ${sDue > 0 ? (canFin ? `<button class="btn btn-emerald btn-sm" data-pay-sub-stmt="${escHtml(ss.id)}" data-due="${sDue}">پرداخت بانکی</button>` : `<span class="badge badge-amber">در انتظار پرداخت مالی</span>`) : `<span class="badge badge-emerald">تسویه ✓</span>`}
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
                      : (canFin ? `<button class="btn btn-outline btn-sm" data-rel-perf="${escHtml(st.id)}">آزادسازی حسن انجام کار (${formatRial(st.performanceRetention)})</button>` : `<span class="badge badge-amber">حسن انجام کار: ${formatRial(st.performanceRetention)}</span>`)
                  ) : ""}
                  ${(Number(st.insuranceRetention) || 0) > 0 ? (
                    st.insuranceRetentionReleased
                      ? `<span class="badge badge-emerald">بیمه ۳۸ آزاد شد ✓</span>`
                      : (canFin ? `<button class="btn btn-primary btn-sm" data-rel-ins="${escHtml(st.id)}">آزادسازی بیمه ۳۸ (${formatRial(st.insuranceRetention)})</button>` : `<span class="badge badge-amber">بیمه ۳۸: ${formatRial(st.insuranceRetention)}</span>`)
                  ) : ""}
                </div>
              </div>
            </div>
          `).join("") || `<div class="muted">صورت‌وضعیت تأییدشده‌ای با سپرده وجود ندارد.</div>`}
        </div>
        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:8px;">
            <strong>ضمانت‌نامه‌های بانکی پیمان (${toPersianDigits(guarantees.length)})</strong>
            ${canOps ? `<button class="btn btn-outline btn-sm" id="ctAddGuarBtn">+ ضمانت‌نامه بانکی</button>` : ""}
          </div>
          ${guarantees.map((g, i) => `
            <div class="list-row" style="border-bottom:1px dashed var(--border);padding:6px 0;">
              <div><strong>${escHtml(g.typeLabel || g.type)}</strong> — بانک ${escHtml(g.bankName || "-")} • مبلغ: ${formatRial(g.amount)} • سررسید: ${toPersianDigits(g.expiryDateShamsi || "-")}</div>
              ${canOps ? `<button class="btn btn-outline btn-sm ct-del-guar" data-idx="${i}" style="color:var(--crimson);">✕</button>` : ""}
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
          ${canAddLog ? `<button class="btn btn-primary btn-sm" id="addLogBtn">+ گزارش روزانه جدید</button>` : ""}
        </div>
        ${sub.dailyLogs.map((lg) => `
          <div class="list-card">
            <div class="list-row">
              <strong>${toPersianDigits(lg.dateShamsi)} — ${escHtml(lg.supervisorName || "")}</strong>
              <div style="display:flex;gap:6px;align-items:center;">
                <span class="badge badge-teal">نیرو: ${toPersianDigits(lg.manpowerCount || 0)} نفر</span>
                ${canAddLog ? `<button class="btn btn-outline btn-sm" data-log-nc="${escHtml(lg.id)}">ارسال به NC</button>` : ""}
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
    const ctEditBtn = document.getElementById("ctEditBtn");
    if (ctEditBtn) ctEditBtn.onclick = () => showEditContractModal(contract, state, actions, renderModal);
    document.getElementById("ctPrintContractBtn").onclick = () => printContractProject(contract, state, actions, renderModal);
    const sealStmtBtn = document.getElementById("ctSealStmtBtn");
    if (sealStmtBtn) sealStmtBtn.onclick = () => showSealLayoutStudioModal(state, actions, "PROGRESS_STATEMENT", renderModal, {
      sellerSignerName: contract.managerName || state.workspace?.directorName || "",
      clientSignerName: contract.clientName || ""
    });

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
      const addBoqBtn = document.getElementById("ctAddBoqBtn");
      if (addBoqBtn) addBoqBtn.onclick = () => {
        openModal(
          "افزودن ردیف فهرست‌بها (BOQ)",
          `
            <div class="grid-2">
              <div class="field"><label>کد ردیف</label><input class="input input-ltr" id="bqCode" value="${boqItems.length + 1}" /></div>
              <div class="field"><label>واحد</label><input class="input" id="bqUnit" value="واحد" /></div>
            </div>
            <div class="field"><label>شرح عملیات *</label><input class="input" id="bqTitle" /></div>
            <div class="grid-2">
              <div class="field"><label>مقدار *</label><input class="input input-ltr num-sep" data-decimal="1" id="bqQty" value="1" /></div>
              <div class="field"><label>بهای واحد (ریال) *</label><input class="input input-ltr num-sep" id="bqPrice" value="0" /></div>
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
      const addAddendumBtn = document.getElementById("ctAddAddendumBtn");
      if (addAddendumBtn) addAddendumBtn.onclick = () => {
        openModal(
          "ثبت الحاقیه تغییر مبلغ / مدت پیمان",
          `
            <div class="grid-2">
              <div class="field"><label>عنوان الحاقیه *</label><input class="input" id="adTitle" placeholder="الحاقیه شماره ۱" /></div>
              <div class="field"><label>تاریخ الحاقیه</label><input class="input input-ltr" id="adDate" value="${escHtml(todayShamsi())}" /></div>
            </div>
            <div class="field"><label>مبلغ افزایش/کاهش (ریال، برای کاهش منفی بزنید) *</label><input class="input input-ltr num-sep" id="adDelta" value="0" /></div>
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
      const addSubBtn = document.getElementById("ctAddSubBtn");
      if (addSubBtn) addSubBtn.onclick = () => {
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
              <div class="field"><label>مبلغ کل قرارداد جزء (ریال)</label><input class="input input-ltr num-sep" id="sbAmt" value="0" /></div>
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
                <div class="field"><label>مبلغ ناخالص کارکرد (ریال) *</label><input class="input input-ltr num-sep" id="ssGross" value="0" /></div>
                <div class="field"><label>تاریخ</label><input class="input input-ltr" id="ssDate" value="${escHtml(todayShamsi())}" /></div>
                <div class="field"><label>سپرده حسن انجام کار (ریال)</label><input class="input input-ltr num-sep" id="ssRet" value="0" /></div>
                <div class="field"><label>سایر کسورات (ریال)</label><input class="input input-ltr num-sep" id="ssDed" value="0" /></div>
              </div>
            `,
            `<button class="btn btn-outline" id="ssCan">انصراف</button><button class="btn btn-primary" id="ssSav">ثبت و صدور سند هزینه (۵۱۵۰)</button>`
          );
          document.getElementById("ssGross").addEventListener("input", (e) => {
            const g = parseNum(e.target.value, 0);
            setFormattedNumericValue(
              document.getElementById("ssRet"),
              Math.round((g * (Number(sc.retentionPercent) || 0)) / 100)
            );
          });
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
              <div class="field"><label>مبلغ آزادسازی (ریال)</label><input class="input input-ltr num-sep" id="mfAmt" value="${Math.round(Number(st.insuranceRetention) || 0)}" /></div>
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
      const addGuarBtn = document.getElementById("ctAddGuarBtn");
      if (addGuarBtn) addGuarBtn.onclick = () => {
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
              <div class="field"><label>مبلغ ضمانت‌نامه (ریال)</label><input class="input input-ltr num-sep" id="grAmt" value="0" /></div>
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
      const addLogBtn = document.getElementById("addLogBtn");
      if (addLogBtn) addLogBtn.onclick = () => {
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
        <div class="field"><label>شهریه فردی (ریال)</label><input class="input input-ltr num-sep" id="atFee" value="${escHtml(existingAtt?.tuitionFee || 0)}" /></div>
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
  const canManage = Boolean(perm.canManageCourses);
  const canTeach = Boolean(perm.canGradeAndTakeAttendance);
  const canSeal = Boolean(perm.canCustomizeSeals);
  let activeTab = "ATT";

  const renderModal = () => {
    const totalSess = Math.max(1, Number(course.totalSessions) || 2);
    const attendees = Array.isArray(course.attendees) ? JSON.parse(JSON.stringify(course.attendees)) : [];
    const questions = Array.isArray(course.examQuestions) ? JSON.parse(JSON.stringify(course.examQuestions)) : [];
    const expenses = Array.isArray(course.courseExpenses) ? JSON.parse(JSON.stringify(course.courseExpenses)) : [];
    const invoices = Array.isArray(course.courseInvoices) ? JSON.parse(JSON.stringify(course.courseInvoices)) : [];
    const examPortalBase = (workspace?.examPortalBaseUrl || "https://oysey1004-lab.github.io/pipj/").replace(/\/+$/, "");

    const topTabs = canManage
      ? `
        <div class="list-row no-print" style="margin-bottom:8px;">
          <div class="chips-row" style="margin:0;">
            <button class="chip ${activeTab === "ATT" ? "active" : ""}" data-crs-tab="ATT">۱. فراگیران، نمرات و گواهینامه</button>
            <button class="chip ${activeTab === "FIN" ? "active" : ""}" data-crs-tab="FIN">۲. مشخصات، هزینه‌ها و فاکتورها</button>
            <button class="chip ${activeTab === "EXAM" ? "active" : ""}" data-crs-tab="EXAM">۳. بانک سؤالات و آزمون آنلاین (${toPersianDigits(questions.length)})</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button class="btn btn-outline btn-sm" id="crsPrintRosterBtn">چاپ صورتجلسه</button>
            ${canSeal ? `<button class="btn btn-outline btn-sm" id="crsSealRosterBtn">محل مهر</button>` : ""}
          </div>
        </div>
      `
      : `
        <div class="list-row" style="margin-bottom:8px;">
          <div class="alert alert-blue" style="margin:0;flex:1;">${canTeach ? "دسترسی مدرس: حضور و غیاب جلسات و ثبت نمرات نظری و عملی" : "حالت مشاهده اطلاعات دوره و حضور و غیاب"}</div>
          <button class="btn btn-outline btn-sm" id="crsPrintRosterBtn">چاپ صورتجلسه حضور</button>
        </div>
      `;

    let body = "";
    if (!canManage || activeTab === "ATT") {
      const attDis = canTeach ? "" : "disabled";
      body = `
        <div class="section-header" style="margin-bottom:8px;">
          <strong>لیست فراگیران (${toPersianDigits(attendees.length)} نفر)</strong>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${canManage ? `<button class="btn btn-outline btn-sm" id="importRosterCsvBtn">ورود از CSV</button>` : ""}
            ${attendees.length ? `<button class="btn btn-outline btn-sm" id="exportRosterCsvBtn">خروجی CSV</button>` : ""}
            ${canManage ? `<button class="btn btn-outline btn-sm" id="addAttBtn">+ افزودن فراگیر</button>` : ""}
          </div>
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
                  ${canManage ? `<th>گواهینامه و عملیات</th>` : ""}
                </tr>
              </thead>
              <tbody>
                ${attendees.map((att, idx) => {
                  const pres = Array.isArray(att.attendance) ? att.attendance : [];
                  let checks = "";
                  for (let s = 0; s < totalSess; s++) {
                    const checked = pres[s] === true ? "checked" : "";
                    checks += `<label style="margin-left:6px;white-space:nowrap;"><input type="checkbox" class="att-sess-chk" data-att="${idx}" data-sess="${s}" ${checked} ${attDis} /> ج${toPersianDigits(s + 1)}</label>`;
                  }
                  return `
                    <tr>
                      <td>
                        <strong>${escHtml(att.name)}</strong>
                        ${att.clientName ? `<div class="muted" style="font-size:0.75rem;">${escHtml(att.clientName)}</div>` : ""}
                        ${canManage && Number(att.tuitionFee) > 0 ? `<div style="font-size:0.72rem;color:${att.feePaid ? "var(--emerald)" : "var(--amber)"};">${att.feePaid ? "شهریه تسویه ✓" : `شهریه: ${formatRial(att.tuitionFee)}`}</div>` : ""}
                      </td>
                      <td style="direction:ltr;">${toPersianDigits(att.nationalId || "-")}</td>
                      <td>${checks}</td>
                      <td><input class="input input-ltr att-th" data-att="${idx}" style="width:68px;min-height:36px;" value="${escHtml(att.theoryScore ?? 0)}" ${attDis} /></td>
                      <td><input class="input input-ltr att-pr" data-att="${idx}" style="width:68px;min-height:36px;" value="${escHtml(att.practicalScore ?? 0)}" ${attDis} /></td>
                      ${canManage ? `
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
            <div class="field"><label>حق‌التدریس مدرس (ریال)</label><input class="input input-ltr num-sep" id="cmInstFee" value="${escHtml(course.instructorFee || 0)}" /></div>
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
      ((!canManage || activeTab === "ATT") && canTeach)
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
    if (sealRosterBtn) sealRosterBtn.onclick = () => showSealLayoutStudioModal(state, actions, "COURSE_ROSTER", renderModal, {
      clientDigitalSigBase64: course.instructorSignatureBase64 || "",
      sellerSignerName: state.workspace?.directorName || "",
      clientSignerName: course.instructorName || ""
    });

    if (!canManage || activeTab === "ATT") {
      const addAttBtn = document.getElementById("addAttBtn");
      if (addAttBtn) addAttBtn.onclick = () => showAddEditAttendeeModal(course, null, -1, clients, actions, renderModal);

      const exportCsvBtn = document.getElementById("exportRosterCsvBtn");
      if (exportCsvBtn) {
        exportCsvBtn.onclick = () => {
          const headers = ["نام و نام خانوادگی", "کد ملی", "شماره موبایل", "شرکت / معرف", "تسویه شهریه", "تعداد غیبت", "نمره نظری", "نمره عملی", "شماره گواهینامه"];
          const rows = attendees.map((a) => {
            const pres = Array.isArray(a.attendance) ? a.attendance : [];
            const absent = Math.max(0, totalSess - pres.filter((x) => x === true).length);
            return [a.name || "", a.nationalId || "", a.phone || "", a.clientName || "", a.feePaid ? "بله" : "خیر", absent, a.theoryScore ?? 0, a.practicalScore ?? 0, a.certNumber || ""];
          });
          exportTableToCsv(headers, rows, `roster-${course.courseCode || "course"}.csv`);
          actions.toast("فایل CSV لیست فراگیران دانلود شد ✓");
        };
      }

      const importCsvBtn = document.getElementById("importRosterCsvBtn");
      if (importCsvBtn) {
        importCsvBtn.onclick = () => {
          openModal(
            `ورود گروهی فراگیران از CSV — ${course.courseCode}`,
            `
              <div class="alert alert-blue" style="font-size:0.82rem;">ستون‌های استاندارد: <strong>نام، کد ملی، موبایل، شرکت، تسویه(1/0)، غیبت، نمره نظری، نمره عملی</strong></div>
              <div class="field"><label>انتخاب فایل CSV / متنی</label><input type="file" accept=".csv,.txt" id="impCsvFile" class="input" /></div>
              <div class="field"><label>یا چسباندن متن جدول (CSV)</label><textarea class="textarea input-ltr" id="impCsvText" style="min-height:130px;" placeholder="علی محمدی,2291234567,09171112233,شرکت پالایش,1,0,90,95"></textarea></div>
              <div class="field"><label>نحوه افزودن</label>
                <select class="select" id="impCsvMode">
                  <option value="APPEND">افزودن به انتهای لیست فعلی</option>
                  <option value="REPLACE">جایگزینی کامل لیست فعلی</option>
                </select>
              </div>
            `,
            `<button class="btn btn-outline" id="impCsvCan">انصراف</button><button class="btn btn-primary" id="impCsvSave">ورود و ثبت فراگیران</button>`
          );
          document.getElementById("impCsvFile").onchange = async (e) => {
            const f = e.target.files?.[0];
            if (!f) return;
            document.getElementById("impCsvText").value = await f.text();
          };
          document.getElementById("impCsvCan").onclick = renderModal;
          document.getElementById("impCsvSave").onclick = async () => {
            const raw = document.getElementById("impCsvText").value;
            const parsed = parseRosterCsv(raw);
            if (!parsed.length) return actions.toast("سطر معتبری در فایل/متن یافت نشد.");
            const mapped = parsed.map((r) => {
              const abs = Math.min(totalSess, Math.max(0, r.absentSessions || 0));
              const attArr = Array.from({ length: totalSess }, (_, i) => i < Math.max(0, totalSess - abs));
              return {
                attendeeId: r.id,
                id: r.id,
                name: r.fullName,
                nationalId: r.nationalId,
                phone: r.phone,
                sponsorType: r.company ? "COMPANY" : "FREELANCE",
                clientId: "",
                clientName: r.company || "",
                attendance: attArr,
                theoryScore: Math.min(100, Math.max(0, Number(r.theoryScore) || 0)),
                practicalScore: Math.min(100, Math.max(0, Number(r.practicalScore) || 0)),
                tuitionFee: 0,
                feePaid: Boolean(r.feePaid),
                certIssued: false,
                certNumber: "",
                issuedDate: ""
              };
            });
            const mode = document.getElementById("impCsvMode").value;
            const nextList = mode === "REPLACE" ? mapped : [...attendees, ...mapped];
            await actions.updateCourseAttendeesFinance(course.id, nextList);
            course.attendees = nextList;
            actions.toast(`${toPersianDigits(mapped.length)} فراگیر وارد شد ✓`);
            renderModal();
          };
        };
      }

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

      const saveBtn = document.getElementById("crsDSave");
      if (saveBtn) {
        saveBtn.onclick = async () => {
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
          await actions.updateCourseAttendanceAndGrades(course.id, attendees, canManage);
          course.attendees = attendees;
          closeModal();
        };
      }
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
        const vatPct = Number(workspace?.vatPercent ?? 10);
        openModal(
          `صدور فاکتور دوره ${course.courseCode}`,
          `
            <div class="grid-2">
              <div class="field"><label>طرف حساب / کارفرما *</label><input class="input" id="ciParty" value="${escHtml(course.clientName || "فراگیران آزاد")}" /></div>
              <div class="field"><label>شماره فاکتور</label><input class="input input-ltr" id="ciNo" value="${escHtml(`TRN-INV-${invoices.length + 1}`)}" /></div>
              <div class="field"><label>مبلغ خالص شهریه (ریال) *</label><input class="input input-ltr num-sep" id="ciNet" value="0" /></div>
              <div class="field"><label>ارزش افزوده (ریال)</label><input class="input input-ltr num-sep" id="ciVat" value="0" /></div>
            </div>
            ${attendees.length ? `
              <div class="card" style="background:var(--surface-alt);">
                <div class="list-row" style="margin-bottom:6px;">
                  <strong style="font-size:0.84rem;">اتصال فراگیران و تسهیم خودکار سهم شهریه (اختیاری)</strong>
                  <div style="display:flex;gap:6px;">
                    <button type="button" class="btn btn-outline btn-sm" id="ciAttAllBtn">انتخاب همه</button>
                    <button type="button" class="btn btn-outline btn-sm" id="ciCalcVatBtn">محاسبه ${toPersianDigits(vatPct)}٪ مالیات</button>
                  </div>
                </div>
                <div class="chips-row" style="max-height:150px;overflow-y:auto;margin-bottom:0;">
                  ${attendees.map((a, ai) => {
                    const aid = a.attendeeId || a.id || String(ai);
                    return `
                      <label class="chip" style="display:inline-flex;align-items:center;gap:6px;">
                        <input type="checkbox" class="ci-att-chk" value="${escHtml(aid)}" data-fee="${Number(a.tuitionFee) || 0}" />
                        ${escHtml(a.name)}${Number(a.tuitionFee) > 0 ? ` (${formatRial(a.tuitionFee, "")})` : ""}
                      </label>
                    `;
                  }).join("")}
                </div>
              </div>
            ` : ""}
          `,
          `<button class="btn btn-outline" id="ciCan">انصراف</button><button class="btn btn-primary" id="ciSav">ثبت و صدور سند فروش</button>`,
          true
        );
        const calcBtn = document.getElementById("ciCalcVatBtn");
        if (calcBtn) {
          calcBtn.onclick = () => {
            const net = Math.max(0, parseNum(document.getElementById("ciNet").value, 0));
            setFormattedNumericValue(document.getElementById("ciVat"), Math.round((net * vatPct) / 100));
          };
        }
        const allBtn = document.getElementById("ciAttAllBtn");
        if (allBtn) {
          allBtn.onclick = () => {
            const chks = Array.from(document.querySelectorAll(".ci-att-chk"));
            const anyUnchecked = chks.some((c) => !c.checked);
            chks.forEach((c) => { c.checked = anyUnchecked; });
            const feeSum = chks.filter((c) => c.checked).reduce((s, c) => s + (Number(c.dataset.fee) || 0), 0);
            if (feeSum > 0) setFormattedNumericValue(document.getElementById("ciNet"), feeSum);
          };
        }
        document.querySelectorAll(".ci-att-chk").forEach((c) => {
          c.onchange = () => {
            const feeSum = Array.from(document.querySelectorAll(".ci-att-chk:checked")).reduce((s, x) => s + (Number(x.dataset.fee) || 0), 0);
            if (feeSum > 0) setFormattedNumericValue(document.getElementById("ciNet"), feeSum);
          };
        });
        document.getElementById("ciCan").onclick = renderModal;
        document.getElementById("ciSav").onclick = async () => {
          const partyName = document.getElementById("ciParty").value.trim();
          const netAmount = Math.max(0, parseNum(document.getElementById("ciNet").value, 0));
          const vatAmount = Math.max(0, parseNum(document.getElementById("ciVat").value, 0));
          if (!partyName || netAmount <= 0) return;
          const selectedChks = Array.from(document.querySelectorAll(".ci-att-chk:checked"));
          const attendeeIds = selectedChks.map((c) => c.value);
          const weights = selectedChks.map((c) => Math.max(1, Number(c.dataset.fee) || 1));
          const shares = attendeeIds.length ? distributeAmountExact(weights, netAmount + vatAmount) : [];
          const perAttendeeShares = {};
          attendeeIds.forEach((aid, i) => { perAttendeeShares[aid] = shares[i] || 0; });

          const inv = {
            id: newDocId("cinv"),
            invoiceNo: document.getElementById("ciNo").value.trim(),
            invoiceDateShamsi: todayShamsi(),
            invoiceStage: 1,
            partyName,
            netAmount,
            vatAmount,
            paidAmount: 0,
            attendeeIds,
            perAttendeeShares,
            lineItems: [{ title: `شهریه دوره ${course.title}`, qty: 1, unitPrice: netAmount, total: netAmount }]
          };
          const nextInvs = [...invoices, inv];
          await actions.updateCourseFinance(course.id, { courseInvoices: nextInvs });
          if (!course.contractId) {
            const matchedCli = (state.clients || []).find((c) => c.id === (inv.clientId || course.clientId) || c.name === partyName);
            const cTaf = matchedCli ? { tafziliId: matchedCli.id, tafziliType: "CLIENT", tafziliName: partyName } : {};
            const lines = [{ accountCode: "1200", debit: netAmount + vatAmount, credit: 0, description: `شهریه دوره ${course.courseCode}`, ...cTaf }];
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
              const matchedCli = (state.clients || []).find((c) => c.id === (inv.clientId || course.clientId) || c.name === inv.partyName);
              const cTaf = matchedCli ? { tafziliId: matchedCli.id, tafziliType: "CLIENT", tafziliName: inv.partyName || matchedCli.name } : {};
              await actions.postJournalEntry({
                dateShamsi: todayShamsi(),
                memo: `دریافت شهریه دوره ${course.courseCode} (${method})`,
                costCenter: course.contractId ? "CONTRACTING" : "TRAINING",
                lines: [
                  { accountCode: "1100", debit: amt, credit: 0, description: `واریز بانک ${inv.invoiceNo}` },
                  { accountCode: "1200", debit: 0, credit: amt, description: `تسویه بدهی ${inv.partyName}`, ...cTaf }
                ],
                refNo: course.courseCode,
                contractId: course.contractId || "",
                contractCode: course.contractCode || ""
              });
              invoices[idx].paidAmount = (Number(inv.paidAmount) || 0) + amt;
              const syncedAttendees = syncAttendeesWithInvoices(attendees, invoices);
              await actions.updateCourseFinance(course.id, { courseInvoices: invoices, attendees: syncedAttendees });
              course.courseInvoices = invoices;
              course.attendees = syncedAttendees;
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
            <div class="field"><label>مبلغ (ریال) *</label><input class="input input-ltr num-sep" id="ceAmt" value="0" /></div>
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
        ${perm.canCustomizeSeals ? `<button class="btn btn-outline" id="elSealBtn">تنظیم محل مهر نامه</button>` : ""}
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
    if (sealBtn) sealBtn.onclick = () => showSealLayoutStudioModal(state, actions, "OFFICIAL_LETTER", renderLt, {
      sellerSignerName: state.workspace?.directorName || "",
      clientSignerName: letter.partyName || ""
    });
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
        ${perm.canCustomizeSeals ? `<button class="btn btn-outline" id="emSealBtn">تنظیم محل مهر</button>` : ""}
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
    if (sealBtn) sealBtn.onclick = () => showSealLayoutStudioModal(state, actions, "MEETING_MINUTES", renderMtg, {
      sellerSignerName: state.workspace?.directorName || ""
    });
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
  const { staff, contracts, bankAccounts, workspace, perm } = state;
  const canSeal = Boolean(perm?.canCustomizeSeals);
  const canAccount = Boolean(perm?.canAccessAccounting);
  const fiscalConfig = parseFiscalConfig(workspace?.fiscalConfigJson, workspace?.vatPercent);
  const activeBanks = (bankAccounts || []).filter((b) => b.active !== false);
  const slips = Array.isArray(run.slips) ? JSON.parse(JSON.stringify(run.slips)) : [];

  const renderRun = () => {
    const totGross = slips.reduce((s, x) => s + (Number(x.grossPay) || 0), 0);
    const totNet = slips.reduce((s, x) => s + (Number(x.netPayable) || 0), 0);
    const totLoan = slips.reduce((s, x) => s + (Number(x.loanInstallmentDeduction) || 0), 0);
    openModal(
      `فیش‌ها و جزئیات حقوق دوره ${toPersianDigits(run.periodLabel)}`,
      `
        <div class="alert alert-blue">
          جمع ناخالص: <strong>${formatRial(totGross)}</strong> • قسط وام کسرشده: <strong>${formatRial(totLoan)}</strong> • جمع خالص پرداختنی: <strong>${formatRial(totNet)}</strong>
        </div>
        ${!canAccount && (run.status === "DRAFT" || (run.status === "FINALIZED" && !run.bankDisbursed))
          ? `<div class="muted" style="font-size:12px;margin-bottom:8px;">برای نهایی‌سازی و ثبت سند حسابداری یا پرداخت بانکی حقوق، مجوز «حسابداری دوبل» لازم است.</div>`
          : ""}
        ${canAccount && (run.status === "DRAFT" || (run.status === "FINALIZED" && !run.bankDisbursed)) ? `
          <div class="field" style="margin-bottom:10px;">
            <label>انتخاب حساب بانکی پرداخت حقوق</label>
            <select class="select" id="prBankSel">
              <option value="1100|" ${!run.bankAccountId ? "selected" : ""}>۱۱۰۰ — بانک / صندوق پیش‌فرض</option>
              ${activeBanks.map((b) => `<option value="${escHtml(`${b.accountCode || "1101"}|${b.id}`)}" ${run.bankAccountId === b.id ? "selected" : ""}>${toPersianDigits(b.accountCode)} — ${escHtml(b.bankName)} (${escHtml(b.accountNumber || "")})</option>`).join("")}
            </select>
          </div>
        ` : ""}
        <div class="table-wrap">
          <table>
            <thead><tr><th>نام پرسنل</th><th>کارکرد</th><th>ناخالص / عیدی / سنوات</th><th>بیمه/مالیات/قسط وام</th><th>خالص دریافتی</th><th>عملیات</th></tr></thead>
            <tbody>
              ${slips.map((sl, i) => `
                <tr>
                  <td><strong>${escHtml(sl.staffName)}</strong></td>
                  <td>${toPersianDigits(sl.workedDays)} روز</td>
                  <td>${formatRial(sl.grossPay, "")}${(Number(sl.sanavatPay) || 0) + (Number(sl.eidiPay) || 0) > 0 ? `<div class="muted" style="font-size:11px;">سنوات/عیدی: ${formatRial((Number(sl.sanavatPay) || 0) + (Number(sl.eidiPay) || 0), "")}</div>` : ""}</td>
                  <td>${formatRial((Number(sl.employeeInsurance) || 0) + (Number(sl.taxDeduction) || 0) + (Number(sl.eidiTax) || 0) + (Number(sl.loanInstallmentDeduction) || 0), "")}</td>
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
        ${canSeal ? `<button class="btn btn-outline" id="prMSealSum">محل مهر لیست حقوق</button>` : ""}
        <button class="btn btn-outline" id="prMPrintSum">چاپ لیست تجمیعی</button>
        ${run.status === "DRAFT" && canAccount ? `<button class="btn btn-emerald" id="prMFinalize">نهایی‌سازی و ثبت سند</button>` : ""}
        ${run.status === "FINALIZED" && !run.bankDisbursed && canAccount ? `<button class="btn btn-primary" id="prMDisburse">پرداخت بانکی حقوق</button>` : ""}
      `,
      true
    );

    const readPickedBank = () => {
      const raw = document.getElementById("prBankSel")?.value || "1100|";
      const [code, id] = raw.split("|");
      return { bankAccountCode: code || "1100", bankAccountId: id || "" };
    };

    document.getElementById("prMClose").onclick = closeModal;
    const sealSumBtn = document.getElementById("prMSealSum");
    if (sealSumBtn) sealSumBtn.onclick = () => showSealLayoutStudioModal(state, actions, "PAYROLL_SUMMARY", renderRun, {
      sellerSignerName: state.workspace?.directorName || ""
    });
    document.getElementById("prMPrintSum").onclick = () => printPayrollRunSummary(run, state, actions, renderRun);

    const finBtn = document.getElementById("prMFinalize");
    if (finBtn) {
      finBtn.onclick = async () => {
        const { bankAccountCode, bankAccountId } = readPickedBank();
        await actions.finalizePayrollRun(run, bankAccountCode, bankAccountId);
        closeModal();
      };
    }
    const disBtn = document.getElementById("prMDisburse");
    if (disBtn) {
      disBtn.onclick = async () => {
        const { bankAccountCode, bankAccountId } = readPickedBank();
        await actions.disbursePayrollRun(run, bankAccountCode, bankAccountId);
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
              <div class="field"><label>غیبت بدون حقوق (روز)</label><input class="input input-ltr" id="esUnpaid" value="${escHtml(cur.leaveWithoutPayDays || 0)}" /></div>
              <div class="field"><label>استعلاجی (روز)</label><input class="input input-ltr" id="esSick" value="${escHtml(cur.sickLeaveDays || 0)}" /></div>
              <div class="field"><label>اضافه‌کار (ریال)</label><input class="input input-ltr num-sep" id="esOt" value="${escHtml(cur.overtimePay || 0)}" /></div>
              <div class="field"><label>مأموریت (ریال)</label><input class="input input-ltr num-sep" id="esMis" value="${escHtml(cur.missionPay || 0)}" /></div>
              <div class="field"><label>کارمزد / حق‌التدریس</label><input class="input input-ltr num-sep" id="esComm" value="${escHtml(cur.commissionAndTeachingPay || 0)}" /></div>
              <div class="field"><label>سنوات پرداختی (معاف مالیات)</label>
                <div style="display:flex;gap:4px;">
                  <input class="input input-ltr num-sep" id="esSanavat" value="${escHtml(cur.sanavatPay || 0)}" />
                  <button type="button" class="btn btn-outline btn-sm" id="esCalcSanavat" title="محاسبه ۱۲ ماهه سنوات">۱۲م</button>
                </div>
              </div>
              <div class="field"><label>عیدی و پاداش</label>
                <div style="display:flex;gap:4px;">
                  <input class="input input-ltr num-sep" id="esEidi" value="${escHtml(cur.eidiPay || 0)}" />
                  <button type="button" class="btn btn-outline btn-sm" id="esCalcEidi" title="محاسبه سقف قانونی عیدی">عیدی</button>
                </div>
              </div>
              <div class="field"><label>حق تأهل (ریال)</label><input class="input input-ltr num-sep" id="esMarital" value="${escHtml(cur.maritalAllowance ?? stMember.maritalAllowance ?? 0)}" /></div>
              <div class="field"><label>کسر قسط وام پرسنلی</label><input class="input input-ltr num-sep" id="esLoan" value="${escHtml(cur.loanInstallmentDeduction || 0)}" /></div>
              <div class="field"><label>کسر بیمه تکمیلی</label><input class="input input-ltr num-sep" id="esSuppIns" value="${escHtml(cur.supplementaryInsuranceDeduction || 0)}" /></div>
              <div class="field"><label>کسر مساعده / تنخواه</label><input class="input input-ltr num-sep" id="esAdv" value="${escHtml(cur.advanceDeduction || 0)}" /></div>
              <div class="field"><label>سایر کسورات</label><input class="input input-ltr num-sep" id="esOth" value="${escHtml(cur.otherDeductions || 0)}" /></div>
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
        document.getElementById("esCalcSanavat").onclick = () => {
          document.getElementById("esSanavat").value = String(computeSanavatAmount(stMember.baseSalary || 0, 12));
        };
        document.getElementById("esCalcEidi").onclick = () => {
          document.getElementById("esEidi").value = String(computeEidiAmount(stMember.baseSalary || 0, 12, fiscalConfig));
        };
        document.getElementById("esCan").onclick = renderRun;
        document.getElementById("esSav").onclick = async () => {
          const ct = (contracts || []).find((x) => x.id === document.getElementById("esCtr").value);
          const recalc = computePayrollSlip(stMember, {
            workedDays: parseNum(document.getElementById("esDays").value, 30),
            leaveWithoutPayDays: Math.max(0, Math.floor(parseNum(document.getElementById("esUnpaid").value, 0))),
            sickLeaveDays: Math.max(0, Math.floor(parseNum(document.getElementById("esSick").value, 0))),
            overtimePay: parseNum(document.getElementById("esOt").value, 0),
            missionPay: parseNum(document.getElementById("esMis").value, 0),
            commissionAndTeachingPay: parseNum(document.getElementById("esComm").value, 0),
            sanavatPay: parseNum(document.getElementById("esSanavat").value, 0),
            eidiPay: parseNum(document.getElementById("esEidi").value, 0),
            maritalAllowance: parseNum(document.getElementById("esMarital").value, 0),
            loanInstallmentDeduction: parseNum(document.getElementById("esLoan").value, 0),
            loanId: cur.loanId || "",
            supplementaryInsuranceDeduction: parseNum(document.getElementById("esSuppIns").value, 0),
            advanceDeduction: parseNum(document.getElementById("esAdv").value, 0),
            otherDeductions: parseNum(document.getElementById("esOth").value, 0),
            contractId: ct ? ct.id : "",
            contractCode: ct ? ct.contractCode : "",
            costCenter: ct ? (ct.costCenter || "CONTRACTING") : "GENERAL",
            fiscalConfig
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

export function showCreateJournalModal(state, actions, draftPreset = null) {
  let jeDate = draftPreset?.dateShamsi || todayShamsi();
  let jeCc = draftPreset?.costCenter || "GENERAL";
  let jeContractId = draftPreset?.contractId || "";
  let jeMemo = draftPreset?.memo || "";
  let rows = Array.isArray(draftPreset?.rows) && draftPreset.rows.length >= 2
    ? draftPreset.rows
    : [
        { accountCode: "5400", tafziliId: "", debit: 0, credit: 0, description: "" },
        { accountCode: "1100", tafziliId: "", debit: 0, credit: 0, description: "" }
      ];

  const renderJournalModal = () => {
    const options = collectUnifiedTafziliOptions({
      tafziliParties: state.tafziliParties || [],
      clients: state.clients || [],
      suppliers: state.suppliers || [],
      staff: state.staff || [],
      includeInactive: false
    });
    const contracts = state.contracts || [];
    const totalD = rows.reduce((s, r) => s + Math.max(0, Number(r.debit) || 0), 0);
    const totalC = rows.reduce((s, r) => s + Math.max(0, Number(r.credit) || 0), 0);
    const diff = Math.abs(totalD - totalC);
    const balanced = totalD > 0 && diff < 1;

    openModal(
      "ثبت سند حسابداری (مرکب + تفصیلی شناور)",
      `
        <div class="grid-3">
          <div class="field"><label>تاریخ (شمسی)</label><input class="input input-ltr" id="jeDate" value="${escHtml(jeDate)}" /></div>
          <div class="field"><label>مرکز هزینه</label>
            <select class="select" id="jeCc">${COST_CENTERS.map((c) => `<option value="${c.key}" ${jeCc === c.key ? "selected" : ""}>${c.labelFa}</option>`).join("")}</select>
          </div>
          <div class="field" id="jeContractWrap" style="display:${jeCc === "CONTRACTING" && contracts.length ? "block" : "none"};">
            <label>پیمان مرتبط (اختیاری)</label>
            <select class="select" id="jeContract">
              <option value="">بدون اتصال به پیمان</option>
              ${contracts.map((ct) => `<option value="${escHtml(ct.id)}" ${jeContractId === ct.id ? "selected" : ""}>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="field"><label>شرح کلی سند *</label><input class="input" id="jeMemo" value="${escHtml(jeMemo)}" placeholder="مثلاً ثبت دریافتنی / پرداختنی شرکا یا تسویه حساب..." /></div>
        <div class="section-header" style="margin:8px 0;">
          <strong>ردیف‌های سند (${toPersianDigits(rows.length)} ردیف)</strong>
          <div style="display:flex;gap:6px;">
            <button type="button" class="btn btn-outline btn-sm" id="jeQuickNewParty">+ تعریف شخص تفصیلی</button>
            <button type="button" class="btn btn-outline btn-sm" id="jeAddRow">+ افزودن ردیف</button>
          </div>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ردیف</th>
                <th>حساب کل / معین</th>
                <th>تفصیلی شناور (شخص / طرف حساب)</th>
                <th>بدهکار (ریال)</th>
                <th>بستانکار (ریال)</th>
                <th>شرح ردیف</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              ${rows.map((r, i) => `
                <tr>
                  <td>${toPersianDigits(i + 1)}</td>
                  <td style="min-width:190px;">
                    <select class="select je-row-acct" data-idx="${i}">
                      ${CHART_OF_ACCOUNTS.map((a) => `<option value="${a.code}" ${r.accountCode === a.code ? "selected" : ""}>${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}
                    </select>
                    ${!r.tafziliId && isTafziliSuggestedAccount(r.accountCode) ? `<div class="muted" style="font-size:0.72rem;color:var(--amber);">توصیه: انتخاب شخص تفصیلی</div>` : ""}
                  </td>
                  <td style="min-width:200px;">
                    <select class="select je-row-taf" data-idx="${i}">
                      <option value="">-- بدون تفصیلی --</option>
                      ${options.map((o) => `<option value="${escHtml(o.id)}" ${r.tafziliId === o.id ? "selected" : ""}>${escHtml(o.name)} (${escHtml(tafziliTypeLabelFa(o.type))}${o.code ? ` • ${o.code}` : ""})</option>`).join("")}
                    </select>
                  </td>
                  <td><input class="input input-ltr num-sep je-row-debit" data-idx="${i}" style="width:120px;" value="${Math.round(Number(r.debit) || 0)}" /></td>
                  <td><input class="input input-ltr num-sep je-row-credit" data-idx="${i}" style="width:120px;" value="${Math.round(Number(r.credit) || 0)}" /></td>
                  <td><input class="input je-row-desc" data-idx="${i}" style="min-width:130px;" value="${escHtml(r.description || "")}" placeholder="اختیاری" /></td>
                  <td>${rows.length > 2 ? `<button type="button" class="btn btn-outline btn-sm je-row-del" data-idx="${i}" style="color:var(--crimson);">✕</button>` : ""}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
        <div class="alert ${balanced ? "alert-emerald" : "alert-amber"}" style="margin-top:10px;margin-bottom:0;" id="jeSummaryBanner">
          جمع بدهکار: <strong>${formatRial(totalD)}</strong> • جمع بستانکار: <strong>${formatRial(totalC)}</strong> •
          ${balanced ? "<strong>سند تراز است ✓</strong>" : `<strong>اختلاف تراز: ${formatRial(diff)}</strong>`}
        </div>
      `,
      `<button class="btn btn-outline" id="jeCancel">انصراف</button><button class="btn btn-primary" id="jeSave">ثبت سند تراز</button>`,
      true
    );

    const captureRows = () => {
      jeDate = document.getElementById("jeDate")?.value?.trim() || todayShamsi();
      jeCc = document.getElementById("jeCc")?.value || "GENERAL";
      jeContractId = document.getElementById("jeContract")?.value || "";
      jeMemo = document.getElementById("jeMemo")?.value || "";
      rows = rows.map((r, i) => ({
        accountCode: document.querySelector(`.je-row-acct[data-idx="${i}"]`)?.value || r.accountCode,
        tafziliId: document.querySelector(`.je-row-taf[data-idx="${i}"]`)?.value || "",
        debit: Math.max(0, parseNum(document.querySelector(`.je-row-debit[data-idx="${i}"]`)?.value, 0)),
        credit: Math.max(0, parseNum(document.querySelector(`.je-row-credit[data-idx="${i}"]`)?.value, 0)),
        description: document.querySelector(`.je-row-desc[data-idx="${i}"]`)?.value?.trim() || ""
      }));
    };

    const refreshSummaryBanner = () => {
      captureRows();
      const dSum = rows.reduce((s, r) => s + r.debit, 0);
      const cSum = rows.reduce((s, r) => s + r.credit, 0);
      const df = Math.abs(dSum - cSum);
      const ok = dSum > 0 && df < 1;
      const el = document.getElementById("jeSummaryBanner");
      if (el) {
        el.className = `alert ${ok ? "alert-emerald" : "alert-amber"}`;
        el.innerHTML = `جمع بدهکار: <strong>${formatRial(dSum)}</strong> • جمع بستانکار: <strong>${formatRial(cSum)}</strong> • ${ok ? "<strong>سند تراز است ✓</strong>" : `<strong>اختلاف تراز: ${formatRial(df)}</strong>`}`;
      }
    };

    document.getElementById("jeCc").onchange = () => { captureRows(); renderJournalModal(); };
    document.querySelectorAll(".je-row-acct").forEach((s) => { s.onchange = () => { captureRows(); renderJournalModal(); }; });
    document.querySelectorAll(".je-row-taf").forEach((s) => { s.onchange = () => { captureRows(); }; });
    document.querySelectorAll(".je-row-debit").forEach((inp) => {
      inp.oninput = () => {
        const idx = Number(inp.dataset.idx);
        const val = parseNum(inp.value, 0);
        if (val > 0) {
          const crEl = document.querySelector(`.je-row-credit[data-idx="${idx}"]`);
          if (crEl && parseNum(crEl.value, 0) > 0) crEl.value = "0";
        }
        refreshSummaryBanner();
      };
    });
    document.querySelectorAll(".je-row-credit").forEach((inp) => {
      inp.oninput = () => {
        const idx = Number(inp.dataset.idx);
        const val = parseNum(inp.value, 0);
        if (val > 0) {
          const drEl = document.querySelector(`.je-row-debit[data-idx="${idx}"]`);
          if (drEl && parseNum(drEl.value, 0) > 0) drEl.value = "0";
        }
        refreshSummaryBanner();
      };
    });
    document.getElementById("jeAddRow").onclick = () => {
      captureRows();
      rows.push({ accountCode: "1100", tafziliId: "", debit: 0, credit: 0, description: "" });
      renderJournalModal();
    };
    document.getElementById("jeQuickNewParty").onclick = () => {
      captureRows();
      showTafziliPartyModal(null, state, actions, () => {
        showCreateJournalModal(state, actions, { dateShamsi: jeDate, costCenter: jeCc, contractId: jeContractId, memo: jeMemo, rows });
      });
    };
    document.querySelectorAll(".je-row-del").forEach((b) => {
      b.onclick = () => {
        captureRows();
        if (rows.length <= 2) return;
        rows.splice(Number(b.dataset.idx), 1);
        renderJournalModal();
      };
    });
    document.getElementById("jeCancel").onclick = closeModal;
    document.getElementById("jeSave").onclick = async () => {
      captureRows();
      const memo = jeMemo.trim();
      const cleanLines = rows
        .filter((r) => r.accountCode && (r.debit > 0 || r.credit > 0))
        .map((r) => {
          const opt = options.find((o) => o.id === r.tafziliId);
          const line = {
            accountCode: r.accountCode,
            debit: r.debit,
            credit: r.credit,
            description: r.description || memo
          };
          if (opt) {
            line.tafziliId = opt.id;
            line.tafziliType = opt.type;
            line.tafziliName = opt.name;
          }
          return line;
        });
      if (!memo || cleanLines.length < 2) return actions.toast("شرح سند و حداقل ۲ ردیف معتبر الزامی است.");
      if (!isJournalBalanced(cleanLines)) return actions.toast("جمع بدهکار و بستانکار سند باید تراز باشد.");
      const linked = jeCc === "CONTRACTING" ? contracts.find((c) => c.id === jeContractId) : null;
      await actions.postJournalEntry({
        dateShamsi: jeDate || todayShamsi(),
        memo,
        costCenter: jeCc,
        lines: cleanLines,
        contractId: linked?.id || "",
        contractCode: linked?.contractCode || ""
      });
      closeModal();
    };
  };

  renderJournalModal();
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
      <div class="field"><label>مبلغ چک (ریال) *</label><input class="input input-ltr num-sep" id="chAmt" value="0" /></div>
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

export function showEditSupplierModal(supplier, state, actions) {
  const isEdit = !!(supplier && supplier.id);
  openModal(
    isEdit ? `ویرایش تأمین‌کننده / پیمانکار جزء: ${supplier.name}` : "ثبت تأمین‌کننده / پیمانکار جزء جدید",
    `
      <div class="grid-2">
        <div class="field"><label>نام تأمین‌کننده / پیمانکار جزء *</label><input class="input" id="spName" value="${escHtml(supplier?.name || "")}" /></div>
        <div class="field"><label>نوع شخصیت مالیاتی</label>
          <select class="select" id="spPersonType">
            <option value="LEGAL" ${(supplier?.personType || "LEGAL") === "LEGAL" ? "selected" : ""}>حقوقی (شرکت / مؤسسه)</option>
            <option value="NATURAL" ${supplier?.personType === "NATURAL" ? "selected" : ""}>حقیقی (فروشنده / شخص)</option>
          </select>
        </div>
        <div class="field"><label>شماره تماس</label><input class="input input-ltr" id="spPhone" value="${escHtml(supplier?.phone || "")}" /></div>
        <div class="field"><label>شناسه ملی / کد ملی</label><input class="input input-ltr" id="spNid" value="${escHtml(supplier?.nid || "")}" /></div>
        <div class="field"><label>کد اقتصادی (ماده ۱۶۹)</label><input class="input input-ltr" id="spEco" value="${escHtml(supplier?.eco || "")}" /></div>
        <div class="field"><label>شماره ثبت</label><input class="input input-ltr" id="spReg" value="${escHtml(supplier?.reg || "")}" /></div>
        <div class="field"><label>کد پستی</label><input class="input input-ltr" id="spPost" value="${escHtml(supplier?.post || "")}" /></div>
      </div>
      <div class="field"><label>نشانی</label><input class="input" id="spAddr" value="${escHtml(supplier?.addr || "")}" /></div>
      <div class="chips-row">
        <label class="chip"><input type="checkbox" id="spVatSub" ${supplier?.vatSubject !== false ? "checked" : ""} /> مشمول ارزش افزوده و صدور فاکتور رسمی</label>
        <label class="chip"><input type="checkbox" id="spSubcon" ${supplier?.subcontractor === true ? "checked" : ""} /> پیمانکار جزء / مشمول ماده ۱۰۴</label>
      </div>
    `,
    `<button class="btn btn-outline" id="spCan">انصراف</button><button class="btn btn-primary" id="spSav">${isEdit ? "ذخیره تغییرات" : "ثبت تأمین‌کننده"}</button>`
  );
  document.getElementById("spCan").onclick = closeModal;
  document.getElementById("spSav").onclick = async () => {
    const name = document.getElementById("spName").value.trim();
    if (!name) return actions.toast("نام تأمین‌کننده الزامی است.");
    const payload = {
      name,
      phone: document.getElementById("spPhone").value.trim(),
      personType: document.getElementById("spPersonType").value,
      nid: toLatinDigits(document.getElementById("spNid").value.trim()),
      eco: toLatinDigits(document.getElementById("spEco").value.trim()),
      reg: toLatinDigits(document.getElementById("spReg").value.trim()),
      post: toLatinDigits(document.getElementById("spPost").value.trim()),
      addr: document.getElementById("spAddr").value.trim(),
      vatSubject: document.getElementById("spVatSub").checked,
      subcontractor: document.getElementById("spSubcon").checked
    };
    if (isEdit) await actions.updateSupplier(supplier.id, payload);
    else await actions.createSupplier(payload);
    closeModal();
  };
}

export function showCreateSupplierModal(state, actions) {
  return showEditSupplierModal(null, state, actions);
}

export function showCreatePurchaseModal(state, actions) {
  const { suppliers, contracts, bankAccounts } = state;
  if (!(suppliers || []).length) {
    actions.toast("ابتدا یک تأمین‌کننده ثبت کنید.");
    return showCreateSupplierModal(state, actions);
  }
  const expAccounts = CHART_OF_ACCOUNTS.filter((a) => a.nature === "EXPENSE" || a.code === "1700");
  const activeBanks = (bankAccounts || []).filter((b) => b.active !== false);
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
        <div class="field"><label>مبلغ اصل فاکتور (ریال) *</label><input class="input input-ltr num-sep" id="puAmt" value="0" /></div>
        <div class="field"><label>مالیات ارزش افزوده خرید (ریال)</label><input class="input input-ltr num-sep" id="puVat" value="0" /></div>
        <div class="field"><label>مالیات تکلیفی ماده ۱۰۴ (ریال)</label><input class="input input-ltr num-sep" id="puWh" value="0" /></div>
        <div class="field"><label>کد رهگیری مؤدیان خرید (TaxID)</label><input class="input input-ltr" id="puTaxId" /></div>
      </div>
      <div class="field"><label>شرح خرید / یادداشت</label><input class="input" id="puDesc" /></div>
      <div class="chips-row">
        <label class="chip"><input type="checkbox" id="puOfficial" checked /> فاکتور رسمی مورد تأیید دارایی</label>
        <label class="chip"><input type="checkbox" id="puVatCred" checked /> واجد اعتبار مالیات ارزش افزوده (۱۴۰۰)</label>
        <label class="chip"><input type="checkbox" id="puPaidNow" /> هم‌اکنون از بانک پرداخت شد</label>
      </div>
      <div class="field" id="puBankWrap" style="display:none;margin-top:8px;">
        <label>حساب بانکی پرداخت‌کننده</label>
        <select class="select" id="puBankSel">
          <option value="1100|">۱۱۰۰ — بانک / صندوق پیش‌فرض</option>
          ${activeBanks.map((b) => `<option value="${escHtml(`${b.accountCode || "1101"}|${b.id}`)}">${toPersianDigits(b.accountCode)} — ${escHtml(b.bankName)}</option>`).join("")}
        </select>
      </div>
    `,
    `<button class="btn btn-outline" id="puCan">انصراف</button><button class="btn btn-primary" id="puSav">ثبت خرید و سند حسابداری</button>`
  );
  document.getElementById("puAcct").value = "5300";
  const paidChk = document.getElementById("puPaidNow");
  const offChk = document.getElementById("puOfficial");
  const vcChk = document.getElementById("puVatCred");
  paidChk.onchange = () => {
    document.getElementById("puBankWrap").style.display = paidChk.checked ? "" : "none";
  };
  offChk.onchange = () => {
    if (!offChk.checked) vcChk.checked = false;
  };
  document.getElementById("puCan").onclick = closeModal;
  document.getElementById("puSav").onclick = async () => {
    const sup = suppliers.find((s) => s.id === document.getElementById("puSup").value);
    const amount = Math.max(0, parseNum(document.getElementById("puAmt").value, 0));
    const vatAmount = Math.max(0, parseNum(document.getElementById("puVat").value, 0));
    const withholdingTaxAmount = Math.max(0, parseNum(document.getElementById("puWh").value, 0));
    if (!sup || amount <= 0) return actions.toast("تأمین‌کننده و مبلغ معتبر الزامی است.");
    const ct = (contracts || []).find((c) => c.id === document.getElementById("puCtr").value);
    const [bCode, bId] = (document.getElementById("puBankSel")?.value || "1100|").split("|");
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
      withholdingTaxAmount,
      officialInvoice: offChk.checked,
      vatCreditEligible: offChk.checked && vcChk.checked,
      moadianTaxId: toLatinDigits(document.getElementById("puTaxId").value.trim()),
      description: document.getElementById("puDesc").value.trim(),
      payImmediately: paidChk.checked,
      bankAccountCode: paidChk.checked ? (bCode || "1100") : "",
      bankAccountId: paidChk.checked ? (bId || "") : ""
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
        <div class="field"><label>مبلغ (ریال) *</label><input class="input input-ltr num-sep" id="ptAmt" value="0" /></div>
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
        <div class="field"><label>نوع شخصیت مالیاتی</label>
          <select class="select" id="clPersonType">
            <option value="LEGAL" ${(client?.personType || "LEGAL") === "LEGAL" ? "selected" : ""}>حقوقی (شرکت / سازمان)</option>
            <option value="NATURAL" ${client?.personType === "NATURAL" ? "selected" : ""}>حقیقی (شخص)</option>
          </select>
        </div>
        <div class="field"><label>رابط / نماینده</label><input class="input" id="clContact" value="${escHtml(client?.contact || "")}" /></div>
        <div class="field"><label>تلفن</label><input class="input input-ltr" id="clPhone" value="${escHtml(client?.phone || "")}" /></div>
        <div class="field"><label>شناسه ملی / کد ملی</label><input class="input input-ltr" id="clNid" value="${escHtml(client?.nid || "")}" /></div>
        <div class="field"><label>کد اقتصادی (۱۶۹ و مؤدیان)</label><input class="input input-ltr" id="clEco" value="${escHtml(client?.eco || "")}" /></div>
        <div class="field"><label>شماره ثبت</label><input class="input input-ltr" id="clReg" value="${escHtml(client?.reg || "")}" /></div>
        <div class="field"><label>کدپستی ۱۰ رقمی</label><input class="input input-ltr" id="clPost" value="${escHtml(client?.post || "")}" /></div>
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
      personType: document.getElementById("clPersonType").value,
      contact: document.getElementById("clContact").value.trim(),
      phone: document.getElementById("clPhone").value.trim(),
      nid: toLatinDigits(document.getElementById("clNid").value.trim()),
      eco: toLatinDigits(document.getElementById("clEco").value.trim()),
      reg: toLatinDigits(document.getElementById("clReg").value.trim()),
      post: toLatinDigits(document.getElementById("clPost").value.trim()),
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
  const onlyOffice = !perm.canManageLabEquipment && perm.canManageOfficeEquipment;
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
    moadianServiceId: svc?.moadianServiceId || "",
    vatExempt: Boolean(svc?.vatExempt),
    subItems: JSON.parse(JSON.stringify(svc?.subItems || [{ name: "تعرفه پایه ارزیابی", title: "تعرفه پایه ارزیابی", price: 0 }])),
    specFields: JSON.parse(JSON.stringify(svc?.specFields || [])),
    tests: JSON.parse(JSON.stringify(svc?.tests || [])),
    sections: JSON.parse(JSON.stringify(svc?.sections || [{ title: "چک‌لیست عمومی", equipTypeFilter: "", items: [] }]))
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
        <div class="grid-2">
          <div class="field"><label>عنوان گزارش فنی خروجی</label><input class="input" id="svRep" value="${escHtml(draft.reportTitle)}" /></div>
          <div class="field"><label>شناسه ۱۳ رقمی خدمت سامانه مؤدیان</label><input class="input input-ltr" id="svMoadianId" value="${escHtml(draft.moadianServiceId || "")}" placeholder="مثلاً 2330001000001" /></div>
        </div>
        <div class="chips-row" style="margin-bottom:8px;">
          <label class="chip"><input type="checkbox" id="svVatExempt" ${draft.vatExempt ? "checked" : ""} /> معاف از مالیات بر ارزش افزوده (مثلاً برخی دوره‌های آموزشی مجاز)</label>
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>ردیف‌های تعرفه پیش‌فرض</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSub">+ تعرفه</button></div>
          ${draft.subItems.map((si, i) => `
            <div class="grid-3" style="margin-bottom:6px;">
              <input class="input sv-si-t" data-idx="${i}" value="${escHtml(si.name || si.title || "")}" placeholder="شرح ردیف" />
              <input class="input input-ltr num-sep sv-si-p" data-idx="${i}" value="${escHtml(si.price || 0)}" placeholder="مبلغ ریال" />
              <button type="button" class="btn btn-outline btn-sm sv-si-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
            </div>
          `).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>فیلدهای مشخصات فنی (${toPersianDigits(draft.specFields.length)})</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSpec">+ فیلد مشخصات</button></div>
          ${draft.specFields.map((sf, i) => `
            <div class="list-card" style="margin-bottom:6px;padding:8px;">
              <div style="display:grid;grid-template-columns:1fr 1.2fr 120px auto;gap:6px;align-items:center;">
                <input class="input input-ltr sv-sf-k" data-idx="${i}" value="${escHtml(sf.key || "")}" placeholder="key" />
                <input class="input sv-sf-l" data-idx="${i}" value="${escHtml(sf.label || "")}" placeholder="عنوان فیلد" />
                <select class="select sv-sf-type" data-idx="${i}">
                  <option value="text" ${(sf.fieldType || "text") === "text" ? "selected" : ""}>متنی آزاد</option>
                  <option value="sel" ${sf.fieldType === "sel" ? "selected" : ""}>لیست کشویی</option>
                  <option value="combo" ${sf.fieldType === "combo" ? "selected" : ""}>ترکیبی (لیست+متن)</option>
                </select>
                <button type="button" class="btn btn-outline btn-sm sv-sf-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
              </div>
              <input class="input sv-sf-opts" data-idx="${i}" value="${escHtml(Array.isArray(sf.options) ? sf.options.join(", ") : (sf.options || ""))}" placeholder="گزینه‌های لیست با کاما (مثال: TN-S, TT, IT)" style="margin-top:6px;${(sf.fieldType || "text") === "text" ? "display:none;" : ""}" />
            </div>
          `).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>آیتم‌های تست و اندازه‌گیری (${toPersianDigits(draft.tests.length)})</strong><button type="button" class="btn btn-outline btn-sm" id="svAddTest">+ تست فنی</button></div>
          ${draft.tests.map((t, i) => {
            const lim = t.defaultLimit || t.limit || t.maxLimit || t.minLimit || "";
            const op = t.operator || "<=";
            return `
            <div class="list-card" style="margin-bottom:6px;padding:8px;">
              <div style="display:grid;grid-template-columns:1.4fr 80px 88px 100px auto;gap:6px;align-items:center;">
                <input class="input sv-ts-l" data-idx="${i}" value="${escHtml(t.label || "")}" placeholder="عنوان تست" />
                <input class="input sv-ts-u" data-idx="${i}" value="${escHtml(t.unit || "")}" placeholder="واحد" />
                <select class="select input-ltr sv-ts-op" data-idx="${i}">
                  <option value="<=" ${op === "<=" ? "selected" : ""}>&lt;=</option>
                  <option value="<" ${op === "<" ? "selected" : ""}>&lt;</option>
                  <option value=">=" ${op === ">=" ? "selected" : ""}>&gt;=</option>
                  <option value=">" ${op === ">" ? "selected" : ""}>&gt;</option>
                  <option value="=" ${op === "=" ? "selected" : ""}>=</option>
                  <option value="manual" ${op === "manual" ? "selected" : ""}>دستی</option>
                </select>
                <input class="input input-ltr sv-ts-lim" data-idx="${i}" value="${escHtml(lim)}" placeholder="حد مجاز" />
                <button type="button" class="btn btn-outline btn-sm sv-ts-del" data-idx="${i}" style="color:var(--crimson);">حذف</button>
              </div>
              <input class="input sv-ts-eqf" data-idx="${i}" value="${escHtml(t.equipTypeFilter || "")}" placeholder="فیلتر کاربری (اختیاری — مثال: جرثقیل سقفی، بویلر آبگرم)" style="margin-top:6px;min-height:36px;" />
            </div>`;
          }).join("")}
        </div>

        <div class="card" style="background:var(--surface-alt);">
          <div class="section-header" style="margin-bottom:6px;"><strong>بخش‌ها و بندهای چک‌لیست (${toPersianDigits(draft.sections.length)} بخش)</strong><button type="button" class="btn btn-outline btn-sm" id="svAddSec">+ بخش چک‌لیست</button></div>
          ${draft.sections.map((sec, si) => `
            <div class="list-card" style="margin-bottom:8px;">
              <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                <input class="input sv-sec-t" data-si="${si}" value="${escHtml(sec.title || "")}" placeholder="عنوان بخش" style="flex:1;min-width:180px;" />
                <input class="input sv-sec-eqf" data-si="${si}" value="${escHtml(sec.equipTypeFilter || "")}" placeholder="فیلتر کاربری بخش (اختیاری)" style="width:190px;" />
                <button type="button" class="btn btn-outline btn-sm sv-add-chk" data-si="${si}">+ بند چک‌لیست</button>
                <button type="button" class="btn btn-outline btn-sm sv-del-sec" data-si="${si}" style="color:var(--crimson);">✕</button>
              </div>
              ${(sec.items || []).map((it, ii) => `
                <div style="display:flex;gap:6px;align-items:center;margin-top:6px;">
                  <input class="input input-ltr sv-chk-c" data-si="${si}" data-ii="${ii}" style="width:90px;min-height:36px;" value="${escHtml(it.code || it.key || "")}" />
                  <input class="input sv-chk-t" data-si="${si}" data-ii="${ii}" style="flex:1;min-height:36px;" value="${escHtml(it.text || "")}" />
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
      draft.moadianServiceId = toLatinDigits(document.getElementById("svMoadianId")?.value?.trim() || "").slice(0, 40);
      draft.vatExempt = Boolean(document.getElementById("svVatExempt")?.checked);
      draft.subItems = draft.subItems.map((_, i) => {
        const title = document.querySelector(`.sv-si-t[data-idx="${i}"]`)?.value?.trim() || "";
        return {
          name: title,
          title,
          price: Math.max(0, parseNum(document.querySelector(`.sv-si-p[data-idx="${i}"]`)?.value, 0))
        };
      });
      draft.specFields = draft.specFields.map((_, i) => {
        const fieldType = document.querySelector(`.sv-sf-type[data-idx="${i}"]`)?.value || "text";
        const rawOpts = document.querySelector(`.sv-sf-opts[data-idx="${i}"]`)?.value || "";
        const options = rawOpts.split(/[,،]/).map((s) => s.trim()).filter(Boolean);
        return {
          key: document.querySelector(`.sv-sf-k[data-idx="${i}"]`)?.value?.trim() || `spec_${i}`,
          label: document.querySelector(`.sv-sf-l[data-idx="${i}"]`)?.value?.trim() || "",
          fieldType,
          options
        };
      });
      draft.tests = draft.tests.map((t, i) => {
        const operator = document.querySelector(`.sv-ts-op[data-idx="${i}"]`)?.value || "<=";
        const defaultLimit = document.querySelector(`.sv-ts-lim[data-idx="${i}"]`)?.value?.trim() || "";
        return {
          ...t,
          label: document.querySelector(`.sv-ts-l[data-idx="${i}"]`)?.value?.trim() || "",
          unit: document.querySelector(`.sv-ts-u[data-idx="${i}"]`)?.value?.trim() || "",
          operator,
          defaultLimit,
          limit: defaultLimit,
          maxLimit: operator.startsWith(">") ? (t.maxLimit || "") : defaultLimit,
          equipTypeFilter: document.querySelector(`.sv-ts-eqf[data-idx="${i}"]`)?.value?.trim() || ""
        };
      });
      draft.sections = draft.sections.map((sec, si) => ({
        ...sec,
        title: document.querySelector(`.sv-sec-t[data-si="${si}"]`)?.value?.trim() || sec.title,
        equipTypeFilter: document.querySelector(`.sv-sec-eqf[data-si="${si}"]`)?.value?.trim() || "",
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

    document.querySelectorAll(".sv-sf-type").forEach((sel) => {
      sel.onchange = () => {
        const optsEl = document.querySelector(`.sv-sf-opts[data-idx="${sel.dataset.idx}"]`);
        if (optsEl) optsEl.style.display = sel.value === "text" ? "none" : "";
      };
    });
    document.getElementById("svAddSub").onclick = () => { syncTpl(); draft.subItems.push({ name: "ردیف تعرفه جدید", title: "ردیف تعرفه جدید", price: 0 }); renderTpl(); };
    document.querySelectorAll(".sv-si-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.subItems.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddSpec").onclick = () => { syncTpl(); draft.specFields.push({ key: `f_${draft.specFields.length + 1}`, label: "مشخصه جدید", fieldType: "text", options: [] }); renderTpl(); };
    document.querySelectorAll(".sv-sf-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.specFields.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddTest").onclick = () => { syncTpl(); draft.tests.push({ label: "اندازه‌گیری جدید", unit: "", operator: "<=", defaultLimit: "", limit: "", equipTypeFilter: "" }); renderTpl(); };
    document.querySelectorAll(".sv-ts-del").forEach((b) => { b.onclick = () => { syncTpl(); draft.tests.splice(Number(b.dataset.idx), 1); renderTpl(); }; });
    document.getElementById("svAddSec").onclick = () => { syncTpl(); draft.sections.push({ title: "بخش جدید", equipTypeFilter: "", items: [] }); renderTpl(); };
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
  const isSelf = Boolean(staffMember.uid && staffMember.uid === state.uid);
  const canAdmin = Boolean(state.perm?.isAdmin);
  const canPayroll = Boolean(state.perm?.canManagePayroll);
  const canEditProfile = canAdmin || isSelf;
  const canEditSig = canAdmin || canPayroll || isSelf;
  const canEditHrPayroll = canAdmin || canPayroll;

  const currentRoles = (staffMember.roles && staffMember.roles.length) ? staffMember.roles : [staffMember.role || "INSPECTOR"];
  const wsCustom = staffMember.uid && Array.isArray(state.workspace?.memberPermissions?.[staffMember.uid])
    ? state.workspace.memberPermissions[staffMember.uid]
    : null;
  const initialUseCustom = Boolean(staffMember.useCustomPermissions || wsCustom);
  const initialCustomPerms = wsCustom
    ? wsCustom
    : (Array.isArray(staffMember.customPermissions) && staffMember.customPermissions.length
        ? staffMember.customPermissions
        : defaultPermissionsForRoles(currentRoles));

  let draftSigBase64 = staffMember.signatureImageBase64 || "";

  const permGroups = [];
  const groupMap = new Map();
  for (const p of PERMISSION_DEFS) {
    if (!groupMap.has(p.groupFa)) {
      const arr = [];
      groupMap.set(p.groupFa, arr);
      permGroups.push({ groupFa: p.groupFa, items: arr });
    }
    groupMap.get(p.groupFa).push(p);
  }

  openModal(
    `ویرایش پرسنل و دسترسی: ${staffMember.name}`,
    `
      <div class="card" style="background:var(--surface-alt);">
        <strong>مشخصات فردی و امضای دیجیتال</strong>
        <div class="grid-3" style="margin-top:8px;">
          <div class="field"><label>نام و نام خانوادگی *</label><input class="input" id="stName" value="${escHtml(staffMember.name || "")}" ${canEditProfile ? "" : "disabled"} /></div>
          <div class="field"><label>شماره تماس</label><input class="input input-ltr" id="stPhone" value="${escHtml(staffMember.phone || "")}" ${canEditProfile ? "" : "disabled"} /></div>
          <div class="field"><label>ایمیل</label><input class="input input-ltr" id="stEmail" value="${escHtml(staffMember.email || "")}" ${canEditProfile ? "" : "disabled"} /></div>
        </div>
        <div class="list-row" style="margin-top:4px;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;align-items:center;gap:10px;">
            <span class="muted" style="font-size:12px;">امضای دیجیتال همکار:</span>
            <img id="stSigPrev" src="${draftSigBase64 ? `data:image/png;base64,${draftSigBase64}` : ""}" alt="امضای همکار" style="max-height:46px;max-width:140px;border:1px dashed var(--border);border-radius:6px;padding:2px;background:#fff;${draftSigBase64 ? "" : "display:none;"}" />
            <span class="muted" id="stSigEmpty" style="font-size:12px;${draftSigBase64 ? "display:none;" : ""}">ثبت نشده</span>
          </div>
          ${canEditSig ? `
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود تصویر امضا<input type="file" accept="image/*" id="stSigFile" style="display:none;" /></label>
              <button type="button" class="btn btn-outline btn-sm" id="stSigClear" style="color:var(--crimson);">حذف امضا</button>
            </div>
          ` : ""}
        </div>
      </div>

      ${canAdmin ? `
        <div class="card" style="background:var(--surface-alt);">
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

          <div class="section-header" style="margin-top:8px;margin-bottom:6px;flex-wrap:wrap;gap:8px;">
            <label class="chip" style="display:inline-flex;align-items:center;gap:6px;font-weight:700;">
              <input type="checkbox" id="stUseCustomPerms" ${initialUseCustom ? "checked" : ""} />
              تخصیص مجوزهای سفارشی (۲۱ قابلیت مجزا)
            </label>
            <button type="button" class="btn btn-outline btn-sm" id="stLoadRoleDefaults">بارگذاری پیش‌فرض نقش‌های انتخابی</button>
          </div>
          <div class="muted" id="stPermsHint" style="font-size:12px;margin-bottom:8px;"></div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:8px;" id="stPermsGrid">
            ${permGroups.map((grp) => `
              <div class="list-card" style="padding:8px;">
                <strong style="font-size:12px;color:var(--primary);display:block;margin-bottom:4px;">${escHtml(grp.groupFa)}</strong>
                ${grp.items.map((p) => `
                  <label style="display:flex;align-items:center;gap:6px;font-size:12px;padding:3px 0;cursor:pointer;">
                    <input type="checkbox" class="st-perm-chk" value="${p.key}" ${initialCustomPerms.includes(p.key) ? "checked" : ""} />
                    <span>${escHtml(p.labelFa)}</span>
                  </label>
                `).join("")}
              </div>
            `).join("")}
          </div>

          <div class="chips-row" style="margin-top:8px;">
            <label class="chip"><input type="checkbox" id="stActive" ${staffMember.active !== false ? "checked" : ""} /> کاربر فعال باشد</label>
          </div>
        </div>
      ` : ""}

      ${canEditHrPayroll ? `
        <div class="card" style="background:var(--surface-alt);">
          <strong>اطلاعات حقوق، دستمزد و دیسکت تأمین اجتماعی / مالیات</strong>
          <div class="grid-3" style="margin-top:8px;">
            <div class="field"><label>کد ملی ${canAdmin ? "" : "(فقط مدیر)"}</label><input class="input input-ltr" id="stNid" value="${escHtml(staffMember.nid || "")}" ${canAdmin ? "" : "disabled"} /></div>
            <div class="field"><label>شماره بیمه تأمین اجتماعی</label><input class="input input-ltr" id="stInsNo" value="${escHtml(staffMember.insuranceNo || "")}" /></div>
            <div class="field"><label>کد شغل تأمین اجتماعی</label><input class="input input-ltr" id="stSsoJobCode" value="${escHtml(staffMember.ssoJobCode || "")}" /></div>
            <div class="field"><label>عنوان شغل (بیمه و مالیات)</label><input class="input" id="stSsoJobTitle" value="${escHtml(staffMember.ssoJobTitle || "")}" /></div>
            <div class="field"><label>نام پدر</label><input class="input" id="stFatherName" value="${escHtml(staffMember.fatherName || "")}" /></div>
            <div class="field"><label>شماره شناسنامه</label><input class="input input-ltr" id="stBirthCert" value="${escHtml(staffMember.birthCertNo || "")}" /></div>
            <div class="field"><label>تاریخ تولد (شمسی)</label><input class="input input-ltr" id="stBirthDate" value="${escHtml(staffMember.birthDateShamsi || "")}" placeholder="1370/01/01" /></div>
            <div class="field"><label>محل صدور</label><input class="input" id="stIssueCity" value="${escHtml(staffMember.issuanceCity || "")}" /></div>
            <div class="field"><label>جنسیت</label>
              <select class="select" id="stGender">
                <option value="MALE" ${(staffMember.gender || "MALE") === "MALE" ? "selected" : ""}>مرد</option>
                <option value="FEMALE" ${staffMember.gender === "FEMALE" ? "selected" : ""}>زن</option>
              </select>
            </div>
            <div class="field"><label>ملیت</label><input class="input" id="stNationality" value="${escHtml(staffMember.nationality || "ایرانی")}" /></div>
            <div class="field"><label>تاریخ شروع به کار</label><input class="input input-ltr" id="stHireDate" value="${escHtml(staffMember.hireDateShamsi || "")}" placeholder="1403/01/01" /></div>
            <div class="field"><label>تاریخ ترک کار</label><input class="input input-ltr" id="stEndDate" value="${escHtml(staffMember.endDateShamsi || "")}" /></div>
            <div class="field"><label>نوع استخدام</label>
              <select class="select" id="stEmpType">
                <option value="FULL_TIME" ${(staffMember.employmentType || "FULL_TIME") === "FULL_TIME" ? "selected" : ""}>تمام‌وقت / رسمی</option>
                <option value="CONTRACT" ${staffMember.employmentType === "CONTRACT" ? "selected" : ""}>قراردادی</option>
                <option value="PART_TIME" ${staffMember.employmentType === "PART_TIME" ? "selected" : ""}>پاره‌وقت</option>
              </select>
            </div>
            <div class="field"><label>تعداد فرزندان</label><input class="input input-ltr" id="stChildCount" value="${escHtml(staffMember.childrenCount ?? 0)}" /></div>
            <div class="field"><label>کد پرسنلی</label><input class="input input-ltr" id="stCode" value="${escHtml(staffMember.personnelCode || "")}" /></div>
          </div>
          <div class="grid-3" style="margin-top:6px;">
            <div class="field"><label>حقوق پایه ماهانه (ریال)</label><input class="input input-ltr num-sep" id="stBaseSal" value="${escHtml(staffMember.baseSalary || 0)}" /></div>
            <div class="field"><label>حق مسکن (ریال)</label><input class="input input-ltr num-sep" id="stHousing" value="${escHtml(staffMember.housingAllowance || 0)}" /></div>
            <div class="field"><label>بن خواروبار (ریال)</label><input class="input input-ltr num-sep" id="stFood" value="${escHtml(staffMember.foodAllowance || 0)}" /></div>
            <div class="field"><label>حق اولاد (ریال)</label><input class="input input-ltr num-sep" id="stChild" value="${escHtml(staffMember.childAllowance || 0)}" /></div>
            <div class="field"><label>حق تأهل (ریال)</label><input class="input input-ltr num-sep" id="stMarital" value="${escHtml(staffMember.maritalAllowance || 0)}" /></div>
            <div class="field"><label>ذخیره ماهانه سنوات (ریال)</label><input class="input input-ltr num-sep" id="stSanavatRes" value="${escHtml(staffMember.sanavatMonthlyReserve || 0)}" /></div>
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
            <div class="field"><label>درصد / مبلغ کارمزد</label><input class="input input-ltr num-sep" data-decimal="1" id="stCommRate" value="${escHtml(staffMember.commissionRate || 0)}" /></div>
            <div class="field"><label>سهمیه مرخصی استحقاقی (روز)</label><input class="input input-ltr" id="stLeaveDays" value="${escHtml(staffMember.annualLeaveDays ?? 26)}" /></div>
          </div>
          <div class="field"><label>شماره حساب / شبا</label><input class="input input-ltr" id="stBank" value="${escHtml(staffMember.bankAccount || "")}" /></div>
          <div class="chips-row">
            <label class="chip"><input type="checkbox" id="stInsured" ${staffMember.insured !== false ? "checked" : ""} /> مشمول بیمه تأمین اجتماعی</label>
            <label class="chip"><input type="checkbox" id="stMarried" ${staffMember.married === true ? "checked" : ""} /> متأهل</label>
            <label class="chip"><input type="checkbox" id="stDailyWage" ${staffMember.dailyWageMode === true ? "checked" : ""} /> مبنای مزد روزانه (تعداد روز دقیق ماه)</label>
          </div>
        </div>
      ` : ""}
    `,
    `<button class="btn btn-outline" id="stCancel">انصراف</button><button class="btn btn-primary" id="stSave">ذخیره تغییرات</button>`,
    true
  );

  const sigFile = document.getElementById("stSigFile");
  const sigPrev = document.getElementById("stSigPrev");
  const sigEmpty = document.getElementById("stSigEmpty");
  const refreshSigPreview = () => {
    if (draftSigBase64) {
      sigPrev.src = `data:image/png;base64,${draftSigBase64}`;
      sigPrev.style.display = "";
      sigEmpty.style.display = "none";
    } else {
      sigPrev.src = "";
      sigPrev.style.display = "none";
      sigEmpty.style.display = "";
    }
  };
  if (sigFile) {
    sigFile.onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: true, maxDim: 480 });
      draftSigBase64 = base64;
      refreshSigPreview();
      actions.toast("تصویر امضا آماده شد؛ برای اعمال نهایی ذخیره کنید.");
    };
  }
  const sigClear = document.getElementById("stSigClear");
  if (sigClear) {
    sigClear.onclick = () => {
      draftSigBase64 = "";
      refreshSigPreview();
    };
  }

  if (canAdmin) {
    const customChk = document.getElementById("stUseCustomPerms");
    const permsHint = document.getElementById("stPermsHint");
    const syncPermUi = (overwriteFromRoles = false) => {
      const selectedRoles = Array.from(document.querySelectorAll(".st-role-chk:checked")).map((c) => c.value);
      const isCustom = customChk.checked;
      const roleDefaults = new Set(defaultPermissionsForRoles(selectedRoles));
      document.querySelectorAll(".st-perm-chk").forEach((chk) => {
        if (!isCustom || overwriteFromRoles) {
          chk.checked = roleDefaults.has(chk.value);
        }
        chk.disabled = !isCustom;
      });
      permsHint.textContent = isCustom
        ? "حالت سفارشی فعال است: فقط مجوزهای تیک‌خورده برای این کاربر اعمال می‌شود."
        : "در حالت پیش‌فرض نقش، دسترسی‌ها به صورت خودکار بر اساس نقش‌های انتخابی بالا تعیین می‌شوند.";
    };
    syncPermUi(false);
    customChk.onchange = () => syncPermUi(false);
    document.querySelectorAll(".st-role-chk").forEach((r) => {
      r.onchange = () => { if (!customChk.checked) syncPermUi(true); };
    });
    document.getElementById("stLoadRoleDefaults").onclick = () => {
      customChk.checked = true;
      syncPermUi(true);
    };
  }

  document.getElementById("stCancel").onclick = closeModal;
  document.getElementById("stSave").onclick = async () => {
    const upd = {};
    if (canEditProfile) {
      const name = document.getElementById("stName").value.trim();
      if (!name) return actions.toast("نام همکار الزامی است.");
      upd.name = name;
      upd.phone = document.getElementById("stPhone").value.trim();
      upd.email = document.getElementById("stEmail").value.trim();
    }
    if (canEditSig) {
      upd.signatureImageBase64 = draftSigBase64;
    }
    if (canAdmin) {
      const selectedRoles = Array.from(document.querySelectorAll(".st-role-chk:checked")).map((c) => c.value);
      if (!selectedRoles.length) return actions.toast("حداقل یک نقش انتخاب کنید.");
      const useCustomPermissions = document.getElementById("stUseCustomPerms").checked;
      const customPermissions = useCustomPermissions
        ? ALL_PERMISSION_KEYS.filter((k) => document.querySelector(`.st-perm-chk[value="${k}"]`)?.checked)
        : [];
      upd.roles = selectedRoles;
      upd.role = selectedRoles[0];
      upd.useCustomPermissions = useCustomPermissions;
      upd.customPermissions = customPermissions;
      upd.active = document.getElementById("stActive").checked;
    }
    if (canEditHrPayroll) {
      if (canAdmin) {
        upd.nid = toLatinDigits(document.getElementById("stNid").value.trim());
      }
      upd.insuranceNo = toLatinDigits(document.getElementById("stInsNo").value.trim());
      upd.ssoJobCode = toLatinDigits(document.getElementById("stSsoJobCode").value.trim());
      upd.ssoJobTitle = document.getElementById("stSsoJobTitle").value.trim();
      upd.fatherName = document.getElementById("stFatherName").value.trim();
      upd.birthCertNo = toLatinDigits(document.getElementById("stBirthCert").value.trim());
      upd.birthDateShamsi = toLatinDigits(document.getElementById("stBirthDate").value.trim());
      upd.issuanceCity = document.getElementById("stIssueCity").value.trim();
      upd.gender = document.getElementById("stGender").value;
      upd.nationality = document.getElementById("stNationality").value.trim() || "ایرانی";
      upd.hireDateShamsi = toLatinDigits(document.getElementById("stHireDate").value.trim());
      upd.endDateShamsi = toLatinDigits(document.getElementById("stEndDate").value.trim());
      upd.employmentType = document.getElementById("stEmpType").value;
      upd.childrenCount = Math.max(0, Math.min(20, Math.floor(parseNum(document.getElementById("stChildCount").value, 0))));
      upd.married = document.getElementById("stMarried").checked;
      upd.dailyWageMode = document.getElementById("stDailyWage").checked;
      upd.baseSalary = Math.max(0, parseNum(document.getElementById("stBaseSal").value, 0));
      upd.housingAllowance = Math.max(0, parseNum(document.getElementById("stHousing").value, 0));
      upd.foodAllowance = Math.max(0, parseNum(document.getElementById("stFood").value, 0));
      upd.childAllowance = Math.max(0, parseNum(document.getElementById("stChild").value, 0));
      upd.maritalAllowance = Math.max(0, parseNum(document.getElementById("stMarital").value, 0));
      upd.sanavatMonthlyReserve = Math.max(0, parseNum(document.getElementById("stSanavatRes").value, 0));
      upd.commissionMode = document.getElementById("stCommMode").value;
      upd.commissionRate = Math.max(0, parseNum(document.getElementById("stCommRate").value, 0));
      upd.annualLeaveDays = Math.max(0, Math.min(365, Math.floor(parseNum(document.getElementById("stLeaveDays").value, 26))));
      upd.personnelCode = document.getElementById("stCode").value.trim();
      upd.bankAccount = document.getElementById("stBank").value.trim();
      upd.insured = document.getElementById("stInsured").checked;
    }
    await actions.updateStaffMember(staffMember, upd);
    closeModal();
  };
}

// ==================== CERTIFICATE VERIFICATION MODAL ====================

export function showVerifyCertificateModal(state, actions, initialCode = "") {
  const { workspace } = state;
  let queryVal = extractCertCodeFromScan(initialCode || "") || String(initialCode || "").trim();
  let busy = false;
  let lookupResult = null;
  let errorMsg = "";
  let isConnectionError = false;

  const runSearch = async (raw) => {
    const cleaned = extractCertCodeFromScan(raw);
    queryVal = cleaned || String(raw || "").trim();
    if (!queryVal) {
      errorMsg = "شماره گواهینامه یا لینک QR را وارد کنید.";
      isConnectionError = false;
      lookupResult = null;
      renderModal();
      return;
    }
    busy = true;
    errorMsg = "";
    isConnectionError = false;
    renderModal();
    try {
      lookupResult = await actions.verifyPublicCertificate(queryVal);
    } catch (e) {
      errorMsg = e?.message || "خطا در برقراری ارتباط با سامانه استعلام اصالت گواهینامه";
      isConnectionError = true;
      lookupResult = null;
    }
    busy = false;
    renderModal();
  };

  const renderModal = () => {
    const cert = lookupResult?.found ? lookupResult.data : null;
    const today = todayShamsi();
    const expired = cert && cert.validUntilShamsi && toLatinDigits(cert.validUntilShamsi) < toLatinDigits(today);
    const revoked = Boolean(cert?.revoked);
    const badgeClass = !cert ? "" : revoked ? "badge-crimson" : expired ? "badge-amber" : "badge-emerald";
    const statusLabel = !cert ? "" : revoked ? "ابطال‌شده ✕" : expired ? "منقضی‌شده ⚠" : "معتبر و دارای اصالت ✓";
    const verifyUrl = cert ? buildCertificateVerifyUrl(cert.certCode, workspace?.examPortalBaseUrl) : "";

    openModal(
      "استعلام آنلاین اصالت گواهینامه‌ها",
      `
        <div class="alert alert-blue" style="font-size:0.84rem;">
          شماره گواهینامه آموزشی، کد رهگیری گزارش بازرسی ایمنی یا لینک کامل QR را وارد کنید. همچنین اسکن بارکد QR مستقیماً بدون نیاز به ورود، صفحه تأییدیه را در وب شرکت باز می‌کند.
        </div>
        <div style="display:flex;gap:8px;align-items:end;flex-wrap:wrap;">
          <div class="field" style="flex:1;min-width:220px;margin:0;">
            <label>کد گواهینامه / رهگیری یا لینک QR</label>
            <input class="input input-ltr" id="vcQueryInp" value="${escHtml(queryVal)}" placeholder="مثلاً PIP-1405-1001" />
          </div>
          <button class="btn btn-primary" id="vcSearchBtn" ${busy ? "disabled" : ""}>${busy ? "در حال بررسی..." : "استعلام اصالت"}</button>
        </div>
        ${errorMsg ? `
          <div class="alert ${isConnectionError ? "alert-amber" : "alert-crimson"}" style="margin-top:10px;">
            <div>${isConnectionError ? "<strong>خطا در ارتباط با سامانه:</strong> " : ""}${escHtml(errorMsg)}</div>
            ${isConnectionError ? `<div style="margin-top:8px;padding-top:8px;border-top:1px dashed rgba(180,83,9,0.35);font-size:0.85rem;font-weight:700;">به دلیل استفاده از سرور خارجی، درصورتیکه خطا در ارتباط با سامانه ایجاد شد، از VPN مناسب استفاده بفرمایید.</div>` : ""}
          </div>
        ` : ""}
        ${lookupResult && !lookupResult.found ? `
          <div class="alert alert-crimson" style="margin-top:10px;">
            گواهینامه‌ای با کد <strong style="direction:ltr;">${escHtml(lookupResult.code || queryVal)}</strong> در سامانه یافت نشد.
          </div>
        ` : ""}
        ${cert ? `
          <div class="card" style="margin-top:12px;border-color:${revoked ? "var(--crimson)" : expired ? "var(--amber)" : "var(--emerald)"};">
            <div class="list-row" style="margin-bottom:8px;">
              <strong>${cert.certType === "TRAINING" ? "گواهینامه آموزشی HSE" : "گواهینامه / گزارش ارزیابی ایمنی"}</strong>
              <span class="badge ${badgeClass}">${statusLabel}</span>
            </div>
            <div class="grid-2" style="font-size:0.88rem;">
              <div><strong>کد یکتا:</strong> <span style="direction:ltr;">${escHtml(cert.certCode)}</span></div>
              <div><strong>صادرکننده:</strong> ${escHtml(cert.workspaceName || workspace?.name || "-")}</div>
              <div><strong>دارنده / کارفرما:</strong> ${escHtml(cert.holderName || "-")}</div>
              <div><strong>عنوان دوره / تجهیز:</strong> ${escHtml(cert.title || "-")}</div>
              ${cert.clientName && cert.clientName !== cert.holderName ? `<div><strong>سازمان / کارفرما:</strong> ${escHtml(cert.clientName)}</div>` : ""}
              ${cert.scoreOrResult ? `<div><strong>نتیجه / نمره:</strong> ${toPersianDigits(cert.scoreOrResult)}</div>` : ""}
              <div><strong>تاریخ صدور:</strong> ${toPersianDigits(cert.issuedDateShamsi || "-")}</div>
              <div><strong>اعتبار تا:</strong> ${toPersianDigits(cert.validUntilShamsi || "-")}</div>
              ${cert.durationOrRef ? `<div><strong>مرجع:</strong> ${toPersianDigits(cert.durationOrRef)}</div>` : ""}
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:12px;">
              <button type="button" class="btn btn-outline btn-sm" id="vcCopyLinkBtn">کپی لینک عمومی بدون ورود</button>
              <a class="btn btn-outline btn-sm" href="${escHtml(verifyUrl)}" target="_blank" rel="noopener">مشاهده در پرتال عمومی ↗</a>
            </div>
          </div>
        ` : ""}
      `,
      `<button class="btn btn-outline" id="vcCloseBtn">بستن</button>`
    );

    document.getElementById("vcCloseBtn").onclick = closeModal;
    document.getElementById("vcSearchBtn").onclick = () => runSearch(document.getElementById("vcQueryInp").value);
    document.getElementById("vcQueryInp").onkeydown = (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        runSearch(document.getElementById("vcQueryInp").value);
      }
    };
    const copyBtn = document.getElementById("vcCopyLinkBtn");
    if (copyBtn && verifyUrl) {
      copyBtn.onclick = () => {
        if (navigator.clipboard?.writeText) navigator.clipboard.writeText(verifyUrl).catch(() => {});
        actions.toast("لینک استعلام عمومی کپی شد ✓");
      };
    }
  };

  renderModal();
  if (queryVal) runSearch(queryVal);
}

// ==================== PUBLIC WEBSITE CMS MODALS ====================

export function showPublicProjectModal(existingProj, onSave) {
  const p = existingProj || {};
  openModal(
    existingProj ? "ویرایش پروژه عمومی سایت" : "افزودن پروژه شاخص به سایت عمومی",
    `
      <div class="alert alert-amber" style="font-size:0.84rem;">
        توجه: از وارد کردن مبالغ قرارداد، جزئیات محرمانه فنی یا اطلاعات خصوصی پرسنل خودداری کنید.
      </div>
      <div class="field"><label>عنوان کلی پروژه *</label>
        <input class="input" id="ppTitle" value="${escHtml(p.title || "")}" placeholder="مثال: بازرسی دوره‌ای ارتینگ و ایمنی برق سایت صنعتی" />
      </div>
      <div class="grid-3">
        <div class="field"><label>حوزه تخصصی</label>
          <select class="select" id="ppDomain">
            <option value="بازرسی فنی" ${p.domain === "بازرسی فنی" ? "selected" : ""}>بازرسی فنی</option>
            <option value="آموزش HSE" ${p.domain === "آموزش HSE" ? "selected" : ""}>آموزش HSE</option>
            <option value="پیمانکاری HSE" ${p.domain === "پیمانکاری HSE" ? "selected" : ""}>پیمانکاری HSE</option>
          </select>
        </div>
        <div class="field"><label>صنعت / بخش (بدون نام حساس)</label>
          <input class="input" id="ppSector" value="${escHtml(p.sector || "")}" placeholder="نفت و گاز / فولاد / بیمارستانی" />
        </div>
        <div class="field"><label>سال اجرا</label>
          <input class="input" id="ppYear" value="${escHtml(p.year || "۱۴۰۴")}" placeholder="۱۴۰۴" />
        </div>
      </div>
      <div class="field"><label>شرح عمومی دستاوردها و استانداردها</label>
        <textarea class="textarea" id="ppScope" placeholder="شرح مختصر استانداردها و فعالیت‌های انجام‌شده...">${escHtml(p.scopeSummary || "")}</textarea>
      </div>
    `,
    `<button class="btn btn-outline" id="ppCancel">انصراف</button><button class="btn btn-primary" id="ppSave">ثبت در پیش‌نویس سایت</button>`
  );
  document.getElementById("ppCancel").onclick = closeModal;
  document.getElementById("ppSave").onclick = () => {
    const title = document.getElementById("ppTitle").value.trim();
    if (!title) return alert("عنوان پروژه را وارد کنید.");
    onSave({
      id: p.id || newDocId("proj"),
      title: title.slice(0, 200),
      domain: document.getElementById("ppDomain").value,
      sector: document.getElementById("ppSector").value.trim().slice(0, 100) || "صنایع کشور",
      year: document.getElementById("ppYear").value.trim().slice(0, 20) || "۱۴۰۴",
      scopeSummary: document.getElementById("ppScope").value.trim().slice(0, 600)
    });
    closeModal();
  };
}

export function showPublicGalleryModal(onAdd) {
  let base64Val = "";
  openModal(
    "افزودن مستند تصویری / بنر تبلیغی به سایت",
    `
      <div class="field"><label>انتخاب تصویر (فشرده‌سازی خودکار)</label>
        <input type="file" accept="image/*" class="input" id="pgFile" />
      </div>
      <div id="pgPreviewWrap" style="display:none;text-align:center;margin-bottom:10px;">
        <img id="pgPreviewImg" src="" alt="پیش‌نمایش" style="max-height:180px;border-radius:12px;margin:0 auto;" />
      </div>
      <div class="grid-2">
        <div class="field"><label>عنوان / شرح کوتاه تصویر *</label>
          <input class="input" id="pgTitle" placeholder="مثال: بازدید فنی و تست چاه ارت نیروگاه" />
        </div>
        <div class="field"><label>دسته‌بندی</label>
          <select class="select" id="pgCategory">
            <option value="بازرسی فنی میدانی">بازرسی فنی میدانی</option>
            <option value="آموزش تخصصی HSE">آموزش تخصصی HSE</option>
            <option value="پیمانکاری و ایمن‌سازی">پیمانکاری و ایمن‌سازی</option>
            <option value="کاتالوگ و مستندات تبلیغی">کاتالوگ و مستندات تبلیغی</option>
          </select>
        </div>
      </div>
    `,
    `<button class="btn btn-outline" id="pgCancel">انصراف</button><button class="btn btn-primary" id="pgSave">افزودن به گالری</button>`
  );
  document.getElementById("pgCancel").onclick = closeModal;
  document.getElementById("pgFile").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    const { base64, dataUrl } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: false, maxDim: 680, maxChars: 95000 });
    base64Val = base64;
    document.getElementById("pgPreviewImg").src = dataUrl;
    document.getElementById("pgPreviewWrap").style.display = "block";
  };
  document.getElementById("pgSave").onclick = () => {
    const title = document.getElementById("pgTitle").value.trim();
    if (!base64Val) return alert("ابتدا یک تصویر انتخاب کنید.");
    if (!title) return alert("عنوان تصویر را وارد کنید.");
    onAdd({
      id: newDocId("gal"),
      title: title.slice(0, 160),
      category: document.getElementById("pgCategory").value,
      imageBase64: base64Val
    });
    closeModal();
  };
}

export function showPublicClientLogoModal(onAdd) {
  let base64Val = "";
  let selectedFile = null;
  const processSelected = async () => {
    if (!selectedFile) return;
    const rmBg = document.getElementById("plRemoveBg").checked;
    const { base64, dataUrl } = await fileToCompressedPngOrJpegBase64(selectedFile, {
      removeWhiteBg: rmBg,
      maxDim: 340,
      maxChars: 65000
    });
    base64Val = base64;
    document.getElementById("plPreviewImg").src = dataUrl;
    document.getElementById("plPreviewWrap").style.display = "block";
  };

  openModal(
    "افزودن لوگوی شرکت مشتری / کارفرما",
    `
      <div class="field"><label>نام شرکت / سازمان مشتری *</label>
        <input class="input" id="plName" placeholder="مثال: شرکت ملی مناطق نفت‌خیز جنوب" />
      </div>
      <div class="field"><label>تصویر لوگو (PNG یا JPG)</label>
        <input type="file" accept="image/*" class="input" id="plFile" />
      </div>
      <label class="chip" style="margin-bottom:10px;"><input type="checkbox" id="plRemoveBg" checked /> حذف خودکار پس‌زمینه سفید لوگو</label>
      <div id="plPreviewWrap" style="display:none;text-align:center;margin-bottom:10px;background:#f8fafc;padding:12px;border-radius:12px;border:1px dashed var(--border);">
        <img id="plPreviewImg" src="" alt="پیش‌نمایش لوگو" style="max-height:80px;margin:0 auto;object-fit:contain;" />
      </div>
    `,
    `<button class="btn btn-outline" id="plCancel">انصراف</button><button class="btn btn-primary" id="plSave">افزودن لوگو</button>`
  );
  document.getElementById("plCancel").onclick = closeModal;
  document.getElementById("plFile").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    selectedFile = f;
    await processSelected();
  };
  document.getElementById("plRemoveBg").onchange = () => processSelected();
  document.getElementById("plSave").onclick = () => {
    const name = document.getElementById("plName").value.trim();
    if (!name) return alert("نام شرکت مشتری را وارد کنید.");
    if (!base64Val) return alert("لطفاً تصویر لوگو را انتخاب کنید.");
    onAdd({
      id: newDocId("logo"),
      name: name.slice(0, 120),
      imageBase64: base64Val
    });
    closeModal();
  };
}

export function showPublicServiceModal(existingSvc, onSave) {
  const s = existingSvc || {};
  const bulletsText = Array.isArray(s.bullets) ? s.bullets.join("\n") : "";
  openModal(
    existingSvc ? "ویرایش خدمت در وب‌سایت عمومی" : "افزودن خدمت جدید به وب‌سایت عمومی",
    `
      <div class="grid-3">
        <div class="field"><label>آیکون (ایموجی)</label>
          <input class="input" id="psIcon" value="${escHtml(s.icon || "🛡️")}" placeholder="⚡" />
        </div>
        <div class="field"><label>برچسب حوزه</label>
          <input class="input" id="psBadge" value="${escHtml(s.badge || "بازرسی فنی")}" />
        </div>
        <div class="field"><label>گروه فیلتر سایت</label>
          <select class="select" id="psCat">
            <option value="INSPECTION" ${s.category === "INSPECTION" ? "selected" : ""}>بازرسی فنی و ایمنی</option>
            <option value="TRAINING" ${s.category === "TRAINING" ? "selected" : ""}>آموزش و آزمون HSE</option>
            <option value="CONTRACTING" ${s.category === "CONTRACTING" ? "selected" : ""}>پیمانکاری و سامانه ستاد</option>
            <option value="TRAINING CONTRACTING" ${s.category === "TRAINING CONTRACTING" ? "selected" : ""}>آموزش و پیمانکاری (مشترک)</option>
          </select>
        </div>
      </div>
      <div class="field"><label>عنوان خدمت *</label>
        <input class="input" id="psTitle" value="${escHtml(s.title || "")}" placeholder="مثال: تست و بازرسی سیستم ارتینگ..." />
      </div>
      <div class="field"><label>شرح موارد و دامنه خدمت (هر مورد در یک خط، حداکثر ۶ خط)</label>
        <textarea class="textarea" id="psBullets" style="min-height:110px;" placeholder="سنجش مقاومت چاه ارت...&#10;تست کلید محافظ جان...">${escHtml(bulletsText)}</textarea>
      </div>
      <div class="grid-2">
        <div class="field"><label>استانداردهای مرجع</label>
          <input class="input input-ltr" id="psStd" value="${escHtml(s.standards || "")}" placeholder="IEC 60364 • IEEE 80" />
        </div>
        <div class="field"><label>عنوان در فرم استعلام تماس</label>
          <input class="input" id="psInq" value="${escHtml(s.inquiryLabel || s.title || "")}" />
        </div>
      </div>
    `,
    `<button class="btn btn-outline" id="psCancel">انصراف</button><button class="btn btn-primary" id="psSave">ثبت در پیش‌نویس سایت</button>`
  );
  document.getElementById("psCancel").onclick = closeModal;
  document.getElementById("psSave").onclick = () => {
    const title = document.getElementById("psTitle").value.trim();
    if (!title) return alert("عنوان خدمت را وارد کنید.");
    const bullets = document.getElementById("psBullets").value
      .split(/\r?\n/)
      .map((x) => x.trim())
      .filter(Boolean)
      .slice(0, 6);
    onSave({
      id: s.id || newDocId("svc"),
      icon: document.getElementById("psIcon").value.trim().slice(0, 16) || "🛡️",
      badge: document.getElementById("psBadge").value.trim().slice(0, 40) || "بازرسی فنی",
      category: document.getElementById("psCat").value,
      title: title.slice(0, 180),
      bullets,
      standards: document.getElementById("psStd").value.trim().slice(0, 180),
      inquiryLabel: document.getElementById("psInq").value.trim().slice(0, 180) || title.slice(0, 180)
    });
    closeModal();
  };
}

export function showPublicFaqModal(existingFaq, onSave) {
  const f = existingFaq || {};
  openModal(
    existingFaq ? "ویرایش سوال متداول سایت" : "افزودن سوال متداول جدید به سایت",
    `
      <div class="field"><label>پرسش *</label>
        <input class="input" id="pfQuestion" value="${escHtml(f.question || "")}" placeholder="مثلاً: نحوه استعلام گواهینامه چگونه است؟" />
      </div>
      <div class="field"><label>پاسخ کامل *</label>
        <textarea class="textarea" id="pfAnswer" style="min-height:120px;">${escHtml(f.answer || "")}</textarea>
      </div>
    `,
    `<button class="btn btn-outline" id="pfCancel">انصراف</button><button class="btn btn-primary" id="pfSave">ثبت در پیش‌نویس سایت</button>`
  );
  document.getElementById("pfCancel").onclick = closeModal;
  document.getElementById("pfSave").onclick = () => {
    const question = document.getElementById("pfQuestion").value.trim();
    const answer = document.getElementById("pfAnswer").value.trim();
    if (!question || !answer) return alert("پرسش و پاسخ هر دو الزامی هستند.");
    onSave({
      id: f.id || newDocId("faq"),
      question: question.slice(0, 260),
      answer: answer.slice(0, 1200)
    });
    closeModal();
  };
}

// ==================== TAX, BANKING, FIXED ASSETS & STAFF LOANS MODALS ====================

export function showFiscalConfigModal(state, actions) {
  const ws = state.workspace || {};
  let cfg = parseFiscalConfig(ws.fiscalConfigJson, ws.vatPercent);
  let brackets = (cfg.salaryTaxBrackets || DEFAULT_FISCAL_CONFIG.salaryTaxBrackets).map((b) => ({ ...b }));

  const renderFc = () => {
    openModal(
      `تنظیمات مالی و قانونی سال ${toPersianDigits(cfg.fiscalYear)}`,
      `
        <div class="grid-3">
          <div class="field"><label>سال مالی شمسی</label><input class="input input-ltr" id="fcYear" value="${escHtml(cfg.fiscalYear)}" /></div>
          <div class="field"><label>نرخ مالیات ارزش افزوده (٪)</label><input class="input input-ltr" id="fcVat" value="${escHtml(cfg.vatPercent)}" /></div>
          <div class="field"><label>حداقل دستمزد روزانه بیمه (ریال)</label><input class="input input-ltr num-sep" id="fcMinDaily" value="${escHtml(cfg.ssoMinDailyWageRial)}" /></div>
          <div class="field"><label>سقف ضریب مزد بیمه (برابر)</label><input class="input input-ltr" id="fcSsoCap" value="${escHtml(cfg.ssoMaxWageMultiplier)}" /></div>
          <div class="field"><label>سهم کارگر بیمه (اعشاری — 0.07)</label><input class="input input-ltr" id="fcEmpSso" value="${escHtml(cfg.ssoEmployeeRate)}" /></div>
          <div class="field"><label>سهم کارفرما بیمه (اعشاری — 0.20)</label><input class="input input-ltr" id="fcEmprSso" value="${escHtml(cfg.ssoEmployerRate)}" /></div>
          <div class="field"><label>بیمه بیکاری کارفرما (0.03)</label><input class="input input-ltr" id="fcUnemp" value="${escHtml(cfg.ssoUnemploymentRate)}" /></div>
          <div class="field"><label>سقف معافیت ماهانه حقوق (ریال)</label><input class="input input-ltr num-sep" id="fcSalEx" value="${escHtml(cfg.monthlySalaryTaxExemptRial)}" /></div>
          <div class="field"><label>سقف معافیت سالانه عیدی (ریال)</label><input class="input input-ltr num-sep" id="fcEidiEx" value="${escHtml(cfg.eidiTaxExemptRial)}" /></div>
          <div class="field"><label>نرخ مالیات عملکرد شرکت (0.25)</label><input class="input input-ltr" id="fcCorpTax" value="${escHtml(cfg.corporateTaxRate)}" /></div>
          <div class="field"><label>مالیات تکلیفی ماده ۱۰۴ (0.03)</label><input class="input input-ltr" id="fcWhTax" value="${escHtml(cfg.withholdingTax104Rate)}" /></div>
          <div class="field"><label>شناسه یکتای حافظه مودیان</label><input class="input input-ltr" id="fcMoadianId" value="${escHtml(cfg.moadianMemoryId || "")}" /></div>
          <div class="field"><label>کد کارگاه تأمین اجتماعی</label><input class="input input-ltr" id="fcWsCode" value="${escHtml(cfg.ssoWorkshopCode || "")}" /></div>
          <div class="field"><label>کد شعبه تأمین اجتماعی</label><input class="input input-ltr" id="fcBranchCode" value="${escHtml(cfg.ssoBranchCode || "")}" /></div>
        </div>
        <div class="card" style="background:var(--surface-alt);margin-top:8px;">
          <div class="section-header" style="margin-bottom:6px;">
            <strong>پله‌های مالیات حقوق (ریال ماهانه و نرخ اعشاری)</strong>
            <button type="button" class="btn btn-outline btn-sm" id="fcAddBracket">+ پله جدید</button>
          </div>
          ${brackets.map((b, i) => `
            <div style="display:grid;grid-template-columns:1fr 1fr 90px auto;gap:6px;margin-bottom:6px;align-items:center;">
              <input class="input input-ltr num-sep fc-b-from" data-i="${i}" value="${escHtml(b.fromMonthlyRial)}" placeholder="از مبلغ" />
              <input class="input input-ltr num-sep fc-b-to" data-i="${i}" value="${escHtml(b.toMonthlyRial)}" placeholder="تا مبلغ (0=نامحدود)" />
              <input class="input input-ltr fc-b-rate" data-i="${i}" value="${escHtml(b.rate)}" placeholder="نرخ 0.1" />
              <button type="button" class="btn btn-outline btn-sm fc-b-del" data-i="${i}" style="color:var(--crimson);">✕</button>
            </div>
          `).join("")}
        </div>
      `,
      `<button class="btn btn-outline" id="fcCancel">انصراف</button><button class="btn btn-outline" id="fcReset">پیش‌فرض ۱۴۰۵</button><button class="btn btn-primary" id="fcSave">ذخیره تنظیمات سال مالی</button>`,
      true
    );

    const readFields = () => {
      cfg = {
        fiscalYear: parseInt(toLatinDigits(document.getElementById("fcYear").value), 10) || 1405,
        vatPercent: Math.max(0, parseNum(document.getElementById("fcVat").value, 10)),
        ssoMinDailyWageRial: Math.max(0, parseNum(document.getElementById("fcMinDaily").value, 3463656)),
        ssoMaxWageMultiplier: Math.max(1, parseNum(document.getElementById("fcSsoCap").value, 7)),
        ssoEmployeeRate: Math.max(0, parseNum(document.getElementById("fcEmpSso").value, 0.07)),
        ssoEmployerRate: Math.max(0, parseNum(document.getElementById("fcEmprSso").value, 0.2)),
        ssoUnemploymentRate: Math.max(0, parseNum(document.getElementById("fcUnemp").value, 0.03)),
        monthlySalaryTaxExemptRial: Math.max(0, parseNum(document.getElementById("fcSalEx").value, 144000000)),
        eidiTaxExemptRial: Math.max(0, parseNum(document.getElementById("fcEidiEx").value, 144000000)),
        corporateTaxRate: Math.max(0, parseNum(document.getElementById("fcCorpTax").value, 0.25)),
        withholdingTax104Rate: Math.max(0, parseNum(document.getElementById("fcWhTax").value, 0.03)),
        moadianMemoryId: document.getElementById("fcMoadianId").value.trim(),
        ssoWorkshopCode: toLatinDigits(document.getElementById("fcWsCode").value.trim()),
        ssoBranchCode: toLatinDigits(document.getElementById("fcBranchCode").value.trim()),
        salaryTaxBrackets: brackets.map((_, i) => ({
          fromMonthlyRial: Math.max(0, parseNum(document.querySelector(`.fc-b-from[data-i="${i}"]`)?.value, 0)),
          toMonthlyRial: Math.max(0, parseNum(document.querySelector(`.fc-b-to[data-i="${i}"]`)?.value, 0)),
          rate: Math.max(0, parseNum(document.querySelector(`.fc-b-rate[data-i="${i}"]`)?.value, 0))
        }))
      };
      brackets = cfg.salaryTaxBrackets;
    };

    document.getElementById("fcAddBracket").onclick = () => {
      readFields();
      brackets.push({ fromMonthlyRial: 0, toMonthlyRial: 0, rate: 0.3 });
      renderFc();
    };
    document.querySelectorAll(".fc-b-del").forEach((b) => {
      b.onclick = () => {
        readFields();
        brackets.splice(Number(b.dataset.i), 1);
        renderFc();
      };
    });
    document.getElementById("fcReset").onclick = () => {
      cfg = parseFiscalConfig(null, 10);
      brackets = cfg.salaryTaxBrackets.map((b) => ({ ...b }));
      renderFc();
    };
    document.getElementById("fcCancel").onclick = closeModal;
    document.getElementById("fcSave").onclick = async () => {
      readFields();
      await actions.saveFiscalConfig(cfg);
      closeModal();
    };
  };
  renderFc();
}

export function showBankAccountModal(bank, state, actions) {
  const isEdit = !!(bank && bank.id);
  openModal(
    isEdit ? `ویرایش حساب بانکی: ${bank.bankName}` : "تعریف حساب بانکی یا صندوق تفصیلی (۱۱۰۱..۱۱۰۹)",
    `
      <div class="grid-2">
        <div class="field"><label>کد حساب معین / تفصیلی *</label><input class="input input-ltr" id="bkCode" value="${escHtml(bank?.accountCode || "1101")}" /></div>
        <div class="field"><label>نام بانک / صندوق *</label><input class="input" id="bkName" value="${escHtml(bank?.bankName || "")}" placeholder="مثلاً بانک ملت - حساب جاری" /></div>
        <div class="field"><label>نام شعبه</label><input class="input" id="bkBranch" value="${escHtml(bank?.branchName || "")}" /></div>
        <div class="field"><label>کد شعبه</label><input class="input input-ltr" id="bkBranchCode" value="${escHtml(bank?.branchCode || "")}" /></div>
        <div class="field"><label>شماره حساب</label><input class="input input-ltr" id="bkAcctNo" value="${escHtml(bank?.accountNumber || "")}" /></div>
        <div class="field"><label>شماره شبا (IR...)</label><input class="input input-ltr" id="bkSheba" value="${escHtml(bank?.sheba || "")}" /></div>
        <div class="field"><label>شماره کارت</label><input class="input input-ltr" id="bkCard" value="${escHtml(bank?.cardNumber || "")}" /></div>
        <div class="field"><label>مانده اول دوره (ریال)</label><input class="input input-ltr num-sep" id="bkOpenBal" value="${escHtml(bank?.openingBalance || 0)}" /></div>
      </div>
      <div class="chips-row">
        <label class="chip"><input type="checkbox" id="bkPos" ${bank?.posTerminal === true ? "checked" : ""} /> متصل به دستگاه کارتخوان (POS)</label>
        <label class="chip"><input type="checkbox" id="bkActive" ${bank?.active !== false ? "checked" : ""} /> حساب فعال باشد</label>
      </div>
    `,
    `<button class="btn btn-outline" id="bkCancel">انصراف</button><button class="btn btn-primary" id="bkSave">${isEdit ? "ذخیره تغییرات" : "ثبت حساب بانکی"}</button>`
  );
  document.getElementById("bkCancel").onclick = closeModal;
  document.getElementById("bkSave").onclick = async () => {
    const accountCode = toLatinDigits(document.getElementById("bkCode").value.trim());
    const bankName = document.getElementById("bkName").value.trim();
    if (accountCode.length < 4 || !bankName) return actions.toast("کد حساب (حداقل ۴ رقم) و نام بانک الزامی است.");
    await actions.saveBankAccount({
      id: bank?.id || "",
      accountCode,
      bankName,
      branchName: document.getElementById("bkBranch").value.trim(),
      branchCode: toLatinDigits(document.getElementById("bkBranchCode").value.trim()),
      accountNumber: toLatinDigits(document.getElementById("bkAcctNo").value.trim()),
      sheba: toLatinDigits(document.getElementById("bkSheba").value.trim()),
      cardNumber: toLatinDigits(document.getElementById("bkCard").value.trim()),
      openingBalance: Math.max(0, parseNum(document.getElementById("bkOpenBal").value, 0)),
      posTerminal: document.getElementById("bkPos").checked,
      active: document.getElementById("bkActive").checked
    });
    closeModal();
  };
}

export function showFixedAssetModal(asset, state, actions) {
  const isEdit = !!(asset && asset.id);
  openModal(
    isEdit ? `ویرایش دارایی ثابت: ${asset.name}` : "ثبت دارایی ثابت و استهلاک ماده ۱۴۹",
    `
      <div class="grid-3">
        <div class="field"><label>کد / پلاک اموال</label><input class="input input-ltr" id="faTag" value="${escHtml(asset?.assetTag || `FA-${Date.now().toString().slice(-4)}`)}" /></div>
        <div class="field"><label>نام دارایی *</label><input class="input" id="faName" value="${escHtml(asset?.name || "")}" placeholder="مثلاً دستگاه گازسنج / خودرو / سرور" /></div>
        <div class="field"><label>تاریخ خرید (شمسی)</label><input class="input input-ltr" id="faDate" value="${escHtml(asset?.purchaseDateShamsi || todayShamsi())}" /></div>
        <div class="field"><label>بهای تمام‌شده (ریال) *</label><input class="input input-ltr num-sep" id="faCost" value="${escHtml(asset?.purchaseCost || 0)}" /></div>
        <div class="field"><label>ارزش اسقاط (ریال)</label><input class="input input-ltr num-sep" id="faSalvage" value="${escHtml(asset?.salvageValue || 0)}" /></div>
        <div class="field"><label>عمر مفید (سال)</label><input class="input input-ltr" id="faLife" value="${escHtml(asset?.usefulLifeYears ?? 5)}" /></div>
        <div class="field"><label>روش استهلاک (ماده ۱۴۹)</label>
          <select class="select" id="faMethod">
            <option value="STRAIGHT_LINE" ${(asset?.depreciationMethod || "STRAIGHT_LINE") === "STRAIGHT_LINE" ? "selected" : ""}>خط مستقیم</option>
            <option value="DECLINING_BALANCE" ${asset?.depreciationMethod === "DECLINING_BALANCE" ? "selected" : ""}>نزولی (درصد سالانه)</option>
          </select>
        </div>
        <div class="field"><label>نرخ نزولی سالانه (٪)</label><input class="input input-ltr" id="faRate" value="${escHtml(asset?.annualRatePercent ?? 20)}" /></div>
        <div class="field"><label>مرکز هزینه</label>
          <select class="select" id="faCc">${COST_CENTERS.map((c) => `<option value="${c.key}" ${c.key === (asset?.costCenter || "GENERAL") ? "selected" : ""}>${c.labelFa}</option>`).join("")}</select>
        </div>
      </div>
      <div class="field"><label>توضیحات / شماره سریال</label><input class="input" id="faNote" value="${escHtml(asset?.note || "")}" /></div>
      ${!isEdit ? `<label class="chip"><input type="checkbox" id="faPostJournal" checked /> ثبت خودکار سند خرید دارایی (بدهکار ۱۷۰۰ اموال)</label>` : ""}
    `,
    `<button class="btn btn-outline" id="faCancel">انصراف</button><button class="btn btn-primary" id="faSave">${isEdit ? "ذخیره تغییرات" : "ثبت دارایی ثابت"}</button>`
  );
  document.getElementById("faCancel").onclick = closeModal;
  document.getElementById("faSave").onclick = async () => {
    const name = document.getElementById("faName").value.trim();
    const purchaseCost = Math.max(0, parseNum(document.getElementById("faCost").value, 0));
    if (!name || purchaseCost <= 0) return actions.toast("نام دارایی و بهای تمام‌شده معتبر الزامی است.");
    await actions.saveFixedAsset({
      id: asset?.id || "",
      assetTag: document.getElementById("faTag").value.trim(),
      name,
      categoryCode: "1700",
      purchaseDateShamsi: toLatinDigits(document.getElementById("faDate").value.trim() || todayShamsi()),
      purchaseCost,
      salvageValue: Math.max(0, parseNum(document.getElementById("faSalvage").value, 0)),
      usefulLifeYears: Math.max(1, Math.min(100, parseInt(toLatinDigits(document.getElementById("faLife").value), 10) || 5)),
      depreciationMethod: document.getElementById("faMethod").value,
      annualRatePercent: Math.max(0, Math.min(100, parseNum(document.getElementById("faRate").value, 20))),
      accumulatedDepreciation: Number(asset?.accumulatedDepreciation) || 0,
      lastDepreciationYear: Number(asset?.lastDepreciationYear) || 0,
      costCenter: document.getElementById("faCc").value,
      disposed: Boolean(asset?.disposed),
      note: document.getElementById("faNote").value.trim(),
      postJournal: !isEdit && Boolean(document.getElementById("faPostJournal")?.checked)
    });
    closeModal();
  };
}

export function showStaffLoanModal(loan, state, actions) {
  const { staff, bankAccounts } = state;
  const isEdit = !!(loan && loan.id);
  const activeBanks = (bankAccounts || []).filter((b) => b.active !== false);
  openModal(
    isEdit ? `ویرایش وام پرسنلی: ${loan.staffName}` : "ثبت وام پرسنلی جدید (حساب ۱۶۰۰)",
    `
      <div class="grid-2">
        <div class="field"><label>پرسنل وام‌گیرنده *</label>
          <select class="select" id="lnStaff" ${isEdit ? "disabled" : ""}>
            ${(staff || []).filter((s) => s.active !== false).map((s) => `<option value="${escHtml(s.id)}" ${s.id === loan?.staffId ? "selected" : ""}>${escHtml(s.name)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>تاریخ پرداخت وام (شمسی)</label><input class="input input-ltr" id="lnDate" value="${escHtml(loan?.grantDateShamsi || todayShamsi())}" ${isEdit ? "disabled" : ""} /></div>
        <div class="field"><label>مبلغ اصل وام (ریال) *</label><input class="input input-ltr num-sep" id="lnPrincipal" value="${escHtml(loan?.principalAmount || 0)}" ${isEdit ? "disabled" : ""} /></div>
        <div class="field"><label>مانده فعلی وام (ریال)</label><input class="input input-ltr num-sep" id="lnRemain" value="${escHtml(loan?.remainingAmount ?? loan?.principalAmount ?? 0)}" /></div>
        <div class="field"><label>تعداد کل اقساط</label><input class="input input-ltr" id="lnCount" value="${escHtml(loan?.installmentCount ?? 12)}" /></div>
        <div class="field"><label>مبلغ هر قسط ماهانه (ریال)</label><input class="input input-ltr num-sep" id="lnMonthly" value="${escHtml(loan?.monthlyInstallment || 0)}" /></div>
      </div>
      ${!isEdit ? `
        <div class="field"><label>حساب بانکی پرداخت‌کننده وام</label>
          <select class="select" id="lnBankSel">
            <option value="1100|">۱۱۰۰ — بانک / صندوق پیش‌فرض</option>
            ${activeBanks.map((b) => `<option value="${escHtml(`${b.accountCode || "1101"}|${b.id}`)}">${toPersianDigits(b.accountCode)} — ${escHtml(b.bankName)}</option>`).join("")}
          </select>
        </div>
        <label class="chip"><input type="checkbox" id="lnPostJournal" checked /> صدور سند حسابداری پرداخت وام (بدهکار ۱۶۰۰ وام پرسنلی)</label>
      ` : ""}
      <div class="field" style="margin-top:8px;"><label>توضیحات</label><input class="input" id="lnNote" value="${escHtml(loan?.note || "")}" /></div>
    `,
    `<button class="btn btn-outline" id="lnCancel">انصراف</button><button class="btn btn-primary" id="lnSave">${isEdit ? "ذخیره تغییرات" : "ثبت وام پرسنلی"}</button>`
  );
  if (!isEdit) {
    const recalcMonthly = () => {
      const p = parseNum(document.getElementById("lnPrincipal").value, 0);
      const c = Math.max(1, parseInt(toLatinDigits(document.getElementById("lnCount").value), 10) || 12);
      document.getElementById("lnRemain").value = String(p);
      document.getElementById("lnMonthly").value = String(Math.round(p / c));
    };
    document.getElementById("lnPrincipal").oninput = recalcMonthly;
    document.getElementById("lnCount").oninput = recalcMonthly;
  }
  document.getElementById("lnCancel").onclick = closeModal;
  document.getElementById("lnSave").onclick = async () => {
    const st = (staff || []).find((s) => s.id === (loan?.staffId || document.getElementById("lnStaff").value));
    const principalAmount = Math.max(0, parseNum(document.getElementById("lnPrincipal").value, 0));
    const remainingAmount = Math.max(0, parseNum(document.getElementById("lnRemain").value, principalAmount));
    const installmentCount = Math.max(1, Math.min(120, parseInt(toLatinDigits(document.getElementById("lnCount").value), 10) || 12));
    const monthlyInstallment = Math.max(0, parseNum(document.getElementById("lnMonthly").value, Math.round(principalAmount / installmentCount)));
    if (!st || principalAmount <= 0) return actions.toast("پرسنل و مبلغ اصل وام الزامی است.");
    const [bCode, bId] = (document.getElementById("lnBankSel")?.value || "1100|").split("|");
    await actions.saveStaffLoan({
      id: loan?.id || "",
      staffId: st.id,
      staffName: st.name,
      grantDateShamsi: toLatinDigits(document.getElementById("lnDate").value.trim() || todayShamsi()),
      principalAmount,
      remainingAmount,
      installmentCount,
      paidInstallments: Number(loan?.paidInstallments) || 0,
      monthlyInstallment,
      bankAccountCode: bCode || "1100",
      bankAccountId: bId || "",
      status: remainingAmount <= 0 ? "SETTLED" : "ACTIVE",
      note: document.getElementById("lnNote").value.trim(),
      postJournal: !isEdit && Boolean(document.getElementById("lnPostJournal")?.checked)
    });
    closeModal();
  };
}

export function showCaseMoadianModal(caseItem, actions, onDone) {
  openModal(
    `مشخصات سامانه مؤدیان پرونده ${caseItem.caseNo}`,
    `
      <div class="grid-2">
        <div class="field"><label>نوع صورتحساب</label>
          <select class="select" id="cmType">
            <option value="1" ${(Number(caseItem.moadianInvoiceType) || 1) === 1 ? "selected" : ""}>نوع ۱ (با اطلاعات کامل خریدار — B2B)</option>
            <option value="2" ${Number(caseItem.moadianInvoiceType) === 2 ? "selected" : ""}>نوع ۲ (مصرف‌کننده نهایی — بدون اطلاعات خریدار)</option>
          </select>
        </div>
        <div class="field"><label>موضوع صورتحساب</label>
          <select class="select" id="cmSubj">
            <option value="1" ${(Number(caseItem.moadianSubject) || 1) === 1 ? "selected" : ""}>۱ — اصلی</option>
            <option value="2" ${Number(caseItem.moadianSubject) === 2 ? "selected" : ""}>۲ — اصلاحی</option>
            <option value="3" ${Number(caseItem.moadianSubject) === 3 ? "selected" : ""}>۳ — ابطالی</option>
            <option value="4" ${Number(caseItem.moadianSubject) === 4 ? "selected" : ""}>۴ — برگشت از فروش</option>
          </select>
        </div>
        <div class="field"><label>روش تسویه</label>
          <select class="select" id="cmSettle">
            <option value="1" ${(Number(caseItem.moadianSettlement) || 1) === 1 ? "selected" : ""}>۱ — نقدی</option>
            <option value="2" ${Number(caseItem.moadianSettlement) === 2 ? "selected" : ""}>۲ — نسیه</option>
            <option value="3" ${Number(caseItem.moadianSettlement) === 3 ? "selected" : ""}>۳ — نقد و نسیه</option>
          </select>
        </div>
        <div class="field"><label>کد رهگیری مالیاتی (TaxID)</label><input class="input input-ltr" id="cmTaxId" value="${escHtml(caseItem.moadianTaxId || "")}" placeholder="پس از ارسال به واسط ثبت کنید" /></div>
      </div>
      <div class="field"><label>شماره مرجع اصلاح/ابطال (RefTaxID)</label><input class="input input-ltr" id="cmRefTaxId" value="${escHtml(caseItem.moadianRefTaxId || "")}" /></div>
    `,
    `<button class="btn btn-outline" id="cmCancel">انصراف</button><button class="btn btn-primary" id="cmSave">ذخیره مشخصات مؤدیان</button>`
  );
  document.getElementById("cmCancel").onclick = onDone || closeModal;
  document.getElementById("cmSave").onclick = async () => {
    const upd = {
      moadianInvoiceType: parseInt(document.getElementById("cmType").value, 10) || 1,
      moadianSubject: parseInt(document.getElementById("cmSubj").value, 10) || 1,
      moadianSettlement: parseInt(document.getElementById("cmSettle").value, 10) || 1,
      moadianTaxId: toLatinDigits(document.getElementById("cmTaxId").value.trim()).slice(0, 64),
      moadianRefTaxId: toLatinDigits(document.getElementById("cmRefTaxId").value.trim()).slice(0, 64)
    };
    await actions.updateCaseFinance(caseItem.id, upd);
    Object.assign(caseItem, upd);
    if (onDone) onDone();
    else closeModal();
  };
}

// ==================== FLOATING SUB-LEDGER (تفصیلی شناور) MODALS ====================

export function showTafziliPartyModal(party, state, actions, backCb = null) {
  const isEdit = !!(party && party.id);
  openModal(
    isEdit ? `ویرایش شخص تفصیلی: ${party.name}` : "تعریف شخص / طرف حساب تفصیلی شناور",
    `
      <div class="grid-2">
        <div class="field">
          <label>گروه شخص *</label>
          <select class="select" id="tpType">
            ${TAFZILI_PARTY_TYPES.map((t) => `<option value="${t.key}" ${(party?.partyType || "PARTNER") === t.key ? "selected" : ""}>${t.labelFa}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>کد تفصیلی (اختیاری)</label><input class="input input-ltr" id="tpCode" value="${escHtml(party?.code || "")}" placeholder="T-101" /></div>
        <div class="field"><label>نام شخص / شریک / شرکت *</label><input class="input" id="tpName" value="${escHtml(party?.name || "")}" placeholder="مثلاً مهندس احمدی" /></div>
        <div class="field">
          <label>نوع شخصیت</label>
          <select class="select" id="tpPersonType">
            <option value="NATURAL" ${(party?.personType || "NATURAL") === "NATURAL" ? "selected" : ""}>حقیقی</option>
            <option value="LEGAL" ${party?.personType === "LEGAL" ? "selected" : ""}>حقوقی</option>
          </select>
        </div>
        <div class="field"><label>کد ملی / شناسه ملی</label><input class="input input-ltr" id="tpNid" value="${escHtml(party?.nid || "")}" /></div>
        <div class="field"><label>کد اقتصادی</label><input class="input input-ltr" id="tpEco" value="${escHtml(party?.eco || "")}" /></div>
        <div class="field"><label>تلفن تماس</label><input class="input input-ltr" id="tpPhone" value="${escHtml(party?.phone || "")}" /></div>
        <div class="field"><label>حساب بانکی / شبا</label><input class="input input-ltr" id="tpBank" value="${escHtml(party?.bankAccount || "")}" /></div>
      </div>
      <div class="field"><label>توضیحات</label><input class="input" id="tpNote" value="${escHtml(party?.note || "")}" /></div>
      ${isEdit ? `<label class="chip"><input type="checkbox" id="tpActive" ${party?.active !== false ? "checked" : ""} /> فعال در لیست انتخاب تفصیلی</label>` : ""}
    `,
    `<button class="btn btn-outline" id="tpCancel">انصراف</button><button class="btn btn-primary" id="tpSave">${isEdit ? "ذخیره تغییرات" : "ذخیره طرف حساب"}</button>`
  );
  document.getElementById("tpCancel").onclick = () => { if (backCb) backCb(); else closeModal(); };
  document.getElementById("tpSave").onclick = async () => {
    const name = document.getElementById("tpName").value.trim();
    if (!name) return actions.toast("نام شخص تفصیلی الزامی است.");
    await actions.saveTafziliParty({
      id: party?.id || "",
      partyType: document.getElementById("tpType").value,
      code: document.getElementById("tpCode").value.trim(),
      name,
      personType: document.getElementById("tpPersonType").value,
      nid: toLatinDigits(document.getElementById("tpNid").value.trim()),
      eco: toLatinDigits(document.getElementById("tpEco").value.trim()),
      phone: toLatinDigits(document.getElementById("tpPhone").value.trim()),
      bankAccount: document.getElementById("tpBank").value.trim(),
      note: document.getElementById("tpNote").value.trim(),
      active: isEdit ? !!document.getElementById("tpActive")?.checked : true
    });
    if (backCb) backCb(); else closeModal();
  };
}

export function showBatchOpeningBalanceModal(state, actions) {
  let openDate = todayShamsi();
  let openMemo = "سند مانده افتتاحیه اشخاص و تفصیلی شناور";
  let rows = [{ tafziliId: "", accountCode: "1200", isDebit: true, amount: 0, description: "" }];

  const renderOpenModal = () => {
    const options = collectUnifiedTafziliOptions({
      tafziliParties: state.tafziliParties || [],
      clients: state.clients || [],
      suppliers: state.suppliers || [],
      staff: state.staff || [],
      includeInactive: false
    });
    const totalD = rows.filter((r) => r.isDebit).reduce((s, r) => s + Math.max(0, Number(r.amount) || 0), 0);
    const totalC = rows.filter((r) => !r.isDebit).reduce((s, r) => s + Math.max(0, Number(r.amount) || 0), 0);
    const netDiff = totalD - totalC;

    openModal(
      "ثبت گروهی مانده افتتاحیه اشخاص (در مقابل ۳۴۰۰)",
      `
        <div class="alert alert-blue" style="margin-bottom:10px;font-size:0.84rem;">
          مانده ابتدای دوره اشخاص را وارد کنید؛ مابه‌التفاوت تراز به‌صورت خودکار در مقابل حساب <strong>۳۴۰۰ (مانده افتتاحیه)</strong> ثبت می‌شود.
        </div>
        <div class="grid-2">
          <div class="field"><label>تاریخ سند افتتاحیه (شمسی)</label><input class="input input-ltr" id="obDate" value="${escHtml(openDate)}" /></div>
          <div class="field"><label>شرح سند</label><input class="input" id="obMemo" value="${escHtml(openMemo)}" /></div>
        </div>
        <div class="section-header" style="margin:8px 0;">
          <strong>ردیف‌های مانده اشخاص (${toPersianDigits(rows.length)})</strong>
          <button type="button" class="btn btn-outline btn-sm" id="obAddRow">+ افزودن شخص دیگر</button>
        </div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>شخص / طرف حساب</th><th>سرفصل حساب</th><th>ماهیت</th><th>مبلغ (ریال)</th><th>شرح ردیف</th><th></th></tr></thead>
            <tbody>
              ${rows.map((r, i) => `
                <tr>
                  <td style="min-width:190px;">
                    <select class="select ob-taf" data-idx="${i}">
                      <option value="">-- انتخاب شخص --</option>
                      ${options.map((o) => `<option value="${escHtml(o.id)}" ${r.tafziliId === o.id ? "selected" : ""}>${escHtml(o.name)} (${escHtml(tafziliTypeLabelFa(o.type))})</option>`).join("")}
                    </select>
                  </td>
                  <td style="min-width:180px;">
                    <select class="select ob-acct" data-idx="${i}">
                      ${CHART_OF_ACCOUNTS.filter((a) => a.code !== "3400").map((a) => `<option value="${a.code}" ${r.accountCode === a.code ? "selected" : ""}>${toPersianDigits(a.code)} — ${a.name}</option>`).join("")}
                    </select>
                  </td>
                  <td>
                    <select class="select ob-side" data-idx="${i}">
                      <option value="DEBIT" ${r.isDebit ? "selected" : ""}>مانده بدهکار</option>
                      <option value="CREDIT" ${!r.isDebit ? "selected" : ""}>مانده بستانکار</option>
                    </select>
                  </td>
                  <td><input class="input input-ltr num-sep ob-amt" data-idx="${i}" style="width:130px;" value="${Math.round(Number(r.amount) || 0)}" /></td>
                  <td><input class="input ob-desc" data-idx="${i}" value="${escHtml(r.description || "")}" placeholder="اختیاری" /></td>
                  <td>${rows.length > 1 ? `<button type="button" class="btn btn-outline btn-sm ob-del" data-idx="${i}" style="color:var(--crimson);">✕</button>` : ""}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
        <div class="alert alert-slate" id="obSummaryBox" style="margin-top:10px;margin-bottom:0;">
          ${Math.abs(netDiff) < 1
            ? "جمع مانده بدهکار و بستانکار متوازن است."
            : netDiff > 0
              ? `ردیف تراز بستانکار در حساب <strong>۳۴۰۰ (مانده افتتاحیه)</strong> به مبلغ <strong>${formatRial(netDiff)}</strong> اضافه می‌شود.`
              : `ردیف تراز بدهکار در حساب <strong>۳۴۰۰ (مانده افتتاحیه)</strong> به مبلغ <strong>${formatRial(-netDiff)}</strong> اضافه می‌شود.`}
        </div>
      `,
      `<button class="btn btn-outline" id="obCancel">انصراف</button><button class="btn btn-primary" id="obSave">ثبت سند افتتاحیه</button>`,
      true
    );

    const captureOb = () => {
      openDate = document.getElementById("obDate")?.value?.trim() || todayShamsi();
      openMemo = document.getElementById("obMemo")?.value || openMemo;
      rows = rows.map((r, i) => ({
        tafziliId: document.querySelector(`.ob-taf[data-idx="${i}"]`)?.value || "",
        accountCode: document.querySelector(`.ob-acct[data-idx="${i}"]`)?.value || r.accountCode,
        isDebit: (document.querySelector(`.ob-side[data-idx="${i}"]`)?.value || "DEBIT") === "DEBIT",
        amount: Math.max(0, parseNum(document.querySelector(`.ob-amt[data-idx="${i}"]`)?.value, 0)),
        description: document.querySelector(`.ob-desc[data-idx="${i}"]`)?.value?.trim() || ""
      }));
    };

    const refreshObSummary = () => {
      captureOb();
      const d = rows.filter((r) => r.isDebit).reduce((s, r) => s + r.amount, 0);
      const c = rows.filter((r) => !r.isDebit).reduce((s, r) => s + r.amount, 0);
      const df = d - c;
      const box = document.getElementById("obSummaryBox");
      if (box) {
        box.innerHTML = Math.abs(df) < 1
          ? "جمع مانده بدهکار و بستانکار متوازن است."
          : df > 0
            ? `ردیف تراز بستانکار در حساب <strong>۳۴۰۰ (مانده افتتاحیه)</strong> به مبلغ <strong>${formatRial(df)}</strong> اضافه می‌شود.`
            : `ردیف تراز بدهکار در حساب <strong>۳۴۰۰ (مانده افتتاحیه)</strong> به مبلغ <strong>${formatRial(-df)}</strong> اضافه می‌شود.`;
      }
    };

    document.querySelectorAll(".ob-side").forEach((s) => { s.onchange = refreshObSummary; });
    document.querySelectorAll(".ob-amt").forEach((inp) => { inp.oninput = refreshObSummary; });
    document.getElementById("obAddRow").onclick = () => {
      captureOb();
      rows.push({ tafziliId: "", accountCode: "1200", isDebit: true, amount: 0, description: "" });
      renderOpenModal();
    };
    document.querySelectorAll(".ob-del").forEach((b) => {
      b.onclick = () => {
        captureOb();
        if (rows.length <= 1) return;
        rows.splice(Number(b.dataset.idx), 1);
        renderOpenModal();
      };
    });
    document.getElementById("obCancel").onclick = closeModal;
    document.getElementById("obSave").onclick = async () => {
      captureOb();
      const items = rows
        .filter((r) => r.tafziliId && r.accountCode && r.amount > 0)
        .map((r) => {
          const opt = options.find((o) => o.id === r.tafziliId);
          return {
            tafziliId: r.tafziliId,
            tafziliType: opt?.type || "OTHER",
            tafziliName: opt?.name || "",
            accountCode: r.accountCode,
            isDebit: r.isDebit,
            amount: r.amount,
            description: r.description
          };
        });
      const built = buildOpeningBalanceJournalLines(items);
      if (built.length < 2) return actions.toast("حداقل یک ردیف معتبر با شخص، حساب و مبلغ بزرگ‌تر از صفر وارد کنید.");
      await actions.postTafziliOpeningBalances(openDate, openMemo, items);
      closeModal();
    };
  };

  renderOpenModal();
}

export function showTafziliStatementModal({ tafziliId, tafziliName, tafziliType, accountFilter = "" }, state) {
  const typeLabel = tafziliTypeLabelFa(tafziliType);
  const rows = computeTafziliStatement({
    journals: state.journals || [],
    tafziliId,
    accountCodeFilter: accountFilter,
    cases: state.cases || []
  });
  const totalD = rows.reduce((s, r) => s + r.debit, 0);
  const totalC = rows.reduce((s, r) => s + r.credit, 0);
  const net = totalD - totalC;
  const balTag = Math.abs(net) < 1 ? "تسویه" : net > 0 ? "بدهکار" : "بستانکار";

  openModal(
    `کاردکس و گردش حساب: ${tafziliName} (${typeLabel})`,
    `
      <div class="kpi-grid" style="margin-bottom:10px;">
        <div class="kpi-card"><div class="kpi-label">جمع بدهکار</div><div class="kpi-value">${formatRial(totalD)}</div></div>
        <div class="kpi-card"><div class="kpi-label">جمع بستانکار</div><div class="kpi-value">${formatRial(totalC)}</div></div>
        <div class="kpi-card"><div class="kpi-label">مانده نهایی (${balTag})</div><div class="kpi-value" style="color:${net > 1 ? "var(--primary-dark)" : net < -1 ? "var(--crimson)" : "var(--emerald)"};">${formatRial(Math.abs(net))}</div></div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>سند #</th><th>تاریخ</th><th>حساب</th><th>شرح</th><th>بدهکار</th><th>بستانکار</th><th>مانده در گردش</th></tr></thead>
          <tbody>
            ${rows.map((r) => {
              const desc = [r.memo, r.lineDescription].filter(Boolean).filter((v, i, a) => a.indexOf(v) === i).join(" — ");
              const rt = Math.abs(r.runningBalance) < 1 ? "تسویه" : r.runningBalance > 0 ? "بد" : "بس";
              return `
                <tr>
                  <td>#${toPersianDigits(r.entryNo)}</td>
                  <td>${toPersianDigits(r.dateShamsi)}</td>
                  <td>${toPersianDigits(r.accountCode)} — ${escHtml(r.accountName)}</td>
                  <td>${escHtml(desc)}</td>
                  <td>${r.debit ? formatRial(r.debit, "") : "-"}</td>
                  <td>${r.credit ? formatRial(r.credit, "") : "-"}</td>
                  <td><strong>${formatRial(Math.abs(r.runningBalance), "")} (${rt})</strong></td>
                </tr>
              `;
            }).join("") || `<tr><td colspan="7" class="muted">تراکنشی در دفتر روزنامه ثبت نشده است.</td></tr>`}
          </tbody>
        </table>
      </div>
    `,
    `<button class="btn btn-outline" id="tsClose">بستن</button>${rows.length ? `<button class="btn btn-primary" id="tsExportCsv">خروجی CSV گردش حساب</button>` : ""}`,
    true
  );
  document.getElementById("tsClose").onclick = closeModal;
  const expBtn = document.getElementById("tsExportCsv");
  if (expBtn) {
    expBtn.onclick = () => {
      downloadCsvFile(
        buildTafziliStatementCsvString(tafziliName, typeLabel, rows),
        `tafzili-statement-${tafziliId}.csv`
      );
    };
  }
}

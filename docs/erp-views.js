import {
  CASE_STAGES,
  COST_CENTERS,
  DEFAULT_SITE_VISIBILITY,
  USER_ROLES,
  computeContractPnl,
  computeFinancialStatements,
  computeFinancialSummary,
  computeTrialBalance,
  defaultPublicSiteData,
  effectiveContractTotal,
  escHtml,
  estimatePublicSiteBytes,
  formatPlainNumber,
  formatRial,
  imageDataUrlFromBase64,
  isBankAccountCode,
  normalizePublicSitePayload,
  normalizeReportSidebarLogos,
  normalizeWhatsappNumber,
  remainingAnnualLeaveDays,
  resolveAccountName,
  roleMeta,
  rolesLabelFa,
  TAFZILI_PARTY_TYPES,
  collectUnifiedTafziliOptions,
  computeTafziliLedgers,
  findCasesMissingInvoiceJournal,
  tafziliTypeLabelFa,
  toPersianDigits
} from "./erp-math.mjs";
import { mergeWithInspectionDefaults } from "./erp-templates.mjs";
import {
  buildAnnualTaxDossierCsvString,
  buildMoadianInvoiceRows,
  buildQuarterly169Summary,
  computeAnnualTaxDossier,
  computeAssetAnnualDepreciation,
  computeMultiColumnTrialBalance,
  computePartySubLedgers,
  parseFiscalConfig,
  validateTaxCompliance
} from "./erp-tax-compliance.mjs";

// ==================== SIGNATURE PAD (ANDROID STROKE COMPATIBLE) ====================

export function createSignaturePad(canvas, initialData = "") {
  const strokes = [];
  if (initialData && typeof initialData === "string") {
    for (const seg of initialData.split("|")) {
      const pts = [];
      for (const pair of seg.split(";")) {
        const [xStr, yStr] = pair.split(",");
        const x = Number(xStr);
        const y = Number(yStr);
        if (Number.isFinite(x) && Number.isFinite(y)) pts.push({ x, y });
      }
      if (pts.length >= 2) strokes.push(pts);
    }
  }

  let activeStroke = [];
  let drawing = false;

  function resizeAndDraw() {
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(200, Math.round(rect.width || 320));
    const h = Math.max(120, Math.round(rect.height || 160));
    if (canvas.width !== w || canvas.height !== h) {
      canvas.width = w;
      canvas.height = h;
    }
    const ctx = canvas.getContext("2d");
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, w, h);
    ctx.strokeStyle = "#0f172a";
    ctx.lineWidth = 2.6;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    const all = activeStroke.length >= 2 ? [...strokes, activeStroke] : strokes;
    for (const st of all) {
      if (st.length < 2) continue;
      ctx.beginPath();
      ctx.moveTo(st[0].x * w, st[0].y * h);
      for (let i = 1; i < st.length; i++) {
        ctx.lineTo(st[i].x * w, st[i].y * h);
      }
      ctx.stroke();
    }
  }

  function normPt(ev) {
    const rect = canvas.getBoundingClientRect();
    const x = Math.min(1, Math.max(0, (ev.clientX - rect.left) / Math.max(1, rect.width)));
    const y = Math.min(1, Math.max(0, (ev.clientY - rect.top) / Math.max(1, rect.height)));
    return { x, y };
  }

  canvas.addEventListener("pointerdown", (e) => {
    e.preventDefault();
    canvas.setPointerCapture(e.pointerId);
    drawing = true;
    activeStroke = [normPt(e)];
    resizeAndDraw();
  });

  canvas.addEventListener("pointermove", (e) => {
    if (!drawing) return;
    e.preventDefault();
    activeStroke.push(normPt(e));
    resizeAndDraw();
  });

  const finish = () => {
    if (!drawing) return;
    drawing = false;
    if (activeStroke.length >= 2) strokes.push(activeStroke);
    activeStroke = [];
    resizeAndDraw();
  };
  canvas.addEventListener("pointerup", finish);
  canvas.addEventListener("pointercancel", finish);

  setTimeout(resizeAndDraw, 30);

  return {
    clear() {
      strokes.length = 0;
      activeStroke = [];
      resizeAndDraw();
    },
    serialize() {
      return strokes
        .map((st) => st.map((p) => `${p.x.toFixed(4)},${p.y.toFixed(4)}`).join(";"))
        .join("|");
    }
  };
}

export function renderStaticSignatureSvg(strokeStr) {
  if (!strokeStr) return `<span class="muted">امضا ثبت نشده</span>`;
  if (strokeStr.startsWith("data:image")) {
    return `<img src="${escHtml(strokeStr)}" alt="signature" style="max-height:60px;max-width:160px;object-fit:contain;" />`;
  }
  const paths = [];
  for (const seg of strokeStr.split("|")) {
    const pts = seg.split(";").map((p) => {
      const [x, y] = p.split(",").map(Number);
      return Number.isFinite(x) && Number.isFinite(y) ? `${(x * 200).toFixed(1)},${(y * 80).toFixed(1)}` : null;
    }).filter(Boolean);
    if (pts.length >= 2) {
      paths.push(`<polyline fill="none" stroke="#0f172a" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" points="${pts.join(" ")}" />`);
    }
  }
  if (!paths.length) return `<span class="muted">امضا ثبت نشده</span>`;
  return `<svg viewBox="0 0 200 80" width="140" height="56" style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:8px;">${paths.join("")}</svg>`;
}

// ==================== PHOTO WATERMARKER ON CANVAS ====================

export function processWatermarkedImageFile(file, { caseNo = "", itemLabel = "", dateShamsi = "", timeStr = "", gpsCoords = "" }) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("خطا در خواندن فایل تصویر"));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("فایل انتخاب‌شده تصویر معتبر نیست"));
      img.onload = () => {
        const maxDim = 960;
        let w = img.width;
        let h = img.height;
        if (w > maxDim || h > maxDim) {
          if (w >= h) {
            h = Math.round((h * maxDim) / w);
            w = maxDim;
          } else {
            w = Math.round((w * maxDim) / h);
            h = maxDim;
          }
        }
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, w, h);

        // Watermark bar
        const barH = Math.max(46, Math.round(h * 0.1));
        ctx.fillStyle = "rgba(15, 23, 42, 0.72)";
        ctx.fillRect(0, h - barH, w, barH);
        ctx.fillStyle = "#ffffff";
        const fontSize = Math.max(12, Math.round(barH * 0.34));
        ctx.font = `bold ${fontSize}px Tahoma, Vazirmatn, sans-serif`;
        ctx.textAlign = "right";
        ctx.direction = "rtl";
        const line1 = `${caseNo ? `پرونده ${caseNo} • ` : ""}${itemLabel || "مستندات بازرسی میدانی"}`;
        const line2 = `${toPersianDigits(dateShamsi)} ${toPersianDigits(timeStr)}${gpsCoords ? ` • GPS: ${gpsCoords}` : ""}`;
        ctx.fillText(line1, w - 12, h - barH + fontSize + 6);
        ctx.fillStyle = "#feb603";
        ctx.font = `${Math.max(11, fontSize - 1)}px Tahoma, Vazirmatn, sans-serif`;
        ctx.fillText(line2, w - 12, h - 10);

        // Compress under 240,000 chars so Firestore rule <= 250000 never fails
        let quality = 0.72;
        let dataUrl = canvas.toDataURL("image/jpeg", quality);
        while (dataUrl.length > 235000 && quality > 0.25) {
          quality -= 0.12;
          dataUrl = canvas.toDataURL("image/jpeg", quality);
        }
        const base64 = dataUrl.includes(",") ? dataUrl.split(",")[1] : dataUrl;
        resolve({ base64, dataUrl });
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

// ==================== DASHBOARD VIEW ====================

export function renderDashboardView(state, actions) {
  const { workspace, cases, courses, contracts, nonConformities, leaveRequests, cheques, journals, perm } = state;
  const summary = computeFinancialSummary(journals);

  const openNcs = nonConformities.filter((n) => n.status === "OPEN").length;
  const pendingLeaves = leaveRequests.filter((l) => l.status === "PENDING").length;
  const pendingCheques = cheques.filter((c) => c.status === "PENDING").length;
  const activeContracts = contracts.filter((c) => c.status === "ACTIVE").length;
  const activeCases = cases.filter((c) => c.stage < 4).length;

  const ccCards = [
    { key: "INSPECTION", label: "بازرسی و ایمنی", rev: summary.inspectionRevenue, exp: summary.inspectionExpenses, color: "#06398a" },
    { key: "TRAINING", label: "آموزش و دوره‌ها", rev: summary.trainingRevenue, exp: summary.trainingExpenses, color: "#158017" },
    { key: "CONTRACTING", label: "پیمانکاری و ستاد", rev: summary.contractingRevenue, exp: summary.contractingExpenses, color: "#e06d06" },
    { key: "GENERAL", label: "عمومی و اداری", rev: summary.generalRevenue, exp: summary.generalExpenses, color: "#475569" }
  ];
  const maxCcVal = Math.max(1, ...ccCards.map((c) => Math.max(c.rev, c.exp)));

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">داشبورد مدیریتی</h1>
        <div class="muted">${escHtml(workspace.name)} • نقش شما: ${escHtml(rolesLabelFa(perm.roles))}</div>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        ${perm.canEditCaseFinance ? `<button class="btn btn-primary btn-sm" data-act="new-case">+ پرونده بازرسی</button>` : ""}
        ${perm.canContractOps ? `<button class="btn btn-outline btn-sm" data-act="new-contract">+ پیمان جدید</button>` : ""}
        ${perm.canManageCourses ? `<button class="btn btn-outline btn-sm" data-act="new-course">+ دوره آموزشی</button>` : ""}
        <button class="btn btn-outline btn-sm" data-act="verify-cert">🔍 استعلام اصالت گواهینامه</button>
      </div>
    </div>

    ${perm.canAccessAccounting ? `
      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-label">موجودی بانک و صندوق</div>
          <div class="kpi-value" style="color:var(--primary);">${formatRial(summary.bankBalance)}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">مطالبات از کارفرمایان</div>
          <div class="kpi-value" style="color:var(--blue);">${formatRial(summary.receivables)}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">سپرده‌های حسن انجام کار و بیمه</div>
          <div class="kpi-value" style="color:var(--amber);">${formatRial(summary.performanceRetentionHeld + summary.insuranceRetentionHeld)}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">سود (زیان) خالص دوره</div>
          <div class="kpi-value" style="color:${summary.netProfit >= 0 ? "var(--emerald)" : "var(--crimson)"};">${formatRial(summary.netProfit)}</div>
        </div>
      </div>
    ` : ""}

    <div class="grid-2">
      <div class="card">
        <div class="section-header" style="margin-bottom:10px;">
          <strong>عملکرد ۴ مرکز هزینه (درآمد در برابر هزینه)</strong>
        </div>
        ${ccCards.map((c) => `
          <div class="bar-row">
            <div class="list-row">
              <strong style="font-size:0.86rem;">${c.label}</strong>
              <span class="muted" style="font-size:0.8rem;">سود: ${formatRial(c.rev - c.exp)}</span>
            </div>
            <div style="font-size:0.78rem;color:var(--muted);">درآمد: ${formatRial(c.rev)} | هزینه: ${formatRial(c.exp)}</div>
            <div class="bar-track">
              <div class="bar-fill" style="width:${Math.round((c.rev / maxCcVal) * 100)}%;background:${c.color};"></div>
            </div>
          </div>
        `).join("")}
      </div>

      <div class="card">
        <div class="section-header" style="margin-bottom:10px;">
          <strong>هشدارها و کارتابل عملیاتی</strong>
        </div>
        <div class="list-card">
          <div class="list-row">
            <span>پرونده‌های بازرسی در جریان</span>
            <span class="badge badge-teal">${toPersianDigits(activeCases)} پرونده</span>
          </div>
        </div>
        <div class="list-card">
          <div class="list-row">
            <span>پیمان‌ها و قراردادهای فعال</span>
            <span class="badge badge-amber">${toPersianDigits(activeContracts)} پیمان</span>
          </div>
        </div>
        <div class="list-card">
          <div class="list-row">
            <span>عدم انطباق‌های باز (NC)</span>
            <span class="badge ${openNcs > 0 ? "badge-crimson" : "badge-emerald"}">${toPersianDigits(openNcs)} مورد</span>
          </div>
        </div>
        <div class="list-card">
          <div class="list-row">
            <span>درخواست‌های مرخصی / مأموریت منتظر تأیید</span>
            <span class="badge ${pendingLeaves > 0 ? "badge-amber" : "badge-slate"}">${toPersianDigits(pendingLeaves)} درخواست</span>
          </div>
        </div>
        ${perm.canAccessAccounting ? `
          <div class="list-card">
            <div class="list-row">
              <span>چک‌های در جریان</span>
              <span class="badge badge-blue">${toPersianDigits(pendingCheques)} فقره</span>
            </div>
          </div>
        ` : ""}
      </div>
    </div>
  `;
}

// ==================== CASES VIEW ====================

export function renderCasesView(state) {
  const { cases, ui, perm } = state;
  const search = (ui.caseSearch || "").trim().toLowerCase();
  const modeFilter = ui.caseModeFilter || "ALL"; // ALL | NORMAL | CONTRACT
  const stageFilter = ui.caseStageFilter ?? -1;

  const filtered = cases
    .filter((c) => {
      if (modeFilter === "NORMAL" && c.contractId) return false;
      if (modeFilter === "CONTRACT" && !c.contractId) return false;
      if (stageFilter >= 0 && Number(c.stage) !== stageFilter) return false;
      if (search) {
        const hay = `${c.caseNo} ${c.clientName} ${c.serviceName} ${c.contractCode} ${c.expertName}`.toLowerCase();
        if (!hay.includes(search)) return false;
      }
      return true;
    })
    .sort((a, b) => String(b.dateShamsi || "").localeCompare(String(a.dateShamsi || "")));

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">${perm.canEditCaseFinance ? "پرونده‌های بازرسی و ارزیابی ایمنی" : "کارتابل بازرسی میدانی"}</h1>
        <div class="muted">${toPersianDigits(filtered.length)} پرونده نمایش داده می‌شود</div>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        ${(perm.canEditCaseFinance || perm.canAccessAccounting) && cases.length ? `<button class="btn btn-outline btn-sm" data-act="export-cases-csv">خروجی CSV</button>` : ""}
        ${perm.canEditCaseFinance ? `<button class="btn btn-primary" data-act="new-case">+ پرونده بازرسی جدید</button>` : ""}
      </div>
    </div>

    <div class="card">
      <div class="grid-2" style="margin-bottom:10px;">
        <input class="input" id="caseSearchInput" placeholder="جستجوی شماره پرونده، کارفرما، خدمت یا کد پیمان..." value="${escHtml(ui.caseSearch || "")}" />
        <div class="chips-row" style="margin:0;">
          <button class="chip ${modeFilter === "ALL" ? "active" : ""}" data-case-mode="ALL">همه</button>
          <button class="chip ${modeFilter === "NORMAL" ? "active" : ""}" data-case-mode="NORMAL">عادی / فاکتوری</button>
          <button class="chip ${modeFilter === "CONTRACT" ? "active" : ""}" data-case-mode="CONTRACT">پیمانی / ستاد</button>
        </div>
      </div>
      <div class="chips-row" style="margin-bottom:0;">
        <button class="chip ${stageFilter === -1 ? "active" : ""}" data-case-stage="-1">همه مراحل</button>
        ${CASE_STAGES.map((st) => `<button class="chip ${stageFilter === st.step ? "active" : ""}" data-case-stage="${st.step}">${st.labelFa}</button>`).join("")}
      </div>
    </div>

    ${filtered.length === 0 ? `<div class="card muted" style="text-align:center;padding:28px;">پرونده‌ای مطابق فیلتر یافت نشد.</div>` : ""}

    ${filtered.map((c) => {
      const st = CASE_STAGES.find((s) => s.step === Number(c.stage)) || CASE_STAGES[0];
      const total = (Number(c.netAmount) || 0) + (Number(c.vatAmount) || 0);
      const balance = Math.max(0, total - (Number(c.paidAmount) || 0));
      return `
        <div class="list-card" style="cursor:pointer;" data-open-case="${escHtml(c.id)}">
          <div class="list-row">
            <div>
              <strong>${escHtml(c.caseNo)} — ${escHtml(c.clientName)}</strong>
              <div class="muted">${escHtml(c.serviceName || c.serviceCode)} • تاریخ: ${toPersianDigits(c.dateShamsi)}</div>
            </div>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              ${c.contractId ? `<span class="badge badge-amber">پیمان ${escHtml(c.contractCode)}</span>` : `<span class="badge badge-slate">عادی</span>`}
              <span class="badge ${st.colorClass}">${st.labelFa}</span>
            </div>
          </div>
          <div class="list-row" style="font-size:0.83rem;">
            <span class="muted">کارشناس: ${escHtml(c.expertName || "تعیین نشده")} ${c.overallResult ? `• نتیجه: <strong>${escHtml(c.overallResult)}</strong>` : ""}</span>
            ${perm.canEditCaseFinance ? `<span>جمع: <strong>${formatRial(total)}</strong> ${balance > 0 ? `<span style="color:var(--crimson);">(مانده: ${formatRial(balance)})</span>` : `<span style="color:var(--emerald);">✓ تسویه</span>`}</span>` : ""}
          </div>
        </div>
      `;
    }).join("")}
  `;
}

// ==================== CONTRACTING VIEW ====================

export function renderContractingView(state) {
  const { contracts, cases, courses, contractSubCache, purchases, payrollRuns, journals, ui, perm } = state;
  const search = (ui.contractSearch || "").trim().toLowerCase();
  const domainFilter = ui.contractDomainFilter || "ALL";

  const filtered = contracts.filter((ct) => {
    if (domainFilter !== "ALL" && (ct.serviceDomain || "CONTRACTING") !== domainFilter) return false;
    if (search) {
      const hay = `${ct.contractCode} ${ct.title} ${ct.clientName} ${ct.setadTenderNo}`.toLowerCase();
      if (!hay.includes(search)) return false;
    }
    return true;
  });

  const domainLabels = {
    CONTRACTING: "پیمانکاری و پروژه",
    INSPECTION: "بازرسی پیمانی / ستاد",
    TRAINING: "آموزش پیمانی / ستاد",
    MIXED: "پیمان جامع"
  };

  const statusLabels = {
    DRAFT: ["پیش‌نویس", "badge-slate"],
    ACTIVE: ["در حال اجرا", "badge-emerald"],
    SUSPENDED: ["تعلیق", "badge-amber"],
    COMPLETED: ["خاتمه‌یافته", "badge-blue"],
    SETTLED: ["تسویه قطعی", "badge-purple"]
  };

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">پیمانکاری، مناقصات ستاد و پروژه‌ها</h1>
        <div class="muted">${toPersianDigits(filtered.length)} پیمان ثبت‌شده</div>
      </div>
      ${perm.canContractOps ? `<button class="btn btn-primary" data-act="new-contract">+ ثبت پیمان / مناقصه جدید</button>` : ""}
    </div>

    <div class="card">
      <div class="grid-2" style="margin-bottom:8px;">
        <input class="input" id="contractSearchInput" placeholder="جستجوی کد پیمان، عنوان، کارفرما یا شماره ستاد..." value="${escHtml(ui.contractSearch || "")}" />
        <div class="chips-row" style="margin:0;">
          <button class="chip ${domainFilter === "ALL" ? "active" : ""}" data-contract-domain="ALL">همه</button>
          <button class="chip ${domainFilter === "CONTRACTING" ? "active" : ""}" data-contract-domain="CONTRACTING">پیمانکاری</button>
          <button class="chip ${domainFilter === "INSPECTION" ? "active" : ""}" data-contract-domain="INSPECTION">بازرسی پیمانی</button>
          <button class="chip ${domainFilter === "TRAINING" ? "active" : ""}" data-contract-domain="TRAINING">آموزش پیمانی</button>
        </div>
      </div>
    </div>

    ${filtered.length === 0 ? `<div class="card muted" style="text-align:center;padding:28px;">پیمانی یافت نشد.</div>` : ""}

    ${filtered.map((ct) => {
      const sub = contractSubCache[ct.id] || { statements: [], subcontractStatements: [] };
      const pnl = computeContractPnl(ct, sub.statements, sub.subcontractStatements, purchases, payrollRuns, journals, cases, courses);
      const [stText, stCls] = statusLabels[ct.status] || statusLabels.ACTIVE;
      const linkedC = cases.filter((c) => c.contractId === ct.id).length;
      const linkedTrn = courses.filter((c) => c.contractId === ct.id).length;
      return `
        <div class="list-card" style="cursor:pointer;" data-open-contract="${escHtml(ct.id)}">
          <div class="list-row">
            <div>
              <strong>${escHtml(ct.contractCode)} — ${escHtml(ct.title)}</strong>
              <div class="muted">${escHtml(ct.clientName || "-")} • ${domainLabels[ct.serviceDomain || "CONTRACTING"] || ""} ${ct.setadTenderNo ? `• ستاد: ${escHtml(ct.setadTenderNo)}` : ""}</div>
            </div>
            <span class="badge ${stCls}">${stText}</span>
          </div>
          <div class="list-row" style="font-size:0.83rem;">
            <span>مبلغ کل پیمان: <strong>${formatRial(effectiveContractTotal(ct))}</strong></span>
            <span>پیشرفت مالی: <strong>${toPersianDigits(pnl.financialProgressPercent.toFixed(1))}٪</strong></span>
            ${linkedC || linkedTrn ? `<span class="badge badge-teal">${toPersianDigits(linkedC)} بازرسی • ${toPersianDigits(linkedTrn)} دوره</span>` : ""}
          </div>
          <div class="bar-track"><div class="bar-fill" style="width:${Math.min(100, Math.round(pnl.financialProgressPercent))}%;background:var(--primary);"></div></div>
        </div>
      `;
    }).join("")}
  `;
}

// ==================== COURSES VIEW ====================

export function renderCoursesView(state) {
  const { courses, ui, perm } = state;
  const search = (ui.courseSearch || "").trim().toLowerCase();
  const modeFilter = ui.courseModeFilter || "ALL";

  const filtered = courses.filter((crs) => {
    if (modeFilter === "NORMAL" && crs.contractId) return false;
    if (modeFilter === "CONTRACT" && !crs.contractId) return false;
    if (search) {
      const hay = `${crs.courseCode} ${crs.title} ${crs.instructorName} ${crs.clientName} ${crs.contractCode}`.toLowerCase();
      if (!hay.includes(search)) return false;
    }
    return true;
  });

  const stMap = { PLANNED: ["برنامه‌ریزی", "badge-slate"], ONGOING: ["در حال برگزاری", "badge-amber"], COMPLETED: ["پایان‌یافته", "badge-emerald"] };

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">${perm.canManageCourses ? "دوره‌های آموزشی، آزمون آنلاین و گواهینامه‌ها" : "پنل مدرس — حضور و غیاب و ثبت نمرات"}</h1>
        <div class="muted">${toPersianDigits(filtered.length)} دوره آموزشی</div>
      </div>
      ${perm.canManageCourses ? `<button class="btn btn-primary" data-act="new-course">+ دوره آموزشی جدید</button>` : ""}
    </div>

    <div class="card">
      <div class="grid-2" style="margin-bottom:0;">
        <input class="input" id="courseSearchInput" placeholder="جستجوی کد دوره، عنوان، مدرس یا پیمان..." value="${escHtml(ui.courseSearch || "")}" />
        <div class="chips-row" style="margin:0;">
          <button class="chip ${modeFilter === "ALL" ? "active" : ""}" data-course-mode="ALL">همه</button>
          <button class="chip ${modeFilter === "NORMAL" ? "active" : ""}" data-course-mode="NORMAL">عادی / فاکتوری</button>
          <button class="chip ${modeFilter === "CONTRACT" ? "active" : ""}" data-course-mode="CONTRACT">پیمانی / ستاد</button>
        </div>
      </div>
    </div>

    ${filtered.length === 0 ? `<div class="card muted" style="text-align:center;padding:28px;">دوره‌ای یافت نشد.</div>` : ""}

    ${filtered.map((crs) => {
      const [stLbl, stCls] = stMap[crs.status] || stMap.PLANNED;
      const attCount = (crs.attendees || []).length;
      return `
        <div class="list-card" style="cursor:pointer;" data-open-course="${escHtml(crs.id)}">
          <div class="list-row">
            <div>
              <strong>${escHtml(crs.courseCode)} — ${escHtml(crs.title)}</strong>
              <div class="muted">مدرس: ${escHtml(crs.instructorName || "-")} • مدت: ${toPersianDigits(crs.durationHours || 8)} ساعت • ${escHtml(crs.periodShamsi || "")}</div>
            </div>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              ${crs.contractId ? `<span class="badge badge-amber">پیمان ${escHtml(crs.contractCode)}</span>` : ""}
              <span class="badge ${stCls}">${stLbl}</span>
            </div>
          </div>
          <div class="list-row" style="font-size:0.83rem;">
            <span>فراگیران: <strong>${toPersianDigits(attCount)} نفر</strong></span>
            ${crs.sharedExamToken ? `<span class="badge badge-purple">آزمون آنلاین: ${escHtml(crs.sharedExamToken)}</span>` : ""}
          </div>
        </div>
      `;
    }).join("")}
  `;
}

// ==================== ADMIN OFFICE, SECRETARIAT & HR VIEW ====================

export function renderAdminOfficeView(state) {
  const { officeLetters, leaveRequests, meetingMinutes, officeTasks, payrollRuns, staff, perm, ui, uid } = state;

  const tabs = [];
  if (perm.canLettersMeetings) tabs.push(["LETTERS", "دبیرخانه و مکاتبات"]);
  if (perm.canRequestSelfLeave || perm.canReviewLeaves || perm.canLettersMeetings) tabs.push(["LEAVES", "مرخصی و مأموریت"]);
  if (perm.canLettersMeetings) tabs.push(["MEETINGS", "صورتجلسات"]);
  tabs.push(["TASKS", "وظایف و کارتابل"]);
  if (perm.canManagePayroll) tabs.push(["PAYROLL", "حقوق و دستمزد"]);

  const subTab = tabs.some(([k]) => k === ui.adminSubTab) ? ui.adminSubTab : (tabs[0]?.[0] || "TASKS");
  const myStaff = (staff || []).find((s) => s.uid === uid) || null;
  const leaveBalance = remainingAnnualLeaveDays(myStaff, leaveRequests);

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">امور اداری، دبیرخانه و منابع انسانی</h1>
        <div class="muted">مکاتبات، مرخصی/مأموریت، صورتجلسات، پیگیری وظایف و محاسبه حقوق</div>
      </div>
    </div>

    <div class="chips-row">
      ${tabs.map(([k, lbl]) => `<button class="chip ${subTab === k ? "active" : ""}" data-admin-tab="${k}">${lbl}</button>`).join("")}
    </div>

    ${subTab === "LETTERS" && perm.canLettersMeetings ? `
      <div class="card">
        <div class="section-header">
          <strong>ثبت و اندیکاتور نامه‌های دبیرخانه (${toPersianDigits(officeLetters.length)})</strong>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${perm.canCustomizeSeals ? `<button class="btn btn-outline btn-sm" data-open-seal-studio="OFFICIAL_LETTER">محل مهر و امضای نامه</button>` : ""}
            <button class="btn btn-primary btn-sm" data-act="new-letter">+ نامه جدید</button>
          </div>
        </div>
        ${officeLetters.length === 0 ? `<div class="muted">نامه‌ای ثبت نشده است.</div>` : officeLetters.map((l) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(l.letterNo)} — ${escHtml(l.subject)}</strong>
                <div class="muted">${l.letterType === "INCOMING" ? "وارده" : l.letterType === "INTERNAL" ? "داخلی" : "صادره"} • طرف: ${escHtml(l.partyName || "-")} • ${toPersianDigits(l.dateShamsi)}</div>
              </div>
              <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                <span class="badge badge-teal">${escHtml(l.status)}</span>
                <button class="btn btn-outline btn-sm" data-open-letter="${escHtml(l.id)}">ویرایش / چاپ</button>
                <button class="btn btn-primary btn-sm" data-print-letter="${escHtml(l.id)}">چاپ رسمی</button>
              </div>
            </div>
          </div>
        `).join("")}
      </div>
    ` : ""}

    ${subTab === "LEAVES" ? `
      <div class="card">
        <div class="section-header">
          <strong>درخواست‌های مرخصی و مأموریت (${toPersianDigits(leaveRequests.length)})</strong>
          ${(perm.canRequestSelfLeave || perm.canLettersMeetings || perm.canReviewLeaves) ? `<button class="btn btn-primary btn-sm" data-act="new-leave">+ ثبت درخواست مرخصی / مأموریت</button>` : ""}
        </div>
        <div class="alert alert-blue" style="margin-bottom:10px;">
          مانده مرخصی استحقاقی سال جاری شما:
          سهمیه سالانه <strong>${toPersianDigits(leaveBalance.quota)} روز</strong> •
          استفاده‌شده <strong>${toPersianDigits(leaveBalance.used)} روز</strong> •
          باقیمانده <strong>${toPersianDigits(leaveBalance.remaining)} روز</strong>
        </div>
        ${leaveRequests.length === 0 ? `<div class="muted">درخواستی ثبت نشده است.</div>` : leaveRequests.map((lv) => {
          const stCls = lv.status === "APPROVED" ? "badge-emerald" : lv.status === "REJECTED" ? "badge-crimson" : "badge-amber";
          const stTxt = lv.status === "APPROVED" ? "تأیید شده" : lv.status === "REJECTED" ? "رد شده" : "در انتظار تأیید";
          const typeTxt = { ANNUAL_LEAVE: "مرخصی استحقاقی", SICK_LEAVE: "استعلاجی", UNPAID_LEAVE: "بدون حقوق", MISSION: "مأموریت" }[lv.requestType] || lv.requestType;
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(lv.staffName)} — ${typeTxt}</strong>
                  <div class="muted">از ${toPersianDigits(lv.startDateShamsi)} تا ${toPersianDigits(lv.endDateShamsi || lv.startDateShamsi)} (${toPersianDigits(lv.durationDays)} روز) • ${escHtml(lv.reason || "")}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;">
                  <span class="badge ${stCls}">${stTxt}</span>
                  ${perm.canReviewLeaves && lv.status === "PENDING" ? `
                    <button class="btn btn-emerald btn-sm" data-review-leave="${escHtml(lv.id)}" data-decision="APPROVED">تأیید</button>
                    <button class="btn btn-crimson btn-sm" data-review-leave="${escHtml(lv.id)}" data-decision="REJECTED">رد</button>
                  ` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("")}
      </div>
    ` : ""}

    ${subTab === "MEETINGS" && perm.canLettersMeetings ? `
      <div class="card">
        <div class="section-header">
          <strong>صورتجلسات و مصوبات (${toPersianDigits(meetingMinutes.length)})</strong>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${perm.canCustomizeSeals ? `<button class="btn btn-outline btn-sm" data-open-seal-studio="MEETING_MINUTES">محل مهر و امضا</button>` : ""}
            <button class="btn btn-primary btn-sm" data-act="new-meeting">+ ثبت صورتجلسه</button>
          </div>
        </div>
        ${meetingMinutes.length === 0 ? `<div class="muted">صورتجلسه‌ای ثبت نشده است.</div>` : meetingMinutes.map((m) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(m.minuteNo)} — ${escHtml(m.title)}</strong>
                <div class="muted">${toPersianDigits(m.dateShamsi)} • مکان: ${escHtml(m.location || "-")} • ${(m.resolutions || []).length ? `${toPersianDigits(m.resolutions.length)} مصوبه` : ""}</div>
              </div>
              <div style="display:flex;gap:6px;">
                <button class="btn btn-outline btn-sm" data-open-meeting="${escHtml(m.id)}">ویرایش / مصوبات</button>
                <button class="btn btn-primary btn-sm" data-print-meeting="${escHtml(m.id)}">چاپ</button>
              </div>
            </div>
          </div>
        `).join("")}
      </div>
    ` : ""}

    ${subTab === "TASKS" ? `
      <div class="card">
        <div class="section-header">
          <strong>وظایف و ارجاعات (${toPersianDigits(officeTasks.length)})</strong>
          ${perm.canManageTasks ? `<button class="btn btn-primary btn-sm" data-act="new-task">+ تعریف وظیفه</button>` : ""}
        </div>
        ${officeTasks.length === 0 ? `<div class="muted">وظیفه‌ای تعریف نشده است.</div>` : officeTasks.map((t) => {
          const canToggle = perm.canManageTasks || t.assigneeUid === uid;
          const nextSt = t.status === "TODO" ? "IN_PROGRESS" : t.status === "IN_PROGRESS" ? "DONE" : "TODO";
          const stTxt = t.status === "DONE" ? "انجام‌شده" : t.status === "IN_PROGRESS" ? "در حال پیگیری" : "در صف";
          const stCls = t.status === "DONE" ? "badge-emerald" : t.status === "IN_PROGRESS" ? "badge-amber" : "badge-slate";
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(t.title)}</strong>
                  <div class="muted">مسئول: ${escHtml(t.assigneeName || "-")} ${t.dueDateShamsi ? `• مهلت: ${toPersianDigits(t.dueDateShamsi)}` : ""}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;">
                  <span class="badge ${stCls}">${stTxt}</span>
                  ${canToggle ? `<button class="btn btn-outline btn-sm" data-cycle-task="${escHtml(t.id)}" data-next="${nextSt}">تغییر وضعیت</button>` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("")}
      </div>
    ` : ""}

    ${subTab === "PAYROLL" && perm.canManagePayroll ? `
      <div class="card">
        <div class="section-header">
          <strong>لیست‌های حقوق و دستمزد (${toPersianDigits(payrollRuns.length)})</strong>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${perm.canCustomizeSeals ? `<button class="btn btn-outline btn-sm" data-open-seal-studio="PAYROLL_SUMMARY">محل مهر لیست حقوق</button>` : ""}
            ${perm.canCustomizeSeals ? `<button class="btn btn-outline btn-sm" data-open-seal-studio="PAYROLL_SLIP">محل مهر فیش</button>` : ""}
            <button class="btn btn-primary btn-sm" data-act="new-payroll">+ محاسبه حقوق ماه جدید</button>
          </div>
        </div>
        ${payrollRuns.length === 0 ? `<div class="muted">لیست حقوقی ثبت نشده است.</div>` : payrollRuns.map((pr) => {
          const totNet = (pr.slips || []).reduce((s, x) => s + (Number(x.netPayable) || 0), 0);
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>حقوق دوره ${toPersianDigits(pr.periodLabel)}</strong>
                  <div class="muted">${toPersianDigits((pr.slips || []).length)} پرسنل • جمع خالص: ${formatRial(totNet)} ${pr.bankDisbursed ? "• پرداخت بانکی انجام‌شده ✓" : ""}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                  <span class="badge ${pr.status === "FINALIZED" ? "badge-emerald" : "badge-amber"}">${pr.status === "FINALIZED" ? "سند خورده" : "پیش‌نویس"}</span>
                  <button class="btn btn-outline btn-sm" data-open-payroll="${escHtml(pr.id)}">فیش‌ها / ویرایش</button>
                  <button class="btn btn-outline btn-sm" data-print-payroll="${escHtml(pr.id)}">چاپ لیست</button>
                  ${perm.canAccessAccounting && pr.status === "DRAFT" ? `<button class="btn btn-emerald btn-sm" data-finalize-payroll="${escHtml(pr.id)}">تأیید و ثبت سند</button>` : ""}
                  ${perm.canAccessAccounting && pr.status === "FINALIZED" && !pr.bankDisbursed ? `<button class="btn btn-primary btn-sm" data-disburse-payroll="${escHtml(pr.id)}">پرداخت بانکی</button>` : ""}
                </div>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;padding-top:8px;border-top:1px dashed var(--border);">
                <span class="muted" style="font-size:12px;align-self:center;">خروجی قانونی بیمه و مالیات:</span>
                <button class="btn btn-outline btn-sm" data-export-dskkar="${escHtml(pr.id)}">فایل کارگاه بیمه (DSKKAR)</button>
                <button class="btn btn-outline btn-sm" data-export-dskwor="${escHtml(pr.id)}">فایل پرسنل بیمه (DSKWOR)</button>
                <button class="btn btn-outline btn-sm" data-export-wp="${escHtml(pr.id)}">فایل اطلاعات حقوق (WP)</button>
                <button class="btn btn-outline btn-sm" data-export-ws="${escHtml(pr.id)}">فایل مالیات حقوق (WS)</button>
              </div>
            </div>
          `;
        }).join("")}
      </div>

      <div class="card">
        <div class="section-header">
          <div>
            <strong>وام‌های پرسنلی و کسورات اقساط (${toPersianDigits((state.staffLoans || []).length)})</strong>
            <div class="muted">اقساط وام‌های فعال به‌صورت خودکار در محاسبه فیش حقوق ماهانه اعمال می‌شوند</div>
          </div>
          <button class="btn btn-primary btn-sm" data-act="new-loan">+ ثبت وام پرسنلی</button>
        </div>
        ${(state.staffLoans || []).length === 0 ? `<div class="muted">وام پرسنلی ثبت نشده است.</div>` : (state.staffLoans || []).map((ln) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(ln.staffName || "-")}</strong>
                <div class="muted">اصل وام: ${formatRial(ln.principalAmount)} • قسط ماهانه: ${formatRial(ln.monthlyInstallment)} • اقساط: ${toPersianDigits(ln.paidInstallments || 0)}/${toPersianDigits(ln.installmentCount || 1)}</div>
              </div>
              <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                <span class="badge ${ln.status === "SETTLED" ? "badge-emerald" : "badge-blue"}">${ln.status === "SETTLED" ? "تسویه" : `مانده: ${formatRial(ln.remainingAmount)}`}</span>
                <button class="btn btn-outline btn-sm" data-edit-loan="${escHtml(ln.id)}">ویرایش</button>
                ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-loan="${escHtml(ln.id)}">حذف</button>` : ""}
              </div>
            </div>
          </div>
        `).join("")}
      </div>
    ` : ""}
  `;
}

// ==================== ACCOUNTING VIEW ====================

export function renderAccountingView(state) {
  const { journals, cheques, purchases, suppliers, pettyCash, staff, ui, workspace, perm, uid } = state;

  if (!perm.canAccessAccounting && perm.canPettyCashSelf) {
    const myStaff = (staff || []).find((s) => s.uid === uid);
    const selfPetty = (pettyCash || []).filter(
      (tx) => tx.staffUid === uid || tx.createdByUid === uid || (myStaff && tx.staffId === myStaff.id)
    );
    const advances = selfPetty.filter((t) => t.approved && t.txType === "ADVANCE").reduce((s, t) => s + (Number(t.amount) || 0), 0);
    const expenses = selfPetty.filter((t) => t.approved && t.txType === "EXPENSE").reduce((s, t) => s + (Number(t.amount) || 0), 0);
    const settlements = selfPetty.filter((t) => t.approved && t.txType === "SETTLEMENT").reduce((s, t) => s + (Number(t.amount) || 0), 0);
    const balance = advances - expenses - settlements;
    return `
      <div class="section-header">
        <div>
          <h1 class="page-title">گردش تنخواه شخصی</h1>
          <div class="muted">مشاهده مبالغ شارژ، هزینه‌ها و تسویه تنخواه شخصی (فقط خواندنی)</div>
        </div>
      </div>

      <div class="kpi-grid">
        <div class="kpi-card"><div class="kpi-label">جمع تنخواه دریافتی</div><div class="kpi-value">${formatRial(advances)}</div></div>
        <div class="kpi-card"><div class="kpi-label">هزینه‌های ثبت‌شده</div><div class="kpi-value" style="color:var(--amber);">${formatRial(expenses)}</div></div>
        <div class="kpi-card"><div class="kpi-label">تسویه / عودت</div><div class="kpi-value" style="color:var(--blue);">${formatRial(settlements)}</div></div>
        <div class="kpi-card"><div class="kpi-label">مانده نزد شما</div><div class="kpi-value" style="color:${balance >= 0 ? "var(--primary)" : "var(--crimson)"};">${formatRial(balance)}</div></div>
      </div>

      <div class="card">
        <div class="section-header">
          <strong>تراکنش‌های تنخواه شما (${toPersianDigits(selfPetty.length)})</strong>
        </div>
        ${selfPetty.map((tx) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(tx.staffName)} — ${tx.txType === "ADVANCE" ? "پرداخت تنخواه" : tx.txType === "SETTLEMENT" ? "تسویه/بازگشت" : "هزینه از تنخواه"}</strong>
                <div class="muted">${toPersianDigits(tx.dateShamsi)} • ${formatRial(tx.amount)} • ${escHtml(tx.description || "")}</div>
              </div>
              <span class="badge ${tx.approved ? "badge-emerald" : "badge-amber"}">${tx.approved ? "تأییدشده" : "منتظر تأیید حسابدار"}</span>
            </div>
          </div>
        `).join("") || `<div class="muted">تراکنش تنخواهی برای شما ثبت نشده است.</div>`}
      </div>
    `;
  }

  const subTab = ui.accSubTab || "JOURNALS";
  const summary = computeFinancialSummary(journals);
  const tb = computeTrialBalance(journals);
  const fs = computeFinancialStatements(journals);
  const fiscalConfig = parseFiscalConfig(workspace?.fiscalConfigJson, workspace?.vatPercent);
  const taxYear = Number(ui.taxYear) || fiscalConfig.fiscalYear || 1405;
  const taxQuarter = Number(ui.taxQuarter) || 0;
  const taxSubTab = ui.taxSubTab || "MOADIAN";

  const accSearch = (ui.accSearch || "").trim().toLowerCase();
  const accCc = ui.accCcFilter || "ALL";
  const filteredJournals = journals
    .filter((j) => {
      if (accCc !== "ALL" && (j.costCenter || "GENERAL") !== accCc) return false;
      if (accSearch) {
        const hay = `${j.entryNo || ""} ${j.memo || ""} ${j.refNo || ""} ${j.contractCode || ""}`.toLowerCase();
        if (!hay.includes(accSearch)) return false;
      }
      return true;
    })
    .sort((a, b) => (b.entryNo || 0) - (a.entryNo || 0));

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">مالی، حسابداری دوبل و انطباق مالیاتی</h1>
        <div class="muted">${workspace.lockDateShamsi ? `تاریخ قفل دوره: ${toPersianDigits(workspace.lockDateShamsi)}` : "دوره مالی باز است"} • سال مالی ${toPersianDigits(fiscalConfig.fiscalYear)}</div>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button class="btn btn-primary btn-sm" data-act="new-journal">+ سند دستی تراز</button>
        <button class="btn btn-outline btn-sm" data-act="new-cheque">+ ثبت چک</button>
        <button class="btn btn-outline btn-sm" data-act="new-purchase">+ ثبت خرید / هزینه</button>
        ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" data-act="set-lock-date">قفل دوره مالی</button>` : ""}
      </div>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-label">بانک / صندوق</div><div class="kpi-value">${formatRial(summary.bankBalance)}</div></div>
      <div class="kpi-card"><div class="kpi-label">دریافتنی + اسناد چک</div><div class="kpi-value">${formatRial(summary.receivables + summary.receivablesCheques)}</div></div>
      <div class="kpi-card"><div class="kpi-label">بدهی تأمین‌کنندگان و پیمانکاران جزء</div><div class="kpi-value">${formatRial(summary.payables + summary.subcontractorPayables)}</div></div>
      <div class="kpi-card"><div class="kpi-label">خالص ارزش افزوده پرداختنی</div><div class="kpi-value">${formatRial(summary.vatPayable)}</div></div>
    </div>

    <div class="chips-row">
      <button class="chip ${subTab === "JOURNALS" ? "active" : ""}" data-acc-tab="JOURNALS">اسناد روزنامه (${toPersianDigits(journals.length)})</button>
      <button class="chip ${subTab === "STATEMENTS" ? "active" : ""}" data-acc-tab="STATEMENTS">سود و زیان و ترازنامه</button>
      <button class="chip ${subTab === "TB" ? "active" : ""}" data-acc-tab="TB">تراز آزمایشی</button>
      <button class="chip ${subTab === "SUB_LEDGERS" ? "active" : ""}" data-acc-tab="SUB_LEDGERS">کارتکس اشخاص</button>
      <button class="chip ${subTab === "TAX" ? "active" : ""}" data-acc-tab="TAX">مالیاتی، بانک و انطباق</button>
      <button class="chip ${subTab === "CHEQUES" ? "active" : ""}" data-acc-tab="CHEQUES">چک‌ها (${toPersianDigits(cheques.length)})</button>
      <button class="chip ${subTab === "PURCHASES" ? "active" : ""}" data-acc-tab="PURCHASES">خرید و تأمین‌کنندگان (${toPersianDigits(purchases.length)})</button>
      <button class="chip ${subTab === "PETTY" ? "active" : ""}" data-acc-tab="PETTY">تنخواه‌گردان (${toPersianDigits(pettyCash.length)})</button>
    </div>

    ${subTab === "JOURNALS" ? `
      <div class="card">
        <div class="section-header" style="margin-bottom:10px;">
          <strong>اسناد حسابداری (${toPersianDigits(filteredJournals.length)})</strong>
          ${journals.length ? `<button class="btn btn-outline btn-sm" data-act="export-journals-csv">خروجی CSV اسناد</button>` : ""}
        </div>
        <div class="grid-2" style="margin-bottom:12px;">
          <input class="input" id="accSearchInput" placeholder="جستجو در شرح سند، شماره سند یا عطف..." value="${escHtml(ui.accSearch || "")}" />
          <div class="chips-row" style="margin:0;">
            <button class="chip ${accCc === "ALL" ? "active" : ""}" data-acc-cc="ALL">همه مراکز</button>
            ${COST_CENTERS.map((cc) => `<button class="chip ${accCc === cc.key ? "active" : ""}" data-acc-cc="${cc.key}">${cc.labelFa}</button>`).join("")}
          </div>
        </div>
        ${filteredJournals.map((j) => {
          const sumD = (j.lines || []).reduce((s, l) => s + (Number(l.debit) || 0), 0);
          return `
            <div class="list-card" style="${j.voided ? "opacity:0.65;" : ""}">
              <div class="list-row">
                <div>
                  <strong>سند #${toPersianDigits(j.entryNo || 0)} — ${escHtml(j.memo)}</strong>
                  <div class="muted">${toPersianDigits(j.dateShamsi)} • مرکز: ${escHtml(j.costCenter)} ${j.contractCode ? `• پیمان: ${escHtml(j.contractCode)}` : ""} • جمع: ${formatRial(sumD)}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;">
                  ${j.voided ? `<span class="badge badge-crimson">ابطال‌شده</span>` : `<button class="btn btn-outline btn-sm" data-void-journal="${escHtml(j.id)}">ابطال / سند برگشتی</button>`}
                </div>
              </div>
              <div class="table-wrap" style="margin-top:6px;">
                <table>
                  <thead><tr><th>کد حساب</th><th>عنوان</th><th>تفصیلی شناور</th><th>شرح</th><th>بدهکار</th><th>بستانکار</th></tr></thead>
                  <tbody>
                    ${(j.lines || []).map((l) => `
                      <tr>
                        <td>${toPersianDigits(l.accountCode)}</td>
                        <td>${escHtml(resolveAccountName(l.accountCode))}</td>
                        <td>${l.tafziliName ? `<span class="badge badge-blue">${escHtml(l.tafziliName)}</span>` : `<span class="muted">-</span>`}</td>
                        <td>${escHtml(l.description || "")}</td>
                        <td>${l.debit ? formatPlainNumber(l.debit) : "-"}</td>
                        <td>${l.credit ? formatPlainNumber(l.credit) : "-"}</td>
                      </tr>
                    `).join("")}
                  </tbody>
                </table>
              </div>
            </div>
          `;
        }).join("") || `<div class="muted">سندی مطابق فیلتر ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "STATEMENTS" ? `
      <div style="display:flex;justify-content:flex-end;margin-bottom:8px;">
        <button class="btn btn-outline btn-sm" data-act="export-statements-csv">خروجی CSV صورت‌های مالی</button>
      </div>
      <div class="grid-2">
        <div class="card">
          <strong style="display:block;margin-bottom:8px;">صورت سود و زیان</strong>
          <div class="table-wrap">
            <table>
              <thead><tr><th>حساب</th><th>مبلغ (ریال)</th></tr></thead>
              <tbody>
                ${fs.revenues.map((r) => `<tr><td>${escHtml(r.name)}</td><td style="color:var(--emerald);">${formatRial(r.netBalance, "")}</td></tr>`).join("")}
                <tr style="background:#f0fdf4;"><td><strong>جمع درآمدها</strong></td><td><strong>${formatRial(fs.totalRevenue)}</strong></td></tr>
                ${fs.expenses.map((r) => `<tr><td>${escHtml(r.name)}</td><td style="color:var(--crimson);">(${formatRial(r.netBalance, "")})</td></tr>`).join("")}
                <tr style="background:#fef2f2;"><td><strong>جمع هزینه‌ها</strong></td><td><strong>(${formatRial(fs.totalExpense)})</strong></td></tr>
                <tr style="background:#eef4fc;"><td><strong>سود (زیان) خالص</strong></td><td><strong style="color:${fs.netProfit >= 0 ? "var(--emerald)" : "var(--crimson)"};">${formatRial(fs.netProfit)}</strong></td></tr>
              </tbody>
            </table>
          </div>
        </div>
        <div class="card">
          <strong style="display:block;margin-bottom:8px;">ترازنامه (وضعیت مالی)</strong>
          <div class="table-wrap">
            <table>
              <thead><tr><th>سرفصل</th><th>مانده (ریال)</th></tr></thead>
              <tbody>
                ${fs.assets.map((r) => `<tr><td>[دارایی] ${escHtml(r.name)}</td><td>${formatRial(r.netBalance, "")}</td></tr>`).join("")}
                <tr style="background:#eef4fc;"><td><strong>جمع دارایی‌ها</strong></td><td><strong>${formatRial(fs.totalAssets)}</strong></td></tr>
                ${fs.liabilities.map((r) => `<tr><td>[بدهی] ${escHtml(r.name)}</td><td>${formatRial(r.netBalance, "")}</td></tr>`).join("")}
                ${fs.equities.map((r) => `<tr><td>[سرمایه] ${escHtml(r.name)}</td><td>${formatRial(r.netBalance, "")}</td></tr>`).join("")}
                <tr><td>[سرمایه] سود (زیان) دوره جاری</td><td>${formatRial(fs.netProfit, "")}</td></tr>
                <tr style="background:#f8fafc;"><td><strong>جمع بدهی و حقوق مالکانه</strong></td><td><strong>${formatRial(fs.totalLiabilities + fs.totalEquity)}</strong></td></tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    ` : ""}

    ${subTab === "TB" ? `
      <div class="card">
        <div class="section-header" style="margin-bottom:8px;">
          <strong>تراز آزمایشی کل حساب‌ها</strong>
          <button class="btn btn-outline btn-sm" data-act="export-trial-csv">خروجی CSV تراز آزمایشی</button>
        </div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>کد</th><th>حساب</th><th>ماهیت</th><th>گردش بدهکار</th><th>گردش بستانکار</th><th>مانده</th></tr></thead>
            <tbody>
              ${tb.map((r) => `
                <tr>
                  <td>${toPersianDigits(r.code)}</td>
                  <td>${escHtml(r.name)}</td>
                  <td>${r.nature}</td>
                  <td>${formatRial(r.totalDebit, "")}</td>
                  <td>${formatRial(r.totalCredit, "")}</td>
                  <td><strong>${formatRial(r.netBalance)}</strong></td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
      </div>
    ` : ""}

    ${subTab === "SUB_LEDGERS" ? (() => {
      const subFilter = ui.subLedgerFilter || "FLOATING";
      const tafTypeFilter = ui.tafziliTypeFilter || "";
      const tafAcctFilter = ui.tafziliAcctFilter || "";
      const tafziliParties = state.tafziliParties || [];
      const unifiedOpts = collectUnifiedTafziliOptions({
        tafziliParties,
        clients: state.clients,
        suppliers,
        staff,
        includeInactive: false
      });
      const missingInvoiceCases = findCasesMissingInvoiceJournal(state.cases || [], journals);
      const tafLedgers = computeTafziliLedgers({
        journals,
        options: unifiedOpts,
        partyTypeFilter: tafTypeFilter,
        accountCodeFilter: tafAcctFilter,
        cases: state.cases || []
      });
      const allStatements = Object.values(state.contractSubCache || {}).flatMap((x) => x.statements || []);
      const allSubStmts = Object.values(state.contractSubCache || {}).flatMap((x) => x.subcontractStatements || []);
      const ledgers = computePartySubLedgers({
        cases: state.cases,
        courses: state.courses,
        contracts: state.contracts,
        progressStatements: allStatements,
        clients: state.clients,
        suppliers,
        purchases,
        subcontractStatements: allSubStmts,
        staff,
        pettyCash,
        payrollRuns: state.payrollRuns,
        staffLoans: state.staffLoans
      });
      const shown = subFilter === "ALL" ? ledgers : ledgers.filter((r) => r.partyType === subFilter);
      return `
        <div class="card">
          <div class="section-header" style="margin-bottom:8px;flex-wrap:wrap;gap:8px;">
            <div>
              <strong>کارتکس اشخاص و دفتر تفصیلی شناور</strong>
              <div class="muted">دفتر مستقل شرکا، کارفرمایان، تأمین‌کنندگان، پرسنل و گزارش گردش حساب هر شخص</div>
            </div>
            <div class="chips-row" style="margin:0;">
              <button class="chip ${subFilter === "FLOATING" ? "active" : ""}" data-subledger-filter="FLOATING">دفتر تفصیلی شناور (${toPersianDigits(tafLedgers.length)})</button>
              <button class="chip ${subFilter === "ALL" ? "active" : ""}" data-subledger-filter="ALL">تراز عملیاتی (${toPersianDigits(ledgers.length)})</button>
              <button class="chip ${subFilter === "CLIENT" ? "active" : ""}" data-subledger-filter="CLIENT">کارفرمایان</button>
              <button class="chip ${subFilter === "SUPPLIER" ? "active" : ""}" data-subledger-filter="SUPPLIER">تأمین‌کنندگان</button>
              <button class="chip ${subFilter === "STAFF" ? "active" : ""}" data-subledger-filter="STAFF">پرسنل</button>
            </div>
          </div>

          ${subFilter === "FLOATING" ? `
            ${missingInvoiceCases.length ? `
              <div class="card" style="background:#fffbeb;border:1px solid #f59e0b;margin-bottom:10px;">
                <strong style="color:#b45309;display:block;margin-bottom:4px;">${toPersianDigits(missingInvoiceCases.length)} پرونده فاقد سند صدور فاکتور است</strong>
                <div class="muted" style="margin-bottom:6px;">این پرونده‌ها وارد مرحله اجرا یا دریافت وجه شده‌اند، ولی سند بدهکار شدن کارفرما در دفتر روزنامه ثبت نشده است.</div>
                <div style="margin-bottom:8px;font-size:12px;">
                  ${missingInvoiceCases.slice(0, 6).map((c) => `<div>• ${escHtml(c.caseNo)} — ${escHtml(c.clientName || "بدون نام")} (${formatRial((Number(c.netAmount) || 0) + (Number(c.vatAmount) || 0))})</div>`).join("")}
                  ${missingInvoiceCases.length > 6 ? `<div class="muted">و ${toPersianDigits(missingInvoiceCases.length - 6)} پرونده دیگر...</div>` : ""}
                </div>
                <button class="btn btn-primary btn-sm" data-act="repair-missing-case-invoices">ثبت خودکار سند فاکتورهای جامانده</button>
              </div>
            ` : ""}
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <button class="btn btn-primary btn-sm" data-act="new-tafzili-party">+ تعریف شخص تفصیلی</button>
                <button class="btn btn-outline btn-sm" data-act="new-tafzili-opening" ${unifiedOpts.length ? "" : "disabled"}>ثبت مانده افتتاحیه اشخاص</button>
                <button class="btn btn-outline btn-sm" data-act="repair-missing-case-invoices">${missingInvoiceCases.length ? `ثبت فاکتورهای جامانده (${toPersianDigits(missingInvoiceCases.length)})` : "بررسی اسناد فاکتورها"}</button>
              </div>
              <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
                <select class="select" id="subLedgerAcctFilter" style="min-width:190px;">
                  <option value="" ${!tafAcctFilter ? "selected" : ""}>همه سرفصل‌های حساب</option>
                  <option value="1200" ${tafAcctFilter === "1200" ? "selected" : ""}>۱۲۰۰ — حساب‌های دریافتنی</option>
                  <option value="2100" ${tafAcctFilter === "2100" ? "selected" : ""}>۲۱۰۰ — بدهی به کارشناسان</option>
                  <option value="2200" ${tafAcctFilter === "2200" ? "selected" : ""}>۲۲۰۰ — حساب‌های پرداختنی</option>
                  <option value="2250" ${tafAcctFilter === "2250" ? "selected" : ""}>۲۲۵۰ — بدهی به پیمانکاران جزء</option>
                  <option value="3100" ${tafAcctFilter === "3100" ? "selected" : ""}>۳۱۰۰ — سرمایه</option>
                  <option value="3200" ${tafAcctFilter === "3200" ? "selected" : ""}>۳۲۰۰ — برداشت و جاری شرکا</option>
                </select>
              </div>
            </div>
            <div class="chips-row" style="margin-bottom:10px;">
              <button class="chip ${!tafTypeFilter ? "active" : ""}" data-tafzili-type="">همه گروه‌ها</button>
              ${TAFZILI_PARTY_TYPES.map((t) => `<button class="chip ${tafTypeFilter === t.key ? "active" : ""}" data-tafzili-type="${t.key}">${t.labelFa}</button>`).join("")}
            </div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>گروه</th><th>نام شخص / طرف حساب</th><th>کد / شناسه</th><th>حساب‌های درگیر</th><th>جمع بدهکار</th><th>جمع بستانکار</th><th>مانده</th><th>تشخیص</th><th>گردش</th></tr></thead>
                <tbody>
                  ${tafLedgers.map((r) => {
                    const rowMissing = missingInvoiceCases.some((c) => (c.clientId && c.clientId === r.tafziliId) || (!c.clientId && String(c.clientName || "").trim() === String(r.tafziliName || "").trim()));
                    const badgeCls = Math.abs(r.netBalance) < 1
                      ? "badge-emerald"
                      : r.netBalance > 0
                        ? "badge-blue"
                        : String(r.tafziliType).toUpperCase() === "CLIENT" && rowMissing
                          ? "badge-crimson"
                          : String(r.tafziliType).toUpperCase() === "CLIENT"
                            ? "badge-amber"
                            : "badge-slate";
                    return `
                    <tr>
                      <td><span class="badge badge-slate">${escHtml(tafziliTypeLabelFa(r.tafziliType))}</span></td>
                      <td><strong>${escHtml(r.tafziliName)}</strong></td>
                      <td dir="ltr">${toPersianDigits(r.code || r.nid || "-")}</td>
                      <td dir="ltr">${toPersianDigits((r.accountCodes || []).join(", ") || "-")}</td>
                      <td>${formatRial(r.totalDebit, "")}</td>
                      <td>${formatRial(r.totalCredit, "")}</td>
                      <td><strong>${formatRial(Math.abs(r.netBalance), "")}</strong></td>
                      <td><span class="badge ${badgeCls}">${escHtml(r.balanceStatusFa)}</span></td>
                      <td><button class="btn btn-outline btn-sm" data-open-tafzili-stmt="${escHtml(r.tafziliId)}" data-tafzili-name="${escHtml(r.tafziliName)}" data-tafzili-type="${escHtml(r.tafziliType)}">مشاهده گردش (${toPersianDigits(r.movementCount)})</button></td>
                    </tr>`;
                  }).join("") || `<tr><td colspan="9" class="muted">هنوز گردشی با تفصیلی شناور در دفتر روزنامه ثبت نشده است.</td></tr>`}
                </tbody>
              </table>
            </div>

            ${tafziliParties.length ? `
              <div style="margin-top:14px;">
                <strong style="display:block;margin-bottom:8px;">فهرست اشخاص تفصیلی تعریف‌شده (${toPersianDigits(tafziliParties.length)})</strong>
                <div class="table-wrap">
                  <table>
                    <thead><tr><th>گروه</th><th>کد</th><th>نام شخص</th><th>کد/شناسه ملی</th><th>تلفن</th><th>وضعیت</th><th>عملیات</th></tr></thead>
                    <tbody>
                      ${tafziliParties.map((p) => `
                        <tr>
                          <td>${escHtml(tafziliTypeLabelFa(p.partyType))}</td>
                          <td dir="ltr">${escHtml(p.code || "-")}</td>
                          <td><strong>${escHtml(p.name)}</strong></td>
                          <td dir="ltr">${toPersianDigits(p.nid || p.eco || "-")}</td>
                          <td dir="ltr">${toPersianDigits(p.phone || "-")}</td>
                          <td><span class="badge ${p.active !== false ? "badge-emerald" : "badge-slate"}">${p.active !== false ? "فعال" : "غیرفعال"}</span></td>
                          <td style="display:flex;gap:6px;">
                            <button class="btn btn-outline btn-sm" data-edit-tafzili="${escHtml(p.id)}">ویرایش</button>
                            ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-delete-tafzili="${escHtml(p.id)}">حذف</button>` : ""}
                          </td>
                        </tr>
                      `).join("")}
                    </tbody>
                  </table>
                </div>
              </div>
            ` : ""}
          ` : `
            <div class="table-wrap">
              <table>
                <thead><tr><th>گروه</th><th>نام شخص / شرکت</th><th>کد ملی / اقتصادی</th><th>جمع بدهکار</th><th>جمع بستانکار</th><th>مانده</th><th>وضعیت</th></tr></thead>
                <tbody>
                  ${shown.map((r) => `
                    <tr>
                      <td><span class="badge badge-slate">${r.partyType === "CLIENT" ? "کارفرما" : r.partyType === "SUPPLIER" ? "تأمین‌کننده" : "پرسنل"}</span></td>
                      <td><strong>${escHtml(r.partyName)}</strong></td>
                      <td dir="ltr">${toPersianDigits(r.nationalOrEcoCode || "-")}</td>
                      <td>${formatRial(r.totalDebit, "")}</td>
                      <td>${formatRial(r.totalCredit, "")}</td>
                      <td><strong>${formatRial(Math.abs(r.netBalance), "")}</strong></td>
                      <td><span class="badge ${Math.abs(r.netBalance) < 1 ? "badge-emerald" : r.netBalance > 0 ? "badge-blue" : "badge-amber"}">${escHtml(r.balanceLabelFa)}</span></td>
                    </tr>
                  `).join("") || `<tr><td colspan="7" class="muted">گردش حسابی یافت نشد.</td></tr>`}
                </tbody>
              </table>
            </div>
          `}
        </div>
      `;
    })() : ""}

    ${subTab === "TAX" ? (() => {
      const allStatements = Object.values(state.contractSubCache || {}).flatMap((x) => x.statements || []);
      const moadianRows = buildMoadianInvoiceRows({
        cases: state.cases,
        courses: state.courses,
        contracts: state.contracts,
        progressStatements: allStatements,
        clients: state.clients,
        services: state.services,
        fiscalConfig,
        yearFilter: taxYear,
        quarterFilter: taxQuarter > 0 ? taxQuarter : null
      });
      const q169 = buildQuarterly169Summary({
        year: taxYear,
        quarter: taxQuarter > 0 ? taxQuarter : 1,
        cases: state.cases,
        courses: state.courses,
        contracts: state.contracts,
        progressStatements: allStatements,
        purchases,
        clients: state.clients,
        suppliers
      });
      const issues = validateTaxCompliance({
        clients: state.clients,
        suppliers,
        cases: state.cases,
        purchases,
        staff,
        payrollRuns: state.payrollRuns,
        journals,
        moadianRows
      });
      const banks = state.bankAccounts || [];
      const assets = state.fixedAssets || [];
      const tb8 = computeMultiColumnTrialBalance(journals, ui.tbFrom || "", ui.tbTo || "");
      const dossier = computeAnnualTaxDossier(taxYear, journals, fiscalConfig);
      const yearsList = [taxYear - 1, taxYear, taxYear + 1];

      return `
        <div class="card" style="background:linear-gradient(135deg,#eef4fc,#ffffff);border-color:#93c5fd;">
          <div class="section-header" style="margin-bottom:0;">
            <div>
              <strong>مرکز جامع مالیات (مؤدیان، ۱۶۹، عملکرد)، بانک‌ها و دارایی ثابت — سال ${toPersianDigits(fiscalConfig.fiscalYear)}</strong>
              <div class="muted">حداقل دستمزد روزانه: ${formatRial(fiscalConfig.ssoMinDailyWageRial)} • ارزش افزوده: ${toPersianDigits(fiscalConfig.vatPercent)}٪ • مالیات تکلیفی ۱۰۴: ${toPersianDigits(Math.round((fiscalConfig.withholdingTax104Rate || 0.03) * 100))}٪</div>
            </div>
            <button class="btn btn-primary btn-sm" data-act="open-fiscal-config">تنظیمات سال مالی و پله‌های مالیاتی</button>
          </div>
        </div>

        ${issues.length ? `
          <div class="card" style="border-color:var(--amber);background:#fffbeb;">
            <strong style="display:block;margin-bottom:6px;">هشدارهای کنترل حسابداری و انطباق مالیاتی (${toPersianDigits(issues.length)})</strong>
            ${issues.slice(0, 6).map((iss) => `
              <div style="font-size:13px;margin-bottom:4px;">
                <span class="badge ${iss.severity === "ERROR" ? "badge-crimson" : "badge-amber"}">${escHtml(iss.module)}</span>
                <strong>${escHtml(iss.title)}</strong> — <span class="muted">${escHtml(iss.detail)}</span>
              </div>
            `).join("")}
          </div>
        ` : `<div class="alert alert-emerald">هیچ مغایرت مالیاتی یا تراز حسابی در داده‌های فعلی شناسایی نشد ✓</div>`}

        <div class="card">
          <div class="list-row" style="flex-wrap:wrap;gap:8px;margin-bottom:10px;">
            <div class="chips-row" style="margin:0;">
              <button class="chip ${taxSubTab === "MOADIAN" ? "active" : ""}" data-tax-tab="MOADIAN">سامانه مؤدیان</button>
              <button class="chip ${taxSubTab === "Q169" ? "active" : ""}" data-tax-tab="Q169">فصلی ۱۶۹ و ارزش افزوده</button>
              <button class="chip ${taxSubTab === "BANKS" ? "active" : ""}" data-tax-tab="BANKS">بانک‌ها و مغایرت (${toPersianDigits(banks.length)})</button>
              <button class="chip ${taxSubTab === "ASSETS" ? "active" : ""}" data-tax-tab="ASSETS">دارایی ثابت و استهلاک (${toPersianDigits(assets.length)})</button>
              <button class="chip ${taxSubTab === "TB_DOSSIER" ? "active" : ""}" data-tax-tab="TB_DOSSIER">تراز ۸ ستونی و عملکرد</button>
            </div>
            <div style="display:flex;gap:6px;align-items:center;">
              <select class="select" data-tax-year style="min-width:90px;">
                ${yearsList.map((y) => `<option value="${y}" ${y === taxYear ? "selected" : ""}>سال ${toPersianDigits(y)}</option>`).join("")}
              </select>
              <select class="select" data-tax-quarter style="min-width:110px;">
                <option value="0" ${taxQuarter === 0 ? "selected" : ""}>کل سال</option>
                <option value="1" ${taxQuarter === 1 ? "selected" : ""}>بهار (فصل ۱)</option>
                <option value="2" ${taxQuarter === 2 ? "selected" : ""}>تابستان (فصل ۲)</option>
                <option value="3" ${taxQuarter === 3 ? "selected" : ""}>پاییز (فصل ۳)</option>
                <option value="4" ${taxQuarter === 4 ? "selected" : ""}>زمستان (فصل ۴)</option>
              </select>
            </div>
          </div>

          ${taxSubTab === "MOADIAN" ? `
            <div class="section-header" style="margin-bottom:8px;">
              <strong>فایل استاندارد واسط سامانه مؤدیان (${toPersianDigits(moadianRows.length)} ردیف)</strong>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button class="btn btn-outline btn-sm" data-act="export-moadian-csv">خروجی CSV واسط مؤدیان</button>
                <button class="btn btn-primary btn-sm" data-act="export-moadian-xls">خروجی اکسل واسط مؤدیان (XLS)</button>
              </div>
            </div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>فاکتور</th><th>تاریخ</th><th>نوع/الگو</th><th>خریدار</th><th>کد/شناسه ملی</th><th>شناسه خدمت</th><th>خالص</th><th>ارزش افزوده</th><th>وضعیت</th></tr></thead>
                <tbody>
                  ${moadianRows.map((r) => `
                    <tr>
                      <td><strong>${escHtml(r.invoiceNo)}</strong></td>
                      <td>${toPersianDigits(r.dateShamsi)}</td>
                      <td>نوع ${toPersianDigits(r.invoiceType)} / الگو ${toPersianDigits(r.invoicePattern)}</td>
                      <td>${escHtml(r.buyerName)}</td>
                      <td dir="ltr">${toPersianDigits(r.buyerNationalId || "-")}</td>
                      <td dir="ltr">${toPersianDigits(r.itemCode || "-")}</td>
                      <td>${formatRial(r.netAmount, "")}</td>
                      <td>${formatRial(r.vatAmount, "")}</td>
                      <td>${r.warnings.length ? `<span class="badge badge-amber" title="${escHtml(r.warnings.join(" • "))}">${toPersianDigits(r.warnings.length)} هشدار</span>` : `<span class="badge badge-emerald">آماده ارسال ✓</span>`}</td>
                    </tr>
                  `).join("") || `<tr><td colspan="9" class="muted">صورتحسابی در این بازه یافت نشد.</td></tr>`}
                </tbody>
              </table>
            </div>
          ` : ""}

          ${taxSubTab === "Q169" ? `
            <div class="section-header" style="margin-bottom:8px;">
              <strong>گزارش معاملات فصلی ماده ۱۶۹ و اظهارنامه ارزش افزوده (فصل ${toPersianDigits(taxQuarter > 0 ? taxQuarter : 1)} سال ${toPersianDigits(taxYear)})</strong>
              <button class="btn btn-primary btn-sm" data-act="export-q169-csv">خروجی CSV فصلی ۱۶۹</button>
            </div>
            <div class="kpi-grid" style="margin-bottom:10px;">
              <div class="kpi-card"><div class="kpi-label">فروش و پیمانکاری فصل</div><div class="kpi-value">${formatRial(q169.totalSalesNet)}</div></div>
              <div class="kpi-card"><div class="kpi-label">مالیات ارزش افزوده فروش (۲۳۰۰)</div><div class="kpi-value">${formatRial(q169.totalSalesVat)}</div></div>
              <div class="kpi-card"><div class="kpi-label">اعتبار ارزش افزوده خرید (۱۴۰۰)</div><div class="kpi-value">${formatRial(q169.totalInputVatCredit)}</div></div>
              <div class="kpi-card"><div class="kpi-label">خالص ارزش افزوده پرداختنی</div><div class="kpi-value" style="color:${q169.netVatPayable >= 0 ? "var(--crimson)" : "var(--emerald)"};">${formatRial(q169.netVatPayable)}</div></div>
            </div>
            <div class="alert alert-blue">جمع مالیات مکسوره نزد کارفرمایان (دارایی ۱۴۵۰): <strong>${formatRial(q169.totalWithholdingAsset1450)}</strong> • جمع تکلیفی ۱۰۴ پرداختنی به دارایی (۲۳۲۰): <strong>${formatRial(q169.totalWithholdingPayable2320)}</strong></div>
          ` : ""}

          ${taxSubTab === "BANKS" ? `
            <div class="section-header" style="margin-bottom:8px;">
              <strong>حساب‌های بانکی تفصیلی (۱۱۰۱..۱۱۰۹) و مغایرت‌گیری صورت‌حساب CSV</strong>
              <button class="btn btn-primary btn-sm" data-act="new-bank">+ تعریف حساب بانکی</button>
            </div>
            ${banks.map((b) => {
              const ledgerBal = journals.filter((j) => !j.voided).reduce((s, j) => s + (j.lines || []).filter((l) => l.accountCode === b.accountCode).reduce((ls, l) => ls + (Number(l.debit) || 0) - (Number(l.credit) || 0), 0), 0) + (Number(b.openingBalance) || 0);
              return `
                <div class="list-card">
                  <div class="list-row">
                    <div>
                      <strong>${toPersianDigits(b.accountCode)} — ${escHtml(b.bankName)}</strong>
                      <div class="muted">${b.accountNumber ? `حساب: ${toPersianDigits(b.accountNumber)}` : ""} ${b.sheba ? `• شبا: ${escHtml(b.sheba)}` : ""} • مانده دفتری: <strong>${formatRial(ledgerBal)}</strong></div>
                    </div>
                    <div style="display:flex;gap:6px;">
                      <button class="btn btn-outline btn-sm" data-edit-bank="${escHtml(b.id)}">ویرایش</button>
                      ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-bank="${escHtml(b.id)}">حذف</button>` : ""}
                    </div>
                  </div>
                </div>
              `;
            }).join("") || `<div class="muted" style="margin-bottom:10px;">حساب بانکی تفصیلی تعریف نشده است (اسناد به کد پیش‌فرض ۱۱۰۰ ثبت می‌شوند).</div>`}

            <div class="card" style="background:var(--surface-alt);margin-top:10px;">
              <div class="section-header" style="margin-bottom:8px;">
                <strong>مغایرت‌گیری خودکار صورت‌حساب بانکی (CSV / اکسل بانکی)</strong>
                <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                  <select class="select" id="taxReconcileBank" style="min-width:160px;">
                    <option value="110" ${ui.reconcileBankCode === "110" ? "selected" : ""}>همه حساب‌های بانک و صندوق</option>
                    ${banks.map((b) => `<option value="${escHtml(b.accountCode)}" ${ui.reconcileBankCode === b.accountCode ? "selected" : ""}>${toPersianDigits(b.accountCode)} — ${escHtml(b.bankName)}</option>`).join("")}
                  </select>
                  <label class="btn btn-primary btn-sm" style="cursor:pointer;">آپلود فایل CSV بانک<input type="file" accept=".csv,.txt" id="taxBankCsvInp" style="display:none;" /></label>
                </div>
              </div>
              ${(ui.reconcileMatches || []).length ? `
                <div class="table-wrap">
                  <table>
                    <thead><tr><th>تاریخ</th><th>شرح بانکی</th><th>برداشت (بدهکار بانک)</th><th>واریز (بستانکار)</th><th>تطبیق با سند</th></tr></thead>
                    <tbody>
                      ${ui.reconcileMatches.map((m) => `
                        <tr>
                          <td>${toPersianDigits(m.bankRow.dateShamsi)}</td>
                          <td>${escHtml(m.bankRow.description)}</td>
                          <td>${m.bankRow.debit ? formatRial(m.bankRow.debit, "") : "-"}</td>
                          <td>${m.bankRow.credit ? formatRial(m.bankRow.credit, "") : "-"}</td>
                          <td>${m.status === "MATCHED" ? `<span class="badge badge-emerald">سند #${toPersianDigits(m.matchedEntryNo)} ✓</span>` : `<span class="badge badge-crimson">مغایرت / ثبت‌نشده</span>`}</td>
                        </tr>
                      `).join("")}
                    </tbody>
                  </table>
                </div>
              ` : `<div class="muted">فایل CSV خروجی اینترنت‌بانک را انتخاب کنید تا با اسناد روزنامه تطبیق داده شود.</div>`}
            </div>
          ` : ""}

          ${taxSubTab === "ASSETS" ? `
            <div class="section-header" style="margin-bottom:8px;">
              <strong>دارایی‌های ثابت و استهلاک سالانه ماده ۱۴۹ (${toPersianDigits(assets.length)})</strong>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button class="btn btn-outline btn-sm" data-act="post-depreciation">ثبت سند استهلاک سال ${toPersianDigits(taxYear)}</button>
                <button class="btn btn-primary btn-sm" data-act="new-asset">+ ثبت دارایی ثابت</button>
              </div>
            </div>
            ${assets.map((a) => {
              const yrDep = computeAssetAnnualDepreciation(a, taxYear);
              const nbv = Math.max(0, (Number(a.purchaseCost) || 0) - (Number(a.accumulatedDepreciation) || 0));
              return `
                <div class="list-card">
                  <div class="list-row">
                    <div>
                      <strong>${escHtml(a.name)} (${escHtml(a.assetTag || "-")})</strong>
                      <div class="muted">خرید: ${toPersianDigits(a.purchaseDateShamsi || "-")} • بهای تمام‌شده: ${formatRial(a.purchaseCost)} • انباشته: ${formatRial(a.accumulatedDepreciation || 0)} • ارزش دفتری: <strong>${formatRial(nbv)}</strong> • استهلاک سال ${toPersianDigits(taxYear)}: ${formatRial(yrDep)}</div>
                    </div>
                    <div style="display:flex;gap:6px;">
                      <button class="btn btn-outline btn-sm" data-edit-asset="${escHtml(a.id)}">ویرایش</button>
                      ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-asset="${escHtml(a.id)}">حذف</button>` : ""}
                    </div>
                  </div>
                </div>
              `;
            }).join("") || `<div class="muted">دارایی ثابتی ثبت نشده است.</div>`}
          ` : ""}

          ${taxSubTab === "TB_DOSSIER" ? `
            <div class="section-header" style="margin-bottom:8px;">
              <strong>تراز آزمایشی ۸ ستونی و پرونده اظهارنامه عملکرد سال ${toPersianDigits(taxYear)}</strong>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button class="btn btn-outline btn-sm" data-act="export-8col-tb-csv">خروجی CSV تراز ۸ ستونی</button>
                <button class="btn btn-primary btn-sm" data-act="export-annual-tax-csv">خروجی CSV اظهارنامه عملکرد</button>
              </div>
            </div>
            <div class="grid-2" style="margin-bottom:10px;">
              <div class="field"><label>از تاریخ (شمسی — اختیاری)</label><input class="input input-ltr" id="taxTbFrom" value="${escHtml(ui.tbFrom || "")}" placeholder="1405/01/01" /></div>
              <div class="field"><label>تا تاریخ (شمسی — اختیاری)</label><input class="input input-ltr" id="taxTbTo" value="${escHtml(ui.tbTo || "")}" placeholder="1405/12/29" /></div>
            </div>
            <div class="kpi-grid" style="margin-bottom:12px;">
              <div class="kpi-card"><div class="kpi-label">سود مشمول مالیات</div><div class="kpi-value">${formatRial(dossier.taxableProfit)}</div></div>
              <div class="kpi-card"><div class="kpi-label">مالیات عملکرد ۲۵٪</div><div class="kpi-value">${formatRial(dossier.statutoryTax25)}</div></div>
              <div class="kpi-card"><div class="kpi-label">کسر مکسوره ۱۴۵۰</div><div class="kpi-value">${formatRial(dossier.prepaidWithholdingTax1450)}</div></div>
              <div class="kpi-card"><div class="kpi-label">مانده عملکرد پرداختنی</div><div class="kpi-value" style="color:var(--crimson);">${formatRial(dossier.netCorporateTaxPayable)}</div></div>
            </div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>کد</th><th>نام حساب</th><th>ابتدای دوره بد/بس</th><th>گردش طی دوره بد/بس</th><th>جمع بد/بس</th><th>مانده پایان بد</th><th>مانده پایان بس</th></tr></thead>
                <tbody>
                  ${tb8.map((r) => `
                    <tr>
                      <td>${toPersianDigits(r.code)}</td>
                      <td>${escHtml(r.name)}</td>
                      <td>${formatRial(r.openingDebit, "")} / ${formatRial(r.openingCredit, "")}</td>
                      <td>${formatRial(r.turnoverDebit, "")} / ${formatRial(r.turnoverCredit, "")}</td>
                      <td>${formatRial(r.totalDebit, "")} / ${formatRial(r.totalCredit, "")}</td>
                      <td>${r.endingDebit ? formatRial(r.endingDebit, "") : "-"}</td>
                      <td>${r.endingCredit ? formatRial(r.endingCredit, "") : "-"}</td>
                    </tr>
                  `).join("") || `<tr><td colspan="7" class="muted">سندی ثبت نشده است.</td></tr>`}
                </tbody>
              </table>
            </div>
          ` : ""}
        </div>
      `;
    })() : ""}

    ${subTab === "CHEQUES" ? `
      <div class="card">
        ${cheques.map((c) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${c.direction === "IN" ? "دریافتی" : "پرداختی"} #${escHtml(c.chequeNo)} — ${escHtml(c.partyName)}</strong>
                <div class="muted">سررسید: ${toPersianDigits(c.dueDateShamsi)} • مبلغ: <strong>${formatRial(c.amount)}</strong></div>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <span class="badge ${c.status === "CASHED" ? "badge-emerald" : c.status === "BOUNCED" ? "badge-crimson" : "badge-amber"}">${escHtml(c.status)}</span>
                ${c.status === "PENDING" ? `
                  <button class="btn btn-emerald btn-sm" data-cheque-status="${escHtml(c.id)}" data-status="CASHED">وصول / پاس</button>
                  <button class="btn btn-crimson btn-sm" data-cheque-status="${escHtml(c.id)}" data-status="BOUNCED">برگشت</button>
                ` : ""}
              </div>
            </div>
          </div>
        `).join("") || `<div class="muted">چکی ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "PURCHASES" ? `
      <div class="card">
        <div class="section-header">
          <strong>تأمین‌کنندگان و پیمانکاران جزء (${toPersianDigits(suppliers.length)})</strong>
          <button class="btn btn-outline btn-sm" data-act="new-supplier">+ تأمین‌کننده جدید</button>
        </div>
        ${suppliers.map((sp) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(sp.name)}</strong>
                <span class="badge badge-slate">${sp.personType === "NATURAL" ? "حقیقی" : "حقوقی"}</span>
                ${sp.subcontractor ? `<span class="badge badge-amber">پیمانکار جزء</span>` : ""}
                <div class="muted">شناسه/کد ملی: ${toPersianDigits(sp.nid || "-")} • کد اقتصادی: ${toPersianDigits(sp.eco || "-")} • تلفن: ${toPersianDigits(sp.phone || "-")}</div>
              </div>
              <button class="btn btn-outline btn-sm" data-edit-supplier="${escHtml(sp.id)}">ویرایش مشخصات مالیاتی</button>
            </div>
          </div>
        `).join("") || `<div class="muted">تأمین‌کننده‌ای ثبت نشده است.</div>`}
      </div>

      <div class="card">
        <div class="section-header">
          <strong>فاکتورهای خرید و هزینه (${toPersianDigits(purchases.length)})</strong>
          <button class="btn btn-primary btn-sm" data-act="new-purchase">+ ثبت خرید / هزینه</button>
        </div>
        ${purchases.map((p) => {
          const wh = Number(p.withholdingTaxAmount) || 0;
          const tot = Math.max(0, (Number(p.amount) || 0) + (Number(p.vatAmount) || 0) - wh);
          const due = Math.max(0, tot - (Number(p.paidAmount) || 0));
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(p.supplierName || "-")} (${escHtml(p.invoiceNo || "بدون شماره")})</strong>
                  ${p.officialInvoice ? `<span class="badge badge-emerald">رسمی</span>` : `<span class="badge badge-slate">غیررسمی</span>`}
                  ${p.vatCreditEligible ? `<span class="badge badge-teal">اعتبار VAT</span>` : ""}
                  ${wh > 0 ? `<span class="badge badge-amber">تکلیفی ۱۰۴: ${formatRial(wh)}</span>` : ""}
                  <div class="muted">${toPersianDigits(p.dateShamsi)} • خالص پرداختنی: ${formatRial(tot)} • مانده: ${formatRial(due)} ${p.contractCode ? `• پیمان: ${escHtml(p.contractCode)}` : ""}</div>
                </div>
                ${due > 0 ? `<button class="btn btn-emerald btn-sm" data-pay-purchase="${escHtml(p.id)}" data-due="${due}">تسویه کامل</button>` : `<span class="badge badge-emerald">تسویه ✓</span>`}
              </div>
            </div>
          `;
        }).join("") || `<div class="muted">فاکتور خریدی ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "PETTY" ? `
      <div class="card">
        <div class="section-header">
          <strong>تراکنش‌های تنخواه کارشناسان</strong>
          <button class="btn btn-primary btn-sm" data-act="new-petty">+ ثبت تنخواه</button>
        </div>
        ${pettyCash.map((tx) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(tx.staffName)} — ${tx.txType === "ADVANCE" ? "پرداخت تنخواه" : tx.txType === "SETTLEMENT" ? "تسویه/بازگشت" : "هزینه از تنخواه"}</strong>
                <div class="muted">${toPersianDigits(tx.dateShamsi)} • ${formatRial(tx.amount)} • ${escHtml(tx.description || "")}</div>
              </div>
              <div style="display:flex;gap:6px;align-items:center;">
                <span class="badge ${tx.approved ? "badge-emerald" : "badge-amber"}">${tx.approved ? "تأییدشده" : "منتظر تأیید"}</span>
                ${perm.canAccessAccounting && !tx.approved ? `<button class="btn btn-emerald btn-sm" data-approve-petty="${escHtml(tx.id)}">تأیید و ثبت سند</button>` : ""}
              </div>
            </div>
          </div>
        `).join("") || `<div class="muted">تراکنش تنخواهی یافت نشد.</div>`}
      </div>
    ` : ""}
  `;
}

// ==================== MANAGEMENT VIEW (CLIENTS, EQUIPMENT, NC, TEMPLATES, SETTINGS & TEAM) ====================

export function renderManageView(state) {
  const { clients, equipment, nonConformities, services, staff, invites, workspace, perm, ui, uid, inspectionLicenses = [] } = state;
  const sortedWsLicenses = [...(inspectionLicenses || [])].sort(
    (a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0) || String(a.id || "").localeCompare(String(b.id || ""))
  );

  const tabs = [];
  if (perm.canManageClients) tabs.push(["CLIENTS", "کارفرمایان"]);
  if (perm.canManageLabEquipment || perm.canManageOfficeEquipment || perm.canEditCaseField) tabs.push(["EQUIPMENT", "تجهیزات و اموال"]);
  if (perm.canEditCaseField || perm.canContractOps) tabs.push(["NC", "عدم انطباق‌ها (NC)"]);
  if (perm.canManageServicesAndSettings) tabs.push(["TEMPLATES", "فرم‌ساز و چک‌لیست‌ها"]);
  if (perm.canManageServicesAndSettings || perm.canCustomizeSeals) tabs.push(["SETTINGS", "تنظیمات، مهر و قالب‌ها"]);
  if (perm.isAdmin) tabs.push(["WEBSITE", "وب‌سایت عمومی و سئو"]);
  if (perm.canManageTeam || perm.isAdmin || perm.canManagePayroll || (staff || []).some((s) => s.uid === uid)) {
    tabs.push(["TEAM", "پرسنل و سطح دسترسی"]);
  }

  const subTab = tabs.some(([k]) => k === ui.manageSubTab) ? ui.manageSubTab : (tabs[0]?.[0] || "EQUIPMENT");
  const pubSite = normalizePublicSitePayload(state.publicSite || defaultPublicSiteData(workspace), workspace);
  const pubBytesKb = Math.round(estimatePublicSiteBytes(pubSite) / 1024);
  const pubVis = pubSite.visibility || DEFAULT_SITE_VISIBILITY;
  const pubWaTarget = normalizeWhatsappNumber(pubSite.publicWhatsapp || pubSite.publicPhone || pubSite.publicMobile || "");
  const siteImgSrc = (b64, fallbackPath) => {
    const s = String(b64 || "").trim();
    if (!s) return fallbackPath;
    if (s.startsWith("data:") || s.startsWith("./") || s.startsWith("https://")) return s;
    return `data:image/jpeg;base64,${s}`;
  };
  const allServices = mergeWithInspectionDefaults(services);
  const storedCodes = new Set((services || []).map((s) => s.code));
  const hasMissingDefaults = allServices.some((s) => !storedCodes.has(s.code));

  return `
    <div class="section-header">
      <div>
        <h1 class="page-title">مدیریت اطلاعات پایه، فرم‌ساز، مهر و تنظیمات</h1>
        <div class="muted">کارفرمایان، تجهیزات، کارتابل NC، قالب‌های چک‌لیست، استودیو مهر و امضا و مدیریت تیم</div>
      </div>
    </div>

    <div class="chips-row">
      ${tabs.map(([k, lbl]) => `<button class="chip ${subTab === k ? "active" : ""}" data-manage-tab="${k}">${lbl}</button>`).join("")}
    </div>

    ${subTab === "CLIENTS" && perm.canManageClients ? `
      <div class="card">
        <div class="section-header">
          <strong>فهرست کارفرمایان (${toPersianDigits(clients.length)})</strong>
          <button class="btn btn-primary btn-sm" data-act="new-client">+ کارفرمای جدید</button>
        </div>
        ${clients.map((cl) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(cl.name)}</strong>
                <div class="muted">تلفن: ${toPersianDigits(cl.phone || "-")} • شناسه ملی: ${toPersianDigits(cl.nid || "-")} • ${escHtml(cl.addr || "")}</div>
              </div>
              <div style="display:flex;gap:6px;">
                <button class="btn btn-outline btn-sm" data-edit-client="${escHtml(cl.id)}">ویرایش</button>
                ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-delete-client="${escHtml(cl.id)}">حذف</button>` : ""}
              </div>
            </div>
          </div>
        `).join("") || `<div class="muted">کارفرمایی ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "EQUIPMENT" ? `
      <div class="card">
        <div class="section-header">
          <strong>تجهیزات آزمایشگاهی، کارفرما و اموال اداری (${toPersianDigits(equipment.length)})</strong>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${equipment.length ? `<button class="btn btn-outline btn-sm" data-act="print-all-eq-qr">چاپ برچسب QR تجهیزات</button>` : ""}
            ${(perm.canManageLabEquipment || perm.canManageOfficeEquipment) ? `<button class="btn btn-primary btn-sm" data-act="new-equipment">+ ثبت تجهیز / مال اداری</button>` : ""}
          </div>
        </div>
        ${equipment.map((eq) => {
          const canEditEq = perm.canManageLabEquipment || (perm.canManageOfficeEquipment && eq.equipmentKind === "OFFICE_ASSET");
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(eq.name)} (${escHtml(eq.qrCode)})</strong>
                  <div class="muted">${eq.equipmentKind === "OFFICE_ASSET" ? `اموال اداری • پلاک: ${escHtml(eq.assetTag || "-")} • تحویل‌گیرنده: ${escHtml(eq.custodianName || "-")}` : eq.equipmentKind === "LAB_INSTRUMENT" ? `تجهیز کالیبراسیون • انقضا: ${toPersianDigits(eq.calibrationExpiryShamsi || "-")}` : `تجهیز کارفرما: ${escHtml(eq.clientName || "-")}`}${eq.lastInspectionDate ? ` • آخرین بازرسی: ${toPersianDigits(eq.lastInspectionDate)} (${escHtml(eq.lastInspectionResult || "-")})` : ""}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                  <span class="badge badge-slate">${escHtml(eq.equipmentKind)}</span>
                  <button class="btn btn-outline btn-sm" data-print-eq-qr="${escHtml(eq.id)}">QR</button>
                  ${canEditEq ? `<button class="btn btn-outline btn-sm" data-edit-equipment="${escHtml(eq.id)}">ویرایش</button>` : ""}
                  ${perm.isAdmin ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-delete-equipment="${escHtml(eq.id)}">حذف</button>` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("") || `<div class="muted">تجهیزی ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "NC" && (perm.canEditCaseField || perm.canContractOps) ? `
      <div class="card">
        <div class="section-header">
          <strong>کارتابل عدم انطباق‌ها (${toPersianDigits(nonConformities.length)})</strong>
          <button class="btn btn-primary btn-sm" data-act="new-nc">+ ثبت عدم انطباق</button>
        </div>
        ${nonConformities.map((nc) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(nc.caseNo)} — ${escHtml(nc.source)}</strong>
                <div class="muted">${escHtml(nc.description)} • مهلت: ${toPersianDigits(nc.dueDateShamsi)}</div>
              </div>
              <div style="display:flex;gap:6px;align-items:center;">
                <span class="badge ${nc.status === "CLOSED" ? "badge-emerald" : nc.status === "FIXED" ? "badge-blue" : "badge-crimson"}">${escHtml(nc.status)}</span>
                ${nc.status !== "CLOSED" ? `<button class="btn btn-outline btn-sm" data-advance-nc="${escHtml(nc.id)}">${nc.status === "OPEN" ? "ثبت رفع نقص" : "بستن NC"}</button>` : ""}
              </div>
            </div>
          </div>
        `).join("") || `<div class="muted">عدم انطباقی ثبت نشده است.</div>`}
      </div>
    ` : ""}

    ${subTab === "TEMPLATES" && perm.canManageServicesAndSettings ? `
      <div class="card">
        <div class="section-header">
          <div>
            <strong>فرم‌ساز و مدیریت قالب خدمات و چک‌لیست‌ها (${toPersianDigits(allServices.length)})</strong>
            <div class="muted">تمام ۹ قالب استاندارد HSE + قالب‌های سفارشی شرکت (تعرفه‌ها، تست‌های فنی، مشخصات و چک‌لیست‌ها)</div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${hasMissingDefaults ? `<button class="btn btn-outline btn-sm" data-act="seed-default-services">+ همگام‌سازی قالب‌های پیش‌فرض در ابر</button>` : ""}
            <button class="btn btn-primary btn-sm" data-act="new-service-template">+ قالب خدمت جدید</button>
          </div>
        </div>
        ${allServices.map((svc) => `
          <div class="list-card">
            <div class="list-row">
              <div>
                <strong>${escHtml(svc.name)} (<span style="direction:ltr;">${escHtml(svc.code)}</span>)</strong>
                ${svc.customDefined ? `<span class="badge badge-amber">سفارشی شرکت</span>` : `<span class="badge badge-teal">قالب استاندارد</span>`}
                <div class="muted">دسته: ${escHtml(svc.category || "INSPECTION")} • تعرفه: ${toPersianDigits((svc.subItems || []).length)} • تست: ${toPersianDigits((svc.tests || []).length)} • چک‌لیست: ${toPersianDigits((svc.sections || []).length)} بخش</div>
              </div>
              <div style="display:flex;gap:6px;">
                <button class="btn btn-outline btn-sm" data-edit-service="${escHtml(svc.code)}" data-edit-service-id="${escHtml(svc.id || "")}">ویرایش فرم و چک‌لیست</button>
                ${svc.id ? `<button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-delete-service="${escHtml(svc.id)}">حذف</button>` : ""}
              </div>
            </div>
          </div>
        `).join("") || `<div class="muted">قالبی یافت نشد.</div>`}
      </div>
    ` : ""}

    ${subTab === "SETTINGS" && (perm.canManageServicesAndSettings || perm.canCustomizeSeals) ? `
      <div class="card" style="background:linear-gradient(135deg,#eef4fc,#ffffff);border-color:#bfdbfe;">
        <div class="section-header">
          <div>
            <strong>استودیوی تنظیم محل مهر، امضا و قالب گواهینامه (۹ قالب PDF)</strong>
            <div class="muted">تغییر جایگاه، مقیاس و عنوان کادرهای مهر و امضا برای فاکتور، قرارداد، گزارش بازرسی، صورت‌وضعیت، نامه‌ها، فیش و لیست حقوق و صورتجلسات</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            ${perm.canCustomizeSeals ? `<button class="btn btn-primary" data-open-seal-studio="INVOICE">طراح محل مهر و امضای همه مستندات</button>` : ""}
            ${perm.canManageServicesAndSettings ? `<button class="btn btn-outline" data-act="open-cert-designer">طراح قالب گواهینامه</button>` : ""}
            <button class="btn btn-outline" data-act="verify-cert">استعلام اصالت گواهینامه</button>
            ${(perm.canManageServicesAndSettings || perm.canManageCourses || perm.canEditCaseFinance) ? `<button class="btn btn-outline" data-act="sync-public-certs">همگام‌سازی گواهینامه‌ها در استعلام آنلاین</button>` : ""}
            ${perm.canManageServicesAndSettings ? `<button class="btn btn-outline" data-act="export-json-backup">خروجی پشتیبان JSON</button>` : ""}
            ${(perm.canManageServicesAndSettings || perm.canAccessAccounting || perm.canManagePayroll) ? `<button class="btn btn-outline" data-act="open-fiscal-config">تنظیمات سال مالی، مالیات و بیمه</button>` : ""}
          </div>
        </div>
      </div>

      ${perm.isAdmin ? `
        <div class="card" style="${state.workspaces.length > 1 ? "border-color:var(--amber);background:#fffbeb;" : ""}">
          <div class="section-header" style="margin-bottom:6px;">
            <div>
              <strong>فضای کاری یکتا (همگام با اپ اندروید)</strong>
              <div class="muted">نام فضای فعال: <strong>${escHtml(workspace.name || "-")}</strong> • شناسه: <span dir="ltr" style="font-family:monospace;">${escHtml(workspace.id)}</span></div>
            </div>
            <span class="badge ${state.workspaces.length > 1 ? "badge-amber" : "badge-emerald"}">
              ${state.workspaces.length > 1 ? `${toPersianDigits(state.workspaces.length)} فضای کاری شناسایی شد` : "تک‌فضایی و یکتا ✓"}
            </span>
          </div>
          ${state.workspaces.length > 1 ? `
            <div class="alert alert-amber" style="margin:8px 0;">
              بیش از یک فضای کاری در حساب شما وجود دارد. برای جلوگیری از اشغال فضای سرور و سردرگمی بین وب و اندروید، فضای اصلی فعلی را بررسی کرده و فضای اضافی/قدیمی را به‌صورت دائمی حذف کنید.
            </div>
            ${state.workspaces.map((w) => {
              const isCurr = w.id === workspace.id;
              const isOwner = w.ownerUid === state.uid;
              return `
                <div class="list-card" style="background:#fff;">
                  <div class="list-row">
                    <div>
                      <strong>${escHtml(w.name || "بدون نام")}</strong>
                      ${isCurr ? `<span class="badge badge-emerald" style="margin-right:6px;">فضای کاری اصلی و فعال ✓</span>` : `<span class="badge badge-amber" style="margin-right:6px;">فضای اضافی</span>`}
                      <div class="muted" style="font-size:0.8rem;margin-top:4px;">
                        شناسه: <span dir="ltr" style="font-family:monospace;">${escHtml(w.id)}</span> • اعضا: ${toPersianDigits((w.memberUids || []).length)} نفر
                      </div>
                    </div>
                    ${!isCurr ? `
                      <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        <button type="button" class="btn btn-outline btn-sm" data-switch-ws="${escHtml(w.id)}">فعال‌سازی برای بررسی</button>
                        ${isOwner
                          ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);border-color:var(--crimson);" data-delete-extra-ws="${escHtml(w.id)}">حذف دائمی از سرور</button>`
                          : ((w.adminUids || []).includes(state.uid) ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);border-color:var(--crimson);" data-leave-extra-ws="${escHtml(w.id)}">لغو عضویت</button>` : "")}
                      </div>
                    ` : ""}
                  </div>
                </div>
              `;
            }).join("")}
          ` : `
            <div class="muted" style="font-size:0.84rem;">هم‌اکنون تنها همین یک فضای کاری در حساب شما فعال است و وب و اپلیکیشن اندروید دقیقاً به همین شناسه متصل هستند.</div>
          `}
        </div>

        <div class="card">
          <div class="section-header">
            <strong>مشخصات شرکت، مالی، مهر دیجیتال و امضای مدیران</strong>
            <button class="btn btn-primary" data-act="save-ws-settings">ذخیره تنظیمات شرکت</button>
          </div>
          <div class="grid-3">
            <div class="field"><label>نام شرکت</label><input class="input" id="wsName" value="${escHtml(workspace.name || "")}" /></div>
            <div class="field"><label>شناسه ملی</label><input class="input input-ltr" id="wsNid" value="${escHtml(workspace.nid || "")}" /></div>
            <div class="field"><label>شماره ثبت</label><input class="input input-ltr" id="wsReg" value="${escHtml(workspace.reg || "")}" /></div>
            <div class="field"><label>کد اقتصادی</label><input class="input input-ltr" id="wsEco" value="${escHtml(workspace.eco || "")}" /></div>
            <div class="field"><label>تلفن</label><input class="input input-ltr" id="wsPhone" value="${escHtml(workspace.phone || "")}" /></div>
            <div class="field"><label>کدپستی</label><input class="input input-ltr" id="wsPost" value="${escHtml(workspace.post || "")}" /></div>
            <div class="field"><label>شماره گواهینامه صلاحیت</label><input class="input input-ltr" id="wsLic" value="${escHtml(workspace.lic || "")}" /></div>
            <div class="field"><label>ایمیل</label><input class="input input-ltr" id="wsEmail" value="${escHtml(workspace.email || "")}" /></div>
            <div class="field"><label>وب‌سایت</label><input class="input input-ltr" id="wsWeb" value="${escHtml(workspace.web || "")}" /></div>
          </div>
          <div class="field"><label>نشانی دفتر مرکزی</label><input class="input" id="wsAddr" value="${escHtml(workspace.addr || "")}" /></div>
          <div class="field"><label>اطلاعات حساب بانکی و شبا (چاپ زیر فاکتور)</label><input class="input" id="wsBank" value="${escHtml(workspace.bankInfo || "")}" /></div>
          <div class="field"><label>توضیحات و شرایط پیش‌فرض فاکتور/قرارداد</label><textarea class="textarea" id="wsTerms">${escHtml(workspace.terms || "")}</textarea></div>
          <div class="grid-3">
            <div class="field"><label>نرخ ارزش افزوده پیش‌فرض (٪)</label><input class="input input-ltr" id="wsVat" value="${escHtml(workspace.vatPercent ?? 10)}" /></div>
            <div class="field"><label>کارمزد پیش‌فرض بازرس (٪)</label><input class="input input-ltr" id="wsComm" value="${escHtml(workspace.defaultCommPercent ?? 25)}" /></div>
            <div class="field"><label>پیشوند شماره گواهینامه</label><input class="input input-ltr" id="wsCertPrefix" value="${escHtml(workspace.certPrefix || "PIP")}" /></div>
            <div class="field"><label>شماره سریال بعدی گواهینامه</label><input class="input input-ltr" id="wsCertSeq" value="${escHtml(workspace.certNextSeq || 1001)}" /></div>
            <div class="field"><label>تاریخ قفل دوره مالی (شمسی)</label><input class="input input-ltr" id="wsLockDate" value="${escHtml(workspace.lockDateShamsi || "")}" placeholder="مثلاً 1404/12/29" /></div>
            <div class="field"><label>لینک پرتال وب (آزمون آنلاین و استعلام QR گواهینامه)</label><input class="input input-ltr" id="wsExamUrl" value="${escHtml(workspace.examPortalBaseUrl || "https://oysey1004-lab.github.io/pipj/")}" /></div>
          </div>
          <div class="grid-2">
            <div class="field"><label>نام مدیرعامل</label><input class="input" id="wsDirName" value="${escHtml(workspace.directorName || "")}" /></div>
            <div class="field"><label>نام مدیر فنی</label><input class="input" id="wsTechName" value="${escHtml(workspace.techDirectorName || "")}" /></div>
          </div>
          <div class="chips-row" style="margin-top:6px;">
            <label class="chip"><input type="checkbox" id="wsCertYear" ${workspace.certIncludeYear !== false ? "checked" : ""} /> درج سال شمسی در کد گواهینامه</label>
            <label class="chip"><input type="checkbox" id="wsSyncPublicSite" checked /> همگام‌سازی خودکار تلفن، ایمیل، وب‌سایت، کدپستی و نشانی در وب‌سایت عمومی</label>
          </div>
          <div class="grid-3" style="margin-top:10px;">
            <div class="list-card">
              <strong>تصویر مهر شرکت</strong>
              ${workspace.stampImageBase64 ? `<img src="${workspace.stampImageBase64.startsWith("data:") ? escHtml(workspace.stampImageBase64) : `data:image/png;base64,${escHtml(workspace.stampImageBase64)}`}" style="max-height:70px;object-fit:contain;" />` : `<div class="muted">آپلود نشده</div>`}
              <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود مهر (حذف پس‌زمینه سفید)<input type="file" accept="image/*" id="wsUploadStamp" style="display:none;" /></label>
            </div>
            <div class="list-card">
              <strong>امضای مدیرعامل</strong>
              ${workspace.directorSignatureBase64 ? `<img src="${workspace.directorSignatureBase64.startsWith("data:") ? escHtml(workspace.directorSignatureBase64) : `data:image/png;base64,${escHtml(workspace.directorSignatureBase64)}`}" style="max-height:70px;object-fit:contain;" />` : `<div class="muted">آپلود نشده</div>`}
              <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای مدیرعامل<input type="file" accept="image/*" id="wsUploadDirSig" style="display:none;" /></label>
            </div>
            <div class="list-card">
              <strong>امضای مدیر فنی</strong>
              ${workspace.techDirectorSignatureBase64 ? `<img src="${workspace.techDirectorSignatureBase64.startsWith("data:") ? escHtml(workspace.techDirectorSignatureBase64) : `data:image/png;base64,${escHtml(workspace.techDirectorSignatureBase64)}`}" style="max-height:70px;object-fit:contain;" />` : `<div class="muted">آپلود نشده</div>`}
              <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای مدیر فنی<input type="file" accept="image/*" id="wsUploadTechSig" style="display:none;" /></label>
            </div>
          </div>
          <div class="card" style="margin-top:12px;background:var(--surface-alt);border:1px solid var(--border);">
            <div class="section-header" style="margin-bottom:8px;flex-wrap:wrap;gap:8px;">
              <div>
                <strong>مجوزهای رسمی شرکت بازرسی (${toPersianDigits(sortedWsLicenses.length + (workspace.inspectionLicenseImageBase64 ? 1 : 0))} مورد — ضمیمه انتهای گزارش فنی)</strong>
                <div class="muted" style="font-size:0.78rem;">می‌توانید یک یا چند تصویر مجوز صلاحیت را هم‌زمان انتخاب کنید تا به‌عنوان صفحات پیوست پایانی در گزارش‌های فنی چاپ شوند.</div>
              </div>
              <label class="btn btn-outline btn-sm" style="cursor:pointer;">
                + افزودن مجوز(های) شرکت (تکی یا چندتایی)
                <input type="file" accept="image/*" multiple id="wsUploadCompanyLic" style="display:none;" />
              </label>
            </div>
            ${workspace.inspectionLicenseImageBase64 ? `
              <div class="list-card" style="margin-bottom:8px;">
                <div class="section-header" style="margin-bottom:6px;">
                  <strong>مجوز ثبت‌شده قبلی (تنظیمات شرکت)</strong>
                  <button type="button" class="btn btn-outline btn-sm" id="wsRemoveCompanyLic" style="color:var(--crimson);">حذف مجوز قدیمی</button>
                </div>
                <div style="background:#fff;border:1px solid var(--border);border-radius:10px;padding:8px;text-align:center;">
                  <img src="${escHtml(imageDataUrlFromBase64(workspace.inspectionLicenseImageBase64, "image/jpeg"))}" alt="مجوز شرکت بازرسی" style="max-height:190px;max-width:100%;object-fit:contain;border-radius:6px;" />
                </div>
              </div>
            ` : ""}
            ${sortedWsLicenses.map((lic, idx) => `
              <div class="list-card" style="margin-bottom:8px;">
                <div class="section-header" style="margin-bottom:6px;flex-wrap:wrap;gap:8px;">
                  <strong>مجوز ${toPersianDigits(idx + 1)}: ${escHtml(lic.title || "مجوز شرکت بازرسی")}</strong>
                  <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
                    <label class="chip" style="cursor:pointer;">
                      <input type="checkbox" data-toggle-ws-lic="${escHtml(lic.id)}" ${lic.includeInReport !== false ? "checked" : ""} />
                      درج در گزارش
                    </label>
                    <button type="button" class="btn btn-outline btn-sm" data-save-ws-lic="${escHtml(lic.id)}">ذخیره مشخصات</button>
                    <button type="button" class="btn btn-outline btn-sm" data-del-ws-lic="${escHtml(lic.id)}" style="color:var(--crimson);">حذف</button>
                  </div>
                </div>
                <div class="grid-2" style="margin-bottom:8px;">
                  <div class="field" style="margin:0;">
                    <label>عنوان مجوز / گواهینامه</label>
                    <input class="input ws-lic-title" data-ws-lic-id="${escHtml(lic.id)}" value="${escHtml(lic.title || "")}" placeholder="مثلاً: پروانه تأیید صلاحیت اداره کار" />
                  </div>
                  <div class="field" style="margin:0;">
                    <label>شماره مجوز (اختیاری)</label>
                    <input class="input ws-lic-no" data-ws-lic-id="${escHtml(lic.id)}" value="${escHtml(lic.licenseNo || "")}" />
                  </div>
                </div>
                ${lic.imageBase64 ? `
                  <div style="background:#fff;border:1px solid var(--border);border-radius:10px;padding:8px;text-align:center;">
                    <img src="${escHtml(imageDataUrlFromBase64(lic.imageBase64, "image/jpeg"))}" alt="${escHtml(lic.title || "مجوز شرکت بازرسی")}" style="max-height:190px;max-width:100%;object-fit:contain;border-radius:6px;" />
                  </div>
                ` : ""}
              </div>
            `).join("")}
            ${!workspace.inspectionLicenseImageBase64 && !sortedWsLicenses.length ? `<div class="muted" style="margin-bottom:8px;">هنوز تصویر مجوز شرکت بازرسی بارگذاری نشده است.</div>` : ""}
            <label class="chip" style="cursor:pointer;">
              <input type="checkbox" id="wsIncludeLicReport" ${workspace.includeLicenseInInspectionReport !== false ? "checked" : ""} />
              افزودن خودکار مجوزهای شرکت بازرسی به انتهای گزارش‌های فنی ارزیابی
            </label>
          </div>
        </div>

        <div class="card">
          <div class="section-header" style="margin-bottom:6px;">
            <div>
              <strong>لوگوهای کادر سمت راست گواهینامه ارزیابی ایمنی (۲۴ میلی‌متر — هم‌اندازه هدر)</strong>
              <div class="muted">تعداد لوگوی ثبت‌شده: ${toPersianDigits(normalizeReportSidebarLogos(workspace.reportSidebarLogos).length)} از ۱۲ مورد — تکرار در همه صفحات گواهینامه زیر هدر</div>
            </div>
            <button type="button" class="btn btn-outline btn-sm" data-act="manage-report-sidebar-logos">افزودن و چیدمان لوگوها</button>
          </div>
        </div>
      ` : ""}
    ` : ""}

    ${subTab === "WEBSITE" && perm.isAdmin ? `
      <div class="card" style="background:linear-gradient(135deg,#eef4fc,#ffffff);border-color:#93c5fd;">
        <div class="section-header">
          <div>
            <strong>مدیریت کامل وب‌سایت عمومی، اطلاعات تماس رسمی، بخش‌ها، خدمات، پروژه‌ها و سئو</strong>
            <div class="muted">حجم مصرفی سند ابر: <strong>${toPersianDigits(pubBytesKb)}</strong> کیلوبایت از <strong>۷۸۰</strong> کیلوبایت مجاز</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <a class="btn btn-outline btn-sm" href="./index.html" target="_blank" rel="noopener">مشاهده سایت عمومی ↗</a>
            <button type="button" class="btn btn-outline btn-sm" data-act="reset-public-site-defaults">بازنشانی متن‌های پیش‌فرض</button>
            <button type="button" class="btn btn-primary btn-sm" data-act="save-public-site">ذخیره و انتشار در سایت ✓</button>
          </div>
        </div>
        <div class="bar-track" style="margin-bottom:10px;">
          <div class="bar-fill" style="width:${Math.min(100, Math.round((pubBytesKb / 780) * 100))}%;background:${pubBytesKb > 680 ? "var(--crimson)" : "var(--primary)"};"></div>
        </div>
        <div class="alert alert-emerald" style="margin:0;">
          🔒 <strong>حفاظت حریم خصوصی پروژه‌ها:</strong> هیچ مبلغ قرارداد، پرونده مالی، گزارش نقص داخلی یا کد ملی فراگیران به وب‌سایت عمومی ارسال نمی‌شود. تنها اطلاعاتی که در این بخش تنظیم می‌کنید منتشر می‌شوند.
        </div>
      </div>

      <details class="cms-accordion" open>
        <summary>۱. نمایش یا مخفی‌سازی بخش‌های مختلف وب‌سایت</summary>
        <div class="cms-accordion-body">
          <div class="chips-row" style="margin-bottom:0;">
            <label class="chip"><input type="checkbox" id="visErpLogin" ${pubVis.showErpLogin !== false ? "checked" : ""} /> دکمه ورود همکاران (ERP)</label>
            <label class="chip"><input type="checkbox" id="visVerifyBox" ${pubVis.showVerifyBox !== false ? "checked" : ""} /> کادر استعلام آنی گواهینامه</label>
            <label class="chip"><input type="checkbox" id="visExamBox" ${pubVis.showExamBox !== false ? "checked" : ""} /> کادر ورود به آزمون آنلاین</label>
            <label class="chip"><input type="checkbox" id="visStandards" ${pubVis.showStandards !== false ? "checked" : ""} /> نوار استانداردهای مرجع</label>
            <label class="chip"><input type="checkbox" id="visAbout" ${pubVis.showAbout !== false ? "checked" : ""} /> بخش «درباره ما»</label>
            <label class="chip"><input type="checkbox" id="visServices" ${pubVis.showServices !== false ? "checked" : ""} /> کارت‌های خدمات تخصصی</label>
            <label class="chip"><input type="checkbox" id="visProjects" ${pubVis.showProjects !== false ? "checked" : ""} /> بخش پروژه‌های شاخص</label>
            <label class="chip"><input type="checkbox" id="visGallery" ${pubVis.showGallery !== false ? "checked" : ""} /> گالری مستندات تصویری</label>
            <label class="chip"><input type="checkbox" id="visClients" ${pubVis.showClients !== false ? "checked" : ""} /> لوگوی کارفرمایان همکار</label>
            <label class="chip"><input type="checkbox" id="visProcess" ${pubVis.showProcess !== false ? "checked" : ""} /> گام‌های فرآیند انجام کار</label>
            <label class="chip"><input type="checkbox" id="visFaq" ${pubVis.showFaq !== false ? "checked" : ""} /> سوالات متداول (FAQ)</label>
            <label class="chip"><input type="checkbox" id="visContact" ${pubVis.showContact !== false ? "checked" : ""} /> بخش تماس و فرم استعلام</label>
          </div>
        </div>
      </details>

      <details class="cms-accordion" open>
        <summary>۲. اطلاعات تماس رسمی، واتساپ و ایمیل متصل به فرم استعلام</summary>
        <div class="cms-accordion-body">
          <div class="section-header">
            <span class="muted">تمام اطلاعات این بخش در کارت «اطلاعات تماس رسمی» سایت نمایش داده شده و مستقیماً به دکمه‌های واتساپ و ایمیل فرم استعلام متصل می‌شوند.</span>
            <button type="button" class="btn btn-outline btn-sm" data-act="sync-contact-from-workspace">دریافت خودکار از تنظیمات شرکت ↻</button>
          </div>

          <div class="alert ${pubWaTarget ? "alert-emerald" : "alert-amber"}" style="margin-bottom:12px;">
            <strong>مقصد فعلی ارسال درخواست‌های فرم سایت:</strong>
            واتساپ مقصد: <strong style="direction:ltr;display:inline-block;">${pubWaTarget ? `+${toPersianDigits(pubWaTarget)}` : "ثبت نشده (شماره واتساپ را زیر وارد کنید)"}</strong>
            • ایمیل مقصد: <strong style="direction:ltr;display:inline-block;">${escHtml(pubSite.publicEmail || "ثبت نشده")}</strong>
          </div>

          <div class="grid-3">
            <div class="field"><label>تلفن ثابت دفتر (مشاوره و بازرگانی)</label><input class="input input-ltr" id="pubSitePhone" value="${escHtml(pubSite.publicPhone || "")}" placeholder="061-33334444" /></div>
            <div class="field"><label>شماره همراه / موبایل واحد کارشناسی</label><input class="input input-ltr" id="pubSiteMobile" value="${escHtml(pubSite.publicMobile || "")}" placeholder="0916..." /></div>
            <div class="field"><label>شماره واتساپ متصل به فرم استعلام (0916... یا 98916...)</label><input class="input input-ltr" id="pubSiteWhatsapp" value="${escHtml(pubSite.publicWhatsapp || "")}" placeholder="09161112233" /></div>
            <div class="field"><label>ایمیل رسمی متصل به فرم استعلام</label><input class="input input-ltr" id="pubSiteEmail" value="${escHtml(pubSite.publicEmail || "")}" placeholder="info@pipj.ir" /></div>
            <div class="field"><label>نشانی وب‌سایت رسمی</label><input class="input input-ltr" id="pubSiteWebsite" value="${escHtml(pubSite.publicWebsite || "")}" placeholder="https://oysey1004-lab.github.io/pipj/" /></div>
            <div class="field"><label>کدپستی دفتر مرکزی</label><input class="input input-ltr" id="pubSitePostalCode" value="${escHtml(pubSite.publicPostalCode || "")}" placeholder="61..." /></div>
            <div class="field"><label>مشخصات ثبت و مجوز صلاحیت</label><input class="input" id="pubSiteRegInfo" value="${escHtml(pubSite.publicRegInfo || "")}" placeholder="شماره ثبت ۳۰۰۶ • گواهینامه صلاحیت ..." /></div>
            <div class="field"><label>لینک یا شناسه تلگرام (اختیاری)</label><input class="input input-ltr" id="pubSiteTelegram" value="${escHtml(pubSite.publicTelegram || "")}" placeholder="@parham_hse یا https://t.me/..." /></div>
            <div class="field"><label>لینک یا شناسه اینستاگرام (اختیاری)</label><input class="input input-ltr" id="pubSiteInstagram" value="${escHtml(pubSite.publicInstagram || "")}" placeholder="@parham_hse یا https://instagram.com/..." /></div>
          </div>

          <div class="grid-2">
            <div class="field"><label>نشانی کامل دفتر</label><input class="input" id="pubSiteAddress" value="${escHtml(pubSite.publicAddress || "")}" /></div>
            <div class="field"><label>ساعات پاسخگویی</label><input class="input" id="pubSiteHours" value="${escHtml(pubSite.workingHours || "")}" /></div>
          </div>

          <div class="grid-3">
            <div class="field"><label>برچسب بالای بخش تماس (Kicker)</label><input class="input" id="pubContactKicker" value="${escHtml(pubSite.contactKicker || "")}" /></div>
            <div class="field"><label>تیتر کارت تماس</label><input class="input" id="pubContactTitle" value="${escHtml(pubSite.contactTitle || "")}" /></div>
            <div class="field"><label>توضیح کوتاه کارت تماس</label><input class="input" id="pubContactSubtitle" value="${escHtml(pubSite.contactSubtitle || "")}" /></div>
          </div>

          <div class="grid-2">
            <div class="field"><label>تیتر فرم استعلام قیمت / مشاوره</label><input class="input" id="pubInquiryTitle" value="${escHtml(pubSite.inquiryTitle || "")}" /></div>
            <div class="field"><label>توضیح راهنمای فرم استعلام</label><input class="input" id="pubInquirySubtitle" value="${escHtml(pubSite.inquirySubtitle || "")}" /></div>
          </div>
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۳. هویت برند، تیتر اول (Hero)، آمارها، استعلام، آزمون و بنرها</summary>
        <div class="cms-accordion-body">
          <div class="grid-3">
            <div class="field"><label>نام نمایشی شرکت در سایت</label><input class="input" id="pubSiteName" value="${escHtml(pubSite.companyName || "")}" /></div>
            <div class="field"><label>زیرعنوان نوار بالای سایت (Brand Subtitle)</label><input class="input" id="pubBrandSub" value="${escHtml(pubSite.brandSubtitle || "")}" /></div>
            <div class="field"><label>متن دکمه ورود همکاران (ERP)</label><input class="input" id="pubErpLoginLabel" value="${escHtml(pubSite.erpLoginLabel || "")}" /></div>
          </div>
          <div class="grid-2">
            <div class="field"><label>نشان بالای تیتر اصلی (Hero Kicker)</label><input class="input" id="pubHeroKicker" value="${escHtml(pubSite.heroKicker || "")}" /></div>
            <div class="field"><label>تیتر اصلی (H1) بالای صفحه</label><input class="input" id="pubHeroTitle" value="${escHtml(pubSite.heroTitle || "")}" /></div>
          </div>
          <div class="field"><label>توضیح کوتاه زیر تیتر اصلی (Hero Lead)</label><textarea class="textarea" id="pubSiteTagline" style="min-height:68px;">${escHtml(pubSite.tagline || "")}</textarea></div>
          <div class="grid-2">
            <div class="field"><label>متن دکمه اصلی (طلایی)</label><input class="input" id="pubHeroCta1" value="${escHtml(pubSite.heroPrimaryCta || "")}" /></div>
            <div class="field"><label>متن دکمه دوم</label><input class="input" id="pubHeroCta2" value="${escHtml(pubSite.heroSecondaryCta || "")}" /></div>
          </div>
          <div class="grid-3">
            <div class="list-card">
              <div class="field" style="margin-bottom:6px;"><label>عدد آمار ۱ (پروژه‌ها)</label><input class="input" id="pubSiteStatProj" value="${escHtml(pubSite.statsProjectsCount || "۱۸۰+")}" /></div>
              <div class="field" style="margin:0;"><label>برچسب آمار ۱</label><input class="input" id="pubStatProjLbl" value="${escHtml(pubSite.statsProjectsLabel || "")}" /></div>
            </div>
            <div class="list-card">
              <div class="field" style="margin-bottom:6px;"><label>عدد آمار ۲ (گواهینامه‌ها)</label><input class="input" id="pubSiteStatCerts" value="${escHtml(pubSite.statsCertsCount || "۴۵۰۰+")}" /></div>
              <div class="field" style="margin:0;"><label>برچسب آمار ۲</label><input class="input" id="pubStatCertsLbl" value="${escHtml(pubSite.statsCertsLabel || "")}" /></div>
            </div>
            <div class="list-card">
              <div class="field" style="margin-bottom:6px;"><label>عدد آمار ۳ (سابقه)</label><input class="input" id="pubSiteStatYears" value="${escHtml(pubSite.statsYearsCount || "۱۰+ سال")}" /></div>
              <div class="field" style="margin:0;"><label>برچسب آمار ۳</label><input class="input" id="pubStatYearsLbl" value="${escHtml(pubSite.statsYearsLabel || "")}" /></div>
            </div>
          </div>

          <div class="grid-2" style="margin-top:10px;">
            <div class="list-card">
              <strong>کادر استعلام آنی گواهینامه (صفحه اول)</strong>
              <div class="grid-2">
                <div class="field" style="margin:0;"><label>عنوان کادر استعلام</label><input class="input" id="pubVerifyTitle" value="${escHtml(pubSite.verifyTitle || "")}" /></div>
                <div class="field" style="margin:0;"><label>برچسب سبز کنار عنوان</label><input class="input" id="pubVerifyBadge" value="${escHtml(pubSite.verifyBadge || "")}" /></div>
              </div>
              <div class="field" style="margin:0;"><label>توضیح راهنمای استعلام</label><input class="input" id="pubVerifyDesc" value="${escHtml(pubSite.verifyDesc || "")}" /></div>
            </div>
            <div class="list-card">
              <strong>کادر ورود به آزمون آنلاین (صفحه اول)</strong>
              <div class="grid-2">
                <div class="field" style="margin:0;"><label>عنوان کادر آزمون</label><input class="input" id="pubExamBoxTitle" value="${escHtml(pubSite.examBoxTitle || "")}" /></div>
                <div class="field" style="margin:0;"><label>برچسب کنار عنوان</label><input class="input" id="pubExamBoxBadge" value="${escHtml(pubSite.examBoxBadge || "")}" /></div>
              </div>
              <div class="field" style="margin:0;"><label>توضیح راهنمای آزمون</label><input class="input" id="pubExamBoxDesc" value="${escHtml(pubSite.examBoxDesc || "")}" /></div>
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="list-card">
              <strong>بنر اصلی صفحه اول (Hero)</strong>
              <img src="${escHtml(siteImgSrc(pubSite.heroBannerBase64, "./hero-hse.jpg"))}" alt="بنر اصلی" style="width:100%;aspect-ratio:16/9;object-fit:cover;border-radius:10px;" />
              <div class="field" style="margin:0;"><label>زیرنویس بنر اصلی</label><input class="input" id="pubHeroBannerCaption" value="${escHtml(pubSite.heroBannerCaption || "")}" /></div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:4px;">
                <input class="input input-ltr" id="pubHeroBannerBadge" value="${escHtml(pubSite.heroBannerBadge || "")}" placeholder="ISIRI • NFPA • IEC" />
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <label class="btn btn-outline btn-sm" style="cursor:pointer;flex:1;">تغییر بنر<input type="file" accept="image/*" id="pubHeroBannerFile" style="display:none;" /></label>
                ${pubSite.heroBannerBase64 ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-clear-site-img="heroBannerBase64">بازگشت به پیش‌فرض</button>` : ""}
              </div>
            </div>
            <div class="list-card">
              <strong>تصویر ۱ بخش «درباره ما»</strong>
              <img src="${escHtml(siteImgSrc(pubSite.aboutPhoto1Base64, "./activity-inspection.jpg"))}" alt="تصویر اول درباره ما" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:10px;" />
              <div class="field" style="margin:0;"><label>زیرنویس تصویر ۱</label><input class="input" id="pubAboutPhoto1Cap" value="${escHtml(pubSite.aboutPhoto1Caption || "")}" /></div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <label class="btn btn-outline btn-sm" style="cursor:pointer;flex:1;">آپلود تصویر<input type="file" accept="image/*" id="pubAboutPhoto1File" style="display:none;" /></label>
                ${pubSite.aboutPhoto1Base64 ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-clear-site-img="aboutPhoto1Base64">پیش‌فرض</button>` : ""}
              </div>
            </div>
            <div class="list-card">
              <strong>تصویر ۲ بخش «درباره ما»</strong>
              <img src="${escHtml(siteImgSrc(pubSite.aboutPhoto2Base64, "./activity-training.jpg"))}" alt="تصویر دوم درباره ما" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:10px;" />
              <div class="field" style="margin:0;"><label>زیرنویس تصویر ۲</label><input class="input" id="pubAboutPhoto2Cap" value="${escHtml(pubSite.aboutPhoto2Caption || "")}" /></div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <label class="btn btn-outline btn-sm" style="cursor:pointer;flex:1;">آپلود تصویر<input type="file" accept="image/*" id="pubAboutPhoto2File" style="display:none;" /></label>
                ${pubSite.aboutPhoto2Base64 ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-clear-site-img="aboutPhoto2Base64">پیش‌فرض</button>` : ""}
              </div>
            </div>
          </div>
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۴. معرفی «درباره ما»، مزیت‌های کلیدی (${toPersianDigits((pubSite.aboutPillars || []).length)}) و نوار استانداردها</summary>
        <div class="cms-accordion-body">
          <div class="grid-2">
            <div class="field"><label>برچسب بالای بخش درباره ما (Kicker)</label><input class="input" id="pubAboutKicker" value="${escHtml(pubSite.aboutKicker || "")}" /></div>
            <div class="field"><label>تیتر بخش درباره ما</label><input class="input" id="pubAboutTitle" value="${escHtml(pubSite.aboutTitle || "")}" /></div>
          </div>
          <div class="field"><label>متن کامل معرفی شرکت</label><textarea class="textarea" id="pubSiteAbout" style="min-height:96px;">${escHtml(pubSite.aboutText || "")}</textarea></div>
          <div class="field"><label>برچسب‌های نوار استانداردهای مرجع (هر استاندارد در یک خط)</label><textarea class="textarea input-ltr" id="pubStandardsText" style="min-height:96px;text-align:left;">${escHtml(pubSite.standardsText || "")}</textarea></div>
          <div style="margin-top:8px;">
            <div class="section-header" style="margin-bottom:8px;">
              <strong>کارت‌های مزیت رقابتی بخش «درباره ما» (${toPersianDigits((pubSite.aboutPillars || []).length)} از ۸)</strong>
              <button type="button" class="btn btn-outline btn-sm" data-act="add-public-pillar">+ افزودن کارت مزیت</button>
            </div>
            <div class="grid-2">
              ${(pubSite.aboutPillars || []).map((pl, i) => `
                <div class="list-card">
                  <div class="list-row" style="margin-bottom:6px;">
                    <strong style="font-size:0.86rem;">مزیت ${toPersianDigits(i + 1)}</strong>
                    ${(pubSite.aboutPillars || []).length > 1 ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-pub-pillar="${i}">حذف</button>` : ""}
                  </div>
                  <div class="field" style="margin-bottom:6px;"><label>عنوان مزیت</label><input class="input" id="pubPillarTitle_${i}" value="${escHtml(pl.title || "")}" /></div>
                  <div class="field" style="margin:0;"><label>توضیح کوتاه</label><input class="input" id="pubPillarDesc_${i}" value="${escHtml(pl.desc || "")}" /></div>
                </div>
              `).join("")}
            </div>
          </div>
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۵. خدمات تخصصی نمایش‌داده‌شده در سایت (${toPersianDigits((pubSite.services || []).length)} از ۲۴)</summary>
        <div class="cms-accordion-body">
          <div class="grid-2">
            <div class="field"><label>برچسب بالای بخش خدمات (Kicker)</label><input class="input" id="pubServicesKicker" value="${escHtml(pubSite.servicesKicker || "")}" /></div>
            <div class="field"><label>تیتر بخش خدمات تخصصی</label><input class="input" id="pubServicesTitle" value="${escHtml(pubSite.servicesTitle || "")}" /></div>
          </div>
          <div class="field"><label>توضیح زیرعنوان بخش خدمات</label><input class="input" id="pubServicesDesc" value="${escHtml(pubSite.servicesDesc || "")}" /></div>
          <div class="section-header">
            <span class="muted">کارت خدمات بازرسی، آموزش و پیمانکاری در صفحه اول وب‌سایت و لیست کشویی فرم تماس</span>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              <button type="button" class="btn btn-outline btn-sm" data-act="reset-public-services">بازنشانی ۹ خدمت پیش‌فرض</button>
              <button type="button" class="btn btn-primary btn-sm" data-act="add-public-service">+ افزودن خدمت</button>
            </div>
          </div>
          ${(pubSite.services || []).map((s, idx) => `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(s.icon || "🛡️")} ${escHtml(s.title)}</strong>
                  <span class="badge badge-teal">${escHtml(s.badge || "")}</span>
                  ${s.standards ? `<div class="muted" style="direction:ltr;display:inline-block;margin-top:3px;">${escHtml(s.standards)}</div>` : ""}
                  ${(s.bullets || []).length ? `<div class="muted">${toPersianDigits(s.bullets.length)} مورد شرح فعالیت</div>` : ""}
                </div>
                <div style="display:flex;gap:6px;">
                  <button type="button" class="btn btn-outline btn-sm" data-edit-pub-service="${idx}">ویرایش</button>
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-pub-service="${idx}">حذف</button>
                </div>
              </div>
            </div>
          `).join("") || `<div class="muted">خدمتی ثبت نشده است؛ از دکمه بالا استفاده کنید.</div>`}
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۶. پروژه‌های شاخص غیرمحرمانه و بیانیه محرمانگی (${toPersianDigits((pubSite.projects || []).length)} از ۲۵)</summary>
        <div class="cms-accordion-body">
          <div class="grid-2">
            <div class="field"><label>برچسب بالای بخش پروژه‌ها (Kicker)</label><input class="input" id="pubProjectsKicker" value="${escHtml(pubSite.projectsKicker || "")}" /></div>
            <div class="field"><label>تیتر بخش پروژه‌ها</label><input class="input" id="pubProjectsTitle" value="${escHtml(pubSite.projectsTitle || "")}" /></div>
          </div>
          <div class="field"><label>توضیح زیرعنوان بخش پروژه‌ها</label><input class="input" id="pubProjectsDesc" value="${escHtml(pubSite.projectsDesc || "")}" /></div>
          <div class="section-header">
            <div class="muted">در صورت خالی بودن، نمونه‌های عمومی پیش‌فرض بر اساس حوزه‌های ۹گانه شرکت نمایش داده می‌شوند.</div>
            <button type="button" class="btn btn-primary btn-sm" data-act="add-public-project">+ افزودن پروژه غیرمحرمانه</button>
          </div>
          ${(pubSite.projects || []).map((p, idx) => `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(p.title)}</strong>
                  <span class="badge badge-teal">${escHtml(p.domain || "بازرسی فنی")}</span>
                  <span class="badge badge-amber">${toPersianDigits(p.year || "")}</span>
                  <div class="muted">${escHtml(p.sector || "")} • ${escHtml(p.scopeSummary || "")}</div>
                </div>
                <div style="display:flex;gap:6px;">
                  <button type="button" class="btn btn-outline btn-sm" data-edit-pub-project="${idx}">ویرایش</button>
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-pub-project="${idx}">حذف</button>
                </div>
              </div>
            </div>
          `).join("") || `<div class="muted" style="margin-bottom:10px;">هنوز پروژه اختصاصی اضافه نکرده‌اید؛ نمونه‌های پیش‌فرض ایمنی و بازرسی در سایت نمایش داده می‌شوند.</div>`}
          <div class="field" style="margin-top:10px;"><label>متن تعهد محرمانگی زیر بخش پروژه‌ها</label><textarea class="textarea" id="pubPrivacyNotice" style="min-height:68px;">${escHtml(pubSite.privacyNotice || "")}</textarea></div>
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۷. مستندات تصویری، گالری تبلیغی و لوگوی شرکت‌های مشتری</summary>
        <div class="cms-accordion-body">
          <div class="grid-2">
            <div class="field"><label>برچسب بالای گالری (Kicker)</label><input class="input" id="pubGalleryKicker" value="${escHtml(pubSite.galleryKicker || "")}" /></div>
            <div class="field"><label>تیتر گالری مستندات تصویری</label><input class="input" id="pubGalleryTitle" value="${escHtml(pubSite.galleryTitle || "")}" /></div>
          </div>
          <div class="field"><label>توضیح زیرعنوان گالری</label><input class="input" id="pubGalleryDesc" value="${escHtml(pubSite.galleryDesc || "")}" /></div>
          <div class="section-header">
            <div>
              <strong>گالری تصاویر میدانی و کاتالوگ‌ها (${toPersianDigits((pubSite.gallery || []).length)} از ۲۴)</strong>
              <div class="muted">تصاویر میدانی بازرسی، کارگاه‌های آموزشی، کاتالوگ‌ها و افتخارات شرکت</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" data-act="add-public-gallery">+ آپلود تصویر / مستند تبلیغی</button>
          </div>
          <div class="grid-3" style="margin-bottom:16px;">
            ${(pubSite.gallery || []).map((g, idx) => `
              <div class="list-card" style="padding:10px;">
                <img src="${g.imageBase64?.startsWith("data:") ? escHtml(g.imageBase64) : `data:image/jpeg;base64,${escHtml(g.imageBase64 || "")}`}" alt="${escHtml(g.title)}" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:10px;" />
                <div style="margin-top:8px;">
                  <strong>${escHtml(g.title)}</strong>
                  <div class="muted">${escHtml(g.category || "")}</div>
                </div>
                <button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);margin-top:8px;width:100%;" data-del-pub-gallery="${idx}">حذف تصویر</button>
              </div>
            `).join("") || `<div class="muted">تصویر اضافه‌شده‌ای وجود ندارد (تصاویر پیش‌فرض مهندسی سایت فعال هستند).</div>`}
          </div>

          <div class="grid-2" style="padding-top:12px;border-top:1px dashed var(--border);">
            <div class="field"><label>تیتر بخش کارفرمایان همکار</label><input class="input" id="pubClientsTitle" value="${escHtml(pubSite.clientsTitle || "")}" /></div>
            <div class="field"><label>توضیح زیرعنوان کارفرمایان</label><input class="input" id="pubClientsDesc" value="${escHtml(pubSite.clientsDesc || "")}" /></div>
          </div>
          <div class="section-header">
            <div>
              <strong>لوگوی شرکت‌های مشتری و کارفرمایان همکار (${toPersianDigits((pubSite.clientLogos || []).length)} از ۳۶)</strong>
              <div class="muted">نشان تجاری کارفرمایان جهت نمایش در نوار اعتماد وب‌سایت</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" data-act="add-public-logo">+ افزودن لوگوی مشتری</button>
          </div>
          <div class="grid-4">
            ${(pubSite.clientLogos || []).map((l, idx) => `
              <div class="list-card" style="text-align:center;padding:12px;">
                ${l.imageBase64 ? `<img src="${l.imageBase64.startsWith("data:") ? escHtml(l.imageBase64) : `data:image/png;base64,${escHtml(l.imageBase64)}`}" alt="${escHtml(l.name)}" style="max-height:54px;margin:0 auto;object-fit:contain;" />` : ""}
                <strong style="display:block;margin-top:6px;font-size:0.86rem;">${escHtml(l.name || "")}</strong>
                <button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);margin-top:8px;width:100%;" data-del-pub-logo="${idx}">حذف</button>
              </div>
            `).join("") || `<div class="muted">لوگویی آپلود نشده است؛ دکمه‌های حوزه‌های صنعتی پیش‌فرض نمایش داده می‌شوند.</div>`}
          </div>
        </div>
      </details>

      <details class="cms-accordion">
        <summary>۸. مراحل فرآیند کار (${toPersianDigits((pubSite.processSteps || []).length)})، سوالات متداول، سئو و پاورقی</summary>
        <div class="cms-accordion-body">
          <div class="grid-2">
            <div class="field"><label>برچسب بالای فرآیند و FAQ (Kicker)</label><input class="input" id="pubFaqKicker" value="${escHtml(pubSite.faqKicker || "")}" /></div>
            <div class="field"><label>تیتر بخش فرآیند و سوالات متداول</label><input class="input" id="pubFaqTitle" value="${escHtml(pubSite.faqTitle || "")}" /></div>
          </div>

          <div class="section-header" style="margin:8px 0;">
            <strong>مراحل فرآیند انجام خدمات در سایت (${toPersianDigits((pubSite.processSteps || []).length)} از ۸)</strong>
            <button type="button" class="btn btn-outline btn-sm" data-act="add-public-step">+ افزودن گام</button>
          </div>
          <div class="grid-2" style="margin-bottom:14px;">
            ${(pubSite.processSteps || []).map((st, i) => `
              <div class="list-card">
                <div class="list-row" style="margin-bottom:6px;">
                  <strong style="font-size:0.86rem;">گام ${toPersianDigits(i + 1)}</strong>
                  ${(pubSite.processSteps || []).length > 1 ? `<button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-pub-step="${i}">حذف</button>` : ""}
                </div>
                <div class="field" style="margin-bottom:6px;"><label>عنوان گام</label><input class="input" id="pubStepTitle_${i}" value="${escHtml(st.title || "")}" /></div>
                <div class="field" style="margin:0;"><label>توضیح کوتاه</label><input class="input" id="pubStepDesc_${i}" value="${escHtml(st.desc || "")}" /></div>
              </div>
            `).join("")}
          </div>

          <div class="section-header" style="padding-top:12px;border-top:1px dashed var(--border);">
            <strong>سوالات متداول سایت (${toPersianDigits((pubSite.faqs || []).length)} از ۲۴)</strong>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              <button type="button" class="btn btn-outline btn-sm" data-act="reset-public-faqs">بازنشانی سوالات پیش‌فرض</button>
              <button type="button" class="btn btn-primary btn-sm" data-act="add-public-faq">+ افزودن سوال متداول</button>
            </div>
          </div>
          ${(pubSite.faqs || []).map((f, idx) => `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(f.question)}</strong>
                  <div class="muted">${escHtml(f.answer)}</div>
                </div>
                <div style="display:flex;gap:6px;">
                  <button type="button" class="btn btn-outline btn-sm" data-edit-pub-faq="${idx}">ویرایش</button>
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--crimson);" data-del-pub-faq="${idx}">حذف</button>
                </div>
              </div>
            </div>
          `).join("") || `<div class="muted">سوال متداولی ثبت نشده است.</div>`}

          <div style="padding-top:12px;margin-top:12px;border-top:1px dashed var(--border);">
            <strong style="display:block;margin-bottom:8px;">تنظیمات سئو (SEO) و پاورقی (Footer)</strong>
            <div class="grid-2">
              <div class="field"><label>عنوان صفحه در مرورگر و گوگل (SEO Title)</label><input class="input" id="pubSeoTitle" value="${escHtml(pubSite.seoTitle || "")}" /></div>
              <div class="field"><label>کلمات کلیدی سئو (SEO Keywords Meta Tag)</label><input class="input" id="pubSiteKeywords" value="${escHtml(pubSite.seoKeywords || "")}" /></div>
            </div>
            <div class="field"><label>توضیحات متا برای گوگل (SEO Description)</label><textarea class="textarea" id="pubSeoDesc" style="min-height:60px;">${escHtml(pubSite.seoDescription || "")}</textarea></div>
            <div class="field"><label>توضیح معرفی در پاورقی سایت</label><textarea class="textarea" id="pubFooterAbout" style="min-height:66px;">${escHtml(pubSite.footerAbout || "")}</textarea></div>
            <div class="grid-2">
              <div class="field"><label>متن کپی‌رایت پاورقی</label><input class="input" id="pubFooterCopyright" value="${escHtml(pubSite.footerCopyright || "")}" /></div>
              <div class="field"><label>یادداشت سمت چپ پاورقی</label><input class="input" id="pubFooterNote" value="${escHtml(pubSite.footerNote || "")}" /></div>
            </div>
          </div>
        </div>
      </details>

      <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;background:var(--surface-alt);">
        <span class="muted">پس از ویرایش بخش‌های بالا، برای اعمال روی وب‌سایت عمومی دکمه انتشار را بزنید:</span>
        <button type="button" class="btn btn-primary" data-act="save-public-site">ذخیره و انتشار همه تغییرات سایت ✓</button>
      </div>
    ` : ""}

    ${subTab === "TEAM" ? `
      ${perm.isAdmin ? `
        <div class="card" style="background:linear-gradient(135deg,#eef4fc,#ffffff);border-color:#bfdbfe;">
          <div class="section-header">
            <div>
              <strong>دعوت پرسنل و لینک مستقیم نسخه وب</strong>
              <div class="muted">برای همکار جدید کد دعوت بسازید و لینک وب‌اپ را برایش بفرستید تا با کد دعوت و اکانت گوگل وارد شود.</div>
            </div>
          </div>
          <div class="grid-2" style="align-items:end;">
            <div class="field" style="margin:0;">
              <label>نقش کاربر جدید</label>
              <select class="select" id="inviteRoleSelect">
                ${USER_ROLES.map((r) => `<option value="${r.key}">${r.labelFa}</option>`).join("")}
              </select>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-primary" data-act="create-invite">+ ساخت کد دعوت</button>
              <button class="btn btn-outline" data-act="sync-team">همگام‌سازی دسترسی</button>
            </div>
          </div>
          <div style="margin-top:12px;">
            ${invites.filter((i) => i.workspaceId === workspace.id && i.active).map((inv) => `
              <div class="list-card">
                <div class="list-row">
                  <div>
                    <strong style="direction:ltr;display:inline-block;">${escHtml(inv.id)}</strong>
                    <span class="badge badge-teal">${escHtml(roleMeta(inv.role).labelFa)}</span>
                  </div>
                  <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    <button class="btn btn-outline btn-sm" data-copy-invite-code="${escHtml(inv.id)}">کپی کد</button>
                    <button class="btn btn-primary btn-sm" data-copy-invite-link="${escHtml(inv.id)}">کپی لینک ورود وب</button>
                    <button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-deactivate-invite="${escHtml(inv.id)}">لغو</button>
                  </div>
                </div>
              </div>
            `).join("") || `<div class="muted" style="margin-top:8px;">کد دعوت فعالی ساخته نشده است.</div>`}
          </div>
        </div>
      ` : ""}

      <div class="card">
        <div class="section-header">
          <strong>فهرست پرسنل، نقش‌ها و سطوح دسترسی (${toPersianDigits(staff.length)})</strong>
        </div>
        ${staff.map((st) => {
          const isSelf = st.uid && st.uid === uid;
          const canEditSt = perm.isAdmin || perm.canManagePayroll || isSelf;
          const hasCustom = !!(st.useCustomPermissions || (workspace?.memberPermissions && st.uid && Array.isArray(workspace.memberPermissions[st.uid])));
          const btnLabel = perm.isAdmin ? "نقش، ۲۱ مجوز و حقوق" : perm.canManagePayroll ? "ویرایش حقوق و کارمزد" : "ویرایش پروفایل و امضا";
          return `
            <div class="list-card">
              <div class="list-row">
                <div>
                  <strong>${escHtml(st.name)}</strong>
                  ${isSelf ? `<span class="badge badge-blue">شما</span>` : ""}
                  ${hasCustom ? `<span class="badge badge-purple">دسترسی سفارشی</span>` : ""}
                  <div class="muted">${escHtml(rolesLabelFa(st.roles && st.roles.length ? st.roles : [st.role]))} • ${escHtml(st.email || st.phone || "-")}</div>
                </div>
                <div style="display:flex;gap:6px;align-items:center;">
                  <span class="badge ${st.active ? "badge-emerald" : "badge-slate"}">${st.active ? "فعال" : "غیرفعال"}</span>
                  ${canEditSt ? `<button class="btn btn-outline btn-sm" data-edit-staff="${escHtml(st.id)}">${btnLabel}</button>` : ""}
                </div>
              </div>
            </div>
          `;
        }).join("")}
      </div>
    ` : ""}
  `;
}

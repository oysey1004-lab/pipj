import {
  CHART_OF_ACCOUNTS,
  isBankAccountCode,
  resolveAccountName,
  resolveAccountNature,
  toLatinDigits
} from "./erp-math.mjs";

// ==================== FISCAL YEAR CONFIGURATION ====================

export const DEFAULT_SALARY_TAX_BRACKETS = [
  { fromMonthlyRial: 144000000, toMonthlyRial: 198000000, rate: 0.1 },
  { fromMonthlyRial: 198000000, toMonthlyRial: 320000000, rate: 0.15 },
  { fromMonthlyRial: 320000000, toMonthlyRial: 440000000, rate: 0.2 },
  { fromMonthlyRial: 440000000, toMonthlyRial: 0, rate: 0.3 }
];

export const DEFAULT_FISCAL_CONFIG = {
  fiscalYear: 1405,
  vatPercent: 10.0,
  ssoMinDailyWageRial: 3463656,
  ssoMaxWageMultiplier: 7,
  ssoEmployeeRate: 0.07,
  ssoEmployerRate: 0.2,
  ssoUnemploymentRate: 0.03,
  monthlySalaryTaxExemptRial: 144000000,
  eidiTaxExemptRial: 144000000,
  corporateTaxRate: 0.25,
  withholdingTax104Rate: 0.03,
  ssoWorkshopCode: "",
  ssoBranchCode: "",
  moadianMemoryId: "",
  salaryTaxBrackets: DEFAULT_SALARY_TAX_BRACKETS.map((b) => ({ ...b }))
};

export function parseFiscalConfig(raw, fallbackVatPercent = 10) {
  const base = {
    ...DEFAULT_FISCAL_CONFIG,
    vatPercent: Number.isFinite(Number(fallbackVatPercent)) ? Number(fallbackVatPercent) : 10,
    salaryTaxBrackets: DEFAULT_SALARY_TAX_BRACKETS.map((b) => ({ ...b }))
  };
  if (!raw) return base;
  try {
    const obj = typeof raw === "string" ? JSON.parse(raw) : raw;
    if (!obj || typeof obj !== "object") return base;
    const rawBrackets = Array.isArray(obj.salaryTaxBrackets) ? obj.salaryTaxBrackets : [];
    const brackets =
      rawBrackets.length > 0
        ? rawBrackets.map((b) => ({
            fromMonthlyRial: Number(b?.fromMonthlyRial) || 0,
            toMonthlyRial: Number(b?.toMonthlyRial) || 0,
            rate: Number(b?.rate) || 0
          }))
        : base.salaryTaxBrackets;
    return {
      fiscalYear: Number(obj.fiscalYear) || base.fiscalYear,
      vatPercent: obj.vatPercent != null ? Number(obj.vatPercent) : base.vatPercent,
      ssoMinDailyWageRial: obj.ssoMinDailyWageRial != null ? Number(obj.ssoMinDailyWageRial) : base.ssoMinDailyWageRial,
      ssoMaxWageMultiplier: obj.ssoMaxWageMultiplier != null ? Number(obj.ssoMaxWageMultiplier) : base.ssoMaxWageMultiplier,
      ssoEmployeeRate: obj.ssoEmployeeRate != null ? Number(obj.ssoEmployeeRate) : base.ssoEmployeeRate,
      ssoEmployerRate: obj.ssoEmployerRate != null ? Number(obj.ssoEmployerRate) : base.ssoEmployerRate,
      ssoUnemploymentRate: obj.ssoUnemploymentRate != null ? Number(obj.ssoUnemploymentRate) : base.ssoUnemploymentRate,
      monthlySalaryTaxExemptRial:
        obj.monthlySalaryTaxExemptRial != null ? Number(obj.monthlySalaryTaxExemptRial) : base.monthlySalaryTaxExemptRial,
      eidiTaxExemptRial: obj.eidiTaxExemptRial != null ? Number(obj.eidiTaxExemptRial) : base.eidiTaxExemptRial,
      corporateTaxRate: obj.corporateTaxRate != null ? Number(obj.corporateTaxRate) : base.corporateTaxRate,
      withholdingTax104Rate: obj.withholdingTax104Rate != null ? Number(obj.withholdingTax104Rate) : base.withholdingTax104Rate,
      ssoWorkshopCode: String(obj.ssoWorkshopCode || ""),
      ssoBranchCode: String(obj.ssoBranchCode || ""),
      moadianMemoryId: String(obj.moadianMemoryId || ""),
      salaryTaxBrackets: brackets
    };
  } catch (_) {
    return base;
  }
}

export function serializeFiscalConfig(cfg = {}) {
  const normalized = parseFiscalConfig(cfg);
  return JSON.stringify(normalized);
}

// ==================== SHAMSI DATE & LABOR LAW HELPERS ====================

export function shamsiYearOf(dateShamsi = "") {
  const clean = toLatinDigits(String(dateShamsi || "")).trim();
  if (clean.length < 4) return null;
  const y = parseInt(clean.slice(0, 4), 10);
  return Number.isFinite(y) ? y : null;
}

export function shamsiQuarter(dateShamsi = "") {
  const clean = toLatinDigits(String(dateShamsi || "")).trim();
  const month = parseInt(clean.split("/")[1] || "", 10);
  if (!Number.isFinite(month)) return 1;
  if (month <= 3) return 1;
  if (month <= 6) return 2;
  if (month <= 9) return 3;
  return 4;
}

export function computeEidiAmount(baseSalaryMonthlyRial, workedMonths, fiscalConfig = DEFAULT_FISCAL_CONFIG) {
  const safeBase = Math.max(0, Number(baseSalaryMonthlyRial) || 0);
  const safeMonths = Math.min(12, Math.max(0, Number(workedMonths) || 0));
  if (safeBase <= 0 || safeMonths <= 0) return 0;
  const minDaily = Math.max(0, Number(fiscalConfig?.ssoMinDailyWageRial ?? DEFAULT_FISCAL_CONFIG.ssoMinDailyWageRial));
  const twoMonthsWage = safeBase * 2 * (safeMonths / 12);
  const threeTimesMinCap = minDaily * 30 * 3 * (safeMonths / 12);
  return Math.round(Math.min(twoMonthsWage, threeTimesMinCap));
}

export function computeEidiTax(eidiAmount, fiscalConfig = DEFAULT_FISCAL_CONFIG) {
  const exempt = Math.max(0, Number(fiscalConfig?.eidiTaxExemptRial ?? DEFAULT_FISCAL_CONFIG.eidiTaxExemptRial));
  const excess = Math.max(0, (Number(eidiAmount) || 0) - exempt);
  return Math.round(excess * 0.1);
}

export function computeSanavatAmount(baseSalaryMonthlyRial, workedMonths) {
  const safeBase = Math.max(0, Number(baseSalaryMonthlyRial) || 0);
  const safeMonths = Math.max(0, Number(workedMonths) || 0);
  return Math.round(safeBase * (safeMonths / 12));
}

export function computeAssetAnnualDepreciation(asset, targetYear) {
  if (!asset || asset.disposed) return 0;
  const purchaseCost = Math.max(0, Number(asset.purchaseCost) || 0);
  if (purchaseCost <= 0) return 0;
  const lastYear = Number(asset.lastDepreciationYear) || 0;
  if (lastYear >= targetYear) return 0;
  const purchYearRaw = parseInt(toLatinDigits(String(asset.purchaseDateShamsi || "")).slice(0, 4), 10);
  const purchYear = Number.isFinite(purchYearRaw) ? purchYearRaw : targetYear;
  if (targetYear < purchYear) return 0;

  const salvageValue = Math.max(0, Number(asset.salvageValue) || 0);
  const accum = Math.max(0, Number(asset.accumulatedDepreciation) || 0);
  const maxDepreciable = Math.max(0, purchaseCost - salvageValue);
  const remaining = Math.max(0, maxDepreciable - accum);
  if (remaining <= 0) return 0;

  let fullYearDep = 0;
  if (String(asset.depreciationMethod || "").toUpperCase() === "DECLINING_BALANCE") {
    const nbv = Math.max(0, purchaseCost - accum);
    const rate = Math.min(100, Math.max(0, Number(asset.annualRatePercent) || 0)) / 100;
    fullYearDep = Math.round(nbv * rate);
  } else {
    const life = Math.max(1, parseInt(asset.usefulLifeYears ?? 5, 10) || 5);
    fullYearDep = Math.round(maxDepreciable / life);
  }

  let factor = 1;
  if (purchYear === targetYear) {
    const monthPart = parseInt(toLatinDigits(String(asset.purchaseDateShamsi || "")).split("/")[1] || "1", 10);
    const purchMonth = Number.isFinite(monthPart) ? Math.min(12, Math.max(1, monthPart)) : 1;
    factor = Math.min(12, Math.max(1, 13 - purchMonth)) / 12;
  }
  return Math.max(0, Math.min(remaining, Math.round(fullYearDep * factor)));
}

export function buildDepreciationJournalLines(assets = [], targetYear) {
  const totalDep = (assets || []).reduce((s, a) => s + computeAssetAnnualDepreciation(a, targetYear), 0);
  if (totalDep <= 0) return [];
  return [
    { accountCode: "5700", debit: totalDep, credit: 0, description: `هزینه استهلاک دارایی‌های ثابت سال ${targetYear}` },
    { accountCode: "1790", debit: 0, credit: totalDep, description: `استهلاک انباشته دارایی‌های ثابت سال ${targetYear}` }
  ];
}

export function buildStaffLoanGrantJournalLines(loan, bankAccountCode = "1101") {
  const amt = Math.max(0, Number(loan?.principalAmount) || 0);
  if (amt <= 0) return [];
  const bankCode = String(bankAccountCode || "").trim() || "1101";
  const staffTaf = loan?.staffId
    ? { tafziliId: loan.staffId, tafziliType: "STAFF", tafziliName: loan.staffName || "" }
    : {};
  return [
    { accountCode: "1600", debit: amt, credit: 0, description: `پرداخت وام پرسنلی به ${loan.staffName || ""}`, ...staffTaf },
    { accountCode: bankCode, debit: 0, credit: amt, description: `واریز وام پرسنلی ${loan.staffName || ""}` }
  ];
}

// ==================== INTERNAL STATEMENT FLATTENER ====================

function flattenStatements(progressStatements, statementsByContract) {
  if (Array.isArray(progressStatements) && progressStatements.length > 0) return progressStatements;
  if (statementsByContract && typeof statementsByContract === "object") {
    return Object.values(statementsByContract).flat().filter(Boolean);
  }
  return [];
}

function getCourseInvoices(crs) {
  if (Array.isArray(crs?.courseInvoices) && crs.courseInvoices.length > 0) return crs.courseInvoices;
  if (Array.isArray(crs?.invoices) && crs.invoices.length > 0) return crs.invoices;
  return [];
}

function clampInt(val, min, max, def) {
  const n = parseInt(val, 10);
  if (!Number.isFinite(n)) return def;
  return Math.min(max, Math.max(min, n));
}

// ==================== MOADIAN (سامانه مؤدیان) INTERMEDIARY EXPORTS ====================

export function buildMoadianInvoiceRows({
  cases = [],
  courses = [],
  contracts = [],
  progressStatements = [],
  statementsByContract = {},
  clients = [],
  services = [],
  fiscalConfig = DEFAULT_FISCAL_CONFIG,
  yearFilter = null,
  quarterFilter = null
} = {}) {
  const clientById = new Map((clients || []).map((c) => [c.id, c]));
  const serviceByCode = new Map((services || []).map((s) => [s.code, s]));
  const contractById = new Map((contracts || []).map((c) => [c.id, c]));
  const statements = flattenStatements(progressStatements, statementsByContract);
  const rows = [];

  const matchesDate = (dateStr) => {
    if (yearFilter == null && quarterFilter == null) return true;
    const y = shamsiYearOf(dateStr);
    if (y == null) return false;
    if (yearFilter != null && y !== Number(yearFilter)) return false;
    if (quarterFilter != null && shamsiQuarter(dateStr) !== Number(quarterFilter)) return false;
    return true;
  };

  const buyerWarnings = (invType, nid, eco, post, serviceId) => {
    const w = [];
    if (!String(serviceId || "").trim()) w.push("شناسه خدمت ۱۳ رقمی سامانه مؤدیان خالی است");
    if (invType === 1) {
      if (!String(nid || "").trim()) w.push("شناسه/کد ملی خریدار ثبت نشده است");
      if (!String(eco || "").trim()) w.push("کد اقتصادی خریدار ثبت نشده است");
      if (!String(post || "").trim()) w.push("کد پستی خریدار ثبت نشده است");
    }
    return w;
  };

  // 1. Inspection Cases (stage >= 1)
  (cases || [])
    .filter((c) => (Number(c.stage) || 0) >= 1)
    .forEach((c) => {
      const dateStr = c.invoiceDateShamsi || c.dateShamsi || "";
      if (!matchesDate(dateStr)) return;
      const client = clientById.get(c.clientId);
      const svc = serviceByCode.get(c.serviceCode);
      const nid = toLatinDigits(client?.nid || "");
      const eco = toLatinDigits(client?.eco || "");
      const post = toLatinDigits(client?.post || "");
      const cVat = Number(c.vatAmount) || 0;
      const cNet = Number(c.netAmount) || 0;
      const items =
        Array.isArray(c.lineItems) && c.lineItems.length > 0
          ? c.lineItems
          : [{ description: c.serviceName || "خدمات بازرسی فنی", qty: 1, unit: "مورد", unitPrice: cNet, vatApplicable: cVat > 0 }];
      const totalGross = items.reduce((s, li) => s + (Number(li.qty) || 0) * (Number(li.unitPrice) || 0), 0);
      const disc = Number(c.discount) || 0;
      const discountFactor = totalGross > 0 ? Math.min(1, Math.max(0, disc / totalGross)) : 0;
      const vatPct = cNet > 0 && cVat > 0 ? Math.round((cVat / cNet) * 100) : Number(fiscalConfig?.vatPercent ?? 10);
      const invType = clampInt(c.moadianInvoiceType, 1, 2, 1);

      items.forEach((li, idx) => {
        const lineGross = (Number(li.qty) || 0) * (Number(li.unitPrice) || 0);
        const lineDisc = Math.round(lineGross * discountFactor);
        const lineNet = Math.max(0, lineGross - lineDisc);
        const lineVat = li.vatApplicable !== false && cVat > 0 ? Math.round((lineNet * vatPct) / 100) : 0;
        const sid = li.moadianServiceId || svc?.moadianServiceId || "";
        rows.push({
          sourceKind: "CASE",
          sourceId: c.id,
          invoiceNo: c.caseNo || "",
          dateShamsi: dateStr,
          invoiceType: invType,
          invoicePattern: 1,
          subject: clampInt(c.moadianSubject, 1, 4, 1),
          settlementMethod: clampInt(c.moadianSettlement, 1, 3, 1),
          taxId: c.moadianTaxId || "",
          refTaxId: c.moadianRefTaxId || "",
          buyerName: c.clientName || client?.name || "",
          buyerPersonType: client?.personType || "LEGAL",
          buyerNationalId: nid,
          buyerEconomicCode: eco,
          buyerPostalCode: post,
          itemCode: sid,
          itemDescription: li.description || c.serviceName || "",
          qty: Number(li.qty) || 1,
          unit: li.unit || "عدد",
          unitPrice: Number(li.unitPrice) || 0,
          discount: lineDisc,
          netAmount: lineNet,
          vatRate: lineVat > 0 ? vatPct : 0,
          vatAmount: lineVat,
          totalAmount: lineNet + lineVat,
          warnings: idx === 0 ? buyerWarnings(invType, nid, eco, post, sid) : !sid ? ["شناسه خدمت خالی است"] : []
        });
      });
    });

  // 2. Training Courses (Finalized Party Invoices)
  const trainingSvc = serviceByCode.get("training");
  (courses || []).forEach((crs) => {
    getCourseInvoices(crs)
      .filter((inv) => (Number(inv.invoiceStage) || 0) >= 1 && (Number(inv.netAmount) || 0) + (Number(inv.vatAmount) || 0) > 0)
      .forEach((inv) => {
        const dateStr = inv.invoiceDateShamsi || crs.periodShamsi || "";
        if (!matchesDate(dateStr)) return;
        const client = inv.clientId ? clientById.get(inv.clientId) : null;
        const nid = toLatinDigits(client?.nid || inv.nationalId || "");
        const eco = toLatinDigits(client?.eco || "");
        const post = toLatinDigits(client?.post || "");
        const isNatural = inv.partyType === "ATTENDEE" || client?.personType === "NATURAL";
        const effType = isNatural && !eco ? 2 : clampInt(inv.moadianInvoiceType, 1, 2, 1);
        const invVat = Number(inv.vatAmount) || 0;
        const invNet = Number(inv.netAmount) || 0;
        const items =
          Array.isArray(inv.lineItems) && inv.lineItems.length > 0
            ? inv.lineItems
            : [{ description: `دوره آموزشی ${crs.title || ""}`, qty: 1, unit: "نفر", unitPrice: invNet, vatApplicable: invVat > 0 }];
        const totalGross = items.reduce((s, li) => s + (Number(li.qty) || 0) * (Number(li.unitPrice) || 0), 0);
        const disc = Number(inv.discount) || 0;
        const discountFactor = totalGross > 0 ? Math.min(1, Math.max(0, disc / totalGross)) : 0;
        const vatPct = invNet > 0 && invVat > 0 ? Math.round((invVat / invNet) * 100) : Number(fiscalConfig?.vatPercent ?? 10);

        items.forEach((li, idx) => {
          const lineGross = (Number(li.qty) || 0) * (Number(li.unitPrice) || 0);
          const lineDisc = Math.round(lineGross * discountFactor);
          const lineNet = Math.max(0, lineGross - lineDisc);
          const lineVat = li.vatApplicable !== false && invVat > 0 ? Math.round((lineNet * vatPct) / 100) : 0;
          const sid = li.moadianServiceId || trainingSvc?.moadianServiceId || "";
          rows.push({
            sourceKind: "COURSE",
            sourceId: `${crs.id}:${inv.id}`,
            invoiceNo: inv.invoiceNo || `${crs.courseCode || "TRN"}-${inv.id}`,
            dateShamsi: dateStr,
            invoiceType: effType,
            invoicePattern: 1,
            subject: clampInt(inv.moadianSubject, 1, 4, 1),
            settlementMethod: clampInt(inv.moadianSettlement, 1, 3, 1),
            taxId: inv.moadianTaxId || "",
            refTaxId: inv.moadianRefTaxId || "",
            buyerName: inv.partyName || "",
            buyerPersonType: isNatural ? "NATURAL" : "LEGAL",
            buyerNationalId: nid,
            buyerEconomicCode: eco,
            buyerPostalCode: post,
            itemCode: sid,
            itemDescription: li.description || crs.title || "",
            qty: Number(li.qty) || 1,
            unit: li.unit || "نفر",
            unitPrice: Number(li.unitPrice) || 0,
            discount: lineDisc,
            netAmount: lineNet,
            vatRate: lineVat > 0 ? vatPct : 0,
            vatAmount: lineVat,
            totalAmount: lineNet + lineVat,
            warnings: idx === 0 ? buyerWarnings(effType, nid, eco, post, sid) : []
          });
        });
      });
  });

  // 3. Contracting Approved Progress Statements (Pattern 7 - پیمانکاری)
  statements
    .filter((st) => st.status === "APPROVED")
    .forEach((st) => {
      const dateStr = st.approvedDateShamsi || st.statementDateShamsi || "";
      if (!matchesDate(dateStr)) return;
      const contract = contractById.get(st.contractId);
      const client = clientById.get(st.clientId || contract?.clientId || "");
      const nid = toLatinDigits(client?.nid || "");
      const eco = toLatinDigits(client?.eco || "");
      const post = toLatinDigits(client?.post || "");
      const net = Math.max(0, (Number(st.grossAmount) || 0) + (Number(st.adjustmentAmount) || 0));
      const vat = Math.max(0, Number(st.vatAmount) || 0);
      const vatPct = net > 0 && vat > 0 ? Math.round((vat / net) * 100) : 0;
      const cCode = contract?.contractCode || st.contractCode || "";
      rows.push({
        sourceKind: "CONTRACT",
        sourceId: st.id,
        invoiceNo: st.statementCode || `PS-${st.statementNo || 1}`,
        dateShamsi: dateStr,
        invoiceType: 1,
        invoicePattern: 7,
        subject: 1,
        settlementMethod: 2,
        taxId: "",
        refTaxId: "",
        buyerName: st.clientName || contract?.clientName || "",
        buyerPersonType: client?.personType || "LEGAL",
        buyerNationalId: nid,
        buyerEconomicCode: eco,
        buyerPostalCode: post,
        itemCode: cCode,
        itemDescription: `صورت‌وضعیت کارکرد #${st.statementNo || 1} پیمان ${st.contractTitle || st.contractCode || ""}`,
        qty: 1,
        unit: "صورت‌وضعیت",
        unitPrice: net,
        discount: 0,
        netAmount: net,
        vatRate: vatPct,
        vatAmount: vat,
        totalAmount: net + vat,
        warnings: buyerWarnings(1, nid, eco, post, cCode)
      });
    });

  return rows.sort((a, b) => String(b.dateShamsi || "").localeCompare(String(a.dateShamsi || "")));
}

// ==================== QUARTERLY 169 & VAT SUMMARY ====================

export function buildQuarterly169Summary({
  year,
  quarter,
  cases = [],
  courses = [],
  contracts = [],
  progressStatements = [],
  statementsByContract = {},
  purchases = [],
  clients = [],
  suppliers = []
} = {}) {
  const clientById = new Map((clients || []).map((c) => [c.id, c]));
  const supplierById = new Map((suppliers || []).map((s) => [s.id, s]));
  const contractById = new Map((contracts || []).map((c) => [c.id, c]));
  const statements = flattenStatements(progressStatements, statementsByContract);

  const inPeriod = (d) => shamsiYearOf(d) === Number(year) && shamsiQuarter(d) === Number(quarter);
  const salesRows = [];
  let totalWithholdingAsset1450 = 0;

  (cases || [])
    .filter((c) => (Number(c.stage) || 0) >= 1 && inPeriod(c.invoiceDateShamsi || c.dateShamsi || ""))
    .forEach((c) => {
      const cli = clientById.get(c.clientId);
      salesRows.push({
        side: "SALE",
        docNo: c.caseNo || "",
        dateShamsi: c.invoiceDateShamsi || c.dateShamsi || "",
        partyName: c.clientName || cli?.name || "",
        personType: cli?.personType || "LEGAL",
        nationalId: cli?.nid || "",
        economicCode: cli?.eco || "",
        postalCode: cli?.post || "",
        netAmount: Number(c.netAmount) || 0,
        vatAmount: Number(c.vatAmount) || 0,
        withholdingTax: 0,
        officialInvoice: true,
        vatCreditEligible: false
      });
    });

  (courses || []).forEach((crs) => {
    getCourseInvoices(crs)
      .filter((inv) => (Number(inv.invoiceStage) || 0) >= 1 && (Number(inv.netAmount) || 0) + (Number(inv.vatAmount) || 0) > 0)
      .forEach((inv) => {
        const d = inv.invoiceDateShamsi || crs.periodShamsi || "";
        if (!inPeriod(d)) return;
        const cli = inv.clientId ? clientById.get(inv.clientId) : null;
        salesRows.push({
          side: "SALE",
          docNo: inv.invoiceNo || crs.courseCode || "",
          dateShamsi: d,
          partyName: inv.partyName || "",
          personType: cli?.personType || (inv.partyType === "ATTENDEE" ? "NATURAL" : "LEGAL"),
          nationalId: cli?.nid || inv.nationalId || "",
          economicCode: cli?.eco || "",
          postalCode: cli?.post || "",
          netAmount: Number(inv.netAmount) || 0,
          vatAmount: Number(inv.vatAmount) || 0,
          withholdingTax: 0,
          officialInvoice: true,
          vatCreditEligible: false
        });
      });
  });

  statements
    .filter((st) => st.status === "APPROVED")
    .forEach((st) => {
      const d = st.approvedDateShamsi || st.statementDateShamsi || "";
      if (!inPeriod(d)) return;
      const cnt = contractById.get(st.contractId);
      const cli = clientById.get(st.clientId || cnt?.clientId || "");
      const whTax = Math.max(0, Number(st.taxDeduction) || 0);
      totalWithholdingAsset1450 += whTax;
      salesRows.push({
        side: "CONTRACTING",
        docNo: st.statementCode || `PS-${st.statementNo || 1}`,
        dateShamsi: d,
        partyName: st.clientName || cnt?.clientName || "",
        personType: cli?.personType || "LEGAL",
        nationalId: cli?.nid || "",
        economicCode: cli?.eco || "",
        postalCode: cli?.post || "",
        netAmount: Math.max(0, (Number(st.grossAmount) || 0) + (Number(st.adjustmentAmount) || 0)),
        vatAmount: Math.max(0, Number(st.vatAmount) || 0),
        withholdingTax: whTax,
        officialInvoice: true,
        vatCreditEligible: false
      });
    });

  const purchaseRows = (purchases || [])
    .filter((p) => inPeriod(p.dateShamsi || ""))
    .map((p) => {
      const sup = supplierById.get(p.supplierId);
      const isOfficial = p.officialInvoice === true;
      return {
        side: "PURCHASE",
        docNo: p.invoiceNo || p.id || "",
        dateShamsi: p.dateShamsi || "",
        partyName: p.supplierName || sup?.name || "",
        personType: sup?.personType || "LEGAL",
        nationalId: sup?.nid || "",
        economicCode: sup?.eco || "",
        postalCode: sup?.post || "",
        netAmount: Number(p.amount) || 0,
        vatAmount: Number(p.vatAmount) || 0,
        withholdingTax: Number(p.withholdingTaxAmount) || 0,
        officialInvoice: isOfficial,
        vatCreditEligible: p.vatCreditEligible === true && isOfficial
      };
    });

  const totalSalesNet = salesRows.reduce((s, r) => s + r.netAmount, 0);
  const totalSalesVat = salesRows.reduce((s, r) => s + r.vatAmount, 0);
  const totalPurchasesNet = purchaseRows.reduce((s, r) => s + r.netAmount, 0);
  const totalInputVatCredit = purchaseRows.filter((r) => r.vatCreditEligible).reduce((s, r) => s + r.vatAmount, 0);
  const totalWithholdingPayable2320 = purchaseRows.reduce((s, r) => s + r.withholdingTax, 0);

  return {
    year: Number(year),
    quarter: Number(quarter),
    salesRows,
    purchaseRows,
    totalSalesNet,
    totalSalesVat,
    totalPurchasesNet,
    totalInputVatCredit,
    netVatPayable: totalSalesVat - totalInputVatCredit,
    totalWithholdingAsset1450,
    totalWithholdingPayable2320
  };
}

// ==================== TAMIN (SSO) & SALARY TAX EXPORTS ====================

export function buildSsoMonthlyRows(run, staffList = [], contracts = [], fiscalConfig = DEFAULT_FISCAL_CONFIG) {
  const staffById = new Map((staffList || []).map((s) => [s.id, s]));
  const contractById = new Map((contracts || []).map((c) => [c.id, c]));
  return (run?.slips || [])
    .filter((s) => s.insured !== false && (Number(s.workedDays) || 0) > 0)
    .map((s) => {
      const st = staffById.get(s.staffId);
      const cnt = contractById.get(s.contractId || run.defaultContractId);
      const workshopCode = cnt?.ssoWorkshopCode || fiscalConfig?.ssoWorkshopCode || "";
      const contractRow = cnt?.ssoContractRowCode || "";
      const workedDays = Number(s.workedDays) || 0;
      const baseSalary = Number(s.baseSalary) || 0;
      const dailyWage = workedDays > 0 ? Math.round(baseSalary / workedDays) : 0;
      const benefitsInsurable =
        (Number(s.housingAllowance) || 0) +
        (Number(s.foodAllowance) || 0) +
        (Number(s.maritalAllowance) || 0) +
        (Number(s.overtimePay) || 0);
      const insurableWage = Number(s.insurableWage) || 0;
      const empRate = Number(fiscalConfig?.ssoEmployerRate ?? 0.2);
      const unempRate = Number(fiscalConfig?.ssoUnemploymentRate ?? 0.03);
      const employerShare20 = Number(s.employerBaseIns) > 0 ? Number(s.employerBaseIns) : Math.round(insurableWage * empRate);
      const unemploymentShare3 =
        Number(s.employerUnempIns) > 0 ? Number(s.employerUnempIns) : Math.round(insurableWage * unempRate);
      const employeeShare7 = Number(s.employeeInsurance) || 0;
      return {
        workshopCode,
        contractRow,
        year: Number(run.yearShamsi) || 1405,
        month: Number(run.monthShamsi) || 1,
        personnelCode: s.personnelCode || st?.personnelCode || "",
        insuranceNo: st?.insuranceNo || "",
        fullName: s.staffName || st?.name || "",
        fatherName: st?.fatherName || "",
        nationalId: st?.nid || "",
        birthCertNo: st?.birthCertNo || "",
        issuanceCity: st?.issuanceCity || "",
        birthDateShamsi: st?.birthDateShamsi || "",
        hireDateShamsi: st?.hireDateShamsi || "",
        endDateShamsi: st?.endDateShamsi || "",
        gender: String(st?.gender || "").toUpperCase() === "FEMALE" ? "زن" : "مرد",
        nationality: st?.nationality || "ایرانی",
        jobCode: st?.ssoJobCode || "",
        jobTitle: st?.ssoJobTitle || "",
        workedDays,
        dailyWage,
        monthlySalary: baseSalary,
        benefitsInsurable,
        totalInsurableWage: insurableWage,
        employeeShare7,
        employerShare20,
        unemploymentShare3,
        totalShare30: employeeShare7 + employerShare20 + unemploymentShare3
      };
    });
}

const EMP_TYPE_LABELS = {
  FULL_TIME: "تمام‌وقت / رسمی",
  PART_TIME: "پاره‌وقت",
  CONTRACT: "قراردادی"
};

export function buildSalaryTaxMonthlyRows(run, staffList = []) {
  const staffById = new Map((staffList || []).map((s) => [s.id, s]));
  return (run?.slips || []).map((s) => {
    const st = staffById.get(s.staffId);
    const sanavatPay = Number(s.sanavatPay) || 0;
    const eidiPay = Number(s.eidiPay) || 0;
    const eidiTax = Number(s.eidiTax) || 0;
    const taxDeduction = Number(s.taxDeduction) || 0;
    const taxableRegularSalary = Math.max(
      0,
      (Number(s.grossPay) || 0) -
        sanavatPay -
        eidiPay -
        (Number(s.settledCommissionPay) || 0) -
        (Number(s.employeeInsurance) || 0)
    );
    const allowancesAndOvertime =
      (Number(s.housingAllowance) || 0) +
      (Number(s.foodAllowance) || 0) +
      (Number(s.childAllowance) || 0) +
      (Number(s.maritalAllowance) || 0) +
      (Number(s.overtimePay) || 0) +
      (Number(s.missionPay) || 0);
    return {
      year: Number(run.yearShamsi) || 1405,
      month: Number(run.monthShamsi) || 1,
      nationalId: st?.nid || "",
      fullName: s.staffName || st?.name || "",
      employmentType: EMP_TYPE_LABELS[st?.employmentType] || "قراردادی",
      baseSalary: Number(s.baseSalary) || 0,
      allowancesAndOvertime,
      sanavatExempt: sanavatPay,
      eidiPay,
      eidiTax,
      taxableRegularSalary,
      regularSalaryTax: taxDeduction,
      totalTax: taxDeduction + eidiTax,
      bankAccount: s.bankAccount || st?.bankAccount || "",
      netPayable: Number(s.netPayable) || 0
    };
  });
}

// ==================== MULTI-COLUMN TRIAL BALANCE & PARTY SUB-LEDGERS ====================

export function computeMultiColumnTrialBalance(journals = [], fromDateShamsi = "", toDateShamsi = "") {
  const cleanFrom = toLatinDigits(String(fromDateShamsi || "")).trim();
  const cleanTo = toLatinDigits(String(toDateShamsi || "")).trim();

  const openD = new Map();
  const openC = new Map();
  const turnD = new Map();
  const turnC = new Map();

  for (const j of journals || []) {
    if (j.voided) continue;
    const jDate = toLatinDigits(String(j.dateShamsi || "")).trim();
    if (cleanTo && jDate > cleanTo) continue;
    const isOpening = cleanFrom && jDate < cleanFrom;
    for (const l of j.lines || []) {
      const code = l.accountCode;
      if (!code) continue;
      const d = Number(l.debit) || 0;
      const c = Number(l.credit) || 0;
      if (isOpening) {
        openD.set(code, (openD.get(code) || 0) + d);
        openC.set(code, (openC.get(code) || 0) + c);
      } else {
        turnD.set(code, (turnD.get(code) || 0) + d);
        turnC.set(code, (turnC.get(code) || 0) + c);
      }
    }
  }

  const allCodes = Array.from(
    new Set([...CHART_OF_ACCOUNTS.map((a) => a.code), ...openD.keys(), ...openC.keys(), ...turnD.keys(), ...turnC.keys()])
  ).sort();

  return allCodes
    .map((code) => {
      const openingDebit = openD.get(code) || 0;
      const openingCredit = openC.get(code) || 0;
      const turnoverDebit = turnD.get(code) || 0;
      const turnoverCredit = turnC.get(code) || 0;
      const totalDebit = openingDebit + turnoverDebit;
      const totalCredit = openingCredit + turnoverCredit;
      if (totalDebit === 0 && totalCredit === 0) return null;
      const diff = totalDebit - totalCredit;
      return {
        code,
        name: resolveAccountName(code),
        nature: resolveAccountNature(code),
        openingDebit,
        openingCredit,
        turnoverDebit,
        turnoverCredit,
        totalDebit,
        totalCredit,
        endingDebit: diff > 0 ? diff : 0,
        endingCredit: diff < 0 ? -diff : 0
      };
    })
    .filter(Boolean);
}

export function computePartySubLedgers({
  cases = [],
  courses = [],
  contracts = [],
  progressStatements = [],
  statementsByContract = {},
  clients = [],
  suppliers = [],
  purchases = [],
  subcontractStatements = [],
  staff = [],
  pettyCash = [],
  payrollRuns = [],
  staffLoans = []
} = {}) {
  const rows = [];
  const statements = flattenStatements(progressStatements, statementsByContract);

  // 1. Clients
  (clients || []).forEach((cli) => {
    let debit = 0;
    let credit = 0;
    (cases || [])
      .filter((c) => c.clientId === cli.id && (Number(c.stage) || 0) >= 1)
      .forEach((c) => {
        debit += (Number(c.netAmount) || 0) + (Number(c.vatAmount) || 0);
        credit += Number(c.paidAmount) || 0;
      });
    (courses || []).forEach((crs) => {
      getCourseInvoices(crs)
        .filter((inv) => inv.clientId === cli.id && (Number(inv.invoiceStage) || 0) >= 1)
        .forEach((inv) => {
          debit += (Number(inv.netAmount) || 0) + (Number(inv.vatAmount) || 0);
          credit += Number(inv.paidAmount) || 0;
        });
    });
    const cntIds = new Set((contracts || []).filter((c) => c.clientId === cli.id).map((c) => c.id));
    statements
      .filter((st) => (st.clientId === cli.id || cntIds.has(st.contractId)) && st.status === "APPROVED")
      .forEach((st) => {
        debit += Number(st.netPayable) || 0;
        credit += Number(st.paidAmount) || 0;
      });

    if (debit > 0 || credit > 0) {
      const netBalance = debit - credit;
      rows.push({
        partyType: "CLIENT",
        partyId: cli.id,
        partyName: cli.name || "",
        nationalOrEcoCode: cli.nid || cli.eco || "",
        totalDebit: debit,
        totalCredit: credit,
        netBalance,
        balanceLabelFa:
          Math.abs(netBalance) < 1 ? "تسویه" : netBalance > 0 ? "بدهکار (طلب ما)" : "بستانکار (پیش‌دریافت)"
      });
    }
  });

  // 2. Suppliers & Subcontractors
  (suppliers || []).forEach((sup) => {
    let debit = 0;
    let credit = 0;
    (purchases || [])
      .filter((p) => p.supplierId === sup.id)
      .forEach((p) => {
        credit += Math.max(0, (Number(p.amount) || 0) + (Number(p.vatAmount) || 0) - (Number(p.withholdingTaxAmount) || 0));
        debit += Number(p.paidAmount) || 0;
      });
    (subcontractStatements || [])
      .filter((sbs) => sbs.supplierId === sup.id)
      .forEach((sbs) => {
        credit += Number(sbs.netPayable) || 0;
        debit += Number(sbs.paidAmount) || 0;
      });

    if (debit > 0 || credit > 0) {
      const netBalance = debit - credit;
      rows.push({
        partyType: "SUPPLIER",
        partyId: sup.id,
        partyName: sup.name || "",
        nationalOrEcoCode: sup.nid || sup.eco || "",
        totalDebit: debit,
        totalCredit: credit,
        netBalance,
        balanceLabelFa:
          Math.abs(netBalance) < 1 ? "تسویه" : netBalance < 0 ? "بستانکار (بدهی ما)" : "بدهکار (پیش‌پرداخت)"
      });
    }
  });

  // 3. Staff
  const finalizedRuns = (payrollRuns || []).filter((r) => r.status === "FINALIZED");
  (staff || []).forEach((st) => {
    const loanRemain = (staffLoans || [])
      .filter((l) => l.staffId === st.id && l.status !== "SETTLED" && (Number(l.remainingAmount) || 0) > 0.5)
      .reduce((s, l) => s + (Number(l.remainingAmount) || 0), 0);
    const adv = (pettyCash || [])
      .filter((tx) => tx.staffId === st.id && tx.approved && tx.txType === "ADVANCE")
      .reduce((s, tx) => s + (Number(tx.amount) || 0), 0);
    const expSet = (pettyCash || [])
      .filter((tx) => tx.staffId === st.id && tx.approved && tx.txType !== "ADVANCE")
      .reduce((s, tx) => s + (Number(tx.amount) || 0), 0);
    const pettyRemain = adv - expSet;

    const earnedComm =
      (cases || []).filter((c) => c.expertId === st.id).reduce((s, c) => s + (Number(c.commissionAmount) || 0), 0) +
      (courses || []).filter((c) => c.instructorId === st.id).reduce((s, c) => s + (Number(c.instructorFee) || 0), 0);
    const settledInPayroll = finalizedRuns
      .flatMap((r) => r.slips || [])
      .filter((sl) => sl.staffId === st.id)
      .reduce((s, sl) => s + (Number(sl.settledCommissionPay) || 0), 0);
    const unpaidComm = Math.max(0, earnedComm - settledInPayroll);

    const debit = loanRemain + Math.max(0, pettyRemain);
    const credit = unpaidComm + Math.max(0, -pettyRemain);
    if (debit > 0 || credit > 0) {
      const netBalance = debit - credit;
      rows.push({
        partyType: "STAFF",
        partyId: st.id,
        partyName: st.name || "",
        nationalOrEcoCode: st.nid || st.personnelCode || "",
        totalDebit: debit,
        totalCredit: credit,
        netBalance,
        balanceLabelFa:
          Math.abs(netBalance) < 1
            ? "تسویه"
            : netBalance > 0
            ? "بدهکار (وام/تنخواه)"
            : "بستانکار (بستانکاری کارمزد)"
      });
    }
  });

  return rows;
}

// ==================== BANK CSV IMPORT & RECONCILIATION ====================

function parseAmountCell(raw) {
  const clean = toLatinDigits(String(raw || ""))
    .replace(/[,٬،\s]/g, "")
    .replace(/ریال|تومان/gi, "");
  const n = parseFloat(clean);
  return Number.isFinite(n) ? Math.max(0, n) : 0;
}

export function parseBankStatementCsv(rawCsv = "") {
  const lines = String(rawCsv || "")
    .split(/\r?\n/)
    .map((l) => l.replace(/^\uFEFF/, "").trim())
    .filter(Boolean);
  if (lines.length === 0) return [];
  const first = lines[0];
  const delim = first.includes("\t") ? "\t" : first.includes(";") ? ";" : ",";
  const firstCells = first.split(delim).map((c) => c.trim().replace(/^"|"$/g, ""));
  const hasHeader = firstCells.some(
    (c) =>
      c.includes("تاریخ") ||
      c.includes("شرح") ||
      c.includes("بدهکار") ||
      c.includes("بستانکار") ||
      c.includes("واریز") ||
      c.includes("برداشت") ||
      c.toLowerCase().includes("date")
  );

  let dateCol = 0;
  let descCol = 1;
  let refCol = 2;
  let debitCol = 3;
  let creditCol = 4;
  if (hasHeader) {
    firstCells.forEach((hRaw, idx) => {
      const h = hRaw.toLowerCase();
      if (h.includes("تاریخ") || h.includes("date")) dateCol = idx;
      else if (h.includes("شرح") || h.includes("desc")) descCol = idx;
      else if (h.includes("ارجاع") || h.includes("پیگیری") || h.includes("سند") || h.includes("ref")) refCol = idx;
      else if (h.includes("بدهکار") || h.includes("برداشت") || h.includes("debit")) debitCol = idx;
      else if (h.includes("بستانکار") || h.includes("واریز") || h.includes("credit")) creditCol = idx;
    });
  }

  const startIdx = hasHeader ? 1 : 0;
  const rows = [];
  for (let i = startIdx; i < lines.length; i++) {
    const cols = lines[i].split(delim).map((c) => c.trim().replace(/^"|"$/g, ""));
    const dAmt = parseAmountCell(cols[debitCol] || "");
    const cAmt = parseAmountCell(cols[creditCol] || "");
    if (dAmt <= 0 && cAmt <= 0) continue;
    rows.push({
      rowIndex: i - startIdx + 1,
      dateShamsi: toLatinDigits(cols[dateCol] || ""),
      description: cols[descCol] || "",
      refNo: cols[refCol] || "",
      debit: dAmt,
      credit: cAmt
    });
  }
  return rows;
}

export function matchBankStatementRows(rows = [], journals = [], bankAccountCode = "110") {
  const activeJournals = (journals || []).filter((j) => !j.voided);
  const usedJournalIds = new Set();
  const targetCode = String(bankAccountCode || "").trim();

  return (rows || []).map((br) => {
    const match = activeJournals.find((j) => {
      if (usedJournalIds.has(j.id)) return false;
      const dateOk = !br.dateShamsi || toLatinDigits(j.dateShamsi || "") === toLatinDigits(br.dateShamsi);
      if (!dateOk) return false;
      return (j.lines || []).some((l) => {
        const acctMatch = !targetCode
          ? isBankAccountCode(l.accountCode)
          : l.accountCode === targetCode || (targetCode === "110" && isBankAccountCode(l.accountCode));
        const ld = Number(l.debit) || 0;
        const lc = Number(l.credit) || 0;
        return acctMatch && ((br.credit > 0 && Math.abs(ld - br.credit) < 10) || (br.debit > 0 && Math.abs(lc - br.debit) < 10));
      });
    });
    if (match) {
      usedJournalIds.add(match.id);
      return {
        bankRow: br,
        matchedJournalId: match.id,
        matchedEntryNo: match.entryNo || 0,
        matchedMemo: match.memo || "",
        status: "MATCHED"
      };
    }
    return {
      bankRow: br,
      matchedJournalId: "",
      matchedEntryNo: 0,
      matchedMemo: "",
      status: "UNMATCHED"
    };
  });
}

// ==================== ANNUAL CORPORATE TAX DOSSIER & VALIDATION ====================

export function computeAnnualTaxDossier(fiscalYear, journals = [], fiscalConfig = DEFAULT_FISCAL_CONFIG) {
  const yearStr = String(fiscalYear || 1405);
  const yearJournals = (journals || []).filter(
    (j) => !j.voided && !j.closingEntry && toLatinDigits(String(j.dateShamsi || "")).startsWith(yearStr)
  );

  const netForCode = (code) => {
    const nat = resolveAccountNature(code);
    return yearJournals.reduce((sum, j) => {
      return (
        sum +
        (j.lines || [])
          .filter((l) => l.accountCode === code)
          .reduce((ls, l) => {
            const d = Number(l.debit) || 0;
            const c = Number(l.credit) || 0;
            return ls + (nat === "ASSET" || nat === "EXPENSE" ? d - c : c - d);
          }, 0)
      );
    }, 0);
  };

  const operatingRevenue = yearJournals.reduce(
    (s, j) =>
      s +
      (j.lines || [])
        .filter((l) => resolveAccountNature(l.accountCode) === "REVENUE")
        .reduce((ls, l) => ls + (Number(l.credit) || 0) - (Number(l.debit) || 0), 0),
    0
  );
  const allExp = yearJournals.reduce(
    (s, j) =>
      s +
      (j.lines || [])
        .filter((l) => resolveAccountNature(l.accountCode) === "EXPENSE")
        .reduce((ls, l) => ls + (Number(l.debit) || 0) - (Number(l.credit) || 0), 0),
    0
  );

  const disallowedPenalties = Math.max(0, netForCode("5350"));
  const depreciationExpense = Math.max(0, netForCode("5700"));
  const totalDeductibleExpenses = Math.max(0, allExp - disallowedPenalties);
  const accountingProfit = operatingRevenue - allExp;
  const taxableProfit = Math.max(0, operatingRevenue - totalDeductibleExpenses);
  const corpRate = Number(fiscalConfig?.corporateTaxRate ?? 0.25);
  const statutoryTax25 = Math.round(taxableProfit * corpRate);
  const prepaidWithholdingTax1450 = Math.max(0, netForCode("1450"));
  const netCorporateTaxPayable = Math.max(0, statutoryTax25 - prepaidWithholdingTax1450);

  const vatOutputSales = Math.max(0, netForCode("2300"));
  const vatInputCredit = Math.max(0, netForCode("1400"));

  return {
    fiscalYear: Number(fiscalYear) || 1405,
    operatingRevenue,
    totalDeductibleExpenses,
    depreciationExpense,
    disallowedPenalties,
    accountingProfit,
    taxableProfit,
    statutoryTax25,
    prepaidWithholdingTax1450,
    netCorporateTaxPayable,
    vatOutputSales,
    vatInputCredit,
    netVatPayable: vatOutputSales - vatInputCredit,
    salaryTaxTotal: Math.max(0, netForCode("2310")),
    ssoTotal30: Math.max(0, netForCode("2410")),
    withholdingTax104Total: Math.max(0, netForCode("2320"))
  };
}

export function validateTaxCompliance({
  clients = [],
  suppliers = [],
  cases = [],
  purchases = [],
  staff = [],
  payrollRuns = [],
  journals = [],
  moadianRows = []
} = {}) {
  const issues = [];

  // 1. Unbalanced active journals
  (journals || [])
    .filter((j) => !j.voided)
    .forEach((j) => {
      const d = (j.lines || []).reduce((s, l) => s + (Number(l.debit) || 0), 0);
      const c = (j.lines || []).reduce((s, l) => s + (Number(l.credit) || 0), 0);
      if (Math.abs(d - c) >= 1) {
        issues.push({
          severity: "ERROR",
          module: "دفتر روزنامه",
          title: `عدم تراز سند #${j.entryNo || "-"}`,
          detail: `اختلاف بدهکار و بستانکار در تاریخ ${j.dateShamsi || ""}: ${Math.round(Math.abs(d - c)).toLocaleString("en-US")} ریال`
        });
      }
    });

  // 2. Legal clients with VAT invoices missing nid/eco/post
  const clientById = new Map((clients || []).map((c) => [c.id, c]));
  const seenClientIds = new Set();
  (cases || [])
    .filter((c) => (Number(c.stage) || 0) >= 1 && (Number(c.vatAmount) || 0) > 0)
    .forEach((c) => {
      const cli = clientById.get(c.clientId);
      if (!cli || seenClientIds.has(cli.id)) return;
      seenClientIds.add(cli.id);
      const missing = [];
      if (!cli.nid) missing.push("شناسه/کد ملی");
      if (!cli.eco) missing.push("کد اقتصادی");
      if (!cli.post) missing.push("کد پستی");
      if (missing.length > 0) {
        issues.push({
          severity: "WARNING",
          module: "مودیان و فصلی ۱۶۹",
          title: `نقص هویت مالیاتی کارفرما: ${cli.name}`,
          detail: `موارد خالی: ${missing.join("، ")}`
        });
      }
    });

  // 3. Moadian service IDs
  const missingServiceRows = (moadianRows || []).filter((r) => !String(r.itemCode || "").trim()).length;
  if (missingServiceRows > 0) {
    issues.push({
      severity: "WARNING",
      module: "سامانه مودیان",
      title: `${missingServiceRows} ردیف فاکتور بدون شناسه خدمت ۱۳ رقمی`,
      detail: "برای ارسال بی‌خطا به سامانه مودیان، شناسه خدمت استاندارد را در قالب خدمت یا آیتم فاکتور وارد کنید."
    });
  }

  // 4. Unofficial purchases claiming VAT credit
  (purchases || [])
    .filter((p) => p.officialInvoice !== true && (Number(p.vatAmount) || 0) > 0)
    .forEach((p) => {
      issues.push({
        severity: "ERROR",
        module: "ارزش افزوده خرید",
        title: `ثبت مالیات ارزش افزوده روی خرید غیررسمی (${p.supplierName || "-"})`,
        detail: `فاکتور شماره ${p.invoiceNo || p.dateShamsi || ""} رسمی نیست و اعتبار مالیات ارزش افزوده آن در ممیزی رد می‌شود.`
      });
    });

  // 5. Suppliers missing Tax IDs on VAT purchases
  const supplierById = new Map((suppliers || []).map((s) => [s.id, s]));
  const seenSupplierIds = new Set();
  (purchases || [])
    .filter((p) => p.officialInvoice === true)
    .forEach((p) => {
      const sup = supplierById.get(p.supplierId);
      if (!sup || seenSupplierIds.has(sup.id)) return;
      seenSupplierIds.add(sup.id);
      if (!sup.nid && !sup.eco) {
        issues.push({
          severity: "WARNING",
          module: "فصلی ۱۶۹ خرید",
          title: `نقص شناسه ملی/کد اقتصادی تأمین‌کننده: ${sup.name}`,
          detail: "برای گزارش خرید فصلی ماده ۱۶۹ ثبت شناسه ملی یا کد اقتصادی الزامی است."
        });
      }
    });

  // 6. Insured payroll staff missing insuranceNo, nid or job code
  const staffById = new Map((staff || []).map((s) => [s.id, s]));
  const seenStaffIds = new Set();
  (payrollRuns || [])
    .flatMap((r) => r.slips || [])
    .filter((sl) => sl.insured !== false)
    .forEach((sl) => {
      const st = staffById.get(sl.staffId);
      if (!st || seenStaffIds.has(st.id)) return;
      seenStaffIds.add(st.id);
      const missing = [];
      if (!st.nid) missing.push("کد ملی");
      if (!st.insuranceNo) missing.push("شماره بیمه");
      if (!st.ssoJobCode) missing.push("کد شغل تامین اجتماعی");
      if (missing.length > 0) {
        issues.push({
          severity: "WARNING",
          module: "بیمه تامین اجتماعی",
          title: `نقص پرونده بیمه‌ای پرسنل: ${st.name}`,
          detail: `موارد مورد نیاز دیسکت بیمه: ${missing.join("، ")}`
        });
      }
    });

  return issues;
}

// ==================== CSV & EXCEL SPREADSHEET EXPORTERS ====================

function csvCell(raw) {
  const clean = String(raw ?? "").replace(/\r\n/g, " ").replace(/[\n\r]/g, " ");
  if (clean.includes(",") || clean.includes('"') || clean.includes(";") || clean.includes("\t")) {
    return `"${clean.replace(/"/g, '""')}"`;
  }
  return clean;
}

function toUtf8BomCsv(headers, rows) {
  const lines = [headers.map(csvCell).join(",")];
  for (const row of rows) {
    lines.push(row.map(csvCell).join(","));
  }
  return `\uFEFF${lines.join("\r\n")}\r\n`;
}

function fmtAmt(v) {
  return String(Math.round(Number(v) || 0));
}

export function moadianHeaders() {
  return [
    "نوع صورتحساب",
    "الگوی صورتحساب",
    "موضوع صورتحساب",
    "روش تسویه",
    "شماره فاکتور داخلی",
    "تاریخ صدور (شمسی)",
    "کد رهگیری مالیاتی (TaxID)",
    "شماره مرجع (RefTaxID)",
    "نام خریدار",
    "نوع شخص (حقیقی/حقوقی)",
    "کد / شناسه ملی خریدار",
    "کد اقتصادی خریدار",
    "کد پستی خریدار",
    "شناسه ۱۳ رقمی کالا/خدمت",
    "شرح کالا یا خدمت",
    "تعداد",
    "واحد",
    "مبلغ واحد (ریال)",
    "تخفیف (ریال)",
    "مبلغ پس از تخفیف (ریال)",
    "نرخ مالیات ارزش افزوده (٪)",
    "مبلغ مالیات ارزش افزوده (ریال)",
    "مبلغ کل صورتحساب (ریال)"
  ];
}

export function moadianRowCells(r) {
  return [
    String(r.invoiceType ?? 1),
    String(r.invoicePattern ?? 1),
    String(r.subject ?? 1),
    String(r.settlementMethod ?? 1),
    String(r.invoiceNo || ""),
    String(r.dateShamsi || ""),
    String(r.taxId || ""),
    String(r.refTaxId || ""),
    String(r.buyerName || ""),
    r.buyerPersonType === "NATURAL" ? "1" : "2",
    String(r.buyerNationalId || ""),
    String(r.buyerEconomicCode || ""),
    String(r.buyerPostalCode || ""),
    String(r.itemCode || ""),
    String(r.itemDescription || ""),
    String(r.qty ?? 1),
    String(r.unit || ""),
    fmtAmt(r.unitPrice),
    fmtAmt(r.discount),
    fmtAmt(r.netAmount),
    fmtAmt(r.vatRate),
    fmtAmt(r.vatAmount),
    fmtAmt(r.totalAmount)
  ];
}

export function buildMoadianCsvString(rows = []) {
  return toUtf8BomCsv(moadianHeaders(), (rows || []).map(moadianRowCells));
}

export function buildQuarterly169CsvString(summary) {
  const headers = [
    "بخش (فروش/خرید/پیمانکاری)",
    "سال",
    "فصل",
    "شماره مدرک",
    "تاریخ",
    "نام طرف معامله",
    "نوع شخص",
    "شناسه / کد ملی",
    "کد اقتصادی",
    "کد پستی",
    "مبلغ خالص (ریال)",
    "مالیات ارزش افزوده (ریال)",
    "مالیات مکسوره/تکلیفی (ریال)",
    "فاکتور رسمی",
    "واجد اعتبار ارزش افزوده"
  ];
  const allRows = [...(summary?.salesRows || []), ...(summary?.purchaseRows || [])].map((r) => [
    r.side === "SALE" ? "فروش کالا و خدمات" : r.side === "CONTRACTING" ? "درآمد پیمانکاری" : "خرید کالا و خدمات",
    String(summary.year),
    String(summary.quarter),
    r.docNo || "",
    r.dateShamsi || "",
    r.partyName || "",
    r.personType === "NATURAL" ? "حقیقی" : "حقوقی",
    r.nationalId || "",
    r.economicCode || "",
    r.postalCode || "",
    fmtAmt(r.netAmount),
    fmtAmt(r.vatAmount),
    fmtAmt(r.withholdingTax),
    r.officialInvoice ? "بله" : "خیر",
    r.vatCreditEligible ? "بله" : "خیر"
  ]);
  return toUtf8BomCsv(headers, allRows);
}

export function buildTaminDskkarCsvString(run, rows = [], workspace = {}, fiscalConfig = DEFAULT_FISCAL_CONFIG) {
  const headers = [
    "DSW_ID (کد کارگاه)",
    "DSW_YY (سال)",
    "DSW_MM (ماه)",
    "DSW_LISTNO (شماره لیست)",
    "DSW_NAME (نام کارگاه)",
    "DSW_EMPLOYER (کارفرما/مدیرعامل)",
    "DSW_ADDRESS (نشانی)",
    "DSW_KIND (نرخ)",
    "DSW_PRATE (ردیف پیمان)",
    "DSW_TKOW (تعداد بیمه‌شدگان)",
    "DSW_TDAYS (جمع کارکرد)",
    "DSW_TROOZ (جمع مزد روزانه)",
    "DSW_TMAH (جمع مزد ماهانه)",
    "DSW_TMAZ (جمع مزایای مشمول)",
    "DSW_TMASH (جمع کل مشمول)",
    "DSW_TTOTL (جمع کل حقوق و مزایا)",
    "DSW_TBIME (بیمه سهم کارمند ۷٪)",
    "DSW_TKOSO (بیمه سهم کارفرما ۲۰٪)",
    "DSW_TBIKAR (بیمه بیکاری ۳٪)",
    "DSW_TSUM30 (جمع کل حق بیمه ۳۰٪)"
  ];
  const workshopCode = rows.find((r) => r.workshopCode)?.workshopCode || fiscalConfig?.ssoWorkshopCode || "";
  const rowCode = rows.find((r) => r.contractRow)?.contractRow || "";
  const totalInsurable = rows.reduce((s, r) => s + r.totalInsurableWage, 0);
  const line = [
    workshopCode,
    String(run?.yearShamsi || 1405),
    String(run?.monthShamsi || 1).padStart(2, "0"),
    "1",
    workspace?.name || "",
    workspace?.directorName || workspace?.name || "",
    workspace?.addr || "",
    "0",
    rowCode,
    String(rows.length),
    String(rows.reduce((s, r) => s + r.workedDays, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.dailyWage, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.monthlySalary, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.benefitsInsurable, 0)),
    fmtAmt(totalInsurable),
    fmtAmt(totalInsurable),
    fmtAmt(rows.reduce((s, r) => s + r.employeeShare7, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.employerShare20, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.unemploymentShare3, 0)),
    fmtAmt(rows.reduce((s, r) => s + r.totalShare30, 0))
  ];
  return toUtf8BomCsv(headers, [line]);
}

export function buildTaminDskworCsvString(rows = []) {
  const headers = [
    "DSW_ID (کد کارگاه)",
    "DSW_YY (سال)",
    "DSW_MM (ماه)",
    "DSW_LISTNO",
    "DSW_ID1 (شماره بیمه)",
    "DSW_FNAME (نام)",
    "DSW_LNAME (نام کامل)",
    "DSW_DNAME (نام پدر)",
    "DSW_IDNO (شماره شناسنامه)",
    "DSW_IDPLC (محل صدور)",
    "DSW_IDATE (تاریخ تولد)",
    "DSW_BDATE (تاریخ تولد شمسی)",
    "DSW_SEX (جنسیت)",
    "DSW_NAT (ملیت)",
    "DSW_OCP (عنوان شغل)",
    "DSW_SDATE (شروع کار)",
    "DSW_EDATE (ترک کار)",
    "DSW_DD (کارکرد روز)",
    "DSW_ROOZ (مزد روزانه)",
    "DSW_MAH (مزد ماهانه)",
    "DSW_MAZ (مزایای مشمول)",
    "DSW_MASH (جمع مشمول بیمه)",
    "DSW_TOTL (جمع حقوق)",
    "DSW_BIME (۷٪ کارمند)",
    "DSW_KARF (۲۰٪ کارفرما)",
    "DSW_BIKAR (۳٪ بیکاری)",
    "DSW_JOB (کد شغل)",
    "PER_NATCOD (کد ملی)"
  ];
  const data = (rows || []).map((r) => {
    const trimmed = String(r.fullName || "").trim();
    const spIdx = trimmed.indexOf(" ");
    const firstName = spIdx > 0 ? trimmed.slice(0, spIdx) : trimmed;
    const lastName = spIdx > 0 ? trimmed.slice(spIdx + 1).trim() || trimmed : trimmed;
    return [
      r.workshopCode || "",
      String(r.year || 1405),
      String(r.month || 1).padStart(2, "0"),
      "1",
      r.insuranceNo || "",
      firstName,
      lastName,
      r.fatherName || "",
      r.birthCertNo || "",
      r.issuanceCity || "",
      r.birthDateShamsi || "",
      r.birthDateShamsi || "",
      r.gender || "مرد",
      r.nationality || "ایرانی",
      r.jobTitle || "",
      r.hireDateShamsi || "",
      r.endDateShamsi || "",
      String(r.workedDays || 0),
      fmtAmt(r.dailyWage),
      fmtAmt(r.monthlySalary),
      fmtAmt(r.benefitsInsurable),
      fmtAmt(r.totalInsurableWage),
      fmtAmt(r.totalInsurableWage),
      fmtAmt(r.employeeShare7),
      fmtAmt(r.employerShare20),
      fmtAmt(r.unemploymentShare3),
      r.jobCode || "",
      r.nationalId || ""
    ];
  });
  return toUtf8BomCsv(headers, data);
}

const ROLE_LABELS_FALLBACK = {
  ADMIN: "مدیرعامل / ادمین",
  INSPECTOR: "کارشناس بازرسی",
  INSTRUCTOR: "مدرس ایمنی",
  ACCOUNTANT: "حسابدار",
  CONTRACT_MANAGER: "مدیر پیمان",
  SECRETARY: "منشی / دبیرخانه",
  WAREHOUSE: "اموال و انباردار"
};

export function buildSalaryTaxWpCsvString(run, staffList = []) {
  const staffById = new Map((staffList || []).map((s) => [s.id, s]));
  const headers = [
    "کد ملی / کد فراگیر",
    "نام و نام خانوادگی",
    "ملیت",
    "مدرک/عنوان شغلی",
    "کد پرسنلی",
    "نوع استخدام",
    "تاریخ شروع به کار",
    "شماره بیمه",
    "نام پدر"
  ];
  const data = (run?.slips || []).map((s) => {
    const st = staffById.get(s.staffId);
    return [
      st?.nid || "",
      s.staffName || st?.name || "",
      st?.nationality || "IR",
      st?.ssoJobTitle || ROLE_LABELS_FALLBACK[st?.role] || "کارشناس",
      s.personnelCode || st?.personnelCode || "",
      EMP_TYPE_LABELS[st?.employmentType] || "قراردادی",
      st?.hireDateShamsi || "",
      st?.insuranceNo || "",
      st?.fatherName || ""
    ];
  });
  return toUtf8BomCsv(headers, data);
}

export function buildSalaryTaxWsCsvString(rows = []) {
  const headers = [
    "سال",
    "ماه",
    "کد ملی",
    "نام همکار",
    "نوع استخدام",
    "حقوق پایه (ریال)",
    "مزایا و اضافه‌کار (ریال)",
    "سنوات معاف (ریال)",
    "عیدی (ریال)",
    "مالیات عیدی ۱۰٪ (ریال)",
    "خالص مشمول مالیات حقوق (ریال)",
    "مالیات حقوق ماده ۸۵ (ریال)",
    "جمع کل مالیات (ریال)",
    "شماره حساب/شبا",
    "خالص پرداختی (ریال)"
  ];
  const data = (rows || []).map((r) => [
    String(r.year),
    String(r.month).padStart(2, "0"),
    r.nationalId || "",
    r.fullName || "",
    r.employmentType || "",
    fmtAmt(r.baseSalary),
    fmtAmt(r.allowancesAndOvertime),
    fmtAmt(r.sanavatExempt),
    fmtAmt(r.eidiPay),
    fmtAmt(r.eidiTax),
    fmtAmt(r.taxableRegularSalary),
    fmtAmt(r.regularSalaryTax),
    fmtAmt(r.totalTax),
    r.bankAccount || "",
    fmtAmt(r.netPayable)
  ]);
  return toUtf8BomCsv(headers, data);
}

export function buildTrialBalanceCsvString(rows = []) {
  const headers = [
    "کد حساب",
    "نام حساب",
    "ابتدای دوره بدهکار",
    "ابتدای دوره بستانکار",
    "گردش طی دوره بدهکار",
    "گردش طی دوره بستانکار",
    "جمع بدهکار",
    "جمع بستانکار",
    "مانده پایان دوره بدهکار",
    "مانده پایان دوره بستانکار"
  ];
  const data = (rows || []).map((r) => [
    r.code,
    r.name,
    fmtAmt(r.openingDebit),
    fmtAmt(r.openingCredit),
    fmtAmt(r.turnoverDebit),
    fmtAmt(r.turnoverCredit),
    fmtAmt(r.totalDebit),
    fmtAmt(r.totalCredit),
    fmtAmt(r.endingDebit),
    fmtAmt(r.endingCredit)
  ]);
  return toUtf8BomCsv(headers, data);
}

export function buildAnnualTaxDossierCsvString(summary) {
  const headers = [`ردیف اظهارنامه عملکرد سال ${summary.fiscalYear}`, "شرح سرفصل مالیاتی", "مبلغ (ریال)"];
  const rows = [
    ["۱", "درآمد عملیاتی ناخالص (بازرسی، آموزش، پیمانکاری)", fmtAmt(summary.operatingRevenue)],
    ["۲", "هزینه‌های قابل قبول مالیاتی (با احتساب استهلاک)", fmtAmt(summary.totalDeductibleExpenses)],
    ["۳", "هزینه استهلاک دارایی‌های ثابت (حساب ۵۷۰۰)", fmtAmt(summary.depreciationExpense)],
    ["۴", "هزینه‌های غیرقابل قبول / جرائم برگشتی (حساب ۵۳۵۰)", fmtAmt(summary.disallowedPenalties)],
    ["۵", "سود (زیان) حسابداری", fmtAmt(summary.accountingProfit)],
    ["۶", "درآمد مشمول مالیات عملکرد", fmtAmt(summary.taxableProfit)],
    ["۷", "مالیات عملکرد قانونی (۲۵٪)", fmtAmt(summary.statutoryTax25)],
    ["۸", "کسر پیش‌پرداخت مالیات مکسوره نزد کارفرمایان (حساب ۱۴۵۰)", fmtAmt(summary.prepaidWithholdingTax1450)],
    ["۹", "مانده مالیات عملکرد پرداختنی سالانه", fmtAmt(summary.netCorporateTaxPayable)],
    ["۱۰", "جمع مالیات ارزش افزوده فروش (۲۳۰۰)", fmtAmt(summary.vatOutputSales)],
    ["۱۱", "جمع اعتبار ارزش افزوده خرید (۱۴۰۰)", fmtAmt(summary.vatInputCredit)],
    ["۱۲", "خالص مالیات ارزش افزوده پرداختنی/بستانکاری", fmtAmt(summary.netVatPayable)],
    ["۱۳", "جمع مالیات حقوق سالانه (۲۳۱۰)", fmtAmt(summary.salaryTaxTotal)],
    ["۱۴", "جمع حق بیمه تأمین اجتماعی ۳۰٪ سالانه (۲۴۱۰)", fmtAmt(summary.ssoTotal30)],
    ["۱۵", "جمع مالیات تکلیفی کسرشده ماده ۱۰۴ (۲۳۲۰)", fmtAmt(summary.withholdingTax104Total)]
  ];
  return toUtf8BomCsv(headers, rows);
}

// ==================== BROWSER DOWNLOAD TRIGGERS ====================

export function downloadCsvFile(csvStr, filename) {
  if (typeof document === "undefined") return false;
  const blob = new Blob([csvStr], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  setTimeout(() => {
    a.remove();
    URL.revokeObjectURL(url);
  }, 500);
  return true;
}

function xmlEsc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

export function downloadMoadianExcelXml(rows = [], filename = "moadian.xls") {
  if (typeof document === "undefined") return false;
  const headers = moadianHeaders();
  const dataRows = (rows || []).map(moadianRowCells);
  const headerXml = `<Row>${headers.map((h) => `<Cell><Data ss:Type="String">${xmlEsc(h)}</Data></Cell>`).join("")}</Row>`;
  const bodyXml = dataRows
    .map(
      (r) =>
        `<Row>${r
          .map((cell, idx) => {
            const isNumericAmt = idx >= 17 && idx <= 22 && /^-?\d+(\.\d+)?$/.test(cell);
            return `<Cell><Data ss:Type="${isNumericAmt ? "Number" : "String"}">${xmlEsc(cell)}</Data></Cell>`;
          })
          .join("")}</Row>`
    )
    .join("\n");
  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Worksheet ss:Name="Moadian" ss:RightToLeft="1">
  <Table>${headerXml}${bodyXml}</Table>
 </Worksheet>
</Workbook>`;
  const blob = new Blob([`\uFEFF${xml}`], { type: "application/vnd.ms-excel;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  setTimeout(() => {
    a.remove();
    URL.revokeObjectURL(url);
  }, 500);
  return true;
}

export function buildTafziliStatementCsvString(partyName, partyTypeLabel, rows = []) {
  const headers = [
    "نام طرف حساب (تفصیلی)",
    "گروه شخص",
    "شماره سند",
    "تاریخ (شمسی)",
    "کد حساب",
    "نام حساب",
    "شرح سند / ردیف",
    "شماره مرجع",
    "بدهکار (ریال)",
    "بستانکار (ریال)",
    "مانده در گردش (ریال)",
    "تشخیص مانده"
  ];
  const data = (rows || []).map((r) => {
    const desc = [r.memo, r.lineDescription].filter(Boolean).filter((v, i, arr) => arr.indexOf(v) === i).join(" — ");
    const balStatus = Math.abs(r.runningBalance) < 1 ? "تسویه" : r.runningBalance > 0 ? "بدهکار" : "بستانکار";
    return [
      partyName || "",
      partyTypeLabel || "",
      String(r.entryNo || 0),
      r.dateShamsi || "",
      r.accountCode || "",
      r.accountName || "",
      desc,
      r.refNo || "",
      Math.round(Number(r.debit) || 0),
      Math.round(Number(r.credit) || 0),
      Math.round(Math.abs(Number(r.runningBalance) || 0)),
      balStatus
    ];
  });
  return toUtf8BomCsv(headers, data);
}


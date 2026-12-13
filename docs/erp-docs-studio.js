import {
  CERT_TEMPLATE_STYLES,
  COST_CENTERS,
  DOCUMENT_SEAL_SCOPES,
  MAX_REPORT_SIDEBAR_LOGOS,
  SEAL_ELEMENT_KEYS,
  buildCertificateVerifyUrl,
  computeFinancialStatements,
  defaultCertLayout,
  defaultSealConfigForScope,
  escHtml,
  evaluateTestItem,
  formatInspectionReportFooter,
  formatPlainNumber,
  formatRial,
  generateQrSvg,
  hasEnteredTestValue,
  isPrintableChecklistAnswer,
  moveReportSidebarLogo,
  normalizeChecklistAnswer,
  normalizeManualResult,
  normalizeReportSidebarLogos,
  parseCertLayout,
  parseNum,
  parseSealLayouts,
  resolveAccountName,
  resolveSealConfig,
  resolveUnifiedInspectionSlots,
  serializeSealLayouts,
  toPersianDigits,
  todayShamsi
} from "./erp-math.mjs";
import { resolveEffectiveService } from "./erp-templates.mjs";
import { renderStaticSignatureSvg } from "./erp-views.js";

// ==================== FILE IMAGE HELPERS (STAMP & SIGNATURES) ====================

export function fileToCompressedPngOrJpegBase64(file, { removeWhiteBg = false, maxDim = 640, maxChars = 235000 } = {}) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("خطا در خواندن فایل تصویر"));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("فایل انتخاب‌شده تصویر معتبر نیست"));
      img.onload = () => {
        let w = img.width;
        let h = img.height;
        if (w > maxDim || h > maxDim) {
          if (w >= h) {
            h = Math.max(1, Math.round((h * maxDim) / w));
            w = maxDim;
          } else {
            w = Math.max(1, Math.round((w * maxDim) / h));
            h = maxDim;
          }
        }
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, w, h);

        if (removeWhiteBg) {
          const imgData = ctx.getImageData(0, 0, w, h);
          const d = imgData.data;
          for (let i = 0; i < d.length; i += 4) {
            if (d[i] > 224 && d[i + 1] > 224 && d[i + 2] > 224) {
              d[i + 3] = 0;
            }
          }
          ctx.putImageData(imgData, 0, 0);
        }

        let dataUrl = removeWhiteBg ? canvas.toDataURL("image/png") : canvas.toDataURL("image/jpeg", 0.8);
        if (dataUrl.length > maxChars) {
          let scale = 0.75;
          while (dataUrl.length > maxChars && scale >= 0.25) {
            const c2 = document.createElement("canvas");
            c2.width = Math.max(60, Math.round(w * scale));
            c2.height = Math.max(60, Math.round(h * scale));
            c2.getContext("2d").drawImage(canvas, 0, 0, c2.width, c2.height);
            dataUrl = removeWhiteBg ? c2.toDataURL("image/png") : c2.toDataURL("image/jpeg", 0.68);
            scale -= 0.14;
          }
        }
        const base64 = dataUrl.includes(",") ? dataUrl.split(",")[1] : dataUrl;
        resolve({ base64, dataUrl });
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

function imgSrcFromBase64(b64) {
  if (!b64) return "";
  if (b64.startsWith("data:image")) return b64;
  return `data:image/png;base64,${b64}`;
}

function openStudioModal(title, bodyHtml, footerHtml = "", wide = true) {
  document.body.classList.remove("printing-cert-report", "printing-cert-fail", "printing-landscape-cert");
  document.body.classList.add("printing-modal");
  const backdrop = document.getElementById("modalBackdrop");
  const panel = backdrop.querySelector(".modal-panel");
  if (panel) panel.style.maxWidth = wide ? "980px" : "880px";
  document.getElementById("modalTitle").textContent = title;
  document.getElementById("modalBody").innerHTML = bodyHtml;
  document.getElementById("modalFooter").innerHTML = footerHtml;
  backdrop.classList.add("open");
}

function closeStudioModal() {
  document.body.classList.remove("printing-cert-report", "printing-cert-fail", "printing-landscape-cert");
  document.body.classList.remove("printing-modal");
  const backdrop = document.getElementById("modalBackdrop");
  const panel = backdrop.querySelector(".modal-panel");
  if (panel) panel.style.maxWidth = "";
  backdrop.classList.remove("open");
  document.getElementById("modalBody").innerHTML = "";
  document.getElementById("modalFooter").innerHTML = "";
}

// ==================== SHARED PRINTABLE SEAL FOOTER RENDERER ====================

function renderStrokeSvgTransparent(strokeStr, sigScale = 1.0) {
  if (!strokeStr || typeof strokeStr !== "string") return "";
  const s = Math.min(2.0, Math.max(0.45, Number(sigScale) || 1.0));
  const wPx = Math.round(108 * s);
  const hPx = Math.round(44 * s);
  if (strokeStr.startsWith("data:image")) {
    return `<img src="${escHtml(strokeStr)}" alt="signature" style="height:${hPx}px;width:auto;max-width:min(94%, ${wPx}px);max-height:100%;object-fit:contain;pointer-events:none;" />`;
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
  if (!paths.length) return "";
  return `<svg viewBox="0 0 200 80" width="${wPx}" height="${hPx}" style="width:${wPx}px;height:auto;max-width:94%;max-height:100%;background:transparent;pointer-events:none;">${paths.join("")}</svg>`;
}

function renderStampItemHtml(workspace, stampSpec, { interactive = false, selected = false, leftPct = null, topPct = null, baseSizePx = 88 } = {}) {
  if (!stampSpec || !stampSpec.visible) return "";
  const useImg = workspace?.useDigitalStampOnPdf !== false && workspace?.stampImageBase64;
  const sizePx = Math.round(baseSizePx * (stampSpec.scale || 1));
  const lp = leftPct !== null ? leftPct : (stampSpec.x * 100).toFixed(2);
  const tp = topPct !== null ? topPct : (stampSpec.y * 100).toFixed(2);
  const inner = useImg
    ? `<img src="${escHtml(imgSrcFromBase64(workspace.stampImageBase64))}" alt="stamp" style="width:${sizePx}px;height:${sizePx}px;object-fit:contain;opacity:0.92;pointer-events:none;" />`
    : `<div class="seal-stamp-fallback" style="width:${sizePx}px;height:${sizePx}px;font-size:${Math.max(8, Math.round(9 * (stampSpec.scale || 1)))}px;">
         <div>${escHtml(workspace?.name || "پرهام ایمن پرداز جنوب")}</div>
         ${workspace?.reg ? `<div style="font-size:0.75em;opacity:0.85;">ثبت: ${toPersianDigits(workspace.reg)}</div>` : ""}
       </div>`;
  return `
    <div class="seal-item ${interactive && selected ? "selected" : ""}"
         data-seal-key="COMPANY_STAMP"
         style="left:${lp}%;top:${tp}%;z-index:5;${interactive ? "" : "pointer-events:none;"}">
      ${inner}
    </div>
  `;
}

export function renderPrintableSealFooterHtml(workspace, scopeKey = "INVOICE", opts = {}) {
  const cfg = opts.overrideConfig || resolveSealConfig(workspace, scopeKey);
  const scopeMeta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === scopeKey) || DOCUMENT_SEAL_SCOPES[0];
  if (opts.isProforma && scopeMeta.showProformaOption && !cfg.showSealsOnProforma) {
    return `<div class="muted" style="text-align:center;padding:8px;border:1px dashed #cbd5e1;border-radius:8px;margin-top:12px;">پیش‌فاکتور بدون مهر و امضاء نهایی صادر شده است.</div>`;
  }

  const els = cfg.elements || {};
  const showInteractive = !!opts.interactive;
  const selectedKey = opts.selectedKey || "";
  const allowStamp = opts.allowStamp !== false;

  // Unified single-box dashed-divided footer for Technical Safety Certificates
  if (scopeKey === "INSPECTION_REPORT") {
    const slots = resolveUnifiedInspectionSlots(cfg, workspace, {
      ...opts,
      isEditorPreview: showInteractive
    });
    const boxScale = Math.min(1.65, Math.max(0.70, Number(cfg.unifiedBoxScale) || 1.0));
    const boxTopPx = 18;
    const boxMinH = Math.round(114 * boxScale);
    const stageMinH = Math.max(165, boxTopPx + boxMinH + 18);
    const stampSpec = els.COMPANY_STAMP;
    const drawStampHere = allowStamp &&
      workspace?.useDigitalStampOnPdf !== false &&
      stampSpec &&
      stampSpec.visible &&
      cfg.stampAttachment !== "CERTIFICATE";
    const stampTopPct = (((Number(stampSpec?.y) || 0.52) * 165) / stageMinH * 100).toFixed(2);
    const stampHtml = drawStampHere
      ? renderStampItemHtml(workspace, stampSpec, {
          interactive: showInteractive,
          selected: selectedKey === "COMPANY_STAMP",
          topPct: stampTopPct,
          baseSizePx: 74
        })
      : "";
    const colsHtml = slots.map((slot) => {
      const sScale = Math.min(2.0, Math.max(0.45, Number(slot.sigScale) || 1.0));
      const sigH = Math.round(42 * sScale);
      const sigW = Math.round(104 * sScale);
      let body = "";
      if (slot.strokeData) {
        body = renderStrokeSvgTransparent(slot.strokeData, sScale);
      } else if (slot.imageBase64) {
        body = `<img src="${escHtml(imgSrcFromBase64(slot.imageBase64))}" alt="sig" style="height:${sigH}px;width:auto;max-width:min(94%, ${sigW}px);max-height:100%;object-fit:contain;pointer-events:none;" />`;
      } else if (slot.isPreviewPlaceholder && showInteractive) {
        const phFont = (0.70 * Math.min(1.25, sScale)).toFixed(2);
        const phPadV = Math.max(2, Math.round(4 * sScale));
        const phPadH = Math.max(6, Math.round(10 * sScale));
        body = `<span style="border:1px dashed #94a3b8;color:#64748b;border-radius:6px;padding:${phPadV}px ${phPadH}px;font-size:${phFont}rem;">جایگاه امضا</span>`;
      }
      return `
        <div class="cert-unified-sig-col" data-slot-key="${slot.key}" style="min-height:${boxMinH}px;">
          <div class="cert-unified-sig-col-title">${escHtml(slot.title)}</div>
          <div class="cert-unified-sig-col-body" style="min-height:0;overflow:hidden;">${body}</div>
        </div>
      `;
    }).join("");

    return `
      <div class="cert-unified-sig-stage" id="${showInteractive ? "sealStudioStage" : ""}" style="min-height:${stageMinH}px;padding-top:${boxTopPx}px;">
        ${slots.length ? `<div class="cert-unified-sig-box" style="grid-template-columns:repeat(${slots.length}, minmax(0, 1fr));min-height:${boxMinH}px;">${colsHtml}</div>` : ""}
        ${stampHtml}
      </div>
    `;
  }

  const boxHalfW = els.THIRD_BOX?.visible ? 0.155 : 0.21;
  const boxPctW = Math.round(boxHalfW * 200);

  const renderBox = (key, fallbackTitle, strokeHtml = "") => {
    const spec = els[key];
    if (!spec || !spec.visible) return "";
    const label = spec.customText || fallbackTitle || "";
    const leftPct = (spec.x * 100).toFixed(2);
    const topPct = (spec.y * 100).toFixed(2);
    const wPct = (boxPctW * spec.scale).toFixed(1);
    const hPx = Math.round(86 * spec.scale);
    return `
      <div class="seal-item ${showInteractive && selectedKey === key ? "selected" : ""}"
           data-seal-key="${key}"
           style="left:${leftPct}%;top:${topPct}%;width:${wPct}%;z-index:1;">
        <div class="seal-box-card" style="width:100%;min-height:${hPx}px;font-size:0.74rem;">
          <div style="width:100%;border-bottom:1px dashed #cbd5e1;padding-bottom:3px;">${escHtml(label)}</div>
          <div class="seal-box-sig-body" style="flex:1;min-height:0;display:flex;align-items:center;justify-content:center;width:100%;overflow:hidden;">${strokeHtml}</div>
        </div>
      </div>
    `;
  };

  const cliSigScale = Math.min(2.0, Math.max(0.45, Number(els.CLIENT_BOX?.sigScale) || 1.0));
  const thirdSigScale = Math.min(2.0, Math.max(0.45, Number(els.THIRD_BOX?.sigScale) || 1.0));
  const clientSigHtml = opts.clientDigitalSigBase64
    ? `<img src="${escHtml(imgSrcFromBase64(opts.clientDigitalSigBase64))}" alt="client-sig" style="height:${Math.round(42 * cliSigScale)}px;width:auto;max-width:min(92%, ${Math.round(104 * cliSigScale)}px);max-height:100%;object-fit:contain;pointer-events:none;" />`
    : opts.clientSigStroke
      ? renderStrokeSvgTransparent(opts.clientSigStroke, cliSigScale)
      : "";
  const thirdSigHtml = opts.thirdStrokeData ? renderStrokeSvgTransparent(opts.thirdStrokeData, thirdSigScale) : "";

  // Stamp layer
  const stampSpec = els.COMPANY_STAMP;
  let stampHtml = "";
  if (allowStamp && stampSpec && stampSpec.visible) {
    stampHtml = renderStampItemHtml(workspace, stampSpec, {
      interactive: showInteractive,
      selected: selectedKey === "COMPANY_STAMP",
      baseSizePx: 92
    });
  }

  // Primary seller signature image / stroke
  const sellerSigSpec = els.SELLER_SIG_IMG;
  let sellerSigLayer = "";
  const allowSellerSig = opts.allowSellerSig !== false;
  if (allowSellerSig && sellerSigSpec && sellerSigSpec.visible) {
    let imgB64 = "";
    let stroke = "";
    const srcPref = cfg.sellerSigSource || "AUTO";
    if (srcPref === "EXPERT") {
      stroke = opts.expertSigStroke || "";
      imgB64 = workspace?.directorSignatureBase64 || "";
    } else if (srcPref === "TECH_DIRECTOR") {
      imgB64 = workspace?.techDirectorSignatureBase64 || workspace?.directorSignatureBase64 || "";
    } else if (srcPref === "DIRECTOR") {
      imgB64 = workspace?.directorSignatureBase64 || "";
    } else {
      imgB64 = workspace?.directorSignatureBase64 || "";
      if (!imgB64) stroke = opts.expertSigStroke || "";
    }
    const wPx = Math.round(110 * sellerSigSpec.scale);
    const hPx = Math.round(48 * sellerSigSpec.scale);
    let innerSig = "";
    if (imgB64 && srcPref !== "EXPERT") {
      innerSig = `<img src="${escHtml(imgSrcFromBase64(imgB64))}" alt="sig" style="height:${hPx}px;width:auto;max-width:${wPx}px;object-fit:contain;pointer-events:none;" />`;
    } else if (stroke) {
      innerSig = renderStrokeSvgTransparent(stroke, sellerSigSpec.scale);
    } else if (imgB64) {
      innerSig = `<img src="${escHtml(imgSrcFromBase64(imgB64))}" alt="sig" style="height:${hPx}px;width:auto;max-width:${wPx}px;object-fit:contain;pointer-events:none;" />`;
    } else if (showInteractive) {
      innerSig = `<div style="border:1px dashed #06398a;background:rgba(220,231,250,0.65);color:#06398a;border-radius:6px;padding:4px 8px;font-size:0.72rem;white-space:nowrap;">جایگاه امضای اول</div>`;
    }
    if (innerSig) {
      sellerSigLayer = `
        <div class="seal-item ${showInteractive && selectedKey === "SELLER_SIG_IMG" ? "selected" : ""}"
             data-seal-key="SELLER_SIG_IMG"
             style="left:${(sellerSigSpec.x * 100).toFixed(2)}%;top:${(sellerSigSpec.y * 100).toFixed(2)}%;z-index:3;">
          ${innerSig}
        </div>
      `;
    }
  }

  // Secondary / technical director signature
  const techSigSpec = els.TECH_SIG_IMG;
  let techSigLayer = "";
  if (techSigSpec && techSigSpec.visible) {
    const tImg = workspace?.techDirectorSignatureBase64 || "";
    const wPx = Math.round(100 * techSigSpec.scale);
    const hPx = Math.round(44 * techSigSpec.scale);
    const innerTech = tImg
      ? `<img src="${escHtml(imgSrcFromBase64(tImg))}" alt="tech-sig" style="height:${hPx}px;width:auto;max-width:${wPx}px;object-fit:contain;pointer-events:none;" />`
      : showInteractive
        ? `<div style="border:1px dashed #158017;background:rgba(220,252,231,0.7);color:#158017;border-radius:6px;padding:4px 8px;font-size:0.72rem;white-space:nowrap;">جایگاه امضای دوم / فنی</div>`
        : "";
    if (innerTech) {
      techSigLayer = `
        <div class="seal-item ${showInteractive && selectedKey === "TECH_SIG_IMG" ? "selected" : ""}"
             data-seal-key="TECH_SIG_IMG"
             style="left:${(techSigSpec.x * 100).toFixed(2)}%;top:${(techSigSpec.y * 100).toFixed(2)}%;z-index:3;">
          ${innerTech}
        </div>
      `;
    }
  }

  return `
    <div class="${showInteractive ? "seal-stage" : "print-footer-stage"}" id="${showInteractive ? "sealStudioStage" : ""}">
      ${renderBox("SELLER_BOX", opts.fallbackSellerTitle || scopeMeta.defaultSellerTitle)}
      ${renderBox("CLIENT_BOX", opts.fallbackClientTitle || scopeMeta.defaultClientTitle, clientSigHtml)}
      ${renderBox("THIRD_BOX", opts.fallbackThirdTitle || scopeMeta.defaultThirdTitle, thirdSigHtml)}
      ${stampHtml}
      ${sellerSigLayer}
      ${techSigLayer}
    </div>
  `;
}

// ==================== 9-SCOPE INTERACTIVE SEAL & SIGNATURE STUDIO MODAL ====================

export function showSealLayoutStudioModal(state, actions, initialScope = "INVOICE", onSaved = null, previewOpts = {}) {
  const { workspace, perm } = state;
  let allLayouts = parseSealLayouts(workspace?.invoiceLayoutJson || "");
  let activeScope = DOCUMENT_SEAL_SCOPES.some((s) => s.key === initialScope) ? initialScope : "INVOICE";
  let selectedKey = activeScope === "INSPECTION_REPORT" ? "COMPANY_STAMP" : "SELLER_BOX";

  const renderStudio = () => {
    const scopeMeta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === activeScope) || DOCUMENT_SEAL_SCOPES[0];
    const cfg = allLayouts[activeScope] || defaultSealConfigForScope(activeScope);
    const isUnifiedInspection = activeScope === "INSPECTION_REPORT";

    if (isUnifiedInspection) {
      const stampSpec = cfg.elements.COMPANY_STAMP || { x: 0.84, y: 0.52, scale: 0.95, visible: true };
      const attachCert = cfg.stampAttachment === "CERTIFICATE";
      const boxScale = Math.min(1.65, Math.max(0.70, Number(cfg.unifiedBoxScale) || 1.0));
      const studioTotalH = Math.max(260, Math.round(95 + 18 + 114 * boxScale + 24));
      const studioBoxH = Math.round(114 * boxScale);
      const slots = resolveUnifiedInspectionSlots(cfg, workspace, {
        ...previewOpts,
        isEditorPreview: true
      });
      const colsHtml = slots.map((slot) => {
        const sScale = Math.min(2.0, Math.max(0.45, Number(slot.sigScale) || 1.0));
        const sigH = Math.round(42 * sScale);
        const sigW = Math.round(104 * sScale);
        let body = "";
        if (slot.strokeData) body = renderStrokeSvgTransparent(slot.strokeData, sScale);
        else if (slot.imageBase64) body = `<img src="${escHtml(imgSrcFromBase64(slot.imageBase64))}" alt="sig" style="height:${sigH}px;width:auto;max-width:min(92%, ${sigW}px);max-height:100%;object-fit:contain;pointer-events:none;" />`;
        else {
          const phFont = (0.70 * Math.min(1.25, sScale)).toFixed(2);
          const phPadV = Math.max(2, Math.round(3 * sScale));
          const phPadH = Math.max(6, Math.round(8 * sScale));
          body = `<span style="border:1px dashed #94a3b8;color:#64748b;border-radius:6px;padding:${phPadV}px ${phPadH}px;font-size:${phFont}rem;">جایگاه امضا</span>`;
        }
        return `
          <div class="cert-unified-sig-col" data-slot-key="${slot.key}" style="min-height:${studioBoxH}px;padding:5px 6px;">
            <div class="cert-unified-sig-col-title" style="font-size:0.72rem;">${escHtml(slot.title)}</div>
            <div class="cert-unified-sig-col-body" style="min-height:0;overflow:hidden;">${body}</div>
          </div>
        `;
      }).join("");

      const certBandTopPct = ((6 / studioTotalH) * 100).toFixed(2);
      const certBandH = ((78 / studioTotalH) * 100).toFixed(2);
      const sigBandTopPct = ((95 / studioTotalH) * 100).toFixed(2);
      const sigBandBottomPct = ((16 / studioTotalH) * 100).toFixed(2);
      const computeStageTopPct = (attach, normY) => (attach
        ? ((6 + normY * 78) / studioTotalH) * 100
        : ((95 + normY * 165) / studioTotalH) * 100
      );
      const stageTopPct = computeStageTopPct(attachCert, stampSpec.y).toFixed(2);
      const stampHtml = stampSpec.visible
        ? renderStampItemHtml(workspace, stampSpec, {
            interactive: true,
            selected: true,
            leftPct: (stampSpec.x * 100).toFixed(2),
            topPct: stageTopPct,
            baseSizePx: 78
          })
        : "";

      const sellerSpec = cfg.elements.SELLER_BOX;
      const techSpec = cfg.elements.THIRD_BOX;
      const dirSpec = cfg.elements.SELLER_SIG_IMG;
      const clientSpec = cfg.elements.CLIENT_BOX;
      const inspSigScale = Math.min(2.0, Math.max(0.45, Number(sellerSpec.sigScale) || 1.0));
      const techSigScale = Math.min(2.0, Math.max(0.45, Number(techSpec.sigScale) || 1.0));
      const dirSigScale = Math.min(2.0, Math.max(0.45, Number(dirSpec.scale) || 1.0));
      const cliSigScale = Math.min(2.0, Math.max(0.45, Number(clientSpec.sigScale) || 1.0));

      openStudioModal(
        "طراح یکپارچه مهر و امضای گواهینامه بازرسی (۹ قالب)",
        `
          <div class="alert alert-blue" style="margin-bottom:10px;">
            در گواهینامه بازرسی، همه امضاهای واردشده در <strong>یک کادر یکپارچه با جداکننده خط‌چین</strong> قرار می‌گیرند. اندازه هر امضا و ارتفاع کادر امضا به صورت مستقل قابل تنظیم است.
          </div>

          <div class="chips-row" style="margin-bottom:10px;">
            ${DOCUMENT_SEAL_SCOPES.map((s) => `
              <button type="button" class="chip ${s.key === activeScope ? "active" : ""}" data-studio-scope="${s.key}">${escHtml(s.labelFa)}</button>
            `).join("")}
          </div>

          <div class="cert-studio-composite" id="certSealStudioStage" style="aspect-ratio: 535 / ${studioTotalH};">
            <div class="cert-studio-cert-band ${attachCert ? "active-zone" : ""}" style="top:${certBandTopPct}%;height:${certBandH}%;">
              <div>
                <div style="font-weight:700;font-size:0.8rem;color:#0f172a;">بخش گواهینامه و کد اصالت (QR)</div>
                <div class="muted" style="font-size:0.7rem;">برای الصاق مهر روی گواهینامه، مهر را به این ناحیه بکشید</div>
              </div>
              <div style="width:42px;height:42px;border:1px solid #64748b;border-radius:4px;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:0.75rem;color:#475569;background:#fff;">QR</div>
            </div>
            <div class="cert-studio-sig-band" style="top:${sigBandTopPct}%;bottom:${sigBandBottomPct}%;">
              <div class="cert-unified-sig-box" style="grid-template-columns:repeat(${Math.max(1, slots.length)}, minmax(0, 1fr));min-height:${studioBoxH}px;height:100%;">
                ${colsHtml}
              </div>
            </div>
            ${stampHtml}
          </div>

          <div class="card" style="background:var(--surface-alt);margin-bottom:10px;">
            <div class="list-row" style="margin-bottom:8px;">
              <strong>تنظیم و الصاق مهر شرکت (${attachCert ? "روی گواهینامه" : "روی کادر امضاها"})</strong>
              <label style="display:flex;align-items:center;gap:6px;font-weight:700;">
                <input type="checkbox" id="stElVisible" ${stampSpec.visible !== false ? "checked" : ""} />
                نمایش مهر در گواهینامه
              </label>
            </div>
            <div class="chips-row" style="margin-bottom:8px;">
              <button type="button" class="chip ${attachCert ? "active" : ""}" id="snapCertQr">الصاق روی گواهینامه (بخش QR)</button>
              <button type="button" class="chip ${!attachCert && stampSpec.x >= 0.65 ? "active" : ""}" id="snapInspector">روی امضای بازرس</button>
              <button type="button" class="chip ${!attachCert && stampSpec.x >= 0.34 && stampSpec.x < 0.65 ? "active" : ""}" id="snapCenter">وسط کادر امضاها</button>
              <button type="button" class="chip ${!attachCert && stampSpec.x < 0.34 ? "active" : ""}" id="snapLeft">روی امضای سمت چپ</button>
            </div>
            <div class="grid-3">
              <div class="field" style="margin:0;">
                <label>موقعیت افقی (X): <span id="stXVal">${Math.round(stampSpec.x * 100)}٪</span></label>
                <input type="range" min="6" max="94" value="${Math.round(stampSpec.x * 100)}" id="stElX" />
              </div>
              <div class="field" style="margin:0;">
                <label>موقعیت عمودی (Y): <span id="stYVal">${Math.round(stampSpec.y * 100)}٪</span></label>
                <input type="range" min="10" max="90" value="${Math.round(stampSpec.y * 100)}" id="stElY" />
              </div>
              <div class="field" style="margin:0;">
                <label>اندازه مهر: <span id="stSVal">${toPersianDigits(stampSpec.scale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(stampSpec.scale * 100)}" id="stElScale" />
              </div>
            </div>
          </div>

          <div class="card" style="margin-bottom:10px;">
            <div class="list-row" style="margin-bottom:8px;">
              <strong>کادر یکپارچه و اندازه مستقل امضاها</strong>
              <button type="button" class="btn btn-outline btn-sm" id="stResetScope">بازنشانی این قالب</button>
            </div>
            <div class="field" style="margin-bottom:10px;background:var(--surface-alt);padding:8px 10px;border-radius:10px;">
              <label>ارتفاع کادر امضاها (بدون تغییر اندازه امضاها): <span id="uBoxSVal">${toPersianDigits(boxScale.toFixed(2))}×</span></label>
              <input type="range" min="70" max="165" value="${Math.round(boxScale * 100)}" id="uUnifiedBoxScale" />
            </div>
            <div class="grid-2">
              <div class="field" style="margin:0;">
                <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="uInspVis" ${sellerSpec.visible !== false ? "checked" : ""} /> امضای بازرس مسئول</label>
                <input class="input" id="uInspText" maxlength="80" value="${escHtml(sellerSpec.customText || "")}" placeholder="${escHtml(scopeMeta.defaultSellerTitle)}" />
                <label style="font-size:0.78rem;margin-top:4px;display:block;">اندازه امضای بازرس: <span id="uInspSVal">${toPersianDigits(inspSigScale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(inspSigScale * 100)}" id="uInspSigScale" />
              </div>
              <div class="field" style="margin:0;">
                <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="uTechVis" ${techSpec.visible !== false ? "checked" : ""} /> امضای مدیر فنی (در صورت ثبت)</label>
                <input class="input" id="uTechText" maxlength="80" value="${escHtml(techSpec.customText || "")}" placeholder="${escHtml(scopeMeta.defaultThirdTitle)}" />
                <label style="font-size:0.78rem;margin-top:4px;display:block;">اندازه امضای مدیر فنی: <span id="uTechSVal">${toPersianDigits(techSigScale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(techSigScale * 100)}" id="uTechSigScale" />
              </div>
              <div class="field" style="margin:0;">
                <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="uDirVis" ${cfg.includeDirectorSig || cfg.sellerSigSource === "DIRECTOR" || cfg.sellerSigSource === "AUTO" ? "checked" : ""} /> امضای مدیرعامل (در صورت ثبت)</label>
                <input class="input" id="uDirText" maxlength="80" value="${escHtml(dirSpec.customText || "")}" placeholder="تأیید مدیرعامل" />
                <label style="font-size:0.78rem;margin-top:4px;display:block;">اندازه امضای مدیرعامل: <span id="uDirSVal">${toPersianDigits(dirSigScale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(dirSigScale * 100)}" id="uDirSigScale" />
              </div>
              <div class="field" style="margin:0;">
                <label style="display:flex;align-items:center;gap:6px;"><input type="checkbox" id="uClientVis" ${clientSpec.visible !== false ? "checked" : ""} /> امضای کارفرما</label>
                <input class="input" id="uClientText" maxlength="80" value="${escHtml(clientSpec.customText || "")}" placeholder="${escHtml(scopeMeta.defaultClientTitle)}" />
                <label style="font-size:0.78rem;margin-top:4px;display:block;">اندازه امضای کارفرما: <span id="uClientSVal">${toPersianDigits(cliSigScale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(cliSigScale * 100)}" id="uClientSigScale" />
              </div>
            </div>
            <label style="display:flex;align-items:center;gap:6px;margin-top:8px;font-size:0.84rem;">
              <input type="checkbox" id="uAlwaysClient" ${cfg.alwaysShowClientSlot ? "checked" : ""} />
              نمایش ستون خالی کارفرما حتی اگر امضای دیجیتال ثبت نشده باشد
            </label>
          </div>

          ${perm.isAdmin ? `
            <div class="card" style="background:var(--surface-alt);margin-bottom:0;">
              <div class="list-row">
                <div>
                  <strong>مدیریت سریع فایل مهر و امضای شرکت</strong>
                  <div class="muted">مهر: ${workspace?.stampImageBase64 ? "ثبت‌شده ✓" : "ندارد"} • امضای مدیرعامل: ${workspace?.directorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"} • امضای فنی: ${workspace?.techDirectorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"}</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود مهر<input type="file" accept="image/*" id="upStudioStamp" style="display:none;" /></label>
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای مدیر<input type="file" accept="image/*" id="upStudioDirSig" style="display:none;" /></label>
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای فنی<input type="file" accept="image/*" id="upStudioTechSig" style="display:none;" /></label>
                </div>
              </div>
            </div>
          ` : ""}
        `,
        `
          <button class="btn btn-outline" id="stCancel">انصراف</button>
          <button class="btn btn-primary" id="stSave">ذخیره و همگام‌سازی ابری تمام قالب‌ها</button>
        `
      );

      document.querySelectorAll("[data-studio-scope]").forEach((b) => {
        b.onclick = () => {
          activeScope = b.dataset.studioScope;
          selectedKey = activeScope === "INSPECTION_REPORT" ? "COMPANY_STAMP" : "SELLER_BOX";
          renderStudio();
        };
      });

      const compStage = document.getElementById("certSealStudioStage");
      if (compStage) {
        let dragging = false;
        const applyStagePoint = (clientX, clientY, commit = false) => {
          const rect = compStage.getBoundingClientRect();
          const nx = Math.min(0.94, Math.max(0.06, (clientX - rect.left) / Math.max(1, rect.width)));
          const nyFrac = Math.min(0.96, Math.max(0.04, (clientY - rect.top) / Math.max(1, rect.height)));
          const py = nyFrac * studioTotalH;
          const inCert = py < 89;
          cfg.stampAttachment = inCert ? "CERTIFICATE" : "SIGNATURES";
          const localY = inCert
            ? Math.min(0.90, Math.max(0.10, (py - 6) / 78))
            : Math.min(0.90, Math.max(0.10, (py - 95) / 165));
          stampSpec.x = nx;
          stampSpec.y = localY;
          const stampNode = compStage.querySelector(`.seal-item[data-seal-key="COMPANY_STAMP"]`);
          const certBand = compStage.querySelector(".cert-studio-cert-band");
          if (certBand) certBand.classList.toggle("active-zone", inCert);
          if (stampNode) {
            const topPct = computeStageTopPct(inCert, localY);
            stampNode.style.left = `${(nx * 100).toFixed(2)}%`;
            stampNode.style.top = `${topPct.toFixed(2)}%`;
          }
          const rx = document.getElementById("stElX");
          const ry = document.getElementById("stElY");
          if (rx) { rx.value = String(Math.round(nx * 100)); document.getElementById("stXVal").textContent = `${Math.round(nx * 100)}٪`; }
          if (ry) { ry.value = String(Math.round(localY * 100)); document.getElementById("stYVal").textContent = `${Math.round(localY * 100)}٪`; }
          if (commit) renderStudio();
        };
        compStage.addEventListener("pointerdown", (e) => {
          e.preventDefault();
          dragging = true;
          try { compStage.setPointerCapture(e.pointerId); } catch (_) {}
          applyStagePoint(e.clientX, e.clientY, false);
        });
        compStage.addEventListener("pointermove", (e) => {
          if (!dragging) return;
          applyStagePoint(e.clientX, e.clientY, false);
        });
        const endDrag = () => {
          if (!dragging) return;
          dragging = false;
          renderStudio();
        };
        compStage.addEventListener("pointerup", endDrag);
        compStage.addEventListener("pointercancel", endDrag);
      }

      document.getElementById("snapCertQr").onclick = () => {
        cfg.stampAttachment = "CERTIFICATE";
        stampSpec.visible = true; stampSpec.x = 0.55; stampSpec.y = 0.50;
        renderStudio();
      };
      document.getElementById("snapInspector").onclick = () => {
        cfg.stampAttachment = "SIGNATURES";
        stampSpec.visible = true; stampSpec.x = 0.84; stampSpec.y = 0.52;
        renderStudio();
      };
      document.getElementById("snapCenter").onclick = () => {
        cfg.stampAttachment = "SIGNATURES";
        stampSpec.visible = true; stampSpec.x = 0.50; stampSpec.y = 0.52;
        renderStudio();
      };
      document.getElementById("snapLeft").onclick = () => {
        cfg.stampAttachment = "SIGNATURES";
        stampSpec.visible = true; stampSpec.x = 0.16; stampSpec.y = 0.52;
        renderStudio();
      };
      document.getElementById("stElVisible").onchange = (e) => { stampSpec.visible = e.target.checked; renderStudio(); };
      document.getElementById("stElX").oninput = (e) => {
        stampSpec.x = Number(e.target.value) / 100;
        document.getElementById("stXVal").textContent = `${e.target.value}٪`;
        const stampNode = compStage?.querySelector(`.seal-item[data-seal-key="COMPANY_STAMP"]`);
        if (stampNode) stampNode.style.left = `${(stampSpec.x * 100).toFixed(2)}%`;
      };
      document.getElementById("stElY").oninput = (e) => {
        stampSpec.y = Number(e.target.value) / 100;
        document.getElementById("stYVal").textContent = `${e.target.value}٪`;
        const stampNode = compStage?.querySelector(`.seal-item[data-seal-key="COMPANY_STAMP"]`);
        if (stampNode) {
          const topPct = computeStageTopPct(cfg.stampAttachment === "CERTIFICATE", stampSpec.y);
          stampNode.style.top = `${topPct.toFixed(2)}%`;
        }
      };
      document.getElementById("stElScale").oninput = (e) => {
        stampSpec.scale = Number(e.target.value) / 100;
        document.getElementById("stSVal").textContent = `${toPersianDigits(stampSpec.scale.toFixed(2))}×`;
        const stampImg = compStage?.querySelector(`.seal-item[data-seal-key="COMPANY_STAMP"] img`);
        const stampFb = compStage?.querySelector(`.seal-item[data-seal-key="COMPANY_STAMP"] .seal-stamp-fallback`);
        const px = Math.round(78 * stampSpec.scale);
        if (stampImg) { stampImg.style.width = `${px}px`; stampImg.style.height = `${px}px`; }
        if (stampFb) { stampFb.style.width = `${px}px`; stampFb.style.height = `${px}px`; }
      };
      document.getElementById("stElScale").onchange = renderStudio;

      document.getElementById("uUnifiedBoxScale").oninput = (e) => {
        const s = Math.min(1.65, Math.max(0.70, Number(e.target.value) / 100));
        cfg.unifiedBoxScale = s;
        document.getElementById("uBoxSVal").textContent = `${toPersianDigits(s.toFixed(2))}×`;
        const nextTotalH = Math.max(260, Math.round(95 + 18 + 114 * s + 24));
        const nextBoxH = Math.round(114 * s);
        if (compStage) {
          compStage.style.aspectRatio = `535 / ${nextTotalH}`;
          const uBox = compStage.querySelector(".cert-unified-sig-box");
          if (uBox) uBox.style.minHeight = `${nextBoxH}px`;
          compStage.querySelectorAll(".cert-unified-sig-col").forEach((c) => { c.style.minHeight = `${nextBoxH}px`; });
        }
      };
      document.getElementById("uUnifiedBoxScale").onchange = renderStudio;

      const bindSlotSigScale = (inputId, valId, slotKey, setter) => {
        const inp = document.getElementById(inputId);
        if (!inp) return;
        inp.oninput = (e) => {
          const s = Math.min(2.0, Math.max(0.45, Number(e.target.value) / 100));
          setter(s);
          const lbl = document.getElementById(valId);
          if (lbl) lbl.textContent = `${toPersianDigits(s.toFixed(2))}×`;
          const colBody = compStage?.querySelector(`.cert-unified-sig-col[data-slot-key="${slotKey}"] .cert-unified-sig-col-body`);
          if (colBody) {
            const sigH = Math.round(42 * s);
            const sigW = Math.round(104 * s);
            const img = colBody.querySelector("img");
            if (img) {
              img.style.height = `${sigH}px`;
              img.style.maxWidth = `min(92%, ${sigW}px)`;
            }
            const svg = colBody.querySelector("svg");
            if (svg) svg.style.width = `${sigW}px`;
            const ph = colBody.querySelector("span");
            if (ph) ph.style.fontSize = `${(0.70 * Math.min(1.25, s)).toFixed(2)}rem`;
          }
        };
        inp.onchange = renderStudio;
      };
      bindSlotSigScale("uInspSigScale", "uInspSVal", "INSPECTOR", (s) => { sellerSpec.sigScale = s; });
      bindSlotSigScale("uTechSigScale", "uTechSVal", "TECH_DIRECTOR", (s) => { techSpec.sigScale = s; });
      bindSlotSigScale("uDirSigScale", "uDirSVal", "DIRECTOR", (s) => { dirSpec.scale = s; });
      bindSlotSigScale("uClientSigScale", "uClientSVal", "CLIENT", (s) => { clientSpec.sigScale = s; });

      document.getElementById("uInspVis").onchange = (e) => { sellerSpec.visible = e.target.checked; renderStudio(); };
      document.getElementById("uInspText").oninput = (e) => { sellerSpec.customText = e.target.value.slice(0, 80); };
      document.getElementById("uInspText").onchange = (e) => { sellerSpec.customText = e.target.value.slice(0, 80); renderStudio(); };
      document.getElementById("uTechVis").onchange = (e) => { techSpec.visible = e.target.checked; renderStudio(); };
      document.getElementById("uTechText").oninput = (e) => { techSpec.customText = e.target.value.slice(0, 80); };
      document.getElementById("uTechText").onchange = (e) => { techSpec.customText = e.target.value.slice(0, 80); renderStudio(); };
      document.getElementById("uDirVis").onchange = (e) => {
        cfg.includeDirectorSig = e.target.checked;
        cfg.sellerSigSource = e.target.checked ? "DIRECTOR" : "EXPERT";
        renderStudio();
      };
      document.getElementById("uDirText").oninput = (e) => { dirSpec.customText = e.target.value.slice(0, 80); };
      document.getElementById("uDirText").onchange = (e) => { dirSpec.customText = e.target.value.slice(0, 80); renderStudio(); };
      document.getElementById("uClientVis").onchange = (e) => { clientSpec.visible = e.target.checked; renderStudio(); };
      document.getElementById("uClientText").oninput = (e) => { clientSpec.customText = e.target.value.slice(0, 80); };
      document.getElementById("uClientText").onchange = (e) => { clientSpec.customText = e.target.value.slice(0, 80); renderStudio(); };
      document.getElementById("uAlwaysClient").onchange = (e) => { cfg.alwaysShowClientSlot = e.target.checked; renderStudio(); };
      document.getElementById("stResetScope").onclick = () => {
        allLayouts[activeScope] = defaultSealConfigForScope(activeScope);
        renderStudio();
      };
    } else {
      const elMeta = SEAL_ELEMENT_KEYS.find((k) => k.key === selectedKey) || SEAL_ELEMENT_KEYS[0];
      const spec = cfg.elements[selectedKey] || { x: 0.5, y: 0.5, scale: 1, sigScale: 1, visible: true, customText: "" };
      const isBoxElement = ["SELLER_BOX", "CLIENT_BOX", "THIRD_BOX"].includes(selectedKey);
      const specSigScale = Math.min(2.0, Math.max(0.45, Number(spec.sigScale) || 1.0));

      openStudioModal(
        "استودیو و طراح جایگاه مهر و امضای همه مستندات (۹ قالب)",
        `
          <div class="alert alert-blue" style="margin-bottom:10px;">
            قالب سند مورد نظر را انتخاب کنید، سپس هر کادر، مهر یا امضا را در بوم زیر <strong>بکشید و رها کنید</strong>. اندازه کادر و اندازه امضای داخل کادر کاملاً مستقل تنظیم می‌شوند.
          </div>

          <div class="chips-row" style="margin-bottom:10px;">
            ${DOCUMENT_SEAL_SCOPES.map((s) => `
              <button type="button" class="chip ${s.key === activeScope ? "active" : ""}" data-studio-scope="${s.key}">${escHtml(s.labelFa)}</button>
            `).join("")}
          </div>

          <div id="sealStageHost">
            ${renderPrintableSealFooterHtml(workspace, activeScope, {
              overrideConfig: cfg,
              interactive: true,
              selectedKey
            })}
          </div>

          <div class="chips-row" style="justify-content:center;margin-bottom:10px;">
            ${SEAL_ELEMENT_KEYS.map((k) => {
              const vis = cfg.elements[k.key]?.visible !== false;
              return `<button type="button" class="chip ${k.key === selectedKey ? "active" : ""}" data-studio-el="${k.key}">${escHtml(k.labelFa)} ${vis ? "✓" : " (مخفی)"}</button>`;
            }).join("")}
          </div>

          <div class="card" style="background:var(--surface-alt);margin-bottom:10px;">
            <div class="list-row" style="margin-bottom:8px;">
              <strong>تنظیمات جزء: ${escHtml(elMeta.labelFa)}</strong>
              <label style="display:flex;align-items:center;gap:6px;font-weight:700;">
                <input type="checkbox" id="stElVisible" ${spec.visible !== false ? "checked" : ""} />
                نمایش در چاپ PDF
              </label>
            </div>
            <div class="grid-3">
              <div class="field" style="margin:0;">
                <label>موقعیت افقی (X): <span id="stXVal">${Math.round(spec.x * 100)}٪</span></label>
                <input type="range" min="6" max="94" value="${Math.round(spec.x * 100)}" id="stElX" />
              </div>
              <div class="field" style="margin:0;">
                <label>موقعیت عمودی (Y): <span id="stYVal">${Math.round(spec.y * 100)}٪</span></label>
                <input type="range" min="10" max="90" value="${Math.round(spec.y * 100)}" id="stElY" />
              </div>
              <div class="field" style="margin:0;">
                <label>${isBoxElement ? "اندازه کادر (بدون تغییر امضا)" : "مقیاس اندازه"}: <span id="stSVal">${toPersianDigits(spec.scale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(spec.scale * 100)}" id="stElScale" />
              </div>
            </div>

            ${isBoxElement ? `
              <div class="field" style="margin-top:8px;margin-bottom:0;">
                <label>اندازه امضای داخل کادر: <span id="stSigSVal">${toPersianDigits(specSigScale.toFixed(2))}×</span></label>
                <input type="range" min="45" max="200" value="${Math.round(specSigScale * 100)}" id="stElSigScale" />
              </div>
            ` : ""}

            ${elMeta.supportsCustomText ? `
              <div class="field" style="margin-top:10px;margin-bottom:0;">
                <label>عنوان دلخواه بالای کادر امضا (حداکثر ۸۰ کاراکتر)</label>
                <input class="input" id="stElText" maxlength="80" value="${escHtml(spec.customText || "")}" placeholder="${escHtml(scopeMeta.defaultSellerTitle)}" />
              </div>
            ` : ""}
          </div>

          <div class="card" style="margin-bottom:10px;">
            <div class="grid-2">
              <div class="field" style="margin:0;">
                <label>منبع تصویر امضای اول (فروشنده / مجری)</label>
                <select class="select" id="stSellerSource">
                  <option value="AUTO" ${cfg.sellerSigSource === "AUTO" ? "selected" : ""}>خودکار (مدیرعامل یا کارشناس)</option>
                  <option value="DIRECTOR" ${cfg.sellerSigSource === "DIRECTOR" ? "selected" : ""}>امضای مدیرعامل</option>
                  <option value="TECH_DIRECTOR" ${cfg.sellerSigSource === "TECH_DIRECTOR" ? "selected" : ""}>امضای مدیر فنی</option>
                  <option value="EXPERT" ${cfg.sellerSigSource === "EXPERT" ? "selected" : ""}>امضای دیجیتال کارشناس / بازرس</option>
                </select>
              </div>
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;padding-top:16px;">
                ${scopeMeta.showProformaOption ? `
                  <label style="display:flex;align-items:center;gap:6px;font-weight:700;">
                    <input type="checkbox" id="stShowProforma" ${cfg.showSealsOnProforma !== false ? "checked" : ""} />
                    نمایش مهر و امضا روی پیش‌فاکتور
                  </label>
                ` : `<span class="muted">درخواست چاپ رسمی با این مختصات اعمال می‌شود.</span>`}
                <button type="button" class="btn btn-outline btn-sm" id="stResetScope">بازنشانی این قالب</button>
              </div>
            </div>
          </div>

          ${perm.isAdmin ? `
            <div class="card" style="background:var(--surface-alt);margin-bottom:0;">
              <div class="list-row">
                <div>
                  <strong>مدیریت سریع فایل مهر و امضای شرکت</strong>
                  <div class="muted">مهر: ${workspace?.stampImageBase64 ? "ثبت‌شده ✓" : "ندارد"} • امضای مدیرعامل: ${workspace?.directorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"} • امضای فنی: ${workspace?.techDirectorSignatureBase64 ? "ثبت‌شده ✓" : "ندارد"}</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود مهر<input type="file" accept="image/*" id="upStudioStamp" style="display:none;" /></label>
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای مدیر<input type="file" accept="image/*" id="upStudioDirSig" style="display:none;" /></label>
                  <label class="btn btn-outline btn-sm" style="cursor:pointer;">آپلود امضای فنی<input type="file" accept="image/*" id="upStudioTechSig" style="display:none;" /></label>
                </div>
              </div>
            </div>
          ` : ""}
        `,
        `
          <button class="btn btn-outline" id="stCancel">انصراف</button>
          <button class="btn btn-primary" id="stSave">ذخیره و همگام‌سازی ابری تمام قالب‌ها</button>
        `
      );

      document.querySelectorAll("[data-studio-scope]").forEach((b) => {
        b.onclick = () => {
          activeScope = b.dataset.studioScope;
          selectedKey = activeScope === "INSPECTION_REPORT" ? "COMPANY_STAMP" : "SELLER_BOX";
          renderStudio();
        };
      });
      document.querySelectorAll("[data-studio-el]").forEach((b) => {
        b.onclick = () => { selectedKey = b.dataset.studioEl; renderStudio(); };
      });

      const stage = document.getElementById("sealStudioStage");
      if (stage) {
        let draggingKey = null;
        stage.querySelectorAll(".seal-item").forEach((el) => {
          el.addEventListener("pointerdown", (e) => {
            e.preventDefault();
            draggingKey = el.dataset.sealKey;
            selectedKey = draggingKey;
            stage.querySelectorAll(".seal-item").forEach((n) => n.classList.toggle("selected", n.dataset.sealKey === selectedKey));
            try { stage.setPointerCapture(e.pointerId); } catch (_) {}
          });
        });
        stage.addEventListener("pointermove", (e) => {
          if (!draggingKey) return;
          const rect = stage.getBoundingClientRect();
          const nx = Math.min(0.94, Math.max(0.06, (e.clientX - rect.left) / Math.max(1, rect.width)));
          const ny = Math.min(0.90, Math.max(0.10, (e.clientY - rect.top) / Math.max(1, rect.height)));
          cfg.elements[draggingKey].x = nx;
          cfg.elements[draggingKey].y = ny;
          const itemNode = stage.querySelector(`.seal-item[data-seal-key="${draggingKey}"]`);
          if (itemNode) {
            itemNode.style.left = `${(nx * 100).toFixed(2)}%`;
            itemNode.style.top = `${(ny * 100).toFixed(2)}%`;
          }
          const rx = document.getElementById("stElX");
          const ry = document.getElementById("stElY");
          if (rx) { rx.value = String(Math.round(nx * 100)); document.getElementById("stXVal").textContent = `${Math.round(nx * 100)}٪`; }
          if (ry) { ry.value = String(Math.round(ny * 100)); document.getElementById("stYVal").textContent = `${Math.round(ny * 100)}٪`; }
        });
        const stopDrag = () => {
          if (!draggingKey) return;
          draggingKey = null;
          renderStudio();
        };
        stage.addEventListener("pointerup", stopDrag);
        stage.addEventListener("pointercancel", stopDrag);
      }

      const updateDomPos = () => {
        const node = stage?.querySelector(`.seal-item[data-seal-key="${selectedKey}"]`);
        if (node) {
          node.style.left = `${(spec.x * 100).toFixed(2)}%`;
          node.style.top = `${(spec.y * 100).toFixed(2)}%`;
        }
      };
      document.getElementById("stElX").oninput = (e) => {
        spec.x = Number(e.target.value) / 100;
        document.getElementById("stXVal").textContent = `${e.target.value}٪`;
        updateDomPos();
      };
      document.getElementById("stElY").oninput = (e) => {
        spec.y = Number(e.target.value) / 100;
        document.getElementById("stYVal").textContent = `${e.target.value}٪`;
        updateDomPos();
      };
      document.getElementById("stElScale").oninput = (e) => {
        spec.scale = Number(e.target.value) / 100;
        document.getElementById("stSVal").textContent = `${toPersianDigits(spec.scale.toFixed(2))}×`;
        const node = stage?.querySelector(`.seal-item[data-seal-key="${selectedKey}"]`);
        if (node && isBoxElement) {
          const boxHalfW = cfg.elements.THIRD_BOX?.visible ? 0.155 : 0.21;
          node.style.width = `${(Math.round(boxHalfW * 200) * spec.scale).toFixed(1)}%`;
          const card = node.querySelector(".seal-box-card");
          if (card) card.style.minHeight = `${Math.round(86 * spec.scale)}px`;
        }
      };
      document.getElementById("stElScale").onchange = renderStudio;
      const sigScaleInp = document.getElementById("stElSigScale");
      if (sigScaleInp) {
        sigScaleInp.oninput = (e) => {
          spec.sigScale = Math.min(2.0, Math.max(0.45, Number(e.target.value) / 100));
          document.getElementById("stSigSVal").textContent = `${toPersianDigits(spec.sigScale.toFixed(2))}×`;
          const bodyNode = stage?.querySelector(`.seal-item[data-seal-key="${selectedKey}"] .seal-box-sig-body`);
          if (bodyNode) {
            const sigH = Math.round(42 * spec.sigScale);
            const sigW = Math.round(108 * spec.sigScale);
            const img = bodyNode.querySelector("img");
            if (img) {
              img.style.height = `${sigH}px`;
              img.style.maxWidth = `min(92%, ${sigW}px)`;
            }
            const svg = bodyNode.querySelector("svg");
            if (svg) svg.style.width = `${sigW}px`;
          }
        };
        sigScaleInp.onchange = renderStudio;
      }
      document.getElementById("stElVisible").onchange = (e) => {
        spec.visible = e.target.checked;
        renderStudio();
      };
      const txtInp = document.getElementById("stElText");
      if (txtInp) {
        txtInp.oninput = (e) => { spec.customText = e.target.value.slice(0, 80); };
        txtInp.onchange = renderStudio;
      }
      document.getElementById("stSellerSource").onchange = (e) => {
        cfg.sellerSigSource = e.target.value;
        renderStudio();
      };
      const pfChk = document.getElementById("stShowProforma");
      if (pfChk) pfChk.onchange = (e) => { cfg.showSealsOnProforma = e.target.checked; };

      document.getElementById("stResetScope").onclick = () => {
        allLayouts[activeScope] = defaultSealConfigForScope(activeScope);
        renderStudio();
      };
    }

    // Quick upload buttons for Admin (shared across all scopes)
    const bindUpload = (id, wsField, removeBg) => {
      const inp = document.getElementById(id);
      if (!inp) return;
      inp.onchange = async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        try {
          const { base64 } = await fileToCompressedPngOrJpegBase64(f, { removeWhiteBg: removeBg, maxDim: 520 });
          await actions.updateWorkspaceAdmin({ [wsField]: base64 });
          state.workspace[wsField] = base64;
          renderStudio();
        } catch (err) {
          actions.toast(err.message || "خطا در پردازش تصویر");
        }
      };
    };
    bindUpload("upStudioStamp", "stampImageBase64", true);
    bindUpload("upStudioDirSig", "directorSignatureBase64", true);
    bindUpload("upStudioTechSig", "techDirectorSignatureBase64", true);

    document.getElementById("stCancel").onclick = () => {
      closeStudioModal();
      if (onSaved) onSaved(false);
    };
    document.getElementById("stSave").onclick = async () => {
      const jsonStr = serializeSealLayouts(allLayouts);
      if (jsonStr.length > 16000) {
        return actions.toast("حجم تنظیمات قالب بیش از سقف مجاز است.");
      }
      await actions.saveSealLayouts(jsonStr);
      closeStudioModal();
      if (onSaved) onSaved(true);
    };
  };

  renderStudio();
}

// ==================== CERTIFICATE DESIGNER MODAL ====================

export function showCertLayoutDesignerModal(state, actions, course = null, onSaved = null) {
  const { workspace, perm } = state;
  let styleKey = course?.templateStyle || "ROYAL_NAVY";
  let layout = parseCertLayout(course?.certLayoutJson || workspace?.defaultCertLayoutJson || "");

  const renderDesigner = () => {
    const sampleQr = layout.showQr ? generateQrSvg(buildCertificateVerifyUrl("PIP-1405-1001", workspace?.examPortalBaseUrl), 68) : "";
    openStudioModal(
      course ? `طراحی قالب گواهینامه دوره ${course.courseCode}` : "طراح قالب پیش‌فرض گواهینامه‌های آموزشی",
      `
        <div class="chips-row">
          ${CERT_TEMPLATE_STYLES.map((st) => `
            <button type="button" class="chip ${styleKey === st.key ? "active" : ""}" data-cd-style="${st.key}">${escHtml(st.labelFa)}</button>
          `).join("")}
        </div>

        <div class="cert-landscape-card cert-style-${escHtml(styleKey)}" style="margin-bottom:12px;aspect-ratio:auto;min-height:270px;padding:18px 24px;">
          <div>
            <div style="font-size:0.82rem;opacity:0.85;">${escHtml(layout.bismillah)}</div>
            <div style="font-size:1.18rem;font-weight:800;margin-top:4px;">${escHtml(layout.headerTitle)}</div>
            <div style="font-size:0.85rem;opacity:0.9;">${escHtml(layout.subTitle)}</div>
          </div>
          <div style="margin:14px 0;">
            <div style="font-size:0.88rem;">${escHtml(layout.bodyPrefix)}</div>
            <div style="font-size:1.25rem;font-weight:800;margin:6px 0;">مهندس نمونه فراگیر</div>
            <div style="font-size:0.86rem;">
              دوره «${escHtml(course?.title || "ایمنی و بهداشت کارگر HSE")}» را با موفقیت به پایان رسانده است.
              ${layout.showScore ? " (نمره کل: ۹۲ از ۱۰۰)" : ""}
            </div>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:flex-end;gap:12px;">
            <div>${layout.showInstructorSig ? "امضای مدرس دوره" : ""}</div>
            <div style="display:flex;align-items:center;gap:10px;">
              ${layout.showStamp ? `<span class="badge badge-teal">مهر رسمی</span>` : ""}
              ${sampleQr ? `<div style="background:#fff;padding:3px;border-radius:4px;">${sampleQr}</div>` : ""}
            </div>
            <div>${layout.showDirectorSig ? `امضای مدیرعامل (${escHtml(workspace?.directorName || "-")})` : ""}</div>
          </div>
        </div>

        <div class="grid-2">
          <div class="field"><label>سرلوحه (باسمه تعالی)</label><input class="input" id="cdBismillah" value="${escHtml(layout.bismillah)}" /></div>
          <div class="field"><label>عنوان اصلی گواهینامه</label><input class="input" id="cdHeader" value="${escHtml(layout.headerTitle)}" /></div>
        </div>
        <div class="grid-2">
          <div class="field"><label>زیرعنوان مرکز آموزش</label><input class="input" id="cdSubTitle" value="${escHtml(layout.subTitle)}" /></div>
          <div class="field"><label>متن پیش‌درآمد نام فراگیر</label><input class="input" id="cdPrefix" value="${escHtml(layout.bodyPrefix)}" /></div>
        </div>
        <div class="chips-row">
          <label class="chip"><input type="checkbox" id="cdQr" ${layout.showQr ? "checked" : ""} /> کد اصالت QR</label>
          <label class="chip"><input type="checkbox" id="cdStamp" ${layout.showStamp ? "checked" : ""} /> مهر شرکت</label>
          <label class="chip"><input type="checkbox" id="cdDir" ${layout.showDirectorSig ? "checked" : ""} /> امضای مدیرعامل</label>
          <label class="chip"><input type="checkbox" id="cdInst" ${layout.showInstructorSig ? "checked" : ""} /> امضای مدرس</label>
          <label class="chip"><input type="checkbox" id="cdScore" ${layout.showScore ? "checked" : ""} /> درج نمره</label>
        </div>
      `,
      `
        <button class="btn btn-outline" id="cdCancel">بستن</button>
        ${perm.isAdmin ? `<button class="btn btn-outline" id="cdSaveDefault">ذخیره به عنوان پیش‌فرض کل شرکت</button>` : ""}
        ${course ? `<button class="btn btn-primary" id="cdSaveCourse">ذخیره در این دوره</button>` : ""}
      `
    );

    const syncInputs = () => {
      layout = {
        ...layout,
        bismillah: document.getElementById("cdBismillah").value.trim() || "باسمه تعالی",
        headerTitle: document.getElementById("cdHeader").value.trim() || "گواهینامه پایان دوره",
        subTitle: document.getElementById("cdSubTitle").value.trim(),
        bodyPrefix: document.getElementById("cdPrefix").value.trim(),
        showQr: document.getElementById("cdQr").checked,
        showStamp: document.getElementById("cdStamp").checked,
        showDirectorSig: document.getElementById("cdDir").checked,
        showInstructorSig: document.getElementById("cdInst").checked,
        showScore: document.getElementById("cdScore").checked
      };
    };

    document.querySelectorAll("[data-cd-style]").forEach((b) => {
      b.onclick = () => { syncInputs(); styleKey = b.dataset.cdStyle; renderDesigner(); };
    });
    ["cdQr", "cdStamp", "cdDir", "cdInst", "cdScore"].forEach((id) => {
      document.getElementById(id).onchange = () => { syncInputs(); renderDesigner(); };
    });
    document.getElementById("cdCancel").onclick = closeStudioModal;

    const defBtn = document.getElementById("cdSaveDefault");
    if (defBtn) {
      defBtn.onclick = async () => {
        syncInputs();
        const jsonStr = JSON.stringify(layout);
        await actions.updateWorkspaceAdmin({ defaultCertLayoutJson: jsonStr });
        state.workspace.defaultCertLayoutJson = jsonStr;
        if (!course) {
          closeStudioModal();
          if (onSaved) onSaved(styleKey, jsonStr);
        }
      };
    }
    const crsBtn = document.getElementById("cdSaveCourse");
    if (crsBtn && course) {
      crsBtn.onclick = async () => {
        syncInputs();
        const jsonStr = JSON.stringify(layout);
        await actions.updateCourseFinance(course.id, { templateStyle: styleKey, certLayoutJson: jsonStr });
        course.templateStyle = styleKey;
        course.certLayoutJson = jsonStr;
        closeStudioModal();
        if (onSaved) onSaved(styleKey, jsonStr);
      };
    }
  };

  renderDesigner();
}

export function showReportSidebarLogosModal(state, actions, onSaved = null) {
  let draftLogos = normalizeReportSidebarLogos(state.workspace?.reportSidebarLogos);
  let removeWhiteBg = true;
  let busy = false;

  const renderManager = () => {
    openStudioModal(
      "لوگوهای کادر سمت راست گواهینامه ارزیابی ایمنی (هم‌اندازه ارتفاع هدر)",
      `
        <div class="alert alert-blue" style="margin-bottom:12px;">
          لوگوهای شرکت‌ها یا کارفرمایان همکار را به ترتیب دلخواه اضافه کنید. این لوگوها در همه صفحات گواهینامه ارزیابی ایمنی، زیر هدر در کادر روشن با پس‌زمینه نقطه‌چین در سمت راست به عرض <strong>۲۴ میلی‌متر</strong> (هم‌اندازه ارتفاع هدر) از بالا به پایین به‌صورت مساوی تقسیم و چاپ می‌شوند.
        </div>

        <div class="list-row" style="margin-bottom:12px;">
          <label style="display:flex;align-items:center;gap:6px;font-weight:700;">
            <input type="checkbox" id="rslRemoveBg" ${removeWhiteBg ? "checked" : ""} />
            حذف خودکار پس‌زمینه سفید لوگو هنگام افزودن
          </label>
          <label class="btn btn-primary btn-sm" style="cursor:pointer;${busy || draftLogos.length >= MAX_REPORT_SIDEBAR_LOGOS ? "opacity:0.55;pointer-events:none;" : ""}">
            + افزودن لوگو (${toPersianDigits(draftLogos.length)} از ${toPersianDigits(MAX_REPORT_SIDEBAR_LOGOS)})
            <input type="file" accept="image/*" multiple id="rslAddFiles" style="display:none;" />
          </label>
        </div>

        <div style="display:grid;grid-template-columns:28mm minmax(0,1fr);gap:14px;align-items:start;">
          <div>
            <div class="muted" style="font-size:0.78rem;margin-bottom:6px;text-align:center;">پیش‌نمایش کادر ۲۴ میلی‌متری</div>
            <div class="cert-logos-preview-box">
              ${draftLogos.length
                ? draftLogos.map((b64, idx) => `
                    <div class="cert-sidebar-slot" style="min-height:42px;">
                      <img src="${escHtml(imgSrcFromBase64(b64))}" alt="پیش‌نمایش لوگو ${toPersianDigits(idx + 1)}" />
                    </div>
                  `).join("")
                : `<div class="cert-sidebar-empty">هنوز لوگویی اضافه نشده است</div>`
              }
            </div>
          </div>

          <div>
            ${draftLogos.length === 0 ? `
              <div class="card" style="text-align:center;color:var(--muted);">
                هیچ لوگویی برای کادر سمت راست ثبت نشده است. از دکمه «+ افزودن لوگو» یک یا چند لوگو انتخاب کنید.
              </div>
            ` : draftLogos.map((b64, idx) => `
              <div class="list-card" style="padding:10px 12px;">
                <div class="list-row">
                  <div style="display:flex;align-items:center;gap:10px;">
                    <span class="badge badge-teal">#${toPersianDigits(idx + 1)}</span>
                    <div style="width:58px;height:44px;border:1px solid #cbd5e1;border-radius:8px;background:#fcfdff;display:flex;align-items:center;justify-content:center;padding:4px;">
                      <img src="${escHtml(imgSrcFromBase64(b64))}" alt="لوگو ${toPersianDigits(idx + 1)}" style="max-width:100%;max-height:100%;object-fit:contain;" />
                    </div>
                    <strong>جایگاه ${toPersianDigits(idx + 1)} از بالا</strong>
                  </div>
                  <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    <button type="button" class="btn btn-outline btn-sm rsl-up" data-idx="${idx}" ${idx === 0 ? "disabled" : ""} title="انتقال به بالا">▲</button>
                    <button type="button" class="btn btn-outline btn-sm rsl-down" data-idx="${idx}" ${idx === draftLogos.length - 1 ? "disabled" : ""} title="انتقال به پایین">▼</button>
                    <button type="button" class="btn btn-outline btn-sm rsl-del" data-idx="${idx}" style="color:var(--crimson);">حذف</button>
                  </div>
                </div>
              </div>
            `).join("")}
          </div>
        </div>
      `,
      `
        <button type="button" class="btn btn-outline" id="rslCancel">انصراف</button>
        <button type="button" class="btn btn-primary" id="rslSave" ${busy ? "disabled" : ""}>ذخیره و همگام‌سازی ابری لوگوها</button>
      `,
      true
    );

    const bgChk = document.getElementById("rslRemoveBg");
    if (bgChk) bgChk.onchange = (e) => { removeWhiteBg = e.target.checked; };

    const fileInp = document.getElementById("rslAddFiles");
    if (fileInp) {
      fileInp.onchange = async (e) => {
        const files = Array.from(e.target.files || []);
        if (!files.length) return;
        const remaining = MAX_REPORT_SIDEBAR_LOGOS - draftLogos.length;
        if (remaining <= 0) {
          return actions.toast(`حداکثر ${toPersianDigits(MAX_REPORT_SIDEBAR_LOGOS)} لوگو مجاز است.`);
        }
        busy = true;
        renderManager();
        try {
          for (const f of files.slice(0, remaining)) {
            const { base64 } = await fileToCompressedPngOrJpegBase64(f, {
              removeWhiteBg,
              maxDim: 220,
              maxChars: 28000
            });
            if (base64 && base64.length <= 40000) {
              draftLogos = [...draftLogos, base64];
            }
          }
          if (files.length > remaining) {
            actions.toast(`سقف ${toPersianDigits(MAX_REPORT_SIDEBAR_LOGOS)} لوگو پر شد.`);
          }
        } catch (err) {
          actions.toast(err.message || "خطا در پردازش تصویر لوگو");
        } finally {
          busy = false;
          renderManager();
        }
      };
    }

    document.querySelectorAll(".rsl-up").forEach((b) => {
      b.onclick = () => {
        draftLogos = moveReportSidebarLogo(draftLogos, Number(b.dataset.idx), -1);
        renderManager();
      };
    });
    document.querySelectorAll(".rsl-down").forEach((b) => {
      b.onclick = () => {
        draftLogos = moveReportSidebarLogo(draftLogos, Number(b.dataset.idx), 1);
        renderManager();
      };
    });
    document.querySelectorAll(".rsl-del").forEach((b) => {
      b.onclick = () => {
        const idx = Number(b.dataset.idx);
        draftLogos = draftLogos.filter((_, i) => i !== idx);
        renderManager();
      };
    });

    document.getElementById("rslCancel").onclick = () => {
      closeStudioModal();
      if (onSaved) onSaved(false);
    };
    document.getElementById("rslSave").onclick = async () => {
      try {
        busy = true;
        renderManager();
        const saved = await actions.saveReportSidebarLogos(draftLogos);
        if (state.workspace) state.workspace.reportSidebarLogos = saved;
        closeStudioModal();
        if (onSaved) onSaved(true);
      } catch (err) {
        busy = false;
        renderManager();
        actions.toast(err.message || "خطا در ذخیره لوگوها");
      }
    };
  };

  renderManager();
}

// ==================== UNIVERSAL PRINT A4 DOCUMENT SHELL ====================

function showPrintDocumentModal({ title, scopeKey, isFailed = false, renderSheetHtml }, state, actions, backCallback = null) {
  const { perm } = state;
  const scopeMeta = DOCUMENT_SEAL_SCOPES.find((s) => s.key === scopeKey);

  const renderModal = () => {
    const sidebarLogoCount = normalizeReportSidebarLogos(state.workspace?.reportSidebarLogos).length;
    openStudioModal(
      title,
      `
        <div class="list-row no-print" style="margin-bottom:10px;">
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button type="button" class="btn btn-primary btn-sm" id="prDoPrintBtn">چاپ / ذخیره PDF</button>
            ${perm.canCustomizeSeals && scopeMeta ? `<button type="button" class="btn btn-outline btn-sm" id="prEditSealsBtn">تنظیم محل مهر و امضا (${escHtml(scopeMeta.labelFa)})</button>` : ""}
            ${scopeKey === "INSPECTION_REPORT" && perm.canCustomizeSeals ? `<button type="button" class="btn btn-outline btn-sm" id="prReportLogosBtn">+ لوگوهای کادر سمت راست (${toPersianDigits(sidebarLogoCount)})</button>` : ""}
          </div>
          ${backCallback ? `<button type="button" class="btn btn-outline btn-sm" id="prBackBtn">بازگشت</button>` : ""}
        </div>
        <div class="print-a4-sheet">
          ${renderSheetHtml()}
        </div>
      `,
      `<button class="btn btn-outline" id="prCloseBtn">بستن</button>`
    );
    document.body.classList.toggle("printing-cert-report", scopeKey === "INSPECTION_REPORT");
    document.body.classList.toggle("printing-cert-fail", scopeKey === "INSPECTION_REPORT" && Boolean(isFailed));

    document.getElementById("prDoPrintBtn").onclick = () => window.print();
    const editBtn = document.getElementById("prEditSealsBtn");
    if (editBtn) {
      editBtn.onclick = () => {
        showSealLayoutStudioModal(state, actions, scopeKey, () => renderModal());
      };
    }
    const logosBtn = document.getElementById("prReportLogosBtn");
    if (logosBtn) {
      logosBtn.onclick = () => {
        showReportSidebarLogosModal(state, actions, () => renderModal());
      };
    }
    const bk = document.getElementById("prBackBtn");
    if (bk && backCallback) bk.onclick = backCallback;
    document.getElementById("prCloseBtn").onclick = closeStudioModal;
  };

  renderModal();
}

function renderCertHeaderHtml(workspace, reportSubTitle, qrCode, caseItem) {
  const companyName = escHtml(workspace?.name || "پرهام ایمن پرداز جنوب");
  const idParts = [
    workspace?.nid ? `شناسه ملی: ${toPersianDigits(workspace.nid)}` : "",
    workspace?.reg ? `ثبت: ${toPersianDigits(workspace.reg)}` : "",
    workspace?.phone ? `تلفن: ${toPersianDigits(workspace.phone)}` : ""
  ].filter(Boolean).join(" | ");
  const issuedStr = toPersianDigits(caseItem.issuedDateShamsi || caseItem.dateShamsi || "-");
  const validStr = toPersianDigits(caseItem.validUntilShamsi || "-");
  const visitStr = toPersianDigits(caseItem.visitDateShamsi || caseItem.dateShamsi || "-");
  return `
    <div class="print-header-band">
      <div class="cert-header-logo-wrap"><img src="./logo-hse-header.png" alt="لوگوی شرکت" /></div>
      <div style="flex:1 1 0;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:2.5px;overflow:hidden;">
        <div style="display:flex;align-items:baseline;justify-content:space-between;gap:8px;flex-wrap:nowrap;">
          <div style="font-size:11.2pt;font-weight:800;color:#ffffff;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${companyName}</div>
          ${idParts ? `<div style="font-size:6.9pt;color:rgba(255,255,255,0.88);white-space:nowrap;flex-shrink:0;">${idParts}</div>` : ""}
        </div>
        <div style="font-size:8.6pt;font-weight:800;color:#feb603;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escHtml(reportSubTitle)}</div>
        <div style="font-size:7.1pt;color:#e2e8f0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">
          کد رهگیری: <span style="direction:ltr;display:inline-block;">${escHtml(qrCode)}</span> | پرونده: <strong>${escHtml(caseItem.caseNo || "-")}</strong> | بازدید: ${visitStr} | صدور: ${issuedStr} | اعتبار تا: ${validStr}
        </div>
      </div>
    </div>
  `;
}

function renderA4HeaderHtml(workspace, docTitle, metaRows = [], rightLogoSrc = "") {
  return `
    <div class="print-header-band">
      ${rightLogoSrc ? `<div class="cert-header-logo-wrap"><img src="${escHtml(rightLogoSrc)}" alt="لوگوی شرکت" /></div>` : ""}
      <div style="flex:1 1 0;min-width:0;display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:nowrap;">
        <div style="flex:1 1 auto;min-width:0;">
          <div style="font-size:1.05rem;font-weight:800;overflow:hidden;text-overflow:ellipsis;">${escHtml(workspace?.name || "پرهام ایمن پرداز جنوب")}</div>
          <div style="font-size:0.76rem;opacity:0.9;">
            ${workspace?.nid ? `شناسه ملی: ${toPersianDigits(workspace.nid)}` : ""}
            ${workspace?.reg ? ` | ثبت: ${toPersianDigits(workspace.reg)}` : ""}
            ${workspace?.phone ? ` | تلفن: ${toPersianDigits(workspace.phone)}` : ""}
          </div>
          ${workspace?.addr ? `<div style="font-size:0.73rem;opacity:0.86;">${escHtml(workspace.addr)}</div>` : ""}
        </div>
        <div style="text-align:left;flex-shrink:0;">
          <div style="font-size:0.98rem;font-weight:800;color:#feb603;">${escHtml(docTitle)}</div>
          ${metaRows.map((m) => `<div style="font-size:0.76rem;">${m}</div>`).join("")}
        </div>
      </div>
    </div>
  `;
}

// ==================== 9+ PRINTABLE A4 DOCUMENT GENERATORS ====================

export function printCaseInvoice(caseItem, state, actions, backCb = null) {
  const { workspace, clients } = state;
  const client = (clients || []).find((c) => c.id === caseItem.clientId) || {};
  const isProforma = Number(caseItem.stage) === 0;
  const items = Array.isArray(caseItem.lineItems) && caseItem.lineItems.length
    ? caseItem.lineItems
    : [{ title: caseItem.serviceName, description: caseItem.serviceName, qty: 1, unit: "مورد", unitPrice: Number(caseItem.netAmount) || 0, total: Number(caseItem.netAmount) || 0 }];
  const grandTotal = (Number(caseItem.netAmount) || 0) + (Number(caseItem.vatAmount) || 0);

  showPrintDocumentModal(
    {
      title: `${isProforma ? "پیش‌فاکتور" : "صورت‌حساب رسمی"} ${caseItem.caseNo}`,
      scopeKey: "INVOICE",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(
          workspace,
          isProforma ? "پیش‌فاکتور خدمات فنی و ایمنی" : "صورت‌حساب فروش خدمات",
          [
            `شماره پرونده: <strong>${escHtml(caseItem.caseNo)}</strong>`,
            `تاریخ: ${toPersianDigits(caseItem.invoiceDateShamsi || caseItem.dateShamsi)}`
          ]
        )}
        <div class="print-grid-2">
          <div><strong>خریدار / کارفرما:</strong> ${escHtml(caseItem.clientName || client.name || "-")}</div>
          <div><strong>شناسه / کد اقتصادی:</strong> ${toPersianDigits(client.nid || client.eco || "-")}</div>
          <div><strong>تلفن و نشانی:</strong> ${toPersianDigits(client.phone || "-")} — ${escHtml(client.addr || "-")}</div>
          <div><strong>شماره سفارش (PO) / اعتبار پیش‌فاکتور:</strong> ${escHtml(caseItem.poNumber || "-")} / ${toPersianDigits(caseItem.pfUntilShamsi || "-")}</div>
        </div>
        <table>
          <thead>
            <tr><th>ردیف</th><th>شرح خدمت</th><th>تعداد / واحد</th><th>فی (ریال)</th><th>مبلغ کل (ریال)</th></tr>
          </thead>
          <tbody>
            ${items.map((it, idx) => {
              const q = Number(it.qty) || 1;
              const up = Number(it.unitPrice) || 0;
              const tot = Number(it.total) || Math.round(q * up);
              return `
                <tr>
                  <td>${toPersianDigits(idx + 1)}</td>
                  <td>${escHtml(it.description || it.title || "-")}</td>
                  <td>${formatPlainNumber(q)} ${escHtml(it.unit || "مورد")}</td>
                  <td>${formatRial(up, "")}</td>
                  <td><strong>${formatRial(tot, "")}</strong></td>
                </tr>
              `;
            }).join("")}
          </tbody>
        </table>
        <div class="print-grid-2" style="margin-top:10px;">
          <div><strong>جمع کل ناخالص:</strong> ${formatRial(caseItem.subTotal || caseItem.netAmount)}</div>
          <div><strong>تخفیف:</strong> ${formatRial(caseItem.discount || 0)}</div>
          <div><strong>مبلغ مشمول پس از تخفیف:</strong> ${formatRial(caseItem.netAmount)}</div>
          <div><strong>مالیات بر ارزش افزوده:</strong> ${formatRial(caseItem.vatAmount)}</div>
          <div><strong>جمع نهایی قابل پرداخت:</strong> <strong>${formatRial(grandTotal)}</strong></div>
          <div><strong>دریافت‌شده / مانده:</strong> ${formatRial(caseItem.paidAmount)} / ${formatRial(Math.max(0, grandTotal - (Number(caseItem.paidAmount) || 0)))}</div>
        </div>
        ${workspace?.bankInfo ? `<div style="margin-bottom:6px;font-size:0.8rem;"><strong>مشخصات بانکی واریز:</strong> ${escHtml(workspace.bankInfo)}</div>` : ""}
        ${caseItem.paymentTerms || workspace?.terms ? `<div style="font-size:0.79rem;color:#334155;"><strong>شرایط و ملاحظات:</strong> ${escHtml(caseItem.paymentTerms || workspace.terms)}</div>` : ""}
        ${renderPrintableSealFooterHtml(workspace, "INVOICE", {
          isProforma,
          expertSigStroke: caseItem.inspectorSignature || "",
          clientSigStroke: caseItem.clientSignature || ""
        })}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printCaseContract(caseItem, state, actions, backCb = null) {
  const { workspace, clients } = state;
  const client = (clients || []).find((c) => c.id === caseItem.clientId) || {};
  const grandTotal = (Number(caseItem.netAmount) || 0) + (Number(caseItem.vatAmount) || 0);

  showPrintDocumentModal(
    {
      title: `قرارداد خدمات پرونده ${caseItem.caseNo}`,
      scopeKey: "SERVICE_CONTRACT",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, "قرارداد ارائه خدمات فنی، بازرسی و ایمنی", [
          `شماره قرارداد: ${escHtml(caseItem.caseNo)}`,
          `تاریخ: ${toPersianDigits(caseItem.dateShamsi)}`
        ])}
        <p><strong>ماده ۱ - طرفین قرارداد:</strong> این قرارداد فی‌مابین شرکت <strong>${escHtml(workspace?.name)}</strong> (مجری) به نمایندگی ${escHtml(workspace?.directorName || "مدیریت")} به نشانی ${escHtml(workspace?.addr || "-")} و <strong>${escHtml(caseItem.clientName)}</strong> (کارفرما) به شناسه ${toPersianDigits(client.nid || "-")} به نشانی ${escHtml(client.addr || caseItem.projectAddress || "-")} منعقد می‌گردد.</p>
        <p><strong>ماده ۲ - موضوع قرارداد:</strong> انجام خدمات «<strong>${escHtml(caseItem.serviceName)}</strong>» در محل پروژه به نشانی: ${escHtml(caseItem.projectAddress || client.addr || "محل کارفرما")}.</p>
        <p><strong>ماده ۳ - مبلغ و نحوه پرداخت:</strong> مبلغ کل قرارداد برابر با <strong>${formatRial(grandTotal)}</strong> (شامل ${formatRial(caseItem.netAmount)} اصل و ${formatRial(caseItem.vatAmount)} ارزش افزوده) است. ${escHtml(caseItem.paymentTerms || workspace?.terms || "")}</p>
        <p><strong>ماده ۴ - تعهدات ایمنی و محرمانگی:</strong> مجری متعهد به انجام آزمون‌ها مطابق استانداردهای معتبر ملی و بین‌المللی و ارائه گزارش فنی و گواهینامه QR است و کارفرما موظف به تأمین دسترسی ایمن و امکانات لازم جهت اجرای کار است.</p>
        ${workspace?.bankInfo ? `<div style="font-size:0.8rem;"><strong>شماره حساب جهت واریز:</strong> ${escHtml(workspace.bankInfo)}</div>` : ""}
        ${renderPrintableSealFooterHtml(workspace, "SERVICE_CONTRACT", {
          clientSigStroke: caseItem.clientSignature || ""
        })}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printContractProject(contract, state, actions, backCb = null) {
  const { workspace, clients } = state;
  const client = (clients || []).find((c) => c.id === contract.clientId) || {};
  const totalAdd = (contract.addenda || []).reduce((s, a) => s + (Number(a.amountDelta) || 0), 0);
  const effTotal = (Number(contract.initialAmount) || 0) + totalAdd;

  showPrintDocumentModal(
    {
      title: `قرارداد پیمانکاری ${contract.contractCode}`,
      scopeKey: "SERVICE_CONTRACT",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, "قرارداد اجرای پروژه / پیمان HSE", [
          `کد پیمان: <strong>${escHtml(contract.contractCode)}</strong>`,
          contract.setadTenderNo ? `شماره ستاد: ${escHtml(contract.setadTenderNo)}` : `تاریخ: ${toPersianDigits(contract.signedDateShamsi || todayShamsi())}`
        ])}
        <div class="print-grid-2">
          <div><strong>مجری:</strong> ${escHtml(workspace?.name)}</div>
          <div><strong>کارفرما:</strong> ${escHtml(contract.clientName || client.name || "-")}</div>
          <div><strong>عنوان پیمان:</strong> ${escHtml(contract.title)}</div>
          <div><strong>سرپرست پروژه:</strong> ${escHtml(contract.managerName || "-")}</div>
          <div><strong>مبلغ اولیه + الحاقیه‌ها:</strong> ${formatRial(effTotal)}</div>
          <div><strong>کسورات قانونی قرارداد:</strong> حسن انجام کار ${toPersianDigits(contract.performanceRetentionPercent || 0)}٪ • بیمه ${toPersianDigits(contract.insuranceRetentionPercent || 0)}٪</div>
        </div>
        ${(contract.boqItems || []).length ? `
          <table>
            <thead><tr><th>کد ردیف</th><th>شرح عملیات (BOQ)</th><th>مقدار</th><th>واحد</th><th>بهای واحد</th></tr></thead>
            <tbody>
              ${contract.boqItems.map((b) => `
                <tr>
                  <td>${escHtml(b.code || "-")}</td>
                  <td>${escHtml(b.title)}</td>
                  <td>${formatPlainNumber(b.quantity)}</td>
                  <td>${escHtml(b.unit || "واحد")}</td>
                  <td>${formatRial(b.unitPrice, "")}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        ` : ""}
        ${renderPrintableSealFooterHtml(workspace, "SERVICE_CONTRACT")}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printCaseInspectionReport(caseItem, photos = [], state, actions, backCb = null) {
  const { workspace, services, equipment } = state;
  const tpl = resolveEffectiveService(caseItem.serviceCode, services);
  const specEntries = Object.entries(caseItem.specs || {}).filter(([, v]) => String(v || "").trim());
  const linkedAsset = (equipment || []).find((e) => e.id === caseItem.equipmentId) || null;
  const usedInstruments = (equipment || []).filter(
    (e) => (caseItem.instrumentIds || []).includes(e.id) || (e.id && e.id === caseItem.equipmentId)
  );
  const tests = (caseItem.testResults || []).filter((t) => hasEnteredTestValue(t));
  const hasTestIdentifiers = tests.some((t) => String(t.identifier || "").trim());
  const checkEntries = Object.entries(caseItem.checklistAnswers || {}).filter(([, v]) => isPrintableChecklistAnswer(v));
  const findCheckDef = (k) => {
    for (const sec of tpl?.sections || []) {
      const f = (sec.items || []).find((it) => it.code === k || it.key === k);
      if (f) return f;
    }
    return null;
  };
  const photosWithData = (photos || []).filter((ph) => String(ph?.thumbnailBase64 || "").trim());
  const rawOverall = String(caseItem.overallResult || "").trim();
  const overallText = rawOverall === "PASS"
    ? "تأیید و منطبق با استاندارد"
    : rawOverall === "FAIL"
      ? "عدم انطباق / نیازمند اصلاح"
      : rawOverall === "CONDITIONAL"
        ? "مشروط به رفع نقص"
        : rawOverall;
  const isFailedReport = /عدم انطباق|مردود|نامنطبق|fail/i.test(overallText);
  const qrCode = caseItem.trackingCode || caseItem.caseNo;
  const qrPayload = buildCertificateVerifyUrl(qrCode, workspace?.examPortalBaseUrl);
  const qrSvg = generateQrSvg(qrPayload, 78);

  showPrintDocumentModal(
    {
      title: `گزارش فنی بازرسی — ${caseItem.caseNo}`,
      scopeKey: "INSPECTION_REPORT",
      isFailed: isFailedReport,
      renderSheetHtml: () => {
        const currentWs = state.workspace || workspace;
        const sidebarLogos = normalizeReportSidebarLogos(currentWs?.reportSidebarLogos);
        const footerContactText = formatInspectionReportFooter(currentWs);
        const reportSubTitle = (tpl?.reportTitle && String(tpl.reportTitle).trim()) || "گزارش بازرسی فنی و گواهی ایمنی";
        const bodyContentHtml = `
          <div class="cert-section-heading">اطلاعات عمومی پرونده و نتیجه نهایی</div>
          <div class="print-grid-2 cert-info-grid">
            <div><strong>کارفرما / بهره‌بردار:</strong> ${escHtml(caseItem.clientName || "-")}</div>
            <div><strong>نتیجه نهایی ارزیابی:</strong> <strong class="${isFailedReport ? "cert-text-fail" : "cert-text-pass"}">${escHtml(overallText || "در حال ارزیابی")}</strong></div>
            <div><strong>شماره پرونده:</strong> ${escHtml(caseItem.caseNo || "-")}</div>
            <div><strong>کارشناس / بازرس:</strong> ${escHtml(caseItem.expertName || "-")}</div>
            <div><strong>تاریخ بازدید میدانی:</strong> ${toPersianDigits(caseItem.visitDateShamsi || caseItem.dateShamsi || "-")}</div>
            <div><strong>مختصات جغرافیایی (GPS):</strong> <span style="direction:ltr;display:inline-block;">${escHtml(caseItem.gpsCoords || "-")}</span></div>
            <div><strong>تجهیز / دارایی مرتبط:</strong> ${linkedAsset ? `${escHtml(linkedAsset.name)} (QR: ${escHtml(linkedAsset.qrCode || "-")})` : "-"}</div>
            <div><strong>نشانی محل پروژه / بازرسی:</strong> ${escHtml(caseItem.projectAddress || "-")}</div>
          </div>

          ${specEntries.length ? `
            <div class="cert-section-heading">مشخصات فنی محل / تجهیز مورد بازرسی</div>
            <div class="print-grid-2 cert-info-grid">
              ${specEntries.map(([k, v]) => {
                const fDef = (tpl?.specFields || []).find((sf) => sf.key === k);
                const lbl = k === "equipmentTag" ? "شناسه / کد تجهیز اصلی" : (fDef?.label || k);
                return `<div><strong>${escHtml(lbl)}:</strong> ${escHtml(v)}</div>`;
              }).join("")}
            </div>
          ` : ""}

          ${usedInstruments.length ? `
            <div class="cert-section-heading">تجهیزات اندازه‌گیری کالیبره‌شده</div>
            <table class="cert-table" style="margin-bottom:10px;">
              <thead>
                <tr>
                  <th>نام دستگاه اندازه‌گیری</th>
                  <th>مدل / سریال</th>
                  <th>کد QR</th>
                  <th>اعتبار کالیبراسیون</th>
                </tr>
              </thead>
              <tbody>
                ${usedInstruments.map((inst) => `
                  <tr>
                    <td>${escHtml(inst.name || "-")}</td>
                    <td style="text-align:center;">${escHtml(inst.modelSerial || "-")}</td>
                    <td style="text-align:center;direction:ltr;">${escHtml(inst.qrCode || "-")}</td>
                    <td style="text-align:center;"><strong>${toPersianDigits(inst.calibrationExpiryShamsi || "-")}</strong></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          ` : ""}

          ${tests.length ? `
            <div class="cert-section-heading">جدول نتایج اندازه‌گیری و آزمون‌های فنی</div>
            <table class="cert-table" style="margin-bottom:10px;">
              <thead>
                <tr>
                  <th style="width:32px;text-align:center;">#</th>
                  <th>عنوان آزمون / پارامتر</th>
                  ${hasTestIdentifiers ? '<th style="text-align:center;">شناسه تجهیز</th>' : ""}
                  <th style="text-align:center;">مقدار اندازه‌گیری</th>
                  <th style="text-align:center;">حد مجاز استاندارد</th>
                  <th style="text-align:center;">وضعیت</th>
                </tr>
              </thead>
              <tbody>
                ${tests.map((t, idx) => {
                  const isManual = String(t.operator || "").toLowerCase() === "manual";
                  const autoEval = evaluateTestItem(t);
                  const stLabel = autoEval.labelFa || "-";
                  const pillClass = autoEval.status === "PASS"
                    ? "cert-pill-pass"
                    : autoEval.status === "FAIL"
                      ? "cert-pill-fail"
                      : "cert-pill-na";
                  const rawMeasured = isManual
                    ? (autoEval.labelFa || normalizeManualResult(t.manualResult || t.value) || "-")
                    : (String(t.value ?? t.measured ?? "").trim() ? `${String(t.value ?? t.measured).trim()} ${t.unit || ""}`.trim() : "-");
                  const limRaw = t.limit || t.defaultLimit || t.maxLimit || t.minLimit || "";
                  const limitStr = isManual
                    ? (limRaw || "کنترل کیفی")
                    : (t.operator && limRaw)
                      ? `${t.operator} ${limRaw} ${t.unit || ""}`.trim()
                      : (t.minLimit || t.maxLimit)
                        ? `${t.minLimit || "-"} .. ${t.maxLimit || "-"} ${t.unit || ""}`.trim()
                        : (limRaw ? `${limRaw} ${t.unit || ""}`.trim() : "-");
                  const noteLine = String(t.note || "").trim()
                    ? `<div class="muted" style="font-size:0.74rem;margin-top:2px;">محل/توضیح: ${escHtml(t.note.trim())}</div>`
                    : "";
                  return `
                    <tr>
                      <td style="text-align:center;">${toPersianDigits(idx + 1)}</td>
                      <td>${escHtml(t.label)}${noteLine}</td>
                      ${hasTestIdentifiers ? `<td style="text-align:center;"><strong>${escHtml(t.identifier || "-")}</strong></td>` : ""}
                      <td style="text-align:center;${isManual ? "" : "direction:ltr;"}"><strong>${toPersianDigits(rawMeasured)}</strong></td>
                      <td style="text-align:center;${isManual ? "" : "direction:ltr;"}">${toPersianDigits(limitStr)}</td>
                      <td style="text-align:center;"><span class="cert-status-pill ${pillClass}">${escHtml(stLabel)}</span></td>
                    </tr>
                  `;
                }).join("")}
              </tbody>
            </table>
          ` : ""}

          ${checkEntries.length ? `
            <div class="cert-section-heading">جدول چک‌لیست انطباق ایمنی</div>
            <table class="cert-table" style="margin-bottom:10px;">
              <thead>
                <tr>
                  <th style="width:74px;text-align:center;">کد</th>
                  <th>شرح بند و مرجع استاندارد</th>
                  <th style="width:94px;text-align:center;">وضعیت انطباق</th>
                </tr>
              </thead>
              <tbody>
                ${checkEntries.map(([k, v]) => {
                  const ans = normalizeChecklistAnswer(v);
                  const def = findCheckDef(k);
                  const note = String(caseItem.checklistNotes?.[k] || "").trim();
                  const pillClass = ans === "منطبق"
                    ? "cert-pill-pass"
                    : ans === "نامنطبق"
                      ? "cert-pill-fail"
                      : "cert-pill-na";
                  return `
                    <tr>
                      <td style="text-align:center;direction:ltr;"><strong>${escHtml(k)}</strong></td>
                      <td>
                        ${escHtml(def?.text || `بند بازرسی ${k}`)}
                        ${def?.standardRef ? `<span class="muted" style="font-size:0.74rem;"> (${escHtml(def.standardRef)})</span>` : ""}
                        ${note ? `<div class="muted" style="font-size:0.74rem;margin-top:2px;">توضیح: ${escHtml(note)}</div>` : ""}
                      </td>
                      <td style="text-align:center;"><span class="cert-status-pill ${pillClass}">${escHtml(ans)}</span></td>
                    </tr>
                  `;
                }).join("")}
              </tbody>
            </table>
          ` : ""}

          ${caseItem.inspectorNote ? `
            <div class="cert-section-heading">نظریه کارشناس و توصیه‌های اصلاحی</div>
            <div class="cert-note-box">${escHtml(caseItem.inspectorNote)}</div>
          ` : ""}

          ${photosWithData.length ? `
            <div class="cert-section-heading">مستندات تصویری بازرسی میدانی (${toPersianDigits(photosWithData.length)} تصویر)</div>
            <div class="cert-photo-grid" style="margin-bottom:10px;">
              ${photosWithData.map((ph) => `
                <div class="cert-photo-card">
                  <img src="data:image/jpeg;base64,${escHtml(ph.thumbnailBase64)}" alt="${escHtml(ph.caption || ph.itemKey || "تصویر بازرسی")}" />
                  <div class="photo-meta">${escHtml(ph.caption || ph.itemKey || "")}${ph.capturedAtShamsi ? ` | ${toPersianDigits(ph.capturedAtShamsi)}` : ""}</div>
                </div>
              `).join("")}
            </div>
          ` : ""}

          ${currentWs?.terms ? `<div class="cert-terms-box">${escHtml(currentWs.terms)}</div>` : ""}

          <div class="cert-verify-strip">
            <div>
              <strong>تأیید اصالت گواهی / گزارش فنی با اسکن QR Code</strong>
              <div class="muted">استعلام آنلاین از وب‌سایت شرکت • کد رهگیری: <span style="direction:ltr;display:inline-block;">${escHtml(qrCode)}</span> • پرونده: ${escHtml(caseItem.caseNo)} • اعتبار: ${toPersianDigits(caseItem.validUntilShamsi || "-")}</div>
            </div>
            <div>${qrSvg}</div>
            ${(() => {
              const certCfg = resolveSealConfig(currentWs, "INSPECTION_REPORT");
              const stampSpec = certCfg?.elements?.COMPANY_STAMP;
              if (certCfg?.stampAttachment === "CERTIFICATE" && stampSpec?.visible && currentWs?.useDigitalStampOnPdf !== false) {
                return renderStampItemHtml(currentWs, stampSpec, { baseSizePx: 74 });
              }
              return "";
            })()}
          </div>

          ${(() => {
            const matchedExpert = (state.staff || []).find(
              (s) => (caseItem.expertId && s.id === caseItem.expertId) || (caseItem.expertUid && s.uid === caseItem.expertUid)
            );
            const certCfg = resolveSealConfig(currentWs, "INSPECTION_REPORT");
            return renderPrintableSealFooterHtml(currentWs, "INSPECTION_REPORT", {
              expertSigStroke: caseItem.inspectorSignature || "",
              clientSigStroke: caseItem.clientSignature || "",
              expertDigitalSigBase64: matchedExpert?.signatureImageBase64 || "",
              allowStamp: certCfg?.stampAttachment !== "CERTIFICATE"
            });
          })()}
        `;

        return `
          <div class="cert-report-shell ${isFailedReport ? "cert-theme-fail" : ""}">
            <div class="cert-fixed-header">
              ${renderCertHeaderHtml(currentWs, reportSubTitle, qrCode, caseItem)}
            </div>
            <div class="cert-report-body-wrap">
              <aside class="cert-fixed-sidebar" aria-label="کادر لوگوهای شرکت‌ها">
                ${sidebarLogos.length
                  ? sidebarLogos.map((b64, idx) => `
                      <div class="cert-sidebar-slot">
                        <img src="${escHtml(imgSrcFromBase64(b64))}" alt="لوگوی همکار ${toPersianDigits(idx + 1)}" />
                      </div>
                    `).join("")
                  : `<div class="cert-sidebar-empty">کادر لوگوهای شرکت‌ها (۲۴ میلی‌متر)</div>`
                }
              </aside>
              <table class="cert-print-layout-table">
                <thead><tr><td><div class="cert-print-header-spacer"></div></td></tr></thead>
                <tfoot><tr><td><div class="cert-print-footer-spacer"></div></td></tr></tfoot>
                <tbody>
                  <tr>
                    <td class="cert-print-body-cell">
                      <div class="cert-print-body-inner">
                        ${bodyContentHtml}
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <footer class="cert-fixed-footer">
              <span class="cert-footer-contact">${escHtml(footerContactText)}</span>
              <span class="cert-footer-page-screen">صفحه ۱</span>
            </footer>
          </div>
        `;
      }
    },
    state,
    actions,
    backCb
  );
}

export function printProgressStatement(contract, stmt, state, actions, backCb = null) {
  const { workspace } = state;
  showPrintDocumentModal(
    {
      title: `صورت‌وضعیت #${stmt.statementNo} — ${contract.contractCode}`,
      scopeKey: "PROGRESS_STATEMENT",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, `صورت‌وضعیت کارکرد پیمان (شماره ${toPersianDigits(stmt.statementNo)})`, [
          `کد پیمان: ${escHtml(contract.contractCode)}`,
          `تاریخ: ${toPersianDigits(stmt.statementDateShamsi)}`
        ])}
        <div class="print-grid-2">
          <div><strong>کارفرما:</strong> ${escHtml(contract.clientName || "-")}</div>
          <div><strong>عنوان پروژه:</strong> ${escHtml(contract.title)}</div>
          <div><strong>کد صورت‌وضعیت:</strong> ${escHtml(stmt.statementCode || "-")}</div>
          <div><strong>وضعیت سند:</strong> ${stmt.status === "APPROVED" ? "تأیید قطعی ✓" : "پیش‌نویس"}</div>
        </div>
        ${(stmt.boqLines || []).length ? `
          <table style="margin-bottom:10px;">
            <thead><tr><th>شرح ردیف</th><th>مقدار این دوره</th><th>مبلغ این دوره</th></tr></thead>
            <tbody>
              ${stmt.boqLines.map((l) => `
                <tr>
                  <td>${escHtml(l.title)}</td>
                  <td>${formatPlainNumber(l.currentPeriodQty)} ${escHtml(l.unit || "")}</td>
                  <td>${formatRial(Math.round((Number(l.currentPeriodQty) || 0) * (Number(l.unitPrice) || 0) * (Number(contract.boqCoefficient) || 1)))}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        ` : ""}
        <table>
          <thead><tr><th>شرح محاسبات مالی صورت‌وضعیت</th><th>مبلغ (ریال)</th></tr></thead>
          <tbody>
            <tr><td>مبلغ کارکرد ناخالص دوره</td><td><strong>${formatRial(stmt.grossAmount)}</strong></td></tr>
            <tr><td>تعدیل / مابه‌التفاوت</td><td>${formatRial(stmt.adjustmentAmount || 0)}</td></tr>
            <tr><td>مالیات بر ارزش افزوده (${toPersianDigits(stmt.vatPercent || 10)}٪)</td><td>${formatRial(stmt.vatAmount)}</td></tr>
            <tr><td>کسر استرداد پیش‌پرداخت</td><td>(${formatRial(stmt.prepaymentDeduction || 0)})</td></tr>
            <tr><td>کسر سپرده حسن انجام کار</td><td>(${formatRial(stmt.performanceRetention || 0)})</td></tr>
            <tr><td>کسر سپرده بیمه تأمین اجتماعی (ماده ۳۸)</td><td>(${formatRial(stmt.insuranceRetention || 0)})</td></tr>
            <tr><td>کسر مالیات تکلیفی و جرایم</td><td>(${formatRial((Number(stmt.taxDeduction) || 0) + (Number(stmt.penaltyDeduction) || 0))})</td></tr>
            <tr><td><strong>خالص قابل پرداخت این صورت‌وضعیت</strong></td><td><strong style="color:var(--primary);">${formatRial(stmt.netPayable)}</strong></td></tr>
          </tbody>
        </table>
        ${renderPrintableSealFooterHtml(workspace, "PROGRESS_STATEMENT")}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printOfficialLetter(letter, state, actions, backCb = null) {
  const { workspace } = state;
  const prioFa = letter.priority === "URGENT" ? "فوری" : letter.priority === "CONFIDENTIAL" ? "محرمانه" : "عادی";
  showPrintDocumentModal(
    {
      title: `نامه دبیرخانه ${letter.letterNo}`,
      scopeKey: "OFFICIAL_LETTER",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, "سربرگ رسمی دبیرخانه", [
          `شماره نامه: <strong style="direction:ltr;">${escHtml(letter.letterNo)}</strong>`,
          `تاریخ: ${toPersianDigits(letter.dateShamsi)}`,
          `طبقه‌بندی: ${prioFa}`
        ])}
        <div style="margin-bottom:14px;line-height:1.9;">
          <div><strong>موضوع:</strong> ${escHtml(letter.subject)}</div>
          <div><strong>${letter.letterType === "INCOMING" ? "فرستنده:" : "گیرنده محترم:"}</strong> ${escHtml(letter.partyName || "-")}</div>
          ${letter.referralToName ? `<div><strong>ارجاع داخلی به:</strong> ${escHtml(letter.referralToName)}</div>` : ""}
        </div>
        <div style="min-height:190px;padding:12px;border:1px solid #e2e8f0;border-radius:8px;white-space:pre-wrap;line-height:2.1;">${escHtml(letter.bodyText || "")}</div>
        ${letter.scanImageBase64 ? `<div style="margin-top:10px;"><img src="${escHtml(imgSrcFromBase64(letter.scanImageBase64))}" alt="scan" style="max-width:100%;max-height:260px;object-fit:contain;border:1px solid #cbd5e1;border-radius:8px;" /></div>` : ""}
        ${renderPrintableSealFooterHtml(workspace, "OFFICIAL_LETTER", {
          allowStamp: letter.includeStamp !== false,
          allowSellerSig: letter.includeCeoSignature !== false
        })}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printMeetingMinutes(minute, state, actions, backCb = null) {
  const { workspace } = state;
  const resolutions = Array.isArray(minute.resolutions) ? minute.resolutions : [];
  showPrintDocumentModal(
    {
      title: `صورتجلسه ${minute.minuteNo}`,
      scopeKey: "MEETING_MINUTES",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, "صورتجلسه رسمی و مصوبات", [
          `شماره: ${escHtml(minute.minuteNo)}`,
          `تاریخ: ${toPersianDigits(minute.dateShamsi)}`
        ])}
        <div class="print-grid-2">
          <div><strong>عنوان جلسه:</strong> ${escHtml(minute.title)}</div>
          <div><strong>مکان برگزاری:</strong> ${escHtml(minute.location || "دفتر مرکزی شرکت")}</div>
          <div style="grid-column:span 2;"><strong>حاضرین جلسه:</strong> ${escHtml(minute.attendeesText || "-")}</div>
        </div>
        <div style="padding:10px;border:1px solid #e2e8f0;border-radius:8px;white-space:pre-wrap;line-height:1.9;margin-bottom:10px;">
          <strong>مشروح مذاکرات:</strong>\n${escHtml(minute.summaryNotes || "-")}
        </div>
        ${resolutions.length ? `
          <table>
            <thead><tr><th>ردیف</th><th>شرح مصوبه</th><th>مسئول پیگیری</th><th>مهلت</th><th>وضعیت</th></tr></thead>
            <tbody>
              ${resolutions.map((r, i) => `
                <tr>
                  <td>${toPersianDigits(i + 1)}</td>
                  <td>${escHtml(r.text || r.title)}</td>
                  <td>${escHtml(r.ownerName || "-")}</td>
                  <td>${toPersianDigits(r.dueDateShamsi || "-")}</td>
                  <td>${r.done ? "انجام‌شده ✓" : "در دست اقدام"}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        ` : ""}
        ${renderPrintableSealFooterHtml(workspace, "MEETING_MINUTES")}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printPayrollSlip(run, slip, state, actions, backCb = null) {
  const { workspace } = state;
  const totDed = (Number(slip.employeeInsurance) || 0) + (Number(slip.taxDeduction) || 0) + (Number(slip.advanceDeduction) || 0) + (Number(slip.otherDeductions) || 0);
  showPrintDocumentModal(
    {
      title: `فیش حقوقی ${slip.staffName} (${run.periodLabel})`,
      scopeKey: "PAYROLL_SLIP",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, `فیش حقوق و دستمزد دوره ${toPersianDigits(run.periodLabel)}`, [
          `نام پرسنل: <strong>${escHtml(slip.staffName)}</strong>`,
          `کد پرسنلی: ${toPersianDigits(slip.personnelCode || "-")}`
        ])}
        <div class="print-grid-2">
          <div><strong>کارکرد مؤثر:</strong> ${toPersianDigits(slip.workedDays)} روز</div>
          <div><strong>حساب بانکی:</strong> <span style="direction:ltr;">${escHtml(slip.bankAccount || "-")}</span></div>
        </div>
        <div class="grid-2">
          <table>
            <thead><tr><th>مزایا و پرداختنی‌ها</th><th>مبلغ (ریال)</th></tr></thead>
            <tbody>
              <tr><td>حقوق پایه</td><td>${formatRial(slip.baseSalary, "")}</td></tr>
              <tr><td>حق مسکن</td><td>${formatRial(slip.housingAllowance, "")}</td></tr>
              <tr><td>بن خواروبار</td><td>${formatRial(slip.foodAllowance, "")}</td></tr>
              <tr><td>حق اولاد</td><td>${formatRial(slip.childAllowance, "")}</td></tr>
              <tr><td>اضافه‌کار و مأموریت</td><td>${formatRial((Number(slip.overtimePay) || 0) + (Number(slip.missionPay) || 0), "")}</td></tr>
              <tr><td>کارمزد / حق‌التدریس</td><td>${formatRial(slip.commissionAndTeachingPay || 0, "")}</td></tr>
              <tr><td><strong>جمع ناخالص حقوق و مزایا</strong></td><td><strong>${formatRial(slip.grossPay)}</strong></td></tr>
            </tbody>
          </table>
          <table>
            <thead><tr><th>کسورات قانونی و شرکتی</th><th>مبلغ (ریال)</th></tr></thead>
            <tbody>
              <tr><td>بیمه تأمین اجتماعی سهم کارمند (۷٪)</td><td>${formatRial(slip.employeeInsurance || 0, "")}</td></tr>
              <tr><td>مالیات حقوق</td><td>${formatRial(slip.taxDeduction || 0, "")}</td></tr>
              <tr><td>کسر مساعده / تنخواه</td><td>${formatRial(slip.advanceDeduction || 0, "")}</td></tr>
              <tr><td>سایر کسورات</td><td>${formatRial(slip.otherDeductions || 0, "")}</td></tr>
              <tr><td><strong>جمع کل کسورات</strong></td><td><strong>${formatRial(totDed)}</strong></td></tr>
              <tr><td><strong>خالص دریافتی قابل پرداخت</strong></td><td><strong style="color:var(--primary);">${formatRial(slip.netPayable)}</strong></td></tr>
            </tbody>
          </table>
        </div>
        ${renderPrintableSealFooterHtml(workspace, "PAYROLL_SLIP")}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printPayrollRunSummary(run, state, actions, backCb = null) {
  const { workspace } = state;
  const slips = run.slips || [];
  const totGross = slips.reduce((s, x) => s + (Number(x.grossPay) || 0), 0);
  const totNet = slips.reduce((s, x) => s + (Number(x.netPayable) || 0), 0);
  showPrintDocumentModal(
    {
      title: `لیست تجمیعی حقوق دوره ${run.periodLabel}`,
      scopeKey: "PAYROLL_SUMMARY",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, `لیست جامع حقوق و دستمزد پرسنل — دوره ${toPersianDigits(run.periodLabel)}`, [
          `تعداد پرسنل: ${toPersianDigits(slips.length)} نفر`,
          `تاریخ صدور: ${toPersianDigits(run.issueDateShamsi || todayShamsi())}`
        ])}
        <table>
          <thead><tr><th>ردیف</th><th>نام پرسنل</th><th>روز کارکرد</th><th>ناخالص</th><th>بیمه کارمند</th><th>مالیات</th><th>خالص پرداختی</th></tr></thead>
          <tbody>
            ${slips.map((sl, i) => `
              <tr>
                <td>${toPersianDigits(i + 1)}</td>
                <td><strong>${escHtml(sl.staffName)}</strong></td>
                <td>${toPersianDigits(sl.workedDays)}</td>
                <td>${formatRial(sl.grossPay, "")}</td>
                <td>${formatRial(sl.employeeInsurance, "")}</td>
                <td>${formatRial(sl.taxDeduction, "")}</td>
                <td><strong>${formatRial(sl.netPayable, "")}</strong></td>
              </tr>
            `).join("")}
            <tr style="background:#f8fafc;">
              <td colspan="3"><strong>جمع کل لیست حقوق</strong></td>
              <td><strong>${formatRial(totGross, "")}</strong></td>
              <td colspan="2"></td>
              <td><strong style="color:var(--primary);">${formatRial(totNet)}</strong></td>
            </tr>
          </tbody>
        </table>
        ${renderPrintableSealFooterHtml(workspace, "PAYROLL_SUMMARY")}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printCourseRoster(course, state, actions, backCb = null) {
  const { workspace } = state;
  const attendees = course.attendees || [];
  const totalSess = Math.max(1, Number(course.totalSessions) || 2);
  showPrintDocumentModal(
    {
      title: `صورتجلسه حضور و نمرات دوره ${course.courseCode}`,
      scopeKey: "COURSE_ROSTER",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, `صورتجلسه حضور و غیاب و ارزیابی فراگیران`, [
          `کد دوره: ${escHtml(course.courseCode)}`,
          `تاریخ: ${toPersianDigits(course.periodShamsi || todayShamsi())}`
        ])}
        <div class="print-grid-2">
          <div><strong>عنوان دوره:</strong> ${escHtml(course.title)}</div>
          <div><strong>مدرس دوره:</strong> ${escHtml(course.instructorName || "-")}</div>
          <div><strong>مدت:</strong> ${toPersianDigits(course.durationHours || 8)} ساعت (${toPersianDigits(totalSess)} جلسه)</div>
          <div><strong>حداقل نمره قبولی:</strong> ${toPersianDigits(course.minPassingScore || 70)} از ۱۰۰</div>
        </div>
        <table>
          <thead><tr><th>ردیف</th><th>نام فراگیر</th><th>کد ملی</th><th>حضور</th><th>نظری</th><th>عملی</th><th>میانگین / نتیجه</th></tr></thead>
          <tbody>
            ${attendees.map((a, i) => {
              const pres = (a.attendance || []).filter(Boolean).length;
              const th = Number(a.theoryScore) || 0;
              const pr = Number(a.practicalScore) || 0;
              const avg = Math.round(((th + pr) / 2) * 10) / 10;
              const pass = avg >= (Number(course.minPassingScore) || 70);
              return `
                <tr>
                  <td>${toPersianDigits(i + 1)}</td>
                  <td><strong>${escHtml(a.name)}</strong></td>
                  <td style="direction:ltr;">${toPersianDigits(a.nationalId || "-")}</td>
                  <td>${toPersianDigits(pres)} / ${toPersianDigits(totalSess)}</td>
                  <td>${toPersianDigits(th)}</td>
                  <td>${toPersianDigits(pr)}</td>
                  <td><strong>${toPersianDigits(avg)}</strong> (${pass ? "قبول ✓" : "مردود"})</td>
                </tr>
              `;
            }).join("")}
          </tbody>
        </table>
        ${renderPrintableSealFooterHtml(workspace, "COURSE_ROSTER", {
          clientDigitalSigBase64: course.instructorSignatureBase64 || ""
        })}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printCoursePartyInvoice(course, partyInv, state, actions, backCb = null) {
  const { workspace } = state;
  const isProforma = Number(partyInv.invoiceStage) === 0;
  const items = Array.isArray(partyInv.lineItems) && partyInv.lineItems.length
    ? partyInv.lineItems
    : [{ title: `شهریه و برگزاری دوره ${course.title}`, qty: 1, unitPrice: Number(partyInv.netAmount) || 0, total: Number(partyInv.netAmount) || 0 }];
  const grandTotal = (Number(partyInv.netAmount) || 0) + (Number(partyInv.vatAmount) || 0);

  showPrintDocumentModal(
    {
      title: `${isProforma ? "پیش‌فاکتور" : "فاکتور رسمی"} ${partyInv.invoiceNo}`,
      scopeKey: "INVOICE",
      renderSheetHtml: () => `
        ${renderA4HeaderHtml(workspace, isProforma ? "پیش‌فاکتور دوره آموزشی" : "صورت‌حساب فروش خدمات آموزشی", [
          `شماره: ${escHtml(partyInv.invoiceNo)}`,
          `کد دوره: ${escHtml(course.courseCode)}`
        ])}
        <div class="print-grid-2">
          <div><strong>طرف حساب / کارفرما:</strong> ${escHtml(partyInv.partyName)}</div>
          <div><strong>تاریخ صدور:</strong> ${toPersianDigits(partyInv.invoiceDateShamsi || todayShamsi())}</div>
        </div>
        <table>
          <thead><tr><th>ردیف</th><th>شرح</th><th>مقدار</th><th>فی</th><th>جمع</th></tr></thead>
          <tbody>
            ${items.map((it, i) => `
              <tr>
                <td>${toPersianDigits(i + 1)}</td>
                <td>${escHtml(it.description || it.title)}</td>
                <td>${formatPlainNumber(it.qty || 1)}</td>
                <td>${formatRial(it.unitPrice || it.total, "")}</td>
                <td>${formatRial(it.total || it.unitPrice, "")}</td>
              </tr>
            `).join("")}
          </tbody>
        </table>
        <div class="print-grid-2" style="margin-top:10px;">
          <div><strong>خالص پس از تخفیف:</strong> ${formatRial(partyInv.netAmount)}</div>
          <div><strong>ارزش افزوده:</strong> ${formatRial(partyInv.vatAmount || 0)}</div>
          <div><strong>جمع کل قابل پرداخت:</strong> <strong>${formatRial(grandTotal)}</strong></div>
          <div><strong>دریافتی / مانده:</strong> ${formatRial(partyInv.paidAmount || 0)} / ${formatRial(Math.max(0, grandTotal - (Number(partyInv.paidAmount) || 0)))}</div>
        </div>
        ${renderPrintableSealFooterHtml(workspace, "INVOICE", { isProforma })}
      `
    },
    state,
    actions,
    backCb
  );
}

export function printTrainingCertificate(course, attendee, state, actions, backCb = null) {
  const { workspace } = state;
  const styleKey = course?.templateStyle || "ROYAL_NAVY";
  const layout = parseCertLayout(course?.certLayoutJson || workspace?.defaultCertLayoutJson || "");
  const attendeeName = attendee.name || attendee.fullName || "-";
  const certNo = attendee.certNumber || attendee.certNo || `${workspace?.certPrefix || "PIP"}-${course.courseCode}`;
  const issuedDate = attendee.issuedDate || attendee.issuedDateShamsi || todayShamsi();
  const avg = Math.round((((Number(attendee.theoryScore) || 0) + (Number(attendee.practicalScore) || 0)) / 2) * 10) / 10;
  const qrPayload = buildCertificateVerifyUrl(certNo, workspace?.examPortalBaseUrl);
  const qrSvg = layout.showQr ? generateQrSvg(qrPayload, 76) : "";

  openStudioModal(
    `گواهینامه آموزشی — ${attendeeName}`,
    `
      <div class="list-row no-print" style="margin-bottom:10px;">
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button class="btn btn-primary btn-sm" id="ctPrintGo">چاپ گواهینامه</button>
          ${state.perm.canManageCourses ? `<button class="btn btn-outline btn-sm" id="ctOpenDesigner">طراحی قالب گواهینامه</button>` : ""}
        </div>
        ${backCb ? `<button class="btn btn-outline btn-sm" id="ctPrintBack">بازگشت</button>` : ""}
      </div>
      <div class="cert-landscape-card cert-style-${escHtml(styleKey)}">
        <div>
          <div style="font-size:0.9rem;opacity:0.88;">${escHtml(layout.bismillah)}</div>
          <div style="font-size:1.38rem;font-weight:800;margin-top:4px;">${escHtml(layout.headerTitle)}</div>
          <div style="font-size:0.92rem;opacity:0.9;">${escHtml(workspace?.name || "")} — ${escHtml(layout.subTitle)}</div>
        </div>
        <div style="margin:18px 0;">
          <div style="font-size:0.98rem;">${escHtml(layout.bodyPrefix)}</div>
          <div style="font-size:1.55rem;font-weight:800;margin:8px 0;">${escHtml(attendeeName)}</div>
          <div style="font-size:0.92rem;">
            به کد ملی <strong style="direction:ltr;">${toPersianDigits(attendee.nationalId || "-")}</strong>
            دوره آموزشی تخصصی «<strong>${escHtml(course.title)}</strong>» به مدت <strong>${toPersianDigits(course.durationHours || 8)} ساعت</strong>
            را با موفقیت گذرانده است.
            ${layout.showScore ? ` (نمره نهایی: <strong>${toPersianDigits(avg)}</strong> از ۱۰۰)` : ""}
          </div>
          <div style="font-size:0.82rem;margin-top:10px;opacity:0.86;">
            شماره گواهینامه: <strong style="direction:ltr;">${escHtml(certNo)}</strong> | تاریخ صدور: ${toPersianDigits(issuedDate)}
          </div>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:flex-end;gap:14px;">
          <div style="min-width:140px;">
            ${layout.showInstructorSig ? `
              ${course.instructorSignatureBase64 ? `<img src="${escHtml(imgSrcFromBase64(course.instructorSignatureBase64))}" style="max-height:48px;object-fit:contain;display:block;margin:0 auto;" />` : ""}
              <div style="font-size:0.82rem;font-weight:700;">مدرس: ${escHtml(course.instructorName || "-")}</div>
            ` : ""}
          </div>
          <div style="display:flex;align-items:center;gap:12px;">
            ${layout.showStamp && workspace?.stampImageBase64 ? `<img src="${escHtml(imgSrcFromBase64(workspace.stampImageBase64))}" style="width:74px;height:74px;object-fit:contain;" />` : ""}
            ${qrSvg ? `<div style="background:#fff;padding:4px;border-radius:6px;">${qrSvg}</div>` : ""}
          </div>
          <div style="min-width:140px;">
            ${layout.showDirectorSig ? `
              ${workspace?.directorSignatureBase64 ? `<img src="${escHtml(imgSrcFromBase64(workspace.directorSignatureBase64))}" style="max-height:48px;object-fit:contain;display:block;margin:0 auto;" />` : ""}
              <div style="font-size:0.82rem;font-weight:700;">مدیرعامل: ${escHtml(workspace?.directorName || "-")}</div>
            ` : ""}
          </div>
        </div>
      </div>
    `,
    `<button class="btn btn-outline" id="ctPrintClose">بستن</button>`
  );
  document.body.classList.add("printing-landscape-cert");
  document.getElementById("ctPrintGo").onclick = () => window.print();
  const desBtn = document.getElementById("ctOpenDesigner");
  if (desBtn) desBtn.onclick = () => showCertLayoutDesignerModal(state, actions, course, () => printTrainingCertificate(course, attendee, state, actions, backCb));
  const bkBtn = document.getElementById("ctPrintBack");
  if (bkBtn && backCb) bkBtn.onclick = backCb;
  document.getElementById("ctPrintClose").onclick = closeStudioModal;
}

export function printEquipmentQrSheet(equipmentList, state, actions) {
  openStudioModal(
    "چاپ برچسب QR تجهیزات و اموال اداری",
    `
      <div class="list-row no-print" style="margin-bottom:10px;">
        <button class="btn btn-primary btn-sm" id="eqQrPrintBtn">چاپ برگه‌های QR</button>
      </div>
      <div class="print-a4-sheet">
        <div class="grid-3">
          ${(equipmentList || []).map((eq) => `
            <div style="border:1.5px solid #06398a;border-radius:10px;padding:10px;display:flex;gap:10px;align-items:center;page-break-inside:avoid;">
              <div>${generateQrSvg(`PARHAM-ASSET|${eq.qrCode}`, 74)}</div>
              <div style="font-size:0.78rem;line-height:1.55;">
                <strong>${escHtml(eq.name)}</strong>
                <div>کد: <span style="direction:ltr;">${escHtml(eq.qrCode)}</span></div>
                ${eq.assetTag ? `<div>پلاک اموال: ${escHtml(eq.assetTag)}</div>` : ""}
                ${eq.modelSerial ? `<div>سریال: ${escHtml(eq.modelSerial)}</div>` : ""}
                ${eq.custodianName ? `<div>تحویل‌گیرنده: ${escHtml(eq.custodianName)}</div>` : ""}
                ${eq.calibrationExpiryShamsi ? `<div>انقضا کالیبراسیون: ${toPersianDigits(eq.calibrationExpiryShamsi)}</div>` : ""}
              </div>
            </div>
          `).join("")}
        </div>
      </div>
    `,
    `<button class="btn btn-outline" id="eqQrCloseBtn">بستن</button>`
  );
  document.getElementById("eqQrPrintBtn").onclick = () => window.print();
  document.getElementById("eqQrCloseBtn").onclick = closeStudioModal;
}

export function renderFinancialStatementsHtml(journals) {
  const fs = computeFinancialStatements(journals);
  return `
    <div class="grid-2">
      <div class="card">
        <strong style="display:block;margin-bottom:8px;">صورت سود و زیان دوره</strong>
        <div class="table-wrap">
          <table>
            <thead><tr><th>شرح حساب</th><th>مبلغ (ریال)</th></tr></thead>
            <tbody>
              ${fs.revenues.map((r) => `<tr><td>${escHtml(r.name)}</td><td style="color:var(--emerald);">${formatRial(r.netBalance, "")}</td></tr>`).join("")}
              <tr style="background:#f0fdf4;"><td><strong>جمع کل درآمدها</strong></td><td><strong>${formatRial(fs.totalRevenue)}</strong></td></tr>
              ${fs.expenses.map((r) => `<tr><td>${escHtml(r.name)}</td><td style="color:var(--crimson);">(${formatRial(r.netBalance, "")})</td></tr>`).join("")}
              <tr style="background:#fef2f2;"><td><strong>جمع کل هزینه‌ها</strong></td><td><strong>(${formatRial(fs.totalExpense)})</strong></td></tr>
              <tr style="background:#eef4fc;"><td><strong>سود (زیان) خالص دوره</strong></td><td><strong style="color:${fs.netProfit >= 0 ? "var(--emerald)" : "var(--crimson)"};">${formatRial(fs.netProfit)}</strong></td></tr>
            </tbody>
          </table>
        </div>
      </div>
      <div class="card">
        <strong style="display:block;margin-bottom:8px;">ترازنامه (وضعیت مالی)</strong>
        <div class="table-wrap">
          <table>
            <thead><tr><th>طبقه / حساب</th><th>مانده (ریال)</th></tr></thead>
            <tbody>
              ${fs.assets.map((r) => `<tr><td>[دارایی] ${escHtml(r.name)}</td><td>${formatRial(r.netBalance, "")}</td></tr>`).join("")}
              <tr style="background:#eef4fc;"><td><strong>جمع دارایی‌ها</strong></td><td><strong>${formatRial(fs.totalAssets)}</strong></td></tr>
              ${fs.liabilities.map((r) => `<tr><td>[بدهی] ${escHtml(r.name)}</td><td>${formatRial(r.netBalance, "")}</td></tr>`).join("")}
              ${fs.equities.map((r) => `<tr><td>[سرمایه] ${escHtml(r.name)}</td><td>${formatRial(r.code === "3200" ? -r.netBalance : r.netBalance, "")}</td></tr>`).join("")}
              <tr><td>[سرمایه] سود (زیان) دوره جاری</td><td>${formatRial(fs.netProfit, "")}</td></tr>
              <tr style="background:#f8fafc;"><td><strong>جمع بدهی‌ها و حقوق صاحبان سهام</strong></td><td><strong>${formatRial(fs.totalLiabilities + fs.totalEquity)}</strong></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `;
}

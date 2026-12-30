import { formatBrl, formatBrlCompact, escapeHtml } from "./store.js";

function polarToCartesian(cx, cy, r, angleDeg) {
  const rad = (angleDeg * Math.PI) / 180;
  return { x: cx + r * Math.cos(rad), y: cy + r * Math.sin(rad) };
}

function describeArc(cx, cy, r, startAngle, sweepAngle) {
  const clamped = Math.max(0.1, Math.min(359.9, sweepAngle));
  const start = polarToCartesian(cx, cy, r, startAngle);
  const end = polarToCartesian(cx, cy, r, startAngle + clamped);
  const largeArc = clamped > 180 ? 1 : 0;
  return `M ${start.x.toFixed(2)} ${start.y.toFixed(2)} A ${r} ${r} 0 ${largeArc} 1 ${end.x.toFixed(2)} ${end.y.toFixed(2)}`;
}

export function renderDualArcHero(metrics) {
  const size = 240;
  const cx = size / 2;
  const cy = size / 2;
  const startAngle = 140;
  const totalSweep = 260;
  const outerR = 96;
  const innerR = 72;

  const p1Sweep = totalSweep * metrics.phaseOneProgress;
  const p2Sweep = totalSweep * metrics.phaseTwoProgress;
  const masked = metrics.profile.hideBalances;

  return `
    <svg viewBox="0 0 ${size} ${size}" role="img" aria-label="Progresso das fases da meta">
      <defs>
        <linearGradient id="heroEmerald" x1="0%" y1="100%" x2="100%" y2="0%">
          <stop offset="0%" stop-color="#10B981"/>
          <stop offset="100%" stop-color="#34D399"/>
        </linearGradient>
        <linearGradient id="heroGold" x1="0%" y1="100%" x2="100%" y2="0%">
          <stop offset="0%" stop-color="#F59E0B"/>
          <stop offset="100%" stop-color="#FBBF24"/>
        </linearGradient>
      </defs>
      <path d="${describeArc(cx, cy, outerR, startAngle, totalSweep)}" fill="none" stroke="#212D3B" stroke-width="15" stroke-linecap="round"/>
      ${metrics.phaseOneProgress > 0 ? `<path d="${describeArc(cx, cy, outerR, startAngle, p1Sweep)}" fill="none" stroke="url(#heroEmerald)" stroke-width="15" stroke-linecap="round"/>` : ""}
      <path d="${describeArc(cx, cy, innerR, startAngle, totalSweep)}" fill="none" stroke="#212D3B" stroke-width="11" stroke-linecap="round"/>
      ${metrics.phaseTwoProgress > 0 ? `<path d="${describeArc(cx, cy, innerR, startAngle, p2Sweep)}" fill="none" stroke="url(#heroGold)" stroke-width="11" stroke-linecap="round"/>` : ""}
      <text x="${cx}" y="${cy - 8}" text-anchor="middle" fill="#F1F5F9" font-family="JetBrains Mono, monospace" font-weight="700" font-size="22">
        ${masked ? "R$ •••••" : formatBrlCompact(metrics.totalInvestedCents)}
      </text>
      <text x="${cx}" y="${cy + 14}" text-anchor="middle" fill="#94A3B8" font-family="Plus Jakarta Sans, sans-serif" font-size="12">
        de ${formatBrlCompact(metrics.totalTargetCents)}
      </text>
      <text x="${cx}" y="${cy + 36}" text-anchor="middle" fill="#34D399" font-family="JetBrains Mono, monospace" font-weight="700" font-size="12">
        ${Math.round(metrics.overallProgress * 100)}% concluído
      </text>
    </svg>
  `;
}

export function renderMonthlyBarChart(metrics) {
  const bars = metrics.monthlyBars;
  const w = 640;
  const h = 230;
  const pad = { top: 20, right: 18, bottom: 36, left: 56 };
  const innerW = w - pad.left - pad.right;
  const innerH = h - pad.top - pad.bottom;

  const goal = metrics.profile.monthlyGoalCents;
  const maxVal = Math.max(goal * 1.2, ...bars.map((b) => b.totalCents), 10000);
  const stepW = innerW / Math.max(1, bars.length);
  const barW = Math.min(38, stepW * 0.56);

  const yFor = (val) => pad.top + innerH - (val / maxVal) * innerH;
  const goalY = yFor(goal);

  const gridLines = [0, 0.25, 0.5, 0.75, 1].map((t) => {
    const val = maxVal * t;
    const y = yFor(val);
    return `
      <line x1="${pad.left}" y1="${y}" x2="${w - pad.right}" y2="${y}" stroke="#1D2733" stroke-width="1"/>
      <text x="${pad.left - 8}" y="${y + 4}" text-anchor="end" fill="#64748B" font-family="JetBrains Mono, monospace" font-size="10">${formatBrlCompact(val)}</text>
    `;
  }).join("");

  const rects = bars.map((b, i) => {
    const x = pad.left + stepW * i + (stepW - barW) / 2;
    const y = yFor(b.totalCents);
    const barH = Math.max(b.totalCents > 0 ? 4 : 0, pad.top + innerH - y);
    const hitGoal = b.totalCents >= goal;
    const color = hitGoal ? "#34D399" : b.totalCents > 0 ? "#38BDF8" : "#212D3B";
    return `
      <rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${barH.toFixed(1)}" rx="6" fill="${color}">
        <title>${escapeHtml(b.label)}: ${formatBrl(b.totalCents)}</title>
      </rect>
      <text x="${(x + barW / 2).toFixed(1)}" y="${h - 14}" text-anchor="middle" fill="#94A3B8" font-family="JetBrains Mono, monospace" font-size="10">${escapeHtml(b.label)}</text>
    `;
  }).join("");

  return `
    <svg class="chart-svg" viewBox="0 0 ${w} ${h}" role="img" aria-label="Investimentos mensais comparados à meta">
      ${gridLines}
      <line x1="${pad.left}" y1="${goalY.toFixed(1)}" x2="${w - pad.right}" y2="${goalY.toFixed(1)}" stroke="#FBBF24" stroke-width="1.5" stroke-dasharray="5 5"/>
      <text x="${w - pad.right}" y="${Math.max(12, goalY - 6).toFixed(1)}" text-anchor="end" fill="#FBBF24" font-family="JetBrains Mono, monospace" font-size="10">Meta ${formatBrlCompact(goal)}</text>
      ${rects}
    </svg>
  `;
}

export function renderCumulativeAreaChart(metrics) {
  const bars = metrics.monthlyBars;
  const w = 640;
  const h = 230;
  const pad = { top: 22, right: 20, bottom: 36, left: 56 };
  const innerW = w - pad.left - pad.right;
  const innerH = h - pad.top - pad.bottom;

  const lastCum = bars[bars.length - 1]?.cumulativeCents || 0;
  const maxVal = Math.max(metrics.totalTargetCents * 0.5, lastCum * 1.15, 10000);
  const yFor = (val) => pad.top + innerH - (val / maxVal) * innerH;
  const xFor = (i) => pad.left + (bars.length <= 1 ? innerW / 2 : (i / (bars.length - 1)) * innerW);

  const pts = bars.map((b, i) => `${xFor(i).toFixed(1)},${yFor(b.cumulativeCents).toFixed(1)}`);
  const linePath = pts.length ? `M ${pts.join(" L ")}` : "";
  const areaPath = pts.length
    ? `${linePath} L ${xFor(bars.length - 1).toFixed(1)},${(pad.top + innerH).toFixed(1)} L ${xFor(0).toFixed(1)},${(pad.top + innerH).toFixed(1)} Z`
    : "";

  const gridLines = [0, 0.25, 0.5, 0.75, 1].map((t) => {
    const val = maxVal * t;
    const y = yFor(val);
    return `
      <line x1="${pad.left}" y1="${y}" x2="${w - pad.right}" y2="${y}" stroke="#1D2733" stroke-width="1"/>
      <text x="${pad.left - 8}" y="${y + 4}" text-anchor="end" fill="#64748B" font-family="JetBrains Mono, monospace" font-size="10">${formatBrlCompact(val)}</text>
    `;
  }).join("");

  const dots = bars.map((b, i) => `
    <circle cx="${xFor(i).toFixed(1)}" cy="${yFor(b.cumulativeCents).toFixed(1)}" r="4" fill="#34D399" stroke="#0A0E12" stroke-width="2">
      <title>${escapeHtml(b.label)}: ${formatBrl(b.cumulativeCents)}</title>
    </circle>
    <text x="${xFor(i).toFixed(1)}" y="${h - 14}" text-anchor="middle" fill="#94A3B8" font-family="JetBrains Mono, monospace" font-size="10">${escapeHtml(b.label)}</text>
  `).join("");

  const goalLine = metrics.totalTargetCents <= maxVal
    ? `<line x1="${pad.left}" y1="${yFor(metrics.totalTargetCents).toFixed(1)}" x2="${w - pad.right}" y2="${yFor(metrics.totalTargetCents).toFixed(1)}" stroke="#FBBF24" stroke-width="1.5" stroke-dasharray="5 5"/>`
    : "";

  return `
    <svg class="chart-svg" viewBox="0 0 ${w} ${h}" role="img" aria-label="Evolução acumulada do patrimônio">
      <defs>
        <linearGradient id="cumAreaGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#10B981" stop-opacity="0.38"/>
          <stop offset="100%" stop-color="#10B981" stop-opacity="0.02"/>
        </linearGradient>
      </defs>
      ${gridLines}
      ${goalLine}
      ${areaPath ? `<path d="${areaPath}" fill="url(#cumAreaGrad)"/>` : ""}
      ${linePath ? `<path d="${linePath}" fill="none" stroke="#34D399" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>` : ""}
      ${dots}
    </svg>
  `;
}

export function renderCategoryDonut(metrics) {
  const slices = metrics.categorySlices;
  const size = 210;
  const cx = size / 2;
  const cy = size / 2;
  const r = 74;
  const circumference = 2 * Math.PI * r;

  if (!slices.length) {
    return `
      <svg viewBox="0 0 ${size} ${size}" style="width:190px;height:190px;margin:0 auto;display:block">
        <circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="#212D3B" stroke-width="22"/>
        <text x="${cx}" y="${cy + 5}" text-anchor="middle" fill="#64748B" font-size="12" font-family="Plus Jakarta Sans, sans-serif">Sem investimentos</text>
      </svg>
    `;
  }

  let offset = 0;
  const arcs = slices.map((s) => {
    const dash = Math.max(2, s.fraction * circumference);
    const el = `<circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${s.category.color}" stroke-width="22" stroke-dasharray="${dash.toFixed(2)} ${circumference.toFixed(2)}" stroke-dashoffset="${(-offset).toFixed(2)}" transform="rotate(-90 ${cx} ${cy})"><title>${escapeHtml(s.category.name)}: ${formatBrl(s.amountCents)}</title></circle>`;
    offset += dash;
    return el;
  }).join("");

  return `
    <svg viewBox="0 0 ${size} ${size}" style="width:190px;height:190px;margin:0 auto;display:block" role="img" aria-label="Distribuição da carteira">
      <circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="#18212C" stroke-width="22"/>
      ${arcs}
      <text x="${cx}" y="${cy - 4}" text-anchor="middle" fill="#94A3B8" font-size="10" font-family="Plus Jakarta Sans, sans-serif">TOTAL</text>
      <text x="${cx}" y="${cy + 14}" text-anchor="middle" fill="#F1F5F9" font-size="14" font-weight="700" font-family="JetBrains Mono, monospace">
        ${metrics.profile.hideBalances ? "••••" : formatBrlCompact(metrics.totalInvestedCents)}
      </text>
    </svg>
  `;
}

export function renderSimulatorCurves(suite, totalTargetCents, phaseOneTargetCents) {
  const curves = [
    suite.customScenario,
    suite.boostScenario,
    suite.yieldScenario,
    suite.zeroYieldScenario
  ];
  const maxMonths = Math.max(
    12,
    Math.min(60, ...curves.map((c) => Math.max(12, c.points[c.points.length - 1]?.monthIndex || 12)))
  );
  const longestMonths = Math.max(12, ...curves.map((c) => c.points[c.points.length - 1]?.monthIndex || 12));
  const chartMonths = Math.min(60, Math.max(maxMonths, longestMonths));

  const maxBal = Math.max(
    totalTargetCents * 1.12,
    ...curves.flatMap((c) => c.points.filter((p) => p.monthIndex <= chartMonths).map((p) => p.balanceCents))
  );

  const w = 680;
  const h = 260;
  const pad = { top: 22, right: 20, bottom: 38, left: 60 };
  const innerW = w - pad.left - pad.right;
  const innerH = h - pad.top - pad.bottom;

  const xFor = (m) => pad.left + (m / Math.max(1, chartMonths)) * innerW;
  const yFor = (val) => pad.top + innerH - (val / Math.max(1, maxBal)) * innerH;

  const grid = [0, 0.25, 0.5, 0.75, 1].map((t) => {
    const val = maxBal * t;
    const y = yFor(val);
    return `
      <line x1="${pad.left}" y1="${y}" x2="${w - pad.right}" y2="${y}" stroke="#1D2733" stroke-width="1"/>
      <text x="${pad.left - 8}" y="${y + 4}" text-anchor="end" fill="#64748B" font-family="JetBrains Mono, monospace" font-size="10">${formatBrlCompact(val)}</text>
    `;
  }).join("");

  const xTicks = [0, Math.round(chartMonths * 0.25), Math.round(chartMonths * 0.5), Math.round(chartMonths * 0.75), chartMonths]
    .filter((v, idx, arr) => arr.indexOf(v) === idx)
    .map((m) => `<text x="${xFor(m).toFixed(1)}" y="${h - 14}" text-anchor="middle" fill="#94A3B8" font-family="JetBrains Mono, monospace" font-size="10">${m === 0 ? "Hoje" : `${m}m`}</text>`)
    .join("");

  const targetY = yFor(totalTargetCents);
  const p1Y = yFor(phaseOneTargetCents);

  const paths = curves.map((sc) => {
    const filtered = sc.points.filter((p) => p.monthIndex <= chartMonths);
    if (!filtered.length) return "";
    const d = "M " + filtered.map((p) => `${xFor(p.monthIndex).toFixed(1)},${yFor(p.balanceCents).toFixed(1)}`).join(" L ");
    const isMain = sc.id === "custom";
    const dash = sc.id === "zero" ? `stroke-dasharray="5 5"` : "";
    return `<path d="${d}" fill="none" stroke="${sc.color}" stroke-width="${isMain ? 3 : 2}" ${dash} stroke-linecap="round" stroke-linejoin="round"><title>${escapeHtml(sc.title)}: ${sc.completionDateLabel}</title></path>`;
  }).join("");

  return `
    <svg class="chart-svg" viewBox="0 0 ${w} ${h}" role="img" aria-label="Curvas comparativas de simulação">
      ${grid}
      ${phaseOneTargetCents > 0 && phaseOneTargetCents < totalTargetCents
        ? `<line x1="${pad.left}" y1="${p1Y.toFixed(1)}" x2="${w - pad.right}" y2="${p1Y.toFixed(1)}" stroke="#10B981" stroke-opacity="0.4" stroke-width="1.2" stroke-dasharray="4 4"/>`
        : ""}
      <line x1="${pad.left}" y1="${targetY.toFixed(1)}" x2="${w - pad.right}" y2="${targetY.toFixed(1)}" stroke="#FBBF24" stroke-width="1.6" stroke-dasharray="6 4"/>
      <text x="${w - pad.right}" y="${Math.max(13, targetY - 6).toFixed(1)}" text-anchor="end" fill="#FBBF24" font-family="JetBrains Mono, monospace" font-size="10">Meta ${formatBrlCompact(totalTargetCents)}</text>
      ${paths}
      ${xTicks}
    </svg>
    <div class="chip-row" style="margin-top:8px">
      ${curves.map((c) => `
        <span class="badge badge-muted">
          <span class="cat-dot" style="background:${c.color};width:8px;height:8px"></span>
          ${escapeHtml(c.title)} • ${escapeHtml(c.completionDateLabel)}
        </span>
      `).join("")}
    </div>
  `;
}

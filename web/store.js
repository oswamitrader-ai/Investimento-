export const ASSET_CATEGORIES = [
  { id: "TESOURO_SELIC", name: "Tesouro Selic", short: "Tesouro", color: "#2E7D63" },
  { id: "CDB_RENDA_FIXA", name: "CDB / Renda Fixa", short: "CDB / RF", color: "#5E849F" },
  { id: "LCI_LCA", name: "LCI / LCA", short: "LCI/LCA", color: "#7C96B0" },
  { id: "FIIS", name: "Fundos Imobiliários", short: "FIIs", color: "#B89B5E" },
  { id: "ACOES", name: "Ações & ETFs", short: "Ações", color: "#8478A6" },
  { id: "CRIPTO", name: "Criptomoedas", short: "Cripto", color: "#A87C5C" },
  { id: "CAIXINHA", name: "Caixinha / Reserva", short: "Caixinha", color: "#4C9A96" },
  { id: "OUTROS", name: "Outros Ativos", short: "Outros", color: "#7A8592" }
];

export const INVESTOR_PROFILES = [
  { id: "CONSERVADOR", name: "Conservador", desc: "Foco em liquidez, Tesouro Selic e CDBs com proteção." },
  { id: "MODERADO", name: "Moderado", desc: "Equilíbrio entre renda fixa, FIIs e crescimento gradual." },
  { id: "ARROJADO", name: "Arrojado", desc: "Maior exposição a renda variável pensando no longo prazo." }
];

export const TARGET_DEPOSIT_MAX = 141;
export const MONTHS_IN_PLAN = 12;

const STORAGE_KEY = "meta10k_web_state_v1";

const MONTH_NAMES = ["Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"];

export function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

export function uid(prefix = "id") {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return `${prefix}_${crypto.randomUUID().slice(0, 8)}`;
  }
  return `${prefix}_${Math.random().toString(36).slice(2, 10)}`;
}

export function currentMonthKey(date = new Date()) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  return `${y}-${m}`;
}

export function formatMonthLabel(monthKey) {
  const parts = String(monthKey || "").split("-");
  if (parts.length !== 2) return monthKey;
  const mIdx = Math.max(0, Math.min(11, parseInt(parts[1], 10) - 1));
  return `${MONTH_NAMES[mIdx]}/${parts[0].slice(-2)}`;
}

export function formatBrl(cents) {
  return (Number(cents || 0) / 100).toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}

export function formatBrlWhole(cents) {
  return (Number(cents || 0) / 100).toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
    minimumFractionDigits: 0,
    maximumFractionDigits: 0
  });
}

export function formatBrlCompact(cents) {
  const v = Number(cents || 0) / 100;
  if (v >= 1000) {
    const k = v / 1000;
    return k % 1 === 0 ? `R$ ${k.toFixed(0)}k` : `R$ ${k.toFixed(1).replace(".", ",")}k`;
  }
  return formatBrlWhole(cents);
}

export function formatDateShort(ms) {
  const d = new Date(ms);
  return d.toLocaleDateString("pt-BR", { day: "2-digit", month: "short", year: "numeric" });
}

export function dateInputToMillis(dateStr) {
  if (!dateStr) return Date.now();
  const [y, m, d] = dateStr.split("-").map(Number);
  if (!y || !m || !d) return Date.now();
  return new Date(y, m - 1, d, 12, 0, 0).getTime();
}

export function millisToDateInput(ms) {
  const d = new Date(ms);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function monthKeyToMillis(monthKey) {
  if (monthKey === currentMonthKey()) return Date.now();
  const [y, m] = String(monthKey).split("-").map(Number);
  if (!y || !m) return Date.now();
  return new Date(y, m - 1, 15, 12, 0, 0).getTime();
}

export function getCategory(catId) {
  return ASSET_CATEGORIES.find((c) => c.id === catId) || ASSET_CATEGORIES[0];
}

export function getInvestorProfile(id) {
  return INVESTOR_PROFILES.find((p) => p.id === id) || INVESTOR_PROFILES[1];
}

export function createDefaultState() {
  return {
    profile: {
      investorName: "",
      payerEmail: "",
      investorProfile: "MODERADO",
      goalPhases: [
        { id: "phase_1", title: "Primeiros investimentos", targetCents: 500000 },
        { id: "phase_2", title: "Segunda etapa", targetCents: 500000 }
      ],
      targetYear: 2027,
      monthlyGoalCents: 45000,
      defaultCategory: "TESOURO_SELIC",
      enabledCategories: ASSET_CATEGORIES.map((c) => c.id),
      customAssetTypes: [],
      hideBalances: false,
      completedDeposits: [],
      monthlyPlanStartKey: currentMonthKey(),
      skippedMonths: []
    },
    contributions: [],
    tips: []
  };
}

function sanitizeState(raw) {
  const fallback = createDefaultState();
  if (!raw || typeof raw !== "object") return fallback;
  const p = raw.profile || {};

  const phases = Array.isArray(p.goalPhases)
    ? p.goalPhases
        .filter((item) => item && Number(item.targetCents) >= 10000)
        .slice(0, 10)
        .map((item, idx) => ({
          id: String(item.id || `phase_${idx + 1}`).slice(0, 40),
          title: String(item.title || `Fase ${idx + 1}`).trim().slice(0, 50) || `Fase ${idx + 1}`,
          targetCents: Math.round(Number(item.targetCents))
        }))
    : [];

  const validCatIds = ASSET_CATEGORIES.map((c) => c.id);
  const enabledCats = Array.isArray(p.enabledCategories)
    ? [...new Set(p.enabledCategories.filter((c) => validCatIds.includes(c)))]
    : validCatIds;
  const safeEnabled = enabledCats.length ? enabledCats : ["TESOURO_SELIC"];
  const safeDefault = safeEnabled.includes(p.defaultCategory) ? p.defaultCategory : safeEnabled[0];

  const completedDeposits = Array.isArray(p.completedDeposits)
    ? [...new Set(p.completedDeposits.map(Number).filter((n) => Number.isInteger(n) && n >= 1 && n <= TARGET_DEPOSIT_MAX))].sort((a, b) => a - b)
    : [];

  const skippedMonths = Array.isArray(p.skippedMonths)
    ? [...new Set(p.skippedMonths.filter((s) => /^\d{4}-\d{2}$/.test(String(s))))].sort().slice(0, 24)
    : [];

  const contributions = Array.isArray(raw.contributions)
    ? raw.contributions
        .filter((c) => c && Number(c.amountCents) > 0)
        .map((c) => {
          const ms = Number(c.investedDateMillis) || Date.now();
          return {
            id: String(c.id || uid("c")),
            amountCents: Math.round(Number(c.amountCents)),
            category: validCatIds.includes(c.category) ? c.category : "TESOURO_SELIC",
            phase: c.phase === "META_2027" ? "META_2027" : "BASE_5K",
            note: String(c.note || "").trim().slice(0, 120),
            investedDateMillis: ms,
            monthKey: /^\d{4}-\d{2}$/.test(String(c.monthKey || "")) ? c.monthKey : currentMonthKey(new Date(ms))
          };
        })
        .sort((a, b) => b.investedDateMillis - a.investedDateMillis)
    : [];

  const tips = Array.isArray(raw.tips)
    ? raw.tips.slice(0, 60).map((t) => ({
        id: String(t.id || uid("tip")),
        title: String(t.title || "Dica de investimento").slice(0, 120),
        summary: String(t.summary || "").slice(0, 800),
        actionStep: String(t.actionStep || "").slice(0, 400),
        focusTopic: String(t.focusTopic || "Estratégia").slice(0, 80),
        estimatedImpact: String(t.estimatedImpact || "").slice(0, 120),
        bookmarked: Boolean(t.bookmarked),
        createdAt: Number(t.createdAt) || Date.now()
      }))
    : [];

  return {
    profile: {
      investorName: String(p.investorName || "").trim().slice(0, 60),
      payerEmail: String(p.payerEmail || "").trim().slice(0, 120),
      investorProfile: INVESTOR_PROFILES.some((ip) => ip.id === p.investorProfile) ? p.investorProfile : "MODERADO",
      goalPhases: phases.length ? phases : fallback.profile.goalPhases,
      targetYear: Math.max(2026, Math.min(2050, parseInt(p.targetYear, 10) || 2027)),
      monthlyGoalCents: Math.max(100, Math.round(Number(p.monthlyGoalCents) || 45000)),
      defaultCategory: safeDefault,
      enabledCategories: safeEnabled,
      customAssetTypes: Array.isArray(p.customAssetTypes)
        ? [...new Set(p.customAssetTypes.map((s) => String(s || "").trim().slice(0, 40)).filter(Boolean))].slice(0, 20)
        : [],
      hideBalances: Boolean(p.hideBalances),
      completedDeposits,
      monthlyPlanStartKey: /^\d{4}-\d{2}$/.test(String(p.monthlyPlanStartKey || "")) ? p.monthlyPlanStartKey : currentMonthKey(),
      skippedMonths
    },
    contributions,
    tips
  };
}

export function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return createDefaultState();
    return sanitizeState(JSON.parse(raw));
  } catch {
    return createDefaultState();
  }
}

export function saveState(state) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {
    // Ignore quota errors gracefully
  }
}

export function importStateJson(jsonStr) {
  const parsed = JSON.parse(jsonStr);
  return sanitizeState(parsed);
}

export function createDemoContributions() {
  const now = Date.now();
  const day = 86400000;
  const items = [
    { delta: 120, cents: 45000, cat: "TESOURO_SELIC", phase: "BASE_5K", note: "Investimento inicial de exemplo" },
    { delta: 90, cents: 55000, cat: "CDB_RENDA_FIXA", phase: "BASE_5K", note: "CDB liquidez diária" },
    { delta: 60, cents: 48000, cat: "LCI_LCA", phase: "BASE_5K", note: "Isento de IR" },
    { delta: 30, cents: 42000, cat: "FIIS", phase: "BASE_5K", note: "Dividendos reinvestidos" },
    { delta: 4, cents: 24400, cat: "TESOURO_SELIC", phase: "BASE_5K", note: "Investimento parcial do mês" }
  ];
  return items.map((it) => {
    const ms = now - it.delta * day;
    return {
      id: uid("c"),
      amountCents: it.cents,
      category: it.cat,
      phase: it.phase,
      note: it.note,
      investedDateMillis: ms,
      monthKey: currentMonthKey(new Date(ms))
    };
  });
}

function buildRollingMonthKeys(existingKeys) {
  const now = new Date();
  const keys = new Set(existingKeys);
  for (let i = 0; i < 6; i++) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
    keys.add(currentMonthKey(d));
  }
  return [...keys].sort();
}

export function computeMetrics(state) {
  const { profile, contributions } = state;
  const phases = profile.goalPhases.length ? profile.goalPhases : createDefaultState().profile.goalPhases;
  const phaseOneTargetCents = phases[0].targetCents;
  const phaseTwoTargetCents = phases.slice(1).reduce((sum, p) => sum + p.targetCents, 0);
  const totalTargetCents = Math.max(1, phaseOneTargetCents + phaseTwoTargetCents);

  const totalInvestedCents = contributions.reduce((sum, c) => sum + c.amountCents, 0);
  const phaseOneInvestedCents = Math.min(totalInvestedCents, phaseOneTargetCents);
  const phaseTwoInvestedCents = Math.min(Math.max(0, totalInvestedCents - phaseOneTargetCents), phaseTwoTargetCents);

  const phaseOneProgress = Math.max(0, Math.min(1, phaseOneInvestedCents / Math.max(1, phaseOneTargetCents)));
  const phaseTwoProgress = phaseTwoTargetCents > 0
    ? Math.max(0, Math.min(1, phaseTwoInvestedCents / phaseTwoTargetCents))
    : 1;
  const overallProgress = Math.max(0, Math.min(1, totalInvestedCents / totalTargetCents));

  const thisMonthKey = currentMonthKey();
  const groupedByMonth = {};
  for (const c of contributions) {
    groupedByMonth[c.monthKey] = (groupedByMonth[c.monthKey] || 0) + c.amountCents;
  }
  const currentMonthCents = groupedByMonth[thisMonthKey] || 0;

  const sortedKeys = buildRollingMonthKeys(Object.keys(groupedByMonth));
  let running = 0;
  const monthlyBars = sortedKeys.map((monthKey) => {
    const totalCents = groupedByMonth[monthKey] || 0;
    running += totalCents;
    return {
      monthKey,
      label: formatMonthLabel(monthKey),
      totalCents,
      cumulativeCents: running
    };
  });

  const catTotals = {};
  for (const c of contributions) {
    catTotals[c.category] = (catTotals[c.category] || 0) + c.amountCents;
  }
  const categorySlices = totalInvestedCents > 0
    ? Object.entries(catTotals)
        .map(([catId, amountCents]) => ({
          category: getCategory(catId),
          amountCents,
          fraction: amountCents / totalInvestedCents
        }))
        .sort((a, b) => b.amountCents - a.amountCents)
    : [];

  const activeMonths = Object.keys(groupedByMonth).length;
  const averageMonthlyCents = activeMonths > 0 ? Math.round(totalInvestedCents / activeMonths) : profile.monthlyGoalCents;
  const remainingCents = Math.max(0, totalTargetCents - totalInvestedCents);
  const paceBasis = averageMonthlyCents > 0 ? averageMonthlyCents : profile.monthlyGoalCents;
  const estimatedMonthsRemaining = remainingCents === 0
    ? 0
    : paceBasis > 0
      ? Math.ceil(remainingCents / paceBasis)
      : null;

  return {
    profile,
    phases,
    contributions,
    groupedByMonth,
    totalTargetCents,
    phaseOneTargetCents,
    phaseTwoTargetCents,
    totalInvestedCents,
    phaseOneInvestedCents,
    phaseTwoInvestedCents,
    phaseOneProgress,
    phaseTwoProgress,
    overallProgress,
    currentMonthCents,
    monthlyBars,
    categorySlices,
    activeMonths,
    averageMonthlyCents,
    estimatedMonthsRemaining
  };
}

export function buildMonthlyFlexiblePlan(metrics) {
  const { profile, totalTargetCents, totalInvestedCents, groupedByMonth } = metrics;
  const startParts = String(profile.monthlyPlanStartKey || currentMonthKey()).split("-").map(Number);
  const startDate = new Date(startParts[0] || new Date().getFullYear(), (startParts[1] || 1) - 1, 1);
  const nowKey = currentMonthKey();
  const skippedSet = new Set(profile.skippedMonths || []);

  const planKeys = [];
  for (let i = 0; i < MONTHS_IN_PLAN; i++) {
    const d = new Date(startDate.getFullYear(), startDate.getMonth() + i, 1);
    planKeys.push(currentMonthKey(d));
  }

  const remainingTargetCents = Math.max(0, totalTargetCents - totalInvestedCents);
  const activeRemainingKeys = planKeys.filter((k) => k >= nowKey && !skippedSet.has(k));
  const futureAfterCurrentKeys = activeRemainingKeys.filter((k) => k > nowKey);

  // Baseline suggested quota for remaining active months
  const currentMonthInvested = groupedByMonth[nowKey] || 0;
  const totalPoolWithoutCurrent = remainingTargetCents + currentMonthInvested;
  const currentQuotaCents = remainingTargetCents === 0
    ? 0
    : activeRemainingKeys.length > 0
      ? Math.ceil(totalPoolWithoutCurrent / activeRemainingKeys.length / 100) * 100
      : remainingTargetCents;

  const currentMonthRemainingCents = Math.max(0, currentQuotaCents - currentMonthInvested);
  const isCurrentMonthCompleted = currentMonthInvested > 0 && currentMonthRemainingCents === 0;
  const isCurrentMonthPartial = currentMonthInvested > 0 && currentMonthRemainingCents > 0;

  const dynamicSuggestedCents = isCurrentMonthPartial
    ? currentMonthRemainingCents
    : remainingTargetCents === 0
      ? 0
      : futureAfterCurrentKeys.length > 0 && isCurrentMonthCompleted
        ? Math.ceil(remainingTargetCents / futureAfterCurrentKeys.length / 100) * 100
        : currentQuotaCents;

  let missedMonthsCount = 0;
  let investedMonthsCount = 0;

  const slots = planKeys.map((monthKey) => {
    const investedCents = groupedByMonth[monthKey] || 0;
    const isCurrent = monthKey === nowKey;
    const isPast = monthKey < nowKey;
    const isSkippedExplicit = skippedSet.has(monthKey);
    const isInvested = investedCents > 0;
    const isMissed = !isInvested && (isSkippedExplicit || isPast);
    const targetCents = isCurrent ? currentQuotaCents : dynamicSuggestedCents;
    const remainingCents = Math.max(0, targetCents - investedCents);
    const isPartial = isInvested && isCurrent && remainingCents > 0;
    const isCompleted = isInvested && (!isCurrent || remainingCents === 0);

    if (isMissed) missedMonthsCount++;
    if (isInvested) investedMonthsCount++;

    return {
      monthKey,
      label: formatMonthLabel(monthKey),
      investedCents,
      targetCents,
      remainingCents,
      isCurrent,
      isPast,
      isSkippedExplicit,
      isMissed,
      isInvested,
      isPartial,
      isCompleted
    };
  });

  return {
    slots,
    currentMonthKey: nowKey,
    currentMonthQuotaCents: currentQuotaCents,
    currentMonthInvestedCents: currentMonthInvested,
    currentMonthRemainingCents,
    isCurrentMonthPartial,
    isCurrentMonthCompleted,
    dynamicSuggestedCents,
    remainingTargetCents,
    activeRemainingMonths: activeRemainingKeys.length,
    missedMonthsCount,
    investedMonthsCount
  };
}

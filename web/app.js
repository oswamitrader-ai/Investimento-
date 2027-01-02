import {
  ASSET_CATEGORIES,
  INVESTOR_PROFILES,
  TARGET_DEPOSIT_MAX,
  buildMonthlyFlexiblePlan,
  computeMetrics,
  createDefaultState,
  createDemoContributions,
  currentMonthKey,
  dateInputToMillis,
  escapeHtml,
  formatBrl,
  formatBrlCompact,
  formatBrlWhole,
  formatDateShort,
  formatMonthLabel,
  getCategory,
  getInvestorProfile,
  importStateJson,
  loadState,
  millisToDateInput,
  monthKeyToMillis,
  saveState,
  uid
} from "./store.js";
import {
  answerStrategistQuestion,
  buildSimulationSuite,
  generateLocalTip
} from "./simulator.js";
import {
  renderCategoryDonut,
  renderCumulativeAreaChart,
  renderDualArcHero,
  renderMonthlyBarChart,
  renderSimulatorCurves
} from "./charts.js";
import {
  ensureUserProfileDoc,
  observeAuth,
  pushCreateContribution,
  pushCreateTip,
  pushDeleteContribution,
  pushDeleteTip,
  pushProfileUpdate,
  pushToggleTipBookmark,
  pushUpdateContribution,
  signInWithGoogleWeb,
  signOutWeb,
  subscribeUserData
} from "./firebase-sync.js";

const ICONS = {
  overview: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/></svg>`,
  charts: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v18h18"/><path d="M7 16v-4"/><path d="M12 16V8"/><path d="M17 16v-6"/></svg>`,
  mentor: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2z"/></svg>`,
  goals: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 21V4h11l-2 4 2 4H4"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.85 1 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  eye: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>`,
  eyeOff: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"/><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/><line x1="1" y1="1" x2="23" y2="23"/></svg>`,
  edit: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>`,
  trash: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14H6L5 6"/><path d="M10 11v6M14 11v6"/><path d="M9 6V4h6v2"/></svg>`,
  bookmark: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>`,
  bookmarkFill: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>`,
  plus: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>`,
  search: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>`,
  calendar: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
  trendingUp: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/></svg>`,
  award: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89L17 22l-5-3-5 3 1.523-9.11"/></svg>`,
  checkCircle: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>`,
  flag: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>`,
  sparkles: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2z"/></svg>`,
  insights: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v18h18"/><path d="M7 15l4-4 4 3 5-6"/></svg>`,
  chevronRight: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>`,
  user: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>`,
  cloudOk: `<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 10h-1.26A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10z"/></svg>`,
  receipt: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1-2-1z"/><line x1="8" y1="8" x2="16" y2="8"/><line x1="8" y1="12" x2="16" y2="12"/><line x1="8" y1="16" x2="13" y2="16"/></svg>`,
  verified: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>`,
  download: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`,
  sort: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="15" y2="12"/><line x1="3" y1="18" x2="9" y2="18"/></svg>`,
  copy: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>`,
  wallet: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12V7H5a2 2 0 0 1 0-4h14v4"/><path d="M3 5v14a2 2 0 0 0 2 2h16v-5"/><path d="M18 12a2 2 0 0 0 0 4h4v-4Z"/></svg>`
};

const TABS = [
  { id: "overview", label: "Painel", icon: ICONS.overview },
  { id: "charts", label: "Gráficos", icon: ICONS.charts },
  { id: "mentor", label: "Análise", icon: ICONS.mentor },
  { id: "goals", label: "Metas", icon: ICONS.goals },
  { id: "transactions", label: "Transações", icon: ICONS.receipt },
  { id: "settings", label: "Ajustes", icon: ICONS.settings }
];

const DEPOSIT_RANGES = [
  { id: "1-40", label: "1–40", min: 1, max: 40 },
  { id: "41-80", label: "41–80", min: 41, max: 80 },
  { id: "81-120", label: "81–120", min: 81, max: 120 },
  { id: "121-141", label: "121–141", min: 121, max: 141 },
  { id: "all", label: "Todos", min: 1, max: 141 }
];

let state = loadState();
let currentTab = "overview";
let calendarMode = "141"; // "141" | "monthly"
let depositRange = "1-40";
let depositFilter = "all"; // "all" | "pending" | "done"
let depositSearch = "";
let historyFilter = "ALL"; // ALL | MP | <category id>
let historySearch = "";
let historyShowAll = false;
let mentorSubTab = "simulator"; // "simulator" | "chat" | "tips"
let selectedSimScenarioId = "custom";
let customTipTopic = "Acelerar primeiros 5 mil";
let customTipQuestion = "";
let txSearch = "";
let txOriginFilter = "ALL"; // ALL | MP | PIX | 141 | MONTHLY | MANUAL
let txCatFilter = "ALL";
let txSortMode = "NEWEST"; // NEWEST | OLDEST | HIGHEST | LOWEST
let profileSavedFeedback = false;
let profileSavedTimer = null;
let editingContribId = null;

// Ephemeral simulator state
let simParams = {
  monthlyContributionCents: state.profile.monthlyGoalCents,
  annualYieldPercent: 11.0,
  annualBonusCents: 0,
  oneTimeBoostCents: 0,
  annualStepUpPercent: 5,
  skippedMonthsPerYear: 0
};

// Ephemeral goals draft state
let goalsDraft = null;
let chatMessages = [
  {
    isUser: false,
    text: "Olá! Sou seu estrategista Meta 10K. Pergunte sobre prazo, quanto investir por mês para bater em 12 meses, impacto de pular meses, juros compostos ou metas semanal e diária."
  }
];

const appContent = document.getElementById("appContent");
const sidebarNav = document.getElementById("sidebarNav");
const bottomNav = document.getElementById("bottomNav");
const topbarTitle = document.getElementById("topbarTitle");
const topbarSubtitle = document.getElementById("topbarSubtitle");
const togglePrivacyBtn = document.getElementById("togglePrivacyBtn");
const openTransactionsTopBtn = document.getElementById("openTransactionsTopBtn");
const openSettingsTopBtn = document.getElementById("openSettingsTopBtn");
const topbarSyncPill = document.getElementById("topbarSyncPill");
const fabAddBtn = document.getElementById("fabAddBtn");
const toastEl = document.getElementById("toast");
const txDetailModal = document.getElementById("txDetailModal");
const txDetailModalBody = document.getElementById("txDetailModalBody");
const closeTxDetailModalBtn = document.getElementById("closeTxDetailModal");

// Sync & Checkout DOM refs
const syncStatusDot = document.getElementById("syncStatusDot");
const syncStatusText = document.getElementById("syncStatusText");
const syncStatusSub = document.getElementById("syncStatusSub");
const sidebarAuthBtn = document.getElementById("sidebarAuthBtn");
const checkoutModal = document.getElementById("checkoutModal");
const checkoutModalBody = document.getElementById("checkoutModalBody");

// Firebase Auth / Sync state
let currentUser = null;
let unsubscribeFirestore = null;
let cloudSyncReady = false;

// Mercado Pago Checkout modal state
const CHECKOUT_DRAFT_KEY = "meta10k_web_pending_checkout_v1";
const MP_EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
let checkoutDraft = null;
let checkoutMethod = "CARD"; // "PIX" | "CARD" | "BOLETO"
let checkoutMode = "idle"; // idle | loading | pix | pro | approved | error
let checkoutError = "";
let checkoutPix = null;
let checkoutPro = null;
let checkoutApprovedInfo = null;
let checkoutPollTimer = null;
let checkoutCountdownTimer = null;
let checkoutRemainingSecs = -1;
const mpFinalizedIds = new Set();

// Modal refs
const contribModal = document.getElementById("contribModal");
const contribModalTitle = document.getElementById("contribModalTitle");
const contribForm = document.getElementById("contribForm");
const contribAmount = document.getElementById("contribAmount");
const contribDate = document.getElementById("contribDate");
const contribCategory = document.getElementById("contribCategory");
const contribPhase = document.getElementById("contribPhase");
const contribNote = document.getElementById("contribNote");
const contribError = document.getElementById("contribError");

let toastTimer = null;
function showToast(msg, actionLabel = null, onAction = null, durationMs = 2800) {
  toastEl.textContent = "";
  const span = document.createElement("span");
  span.textContent = msg;
  toastEl.appendChild(span);
  if (actionLabel && typeof onAction === "function") {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "toast-action";
    btn.textContent = actionLabel;
    btn.onclick = () => {
      clearTimeout(toastTimer);
      toastEl.classList.remove("show");
      onAction();
    };
    toastEl.appendChild(btn);
  }
  toastEl.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove("show"), durationMs);
}

function money(cents) {
  return state.profile.hideBalances ? "R$ •••••" : formatBrl(cents);
}

function moneyWhole(cents) {
  return state.profile.hideBalances ? "R$ ••••" : formatBrlWhole(cents);
}

function persist() {
  saveState(state);
}

function syncProfileNow() {
  persist();
  if (currentUser && cloudSyncReady) {
    pushProfileUpdate(currentUser.uid, state.profile).catch(() => {});
  }
}

function syncCreateContribution(item) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushCreateContribution(currentUser.uid, item).catch(() => {});
  }
}

function syncUpdateContribution(item) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushUpdateContribution(currentUser.uid, item).catch(() => {});
  }
}

function syncDeleteContribution(id) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushDeleteContribution(currentUser.uid, id).catch(() => {});
  }
}

function syncCreateTip(tip) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushCreateTip(currentUser.uid, tip).catch(() => {});
  }
}

function syncToggleTip(id, bookmarked) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushToggleTipBookmark(currentUser.uid, id, bookmarked).catch(() => {});
  }
}

function syncDeleteTip(id) {
  persist();
  if (currentUser && cloudSyncReady) {
    pushDeleteTip(currentUser.uid, id).catch(() => {});
  }
}

async function handleGoogleConnect() {
  try {
    showToast("Abrindo login Google...");
    await signInWithGoogleWeb();
  } catch (err) {
    const code = err?.code || "";
    if (code === "auth/popup-closed-by-user") return;
    if (code === "auth/unauthorized-domain") {
      showToast("Adicione este domínio em Firebase Console > Auth > Authorized domains.");
    } else {
      showToast(err?.message || "Não foi possível entrar com Google.");
    }
  }
}

async function handleGoogleSignOut() {
  try {
    await signOutWeb();
    showToast("Conta Google desconectada. Modo local ativo.");
  } catch {
    showToast("Erro ao sair da conta Google.");
  }
}

function setTab(tabId) {
  currentTab = tabId;
  if (tabId === "goals") {
    goalsDraft = {
      phases: state.profile.goalPhases.map((p) => ({ ...p, amountReais: String(Math.round(p.targetCents / 100)) })),
      monthlyReais: String(Math.round(state.profile.monthlyGoalCents / 100)),
      targetYear: String(state.profile.targetYear),
      investorProfile: state.profile.investorProfile,
      error: ""
    };
  }
  render();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function parseBrlInputToCents(raw) {
  const cleaned = String(raw || "").trim().replace(/\s/g, "").replace(/\./g, "").replace(",", ".");
  const val = parseFloat(cleaned);
  if (!Number.isFinite(val) || val <= 0) return 0;
  return Math.round(val * 100);
}

function openContribModal(editing = null) {
  editingContribId = editing ? editing.id : null;
  contribModalTitle.textContent = editing ? "Editar Investimento" : "Novo Investimento";
  contribError.style.display = "none";

  const enabledCats = ASSET_CATEGORIES.filter((c) => state.profile.enabledCategories.includes(c.id));
  contribCategory.innerHTML = enabledCats
    .map((c) => `<option value="${c.id}">${escapeHtml(c.name)}</option>`)
    .join("");

  if (editing) {
    contribAmount.value = (editing.amountCents / 100).toFixed(2).replace(".", ",");
    contribDate.value = millisToDateInput(editing.investedDateMillis);
    contribCategory.value = enabledCats.some((c) => c.id === editing.category) ? editing.category : state.profile.defaultCategory;
    contribPhase.value = editing.phase || "BASE_5K";
    contribNote.value = editing.note || "";
  } else {
    const metrics = computeMetrics(state);
    contribAmount.value = "";
    contribDate.value = millisToDateInput(Date.now());
    contribCategory.value = state.profile.defaultCategory;
    contribPhase.value = metrics.totalInvestedCents < metrics.phaseOneTargetCents ? "BASE_5K" : "META_2027";
    contribNote.value = "";
  }

  contribModal.classList.remove("hidden");
  setTimeout(() => contribAmount.focus(), 50);
}

function closeContribModal() {
  contribModal.classList.add("hidden");
  editingContribId = null;
}

function renderChrome() {
  const bottomTabs = TABS.filter((t) => t.id !== "settings" && t.id !== "transactions");
  sidebarNav.innerHTML = TABS.map(
    (t) => `<button class="nav-item ${currentTab === t.id ? "active" : ""}" data-tab="${t.id}">${t.icon}<span>${t.label}</span></button>`
  ).join("");
  bottomNav.innerHTML = bottomTabs.map(
    (t) => `<button class="${currentTab === t.id ? "active" : ""}" data-tab="${t.id}">${t.icon}<span>${t.label}</span></button>`
  ).join("");

  const investorName = state.profile.investorName.trim();
  topbarTitle.textContent = currentTab === "settings"
    ? "Configurações"
    : currentTab === "transactions"
      ? "Transações"
      : "Meta 10K";
  topbarSubtitle.textContent = currentTab === "transactions"
    ? "Extrato consolidado de operações"
    : investorName && currentTab !== "settings"
      ? investorName
      : "Gestão patrimonial e disciplina";

  if (topbarSyncPill) {
    if (currentUser) {
      topbarSyncPill.className = "topbar-sync-pill cloud";
      topbarSyncPill.innerHTML = `${ICONS.cloudOk}<span>Nuvem OK</span>`;
    } else {
      topbarSyncPill.className = "topbar-sync-pill local";
      topbarSyncPill.innerHTML = `${ICONS.cloudOk}<span>Local</span>`;
    }
  }

  togglePrivacyBtn.innerHTML = state.profile.hideBalances ? ICONS.eyeOff : ICONS.eye;
  togglePrivacyBtn.classList.toggle("active", state.profile.hideBalances);
  if (openTransactionsTopBtn) {
    openTransactionsTopBtn.innerHTML = ICONS.receipt;
    openTransactionsTopBtn.style.display = currentTab === "transactions" ? "none" : "inline-flex";
  }
  openSettingsTopBtn.innerHTML = ICONS.settings;
  openSettingsTopBtn.style.display = currentTab === "settings" ? "none" : "inline-flex";
  fabAddBtn.style.display = currentTab === "overview" || currentTab === "charts" ? "inline-flex" : "none";

  document.querySelectorAll("[data-tab]").forEach((btn) => {
    btn.onclick = () => setTab(btn.dataset.tab);
  });

  if (syncStatusDot && syncStatusText && syncStatusSub && sidebarAuthBtn) {
    if (currentUser) {
      syncStatusDot.className = "status-dot cloud";
      syncStatusText.textContent = "Nuvem sincronizada";
      syncStatusSub.textContent = currentUser.email || "Conectado via Google";
      sidebarAuthBtn.textContent = "Sair da conta";
      sidebarAuthBtn.className = "btn btn-sm btn-outline btn-block";
      sidebarAuthBtn.onclick = handleGoogleSignOut;
    } else {
      syncStatusDot.className = "status-dot local";
      syncStatusText.textContent = "Salvo neste navegador";
      syncStatusSub.textContent = "Conecte sua conta Google para sincronizar com o app Android.";
      sidebarAuthBtn.textContent = "Conectar Google";
      sidebarAuthBtn.className = "btn btn-sm btn-outline-emerald btn-block";
      sidebarAuthBtn.onclick = handleGoogleConnect;
    }
  }
}

function getNextSuggestedDeposit(completedSet) {
  for (let n = 1; n <= TARGET_DEPOSIT_MAX; n++) {
    if (!completedSet.has(n)) return n;
  }
  return null;
}

function renderDepositGridSection(completedSet, nextSuggested) {
  const isFilteringAll = depositSearch.length > 0 || depositFilter !== "all";
  const activeRange = DEPOSIT_RANGES.find((r) => r.id === depositRange) || DEPOSIT_RANGES[0];
  const min = isFilteringAll ? 1 : activeRange.min;
  const max = isFilteringAll ? TARGET_DEPOSIT_MAX : activeRange.max;
  const numbers = [];
  for (let n = min; n <= max; n++) {
    const done = completedSet.has(n);
    if (depositFilter === "pending" && done) continue;
    if (depositFilter === "done" && !done) continue;
    if (depositSearch && !String(n).includes(depositSearch)) continue;
    numbers.push(n);
  }

  const headerHtml = !isFilteringAll
    ? `<div class="chip-row">
        ${DEPOSIT_RANGES.map((r) => {
          let doneInRange = 0;
          for (let n = r.min; n <= r.max; n++) if (completedSet.has(n)) doneInRange++;
          const totalInRange = r.max - r.min + 1;
          return `<button class="chip ${depositRange === r.id ? "selected" : ""}" data-range="${r.id}">${r.label} (${doneInRange}/${totalInRange})</button>`;
        }).join("")}
      </div>`
    : `<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <span style="font-size:0.78rem;color:var(--text-secondary)">${numbers.length === 1 ? "Mostrando 1 depósito" : `Mostrando ${numbers.length} depósitos`}</span>
        <button class="btn btn-sm btn-outline" id="resetDepositFiltersBtn">Limpar filtros</button>
      </div>`;

  if (numbers.length === 0) {
    return `${headerHtml}
      <div class="deposit-empty">
        <strong style="color:var(--text);display:block;margin-bottom:4px">Nenhum depósito encontrado</strong>
        Tente outro valor ou limpe os filtros ativos.
      </div>`;
  }

  return `${headerHtml}
    <div class="deposit-grid">
      ${numbers.map((n) => {
        const done = completedSet.has(n);
        const isNext = !done && n === nextSuggested;
        const cls = done
          ? (n <= 100 ? "done-f1" : "done-f2")
          : isNext
            ? (n <= 100 ? "next-f1" : "next-f2")
            : "";
        const sub = isNext ? `<span class="deposit-cell-sub">Próx.</span>` : "";
        return `<button class="deposit-cell ${cls}" data-deposit="${n}" title="Depósito R$ ${n}${done ? " (clique para desmarcar)" : isNext ? " (próximo sugerido)" : ""}"><span>${n}</span>${sub}</button>`;
      }).join("")}
    </div>`;
}

function refreshDepositGridOnly() {
  const container = document.getElementById("depositGridContainer");
  if (!container) return;
  const completedSet = new Set(state.profile.completedDeposits);
  const nextSuggested = getNextSuggestedDeposit(completedSet);
  container.innerHTML = renderDepositGridSection(completedSet, nextSuggested);
  bindDepositGridEvents();
}

function toggleDepositNumber(num) {
  const note = `Depósito #${num} do calendário`;
  const exists = state.profile.completedDeposits.includes(num);
  if (exists) {
    state.profile.completedDeposits = state.profile.completedDeposits.filter((n) => n !== num);
    const matchIdx = state.contributions.findIndex((c) => c.note === note && c.amountCents === num * 100);
    if (matchIdx >= 0) {
      const [removed] = state.contributions.splice(matchIdx, 1);
      syncDeleteContribution(removed.id);
    }
    syncProfileNow();
    showToast(`Depósito R$ ${num} desmarcado.`);
    render();
  } else {
    openCheckoutModal({
      amountCents: num * 100,
      category: state.profile.defaultCategory,
      phase: num <= 100 ? "BASE_5K" : "META_2027",
      note,
      investedDateMillis: Date.now(),
      monthKey: currentMonthKey(),
      progressiveDepositNumber: num
    });
  }
}

function bindDepositGridEvents() {
  document.querySelectorAll("[data-range]").forEach((btn) => {
    btn.onclick = () => {
      depositRange = btn.dataset.range;
      render();
    };
  });

  const resetFiltersBtn = document.getElementById("resetDepositFiltersBtn");
  if (resetFiltersBtn) {
    resetFiltersBtn.onclick = () => {
      depositFilter = "all";
      depositSearch = "";
      render();
    };
  }

  document.querySelectorAll("[data-deposit]").forEach((btn) => {
    btn.onclick = () => {
      const num = parseInt(btn.dataset.deposit, 10);
      toggleDepositNumber(num, false);
    };
  });
}

function filterContributionsList(list) {
  const q = historySearch.trim().toLowerCase();
  return list.filter((c) => {
    const matchesFilter =
      historyFilter === "ALL"
        ? true
        : historyFilter === "MP"
          ? /pago via mp/i.test(c.note || "")
          : c.category === historyFilter;
    if (!matchesFilter) return false;
    if (!q) return true;
    const catName = getCategory(c.category).name.toLowerCase();
    const formattedVal = formatBrl(c.amountCents).toLowerCase();
    const plainVal = String(Math.round(c.amountCents / 100));
    const dateStr = formatDateShort(c.investedDateMillis).toLowerCase();
    return (
      String(c.note || "").toLowerCase().includes(q) ||
      catName.includes(q) ||
      formattedVal.includes(q) ||
      plainVal.includes(q) ||
      dateStr.includes(q)
    );
  });
}

function renderHistoryListSection(allContributions) {
  const filtered = filterContributionsList(allContributions);
  const hasFilter = historySearch.trim().length > 0 || historyFilter !== "ALL";
  const totalCents = filtered.reduce((s, c) => s + c.amountCents, 0);
  const summaryHtml = hasFilter
    ? `<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;padding:2px 0">
        <span class="mono" style="font-size:0.78rem;color:var(--emerald-bright)">${filtered.length} ${filtered.length === 1 ? "item" : "itens"} • Total ${money(totalCents)}</span>
        <button class="btn btn-sm btn-outline" id="resetHistoryFiltersBtn">Limpar filtros</button>
      </div>`
    : "";

  if (filtered.length === 0) {
    return `${summaryHtml}
      <div class="deposit-empty">
        <strong style="color:var(--text);display:block;margin-bottom:4px">Nenhum investimento encontrado</strong>
        Tente outro termo de busca ou limpe os filtros ativos.
      </div>`;
  }

  const limit = 15;
  const visible = historyShowAll || hasFilter ? filtered : filtered.slice(0, limit);
  const rowsHtml = visible.map((c) => {
    const cat = getCategory(c.category);
    const isF2 = c.phase === "META_2027";
    return `
      <div class="contrib-row">
        <span class="cat-dot" style="background:${cat.color}"></span>
        <div class="contrib-info">
          <div class="contrib-top">
            <span class="contrib-amount">${money(c.amountCents)}</span>
            <span class="badge ${isF2 ? "badge-gold" : "badge-emerald"}">${isF2 ? "F2+" : "F1"}</span>
            ${/pago via mp/i.test(c.note || "") ? `<span class="badge badge-mp">✓ Pago via MP</span>` : ""}
          </div>
          <div class="contrib-meta">${escapeHtml(cat.name)} • ${escapeHtml(formatDateShort(c.investedDateMillis))}</div>
          ${c.note ? `<div class="contrib-note">${escapeHtml(c.note)}</div>` : ""}
        </div>
        <button class="icon-btn" data-edit-contrib="${c.id}" aria-label="Editar investimento">${ICONS.edit}</button>
        <button class="icon-btn danger" data-del-contrib="${c.id}" aria-label="Excluir investimento">${ICONS.trash}</button>
      </div>
    `;
  }).join("");

  const toggleMoreHtml = !hasFilter && filtered.length > limit
    ? `<button class="btn btn-sm btn-outline btn-block" id="toggleHistoryAllBtn" style="margin-top:4px">
        ${historyShowAll ? "Mostrar apenas os 15 mais recentes" : `Ver todos (${filtered.length})`}
      </button>`
    : "";

  return `${summaryHtml}${rowsHtml}${toggleMoreHtml}`;
}

function refreshHistoryListOnly() {
  const container = document.getElementById("historyListContainer");
  if (!container) return;
  const sorted = [...state.contributions].sort((a, b) => b.investedDateMillis - a.investedDateMillis);
  container.innerHTML = renderHistoryListSection(sorted);
  bindHistoryListEvents();
}

function bindHistoryListEvents() {
  const resetBtn = document.getElementById("resetHistoryFiltersBtn");
  if (resetBtn) {
    resetBtn.onclick = () => {
      historyFilter = "ALL";
      historySearch = "";
      render();
    };
  }

  const toggleAllBtn = document.getElementById("toggleHistoryAllBtn");
  if (toggleAllBtn) {
    toggleAllBtn.onclick = () => {
      historyShowAll = !historyShowAll;
      refreshHistoryListOnly();
    };
  }

  document.querySelectorAll("[data-edit-contrib]").forEach((btn) => {
    btn.onclick = () => {
      const item = state.contributions.find((c) => c.id === btn.dataset.editContrib);
      if (item) openContribModal(item);
    };
  });

  document.querySelectorAll("[data-del-contrib]").forEach((btn) => {
    btn.onclick = () => {
      const delId = btn.dataset.delContrib;
      const idx = state.contributions.findIndex((c) => c.id === delId);
      if (idx < 0) return;
      const [removed] = state.contributions.splice(idx, 1);
      syncDeleteContribution(delId);
      showToast(
        "Investimento removido.",
        "Desfazer",
        () => {
          state.contributions.splice(Math.min(idx, state.contributions.length), 0, removed);
          syncCreateContribution(removed);
          showToast("Investimento restaurado!");
          render();
        },
        6000
      );
      render();
    };
  });
}

function renderOverview(metrics) {
  const phases = metrics.phases;
  const firstPhase = phases[0];
  const restTarget = phases.slice(1).reduce((s, p) => s + p.targetCents, 0);
  const badgeText = metrics.phaseOneProgress >= 1
    ? phases.length > 2
      ? `FASE 2+ • ${phases.length} ETAPAS`
      : phases.length === 2
        ? `FASE 2 • ${metrics.profile.targetYear}`
        : "META CONCLUÍDA"
    : `FASE 1 • ${formatBrlCompact(firstPhase.targetCents)}`;

  const flexPlan = buildMonthlyFlexiblePlan(metrics);
  const completedSet = new Set(state.profile.completedDeposits);
  const completedCount = state.profile.completedDeposits.length;
  const total141Sum = state.profile.completedDeposits.reduce((s, n) => s + n, 0) * 100;

  const nextSuggested = getNextSuggestedDeposit(completedSet);
  const nextRangeObj = nextSuggested
    ? DEPOSIT_RANGES.find((r) => r.id !== "all" && nextSuggested >= r.min && nextSuggested <= r.max) || DEPOSIT_RANGES[0]
    : DEPOSIT_RANGES[0];
  const isFilteringAll = depositSearch.length > 0 || depositFilter !== "all";
  const pendingCount = Math.max(0, TARGET_DEPOSIT_MAX - completedCount);

  const calendarContent = calendarMode === "141"
    ? `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap">
        <span class="badge badge-emerald">${completedCount}/${TARGET_DEPOSIT_MAX} depósitos</span>
        <span class="badge badge-gold">${moneyWhole(total141Sum)} / ${formatBrlWhole(TARGET_DEPOSIT_MAX * (TARGET_DEPOSIT_MAX + 1) * 50)}</span>
      </div>
      <div class="progress-track">
        <div class="progress-fill" style="width:${((completedCount / TARGET_DEPOSIT_MAX) * 100).toFixed(1)}%;background:linear-gradient(90deg,var(--emerald),var(--gold-bright))"></div>
      </div>
      ${nextSuggested !== null ? `
        <div class="deposit-next-row">
          <button class="btn ${nextSuggested <= 100 ? "btn-primary" : "btn-gold"}" id="nextSuggestedDepositBtn" data-next-deposit="${nextSuggested}">
            Depositar próximo: R$ ${nextSuggested}
          </button>
          ${!isFilteringAll && depositRange !== "all" && depositRange !== nextRangeObj.id
            ? `<button class="btn btn-outline" id="jumpNextDepositBtn" data-jump-range="${nextRangeObj.id}">Ver</button>`
            : ""}
        </div>
      ` : `
        <div class="highlight-banner" style="border-color:var(--emerald);background:rgba(13,59,46,0.45)">
          <strong style="color:var(--emerald-bright)">Parabéns! Todos os ${TARGET_DEPOSIT_MAX} depósitos foram concluídos.</strong>
        </div>
      `}
      <div class="chip-row" aria-label="Filtrar depósitos por status">
        <button class="chip ${depositFilter === "all" ? "selected" : ""}" data-deposit-filter="all">Todos (${TARGET_DEPOSIT_MAX})</button>
        <button class="chip filter-pending ${depositFilter === "pending" ? "selected" : ""}" data-deposit-filter="pending">Pendentes (${pendingCount})</button>
        <button class="chip ${depositFilter === "done" ? "selected" : ""}" data-deposit-filter="done">Feitos (${completedCount})</button>
      </div>
      <div class="deposit-search-wrap">
        <span class="deposit-search-icon">${ICONS.search}</span>
        <input class="input deposit-search-input mono" id="depositSearchInput" type="text" inputmode="numeric" maxlength="3" placeholder="Buscar valor (ex: 42)" value="${escapeHtml(depositSearch)}" aria-label="Buscar depósito por valor" />
        <button type="button" class="deposit-search-clear ${depositSearch ? "" : "hidden"}" id="depositSearchClear" aria-label="Limpar busca">×</button>
      </div>
      <div id="depositGridContainer" style="display:flex;flex-direction:column;gap:12px">
        ${renderDepositGridSection(completedSet, nextSuggested)}
      </div>
      <p class="card-sub">Toque em qualquer número de 1 a 141 para marcar ou desmarcar o depósito correspondente (1+2+…+141 = R$ 10.011).</p>
    `
    : `
      <div class="highlight-banner ${flexPlan.isCurrentMonthPartial ? "warn" : ""}">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap">
          <span class="badge ${flexPlan.isCurrentMonthPartial ? "badge-gold" : "badge-cyan"}">
            ${flexPlan.isCurrentMonthPartial ? "COMPLETE O MÊS" : flexPlan.isCurrentMonthCompleted ? "MÊS CONCLUÍDO" : "SUGESTÃO FLEXÍVEL"}
          </span>
          <button class="btn btn-sm btn-outline" id="resetMonthlyCycleBtn">Reiniciar ciclo 12m</button>
        </div>
        <div style="font-size:0.9rem;color:var(--text);margin-top:2px">
          ${flexPlan.remainingTargetCents === 0
            ? "Parabéns! Você atingiu a meta total."
            : flexPlan.isCurrentMonthPartial
              ? `Você já investiu <strong class="mono">${money(flexPlan.currentMonthInvestedCents)}</strong> neste mês. Faltam <strong class="mono" style="color:var(--gold-bright)">${money(flexPlan.currentMonthRemainingCents)}</strong> para não perder o ritmo.`
              : flexPlan.isCurrentMonthCompleted
                ? `Mês atual quitado (${money(flexPlan.currentMonthInvestedCents)}). Próximos meses recalculados para <strong class="mono">${money(flexPlan.dynamicSuggestedCents)}</strong>.`
                : `Para manter o ritmo nos próximos ${flexPlan.activeRemainingMonths} meses ativos, a sugestão atual é <strong class="mono" style="color:var(--cyan)">${money(flexPlan.dynamicSuggestedCents)}/mês</strong>.`}
        </div>
        ${flexPlan.missedMonthsCount > 0 ? `<div style="font-size:0.78rem;color:var(--coral)">${flexPlan.missedMonthsCount} ${flexPlan.missedMonthsCount === 1 ? "mês sem investimento" : "meses sem investimento"} — cota redistribuída automaticamente.</div>` : ""}
      </div>
      <div class="month-grid">
        ${flexPlan.slots.map((slot) => {
          const stateCls = slot.isCompleted ? "completed" : slot.isPartial ? "partial" : slot.isMissed ? "skipped" : slot.isCurrent ? "current" : "";
          const badge = slot.isCompleted
            ? `<span class="badge badge-emerald">Feito</span>`
            : slot.isPartial
              ? `<span class="badge badge-gold">Parcial</span>`
              : slot.isMissed
                ? `<span class="badge badge-coral">Pulado</span>`
                : slot.isCurrent
                  ? `<span class="badge badge-cyan">Atual</span>`
                  : `<span class="badge badge-muted">Planejado</span>`;
          const actionAmt = slot.isPartial ? slot.remainingCents : Math.max(100, slot.targetCents || state.profile.monthlyGoalCents);
          return `
            <div class="month-slot ${stateCls}">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <strong class="mono" style="font-size:0.9rem">${escapeHtml(slot.label)}</strong>
                ${badge}
              </div>
              <div style="font-size:0.78rem;color:var(--text-secondary)">
                ${slot.isInvested
                  ? `Investido: <strong class="mono" style="color:var(--emerald-bright)">${money(slot.investedCents)}</strong>`
                  : `Sugerido: <strong class="mono">${money(actionAmt)}</strong>`}
              </div>
              ${slot.isPartial ? `<div style="font-size:0.74rem;color:var(--gold-bright)">Falta ${money(slot.remainingCents)}</div>` : ""}
              <div style="display:flex;gap:6px;margin-top:4px;flex-wrap:wrap">
                ${slot.isInvested
                  ? `<button class="btn btn-sm btn-danger" style="flex:1" data-unmark-month="${slot.monthKey}">Desmarcar</button>`
                  : `<button class="btn btn-sm btn-outline-emerald" style="flex:1" data-mark-month="${slot.monthKey}" data-amt="${actionAmt}">Marcar ${formatBrlCompact(actionAmt)}</button>`}
                ${slot.isPartial
                  ? `<button class="btn btn-sm btn-gold" data-mark-month="${slot.monthKey}" data-amt="${slot.remainingCents}">Completar</button>`
                  : !slot.isInvested
                    ? `<button class="btn btn-sm btn-outline" data-skip-month="${slot.monthKey}">${slot.isSkippedExplicit ? "Reativar" : "Pular"}</button>`
                    : ""}
              </div>
            </div>
          `;
        }).join("")}
      </div>
    `;

  const historyMpCount = metrics.contributions.filter((c) => /pago via mp/i.test(c.note || "")).length;
  const historyCatIds = [...new Set(metrics.contributions.map((c) => c.category))];
  const filteredHistoryCount = filterContributionsList(metrics.contributions).length;
  const suggestedPhaseBadge = metrics.totalInvestedCents < metrics.phaseOneTargetCents ? "F1" : "F2+";
  const finalTargetForBadge = Math.max(1000000, metrics.totalTargetCents);
  const visualMilestones = [
    { threshold: 100000, label: "R$ 1K" },
    { threshold: 250000, label: "R$ 2,5K" },
    { threshold: 500000, label: "R$ 5K" },
    { threshold: 750000, label: "R$ 7,5K" },
    { threshold: finalTargetForBadge, label: formatBrlCompact(finalTargetForBadge) }
  ];

  const remainingTotalCents = Math.max(0, metrics.totalTargetCents - metrics.totalInvestedCents);
  const overallPct = Math.round(metrics.overallProgress * 100);
  const p1RatioPct = Math.max(5, Math.min(95, (metrics.phaseOneTargetCents / Math.max(1, metrics.totalTargetCents)) * 100));
  const instBadge = metrics.phaseOneProgress >= 1
    ? phases.length > 2
      ? `ETAPA 2+ · ${phases.length} FASES`
      : phases.length === 2
        ? `ETAPA 2 · META ${metrics.profile.targetYear}`
        : "META ATINGIDA"
    : `ETAPA 1 · ${formatBrlCompact(metrics.phaseOneTargetCents)}`;

  return `
    <section class="card-hero">
      <div class="hero-top-accent"></div>
      <div class="hero-inst-body">
        <div class="card-header" style="width:100%">
          <span class="kpi-label" style="letter-spacing:0.09em">PATRIMÔNIO CONSOLIDADO</span>
          <span class="badge ${metrics.phaseOneProgress >= 1 ? "badge-gold" : "badge-emerald"}">${escapeHtml(instBadge)}</span>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px">
          <div class="hero-balance-value">${money(metrics.totalInvestedCents)}</div>
          <div class="hero-meta-row">
            <span>Meta total: ${formatBrlWhole(metrics.totalTargetCents)}</span>
            <span class="mono" style="font-weight:700;color:${metrics.overallProgress >= 1 ? "var(--gold-bright)" : "var(--emerald-bright)"}">${overallPct}% executado</span>
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:8px">
          <div class="hero-progress-track">
            <div class="hero-progress-fill ${metrics.overallProgress >= 1 ? "complete" : ""}" style="width:${Math.max(0, Math.min(100, overallPct))}%"></div>
            ${phases.length > 1 ? `<div class="hero-phase-marker" style="left:${p1RatioPct.toFixed(1)}%"></div>` : ""}
          </div>
          <div class="hero-meta-row mono" style="font-size:0.7rem">
            <span style="color:${metrics.phaseOneProgress >= 1 ? "var(--emerald-bright)" : "var(--text-muted)"}">Etapa 1: ${formatBrlCompact(metrics.phaseOneTargetCents)}</span>
            <span>${state.profile.hideBalances ? "Saldo restante: R$ •••••" : remainingTotalCents === 0 ? "Meta integral atingida" : `Restante: ${formatBrlWhole(remainingTotalCents)}`}</span>
          </div>
        </div>

        <div class="hero-divider"></div>

        ${(() => {
          let start = 0;
          const phaseItems = phases.map((ph, idx) => {
            const target = Math.max(1, ph.targetCents);
            const invested = Math.max(0, Math.min(target, metrics.totalInvestedCents - start));
            const remaining = Math.max(0, target - invested);
            const pct = Math.max(0, Math.min(100, Math.round((invested / target) * 100)));
            const done = invested >= target;
            start += target;
            return { ph, idx, target, invested, remaining, pct, done };
          });
          const doneCount = phaseItems.filter((item) => item.done).length;
          const firstIncompleteIdx = phaseItems.findIndex((item) => !item.done);
          const allDone = phaseItems.length > 0 && doneCount === phaseItems.length;
          return `
            <div class="phase-track-header">
              <span class="phase-track-title" style="letter-spacing:0.08em">ETAPAS DO PATRIMÔNIO</span>
              <span class="mono" style="font-size:0.72rem;font-weight:700;color:${allDone ? "var(--gold-bright)" : "var(--text-secondary)"}">${doneCount}/${phaseItems.length} atingidas</span>
            </div>
            <div class="phase-track-scroll" aria-label="Etapas do patrimônio">
              ${phaseItems.map(({ ph, idx, target, invested, remaining, pct, done }) => {
                const isCurrent = idx === firstIncompleteIdx;
                const accent = done ? "var(--emerald-bright)" : idx % 2 === 1 ? "var(--gold-bright)" : idx === 0 ? "var(--emerald-bright)" : "var(--cyan)";
                const statusText = done
                  ? "Atingida"
                  : state.profile.hideBalances
                    ? "Resta R$ ••••"
                    : `Resta ${formatBrlWhole(remaining)}`;
                return `
                  <div class="phase-track-card ${done ? "done" : isCurrent ? "current" : ""}" style="--phase-accent:${accent}">
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                      <div style="display:flex;align-items:center;gap:5px">
                        <span class="badge" style="background:${accent}22;color:${accent};border:1px solid ${accent}44;padding:2px 6px">E${idx + 1}</span>
                        ${isCurrent ? `<span class="badge" style="background:${accent}26;color:${accent};border:none;padding:2px 6px;font-size:0.63rem">Atual</span>` : ""}
                      </div>
                      <span class="mono" style="font-size:0.72rem;font-weight:${isCurrent ? "700" : "600"};color:${done ? "var(--emerald-bright)" : isCurrent ? accent : "var(--text-secondary)"}">${done ? "100%" : `${pct}%`}</span>
                    </div>
                    <div style="font-weight:700;font-size:0.84rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${escapeHtml(ph.title)}</div>
                    <div class="mono" style="font-size:0.9rem;font-weight:700">${money(invested)}</div>
                    <div style="font-size:0.72rem;color:${done ? "var(--emerald-bright)" : isCurrent ? accent : "var(--text-muted)"}">${statusText}</div>
                    <div style="font-size:0.69rem;color:var(--text-muted)">Meta: ${formatBrlCompact(target)}</div>
                    <div class="progress-track" style="height:4px;border-radius:2px"><div class="progress-fill" style="width:${pct}%;background:${accent};border-radius:2px"></div></div>
                  </div>
                `;
              }).join("")}
            </div>
          `;
        })()}
      </div>
    </section>

    <div class="stat-card-grid">
      <div class="stat-card">
        <div class="stat-card-head">
          <span style="color:var(--emerald-bright);display:inline-flex">${ICONS.calendar}</span>
          <span>Investido este mês</span>
        </div>
        <div class="stat-card-value">${money(metrics.currentMonthCents)}</div>
        <div class="stat-card-sub">Meta: ${formatBrlWhole(metrics.profile.monthlyGoalCents)}</div>
      </div>
      <div class="stat-card">
        <div class="stat-card-head">
          <span style="color:var(--gold-bright);display:inline-flex">${ICONS.trendingUp}</span>
          <span>Previsão ${metrics.profile.targetYear}</span>
        </div>
        <div class="stat-card-value">
          ${metrics.estimatedMonthsRemaining === 0 ? "Meta atingida" : metrics.estimatedMonthsRemaining === 1 ? "1 mês" : metrics.estimatedMonthsRemaining !== null ? `${metrics.estimatedMonthsRemaining} meses` : "Sem projeção"}
        </div>
        <div class="stat-card-sub">${metrics.activeMonths} ${metrics.activeMonths === 1 ? "mês ativo" : "meses ativos"}</div>
      </div>
    </div>

    <section class="card">
      <div class="card-title-row">
        <span style="color:var(--gold-bright);display:inline-flex">${ICONS.award}</span>
        <h2 class="card-title">Marcos Patrimoniais</h2>
      </div>
      <div class="milestones-strip">
        ${visualMilestones.map((m) => {
          const unlocked = metrics.totalInvestedCents >= m.threshold;
          const isGold = m.threshold > 500000;
          const cls = unlocked ? (isGold ? "gold" : "emerald") : "";
          return `
            <div class="milestone-node">
              <div class="milestone-circle ${cls}" title="${escapeHtml(m.label)} ${unlocked ? "atingido" : "pendente"}">
                ${unlocked ? ICONS.checkCircle : ICONS.flag}
              </div>
              <span class="milestone-label ${unlocked ? "unlocked" : ""}">${escapeHtml(m.label)}</span>
            </div>
          `;
        }).join("")}
      </div>
    </section>

    <section class="card">
      <div class="card-header">
        <h2 class="card-title">Calendário de Depósitos</h2>
      </div>
      <div class="segmented" role="tablist">
        <button class="${calendarMode === "141" ? "active" : ""}" data-cal-mode="141">1 a 141</button>
        <button class="${calendarMode === "monthly" ? "active" : ""}" data-cal-mode="monthly">Mensal Flexível</button>
      </div>
      ${calendarContent}
    </section>

    <section class="card">
      <div class="card-header">
        <div style="min-width:0">
          <h2 class="card-title">Investimento Rápido</h2>
          <p class="card-sub">${suggestedPhaseBadge} • ${escapeHtml(getCategory(state.profile.defaultCategory).short)}</p>
        </div>
        <button class="btn btn-sm btn-outline-emerald" id="quickCustomBtn">
          ${ICONS.plus}
          <span>Personalizar</span>
        </button>
      </div>
      <div class="quick-add-scroll">
        ${[5000, 10000, 25000, 50000].map((c) => `<button class="quick-add-btn" data-quick="${c}">+ ${formatBrlWhole(c)}</button>`).join("")}
      </div>
    </section>

    <button class="cta-card-cyan" id="overviewMentorCta" type="button">
      <span class="cta-icon-circle">${ICONS.sparkles}</span>
      <span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px">
        <strong style="font-size:0.95rem;color:var(--text)">Análise & Projeção Patrimonial</strong>
        <span style="font-size:0.8rem;color:var(--text-secondary)">Simule cenários de rentabilidade e prazo rumo a ${metrics.profile.targetYear}</span>
      </span>
    </button>

    <section class="history-section">
      <div class="history-header-row">
        <div>
          <h2 class="history-title">Histórico de Investimentos</h2>
          <span style="font-size:0.78rem;color:var(--text-secondary)">${metrics.contributions.length} ${metrics.contributions.length === 1 ? "registro" : "registros"}</span>
        </div>
        <button type="button" class="btn btn-sm btn-outline-emerald" id="overviewOpenTxBtn">Ver todas</button>
      </div>
      ${metrics.contributions.length === 0
        ? `
          <section class="card" style="align-items:center;text-align:center;padding:24px 18px">
            <span style="color:var(--emerald-bright);display:inline-flex">${ICONS.trendingUp}</span>
            <h3 class="card-title" style="font-size:1rem">Inicie sua carteira</h3>
            <p class="card-sub">Utilize os valores rápidos ou o botão + para registrar seu primeiro investimento.</p>
            <button class="btn btn-sm btn-outline-emerald" id="loadDemoBtn">Carregar exemplo</button>
          </section>
        `
        : `
          <div class="deposit-search-wrap">
            <span class="deposit-search-icon">${ICONS.search}</span>
            <input class="input deposit-search-input" id="historySearchInput" type="text" maxlength="40" placeholder="Buscar por valor, ativo ou nota..." value="${escapeHtml(historySearch)}" aria-label="Buscar investimento no histórico" />
            <button type="button" class="deposit-search-clear ${historySearch ? "" : "hidden"}" id="historySearchClear" aria-label="Limpar busca do histórico">×</button>
          </div>
          <div class="chip-row" aria-label="Filtrar histórico de investimentos">
            <button class="chip ${historyFilter === "ALL" ? "selected" : ""}" data-history-filter="ALL">Todos (${metrics.contributions.length})</button>
            ${historyMpCount > 0 ? `<button class="chip ${historyFilter === "MP" ? "selected" : ""}" data-history-filter="MP">✓ Pago via MP (${historyMpCount})</button>` : ""}
            ${historyCatIds.map((id) => {
              const cat = getCategory(id);
              return `<button class="chip ${historyFilter === id ? "selected" : ""}" data-history-filter="${escapeHtml(id)}">
                <span class="cat-dot" style="background:${cat.color};width:8px;height:8px"></span>${escapeHtml(cat.short)}
              </button>`;
            }).join("")}
          </div>
          <div id="historyListContainer" style="display:flex;flex-direction:column;gap:8px" data-count="${filteredHistoryCount}">
            ${renderHistoryListSection(metrics.contributions)}
          </div>
        `}
    </section>
  `;
}

function renderCharts(metrics) {
  const remainingTotalCents = Math.max(0, metrics.totalTargetCents - metrics.totalInvestedCents);
  const etaText = metrics.estimatedMonthsRemaining === null
    ? "Registre investimentos para calcular a estimativa de conclusão."
    : metrics.estimatedMonthsRemaining === 0
      ? "Parabéns! Você já atingiu 100% da meta combinada!"
      : `Mantendo esse ritmo, você alcança ${formatBrlWhole(metrics.totalTargetCents)} em aproximadamente ${metrics.estimatedMonthsRemaining} ${metrics.estimatedMonthsRemaining === 1 ? "mês" : "meses"}.`;

  return `
    <div class="charts-stack">
      <section class="card">
        <div class="card-title-row">
          <span style="color:var(--gold-bright);display:inline-flex">${ICONS.insights}</span>
          <h2 class="card-title">Projeção Rumo a ${metrics.profile.targetYear}</h2>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px">
          <div>
            <div style="font-size:0.74rem;color:var(--text-secondary)">Média mensal real</div>
            <div class="mono" style="font-size:1.15rem;font-weight:700;color:var(--emerald-bright)">${money(metrics.averageMonthlyCents)}</div>
          </div>
          <div style="text-align:right">
            <div style="font-size:0.74rem;color:var(--text-secondary)">Falta para ${formatBrlCompact(metrics.totalTargetCents)}</div>
            <div class="mono" style="font-size:1.15rem;font-weight:700;color:var(--gold-bright)">${money(remainingTotalCents)}</div>
          </div>
        </div>
        <p class="card-sub">${escapeHtml(etaText)}</p>
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Evolução Acumulada</h2>
            <p class="card-sub">Crescimento do seu patrimônio ao longo dos últimos meses.</p>
          </div>
          <span class="badge badge-emerald">${Math.round(metrics.overallProgress * 100)}%</span>
        </div>
        ${renderCumulativeAreaChart(metrics)}
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Investimentos Mensais</h2>
            <p class="card-sub">Comparativo mês a mês frente à sua meta mensal.</p>
          </div>
          <span class="badge badge-gold">Meta ${formatBrlCompact(metrics.profile.monthlyGoalCents)}</span>
        </div>
        ${renderMonthlyBarChart(metrics)}
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Distribuição por Categoria</h2>
            <p class="card-sub">Como seus investimentos estão alocados atualmente.</p>
          </div>
        </div>
        <div style="display:flex;flex-direction:column;gap:16px;align-items:center">
          <div style="width:100%;max-width:260px">${renderCategoryDonut(metrics)}</div>
          <div class="legend-list" style="width:100%">
            ${metrics.categorySlices.length === 0
              ? `<div class="empty-state">Adicione investimentos para visualizar sua alocação por ativo.</div>`
              : metrics.categorySlices.map((s) => `
                <div style="display:flex;flex-direction:column;gap:5px">
                  <div class="legend-item">
                    <span class="cat-dot" style="background:${s.category.color}"></span>
                    <span style="flex:1;font-weight:600">${escapeHtml(s.category.name)}</span>
                    <span class="mono" style="color:var(--text-secondary);font-size:0.78rem">${Math.round(s.fraction * 100)}%</span>
                    <strong class="mono">${money(s.amountCents)}</strong>
                  </div>
                  <div class="progress-track">
                    <div class="progress-fill" style="width:${(s.fraction * 100).toFixed(1)}%;background:${s.category.color}"></div>
                  </div>
                </div>
              `).join("")}
          </div>
        </div>
      </section>
    </div>
  `;
}

function renderSimDynamicOutput(metrics, suite) {
  const activeScenario = suite.allScenarios.find((sc) => sc.id === selectedSimScenarioId) || suite.customScenario;
  const interestCents = Math.max(0, activeScenario.interestEarnedAtGoalCents || 0);
  const finalBalanceCents = Math.max(1, metrics.totalTargetCents);
  const interestPct = Math.min(100, Math.round((interestCents / finalBalanceCents) * 100));
  const principalPct = Math.max(0, 100 - interestPct);

  const monthsLabel = suite.customScenario.monthsToGoal === null
    ? "Acima de 15 anos neste ritmo"
    : suite.customScenario.monthsToGoal === 0
      ? "Meta já alcançada!"
      : suite.customScenario.monthsToGoal === 1
        ? `Falta apenas 1 mês para ${formatBrlCompact(metrics.totalTargetCents)}`
        : `Faltam ${suite.customScenario.monthsToGoal} meses para ${formatBrlCompact(metrics.totalTargetCents)}`;

  return `
    <section class="sim-hero-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <span class="badge badge-emerald">PREVISÃO DO SEU PLANO</span>
        <span class="mono" style="font-size:0.74rem;color:var(--gold-bright)">Esforço: ${formatBrl(suite.dailyEffortCents)}/dia</span>
      </div>
      <div style="display:flex;justify-content:space-between;align-items:flex-end;gap:12px">
        <div>
          <div class="mono" style="font-size:1.85rem;font-weight:700;color:var(--text)">${escapeHtml(suite.customScenario.completionDateLabel)}</div>
          <div style="font-size:0.8rem;color:var(--text-secondary)">${escapeHtml(monthsLabel)}</div>
        </div>
        <div style="text-align:right">
          <div style="font-size:0.7rem;color:var(--text-muted)">Hoje</div>
          <div class="mono" style="font-size:0.9rem;font-weight:700;color:var(--emerald-bright)">${money(metrics.totalInvestedCents)}</div>
        </div>
      </div>
      <div class="sim-pill-row">
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">1º Marco</span>
          <span class="sim-mini-pill-val" style="color:var(--emerald-bright)">${escapeHtml(suite.customScenario.phaseOneDateLabel || "—")}</span>
        </div>
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">Juros ganhos</span>
          <span class="sim-mini-pill-val" style="color:var(--gold-bright)">+${formatBrlCompact(suite.customScenario.interestEarnedAtGoalCents)}</span>
        </div>
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">+12m Pós-meta</span>
          <span class="sim-mini-pill-val" style="color:var(--cyan)">${formatBrlCompact(suite.customScenario.postGoal12mBalanceCents)}</span>
        </div>
      </div>
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">Curvas Comparativas</h2>
          <p class="card-sub">Compare seu cenário com turbo, +3% a.a. e dinheiro parado.</p>
        </div>
      </div>
      ${renderSimulatorCurves(suite, metrics.totalTargetCents, metrics.phaseOneTargetCents)}
    </section>

    <section style="display:flex;flex-direction:column;gap:8px">
      <h2 class="card-title" style="padding:0 2px">6 Cenários Comparados</h2>
      <div class="scenario-carousel">
        ${suite.allScenarios.map((sc) => {
          const isSel = sc.id === activeScenario.id;
          return `
            <button type="button" class="scenario-card ${isSel ? "selected" : ""}" data-select-scenario="${escapeHtml(sc.id)}" style="border-color:${isSel ? sc.color : "var(--outline)"};background:${isSel ? `${sc.color}20` : "var(--surface)"};text-align:left">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                <strong style="font-size:0.84rem;color:${sc.color}">${escapeHtml(sc.title)}</strong>
                <span class="badge badge-muted" style="padding:2px 6px;font-size:0.65rem">${sc.monthsToGoal === 0 ? "Agora" : sc.monthsToGoal !== null ? `${sc.monthsToGoal}m` : "15a+"}</span>
              </div>
              <div class="mono" style="font-size:1.05rem;font-weight:700;color:var(--text)">${escapeHtml(sc.completionDateLabel)}</div>
              <div style="font-size:0.72rem;color:var(--text-secondary)">${escapeHtml(sc.subtitle)}</div>
              <div style="font-size:0.68rem;color:var(--text-muted)">Passiva: ${formatBrl(sc.estimatedMonthlyPassiveCents)}/mês</div>
            </button>
          `;
        }).join("")}
      </div>
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">Seu Dinheiro vs Juros Compostos</h2>
          <p class="card-sub">Cenário ativo: ${escapeHtml(activeScenario.title)}</p>
        </div>
        <span class="badge badge-gold">+${suite.monthsSavedByInterest}m ganhos</span>
      </div>
      <div class="principal-split-bar">
        <div style="width:${principalPct}%;background:var(--emerald-bright)"></div>
        <div style="width:${interestPct}%;background:var(--gold-bright)"></div>
      </div>
      <div style="display:flex;justify-content:space-between;gap:10px;font-size:0.8rem">
        <span><span class="cat-dot" style="background:var(--emerald-bright);display:inline-block;margin-right:6px"></span>Investimentos (${principalPct}%)</span>
        <strong class="mono" style="color:var(--gold-bright)">Juros: +${formatBrl(interestCents)} (${interestPct}%)</strong>
      </div>
      <div style="font-size:0.76rem;color:var(--text-secondary)">Juros compostos economizam aproximadamente <strong style="color:var(--emerald-bright)">${suite.monthsSavedByInterest} meses</strong> frente ao dinheiro parado.</div>
    </section>

    <section class="card">
      <h2 class="card-title">Planejador Reverso</h2>
      <p class="card-sub">Quanto investir por mês para atingir ${formatBrlCompact(metrics.totalTargetCents)} em cada prazo:</p>
      <div style="display:flex;flex-direction:column;gap:8px">
        ${suite.reverseTargets.map((r) => `
          <div class="contrib-row" style="padding:10px 12px">
            <div style="flex:1">
              <strong class="mono">${r.months} meses</strong>
              <span style="font-size:0.76rem;color:var(--text-secondary);margin-left:6px">(${escapeHtml(r.dateLabel)})</span>
            </div>
            <div style="text-align:right">
              <div class="mono" style="color:var(--emerald-bright);font-weight:700">${r.alreadyReached ? "Atingida!" : `${formatBrlWhole(r.requiredMonthlyCents)}/mês`}</div>
              ${!r.alreadyReached ? `<div class="mono" style="font-size:0.7rem;color:var(--text-muted)">~${formatBrl(r.dailyCents)}/dia</div>` : ""}
            </div>
          </div>
        `).join("")}
      </div>
    </section>

    <section class="card">
      <h2 class="card-title">Renda Passiva Estimada na Meta</h2>
      <div class="stat-card-grid">
        <div class="sim-mini-pill" style="padding:12px">
          <span class="sim-mini-pill-label">Renda passiva mensal</span>
          <span class="mono" style="font-size:1.05rem;font-weight:700;color:var(--emerald-bright)">${formatBrl(activeScenario.estimatedMonthlyPassiveCents)}/mês</span>
        </div>
        <div class="sim-mini-pill" style="padding:12px">
          <span class="sim-mini-pill-label">Saldo +12m pós-meta</span>
          <span class="mono" style="font-size:1.05rem;font-weight:700;color:var(--cyan)">${formatBrlCompact(activeScenario.postGoal12mBalanceCents)}</span>
        </div>
      </div>
    </section>

    <section class="card">
      <h2 class="card-title">Matriz de Sensibilidade (Investimento × Rentabilidade)</h2>
      <div class="matrix-wrap">
        <table class="matrix-table">
          <thead>
            <tr>
              <th>Investimento / Taxa</th>
              ${suite.matrixYields.map((y) => `<th>${y}% a.a.</th>`).join("")}
            </tr>
          </thead>
          <tbody>
            ${suite.matrixCells.map((row, rIdx) => `
              <tr>
                <th style="text-align:left">${formatBrlWhole(suite.matrixAmountsCents[rIdx])}</th>
                ${row.map((cell) => {
                  const bg = cell.monthsToGoal === null ? "var(--surface-variant)"
                    : cell.monthsToGoal <= 12 ? "rgba(16,185,129,0.22)"
                    : cell.monthsToGoal <= 24 ? "rgba(56,189,248,0.18)"
                    : "rgba(245,158,11,0.14)";
                  return `<td class="matrix-cell" style="background:${bg}"><strong>${escapeHtml(cell.dateLabel)}</strong><div style="font-size:0.68rem;color:var(--text-secondary)">${cell.monthsToGoal ?? "—"}m</div></td>`;
                }).join("")}
              </tr>
            `).join("")}
          </tbody>
        </table>
      </div>
    </section>

    <section class="card">
      <h2 class="card-title">Linha do Tempo das Fases</h2>
      <div style="display:flex;flex-direction:column;gap:8px">
        ${suite.milestones.map((m) => `
          <div class="contrib-row" style="padding:10px 12px">
            <span class="cat-dot" style="background:${m.reachedNow ? "var(--emerald-bright)" : m.highlight ? "var(--gold-bright)" : "var(--cyan)"}"></span>
            <div style="flex:1;min-width:0">
              <div style="font-weight:700;font-size:0.86rem">${escapeHtml(m.title)}</div>
              <div class="mono" style="font-size:0.76rem;color:var(--text-secondary)">${formatBrlWhole(m.targetCents)}</div>
            </div>
            <span class="badge ${m.reachedNow ? "badge-emerald" : "badge-muted"}">${escapeHtml(m.dateLabel)}</span>
          </div>
        `).join("")}
      </div>
    </section>
  `;
}

function renderMentor(metrics) {
  const suite = buildSimulationSuite(metrics, simParams);
  let body = "";

  if (mentorSubTab === "simulator") {
    body = `
      <div id="simOutputContainer" style="display:flex;flex-direction:column;gap:16px">
        ${renderSimDynamicOutput(metrics, suite)}
      </div>
      <section class="card">
        <div class="card-header">
          <h2 class="card-title">Variáveis da Simulação</h2>
          <span class="badge badge-cyan">Tempo real</span>
        </div>
        <div style="display:flex;flex-direction:column;gap:12px">
          <div class="slider-group">
            <div class="slider-header"><span>Investimento mensal</span><strong id="simMonthlyLabel">${formatBrlWhole(simParams.monthlyContributionCents)}</strong></div>
            <input type="range" id="simMonthly" min="100" max="5000" step="50" value="${Math.round(simParams.monthlyContributionCents / 100)}" />
          </div>
          <div class="slider-group">
            <div class="slider-header"><span>Rentabilidade anual (% a.a.)</span><strong id="simYieldLabel">${simParams.annualYieldPercent.toFixed(1).replace(".", ",")}%</strong></div>
            <input type="range" id="simYield" min="0" max="20" step="0.5" value="${simParams.annualYieldPercent}" />
          </div>
          <div class="slider-group">
            <div class="slider-header"><span>Bônus anual (13º em dez)</span><strong id="simBonusLabel">${formatBrlWhole(simParams.annualBonusCents)}</strong></div>
            <input type="range" id="simBonus" min="0" max="5000" step="250" value="${Math.round(simParams.annualBonusCents / 100)}" />
          </div>
          <div class="slider-group">
            <div class="slider-header"><span>Reforço imediato único</span><strong id="simBoostLabel">${formatBrlWhole(simParams.oneTimeBoostCents)}</strong></div>
            <input type="range" id="simBoost" min="0" max="5000" step="100" value="${Math.round(simParams.oneTimeBoostCents / 100)}" />
          </div>
          <div class="slider-group">
            <div class="slider-header"><span>Reajuste anual do investimento</span><strong id="simStepUpLabel">${simParams.annualStepUpPercent}%/ano</strong></div>
            <input type="range" id="simStepUp" min="0" max="25" step="1" value="${simParams.annualStepUpPercent}" />
          </div>
        </div>
      </section>
      <section class="card" style="border-color:rgba(56,189,248,0.4);background:rgba(56,189,248,0.06)">
        <div class="card-title-row">
          <span style="color:var(--cyan);display:inline-flex">${ICONS.sparkles}</span>
          <h2 class="card-title">Diagnóstico do Agente IA</h2>
        </div>
        <p class="card-sub">Salve uma síntese completa desta simulação na aba Dicas para consultar quando quiser.</p>
        <button class="btn btn-primary btn-block" id="saveSimTipBtn">Salvar análise nas Dicas</button>
      </section>
    `;
  } else if (mentorSubTab === "chat") {
    body = `
      <section class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Pergunte qualquer cenário ao seu Agente IA</h2>
            <p class="card-sub">Respostas calculadas na hora com base nos seus investimentos, fases e simulações.</p>
          </div>
          <button class="btn btn-sm btn-outline" id="clearChatBtn">Limpar</button>
        </div>
        <div class="chip-row">
          ${[
            "Quando vou bater a meta?",
            "Quanto investir em 12 meses?",
            "Qual o impacto de pular 2 meses?",
            "Quanto os juros ajudam?",
            "Dividir meta semanal e diária"
          ].map((q) => `<button class="chip" data-quick-q="${escapeHtml(q)}">${escapeHtml(q)}</button>`).join("")}
        </div>
        <div class="chat-messages" id="chatMessagesBox">
          ${chatMessages.map((m) => `<div class="chat-bubble ${m.isUser ? "user" : "bot"}">${escapeHtml(m.text)}</div>`).join("")}
        </div>
        <form id="chatForm" style="display:flex;gap:8px">
          <input class="input" id="chatInput" type="text" placeholder="Pergunte sobre prazo, investimentos, juros..." style="flex:1" />
          <button class="btn btn-primary" type="submit">Enviar</button>
        </form>
      </section>
    `;
  } else {
    const tipTopics = [
      "Acelerar primeiros 5 mil",
      "Plano +5 mil em 2027",
      "Onde investir com segurança",
      "Manter constância mensal",
      "Cortar gastos invisíveis"
    ];
    body = `
      <section class="card">
        <div class="card-title-row">
          <span class="cta-icon-circle" style="width:38px;height:38px;background:rgba(245,158,11,0.16);color:var(--gold-bright)">${ICONS.sparkles}</span>
          <div>
            <h2 class="card-title">Gerador de Dicas Rápidas</h2>
            <p class="card-sub">Dicas salvas automaticamente para consulta offline</p>
          </div>
        </div>
        <div class="chip-row">
          ${tipTopics.map((topic) =>
            `<button class="chip ${customTipTopic === topic ? "selected" : ""}" data-select-tip-topic="${escapeHtml(topic)}">${escapeHtml(topic)}</button>`
          ).join("")}
        </div>
        <div class="field">
          <label for="customTipQuestionInput">Dúvida ou situação atual (opcional)</label>
          <input class="input" id="customTipQuestionInput" type="text" maxlength="160" placeholder="Ex: Consigo guardar R$ 300 por mês, como dividir?" value="${escapeHtml(customTipQuestion)}" />
        </div>
        <button class="btn btn-primary btn-block" id="generateCustomTipBtn">
          ${ICONS.sparkles}
          <span>Gerar Dica Personalizada</span>
        </button>
      </section>
      <section class="history-section">
        <h2 class="history-title">Dicas & Relatórios Salvos</h2>
        ${state.tips.length === 0
          ? `<section class="card"><p class="card-sub">Gere sua primeira dica acima ou peça uma análise na aba Simulador. Todas ficam salvas automaticamente.</p></section>`
          : `<div style="display:flex;flex-direction:column;gap:10px">
              ${state.tips.map((t) => `
                <section class="card" style="${t.bookmarked ? "border-color:rgba(245,158,11,0.5)" : ""}">
                  <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:10px">
                    <span class="badge badge-cyan">${escapeHtml(t.focusTopic)}</span>
                    <div style="display:flex;gap:6px">
                      <button class="icon-btn ${t.bookmarked ? "active" : ""}" data-bookmark-tip="${t.id}" aria-label="Favoritar">${t.bookmarked ? ICONS.bookmarkFill : ICONS.bookmark}</button>
                      <button class="icon-btn danger" data-del-tip="${t.id}" aria-label="Excluir dica">${ICONS.trash}</button>
                    </div>
                  </div>
                  <div style="font-weight:700;font-size:0.98rem">${escapeHtml(t.title)}</div>
                  <p class="card-sub">${escapeHtml(t.summary)}</p>
                  ${(t.actionStep || t.estimatedImpact) ? `
                    <div class="sim-mini-pill" style="padding:10px 12px;gap:4px">
                      ${t.actionStep ? `<div style="font-size:0.8rem;color:var(--text)">Ação: ${escapeHtml(t.actionStep)}</div>` : ""}
                      ${t.estimatedImpact ? `<div style="font-size:0.74rem;color:var(--emerald-bright)">Impacto: ${escapeHtml(t.estimatedImpact)}</div>` : ""}
                    </div>
                  ` : ""}
                </section>
              `).join("")}
            </div>`}
      </section>
    `;
  }

  return `
    <div class="segmented">
      <button class="${mentorSubTab === "simulator" ? "active" : ""}" data-mentor-tab="simulator">Simulador</button>
      <button class="${mentorSubTab === "chat" ? "active" : ""}" data-mentor-tab="chat">Agente IA</button>
      <button class="${mentorSubTab === "tips" ? "active" : ""}" data-mentor-tab="tips">Dicas</button>
    </div>
    ${body}
  `;
}

function renderGoals() {
  if (!goalsDraft) {
    goalsDraft = {
      phases: state.profile.goalPhases.map((p) => ({ ...p, amountReais: String(Math.round(p.targetCents / 100)) })),
      monthlyReais: String(Math.round(state.profile.monthlyGoalCents / 100)),
      targetYear: String(state.profile.targetYear),
      investorProfile: state.profile.investorProfile,
      error: ""
    };
  }
  const totalReais = goalsDraft.phases.reduce((sum, p) => sum + (parseInt(p.amountReais, 10) || 0), 0);
  const monthlyCents = (parseInt(goalsDraft.monthlyReais, 10) || 0) * 100;
  const weeklyCents = monthlyCents > 0 ? Math.round((monthlyCents * 12) / 52) : 0;
  const dailyCents = monthlyCents > 0 ? Math.round(monthlyCents / 30) : 0;

  return `
    <section class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">Metas Visuais</h2>
          <p class="card-sub">Crie e personalize quantas fases quiser para acompanhar sua jornada de investimentos.</p>
        </div>
        <span class="badge badge-emerald">${goalsDraft.phases.length} ${goalsDraft.phases.length === 1 ? "fase" : "fases"}</span>
      </div>

      <div class="toggle-row">
        <span style="font-size:0.86rem;color:var(--text-secondary)">Meta total somada</span>
        <strong class="mono" id="goalsTotalPreview" style="color:var(--gold-bright);font-size:1.05rem">${formatBrlWhole(totalReais * 100)}</strong>
      </div>

      <div style="display:flex;flex-direction:column;gap:10px">
        ${goalsDraft.phases.map((p, idx) => {
          const accent = idx % 3 === 0 ? "#34D399" : idx % 3 === 1 ? "#FBBF24" : "#38BDF8";
          return `
            <div class="phase-edit-card">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <div style="display:flex;align-items:center;gap:8px">
                  <span class="phase-badge-circle" style="background:${accent}26;color:${accent}">F${idx + 1}</span>
                  <strong style="font-size:0.88rem">Fase ${idx + 1}</strong>
                </div>
                ${goalsDraft.phases.length > 1
                  ? `<button class="icon-btn danger" data-del-phase="${idx}" aria-label="Remover fase ${idx + 1}">${ICONS.trash}</button>`
                  : ""}
              </div>
              <div class="input-row">
                <div class="field">
                  <label>Nome da fase</label>
                  <input class="input" type="text" maxlength="50" data-phase-title="${idx}" value="${escapeHtml(p.title)}" placeholder="Ex: Reserva, Liberdade..." />
                </div>
                <div class="field">
                  <label>Valor (R$)</label>
                  <input class="input mono" type="number" min="100" step="100" data-phase-amount="${idx}" value="${escapeHtml(p.amountReais)}" />
                </div>
              </div>
            </div>
          `;
        }).join("")}
      </div>

      <button class="btn btn-outline-emerald btn-block" id="addPhaseBtn" ${goalsDraft.phases.length >= 10 ? "disabled" : ""}>
        ${ICONS.plus}
        <span>${goalsDraft.phases.length >= 10 ? "Limite de 10 fases atingido" : "Adicionar nova fase"}</span>
      </button>
    </section>

    <section class="card">
      <h2 class="card-title">Ritmo de Investimentos</h2>
      <div class="input-row">
        <div class="field">
          <label for="goalMonthlyInput">Meta mensal (R$)</label>
          <input class="input mono" id="goalMonthlyInput" type="number" min="1" value="${escapeHtml(goalsDraft.monthlyReais)}" />
        </div>
        <div class="field">
          <label for="goalYearInput">Ano alvo</label>
          <input class="input mono" id="goalYearInput" type="number" min="2026" max="2050" value="${escapeHtml(goalsDraft.targetYear)}" />
        </div>
      </div>

      <div class="cadence-card">
        <span class="kpi-label" style="color:var(--cyan)">METAS SEMANAL E DIÁRIA</span>
        <div class="grid-2">
          <div class="cadence-tile">
            <span class="kpi-label">Meta semanal</span>
            <span class="kpi-value" id="weeklyGoalPreview" style="color:var(--emerald-bright)">${weeklyCents > 0 ? formatBrl(weeklyCents) : "—"}</span>
            <span class="kpi-caption">~4,3 semanas/mês</span>
          </div>
          <div class="cadence-tile">
            <span class="kpi-label">Meta diária</span>
            <span class="kpi-value" id="dailyGoalPreview" style="color:var(--gold-bright)">${dailyCents > 0 ? formatBrl(dailyCents) : "—"}</span>
            <span class="kpi-caption">Base: 30 dias/mês</span>
          </div>
        </div>
        <span style="font-size:0.75rem;color:var(--text-muted)">Calculado automaticamente a partir da sua meta mensal.</span>
      </div>

      <div class="field">
        <label>Perfil para dicas da IA</label>
        <div class="chip-row">
          ${INVESTOR_PROFILES.map((ip) =>
            `<button class="chip ${goalsDraft.investorProfile === ip.id ? "selected" : ""}" data-goal-profile="${ip.id}">${ip.name}</button>`
          ).join("")}
        </div>
        <span style="font-size:0.78rem;color:var(--text-secondary)">${escapeHtml(getInvestorProfile(goalsDraft.investorProfile).desc)}</span>
      </div>
    </section>

    ${goalsDraft.error ? `<div class="error-box">${escapeHtml(goalsDraft.error)}</div>` : ""}

    <button class="btn btn-primary btn-block" id="saveGoalsBtn">Salvar Metas</button>

    <button type="button" class="cta-card-surface" id="goalsOpenSettingsCard">
      <span style="color:var(--cyan);display:inline-flex">${ICONS.settings}</span>
      <span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px">
        <strong style="font-size:0.95rem;color:var(--text)">Configurações do Investidor</strong>
        <span style="font-size:0.8rem;color:var(--text-secondary)">Defina seu nome, tipos de investimento, privacidade e conta</span>
      </span>
      <span style="color:var(--text-secondary);display:inline-flex">${ICONS.chevronRight}</span>
    </button>
  `;
}

function renderSettings() {
  const p = state.profile;
  const initials = (p.investorName || "").trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join("");

  return `
    <section class="card">
      <div style="display:flex;align-items:center;gap:12px">
        <div class="avatar-circle">${initials ? escapeHtml(initials) : ICONS.user}</div>
        <div style="min-width:0">
          <h2 class="card-title" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${p.investorName.trim() ? escapeHtml(p.investorName.trim()) : "Perfil do Investidor"}</h2>
          <p class="card-sub">${currentUser ? escapeHtml(currentUser.email || "Conta Google conectada") : "Salvo neste navegador"}</p>
        </div>
      </div>
      <div class="field">
        <label for="settingName">Seu nome</label>
        <input class="input" id="settingName" type="text" maxlength="60" value="${escapeHtml(p.investorName)}" placeholder="Como deseja ser chamado?" />
      </div>
      <div class="field">
        <label for="settingPayerEmail">E-mail do pagador (Pix / Mercado Pago)</label>
        <input class="input" id="settingPayerEmail" type="email" maxlength="120" value="${escapeHtml(p.payerEmail || currentUser?.email || "")}" placeholder="voce@exemplo.com" />
        <span style="font-size:0.74rem;color:var(--text-muted)">Preenchido automaticamente ao gerar Pix ou Checkout Online.</span>
      </div>
      <div class="field">
        <label>Perfil de investidor (utilizado na Análise & Projeção)</label>
        <div class="chip-row">
          ${INVESTOR_PROFILES.map((ip) =>
            `<button class="chip ${p.investorProfile === ip.id ? "selected" : ""}" data-setting-profile="${ip.id}">${ip.name}</button>`
          ).join("")}
        </div>
      </div>
      <button class="btn ${profileSavedFeedback ? "btn-saved" : "btn-primary"} btn-block" id="saveProfileBtn">
        ${profileSavedFeedback ? `${ICONS.checkCircle}<span>Perfil salvo!</span>` : "Salvar perfil"}
      </button>
      ${profileSavedFeedback ? `
        <div class="inline-saved-feedback" id="profileSavedFeedbackBox" role="status">
          ${ICONS.checkCircle}<span>Alterações salvas com sucesso!</span>
        </div>
      ` : ""}
    </section>

    <section class="card">
      <h2 class="card-title">Tipos de Investimento</h2>
      <p class="card-sub">Ative as categorias que você utiliza e escolha sua categoria padrão.</p>
      <div class="chip-row">
        ${ASSET_CATEGORIES.map((c) => {
          const active = p.enabledCategories.includes(c.id);
          return `<button class="chip ${active ? "selected" : ""}" data-toggle-cat="${c.id}">
            <span class="cat-dot" style="background:${c.color};width:8px;height:8px"></span>${escapeHtml(c.short)}
          </button>`;
        }).join("")}
      </div>
      <div class="field">
        <label for="settingDefaultCat">Categoria padrão para investimentos rápidos</label>
        <select class="select" id="settingDefaultCat">
          ${ASSET_CATEGORIES.filter((c) => p.enabledCategories.includes(c.id)).map((c) =>
            `<option value="${c.id}" ${p.defaultCategory === c.id ? "selected" : ""}>${escapeHtml(c.name)}</option>`
          ).join("")}
        </select>
      </div>
      <div class="field">
        <label>Ativos favoritos / personalizados (opcional)</label>
        <div style="display:flex;gap:8px">
          <input class="input" id="customAssetInput" type="text" maxlength="40" placeholder="Ex: BDR, ETF IVVB11, Debênture..." style="flex:1" />
          <button class="btn btn-outline-emerald" id="addCustomAssetBtn">Adicionar</button>
        </div>
        ${p.customAssetTypes.length ? `
          <div class="chip-row" style="margin-top:6px">
            ${p.customAssetTypes.map((name, i) => `<button class="chip" data-del-custom="${i}">${escapeHtml(name)} ×</button>`).join("")}
          </div>
        ` : ""}
      </div>
    </section>

    <section class="card">
      <h2 class="card-title">Preferências Básicas</h2>
      <div class="toggle-row">
        <div>
          <div style="font-weight:600;font-size:0.9rem">Modo Privacidade</div>
          <div style="font-size:0.76rem;color:var(--text-secondary)">Oculta saldos e valores nos cards e gráficos</div>
        </div>
        <label class="switch">
          <input type="checkbox" id="settingHideBalances" ${p.hideBalances ? "checked" : ""} />
          <span class="switch-slider"></span>
        </label>
      </div>
      <div style="font-size:0.8rem;color:var(--text-secondary);margin-top:4px">Exporte seus dados em JSON (backup completo) ou CSV (planilhas Excel / Google Sheets).</div>
      <div class="chip-row">
        <button class="btn btn-outline-emerald" id="exportDataBtn">Exportar JSON</button>
        <button class="btn btn-outline" id="exportCsvBtn">Exportar CSV</button>
        <label class="btn btn-outline" style="cursor:pointer">
          Importar JSON
          <input type="file" id="importDataInput" accept="application/json" style="display:none" />
        </label>
        <button class="btn btn-outline" id="seedDemoSettingsBtn">Carregar exemplo</button>
        <button class="btn btn-danger" id="resetAllDataBtn">Zerar dados</button>
      </div>
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">${currentUser ? "Conta Google sincronizada" : "Conta e Sincronização"}</h2>
          <p class="card-sub">${currentUser
            ? `Sincronizado em tempo real com ${escapeHtml(currentUser.email || "sua conta Google")} (mesmo banco do app Android).`
            : "Conecte sua conta Google para sincronizar investimentos, fases e preferências com o app Android."}</p>
        </div>
        <span class="badge ${currentUser ? "badge-emerald" : "badge-cyan"}">${currentUser ? "Nuvem OK" : "Local"}</span>
      </div>
      <div class="chip-row">
        ${currentUser
          ? `<button class="btn btn-outline" id="settingsSignOutBtn">Desconectar conta Google</button>`
          : `<button class="btn btn-primary" id="settingsSignInBtn">Conectar com Google</button>`}
      </div>
    </section>

    <section class="card">
      <div>
        <h2 class="card-title">Governança e Informações Legais</h2>
        <p class="card-sub">Transparência, privacidade e aviso regulatório</p>
      </div>
      <div class="legal-disclaimer-box">
        Aviso Legal: as projeções, simulações e análises apresentadas nesta plataforma têm caráter exclusivamente informativo e educacional, não constituindo recomendação de investimento, consultoria financeira ou oferta de valores mobiliários.
      </div>
      <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px">
        <button type="button" class="btn btn-outline" id="openPrivacyPolicyBtn">Privacidade</button>
        <button type="button" class="btn btn-outline" id="openTermsBtn">Termos</button>
      </div>
    </section>

    <div class="app-version-footer">Meta 10K · Versão Web · Private Wealth</div>
  `;
}

function bindOverviewEvents() {
  document.querySelectorAll("[data-quick]").forEach((btn) => {
    btn.onclick = () => {
      const cents = Number(btn.dataset.quick);
      const metrics = computeMetrics(state);
      const phase = metrics.totalInvestedCents < metrics.phaseOneTargetCents ? "BASE_5K" : "META_2027";
      openCheckoutModal({
        amountCents: cents,
        category: state.profile.defaultCategory,
        phase,
        note: "Investimento rápido",
        investedDateMillis: Date.now(),
        monthKey: currentMonthKey()
      });
    };
  });

  const quickCustomBtn = document.getElementById("quickCustomBtn");
  if (quickCustomBtn) quickCustomBtn.onclick = () => openContribModal(null);

  const overviewMentorCta = document.getElementById("overviewMentorCta");
  if (overviewMentorCta) {
    overviewMentorCta.onclick = () => {
      mentorSubTab = "tips";
      setTab("mentor");
    };
  }

  const overviewOpenTxBtn = document.getElementById("overviewOpenTxBtn");
  if (overviewOpenTxBtn) {
    overviewOpenTxBtn.onclick = () => setTab("transactions");
  }

  document.querySelectorAll("[data-cal-mode]").forEach((btn) => {
    btn.onclick = () => {
      calendarMode = btn.dataset.calMode;
      render();
    };
  });

  const nextSuggestedBtn = document.getElementById("nextSuggestedDepositBtn");
  if (nextSuggestedBtn) {
    nextSuggestedBtn.onclick = () => {
      const num = parseInt(nextSuggestedBtn.dataset.nextDeposit, 10);
      if (num >= 1 && num <= TARGET_DEPOSIT_MAX) {
        toggleDepositNumber(num, true);
      }
    };
  }

  const jumpNextBtn = document.getElementById("jumpNextDepositBtn");
  if (jumpNextBtn) {
    jumpNextBtn.onclick = () => {
      depositRange = jumpNextBtn.dataset.jumpRange || "1-40";
      render();
    };
  }

  document.querySelectorAll("[data-deposit-filter]").forEach((btn) => {
    btn.onclick = () => {
      depositFilter = btn.dataset.depositFilter || "all";
      render();
    };
  });

  const searchInput = document.getElementById("depositSearchInput");
  const searchClear = document.getElementById("depositSearchClear");
  if (searchInput) {
    searchInput.oninput = () => {
      const cleaned = searchInput.value.replace(/\D/g, "").slice(0, 3);
      if (searchInput.value !== cleaned) searchInput.value = cleaned;
      depositSearch = cleaned;
      if (searchClear) searchClear.classList.toggle("hidden", !depositSearch);
      refreshDepositGridOnly();
    };
  }
  if (searchClear) {
    searchClear.onclick = () => {
      depositSearch = "";
      if (searchInput) {
        searchInput.value = "";
        searchInput.focus();
      }
      searchClear.classList.add("hidden");
      refreshDepositGridOnly();
    };
  }

  bindDepositGridEvents();

  document.querySelectorAll("[data-mark-month]").forEach((btn) => {
    btn.onclick = () => {
      const mk = btn.dataset.markMonth;
      const amt = Math.max(100, parseInt(btn.dataset.amt, 10) || state.profile.monthlyGoalCents);
      const metrics = computeMetrics(state);
      const phase = metrics.totalInvestedCents < metrics.phaseOneTargetCents ? "BASE_5K" : "META_2027";
      openCheckoutModal({
        amountCents: amt,
        category: state.profile.defaultCategory,
        phase,
        note: `Investimento mensal (${formatMonthLabel(mk)})`,
        investedDateMillis: monthKeyToMillis(mk),
        monthKey: mk,
        monthlyPlanKey: mk
      });
    };
  });

  document.querySelectorAll("[data-unmark-month]").forEach((btn) => {
    btn.onclick = () => {
      const mk = btn.dataset.unmarkMonth;
      const removed = state.contributions.filter((c) => c.monthKey === mk);
      state.contributions = state.contributions.filter((c) => c.monthKey !== mk);
      removed.forEach((r) => syncDeleteContribution(r.id));
      showToast(`Depósito de ${formatMonthLabel(mk)} desmarcado.`);
      render();
    };
  });

  document.querySelectorAll("[data-skip-month]").forEach((btn) => {
    btn.onclick = () => {
      const mk = btn.dataset.skipMonth;
      const skipped = state.profile.skippedMonths.includes(mk);
      state.profile.skippedMonths = skipped
        ? state.profile.skippedMonths.filter((m) => m !== mk)
        : [...state.profile.skippedMonths, mk].sort();
      syncProfileNow();
      showToast(skipped ? `${formatMonthLabel(mk)} reativado.` : `${formatMonthLabel(mk)} pulado — sugestão recalculada!`);
      render();
    };
  });

  const resetCycle = document.getElementById("resetMonthlyCycleBtn");
  if (resetCycle) {
    resetCycle.onclick = () => {
      state.profile.monthlyPlanStartKey = currentMonthKey();
      state.profile.skippedMonths = [];
      syncProfileNow();
      showToast("Novo ciclo de 12 meses iniciado!");
      render();
    };
  }

  const loadDemoBtn = document.getElementById("loadDemoBtn");
  if (loadDemoBtn) {
    loadDemoBtn.onclick = () => {
      const demo = createDemoContributions();
      state.contributions = demo;
      demo.forEach((d) => syncCreateContribution(d));
      showToast("Dados de exemplo carregados!");
      render();
    };
  }

  document.querySelectorAll("[data-history-filter]").forEach((btn) => {
    btn.onclick = () => {
      historyFilter = btn.dataset.historyFilter || "ALL";
      render();
    };
  });

  const histSearchInput = document.getElementById("historySearchInput");
  const histSearchClear = document.getElementById("historySearchClear");
  if (histSearchInput) {
    histSearchInput.oninput = () => {
      historySearch = histSearchInput.value.slice(0, 40);
      if (histSearchClear) histSearchClear.classList.toggle("hidden", !historySearch);
      refreshHistoryListOnly();
    };
  }
  if (histSearchClear) {
    histSearchClear.onclick = () => {
      historySearch = "";
      if (histSearchInput) {
        histSearchInput.value = "";
        histSearchInput.focus();
      }
      histSearchClear.classList.add("hidden");
      refreshHistoryListOnly();
    };
  }

  bindHistoryListEvents();
}

function bindMentorEvents(metrics) {
  document.querySelectorAll("[data-mentor-tab]").forEach((btn) => {
    btn.onclick = () => {
      mentorSubTab = btn.dataset.mentorTab;
      render();
    };
  });

  const bindScenarioCards = () => {
    document.querySelectorAll("[data-select-scenario]").forEach((btn) => {
      btn.onclick = () => {
        selectedSimScenarioId = btn.dataset.selectScenario || "custom";
        refreshSimOutputs();
      };
    });
  };

  const refreshSimOutputs = () => {
    const out = document.getElementById("simOutputContainer");
    if (out) {
      out.innerHTML = renderSimDynamicOutput(metrics, buildSimulationSuite(metrics, simParams));
      bindScenarioCards();
    }
    const mLbl = document.getElementById("simMonthlyLabel");
    if (mLbl) mLbl.textContent = formatBrlWhole(simParams.monthlyContributionCents);
    const yLbl = document.getElementById("simYieldLabel");
    if (yLbl) yLbl.textContent = `${simParams.annualYieldPercent.toFixed(1).replace(".", ",")}%`;
    const bLbl = document.getElementById("simBonusLabel");
    if (bLbl) bLbl.textContent = formatBrlWhole(simParams.annualBonusCents);
    const oLbl = document.getElementById("simBoostLabel");
    if (oLbl) oLbl.textContent = formatBrlWhole(simParams.oneTimeBoostCents);
    const sLbl = document.getElementById("simStepUpLabel");
    if (sLbl) sLbl.textContent = `${simParams.annualStepUpPercent}%/ano`;
  };
  bindScenarioCards();

  const sliderMap = [
    ["simMonthly", (v) => { simParams.monthlyContributionCents = v * 100; }],
    ["simYield", (v) => { simParams.annualYieldPercent = v; }],
    ["simBonus", (v) => { simParams.annualBonusCents = v * 100; }],
    ["simBoost", (v) => { simParams.oneTimeBoostCents = v * 100; }],
    ["simStepUp", (v) => { simParams.annualStepUpPercent = v; }]
  ];
  for (const [id, setter] of sliderMap) {
    const el = document.getElementById(id);
    if (el) {
      el.oninput = (e) => {
        setter(parseFloat(e.target.value) || 0);
        refreshSimOutputs();
      };
    }
  }

  const saveSimTipBtn = document.getElementById("saveSimTipBtn");
  if (saveSimTipBtn) {
    saveSimTipBtn.onclick = () => {
      const suite = buildSimulationSuite(metrics, simParams);
      const tip = {
        id: uid("tip"),
        title: `Simulação: meta em ${suite.customScenario.completionDateLabel}`,
        summary: `Investindo ${formatBrlWhole(simParams.monthlyContributionCents)}/mês a ${simParams.annualYieldPercent.toFixed(1).replace(".", ",")}% a.a., você acumula ${formatBrl(suite.customScenario.interestEarnedAtGoalCents)} só de juros e economiza ${suite.monthsSavedByInterest} meses.`,
        actionStep: `Se acelerar +R$ 150/mês, antecipa para ${suite.boostScenario.completionDateLabel}.`,
        focusTopic: "Análise de Simulação",
        estimatedImpact: `Renda passiva na meta: ${formatBrl(suite.customScenario.estimatedMonthlyPassiveCents)}/mês`,
        bookmarked: false,
        createdAt: Date.now()
      };
      state.tips.unshift(tip);
      syncCreateTip(tip);
      showToast("Análise salva na aba Dicas!");
      render();
    };
  }

  const chatForm = document.getElementById("chatForm");
  if (chatForm) {
    const send = (text) => {
      const clean = text.trim();
      if (!clean) return;
      const suite = buildSimulationSuite(metrics, simParams);
      chatMessages.push({ isUser: true, text: clean });
      chatMessages.push({ isUser: false, text: answerStrategistQuestion(clean, metrics, suite) });
      render();
      const box = document.getElementById("chatMessagesBox");
      if (box) box.scrollTop = box.scrollHeight;
    };
    chatForm.onsubmit = (e) => {
      e.preventDefault();
      const input = document.getElementById("chatInput");
      send(input.value);
    };
    document.querySelectorAll("[data-quick-q]").forEach((btn) => {
      btn.onclick = () => send(btn.dataset.quickQ);
    });
    const clearChat = document.getElementById("clearChatBtn");
    if (clearChat) {
      clearChat.onclick = () => {
        chatMessages = [chatMessages[0]];
        render();
      };
    }
  }

  document.querySelectorAll("[data-select-tip-topic]").forEach((btn) => {
    btn.onclick = () => {
      customTipTopic = btn.dataset.selectTipTopic || "Acelerar primeiros 5 mil";
      render();
    };
  });

  const customTipQuestionEl = document.getElementById("customTipQuestionInput");
  if (customTipQuestionEl) {
    customTipQuestionEl.oninput = (e) => {
      customTipQuestion = e.target.value.slice(0, 160);
    };
  }

  const genCustomTipBtn = document.getElementById("generateCustomTipBtn");
  if (genCustomTipBtn) {
    genCustomTipBtn.onclick = () => {
      const suite = buildSimulationSuite(metrics, simParams);
      const gen = generateLocalTip(metrics, suite, customTipTopic);
      const extraNote = customTipQuestion.trim() ? ` Pergunta considerada: "${customTipQuestion.trim()}".` : "";
      const tip = {
        id: uid("tip"),
        ...gen,
        summary: `${gen.summary}${extraNote}`,
        bookmarked: false,
        createdAt: Date.now()
      };
      state.tips.unshift(tip);
      syncCreateTip(tip);
      customTipQuestion = "";
      showToast("Nova dica salva!");
      render();
    };
  }

  document.querySelectorAll("[data-gen-tip]").forEach((btn) => {
    btn.onclick = () => {
      const suite = buildSimulationSuite(metrics, simParams);
      const gen = generateLocalTip(metrics, suite, btn.dataset.genTip);
      const tip = { id: uid("tip"), ...gen, bookmarked: false, createdAt: Date.now() };
      state.tips.unshift(tip);
      syncCreateTip(tip);
      showToast("Nova dica adicionada!");
      render();
    };
  });

  document.querySelectorAll("[data-bookmark-tip]").forEach((btn) => {
    btn.onclick = () => {
      const t = state.tips.find((item) => item.id === btn.dataset.bookmarkTip);
      if (t) {
        t.bookmarked = !t.bookmarked;
        syncToggleTip(t.id, t.bookmarked);
        render();
      }
    };
  });

  document.querySelectorAll("[data-del-tip]").forEach((btn) => {
    btn.onclick = () => {
      const id = btn.dataset.delTip;
      state.tips = state.tips.filter((item) => item.id !== id);
      syncDeleteTip(id);
      showToast("Dica removida.");
      render();
    };
  });
}

function bindGoalsEvents() {
  const updateTotalPreview = () => {
    const el = document.getElementById("goalsTotalPreview");
    if (!el) return;
    const sum = goalsDraft.phases.reduce((s, p) => s + (parseInt(p.amountReais, 10) || 0), 0);
    el.textContent = formatBrlWhole(sum * 100);
  };

  document.querySelectorAll("[data-phase-title]").forEach((input) => {
    input.oninput = (e) => {
      const idx = parseInt(input.dataset.phaseTitle, 10);
      goalsDraft.phases[idx].title = e.target.value.slice(0, 50);
    };
  });

  document.querySelectorAll("[data-phase-amount]").forEach((input) => {
    input.oninput = (e) => {
      const idx = parseInt(input.dataset.phaseAmount, 10);
      goalsDraft.phases[idx].amountReais = e.target.value;
      updateTotalPreview();
    };
  });

  document.querySelectorAll("[data-del-phase]").forEach((btn) => {
    btn.onclick = () => {
      const idx = parseInt(btn.dataset.delPhase, 10);
      if (goalsDraft.phases.length > 1) {
        goalsDraft.phases.splice(idx, 1);
        render();
      }
    };
  });

  const addPhaseBtn = document.getElementById("addPhaseBtn");
  if (addPhaseBtn) {
    addPhaseBtn.onclick = () => {
      if (goalsDraft.phases.length < 10) {
        goalsDraft.phases.push({
          id: uid("phase"),
          title: `Fase ${goalsDraft.phases.length + 1}`,
          amountReais: "5000"
        });
        render();
      }
    };
  }

  const monthlyInput = document.getElementById("goalMonthlyInput");
  if (monthlyInput) {
    monthlyInput.oninput = (e) => {
      goalsDraft.monthlyReais = e.target.value;
      const cents = (parseInt(e.target.value, 10) || 0) * 100;
      const wEl = document.getElementById("weeklyGoalPreview");
      const dEl = document.getElementById("dailyGoalPreview");
      if (wEl) wEl.textContent = cents > 0 ? formatBrl(Math.round((cents * 12) / 52)) : "—";
      if (dEl) dEl.textContent = cents > 0 ? formatBrl(Math.round(cents / 30)) : "—";
    };
  }

  const yearInput = document.getElementById("goalYearInput");
  if (yearInput) yearInput.oninput = (e) => { goalsDraft.targetYear = e.target.value; };

  document.querySelectorAll("[data-goal-profile]").forEach((btn) => {
    btn.onclick = () => {
      goalsDraft.investorProfile = btn.dataset.goalProfile;
      render();
    };
  });

  const saveBtn = document.getElementById("saveGoalsBtn");
  if (saveBtn) {
    saveBtn.onclick = () => {
      const monthlyReais = parseInt(goalsDraft.monthlyReais, 10) || 0;
      const year = parseInt(goalsDraft.targetYear, 10) || 0;
      const parsed = goalsDraft.phases.map((p, idx) => ({
        id: p.id || uid("phase"),
        title: (p.title || "").trim().slice(0, 50) || `Fase ${idx + 1}`,
        targetCents: Math.max(0, parseInt(p.amountReais, 10) || 0) * 100
      }));
      const badIdx = parsed.findIndex((p) => p.targetCents < 10000);
      if (badIdx >= 0) {
        goalsDraft.error = `A Fase ${badIdx + 1} deve ter valor mínimo de R$ 100.`;
        render();
        return;
      }
      if (monthlyReais < 1) {
        goalsDraft.error = "A meta mensal deve ser de pelo menos R$ 1.";
        render();
        return;
      }
      if (year < 2026 || year > 2050) {
        goalsDraft.error = "Informe um ano alvo entre 2026 e 2050.";
        render();
        return;
      }

      state.profile.goalPhases = parsed;
      state.profile.monthlyGoalCents = monthlyReais * 100;
      state.profile.targetYear = year;
      state.profile.investorProfile = goalsDraft.investorProfile;
      simParams.monthlyContributionCents = state.profile.monthlyGoalCents;
      goalsDraft.error = "";
      syncProfileNow();
      showToast("Metas e fases salvas!");
      render();
    };
  }

  const goalsOpenSettingsCard = document.getElementById("goalsOpenSettingsCard");
  if (goalsOpenSettingsCard) {
    goalsOpenSettingsCard.onclick = () => setTab("settings");
  }
}

function bindSettingsEvents() {
  const signInBtn = document.getElementById("settingsSignInBtn");
  if (signInBtn) signInBtn.onclick = handleGoogleConnect;
  const signOutBtn = document.getElementById("settingsSignOutBtn");
  if (signOutBtn) signOutBtn.onclick = handleGoogleSignOut;

  const nameInput = document.getElementById("settingName");
  if (nameInput) {
    nameInput.onchange = (e) => {
      state.profile.investorName = e.target.value.trim().slice(0, 60);
      syncProfileNow();
      renderChrome();
      showToast("Nome atualizado!");
    };
  }

  const emailInput = document.getElementById("settingPayerEmail");
  if (emailInput) {
    emailInput.onchange = (e) => {
      state.profile.payerEmail = e.target.value.trim().slice(0, 120);
      syncProfileNow();
      showToast("E-mail do pagador salvo!");
    };
  }

  const saveProfileBtn = document.getElementById("saveProfileBtn");
  if (saveProfileBtn) {
    saveProfileBtn.onclick = () => {
      const nVal = (document.getElementById("settingName")?.value || "").trim().slice(0, 60);
      const eVal = (document.getElementById("settingPayerEmail")?.value || "").trim().slice(0, 120);
      state.profile.investorName = nVal;
      state.profile.payerEmail = eVal;
      syncProfileNow();
      profileSavedFeedback = true;
      if (profileSavedTimer) clearTimeout(profileSavedTimer);
      profileSavedTimer = setTimeout(() => {
        profileSavedFeedback = false;
        if (currentTab === "settings") render();
      }, 2800);
      showToast("Perfil salvo com sucesso!");
      render();
    };
  }

  document.querySelectorAll("[data-setting-profile]").forEach((btn) => {
    btn.onclick = () => {
      state.profile.investorProfile = btn.dataset.settingProfile;
      syncProfileNow();
      render();
    };
  });

  const hideSwitch = document.getElementById("settingHideBalances");
  if (hideSwitch) {
    hideSwitch.onchange = (e) => {
      state.profile.hideBalances = e.target.checked;
      syncProfileNow();
      renderChrome();
      showToast(state.profile.hideBalances ? "Valores ocultados." : "Valores visíveis.");
    };
  }

  document.querySelectorAll("[data-toggle-cat]").forEach((btn) => {
    btn.onclick = () => {
      const catId = btn.dataset.toggleCat;
      const list = state.profile.enabledCategories;
      if (list.includes(catId)) {
        if (list.length <= 1) {
          showToast("Mantenha pelo menos 1 categoria ativa.");
          return;
        }
        state.profile.enabledCategories = list.filter((c) => c !== catId);
        if (!state.profile.enabledCategories.includes(state.profile.defaultCategory)) {
          state.profile.defaultCategory = state.profile.enabledCategories[0];
        }
      } else {
        state.profile.enabledCategories = [...list, catId];
      }
      syncProfileNow();
      render();
    };
  });

  const defaultCatSelect = document.getElementById("settingDefaultCat");
  if (defaultCatSelect) {
    defaultCatSelect.onchange = (e) => {
      state.profile.defaultCategory = e.target.value;
      syncProfileNow();
      showToast("Categoria padrão atualizada!");
    };
  }

  const addCustomBtn = document.getElementById("addCustomAssetBtn");
  if (addCustomBtn) {
    addCustomBtn.onclick = () => {
      const input = document.getElementById("customAssetInput");
      const val = (input?.value || "").trim().slice(0, 40);
      if (!val) return;
      if (!state.profile.customAssetTypes.includes(val)) {
        state.profile.customAssetTypes.push(val);
        syncProfileNow();
        showToast("Ativo personalizado adicionado!");
        render();
      }
    };
  }

  document.querySelectorAll("[data-del-custom]").forEach((btn) => {
    btn.onclick = () => {
      const idx = parseInt(btn.dataset.delCustom, 10);
      state.profile.customAssetTypes.splice(idx, 1);
      syncProfileNow();
      render();
    };
  });

  const exportBtn = document.getElementById("exportDataBtn");
  if (exportBtn) {
    exportBtn.onclick = () => {
      const blob = new Blob([JSON.stringify(state, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `meta10k-backup-${currentMonthKey()}.json`;
      a.click();
      URL.revokeObjectURL(url);
      showToast("Backup JSON exportado!");
    };
  }

  const exportCsvBtn = document.getElementById("exportCsvBtn");
  if (exportCsvBtn) {
    exportCsvBtn.onclick = () => {
      const rows = [
        ["data", "valor_brl", "categoria", "fase", "nota"]
      ];
      const sorted = [...state.contributions].sort((a, b) => b.investedDateMillis - a.investedDateMillis);
      sorted.forEach((c) => {
        const dt = formatDateShort(c.investedDateMillis);
        const val = (c.amountCents / 100).toFixed(2).replace(".", ",");
        const cat = getCategory(c.category).name;
        const phase = c.phase === "META_2027" ? "F2+" : "F1";
        const note = String(c.note || "").replace(/"/g, '""');
        rows.push([dt, val, `"${cat.replace(/"/g, '""')}"`, phase, `"${note}"`]);
      });
      const csv = "\uFEFF" + rows.map((r) => r.join(";")).join("\r\n");
      const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `meta10k-investimentos-${currentMonthKey()}.csv`;
      a.click();
      URL.revokeObjectURL(url);
      showToast("Planilha CSV exportada!");
    };
  }

  const importInput = document.getElementById("importDataInput");
  if (importInput) {
    importInput.onchange = async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        const text = await file.text();
        state = importStateJson(text);
        simParams.monthlyContributionCents = state.profile.monthlyGoalCents;
        persist();
        showToast("Backup importado com sucesso!");
        render();
      } catch {
        showToast("Arquivo JSON inválido.");
      }
    };
  }

  const seedBtn = document.getElementById("seedDemoSettingsBtn");
  if (seedBtn) {
    seedBtn.onclick = () => {
      state.contributions = createDemoContributions();
      persist();
      showToast("Investimentos de exemplo carregados!");
      render();
    };
  }

  const resetBtn = document.getElementById("resetAllDataBtn");
  if (resetBtn) {
    resetBtn.onclick = () => {
      if (confirm("Tem certeza? Isso apagará seus investimentos, fases e configurações neste navegador.")) {
        state = createDefaultState();
        simParams.monthlyContributionCents = state.profile.monthlyGoalCents;
        persist();
        showToast("Dados zerados.");
        render();
      }
    };
  }

  const openLegalModal = (type) => {
    if (!txDetailModal || !txDetailModalBody) return;
    const titleEl = document.getElementById("txDetailModalTitle");
    if (titleEl) {
      titleEl.textContent = type === "privacy" ? "Política de Privacidade" : "Termos de Uso";
    }
    const content = type === "privacy"
      ? "Seus registros patrimoniais permanecem vinculados exclusivamente à sua conta Google ou localmente neste navegador. Não comercializamos nem compartilhamos dados pessoais com terceiros. Pagamentos via Pix, Cartão ou Boleto são processados diretamente pelo Mercado Pago sob criptografia. Você pode ocultar valores, exportar ou excluir seus dados a qualquer momento."
      : "O Meta 10K é uma ferramenta pessoal de organização e acompanhamento patrimonial. Cálculos de juros compostos, datas estimadas e diagnósticos automáticos dependem dos parâmetros informados pelo usuário e não garantem rentabilidade futura. Decisões financeiras são de responsabilidade exclusiva do investidor.";
    txDetailModalBody.innerHTML = `
      <div class="receipt-accent-bar"></div>
      <p style="margin:4px 0 0;font-size:0.86rem;line-height:1.55;color:var(--text-secondary)">${content}</p>
      <div style="display:flex;justify-content:flex-end;margin-top:6px">
        <button type="button" class="btn btn-primary" id="legalModalCloseBtn">Entendido</button>
      </div>
    `;
    txDetailModal.classList.remove("hidden");
    const closeLegalBtn = document.getElementById("legalModalCloseBtn");
    if (closeLegalBtn) closeLegalBtn.onclick = closeTxDetailModal;
  };

  const privacyBtn = document.getElementById("openPrivacyPolicyBtn");
  if (privacyBtn) privacyBtn.onclick = () => openLegalModal("privacy");
  const termsBtn = document.getElementById("openTermsBtn");
  if (termsBtn) termsBtn.onclick = () => openLegalModal("terms");
}

const TX_SORT_MODES = [
  { id: "NEWEST", label: "Mais recentes" },
  { id: "OLDEST", label: "Mais antigos" },
  { id: "HIGHEST", label: "Maior valor" },
  { id: "LOWEST", label: "Menor valor" }
];

function formatDateTimePt(millis) {
  const d = new Date(millis);
  const dd = String(d.getDate()).padStart(2, "0");
  const mm = String(d.getMonth() + 1).padStart(2, "0");
  const yyyy = d.getFullYear();
  const hh = String(d.getHours()).padStart(2, "0");
  const min = String(d.getMinutes()).padStart(2, "0");
  return `${dd}/${mm}/${yyyy} • ${hh}:${min}`;
}

function parseWebTransaction(c) {
  const note = String(c.note || "");
  const isMp = /pago via mp/i.test(note);
  const isPix = isMp && /pix/i.test(note);
  const is141 = /dep[oó]sito\s+#\d+\s+do\s+calend[aá]rio/i.test(note);
  const isMonthly = /aporte mensal|investimento mensal/i.test(note);

  let originKey = "MANUAL";
  let originLabel = "Manual";
  let originBadge = "Manual";
  let originColor = "var(--cyan)";
  let originIcon = ICONS.wallet;

  if (isPix) {
    originKey = "PIX";
    originLabel = "MP • Pix";
    originBadge = "MP • Pix";
    originColor = "var(--emerald-bright)";
    originIcon = ICONS.verified;
  } else if (isMp) {
    originKey = "MP";
    originLabel = "MP • Online";
    originBadge = "Pago via MP";
    originColor = "var(--emerald-bright)";
    originIcon = ICONS.verified;
  } else if (is141) {
    originKey = "141";
    originLabel = "Calendário 1–141";
    originBadge = "1–141";
    originColor = "var(--gold-bright)";
    originIcon = ICONS.calendar;
  } else if (isMonthly) {
    originKey = "MONTHLY";
    originLabel = "Plano Mensal";
    originBadge = "Mensal";
    originColor = "var(--cyan)";
    originIcon = ICONS.calendar;
  }

  const pidMatch = isMp ? note.match(/#(\d{4,30})/) : null;
  const paymentId = pidMatch ? pidMatch[1] : null;
  const dt = new Date(c.investedDateMillis);
  const monthKey = c.monthKey || `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, "0")}`;

  return {
    c,
    originKey,
    originLabel,
    originBadge,
    originColor,
    originIcon,
    isMp,
    paymentId,
    monthKey,
    dateTimeText: formatDateTimePt(c.investedDateMillis)
  };
}

function filterAndSortTransactions(allTx) {
  const q = txSearch.trim().toLowerCase();
  const matched = allTx.filter((tx) => {
    const c = tx.c;
    const okOrigin = txOriginFilter === "ALL"
      ? true
      : txOriginFilter === "MP"
        ? tx.isMp
        : tx.originKey === txOriginFilter;
    if (!okOrigin) return false;
    if (txCatFilter !== "ALL" && c.category !== txCatFilter) return false;
    if (!q) return true;
    const catName = getCategory(c.category).name.toLowerCase();
    const brl = formatBrl(c.amountCents).toLowerCase();
    const plain = String(Math.round(c.amountCents / 100));
    return (
      String(c.note || "").toLowerCase().includes(q) ||
      catName.includes(q) ||
      brl.includes(q) ||
      plain.includes(q) ||
      tx.originLabel.toLowerCase().includes(q) ||
      tx.dateTimeText.toLowerCase().includes(q) ||
      (tx.paymentId && tx.paymentId.includes(q))
    );
  });

  if (txSortMode === "OLDEST") return matched.sort((a, b) => a.c.investedDateMillis - b.c.investedDateMillis);
  if (txSortMode === "HIGHEST") return matched.sort((a, b) => b.c.amountCents - a.c.amountCents);
  if (txSortMode === "LOWEST") return matched.sort((a, b) => a.c.amountCents - b.c.amountCents);
  return matched.sort((a, b) => b.c.investedDateMillis - a.c.investedDateMillis);
}

function renderTxRowHtml(tx) {
  const c = tx.c;
  const cat = getCategory(c.category);
  const phaseBadge = c.phase === "META_2027"
    ? `<span class="badge badge-gold" style="padding:2px 6px;font-size:0.65rem">E2+</span>`
    : `<span class="badge badge-emerald" style="padding:2px 6px;font-size:0.65rem">E1</span>`;
  const originText = tx.isMp ? `Liquidado · ${tx.originBadge}` : tx.originBadge;
  return `
    <div class="tx-row-card" data-open-tx="${escapeHtml(c.id)}">
      <div class="tx-origin-circle" style="background:color-mix(in srgb, ${tx.originColor} 14%, transparent);color:${tx.originColor}">
        ${tx.originIcon}
      </div>
      <div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:3px">
        <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap">
          <strong class="mono" style="color:var(--emerald-bright);font-size:0.95rem">${state.profile.hideBalances ? "R$ •••••" : `+ ${formatBrl(c.amountCents)}`}</strong>
          <span class="badge" style="background:color-mix(in srgb, ${tx.originColor} 14%, transparent);color:${tx.originColor};border:1px solid color-mix(in srgb, ${tx.originColor} 35%, transparent);padding:2px 6px;font-size:0.65rem">${escapeHtml(originText)}</span>
          ${phaseBadge}
        </div>
        <div style="font-size:0.78rem;color:var(--text-secondary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${escapeHtml(cat.name)} • ${escapeHtml(tx.dateTimeText)}</div>
        ${(c.note || tx.paymentId) ? `<div style="font-size:0.75rem;color:var(--text-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escapeHtml(c.note || `ID #${tx.paymentId}`)}</div>` : ""}
      </div>
      <button type="button" class="icon-btn" data-tx-edit="${escapeHtml(c.id)}" aria-label="Editar transação">${ICONS.edit}</button>
      <button type="button" class="icon-btn danger" data-tx-del="${escapeHtml(c.id)}" aria-label="Excluir transação">${ICONS.trash}</button>
    </div>
  `;
}

function renderTxListSection(allTx) {
  const filtered = filterAndSortTransactions(allTx);
  const filteredTotal = filtered.reduce((s, tx) => s + tx.c.amountCents, 0);
  const hasFilters = txSearch.trim().length > 0 || txOriginFilter !== "ALL" || txCatFilter !== "ALL";
  const sortLabel = (TX_SORT_MODES.find((m) => m.id === txSortMode) || TX_SORT_MODES[0]).label;

  const summaryBar = `
    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
      <span class="mono" style="font-size:0.74rem;color:${hasFilters ? "var(--emerald-bright)" : "var(--text-secondary)"}">${filtered.length} ${filtered.length === 1 ? "transação" : "transações"} • ${money(filteredTotal)}</span>
      <div style="display:flex;align-items:center;gap:6px">
        ${hasFilters ? `<button type="button" class="btn btn-sm btn-outline" id="txResetFiltersBtn">Limpar</button>` : ""}
        <button type="button" class="btn btn-sm btn-outline" id="txSortBtn">${ICONS.sort}<span>${escapeHtml(sortLabel)}</span></button>
      </div>
    </div>
  `;

  if (filtered.length === 0) {
    return `${summaryBar}<div class="deposit-empty">Nenhum resultado para esse filtro. Tente outro termo de busca ou limpe os filtros ativos.</div>`;
  }

  if (txSortMode === "NEWEST" || txSortMode === "OLDEST") {
    const groups = new Map();
    filtered.forEach((tx) => {
      if (!groups.has(tx.monthKey)) groups.set(tx.monthKey, []);
      groups.get(tx.monthKey).push(tx);
    });
    const sections = [];
    groups.forEach((list, mk) => {
      const mSum = list.reduce((s, tx) => s + tx.c.amountCents, 0);
      sections.push(`
        <div class="tx-month-header">
          <span class="tx-month-title">${escapeHtml(formatMonthLabel(mk))}</span>
          <span class="mono" style="font-size:0.78rem;font-weight:700;color:var(--emerald-bright)">${money(mSum)}</span>
        </div>
        ${list.map(renderTxRowHtml).join("")}
      `);
    });
    return `${summaryBar}${sections.join("")}`;
  }

  return `${summaryBar}${filtered.map(renderTxRowHtml).join("")}`;
}

function renderTransactions(metrics) {
  const allTx = metrics.contributions.map(parseWebTransaction);
  const mpCount = allTx.filter((t) => t.isMp).length;
  const avgTicket = allTx.length ? Math.round(allTx.reduce((s, t) => s + t.c.amountCents, 0) / allTx.length) : 0;
  const catIds = [...new Set(metrics.contributions.map((c) => c.category))];

  return `
    <section class="sim-hero-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px">
        <span class="card-title-row" style="color:var(--emerald-bright);font-size:0.72rem;font-weight:700;letter-spacing:0.08em">
          ${ICONS.receipt}<span>RESUMO DO EXTRATO</span>
        </span>
        ${allTx.length > 0 ? `<button type="button" class="btn btn-sm btn-outline-emerald" id="exportTxCsvBtn">${ICONS.download}<span>CSV</span></button>` : ""}
      </div>
      <div>
        <div class="mono" style="font-size:1.65rem;font-weight:700;color:var(--text)">${money(metrics.totalInvestedCents)}</div>
        <div style="font-size:0.8rem;color:var(--text-secondary)">Total acumulado em depósitos registrados</div>
      </div>
      <div class="sim-pill-row">
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">Transações</span>
          <span class="sim-mini-pill-val" style="color:var(--cyan)">${allTx.length}</span>
        </div>
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">Via MP</span>
          <span class="sim-mini-pill-val" style="color:var(--emerald-bright)">${mpCount}</span>
        </div>
        <div class="sim-mini-pill">
          <span class="sim-mini-pill-label">Ticket médio</span>
          <span class="sim-mini-pill-val" style="color:var(--gold-bright)">${state.profile.hideBalances ? "••••" : formatBrlCompact(avgTicket)}</span>
        </div>
      </div>
    </section>

    ${allTx.length === 0
      ? `
        <section class="card" style="align-items:center;text-align:center;padding:28px 18px">
          <span style="color:var(--text-muted);display:inline-flex">${ICONS.receipt}</span>
          <h2 class="card-title">Nenhuma transação registrada</h2>
          <p class="card-sub">Todos os depósitos feitos via Mercado Pago, calendário ou investimento manual aparecerão aqui com histórico completo.</p>
        </section>
      `
      : `
        <div class="deposit-search-wrap">
          <span class="deposit-search-icon">${ICONS.search}</span>
          <input class="input deposit-search-input" id="txSearchInput" type="text" maxlength="50" placeholder="Buscar por valor, #ID, nota ou data..." value="${escapeHtml(txSearch)}" aria-label="Buscar transação" />
          <button type="button" class="deposit-search-clear ${txSearch ? "" : "hidden"}" id="txSearchClear" aria-label="Limpar busca">×</button>
        </div>
        <div class="chip-row" aria-label="Filtrar por origem">
          ${[
            ["ALL", `Todas (${allTx.length})`],
            ["MP", `Pago via MP (${mpCount})`],
            ["PIX", "Pix"],
            ["141", "1–141"],
            ["MONTHLY", "Mensal"],
            ["MANUAL", "Manual"]
          ].map(([k, lbl]) => `<button type="button" class="chip ${txOriginFilter === k ? "selected" : ""}" data-tx-origin="${k}">${escapeHtml(lbl)}</button>`).join("")}
        </div>
        ${catIds.length > 1 ? `
          <div class="chip-row" aria-label="Filtrar por categoria">
            ${catIds.map((id) => {
              const cat = getCategory(id);
              return `<button type="button" class="chip ${txCatFilter === id ? "selected" : ""}" data-tx-cat="${escapeHtml(id)}"><span class="cat-dot" style="background:${cat.color};width:8px;height:8px"></span>${escapeHtml(cat.short)}</button>`;
            }).join("")}
          </div>
        ` : ""}
        <div id="txListContainer" style="display:flex;flex-direction:column;gap:8px">
          ${renderTxListSection(allTx)}
        </div>
      `}
  `;
}

function closeTxDetailModal() {
  if (txDetailModal) txDetailModal.classList.add("hidden");
}

function openTxDetailModal(tx) {
  if (!txDetailModal || !txDetailModalBody) return;
  const titleEl = document.getElementById("txDetailModalTitle");
  if (titleEl) titleEl.textContent = "Comprovante da Operação";
  const c = tx.c;
  const cat = getCategory(c.category);
  const seed = String(c.id || `${c.investedDateMillis}_${c.amountCents}`).replace(/[^A-Za-z0-9]/g, "").toUpperCase().slice(0, 8).padEnd(8, "0");
  const protocolCode = `M10K-${seed}`;
  const statusLabel = tx.isMp ? "LIQUIDADO · MERCADO PAGO" : "REGISTRADO MANUALMENTE";
  txDetailModalBody.innerHTML = `
    <div class="receipt-accent-bar"></div>
    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
      <span class="mono" style="font-size:0.68rem;font-weight:700;color:${tx.isMp ? "var(--emerald-bright)" : "var(--gold-bright)"}">${statusLabel}</span>
      <span class="badge ${tx.isMp ? "badge-emerald" : ""}" style="${tx.isMp ? "" : "background:var(--surface-variant);color:var(--text-secondary);border:1px solid var(--outline)"}">${tx.isMp ? "LIQUIDADO" : "REGISTRADO"}</span>
    </div>
    <div class="mono" style="font-size:1.65rem;font-weight:700;color:var(--text)">${money(c.amountCents)}</div>
    <div style="border-top:1px solid var(--outline);padding-top:12px;display:flex;flex-direction:column;gap:10px">
      <div class="tx-detail-row"><span class="tx-detail-label">Protocolo</span><span class="tx-detail-val mono">${escapeHtml(protocolCode)}</span></div>
      <div class="tx-detail-row"><span class="tx-detail-label">Data e hora</span><span class="tx-detail-val">${escapeHtml(tx.dateTimeText)}</span></div>
      <div class="tx-detail-row"><span class="tx-detail-label">Origem / Liquidação</span><span class="tx-detail-val">${escapeHtml(tx.originLabel)}</span></div>
      <div class="tx-detail-row"><span class="tx-detail-label">Classe do ativo</span><span class="tx-detail-val">${escapeHtml(cat.name)}</span></div>
      <div class="tx-detail-row"><span class="tx-detail-label">Etapa patrimonial</span><span class="tx-detail-val">${c.phase === "META_2027" ? "Etapa 2+ (E2+)" : "Etapa 1 (E1)"}</span></div>
      ${tx.paymentId ? `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
          <div style="display:flex;flex-direction:column;gap:2px"><span class="tx-detail-label">ID Mercado Pago</span><span class="mono" style="font-size:0.86rem;color:var(--text)">#${escapeHtml(tx.paymentId)}</span></div>
          <button type="button" class="btn btn-sm btn-outline-emerald" id="txCopyPidBtn">${ICONS.copy}<span>Copiar</span></button>
        </div>
      ` : ""}
      ${c.note ? `<div class="tx-detail-row"><span class="tx-detail-label">Descrição</span><span class="tx-detail-val">${escapeHtml(c.note)}</span></div>` : ""}
    </div>
    <div style="border-top:1px solid var(--outline-subtle);padding-top:8px;font-size:0.72rem;color:var(--text-muted);line-height:1.4">
      Registro informativo para controle patrimonial pessoal. Não substitui extrato oficial de instituição financeira.
    </div>
    <div style="display:flex;gap:8px;justify-content:flex-end;margin-top:4px;flex-wrap:wrap">
      <button type="button" class="btn btn-danger" id="txDetailDeleteBtn">Excluir</button>
      <button type="button" class="btn btn-outline" id="txDetailCloseBtn">Fechar</button>
      <button type="button" class="btn btn-primary" id="txDetailEditBtn">Editar</button>
    </div>
  `;
  txDetailModal.classList.remove("hidden");

  const copyBtn = document.getElementById("txCopyPidBtn");
  if (copyBtn && tx.paymentId) {
    copyBtn.onclick = async () => {
      try {
        await navigator.clipboard.writeText(tx.paymentId);
        showToast(`ID #${tx.paymentId} copiado!`);
      } catch {
        showToast(`ID: #${tx.paymentId}`);
      }
    };
  }
  const closeBtn = document.getElementById("txDetailCloseBtn");
  if (closeBtn) closeBtn.onclick = closeTxDetailModal;
  const editBtn = document.getElementById("txDetailEditBtn");
  if (editBtn) {
    editBtn.onclick = () => {
      closeTxDetailModal();
      openContribModal(c);
    };
  }
  const delBtn = document.getElementById("txDetailDeleteBtn");
  if (delBtn) {
    delBtn.onclick = () => {
      closeTxDetailModal();
      deleteContribWithUndo(c.id);
    };
  }
}

function deleteContribWithUndo(delId) {
  const idx = state.contributions.findIndex((c) => c.id === delId);
  if (idx < 0) return;
  const [removed] = state.contributions.splice(idx, 1);
  syncDeleteContribution(delId);
  showToast(
    "Investimento removido.",
    "Desfazer",
    () => {
      state.contributions.splice(Math.min(idx, state.contributions.length), 0, removed);
      syncCreateContribution(removed);
      showToast("Investimento restaurado!");
      render();
    },
    6000
  );
  render();
}

function bindTxListEvents(allTx) {
  const resetBtn = document.getElementById("txResetFiltersBtn");
  if (resetBtn) {
    resetBtn.onclick = () => {
      txSearch = "";
      txOriginFilter = "ALL";
      txCatFilter = "ALL";
      render();
    };
  }

  const sortBtn = document.getElementById("txSortBtn");
  if (sortBtn) {
    sortBtn.onclick = () => {
      const idx = TX_SORT_MODES.findIndex((m) => m.id === txSortMode);
      txSortMode = TX_SORT_MODES[(idx + 1) % TX_SORT_MODES.length].id;
      const container = document.getElementById("txListContainer");
      if (container) {
        container.innerHTML = renderTxListSection(allTx);
        bindTxListEvents(allTx);
      }
    };
  }

  document.querySelectorAll("[data-tx-edit]").forEach((btn) => {
    btn.onclick = (e) => {
      e.stopPropagation();
      const item = state.contributions.find((c) => c.id === btn.dataset.txEdit);
      if (item) openContribModal(item);
    };
  });

  document.querySelectorAll("[data-tx-del]").forEach((btn) => {
    btn.onclick = (e) => {
      e.stopPropagation();
      deleteContribWithUndo(btn.dataset.txDel);
    };
  });

  document.querySelectorAll("[data-open-tx]").forEach((row) => {
    row.onclick = () => {
      const tx = allTx.find((t) => t.c.id === row.dataset.openTx);
      if (tx) openTxDetailModal(tx);
    };
  });
}

function bindTransactionsEvents(metrics) {
  const allTx = metrics.contributions.map(parseWebTransaction);

  const exportBtn = document.getElementById("exportTxCsvBtn");
  if (exportBtn) {
    exportBtn.onclick = () => {
      const items = filterAndSortTransactions(allTx);
      const rows = [["data_hora", "valor_brl", "categoria", "fase", "origem", "id_pagamento", "observacao"]];
      items.forEach((tx) => {
        const c = tx.c;
        const val = (c.amountCents / 100).toFixed(2).replace(".", ",");
        const cat = getCategory(c.category).name.replace(/"/g, '""');
        const phase = c.phase === "META_2027" ? "F2+" : "F1";
        const note = String(c.note || "").replace(/"/g, '""');
        rows.push([tx.dateTimeText, val, `"${cat}"`, phase, tx.originLabel, tx.paymentId || "", `"${note}"`]);
      });
      const csv = "\uFEFF" + rows.map((r) => r.join(";")).join("\r\n");
      const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `meta10k-transacoes-${currentMonthKey()}.csv`;
      a.click();
      URL.revokeObjectURL(url);
      showToast("Extrato CSV exportado!");
    };
  }

  const searchInput = document.getElementById("txSearchInput");
  const searchClear = document.getElementById("txSearchClear");
  const refreshListOnly = () => {
    const container = document.getElementById("txListContainer");
    if (container) {
      container.innerHTML = renderTxListSection(allTx);
      bindTxListEvents(allTx);
    }
  };
  if (searchInput) {
    searchInput.oninput = () => {
      txSearch = searchInput.value.slice(0, 50);
      if (searchClear) searchClear.classList.toggle("hidden", !txSearch);
      refreshListOnly();
    };
  }
  if (searchClear) {
    searchClear.onclick = () => {
      txSearch = "";
      if (searchInput) {
        searchInput.value = "";
        searchInput.focus();
      }
      searchClear.classList.add("hidden");
      refreshListOnly();
    };
  }

  document.querySelectorAll("[data-tx-origin]").forEach((btn) => {
    btn.onclick = () => {
      txOriginFilter = btn.dataset.txOrigin || "ALL";
      render();
    };
  });

  document.querySelectorAll("[data-tx-cat]").forEach((btn) => {
    btn.onclick = () => {
      const cid = btn.dataset.txCat || "ALL";
      txCatFilter = txCatFilter === cid ? "ALL" : cid;
      render();
    };
  });

  bindTxListEvents(allTx);
}

function render() {
  renderChrome();
  const metrics = computeMetrics(state);
  if (currentTab === "overview") {
    appContent.innerHTML = renderOverview(metrics);
    bindOverviewEvents();
  } else if (currentTab === "charts") {
    appContent.innerHTML = renderCharts(metrics);
  } else if (currentTab === "mentor") {
    appContent.innerHTML = renderMentor(metrics);
    bindMentorEvents(metrics);
  } else if (currentTab === "goals") {
    appContent.innerHTML = renderGoals();
    bindGoalsEvents();
  } else if (currentTab === "transactions") {
    appContent.innerHTML = renderTransactions(metrics);
    bindTransactionsEvents(metrics);
  } else {
    appContent.innerHTML = renderSettings();
    bindSettingsEvents();
  }
}

// Global shell listeners
togglePrivacyBtn.onclick = () => {
  state.profile.hideBalances = !state.profile.hideBalances;
  persist();
  render();
};
if (openTransactionsTopBtn) openTransactionsTopBtn.onclick = () => setTab("transactions");
if (closeTxDetailModalBtn) closeTxDetailModalBtn.onclick = closeTxDetailModal;
if (txDetailModal) {
  txDetailModal.addEventListener("click", (e) => {
    if (e.target === txDetailModal) closeTxDetailModal();
  });
}
openSettingsTopBtn.onclick = () => setTab("settings");
fabAddBtn.onclick = () => openContribModal(null);

document.getElementById("closeContribModal").onclick = closeContribModal;
document.getElementById("cancelContribBtn").onclick = closeContribModal;
contribModal.addEventListener("click", (e) => {
  if (e.target === contribModal) closeContribModal();
});
document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && !contribModal.classList.contains("hidden")) {
    closeContribModal();
  }
});

contribForm.onsubmit = (e) => {
  e.preventDefault();
  const cents = parseBrlInputToCents(contribAmount.value);
  if (cents < 100) {
    contribError.textContent = "Informe um valor de pelo menos R$ 1,00.";
    contribError.style.display = "block";
    return;
  }
  const ms = dateInputToMillis(contribDate.value);
  const payload = {
    amountCents: cents,
    category: contribCategory.value,
    phase: contribPhase.value,
    note: contribNote.value.trim().slice(0, 120),
    investedDateMillis: ms,
    monthKey: currentMonthKey(new Date(ms))
  };

  if (editingContribId) {
    const updated = { id: editingContribId, ...payload };
    state.contributions = state.contributions
      .map((c) => (c.id === editingContribId ? { ...c, ...payload } : c))
      .sort((a, b) => b.investedDateMillis - a.investedDateMillis);
    syncUpdateContribution(updated);
    showToast("Investimento atualizado!");
    closeContribModal();
    render();
  } else {
    closeContribModal();
    openCheckoutModal(payload);
  }
};

// ===== Mercado Pago Web Checkout Helpers =====
function isSafeMpUrl(raw) {
  try {
    const u = new URL(raw);
    const h = u.hostname.toLowerCase();
    return u.protocol === "https:" && (
      h === "mercadopago.com" ||
      h === "mercadopago.com.br" ||
      h.endsWith(".mercadopago.com") ||
      h.endsWith(".mercadopago.com.br")
    );
  } catch {
    return false;
  }
}

function stopCheckoutTimers() {
  if (checkoutPollTimer) {
    clearInterval(checkoutPollTimer);
    checkoutPollTimer = null;
  }
  if (checkoutCountdownTimer) {
    clearInterval(checkoutCountdownTimer);
    checkoutCountdownTimer = null;
  }
}

function savePendingWebDraft(draft) {
  try {
    sessionStorage.setItem(CHECKOUT_DRAFT_KEY, JSON.stringify({ ...draft, savedAt: Date.now() }));
  } catch {
    // ignore storage errors
  }
}

function loadPendingWebDraft() {
  try {
    const raw = sessionStorage.getItem(CHECKOUT_DRAFT_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed || !parsed.amountCents || Date.now() - (parsed.savedAt || 0) > 2 * 60 * 60 * 1000) {
      sessionStorage.removeItem(CHECKOUT_DRAFT_KEY);
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

function clearPendingWebDraft() {
  try {
    sessionStorage.removeItem(CHECKOUT_DRAFT_KEY);
  } catch {
    // ignore
  }
}

function formatSecs(total) {
  const s = Math.max(0, Math.floor(total));
  return `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
}

function openCheckoutModal(draft) {
  stopCheckoutTimers();
  checkoutDraft = draft;
  checkoutMethod = "CARD";
  checkoutMode = "idle";
  checkoutError = "";
  checkoutPix = null;
  checkoutPro = null;
  checkoutApprovedInfo = null;
  checkoutRemainingSecs = -1;
  savePendingWebDraft(draft);
  checkoutModal.classList.remove("hidden");
  renderCheckoutModal();
}

function applyWebDraftCalendarMetadata(draft) {
  let profileChanged = false;
  const depNum = Number(draft?.progressiveDepositNumber);
  if (Number.isInteger(depNum) && depNum >= 1 && depNum <= TARGET_DEPOSIT_MAX) {
    if (!state.profile.completedDeposits.includes(depNum)) {
      state.profile.completedDeposits = [...state.profile.completedDeposits, depNum].sort((a, b) => a - b);
      profileChanged = true;
    }
  }
  const mk = draft?.monthlyPlanKey;
  if (mk && state.profile.skippedMonths.includes(mk)) {
    state.profile.skippedMonths = state.profile.skippedMonths.filter((m) => m !== mk);
    profileChanged = true;
  }
  if (profileChanged) {
    syncProfileNow();
  }
}

function closeCheckoutModal() {
  stopCheckoutTimers();
  checkoutModal.classList.add("hidden");
  checkoutDraft = null;
  clearPendingWebDraft();
}

function finalizeWebApprovedCheckout(paymentId, methodLabel) {
  stopCheckoutTimers();
  if (checkoutDraft && !mpFinalizedIds.has(paymentId)) {
    mpFinalizedIds.add(paymentId);
    const suffix = `Pago via MP ${methodLabel} (#${paymentId})`;
    const mergedNote = checkoutDraft.note ? `${checkoutDraft.note} • ${suffix}` : suffix;
    const item = {
      id: uid("c"),
      amountCents: checkoutDraft.amountCents,
      category: checkoutDraft.category,
      phase: checkoutDraft.phase,
      note: mergedNote.slice(0, 120),
      investedDateMillis: checkoutDraft.investedDateMillis || Date.now(),
      monthKey: checkoutDraft.monthKey || currentMonthKey()
    };
    state.contributions.unshift(item);
    state.contributions.sort((a, b) => b.investedDateMillis - a.investedDateMillis);
    applyWebDraftCalendarMetadata(checkoutDraft);
    syncCreateContribution(item);
    render();
    showToast(`Pagamento aprovado! Investimento de ${formatBrl(item.amountCents)} salvo.`);
  }
  clearPendingWebDraft();
  checkoutApprovedInfo = { paymentId, methodLabel };
  checkoutMode = "approved";
  renderCheckoutModal();
}

async function pollPaymentStatusWeb(paymentId, methodLabel, silent = false) {
  const safeId = String(paymentId || "").replace(/\D/g, "").slice(0, 30);
  if (!safeId) {
    if (!silent) showToast("Informe o ID numérico do pagamento.");
    return;
  }
  try {
    const res = await fetch(`/api/mercadopago/status?paymentId=${encodeURIComponent(safeId)}`);
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      if (!silent) showToast(data.error || "Não foi possível verificar o status.");
      return;
    }
    if (data.status === "approved") {
      finalizeWebApprovedCheckout(String(data.paymentId || safeId), methodLabel);
    } else if (data.status === "rejected" || data.status === "cancelled") {
      stopCheckoutTimers();
      checkoutMode = "error";
      checkoutError = `Pagamento #${safeId} recusado ou cancelado (${data.statusDetail || data.status}).`;
      renderCheckoutModal();
    } else if (!silent) {
      showToast(`Status atual: ${data.status || "pending"}.`);
    }
  } catch {
    if (!silent) showToast("Erro de rede ao consultar o Mercado Pago.");
  }
}

function startPixTimers(payment) {
  stopCheckoutTimers();
  const expiryMs = payment.expiresAt ? Date.parse(payment.expiresAt) : NaN;
  if (Number.isFinite(expiryMs)) {
    checkoutRemainingSecs = Math.max(0, Math.floor((expiryMs - Date.now()) / 1000));
    checkoutCountdownTimer = setInterval(() => {
      checkoutRemainingSecs = Math.max(0, Math.floor((expiryMs - Date.now()) / 1000));
      const badge = document.getElementById("webPixCountdown");
      if (badge) {
        badge.textContent = checkoutRemainingSecs <= 0 ? "00:00" : `Expira em ${formatSecs(checkoutRemainingSecs)}`;
        badge.className = `badge ${checkoutRemainingSecs <= 60 ? "badge-coral" : "badge-gold"}`;
      }
      if (checkoutRemainingSecs <= 0) {
        stopCheckoutTimers();
        renderCheckoutModal();
      }
    }, 1000);
  }
  checkoutPollTimer = setInterval(() => {
    if (checkoutPix && checkoutRemainingSecs !== 0) {
      pollPaymentStatusWeb(checkoutPix.paymentId, "Pix", true);
    }
  }, 8000);
}

async function requestWebPix(email) {
  const cleanEmail = String(email || "").trim();
  if (!MP_EMAIL_RE.test(cleanEmail)) {
    checkoutError = "Informe um e-mail válido para gerar o Pix.";
    checkoutMode = "error";
    renderCheckoutModal();
    return;
  }
  if (cleanEmail !== state.profile.payerEmail) {
    state.profile.payerEmail = cleanEmail;
    syncProfileNow();
  }
  checkoutMode = "loading";
  checkoutError = "";
  renderCheckoutModal();
  try {
    const cat = getCategory(checkoutDraft.category);
    const res = await fetch("/api/mercadopago/pix", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        amountCents: checkoutDraft.amountCents,
        description: `Investimento Meta 10K - ${cat.short}`,
        payerEmail: cleanEmail,
        payerName: state.profile.investorName || "",
        externalReference: `meta10k_web_${Date.now()}`
      })
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || "Não foi possível gerar o Pix.");
    checkoutPix = data;
    if (data.status === "approved") {
      finalizeWebApprovedCheckout(String(data.paymentId), "Pix");
    } else {
      checkoutMode = "pix";
      startPixTimers(data);
      renderCheckoutModal();
    }
  } catch (err) {
    checkoutMode = "error";
    checkoutError = err?.message || "Erro ao conectar com o servidor Mercado Pago.";
    renderCheckoutModal();
  }
}

async function requestWebCheckoutPro(email) {
  const cleanEmail = String(email || "").trim();
  if (MP_EMAIL_RE.test(cleanEmail) && cleanEmail !== state.profile.payerEmail) {
    state.profile.payerEmail = cleanEmail;
    syncProfileNow();
  }
  checkoutMode = "loading";
  checkoutError = "";
  renderCheckoutModal();
  try {
    const cat = getCategory(checkoutDraft.category);
    const backUrl = window.location.protocol === "https:"
      ? `${window.location.origin}${window.location.pathname}`
      : "";
    const res = await fetch("/api/mercadopago/preference", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        amountCents: checkoutDraft.amountCents,
        description: `Investimento Meta 10K - ${cat.short}`,
        payerEmail: cleanEmail,
        externalReference: `meta10k_web_${Date.now()}`,
        backUrl
      })
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || "Não foi possível criar o Checkout Online.");
    checkoutPro = data;
    checkoutMode = "pro";
    renderCheckoutModal();
  } catch (err) {
    checkoutMode = "error";
    checkoutError = err?.message || "Erro ao criar Checkout Pro.";
    renderCheckoutModal();
  }
}

function renderCheckoutModal() {
  if (!checkoutDraft || !checkoutModalBody) return;
  const cat = getCategory(checkoutDraft.category);
  const savedEmail = state.profile.payerEmail || currentUser?.email || "";

  if (checkoutMode === "approved" && checkoutApprovedInfo) {
    checkoutModalBody.innerHTML = `
      <div class="checkout-summary" style="text-align:center;align-items:center;padding:24px 16px">
        <span class="badge badge-mp">✓ Pagamento Aprovado</span>
        <div class="mono" style="font-size:1.7rem;font-weight:800;color:var(--emerald-bright)">${formatBrl(checkoutDraft.amountCents)}</div>
        <p class="card-sub">Confirmado via Mercado Pago (${escapeHtml(checkoutApprovedInfo.methodLabel)}) • #${escapeHtml(checkoutApprovedInfo.paymentId)}. Já somado às suas metas!</p>
        <button class="btn btn-primary btn-block" id="checkoutDoneBtn">Voltar ao Painel</button>
      </div>
    `;
    document.getElementById("checkoutDoneBtn").onclick = closeCheckoutModal;
    return;
  }

  let dynamicSection = "";
  if (checkoutMode === "loading") {
    dynamicSection = `<div class="empty-state">Conectando ao Mercado Pago…</div>`;
  } else if (checkoutMode === "error") {
    dynamicSection = `<div class="error-box">${escapeHtml(checkoutError)}</div>`;
  } else if (checkoutMode === "pix" && checkoutPix) {
    const expired = checkoutRemainingSecs === 0;
    const qrSrc = checkoutPix.qrCodeBase64
      ? `data:image/png;base64,${String(checkoutPix.qrCodeBase64).replace(/^data:image\/\w+;base64,/, "")}`
      : "";
    dynamicSection = `
      <div class="mini-phase-card" style="border-color:${expired ? "rgba(251,113,133,0.5)" : "rgba(16,185,129,0.45)"}">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <strong style="font-size:0.9rem;color:${expired ? "var(--coral)" : "var(--gold-bright)"}">${expired ? "Pix expirado" : "Aguardando pagamento Pix"}</strong>
          ${checkoutRemainingSecs >= 0
            ? `<span class="badge ${expired || checkoutRemainingSecs <= 60 ? "badge-coral" : "badge-gold"}" id="webPixCountdown">${expired ? "00:00" : `Expira em ${formatSecs(checkoutRemainingSecs)}`}</span>`
            : `<span class="badge badge-muted">#${escapeHtml(String(checkoutPix.paymentId).slice(-8))}</span>`}
        </div>
        ${expired
          ? `<div class="error-box">O tempo limite do QR Code acabou. Gere um novo código Pix para continuar.</div>
             <button class="btn btn-primary btn-block" id="webRegenPixBtn">Gerar novo Pix</button>`
          : `${qrSrc ? `<div class="qr-frame"><img src="${escapeHtml(qrSrc)}" alt="QR Code Pix" /></div>` : ""}
             ${checkoutPix.qrCode ? `<div class="pix-code-box">${escapeHtml(checkoutPix.qrCode)}</div>
             <button class="btn btn-primary btn-block" id="webCopyPixBtn">Copiar código Pix</button>` : ""}
             <button class="btn btn-outline btn-block" id="webVerifyPixBtn">Verificar pagamento agora</button>`}
      </div>
    `;
  } else if (checkoutMode === "pro" && checkoutPro) {
    const link = isSafeMpUrl(checkoutPro.initPoint || "")
      ? checkoutPro.initPoint
      : isSafeMpUrl(checkoutPro.sandboxInitPoint || "")
        ? checkoutPro.sandboxInitPoint
        : "";
    dynamicSection = `
      <div class="mini-phase-card" style="border-color:rgba(56,189,248,0.45)">
        <strong style="color:var(--cyan)">Checkout Mercado Pago pronto</strong>
        <p class="card-sub">Abra o ambiente oficial do Mercado Pago para pagar com cartão, saldo ou boleto.</p>
        ${link ? `<a class="btn btn-primary btn-block" href="${escapeHtml(link)}" target="_blank" rel="noopener noreferrer">Abrir Checkout Mercado Pago</a>` : ""}
        <div class="field" style="margin-top:4px">
          <label for="webManualPayId">ID do pagamento aprovado (opcional)</label>
          <input class="input mono" id="webManualPayId" type="text" placeholder="Ex: 1234567890" />
        </div>
        <button class="btn btn-outline-emerald btn-block" id="webVerifyProBtn">Confirmar pagamento por ID</button>
      </div>
    `;
  }

  checkoutModalBody.innerHTML = `
    <div class="checkout-summary">
      <span class="kpi-label">Resumo do investimento</span>
      <div class="mono" style="font-size:1.55rem;font-weight:800;color:var(--emerald-bright)">${formatBrl(checkoutDraft.amountCents)}</div>
      <div style="display:flex;gap:6px;flex-wrap:wrap">
        <span class="badge badge-muted">${escapeHtml(cat.name)}</span>
        <span class="badge badge-gold">${checkoutDraft.phase === "META_2027" ? "F2+" : "F1"}</span>
      </div>
    </div>

    <div class="segmented" role="tablist" aria-label="Formas de pagamento">
      <button class="${checkoutMethod === "PIX" ? "active" : ""}" id="webMethodPixBtn">Pix</button>
      <button class="${checkoutMethod === "CARD" ? "active" : ""}" id="webMethodCardBtn">Cartão</button>
      <button class="${checkoutMethod === "BOLETO" ? "active" : ""}" id="webMethodBoletoBtn">Boleto</button>
    </div>

    <p class="card-sub" style="margin-top:-4px">
      ${checkoutMethod === "PIX"
        ? "QR Code e Copia e Cola com aprovação rápida."
        : checkoutMethod === "CARD"
          ? "Crédito ou débito no checkout seguro Mercado Pago."
          : "Boleto bancário gerado no checkout seguro Mercado Pago."}
    </p>

    <div class="field">
      <label for="webPayerEmail">E-mail do pagador ${checkoutMethod === "PIX" ? "(obrigatório para Pix)" : "(opcional)"}</label>
      <input class="input" id="webPayerEmail" type="email" maxlength="120" value="${escapeHtml(savedEmail)}" placeholder="voce@exemplo.com" />
    </div>

    <button class="btn ${checkoutMethod === "BOLETO" ? "btn-gold" : "btn-primary"} btn-block" id="webGenerateCheckoutBtn" ${checkoutMode === "loading" ? "disabled" : ""}>
      ${checkoutMethod === "PIX"
        ? "Gerar QR Code Pix"
        : checkoutMethod === "CARD"
          ? "Pagar com Cartão (Checkout Pro)"
          : "Gerar Boleto (Checkout Pro)"}
    </button>

    ${dynamicSection}

    <div class="mini-phase-card">
      <strong style="font-size:0.86rem">Já investiu direto na sua corretora?</strong>
      <p class="card-sub">Registre este investimento no painel sem gerar cobrança no Mercado Pago.</p>
      <button class="btn btn-outline btn-block" id="webManualSaveBtn">Registrar investimento manualmente</button>
    </div>
  `;

  document.getElementById("webMethodPixBtn").onclick = () => {
    checkoutMethod = "PIX";
    renderCheckoutModal();
  };
  document.getElementById("webMethodCardBtn").onclick = () => {
    checkoutMethod = "CARD";
    renderCheckoutModal();
  };
  document.getElementById("webMethodBoletoBtn").onclick = () => {
    checkoutMethod = "BOLETO";
    renderCheckoutModal();
  };
  document.getElementById("webGenerateCheckoutBtn").onclick = () => {
    const emailVal = document.getElementById("webPayerEmail")?.value || "";
    if (checkoutMethod === "PIX") requestWebPix(emailVal);
    else requestWebCheckoutPro(emailVal);
  };
  document.getElementById("webManualSaveBtn").onclick = () => {
    const item = {
      id: uid("c"),
      amountCents: checkoutDraft.amountCents,
      category: checkoutDraft.category,
      phase: checkoutDraft.phase,
      note: checkoutDraft.note || "",
      investedDateMillis: checkoutDraft.investedDateMillis || Date.now(),
      monthKey: checkoutDraft.monthKey || currentMonthKey()
    };
    state.contributions.unshift(item);
    state.contributions.sort((a, b) => b.investedDateMillis - a.investedDateMillis);
    applyWebDraftCalendarMetadata(checkoutDraft);
    syncCreateContribution(item);
    showToast(`Investimento de ${formatBrl(item.amountCents)} registrado manualmente!`);
    closeCheckoutModal();
    render();
  };

  const copyBtn = document.getElementById("webCopyPixBtn");
  if (copyBtn && checkoutPix?.qrCode) {
    copyBtn.onclick = async () => {
      try {
        await navigator.clipboard.writeText(checkoutPix.qrCode);
        showToast("Código Pix copiado!");
      } catch {
        showToast("Copie manualmente o código acima.");
      }
    };
  }
  const verifyPixBtn = document.getElementById("webVerifyPixBtn");
  if (verifyPixBtn && checkoutPix) {
    verifyPixBtn.onclick = () => pollPaymentStatusWeb(checkoutPix.paymentId, "Pix", false);
  }
  const regenPixBtn = document.getElementById("webRegenPixBtn");
  if (regenPixBtn) {
    regenPixBtn.onclick = () => {
      const emailVal = document.getElementById("webPayerEmail")?.value || savedEmail;
      requestWebPix(emailVal);
    };
  }
  const verifyProBtn = document.getElementById("webVerifyProBtn");
  if (verifyProBtn) {
    verifyProBtn.onclick = () => {
      const payId = document.getElementById("webManualPayId")?.value || "";
      pollPaymentStatusWeb(payId, "Pagamento Online", false);
    };
  }
}

document.getElementById("closeCheckoutModal").onclick = closeCheckoutModal;
checkoutModal.addEventListener("click", (e) => {
  if (e.target === checkoutModal) closeCheckoutModal();
});

// Detect Mercado Pago Checkout Pro return query params (?payment_id=...&status=...)
function checkCheckoutReturnQuery() {
  const params = new URLSearchParams(window.location.search);
  const rawPayId = params.get("payment_id") || params.get("collection_id") || "";
  const safePayId = rawPayId.replace(/\D/g, "").slice(0, 30);
  if (!safePayId) return;
  const restored = loadPendingWebDraft();
  window.history.replaceState({}, "", window.location.pathname);
  if (restored) {
    openCheckoutModal(restored);
    pollPaymentStatusWeb(safePayId, "Pagamento Online", false);
  } else {
    showToast(`Retorno recebido (#${safePayId}), mas sem rascunho pendente.`);
  }
}

// Observe Firebase Auth state for real-time Android <-> Web sync
observeAuth(async (user) => {
  if (unsubscribeFirestore) {
    unsubscribeFirestore();
    unsubscribeFirestore = null;
  }
  currentUser = user;
  cloudSyncReady = false;
  if (user) {
    try {
      await ensureUserProfileDoc(user, state.profile);
      cloudSyncReady = true;
      unsubscribeFirestore = subscribeUserData(user.uid, {
        onProfile: (remote) => {
          state.profile = {
            ...state.profile,
            investorName: remote.investorName ?? state.profile.investorName,
            payerEmail: remote.payerEmail ?? state.profile.payerEmail,
            goalPhases: Array.isArray(remote.goalPhases) && remote.goalPhases.length
              ? remote.goalPhases
              : state.profile.goalPhases,
            targetYear: remote.targetYear ?? state.profile.targetYear,
            monthlyGoalCents: remote.monthlyGoalCents ?? state.profile.monthlyGoalCents,
            investorProfile: remote.investorProfile ?? state.profile.investorProfile,
            defaultCategory: remote.defaultCategory ?? state.profile.defaultCategory,
            enabledCategories: Array.isArray(remote.enabledCategories) && remote.enabledCategories.length
              ? remote.enabledCategories
              : state.profile.enabledCategories,
            customAssetTypes: Array.isArray(remote.customAssetTypes) ? remote.customAssetTypes : state.profile.customAssetTypes,
            hideBalances: typeof remote.hideBalances === "boolean" ? remote.hideBalances : state.profile.hideBalances,
            completedDeposits: Array.isArray(remote.completedDeposits) ? remote.completedDeposits : state.profile.completedDeposits,
            monthlyPlanStartKey: remote.monthlyPlanStartKey ?? state.profile.monthlyPlanStartKey,
            skippedMonths: Array.isArray(remote.skippedMonths) ? remote.skippedMonths : state.profile.skippedMonths
          };
          persist();
          render();
        },
        onContributions: (list) => {
          state.contributions = list;
          persist();
          render();
        },
        onTips: (list) => {
          state.tips = list;
          persist();
          render();
        },
        onError: () => {
          showToast("Aviso: erro de sincronização com o Firestore.");
        }
      });
      showToast("Conectado à nuvem Meta 10K!");
    } catch {
      showToast("Falha ao sincronizar perfil na nuvem.");
    }
  }
  render();
});

// Initial render
render();
checkCheckoutReturnQuery();

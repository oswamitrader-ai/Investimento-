// Firebase Auth (Google Sign-In) + Cloud Firestore real-time sync for Meta 10K Web
// Connects to the exact same Firebase project and named Firestore database as the Android app.
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
import {
  GoogleAuthProvider,
  getAuth,
  onAuthStateChanged,
  signInWithPopup,
  signOut
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getFirestore,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";

const FIREBASE_CONFIG = {
  apiKey: "AIzaSyDllPupj_ix6705j24bEz2N-RTn-tJG_qM",
  authDomain: "gen-lang-client-0058261212.firebaseapp.com",
  projectId: "gen-lang-client-0058261212",
  storageBucket: "gen-lang-client-0058261212.firebasestorage.app",
  messagingSenderId: "805655065526"
};

// Named Firestore database matching android firebase_applet_config.xml
const DATABASE_ID = "ai-studio-android-meta10k-6250ef71-5fde-4d61-9dbe-90092e0b4e3c";

let app = null;
let auth = null;
let db = null;
let initError = null;

function ensureInitialized() {
  if (app && auth && db) return true;
  if (initError) return false;
  try {
    app = initializeApp(FIREBASE_CONFIG);
    auth = getAuth(app);
    db = getFirestore(app, DATABASE_ID);
    return true;
  } catch (err) {
    initError = err;
    return false;
  }
}

export function isFirebaseAvailable() {
  return ensureInitialized();
}

export function observeAuth(callback) {
  if (!ensureInitialized()) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(auth, callback);
}

export async function signInWithGoogleWeb() {
  if (!ensureInitialized()) {
    throw new Error("Não foi possível inicializar o Firebase neste navegador.");
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  const result = await signInWithPopup(auth, provider);
  return result.user;
}

export async function signOutWeb() {
  if (!ensureInitialized()) return;
  await signOut(auth);
}

export async function ensureUserProfileDoc(user, fallbackProfile) {
  if (!ensureInitialized() || !user?.uid) return;
  const userRef = doc(db, "users", user.uid);
  const snap = await getDoc(userRef);
  if (snap.exists()) return;

  const phases = (fallbackProfile.goalPhases || []).slice(0, 10).map((p, idx) => ({
    id: String(p.id || `phase_${idx + 1}`).slice(0, 40),
    title: String(p.title || `Fase ${idx + 1}`).trim().slice(0, 50) || `Fase ${idx + 1}`,
    targetCents: Math.max(10000, Math.round(Number(p.targetCents) || 500000))
  }));
  const safePhases = phases.length
    ? phases
    : [
        { id: "phase_1", title: "Primeiros investimentos", targetCents: 500000 },
        { id: "phase_2", title: "Segunda etapa", targetCents: 500000 }
      ];
  const p1 = safePhases[0].targetCents;
  const p2 = safePhases.slice(1).reduce((s, p) => s + p.targetCents, 0);

  await setDoc(userRef, {
    userId: user.uid,
    investorName: String(fallbackProfile.investorName || user.displayName || "").trim().slice(0, 60),
    payerEmail: String(fallbackProfile.payerEmail || user.email || "").trim().slice(0, 120),
    phaseOneTargetCents: p1,
    phaseTwoTargetCents: p2,
    goalPhases: safePhases,
    targetYear: Math.max(2026, Math.min(2050, Math.round(Number(fallbackProfile.targetYear) || 2027))),
    monthlyGoalCents: Math.max(100, Math.min(100000000, Math.round(Number(fallbackProfile.monthlyGoalCents) || 45000))),
    dailyReminderEnabled: false,
    reminderHour: 20,
    reminderMinute: 0,
    investorProfile: ["CONSERVADOR", "MODERADO", "ARROJADO"].includes(fallbackProfile.investorProfile)
      ? fallbackProfile.investorProfile
      : "MODERADO",
    defaultCategory: fallbackProfile.defaultCategory || "TESOURO_SELIC",
    enabledCategories: fallbackProfile.enabledCategories?.length ? fallbackProfile.enabledCategories : ["TESOURO_SELIC"],
    customAssetTypes: Array.isArray(fallbackProfile.customAssetTypes) ? fallbackProfile.customAssetTypes.slice(0, 20) : [],
    hideBalances: Boolean(fallbackProfile.hideBalances),
    depositChallengeMax: 141,
    completedDeposits: Array.isArray(fallbackProfile.completedDeposits) ? fallbackProfile.completedDeposits : [],
    monthlyPlanStartKey: /^\d{4}-\d{2}$/.test(String(fallbackProfile.monthlyPlanStartKey || ""))
      ? fallbackProfile.monthlyPlanStartKey
      : `${new Date().getFullYear()}-${String(new Date().getMonth() + 1).padStart(2, "0")}`,
    skippedMonths: Array.isArray(fallbackProfile.skippedMonths) ? fallbackProfile.skippedMonths.slice(0, 24) : [],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export function subscribeUserData(userId, { onProfile, onContributions, onTips, onError }) {
  if (!ensureInitialized() || !userId) return () => {};

  const unsubProfile = onSnapshot(
    doc(db, "users", userId),
    (snap) => {
      if (snap.exists()) onProfile(snap.data());
    },
    (err) => onError?.(err)
  );

  const contribQ = query(
    collection(db, "users", userId, "contributions"),
    orderBy("investedDateMillis", "desc")
  );
  const unsubContribs = onSnapshot(
    contribQ,
    (snap) => {
      const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      onContributions(list);
    },
    (err) => onError?.(err)
  );

  const tipsQ = query(
    collection(db, "users", userId, "tips"),
    orderBy("createdAt", "desc")
  );
  const unsubTips = onSnapshot(
    tipsQ,
    (snap) => {
      const list = snap.docs.map((d) => {
        const data = d.data();
        const createdMs = data.createdAt?.toMillis ? data.createdAt.toMillis() : Date.now();
        return { id: d.id, ...data, createdAt: createdMs };
      });
      onTips(list);
    },
    (err) => onError?.(err)
  );

  return () => {
    unsubProfile();
    unsubContribs();
    unsubTips();
  };
}

export async function pushProfileUpdate(userId, profile) {
  if (!ensureInitialized() || !userId) return;
  const phases = (profile.goalPhases || []).slice(0, 10).map((p, idx) => ({
    id: String(p.id || `phase_${idx + 1}`).slice(0, 40),
    title: String(p.title || `Fase ${idx + 1}`).trim().slice(0, 50) || `Fase ${idx + 1}`,
    targetCents: Math.max(10000, Math.round(Number(p.targetCents) || 500000))
  }));
  const safePhases = phases.length
    ? phases
    : [{ id: "phase_1", title: "Primeiros investimentos", targetCents: 500000 }];
  const p1 = safePhases[0].targetCents;
  const p2 = safePhases.slice(1).reduce((s, p) => s + p.targetCents, 0);

  await updateDoc(doc(db, "users", userId), {
    investorName: String(profile.investorName || "").trim().slice(0, 60),
    payerEmail: String(profile.payerEmail || "").trim().slice(0, 120),
    phaseOneTargetCents: p1,
    phaseTwoTargetCents: p2,
    goalPhases: safePhases,
    targetYear: Math.max(2026, Math.min(2050, Math.round(Number(profile.targetYear) || 2027))),
    monthlyGoalCents: Math.max(100, Math.min(100000000, Math.round(Number(profile.monthlyGoalCents) || 45000))),
    investorProfile: ["CONSERVADOR", "MODERADO", "ARROJADO"].includes(profile.investorProfile)
      ? profile.investorProfile
      : "MODERADO",
    defaultCategory: profile.defaultCategory || "TESOURO_SELIC",
    enabledCategories: profile.enabledCategories?.length ? profile.enabledCategories : ["TESOURO_SELIC"],
    customAssetTypes: Array.isArray(profile.customAssetTypes) ? profile.customAssetTypes.slice(0, 20) : [],
    hideBalances: Boolean(profile.hideBalances),
    depositChallengeMax: 141,
    completedDeposits: Array.isArray(profile.completedDeposits) ? profile.completedDeposits : [],
    monthlyPlanStartKey: profile.monthlyPlanStartKey,
    skippedMonths: Array.isArray(profile.skippedMonths) ? profile.skippedMonths.slice(0, 24) : [],
    updatedAt: serverTimestamp()
  });
}

export async function pushCreateContribution(userId, item) {
  if (!ensureInitialized() || !userId || !item?.id) return;
  const docRef = doc(db, "users", userId, "contributions", item.id);
  await setDoc(docRef, {
    userId,
    amountCents: Math.max(1, Math.round(Number(item.amountCents) || 0)),
    category: item.category,
    phase: item.phase === "META_2027" ? "META_2027" : "BASE_5K",
    note: String(item.note || "").trim().slice(0, 120),
    investedDateMillis: Math.round(Number(item.investedDateMillis) || Date.now()),
    monthKey: String(item.monthKey),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function pushUpdateContribution(userId, item) {
  if (!ensureInitialized() || !userId || !item?.id) return;
  await updateDoc(doc(db, "users", userId, "contributions", item.id), {
    amountCents: Math.max(1, Math.round(Number(item.amountCents) || 0)),
    category: item.category,
    phase: item.phase === "META_2027" ? "META_2027" : "BASE_5K",
    note: String(item.note || "").trim().slice(0, 120),
    investedDateMillis: Math.round(Number(item.investedDateMillis) || Date.now()),
    monthKey: String(item.monthKey),
    updatedAt: serverTimestamp()
  });
}

export async function pushDeleteContribution(userId, contributionId) {
  if (!ensureInitialized() || !userId || !contributionId) return;
  await deleteDoc(doc(db, "users", userId, "contributions", contributionId));
}

export async function pushCreateTip(userId, tip) {
  if (!ensureInitialized() || !userId || !tip?.id) return;
  await setDoc(doc(db, "users", userId, "tips", tip.id), {
    userId,
    title: String(tip.title || "Dica financeira").trim().slice(0, 120) || "Dica financeira",
    summary: String(tip.summary || "Resumo").trim().slice(0, 800) || "Resumo",
    actionStep: String(tip.actionStep || "Aplique o próximo investimento com constância.").trim().slice(0, 400) || "Aplique o próximo investimento.",
    focusTopic: String(tip.focusTopic || "Estratégia").trim().slice(0, 80) || "Estratégia",
    estimatedImpact: String(tip.estimatedImpact || "Impacto positivo").trim().slice(0, 120) || "Impacto positivo",
    bookmarked: Boolean(tip.bookmarked),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function pushToggleTipBookmark(userId, tipId, bookmarked) {
  if (!ensureInitialized() || !userId || !tipId) return;
  await updateDoc(doc(db, "users", userId, "tips", tipId), {
    bookmarked: Boolean(bookmarked),
    updatedAt: serverTimestamp()
  });
}

export async function pushDeleteTip(userId, tipId) {
  if (!ensureInitialized() || !userId || !tipId) return;
  await deleteDoc(doc(db, "users", userId, "tips", tipId));
}

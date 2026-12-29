const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write profile, contributions, or tips", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("contributions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tips").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c1").set({
      userId: ALICE_UID,
      amountCents: 25000,
      category: "TESOURO_SELIC",
      phase: "BASE_5K",
      note: "Primeiro aporte",
      investedDateMillis: Date.now(),
      monthKey: "2026-12",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner can create, read, update, and delete UserGoalProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      phaseOneTargetCents: 500000,
      phaseTwoTargetCents: 500000,
      targetYear: 2027,
      monthlyGoalCents: 45000,
      dailyReminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 0,
      investorProfile: "MODERADO",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      investorName: "Carlos Investidor",
      payerEmail: "carlos@exemplo.com",
      monthlyGoalCents: 60000,
      reminderHour: 9,
      defaultCategory: "CRIPTO",
      enabledCategories: ["TESOURO_SELIC", "ACOES", "CRIPTO"],
      customAssetTypes: ["Bitcoin", "Tesouro IPCA+"],
      hideBalances: true,
      goalPhases: [
        { id: "phase_1", title: "Reserva Inicial", targetCents: 500000 },
        { id: "phase_2", title: "Expansão", targetCents: 500000 },
        { id: "phase_3", title: "Liberdade", targetCents: 1000000 },
      ],
      depositChallengeMax: 141,
      completedDeposits: [1, 2, 3, 25],
      monthlyPlanStartKey: "2026-12",
      skippedMonths: ["2027-01"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject empty goalPhases
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      goalPhases: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid defaultCategory
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultCategory: "INVALID_TYPE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject malformed monthlyPlanStartKey
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyPlanStartKey: "invalid-month",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can create, list, update, and delete contributions; extra id or negative amount fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // List empty subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_1").set({
      userId: ALICE_UID,
      amountCents: 50000,
      category: "CRIPTO",
      phase: "BASE_5K",
      note: "Aporte de dezembro",
      investedDateMillis: Date.now(),
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_1").update({
      amountCents: 75000,
      note: "Aporte ajustado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_2").set({
      id: "c_2",
      userId: ALICE_UID,
      amountCents: 10000,
      category: "TESOURO_SELIC",
      phase: "BASE_5K",
      note: "",
      investedDateMillis: Date.now(),
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative amountCents
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_3").set({
      userId: ALICE_UID,
      amountCents: -100,
      category: "TESOURO_SELIC",
      phase: "BASE_5K",
      note: "",
      investedDateMillis: Date.now(),
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_4").set({
      userId: ALICE_UID,
      amountCents: 10000,
      category: "TESOURO_SELIC",
      phase: "BASE_5K",
      note: "",
      investedDateMillis: Date.now(),
      monthKey: "2026-12",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contributions").doc("c_1").delete()
  );
});

test("Authenticated owner can manage financial tips; cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tips").doc("tip_1").set({
      userId: ALICE_UID,
      title: "Automatize seus aportes no dia do pagamento",
      summary: "Separar R$ 450 logo que o salário entra garante consistência rumo aos primeiros R$ 5 mil.",
      actionStep: "Agende um TED ou Pix recorrente para sua reserva.",
      focusTopic: "Constância",
      estimatedImpact: "+R$ 5.400 em 12 meses",
      bookmarked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tips").doc("tip_1").update({
      bookmarked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation checks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contributions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tips").doc("tip_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tips").doc("tip_1").update({
      bookmarked: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

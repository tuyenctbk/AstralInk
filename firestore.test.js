const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      birthYear: 1995,
      birthMonth: 8,
      birthDay: 14,
      birthHour: 9,
      aiConsentAccepted: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("oracleReadings").get()
  );
});

test("UserProfile create, partial update, immutability, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Minh Anh",
      birthYear: 1994,
      birthMonth: 10,
      birthDay: 28,
      birthHour: 14,
      aiConsentAccepted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update preserves createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Minh Anh Nguyen",
      birthHour: 15,
      updatedAt: updated,
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVip: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      birthHour: 10,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: updated,
    })
  );
});

test("SignatureReading create, list, delete, and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validPayload = {
    userId: ALICE_UID,
    fengShuiScore: 84,
    slantLabel: "Ascending (+7.4 deg)",
    leadershipStyle: "Visionary Strategist",
    summary: "Strong upward momentum with clear initial capital.",
    energyLeaks: ["Slight end-stroke dip"],
    makeoverTitles: ["Rising Phoenix Tail", "Grounded Anchor", "Open Horizon"],
    strokeCount: 4,
    avgVelocity: 620.5,
    createdAt: now,
  };

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .doc("sig_001")
      .set(validPayload)
  );

  // Unfiltered subcollection list owned by Alice succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .get()
  );

  // Bob cannot list or read Alice's signature readings
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .get()
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .doc("sig_002")
      .set({ ...validPayload, id: "sig_002" })
  );

  // Reject out-of-bounds score
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .doc("sig_003")
      .set({ ...validPayload, fengShuiScore: 120 })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("signatureReadings")
      .doc("sig_001")
      .delete()
  );
});

test("OracleReading, CompatibilityRecord, and AiContentFlag enforce ownership and enums", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("oracleReadings")
      .doc("oracle_01")
      .set({
        userId: ALICE_UID,
        mode: "ICHING",
        question: "Should I accept the remote leadership offer?",
        drawnSummary: "Hexagram 42 Increase -> 61 Inner Truth",
        interpretation: "Tailwinds support stepping into broader scope.",
        createdAt: now,
      })
  );

  // Invalid mode enum rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("oracleReadings")
      .doc("oracle_bad")
      .set({
        userId: ALICE_UID,
        mode: "INVALID_MODE",
        question: "Test",
        drawnSummary: "Test",
        interpretation: "Test",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("compatibilities")
      .doc("bond_01")
      .set({
        userId: ALICE_UID,
        partnerName: "Linh",
        bondType: "COFOUNDER",
        partnerBirthYear: 1993,
        partnerBirthMonth: 5,
        partnerBirthDay: 11,
        overallScore: 89,
        astrologyScore: 86,
        baziScore: 94,
        numerologyScore: 86,
        resonanceTitle: "Harmonic Counterparts",
        aiInsight: "Strong Earth-Metal productive alignment.",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aiFlags")
      .doc("flag_01")
      .set({
        userId: ALICE_UID,
        featureSource: "TAROT",
        reason: "Unhelpful or inaccurate tone",
        excerpt: "Sample excerpt",
        createdAt: now,
      })
  );

  // Cross-user read denied on all subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("compatibilities").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aiFlags").get()
  );
});

test("UsageQuotaRecord enforces owner-only daily doc, bounds, and blocks cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validQuota = {
    userId: ALICE_UID,
    dateIso: "2026-12-02",
    synthesisUsed: 2,
    visionUsed: 1,
    oracleUsed: 3,
    chatUsed: 4,
    dreamUsed: 1,
    bonusGraceCredits: 0,
    graceClaimed: false,
    ecoLiteMode: false,
    fallbackCascadeCount: 0,
    updatedAt: now,
  };

  // Owner can create and update daily doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageQuota").doc("daily").set(validQuota)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageQuota").doc("daily").set({
      ...validQuota,
      bonusGraceCredits: 3,
      graceClaimed: true,
      ecoLiteMode: true,
    })
  );

  // Reject excessive grace credit tampering (> 10)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageQuota").doc("daily").set({
      ...validQuota,
      bonusGraceCredits: 999,
    })
  );

  // Reject arbitrary doc ID other than 'daily'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageQuota").doc("hacked").set(validQuota)
  );

  // Reject cross-user read or write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("usageQuota").doc("daily").get()
  );
});

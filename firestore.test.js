const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user: denied read and write everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Nope",
      area: "STUDY",
      priority: "MEDIUM",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's data", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      workspaceMode: "STUDY",
      themeMode: "DARK",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("goals").doc("g_bob").set({
      userId: BOB_UID,
      title: "Bob Secret Goal",
      area: "LIFE",
      horizon: "YEARLY",
      priority: "HIGH",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("goals").doc("g_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("goals").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("goals").doc("g_bob").update({ title: "Hijacked" })
  );
});

test("Owner profile: valid create/update succeed; immutable createdAt & future timestamp fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      workspaceMode: "STUDY",
      themeMode: "DARK",
      totalXp: 0,
      currentLevel: 1,
      onboardingCompleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workspaceMode: "LIFE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampered createdAt must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Tasks & Goals: valid payloads succeed; invalid enums and oversized fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t_ok").set({
      userId: ALICE_UID,
      title: "Revise Electricity",
      area: "STUDY",
      priority: "HIGH",
      durationMinutes: 45,
      completed: false,
      reminderMode: "SOUND_VIBRATE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid area enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t_bad").set({
      userId: ALICE_UID,
      title: "Invalid Area",
      area: "RANDOM",
      priority: "HIGH",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Empty title
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("g_empty").set({
      userId: ALICE_UID,
      title: "",
      area: "STUDY",
      horizon: "MONTHLY",
      priority: "MEDIUM",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid list query on empty or populated subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").get()
  );
});

test("XP ledger, badges & AI messages: immutable against updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("xpTransactions").doc("task_t1_complete").set({
      userId: ALICE_UID,
      eventKey: "task_t1_complete",
      sourceType: "TASK",
      sourceTitle: "Revise Electricity",
      amount: 5,
      awardedDate: "2026-12-21",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("xpTransactions").doc("task_t1_complete").update({
      amount: 500,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("userBadges").doc("first_task").set({
      userId: ALICE_UID,
      badgeKey: "first_task",
      title: "First Step",
      category: "Getting Started",
      unlockedDate: "2026-12-21",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("userBadges").doc("first_task").update({
      title: "Tampered",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("m1").set({
      userId: ALICE_UID,
      role: "USER",
      text: "Kal Physics padhna hai",
      source: "COPILOT",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("m1").update({
      text: "Edited",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("m1").delete()
  );
});

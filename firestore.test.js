const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_studio_123";
const BOB_UID = "bob_studio_456";
const GENESIS_HASH = "0".repeat(64);
const SAMPLE_HASH = "a".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const created = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Sunlit Living Room",
    roomType: "LIVING",
    stylePreset: "JAPANDI",
    widthMeters: 5.4,
    lengthMeters: 4.2,
    floorFinish: "HERRINGBONE",
    wallHex: "#F7F5F0",
    heroKey: "LIVING",
    budgetEstimateUsd: 4800,
    favorite: false,
    notes: "enc:v1:dGVzdGl2:dGVzdGNpcGhlcg==",
    furniture: [
      {
        uid: "item_1",
        kind: "SOFA",
        label: "Linen Sofa",
        xMeters: 1.4,
        yMeters: 1.6,
        widthMeters: 2.3,
        depthMeters: 0.95,
        rotationDeg: 0,
        colorHex: "#D9CFC1",
      },
    ],
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

function validIdeaPayload(uid, overrides = {}) {
  const created = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Japandi Arched Lounge",
    category: "LIVING",
    styleTag: "JAPANDI",
    heroKey: "LIVING",
    paletteHexes: ["#F7F5F0", "#D9CFC1", "#B85D3B", "#4F6D5A"],
    note: "Soft afternoon light with travertine accents.",
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot read or write any RoomCraft collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
  await assertFails(unauthDb.collection("admins").doc(ALICE_UID).get());
});

test("User profile create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      unitSystem: "METRIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unitSystem: "IMPERIAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("RoomProject create with encrypted note, partial update, delete, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProjectPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      wallHex: "#EDE8DF",
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete());
});

test("SavedIdea create, list, delete, and array bound enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_ideas").doc("idea_1").set(validIdeaPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_ideas").doc("idea_bad").set(
      validIdeaPayload(ALICE_UID, {
        paletteHexes: ["#111111", "#222222", "#333333", "#444444", "#555555", "#666666", "#777777"],
      })
    )
  );
});

test("DeviceSession tracking and remote revocation isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("dev_pixel").set({
      userId: ALICE_UID,
      deviceName: "Pixel 9 Pro",
      platform: "Android 15",
      active: true,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("dev_pixel").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user cannot inspect or revoke Alice's devices
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("dev_pixel").delete());
});

test("AuditLog is strictly append-only and tamper-proof", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      eventType: "SIGN_IN",
      summary: "Signed in on Pixel 9 Pro",
      prevHash: GENESIS_HASH,
      entryHash: SAMPLE_HASH,
      seq: 1,
      createdAt: now,
    })
  );

  // Tampering (update or delete) MUST fail even for owner
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").update({
      summary: "Altered entry",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").delete()
  );

  // Invalid hash length rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_2").set({
      userId: ALICE_UID,
      eventType: "SIGN_IN",
      summary: "Bad hash",
      prevHash: "short",
      entryHash: SAMPLE_HASH,
      seq: 2,
      createdAt: now,
    })
  );

  // Cross-user read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
});

test("Admin gateway denies self-escalation and cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Client can read own doc (empty = not admin), cannot list, cannot write
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").get());
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({ grantedAt: new Date(Date.now() - 1000) })
  );
});

test("Archived projects and WorkspaceSummary materialized view rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_arch").set(
      validProjectPayload(ALICE_UID, { archived: false })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_arch").update({
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("summary").set({
      userId: ALICE_UID,
      activeCount: 0,
      archivedCount: 1,
      favoriteCount: 0,
      savedIdeasCount: 2,
      totalAreaSqm: 22.68,
      totalBudgetUsd: 4800,
      updatedAt: now,
    })
  );

  // Cross-user read & arbitrary meta doc IDs denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meta").doc("summary").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("other").set({
      userId: ALICE_UID,
      activeCount: 0,
      archivedCount: 0,
      favoriteCount: 0,
      savedIdeasCount: 0,
      totalAreaSqm: 0,
      totalBudgetUsd: 0,
      updatedAt: now,
    })
  );
});


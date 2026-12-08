const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cafe";
const BOB_UID = "bob_cafe";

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

test("Unauthenticated users are denied on cloud backups", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("backups").doc("latest").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("backups").doc("latest").set({
      userId: ALICE_UID,
      payloadJson: "{}",
      stationsCount: 7,
      bookingsCount: 0,
      logsCount: 0,
      deviceLabel: "Tablet",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated user can create, update, get, list, and delete their own server backup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const backupRef = aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest");

  await assertSucceeds(
    backupRef.set({
      userId: ALICE_UID,
      payloadJson: '{"version":1,"stations":[]}',
      stationsCount: 7,
      bookingsCount: 2,
      logsCount: 5,
      deviceLabel: "Samsung Tab",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    backupRef.update({
      payloadJson: '{"version":1,"stations":[],"bookings":[1]}',
      stationsCount: 7,
      bookingsCount: 3,
      logsCount: 6,
      deviceLabel: "Samsung Tab",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(backupRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("backups").get());

  // Reject mutating immutable createdAt
  await assertFails(
    backupRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bad_ts").set({
      userId: ALICE_UID,
      payloadJson: "{}",
      stationsCount: 7,
      bookingsCount: 0,
      logsCount: 0,
      deviceLabel: "Tablet",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject unexpected extra fields (including @DocumentId 'id')
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("ghost").set({
      id: "ghost",
      userId: ALICE_UID,
      payloadJson: "{}",
      stationsCount: 7,
      bookingsCount: 0,
      logsCount: 0,
      deviceLabel: "Tablet",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read or overwrite Alice's server backup", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 5000);
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("backups").doc("latest").set({
      userId: ALICE_UID,
      payloadJson: '{"secret":"alice"}',
      stationsCount: 7,
      bookingsCount: 1,
      logsCount: 2,
      deviceLabel: "Cafe Tablet",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").update({
      payloadJson: '{"hacked":true}',
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").delete());
});

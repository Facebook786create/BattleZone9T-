const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_gamer";
const BOB_UID = "bob_gamer";
const OWNER_UID = "owner_uid";
const OWNER_EMAIL = "xaiddar340@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
}

function unverifiedOwnerDb() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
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

test("Unauthenticated users are denied on all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("stations").get());
  await assertFails(unauth.collection("bookings").get());
  await assertFails(unauth.collection("activityLogs").get());
  await assertFails(unauth.collection("settings").doc("cafe_config").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("User profile: PII isolation, phone number support, and role escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { phone_number: "+919876543210" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { phone_number: "+919811122233" }).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates her own customer profile with phone number
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      phoneNumber: "+919876543210",
      role: "customer",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-assign admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's profile (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Spoofed unverified admin email is rejected from admin actions", async () => {
  const spoof = unverifiedOwnerDb();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoof.collection("stations").doc("ps5-1").set({
      name: "PS5-1",
      category: "PS5",
      specs: "4K 120Hz",
      hourlyRate: 150,
      status: "MAINTENANCE",
      sessionEndEpochMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Atomic booking creation reserves AVAILABLE station and rejects cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Bootstrap station PS5-1
  await assertSucceeds(
    aliceDb.collection("stations").doc("ps5-1").set({
      name: "PS5-1",
      category: "PS5",
      specs: "PlayStation 5 • 4K OLED",
      hourlyRate: 150,
      status: "AVAILABLE",
      sessionEndEpochMs: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Atomic batch: create booking + reserve station
  const endMs = Date.now() + 3600000;
  const now = new Date(Date.now() - 1000);
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("bookings").doc("bk_1"), {
    userId: ALICE_UID,
    customerName: "Alice",
    customerEmail: "alice@gmail.com",
    stationId: "ps5-1",
    stationName: "PS5-1",
    category: "PS5",
    slotLabel: "Now • 1 hr",
    durationMinutes: 60,
    amountInr: 150,
    paymentMethod: "GPAY",
    utrReference: "UTR123456789",
    paymentStatus: "PENDING_VERIFICATION",
    bookingStatus: "ACTIVE",
    sessionEndEpochMs: endMs,
    reviewPromptShown: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("stations").doc("ps5-1"), {
    status: "OCCUPIED",
    currentBookingId: "bk_1",
    sessionEndEpochMs: endMs,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Customer query aligned with userId succeeds; unfiltered list fails for Bob
  await assertSucceeds(aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("bookings").get());
  await assertFails(bobDb.collection("bookings").doc("bk_1").get());

  // Bob cannot complete or hijack Alice's booking
  await assertFails(
    bobDb.collection("bookings").doc("bk_1").update({
      bookingStatus: "COMPLETED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Customer cannot self-approve payment
  await assertFails(
    aliceDb.collection("bookings").doc("bk_1").update({
      paymentStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Verified owner can approve payment and list all bookings
  const owner = ownerDb();
  await assertSucceeds(owner.collection("bookings").get());
  await assertSucceeds(
    owner.collection("bookings").doc("bk_1").update({
      paymentStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Phone-auth admin registered in /admins/{uid} can also list all bookings & approve payments
  const PHONE_ADMIN_UID = "phone_admin_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(PHONE_ADMIN_UID).set({ role: "admin" });
  });
  const phoneAdminDb = testEnv.authenticatedContext(PHONE_ADMIN_UID, { phone_number: "+919999988888" }).firestore();
  await assertSucceeds(phoneAdminDb.collection("bookings").get());
  await assertSucceeds(
    phoneAdminDb.collection("bookings").doc("bk_1").update({
      paymentStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Activity logs (Tekken 3 coins & Board games) and Cafe Settings permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const owner = ownerDb();
  const now = new Date(Date.now() - 1000);

  // Alice logs Tekken 3 coins (pending verification)
  await assertSucceeds(
    aliceDb.collection("activityLogs").doc("log_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      type: "ARCADE_TEKKEN3",
      description: "Tekken 3 • 8 Coins (2 packs)",
      coinsCount: 8,
      matchesCount: 0,
      amountInr: 20,
      paymentStatus: "PENDING_VERIFICATION",
      utrReference: "UTR998877",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("activityLogs").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("activityLogs").where("userId", "==", ALICE_UID).get());

  // Settings: Alice can bootstrap default config with default UPI ID, cannot update UPI ID later
  await assertSucceeds(
    aliceDb.collection("settings").doc("cafe_config").set({
      cafeName: "Battlezone9t",
      upiId: "battlezone9t@okaxis",
      payeeName: "Battlezone9t Gaming Cafe",
      googleMapsReviewUrl: "https://www.google.com/maps/search/?api=1&query=Battlezone9t",
      ps5HourlyRate: 150,
      pcHourlyRate: 120,
      simHourlyRate: 200,
      vrHourlyRate: 250,
      arcadePackPrice: 10,
      arcadeCoinsPerPack: 4,
      boardGamePrice: 20,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("settings").doc("cafe_config").update({
      upiId: "hacker@upi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can update UPI ID, pricing, and Maps review URL
  await assertSucceeds(
    owner.collection("settings").doc("cafe_config").update({
      upiId: "owner@okicici",
      ps5HourlyRate: 180,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

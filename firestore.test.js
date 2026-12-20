const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sub_123";
const BOB_UID = "bob_sub_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSubscriptionPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Netflix Standart",
    category: "ENTERTAINMENT",
    price: 229.99,
    currency: "TRY",
    billingCycle: "MONTHLY",
    nextBillingEpochDay: 20810,
    reminderDaysBefore: 3,
    reminderEnabled: true,
    paused: false,
    isTrial: false,
    colorIndex: 0,
    notes: "Aile paketi",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validUserSettingsPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    monthlyBudget: 1500.0,
    defaultCurrency: "TRY",
    notificationsEnabled: true,
    defaultReminderDaysBefore: 3,
    createdAt: past,
    updatedAt: past,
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

// --- 1. Unauthenticated access denial ---
test("Unauthenticated user cannot read or write users or subscriptions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_1")
      .set(validSubscriptionPayload(ALICE_UID))
  );
});

// --- 2. UserSettings CRUD & security bounds ---
test("Owner can create and update their own UserSettings, immutable fields protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  // Create valid settings
  await assertSucceeds(userDoc.set(validUserSettingsPayload(ALICE_UID)));

  // Get own settings
  await assertSucceeds(userDoc.get());

  // Listing /users is always denied
  await assertFails(aliceDb.collection("users").get());

  // Partial update allowed fields
  await assertSucceeds(
    userDoc.update({
      monthlyBudget: 2500,
      defaultCurrency: "TRY",
      notificationsEnabled: false,
      defaultReminderDaysBefore: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    userDoc.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    userDoc.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative budget
  await assertFails(
    userDoc.update({
      monthlyBudget: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- 3. Subscriptions Kotlin-mirrored CRUD & partial updates ---
test("Owner can create, list, update, pause, renew, and delete subscriptions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const subsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscriptions");

  // Empty subcollection list must succeed
  await assertSucceeds(subsCol.get());

  // Create without optional notes (mirrors Kotlin .filterValues { it != null })
  const withoutNotes = validSubscriptionPayload(ALICE_UID);
  delete withoutNotes.notes;
  await assertSucceeds(subsCol.doc("sub_1").set(withoutNotes));

  // Create with notes
  await assertSucceeds(
    subsCol.doc("sub_2").set(validSubscriptionPayload(ALICE_UID))
  );

  // List own subscriptions
  await assertSucceeds(subsCol.get());

  // Partial update: pause/resume toggle
  await assertSucceeds(
    subsCol.doc("sub_1").update({
      paused: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: advance renewal date
  await assertSucceeds(
    subsCol.doc("sub_1").update({
      nextBillingEpochDay: 20840,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: full edit
  await assertSucceeds(
    subsCol.doc("sub_2").update({
      name: "Spotify Duo",
      category: "MUSIC",
      price: 79.99,
      currency: "TRY",
      billingCycle: "MONTHLY",
      nextBillingEpochDay: 20820,
      reminderDaysBefore: 2,
      reminderEnabled: true,
      paused: false,
      colorIndex: 2,
      notes: "Otomatik ödeme",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create free trial subscription and end trial on renewal
  await assertSucceeds(
    subsCol.doc("sub_trial").set(
      validSubscriptionPayload(ALICE_UID, { name: "Apple TV+", isTrial: true })
    )
  );
  await assertSucceeds(
    subsCol.doc("sub_trial").update({
      nextBillingEpochDay: 20850,
      isTrial: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete own subscription
  await assertSucceeds(subsCol.doc("sub_1").delete());
});

// --- 4. Red Team Negative Tests (Cross-user, Shadow fields, Invalid types/bounds, Future timestamp, @DocumentId trap) ---
test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .set(validUserSettingsPayload(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("subscriptions")
      .doc("bob_sub")
      .set(validSubscriptionPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobSubs = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("subscriptions");

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(bobSubs.get());
  await assertFails(bobSubs.doc("bob_sub").get());
  await assertFails(
    bobSubs.doc("bob_sub").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobSubs.doc("bob_sub").delete());
  await assertFails(
    bobSubs.doc("injected_sub").set(validSubscriptionPayload(ALICE_UID))
  );
});

test("Reject invalid payloads: @DocumentId id key, ghost field, future timestamp, invalid price/enum, identity spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const subsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscriptions");

  // @DocumentId `id` must NOT be stored inside document body
  await assertFails(
    subsCol
      .doc("sub_with_id")
      .set(validSubscriptionPayload(ALICE_UID, { id: "sub_with_id" }))
  );

  // Shadow/ghost field rejected
  await assertFails(
    subsCol
      .doc("sub_ghost")
      .set(validSubscriptionPayload(ALICE_UID, { isVerified: true }))
  );

  // Identity spoofing inside body rejected
  await assertFails(
    subsCol.doc("sub_spoof").set(validSubscriptionPayload(BOB_UID))
  );

  // Zero or negative price rejected
  await assertFails(
    subsCol
      .doc("sub_zero")
      .set(validSubscriptionPayload(ALICE_UID, { price: 0 }))
  );

  // Unknown currency or cycle rejected
  await assertFails(
    subsCol
      .doc("sub_bad_curr")
      .set(validSubscriptionPayload(ALICE_UID, { currency: "BTC" }))
  );
  await assertFails(
    subsCol
      .doc("sub_bad_cycle")
      .set(validSubscriptionPayload(ALICE_UID, { billingCycle: "DAILY" }))
  );

  // Future timestamp rejected
  await assertFails(
    subsCol
      .doc("sub_future")
      .set(
        validSubscriptionPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Oversized name (> 80 chars) rejected
  await assertFails(
    subsCol
      .doc("sub_long")
      .set(validSubscriptionPayload(ALICE_UID, { name: "A".repeat(81) }))
  );

  // Non-boolean isTrial rejected
  await assertFails(
    subsCol
      .doc("sub_bad_trial")
      .set(validSubscriptionPayload(ALICE_UID, { isTrial: "yes" }))
  );
});

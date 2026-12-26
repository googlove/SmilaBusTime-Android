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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read, list, or write live_bus_locations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("live_bus_locations")
      .where("visibility", "==", "public")
      .where("active", "==", true)
      .get()
  );
  await assertFails(
    unauthDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: 3,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      displayName: "Пасажир",
      crowdStatus: "seats_available",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: valid Kotlin create, status update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create matching LiveBusRepository.publishLocation with crowdStatus
  await assertSucceeds(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: 302,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      displayName: "Олена",
      crowdStatus: "seats_available",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update matching live GPS tick + crowdStatus update
  await assertSucceeds(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).update({
      busNumber: 302,
      latitude: 49.2231,
      longitude: 31.8739,
      active: true,
      crowdStatus: "delayed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can delete their beacon when stopping sharing
  await assertSucceeds(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).delete()
  );
});

test("Security validation: rejects invalid bus numbers, invalid crowdStatus, ghost fields, future timestamps, and spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Non-numeric / out-of-range busNumber rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: 0,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: "302",
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid crowdStatus enum rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: 30,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      crowdStatus: "super_fast",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field & @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      busNumber: 4,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      busNumber: 4,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Identity spoofing (Alice writing to Bob's doc) rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(BOB_UID).set({
      userId: BOB_UID,
      busNumber: 5,
      latitude: 49.2225,
      longitude: 31.8725,
      visibility: "public",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user access & query alignment: filtered active public query succeeds; unfiltered query & hijack fail", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("live_bus_locations").doc(BOB_UID).set({
      userId: BOB_UID,
      busNumber: 17,
      latitude: 49.224,
      longitude: 31.871,
      visibility: "public",
      active: true,
      displayName: "Боб",
      crowdStatus: "crowded",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Matches Kotlin query: whereEqualTo("visibility", "public").whereEqualTo("active", true)
  await assertSucceeds(
    aliceDb.collection("live_bus_locations")
      .where("visibility", "==", "public")
      .where("active", "==", true)
      .get()
  );

  // Unfiltered list query rejected
  await assertFails(aliceDb.collection("live_bus_locations").get());

  // Cross-user update and delete rejected
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(BOB_UID).update({
      busNumber: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("live_bus_locations").doc(BOB_UID).delete()
  );
});

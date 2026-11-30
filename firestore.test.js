const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kavach_123";
const BOB_UID = "bob_kavach_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureTimestamp(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function validPreferences(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    alertMode: "DISCREET",
    offlineSmsFallback: true,
    triggerPowerButton3x: true,
    triggerLockScreenSos: true,
    triggerVoiceActivation: true,
    triggerShakeAlert: false,
    safeWalkAutoSos: true,
    fakeCallerName: "Mom",
    fakeCallerPhone: "+91 98230 44129",
    fakeCallScript:
      "Beta, where are you? Dinner is ready on table, Dad is waiting downstairs to pick you up now.",
    fakeCallDelaySeconds: 10,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validContact(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    name: "Sunita Sharma",
    relation: "Mom",
    phone: "+91 98230 44129",
    channelsLabel: "Call & SMS enabled",
    primaryGuardian: true,
    emergencyRelay: false,
    avatarUrl: "https://example.com/mom.jpg",
    statusLabel: "Live • 50m ago",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSafeWalk(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    destination: "Green Park Metro Gate 2",
    etaMinutes: 15,
    autoSosOnMissedCheckIn: true,
    status: "ACTIVE",
    safetyScore: 94,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSosIncident(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    caseCode: "#KV-8921",
    alertMode: "DISCREET",
    locationLabel: "MG Road near Metro Station, Pune",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users are denied all reads and writes across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set(validPreferences(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("safe_walks")
      .doc("walk_1")
      .set(validSafeWalk(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sos_incidents")
      .doc("sos_1")
      .set(validSosIncident(ALICE_UID))
  );
});

test("Owner can create, read, and partially update SafetyPreferences; shadow fields & immutable edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("preferences");

  await assertSucceeds(ref.set(validPreferences(ALICE_UID)));
  await assertSucceeds(ref.get());

  // Partial update mirroring KavachRepository
  await assertSucceeds(
    ref.update({
      alertMode: "LOUD_SIREN",
      triggerShakeAlert: true,
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: pastTimestamp(300),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    ref.update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Reject future timestamp
  await assertFails(
    ref.update({
      alertMode: "DISCREET",
      updatedAt: futureTimestamp(),
    })
  );

  // Reject arbitrary settingId other than 'preferences'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("other_doc")
      .set(validPreferences(ALICE_UID))
  );
});

test("TrustedContact CRUD, optional avatarUrl omission, and cross-user PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceContacts = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("contacts");

  // Create with avatarUrl
  await assertSucceeds(aliceContacts.doc("contact_1").set(validContact(ALICE_UID)));

  // Create without optional avatarUrl (mirrors Kotlin .filterValues { it != null })
  const withoutAvatar = validContact(ALICE_UID);
  delete withoutAvatar.avatarUrl;
  await assertSucceeds(aliceContacts.doc("contact_2").set(withoutAvatar));

  // Owner list query matches KavachRepository
  await assertSucceeds(aliceContacts.get());

  // Partial update
  await assertSucceeds(
    aliceContacts.doc("contact_1").update({
      statusLabel: "Pinged just now",
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    aliceContacts.doc("contact_3").set({
      ...validContact(ALICE_UID),
      id: "contact_3",
    })
  );

  // Reject Bob reading, listing, or modifying Alice's PII contacts
  const bobRef = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("contacts");
  await assertFails(bobRef.get());
  await assertFails(bobRef.doc("contact_1").get());
  await assertFails(
    bobRef.doc("contact_1").update({ name: "Hijacked", updatedAt: pastTimestamp(200) })
  );

  // Owner delete succeeds
  await assertSucceeds(aliceContacts.doc("contact_2").delete());
});

test("SafeWalkSession enforces ACTIVE creation and terminal state lock after COMPLETED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const walks = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("safe_walks");

  // Must start ACTIVE
  await assertFails(
    walks.doc("walk_bad").set({ ...validSafeWalk(ALICE_UID), status: "COMPLETED" })
  );

  await assertSucceeds(walks.doc("walk_1").set(validSafeWalk(ALICE_UID)));
  await assertSucceeds(walks.get());

  // Complete walk
  await assertSucceeds(
    walks.doc("walk_1").update({
      status: "COMPLETED",
      updatedAt: pastTimestamp(500),
    })
  );

  // Terminal state lock: cannot update once COMPLETED
  await assertFails(
    walks.doc("walk_1").update({
      status: "ACTIVE",
      updatedAt: pastTimestamp(200),
    })
  );
});

test("SosIncident enforces ACTIVE creation, live update, resolution, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const incidents = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sos_incidents");

  await assertSucceeds(incidents.doc("sos_1").set(validSosIncident(ALICE_UID)));
  await assertSucceeds(incidents.get());

  // Cross-user cannot read or resolve Alice's SOS
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sos_incidents")
      .doc("sos_1")
      .update({ status: "RESOLVED", updatedAt: pastTimestamp(400) })
  );

  // Update location while ACTIVE
  await assertSucceeds(
    incidents.doc("sos_1").update({
      locationLabel: "FC Road Junction, Pune",
      updatedAt: pastTimestamp(400),
    })
  );

  // Resolve SOS via Slide-To-Mark-Safe
  await assertSucceeds(
    incidents.doc("sos_1").update({
      status: "RESOLVED",
      updatedAt: pastTimestamp(200),
    })
  );

  // Terminal state lock: cannot mutate once RESOLVED
  await assertFails(
    incidents.doc("sos_1").update({
      locationLabel: "Tampered",
      updatedAt: pastTimestamp(100),
    })
  );
});

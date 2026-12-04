const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated users cannot read or write profiles, favorites, or watchProgress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchProgress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Intruder",
      preferredLanguage: "fr",
      preferredQuality: "auto",
      subtitlesDefault: false,
      autoplayNext: true,
      dataSaverMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and partially update UserProfile, while rejecting spoofing and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "fr",
      preferredQuality: "auto",
      subtitlesDefault: true,
      autoplayNext: true,
      dataSaverMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredQuality: "low_data",
      dataSaverMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredQuality: "8k_ultra",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access to profiles, favorites, and watchProgress is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "fr",
      preferredQuality: "auto",
      subtitlesDefault: false,
      autoplayNext: true,
      dataSaverMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchProgress").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("tears_of_steel").set({
      userId: BOB_UID,
      title: "Tears of Steel",
      mediaType: "movie",
      genre: "Science-Fiction",
      releaseYear: 2012,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can list, create, update, and delete favorites and watchProgress without @DocumentId key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty collection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").get());

  // Favorite create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("tears_of_steel").set({
      userId: ALICE_UID,
      title: "Tears of Steel",
      mediaType: "movie",
      genre: "Science-Fiction",
      releaseYear: 2012,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra @DocumentId 'id' or 'mediaId' in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("big_buck_bunny").set({
      mediaId: "big_buck_bunny",
      userId: ALICE_UID,
      title: "Big Buck Bunny",
      mediaType: "movie",
      genre: "Animation",
      releaseYear: 2008,
      createdAt: created,
      updatedAt: created,
    })
  );

  // WatchProgress create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("tears_of_steel").set({
      userId: ALICE_UID,
      title: "Tears of Steel",
      mediaType: "movie",
      positionMs: 120000,
      durationMs: 734000,
      completed: false,
      lastWatchedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("tears_of_steel").update({
      positionMs: 450000,
      completed: false,
      lastWatchedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("tears_of_steel").update({
      positionMs: 460000,
      lastWatchedAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Delete favorite and watchProgress
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("tears_of_steel").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("tears_of_steel").delete());
});

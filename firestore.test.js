const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_oryn_101";
const BOB_UID = "bob_oryn_202";
const CHARLIE_UID = "charlie_oryn_303";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserAccount(uid, now) {
  return {
    userId: uid,
    email: `${uid}@oryn.test`,
    phoneNumber: "+447700900123",
    phoneVerified: true,
    phoneChannel: "sms",
    minAge: 24,
    maxAge: 36,
    maxDistanceKm: 40,
    locationPrecision: "neighborhood",
    reachMode: "local",
    discreetMode: false,
    latitude: 51.5074,
    longitude: -0.1278,
    cityName: "London",
    neighborhoodName: "Marylebone",
    onboardingComplete: true,
    passedUids: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validProfile(uid, displayName, now, discoverable = true) {
  return {
    userId: uid,
    displayName,
    age: 29,
    gender: "Woman",
    maritalStatus: "Never Married",
    bio: "Architectural designer valuing slow mornings and honest conversation.",
    faith: "Muslim",
    practiceLevel: "Practicing Regularly",
    heritage: "British South Asian",
    occupation: "Architectural Designer",
    education: "Master's Degree",
    cityName: "London",
    neighborhoodName: "Marylebone",
    latitude: 51.5074,
    longitude: -0.1278,
    lifestyleTags: ["Tea Rituals", "Architecture", "Travel"],
    promptQuestion: "Together, we could...",
    promptAnswer: "Explore quiet bookshops and cook Sunday dinner from scratch.",
    photoUrl: "",
    phoneVerified: true,
    photoVerified: true,
    discoverable,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("profiles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserAccount(ALICE_UID, now)));
});

test("UserAccount PII isolation: owner read/write succeeds, cross-user read/write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserAccount(ALICE_UID, now)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update on preferences succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      maxDistanceKm: 75,
      discreetMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt tamper fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ maxDistanceKm: 10 }));
});

test("DiscoveryProfile: filtered discoverable query succeeds, unfiltered fails, ghost field fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "Maya", now, true)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "Omar", now, true)));

  // Matches Kotlin repository query: collection("profiles").whereEqualTo("discoverable", true)
  await assertSucceeds(bobDb.collection("profiles").where("discoverable", "==", true).get());

  // Unfiltered list query on profiles fails
  await assertFails(bobDb.collection("profiles").get());

  // Shadow/Ghost field injection (including forbidden @DocumentId "id") fails
  const badProfile = { ...validProfile(BOB_UID, "Omar", now, true), id: BOB_UID };
  await assertFails(bobDb.collection("profiles").doc("ghost_profile").set(badProfile));
});

test("Likes, MatchThreads & Real-time Messages: full workflow and non-participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "Maya", now, true)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "Omar", now, true)));

  const likeId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("likes").doc(likeId).set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      fromDisplayName: "Maya",
      fromAge: 28,
      fromCity: "London",
      fromPhotoUrl: "",
      toDisplayName: "Omar",
      toPhotoUrl: "",
      note: "Loved your note about quiet bookshops.",
      promptQuestion: "Together, we could...",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped query succeeds; third party cannot read
  await assertSucceeds(bobDb.collection("likes").where("participantUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("likes").doc(likeId).get());

  // Recipient accepts like; subsequent terminal state modification fails
  await assertSucceeds(
    bobDb.collection("likes").doc(likeId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    bobDb.collection("likes").doc(likeId).update({
      status: "passed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Match room creation & message subcollection
  const matchId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).set({
      participantUids: [ALICE_UID, BOB_UID],
      createdByUid: BOB_UID,
      userAId: ALICE_UID,
      userAName: "Maya",
      userAPhoto: "",
      userBId: BOB_UID,
      userBName: "Omar",
      userBPhoto: "",
      icebreakerPrompt: "Together, we could...",
      icebreakerNote: "Loved your note about quiet bookshops.",
      lastMessage: "Loved your note about quiet bookshops.",
      lastSenderUid: ALICE_UID,
      lastMessageAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").set({
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hello Omar! How was your weekend?",
      messageType: "text",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Subcollection query aligned with Kotlin repository
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Non-participant Charlie cannot read match or inject messages
  await assertFails(charlieDb.collection("matches").doc(matchId).get());
  await assertFails(
    charlieDb.collection("matches").doc(matchId).collection("messages").doc("msg_bad").set({
      senderUid: CHARLIE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Intruder",
      messageType: "text",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

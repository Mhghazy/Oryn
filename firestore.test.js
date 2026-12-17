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

function validFullUserAccount(uid, now) {
  return {
    userId: uid,
    email: `${uid}@oryn.test`,
    phoneNumber: "+447700900123",
    phoneVerified: true,
    phoneChannel: "whatsapp",
    idVerified: true,
    verifiedDocType: "national_id",
    passkeyEnabled: true,
    countryIso3: "GBR",
    countryName: "United Kingdom",
    dialCode: "+44",
    minAge: 24,
    maxAge: 38,
    maxDistanceKm: 50,
    distanceMiles: 31,
    locationPrecision: "neighborhood",
    reachMode: "worldwide",
    priorityOrder: "local_first",
    spiritualReach: true,
    targetCountries: ["GBR", "CAN", "USA"],
    targetSubregions: ["London & South East"],
    acceptedTraditions: ["Muslim", "Spiritual"],
    acceptedBranches: ["Sunni"],
    acceptedSchools: ["Hanafi"],
    rejectedTraditions: [],
    rejectedBranches: [],
    rejectedSchools: [],
    requiredBeliefs: [],
    requiredPractices: [],
    acceptedMarriageIntentions: ["Life partner"],
    requireSameReligion: false,
    requireSameBranch: false,
    requireSameSchool: false,
    acceptUnknownReligiousDetails: false,
    allowPartialReligiousHierarchyMatch: true,
    openToAllTraditions: false,
    preferredHijabStatus: "Hijab",
    hijabMandatory: true,
    preferredNationalities: ["SYR", "EGY", "MAR"],
    nationalityMandatory: true,
    preferredOriginLocations: [
      {
        region: "Middle East",
        countryIso3: "SYR",
        countryName: "Syria",
        adminDivision: "Damascus Governorate",
        city: "Damascus",
        district: "",
      },
    ],
    originLocationMandatory: false,
    preferredResidenceLocations: [
      {
        region: "Middle East",
        countryIso3: "EGY",
        countryName: "Egypt",
        adminDivision: "Cairo Governorate",
        city: "Cairo",
        district: "Maadi",
      },
    ],
    residenceLocationMandatory: true,
    preferredCompoundGeoQueries: [
      {
        nationalities: ["SYR", "MAR"],
        targetLocations: [
          {
            region: "Middle East",
            countryIso3: "EGY",
            countryName: "Egypt",
            adminDivision: "Cairo Governorate",
            city: "Cairo",
            district: "",
          },
        ],
        locationScope: "residence",
      },
    ],
    compoundGeoMandatory: false,
    preferredMaritalStatuses: ["Single", "Divorced"],
    maritalStatusMandatory: false,
    acceptedLanguages: ["Arabic", "English"],
    languageMandatory: true,
    marriageIntentionMandatory: true,
    childrenMandatory: false,
    scoringWeights: {},
    verifiedMembersOnly: true,
    readReceiptsEnabled: true,
    quietHoursEnabled: true,
    discreetMode: false,
    sanctuaryBreak: false,
    nonNegotiableBoundaries: true,
    presenceStatusEnabled: true,
    dailyDigestEnabled: true,
    digestTimeLabel: "9:00 AM",
    dialogueNotificationsEnabled: true,
    quietHoursStart: "10:00 PM",
    quietHoursEnd: "8:00 AM",
    appLanguage: "English (UK)",
    currencyCode: "GBP (£)",
    dateCalendarFormat: "DD/MM/YYYY • Gregorian & Hijri rhythm notes",
    masterKeyUpdatedLabel: "Updated just now",
    latitude: 51.5074,
    longitude: -0.1278,
    cityName: "London",
    neighborhoodName: "Marylebone",
    covenantAccepted: true,
    onboardingComplete: true,
    mapDiscoveryEnabled: true,
    mapThemeMode: "auto",
    locationUpdatedAt: 1730000000000,
    locationExpiresAt: 1730604800000,
    datingPreferences: {
      heightOpenToAll: true,
      heightMinCm: 140,
      heightMaxCm: 215,
      heightDealbreaker: false,
    },
    favoriteVenues: [],
    passedUids: [],
    blockedUids: [],
    reportedUids: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validFullProfile(uid, displayName, now, discoverable = true) {
  return {
    userId: uid,
    displayName,
    age: 29,
    dateOfBirthIso: "1997-03-28",
    gender: "Woman",
    interestedIn: ["Man"],
    maritalStatus: "Single",
    bio: "Architectural designer valuing slow mornings and honest conversation.",
    faith: "Muslim",
    faithBranch: "Sunni",
    schoolOfThought: "Hanafi",
    practiceLevel: "Practicing Regularly",
    dietaryLiving: "Halal / Conscious Dining",
    reflectionHabit: "Morning reflection and gratitude",
    customFaithWriteIn: "",
    heightCm: 168,
    fitnessRhythm: "Active & Grounded",
    heritage: "British South Asian",
    primaryNationality: "GBR",
    dualNationality: "IND",
    hometown: "London, United Kingdom",
    occupation: "Architectural Designer",
    companyOrStudio: "Studio Foster",
    education: "Master's Degree",
    almaMater: "UCL",
    cityName: "London",
    neighborhoodName: "Marylebone",
    latitude: 51.5074,
    longitude: -0.1278,
    geohash: "gcpvj",
    locationPrecision: "neighborhood",
    mapDiscoveryEnabled: true,
    locationExpiresAt: 1730604800000,
    lifestyleTags: ["Tea Rituals", "Architecture", "Travel"],
    promptQuestion: "Together, we could...",
    promptAnswer: "Explore quiet bookshops and cook Sunday dinner from scratch.",
    secondaryPromptQuestion: "A typical weekend morning looks like...",
    secondaryPromptAnswer: "Espresso, sketchbook, and a Regent's Park stroll.",
    voiceIntroLabel: "Morning studio rituals & city walks",
    voiceIntroSeconds: 24,
    photoUrl: "drawable://img_maya_portrait",
    galleryPhotos: [
      {
        slotIndex: 0,
        url: "drawable://img_maya_portrait",
        caption: "Marylebone morning light",
      },
    ],
    phoneVerified: true,
    photoVerified: true,
    idVerified: true,
    discoverable,
    compatibilityHighlights: ["Shared values cadence", "Aligned quiet mornings"],
    datingIntentions: "Life partner",
    childrenStatus: "Don't have children",
    familyPlans: "Want children",
    drugs: "No",
    smoking: "No",
    marijuana: "No",
    drinking: "Sometimes",
    politics: "Moderate",
    datingPreferences: {
      heightOpenToAll: false,
      heightMinCm: 170,
      heightMaxCm: 194,
      heightDealbreaker: false,
    },
    hijabStatus: "Hijab",
    hasChildren: false,
    childrenCount: 0,
    willingToMarryWithChildren: "Open",
    nationalities: ["EGY", "GBR"],
    originGeo: {
      region: "Middle East",
      countryIso3: "EGY",
      countryName: "Egypt",
      adminDivision: "Cairo Governorate",
      city: "Cairo",
      district: "Zamalek",
    },
    residenceGeo: {
      region: "Europe",
      countryIso3: "GBR",
      countryName: "United Kingdom",
      adminDivision: "Greater London",
      city: "London",
      district: "Marylebone",
    },
    nativeLanguage: "Arabic",
    spokenLanguages: ["Arabic", "English"],
    religionId: "rel_islam",
    branchId: "branch_islam_sunni",
    schoolId: "school_islam_hanafi",
    secondarySchoolIds: [],
    beliefs: ["belief_monotheism", "belief_family_sacred"],
    religiousPractices: ["practice_regular_prayer", "practice_halal_dining"],
    religiousImportance: "Core Pillar",
    marriageIntention: "Marriage within 1 year",
    familyExpectations: ["Shared partnership", "Faith-centered home"],
    languagePreferences: ["Arabic", "English"],
    cachedProfileEmbedding: [],
    embeddingTextHash: "",
    embeddingModelId: "oryn-multilingual-lexicon-v1",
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validFullUserAccount(ALICE_UID, now)));
});

test("UserAccount complete sync & PII isolation: full create, full update, multi-device restore, and tamper denials", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Full UserAccount creation (mirrors toCreateMap())
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validFullUserAccount(ALICE_UID, now)));
  const restoredSnap = await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  const restored = restoredSnap.data();
  if (!restored || restored.sanctuaryBreak !== false || restored.appLanguage !== "English (UK)") {
    throw new Error("Restored UserAccount missing full fields");
  }

  // Full UserAccount update (mirrors toUpdateMap())
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sanctuaryBreak: true,
      discreetMode: true,
      verifiedMembersOnly: false,
      appLanguage: "Arabic (العربية)",
      currencyCode: "AED (د.إ)",
      quietHoursEnabled: false,
      digestTimeLabel: "8:30 AM",
      maxDistanceKm: 120,
      distanceMiles: 75,
      mapDiscoveryEnabled: false,
      mapThemeMode: "immersive",
      locationUpdatedAt: 1730000500000,
      locationExpiresAt: 1730605300000,
      datingPreferences: {
        heightOpenToAll: false,
        heightMinCm: 165,
        heightMaxCm: 190,
        heightDealbreaker: true,
        maritalStatus: { selectedValues: ["Single"], dealbreaker: true },
        education: { selectedValues: ["Postgrad"], dealbreaker: false },
      },
      favoriteVenues: [
        {
          venueId: "curated_marylebone_roastery",
          name: "Monocle Courtyard Cafe",
          category: "cafe",
          address: "18 Chiltern St, Marylebone",
          cityName: "London",
          latitude: 51.5196,
          longitude: -0.1544,
          rating: 4.8,
        },
      ],
      passedUids: [BOB_UID],
      blockedUids: [CHARLIE_UID],
      reportedUids: [CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unpass partial update (mirrors unpassProfile) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      passedUids: [],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      maxDistanceKm: 80,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Removed Marriage Intention key inside datingPreferences fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      datingPreferences: {
        heightOpenToAll: true,
        datingIntentions: { selectedValues: ["Seeking marriage within 1 year"], dealbreaker: true },
      },
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Immutable createdAt tamper fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read/write/delete fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ maxDistanceKm: 10 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner account deletion succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("DiscoveryProfile complete sync: full create/update, discoverable query, ghost field denial, and owner delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validFullProfile(ALICE_UID, "Maya", now, true)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validFullProfile(BOB_UID, "Omar", now, true)));

  // Full profile update including secondary prompt, customFaithWriteIn, heightCm, almaMater, verification
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      heightCm: 170,
      almaMater: "Architectural Association",
      customFaithWriteIn: "Contemplative",
      secondaryPromptAnswer: "Quiet museum walks and pour-over coffee.",
      idVerified: true,
      photoVerified: true,
      geohash: "gcpvh",
      locationPrecision: "city",
      mapDiscoveryEnabled: true,
      datingIntentions: "Long-term relationship",
      drinking: "No",
      datingPreferences: {
        heightOpenToAll: true,
        heightMinCm: 140,
        heightMaxCm: 215,
        heightDealbreaker: false,
      },
      discoverable: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Matches Kotlin repository query: collection("profiles").whereEqualTo("discoverable", true)
  const discoverSnap = await assertSucceeds(bobDb.collection("profiles").where("discoverable", "==", true).get());
  if (discoverSnap.size !== 1) {
    throw new Error(`Expected 1 discoverable profile after discreet update, found ${discoverSnap.size}`);
  }

  // Unfiltered list query on profiles fails
  await assertFails(bobDb.collection("profiles").get());

  // Shadow/Ghost field injection (including forbidden @DocumentId "id") fails
  const badProfile = { ...validFullProfile(BOB_UID, "Omar", now, true), id: BOB_UID };
  await assertFails(bobDb.collection("profiles").doc("ghost_profile").set(badProfile));

  // Removed Marriage Intention key inside profile datingPreferences fails
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      datingPreferences: {
        heightOpenToAll: true,
        datingIntentions: { selectedValues: ["Seeking marriage within 1 year"], dealbreaker: true },
      },
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Owner delete succeeds, cross-user delete fails
  await assertFails(bobDb.collection("profiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).delete());
});

test("Likes, MatchThreads, Chess Game & Kind Closure: full workflow and non-participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validFullProfile(ALICE_UID, "Maya", now, true)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validFullProfile(BOB_UID, "Omar", now, true)));

  const likeId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("likes").doc(likeId).set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      fromDisplayName: "Maya",
      fromAge: 28,
      fromCity: "London",
      fromFaithSummary: "Muslim • Sunni • Hanafi",
      fromVerified: true,
      fromPhotoUrl: "",
      toDisplayName: "Omar",
      toPhotoUrl: "",
      interactionType: "photo_comment",
      note: "Loved your note about quiet bookshops.",
      promptQuestion: "Together, we could...",
      targetPhotoCaption: "Marylebone morning light",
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

  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).collection("messages").doc("msg_2").set({
      senderUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Shared a 12s voice reflection",
      messageType: "voice_note",
      audioDurationSeconds: 12,
      createdAt: new Date(Date.now() - 900),
    })
  );

  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).collection("messages").doc("msg_date_plan").set({
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "How about Saturday 4 PM tea at Monocle Courtyard?",
      messageType: "date_plan",
      datePlanVenueId: "curated_marylebone_roastery",
      datePlanVenueName: "Monocle Courtyard Cafe",
      datePlanVenueCategory: "cafe",
      datePlanAddress: "18 Chiltern St, Marylebone",
      datePlanLat: 51.5196,
      datePlanLon: -0.1544,
      datePlanTimeLabel: "Sat 4:00 PM",
      datePlanStatus: "proposed",
      createdAt: new Date(Date.now() - 800),
    })
  );

  // Chess game activation update succeeds
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).update({
      activeGameType: "chess",
      activeGameStatus: "in_progress",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Kind Closure update + closure message succeeds
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).collection("messages").doc("msg_close").set({
      senderUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Wishing you sincerity and peace ahead.",
      messageType: "kind_closure",
      createdAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).update({
      closedWithKindness: true,
      closureReason: "Wishing you sincerity and peace ahead.",
      lastMessage: "Closed with kindness",
      lastSenderUid: BOB_UID,
      lastMessageAt: new Date(Date.now() - 600),
      updatedAt: new Date(Date.now() - 600),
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

function validFakePoolProfile(synId, creatorUid, now, overrides = {}) {
  return {
    userId: synId,
    displayName: "Kieran",
    age: 30,
    gender: "Man",
    interestedIn: ["Woman"],
    maritalStatus: "Single",
    bio: "Synthetic dev member in Marylebone, London exploring mindful companionship and shared curiosity.",
    faith: "Muslim",
    faithBranch: "Sunni",
    schoolOfThought: "Hanafi",
    practiceLevel: "Practicing Regularly",
    dietaryLiving: "Halal / Conscious Dining",
    occupation: "Architect",
    education: "Graduate Degree",
    cityName: "London",
    neighborhoodName: "Marylebone",
    latitude: 51.5214,
    longitude: -0.1512,
    geohash: "gcpvj",
    locationPrecision: "neighborhood",
    mapDiscoveryEnabled: true,
    lifestyleTags: ["Architecture", "Quiet Mornings", "Tea Rituals", "Bookshops"],
    promptQuestion: "Together, we could...",
    promptAnswer: "Share quiet morning walks and thoughtful bookshop conversations.",
    photoUrl: "drawable://img_omar_portrait",
    galleryPhotos: [
      {
        slotIndex: 1,
        url: "drawable://img_omar_portrait",
        caption: "Weekend walk near Marylebone, London",
      },
      {
        slotIndex: 2,
        url: "drawable://img_daniel_portrait",
        caption: "Quiet afternoon reflection in London",
      },
    ],
    phoneVerified: false,
    photoVerified: false,
    idVerified: false,
    discoverable: true,
    isSynthetic: true,
    seedBatchId: "oryn_dev_batch_01",
    syntheticScenario: "high_compatibility",
    preferredAgeMin: 25,
    preferredAgeMax: 38,
    preferredMaxDistanceKm: 50,
    createdByUid: creatorUid,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Fake pool profiles: valid synthetic seeding succeeds, verification spoofing and cross-user tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const synId1 = "syn_oryn_dev_batch_01_man_001";
  const synId2 = "syn_oryn_dev_batch_01_woman_001";

  await assertSucceeds(
    aliceDb.collection("profiles").doc(synId1).set(validFakePoolProfile(synId1, ALICE_UID, now))
  );
  await assertSucceeds(bobDb.collection("profiles").where("discoverable", "==", true).get());

  // Spoofing verification flags fails
  await assertFails(
    aliceDb.collection("profiles").doc(synId2).set(
      validFakePoolProfile(synId2, ALICE_UID, now, { phoneVerified: true })
    )
  );
  await assertFails(
    aliceDb.collection("profiles").doc(synId2).set(
      validFakePoolProfile(synId2, ALICE_UID, now, { idVerified: true })
    )
  );
  await assertFails(
    aliceDb.collection("profiles").doc(synId2).set(
      validFakePoolProfile(synId2, ALICE_UID, now, { photoVerified: true })
    )
  );

  // Non-syn_ document ID masquerading as synthetic fails
  await assertFails(
    aliceDb.collection("profiles").doc(BOB_UID).set(
      validFakePoolProfile(BOB_UID, ALICE_UID, now)
    )
  );

  // Impersonating another createdByUid fails
  await assertFails(
    aliceDb.collection("profiles").doc(synId2).set(
      validFakePoolProfile(synId2, BOB_UID, now)
    )
  );

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("profiles").doc(synId2).set(
      validFakePoolProfile(synId2, ALICE_UID, now, { id: synId2 })
    )
  );

  // Creator update succeeds; cross-user update/delete fails
  await assertSucceeds(
    aliceDb.collection("profiles").doc(synId1).update({
      bio: "Updated synthetic pool bio.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("profiles").doc(synId1).update({
      bio: "Hijacked synthetic doc.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("profiles").doc(synId1).delete());
});

test("App pool profiles: batched creation of all 106 documents (6 demo_ + 100 syn_) succeeds and enforces safety", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const demoIds = [
    "demo_omar_30",
    "demo_maya_28",
    "demo_daniel_31",
    "demo_soraya_29",
    "demo_tariq_32",
    "demo_maryam_27",
  ];

  // Spoofing verification on a demo_ doc fails
  await assertFails(
    aliceDb.collection("profiles").doc("demo_omar_30").set(
      validFakePoolProfile("demo_omar_30", ALICE_UID, now, { phoneVerified: true })
    )
  );

  // Batch write the 6 showcase demo_ users
  const demoBatch = aliceDb.batch();
  for (const demoId of demoIds) {
    demoBatch.set(
      aliceDb.collection("profiles").doc(demoId),
      validFakePoolProfile(demoId, ALICE_UID, now, {
        seedBatchId: "oryn_demo_showcase_01",
        syntheticScenario: "showcase_member",
        heritage: "Levantine & British",
      })
    );
  }
  await assertSucceeds(demoBatch.commit());

  // Other user cannot hijack a demo_ profile
  await assertFails(
    bobDb.collection("profiles").doc("demo_omar_30").update({
      bio: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  for (const batchStart of [0, 50]) {
    const batch = aliceDb.batch();
    for (let i = batchStart; i < batchStart + 50; i++) {
      const gender = i < 50 ? "Man" : "Woman";
      const idx = i < 50 ? i : i - 50;
      const slug = gender === "Man" ? "man" : "woman";
      const synId = `syn_oryn_dev_batch_01_${slug}_${String(idx + 1).padStart(3, "0")}`;
      const ref = aliceDb.collection("profiles").doc(synId);
      batch.set(
        ref,
        validFakePoolProfile(synId, ALICE_UID, now, {
          gender,
          interestedIn: [gender === "Man" ? "Woman" : "Man"],
          age: 18 + (idx % 58),
          preferredAgeMin: 18,
          preferredAgeMax: 77,
          preferredMaxDistanceKm: idx === 14 && gender === "Woman" ? 10 : 50,
        })
      );
    }
    await assertSucceeds(batch.commit());
  }

  const snap = await assertSucceeds(
    aliceDb.collection("profiles").where("discoverable", "==", true).get()
  );
  if (snap.size !== 106) {
    throw new Error(`Expected 106 documents in profiles, found ${snap.size}`);
  }
});

test("Religious ontology & compatibility_scores: client writes denied, authenticated ontology read allowed", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(unauthDb.collection("religious_ontology").get());
  await assertSucceeds(aliceDb.collection("religious_ontology").get());
  await assertFails(
    aliceDb.collection("religious_ontology").doc("school_islam_hanafi").set({
      id: "school_islam_hanafi",
      category: "SCHOOL",
      canonicalLabel: "Hanafi",
    })
  );
  await assertFails(
    aliceDb.collection("compatibility_scores").doc(`${ALICE_UID}__${BOB_UID}`).set({
      participantUids: [ALICE_UID, BOB_UID],
      scorePercent: 99,
      scoringVersion: "oryn.hybrid.v3",
    })
  );
});

test("AI Matchmaker private memory & conversations: owner-only create/update/list/delete and isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  const aiProfilePayload = {
    userId: ALICE_UID,
    memoryConsentEnabled: true,
    voiceAutoPlayEnabled: false,
    preferredAgentLanguage: "auto",
    personalityPreferences: ["Warm", "Intellectually curious"],
    relationshipGoals: ["Serious relationship leading to marriage"],
    lifestylePreferences: ["Balanced social life"],
    religiousPreferences: ["Practicing Muslim, moderate on personal freedom"],
    languagePreferences: ["Arabic", "English"],
    preferredPartnerTraits: ["Respectful", "Kind"],
    dealBreakers: ["Smoking"],
    flexiblePreferences: ["City within 50km"],
    conversationInsights: ["Values faith alongside respectful personal space."],
    structuredTraits: {
      religiosity: { preference: "moderately religious", importance: "high" },
      open_mindedness: { preference: "respects personal freedom", importance: "high" },
    },
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated and cross-user denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").set(aiProfilePayload));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").set(aiProfilePayload));

  // Owner create, list, update, delete succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").set(aiProfilePayload));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_profile").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").update({
      memoryConsentEnabled: false,
      dealBreakers: ["Smoking", "Dishonesty"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & cross-user read fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").update({
      adminOverride: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_profile").get());

  // Conversations subcollection
  const aiMsgPayload = {
    userId: ALICE_UID,
    role: "assistant",
    text: "Understood. You want someone grounded in faith who respects personal freedom.",
    intent: "REFINE_PREFERENCES",
    detectedLanguage: "en",
    containsSensitiveInsight: false,
    recommendedUids: ["demo_omar_30"],
    recommendedExplanations: { demo_omar_30: "Shares balanced faith & respectful family values." },
    pendingApprovalSummary: "Add: practicing yet moderate, serious commitment",
    pendingApplied: false,
    createdAt: now,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("turn_1").set(aiMsgPayload));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("turn_1").update({
      pendingApplied: true,
    })
  );

  // Cannot mutate message text after write or read as Bob
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("turn_1").update({
      text: "Tampered text",
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("turn_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_conversations").get());

  // Owner reset/delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("turn_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_profile").doc("current").delete());
});

test("Marriage-only, Hijab, 5-tier Geo & Nationality rules: valid sync succeeds and invalid values fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validFullUserAccount(ALICE_UID, now)));
  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validFullProfile(ALICE_UID, "Maya", now, true)));

  // Valid marriage-specific profile update (Undisclosed hijab, children count, 10 languages, 5-tier residenceGeo)
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      hijabStatus: "Undisclosed",
      hasChildren: true,
      childrenCount: 2,
      willingToMarryWithChildren: "Yes",
      nationalities: ["SYR", "EGY"],
      residenceGeo: {
        region: "Middle East",
        countryIso3: "EGY",
        countryName: "Egypt",
        adminDivision: "Cairo Governorate",
        city: "Cairo",
        district: "New Cairo",
      },
      languagePreferences: ["Arabic", "English", "French", "Turkish", "Urdu", "German", "Spanish", "Malay", "Indonesian", "Italian"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid hijabStatus enum fails
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      hijabStatus: "Maybe",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds childrenCount fails
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      childrenCount: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      childrenCount: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid willingToMarryWithChildren value fails
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      willingToMarryWithChildren: "Casual",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid preferredHijabStatus in UserAccount fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredHijabStatus: "Always",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field in UserAccount fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unknownMarriageFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot modify Alice's marriage preferences
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      hijabMandatory: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});


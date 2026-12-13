const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_racer_1";
const BOB_UID = "bob_racer_2";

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

function buildProfilePayload(uid, createdDate, updatedDate) {
  return {
    userId: uid,
    driverName: "Turkmendrift",
    coins: 250,
    highScore: 0,
    totalRuns: 0,
    totalDistanceKm: 0.0,
    selectedCarId: "spectre_gt",
    unlockedCarIds: ["spectre_gt"],
    engineLevel: 1,
    nitroLevel: 1,
    magnetLevel: 1,
    handlingLevel: 1,
    neonColorId: "electric_cyan",
    unlockedNeonIds: ["electric_cyan"],
    loginStreak: 0,
    lastDailyClaimDay: "",
    totalNearMisses: 0,
    claimedAchievementIds: [],
    equippedBadgeId: "",
    createdAt: createdDate,
    updatedAt: updatedDate,
  };
}

test("Unauthenticated user cannot read or write profile, runs, or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("runs").get());
  await assertFails(unauthDb.collection("leaderboard").where("bestScore", ">=", 0).get());
});

test("Authenticated owner: valid profile create, partial updates, and run history succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create initial PlayerProfile (mirrors GameRepository.ensureProfileInitialized)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created, created))
  );

  // Partial update after race (mirrors GameRepository.recordCompletedRun)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 340,
      highScore: 4250,
      totalRuns: 1,
      totalDistanceKm: 3.4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create RaceRun subcollection record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set({
      userId: ALICE_UID,
      score: 4250,
      coinsEarned: 90,
      nearMisses: 6,
      maxCombo: 4,
      distanceKm: 3.4,
      carId: "spectre_gt",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Query own recent runs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").orderBy("createdAt", "desc").limit(10).get()
  );

  // Reject ghost `id` field matching @DocumentId trap
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_2").set({
      id: "run_2",
      userId: ALICE_UID,
      score: 100,
      coinsEarned: 10,
      nearMisses: 0,
      maxCombo: 1,
      distanceKm: 0.5,
      carId: "spectre_gt",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid handling tuning and neon underglow unlock/select updates succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 40,
      handlingLevel: 2,
      unlockedNeonIds: ["electric_cyan", "crimson_pulse"],
      neonColorId: "crimson_pulse",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid neon ID and out-of-range handlingLevel
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      neonColorId: "hacked_neon",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      handlingLevel: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid daily login bonus claim unlocking rare streak neon
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 340,
      loginStreak: 3,
      lastDailyClaimDay: "2026-12-12",
      unlockedNeonIds: ["electric_cyan", "crimson_pulse", "phantom_magenta"],
      neonColorId: "phantom_magenta",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject malformed lastDailyClaimDay format
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastDailyClaimDay: "tomorrow",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid achievement claim, totalNearMisses tracking, and badge equipping succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalNearMisses: 28,
      coins: 640,
      claimedAchievementIds: ["drift_rookie_5km"],
      equippedBadgeId: "drift_rookie_5km",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid badge ID, invalid achievement ID, and negative totalNearMisses
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedBadgeId: "fake_badge_id",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      claimedAchievementIds: ["hacked_achievement"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalNearMisses: -5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's profile or runs", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(buildProfilePayload(BOB_UID, created, created));
    await adminDb.collection("users").doc(BOB_UID).collection("runs").doc("bob_run_1").set({
      userId: BOB_UID,
      score: 900,
      coinsEarned: 25,
      nearMisses: 2,
      maxCombo: 2,
      distanceKm: 1.2,
      carId: "spectre_gt",
      createdAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ coins: 99999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").get());
});

test("Leaderboard: owner writes, filtered query succeeds, unfiltered or cross-user hijack fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice writes her own leaderboard entry
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      driverName: "Alice",
      bestScore: 5200,
      carId: "crimson_v8",
      distanceKm: 4.1,
      updatedAt: now,
    })
  );

  // Cannot create entry under another user's doc ID
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).set({
      userId: ALICE_UID,
      driverName: "Alice",
      bestScore: 99999,
      carId: "obsidian_f1",
      distanceKm: 10.0,
      updatedAt: now,
    })
  );

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      bestScore: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Matches Kotlin query: whereGreaterThanOrEqualTo("bestScore", 0L).orderBy("bestScore", DESC).limit(25)
  await assertSucceeds(
    bobDb.collection("leaderboard").where("bestScore", ">=", 0).orderBy("bestScore", "desc").limit(25).get()
  );

  // Unfiltered leaderboard query fails
  await assertFails(bobDb.collection("leaderboard").get());
});

const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-whackape-70e82055-2280-4f76-a52e-477dd9607a28";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      rules: fs.readFileSync("firestore.rules", "utf8"),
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

test("unauthenticated read on /users/{userId} is rejected", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
  const docRef = unauthDb.collection("users").doc("alice");
  await assertFails(docRef.get());
});

test("authenticated user can create, update cosmetics/trophies, and read their own UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const docRef = aliceDb.collection("users").doc("alice");

  const validProfile = {
    userId: "alice",
    displayName: "Alice Whacker",
    coins: 550,
    wildCards: 1,
    undoTokens: 2,
    peekTokens: 1,
    highScore: 1200,
    bossesDefeated: 0,
    selectedAvatar: "👑",
    equippedMoleSkin: "mole_skin_classic",
    unlockedMoleSkins: ["mole_skin_classic"],
    equippedCardDeck: "deck_woodland_natural",
    unlockedCardDecks: ["deck_woodland_natural"],
    completedDailyDates: ["2026-11-14"],
    bestDailyStreak: 1,
    unlockedTrophyIds: ["coin_vault"],
    lifetimeMolesWhacked: 120,
    lifetimeScore: 25000,
    bestMaxStreak: 10,
    lifetimeBombsDetonated: 3,
    unlockedAchievementIds: ["mole_whacks_100", "streak_master_10"],
    claimedAchievementIds: ["mole_whacks_100"],
    dailyMissionLogDate: "2026-11-30",
    dailyMissionLogEntries: ["log_bomb_5|2|0", "log_combo_7|4|0", "log_golden_2|1|0"],
    createdAt: new Date(),
    updatedAt: new Date(),
  };

  await assertSucceeds(docRef.set(validProfile));
  await assertSucceeds(docRef.get());

  // Spend coins to unlock & equip Pirate mole skin, Arcade deck, switch avatar, claim achievement & sync stats
  await assertSucceeds(docRef.update({
    coins: 450,
    selectedAvatar: "🦊",
    equippedMoleSkin: "mole_skin_pirate",
    unlockedMoleSkins: ["mole_skin_classic", "mole_skin_pirate"],
    equippedCardDeck: "deck_arcade_neon",
    unlockedCardDecks: ["deck_woodland_natural", "deck_arcade_neon"],
    completedDailyDates: ["2026-11-14", "2026-11-15"],
    bestDailyStreak: 2,
    bossesDefeated: 1,
    unlockedTrophyIds: ["coin_vault", "boss_slayer"],
    lifetimeMolesWhacked: 240,
    lifetimeScore: 1050000,
    bestMaxStreak: 12,
    lifetimeBombsDetonated: 11,
    unlockedAchievementIds: ["mole_whacks_100", "streak_master_10", "millionaire", "bomb_squad_10"],
    claimedAchievementIds: ["mole_whacks_100", "streak_master_10"],
    dailyMissionLogDate: "2026-11-30",
    dailyMissionLogEntries: ["log_bomb_5|5|1", "log_combo_7|7|0", "log_golden_2|2|1"],
    updatedAt: new Date(),
  }));
});

test("negative coins, negative achievement counters, oversized lists, or ghost field update on /users/{userId} is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const docRef = aliceDb.collection("users").doc("alice");

  await assertSucceeds(docRef.set({
    userId: "alice",
    displayName: "Alice",
    coins: 100,
    unlockedMoleSkins: ["mole_skin_classic"],
    lifetimeScore: 5000,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));

  // Negative coins rejected
  await assertFails(docRef.update({ coins: -5, updatedAt: new Date() }));

  // Negative achievement counters rejected
  await assertFails(docRef.update({ lifetimeScore: -100, updatedAt: new Date() }));
  await assertFails(docRef.update({ lifetimeMolesWhacked: -1, updatedAt: new Date() }));
  await assertFails(docRef.update({ bestMaxStreak: -2, updatedAt: new Date() }));

  // Ghost field injection rejected
  await assertFails(docRef.update({ coins: 200, isAdmin: true, updatedAt: new Date() }));

  // Oversized skins list (> 25), claimed achievements (> 50), invalid mission log date, or oversized mission log (> 5) rejected
  const oversizedSkins = Array.from({ length: 26 }, (_, i) => `skin_${i}`);
  await assertFails(docRef.update({ unlockedMoleSkins: oversizedSkins, updatedAt: new Date() }));

  const oversizedAchievements = Array.from({ length: 51 }, (_, i) => `ach_${i}`);
  await assertFails(docRef.update({ claimedAchievementIds: oversizedAchievements, updatedAt: new Date() }));

  await assertFails(docRef.update({ dailyMissionLogDate: "not-a-date", updatedAt: new Date() }));

  const oversizedMissionLog = Array.from({ length: 6 }, (_, i) => `task_${i}|1|0`);
  await assertFails(docRef.update({ dailyMissionLogEntries: oversizedMissionLog, updatedAt: new Date() }));

  // Immutable userId change rejected
  await assertFails(docRef.update({ userId: "bob", updatedAt: new Date() }));
});

test("cross-user read or write on /users/{userId} is rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore({ databaseId: DATABASE_ID });
    await adminDb.collection("users").doc("alice").set({
      userId: "alice",
      displayName: "Alice",
      coins: 100,
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext("bob").firestore({ databaseId: DATABASE_ID });
  const aliceDocAsBob = bobDb.collection("users").doc("alice");

  await assertFails(aliceDocAsBob.get());
  await assertFails(aliceDocAsBob.set({
    userId: "alice",
    displayName: "Hacked",
    coins: 99999,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));
});

test("authenticated user can submit and read global leaderboard records", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const recordRef = aliceDb.collection("leaderboard").doc("rec_alice_1");

  const validRecord = {
    userId: "alice",
    playerName: "Alice Whacker",
    score: 3500,
    difficulty: "MEDIUM",
    gameMode: "BOSS_RUSH",
    maxStreak: 6,
    molesWhacked: 24,
    isVictory: true,
    createdAt: new Date(),
  };

  await assertSucceeds(recordRef.set(validRecord));

  const bobDb = testEnv.authenticatedContext("bob").firestore({ databaseId: DATABASE_ID });
  await assertSucceeds(bobDb.collection("leaderboard").doc("rec_alice_1").get());
});

test("user cannot submit leaderboard record with another user's ID", async () => {
  const bobDb = testEnv.authenticatedContext("bob").firestore({ databaseId: DATABASE_ID });
  const fakeRecordRef = bobDb.collection("leaderboard").doc("rec_spoofed");

  const spoofedRecord = {
    userId: "alice",
    playerName: "Fake Alice",
    score: 99999,
    difficulty: "HARD",
    gameMode: "CLASSIC",
    createdAt: new Date(),
  };

  await assertFails(fakeRecordRef.set(spoofedRecord));
});

test("authenticated user can submit leaderboard record in BURROW_BLAST mode with auto-generated ID", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const recordRef = aliceDb.collection("leaderboard").doc("oqVyh6smeiTi1zdhJdbc");

  const burrowRecord = {
    userId: "alice",
    playerName: "Alice Blaster",
    score: 4200,
    difficulty: "HARD",
    gameMode: "BURROW_BLAST",
    maxStreak: 10,
    molesWhacked: 32,
    isVictory: true,
    starsEarned: 3,
    moleSkin: "PIRATE",
    createdAt: new Date(),
  };

  await assertSucceeds(recordRef.set(burrowRecord));
});

test("authenticated user can create FriendChallenge, update targetScore, and friends can submit attempts", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const challengeRef = aliceDb.collection("friendChallenges").doc("PEAK-A1B2C3");

  await assertSucceeds(challengeRef.set({
    challengeCode: "PEAK-A1B2C3",
    creatorUserId: "alice",
    creatorName: "Alice",
    creatorAvatar: "👑",
    layoutSeed: 20261115,
    layoutName: "Sunken Citadel (Triple Crown)",
    dailyDate: "2026-11-15",
    difficulty: "MEDIUM",
    targetScore: 3400,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));

  // Creator can update targetScore
  await assertSucceeds(challengeRef.update({
    targetScore: 4100,
    updatedAt: new Date(),
  }));

  // Bob reads challenge & submits an attempt
  const bobDb = testEnv.authenticatedContext("bob").firestore({ databaseId: DATABASE_ID });
  await assertSucceeds(bobDb.collection("friendChallenges").doc("PEAK-A1B2C3").get());

  const bobAttemptRef = bobDb
    .collection("friendChallenges").doc("PEAK-A1B2C3")
    .collection("attempts").doc("bob");

  await assertSucceeds(bobAttemptRef.set({
    userId: "bob",
    challengeCode: "PEAK-A1B2C3",
    playerName: "Bob",
    playerAvatar: "🦊",
    score: 3800,
    isVictory: true,
    beatTarget: false,
    starsEarned: 2,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));

  // Bob beats target score on rematch
  await assertSucceeds(bobAttemptRef.update({
    score: 4350,
    beatTarget: true,
    starsEarned: 3,
    updatedAt: new Date(),
  }));
});

test("invalid or cross-user FriendChallenge and attempt writes are rejected", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
  await assertFails(unauthDb.collection("friendChallenges").doc("PEAK-A1B2C3").get());

  const aliceDb = testEnv.authenticatedContext("alice").firestore({ databaseId: DATABASE_ID });
  const challengeRef = aliceDb.collection("friendChallenges").doc("PEAK-9988AA");
  await assertSucceeds(challengeRef.set({
    challengeCode: "PEAK-9988AA",
    creatorUserId: "alice",
    creatorName: "Alice",
    layoutSeed: 20261115,
    layoutName: "Daily Challenge",
    dailyDate: "2026-11-15",
    difficulty: "EASY",
    targetScore: 2000,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));

  // Non-creator Bob cannot mutate Alice's challenge targetScore or layoutSeed
  const bobDb = testEnv.authenticatedContext("bob").firestore({ databaseId: DATABASE_ID });
  await assertFails(
    bobDb.collection("friendChallenges").doc("PEAK-9988AA").update({
      targetScore: 10,
      updatedAt: new Date(),
    })
  );

  // Alice cannot alter immutable layoutSeed after creation
  await assertFails(
    challengeRef.update({
      layoutSeed: 999999,
      updatedAt: new Date(),
    })
  );

  // Bob cannot write into another user's attempt doc ID
  await assertFails(
    bobDb.collection("friendChallenges").doc("PEAK-9988AA")
      .collection("attempts").doc("alice").set({
        userId: "bob",
        challengeCode: "PEAK-9988AA",
        playerName: "Bob",
        score: 9999,
        isVictory: true,
        beatTarget: true,
        starsEarned: 3,
        createdAt: new Date(),
        updatedAt: new Date(),
      })
  );

  // Orphan attempt under non-existent challenge fails Parent Gate
  await assertFails(
    bobDb.collection("friendChallenges").doc("PEAK-NOPE00")
      .collection("attempts").doc("bob").set({
        userId: "bob",
        challengeCode: "PEAK-NOPE00",
        playerName: "Bob",
        score: 1200,
        isVictory: false,
        beatTarget: false,
        starsEarned: 0,
        createdAt: new Date(),
        updatedAt: new Date(),
      })
  );
});

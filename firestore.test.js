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
const CHARLIE_UID = "charlie_uid_789";
const ADMIN_EMAIL = "mido11mb@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function makePastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users are denied all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("leaderboard").where("publicEntry", "==", true).get());
  await assertFails(unauth.collection("rooms").doc("MD482K").get());
  await assertFails(unauth.collection("app_config").doc("version").get());
});

test("User profile: owner create, partial update, cross-user denial, shadow key rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = makePastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "MidoPro",
      selectedWeaponId: "m4_viper",
      bodyPhotoBase64: "dGVzdA==",
      facePhotoBase64: "ZmFjZQ==",
      totalPoints: 0,
      droneHighScore: 0,
      pvpKills: 0,
      pvpDeaths: 0,
      pvpWins: 0,
      matchesPlayed: 0,
      invertGyro: false,
      sensitivity: 1.0,
      soundEnabled: true,
      hapticsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update preserving createdAt + Gunsmith fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      totalPoints: 250,
      droneHighScore: 1800,
      weaponSkin: "NEON_GOLD",
      weaponOptic: "HOLO",
      weaponBarrel: "SUPPRESSOR",
      weaponLaser: "CYAN",
      updatedAt: makePastDate(1000),
    })
  );

  // Immutable createdAt change must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: makePastDate(500),
      updatedAt: makePastDate(500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      totalPoints: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Shadow/ghost field must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: makePastDate(500),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: makePastDate(500),
    })
  );
});

test("Leaderboard: publicEntry filter succeeds, unfiltered list fails, cross-user write fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = makePastDate(3000);

  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "MidoPro",
      facePhotoBase64: "ZmFjZQ==",
      rankTier: "GOLD",
      totalPoints: 1400,
      droneHighScore: 950,
      pvpKills: 18,
      pvpWins: 5,
      matchesPlayed: 8,
      favoriteWeapon: "m4_viper",
      publicEntry: true,
      updatedAt: ts,
    })
  );

  // Filtered query matches Kotlin repository
  await assertSucceeds(
    bob.collection("leaderboard").where("publicEntry", "==", true).get()
  );

  // Unfiltered query must fail
  await assertFails(bob.collection("leaderboard").get());

  // Cross-user overwrite must fail
  await assertFails(
    bob.collection("leaderboard").doc(ALICE_UID).update({
      totalPoints: 99999,
      updatedAt: makePastDate(1000),
    })
  );
});

test("Rooms, players, and targeted hits enforce membership & terminal lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = makePastDate(5000);

  // Host creates room
  await assertSucceeds(
    alice.collection("rooms").doc("MD482K").set({
      roomCode: "MD482K",
      hostUid: ALICE_UID,
      status: "WAITING",
      maxPlayers: 4,
      memberUids: [ALICE_UID],
      mapPreset: "AR_ARENA",
      targetKills: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob joins waiting room
  await assertSucceeds(
    bob.collection("rooms").doc("MD482K").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: makePastDate(3000),
    })
  );

  // Alice and Bob write their own player telemetry
  await assertSucceeds(
    alice.collection("rooms").doc("MD482K").collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roomCode: "MD482K",
      displayName: "MidoPro",
      bodyPhotoBase64: "Ym9keQ==",
      facePhotoBase64: "ZmFjZQ==",
      weaponId: "m4_viper",
      hp: 100,
      maxHp: 100,
      alive: true,
      healingActive: false,
      healEndsAtEpochMs: 0,
      yawDeg: 15.0,
      pitchDeg: -4.0,
      kills: 0,
      deaths: 0,
      score: 0,
      shieldActive: true,
      quickEmote: "جاهز!",
      emoteAtEpochMs: Date.now() - 1000,
      updatedAt: makePastDate(2000),
    })
  );

  // Bob can get Alice's player doc, Charlie (non-member) cannot
  await assertSucceeds(
    bob.collection("rooms").doc("MD482K").collection("players").doc(ALICE_UID).get()
  );
  await assertFails(
    charlie.collection("rooms").doc("MD482K").collection("players").doc(ALICE_UID).get()
  );

  // Bob sends a hit event targeting Alice
  await assertSucceeds(
    bob.collection("rooms").doc("MD482K").collection("hits").doc("hit_001").set({
      roomCode: "MD482K",
      attackerUid: BOB_UID,
      attackerName: "BobAR",
      targetUid: ALICE_UID,
      weaponId: "ak_storm",
      hitZone: "BODY",
      damage: 24,
      createdAt: makePastDate(1000),
    })
  );

  // Bob sends a FLASH bang event targeting Alice with damage 0
  await assertSucceeds(
    bob.collection("rooms").doc("MD482K").collection("hits").doc("hit_flash_001").set({
      roomCode: "MD482K",
      attackerUid: BOB_UID,
      attackerName: "BobAR",
      targetUid: ALICE_UID,
      weaponId: "m4_viper",
      hitZone: "FLASH",
      damage: 0,
      createdAt: makePastDate(1000),
    })
  );

  // Alice reads her own hits via targetUid filter
  await assertSucceeds(
    alice.collection("rooms").doc("MD482K").collection("hits").where("targetUid", "==", ALICE_UID).get()
  );

  // Charlie cannot read Alice's hits
  await assertFails(
    charlie.collection("rooms").doc("MD482K").collection("hits").where("targetUid", "==", ALICE_UID).get()
  );

  // Self-damage hit must fail
  await assertFails(
    alice.collection("rooms").doc("MD482K").collection("hits").doc("hit_self").set({
      roomCode: "MD482K",
      attackerUid: ALICE_UID,
      attackerName: "MidoPro",
      targetUid: ALICE_UID,
      weaponId: "ak_storm",
      hitZone: "BODY",
      damage: 20,
      createdAt: makePastDate(1000),
    })
  );

  // Host finishes room; subsequent updates locked
  await assertSucceeds(
    alice.collection("rooms").doc("MD482K").update({
      status: "FINISHED",
      winnerUid: ALICE_UID,
      winnerName: "MidoPro",
      updatedAt: makePastDate(500),
    })
  );
  await assertFails(
    alice.collection("rooms").doc("MD482K").update({
      status: "PLAYING",
      updatedAt: makePastDate(400),
    })
  );
});

test("App version config: signed-in read, only verified admin can publish updates", async () => {
  const user = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdmin = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const payload = {
    latestVersionCode: 2,
    minRequiredVersionCode: 2,
    latestVersionName: "2.0.0",
    changelog: "New plasma weapons and smooth hitreg.",
    updateUrl: "https://example.com/midovr-v2.apk",
    mandatory: true,
    updatedAt: makePastDate(1000),
  };

  await assertFails(user.collection("app_config").doc("version").set(payload));
  await assertFails(spoofAdmin.collection("app_config").doc("version").set(payload));
  await assertSucceeds(realAdmin.collection("app_config").doc("version").set(payload));
  await assertSucceeds(user.collection("app_config").doc("version").get());
});

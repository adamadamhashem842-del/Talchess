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
const CHARLIE_UID = "charlie_789";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("match_queue").where("status", "==", "waiting").get());
  await assertFails(db.collection("match_rooms").where("memberUids", "array-contains", ALICE_UID).get());
});

test("User profile creation, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Tal",
      rating: 1200,
      puzzleRating: 1000,
      gamesPlayed: 0,
      wins: 0,
      losses: 0,
      draws: 0,
      puzzlesSolved: 0,
      puzzleStreak: 0,
      favoriteCoachId: "tal",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      favoriteCoachId: "polgar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ rating: 2900 }));

  // Immutable createdAt cannot be overwritten
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Game history subcollection ownership and unfiltered query safety", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_history").doc("game_1").set({
      userId: ALICE_UID,
      opponentName: "Mikhail Tal (Club)",
      mode: "bot",
      playerColor: "w",
      outcome: "win",
      resultReason: "checkmate",
      movesCount: 24,
      pgnMoves: ["e4", "e5"],
      finalFen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1",
      coachId: "tal",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_history").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("game_history").get()
  );
});

test("Matchmaking queue & atomic match_rooms lifecycle with terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates her waiting ticket
  await assertSucceeds(
    aliceDb.collection("match_queue").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      rating: 1200,
      timeControlSec: 300,
      status: "waiting",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob queries waiting tickets (matches client query)
  await assertSucceeds(
    bobDb.collection("match_queue").where("status", "==", "waiting").where("timeControlSec", "==", 300).get()
  );

  // Bob cannot mark Alice matched without atomically creating match_rooms/{matchId}
  await assertFails(
    bobDb.collection("match_queue").doc(ALICE_UID).update({
      status: "matched",
      matchId: "room_fake",
      opponentName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob atomically creates room_1 and marks Alice matched
  const batch = bobDb.batch();
  batch.set(bobDb.collection("match_rooms").doc("room_1"), {
    whiteId: ALICE_UID,
    blackId: BOB_UID,
    whiteName: "Alice",
    blackName: "Bob",
    whiteRating: 1200,
    blackRating: 1220,
    memberUids: [ALICE_UID, BOB_UID],
    fen: "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    pgnMoves: [],
    lastMove: "",
    turn: "w",
    status: "active",
    timeControlSec: 300,
    whiteTimeMs: 300000,
    blackTimeMs: 300000,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(bobDb.collection("match_queue").doc(ALICE_UID), {
    status: "matched",
    matchId: "room_1",
    opponentName: "Bob",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Charlie (non-member) cannot read or list room_1
  await assertFails(charlieDb.collection("match_rooms").doc("room_1").get());
  await assertFails(charlieDb.collection("match_rooms").get());

  // Alice queries her active rooms properly
  await assertSucceeds(
    aliceDb.collection("match_rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Alice plays 1. e4
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_1").update({
      fen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1",
      pgnMoves: ["e4"],
      lastMove: "e2e4",
      turn: "b",
      whiteTimeMs: 298000,
      blackTimeMs: 300000,
      drawOfferBy: "",
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob resigns -> terminal state 'finished'
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_1").update({
      status: "finished",
      winnerId: ALICE_UID,
      resultReason: "resign",
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: no further updates allowed once finished
  await assertFails(
    aliceDb.collection("match_rooms").doc("room_1").update({
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

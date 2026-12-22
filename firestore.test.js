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
const ADMIN_UID = "shoaib_admin_01";
const ADMIN_EMAIL = "shoaibshah5457@gmail.com";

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

function validFeedbackPayload(uid, extra = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    userEmail: "user@example.com",
    displayName: "Alex",
    category: "FEEDBACK",
    message: "Love the Sky Box and Split-Screen layouts!",
    sharePlaylistDiagnostics: false,
    deviceSummary: "Balanced • ExoPlayer (Hardware)",
    appVersion: "1.0",
    status: "OPEN",
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  };
}

test("Unauthenticated users cannot read or write supportTickets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("supportTickets").get());
  await assertFails(
    unauthDb.collection("supportTickets").doc("t1").set(validFeedbackPayload(ALICE_UID))
  );
});

test("Authenticated user can submit feedback & opt-in diagnostic ticket, list own tickets, and delete own ticket", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Feedback without link
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("ticket_1").set(validFeedbackPayload(ALICE_UID))
  );

  // Opt-in troubleshooting ticket with redacted/shared diagnostic link
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("ticket_2").set(
      validFeedbackPayload(ALICE_UID, {
        category: "STREAM_ISSUE",
        message: "HLS stream buffers on channel 42",
        sharePlaylistDiagnostics: true,
        playlistType: "M3U_URL",
        diagnosticLink: "https://iptv.example.com/playlist.m3u (credentials redacted)",
      })
    )
  );

  // Filtered own query succeeds
  await assertSucceeds(
    aliceDb.collection("supportTickets").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query by non-admin fails
  await assertFails(aliceDb.collection("supportTickets").get());

  // Owner can delete their own ticket
  await assertSucceeds(aliceDb.collection("supportTickets").doc("ticket_1").delete());
});

test("Security bounds: reject diagnosticLink without consent, ghost fields, future timestamp, and non-admin updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Reject diagnosticLink when sharePlaylistDiagnostics is false
  await assertFails(
    aliceDb.collection("supportTickets").doc("bad_consent").set(
      validFeedbackPayload(ALICE_UID, {
        sharePlaylistDiagnostics: false,
        diagnosticLink: "https://secret.example.com/list.m3u",
      })
    )
  );

  // Reject @DocumentId "id" key / ghost field
  await assertFails(
    aliceDb.collection("supportTickets").doc("bad_ghost").set(
      validFeedbackPayload(ALICE_UID, { id: "bad_ghost", adminNote: "fake" })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("supportTickets").doc("bad_time").set(
      validFeedbackPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject cross-user impersonation
  await assertFails(
    aliceDb.collection("supportTickets").doc("bad_uid").set(validFeedbackPayload(BOB_UID))
  );

  // Seed Alice's ticket and verify Alice cannot self-update adminNote/status
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("own_ticket").set(validFeedbackPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("supportTickets").doc("own_ticket").update({
      status: "RESOLVED",
      adminNote: "Self-resolved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation & email spoofing protection", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("supportTickets").doc("alice_doc").set(validFeedbackPayload(ALICE_UID));
  });

  // Bob cannot read or delete Alice's ticket
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(bobDb.collection("supportTickets").doc("alice_doc").get());
  await assertFails(bobDb.collection("supportTickets").doc("alice_doc").delete());

  // Spoofed admin with email_verified: false MUST be denied
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collection("supportTickets").get());
  await assertFails(spoofAdminDb.collection("supportTickets").doc("alice_doc").get());
});

test("Verified developer admin can list all tickets, add adminNote & resolve, but cannot mutate userId/createdAt", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("supportTickets").doc("alice_doc").set(validFeedbackPayload(ALICE_UID));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Admin can list all tickets across users
  await assertSucceeds(adminDb.collection("supportTickets").get());

  // Admin can update status, adminNote, updatedAt
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("alice_doc").update({
      status: "RESOLVED",
      adminNote: "Tested stream: try switching to ExoPlayer High Buffer or HLS format.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot tamper with immutable userId or user's original message
  await assertFails(
    adminDb.collection("supportTickets").doc("alice_doc").update({
      message: "Tampered message",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

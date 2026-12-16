const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "nugiaxantika@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function validUserPayload(uid) {
  const now = pastDate();
  return {
    uid,
    uniqueId: "LSC-1001",
    displayName: "Alice Stream",
    username: "alice_live",
    bio: "Host live streaming",
    photoUrl: "",
    status: "ACTIVE",
    premiumActive: false,
    premiumExpiresAtEpochMs: 0,
    profileAccent: "CRIMSON",
    customBadge: "",
    followersCount: 0,
    followingCount: 0,
    followingIds: [],
    blockedUserIds: [],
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("live_sessions").where("status", "==", "LIVE").get());
  await assertFails(unauth.collection("audit_logs").get());
});

test("User profile creation, PII isolation, and self-privilege escalation prevention", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject self-premium or BANNED-bypass on create
  const tampered = { ...validUserPayload(BOB_UID), premiumActive: true };
  await assertFails(bob.collection("users").doc(BOB_UID).set(tampered));

  // Reject @DocumentId 'id' inside payload
  await assertFails(bob.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), id: BOB_UID }));

  // Owner cannot self-upgrade premiumActive
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ premiumActive: true, updatedAt: pastDate(500) }));

  // Owner can update allowed profile fields
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({ bio: "Updated bio", updatedAt: pastDate(500) }));

  // PII split collection strictly private to owner or admin
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      uid: ALICE_UID,
      email: "alice@gmail.com",
      deviceFingerprint: "dev_hash_12345678",
      ipAddress: "127.0.0.1",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("account").get());
});

test("Admin role & email spoofing protection (only verified nugiaxantika@gmail.com)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const spoofedAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Regular user cannot self-assign ADMIN role
  await assertFails(
    alice.collection("user_roles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "ADMIN",
      email: "alice@gmail.com",
      updatedAt: pastDate(),
    })
  );

  // Unverified email spoofing nugiaxantika@gmail.com is rejected
  await assertFails(
    spoofedAdmin.collection("user_roles").doc("spoof_1").set({
      userId: "spoof_1",
      role: "ADMIN",
      email: ADMIN_EMAIL,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    spoofedAdmin.collection("admin_settings").doc("global").set({
      appName: "Lasak Chat",
      maxAccountsPerDevice: 4,
      publicConfig: true,
      updatedAt: pastDate(),
    })
  );

  // Verified nugiaxantika@gmail.com succeeds
  await assertSucceeds(
    realAdmin.collection("user_roles").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      role: "ADMIN",
      email: ADMIN_EMAIL,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    realAdmin.collection("audit_logs").doc("log_1").set({
      adminId: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "INIT_ADMIN",
      targetType: "SYSTEM",
      targetId: "global",
      details: "Admin initialized",
      createdAt: pastDate(),
    })
  );
  // Audit logs are immutable
  await assertFails(realAdmin.collection("audit_logs").doc("log_1").delete());
});

test("Live session, LOCK QRIS payments, host approval, and viewer isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();

  // Host Alice uploads personal QRIS
  await assertSucceeds(
    alice.collection("host_qris").doc(ALICE_UID).set({
      hostId: ALICE_UID,
      qrisImageBase64: "data:image/jpeg;base64,AAAA1111BBBB",
      merchantName: "Alice Store",
      paymentNote: "Transfer sesuai nominal",
      defaultPrice: 25000,
      defaultDurationMinutes: 60,
      updatedAt: pastDate(),
    })
  );
  // Bob cannot overwrite Alice's QRIS
  await assertFails(
    bob.collection("host_qris").doc(ALICE_UID).update({ defaultPrice: 1, updatedAt: pastDate(500) })
  );

  // Alice starts LOCK live session
  await assertSucceeds(
    alice.collection("live_sessions").doc("sess_1").set({
      hostId: ALICE_UID,
      hostUniqueId: "LSC-1001",
      hostName: "Alice Stream",
      hostUsername: "alice_live",
      hostPhotoUrl: "",
      hostPremiumActive: false,
      title: "VIP Acoustic Night",
      category: "Musik",
      mode: "LOCK",
      status: "LIVE",
      freeDurationMinutes: 0,
      freeStartedAtEpochMs: Date.now() - 1000,
      lockPrice: 25000,
      lockDurationMinutes: 60,
      qrisImageBase64: "data:image/jpeg;base64,AAAA1111BBBB",
      qrisPaymentInfo: "Transfer Rp25.000",
      viewerCount: 0,
      privateSession: false,
      micEnabled: true,
      cameraFront: true,
      mutedUserIds: [],
      blockedUserIds: [],
      endedByAdmin: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Client aligned query succeeds; unfiltered list fails
  await assertSucceeds(bob.collection("live_sessions").where("status", "==", "LIVE").get());
  await assertFails(bob.collection("live_sessions").get());

  // Bob submits payment request (PENDING)
  await assertSucceeds(
    bob.collection("payment_requests").doc("pay_1").set({
      type: "LIVE_ACCESS",
      userId: BOB_UID,
      username: "bob_viewer",
      userDisplayName: "Bob",
      hostId: ALICE_UID,
      sessionId: "sess_1",
      planId: "",
      planName: "Akses Live LOCK 60 Menit",
      amount: 25000,
      durationMinutes: 60,
      durationDays: 0,
      proofImageBase64: "data:image/jpeg;base64,PROOF123456",
      senderNote: "Sudah transfer BCA",
      status: "PENDING",
      rejectionReason: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Bob CANNOT self-approve his payment or create live_access himself!
  await assertFails(
    bob.collection("payment_requests").doc("pay_1").update({ status: "APPROVED", updatedAt: pastDate(500) })
  );
  await assertFails(
    bob.collection("live_access").doc("sess_1_bob").set({
      sessionId: "sess_1",
      hostId: ALICE_UID,
      viewerId: BOB_UID,
      status: "APPROVED",
      durationMinutes: 60,
      expiresAtEpochMs: Date.now() + 3600000,
      paymentRequestId: "pay_1",
      grantedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Host Alice approves Bob's payment and grants live_access
  await assertSucceeds(
    alice.collection("payment_requests").doc("pay_1").update({ status: "APPROVED", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    alice.collection("live_access").doc("sess_1_bob").set({
      sessionId: "sess_1",
      hostId: ALICE_UID,
      viewerId: BOB_UID,
      status: "APPROVED",
      durationMinutes: 60,
      expiresAtEpochMs: Date.now() + 3600000,
      paymentRequestId: "pay_1",
      grantedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Bob CANNOT approve a PREMIUM payment request (admin only)
  await assertSucceeds(
    bob.collection("payment_requests").doc("pay_prem_1").set({
      type: "PREMIUM",
      userId: BOB_UID,
      username: "bob_viewer",
      userDisplayName: "Bob",
      hostId: "ADMIN",
      sessionId: "",
      planId: "plan_monthly",
      planName: "Premium 30 Hari",
      amount: 49000,
      durationMinutes: 0,
      durationDays: 30,
      proofImageBase64: "data:image/jpeg;base64,PROOF999999",
      senderNote: "Upgrade Premium",
      status: "PENDING",
      rejectionReason: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    alice.collection("payment_requests").doc("pay_prem_1").update({ status: "APPROVED", updatedAt: pastDate(500) })
  );
});

test("Device restrictions, appeals, reports, and notifications security", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // User triggers device restriction
  await assertSucceeds(
    alice.collection("device_restrictions").doc("dev_fp_12345678").set({
      deviceFingerprint: "dev_fp_12345678",
      reason: "Melebihi batas 4 akun",
      status: "RESTRICTED",
      accountCountAtTrigger: 5,
      triggeredByUid: ALICE_UID,
      liftedBy: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  // User cannot lift their own device restriction
  await assertFails(
    alice.collection("device_restrictions").doc("dev_fp_12345678").update({ status: "LIFTED", updatedAt: pastDate(500) })
  );

  // User submits appeal
  await assertSucceeds(
    alice.collection("appeals").doc("appeal_1").set({
      ticketNumber: "LSC-9901",
      userId: ALICE_UID,
      accountIdInput: "LSC-1001",
      usernameInput: "alice_live",
      deviceFingerprint: "dev_fp_12345678",
      reason: "Saya hanya memakai perangkat pribadi untuk keluarga",
      evidenceImageBase64: "",
      status: "PENDING",
      adminNote: "",
      appealType: "BAN_APPEAL",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  // User cannot self-approve appeal
  await assertFails(
    alice.collection("appeals").doc("appeal_1").update({ status: "APPROVED", updatedAt: pastDate(500) })
  );

  // Admin approves appeal and lifts device restriction
  await assertSucceeds(
    realAdmin.collection("appeals").doc("appeal_1").update({ status: "APPROVED", adminNote: "Disetujui", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    realAdmin.collection("device_restrictions").doc("dev_fp_12345678").update({ status: "LIFTED", liftedBy: ADMIN_UID, updatedAt: pastDate(500) })
  );
});

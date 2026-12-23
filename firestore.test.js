const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "admin_super_1";
const SUPER_ADMIN_EMAIL = "sandilason786@gmail.com";
const FARMER_A_UID = "farmer_a_123";
const FARMER_B_UID = "farmer_b_456";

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

function adminCtx() {
  return testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedAdminCtx() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: SUPER_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("farmers").get());
  await assertFails(unauth.collection("tube_wells").get());
  await assertFails(
    unauth.collection("users").doc(FARMER_A_UID).set({
      userId: FARMER_A_UID,
      email: "a@example.com",
      displayName: "Farmer A",
      role: "FARMER",
      accountStatus: "PENDING",
      preferredLanguage: "en",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoof = spoofedAdminCtx();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoof.collection("farmers").doc("farmer_1").set({
      farmerCode: "FRM-001",
      farmerUid: FARMER_A_UID,
      fullName: "Muhammad Ali",
      fatherName: "Abdul Karim",
      phone: "+923001112233",
      village: "Chak 45",
      address: "Main Road",
      category: "LANDOWNER",
      status: "ACTIVE",
      participationStatus: "PARTICIPATING",
      verificationStatus: "VERIFIED",
      createdByUid: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User self-registration enforces FARMER role and blocks privilege escalation", async () => {
  const farmerA = testEnv.authenticatedContext(FARMER_A_UID, { email: "a@village.org", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    farmerA.collection("users").doc(FARMER_A_UID).set({
      userId: FARMER_A_UID,
      email: "a@village.org",
      displayName: "Ali Ahmad",
      role: "FARMER",
      accountStatus: "PENDING",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned SUPER_ADMIN
  await assertFails(
    farmerA.collection("users").doc(FARMER_B_UID).set({
      userId: FARMER_B_UID,
      email: "b@village.org",
      displayName: "Bad Actor",
      role: "SUPER_ADMIN",
      accountStatus: "ACTIVE",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject updating role or accountStatus
  await assertFails(
    farmerA.collection("users").doc(FARMER_A_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Allow updating displayName & preferredLanguage
  await assertSucceeds(
    farmerA.collection("users").doc(FARMER_A_UID).update({
      displayName: "Ali Ahmad Khan",
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Farmer isolation: cross-user reads and unfiltered queries fail", async () => {
  const admin = adminCtx();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    admin.collection("farmers").doc("f_a").set({
      farmerCode: "FRM-101",
      farmerUid: FARMER_A_UID,
      fullName: "Farmer A",
      fatherName: "Father A",
      phone: "03001112233",
      village: "Chak 1",
      address: "Street 1",
      category: "LANDOWNER",
      status: "ACTIVE",
      participationStatus: "PARTICIPATING",
      verificationStatus: "VERIFIED",
      createdByUid: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("farmers").doc("f_b").set({
      farmerCode: "FRM-102",
      farmerUid: FARMER_B_UID,
      fullName: "Farmer B",
      fatherName: "Father B",
      phone: "03004445566",
      village: "Chak 2",
      address: "Street 2",
      category: "TENANT",
      status: "ACTIVE",
      participationStatus: "NON_PARTICIPATING",
      verificationStatus: "PENDING",
      createdByUid: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  const farmerA = testEnv.authenticatedContext(FARMER_A_UID).firestore();
  // Own get and filtered list succeed
  await assertSucceeds(farmerA.collection("farmers").doc("f_a").get());
  await assertSucceeds(farmerA.collection("farmers").where("farmerUid", "==", FARMER_A_UID).get());
  // Cross-user get and unfiltered list fail
  await assertFails(farmerA.collection("farmers").doc("f_b").get());
  await assertFails(farmerA.collection("farmers").get());
});

test("Participation agreement version is immutable and farmer can only accept ISSUED", async () => {
  const admin = adminCtx();
  const farmerA = testEnv.authenticatedContext(FARMER_A_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    admin.collection("participation_agreements").doc("agr_v1").set({
      farmerId: "f_a",
      farmerUid: FARMER_A_UID,
      version: 1,
      contentSnapshot: "Solar tube-well participation terms version 1.",
      status: "ISSUED",
      issuedByUid: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject mutating contentSnapshot
  await assertFails(
    farmerA.collection("participation_agreements").doc("agr_v1").update({
      contentSnapshot: "Tampered terms",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Accept succeeds
  await assertSucceeds(
    farmerA.collection("participation_agreements").doc("agr_v1").update({
      status: "ACCEPTED",
      acceptedByUid: FARMER_A_UID,
      acceptedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Re-modifying after ACCEPTED fails
  await assertFails(
    farmerA.collection("participation_agreements").doc("agr_v1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Receipts, inventory movements, and financial transactions enforce immutability", async () => {
  const admin = adminCtx();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    admin.collection("receipts").doc("rcp_1").set({
      receiptNumber: "AW-2026-0001",
      receiptType: "USHR_CASH",
      farmerId: "f_a",
      farmerUid: FARMER_A_UID,
      farmerName: "Farmer A",
      amountMinor: 500000,
      currency: "PKR",
      qrVerificationCode: "AWIEMS|AW-2026-0001|HASH123",
      status: "ISSUED",
      issuedByUid: SUPER_ADMIN_UID,
      idempotencyKey: "idem-key-123456",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Silent amount edit rejected
  await assertFails(
    admin.collection("receipts").doc("rcp_1").update({
      amountMinor: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reversal allowed
  await assertSucceeds(
    admin.collection("receipts").doc("rcp_1").update({
      status: "REVERSED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete always rejected
  await assertFails(admin.collection("receipts").doc("rcp_1").delete());

  // Inventory movement append-only
  await assertSucceeds(
    admin.collection("inventory_movements").doc("mov_1").set({
      facilityName: "Central Grain Store",
      cropName: "Wheat",
      lotCode: "LOT-2026-W1",
      grade: "A",
      movementType: "RECEIVE",
      quantityDeltaDecimal: "120.50",
      unit: "kg",
      receiptNumber: "AW-2026-0001",
      recordedByUid: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(admin.collection("inventory_movements").doc("mov_1").update({ quantityDeltaDecimal: "50.00" }));

  // Financial transaction append-only & integer minor units
  await assertSucceeds(
    admin.collection("financial_transactions").doc("fin_1").set({
      debitAccount: "CASH_RESTRICTED_USHR",
      creditAccount: "USHR_INCOME",
      fundCategory: "USHR_CASH",
      restricted: true,
      amountMinor: 500000,
      currency: "PKR",
      description: "Ushr cash collection",
      idempotencyKey: "fin-idem-123456",
      recordedByUid: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(admin.collection("financial_transactions").doc("fin_1").delete());
});

test("Shadow update / ghost field and @DocumentId `id` key rejected", async () => {
  const admin = adminCtx();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    admin.collection("tube_wells").doc("tw_1").set({
      id: "tw_1",
      name: "Solar Well 1",
      village: "Chak 45",
      solarCapacityKw: 15,
      status: "ACTIVE",
      commercialRateMinorPerHour: 120000,
      currency: "PKR",
      createdAt: now,
      updatedAt: now,
    })
  );
});

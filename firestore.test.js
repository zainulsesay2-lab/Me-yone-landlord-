const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "zainulsesay2@gmail.com";
const TENANT_UID = "tenant_001";
const LANDLORD_UID = "landlord_001";
const OTHER_TENANT_UID = "tenant_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
}

function spoofedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_999", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
}

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: true })
    .firestore();
}

async function seedUser(uid, role, status = "ACTIVE", phone = "+23276111222") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = nowMinus(10000);
    await ctx.firestore().collection("users").doc(uid).set({
      userId: uid,
      email: `${uid}@example.com`,
      fullName: `User ${uid}`,
      phone,
      city: "Freetown",
      role,
      accountStatus: status,
      createdAt: t,
      updatedAt: t,
    });
  });
}

async function seedApprovedProperty(propId = "prop_1", landlordId = LANDLORD_UID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = nowMinus(10000);
    await ctx.firestore().collection("properties").doc(propId).set({
      landlordId,
      landlordName: "Landlord One",
      title: "Hill Station Executive Villa",
      description: "Spacious three bedroom villa with shaded veranda and garden.",
      category: "HOUSE",
      bedrooms: 3,
      bathrooms: 2,
      address: "12 Hill Station Road",
      location: "Hill Station, Freetown",
      monthlyRentSle: 1000,
      imageKeys: ["hillstation"],
      availabilityStatus: "AVAILABLE",
      approvalStatus: "APPROVED",
      createdAt: t,
      updatedAt: t,
    });
  });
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write protected collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("properties").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauth.collection("users").doc(TENANT_UID).get());
  await assertFails(unauth.collection("payment_records").get());
});

test("Onboarding blocks self-assigned ADMIN role; allows TENANT and LANDLORD", async () => {
  const t = nowMinus();
  await assertFails(
    userDb(TENANT_UID).collection("users").doc(TENANT_UID).set({
      userId: TENANT_UID,
      email: "t@example.com",
      fullName: "Fake Admin",
      phone: "+23276111222",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    userDb(TENANT_UID).collection("users").doc(TENANT_UID).set({
      userId: TENANT_UID,
      email: "t@example.com",
      fullName: "Real Tenant",
      phone: "+23276111222",
      city: "Freetown",
      role: "TENANT",
      accountStatus: "ACTIVE",
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("PII protection: tenants/landlords cannot list users or read each other's phone; Admin can", async () => {
  await seedUser(TENANT_UID, "TENANT", "ACTIVE", "+23276000111");
  await seedUser(LANDLORD_UID, "LANDLORD", "ACTIVE", "+23276000222");

  await assertFails(userDb(TENANT_UID).collection("users").doc(LANDLORD_UID).get());
  await assertFails(userDb(TENANT_UID).collection("users").get());
  await assertFails(userDb(LANDLORD_UID).collection("users").get());

  // Unverified spoofed admin email MUST be denied
  await assertFails(spoofedAdminDb().collection("users").get());
  // Verified admin email CAN read all users & phone numbers
  await assertSucceeds(adminDb().collection("users").get());
  await assertSucceeds(adminDb().collection("users").doc(LANDLORD_UID).get());
});

test("Property workflow: landlord creates PENDING, cannot self-approve; tenant lists APPROVED only", async () => {
  await seedUser(TENANT_UID, "TENANT");
  await seedUser(LANDLORD_UID, "LANDLORD");
  const t = nowMinus();

  // Self-approved creation blocked
  await assertFails(
    userDb(LANDLORD_UID).collection("properties").doc("prop_bad").set({
      landlordId: LANDLORD_UID,
      landlordName: "Landlord One",
      title: "Bad Listing",
      description: "Trying to bypass approval workflow.",
      category: "HOUSE",
      bedrooms: 2,
      bathrooms: 1,
      address: "4 Lumley Road",
      location: "Lumley, Freetown",
      monthlyRentSle: 1500,
      imageKeys: ["lumley"],
      availabilityStatus: "AVAILABLE",
      approvalStatus: "APPROVED",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Invalid paymentFrequency blocked
  await assertFails(
    userDb(LANDLORD_UID).collection("properties").doc("prop_bad_freq").set({
      landlordId: LANDLORD_UID,
      landlordName: "Landlord One",
      title: "Lumley Bad Period",
      description: "Trying to submit an unsupported rent billing period.",
      category: "APARTMENT",
      bedrooms: 2,
      bathrooms: 2,
      address: "4 Lumley Road",
      location: "Lumley, Freetown",
      monthlyRentSle: 1500,
      paymentFrequency: "BIENNIAL",
      imageKeys: ["lumley"],
      availabilityStatus: "AVAILABLE",
      approvalStatus: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid PENDING creation with paymentFrequency succeeds
  await assertSucceeds(
    userDb(LANDLORD_UID).collection("properties").doc("prop_ok").set({
      landlordId: LANDLORD_UID,
      landlordName: "Landlord One",
      title: "Lumley Coastal Flat",
      description: "Modern coastal two bedroom apartment near the beach.",
      category: "APARTMENT",
      bedrooms: 2,
      bathrooms: 2,
      address: "4 Lumley Road",
      location: "Lumley, Freetown",
      monthlyRentSle: 1500,
      paymentFrequency: "ANNUAL",
      imageKeys: ["lumley"],
      availabilityStatus: "AVAILABLE",
      approvalStatus: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Landlord cannot self-approve on update
  await assertFails(
    userDb(LANDLORD_UID).collection("properties").doc("prop_ok").update({
      approvalStatus: "APPROVED",
      updatedAt: nowMinus(500),
    })
  );

  // Admin approves
  await assertSucceeds(
    adminDb().collection("properties").doc("prop_ok").update({
      approvalStatus: "APPROVED",
      updatedAt: nowMinus(500),
    })
  );

  // Tenant filtered query succeeds; unfiltered fails
  await assertSucceeds(
    userDb(TENANT_UID).collection("properties").where("approvalStatus", "==", "APPROVED").get()
  );
  await assertFails(userDb(TENANT_UID).collection("properties").get());
});

test("Offline payment & 10% commission strictly enforced by rules", async () => {
  await seedUser(TENANT_UID, "TENANT");
  await seedUser(LANDLORD_UID, "LANDLORD");
  await seedApprovedProperty("prop_1", LANDLORD_UID);
  const t = nowMinus();

  // Landlord records SLE 1,000 offline payment (PENDING, 0 commission)
  await assertSucceeds(
    userDb(LANDLORD_UID).collection("payment_records").doc("pay_1").set({
      propertyId: "prop_1",
      propertyTitle: "Hill Station Executive Villa",
      tenantId: TENANT_UID,
      tenantName: "User tenant_001",
      landlordId: LANDLORD_UID,
      landlordName: "User landlord_001",
      amountSle: 1000,
      currency: "SLE",
      paymentMethod: "CASH",
      paymentPeriod: "January 2027",
      paymentDate: "2027-01-05",
      reference: "REC-001",
      verificationStatus: "PENDING_VERIFICATION",
      commissionAmountSle: 0,
      landlordNetAmountSle: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Landlord cannot verify own payment
  await assertFails(
    userDb(LANDLORD_UID).collection("payment_records").doc("pay_1").update({
      verificationStatus: "VERIFIED",
      commissionAmountSle: 100,
      landlordNetAmountSle: 900,
      verifiedByUid: LANDLORD_UID,
      updatedAt: nowMinus(500),
    })
  );

  // Admin tampered 5% commission MUST fail
  await assertFails(
    adminDb().collection("payment_records").doc("pay_1").update({
      verificationStatus: "VERIFIED",
      commissionAmountSle: 50,
      landlordNetAmountSle: 950,
      verifiedByUid: ADMIN_UID,
      updatedAt: nowMinus(500),
    })
  );

  // Admin exact 10% commission (100 commission, 900 net) succeeds
  await assertSucceeds(
    adminDb().collection("payment_records").doc("pay_1").update({
      verificationStatus: "VERIFIED",
      commissionAmountSle: 100,
      landlordNetAmountSle: 900,
      adminNote: "Receipt confirmed.",
      verifiedByUid: ADMIN_UID,
      updatedAt: nowMinus(500),
    })
  );

  // Immutable commission ledger entry
  await assertSucceeds(
    adminDb().collection("commission_records").doc("pay_1").set({
      paymentId: "pay_1",
      propertyId: "prop_1",
      propertyTitle: "Hill Station Executive Villa",
      landlordId: LANDLORD_UID,
      landlordName: "User landlord_001",
      tenantId: TENANT_UID,
      verifiedRentSle: 1000,
      commissionRatePercent: 10,
      commissionAmountSle: 100,
      landlordNetAmountSle: 900,
      recordedByUid: ADMIN_UID,
      note: "Verified 10% fee.",
      createdAt: nowMinus(500),
    })
  );
  await assertFails(adminDb().collection("commission_records").doc("pay_1").update({ commissionAmountSle: 0 }));
  await assertFails(adminDb().collection("commission_records").doc("pay_1").delete());
});

test("Strict communication isolation: NO Tenant <-> Landlord direct messaging", async () => {
  await seedUser(TENANT_UID, "TENANT");
  await seedUser(LANDLORD_UID, "LANDLORD");
  await seedUser(OTHER_TENANT_UID, "TENANT");
  const t = nowMinus();

  // Tenant creates deterministic Tenant <-> Admin channel
  const tenantConvId = `tenant_${TENANT_UID}`;
  await assertSucceeds(
    userDb(TENANT_UID).collection("conversations").doc(tenantConvId).set({
      participantId: TENANT_UID,
      participantName: "Tenant One",
      participantRole: "TENANT",
      channelType: "TENANT_ADMIN",
      lastMessage: "Hello Admin",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    userDb(TENANT_UID).collection("conversations").doc(tenantConvId).collection("messages").doc("m1").set({
      participantId: TENANT_UID,
      channelType: "TENANT_ADMIN",
      senderId: TENANT_UID,
      senderName: "Tenant One",
      senderRole: "TENANT",
      body: "Can I view the Hill Station house?",
      createdAt: t,
    })
  );

  // Landlord CANNOT read or write Tenant's conversation or messages
  await assertFails(userDb(LANDLORD_UID).collection("conversations").doc(tenantConvId).get());
  await assertFails(
    userDb(LANDLORD_UID).collection("conversations").doc(tenantConvId).collection("messages").doc("m2").set({
      participantId: TENANT_UID,
      channelType: "TENANT_ADMIN",
      senderId: LANDLORD_UID,
      senderName: "Landlord",
      senderRole: "LANDLORD",
      body: "Direct message attempt",
      createdAt: t,
    })
  );

  // Tenant CANNOT impersonate a LANDLORD_ADMIN thread
  await assertFails(
    userDb(TENANT_UID).collection("conversations").doc(`landlord_${TENANT_UID}`).set({
      participantId: TENANT_UID,
      participantName: "Tenant One",
      participantRole: "LANDLORD",
      channelType: "LANDLORD_ADMIN",
      lastMessage: "Spoof",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Admin CAN read and reply inside Tenant's conversation
  await assertSucceeds(adminDb().collection("conversations").doc(tenantConvId).get());
  await assertSucceeds(
    adminDb().collection("conversations").doc(tenantConvId).collection("messages").doc("m3").set({
      participantId: TENANT_UID,
      channelType: "TENANT_ADMIN",
      senderId: ADMIN_UID,
      senderName: "Administration",
      senderRole: "ADMIN",
      body: "We have coordinated your viewing with the landlord.",
      createdAt: nowMinus(500),
    })
  );
});

test("Suspended users are blocked from protected writes", async () => {
  await seedUser(LANDLORD_UID, "LANDLORD", "SUSPENDED");
  await assertFails(
    userDb(LANDLORD_UID).collection("properties").doc("prop_susp").set({
      landlordId: LANDLORD_UID,
      landlordName: "Suspended Landlord",
      title: "Should Fail",
      description: "Suspended landlords cannot list properties.",
      category: "HOUSE",
      bedrooms: 2,
      bathrooms: 1,
      address: "10 Bo Road",
      location: "Bo",
      monthlyRentSle: 800,
      imageKeys: ["hillstation"],
      availabilityStatus: "AVAILABLE",
      approvalStatus: "PENDING",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );
});

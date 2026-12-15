const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_123";
const MERCHANT_UID = "merchant_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "mohammedmoawiaa@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "مستخدم الخرطوم",
    roleMode: "customer",
    district: "khartoum_riyadh",
    notificationsEnabled: true,
    locationEnabled: false,
    quietHoursStart: 22,
    quietHoursEnd: 8,
    maxDailyAlerts: 3,
    alertsReceivedToday: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validStorePayload(ownerId) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId,
    name: "سوبرماركت النيل",
    category: "supermarket",
    city: "khartoum",
    district: "الرياض",
    addressNote: "شارع المشتل جوار المخبز",
    workingHours: "8:00 ص - 11:00 م",
    contactPhone: "0912345678",
    latitude: 15.5685,
    longitude: 32.5758,
    geofenceRadiusMeters: 250,
    approvalStatus: "pending",
    subscriptionTier: "starter",
    subscriptionStatus: "trial",
    notificationsSentCount: 0,
    notificationsOpenedCount: 0,
    couponRedemptionsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validCampaignPayload(storeId, ownerId) {
  const now = new Date(Date.now() - 2000);
  return {
    storeId,
    storeName: "سوبرماركت النيل",
    ownerId,
    category: "supermarket",
    city: "khartoum",
    title: "خصم ترحيبي 15%",
    welcomeMessage: "أهلاً بك بالقرب من سوبرماركت النيل",
    offerDetails: "احصل على خصم 15% على المشتريات اليومية",
    couponCode: "NILE15",
    terms: "يسري داخل الفرع اليوم",
    durationDays: 14,
    campaignStatus: "pending_review",
    sentCount: 0,
    openCount: 0,
    redeemCount: 0,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("stores").where("approvalStatus", "==", "approved").get());
  await assertFails(unauthDb.collection("campaigns").where("campaignStatus", "==", "active").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).set(validUserPayload(CUSTOMER_UID)));
});

test("User profile & private redemptions enforce strict ownership", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();

  await assertSucceeds(customerDb.collection("users").doc(CUSTOMER_UID).set(validUserPayload(CUSTOMER_UID)));
  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).update({
      notificationsEnabled: false,
      maxDailyAlerts: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write must fail (PII & privacy isolation)
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("redemptions").get());

  // Customer private redemption creation succeeds, merchant cannot read it
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).collection("redemptions").doc("camp_1").set({
      userId: CUSTOMER_UID,
      storeId: "store_1",
      storeName: "سوبرماركت النيل",
      campaignId: "camp_1",
      couponCode: "NILE15",
      offerTitle: "خصم ترحيبي",
      redemptionStatus: "notified",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("redemptions").doc("camp_1").get());
});

test("Merchant cannot self-approve store or self-activate subscription; verified admin can", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();

  await assertSucceeds(merchantDb.collection("stores").doc("store_1").set(validStorePayload(MERCHANT_UID)));

  // Merchant cannot self-approve
  await assertFails(
    merchantDb.collection("stores").doc("store_1").update({
      approvalStatus: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Merchant cannot self-activate subscription
  await assertFails(
    merchantDb.collection("stores").doc("store_1").update({
      subscriptionStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified email admin must fail
  await assertFails(
    spoofedAdminDb.collection("stores").doc("store_1").update({
      approvalStatus: "approved",
      subscriptionStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Merchant submits manual payment reference
  await assertSucceeds(
    merchantDb.collection("stores").doc("store_1").update({
      subscriptionTier: "business",
      paymentRef: "INV-2026-01",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin approves store and activates subscription
  await assertSucceeds(
    adminDb.collection("stores").doc("store_1").update({
      approvalStatus: "approved",
      subscriptionTier: "business",
      subscriptionStatus: "active",
      adminNote: "تم التحقق من التحويل",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Campaign creation enforces store ownership and prevents shadow fields or self-approval", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(merchantDb.collection("stores").doc("store_1").set(validStorePayload(MERCHANT_UID)));
  await assertSucceeds(
    adminDb.collection("stores").doc("store_1").update({
      approvalStatus: "approved",
      subscriptionStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer cannot create campaign for merchant's store
  await assertFails(customerDb.collection("campaigns").doc("camp_bad").set(validCampaignPayload("store_1", CUSTOMER_UID)));

  // Shadow field ("id") must fail
  await assertFails(
    merchantDb.collection("campaigns").doc("camp_shadow").set({
      ...validCampaignPayload("store_1", MERCHANT_UID),
      id: "camp_shadow",
    })
  );

  // Valid campaign create succeeds
  await assertSucceeds(merchantDb.collection("campaigns").doc("camp_1").set(validCampaignPayload("store_1", MERCHANT_UID)));

  // Merchant cannot self-approve pending campaign
  await assertFails(
    merchantDb.collection("campaigns").doc("camp_1").update({
      campaignStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin publishes campaign
  await assertSucceeds(
    adminDb.collection("campaigns").doc("camp_1").update({
      campaignStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer queries match Kotlin repository queries; unfiltered query fails
  await assertSucceeds(customerDb.collection("stores").where("approvalStatus", "==", "approved").get());
  await assertSucceeds(customerDb.collection("campaigns").where("campaignStatus", "==", "active").get());
  await assertFails(customerDb.collection("stores").get());
  await assertFails(customerDb.collection("campaigns").get());
});

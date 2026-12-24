const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_A = "cust_alice_1";
const CUSTOMER_B = "cust_bob_2";
const TECH_UID = "tech_raju_3";
const ADMIN_UID = "admin_sakib_4";
const ADMIN_EMAIL = "sakibnwd786@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserPayload(uid, role = "customer") {
  const ts = pastTime(10000);
  return {
    userId: uid,
    displayName: "Amit Kumar",
    email: "amit@example.com",
    mobile: "9876543210",
    address: "Station Road, Nawada, Bihar",
    landmark: "Near Sadar Hospital",
    preferredLanguage: "en",
    role,
    demoRecord: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBookingPayload(customerId, overrides = {}) {
  const ts = pastTime(10000);
  return {
    bookingNumber: "FF-2026-001",
    customerId,
    customerName: "Amit Kumar",
    customerMobile: "9876543210",
    address: "Station Road, Nawada, Bihar",
    landmark: "Near Gandhi Chowk",
    serviceId: "ac_service",
    serviceNameEn: "AC Installation, Repair & Maintenance",
    serviceNameHi: "एसी इंस्टॉलेशन, रिपेयर और सर्विस",
    preferredDate: "2026-12-20",
    preferredTime: "10:00 AM - 12:00 PM",
    problemDescription: "AC cooling is very low and water dripping indoors.",
    photoNotes: ["Photo 1: Indoor unit leak"],
    status: "Pending",
    technicianUserId: "",
    technicianId: "",
    technicianName: "",
    technicianMobile: "",
    checklistItems: [],
    beforeAfterNotes: "",
    materialsUsed: "",
    materialCharges: 0,
    labourCharges: 0,
    otherCharges: 0,
    technicianRemarks: "",
    customerSignatureName: "",
    estimatedTotal: 499,
    adminVerified: false,
    demoRecord: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("services").get());
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_A).set(validUserPayload(CUSTOMER_A)));
});

test("Email spoofing test: unverified admin email is rejected for admin-only operations", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const ts = pastTime(5000);
  await assertFails(
    spoofDb.collection("expenses").doc("exp_1").set({
      title: "Fake expense",
      category: "Tools",
      amount: 500,
      expenseDate: "2026-12-17",
      notes: "",
      demoRecord: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User profile: customer can create own profile as customer, cannot self-escalate role, cannot read others", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(CUSTOMER_A).set(validUserPayload(CUSTOMER_A, "customer")));
  await assertFails(bobDb.collection("users").doc(CUSTOMER_B).set(validUserPayload(CUSTOMER_B, "admin")));
  await assertFails(bobDb.collection("users").doc(CUSTOMER_A).get());
  await assertFails(aliceDb.collection("users").doc(CUSTOMER_A).update({ role: "admin", updatedAt: pastTime(1000) }));
});

test("Booking lifecycle: customer create -> admin approve & assign -> technician checklist -> admin verify & invoice & payment", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Customer creates Pending booking
  await assertSucceeds(aliceDb.collection("bookings").doc("bk_1").set(validBookingPayload(CUSTOMER_A)));

  // Customer cannot self-approve
  await assertFails(
    aliceDb.collection("bookings").doc("bk_1").set(validBookingPayload(CUSTOMER_A, { status: "Approved" }))
  );

  // Customer cannot query all bookings unfiltered; filtered query succeeds
  await assertFails(aliceDb.collection("bookings").get());
  await assertSucceeds(aliceDb.collection("bookings").where("customerId", "==", CUSTOMER_A).get());

  // Cross-user read denied
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();
  await assertFails(bobDb.collection("bookings").doc("bk_1").get());

  // Admin approves & assigns technician
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "Assigned",
      technicianUserId: TECH_UID,
      technicianId: "tech_doc_1",
      technicianName: "Raju Sharma",
      technicianMobile: "9123456789",
      updatedAt: pastTime(2000),
    })
  );

  // Technician queries assigned jobs
  await assertSucceeds(techDb.collection("bookings").where("technicianUserId", "==", TECH_UID).get());

  // Technician updates status, checklist, materials, charges, signature
  await assertSucceeds(
    techDb.collection("bookings").doc("bk_1").update({
      status: "Completed",
      checklistItems: ["Gas Pressure Checked: OK", "Indoor Filter Cleaned: OK"],
      beforeAfterNotes: "Before: Dust choked coil | After: Clean & 18C cooling",
      materialsUsed: "Capacitor 45uF",
      materialCharges: 350,
      labourCharges: 500,
      otherCharges: 0,
      technicianRemarks: "Cooling restored properly.",
      customerSignatureName: "Amit Kumar (Confirmed)",
      estimatedTotal: 850,
      updatedAt: pastTime(1000),
    })
  );

  // Admin verifies completion
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "Verified",
      adminVerified: true,
      updatedAt: pastTime(500),
    })
  );

  // Terminal state lock: technician cannot modify after Admin verifies
  await assertFails(
    techDb.collection("bookings").doc("bk_1").update({
      labourCharges: 2000,
      updatedAt: pastTime(100),
    })
  );

  // Admin generates invoice & records verified payment; customer can read own invoice
  const ts = pastTime(500);
  await assertSucceeds(
    adminDb.collection("invoices").doc("inv_1").set({
      invoiceNumber: "INV-FF-2026-001",
      bookingId: "bk_1",
      customerId: CUSTOMER_A,
      customerName: "Amit Kumar",
      customerMobile: "9876543210",
      customerAddress: "Station Road, Nawada, Bihar",
      serviceName: "AC Installation, Repair & Maintenance",
      technicianUserId: TECH_UID,
      technicianName: "Raju Sharma",
      labourCharges: 500,
      materialCharges: 350,
      otherCharges: 0,
      totalAmount: 850,
      amountReceived: 0,
      pendingAmount: 850,
      paymentMethod: "Pending",
      paymentStatus: "Unpaid",
      invoiceDate: "2026-12-17",
      demoRecord: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("invoices").where("customerId", "==", CUSTOMER_A).get());
  await assertFails(bobDb.collection("invoices").doc("inv_1").get());
  await assertFails(
    aliceDb.collection("invoices").doc("inv_1").update({ paymentStatus: "Paid", updatedAt: pastTime(100) })
  );

  // Admin records verified UPI payment
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").set({
      invoiceId: "inv_1",
      bookingId: "bk_1",
      customerId: CUSTOMER_A,
      customerName: "Amit Kumar",
      amount: 850,
      paymentMethod: "UPI",
      referenceNumber: "UPI43219876",
      verifiedByAdmin: true,
      paymentDate: "2026-12-17",
      notes: "Verified in bank app",
      demoRecord: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shadow update & ID poisoning rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  await assertFails(
    aliceDb.collection("bookings").doc("bk_shadow").set({
      ...validBookingPayload(CUSTOMER_A),
      id: "bk_shadow",
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("bk_ghost").set({
      ...validBookingPayload(CUSTOMER_A),
      ghostAdminFlag: true,
    })
  );
});

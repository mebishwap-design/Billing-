const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function sampleTenantPayload(ts = pastDate()) {
  return {
    businessName: "Spice Hub",
    businessType: "RESTAURANT",
    plan: "PRO",
    status: "ACTIVE",
    renewalDate: "2027-06-30",
    ownerName: "Vikram Sharma",
    address: "14 MG Road, Bengaluru",
    phone: "+91 98450 22190",
    gstin: "27AABCS1429B1Z5",
    fssaiNumber: "11223344001122",
    drugLicense: "",
    upiId: "spicehub@upi",
    defaultGstPercent: 5.0,
    taxInclusive: false,
    thermalWidthMm: 80,
    kotStations: ["Main Kitchen", "Tandoor", "Bar / Drinks"],
    featureKotPrinting: true,
    featureSplitPayments: true,
    featureStaffAccess: true,
    featureWhatsappBills: true,
    featureOfflineSync: true,
    hasCompletedOfflineSyncTest: false,
    createdAtMs: Date.now() - 10000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleInvoicePayload(ts = pastDate()) {
  return {
    invoiceNumber: "RST-2612-001",
    tenantId: "tenant_spice_hub",
    mode: "RESTAURANT",
    timestampMs: Date.now() - 10000,
    orderMeta: "Dine-In · T2",
    customerOrRef: "Walk-in Customer",
    items: [
      {
        name: "Paneer Butter Masala",
        sku: "R101",
        qty: 1,
        unitLabel: "Plate",
        unitPrice: 290.0,
        discountAmount: 0.0,
        gstPercent: 5.0,
        lineTotal: 290.0,
        modifiers: ["Less Spicy"],
        batchNumber: "",
        expiryDate: "",
        isScheduleH: false,
      },
    ],
    subtotal: 290.0,
    totalDiscount: 0.0,
    cgstAmount: 7.25,
    sgstAmount: 7.25,
    roundOff: -0.5,
    grandTotal: 304.0,
    paymentMethod: "UPI",
    paymentSplits: [{ method: "UPI", amount: 304.0 }],
    syncStatus: "SYNCED",
    printed: false,
    voided: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleCatalogPayload(ts = pastDate()) {
  return {
    tenantId: "tenant_spice_hub",
    mode: "RESTAURANT",
    sku: "R101",
    name: "Paneer Butter Masala",
    category: "Main Course",
    price: 290.0,
    gstPercent: 5.0,
    stockUnits: 42.0,
    available: true,
    veg: true,
    modifiers: ["Less Spicy", "Extra Butter"],
    kotStation: "Main Kitchen",
    genericSalt: "",
    hsnCode: "",
    purchasePrice: 0.0,
    manufacturer: "",
    batchNumber: "",
    expiryDate: "",
    tabletsPerStrip: 10,
    scheduleH: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleStaffPayload(ts = pastDate()) {
  return {
    tenantId: "tenant_spice_hub",
    businessType: "RESTAURANT",
    businessName: "Spice Hub",
    name: "Vikram Sharma",
    emailOrPhone: "spice_owner",
    pin: "1234",
    roleLabel: "owner",
    active: true,
    createBill: true,
    sendKot: true,
    applyDiscount: true,
    voidBill: true,
    manageCatalog: true,
    viewReports: true,
    manageStaff: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleTablePayload(ts = pastDate()) {
  return {
    tenantId: "tenant_spice_hub",
    label: "T1",
    seats: 4,
    status: "AVAILABLE",
    kotCount: 0,
    activeItems: [],
    activeTotal: 0.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function samplePrinterPayload(ts = pastDate()) {
  return {
    tenantId: "tenant_spice_hub",
    name: "Kitchen KOT Printer",
    role: "KOT",
    connectionType: "NETWORK_TCP",
    ipAddress: "192.168.1.100",
    port: 9100,
    bluetoothName: "",
    bluetoothMac: "",
    paperWidthMm: 80,
    autoPrint: true,
    enabled: true,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any workspace collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tenants").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tenants").doc("t1").set(sampleTenantPayload())
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("tenants").doc("tenant_spice_hub").set(sampleTenantPayload());
    await db.collection("users").doc(ALICE_UID).collection("invoices").doc("RST-2612-001").set(sampleInvoicePayload());
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tenants").doc("tenant_spice_hub").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tenants").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tenants").doc("tenant_spice_hub").update({
      status: "SUSPENDED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("invoices").doc("RST-2612-001").delete());
});

test("User workspace profile: valid create/update, rejects list, ghost field, and spoofed userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Operator",
      email: "alice@example.com",
      workspaceSeeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workspaceSeeded: true,
      updatedAt: pastDate(1000),
    })
  );

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Ghost field rejected on create
  await assertFails(
    aliceDb.collection("users").doc("other").set({
      userId: "other",
      workspaceSeeded: true,
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workspaceSeeded: false,
      updatedAt: futureDate(),
    })
  );
});

test("Tenants: CRUD, remote suspend/activate, feature flags, and immutability checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("tenants").doc("tenant_spice_hub");

  await assertSucceeds(ref.set(sampleTenantPayload()));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tenants").get());

  // Remote suspend & feature flag toggle
  await assertSucceeds(
    ref.update({
      status: "SUSPENDED",
      featureKotPrinting: false,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable businessType cannot change
  await assertFails(
    ref.update({
      businessType: "PHARMACY",
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    ref.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Extra ghost field or @DocumentId "id" rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tenants").doc("tenant_bad").set({
      ...sampleTenantPayload(),
      id: "tenant_bad",
    })
  );
});

test("Staff, Catalog, Tables, Printers: valid create/update and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const root = aliceDb.collection("users").doc(ALICE_UID);

  // Staff
  const staffRef = root.collection("staff").doc("staff_rest_owner");
  await assertSucceeds(staffRef.set(sampleStaffPayload()));
  await assertSucceeds(staffRef.update({ active: false, updatedAt: pastDate(1000) }));
  await assertFails(staffRef.update({ tenantId: "other_tenant", updatedAt: pastDate(500) }));

  // Catalog
  const catRef = root.collection("catalog").doc("rest_01");
  await assertSucceeds(catRef.set(sampleCatalogPayload()));
  await assertSucceeds(catRef.update({ stockUnits: 35.0, available: false, updatedAt: pastDate(1000) }));
  await assertFails(catRef.update({ price: -10.0, updatedAt: pastDate(500) }));

  // Tables
  const tableRef = root.collection("tables").doc("T1");
  await assertSucceeds(tableRef.set(sampleTablePayload()));
  await assertSucceeds(
    tableRef.update({
      status: "OCCUPIED",
      kotCount: 1,
      activeItems: [{ lineId: "l1", itemId: "rest_01", quantity: 2, selectedUnit: "STRIP", selectedModifiers: ["Less Spicy"], discountValue: 0, discountType: "PERCENT" }],
      activeTotal: 580.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(tableRef.update({ status: "INVALID_STATE", updatedAt: pastDate(500) }));

  // Printers
  const prtRef = root.collection("printers").doc("prt_kot_spice");
  await assertSucceeds(prtRef.set(samplePrinterPayload()));
  await assertSucceeds(prtRef.update({ enabled: false, port: 9101, updatedAt: pastDate(1000) }));
  await assertFails(prtRef.update({ port: 99999, updatedAt: pastDate(500) }));

  // All empty/non-empty list queries succeed for owner
  await assertSucceeds(root.collection("staff").get());
  await assertSucceeds(root.collection("catalog").get());
  await assertSucceeds(root.collection("tables").get());
  await assertSucceeds(root.collection("printers").get());
});

test("Invoices: valid create, status-only update, rejects amount tampering and invalid IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("RST-2612-001");

  await assertSucceeds(invRef.set(sampleInvoicePayload()));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get());

  // Allowed updates: syncStatus, printed, voided
  await assertSucceeds(invRef.update({ syncStatus: "SYNCED", printed: true, updatedAt: pastDate(1000) }));
  await assertSucceeds(invRef.update({ voided: true, updatedAt: pastDate(800) }));

  // Disallowed: tampering with grandTotal on existing invoice
  await assertFails(invRef.update({ grandTotal: 1.0, updatedAt: pastDate(500) }));

  // Invalid document ID with spaces/special chars
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("bad id!@#").set(sampleInvoicePayload())
  );
});

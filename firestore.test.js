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

function buildValidPartPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Tela OLED iPhone 13",
    category: "DISPLAY",
    brand: "Apple",
    compatibleModel: "iPhone 13 (A2633)",
    sku: "APL-13-OLED",
    quality: "OLED Original",
    location: "Gaveta A2",
    quantity: 5,
    minStock: 2,
    costPrice: 320.5,
    salePrice: 590.0,
    notes: "Peça testada na bancada",
    photoBase64: "",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function buildValidMovementPayload(uid, partId, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    partId,
    partName: "Tela OLED iPhone 13",
    partSku: "APL-13-OLED",
    type: "OUT",
    quantityDelta: -1,
    previousQuantity: 5,
    newQuantity: 4,
    reason: "OS #1042 - Troca de tela",
    createdAt: past,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write parts or movements", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/parts`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/parts`)
      .doc("part_1")
      .set(buildValidPartPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/movements`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/movements`)
      .doc("mov_1")
      .set(buildValidMovementPayload(ALICE_UID, "part_1"))
  );
});

test("Authenticated owner: valid CellPart create, list, partial update, edit, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const partRef = aliceDb.collection("users").doc(ALICE_UID).collection("parts").doc("part_1");

  // Create part (no `id` field in payload, matches @DocumentId)
  await assertSucceeds(partRef.set(buildValidPartPayload(ALICE_UID)));

  // List subcollection (matches repository observeParts query)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parts").get()
  );

  // Quick stock adjustment (quantity + updatedAt only)
  await assertSucceeds(
    partRef.update({
      quantity: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full edit update (preserving immutable createdAt & userId)
  await assertSucceeds(
    partRef.update({
      name: "Tela OLED iPhone 13 Pro",
      category: "DISPLAY",
      brand: "Apple",
      compatibleModel: "iPhone 13 Pro",
      sku: "APL-13P-OLED",
      quality: "OLED",
      location: "Gaveta A3",
      quantity: 6,
      minStock: 3,
      costPrice: 350.0,
      salePrice: 650.0,
      notes: "Atualizado",
      photoBase64: "dGVzdF9waG90bw==",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(partRef.delete());
});

test("Authenticated owner: rejects ghost fields, @DocumentId 'id', negative stock, invalid category, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const partsCol = aliceDb.collection("users").doc(ALICE_UID).collection("parts");

  // Ghost field / @DocumentId `id` field rejected
  await assertFails(
    partsCol.doc("part_ghost").set(buildValidPartPayload(ALICE_UID, { id: "part_ghost" }))
  );
  await assertFails(
    partsCol.doc("part_extra").set(buildValidPartPayload(ALICE_UID, { isVerified: true }))
  );

  // Negative quantity rejected
  await assertFails(
    partsCol.doc("part_neg").set(buildValidPartPayload(ALICE_UID, { quantity: -1 }))
  );

  // Invalid category enum rejected
  await assertFails(
    partsCol.doc("part_cat").set(buildValidPartPayload(ALICE_UID, { category: "UNKNOWN_PART" }))
  );

  // Future timestamp rejected
  await assertFails(
    partsCol
      .doc("part_future")
      .set(buildValidPartPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Oversized photoBase64 rejected
  await assertFails(
    partsCol
      .doc("part_huge_photo")
      .set(buildValidPartPayload(ALICE_UID, { photoBase64: "a".repeat(180001) }))
  );

  // Valid part for update checks
  await assertSucceeds(partsCol.doc("part_valid").set(buildValidPartPayload(ALICE_UID)));

  // Immutable createdAt mutation rejected
  await assertFails(
    partsCol.doc("part_valid").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Immutable userId mutation rejected
  await assertFails(
    partsCol.doc("part_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's parts or movements", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection(`users/${ALICE_UID}/parts`)
      .doc("alice_part")
      .set(buildValidPartPayload(ALICE_UID));
    await db
      .collection(`users/${ALICE_UID}/movements`)
      .doc("alice_mov")
      .set(buildValidMovementPayload(ALICE_UID, "alice_part"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/parts`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/parts`).doc("alice_part").get());
  await assertFails(
    bobDb
      .collection(`users/${ALICE_UID}/parts`)
      .doc("alice_part")
      .update({ quantity: 0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/parts`).doc("alice_part").delete());
  await assertFails(
    bobDb
      .collection(`users/${ALICE_UID}/parts`)
      .doc("bob_inject")
      .set(buildValidPartPayload(BOB_UID))
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/movements`).get());
});

test("StockMovement: atomic batch with part update succeeds, orphan movement fails, update is forbidden", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const partRef = aliceDb.collection("users").doc(ALICE_UID).collection("parts").doc("part_1");
  const movRef = aliceDb.collection("users").doc(ALICE_UID).collection("movements").doc("mov_1");

  // Orphan movement referencing non-existent part must fail
  await assertFails(movRef.set(buildValidMovementPayload(ALICE_UID, "missing_part")));

  // Create part first
  await assertSucceeds(partRef.set(buildValidPartPayload(ALICE_UID)));

  // Atomic batch: update part quantity + create movement
  const batch = aliceDb.batch();
  batch.update(partRef, {
    quantity: 4,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(movRef, buildValidMovementPayload(ALICE_UID, "part_1"));
  await assertSucceeds(batch.commit());

  // List movements (matches repository observeMovements query)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("movements").get()
  );

  // Movements are immutable (update must fail)
  await assertFails(movRef.update({ reason: "Tampered reason" }));
});

test("CustomBrand: owner create/list/delete succeed; unauthenticated, cross-user, oversized, and update fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/brands`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/brands`).doc("infinix").set({
      userId: ALICE_UID,
      name: "Infinix",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const brandRef = aliceDb.collection("users").doc(ALICE_UID).collection("brands").doc("infinix");

  await assertSucceeds(
    brandRef.set({
      userId: ALICE_UID,
      name: "Infinix",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("brands").get());

  // Oversized name (> 40 chars) fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("brands")
      .doc("long_brand")
      .set({
        userId: ALICE_UID,
        name: "B".repeat(41),
        createdAt: new Date(Date.now() - 1000),
      })
  );

  // Update is forbidden
  await assertFails(brandRef.update({ name: "Tecno" }));

  // Cross-user access fails
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/brands`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/brands`).doc("infinix").delete());

  // Owner delete succeeds
  await assertSucceeds(brandRef.delete());
});

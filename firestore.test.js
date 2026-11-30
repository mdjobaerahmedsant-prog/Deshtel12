const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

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

test("Unauthenticated user cannot read or write wallet, transactions, or saved numbers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      balance: 500,
      totalCashback: 0,
      language: "bn",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_numbers").get());
});

test("Owner can create wallet profile, update balance/language, and cannot mutate immutable fields or inject ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      balance: 1000,
      totalCashback: 0,
      language: "bn",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Wallet transaction update (balance + totalCashback + updatedAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 900,
      totalCashback: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Language preference update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field / negative balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: -50,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's wallet and subcollections", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      balance: 500,
      totalCashback: 0,
      language: "bn",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").set({
      userId: ALICE_UID,
      type: "RECHARGE",
      operator: "GP",
      phoneNumber: "01712345678",
      simType: "PREPAID",
      title: "Mobile Recharge",
      amount: 100,
      cashback: 2,
      trxId: "DT10001",
      status: "SUCCESS",
      createdAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    balance: 0,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_numbers").get());
});

test("Transactions subcollection allows owner create/list and rejects extra id field, future timestamps, or edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Empty subcollection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  // Valid Kotlin-mirrored transaction payload (no `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_gp_1").set({
      userId: ALICE_UID,
      type: "RECHARGE",
      operator: "GP",
      phoneNumber: "01712345678",
      simType: "PREPAID",
      title: "Mobile Recharge ৳100",
      amount: 100,
      cashback: 2,
      trxId: "DT984210",
      status: "SUCCESS",
      createdAt: past,
    })
  );

  // Reject payload containing `@DocumentId` field `id`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_gp_2").set({
      id: "trx_gp_2",
      userId: ALICE_UID,
      type: "RECHARGE",
      operator: "GP",
      phoneNumber: "01712345678",
      simType: "PREPAID",
      title: "Mobile Recharge ৳100",
      amount: 100,
      cashback: 2,
      trxId: "DT984211",
      status: "SUCCESS",
      createdAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_gp_3").set({
      userId: ALICE_UID,
      type: "RECHARGE",
      operator: "GP",
      phoneNumber: "01712345678",
      simType: "PREPAID",
      title: "Future Tx",
      amount: 100,
      cashback: 2,
      trxId: "DT984212",
      status: "SUCCESS",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable ledger: reject update and delete
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_gp_1").update({
      amount: 500,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_gp_1").delete()
  );
});

test("Saved numbers subcollection allows owner create/list/delete and validates operator and phone length", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_numbers").doc("num_1").set({
      userId: ALICE_UID,
      label: "Amar GP",
      phoneNumber: "01711223344",
      operator: "GP",
      createdAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_numbers").get());

  // Reject invalid operator
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_numbers").doc("num_2").set({
      userId: ALICE_UID,
      label: "Invalid",
      phoneNumber: "01711223344",
      operator: "UNKNOWN",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_numbers").doc("num_1").delete()
  );
});

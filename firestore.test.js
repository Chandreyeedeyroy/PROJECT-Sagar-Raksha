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

function validProfilePayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    fullName: "Ramesh Mohanty",
    mobileNumber: "+919876543210",
    emergencyContacts: [
      { name: "Sita Mohanty", phone: "+919876500001" },
      { name: "Harbour Control", phone: "+911070000000" },
    ],
    homeLabel: "Bhubaneswar, Odisha",
    homeLat: 20.2961,
    homeLon: 85.8245,
    languageCode: "en",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write user profile", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
});

test("Authenticated user can create and partially update own profile with 1+ emergency contact", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Ramesh Kumar Mohanty",
      emergencyContacts: [{ name: "Sita Mohanty", phone: "+919876500001" }],
      languageCode: "hi",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Empty emergencyContacts list or ghost field or cross-user access is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const noContacts = validProfilePayload(ALICE_UID);
  noContacts.emergencyContacts = [];
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(noContacts));

  const ghostField = validProfilePayload(ALICE_UID);
  ghostField.id = ALICE_UID;
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(ghostField));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

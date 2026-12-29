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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("courses").get());
  await assertFails(unauthDb.collection("standaloneNotes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(unauthDb.collection("referrals").doc("GURUKUL50").get());
});

test("goal_catalog/main allows read-only get without list or write", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("goal_catalog").doc("main").get());
  await assertFails(unauthDb.collection("goal_catalog").doc("other").get());
  await assertFails(unauthDb.collection("goal_catalog").get());
  await assertFails(
    unauthDb.collection("goal_catalog").doc("main").set({ schemaVersion: 1 })
  );
});

test("User profile create, partial update, cross-user isolation, and immutable field checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      email: "aarav@example.com",
      selectedCategory: "JEE/NEET",
      selectedGoalPath: ["schools_boards", "class_9_12", "class_12", "arts", "state_boards", "bihar_board"],
      selectedGoalLabel: "12th - Arts - Bihar Board",
      preferredLanguage: "en",
      notificationConsent: true,
      streakDays: 3,
      referralCode: "GRKLAAR1",
      referralDiscountAvailable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update succeeds while preserving userId and createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCategory: "Class 12",
      selectedGoalLabel: "12th - Science - CBSE",
      phoneE164: "+919876543210",
      streakDays: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakDays: 5,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ streakDays: 99 })
  );
});

test("User enrollments and bookmarks subcollections enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("course_jee_2026")
      .set({
        itemId: "course_jee_2026",
        itemType: "COURSE",
        title: "Arjuna JEE 2026",
        completedLessonIds: ["les_1"],
        completedDppIds: [],
        lastLessonId: "les_1",
        progressPercent: 25,
        enrolledAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("enrollments").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("course_jee_2026")
      .update({
        completedLessonIds: ["les_1", "les_2"],
        completedDppIds: ["dpp_1"],
        progressPercent: 50,
        quizScore: 80,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("enrollments").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("note_physics_12")
      .set({
        noteId: "note_physics_12",
        title: "Electrostatics Short Notes",
        subject: "Physics",
        createdAt: now,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});

test("Orders enforce pending status on create, filtered list queries, and block self-approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validOrder = {
    userId: ALICE_UID,
    userName: "Aarav Sharma",
    userEmail: "aarav@example.com",
    itemId: "note_physics_12",
    itemType: "NOTE",
    itemTitle: "Electrostatics Short Notes",
    mrpInr: 299,
    salePriceInr: 149,
    discountInr: 74,
    finalAmountInr: 75,
    couponCode: "GURUKUL50",
    paymentMethod: "UPI_MANUAL",
    utrNumber: "432156789012",
    status: "PENDING_VERIFICATION",
    createdAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_001").set(validOrder)
  );

  // Reject self-approved order
  await assertFails(
    aliceDb.collection("orders").doc("ord_002").set({
      ...validOrder,
      status: "APPROVED",
    })
  );

  // Reject invalid short UTR
  await assertFails(
    aliceDb.collection("orders").doc("ord_003").set({
      ...validOrder,
      utrNumber: "1234",
    })
  );

  // Allow RAZORPAY paymentMethod with pending status, reject unsupported methods
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_004").set({
      ...validOrder,
      paymentMethod: "RAZORPAY",
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_005").set({
      ...validOrder,
      paymentMethod: "CRYPTO",
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user read & self-update denied
  await assertFails(bobDb.collection("orders").doc("ord_001").get());
  await assertFails(
    aliceDb.collection("orders").doc("ord_001").update({ status: "APPROVED" })
  );
});

test("Referrals allow owner creation and signed-in code lookup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("referrals").doc("GRKLAAR1").set({
      code: "GRKLAAR1",
      ownerUserId: ALICE_UID,
      ownerName: "Aarav Sharma",
      discountPercent: 50,
      usageCount: 0,
      createdAt: now,
    })
  );

  // Any signed-in student can look up a referral code by ID
  await assertSucceeds(bobDb.collection("referrals").doc("GRKLAAR1").get());

  // Tampering discountPercent rejected
  await assertFails(
    bobDb.collection("referrals").doc("HACK100").set({
      code: "HACK100",
      ownerUserId: BOB_UID,
      ownerName: "Bob",
      discountPercent: 100,
      usageCount: 0,
      createdAt: now,
    })
  );

  // Catalog collections are read-only for signed-in students
  await assertSucceeds(aliceDb.collection("courses").get());
  await assertFails(
    aliceDb.collection("courses").doc("fake").set({ title: "Tampered" })
  );
});

test("Batches catalog, chapters, announcements, coupons, and payment_config/main are read-only for signed-in users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("batches").get());
  await assertFails(unauthDb.collection("batch_chapters").get());
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(unauthDb.collection("coupons").get());
  await assertFails(unauthDb.collection("payment_config").doc("main").get());

  // Signed-in read allowed
  await assertSucceeds(aliceDb.collection("batches").get());
  await assertSucceeds(aliceDb.collection("batch_chapters").get());
  await assertSucceeds(aliceDb.collection("announcements").get());
  await assertSucceeds(aliceDb.collection("coupons").get());
  await assertSucceeds(aliceDb.collection("payment_config").doc("main").get());

  // Client list on payment_config and client writes everywhere denied
  await assertFails(aliceDb.collection("payment_config").get());
  await assertFails(aliceDb.collection("batches").doc("b1").set({ title: "Hack" }));
  await assertFails(aliceDb.collection("coupons").doc("FREE100").set({ discountPercent: 100 }));
  await assertFails(aliceDb.collection("payment_config").doc("main").set({ upiId: "evil@upi" }));

  // Extended order fields accepted with PENDING_VERIFICATION
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_batch_01").set({
      userId: ALICE_UID,
      userName: "Aarav Sharma",
      userEmail: "aarav@example.com",
      itemId: "jeet_bihar_12_arts",
      itemType: "COURSE",
      itemTitle: "Jeet Crash Course Class 12th Bihar Board 2027 Arts",
      mrpInr: 999,
      salePriceInr: 299,
      discountInr: 30,
      finalAmountInr: 269,
      couponCode: "BOARD10",
      orderCode: "DSA-AB12CD",
      batchBannerUrl: "https://images.unsplash.com/photo-1523050854058-8df90110c9f1",
      upiIdUsed: "devsamacademy@upi",
      paymentNote: "Order DSA-AB12CD - Class 12",
      paymentMethod: "UPI_MANUAL",
      utrNumber: "432156789098",
      status: "PENDING_VERIFICATION",
      createdAt: now,
    })
  );
});

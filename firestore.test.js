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

test("Normalized Classroom subcollections are read-only for signed-in users and denied to unauth", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const baseBatch = "jeet_bihar_12_arts";

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("batches").doc(baseBatch).collection("subjects").get()
  );
  await assertFails(
    unauthDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .doc("ch_h1")
      .collection("lectures")
      .get()
  );
  await assertFails(
    unauthDb.collection("batches").doc(baseBatch).collection("live_sessions").get()
  );

  // Signed-in read allowed
  await assertSucceeds(
    aliceDb.collection("batches").doc(baseBatch).collection("subjects").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .doc("ch_h1")
      .collection("lectures")
      .get()
  );
  await assertSucceeds(
    aliceDb.collection("batches").doc(baseBatch).collection("live_sessions").get()
  );

  // Client writes strictly denied across every Classroom subcollection
  await assertFails(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_fake")
      .set({ title: "Tampered" })
  );
  await assertFails(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .doc("ch_fake")
      .set({ title: "Tampered" })
  );
  await assertFails(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("subjects")
      .doc("sub_history")
      .collection("chapters")
      .doc("ch_h1")
      .collection("lectures")
      .doc("lec_fake")
      .set({ title: "Tampered" })
  );
  await assertFails(
    aliceDb
      .collection("batches")
      .doc(baseBatch)
      .collection("live_sessions")
      .doc("live_fake")
      .set({ title: "Tampered" })
  );
});

test("Enrollment 500-lesson cap, IST streak format, and BATCH bookmark validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid user profile with IST streak date
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ravi Kumar",
      email: "ravi@example.com",
      selectedCategory: "Class 12",
      streakDays: 12,
      lastActiveDateIst: "2026-12-28",
      referralCode: "DSARAVI1",
      referralDiscountAvailable: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Malformed IST streak date rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastActiveDateIst: "28-12-2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 500 completed lesson IDs allowed, 501 rejected
  const fiveHundred = Array.from({ length: 500 }, (_, i) => `lec_${i}`);
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("jeet_bihar_12_arts")
      .set({
        itemId: "jeet_bihar_12_arts",
        itemType: "COURSE",
        title: "Jeet Crash Course Class 12",
        completedLessonIds: fiveHundred,
        completedDppIds: [],
        lastLessonId: "lec_499",
        progressPercent: 100,
        enrolledAt: now,
        updatedAt: now,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("jeet_bihar_12_arts")
      .update({
        completedLessonIds: [...fiveHundred, "lec_500"],
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Valid BATCH bookmark allowed, invalid itemType rejected
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("jeet_bihar_12_arts")
      .set({
        noteId: "jeet_bihar_12_arts",
        title: "Jeet Crash Course Class 12",
        subject: "Arts",
        itemType: "BATCH",
        subtitle: "Bihar Board 2027",
        bannerKey: "arts_boards",
        createdAt: now,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bad_bookmark")
      .set({
        noteId: "bad_bookmark",
        title: "Invalid",
        subject: "Arts",
        itemType: "VIDEO",
        createdAt: now,
      })
  );
});

test("Batch tests/questions are read-only for signed-in users and test_attempts are immutable owner-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Tests & questions read-only rules
  await assertFails(
    unauthDb.collection("batches").doc("jeet_bihar_12_arts").collection("tests").get()
  );
  await assertSucceeds(
    aliceDb.collection("batches").doc("jeet_bihar_12_arts").collection("tests").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("batches")
      .doc("jeet_bihar_12_arts")
      .collection("tests")
      .doc("tst_hist_01")
      .collection("questions")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("batches")
      .doc("jeet_bihar_12_arts")
      .collection("tests")
      .doc("tst_fake")
      .set({ title: "Tampered" })
  );

  // Owner creates immutable attempt
  const validAttempt = {
    testId: "tst_hist_01",
    batchId: "jeet_bihar_12_arts",
    testTitle: "History Objective Mock",
    totalQuestions: 10,
    answeredCount: 9,
    correctCount: 8,
    wrongCount: 1,
    skippedCount: 1,
    scoreMarks: 7.75,
    maxMarks: 10,
    percentScore: 78,
    timeTakenSeconds: 420,
    selectedAnswers: [0, 1, 2, 0, -1, 3, 1, 0, 2, 1],
    createdAt: now,
  };
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("test_attempts")
      .doc("att_001")
      .set(validAttempt)
  );

  // Cross-user read & owner update/delete denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("test_attempts")
      .doc("att_001")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("test_attempts")
      .doc("att_001")
      .update({ percentScore: 100 })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("test_attempts")
      .doc("att_001")
      .delete()
  );

  // Invalid score > 100 denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("test_attempts")
      .doc("att_bad")
      .set({ ...validAttempt, percentScore: 120 })
  );
});

test("Verified admin allowlist grants full CMS control while blocking unverified emails and keeping admin_secrets locked", async () => {
  const superAdminDb = testEnv
    .authenticatedContext("super_uid", {
      email: "mahadevtanti191@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unverifiedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "mahadevtanti191@gmail.com",
      email_verified: false,
    })
    .firestore();
  const delegatedAdminDb = testEnv
    .authenticatedContext("teacher_uid", {
      email: "teacher@devsamacademy.in",
      email_verified: true,
    })
    .firestore();
  const studentDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "student@example.com",
      email_verified: true,
    })
    .firestore();

  // Unverified spoofed email cannot manage batches or admins
  await assertFails(
    unverifiedAdminDb.collection("batches").doc("b_new").set({ title: "Spoof" })
  );
  await assertFails(
    unverifiedAdminDb.collection("admins").doc("evil@x.com").set({ isActive: true })
  );

  // Super admin can add delegated admin and write catalog
  await assertSucceeds(
    superAdminDb.collection("admins").doc("teacher@devsamacademy.in").set({
      email: "teacher@devsamacademy.in",
      role: "EDITOR",
      isActive: true,
    })
  );
  await assertSucceeds(
    delegatedAdminDb.collection("batches").doc("jeet_bihar_12_arts").set({
      title: "Jeet Crash Course Class 12",
      isEnabled: true,
    })
  );
  await assertSucceeds(
    delegatedAdminDb.collection("orders").doc("ord_001").set({
      userId: ALICE_UID,
      status: "APPROVED",
    })
  );
  // Delegated admin cannot modify /admins allowlist
  await assertFails(
    delegatedAdminDb.collection("admins").doc("other@x.com").set({ isActive: true })
  );
  // Student cannot read /admins list
  await assertFails(studentDb.collection("admins").get());
  // Even super admin cannot read or write /admin_secrets from browser
  await assertFails(superAdminDb.collection("admin_secrets").doc("razorpay").get());
  await assertFails(superAdminDb.collection("admin_secrets").doc("razorpay").set({ k: "v" }));
});

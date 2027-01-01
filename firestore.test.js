const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";

const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const pastTime = () => new Date(Date.now() - 2000);
const futureTime = () => new Date(Date.now() + 60000);

async function seedAdmin(uid) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(uid).set({
      createdAt: pastTime(),
    });
  });
}

function validProfile(uid) {
  return {
    userId: uid,
    fullName: "Alice Student",
    email: "alice@example.com",
    educationLevel: "University",
    institution: "State University",
    degreeProgram: "BS Computer Science",
    department: "CS",
    semester: "6th",
    appLanguage: "EN",
    aiLanguage: "MATCH",
    learningGoals: "Master Algorithms",
    onboardingCompleted: false,
    planTier: "FREE",
    aiRequestsUsed: 0,
    totalStudyMinutes: 0,
    streakDays: 1,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  };
}

test("Unauthenticated users cannot read or write user data or past papers", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).set(validProfile(ALICE)));
  await assertFails(db.collection("past_papers").where("status", "==", "APPROVED").get());
  await assertFails(db.collection("announcements").where("published", "==", true).get());
});

test("User can create own profile (FREE only), update allowed fields, and cannot self-upgrade planTier", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE)));

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      fullName: "Future Alice",
      updatedAt: futureTime(),
    })
  );

  // Allow updating profile prefs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      appLanguage: "UR",
      aiLanguage: "UR",
      onboardingCompleted: true,
      updatedAt: pastTime(),
    })
  );

  // Reject self-upgrading planTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      planTier: "PREMIUM",
      updatedAt: pastTime(),
    })
  );

  // Reject Bob reading Alice's profile
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE).get());
});

test("User profile create rejects PRO tier or injected id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE).set({
      ...validProfile(ALICE),
      planTier: "PRO",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).set({
      ...validProfile(ALICE),
      id: ALICE,
    })
  );
});

test("User-scoped notes, conversations, PDFs, quizzes, flashcards, roadmaps, exams, tickets isolate strictly per owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTime();

  // Notes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("notes").doc("note_1").set({
      title: "ML Basics",
      content: "Supervised vs Unsupervised learning.",
      subject: "AI",
      category: "Short Notes",
      language: "EN",
      pinned: false,
      source: "AI",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("notes").doc("note_1").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("notes").doc("note_1").update({
      pinned: true,
      updatedAt: pastTime(),
    })
  );

  // Conversation & message
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("conversations").doc("conv_1").set({
      title: "Physics Chat",
      subject: "Physics",
      level: "INTERMEDIATE",
      language: "MATCH",
      lastMessagePreview: "",
      messageCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      role: "user",
      text: "Explain Newton's 3rd law",
      language: "MATCH",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("conversations").doc("conv_1").collection("messages").get());

  // PDF doc metadata
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("documents").doc("doc_1").set({
      title: "Algorithms Ch 1",
      fileName: "algo_ch1.pdf",
      contentUri: "content://com.android.providers.downloads/document/1",
      subject: "CS",
      category: "Textbooks",
      sizeBytes: 204800,
      pageCount: 12,
      summaryText: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Quiz
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("quizzes").doc("quiz_1").set({
      subject: "CS",
      topic: "Sorting",
      difficulty: "BEGINNER",
      language: "EN",
      totalQuestions: 5,
      correctCount: 4,
      scorePercent: 80,
      completed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Flashcard
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("flashcards").doc("card_1").set({
      deckName: "Cell Bio",
      subject: "Biology",
      front: "What is ATP?",
      back: "Adenosine triphosphate — primary energy currency.",
      language: "EN",
      learned: false,
      reviewCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Roadmap
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("roadmaps").doc("rm_1").set({
      title: "Python Roadmap",
      subject: "Python",
      level: "BEGINNER",
      language: "EN",
      goal: "Web dev",
      completedMilestones: 0,
      totalMilestones: 1,
      milestones: [{ title: "Syntax", description: "Variables & loops", completed: false }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Exam
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("exams").doc("exam_1").set({
      subject: "Math",
      examTitle: "Calculus Final",
      examType: "Final Term",
      examDateMillis: Date.now() + 86400000 * 10,
      targetScore: 90,
      progressPercent: 10,
      dailyPlan: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ticket
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("tickets").doc("t_1").set({
      subject: "Upgrade Inquiry",
      message: "How do I subscribe to Pro?",
      category: "BILLING",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Cannot self-resolve ticket
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("tickets").doc("t_1").update({
      status: "RESOLVED",
      updatedAt: pastTime(),
    })
  );
});

test("Past papers: users cannot self-approve; only registered admins can moderate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "admin@example.com",
    email_verified: true,
  }).firestore();
  await seedAdmin("admin_uid");
  const realAdminDb = testEnv.authenticatedContext("admin_uid").firestore();
  const ts = pastTime();

  // Normal user cannot submit APPROVED or officialVerified
  await assertFails(
    aliceDb.collection("past_papers").doc("p_bad").set({
      submittedBy: ALICE,
      title: "Fake Approved",
      institution: "Uni",
      subject: "CS",
      year: 2025,
      examType: "Final Term",
      status: "APPROVED",
      officialVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid submission
  await assertSucceeds(
    aliceDb.collection("past_papers").doc("p_1").set({
      submittedBy: ALICE,
      title: "CS201 Midterm",
      institution: "Demo Uni",
      subject: "CS",
      courseCode: "CS201",
      semester: "Spring",
      year: 2025,
      examType: "Midterm",
      status: "PENDING_REVIEW",
      questionText: "Q1: Explain pointers.",
      aiSolutionText: "",
      officialVerified: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered own query works; unfiltered list fails for non-admin
  await assertSucceeds(aliceDb.collection("past_papers").where("submittedBy", "==", ALICE).get());
  await assertFails(aliceDb.collection("past_papers").get());

  // A verified email alone does not grant admin privileges
  await assertFails(
    spoofAdminDb.collection("past_papers").doc("p_1").update({
      status: "APPROVED",
      officialVerified: true,
      updatedAt: pastTime(),
    })
  );

  // A UID explicitly registered in /admins CAN approve
  await assertSucceeds(
    realAdminDb.collection("past_papers").doc("p_1").update({
      status: "APPROVED",
      officialVerified: true,
      updatedAt: pastTime(),
    })
  );

  // Now Bob can query approved past papers
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertSucceeds(bobDb.collection("past_papers").where("status", "==", "APPROVED").get());
});

test("Announcements: only registered admins can publish; signed-in users query published==true", async () => {
  await seedAdmin("admin_uid");
  const realAdminDb = testEnv.authenticatedContext("admin_uid").firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = pastTime();

  await assertFails(
    aliceDb.collection("announcements").doc("a_1").set({
      titleEn: "Unauthorized",
      bodyEn: "No",
      category: "ANNOUNCEMENT",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("announcements").doc("a_1").set({
      titleEn: "Welcome",
      titleUr: "خوش آمدید",
      bodyEn: "EduMind AI is live.",
      bodyUr: "EduMind AI اب دستیاب ہے۔",
      category: "ANNOUNCEMENT",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("announcements").where("published", "==", true).get());
  await assertFails(aliceDb.collection("announcements").get());
});

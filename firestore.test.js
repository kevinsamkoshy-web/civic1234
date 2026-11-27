const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_alice";
const STUDENT_B = "student_bob";
const STAFF_UID = "staff_cse";
const ADMIN_UID = "admin_root";
const ADMIN_EMAIL = "kingini1818@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("complaints").get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).get());
  await assertFails(unauthDb.collection("suggestions").get());
  await assertFails(unauthDb.collection("notifications").get());
  await assertFails(unauthDb.collection("announcements").where("scope", "==", "campus").get());
});

test("User profiles: student registration, PII isolation, and role-escalation defense", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A, { email: "alice@tkmce.ac.in", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B, { email: "bob@tkmce.ac.in", email_verified: true }).firestore();
  const now = pastTime();

  // Self-assigned admin role must fail
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      fullName: "Alice Nair",
      admissionNumber: "TKM24CS001",
      department: "Computer Science and Engineering",
      semester: "S4",
      email: "alice@tkmce.ac.in",
      phone: "9876543210",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid student registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      fullName: "Alice Nair",
      admissionNumber: "TKM24CS001",
      department: "Computer Science and Engineering",
      semester: "S4",
      email: "alice@tkmce.ac.in",
      phone: "9876543210",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student updates own profile without changing role or createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).update({
      semester: "S5",
      phone: "9876543211",
      updatedAt: pastTime(1000),
    })
  );

  // Role change by student fails
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      role: "admin",
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user PII read fails
  await assertFails(bobDb.collection("users").doc(STUDENT_A).get());

  // Unfiltered list by student fails; scoped list succeeds
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", STUDENT_A).get());

  // Bootstrapped admin can list all users
  await assertSucceeds(adminContext().firestore().collection("users").get());
});

test("Sequential counter for complaint IDs enforces +1 increment", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  await assertFails(
    aliceDb.collection("counters").doc("complaints").set({
      count: 50,
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("counters").doc("complaints").set({
      count: 1,
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("counters").doc("complaints").update({
      count: 2,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    aliceDb.collection("counters").doc("complaints").update({
      count: 5,
      updatedAt: pastTime(500),
    })
  );
});

test("Complaints: create, scoped list, student isolation, department staff, and admin workflow", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastTime(10000);

  // Admin registers department staff for Computer Science and Engineering
  await assertSucceeds(
    adminDb.collection("department_staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "cse.staff@tkmce.ac.in",
      fullName: "Prof. Menon",
      department: "Computer Science and Engineering",
      createdAt: now,
      updatedAt: now,
    })
  );

  const complaintPayload = {
    trackingCode: "TKM-2026-0001",
    userId: STUDENT_A,
    studentName: "Alice Nair",
    studentEmail: "alice@tkmce.ac.in",
    anonymousReporting: false,
    title: "Projector flickering in S4 CSE room",
    category: "Projector and smart classroom",
    department: "Computer Science and Engineering",
    assignedDepartment: "Computer Science and Engineering",
    building: "Academic Block A",
    floorOrRoom: "2nd Floor, Room 204",
    description: "The HDMI input and projector lamp flicker every few minutes during lectures.",
    priority: "High",
    status: "Submitted",
    noticedAtText: "2026-11-27 09:30",
    staffUids: [],
    feedbackSubmitted: false,
    createdAt: now,
    updatedAt: now,
  };

  // Extra @DocumentId 'id' field must fail
  await assertFails(
    aliceDb.collection("complaints").doc("comp_1").set({
      id: "comp_1",
      ...complaintPayload,
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("complaints").doc("comp_1").set({
      ...complaintPayload,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Valid create succeeds
  await assertSucceeds(aliceDb.collection("complaints").doc("comp_1").set(complaintPayload));

  // Bob cannot read or list Alice's complaint
  await assertFails(bobDb.collection("complaints").doc("comp_1").get());
  await assertFails(aliceDb.collection("complaints").get()); // unfiltered fails
  await assertSucceeds(aliceDb.collection("complaints").where("userId", "==", STUDENT_A).get());

  // Admin assigns staff UID and updates status to Assigned
  await assertSucceeds(
    adminDb.collection("complaints").doc("comp_1").update({
      assignedDepartment: "Computer Science and Engineering",
      status: "Assigned",
      staffUids: [STAFF_UID],
      updatedAt: pastTime(5000),
    })
  );

  // Department staff can query assigned complaints and update status to Resolved
  await assertSucceeds(
    staffDb.collection("complaints").where("staffUids", "array-contains", STAFF_UID).get()
  );
  await assertSucceeds(
    staffDb.collection("complaints").doc("comp_1").update({
      status: "Resolved",
      resolutionSummary: "Replaced HDMI coupler and recalibrated projector.",
      updatedAt: pastTime(3000),
    })
  );

  // Student submits update and internal-note isolation works
  await assertSucceeds(
    adminDb.collection("complaints").doc("comp_1").collection("updates").doc("upd_internal").set({
      complaintId: "comp_1",
      authorId: ADMIN_UID,
      authorName: "Portal Admin",
      authorRole: "admin",
      message: "Internal vendor warranty check",
      internalOnly: true,
      complaintOwnerId: STUDENT_A,
      assignedDepartment: "Computer Science and Engineering",
      staffUids: [STAFF_UID],
      createdAt: pastTime(2500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").collection("updates").doc("upd_student").set({
      complaintId: "comp_1",
      authorId: STUDENT_A,
      authorName: "Alice Nair",
      authorRole: "student",
      message: "Thank you, tested and working fine now.",
      internalOnly: false,
      complaintOwnerId: STUDENT_A,
      assignedDepartment: "Computer Science and Engineering",
      staffUids: [STAFF_UID],
      createdAt: pastTime(2000),
    })
  );

  // Student cannot read internalOnly update
  await assertFails(
    aliceDb.collection("complaints").doc("comp_1").collection("updates").doc("upd_internal").get()
  );
  // Student query filtering internalOnly == false succeeds
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").collection("updates")
      .where("complaintOwnerId", "==", STUDENT_A)
      .where("internalOnly", "==", false)
      .get()
  );

  // Student submits feedback and marks feedbackSubmitted = true
  await assertSucceeds(
    aliceDb.collection("feedback").doc("fb_1").set({
      complaintId: "comp_1",
      trackingCode: "TKM-2026-0001",
      userId: STUDENT_A,
      rating: 5,
      comment: "Very fast turnaround by CSE staff!",
      createdAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").update({
      feedbackSubmitted: true,
      updatedAt: pastTime(500),
    })
  );
});

test("Suggestions, Notifications, Announcements, Categories & Departments security", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const adminDb = adminContext().firestore();
  const now = pastTime(5000);

  // Student creates suggestion
  await assertSucceeds(
    aliceDb.collection("suggestions").doc("sug_1").set({
      userId: STUDENT_A,
      studentName: "Alice Nair",
      category: "Library suggestions",
      title: "Extend Central Library hours during exams",
      description: "Keeping the reading hall open until 10 PM during university exams will help hostelers.",
      status: "Pending Review",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot approve own suggestion; admin can
  await assertFails(
    aliceDb.collection("suggestions").doc("sug_1").update({
      status: "Approved",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("suggestions").doc("sug_1").update({
      status: "Approved",
      adminComment: "Forwarded to Library Committee.",
      updatedAt: pastTime(1000),
    })
  );

  // Notifications: Bob cannot read Alice's notifications
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").set({
      userId: STUDENT_A,
      title: "Complaint Submitted",
      message: "Your issue TKM-2026-0001 was logged.",
      type: "complaint_submitted",
      relatedId: "comp_1",
      readFlag: false,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("notifications").doc("notif_1").get());
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").update({
      readFlag: true,
    })
  );

  // Announcements & categories: student can read scoped campus docs, only admin can write
  await assertFails(
    aliceDb.collection("announcements").doc("ann_1").set({
      title: "Fake announcement",
      message: "Should fail",
      priority: "Urgent",
      postedBy: "Alice",
      scope: "campus",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "Water Tank Maintenance",
      message: "Block B overhead tank cleaning scheduled Sunday 8 AM - 12 PM.",
      priority: "Important",
      postedBy: "Campus Admin",
      scope: "campus",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("announcements").where("scope", "==", "campus").get()
  );
});

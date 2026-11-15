const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DEV_UID = "dev_uid_1";
const ORG_UID = "org_uid_1";
const DISABLED_ORG_UID = "disabled_org_uid";
const VISITOR_UID = "visitor_uid_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedStaff() {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("staff").doc(DEV_UID).set({
      userId: "dev_bhu",
      displayName: "Lead Developer",
      role: "developer",
      disabled: false,
      mustChangePassword: false,
      createdBy: "seed",
      createdAt: new Date(),
    });
    await db.collection("staff").doc(ORG_UID).set({
      userId: "org_bhu",
      displayName: "Cultural Organiser",
      role: "organiser",
      disabled: false,
      mustChangePassword: false,
      createdBy: DEV_UID,
      createdAt: new Date(),
    });
    await db.collection("staff").doc(DISABLED_ORG_UID).set({
      userId: "org_disabled",
      displayName: "Suspended Staff",
      role: "organiser",
      disabled: true,
      mustChangePassword: false,
      createdBy: DEV_UID,
      createdAt: new Date(),
    });
  });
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

test("Public visitor: can read events, venues, notices, contingents, emergencyContacts, highlights without auth", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("events").get());
  await assertSucceeds(unauthDb.collection("venues").get());
  await assertSucceeds(unauthDb.collection("notices").get());
  await assertSucceeds(unauthDb.collection("contingents").get());
  await assertSucceeds(unauthDb.collection("emergencyContacts").get());
  await assertSucceeds(unauthDb.collection("highlights").get());
});

test("Public visitor: cannot read staff or auditLog, and cannot write events", async () => {
  await seedStaff();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("staff").get());
  await assertFails(unauthDb.collection("auditLog").get());
  await assertFails(unauthDb.collection("events").doc("ev_1").set({
    title: "Unauthorized Event",
    category: "Music",
    day: 1,
    startTime: "10:00 AM",
    durationMin: 60,
    venueId: "v_1",
    rules: "Rules here",
    judgingCriteria: "Criteria",
    coordinatorName: "Coord",
    coordinatorPhone: "9876543210",
    createdAt: new Date(),
  }));
});

test("Non-staff signed-in user: cannot write events or read auditLog", async () => {
  await seedStaff();
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  await assertFails(visitorDb.collection("auditLog").get());
  await assertFails(visitorDb.collection("events").doc("ev_1").set({
    title: "Sneaky Event",
    category: "Dance",
    day: 1,
    startTime: "11:00 AM",
    durationMin: 90,
    venueId: "v_1",
    rules: "Rules here",
    judgingCriteria: "Criteria",
    coordinatorName: "Coord",
    coordinatorPhone: "9876543210",
    createdAt: new Date(),
  }));
});

test("Organiser: can create/update events and notices, but cannot write staff or read auditLog", async () => {
  await seedStaff();
  const orgDb = testEnv.authenticatedContext(ORG_UID).firestore();

  await assertSucceeds(orgDb.collection("events").doc("ev_classical").set({
    title: "Classical Vocal Solo",
    category: "Music",
    day: 1,
    startTime: "09:30 AM",
    durationMin: 120,
    venueId: "swatantrata_bhawan",
    rules: "Max 10 minutes per participant.",
    judgingCriteria: "Sur, Taal, Raga purity",
    coordinatorName: "Dr. Ananya Mishra",
    coordinatorPhone: "+919415012345",
    createdAt: new Date(),
  }));

  await assertSucceeds(orgDb.collection("notices").doc("notice_1").set({
    title: "Reporting Time",
    body: "Participants report 30 minutes prior.",
    type: "general",
    createdBy: ORG_UID,
    createdAt: new Date(),
    pinned: true,
  }));

  // Organiser cannot read auditLog or create staff
  await assertFails(orgDb.collection("auditLog").get());
  await assertFails(orgDb.collection("staff").doc("new_staff").set({
    userId: "new_user",
    displayName: "New User",
    role: "organiser",
    disabled: false,
    mustChangePassword: true,
    createdBy: ORG_UID,
    createdAt: new Date(),
  }));
});

test("Disabled organiser: denied write operations", async () => {
  await seedStaff();
  const disabledDb = testEnv.authenticatedContext(DISABLED_ORG_UID).firestore();
  await assertFails(disabledDb.collection("notices").doc("notice_x").set({
    title: "Blocked",
    body: "Should fail",
    type: "alert",
    createdBy: DISABLED_ORG_UID,
    createdAt: new Date(),
    pinned: false,
  }));
});

test("Developer: can manage staff, emergencyContacts, appConfig, and read auditLog (immutable)", async () => {
  await seedStaff();
  const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

  await assertSucceeds(devDb.collection("emergencyContacts").doc("ec_med").set({
    label: "Sir Sunderlal Hospital Emergency",
    phone: "0542-2369155",
    order: 1,
  }));

  await assertSucceeds(devDb.collection("appConfig").doc("maintenance").set({
    maintenanceMode: false,
    bannerMessage: "",
    updatedBy: DEV_UID,
    updatedAt: new Date(),
  }));

  await assertSucceeds(devDb.collection("auditLog").doc("log_1").set({
    actorUid: DEV_UID,
    action: "UPDATE_CONFIG",
    targetPath: "appConfig/maintenance",
    timestamp: new Date(),
  }));

  await assertSucceeds(devDb.collection("auditLog").get());

  // Audit log is immutable
  await assertFails(devDb.collection("auditLog").doc("log_1").update({ action: "TAMPERED" }));
  await assertFails(devDb.collection("auditLog").doc("log_1").delete());
});

test("Schema validation: rejects ghost fields and invalid category", async () => {
  await seedStaff();
  const orgDb = testEnv.authenticatedContext(ORG_UID).firestore();

  await assertFails(orgDb.collection("events").doc("ev_bad").set({
    title: "Bad Event",
    category: "Sports",
    day: 1,
    startTime: "10:00 AM",
    durationMin: 60,
    venueId: "v_1",
    rules: "Rules",
    judgingCriteria: "Criteria",
    coordinatorName: "Coord",
    coordinatorPhone: "9999999999",
    createdAt: new Date(),
    ghostField: true,
  }));
});

test("Performers subcollection: publicly readable, organiser writable, invalid status rejected", async () => {
  await seedStaff();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  const orgDb = testEnv.authenticatedContext(ORG_UID).firestore();

  await assertSucceeds(orgDb.collection("events").doc("ev_classical_vocal").collection("performers").doc("perf_1").set({
    order: 1,
    name: "Aarav Chatterjee",
    university: "Banaras Hindu University",
    startTime: "09:30 AM",
    endTime: "09:40 AM",
    status: "live",
    notes: "Raga Yaman",
  }));

  await assertSucceeds(unauthDb.collection("events").doc("ev_classical_vocal").collection("performers").get());

  await assertFails(visitorDb.collection("events").doc("ev_classical_vocal").collection("performers").doc("perf_2").set({
    order: 2,
    name: "Unauthorized Performer",
    university: "Test Univ",
    startTime: "09:45 AM",
    endTime: "09:55 AM",
    status: "upcoming",
    notes: "",
  }));

  await assertFails(orgDb.collection("events").doc("ev_classical_vocal").collection("performers").doc("perf_bad").set({
    order: 2,
    name: "Bad Status",
    university: "Test Univ",
    startTime: "09:45 AM",
    endTime: "09:55 AM",
    status: "cancelled",
  }));

  await assertSucceeds(orgDb.collection("venues").doc("swatantrata_bhawan").set({
    name: "Swatantrata Bhawan",
    description: "Main auditorium",
    capacity: 1200,
    facilities: ["AC"],
    liveStatus: "In Progress",
    lat: 25.2677,
    lng: 82.9913,
    mapX: 0.38,
    mapY: 0.35,
    howToReach: "Walk straight down Malaviya Road past VT.",
    directions: [],
    createdAt: new Date(),
  }));
});


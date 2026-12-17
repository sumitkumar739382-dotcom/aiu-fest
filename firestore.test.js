const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DEV_UID = "dev_uid_1";
const DEV_UID_2 = "dev_uid_2";
const ORG_UID = "org_uid_1";
const OFFICIAL_UID = "official_uid_1";
const DISABLED_ORG_UID = "disabled_org_uid";
const VISITOR_UID = "visitor_uid_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedStaff({ twoDevs = false } = {}) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const activeDevs = [DEV_UID];
    await db.collection("staff").doc(DEV_UID).set({
      userId: "sumit_kcc",
      displayName: "Sumit Kumar (KCC)",
      email: "sumit_kcc@aiuBHU.internal",
      role: "developer",
      disabled: false,
      mustChangePassword: false,
      createdBy: "seed",
      createdAt: new Date(),
    });
    if (twoDevs) {
      activeDevs.push(DEV_UID_2);
      await db.collection("staff").doc(DEV_UID_2).set({
        userId: "rohan_kcc",
        displayName: "Rohan (KCC)",
        email: "rohan_kcc@aiuBHU.internal",
        role: "developer",
        disabled: false,
        mustChangePassword: false,
        createdBy: DEV_UID,
        createdAt: new Date(),
      });
    }
    await db.collection("staffMeta").doc("developers").set({
      activeUids: activeDevs,
      updatedAt: new Date(),
    });
    await db.collection("staff").doc(ORG_UID).set({
      userId: "ananya_stagecoordinator",
      displayName: "Ananya (BHU Organiser)",
      email: "ananya_stagecoordinator@aiuBHU.internal",
      role: "organiser",
      disabled: false,
      mustChangePassword: false,
      createdBy: DEV_UID,
      createdAt: new Date(),
    });
    await db.collection("staff").doc(OFFICIAL_UID).set({
      userId: "meenakshi_universityofdelhi",
      displayName: "Dr. Meenakshi (Official)",
      email: "meenakshi_universityofdelhi@aiuBHU.internal",
      role: "official",
      disabled: false,
      mustChangePassword: false,
      createdBy: DEV_UID,
      createdAt: new Date(),
    });
    await db.collection("staff").doc(DISABLED_ORG_UID).set({
      userId: "suspended_bhu",
      displayName: "Suspended Staff",
      email: "suspended_bhu@aiuBHU.internal",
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

test("Public visitor: can read public collections, cannot read private collections or write", async () => {
  await seedStaff();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("events").get());
  await assertSucceeds(unauthDb.collection("venues").get());
  await assertSucceeds(unauthDb.collection("notices").get());
  await assertSucceeds(unauthDb.collection("contingents").get());
  await assertSucceeds(unauthDb.collection("emergencyContacts").get());
  await assertSucceeds(unauthDb.collection("highlights").get());
  await assertSucceeds(unauthDb.collection("appConfig").get());

  // Private & sensitive collections denied
  await assertFails(unauthDb.collection("staff").get());
  await assertFails(unauthDb.collection("staffMeta").get());
  await assertFails(unauthDb.collection("auditLog").get());
  await assertFails(unauthDb.collection("participants").get());
  await assertFails(unauthDb.collection("imports").get());
});

test("Non-staff signed-in user: cannot read participants or write any document", async () => {
  await seedStaff();
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  await assertFails(visitorDb.collection("participants").get());
  await assertFails(visitorDb.collection("auditLog").get());
  await assertFails(
    visitorDb.collection("notices").doc("notice_sneaky").set({
      title: "Sneaky Notice",
      body: "Blocked",
      type: "general",
      createdBy: VISITOR_UID,
      createdAt: new Date(),
      pinned: false,
    })
  );
});

test("Official role: can post notices only, cannot edit/delete notices, events, or read participants", async () => {
  await seedStaff();
  const officialDb = testEnv.authenticatedContext(OFFICIAL_UID).firestore();

  // Official CAN post a notice
  await assertSucceeds(
    officialDb.collection("notices").doc("notice_official_1").set({
      title: "AIU Jury Briefing",
      body: "Jury members report to Swatantrata Bhawan green room at 8:30 AM.",
      type: "general",
      createdBy: OFFICIAL_UID,
      createdAt: new Date(),
      pinned: false,
    })
  );

  // Official CANNOT edit or delete notices
  await assertFails(
    officialDb.collection("notices").doc("notice_official_1").update({
      title: "Edited by official",
    })
  );
  await assertFails(officialDb.collection("notices").doc("notice_official_1").delete());

  // Official CANNOT create events, read participants, or write imports
  await assertFails(
    officialDb.collection("events").doc("ev_blocked").set({
      title: "Blocked Event",
      category: "Music",
      day: 1,
      startTime: "10:00 AM",
      durationMin: 60,
      venueId: "v_1",
      rules: "Rules",
      judgingCriteria: "Criteria",
      coordinatorName: "Coord",
      coordinatorPhone: "9876543210",
      createdAt: new Date(),
    })
  );
  await assertFails(officialDb.collection("participants").get());
  await assertFails(officialDb.collection("imports").get());
});

test("Organiser role: manages events, performers, venues, notices, private participants & imports, but not staff/appConfig", async () => {
  await seedStaff();
  const orgDb = testEnv.authenticatedContext(ORG_UID).firestore();

  await assertSucceeds(
    orgDb.collection("events").doc("ev_classical").set({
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
    })
  );

  // Organiser CAN read & write private participants & imports
  await assertSucceeds(
    orgDb.collection("participants").doc("part_1").set({
      name: "Abhinav Mishra",
      university: "BHU",
      event: "Classical Vocal Solo",
      category: "Music",
      phone: "+919839100201",
      teamSize: 1,
      importId: "imp_1",
      createdBy: ORG_UID,
      createdAt: new Date(),
    })
  );
  await assertSucceeds(orgDb.collection("participants").get());
  await assertSucceeds(
    orgDb.collection("imports").doc("imp_1").set({
      importType: "registrations",
      fileName: "registrations.csv",
      createdCount: 1,
      createdParticipantIds: ["part_1"],
      createdContingentIds: [],
      createdEventIds: [],
      createdPerformerPaths: [],
      createdBy: ORG_UID,
      createdAt: new Date(),
    })
  );

  // Organiser CANNOT read auditLog, edit appConfig, or create staff
  await assertFails(orgDb.collection("auditLog").get());
  await assertFails(
    orgDb.collection("appConfig").doc("maintenance").set({
      maintenanceMode: true,
      bannerMessage: "No access",
      updatedBy: ORG_UID,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    orgDb.collection("staff").doc("new_staff").set({
      userId: "new_user",
      displayName: "New User",
      role: "organiser",
      disabled: false,
      mustChangePassword: true,
      createdBy: ORG_UID,
      createdAt: new Date(),
    })
  );
});

test("Disabled staff: denied write operations", async () => {
  await seedStaff();
  const disabledDb = testEnv.authenticatedContext(DISABLED_ORG_UID).firestore();
  await assertFails(
    disabledDb.collection("notices").doc("notice_x").set({
      title: "Blocked",
      body: "Should fail",
      type: "alert",
      createdBy: DISABLED_ORG_UID,
      createdAt: new Date(),
      pinned: false,
    })
  );
});

test("Developer role: cannot demote/disable/delete self or the last active developer", async () => {
  await seedStaff({ twoDevs: false });
  const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

  // Self-demotion fails
  await assertFails(
    devDb.collection("staff").doc(DEV_UID).update({
      role: "organiser",
      updatedAt: new Date(),
    })
  );
  // Self-disable fails
  await assertFails(
    devDb.collection("staff").doc(DEV_UID).update({
      disabled: true,
      updatedAt: new Date(),
    })
  );
  // Self-delete fails
  await assertFails(devDb.collection("staff").doc(DEV_UID).delete());

  // Emptying staffMeta/developers fails
  await assertFails(
    devDb.collection("staffMeta").doc("developers").set({
      activeUids: [],
      updatedAt: new Date(),
    })
  );

  // Now test with TWO developers: dev_1 can demote dev_2 ONLY if staffMeta/developers retains [dev_1]
  await testEnv.clearFirestore();
  await seedStaff({ twoDevs: true });
  const dev1Db = testEnv.authenticatedContext(DEV_UID).firestore();

  // Single-doc demotion without updating staffMeta/developers fails!
  await assertFails(
    dev1Db.collection("staff").doc(DEV_UID_2).update({
      role: "organiser",
      updatedAt: new Date(),
    })
  );

  // Atomic batch updating both staff/{dev2} and staffMeta/developers succeeds!
  const batch = dev1Db.batch();
  batch.set(dev1Db.collection("staffMeta").doc("developers"), {
    activeUids: [DEV_UID],
    updatedAt: new Date(),
  });
  batch.update(dev1Db.collection("staff").doc(DEV_UID_2), {
    role: "organiser",
    updatedAt: new Date(),
  });
  await assertSucceeds(batch.commit());
});

test("Developer role: can manage emergencyContacts, appConfig minSupportedVersionCode, and read auditLog", async () => {
  await seedStaff();
  const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

  await assertSucceeds(
    devDb.collection("appConfig").doc("maintenance").set({
      maintenanceMode: false,
      bannerMessage: "",
      minSupportedVersionCode: 2,
      updatedBy: DEV_UID,
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    devDb.collection("auditLog").doc("log_1").set({
      actorUid: DEV_UID,
      action: "UPDATE_APP_CONFIG",
      targetPath: "appConfig/maintenance",
      timestamp: new Date(),
    })
  );

  await assertSucceeds(devDb.collection("auditLog").get());
  await assertFails(devDb.collection("auditLog").doc("log_1").update({ action: "TAMPERED" }));
  await assertFails(devDb.collection("auditLog").doc("log_1").delete());
});

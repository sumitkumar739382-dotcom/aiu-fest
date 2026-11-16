#!/usr/bin/env node
/**
 * Provision AIU Youth Fest staff accounts from a CSV file (offline Admin SDK, Spark-plan compatible).
 *
 * Usage:
 *   GOOGLE_APPLICATION_CREDENTIALS=./admin/serviceAccountKey.json \
 *   FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18 \
 *   node admin/create_staff.js [path/to/staff.csv]
 *
 * Writes generated temporary passwords to ./admin/generated_credentials_<timestamp>.csv
 * with 0600 permissions. Distribute privately and DELETE immediately afterwards.
 */

const fs = require("node:fs");
const path = require("node:path");
const admin = require("firebase-admin");
const {
  parseStaffCsv,
  generateRandomTempPassword,
} = require("./lib/staff_utils");

const csvPath = process.argv[2] || path.join(__dirname, "staff_sample.csv");
if (!fs.existsSync(csvPath)) {
  console.error(`CSV file not found: ${csvPath}`);
  process.exit(1);
}

admin.initializeApp();
const databaseId =
  process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18";
const db = admin.firestore();
if (databaseId && databaseId !== "(default)") {
  db.settings({ databaseId });
}

async function run() {
  const entries = parseStaffCsv(fs.readFileSync(csvPath, "utf8"));
  const results = [];

  for (const entry of entries) {
    const tempPassword = generateRandomTempPassword(10);
    let userRecord;
    let action = "CREATE_STAFF_ACCOUNT";

    try {
      userRecord = await admin.auth().getUserByEmail(entry.email);
      action = "UPDATE_STAFF_PROVISION";
      await admin.auth().updateUser(userRecord.uid, {
        password: tempPassword,
        displayName: entry.displayName,
        disabled: false,
      });
    } catch (err) {
      if (err.code === "auth/user-not-found") {
        userRecord = await admin.auth().createUser({
          email: entry.email,
          password: tempPassword,
          displayName: entry.displayName,
          disabled: false,
        });
      } else {
        throw err;
      }
    }

    await admin.auth().setCustomUserClaims(userRecord.uid, { role: entry.role });

    await db.collection("staff").doc(userRecord.uid).set(
      {
        userId: entry.localId,
        displayName: entry.displayName,
        email: entry.email,
        role: entry.role,
        disabled: false,
        mustChangePassword: true,
        createdBy: "admin_cli_script",
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    await db.collection("auditLog").add({
      actorUid: "admin_cli_script",
      action,
      targetPath: `staff/${userRecord.uid}`,
      details: `${entry.localId} (${entry.role})`,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
    });

    results.push({
      uid: userRecord.uid,
      userId: entry.localId,
      email: entry.email,
      role: entry.role,
      tempPassword,
    });
    console.log(`[OK] ${entry.email} -> role=${entry.role} (uid=${userRecord.uid})`);
  }

  // Sync authoritative active developer UID list
  const devsSnap = await db
    .collection("staff")
    .where("role", "==", "developer")
    .where("disabled", "==", false)
    .get();
  const activeUids = devsSnap.docs.map((d) => d.id);
  if (activeUids.length > 0) {
    await db.collection("staffMeta").doc("developers").set({
      activeUids,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }

  const outFile = path.join(__dirname, `generated_credentials_${Date.now()}.csv`);
  const csvOut = [
    "userId,authEmail,role,tempPassword,mustChangePassword",
    ...results.map((r) => `${r.userId},${r.email},${r.role},"${r.tempPassword}",true`),
  ].join("\n");
  fs.writeFileSync(outFile, `${csvOut}\n`, { mode: 0o600 });

  console.log(`\nCredentials saved to: ${outFile}`);
  console.warn("SECURITY WARNING: Send each password privately to its owner and DELETE this file immediately after distribution.");
}

run()
  .then(() => process.exit(0))
  .catch((err) => {
    console.error("create_staff failed:", err.message || err);
    process.exit(1);
  });

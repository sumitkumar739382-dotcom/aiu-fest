#!/usr/bin/env node
/**
 * Enable or disable a staff account in Firebase Auth + Firestore (refuses disabling the last active developer).
 *
 * Usage:
 *   GOOGLE_APPLICATION_CREDENTIALS=./admin/serviceAccountKey.json \
 *   FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18 \
 *   node admin/disable_staff.js <userId_or_email> [--enable]
 */

const admin = require("firebase-admin");
const { resolveAuthEmail, checkLastDeveloperRemoval } = require("./lib/staff_utils");

const args = process.argv.slice(2);
const targetArg = args.find((a) => !a.startsWith("--"));
const enableMode = args.includes("--enable");
const disabled = !enableMode;

if (!targetArg) {
  console.error("Usage: node admin/disable_staff.js <userId_or_email> [--enable]");
  process.exit(1);
}

const { localId, email } = resolveAuthEmail(targetArg);

admin.initializeApp();
const databaseId =
  process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18";
const db = admin.firestore();
if (databaseId && databaseId !== "(default)") {
  db.settings({ databaseId });
}

async function run() {
  const userRecord = await admin.auth().getUserByEmail(email);
  const staffRef = db.collection("staff").doc(userRecord.uid);
  const staffSnap = await staffRef.get();
  const staffData = staffSnap.data();

  if (disabled && staffData?.role === "developer") {
    const devsSnap = await db
      .collection("staff")
      .where("role", "==", "developer")
      .where("disabled", "==", false)
      .get();
    const activeDevUids = devsSnap.docs.map((d) => d.id);
    const guard = checkLastDeveloperRemoval(activeDevUids, userRecord.uid, false);
    if (!guard.allowed) {
      throw new Error(guard.reason);
    }
  }

  await admin.auth().updateUser(userRecord.uid, { disabled });
  await staffRef.update({
    disabled,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  // Refresh authoritative active developer list
  const refreshedDevs = await db
    .collection("staff")
    .where("role", "==", "developer")
    .where("disabled", "==", false)
    .get();
  const activeUids = refreshedDevs.docs.map((d) => d.id);
  if (activeUids.length > 0) {
    await db.collection("staffMeta").doc("developers").set({
      activeUids,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }

  await db.collection("auditLog").add({
    actorUid: "admin_cli_script",
    action: disabled ? "DISABLE_STAFF_ACCOUNT" : "ENABLE_STAFF_ACCOUNT",
    targetPath: `staff/${userRecord.uid}`,
    details: `${localId} disabled=${disabled}`,
    timestamp: admin.firestore.FieldValue.serverTimestamp(),
  });

  console.log(`${disabled ? "Disabled" : "Enabled"} staff account: ${email} (uid=${userRecord.uid})`);
}

run()
  .then(() => process.exit(0))
  .catch((err) => {
    console.error("disable_staff failed:", err.message || err);
    process.exit(1);
  });

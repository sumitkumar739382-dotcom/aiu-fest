#!/usr/bin/env node
/**
 * Reset a staff member's password to a fresh 10-character temporary password and force change on next login.
 *
 * Usage:
 *   GOOGLE_APPLICATION_CREDENTIALS=./admin/serviceAccountKey.json \
 *   FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18 \
 *   node admin/reset_password.js <userId_or_email>
 */

const admin = require("firebase-admin");
const { resolveAuthEmail, generateRandomTempPassword } = require("./lib/staff_utils");

const targetArg = process.argv[2];
if (!targetArg) {
  console.error("Usage: node admin/reset_password.js <userId_or_email>");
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
  const newTempPassword = generateRandomTempPassword(10);

  await admin.auth().updateUser(userRecord.uid, { password: newTempPassword });
  await admin.auth().revokeRefreshTokens(userRecord.uid);
  await db.collection("staff").doc(userRecord.uid).update({
    mustChangePassword: true,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  await db.collection("auditLog").add({
    actorUid: "admin_cli_script",
    action: "RESET_STAFF_PASSWORD",
    targetPath: `staff/${userRecord.uid}`,
    details: `${localId} (temporary password issued)`,
    timestamp: admin.firestore.FieldValue.serverTimestamp(),
  });

  console.log(`Password reset for ${email} (uid=${userRecord.uid})`);
  console.log(`Temporary password: ${newTempPassword}`);
  console.log("User must change password on next login. Deliver privately and clear terminal history.");
}

run()
  .then(() => process.exit(0))
  .catch((err) => {
    console.error("reset_password failed:", err.message || err);
    process.exit(1);
  });

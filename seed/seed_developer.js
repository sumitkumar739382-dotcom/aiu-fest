#!/usr/bin/env node
/**
 * First-Developer & Sample Data Seed Script for AIU Youth Fest (Spandan BHU).
 *
 * Usage:
 *   GOOGLE_APPLICATION_CREDENTIALS=./seed/serviceAccountKey.json \
 *   FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18 \
 *   node seed/seed_developer.js <userId_or_full_email> <password> [displayName]
 *
 * Example:
 *   node seed/seed_developer.js sumit_kcc StrongTempPass#26 "Sumit Kumar (KCC)"
 */

const fs = require("node:fs");
const path = require("node:path");
const admin = require("firebase-admin");

const [, , userIdArg, passwordArg, displayNameArg] = process.argv;

if (!userIdArg || !passwordArg) {
  console.error("Usage: node seed/seed_developer.js <userId> <password> [displayName]");
  process.exit(1);
}

const INTERNAL_DOMAIN = "aiuBHU.internal";
const trimmed = userIdArg.trim();
const normalizedUserId = (trimmed.includes("@") ? trimmed.split("@")[0] : trimmed).toLowerCase();

if (!/^[a-z0-9._-]{2,64}$/.test(normalizedUserId)) {
  console.error("Invalid userId: must be 2-64 alphanumeric, dot, underscore, or hyphen characters.");
  process.exit(1);
}
if (passwordArg.length < 8) {
  console.error("Password must be at least 8 characters.");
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
  const email = `${normalizedUserId}@${INTERNAL_DOMAIN}`;
  let userRecord;
  try {
    userRecord = await admin.auth().getUserByEmail(email);
    await admin.auth().updateUser(userRecord.uid, { password: passwordArg, disabled: false });
    console.log(`Updated existing developer Auth user: ${email} (${userRecord.uid})`);
  } catch (err) {
    if (err.code === "auth/user-not-found") {
      userRecord = await admin.auth().createUser({
        email,
        password: passwordArg,
        displayName: displayNameArg || normalizedUserId,
        disabled: false,
      });
      console.log(`Created developer Auth user: ${email} (${userRecord.uid})`);
    } else {
      throw err;
    }
  }

  await admin.auth().setCustomUserClaims(userRecord.uid, { role: "developer" });
  await db.collection("staff").doc(userRecord.uid).set({
    userId: normalizedUserId,
    displayName: displayNameArg || "KCC Lead Developer",
    email,
    role: "developer",
    disabled: false,
    mustChangePassword: false,
    createdBy: "seed_script",
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  // Ensure authoritative active developer set exists in staffMeta/developers
  const activeDevsSnap = await db
    .collection("staff")
    .where("role", "==", "developer")
    .where("disabled", "==", false)
    .get();
  const activeUids = Array.from(new Set([userRecord.uid, ...activeDevsSnap.docs.map((d) => d.id)]));
  await db.collection("staffMeta").doc("developers").set({
    activeUids,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  const samplePath = path.join(__dirname, "..", "app", "src", "main", "assets", "sample_fest_data.json");
  if (fs.existsSync(samplePath)) {
    const sample = JSON.parse(fs.readFileSync(samplePath, "utf8"));
    const batch = db.batch();

    for (const v of sample.venues || []) {
      const { id, ...rest } = v;
      batch.set(db.collection("venues").doc(id), {
        ...rest,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
    for (const e of sample.events || []) {
      const { id, ...rest } = e;
      batch.set(db.collection("events").doc(id), {
        ...rest,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
    const performersByEvent = sample.performers || {};
    for (const [eventId, list] of Object.entries(performersByEvent)) {
      for (const perf of list || []) {
        const { id, notes, ...rest } = perf;
        batch.set(db.collection("events").doc(eventId).collection("performers").doc(id), rest);
      }
    }
    for (const n of sample.notices || []) {
      const { id, createdAtMillis, ...rest } = n;
      batch.set(db.collection("notices").doc(id), {
        ...rest,
        createdBy: userRecord.uid,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
    for (const c of sample.contingents || []) {
      const { id, ...rest } = c;
      batch.set(db.collection("contingents").doc(id), {
        ...rest,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
    for (const ec of sample.emergencyContacts || []) {
      const { id, ...rest } = ec;
      batch.set(db.collection("emergencyContacts").doc(id), rest);
    }
    for (const hl of sample.highlights || []) {
      const { id, ...rest } = hl;
      batch.set(db.collection("highlights").doc(id), rest);
    }

    batch.set(db.collection("appConfig").doc("maintenance"), {
      maintenanceMode: false,
      bannerMessage: "",
      minSupportedVersionCode: 1,
      updatedBy: userRecord.uid,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    await batch.commit();
    console.log("Seeded Spandan BHU sample data to Firestore.");
  }
}

run()
  .then(() => {
    console.log("Seed complete.");
    process.exit(0);
  })
  .catch((err) => {
    console.error("Seed failed:", err);
    process.exit(1);
  });

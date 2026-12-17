import * as admin from "firebase-admin";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onDocumentCreated } from "firebase-functions/v2/firestore";

admin.initializeApp();

const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18";
const db = admin.firestore();
if (DATABASE_ID && DATABASE_ID !== "(default)") {
  db.settings({ databaseId: DATABASE_ID });
}

const INTERNAL_DOMAIN = "aiuBHU.internal";
type StaffRole = "official" | "organiser" | "developer";

function toSyntheticEmail(userId: string): string {
  const trimmed = userId.trim();
  const local = trimmed.includes("@") ? trimmed.split("@")[0].toLowerCase() : trimmed.toLowerCase();
  if (!/^[a-z0-9._-]{2,64}$/.test(local)) {
    throw new HttpsError("invalid-argument", "Invalid Staff User ID format.");
  }
  return `${local}@${INTERNAL_DOMAIN}`;
}

async function assertCallerIsDeveloper(auth: { uid: string; token: Record<string, unknown> } | undefined): Promise<string> {
  if (!auth) {
    throw new HttpsError("unauthenticated", "Staff authentication is required.");
  }
  const staffSnap = await db.collection("staff").doc(auth.uid).get();
  const data = staffSnap.data();
  if (!staffSnap.exists || data?.disabled === true || data?.role !== "developer") {
    throw new HttpsError("permission-denied", "Active Developer privileges required.");
  }
  return auth.uid;
}

async function assertCallerIsOrganiserOrDeveloper(auth: { uid: string; token: Record<string, unknown> } | undefined): Promise<string> {
  if (!auth) {
    throw new HttpsError("unauthenticated", "Staff authentication is required.");
  }
  const staffSnap = await db.collection("staff").doc(auth.uid).get();
  const data = staffSnap.data();
  if (!staffSnap.exists || data?.disabled === true || !["organiser", "developer"].includes(data?.role)) {
    throw new HttpsError("permission-denied", "Organiser or Developer privileges required.");
  }
  return auth.uid;
}

async function syncActiveDeveloperMeta(): Promise<string[]> {
  const devsSnap = await db.collection("staff")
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
  return activeUids;
}

async function writeAuditLog(actorUid: string, action: string, targetPath: string, details?: string) {
  await db.collection("auditLog").add({
    actorUid,
    action,
    targetPath,
    details: details ?? "",
    timestamp: admin.firestore.FieldValue.serverTimestamp(),
  });
}

export const createStaffAccount = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { userId, tempPassword, displayName, role } = request.data as {
    userId: string;
    tempPassword: string;
    displayName: string;
    role: StaffRole;
  };

  if (!tempPassword || tempPassword.length < 8) {
    throw new HttpsError("invalid-argument", "Temporary password must be at least 8 characters.");
  }
  if (!["official", "organiser", "developer"].includes(role)) {
    throw new HttpsError("invalid-argument", "Role must be 'official', 'organiser', or 'developer'.");
  }

  const email = toSyntheticEmail(userId);
  const localId = email.split("@")[0];
  const userRecord = await admin.auth().createUser({
    email,
    password: tempPassword,
    displayName: displayName || localId,
    disabled: false,
  });

  await admin.auth().setCustomUserClaims(userRecord.uid, { role });

  await db.collection("staff").doc(userRecord.uid).set({
    userId: localId,
    displayName: (displayName || localId).trim(),
    email,
    role,
    disabled: false,
    mustChangePassword: true,
    createdBy: actorUid,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  if (role === "developer") {
    await syncActiveDeveloperMeta();
  }

  await writeAuditLog(actorUid, "CREATE_STAFF_ACCOUNT", `staff/${userRecord.uid}`, `${localId} (${role})`);
  return { uid: userRecord.uid, userId: localId, role };
});

export const updateStaffRole = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid, role } = request.data as { targetUid: string; role: StaffRole };

  if (!["official", "organiser", "developer"].includes(role)) {
    throw new HttpsError("invalid-argument", "Invalid role.");
  }
  if (targetUid === actorUid && role !== "developer") {
    throw new HttpsError("failed-precondition", "Cannot demote your own developer account.");
  }

  const targetSnap = await db.collection("staff").doc(targetUid).get();
  if (!targetSnap.exists) {
    throw new HttpsError("not-found", "Staff document not found.");
  }
  const targetData = targetSnap.data();
  if (targetData?.role === "developer" && targetData?.disabled === false && role !== "developer") {
    const activeDevs = await db.collection("staff").where("role", "==", "developer").where("disabled", "==", false).get();
    if (activeDevs.size <= 1) {
      throw new HttpsError("failed-precondition", "Cannot demote the last active developer.");
    }
  }

  await admin.auth().setCustomUserClaims(targetUid, { role });
  await db.collection("staff").doc(targetUid).update({
    role,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  await syncActiveDeveloperMeta();

  await writeAuditLog(actorUid, "UPDATE_STAFF_ROLE", `staff/${targetUid}`, `role=${role}`);
  return { success: true };
});

export const setStaffDisabled = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid, disabled } = request.data as { targetUid: string; disabled: boolean };

  if (targetUid === actorUid && disabled) {
    throw new HttpsError("failed-precondition", "Cannot disable your own active developer account.");
  }
  const targetSnap = await db.collection("staff").doc(targetUid).get();
  if (!targetSnap.exists) {
    throw new HttpsError("not-found", "Staff document not found.");
  }
  const targetData = targetSnap.data();
  if (disabled && targetData?.role === "developer" && targetData?.disabled === false) {
    const activeDevs = await db.collection("staff").where("role", "==", "developer").where("disabled", "==", false).get();
    if (activeDevs.size <= 1) {
      throw new HttpsError("failed-precondition", "Cannot disable the last active developer.");
    }
  }

  await admin.auth().updateUser(targetUid, { disabled });
  await db.collection("staff").doc(targetUid).update({
    disabled,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  await syncActiveDeveloperMeta();

  await writeAuditLog(actorUid, "SET_STAFF_DISABLED", `staff/${targetUid}`, `disabled=${disabled}`);
  return { success: true };
});

export const resetStaffPassword = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid, newTempPassword } = request.data as { targetUid: string; newTempPassword: string };

  if (!newTempPassword || newTempPassword.length < 8) {
    throw new HttpsError("invalid-argument", "Password must be at least 8 characters.");
  }

  await admin.auth().updateUser(targetUid, { password: newTempPassword });
  await db.collection("staff").doc(targetUid).update({
    mustChangePassword: true,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  await writeAuditLog(actorUid, "RESET_STAFF_PASSWORD", `staff/${targetUid}`);
  return { success: true };
});

export const deleteStaffAccount = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid } = request.data as { targetUid: string };

  if (targetUid === actorUid) {
    throw new HttpsError("failed-precondition", "Cannot delete your own active developer account.");
  }

  const targetSnap = await db.collection("staff").doc(targetUid).get();
  const targetData = targetSnap.data();
  if (targetData?.role === "developer" && targetData?.disabled === false) {
    const activeDevs = await db.collection("staff").where("role", "==", "developer").where("disabled", "==", false).get();
    if (activeDevs.size <= 1) {
      throw new HttpsError("failed-precondition", "Cannot delete the last active developer.");
    }
  }

  await admin.auth().deleteUser(targetUid);
  await db.collection("staff").doc(targetUid).delete();
  await syncActiveDeveloperMeta();
  await writeAuditLog(actorUid, "DELETE_STAFF_ACCOUNT", `staff/${targetUid}`);
  return { success: true };
});

export const sendCustomPushNotification = onCall(async (request) => {
  const actorUid = await assertCallerIsOrganiserOrDeveloper(request.auth);
  const { title, body, topic, highPriority, noticeId, eventId } = request.data as {
    title: string;
    body: string;
    topic: string;
    highPriority?: boolean;
    noticeId?: string;
    eventId?: string;
  };

  if (!title || !body || !topic) {
    throw new HttpsError("invalid-argument", "title, body, and topic are required.");
  }

  const messageId = await admin.messaging().send({
    topic,
    notification: { title, body },
    data: {
      noticeId: noticeId ?? "",
      eventId: eventId ?? "",
    },
    android: {
      priority: highPriority ? "high" : "normal",
    },
    apns: {
      headers: {
        "apns-priority": highPriority ? "10" : "5",
      },
    },
  });

  await writeAuditLog(actorUid, "SEND_PUSH_NOTIFICATION", `topics/${topic}`, title);
  return { messageId };
});

export const onNoticeCreatedSendPush = onDocumentCreated(
  {
    document: "notices/{noticeId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const noticeId = event.params.noticeId;
    const type = String(data.type || "general");
    const isAlert = type === "alert";
    const topic = isAlert
      ? "alerts"
      : type === "event" && data.eventId
      ? `event_${data.eventId}`
      : "all";

    await admin.messaging().send({
      topic,
      notification: {
        title: String(data.title || "AIU Youth Fest Notice"),
        body: String(data.body || ""),
      },
      data: {
        noticeId,
        eventId: String(data.eventId || ""),
        type,
      },
      android: {
        priority: isAlert ? "high" : "normal",
      },
      apns: {
        headers: {
          "apns-priority": isAlert ? "10" : "5",
        },
      },
    });
  }
);

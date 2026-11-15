import * as admin from "firebase-admin";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onDocumentCreated } from "firebase-functions/v2/firestore";

admin.initializeApp();

const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18";
const db = admin.firestore();
if (DATABASE_ID && DATABASE_ID !== "(default)") {
  db.settings({ databaseId: DATABASE_ID });
}

const INTERNAL_DOMAIN = "aiufest.internal";

function toSyntheticEmail(userId: string): string {
  const normalized = userId.trim().toLowerCase();
  if (!/^[a-z0-9._-]{2,64}$/.test(normalized)) {
    throw new HttpsError("invalid-argument", "Invalid Staff User ID format.");
  }
  return `${normalized}@${INTERNAL_DOMAIN}`;
}

async function assertCallerIsDeveloper(auth: { uid: string; token: Record<string, unknown> } | undefined): Promise<string> {
  if (!auth) {
    throw new HttpsError("unauthenticated", "Staff authentication is required.");
  }
  if (auth.token.role === "developer") {
    return auth.uid;
  }
  const staffSnap = await db.collection("staff").doc(auth.uid).get();
  const data = staffSnap.data();
  if (!staffSnap.exists || data?.disabled === true || data?.role !== "developer") {
    throw new HttpsError("permission-denied", "Developer privileges required.");
  }
  return auth.uid;
}

async function assertCallerIsOrganiserOrDeveloper(auth: { uid: string; token: Record<string, unknown> } | undefined): Promise<string> {
  if (!auth) {
    throw new HttpsError("unauthenticated", "Staff authentication is required.");
  }
  if (auth.token.role === "developer" || auth.token.role === "organiser") {
    return auth.uid;
  }
  const staffSnap = await db.collection("staff").doc(auth.uid).get();
  const data = staffSnap.data();
  if (!staffSnap.exists || data?.disabled === true || !["organiser", "developer"].includes(data?.role)) {
    throw new HttpsError("permission-denied", "Organiser or Developer privileges required.");
  }
  return auth.uid;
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
    role: "organiser" | "developer";
  };

  if (!tempPassword || tempPassword.length < 8) {
    throw new HttpsError("invalid-argument", "Temporary password must be at least 8 characters.");
  }
  if (role !== "organiser" && role !== "developer") {
    throw new HttpsError("invalid-argument", "Role must be 'organiser' or 'developer'.");
  }

  const email = toSyntheticEmail(userId);
  const userRecord = await admin.auth().createUser({
    email,
    password: tempPassword,
    displayName: displayName || userId,
    disabled: false,
  });

  await admin.auth().setCustomUserClaims(userRecord.uid, { role });

  await db.collection("staff").doc(userRecord.uid).set({
    userId: userId.trim().toLowerCase(),
    displayName: (displayName || userId).trim(),
    email,
    role,
    disabled: false,
    mustChangePassword: true,
    createdBy: actorUid,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  await writeAuditLog(actorUid, "CREATE_STAFF_ACCOUNT", `staff/${userRecord.uid}`, `${userId} (${role})`);
  return { uid: userRecord.uid, userId: userId.trim().toLowerCase(), role };
});

export const updateStaffRole = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid, role } = request.data as { targetUid: string; role: "organiser" | "developer" };

  if (role !== "organiser" && role !== "developer") {
    throw new HttpsError("invalid-argument", "Invalid role.");
  }

  await admin.auth().setCustomUserClaims(targetUid, { role });
  await db.collection("staff").doc(targetUid).update({
    role,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  await writeAuditLog(actorUid, "UPDATE_STAFF_ROLE", `staff/${targetUid}`, `role=${role}`);
  return { success: true };
});

export const setStaffDisabled = onCall(async (request) => {
  const actorUid = await assertCallerIsDeveloper(request.auth);
  const { targetUid, disabled } = request.data as { targetUid: string; disabled: boolean };

  await admin.auth().updateUser(targetUid, { disabled });
  await db.collection("staff").doc(targetUid).update({
    disabled,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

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

  await admin.auth().deleteUser(targetUid);
  await db.collection("staff").doc(targetUid).delete();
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

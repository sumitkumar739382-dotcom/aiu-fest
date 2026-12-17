import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  onSnapshot,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
  type Unsubscribe,
} from 'firebase/firestore';
import { auth, db, ENABLE_SAMPLE_FALLBACK } from './firebase';
import { enrichEventWithBrochure, enrichVenueWithBrochure, getBundledSampleBundle } from './officialContent';
import type {
  AppConfig,
  AuditLogEntry,
  Contingent,
  EmergencyContact,
  FestEvent,
  GalleryItem,
  Highlight,
  ImportBatchRecord,
  Notice,
  ParticipantRecord,
  Performer,
  StaffMember,
  Venue,
} from '../types/fest';
import type { RegistrationImportPreview, ScheduleImportPreview } from './tabularImport';

function requireDb() {
  if (!db) throw new Error('Firebase Firestore is unavailable.');
  return db;
}

function requireUid(): string {
  const uid = auth?.currentUser?.uid;
  if (!uid) throw new Error('Staff authentication is required.');
  return uid;
}

function slugId(prefix: string, seed: string): string {
  const cleaned = seed
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 48);
  const rand = Math.random().toString(36).slice(2, 6);
  return `${prefix}_${cleaned || 'item'}_${rand}`.slice(0, 120);
}

async function commitOpsInBatches(ops: Array<(batch: ReturnType<typeof writeBatch>) => void>) {
  const firestore = requireDb();
  for (let i = 0; i < ops.length; i += 400) {
    const batch = writeBatch(firestore);
    for (const op of ops.slice(i, i + 400)) {
      op(batch);
    }
    await batch.commit();
  }
}

export async function writeAuditLog(action: string, targetPath: string, details?: string) {
  if (!db || !auth?.currentUser?.uid) return;
  const logRef = doc(collection(db, 'auditLog'));
  await setDoc(logRef, {
    actorUid: auth.currentUser.uid,
    action,
    targetPath,
    ...(details ? { details: details.slice(0, 1000) } : {}),
    timestamp: serverTimestamp(),
  });
}

export function observeEvents(onData: (events: FestEvent[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.events : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'events'),
    (snap) => {
      const list = snap.docs
        .map((d) => enrichEventWithBrochure({ id: d.id, ...(d.data() as Omit<FestEvent, 'id'>) }))
        .sort((a, b) => (a.day || 99) - (b.day || 99) || a.title.localeCompare(b.title));
      if (list.length === 0 && ENABLE_SAMPLE_FALLBACK) {
        onData(sample.events);
      } else {
        onData(list);
      }
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) {
        onData(sample.events);
      } else {
        onError(err.message);
      }
    },
  );
}

export function observePerformers(
  eventId: string,
  onData: (performers: Performer[]) => void,
): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db || !eventId) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.performersByEvent[eventId] || [] : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'events', eventId, 'performers'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<Performer, 'id'>) }))
        .sort((a, b) => (a.order ?? 999) - (b.order ?? 999));
      if (list.length === 0 && ENABLE_SAMPLE_FALLBACK) {
        onData(sample.performersByEvent[eventId] || []);
      } else {
        onData(list);
      }
    },
    () => {
      onData(ENABLE_SAMPLE_FALLBACK ? sample.performersByEvent[eventId] || [] : []);
    },
  );
}

export function observeVenues(onData: (venues: Venue[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.venues : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'venues'),
    (snap) => {
      const list = snap.docs
        .map((d) => enrichVenueWithBrochure({ id: d.id, ...(d.data() as Omit<Venue, 'id'>) }))
        .sort((a, b) => a.name.localeCompare(b.name));
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.venues : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.venues);
      else onError(err.message);
    },
  );
}

export function observeNotices(onData: (notices: Notice[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.notices : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'notices'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<Notice, 'id'>) }))
        .sort((a, b) => {
          if (Boolean(a.pinned) !== Boolean(b.pinned)) return a.pinned ? -1 : 1;
          const aSec = (a.createdAt as { seconds?: number } | undefined)?.seconds ?? 0;
          const bSec = (b.createdAt as { seconds?: number } | undefined)?.seconds ?? 0;
          return bSec - aSec;
        });
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.notices : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.notices);
      else onError(err.message);
    },
  );
}

export function observeContingents(onData: (items: Contingent[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.contingents : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'contingents'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<Contingent, 'id'>) }))
        .sort((a, b) => a.universityName.localeCompare(b.universityName));
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.contingents : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.contingents);
      else onError(err.message);
    },
  );
}

export function observeEmergencyContacts(
  onData: (items: EmergencyContact[]) => void,
  onError: (msg: string) => void,
): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.emergencyContacts : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'emergencyContacts'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<EmergencyContact, 'id'>) }))
        .sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.emergencyContacts : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.emergencyContacts);
      else onError(err.message);
    },
  );
}

export function observeHighlights(onData: (items: Highlight[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.highlights : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'highlights'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<Highlight, 'id'>) }))
        .sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.highlights : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.highlights);
      else onError(err.message);
    },
  );
}

export function observeGallery(onData: (items: GalleryItem[]) => void, onError: (msg: string) => void): Unsubscribe {
  const sample = getBundledSampleBundle();
  if (!db) {
    onData(ENABLE_SAMPLE_FALLBACK ? sample.gallery : []);
    return () => {};
  }
  return onSnapshot(
    collection(db, 'gallery'),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<GalleryItem, 'id'>) }))
        .sort((a, b) => (a.day ?? 1) - (b.day ?? 1) || (a.order ?? 0) - (b.order ?? 0));
      onData(list.length === 0 && ENABLE_SAMPLE_FALLBACK ? sample.gallery : list);
    },
    (err) => {
      if (ENABLE_SAMPLE_FALLBACK) onData(sample.gallery);
      else onError(err.message);
    },
  );
}

export function observeAppConfig(onData: (cfg: AppConfig) => void): Unsubscribe {
  const fallback: AppConfig = {
    id: 'maintenance',
    maintenanceMode: false,
    bannerMessage: '',
    minSupportedVersionCode: 1,
    updatedBy: '',
  };
  if (!db) {
    onData(fallback);
    return () => {};
  }
  return onSnapshot(
    doc(db, 'appConfig', 'maintenance'),
    (snap) => {
      if (snap.exists()) {
        onData({ id: snap.id, ...(snap.data() as Omit<AppConfig, 'id'>) });
      } else {
        onData(fallback);
      }
    },
    () => onData(fallback),
  );
}

export function observeStaffMember(uid: string, onData: (member: StaffMember | null) => void): Unsubscribe {
  if (!db) {
    onData(null);
    return () => {};
  }
  return onSnapshot(
    doc(db, 'staff', uid),
    (snap) => {
      if (snap.exists()) {
        onData({ id: snap.id, ...(snap.data() as Omit<StaffMember, 'id'>) });
      } else {
        onData(null);
      }
    },
    () => onData(null),
  );
}

export function observeAllStaff(onData: (items: StaffMember[]) => void): Unsubscribe {
  if (!db) return () => {};
  return onSnapshot(
    collection(db, 'staff'),
    (snap) => {
      onData(
        snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<StaffMember, 'id'>) }))
          .sort((a, b) => a.userId.localeCompare(b.userId)),
      );
    },
    () => onData([]),
  );
}

export function observeAuditLogs(onData: (items: AuditLogEntry[]) => void): Unsubscribe {
  if (!db) return () => {};
  return onSnapshot(
    collection(db, 'auditLog'),
    (snap) => {
      onData(
        snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<AuditLogEntry, 'id'>) }))
          .sort((a, b) => {
            const aSec = (a.timestamp as { seconds?: number } | undefined)?.seconds ?? 0;
            const bSec = (b.timestamp as { seconds?: number } | undefined)?.seconds ?? 0;
            return bSec - aSec;
          }),
      );
    },
    () => onData([]),
  );
}

export function observeParticipants(onData: (items: ParticipantRecord[]) => void): Unsubscribe {
  if (!db) return () => {};
  return onSnapshot(
    collection(db, 'participants'),
    (snap) => {
      onData(
        snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<ParticipantRecord, 'id'>) }))
          .sort((a, b) => a.university.localeCompare(b.university) || a.name.localeCompare(b.name)),
      );
    },
    () => onData([]),
  );
}

export function observeImportBatches(onData: (items: ImportBatchRecord[]) => void): Unsubscribe {
  if (!db) return () => {};
  return onSnapshot(
    collection(db, 'imports'),
    (snap) => {
      onData(
        snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<ImportBatchRecord, 'id'>) }))
          .sort((a, b) => {
            const aSec = (a.createdAt as { seconds?: number } | undefined)?.seconds ?? 0;
            const bSec = (b.createdAt as { seconds?: number } | undefined)?.seconds ?? 0;
            return bSec - aSec;
          }),
      );
    },
    () => onData([]),
  );
}

export async function recordStaffLoginTimestamp(uid: string) {
  if (!db) return;
  await updateDoc(doc(db, 'staff', uid), {
    lastLoginAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }).catch(() => undefined);
}

export async function completeInitialPasswordChange(uid: string) {
  const firestore = requireDb();
  const ref = doc(firestore, 'staff', uid);
  await updateDoc(ref, {
    mustChangePassword: false,
    updatedAt: serverTimestamp(),
  });
  await writeAuditLog('CHANGE_INITIAL_PASSWORD', `staff/${uid}`, 'Staff completed first-login password change');
}

export async function upsertEvent(event: FestEvent) {
  requireUid();
  const firestore = requireDb();
  const isCreate = !event.id;
  const ref = isCreate ? doc(collection(firestore, 'events')) : doc(firestore, 'events', event.id);
  const payload = {
    title: event.title.trim(),
    description: event.description.trim() || 'Kashi Yuva Mahotsav competition.',
    category: event.category,
    day: Math.min(10, Math.max(1, event.day || 1)),
    startTime: event.startTime.trim() || '10:00 AM',
    durationMin: Math.min(600, Math.max(10, event.durationMin || 60)),
    venueId: event.venueId.trim(),
    rules: event.rules.trim(),
    judgingCriteria: event.judgingCriteria.trim() || 'Standard AIU rubric',
    coordinatorName: event.coordinatorName.trim() || 'Cultural Co-ordinator Desk',
    coordinatorPhone: event.coordinatorPhone.trim() || '7985735729',
    createdAt: event.createdAt ?? serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  await setDoc(ref, payload);
  await writeAuditLog(isCreate ? 'CREATE_EVENT' : 'UPDATE_EVENT', `events/${ref.id}`, event.title);
}

export async function deleteEvent(eventId: string) {
  requireUid();
  const firestore = requireDb();
  await deleteDoc(doc(firestore, 'events', eventId));
  await writeAuditLog('DELETE_EVENT', `events/${eventId}`);
}

export async function upsertPerformer(eventId: string, performer: Performer) {
  requireUid();
  const firestore = requireDb();
  const isCreate = !performer.id;
  const col = collection(firestore, 'events', eventId, 'performers');
  const ref = isCreate ? doc(col) : doc(col, performer.id);
  const safeStatus = ['upcoming', 'live', 'done'].includes(performer.status.toLowerCase())
    ? performer.status.toLowerCase()
    : 'upcoming';
  await setDoc(ref, {
    order: Math.min(500, Math.max(1, performer.order || 1)),
    name: performer.name.trim(),
    university: performer.university.trim(),
    startTime: performer.startTime.trim(),
    endTime: performer.endTime.trim(),
    status: safeStatus,
    ...(performer.notes ? { notes: performer.notes } : {}),
  });
  await writeAuditLog(
    isCreate ? 'CREATE_PERFORMER' : 'UPDATE_PERFORMER',
    `events/${eventId}/performers/${ref.id}`,
    `#${performer.order} ${performer.name} (${safeStatus})`,
  );
}

export async function deletePerformer(eventId: string, performerId: string) {
  requireUid();
  const firestore = requireDb();
  await deleteDoc(doc(firestore, 'events', eventId, 'performers', performerId));
  await writeAuditLog('DELETE_PERFORMER', `events/${eventId}/performers/${performerId}`);
}

export async function reorderPerformers(eventId: string, ordered: Performer[]) {
  requireUid();
  const firestore = requireDb();
  const batch = writeBatch(firestore);
  ordered.forEach((p, idx) => {
    if (p.id) {
      batch.update(doc(firestore, 'events', eventId, 'performers', p.id), { order: idx + 1 });
    }
  });
  await batch.commit();
  await writeAuditLog('REORDER_PERFORMERS', `events/${eventId}/performers`, `Reordered ${ordered.length} slots`);
}

export async function upsertVenue(venue: Venue) {
  requireUid();
  const firestore = requireDb();
  const isCreate = !venue.id;
  const ref = isCreate ? doc(collection(firestore, 'venues')) : doc(firestore, 'venues', venue.id);
  await setDoc(ref, {
    name: venue.name.trim(),
    description: venue.description.trim() || 'Kashi Yuva Mahotsav Campus Venue at BHU',
    capacity: Math.min(100000, Math.max(10, venue.capacity || 200)),
    facilities: venue.facilities || [],
    liveStatus: ['Open', 'In Progress', 'Crowded', 'Closed'].includes(venue.liveStatus) ? venue.liveStatus : 'Open',
    lat: venue.lat,
    lng: venue.lng,
    mapX: Math.min(1, Math.max(0, venue.mapX)),
    mapY: Math.min(1, Math.max(0, venue.mapY)),
    howToReach: venue.howToReach.trim(),
    directions: (venue.directions || []).map((d) => ({ from: d.from, steps: d.steps })),
    createdAt: venue.createdAt ?? serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await writeAuditLog(isCreate ? 'CREATE_VENUE' : 'UPDATE_VENUE', `venues/${ref.id}`, venue.name);
}

export async function postNotice(notice: Notice) {
  const uid = requireUid();
  const firestore = requireDb();
  const isCreate = !notice.id;
  const ref = isCreate ? doc(collection(firestore, 'notices')) : doc(firestore, 'notices', notice.id);
  await setDoc(ref, {
    title: notice.title.trim(),
    body: notice.body.trim(),
    type: notice.type,
    ...(notice.eventId ? { eventId: notice.eventId } : {}),
    createdBy: notice.createdBy || uid,
    createdAt: notice.createdAt ?? serverTimestamp(),
    pinned: Boolean(notice.pinned),
  });
  await writeAuditLog(isCreate ? 'POST_NOTICE' : 'UPDATE_NOTICE', `notices/${ref.id}`, `${notice.type}: ${notice.title}`);
}

export async function deleteNotice(noticeId: string) {
  requireUid();
  const firestore = requireDb();
  await deleteDoc(doc(firestore, 'notices', noticeId));
  await writeAuditLog('DELETE_NOTICE', `notices/${noticeId}`);
}

export async function upsertContingent(contingent: Contingent) {
  requireUid();
  const firestore = requireDb();
  const isCreate = !contingent.id;
  const ref = isCreate ? doc(collection(firestore, 'contingents')) : doc(firestore, 'contingents', contingent.id);
  await setDoc(ref, {
    universityName: contingent.universityName.trim(),
    state: contingent.state.trim(),
    contactPerson: contingent.contactPerson.trim(),
    createdAt: contingent.createdAt ?? serverTimestamp(),
  });
  await writeAuditLog(isCreate ? 'CREATE_CONTINGENT' : 'UPDATE_CONTINGENT', `contingents/${ref.id}`, contingent.universityName);
}

export async function deleteContingent(contingentId: string) {
  requireUid();
  const firestore = requireDb();
  await deleteDoc(doc(firestore, 'contingents', contingentId));
  await writeAuditLog('DELETE_CONTINGENT', `contingents/${contingentId}`);
}

export async function upsertStaffMember(staff: StaffMember) {
  const actorUid = requireUid();
  const firestore = requireDb();
  const docId = staff.id || doc(collection(firestore, 'staff')).id;
  const normalizedRole: StaffMember['role'] = ['official', 'organiser', 'developer'].includes(staff.role)
    ? staff.role
    : 'organiser';
  const normalizedUserId = staff.userId.trim().toLowerCase();

  const snap = await getDocs(collection(firestore, 'staff'));
  const allStaff = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StaffMember, 'id'>) }));
  const existingSelf = allStaff.find((s) => s.id === docId);
  const wasActiveDev = existingSelf?.role === 'developer' && !existingSelf.disabled;
  const willBeActiveDev = normalizedRole === 'developer' && !staff.disabled;

  if (docId === actorUid && wasActiveDev && !willBeActiveDev) {
    throw new Error('Developers cannot demote or disable their own account.');
  }

  const othersActiveDevs = allStaff
    .filter((s) => s.id !== docId && s.role === 'developer' && !s.disabled)
    .map((s) => s.id);
  const updatedActiveDevs = willBeActiveDev ? Array.from(new Set([...othersActiveDevs, docId])) : othersActiveDevs;

  if (wasActiveDev && !willBeActiveDev && updatedActiveDevs.length === 0) {
    throw new Error('Cannot demote or disable the last active developer.');
  }

  const batch = writeBatch(firestore);
  if (updatedActiveDevs.length > 0) {
    batch.set(doc(firestore, 'staffMeta', 'developers'), {
      activeUids: updatedActiveDevs,
      updatedAt: serverTimestamp(),
    });
  }
  batch.set(doc(firestore, 'staff', docId), {
    userId: normalizedUserId,
    displayName: staff.displayName.trim(),
    ...(staff.email ? { email: staff.email.trim().toLowerCase() } : {}),
    role: normalizedRole,
    disabled: Boolean(staff.disabled),
    mustChangePassword: Boolean(staff.mustChangePassword),
    createdBy: staff.createdBy || actorUid,
    ...(staff.lastLoginAt ? { lastLoginAt: staff.lastLoginAt } : {}),
    createdAt: staff.createdAt ?? serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
  await writeAuditLog('UPSERT_STAFF', `staff/${docId}`, `${normalizedUserId} -> ${normalizedRole} (disabled=${staff.disabled})`);
}

export async function deleteStaffMember(staffId: string) {
  const actorUid = requireUid();
  if (staffId === actorUid) {
    throw new Error('Cannot delete your own active developer account.');
  }
  const firestore = requireDb();
  const snap = await getDocs(collection(firestore, 'staff'));
  const allStaff = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StaffMember, 'id'>) }));
  const target = allStaff.find((s) => s.id === staffId);
  const wasActiveDev = target?.role === 'developer' && !target.disabled;
  const remainingActiveDevs = allStaff
    .filter((s) => s.id !== staffId && s.role === 'developer' && !s.disabled)
    .map((s) => s.id);

  if (wasActiveDev && remainingActiveDevs.length === 0) {
    throw new Error('Cannot delete the last active developer.');
  }

  const batch = writeBatch(firestore);
  if (remainingActiveDevs.length > 0) {
    batch.set(doc(firestore, 'staffMeta', 'developers'), {
      activeUids: remainingActiveDevs,
      updatedAt: serverTimestamp(),
    });
  }
  batch.delete(doc(firestore, 'staff', staffId));
  await batch.commit();
  await writeAuditLog('DELETE_STAFF', `staff/${staffId}`);
}

export async function updateAppConfig(maintenanceMode: boolean, bannerMessage: string, minSupportedVersionCode: number) {
  const uid = requireUid();
  const firestore = requireDb();
  await setDoc(doc(firestore, 'appConfig', 'maintenance'), {
    maintenanceMode,
    bannerMessage: bannerMessage.trim(),
    minSupportedVersionCode: Math.max(1, minSupportedVersionCode),
    updatedBy: uid,
    updatedAt: serverTimestamp(),
  });
  await writeAuditLog(
    'UPDATE_APP_CONFIG',
    'appConfig/maintenance',
    `maintenanceMode=${maintenanceMode}, minVersion=${minSupportedVersionCode}`,
  );
}

export async function seedSampleDataToCloud() {
  const uid = requireUid();
  const firestore = requireDb();
  const sample = getBundledSampleBundle();
  const ops: Array<(b: ReturnType<typeof writeBatch>) => void> = [];

  for (const v of sample.venues) {
    ops.push((b) =>
      b.set(doc(firestore, 'venues', v.id), {
        name: v.name,
        description: v.description || 'Kashi Yuva Mahotsav Campus Venue at BHU',
        capacity: Math.max(10, v.capacity || 200),
        facilities: v.facilities || [],
        liveStatus: v.liveStatus || 'Open',
        lat: v.lat || 25.2677,
        lng: v.lng || 82.9913,
        mapX: v.mapX ?? 0.5,
        mapY: v.mapY ?? 0.5,
        howToReach: v.howToReach || '',
        directions: v.directions || [],
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      }),
    );
  }

  for (const ev of sample.events) {
    ops.push((b) =>
      b.set(doc(firestore, 'events', ev.id), {
        title: ev.title,
        description: ev.description || `${ev.title} competition at Kashi Yuva Mahotsav 2027.`,
        category: ev.category || 'Music',
        day: Math.min(10, Math.max(1, ev.day || 1)),
        startTime: ev.startTime || 'TBA',
        durationMin: Math.min(600, Math.max(10, ev.durationMin || 60)),
        venueId: ev.venueId || sample.venues[0]?.id || 'swatantrata_bhawan',
        rules: ev.rules || 'Standard Kashi Yuva Mahotsav rules apply.',
        judgingCriteria: ev.judgingCriteria || 'Standard AIU judging criteria.',
        coordinatorName: ev.coordinatorName || 'Cultural Co-ordinator Desk',
        coordinatorPhone: ev.coordinatorPhone || '7985735729',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      }),
    );
  }

  for (const h of sample.highlights) {
    ops.push((b) =>
      b.set(doc(firestore, 'highlights', h.id), {
        title: h.title,
        subtitle: h.subtitle,
        eventId: h.eventId,
        order: h.order,
      }),
    );
  }

  for (const ec of sample.emergencyContacts) {
    ops.push((b) =>
      b.set(doc(firestore, 'emergencyContacts', ec.id), {
        label: ec.label,
        phone: ec.phone,
        order: ec.order,
      }),
    );
  }

  ops.push((b) =>
    b.set(doc(firestore, 'appConfig', 'maintenance'), {
      maintenanceMode: false,
      bannerMessage: '',
      minSupportedVersionCode: 1,
      updatedBy: uid,
      updatedAt: serverTimestamp(),
    }),
  );

  await commitOpsInBatches(ops);
  await writeAuditLog('SEED_BROCHURE_DATA', 'venues,events,highlights,emergencyContacts', `Synced ${sample.events.length} events`);
}

export async function commitRegistrationImport(
  preview: RegistrationImportPreview,
  existingContingents: Contingent[],
) {
  const actorUid = requireUid();
  const firestore = requireDb();
  const validRows = preview.rows.filter((r) => r.status === 'VALID');
  if (validRows.length === 0) {
    throw new Error('No valid non-duplicate rows to import.');
  }

  const importId = `imp_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
  const existingUnis = new Set(existingContingents.map((c) => c.universityName.trim().toLowerCase()));
  const createdParticipantIds: string[] = [];
  const createdContingentIds: string[] = [];
  const ops: Array<(b: ReturnType<typeof writeBatch>) => void> = [];

  for (const row of validRows) {
    const partRef = doc(collection(firestore, 'participants'));
    createdParticipantIds.push(partRef.id);
    ops.push((b) =>
      b.set(partRef, {
        name: row.name.slice(0, 160),
        university: row.university.slice(0, 200),
        event: row.event.slice(0, 160),
        category: row.category.slice(0, 60),
        ...(row.phone ? { phone: row.phone.slice(0, 30) } : {}),
        ...(row.email ? { email: row.email.slice(0, 150) } : {}),
        teamSize: row.teamSize,
        importId,
        createdBy: actorUid,
        createdAt: serverTimestamp(),
      }),
    );

    const uniNorm = row.university.trim().toLowerCase();
    if (uniNorm && !existingUnis.has(uniNorm)) {
      existingUnis.add(uniNorm);
      const contId = slugId('cont', row.university);
      createdContingentIds.push(contId);
      ops.push((b) =>
        b.set(doc(firestore, 'contingents', contId), {
          universityName: row.university.trim().slice(0, 200),
          state: 'Participating Contingent',
          contactPerson: 'Contingent Coordinator',
          createdAt: serverTimestamp(),
        }),
      );
    }
  }

  ops.push((b) =>
    b.set(doc(firestore, 'imports', importId), {
      importType: 'registrations',
      fileName: preview.fileName.slice(0, 180),
      createdCount: createdParticipantIds.length,
      createdParticipantIds,
      createdContingentIds,
      createdEventIds: [],
      createdPerformerPaths: [],
      createdBy: actorUid,
      createdAt: serverTimestamp(),
    }),
  );

  await commitOpsInBatches(ops);
  await writeAuditLog(
    'IMPORT_REGISTRATIONS',
    `imports/${importId}`,
    `Imported ${createdParticipantIds.length} participants, ${createdContingentIds.length} contingents from ${preview.fileName}`,
  );
}

export async function commitScheduleImport(
  preview: ScheduleImportPreview,
  existingEvents: FestEvent[],
  existingVenues: Venue[],
) {
  const actorUid = requireUid();
  const firestore = requireDb();
  const validRows = preview.rows.filter((r) => r.status === 'VALID');
  if (validRows.length === 0) {
    throw new Error('No valid schedule rows to import.');
  }

  const importId = `imp_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
  const eventsByTitle = new Map(existingEvents.map((e) => [e.title.trim().toLowerCase(), e]));
  const venuesByName = new Map(existingVenues.map((v) => [v.name.trim().toLowerCase(), v]));
  const fallbackVenueId = existingVenues[0]?.id || 'swatantrata_bhawan';

  const createdEventIds: string[] = [];
  const createdPerformerPaths: string[] = [];
  const ops: Array<(b: ReturnType<typeof writeBatch>) => void> = [];

  const grouped = new Map<string, typeof validRows>();
  for (const row of validRows) {
    const key = row.eventTitle.trim();
    const arr = grouped.get(key) || [];
    arr.push(row);
    grouped.set(key, arr);
  }

  for (const [title, rowsForEvent] of grouped.entries()) {
    const existing = eventsByTitle.get(title.toLowerCase());
    const firstRow = rowsForEvent[0];
    const resolvedVenueId =
      firstRow.matchedVenueId || venuesByName.get(firstRow.venueName.toLowerCase())?.id || fallbackVenueId;

    let eventId = existing?.id;
    if (!eventId) {
      eventId = slugId('ev', title);
      createdEventIds.push(eventId);
      const evRef = doc(firestore, 'events', eventId);
      ops.push((b) =>
        b.set(evRef, {
          title: title.slice(0, 160),
          description: 'AIU 40th NCZ Youth Festival (Kashi Yuva Mahotsav 2027) at BHU.',
          category: 'Music',
          day: Math.min(10, Math.max(1, firstRow.day)),
          startTime: firstRow.startTime.slice(0, 40),
          durationMin: 90,
          venueId: resolvedVenueId,
          rules: 'Standard Kashi Yuva Mahotsav competition rules apply.',
          judgingCriteria: 'Technique, presentation, and stage adherence.',
          coordinatorName: 'Cultural Co-ordinator Desk',
          coordinatorPhone: '7985735729',
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        }),
      );
    }

    for (const slot of rowsForEvent) {
      const perfRef = doc(collection(firestore, 'events', eventId, 'performers'));
      createdPerformerPaths.push(`events/${eventId}/performers/${perfRef.id}`);
      ops.push((b) =>
        b.set(perfRef, {
          order: Math.min(500, Math.max(1, slot.order)),
          name: slot.performerName.trim().slice(0, 160),
          university: slot.university.trim().slice(0, 200),
          startTime: slot.startTime.trim().slice(0, 40),
          endTime: slot.endTime.trim().slice(0, 40),
          status: 'upcoming',
        }),
      );
    }
  }

  ops.push((b) =>
    b.set(doc(firestore, 'imports', importId), {
      importType: 'schedule',
      fileName: preview.fileName.slice(0, 180),
      createdCount: createdPerformerPaths.length,
      createdParticipantIds: [],
      createdContingentIds: [],
      createdEventIds,
      createdPerformerPaths,
      createdBy: actorUid,
      createdAt: serverTimestamp(),
    }),
  );

  await commitOpsInBatches(ops);
  await writeAuditLog(
    'IMPORT_SCHEDULE',
    `imports/${importId}`,
    `Imported ${createdPerformerPaths.length} performer slots from ${preview.fileName}`,
  );
}

export async function undoImportBatch(batchRecord: ImportBatchRecord) {
  requireUid();
  const firestore = requireDb();
  const ops: Array<(b: ReturnType<typeof writeBatch>) => void> = [];

  for (const id of batchRecord.createdParticipantIds || []) {
    ops.push((b) => b.delete(doc(firestore, 'participants', id)));
  }
  for (const id of batchRecord.createdContingentIds || []) {
    ops.push((b) => b.delete(doc(firestore, 'contingents', id)));
  }
  for (const path of batchRecord.createdPerformerPaths || []) {
    ops.push((b) => b.delete(doc(firestore, path)));
  }
  for (const id of batchRecord.createdEventIds || []) {
    ops.push((b) => b.delete(doc(firestore, 'events', id)));
  }
  ops.push((b) => b.delete(doc(firestore, 'imports', batchRecord.id)));

  await commitOpsInBatches(ops);
  await writeAuditLog('UNDO_IMPORT', `imports/${batchRecord.id}`, `Reverted ${batchRecord.fileName}`);
}

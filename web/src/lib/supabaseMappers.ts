import type { Contingent, FestEvent, Notice, Venue } from '../types/fest';

export function mapVenueRow(row: Record<string, any>): Venue {
  return {
    id: String(row.id || ''),
    name: String(row.name || ''),
    description: String(row.description || ''),
    capacity: typeof row.capacity === 'number' ? row.capacity : 0,
    facilities: Array.isArray(row.facilities) ? row.facilities.map(String) : [],
    liveStatus: String(row.live_status || 'Open'),
    lat: 0,
    lng: 0,
    mapX: 0,
    mapY: 0,
    howToReach: String(row.how_to_reach || ''),
    mapsUrl: row.maps_url ? String(row.maps_url) : undefined,
    directions: Array.isArray(row.directions) ? row.directions : [],
  };
}

export function mapEventRow(row: Record<string, any>): FestEvent {
  return {
    id: String(row.id || ''),
    title: String(row.title || ''),
    hindiName: String(row.hindi_name || ''),
    category: String(row.category || 'Music'),
    description: String(row.description || ''),
    rules: String(row.rules || ''),
    judgingCriteria: String(row.judging_criteria || ''),
    day: 0,
    startTime: '',
    venueId: '',
    maxParticipants: Number(row.max_participants || 0),
    maxAccompanists: Number(row.max_accompanists || 0),
    maxTotal: Number(row.max_total || 0),
    minMinutes: Number(row.min_minutes || 0),
    maxMinutes: Number(row.max_minutes || 0),
    durationMin: 0,
    setupMinutes: Number(row.setup_minutes || 0),
    entriesPerUniversity: Number(row.entries_per_university || 1),
    coordinatorName: String(row.venue_coordinator_name || ''),
    coordinatorPhone: String(row.venue_coordinator_phone || ''),
  };
}

export function mapContingentRow(row: Record<string, any>): Contingent {
  return {
    id: String(row.id || ''),
    universityName: String(row.university_name || ''),
    state: String(row.state || ''),
    contactPerson: String(row.professor_name || ''),
  };
}

export function mapNoticeRow(row: Record<string, any>): Notice {
  return {
    id: String(row.id || ''),
    title: String(row.title || ''),
    body: String(row.body || ''),
    type: (['general', 'event', 'alert'].includes(String(row.type)) ? String(row.type) : 'general') as 'general' | 'event' | 'alert',
    eventId: row.event_id ? String(row.event_id) : null,
    pinned: Boolean(row.pinned),
    createdBy: String(row.created_by || ''),
    createdAt: row.created_at ? new Date(row.created_at) : null,
  };
}

export function translateSupabaseError(err: unknown, lang: string = 'en'): string {
  const msg = err instanceof Error ? err.message : String(err || '');
  const code = (err as { code?: string } | null)?.code || '';
  const isHi = lang === 'hi';

  if (code === '42501' || msg.toLowerCase().includes('permission denied') || msg.toLowerCase().includes('row-level security')) {
    return isHi
      ? 'आपको यह बदलाव करने की अनुमति नहीं है। कृपया अपनी भूमिका जांचें या पुनः लॉगिन करें।'
      : "You don't have permission to change this. Please check your role or sign in again.";
  }
  if (msg.toLowerCase().includes('jwt') || msg.toLowerCase().includes('expired')) {
    return isHi
      ? 'सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।'
      : 'Your session expired. Please sign in again.';
  }
  if (msg.toLowerCase().includes('network') || msg.toLowerCase().includes('fetch')) {
    return isHi
      ? 'इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया पुनः प्रयास करें।'
      : 'Could not save. Check internet and try again.';
  }
  return isHi ? 'सहेजा नहीं जा सका। कृपया पुनः प्रयास करें।' : 'Could not save. Please try again.';
}

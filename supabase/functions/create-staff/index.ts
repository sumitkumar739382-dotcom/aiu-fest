import { createClient } from 'https://esm.sh/@supabase/supabase-js@2';

const KNOWN_VENUES = new Set([
  'swatantrata_bhawan',
  'pt_onkar_nath_thakur_prekshagrih',
  'k_n_udupa_auditorium',
  'faculty_lounge_faculty_of_law',
  'faculty_of_visual_arts',
]);

Deno.serve(async (req) => {
  if (req.method !== 'POST') return new Response('Method not allowed', { status: 405 });
  const supabaseUrl = Deno.env.get('SUPABASE_URL')!;
  const serviceKey = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
  const authHeader = req.headers.get('Authorization') || '';
  const callerClient = createClient(supabaseUrl, Deno.env.get('SUPABASE_ANON_KEY')!, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: { user } } = await callerClient.auth.getUser();
  if (!user) return Response.json({ error: 'Unauthorized' }, { status: 401 });

  const admin = createClient(supabaseUrl, serviceKey);
  const { data: callerStaff } = await admin.from('staff').select('role, disabled').eq('id', user.id).single();
  if (!callerStaff || callerStaff.disabled || !['developer', 'super_admin', 'organiser'].includes(callerStaff.role)) {
    return Response.json({ error: 'Forbidden' }, { status: 403 });
  }

  const { userId, displayName, password, role, venueId } = await req.json();
  if (!userId || !displayName || !password || !role) {
    return Response.json({ error: 'Missing required fields' }, { status: 400 });
  }
  if (role === 'volunteer' && (!venueId || !KNOWN_VENUES.has(venueId))) {
    return Response.json({ error: 'Volunteer requires a valid venueId' }, { status: 400 });
  }

  const email = `${String(userId).trim().toLowerCase().replace(/[^a-z0-9._-]/g, '')}@staff.aiufest.local`;
  const { data: created, error: authErr } = await admin.auth.admin.createUser({
    email,
    password,
    email_confirm: true,
    app_metadata: { role, venue_id: venueId || null },
  });
  if (authErr || !created.user) {
    return Response.json({ error: authErr?.message || 'Failed to create auth user' }, { status: 400 });
  }

  const { error: dbErr } = await admin.from('staff').insert({
    id: created.user.id,
    user_id: userId,
    display_name: displayName,
    role,
    venue_id: venueId || null,
    disabled: false,
    must_change_password: true,
    created_by: user.id,
  });
  if (dbErr) return Response.json({ error: dbErr.message }, { status: 400 });

  await admin.from('audit_log').insert({
    actor_id: user.id,
    action: 'create_staff',
    target: created.user.id,
    details: { user_id: userId, role, venue_id: venueId || null },
  });

  return Response.json({ id: created.user.id, userId, role, venueId: venueId || null });
});

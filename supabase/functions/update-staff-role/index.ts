import { createClient } from 'https://esm.sh/@supabase/supabase-js@2';

Deno.serve(async (req) => {
  if (req.method !== 'POST') return new Response('Method not allowed', { status: 405 });
  const supabaseUrl = Deno.env.get('SUPABASE_URL')!;
  const serviceKey = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
  const callerClient = createClient(supabaseUrl, Deno.env.get('SUPABASE_ANON_KEY')!, {
    global: { headers: { Authorization: req.headers.get('Authorization') || '' } },
  });
  const { data: { user } } = await callerClient.auth.getUser();
  if (!user) return Response.json({ error: 'Unauthorized' }, { status: 401 });

  const admin = createClient(supabaseUrl, serviceKey);
  const { data: callerStaff } = await admin.from('staff').select('role, disabled').eq('id', user.id).single();
  if (!callerStaff || callerStaff.disabled || !['developer', 'super_admin', 'organiser'].includes(callerStaff.role)) {
    return Response.json({ error: 'Forbidden' }, { status: 403 });
  }

  const { staffId, role, venueId } = await req.json();
  if (!staffId || !role) return Response.json({ error: 'Missing staffId or role' }, { status: 400 });
  if (role === 'volunteer' && !venueId) return Response.json({ error: 'Volunteer requires venueId' }, { status: 400 });

  const { error } = await admin.from('staff').update({ role, venue_id: venueId || null }).eq('id', staffId);
  if (error) return Response.json({ error: error.message }, { status: 400 });

  await admin.auth.admin.updateUserById(staffId, { app_metadata: { role, venue_id: venueId || null } });
  await admin.from('audit_log').insert({ actor_id: user.id, action: 'update_staff_role', target: staffId, details: { role, venue_id: venueId || null } });
  return Response.json({ ok: true });
});

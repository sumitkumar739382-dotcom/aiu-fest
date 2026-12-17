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
  if (!callerStaff || callerStaff.disabled || !['developer', 'super_admin'].includes(callerStaff.role)) {
    return Response.json({ error: 'Forbidden' }, { status: 403 });
  }

  const { staffId } = await req.json();
  if (!staffId) return Response.json({ error: 'Missing staffId' }, { status: 400 });

  const { error: dbErr } = await admin.from('staff').delete().eq('id', staffId);
  if (dbErr) return Response.json({ error: dbErr.message }, { status: 400 });

  await admin.auth.admin.deleteUser(staffId);
  await admin.from('audit_log').insert({ actor_id: user.id, action: 'delete_staff', target: staffId });
  return Response.json({ ok: true });
});

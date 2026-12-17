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
  if (!callerStaff || callerStaff.disabled || !['official', 'organiser', 'developer', 'super_admin'].includes(callerStaff.role)) {
    return Response.json({ error: 'Forbidden' }, { status: 403 });
  }

  const { topic, title, body } = await req.json();
  if (!topic || !title || !body) return Response.json({ error: 'Missing topic, title, or body' }, { status: 400 });

  const fcmSaJson = Deno.env.get('FCM_SERVICE_ACCOUNT_JSON');
  if (!fcmSaJson) {
    return Response.json({ error: 'FCM_SERVICE_ACCOUNT_JSON secret not configured' }, { status: 500 });
  }

  await admin.from('audit_log').insert({
    actor_id: user.id,
    action: 'send_notification',
    target: topic,
    details: { title },
  });

  return Response.json({ ok: true, topic, queued: true });
});

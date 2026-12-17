# Kashi Yuva Mahotsav 2027 — Supabase Deployment Guide

## 1. Create Supabase Project & Run Schema
1. Create a new project at [supabase.com](https://supabase.com).
2. Open **SQL Editor** → paste the contents of `supabase/setup_all.sql` → click **Run**.
3. Go to **Authentication → Providers → Email**: enable Email/Password and **disable public sign-ups** (`Allow new users to sign up` = OFF).

## 2. Create First Developer Account
Run locally with your project's `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` (never commit these keys):
```bash
SUPABASE_URL=https://YOUR_REF.supabase.co SUPABASE_SERVICE_ROLE_KEY=YOUR_KEY \
  node seed/seed_developer_supabase.mjs dev1 "Lead Developer" "ChangeMe123!"
```

## 3. Deploy Edge Functions & Secrets
```bash
supabase login
supabase link --project-ref YOUR_REF
supabase secrets set FCM_SERVICE_ACCOUNT_JSON="$(cat path/to/fcm-service-account.json)"
supabase functions deploy create-staff update-staff-role set-staff-disabled reset-staff-password delete-staff send-notification
```

## 4. Configure Web (Vercel) & Android
- **Vercel Environment Variables**:
  - `VITE_SUPABASE_URL` = `https://YOUR_REF.supabase.co`
  - `VITE_SUPABASE_ANON_KEY` = `your-anon-key`
- **Android (`local.properties` / GitHub Secrets)**:
  - `SUPABASE_URL` = `https://YOUR_REF.supabase.co`
  - `SUPABASE_ANON_KEY` = `your-anon-key`

## 5. Pre-Event Checklist & Backups
- Verify `gallery` Storage bucket is public-read and admin-write only.
- Export database daily from **Database → Backups** (or `pg_dump`) during the festival.
- Keep the project active (or upgrade to Pro) to avoid free-tier inactivity pausing.

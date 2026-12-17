// Bootstrap the first developer account in Supabase
// Usage: SUPABASE_URL=... SUPABASE_SERVICE_ROLE_KEY=... node seed/seed_developer_supabase.mjs <userId> <displayName> <password> [--dry-run]
import { spawnSync } from 'node:child_process';

const args = process.argv.slice(2);
if (args.length < 3) {
  console.error('Usage: node seed/seed_developer_supabase.mjs <userId> <displayName> <password> [--dry-run]');
  process.exit(1);
}
const [userId, displayName, password, ...rest] = args;
const res = spawnSync(
  process.execPath,
  ['admin/supabase_create_staff.mjs', userId, displayName, password, 'developer', ...rest],
  { stdio: 'inherit' },
);
process.exit(res.status ?? 1);

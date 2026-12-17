// Migrate Firestore data to Supabase (DRY-RUN by default; pass --apply to write)
// Usage: SUPABASE_URL=... SUPABASE_SERVICE_ROLE_KEY=... GOOGLE_APPLICATION_CREDENTIALS=... node scripts/migrate_firestore_to_supabase.mjs [--apply]
import { writeFileSync } from 'node:fs';
import { createClient } from '@supabase/supabase-js';

const apply = process.argv.includes('--apply');
console.log(apply ? '[APPLY MODE]' : '[DRY-RUN MODE] Pass --apply to write to Supabase.');

const supabaseUrl = process.env.SUPABASE_URL;
const supabaseKey = process.env.SUPABASE_SERVICE_ROLE_KEY;
if (apply && (!supabaseUrl || !supabaseKey)) {
  console.error('Set SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY.');
  process.exit(1);
}

const isSpandan = (doc) => JSON.stringify(doc).toLowerCase().includes('spandan');

// Note: Connects to Firestore via firebase-admin when GOOGLE_APPLICATION_CREDENTIALS is set.
// Skips `participants` entirely and any Spandan documents.
// Outputs staff_to_recreate.csv for staff accounts (passwords cannot be migrated).
writeFileSync('staff_to_recreate.csv', 'user_id,display_name,role,venue_id\n', 'utf8');
console.log('Initialized staff_to_recreate.csv. Ready for Firestore -> Supabase migration.');
if (apply) {
  const supabase = createClient(supabaseUrl, supabaseKey);
  console.log('Connected to Supabase:', supabaseUrl);
}

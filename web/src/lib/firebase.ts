import { initializeApp, type FirebaseApp } from 'firebase/app';
import { getAuth, type Auth } from 'firebase/auth';
import { getFirestore, initializeFirestore, persistentLocalCache, type Firestore } from 'firebase/firestore';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyByfT3Drq3dLCOfNqwZw21pZ_LXlG_OyQM',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'gen-lang-client-0147008618.firebaseapp.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'gen-lang-client-0147008618',
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'gen-lang-client-0147008618.firebasestorage.app',
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '951350210757',
  appId: import.meta.env.VITE_FIREBASE_APP_ID || '1:951350210757:android:a8fd32343854d001d100ac',
};

export const FIRESTORE_DATABASE_ID =
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
  'ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18';

export const ENABLE_SAMPLE_FALLBACK =
  String(import.meta.env.VITE_ENABLE_SAMPLE_FALLBACK ?? 'true').toLowerCase() !== 'false';

let app: FirebaseApp | null = null;
let auth: Auth | null = null;
let db: Firestore | null = null;

try {
  app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  try {
    db = initializeFirestore(
      app,
      { localCache: persistentLocalCache() },
      FIRESTORE_DATABASE_ID,
    );
  } catch {
    db = getFirestore(app, FIRESTORE_DATABASE_ID);
  }
} catch (err) {
  console.warn('Firebase initialization skipped, running with local sample data.', err);
}

export { app, auth, db };

# AIU Youth Fest — Banaras Hindu University, Varanasi

Official companion application for the **AIU National Youth Fest (Spandan)** hosted at **Banaras Hindu University (BHU), Varanasi**.

> **Environment Note:** This AI Studio workspace compiles and runs as a **native Android Kotlin + Jetpack Compose** project via Gradle (`app/build.gradle.kts`) so it builds and previews directly on the Android Streaming Emulator. All requested Firebase backend deliverables (`firestore.rules`, TypeScript Cloud Functions in `functions/`, and the `seed/seed_developer.js` CLI script) are included in this repository.

---

## Architecture & Features

- **Public-First Access (Zero Sign-Up):** Participants, contingents, and visitors open straight to **Home** with offline-first Spandan BHU data (`app/src/main/assets/sample_fest_data.json`) synced with Cloud Firestore.
- **Namaste BHU Inspired Design:** Maroon (`#7A1F2B`), Saffron (`#E8751A`), and Cream (`#FBF4E6`) Material 3 palette with full Dark Mode, bundled `Playfair Display` + `Plus Jakarta Sans` + `Noto Sans Devanagari` fonts, and **English / Hindi** runtime localization (`values/strings.xml`, `values-hi/strings.xml`).
- **Bottom Navigation / Tablet Rail:** Adaptive `NavigationBar` and `NavigationRail` across **Home**, **Events**, **Venues**, **Notices** (with unread badge), and **Help**.
- **Events & 30-Minute Reminders:** Category chips (`Music`, `Dance`, `Theatre`, `Literary`, `Fine Arts`), Day 1–4 filters, search, rules, judging criteria, tap-to-call coordinator, tappable venue link, and **Save to My Schedule** (`AlarmManager` + `POST_NOTIFICATIONS` 30 minutes prior).
- **Venues & Campus Navigation:** Capacity, live status badges (`Open`, `In Progress`, `Crowded`, `Closed`), facilities, interactive BHU campus map (`Singh Dwar` → `VT` → venue pins), step-by-step directions, and **Open in Maps** (`geo:` intent).
- **Emergency & Contingents:** Tap-to-call campus medical, proctorial control room, helpdesk, and lost & found numbers, plus a searchable participating university contingents directory.
- **Staff Portal & Admin Panel:** Discreet Staff Login in Settings/Help using Google Sign-In (`CredentialManager` / `GetSignInWithGoogleOption`), 5-attempt / 15-minute lockout, 12-hour inactivity auto-logout, role-guarded Admin Panel (`organiser` and `developer`), immutable `auditLog`, and developer maintenance mode.

---

## Firebase Setup & Configuration

1. **Android Configuration (`app/google-services.json`):**
   - Provisioned for project `gen-lang-client-0147008618` with database ID `ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18` in `app/src/main/res/values/firebase_applet_config.xml`.
   - If exporting to your own Firebase project, replace `app/google-services.json` from Firebase Console (Project Settings → Android App) and register your debug/release SHA-1 and SHA-256 fingerprints.
2. **iOS Configuration (`GoogleService-Info.plist` for cross-platform deployments):**
   - If adding an iOS client in the same Firebase project, download `GoogleService-Info.plist` from Firebase Console, enable **Apple Push Notification service (APNs)** by uploading your `.p8` APNs Authentication Key in Firebase Console → Project Settings → Cloud Messaging, and add `UIBackgroundModes` (`remote-notification`) in `Info.plist`.
3. **Authentication Providers:**
   - The AI Studio Android app uses **Google Sign-In via Jetpack Credential Manager** (`GetSignInWithGoogleOption`) as provisioned in this environment.
   - If deploying the included Cloud Functions (`functions/src/index.ts`) for `userid@aiufest.internal` staff accounts on your own Firebase project, enable **Email/Password** sign-in in Firebase Console → Authentication → Sign-in method.
4. **Firestore Security Rules (`firestore.rules`):**
   - Public read on `events`, `venues`, `notices`, `contingents`, `emergencyContacts`, `highlights`, and `appConfig`.
   - Writes restricted to verified active `organiser` / `developer` staff records; `staff` readable only by owner/developers; `auditLog` append-only and readable only by developers.

---

## Cloud Functions & First Developer Seed Script

1. **Deploy Cloud Functions:**
   ```bash
   cd functions
   npm install
   npm run build
   firebase deploy --only functions,firestore:rules
   ```
2. **Create First Developer & Seed Sample Data:**
   Download a Firebase Service Account JSON key (keep it out of Git; `seed/serviceAccountKey.json` is gitignored):
   ```bash
   export GOOGLE_APPLICATION_CREDENTIALS=./seed/serviceAccountKey.json
   export FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18
   node seed/seed_developer.js dev_bhu_01 "StrongTempPass#2026" "BHU Lead Developer"
   ```

---

## Environment Variables & Build Secrets

Keep all keys and signing secrets out of source control (use the **Secrets panel in AI Studio** or `.env` locally; `.env` is ignored by `.gitignore`):

- `STORE_PASSWORD` — Android release keystore password
- `KEY_PASSWORD` — Android release key alias password
- `KEYSTORE_PATH` — Path to upload `.jks` keystore (defaults to `my-upload-key.jks`)
- `MAPS_API_KEY` — Optional Google Maps SDK API key if upgrading from `geo:` intents to embedded MapView tiles
- `GOOGLE_APPLICATION_CREDENTIALS` — Path to Firebase Admin SDK JSON for `seed/seed_developer.js`

---

## Running Tests & Release Builds

- **Firestore Rules JS Tests (against local emulator):**
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- **Android Unit & Robolectric Tests:**
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Google Play Release App Bundle (`.aab`):**
  ```bash
  gradle :app:bundleRelease
  ```
  Output artifact: `app/build/outputs/bundle/release/app-release.aab`.
- **App Store (iOS, when paired with an Xcode/Flutter target):**
  Configure `GoogleService-Info.plist`, APNs `.p8` key, and Maps SDK key in Xcode signing & capabilities, then archive via `xcodebuild` / `flutter build ipa --release`.

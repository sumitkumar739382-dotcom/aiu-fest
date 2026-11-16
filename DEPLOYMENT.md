# Deployment Guide — AIU Youth Fest (Spandan BHU)

Complete step-by-step runbook for preparing Firebase, provisioning staff accounts, configuring CI/CD signing secrets, publishing to Google Play, and running pre-event checks on Android 10–14 devices.

---

## 1. Prerequisites

- **Firebase Project:** `gen-lang-client-0147008618` (configured in `app/google-services.json`, database ID `ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18` in `app/src/main/res/values/firebase_applet_config.xml`).
- **Local Tooling:**
  - JDK 17 + Gradle CLI (`gradle`)
  - Node.js 20+ (`node`, `npm`)
  - Firebase CLI (`firebase`)
  - `keytool` (from JDK 17)

---

## 2. Firebase Console Setup (Manual Steps)

1. Open [Firebase Console](https://console.firebase.google.com/) → select your project.
2. **Enable Email/Password Authentication:**
   - Go to **Authentication → Sign-in method**.
   - Click **Email/Password**, toggle **Enable** ON, and click **Save**.
   - Ensure Google Sign-In is **not** required and self-registration is disabled in app UI.
3. **Verify Cloud Firestore Database:**
   - Ensure database `ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18` exists in your selected region.
4. **Download a Service Account Private Key (for local Admin scripts):**
   - Go to **Project Settings → Service accounts → Generate new private key**.
   - Save the JSON file as `./admin/serviceAccountKey.json` (already excluded by `.gitignore` — **never commit it**).

---

## 3. Deploy Firestore Rules (and Optional Cloud Functions)

Deploy the latest security rules so zero-trust role checks (`official`, `organiser`, `developer`), private `participants` protection, and last-active-developer safeguards are active:

```bash
firebase deploy --only firestore:rules
```

*(Optional, if upgrading to Blaze plan for server-triggered FCM topic pushes via `functions/src/index.ts`:)*
```bash
cd functions && npm install && npm run build && cd ..
firebase deploy --only functions
```

---

## 4. Seed the First Developer & Provision Staff Accounts

### A. Seed First KCC Lead Developer + Baseline Config
```bash
cd admin && npm install && cd ..
export GOOGLE_APPLICATION_CREDENTIALS=./admin/serviceAccountKey.json
export FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18

node seed/seed_developer.js sumit_kcc "ReplaceWithStrongTempPass#26" "Sumit Kumar (KCC)"
```
Log into the app right away with `sumit_kcc` (or switch to a personal KCC ID), verify Admin → **Dev & Staff**, and confirm your `developer` profile + `staffMeta/developers` document exist.

### B. Batch Provision Organisers, Officials & Dev Team (Spark Free Plan)
1. Prepare a CSV following `admin/staff_sample.csv` (`name,group,detail,role,displayName`):
   - `bhu` → `name_position@aiuBHU.internal` (role `organiser`)
   - `official` → `name_universityname@aiuBHU.internal` (role `official`)
   - `kcc` → `name_kcc@aiuBHU.internal` (role `developer`)
2. Run:
   ```bash
   node admin/create_staff.js path/to/your_staff.csv
   ```
3. Distribute each generated 10-character temporary password privately to the staff member (never post in group chats).
4. **Delete** the generated `admin/generated_credentials_*.csv` file immediately after distribution!

### C. Reset Password or Disable an Account
- Password reset:
  ```bash
  node admin/reset_password.js ananya_stagecoordinator
  ```
- Disable / re-enable account (refuses disabling the last active developer):
  ```bash
  node admin/disable_staff.js ananya_stagecoordinator
  node admin/disable_staff.js ananya_stagecoordinator --enable
  ```

---

## 5. Generate Release Upload Keystore & Configure GitHub Secrets

Do **not** commit your release `.jks` keystore to Git (`*.jks` and `my-upload-key.jks` are gitignored).

1. **Generate Upload Keystore (`alias = upload`):**
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
   Remember both the **store password** and **key password** (`app/build.gradle.kts` uses `keyAlias = "upload"`).

2. **Encode Keystore to Base64:**
   ```bash
   # Linux / Git Bash
   base64 -w 0 my-upload-key.jks > keystore_b64.txt
   # macOS
   base64 -i my-upload-key.jks | tr -d '\n' > keystore_b64.txt
   ```

3. **Add GitHub Repository Secrets:**
   In GitHub → **Settings → Secrets and variables → Actions → New repository secret**, add:
   - `KEYSTORE_BASE64`: contents of `keystore_b64.txt` (then delete `keystore_b64.txt` locally)
   - `STORE_PASSWORD`: your keystore password
   - `KEY_PASSWORD`: your upload key password

4. **Keep Google Services JSON:**
   `app/google-services.json` is committed cleanly for the Firebase project and checked by CI (`test -s app/google-services.json`). Never commit API keys or admin service account keys.

---

## 6. Build Debug & Signed Release via GitHub Actions

1. **Automatic Debug Build (on every push/PR):**
   `.github/workflows/main.yml` runs `gradle :app:testDebugUnitTest :app:assembleDebug` and uploads `aiu-youth-fest-debug-apk`.
2. **Manual Signed Release Build (`workflow_dispatch`):**
   - Bump `versionCode` and `versionName` in `app/build.gradle.kts` and push.
   - Open GitHub → **Actions → Android CI & Signed Release → Run workflow**.
   - Download `aiu-youth-fest-release` artifact containing:
     - `app-release.apk` (for direct/QA sideloading)
     - `app-release.aab` (for Google Play Console)

*(Local release build equivalent:)*
```bash
export KEYSTORE_PATH=$PWD/my-upload-key.jks
export STORE_PASSWORD="..."
export KEY_PASSWORD="..."
gradle :app:assembleRelease :app:bundleRelease
```

---

## 7. Import Real Festival Data Before Launch

Because **Release builds hide the bundled sample fallback** (`BuildConfig.DEBUG == false`), upload real festival data before attendees open the app:
1. Log into the app as an `organiser` or `developer`.
2. Open **Admin Panel → Import Data**:
   - Switch to **Schedule** mode, select your finalized schedule `.csv` / `.xlsx` (sample template: `samples/schedule_sample.csv`), verify the 20-row validation preview and any unmatched-venue alerts, and tap **Commit**.
   - Switch to **Registrations** mode, select your registration sheet (sample template: `samples/registrations_sample.csv`), verify duplicates & row count, and tap **Commit** (creates private `participants/{id}` + zero-PII `contingents/{id}`).
   - If you ever need to revert an upload, tap **Undo last** before making manual edits.
3. Verify on **Admin → Venues** that all campus venues exist with accurate live status (`Open`) and campus map pins.

---

## 8. Google Play Console Checklist

- [ ] **App Title & Listing:** ≤ 30 chars, BHU/AIU approved branding, non-promotional description.
- [ ] **Data Safety Form:** Declare:
  - *Participants/Public:* No account login, zero analytics/ad SDKs; language/theme/saved schedule stored locally on device; notification permission (`POST_NOTIFICATIONS` on Android 13+) optional for reminders.
  - *Staff:* Firebase Authentication (internal `@aiuBHU.internal` email/password), encrypted in transit.
- [ ] **Permissions Check:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `SCHEDULE_EXACT_ALARM`, and `POST_NOTIFICATIONS` (no `READ_EXTERNAL_STORAGE` / media storage permissions; SAF `OpenDocument` used for staff CSV/XLSX imports).
- [ ] **Signed `.aab`:** Built from GitHub Actions `release-apk-and-aab` job with `minSdk = 23`, `targetSdk = 34`.

---

## 9. Pre-Event Testing Checklist (Android 10 to Android 14)

- [ ] Install signed `app-release.apk` on Android 10 (API 29) and Android 13/14 (API 33/34) physical devices.
- [ ] **Release Empty Mode:** On a blank database, confirm no dummy/sample events leak; empty states say *"Schedule will be published soon."*
- [ ] **Navigation & Back:** Home → Events tile → Home tab; Home → Events tile → System Back (returns Home); Events → Filter → Event Detail → Back (preserves filter & scroll).
- [ ] **Public Privacy:** Verify Event Detail Program Schedule shows only Order, Name, University, Time Slot, and Status (no song/raga notes, no participant phone/email).
- [ ] **Staff Auth:** Log in as `official` (can post notices only, cannot edit/delete/see participants), `organiser` (can import & edit festival data, cannot see Dev/Staff or Audit Log), and `developer` (full portal). Confirm forced password change on new temp credentials works.
- [ ] **Update Gate:** Temporarily set `minSupportedVersionCode` > current `versionCode` and confirm the Home update banner appears; revert back to `1` afterwards.

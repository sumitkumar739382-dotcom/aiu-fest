# AIU Youth Fest — Banaras Hindu University, Varanasi

Official Android application (Kotlin + Jetpack Compose + Firebase) for the **AIU National Youth Fest (Spandan)** hosted at **Banaras Hindu University (BHU), Varanasi**.

---

## Architecture & Features

- **Public-First Access (Zero Sign-Up):** Participants, contingents, and visitors open straight to **Home**. No registration, login, or tracking profile is required for attendees.
- **Namaste BHU Inspired Design:** Maroon (`#7A1F2B`), Saffron (`#E8751A`), and Cream (`#FBF4E6`) Material 3 palette with Light & Dark themes, bundled `Playfair Display` + `Plus Jakarta Sans` + `Noto Sans Devanagari` fonts, and **English / Hindi** runtime localization (`values/strings.xml`, `values-hi/strings.xml`).
- **Adaptive Navigation:** Shared `NavigationBar` (phones) / `NavigationRail` (tablets) + Home Quick-Access Grid across **Home**, **Events**, **Venues**, **Notices** (with unread badge), and **Help**.
- **Events & 30-Minute Reminders:** Category chips (`Music`, `Dance`, `Theatre`, `Literary`, `Fine Arts`), Day filters, search, rules, judging criteria, tap-to-call coordinator, live Program Schedule (`order`, `name`, `university`, `time slot`, `status`), and **Save to My Schedule** (`AlarmManager` + FCM topic `event_{id}`).
- **Venues & Campus Map:** Capacity, live status badges (`Open`, `In Progress`, `Crowded`, `Closed`), facilities, interactive BHU campus map (`Singh Dwar` + venue pins), step-by-step directions, and **Get Directions on Google Maps** (`geo:` intent).
- **Emergency & Contingents:** Tap-to-call campus medical, proctorial control room, helpdesk, and lost & found numbers, plus a searchable participating university contingents directory.
- **Settings, About & Support:** My Schedule, Language, Theme, My Contingent, **About** (host university, version, organiser contact), **Privacy Policy**, and **Report a problem** (`mailto:`).
- **Release Empty Mode:** Debug builds show bundled `sample_fest_data.json` fallback when offline/empty; release builds (`!BuildConfig.DEBUG`) show clean empty states (`"Schedule will be published soon."`) until live Firestore data is published.
- **Minimum Supported Version Check:** Home checks `appConfig.minSupportedVersionCode` against `BuildConfig.VERSION_CODE` and shows an update banner when out of date.

---

## Staff Portal, Roles & Authentication

Staff sign in discreetly from **Help** or **Settings → Staff Login** using **Firebase Email/Password** and their `@aiuBHU.internal` User ID (typing only the prefix before `@` auto-appends `@aiuBHU.internal`, case-insensitively):

- **ID Format Convention:**
  - **BHU Organising Committee (`bhu`):** `name_position@aiuBHU.internal` (default role: `organiser`)
  - **AIU & Visiting Officials (`official`):** `name_universityname@aiuBHU.internal` (default role: `official`)
  - **KCC Development Team (`kcc`):** `name_kcc@aiuBHU.internal` (default role: `developer`)
- **Authoritative Roles (`staff/{uid}.role` & custom claims — never inferred from ID text):**
  - `official`: Read everything and **post notices** only (cannot edit/delete notices or other data).
  - `organiser`: Manage events, performer schedules, venues & live statuses, notices, contingents, highlights, **CSV/XLSX Data Import + Undo**, and private **Participants** view.
  - `developer`: Full superset + manage staff accounts/roles/disable state, view `auditLog`, toggle `maintenanceMode`, update `minSupportedVersionCode`, edit emergency contacts, and manage safeguards.
- **Security Safeguards:**
  - Forced **Set new password** screen on first login (`mustChangePassword == true`, minimum 8 characters).
  - 5 failed login attempts trigger a 15-minute client lockout; 12 hours of inactivity triggers automatic logout.
  - Disabled accounts are immediately signed out and blocked.
  - Developers cannot demote, disable, or delete themselves; both client and `firestore.rules` (`staffMeta/developers`) refuse removing the **last active developer**.
  - Passwords are never stored in Firestore, never logged, and never resettable from inside the app (`"Ask the dev team to run the reset script"`).

---

## Offline Node.js Staff Scripts (`admin/` & `seed/`)

Works completely offline on Firebase's **Spark (free) plan** without Cloud Functions:

```bash
cd admin && npm install
export GOOGLE_APPLICATION_CREDENTIALS=./admin/serviceAccountKey.json
export FIRESTORE_DATABASE_ID=ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18

# 1. Seed the first developer + optional sample festival data
node seed/seed_developer.js sumit_kcc "StrongTempPass#26" "Sumit Kumar (KCC)"

# 2. Batch create staff from CSV (outputs 0600 temp credentials file to distribute & delete)
node admin/create_staff.js admin/staff_sample.csv

# 3. Reset a staff user's password to a new temporary password
node admin/reset_password.js ananya_stagecoordinator

# 4. Disable or re-enable a staff account (refuses disabling last active developer)
node admin/disable_staff.js ananya_stagecoordinator
node admin/disable_staff.js ananya_stagecoordinator --enable
```

---

## FCM Push Topics (`AiuFirebaseMessagingService`)

- `all` — General festival announcements (subscribed automatically on app start)
- `alerts` — Urgent alerts & emergency updates (subscribed automatically on app start)
- `contingent_{id}` — Targeted notices for users who set **My Contingent**
- `event_{id}` — Targeted updates for users who saved an event to **My Schedule**

---

## Version Bump Convention

`app/build.gradle.kts` automatically generates a new version on every APK/AAB build:
- `versionCode`: monotonically increasing integer derived from build epoch seconds (`epochSeconds - 1_700_000_000`, so every build >1s apart increments automatically).
- `versionName`: `1.0.<yyMMdd.HHmmss>` in IST (`Asia/Kolkata`), e.g. `1.0.261216.110530`.

To override these for a formal Play Store release, pass `-PversionCode=<int> -PversionName=<semver>` (or set `VERSION_CODE` / `VERSION_NAME` environment variables, or fill the optional inputs in **Actions → Release build**).
To require attendees to update from an older build, set `appConfig/maintenance.minSupportedVersionCode` in **Admin → Dev & Staff** to the target `versionCode`.

---

## Running Tests & Builds

- **Admin Utility Tests:** `node --test admin/staff_utils.test.js`
- **Firestore Security Rules Tests (with emulator):**
  ```bash
  FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js
  ```
- **Android Unit & Robolectric Tests:**
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Signed Release Build:** See [`DEPLOYMENT.md`](DEPLOYMENT.md) for Firebase setup, GitHub Secrets, and Play Store release instructions.

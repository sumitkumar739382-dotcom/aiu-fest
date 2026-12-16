# AIU Youth Fest — React Web App (`web/`)

Full-feature React + TypeScript + Vite web portal for **AIU's 40th Inter-University North Central Zone Youth Festival 2026-27 (Kashi Yuva Mahotsav 2027)** at Banaras Hindu University, Varanasi, sharing the same Firebase Auth & Cloud Firestore database as the Android app.

## Features Included
- **Public-First Experience (Zero Sign-Up):** Opens straight to Home with the Namaste BHU Maroon/Saffron/Cream palette (Light, Dark & System themes) and English / हिन्दी runtime localization.
- **27 Events & Program Schedules:** Search across titles, Hindi names, rules, judging criteria, and venues; filter by category (`Music`, `Dance`, `Theatre`, `Literary`, `Fine Arts`) and Day; inspect participation limits, coordinator call link, live performer slots (`Upcoming`, `Performing now`, `Done`), and save to **My Schedule** (with `.ics` calendar reminder download).
- **Venues & Interactive BHU Campus Map:** Zoomable/pannable campus map with `BHU Lanka Gate`, clickable venue pins, live status badges (`Open`, `In Progress`, `Crowded`, `Closed`), facilities, campus gates, travel routes, and Google Maps walking directions.
- **Notices Board:** Filter by `All`, `General`, `Event`, `Alerts`; unread count badges & `Mark all read`; linked event deep links.
- **Official Guides & Contingents Directory:** Registration & Fees (with portal/manual links and copyable bank details), searchable Organising & Core Committee, Rules/Eligibility/Logistics, About AIU & BHU, Official Contacts, and searchable Participating Universities directory (`Set as My Contingent`).
- **Staff Portal & Role-Based Admin Panel:** `@aiuBHU.internal` User ID login, 5-attempt 15-minute lockout, 12-hour inactivity logout, forced initial password change, and role-gated tabs for `official`, `organiser`, and `developer` (Events & Performer Schedule Manager, Venues & interactive click-to-place map pin editor, Notices, Contingents, CSV/XLSX Data Import + Undo, private Participants view, Dev & Staff account management, Maintenance Mode, and Audit Log).

## Run Locally
Requires **Node.js 20+**:

```bash
cd web
npm install
npm run dev
```

Open the local URL printed by Vite (default `http://localhost:5173`).

## Firebase Configuration
The app defaults to Firebase project `gen-lang-client-0147008618` and Firestore database `ai-studio-android-aiuyouth-3967d755-2e34-4566-ab7f-1cd97e331e18`. To connect a registered Firebase Web App ID or disable sample fallback in production, copy `.env.example` to `.env` and fill in your `VITE_FIREBASE_*` values:

```bash
cp .env.example .env
```

## Production Build
```bash
cd web
npm run build
```
Outputs static files to `web/dist/`.

# DevSam Academy Admin Panel — Next.js 15 Migration & Pro Upgrades

Migrate `admin-panel/` from React + Vite to **Next.js 15.5 + React 19 (App Router)** matching `student-web/` and Meta Astryx (`meta/astryx`), perform a full code/security audit, and add all 4 requested pro upgrades: **Revenue & Order Analytics Charts**, **Formula-Safe CSV Exports**, **Live Razorpay Backend Health Check**, and a **Legacy `batch_chapters` Manager Tab**.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Confirm this plan to replace the current Vite build setup inside `admin-panel/` with Next.js 15.5 + React 19 while keeping all 13 CMS modules and your dedicated `DevSam acadmy Admin` Firebase Web App ID intact.

- **Confirmed — Upgrade Level:** **Full audit + fix + pro upgrades** (strict TypeScript hygiene, unused import cleanup, safe URL validation, zero Vite leftovers, and clean Next.js App Router production build).
- **Confirmed — Framework & Vercel Packaging:** **Migrate `admin-panel/` to Next.js 15.5 + React 19** (Root Directory `admin-panel`, Framework Preset `Next.js` on Vercel, zero manual `vercel.json` hacks needed).
- **Confirmed — New Features Included:**
  1. **Revenue & Order Analytics Charts** on the Command Dashboard
  2. **Export Orders & Students to CSV** (filtered + spreadsheet-safe)
  3. **Live Razorpay Backend `/health` Check** inside App Settings
  4. **Legacy `batch_chapters` Manager Tab** inside Batches & Classroom (with one-click copy into the normalized `subjects → chapters` tree)
- **Env Variable Update (Automatic):** Existing `admin-panel/.env` (`VITE_FIREBASE_*`) will be migrated to `admin-panel/.env.local` (`NEXT_PUBLIC_FIREBASE_*`) with the exact same **`DevSam acadmy Admin`** App ID (`1:723784855685:web:9a9b22bd42eaf7eeb1f9ec`) and named Firestore DB (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`). You'll paste those same `NEXT_PUBLIC_*` keys in Vercel when deploying.

---

## 1. Overview & Core Concept

- **What It Does:** Upgrades DevSam Academy's full CMS console into a modern Next.js 15 + React 19 app sharing the exact same stack, font pairing (`Plus Jakarta Sans` + `Inter`), and Meta Astryx semantic color tokens as `student-web/`. All 13 existing modules remain 100% functional (Dashboard, Batches + Syllabus/Live Tree, Bilingual MCQ Builder + JSON/CSV import, Notes Store, Courses, Announcements, Orders & atomic UPI Approval, Coupons & Referrals, Goal Catalog, Students, Settings, Admin Allowlist) — now elevated with visual analytics, data exports, live payment backend diagnostics, and legacy syllabus compatibility.
- **Target Audience:** Super Admin (`mahadevtanti191@gmail.com`) and authorized delegated faculty/editors managing daily batches, tests, orders, and student access.
- **Key Value:** One unified Next.js + React 19 + Meta Astryx architecture across both web apps (`student-web/` and `admin-panel/`), cleaner Vercel deployment, deeper business visibility, and zero blind spots on Razorpay health or legacy `batch_chapters`.

---

## 2. User Experience & Visual Design

### Key Upgraded Flows
1. **Command Dashboard Analytics:** Alongside the 6 live KPI cards and Pending Order Verification queue, admins now see **interactive Recharts visualizations** styled with Astryx semantic tokens:
   - *Verified Revenue Trend* (last 14 days / monthly bar chart, tabular ₹ tooltips)
   - *Order Status Breakdown* (Approved vs Pending Verification vs Rejected vs Payment Pending donut chart)
   - *Top Batches by Revenue* (horizontal bar summary)
2. **One-Click CSV Exports (Orders & Students):** Filter orders (tab + search) or students (search), then click **Export CSV** to download an RFC-4180 UTF-8 CSV file with Excel-safe formula-injection neutralization (`'`, prefixed on cells starting with `=`, `+`, `-`, `@`, `\t`, `\r`).
3. **Live Razorpay Backend Health Check (Settings):** Inside App & Payment Settings next to `Backend Base URL`, click **Check Server Health**. The panel validates `https://` / `http://`, pings `${backendBaseUrl}/health` with an abort timeout, measures response latency (ms), and shows crisp status badges for **Service Online**, **Database Bound**, **Credentials Ready**, and **Webhook Ready** — zero secrets ever exposed.
4. **Legacy `batch_chapters` Manager Tab:** Adds a **Legacy Chapters** tab inside the Batch Classroom workspace matching Android's `BatchSubjectFolder` model (`batchId`, `subjectName`, `iconKey`, `chapterCount`, nested `chapters[]`), enabling full create/edit/delete of older flat chapter folders **plus** a safe one-click **Copy to New Tree** action that populates normalized `subjects/{id}/chapters/{id}` docs via batched write.

### Visual Identity & Theme (Meta Astryx)
- Exact CSS custom-property parity with `student-web/` and `DESIGN_RULES.md` (`#FAF8F4` / `#F4F2ED` / `#FFFFFF` / `#4F46E5` / `#16A34A` / `#B45309` / `#BE123C` + warm obsidian dark mode `#12110E` / `#1B1915` / `#818CF8`).
- `Plus Jakarta Sans` headings + `Inter` body with `tabular-nums` on every KPI, price, timer, and chart axis.
- Crisp `1px` borders, `16px–18px` card radii, smooth drawer/toast transitions, zero heavy shadows.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: In-Place Next.js 15.5 + React 19 Migration**
  - *Chosen Approach:* Replace Vite tooling inside `admin-panel/` with Next.js 15.5 App Router (`outputFileTracingRoot` isolated from repo root) while preserving every working CMS component and keeping single-page client-side auth gating intact.
  - *Why:* Matches `student-web/` identically (shared dependencies/mental model, React 19 parity with Meta Astryx, clean Vercel auto-detection with zero custom rewrites).
  - *Alternatives Considered:* Keeping Vite with `vercel.json` was skipped per your confirmed migration choice.

- **Decision 2: Recharts for Analytics Visualizations**
  - *Chosen Approach:* Use `recharts` (`ResponsiveContainer`, `BarChart`, `PieChart`, `Tooltip`) bound directly to Astryx CSS variables (`rgb(var(--astryx-brand))`, etc.).
  - *Why:* Native React 19 compatibility, responsive across desktop/tablet/mobile, zero imperative DOM manipulation, and instant dark/light theme sync.

- **Decision 3: Safe Client-Side Health Probe & CSV Guard**
  - *Chosen Approach:* Call only the public read-only `/health` endpoint already defined in `razorpay-backend-example/index.js` (returns boolean readiness flags only, no secrets), with a 6-second `AbortController` timeout and clear CORS/network error messaging. Sanitize all CSV cells against formula injection.
  - *Why:* Keeps `admin_secrets` completely sealed and protects admins when opening exported CSVs in Excel or Google Sheets.

- **Decision 4: Keep Verified Google Sign-In Allowlist Gate Unchanged**
  - *Chosen Approach:* Same `AuthGate` (`emailVerified == true` + `mahadevtanti191@gmail.com` or active `/admins/{email}` doc) enforced both in UI and live `firestore.rules`.
  - *Why:* Zero regression in admin access control.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### System & Component Architecture

```text
┌──────────────────────────────────────────────────────────────────────┐
│            Next.js 15.5 App Router — admin-panel/ (React 19)         │
│   Meta Astryx Tokens (Light/Dark) · Plus Jakarta Sans + Inter        │
├──────────────────────────────────────────────────────────────────────┤
│  AdminProvider (Auth + Allowlist + Theme + Real-time Orders + Toast) │
│                                                                      │
│  ┌─────────────────────┐  ┌───────────────────────────────────────┐  │
│  │  AuthGate           │  │  Responsive Astryx Admin Shell        │  │
│  │  · Loading / Setup  │  │  · Live Orders Badge · Live Dot       │  │
│  │  · Google Sign-In   │  │  · Theme Toggle · Role Pill           │  │
│  │  · Allowlist Check  │  │  · Mobile Slide-Over Drawer           │  │
│  └─────────────────────┘  └──────────────────┬────────────────────┘  │
│                                              ▼                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  13 Upgraded CMS Modules                                       │  │
│  │  · Dashboard (KPIs + Recharts Revenue & Status Analytics)      │  │
│  │  · Batches + Classroom Tree + Live + Legacy batch_chapters     │  │
│  │  · Bilingual MCQ Builder (JSON/CSV Bulk Import)                │  │
│  │  · Orders (Atomic Batch Approval + Formula-Safe CSV Export)    │  │
│  │  · Students (Grant/Revoke + Attempts + Formula-Safe CSV)       │  │
│  │  · Settings (payment_config + Live Razorpay /health Probe)     │  │
│  │  · Notes · Courses · Announcements · Coupons · Goals · Admins  │  │
│  └────────────────────────────────┬───────────────────────────────┘  │
└───────────────────────────────────┼──────────────────────────────────┘
                                    │
                  ┌─────────────────┴─────────────────┐
                  ▼                                   ▼
┌──────────────────────────────────┐  ┌────────────────────────────────┐
│  Shared Firebase Project         │  │  Razorpay Verification Server  │
│  · App: DevSam acadmy Admin      │  │  · GET /health (boolean flags) │
│  · Named Firestore DB            │  │  · Secrets sealed server-side  │
│  · firestore.rules (isAdmin())   │  │                                │
└──────────────────────────────────┘  └────────────────────────────────┘
```

### Audit Checklist (Executed During Build)
- Remove Vite config/entry artifacts and unused imports across all migrated pages (`BatchClassroomManager`, etc.).
- Migrate `admin-panel/.env` → `admin-panel/.env.local` (`NEXT_PUBLIC_FIREBASE_*`) and update `admin-panel/.env.example`, `.gitignore`, and `README.md`.
- Verify every dynamic URL uses `isSafeHttpUrl()`, zero `dangerouslySetInnerHTML`/`innerHTML`, zero hardcoded secrets, atomic `writeBatch` order approval, and clean formula-safe CSV generation.
- Run `npm --prefix admin-panel run typecheck`, `NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 npm --prefix admin-panel run build`, and `npm --prefix admin-panel audit --omit=dev`.

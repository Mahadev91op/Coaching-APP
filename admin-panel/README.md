# DevSam Academy — Admin CMS Panel (Next.js 15 + Meta Astryx)

Full-control CMS web console managing all Android & Student Website modules on the shared Firestore database (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`).

## Features
- Google Sign-In + verified email + Firestore `/admins/{email}` allowlist gate
- Command Dashboard with KPIs + **Recharts Revenue & Order Analytics**
- Batches & Classroom Tree (`subjects → chapters → lectures/PDFs`, `live_sessions`, **Legacy `batch_chapters` manager** with one-click migration)
- Bilingual (HI/EN) MCQ Test Builder with **JSON/CSV Bulk Importer**
- Notes Store, Courses Catalog, Announcements (IST expiry)
- Orders & Manual UPI Verification (atomic `writeBatch` approval + **formula-safe CSV export**)
- Coupons & Referrals, Goal Catalog, Students Directory (grant/revoke + **formula-safe CSV export**)
- App & Payment Settings with **Live Razorpay `/health` Check**
- Super Admin Allowlist manager

## Local Run
```bash
npm install
npm run dev
```
Open `http://localhost:3002`.

## Vercel Deploy
- **Live Admin Panel:** `https://coaching-app-navy-omega.vercel.app`
- **Live Student Website:** `https://gurukul-web-wheat.vercel.app`
- **Framework Preset:** Next.js
- **Root Directory:** `admin-panel`
- Add the `NEXT_PUBLIC_*` keys from `.env.local` in Vercel Environment Variables.
- Add these hostnames under Firebase **Authentication → Settings → Authorized domains** (no `https://` or trailing `/`):
  - `localhost`
  - `coaching-app-navy-omega.vercel.app`
  - `gurukul-web-wheat.vercel.app`

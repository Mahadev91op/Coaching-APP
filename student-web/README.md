# DevSam Academy — Student Web App (Next.js + Meta Astryx)

Full responsive student website mirroring the DevSam Academy Android app and sharing the **same Firebase Auth + Cloud Firestore database** (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`).

## Setup
1. Copy `.env.example` to `.env.local` and paste your Firebase Web App public config keys (same as `admin-panel/.env`).
2. Ensure **Google Sign-In** is enabled in Firebase Authentication and add these hostnames under **Authentication → Settings → Authorized domains** (without `https://` or trailing `/`):
   - `localhost`
   - `gurukul-web-wheat.vercel.app` (live Student Website)
   - `coaching-app-navy-omega.vercel.app` (live Admin Panel)
3. Run:
   ```bash
   npm install
   npm run dev
   ```
   Open `http://localhost:3001`.

## Razorpay Web Checkout
Razorpay uses the existing server endpoint configured in Firestore `payment_config/main.backendBaseUrl` (see `../razorpay-backend-example/`). Never put `RAZORPAY_KEY_SECRET` in `.env.local`.

## Security
- Guests can browse non-PII catalog pages (`batches`, `courses`, `standaloneNotes`, `announcements`, `goal_catalog/main`, and batch `subjects`/`chapters`/`live_sessions`).
- Paid lectures, MCQ tests, checkout, orders, bookmarks, test history, and profile require Google Sign-In and obey Firestore owner rules.

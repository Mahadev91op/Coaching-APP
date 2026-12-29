# DevSam Academy — Secure Razorpay Backend

This Node.js service handles **all** sensitive Razorpay operations so `RAZORPAY_KEY_SECRET` never enters the Android APK:

- `GET /` & `GET /health` — Health and cold-start wake-up check returning readiness booleans (never exposes secrets).
- `POST /razorpay/create-order` — Authenticates the student via Firebase ID token, recalculates the final price and DB-driven referral discount on the server, and creates a Razorpay Order.
- `POST /razorpay/verify-and-unlock` — Verifies `HMAC-SHA256(order_id + "|" + payment_id, key_secret)` using timing-safe comparison, validates order ID ownership, marks the order `APPROVED`, and atomically unlocks the Batch or Note in Firestore.
- `POST /razorpay/webhook` — Handles Razorpay `payment.captured` webhooks with timing-safe signature verification so payments unlock reliably even if the student closes the app mid-payment.

## 1. Prerequisites

- Node.js 18+
- A Firebase project with Admin SDK credentials (Application Default Credentials on Cloud Run, or **`FIREBASE_SERVICE_ACCOUNT_JSON`** env var on Render/Railway)
- Razorpay Key ID, Key Secret, and Webhook Secret (rotate any test key previously shared in chat)

## 2. Environment Variables (Render / Server Only)

Copy `.env.server.example` into your hosting provider's Environment Variables (never commit real secrets):

- `PORT` (default `8080`)
- `FIRESTORE_DATABASE_ID` (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`)
- `FIREBASE_SERVICE_ACCOUNT_JSON` (required on Render/Railway unless ADC is configured)
- `RAZORPAY_KEY_ID` (fallback if `admin_secrets/razorpay` is not set)
- `RAZORPAY_KEY_SECRET` (fallback if `admin_secrets/razorpay` is not set)
- `RAZORPAY_WEBHOOK_SECRET` (fallback if `admin_secrets/razorpay` is not set)

## 3. Admin-Rotatable Secrets (Zero APK Rebuild)

This backend checks Firestore document `admin_secrets/razorpay` first (cached for 60 seconds, with automatic fallback to `process.env`). Client access to `admin_secrets/{docId}` is completely blocked in `firestore.rules` (`allow read, write: if false;`).

To rotate keys from your Admin console / Admin SDK:

```json
{
  "keyId": "rzp_live_or_test_id",
  "keySecret": "your_secret_here",
  "webhookSecret": "your_webhook_secret_here",
  "updatedAt": "2026-12-29T00:00:00Z"
}
```

## 4. Verify Live Render Service

Open `https://coaching-app-3bc1.onrender.com/health` in your browser. It should return JSON with `"ok": true`, `"databaseBound": true`, and `"credentialsReady": true`.

## 5. Configure Razorpay Webhook

1. Open **Razorpay Dashboard → Settings → Webhooks**.
2. Add endpoint: `https://coaching-app-3bc1.onrender.com/razorpay/webhook`.
3. Enable event: **`payment.captured`**.
4. Save the Webhook Secret into `admin_secrets/razorpay.webhookSecret` or `RAZORPAY_WEBHOOK_SECRET`.

## 6. Configure Android App (AI Studio Secrets Panel)

The app already defaults to `https://coaching-app-3bc1.onrender.com` (public HTTPS URL). Add in **AI Studio Secrets** (do **not** add `RAZORPAY_KEY_SECRET`):

- `RAZORPAY_KEY_ID` — your public Razorpay Key ID (`rzp_test_...` or `rzp_live_...`)
- `PAYMENT_BACKEND_URL` — optional override if you ever move to a new backend URL (no trailing slash)

## 7. Deploy Updated Firestore Rules

Deploy the updated `firestore.rules` so `admin_secrets/{docId}` stays locked down and `referral_config/main` stays readable for students.

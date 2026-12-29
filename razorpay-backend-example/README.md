# DevSam Academy — Secure Razorpay Backend

This Node.js service handles **all** sensitive Razorpay operations so `RAZORPAY_KEY_SECRET` never enters the Android APK:

- `POST /razorpay/create-order` — Authenticates the student via Firebase ID token, recalculates the final price and DB-driven referral discount on the server, and creates a Razorpay Order.
- `POST /razorpay/verify-and-unlock` — Verifies `HMAC-SHA256(order_id + "|" + payment_id, key_secret)` using timing-safe comparison, marks the order `APPROVED`, and atomically unlocks the Batch or Note in Firestore.
- `POST /razorpay/webhook` — Handles Razorpay `payment.captured` webhooks with signature verification so payments unlock reliably even if the student closes the app mid-payment.

## 1. Prerequisites

- Node.js 18+
- A Firebase project with Admin SDK credentials (Application Default Credentials on Cloud Run, or a service account JSON env var on Render/Railway)
- Razorpay Key ID, Key Secret, and Webhook Secret (rotate any test key previously shared in chat)

## 2. Environment Variables

Copy `.env.server.example` to your hosting provider's secret/environment variables (never commit real secrets):

- `PORT` (default `8080`)
- `FIREBASE_DATABASE_ID` (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`)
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

## 4. Deploy Options

- **Google Cloud Run (Recommended):** Deploy this folder with `gcloud run deploy devsam-razorpay-backend --source .` and grant the runtime service account Firestore access.
- **Render / Railway:** Create a Web Service pointing to `razorpay-backend-example/`, run `npm start`, and supply `GOOGLE_APPLICATION_CREDENTIALS` plus the env vars above.

## 5. Configure Razorpay Webhook

1. Open **Razorpay Dashboard → Settings → Webhooks**.
2. Add endpoint: `https://<your-backend-domain>/razorpay/webhook`.
3. Enable event: **`payment.captured`**.
4. Save the Webhook Secret into `admin_secrets/razorpay.webhookSecret` or `RAZORPAY_WEBHOOK_SECRET`.

## 6. Configure Android App (AI Studio Secrets Panel)

Add **only** these non-secret values in **AI Studio Secrets** (do **not** add `RAZORPAY_KEY_SECRET`):

- `RAZORPAY_KEY_ID` — your public Razorpay Key ID (`rzp_test_...` or `rzp_live_...`)
- `PAYMENT_BACKEND_URL` — your deployed backend HTTPS base URL (no trailing slash)

## 7. Deploy Updated Firestore Rules

Deploy the updated `firestore.rules` so `admin_secrets/{docId}` stays locked down and `referral_config/main` stays readable for students.

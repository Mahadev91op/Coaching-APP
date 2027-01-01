# DevSam Academy — Web Admin Panel (Meta Astryx CMS)

Standalone React + Vite + TypeScript dashboard wired directly to the DevSam Academy Cloud Firestore database (`ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c`).

## Quick Start

1. Install dependencies:
   ```bash
   cd admin-panel
   npm install
   ```
2. Copy `.env.example` to `.env` and fill in your **Firebase Web App** keys from *Firebase Console → Project Settings → Your apps → Web app*.
3. In *Firebase Console → Authentication → Sign-in method*, enable **Google Sign-In** and add `localhost` (plus your deployed domain) under **Authorized domains**.
4. Run locally:
   ```bash
   npm run dev
   ```
5. Build for production (Firebase Hosting / Vercel / Netlify):
   ```bash
   npm run build
   ```

## Security & Admin Access

- Access requires a **verified Google account** whose lowercase email is either the bootstrap owner (`mahadevtanti191@gmail.com`) or added in the **Admin Allowlist** (`admins/{email}` with `isActive: true`).
- `admin_secrets` remains strictly locked to server-side Admin SDK only and is never accessed by this browser app.

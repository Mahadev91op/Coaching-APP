import { initializeApp, cert, getApps, App } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';

/**
 * Serverless Truecaller OAuth PKCE -> Firebase Custom Token exchange handler.
 * Compatible with Vercel Serverless Functions, Next.js API routes, or Firebase Cloud Functions v2.
 *
 * Required environment variables:
 *   - TRUECALLER_CLIENT_ID        (from Truecaller Developer Portal)
 *   - FIREBASE_PROJECT_ID         (e.g. gen-lang-client-0431672489)
 *   - FIREBASE_CLIENT_EMAIL       (service account email)
 *   - FIREBASE_PRIVATE_KEY        (service account private key with \n escapes)
 *   - FIRESTORE_DATABASE_ID       (optional, defaults to named DB ID)
 */

const TRUECALLER_TOKEN_URL = 'https://oauth-account-noneu.truecaller.com/v1/token';
const TRUECALLER_USERINFO_URL = 'https://oauth-account-noneu.truecaller.com/v1/userinfo';

interface ApiRequest {
  method?: string;
  body?: {
    authorizationCode?: string;
    codeVerifier?: string;
    preferredLanguage?: 'en' | 'hi';
  };
}

interface ApiResponse {
  status: (code: number) => ApiResponse;
  json: (payload: Record<string, unknown>) => void;
  setHeader: (name: string, value: string) => void;
  end: () => void;
}

interface TruecallerTokenResponse {
  access_token?: string;
  error?: string;
  error_description?: string;
}

interface TruecallerUserInfo {
  sub?: string;
  given_name?: string;
  family_name?: string;
  phone_number?: string;
  email?: string;
  picture?: string;
  phone_number_verified?: boolean;
}

function getAdminApp(): App {
  if (getApps().length > 0) {
    return getApps()[0];
  }
  const projectId = process.env.FIREBASE_PROJECT_ID;
  const clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
  const privateKey = process.env.FIREBASE_PRIVATE_KEY?.replace(/\\n/g, '\n');

  if (!projectId || !clientEmail || !privateKey) {
    throw new Error('Firebase Admin credentials are not configured in server environment.');
  }

  return initializeApp({
    credential: cert({ projectId, clientEmail, privateKey }),
  });
}

function buildReferralCode(name: string, uid: string): string {
  const prefix = name
    .toUpperCase()
    .replace(/[^A-Z]/g, '')
    .slice(0, 4)
    .padEnd(4, 'D');
  const suffix = uid
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '')
    .slice(-4)
    .padEnd(4, '7');
  return `${prefix}${suffix}`.slice(0, 12);
}

export default async function handler(req: ApiRequest, res: ApiResponse): Promise<void> {
  res.setHeader('Content-Type', 'application/json');

  if (req.method === 'OPTIONS') {
    res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
    res.status(204).end();
    return;
  }

  if (req.method !== 'POST') {
    res.status(405).json({ error: 'Method not allowed. Use POST.' });
    return;
  }

  const clientId = process.env.TRUECALLER_CLIENT_ID;
  if (!clientId) {
    res.status(500).json({ error: 'TRUECALLER_CLIENT_ID is not configured on the server.' });
    return;
  }

  const authorizationCode = req.body?.authorizationCode?.trim();
  const codeVerifier = req.body?.codeVerifier?.trim();
  const preferredLanguage = req.body?.preferredLanguage === 'hi' ? 'hi' : 'en';

  if (!authorizationCode || !codeVerifier) {
    res.status(400).json({ error: 'Missing authorizationCode or codeVerifier.' });
    return;
  }

  if (codeVerifier.length < 43 || codeVerifier.length > 128) {
    res.status(400).json({ error: 'Invalid PKCE codeVerifier length.' });
    return;
  }

  try {
    // Step 1: Exchange OAuth authorizationCode + PKCE verifier with Truecaller
    const tokenBody = new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: clientId,
      code: authorizationCode,
      code_verifier: codeVerifier,
    });

    const tokenResp = await fetch(TRUECALLER_TOKEN_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: tokenBody.toString(),
    });

    const tokenJson = (await tokenResp.json()) as TruecallerTokenResponse;
    if (!tokenResp.ok || !tokenJson.access_token) {
      res.status(401).json({
        error: tokenJson.error_description || tokenJson.error || 'Truecaller token exchange failed.',
      });
      return;
    }

    // Step 2: Fetch verified user profile from Truecaller /v1/userinfo
    const userInfoResp = await fetch(TRUECALLER_USERINFO_URL, {
      method: 'GET',
      headers: { Authorization: `Bearer ${tokenJson.access_token}` },
    });

    if (!userInfoResp.ok) {
      res.status(401).json({ error: 'Unable to fetch verified profile from Truecaller.' });
      return;
    }

    const userInfo = (await userInfoResp.json()) as TruecallerUserInfo;
    const rawDigits = (userInfo.phone_number || '').replace(/\D/g, '');
    if (!rawDigits || rawDigits.length < 10) {
      res.status(422).json({ error: 'Truecaller did not return a valid verified phone number.' });
      return;
    }

    const phoneE164 = rawDigits.startsWith('91') && rawDigits.length === 12
      ? `+${rawDigits}`
      : rawDigits.length === 10
        ? `+91${rawDigits}`
        : `+${rawDigits}`;

    const fullName = [userInfo.given_name, userInfo.family_name]
      .filter(Boolean)
      .join(' ')
      .trim()
      .slice(0, 80) || 'Student';

    const email = (userInfo.email && userInfo.email.length >= 3)
      ? userInfo.email.slice(0, 120)
      : `${rawDigits}@phone.devsamacademy.in`;

    // Step 3: Upsert Firebase Auth user (`uid = "tc_<digits>"`) and mint customToken
    const app = getAdminApp();
    const adminAuth = getAuth(app);
    const uid = `tc_${rawDigits}`;

    try {
      await adminAuth.getUser(uid);
      await adminAuth.updateUser(uid, {
        displayName: fullName,
        phoneNumber: phoneE164,
        photoURL: userInfo.picture || undefined,
      });
    } catch {
      await adminAuth.createUser({
        uid,
        displayName: fullName,
        phoneNumber: phoneE164,
        email,
        photoURL: userInfo.picture || undefined,
      });
    }

    // Step 4: Ensure Firestore users/{uid} exists matching firestore.rules schema
    const dbId = process.env.FIRESTORE_DATABASE_ID || '(default)';
    const db = dbId === '(default)' ? getFirestore(app) : getFirestore(app, dbId);
    const userRef = db.collection('users').doc(uid);
    const existingSnap = await userRef.get();
    const referralCode = buildReferralCode(fullName, uid);

    if (!existingSnap.exists) {
      await userRef.set({
        userId: uid,
        displayName: fullName,
        email,
        photoUrl: userInfo.picture || null,
        phoneE164,
        preferredLanguage,
        selectedCategory: 'All',
        streakDays: 1,
        referralCode,
        referralDiscountAvailable: true,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else {
      await userRef.update({
        phoneE164,
        preferredLanguage,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    const customToken = await adminAuth.createCustomToken(uid, {
      authProvider: 'truecaller',
      phoneVerified: Boolean(userInfo.phone_number_verified ?? true),
    });

    const isNewUser = !existingSnap.exists || !existingSnap.data()?.selectedGoalLabel;

    res.status(200).json({
      customToken,
      isNewUser,
      profile: {
        uid,
        displayName: fullName,
        phoneE164,
        email: userInfo.email || null,
        photoUrl: userInfo.picture || null,
      },
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Unexpected server verification error.';
    res.status(500).json({ error: message });
  }
}

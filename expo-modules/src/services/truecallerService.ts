import * as Crypto from 'expo-crypto';
import { signInWithCustomToken } from 'firebase/auth';
import { auth } from '../lib/firebase';
import { authConfig, isTruecallerConfigured } from '../config/authConfig';
import {
  checkTruecallerInstalled,
  openTruecallerPlayStore,
  startNativeTruecallerOAuth,
} from './nativePhoneBridge';

export interface PkcePair {
  codeVerifier: string;
  codeChallenge: string;
  state: string;
}

export interface TruecallerSignInResponse {
  uid: string;
  isNewUser: boolean;
  displayName: string;
  phoneE164: string;
  email: string | null;
}

function toBase64Url(base64: string): string {
  return base64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export async function generateTruecallerPkce(): Promise<PkcePair> {
  const randomBytes = await Crypto.getRandomBytesAsync(48);
  const codeVerifier = toBase64Url(
    btoa(String.fromCharCode(...Array.from(randomBytes)))
  );
  const digestBase64 = await Crypto.digestStringAsync(
    Crypto.CryptoDigestAlgorithm.SHA256,
    codeVerifier,
    { encoding: Crypto.CryptoEncoding.BASE64 }
  );
  const stateBytes = await Crypto.getRandomBytesAsync(16);
  const state = Array.from(stateBytes, (b) => b.toString(16).padStart(2, '0')).join('');

  return {
    codeVerifier,
    codeChallenge: toBase64Url(digestBase64),
    state,
  };
}

export async function isTruecallerInstalled(): Promise<boolean> {
  return checkTruecallerInstalled();
}

export async function openInstallTruecaller(): Promise<void> {
  return openTruecallerPlayStore();
}

/**
 * Full PKCE Truecaller verification -> serverless customToken exchange -> Firebase Auth sign-in.
 * Zero SMS billing on Firebase Spark plan.
 */
export async function verifyWithTruecaller(
  preferredLanguage: 'en' | 'hi'
): Promise<TruecallerSignInResponse> {
  if (!isTruecallerConfigured()) {
    throw new Error(
      'Truecaller Client ID / verify API URL is not configured. Continue with Google / Gmail or SMS OTP.'
    );
  }

  const pkce = await generateTruecallerPkce();
  const oauthResult = await startNativeTruecallerOAuth({
    clientId: authConfig.truecallerClientId,
    codeChallenge: pkce.codeChallenge,
    state: pkce.state,
  });

  if (oauthResult.state !== pkce.state) {
    throw new Error('Truecaller OAuth state mismatch. Please retry.');
  }

  const response = await fetch(authConfig.truecallerVerifyApiUrl, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      authorizationCode: oauthResult.authorizationCode,
      codeVerifier: pkce.codeVerifier,
      preferredLanguage,
    }),
  });

  const data = (await response.json()) as {
    customToken?: string;
    isNewUser?: boolean;
    error?: string;
    profile?: {
      uid: string;
      displayName: string;
      phoneE164: string;
      email: string | null;
    };
  };

  if (!response.ok || !data.customToken || !data.profile) {
    throw new Error(data.error || 'Unable to verify Truecaller account.');
  }

  await signInWithCustomToken(auth, data.customToken);

  return {
    uid: data.profile.uid,
    isNewUser: Boolean(data.isNewUser),
    displayName: data.profile.displayName,
    phoneE164: data.profile.phoneE164,
    email: data.profile.email,
  };
}

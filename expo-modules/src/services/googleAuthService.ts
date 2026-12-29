import { GoogleAuthProvider, signInWithCredential } from 'firebase/auth';
import { doc, getDoc, serverTimestamp, setDoc } from 'firebase/firestore';
import { auth, db } from '../lib/firebase';
import { authConfig } from '../config/authConfig';

export interface GoogleAuthResult {
  uid: string;
  displayName: string;
  email: string;
  isNewUser: boolean;
  hasGoalSelected: boolean;
}

function makeReferralCode(name: string, uid: string): string {
  const prefix = name
    .toUpperCase()
    .replace(/[^A-Z]/g, '')
    .slice(0, 4)
    .padEnd(4, 'D');
  const suffix = uid
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '')
    .slice(0, 4)
    .padEnd(4, '7');
  return `${prefix}${suffix}`.slice(0, 12);
}

/**
 * Triggers native 1-tap Google / Gmail Sign-In, signs into Firebase Auth via GoogleAuthProvider,
 * and merges the student's real profile into Firestore `users/{uid}` matching firestore.rules.
 */
export async function signInWithGoogleGmail(options?: {
  phoneE164?: string;
  preferredLanguage?: 'en' | 'hi';
}): Promise<GoogleAuthResult> {
  if (!authConfig.googleWebClientId) {
    throw new Error('Google Web Client ID is missing in EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID.');
  }

  // Dynamically load @react-native-google-signin/google-signin so Expo Go doesn't crash at import time
  const { GoogleSignin } = await import('@react-native-google-signin/google-signin');

  GoogleSignin.configure({
    webClientId: authConfig.googleWebClientId,
    offlineAccess: false,
  });

  await GoogleSignin.hasPlayServices({ showPlayServicesUpdateDialog: true });
  const signInResponse = (await GoogleSignin.signIn()) as {
    data?: { idToken?: string | null; user?: { name?: string | null; email?: string | null; photo?: string | null } };
    idToken?: string | null;
    user?: { name?: string | null; email?: string | null; photo?: string | null };
  };
  const idToken = signInResponse?.data?.idToken ?? signInResponse?.idToken;

  if (!idToken) {
    throw new Error('Google Sign-In was cancelled or did not return an ID token.');
  }

  const credential = GoogleAuthProvider.credential(idToken);
  const userCred = await signInWithCredential(auth, credential);
  const user = userCred.user;

  const userRef = doc(db, 'users', user.uid);
  const existing = await getDoc(userRef);

  const email = (user.email || signInResponse?.data?.user?.email || signInResponse?.user?.email || 'student@devsamacademy.in').slice(0, 120);
  const rawName =
    user.displayName?.trim() ||
    signInResponse?.data?.user?.name?.trim() ||
    signInResponse?.user?.name?.trim() ||
    email
      .split('@')[0]
      .replace(/[._-]+/g, ' ')
      .replace(/\d+$/, '')
      .trim()
      .replace(/\b\w/g, (c) => c.toUpperCase());
  const displayName = (rawName || 'Student').slice(0, 80);
  const photoUrl = user.photoURL || signInResponse?.data?.user?.photo || signInResponse?.user?.photo || null;
  const cleanPhone = options?.phoneE164?.trim() || undefined;

  if (!user.displayName && displayName) {
    const { updateProfile } = await import('firebase/auth');
    await updateProfile(user, { displayName }).catch(() => undefined);
  }

  if (!existing.exists()) {
    await setDoc(userRef, {
      userId: user.uid,
      displayName,
      email,
      photoUrl,
      ...(cleanPhone ? { phoneE164: cleanPhone } : {}),
      preferredLanguage: options?.preferredLanguage ?? 'en',
      selectedCategory: 'All',
      streakDays: 1,
      referralCode: makeReferralCode(displayName, user.uid),
      referralDiscountAvailable: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(
      userRef,
      {
        displayName,
        photoUrl,
        ...(cleanPhone ? { phoneE164: cleanPhone } : {}),
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
  }

  const existingData = existing.data();
  return {
    uid: user.uid,
    displayName,
    email,
    isNewUser: !existing.exists(),
    hasGoalSelected: Boolean(existingData?.selectedGoalLabel),
  };
}

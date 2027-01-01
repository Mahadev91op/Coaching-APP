import { initializeApp, getApps, getApp, type FirebaseApp } from "firebase/app";
import { getAuth, GoogleAuthProvider, type Auth } from "firebase/auth";
import { getFirestore, type Firestore } from "firebase/firestore";

const firebaseConfig = {
  apiKey: (process.env.NEXT_PUBLIC_FIREBASE_API_KEY || "").trim(),
  authDomain: (process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN || "").trim(),
  projectId: (process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "").trim(),
  storageBucket: (process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET || "").trim(),
  messagingSenderId: (process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID || "").trim(),
  appId: (process.env.NEXT_PUBLIC_FIREBASE_APP_ID || "").trim(),
};

export const FIRESTORE_DATABASE_ID =
  (process.env.NEXT_PUBLIC_FIRESTORE_DATABASE_ID || "").trim() ||
  "ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c";

export const missingEnvKeys: string[] = [];
if (!firebaseConfig.apiKey) missingEnvKeys.push("NEXT_PUBLIC_FIREBASE_API_KEY");
if (!firebaseConfig.authDomain) missingEnvKeys.push("NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN");
if (!firebaseConfig.projectId) missingEnvKeys.push("NEXT_PUBLIC_FIREBASE_PROJECT_ID");
if (!firebaseConfig.appId) missingEnvKeys.push("NEXT_PUBLIC_FIREBASE_APP_ID");

export const isFirebaseConfigured = missingEnvKeys.length === 0;

let app: FirebaseApp | null = null;
let auth: Auth | null = null;
let db: Firestore | null = null;

if (typeof window !== "undefined" && isFirebaseConfigured) {
  app = getApps().length > 0 ? getApp() : initializeApp(firebaseConfig);
  auth = getAuth(app);
  db = getFirestore(app, FIRESTORE_DATABASE_ID);
}

export const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

export function getClientDb(): Firestore | null {
  if (!db && typeof window !== "undefined" && isFirebaseConfigured) {
    app = getApps().length > 0 ? getApp() : initializeApp(firebaseConfig);
    auth = getAuth(app);
    db = getFirestore(app, FIRESTORE_DATABASE_ID);
  }
  return db;
}

export function getClientAuth(): Auth | null {
  if (!auth && typeof window !== "undefined" && isFirebaseConfigured) {
    app = getApps().length > 0 ? getApp() : initializeApp(firebaseConfig);
    auth = getAuth(app);
    db = getFirestore(app, FIRESTORE_DATABASE_ID);
  }
  return auth;
}

export function requireDb(): Firestore {
  const instance = getClientDb();
  if (!instance) {
    throw new Error(
      "Firebase is not configured yet. Copy .env.example to .env.local and add your public Firebase keys."
    );
  }
  return instance;
}

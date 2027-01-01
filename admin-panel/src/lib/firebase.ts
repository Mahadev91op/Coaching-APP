import { initializeApp, type FirebaseApp } from "firebase/app";
import { getAuth, GoogleAuthProvider, type Auth } from "firebase/auth";
import { getFirestore, type Firestore } from "firebase/firestore";

const firebaseConfig = {
  apiKey: (import.meta.env.VITE_FIREBASE_API_KEY || "").trim(),
  authDomain: (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || "").trim(),
  projectId: (import.meta.env.VITE_FIREBASE_PROJECT_ID || "").trim(),
  storageBucket: (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || "").trim(),
  messagingSenderId: (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || "").trim(),
  appId: (import.meta.env.VITE_FIREBASE_APP_ID || "").trim(),
};

export const FIRESTORE_DATABASE_ID =
  (import.meta.env.VITE_FIRESTORE_DATABASE_ID || "").trim() ||
  "ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c";

export const SUPER_ADMIN_EMAIL = (
  (import.meta.env.VITE_SUPER_ADMIN_EMAIL || "").trim() ||
  "mahadevtanti191@gmail.com"
).toLowerCase();

export const missingEnvKeys: string[] = [];
if (!firebaseConfig.apiKey) missingEnvKeys.push("VITE_FIREBASE_API_KEY");
if (!firebaseConfig.authDomain) missingEnvKeys.push("VITE_FIREBASE_AUTH_DOMAIN");
if (!firebaseConfig.projectId) missingEnvKeys.push("VITE_FIREBASE_PROJECT_ID");
if (!firebaseConfig.appId) missingEnvKeys.push("VITE_FIREBASE_APP_ID");

export const isFirebaseConfigured = missingEnvKeys.length === 0;

let app: FirebaseApp | null = null;
let auth: Auth | null = null;
let db: Firestore | null = null;

if (isFirebaseConfigured) {
  app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  db = getFirestore(app, FIRESTORE_DATABASE_ID);
}

export const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

export { app, auth, db };

export function requireDb(): Firestore {
  if (!db) {
    throw new Error("Firebase is not configured yet. Add your VITE_FIREBASE_* keys in .env.");
  }
  return db;
}

const { getFirestore, getApps, initializeApp } = require('firebase/app');
const { getFirestore, collection, getDocs } = require('firebase/firestore');

// Read env
const fs = require('fs');
const env = fs.readFileSync('e:\\gurukuldesk\\student-web\\.env.local', 'utf8');
const config = {};
env.split('\n').forEach(line => {
  const parts = line.split('=');
  const key = parts[0].trim();
  const value = parts.slice(1).join('=').trim();
  config[key] = value;
});

console.log('Config:', config);

// Initialize
const app = getApps().length === 0 ? initializeApp({
  apiKey: config.NEXT_PUBLIC_FIREBASE_API_KEY,
  authDomain: config.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,
  projectId: config.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
  storageBucket: config.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: config.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID,
  appId: config.NEXT_PUBLIC_FIREBASE_APP_ID
}) : getApp();

const db = getFirestore(app, config.NEXT_PUBLIC_FIRESTORE_DATABASE_ID);

// Read batches
const col = collection(db, 'batches');
getDocs(col).then(snap => {
  console.log('Batch count:', snap.size);
  snap.docs.forEach(d => {
    const data = d.data();
    console.log(' -', d.id, ':', data.title, 'isEnabled:', data.isEnabled);
  });
}).catch(e => console.error('Error:', e.message));
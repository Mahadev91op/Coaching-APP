const admin = require('firebase-admin');
const serviceAccount = require('./e:/gurukuldesk/student-web/serviceAccountKey.json');
admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});
const db = admin.firestore();
const batchesRef = db.collection('batches');
batchesRef.get().then(snap => {
  console.log('Batches count:', snap.size);
  snap.forEach(doc => {
    console.log('Batch:', doc.id, '->', doc.data().title);
  });
}).catch(e => console.error('Error:', e));
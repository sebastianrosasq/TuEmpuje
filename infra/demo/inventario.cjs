// Inventario agregado del proyecto antes de preparar una demostración.
const { createRequire } = require('node:module');
const path = require('node:path');
const admin = createRequire(path.join(__dirname, '..', 'functions', 'index.js'));
const { initializeApp, applicationDefault } = admin('firebase-admin/app');
const { getFirestore } = admin('firebase-admin/firestore');
initializeApp({ credential: applicationDefault(), projectId: 'tuempuje-dev-e1835b' });
const db = getFirestore();
async function main() {
  for (const collection of await db.listCollections()) {
    const snapshot = await collection.get();
    console.log(`${collection.id}: ${snapshot.size}`);
    if (collection.id === 'opportunities') {
      let applications = 0, messages = 0;
      for (const opportunity of snapshot.docs) {
        const rows = await opportunity.ref.collection('applications').get();
        applications += rows.size;
        for (const row of rows.docs) messages += (await row.ref.collection('messages').count().get()).data().count;
      }
      console.log(`  postulaciones: ${applications}; mensajes: ${messages}`);
    }
  }
}
main().catch(error => { console.error(error.message); process.exitCode = 1; });

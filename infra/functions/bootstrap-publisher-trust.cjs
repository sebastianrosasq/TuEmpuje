// Preserve the publishing history of existing accounts before enabling first-offer review.
// Read-only by default. Run with --project PROJECT_ID; --apply writes only missing trust records.
const { initializeApp, applicationDefault } = require('firebase-admin/app');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');
async function main(args) {
  const project = args[args.indexOf('--project') + 1];
  if (!args.includes('--project') || !project || project.startsWith('--')) throw new Error('Indica --project');
  initializeApp({ projectId: project, ...(process.env.FIRESTORE_EMULATOR_HOST ? {} : { credential: applicationDefault() }) });
  const db = getFirestore();
  const offers = await db.collection('opportunities').where('status', '==', 'published').get();
  const owners = new Map();
  for (const doc of offers.docs) if (typeof doc.get('ownerId') === 'string' && doc.get('ownerId')) owners.set(doc.get('ownerId'), doc.id);
  let missing = 0;
  for (const [uid, id] of owners) {
    const ref = db.collection('publisherTrust').doc(uid);
    if ((await ref.get()).exists) continue;
    missing++;
    if (args.includes('--apply')) await db.runTransaction(async tx => {
      if ((await tx.get(ref)).exists) return;
      const offer = await tx.get(db.collection('opportunities').doc(id));
      if (!offer.exists || offer.get('status') !== 'published' || offer.get('ownerId') !== uid) return;
      tx.create(ref, { approved: true, firstApprovedOpportunityId: id, origin: 'existing-published-offer', approvedAt: FieldValue.serverTimestamp() });
    });
  }
  console.log(JSON.stringify({ project, apply: args.includes('--apply'), publishedOwners: owners.size, missingTrustRecords: missing }));
}
if (require.main === module) main(process.argv.slice(2)).catch(error => { console.error(error.message); process.exitCode = 1; });

const { initializeApp, applicationDefault } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore, Timestamp } = require('firebase-admin/firestore');
const { createDeletionService } = require('./account-deletion.cjs');


async function listPending(db) {
  const snapshot = await db.collection('deletionRequests').where('status', '==', 'pending').limit(100).get();
  return snapshot.docs.map(doc => ({ uid: doc.id, requestedAt: doc.get('requestedAt')?.toDate().toISOString() ?? null }));
}

async function processRequest(db, uid) {
  if (!uid || uid.includes('/') || uid.length > 128) throw new Error('Identificador de cuenta inválido');
  const request = await db.collection('deletionRequests').doc(uid).get();
  if (!request.exists || request.get('status') !== 'pending') throw new Error('No existe una solicitud pendiente para esa cuenta');
  await createDeletionService(db)(uid);
}

async function cleanupCompleted(db, auth) {
  const expired = await db.collection('deletionJobs').where('expireAt', '<=', Timestamp.now()).limit(100).get();
  let removed = 0;
  for (const doc of expired.docs) {
    if (!doc.get('completedAt')) continue;
    try { await auth.getUser(doc.id); continue; }
    catch (error) { if (error.code !== 'auth/user-not-found') throw error; }
    await doc.ref.delete();
    removed++;
  }
  return removed;
}

async function main(args) {
  const projectAt = args.indexOf('--project');
  const projectId = projectAt >= 0 ? args[projectAt + 1] : '';
  if (!projectId || projectId.startsWith('-')) throw new Error('Indica el proyecto con --project');
  const options = { projectId };
  if (!process.env.FIRESTORE_EMULATOR_HOST) options.credential = applicationDefault();
  initializeApp(options);
  const db = getFirestore();
  if (args[0] === 'list') console.log(JSON.stringify(await listPending(db), null, 2));
  else if (args[0] === 'process') {
    if (!args.includes('--confirm')) throw new Error('La eliminación es irreversible: verifica el identificador e incluye --confirm');
    await processRequest(db, args[1]);
    console.log('La cuenta y sus datos asociados fueron eliminados');
  } else if (args[0] === 'cleanup') {
    if (!args.includes('--confirm')) throw new Error('La limpieza requiere --confirm');
    console.log(`Bloqueos temporales retirados: ${await cleanupCompleted(db, getAuth())}`);
  } else throw new Error('Usa list, process <uid> --confirm o cleanup --confirm');
}

if (require.main === module) main(process.argv.slice(2)).catch(error => { console.error(error.message); process.exitCode = 1; });
module.exports = { listPending, processRequest, cleanupCompleted };

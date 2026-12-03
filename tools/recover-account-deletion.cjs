// Administrative recovery for a deletion that finished data cleanup but lost its user session.
// Dry-run by default. Never resumes earlier stages or deletes a user without stage 5 evidence.
const { createRequire } = require('node:module');
const fromFunctions = createRequire(require.resolve('../infra/functions/package.json'));
const { initializeApp, applicationDefault, deleteApp } = fromFunctions('firebase-admin/app');
const { getAuth } = fromFunctions('firebase-admin/auth');
const { getFirestore, FieldValue, Timestamp } = fromFunctions('firebase-admin/firestore');

async function main() {
  const uid = process.argv.find(arg => arg.startsWith('--uid='))?.slice(6);
  if (!uid || !/^[A-Za-z0-9_-]{1,128}$/.test(uid)) throw Error('Indica --uid=<UID de la cuenta en eliminación>');
  const app = initializeApp({ projectId: 'tuempuje-dev-e1835b', credential: applicationDefault() }, 'deletion-recovery');
  try {
    const db = getFirestore(app);
    const marker = db.doc(`deletionJobs/${uid}`);
    const snapshot = await marker.get();
    const job = snapshot.data();
    if (!job || job.ownerId !== uid || Number(job.stage) !== 5 || job.completedAt) {
      throw Error('La tarea no está detenida en la etapa 5; no se modificó ninguna cuenta');
    }
    const lease = job.leaseUntil?.toMillis?.() ?? Date.parse(String(job.leaseUntil ?? ''));
    if (!Number.isFinite(lease) || lease > Date.now()) throw Error('La tarea aún tiene un bloqueo activo o inválido');
    const profile = await db.doc(`users/${uid}`).get();
    if (profile.exists) throw Error('El perfil aún existe; la limpieza de datos no está completa');
    if (!process.argv.includes('--apply')) {
      console.log('Etapa 5 comprobada y bloqueo vencido. Agrega --apply para concluir la identidad.');
      return;
    }
    try {
      await getAuth(app).deleteUser(uid);
    } catch (error) {
      if (error.code !== 'auth/user-not-found') throw error;
    }
    await db.runTransaction(async transaction => {
      const current = (await transaction.get(marker)).data();
      if (!current || current.ownerId !== uid || Number(current.stage) !== 5 || current.completedAt) {
        throw Error('La tarea cambió; no se marca como terminada');
      }
      const currentLease = current.leaseUntil?.toMillis?.() ?? Date.parse(String(current.leaseUntil ?? ''));
      if (!Number.isFinite(currentLease) || currentLease > Date.now()) throw Error('Otro proceso retomó la tarea');
      transaction.update(marker, {
        stage: 6,
        completedAt: FieldValue.serverTimestamp(),
        leaseUntil: Timestamp.fromMillis(0),
        expireAt: Timestamp.fromMillis(Date.now() + 2 * 3600000),
      });
    });
    console.log('Identidad eliminada y tarea de eliminación cerrada. Verifica los datos restantes antes de archivar el caso.');
  } finally {
    await deleteApp(app);
  }
}

main().catch(error => {
  console.error('Recuperación no completada:', error.code || 'unknown', String(error.message || '').slice(0, 180));
  process.exitCode = 1;
});

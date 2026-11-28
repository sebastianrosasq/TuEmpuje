/* Asigna los claims mínimos para el piloto. Requiere ADC de una cuenta Firebase administradora.
 * Uso: node grant-demo-cv-access.cjs --project ID --confirm UID [UID...]
 * Revocar: agrega --revoke. Nunca usa ni conoce credenciales de Supabase. */
const path = require('node:path');
const admin = require('node:module').createRequire(path.join(__dirname, '..', 'functions', 'index.js'));
const { initializeApp, applicationDefault } = admin('firebase-admin/app');
const { getAuth } = admin('firebase-admin/auth');

const args = process.argv.slice(2);
const projectAt = args.indexOf('--project');
const projectId = projectAt >= 0 ? args[projectAt + 1] : '';
const ids = args.filter((value, index) => !value.startsWith('--') && index !== projectAt + 1);
if (!args.includes('--confirm') || !projectId || !ids.length) {
  throw new Error('Uso: node grant-demo-cv-access.cjs --project ID --confirm UID [UID...]');
}
initializeApp({ credential: applicationDefault(), projectId });
const revoke = args.includes('--revoke');

(async () => {
  for (const uid of ids) {
    const user = await getAuth().getUser(uid);
    const claims = { ...(user.customClaims || {}) };
    if (revoke) {
      delete claims.cvStorageEnabled;
      if (claims.role === 'authenticated') delete claims.role;
    } else {
      claims.role = 'authenticated';
      claims.cvStorageEnabled = true;
    }
    await getAuth().setCustomUserClaims(uid, claims);
    console.log(`${revoke ? 'Revocado' : 'Habilitado'}: ${uid}`);
  }
  console.log('Los usuarios deben reabrir sesión o la app forzará un refresco del token al adjuntar un CV grande.');
})().catch((error) => { console.error(error); process.exitCode = 1; });

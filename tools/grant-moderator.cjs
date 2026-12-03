// Run locally with administrator ADC. Explicit account selection; never grants to a browser caller.
const { createRequire } = require('node:module');
const fromFunctions = createRequire(require.resolve('../infra/functions/package.json'));
const { initializeApp, applicationDefault } = fromFunctions('firebase-admin/app');
const { getAuth } = fromFunctions('firebase-admin/auth');
const { getFirestore, FieldValue } = fromFunctions('firebase-admin/firestore');
async function main() {
  const email = process.argv.find(arg => arg.startsWith('--email='))?.slice(8);
  if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw Error('Indica --email=<cuenta del responsable>');
  initializeApp({projectId:'tuempuje-dev-e1835b',credential:applicationDefault()});
  const user = await getAuth().getUserByEmail(email);
  if (user.disabled || !user.emailVerified) throw Error('La cuenta debe estar activa y verificada');
  if (!process.argv.includes('--apply')) { console.log('Cuenta encontrada. Agrega --apply para autorizarla como responsable de moderación.'); return; }
  const enabled = !process.argv.includes('--revoke');
  const ref = getFirestore().doc(`moderators/${user.uid}`);
  await ref.set({enabled,name:user.displayName || 'Equipo TuEmpuje',updatedAt:FieldValue.serverTimestamp()});
  if ((await ref.get()).data()?.enabled !== enabled) throw Error('No se confirmó el permiso de moderación');
  console.log('Permiso de moderación actualizado. No se modificaron otras cuentas.');
}
main().catch(error => {
  console.error('Moderación falló:', error.code || 'unknown', error.response?.status || '', String(error.message || '').slice(0, 300));
  process.exitCode = 1;
});

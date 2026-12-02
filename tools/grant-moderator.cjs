// Run locally with administrator ADC. Explicit account selection; never grants to a browser caller.
const { initializeApp, applicationDefault } = require('../infra/functions/node_modules/firebase-admin/app');
const { getAuth } = require('../infra/functions/node_modules/firebase-admin/auth');
const { getFirestore, FieldValue } = require('../infra/functions/node_modules/firebase-admin/firestore');
async function main() {
  const email = process.argv.find(arg => arg.startsWith('--email='))?.slice(8);
  if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw Error('Indica --email=<cuenta del responsable>');
  initializeApp({projectId:'tuempuje-dev-e1835b',credential:applicationDefault()});
  const user = await getAuth().getUserByEmail(email);
  if (user.disabled || !user.emailVerified) throw Error('La cuenta debe estar activa y verificada');
  if (!process.argv.includes('--apply')) { console.log('Cuenta encontrada. Agrega --apply para autorizarla como responsable de moderación.'); return; }
  await getFirestore().doc(`moderators/${user.uid}`).set({enabled:!process.argv.includes('--revoke'),name:user.displayName || 'Equipo TuEmpuje',updatedAt:FieldValue.serverTimestamp()});
  console.log('Permiso de moderación actualizado. No se modificaron otras cuentas.');
}
main().catch(error => {console.error(error.code || error.message);process.exitCode=1;});

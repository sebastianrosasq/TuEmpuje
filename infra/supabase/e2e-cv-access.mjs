// Prueba de autorización del CV privado contra el proyecto real (Fase 3, puerta de cierre).
// Usa las cuentas de prueba de .env.demo.local y la configuración de android/supabase.local.properties.
// Uso: node infra/supabase/e2e-cv-access.mjs
// No imprime contraseñas ni tokens y borra todo lo que crea.
import { readFile } from 'node:fs/promises';
import { initializeApp } from 'firebase/app';
import { getAuth, signInWithEmailAndPassword, signOut } from 'firebase/auth';

const root = new URL('../../', import.meta.url);
const props = Object.fromEntries((await readFile(new URL('android/supabase.local.properties', root), 'utf8'))
  .split(/\r?\n/).filter((line) => line.includes('=')).map((line) => [line.slice(0, line.indexOf('=')).trim(), line.slice(line.indexOf('=') + 1).trim()]));
const config = JSON.parse(await readFile(new URL('android/app/google-services.json', root), 'utf8'));
const accounts = JSON.parse(await readFile(new URL('infra/.env.demo.local', root), 'utf8'));
const client = config.client.find((item) => item.client_info.android_client_info.package_name === 'pe.tuempuje.app');
const base = props.url.replace(/\/$/, '');
const key = props.publishableKey;
if (!base.startsWith('https://') || !key.startsWith('sb_publishable_')) throw new Error('Configuración de Supabase incompleta');

async function tokenFor(account, name) {
  const app = initializeApp({ apiKey: client.api_key[0].current_key, appId: client.client_info.mobilesdk_app_id, projectId: config.project_info.project_id }, name);
  const auth = getAuth(app);
  const { user } = await signInWithEmailAndPassword(auth, account.email, account.password);
  const token = await user.getIdToken(true);
  const claims = (await user.getIdTokenResult()).claims;
  await signOut(auth);
  return { uid: user.uid, token, enabled: claims.cvStorageEnabled === true };
}

const call = (method, path, token, { body, type } = {}) => fetch(`${base}${path}`, {
  method,
  headers: { apikey: key, ...(token ? { Authorization: `Bearer ${token}` } : {}), ...(type ? { 'Content-Type': type } : {}), ...(method === 'POST' && path.startsWith('/rest') ? { Prefer: 'return=minimal' } : {}) },
  body,
});

const results = [];
async function check(name, expectOk, response) {
  const ok = response.status >= 200 && response.status < 300;
  const detail = ok ? '' : (await response.text()).slice(0, 140).replace(/\s+/g, ' ');
  results.push({ name, passed: ok === expectOk, status: response.status, detail });
}

const applicant = await tokenFor(accounts.worker, 'p1');
const employer = await tokenFor(accounts.employer, 'e1');
if (!applicant.enabled || !employer.enabled) throw new Error('Las cuentas de prueba no tienen el claim cvStorageEnabled');

const pdf = Buffer.from('%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n');
const shared = `${applicant.uid}/e2e-compartido-${Date.now()}.pdf`;
const privateFile = `${applicant.uid}/e2e-privado-${Date.now()}.pdf`;
const object = (path) => `/storage/v1/object/application-cvs/${path.split('/').map(encodeURIComponent).join('/')}`;
// Igual que la app: cada lectura usa una URL única para que la CDN no sirva una copia previa.
const read = (path) => `/storage/v1/object/application-cvs/${path.split('/').map(encodeURIComponent).join('/')}?nonce=${crypto.randomUUID()}`;

try {
  await check('P1 sube su CV', true, await call('PUT', object(shared), applicant.token, { body: pdf, type: 'application/pdf' }));
  await check('P1 sube un segundo CV sin compartir', true, await call('PUT', object(privateFile), applicant.token, { body: pdf, type: 'application/pdf' }));
  await check('P1 sube un archivo que no es PDF (rechazado)', false, await call('POST', object(`${applicant.uid}/e2e-texto.txt`), applicant.token, { body: 'hola', type: 'text/plain' }));
  await check('E1 intenta subir en la carpeta de P1 (rechazado)', false, await call('POST', object(`${applicant.uid}/intruso.pdf`), employer.token, { body: pdf, type: 'application/pdf' }));
  await check('E1 lee antes de que P1 comparta (rechazado)', false, await call('GET', read(shared), employer.token));
  await check('Sin sesión no se puede leer (rechazado)', false, await call('GET', read(shared), null));
  await check('P1 comparte el CV con E1', true, await call('POST', '/rest/v1/cv_shares', applicant.token, {
    type: 'application/json', body: JSON.stringify({ object_path: shared, owner_uid: applicant.uid, recipient_uid: employer.uid, opportunity_id: 'e2e' }),
  }));
  await check('E1 crea un permiso a su favor sobre otro archivo (rechazado)', false, await call('POST', '/rest/v1/cv_shares', employer.token, {
    type: 'application/json', body: JSON.stringify({ object_path: privateFile, owner_uid: applicant.uid, recipient_uid: employer.uid, opportunity_id: 'e2e' }),
  }));
  await check('E1 lee el CV compartido', true, await call('GET', read(shared), employer.token));
  await check('E1 lee el CV no compartido de P1 (rechazado)', false, await call('GET', read(privateFile), employer.token));
  await check('P1 lee su propio CV', true, await call('GET', read(privateFile), applicant.token));
  await check('P1 retira el permiso', true, await call('DELETE', `/rest/v1/cv_shares?object_path=eq.${encodeURIComponent(shared)}`, applicant.token));
  await check('E1 lee tras el retiro (rechazado)', false, await call('GET', read(shared), employer.token));
} finally {
  const cleanup = await call('DELETE', '/storage/v1/object/application-cvs', applicant.token, { type: 'application/json', body: JSON.stringify({ prefixes: [shared, privateFile] }) });
  await check('P1 borra sus archivos', true, cleanup);
  const leftovers = await call('POST', '/storage/v1/object/list/application-cvs', applicant.token, { type: 'application/json', body: JSON.stringify({ prefix: `${applicant.uid}/`, search: 'e2e-' }) });
  const files = leftovers.ok ? await leftovers.json() : null;
  results.push({ name: 'Sin archivos huérfanos de la prueba', passed: Array.isArray(files) && files.length === 0, status: leftovers.status, detail: files ? `${files.length} restantes` : '' });
}

for (const r of results) console.log(`${r.passed ? 'OK   ' : 'FALLA'} ${r.name} [${r.status}]${r.passed ? '' : ' ' + r.detail}`);
const failed = results.filter((r) => !r.passed).length;
console.log(`\n${results.length - failed}/${results.length} comprobaciones correctas`);
process.exitCode = failed ? 1 : 0;

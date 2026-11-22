import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js';
import { getAuth, inMemoryPersistence, setPersistence, signInWithEmailAndPassword, signInWithPopup, GoogleAuthProvider, signOut } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js';
import { getFirestore, doc, runTransaction, serverTimestamp } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js';

const $ = id => document.getElementById(id);
const status = $('status');
const show = (message, error = false) => { status.textContent = message; status.classList.toggle('error', error); };
const signIn = $('sign-in'), confirm = $('confirm'), consent = $('consent');
let auth, db, busy = false;
function controls(disabled) {
  busy = disabled;
  $('email-form').querySelectorAll('input, button').forEach(element => element.disabled = disabled);
  $('google').disabled = disabled;
  $('send').disabled = disabled || !consent.checked;
  $('cancel').disabled = disabled;
}
function explainError(error) {
  if (error?.code === 'auth/popup-closed-by-user') return 'No se completó el acceso con Google. Puedes intentarlo de nuevo.';
  if (error?.code === 'auth/popup-blocked') return 'El navegador bloqueó la ventana de Google. Permite ventanas emergentes y vuelve a intentar.';
  if (error?.code === 'permission-denied') return 'No se pudo verificar que el acceso sea reciente. Cierra sesión y vuelve a ingresar para intentarlo.';
  if (error?.code?.startsWith('auth/')) return 'No se pudo confirmar tu identidad. Verifica tu cuenta y vuelve a intentarlo.';
  return 'No se pudo confirmar la operación. Revisa tu conexión y vuelve a intentarlo.';
}
async function ready() {
  const response = await fetch('/__/firebase/init.json', { cache: 'no-store' });
  if (!response.ok) throw new Error('config');
  const config = await response.json();
  const app = initializeApp(config);
  auth = getAuth(app); db = getFirestore(app);
  await setPersistence(auth, inMemoryPersistence);
}
function authenticated() {
  $('password').value = '';
  show('Identidad confirmada. Revisa los detalles antes de enviar la solicitud.');
  signIn.hidden = true; confirm.hidden = false;
}
$('email-form').addEventListener('submit', async event => {
  event.preventDefault(); if (busy || !auth) return;
  controls(true);
  try { await signInWithEmailAndPassword(auth, $('email').value.trim(), $('password').value); authenticated(); }
  catch (error) { $('password').value = ''; show(explainError(error), true); }
  finally { controls(false); }
});
$('google').addEventListener('click', async () => {
  if (busy || !auth) return;
  controls(true);
  try { await signInWithPopup(auth, new GoogleAuthProvider()); authenticated(); }
  catch (error) { show(explainError(error), true); }
  finally { controls(false); }
});
consent.addEventListener('change', () => { $('send').disabled = busy || !consent.checked; });
$('send').addEventListener('click', async () => {
  if (busy || !auth?.currentUser || !consent.checked) return;
  controls(true);
  try {
    await auth.currentUser.getIdToken(true);
    const ref = doc(db, 'deletionRequests', auth.currentUser.uid);
    const created = await runTransaction(db, async transaction => {
      if ((await transaction.get(ref)).exists()) return false;
      transaction.set(ref, { status: 'pending', requestedAt: serverTimestamp() });
      return true;
    });
    await signOut(auth).catch(() => {});
    confirm.hidden = true;
    show(created ? 'Solicitud enviada. El equipo la procesará manualmente; la cuenta aún no ha sido eliminada.' : 'Ya existe una solicitud pendiente para esta cuenta. La eliminación aún no se ha completado.');
  } catch (error) { show(explainError(error), true); }
  finally { controls(false); }
});
$('cancel').addEventListener('click', async () => {
  if (busy) return;
  await signOut(auth); consent.checked = false; confirm.hidden = true; signIn.hidden = false; show('No se envió ninguna solicitud.');
});
controls(true);
ready().then(() => controls(false)).catch(() => show('El servicio no está disponible en este momento. Vuelve a intentarlo más tarde.', true));

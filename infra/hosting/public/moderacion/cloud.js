import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js';
import { getAuth, inMemoryPersistence, setPersistence, signInWithPopup, GoogleAuthProvider, signOut } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js';
const status = document.querySelector('#message');
try {
  const config = await (await fetch('/__/firebase/init.json', {cache:'no-store'})).json();
  const auth = getAuth(initializeApp(config));
  await setPersistence(auth, inMemoryPersistence);
  const login = document.createElement('button'); login.textContent = 'Iniciar sesión del equipo';
  document.querySelector('header').append(login);
  login.onclick = async () => {
    try {
      if (auth.currentUser) { await signOut(auth); location.reload(); return; }
      await signInWithPopup(auth, new GoogleAuthProvider());
      login.textContent = 'Cerrar sesión';
      window.moderationApi = async (url, options = {}) => {
        if (!auth.currentUser) throw Error('Inicia sesión nuevamente');
        const [,queue,id] = url.match(/^\/api\/([^/]+)(?:\/([^/]+)\/resolve)?$/) || [];
        const data = options.body ? JSON.parse(options.body) : {};
        const token = await auth.currentUser.getIdToken();
        const response = await fetch('https://abwhnlkguvqxilmmucdh.supabase.co/functions/v1/moderation', {method:'POST',headers:{authorization:`Bearer ${token}`,'content-type':'application/json'},body:JSON.stringify({operation:id?'resolve':'list',queue,id,...data})});
        const result = await response.json();
        if (!response.ok) throw Error(result.message || 'No se pudo completar la revisión');
        return id ? result : result.items;
      };
      if (!window.moderationLoad) await import('./app.js');
      await window.moderationLoad();
    } catch (error) { status.textContent = error.message; }
  };
  status.textContent = 'Acceso restringido al equipo de revisión autorizado';
} catch (_) { status.textContent = 'No se pudo cargar la configuración. Actualiza la página'; }

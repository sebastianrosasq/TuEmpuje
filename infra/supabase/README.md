# CV privado del piloto

Firebase continúa gestionando cuentas y Firestore. Supabase Storage solo guarda PDF de hasta 5 MB para las cuentas demo que tengan los claims `role: authenticated` y `cvStorageEnabled: true`.

1. Cree un proyecto Supabase Free y configure **Firebase Auth** como Third-Party Auth con el mismo project ID de Firebase.
2. Ejecute `setup.sql` en SQL Editor. El bucket queda privado y las políticas permiten al dueño subir, descargar y borrar; al empleador receptor leer solamente los archivos que le fueron compartidos; y niegan a cualquier tercera cuenta.
3. Copie `infra/supabase/.env.example` como `android/supabase.local.properties` y complete solo `url` y `publishableKey`. Es un archivo ignorado por Git. No use `service_role` en Android.
4. Con credenciales de administrador locales, habilite únicamente IDs demo: `node infra/supabase/grant-demo-cv-access.cjs --project ID --confirm UID`.

Firestore conserva solo los metadatos privados (`provider`, `storagePath`, nombre, tamaño, tipo y estado) para los nuevos archivos extendidos. Los CV existentes de hasta 700 kB permanecen como respaldo en Firestore y no se migran. La eliminación de cuenta debe incluir el borrado manual de la carpeta `{uid}/` de `application-cvs` mientras no se active un backend de producción.

La aplicación valida el PDF antes de la red y, si Supabase no está configurado o la cuenta no tiene el claim del piloto, mantiene automáticamente el límite Firestore de 700 kB. Nunca debe sustituirse la publishable key por `service_role`.

## Prueba de autorización con tres roles

`npm run test:cv-e2e` (desde `infra/`) usa las cuentas de prueba de `.env.demo.local` contra el proyecto configurado en `android/supabase.local.properties` y comprueba 15 casos: el dueño sube, lee, comparte, retira y borra; la empresa receptora solo lee lo compartido; sin sesión o sin permiso se rechaza; no se aceptan archivos que no sean PDF ni subidas en carpetas ajenas; y no quedan archivos huérfanos.

La CDN de Supabase guarda respuestas autenticadas por persona. Por eso la app agrega un `nonce` único a cada descarga: sin él, una persona a la que se le retiró el permiso podía seguir viendo la copia en caché de su última lectura.

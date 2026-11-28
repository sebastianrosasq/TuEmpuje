# CV privado del piloto

Firebase continúa gestionando cuentas y Firestore. Supabase Storage solo guarda PDF de hasta 5 MB para las cuentas demo que tengan los claims `role: authenticated` y `cvStorageEnabled: true`.

1. Cree un proyecto Supabase Free y configure **Firebase Auth** como Third-Party Auth con el mismo project ID de Firebase.
2. Ejecute `setup.sql` en SQL Editor. El bucket queda privado y las políticas permiten al dueño subir, descargar y borrar; al empleador receptor leer solamente los archivos que le fueron compartidos; y niegan a cualquier tercera cuenta.
3. Copie `.env.example` como `android/supabase.local.properties` y complete solo `url` y `publishableKey`. Es un archivo ignorado por Git. No use `service_role` en Android.
4. Con credenciales de administrador locales, habilite únicamente IDs demo: `node infra/supabase/grant-demo-cv-access.cjs --project ID --confirm UID`.

Firestore conserva solo los metadatos privados (`provider`, `storagePath`, nombre, tamaño, tipo y estado) para los nuevos archivos extendidos. Los CV existentes de hasta 700 kB permanecen como respaldo en Firestore y no se migran. La eliminación de cuenta debe incluir el borrado manual de la carpeta `{uid}/` de `application-cvs` mientras no se active un backend de producción.

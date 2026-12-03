# Servidor privado del piloto

La app mantiene Firebase Auth y sus datos actuales. Edge Functions valida el JWT de Firebase (firma, proyecto, emisor, tiempos), consulta el estado vigente de la cuenta y comprueba el bloqueo de eliminación. Una clave publicable de Supabase no identifica a una persona.

Las funciones usan `verify_jwt = false` porque la comprobación de firma corresponde aquí al verificador de Firebase del propio servidor; no se acepta una petición por tener `apikey`. El controlador exige sesión antes de leer el cuerpo o ejecutar la operación. Los orígenes web se autorizan de forma explícita; Android no depende de CORS.

## Preparación administrativa

1. Revisar `node tools/prepare-edge-service-account.cjs`. La ejecución por defecto solo muestra las acciones previstas. `--apply` crea una identidad dedicada al proyecto de desarrollo, un rol con permisos enumerados y una única clave en `infra/supabase/.env.edge.local`, ignorado por Git. No concede Owner/Editor ni activa facturación. La cuenta de servicio no puede crear usuarios ni cambiar contraseñas o claims.
2. Iniciar sesión con `npx supabase login` en este equipo. Nunca pegar tokens en un chat, en Android ni en un comando guardado en el repositorio.
3. Desde `infra/`, utilizar la CLI con `--workdir .` para que encuentre `supabase/config.toml`. Seleccionar exclusivamente la referencia del proyecto que figura en la URL local de Supabase de TuEmpuje; verificarla antes de desplegar.
4. Subir el archivo ignorado mediante `supabase secrets set --env-file supabase/.env.edge.local --project-ref REFERENCIA`. Los secretos de servidor no se copian al APK.
5. Desplegar `auth-check` y después cada endpoint terminado. El ejemplo de configuración de funciones futuras no acredita que estén implementadas ni desplegadas.

`FIREBASE_PROJECT_ID` y `FIREBASE_SERVICE_ACCOUNT_JSON` son obligatorios. `ALLOWED_WEB_ORIGINS` contiene los orígenes administrativos separados por comas; su valor vacío deniega navegadores y permite clientes nativos con JWT válido. No usar comodines para el panel administrativo.

## Verificación y límites

Comprobar tipos con `npx deno check --config supabase/functions/deno.json supabase/functions/auth-check/index.ts`. El endpoint solo devuelve la identidad de su propia sesión; no devuelve claves, perfiles ni credenciales. Registra códigos y un identificador de petición, sin JWT, textos del CV o prompts.

El código limita el tamaño del cuerpo y las esperas de red. La verificación de una cuenta incluye revocación y deshabilitación; `auth_time` reciente se reserva para operaciones como eliminación. Cada operación posterior debe comprobar también sus permisos sobre la oferta/postulación. Autenticación por sí sola nunca autoriza leer otros perfiles.

La comprobación de tipos no demuestra despliegue, permisos IAM, acceso con tres cuentas ni revocación real. Si falta una sesión administrativa o secreto, el servicio devuelve un error de configuración y no continúa con una operación privilegiada.

## Fuentes de implementación

- [Firebase: requisitos para verificar un ID token](https://firebase.google.com/docs/auth/admin/verify-id-tokens).
- [Supabase: cabeceras de autorización y comprobación de plataforma](https://supabase.com/docs/guides/functions/auth-headers).
- [Google: consulta administrativa de cuentas y permisos requeridos](https://cloud.google.com/identity-platform/docs/reference/rest/v1/projects.accounts/lookup).
- [Supabase: integración de Firebase Auth](https://supabase.com/docs/guides/auth/third-party/firebase-auth).

## Resumen de candidatos (8.3)

`summarize-candidates` requiere sesión real con correo verificado y propiedad actual de la oportunidad. Acepta hasta diez IDs de postulaciones existentes y activas; lee únicamente sus textos profesionales compartidos. No consulta el perfil privado ni el PDF ni las notas internas. Omite fragmentos con contactos o atributos personales detectados; esto reduce exposición, no garantiza reconocer todo dato personal posible en texto libre.

Configurar `GEMINI_API_KEY` y `GEMINI_MODEL` como secretos de Edge Functions. No reutilizar claves desde Android ni cambiar el proveedor personal de Firebase AI Logic. Si faltan secretos o acceso, se conserva la revisión manual. Confirmar las condiciones vigentes de uso/privacidad del proyecto de IA antes de enviar datos reales.

El servidor usa alias para el modelo, valida citas contra fuentes completas y devuelve una tabla con las mismas columnas para cada candidato. No calcula puntajes ni rankings. Una cita literal no demuestra por sí sola que la interpretación semántica del modelo sea correcta: la empresa revisa el resultado.

`serverQuotas` limita transaccionalmente a diez peticiones por usuario/día UTC. `assistantRequests` registra propietario, oferta, conteos, estado y fechas, sin prompts o textos profesionales. Los campos `expiresAt` preparan retención; no se afirma borrado automático mientras no se configure y compruebe una política TTL. Antes de responder se vuelve a verificar propiedad y versiones/estado de candidaturas. Cambios concurrentes obligan a recargar.

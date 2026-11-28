# Identidad y reglas de datos

Esta carpeta contiene la configuración de Firebase Authentication y Firestore para TuEmpuje, sus reglas, una función protegida y las pruebas locales

La aplicación puede usar el proyecto ficticio `demo-tuempuje` mediante emuladores o el proyecto de desarrollo `tuempuje-dev-e1835b` en la nube, ambos entornos son para datos ficticios

## Requisitos

- Node.js 24.12 o superior y npm
- Java 21 o superior para los emuladores actuales de Firebase
- Los puertos locales 9099, 8080 y 5001 disponibles

Instalar dependencias desde esta carpeta:

```powershell
npm ci
npm ci --prefix functions
```

Iniciar los emuladores de Authentication, Firestore y Functions:

```powershell
npm run emulators
```

El emulador Android puede acceder al equipo anfitrión mediante `10.0.2.2`, con Authentication en el puerto `9099`, Firestore en el `8080` y Functions en el `5001`

Ejecutar las pruebas de reglas, con el puerto 8080 libre:

```powershell
npm run test:rules
```

El comando inicia Firestore, ejecuta los casos y detiene el emulador al finalizar, las cuentas y los documentos son ficticios y se pierden al detener el emulador si no se configura una exportación

En Windows, si el Java predeterminado es anterior a la versión requerida y Android Studio incluye uno compatible, se puede establecer `JAVA_HOME` en la terminal antes de iniciar los emuladores

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

No es necesario iniciar sesión en Firebase para estas pruebas con el proyecto `demo-tuempuje`, no se ejecuta ningún despliegue a la nube

## Proyecto de desarrollo en la nube

El proyecto [TuEmpuje Desarrollo](https://console.firebase.google.com/project/tuempuje-dev-e1835b/overview) tiene habilitados Authentication con correo y contraseña y Google, además de una base Firestore con las reglas de este repositorio

La base de desarrollo se creó automáticamente en `nam5`, una región multirregional de Estados Unidos, la ubicación de producción se decidirá por separado y no se ha habilitado la facturación durante esta configuración

Para compilar Android con este entorno, una persona con acceso al proyecto debe descargar la configuración de la aplicación `pe.tuempuje.app` desde Firebase Console y guardarla en `android/app/google-services.json`

Después, desde `infra/` ejecutar `npm ci` y `npm run android:config`, el segundo comando genera `android/firebase.local.properties` y no reemplaza un archivo existente

Desde `android/`, `./gradlew.bat assembleDebug` genera la APK conectada al entorno cloud y puede probarse en un emulador o teléfono físico. Para trabajar exclusivamente con emuladores se debe indicar `./gradlew.bat assembleDebug '-PtuempujeBackend=local'`.

Los dos archivos locales de configuración están excluidos de Git, la configuración de Firebase contiene identificadores de aplicación y no debe confundirse con una clave privada o una contraseña, las cuentas del equipo deben recibir sus propios permisos en el proyecto

El acceso con Google necesita que la huella SHA-1 de la clave que firma el APK esté registrada en Firebase y que `google-services.json` incluya el cliente web OAuth generado por el proveedor, las claves de firma de otras máquinas o de una versión de lanzamiento deben registrarse por separado

Los cambios posteriores a las reglas deben comprobarse en el emulador y desplegarse de forma explícita al proyecto correspondiente, la configuración actual no habilita una versión de producción

Para preparar oportunidades y una postulación de ejemplo en el proyecto de desarrollo, ejecutar `node seed-demo.mjs` desde `infra/`, el comando identifica los avisos como ejemplos y guarda las cuentas locales en `.env.demo.local`, un archivo excluido de Git

Las categorías de almacén, ventas y apoyo administrativo se inspiraron en la [demanda ocupacional de Arequipa publicada por el MTPE](https://cdn.www.gob.pe/uploads/document/file/7695295/6357236-informe-edo-al-2025-arequipa.pdf), los negocios, condiciones y montos de los ejemplos son ficticios y no corresponden a ofertas verificadas

## Dependencias de desarrollo

Las herramientas de esta carpeta se utilizan para ejecutar emuladores y pruebas, no se incluyen en la aplicación Android

La auditoría de npm del 11 de noviembre de 2026 registró 14 avisos moderados en dependencias transitivas de estas herramientas, sin avisos altos ni críticos

El ajuste de `@grpc/grpc-js` en `overrides` corrige avisos altos de una dependencia de pruebas, las reglas se volvieron a comprobar después del cambio y debe revisarse el ajuste cuando Firebase actualice su dependencia

Los avisos restantes no tienen una corrección automática compatible en el árbol actual, por lo que no se aplica `npm audit fix --force` sin revisar sus cambios

## Datos y autorizaciones

| Ruta | Datos previstos | Acceso inicial |
|---|---|---|
| `users/{uid}` | Nombre, correo, DNI, celular y datos privados de habilidades, experiencia y disponibilidad | Solo el titular puede leer y actualizar su perfil, el correo y el identificador son inmutables |
| `opportunities/{id}` | Responsable, nombre, categoría, tareas, requisitos, condiciones, vacantes y estado | Una cuenta con perfil crea su propia oportunidad publicada, las cuentas autenticadas consultan publicaciones |
| `opportunities/{id}/applications/{uid}` | Identificador, nombre, habilidades, experiencia, disponibilidad, distrito, estudios, portafolio, estado y fecha | El postulante crea una solicitud propia y puede leerla, el dueño de la oportunidad puede revisar y seleccionar sus postulaciones |
| `opportunities/{id}/applications/{uid}/privateFiles/cv` | PDF opcional de hasta 700 kB | El postulante y el dueño de la oportunidad pueden consultarlo, al retirar la postulación se elimina el archivo |

Cada perfil declara una cuenta personal o de empresa. La cuenta personal puede publicar y postular, la cuenta de empresa puede publicar y consultar avisos. El titular puede corregir su elección conservando su historial, los perfiles anteriores deben seleccionar el tipo antes de crear nuevas publicaciones o postulaciones.

Los PDF adjuntos utilizan Firestore dentro de las cuotas del proyecto Spark. Es una solución para pruebas y volúmenes pequeños, no sustituye a un almacenamiento de archivos preparado para escalar. El documento puede contener datos personales que su titular decida compartir.
| `opportunities/{id}/applications/{uid}/messages/{messageId}` | Mensajes asociados a una postulación | Solo quien postula y quien publicó pueden leer, el envío se bloquea si la postulación o la oferta se retiran |

La consulta de oportunidades compartidas debe incluir `where('status', '==', 'published')`, porque las reglas de Firestore no filtran resultados por cuenta propia

Las postulaciones usan el identificador del candidato como identificador del documento para impedir duplicados, no se permite postular a una oportunidad propia, la consulta de postulaciones personales utiliza un índice de grupo sobre `applicantId`

Las oportunidades y postulaciones están conectadas a Firestore en Android, los cambios de reglas deben desplegarse antes de probar funciones nuevas en la nube

Una convocatoria puede cerrarse para impedir nuevas postulaciones y reabrirse si aún tiene vacantes, el empleador puede revisar, rechazar, seleccionar o cancelar una selección, la cancelación y la devolución de la vacante se aplican en una sola transacción

Los avisos opcionales permiten elegir mensajes y postulaciones por separado, con revisiones aproximadas cada 30 minutos o cada hora. Se consultan postulaciones y publicaciones propias mediante la sesión y las reglas de Firestore, la consulta del último mensaje se omite si esa categoría está desactivada. Android puede retrasar la ejecución

Los reportes de conversaciones están habilitados en los entornos local y de desarrollo. Para habilitarlos en producción con `-PtuempujeConversationReports=true` primero deben instalarse y verificarse las reglas correspondientes y prepararse la revisión humana. El panel local muestra la descripción del reporte, no incorpora automáticamente el historial de mensajes.

El bloqueo se aplica a una conversación de una postulación. Cada participante controla su propio bloqueo y las reglas impiden enviar mensajes mientras exista alguno de los dos. El historial permanece disponible y el bloqueo no se extiende automáticamente a otras conversaciones con la misma persona. La limpieza de cuenta contempla los documentos de bloqueo.

La primera consulta guarda una referencia local por cuenta sin generar avisos, las notificaciones no incluyen mensajes ni datos personales, el sistema no utiliza FCM y su volumen de lecturas crece con las postulaciones, por lo que requiere una estrategia distinta antes de escalar

Los perfiles son privados y no exponen el documento, el celular, la nacionalidad ni el correo a otras cuentas, la postulación comparte el nombre, habilidades, experiencia, disponibilidad, distrito, estudios y portafolio confirmados contra su perfil

Los datos de quien publica incluyen una categoría de persona, profesional o negocio, junto con nombre, distrito, rubro y descripción cuando corresponda, permanecen privados hasta que la persona decida compartir el nombre, el rubro y la descripción en una oportunidad

Cada oportunidad conserva una copia de los datos compartidos al momento de publicar o editar, las reglas comprueban que coincidan con el perfil del autor, estos datos pueden retirarse por separado incluso cuando existan personas seleccionadas

La modalidad declarada puede ser presencial, híbrida o remota, las oportunidades anteriores sin ese campo conservan su estado original y el filtro remoto también considera el texto de ubicación de los avisos anteriores

## Revisión de reportes

La herramienta `functions/moderation.cjs` está destinada al equipo administrador, usa Firebase Admin y no forma parte de la aplicación Android, requiere permisos de Firestore para el proyecto indicado y credenciales locales de aplicación predeterminadas, nunca se deben guardar claves de servicio en el repositorio

Desde `infra/`, después de instalar las dependencias de `functions/`, se pueden listar hasta 50 reportes abiertos:

```powershell
node functions/moderation.cjs list --project ID_DEL_PROYECTO
```

Para cerrar un reporte conservando la oportunidad se usa `keep`, para retirarla se usa `remove`, la segunda acción también impide nuevos mensajes en esa oportunidad, ambas requieren identificar a quien revisa y confirmar expresamente:

```powershell
node functions/moderation.cjs resolve ID_DEL_REPORTE keep --project ID_DEL_PROYECTO --operator "Nombre del responsable" --confirm
```

La resolución y el registro en `moderationActions` se guardan en una transacción, el nombre del responsable es una etiqueta ingresada por quien ejecuta la herramienta y no una verificación independiente de identidad, el acceso se controla mediante las credenciales administrativas y sus permisos

Para revisar reportes desde una interfaz local, ejecutar desde `infra/`:

```powershell
node moderation-server.cjs --project ID_DEL_PROYECTO
```

El programa muestra un enlace de sesión válido solo mientras el proceso esté activo, el panel escucha exclusivamente en `127.0.0.1` y utiliza las credenciales administrativas locales en el servidor, no en el navegador. El enlace concede acceso a esa sesión y no debe compartirse. El nombre del operador continúa siendo una etiqueta manual, no una identidad auditada

La persona que envió un reporte puede consultar sus propios reportes desde Perfil, sin acceso a los de otros usuarios. La revisión solo modifica los casos mediante el panel administrativo o la herramienta de consola, el panel local no es un servicio público ni sustituye el control de acceso de un equipo de moderación en producción

Para una revisión de desarrollo, una persona autorizada abre el panel local, consulta los casos pendientes y lee la descripción antes de tomar una decisión. En una oportunidad puede mantenerla o retirarla; en una conversación el panel permite registrar que fue revisada, pero no suspende cuentas ni incluye el historial de mensajes. Si la información es insuficiente, el caso debe permanecer pendiente hasta contar con un canal de soporte y una persona responsable. No se deben solicitar contraseñas ni códigos de acceso para atender un reporte

Los reportes de referencias se consultan con `node functions/moderation.cjs list-disputes --project ID_DEL_PROYECTO` y se resuelven con `resolve-dispute ID_DE_REFERENCIA keep|hide --project ID_DEL_PROYECTO --operator "Nombre" --confirm`, la acción `hide` impide volver a compartir la referencia mientras se mantenga esa resolución

La referencia solo puede crearla quien publicó la oportunidad después de que el trabajo figure como finalizado y el postulante lo confirme, inicialmente es privada entre las partes y el postulante puede compartirla, ocultarla o solicitar revisión, los perfiles autenticados pueden consultar únicamente las referencias compartidas

Las reglas incluyen un índice para consultar referencias compartidas por postulante, las publicaciones antiguas sin indicador de experiencia no se clasifican automáticamente. El proceso administrativo de eliminación también retira referencias y reportes asociados a la cuenta

Las pruebas locales se ejecutan con `npm run test:moderation` y el emulador de Firestore, esta herramienta no reemplaza una interfaz ni un sistema completo de auditoría para producción

Una cuenta personal puede publicar solicitudes de apoyo y postular, una cuenta de empresa puede publicar y consultar oportunidades, las reglas comprueban el tipo de cuenta y la identidad de quien publica o postula

El documento y el celular se guardan en el perfil privado, se admiten DNI, carné de extranjería y pasaporte, el formato se valida sin comprobar identidad ni situación migratoria

La selección y el retiro de una candidatura seleccionada actualizan la postulación y las vacantes de forma conjunta, una publicación sin personas seleccionadas puede editarse o retirarse y el historial sigue visible para sus participantes

El contenido de pago de una oportunidad es informativo, no existe una integración de cobro ni se procesan datos bancarios

## Recuperación de contraseña

El enlace de Firebase se valida con `verifyPasswordResetCode` antes de permitir el cambio, Android reconoce únicamente el dominio y la ruta de acciones configurados

La asociación de Android App Links publicada en Hosting corresponde al certificado de depuración local, para preparar otra firma generar el archivo con `node hosting/assetlinks.mjs HUELLA_SHA256` y registrar la huella en Firebase

Hosting reemplaza el contenido del sitio en cada despliegue, por eso hay que conservar cualquier contenido existente antes de publicar la asociación, el archivo generado no se incluye en Git y una versión de lanzamiento necesitará su propia firma y verificación

## Gemini en desarrollo

Firebase AI Logic utiliza Gemini Developer API en el plan Spark, el nivel gratuito tiene límites y Google puede utilizar el contenido enviado para mejorar sus productos

La app ofrece asistencia para redactar oportunidades y CV, muestra qué información se enviará, solicita confirmación y exige revisar los resultados, el flujo manual permanece disponible si el servicio falla

TuEmpuje se dirige a personas de 18 años o más, antes de un despliegue público debe implementarse y verificarse una política de acceso coherente con las restricciones de edad y uso de Gemini para toda la aplicación, la declaración en el asistente por sí sola no verifica la edad

App Check está activado para Firebase AI Logic, cada instalación de depuración necesita registrar su propio token en Firebase, el token es secreto y no debe añadirse al repositorio ni distribuirse con el APK, las compilaciones de lanzamiento usan el proveedor de Play Integrity y necesitan su configuración correspondiente

El PDF que se adjunta a una postulación se guarda como un archivo limitado a 700 kB en un documento privado de Firestore, accesible para el postulante y el dueño de la oportunidad según el estado de la postulación. La solución es para pruebas y volúmenes pequeños, no reemplaza un almacenamiento diseñado para escalar

El creador también permite elegir un PDF de hasta 4 MB para analizarlo con Empu. El documento completo se envía al proveedor únicamente después de una confirmación explícita y la persona revisa la propuesta antes de usarla. Este análisis no adjunta el PDF a una postulación ni aumenta el límite del archivo que se puede enviar al empleador
## Eliminación de cuentas

La persona puede solicitar la eliminación desde su cuenta en Android o desde la página web de eliminación. Ambas opciones exigen confirmar su identidad y guardan una solicitud privada; la cuenta no se elimina hasta que un miembro autorizado del equipo la procese

Durante el proceso se crea un bloqueo privado para impedir nuevas escrituras y permitir reintentos, una vez eliminada la cuenta queda un identificador temporal con `expireAt` para bloquear credenciales ya emitidas

El operador utiliza credenciales administrativas de Google Application Default Credentials. La herramienta consulta solicitudes pendientes, procesa una cuenta a la vez y rechaza identificadores sin una solicitud pendiente. Antes de procesar debe comprobar el proyecto y el identificador, la operación es irreversible

```powershell
gcloud auth application-default login
node functions/deletion-requests.cjs list --project tuempuje-dev-e1835b
node functions/deletion-requests.cjs process UID --confirm --project tuempuje-dev-e1835b
```

El proceso elimina el perfil y sus subcolecciones, las oportunidades propias, postulaciones, conversaciones, archivos adjuntos, referencias y reportes relacionados, y ajusta las vacantes cuando corresponde. Si una operación falla, se conserva la solicitud y el bloqueo para poder reintentarla. El equipo debe revisar las solicitudes de forma periódica y registrar internamente su seguimiento; no existe un plazo automático ni una notificación de finalización

Al finalizar queda un bloqueo temporal para impedir que credenciales emitidas antes de eliminar la cuenta puedan escribir. En Spark, el equipo debe limpiar manualmente los bloqueos vencidos de cuentas ya eliminadas mediante `node functions/deletion-requests.cjs cleanup --confirm --project tuempuje-dev-e1835b`; no se retiran bloqueos de operaciones incompletas ni de cuentas existentes. Al solicitar desde Android se limpian borradores y guardados de esa cuenta en ese dispositivo. Las copias descargadas y los datos de otros dispositivos no se eliminan remotamente

La función automática `functions/deleteAccount` conserva el mismo servicio de limpieza para una posible migración posterior. Su despliegue requiere Blaze y no está activo en el proyecto de desarrollo

```powershell
npm ci --prefix functions
npm run test:deletion
```

## Referencias

- [Pruebas de reglas con el emulador de Firestore](https://firebase.google.com/docs/firestore/security/test-rules-emulator)
- [Consultas y reglas de seguridad](https://firebase.google.com/docs/firestore/security/rules-query)
- [Configuración de Firebase Local Emulator Suite](https://firebase.google.com/docs/emulator-suite/install_and_configure)
# Servicios de desarrollo

## API REST de oportunidades

`functions/opportunities-api.cjs` contiene la API REST que Android consume mediante Retrofit. Firebase Authentication mantiene la identidad del usuario y el servidor verifica el token antes de consultar o modificar Firestore. Las rutas previstas son:

- `GET /opportunities`
- `POST /opportunities`
- `PATCH /opportunities/{id}`
- `DELETE /opportunities/{id}`
- `POST /opportunities/{id}/applications`

Antes de activar la ruta en Android se debe desplegar `opportunitiesRest` en un entorno de pruebas y agregar su URL, terminada en `/`, a `android/firebase.local.properties` como `opportunitiesApiBaseUrl`. Mientras ese valor esté vacío, la aplicación conserva el acceso actual a Firebase durante la migración.

## Ubicación sin facturación

El detalle de una oportunidad presencial contiene una tarjeta local con distrito, pin y referencia aproximada de Arequipa. No solicita GPS, no revela una dirección exacta ni incorpora Google Maps SDK. El botón `Buscar ubicación en el mapa` abre la aplicación de mapas instalada con una intención `geo:` y explica si el dispositivo no dispone de una aplicación compatible.

## CV privado del piloto

La ruta general de adjuntos sigue en Firestore y conserva el límite de 700 kB. Para el piloto, `supabase/` contiene el bucket privado, políticas RLS y el script de claims Firebase que habilita PDF de hasta 5 MB solo para cuentas demo. La aplicación no contiene `service_role`, URL pública ni credenciales administrativas. Consulte [`supabase/README.md`](supabase/README.md) antes de habilitarlo.

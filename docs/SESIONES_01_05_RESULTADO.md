# Resultado de las sesiones 1 a 5

## Sesión 1 — Base confiable y repositorio

- El repositorio ignora APK, entregables, salidas temporales y experimentos locales.
- La compilación, pruebas unitarias, lint y reglas de Firestore forman la línea base.
- Los nuevos commits usan mensajes en inglés. No se reescribió el historial remoto para no romper referencias existentes.
- Se verificó que el código versionado no contiene claves de servicio ni secretos de Supabase.

## Sesión 2 — Interfaces y combinaciones visuales

- Editorial, Impulso y Pasaporte conservan estructura, marcos y jerarquías propias.
- Impulso usa material translúcido sobre el fondo animado, con borde especular y profundidad en hero, tarjetas y navegación.
- Prisma, Flujo y Horizonte continúan siendo paletas dentro de cada interfaz.
- Los objetivos táctiles, contraste y jerarquía permanecen sujetos a Material 3 y a las preferencias de accesibilidad.

## Sesión 3 — Empu, movimiento y rendimiento

- La transición compartida de Empu dura 270 ms y usa una trayectoria de tres puntos, en lugar de calcular veinte rectángulos por transición.
- Empu incorpora reflejos, sombreado lateral, volumen en torso y cabeza, balanceo alternado de brazos y rotación de pies al caminar.
- Se eliminó Rive y su recurso binario porque la aplicación ya dibuja y anima a Empu con Compose. Esto reduce dependencias y tamaño sin perder estados.
- Reducir movimiento y desactivar animaciones del sistema siguen anulando los movimientos no esenciales.

## Sesión 4 — Recorrido del CV

- Un PDF importado conserva su permiso de lectura cuando el proveedor lo permite.
- Antes de postular se muestra una vista previa dentro de TuEmpuje, con navegación entre páginas.
- El flujo distingue selección, revisión, confirmación, envío y retiro del CV.
- Se mantienen los límites de 700 kB en Firestore y 5 MB para las cuentas habilitadas del piloto privado.

## Sesión 5 — Almacenamiento privado del piloto

- El cliente valida firma PDF, tamaño, UID y rutas aisladas; además codifica segmentos de URL y aplica tiempos de espera y reintentos.
- El bucket `application-cvs` permanece privado. Las políticas permiten acceso al dueño y al destinatario autorizado de la postulación.
- Firestore conserva solo metadatos para el archivo ampliado. Nunca se incluye `service_role` en Android.
- Las políticas incluyen índices por destinatario y oportunidad y cuentan con pruebas unitarias para tipo, tamaño y aislamiento de ruta.

### Activación externa pendiente

No hay un proyecto Supabase conectado a esta cuenta ni propiedades locales configuradas. El código cae de forma segura al límite Firestore de 700 kB. Para activar los 5 MB hay que crear o conectar un proyecto Free, registrar Firebase Third-Party Auth, ejecutar `infra/supabase/setup.sql`, copiar solo la URL y publishable key a `android/supabase.local.properties` y asignar claims a las cuentas demo mediante `grant-demo-cv-access.cjs`.

Esta activación no puede fingirse desde el código: requiere un proyecto externo y sus identificadores. Mientras no exista, la aplicación no expone una pantalla rota ni una URL pública.

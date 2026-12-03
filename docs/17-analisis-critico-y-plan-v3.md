# Análisis crítico y plan TuEmpuje v3

Fecha: 30 de noviembre de 2026 · Base analizada: `main` en `f0e33d1` (tag `v0.3.0-demo` + corrección de CI).

Este documento revisa la aplicación completa —producto, flujos, diseño, rendimiento, costo, arquitectura y preparación para publicar— y propone un plan para una versión 3 que funcione como servicio real. Cada hallazgo indica de dónde sale: **medido** (en el Redmi Note 14 5G o con pruebas), **código** (leído en el repositorio) o **verificado** (fuente externa citada al final).

---

## 1. Veredicto

TuEmpuje ya no es un prototipo. Tiene un dominio bien pensado (CV por oportunidad, bitácora, coincidencias explicables, consentimiento), reglas de seguridad probadas (47 pruebas), un CV privado verificado de extremo a extremo y una APK de 6.6 MB que arranca en 0.55 s. Lo que la separa de una aplicación establecida **no es la interfaz**:

1. **No avisa a tiempo.** Mensajes y cambios de postulación solo se revisan cada 30–60 min y **ese aviso viene desactivado por defecto**. Un servicio de coordinación sin avisos inmediatos no funciona.
2. **Hay que registrarse para ver algo.** Sin sesión, Explorar muestra «Inicia sesión para consultar publicaciones». Se pide compromiso antes de mostrar valor.
3. **No escala con el plan gratuito.** El feed y el servicio de avisos leen colecciones completas; con pocas decenas de personas activas se supera el límite diario de Firestore.
4. **La pantalla principal esconde lo principal.** En Explorar, la primera pantalla completa no muestra ninguna oportunidad.
5. **Se mantiene demasiada superficie para el tamaño del equipo.** 18 combinaciones visuales, cerca de 1.000 líneas de mascota, 4 estilos retirados todavía en el código y un archivo de 2.000 líneas con 7 pantallas.
6. **Sin oferta real no hay producto.** La Fase 8 quedó fuera, pero sin oportunidades auténticas ningún otro cambio importa.

La buena noticia es que casi todo lo que estaba «bloqueado por facturación» tiene un camino gratuito (ver §8).

---

## 2. Hallazgos críticos (corregir primero)

| # | Hallazgo | Evidencia | Impacto | Recomendación |
|---|---|---|---|---|
| C1 | Avisos de actividad desactivados por defecto y solo periódicos (30/60 min) | código: `AppPreferences.kt` `avisos_periodicos` = `false`; `ActivityNotifications.kt` usa `PeriodicWorkRequest` | Quien postula no se entera de que lo seleccionaron; los mensajes quedan sin respuesta | Notificaciones push reales (FCM) disparadas por servidor gratuito (§8.1); mientras tanto, activarlas por defecto con permiso explicado |
| C2 | Sin sesión no se ve ninguna oportunidad | código: `TuEmpujeApp.kt` estado vacío para `userId == null`; reglas exigen `signedIn()` para leer | La mayoría abandona antes de registrarse | Navegación como invitado con **Firebase Anonymous Auth**: las reglas siguen exigiendo sesión y no se expone nada nuevo; pedir cuenta recién al postular o publicar |
| C3 | El feed vuelve a descargar todas las oportunidades en cada arranque | código: `FirebaseEnvironment.kt` usa `MemoryCacheSettings`; listener sin `limit` sobre todo `status == published` | Lecturas = oportunidades × aperturas; con 300 ofertas y 50 personas × 3 aperturas/día ≈ 45.000 lecturas, cerca del límite gratuito de 50.000/día (verificado) | Caché persistente con limpieza al cerrar sesión, paginación (`limit` + `startAfter`) y consultas por categoría |
| C4 | El servicio de avisos hace N+1 consultas y relee todas las ofertas | código: `ActivityNotifications.kt`: 1 consulta por postulación + colección completa si hay búsquedas con alerta | 50 personas con alertas, cada hora y con 300 ofertas ≈ 360.000 lecturas/día: **7 veces el límite gratuito** | Reemplazarlo por avisos del servidor (C1); en el dispositivo, solo un documento resumen por persona |
| C5 | La primera pantalla de Explorar no muestra oportunidades | medido: captura; código: 8 bloques antes de la lista | La acción principal (ver y elegir trabajos) queda bajo el pliegue | Buscador fijo arriba, portada solo en la primera visita o plegable, «Tu próximo impulso» como tarjeta compacta dentro de la lista |
| C6 | La app se redibuja sin parar aunque esté quieta | medido: 1.222 frames en 10 s sin tocar nada (~122 fps) en Explorar | Gasto de batería y calor | Pausar fondo e idle de Empu cuando no hay interacción; animar solo mientras dura una actuación; desactivar el fondo animado por defecto |
| C7 | La bienvenida animada (~1.6 s) aparece en **cada** arranque en frío y no se puede saltar | código: `showIntro` con `rememberSaveable(true)`; `WelcomeIntro` bloquea toques | El tiempo hasta el contenido pasa de 0.55 s a más de 2 s en cada apertura | Mostrarla solo la primera vez y usar la SplashScreen del sistema |
| C8 | La eliminación de cuenta y la moderación dependen de procesos manuales | código: `infra/functions` no desplegadas; `docs/16` | Una solicitud ARCO sin respuesta es un incumplimiento | Ejecutar `account-deletion.cjs` y la cola de moderación en Supabase Edge Functions (§8.1) |

---

## 3. Qué quitar o simplificar

Cada elemento cuesta mantenimiento, pruebas y tamaño. Criterio: si no ayuda a encontrar, postular, coordinar o demostrar trabajo, se simplifica.

| Elemento | Situación | Propuesta | Ganancia |
|---|---|---|---|
| 3 interfaces × 3 paletas × 2 modos (18 combinaciones) | Cada pantalla mantiene 3 estructuras distintas | **Una sola interfaz** (Impulso) con 3 paletas en claro y oscuro: 6 combinaciones | Un tercio del trabajo de diseño y QA; coherencia de marca |
| Estilos retirados `ORIGINAL`, `PULSO`, `PETROLEO`, `TINTA` | Ya no se pueden elegir, pero siguen en `Theme.kt`, `BrandMark.kt`, `SettingsScreen.kt` y `StylePanel.kt` | Eliminar esquemas y ramas | Código muerto fuera |
| 6 ajustes de animación (fondo animado, mostrar a Empu, acciones ambientales, sugerencias, reducir movimiento, más el del sistema) | Demasiadas decisiones cosméticas | Un solo selector: **Animaciones: completas / sencillas / ninguna** | Ajustes más claros |
| Empu en el encabezado **y** en la ilustración de la misma pantalla | medido: captura de Mensajes muestra dos Empu | Ilustraciones sin Empu, o sin Empu en el encabezado cuando hay ilustración | Cumple «un solo Empu» |
| Encabezado grande con Empu en cada pestaña (~20 % de la pantalla) | medido: capturas de Actividad y Mensajes | Título compacto; Empu solo en momentos con propósito | Más contenido visible |
| Accesos duplicados: Guardados y Ajustes en el encabezado, `QuickActions` al final de Explorar, Publicar en la barra, Ajustes en Perfil | código | Un lugar para cada cosa: Guardados en Explorar, Ajustes en Perfil, Publicar en la barra solo para quien publica | Menos ruido |
| Ruta REST con Retrofit + Gson | código: solo se activa si hay `OPPORTUNITIES_API_BASE_URL`; la función no está desplegada | Quitarla o desplegarla en Supabase; no mantener dos caminos | −2 dependencias, un solo origen de datos |
| `EmpuRive.kt` y `EmpuMood.riveValue` | Rive ya no existe | Renombrar a `EmpuCharacter.kt` y quitar `riveValue` | Claridad |
| Mapa dibujado con calles decorativas | código: `OpportunityMap.kt` dibuja líneas que parecen calles | Tarjeta de zona con botón «Abrir en Mapas»; sin cartografía falsa | Honestidad |
| Widget «N oportunidades guardadas» | Muestra un número y abre la app | Mostrar las 2–3 guardadas con su fecha límite, o quitarlo con Glance | Utilidad real, o −1 dependencia |

---

## 4. Flujos que se rompen o frenan

1. **Entrada:** bienvenida (cada vez) → elegir propósito → crear cuenta → aceptar términos → completar perfil antes de postular. Son 5 pasos antes del primer valor. **Propuesta:** invitado → ver ofertas → al postular: cuenta + consentimiento + perfil mínimo en un solo recorrido guiado.
2. **Barra inferior igual para todos:** quien busca trabajo ve «Publicar» y en Actividad la pestaña «Publicaciones (0)». **Propuesta:** barra según el rol; las cuentas personas pueden publicar desde un botón secundario.
3. **Pestañas de Actividad cortadas:** «Experi…» queda partida en la captura. **Propuesta:** segmentado de 2 opciones o etiquetas más cortas.
4. **Etiqueta «EXPLORAR» pisada por la franja decorativa** de la barra inferior (medido en captura, interfaz Editorial). Se resuelve con C5 y §3.
5. **Buscador con decoración de panel** (franjas y bloque oscuro dentro del campo): parece deshabilitado. El campo debe ser liso.
6. **Mensajes sin aviso:** se escribe, la otra persona no se entera (C1) y la conversación muere.
7. **Postular sin ver la oferta completa en una pantalla:** sueldo, zona, plazo y confianza están repartidos en el detalle. **Propuesta:** bloque «Lo esencial» arriba con pago, modalidad, zona, plazo y quién publica.
8. **No se puede compartir una oportunidad** (no hay `ACTION_SEND` ni enlaces). En Perú las ofertas circulan por WhatsApp. **Propuesta:** «Compartir» con un enlace `https://<hosting>/o/{id}` que abre la app (App Links) o una vista web pública mínima.

---

## 5. Diseño

**Lo que funciona:** paleta con contraste verificado en las 18 combinaciones, ilustraciones propias, estados vacíos con acción, tipografía legible en Impulso.

**Lo que hay que cambiar:**

- **Jerarquía de Explorar:** buscador fijo + chips → lista. La portada vale para la primera visita, no para cada día.
- **Tarjeta de oportunidad:** ordenar por lo que decide una postulación: pago y unidad, zona, modalidad, plazo («cierra en 2 días»), quién publica con su nivel de confianza, y coincidencia con el perfil. Hoy el pago y el plazo compiten con texto descriptivo.
- **Encabezados compactos** en Actividad, Mensajes y Perfil (§3).
- **Decoración solo donde no interfiere:** nada de franjas en campos de texto ni en la barra de navegación.
- **Un solo estilo estructural** (§3). Editorial usa titulares en mayúsculas cursivas negras que se leen peor; Pasaporte simula documentos. Impulso es la base más legible.
- **Textos centralizados:** 638 textos están escritos directamente en el código y no hay `strings.xml`. Moverlos permite revisar redacción, plurales y una futura traducción (quechua o inglés).
- **Pendiente de medir:** TalkBack en los 5 recorridos y texto al 200 %. Las pruebas automáticas no lo cubren.

---

## 6. Rendimiento, batería y costo

| Métrica | Valor | Fuente | Objetivo v3 |
|---|---|---|---|
| Arranque en frío | 547 ms (mediana) | medido | < 600 ms (mantener) |
| Tiempo hasta contenido | ~2.1 s (arranque + bienvenida) | medido + código | < 1 s |
| Frames con la app quieta | ~122 fps | medido | ~0 cuando no hay cambios |
| Frames lentos (métrica nueva de Android) | 0.10 % | medido | < 1 % (mantener) |
| Memoria | 116 MB PSS | medido | < 120 MB |
| APK | 6.66 MB | medido | < 8 MB |
| Lecturas Firestore por apertura | todas las ofertas publicadas | código | ≤ 50 + cambios |
| Lecturas por ejecución del servicio de avisos | 1 + postulaciones + todas las ofertas | código | 1 documento resumen |

Acciones:

1. Caché persistente de Firestore + `clearPersistence()` al cerrar sesión (atiende la razón de privacidad por la que se usaba memoria).
2. Paginación del feed y consultas indexadas por categoría y estado.
3. Animaciones que se detienen sin interacción (C6) y fondo animado desactivado por defecto.
4. Bienvenida solo la primera vez (C7).
5. Baseline Profile propio: habilitar la variante `benchmarkDemo` en el plugin para no depender de producción.
6. Monitor de jank en uso real (`JankStats`) enviado con el reporte de errores (§8.3).

---

## 7. Arquitectura y calidad de código

| Problema | Evidencia | Propuesta |
|---|---|---|
| Archivo de 2.038 líneas con 7 pantallas | `TuEmpujeApp.kt` | Un archivo y un ViewModel por pantalla: `explore/`, `detail/`, `publish/`, `activity/`, `candidates/` |
| ViewModels grandes | `OpportunityViewModel.kt` 580 líneas, `AccountViewModel.kt` 521 | Dividir por caso de uso; estado inmutable por pantalla |
| `AppPreferences` mezcla preferencias visuales con datos (guardados, búsquedas, notas) | `AppPreferences.kt` | `SettingsRepository` (DataStore) y `SavedRepository` (Room) separados |
| Persistencia repartida en SharedPreferences, Room y JSON manual | código | Room para datos, DataStore para preferencias |
| Sin pruebas de interfaz ni de navegación | no existe `src/androidTest` | Pruebas Compose de los 5 recorridos críticos y capturas de referencia (Roborazzi o Paparazzi) en CI |
| Finales de línea mixtos (CRLF/LF) | avisos de git en cada commit | Normalizar con `.gitattributes` (`* text=auto eol=lf`) |
| Escrituras sensibles desde el cliente | estados de postulación y cierres validados solo por reglas | Mantener reglas; mover transiciones críticas al servidor cuando exista (§8.1) |

---

## 8. Opciones verificadas por necesidad

### 8.1 Backend sin facturación de Google Cloud

| Opción | Costo | A favor | En contra |
|---|---|---|---|
| **Supabase Edge Functions** (ya tienes el proyecto) | Plan gratuito: 500.000 invocaciones/mes (verificado) | Mismo proyecto que el CV; Deno; secretos gestionados; puede enviar FCM HTTP v1, procesar eliminaciones y llamar a Gemini | El proyecto gratuito **se pausa tras una semana sin actividad** (verificado); necesita una cuenta de servicio de Firebase guardada como secreto |
| Cloud Functions de Firebase | Requiere plan Blaze | Integración nativa con Firestore (disparadores) | Necesita tarjeta y facturación |
| Servidor propio (Render, Fly, etc.) | Variable | Control total | Más operación |

**Recomendación:** Supabase Edge Functions para avisos push, eliminación de cuentas, cola de moderación y el orquestador de IA. Mitigar la pausa con actividad programada o pasar a Pro al abrir el piloto. Guardar la cuenta de servicio con permisos mínimos (Firebase Messaging y Auth admin) y nunca en la app.

### 8.2 Avisos inmediatos

- **FCM HTTP v1** desde la Edge Function: la app guarda su token FCM; al enviar un mensaje o cambiar una postulación, la app llama a la función, que verifica el token de Firebase, confirma el cambio en Firestore y envía el aviso. Es el método documentado por Firebase (verificado).
- Mientras no exista: activar los avisos periódicos por defecto con explicación.

### 8.3 Reporte de errores y rendimiento real

| Opción | Costo | Nota |
|---|---|---|
| Firebase Crashlytics | Sin costo | Su guía asume el plugin de Google Services (verificado). La app inicializa una `FirebaseApp` con nombre propio, así que habría que inicializar también la app por defecto y probarlo |
| **Sentry** | Plan Developer gratuito: ~5.000 errores/mes, 1 usuario (verificado) | Independiente de cómo se inicialice Firebase; sirve también para JankStats |

**Recomendación:** Sentry para el piloto (no toca la configuración de Firebase); evaluar Crashlytics si se crea el proyecto de producción con Google Services.

### 8.4 IA

- La app usa Firebase AI Logic con App Check y el contrato de salida ya implementado. Para un backend propio, la **API de Gemini tiene plan gratuito con límites por proyecto** que cambian según el modelo; Google remite a la vista de AI Studio para las cifras exactas (verificado). Hay que leerlas allí antes de diseñar cuotas.
- **Recomendación:** mantener Firebase AI Logic; mover a una Edge Function solo cuando haga falta auditar o compartir cuotas.

### 8.5 Búsqueda

- Hasta ~1.000 ofertas: búsqueda en el dispositivo sobre la página cargada + filtros indexados en Firestore.
- Más allá: índice dedicado (Postgres con búsqueda de texto en Supabase, alimentado desde la Edge Function). No adoptarlo antes de medir.

### 8.6 Publicar en Google Play

- Las cuentas personales creadas después del 13 de noviembre de 2023 deben tener **una prueba cerrada con al menos 12 personas durante 14 días seguidos** antes de pedir acceso a producción (verificado). Hay que planificar esas dos semanas.
- Hace falta: proyecto Firebase de producción, clave de firma, política de privacidad pública (`infra/hosting`), formulario Data Safety y un camino web para pedir la eliminación de la cuenta. Confirmar este último requisito en Play Console antes de enviar.

### 8.7 Cumplimiento en Perú

- El reglamento DS 016-2024-JUS rige desde el 31 de marzo de 2025 (verificado).
- La inscripción del banco de datos personales ante la ANPD es **gratuita y en línea** y hay que mantenerla actualizada (verificado). Debe hacerse antes de abrir cuentas reales.
- Falta una revisión legal del texto de términos y de la política (§9, Etapa D).

### 8.8 Oferta real (Fase 8, fuera de alcance pero imprescindible)

Opciones sin raspado de webs: alta asistida de negocios locales (formulario y verificación por WhatsApp), convenio con bolsas de trabajo de institutos y universidades de Arequipa y un formulario web público para publicar que pase por moderación. Criterio mínimo para abrir el piloto: 3 aliados y 20 oportunidades vigentes revisadas.

---

## 9. Plan v3 por etapas

Cada etapa se cierra solo cuando cumple su criterio. El tamaño es relativo (S < 1 día, M 1–3 días, L > 3 días de una persona).

### Etapa A — Limpiar y enfocar (sin servicios nuevos)

| Tarea | Tamaño | Criterio de cierre |
|---|---|---|
| Bienvenida solo la primera vez + SplashScreen del sistema (C7) | S | Tiempo hasta contenido < 1 s en el Redmi |
| Animaciones que se detienen en reposo; fondo animado desactivado por defecto (C6) | M | < 5 fps con la app quieta |
| Rediseño de Explorar: buscador fijo, portada plegable, lista en la primera pantalla (C5) | M | La primera oportunidad visible sin desplazar en 360×800 dp |
| Una sola interfaz con 3 paletas; quitar estilos retirados (§3) | M | `ThemeContrastTest` pasa con 6 combinaciones; sin ramas muertas |
| Selector único de animaciones; sin duplicados de Empu ni de accesos (§3) | S | Ajustes con 1 control de movimiento |
| Barra inferior según el rol; pestañas de Actividad sin cortes (§4) | S | Capturas por rol sin elementos cortados |
| Tarjeta de oportunidad con «lo esencial» (§5) | M | Pago, zona, modalidad y plazo visibles sin abrir el detalle |
| Quitar la ruta REST o decidir desplegarla; renombrar `EmpuRive.kt` | S | Un solo origen de datos |

### Etapa B — Conversión y confianza

| Tarea | Tamaño | Criterio |
|---|---|---|
| Invitado con Anonymous Auth; cuenta al postular o publicar (C2) | M | Ver ofertas sin registrarse; vincular la sesión anónima a la cuenta nueva |
| Recorrido único de registro + consentimiento + perfil mínimo (§4.1) | M | De «Postular» a postulación enviada en < 3 min en la primera vez |
| Compartir oportunidad + App Links + vista web mínima (§4.8) | M | Un enlace enviado por WhatsApp abre el detalle |
| Bloque «Lo esencial» en el detalle (§4.7) | S | Decisión sin desplazarse |

### Etapa C — Backend gratuito y comunicación real

| Tarea | Tamaño | Criterio |
|---|---|---|
| Edge Functions en Supabase con cuenta de servicio mínima (§8.1) | M | Verifica tokens de Firebase y rechaza llamadas sin sesión |
| Avisos push FCM de mensajes y estados de postulación (C1) | L | Aviso en < 10 s en el teléfono; preferencias por tipo respetadas |
| Retirar el servicio periódico N+1 (C4) | S | Sin lecturas de colecciones completas en segundo plano |
| Eliminación de cuenta automática, incluidos CV en Supabase (C8) | M | Prueba con cuenta completa sin datos huérfanos |
| Cola de moderación con responsable y tiempos (C8) | M | Reporte → decisión registrada |

### Etapa D — Escala, calidad y publicación

| Tarea | Tamaño | Criterio |
|---|---|---|
| Caché persistente + paginación + consultas indexadas (C3) | M | Lecturas por apertura ≤ 50 + cambios |
| Dividir `TuEmpujeApp.kt` y los ViewModels (§7) | L | Ningún archivo de UI > 500 líneas |
| Pruebas Compose de 5 recorridos y capturas de referencia en CI (§7) | L | CI falla si un recorrido se rompe |
| Textos en `strings.xml` (§5) | M | 0 textos visibles escritos directamente en el código |
| Sentry + JankStats (§8.3) | S | Errores y jank visibles en un tablero |
| Proyecto Firebase de producción, firma, Data Safety, política pública, inscripción ANPD (§8.6, §8.7) | L | Versión firmada lista para prueba cerrada |
| Prueba cerrada de 14 días con 12+ personas (§8.6) | L | Requisito de Play cumplido |

### Etapa E — Oferta real (requiere personas)

Aliados, formulario de publicación asistida, verificación de quien publica y moderación con responsables (§8.8). Sin esta etapa la app puede estar técnicamente lista pero vacía.

---

## 10. Decisiones que necesito de ti

1. **¿Una sola interfaz (Impulso) con 3 paletas?** Es el mayor ahorro de mantenimiento. Si las 3 interfaces son un requisito del curso, se mantienen pero congeladas.
2. **¿Supabase Edge Functions como backend gratuito?** Habilita avisos, eliminación y moderación sin tarjeta.
3. **¿Invitados sin cuenta?** Cambia la conversión más que cualquier ajuste visual.
4. **¿Objetivo: entrega académica o publicación en Play Store?** Si es Play Store, la Etapa D y las dos semanas de prueba cerrada definen el calendario.
5. **¿Quién atiende la moderación y las solicitudes ARCO durante el piloto?**

---

## 11. Cómo sabremos que v3 es mejor

| Métrica | Hoy | Meta v3 |
|---|---|---|
| Tiempo hasta ver la primera oportunidad (nuevo usuario) | Requiere registro | < 10 s, sin cuenta |
| Tiempo de «Postular» a postulación enviada (primera vez) | No medido | < 3 min |
| Aviso de mensaje nuevo | 30–60 min, desactivado por defecto | < 10 s |
| Lecturas Firestore por persona activa al día | Crece con el número de ofertas | Acotadas por paginación |
| Frames con la app quieta | ~122 fps | ~0 |
| Combinaciones visuales a mantener | 18 | 6 |
| Pruebas de recorrido en CI | 0 | 5 |

---

## Fuentes verificadas

- Firebase, planes de precios (cuotas de Firestore en Spark): https://firebase.google.com/docs/projects/billing/firebase-pricing-plans
- Supabase, facturación e invocaciones de Edge Functions: https://supabase.com/docs/guides/platform/billing-on-supabase · https://supabase.com/docs/guides/platform/manage-your-usage/edge-function-invocations
- Supabase, pausa de proyectos gratuitos: https://supabase.com/docs/guides/platform/project-pausing
- Gemini API, límites: https://ai.google.dev/gemini-api/docs/rate-limits
- Google Play, requisito de prueba cerrada: https://support.google.com/googleplay/android-developer/answer/14151465
- Firebase Cloud Messaging HTTP v1: https://firebase.google.com/docs/cloud-messaging/send/v1-api
- Crashlytics para Android: https://firebase.google.com/docs/crashlytics/android/get-started
- Sentry, precios: https://sentry.io/pricing/
- Perú, DS 016-2024-JUS: https://www.gob.pe/institucion/anpd/normas-legales/6554453-16-2024-jus
- Perú, inscripción de bancos de datos: https://www.gob.pe/8060-inscribir-banco-de-datos-en-el-registro-nacional-de-proteccion-de-datos-personales

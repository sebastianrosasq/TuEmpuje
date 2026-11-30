# Ejecución del plan TuEmpuje 2.1 (fases 0 a 10, sin la 8)

Registro de lo implementado el 29 y 30 de noviembre de 2026 sobre la rama `plan/fases-1-a-10`. La Fase 8 (datos reales) quedó fuera por decisión del equipo. Cada fase indica qué se hizo, cómo se comprobó y qué sigue dependiendo de una persona, un servidor o un presupuesto.

## Resumen

| Fase | Estado | Evidencia |
|---|---|---|
| 0. Línea base | Cerrada | [15-baseline-fase-0.md](15-baseline-fase-0.md): build reproducible byte a byte, secretos, métricas en dispositivo |
| 1. Diseño V2 | Cerrada en código | `ThemeContrastTest`: 18 combinaciones con WCAG AA |
| 2. Empu | Cerrada en código | `EmpuDirector` + `EmpuDirectorTest` |
| 3. CV extremo a extremo | Cerrada | Supabase activo; `npm run test:cv-e2e` 15/15 contra el proyecto real |
| 4. Empu IA | Cerrada sin backend | Contrato de salida + conjunto dorado de 18 casos |
| 5. Oportunidades | Cerrada en código | `OpportunityLifecycle` + pruebas |
| 6. Mensajes | Cerrada en código | Envío idempotente y bandeja de salida |
| 7. Mi impulso | Cerrada en código | Hitos de progreso + pruebas |
| 8. Datos reales | Fuera de alcance | — |
| 9. Privacidad | Cerrada en código | Documento opcional (reglas desplegadas) y consentimiento versionado |
| 10. Release | Parcial | CI, Baseline Profile y Macrobenchmark; release firmada pendiente de producción |

## Fase 1 — Diseño V2 y accesibilidad

- `appColorScheme(paleta, interfaz, modo)` expone el esquema final de cada combinación.
- `ThemeContrastTest` exige 4.5:1 en 14 pares de texto (incluidas las portadas de Impulso y Pasaporte) y 3:1 en acentos, bordes y errores, en las 18 combinaciones. También verifica que cambiar de interfaz no cambie el acento de la paleta.
- La prueba encontró que el verde de Flujo claro quedaba en 4.28:1 sobre el papel de Pasaporte y 4.42:1 en Editorial. El `primary` claro se oscureció un 8 % (`#14736B`).
- Revisión de código: objetivos táctiles con `IconButton` (48 dp efectivos), descripciones en Empu y acciones, y ocultamiento de Empu en la portada con texto ≥ 130 %.

Pendiente humano: capturas de las 18 combinaciones en el teléfono y una pasada con TalkBack.

## Fase 2 — Director único de Empu

`EmpuDirector` es la única fuente de verdad del movimiento:

- Prioridad: resultado > navegación > toque > sugerencia > reposo. Una actuación solo reemplaza a otra de prioridad igual o menor.
- Tocar, desplazarse o abrir el teclado cancela lo ambiental, sin consumir los gestos de la app.
- Una sola sugerencia por visita de pantalla.
- Con movimiento reducido solo se aceptan toques y resultados.
- La exploración en estados vacíos se desvanece en su sitio al interrumpirse, en lugar de saltar.

## Fase 3 — CV privado de extremo a extremo

- Proyecto Supabase conectado con Firebase Third-Party Auth; `setup.sql` aplicado; claims `cvStorageEnabled` asignados a las cuentas de prueba P1, E1 y a la cuenta del desarrollador.
- `infra/supabase/e2e-cv-access.mjs` comprueba 15 casos contra el proyecto real: subir, compartir, leer, retirar y borrar; rechazo de terceros, de archivos no PDF y de subidas en carpetas ajenas; sin archivos huérfanos.
- **Defecto encontrado y corregido:** tras retirar un permiso, la empresa seguía leyendo el CV porque la CDN de Supabase servía su copia en caché de la misma URL. La app ahora agrega un `nonce` único y `Cache-Control: no-store` a cada descarga. Se verificó que la caché no filtra entre personas distintas.

## Fase 4 — Empu como asistente confiable

- `AssistantContracts.kt`: cada respuesta del modelo se filtra antes de mostrarse. Se retiran oraciones con montos, horarios, fechas, porcentajes o años de experiencia que la persona no escribió, y siempre los datos de contacto. La persona ve qué se retiró.
- Conjunto dorado de 18 casos en `AssistantContractsTest` (redacción fiel, cada tipo de hecho inventado, hechos aportados que deben conservarse, inyección de instrucciones, acentos y mayúsculas).
- Sin facturación no se despliega el backend con Gemini; la app sigue usando Firebase AI Logic con App Check. El contrato es el mismo que usaría un backend futuro.

## Fase 5 — Ciclo de oportunidades

`OpportunityLifecycle` deriva el estado visible (publicada, pausada, cubierta, vencida, retirada) del estado guardado, las vacantes y la fecha límite, y las acciones válidas para cada persona. Tarjetas, avisos y botones lo usan, de modo que no aparece ningún botón para una transición que las reglas rechazarían. «Cerrar convocatoria» pasa a «Pausar convocatoria», porque puede reabrirse.

## Fase 6 — Mensajes

- Cada mensaje recibe un id una sola vez y lo reutiliza en los reintentos. Como las reglas prohíben modificar mensajes, un reintento de algo que ya llegó se confirma leyéndolo: no hay duplicados.
- Bandeja de salida visible: «Enviando…», «Enviado» o «No se envió» con Reintentar y Editar.
- FCM queda pendiente: requiere un servidor que dispare eventos (Cloud Functions con facturación). Los avisos siguen con WorkManager.

## Fase 7 — Mi impulso

Cinco hitos basados solo en hechos: primera experiencia, primera postulación, primera coordinación, experiencia confirmada por ambas partes y CV base guardado. Solo se sugiere el primer hito pendiente. Sin puntos, rachas ni comparaciones.

## Fase 9 — Privacidad y consentimiento

- El documento de identidad es opcional en la app y en las reglas de Firestore (47 pruebas de reglas; reglas desplegadas en `tuempuje-dev-e1835b`). Si se declara, debe ser válido y puede quitarse.
- Términos con versión (`TERMS_VERSION`) y una sección de datos: qué se guarda y con qué proveedor, cuánto tiempo, qué cubre la eliminación durante el piloto y los derechos ARCO.
- Tras iniciar sesión se pide aceptar la versión vigente (o salir) y se registra versión y fecha por cuenta en el dispositivo.

Pendiente humano: revisión legal del texto y un canal de atención ARCO con responsable.

## Fase 10 — Rendimiento, calidad y release

- CI en GitHub Actions: build, pruebas y lint de Android; reglas, moderación, eliminación y API en el emulador; escaneo de secretos con gitleaks.
- Módulo `:baselineprofile` con generador del perfil (arranque y pestañas principales) y Macrobenchmark de arranque en frío con y sin perfil y de frames al cambiar de pestaña. Compila, pero aún no se ejecutó: el plugin crea sus variantes de medición a partir de `release`, que exige el entorno `production`. Se ejecutará cuando exista producción (`.\gradlew :app:generateReleaseBaselineProfile`).
- Mientras tanto la APK incluye `profileinstaller` y los Baseline Profiles que traen Compose y las demás librerías (`assets/dexopt/baseline.prof`).
- APK final de la variante `demo`: 6.66 MB (SHA-256 `304c2965…b761914d`).
- La release firmada sigue pendiente: requiere un proyecto Firebase de producción separado y una clave de firma propia. La entrega es la variante `demo` optimizada.

## Lo que no se puede cerrar desde el código

- Moderación con responsables y tiempos de atención.
- Backend de IA, notificaciones push y Crashlytics (requieren facturación o un servidor).
- Revisión legal de términos y política de privacidad.
- Entorno de producción separado y release firmada para Play Store.

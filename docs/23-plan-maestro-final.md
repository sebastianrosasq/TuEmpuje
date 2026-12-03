# Plan maestro: lo que falta, lo que falla y lo que mejora

Fecha: 2 de diciembre de 2026. Orden único de trabajo que une los documentos 15 a 22 y los fallos medidos. Cada paso indica **qué**, **cómo** (archivos y técnica), **quién** y **cuándo está terminado**.

**Responsables:** **U** = usuario · **C** = Claude · **X** = Codex.
**Fuera de este plan** (por decisión del usuario): ofertas reales externas, escala y publicación en tiendas, y funciones posteriores (búsqueda conversacional, entrevistas, iPhone).

**Reglas para todos los pasos:** una rama por paso a partir de la rama integrada; commits en inglés; `./gradlew testDebugUnitTest` y `compileDemoKotlin` en verde; si se tocan reglas, `npm run test:rules`; nada entra a `main` sin aprobación del usuario.

---

## Fase 0 — Ordenar el repositorio

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 0.1 | Guardar el trabajo pendiente de Codex | Revisar `git status`; commit separado para presentación (`.frontend-slides/`, `entregables/` fuera de git), imágenes de Empu (`docs/assets/empu/`), `tools/`, `AGENTS.md` y `docs/TAREAS.md`; descartar lo temporal | X + U | `git status` limpio |
| 0.2 | Unir las ramas | `git switch v3/etapa-a && git merge --ff-only codex/t1-assistant-viewmodel`, luego `main` con `--ff-only`; si no es lineal, `merge` normal y resolver | C | Historial sin conflictos; pruebas en verde |
| 0.3 | Subir a GitHub | `git push origin main` + tag `v0.4.0-demo`; revisar el CI con `gh run watch` | C (U aprueba) | CI en verde |
| 0.4 | Limpiar ramas | `git branch -d perf/apk-optimizada plan/fases-1-a-10 v3/etapa-a codex/t1-assistant-viewmodel` (ya unidas) | C | Solo `main` y ramas activas |
| 0.5 | Medir la Etapa A | Instalar `assembleDemo`; con el teléfono quieto 40 s: `adb shell dumpsys gfxinfo pe.tuempuje.app reset`, esperar 10 s, leer `Total frames rendered`; `dumpsys meminfo`; `am start-activity -W` ×5 | C + U | < 50 frames en 10 s en reposo; memoria ≈ 116 MB |
| 0.6 | Empu actual en todo el repo | Reemplazar `docs/assets/empu.png` por la pose «saluda»; buscar referencias con `grep -rn "empu.png"` en README y docs | X | Ninguna referencia al Empu antiguo |

## Fase 1 — Entregables del curso

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 1.1 | README completo | Secciones: nombre y slogan, problema, descripción, stack y arquitectura (diagrama MVVM), IA (qué hace, contrato anti-invención, ViewModel), 3+ capturas en `docs/assets/capturas/`, enlaces a YouTube y Vitrina, cómo compilar (`assembleDemo`, archivos locales necesarios) | C/X + U (enlaces) | Cumple la lista mínima de la tarea |
| 1.2 | Presentación final | Contenido de la versión editorial + Barlow Black en títulos, Barlow en texto, IBM Plex Mono en etiquetas; animación «aparecer desde abajo» en títulos (0,4–0,5 s); 3–4 capturas en marco de teléfono; lámina de datos del mercado; QR. En Google Slides (Barlow incluida) o PPTX con *Archivo → Opciones → Guardar → Incrustar fuentes* | X + U | Se ve igual en otra PC o en Google Slides |
| 1.3 | Ficha en Vitrina | C redacta título, frase, descripción, categorías y tecnologías; U inicia sesión con @tecsup.edu.pe, sube 3+ capturas, registra al equipo y a Benjamín Pareja como asesor y envía a revisión | U (C prepara) | Estado POR_REVISAR |
| 1.4 | Video de YouTube | C escribe un guion de 3–5 min (problema → demo → IA → cierre); U graba la pantalla del teléfono con `scrcpy` o la grabadora del sistema y narra | U (C prepara) | Publicado y enlazado |
| 1.5 | Ensayo de la demo | Recorrido fijo: Explorar → detalle → Empu → postular con CV → mensaje → Mi impulso. Cuenta de prueba con datos listos, datos móviles de respaldo y capturas de reserva | U + C | 2 ensayos seguidos sin fallos |
| 1.6 | Entrega en Canvas | Texto con `APELLIDOS, NOMBRES · CÓDIGO · GRUPO` de cada integrante + enlaces de Vitrina, GitHub y Slides | U | Enviado |

## Fase 2 — Arquitectura limpia (MVVM + UDF)

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 2.1 | `ConversationViewModel` | Mover de `ui/ConversationScreen.kt` las escuchas de `ConversationRepository` (mensajes, estado, bloqueos), el envío con `MessageOutbox` y los reportes a un ViewModel con `StateFlow<ConversationUiState>` y eventos (`Send`, `Retry`, `Block`, `Report`). Repositorio inyectado por fábrica, como `AssistantViewModelFactory` | X | La pantalla no crea repositorios; pruebas con repositorio falso (envío, reintento idempotente, bloqueo) |
| 2.2 | `InboxViewModel` y `JournalViewModel` | Igual que 2.1 para `ui/InboxScreen.kt` (escuchas por oportunidad) y `ui/auth/ExperienceJournalScreen.kt` (crear, editar, borrar) | X | Ídem |
| 2.3 | Estado único de oportunidades | En `presentation/OpportunityViewModel.kt` agregar `data class OpportunityUiState(feed, loading, errors, applications…)` y `val uiState = snapshotFlow { … }.stateIn(viewModelScope, …)` sin reescribir la clase; Explorar y Actividad leen `uiState.collectAsStateWithLifecycle()` | X | Las dos pantallas observan un solo StateFlow |
| 2.4 | Dividir `TuEmpujeApp.kt` | Mover cada pantalla privada a su archivo (`ui/explore/`, `ui/detail/`, `ui/publish/`, `ui/activity/`, `ui/candidates/`), solo cambiando ubicación y visibilidad a `internal` | X | Ningún archivo de UI > 500 líneas; sin cambios visibles |
| 2.5 | Separar preferencias y datos | `AppPreferences` se divide en `SettingsRepository` (DataStore Preferences, migrando desde SharedPreferences con `SharedPreferencesMigration`) y `SavedRepository` (Room ya existente + búsquedas y notas) | X | Preferencias y datos en capas distintas; pruebas de migración |

## Fase 3 — Cuenta, acceso y confianza básica

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 3.1 | Verificar correo | Tras `createUserWithEmailAndPassword`, `user.sendEmailVerification()`; pantalla «Revisa tu correo» con reenviar y `user.reload()`. Reglas: `request.auth.token.email_verified == true` para crear postulaciones y oportunidades (las cuentas de Google ya vienen verificadas) | C/X | Una cuenta sin verificar no puede postular ni publicar; pruebas de reglas |
| 3.2 | Contraseña y nacionalidad | `validateCredentials` exige 8+ caracteres; nacionalidad opcional en `AccountScreen` y en `validProfile` de las reglas | X | Pruebas unitarias y de reglas |
| 3.3 | Ver ofertas sin cuenta | `signInAnonymously()` al abrir si no hay sesión; reglas permiten leer oportunidades publicadas a sesiones anónimas y nada más; al registrarse, `currentUser.linkWithCredential(...)` para conservar guardados | C | Explorar funciona sin registrarse; postular pide cuenta |
| 3.4 | Registro en pasos | Al tocar «Postular» sin cuenta: crear cuenta → verificar correo → aceptar términos (`ConsentGate`) → perfil mínimo en 3 pantallas (nombre y celular · distrito e intereses · disponibilidad) → volver a la oferta | C | De «Postular» a cuenta lista en < 3 min |
| 3.5 | Empresa verificada | Campo opcional RUC (11 dígitos, validación de formato y dígito verificador) o dominio de correo corporativo; `verificationStatus` lo cambia solo moderación (reglas lo bloquean para el usuario); insignia «Verificada» en la ficha | C/X | La insignia solo aparece con verificación aprobada |
| 3.6 | Revisión de la primera oferta | Las oportunidades de cuentas sin ofertas aprobadas se crean con `status = "review"`; las reglas solo muestran `published`; moderación aprueba desde `infra/moderation-ui` | C | Primera oferta invisible hasta aprobar; pruebas de reglas |

## Fase 4 — Datos estructurados (base de la IA)

**Puerta:** el usuario aprueba el modelo antes de programar.

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 4.1 | Proponer el modelo | Documento corto con `Experience`, `Education`, `Skill`, `Evidence`, `Requirement` (doc. 22 §4.1): campos, colección Firestore (`users/{uid}/experiences`, `opportunities/{id}/requirements`), quién lee y escribe, y origen de cada dato | C | **U aprueba** |
| 4.2 | Implementar | Modelos en `domain/model/`, repositorios en `data/`, reglas en `infra/firestore.rules` con pruebas en `infra/test/` | X | Reglas probadas: dueño escribe, empresa receptora lee solo lo compartido |
| 4.3 | Migrar el perfil actual | Al abrir el perfil, si existen textos y no hay experiencias, crear una `Experience` con origen `DECLARED` por bloque de texto, sin borrar los textos originales | X | 0 pérdida de datos; prueba con cuenta antigua |
| 4.4 | Campos estructurados en ofertas | Agregar al formulario de publicar y al modelo: tipo de contrato (lista de modalidades peruanas), jornada, educación mínima, experiencia requerida y vigencia (30 días por defecto, renovable); filtros en Explorar | X | Filtros funcionando; ofertas vencidas fuera del listado |

## Fase 5 — Perfil inteligente (IA)

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 5.1 | Texto del PDF y datos personales ocultos | Extraer el texto en el teléfono con una biblioteca de PDF (evaluar `pdfbox-android` y su peso); reemplazar DNI, teléfonos, correos y direcciones con expresiones regulares antes de enviarlo. Si el PDF es una imagen, avisar y enviar el PDF con consentimiento explícito | C | El modelo no recibe datos personales (prueba con CV de ejemplo) |
| 5.2 | `extractProfile` con citas | Nueva operación en `EmpuAssistant` con `Schema` estructurado: listas de experiencias, estudios y habilidades, cada una con `quote`. Validación en `AssistantContracts`: la cita debe aparecer en el texto normalizado (sin tildes ni espacios dobles); si no, se descarta. Aumentar `maxOutputTokens` o extraer por secciones | C | Conjunto de 20 CV: ≥ 90 % de experiencias bien extraídas y 0 datos sin cita |
| 5.3 | Revisión por elemento | Pantalla con una tarjeta por dato propuesto (cita visible, origen «del CV») y botones Aceptar / Corregir / Descartar; solo lo aceptado se guarda como `Experience` / `Education` / `Skill` | C | Nada se guarda sin confirmar |
| 5.4 | Bitácora → experiencia | En `JournalViewModel`, preguntas guiadas (qué hiciste, para quién, resultado, qué aprendiste) y `structureJournalEntry` que propone una `Experience` con origen `JOURNAL`; las confirmadas por la empresa pasan a `CONFIRMED` | C/X | Experiencia confirmada al CV en < 2 min |
| 5.5 | Calidad del CV | Reglas para lo medible (secciones vacías, experiencias sin resultado, CV de más de 2 páginas) + IA para sugerir reformulaciones con hechos propios (validadas con citas) | C | Sugerencias sin hechos nuevos |
| 5.6 | Perfil completo | Gestor de varios CV con nombre, foto opcional (subida a Supabase), idiomas con nivel, certificaciones y enlaces | X | Pantallas y reglas con pruebas |

## Fase 6 — Publicar con requisitos

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 6.1 | Requisitos estructurados | `structureRequirements` en `EmpuAssistant`: la descripción se convierte en requisitos obligatorios y deseables por categoría; quien publica los confirma o edita antes de publicar; se guardan en `opportunities/{id}/requirements` | C | 30 ofertas: ≥ 85 % bien clasificados |
| 6.2 | Preguntas de filtro | Hasta 3 por oferta: sí/no, número o texto, con opción «eliminatoria»; prediseñadas (disponibilidad sábados, movilidad propia) o propias. Respuestas guardadas en la postulación; reglas validan formato | X | La empresa ve las respuestas; las eliminatorias separan postulaciones sin borrarlas |
| 6.3 | Duplicar y plantillas | Botón «Duplicar» en el detalle propio (copia sin postulaciones) y plantillas por categoría en el formulario | X | Funciona entre dos cuentas de prueba |

## Fase 7 — Candidatura

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 7.1 | Coincidencia por requisito | `assessRequirements`: reglas para campos estructurados (distrito, modalidad, disponibilidad, educación, experiencia) e IA solo para requisitos de texto libre frente a evidencias; estados cumple / parcial / no indicado / incompatible. **Eliminar el puntaje de hasta 92** de `explainOpportunityMatch` | C | 40 pares perfil-oferta: nunca «no cumple» si el dato solo falta |
| 7.2 | Postulación guiada | `ApplyViewModel` con `StateFlow` y pasos: coincidencia → CV (elegir o adaptado; `adaptCvSections` muestra cambios por sección con aceptar/rechazar) → presentación (`draftPresentation`, editable, validada con citas) → preguntas de filtro → disponibilidad → «así te verá la empresa» → enviar. Reemplaza el diálogo «Confirmar postulación» | C | Postulación con presentación en < 3 min; flujo manual si falla la IA |
| 7.3 | Postulación rápida | Si el perfil está completo y la oferta no tiene preguntas: botón «Postulación rápida» que salta a la revisión final | C | Un toque + confirmación |
| 7.4 | Pendientes antes de enviar | Reglas en `ApplyViewModel`: falta CV, disponibilidad, respuesta obligatoria o correo verificado | X | Lista clara antes del botón enviar |
| 7.5 | Estados «Vista» y «Entrevista» | Al abrir una postulación, la empresa marca `viewedAt`; nuevo estado `interview`; reglas y `ApplicationStage` actualizados; recordatorio local a los 7 días sin cambios (WorkManager de una sola vez) | X | Pruebas de reglas y unitarias; aviso al cambiar |
| 7.6 | Agenda de entrevistas | La empresa propone fecha, hora y lugar o enlace como mensaje especial; el postulante acepta o pide otro horario; «Agregar al calendario» con `Intent.ACTION_INSERT` de `CalendarContract` | X | Flujo completo entre dos cuentas |

## Fase 8 — Lado empresa

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 8.1 | Pipeline | `CandidatesScreen` con pestañas por etapa (nuevos, preseleccionados, entrevista, seleccionados, descartados); mover entre etapas actualiza el estado con las reglas existentes | X | Pruebas de reglas por transición |
| 8.2 | Notas, plantillas y estadísticas | Notas internas en `opportunities/{id}/applications/{uid}/notes` (solo dueño de la oferta); plantillas de mensaje fijas; estadísticas con conteos (vistas, postulaciones, tiempo de respuesta) | X | La persona postulante no puede leer las notas (prueba de reglas) |
| 8.3 | Resumen de candidatos con IA | Edge Function en Supabase: verifica el token de Firebase y que la persona sea dueña de la oferta, lee solo postulaciones autorizadas, arma la tabla requisito × candidato con evidencia, sin atributos protegidos, puntajes ni orden; registra cada solicitud y limita el uso diario | C | 0 menciones de atributos protegidos; mismo formato para todos; acceso denegado a terceros |

## Fase 9 — Servidor y avisos

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 9.1 | Base del servidor | Carpeta `infra/supabase/functions/`; cuenta de servicio de Firebase con permisos mínimos guardada como secreto (`supabase secrets set`); función común que verifica tokens de Firebase | C (U crea la cuenta de servicio) | Rechaza llamadas sin sesión |
| 9.2 | Notificaciones push | La app guarda su token FCM en `users/{uid}/devices`; al enviar un mensaje o cambiar una postulación, la app llama a la función, que confirma el cambio en Firestore y envía el aviso con FCM HTTP v1. Respetar las preferencias por tipo | C | Aviso en < 10 s en el teléfono |
| 9.3 | Quitar el servicio N+1 | Eliminar las consultas de `ActivityNotifications` que leen colecciones completas; dejar WorkManager solo como respaldo sin red | X | Sin lecturas de colecciones completas en segundo plano |
| 9.4 | Eliminación automática | Portar `infra/functions/account-deletion.cjs` a una Edge Function e incluir el borrado de `application-cvs/{uid}/` en Supabase | C | Prueba con cuenta completa sin datos huérfanos |
| 9.5 | Moderación en la nube | Desplegar la cola de `infra/moderation-ui` contra la función; responsable definido por el usuario | C + U | Reporte → decisión registrada |
| 9.6 | Centro de notificaciones | Guardar cada aviso en `users/{uid}/notifications`; pantalla con historial y «marcar como leído» | X | Historial visible |

## Fase 10 — Confianza y señales de mercado

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 10.1 | Valoraciones de empresa | Tras un trabajo completado, la persona califica (1–5 y 3 aspectos) en `companies/{id}/reviews`; promedio visible en la ficha; reglas: una valoración por trabajo confirmado | X | Pruebas de reglas |
| 10.2 | Seguir, ocultar y similares | Seguir empresa (`users/{uid}/following`), ocultar aviso (local), «Avísame con similares» crea una búsqueda guardada, y ofertas similares por categoría y distrito | X | Funciona con dos cuentas |
| 10.3 | Etiquetas | «Nuevo» (< 48 h) y «Urgente» (campo marcado por quien publica) en `OpportunityCard` | X | Visibles en Explorar |
| 10.4 | Sueldos de referencia | Agregado por categoría y unidad de pago desde las ofertas publicadas (mínimo 5 para mostrar) | C | Solo aparece con datos suficientes |
| 10.5 | Capacitación y CUL | Si un requisito queda «te falta», enlace a Capacita-T / Jóvenes Productivos; CUL opcional subido por la persona como señal de confianza | X | Enlaces y carga funcionando |
| 10.6 | Inclusión | Campo «oferta inclusiva» al publicar y filtro en Explorar | X | Filtro funcionando |

## Fase 11 — Empu y diseño

| # | Qué | Cómo | Resp. | Terminado cuando |
|---|---|---|---|---|
| 11.1 | Fluidez de Empu | En `ui/components/Empu.kt`, pasar las fases como lambdas leídas dentro del `Canvas` y reutilizar `Path` con `drawWithCache` | C | 0 recomposiciones por frame (Layout Inspector) |
| 11.2 | Cara expresiva | Cejas con 5 posiciones, párpados animados (~120 ms) e interpolación de boca, ojos y cejas entre ánimos | C | Cada ánimo se reconoce en una captura |
| 11.3 | Comportamiento | Mirada que sigue el toque (`pointerInput` → `EmpuDirector`), poses con resortes, movimiento secundario de gorra y mochila, reacciones a hechos reales vía `EmpuDirector`, reposo variado dentro de la ventana de 10 s | C | Criterios del doc. 18 §7 |
| 11.4 | Poses exportables | Prueba de depuración que dibuja Empu con el mismo código y exporta PNG transparente (1024 px) en `docs/assets/empu/` | X | Poses actualizadas para documentos y presentaciones |
| 11.5 | Microinteracciones y esqueletos | Rebote al guardar, «Enviado ✓» al postular, `HapticFeedback` en confirmaciones, tarjetas esqueleto en lugar del indicador de carga | X | Visible en las pantallas principales |
| 11.6 | Identidad visual | U elige estilo; ilustraciones de estados vacíos en el trazo de Empu, tipografía de marca como fuente descargable, iconos Material Symbols Rounded, modo oscuro con más separación de superficies | U + X | Revisión visual aprobada |
| 11.7 | Auditoría de pantallas | Pasar cada pantalla por las skills `impeccable` (audit/polish) y `ui-ux-pro-max` (guía de Jetpack Compose); capturas de las 18 combinaciones; prueba con TalkBack y texto al 200 % | C + U | Hallazgos corregidos y registrados |

---

## Orden y paralelismo

```
Fase 0 ─► Fase 1 (entrega del curso)
   │
   └─► Fase 2 (MVVM) ─► Fase 3 (cuenta) ─► Fase 4 (datos) ─► Fase 5 (perfil IA) ─┐
                                               └─► Fase 6 (publicar) ────────────┴─► Fase 7 (candidatura) ─► Fase 8 (empresa)
   Fase 9 (servidor) en paralelo desde la Fase 3; habilita 8.3 y 9.2
   Fase 10 (confianza) después de la Fase 7
   Fase 11 (Empu y diseño) en paralelo, sin tocar los archivos de la fase activa
```

**Reparto:** Codex los pasos **X**, Claude los pasos **C** y la revisión del trabajo de Codex, y el usuario los pasos **U** (aprobaciones, cuentas y pruebas en el teléfono).

# AGENTS.md — Contexto para agentes de código (Codex, Claude)

Actualizado: 3 de diciembre de 2026. Léelo completo antes de cambiar código.

**Estado más reciente:** `codex/qa-critical-regressions` corrigió los nueve hallazgos en código; el mapa real de OpenStreetMap se vio funcionando en el Redmi en una variante de diagnóstico. La APK demo final compiló con R8, pero ADB se desconectó antes de comprobar el último ajuste del crédito y la retirada de la X. El bloque local de repositorio quedó en `codex/repository-cleanup` (README, capturas recientes, CI demo y herramientas); la rama activa `codex/architecture-lifecycle` revisa la observación de flujos y la inyección del repositorio de reportes. El usuario pidió continuar un bloque por vez. No hacer push ni merge a `main` sin autorización expresa. Los secretos `GEMINI_API_KEY` y `GEMINI_MODEL` aparecen configurados en Supabase demo, pero el resumen de candidatos aún necesita una prueba autorizada con requisitos confirmados. Consultar el cierre cronológico en `docs/CONTINUIDAD.md` y `docs/TAREAS.md` antes de actuar.

## Continuidad de trabajo

**REANUDADO por el usuario:** «continua ya cambie de cuenta». Retomar fase 11 desde la corrección del arte. Referencia definitiva y vector rechazado en docs/CONTINUIDAD.md; no integrar el prototipo Rive que el usuario rechazó.

Para recuperar los pendientes que el usuario pidió recordar, leer `docs/26-pendientes-recordados.md` y contrastar cierres posteriores. Frases como «trae los pendientes» se refieren a esa lista. Guardarla no autoriza iniciar la fase 11.

Antes de retomar trabajo, leer `docs/CONTINUIDAD.md` y verificar rama, diferencias locales y archivos relacionados. Ese registro distingue decisiones aprobadas, propuestas y resultados comprobados; no reemplaza las instrucciones más recientes del usuario ni el código actual. Actualizarlo al cambiar el alcance o cerrar un avance. Mantener separadas las tareas de aplicación y las de presentación, y conservar como referencia lo que el usuario haya aprobado.

## Plan vigente y reparto

**Actualización del usuario, 2 de diciembre de 2026:** continuar hasta terminar el plan maestro y después revisar los ocho bloques complementarios, sin duplicar trabajo y sin pedir autorización entre pasos. Codex asume también la ejecución técnica antes marcada C. Documentar las decisiones y propuestas antes de implementarlas; no detenerse por el reparto histórico ni por la aprobación entre pasos. Se conservan la prohibición de push/merge a main y la necesidad material de accesos o pruebas físicas cuando correspondan. Las referencias al reparto y a la espera de aprobación que siguen son antecedentes reemplazados por esta instrucción más reciente.

**Alcance posterior vigente:** el usuario aprobó el repertorio y autorizó IMPLEMENTAR la fase 11, con Empu escalonado, gorra del logo, vestuario por contexto y paletas Flujo/Prisma/Horizonte. Base de diseño en docs/empu-repertorio-expresiones-y-animaciones.md; ejecución y límites en docs/fase11-ejecucion.md. Rama inicial codex/11.1 desde los diseños de codex/11.6; siguientes pasos en ramas descendientes. La pausa anterior quedó revocada. No confundir las imágenes aprobadas con un rig ni afirmar integración sin compilar/comprobar sus recursos. Mantener compilación y preferencia de no ejecutar baterías. Consultar docs/25 para servicios y pendientes ajenos a esta fase.

**Pruebas, instrucción posterior del usuario:** no ejecutar nuevas baterías funcionales/unitarias/regresión durante los siguientes cambios; las comprobará en el teléfono y comunicará fallos. Mantener la compilación para detectar errores que impidan abrir la app. Registrar las pruebas omitidas y no afirmar que un paso está validado en dispositivo o en servicios por haber compilado. Los mandatos anteriores de ejecutar pruebas al cerrar cada paso quedan reemplazados por esta preferencia.

Leer completo `docs/23-plan-maestro-final.md`. Reemplaza el orden de planes anteriores y T2–T5 cuando se contradigan. Ejecutar solo los pasos X (incluidos los compartidos C/X o U+X, respetando el turno humano); no ejecutar pasos C ni U. Una rama `codex/<numero-paso>` por paso desde la base integrada. Actualizar `docs/TAREAS.md`, ejecutar `testDebugUnitTest` y `compileDemoKotlin`, y esperar aprobación del usuario al cerrar cada paso. Si se tocan reglas, ejecutar sus pruebas.

La Fase 1 está completa según el usuario y no se reabre. La Fase 4 mantiene la aprobación del modelo antes de programarlo. Primero se concluye el plan maestro; después se revisan los ocho bloques complementarios solicitados, sin repetir lo ya resuelto. Las ofertas reales externas quedan en esa revisión posterior, fuera del alcance inicial del plan 23. No entregar otra APK hasta concluir el plan maestro.

## Proyecto

**TuEmpuje**: app Android de primer empleo y trabajos cortos en Arequipa (Perú). Conecta a personas que buscan trabajo con quienes necesitan apoyo; los trabajos completados se convierten en experiencia confirmada para el CV. Mascota: **Empu**.

- Android: Kotlin + Jetpack Compose + Material 3 (`android/`).
- Datos: Firebase Auth + Firestore (proyecto dev `tuempuje-dev-e1835b`), Room local, Retrofit (API REST propia, no desplegada).
- CV privado de hasta 5 MB: Supabase Storage (configurado en `android/supabase.local.properties`, ignorado por git).
- IA: Gemini vía Firebase AI Logic (`data/EmpuAssistant.kt`) con contrato anti-invención (`data/AssistantContracts.kt`).
- Infra: `infra/` (reglas Firestore, pruebas en emulador, funciones, scripts de Supabase).
- CI: `.github/workflows/ci.yml` (build, unitarias, lint, reglas, gitleaks).

## Estado y rama

- La base histórica es `v3/etapa-a`; T1 y los documentos 22–23 están en `codex/t1-assistant-viewmodel`. La integración de la Fase 0 corresponde a Claude. No trabajar en `main` ni realizar esa integración desde Codex.
- Crear una rama por paso `codex/<numero-paso>` desde la base integrada disponible. Para 0.1 se usa `codex/0.1`, derivada del estado actual de `codex/t1-assistant-viewmodel`; sus commits también deben incluirse en la integración de 0.2.
- Último APK probado en teléfono: `entregables/TuEmpuje-v3-etapa-a.apk` (variante `demo`).

## Documentos a leer primero (en orden)

Leer primero el plan maestro 23. Para tareas de IA, leer además `docs/22-evaluacion-ia-empu.md` como fundamento técnico; el orden y responsables se rigen por el plan 23. La propuesta del modelo `Experience`, `Evidence` y `Requirement` corresponde a 4.1 (Claude) y requiere aprobación del usuario antes de implementarse en 4.2 (Codex).

1. `docs/21-mercado-peru-y-brechas.md` — prioridades combinadas (sección 6).
2. `docs/19-benchmark-y-flujos.md` — errores E1–E10 y flujos objetivo (postulación en 7 pasos).
3. `docs/20-funcionalidades-faltantes.md` — catálogo de funciones faltantes.
4. `docs/17-analisis-critico-y-plan-v3.md` y `docs/18-plan-empu-y-diseno-visual.md`.

## Decisiones ya tomadas (no reabrir)

- Se **mantienen las 3 interfaces** (Editorial, Impulso, Pasaporte) y 3 paletas.
- **Retrofit y el widget Glance se quedan** (son temas del curso).
- DNI opcional; términos versionados (`TERMS_VERSION`); reglas Firestore ya desplegadas en dev.
- Sin pagos dentro de la app. Sin scraping de portales.
- Careerjet y Jooble se revisarán después de concluir el plan maestro, según el último encargo; si se integran, será desde servidor y nunca con claves dentro del APK.
- Congelado hasta cerrar los pilares: nuevos temas, más ajustes, nuevos estados de Empu.

## Contexto académico

Sustentación final: **jueves 3 de diciembre de 2026**, demo en dispositivo real. La rúbrica pide en especial:
- **MVVM + UDF**: UI observando **StateFlow**, ViewModel con estado y lógica, Repository aislando datos, corrutinas con `viewModelScope`. Penaliza lógica en Composables.
- **IA integrada en el flujo principal** con datos reales, estados de carga y errores.

T1 trasladó las llamadas de IA al AssistantViewModel. Los pasos 2.1–2.2 trasladaron Conversación, Bandeja y Bitácora a ViewModels con StateFlow. En 2.3 OpportunityViewModel conserva internamente los estados heredados, pero publica OpportunityUiState como StateFlow mediante snapshotFlow; Explorar y Actividad ya lo observan con ciclo de vida. Consultar docs/TAREAS.md para pruebas, límites y siguiente paso real, sin repetir esas migraciones.

## Reglas de trabajo

- Commits en **inglés**, descriptivos, uno por tema. Documentación y textos de la app en **español**.
- Nunca subir secretos: `*.local.properties`, `google-services.json`, `.env*` están ignorados. No imprimir claves.
- No tocar `infra/firestore.rules` sin agregar pruebas en `infra/test/firestore.rules.test.mjs`.
- No cambiar el comportamiento visible salvo que la tarea lo pida.
- Antes de terminar una tarea, desde `android/`:
  - `./gradlew testDebugUnitTest` (último informe revisado en 0.1: 83 pruebas, 0 fallos; comprobar el resultado de cada ejecución)
  - `./gradlew compileDemoKotlin` o `assembleDemo`
- Si tocas `infra/`: `npm run test:rules` (requiere JDK 21+).
- No hagas push ni merge a `main`: el integrador revisa y une.

## Referencia histórica T1–T5 (no es el orden de ejecución)

Los apartados siguientes se conservan como antecedentes. Los pasos, responsables y criterios vigentes son los del documento 23; no iniciar T2–T5 por este orden histórico.

### Prioridad vigente de IA — docs/22

1. **Datos estructurados:** aprobar e incorporar `Experience`, `Evidence` y `Requirement`, con educación y habilidades asociadas. Mantener compatibilidad con los textos existentes y conservar la procedencia de cada dato.
2. **Perfil desde PDF con citas:** extraer texto, validar citas y permitir aceptar o rechazar cada elemento. Incluir bitácora a experiencia y diagnóstico de calidad del CV. Un PDF no convierte datos declarados en hechos confirmados.
3. **Requisitos estructurados:** proponer requisitos desde la descripción de la oportunidad y confirmarlos con quien publica antes de utilizarlos en evaluaciones.
4. **Candidatura:** evaluación por requisito con evidencias, adaptación de CV por sección y presentación, integradas en la postulación. Usar reglas para condiciones estructuradas, sin puntaje opaco. Información ausente significa «no indicado».
5. **Resumen de candidatos en servidor:** verificar permisos sobre las postulaciones, limitar uso y registrar solicitudes. Sin atributos protegidos, puntajes ni selección automática.

Entrevistas y búsqueda conversacional quedan después de estas fases. No incorporar IA para sugerir mensajes ni para explicar Actividad: usar plantillas o reglas. Conservar Firebase AI Logic para las operaciones personales autorizadas.

**Puerta de aprobación:** no implementar modelos, migraciones ni nuevas operaciones de IA hasta que el usuario apruebe la propuesta de datos.

### T1 — MVVM de la IA (completada en `codex/t1-assistant-viewmodel`)
`ui/AssistantViewModel.kt` expone `StateFlow<AssistantUiState>` (Idle, Loading, Success, Error), recibe eventos y realiza las llamadas mediante `AssistantGateway`. Conserva `notice` y los mensajes de `assistantErrorMessage`. Tiene pruebas con asistente falso. Esta base se reutiliza para la prioridad vigente de IA.

### T2 — MVVM de Mensajes, Bandeja y Bitácora
`ConversationViewModel` (mensajes, estado de postulación, bloqueos, envío con bandeja de salida `data/MessageOutbox.kt`, reportes), `InboxViewModel` y `JournalViewModel`, cada uno con `StateFlow`. Las pantallas dejan de crear repositorios. Mantener el envío idempotente.

### T3 — StateFlow en oportunidades
Exponer `uiState: StateFlow<OpportunityUiState>` en `OpportunityViewModel` agrupando feed, carga, errores y postulaciones, sin reescribir toda la clase. Usarlo en Explorar y Actividad.

### T4 — Postulación guiada (docs/19 §3.4)
Reemplazar el diálogo «Confirmar postulación» por un flujo de pasos: coincidencia por requisito → CV (elegir o adaptado) → mensaje de presentación (IA, editable, con contrato anti-invención) → revisión «así te verá la empresa» → enviar. Incluir **atajo de postulación rápida** si el perfil está completo. `ApplyViewModel` con StateFlow. Respetar reglas actuales de Firestore (agregar campos nuevos requiere reglas + pruebas).

### T5 — Ofertas externas (infra)
Edge Function en Supabase que importe ofertas de Careerjet y/o Jooble para Arequipa, deduplique, marque vencidas y las guarde con `sourceType`, `sourceUrl`, `applyMode = "external"`. Requiere claves que el usuario debe proporcionar; si no existen, deja el código y la documentación listos sin claves.

## Entrega de cada tarea

Al terminar, resume: qué cambiaste, archivos, pruebas ejecutadas con resultado, y riesgos o pendientes. Registra el estado en `docs/TAREAS.md` (créalo si no existe).

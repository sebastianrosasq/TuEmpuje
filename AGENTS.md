# AGENTS.md — Contexto para agentes de código (Codex, Claude)

Actualizado: 1 de diciembre de 2026. Léelo completo antes de cambiar código.

## Proyecto

**TuEmpuje**: app Android de primer empleo y trabajos cortos en Arequipa (Perú). Conecta a personas que buscan trabajo con quienes necesitan apoyo; los trabajos completados se convierten en experiencia confirmada para el CV. Mascota: **Empu**.

- Android: Kotlin + Jetpack Compose + Material 3 (`android/`).
- Datos: Firebase Auth + Firestore (proyecto dev `tuempuje-dev-e1835b`), Room local, Retrofit (API REST propia, no desplegada).
- CV privado de hasta 5 MB: Supabase Storage (configurado en `android/supabase.local.properties`, ignorado por git).
- IA: Gemini vía Firebase AI Logic (`data/EmpuAssistant.kt`) con contrato anti-invención (`data/AssistantContracts.kt`).
- Infra: `infra/` (reglas Firestore, pruebas en emulador, funciones, scripts de Supabase).
- CI: `.github/workflows/ci.yml` (build, unitarias, lint, reglas, gitleaks).

## Estado y rama

- **Trabaja desde la rama `v3/etapa-a`** (no desde `main`). Contiene la Etapa A del plan v3 y los documentos 17–21. `main` está atrás.
- Crea una rama propia por tarea a partir de `v3/etapa-a`: `codex/<tarea>`.
- Último APK probado en teléfono: `entregables/TuEmpuje-v3-etapa-a.apk` (variante `demo`).

## Documentos a leer primero (en orden)

1. `docs/21-mercado-peru-y-brechas.md` — prioridades combinadas (sección 6).
2. `docs/19-benchmark-y-flujos.md` — errores E1–E10 y flujos objetivo (postulación en 7 pasos).
3. `docs/20-funcionalidades-faltantes.md` — catálogo de funciones faltantes.
4. `docs/17-analisis-critico-y-plan-v3.md` y `docs/18-plan-empu-y-diseno-visual.md`.

## Decisiones ya tomadas (no reabrir)

- Se **mantienen las 3 interfaces** (Editorial, Impulso, Pasaporte) y 3 paletas.
- **Retrofit y el widget Glance se quedan** (son temas del curso).
- DNI opcional; términos versionados (`TERMS_VERSION`); reglas Firestore ya desplegadas en dev.
- Sin pagos dentro de la app. Sin scraping de portales.
- Las ofertas reales vendrán de **Careerjet y Jooble** vía servidor (Supabase Edge Functions), nunca con claves dentro del APK.
- Congelado hasta cerrar los pilares: nuevos temas, más ajustes, nuevos estados de Empu.

## Contexto académico

Sustentación final: **jueves 3 de diciembre de 2026**, demo en dispositivo real. La rúbrica pide en especial:
- **MVVM + UDF**: UI observando **StateFlow**, ViewModel con estado y lógica, Repository aislando datos, corrutinas con `viewModelScope`. Penaliza lógica en Composables.
- **IA integrada en el flujo principal** con datos reales, estados de carga y errores.

Hoy fallan en MVVM: `ui/OpportunityAssistantDialog.kt` y `ui/ResumeAssistantScreen.kt` llaman a la IA desde la pantalla; `ui/ConversationScreen.kt`, `ui/InboxScreen.kt` y `ui/auth/ExperienceJournalScreen.kt` crean repositorios y escuchan Firestore desde la pantalla. `OpportunityViewModel` usa `mutableStateOf` (referencia de StateFlow: `auth/AccountViewModel.kt`).

## Reglas de trabajo

- Commits en **inglés**, descriptivos, uno por tema. Documentación y textos de la app en **español**.
- Nunca subir secretos: `*.local.properties`, `google-services.json`, `.env*` están ignorados. No imprimir claves.
- No tocar `infra/firestore.rules` sin agregar pruebas en `infra/test/firestore.rules.test.mjs`.
- No cambiar el comportamiento visible salvo que la tarea lo pida.
- Antes de terminar una tarea, desde `android/`:
  - `./gradlew testDebugUnitTest` (hoy 79 pruebas, 0 fallos)
  - `./gradlew compileDemoKotlin` o `assembleDemo`
- Si tocas `infra/`: `npm run test:rules` (requiere JDK 21+).
- No hagas push ni merge a `main`: el integrador revisa y une.

## Plan sugerido (en orden)

### T1 — MVVM de la IA (prioridad máxima)
Crear `presentation/AssistantViewModel.kt` con `StateFlow<AssistantUiState>` (Idle, Loading, Success, Error). Mover las llamadas a `EmpuAssistant` de `OpportunityAssistantDialog.kt` y `ResumeAssistantScreen.kt` al ViewModel; la UI solo observa y emite eventos. Conservar `notice` del contrato anti-invención y los mensajes de `assistantErrorMessage`. Pruebas unitarias del ViewModel con un asistente falso.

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

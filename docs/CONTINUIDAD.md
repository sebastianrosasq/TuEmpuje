# Continuidad de TuEmpuje

Actualizado: 2 de diciembre de 2026.

## Encargo vigente

El usuario pide conservar el contexto, no mezclar iniciativas y mejorar sobre la base existente. El encargo actual es concluir primero `docs/23-plan-maestro-final.md`, siguiendo fases, responsables y aprobaciones; después revisar los ocho bloques complementarios, sin rehacer lo ya completado. No entregar una APK hasta concluir el plan maestro. Este registro no sustituye las instrucciones más recientes ni acredita funciones que no se hayan comprobado.

## Punto de reanudación

- Rama de avance: `codex/9.3`; siguiente rama `codex/9.4`.
- Base de 0.1: `ec88ed8` (`Refine master plan with how-to for each step and narrower scope`).
- Instrucción más reciente: completar hasta fase 10 y detenerse ANTES de empezar fase 11 para recibir indicaciones del usuario; continuar sin pedir autorizaciones rutinarias entre pasos; se asume también la ejecución técnica antes repartida con Claude. Se mantiene la prohibición de push/merge a main. No entregar APK hasta cerrar el maestro.
- 0.1 guardado y limpio; 0.2 consolidó el historial en rama local sin modificar main. 0.3–0.4 pendientes de integración externa y 0.5 pendiente de teléfono (ADB: cero dispositivos autorizados). No se declararon completados. 0.6 comprobó el Empu actual del README.
- Pasos 2.1–2.5 implementados: ViewModels, estado unificado, separación de UI y SettingsRepository/DataStore + SavedRepository/Room. Compilación demo correcta; migración física pendiente. Fase 3 implementada localmente (correo, visitante, registro y moderación/verificación); compilaciones correctas. Proveedor anónimo, reglas, bootstrap de publicadores y recorridos físicos no comprobados/activados en servicio. Fase 4 implementada localmente: propuesta docs/24, modelos/repositorio/reglas, migración del texto anterior y condiciones/filtros/vigencia. Room v5 conserva metadatos de favoritos. Compilación demo y arranque/carga local de reglas correctos, sin baterías de pruebas. Reglas y bootstrap sin desplegar/ejecutar en nube. Fase 5 implementada localmente: extracción minimizada y revisión de texto, citas y aceptación por elemento, bitácora a experiencia, calidad y versiones nombradas de CV, idiomas/certificados/enlaces privados y foto privada preparada. Compilaciones demo correctas; no se midieron precisión/latencia ni se desplegaron reglas ni el nuevo bucket profile-photos. La activación/comprobación real de servicios y reconciliación de fotos pendientes se mantienen pendientes. Paso 6.1 implementado localmente: propuesta con citas, confirmación individual, guardado atómico y detalle; compilación correcta, reglas sin desplegar y evaluación real pendiente. Paso 6.2 implementado localmente: preguntas/respuestas con copia y validaciones, filtro de revisión humana, compilación correcta. Paso 6.3 implementado localmente: duplicación como borrador sin historial, preguntas con IDs nuevos, fechas nuevas y plantillas por categoría; compilación correcta. Paso 7.1 incorporó evaluación con citas, revisión de condiciones y eliminación del porcentaje; compilación correcta tras corregir alias. Comparaciones sin campo estructurado equivalente permanecen no indicadas hasta confirmarlas en candidatura; 40 pares/servicio real pendientes. Paso 7.2 implementado localmente: ApplyViewModel, recorrido de seis pasos, CV/copia adaptada, presentación, condiciones/snapshot revisados y controles de reintento. Compilación demo y carga local de reglas correctas; despliegues y comprobación real pendientes. Paso 7.3 implementado localmente: atajo a revisión para perfil mínimo completo y oferta sin preguntas, confirmación explícita y opción de volver al recorrido; compilación correcta. Paso 7.4 implementado localmente: pendientes accionables con desplazamiento al campo, comprobación de cuenta y CV solicitado explícito, modelo/cache/reglas y prueba de adjunto existente; compilación correcta. Paso 7.5 implementado localmente: primera lectura al abrir candidatura, estado entrevista consistente y recordatorio local sin consultas; compilación y carga local de reglas correctas. No se verificó en dispositivo; agenda pendiente. Paso 7.6 implementado localmente: agenda privada, propuestas/respuestas/mensajes transaccionales y calendario explícito; compilación y carga local de reglas correctas, sin dos teléfonos ni despliegues. Se corrigieron esperas de IA/candidatura al vencer tiempo. Paso 8.1 implementado localmente: pipeline, preselección real, menú y transiciones; selección ahora envía lastSelectedApplicantId requerido. Compilación demo y carga de reglas local correctas. Paso 8.2 implementado localmente: notas privadas con control de versión, plantillas sin envío automático y estadísticas solo con marcas disponibles; primera respuesta depende de eventos fiables de fase 9. Compilación demo y carga local de reglas correctas. Base 9.1 preparada localmente y tipos correctos; sin identidad dedicada, secretos ni despliegue. Conector Supabase actual sin proyectos y CLI no confirmó acceso. Paso 8.3 preparado con endpoint/UI, cuota/auditoría/citas y tipos/compilación correctos. CLI Supabase confirmó acceso al proyecto; crear identidad Google falló 403, sin secretos ni despliegue. GEMINI_API_KEY/MODEL de servidor pendientes. Paso 9.2 integrado y compilado. Login Google corregido: identidad/rol dedicados preparados; secretos subidos y auth-check/notify-event desplegados con aprobación específica del usuario. Falta despliegue de reglas y comprobación real FCM; 8.3 espera clave/modelo de servidor. Paso 9.3 elimina consultas N+1 periódicas; búsquedas reutilizan el feed en primer plano y Ajustes lo explica. Compilación correcta. Siguiente paso: 9.4, eliminación automática.
- El usuario pidió omitir nuevas baterías de pruebas, que comprobará manualmente; mantener compilación y documentar lo no verificado. No confundir compilación con pruebas físicas. No pedir aprobación entre pasos.
- Fase 1: completa por indicación del usuario. No reabrir entregables ni atribuir pruebas nuevas a su declaración.
- T1 está implementada: `AssistantViewModel` expone `StateFlow<AssistantUiState>` con `Idle`, `Loading`, `Success` y `Error`, invoca `AssistantGateway` y recibe eventos.
- `OpportunityAssistantDialog.kt` y `ResumeAssistantScreen.kt` observan el estado y envían eventos. Se comprobó su uso de `collectAsState` y `onEvent` en el código actual.
- Hay pruebas con asistente falso en `android/app/src/test/java/pe/tuempuje/app/ui/AssistantViewModelTest.kt`.
- `docs/TAREAS.md` registra que las pruebas Gradle pasaron durante T1. No se volvieron a ejecutar para este registro documental. Existencia de código o de pruebas no demuestra por sí sola integración real con Gemini.
- T2 histórica está implementada en 2.1–2.2: ConversationScreen, InboxScreen y ExperienceJournalScreen observan sus ViewModels. No volver a rehacer esa migración. Prueba física pendiente de dispositivo.
- T3 histórica está implementada en 2.3: snapshotFlow proyecta los campos existentes de `presentation/OpportunityViewModel.kt` hacia OpportunityUiState. No rehacerla. Aún quedan la separación de archivos y la de preferencias/datos (2.4–2.5).

## Decisiones que se conservan

- Misión: primeras experiencias y trabajos cortos, con una trayectoria útil para el CV.
- Mantener Editorial, Impulso y Pasaporte, sus tres paletas y el Empu actual. No volver a mascotas antiguas ni tratar propuestas visuales como capturas de la APK.
- Sin pagos dentro de la app, sin scraping y sin habilitar facturación por iniciativa propia.
- Mantener Retrofit y Glance conforme a AGENTS.md. No sustituir Firebase Auth ni cambiar la infraestructura por confundir planes antiguos con decisiones vigentes.
- La IA personal sigue usando Gemini mediante Firebase AI Logic. Su evolución vigente se rige por `docs/22-evaluacion-ia-empu.md`.
- El orden operativo de IA y su reparto C/X son los del plan 23; el documento 22 es su fundamento técnico.
- La propuesta de `Experience`, `Evidence` y `Requirement` corresponde a Claude (4.1); Codex no programa los modelos de 4.2 hasta la aprobación explícita del usuario. La aprobación de una prioridad no equivale a aprobar un modelo concreto.
- La IA actual redacta oportunidades y CV y analiza PDF en bloques de texto. No presentar como implementadas la extracción con citas verificadas, la evaluación por requisito o la revisión de candidatos en servidor.
- Los resultados de teléfono, Supabase, permisos y servicios deben comprobarse cuando la tarea dependa de ellos. No convertir antecedentes de conversación en una afirmación nueva de funcionamiento integral.

## Trabajo separado

Las diapositivas quedan fuera del foco de implementación. Su última versión entregada es `entregables/diapositivas/TuEmpuje-Empezar-tambien-cuenta.pptx`. En 0.1 se archivan sus fuentes finales y recursos, sin rediseñarlas. Sus textos, mockups y animaciones no acreditan funciones implementadas en Android.

## Cómo continuar sin degradar la base

1. Leer AGENTS.md completo, este registro y los documentos aplicables a la tarea. Ante instrucciones contradictorias, identificar qué decisión fue reemplazada por la más reciente.
2. Inspeccionar `git status`, rama, cambios y código afectado. Conservar cambios del usuario y de otros colaboradores. No limpiar ni revertir trabajo ajeno.
3. Definir una tarea concreta y sus criterios de aceptación a partir de lo autorizado. No añadir rediseños, migraciones o funciones porque aparezcan en un plan antiguo.
4. Para un cambio visual, conservar la referencia aprobada y comparar el resultado antes/después. Para un cambio funcional, comprobar el recorrido afectado y sus errores. Una compilación correcta no prueba calidad visual ni integración completa.
5. Ejecutar las comprobaciones apropiadas al cambio. No atribuir a una verificación un alcance mayor del que tiene y no repetir compilaciones Android por cambios exclusivos de documentación.
6. Registrar qué cambió, qué se verificó, qué queda pendiente y la siguiente acción. Distinguir siempre «propuesto», «implementado», «probado localmente» y «comprobado en dispositivo/servicio».

## Límites de Git

Commits de código en inglés, documentación en español. No hacer push, merge a main, cambios destructivos de datos ni despliegues fuera del alcance autorizado. En esta revisión de continuidad solo se modificó documentación.

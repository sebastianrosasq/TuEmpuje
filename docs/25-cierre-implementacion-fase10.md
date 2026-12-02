# Cierre de implementación hasta la fase 10

2 de diciembre de 2026. Rama `codex/10.6`. La fase 11 no se ha iniciado: el usuario dará indicaciones antes de modificar Empu y diseño.

La lista de pendientes ampliada tras revisar las limitaciones funcionales del código se conserva en `docs/26-pendientes-recordados.md`, a petición del usuario. Este cierre de implementación no equivale a cumplir todos los criterios de aceptación del maestro.

## Qué se incorporó en el último bloque

| Paso | Comportamiento incorporado |
|---|---|
| 9.4 | Eliminación propia con reautenticación, bloqueo de archivos/JWT, limpieza por bloques y reanudación. Incluye datos Firestore, CV, fotos, CUL, seguimientos, valoraciones y registros relacionados. |
| 9.5 | Panel web de moderación con acceso de equipo verificado por servidor, cinco colas y decisiones auditadas. Registro administrativo de moderadores, sin autoconcesión desde la web. |
| 9.6 | Historial privado en Mensajes, últimos 100 avisos y lectura individual; creación de eventos solo en servidor. |
| 10.1 | Valoración general y tres aspectos, una por trabajo con cierre confirmado. Promedio mediante agregación, sin descargar todos los comentarios. |
| 10.2 | Seguir/dejar de seguir empresas y filtrarlas; ocultar/restaurar ofertas en Room v6; similares por categoría y distrito; búsqueda guardada reutilizando avisos de primer plano. |
| 10.3 | Nuevo durante 48 horas; Urgente declarado por quien publica, sin prioridad artificial en resultados. Crear, editar, duplicar, REST y cache coherentes. |
| 10.4 | Mediana y rango de al menos cinco ofertas vigentes comparables por categoría y unidad. Solo muestra de la app, sin simular estadísticas del mercado. |
| 10.5 | Capacitación oficial para reforzar habilidades; CUL opcional privado con selección, vista previa, consentimiento, consulta y eliminación. No se comparte ni afecta evaluaciones. |
| 10.6 | Inclusión declarada al publicar/editar, indicación en tarjetas y detalle, filtro conservado en búsquedas y avisos. Sin pedir datos médicos ni afirmar accesibilidad certificada. |

Archivos principales: repositorios `AccountDeletionRepository`, `NotificationHistoryRepository`, `CompanyReviewsRepository` y `PrivateCulRepository`; pantallas/ViewModels asociados; `SavedDatabase`/`SavedCareerData`/`SavedRepository`; modelos y formularios de oportunidades; funciones Edge; reglas e índices. El detalle por paso permanece en `docs/TAREAS.md`.

## Servicios activados

- Reglas e índices Firestore: publicados; Firebase confirmó compilación correcta.
- Edge Functions `auth-check`, `notify-event`, `delete-account` y `moderation`: desplegadas con identidad Firebase dedicada; sin claves secretas en Android.
- Panel de moderación: `https://tuempuje-dev-e1835b.web.app/moderacion/`. Niega acceso sin registro de equipo aunque haya sesión válida.
- Buckets privados `application-cvs`, `profile-photos` y `career-certificates`; límite por tipo y políticas por UID. Bloqueos restrictivos durante eliminación.
- Compatibilidad de los cinco publicadores históricos aplicada. No se modificaron sus ofertas ni se les concedió insignia de empresa verificada.
- Sin habilitar facturación, Functions Firebase, Maps SDK ni pagos. Sin push ni merge a main.

## Qué no puede declararse completado todavía

1. **Resumen IA de candidatos (8.3):** código, UI, contrato y tipos preparados; falta configurar clave/modelo de Gemini del servidor. No está operativo. La IA personal existente sigue usando Firebase AI Logic.
2. **Responsable de moderación (9.5):** debe definirlo el usuario. El script `tools/grant-moderator.cjs` permite autorizar una cuenta concreta; no se eligió ninguna por suposición.
3. **Proveedor anónimo (3.3):** código preparado; la lectura administrativa de configuración devolvió 403. Su activación real sigue sin confirmarse. No se cambió facturación ni otro proveedor.
4. **Comprobación integral:** no se ejecutaron recorridos en teléfonos, entrega push, eliminación de una cuenta completa, migración Room física ni pruebas con tres cuentas para los nuevos archivos. No afirmar ausencia de huérfanos o acceso cruzado comprobado.
5. **Evaluación de IA:** pendientes los conjuntos de 20 CV, 30 ofertas y 40 comparaciones del maestro. Validar citas no demuestra por sí solo exactitud semántica ni ausencia total de datos sensibles.
6. **Fase 0 externa:** GitHub/CI/merge y mediciones de dispositivo siguen fuera de lo realizado, conforme a la prohibición de push/merge y la ausencia de mediciones físicas.

Una interrupción prolongada de eliminación después de borrar la identidad y de vencer el JWT puede requerir reanudación administrativa. El proceso conserva checkpoints y la marca técnica; no se oculta ese límite.

## Comprobaciones realizadas

- Compilación `compileDemoKotlin`: correcta tras cada paso; última ejecución de cierre 50 segundos.
- Tipos Deno: correctos para los cinco endpoints preparados.
- Sintaxis Node: correcta para contrato REST, panel y herramientas.
- Carga de reglas en emulador y compilación en el despliegue: correctas.
- Configuración SQL: CUL privado confirmado por consulta; políticas restrictivas y por dueño presentes. Supabase Security Advisor: sin hallazgos en nivel warning/error.
- Casos de reglas añadidos al modificar permisos. Baterías unitarias, funcionales y de regresión omitidas por instrucción expresa del usuario; las comprobaciones anteriores no las sustituyen.

## Próximo turno

Esperar las indicaciones del usuario para la fase 11. Mantener Editorial, Impulso y Pasaporte, sus paletas y el Empu actual. No entregar una nueva APK ni iniciar cambios de mascota por iniciativa propia antes de esa indicación.

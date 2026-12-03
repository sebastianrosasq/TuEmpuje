# Estado de tareas

## Paso 11.1 — Canal Rive e identidad corregida (reanudado)

2 de diciembre de 2026, rama `codex/11.1`. Nuevo proyecto `assets/empu-rive-fiel/`, independiente del vector rechazado. Arte por piezas generado con image_gen a partir de las referencias aprobadas: cuerpo/gorra/extremidades, tres paletas y ocho prendas. Rostro vectorial articulado, seis animaciones nativas y contrato de expresión. Fuente y prompts en su README. Quiver devolvió 403 y confirmó cero cobro; la alternativa conserva volumen mediante texturas. Exportación local Rive correcta con pantalla de marca del plan gratuito, sin compras ni publicación web.

Android usa runtime 11.17.0, worker/archivo compartidos y fallback estático del diseño escalonado. Se retiró la llamada al personaje humano. Morfología facial se interpola hacia controles del rig, sin recomposición por cuadro de ese proceso. Director pausa al salir de primer plano, limita toque a 1,5 s y limita sugerencias/cameos a tres por sesión con 60 s entre apariciones; paseo de estado vacío dura menos de 4 s. Brillos leídos dentro de Canvas y reducidos a seis. No se tocaron servicios ni reglas.

Verificación: Rive `verify` e `inspect` sin problemas; renders locales de base y chaleco inspeccionados. `compileDemoKotlin` correcto (2 min 32 s y, tras cancelaciones/mirada, 39 s). JDK usado: `C:/Users/basti/.jdks/jbr-21.0.11`; el JBR de Android Studio es Java 25 y no sirve para este Gradle. Baterías omitidas por petición del usuario. Sin dispositivo conectado, sin métricas Layout Inspector/frames, sin APK entregada. Riesgos: driver/TextureView y transición compartida necesitan revisión física; bordes y proporciones de prendas requieren revisión ampliada. Las 32 acciones no están completas; quedan props, más actuaciones contextuales y exportación PNG transparente. No declarar fase 11 cerrada.

## Paso 9.3 — Sin consultas periódicas N+1

Implementado en `codex/9.3`: NotificationScheduler cancela el trabajo periódico anterior y conserva un worker compatible que finaliza sin consultar la red. Se retiraron lecturas de todas las postulaciones/ofertas/mensajes y frecuencia engañosa de 30/60 minutos en Ajustes. WorkManager permanece para eventos pendientes, registro de token, avisos recibidos y recordatorios locales, cada uno con finalidad acotada.

Búsquedas guardadas reutilizan el feed que Explorar ya observó; comparan IDs localmente y avisan solo de nuevas coincidencias tras la primera referencia. No agregan consultas ni prometen búsqueda remota con la app cerrada. Ajustes explica esa diferencia.

Compilación demo correcta, diff sin errores de espacios e inspección estática confirma que el antiguo worker ya no usa collectionGroup/Source.SERVER. Sin baterías ni mediciones de consumo/dispositivo. Registro de reglas y comprobación real push siguen pendientes. Siguiente: 9.4, eliminación automática reanudable.

## Paso 9.2 — Eventos verificados y notificaciones FCM

Integrado en `codex/9.2`: token privado por dispositivo, preferencias por tipo, servicio FirebaseMessaging y avisos de datos sin contenido personal. El cliente comprueba destinatario/cuenta y deduplica; cola WorkManager persistente reintenta sin invalidar la acción principal. Envíos de mensajes/postulaciones/estados/entrevistas programan eventos; servidor consulta los registros reales, permisos/bloqueos y marcas de tiempo antes de enviar FCM. IDs deterministas, leases, cuota y registro de historial preparan 9.6. La primera respuesta empresarial se deriva de un mensaje confirmado, no del reloj del cliente.

Tras el nuevo login, Google concedió los diez permisos inspeccionados. Se creó identidad dedicada y rol acotado; credenciales solo en archivo ignorado y secretos Supabase. La CLI exigió confirmación explícita para modificar el proyecto; el usuario aprobó secretos y auth-check/notify-event. Ambos endpoints se desplegaron. Primer despliegue falló por resolución de import jose; se fijó el import npm con versión y el despliegue terminó correctamente. Sin facturación ni borrado de datos.

Deno check y compilación demo correctos; carga local de reglas correcta y casos de dispositivos añadidos, batería omitida por instrucción del usuario. Reglas nuevas aún sin desplegar; no se comprobaron tokens reales, entrega <10 s, revocación ni preferencias entre teléfonos. FCM no garantiza entrega inmediata; cola y deduplicación atenúan reintentos, no acreditan exactamente una entrega. 8.3 sigue preparado sin clave/modelo Gemini de servidor ni despliegue. Siguiente: 9.3, retirar consultas periódicas N+1.

## Paso 8.3 — Resumen de candidatos en servidor

Preparado en `codex/8.3`: endpoint con propiedad comprobada antes/después de procesar, hasta diez candidaturas activas y ocho criterios confirmados; solo textos profesionales compartidos en la postulación, sin abrir perfil privado, notas ni PDF. Alias para el modelo, filtrado de datos personales detectables, citas completas contra fuentes, formato uniforme y sin puntajes/orden/selección automática. Cuota transaccional de diez solicitudes por día UTC y auditoría sin textos del CV. La UI selecciona candidatos y pide consentimiento; conserva revisión manual si el servicio no está disponible.

Las citas válidas no garantizan interpretación semántica correcta y los filtros no aseguran detectar todo dato sensible en texto libre. Retención expiresAt preparada, TTL no activado. No se afirma evaluación con candidatos reales ni cero sesgo.

Deno check y compilación demo correctos; sin baterías por instrucción del usuario. CLI Supabase autenticada y proyecto configurado accesible (conector vinculado a otra sesión sin proyectos). Preparar la identidad de Google devolvió 403; aún no hay secretos/servicio desplegado. Se investiga permiso específico, sin imprimir credenciales ni activar facturación. Resumen necesita además GEMINI_API_KEY y GEMINI_MODEL en servidor; no se trasladan claves desde Android. Siguiente: 9.2, eventos y FCM.

## Dependencia 9.1 — Base de servidor para 8.3

Preparada localmente en `codex/9.1`: verificación RS256 de Firebase con proyecto/emisor/tiempos, revocación y cuenta deshabilitada, correo y bloqueo de eliminación. Cliente REST Google con hosts permitidos, cuerpo limitado, esperas y errores sin secretos. Endpoint auth-check expone solo la identidad de la propia sesión. Script administrativo en vista previa propone identidad/rol dedicado; no se ejecutó --apply ni se cambió IAM o facturación.

Deno check y compilación demo correctos en la continuación anterior. Acceso de lectura al proyecto Firebase comprobado entonces; conector Supabase actual devuelve cero proyectos y la CLI no confirmó referencia accesible. Cambiar la cuenta de Codex no acredita acceso administrativo a Supabase. No se subieron secretos ni se desplegó. Siguiente: implementar 8.3, conservar cierre operativo pendiente de accesos.

## Paso 8.2 — Notas privadas, plantillas y estadísticas

Implementado localmente en `codex/8.2`: notas internas por candidatura en notes/current, con repositorio/ViewModel/StateFlow, guardado explícito, control de versión y recuperación de conflictos sin pisar cambios de otro dispositivo. Solo se observan mientras la tarjeta está abierta; no se envían a Empu. Las reglas deniegan lectura/escritura a postulante y terceros.

Cuatro plantillas fijas abren un borrador en la conversación y nunca envían solas. Si ya hay texto se pide reemplazarlo o conservarlo; se evita volver a aplicar la plantilla al recrear pantalla. Las plantillas no cambian etapas.

Estadísticas calculadas desde registros: postulaciones, candidaturas abiertas y mediana hasta primer mensaje de empresa cuando hay marcas fiables. Sin esas fechas se muestra un guion, sin fabricar un tiempo. La escritura confiable de firstEmployerReplyAt corresponde a los eventos de servidor de fase 9; hasta activarlos esa métrica puede quedar vacía. El reenvío tras retiro limpia metadatos de respuesta anteriores.

Compilación demo correcta incluyendo control de suscripciones; carga local de reglas y sintaxis Node correctas; casos de privacidad añadidos sin ejecutar batería. Notas/plantillas/rutas y conflictos entre dispositivos pendientes de prueba real; reglas no desplegadas. Siguiente: 8.3, resumen de candidatos en servidor; requiere preparar la base 9.1 como dependencia permitida por el propio plan.

## Paso 8.1 — Pipeline de candidatos con etapas coherentes

Implementado localmente en `codex/8.1`: pestañas con conteos para nuevas, revisión, preselección, entrevista, selección, finalizadas e historial cerrado. El menú «Cambiar etapa» evita acumular botones; rechazo conserva confirmación. Preselección es un estado distinto de revisión y no ocupa una vacante. Se actualizaron mensajes, CV, retiro, agenda, Actividad y seguimiento local para no romper esos recorridos. Solo se ofrecen transiciones válidas desde etapas activas; los cierres conservan historial.

Cambiar desde entrevista a otra etapa cancela su propuesta activa en la misma transacción. Seleccionar cancela una invitación aún no aceptada; una entrevista aceptada conserva su agenda. La UI aclara que el calendario externo guarda una copia y no sincroniza cambios.

Se encontró y corrigió un fallo previo: selectCandidate incrementaba selectedCount sin lastSelectedApplicantId, requerido por las reglas; ahora ambos se escriben con la selección en la misma transacción.

Compilación demo correcta incluyendo menú y corrección de selección; carga local de reglas correcta. Casos de transiciones añadidos sin ejecutar batería. No se verificaron movimientos reales entre dos cuentas ni calendarios. Siguiente: 8.2, notas privadas, plantillas y estadísticas.

## Paso 7.6 — Agenda de entrevistas dentro de la conversación

Implementado localmente en `codex/7.6`: propuestas con fecha/hora de Perú, duración, lugar o enlace HTTPS; aceptación o solicitud de otro horario por la persona postulante. Nuevo horario sustituye la propuesta anterior y exige nueva aceptación, conservando historial. Invitación/respuesta y mensaje asociado se escriben en la misma transacción con IDs estables. Calendario se abre mediante ACTION_INSERT tras aceptación, sin permisos de lectura/escritura ni creación silenciosa.

InterviewsRepository/InterviewViewModel separan datos y StateFlow de la pantalla. Reglas restringen a participantes, bloqueo, oferta disponible, estados válidos, autor de propuesta/respuesta y enlace entre agenda y postulación; terceros no leen. Cierre y retiro impiden responder propuestas anteriores. El recordatorio local incorpora el último cambio observado, incluida una nueva propuesta de entrevista.

Se corrigió el manejo de TimeoutCancellationException en requisitos, evaluación y candidatura: un límite de espera ya no deja un indicador activo indefinidamente. Transacciones/envíos tienen espera acotada y mensajes que piden revisar el estado antes de reintentar, sin atribuir cancelación a una escritura remota incierta.

Compilación demo y carga de reglas local correctas. Casos de agenda y permisos añadidos sin ejecutar batería. El aviso final de sustitución y bloqueo del botón mientras carga se incluyen en la próxima compilación. Sin despliegue ni prueba de agenda/calendario entre teléfonos. Faltan validación física y mediciones de calidad de IA de pasos anteriores; no se declaran logradas por compilar. Siguiente: fase 8, pipeline de candidatos.

## Paso 7.5 — Vista, entrevista y seguimiento local

Implementado localmente en `codex/7.5`: tarjetas de candidatos se abren individualmente y registran viewedAt una sola vez mediante transacción; cargar la lista no marca a todas las personas como vistas. Actividad distingue «Vista por quien publica» de revisión/decisión. Nuevo estado entrevista actualizado en dominio, selección/rechazo/retiro, mensajes y acceso al CV para que no corte el recorrido. La primera lectura es inmutable; reenvío tras retiro reinicia el rastro de la nueva postulación.

Recordatorio WorkManager de una sola vez a siete días sin cambios observados localmente. Cancela/reemplaza al observar estado/lectura distintos, fin del recorrido o cambio de cuenta; respeta preferencias y permiso. No consulta colecciones ni afirma que la empresa no haya respondido: pide revisar Actividad/mensajes. La precisión con la app cerrada depende de los eventos push de fase 9; no se presenta como envío inmediato ni comprobación remota al ejecutar.

Compilación demo correcta; arranque/carga local de reglas correcto; se añadieron casos de lectura/entrevista/retiro sin ejecutar la batería. No hubo prueba física de siete días, notificación real ni transición entre dos cuentas. Agenda con fecha y aceptación sigue en 7.6. Siguiente paso: 7.6.

## Paso 7.4 — Pendientes visibles antes de enviar

Implementado localmente en `codex/7.4`: ApplyViewModel enumera comprobación de cuenta/correo, datos mínimos, CV solicitado, preguntas obligatorias, disponibilidad y autorización final. Al pulsar un pendiente o intentar enviar lleva al paso correspondiente y acerca el campo/casilla a la vista. Cuenta se puede volver a comprobar ante error de conexión; no se envía mientras está pendiente.

Quien publica decide expresamente si solicita CV en PDF; no se infiere desde frases ambiguas. Por defecto sigue opcional. Campo conservado en modelo, DTO, caché y duplicación; oferta antigua conserva el comportamiento. El atajo se oculta si se exige archivo. Reglas/servidor validan el requisito y las reglas exigen que el archivo privado exista en el lote antes de afirmar adjunto. Se actualizó el caso antiguo que permitía marcar un CV inexistente. La nueva postulación después de retiro también exige correo verificado.

Compilación demo correcta tras navegación y validaciones; sintaxis Node y carga local de reglas correctas antes del último endurecimiento de correo (siguiente carga lo incluirá). Casos de reglas añadidos/actualizados, batería omitida. Sin despliegue, envío real ni revisión TalkBack. No se afirma que una prueba local de sintaxis valide permisos reales de Supabase. Siguiente paso: 7.5, vista/entrevista y recordatorio.

## Paso 7.3 — Postulación rápida con revisión explícita

Implementado localmente en `codex/7.3`: perfil mínimo completo (incluye contacto válido por profileReady y distrito) y oferta sin preguntas permiten abrir directamente la revisión final. El botón «Confirmar disponibilidad y enviar» expresa las dos confirmaciones; no envía al abrir ni adjunta un archivo elegido implícitamente. Se muestra horario, ubicación, pago, jornada y formación antes de confirmar. «Añadir CV o presentación» vuelve al recorrido normal. No exige experiencia previa ni estudios para acceder al atajo.

Compilación demo correcta y diff sin errores de espacios. No se tocaron reglas ni se ejecutaron baterías de pruebas. El envío real sigue pendiente de desplegar reglas/comprobar servicios. Siguiente: 7.4, pendientes, CV obligatorio explícito y navegación al dato faltante.

## Paso 7.2 — Postulación guiada y candidatura revisada

Implementado localmente en `codex/7.2`: ApplyViewModel/StateFlow y recorrido de seis pasos sustituyen el diálogo largo. Incluye encaje, biblioteca de CV o PDF del dispositivo con límite por cuenta/vista previa, propuesta por sección con aceptar/rechazar y copia PDF separada, presentación editable, preguntas, disponibilidad y revisión de lo que verá la empresa. Lectura/generación de PDF y envío están en repositorios; la pantalla observa y emite eventos. El envío no requiere IA. Cerrar con datos pide confirmación y libera bytes; los CV originales permanecen. No se incorpora aún un borrador persistente de toda la candidatura ante muerte del proceso.

La adaptación usa fragmentos literales orientados a los requisitos y conserva oraciones/líneas completas para no extraer afirmaciones positivas de frases negativas. La presentación usa evidencias seleccionadas y texto de introducción fijo, sin reformulación semántica libre. Caché de fragmentos por usuario/fuente/objetivo evita repetir llamadas iguales. Se revisa cada resultado.

La candidatura guarda presentación, confirmaciones y condiciones revisadas junto a la postulación. Reglas y servidor contrastan esas condiciones al escribir, impidiendo enviar una revisión antigua si cambian; el perfil se vuelve a contrastar. ID de envío permite reconocer un reintento ya guardado. Empresa ve presentación y respuestas, sin acceso al perfil privado completo. Los campos nuevos permanecen inmutables salvo una nueva postulación tras retiro permitido.

Compilación demo correcta al cerrar; sintaxis Node y arranque/carga de reglas local correctos; ningún archivo de UI supera 500 líneas. Casos de reglas añadidos, sin ejecutar baterías por instrucción del usuario. No hubo despliegue, llamadas reales a IA, envío entre cuentas ni medición de tres minutos. No se acredita atomicidad entre Storage y Firestore; se conservan las compensaciones existentes de CV y el pendiente de cierre operativo. Siguiente: 7.3, atajo de postulación rápida; 7.4 completará pendientes y documentos exigidos.

## Paso 7.1 — Evaluación por requisito con evidencia

Implementado localmente en `codex/7.1`: se retira el cálculo del porcentaje opaco y su presentación. Evaluación tipada por requisito confirmado; coincidencia literal de habilidades por reglas y relación opcional de evidencias con Empu, consentimiento, JSON estructurado, validación de citas/IDs, reintento de JSON y caché por UID/entrada. Los resultados incluyen procedencia y no se comparten con la empresa. Ante error se conservan criterios y recorrido manual. Fuentes revisadas acotadas a 48 fragmentos completos con aviso.

La ausencia de respaldo queda «no indicado». Se descartan propuestas con citas desconocidas o inválidas y no se acepta una incompatibilidad inferida por IA. Condiciones de ubicación, disponibilidad, formación y meses se muestran explícitas; el perfil anterior aún carece de valores estructurados comparables para algunas, por lo que no se inventa una equivalencia ni se considera otro distrito una incompatibilidad. Esa comparación debe completarse con las confirmaciones de la candidatura. El origen de una experiencia con cierre confirmado no certifica todos los detalles declarados.

La primera compilación detectó imports ambiguos de alias heredados; se corrigieron y `compileDemoKotlin` pasó. Los dos ajustes finales de textos se incluyen en la próxima compilación. Se actualizó el caso existente que dependía del porcentaje, sin ejecutar pruebas por instrucción del usuario. No se evaluaron 40 pares ni se acreditó precisión/latencia. Requiere revisión real con Gemini/dispositivo y despliegue de reglas previas. Siguiente paso: 7.2, postulación guiada e integración de evaluación/confirmaciones.

## Paso 6.3 — Duplicación segura y plantillas por categoría

Implementado localmente en `codex/6.3`: detalle propio abre un borrador nuevo para duplicar; conserva tareas, requisitos, modalidad, ubicación, condiciones y vacantes. Solo copia pago si cantidad/unidad son inequívocas; exige volver a indicar fecha/horario y genera nueva vigencia. Las preguntas llevan IDs nuevos. No copia postulaciones, conversaciones, estado ni aprobaciones. La revisión y publicación siguen siendo explícitas.

Se ampliaron las plantillas existentes hasta cubrir las once categorías, sin introducir pagos ni horarios inventados. Las preguntas del borrador se conservan mediante SavedStateHandle ante recreación del proceso. Publicación continúa usando el perfil y permisos de la cuenta actual.

Compilación demo correcta y diff sin errores de espacios. No se tocaron reglas. Recorrido físico y comprobación con dos cuentas pendientes, sin atribuirlos a la compilación. Fase 6 implementada localmente; la activación de reglas y comprobación real de IA permanecen pendientes. Siguiente paso: 7.1, evaluación por requisito sin porcentaje opaco.

## Paso 6.2 — Preguntas de filtro y respuestas trazables

Implementado localmente en `codex/6.2`: hasta tres preguntas de sí/no, número o texto, obligatorias u opcionales, con condiciones de filtro. La empresa define la respuesta necesaria o el mínimo numérico; texto libre requiere revisión humana. Formulario con plantilla de disponibilidad y edición/quitar; respuestas en la postulación, copia inmutable de las preguntas, vista de candidato y filtro «Revisar condiciones». Ninguna respuesta provoca rechazo automático ni borrado.

Modelo puro, ViewModels de formulario, Firestore, DTO/API REST y metadatos de favoritos preservan preguntas. Las reglas contrastan la copia con la oferta, orden/IDs, cantidad y tipo; impiden editar respuestas después del envío. Las preguntas se fijan al publicar y se conservan al editar ofertas antiguas. También se normalizaron a UTF-8 algunos textos nuevos del paso anterior que estaban codificados en Windows-1252.

Compilación demo correcta tras integrar caché y vista de empresa; sintaxis Node correcta y arranque/carga de reglas local correcto. Casos de reglas añadidos, batería omitida por instrucción del usuario. Sin despliegue ni prueba real con dos cuentas. Las respuestas de texto marcadas como condición se separan para revisión, no se interpretan automáticamente. Siguiente paso: 6.3, duplicar y plantillas.

## Paso 6.1 — Requisitos confirmados para publicar

Implementado localmente en `codex/6.1`: Empu propone hasta ocho criterios con categoría, obligatoriedad y cita literal validada. RequirementsViewModel mantiene StateFlow, cancelación y revisión manual; cada criterio requiere confirmación o descarte y los cambios de fuente invalidan las confirmaciones. Publicar guarda oferta y criterios en un lote; detalle muestra los criterios confirmados. Sin IA sigue disponible la captura manual. No se transforma una tarea prevista en experiencia previa obligatoria.

Dominio, escritura directa y DTO/API REST preparados conservan el contrato. Las reglas requieren propietario, correo verificado y actualización del padre en la misma operación; permiten crear padre e hijos juntos con getAfter. Cambiar tareas/requisitos/experiencia en una oferta existente retira sus criterios derivados para no comparar datos obsoletos; se avisa al editar. Conflictos por edición simultánea requieren recarga.

Compilación `compileDemoKotlin` correcta, incluidas las últimas correcciones de portafolio del paso 5.6. Sintaxis Node y arranque/carga local de reglas correctos; se añadieron casos de permisos sin ejecutar la batería, conforme a la instrucción del usuario. No se desplegaron reglas ni API. Clasificación de 30 ofertas y meta del 85 %, respuesta real de Gemini y revisión visual en teléfono pendientes; no se acreditan por compilar. Siguiente paso: 6.2, preguntas de filtro.

## Paso 5.6 — Versiones de CV y perfil profesional

Implementado localmente en `codex/5.6`: biblioteca de hasta veinte CV con nombre, crear desde base/perfil o vacío, renombrar, borrar y editar/exportar cada versión. Las claves de versiones son distintas de las ofertas y del CV base; borrado de cuenta limpia también nombres y referencias. ResumeLibraryViewModel y repositorio gestionan IO/estado, sin consultas desde la pantalla.

Idiomas con nivel declarado, certificaciones con institución/año/enlace y enlaces profesionales se guardan en un documento privado separado mediante transacciones. Formularios permiten editar/quitar, conservan datos ante error y validan límites, URLs HTTPS sin credenciales y todos los elementos. El CV ofrece seleccionar qué incorporar; no copia todo automáticamente. Portafolio se conserva por borrador y se usa en vistas previas/PDF.

Foto opcional: cliente de Supabase para bucket privado profile-photos, JPEG recodificado sin metadatos de origen y máximo 500 kB, solo UID autorizado. Se prepara SQL de bucket/políticas separado; no URLs públicas ni secretos en Android. Las rutas de operaciones sin confirmación quedan en una cola local de limpieza; las antiguas se retiran tras sustituirlas cuando se confirma. La eliminación automática de cuenta de fase 9 debe borrar todo el prefijo en este bucket y atender esa cola. La imagen local del CV sigue disponible sin sincronización.

Compilación demo y arranque local de Firestore con las nuevas reglas correctos antes de la corrección final del guardado explícito de portafolio (se compilará con el siguiente paso). No se ejecutaron baterías de pruebas ni hubo despliegue. Bucket/políticas nuevos no activados; foto sincronizada no comprobada de extremo a extremo. Datos de perfil, versiones, exportación y permisos requieren comprobación física. Una operación entre Storage y Firestore no es atómica; las rutas pendientes se conservan para reconciliación, sin afirmar ausencia de huérfanos.

## Paso 5.5 — Revisión útil de calidad del CV

Implementado en `codex/5.5`: inspectResumeQuality detecta secciones vacías, experiencias estructuradas sin resultados, estados de estudios desconocidos, posibles duplicados y PDF de más de dos páginas. El número de páginas se lee del PDF guardado solo si corresponde al borrador actual; no se infiere a partir de una captura.

ResumeQualityViewModel observa datos privados con Flow y mantiene usable la revisión local si no están disponibles. La acción opcional de IA organiza experiencia en puntos mediante fragmentos literales validados contra la fuente minimizada. Tiene consentimiento específico, revisión de propuesta y aceptación; rechaza aplicar una respuesta si el texto cambió mientras se analizaba. No añade logros ni modifica el borrador automáticamente. Esta operación conservadora organiza/abrevia, no promete una reescritura semántica verificada.

Compilación demo correcta. Sin baterías de pruebas ni mediciones de calidad con CV reales por instrucción del usuario. Pendientes: revisión en dispositivo con PDF multipágina y respuesta real de Gemini. El diagnóstico no puntúa a la persona ni certifica capacidades.

## Paso 5.4 — Bitácora como experiencia útil

Implementado en `codex/5.4`: estructuraJournalEntry reutiliza extracción con citas para proponer una experiencia con origen JOURNAL y referencia al registro. La conversión tiene un StateFlow propio (JournalExperienceViewModel), separado del CRUD y borrador de JournalViewModel. Muestra la propuesta, corrección y confirmación antes de guardar y abrir el CV. Hay opción inmediata «Usar mis textos sin IA» y respaldo manual al fallar el servicio.

Trabajos completados/confirmados generan una propuesta CONFIRMED con título y organización del registro, sin copiar tareas previstas como hechos ejecutados. Las reglas contrastan estado completado y workerConfirmedAt al guardar. Se conservan periodos libres en el texto del CV sin inventar un mes estructurado. Habilidades y aprendizaje del registro permanecen en la bitácora y el texto del CV; no se convierten automáticamente en acreditaciones.

Compilación demo correcta tras resolver una ambigüedad de imports entre el alias de datos y el modelo Opportunity. Sin baterías de pruebas ni comprobación del objetivo de dos minutos. Requiere despliegue de reglas para persistir; Gemini/dispositivo pendientes de revisión real. No se atribuye confirmación empresarial a cada detalle declarado por la persona.

## Paso 5.3 — Revisión y aceptación individual del CV

Implementado en `codex/5.3`: ResumePdfImportPanel y ResumeImportViewModel sustituyen el envío directo del PDF con texto. Primero se extrae localmente, se muestra el texto minimizado editable y se exige consentimiento. El análisis produce tarjetas con cita, aceptar/corregir/descartar y guardado individual con evidencias en transacción. Las correcciones se marcan DECLARED; no se presentan como extracción literal. Nada no aceptado pasa al perfil.

Solo en documentos sin texto suficiente se ofrece enviar el PDF completo con consentimiento adicional explícito. El resultado queda como borrador no verificado, sin incorporación automática al perfil estructurado. Las solicitudes se cancelan al salir; una escritura ya aceptada puede completarse. URI de importación y página se conservan al recrear pantalla.

Los datos aceptados pueden usarse en el CV. Para compatibilidad con la postulación existente se rellenan únicamente campos antiguos vacíos, sin sobrescribir el texto previo. Los límites del borrador pueden abreviar contenido y se avisa; la información completa permanece estructurada. IDs se derivan de fuente/tipo/identidad para no depender del orden de claves JSON.

Compilación demo correcta incluyendo los cambios finales de 5.2; ningún archivo de UI supera 500 líneas. Sin baterías de pruebas por instrucción del usuario. Pendientes: lectura de CV reales variados, permisos de proveedor de archivos, acceso real a Gemini y guardado Firestore con las nuevas reglas desplegadas. No se acreditan precisión o tiempos de las metas del plan.

## Paso 5.2 — Propuestas de perfil con citas

Preparado en `codex/5.2`: EmpuAssistant incorpora ProfileExtractionGateway mediante FirebaseProfileExtractor. Extrae experiencias, formación y habilidades con esquema JSON, 8.192 tokens de salida, un reintento solo ante respuesta no interpretable y caché en memoria por UID/hash. IDs deterministas evitan duplicados al repetir el mismo texto. Ninguna propuesta se guarda automáticamente.

Cada cita se verifica contra el texto minimizado normalizado. Además, los campos cualitativos deben ser fragmentos presentes en esa cita: una cita verdadera no justifica un cargo inventado. Los datos no respaldados se descartan y cuentan para informar. Fechas solo con mes y año verificables; estado de estudios ausente queda Sin indicar. No se completa educación ni experiencia por inferencia.

Compilación demo correcta antes del ajuste de IDs deterministas, que se compila junto a la integración 5.3. No se evaluaron 20 CV ni se acreditan las metas de precisión/latencia del plan. Falta revisión por elemento e integración de pantalla en 5.3; el flujo antiguo todavía no se declara sustituido. Sin baterías de pruebas por instrucción del usuario.

## Paso 5.1 — Extracción local y minimización

Preparado en `codex/5.1`: ResumeTextExtractor usa PDFBox Android en IO, serializa lectura, respeta el límite de 4 MB y añade límites de 20 páginas y 60.000 caracteres sin truncar silenciosamente. Comprueba cancelación durante extracción y cierra documento/temporales. ResumePrivacy filtra patrones de correo, celular, DNI, domicilio y datos conocidos, devolviendo texto, páginas, número de sustituciones y hash. Reconoce ausencia de texto para solicitar consentimiento separado en PDF escaneado.

Compilación demo correcta. AAR descargado: 3.254.019 bytes; esto no mide el incremento final de APK, que depende de R8 y recursos. Referencia: https://github.com/TomRoush/PdfBox-Android. No se añadieron motores OCR ni bibliotecas de imágenes opcionales.

Integración de la previsualización/consentimiento en pantalla pendiente de 5.3: en este commit solo se prepara el extractor y no se afirma que el flujo antiguo haya dejado de enviar PDF. Los patrones no garantizan eliminar cualquier dato personal; el texto debe revisarse antes de transmitir. Sin pruebas de documentos ni mediciones en teléfono por instrucción del usuario.

## Paso 4.4 — Condiciones y vigencia de oportunidades

Implementado en `codex/4.4`: vinculación, jornada, educación mínima y meses de experiencia en modelo, publicación, edición, detalle, Firestore y DTO/servicio REST. Las opciones permiten «Por coordinar», sin inventar condiciones. Validación de categorías, meses y contradicción con «sin experiencia». La vigencia inicial es de 30 días si no se indica fecha, editable para renovar; las vencidas se excluyen de Explorar y alertas, conservándose en Actividad.

Explorar filtra los campos nuevos. Se guardan y restauran también en búsquedas y se respetan en avisos. Room v5 añade metadatos de condiciones, fechas y estado a los favoritos sin borrar los anteriores. Se mantiene la advertencia de disponibilidad no confirmada en copias locales. La confirmación de publicación explica la revisión inicial.

Compilación demo correcta, incluido el ajuste final de metadatos locales. Arranque del emulador Firestore y carga local de reglas correctos, sin errores de compilación en el log; no se ejecutó ninguna batería de pruebas ni se desplegó. Casos de reglas sobre límites/tipos/contradicción añadidos. Migración Room y filtros en teléfono pendientes. La clasificación de vinculación es declarada y no certifica un contrato.

## Paso 4.3 — Compatibilidad del perfil anterior

Implementado en `codex/4.3`: al abrir el perfil, CareerProfileViewModel inicia una migración idempotente y observa el perfil estructurado. Si no había experiencias, el texto antiguo se conserva como bloque DECLARED, dividido sin recorte en tareas, con fuente y hash. Los textos originales no se modifican. Marcador y documentos se escriben en transacción; no se reimporta al reabrir.

La sección privada muestra procedencia y experiencias, inicialmente hasta tres para no llenar el perfil; permite expandir. Ante error se conserva el perfil anterior y hay reintento. Compilación demo correcta. Casos de marcador/permiso añadidos, sin ejecutar baterías por petición del usuario. Migración de cuenta antigua en servicio pendiente de despliegue y comprobación. Una carrera concurrente con una alta desde otro cliente podría conservar también el bloque heredado; IDs estables impiden duplicarlo por reintentos.

Revisión adicional: se encontró una guarda heredada en EditOpportunityScreen que impedía entrar a editar una oferta review pese a mostrar el botón. Se ajustó al nuevo estado de 3.6; se compilará con el siguiente paso.

## Paso 4.2 — Modelos y repositorio estructurados

Implementado en `codex/4.2`: entidades de dominio Experience, Education, Skill, Evidence y Requirement; CareerRepository y adaptador Firebase con observación Flow, cancelación de escuchas, transacciones y marcas de tiempo. Una aceptación puede guardar entidad y evidencias juntas. Las fechas desconocidas permanecen vacías.

Las reglas limitan todos los elementos de las listas (hasta ocho), comprueban referencias a evidencias, preservan createdAt y restringen datos personales al dueño. El origen CONFIRMED exige trabajo completado y workerConfirmedAt; una evidencia de confirmación usa el título real del trabajo y una referencia usa el texto real. Los requisitos solo los guarda el autor tras confirmar. Casos de permisos/procedencia añadidos.

Compilación demo correcta, sin ejecución de baterías por instrucción del usuario ni despliegue de reglas. La lectura por la empresa todavía no se abre: la instantánea explícitamente compartida se implementa en la postulación de la fase 7; no se concede acceso al perfil privado completo. La procedencia CV no certifica hechos, y la validación de citas pertenece a fase 5.

## Paso 4.1 — Propuesta de datos

Registrado en `docs/24-modelo-estructurado-ia.md`, rama `codex/4.1`, antes de programar los modelos. Define Experience, Education, Skill, Evidence y Requirement, límites, origen, confirmación comprobable y separación entre perfil privado e instantánea compartida. Se continúa bajo la instrucción posterior de ejecutar el maestro sin autorizaciones entre pasos; no se atribuye una aprobación humana específica del esquema. Paso documental: sin nueva compilación ni pruebas; la última compilación de código terminó correctamente en 3.6.

## Paso 3.6 — Revisión de primeras ofertas

Implementado en `codex/3.6`: cuentas sin publisherTrust aprobado crean ofertas con status review. Solo su autor las ve, edita o retira; la UI distingue revisión de retirada y no anuncia publicación inmediata. La aprobación administrativa publica en transacción, concede confianza para publicaciones siguientes y registra auditoría. El rechazo retira. La ruta REST preparada usa el mismo criterio.

Se amplió el panel local con primeras ofertas y sus condiciones. Las reglas bloquean autopublicación y autoconcesión de confianza; caso añadido. El script `infra/functions/bootstrap-publisher-trust.cjs --project ID` inventaría publicadores existentes sin escribir; `--apply` preserva su historial creando solo permisos ausentes, sin sobrescribir decisiones. Debe ejecutarse como parte de la actualización remota antes del despliegue de reglas, para no tratar todos los publicadores anteriores como nuevos.

`compileDemoKotlin` correcto; sintaxis Node comprobada. Sin baterías de pruebas por instrucción del usuario. No se ejecutó el script contra la base ni se desplegaron reglas/funciones. Cola real, operador y revisión entre cuentas pendientes. La fase 3 está implementada localmente; todavía no se declara validada de extremo a extremo ni activada en servicios.

## Paso 3.5 — Verificación de empresas

Implementado en `codex/3.5`: solicitud privada con RUC (formato/dígito verificador) o dominio del correo corporativo verificado. CompanyVerificationViewModel observa StateFlow y envía la solicitud mediante repositorio. El perfil permite solicitar y consultar el estado; la ficha de oferta muestra insignia solo con identidad pública aprobada cuyo nombre coincide con la empresa publicada.

- Colecciones separadas: companyVerificationRequests contiene el dato privado; companyVerifications solo nombre y estado revisados. La app no puede escribir la proyección pública ni aprobar su solicitud. Las reglas restringen solicitante, tipo, longitud, empresa y correo. Casos de privacidad/autoaprobación añadidos.
- Panel administrativo local ampliado con cola de empresas y aprobar/rechazar; decisión y auditoría en transacción. El equipo debe comprobar identidad y representación: un checksum o correo no prueba por sí solo la identidad empresarial. No se ha aprobado ninguna cuenta automáticamente.
- Compilación demo correcta; comprobación de sintaxis Node correcta para panel, servidor y módulo. Sin baterías de pruebas por instrucción del usuario. Reglas sin desplegar, revisión real y distintivo entre cuentas pendientes de comprobación en servicio. El responsable humano de revisión sigue pendiente.

## Paso 3.4 — Registro y perfil mínimo guiados

Implementado en `codex/3.4`: creación inicial con correo/contraseña, verificación y términos antes del perfil; tres pantallas para nombre/celular, distrito/intereses y disponibilidad o empresa. Las contraseñas permanecen solo en memoria. Disponibilidad usa opciones editables; errores visibles junto al paso, botón Atrás y borrador de presentación conservado con rememberSaveable. El ViewModel valida y guarda el perfil completo en una operación.

SaveableStateHolder conserva la navegación del contenido mientras aparece verificación/perfil, para volver al recorrido de la oportunidad. La observación del perfil espera confirmación de servidor, sin avanzar con escrituras pendientes. Compilación demo correcta, incluido el ajuste final de metadatos. No se midió el objetivo de tres minutos ni el retorno físico al detalle; pendiente de teléfono. No se ejecutaron baterías de pruebas.

Se consultó ui-ux-pro-max: las dos búsquedas focalizadas de formularios en el dataset Compose no devolvieron una coincidencia verificable. Se aplicó su guía general de errores claros, avance visible, tamaño de controles y conservación de datos, sin atribuir recomendaciones específicas inexistentes.

## Paso 3.3 — Exploración como visitante

Implementado en `codex/3.3`: inicio de sesión anónima al abrir sin cuenta, feed público sin consultas a perfiles/postulaciones privadas, navegación de visitante y CTA explícita de registro en el detalle. Actividad, mensajes y publicación ofrecen ir a la cuenta. No se programa el worker privado para visitantes.

El registro por correo vincula la credencial al UID anónimo y conserva los guardados. Google vincula cuando la cuenta es nueva y permite iniciar sesión con una existente si la credencial ya está usada. La sesión observa cambios de token y distingue una vinculación con el mismo UID para iniciar el perfil real. Las reglas restringen sesiones anónimas a la lectura de ofertas publicadas.

Compilación demo correcta. Casos de reglas añadidos, no ejecutados por instrucción del usuario. Pendientes de servicio: comprobar/habilitar proveedor anónimo en Firebase y desplegar reglas. Si el proveedor está deshabilitado se conserva el acceso por correo/Google y se informa el error. Iniciar sesión en una cuenta ya existente cambia el UID; sus guardados anteriores no se mezclan automáticamente con los del visitante. Referencia: https://firebase.google.com/docs/auth/android/anonymous-auth.

## Paso 3.2 — Contraseñas y nacionalidad

Implementado en `codex/3.2`: registro y restablecimiento exigen ocho caracteres; el inicio de sesión conserva compatibilidad con contraseñas antiguas de seis o siete. La nacionalidad es opcional al crear y editar el perfil, y las reglas permiten vacío con límite de 80 caracteres y tipo string.

`compileDemoKotlin` correcto. Caso de reglas añadido para vacío, longitud y tipo; no ejecutado por instrucción del usuario. Reglas pendientes de despliegue junto a 3.1. No se modificaron credenciales existentes.

## Paso 3.1 — Correo verificado

Implementado localmente en `codex/3.1`: envío al registrar, pantalla de verificación, reenvío con espera de 60 segundos y comprobación con reload + renovación forzada del token. Una falla al enviar el correo conserva la cuenta creada y permite reenviar. Google usa el indicador real de Firebase; no se supone verificado por el proveedor.

- Bloqueo de publicar/postular en el repositorio antes de elegir REST/Firestore. Las reglas exigen email_verified para crear ofertas y postulaciones; el handler REST preparado también lo comprueba. Se añadieron casos de acceso con correo sin verificar y lectura pública autenticada.
- Compilación `compileDemoKotlin` correcta. Pruebas de reglas añadidas, no ejecutadas por instrucción del usuario. Reglas y función no desplegadas: la protección remota nueva está preparada, no operativa hasta su despliegue. Falta verificar recepción del correo y renovación de sesión en dispositivo.
- Referencia API: https://firebase.google.com/docs/auth/android/manage-users#send_a_user_a_verification_email.

## Paso 2.5 — Ajustes y datos locales separados

Implementado en `codex/2.5`. SettingsRepository usa DataStore Preferences con migración limitada a las claves de apariencia y avisos. SavedRepository gestiona favoritos, búsquedas y notas en Room v4, aislados por cuenta. AppPreferences conserva la API de UI como adaptador y ya no contiene SQL, JSON ni escrituras SharedPreferences.

- Migración Room 3→4 sin borrado de favoritos; importación de búsquedas y notas con conflictos IGNORE y copia histórica conservada. No se reimportan favoritos ya migrados. Cambios de cuenta limpian inmediatamente el estado y cancelan la observación anterior; escrituras y migración se serializan también con el worker.
- ActivityNotifications lee preferencias DataStore y búsquedas Room. El arranque espera la lectura inicial para evitar cambios de tema o repetir la bienvenida. Ajustes muestra errores de persistencia. La limpieza local de cuenta incluye las tres tablas y los respaldos heredados.
- `compileDemoKotlin`: correcto con JDK 21. Un primer intento coincidió con una ampliación del DAO y dejó el generado KSP anterior; la nueva compilación regeneró el DAO y terminó correctamente. Sin nuevas baterías de pruebas por instrucción del usuario; migración sobre instalación existente, cierre abrupto y revisión física quedan pendientes. Sin cambios de reglas ni despliegues.

## Paso 2.4 — Separación de archivos de UI

Implementado en `codex/2.4`, sin rediseño. TuEmpujeApp pasa de más de 2.000 líneas a 366; AccountScreen queda en 355. Explorar, portada, guardados, tarjeta, detalle, candidatos, referencias, publicación, actividad, perfil y formularios de cuenta están en sus carpetas respectivas.

- Se trasladaron las declaraciones completas cambiando solo paquetes, imports y visibilidad private → internal. Comparación automatizada de cada declaración antes/después: cuerpos idénticos, exceptuando esa visibilidad. Se conserva `ui.publisherInitials` para no romper su uso existente.
- Se revisaron todos los archivos `.kt` de UI: ninguno supera 500 líneas. El mayor de los archivos trasladados es PublishScreen, con 403 líneas.
- Compilación demo correcta. La ejecución de pruebas que ya estaba en curso también terminó correctamente. Tras la instrucción posterior del usuario, no se lanzarán más baterías de pruebas; la comprobación física/manual queda a su cargo y se mantiene compilación. Sin cambios de reglas. Riesgo pendiente: revisar en teléfono las rutas completas tras la separación de paquetes.

## Paso 2.3 — Estado único de oportunidades

Implementado en `codex/2.3`: `OpportunityUiState` reúne feed, identidad/perfil, carga, errores, postulaciones, CV compartido, confirmaciones y candidatos/referencias. `snapshotFlow` proyecta los estados existentes y publica un StateFlow de solo lectura, sin reescribir las operaciones del repositorio. La observación es única y ávida durante la vida del ViewModel para actualizar también el cierre de sesión; no hay bucles ni emisiones por frame.

- Explorar y Actividad observan cada una `uiState.collectAsStateWithLifecycle()`. Los ayudantes del próximo impulso reciben el mismo estado, sin leer mapas mutables independientes. Los eventos y comandos conservan sus métodos existentes.
- Se añadió lifecycle-runtime-compose 2.9.0, alineado con la dependencia lifecycle-viewmodel-compose existente. Referencias técnicas: https://developer.android.com/develop/ui/compose/state y https://developer.android.com/develop/ui/compose/side-effects#snapshotFlow.
- Cuatro pruebas del flujo con repositorio/sesión falsos: carga/datos/cache, colecciones anteriores sin mutaciones retroactivas, perfil y postulaciones con limpieza al cerrar sesión, recuperación de error y ausencia de sesión.
- `testDebugUnitTest` y `compileDemoKotlin` en verde con JDK 21. Sin cambios de reglas. Sigue siendo una migración gradual: otros consumidores heredados conservan acceso a los campos actuales hasta su paso correspondiente. Prueba física pendiente de dispositivo.

## Paso 2.2 — InboxViewModel y JournalViewModel

Implementado en `codex/2.2`. Bandeja y Bitácora ya no crean repositorios ni gestionan escuchas y operaciones Firestore desde Composables. Sus fábricas inyectan gateways y adaptadores de lectura/locales; las pantallas observan StateFlow y envían eventos, conservando la disposición y los textos.

- Bandeja combina conversaciones de empresa y postulante, estados de historial y vistas previas. Solo abre escuchas de mensajes y recibos para filas visibles; evita duplicarlas al recomponer. Retira escuchas al salir y descarta callbacks antiguos, incluso si una oferta se quita y vuelve a aparecer.
- Bitácora conserva formulario, ID de entrada y copia original en SavedStateHandle; mantiene confirmación de descarte, límites de campos y habilidades seleccionadas. Crear, editar, borrar, error y reintento quedan en el ViewModel. Un fallo o tiempo agotado no borra el formulario ni crea un ID nuevo al reintentar. El estado «tiene CV» se actualiza al volver a la vista.
- Ocho pruebas de Bandeja y diez de Bitácora con fuentes falsas, incluyendo observación limitada a filas visibles, no leídos, suscripciones antiguas, carga/error, edición y borradores, tiempo agotado, exclusión de guardados simultáneos, eliminación y límite de 50 entradas.
- Verificación: `testDebugUnitTest` y `compileDemoKotlin` correctos con JDK 21. No se tocaron reglas ni infraestructura. Revisión de fuentes confirma que los dos Composables ya no instancian repositorios ni llaman a save/delete/observe. La prueba visual y sincronización real en dos dispositivos sigue pendiente de teléfono.

## Paso 2.1 — ConversationViewModel

Implementado en `codex/2.1`. `ConversationScreen` observa `ConversationUiState` y envía eventos; ya no crea repositorios, abre escuchas, envía mensajes ni reportes directamente. La fábrica inyecta `ConversationGateway`, el almacenamiento de lectura y `SavedStateHandle`. Se conservan textos, acciones y disposición visual.

- Borrador y reporte guardados; bandeja de salida recuperable tras recreación. Reintentos con el mismo ID, protección frente a reintentos simultáneos y reconciliación con mensajes confirmados. El cambio de estado de la oportunidad conserva el borrador.
- Escuchas eliminadas al salir; callbacks de suscripciones antiguas ignorados. Lecturas marcadas desde el ViewModel. Las respuestas pendientes conservan estados individuales al completarse en distinto orden.
- Corregido un fallo existente de seguridad: el callback anterior no distinguía «aún no consultado» de «sin bloqueo» y podía marcar ambas comprobaciones como completas con una sola respuesta. Ahora cada bloqueo conserva un Boolean nullable independiente y sus errores, y el envío exige ambas respuestas válidas. Se reconocen los desbloqueos posteriores sin reiniciar la pantalla.
- La cancelación de corrutinas no se transforma en un envío confirmado por la comprobación secundaria del repositorio.
- Se añadieron 15 pruebas del ViewModel con un gateway falso: seguridad parcial y error, estado de postulación, envío/reintento, tiempo agotado, concurrencia, recibo de servidor, borradores, edición, bloqueo, reporte y participante ajeno.
- Verificación: `testDebugUnitTest` y `compileDemoKotlin` en verde con JDK 21. Sin cambios de reglas. La prueba física con dos cuentas sigue pendiente de dispositivo; no se afirma haberla realizado ni haber auditado todos los permisos por estas pruebas unitarias.

## Paso 0.6 — Empu actual en los documentos

Comprobado en `codex/0.6`: README referencia `docs/assets/empu.png`, idéntico por SHA-256 a `docs/assets/empu/empu-saluda.png`. Las cuatro poses actuales provienen del código Android; ninguna referencia activa de README/docs al recurso `empu.png` conserva la imagen anterior. Se precisó el texto alternativo accesible. Se conservan las capturas históricas como historia, sin manipularlas ni presentarlas como actuales. Exportador archivado fuera de la APK. Sin cambios de reglas.

Verificación: `testDebugUnitTest compileDemoKotlin` en verde con JDK 21, tareas reutilizadas al no haber cambios de aplicación.

## Paso 0.2 — Consolidación local del historial

Rama `codex/0.2`, descendiente de `codex/0.1`. Se comprobó mediante `merge --ff-only` que la rama ya contiene T1 y `v3/etapa-a`, sin conflictos. El usuario pidió continuar sin autorizaciones entre pasos y asumir la ejecución técnica del maestro. Se conserva su prohibición de push y merge a main: esa parte de 0.2 y el despliegue 0.3 quedan pendientes de integración externa, no se declaran realizados. 0.4 no elimina ramas que aún no se integraron en main. 0.5 queda pendiente de medición física: ADB no detectó ningún dispositivo autorizado. Estas dependencias no impiden desarrollar los cambios en ramas locales que contienen todo el historial.

Verificación local: `testDebugUnitTest compileDemoKotlin` en verde con JDK 21. Aviso del entorno por versiones de metadatos SDK distintas; no impidió la compilación. Sin cambios de reglas. La confirmación más reciente del usuario elimina autorizaciones entre pasos: se continúa el maestro sin detenerse por el reparto C/X; accesos externos no disponibles siguen registrándose como pendientes reales.

## Paso 0.1 — Guardar el trabajo pendiente de Codex

**Estado:** completado en `codex/0.1`, pendiente de aprobación del usuario para el relevo al siguiente paso. Base: `ec88ed8`. Plan vigente: `docs/23-plan-maestro-final.md`. La Fase 1 está completa por indicación del usuario.

- Se preservan por separado las fuentes de la presentación final y referencia B, las cuatro poses actuales y `docs/assets/empu.png`, la herramienta de exportación fuera de la APK, las instrucciones y el registro de tareas.
- Las fuentes finales estaban en `tmp/`; se archivan en `.frontend-slides/tuempuje-final/` con captura reciente, QR y fuentes OFL. Se parametrizan las rutas del runtime para no depender de una carpeta temporal de usuario. No se modifica el diseño ni se sustituye la entrega existente.
- `.gitignore` excluye prototipos descartados, renders, borradores y bibliotecas genéricas copiadas. Se conservan los archivos locales: no se borran entregables ni se usa limpieza destructiva.
- AGENTS.md y CONTINUIDAD.md adoptan el plan 23, los responsables X/C/U, la aprobación al terminar cada paso y la puerta de datos en 4.1. Los ocho bloques complementarios se revisarán después, sin duplicar lo ya resuelto.

### Verificación de 0.1

- En `android/`, con JDK 21: `gradlew.bat testDebugUnitTest compileDemoKotlin --console=plain`: **BUILD SUCCESSFUL**. Las tareas de pruebas y Kotlin estaban `UP-TO-DATE`; no se forzó una repetición de pruebas sin cambios de aplicación. Informe revisado: 83 pruebas, 0 fallos, 0 errores, 0 omitidas en 25 suites.
- No se tocaron reglas ni infraestructura; `npm run test:rules` no aplica a este paso.
- No se generó ni entregó una nueva APK. El exportador de Empu permanece fuera de los source sets de Android.
- Comprobaciones de sintaxis de los tres módulos JavaScript y de `finish.ps1`: correctas. Las cuatro poses son PNG RGBA de 1536 × 1536 con transparencia; el saludo por defecto coincide con `empu-saluda.png`.
- Revisión de patrones comunes de claves privadas y tokens en las fuentes a guardar: sin coincidencias. Es una comprobación limitada por patrones, no una auditoría integral de secretos.
- `git diff --check`: correcto. Los borradores y entregables siguen locales e ignorados; no se eliminaron archivos de usuario. No hay cambios de Android ni de infra en este paso.

### Commits separados de 0.1

- `8537b48` — fuentes de presentación e ignorados.
- `2bc2598` — imágenes del Empu actual.
- `934a47f` — herramienta de exportación.
- `9dce113` — instrucciones de agentes y prioridades.
- `45a7663` — registro de continuidad.
- El cierre y el historial previo de presentaciones se guardan en un sexto commit independiente de `docs/TAREAS.md`.

### Riesgos y siguiente turno

- La reconstrucción opcional de la presentación requiere el runtime de autoría de Codex y PowerPoint; sus dependencias no se incorporan a Android. La revisión de fuentes archivadas no equivale a revalidar Google Slides.
- No se realizó integración, push, tag ni eliminación de ramas. En 0.2, Claude debe incluir **también `codex/0.1`**, porque los comandos históricos que solo unen T1 no incluyen estos commits nuevos.
- Tras aprobar el cierre de 0.1, corresponde Claude en 0.2–0.5; Codex no asume esos pasos. 0.6 sigue pendiente de su comprobación específica.

## Continuidad — vuelta al proyecto

El 2 de diciembre de 2026 se creó `docs/CONTINUIDAD.md` y se añadió su lectura a AGENTS.md. Registra el punto de reanudación tras T1, T2 pendiente, prioridades vigentes de IA y su puerta de aprobación, decisiones que se conservan y separación de las diapositivas. Se contrastaron rama, commits y código relacionado. Sin cambios de aplicación ni nuevas pruebas Gradle en esta tarea documental.

## T1 — AssistantViewModel con StateFlow

**Estado:** completada el 1 de diciembre de 2026 en `codex/t1-assistant-viewmodel`.

- Se creó una máquina de estado unidireccional para la asistencia de Empu: `Idle`, `Loading`, `Success` y `Error`.
- `OpportunityAssistantDialog` y `ResumeAssistantScreen` ya no invocan directamente las operaciones de IA; observan el estado y envían eventos al `AssistantViewModel`.
- Se introdujo `AssistantGateway` para mantener `EmpuAssistant` como implementación de producción y permitir asistentes falsos en pruebas.
- Se conservaron los mensajes visibles, los tiempos de espera y el contrato anti-invención existente en `AssistantContracts.kt`.
- Se añadieron pruebas unitarias de estado inicial, carga, éxito, propagación del resultado, error de red y cancelación/limpieza.

### Verificación

- `android/gradlew testDebugUnitTest`: correcto.
- `android/gradlew compileDemoKotlin`: correcto.

### Riesgos pendientes

- Las pruebas unitarias validan el ViewModel con un asistente falso; la respuesta real de Firebase AI y App Check sigue requiriendo una prueba de integración en un dispositivo autorizado.
- La lectura y previsualización del PDF continúa en la capa Android porque depende de `ContentResolver`; únicamente la solicitud de análisis se trasladó al ViewModel.

## Presentación — exploración visual

**Estado:** tres direcciones preparadas el 1 de diciembre de 2026; pendiente elegir una antes de producir el deck completo.

- Archivos en `.frontend-slides/slide-previews/`: tres HTML animados, galería, capturas y brief de contenido.
- Paleta tomada de `Theme.kt`; las funciones futuras de IA se identifican como visión objetivo.
- Se mantiene la estructura sugerida por el profesor. Se aplican Knowledge Cat, Guizang y Frontend Slides; el PPTX editable se preparará con la ruta free-design de Slide Skill después de la selección visual.
- Verificación: render en Edge sin errores de JavaScript ni desbordamientos detectados; revisión visual de cuatro láminas, escala móvil, navegación, edición y movimiento reducido.
- No se modificó código Android. Las pruebas Gradle no se repitieron para esta tarea de presentación.

## Presentación — Studio B completada

**Estado:** 12 láminas creadas el 1 de diciembre de 2026 con la dirección B aprobada y claridad de procesos de A.

- Entrega en `entregables/diapositivas/TuEmpuje-Studio/`: HTML animado autónomo, PowerPoint editable, PDF y guía de uso.
- Notas en todas las láminas, tiempos sugeridos, equipo y enlaces. Evolución de IA separada del comportamiento comprobado de la APK.
- Composición SVG por lámina con Slide Skill; estructura narrativa Knowledge Cat, dirección Studio de Frontend Slides y secuenciación por contenido inspirada en Guizang. Exportación nativa con Artifact Tool conforme a las instrucciones del entorno.
- Revisión visual individual de 12 renders HTML y 12 nativos; corregidos fundido residual en movimiento reducido, sustitución tipográfica y separadores de la demo.
- Validación de paquete y geometría sin hallazgos; 195 objetos de texto editables y 262 formas; prueba reversible de edición correcta. Sin cambios en Android, push ni merge.
- Limitación: las animaciones se entregan en HTML; la importación de fuentes a Google Slides debe revisarse allí.

## Presentación final — estructura reducida

El usuario descartó HTML, mercado, diferencial y resultados. Se entregó un nuevo PPTX de 8 láminas con historia ilustrativa, solución, demo con capturas, utilidad actual de la IA, funcionamiento, aprendizajes y cierre. Fondos blancos de contenido, portada/cierre oscuros, Arial compatible con Office, logo real y Empu solicitado, dos QR de GitHub y Vitrina. Renderizadas y revisadas las 8 láminas; validación nativa de paquete y geometría correcta. Archivo: `entregables/diapositivas/TuEmpuje-sustentacion-final.pptx`.

## Corrección de identidad — Empu actual y PPTX editorial

- Se exportaron cuatro poses desde `drawEmpuCharacter` en `Empu.kt` mediante una prueba local Robolectric con gráficos nativos, `CanvasDrawScope` y bitmap transparente: saludo, pensamiento, CV y celebración.
- Archivos en `docs/assets/empu/`, PNG RGBA de 1536 × 1536; `docs/assets/empu.png` se reemplazó por el saludo actual. No se redibujó la mascota.
- La prueba pasó y se retiró del source set de Android; Gradle se restauró sin diferencias. Herramienta reproducible conservada en `tools/empu-export/`, fuera de la APK.
- PPTX de ocho láminas rehecho con dirección editorial, Georgia/Calibri de Office, fondos blancos, portada/cierre oscuros y acentos menta/coral. Sin líneas de título, barras con texto ni captura histórica del asistente.
- QR de GitHub y Vitrina decodificados correctamente con ZXing. Revisión de las ocho láminas renderizadas.
- Archivo de entrega actualizado: `entregables/diapositivas/TuEmpuje-presentacion-editorial.pptx`.

## Presentación final — Barlow, movimiento y marca de agua

**Estado:** completada el 1 de diciembre de 2026. Entrega vigente: `entregables/diapositivas/TuEmpuje-presentacion-final.pptx`.

- Ocho láminas: portada, historia ilustrativa de Andrea, solución, demo, utilidad actual de la IA, funcionamiento, aprendizajes y cierre. Se excluyeron mercado y capturas históricas por indicación del usuario.
- Barlow Black para títulos, Barlow para cuerpo e IBM Plex Mono para etiquetas. Las tres fuentes quedaron incrustadas mediante PowerPoint nativo y se verificaron sus registros y archivos dentro del PPTX.
- Veinte entradas ascendentes con fundido de 0,45 segundos, aplicadas solo a líneas de títulos y números clave. El texto, los diagramas y los títulos siguen siendo editables.
- La demo conserva únicamente la captura reciente enviada por el usuario, ampliada en un marco de teléfono. Empu mantiene las poses exportadas del código actual.
- Andrea ahora cuenta una situación breve: postuló a una tienda, la rechazaron por falta de experiencia y busca cómo presentar lo que ya sabe hacer. Se conserva el rótulo de historia ilustrativa.
- En las seis láminas blancas se incorporó el símbolo real como marca de agua degradada, detrás del contenido. Portada y cierre conservan el fondo oscuro.
- Renderizadas y revisadas las ocho láminas en PowerPoint. Validaciones de paquete, geometría, tipografías y reimportación correctas. QR de GitHub y Vitrina decodificados desde el render de la lámina final.
- Sin cambios en Android ni repetición de pruebas Gradle para esta revisión de diapositivas. Sin push ni merge. La conversión a Google Slides puede alterar efectos de animación y requiere revisión allí.

### Corrección de marca de agua

- Entrega vigente corregida: `entregables/diapositivas/TuEmpuje-presentacion-logo-centrado.pptx`.
- El símbolo real se rasterizó como PNG RGBA sin fondo ni recuadro, con transparencia degradada, para evitar sustituciones del SVG al importar. Centrado en ambas dimensiones de las seis diapositivas blancas.
- Se conservaron las fuentes incrustadas y las animaciones. Revisión de los seis renders modificados en PowerPoint y validación de paquete, fuentes, geometría e importación correctas.

### Mensaje de marca integrado

- Versión vigente: `entregables/diapositivas/TuEmpuje-Empezar-tambien-cuenta.pptx`.
- «Empezar también cuenta» en portada y cierre; «Una oportunidad. Un trabajo. Un siguiente paso» como apoyo en portada y la conexión entre primeras experiencias, personas y empresas en la solución. Se mantienen ocho láminas, logo central transparente, tipografías incrustadas y animaciones nativas. Render y validación correctos.

## Paso 9.4 — Eliminación automática por bloques

- Rama `codex/9.4`. Endpoint propio con reautenticación reciente inicial, bloqueo de identidad, checkpoints, lease y limpieza de archivos mediante Storage API. Elimina árboles Firestore desde los hijos, referencias/reportes y ajusta vacantes al retirar candidaturas seleccionadas. Reintentar no repite el trabajo ya terminado.
- La app llama al servidor y limpia los datos locales/cierra sesión solo tras recibir confirmación. El diálogo explica irreversibilidad, conexión y recuperación de interrupciones.
- `account-storage-locks.sql` aplicada; consulta de catálogo confirmó las dos políticas restrictivas. `delete-account` desplegada. `deno check` correcto; `compileDemoKotlin` BUILD SUCCESSFUL (21 s). No se eliminó ninguna cuenta ni se ejecutaron baterías por instrucción del usuario.
- Riesgos: sin prueba destructiva E2E no se acredita ausencia de huérfanos. Reanudación requiere sesión/token válido; una interrupción prolongada tras eliminar la identidad puede requerir operación administrativa. La migración conserva un bloqueo técnico por UID para impedir acceso con JWT antiguos. Nuevos tipos de datos deberán incorporarse a la limpieza.

## Paso 9.5 — Moderación en nube

- Rama `codex/9.5`. Portadas las cinco colas y decisiones transaccionales al endpoint `moderation`, que comprueba un registro administrativo de moderadores y audita UID/decisión. La interfaz existente sigue funcionando localmente y tiene una entrada web con Firebase Auth de persistencia en memoria. Sin contraseñas ni tokens en URL.
- Endpoint desplegado y Hosting publicado en `/moderacion/`. CORS limitado a los dos dominios Firebase del proyecto. Script `tools/grant-moderator.cjs --email=<responsable> --apply` permite autorizar una cuenta activa y verificada; sin `--apply` solo comprueba que existe. No se eligió una persona ni se concedieron privilegios automáticamente.
- `deno check`, `node --check` y `compileDemoKotlin` correctos (5 s, sin cambios Android). No se procesó ningún caso real ni se ejecutaron baterías de pruebas.
- Pendiente operativo: el usuario debe definir al responsable; sin su registro `moderators/{uid}` la API deniega el acceso incluso a una cuenta válida. No se declara comprobado reporte → decisión desde navegador.

## Paso 9.6 — Historial privado de notificaciones

- Rama `codex/9.6`. Repositorio, ViewModel/StateFlow y pantalla desde Mensajes, últimos 100 eventos con fecha, lectura individual y enlace a conversación o Actividad. Los eventos los crea exclusivamente el servidor; la app solo puede cambiar `read` a true. Suscripción limitada y retirada al liberar el ViewModel.
- Agregado caso de reglas para privacidad, confirmación y denegación de eventos inventados. Batería no ejecutada por instrucción del usuario. Carga/sintaxis de reglas local correcta; `compileDemoKotlin` correcto (20 s) tras corregir UID nullable.
- Pendiente: despliegue conjunto de reglas tras fase 10 y recorrido FCM con dos teléfonos. El historial no incorpora recordatorios locales ni promete entrega instantánea.

## Paso 10.1 — Valoraciones de trabajos confirmados

- Rama `codex/10.1`. Valoración 1–5 general y en comunicación, condiciones y respeto, solo después del cierre confirmado por las dos partes. Registro único e inmutable por trabajo/persona; reglas niegan autoevaluación y terceros. Promedio y número calculados mediante agregación Firestore, sin descargar el historial. Sin publicar nombre ni CV del autor.
- La eliminación de cuenta incluye las nuevas valoraciones por autor, empresa y trabajo. Índices de colección de grupo preparados. Casos de reglas agregados, sin ejecutar la batería por instrucción del usuario.
- Compilación demo correcta (2 min 2 s tras recuperar el entorno). La primera compilación y el arranque de emulador se interrumpieron por fallo del entorno Windows; no se atribuye validación de reglas a esa ejecución. Despliegue conjunto y comprobación entre cuentas pendientes.

## Paso 10.2 — Seguir empresas, ocultar y encontrar similares

- Rama `codex/10.2`. Seguimiento privado en Firestore con ViewModel/StateFlow, acción seguir/dejar de seguir en detalle y filtro de empresas seguidas en Explorar (hasta 100). Reglas impiden escribir o leer el seguimiento de otra persona.
- Ofertas ocultas en Room v6, con migración aditiva y opción de restaurarlas en Explorar. No altera postulaciones, mensajes ni la oferta original. Se limpian con los datos locales de la cuenta.
- Similares por categoría, priorizando distrito declarado cuando se reconoce. Botón guarda una búsqueda reutilizando los avisos de primer plano, sin prometer alertas inmediatas. Sin GPS ni distancias inventadas.
- Limpieza de cuenta extendida a seguimientos recibidos e índice preparado. Casos de reglas añadidos, batería omitida por instrucción del usuario. `compileDemoKotlin` correcto (59 s). Migración física y flujo entre dos cuentas no comprobados todavía.

## Paso 10.3 — Etiquetas con significado

- Rama `codex/10.3`. Nuevo durante las primeras 48 horas (sin aceptar fechas futuras). Urgente solo si quien publica lo marca; visible como declaración, sin elevar el orden de resultados. Campo en creación, revisión, edición, lectura directa/REST y guardados Room; una duplicación exige volver a declarar la urgencia.
- Reglas validan booleano y permisos; casos agregados. Contrato del backend REST preparado actualizado, sin desplegar Functions ni activar Blaze. `node --check` correcto y `compileDemoKotlin` BUILD SUCCESSFUL (1 min 12 s). Baterías no ejecutadas y verificación visual pendiente.

## Paso 10.4 — Referencias comparables de compensación

- Rama `codex/10.4`. Función de dominio calcula mediana, rango, tamaño y número de publicadores desde el feed ya autorizado/cargado. Solo categoría y unidad exactas, importe inequívoco, convocatorias publicadas con vacantes y plazo vigente; mínimo cinco ofertas. No convierte horas/tareas a meses ni hace consultas adicionales.
- Panel en publicar y detalle. Explica que es una muestra de TuEmpuje, no un salario del mercado ni recomendación. Ausencia o ambigüedad de datos oculta el panel. Deduplica por ID de fuente cuando existe.
- `compileDemoKotlin` correcto (19 s). Sin cambios de reglas ni ejecución de baterías. La representatividad depende de la muestra disponible; no se incorporaron fuentes externas.

## Paso 10.5 — Capacitación y documento laboral privado

- Rama `codex/10.5`. Enlaces oficiales a Capacíta-T y Jóvenes Productivos en revisión de requisitos con coincidencia parcial, condición incompatible o evidencia no indicada. Se distingue falta de evidencia de falta de habilidad. Fuentes: https://www.gob.pe/institucion/mtpe/campa%C3%B1as/126727-capacita-t y https://www.gob.pe/es/jovenes-productivos.
- CUL opcional en Perfil: elegir PDF, vista previa, consentimiento, guardar, ver y quitar. No se envía a IA ni se comparte con empresas ni modifica evaluaciones. Enlace oficial https://www.gob.pe/47089-obtener-tu-certificado-. Respaldo privado Firestore hasta 700 kB; cuentas autorizadas usan bucket Supabase privado hasta 5 MB.
- Ruta aleatoria registrada antes de cargar: una interrupción deja un estado identificable que puede quitarse sin perder el archivo de vista. No se permiten reemplazos ambiguos; quitar antes de elegir otro. Cuenta eliminada limpia bucket y metadatos. Índice del Blob deshabilitado y casos de reglas añadidos.
- SQL del bucket aplicado; políticas por UID y bloqueo restrictivo de eliminación existente. `compileDemoKotlin` correcto (1 min). Baterías no ejecutadas. Carga/descarga y aislamiento con tres cuentas quedan para comprobación manual; no se verificó autenticidad de ningún CUL.

## Paso 10.6 — Inclusión declarada y filtros coherentes

- Rama `codex/10.6`. Campo opcional al publicar/editar para coordinar ajustes, visible en tarjeta/detalle. Explica que es una declaración, no certificación, y evita pedir información médica. Filtro en Explorar que también se conserva al guardar búsquedas y en sus avisos.
- Modelos, ViewModel, lectura/escritura Firestore, contrato REST preparado y cache Room conservan el campo; compatibilidad con ofertas previas mediante false por defecto. Casos de reglas agregados para tipo y actor.
- `compileDemoKotlin` BUILD SUCCESSFUL (2 min 4 s). Carga local de reglas y comprobación de sintaxis Node correctas. Baterías omitidas por instrucción del usuario. Sin prueba visual/dispositivo ni rendimiento medido.
- Cierre de servicios: reglas e índices Firestore desplegados correctamente; cuatro endpoints privados actualizados y comprobación de tipos Deno correcta. Bucket privado de fotos de 5.6 activado; CUL privado creado. Supabase Security Advisor sin hallazgos en nivel warning/error. Bootstrap preservó los cinco publicadores con ofertas históricas, sin cambiar ofertas ni aprobar identidades; consulta posterior confirmó cero registros de compatibilidad faltantes.
- Pendientes materiales: API key/modelo del resumen IA en servidor, persona responsable de moderación y autorización del proveedor anónimo (consulta administrativa devuelve 403). No se habilitó facturación, no se borraron cuentas de prueba, no se enviaron mensajes reales, no hubo push ni merge. La fase 11 NO se ha iniciado.

### Cierre y consistencia hasta fase 10

- Última compilación correcta en 50 s. Corregido refresco temporal de etiquetas desde Explorar y confirmación de búsqueda guardada a partir de Room, sin mensajes prematuros de éxito. Panel de moderación evita doble lectura inicial y la limpieza incorpora permisos/auditoría del equipo eliminable. Tipos Deno y sintaxis Node correctos; desplegadas actualizaciones de limpieza y panel.
- Estado consolidado en docs/25-cierre-implementacion-fase10.md y docs/CONTINUIDAD.md. AGENTS.md conserva la orden vigente de detenerse antes de fase 11. Documentación de Storage actualizada para distinguir eliminación automática preparada de pruebas destructivas pendientes.
- Herramienta administrativa de configuración Auth muestra solo booleanos; consulta real devolvió 403. No se cambió el proveedor anónimo. No existe una clave/modelo Gemini de servidor configurada en los archivos locales revisados; no se inventó una clave ni se reutilizó la API key pública de Firebase.
- Sin push, merge, APK nueva ni cambios de Empu/fase 11. Baterías omitidas conforme al encargo, sin afirmar funcionamiento integral ni cero errores.

## Lista de pendientes guardada a petición del usuario

2 de diciembre de 2026. `docs/26-pendientes-recordados.md` conserva activaciones, cierres funcionales, fase 11, comprobaciones, entrega y trabajo posterior al maestro con IDs estables. AGENTS.md y CONTINUIDAD.md indican recuperarla cuando el usuario pida traer los pendientes. Solo documentación; sin cambios Android, servicios, pruebas ni inicio de fase 11.

## Paso 11.6 — Propuesta visual inicial para Rive

El usuario eligió Rive y pidió ver las siete mejoras de diseño antes de aplicarlas. Generada referencia PNG transparente a partir de Empu actual; guardada en docs/assets/empu/propuestas/empu-rive-propuesta-v1.png, con alcance y prompt documentados. Imagen ilustrativa, no rig ni captura; el símbolo generado de la gorra se sustituirá por el SVG real si se construye. Sin cambios Android, integración, pruebas ni sobrescritura de poses actuales. Propuesta pendiente de revisión del usuario.

### Exploración alternativa de Empu

A pedido del usuario, seis conceptos más originales y no humanos con vestimentas distintas en docs/assets/empu/propuestas/empu-conceptos-no-humanos-v2.png. PNG conceptual generado con image_gen; prompt/dirección registrados en el README de propuestas. Sin elección definitiva, cambios Android, rig Rive ni pruebas nuevas.

### Empu original — dirección elegida y propuesta refinada

Paletas aprobadas: generada comparación de Flujo menta, Prisma lavanda y Horizonte coral con la misma base y gorrita. Fuente: familias de Theme.kt; ilustración image_gen y prompt conservados en `paletas/`. El usuario mantuvo vestuario por interfaz y aprobó los tres colores. Actualizadas reglas contradictorias de cuerpo menta fijo. Sin implementación Android, rig, compilación ni pruebas de app; lámina revisada visualmente, no validación de contraste en dispositivo. Próxima tarea aún no especificada.

Propuesta de asignación por interfaz y tarea registrada en `vestuario/propuesta-asignacion-interfaces.md`, revisando Theme.kt y la colección guardada. Editorial/En marcha, Impulso/Tecnología, Pasaporte/Primer empleo; contextos como CV/bitácora/IA prevalecen. Sin implementación, generación nueva, pruebas ni compilación. La búsqueda del catálogo UX no dio guía específica verificable de mascotas; se documentó la recomendación como criterio propio, pendiente de acuerdo.

Gorrita v2: usuario aprueba forma y pide mayor tamaño. Generada versión `empu-gorra-logo-v2-grande.png` con la copa y visera más grandes; prompt conservado, v1 intacta. Inspección visual del concepto, ojos descubiertos. Sin cambios Android, pruebas ni compilación; tamaño mayor pendiente de revisión.

Accesorio pedido posteriormente: `vestuario/empu-gorra-logo-v1.png`, con gorra formada por cintas ascendentes del símbolo y visera clara. Referencias: base aprobada y SVG original renderizado con PyMuPDF a PNG; generación image_gen, prompt guardado. Inspección visual del concepto; bordes pendientes de producción y accesorio no aprobado aún. Sin cambios Android, rig, pruebas ni compilación.

Identidad aprobada por el usuario: Empu escalonado, referencia menta guardada en `identidad-aprobada/`. Preservadas referencias útiles En marcha y Primer empleo en `vestuario/`, y generada lámina con ocho conjuntos (dos conservados y seis nuevos), prompt completo, fuente de referencia de delantal y mapa de usos propuestos. Nuevos conjuntos no aprobados/implementados. Inspección visual: identidad constante y ropa inferior sin ocultar rostro/escalones. Sin cambios Android/Rive ni compilación/pruebas de app por ser diseño conceptual.

Ajuste de color pedido por el usuario: propuesta `empu-base-menta-v1.png`, con el mismo personaje base en menta más claro, sin accesorios. image_gen integrado con dos referencias (base y lámina de color); prompt conservado. Inspección visual: color aclarado y forma reconocible; bordes del PNG pendientes de acabado. Versiones previas intactas, sin cambios de aplicación ni pruebas/compilación.

Nueva exploración por corrección del usuario: seis cambios reales de silueta/rostro/anatomía sin vestimenta en `empu-cambios-de-forma-v3.png`, con prompt guardado. Original refinado usado como ascendencia, sin fijar proporciones. Inspección visual: seis construcciones distintas; Cinta viva se aleja más de la escalera rígida. Sin reemplazos Android, rig Rive, compilación ni pruebas de aplicación. Selección y refinamiento pendientes.

Exploración posterior: seis variantes siguiendo el mismo cuerpo escalonado, con paletas, cintas y vestimentas ligeras, en `empu-original-seis-variantes-v2.png`. Referencia y resumen del prompt documentados junto a la imagen. Original refinado preservado. Inspección visual de la lámina; logo generado aproximado, no sustituye al recurso real. Sin cambios de aplicación, compilación ni pruebas por tratarse de propuestas gráficas. Falta selección y rig.

El usuario eligió el primer personaje verde con cuerpo escalonado. Localizado el PNG original del video y generada una propuesta de refinamiento fiel, con volumen suave, cejas, saludo y pies cortos. Archivo `docs/assets/empu/propuestas/empu-original-refinado-v1.png`, con prompt completo y límites en el README. Segunda pasada para reducir el halo; el acabado del borde requiere revisión antes de usarlo en producción. Confirmadas dimensiones y presencia de canal alfa mediante inspección del PNG. No se sustituyeron los recursos de la app, no hay rig/animaciones nuevos y no se ejecutaron pruebas ni compilación Android porque solo cambian propuestas/documentación. La exploración material v3 queda como antecedente, no como identidad aprobada.

### Investigación y definición del repertorio de Empu

2 de diciembre de 2026, rama `codex/11.6`. El usuario pide definir antes de implementar. Consultadas fuentes primarias de Duolingo, Brilliant/Koji, Finch, BUCK/Headspace y Rive; revisados el director actual, enums, transferencia compartida y recorridos ambientales. Propuesta completa en `docs/empu-repertorio-expresiones-y-animaciones.md`: 16 expresiones, 32 acciones y seis secuencias; contextos, interrupciones, límites, accesibilidad, verdad del estado, audio condicional y orden de producción. Lámina conceptual de expresiones y prompt conservados. Contados IDs del catálogo y comprobada existencia del recurso; no se ejecutaron baterías ni compilación Android, pues solo hay documentación e imágenes. No hay rig Rive, animaciones nuevas ni integración; repertorio pendiente de acuerdo. La lámina exige afinar Sereno/Atento y suavizar Orgulloso. Continuidad visual consolidada para distinguir propuestas históricas de decisiones aprobadas.


## Fase 11 iniciada y pausada por el usuario

2 de diciembre de 2026. Rama codex/11.1 desde codex/11.6. Repertorio aprobado para implementar. CLI Rive 1.12.0 local y sesión autorizada; prototipo SVG/RML por capas y 16 expresiones compila, inspect sin problemas, pero su render fue RECHAZADO por falta de fidelidad. Captura rechazada y última referencia exacta del usuario guardadas. No se tocó Android/Gradle, no se compiló APK ni se ejecutaron baterías. No se exportó .riv ni se activaron pagos. Fase 11 NO completa. Usuario pide guardar en memoria y DETENERSE para cambiar de cuenta: próxima acción solo al reanudar es corregir fidelidad de arte, sin simplificar cuerpo/cara/gorra ni olvidar las vestimentas. Detalles en CONTINUIDAD.md y fase11-ejecucion.md.

## 11.2 · Vestuario ajustado y expresión de cuerpo entero

El render enseñaba el interior de las ocho prendas y dejaba los brazos extendidos en reposo. Se ajustó cada borde delantero sobre una superficie curva en el estudio 3D y se exportaron ojos con pupila, reflejos y blanco independientes. Las 16 expresiones tienen inclinación, altura, gesto de ambos hombros y compensación de gorra. Rive conserva articulaciones, tres paletas y cambio de vestimenta. Se retiró el dibujo humano antiguo. Rive verify sin advertencias ni errores; 16 fotogramas nativos de expresión; compilación demo correcta. Sin pruebas funcionales ni medición en teléfono.

## 11.3 · Acciones, entrada y vestuario contextual

- Rama `codex/11.3`. Ocho vestimentas ajustadas sobre el volumen de Empu y horneadas en una sola textura por conjunto y paleta: 24 combinaciones sin prendas superpuestas en Android. El modelo base sigue la referencia escalonada con gorra del logotipo. Se conserva el rig 2.5D, con extremidades y rostro articulados.
- Rive tiene diez líneas de movimiento corporal, mirada móvil y parpadeo irregular; Android coordina 16 expresiones, postura, accesorios y vestimenta según pantalla y categoría. Saludo, aterrizaje, caminata de entrada y reacción al toque se acortaron y se pueden interrumpir durante la navegación. El modo de movimiento reducido y la pausa de ciclo de vida siguen respetándose.
- Revisión visual local exportada para los 24 conjuntos y las 16 expresiones. `rive --verify` y exportación local: cero errores y cero advertencias. `compileDemoKotlin`: correcto. No se ejecutaron baterías de pruebas por preferencia del usuario ni se midió fluidez en teléfono: no hay dispositivo conectado. La pantalla de marca de Rive en el plan gratuito continúa como limitación visible.

## 11.4 · Poses oficiales del rig

- Rama `codex/11.4`. Cuatro PNG transparentes de 1040 × 1080 exportados con la misma fuente Rive de Android: saluda, piensa, revisa un CV y celebra. La calibración se genera en una copia temporal del proyecto y no queda en la APK.
- La pose de saludo reemplaza `docs/assets/empu.png` y la imagen estática de respaldo de Android. Así, durante la carga o si el runtime de Rive falla, no reaparece la antigua mascota humana.
- Comprobación local: los cuatro archivos contienen canal alfa y proceden de poses reproducibles; `compileDemoKotlin` correcto. No son capturas verificadas en un teléfono. Baterías omitidas por preferencia vigente.

## 11.5 · Confirmaciones coherentes

- Rama `codex/11.5`. El marcador de guardado responde con un rebote breve y vibración ligera solo cuando el estado guardado cambia realmente; respeta «Reducir movimiento». El texto y la forma del marcador siguen indicando el estado sin depender de Empu.
- En el asistente de publicación y su vista previa, Empu muestra una expresión de explicación mientras el borrador se revisa. Ya no celebra una publicación que aún no se envió. El envío de la postulación conserva su confirmación textual existente.
- `compileDemoKotlin` correcto. Sin batería funcional ni comprobación háptica en teléfono por instrucción vigente y ausencia de dispositivo.

## 11.6 · Estados vacíos e interfaces

- Rama `codex/11.6-implementation` porque `codex/11.6` conserva la investigación visual anterior. Los estados vacíos ya no muestran las cuatro ilustraciones heredadas; usan un símbolo ligero de la tarea y Empu aparece caminando, se detiene, piensa y sale si el director permite la actuación. Se conservan título, explicación y acción como contenido independiente.
- La tarjeta vacía ahora adopta la geometría de Editorial, Impulso o Pasaporte. Impulso reutiliza su superficie translúcida; las otras dos emplean bordes y forma coherentes con las tarjetas de oportunidad. El modo sin mascota mantiene la señal visual y los textos.
- `compileDemoKotlin` correcto. No hubo batería visual en dispositivo ni medición de contraste con texto ampliado; esas comprobaciones siguen pendientes.

## 11.7 · Revisión de Empu y APK de la fase 11

- Rama `codex/11.7`. Se revisó el catálogo aprobado contra el rig y las pantallas en `docs/27-auditoria-empu-fase11.md`. El cameo ahora se asoma antes de caminar por la zona reservada. El marcador guardado hace asentir a Empu tras confirmar el resultado; la postulación y la experiencia guardadas producen reacciones vinculadas al éxito real. El reintento de Bitácora se distingue de una carga inicial y añadir una experiencia al borrador de CV produce asentimiento y destellos, sin afirmar que el CV ya se guardó.
- Se exportaron respaldos estáticos para Prisma y Horizonte desde el mismo rig y se retiraron tres PNG de paleta antiguos. La regla R8 añadida cubre solo una clase JP2 opcional de PDFBox que impedía empaquetar `demo`; no desactiva la minimización.
- `compileDemoKotlin`: BUILD SUCCESSFUL (48 s). `assembleDemo`: BUILD SUCCESSFUL (2 min 29 s). APK `entregables/TuEmpuje-fase11-revision-demo.apk`, SHA-256 `3D1108F612F31D755C6D813472A3F1665F6F0E4CAE373500DD8B4B4F9BD6C6F3`; contenedor ZIP sin entrada corrupta. Pruebas unitarias/funcionales omitidas por instrucción del usuario; teléfono no conectado, así que animación, TalkBack, texto ampliado, rendimiento y las 18 combinaciones de interfaz × paleta × modo siguen sin validación física.
- El rig es 2.5D; A07 y A31 (mano a la visera) requieren rediseñar alcance/articulación del brazo. A19 carece de giro lateral físico; A28 solo cubre Bitácora; A32 espera audio real. No se declara el repertorio completo ni la fase 11 validada en dispositivo. Sin push ni merge.

## Correcciones de regresión posteriores a 11.7

3 de diciembre de 2026, rama `codex/qa-critical-regressions` desde `codex/11.7`. La APK de revisión mostró problemas que se corrigieron en código: Publicar vuelve a estar siempre en la navegación; Explorar conserva su portada hasta que la persona la oculte y muestra a Empu en cabecera si la portada está oculta; Mensajes muestra a Empu aunque no haya conversaciones; cuatro ilustraciones históricas vuelven a los estados vacíos junto a la mascota; el splash usa un símbolo sin rectángulo; la carga de cuenta ya no encierra a Empu en una tarjeta opaca. La vista de ubicación dejó de dibujar calles y pines arbitrarios: presenta la zona declarada y la acción de abrir un mapa externo. Se corrigió el texto de exploración para visitantes.

Se migraron 12 observaciones de flujos de pantalla a `collectAsStateWithLifecycle()`. El README describe la variante demo y sus límites actuales; CI compilará también `assembleDemo` con backend local. El script administrativo de moderación ahora resuelve Firebase Admin mediante su paquete y no mediante una ruta interna inválida. La cuenta verificada `bastip29@gmail.com` recibió el registro de moderador en el proyecto Firebase de desarrollo; no se modificaron otras cuentas. `summarize-candidates` se desplegó en el Supabase vinculado a la demo, pero aún faltan `GEMINI_API_KEY`, `GEMINI_MODEL` y una comprobación de una petición autorizada: no se declara operativo.

La inspección en el teléfono reveló una composición redundante en Mensajes: la ilustración recuperada y otro Empu dentro de la misma tarjeta. Se dejó la ilustración en la tarjeta y a Empu en la cabecera; el estado vacío ofrece «Explorar oportunidades» y deja el historial como acción secundaria. Actividad mostró a Empu en cabecera y en la tarjeta de publicaciones vacías. Se añadió en Ajustes la opción para volver a mostrar la portada de Explorar, previamente imposible de recuperar. Cuenta reutiliza los servicios de la sesión y Bitácora ya no reconstruye Firebase desde la pantalla. El servidor desplegado devolvió HTTP 401 a una solicitud sin sesión; falta la prueba de una solicitud válida. La clave de AI Studio que apareció en una captura del usuario fue eliminada por él; falta crear una nueva y reemplazar el secreto, sin mostrarla.

`assembleDemo` pasó el 3 de diciembre (5 min 42 s y una segunda compilación de 3 min 38 s); R8 y `lintVitalDemo` completaron. APK `entregables/TuEmpuje-QA-correcciones-demo.apk` (48 834 702 bytes; SHA-256 `FA84A250A16536EFA7C44041F5DB9ECE3670BD3B1CCA9E6941D84B1E3AA21DEF`) instalada por ADB en un Redmi 24094RAD4G; la captura de Publicar comprobó que el botón aparece y abre el flujo. Xiaomi denegó inyección de toques ADB, por lo que las otras pantallas requieren navegación manual para inspección. No se ejecutaron baterías unitarias ni funcionales por instrucción del usuario. Persisten revisión visual de 18 combinaciones, TalkBack, texto al 200 %, rendimiento medido, pruebas de CV con tres cuentas, push entre dos dispositivos y eliminación sin huérfanos. El mapa es una tarjeta honesta, no cartografía integrada.

## Preparación del bloque de repositorio y trazabilidad

3 de diciembre de 2026. El usuario pidió continuar **un bloque por vez** y decidir al cierre si se pasa al siguiente. Después aclaró que el primer bloque son los nueve hallazgos de QA visual y navegación; esta preparación de repositorio se cerrará después. Se conserva `codex/qa-critical-regressions` como rama de las correcciones. `origin/main` remoto sigue en `f0e33d1`; la rama de trabajo tiene 92 commits posteriores antes del commit de QA y hay 62 ramas locales. No hubo push ni merge.

El código de QA quedó compilado con `assembleDemo` tras ajustar el tamaño visible de Empu y añadir flechas a las categorías; R8 y la reducción de recursos se ejecutaron. La APK local `entregables/TuEmpuje-QA-correcciones-demo.apk` mide 48 834 702 bytes y su SHA-256 actual es `3E04F398EC1E97BF04327F3FBE11EFE32C34F2CE6F5042460261FBBD97FE7F3C`. Se instaló en el Redmi. En pantalla se observaron Publicar, Explorar, Mensajes y Actividad; Mensajes ya no duplica a Empu y Explorar muestra la flecha de categorías. La portada de Explorar se puede recuperar desde Ajustes, pendiente de comprobar en teléfono.

La lista remota de secretos de Supabase confirmó los nombres `GEMINI_API_KEY` y `GEMINI_MODEL` sin consultar sus valores. No hay aún una solicitud autorizada al resumen privado: las ocho oportunidades revisadas tienen cero conjuntos de requisitos estructurados confirmados. La herramienta `tools/verify-candidate-summary.cjs` queda **solo de lectura**; no crea sesiones en nombre de publicadores ni envía datos de candidatos. El script de moderación confirma su escritura leyendo el registro. El README y las notas de continuidad se actualizaron con estos límites. CI incluye `assembleDemo`, pero no ha corrido sobre esta rama en GitHub. `git diff --check` pasó; no se corrieron nuevas baterías unitarias ni funcionales por preferencia del usuario. `gitleaks` no está instalado localmente; el escaneo de CI sigue pendiente de integración.

Pendientes para cerrar el bloque de publicación: revisión humana de los commits locales y autorización expresa del usuario para integrar y subir a `main`; después, CI en verde y comprobación pública. No limpiar las ramas locales ni elevar `versionCode` para distribución antes de acordar la versión y el destino. La fase 1 se conserva como cerrada por indicación del usuario, sin reabrir diapositivas.

## QA visual · mapa real y cierre parcial del primer bloque

3 de diciembre de 2026, `codex/qa-critical-regressions`. El usuario señaló que la ubicación debía incluir un mapa real. Se investigó la política de teselas de OpenStreetMap y la interoperabilidad oficial de WebView con Compose. `OpportunityMap` usa el visor oficial de OSM para siete distritos reconocidos de Arequipa, centrado en una zona urbana aproximada y sin marcador del puesto. Una ubicación sin distrito reconocible conserva la descripción y la búsqueda externa. No se añadió Maps SDK, clave de facturación ni permiso de GPS. El crédito visible y enlazado se compactó sobre el mapa; se retiró la segunda fila de crédito y los enlaces extensos del visor. El botón `geo:` permanece para abrir la búsqueda externa.

La primera instalación mostró el visor en blanco. El diagnóstico en el Redmi comprobó que el elemento HTML del mapa tenía alto 0 aunque la página había cargado. Al asignarle 216 px y provocar el recálculo, una captura en el Redmi mostró calles reales de Arequipa y controles de zoom; el usuario confirmó que funcionaba. Después se compactó la atribución y se quitó la X de la portada. `compileDemoKotlin` y `assembleDemo` terminaron sin errores; R8 y `lintVitalDemo` se ejecutaron. El APK final `entregables/TuEmpuje-QA-mapa-OSM-demo.apk` mide 48 851 086 bytes, SHA-256 `20D0CD0DF5EA01699C33FF1F77EDA61008DBD75B62E74209118A1B01DCDE3AF4`. No se pudo reinstalar esta última variante porque ADB dejó de detectar el teléfono; el ajuste final de atribución y la retirada de la X quedan compilados, pendientes de inspección física. No se ejecutaron baterías unitarias o de regresión por indicación del usuario.

De los nueve hallazgos: Publicar, Empu en Explorar/Mensajes, Mensajes vacío, categorías y fila de seguidos se vieron corregidos en el Redmi. Las ilustraciones históricas se restauraron en código; se vio la de Mensajes, pero falta abrir Actividad con una cuenta postulante. El splash transparente, el tamaño de Empu durante carga, el botón de mapa externo y el texto para visitantes siguen pendientes de recorrido físico. El mapa real se comprobó en la variante de diagnóstico; la variante final solo se compiló. No declarar el bloque validado al 100 % hasta esos recorridos.

## Repositorio · preparación local para integración

3 de diciembre de 2026, rama `codex/repository-cleanup` desde el commit de QA `2fb0d6f`. El README se ajustó al estado de la demo y a su APK real, documenta límites de producción y muestra tres capturas recientes tomadas del Redmi en `docs/assets/capturas/`. CI incluye `assembleDemo` con backend local. Se limitó Gradle a dos workers para contener la concurrencia de compilación. `grant-moderator.cjs` carga Firebase Admin desde el paquete de funciones y confirma la escritura del permiso; `verify-candidate-summary.cjs` solo lee agregados de preparación, sin impersonar a una cuenta ni enviar candidaturas al modelo.

Verificación: `./gradlew -PtuempujeBackend=local assembleDemo` pasó con R8 y `lintVitalDemo` (3 min 57 s); `node --check` pasó para los dos scripts; `git diff --check` no encontró errores de formato. No se ejecutaron baterías unitarias ni de reglas por indicación posterior del usuario. Gradle sigue avisando de funciones obsoletas para la futura versión 9; este bloque no actualiza el wrapper. CI remoto, gitleaks y revisión pública no se pueden acreditar sin publicar e integrar la rama. `origin/main` permanece 93 commits detrás de esta rama antes de los nuevos commits del bloque. No hubo push ni merge, no se limpiaron ramas locales y la APK de demostración conserva firma de prueba y `versionCode = 1`.

## Arquitectura · observación de estado y repositorio de reportes

3 de diciembre de 2026, rama `codex/architecture-lifecycle`. Conversación, los dos recorridos de asistencia, Bitácora y Mis reportes observan ahora sus `StateFlow` mediante `collectAsStateWithLifecycle()`. Una búsqueda en `ui/` no encontró llamadas restantes a `collectAsState()`; se conserva el estado y los eventos de los ViewModels. Bitácora recibe los `FirebaseServices` de la sesión y no reconstruye Firebase dentro de la pantalla. Mis reportes recibe el repositorio provisto por esa misma sesión, en lugar de crearlo en el Composable.

`compileDemoKotlin` pasó en 34 s. Las baterías unitarias y funcionales siguen omitidas por instrucción del usuario. Esto no cierra toda la guía de arquitectura: Cuenta y otros recorridos conservan operaciones de plataforma en UI; algunos ViewModels reciben `Context`; `OpportunityViewModel` todavía proyecta estados heredados mediante `snapshotFlow`; no hay prueba instrumentada completa de navegación. No hubo push ni merge a `main`.

## Prioridad 1 · APK actual, mapa y acceso invitado

3 de diciembre de 2026, rama `codex/priority1-validation`. `assembleDemo` pasó en 3 min 11 s con R8 y `lintVitalDemo`. Se instaló en el Redmi sin borrar datos `entregables/TuEmpuje-prioridad1-demo.apk` (48 851 086 bytes, SHA-256 `A32E94D539BB0D72853F7869675A29FC800D0D743E91D24E02A20FCC55F49468`). El arranque frío devolvió `Status: ok` en 670 ms mediante `am start -W`; esa cifra aislada no es una medición de rendimiento. Explorar mostró ofertas y Empu, Publicar abrió el formulario y la ubicación mostró cartografía real de Arequipa con crédito compacto. El botón externo abrió una aplicación de mapas. No se observaron excepciones fatales en el proceso; hubo avisos transitorios de DNS de Firestore y luego el teléfono resolvió el host.

El proveedor anónimo de Firebase desarrollo estaba desactivado. Se habilitó únicamente `signIn.anonymous.enabled`, sin cambio de facturación. Una identidad temporal obtuvo sesión (HTTP 200), leyó una oportunidad publicada (200), recibió 403 al intentar leer un perfil ajeno y se eliminó tras la comprobación. No se borró la sesión del Redmi. La lectura administrativa del resumen encontró ocho oportunidades, ninguna con requisitos confirmados, tres con candidaturas activas y cero listas para la IA de empresa. Siguen pendientes: recorrido completo de dos cuentas en teléfono, postulación/retirada/CV y resumen de candidatos con sesión autorizada. No se ejecutaron baterías unitarias por la instrucción vigente del usuario.

## Prioridad 2 · recuperación excepcional de eliminación

3 de diciembre de 2026, rama `codex/priority2-deletion-recovery`. La revisión de retiro confirmó que la app revoca el permiso de CV en Supabase antes de cambiar la postulación a `withdrawn` y borrar el metadato de Firestore; las reglas impiden a la empresa volver a leer ese metadato tras el retiro. Falta comprobarlo con las tres cuentas de prueba y recordar que un PDF ya descargado fuera de la app no puede recuperarse del dispositivo receptor.

Se añadió `tools/recover-account-deletion.cjs` para el caso excepcional de una eliminación interrumpida después de limpiar los datos y vencer el JWT. Es de solo lectura salvo `--apply`; exige tarea en etapa 5, perfil ausente y bloqueo vencido antes de borrar la identidad restante y cerrar la tarea. No se ejecutó sobre ninguna cuenta ni se declaró probada la ausencia de huérfanos. Los demás riesgos de privacidad siguen abiertos hasta las comprobaciones entre cuentas y una eliminación completa de prueba.

## Prioridad 3 · borrador recuperable de candidatura

3 de diciembre de 2026. `ApplicationDraftStore` guarda localmente presentación y respuestas por UID y oportunidad. No conserva el PDF, aprobación, disponibilidad ni identificador de envío: al regresar la persona debe elegir el CV y revisar condiciones actualizadas. El cierre ahora distingue «Guardar y cerrar» y «Descartar borrador»; un envío confirmado limpia el borrador. `compileDemoKotlin` pasó en 54 s. Falta ensayo de cierre forzado en teléfono; no se afirma recuperación física ni seguridad de cifrado local. La evaluación de 20 CV, 30 ofertas y 40 comparaciones continúa pendiente por la instrucción de reservar pruebas para el final.

## Prioridad 4 · adaptador PDF fuera del ViewModel

3 de diciembre de 2026, rama `codex/priority4-architecture`. `ResumeQualityViewModel`, `ResumeImportViewModel` y `CareerDetailsViewModel` dejaron de recibir `Context` directamente. El conteo y lectura de PDF y las preferencias locales de foto pasan por interfaces con adaptadores Android creados en sus fábricas. Se conservan los estados y mensajes. `compileDemoKotlin` pasó en 1 min 5 s tras los tres cambios. Siguen pendientes operaciones Android en algunas pantallas y el estado interno heredado de oportunidades. No se corrieron pruebas unitarias ni recorridos físicos por la decisión de hacerlos al final.

## Prioridad 5 · paquete arm64 y repositorio

3 de diciembre de 2026, rama `codex/priority5-package-repository`. La APK universal anterior dedica 30,870,076 bytes comprimidos a `lib/`, sobre todo cuatro ABI de Rive. Se añadió `-PtuempujeDemoAbi=arm64-v8a` como opción de empaquetado sin cambiar la compilación universal. `assembleDemo` con esa opción pasó en 5 min 12 s, incluidos R8 y lint vital. El APK resultante mide 25,547,558 bytes, contiene solo `arm64-v8a`, y su ZIP no tiene errores; SHA-256: `71DEC0C3244009A6C69275464848E9D8921D9520EAAF346F16780A01E6144E22`. Quedó en `entregables/TuEmpuje-prioridades1-5-arm64-demo.apk`, fuera de Git. No se instaló porque ADB no ve ningún dispositivo ahora. No se ejecutaron baterías unitarias o físicas por la preferencia de hacerlas con el usuario al final.

Quedan límites operativos: `main` público no contiene estos commits y no se hará push ni merge por la regla vigente; CI remoto no ha corrido esta base; la APK sigue firmada para demo y mantiene `versionCode=1`. Las evaluaciones de IA, CV con tres cuentas, avisos push entre teléfonos, eliminación sin huérfanos, 18 combinaciones visuales, accesibilidad y medición de fluidez son la ronda final con personas/dispositivos. El resumen privado de candidatos necesita un caso con requisitos confirmados; no se debe fabricar una prueba sobre candidaturas actuales.

### Integración del repositorio solicitada posteriormente

El usuario pidió completar la integración mediante revisión y CI. La primera ejecución local encontró pruebas desactualizadas: la API REST usa un lote Firestore que el simulador no ofrecía, una cuenta publicadora de prueba no estaba aprobada, el perfil permite nacionalidad vacía y los requisitos se guardan junto con la actualización de la oferta. Se alinearon los simuladores y las pruebas con esos contratos sin relajar las reglas de producción. Las reglas pasaron 73/73, moderación 5/5, eliminación 4/4 y la API REST 1/1. Android pasó `testDebugUnitTest` (120 pruebas) después de incluir JSON real en la JVM de pruebas y respetar el intervalo de sugerencias de Empu. `lintDebug` pasó en 5 min 44 s. Sigue el aviso de funciones Gradle obsoletas antes de Gradle 9; no bloquea esta versión. La revisión remota se registrará al finalizar.

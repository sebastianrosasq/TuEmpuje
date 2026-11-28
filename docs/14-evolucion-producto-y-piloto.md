# Evolución de producto: de MVP a piloto real

**Estado:** hoja de ruta de producto. Este documento guarda hipótesis, decisiones por validar y prioridades; no declara una función como terminada solo por estar aquí.

## Propósito

TuEmpuje ya demuestra el recorrido principal de una oportunidad: cuenta, publicación, búsqueda, postulación, selección, conversación, cierre y experiencia. También incluye perfil, CV, bitácora, temas visuales, Empu y datos ficticios para las demostraciones.

La siguiente etapa no consiste en añadir pantallas sin relación. El objetivo es transformar esas capacidades en una experiencia que una persona joven pueda entender en minutos y que un negocio pueda usar con confianza:

```text
Descubrir → entender la oportunidad → postular con control → seguir el resultado
     ↑                                                             ↓
mejorar el perfil, CV y experiencias ← obtener una primera experiencia
```

## Diagnóstico

La cobertura funcional del MVP es alta, pero la percepción de madurez del producto es menor. La causa no es una falta de estilos ni de opciones de personalización: es que las acciones de mayor valor todavía no se concentran en un plan claro para cada tipo de cuenta.

| Dimensión | Estado actual | Brecha para piloto real |
|---|---|---|
| Recorrido base | Publicar, descubrir, postular, seleccionar y cerrar están disponibles. | Mostrar la siguiente acción y el avance de forma inequívoca. |
| Persona que busca trabajo | Perfil, CV, bitácora, filtros, guardados y actividad. | Convertirlos en una estrategia visible de búsqueda y crecimiento. |
| Negocio o profesional | Perfil, publicación y consulta de candidatos. | Darle una bandeja de contratación, identidad y señales de confianza. |
| CV | Borradores, PDF, plantillas y asistencia. | Adaptación por oportunidad, palabras clave verificables, versiones y formato legible por ATS. |
| Datos | Datos ficticios controlados para demostración. | Fuente, licencia, vigencia, deduplicación y trazabilidad de ofertas reales. |
| Confianza | Reglas, reportes, bloqueo, referencias y solicitud de eliminación. | Operación humana, verificación proporcional y prevención de fraude antes de abrir el servicio. |
| Operación | Entorno de desarrollo y herramientas administrativas locales. | Observabilidad, soporte, procedimientos y entorno de producción separado. |

La meta de un piloto no es prometer empleos ni compensaciones garantizadas. Es comprobar que las personas entienden las condiciones, postulan con control y reciben una respuesta trazable de una contraparte identificable.

## Estado comprobable del incremento actual

La siguiente tabla distingue lo implementado en Android de lo que exige una fuente, operación o revisión externa. No se marca una capacidad como lista para producción cuando aún depende de una persona, un servidor o una autorización de terceros.

| # | Frente | Estado en la aplicación | Límite que permanece visible |
|---|---|---|---|
| 1 | Tu próximo impulso | Implementado para persona y cuenta de empresa, con una única acción prioritaria. | La recomendación explica coincidencias de texto; no predice contratación. |
| 2 | Seguimiento | Implementado con etapas, próxima acción, comprobante y notas privadas por postulación. | Las notas permanecen en el dispositivo de la persona. |
| 3 | Perfil de quien publica | Implementado con identidad declarada, rubro, descripción y advertencia de confianza. | No inventa verificación, RUC, calificaciones ni tiempo de respuesta. |
| 4 | Postulación con contexto | Implementado con revisión de perfil, CV opcional, consentimiento y comprobante en Actividad. | El archivo adjunto conserva el límite actual documentado y no se comparte fuera del aviso. |
| 5 | Búsquedas guardadas | Implementado con filtros, recuento de resultados nuevos, pausa individual y aviso periódico local. | La frecuencia depende de WorkManager y ahorro de batería; no es una alerta push inmediata. |
| 6 | Centro de contratación | Implementado en Explorar para cuentas que publican, junto con candidatos y estados en Actividad. | Las acciones de alto impacto siguen verificadas por reglas y datos compartidos. |
| 7 | Mi impulso | Implementado como registro privado que puede alimentar el borrador de CV. | No se presenta como red social ni publica entradas sin decisión de la persona. |
| 8 | Identidad visual | Implementados los temas seleccionados, modo claro/oscuro, estados vacíos, fondos opcionales y Empu con reducción de movimiento. | El contenido y la acción principal conservan prioridad sobre efectos visuales. |
| 9 | Confianza y operación | Reportes, bloqueo, referencias, términos y solicitud de eliminación existen en el producto. | La revisión humana, el soporte con SLA y el entorno de producción no pueden automatizarse desde la APK. |
| 10 | CV por oportunidad | Implementado con CV base, copias por oportunidad, revisión explicable, PDF y formato Harvard / ATS de una columna. | No promete compatibilidad universal con ATS ni rellena experiencia no demostrada. |
| 11 | Coincidencia explicable | Implementada a partir de intereses y términos presentes en perfil y oportunidad. | No usa una puntuación opaca ni decide quién debe ser seleccionado. |
| 12 | Fuentes externas | Modelo y pantalla listos para procedencia, vigencia y postulación externa. | Falta acordar una API o aliado autorizado y mantener la clave fuera de Android. |
| 13 | Frescura y calidad | Modelo listo para fecha de actualización, vigencia, fuente y cierre; la UI los diferencia. | La deduplicación e importación periódica requieren trabajo de servidor. |
| 14 | Prevención de riesgos | Reportar, bloquear, ocultar datos y advertencias de seguridad están integrados. | La moderación real necesita responsables y un procedimiento de atención. |
| 15 | Calidad operable | Pruebas unitarias, compilación, lint, estados de red y avisos locales están incorporados. | Crash reporting, alertas operativas y revisión TalkBack deben configurarse para producción. |
| 16 | Privacidad y eliminación | Borradores y notas se separan por cuenta; el flujo de eliminación y sus condiciones están presentes. | Se debe completar el procesamiento administrativo y la política de retención antes de abrir cuentas reales. |
| 17 | Métricas de piloto | Se documentan métricas de activación, calidad y seguridad sin guardar textos de CV o mensajes. | La recolección solo se habilita con aviso, consentimiento, minimización y configuración de producción. |

## Los nueve frentes ya priorizados

### 1. Inicio personalizado: «Tu próximo impulso»

**Problema:** Explorar muestra oportunidades, pero no siempre explica cuál es la acción más útil para la persona en ese momento.

**Propuesta:** la primera sección de Explorar debe convertirse en un resumen ligero y accionable, no en otro tablero saturado:

- oportunidades que coinciden con habilidades, zona, modalidad y disponibilidad;
- una acción pendiente, por ejemplo completar una habilidad, terminar el CV o revisar una respuesta;
- una sola acción principal por estado;
- una explicación breve y honesta de por qué se recomienda una oportunidad;
- para empresa, el equivalente sería «Postulantes nuevos», «Publicación por completar» o «Vacante próxima a cerrar».

**Criterio:** no mostrar porcentajes de coincidencia opacos ni afirmar que alguien “es ideal” sin evidencia. La recomendación debe poder explicarse con datos que el usuario puede editar.

### 2. Seguimiento de postulaciones como tablero de decisiones

**Problema:** Actividad conserva estados, pero no ayuda todavía a priorizar ni a saber qué hacer después.

**Propuesta:** una vista de seguimiento con etapas comprensibles: guardada, en preparación, postulada, conversación, coordinando, seleccionada, finalizada, no seleccionada y archivada. Cada tarjeta debe presentar fecha, última actualización, próxima acción y una nota privada opcional.

La referencia no es copiar LinkedIn, sino adoptar el principio de no abandonar una candidatura en una lista plana. LinkedIn organiza oportunidades guardadas y postuladas por etapas y permite notas y seguimiento. [LinkedIn Job Tracker](https://www.linkedin.com/help/linkedin/answer/a8684146)

### 3. Perfil público de empresa o profesional y señales de confianza

**Problema:** la tarjeta de una oportunidad no comunica suficientemente quién ofrece el trabajo ni qué puede esperar la persona al interactuar.

**Propuesta:** una ficha pública diferenciada del perfil privado con nombre, logo o avatar, rubro, descripción corta, distrito o zona aproximada, oportunidades activas, fecha de ingreso y políticas visibles. Para empresas, mostrar RUC o estado de verificación solo si existe una comprobación real; para profesionales, evitar etiquetas que parezcan una certificación oficial.

**No hacer:** inventar estrellas, “empresa segura”, tiempo de respuesta o verificación. Inicialmente se puede usar lenguaje honesto: «perfil completado», «publicó X oportunidades» o «identidad aún no verificada».

### 4. Postulación con contexto y comprobante

**Problema:** postular debe sentirse como una decisión informada, no como un botón final.

**Propuesta:** antes de enviar, mostrar el CV o perfil que se compartirá, disponibilidad, mensaje breve, condiciones principales y una confirmación clara. Al terminar, emitir una vista de comprobante con el estado, la fecha, la información que se compartió y la siguiente acción.

Los campos reutilizables pueden reducir trabajo repetido, pero siempre deben ser editables antes del envío. LinkedIn aplica el mismo principio para respuestas y CV guardados. [Datos de postulaciones guardados](https://www.linkedin.com/help/linkedin/answer/a507694/save-your-job-application-information)

### 5. Búsqueda guardada, alerta y descubrimiento progresivo

**Problema:** los filtros resuelven una consulta puntual, pero la búsqueda de empleo es recurrente.

**Propuesta:** permitir guardar una combinación de términos y filtros, elegir una frecuencia de aviso, pausar la alerta y ver resultados nuevos desde la última consulta. Añadir sugerencias mientras se escribe y accesos rápidos: cerca de mí, sin experiencia previa, por jornada, remoto, esta semana y por proyecto.

Las alertas nacen de una búsqueda concreta; no deben convertirse en notificaciones genéricas. LinkedIn también las configura desde los criterios activos de búsqueda. [Alertas de empleo](https://www.linkedin.com/help/linkedin/answer/a508396)

### 6. Centro de contratación para empresas

**Problema:** publicar una oportunidad está resuelto, pero contratar sigue siendo una secuencia distribuida entre varias pantallas.

**Propuesta:** para una empresa o profesional, reunir en Actividad: avisos activos, candidatos nuevos, candidaturas en conversación, personas seleccionadas, vacantes cubiertas y próximas fechas. Incluir filtros y acciones por lote únicamente cuando sean seguras, por ejemplo archivar una publicación cerrada.

El perfil de una persona no debe revelar más datos de los estrictamente necesarios antes de una selección o conversación autorizada.

### 7. Evolucionar la bitácora a «Mi impulso»

**Problema:** la bitácora ya es valiosa, pero permanece como una función aislada.

**Propuesta:** convertirla en la evidencia privada de progreso de la persona:

1. registrar un proyecto, una experiencia informal o un trabajo confirmado;
2. describir tareas, herramientas, aprendizajes y habilidades demostradas;
3. elegir qué experiencia puede entrar a un CV o postulación;
4. sugerir oportunidades relacionadas con habilidades elegidas;
5. mostrar una línea de tiempo privada de experiencias y logros.

Esto ayuda especialmente a quienes aún no tienen empleo formal, sin convertir la aplicación en una red social ni premiar actividad vacía. La persona conserva control sobre la visibilidad de cada entrada.

### 8. Identidad visual con contenido real

**Problema:** los temas Prisma, Pulso, Horizonte y Flujo ya aportan personalidad; sumar más temas no aumentará por sí solo el valor percibido.

**Propuesta:** usar el sistema visual actual para mostrar datos con identidad: logos autorizados de empresas, avatares, portadas sobrias, ilustraciones de estado vacío, tarjetas con jerarquía variable y una densidad de información adecuada. Empu debe acompañar hitos, estados vacíos y orientación, no competir con datos críticos.

**Regla:** la oportunidad, la compensación declarada, la fecha, la modalidad y la acción principal siempre tienen prioridad visual sobre efectos de vidrio, fondos animados o la mascota.

### 9. Confianza, operación y preparación de lanzamiento

**Problema:** los controles de producto existen en parte, pero un servicio real requiere responder a incidentes y medir calidad en producción.

**Propuesta:** consolidar un procedimiento de moderación, soporte, privacidad, eliminación, trazabilidad de decisiones, respaldo, monitoreo de errores y despliegue. La solicitud de eliminación ya no debe depender de que una persona recuerde ejecutar una herramienta sin un control de seguimiento.

El estándar OWASP MASVS cubre almacenamiento, autenticación, red, interacción con la plataforma y privacidad; debe servir de lista de verificación de seguridad móvil, no como sello automático. [OWASP MASVS](https://mas.owasp.org/MASVS/02-Frontispiece/)

## Capacidades adicionales detectadas

### A. Estudio de CV por oportunidad

Esta es la ampliación de mayor impacto para el usuario joven. No se debe limitar a “generar un PDF bonito”.

#### Formatos que conviene ofrecer

| Formato | Cuándo usarlo | Restricción |
|---|---|---|
| **ATS / académico de una columna** | Postulaciones por portales, primer empleo, empresas y convocatorias formales. | Sin tablas, barras de nivel, dos columnas ni información crítica dentro de imágenes. |
| **Profesional esencial** | Servicios, atención al cliente, ventas, administración y perfiles generales. | Tipografía sobria, jerarquía clara y una página cuando el contenido lo permita. |
| **Creativo con control** | Diseño, fotografía, audiovisual u oportunidades donde el portafolio sea relevante. | Mantener una versión ATS paralela; el diseño no sustituye texto seleccionable. |
| **Por oportunidad** | Cuando la persona va a postular a un aviso concreto. | Crear una copia del borrador general; nunca sobreescribirlo sin confirmación. |

El formato llamado popularmente “Harvard” debe presentarse en TuEmpuje como **ATS / estructura académica**, salvo que se revise específicamente la autorización para usar esa denominación o una plantilla exacta. Lo importante es el principio: jerarquía simple, experiencia reciente primero, viñetas de acciones y resultados, y texto que el lector y un sistema de selección puedan leer. La guía de Harvard enfatiza describir experiencia, habilidades y resultados desde la posición más reciente. [Harvard Career Services](https://cdn-careerservices.fas.harvard.edu/wp-content/uploads/sites/161/2024/07/resume-bullets.pdf)

#### Palabras clave sin inventar experiencia

Para cada oportunidad, Empu puede construir una matriz visible:

| Grupo | Acción de Empu | Control de la persona |
|---|---|---|
| Competencias requeridas | Extrae habilidades, herramientas, modalidad y tareas de la oportunidad. | Marca cuáles domina, conoce en formación o no posee. |
| Palabras clave | Sugiere expresiones que ya están respaldadas por perfil, bitácora, cursos o experiencia. | Elige las que se incorporan; ninguna se añade en silencio. |
| Brechas | Señala una habilidad solicitada que no figura en sus datos. | Puede dejarla fuera, escribir un aprendizaje real o buscar una alternativa. |
| Viñetas | Propone «acción + contexto + resultado», dejando pendiente un resultado desconocido. | Revisa, corrige y aprueba cada viñeta. |
| Revisión final | Comprueba datos de contacto, fechas, secciones vacías y legibilidad. | Decide exportar o guardar como borrador. |

El asistente no debe prometer compatibilidad con todos los ATS, puntuar a una persona ni rellenar logros que no le proporcionó. La propuesta ganadora es una comparación explicable entre la oportunidad y evidencia que ya pertenece a la persona.

#### Gestión real de documentos

- conservar un CV base y versiones adaptadas, con nombre, oportunidad asociada y fecha;
- previsualizar antes de compartir; distinguir “guardado en el dispositivo” de “adjunto que verá el empleador”;
- permitir exportar PDF y, cuando sea pertinente, un formato textual que pueda editarse;
- manejar vencimiento, borrado, descarga, permisos y fallos de subida sin perder el borrador;
- resolver el almacenamiento privado de archivos antes de aceptar CV de tamaño normal. El límite actual de adjuntos no debe presentarse como una solución definitiva.

### B. Oportunidades reales: estrategia de fuentes, no scraping

No se encontró en la información pública consultada una API abierta del portal estatal **Empleos Perú** para importar sus vacantes. El portal sí permite a mayores de edad buscar empleo por tipo, lugar y distancia. [MTPE: Empleos Perú](https://www.gob.pe/23475-buscar-trabajo-en-el-portal-empleos-peru) Por tanto, se debe pedir convenio o permiso antes de importar o republicar su contenido.

La estrategia sostenible es escalonada:

| Fase | Fuente | Interacción permitida | Condición técnica y de producto |
|---|---|---|---|
| 1 | Publicaciones directas de negocios y profesionales en TuEmpuje | Postulación interna. | Moderación, expiración y trazabilidad propias. |
| 2 | Aliados locales: institutos, universidades, negocios y ONG | Importación mediante CSV, panel o API acordada. | Consentimiento de la entidad, responsable y fecha de caducidad. |
| 3 | Agregadores con API y licencia | Mostrar la oferta con fuente y abrir postulación externa. | Servidor intermediario, clave fuera de Android, atribución y eliminación al vencer. |
| 4 | Bolsas de empresas que autoricen integración | Consultar el aviso y, con credenciales de la entidad, postular de forma integrada. | Contrato técnico, protección de CV y consentimiento específico. |

#### Opciones que vale la pena evaluar

1. **Adzuna API.** Ofrece búsqueda, categorías, histogramas salariales y empresas; entrega una clave gratuita sin datos de pago, pero sus términos exigen atribución y deben revisarse para cada país y caso de uso. Primero se debe comprobar cobertura útil para Perú, idioma, frescura y licencia antes de diseñar una pantalla. [Documentación](https://developer.adzuna.com/docs/search) y [términos](https://developer.adzuna.com/docs/terms_of_service).
2. **Jooble REST API.** Documenta una cuota gratuita de 100 consultas diarias por clave y por país. Puede servir para un experimento de lectura, no como fuente única de un producto. La clave y las peticiones deben vivir en un backend; se valida cobertura de Perú, condiciones comerciales y atribución antes de mostrar resultados. [Jooble REST API](https://jooblehelpcenter.freshdesk.com/en/support/solutions/articles/60001448238-rest-api-documentation)
3. **Jobicy.** Alternativa complementaria para oportunidades remotas recientes; no resuelve por sí sola el foco local de primeros empleos. [API pública de Jobicy](https://github.com/Jobicy/remote-jobs-api)
4. **Greenhouse y Lever.** Son adecuados cuando TuEmpuje acuerda integrar la bolsa de una empresa concreta. Greenhouse permite consultar su bolsa pública y, con una integración autorizada, enviar una postulación; sus propias guías indican que la clave de aplicación debe pasar por el servidor, nunca quedar en el cliente. [Greenhouse Job Board API](https://docs.greenhouse.io/job-board) y [Lever Postings API](https://hire.lever.co/developer/documentation).

#### Arquitectura mínima para datos externos

```text
Proveedor autorizado / API
            ↓
Importador de servidor programado
            ↓ normaliza, deduplica, expira y conserva procedencia
Catálogo de oportunidades de TuEmpuje
            ↓
Android: muestra fuente, fecha, modalidad y destino de postulación
```

Cada oportunidad externa debe almacenar `source`, `sourceUrl`, `sourceId`, `fetchedAt`, `validThrough`, `licencia o atribución`, `applyMode` y un estado de vigencia. Una oferta externa se abre en la fuente original salvo que exista una autorización expresa para recibir la postulación. Nunca se debe enviar CV, teléfono o datos de la cuenta a un tercero sin una confirmación específica del usuario.

No se recomienda extraer por scraping resultados de LinkedIn, Bumeran, Computrabajo, Indeed o Google Jobs. No es una fuente estable, puede infringir condiciones y no resuelve la responsabilidad sobre ofertas expiradas o datos de candidatos.

### C. Calidad y frescura de las oportunidades

Para que una bolsa parezca real, hace falta más que cargar avisos:

- fecha de publicación, fecha de cierre y estado visible;
- deduplicación por empresa, título, ubicación, descripción y fuente;
- renovación explícita y retiro automático al vencer;
- distinguir oferta directa, oferta de aliado e importada;
- compensación declarada frente a estimada, con moneda y unidad; nunca convertir estimaciones en montos ofrecidos;
- detección de campos esenciales ausentes antes de publicar;
- zona aproximada antes de iniciar contacto cuando revelar una dirección exacta pueda crear un riesgo;
- historial de cambios del aviso y aviso a candidatos si cambian compensación, tarea, fecha o modalidad.

Para una futura web pública, el modelo de datos ya debe recoger lo necesario para páginas de oferta indexables. Google exige información estructurada como organización contratante, fecha de publicación, vigencia, ubicación y remuneración cuando corresponda para la experiencia de `JobPosting`; no debe aplicarse marcado a una página de lista que contenga varias ofertas. [Google JobPosting](https://developers.google.com/search/docs/appearance/structured-data/job-posting)

### D. Confianza y prevención de riesgos

La plataforma conecta personas que todavía no se conocen, por lo que esta área es central, no un añadido visual:

- reglas claras de contenido prohibido, trabajos peligrosos, cobros al postulante, suplantación, discriminación y contacto fuera de contexto;
- clasificación de riesgo al publicar: presencial, manejo de dinero, menores, sustancias, conducción, herramientas peligrosas o requisitos regulados; la clasificación informa controles, no reemplaza una evaluación humana;
- ocultar documento, teléfono, correo y dirección exacta hasta la etapa que el usuario autorice;
- verificación proporcional de empresa o profesional: declaración, RUC revisado, dominio corporativo o revisión manual, diferenciando siempre “declarado” de “verificado”;
- límite de mensajes iniciales y protección contra spam; bloqueo, reporte y conservación de evidencia bajo política;
- evidencia y motivo de moderación, apelación básica y plazos de respuesta publicados;
- guía visible de seguridad para una primera reunión presencial.

La Ley peruana de Protección de Datos Personales reconoce la protección de datos como derecho fundamental, y el reglamento vigente desde 2025 exige medidas y procedimientos de gestión de accesos. Esto requiere una revisión legal especializada antes del lanzamiento; este documento no constituye asesoría legal. [Ley N.º 29733](https://www.gob.pe/institucion/congreso-de-la-republica/normas-legales/243470) y [compendio ANPD](https://cdn.www.gob.pe/uploads/document/file/9231033/7575393-compendio_proteccion_datos_personales.pdf).

### E. Plataforma operable, medible y accesible

Antes de abrir el servicio se necesitan capacidades internas que el usuario no ve de inmediato:

| Área | Necesidad | Resultado esperado |
|---|---|---|
| Observabilidad | Crash reporting, errores no fatales, ANR, eventos de embudo y alertas. | Detectar una pantalla rota antes de que afecte a muchas personas. |
| Analítica responsable | Eventos mínimos: registro, perfil completado, publicación, vista, postulación, conversación y cierre. | Medir activación y calidad sin registrar texto de CV o mensajes privados. |
| QA | Pruebas de flujos críticos, permisos, red lenta, doble toque, cambio de orientación, texto grande, TalkBack y dispositivos físicos. | Evitar que una actualización rompa publicar, postular o recuperar acceso. |
| Accesibilidad | Semántica Compose, orden de foco, contraste, tamaño, reducción de movimiento y controles alternativos a gestos. | Una persona puede usar la app sin depender de color, animación o visión precisa. |
| Lanzamiento | Ambientes separados, firma de producción, respaldo, rollback, catálogo de versiones y soporte. | No mezclar la demostración con usuarios reales. |
| Notificaciones | Push para hechos relevantes, preferencias por tipo y agrupación. | Avisar de un cambio de estado sin acosar al usuario. |

Firebase Crashlytics puede registrar cierres, errores no fatales y ANR en Android; debe configurarse con minimización de datos y aviso de privacidad. [Crashlytics para Android](https://firebase.google.com/docs/crashlytics/android/get-started) Las notificaciones reales requieren FCM y permiso de ejecución en Android 13 o superior. [FCM en Android](https://firebase.google.com/docs/cloud-messaging/android/get-started)

Google Play exige una opción clara de eliminación de cuenta para las aplicaciones que permiten crearla; TuEmpuje ya inició ese flujo y debe completar su operación, enlace web y declaración de datos antes de publicar. [Política de datos de Google Play](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en-GB)

## Prioridad recomendada

### Incremento 1 — Producto percibido, sin depender de terceros

1. Inicio «Tu próximo impulso» para persona y empresa.
2. Tablero de postulaciones y centro de contratación.
3. Perfil público de quien publica y señales de confianza honestas.
4. Estudio de CV: formato ATS/académico, palabras clave respaldadas, checklist y versiones por oportunidad.
5. Integrar la bitácora como «Mi impulso» en perfil, CV y recomendaciones.
6. Búsquedas guardadas y alertas internas antes de depender de notificaciones push.

### Incremento 2 — Datos de calidad y fuentes externas controladas

1. Modelo de procedencia, vigencia y `applyMode`.
2. Importador en servidor para un aliado o una sola API evaluada.
3. Etiqueta de origen, redirección externa y trazabilidad de importación.
4. Dedupe, expiración y control de calidad de oportunidades.
5. Piloto con aliados locales antes de escalar cobertura.

### Incremento 3 — Piloto protegido

1. Revisión humana de reportes, soporte y tiempos de respuesta.
2. Verificación gradual de quienes publican.
3. Almacenamiento privado de CV con límites realistas y retención definida.
4. Auditoría MASVS, pruebas de accesibilidad y dispositivos reales.
5. Crash reporting, analítica mínima, ambiente de producción separado, política de privacidad y condiciones revisadas.

### Fuera del alcance del producto

Pagos, retenciones, comisión, reembolsos y resolución económica de disputas no forman parte de TuEmpuje. La aplicación solo facilita información clara y coordinación responsable entre las partes.

## Decisiones que no deben posponerse indefinidamente

1. Definir qué dato de perfil puede ver cada parte en cada estado de una postulación.
2. Elegir una solución privada de almacenamiento de CV y una política de borrado.
3. Establecer responsables, frecuencia y procedimiento de moderación.
4. Separar definitivamente demostración, desarrollo y producción.
5. Acordar una primera fuente de oportunidades autorizada y medible, no una lista copiada de Internet.

## Métricas útiles para un piloto

No usar solo descargas o cuentas creadas. Medir, con consentimiento y datos agregados:

- porcentaje de perfiles que llegan a una primera búsqueda útil;
- porcentaje de publicaciones con todos los campos esenciales;
- tiempo hasta la primera postulación o respuesta;
- oportunidades vencidas o retiradas a tiempo;
- postulaciones que reciben un cambio de estado;
- conversaciones bloqueadas o reportadas y tiempo de resolución;
- CV creados, exportados y adaptados por oportunidad, sin conservar su contenido en analítica;
- trabajos finalizados confirmados y referencias voluntarias;
- fallos, ANR y abandono de formularios por versión.

## Criterio de salida para considerar un piloto real

TuEmpuje estará listo para un piloto limitado cuando:

1. una persona y una empresa pueden completar el recorrido entero en dispositivos reales;
2. cada oportunidad tiene origen, vigencia, condiciones y responsable identificables;
3. la persona controla su CV y los datos que comparte;
4. existe una ruta atendida de reporte, bloqueo, soporte y eliminación;
5. las reglas, operaciones sensibles, secretos y almacenamiento pasan una revisión de seguridad;
6. se monitorean errores y se puede revertir una versión;
7. se cuenta con términos, privacidad y revisión legal apropiada para el alcance local;
8. existe al menos un aliado o fuente autorizada de oportunidades reales.


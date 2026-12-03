# Pendientes guardados de TuEmpuje

Fecha de referencia: 2 de diciembre de 2026. Lista solicitada expresamente por el usuario para recuperarla más adelante. Resume los pendientes de la respuesta «qué nos falta con exactitud», después del cierre en `codex/10.6`.

## Cómo recuperar y mantener esta lista

Cuando el usuario diga «trae los pendientes», «recuerda los cambios pendientes» o algo equivalente, leer este documento y devolver la lista con su estado actualizado. No sustituirla por un plan antiguo ni volver a presentar como pendientes los elementos completados posteriormente. Marcar cada cierre con evidencia, fecha y commit cuando corresponda; conservar los IDs.

Guardar esta lista no autoriza empezar a implementarla. Se mantiene la instrucción de esperar indicaciones antes de iniciar la fase 11. Sin push ni merge a main. Las pruebas funcionales/unitarias/regresión siguen omitidas por decisión del usuario hasta que cambie esa instrucción; mantener compilación cuando haya código.

## A. Activaciones operativas

| ID | Pendiente | Estado de referencia y cierre necesario |
|---|---|---|
| A1 | Resumen de candidatos con IA (8.3) | Código, UI y contrato preparados, servicio no operativo. Configurar `GEMINI_API_KEY` y `GEMINI_MODEL` solo en servidor, desplegar endpoint y comprobar respuesta/permisos. La IA personal Firebase AI Logic continúa separada. |
| A2 | Responsable de moderación (9.5) | Panel publicado, sin responsable asignado. El usuario define la cuenta; autorizar su UID y comprobar reporte → decisión auditada. No asignar privilegios a una cuenta elegida por suposición. |
| A3 | Exploración sin cuenta (3.3) | Código preparado. Consulta administrativa devolvió 403; proveedor anónimo sin confirmar. Confirmar configuración y habilitarlo solo si está desactivado; verificar acceso público limitado y posterior registro. |

## B. Cierres funcionales y técnicos

| ID | Pendiente | Estado de referencia y cierre necesario |
|---|---|---|
| B1 | Comparación estructurada de condiciones (7.1) | Actualmente se muestran educación, ubicación, disponibilidad y experiencia para revisión; faltan valores comparables suficientes y un evaluador completo. Completar comparación con datos estructurados, sin convertir información ausente en incumplimiento ni otro distrito en incompatibilidad. |
| B2 | Reformulación del CV y presentación (5.5/7.2) | Adaptación actual conservadora: selecciona/organiza fragmentos literales y usa introducción fija. Completar reformulación más elaborada con hechos propios, citas y aceptación por sección, sin inventar logros o habilidades. |
| B3 | Borrador persistente de candidatura | Se conserva presentación y respuestas por cuenta y oportunidad en almacenamiento privado local; al volver se exige elegir otra vez el CV y revisar condiciones/disponibilidad. Falta comprobar el cierre forzado en teléfono y decidir si conviene cifrar el borrador local. |
| B4 | Recuperación excepcional de eliminación | `tools/recover-account-deletion.cjs` ofrece una ruta administrativa local, de solo lectura por defecto, únicamente si la tarea está en etapa 5, sin perfil y sin bloqueo activo. No se ha ejecutado sobre una cuenta real de prueba; falta comprobar eliminación completa y ausencia de huérfanos. |
| B5 | Limpieza efectiva de registros temporales | Hay campos `expiresAt`, pero por sí solos no borran datos. Definir y activar un mecanismo de limpieza con retención explícita, respetando la política sin facturación. |

## C. Fase 11: esperar indicaciones del usuario

| ID | Paso | Trabajo pendiente |
|---|---|---|
| C1 | 11.1 | Optimizar dibujo de Empu, reutilización de recursos y lecturas de animación; medir recomposiciones y rendimiento real. |
| C2 | 11.2 | Mejorar e interpolar expresiones faciales, cejas, párpados, boca y ojos. |
| C3 | 11.3 | Mejorar comportamiento, interrupciones, mirada, resortes y movimiento secundario de gorra/mochila; conservar continuidad visual. |
| C4 | 11.4 | Actualizar poses exportadas usando el mismo código de Empu tras los cambios; herramienta de exportación fuera de la APK final. |
| C5 | 11.5 | Completar microinteracciones, confirmaciones, respuesta táctil y esqueletos de carga. |
| C6 | 11.6 | En exploración: usuario eligió Rive; propuesta visual v1 generada el 2/12/2026, pendiente de revisión, sin cambios en app. Aplicar identidad visual conforme a las indicaciones pendientes; conservar Editorial, Impulso y Pasaporte, sus tres paletas y el Empu actual como base. |
| C7 | 11.7 | Revisar las 18 combinaciones interfaz × paleta × modo, accesibilidad/TalkBack y texto ampliado; registrar y corregir hallazgos. |

Empu, sus animaciones y las interfaces ya existen. Estos puntos son mejora y consolidación; no significan que haya que crearlos desde cero.

## D. Comprobación de recorridos implementados

El usuario pidió hacer las pruebas manualmente. Estos elementos son comprobaciones pendientes, no nuevas funciones que deban rehacerse automáticamente.

| ID | Comprobación pendiente |
|---|---|
| D1 | Postular, reintentar y retirar sin duplicados; revisar acceso al CV después del retiro. |
| D2 | Mensajes, bloqueos, entrevistas y notificaciones entre dos teléfonos. |
| D3 | CV, fotos y CUL con dueño, empresa receptora y tercera cuenta sin permiso. CUL y fotos permanecen privados; la empresa no debe adquirir acceso por existir una postulación. |
| D4 | Eliminar una cuenta completa y comprobar archivos, conversaciones y registros asociados; ausencia de datos huérfanos no demostrada todavía. |
| D5 | Actualizar desde una APK anterior sin perder guardados, búsquedas ni borradores; comprobar migración Room física. |
| D6 | Evaluar IA con 20 CV, 30 ofertas y 40 comparaciones; comprobar precisión, citas, minimización de datos y tiempos. Compilación o citas válidas por sí solas no acreditan esos resultados. |

## E. Entrega técnica

| ID | Pendiente | Condición |
|---|---|---|
| E1 | Generar APK actualizada | Mantener la instrucción de no entregar otra APK antes de cerrar el maestro salvo nueva petición explícita. |
| E2 | Medir arranque, memoria y fluidez | Requiere dispositivo y medición, no una estimación por el código. |
| E3 | Integración, GitHub y CI | Commits locales disponibles. Push/merge siguen sin autorización; no limpiar ramas no integradas ni reescribir historial. |

## F. Después del maestro

| ID | Pendiente |
|---|---|
| F1 | Conseguir e incorporar oportunidades reales mediante fuentes autorizadas; revisar Careerjet/Jooble desde servidor, claves, duplicados y vencimientos. Sin scraping ni secretos en Android. |
| F2 | Comprobar y completar el flujo con fuentes externas, distinguiendo claramente postulación fuera de TuEmpuje de candidatura gestionada dentro de la app. |
| F3 | Cerrar operación de privacidad, retención, atención y producción antes de abrir a usuarios reales. Sin pagos dentro de la app conforme a la decisión vigente. |

## Evidencia existente que se conserva

Última compilación del cierre: correcta (50 s). Reglas/índices Firestore y cuatro servicios privados desplegados. Buckets privados y políticas configurados; Security Advisor sin hallazgos en nivel warning/error. Ninguna de estas comprobaciones acredita por sí sola el cierre de los pendientes anteriores.

Referencias: `docs/23-plan-maestro-final.md`, `docs/25-cierre-implementacion-fase10.md`, `docs/TAREAS.md` y `docs/CONTINUIDAD.md`.

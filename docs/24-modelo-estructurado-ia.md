# Modelo estructurado para Empu — paso 4.1

Fecha: 2 de diciembre de 2026. Propuesta concreta registrada antes de implementar. El usuario sustituyó las aprobaciones intermedias por la instrucción de completar el maestro sin consultas. Esto no acredita revisión humana del modelo ni validación en servicio.

## Decisiones

Cada dato conserva origen y evidencias. DECLARED, CV y JOURNAL describen procedencia, no identidad verificada. CONFIRMED se permite exclusivamente cuando existe una postulación completada y confirmada por la persona en TuEmpuje. La IA propone; la persona acepta cada elemento antes de persistir. Nunca se infieren empresas, fechas, certificaciones o habilidades ausentes.

Los textos anteriores del perfil permanecen sin borrar. La migración crea un bloque DECLARED solo si no existen experiencias estructuradas y usa un identificador estable para no duplicarlo. El texto se conserva completo en tareas divididas en fragmentos, sin inventar un cargo. No convierte automáticamente habilidades libres en habilidades acreditadas.

## Entidades v1

| Entidad | Campos |
|---|---|
| Experience | id, role (120), organization (100), start/end opcionales YYYY-MM, current, tasks (hasta 8 × 500), achievements (8 × 500), skillIds (8), evidenceIds (8), origin, sourceId (160), schemaVersion=1, createdAt/updatedAt |
| Education | id, institution (160), program (160), status (sin indicar/en curso/completado/incompleto), start/end opcionales, description (1000), evidenceIds (8), origin, schemaVersion y marcas de tiempo |
| Skill | id, name (80), level opcional declarado por la persona, evidenceIds (8), origin, schemaVersion y marcas de tiempo |
| Evidence | id, sourceType (CV_TEXT/JOURNAL/REFERENCE/CONFIRMATION/DECLARED), sourceId (160), quote (1000), sourceHash opcional SHA-256, schemaVersion y marcas de tiempo |
| Requirement | id, text (500), kind MUST/NICE, category SKILL/EXPERIENCE/EDUCATION/AVAILABILITY/LOCATION/DOCUMENT, evidenceExpected (500), sourceQuote (1000), confirmedByPublisher, schemaVersion y marcas de tiempo |

Las fechas vacías representan desconocido. No se completan por aproximación. Las listas y textos tienen límites explícitos para permitir validación completa de todos los elementos en reglas, sin comprobar solo el primero. Los identificadores de evidencias se validan como referencias del perfil; la comparación debe resolverlos y no confiar en texto generado sin fuente.

## Almacenamiento y permisos

- `users/{uid}/experiences`, `education`, `skills`, `evidence`: privados, dueño lee/escribe; no lectura general por empresas. Las operaciones comprobables de confirmación se contrastan con `opportunities/{sourceId}/applications/{uid}`.
- `users/{uid}/careerMetadata/legacyMigration`: marcador de importación; no sustituye los datos originales.
- `opportunities/{id}/requirements`: autor escribe requisitos confirmados; personas autenticadas (incluido visitante) leen solo con oferta publicada; el autor también consulta borradores/revisión.
- La empresa receptora recibe únicamente una instantánea seleccionada al postular. En la fase 7 se añadirá la instantánea bajo la postulación y sus reglas. No se abrirá el perfil privado completo para simplificar el acceso.
- El retiro revoca el acceso a datos compartidos conforme al flujo de CV; las futuras lecturas del servidor deben comprobar estado vigente y titular de la oferta. No almacenar URL pública, claves ni datos de terceros en cachés compartidas.

## Contratos para las siguientes fases

1. Extraer texto del PDF y minimizar datos personales antes de IA.
2. Cada elemento propuesto incluye cita; se descarta si la cita normalizada no aparece en la fuente. Una cita existente no demuestra por sí sola que una interpretación sea correcta: revisión humana obligatoria.
3. La aceptación guarda solo los elementos elegidos y su fuente, no toda la respuesta del modelo.
4. Coincidencia por requisito: MEETS, PARTIAL, NOT_STATED, CONFLICT. Ausencia de evidencia nunca equivale a incumplimiento. Sin porcentaje opaco.
5. Revisión de candidatos solo en servidor, por el dueño de la oferta, sin datos protegidos, ordenamiento ni decisión automatizada.

## Límites de esta propuesta

No acredita extracción de 20 CV, evaluación de 40 pares, rendimiento en dispositivo ni seguridad desplegada. Esos resultados no se asumirán a partir de compilación. Las funciones externas pueden requerir secretos y configuración real, que se registrarán aparte. Se conservan Firebase AI Logic, Firebase Auth, Firestore y Supabase privado, sin activar facturación.

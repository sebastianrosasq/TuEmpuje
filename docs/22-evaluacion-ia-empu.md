# Evaluación crítica del alcance de la IA de Empu

Fecha: 1 de diciembre de 2026 · Base: rama `codex/t1-assistant-viewmodel` (T1 completada).

Responde a la propuesta de 11 funciones para Empu. Análisis sin considerar plazos. Se separa lo **comprobado en código** de las **recomendaciones**.

---

## 1. Criterio de valor

Una función de IA se justifica solo si cumple las cuatro condiciones:

1. **La entrada es texto libre o un documento** que las reglas no pueden interpretar.
2. **La salida necesita lenguaje adaptado** a la persona o a la oferta.
3. **Ahorra tiempo o mejora el resultado de la postulación** de forma medible, no solo porque «parece inteligente».
4. **Un error es tolerable** porque la persona revisa antes de que tenga efecto.

Redactar una publicación que se puede escribir igual a mano en un minuto cumple 1 y 2, pero apenas cumple 3. Leer un CV en PDF y convertirlo en un perfil útil cumple las cuatro.

---

## 2. Estado actual (comprobado en código)

| Pieza | Qué hace | Limitaciones |
|---|---|---|
| `EmpuAssistant.draftOpportunity` | Convierte una descripción en título, tareas, requisitos y preguntas | Duplica lo que ya hace el formulario con plantillas. Los requisitos salen como **texto libre**, así que no sirven para comparar |
| `EmpuAssistant.reviewResumePdf` | Envía el PDF completo (hasta 4 MB) a Gemini y recibe 5 textos: resumen, habilidades, experiencia, educación y preguntas | **Sin estructura** (no hay cargo, lugar, fechas ni logros por experiencia). **Límite de 1.536 tokens de salida**: un CV largo se corta. Sin cita de origen. Al no haber texto fuente, el filtro anti-invención **solo quita contactos**: no puede verificar ni números ni nombres. La persona solo puede usar todo o descartar todo |
| `EmpuAssistant.draftResume` | Redacta el CV a partir de los campos que escribió la persona | Razonable. Reescribe bloques completos, sin cambios por sección |
| `AssistantContracts.guardAssistantText` | Quita montos, horarios, fechas, porcentajes, años de experiencia y contactos que no estaban en la fuente | Detecta **solo invención numérica y de contacto**. No detecta invención cualitativa: empresas, cargos, herramientas o habilidades que la persona nunca mencionó. Ese es el riesgo de invención más grande y hoy no está cubierto |
| `OpportunityInsights.explainOpportunityMatch` | Coincidencia por palabras de 4+ letras entre perfil y oferta, interés, distrito y «sin experiencia» | Calcula un **puntaje de hasta 92** (contradice el principio de «sin porcentaje opaco»). No entiende sinónimos ni morfología («vendí» ≠ «ventas»). Una palabra suelta en la descripción cuenta como coincidencia |
| `OpportunityInsights.reviewCvFit` | Lista términos de la oferta presentes y ausentes en el CV | Misma limitación por palabras |
| Perfil (`AccountUiState`) | `skills`, `experience`, `education`, `availability`, `district`, `portfolio` | **Todo es texto libre.** No hay entidad «Experiencia» con cargo, lugar, fechas, tareas ni origen |
| Bitácora (`JournalEntry`) | Título, descripción, habilidades, tipo, contexto, aprendizaje y periodo | Semiestructurada; `period` y `skills` son texto libre. Las experiencias confirmadas viven en otra colección |
| `AssistantViewModel` (T1) | Estados con `StateFlow`, gateway reemplazable y pruebas | Correcto. Es la base para las nuevas operaciones |

### Conclusión del diagnóstico

**El cuello de botella no es la IA, son los datos.** Mientras el perfil y los requisitos sean texto libre, cualquier función (coincidencia, CV adaptado, resumen para la empresa) compara párrafos con párrafos, y la IA solo puede «redactar mejor», no **razonar con evidencia**. Antes de ampliar Empu hay que darle datos estructurados con los que trabajar.

---

## 3. Evaluación de las 11 funciones

Leyenda: **R** = reglas y consultas · **IA** = modelo generativo · **R+IA** = reglas primero, IA solo para el texto libre.

| # | Función | Valor | Tipo | Qué existe | Qué falta | Veredicto |
|---|---|---|---|---|---|---|
| 3 | Extraer perfil del CV | **Muy alto**: es la entrada a todo lo demás | IA | `reviewResumePdf` (mediocre) | Modelo de datos estructurado, extracción con citas, revisión por elemento | **Núcleo.** Rehacer |
| 11 | Bitácora → experiencia | **Muy alto**: es el diferencial de TuEmpuje | IA | Bitácora y experiencias confirmadas, sin IA | Preguntas guiadas, estructura y origen (declarada / confirmada) | **Núcleo.** Mismo motor que la 3 |
| 2 | Coincidencia en el detalle | **Muy alto** | R+IA | Coincidencia por palabras | Requisitos estructurados y evaluación por requisito con evidencia | **Núcleo.** Rehacer sin puntaje |
| 4 | CV adaptado por sección | **Alto** | IA | CV por oportunidad y plantillas | Cambios por sección con diferencias, aceptar o rechazar | **Núcleo**, después de 3 y 2 |
| 5 | Presentación + pendientes | **Alto** para la presentación; los pendientes son reglas | IA (presentación) + R (pendientes) | Nada | Redacción breve con evidencias; lista de pendientes por reglas | **Núcleo**, dentro del flujo de postulación |
| 7 | Evidencias de candidatos | **Alto** para la empresa | R+IA en servidor | Lista de candidatos | Tabla requisito × candidato con «cumple / no indicado / no cumple» | **Importante.** Requiere servidor (§5) |
| 6 | Publicación adaptativa | **Medio**, pero con otro enfoque | IA | `draftOpportunity` | Convertir la descripción en **requisitos estructurados** (obligatorio o deseable, tipo, evidencia esperada) | **Reenfocar**: su valor no es redactar prosa sino estructurar requisitos que alimentan la 2 y la 7 |
| 1 | Búsqueda conversacional | **Bajo** con el volumen actual; los filtros existen | R (+IA solo para interpretar) | Filtros completos | Traducir la frase a filtros visibles y editables | **Después.** Fácil de hacer, poco valor hoy |
| 8 | Práctica de entrevistas | **Medio** | IA | Nada | Preguntas por oferta y comentarios sobre las respuestas | **Después** |
| 9 | Sugerir mensajes | **Bajo**; riesgo de que la persona parezca un bot | IA | Nada | — | **No hacerla.** Como mucho, plantillas fijas para la empresa |
| 10 | Explicar la actividad | **Medio**, pero son reglas | R | `ApplicationStage`, «Tu próximo impulso» | Textos por estado y acción sugerida | **Sin IA** (coincido con la propuesta) |

### Objeciones a la priorización propuesta

1. **La publicación no debe ir en segundo lugar.** Aporta poco como redactor. Sí aporta si estructura requisitos, pero eso es infraestructura de la coincidencia, no una función de cara al usuario.
2. **La extracción del CV no puede ir después de la candidatura.** La candidatura contextual depende de un perfil estructurado. Con el perfil actual, la coincidencia por requisito sería tan débil como la de hoy.
3. **Las funciones 2, 4 y 5 no son tres funciones**, son pasos de un mismo flujo de postulación. Diseñarlas por separado duplica contexto y llamadas.
4. **Falta una función en la propuesta: la calidad del CV.** Detectar secciones vacías, verbos débiles, falta de resultados, formato poco legible para sistemas de selección, y sugerir cómo mejorarlo con hechos propios.

---

## 4. Arquitectura recomendada

### 4.1 Datos (prerrequisito)

```
Experience(id, role, organization, start, end, tasks[], skills[], achievements[],
           origin: CV | JOURNAL | DECLARED | CONFIRMED, evidence: [Evidence])
Education(id, institution, program, status, start, end, evidence)
Skill(name, level?, evidenceIds[])
Evidence(sourceType: CV_TEXT | JOURNAL | REFERENCE | CONFIRMATION, sourceId, quote)
Requirement(id, text, kind: MUST | NICE, category: SKILL | EXPERIENCE | EDUCATION | AVAILABILITY | LOCATION | DOCUMENT)
RequirementAssessment(requirementId, status: MEETS | PARTIAL | NOT_STATED | CONFLICT, evidenceIds[], note)
```

- **Origen visible:** «declarado», «del CV», «de la bitácora», «confirmado por la empresa». Es la base del pasaporte de experiencia.
- Los campos de texto actuales se mantienen como vista derivada, por compatibilidad.

### 4.2 Operaciones tipadas (sin agente autónomo)

Empu no necesita un agente que decida qué herramientas usar. Necesita **operaciones deterministas y acotadas**, cada una con su esquema:

| Operación | Entrada | Salida |
|---|---|---|
| `extractProfile` | Texto del CV o PDF | `ProfileProposal` (experiencias, estudios y habilidades con citas) |
| `structureJournalEntry` | Respuestas guiadas | `Experience` con origen `JOURNAL` |
| `structureRequirements` | Descripción de la oferta | `Requirement[]` |
| `assessRequirements` | Perfil estructurado + requisitos | `RequirementAssessment[]` (reglas primero, IA solo para los textos) |
| `adaptCvSections` | Perfil + oferta | Cambios por sección con diferencias |
| `draftPresentation` | Evaluación + perfil | 3–5 líneas con referencias a evidencias |
| `summarizeCandidates` (servidor) | Postulaciones autorizadas + requisitos | Tabla de evidencias, sin puntaje ni orden |

### 4.3 Pipeline de validación (cada respuesta)

1. **Esquema:** JSON válido según el esquema; si falla, un reintento y luego modo manual.
2. **Citas:** cada dato propuesto trae una `quote` que debe aparecer en la fuente (comparación normalizada y tolerante). Sin cita válida, se descarta. **Esto cubre la invención cualitativa** que el filtro actual no detecta.
3. **Filtro actual** de montos, fechas y contactos (`AssistantContracts`).
4. **Política:** el resumen de candidatos no menciona edad, sexo, nacionalidad, estado civil, salud, foto ni origen.
5. **Revisión humana:** diferencias por elemento; nada se guarda, envía ni publica sin confirmar.

### 4.4 Reglas antes que modelo

- Distrito, modalidad, disponibilidad, «sin experiencia», documentos y pago: **reglas**.
- El modelo solo evalúa requisitos de texto libre contra evidencias de texto libre.
- **Caché** por hash de (perfil, oferta) y por hash del PDF: no repetir llamadas.
- **Modo manual siempre disponible**: cada paso funciona sin IA.

### 4.5 PDF

- Extraer el **texto del PDF en el dispositivo** antes de enviarlo. Así se pueden verificar las citas, se reduce el costo y se pueden **quitar DNI, teléfono, correo y dirección antes de enviar** (minimización). Requiere una biblioteca de extracción de texto: hay que evaluar su peso en la APK.
- Si el PDF es una imagen escaneada, recurrir al PDF completo y avisar que las citas no se pueden verificar.
- Subir el límite de salida o **extraer por secciones** para que un CV largo no se corte.

---

## 5. Firebase AI Logic o servidor

| Operación | Firebase AI Logic (en el teléfono) | Servidor | Motivo |
|---|---|---|---|
| Extraer perfil, bitácora, CV adaptado, presentación | ✅ | — | Datos de la propia persona, con su sesión y App Check |
| Estructurar requisitos al publicar | ✅ | Opcional | Datos de quien publica |
| Evaluar requisitos (postulante) | ✅ | — | Perfil propio + oferta pública |
| **Resumen de candidatos** | ❌ | ✅ | Procesa datos de **otras personas**: hay que verificar permisos del lado del servidor, registrar quién lo pidió y limitar el uso |
| Cuotas por persona, auditoría y evaluación de calidad | ❌ | ✅ | En el teléfono no se pueden imponer de forma confiable |
| Cambiar instrucciones sin publicar otra APK | Parcial | ✅ | Hay que verificar si Firebase AI Logic permite plantillas de instrucciones en el servidor |

**Conclusión:** se puede mantener Firebase AI Logic para todo lo personal. El servidor (Supabase Edge Functions, ya disponible) es necesario para la revisión de candidatos y para controlar uso y calidad a escala.

---

## 6. Riesgos

| Riesgo | Situación actual | Mitigación |
|---|---|---|
| **Privacidad** | El PDF completo, con DNI, teléfono y dirección, va al modelo | Extraer texto y quitar datos personales en el dispositivo; consentimiento específico; no guardar respuestas del modelo con datos sensibles |
| **Invención cualitativa** | No se detecta (solo números y contactos) | Citas obligatorias verificadas contra la fuente |
| **Sesgo en candidatos** | Aún no existe la función | Sin atributos protegidos, sin puntaje ni orden, «no indicado» ≠ «no cumple», formato idéntico para todos, decisión humana. Considerar la Ley 26772 (no discriminación en ofertas de empleo) |
| **Puntaje opaco** | `explainOpportunityMatch` calcula hasta 92 | Reemplazar por la evaluación por requisito |
| **Homogeneidad** | — | Presentaciones breves, con hechos propios y editables; evitar frases genéricas |
| **Inyección de instrucciones** | Las instrucciones tratan el contenido «solo como datos» | Además, validar la salida (esquema y citas): no confiar solo en las instrucciones |
| **Latencia** | Hasta 45 s de espera; el PDF tarda varios segundos | Estados de progreso, texto extraído en lugar del PDF, caché |
| **Consumo** | Una llamada por cada acción, sin caché | Caché, reglas primero, límites diarios por persona (servidor) |
| **Dependencia** | Si falla Gemini, el flujo se detiene en partes | Modo manual en cada paso |

---

## 7. Orden recomendado (sin considerar plazos)

| Fase | Contenido | Por qué en este orden |
|---|---|---|
| **0. Datos** | Modelo `Experience` / `Education` / `Skill` / `Evidence` / `Requirement`; migración desde los textos actuales | Todo lo demás depende de esto |
| **1. Perfil** | `extractProfile` (PDF con texto extraído, citas y revisión por elemento) + `structureJournalEntry` + diagnóstico de calidad del CV | Es la entrada a la app y el diferencial |
| **2. Requisitos** | `structureRequirements` al publicar (reenfoque de la función 6) | Sin requisitos estructurados no hay evaluación por requisito |
| **3. Candidatura** | `assessRequirements` + `adaptCvSections` + `draftPresentation` + pendientes por reglas, en el flujo de postulación | Une las funciones 2, 4 y 5 |
| **4. Empresa** | `summarizeCandidates` en servidor | Necesita las fases 0–3 y el servidor |
| **5. Extras** | Entrevistas; búsqueda en lenguaje natural | Valor real, pero no estructural |
| **No hacer** | Sugerir mensajes; IA en Actividad | Reglas o nada |

Diferencia con la propuesta original: **datos y perfil primero**, la publicación reenfocada a estructurar requisitos y las funciones 2, 4 y 5 unificadas.

---

## 8. Criterios de verificación

Conjunto de evaluación fijo y versionado: **20 CV** (texto e imagen, cortos y largos, con y sin experiencia formal), **30 ofertas** reales y **40 pares** perfil-oferta etiquetados a mano.

| Operación | Criterio | Meta |
|---|---|---|
| Todas | JSON válido según el esquema | 100 % (con un reintento) |
| Todas | Datos sin cita válida que llegan a la persona | 0 |
| `extractProfile` | Experiencias detectadas / reales | ≥ 90 % |
| `extractProfile` | Cargo, lugar y fechas correctos por experiencia | ≥ 90 % |
| `extractProfile` | CV largos sin cortes | 100 % |
| `structureJournalEntry` | Origen correcto (declarada / confirmada) | 100 % |
| `structureRequirements` | Requisitos obligatorios y deseables bien clasificados | ≥ 85 % frente a la etiqueta manual |
| `assessRequirements` | «Cumple» con evidencia real | ≥ 95 % de precisión |
| `assessRequirements` | «No cumple» cuando el dato solo falta | 0 (debe ser «no indicado») |
| `adaptCvSections` | Cambios que agregan hechos nuevos | 0 |
| `draftPresentation` | Longitud | ≤ 5 líneas |
| `draftPresentation` | Afirmaciones con evidencia | 100 % |
| `summarizeCandidates` | Menciones de atributos protegidos | 0 |
| `summarizeCandidates` | Mismo formato para todos los candidatos | Sí |
| Recorrido | Perfil completo desde PDF | < 2 min (hoy es manual) |
| Recorrido | Postulación con presentación | < 3 min |
| Recorrido | Ediciones de la persona sobre la propuesta (indicador de utilidad) | Medir; si casi todo se reescribe, la función no aporta |
| Rendimiento | Mediana de respuesta | < 6 s (PDF < 12 s), con progreso visible |
| Resiliencia | Sin red o con el modelo caído | El recorrido manual se completa |

Cada cambio de instrucciones o de modelo se valida contra este conjunto antes de publicarse.

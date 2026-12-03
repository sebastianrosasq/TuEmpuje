# Benchmark de plataformas de empleo y flujos que necesita TuEmpuje

Fecha: 1 de diciembre de 2026 · Base: rama `v3/etapa-a`.

Este documento compara TuEmpuje con plataformas de empleo establecidas (Computrabajo, Bumeran, Indeed, LinkedIn, InfoJobs, Get on Board y Handshake), identifica errores y huecos en cada apartado y define los flujos que una app de este tipo debe tener. Reemplaza las prioridades de producto de los documentos 14, 17 y 18 cuando se contradigan.

**Método.** Ayudas oficiales y guías públicas de cada plataforma (fuentes al final) y una auditoría del código actual de TuEmpuje. Donde una fuente es de terceros o no se pudo confirmar, se indica.

---

## 1. Lo que hacen las plataformas establecidas

### 1.1 Registro e inicio de sesión

| Plataforma | Cómo se entra | Qué pide al inicio | Qué pide después |
|---|---|---|---|
| Indeed | Google, Apple o correo | Elegir «busco empleo»; **verificar teléfono** | Perfil y CV; puede volver a pedir el teléfono al postular |
| Bumeran | Correo | Datos básicos y **confirmar la cuenta** | Perfil por pasos; CV cargado con ayuda de IA |
| Computrabajo | Correo | Datos personales | CV (experiencia, estudios, habilidades); un perfil incompleto puede no mostrarse a reclutadores (fuente de terceros) |
| LinkedIn | Correo, Google o Apple | Nombre y correo | Perfil completo; datos de postulación guardados y editables |
| Handshake | Cuenta institucional | Universidad y carrera | Intereses; recomendaciones según perfil |

**Patrón común:** registro corto (método de acceso + verificación), y el perfil se completa **después**, por pasos y con el CV como eje. Nadie pide nacionalidad para empezar.

### 1.2 Postulación

| Plataforma | Pasos |
|---|---|
| Indeed | Postular → verificar teléfono (a veces) → **elegir CV** (del perfil o subir otro) → **preguntas de la empresa** (obligatorias si las hay) → **revisar** → enviar |
| LinkedIn | Easy Apply → **datos de contacto** → **CV** (PDF/DOC hasta 2 MB) → **preguntas adicionales** → **revisar (editable)** → enviar |
| Bumeran | Postular con el CV cargado → **pretensión salarial** en cada postulación (fuente de prensa) |
| Get on Board | El postulante ve el rango salarial y escribe su **pretensión** |

**Patrón común:** 4–5 pasos cortos: **contacto → CV → preguntas de la empresa → revisión → enviar**. La revisión final permite corregir antes de enviar.

### 1.3 Seguimiento después de postular

| Plataforma | Qué ve quien postula |
|---|---|
| LinkedIn | Aviso cuando la empresa **ve la postulación** o **descarga el CV** |
| InfoJobs | Estados **«CV leído» → «En proceso» → «Descartado»** (fuentes de terceros) |
| Handshake | Seguimiento de plazos de postulación y entrevistas; práctica de entrevistas integrada |

**Patrón común:** el postulante sabe si **alguien vio** su postulación. La queja más repetida es quedar en «leído» sin respuesta.

### 1.4 Lado empresa

| Plataforma | Publicar | Filtrar | Gestionar |
|---|---|---|---|
| Indeed | Preguntas de filtro prediseñadas o propias; marcar las **eliminatorias** | Ordenar candidatos por sus respuestas; quien no cumple una eliminatoria pasa a una lista aparte, recuperable | Panel con **entrevistas virtuales**, notas y estados por candidato |
| Computrabajo | **Revisión editorial** antes de activar la oferta; vigencia de 60–90 días; CV consultables 30 días más | — | — |
| Get on Board | **Rango salarial obligatorio** (bruto) en empleos de tiempo completo | — | Ve la pretensión salarial con la postulación |

### 1.5 Confianza y fraude

- LinkedIn bloquea ofertas sospechosas **antes** de publicarse, revisa las que ya están publicadas y muestra **insignias de verificación** en empresas y reclutadores.
- Indeed retira las ofertas que no cumplen sus pautas de calidad y deja de trabajar con las empresas que las publican.
- En una encuesta de iHire (empresa de reclutamiento), el 38.7 % de quienes buscan empleo dijo haber visto ofertas falsas.

---

## 2. Auditoría de TuEmpuje por apartado

Severidad: **A** = rompe la confianza o el flujo principal · **M** = se nota y resta calidad · **B** = mejora.

### 2.1 Registro e inicio de sesión

| Hay | Problema | Sev. |
|---|---|---|
| Correo + contraseña y Google | **No se verifica el correo** (no existe `sendEmailVerification`): se pueden crear cuentas con correos ajenos | A |
| Contraseña | Mínimo **6 caracteres**, sin más reglas | M |
| Formulario de registro | Pide **nacionalidad obligatoria** y celular desde el primer paso: más fricción y datos innecesarios | M |
| Elegir tipo de cuenta (persona/empresa) | La empresa solo declara un nombre; no hay forma de verificarla (RUC, dominio, revisión) | A |
| Recuperar contraseña | Existe | — |
| Ver ofertas | **Hay que registrarse para ver cualquier oferta** | A |

### 2.2 Postular

| Hay | Problema | Sev. |
|---|---|---|
| Un diálogo «Confirmar postulación» con perfil compartido y CV opcional | Es un solo clic: **no hay mensaje de presentación, ni preguntas de la empresa, ni revisión final** | A |
| CV opcional | Para la empresa, un postulante sin CV ni mensaje es difícil de evaluar | M |
| Coincidencia explicada (`OpportunityInsights`) | Está en el detalle, pero no se usa **dentro** del proceso de postular | M |
| CV adaptado con IA | Existe como función aparte («Preparar mi CV para esta oportunidad»), no como un paso del flujo | M |
| — | Sin **disponibilidad** ni **pretensión** (para ofertas sin pago definido) | B |

### 2.3 Seguimiento

| Hay | Problema | Sev. |
|---|---|---|
| Estados: enviada, en revisión, seleccionada, no seleccionada, retirada, cancelada, finalizada | Falta **«Vista por la empresa»** y **«Entrevista»** | M |
| Notas privadas y etapas en Actividad | Bien resuelto | — |
| Avisos | Periódicos (30–60 min) y **desactivados por defecto**: el postulante no se entera | A |

### 2.4 Empresa: publicar

| Hay | Problema | Sev. |
|---|---|---|
| Formulario completo con asistente de IA | Sin **preguntas de filtro** | A |
| Publicación inmediata | **Sin revisión** antes de mostrarse ni verificación de quien publica: riesgo de ofertas falsas | A |
| Pago con monto y unidad | Bien; mantenerlo obligatorio | — |
| — | Sin **tipo de trabajo** explícito (por horas, por día, por proyecto, medio tiempo) | M |
| Fecha límite opcional | Sin vigencia por defecto: una oferta puede quedar abierta para siempre | M |

### 2.5 Empresa: gestionar candidatos

| Hay | Problema | Sev. |
|---|---|---|
| Lista de candidatos, cambiar estado, conversar, referencias | Sin **comparar** candidatos, sin **ordenar por requisitos/respuestas**, sin **notas internas** | M |
| — | Sin **proponer entrevista** (fecha, hora, lugar o enlace) | M |
| — | Sin **plantillas** de respuesta (citar, descartar con respeto) | B |
| — | El postulante no sabe cuándo la empresa **abrió** su postulación | M |

### 2.6 Mensajes

| Hay | Problema | Sev. |
|---|---|---|
| Chat por postulación, bloqueo, reporte, envío sin duplicados | Sin avisos inmediatos | A |
| — | Sin **cabecera con la oferta y el estado** de la postulación | B |
| — | Lógica en la pantalla, no en un ViewModel | M (rúbrica) |

### 2.7 IA

| Hay | Problema | Sev. |
|---|---|---|
| Redactar oferta, revisar y redactar CV, filtro anti-invención | Ayuda **puntual y separada**; no acompaña el proceso de postular ni de seleccionar | A |
| — | Sin carta/mensaje de presentación, sin preparación de entrevista, sin resumen de candidatos para la empresa, sin búsqueda en lenguaje natural | M |
| — | Llamadas a la IA desde las pantallas | M (rúbrica) |

### 2.8 Ofertas

| Hay | Problema | Sev. |
|---|---|---|
| Modelo listo para ofertas externas (origen, vigencia, enlace) | **No hay ninguna fuente real conectada** | A |

---

## 3. Flujos que debe tener TuEmpuje

### 3.1 Entrada (persona)

1. **Ver ofertas sin cuenta** (sesión anónima).
2. Al tocar **Postular** o **Guardar**: crear cuenta con Google o correo → **verificar el correo** → aceptar términos.
3. **Perfil mínimo** en 3 pantallas cortas: nombre y celular · distrito e intereses · disponibilidad. Nacionalidad y documento, opcionales.
4. **CV**: subir un PDF (Empu extrae los datos y propone el perfil) o crearlo con Empu a partir de la bitácora.
5. Volver a la oferta que se quería postular.

### 3.2 Entrada (empresa o persona que contrata)

1. Cuenta con correo verificado.
2. **Perfil de quien publica:** nombre, rubro, distrito, descripción breve y, opcional, **RUC** o dominio para la insignia «Empresa verificada».
3. **Primera publicación en revisión** antes de mostrarse; las siguientes se publican al instante si la cuenta está verificada y sin reportes.

### 3.3 Buscar y decidir

1. Explorar con buscador fijo, categorías y filtros (ya existe).
2. **Buscar hablando con Empu** («fines de semana en Cayma, pago por día») → filtros aplicados y visibles.
3. Tarjeta con **lo esencial**: pago, zona, modalidad, plazo, quién publica y su verificación (parte existe).
4. Detalle con **«Tu coincidencia»**: requisitos cumplidos, faltantes y cómo demostrarlos.

### 3.4 Postular (núcleo del producto)

| Paso | Qué ve y hace | IA |
|---|---|---|
| 1. Coincidencia | Requisito por requisito: «lo tienes / te falta / puedes demostrarlo así» | Empu explica, con evidencia del perfil |
| 2. CV | Elegir CV base, el adaptado a esta oferta o subir otro; **vista previa** | Empu propone la versión adaptada con los cambios marcados |
| 3. Mensaje | Presentación de 3–5 líneas, editable | Empu redacta un borrador con hechos del perfil, sin inventar |
| 4. Preguntas de la empresa | Responder las preguntas de filtro (sí/no, número, texto) | — |
| 5. Disponibilidad | Confirmar días y horarios; pretensión si la oferta no fija pago | — |
| 6. Revisión | **«Así te verá la empresa»**: todo junto y editable | — |
| 7. Enviar | Comprobante en Actividad, con fecha y CV usado | Empu celebra |

Ofertas externas: pasos 1–3 iguales; luego se abre la oferta original dentro de la app y, al volver, se registra como **postulación externa** con seguimiento y recordatorios.

### 3.5 Seguimiento

Estados: **Enviada → Vista por la empresa → En revisión → Entrevista → Seleccionada / No seleccionada**, más Retirada, Cancelada y Trabajo finalizado. Cada cambio llega como **aviso inmediato**. Recordatorio si no hay respuesta en 7 días.

### 3.6 Empresa: publicar

1. Describir la necesidad en una frase → Empu propone título, tareas y requisitos (ya existe).
2. Condiciones: pago y unidad (obligatorio), **tipo de trabajo**, modalidad, zona, horario, vacantes, **vigencia** (por defecto 30 días).
3. **Preguntas de filtro**: hasta 3, prediseñadas (¿tienes disponibilidad los sábados?, ¿cuentas con movilidad?) o propias; marcar las **eliminatorias**.
4. Vista previa → publicar (o enviar a revisión si es la primera vez).

### 3.7 Empresa: seleccionar

1. Lista de postulantes con **requisitos cumplidos, respuestas y CV**, ordenable; los que fallan una eliminatoria van a una lista aparte, recuperable.
2. Al abrir una postulación se marca **«Vista»** para el postulante.
3. **Resumen de Empu**: comparación de candidatos con evidencia. Explica, no decide.
4. **Notas internas**, preselección y **proponer entrevista** (fecha, hora, lugar o enlace).
5. **Plantillas** para citar o descartar con respeto.
6. Seleccionar → coordinar por mensajes → cerrar → confirmar trabajo → **referencia** (ya existe).

### 3.8 Mensajes

Cabecera con oferta y estado; avisos inmediatos; propuesta de entrevista como mensaje especial; bloqueo y reporte (ya existen).

### 3.9 Confianza

Correo verificado (todas) · insignia de empresa verificada · revisión de la primera oferta · reportes con seguimiento · avisos contra cobros al postulante (ya existe) · vigencia obligatoria.

---

## 4. Errores a corregir primero

| # | Error | Dónde | Corrección |
|---|---|---|---|
| E1 | No se verifica el correo | Registro | Enviar verificación y pedirla antes de postular o publicar |
| E2 | Ofertas visibles solo con cuenta | Explorar y reglas | Sesión anónima de Firebase |
| E3 | Publicación inmediata sin revisión ni verificación | Publicar | Primera oferta en revisión; insignia con RUC o dominio |
| E4 | Postular es un solo diálogo | Detalle | Flujo de 7 pasos (§3.4) |
| E5 | Sin preguntas de filtro | Publicar / Postular | Preguntas con eliminatorias (§3.6) |
| E6 | Sin estado «Vista por la empresa» ni «Entrevista» | Seguimiento | Nuevos estados y aviso al abrir |
| E7 | Avisos periódicos y desactivados por defecto | Notificaciones | Push con FCM vía Supabase Edge Functions |
| E8 | Nacionalidad obligatoria y contraseña de 6 caracteres | Registro | Nacionalidad opcional; mínimo 8 caracteres |
| E9 | IA y mensajes con lógica en las pantallas | Arquitectura | ViewModels con StateFlow |
| E10 | Sin vigencia por defecto | Publicar | 30 días por defecto, renovable |

## 5. Reorganización en 4 pilares

| Pilar | Contenido | Errores que cierra |
|---|---|---|
| **1. Postular de verdad** | §3.4, §3.5, §3.6 (preguntas), §3.7 | E4, E5, E6, E10 |
| **2. IA que acompaña** | Coincidencia, CV adaptado y mensaje dentro del flujo; preparar entrevista; buscar hablando; resumen de candidatos. Todo con ViewModel y StateFlow | E9 |
| **3. Ofertas reales y confianza** | Careerjet y Jooble, postulación externa asistida, aliados locales, revisión y verificación | E2, E3, E1 |
| **4. Experiencia y diseño** | Entrada en pasos (§3.1–3.2), avisos push, Empu real (doc. 18), pulido con las skills instaladas | E7, E8 |

**Orden recomendado:** Pilar 1 y 2 juntos (el flujo de postulación ya incluye la IA), luego 3, luego 4. Se congelan temas, ajustes, widget y nuevos estados de Empu hasta cerrar los cuatro.

---

## Fuentes

- Indeed: [Crear cuenta](https://support.indeed.com/hc/en-au/articles/360039056312) · [Postular](https://support.indeed.com/hc/en-us/articles/204652920-Applying-for-a-Job-Using-a-Resume-File) · [Preguntas de filtro](https://www.indeed.com/hire/resources/howtohub/how-to-use-screener-questions-on-indeed) · [Checklist de publicación](https://in.indeed.com/hire/resources/howtohub/job-post-checklist) · [FAQ empresas](https://in.indeed.com/hire/faq)
- LinkedIn: [Postular](https://www.linkedin.com/help/linkedin/answer/75815) · [Seguridad de búsqueda 2026](https://news.linkedin.com/2026/LinkedIn-Job-Search-Safety-Pulse) · [Jobscan sobre Easy Apply](https://www.jobscan.co/blog/linkedin-easy-apply-employers/) · [Monster sobre CV en LinkedIn](https://www.monster.com/career-advice/resume/how-to-add-resume-to-linkedin)
- Bumeran: [Bumeran Perú](https://www.bumeran.com.pe/llms.txt)
- Computrabajo: [Crear un buen CV](https://pe.computrabajo.com/desarrollo-profesional/novedades/crear-un-buen-cv-en-computrabajo) · [Vigencia de ofertas](https://supportcenter.computrabajo.com/hc/es/articles/41245691206417--Cu%C3%A1nto-tiempo-est%C3%A1-visible-una-oferta) · [Revisión de ofertas](https://supportcenter.computrabajo.com/hc/es/articles/41245713880209--Cu%C3%A1nto-tardan-las-ofertas-laborales-en-aparecer-en-la-web)
- InfoJobs (fuentes de terceros): [Estados de candidatura](https://sensorautomotriz.com/preguntas-frecuentes/que-significa-que-la-empresa-ha-leido-tu-curriculum) · [Filtros automáticos](https://maldita.es/malditatecnologia/20240830/filtro-ats-portal-empleo/)
- Get on Board: [Salario obligatorio](https://getonbrd.com/help/why-do-i-have-to-specify-the-gross-salary-in-my-job)
- Handshake: [Guía UMN](https://career.umn.edu/resources/handshake/) · [Columbia Engineering](https://career.engineering.columbia.edu/content/handshake-students)
- Fraude: [iHire vía SHRM](https://vendordirectory.shrm.org/company/851023/news/3893611/ihire-survey-nearly-4-in-10-job-seekers-have-encountered-fake-or-scam-job-postings)

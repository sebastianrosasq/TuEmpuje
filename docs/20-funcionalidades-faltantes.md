# Funcionalidades que faltan en TuEmpuje

Fecha: 1 de diciembre de 2026 · Complementa el [benchmark y flujos](19-benchmark-y-flujos.md), que reúne los **errores**. Este documento reúne lo que **no existe todavía** y una app de empleo establecida debería tener.

Prioridad: **Imprescindible** = sin esto la app no compite · **Importante** = se espera en una app madura · **Diferencial** = lo que haría a TuEmpuje distinta · **Después** = cuando haya usuarios.

«Ya existe» marca lo que TuEmpuje tiene en parte, para no rehacerlo.

---

## 1. Quien busca trabajo

### Perfil y CV
| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Importar CV en PDF y autocompletar el perfil** con IA | Imprescindible | Bumeran ya carga el CV con IA. Hoy el PDF solo se adjunta |
| Experiencia y estudios **estructurados** (cargo, lugar, fechas, logros) | Imprescindible | Hoy son textos libres |
| **Foto de perfil** opcional | Importante | Solo hay iniciales de color |
| **Idiomas** con nivel y **certificaciones o cursos** | Importante | |
| **Enlaces**: portafolio, LinkedIn, GitHub | Importante | Hay un campo de portafolio de texto |
| **Perfil compartible** (enlace o QR) | Diferencial | Para enviar por WhatsApp o mostrar en una entrevista |
| **Gestor de CV**: varios CV con nombre y fecha | Importante | Ya existe: CV base y copias por oportunidad |
| **Visibilidad del perfil**: «quiero que las empresas me encuentren» | Importante | Necesario para la búsqueda de talento (§2) |

### Buscar
| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Alertas de empleo con aviso push** | Imprescindible | Ya existen búsquedas guardadas, pero solo con aviso periódico local |
| **Recomendadas para ti** con explicación | Importante | Ya existe en parte: «Tu próximo impulso» |
| **Ofertas similares** en el detalle | Importante | |
| **Distancia y tiempo de traslado** desde mi ubicación | Importante | Clave para trabajos presenciales cortos |
| **Filtro por pago mínimo** y por tipo de trabajo (por horas, por día, proyecto) | Importante | |
| **Buscar hablando con Empu** | Diferencial | |
| **Compartir oferta** por WhatsApp con enlace que abre la app | Imprescindible | No existe forma de compartir |

### Postular y después
| Funcionalidad | Prioridad | Nota |
|---|---|---|
| Postulación en pasos con mensaje, preguntas y revisión | Imprescindible | Detallado en el documento 19 |
| **Agenda de entrevistas**: ver la propuesta, aceptar o pedir otro horario, **agregar al calendario** del teléfono | Imprescindible | |
| **Recordatorios** («tu entrevista es mañana a las 10», «han pasado 7 días sin respuesta») | Importante | |
| **Preparar la entrevista con Empu**: preguntas probables y práctica | Diferencial | Handshake integra práctica de entrevistas |
| **Postulaciones externas** registradas con seguimiento | Importante | Para ofertas de Careerjet o Jooble |
| **Calificar a la empresa** tras el proceso o el trabajo | Importante | Ya existen referencias hacia el trabajador; falta el sentido inverso |

### Trabajos cortos (lo propio de TuEmpuje)
| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Confirmar asistencia** el día del trabajo (llegué / terminé) | Diferencial | Da evidencia para la experiencia confirmada |
| **Compartir ubicación con un contacto de confianza** durante un trabajo presencial | Diferencial | Seguridad para primeros trabajos |
| **Pasaporte de experiencia verificable**: bitácora + experiencias confirmadas + referencias, en un enlace | Diferencial | Hoy existe dentro de la app, no se puede mostrar afuera |
| **Pago acordado vs. pago recibido** registrado por ambas partes (sin procesar pagos) | Después | Transparencia sin manejar dinero |

### Aprender y orientarse
| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Guías de primer empleo**: CV sin experiencia, entrevista, derechos laborales básicos en Perú | Importante | Contenido estático, bajo costo |
| **Cuánto se paga** por tipo de trabajo en Arequipa (a partir de las ofertas) | Diferencial | |
| **Cursos recomendados** para cubrir requisitos que faltan | Después | Enlaces a cursos gratuitos |

---

## 2. Quien contrata

| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Perfil público de empresa**: logo, descripción, fotos, ofertas activas, valoración | Imprescindible | Hoy solo hay nombre, rubro y descripción dentro de cada oferta |
| **Insignia de verificación** (RUC, dominio o revisión) | Imprescindible | |
| **Preguntas de filtro** con eliminatorias | Imprescindible | Documento 19 |
| **Pipeline de candidatos** por etapas (nuevos, preseleccionados, entrevista, seleccionados, descartados) | Imprescindible | Hoy es una lista con estados |
| **Agendar entrevistas** con fecha, lugar o enlace | Imprescindible | |
| **Notas internas** y **calificación interna** por candidato | Importante | |
| **Plantillas de mensaje** (citar, descartar con respeto) | Importante | |
| **Duplicar oferta** y **plantillas de oferta** | Importante | Ya existen plantillas de trabajo para el asistente |
| **Estadísticas de la oferta**: vistas, postulaciones, tiempo de respuesta | Importante | |
| **Buscar talento**: perfiles visibles e **invitar a postular** | Diferencial | Muy útil para trabajos urgentes |
| **Resumen de candidatos con Empu** | Diferencial | Explica, no decide |
| **Equipo**: varios usuarios por empresa | Después | |
| **Ofertas destacadas** (monetización) | Después | Fuera del alcance actual |

---

## 3. Plataforma

| Funcionalidad | Prioridad | Nota |
|---|---|---|
| **Notificaciones push** reales (FCM) | Imprescindible | |
| **Centro de notificaciones** dentro de la app (historial de avisos) | Importante | |
| **Correos transaccionales**: verificación, postulación recibida, entrevista | Importante | |
| **Ofertas reales** de Careerjet y Jooble | Imprescindible | Documento 19 |
| **Página web pública** de cada oferta (para compartir y para buscadores) | Importante | Es como se encuentran las ofertas desde Google |
| **Landing web** de TuEmpuje con descarga | Importante | Existe `infra/hosting` sin contenido de producto |
| **Panel de moderación** en la nube | Importante | Existe uno local (`infra/moderation-ui`) |
| **Exportar mis datos** (derecho de acceso ARCO) | Importante | La eliminación ya existe |
| **Invitar a amigos** | Después | |
| **Analítica de producto** con consentimiento | Importante | Para medir el embudo del documento 17 |
| **Ayuda y soporte**: preguntas frecuentes y contacto | Importante | Existe una pantalla de ayuda básica |

---

## 4. Lo imprescindible, en una lista

1. Importar CV y autocompletar el perfil con IA.
2. Experiencia y estudios estructurados.
3. Compartir oferta con enlace que abre la app.
4. Alertas de empleo con aviso push.
5. Agenda de entrevistas con calendario.
6. Perfil público de empresa con verificación.
7. Pipeline de candidatos por etapas.
8. Preguntas de filtro.
9. Notificaciones push.
10. Ofertas reales.

Los diferenciales que más identidad le darían a TuEmpuje: **pasaporte de experiencia verificable**, **confirmar asistencia en trabajos cortos**, **compartir ubicación con un contacto de confianza**, **buscar hablando con Empu** y **preparar la entrevista con Empu**.

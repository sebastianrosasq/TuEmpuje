# Plan maestro: lo que falta, lo que falla y lo que mejora

Fecha: 2 de diciembre de 2026. Une en un solo orden de trabajo los documentos 15 a 22, los fallos medidos y las decisiones tomadas. Reemplaza el orden de los planes anteriores cuando se contradigan; los documentos originales conservan el detalle.

**Responsables:** **U** = usuario (cuentas, credenciales, decisiones, pruebas en teléfono) · **C** = Claude · **X** = Codex. Cada paso se cierra solo cuando cumple su criterio.

**Referencias:** E# = errores del doc. 19 · P# = brechas del doc. 21 · C# = hallazgos críticos del doc. 17 · Fases IA = doc. 22 · E1–E13 de Empu = doc. 18.

---

## Fase 0 — Ordenar el repositorio (antes de todo)

| # | Paso | Resp. | Criterio de cierre |
|---|---|---|---|
| 0.1 | Revisar y hacer commit del trabajo pendiente de Codex (presentación, `docs/assets/empu/`, `tools/`, `.frontend-slides/`) o descartarlo | X + U | `git status` limpio |
| 0.2 | Unir `codex/t1-assistant-viewmodel` → `v3/etapa-a` → `main` | C | Historial lineal; 79+ pruebas y lint en verde |
| 0.3 | Subir `main` a GitHub, CI en verde, tag `v0.4.0-demo` | C (U aprueba) | CI verde; GitHub refleja la app real |
| 0.4 | Borrar ramas ya unidas (`perf/apk-optimizada`, `plan/fases-1-a-10`) | C | Solo ramas activas |
| 0.5 | Medición limpia de la Etapa A en el teléfono: frames en reposo, memoria, arranque y tiempo hasta contenido | C + U (sin tocar el teléfono 40 s) | < 5 fps en reposo; memoria ≈ 116 MB; si no, abrir tarea |
| 0.6 | Reemplazar `docs/assets/empu.png` por el Empu actual en todo el repositorio y README | X | Ninguna referencia al Empu antiguo |

## Fase 1 — Entregables del curso

Plazo del buzón de Canvas: disponible hasta el 2 de diciembre, 23:59.

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 1.1 | README completo: nombre, slogan, descripción, stack y arquitectura, IA explicada, 3+ capturas reales, enlaces a YouTube y Vitrina | C/X + U (enlaces) | Cumple la lista mínima de la tarea |
| 1.2 | Presentación final: contenido de la versión editorial + Barlow Black + entrada desde abajo + capturas en marco de teléfono + datos del mercado + QR; en Google Slides o PPTX con fuentes incrustadas | X + U | Revisada en la PC del auditorio o en Google Slides |
| 1.3 | Ficha en Vitrina: título, frase, descripción ≥ 80 caracteres, categorías, tecnologías, GitHub, YouTube, 3+ capturas, equipo y Benjamín Pareja como asesor; enviar a revisión | U (C prepara textos) | Estado POR_REVISAR |
| 1.4 | Video de YouTube de 3–5 min, narrado, con datos reales | U (C prepara guion) | Publicado y enlazado |
| 1.5 | Guion y ensayo de la demo en vivo con un recorrido fijo y respaldo (datos móviles, capturas) | U + C | Recorrido completo sin fallos 2 veces seguidas |
| 1.6 | Entrega en Canvas (capitán): integrantes con código y grupo + enlaces | U | Enviado |

## Fase 2 — Arquitectura limpia (MVVM + UDF)

| # | Paso | Resp. | Corrige | Criterio |
|---|---|---|---|---|
| 2.1 | `ConversationViewModel` con StateFlow (mensajes, estado, bloqueos, bandeja de salida idempotente, reportes) | X | E9 | La pantalla no crea repositorios; pruebas del ViewModel |
| 2.2 | `InboxViewModel` y `JournalViewModel` | X | E9 | Ídem |
| 2.3 | `uiState: StateFlow<OpportunityUiState>` en `OpportunityViewModel`, usado en Explorar y Actividad | X | Rúbrica | Pantallas observan un único estado |
| 2.4 | Dividir `TuEmpujeApp.kt` (2.000+ líneas) por pantalla | X | Doc. 17 §7 | Ningún archivo de UI > 500 líneas |
| 2.5 | Separar `AppPreferences` en `SettingsRepository` (DataStore) y `SavedRepository` (Room) | X | Doc. 17 §7 | Preferencias y datos separados |

## Fase 3 — Cuenta, acceso y confianza básica

| # | Paso | Resp. | Corrige | Criterio |
|---|---|---|---|---|
| 3.1 | Verificar correo al registrarse; pedirlo antes de postular o publicar | C/X | E1 | Cuenta sin verificar no postula ni publica |
| 3.2 | Contraseña mínima de 8 caracteres; nacionalidad opcional | X | E8 | Reglas y pruebas actualizadas |
| 3.3 | Ver ofertas sin cuenta (Firebase Anonymous Auth) y vincular al registrarse | C | E2 / C2 | Explorar funciona sin cuenta; los datos se conservan al vincular |
| 3.4 | Registro en pasos: cuenta → verificación → términos → perfil mínimo (3 pantallas) | C | Doc. 19 §3.1 | De «Postular» a cuenta lista en < 3 min |
| 3.5 | Perfil de quien publica con RUC o dominio opcional → insignia «Verificada» | C/X | E3 | La insignia solo aparece con evidencia |
| 3.6 | Primera oferta de una cuenta nueva pasa por revisión antes de mostrarse | C | E3 | Reglas + pruebas; cola visible para moderación |

## Fase 4 — Datos estructurados (base de la IA)

**Puerta:** proponer el modelo y esperar aprobación del usuario antes de programar (AGENTS.md).

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 4.1 | Propuesta del modelo `Experience`, `Education`, `Skill`, `Evidence`, `Requirement` (doc. 22 §4.1) | C | **U aprueba** |
| 4.2 | Implementar modelos, repositorios y reglas Firestore con pruebas | X | Reglas probadas en emulador |
| 4.3 | Migrar los textos actuales del perfil sin perder datos; conservar la vista de texto por compatibilidad | X | 0 pérdida de datos en cuentas existentes |
| 4.4 | Oferta con campos estructurados: tipo de contrato peruano, jornada, educación mínima, experiencia, vigencia (30 días por defecto) | X | P3, P4, E10; filtros nuevos en Explorar |

## Fase 5 — Perfil inteligente (IA fase 1)

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 5.1 | Extraer texto del PDF en el dispositivo y ocultar DNI, teléfono, correo y dirección antes de enviarlo | C | El modelo no recibe datos personales |
| 5.2 | `extractProfile` con esquema estructurado y **cita obligatoria** por dato; validación de citas contra el texto | C | 0 datos sin cita válida; ≥ 90 % de experiencias bien extraídas (conjunto de 20 CV) |
| 5.3 | Revisión por elemento: aceptar / corregir / descartar; origen visible («del CV», declarado) | C | Nada se guarda sin confirmar |
| 5.4 | `structureJournalEntry`: preguntas guiadas de la bitácora → experiencia estructurada (declarada / confirmada) | C/X | Experiencia confirmada al CV en < 2 min |
| 5.5 | Diagnóstico de calidad del CV (secciones vacías, verbos débiles, sin resultados, formato) | C | Sugerencias con hechos propios, sin inventar |
| 5.6 | Gestor de CV (varios CV con nombre), foto opcional, idiomas, certificaciones y enlaces | X | Doc. 20 |

## Fase 6 — Publicar con requisitos (IA fase 2)

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 6.1 | `structureRequirements`: la descripción se convierte en requisitos obligatorios y deseables, confirmados por quien publica | C | ≥ 85 % de clasificación correcta (30 ofertas) |
| 6.2 | Preguntas de filtro (hasta 3, prediseñadas o propias, con eliminatorias) | X | E5; respuestas visibles para la empresa |
| 6.3 | Duplicar oferta y plantillas de oferta | X | Doc. 20 |

## Fase 7 — Candidatura (IA fase 3 + flujo de postulación)

| # | Paso | Resp. | Corrige | Criterio |
|---|---|---|---|---|
| 7.1 | `assessRequirements`: reglas para campos estructurados + IA para texto libre; estados cumple / parcial / no indicado / incompatible; **eliminar el puntaje de hasta 92** | C | Doc. 22 | Nunca «no cumple» cuando el dato solo falta |
| 7.2 | Flujo guiado: coincidencia → CV (elegir o adaptado por sección con diferencias) → presentación (IA editable) → preguntas de filtro → disponibilidad → «así te verá la empresa» → enviar | C | E4 | Postulación con presentación en < 3 min |
| 7.3 | Atajo de postulación rápida si el perfil está completo y no hay preguntas | C | P9 | Un toque + confirmación |
| 7.4 | Pendientes antes de enviar por reglas (falta CV, disponibilidad, respuestas) | X | — | Lista clara antes del envío |
| 7.5 | Estados «Vista por la empresa» y «Entrevista»; recordatorio a los 7 días sin respuesta | X | E6 | Reglas + pruebas; aviso al cambiar |
| 7.6 | Agenda de entrevistas: propuesta, aceptar o pedir otro horario, agregar al calendario | X | Doc. 20 | Flujo completo entre dos cuentas |

## Fase 8 — Lado empresa

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 8.1 | Pipeline por etapas (nuevos, preseleccionados, entrevista, seleccionados, descartados) | X | Doc. 20 |
| 8.2 | Notas internas, plantillas de mensaje (citar, descartar con respeto), estadísticas de la oferta | X | Doc. 20 |
| 8.3 | Resumen de candidatos en servidor: tabla requisito × candidato con evidencia; sin atributos protegidos, puntajes ni orden | C | Permisos verificados en servidor; uso registrado; 0 menciones de atributos protegidos |

## Fase 9 — Servidor y avisos

| # | Paso | Resp. | Corrige | Criterio |
|---|---|---|---|---|
| 9.1 | Supabase Edge Functions con cuenta de servicio de permisos mínimos; verificación de tokens de Firebase | C | — | Rechaza llamadas sin sesión |
| 9.2 | Notificaciones push (FCM) de mensajes y estados; preferencias por tipo | C | E7 / C1 | Aviso en < 10 s en el teléfono |
| 9.3 | Retirar el servicio periódico con consultas N+1 | X | C4 | Sin lecturas de colecciones completas en segundo plano |
| 9.4 | Eliminación de cuenta automática, incluidos los CV en Supabase | C | C8 | Prueba con cuenta completa sin datos huérfanos |
| 9.5 | Cola de moderación en la nube con responsable y tiempos | C + U (responsable) | C8 | Reporte → decisión registrada |
| 9.6 | Centro de notificaciones dentro de la app | X | Doc. 20 | Historial de avisos |

## Fase 10 — Ofertas reales

| # | Paso | Resp. | Criterio |
|---|---|---|---|
| 10.1 | Crear cuentas de Careerjet (partner) y Jooble (API) y entregar las claves | **U** | Claves guardadas como secreto en Supabase |
| 10.2 | Medir cuántas ofertas reales hay para Arequipa y Perú | C | Informe con volumen por fuente |
| 10.3 | Importador diario: deduplicar, marcar vencidas, guardar como externas con origen visible | C/X | Sin duplicados; vencidas retiradas |
| 10.4 | Postulación externa asistida: CV y presentación preparados, oferta abierta dentro de la app, registro y recordatorios | C | Seguimiento unificado en Actividad |
| 10.5 | Compartir oferta por WhatsApp con App Links + vista web pública mínima | X | Un enlace abre el detalle |
| 10.6 | Aliados locales que publican directo; «reclamar oferta» para convertir externas en internas | U + C | Primeros 3 aliados y 20 ofertas vigentes |

## Fase 11 — Confianza y señales de mercado

| # | Paso | Resp. | Ref. |
|---|---|---|---|
| 11.1 | Valoraciones y reseñas de empresa tras el proceso o el trabajo | X | P1 |
| 11.2 | Seguir empresa, ocultar aviso, «avísame con similares», ofertas similares | X | P7, P8 |
| 11.3 | Etiquetas «Urgente» y «Nuevo» | X | P6 |
| 11.4 | Sueldos de referencia por tipo de trabajo (desde las ofertas) | C | P2 |
| 11.5 | Enlaces a Capacita-T / Jóvenes Productivos para requisitos faltantes; CUL opcional como señal | X | P11, P12 |
| 11.6 | Filtro e información de inclusión | X | P5 |

## Fase 12 — Empu y diseño

| # | Paso | Resp. | Ref. |
|---|---|---|---|
| 12.1 | Fluidez: animar al dibujar, reutilizar formas | C | Doc. 18 E1–E2 |
| 12.2 | Cara expresiva: cejas, párpados, transición suave entre ánimos | C | Doc. 18 E3–E5 |
| 12.3 | Comportamiento: mirada que sigue al dedo, poses con resortes, movimiento secundario, reacciones a hechos reales, reposo variado | C | Doc. 18 E6–E10 |
| 12.4 | Exportación de poses de Empu en PNG transparente para documentos y presentaciones | X | — |
| 12.5 | Microinteracciones (guardar, «Enviado ✓», háptica) y carga con esqueletos | X | Doc. 18 D2–D3 |
| 12.6 | Ilustraciones en el estilo de Empu, tipografía de marca, iconos uniformes, modo oscuro afinado | U (estilo) + X | Doc. 18 V1–V4 |
| 12.7 | Auditoría de cada pantalla con las skills `impeccable` y `ui-ux-pro-max`; captura de las 18 combinaciones; TalkBack y texto al 200 % | C + U | Doc. 17 §5 |

## Fase 13 — Escala, calidad y publicación

| # | Paso | Resp. | Ref. |
|---|---|---|---|
| 13.1 | Caché persistente de Firestore (con limpieza al cerrar sesión) y paginación del feed | X | C3 |
| 13.2 | Textos en `strings.xml` | X | Doc. 17 §5 |
| 13.3 | Pruebas Compose de 5 recorridos y capturas de referencia en CI | X | Doc. 17 §7 |
| 13.4 | Sentry + JankStats | C | Doc. 17 §8.3 |
| 13.5 | Baseline Profile propio con variante `benchmarkDemo` | C | Doc. 16 |
| 13.6 | Proyecto Firebase de producción, clave de firma, Data Safety, política pública, inscripción ANPD | U + C | Doc. 17 §8.6–8.7 |
| 13.7 | Prueba cerrada en Google Play: 12+ personas durante 14 días | U | Requisito de Play |

## Fase 14 — Después

Búsqueda conversacional, práctica de entrevistas con Empu, Kotlin Multiplatform etapa 1 (lógica compartida) y, con Mac disponible, app para iPhone.

**No hacer:** sugerir mensajes con IA, IA en Actividad (usar reglas), pagos dentro de la app, scraping de portales.

---

## Orden de ejecución y paralelismo

```
Fase 0 ──► Fase 1 (entrega)
   │
   └──► Fase 2 (MVVM) ──► Fase 3 (cuenta) ──► Fase 4 (datos) ──► Fase 5 (perfil IA)
                                                    │                 │
                                                    └──► Fase 6 ──────┴──► Fase 7 (candidatura) ──► Fase 8 (empresa)
   Fase 9 (servidor) en paralelo desde la Fase 3 ──────────────────────────► habilita 8.3, 9.2, 10.3
   Fase 10 (ofertas) en cuanto haya claves
   Fase 12 (Empu y diseño) en paralelo, sin tocar los mismos archivos que la fase activa
   Fase 13 al final, antes de publicar
```

**Reparto sugerido:** Codex toma los pasos marcados **X** (refactors, campos, reglas, UI repetitiva). Claude toma los pasos **C** (IA, flujos nuevos, servidor, revisión de lo hecho por Codex). El usuario cubre los pasos **U** (cuentas, claves, aprobaciones y pruebas en teléfono). Ninguna rama se une a `main` sin pruebas en verde y aprobación del usuario.

# Continuidad de TuEmpuje

Actualizado: 2 de diciembre de 2026.

## Encargo vigente

El usuario pide conservar el contexto, no mezclar iniciativas y mejorar sobre la base existente. El encargo actual es concluir primero `docs/23-plan-maestro-final.md`, siguiendo fases, responsables y aprobaciones; después revisar los ocho bloques complementarios, sin rehacer lo ya completado. No entregar una APK hasta concluir el plan maestro. Este registro no sustituye las instrucciones más recientes ni acredita funciones que no se hayan comprobado.

## Punto de reanudación

- **DETENIDO por petición explícita del usuario para cambiar de cuenta.** No continuar implementación hasta que indique reanudar. Último encargo antes de la pausa: implementar fase 11 completa con los diseños y repertorio aprobados.
- **Referencia visual definitiva:** `docs/assets/empu/identidad-aprobada/referencia-definitiva-usuario.png`, copia exacta del último archivo que el usuario señaló como «acordamos este chico». Tiene cuerpo escalonado redondeado, volumen suave, ojos/proporciones y gorra de cintas concretos. Preservar ese aspecto con sus vestimentas, no reinterpretarlo como un vector plano.
- **RECHAZADO explícitamente:** `docs/assets/empu/propuestas/vector-simplificado-rechazado.png`. El primer intento en `assets/empu-rive/` compila, pero simplifica cuerpo, cara y gorra y NO coincide con la referencia. NO integrarlo ni presentarlo como modelo aprobado. Corregir el arte primero, conservando volumen, proporciones, rostro y forma de gorra; comprobar el render frente a la imagen definitiva antes de continuar animaciones. Ver aviso del propio proyecto y docs/fase11-ejecucion.md.
- **Acuerdos vigentes:** vestimenta habitual Editorial/En marcha, Impulso/Tecnología, Pasaporte/Primer empleo; cambios por tarea según matriz guardada. Flujo menta, Prisma lavanda, Horizonte coral. Ocho conjuntos guardados en docs/assets/empu/vestuario/. Repertorio de 16 expresiones, 32 acciones combinables y seis secuencias aprobado para implementar, con límites, cancelación y hechos reales de docs/empu-repertorio-expresiones-y-animaciones.md. La gorra debe conservar la forma acordada y ser visible.
- **Estado técnico al pausar:** rama codex/11.1, creada desde codex/11.6. Rive CLI 1.12.0 instalado de forma local en `C:/Users/basti/AppData/Local/TuEmpujeTools/rive-cli/1.12.0/rive.exe`, sin cambio de PATH global. Sesión Rive autorizada y confirmada por la terminal; no repetir login por defecto ni imprimir credenciales. Sin pagos ni publicación web. Fuente experimental SVG/RML con capas, contrato de paleta/prendas y 16 expresiones; verify/inspect sin errores, render RECHAZADO visualmente. Aún sin acciones corporales completas, .riv exportado ni runtime Android integrado.
- **Android sigue intacto:** no se cambió Empu.kt ni Gradle ni se generó/instaló APK nueva. No se ejecutaron baterías ni compilación Android en este avance de arte. No declarar 11.1 ni fase 11 completas. El próximo trabajo al reanudar es resolver fidelidad del arte para Rive; una compilación correcta no valida el diseño.

- Memoria solicitada por el usuario: `docs/26-pendientes-recordados.md` conserva la lista exacta de pendientes. Cuando pida «trae los pendientes» o equivalente, leerla y devolverla con su estado actualizado; no iniciar su ejecución solo por esta petición de guardado.
- Registro de cierre: `docs/25-cierre-implementacion-fase10.md`. Es la referencia de estado actual; los registros cronológicos de `docs/TAREAS.md` conservan pendientes de cada momento que pueden haber quedado resueltos después.
- Fase 1 completa por indicación del usuario; no reabrir presentaciones. Sin push ni merge a main. Una rama por paso y commits en inglés. No entregar APK hasta cerrar el maestro, salvo nueva instrucción explícita.
- Fases 2–7 implementadas localmente y compiladas: StateFlow/MVVM, preferencias DataStore y datos Room, correo/visitante, perfil estructurado con evidencias, extracción PDF y aceptación por elemento, requisitos, preguntas, duplicación, candidatura guiada, agenda y cierre de experiencia. No se ejecutaron las baterías de precisión/latencia ni recorridos físicos.
- Fase 8: pipeline, notas privadas, plantillas fijas y métricas implementados. Resumen de candidatos en servidor preparado y tipado, pero NO operativo: faltan GEMINI_API_KEY y GEMINI_MODEL del servidor. No confundir la IA personal Firebase AI Logic con ese nuevo servicio.
- Fase 9: auth-check, notify-event, delete-account y moderation desplegados. Historial privado desde Mensajes implementado. Retiradas consultas periódicas N+1. Eliminación por bloques reanudables, limpieza de archivos/CV, valoraciones, seguimientos y registros relacionados. No se borró una cuenta para probarlo; no se acredita ausencia de huérfanos ni entrega FCM en dos teléfonos.
- Moderación web publicada en `/moderacion/`, con registro de equipo comprobado en servidor. Falta que el usuario defina al responsable y autorizar su UID con tools/grant-moderator.cjs. No conceder privilegios a una cuenta elegida por suposición.
- Fase 10: valoraciones de trabajos confirmados, seguir empresas, ofertas ocultas reversibles (Room v6), similares y búsquedas, etiquetas, referencias de compensación con al menos cinco ofertas comparables, capacitación oficial, CUL privado y filtro inclusivo implementados y compilados.
- Reglas e índices Firestore publicados correctamente. Buckets privados application-cvs, profile-photos y career-certificates; bloqueos restrictivos por eliminación activos. CUL tiene respaldo Firestore de 700 kB; cuentas autorizadas usan Supabase de 5 MB. Fotos limitadas a JPEG de 500 kB. Ningún secreto se añadió a Android.
- Compatibilidad de publicadores históricos aplicada: cinco publicadores con ofertas ya publicadas conservan su recorrido; consulta posterior confirmó cero registros faltantes. No equivale a verificar identidad de empresa.
- Exploración anónima: código preparado; comprobación administrativa del proveedor devolvió 403, por lo que su activación real sigue sin confirmarse. tools/pilot-auth-config.cjs permite consultar sin imprimir datos sensibles; --enable-guest modifica solo ese proveedor cuando existan permisos.
- Última compilación demo: BUILD SUCCESSFUL, 50 s. Sintaxis Node y tipos de los cinco endpoints Deno correctos. Reglas cargaron localmente y el servidor confirmó su compilación al desplegar. Supabase Security Advisor no reportó avisos/errores. No equivale a una auditoría E2E.
- El usuario pidió omitir nuevas baterías funcionales/unitarias/regresión y comprobará manualmente en el teléfono. Mantener compilación, casos de reglas al cambiar permisos y documentación honesta. No afirmar cero errores ni funcionamiento integral por compilar.
- Pendientes externos de Fase 0: push/CI/merge no autorizados y métricas de dispositivo no realizadas. No borrar ramas ni reescribir historial para aparentar que se completaron.

## Decisiones que se conservan

- Misión: primeras experiencias y trabajos cortos, con una trayectoria útil para el CV.
- Mantener Editorial, Impulso y Pasaporte, sus tres paletas y el Empu actual. No volver a mascotas antiguas ni tratar propuestas visuales como capturas de la APK.
- Sin pagos dentro de la app, sin scraping y sin habilitar facturación por iniciativa propia.
- Mantener Retrofit y Glance conforme a AGENTS.md. No sustituir Firebase Auth ni cambiar la infraestructura por confundir planes antiguos con decisiones vigentes.
- La IA personal sigue usando Gemini mediante Firebase AI Logic. Su evolución vigente se rige por `docs/22-evaluacion-ia-empu.md`.
- El orden de IA procede del plan 23 y el fundamento del documento 22; el usuario autorizó asumir también la ejecución técnica antes marcada C.
- Propuesta de datos conservada en docs/24. Los modelos y repositorios de fase 4 están implementados en la base actual; no repetir la migración ni borrar los textos heredados.
- Extracción con citas y evaluación por requisito están implementadas en el código, sin sus conjuntos de evaluación ejecutados. El resumen de candidatos sigue sin activación de clave/modelo de servidor; no presentarlo como operativo.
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

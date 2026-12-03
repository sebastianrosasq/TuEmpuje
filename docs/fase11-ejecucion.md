# Ejecución de fase 11

## Reanudación y corrección visual obligatoria

El usuario rechazó el primer render vectorial simplificado y reiteró como modelo exacto `assets/empu/identidad-aprobada/referencia-definitiva-usuario.png` (ruta relativa a docs). Conservar el volumen suave, cuerpo, rostro, proporciones y gorra de ese archivo con sus vestimentas. El prototipo `../assets/empu-rive/` queda marcado RECHAZADO; no se integró en Android. Captura rechazada en `assets/empu/propuestas/vector-simplificado-rechazado.png`.

El usuario reanudó con «continua ya cambie de cuenta». El prototipo vectorial anterior sigue rechazado. Se preparó un proyecto independiente `../assets/empu-rive-fiel/` con arte raster por piezas y rostro vectorial articulado. La vectorización Quiver devolvió 403 de permisos y confirmó cero cobro; no se activaron pagos. El nuevo render conserva el volumen y la gorra en lugar de trazar de nuevo su silueta.

Avance actual: tres atlas de paleta, ocho prendas, seis líneas de tiempo corporales y controles faciales para 16 expresiones. `verify` e `inspect` sin problemas; exportación `.riv` local correcta. El plan gratuito de Rive incorpora su pantalla de marca: no se ha eliminado ni contratado un plan. Runtime Compose 11.17.0 conectado con worker/archivo compartidos. Primera compilación Android correcta; revisión incremental en curso. Sin teléfono conectado, sin APK entregada y sin declarar fase completa. Las 32 acciones del catálogo NO están todas resueltas por estas seis líneas de tiempo.

2 de diciembre de 2026. El usuario aprobó el repertorio y autorizó implementar la fase 11 con los últimos diseños. Sustituye la pausa anterior para investigación. Se conserva lo aprobado en `empu-repertorio-expresiones-y-animaciones.md`: identidad escalonada, gorra del logo, paletas y ropa por interfaz/tarea.

## Orden técnico

1. 11.1: preparar arte por capas y canal Rive, resolver render/estado/ciclo de vida y eliminar reconstrucción por cuadro. Reutilizar director, no duplicar motores activos.
2. 11.2: conectar 16 expresiones y transiciones faciales sobre el personaje aprobado.
3. 11.3: acciones y secuencias con cancelación, navegación inmediata, ropa/contexto y hechos reales. Voz permanece condicionada a audio real.
4. 11.4: exportar poses del mismo arte que consume la app, sin pantalla ni código de exportación dentro de la APK.
5. 11.5: revisar confirmaciones, guardados y cargas, con acción y texto independientes de la mascota.
6. 11.6: sustituir identidad e ilustraciones de estados vacíos manteniendo interfaces/paletas aprobadas; mejorar detalles de contraste/tipografía sin abrir nuevos estilos.
7. 11.7: revisión de código/arte y compilación; las pruebas físicas, TalkBack, métricas y baterías que el usuario decidió realizar se documentarán como pendientes si no hay dispositivo/control.

Ramas por paso descendientes, commits en inglés, sin push ni merge. No alterar servicios ni datos para implementar la mascota. No ejecutar baterías unitarias/funcionales/regresión por preferencia vigente; compilar cambios de Android. Verificar arte y contrato real de Rive antes de atribuir capacidad al archivo.

## Límites y riesgos a resolver

- Rive CLI y runtime Android requieren comprobar versión, contrato y exportación; no asumir que el PNG de propuesta sea un rig.
- Construir arte editable fiel al modelo aprobado y cotejarlo visualmente antes de conectarlo.
- Posible sesión Rive necesaria para publicar/exportar; no activar pagos ni publicar una página por defecto.
- El rendimiento en dispositivo y calidad de transiciones se distinguen de una compilación exitosa.

Estado inicial: investigación técnica y preparación; aún sin animaciones nuevas integradas.

# Propuesta: vestuario según interfaz y tarea

2 de diciembre de 2026. Definición solicitada y aceptada por el usuario, sin cambios Android/Rive. Corrección posterior aprobada: Empu sí cambia de color según Flujo, Prisma u Horizonte (ver ../paletas/README.md). Se revisaron las tres interfaces reales de Theme.kt y la colección de vestuario. La búsqueda específica de consistencia en ui-ux-pro-max no aportó coincidencias verificadas aplicables a mascotas; estas asignaciones son criterio de diseño del proyecto, no conclusiones del catálogo.

## Base por interfaz

| Interfaz | Conjunto habitual propuesto | Motivo |
| --- | --- | --- |
| Editorial | En marcha: chaleco azul con detalle marfil y mochila opcional | Directo, activo y práctico; equilibrar bordes claros para que el azul no se pierda en modo oscuro |
| Impulso | Tecnología: sudadera azul, sin portátil fuera de tareas digitales | Relaciona la estética espacial/modular con un compañero digital; cuerpo menta protagonista sobre vidrio |
| Pasaporte | Primer empleo: sobrecamisa marfil, sin carpeta fuera del CV | Acompañamiento a una trayectoria y afinidad con superficies cálidas/editoriales |

Gorrita de logo como firma común de las tres, si el tamaño de presentación permite leerla. Mantener rostro, cuerpo menta, escalones y actitud cercanos. La ropa no se vuelve transparente para imitar el vidrio de Impulso.

## La tarea concreta prevalece sobre la vestimenta de interfaz

| Situación | Conjunto | Accesorio puntual |
| --- | --- | --- |
| Explorar, guardadas, perfil general | Base de interfaz | Ninguno, para no ocupar información |
| CV, candidatura y preparación de entrevista | Primer empleo | Carpeta/CV durante la tarea |
| Preparar publicación o coordinar | Organización | Lista o agenda según etapa |
| Actividad de trabajos | En marcha | Lista cuando haya una acción relacionada |
| Bitácora y formación | Aprendiz | Cuaderno |
| Operaciones de IA y análisis de documentos | Tecnología | Portátil en encabezado/estado, no dentro del texto |
| Mensajes | Organización | Celular si se produce ese accesorio; no reutilizar agenda sin sentido |
| Oportunidad creativa | Creativo | Cámara solo cuando el contexto lo justifique |
| Oportunidad de cafetería/atención | Cafetería | Bandeja/cup pertinentes |
| Oportunidad de almacén/logística | Logística | Paquete |

No asignar una profesión al usuario por inferencia. Las prendas sectoriales representan el contexto de la oferta. Al entrar en CV se usa Primer empleo en las tres interfaces, conservando el resto de su diseño visual.

## Consistencia y rendimiento para implementar después

- Flujo estable: conservar ropa durante la tarea; cambiar al iniciar/salir del contexto, no por carga, pulsación o cada mensaje.
- Interfaz, paleta y modo son ejes distintos. Flujo recolorea cuerpo/gorra a menta, Prisma a lavanda y Horizonte a coral, sin sustituir el oficio. Claro/oscuro conserva la familia cromática elegida y ajusta contraste/iluminación; las prendas armonizan manteniendo legibilidad.
- Una sola anatomía/rig, prendas y accesorios como capas reutilizables. Evitar 3×8 personajes completos y animaciones duplicadas.
- A tamaño pequeño, simplificar a rostro/silueta/gorra y prenda básica; reservar costuras, mochila y objetos para presentaciones grandes. Determinar umbrales después mediante comprobación visual en dispositivo.
- En pantallas de formularios, conversación o errores, Empu no cubre controles ni mensajes. Accesorios de tarea nunca actúan como estado de éxito o verificación.
- La gorrita grande puede exigir más espacio vertical; ajustar encuadre sin recortar ni deformar la figura.

La asignación visual fue aceptada; no es evidencia de prendas ya integradas ni de rendimiento comprobado.

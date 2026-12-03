# Auditoría de Empu · fase 11

2 de diciembre de 2026. Este documento distingue el catálogo aprobado de lo que ejecuta la app. La fuente visual vigente es `docs/assets/empu/identidad-aprobada/referencia-definitiva-usuario.png`; el vector rechazado permanece fuera de Android.

## Implementado y comprobado localmente

- 16 expresiones con controles de ojos, cejas, boca, mirada y postura; inspección en `docs/assets/empu/revision-rig/expresiones.jpg`.
- Ocho conjuntos ajustados y tres paletas (24 texturas únicas). Torso y prenda están horneados juntos; no hay una capa de ropa plana superpuesta en el runtime. Inspección en `docs/assets/empu/revision-rig/vestuario-y-paletas.jpg`.
- Diez líneas corporales Rive: reposo, saludo, caminar, celebrar, pensar, señalar, escribir, consultar teléfono, asentir y acompañar. Caminar ágil usa una velocidad mayor. Director único, interrupción por navegación, pausa por ciclo de vida y movimiento reducido en Android.
- Bienvenida con caída corta, saludo y giro al logotipo; reacción al toque con salto y brillos; cameo en espacios vacíos con entrada, observación y salida; vestuario por interfaz y tarea. Confirmaciones de guardado, postulación y bitácora derivan del resultado real.
- Poses transparentes exportadas desde el rig y respaldo estático para las tres paletas. Verificación Rive: cero errores y advertencias.

## Cobertura del catálogo de acciones

| IDs | Estado | Límite concreto |
| --- | --- | --- |
| A01–A05 | Implementadas | Parpadeo, doble, mirada, reposo y cambio de apoyo. |
| A06 | Parcial | La gorra acompaña la inclinación; mochila no tiene amortiguación independiente. |
| A07 | Pendiente | No hay gesto distinguible de mano a visera. |
| A08 | Parcial | La mirada se aparta en contraseña; no hay mano que cubra ojos. |
| A09–A11 | Implementadas | Saludo, asentimiento y señalamiento. |
| A12 | Parcial | Brazos abiertos y explicación; no existe una entrada específica de mostrar opciones. |
| A13–A18 | Implementadas | Pensar, revisar CV, escribir, consultar teléfono, caminar y paso ágil. |
| A19 | Parcial | Transición suavizada al caminar; aún no hay giro corporal lateral ni asentamiento independiente de los pies. |
| A20 | Implementada | Se asoma desde el borde, se detiene brevemente y después camina a la zona reservada. |
| A21–A24 | Implementadas | Caída de bienvenida, transición compartida, toque con salto y salida de cameo. |
| A25 | Implementada | Tras el guardado confirmado del marcador, Empu asiente; el cambio de icono sigue siendo la confirmación principal. |
| A26–A27 | Implementadas | Celebración acotada y gesto de problema real. |
| A28 | Implementada en bitácora | Al pulsar Reintentar ante un error, Empu recoge la postura, asiente y vuelve a la concentración de la carga. Faltan los demás reintentos de la app. |
| A29–A30 | Implementadas | Apoyo y señal del siguiente paso. |
| A31 | Pendiente | No hay gesto de agradecimiento con gorra. |
| A32 | Reservada | Requiere audio real; no se simula voz mediante texto. |

S01–S04 funcionan como composiciones de las acciones anteriores, aunque S01 no incluye todavía el toque físico de visera. S05 muestra celebración después de la confirmación de postulación. S06 celebra el guardado de una experiencia; al incorporarla al borrador de CV, Empu asiente con destellos discretos y el texto aclara que aún hay que revisar y guardar el CV. La estructura del repertorio sigue siendo una meta, no se contabilizan los gestos parciales como terminados.

## Calidad y límites

- Es un personaje 2.5D con textura de volumen y extremidades articuladas. No es un modelo 3D que pueda girar libremente; la vista frontal y la iluminación están horneadas.
- El plan gratuito de Rive incorpora su pantalla de marca en la exportación local. No se ha comprado una licencia ni ocultado esa condición.
- Falta observar en un dispositivo la interpolación al cambiar de paleta, el contacto de los pies, la carga del primer frame, la velocidad real y la legibilidad con texto ampliado. No hay teléfono conectado. No se ejecutaron baterías funcionales por instrucción del usuario.
- El paquete demo universal incluye bibliotecas Rive para cuatro arquitecturas y es considerablemente más grande; un paquete por ABI puede reducir la descarga futura.
- A07 y A31 necesitan alargar y articular los brazos del rig para que la mano llegue de forma creíble a la visera. A08 conserva la alternativa aprobada de apartar la mirada, sin leer lo que se teclea. A32 sigue reservada para audio real. No se simulan gestos que el arte actual no puede mostrar limpiamente.

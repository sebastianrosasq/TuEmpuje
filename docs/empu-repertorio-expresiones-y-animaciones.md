# Empu vivo: repertorio de expresiones y animaciones

2 de diciembre de 2026. **Propuesta para definir antes de implementar.** Encargo: investigar mascotas de aplicaciones y establecer el repertorio del Empu escalonado aprobado. No se modificó Android ni se produjo un rig o una animación reproducible. Los tiempos y límites siguientes son valores de partida de diseño que deben comprobarse después, no mediciones de rendimiento.

## 1. Qué tomamos de las referencias

| Referencia primaria | Qué documenta | Aplicación propuesta en TuEmpuje |
| --- | --- | --- |
| [Duolingo: cómo anima a sus personajes](https://blog.duolingo.com/world-character-visemes/) | Estados combinables de cuerpo y boca, gestos de reposo, sincronización con audio e interrupción al avanzar | Rostro, movimiento y accesorios independientes; reaccionar al evento y detenerse al cambiar de contexto |
| [Brilliant: Koji, artículo de su equipo](https://rive.app/blog/brilliant-builds-its-math-and-coding-tutor-character-with-rive) | Tutor animado que saluda, asiente y responde a estados de la sesión; controles para variar animación | Empu sigue la tarea concreta, con atención, comprensión y apoyo; su actitud no depende solo de estar cargando |
| [Finch: producto oficial](https://finchcare.com/about-finch) | Compañero que crece junto a la persona, pequeñas acciones, aventuras y personalización | Reconocer primeros pasos y experiencias; acompañamiento cotidiano sin culpar por inactividad |
| [Headspace: caso de BUCK, estudio autor](https://buck.co/work/headspace-members) | Formas geométricas amistosas integradas mediante diseño y animación en historias de usuarios; es una campaña, no una auditoría de la app | Calidez y claridad con una silueta sencilla; no hace falta convertir la escalera en un humano |
| [Rive: animación de personajes](https://rive.app/use-cases/character-animation) | Koji, Duolingo y Luvu como ejemplos; este último con controles de ojos, labios y rebote | Controles continuos de expresión y amplitud, no un video diferente por cada combinación |
| [Rive: funciones del sistema](https://rive.app/features) | Máquinas de estados, transiciones, capas y mezcla de animaciones | Una sola estructura del personaje, combinable con paletas y prendas |

Son referencias de diseño y capacidades descritas por sus autores, no pruebas ejecutadas por nosotros en las apps ni una promesa de repetir sus resultados. No se copiarán personajes ni mecánicas de culpa o presión.

## 2. Personalidad e identidad

Empu es un compañero joven, atento y resolutivo que también está en camino. Transmite iniciativa sin convertir cada avance en una competición. Ayuda a encontrar el siguiente paso y respeta decisiones como retirar una postulación.

Se mantienen la escalera de tres niveles, el rostro integrado, la gorrita de cintas y las paletas aprobadas. No se crea un cuello o cabeza humana. Mirar y asentir se resuelven con ojos, cejas y leve inclinación del cuerpo. La deformación conserva la lectura de los escalones y el volumen opaco del rostro.

Vestimenta base: Editorial/En marcha, Impulso/Tecnología, Pasaporte/Primer empleo. La tarea concreta prevalece según el acuerdo guardado. Flujo usa menta, Prisma lavanda y Horizonte coral. **Expresión, acción, vestimenta y color son ejes separados.** No producir 3 × 8 × 16 archivos animados completos.

## 3. Dieciséis expresiones faciales

La lámina `assets/empu/expresiones/lamina-expresiones-propuestas-v1.png` sirve para conversar sobre ellas; es una referencia generada, no los cuadros finales del rig. En su acabado habrá que separar mejor Sereno/Atento y suavizar Orgulloso para evitar aspecto presumido.

| ID | Expresión | Ojos, cejas y boca | Situación con sentido |
| --- | --- | --- | --- |
| E01 | Sereno | Ojos relajados, cejas neutras, sonrisa breve | Estado habitual |
| E02 | Atento | Mirada fija, cejas ligeramente elevadas, boca contenida | Escuchar la acción, revisar una opción |
| E03 | Curioso | Una ceja elevada, ojos hacia un lado, leve inclinación | Explorar categorías o descubrir una función |
| E04 | Concentrado | Párpados algo bajos, mirada hacia la tarea, boca pequeña | Lectura de CV o elaboración de propuesta pendiente |
| E05 | Pensativo | Mirada superior, cejas asimétricas, boca ladeada | Comparar opciones o necesitar una aclaración |
| E06 | Comprende | Cejas se elevan y relajan, sonrisa que se abre | Presentar una explicación o siguiente paso fundamentado |
| E07 | Alegre | Ojos suavizados, sonrisa amplia | Guardado correcto y avances cotidianos |
| E08 | Entusiasmado | Ojos abiertos, cejas arriba, sonrisa abierta | Un primer logro o una buena noticia confirmada |
| E09 | Orgulloso | Mirada cálida, sonrisa pequeña, postura firme | Reconocer una experiencia guardada o perfil mejorado |
| E10 | Tranquilizador | Mirada suave, interior de cejas algo elevado | Acompañar un bloqueo o una espera |
| E11 | Dudoso | Cejas distintas, mirada lateral, boca asimétrica | Información contradictoria que la persona debe revisar |
| E12 | Sorprendido | Ojos más abiertos, cejas altas, boca pequeña en O | Reacción breve al toque o sorpresa lúdica ocasional |
| E13 | Preocupado | Interior de cejas alto, boca suavemente baja | Reconocer un problema recuperable |
| E14 | Desánimo leve | Mirada baja y sonrisa retirada, sin lágrimas | Transición breve ante una oferta ya no disponible, seguida de apoyo |
| E15 | Aliviado | Párpados relajados y pequeña exhalación | Recuperación confirmada tras un error |
| E16 | En reposo | Párpados cerrados y sonrisa mínima | Pose tranquila cuando se detiene lo ambiental |

E14 no se usa por inactividad, perfil incompleto, no abrir la app o retirar una candidatura. Un rechazo se comunica primero con texto claro y apoyo E10, sin dramatizarlo. E06 expresa que hay una explicación preparada; no certifica que la IA tenga razón. No hay enfado, desprecio, llanto ni gestos que humillen.

### Controles faciales necesarios

- Párpados superiores e inferiores, con parpadeo interpolado y no un booleano que corta el ojo en un cuadro.
- Pupilas X/Y limitadas al interior del ojo; mirada al objetivo visible y luego regreso.
- Altura, inclinación y curvatura de cada ceja.
- Boca neutra, sonrisa leve/amplia/abierta, O, duda y preocupación, con interpolación compatible.
- Inclinación y compresión suaves del cuerpo entero; no mover una cabeza que el diseño no tiene.
- Capas de máscara para que manos/párpados nunca revelen el cuerpo a través del rostro.

## 4. Treinta y dos acciones combinables

Son entradas del repertorio; no todas necesitan una línea de tiempo propia. Algunas son controles continuos o combinaciones de piezas. Cada acción comparte el mismo rig y tiene inicio, continuidad si procede y salida.

### Presencia y privacidad — A01 a A08

| ID | Acción | Ejecución inicial propuesta | Disparador y límite |
| --- | --- | --- | --- |
| A01 | Parpadeo | Cerrar/abrir en 120 ms | Intervalo variable de 3–6 s solo dentro de ventana activa |
| A02 | Parpadeo doble | Dos A01 con pausa de 120 ms | Variante ocasional, no dos veces seguidas |
| A03 | Mirar un objetivo | Pupilas y leve inclinación, transición 190 ms | Objetivo geométrico de un control, sin leer su contenido |
| A04 | Respirar | Compresión/expansión de hasta 1 % en ciclo de 3,2 s | Solo visible y despierto, respetando ventana actual de 10 s |
| A05 | Cambiar apoyo | Desplazar peso hasta 1,5 % de altura corporal, 900 ms | Un gesto ocasional, con pies apoyados |
| A06 | Movimiento secundario | Gorra/visera retrasadas unos 60 ms; mochila amortiguada | Consecuencia de otra acción, no bucle independiente |
| A07 | Acomodar gorra | Mano a visera y regreso, 800 ms | Saludo o variación ambiental; no cada toque |
| A08 | Apartar mirada/cubrir ojos | Cubrir o girar pupilas fuera del campo, entrada 200 ms | Foco en contraseña; restaurar al salir, sin analizar teclas |

Tras 10 s sin interacción se detiene el movimiento ambiental y se conserva una pose estática cálida; E16 es una variante de reposo, no la obligación de parecer dormido en todas las pantallas. Si los intervalos aleatorios no caben en la ventana, no se reabre para ejecutarlos. No crear temporizadores de animación en segundo plano.

### Comunicación y tareas — A09 a A16

| ID | Acción | Ejecución inicial propuesta | Uso |
| --- | --- | --- | --- |
| A09 | Saludar | Dos movimientos de muñeca y regreso, 900 ms | Bienvenida o ayuda abierta por la persona |
| A10 | Asentir | Leve inclinación corporal y recuperación, 350 ms | Reconocer una elección, sin certificar datos externos |
| A11 | Señalar | Mirar, extender brazo y sostener, entrada 220 ms | Campo pendiente o siguiente paso; zona propia sin cubrir el control |
| A12 | Mostrar opciones | Abrir palmas con brazos curvos, 650 ms | Explicación de decisiones |
| A13 | Pensar | Mano a mejilla, E05, 700 ms de entrada | Aclaración o preparación; bucle tranquilo mientras siga pendiente |
| A14 | Revisar documento | Ojos recorren hoja abstracta, ciclo de 1,8 s | Solo durante análisis real; hoja sin datos personales visibles |
| A15 | Escribir | Mano y lápiz/cuaderno, ciclo de 1,4 s | Redacción realmente en curso |
| A16 | Consultar celular | Mirada al teléfono y gesto breve, 800 ms | Mensajes/agenda; no simular que la otra persona escribe |

No se activa A08 durante A14. Cada mano solo puede sostener un objeto compatible: la capa de accesorio de documento sustituye a la de teléfono/lápiz cuando corresponda.

### Desplazamiento y contacto — A17 a A24

| ID | Acción | Ejecución inicial propuesta | Uso y restricción |
| --- | --- | --- | --- |
| A17 | Caminar | Ciclo de paso 700 ms, brazos contralaterales, gorra secundaria | Zona libre y reservada; contacto de pies sin deslizamiento |
| A18 | Caminar ágil | Ciclo 480 ms, amplitud moderada | Presentación rara, no la navegación habitual |
| A19 | Arrancar, girar y frenar | Preparación y asentamiento de 160 ms en cada extremo | Transiciones de A17/A18; no invertir piernas de golpe |
| A20 | Asomarse | Entrada corta de 300 ms y mirada | Borde del espacio de ilustración, sin invadir pantalla |
| A21 | Caer y aterrizar | Preparación/caída/asentamiento total de 650 ms | Primera bienvenida; caída breve, nunca desde toda la pantalla |
| A22 | Transferirse entre pestañas | Trayectoria corta 270 ms, con lectura inmediata del destino | Extender transición compartida existente; sin caída larga repetida |
| A23 | Saltar al tocarlo | Anticipación 80 ms, vuelo 220 ms y apoyo 140 ms | Reacción opcional no bloqueante, máximo una cada 1,5 s |
| A24 | Salida por el lateral | Giro corto y paso/salto de salida, 500 ms | Final de actuación ambiental; si se interrumpe, salida breve sin arrastre |

A23 usa elevación inicial de 16 % de altura del cuerpo, compresión máxima 5 % y estiramiento máximo 4 %, como propuesta a revisar. El cuerpo vuelve al mismo apoyo sin deformar permanentemente escalones o ropa. La gorra no se desprende y las prendas acompañan el movimiento. El área de interacción es estable mientras se mueve. Si tocar Empu abre ayuda, esa acción funcional ocurre inmediatamente y la reacción no la sustituye.

### Resultados y acompañamiento — A25 a A32

| ID | Acción | Ejecución inicial propuesta | Condición |
| --- | --- | --- | --- |
| A25 | Confirmación breve | E07, asentimiento y pulgar, 450 ms | Guardado o envío confirmado por su repositorio |
| A26 | Celebración grande | Salto, brazos arriba, gorra secundaria y estrellas, 1,6 s | Primer hito importante o resultado positivo confirmado, una vez |
| A27 | Reconocer problema | E13 y gesto de pausa suave, 500 ms | Error real; el mensaje/acción de recuperación sigue visible |
| A28 | Reintentar | Recoger postura y volver a E04, 400 ms | Reintento explícito en curso; E15 solo después de éxito |
| A29 | Acompañar | E10, palma abierta y cuerpo hacia persona, 700 ms | Rechazo, retirada voluntaria o decisión difícil, sin culpa |
| A30 | Animar al siguiente paso | Mirar el siguiente control y gesto abierto, 700 ms | Siguiente paso válido; no prometer una vacante inexistente |
| A31 | Agradecer con gorra | Toque de visera y leve inclinación, 800 ms | Cierre de bienvenida o proceso, sin premiar aceptación de permisos |
| A32 | Hablar | Boca/cejas y gesto sincronizados, duración del audio real | Reservada para cuando exista reproducción de voz; no activar por texto solamente |

Las estrellas son un máximo inicial de seis piezas simples, aparecen una vez y se apagan antes de 700 ms. Sin capas de desenfoque de pantalla completa. Celebrar envío no significa conseguir empleo. A32 está definida como capacidad futura condicional: este trabajo no añade voz ni servicios TTS. Con audio detenido la boca se detiene; un simple medidor de volumen no se presenta como sincronización fonética precisa.

## 5. Seis secuencias características de nuestra marca

| ID | Secuencia | Composición | Frecuencia |
| --- | --- | --- | --- |
| S01 | Listo para empezar | Caída corta A21 → estabiliza gorra A06 → saludo A09 y toque A31 | Primera bienvenida; versión total aproximada 2 s, omisible y sin bloquear |
| S02 | Tu toque, su impulso | Sorprendido E12 → A23 → sonrisa E07 y dos/cuatro brillos breves | Toque ocasional, con límite y sin cola de saltos |
| S03 | Explorador de espacios vacíos | A20 → A17 → mira A03 → piensa A13 → sugerencia breve → salida A24 | Una vez por visita elegible; al menos 60 s entre cameos y máximo tres por sesión |
| S04 | Te acompaño a otra pestaña | Mirada hacia destino + transferencia A22 + pequeño apoyo al llegar | Solo si ambas pantallas tienen lugar para el personaje; 270 ms, interrumpible |
| S05 | Diste un primer paso | A25; primera postulación confirmada permite A26 con mensaje exacto | Una vez por evento real; siguientes envíos con confirmación breve |
| S06 | Lo que hiciste ahora cuenta | Revisar cuaderno A14 → E09 → tres brillos discretos ascendentes sobre sus escalones → A30 | Tras guardar una experiencia o añadirla al CV, no solo al abrir el formulario |

S03 dura como máximo 4 s. Solo puede comenzar después de 3 s tranquilos dentro de la ventana activa, en un estado vacío confirmado, sin teclado, desplazamiento, diálogo, lectura crítica ni carga/error. Usa la zona de ilustración ya reservada: no camina sobre tarjetas, botones ni navegación. Si no cabe, usa solo una pose; espacio libre no se presupone por la falta de resultados. En pantalla con teclado o al iniciar interacción se cancela sin esperar a que termine el paseo.

En S06 el texto distingue «Experiencia guardada» de «Experiencia confirmada» según su fuente real. Añadir al CV requiere que la escritura se complete; no implica certificación ni aceptación de empresa.

## 6. Cómo encaja en los recorridos de la app

| Recorrido | Actuación y vestimenta | Hecho que lo habilita |
| --- | --- | --- |
| Primera apertura | S01, base de interfaz y gorrita | Primera bienvenida, no cada onResume |
| Explorar y guardadas | E01/E03; guardar A25 pequeño | Datos disponibles y escritura local/remota reconocida según el flujo |
| Búsqueda sin resultados | S03 y sugerencia sobre filtros | Consulta terminó correctamente con cero resultados |
| Perfil incompleto | E02 y A11 si se pide completar | Campos pendientes concretos; sin tristeza ni obligación |
| Adjuntar/analizar CV | Primer empleo al elegir; Tecnología durante análisis A14/E04 | PDF seleccionado y análisis realmente solicitado; no simular avance porcentual |
| Revisión de datos extraídos | E05/A12 para pendientes; E07 cuando se aceptan/guardan | Aceptación por elemento; extraer no convierte datos en verdad |
| Publicar con Empu | Organización → A15/E04 mientras redacta → A12 | Respuesta real y campos que faltan; no inventar condiciones |
| Postular | Primer empleo; A11 para pendientes, A25/S05 al enviar | Repositorio confirma; error usa A27 y conserva formulario |
| Bitácora y formación | Aprendiz; A14/A15 y S06 al guardar | Registro efectivo; confirmación externa diferenciada |
| Mensajes | Organización; A16 al abrir contexto y E02 | Sin leer contenido para decidir emoción ni inventar estado «escribiendo» |
| Entrevista | Organización/Primer empleo; E07, agenda y A10 | Cita propuesta/aceptada según evento exacto, no una contratación |
| Rechazo/oferta retirada | E10/A29 con texto factual | Estado recibido; A26 prohibida |
| Error de conexión | E13/A27, después E10 | Error conocido; contador y reintento funcionales, sin progreso falso |
| Cambio de interfaz/paleta | Vestimenta/cromatismo aprobados con transición corta | Preferencia real; no reiniciar sonrisa, pose o saludo por cada recomposición |

## 7. Burbujas que acompañan

Usar las preferencias existentes de mascota, movimiento y actuaciones ambientales. Una burbuja opcional por visita elegible, máximo inicial tres por sesión y 60 s entre burbujas ambientales; cancelar al escribir, desplazarse, abrir un diálogo o navegar. No añade otro menú de ajustes. Mensajes de error, confirmaciones necesarias y ayuda solicitada no se limitan como publicidad ambiental: viven en la UI accesible.

Texto corto, contextual y sin datos sensibles. Ejemplos como plantillas condicionadas, no disparadas por reloj:

- Búsqueda vacía: «¿Probamos con menos filtros?» solo si hay filtros activos.
- Perfil: «Puedes empezar con lo que ya sabes hacer» junto a la acción de completar.
- Bitácora vacía: «Un proyecto de clase también puede ser experiencia».
- Requisito sin evidencia: «Esto aún no está indicado en tu perfil».
- CV guardado: «Tu CV quedó guardado», únicamente si eso ocurrió.
- Reintento disponible: «Tus cambios siguen aquí» solo si el borrador sigue disponible.

Contenido ambiental basado en reglas locales, no llamadas a Gemini para un saludo o una frase aleatoria. No inferir emociones personales por un CV, mensaje o tiempo de espera. Empu puede agradecer y ayudar sin fingir que conoce pensamientos del usuario.

## 8. Fluidez y control único

### Capas propuestas para Rive

1. Cuerpo base y deformación limitada.
2. Pies, brazos, palmas y pulgares, con puntos de agarre definidos.
3. Ojos/párpados/pupilas, cejas y boca, con máscaras propias.
4. Gorra de logo: copa, cintas y visera independientes para movimiento secundario.
5. Prenda elegida y mochila opcional con anclajes comunes.
6. Objeto de tarea, burbuja (UI accesible) y partículas puntuales.

Las capas no son animaciones independientes sin control: un solo director decide la actuación corporal; el rostro, la mirada y accesorios compatibles pueden acompañarla. La frase antigua «nunca dos reacciones a la vez» debe entenderse como no dos actuaciones corporales incompatibles, no impedir parpadear mientras camina.

Contrato de diseño propuesto, a validar al construir el archivo: `emotion`, `activity`, `outfit`, `palette`, `gazeX`, `gazeY`, `intensity`, `visible`, `reduceMotion` y eventos de comienzo/cancelación/final. Son nombres conceptuales; no se inventa aquí una API del runtime ni se afirma que esos inputs existan.

La app deriva hechos desde ViewModels/repositorios y envía eventos semánticos con ID y ámbito de pantalla. El rig no consulta Firestore ni decide si una candidatura tuvo éxito. No necesita IA para escoger una expresión de error o un gesto de saludo.

### Interrupción y prioridad

- Conservar EmpuDirector como única autoridad; revisar sus prioridades existentes al conectar el rig, sin crear un segundo controlador paralelo por pantalla.
- Prioridad visual: resultado real → navegación/acción de usuario → contexto → ambiental. Navegar SIEMPRE ocurre inmediatamente; un resultado de otra ruta no puede retener la navegación.
- Al cambiar de ámbito, cancelar lo que ya no tiene sentido, sin trasladar celebraciones o errores de la pantalla anterior.
- Cambios rápidos de pestaña se agrupan hacia el último destino; no encolar saltos ni reiniciar a pose neutra en cada frame.
- Retomar desde pose y velocidad actuales. Mezclas de expresión 180–250 ms; conservar 190 ms de mirada y 270 ms compartidos ya presentes como referencia inicial.
- Salida visual normal: terminar en pose de reposo compatible. Si se oculta la pantalla, detener/renderizar estático; no terminar una salida larga fuera de la vista.
- Mantener un solo Empu protagonista durante la transición: nunca copia saliente, entrante y ambiental simultáneas.

La aplicación debe seguir disponible durante actuaciones de personaje más largas. La navegación y sus controles no esperan 900 ms a que termine un saludo. Las curvas existentes EmpuEaseOut/EmpuEaseMove y el recorrido compartido de 270 ms son punto de partida; no introducir otro sistema de tiempos para el mismo gesto.

## 9. Límites de energía, accesibilidad y verdad

- En reposo prolongado: sin loop ambiental; conservar la ventana actual de 10 s. Animar la carga solo mientras su estado, visibilidad y ciclo de vida lo requieran, con coste medido; no usarla como excusa para movimiento ambiental ilimitado.
- Reducir movimiento: poses legibles y cambio de expresión suave; quitar caídas, recorridos, saltos y partículas. Si el sistema deshabilita animadores, cambio estático. La preferencia se aplica también a la transición compartida y a la gorra.
- Mascota oculta: contenido y acciones siguen funcionando. No meter una instrucción esencial solo en la mirada, en un gesto o en una burbuja que desaparece.
- TalkBack no anuncia parpadeos, cada cuadro, ni la pose decorativa. Los mensajes de estado y acciones funcionales tienen texto accesible y orden de foco estable.
- No seguir dedos sobre datos privados ni inspeccionar contraseñas; un foco geométrico basta. Sin micrófono ni cámara para inferir estado de ánimo.
- Confirmaciones duraderas en UI; la animación no sustituye error, texto de envío, estado de candidatura o recibo.
- Objetivo futuro de fluidez: pantalla de 60 Hz sin trabajo adicional que fuerce superar su presupuesto aproximado de 16,7 ms por cuadro. No afirmar FPS, peso, cero recomposiciones ni mejora de batería sin medir en dispositivo.
- Precargar/reutilizar arte necesario, sin decodificar PNG grandes ni cambiar recursos por cuadro. Un rig base con piezas reutilizadas; comprobar si alguna vestimenta requiere recurso separado sin multiplicar todas las combinaciones.
- El volumen ilustrado es referencia 2.5D: necesita construcción por capas y ajuste visual. Un PNG generado no se convierte automáticamente en un rig, ni garantiza una reproducción tridimensional idéntica.

## 10. Lo que deliberadamente no se anima

| Candidato | Motivo para descartarlo |
| --- | --- |
| Caída y giro completos en cada pestaña | Frecuencia alta; hace sentir lenta la navegación. Usar A22 corto |
| Caminar sobre ofertas, conversación o formularios | Obstaculiza lectura y acciones. Solo S03 en espacio reservado |
| Llorar o enfadarse por ausencia o retirada | No ayuda al trabajo y presiona emocionalmente |
| Confeti por cada casilla o letra | Repetición, ruido y coste sin beneficio |
| Boca moviéndose con texto sin audio | Simula voz; A32 requiere reproducción real |
| Empu tecleando mientras la empresa responde | Inventaría una actividad ajena |
| Porcentaje de análisis que avanza por tiempo | Inventaría progreso; usar estado indeterminado real |
| Éxito antes de respuesta de guardado | Rompe la relación entre gesto y resultado |

## 11. Seis oportunidades de aplicación con más impacto

Inventario completo no significa activar todo a la vez. Para integrar después, estas son las situaciones de mayor valor:

| Prioridad | Ubicación actual | Hoy, según código leído | Finalidad/frecuencia | Propuesta inicial |
| --- | --- | --- | --- | --- |
| 1 | Empu.kt:45 y dibujo facial | Enum mezcla emociones y tareas; rostro del humano anterior | Indicación de estado, habitual | Separar expresión/acción y mezclar cara en 180–250 ms; parpadeo 120 ms |
| 2 | EmpuDirector.kt:25 y 106 | Prioridades y ventana activa ya existen | Evitar saltos de contexto, continua | Reutilizar director y ventana 10 s para todo el rig |
| 3 | EmpuShared.kt:27 | Transferencia compartida con arco, 270 ms | Continuidad espacial, frecuente | Conservar tiempo corto, último destino e instancia única; reducción de movimiento |
| 4 | EmpuAmbient.kt:137 | Exploración ambiental ya preparada | Orientación y deleite, rara | Adaptar S03 a espacio real y límites; cancelar al tocar/escribir |
| 5 | EmpuArrival.kt:79 | Saludo separado ya existe | Bienvenida, ocasional/primera vez | S01 y A09 sin demorar pantalla, saludo completo solo al inicio |
| 6 | Empu.kt y estados desde ViewModels | Modos de carga/revisión/éxito existentes, no repertorio Rive | Indicación y confirmación, ocasional | A14/A15 ligados a operación real y A25 solo tras confirmación |

Las rutas anteriores son referencias del código local revisado, no una observación nueva en teléfono. No se realizó auditoría completa de cada pantalla durante esta tarea de definición.

## 12. Producción posterior, en orden

1. **Modelo por capas y giro de referencia.** Traducir el Empu aprobado a arte editable frontal y tres cuartos coherentes; definir anclajes de cap/ropa y contorno opaco. Hoja de rig, no rediseñar mascota.
2. **Cara y movimiento base.** Producir los 16 presets; comprobar primero los pares que se parecen. Caminar, apoyar, saludar, mirar y cancelar deben sentirse bien antes de partículas o escenas largas.
3. **Conectar el director.** Mantener eventos, ciclo de vida y preferencias. Un gesto por resultado con ID. Llegadas y transferencias compatibles, sin dos personajes ni bloqueos.
4. **Completar 32 acciones y seis secuencias.** Construidas como combinaciones reutilizables. Vestimentas heredarán anclajes; accesorios compatibles. A32 se deja desactivada mientras no haya audio real.
5. **Integración por recorrido.** CV, publicación, postulación, bitácora, mensajes y estados vacíos según matriz. No repetir el mismo cameo en todos.
6. **Acabado y comprobación física.** Bordes, paletas, claro/oscuro, ropa y gorra sin recortes. Navegación rápida, teclado, cancelación de cargas, TalkBack y reducción de movimiento. Respetar preferencia del usuario sobre pruebas: no ejecutar ahora baterías de app por esta documentación; compilación cuando se cambie código.

Entregables posteriores: archivo fuente editable/rig, .riv generado compatible con Android elegido, contrato real de inputs/eventos, demostración reproducible de movimientos y PNG estáticos de poses necesarios. **Ahora solo existen esta definición y la lámina conceptual; no se acredita ninguna animación nueva instalada.**

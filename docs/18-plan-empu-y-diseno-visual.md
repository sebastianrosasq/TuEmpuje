# Plan: Empu más real y diseño visual

Fecha: 30 de noviembre de 2026 · Base: rama `v3/etapa-a`.

**Objetivo principal:** que Empu se sienta **real**, como un personaje vivo y creíble que respira, mira, piensa y reacciona a lo que pasa, sin perder su estilo de caricatura (gorra menta, mochila, contorno grueso). «Real» aquí significa **creíble en su comportamiento**, no fotorrealista.

Las mejoras se ordenan por impacto. Cada una indica tamaño relativo (S < 1 día, M 1–3 días, L > 3 días) y cómo se comprueba.

---

## 1. Por qué hoy Empu no se siente real

Diagnóstico del código (`ui/components/Empu.kt`):

| Problema | Efecto | Evidencia |
|---|---|---|
| No tiene cejas | «Preocupado», «pensando» y «neutral» se parecen; pierde la mitad de la expresión | Solo ojos ovalados y boca |
| Parpadeo de golpe | Pasa de ojo abierto a línea en un frame: se ve mecánico | `blink` es verdadero o falso |
| Cambios de ánimo instantáneos | Boca y ojos saltan de una forma a otra | Formas elegidas con `when (mood)` sin interpolar |
| Brazos y piernas rectos, manos ovaladas | Gestos rígidos, sin intención | Dos `drawLine` por extremidad |
| Casi sin movimiento secundario | El cuerpo se mueve como una sola pieza | Solo la mochila acompaña |
| Mismo reposo siempre | Se nota el bucle y deja de parecer vivo | Una respiración senoidal fija |
| Se recompone en cada frame | Trabajo de más mientras se anima | Lee `idle.value` y `action.value` al componer |
| Crea ~15 formas nuevas por frame | Basura en memoria y posibles microtirones | `Path()` dentro de cada dibujo |

## 2. Decisión técnica

Seguir con **Empu dibujado en Compose** (0 MB, control total, ya integrado con el director). Rive o dotLottie quedan como opción solo para 2–3 momentos especiales o si se suma un animador (comparativa en el análisis del 30 de noviembre). No se mantienen dos motores para la misma pose.

## 3. Lo más importante para que Empu sea real

Prioridad 1 es imprescindible; prioridad 2 lo vuelve creíble; prioridad 3 lo pule.

### Prioridad 1 — Base fluida y cara expresiva

| # | Mejora | Tamaño | Cómo se comprueba |
|---|---|---|---|
| E1 | **Animar al dibujar, no al componer:** pasar las fases como lambdas y leerlas en el `Canvas` | S | Recomposiciones de Empu ≈ 0 mientras respira (Layout Inspector) |
| E2 | **Reutilizar formas** con `drawWithCache` / `Path.rewind()` | S | Sin asignaciones por frame en el perfilador de memoria |
| E3 | **Cejas** con 5 posiciones: neutral, alegre, preocupada, sorprendida, concentrada | M | Las 5 expresiones se distinguen en una captura sin leer el estado |
| E4 | **Párpados reales:** bajan y suben en ~120 ms; parpadeo doble ocasional; ojos entrecerrados al sonreír | S | El parpadeo ya no salta en un frame |
| E5 | **Transición suave entre ánimos:** boca, ojos y cejas se interpolan en 180–250 ms | M | Ningún cambio de ánimo salta de forma |

### Prioridad 2 — Comportamiento creíble

| # | Mejora | Tamaño | Cómo se comprueba |
|---|---|---|---|
| E6 | **Mirada que acompaña:** las pupilas siguen el dedo cerca de Empu y miran el campo donde se escribe | M | Se ve en cualquier formulario con Empu visible |
| E7 | **Poses por ánimo con resortes:** brazos, inclinación de cabeza y torso; anticipación, exceso y asentamiento | M | Cada cambio de pose tiene inicio, pico y reposo |
| E8 | **Movimiento secundario:** gorra y visera con retraso, mochila con resorte, brazos que siguen al cuerpo | M | Al saltar o caminar, cada pieza llega en un momento distinto |
| E9 | **Reacciones a hechos reales** (vía director): postular → «enviado»; selección → celebrar; error → preocupado; escribir mensaje → mira el teclado | M | Cada evento dispara su reacción una sola vez |
| E10 | **Reposo variado:** respiración con ritmo ligeramente irregular, mirar a un lado, acomodarse la gorra, estirarse; siempre dentro de la ventana de 10 s después de interactuar | S | El reposo no se repite igual dos veces seguidas; sin frames en reposo prolongado |

### Prioridad 3 — Acabado

| # | Mejora | Tamaño |
|---|---|---|
| E11 | **Brazos con codo curvo y manos con forma** (palma y pulgar) para saludar, señalar y celebrar | M |
| E12 | **Contorno de grosor variable**, luz de borde con el color de la paleta y sombra de contacto que se encoge al saltar | S |
| E13 | **Respiración que mueve hombros y pecho**, no solo traslada el cuerpo | S |

## 4. Cambios visuales de la app

| # | Cambio | Por qué | Tamaño |
|---|---|---|---|
| V1 | **Ilustraciones en el estilo de Empu** (mismo trazo, contorno y paleta), o mostrar a Empu en una pose del contexto | Hoy conviven ilustraciones pictóricas con sombreado suave y un Empu plano con contorno grueso: dos estilos en la misma pantalla | L |
| V2 | **Tipografía de marca** redondeada que combine con Empu, como fuente descargable | Hoy se usa la sans del sistema; casi no suma peso y da identidad | S |
| V3 | **Iconos uniformes** con Material Symbols Rounded | Combinan con las formas de Empu | S |
| V4 | **Modo oscuro afinado:** más separación entre superficies y acentos menos saturados | Mejor lectura y menos cansancio | S |
| V5 | **Jerarquía de tarjetas:** pago y plazo con más peso, texto secundario más claro | La decisión se toma de un vistazo | S |

## 5. Optimizaciones de diseño e interacción

| # | Cambio | Por qué | Tamaño |
|---|---|---|---|
| D1 | **Transición tarjeta → detalle** que expande la tarjeta, como ya hace Empu entre pantallas | Da continuidad y orientación | M |
| D2 | **Microinteracciones:** el marcador de guardar con rebote, «Postular» que cambia a «Enviado ✓», respuesta háptica al postular y guardar | Confirma cada acción sin texto extra | S |
| D3 | **Carga con esqueletos** con la forma de las tarjetas en lugar de un indicador girando | La espera se siente más corta y sin saltos de diseño | S |
| D4 | **Estados vacíos con una sola acción clara** y Empu en una pose del contexto | Menos texto, más guía | S |

## 6. Orden de trabajo

1. **E1–E2** (fluidez) → mide antes y después.
2. **E3–E5** (cara expresiva): es el mayor salto en realismo.
3. **D2–D3** (microinteracciones y esqueletos).
4. **E6–E10** (comportamiento creíble).
5. **V2–V5** (tipografía, iconos, modo oscuro, tarjetas).
6. **E11–E13 y D1** (acabado y transición).
7. **V1** (ilustraciones): antes hay que acordar el estilo.

## 7. Criterio de «Empu se siente real»

- Ninguna expresión ni pose cambia de golpe.
- Cada estado de ánimo se reconoce en una captura sin leer el texto.
- Reacciona a lo que la persona hace (tocar, escribir, postular, recibir una respuesta) y solo a eso.
- Nunca dos Empu en pantalla ni dos reacciones a la vez.
- 0 frames dibujados en reposo prolongado y 0 recomposiciones por animación.
- Con «Animaciones: ninguna», conserva expresiones estáticas y confirmaciones, sin movimiento.

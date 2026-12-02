# Propuesta visual de Empu para Rive

**Decisión posterior:** el usuario aprobó como modelo final el Empu escalonado y pasó a explorar vestimentas. Referencia de identidad en `../identidad-aprobada/`; conjuntos conservados y colección nueva en `../vestuario/`. Las alternativas morfológicas de este directorio quedan como antecedentes. No hay cambio de mascota en Android ni rig Rive todavía.

## Dirección vigente: recuperar al Empu original

Último ajuste solicitado: `empu-base-menta-v1.png` aclara la versión original refinada a menta, usando la opción Menta de la lámina del usuario como referencia de color. Herramienta: image_gen integrado. Prompt completo en `empu-base-menta-v1-prompt.txt`. Se preservan escalones, rostro, saludo y pies; sin ropa ni cintas. PNG de exploración con canal alfa; requiere pulido de bordes para producción, no es el recurso final de Android. Referencia anterior intacta.

Exploración más reciente: el usuario pidió cambios del personaje, no solo vestimenta. `empu-cambios-de-forma-v3.png` compara Compacto, En avance, Modular, Cinta viva, Orgánico y Plegado. Se varían silueta, proporciones, construcción de escalones, rostro y extremidades, sin ropa. Imagen generada con image_gen a partir del original refinado; prompt completo en `empu-cambios-de-forma-v3-prompt.txt`. Modular conserva claramente la progresión escalonada; Cinta viva es una reinterpretación más distante, sin los tres escalones rígidos originales. Las expresiones mostradas son bocetos de identidad, no guía final de personalidad. Ninguna alternativa seleccionada ni implementada; anteriores preservadas.

El usuario pidió conservar la propuesta refinada y comparar al menos seis variantes siguiendo ese mismo modelo. `empu-original-seis-variantes-v2.png` muestra Esencia, Cintas, Menta, Nocturno, En marcha y Primer empleo. Herramienta, referencia y resumen del prompt en `empu-original-seis-variantes-v2.md`. La versión anterior sigue intacta. Las marcas generadas son ilustrativas: se sustituirán por el SVG real al producir. Falta elegir variante; sin cambios Android/Rive.

El usuario eligió trabajar con el primer Empu de cuerpo verde escalonado, localizado en `entregables/tuempuje-video/public/empu.png`. Las exploraciones humanas y no humanas que siguen quedan como antecedentes; no representan la identidad seleccionada.

`empu-original-refinado-v1.png` conserva los tres niveles ascendentes hacia la derecha, ojos blancos y sonrisa, con volumen suave, cejas, mano saludando y pies cortos. Propuesta PNG de 1254×1254 con transparencia, creada con image_gen integrado a partir del original. Hubo una segunda pasada para retirar el halo exterior de la primera generación. Prompt completo en `empu-original-refinado-v1-prompt.txt`.

Es una propuesta estática para revisión: el borde y su lectura a tamaño pequeño requieren acabado antes de producción. No es un rig Rive ni una animación. No se reemplazaron los recursos actuales ni se modificó Android. La silueta escalonada debe seguir visible si después se añaden prendas o accesorios.

La exploración intermedia `empu-conceptos-materiales-v3.png` probó Cinta, Mochila y Brote en tres situaciones. Se inspiró en principios generales de volumen y adaptación contextual documentados por Android (https://blog.google/products/android/modern-look/) y expresividad de formas de Microsoft (https://github.com/microsoft/fluentui-emoji); no se copiaron personajes. Su prompt está en `empu-materiales-v3-prompt.txt`. El usuario redirigió después el trabajo hacia Empu original.

2 de diciembre de 2026. `empu-rive-propuesta-v1.png` es una referencia visual generada con la herramienta integrada image_gen (skill imagegen), no una exportación de Rive ni una captura de la app.

Entrada: `docs/assets/empu/empu-saluda.png`, exportación del personaje actual. El usuario eligió Rive y pidió ver una propuesta antes de aplicar el diseño. No se modificó Empu.kt ni se reemplazaron los PNG canónicos.

Dirección: conservar rostro crema, gorra y mochila menta, pelo y contorno oscuros, short y zapatillas azul oscuro; corregir opacidad del rostro; luz suave coherente; manos con pulgar y brazos continuos; camiseta distinguible; torso y piernas más presentes; cejas y brillos claros; detalles internos más finos.

El emblema generado en la gorra es orientativo: al construir el personaje debe insertarse el SVG original de TuEmpuje, no copiar una aproximación del bitmap. Falta la revisión del usuario de esta propuesta; no se presenta como diseño final aprobado.

## Prompt aplicado (resumen fiel)

Una sola ilustración de cuerpo completo del MISMO Empu de referencia, saludando sobre fondo transparente, alta resolución y margen sin recortes. Refinamiento vectorial con volumen suave, sin fotorealismo ni plástico brillante. Cabeza completamente opaca sin tirantes/cuerpo visibles a través. Sombra bajo visera y mentón, brillos moderados en gorra y zapatos. Manos redondeadas con pulgar, articulaciones continuas. Camiseta marfil con cuello/mangas, tirantes definidos y bolsillo/cierre en mochila. Torso ligeramente mayor y piernas algo más largas, conservando cabeza grande. Cejas expresivas, ojos ovalados con brillo blanco, rubor suave y sonrisa segura. Contorno exterior fuerte y líneas interiores finas. Menta #4FE2AE a #0D9D78, crema #FFF6E4, azul #243946, contorno #101C25. Emblema pequeño de cintas ascendentes en gorra. Sin texto, interfaz, marcos, partículas ni otros personajes.

Este PNG no sustituye el rig, el dibujo vectorial por capas, las expresiones ni las animaciones que habría que producir y verificar con Rive.

## Exploración v2: siluetas no humanas

El usuario pidió más originalidad y vestimentas creativas, permitiendo un personaje no humano. `empu-conceptos-no-humanos-v2.png` reúne seis alternativas generadas con image_gen integrado: Brote, Chispa, Colibrí, Vizcacha, Sillar y Cometa. Son propuestas; ninguna sustituye al Empu actual ni está aprobada como identidad final.

Prompt de la lámina: seis personajes no humanos distintos en cuadrícula 3×2 sobre fondo marfil, ilustración vectorial con volumen suave, menta/crema/azul y acentos coral; cada uno con silueta, rostro integrado, vestimenta y accesorios propios. Brote con hojas/overol/pañuelo; Chispa de cinta/llama con chaleco; Colibrí andino con chaqueta y bolso para CV; Vizcacha con overol y bandana; piedra de sillar viva con delantal de trabajo y lista; Cometa viva con bufanda y bolso. Contornos claros, expresiones cálidas y anatomía preparable para rig 2D. Sin interfaz, fotos ni personaje humano repetido. Etiquetas cortas con sus nombres.

Antes de producir el rig habrá que simplificar los detalles para tamaño pequeño y sustituir marcas generadas por los recursos reales que se aprueben. No hay archivo Rive ni animaciones derivadas de esta lámina todavía.

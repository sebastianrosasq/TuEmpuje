# Empu escalonado — fuente Rive fiel

Proyecto nuevo; `../empu-rive/` conserva el intento rechazado y NO es la fuente de Android.

## Fuente y alcance

Referencia definitiva: `../../docs/assets/empu/identidad-aprobada/referencia-definitiva-usuario.png`. Prendas y paletas según las colecciones aprobadas en `../../docs/assets/empu/`.

El cuerpo, gorra, brazos, pies y prendas parten de piezas raster con iluminación suave. El estudio local `tools/empu-studio/` ajusta las ocho prendas a la curvatura del cuerpo y hornea una textura única de torso y vestuario para cada una de las tres paletas. Android carga solo la textura del conjunto visible: no superpone prendas planas sobre Empu. Los ojos, cejas y bocas son controles vectoriales que permiten interpolar gestos. Es un rig 2.5D, sin cámara 3D libre.

`artwork.rml` conserva IDs estables, quads UV por pieza y diez líneas de tiempo corporales: reposo, saludo, caminar, celebrar, pensar, señalar, escribir, consultar, asentir y apoyar. Correr reutiliza caminar acelerado. `scene.rml` define el contrato de datos. Android interpola 16 expresiones, postura y mirada sin reconstruir paths por cuadro. El director existente decide prioridad y cancelación. El catálogo conceptual de 32 acciones y seis secuencias no equivale a 32 animaciones implementadas.

## Prompts y procedencia

- `art/parts-flujo.png`: atlas transparente de seis piezas, 3 columnas × 2 filas; cuerpo escalonado sin cara, gorra de cintas con visera marfil, brazo izquierdo, brazo derecho, pie izquierdo y derecho. Mantener volumen, proporciones y luz superior izquierda de las referencias; ninguna cabeza humana, texto ni fondo. Fuente: referencia definitiva y gorra v1.
- `art/garments.png`: atlas transparente 4 × 2 de prendas separadas, sin mascota/manos/props: chaleco utilitario azul; camisa marfil; chaqueta coral; delantal crema; sudadera azul; varsity marfil/azul; chaleco logístico; sobrecamisa organizador. Fuente: colección aprobada de vestuario. Cada pieza conserva detalles de bolsillos, cierres y marca.
- `art/parts-prisma.png`: edición del atlas Flujo, cambiando únicamente material a lavanda `B69AF6`, luces `CBB8FF`, sombras `7655AE`, gorra `8864D6/624A9B`; misma disposición, visor sin cambio.
- `art/parts-horizonte.png`: edición del atlas Flujo a coral `FF947F`, luces `FFA997`, sombras `C76055`, gorra `FF806B/B75349`; misma disposición, visor sin cambio.

Los PNG originales se conservan como fuentes de arte; no se referencian rutas temporales en la app. `node tools/empu-studio/bake.mjs` reproduce los 24 archivos `android/app/src/main/res/raw/empu_<paleta>_<conjunto>.webp` y `art/default-work.webp`. `review.py` exporta una matriz visual de paletas, atuendos y gestos desde Rive. `export-poses.py` produce cuatro poses transparentes sin incluir su pantalla de calibración en la APK.

## Compilar y revisar

Usar el ejecutable local de Rive CLI 1.12.0 indicado en `docs/CONTINUIDAD.md`:

```text
rive assets/empu-rive-fiel --verify --format=json
rive inspect assets/empu-rive-fiel --summary
rive assets/empu-rive-fiel --screenshot=<ruta-absoluta.png> --advance=30
rive assets/empu-rive-fiel --publish=local --format=json
```

`rive assets/empu-rive-fiel` abre la vista previa local. No se abre automáticamente ni se publica en la web. La exportación local usa la sesión ya autorizada, sin compras; Rive informó pantalla de marca del plan gratuito. Conservarla. Las poses transparentes son renders nativos de Rive procesados a partir de dos fondos de calibración, no capturas de Android.

Archivo Android: `android/app/src/main/res/raw/empu_fiel.riv`. Copiarlo después de exportar una revisión; verificar que no quede desfasado respecto a las fuentes. Los atlas de Prisma/Horizonte se cargan localmente sobre el mismo rig, sin red ni claves.

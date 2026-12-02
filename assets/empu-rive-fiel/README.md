# Empu escalonado — fuente Rive fiel

Proyecto nuevo; `../empu-rive/` conserva el intento rechazado y NO es la fuente de Android.

## Fuente y alcance

Referencia definitiva: `../../docs/assets/empu/identidad-aprobada/referencia-definitiva-usuario.png`. Prendas y paletas según las colecciones aprobadas en `../../docs/assets/empu/`.

El cuerpo, gorra, brazos, pies y prendas son piezas raster con iluminación suave generadas con la herramienta integrada `image_gen`, conservando la referencia. Los ojos, cejas, mejillas y bocas son controles vectoriales simples para poder interpolar gestos. No es un modelo 3D con cámara libre, ni una imagen de cuerpo entero que solo se traslada.

`artwork.rml` conserva IDs estables, quads UV por pieza, prendas con opacidad y seis animaciones corporales (reposo, saludo, caminar, celebrar, revisar/pensar, señalar). `scene.rml` define el contrato de datos. Android interpola los controles de 16 expresiones y la mirada sin reconstruir paths por cuadro. El catálogo completo de 32 acciones y seis secuencias sigue siendo el criterio de cierre; no se acredita por contar estos presets.

## Prompts y procedencia

- `art/parts-flujo.png`: atlas transparente de seis piezas, 3 columnas × 2 filas; cuerpo escalonado sin cara, gorra de cintas con visera marfil, brazo izquierdo, brazo derecho, pie izquierdo y derecho. Mantener volumen, proporciones y luz superior izquierda de las referencias; ninguna cabeza humana, texto ni fondo. Fuente: referencia definitiva y gorra v1.
- `art/garments.png`: atlas transparente 4 × 2 de prendas separadas, sin mascota/manos/props: chaleco utilitario azul; camisa marfil; chaqueta coral; delantal crema; sudadera azul; varsity marfil/azul; chaleco logístico; sobrecamisa organizador. Fuente: colección aprobada de vestuario. Cada pieza conserva detalles de bolsillos, cierres y marca.
- `art/parts-prisma.png`: edición del atlas Flujo, cambiando únicamente material a lavanda `B69AF6`, luces `CBB8FF`, sombras `7655AE`, gorra `8864D6/624A9B`; misma disposición, visor sin cambio.
- `art/parts-horizonte.png`: edición del atlas Flujo a coral `FF947F`, luces `FFA997`, sombras `C76055`, gorra `FF806B/B75349`; misma disposición, visor sin cambio.

Los PNG originales se copiaron del directorio de imágenes generadas al repositorio; no se referencian rutas temporales en la app. El borde de los atlas y la caída de las prendas requieren revisión ampliada antes de dar por aprobada su calidad final.

## Compilar y revisar

Usar el ejecutable local de Rive CLI 1.12.0 indicado en `docs/CONTINUIDAD.md`:

```text
rive assets/empu-rive-fiel --verify --format=json
rive inspect assets/empu-rive-fiel --summary
rive assets/empu-rive-fiel --screenshot=<ruta-absoluta.png> --advance=30
rive assets/empu-rive-fiel --publish=local --format=json
```

`rive assets/empu-rive-fiel` abre la vista previa local. No se abre automáticamente ni se publica en la web. La exportación local usa la sesión ya autorizada, sin compras; Rive informó pantalla de marca del plan gratuito. Conservarla. Los renders CLI actuales llevan fondo del visor; no presentarlos como PNG transparentes exportados de Android.

Archivo Android: `android/app/src/main/res/raw/empu_fiel.riv`. Copiarlo después de exportar una revisión; verificar que no quede desfasado respecto a las fuentes. Los atlas de Prisma/Horizonte se cargan localmente sobre el mismo rig, sin red ni claves.

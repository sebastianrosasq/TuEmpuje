# Presentación final de TuEmpuje

Fuente archivada de la presentación de ocho láminas «Empezar también cuenta». Se preservan Andrea, Empu actual, una captura reciente, QR, marca de agua central, Barlow e IBM Plex Mono y entradas ascendentes de 0,45 s. Archivar estas fuentes no cambia la presentación ni la aplicación.

## Contenido

- `build.mjs`: genera el PPTX editable y renders de trabajo.
- `finish.ps1`: abre solo el borrador propio en PowerPoint, añade las animaciones e incrusta las fuentes mediante Office.
- `finalize.mjs`: valida el paquete, la geometría, las fuentes y la reimportación antes de escribir la entrega.
- `runtime-config.mjs`: recibe las rutas de las herramientas mediante variables de entorno, sin rutas de usuario fijas.
- `assets/`: única captura utilizada y los dos QR.
- `fonts/`: Barlow Black, Barlow e IBM Plex Mono con sus licencias OFL.

El logo y Empu se leen de `docs/assets/`. No se incluyen herramientas de exportación en ningún source set de Android.

## Reconstrucción opcional

Ejecutar desde la raíz del repositorio. Requiere el runtime de presentaciones de Codex (`@oai/artifact-tool`, `skia-canvas`, `sharp` y helpers), Node.js, Python y PowerPoint instalado en Windows. El runtime es una herramienta externa de autoría, no una dependencia de la app ni un paquete distribuido aquí.

Configurar con las rutas obtenidas del runtime disponible en ese equipo:

```powershell
$env:TUEMPUJE_ARTIFACT_MODULE = '<ruta a artifact_tool.mjs>'
$env:TUEMPUJE_PRESENTATIONS_SKILL_DIR = '<carpeta de la skill presentations>'
$env:TUEMPUJE_PRESENTATION_PYTHON = '<ruta a python.exe del runtime>'
$env:RUNTIME_NODE_MODULES = '<carpeta node_modules del runtime>'

node .frontend-slides/tuempuje-final/build.mjs
powershell -NoProfile -ExecutionPolicy Bypass -File .frontend-slides/tuempuje-final/finish.ps1
node .frontend-slides/tuempuje-final/finalize.mjs
```

Instalar las tres fuentes antes del paso de Office. Los archivos de trabajo se escriben en `tmp/presentation-final/` y la entrega en `entregables/diapositivas/TuEmpuje-reconstruida.pptx`; ambas carpetas están ignoradas por Git. Puede configurarse una entrega diferente con `TUEMPUJE_PRESENTATION_OUTPUT`. El finalizador y el paso de Office rechazan sobrescribir su salida existente: archivar la ejecución previa antes de reconstruir.

Las fuentes y animaciones se comprobaron en PowerPoint durante la entrega original. Su conversión a Google Slides requiere revisión allí. Las pantallas y propuestas visuales no prueban que nuevas operaciones de IA estén implementadas en la app.

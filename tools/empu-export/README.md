# Exportación fiel de Empu

> Histórico: este procedimiento corresponde al Empu humano retirado. No ejecutarlo
> para la fase 11. La fuente vigente es `assets/empu-rive-fiel/` y los presets
> faciales de `EmpuRive.kt`. `tools/render-empu-rive.py` permite revisar los 16
> gestos con el render nativo CLI, sin copiar pruebas al APK. Sus capturas tienen
> fondo del visor; no reemplazan la exportación PNG transparente pendiente.

Las imágenes de `docs/assets/empu/` se obtuvieron del método privado
`drawEmpuCharacter` del archivo real `Empu.kt`, sin redibujar sus formas.
Son PNG RGBA de 1536 × 1536, con fondo transparente.

`EmpuAssetExportTest.kt` es una herramienta archivada fuera de los source sets de
Android. No es una pantalla ni se incluye en la APK.

## Procedimiento de reproducción

1. Copiar temporalmente la prueba a
   `android/app/src/test/java/pe/tuempuje/app/ui/components/`.
2. Añadir temporalmente `testImplementation("org.robolectric:robolectric:4.14.1")`,
   `testImplementation("androidx.test:core:1.6.1")` y
   `android.testOptions.unitTests.isIncludeAndroidResources = true` al módulo app.
3. Usar JDK 21 y ejecutar desde `android/`:
   `gradlew testDebugUnitTest --tests pe.tuempuje.app.ui.components.EmpuAssetExportTest`.
4. Restaurar el Gradle del módulo y quitar la copia temporal de la prueba.

La prueba utiliza `CanvasDrawScope` sobre un `Bitmap` Android transparente,
Robolectric con gráficos nativos y SDK 33. Invoca el método real por reflexión;
si cambia su firma, actualizar la llamada antes de volver a exportar.

Poses: HAPPY con saludo explícito; THINKING; REVIEWING_CV; CELEBRATING.
Las diferencias de posición son las que implementa el personaje en la app.
No se añadieron ni modificaron estados en el código de producción.

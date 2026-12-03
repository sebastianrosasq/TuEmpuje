<p align="center"><img src="docs/assets/tuempuje-icono.svg" alt="Símbolo de TuEmpuje" width="120"></p>

# TuEmpuje

**Primer empleo, trabajos cortos y experiencias que pueden fortalecer un CV.**

TuEmpuje conecta en Arequipa a personas que buscan sus primeras oportunidades con personas y negocios que necesitan apoyo. Quien publica declara tareas, horario, lugar aproximado y compensación; quien postula puede presentar su perfil y un CV. Un trabajo completado y confirmado por ambas partes puede pasar a la bitácora y al CV.

**Recorrido principal:** explorar una oportunidad → revisar condiciones → postular con perfil y CV → coordinar por mensajes → registrar el resultado como experiencia confirmada. La persona o negocio que publica puede revisar candidaturas y gestionar el avance desde su propia cuenta.

<p align="center"><img src="docs/assets/empu.png" alt="Empu, mascota actual de TuEmpuje" width="170"></p>

## Estado de esta versión

La variante `demo` es una **demostración conectada al backend de desarrollo**, con datos y cuentas de prueba. No es una versión pública de producción. En el equipo de desarrollo, la APK más reciente para teléfonos arm64 está en `entregables/TuEmpuje-prioridades1-5-arm64-demo.apk`; esa carpeta no se publica en Git. Los cambios de esta rama todavía no están integrados en `main` público.

| Área | Implementado en la base de trabajo | Límite conocido |
| --- | --- | --- |
| Oportunidades | Buscar, filtrar, guardar, publicar, editar, postular, conversar y seguir el estado; mapa de distrito con OpenStreetMap en ubicaciones reconocidas | Faltan recorridos integrales recientes en dos teléfonos y oportunidades reales autorizadas; el mapa no señala una dirección exacta |
| Perfil y CV | Bitácora, experiencias, extracción revisable desde PDF, borradores y plantillas | El CV general adjunto usa hasta 700 kB; el piloto privado de Supabase permite hasta 5 MB solo a cuentas habilitadas |
| Empu e IA | Mascota 2.5D en Rive con vestuario y paletas contextuales; Gemini mediante Firebase AI Logic para tareas personales | El resumen privado de candidatos está desplegado y sus secretos están configurados en el entorno demo, pero falta una solicitud autorizada con requisitos confirmados para verificarlo |
| Seguridad | Firebase Auth, reglas Firestore, almacenamiento privado y flujos de reportes, bloqueo y eliminación | La moderación tiene una cuenta demo autorizada; eliminación, permisos y avisos push requieren pruebas de extremo a extremo |

La aplicación **no procesa pagos** ni verifica por sí sola la identidad de empresas o personas. Las condiciones y compensaciones son las declaradas en cada publicación. Antes de recibir usuarios reales hacen falta fuentes de oportunidades, operación de moderación, privacidad, soporte y configuración de producción independientes.

## Capturas de la demo

Pantallas reales de la app en un Redmi durante la revisión del 3 de diciembre de 2026. Los estilos y paletas son configurables; estas capturas muestran Flujo y Prisma en modo oscuro.

| Publicar · Flujo | Mensajes · Prisma | Actividad · Prisma |
| --- | --- | --- |
| <img src="docs/assets/capturas/publicar-flujo.png" alt="Formulario para publicar una oportunidad con Empu" width="250"> | <img src="docs/assets/capturas/mensajes-prisma.png" alt="Mensajes vacíos con ilustración y Empu" width="250"> | <img src="docs/assets/capturas/actividad-prisma.png" alt="Actividad de una cuenta publicadora con Empu" width="250"> |

## Diseño y tecnología

- Android: Kotlin, Jetpack Compose, Material 3, una `MainActivity` y Navigation Compose.
- Presentación: ViewModels con `StateFlow` y flujo unidireccional para los recorridos principales; hay migraciones de arquitectura todavía pendientes.
- Datos: Firebase Authentication y Firestore, Room en el dispositivo y Supabase Storage privado para archivos habilitados.
- IA: Gemini mediante Firebase AI Logic para asistencia personal; los datos propuestos se muestran para revisión y no deben convertirse automáticamente en hechos confirmados.
- Interfaz: **Editorial, Impulso y Pasaporte**. Cada una admite las paletas **Flujo, Prisma y Horizonte**, con modo claro, oscuro o del sistema.
- Empu: rig Rive 2.5D con respaldo estático por paleta. La referencia visual vigente está en `docs/assets/empu/identidad-aprobada/`.
- Servidor de desarrollo: endpoints de autorización, avisos, eliminación y moderación en Supabase Edge Functions; la ruta REST de oportunidades está preparada sin desplegar.

Las decisiones de producto, el estado técnico y los límites comprobados se registran en [Continuidad](docs/CONTINUIDAD.md), [tareas](docs/TAREAS.md) y la [auditoría de Empu](docs/27-auditoria-empu-fase11.md).

## Compilar

1. Instala JDK 17 o 21 y Android SDK 36. Abre `android/` en Android Studio o usa Gradle desde esa carpeta. Las pruebas de reglas de Firestore requieren JDK 21.
2. Configura los archivos locales descritos en [infra/README.md](infra/README.md) y en las propiedades de ejemplo, sin subir credenciales a Git.
3. Para compilar la variante de demostración en Windows:

```powershell
cd android
.\gradlew.bat compileDemoKotlin
.\gradlew.bat assembleDemo
# Opcional: APK menor para un teléfono arm64; la compilación normal sigue siendo universal.
.\gradlew.bat -PtuempujeDemoAbi=arm64-v8a assembleDemo
```

La APK se genera en `android/app/build/outputs/apk/demo/`. `demo` aplica R8 y reducción de recursos. El parámetro `tuempujeDemoAbi` limita la biblioteca nativa a la arquitectura indicada: la APK arm64 de esta revisión mide 25,547,558 bytes frente a 48,851,086 bytes de la universal anterior y no se instala en dispositivos x86. Una compilación correcta confirma que se genera el paquete; no valida los recorridos en un teléfono ni la operación de los servicios. La firma y configuración de esta variante son de prueba.

La integración y las comprobaciones automáticas están definidas en `.github/workflows/ci.yml`, pero los commits recientes deben integrarse y pasar CI juntos antes de considerarlos reproducibles desde `main`.

## Estructura

```text
android/       Aplicación Android y pruebas locales
infra/         Reglas, funciones y configuración de servicios
tools/         Utilidades administrativas y del arte de Empu
docs/          Decisiones, auditorías y recursos visuales
entregables/   APK y materiales de demostración
```

No incluyas claves, contraseñas, archivos `*.local.properties` ni credenciales de servicios en commits o capturas. La documentación de [infraestructura](infra/README.md) describe los límites de cada entorno.

## Equipo

Sebastián Rosas Quispe · Daniela Grecia Apaza Cano · Tomás Gabriel Cary Bernal · Heidi Nicole Zela Contreras. Proyecto del curso de Programación en Móviles, Tecsup Arequipa.

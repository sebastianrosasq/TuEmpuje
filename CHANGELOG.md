# Cambios de TuEmpuje

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Las versiones `demo` se prueban en dispositivo real antes de etiquetarse.

## [Sin publicar]

### Añadido
- Línea base de la Fase 0 con métricas de arranque, memoria, tamaño y controles reproducibles (`docs/15-baseline-fase-0.md`).
- Prueba de contraste WCAG AA de las 18 combinaciones de interfaz, paleta y modo.
- Director único de Empu: prioridades, cancelación al interactuar y una sugerencia por pantalla.
- CV privado de hasta 5 MB activo en Supabase, con prueba de autorización de 15 casos contra el proyecto real.
- Contrato de salida de la IA que retira hechos inventados y datos de contacto, con conjunto dorado de 18 casos.
- Ciclo de vida de oportunidades (publicada, pausada, cubierta, vencida, retirada) con acciones válidas.
- Bandeja de salida de mensajes con estados y reintentos sin duplicados.
- Hitos de progreso en «Mi impulso».
- Términos versionados con sección de datos y aceptación por cuenta.
- CI en GitHub Actions y módulo de Baseline Profile y Macrobenchmark.

### Cambiado
- El documento de identidad es opcional (app y reglas de Firestore).
- «Cerrar convocatoria» pasa a «Pausar convocatoria».

### Corregido
- Un permiso de CV retirado seguía sirviéndose desde la caché de la CDN de Supabase.

## [0.2.0-demo] — 2026-11-29

### Añadido
- Variante `demo` con R8 y reducción de recursos, firmada con la clave debug y conectada al backend cloud.
- Reglas R8 para los DTO de la API REST.

### Cambiado
- Ilustraciones de estados vacíos de PNG a WebP (8 MB → 1.05 MB).
- La inicialización de Firebase usa `NON_PRODUCTION_BUILD` en lugar de `BuildConfig.DEBUG`.
- APK de 39.4 MB a 6.6 MB.

## [0.1.0] — 2026-11-28

### Añadido
- Sesiones 1 a 5: interfaces Editorial, Impulso y Pasaporte; Empu dibujado en Compose; vista previa del CV; almacenamiento privado de CV preparado para Supabase.
- Inicio «Tu próximo impulso», seguimiento de postulaciones, búsquedas guardadas y centro de contratación.

### Eliminado
- Rive y su recurso binario.

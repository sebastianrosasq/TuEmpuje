# Cambios de TuEmpuje

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Las versiones `demo` se prueban en dispositivo real antes de etiquetarse.

## [Sin publicar]

### Añadido
- Línea base de la Fase 0 con métricas de arranque, memoria, tamaño y controles reproducibles (`docs/15-baseline-fase-0.md`).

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

# Fase 0 — Línea base reproducible

Referencia verificada el 29 de noviembre de 2026 sobre el tag `v0.2.0-demo` (commit `6b9e39b`). Cualquier cambio posterior se compara contra estos valores.

## Versión de referencia

| Dato | Valor |
|---|---|
| Tag | `v0.2.0-demo` |
| Commit | `6b9e39b` |
| Variante | `demo` (R8 + shrinkResources, backend cloud, firma debug) |
| APK | `TuEmpuje-optimizada-demo.apk`, 6.65 MB |
| SHA-256 | `9d01a4ff6320ce1f0f1f6bb25d08e7cb25f6561572549785c4ebf6a35d4f5fbd` |
| Certificado de firma (SHA-256) | `88d251e0…9251cfb8` (clave debug local, la misma registrada en Firebase) |

Generar la misma APK:

```powershell
cd android; .\gradlew assembleDemo
```

Requiere `android/firebase.local.properties` y `android/app/google-services.json` (ignorados por Git).

## Controles

| Control | Resultado |
|---|---|
| Build `demo` desde un clon limpio del tag | Correcto. Contenido idéntico byte a byte a la APK entregada (excepto la firma) |
| Pruebas unitarias Android | 55 / 55 |
| Lint (`lintDemo`) | 0 errores |
| Reglas Firestore (emulador) | 46 / 46 |
| Moderación (emulador) | 5 / 5 |
| Eliminación de cuenta (emulador) | 4 / 4 |
| API de oportunidades | 1 / 1 |
| Escaneo de secretos (HEAD y 46 commits) | Sin claves privadas, `service_role`, `sb_secret_`, tokens de GitHub ni JWT |
| Escaneo de la APK | Solo contiene la API key pública de Firebase (identificador del proyecto, protegido por App Check y reglas) |
| Build `release` | No aplica: exige el entorno `production`, que aún no existe |

Las pruebas de emulador se ejecutan con JDK 21 o superior:

```powershell
cd infra; npm run test:rules; npm run test:moderation; npm run test:deletion; npm run test:opportunities-api
```

## Métricas en dispositivo

Redmi Note 14 5G (Android 16), APK `demo`, cinco mediciones con `am start-activity -W`.

| Métrica | Mediana | Rango |
|---|---|---|
| Arranque en frío | 547 ms | 503–618 ms |
| Arranque en caliente | 145 ms | 110–399 ms |
| Memoria total (PSS) tras abrir | 116 MB | — |
| Memoria gráfica | 38 MB | — |

## Tamaño

| Versión | Tamaño | Código (dex) | Recursos |
|---|---|---|---|
| `TuEmpuje-sesiones-1-a-5.apk` (debug) | 39.4 MB | 29.3 MB | 9.4 MB |
| `v0.2.0-demo` | 6.6 MB | 3.9 MB | 1.5 MB |

## Pendiente de la fase

- Frames lentos por pantalla: MIUI bloquea la inyección de toques desde `adb shell`, así que se miden con Macrobenchmark (Fase 2 y Fase 10), que usa instrumentación.
- Batería con animación activa y reducida: se mide junto con Macrobenchmark.

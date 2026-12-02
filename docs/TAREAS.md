# Estado de tareas

## T1 — AssistantViewModel con StateFlow

**Estado:** completada el 1 de diciembre de 2026 en `codex/t1-assistant-viewmodel`.

- Se creó una máquina de estado unidireccional para la asistencia de Empu: `Idle`, `Loading`, `Success` y `Error`.
- `OpportunityAssistantDialog` y `ResumeAssistantScreen` ya no invocan directamente las operaciones de IA; observan el estado y envían eventos al `AssistantViewModel`.
- Se introdujo `AssistantGateway` para mantener `EmpuAssistant` como implementación de producción y permitir asistentes falsos en pruebas.
- Se conservaron los mensajes visibles, los tiempos de espera y el contrato anti-invención existente en `AssistantContracts.kt`.
- Se añadieron pruebas unitarias de estado inicial, carga, éxito, propagación del resultado, error de red y cancelación/limpieza.

### Verificación

- `android/gradlew testDebugUnitTest`: correcto.
- `android/gradlew compileDemoKotlin`: correcto.

### Riesgos pendientes

- Las pruebas unitarias validan el ViewModel con un asistente falso; la respuesta real de Firebase AI y App Check sigue requiriendo una prueba de integración en un dispositivo autorizado.
- La lectura y previsualización del PDF continúa en la capa Android porque depende de `ContentResolver`; únicamente la solicitud de análisis se trasladó al ViewModel.

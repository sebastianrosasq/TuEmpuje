# TuEmpuje: aplicación de los temas del semestre

**Fuente:** relación de temas proporcionada para las semanas 1 a 15 · La tabla inicial conserva la planificación, y el estado verificado se resume a continuación.

## Estado verificado en el código

| Semanas | Estado actual |
|---|---|
| 1–6 | Implementados: Kotlin, modelos, Compose, estado observable, Git, navegación y Material 3 |
| 7 | Room guarda oportunidades favoritas por cuenta en el dispositivo |
| 8 | Implementado para el recorrido principal: MVVM + UDF, modelos y contratos de dominio, casos de uso y repositorios inyectados para oportunidades, perfil operativo, sesión, referencias y reportes. Los adaptadores Firebase y Retrofit viven en datos. |
| 9–10 | Implementación preparada: Retrofit consume una API REST propia de oportunidades autenticada con Firebase. Firestore queda como reserva durante la validación del servicio. |
| 11 | Firebase Authentication y Firestore conectados al entorno de desarrollo |
| 12 | Parcial: la app abre una ubicación con una aplicación de mapas mediante una intención `geo:`, no integra el SDK de Google Maps |
| 13 | Animaciones y transiciones con Compose implementadas, pendientes de evaluación en más dispositivos |
| 14 | Implementado: widget Jetpack Glance de oportunidades guardadas, con acceso directo a TuEmpuje |
| 15 | WorkManager y notificaciones periódicas implementados; no son notificaciones push inmediatas |

Estos estados describen el código, no sustituyen una prueba visual o de accesibilidad en un dispositivo físico.

El proyecto debe demostrar lo aprendido en el curso sin añadir funciones que no aporten al flujo. Para el periodo de entrega se prioriza el recorrido publicador → oportunidad → postulación → selección. Los temas avanzados se incorporarán según el tiempo disponible y sus requisitos técnicos.

## 1. Relación de los temas con TuEmpuje

| Semana | Tema | Aplicación propuesta | Cómo se comprobaría | Prioridad |
|---|---|---|---|---|
| 1 | Introducción a Android y Kotlin esencial. | Configurar el proyecto Android, definir modelos y lógica en Kotlin y ejecutar la aplicación. | La app compila y abre en un emulador o dispositivo. | Principal |
| 2 | Programación orientada a objetos en Kotlin. | Representar `Usuario`, `Oportunidad` y `Postulacion`, y separar responsabilidades entre clases y repositorios. | Crear y procesar datos de ejemplo con modelos coherentes. | Principal |
| 3 | Jetpack Compose: layouts y controles. | Construir tarjetas de oportunidad, formularios y pantallas con componentes reutilizables. | Consultar el listado, abrir un detalle y visualizar los campos correctamente. | Principal |
| 4 | Manejo del estado y Git. | Mantener filtros, campos, carga y errores como estado observable; registrar cambios del proyecto en Git. | Cambiar un filtro actualiza los resultados; el historial registra avances. | Principal |
| 5 | Navegación entre múltiples vistas. | Navegar entre inicio, exploración, detalle, postulación y perfil. | Abrir una oportunidad concreta y volver sin perder el flujo esperado. | Principal |
| 6 | Menús y Material Design 3. | Usar navegación inferior, botones, campos, diálogos y mensajes de Material 3. | Los controles son coherentes y la navegación inferior lleva a la sección correcta. | Principal |
| 7 | SQLite con Room. | Guardar en el dispositivo oportunidades marcadas como favoritas y, si se define, la copia local de resultados ya consultados. | Guardar una oportunidad, cerrar y abrir la app y comprobar que continúa disponible. | Siguiente |
| 8 | MVVM + UDF con persistencia. | La interfaz representa estado y emite acciones. Los casos de uso de oportunidades invocan contratos de repositorio; las implementaciones de Firebase, Room y Retrofit quedan en datos. | Publicar, postular, editar y retirar una oportunidad actualizan el estado visible sin que la pantalla conozca Firebase o Retrofit. | Principal |
| 9 | Consumo de API con Retrofit. | Consultar oportunidades con una API REST propia, token Firebase y respaldo ante una caída transitoria. | La fuente REST devuelve oportunidades autorizadas y presenta estados de carga y error. | Implementado; requiere URL de Functions o emulador para activarse. |
| 10 | CRUD de API con Retrofit II. | Crear, editar, retirar y postular mediante rutas REST autorizadas. | El servidor valida identidad, propiedad y datos antes de modificar Firestore. | Implementado; requiere desplegar o emular Functions para activarse. |
| 11 | Firebase: Firestore y Authentication. | Gestionar cuentas y compartir oportunidades y postulaciones entre usuarios de Android. | Una cuenta publica una oferta en la app y otra la consulta; solo el propietario ve postulantes. | Principal, sujeto a configuración |
| 12 | Google Maps SDK. | Mostrar, como mejora, la ubicación aproximada de una oportunidad presencial. | Abrir un mapa con una ubicación de ejemplo sin revelar información privada. | Opcional |
| 13 | Animaciones en Jetpack Compose. | Añadir una transición breve al mostrar confirmación de postulación o filtros. | La animación acompaña el cambio de estado y no bloquea el uso. | Opcional |
| 14 | Widgets con Jetpack Glance. | Mostrar oportunidades guardadas y abrir la app. | El widget se actualiza al guardar o retirar una oportunidad y abre TuEmpuje al tocarlo. | Implementado |
| 15 | Notificaciones y WorkManager. | Usar notificaciones para avisos permitidos y WorkManager para sincronizaciones diferibles o recordatorios no exactos. | La tarea se ejecuta cuando el sistema lo permite y la notificación respeta los permisos. | Opcional |

«Opcional» significa que la función no debe impedir completar el recorrido principal. No se afirma que estos elementos estén implementados.

## 2. Arquitectura móvil

```text
Pantallas Compose
       │ acciones del usuario
       ▼
ViewModel ─────────► Estado visible en la pantalla
       │
       ▼
Caso de uso (dominio)
       │
       ▼
Repositorio (contrato de dominio)
       │
       ▼
Implementación de datos
  ├── Firebase Authentication: identidad de usuario
  ├── Firestore: oportunidades y postulaciones compartidas
  ├── Room: favoritos y copia local definida
  └── Retrofit: API REST de oportunidades autenticada por Firebase
```

La interfaz presenta el estado y envía acciones; el ViewModel coordina la lógica de pantalla; el caso de uso aplica reglas de negocio y el repositorio decide cómo consultar o guardar datos. Las pantallas no crean referencias de Firestore ni ejecutan escrituras de oportunidades, conversaciones, bitácora o reportes. Las comprobaciones de permisos y operaciones sensibles también deben ejecutarse en el sistema confiable, no solamente en Android. La [guía de arquitectura Android](https://developer.android.com/topic/architecture/recommendations) recomienda separar interfaz y datos y utilizar un flujo de datos unidireccional.

La estructura introducida para el recorrido de oportunidades es `domain/model`, `domain/repository`, `domain/usecase`, `data` y `presentation`. `FirebaseOpportunityRepository`, `FirebaseProfileRepository`, `FirebaseTrustRepository` y `FirebaseSessionRepository` implementan contratos de dominio; `AppContainer` los compone una sola vez. `OpportunityViewModel` no importa Firebase ni Retrofit y puede probarse con repositorios falsos. Los recorridos heredados de autenticación, mensajería y bitácora aún conservan adaptadores específicos y se migrarán con el mismo patrón antes de una versión de producción.

## 3. Cómo se combinan Room y Firestore

**Firestore** sería la fuente compartida para que un cliente publique desde Android y un candidato consulte desde otra cuenta en la misma app. **Room** puede conservar favoritos y una copia local de los datos que se decida mostrar sin conexión.

Firestore también ofrece persistencia local propia. Si se utilizan ambas opciones, el repositorio debe decidir qué información gestiona cada una, cuándo se actualiza y qué se muestra si la conexión falla. Para un primer avance, es más claro utilizar Room para favoritos y Firestore para los datos compartidos; la caché más amplia puede añadirse después si resulta necesaria. [Persistencia sin conexión de Firestore](https://firebase.google.com/docs/firestore/manage-data/enable-offline).

Las ofertas guardadas pueden consultarse sin conexión si ya están disponibles en el dispositivo. Su estado podría haber cambiado; se debe indicar cuándo se consultaron o actualizarlas al reconectar. La app no debe afirmar que una postulación o una selección fue confirmada sin recibir confirmación del servicio. Las transacciones de Firestore, por ejemplo, requieren conexión. [Transacciones de Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions).

## 4. Retrofit y la API de oportunidades

Retrofit es el cliente HTTP de Android para una API REST propia de oportunidades. Firebase Authentication continúa identificando a la persona; el servicio verifica su token y recién entonces consulta o modifica Firestore. No reemplaza Firebase: lo encapsula en los recorridos de oportunidades.

Rutas implementadas:

1. `GET /opportunities` para consultar oportunidades publicadas y propias.
2. `POST /opportunities` para crear.
3. `PATCH /opportunities/{id}` para editar.
4. `DELETE /opportunities/{id}` para retirar.
5. `POST /opportunities/{id}/applications` para postular sin un archivo adjunto.

El adjunto de CV conserva temporalmente la ruta privada de Firestore por su límite de 700 kB. Mientras se valida el servicio, si la URL REST no está configurada o la red falla, la aplicación usa el recorrido actual de Firebase y no deja la pantalla sin datos.

## 5. Maps, animaciones, widget y tareas diferidas

- **Maps:** empezar con distrito escrito o seleccionado. Un mapa es una mejora para visualizar una zona aproximada; no hace falta rastrear continuamente al postulante. Google indica que Maps SDK requiere una clave y un proyecto con facturación habilitada; verificar condiciones y costos antes de activarlo. [Configuración de Maps SDK](https://developers.google.com/maps/documentation/android-sdk/get-api-key?setupProd=configure).
- **Animaciones:** usar transiciones cortas que ayuden a reconocer una acción, por ejemplo una confirmación de postulación. Evitar movimiento innecesario y respetar las preferencias del sistema. [Animaciones en Compose](https://developer.android.com/develop/ui/compose/animation/quick-guide).
- **Glance:** el widget muestra el número de oportunidades guardadas y abre TuEmpuje; complementa, sin sustituir, la pantalla de oportunidades.
- **WorkManager:** sirve para trabajo persistente y diferible; el sistema decide cuándo ejecutarlo según restricciones. No garantiza recordatorios a una hora exacta ni reemplaza por sí solo las notificaciones remotas.

## 6. Qué mostrar en la presentación

1. El recorrido principal de publicación, postulación y selección en Android.
2. El código de una pantalla Compose y su ViewModel.
3. La navegación hacia el detalle de una oportunidad.
4. La persistencia de un favorito con Room, si llega a implementarse.
5. Una oferta publicada por una cuenta y consultada por otra en Android con Firebase, si está configurado.
6. Una petición Retrofit autenticada a la API de oportunidades, con estado de carga y reserva de Firebase.
7. Las mejoras restantes y su prioridad, sin presentarlas como funciones terminadas.

El prototipo de interfaz sirve para revisar el diseño. La implementación Android debe desarrollarse y probarse en Kotlin y Android Studio.

## Referencias

- [Recomendaciones de arquitectura Android](https://developer.android.com/topic/architecture/recommendations)
- [Persistencia sin conexión con Firestore](https://firebase.google.com/docs/firestore/manage-data/enable-offline)
- [Transacciones de Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions)
- [Configuración y requisitos de Maps SDK](https://developers.google.com/maps/documentation/android-sdk/get-api-key?setupProd=configure)
- [Guía de animaciones de Compose](https://developer.android.com/develop/ui/compose/animation/quick-guide)
- [Widgets con Jetpack Glance](https://developer.android.com/develop/ui/compose/glance)
- [Trabajo persistente con WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- [Retrofit](https://square.github.io/retrofit/)

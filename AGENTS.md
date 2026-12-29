# AGENTS.md — Instrucciones Maestras para Agentes de Programación

> **Repositorio base analizado:** `https://github.com/PabloSoage/Rustify` · Rama `main` · Commit `ad15806e` · App `6.2.0b` · Núcleo `6.2.0` · Licencia `GPL-3.0-only`.

## 1. Descripción del Proyecto y Objetivo General

Este proyecto (**mjtify**) es una versión personalizada basada en **Rustify**, un reproductor de música multiplataforma de código abierto que unifica en una sola cola el catálogo y biblioteca de Spotify, YouTube Music, archivos locales (y WebDAV), servidores propios Subsonic/Navidrome/Jellyfin, radio por internet y podcasts.

El objetivo de desarrollo es **reutilizar el núcleo Rust (`core_engine/`), la lógica compartida (`shared/`), la interfaz Compose Multiplatform (`sharedUi/`) y la integración nativa Android (`app/`)** existentes, evolucionando el proyecto de forma controlada sin reconstruir la aplicación ni inventar arquitecturas paralelas.

Documentos complementarios obligatorios en este repositorio:
- [`CLAUDE.md`](CLAUDE.md): flujo operativo específico para Claude Code.
- [`SPEC.md`](SPEC.md): especificación técnica y funcional completa (distingue lo implementado de lo propuesto).
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): arquitectura real, contratos y diagramas Mermaid.
- [docs/BUILD.md](docs/BUILD.md): requisitos, entorno y comandos reales de compilación y pruebas.
- [docs/ROADMAP.md](docs/ROADMAP.md): plan de trabajo por fases con criterios de avance.
- [docs/LICENSING.md](docs/LICENSING.md): condiciones de licencia GPL-3.0, dependencias de terceros y servicios externos.

---

### Identidad del Producto (`mjtify`)

- **Nombre de la aplicación**: `mjtify`.
- **Logotipo e icono de lanzador**: diseño original **minimalista en tonos morado pastel** (sustituyendo el icono original del repositorio base; pendiente de integrar en los recursos de `app/` en Fase 2).
- **Alcance del branding**: se limita al nombre de la app, icono/logotipo e identidad técnica (`applicationId`, firma, actualizador), **sin rediseñar la interfaz interna de Rustify**.

## 2. Regla Suprema: Conservación de la Interfaz Original

**La interfaz original de Rustify es una parte fundamental e innegociable del producto.** Toda tarea de desarrollo debe preservar el diseño visual y la experiencia de usuario existentes en `sharedUi/` y `app/`.

### Elementos que DEBEN conservarse intactos
- **Pantallas y flujo**: Pantalla principal (`HomeScreen.kt`), navegación (`Navigation.kt`, `RustifyApp.kt`), búsqueda (`SearchScreen.kt`), biblioteca musical (`LibraryScreen.kt`), playlists (`PlaylistScreen.kt`), álbumes (`AlbumScreen.kt`), artistas (`ArtistScreen.kt`, `ArtistAllSongsScreen.kt`), pantalla de reproducción (`TrackScreen.kt`, `TrackControls.kt`, `TrackButtons.kt`, `TrackSeekBar.kt`), cola de reproducción (`TrackQueueSheet.kt`), letras (`TrackLyrics.kt`, `LyricsCard.kt`), mini reproductor (`MiniPlayer.kt`, `MiniSeekBar.kt`) y pantallas de YouTube Music (`YtMusicScreen.kt`, `YtMusicHome.kt`, `YtMusicScreens.kt`).
- **Sistema visual**: Tema Material 3 oscuro (`Theme.kt`), paleta base (`Color.kt`: `OnAccent = 0xFF121212`, `DarkSurface = 0xFF282828`, `DarkSurfaceVariant = 0xFF3E3E3E`, `LightText = 0xFFFFFFFF`, `SecondaryText = 0xFFB3B3B3`), personalización de color de acento y fondo negro puro (`Look.kt`, acento por defecto `0xFF1DB954`, modo portada y modo sistema), formas (`SHAPES` en `Theme.kt`) y tipografía (`Type.kt`).
- **Componentes y microinteracciones**: Animaciones, transiciones, `BouncingMarquee.kt`, `PlayingBars.kt`, `TrackRowItem.kt`, `PlaylistItemCard.kt`, reordenamiento arrastrando en cola (`sh.calvin.reorderable`), gestos y distribución adaptativa (barra inferior en móvil / `NavigationRail` en pantallas anchas y Android TV).

### Prohibiciones absolutas sobre la interfaz
- **PROHIBIDO** rediseñar la aplicación o proponer un nuevo sistema de diseño.
- **PROHIBIDO** reemplazar Compose Multiplatform / Jetpack Compose por XML Views, Flutter, React Native u otra tecnología.
- **PROHIBIDO** cambiar el árbol o la lógica de navegación (`Navigation.kt`) sin una necesidad funcional aprobada.
- **PROHIBIDO** eliminar componentes visuales existentes o simplificar pantallas retirando funciones.
- **PROHIBIDO** alterar colores, formas o tipografía arbitrariamente.
- **PROHIBIDO** sustituir la experiencia visual actual por una interfaz genérica.

Cualquier ajuste visual futuro debe responder a una necesidad funcional concreta, respetar `RustifyTheme` y los componentes de `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/components/`, y ser totalmente compatible con el diseño existente.

---

## 3. Arquitectura Real y Tecnologías

| Módulo | Ruta | Tecnología | Responsabilidad real |
| :--- | :--- | :--- | :--- |
| **Núcleo Rust** | `core_engine/` | Rust (edition 2021), Tokio `1.40.0`, Hyper `1.5`, Reqwest `0.12.7`, RustyPipe `0.11` (vendored), `jni 0.22.4` | Toda lógica de decisión y red: cliente Spotify híbrido GraphQL/REST, YouTube/YTM InnerTube, resolución/matching, servidor HTTP loopback (`127.0.0.1`) con caché y proxy de descifrado Deezer, reductor de cola (`player/`), métricas, búsqueda sin acentos, DSP/FFT/ONNX (`rten 0.28`), plugins WASM (`wasmi 2.0`), adblock (`adblock 0.13`), motor de audio desktop/iOS (`engine/`, opcional). |
| **Lógica compartida** | `shared/` | Kotlin Multiplatform `2.5.0`, `kotlinx.serialization 1.13.0`, Coroutines `1.11.0`, Ktor `3.6.3` | Modelos de contrato (`SpotifyModels.kt`), identidad tipada (`TrackRef.kt`), puente al núcleo (`NativeEngine.kt`, `CoreRequests.kt`, `JniCore.kt`), cadena de proveedores de audio (`AudioSourceChain.kt`), cadena de proveedores de letras (`LyricsProviders.kt`), `QueuePlayer` para desktop/iOS/web. |
| **Interfaz compartida** | `sharedUi/` | Compose Multiplatform `1.13.0`, Material 3 `1.13.0`, Coil 3 `3.7.0`, Reorderable `3.1.0` | Pantallas, tema, recursos en 12 idiomas (`composeResources/`), estado de UI y raíz `RustifyApp`. Aísla capacidades nativas tras cuatro contratos: `PlayerController`, `AppPlatform`, `AppServices`, `AppShell`. |
| **Cliente Android** | `app/` | Android (`minSdk 29`, `targetSdk 37`, `compileSdk 37.1`), AGP `9.5.3`, Media3 `1.11.1`, `youtubedl-android 0.18.1`, ML Kit, MapLibre `13.8.0` | `MainActivity`, `AudioPlayerService` (ExoPlayer + `SimpleCache` + Audio Focus + Audio Offload + Bit-Perfect USB + Bluetooth `DisconnectResume`), `RustifyForegroundService` (`MediaLibraryService` para notificaciones, pantalla de bloqueo y Android Auto), WebViews de login Spotify/YTM y reproductor web, widgets Glance, Wear Data Layer. |
| **Otros módulos existentes** | `wear/`, `desktopApp/`, `terminalApp/`, `iosApp/`, `server/` | Wear Compose, JVM/jpackage, Mosaic TUI, Swift/XcodeGen, Axum HTTP | Módulos multiplataforma ya presentes en el repositorio. No romper su compilación al modificar `core_engine/`, `shared/` o `sharedUi/`. |

### Principios arquitectónicos obligatorios (verificados en código)
1. **Comunicación Rust–Kotlin real**: En Android y Desktop se usa **JNI** (`core_engine/src/jni_bridge.rs` <-> `shared/src/jvmCommonMain/kotlin/com/varuna/rustify/bridge/JniCore.kt`) mediante un despachador JSON único (`callNative(method, argsJson)` -> `dispatch::answer`) más funciones JNI directas para arrays `FloatArray` (DSP/tempo/convolución/separación de voz) y `adblock*Native`. En iOS y `server/` se usa **C ABI** (`core_engine/src/ffi.rs`, `core_engine/include/rustify.h`). **No utiliza UniFFI** y está prohibido proponer o exigir una migración a UniFFI.
2. **Identidad tipada**: Nunca inspeccionar IDs con `startsWith` o `split(":")` manualmente; usar `TrackId`/`PlaylistId` (`core_engine/src/types/id.rs`) y `TrackRef` (`shared/.../bridge/TrackRef.kt`).
3. **Frontera `Env` en Rust**: Todo acceso a red (`reqwest`), sistema de archivos, reloj, concurrencia o logs en `core_engine/` pasa por el trait `Env` (`core_engine/src/env/mod.rs`). Prohibido introducir `reqwest::Client` directo o I/O sin abstracción `Env` en lógica de negocio (rompe `MockEnv` y tests).
4. **Concurrencia segura**: Ningún `Mutex`/`RwLock` en Rust puede mantenerse bloqueado cruzando un `.await` (Clippy lo verifica en producción). Toda llamada JNI con I/O o red debe ser `suspend` sobre `Dispatchers.IO` en Kotlin (`CoreCall.call`).
5. **Errores tipados**: Los fallos del núcleo cruzan como `{"success":false,"error":"...","kind":"auth|rateLimited|transient|permanent"}` (`core_engine/src/errors.rs`). Nunca parsear mensajes en prosa con regex para decidir reintentos.
6. **Estado persistido versionado**: Cualquier cambio en estructuras persistidas por Rust requiere incrementar `SCHEMA_VERSION` y añadir migración en `core_engine/src/env/schema.rs`.

---

## 4. Reglas de Desarrollo, Reutilización y Organización

### Reglas de reutilización
- **Escribir pantallas una sola vez**: Toda pantalla nueva o modificada va en `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/screens/`. No usar APIs de Android, JVM ni `org.json` en `commonMain`.
- **Nuevas capacidades del núcleo**: Añadir una rama en `core_engine/src/request.rs` (actualizando `METHODS` y `core_engine/include/rustify.h`) y su función `suspend` correspondiente en `shared/src/commonMain/kotlin/com/varuna/rustify/bridge/CoreRequests.kt`. Si el método acepta rutas del sistema de archivos o abre puertos, bloquearlo para navegadores en `server/src/core.rs` (`core::vet`).
- **Contratos bilingües**: `TrackRef`, `ErrorKind`, modelos de `SpotifyModels.kt` y el esquema de descifrado de Deezer están sincronizados entre Rust y Kotlin con fixtures de contrato (`core_engine/tests/fixtures/wire/`, `SpotifyModelsContractTest.kt`). Si modificas un lado, actualiza el otro y sus pruebas.
- **No duplicar decisiones**: La lógica de cola (`player/`), matching (`matcher/`), parseo de enlaces (`links/`), búsqueda sin acentos (`search/`) y métricas (`metrics/`) reside en Rust. No reimplementarla en Kotlin.

### Convenciones de nombres y código
- **Kotlin**: Estilo oficial (`kotlin.code.style=official` en `gradle.properties`), paquetes bajo `com.varuna.rustify.*`, cadenas de UI en `sharedUi/src/commonMain/composeResources/values*/strings.xml` con placeholders posicionales (`%1$s`).
- **Rust**: Rust 2021, `cargo clippy --all-targets --features mock-env -- -D warnings` debe pasar sin advertencias. Nota: `cargo fmt --check` no se aplica globalmente en CI (el repositorio histórico no está formateado uniformemente); no reformatear archivos enteros sin relación con el cambio.
- **Métodos del despachador**: `camelCase` tanto en `core_engine/src/dispatch.rs`/`request.rs` como en `include/rustify.h` y `NativeEngine.kt`/`CoreRequests.kt`.

---

## 5. Reglas de Seguridad y Gestión de Dependencias

### Seguridad obligatoria
- **Servidor loopback (`core_engine/src/server/mod.rs`)**: Siempre enlazar exclusivamente a `127.0.0.1` en puerto efímero (`0`) y exigir token aleatorio por proceso (`random_hex(32)`). Nunca enlazar a `0.0.0.0`.
- **Casting LAN (`core_engine/src/server/lan.rs`)**: Solo abrir cuando hay sesión de cast activa, en una única interfaz no loopback, validando la IP del peer en cada conexión.
- **Secretos y sesiones**: Nunca incluir cookies (`sp_dc`, cookies YTM), tokens OAuth, ARL de Deezer ni contraseñas en exportaciones de backup (`core_engine/src/export/`), logs (`LogRedaction.kt`), reportes de problemas (`ProblemReport.kt`) ni commits. En Android usar `KeystoreSecrets.kt`.
- **WebViews (`SpotifyLoginWebView.kt`, `YtmLoginWebView.kt`)**: Mantener `allowFileAccess = false` y `allowContentAccess = false`.
- **Prohibición de elusión de DRM**: No implementar ni recomendar mecanismos de elusión de DRM o evasión de restricciones de acceso de servicios de terceros.
- **Add-ons y Plugins**: Respetar el aislamiento de `core_engine/src/addon/security.rs` (DNS pinning/verificación de host) y el sandbox WASM de `core_engine/src/plugin/cage.rs`.

### Gestión de dependencias
- **Kotlin/Gradle**: Declarar todas las versiones y artefactos en `gradle/libs.versions.toml`. Respetar los `constraints` de seguridad en `app/build.gradle.kts` (Jackson, Commons IO/Compress, Guava).
- **Rust**: Declarar dependencias en `core_engine/Cargo.toml` con licencias compatibles con GPL-3.0 según `deny.toml`. Mantener `rquickjs-sys` con feature `bindgen` acotado únicamente a `android`, `ios` y `linux/arm` para no romper `cargo test` en el host.
- **Auditoría**: Ejecutar `cargo deny --manifest-path core_engine/Cargo.toml --config deny.toml check --hide-inclusion-graph` al añadir o actualizar crates.

---

## 6. Política de Pruebas y Comandos de Compilación

> **Importante**: `assembleRelease` NO compila las pruebas Kotlin y Gradle NO ejecuta `cargo test`. Las pruebas deben ejecutarse explícitamente antes de dar una tarea por terminada.

### Comandos reales verificados en el repositorio

```bash
# 1. Pruebas y linter del núcleo Rust (con MockEnv habilitado)
cd core_engine
cargo test --all-targets --features mock-env
cargo clippy --all-targets --features mock-env -- -D warnings

# 2. Pruebas unitarias JVM de Android (sin necesidad de NDK)
./gradlew :app:testDebugUnitTest --no-daemon

# 3. Verificación R8 (detecta fallos de minificación/shrinking en release)
./gradlew :app:minifyBenchmarkWithR8 --no-daemon

# 4. Pruebas de módulos compartidos (requiere -Prustify.desktop=true y Rust host)
./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon

# 5. Compilación Android (invoca automáticamente cargo-ndk para arm64-v8a, armeabi-v7a, x86_64)
./gradlew assembleDebug
./gradlew assembleBenchmark
./gradlew assembleRelease

# 6. Auditoría de dependencias Rust (licencias y vulnerabilidades)
cargo deny --manifest-path core_engine/Cargo.toml --config deny.toml check --hide-inclusion-graph
```

En Windows/PowerShell también existen los scripts del repositorio:
- `pwsh scripts/test.ps1` (ejecuta Rust + Android unit tests; soporta `-Rust`, `-Kotlin`, `-Coverage`).
- `pwsh tools/check.ps1` (ejecuta en paralelo los carriles `core`, `features`, `server`, `gradle`, `deny`).

---

## 7. Reglas para Modificar el Proyecto y Prohibiciones

### Flujo obligatorio antes de modificar código
1. Inspeccionar los archivos reales implicados en `core_engine/`, `shared/`, `sharedUi/` y `app/`. No asumir nombres de archivos o funciones desde la memoria.
2. Verificar si la lógica pertenece a Rust (`core_engine/`), a lógica compartida (`shared/`), a UI compartida (`sharedUi/`) o exclusivamente a Android (`app/`).
3. Aplicar cambios mínimos y focalizados, preservando la interfaz, los contratos bilingües y la compatibilidad multiplataforma.
4. Ejecutar las pruebas correspondientes y `cargo clippy` / R8 check antes de concluir.

### Prohibiciones generales
- No introducir dependencias con licencias incompatibles con `GPL-3.0-only` (verificar `deny.toml`).
- No romper la compilación de `desktopApp`, `shared` o `sharedUi` al editar código compartido.
- No añadir archivos de credenciales (`local.properties`, keystores `.jks`/`.keystore`, cookies o tokens) al control de versiones.
- No sustituir `Media3`/`ExoPlayer` en Android por otro reproductor ni eliminar `RustifyForegroundService`.
- No inventar rutas, archivos, versiones o comandos en documentación o código.

---

## 8. Criterios de Aceptación Globales

Una tarea solo puede considerarse completada cuando:
1. La interfaz original de Rustify se conserva fielmente (sin rediseños ni regresiones visuales o funcionales).
2. El código compila sin errores en los targets afectados (`:app`, `:shared`, `:sharedUi`, `core_engine`).
3. `cargo test --all-targets --features mock-env` y `cargo clippy --all-targets --features mock-env -- -D warnings` pasan en verde.
4. `./gradlew :app:testDebugUnitTest --no-daemon` pasa en verde (incluyendo `SpotifyModelsContractTest` y pruebas de `AudioSourceChain`/`Lyrics`).
5. `./gradlew :app:minifyBenchmarkWithR8 --no-daemon` pasa en verde cuando se modifican dependencias, modelos serializables o clases Android.
6. No se han introducido secretos, regresiones de seguridad ni dependencias no autorizadas en `deny.toml`.
7. Los cambios en contratos, arquitectura o comandos quedan reflejados en la documentación correspondiente.

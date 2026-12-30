# AGENTS.md — Instrucciones Maestras para Agentes de Programación

> **Repositorio base analizado:** `https://github.com/PabloSoage/Rustify` · Rama `main` · Commit `ad15806e` · App `6.2.0b` · Núcleo `6.2.0` · Licencia `GPL-3.0-only`.

## 1. Descripción del Proyecto y Objetivo General

Este proyecto (**mjtify**) es una versión personalizada basada en **Rustify**, un reproductor de música multiplataforma de código abierto que unifica en una sola cola el catálogo y biblioteca de Spotify, YouTube Music, archivos locales (y WebDAV), servidores propios Subsonic/Navidrome/Jellyfin, radio por internet y podcasts.

El objetivo de desarrollo es **reutilizar el núcleo Rust (`core_engine/`), la lógica compartida (`shared/`), la interfaz Compose Multiplatform (`sharedUi/`) y la integración nativa Android (`app/`)** existentes, evolucionando el proyecto de forma controlada sin reconstruir la aplicación ni inventar arquitecturas paralelas.

Documentos complementarios obligatorios en este repositorio:
- [`GEMINI.md`](GEMINI.md): reglas innegociables de proyecto, cero regresiones y cero identidad de Rustify.
- [docs/PRODUCT_SPEC.md](docs/PRODUCT_SPEC.md): especificación de producto para la transformación integral de `mjtify`.
- [docs/FUNCTIONAL_INVENTORY.md](docs/FUNCTIONAL_INVENTORY.md): inventario funcional y checklist obligatorio de no-regresión.
- [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md): auditoría real, rastros de Rustify, línea base y plan por fases (Fases 1–6).
- [`CLAUDE.md`](CLAUDE.md): flujo operativo específico para Claude Code.
- [`SPEC.md`](SPEC.md): especificación técnica histórica del repositorio base.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): arquitectura real, contratos y diagramas Mermaid (local).
- [docs/BUILD.md](docs/BUILD.md): requisitos, entorno y comandos reales de compilación y pruebas (local).
- [docs/ROADMAP.md](docs/ROADMAP.md): hoja de ruta histórica del repositorio base (local).
- [docs/LICENSING.md](docs/LICENSING.md): condiciones de licencia GPL-3.0, dependencias de terceros y servicios externos (local).

---

### Identidad del Producto (`mjtify`)

- **Nombre de la aplicación**: `mjtify`.
- **Logotipo e icono de lanzador**: `logo/mjtify_logo.jpg` (cristal facetado amatista/lavanda `#11062E`–`#7958EB`–`#E7E1FD` sobre `#000000`; iconos adaptativos, monocromos, legacy, TV, Wear y escritorio regenerados en `app/`, `wear/` y `desktopApp/`).
- **Alcance del branding**: **identidad propia completa de `mjtify`**, eliminando todo rastro visual de Rustify en la UI (nombres visibles, logos, iconos, colores, pantallas, diálogos y strings) y evolucionando la experiencia con tres sistemas visuales seleccionables (`Material You`, `Liquid Glass` y `Material Glass`), conservando el 100 % de las funcionalidades existentes.

## 2. Regla Suprema: Cero Regresiones Funcionales e Identidad Propia (`mjtify`)

La transformación de la interfaz es profunda y dirigida por [`GEMINI.md`](GEMINI.md) y [docs/PRODUCT_SPEC.md](docs/PRODUCT_SPEC.md), pero la conservación funcional es **innegociable**.

### Reglas obligatorias de interfaz y arquitectura visual
1. **Cero regresiones funcionales**: Prohibido eliminar, ocultar o desactivar funcionalidades, ajustes, controles o integraciones existentes. Todo cambio visual debe validarse contra [docs/FUNCTIONAL_INVENTORY.md](docs/FUNCTIONAL_INVENTORY.md).
2. **Cero identidad de Rustify**: No reutilices nombres visibles, logos, iconos, colores ni componentes visuales heredados de Rustify (manteniendo intactos únicamente identificadores técnicos críticos como `namespace = com.varuna.rustify`, JNI, nombres de archivos de preferencias/secretos, esquema `rustify-backup` y esquema URI `rustify://`).
3. **Lógica desacoplada de la UI**: Los tres sistemas visuales (**Material You**, **Liquid Glass** y **Material Glass**) deben compartir exactamente los mismos ViewModels, estados, acciones y contratos de navegación. El cambio de tema debe ser inmediato, persistente y sin interrumpir Media3 ni la reproducción.
4. **Rendimiento y accesibilidad Android**: Áreas táctiles ≥ `48.dp`, contraste WCAG ≥ 4.5:1, soporte edge-to-edge y fallback translúcido eficiente para `Liquid Glass` en Android < 12 (API < 31).
5. **Honestidad técnica**: Prohibido simular sincronización de letras, inventar endpoints, crear controles decorativos sin acción real o afirmar que algo funciona sin compilar y verificar.
6. **Stack UI y motor preservados**: Mantener **Compose Multiplatform / Jetpack Compose** (no reescribir en XML Views, Flutter ni React Native), **Media3 / ExoPlayer**, `RustifyForegroundService` y el núcleo Rust (`core_engine/`).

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
3. Aplicar cambios focalizados respetando los contratos bilingües, el desacoplamiento UI/lógica, la compatibilidad multiplataforma y [docs/FUNCTIONAL_INVENTORY.md](docs/FUNCTIONAL_INVENTORY.md).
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
1. Se cumplen las reglas de [`GEMINI.md`](GEMINI.md) y no existen regresiones funcionales contra [docs/FUNCTIONAL_INVENTORY.md](docs/FUNCTIONAL_INVENTORY.md) ni identidad visual heredada de Rustify en los flujos completados.
2. El código compila sin errores en los targets afectados (`:app`, `:shared`, `:sharedUi`, `core_engine`).
3. `cargo test --all-targets --features mock-env` y `cargo clippy --all-targets --features mock-env -- -D warnings` pasan en verde.
4. `./gradlew :app:testDebugUnitTest --no-daemon` pasa en verde (incluyendo `SpotifyModelsContractTest` y pruebas de `AudioSourceChain`/`Lyrics`).
5. `./gradlew :app:minifyBenchmarkWithR8 --no-daemon` pasa en verde cuando se modifican dependencias, modelos serializables o clases Android.
6. No se han introducido secretos, regresiones de seguridad ni dependencias no autorizadas en `deny.toml`.
7. Los cambios en contratos, arquitectura o comandos quedan reflejados en la documentación correspondiente.

# CLAUDE.md — Guía Operativa para Claude Code

@AGENTS.md

Este documento complementa [AGENTS.md](AGENTS.md) con instrucciones operativas específicas para sesiones de trabajo con **Claude Code**. Todas las reglas arquitectónicas, de seguridad, de licencias y de conservación de interfaz definidas en `AGENTS.md` son vinculantes aquí.

---

## 1. Contexto Rápido del Proyecto

- **Base**: Fork/personalización de **Rustify** (`PabloSoage/Rustify`, `main` @ `ad15806e`, app `6.2.0b`, core `6.2.0`).
- **Naturaleza**: Cliente de música multiplataforma con núcleo **Rust** (`core_engine/`), capa **Kotlin Multiplatform** (`shared/`), interfaz **Compose Multiplatform** (`sharedUi/`) e integración **Android Media3** (`app/`).
- **Prioridad absoluta**: **CONSERVAR LA INTERFAZ ORIGINAL DE RUSTIFY** (pantallas, navegación, colores, tipografía, componentes, animaciones y experiencia de usuario). No rediseñar ni sustituir Compose.

---

## 2. Reglas Prioritarias para Claude Code

1. **Leer antes de editar**: Nunca asumas la existencia de un archivo, símbolo o endpoint. Verifica siempre con lectura directa en `core_engine/`, `shared/`, `sharedUi/` y `app/`.
2. **Respetar las fronteras de módulo**:
   - Decisiones de negocio, red, matching, parsing de links, caché HTTP local y DSP -> `core_engine/src/`.
   - Modelos de contrato, `NativeEngine`, `CoreRequests`, cadena de proveedores de audio y letras -> `shared/src/commonMain/`.
   - Pantallas Compose, tema, componentes reutilizables y recursos i18n -> `sharedUi/src/commonMain/`.
   - ExoPlayer/Media3, `RustifyForegroundService`, Android Auto, WebViews, widgets, notificaciones y permisos -> `app/src/main/java/`.
3. **No migrar el puente nativo**: El puente real es **JNI** (`JniCore.kt` <-> `jni_bridge.rs`) con despachador JSON (`dispatch.rs`/`request.rs`) y **C ABI** (`ffi.rs`/`rustify.h`). No propongas migrar a UniFFI.
4. **No romper el contrato bilingüe**: Si cambias un modelo JSON en `core_engine/src/spotify/models.rs` o `errors.rs`, actualiza `shared/.../bridge/SpotifyModels.kt` y verifica `SpotifyModelsContractTest.kt` y `core_engine/src/wire_fixtures.rs`.
5. **Preservar la interfaz**: Ante cualquier tarea que toque UI en `sharedUi/` o `app/`, reutiliza `RustifyTheme`, `AccentColor`, `AppBackground`, `DarkSurface`, `TrackRowItem`, `PlaylistItemCard` y la pila de `Navigation.kt` sin alterar la estética ni quitar funcionalidades.

---

## 3. Cómo Analizar el Repositorio en una Sesión

Sigue este orden para ubicarte rápido sin gastar contexto innecesario:

1. **Especificación y arquitectura**: Consulta [SPEC.md](SPEC.md) y [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) para saber qué ya existe vs. qué es propuesta futura.
2. **Puntos de entrada clave**:
   - Núcleo Rust: `core_engine/src/lib.rs`, `core_engine/src/dispatch.rs`, `core_engine/src/request.rs`, `core_engine/include/rustify.h`.
   - Puente JVM/Android: `shared/src/jvmCommonMain/kotlin/com/varuna/rustify/bridge/JniCore.kt`, `shared/src/commonMain/kotlin/com/varuna/rustify/bridge/NativeEngine.kt`, `CoreRequests.kt`.
   - Audio y proveedores: `shared/src/commonMain/kotlin/com/varuna/rustify/audio/AudioSourceChain.kt`, `AudioBackendSettings.kt`, `app/src/main/java/com/varuna/rustify/audio/AndroidAudioSources.kt`.
   - Reproductor Android: `app/src/main/java/com/varuna/rustify/player/AudioPlayerService.kt`, `RustifyForegroundService.kt`.
   - Letras: `shared/src/commonMain/kotlin/com/varuna/rustify/bridge/LyricsProviders.kt`, `app/src/main/java/com/varuna/rustify/bridge/LyricsRepository.kt`.
   - UI y navegación: `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/RustifyApp.kt`, `Navigation.kt`, `ui/theme/Theme.kt`, `ui/theme/Look.kt`.
3. **Configuración de build**: `settings.gradle.kts`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `core_engine/Cargo.toml`.

---

## 4. Cómo Trabajar con Rust y Kotlin en Este Proyecto

### Al editar Rust (`core_engine/`)
- Usa siempre el parámetro genérico `<E: Env>` para red, disco, reloj y logs; nunca llames a `reqwest` o `std::fs` directamente en lógica que deba probarse con `MockEnv`.
- Nunca mantengas un `MutexGuard` o `RwLockReadGuard`/`RwLockWriteGuard` a través de un `.await`.
- Clasifica nuevos errores implementando `errors::Classify` (`auth`, `rateLimited`, `transient`, `permanent`).
- Si añades un método nuevo al despachador, actualiza los 3 puntos sincronizados: `core_engine/src/request.rs` (`METHODS` + match), `core_engine/include/rustify.h` y `shared/.../bridge/CoreRequests.kt` (más `server/src/core.rs` si involucra rutas o puertos).

### Al editar Kotlin (`shared/`, `sharedUi/`, `app/`)
- En `shared/commonMain` y `sharedUi/commonMain`, no importes `android.*`, `java.io.*` ni `org.json.*`. Usa `kotlinx.serialization.json`, `com.varuna.rustify.platform.*` y los cuatro contratos (`PlayerController`, `AppPlatform`, `AppServices`, `AppShell`).
- Cualquier llamada a `NativeEngine` o `CoreRequests` que toque red o disco debe ejecutarse como `suspend` (en `Dispatchers.IO`). Nunca bloquees el hilo principal con `CoreCall.callBlocking` si la operación hace I/O.
- Mantén el soporte de los 12 idiomas en `sharedUi/src/commonMain/composeResources/` usando placeholders posicionales (`%1$s`).

---

## 5. Cómo Preservar la Interfaz Durante los Cambios

Antes de modificar cualquier archivo en `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/`:
- Comprueba si ya existe un componente reutilizable en `ui/components/` (`TrackRowItem.kt`, `PlaylistItemCard.kt`, `TrackOptionsMenu.kt`, `EntityOptionsMenu.kt`, `AppMenu.kt`, `PlayingBars.kt`, `Hearts.kt`).
- Usa `MaterialTheme.colorScheme`, `AccentColor`, `AppBackground`, `DarkSurface`, `LightText`, `SecondaryText` en lugar de colores hardcodeados arbitrarios.
- Verifica que la pantalla siga funcionando tanto en diseño compacto (teléfono) como en diseño ancho (`WindowSize.kt`, tablet/desktop/Android TV con `NavigationRail`).
- No elimines botones, hojas modales (`TrackQueueSheet.kt`), accesos a letras (`TrackLyrics.kt`) ni controles de reproducción existentes.

---

## 6. Cómo Ejecutar Pruebas

Ejecuta el subconjunto mínimo relevante durante el desarrollo y la batería completa antes de cerrar:

```bash
# Rust: pruebas unitarias + integración (MockEnv) + Clippy estricto
cd core_engine && cargo test --all-targets --features mock-env && cargo clippy --all-targets --features mock-env -- -D warnings

# Kotlin Android: pruebas unitarias JVM (rápido, sin NDK)
./gradlew :app:testDebugUnitTest --no-daemon

# Kotlin compartido (si el entorno tiene Rust host y -Prustify.desktop=true)
./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon

# Verificación R8 (obligatorio si cambiaste dependencias, ProGuard o clases @Serializable)
./gradlew :app:minifyBenchmarkWithR8 --no-daemon
```

Para detalles de compilación completa con NDK, `cargo-ndk`, APK y ADB, consulta [docs/BUILD.md](docs/BUILD.md).

---

## 7. Cómo Actuar ante Errores

- **Fallo de compilación en `rquickjs-sys` al correr `cargo test` en host**: Comprueba que `rquickjs-sys` con feature `bindgen` siga restringido a `target_os = "android"`, `target_os = "ios"` y `linux/arm` en `core_engine/Cargo.toml`. No apuntes `LIBCLANG_PATH` al NDK en pruebas de host.
- **Fallo de `SpotifyModelsContractTest` o `ffi::tests::every_listed_method_is_dispatched`**: Indica desincronización entre `core_engine` y `shared`/`include/rustify.h`. Corrige ambos lados del contrato; nunca desactives ni borres el test.
- **Fallo de R8 (`minifyBenchmarkWithR8`)**: Revisa `app/proguard-rules.pro`, anotaciones `@Serializable` y restricciones de dependencias en `app/build.gradle.kts`.
- **Bloqueos por APIs externas (Spotify/YouTube/Deezer)**: Verifica primero los códigos `ErrorKind` y los logs; no implementes parches frágiles ni mecanismos de elusión de DRM. Documenta la limitación externa si corresponde.

---

## 8. Cómo Documentar Cambios y Verificar Antes de Terminar

### Documentación de cambios
- Si modificas arquitectura, módulos o flujos -> actualiza [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
- Si añades/cambias requisitos o estado de funcionalidades -> actualiza [SPEC.md](SPEC.md) y [docs/ROADMAP.md](docs/ROADMAP.md).
- Si cambias requisitos de compilación, flags de Gradle o scripts -> actualiza [docs/BUILD.md](docs/BUILD.md).
- Si añades dependencias o cambias licencias -> actualiza `deny.toml` y [docs/LICENSING.md](docs/LICENSING.md).

### Checklist final de verificación (obligatorio antes de declarar terminado)
- [ ] Todos los cambios respetan la conservación estricta de la interfaz original.
- [ ] Ningún archivo fue inventado ni quedaron referencias rotas.
- [ ] `cargo test --all-targets --features mock-env` pasó sin fallos.
- [ ] `cargo clippy --all-targets --features mock-env -- -D warnings` pasó sin advertencias.
- [ ] `./gradlew :app:testDebugUnitTest --no-daemon` pasó sin fallos.
- [ ] Si aplica, `./gradlew :app:minifyBenchmarkWithR8 --no-daemon` y `cargo deny` pasaron en verde.
- [ ] No hay secretos, cookies, tokens ni archivos temporales sin limpiar en `git status`.

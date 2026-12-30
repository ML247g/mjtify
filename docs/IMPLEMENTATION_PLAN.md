# IMPLEMENTATION_PLAN.md — Auditoría Real, Línea Base y Plan Fases 1–6

> **Versión base:** `mjtify v6.2.2` · Rama `mjtify` · Commit `23391b5a` (`applicationId = com.mjtify.app`, `namespace = com.varuna.rustify`).
> **Referencia maestra:** [`GEMINI.md`](../GEMINI.md) · [`PRODUCT_SPEC.md`](PRODUCT_SPEC.md) · [`FUNCTIONAL_INVENTORY.md`](FUNCTIONAL_INVENTORY.md).

---

## 1. Estado de Fases

| Fase | Estado | Resumen |
| :--- | :--- | :--- |
| **Fase 1 — Auditoría e Inventario** | **Completada** | Documentación viva, reglas alineadas, línea base Rust + Android verificada, cero cambios en código fuente. |
| **Fase 2 — Rebranding y Eliminación Total de Rustify** | **Completada** | 84 XML (789 sustituciones en 12 idiomas), archivos Kotlin limpiados, `SupportIcons.kt` eliminado, `Theme.Mjtify`, `ic_launcher-web.png` regenerado y `BrandTokens.kt` creado desde el logotipo. |
| **Fase 3 — Sistema de Diseño y Tres Temas** | **Completada** | `DesignTokens` inmutables, `Material You`, `Liquid Glass` (fallback API < 31), `Material Glass`, selector con vista previa viva, cambio en caliente, 12 idiomas (`LanguagesTest` PASS) y verificación WCAG ≥ 4.5:1. |
| **Fase 4 — Reproductor, Controles, Minirreproductor y Letras** | **Completada** | `TrackScreen` sin recomposiciones 2 Hz (`structuralState`), portada protagonista con fondo adaptativo WCAG, controles independientes Shuffle/Repeat/Volumen (`≥ 48.dp`), `MiniPlayer`/`MiniSeekBar` reconstruidos (`MiniSeekBarTest` PASS), letras mejoradas y `332/332` tests `sharedUi` + `178/178` tests Android en verde. |
| **Fase 5 — Módulo Aislado de Carátulas Animadas** | **Completada** | Módulo aislado `animatedartwork` en `:shared`, Apple Music Animated Artwork público/sin clave (iTunes Search + SSR HTML HLS), Spotify Canvas secundario autenticado, caché aislada (`animated_artwork_cache` 64 MB + LRU 200 entradas), `TextureView` lifecycle-safe en `TrackScreen`/`TrackCoverSimple`, `SettingsArtwork` en 12 idiomas y tests Rust/Desktop/Android/R8 en verde. |
| **Fase 6 — Ajustes, Resto de Pantallas y Cierre** | **Completada** | Logotipo definitivo (`logo/mjtify_logo.jpg`), todos los iconos regenerados (adaptativos, monocromos, legacy, TV, Wear, Store y escritorio), `AppearanceProfileStore` + Ajustes rediseñados, 100 archivos UI migrados a tokens reactivos (`LightModeComplianceTest` PASS), `displayCutoutPadding()`, inventario 39/39 verificado y batería completa Rust/Desktop/Android/R8 en verde. |

---

## 2. Línea Base Verificada (Fase 1 — Commit `23391b5a`)

> **Respaldo de seguridad:** Antes de iniciar la auditoría, los **84 archivos XML** modificados en una sesión previa interrumpida fueron guardados en `git stash` bajo el nombre **`backup-xml-antes-fase-1`** (`stash@{0}`) para mantener el árbol limpio sin perder trabajo.

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **Rust unit & e2e tests** | `cargo test --manifest-path core_engine/Cargo.toml --all-targets --features mock-env` | **PASS** — `648 passed; 0 failed; 14 ignored` (lib, `90.98s`), `9 passed; 0 failed` (`end_to_end.rs`), `7 ignored` (`perf.rs`) |
| **Rust Clippy** | `cargo clippy --manifest-path core_engine/Cargo.toml --all-targets --features mock-env -- -D warnings` | **PASS** — exit `0` (`0` warnings propios; `3` warnings previos en crates vendored `rustypipe`/`rumqttc`) |
| **Android Unit Tests & Debug APK** | `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` *(JDK Temurin `21.0.13.1+2.0.LTS`)* | **PASS** — `BUILD SUCCESSFUL in 2m 38s` (`85 actionable tasks: 22 executed, 63 up-to-date`) |
| **Cambios en código fuente (F1)** | `git status --short` | **0** archivos modificados en `app/`, `shared/`, `sharedUi/`, `wear/` o `core_engine/` |

*(Nota: `:app:testDebugUnitTest` resultó `UP-TO-DATE` sobre el commit `23391b5a` que ya había pasado tests + `minifyBenchmarkWithR8` + `assembleRelease`.)*

---

## 2.1 Resultados Reales de Fase 2 (Rebranding y Tokens de Identidad)

### Cambios aplicados
- **Recursos XML (12 idiomas):** `git stash apply stash@{0}` (`backup-xml-antes-fase-1`) sobre los **84 archivos XML** (789 sustituciones `Rustify` → `mjtify` únicamente en cuerpos `<string>`). Se conservó el stash de respaldo intacto y se verificaron `0` coincidencias visibles `>[^<]*Rustify`.
- **Tema Android y lanzador:**
  - `Theme.Rustify` → `Theme.Mjtify` en `app/src/main/res/values/themes.xml`, `app/src/main/res/values-v31/themes.xml` y `app/src/main/AndroidManifest.xml` (2 referencias).
  - Regenerado `app/src/main/res/ic_launcher-web.png` (512×512 RGBA, Lanczos, esquina `#1D1A25`) desde `logo/Gemini_Generated_Image_f5bd75da33dbbfd9.jpeg`, eliminando el antiguo icono del faro de Rustify.
  - `app/src/main/java/com/varuna/rustify/util/HomeIcon.kt`: añadida opción inicial `OBSIDIAN` (`#1D1A25` → `#0E0C16`, trazo `#C3ACFA`), renombrada `RUST` → `CORAL` y actualizado comentario a `mjtify`.
- **Tokens base de identidad (`sharedUi/.../ui/theme/BrandTokens.kt`):**
  - Muestreo real del logotipo (2048×2048): fondo `#1D1A25`, rampa lavanda del monograma P02 `#76679E`, P10 `#B69EF6`, P25 `#BBA5F8`, P50 `#C3ACFA`, P75 `#C9B3FC`, P90 `#DCCFFA`, P98 `#E4DAFD`.
  - Formalizados `BrandIdentity`, `BrandPalette`, `BrandTypography`, `BrandShapes` y `BrandIconography` (`MinTouchTarget = 48.dp`), conectados en `Color.kt`, `Type.kt`, `Theme.kt` y `Look.kt` (preservando `Look.GREEN` y `Look.COLOURS` para `LookTest`).
- **Limpieza Kotlin y enlaces upstream:**
  - Eliminado `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/screens/SupportIcons.kt`.
  - `SettingsRoot.kt`: retirado bloque Ko-fi / GitHub Sponsors e import `support_rustify`, etiqueta portapapeles y `VersionLine` migrados a `BrandIdentity.APP_NAME` y `BrandPalette.TextMuted`.
  - `ProblemReport.kt`: `RELAY = ""`, `NEW_ISSUE = "https://github.com/ML247g/mjtify/issues/new"`, cabecera `"mjtify ..."`.
  - `WatchSection.kt`: `HOW = "https://github.com/ML247g/mjtify"`.
  - `AppUpdate.kt`: `"mjtify-update.apk"` y mensaje de firma `"mjtify's key"`.
  - `SettingsScreen.kt`: `name = "mjtify"`.
  - Rebranding de tarjetas, exportaciones, nombres de archivo, fallbacks, portapapeles y descripciones MCP: `LyricsCard.kt`, `RecapDialog.kt`, `TundleScreen.kt`, `SpotifyKeepUp.kt`, `ChatActions.kt`, `DjSheets.kt`, `NowPlayingFiles.kt`, `FollowedSongs.kt`, `SessionSheet.kt`, `SettingsDataSection.kt`, `Pictures.kt`, `BlendScreen.kt`, `FriendsScreen.kt`, `HomeAssistantSection.kt`, `MyServerSection.kt`, `ToolsTogether.kt`, `Ics.kt`, `McpServer.kt` (manteniendo `name = "rustify"` del protocolo MCP), `Orders.kt`, `McpTools.kt`, `WebMcp.kt`.
  - Tests sincronizados: `ProblemReportTest.kt`, `PicturesTest.kt`, `ChatActionsTest.kt`.
- **Identificadores técnicos preservados intactos:** `namespace = "com.varuna.rustify"`, paquetes `com.varuna.rustify.*`, preferencias/secretos (`rustify_settings`, `rustify_spotify_prefs`, `RustifyPrefs`, `rustify_secrets`, `rustify_log.txt`), esquema `"rustify-backup"`, `rustify://`, `RustifyForegroundService`, `RustifyJson`, `RustifyBackup`, `RustifyTheme`, `RustifyApp`, `RustifySwitch`, `name = "rustify"` en `McpServer`, claves XML `name="..."` y símbolos de `core_engine/`.

### Verificación real ejecutada (Fase 2)

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **Auditoría grep visible XML** | `rg -n '>[^<]*Rustify' sharedUi/src/commonMain/composeResources app/src/main/res wear/src/main/res` | **PASS** — `0` coincidencias |
| **Auditoría enlaces/iconos retirados** | `rg -n 'PabloSoage\|nyohhira\|ko-fi\|sponsors\|Theme\.Rustify\|KofiMark\|SponsorsMark' ...` | **PASS** — `0` coincidencias; `SupportIcons.kt` eliminado |
| **Rust unit & e2e tests** | `cargo test --manifest-path core_engine/Cargo.toml --all-targets --features mock-env` | **PASS** — `648 passed; 0 failed; 14 ignored` (lib, `106.54s`), `9 passed; 0 failed` (`end_to_end.rs`), `7 ignored` (`perf.rs`) |
| **Rust Clippy** | `cargo clippy --manifest-path core_engine/Cargo.toml --all-targets --features mock-env -- -D warnings` | **PASS** — exit `0` (`0` warnings propios; `3` previos en crates vendored) |
| **Android Unit Tests + Debug APK + R8** | `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:minifyBenchmarkWithR8 --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 7m 34s` (`57 executed, 61 up-to-date`) |
| **Shared / SharedUi Desktop Tests** | `./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PARCIAL (2 fallos preexistentes ajenos a Fase 2):** `:shared:desktopTest` **PASS** (incl. `ChatActionsTest`); `:sharedUi:desktopTest` `322/324` pasaron (incl. `ProblemReportTest`, `PicturesTest`, `LookTest`, `McpTest`). Fallos preexistentes: `LanguagesTest` (clave `look_liquid_glass` solo en `values` y `values-es`, introducida en `23391b5a`) y `MiniSeekBarTest` (`at 20 s expected:<40> but was:<0>`, archivo no modificado en F2). |

*(Nota: `:shared` y `:sharedUi` no tienen habilitados host tests de Android; sus pruebas `commonTest`/`desktopTest` se ejecutan vía `-Prustify.desktop=true`. Los dos fallos preexistentes quedan anotados para atenderse en Fases 3 y 4 respectivamente.)*

---

## 2.2 Resultados Reales de Fase 3 (Sistema de Diseño y Motor de Temas)

### Cambios aplicados
- **Arquitectura centralizada de diseño (`sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/theme/design/`):**
  - `ThemeModels.kt`: contratos inmutables `ThemeMode` (`MATERIAL_YOU`, `LIQUID_GLASS`, `MATERIAL_GLASS`), `BrightnessMode` (`SYSTEM`, `DARK`, `LIGHT`), `SurfaceTier`, `SystemColorTokens`, `ColorTokens`, `TypeTokens`, `SpaceTokens` (`minTouchTarget = 48.dp`), `ShapeTokens`, `ElevationTokens`, `SurfaceTokens`, `MotionTokens`, `StateTokens`, `DesignTokens` y `LocalDesignTokens`.
  - `ContrastUtils.kt`: cálculo WCAG 2.1 (`relativeLuminance`, `contrastRatio`, `bestOnColor`, `ensureContrast`, `tonal`) en `commonMain` para garantizar ≥ `4.5:1` sobre cualquier acento, modo claro/oscuro o superficie compuesta.
  - `DesignTokensFactory.kt`: generador puro y determinista `buildDesignTokens(...)` para los **3 sistemas visuales**:
    - **Material You**: Material 3 / Expressive con formas píldora, contenedores tonales adaptativos, soporte claro/oscuro/sistema real, cero overhead de blur y colores dinámicos Android 12+ (`system_accent1/2/3` vía `AppServices.systemColorTokens(dark)`).
    - **Liquid Glass**: superficies translúcidas con refracción/blur Haze `2.3.0` en API 31+ (`hardwareBlurAvailable = true`) y **fallback translúcido limpio sin blur** en Android < 12 (`API 29–30`, `useLightFallback = true`, mayor opacidad para legibilidad y ahorro de GPU/batería).
    - **Material Glass**: lenguaje visual propio de `mjtify` que combina estructura tonal y geometría contenida (`18.dp` card / `24.dp` dock / `14.dp` chip) con blur selectivo moderado (`14.dp`) y bordes sutiles sin aberración cromática ni brillos excesivos.
  - `ThemeEngine.kt`: fuente única de verdad reactiva (snapshot state) con **cambio en caliente** sin reiniciar `Activity` ni interrumpir Media3/ExoPlayer. Persiste en `KeyValueStore` (`look_theme_mode`, `look_brightness_mode`, `look_accent`, `look_black`, manteniendo sincronizado `look_liquid_glass` para migración transparente desde F2; por defecto `BrightnessMode.DARK` para proteger pantallas aún pendientes de Fase 6).
  - `MjtComponents.kt`: contrato unificado de componentes (`MjtSurface`, `MjtCard`, `MjtButton`, `MjtChip`, `MjtSheet`, `MjtDialog`, `MjtTopBar`, `MjtDock`, `MjtBackdrop`, `Modifier.mjtSurface`, `Modifier.mjtBlurBar`, `mjtMenuBorder`, `mjtSwitchColors`).
- **Desacoplamiento de `Look` y compatibilidad:**
  - `Look.kt` y `Color.kt` convertidos en fachadas delgadas sobre `ThemeEngine` (100 % compatibilidad de API para `LookTest`, `CoverAccent`, `desktopApp/Main.kt` y módulos existentes).
  - `LiquidGlass.kt` y `RustifySwitch.kt` delegados directamente a `LocalDesignTokens` y `MjtComponents`, haciendo que los **~198 usos existentes** de `liquidGlass`/`liquidCard`/`liquidChip`/`liquidBlurBar`/`LiquidBackdropSurface`/`LiquidAmbientBackdrop` respondan automáticamente a los 3 temas.
  - `Theme.kt`: resuelve `DesignTokens`, publica `LocalDesignTokens` y anima en sincronía (`animateColorAsState`, `tween(180–200 ms)`) los pares `background`/`onBackground`, `surface`/`onSurface`, `primary`/`onPrimary`, `secondaryContainer`/`onSecondaryContainer` para evitar parpadeos al cambiar de tema o brillo en caliente.
- **Plataforma Android y cromo raíz:**
  - `AppServices.kt` / `AndroidAppServices.kt`: añadidas `supportsRealtimeBlur()` (`SDK_INT >= 31`) y `systemColorTokens(dark)` (tríada dinámica Android 12+).
  - `AndroidAppShell.kt`: `SystemBars` sincroniza `isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars` con `!LocalDesignTokens.current.isDark`.
  - `MainActivity.kt`: `Surface` raíz enlazada a `MaterialTheme.colorScheme.background` (animado en sincronía).
  - `RustifyApp.kt` y `LibraryScreen.kt`: `hazeSource` activado solo cuando `tokens.surfaces.useBlur` y `hazeGlassContainer` solo cuando `tokens.surfaces.useGlassRefraction`; migrados colores del dock, `NavigationRail`, `OfflineBanner` y `ResumedNotice` a tokens semánticos.
  - `AppMenu.kt`, `OnboardingScreen.kt`, `SettingsRoot.kt`, `SettingsParts.kt`, `SettingsIndex.kt` y colores de `MiniPlayer.kt` (sin alterar geometría/layout, reservados a Fase 4) migrados a `LocalDesignTokens.current.colors`.
- **Selector con vista previa funcional (`SettingsAppearance.kt`):**
  - 3 tarjetas seleccionables con vista previa en miniatura viva (`Material You`, `Liquid Glass`, `Material Glass`) que reflejan el acento, brillo y modo OLED actuales.
  - Aviso honesto cuando `Liquid Glass` corre en modo fallback translúcido en API < 31.
  - Selector de brillo (`Sistema`, `Oscuro`, `Claro`), selector de acentos preservado con áreas táctiles ≥ `48.dp`, chips `Carátula`/`Sistema` (`MjtChip`) y switch de fondo negro OLED (`≥ 48.dp`).
  - Indexados `look_theme_system` y `look_brightness` en `SettingsIndex.kt`.
- **Localización en los 12 idiomas (`values*/strings_shared.xml`):**
  - Añadida `look_liquid_glass` en los 10 idiomas faltantes (`de`, `fr`, `id`, `it`, `ja`, `pl`, `pt`, `ru`, `tr`, `zh`), corrigiendo el fallo previo de `LanguagesTest`.
  - Añadidas 13 claves nuevas en los **12 locales** (`look_theme_system`, `look_material_you*`, `look_liquid_glass_name/desc/fallback`, `look_material_glass*`, `look_brightness*`, `look_preview_playing`).
- **Pruebas nuevas (`sharedUi/src/commonTest/kotlin/com/varuna/rustify/ui/DesignTokensTest.kt`):**
  - Verificación matemática WCAG ≥ `4.5:1` para 3 `ThemeMode` × 2 brillos × 2 estados OLED × 2 estados blur × 11 acentos (18 pares de contraste por paleta).
  - Verificación de colores dinámicos en `Material You`, fallback translúcido sin blur en API < 31, identidad óptica diferenciada entre los 3 temas y persistencia/migración heredada en `ThemeEngine`.

### Verificación real ejecutada (Fase 3)

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **SharedUi Desktop Tests** | `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew -Prustify.desktop=true :sharedUi:desktopTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **328/329 PASS** (`LanguagesTest` **2/2 PASS**, `DesignTokensTest` **5/5 PASS**, `LookTest` **1/1 PASS**; `0` warnings en archivos de Fase 3). Único fallo preexistente ajeno a F3: `MiniSeekBarTest` (`at 20 s expected:<40> but was:<0>`, asignado a Fase 4). |
| **Android Unit Tests & Debug APK** | `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 2m 53s` (`:app:testDebugUnitTest` **178/178 PASS**, `0` failures, `0` errors; `0` warnings en archivos de Fase 3). |
| **Núcleo Rust (`core_engine/`)** | Sin cambios en `core_engine/` | No re-ejecutado en Fase 3 (línea base de Fase 2 sin cambios: `648/648` lib + `9/9` e2e + Clippy exit `0`). |

### Limitaciones honestas / pendientes para Fases 4–6
- **Pantallas secundarias en modo Claro:** aunque el motor de temas, el cromo raíz, Ajustes, Onboarding, `AppMenu` y colores de `MiniPlayer` ya usan `LocalDesignTokens`, aún permanecen literales `Color.White` en pantallas secundarias (auditoría de Fase 1: >600 ocurrencias en `ui/screens/`), programadas para migración completa en **Fase 6**. Por ello el brillo predeterminado se mantiene en `DARK`.
- **Validación en dispositivo físico pendiente:** la fluidez visual de la transición en caliente sin parpadeos, `RenderEffect` de Haze en Android 12+ (API 31+) y el fallback translúcido en Android 10–11 (API 29–30) se verificaron por diseño y tests unitarios en host; requieren comprobación visual final en hardware real (y `FUNCTIONAL_INVENTORY.md` columna F3 queda pendiente de dicha inspección pantalla por pantalla en F6).

---

## 2.3 Resultados Reales de Fase 4 (Reproductor, Controles, Minirreproductor y Letras)

### Cambios aplicados
- **Aislamiento de recomposiciones 2 Hz y controles independientes:**
  - `sharedUi/src/commonMain/kotlin/com/varuna/rustify/player/ShownState.kt`: añadidos `PlayerController.structuralState()` (`derivedStateOf(structuralEqualityPolicy())`) y `AudioPlayerState.withoutClock()` para desacoplar `positionMs` y `bufferPercent` del árbol raíz de `TrackScreen`.
  - `sharedUi/src/commonMain/kotlin/com/varuna/rustify/player/PlayerController.kt`, `app/src/main/java/com/varuna/rustify/player/AudioPlayerService.kt` y `sharedUi/src/commonMain/kotlin/com/varuna/rustify/player/EnginePlayerController.kt`: añadidos `toggleShuffle()` y `toggleRepeat()` independientes manteniendo intacto `cyclePlaybackMode()` para notificaciones, `RustifyForegroundService`, `WatchDesk` y `McpTools`. En `EnginePlayerController` se sustituyó el enum `Mode` acoplado por flujos independientes `shuffleOn` y `repeatOn`.
  - `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/AppServices.kt` y `app/src/main/java/com/varuna/rustify/AndroidAppServices.kt`: añadidas `volumeLevel()`, `setVolumeLevel(level)` y `volumeFlow()` (respaldadas por `AudioManager.STREAM_MUSIC` y `ContentObserver` en Android; defaults seguros en Desktop/iOS/Web).
- **Minirreproductor y barra de progreso (`MiniPlayer.kt`, `MiniSeekBar.kt`, `MiniSeekBarTest.kt`):**
  - `MiniPlayer.kt` reconstruido sobre `MjtDock` (adaptado a `Material You`, `Liquid Glass` y `Material Glass`) con barra `MiniSeekBar` integrada arriba, carátula `44.dp`, título/artista con `bouncingMarquee`, lectura de tiempo al arrastrar, gesto `swipeSong` (RTL + háptica) y los **4 controles con área táctil ≥ `48.dp`** (`SpotifyLikeButton(touchSize = 48.dp)`, `SkipPrevious`, botón `Play/Pause` con `AnimatedContent` + spinner de buffering, `SkipNext`).
  - `TrackRowItem.kt`: `SpotifyLikeButton` actualizado con parámetro opcional `touchSize: Dp = 36.dp` y tokens semánticos `LocalDesignTokens`.
  - `MiniSeekBar.kt`: migrado a tokens de tema manteniendo el trazo superior (`y = 0..thick`) y lectura exclusivamente en fase de dibujo.
  - `MiniSeekBarTest.kt`: corregido el fallo preexistente (causa raíz: `green()` buscaba el antiguo verde Spotify cuando el acento de `mjtify` es lavanda `#C3ACFA`; sustituido por `filled()` comparando contra `AccentColor`).
  - `FloatingPlayer.kt`: eliminado literal residual `"Rustify"` → `BrandIdentity.APP_NAME`.
- **Pantalla del reproductor, controles, barra de progreso y letras (`TrackScreen.kt`, `TrackControls.kt`, `TrackButtons.kt`, `TrackSeekBar.kt`, `ChapterBar.kt`, `TrackLyrics.kt`, `TrackQueueSheet.kt`):**
  - `TrackScreen.kt`: usa `structuralState()` y lambdas `positionProvider` / `bufferProvider`; extrae el color dominante de la carátula con `colourOf(...)` (núcleo Rust `CoreRequests.accentOf`) y anima suavemente el fondo adaptativo respetando los 3 temas y contraste WCAG ≥ `4.5:1` (`ContrastUtils.ensureContrast`). Preserva `PlayerVideo` y `CanvasVideo` sin blur ni Haze sobre `SurfaceView`. Portada protagonista ampliada y adaptada a retrato, tablet y paisaje. Todos los controles de la barra superior (`Back`, `AbRepeatButton`, `SpeedButton`, `SleepTimerButton`, `MoreVert`) ≥ `48.dp`.
  - `TrackControls.kt`: cabecera con acceso directo a Artista (`onArtistClick` / búsqueda de radio `Feeds.onAir`) y píldora de Álbum (`onAlbumClick`); 5 controles principales en `MjtSurface` (`Shuffle`, `Previous`, `PlayPauseHeroButton` animado con rebote táctil y arco de buffer aislado, `Next`, `Repeat`/`RepeatOne`) todos ≥ `48.dp`; `TrackVolumeBar` accesible (silenciar/restaurar, slider, subir volumen, oculto cuando la plataforma devuelve `null`); fila contextual (`CallSplit`, DJ Mood, Cola, Letras) con objetivos ≥ `48.dp`; `LyricsPanelHost` aislado para no leer el reloj con el panel cerrado; `TrackCoverSimple` con halo adaptativo y escala al pausar.
  - `TrackSeekBar.kt`: firma principal con `positionMs: () -> Long` (manteniendo sobrecarga `Long` para `TrackSeekBarTest`), altura táctil `48.dp`, asentamiento `askedMs` sin saltos, grosor/thumb dinámicos al arrastrar, waveform y acordes `ChordsNow` migrados a `LocalDesignTokens` y tipografía tabular.
  - `ChapterBar.kt` y `TrackButtons.kt`: `positionMs` aislado por lambda, controles ≥ `48.dp` y migración completa a `LocalDesignTokens`.
  - `TrackLyrics.kt`: `LyricsView` recibe `positionMs: () -> Long` y usa `derivedStateOf` para el índice activo; jerarquía clara entre línea activa, adyacentes (`0.68f`) y lejanas (`0.38f`), llenado palabra por palabra real cuando `line.words` no está vacío, vista estática limpia con etiqueta `lyrics_unsynced_label` cuando no hay timestamps reales (cero simulación), barra de herramientas dedicada (`48.dp`) para romanizar, traducir, editar tiempos, pantalla completa y compartir tarjeta. Sobrecarga de compatibilidad en `SyncedLine` para `TimedLyricsTest`.
  - `TrackQueueSheet.kt`: `contentColor` migrado a `LocalDesignTokens.current.colors.textPrimary`.
- **Localización (12 idiomas):** añadidas 4 claves (`player_volume`, `player_volume_mute`, `player_volume_up`, `lyrics_unsynced_label`) en los 12 `values*/strings_shared.xml`.
- **Pruebas nuevas:** `sharedUi/src/commonTest/kotlin/com/varuna/rustify/player/Phase4PlayerControlsTest.kt` (valida `withoutClock()` frente a ticks 2 Hz y cambios estructurales, además de contraste WCAG ≥ `4.5:1` sobre colores de portada extremos en fondos oscuros y claros).

### Verificación real ejecutada (Fase 4)

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **SharedUi Desktop Tests** | `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew -Prustify.desktop=true :sharedUi:desktopTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS — 332/332** (`0` failures, `0` errors, `0` skipped; `BUILD SUCCESSFUL in 2m 56s`). Incluye `MiniSeekBarTest` (**6/6**), `TrackSeekBarTest` (**2/2**), `TimedLyricsTest` (**1/1**), `LanguagesTest` (**2/2**), `Phase4PlayerControlsTest` (**3/3**). |
| **Android Unit Tests & Debug APK** | `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS — 178/178** (`0` failures, `0` errors, `0` skipped; `BUILD SUCCESSFUL in 3m 16s`). |
| **Hooks de sistema preservados** | Auditoría de código (`RustifyForegroundService.kt`, `WatchDesk.kt`, `McpTools.kt`) | **PASS** — `RustifyForegroundService` y `HeadsetButton` sin alteraciones; `cyclePlaybackMode()` sigue conectado en notificaciones (`L373`), reloj (`L165`) y MCP (`L106`). |
| **Núcleo Rust (`core_engine/`)** | Sin cambios en `core_engine/` | Línea base de Fase 2 sin cambios (`648/648` lib + `9/9` e2e + Clippy exit `0`). |

### Notas honestas / verificación física pendiente
- La comprobación real en dispositivo Android de notificaciones multimedia, pantalla de bloqueo, doble/triple pulsación de auriculares, reproducción en segundo plano, hardware volume observer y respuesta visual de `TrackScreen`/`MiniPlayer` en los 3 temas queda pendiente de validación sobre hardware físico (y se consolidará en la auditoría final de Fase 6 junto con la columna F4 de `FUNCTIONAL_INVENTORY.md`).

---

## 2.4 Resultados Reales de Fase 5 (Módulo Aislado de Carátulas Animadas)

### Cambios aplicados
- **Núcleo Rust — tests de fallback de Spotify Canvas (`core_engine/src/spotify/canvas.rs`):**
  - Añadido módulo `#[cfg(feature = "mock-env")] mod mock_env_tests` verificando: (1) cliente no autenticado devuelve `Err(SpotifyError::NotAuthenticated)` sin realizar peticiones HTTP, (2) respuesta HTTP `404` degrada limpiamente a `Ok(None)`, y (3) respuesta protobuf `200` decodifica correctamente `https://canvaz.scdn.co/x.mp4`. Sin cambios en el código de producción del núcleo.
- **Módulo multiplataforma aislado y desacoplado de temas (`shared/src/commonMain/kotlin/com/varuna/rustify/animatedartwork/`):**
  - `AnimatedArtworkModels.kt`: enums `ArtworkSource`, `ArtworkMediaType`, `ArtworkAspect`, `ArtworkDeferReason`, modelos `TrackArtworkQuery` (`fromFullTrack` con `maximiseThumbnail` y alternativas de álbum/artista), `AnimatedArtworkCandidate`, `ResolvedArtwork` y `DeviceArtworkConstraints`.
  - `AnimatedArtworkSettings.kt`: `AnimatedArtworkConfig` y `AnimatedArtworkSettings` con `StateFlow` reactivo y persistencia real en `KeyValueStore` (`rustify_settings`): `animated_artwork_auto`, `animated_artwork_apple`, `animated_artwork_spotify_canvas`, `animated_artwork_wifi_only`, `animated_artwork_respect_battery_saver`.
  - `AnimatedArtworkPolicy.kt`: guardas puras (`NO_VIDEO_SUPPORT`, `STREAM_UNSUPPORTED`, `DISABLED`, `METERED_NETWORK`, `BATTERY_SAVER`, `MISSING_METADATA`), `shouldAutoPlayAnimatedArtwork(...)` y `enabledAnimatedSources(...)`.
  - `AnimatedArtworkCache.kt`: caché LRU acotada (`200` entradas, `AtomicReference` thread-safe multiplataforma) persistida bajo `animated_artwork_cache_v1` con TTL de `7 días` (positivos) y `12 horas` (ausencias confirmadas). Nunca cachea fallos transitorios de red ni errores `AUTH`.
  - `AppleMusicArtworkProvider.kt`: pipeline público y sin clave (referencia arquitectónica: SimpMusic):
    1. Consulta `https://itunes.apple.com/search` (`entity=song`, fallback `entity=album`) con puntuación estricta de artista/título/álbum/duración y mejora de portada estática `100x100bb` → `1000x1000bb` para fallback de prioridad 4.
    2. Descarga la página pública SSR `https://music.apple.com/.../album/...` y extrae URLs `.m3u8`/`.mp4` de `<script id="serialized-server-data">` (`editorialVideo`: `motionDetailSquare`, `motionSquareVideo1x1`, `motionDetailTall`, `motionTallVideo3x4`) y `<amp-ambient-video src="...">`.
    3. Valida estrictamente HTTPS, extensión `.m3u8`/`.mp4` y dominio oficial de Apple (`apple.com`, `*.apple.com`, `*.mzstatic.com`).
  - `AnimatedArtworkResolver.kt`: orquestador con prioridad estricta **1) Apple Music Animated Artwork → 2) Spotify Canvas (si hay sesión y `spotifyId`) → 3) Carátula estática HQ → 4) Imagen alternativa**, respeto a toggles incluso ante aciertos en caché y fallback secundario `resolveSecondaryAfterPlaybackError(...)` si el flujo primario falla al decodificarse.
- **Reproducción HLS y caché de vídeo aislada (`app/` y `desktopMain/`):**
  - Dependencia `androidx-media3-exoplayer-hls` (`1.11.1`) añadida en `gradle/libs.versions.toml` y `app/build.gradle.kts`, instanciando explícitamente `HlsMediaSource.Factory` / `ProgressiveMediaSource.Factory` (seguro frente a R8 sin reflexión).
  - `app/src/main/java/com/varuna/rustify/animatedartwork/AnimatedArtworkVideoCache.kt`: `SimpleCache` independiente en `cacheDir/animated_artwork_cache` (tope LRU `64 MB`), completamente separado de `audio_cache`.
  - `app/src/main/java/com/varuna/rustify/ui/screens/TrackVideo.kt`: nuevo `AnimatedArtworkCoverPlayer` con `TextureView` (clip limpio en esquinas redondeadas, scroll suave y crossfade sobre la portada estática sin saltos de layout), mudo, en bucle, pausa al pausar música, liberación de superficie y `stop()` en `ON_STOP` y `release()` en `onDispose`. `CanvasVideoPlayer` también actualizado para soportar HLS, `AnimatedArtworkVideoCache` y `ON_STOP`.
  - `sharedUi/.../ui/AppServices.kt`, `app/.../AndroidAppServices.kt`, `sharedUi/.../DesktopVideo.kt`, `sharedUi/.../DesktopAppServices.kt`: contratos `AnimatedCoverVideo`, `artworkConstraints()`, `artworkConstraintsFlow()` (`ConnectivityManager` + `ACTION_POWER_SAVE_MODE_CHANGED` en Android), `animatedArtworkCacheBytes()` y `clearAnimatedArtworkCache()`. Desktop reutiliza `ffmpeg` vía `DesktopVideo.InlineArtwork` (deteniéndose al pausar o salir). `SettingsScreen.kt` contabiliza `animated_artwork_cache` en el desglose de almacenamiento.
- **Integración en el reproductor y ajustes persistentes (`sharedUi/`):**
  - `AnimatedArtworkRuntime.kt`: instancia única de caché respaldada por `rustify_settings` y fábrica `rememberAnimatedArtworkResolver(...)` que mapea `ErrorKind.AUTH` → `Unauthenticated` y fallos de red → `NetworkError`.
  - `TrackScreen.kt` y `TrackControls.kt`: mantiene la portada estática base (`AsyncImage`) desde el frame 0 y aplica crossfade (`380 ms`) al recibir `onFirstFrame()`, **sin** reintroducir recomposiciones a 2 Hz ni aplicar blur/Haze sobre el vídeo. En `TrackOptionsMenuBottomSheet` se conserva `canvasUrl = resolvedArtwork?.spotifyCanvasUrl` para evitar guardar manifiestos `.m3u8` como `.mp4`.
  - `AppShell.kt`, `SettingsRoot.kt`, `SettingsIndex.kt` y nuevo `SettingsArtwork.kt`: categoría `SettingsSlot.ARTWORK` con banner de estado en vivo, 5 interruptores reales persistentes (modo automático, Apple Music, Spotify Canvas, restricción en datos móviles, respeto al ahorro de batería), nota de prioridad, contador de entradas/tamaño de caché de vídeo y botón de limpieza (`≥ 48.dp`).
  - **Localización completa en 12 idiomas (`values*/strings_shared.xml`):** 23 claves nuevas con paridad exacta de placeholders (`%1$d`, `%2$s`) en `en`, `es`, `pt`, `fr`, `de`, `it`, `pl`, `tr`, `id`, `ru`, `ja`, `zh` (0 apariciones visibles de `Rustify`).
- **Pruebas unitarias nuevas (`shared/src/commonTest/kotlin/com/varuna/rustify/animatedartwork/AnimatedArtworkTest.kt`):** 12 tests cubriendo prioridad estricta, fallback a Spotify Canvas, estática HQ, imagen alternativa `1000x1000bb`, modo sin conexión (no cachea errores transitorios), Spotify no autenticado, guardas de datos móviles/ahorro de batería/desactivado/radio, extracción HTML (`<amp-ambient-video>` + `editorialVideo`) con rechazo de URLs no confiables, matching iTunes, TTL/LRU/toggles de caché, persistencia de las 5 preferencias y construcción de `TrackArtworkQuery`.

### Verificación real ejecutada (Fase 5)

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **Rust unit & e2e tests** | `cargo test --manifest-path core_engine/Cargo.toml --all-targets --features mock-env` | **PASS** — `651 passed; 0 failed; 14 ignored` (lib, `93.25s`, +3 nuevos tests de `canvas.rs`), `9 passed; 0 failed` (`end_to_end.rs`), `7 ignored` (`perf.rs`) |
| **Rust Clippy** | `cargo clippy --manifest-path core_engine/Cargo.toml --all-targets --features mock-env -- -D warnings` | **PASS** — exit `0` (`0` warnings propios; `3` previos en crates vendored) |
| **Shared & SharedUi Desktop Tests** | `./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 3m 40s` · `:shared:desktopTest` **286/286** (incl. `AnimatedArtworkTest` **12/12**) · `:sharedUi:desktopTest` **332/332** (incl. `LanguagesTest` **2/2**, `DesignTokensTest` **5/5**, `MiniSeekBarTest` **6/6**, `Phase4PlayerControlsTest` **3/3**) |
| **Android Unit Tests + Debug APK + R8** | `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:minifyBenchmarkWithR8 --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 28m 38s` (`118 actionable tasks: 111 executed, 7 up-to-date`) · `:app:testDebugUnitTest` **178/178** (`0` failures, `0` errors) · `:app:minifyBenchmarkWithR8` **PASS** |
| **Auditoría grep visible XML** | `rg -n '>[^<]*Rustify' sharedUi/src/commonMain/composeResources app/src/main/res wear/src/main/res` | **PASS** — `0` coincidencias |

### Limitaciones técnicas reales documentadas
- **Apple Music Animated Artwork (fuente pública sin clave):** La API oficial de catálogo (`amp-api.music.apple.com` con `extend=editorialVideo`) exige un JWT MusicKit de pago de Apple Developer. La alternativa legítima sin clave utilizada aquí (iTunes Search API + lectura de la página pública `music.apple.com`) **no garantiza** cobertura universal: no todos los álbumes tienen arte animado, algunas regiones/ediciones varían en metadatos y si Apple cambia la estructura SSR (`serialized-server-data` / `<amp-ambient-video>`) o aplica rate limiting, el módulo degrada silenciosamente a Spotify Canvas o carátula estática.
- **Spotify Canvas (fuente secundaria autenticada):** Requiere una sesión activa de usuario Spotify (`sp_dc`); los tokens anónimos devuelven `ErrorKind.AUTH` y solo aplica a pistas con `spotifyId`. Numerosas pistas carecen de Canvas (HTTP `404` → `null`).
- **Desktop (`ffmpeg`):** `DesktopVideo.InlineArtwork` requiere `ffmpeg` instalado en `PATH`; si no está disponible, se mantiene la carátula estática sin errores.
- **Verificación física pendiente:** El comportamiento en hardware Android real de la decodificación HLS fMP4, transición visual del `TextureView`, pausa/liberación en `ON_STOP`, escucha en tiempo real de `ConnectivityManager`/`ACTION_POWER_SAVE_MODE_CHANGED` y consumo de caché queda pendiente de validación sobre dispositivo físico (se consolidará en Fase 6).

---

## 2.5 Resultados Reales de Fase 6 (Logotipo Definitivo, Ajustes, Cobertura Total y Cierre de Calidad)

### Cambios aplicados
- **Logotipo definitivo e iconos regenerados (`logo/mjtify_logo.jpg`):**
  - Imagen oficial guardada en `logo/mjtify_logo.jpg` (`2000×2000`, cristal facetado amatista/lavanda `#11062E`–`#3B1F96`–`#7958EB`–`#CFC4FA`–`#E7E1FD` sobre `#000000`), referencias actualizadas en `GEMINI.md`, `AGENTS.md` y `docs/PRODUCT_SPEC.md`.
  - Regenerados todos los iconos mediante recorte por flood-fill con anti-aliasing:
    - Adaptativos (`rustify_foreground.png`) y monocromos Android 13+ (`rustify_monochrome.png`) en `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/` y `wear/src/main/res/mipmap-xhdpi/`.
    - Legacy cuadrados y redondos (`rustify.png`, `rustify_round.png`, `ic_launcher.webp`, `ic_launcher_round.webp`) en `ldpi`–`xxxhdpi` + `wear/xhdpi`.
    - `app/src/main/res/ic_launcher-web.png`, `playstore-icon.png` (512×512), `desktopApp/icons/rustify.{png,ico,icns}`.
    - Actualizados `app/src/main/res/values/ic_launcher_background.xml` (`#000000`), `wear/src/main/res/values/ic_launcher_background.xml` (`#000000`), `tv_banner.xml` (`#FF000000`), `mipmap-anydpi/ic_launcher*.xml` y `values*/themes.xml` (`#0A0812` + splash `#000000`).
  - Calibrados `BrandPalette` (`BrandTokens.kt`) y `HomeIcon.OBSIDIAN` (`HomeIcon.kt`) al cristal amatista/lavanda definitivo manteniendo `Look.GREEN` y `Look.COLOURS` (`LookTest` PASS).
- **Ajustes rediseñados y perfiles de apariencia:**
  - Nuevo `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/theme/design/AppearanceProfiles.kt`: 4 perfiles integrados (`Obsidian Crystal`, `OLED Amethyst`, `Daylight Material You`, `Frosted Daylight`) + perfiles personalizados guardables/eliminables (máx. 12 en `look_appearance_profiles_v1`) + `resetToDefaults`.
  - `SettingsAppearance.kt`: añadida tarjeta `AppearanceProfilesCard` con diálogo de guardado, aplicación en caliente, eliminación de perfiles personalizados y botón `Restablecer`.
  - `SettingsRoot.kt`: añadida franja de estado en vivo (`SettingsSummaryStrip` con accesos directos a `LOOK` y `ARTWORK`), encabezados de grupo (`Apariencia y medios`, `Reproducción y audio`, `Biblioteca y almacenamiento`, `Cuentas y sincronización`, `Sistema y avanzado`) y organización progresiva (`SettingsFold` en `LightsSettings` y `RustifyLinkSection`).
  - `SettingsParts.kt`: garantizada altura táctil mínima `heightIn(min = 48.dp)` en `SettingSwitchRow`, `SettingChoice`, `SettingLink` y encabezados `SettingsFold`.
  - `SettingsIndex.kt` y **12 locales** (`values*/strings_shared.xml`): 20 claves nuevas localizadas con paridad exacta de placeholders (`%1$s`).
- **Cobertura total de temas y migración de modo claro:**
  - Ampliado `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/theme/Color.kt` con alias reactivos respaldados por `ThemeEngine.activeTokens` (`MutedText`, `ContainerLow`, `ContainerHigh`, `ContainerHighest`, `DialogSurface`, `SheetSurface`, `MenuSurface`, `DividerInk`).
  - Migrados **100 archivos UI (`942` sustituciones)** en `sharedUi/` y `app/` más los controles/chrome de `AudioLabScreen.kt`, `ToolsTogether.kt` y `SoundsMap.kt`, preservando estrictamente todos los invariantes visuales (lienzos oscuros DSP/constelación/visualizador, QR blanco para escaneo, pósters PNG exportables, exclusión de blur en `SurfaceView`/`TextureView`/`WebView`/`MapView`).
  - Nuevo test estático `sharedUi/src/desktopTest/kotlin/com/varuna/rustify/ui/LightModeComplianceTest.kt` que garantiza `0` literales `Color.White`/`Gray`/`LightGray`/`DarkGray` fuera de la lista documentada de excepciones.
- **Edge-to-edge y recortes de pantalla:**
  - Añadido `displayCutoutPadding()` en modo horizontal en `RustifyApp.kt` (excluyendo `TravelScreen` a pantalla completa) y en `TrackScreen.kt`.
- **Presentación de GitHub y `README.md`:**
  - Reescrito `README.md` con el logotipo definitivo `logo/mjtify_logo.jpg`, badges con la paleta amatista `#7958EB`, novedades completas de las Fases 1–6 (tres sistemas visuales, modo claro/oscuro, perfiles de apariencia, reproductor/letras reconstruidos y módulo aislado de carátulas animadas con limitaciones honestas) y bloque limpio de capturas listo para descomentar.
  - Eliminadas todas las capturas `.webp` heredadas de Rustify en `assets/screenshots/` (incluida `platforms/`), creado `assets/screenshots/README.md` con la guía de nombres sugeridos y eliminado `.github/FUNDING.yml` (que apuntaba a patrocinio upstream).
- **Auditoría de regresión (`docs/FUNCTIONAL_INVENTORY.md`):**
  - Verificadas las **39 rutas `Screen` (`N01`–`N39`)** y sus 60 ramas `is Screen.` en `RustifyApp.kt`; actualizadas las columnas `F3`, `F4` y `F6` a `[x]` con nota explícita separando verificación automatizada de pruebas en hardware físico.

### Verificación final obligatoria (Fase 6)

| Verificación | Comando ejecutado | Resultado real |
| :--- | :--- | :--- |
| **Rust unit & e2e tests** | `cargo test --manifest-path core_engine/Cargo.toml --all-targets --features mock-env` | **PASS** — `651 passed; 0 failed; 14 ignored` (lib, `91.69s`), `9 passed; 0 failed` (`end_to_end.rs`), `7 ignored` (`perf.rs`) |
| **Rust Clippy** | `cargo clippy --manifest-path core_engine/Cargo.toml --all-targets --features mock-env -- -D warnings` | **PASS** — exit `0` (`0` warnings propios; `3` previos en crates vendored) |
| **Shared & SharedUi Desktop Tests** | `./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 3m 22s` · `:shared` **286/286** (`AnimatedArtworkTest` **12/12**) · `:sharedUi` **334/334** (`DesignTokensTest` **6/6**, `LightModeComplianceTest` **1/1**, `LanguagesTest` **2/2**, `LookTest` **1/1**, `MiniSeekBarTest` **6/6**, `Phase4PlayerControlsTest` **3/3**) |
| **Android Unit Tests + Debug APK + R8** | `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:minifyBenchmarkWithR8 --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` | **PASS** — `BUILD SUCCESSFUL in 7m 2s` (`118 actionable tasks: 38 executed, 80 up-to-date`) · `:app:testDebugUnitTest` **178/178** (`0` failures, `0` errors) · `:app:minifyBenchmarkWithR8` **PASS** |
| **Auditoría XML de marca** | `rg -n '>[^<]*Rustify' sharedUi/src/commonMain/composeResources app/src/main/res wear/src/main/res` | **PASS** — `0` coincidencias |
| **Cumplimiento modo claro** | `LightModeComplianceTest` + barrido Python | **PASS** — `0` literales no permitidos |

### Checklist manual recomendado en dispositivo Android físico
1. **Icono, splash y marca:** instalar el APK debug, comprobar el nuevo icono del cristal facetado amatista en launcher, app drawer, icono temático monocromo (Android 13+), splash `#000000` y ausencia de referencias visibles a "Rustify".
2. **Temas, modo claro y perfiles:** en *Ajustes → Apariencia*, alternar en caliente durante reproducción entre `Material You`, `Liquid Glass` (`RenderEffect` en API 31+ o fallback translúcido en API 29–30) y `Material Glass`, probar `Oscuro`/`Claro`/`Sistema`, guardar un perfil personalizado, restablecer y volver a aplicarlo sin cortes de audio.
3. **Legibilidad en modo claro:** recorrer Inicio, Búsqueda, Biblioteca, Álbum, Artista, Playlist, Cola, Descargas, Ajustes, Menús contextuales, Diálogos y el QR de `ToolsTogether` verificando contraste y ausencia de texto invisible.
4. **Reproductor, controles y periféricos:** probar Play/Pause, Aleatorio, Repetir, control de volumen, `MiniPlayer` (gesto deslizar + barra de progreso), notificación multimedia, pantalla de bloqueo, doble/triple pulsación de auriculares, rotación horizontal (recorte/notch) y reproducción en segundo plano.
5. **Carátulas animadas (HLS fMP4 / Canvas):** reproducir pistas con portada animada en Apple Music y/o sesión Spotify activa con Canvas; comprobar crossfade sin saltos de layout, pausa al pausar la canción, liberación al minimizar/bloquear (`ON_STOP`), pausa automática al activar **Ahorro de batería** o **Datos móviles**, y limpieza de caché desde *Ajustes → Carátulas animadas*.

---

## 3. Auditoría Completa de Rastros de Rustify (para Fase 2)

### 3.1 Recursos XML de texto (12 idiomas)
- **Total detectado:** **84 archivos XML** con **813 ocurrencias** visibles de `Rustify` dentro de cuerpos `<string>`.
- **Rutas afectadas:**
  - `sharedUi/src/commonMain/composeResources/values*/*.xml`: `strings.xml` (incluye **`app_name` = `Rustify` en los 12 idiomas**), `strings_diag.xml`, `strings_entity_menu.xml`, `strings_friends.xml`, `strings_practise.xml`, `strings_shared.xml`.
  - `app/src/main/res/values*/strings.xml`: cadenas nativas Android (batería, web player, Jam, offload, notificaciones, icono de inicio, Wear OS, diálogo de actualización).
  - `wear/src/main/res/values*/strings.xml`: revisar cualquier ocurrencia restante en Wear.
- **Acción en Fase 2:** Reemplazar únicamente texto visible en el cuerpo `<string>...</string>` (`Rustify` → `mjtify`), sin tocar claves `name="..."`. Se puede aprovechar como referencia el `stash@{0}` (`backup-xml-antes-fase-1`) tras revisarlo.

### 3.2 Literales `"Rustify"` en código Kotlin (21 archivos)
| Archivo | Líneas / hallazgo | Acción en Fase 2 |
| :--- | :--- | :--- |
| `sharedUi/.../ui/screens/SettingsRoot.kt` | L253–254 enlaces **Ko-fi** / **GitHub Sponsors** (`support_rustify`) del autor upstream; L338 etiqueta portapapeles `"Rustify"`; L614 `"Rustify ${platform.appVersion} 🦀"` | Retirar bloque de donaciones upstream (manteniendo crédito GPL-3.0 en `LICENSE`/`README.md`), cambiar portapapeles y pie de versión a `"mjtify"` |
| `sharedUi/.../ui/screens/LyricsCard.kt` | L159 `Text("Rustify", ...)` en tarjeta compartible PNG | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/screens/RecapDialog.kt` | L411 `Text("Rustify", ...)` en resumen musical | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/screens/TundleScreen.kt` | L290 `Text("Rustify", ...)` y L298 `"rustify_tundle_${game.number}.png"` | Cambiar a `"mjtify"` / `"mjtify_tundle_..."` |
| `app/.../ui/screens/SettingsScreen.kt` | L320 `StoragePart(..., name = "Rustify")` | Cambiar a `"mjtify"` |
| `app/.../update/AppUpdate.kt` | L211 `"rustify-update.apk"`, L236 `"The download is not signed with Rustify's key"` | Cambiar a `"mjtify-update.apk"` / `"mjtify's key"` |
| `app/.../watch/WatchSection.kt` | L31 `HOW = "https://github.com/PabloSoage/Rustify#on-a-wear-os-watch"` | Apuntar a `https://github.com/ML247g/mjtify` |
| `sharedUi/.../util/ProblemReport.kt` | L32 relay upstream `https://rustify-reports.nyohhira.es/`, L34 `NEW_ISSUE` a `PabloSoage/Rustify`, L48 `"Rustify ..."` | Vaciar `RELAY` (no enviar reportes al servidor upstream), apuntar issues a `ML247g/mjtify`, cambiar cabecera a `"mjtify"` |
| `sharedUi/.../metrics/SpotifyKeepUp.kt` | L42 `PLAYLIST_NAME = "Escuchado en Rustify"` | Cambiar a `"Escuchado en mjtify"` |
| `shared/.../dj/ChatActions.kt` | L35 prompt sistema `"You are the music assistant inside Rustify..."` | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/screens/DjSheets.kt` | L70 fallback `?: "Rustify"` | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/NowPlayingFiles.kt` | L69 `<title>Rustify</title>` | Cambiar a `<title>mjtify</title>` |
| `sharedUi/.../ui/FollowedSongs.kt` | L35 fallback `?: "Rustify"` | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/screens/SessionSheet.kt` | L179 `.ifBlank { "Rustify" }` | Cambiar a `"mjtify"` |
| `sharedUi/.../ui/screens/SettingsDataSection.kt` | L84 `"rustify-data.json"` y `"Rustify"` | Cambiar a `"mjtify-data.json"` / `"mjtify"` |
| `sharedUi/.../util/Pictures.kt` | L21 `.ifEmpty { "Rustify" }` | Cambiar a `"mjtify"` |
| Etiquetas portapapeles (`BlendScreen.kt:96`, `FriendsScreen.kt:332,333,362,503`, `HomeAssistantSection.kt:72`, `MyServerSection.kt:198`, `ToolsTogether.kt:81`) | `"Rustify"` como label de portapapeles | Cambiar a `"mjtify"` |
| Pruebas unitarias afectadas | `ProblemReportTest.kt:31`, `PicturesTest.kt:11`, `ChatActionsTest.kt:75` | Sincronizar aserciones |

### 3.3 Temas y recursos heredados
- `app/src/main/res/values/themes.xml` y `values-v31/themes.xml`: nombre de estilo `Theme.Rustify` (revisar actualización coordinada con `AndroidManifest.xml`).
- `sharedUi/.../ui/screens/SupportIcons.kt`: iconos Ko-fi / GitHub Sponsors del proyecto upstream.
- `sharedUi/.../ui/theme/Look.kt`: `Look.GREEN` (`0xFF1DB954`) heredado como paleta de origen (se conserva solo si `LookTest` lo exige o se actualiza junto con el test).
- `assets/screenshots/*.webp` y `.github/FUNDING.yml`: retirados en el cierre de Fase 6; `README.md` y `assets/screenshots/README.md` actualizados para `mjtify`.

### 3.4 Identificadores técnicos que **NO** deben renombrarse
Para garantizar cero regresiones de JNI, sesiones guardadas, backups y compatibilidad interna:
- `namespace = "com.varuna.rustify"` y paquetes Kotlin/Java/JNI (`com.varuna.rustify.*`).
- Nombres de archivos de preferencias/secretos (`rustify_settings`, `rustify_spotify_prefs`, `RustifyPrefs`, `rustify_secrets`, `rustify_log.txt`).
- Esquema de copia de seguridad `"rustify-backup"`, `rustify-backup.json` / `.enc.json`.
- Esquema URI `rustify://` y referencias CLI técnicas (`rustify-server`, `rustify-tui`, `rustify play`).
- Nombres de clases internas de servicio/puente (`RustifyForegroundService`, `RustifyJson`, `RustifyBackup`) y símbolos de `core_engine/`.

---

## 4. Problemas Visuales y de Arquitectura Detectados

1. **Áreas táctiles menores a `48.dp`:** En `MiniPlayer.kt:184`, el contenedor circular de Play/Pause mide **`38.dp`** (por debajo del mínimo de accesibilidad Android `48.dp`) y comparte fila con 4 controles en espacio ajustado.
2. **Recomposiciones innecesarias a 2 Hz en el reproductor:** `TrackScreen.kt:153` lee `audioPlayerService.shownState()` en la raíz del composable de pantalla completa; al actualizarse `positionMs` dos veces por segundo, provoca recomposición excesiva fuera de la barra de progreso y las letras. Debe aislarse con lambdas `() -> Long` o `derivedStateOf` únicamente donde se pinta el reloj.
3. **Controles acoplados / carencia en el reproductor:** En `TrackControls.kt`, **aleatorio y repetición** están fusionados en un único botón cíclico (`cyclePlaybackMode()`) sin mostrar ambos estados independientemente; no existe control de volumen dedicado y accesible desde la pantalla de reproducción.
4. **Acoplamiento del sistema visual:** `Look` es un singleton mutable con banderas sueltas (`accent`, `black`, `liquidGlass`) sin un contrato formal de `DesignTokens` (`CompositionLocal`) capaz de alternar limpiamente en caliente entre:
   - **Material You** (claro/oscuro + colores dinámicos del sistema + estilo expresivo)
   - **Liquid Glass** (refracción/blur Haze `2.3.0` en API 31+ y fallback translúcido eficiente en API < 31)
   - **Material Glass** (lenguaje propio cohesionado que combina estructura Material + profundidad translúcida)
5. **Colores literales dispersos:** Múltiples pantallas usan `Color.White`, `Color.Gray`, `Color.Black`, `0xFF555555` directamente en lugar de tokens semánticos del tema (impidiendo un modo claro correcto en `Material You` y verificación sistemática WCAG ≥ `4.5:1`).
6. **Organización de Ajustes:** Aunque ya existe búsqueda (`LocalSearch` sobre `SETTINGS_INDEX`) y 10 categorías, aún faltan **perfiles de apariencia guardables/restaurables**, revelación progresiva (básico / avanzado) y vista previa interactiva en vivo de los 3 sistemas visuales.

### Invariantes de seguridad visual a preservar en todas las fases
- **Nunca** aplicar blur/transparencia/`hazeSource` sobre `SurfaceView` (`TrackVideo`), `WebView` (`WebPlayerScreen`, `SpotifyLoginWebView`, `YtmLoginWebView`) ni MapLibre `MapView` (`TravelScreen`).
- Mantener oscuros los 3 gráficos DSP internos de `AudioLabScreen.kt` y el lienzo de constelación de `SoundsMap.kt`.
- Mantener estrictamente blanco el fondo del código QR en `ToolsTogether.kt`.
- Mantener `Visualizer.kt` y la exportación PNG sólida de `LyricsCard.kt`, `RecapDialog.kt` y `TundleScreen.kt`.

---

## 5. Plan Técnico Adaptado (Fases 2–6)

### Fase 2 — Rebranding y Eliminación Total de Rustify
- Aplicar reemplazo limpio en los **84 archivos XML** (evaluando `stash@{0}` `backup-xml-antes-fase-1`) y en los **21 archivos Kotlin** + 3 tests unitarios listados en §3.2.
- Analizar `logo/Gemini_Generated_Image_f5bd75da33dbbfd9.jpeg` y formalizar los tokens base de identidad (`mjtify` lavanda pastel `#C4B0FF`, obsidian `#1D1A25` / `#0E0C16`, escala tipográfica, radios y trazos).
- Validar con grep que existen `0` cadenas `"Rustify"` visibles al usuario en la UI, compilar y pasar pruebas contra `FUNCTIONAL_INVENTORY.md`.

### Fase 3 — Sistema de Diseño y Tres Temas Seleccionables
- Crear módulo/paquete de diseño centralizado en `sharedUi/.../ui/theme/design/` con `DesignTokens` inmutables (`ColorTokens`, `TypeTokens`, `ShapeTokens`, `SpaceTokens`, `SurfaceTokens`, `MotionTokens`), `ThemeMode` (`MATERIAL_YOU`, `LIQUID_GLASS`, `MATERIAL_GLASS`), `BrightnessMode` (`SYSTEM`, `DARK`, `LIGHT`) y `CompositionLocalProvider`.
- Implementar los tres sistemas completos sobre el mismo contrato de componentes (`MjtSurface`, `MjtCard`, `MjtButton`, `MjtChip`, `MjtSheet`, `MjtDialog`, `MjtTopBar`, `MjtDock`):
  - **Material You:** M3 Expressive con colores dinámicos en Android 12+ y soporte claro/oscuro real.
  - **Liquid Glass:** Haze `2.3.0` (`RenderEffect` / shader) en API 31+ y fallback translúcido liviano en API 29–30.
  - **Material Glass:** identidad híbrida propia con capas semitransparentes estructuradas y acentos calibrados.
- Selector de tema con **vista previa interactiva** en Ajustes, cambio inmediato sin interrumpir Media3 y persistencia automática en `KeyValueStore`.
- Validar contraste WCAG ≥ `4.5:1` y ausencia de parpadeos.

### Fase 4 — Reinvención del Reproductor, Controles, Minirreproductor y Letras
- Rediseñar `TrackScreen.kt`, `TrackControls.kt`, `TrackButtons.kt`, `TrackSeekBar.kt` con portada protagonista y fondo adaptativo a los colores extraídos de la carátula.
- Aislar lectura de `positionMs` para eliminar recomposiciones 2 Hz del árbol raíz.
- Controles Play/Pause animados con área táctil clara, **botones independientes** de aleatorio y repetición (respetando la máquina de estados del motor Rust), control de volumen accesible y áreas táctiles ≥ **`48.dp`** en todos los controles del reproductor y del `MiniPlayer.kt`.
- Reconstruir `MiniPlayer.kt` como componente compacto propio y alineado (carátula, título, artista, play/pause `≥ 48.dp`, siguiente, progreso integrado y gestos).
- Mejorar `TrackLyrics.kt` (resaltado, autoscroll, traducciones y estilo adaptado a los 3 temas; estáticas limpias cuando no existan timestamps reales).

### Fase 5 — Módulo Aislado de Carátulas Animadas
- Crear paquete aislado (`animatedartwork/` en `shared/` + implementación Android/UI en `app/` y `sharedUi/`).
- Investigar viabilidad legítima y pública de **Apple Music Animated Artwork** (referencia arquitectónica: `SimpMusic`) y **Spotify Canvas** (solo cuando sea autorizado/disponible; documentar cualquier restricción real sin simular).
- Orden de prioridad estricto: 1) Apple Music Animated Artwork, 2) Spotify Canvas, 3) carátula estática HQ, 4) imagen alternativa.
- Caché local acotada, transición progresiva desde portada estática sin saltos de layout, liberación de decodificador cuando `TrackDetail` no esté visible.
- Ajustes reales en categoría **Carátulas**: habilitar/deshabilitar fuentes, modo automático, restricción en datos móviles, respeto al ahorro de batería y gestión de caché.

### Fase 6 — Ajustes, Resto de Pantallas y Cierre de Calidad
- Rediseñar Ajustes con revelación progresiva (básico / avanzado), subcategorías claras (**Apariencia**, **Personalización**, **Reproductor**, **Carátulas**, **Audio**, **Biblioteca**, **Integraciones**, **Sistema**) y **perfiles de apariencia** guardables, restaurables y restablecibles.
- Migrar colores literales restantes en todas las pantallas (Inicio, Biblioteca, Búsqueda, Detalle, Historial, Favoritos, Cola, Descubrimiento, DJ, Herramientas, Amigos, YTM, diálogos, estados vacíos y de carga) a `DesignTokens`.
- Optimización final Android (edge-to-edge, áreas seguras, pantallas pequeñas/grandes, orientación, memoria y recomposiciones).
- Auditoría línea por línea de [`FUNCTIONAL_INVENTORY.md`](FUNCTIONAL_INVENTORY.md), compilación completa (`assembleRelease` + `testDebugUnitTest` + `minifyBenchmarkWithR8` + `cargo test` + `cargo clippy`) y reporte final honesto separando lo verificado en host de lo pendiente en hardware físico.

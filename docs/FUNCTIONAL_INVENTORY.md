# FUNCTIONAL_INVENTORY.md — Inventario Funcional y Checklist de No-Regresión

> **Versión base auditada:** `mjtify v6.2.2` (`applicationId = com.mjtify.app`, `namespace = com.varuna.rustify`) · Rama `mjtify` · Commit `23391b5a` · `minSdk 29` / `targetSdk 37` / `compileSdk 37.1`.
>
> **Propósito:** Fuente única de verdad para validar **cero regresiones funcionales** al cierre de cada fase (Fases 2–6), según [`GEMINI.md`](../GEMINI.md) y [`PRODUCT_SPEC.md`](PRODUCT_SPEC.md).

**Leyenda de verificación:**
- **Base (F1):** presente y verificado en código en commit `23391b5a` (`[x]`).
- **F2–F6:** marcar `[x]` únicamente tras compilar y validar la fase correspondiente.
- **Estado F3/F4/F6:** `[x]` verificado en código, pruebas automatizadas (`cargo test`, `clippy`, `:shared:desktopTest`, `:sharedUi:desktopTest`, `:app:testDebugUnitTest`, `LightModeComplianceTest`, `DesignTokensTest`, `LanguagesTest`), compilación `:app:assembleDebug` y minificación `:app:minifyBenchmarkWithR8`. La comprobación táctil/visual en hardware Android real se recoge en el checklist final de `IMPLEMENTATION_PLAN.md`.

---

## 1. Pantallas y Rutas de Navegación (`Navigation.kt`)

Definidas en `sharedUi/src/commonMain/kotlin/com/varuna/rustify/Navigation.kt` y montadas en `RustifyApp.kt` (barra inferior móvil / `NavigationRail` en horizontal y TV).

| ID | Ruta `Screen` | Archivo principal | Base (F1) | F2 | F3 | F4 | F6 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| N01 | `Home` | `HomeScreen.kt`, `HomeAgain.kt` | [x] | [x] | [x] | [x] | [x] |
| N02 | `Search` | `SearchScreen.kt`, `SearchEmptyState.kt` | [x] | [x] | [x] | [x] | [x] |
| N03 | `Library` | `LibraryScreen.kt`, `LibraryLists.kt`, `LibraryLocalMusic.kt` | [x] | [x] | [x] | [x] | [x] |
| N04 | `NewReleases` | `NewReleasesScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N05 | `PlaylistDetail` | `PlaylistScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N06 | `AlbumDetail` | `AlbumScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N07 | `ArtistDetail` | `ArtistScreen.kt`, `ArtistAboutSection.kt` | [x] | [x] | [x] | [x] | [x] |
| N08 | `ArtistAllSongs` | `ArtistAllSongsScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N09 | `TrackDetail` | `TrackScreen.kt`, `TrackControls.kt`, `TrackButtons.kt`, `TrackSeekBar.kt` | [x] | [x] | [x] | [x] | [x] |
| N10 | `RadioDetail` | `RadioScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N11 | `YtmSearch` | `YtMusicScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N12 | `YtmAlbumDetail` | `YtMusicScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N13 | `YtmArtistDetail` | `YtMusicScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N14 | `YtmPlaylistDetail` | `YtMusicScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N15 | `YtmLocalPlaylistDetail` | `YtMusicScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N16 | `Settings` | `SettingsRoot.kt` + secciones `Settings*.kt` + `app/.../SettingsScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N17 | `WebPlayer` | `app/.../webplayer/WebPlayerScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N18 | `Downloads` | `DownloadsScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N19 | `CustomDownload` | `CustomDownloadScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N20 | `LogViewer` | `LogViewerScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N21 | `NanoChat` | `NanoChatScreen.kt`, `app/.../dj/NanoChatModel.kt` | [x] | [x] | [x] | [x] | [x] |
| N22 | `AudioLab` | `AudioLabScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N23 | `Metrics` | `MetricsScreen.kt`, `MetricsCharts.kt`, `ListeningCalendar.kt`, `GenresCard.kt`, `SpotifyPlaysCard.kt` | [x] | [x] | [x] | [x] | [x] |
| N24 | `SmartPlaylists` | `SmartPlaylistsScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N25 | `Blend` | `BlendScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N26 | `Friends` | `FriendsScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N27 | `Sounds` | `SoundsScreen.kt`, `SoundsMap.kt`, `SoundsScene.kt` | [x] | [x] | [x] | [x] | [x] |
| N28 | `Stations` | `FeedScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N29 | `Podcasts` | `FeedScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N30 | `PodcastDetail` | `FeedScreens.kt` | [x] | [x] | [x] | [x] | [x] |
| N31 | `ImportPlaylist` | `ImportPlaylistScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N32 | `WhatSong` | `WhatSongScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N33 | `Guess` | `GuessScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N34 | `Minigames` | `TundleScreen.kt` / menú de minijuegos | [x] | [x] | [x] | [x] | [x] |
| N35 | `Tools` | `ToolsScreen.kt`, `ToolsMove.kt`, `ToolsShelf.kt`, `ToolsSound.kt`, `ToolsTogether.kt` | [x] | [x] | [x] | [x] | [x] |
| N36 | `Tundle` | `TundleScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N37 | `MatchEditor` | `MatchEditorScreen.kt` | [x] | [x] | [x] | [x] | [x] |
| N38 | `Dj` | `DjScreen.kt`, `DjSheets.kt` | [x] | [x] | [x] | [x] | [x] |
| N39 | `Travel` / `TravelWithDestination` | `TravelScreen.kt`, `app/.../travel/AndroidTravelPlatform.kt` | [x] | [x] | [x] | [x] | [x] |

*(39 casos `Screen` distintos si se cuentan `Travel` y `TravelWithDestination`, `38` destinos sin contar la variante con destino; 40 si se incluye `OnboardingScreen`.)*

### Superficies modales y globales fuera de `Screen`
- [x] `OnboardingScreen.kt` (primer arranque: conectar Spotify, YouTube Music u omitir sin muro de login)
- [x] `CommandPalette.kt` (búsqueda rápida por pulsación larga en Search / `Ctrl+K`)
- [x] `RecapDialog.kt` (resumen musical anual y exportación de tarjeta)
- [x] `UpdateDialog.kt` (diálogo de actualización con selección de instalador y barra de progreso)
- [x] `CrashPrompt` / `ReportProblemDialog` (`ReportProblem.kt`)
- [x] `TrackSelection.kt` / `SelectionBar` (selección múltiple con retroceso dedicado)
- [x] `OfflineBanner`, `PlayingElsewhereNotice`, `ResumedNotice` (`RustifyApp.kt`)
- [x] `CarScreen.kt` (interfaz simplificada de coche)
- [x] `PractiseScreen.kt` / `TunerScreen.kt` / `ChordDiagram.kt` / `StandSongs.kt` / `ChapterBar.kt` / `Visualizer.kt`
- [x] `SpotifyLoginWebView.kt` y `YtmLoginWebView.kt` (`allowFileAccess = false`, `allowContentAccess = false`)
- [x] Deep links y accesos directos (`ShortcutTarget`: `resume`, `search`, `dj`, `whatsong`; `NOW_PLAYING`, `track:`, `album:`, `playlist:`, `artist:`, `ytm*`, `geo:` / enlaces de Google Maps)

---

## 2. Reproductor Completo, Minirreproductor, Cola y Letras

### Minirreproductor (`MiniPlayer.kt`, `MiniSeekBar.kt`)
- [x] Carátula, título con marquee (`bouncingMarquee`), artista / emisora en vivo (`Feeds.onAir`)
- [x] Barra de progreso interactiva superior con lectura de tiempo durante arrastre (`dragMs`)
- [x] Botón de favorito (`SpotifyLikeButton` / `TrackFavorites`)
- [x] Controles anterior, play/pause (con spinner de buffering), siguiente
- [x] Gesto horizontal de deslizar para cambiar de canción (`swipeSong` con háptica y respeto RTL)
- [x] Toque para abrir `Screen.TrackDetail`

### Reproductor completo (`TrackScreen.kt`, `TrackControls.kt`, `TrackButtons.kt`, `TrackSeekBar.kt`, `TrackVideo.kt`)
- [x] Carátula protagonista / video de fondo (`TrackVideo.kt`, `SurfaceView`)
- [x] Navegación directa a álbum, artista y búsqueda de título en radio en vivo
- [x] Botón Play/Pause con estado de buffering y arco de progreso (`bufferPercent`)
- [x] Botones anterior y siguiente (anterior reinicia en primera pista vía motor Rust)
- [x] Modo aleatorio / repetición (`cyclePlaybackMode()`)
- [x] Selector de fuente alternativa / mapeo de YouTube (`YouTubeMappingDialog.kt`, indicador cuando reproduce archivo local)
- [x] Botón de cambio de mood de DJ cuando hay sesión DJ activa (`djServices.djNext()`)
- [x] Acceso a hoja de cola (`TrackQueueSheet.kt`) y panel de letras (`LyricsOpen.shown`)
- [x] Temporizador de apagado, velocidad/tono, repetición A-B, descarga, favorito y menú de opciones (`TrackOptionsMenu.kt`)
- [x] Banner de error de reproducción bajo los controles (no tapa barra ni botones)
- [x] Botón de retroceso y `Swipe`/gestos de sistema

### Cola de reproducción (`TrackQueueSheet.kt`)
- [x] Lista de cola con reordenamiento arrastrando (`sh.calvin.reorderable`)
- [x] Eliminar pista con deshacer, limpiar, saltar a elemento
- [x] Guardar cola actual como lista/cola guardada y cargar colas guardadas
- [x] Inicio rápido de sesión Jam desde la cola

### Letras y karaoke (`TrackLyrics.kt`, `LyricsCard.kt`, `LyricsTimer.kt`, `KaraokeParts.kt`, `KaraokeScore.kt`)
- [x] Letras locales (`.lrc` e incrustadas), Spotify y LRCLIB (prioridad configurable)
- [x] Sincronización por línea y por palabra (únicamente cuando existen timestamps reales)
- [x] Letras estáticas limpias cuando no hay timestamps
- [x] Vista a pantalla completa (`LyricsFullScreen`)
- [x] Romanización en el dispositivo (`core_engine/src/romanize.rs`)
- [x] Traducción offline con ML Kit (`LyricsTranslator.kt`, caché `KeptTranslations.kt`)
- [x] Ajuste de desfase temporal (`showLyricsOffsetDialog`) y sincronizador manual (`LyricsTimer.kt`)
- [x] Tarjeta compartible de letras en PNG (`LyricsCard.kt`)
- [x] Modo karaoke con separación vocal local (`rten` / SCNet) y puntuación (`KaraokeScore.kt`)

### Menús contextuales y diálogos de pista/entidad
- [x] `TrackOptionsMenu.kt`: favorito, añadir a playlist (`PlaylistPicker.kt`), añadir a cola, ir a radio, ver YouTube, editar etiquetas (`EditTagsDialog.kt`), créditos (`TrackCreditsDialog.kt`), ajustar BPM, desfase de letras, compartir, descargar, `SessionSheet.kt`, `SongWaySheet.kt`, `Diary.kt`, `GoesWith.kt`
- [x] `EntityOptionsMenu.kt`: acciones para álbumes, artistas y playlists
- [x] `LibraryLists.kt` / `SearchScreen.kt`: gesto de deslizar a la derecha (`SwipeToDismissBox`) para añadir a la cola

---

## 3. Categorías y Opciones de Ajustes (`SettingsRoot.kt`, `SettingsIndex.kt`, `app/.../SettingsScreen.kt`)

| Categoría (`SettingsSlot`) | Opciones / secciones verificadas | Base (F1) |
| :--- | :--- | :---: |
| **`LOOK`** (Apariencia) | Idioma (12 + sistema), color de acento (lavanda, verde, azul, etc., portada, sistema), fondo negro OLED, interruptor Liquid Glass (`Look.liquidGlass`), luces (`SettingsLights.kt`), icono de pantalla de inicio (`HomeIconSection.kt`) | [x] |
| **`PLAYBACK`** (Reproducción) | Autoplay radio, unión de canciones (`SongJoiner`), insights de canción, fade de pausa, saltar silencio, solo música, botón anterior siempre retrocede, shuffle por álbum, shuffle justo, vibración al ritmo (`BeatPulse`), lista de bloqueo, alarma musical (`SettingsAlarm.kt`) | [x] |
| **`SOUND`** (Sonido) | Normalizar volumen, ReplayGain, ecualizador, AutoEq, convolución/impulso, herramientas estéreo, reverberación, Audio Offload, Bit-Perfect USB | [x] |
| **`DJ`** (DJ IA) | Proveedor de DJ (local/API/heurístico/Gemini Nano), voz TTS, prompts (`SettingsDjSection.kt`, `NanoModelPanel.kt`) | [x] |
| **`SOURCES`** (Fuentes) | Orden de backends de audio, add-ons, plugins WASM (`PluginsSection.kt`), música local SAF, carpetas WebDAV (`DavFolder.kt`), proveedores de letras (orden + Musixmatch/Genius/PetitLyrics), Invidious, Deezer (desactivado por defecto), Subsonic/Navidrome/Jellyfin, Spotify WebPlayer + Adblock | [x] |
| **`DOWNLOADS` / `STORAGE`** | Carpeta de descargas, descarga personalizada por URL, descargas inteligentes (`SettingsSmartDownloads.kt`), modelo karaoke, almacenamiento y caché (`SettingsCacheSections.kt`, `SettingsStorageSections.kt`) | [x] |
| **`ACCOUNTS`** (Cuentas) | Sesión Spotify (iniciar/cerrar), cuenta YouTube Music (`SettingsYtmAccount.kt`), ListenBrainz, Last.fm, Discord status, archivos OBS Now Playing | [x] |
| **`DEVICES`** (Dispositivos y social) | Mis dispositivos (`MyDevicesScreen.kt`), Amigos (`FriendsScreen.kt` / Nostr), Jam (`JamSection.kt` / MQTT), Casting Chromecast/DLNA (`CastingSection.kt`), Mi servidor (`MyServerSection.kt`), Home Assistant, órdenes Tasker/MacroDroid (`OrderReceiver.kt`), Wear OS (`WatchSection.kt`) | [x] |
| **`BACKUP`** (Copia y datos) | Google Drive Sync (OAuth PKCE, `DriveSyncSection.kt`), datos locales, exportación/restauración JSON sin secretos (`SettingsDataSection.kt`), datos avanzados y editor de coincidencias | [x] |
| **`ADVANCED`** (Avanzado) | Estadísticas, minijuegos, editor de coincidencias, NanoChat, Audio Lab, Herramientas, diagnóstico y logs (`SettingsDiagnosticsSection.kt`, `LogViewerScreen.kt`), inspector de hash Spotify, optimización de batería (`BatteryOptimization.kt`), enlaces/wrapper (`rustify://`), reporte de problema (`ReportProblem.kt`), actualización (`AppUpdate.kt`), huevo de pascua en `VersionLine` | [x] |
| **Búsqueda en Ajustes** | `LocalSearch` sin acentos sobre `SETTINGS_INDEX` + `shell.settingsIndex()` + `MENU` | [x] |

---

## 4. Motor de Audio, Núcleo Rust e Integraciones Nativas Android

### Motor Android (`app/`)
- [x] `AudioPlayerService`: Media3 ExoPlayer `1.11.1`, `SimpleCache`, Audio Focus, `AudioOffload`, `BitPerfect` USB (Android 14+), `DisconnectResume` Bluetooth, `AudioTap`, `VoiceBack`, `PositionSanity`, `SilentPause`, `TransitionFade`, `PauseFade`, `SkipSilence`, `SongJoiner`
- [x] `RustifyForegroundService` (`MediaLibraryService`): notificación multimedia, controles en pantalla de bloqueo, Android Auto (`automotive_app_desc.xml`)
- [x] `HeadsetButton`: doble y triple pulsación en auriculares
- [x] `AlarmReceiver`: alarmas musicales
- [x] `PlayerWidget` (Glance): widget de pantalla de inicio
- [x] Quick Settings Tiles: `PlaybackTileService`, `WhatSongTileService`
- [x] `AppShortcuts`: accesos directos del lanzador
- [x] `wear/` + `WatchDesk` / `WatchSongWorker`: Wear OS Data Layer (sincronización de reproducción, letras y audio offline)
- [x] `DownloadManager` / `DownloadWorker` / `YtDlpAudioSource` / `CustomDownload`: descargas en segundo plano (`youtubedl-android 0.18.1` + FFmpeg audio-only)
- [x] `AppUpdate` + `UpdateDialog`: auto-actualizador contra `ML247g/mjtify` con verificación SHA-256 y firma criptográfica del APK
- [x] `AndroidTravelPlatform`: MapLibre GL (`android-sdk-opengl 13.8.0`) + OSRM + Nominatim
- [x] `WebPlayerController` / `AdblockFilters`: reproductor web Spotify con motor `adblock-rust`
- [x] `LocalLyrics`, `LyricsTranslator` (ML Kit), `LocalDjProvider` / `NanoChatModel` (Gemini Nano AICore)
- [x] `KeystoreSecrets`: cifrado de secretos en Android

### Núcleo Rust (`core_engine/`) y Lógica Compartida (`shared/`)
- [x] Puente **JNI** (`jni_bridge.rs` ↔ `JniCore.kt`) y **C ABI** (`ffi.rs` / `rustify.h`)
- [x] Servidor loopback HTTP `127.0.0.1:0` con token efímero por proceso y proxy de descifrado Deezer
- [x] Casting LAN aislado por sesión (`server/lan.rs`)
- [x] Clientes híbridos Spotify (GraphQL/REST) y YouTube/YTM (`rustypipe` vendored)
- [x] Matching, parseo de enlaces (`TrackRef`), búsqueda sin acentos (`search/`), reductor de cola (`player/`), métricas (`metrics/`)
- [x] DSP / FFT / ONNX (`rten 0.28`: SCNet karaoke + `musicnn` feel), sandbox WASM (`wasmi 2.0`), adblock (`adblock 0.13`)
- [x] Internacionalización completa en **12 idiomas** (`en`, `es`, `pt`, `fr`, `de`, `it`, `pl`, `tr`, `id`/`in`, `ru`, `ja`, `zh`)

---

## 5. Ronda de Pulido Visual y Funcional (Decisiones Explícitas del Usuario)

### Retiradas / cambios de comportamiento autorizados explícitamente por el usuario
- [x] **Barra de volumen en pantalla eliminada (`TrackScreen` / `TrackControls`)**: retirada `TrackVolumeBar` de la interfaz del reproductor abierto para limpiar la pantalla; el volumen continúa controlándose mediante los botones físicos del dispositivo.
- [x] **Inicio de canciones siempre desde `0:00`**: eliminada la reanudación automática a mitad de pista al volver a abrir o reproducir canciones (`AudioPlayerService.applySavedState`, `AudioPlayerService.playTrack`, `Navigation.resumeContinueListening`, `QueuePlayer.restore` y `QueuePlayer.play`). La cola, orden, `shuffle`, `repeat` y preferencias se conservan intactas.

### Nuevas mejoras y ajustes verificados
- [x] **Minirreproductor (`MiniPlayer.kt` + `MjtComponents.kt`)**: `MjtDock` aplica `.clip(continuous)` en `Liquid Glass` y `MiniPlayer` añade margen horizontal proporcional a `tokens.shapes.dockRadius` para que `MiniSeekBar` nunca sobresalga por las esquinas redondeadas.
- [x] **Personalización avanzada de `Liquid Glass` (`ThemeModels.kt`, `ThemeEngine.kt`, `DesignTokensFactory.kt`, `SettingsAppearance.kt`)**: 5 controles persistentes con vista previa en vivo y botón de restablecimiento (desenfoque `8–36 dp`, opacidad `42%–92%`, brillo de borde `0%–100%`, tinte de superficie `0%–38%` y radio de esquinas `12–32 dp`), garantizando contraste WCAG ≥ 4.5:1 incluso en extremos y fallback seguro en API < 31.
- [x] **Estilos de barra de progreso (`TrackSeekBar.kt`, `SettingsRoot.kt`)**: 5 opciones seleccionables y persistentes con vista previa en Ajustes → Reproducción (`CLASSIC`, `MINIMAL`, `CAPSULE`, `SQUIGGLY` animada estilo Material 3 Expressive, y `WAVEFORM` reactiva).
- [x] **Solo Audio vs. Video + transición rápida (`TrackScreen.kt`, `TrackVideo.kt`, `AndroidAppServices.kt`, `AudioPlayerService.kt`)**: sonda rápida no bloqueante vía Rust InnerTube (`resolveVideoFromCore`) con caché LRU en memoria (20 min TTL) y fallback a `yt-dlp`; la pestaña Video queda **totalmente oculta** en pistas solo audio; cambio atómico `exoPlayer.setMediaSource(mediaSource, pos)` reutilizando ExoPlayer; video centrado en el área multimedia con `TextureView` y bordes redondeados sin Haze encima.
- [x] **Letras animadas sobre la portada + fondo dinámico (`TrackScreen.kt`, `TrackLyrics.kt`)**: transición fluida `AnimatedContent` entre portada y letras sincronizadas directamente en el hueco de la carátula; escala con resorte, opacidad jerárquica, desenfoque suave en líneas inactivas (API 31+) y máscara de fundido en bordes; fondo dinámico animado de gradientes radiales derivado del color de portada (`TrackDynamicBackdrop`); letras estáticas honestas cuando no existen timestamps reales.
- [x] **Localización completa**: 15 nuevas claves añadidas en los **12** idiomas (`values`, `es`, `pt`, `fr`, `de`, `it`, `pl`, `tr`, `id`, `ru`, `ja`, `zh`) sin marcas visibles de Rustify.

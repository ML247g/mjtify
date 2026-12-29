# SPEC.md — Especificación Técnica y Funcional

> **Estado base verificado:** Repositorio `PabloSoage/Rustify`, rama `main`, commit `ad15806e` (`app 6.2.0b` / `core_engine 6.2.0`).

---

## 1. Visión del Producto y Objetivos

### Visión
Construir **mjtify**, una versión personalizada de **Rustify** que parta directamente del código fuente existente del repositorio original, ofreciendo una experiencia unificada de reproducción musical en Android (y manteniendo compatibilidad con la base multiplataforma) sobre múltiples fuentes de audio y bibliotecas, **conservando íntegramente la interfaz visual original de Rustify**.

### Objetivos principales
1. **Reutilización máxima**: Aprovechar el motor Rust (`core_engine/`), la capa compartida Kotlin Multiplatform (`shared/`), la interfaz Compose Multiplatform (`sharedUi/`) y el reproductor Android Media3 (`app/`).
2. **Conservación estricta de la interfaz**: Mantener intactos el diseño, pantallas, navegación, paleta de colores, tipografía, animaciones y experiencia de usuario actuales.
3. **Estabilidad y mantenibilidad**: Auditar, estabilizar y personalizar la aplicación sin introducir regresiones ni deuda arquitectónica.
4. **Control y privacidad del usuario**: Sin telemetría ni anuncios; los datos, historial, caché y copias de seguridad permanecen bajo control del usuario.

---

## 2. Clasificación de Funcionalidades (Real vs. Propuesto)

Esta especificación separa explícitamente cuatro categorías para evitar confundir código existente con trabajo futuro:

| Etiqueta | Significado |
| :--- | :--- |
| **[EXISTENTE]** | Implementado y verificado en el código fuente del commit `ad15806e`. |
| **[MEJORA REQUERIDA]** | Existe en el repositorio, pero presenta fragilidad, límites documentados o necesidad de estabilización/ajuste para la versión personalizada. |
| **[PROPUESTA FUTURA]** | No implementado actualmente; contemplado para fases posteriores según decisión del propietario del proyecto. |
| **[PENDIENTE DE INVESTIGACIÓN]** | Requiere pruebas en hardware real, verificación de APIs externas o definición de producto antes de implementarse. |

---

## 3. Requisito No Negociable: Conservación de la Interfaz

**Estado:** **[EXISTENTE — CONSERVACIÓN OBLIGATORIA]**

La interfaz actual implementada en `sharedUi/src/commonMain/kotlin/com/varuna/rustify/ui/` constituye la identidad del producto y debe conservarse:
- **Pantallas troncales**: `HomeScreen.kt`, `SearchScreen.kt`, `LibraryScreen.kt`, `PlaylistScreen.kt`, `AlbumScreen.kt`, `ArtistScreen.kt`, `ArtistAllSongsScreen.kt`, `TrackScreen.kt`, `TrackQueueSheet.kt`, `TrackLyrics.kt`, `MiniPlayer.kt`, `SettingsRoot.kt`, `YtMusicScreen.kt`, `DownloadsScreen.kt`, `MetricsScreen.kt`.
- **Navegación**: Pila manual reactiva con `SnapshotStateList<Screen>` y `rememberSaveableStateHolder()` definida en `Navigation.kt` y `RustifyApp.kt`, con `NavigationBar` en pantallas compactas y `NavigationRail` en pantallas anchas / Android TV.
- **Identidad visual**: `RustifyTheme` (`Theme.kt`), `Color.kt`, `Look.kt` (acento verde `#1DB954` por defecto, selector de 10 acentos, modo portada dinámica `COVER`, modo sistema `SYSTEM`, fondo `#121212` o negro OLED `#000000`), `SHAPES` y `Type.kt`.
- **Prohibiciones**: Queda prohibido rediseñar pantallas, sustituir Compose Multiplatform, eliminar controles o componentes visuales, alterar colores/tipografía arbitrariamente o degradar la experiencia a una UI genérica.

---

## 4. Usuarios y Casos de Uso

### Perfiles de usuario
1. **Oyente sin cuenta**: Busca y reproduce canciones inmediatamente usando catálogo público (Spotify anónimo / YouTube Music), radio, podcasts o archivos locales sin iniciar sesión.
2. **Oyente con biblioteca conectada**: Conecta su cuenta de Spotify (`sp_dc`) y/o YouTube Music (cookies) para acceder a playlists, canciones guardadas, álbumes, artistas seguidos y sincronización de biblioteca.
3. **Usuario avanzado / audiófilo / músico**: Utiliza cola avanzada, letras sincronizadas con traducción/karaoke, ecualizador/AutoEq, análisis de audio, servidor propio Subsonic/Navidrome/Jellyfin o `rustify-server`.

### Casos de uso clave
- Reproducir una pista desde Home, Búsqueda, Biblioteca, Álbum, Playlist, Artista o deep link (`open.spotify.com`, `music.youtube.com`, `rustify://`, enlaces wrapper `https://<host>/r/?s=...`).
- Gestionar la cola de reproducción: añadir a la cola, reordenar mediante drag-and-drop, deshacer borrado, activar shuffle/repeat, guardar y cambiar entre colas guardadas.
- Consultar letras sincronizadas línea a línea o palabra por palabra, traducirlas en el dispositivo, cambiar de proveedor por canción o activar karaoke.
- Continuar reproduciendo en segundo plano con controles en notificación, pantalla de bloqueo, auriculares Bluetooth, Android Auto o dispositivos Cast (DLNA/Chromecast).
- Descargar pistas/álbumes/playlists para reproducción sin conexión y respaldar/exportar datos de usuario.

---

## 5. Requisitos Funcionales por Subsistemas

### 5.1 Sistema de Autenticación
- **Spotify (`sp_dc` + token Web Player)** — **[EXISTENTE]** / **[MEJORA REQUERIDA]**:
  - En Android, `SpotifyLoginWebView.kt` captura la cookie `sp_dc` mediante WebView con cookies de terceros habilitadas, soporte multiventana y ajuste de User-Agent/Client Hints (`androidx.webkit`).
  - `core_engine/src/spotify/client.rs` y `web_player.rs` intercambian `sp_dc` por un token de acceso usando `totp-rs` contra `open.spotify.com` (interfaz interna del Web Player, no OAuth oficial de Spotify).
  - Soporta **inicio de sesión optimista** (`RustifyApp.kt`): si existe sesión guardada, abre la app inmediatamente con caché local y refresca el token en segundo plano.
  - Operaciones de catálogo público (`PUBLIC_GQL_OPERATIONS` en `client.rs`) funcionan con token anónimo sin cuenta.
  - *Mejora requerida*: Alta sensibilidad a cambios en los hashes GraphQL persistidos, cliente web y validaciones anti-WebView de Spotify.
- **YouTube Music (cookies de sesión)** — **[EXISTENTE]** / **[MEJORA REQUERIDA]**:
  - `YtmLoginWebView.kt` y `core_engine/src/youtube/account.rs` (firma SHA-1 `SAPISIDHASH` y `rustypipe` con feature `userdata`). Incluye renovación silenciosa vía perfil persistente de WebView (`refreshYtmCookie`).
- **Google Drive Sync (OAuth PKCE)** — **[EXISTENTE]** / **[MEJORA REQUERIDA]**:
  - `AndroidDriveAuth.kt` (Play Services, solo para firma oficial) y `AppAuthDriveAuth.kt` (AppAuth RFC 8252 + PKCE con credenciales en `local.properties`: `drive_appauth_client_id` / `drive_appauth_client_secret`).
  - *Mejora requerida*: En una versión personalizada con nueva firma, el propietario debe configurar su propio cliente OAuth en Google Cloud para habilitar Drive Sync.

### 5.2 Biblioteca Musical y Búsqueda
- **Biblioteca unificada (`LibraryScreen.kt`)** — **[EXISTENTE]**:
  - Canciones guardadas, playlists, álbumes y artistas de Spotify (con escritura diferida sin conexión en `PendingLibrary.kt`).
  - Biblioteca local de YouTube Music (`YtMusicRepository.kt`) y playlists locales (`LocalLibrary.kt`).
  - Escaneo de música local vía Storage Access Framework (`AndroidLocalMusicScanner.kt`), carpetas WebDAV (`dav.rs`), lectura/edición de etiquetas con `lofty` (`audio/tags.rs`), importación/exportación M3U y CSV (`playlists.rs`).
  - Ordenación por reproducción reciente, fecha de añadido o A–Z; elementos fijados en Home (`Pins.kt`); marcas de canciones ya escuchadas (`listened/`).
- **Búsqueda y descubrimiento (`SearchScreen.kt`, `core_engine/src/search/mod.rs`)** — **[EXISTENTE]**:
  - Búsqueda de catálogo Spotify y YouTube Music, búsqueda dentro de playlists (`Find in a playlist`), índice local en Rust con plegado de acentos y orden libre de palabras (`bjork` -> *Björk*).
  - Paleta de comandos global (`CommandPalette.kt`), historial de búsquedas recientes, categorías/géneros, novedades (`NewReleasesScreen.kt`) y "Continuar escuchando" (`ContinueListening.kt`).

### 5.3 Reproducción y Cola de Reproducción
- **Reproductor Android (`AudioPlayerService.kt`)** — **[EXISTENTE]**:
  - Basado en **AndroidX Media3 ExoPlayer `1.11.1`** con caché de disco configurable (`SimpleCache`, por defecto 500 MB repartido 70% audio / 30% portadas) y reintentos automáticos con backoff y re-resolución de URL expiradas.
  - Reductor determinista de cola en Rust (`core_engine/src/player/mod.rs`), incluyendo umbral de reinicio de pista en "anterior" (`PREVIOUS_RESTART_THRESHOLD_MS`).
  - Cola de usuario prioritaria (`userQueue`), reordenamiento arrastrando (`reorderable`), deshacer borrado (`undoRemoval`), colas guardadas (`SavedQueues.kt`), shuffle justo (`FairShuffle.kt`), shuffle por álbum (`AlbumShuffle.kt`), radio automática al finalizar la cola (`AUTOPLAY_RADIO_KEY`).
  - Procesamiento y efectos: normalización de volumen (loudness YouTube / ReplayGain `audio/replaygain.rs`), ecualizador (`EqualizerController.kt`), AutoEq por dispositivo (`AutoEqController.kt`), reverberación (`Reverb.kt`), herramientas estéreo (`StereoTools.kt`), crossfade/transiciones (`TransitionFade.kt`, `PauseFade.kt`), repetición A-B (`AbRepeat.kt`), saltar silencio (`SkipSilence.kt`), velocidad/tono (`PlaybackSpeed.kt`), temporizador de sueño (`SleepTimer.kt`), Audio Offload DSP (`AudioOffload.kt`) y Bit-Perfect USB en Android 14+ (`BitPerfect.kt`).
  - Modos adicionales existentes: Canvas de Spotify (`spotify/canvas.rs`), vídeo YouTube (`TrackVideo.kt`), reproductor web experimental de Spotify con adblock (`webplayer/`).

### 5.4 Proveedores de Audio y Resolución de Canciones
- **Cadena de proveedores (`AudioSourceChain.kt`, `AudioBackendSettings.kt`, `AudioSourceRegistry.kt`)** — **[EXISTENTE]**:
  - Prioridad por defecto (`defaultRank`):
    1. `subsonic` (rank `-1`, desactivado por defecto hasta configurar servidor Subsonic/Navidrome/Gonic/Jellyfin).
    2. `innertube` (rank `0`, **activado por defecto** — resolución directa vía `rustypipe` en `core_engine/src/youtube/innertube.rs`).
    3. `ytdlp` (rank `1`, **activado por defecto** — `YtDlpAudioSource.kt` con `youtubedl-android 0.18.1` y FFmpeg estático propio solo-audio en `app/src/main/ffmpeg/`).
    4. Add-ons instalados por el usuario (rank `2`, protocolo seguro en `core_engine/src/addon/`).
    5. Archivos abiertos (`OpenAudioSource.kt`: Audius, Internet Archive, Wikimedia Commons; rank `3`, desactivados por defecto).
    6. `invidious` (rank `8`, desactivado por defecto por bloqueos frecuentes en instancias públicas).
    7. `deezer` (rank `9`, desactivado por defecto; requiere ARL y descifrado Blowfish/CBC en bloques de 2048 bytes vía `core_engine/src/audio/deezer.rs` y proxy loopback `core_engine/src/server/proxy.rs`).
  - **Ejecución competitiva (*hedged race*)**: Si el proveedor en curso no responde en `4_000 ms` (`DEFAULT_HEDGE_MS`), el siguiente proveedor arranca en paralelo sin cancelar el primero; gana la primera respuesta válida. Timeout por proveedor por defecto: `15_000 ms` (`DEFAULT_TIMEOUT_MS`); timeout de descarga: `20 min` (`DOWNLOAD_TIMEOUT_MS`).
  - **Caché de afinidad y rechazos**: Recuerda `lastGood[trackId]` y excluye temporalmente backends que devolvieron streams rechazados (`StreamRefusals.kt`).
  - **Resolución de pistas y alternativas**: Matching por ISRC o título+artistas (`core_engine/src/matcher/algorithm.rs`, `local.rs`), alternativas manuales persistidas (`UserAlternatives.kt`, `MatchEditorScreen.kt`) y respeto estricto de `hint` de YouTube (solo proveedores con `honoursYoutubeHint = true`).
  - **Restricción legal/técnica**: No se implementarán mecanismos de elusión de DRM ni evasión de controles de acceso de terceros.

### 5.5 Letras Sincronizadas
- **Sistema de proveedores de letras (`LyricsProviders.kt`, `LyricsRepository.kt`)** — **[EXISTENTE]**:
  - **Proveedores ya implementados en el repositorio**:
    1. `MINE`: letras propias editadas/temporizadas por el usuario (`LyricsTimer.kt`).
    2. `LOCAL`: archivo `.lrc` adyacente o etiquetas incrustadas en el archivo de audio (`LocalLyrics.kt`, `core_engine/src/audio/embedded_lyrics.rs`).
    3. `spotify` (`SpotifyLyricsProvider`): letras oficiales desde `core_engine/src/spotify/lyrics.rs` por `trackId` (requiere sesión Spotify autenticada).
    4. `lrclib` (`LrcLibProvider`): **ya implementado y habilitado por defecto**; además complementa letras sincronizadas por línea con sincronización palabra por palabra (`withWords`) cuando está disponible.
    5. `musixmatch` (`MusixmatchProvider`), `genius` (`GeniusProvider`) y `petitlyrics` (`PetitLyricsProvider`): proveedores opcionales *best-effort* desactivados por defecto.
    6. Plugins WASM de letras (`Plugins.kt`).
  - **Características implementadas**: Validación de duración (`syncedFor`) para no mostrar sincronizaciones desfasadas, caché en memoria por `(trackId, providerId)` y persistencia offline (`KeptLyrics.kt`), selección persistente de proveedor por canción (últimas 500 elecciones), desplazamiento manual, tarjetas compartibles (`LyricsCard.kt`), romanización en Rust (`romanize.rs`: `kakasi` + `pinyin`), traducción offline en dispositivo con ML Kit (`LyricsTranslator.kt`) y modo karaoke con separación vocal ONNX (`voice/`, `rten`).
  - *Nota de arquitectura*: LRCLIB se mantiene como proveedor complementario de primer nivel junto con Spotify y letras locales, sin eliminar ni sustituir obligatoriamente los demás proveedores.

### 5.6 Caché, Descargas y Persistencia
- **Servidor HTTP local loopback (`core_engine/src/server/`)** — **[EXISTENTE]**:
  - Enlazado a `127.0.0.1` puerto efímero con token aleatorio por proceso.
  - Almacena pistas ya reproducidas (`KeepPlayed.kt`, límite por defecto 512 MB con evicción LRU independiente de la caché del sistema) y sirve descifrado en tránsito de Deezer con soporte de `Range` HTTP.
- **Caché de ExoPlayer (`SimpleCache`)** — **[EXISTENTE]**: Configurable en Ajustes (100 MB a 8192 MB, por defecto 500 MB).
- **Descargas offline (`DownloadManager.kt`, `DownloadWorker.kt`)** — **[EXISTENTE]**: En segundo plano (hasta 2 simultáneas, `FOREGROUND_SERVICE_DATA_SYNC`), con etiquetado de metadatos y descargas personalizadas por URL (`CustomDownloadScreen.kt`).
- **Persistencia de estado y backup** — **[EXISTENTE]**: Esquema versionado en Rust (`core_engine/src/env/schema.rs`), escrituras atómicas, persistencia de estado de reproducción (`PlaybackStateFile.kt`), exportación/importación JSON sin secretos (`core_engine/src/export/`), sincronización opcional con Google Drive (`appDataFolder`) o `rustify-server`.

### 5.7 Reproducción en Segundo Plano e Integración Android
- **Servicio en primer plano y MediaSession (`RustifyForegroundService.kt`)** — **[EXISTENTE]**:
  - Extiende `androidx.media3.session.MediaLibraryService` con `foregroundServiceType="mediaPlayback"`.
  - Canal de notificación `rustify_playback` con controles de transporte, guardado rápido (`ACTION_TOGGLE_SAVED`) y ciclo de modo (`ACTION_CYCLE_MODE`).
  - Expone árbol navegable para **Android Auto** (`BrowseTree.kt`, `MediaBrowserNotifier.kt`) con estilos lista y cuadrícula.
- **Audio Focus, WakeLock y Bluetooth** — **[EXISTENTE]**:
  - `ExoPlayer` configurado con `AudioAttributes` (`USAGE_MEDIA`, `AUDIO_CONTENT_TYPE_MUSIC`) y `handleAudioFocus = true`.
  - `setWakeMode(C.WAKE_MODE_NETWORK)` + solicitud opcional de exención de Doze (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `BatteryOptimization.kt`) para evitar cortes en transiciones entre canciones con pantalla apagada.
  - `DisconnectResume.kt` gestiona `ACTION_AUDIO_BECOMING_NOISY` (pausa al desconectar auriculares/Bluetooth y reanuda automáticamente si reconecta dentro de la ventana configurada; opcionalmente ignora `PLAY` automático del coche).
  - `HeadsetButton.kt` configura doble y triple pulsación de botones de auriculares.
- **Otras integraciones Android existentes** — **[EXISTENTE]**:
  - Widget de pantalla de inicio (`PlayerWidget.kt` con Glance), Quick Settings Tiles (`PlaybackTileService.kt`, `WhatSongTileService.kt`), accesos directos (`AppShortcuts.kt`), Android TV (`LEANBACK_LAUNCHER`), alarmas musicales (`AlarmReceiver.kt`), Gemini Nano on-device (`NanoChatModel.kt`, `LocalDjProvider.kt`), Travel Playlist con MapLibre (`AndroidTravelPlatform.kt`), integración Wear OS (`watch/`), enlaces profundos y App Links.

### 5.8 Funcionalidades Propuestas para la Versión Personalizada y Pendientes de Investigación
- **Identidad visual propia (`mjtify Liquid Glass`)**: sistema **Obsidian-Violet Liquid Glass** con refracción real en tiempo real mediante **Haze `2.3.0`** (`dev.chrisbanes.haze:{haze,haze-blur,haze-glass}`, Apache-2.0, en `sharedUi/.../ui/theme/LiquidGlass.kt`), shell por capas `hazeSource` / `hazeGlassContainer` con scroll *full-bleed* bajo el MiniPlayer y dock flotante, esquinas continuas (`ContinuousRoundedCornerShape`), cobertura total en pantallas/diálogos/hojas modales, interruptor **Liquid Glass** en Ajustes → Apariencia (`Look.liquidGlass`), acento por defecto **Lavanda Pastel (`#C4B0FF`)**, fondo ambiental vivo con `SoftCover`, manteniendo intactas todas las pantallas, navegación, controles, 12 idiomas, modo negro OLED y selector de acentos (incluido `Look.GREEN`). — **[EXISTENTE en rama `mjtify` v6.2.2]**.
- **Configuración de cliente OAuth propio para Google Drive Sync** — **[PROPUESTA FUTURA]**.
- **Limpieza o modularización opcional de funciones experimentales no deseadas (sin alterar la UI principal)** — **[PENDIENTE DE INVESTIGACIÓN]** (requiere decisión del propietario del proyecto).
- **Validación en hardware físico de funciones solo probadas en emulador en el repositorio original** (emparejamiento Wear OS, puntuación karaoke/tarareo, reproducción sincronizada multi-dispositivo, vibración al ritmo, CarPlay, relés Nostr públicos) — **[PENDIENTE DE INVESTIGACIÓN]**.
- **Endurecimiento de resiliencia ante cambios de Spotify Web Player y YouTube InnerTube** — **[MEJORA REQUERIDA]**.

---

## 6. Requisitos No Funcionales

| Categoría | Requisito | Estado actual verificado |
| :--- | :--- | :--- |
| **Rendimiento** | Arranque rápido con Baseline Profiles (`profileinstaller`), resolución de audio competitiva (`4 s` hedge), sin bloqueos en hilo principal (`Dispatchers.IO` para JNI con I/O). | **[EXISTENTE]** |
| **Tamaño y optimización nativa** | Compilación Rust `opt-level = "s"`, `lto = true`, `codegen-units = 1`, `strip = true` (con `opt-level = 3` en codecs/cipher/redes neuronales); APKs divididos por ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`); recorte de Python en `TrimPython` y FFmpeg estático solo-audio. | **[EXISTENTE]** |
| **Compatibilidad Android** | `minSdk = 29` (Android 10), `targetSdk = 37`, `compileSdk = 37.1`, JVM 21. | **[EXISTENTE]** |
| **Compatibilidad multiplataforma** | Preservar compilación de `:shared` y `:sharedUi` para Android, Desktop (JVM), iOS (C ABI) y Web (WasmJS) al tocar código común. | **[EXISTENTE]** |
| **Internacionalización** | Mantener soporte de los 12 idiomas en `sharedUi/src/commonMain/composeResources/` (`en`, `de`, `es`, `fr`, `id`, `it`, `ja`, `pl`, `pt`, `ru`, `tr`, `zh`). | **[EXISTENTE]** |
| **Privacidad** | Sin analíticas, sin tracking, sin exportación de secretos en backups/logs/reportes; procesamiento de IA local (Gemini Nano / `rten` ONNX) y traducción ML Kit en el dispositivo. | **[EXISTENTE]** |
| **Seguridad** | Servidor local solo en `127.0.0.1` con token por proceso; verificación SHA-256 y firma en actualizaciones (`AppUpdate.kt`, `SECURITY.md`); aislamiento de add-ons y plugins WASM; auditoría `cargo-deny` y restricciones Gradle. | **[EXISTENTE]** |
| **Observabilidad** | Captura de `logcat` persistida en `filesDir` (`LogCapture.kt`), pantalla `LogViewerScreen.kt` y reporte de problemas con redacción automática de secretos. | **[EXISTENTE]** |

---

## 7. Limitaciones Externas Conocidas

1. **Spotify**: El acceso al catálogo y biblioteca depende de endpoints internos del Web Player (`open.spotify.com`, `api-partner.spotify.com/pathfinder/v2/query`, `spclient.wg.spotify.com`), cookies `sp_dc`, generación TOTP y hashes GraphQL extraídos dinámicamente. Spotify puede modificar estos mecanismos en cualquier momento sin aviso.
2. **YouTube / YouTube Music**: InnerTube (`rustypipe`) y `yt-dlp` dependen de la estructura y políticas de clientes de YouTube; pueden requerir actualizaciones de tablas de clientes o de `yt-dlp`.
3. **Proveedores opcionales de audio y letras**: Instancias públicas de Invidious sufren bloqueos frecuentes; Deezer requiere ARL de usuario que expira; Musixmatch, Genius y PetitLyrics usan endpoints no documentados (*best-effort*).
4. **Google Drive Sync**: El flujo vía Google Play Services solo funciona con la firma del repositorio original; cualquier fork requiere configurar un cliente OAuth propio (AppAuth/PKCE).
5. **Android Doze y OEMs**: Incluso con `WAKE_MODE_NETWORK`, Android en modo Doze puede suspender la red entre pistas si el usuario no concede la exención de optimización de batería.
6. **Casting (DLNA / Chromecast)**: No es Spotify Connect; el teléfono actúa como fuente local, por lo que requiere Wi-Fi sin aislamiento de clientes y se detiene si el dispositivo pierde red o suspende.
7. **Licencia GPL-3.0**: Cualquier distribución de binarios modificados obliga a distribuir el código fuente correspondiente bajo GPL-3.0 (ver [docs/LICENSING.md](docs/LICENSING.md)).

---

## 8. Criterios de Aceptación de la Especificación

El producto derivado se considerará conforme con esta especificación cuando:
1. Todas las pantallas, navegación, paleta, tipografía y componentes originales de Rustify permanezcan intactos y funcionales.
2. La reproducción de audio (streaming con fallback/race, caché loopback, descargas offline, música local, segundo plano, Bluetooth y Media3) funcione sin regresiones.
3. Los contratos Rust–Kotlin y las suites de pruebas (`core_engine` 787 tests + Clippy, `app` 178 tests, `shared` 293 tests, `sharedUi` 328 tests, y `minifyBenchmarkWithR8`) pasen en verde.
4. Las personalizaciones de identidad (paquete, firma, actualización, OAuth) estén claramente separadas y no rompan el funcionamiento offline ni las características existentes.
5. Las obligaciones legales de `GPL-3.0-only` y atribuciones de terceros estén cumplidas en su totalidad.

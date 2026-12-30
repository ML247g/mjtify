<div align="center">
  <img src="logo/mjtify_logo.jpg" width="136" alt="mjtify" />
  <h1>mjtify</h1>
  <p>
    <strong>Reproductor de música de código abierto para Android</strong> con núcleo en <strong>Rust</strong>,
    interfaz <strong>Compose Multiplatform</strong>, tres sistemas visuales seleccionables y reproducción nativa
    <strong>Media3 / ExoPlayer</strong>.
  </p>

  <p>
    <a href="https://github.com/ML247g/mjtify/releases/latest">
      <img src="https://img.shields.io/github/v/release/ML247g/mjtify?include_prereleases&style=flat-square&color=7958EB" alt="Última versión" />
    </a>
    <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029--37)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Core-Rust%20%2B%20Kotlin-7958EB?style=flat-square&logo=rust&logoColor=white" alt="Rust + Kotlin" />
    <img src="https://img.shields.io/badge/Temas-Material%20You%20%7C%20Liquid%20Glass%20%7C%20Material%20Glass-CFC4FA?style=flat-square&labelColor=120D1F" alt="Tres sistemas visuales" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/Licencia-GPL--3.0-5636C7?style=flat-square" alt="GPL-3.0" />
    </a>
  </p>

  <p>
    <a href="https://github.com/ML247g/mjtify/releases/latest">Descargar</a> ·
    <a href="#novedades-de-mjtify">Novedades</a> ·
    <a href="#capturas">Capturas</a> ·
    <a href="#características">Características</a> ·
    <a href="#arquitectura">Arquitectura</a> ·
    <a href="#compilación-y-pruebas">Compilación</a> ·
    <a href="#licencia">Licencia</a>
  </p>
</div>

---

**mjtify** reúne en una sola cola de reproducción tu biblioteca de Spotify, YouTube Music, archivos locales (y WebDAV), servidores propios Subsonic / Navidrome / Jellyfin, radio por internet y podcasts — sin anuncios, sin telemetría, con **carátulas animadas aisladas** y una identidad visual propia construida en Compose Multiplatform con paleta **Obsidian Amethyst** (`#000000` / `#7958EB` / `#CFC4FA`).

> **Aviso de origen (GPL-3.0):** mjtify es una obra derivada independiente bajo licencia **GPL-3.0**, basada en [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) (`main` @ `ad15806e`). No está afiliada, patrocinada ni respaldada por Apple, Spotify, YouTube ni ningún otro servicio de terceros.

---

## Novedades de `mjtify`

- **Identidad propia completa:** logotipo definitivo de cristal facetado amatista/lavanda ([`logo/mjtify_logo.jpg`](logo/mjtify_logo.jpg)), iconos adaptativos y monocromos (Android 13+), legacy (`ldpi`–`xxxhdpi`), banner Android TV, Wear OS, Play Store y escritorio, además de rebranding completo en los 12 idiomas.
- **Tres sistemas visuales seleccionables en caliente + Modo Claro/Oscuro (WCAG ≥ 4.5:1):**
  - **Material You:** interpretación cuidada de M3 Expressive con soporte de colores dinámicos en Android 12+.
  - **Liquid Glass:** superficies translúcidas con refracción/blur en tiempo real (**Haze `2.3.0`** / `RenderEffect` en Android 12+) y fallback translúcido eficiente en Android 10–11 (API 29–30).
  - **Material Glass:** lenguaje híbrido propio que combina estructura tonal y profundidad translúcida moderada.
  - Cambio inmediato sin reiniciar ni interrumpir la reproducción, con **modo Claro, Oscuro y Sistema**, fondo **OLED negro puro** y verificación automática de contraste (`DesignTokensTest` + `LightModeComplianceTest`).
- **Reproductor, minirreproductor y letras reconstruidos:** portada protagonista con fondo adaptativo, botones independientes de **Aleatorio**, **Repetir** y **Volumen** (`≥ 48.dp`), aislamiento de recomposiciones de progreso (2 Hz), `MiniPlayer` compacto reconstruido con gestos, letras sincronizadas reales por línea y palabra (sin simulación), romanización local, traducción offline con ML Kit y karaoke con separación vocal.
- **Módulo aislado de carátulas animadas:**
  - Prioridad estricta: **1)** Apple Music Animated Artwork (público sin suscripción vía iTunes Search + HLS `.m3u8` con Media3 HLS) → **2)** Spotify Canvas (secundario con sesión activa) → **3)** Carátula estática HQ → **4)** Imagen alternativa.
  - Caché local independiente (`animated_artwork_cache`, 64 MB LRU + 200 metadatos), transición progresiva desde la portada estática sobre `TextureView` sin saltos de layout y liberación de decodificación al pasar a segundo plano (`ON_STOP`).
  - Ajustes dedicados en *Ajustes → Carátulas animadas*: activar/desactivar cada fuente, modo automático, restricción en datos móviles, respeto al ahorro de batería y limpieza de caché.
- **Ajustes rediseñados y perfiles de apariencia:** búsqueda interna sin acentos, franja de estado en vivo, categorías claras, organización progresiva (básico / avanzado plegable) y **perfiles de apariencia guardables, restaurables y restablecibles** (4 integrados + hasta 12 personalizados).

---

## Capturas

> **Próximamente:** las capturas heredadas del proyecto base fueron retiradas. Este espacio está preparado para añadir las nuevas capturas reales de **mjtify** desde dispositivo Android. Consulta [`assets/screenshots/README.md`](assets/screenshots/README.md) para los nombres de archivo sugeridos.

<!--
Descomenta este bloque cuando añadas las capturas reales de mjtify en assets/screenshots/:

<p align="center">
  <img src="assets/screenshots/home.png" width="190" alt="Inicio" />
  <img src="assets/screenshots/player-dark.png" width="190" alt="Reproductor completo" />
  <img src="assets/screenshots/player-animated.png" width="190" alt="Carátula animada" />
  <img src="assets/screenshots/themes.png" width="190" alt="Selector de temas" />
</p>
<p align="center">
  <img src="assets/screenshots/light-mode.png" width="190" alt="Modo claro" />
  <img src="assets/screenshots/settings.png" width="190" alt="Ajustes y perfiles" />
  <img src="assets/screenshots/lyrics.png" width="190" alt="Letras sincronizadas" />
  <img src="assets/screenshots/queue.png" width="190" alt="Cola de reproducción" />
</p>
-->

---

## Descarga e instalación

Descarga el APK correspondiente a la arquitectura de tu dispositivo desde la [**página de Releases**](https://github.com/ML247g/mjtify/releases/latest):

| Archivo | Arquitectura | Dispositivos recomendados |
| :--- | :--- | :--- |
| `mjtify-<versión>-android-arm64-v8a.apk` | `arm64-v8a` | La mayoría de teléfonos y tablets Android modernos *(recomendado)* |
| `mjtify-<versión>-android-armeabi-v7a.apk` | `armeabi-v7a` | Dispositivos Android antiguos de 32 bits |
| `mjtify-<versión>-android-x86_64.apk` | `x86_64` | Emuladores Android y Chromebooks |

### Verificación e instalación
1. *(Opcional)* Verifica la integridad del archivo descargado con `SHA256SUMS.txt` incluido en cada Release:
   ```bash
   sha256sum -c SHA256SUMS.txt --ignore-missing
   ```
2. Instala el APK en tu dispositivo Android 10 o superior (`minSdk 29`, `targetSdk 37`).
3. Puedes buscar y reproducir música sin iniciar sesión, o conectar tu cuenta de Spotify / YouTube Music desde **Ajustes**.

### Actualizaciones integradas
La aplicación incluye comprobación de nuevas versiones contra `ML247g/mjtify` en GitHub Releases. Antes de instalar una actualización, verifica tanto el **SHA-256** del archivo como la **firma criptográfica** del APK, permitiendo actualizar encima sin perder tus datos, descargas ni ajustes.

> **Convivencia:** mjtify usa `applicationId = com.mjtify.app`, por lo que puede instalarse en paralelo junto al paquete original sin sobrescribirlo.

---

## Características

- **Cola unificada multi-fuente:** Spotify, YouTube Music, archivos locales (SAF), carpetas WebDAV, servidores Subsonic / Navidrome / Jellyfin, radio por internet y podcasts en una sola cola con reordenamiento arrastrando, deshacer borrado, shuffle justo, shuffle por álbum y radio automática.
- **Resolución rápida y resiliente:** cadena competitiva de proveedores de audio (*hedged race* con timeout configurable), servidor HTTP loopback (`127.0.0.1`) con token por proceso y caché LRU persistente de pistas reproducidas.
- **Letras sincronizadas y karaoke:** soporte para letras locales (`.lrc` e incrustadas), Spotify y LRCLIB (incluyendo sincronización por palabra cuando existen timestamps reales), romanización en el dispositivo, traducción offline con ML Kit y modo karaoke con separación vocal local (SCNet / `rten`).
- **Audio avanzado en Android:** basado en **Media3 ExoPlayer** con normalización de volumen / ReplayGain, ecualizador, AutoEq, reverberación, herramientas estéreo, crossfade, repetición A-B, saltar silencio, velocidad/tono, Audio Offload DSP y salida Bit-Perfect USB en Android 14+.
- **Reproducción sin interrupciones:** servicio en primer plano (`MediaLibraryService`), controles en pantalla de bloqueo y notificaciones, reconexión automática Bluetooth (`DisconnectResume`), botones de auriculares, Android Auto, Chromecast/DLNA, Wear OS y descargas offline en segundo plano.
- **Privacidad:** sin anuncios ni telemetría. El historial, la caché y los ajustes permanecen en el dispositivo; las exportaciones de copia de seguridad excluyen cookies, tokens y contraseñas.

---

## Limitaciones técnicas conocidas (carátulas animadas)

- **Apple Music Animated Artwork:** la API oficial (`amp-api.music.apple.com`) requiere un token MusicKit JWT de pago. La vía pública sin suscripción utilizada (iTunes Search API + extracción SSR HTML) no cubre todos los álbumes y puede verse afectada por diferencias regionales o cambios de formato; en esos casos degrada automáticamente a Spotify Canvas o carátula estática.
- **Spotify Canvas:** requiere sesión activa de usuario Spotify (`sp_dc`) y una pista con `spotifyId`. Muchas canciones no cuentan con Canvas (HTTP `404`).
- **Escritorio:** la reproducción inline de carátulas animadas requiere `ffmpeg` disponible en `PATH`.

---

## Diferencias técnicas con el proyecto base

De acuerdo con la sección **5(a) de la licencia GPL-3.0**, este fork deriva de [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) (rama `main`, commit `ad15806e`, app `6.2.0b` / núcleo `6.2.0`) con modificaciones sustanciales realizadas el **2026-12-29**:

| Área | Cambio aplicado en `mjtify` |
| :--- | :--- |
| **Identidad y recursos** | Nombre visible `mjtify` en los 12 idiomas (`app/`, `sharedUi/`, `wear/`), logotipo definitivo de cristal facetado en `logo/mjtify_logo.jpg`, iconos adaptativos/monocromos/legacy/TV/Wear/escritorio regenerados y capturas antiguas retiradas. |
| **Identificador de paquete** | `applicationId = "com.mjtify.app"` en `app/` y `wear/`, manteniendo `namespace = "com.varuna.rustify"` y los identificadores JNI/preferencias para compatibilidad interna. |
| **Sistema de diseño** | Motor de tokens inmutables (`DesignTokens`, `ThemeEngine`, `AppearanceProfileStore`) con tres temas (`Material You`, `Liquid Glass`, `Material Glass`), modo claro/oscuro/sistema y verificación WCAG ≥ 4.5:1 (`DesignTokensTest`, `LightModeComplianceTest`). |
| **Reproductor y carátulas** | `TrackScreen` / `MiniPlayer` reconstruidos sin recomposiciones a 2 Hz, controles independientes, soporte `displayCutoutPadding()` y módulo aislado `animatedartwork/` con Media3 HLS y caché independiente (`64 MB`). |
| **Ajustes y perfiles** | Nueva categoría `Carátulas animadas`, franja de estado en vivo, organización progresiva básico/avanzado y perfiles de apariencia guardables/restaurables. |
| **Auto-updater, enlaces y CI** | Redirigido a `ML247g/mjtify`, retirados hosts upstream y `FUNDING.yml`, firma release dinámica y workflow `.github/workflows/mjtify-android-release.yml`. |

---

## Arquitectura

| Módulo | Tecnología | Responsabilidad |
| :--- | :--- | :--- |
| `core_engine/` | Rust 2021, Tokio, Hyper, Reqwest, RustyPipe (vendored), `jni`, `rten`, `wasmi`, `lofty` | Lógica de negocio, clientes Spotify/YouTube, matching, búsqueda sin acentos, reductor de cola, servidor HTTP loopback, DSP/ONNX y sandbox de plugins. |
| `shared/` | Kotlin Multiplatform, `kotlinx.serialization`, Coroutines, Ktor | Modelos de contrato, puente JNI/C ABI (`NativeEngine`, `CoreRequests`), cadena de fuentes de audio, cadena de letras y módulo aislado `animatedartwork/`. |
| `sharedUi/` | Compose Multiplatform, Material 3, Haze `2.3.0`, Coil 3, Reorderable | Pantallas compartidas, motor de tres temas (`ui/theme/design/`), perfiles de apariencia, ajustes rediseñados y recursos en 12 idiomas. |
| `app/` | Android (`minSdk 29`, `targetSdk 37`, `compileSdk 37.1`), Media3 ExoPlayer + HLS | Integración nativa Android, `AudioPlayerService`, `RustifyForegroundService`, `AnimatedArtworkVideoCache`, Android Auto, WebViews de login, widgets y accesos directos. |

La comunicación entre Kotlin y Rust utiliza **JNI** (`core_engine/src/jni_bridge.rs` ↔ `JniCore.kt`) con un despachador JSON único y métodos directos para buffers de audio (`FloatArray`) y filtrado síncrono de WebView.

---

## Compilación y pruebas

### Requisitos
- **JDK 21** (Temurin / OpenJDK 21)
- **Android SDK** (`platforms;android-37.1`, `build-tools;37.0.0`, `platform-tools`) y **NDK `29.0.14206865`**
- **Rust** (`stable`) con targets `aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`
- **`cargo-ndk`** (y opcionalmente **`cargo-deny`** para auditoría de licencias)

### Comandos

```bash
# Pruebas y linter del núcleo Rust (con MockEnv)
cd core_engine
cargo test --all-targets --features mock-env
cargo clippy --all-targets --features mock-env -- -D warnings

# Auditoría de licencias y vulnerabilidades Rust
cd ..
cargo deny --manifest-path core_engine/Cargo.toml --config deny.toml check --hide-inclusion-graph

# Pruebas multiplataforma compartidas (incluye AnimatedArtworkTest, DesignTokensTest, LightModeComplianceTest y LanguagesTest)
./gradlew -Prustify.desktop=true :shared:desktopTest :sharedUi:desktopTest --no-daemon

# Pruebas unitarias JVM de Android y verificación R8
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:minifyBenchmarkWithR8 --no-daemon

# Compilar APKs (Gradle invoca cargo-ndk automáticamente para las 3 ABIs)
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:assembleRelease --no-daemon
```

Para firmar `assembleRelease`, define `release_store_file`, `release_store_password`, `release_key_alias` y `release_key_password` en `local.properties` (ignorado por Git) o mediante las variables de entorno `MJTIFY_KEYSTORE_FILE`, `MJTIFY_KEYSTORE_PASSWORD`, `MJTIFY_KEY_ALIAS` y `MJTIFY_KEY_PASSWORD`.

---

## Reconocimientos

- Proyecto base: [**Rustify**](https://github.com/PabloSoage/Rustify) — Copyright (C) 2026 Pablo Soage Rodas.
- Separación vocal (karaoke): [SCNet](https://github.com/starrytong/SCNet) (Weinan Tong et al., MIT), convertido por [audiojs](https://huggingface.co/audiojs/scnet).
- Análisis de audio: [musicnn](https://github.com/jordipons/musicnn) (Jordi Pons, ISC), ejecutado con [rten](https://github.com/robertknight/rten).
- El logotipo y todos los recursos visuales del repositorio fueron creados específicamente para **mjtify**.

---

## Licencia

Copyright (C) 2026 Pablo Soage Rodas (obra original **Rustify**)  
Modificaciones del fork **mjtify** (C) 2026 ML247g

Este programa es software libre: puedes redistribuirlo y/o modificarlo bajo los términos de la **GNU General Public License v3.0 (GPL-3.0-only)** publicada por la Free Software Foundation. Consulta el archivo [LICENSE](LICENSE) para más detalles.

La licencia GPL-3.0 aplica únicamente al código fuente de este programa y **no otorga derechos** sobre APIs, cuentas ni contenidos de servicios de terceros.

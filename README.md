<div align="center">
  <img src="app/src/main/res/playstore-icon.png" width="120" alt="mjtify" />
  <h1>mjtify</h1>
  <p>
    <strong>Reproductor de música de código abierto para Android</strong> basado en
    <a href="https://github.com/PabloSoage/Rustify">Rustify</a>, con núcleo en <strong>Rust</strong>,
    interfaz <strong>Compose Multiplatform</strong> y reproducción nativa <strong>Media3 / ExoPlayer</strong>.
  </p>

  <p>
    <a href="https://github.com/ML247g/mjtify/releases/latest">
      <img src="https://img.shields.io/github/v/release/ML247g/mjtify?include_prereleases&style=flat-square&color=b8a1f5" alt="Última versión" />
    </a>
    <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029--37)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Core-Rust%20%2B%20Kotlin-DEA584?style=flat-square&logo=rust&logoColor=white" alt="Rust + Kotlin" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/Licencia-GPL--3.0-blue?style=flat-square" alt="GPL-3.0" />
    </a>
  </p>

  <p>
    <a href="https://github.com/ML247g/mjtify/releases/latest">Descargar</a> ·
    <a href="#capturas">Capturas</a> ·
    <a href="#características">Características</a> ·
    <a href="#diferencias-con-rustify">Diferencias con Rustify</a> ·
    <a href="#compilación-y-pruebas">Compilación</a> ·
    <a href="#licencia">Licencia</a>
  </p>
</div>

---

**mjtify** reúne en una sola cola de reproducción tu biblioteca de Spotify, YouTube Music, archivos locales (y WebDAV), servidores propios Subsonic/Navidrome/Jellyfin, radio por internet y podcasts — sin anuncios, sin telemetría y con una interfaz propia **Obsidian-Violet Liquid Glass** de refracción en tiempo real construida con Compose Multiplatform y **Haze 2.3.0** (`haze-glass`, `haze-blur`).

> **Aviso:** mjtify es una obra derivada independiente bajo licencia **GPL-3.0**, basada en [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) (`main` @ `ad15806e`). No está afiliada, patrocinada ni respaldada por Spotify, YouTube ni ningún otro servicio de terceros.

---

## Capturas

La interfaz original de Rustify se conserva intacta en todas las pantallas (modo oscuro Material 3, navegación adaptativa, animaciones y personalización de color de acento / fondo OLED).

<p align="center">
  <img src="assets/screenshots/home.webp" width="150" alt="Inicio" />
  <img src="assets/screenshots/now-playing.webp" width="150" alt="Reproduciendo ahora" />
  <img src="assets/screenshots/queue.webp" width="150" alt="Cola de reproducción" />
  <img src="assets/screenshots/lyrics-translate.webp" width="150" alt="Letras sincronizadas y traducción" />
</p>
<p align="center">
  <img src="assets/screenshots/sound-map-area.webp" width="150" alt="Mapa de sonido" />
  <img src="assets/screenshots/karaoke.webp" width="150" alt="Modo karaoke" />
  <img src="assets/screenshots/recap.webp" width="150" alt="Resumen musical" />
</p>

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

> **Convivencia:** mjtify usa `applicationId = com.mjtify.app`, por lo que puede instalarse junto a la app original de Rustify sin sobrescribirla.

---

## Características

- **Cola unificada multi-fuente:** Spotify, YouTube Music, archivos locales (SAF), carpetas WebDAV, servidores Subsonic / Navidrome / Jellyfin, radio por internet y podcasts en una sola cola con reordenamiento arrastrando, deshacer borrado, shuffle justo, shuffle por álbum y radio automática.
- **Resolución rápida y resiliente:** cadena competitiva de proveedores de audio (*hedged race* con timeout configurable), servidor HTTP loopback (`127.0.0.1`) con token por proceso y caché LRU persistente de pistas reproducidas.
- **Letras sincronizadas y karaoke:** soporte para letras locales (`.lrc` e incrustadas), Spotify y LRCLIB (incluyendo sincronización por palabra cuando está disponible), romanización en el dispositivo, traducción offline con ML Kit y modo karaoke con separación vocal local (SCNet / `rten`).
- **Audio avanzado en Android:** basado en **Media3 ExoPlayer** con normalización de volumen / ReplayGain, ecualizador, AutoEq, reverberación, herramientas estéreo, crossfade, repetición A-B, saltar silencio, velocidad/tono, Audio Offload DSP y salida Bit-Perfect USB en Android 14+.
- **Reproducción sin interrupciones:** servicio en primer plano (`MediaLibraryService`), controles en pantalla de bloqueo y notificaciones, reconexión automática Bluetooth (`DisconnectResume`), botones de auriculares, Android Auto, Chromecast/DLNA y descargas offline en segundo plano.
- **Privacidad:** sin anuncios ni telemetría. El historial, la caché y los ajustes permanecen en el dispositivo; las exportaciones de copia de seguridad excluyen cookies, tokens y contraseñas.

---

## Diferencias con Rustify

De acuerdo con la sección **5(a) de la licencia GPL-3.0**, este fork deriva de [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) (rama `main`, commit `ad15806e`, app `6.2.0b` / núcleo `6.2.0`) con las siguientes modificaciones realizadas el **2026-12-29**:

| Área | Cambio aplicado en `mjtify` |
| :--- | :--- |
| **Nombre visible** | Actualizado a `mjtify` en los 12 locales de `app/` y `wear/` (`mjtify Debug` en variantes debug). |
| **Identificador de paquete** | `applicationId = "com.mjtify.app"` en `app/` y `wear/`, manteniendo `namespace = "com.varuna.rustify"` y los paquetes Kotlin/JNI intactos. |
| **Icono y branding** | Iconos adaptativos, monocromos, legacy, circulares, Play Store, banner de Android TV e iconos Wear OS reemplazados por un diseño original minimalista en morado pastel (`#1D1A25`). |
| **Auto-updater** | Redirigido a `ML247g/mjtify` (`UpdateVersion.kt`, `AppUpdate.kt`, `User-Agent: mjtify-Updater`). |
| **App Links y OAuth** | Retirados los hosts upstream (`rustify-music.github.io`, `pablosoage.github.io`) del manifiesto y de `AppLinksHosts.kt`. |
| **Firma y CI** | Configuración `signingConfigs.release` dinámica vía `local.properties` / variables de entorno (keystore fuera del repo) y workflow manual `.github/workflows/mjtify-android-release.yml` para sincronizar upstream, compilar APKs firmados y publicar Releases. |
| **Interfaz** | Capa visual completa **Obsidian-Violet Liquid Glass** (`LiquidGlass.kt` + **Haze `2.3.0`** Apache-2.0 con refracción en tiempo real del contenido desplazable bajo el MiniPlayer y el dock flotante): esquinas continuas (`ContinuousRoundedCornerShape`), aberración cromática sutil, brillo especular y bordes Fresnel, acento lavanda pastel por defecto (`#C4B0FF`), fondo ambiental dinámico según la portada actual, cobertura completa en pantallas, hojas modales, menús y diálogos, e **interruptor en Ajustes → Apariencia** para activar o desactivar Liquid Glass en cualquier momento. Conserva todas las pantallas, navegación, 12 idiomas y funciones de Rustify. |

---

## Arquitectura

| Módulo | Tecnología | Responsabilidad |
| :--- | :--- | :--- |
| `core_engine/` | Rust 2021, Tokio, Hyper, Reqwest, RustyPipe (vendored), `jni`, `rten`, `wasmi`, `lofty` | Lógica de negocio, clientes Spotify/YouTube, matching, búsqueda sin acentos, reductor de cola, servidor HTTP loopback, DSP/ONNX y sandbox de plugins. |
| `shared/` | Kotlin Multiplatform, `kotlinx.serialization`, Coroutines, Ktor | Modelos de contrato, puente JNI/C ABI (`NativeEngine`, `CoreRequests`), cadena de fuentes de audio y cadena de proveedores de letras. |
| `sharedUi/` | Compose Multiplatform, Material 3, Coil 3, Reorderable | Pantallas compartidas, tema oscuro original, componentes y recursos en 12 idiomas. |
| `app/` | Android (`minSdk 29`, `targetSdk 37`, `compileSdk 37.1`), Media3 ExoPlayer | Integración nativa Android, `AudioPlayerService`, `RustifyForegroundService`, Android Auto, WebViews de inicio de sesión, widgets y accesos directos. |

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
- El icono original del repositorio base fue reemplazado en **mjtify** por un diseño original propio en tonos morado pastel.

---

## Licencia

Copyright (C) 2026 Pablo Soage Rodas (obra original **Rustify**)  
Modificaciones del fork **mjtify** (C) 2026 ML247g

Este programa es software libre: puedes redistribuirlo y/o modificarlo bajo los términos de la **GNU General Public License v3.0 (GPL-3.0-only)** publicada por la Free Software Foundation. Consulta el archivo [LICENSE](LICENSE) para más detalles.

La licencia GPL-3.0 aplica únicamente al código fuente de este programa y **no otorga derechos** sobre APIs, cuentas ni contenidos de servicios de terceros.

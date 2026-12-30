# IMPLEMENTATION_PLAN.md — Auditoría Real, Línea Base y Plan Fases 1–6

> **Versión base:** `mjtify v6.2.2` · Rama `mjtify` · Commit `23391b5a` (`applicationId = com.mjtify.app`, `namespace = com.varuna.rustify`).
> **Referencia maestra:** [`GEMINI.md`](../GEMINI.md) · [`PRODUCT_SPEC.md`](PRODUCT_SPEC.md) · [`FUNCTIONAL_INVENTORY.md`](FUNCTIONAL_INVENTORY.md).

---

## 1. Estado de Fases

| Fase | Estado | Resumen |
| :--- | :--- | :--- |
| **Fase 1 — Auditoría e Inventario** | **Completada** | Documentación viva, reglas alineadas, línea base Rust + Android verificada, cero cambios en código fuente. |
| **Fase 2 — Rebranding y Eliminación Total de Rustify** | **Completada** | 84 XML (789 sustituciones en 12 idiomas), archivos Kotlin limpiados, `SupportIcons.kt` eliminado, `Theme.Mjtify`, `ic_launcher-web.png` regenerado y `BrandTokens.kt` creado desde el logotipo. |
| **Fase 3 — Sistema de Diseño y Tres Temas** | Pendiente | `DesignTokens` inmutables, `Material You`, `Liquid Glass`, `Material Glass`, selector con vista previa y cambio en caliente. |
| **Fase 4 — Reproductor, Controles, Minirreproductor y Letras** | Pendiente | Rediseño completo, aislamiento de recomposiciones (2 Hz), controles ≥ `48.dp`, volumen accesible, letras mejoradas. |
| **Fase 5 — Módulo Aislado de Carátulas Animadas** | Pendiente | Apple Music Animated Artwork + Spotify Canvas (cuando sea viable y autorizado) + caché, fallbacks y ciclo de vida. |
| **Fase 6 — Ajustes, Resto de Pantallas y Cierre** | Pendiente | Ajustes rediseñados (básico/avanzado + perfiles de apariencia), cobertura total, optimización y verificación 100 % del inventario. |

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
- `assets/screenshots/*.webp`: capturas de la interfaz anterior mostradas en `README.md` (reemplazar tras Fases 4–6).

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

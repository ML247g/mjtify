# Especificación de Producto — Transformación Integral de mjtify

> Guardado en `docs/PRODUCT_SPEC.md` dentro del repositorio. Sirve como fuente de verdad compartida para todas las fases de desarrollo.

## 1. Contexto Técnico y Validación

| Parámetro | Valor del proyecto |
| :--- | :--- |
| Nombre definitivo de la app | `mjtify` (`applicationId = "com.mjtify.app"`, `namespace = "com.varuna.rustify"` mantenido para compatibilidad JNI/preferencias) |
| `minSdk` / `targetSdk` | `29` / `37` (`compileSdk 37.1`, AGP `9.5.3`, NDK `29.0.14206865`) |
| Stack de UI y audio | Kotlin `2.5.0`, Compose Multiplatform `1.13.0` (`:sharedUi`) + Jetpack Compose (`:app`), Media3 ExoPlayer `1.11.1`, Haze `2.3.0`, Rust edition 2021 (`core_engine/` vía **JNI** en Android/Desktop y **C ABI** en iOS/Server) |
| Comando de compilación | `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` (release firmado: `:app:assembleRelease`) |
| Comando de pruebas | Kotlin/Android: `./gradlew :app:testDebugUnitTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` (+ `:app:minifyBenchmarkWithR8`) · Rust: `cd core_engine && cargo test --all-targets --features mock-env && cargo clippy --all-targets --features mock-env -- -D warnings` |
| Ruta del logotipo definitivo | `logo/mjtify_logo.jpg` (cristal facetado amatista/lavanda `#11062E`–`#7958EB`–`#E7E1FD` sobre `#000000`; iconos adaptativos, monocromos, legacy, TV, Wear y escritorio regenerados) |
| Acceso a internet del agente | Sí, bajo confirmación de sandbox cuando sea necesario (descarga de dependencias Maven/Cargo, investigación técnica y GitHub Releases) |

### Reglas de ejecución para el agente
- **Sin simulación ni relleno:** No simules sincronización de letras, no inventes endpoints, no crees controles decorativos sin acción real y no afirmes que algo funciona sin haberlo compilado y probado.
- **Compilación obligatoria por fase:** Cada fase termina únicamente cuando el proyecto compila sin errores nuevos, las pruebas aplicables pasan y el cambio se documenta con honestidad. Si existe una limitación técnica real, documéntala con su causa exacta y propón una alternativa viable.
- **Documentación mínima viva:** Mantén en `docs/` (versionados vía `.gitignore`): `PRODUCT_SPEC.md`, `FUNCTIONAL_INVENTORY.md` (checklist de no-regresión) e `IMPLEMENTATION_PLAN.md` (estado real por fase).

## 2. Regla Principal: Cero Regresiones Funcionales

La transformación es profunda en interfaz y experiencia, pero debe conservar el **100 % de las capacidades actuales**.

Está prohibido:
- Eliminar, ocultar o desactivar funcionalidades, ajustes o controles existentes.
- Sustituir comportamientos reales por simulaciones o estados visuales desconectados de la lógica.
- Perder preferencias guardadas, integraciones o capacidades del reproductor (cola, historial, volumen, notificaciones, pantalla de bloqueo, auriculares, segundo plano).
- Esconder funciones detrás de gestos ocultos o menús innecesariamente profundos.

### Protocolo de inventario
Antes de modificar código visual, genera `docs/FUNCTIONAL_INVENTORY.md` listando pantallas, controles, acciones, ajustes, integraciones y comportamientos del reproductor. Al cierre de cada fase y al final del proyecto, valida cada ítem contra ese inventario.

## 3. Identidad Visual y Eliminación de Rustify

Elimina todo rastro visual de Rustify: nombres, logotipos, iconos, tipografías, paletas, tarjetas, diálogos, pantallas y recursos heredados. Puedes estudiar **Rustify PC** solo como referencia estructural de organización y navegación de escritorio, nunca para copiar su identidad.

### Integración del nuevo logotipo
Cuando recibas el archivo del logotipo definitivo:
1. Analiza proporciones, geometría y paleta.
2. Deriva tokens de color, tipografía, iconografía, superficies y bordes coherentes con esa identidad.
3. Si aún no está disponible, trabaja con tokens provisionales desacoplados y fácilmente reemplazables; no cierres la identidad definitiva antes de recibirlo.

## 4. Arquitectura de Tres Sistemas Visuales Seleccionables

Desarrolla un sistema de diseño centralizado (tokens de color, tipografía, espaciado, formas, elevación, superficies, iconografía, animaciones y estados) estrictamente desacoplado de la lógica de negocio. Los tres temas comparten exactamente los mismos ViewModels, estados, acciones y navegación.

| Sistema visual | Enfoque de diseño | Reglas técnicas obligatorias |
| :--- | :--- | :--- |
| **Material You** | Interpretación cuidada de Material 3 y Material 3 Expressive: colores dinámicos, superficies adaptativas, componentes expresivos y animaciones naturales. | Evitar plantillas genéricas por defecto; respetar jerarquía tipográfica y contraste WCAG ≥ 4.5:1. |
| **Liquid Glass** | Inspirado en Apple Liquid Glass adaptado a Android: superficies translúcidas, desenfoques selectivos, profundidad en capas, bordes luminosos y reflejos sutiles. | En Android 12+ (API 31+) usar `RenderEffect`/blur eficiente; en API < 31 aplicar fallback translúcido limpio sin degradar FPS ni batería. Priorizar siempre legibilidad. |
| **Material Glass** | Lenguaje original propio que combina la claridad estructural de Material You con profundidad, transparencias selectivas y superficies inteligentes de Liquid Glass. | Debe sentirse como una identidad cohesiva y reconocible, no una mezcla inconsistente de los dos anteriores. |

### Selector de tema en caliente
Desde Ajustes, el usuario debe poder previsualizar y cambiar entre los tres sistemas con:
- Aplicación inmediata en toda la app sin reiniciar ni interrumpir la reproducción.
- Conservación del estado actual y persistencia automática.
- Transición sin parpadeos ni desalineaciones.

## 5. Reinvención del Reproductor, Controles y Letras

Toma inspiración de **Apple Music** y **SimpMusic** (`https://github.com/maxrave-dev/SimpMusic` y `https://www.simpmusic.org/docs/`) para crear una propuesta original donde la carátula sea protagonista y el fondo se adapte dinámicamente a sus colores.

### Controles rediseñados desde cero
- **Botón principal (Play/Pause):** Protagonismo visual claro, icono cuidado, transición animada entre estados y respuesta táctil definida.
- **Controles secundarios:** Anterior, siguiente, aleatorio, repetición, cola, volumen y acciones contextuales con jerarquía equilibrada, área táctil mínima de `48.dp` y representación real de todos los estados (reproduciendo, pausado, activo, cargando, deshabilitado, error).
- **Barra de progreso:** Diseño propio (grosor, forma, indicador de posición, interacción táctil cómoda, tiempo transcurrido y duración total) sin desajustes ni saltos al actualizar el progreso.
- **Minirreproductor:** Diseño compacto específico (no una versión encogida del reproductor completo) con carátula, título, artista, play/pause, siguiente, acceso al reproductor completo y barra de progreso integrada, con alineación verificada.
- **Letras:** Letras sincronizadas cuando exista información temporal real (resaltado de línea actual, autoscroll, líneas adyacentes, traducciones y estilo adaptado al tema). Si no hay timestamps, mostrar letras estáticas limpias sin simular sincronización.

## 6. Módulo Aislado de Carátulas Animadas

Implementar como módulo independiente para proteger la estabilidad del reproductor.

### Prioridad de fuentes
1. **Apple Music Animated Artwork** (fuente principal, siguiendo las técnicas legítimamente viables investigadas en SimpMusic sin exigir suscripción cuando existan fuentes públicas disponibles y sin evadir protecciones).
2. **Spotify Canvas** (fuente secundaria independiente, respetando autenticación y disponibilidad real de cada cuenta/canción).
3. **Carátula estática en alta calidad** del álbum.
4. **Imagen alternativa de buena calidad** cuando no exista portada principal.

### Requisitos de ingeniería y ajustes
- Identificación precisa de canción, álbum y artista.
- Caché local para evitar descargas repetidas, carga progresiva con imagen estática provisional para evitar saltos visuales y mantenimiento estable de proporciones.
- Pausar/liberar decodificación cuando el reproductor no esté visible.
- Controles en Ajustes: activar/desactivar Apple Music Animated Artwork, activar/desactivar Spotify Canvas, modo automático, restricción en datos móviles y respeto al ahorro de batería.

## 7. Ajustes, Personalización Avanzada y Resto de Pantallas

### Ajustes rediseñados
Reemplaza las listas largas desordenadas por una arquitectura con búsqueda interna, categorías claras, descripciones breves, indicadores de estado y vistas previas donde aporten valor:
- **Apariencia:** Sistema visual, tema claro/oscuro, acento, colores dinámicos, superficies, transparencias, desenfoque, esquinas, tipografía y densidad.
- **Personalización:** Pantalla de inicio, tarjetas, listas, bordes, iconografía, navegación, animaciones y perfiles de apariencia (guardar, restaurar y restablecer valores predeterminados).
- **Reproductor:** Estilo, minirreproductor, portadas, controles, fondo dinámico, barra de progreso, información visible y letras.
- **Carátulas:** Apple Music Animated Artwork, Spotify Canvas, calidad, caché, datos móviles y ahorro de batería.
- **Audio y Reproducción:** Calidad, ecualizador, normalización, efectos, volumen, salida, aleatorio, repetición, fundido cruzado, cola y segundo plano.
- **Biblioteca, Integraciones y Sistema:** Organización, orden, servicios, autenticación, notificaciones, pantalla de bloqueo, accesibilidad, privacidad, almacenamiento, diagnóstico e info de la app.

Organiza las opciones de forma progresiva (básicas primero, avanzadas desplegables) y asegúrate de que **toda opción visible funcione y persista al reiniciar**.

### Cobertura completa de la app
Aplica el sistema visual seleccionado a todas las pantallas sin dejar vistas heredadas: Inicio, Biblioteca, Canciones, Álbumes, Artistas, Playlists, Búsqueda, Resultados, Historial, Favoritos, Cola, menús contextuales, diálogos, estados vacíos y estados de carga.

## 8. Rendimiento, Compatibilidad y Criterios de Aceptación

- **Compatibilidad Android:** Pantallas pequeñas y grandes, distintas densidades, orientación, edge-to-edge / áreas seguras, gestos del sistema, teclado, modo oscuro y accesibilidad (TalkBack, contraste y áreas táctiles ≥ `48.dp`).
- **Optimización:** Minimizar recomposiciones en Compose, controlar memoria/caché de video e imágenes y evitar efectos costosos cuando haya alternativas más eficientes.
- **Criterios de cierre:** Cero identidad de Rustify, logotipo integrado, tres sistemas visuales completos con cambio en caliente, reproductor y minirreproductor reconstruidos, carátulas animadas con fallbacks funcionales, letras y ajustes operativos, 100 % del inventario verificado sin regresiones y compilación limpia.

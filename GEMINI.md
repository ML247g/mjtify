# Reglas del Proyecto — mjtify (Google Antigravity)

> Archivo maestro en la raíz del repositorio (`GEMINI.md`). Antigravity lo carga automáticamente en todas las sesiones.

## Contexto Técnico
- **Especificación completa:** `docs/PRODUCT_SPEC.md`
- **Inventario funcional (fuente de no-regresión):** `docs/FUNCTIONAL_INVENTORY.md`
- **Plan e historial real:** `docs/IMPLEMENTATION_PLAN.md`
- **Stack:** Kotlin `2.5.0`, Compose Multiplatform `1.13.0` (`:sharedUi`) + Jetpack Compose (`:app`), Media3 ExoPlayer `1.11.1`, Haze `2.3.0`, Rust edition 2021 (`core_engine/` vía **JNI** en Android/Desktop y **C ABI** en iOS/Server — no UniFFI)
- **SDK:** `minSdk 29` / `targetSdk 37` / `compileSdk 37.1` (AGP `9.5.3`, NDK `29.0.14206865`)
- **Compilación:** `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` (release firmado: `:app:assembleRelease`)
- **Pruebas:**
  - Kotlin / Android: `PATH="/home/mj/.cargo/bin:$PATH" ANDROID_HOME="/home/mj/Android/Sdk" mise exec java@temurin-21.0.13.1+2.0.LTS -- ./gradlew :app:testDebugUnitTest --no-daemon -Dorg.gradle.jvmargs=-Xmx3g` (verificación R8: `:app:minifyBenchmarkWithR8`)
  - Rust (`core_engine/`): `cd core_engine && cargo test --all-targets --features mock-env && cargo clippy --all-targets --features mock-env -- -D warnings`
- **Logotipo definitivo:** `logo/mjtify_logo.jpg` (cristal facetado amatista/lavanda `#11062E`–`#7958EB`–`#E7E1FD` sobre `#000000`; iconos adaptativos, monocromos, legacy, TV, Wear y escritorio regenerados)

## Reglas Innegociables (Siempre Activas)

1. **Cero regresiones funcionales:** Prohibido eliminar, ocultar o desactivar funcionalidades, ajustes, controles o integraciones existentes. Todo cambio visual debe validarse contra `docs/FUNCTIONAL_INVENTORY.md`.
2. **Cero identidad de Rustify:** No reutilices nombres, logos, iconos, colores ni componentes visuales heredados de Rustify.
3. **Lógica desacoplada de la UI:** Los tres sistemas visuales (`Material You`, `Liquid Glass` y `Material Glass`) deben compartir exactamente los mismos ViewModels, estados, acciones y navegación. El cambio de tema debe ser inmediato, persistente y sin interrumpir la reproducción.
4. **Rendimiento y accesibilidad Android:** Áreas táctiles ≥ `48.dp`, contraste WCAG ≥ 4.5:1, soporte edge-to-edge y fallback translúcido eficiente para `Liquid Glass` en Android < 12 (API < 31).
5. **Honestidad técnica:** Prohibido simular sincronización de letras, inventar endpoints, crear controles decorativos sin acción real o afirmar que algo funciona sin compilar y verificar. Si existe una limitación técnica real, documéntala y propón una alternativa viable.
6. **Compilación obligatoria:** Ninguna fase se considera terminada sin ejecutar los comandos de compilación y pruebas definidos arriba y reportar resultados reales.

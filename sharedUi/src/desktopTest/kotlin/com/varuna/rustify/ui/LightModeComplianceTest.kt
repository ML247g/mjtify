package com.varuna.rustify.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Ensures all migrated screens and components consume reactive theme tokens instead of raw
 * `Color.White` / `Color.Gray` / `Color.LightGray` / `Color.DarkGray` literals, keeping Light Mode
 * legible across the entire application.
 *
 * The allowlist covers strictly documented visual-safety exceptions:
 * - Design token definitions & glass specular rim borders
 * - Intentional dark DSP / visualizer / constellation canvases
 * - Pure white QR code container for camera scanning (`ToolsTogether.kt`)
 * - Solid exported PNG poster cards (`LyricsCard.kt`, `RecapDialog.kt`, `TundleScreen.kt`)
 * - Dark Easter egg overlay (`SettingsParts.kt`)
 */
class LightModeComplianceTest {
    private val moduleDir = File(System.getProperty("user.dir"))
    private val roots = listOf(
        File(moduleDir, "src/commonMain/kotlin/com/varuna/rustify/ui/screens"),
        File(moduleDir, "src/commonMain/kotlin/com/varuna/rustify/ui/components"),
        File(moduleDir, "../app/src/main/java/com/varuna/rustify/ui/screens"),
    )

    private val allowlist = setOf(
        "AudioLabScreen.kt",    // dark DSP waveform/spectrum/spectrogram canvases
        "SoundsMap.kt",         // dark constellation map canvas
        "ToolsTogether.kt",     // pure white QR code background for camera scanning
        "Visualizer.kt",        // dark audio visualizer canvas
        "LyricsCard.kt",        // solid exported PNG poster
        "RecapDialog.kt",       // solid exported PNG recap poster
        "TundleScreen.kt",      // solid exported PNG share grid
        "SettingsParts.kt",     // dark Jojo easter-egg overlay + explicit isDark branch
        "TrackControls.kt",     // subtle white specular rim border on Liquid/Material Glass hero button
    )

    private val forbidden = Regex("""\bColor\.(White|Gray|LightGray|DarkGray)\b""")

    @Test
    fun migratedUiFilesContainNoHardcodedWhiteOrGrayLiterals() {
        val violations = mutableListOf<String>()
        for (root in roots) {
            if (!root.exists()) continue
            root.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name !in allowlist }.forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    val trimmed = line.trimStart()
                    if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                    val match = forbidden.find(line)
                    if (match != null) {
                        violations.add("${file.name}:${idx + 1}: ${match.value}")
                    }
                }
            }
        }
        assertTrue(
            violations.isEmpty(),
            "Found hardcoded color literals violating light-mode compliance:\n" + violations.joinToString("\n"),
        )
    }
}

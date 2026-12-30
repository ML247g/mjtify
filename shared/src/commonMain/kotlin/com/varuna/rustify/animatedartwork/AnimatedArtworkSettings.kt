package com.varuna.rustify.animatedartwork

import com.varuna.rustify.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
data class AnimatedArtworkConfig(
    val autoMode: Boolean = true,
    val appleMusicEnabled: Boolean = true,
    val spotifyCanvasEnabled: Boolean = true,
    val restrictOnMeteredData: Boolean = true,
    val respectBatterySaver: Boolean = true,
)

/**
 * Persistent user settings for the isolated animated artwork module.
 */
object AnimatedArtworkSettings {
    const val KEY_AUTO = "animated_artwork_auto"
    const val KEY_APPLE_MUSIC = "animated_artwork_apple"
    const val KEY_SPOTIFY_CANVAS = "animated_artwork_spotify_canvas"
    const val KEY_WIFI_ONLY = "animated_artwork_wifi_only"
    const val KEY_RESPECT_BATTERY_SAVER = "animated_artwork_respect_battery_saver"

    private val _state = MutableStateFlow(AnimatedArtworkConfig())
    val state: StateFlow<AnimatedArtworkConfig> = _state.asStateFlow()

    fun load(store: KeyValueStore): AnimatedArtworkConfig {
        val cfg = AnimatedArtworkConfig(
            autoMode = store.getBoolean(KEY_AUTO, true),
            appleMusicEnabled = store.getBoolean(KEY_APPLE_MUSIC, true),
            spotifyCanvasEnabled = store.getBoolean(KEY_SPOTIFY_CANVAS, true),
            restrictOnMeteredData = store.getBoolean(KEY_WIFI_ONLY, true),
            respectBatterySaver = store.getBoolean(KEY_RESPECT_BATTERY_SAVER, true),
        )
        _state.value = cfg
        return cfg
    }

    fun update(store: KeyValueStore, transform: (AnimatedArtworkConfig) -> AnimatedArtworkConfig): AnimatedArtworkConfig {
        val current = load(store)
        val next = transform(current)
        store.putBoolean(KEY_AUTO, next.autoMode)
        store.putBoolean(KEY_APPLE_MUSIC, next.appleMusicEnabled)
        store.putBoolean(KEY_SPOTIFY_CANVAS, next.spotifyCanvasEnabled)
        store.putBoolean(KEY_WIFI_ONLY, next.restrictOnMeteredData)
        store.putBoolean(KEY_RESPECT_BATTERY_SAVER, next.respectBatterySaver)
        _state.value = next
        return next
    }

    fun setAutoMode(store: KeyValueStore, enabled: Boolean) = update(store) { it.copy(autoMode = enabled) }
    fun setAppleMusicEnabled(store: KeyValueStore, enabled: Boolean) = update(store) { it.copy(appleMusicEnabled = enabled) }
    fun setSpotifyCanvasEnabled(store: KeyValueStore, enabled: Boolean) = update(store) { it.copy(spotifyCanvasEnabled = enabled) }
    fun setRestrictOnMeteredData(store: KeyValueStore, enabled: Boolean) = update(store) { it.copy(restrictOnMeteredData = enabled) }
    fun setRespectBatterySaver(store: KeyValueStore, enabled: Boolean) = update(store) { it.copy(respectBatterySaver = enabled) }
}

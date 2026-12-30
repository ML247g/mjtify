package com.varuna.rustify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.varuna.rustify.animatedartwork.AnimatedArtworkSettings
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtSurface
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.toast
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Persistent settings screen for the isolated animated artwork module (`SettingsSlot.ARTWORK`).
 * Every toggle writes immediately to `rustify_settings` and reacts in real time in [TrackScreen].
 */
@Composable
internal fun AnimatedArtworkSettingsSection() {
    val platform = LocalAppPlatform.current
    val services = LocalAppServices.current
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val scope = rememberCoroutineScope()
    val prefs = remember(platform) { platform.prefs(AnimatedArtworkRuntime.PREFS_NAME) }

    LaunchedEffect(prefs) {
        AnimatedArtworkSettings.load(prefs)
    }

    val config by AnimatedArtworkSettings.state.collectAsState()
    val initialConstraints = remember(services) { services.artworkConstraints() }
    val constraintsFlow = remember(services) { services.artworkConstraintsFlow() }
    val constraints by (constraintsFlow?.collectAsState(initial = initialConstraints)
        ?: remember(initialConstraints) { mutableStateOf(initialConstraints) })

    var cachedEntries by remember { mutableIntStateOf(AnimatedArtworkRuntime.cachedCount(platform)) }
    var cacheBytes by remember { mutableLongStateOf(0L) }

    suspend fun refreshCacheStats() {
        cachedEntries = AnimatedArtworkRuntime.cachedCount(platform)
        cacheBytes = services.animatedArtworkCacheBytes()
    }

    LaunchedEffect(Unit) {
        refreshCacheStats()
    }

    // Live policy status banner
    val (statusIcon, statusText, statusColor) = when {
        !config.autoMode || (!config.appleMusicEnabled && !config.spotifyCanvasEnabled) ->
            Triple(Icons.Default.PauseCircle, stringResource(Res.string.artwork_status_disabled), colors.textMuted)
        config.restrictOnMeteredData && constraints.isMeteredNetwork ->
            Triple(Icons.Default.SignalCellularAlt, stringResource(Res.string.artwork_status_paused_mobile), colors.primary)
        config.respectBatterySaver && constraints.isBatterySaverOn ->
            Triple(Icons.Default.BatterySaver, stringResource(Res.string.artwork_status_paused_battery), colors.primary)
        else ->
            Triple(Icons.Default.CheckCircle, stringResource(Res.string.artwork_status_active), colors.primary)
    }

    Spacer(Modifier.height(4.dp))
    MjtSurface(
        shape = tokens.shapes.md,
        tier = SurfaceTier.CARD,
        tint = statusColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
            Text(
                text = statusText,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }

    SettingsTitle(stringResource(Res.string.artwork_sources_title))
    SettingsCard {
        SettingSwitchRow(
            title = stringResource(Res.string.artwork_auto_mode),
            desc = stringResource(Res.string.artwork_auto_mode_desc),
            checked = config.autoMode,
            onChange = { AnimatedArtworkSettings.setAutoMode(prefs, it) },
        )
        Spacer(Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(Res.string.artwork_apple_music),
            desc = stringResource(Res.string.artwork_apple_music_desc),
            checked = config.appleMusicEnabled,
            onChange = { AnimatedArtworkSettings.setAppleMusicEnabled(prefs, it) },
        )
        Spacer(Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(Res.string.artwork_spotify_canvas),
            desc = stringResource(Res.string.artwork_spotify_canvas_desc),
            checked = config.spotifyCanvasEnabled,
            onChange = { AnimatedArtworkSettings.setSpotifyCanvasEnabled(prefs, it) },
        )
        Spacer(Modifier.height(10.dp))
        Hint(stringResource(Res.string.artwork_priority_note))
    }

    SettingsTitle(stringResource(Res.string.artwork_behavior_title))
    SettingsCard {
        SettingSwitchRow(
            title = stringResource(Res.string.artwork_wifi_only),
            desc = stringResource(Res.string.artwork_wifi_only_desc),
            checked = config.restrictOnMeteredData,
            onChange = { AnimatedArtworkSettings.setRestrictOnMeteredData(prefs, it) },
        )
        Spacer(Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(Res.string.artwork_battery_saver),
            desc = stringResource(Res.string.artwork_battery_saver_desc),
            checked = config.respectBatterySaver,
            onChange = { AnimatedArtworkSettings.setRespectBatterySaver(prefs, it) },
        )
    }

    SettingsTitle(stringResource(Res.string.artwork_cache_title))
    SettingsCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.artwork_cache_stats, cachedEntries, formatArtworkCacheSize(cacheBytes)),
                color = colors.textSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    scope.launch {
                        AnimatedArtworkRuntime.clearCache(platform, services)
                        refreshCacheStats()
                        platform.toast(Res.string.artwork_cache_cleared)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.containerHighest,
                    contentColor = colors.textPrimary,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.artwork_cache_clear), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun formatArtworkCacheSize(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    else -> {
        val tenths = (bytes * 10L) / (1024L * 1024L)
        "${tenths / 10L}.${tenths % 10L} MB"
    }
}

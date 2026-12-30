package com.varuna.rustify.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.RustifySwitch
import com.varuna.rustify.ui.theme.design.AppearanceProfile
import com.varuna.rustify.ui.theme.design.AppearanceProfileStore
import com.varuna.rustify.ui.theme.design.BrightnessMode
import com.varuna.rustify.ui.theme.design.LiquidGlassConfig
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtChip
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.buildDesignTokens
import com.varuna.rustify.ui.toast
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Interactive appearance configurator:
 * - Visual system selector with live miniature previews (Material You, Liquid Glass, Material Glass)
 * - Brightness mode selector (System, Dark, Light)
 * - Accent colour swatches (with >= 48.dp touch targets), Cover and System dynamic chips
 * - OLED pure-black toggle
 *
 * Every change applies immediately in hot without restarting or interrupting playback.
 */
@Composable
internal fun AppearanceSettings() {
    val prefs = LocalAppPlatform.current.prefs()
    val services = LocalAppServices.current
    val system = remember(services) { services.systemAccent() }
    val hardwareBlur = remember(services) { services.supportsRealtimeBlur() }
    val systemInDark = isSystemInDarkTheme()
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors

    Text(
        text = stringResource(Res.string.look_theme_system),
        color = colors.textPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            val previewTokens = remember(mode, ThemeEngine.brightnessMode, systemInDark, ThemeEngine.accent, ThemeEngine.accentChoice, ThemeEngine.isOledBlack, hardwareBlur) {
                val resolvedDark = when (ThemeEngine.brightnessMode) {
                    BrightnessMode.DARK -> true
                    BrightnessMode.LIGHT -> false
                    BrightnessMode.SYSTEM -> systemInDark
                }
                val dynamic = if (mode == ThemeMode.MATERIAL_YOU && (ThemeEngine.accentChoice.isEmpty() || ThemeEngine.accentChoice == ThemeEngine.SYSTEM)) {
                    services.systemColorTokens(resolvedDark)
                } else {
                    null
                }
                buildDesignTokens(
                    mode = mode,
                    brightness = ThemeEngine.brightnessMode,
                    systemInDark = systemInDark,
                    accent = ThemeEngine.accent,
                    isOledBlack = ThemeEngine.isOledBlack,
                    hardwareBlurAvailable = hardwareBlur,
                    systemColors = dynamic,
                    liquidGlassConfig = ThemeEngine.liquidGlassConfig,
                )
            }
            val selected = ThemeEngine.themeMode == mode
            ThemePreviewCard(
                mode = mode,
                selected = selected,
                previewTokens = previewTokens,
                activeColors = colors,
                onClick = { ThemeEngine.setThemeMode(prefs, mode) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (ThemeEngine.themeMode == ThemeMode.LIQUID_GLASS && !hardwareBlur) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.look_liquid_glass_fallback),
            color = colors.textMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )
    }

    if (ThemeEngine.themeMode == ThemeMode.LIQUID_GLASS) {
        Spacer(Modifier.height(14.dp))
        LiquidGlassCustomizationPanel(hardwareBlur = hardwareBlur)
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.look_brightness),
        color = colors.textPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BrightnessMode.entries.forEach { brightness ->
            val label = when (brightness) {
                BrightnessMode.SYSTEM -> Res.string.look_brightness_system
                BrightnessMode.DARK -> Res.string.look_brightness_dark
                BrightnessMode.LIGHT -> Res.string.look_brightness_light
            }
            MjtChip(
                selected = ThemeEngine.brightnessMode == brightness,
                onClick = { ThemeEngine.setBrightnessMode(prefs, brightness) },
                label = { Text(stringResource(label)) },
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.look_colour),
        color = colors.textPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ThemeEngine.COLOURS.forEach { colour ->
            val name = if (colour == ThemeEngine.DEFAULT) "" else ThemeEngine.colorHex(colour)
            val chosen = ThemeEngine.accentChoice == name
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(selected = chosen, role = Role.RadioButton) {
                        ThemeEngine.setAccentChoice(prefs, name, system)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colour)
                        .then(
                            if (chosen) Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                            else Modifier.border(1.dp, colors.outlineVariant, CircleShape)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (chosen) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = com.varuna.rustify.ui.theme.design.ContrastUtils.bestOnColor(colour),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }

    if (system != null) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MjtChip(
                selected = ThemeEngine.accentChoice == ThemeEngine.COVER,
                onClick = { ThemeEngine.setAccentChoice(prefs, ThemeEngine.COVER, system) },
                label = { Text(stringResource(Res.string.look_cover)) },
            )
            MjtChip(
                selected = ThemeEngine.accentChoice == ThemeEngine.SYSTEM,
                onClick = { ThemeEngine.setAccentChoice(prefs, ThemeEngine.SYSTEM, system) },
                label = { Text(stringResource(Res.string.look_system)) },
            )
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MjtChip(
                selected = ThemeEngine.accentChoice == ThemeEngine.COVER,
                onClick = { ThemeEngine.setAccentChoice(prefs, ThemeEngine.COVER, null) },
                label = { Text(stringResource(Res.string.look_cover)) },
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.spacing.minTouchTarget)
            .toggleable(
                value = ThemeEngine.isOledBlack,
                role = Role.Switch,
                onValueChange = { ThemeEngine.setOledBlack(prefs, it) },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.look_black),
            color = colors.textPrimary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(
            checked = ThemeEngine.isOledBlack,
            onCheckedChange = null,
            colors = RustifySwitch.colors(),
        )
    }
}

/**
 * Saveable, restorable and resettable appearance profiles (built-in presets + custom user presets).
 * Applying a profile hot-switches the visual system without interrupting playback.
 */
@Composable
internal fun AppearanceProfilesCard() {
    val platform = LocalAppPlatform.current
    val prefs = remember(platform) { platform.prefs() }
    val services = LocalAppServices.current
    val system = remember(services) { services.systemAccent() }
    val colors = LocalDesignTokens.current.colors
    var profiles by remember(prefs) { mutableStateOf(AppearanceProfileStore.list(prefs)) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val savedMsg = stringResource(Res.string.look_profile_saved, "%1\$s")
    val appliedMsg = stringResource(Res.string.look_profile_applied, "%1\$s")
    val resetMsg = stringResource(Res.string.look_profile_reset_done)

    SettingsCard {
        Text(
            text = stringResource(Res.string.look_profiles_desc),
            color = colors.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            profiles.forEach { profile ->
                val isCurrent = ThemeEngine.themeMode.key == profile.themeMode &&
                    ThemeEngine.brightnessMode.key == profile.brightnessMode &&
                    ThemeEngine.accentChoice == profile.accentChoice &&
                    ThemeEngine.isOledBlack == profile.isOledBlack
                ProfileRow(
                    profile = profile,
                    selected = isCurrent,
                    systemAccent = system,
                    onApply = {
                        AppearanceProfileStore.apply(prefs, profile, system)
                        platform.toast(appliedMsg.replace("%1\$s", profile.name))
                    },
                    onDelete = if (!profile.builtIn) {
                        {
                            AppearanceProfileStore.delete(prefs, profile.id)
                            profiles = AppearanceProfileStore.list(prefs)
                        }
                    } else null,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { newName = ""; showSaveDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.look_profile_save), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    AppearanceProfileStore.resetToDefaults(prefs, system)
                    platform.toast(resetMsg)
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.look_profile_reset), fontSize = 13.sp, maxLines = 1)
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.dialogContainer,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(stringResource(Res.string.look_profile_save_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 32) newName = it },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.look_profile_name_hint)) },
                    colors = backendFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val saved = AppearanceProfileStore.saveCurrent(prefs, newName)
                        profiles = AppearanceProfileStore.list(prefs)
                        showSaveDialog = false
                        platform.toast(savedMsg.replace("%1\$s", saved.name))
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.look_profile_save), color = colors.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.cancel), color = colors.textMuted)
                }
            },
        )
    }
}

@Composable
private fun ProfileRow(
    profile: AppearanceProfile,
    selected: Boolean,
    systemAccent: Color?,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = LocalDesignTokens.current.colors
    val dotColor = remember(profile.accentChoice, systemAccent) {
        profile.resolvedAccentColor(systemAccent)
    }
    val modeLabel = when (profile.resolvedThemeMode()) {
        ThemeMode.MATERIAL_YOU -> stringResource(Res.string.look_material_you)
        ThemeMode.LIQUID_GLASS -> stringResource(Res.string.look_liquid_glass_name)
        ThemeMode.MATERIAL_GLASS -> stringResource(Res.string.look_material_glass)
    }
    val brightLabel = when (profile.resolvedBrightnessMode()) {
        BrightnessMode.SYSTEM -> stringResource(Res.string.look_brightness_system)
        BrightnessMode.DARK -> stringResource(Res.string.look_brightness_dark)
        BrightnessMode.LIGHT -> stringResource(Res.string.look_brightness_light)
    }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onApply),
        shape = shape,
        color = if (selected) colors.secondaryContainer else colors.containerLow,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = if (onDelete != null) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, colors.outlineVariant, CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    color = if (selected) colors.onSecondaryContainer else colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$modeLabel · $brightLabel" + if (profile.isOledBlack) " · OLED" else "",
                    color = if (selected) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = stringResource(Res.string.look_profile_delete),
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    previewTokens: com.varuna.rustify.ui.theme.design.DesignTokens,
    activeColors: com.varuna.rustify.ui.theme.design.ColorTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pc = previewTokens.colors
    val titleRes = when (mode) {
        ThemeMode.MATERIAL_YOU -> Res.string.look_material_you
        ThemeMode.LIQUID_GLASS -> Res.string.look_liquid_glass_name
        ThemeMode.MATERIAL_GLASS -> Res.string.look_material_glass
    }
    val descRes = when (mode) {
        ThemeMode.MATERIAL_YOU -> Res.string.look_material_you_desc
        ThemeMode.LIQUID_GLASS -> Res.string.look_liquid_glass_desc
        ThemeMode.MATERIAL_GLASS -> Res.string.look_material_glass_desc
    }
    val cardShape = RoundedCornerShape(16.dp)
    val borderColor = if (selected) activeColors.primary else activeColors.cardBorder
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        modifier = modifier
            .heightIn(min = 122.dp)
            .clip(cardShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = cardShape,
        color = if (selected) activeColors.secondaryContainer else activeColors.containerLow,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Live miniature canvas previewing the theme's exact background, card, accent & dock.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pc.background)
                    .then(
                        if (previewTokens.surfaces.useAmbientBackdrop) {
                            Modifier.background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        pc.primary.copy(alpha = previewTokens.surfaces.ambientOrbAlpha * 1.4f),
                                        Color.Transparent,
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(6.dp),
            ) {
                // Mini track card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(
                            when (mode) {
                                ThemeMode.MATERIAL_YOU -> RoundedCornerShape(10.dp)
                                ThemeMode.LIQUID_GLASS -> RoundedCornerShape(12.dp)
                                ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(7.dp)
                            }
                        )
                        .background(pc.cardBackground)
                        .border(0.75.dp, pc.cardBorder, when (mode) {
                            ThemeMode.MATERIAL_YOU -> RoundedCornerShape(10.dp)
                            ThemeMode.LIQUID_GLASS -> RoundedCornerShape(12.dp)
                            ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(7.dp)
                        })
                        .padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(if (mode == ThemeMode.MATERIAL_YOU) CircleShape else RoundedCornerShape(4.dp))
                            .background(pc.primary)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth(0.78f).height(4.dp).clip(CircleShape).background(pc.textPrimary))
                        Box(Modifier.fillMaxWidth(0.52f).height(3.dp).clip(CircleShape).background(pc.textMuted))
                    }
                }

                // Mini floating dock
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(
                            when (mode) {
                                ThemeMode.MATERIAL_YOU -> RoundedCornerShape(50)
                                ThemeMode.LIQUID_GLASS -> RoundedCornerShape(50)
                                ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(6.dp)
                            }
                        )
                        .background(pc.dockBackground)
                        .border(
                            0.75.dp,
                            pc.dockBorder,
                            when (mode) {
                                ThemeMode.MATERIAL_YOU -> RoundedCornerShape(50)
                                ThemeMode.LIQUID_GLASS -> RoundedCornerShape(50)
                                ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(6.dp)
                            },
                        )
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(Modifier.width(16.dp).height(6.dp).clip(CircleShape).background(pc.primary))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(pc.textSecondary))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(pc.textSecondary))
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(activeColors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = activeColors.onPrimary,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(titleRes),
                color = if (selected) activeColors.onSecondaryContainer else activeColors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(descRes),
                color = if (selected) activeColors.onSecondaryContainer.copy(alpha = 0.85f) else activeColors.textMuted,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiquidGlassCustomizationPanel(hardwareBlur: Boolean) {
    val prefs = LocalAppPlatform.current.prefs()
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val cfg = ThemeEngine.liquidGlassConfig
    val isDark = tokens.isDark
    val panelShape = RoundedCornerShape(18.dp)
    val previewShape = RoundedCornerShape(cfg.cornerRadiusDp.dp)
    val previewDockShape = RoundedCornerShape((cfg.cornerRadiusDp + 4f).coerceIn(14f, 34f).dp)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = panelShape,
        color = colors.containerLow,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.look_lg_customize_title),
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.look_lg_preview_label),
                        color = colors.textMuted,
                        fontSize = 11.sp,
                    )
                }
                TextButton(
                    onClick = { ThemeEngine.resetLiquidGlassConfig(prefs) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.look_lg_reset), color = colors.primary, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Live interactive miniature preview showing backdrop orbs + frosted dock & card.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.background),
            ) {
                // Colorful background layer behind the glass surface (blurred when hardware blur is available).
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (hardwareBlur) Modifier.blur((cfg.blurRadiusDp * 0.45f).dp) else Modifier),
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 4.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.65f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 4.dp)
                            .clip(CircleShape)
                            .background(colors.tertiary.copy(alpha = 0.58f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(colors.secondary.copy(alpha = 0.52f)),
                    )
                }

                // Frosted mini-card + floating dock overlay reflecting the active LiquidGlassConfig.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(previewShape)
                            .background(colors.cardBackground)
                            .border(
                                width = (0.75f + cfg.borderGlow * 1.1f).dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        colors.cardBorder,
                                        colors.primary.copy(alpha = (0.12f + cfg.borderGlow * 0.35f)),
                                    )
                                ),
                                shape = previewShape,
                            )
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(colors.primary))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(Modifier.width(92.dp).height(6.dp).clip(CircleShape).background(colors.textPrimary))
                                Box(Modifier.width(56.dp).height(4.dp).clip(CircleShape).background(colors.textSecondary))
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(previewDockShape)
                            .background(colors.dockBackground)
                            .border(
                                width = (0.75f + cfg.borderGlow * 1.1f).dp,
                                color = colors.dockBorder,
                                shape = previewDockShape,
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(Modifier.width(42.dp).height(10.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.85f)))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.textSecondary))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.textSecondary))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.textSecondary))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            GlassSliderRow(
                label = stringResource(Res.string.look_lg_blur),
                valueLabel = "${cfg.blurRadiusDp.roundToInt()} dp",
                value = cfg.blurRadiusDp,
                range = LiquidGlassConfig.MIN_BLUR_DP..LiquidGlassConfig.MAX_BLUR_DP,
                onValueChange = { ThemeEngine.setLiquidGlassConfig(prefs, cfg.copy(blurRadiusDp = it)) },
                enabled = hardwareBlur,
            )
            GlassSliderRow(
                label = stringResource(Res.string.look_lg_opacity),
                valueLabel = "${(cfg.surfaceOpacity * 100f).roundToInt()}%",
                value = cfg.surfaceOpacity,
                range = LiquidGlassConfig.MIN_OPACITY..LiquidGlassConfig.MAX_OPACITY,
                onValueChange = { ThemeEngine.setLiquidGlassConfig(prefs, cfg.copy(surfaceOpacity = it)) },
            )
            GlassSliderRow(
                label = stringResource(Res.string.look_lg_glow),
                valueLabel = "${(cfg.borderGlow * 100f).roundToInt()}%",
                value = cfg.borderGlow,
                range = 0f..1f,
                onValueChange = { ThemeEngine.setLiquidGlassConfig(prefs, cfg.copy(borderGlow = it)) },
            )
            GlassSliderRow(
                label = stringResource(Res.string.look_lg_tint),
                valueLabel = "${(cfg.surfaceTint * 100f).roundToInt()}%",
                value = cfg.surfaceTint,
                range = 0f..LiquidGlassConfig.MAX_TINT,
                onValueChange = { ThemeEngine.setLiquidGlassConfig(prefs, cfg.copy(surfaceTint = it)) },
            )
            GlassSliderRow(
                label = stringResource(Res.string.look_lg_radius),
                valueLabel = "${cfg.cornerRadiusDp.roundToInt()} dp",
                value = cfg.cornerRadiusDp,
                range = LiquidGlassConfig.MIN_RADIUS_DP..LiquidGlassConfig.MAX_RADIUS_DP,
                onValueChange = { ThemeEngine.setLiquidGlassConfig(prefs, cfg.copy(cornerRadiusDp = it)) },
            )
        }
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
) {
    val colors = LocalDesignTokens.current.colors
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = if (enabled) colors.textPrimary else colors.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = valueLabel,
                color = if (enabled) colors.primary else colors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        )
    }
}

package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.LyricLine
import com.varuna.rustify.bridge.LyricsResult
import com.varuna.rustify.bridge.TrackRef
import com.varuna.rustify.bridge.effectiveCoverUrl
import com.varuna.rustify.bridge.sungUntil
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.player.PlayerController
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.LyricsTranslation
import com.varuna.rustify.ui.appString
import com.varuna.rustify.ui.languageDisplayName
import com.varuna.rustify.ui.playPauseLabel
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtBackdrop
import com.varuna.rustify.ui.theme.design.MjtSurface
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.mjtSurface
import com.varuna.rustify.ui.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Lyrics from another provider by swiping sideways (5.0.1).
 * One dot per enabled provider with its name beside them. A swipe or a tap asks that provider alone;
 * when it has the song, it is remembered for this track.
 */
@Composable
internal fun LyricsProviderSwitcher(
    track: FullTrack,
    current: LyricsResult?,
    onChange: (LyricsResult?) -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = LocalDesignTokens.current.colors
    val lyrics = LocalAppServices.current.lyrics
    val trackId = track.id
    val providers = remember(trackId, current?.providerId) { trackId?.let { lyrics.providersFor(it) }.orEmpty() }
    if (trackId == null || providers.size < 2) {
        content()
        return
    }
    val scope = rememberCoroutineScope()
    var asking by remember(trackId) { mutableStateOf<String?>(null) }
    var nothingFrom by remember(trackId) { mutableStateOf<String?>(null) }
    val shown = current?.providerId
    val index = providers.indexOf(shown).coerceAtLeast(0)
    val names = com.varuna.rustify.bridge.lyricsProviderNames()
    fun nameOf(id: String): String = names[id] ?: id
    fun open(target: Int) {
        val id = providers.getOrNull(target.mod(providers.size)) ?: return
        if (id == shown || asking != null) return
        asking = id
        nothingFrom = null
        scope.launch {
            val r = lyrics.fetchFrom(
                trackId, id, track.artists.firstOrNull()?.name ?: "", track.name, track.durationMs / 1000,
            )
            asking = null
            if (r != null) {
                lyrics.choose(trackId, id)
                onChange(r)
            } else {
                nothingFrom = id
            }
        }
    }
    Column(
        modifier = Modifier.pointerInput(trackId, shown) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onHorizontalDrag = { _, dx -> dragged += dx },
                onDragEnd = {
                    if (dragged < -120f) open(index + 1) else if (dragged > 120f) open(index - 1)
                },
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            providers.forEachIndexed { i, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (i == index) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == index) colors.textPrimary else colors.textMuted.copy(alpha = 0.55f))
                        .clickable { open(i) },
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    asking != null -> stringResource(Res.string.lyrics_provider_asking, nameOf(asking!!))
                    nothingFrom != null -> stringResource(Res.string.lyrics_provider_nothing, nameOf(nothingFrom!!))
                    else -> nameOf(providers[index])
                },
                color = colors.textMuted,
                fontSize = 12.sp,
            )
        }
        content()
    }
}

private const val KEY_TRANSLATE = "lyrics_translate"

@Composable
fun LyricsView(
    lyricsResult: LyricsResult?,
    isLoading: Boolean,
    positionMs: () -> Long,
    offsetMs: Long = 0L,
    listState: LazyListState,
    accentColor: Color = LocalDesignTokens.current.colors.primary,
    /** Identifies the track for the translation cache. */
    trackKey: String? = null,
    /** The song, for sharing some of its lines; without it they are not offered. */
    track: FullTrack? = null,
    /** Whether the song is sounding: timed words fill in between two of the player's positions. */
    playing: Boolean = false,
    /** Goes to a line that is tapped; without it a tap does nothing. */
    onSeek: ((Long) -> Unit)? = null,
    /** The whole screen's: bigger letters, no box around them. */
    large: Boolean = false,
    /** Opens the editor of the lyrics' times ([LyricsTimer]); without it the button is not there. */
    onEdit: (() -> Unit)? = null,
    /** Opens the whole screen's; without it the button is not there. */
    onExpand: (() -> Unit)? = null,
    /** When true, fills the cover showcase slot cleanly without fixed min/max heights. */
    embedded: Boolean = false,
) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val services = LocalAppServices.current
    val platform = com.varuna.rustify.ui.LocalAppPlatform.current
    val prefs = remember { platform.prefs() }
    var translateOn by remember { mutableStateOf(prefs.getBoolean(KEY_TRANSLATE, false)) }
    var askedNow by remember(trackKey) { mutableStateOf(false) }

    val sourceLines = remember(lyricsResult) {
        lyricsResult?.synced?.takeIf { it.isNotEmpty() }?.map { it.text }
            ?: lyricsResult?.plain?.lines()
            ?: emptyList()
    }

    var translation by remember(sourceLines) { mutableStateOf<LyricsTranslation?>(null) }
    var partialTranslation by remember(sourceLines) { mutableStateOf<LyricsTranslation?>(null) }
    LaunchedEffect(translateOn, sourceLines) {
        if (translateOn && translation == null && sourceLines.isNotEmpty()) {
            val kept = com.varuna.rustify.ui.KeptTranslations(platform.cacheDir)
            val target = services.translationTarget()
            val sung = lyricsResult?.synced?.indexOfLast { it.timeMs <= positionMs() - offsetMs }?.coerceAtLeast(0) ?: 0
            translation = kept.of(sourceLines, target) ?: services.translateLyrics(
                "${trackKey.orEmpty()}#${sourceLines.hashCode()}", sourceLines, sung,
                onProgress = { partial -> partialTranslation = partial },
            ).also { if (it is LyricsTranslation.Translated) kept.keep(sourceLines, target, it) }
        }
    }
    val translated = ((translation ?: partialTranslation) as? LyricsTranslation.Translated)?.lines?.takeIf { translateOn }

    var romanizeOn by remember { mutableStateOf(prefs.getBoolean("lyrics_romanize", false)) }
    var romanized by remember(sourceLines) { mutableStateOf<List<String?>?>(null) }
    LaunchedEffect(sourceLines) {
        if (sourceLines.any { line -> line.any { it.code >= 0x370 && it.isLetter() } }) {
            romanized = runCatching { com.varuna.rustify.bridge.CoreRequests.romanize(sourceLines) }.getOrNull()
                ?.takeIf { lines -> lines.any { it != null } }
        }
    }

    val under: List<List<String>>? = listOfNotNull(romanized?.takeIf { romanizeOn }, translated)
        .takeIf { it.isNotEmpty() }
        ?.let { sets -> sourceLines.indices.map { i -> sets.mapNotNull { it.getOrNull(i)?.takeIf(String::isNotBlank) } } }

    LaunchedEffect(translation, partialTranslation, translateOn) {
        if (!translateOn || !askedNow) return@LaunchedEffect
        fun name(code: String) = languageDisplayName(code.substringBefore('-'))
        val msg = when (val o = translation ?: partialTranslation) {
            is LyricsTranslation.Downloading ->
                appString(Res.string.lyrics_translate_downloading, name(o.language))
            is LyricsTranslation.NotNeeded -> when {
                o.language == "und" -> appString(Res.string.lyrics_translate_unknown)
                o.language.endsWith("-Latn") -> appString(Res.string.lyrics_translate_romanised, name(o.language))
                o.language == services.translationTarget() -> appString(Res.string.lyrics_translate_same)
                else -> appString(Res.string.lyrics_translate_unsupported, name(o.language))
            }
            is LyricsTranslation.Failed ->
                if (o.reason == LyricsTranslation.UNAVAILABLE) appString(Res.string.feature_not_on_platform)
                else appString(Res.string.lyrics_translate_failed, o.reason)
            else -> null
        }
        msg?.let { platform.toast(it, long = true) }
    }

    val hasSynced = !lyricsResult?.synced.isNullOrEmpty()
    val hasPlain = lyricsResult?.plain != null && !hasSynced
    val synced = lyricsResult?.synced.orEmpty()
    val currentIdx by remember(synced, offsetMs) {
        derivedStateOf {
            if (synced.isEmpty()) -1
            else synced.indexOfLast { it.timeMs <= positionMs() + offsetMs }.coerceAtLeast(0)
        }
    }
    var sharing by remember(trackKey) { mutableStateOf<Int?>(null) }

    val containerModifier = when {
        large -> Modifier.fillMaxSize()
        embedded -> Modifier
            .fillMaxSize()
            .mjtSurface(tier = SurfaceTier.CARD, tint = accentColor, tokens = tokens)
        else -> Modifier
            .fillMaxWidth()
            .mjtSurface(tier = SurfaceTier.CARD, tint = accentColor, tokens = tokens)
    }

    Column(modifier = containerModifier) {
        Box(
            modifier = when {
                large -> Modifier.weight(1f).fillMaxWidth()
                embedded -> Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                else -> Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 340.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            },
        ) {
            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accentColor, modifier = Modifier.size(32.dp))
                    }
                }
                lyricsResult == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.lyrics_not_found),
                            color = colors.textMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                hasSynced -> {
                    val blurCapable = LocalAppServices.current.supportsRealtimeBlur()
                    val fadeMask = remember {
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.12f to Color.Black,
                            0.88f to Color.Black,
                            1f to Color.Transparent,
                        )
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
                            },
                        contentPadding = PaddingValues(
                            horizontal = if (large) 20.dp else 8.dp,
                            vertical = if (large) 120.dp else if (embedded) 52.dp else 16.dp,
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        itemsIndexed(synced) { index, line ->
                            val isActive = index == currentIdx
                            val distance = if (currentIdx >= 0) abs(index - currentIdx) else 2
                            SyncedLine(
                                line = line,
                                isActive = isActive,
                                distance = distance,
                                positionMs = positionMs,
                                offsetMs = offsetMs,
                                playing = playing,
                                large = large,
                                blurCapable = blurCapable,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (onSeek == null) Modifier
                                        else Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSeek((line.timeMs - offsetMs).coerceAtLeast(0)) }
                                    )
                                    .padding(
                                        horizontal = 6.dp,
                                        vertical = if (isActive) (if (large) 12.dp else 8.dp) else 5.dp,
                                    ),
                            )
                            under?.getOrNull(index)?.takeIf { it.isNotEmpty() }?.joinToString("\n")?.let { t ->
                                Text(
                                    text = t,
                                    color = if (isActive) accentColor else colors.textMuted.copy(alpha = 0.65f),
                                    fontSize = if (large) 17.sp else 13.sp,
                                    fontStyle = FontStyle.Italic,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                hasPlain -> {
                    // Clean static presentation when no real timestamps exist — zero fake sync.
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = if (large) 20.dp else 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MjtSurface(
                            shape = CircleShape,
                            tier = SurfaceTier.CHIP,
                            tint = accentColor,
                            modifier = Modifier.padding(bottom = 14.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.lyrics_unsynced_label),
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = if (under != null) {
                                lyricsResult.plain.orEmpty().lines().mapIndexed { i, l ->
                                    val t = under.getOrNull(i).orEmpty().joinToString("\n")
                                    if (t.isBlank()) l else "$l\n($t)"
                                }.joinToString("\n")
                            } else {
                                lyricsResult.plain.orEmpty()
                            },
                            color = colors.textSecondary,
                            fontSize = if (large) 20.sp else 15.sp,
                            lineHeight = if (large) 34.sp else 24.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        )
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.lyrics_not_found),
                            color = colors.textMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // Dedicated bottom toolbar (>= 48.dp touch targets) so actions never overlap lyric lines.
        val showToolbar = !isLoading && (sourceLines.isNotEmpty() || onEdit != null)
        if (showToolbar) {
            HorizontalDivider(color = colors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (romanized != null) {
                    val label = stringResource(Res.string.lyrics_romanize)
                    TextButton(
                        onClick = { romanizeOn = !romanizeOn; prefs.putBoolean("lyrics_romanize", romanizeOn) },
                        modifier = Modifier.size(48.dp).semantics { contentDescription = label },
                    ) {
                        Text(
                            "Aa",
                            color = if (romanizeOn) accentColor else colors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (sourceLines.isNotEmpty()) {
                    val notNeeded = translation is LyricsTranslation.NotNeeded
                    val failed = translation is LyricsTranslation.Failed
                    IconButton(
                        onClick = {
                            translateOn = !translateOn
                            askedNow = translateOn
                            prefs.putBoolean(KEY_TRANSLATE, translateOn)
                            if (failed) translation = null
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        if (translateOn && translation == null) {
                            CircularProgressIndicator(
                                color = accentColor,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = stringResource(Res.string.lyrics_translate),
                                tint = when {
                                    translateOn && translated != null -> accentColor
                                    translateOn && (notNeeded || failed) -> colors.textMuted
                                    else -> colors.textSecondary
                                },
                            )
                        }
                    }
                }
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.lyrics_time),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (onExpand != null && sourceLines.isNotEmpty()) {
                    IconButton(onClick = onExpand, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.Fullscreen,
                            contentDescription = stringResource(Res.string.lyrics_full_screen),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                if (track != null && sourceLines.any { it.isNotBlank() }) {
                    IconButton(
                        onClick = {
                            sharing = if (currentIdx >= 0) currentIdx else 0
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(Res.string.lyrics_card_share),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (track != null) {
        sharing?.let { LyricsCardDialog(track, sourceLines, it) { sharing = null } }
    }
}

/** Compatibility overload for direct callers and [TimedLyricsTest]. */
@Composable
internal fun SyncedLine(
    line: LyricLine,
    isActive: Boolean,
    positionMs: Long,
    playing: Boolean,
    large: Boolean,
    modifier: Modifier,
) = SyncedLine(
    line = line,
    isActive = isActive,
    distance = if (isActive) 0 else 2,
    positionMs = { positionMs },
    offsetMs = 0L,
    playing = playing,
    large = large,
    modifier = modifier,
)

/** One synced line: clear hierarchy between active, adjacent and distant lines; word-by-word when truly timed. */
@Composable
internal fun SyncedLine(
    line: LyricLine,
    isActive: Boolean,
    distance: Int,
    positionMs: () -> Long,
    offsetMs: Long,
    playing: Boolean,
    large: Boolean,
    modifier: Modifier,
    blurCapable: Boolean = false,
) {
    val colors = LocalDesignTokens.current.colors
    val timed = isActive && line.words.isNotEmpty()
    val smoothPos = if (timed) rememberSmoothPosition(positionMs() + offsetMs, playing) else null
    var layout by remember(line) { mutableStateOf<TextLayoutResult?>(null) }

    val targetAlpha = when {
        isActive -> 1f
        distance == 1 -> 0.60f
        else -> 0.30f
    }
    val targetScale = when {
        isActive -> 1.06f
        distance == 1 -> 0.97f
        else -> 0.93f
    }
    val targetBlur = when {
        !blurCapable || isActive -> 0.dp
        distance == 1 -> 1.1.dp
        else -> 2.1.dp
    }
    val lineAlpha by animateFloatAsState(targetAlpha, tween(260), label = "lyric_alpha")
    val lineScale by animateFloatAsState(
        targetScale,
        spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "lyric_scale",
    )
    val lineBlur by animateDpAsState(targetBlur, tween(260), label = "lyric_blur")

    val baseColor = if (timed) colors.textPrimary.copy(alpha = 0.40f) else colors.textPrimary
    Text(
        text = line.text.ifBlank { "♪" },
        color = baseColor,
        fontSize = when {
            large && isActive -> 28.sp
            large -> 22.sp
            isActive -> 19.sp
            else -> 15.sp
        },
        lineHeight = if (large) 36.sp else TextUnit.Unspecified,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center,
        onTextLayout = { if (timed) layout = it },
        modifier = modifier
            .then(if (blurCapable && lineBlur > 0.dp) Modifier.blur(lineBlur) else Modifier)
            .graphicsLayer {
                alpha = if (timed) 1f else lineAlpha
                scaleX = lineScale
                scaleY = lineScale
            }
            .then(
                if (smoothPos == null) Modifier else Modifier.drawWithContent {
                    drawContent()
                    val text = layout ?: return@drawWithContent
                    val sung = line.sungUntil(smoothPos.value)
                    if (sung > 0f) clipPath(sungPath(text, sung)) { drawText(text, color = colors.textPrimary) }
                }
            ),
    )
}

/** The area of the first [sung] characters, the last of them in part. */
private fun sungPath(text: TextLayoutResult, sung: Float): Path {
    val length = text.layoutInput.text.length
    val whole = sung.toInt().coerceIn(0, length)
    val path = if (whole > 0) text.getPathForRange(0, whole) else Path()
    val part = sung - whole
    if (part > 0f && whole < length) {
        val box = text.getBoundingBox(whole)
        path.addRect(
            if (text.getBidiRunDirection(whole) == ResolvedTextDirection.Rtl) Rect(box.right - box.width * part, box.top, box.right, box.bottom)
            else Rect(box.left, box.top, box.left + box.width * part, box.bottom)
        )
    }
    return path
}

/** Full-screen lyrics dialog adapted to the active theme; keeps the screen awake. */
@Composable
internal fun LyricsFullScreen(
    track: FullTrack,
    lines: List<LyricLine>,
    playing: Boolean,
    onPlayPause: () -> Unit,
    onDismiss: () -> Unit,
    lyrics: @Composable () -> Unit,
) {
    val colors = LocalDesignTokens.current.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().keepScreenOn()) {
            MjtBackdrop(coverUrl = track.effectiveCoverUrl())
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(track.name, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(track.artists.joinToString(", ") { it.name }, color = colors.textSecondary, fontSize = 14.sp, maxLines = 1)
                    }
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            tint = colors.textPrimary,
                            contentDescription = playPauseLabel(playing),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.lyrics_close), tint = colors.textPrimary)
                    }
                }
                KaraokeBar(Modifier.padding(top = 4.dp))
                KaraokeScore(track.id, lines)
                Box(Modifier.weight(1f).fillMaxWidth()) { lyrics() }
            }
        }
    }
}

/** Persistent setting controlling the compact 1-line synced lyric strip above the cover art. */
object PlayerLyricsStripSettings {
    const val KEY = "player_lyrics_strip"
    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun load(prefs: KeyValueStore) {
        _enabled.value = prefs.getBoolean(KEY, true)
    }

    fun set(prefs: KeyValueStore, value: Boolean) {
        prefs.putBoolean(KEY, value)
        _enabled.value = value
    }
}

@Composable
internal fun LyricsStripSettingSection() {
    val platform = LocalAppPlatform.current
    val prefs = remember(platform) { platform.prefs() }
    LaunchedEffect(prefs) { PlayerLyricsStripSettings.load(prefs) }
    val enabled by PlayerLyricsStripSettings.enabled.collectAsState()
    SettingsCard {
        SettingSwitchRow(
            title = stringResource(Res.string.player_lyrics_strip_title),
            desc = stringResource(Res.string.player_lyrics_strip_desc),
            checked = enabled,
        ) { PlayerLyricsStripSettings.set(prefs, it) }
    }
}

/**
 * Compact clock-isolated single-line synced lyric pill shown above the cover art in `TrackScreen`.
 * Reads [positionMs] strictly inside its own `derivedStateOf`, so the rest of `TrackScreen` never
 * recomposes on the 2 Hz playback clock. Hidden cleanly when no real timestamps exist.
 */
@Composable
internal fun LiveLyricStrip(
    trackId: String?,
    lyricsResult: LyricsResult?,
    offsetMs: Long,
    positionMs: () -> Long,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val synced = lyricsResult?.synced.orEmpty()
    if (synced.isEmpty()) return
    val colors = LocalDesignTokens.current.colors
    val currentText by remember(trackId, synced, offsetMs) {
        derivedStateOf {
            val idx = synced.indexOfLast { it.timeMs <= positionMs() + offsetMs }
            if (idx < 0) "" else synced[idx].text.trim()
        }
    }
    if (currentText.isEmpty()) return

    MjtSurface(
        shape = CircleShape,
        tier = SurfaceTier.CHIP,
        tint = accentColor,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = currentText,
                transitionSpec = {
                    (slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(200))) togetherWith
                        (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(150)))
                },
                label = "live_lyric_strip_line",
            ) { line ->
                Text(
                    text = line,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Full-screen Apple Music / SimpMusic-inspired lyrics view laid directly over the animated
 * cover-color backdrop with compact header, large left-aligned animated synced typography,
 * tap-to-seek on real timestamps, honest static fallback when unsynced, and bottom actions.
 */
@Composable
internal fun AppleMusicLyricsOverlay(
    track: FullTrack,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    isPlaying: Boolean,
    isCurrentTrack: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    positionMs: () -> Long,
    accentColor: Color,
    audioPlayerService: PlayerController,
    onPlayPause: () -> Unit,
    onLyricsChanged: (LyricsResult?) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val services = LocalAppServices.current
    val platform = LocalAppPlatform.current
    val prefs = remember { platform.prefs() }
    val blurCapable = remember(services) { services.supportsRealtimeBlur() }
    val lyricsDir = platform.filesDir
    val lyricsOffsetVersion by com.varuna.rustify.bridge.LyricsOffsetStore.version.collectAsState()
    val lyricOffsetMs = remember(track.id, lyricsOffsetVersion) {
        com.varuna.rustify.bridge.LyricsOffsetStore.get(lyricsDir, track.id ?: "")
    }
    val sung = rememberSungLyrics(track.id, lyricsResult)
    val synced = sung?.synced.orEmpty()
    val hasSynced = synced.isNotEmpty()
    val hasPlain = sung?.plain != null && !hasSynced
    val listState = rememberLazyListState()

    val currentIdx by remember(synced, lyricOffsetMs) {
        derivedStateOf {
            if (synced.isEmpty()) -1
            else synced.indexOfLast { it.timeMs <= positionMs() + lyricOffsetMs }.coerceAtLeast(0)
        }
    }
    var browsing by remember(track.id) { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.DragInteraction.Start -> browsing = true
                is androidx.compose.foundation.interaction.DragInteraction.Stop,
                is androidx.compose.foundation.interaction.DragInteraction.Cancel -> {
                    delay(4_000L)
                    browsing = false
                }
            }
        }
    }
    LaunchedEffect(currentIdx, browsing) {
        if (browsing || currentIdx < 0) return@LaunchedEffect
        runCatching { listState.animateScrollToItem(currentIdx) }
    }

    val sourceLines = remember(sung) {
        if (hasSynced) synced.map { it.text } else sung?.plain?.lines().orEmpty()
    }
    var translateOn by remember { mutableStateOf(prefs.getBoolean(KEY_TRANSLATE, false)) }
    var translation by remember(sourceLines) { mutableStateOf<LyricsTranslation?>(null) }
    var partialTranslation by remember(sourceLines) { mutableStateOf<LyricsTranslation?>(null) }
    LaunchedEffect(translateOn, sourceLines) {
        if (translateOn && translation == null && sourceLines.isNotEmpty()) {
            val kept = com.varuna.rustify.ui.KeptTranslations(platform.cacheDir)
            val target = services.translationTarget()
            val fromIdx = if (hasSynced) currentIdx.coerceAtLeast(0) else 0
            translation = kept.of(sourceLines, target) ?: services.translateLyrics(
                "${track.id.orEmpty()}#${sourceLines.hashCode()}",
                sourceLines,
                fromIdx,
                onProgress = { partialTranslation = it },
            ).also { if (it is LyricsTranslation.Translated) kept.keep(sourceLines, target, it) }
        }
    }
    val translated = ((translation ?: partialTranslation) as? LyricsTranslation.Translated)?.lines?.takeIf { translateOn }

    var romanizeOn by remember { mutableStateOf(prefs.getBoolean("lyrics_romanize", false)) }
    var romanized by remember(sourceLines) { mutableStateOf<List<String?>?>(null) }
    LaunchedEffect(sourceLines) {
        if (sourceLines.any { line -> line.any { it.code >= 0x370 && it.isLetter() } }) {
            romanized = runCatching { com.varuna.rustify.bridge.CoreRequests.romanize(sourceLines) }.getOrNull()
                ?.takeIf { lines -> lines.any { it != null } }
        }
    }
    val under: List<List<String>>? = listOfNotNull(romanized?.takeIf { romanizeOn }, translated)
        .takeIf { it.isNotEmpty() }
        ?.let { sets -> sourceLines.indices.map { i -> sets.mapNotNull { it.getOrNull(i)?.takeIf(String::isNotBlank) } } }

    var timing by remember(track.id) { mutableStateOf(false) }
    var sharing by remember(track.id) { mutableStateOf<Int?>(null) }
    val fadeMask = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.10f to Color.Black,
            0.90f to Color.Black,
            1f to Color.Transparent,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .keepScreenOn()
            .background(colors.background.copy(alpha = if (colors.isDark) 0.36f else 0.48f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // Compact Apple Music-style top header.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val cover = track.effectiveCoverUrl()
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.containerHigh)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!cover.isNullOrEmpty()) {
                        AsyncImage(
                            model = cover,
                            contentDescription = track.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = colors.textMuted)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.name,
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artists.joinToString(", ") { it.name },
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tokens = tokens),
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(Res.string.lyrics_close),
                        tint = colors.textPrimary,
                    )
                }
            }

            if (isCurrentTrack) {
                KaraokeBar(Modifier.padding(bottom = 4.dp)) {}
                KaraokeScore(track.id, synced)
            }

            // Provider switcher + central wide lyrics viewport.
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LyricsProviderSwitcher(track = track, current = lyricsResult, onChange = onLyricsChanged) {
                    when {
                        lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accentColor, modifier = Modifier.size(34.dp))
                        }
                        sung == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.lyrics_not_found),
                                color = colors.textMuted,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                        hasSynced -> Box(Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
                                    },
                                contentPadding = PaddingValues(top = 64.dp, bottom = 140.dp),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                itemsIndexed(synced) { index, line ->
                                    val isActive = index == currentIdx
                                    val distance = if (currentIdx >= 0) abs(index - currentIdx) else 2
                                    AppleMusicLyricLine(
                                        line = line,
                                        isActive = isActive,
                                        distance = distance,
                                        positionMs = positionMs,
                                        offsetMs = lyricOffsetMs,
                                        playing = isPlaying && isCurrentTrack,
                                        blurCapable = blurCapable,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(
                                                if (isCurrentTrack) Modifier.clickable {
                                                    browsing = false
                                                    audioPlayerService.seekTo((line.timeMs - lyricOffsetMs).coerceAtLeast(0L))
                                                } else Modifier
                                            )
                                            .padding(vertical = if (isActive) 13.dp else 9.dp, horizontal = 4.dp),
                                    )
                                    under?.getOrNull(index)?.takeIf { it.isNotEmpty() }?.joinToString("\n")?.let { extra ->
                                        Text(
                                            text = extra,
                                            color = if (isActive) accentColor else colors.textMuted.copy(alpha = 0.65f),
                                            fontSize = 16.sp,
                                            fontStyle = FontStyle.Italic,
                                            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 4.dp),
                                        )
                                    }
                                }
                            }
                            if (browsing && currentIdx >= 0) {
                                TextButton(
                                    onClick = { browsing = false },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 8.dp)
                                        .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tint = accentColor, tokens = tokens)
                                        .heightIn(min = 40.dp),
                                ) {
                                    Text(stringResource(Res.string.lyrics_follow_resume), color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        hasPlain -> {
                            // Clean static typography when no real timestamps exist — zero fake sync.
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                MjtSurface(
                                    shape = CircleShape,
                                    tier = SurfaceTier.CHIP,
                                    tint = accentColor,
                                    modifier = Modifier.padding(bottom = 18.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.lyrics_unsynced_label),
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                                Text(
                                    text = if (under != null) {
                                        sung.plain.orEmpty().lines().mapIndexed { i, l ->
                                            val extra = under.getOrNull(i).orEmpty().joinToString("\n")
                                            if (extra.isBlank()) l else "$l\n($extra)"
                                        }.joinToString("\n")
                                    } else {
                                        sung.plain.orEmpty()
                                    },
                                    color = colors.textPrimary.copy(alpha = 0.90f),
                                    fontSize = 23.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
                                )
                            }
                        }
                        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.lyrics_not_found),
                                color = colors.textMuted,
                                fontSize = 16.sp,
                            )
                        }
                    }
                }
            }

            // Compact bottom transport + lyrics actions bar.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp, top = 6.dp)
                    .mjtSurface(shape = CircleShape, tier = SurfaceTier.DOCK, tint = accentColor, tokens = tokens)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = { audioPlayerService.skipToPrevious() }, enabled = hasPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(Res.string.widget_previous), tint = colors.textPrimary)
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (isPlaying && isCurrentTrack) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = playPauseLabel(isPlaying && isCurrentTrack),
                        tint = accentColor,
                        modifier = Modifier.size(30.dp),
                    )
                }
                IconButton(onClick = { audioPlayerService.skipToNext() }, enabled = hasNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = stringResource(Res.string.widget_next), tint = colors.textPrimary)
                }
                if (romanized != null) {
                    val label = stringResource(Res.string.lyrics_romanize)
                    TextButton(
                        onClick = { romanizeOn = !romanizeOn; prefs.putBoolean("lyrics_romanize", romanizeOn) },
                        modifier = Modifier.size(48.dp).semantics { contentDescription = label },
                    ) {
                        Text("Aa", color = if (romanizeOn) accentColor else colors.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
                if (sourceLines.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            translateOn = !translateOn
                            prefs.putBoolean(KEY_TRANSLATE, translateOn)
                            if (translation is LyricsTranslation.Failed) translation = null
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Default.Translate,
                            contentDescription = stringResource(Res.string.lyrics_translate),
                            tint = if (translateOn && translated != null) accentColor else colors.textSecondary,
                        )
                    }
                }
                if (isCurrentTrack && track.id != null && !TrackRef.isStream(track.id)) {
                    IconButton(onClick = { timing = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.lyrics_time), tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
                if (sourceLines.any { it.isNotBlank() }) {
                    IconButton(onClick = { sharing = if (currentIdx >= 0) currentIdx else 0 }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Share, contentDescription = stringResource(Res.string.lyrics_card_share), tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    if (timing) LyricsTimer(track, lyricsResult, audioPlayerService, onChanged = onLyricsChanged) { timing = false }
    sharing?.let { LyricsCardDialog(track, sourceLines, it) { sharing = null } }
}

@Composable
private fun AppleMusicLyricLine(
    line: LyricLine,
    isActive: Boolean,
    distance: Int,
    positionMs: () -> Long,
    offsetMs: Long,
    playing: Boolean,
    blurCapable: Boolean,
    modifier: Modifier,
) {
    val colors = LocalDesignTokens.current.colors
    val timed = isActive && line.words.isNotEmpty()
    val smoothPos = if (timed) rememberSmoothPosition(positionMs() + offsetMs, playing) else null
    var layout by remember(line) { mutableStateOf<TextLayoutResult?>(null) }

    val targetAlpha = when {
        isActive -> 1f
        distance == 1 -> 0.54f
        else -> 0.26f
    }
    val targetScale = when {
        isActive -> 1.05f
        distance == 1 -> 0.98f
        else -> 0.95f
    }
    val targetBlur = when {
        !blurCapable || isActive -> 0.dp
        distance == 1 -> 1.4.dp
        else -> 2.6.dp
    }
    val alpha by animateFloatAsState(targetAlpha, tween(260), label = "am_lyric_alpha")
    val scale by animateFloatAsState(targetScale, spring(dampingRatio = 0.74f, stiffness = 320f), label = "am_lyric_scale")
    val blur by animateDpAsState(targetBlur, tween(260), label = "am_lyric_blur")

    val baseColor = if (timed) colors.textPrimary.copy(alpha = 0.36f) else colors.textPrimary
    Text(
        text = line.text.ifBlank { "♪" },
        color = baseColor,
        fontSize = if (isActive) 28.sp else 22.sp,
        lineHeight = if (isActive) 36.sp else 30.sp,
        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
        textAlign = TextAlign.Start,
        onTextLayout = { if (timed) layout = it },
        modifier = modifier
            .then(if (blurCapable && blur > 0.dp) Modifier.blur(blur) else Modifier)
            .graphicsLayer {
                this.alpha = if (timed) 1f else alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .then(
                if (smoothPos == null) Modifier else Modifier.drawWithContent {
                    drawContent()
                    val text = layout ?: return@drawWithContent
                    val sung = line.sungUntil(smoothPos.value)
                    if (sung > 0f) clipPath(sungPath(text, sung)) { drawText(text, color = colors.textPrimary) }
                }
            ),
    )
}

package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.RustifyJson
import com.varuna.rustify.platform.IO
import com.varuna.rustify.platform.formUrlEncode
import com.varuna.rustify.platform.httpClient
import com.varuna.rustify.platform.normalizeNfc
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

private val QUALIFIER_REGEX = Regex("""\([^)]*\)|\[[^\]]*]""")
private val WHITESPACE_REGEX = Regex("""\s+""")
private val ITUNES_ART_SIZE_REGEX = Regex("""\b\d+x\d+bb\b""")
private val SERIALIZED_DATA_REGEX = Regex(
    """<script[^>]*id\s*=\s*["']serialized-server-data["'][^>]*>([\s\S]*?)</script>""",
    RegexOption.IGNORE_CASE,
)
private val AMBIENT_VIDEO_TAG_REGEX = Regex("""<amp-ambient-video\b[^>]*>""", RegexOption.IGNORE_CASE)
private val SRC_ATTR_REGEX = Regex("""\b(?:data-)?src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val VIDEO_URL_FIELDS = listOf("video", "hlsUrl", "video-url", "videoUrl", "url")

fun interface ArtworkHttpClient {
    suspend fun get(url: String, headers: Map<String, String>): String?
}

object KtorArtworkHttpClient : ArtworkHttpClient {
    private val client by lazy {
        httpClient {
            install(HttpTimeout) {
                connectTimeoutMillis = 6_000
                socketTimeoutMillis = 8_000
            }
        }
    }

    override suspend fun get(url: String, headers: Map<String, String>): String? = try {
        val response = client.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
        }
        if (response.status.value in 200..299) {
            response.body<ByteArray>().decodeToString()
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

data class AppleMusicMatch(
    val collectionViewUrl: String,
    val highResStaticUrl: String? = null,
    val score: Int = 0,
)

data class AppleMusicVideoExtraction(
    val squareUrl: String? = null,
    val tallUrl: String? = null,
) {
    val bestForSquareCover: String?
        get() = squareUrl ?: tallUrl

    val hasAny: Boolean
        get() = !squareUrl.isNullOrBlank() || !tallUrl.isNullOrBlank()
}

data class AppleMusicLookupResult(
    val animated: AnimatedArtworkCandidate? = null,
    val alternativeStaticUrl: String? = null,
    val networkError: Boolean = false,
)

/**
 * Normalizes track/artist/album text for deterministic matching and cache keys.
 * Strips parenthetical/bracketed qualifiers such as `(feat. ...)`, `(Deluxe Edition)`, `[Remastered]`.
 */
fun normalizeArtworkText(raw: String): String {
    if (raw.isBlank()) return ""
    val nfc = normalizeNfc(raw)
    val stripped = nfc.replace(QUALIFIER_REGEX, " ")
    val lower = stripped.lowercase()
    val cleaned = buildString(lower.length) {
        for (ch in lower) {
            when {
                ch.isLetterOrDigit() || ch.isWhitespace() -> append(ch)
                ch == '&' || ch == '/' || ch == '-' || ch == '_' -> append(' ')
            }
        }
    }
    return cleaned.trim().replace(WHITESPACE_REGEX, " ")
}

/** Upgrades iTunes thumbnail URLs (e.g. `100x100bb.jpg`) to `1000x1000bb.jpg` for HQ fallback. */
fun upgradeItunesArtworkUrl(url: String?): String? {
    val trimmed = url?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) } ?: return null
    return trimmed.replace(ITUNES_ART_SIZE_REGEX, "1000x1000bb")
}

/**
 * Validates that an extracted animated artwork URL is HTTPS, points to a supported Apple media host,
 * and targets `.m3u8` (HLS) or `.mp4`.
 */
internal fun isAllowedAppleMediaUrl(url: String): Boolean {
    if (!url.startsWith("https://", ignoreCase = true)) return false
    val withoutScheme = url.substringAfter("://")
    val host = withoutScheme.substringBefore('/').substringBefore(':').lowercase()
    val allowedHost = host == "apple.com" || host.endsWith(".apple.com") || host.endsWith(".mzstatic.com")
    if (!allowedHost) return false
    val path = withoutScheme.substringAfter('/', missingDelimiterValue = "").substringBefore('?').substringBefore('#').lowercase()
    return path.endsWith(".m3u8") || path.endsWith(".mp4")
}

private fun mediaTypeOf(url: String): ArtworkMediaType {
    val path = url.substringBefore('?').substringBefore('#').lowercase()
    return if (path.endsWith(".m3u8")) ArtworkMediaType.HLS else ArtworkMediaType.MP4
}

private fun decodeHtmlEntities(raw: String): String = raw
    .replace("&amp;", "&")
    .replace("&#38;", "&")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&#x2F;", "/")

private fun isAllowedApplePageUrl(url: String): Boolean {
    if (!url.startsWith("https://", ignoreCase = true) && !url.startsWith("http://", ignoreCase = true)) return false
    val normalized = if (url.startsWith("http://", ignoreCase = true)) "https://" + url.substring(7) else url
    val host = normalized.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
    return host == "music.apple.com" || host == "itunes.apple.com"
}

private fun normalizeApplePageUrl(url: String): String {
    val https = if (url.startsWith("http://", ignoreCase = true)) "https://" + url.substring(7) else url
    return https.substringBefore('#')
}

private fun textSimilarityScore(expected: String, actual: String): Int {
    if (expected.isEmpty() || actual.isEmpty()) return 0
    if (expected == actual) return 100
    if (actual.contains(expected) || expected.contains(actual)) return 75
    val expTokens = expected.split(' ').filter { it.length >= 2 }.toSet()
    val actTokens = actual.split(' ').filter { it.length >= 2 }.toSet()
    if (expTokens.isEmpty() || actTokens.isEmpty()) return 0
    val overlap = expTokens.intersect(actTokens).size
    if (overlap == 0) return 0
    return ((overlap * 2 * 100) / (expTokens.size + actTokens.size)).coerceIn(0, 90)
}

/**
 * Selects the best matching album page from an iTunes Search API JSON response.
 * Rejects low-confidence matches so unrelated albums are never fetched.
 */
fun pickBestItunesMatch(query: TrackArtworkQuery, jsonText: String, albumSearch: Boolean = false): AppleMusicMatch? {
    val root = runCatching { RustifyJson.parseToJsonElement(jsonText) as? JsonObject }.getOrNull() ?: return null
    val results = root["results"] as? JsonArray ?: return null

    val expectedArtists = query.artists.map(::normalizeArtworkText).filter { it.isNotEmpty() }
    val expectedTitle = normalizeArtworkText(query.title)
    val expectedAlbum = normalizeArtworkText(query.album)

    var best: AppleMusicMatch? = null

    for (item in results) {
        val obj = item as? JsonObject ?: continue
        val rawUrl = (obj["collectionViewUrl"] as? JsonPrimitive)?.contentOrNull?.takeIf(::isAllowedApplePageUrl) ?: continue
        val pageUrl = normalizeApplePageUrl(rawUrl)
        val foundArtist = normalizeArtworkText((obj["artistName"] as? JsonPrimitive)?.contentOrNull.orEmpty())
        val foundTitle = normalizeArtworkText((obj["trackName"] as? JsonPrimitive)?.contentOrNull.orEmpty())
        val foundAlbum = normalizeArtworkText((obj["collectionName"] as? JsonPrimitive)?.contentOrNull.orEmpty())
        val foundDurationMs = (obj["trackTimeMillis"] as? JsonPrimitive)?.longOrNull ?: 0L
        val highResStatic = upgradeItunesArtworkUrl((obj["artworkUrl100"] as? JsonPrimitive)?.contentOrNull)

        val artistScore = if (expectedArtists.isEmpty()) {
            40
        } else {
            expectedArtists.maxOf { textSimilarityScore(it, foundArtist) }
        }
        if (expectedArtists.isNotEmpty() && artistScore < 55) continue

        val primaryScore = if (albumSearch) {
            textSimilarityScore(expectedAlbum, foundAlbum)
        } else {
            maxOf(
                textSimilarityScore(expectedTitle, foundTitle),
                if (expectedAlbum.isNotEmpty()) textSimilarityScore(expectedAlbum, foundAlbum) else 0,
            )
        }
        if (primaryScore < 60) continue

        val albumBonus = if (expectedAlbum.isNotEmpty() && textSimilarityScore(expectedAlbum, foundAlbum) >= 75) 20 else 0
        val durationBonus = if (!albumSearch && query.durationMs > 0 && foundDurationMs > 0L) {
            val delta = abs(foundDurationMs - query.durationMs.toLong())
            when {
                delta <= 3_000L -> 20
                delta <= 12_000L -> 10
                delta > 45_000L -> -35
                else -> 0
            }
        } else {
            0
        }

        val totalScore = artistScore + primaryScore + albumBonus + durationBonus
        if (totalScore < 130) continue

        if (best == null || totalScore > best.score) {
            best = AppleMusicMatch(
                collectionViewUrl = pageUrl,
                highResStaticUrl = highResStatic,
                score = totalScore,
            )
        }
    }

    return best
}

/**
 * Extracts public HLS (`.m3u8`) or MP4 animated artwork URLs from a public `music.apple.com` SSR HTML page.
 *
 * Inspects both:
 * 1. `<amp-ambient-video src="...">` web components.
 * 2. `<script id="serialized-server-data" type="application/json">` `editorialVideo` payloads.
 */
fun extractAnimatedVideoFromHtml(html: String): AppleMusicVideoExtraction? {
    if (html.isBlank()) return null
    var squareUrl: String? = null
    var tallUrl: String? = null

    fun recordCandidate(raw: String?, preferSquare: Boolean, preferTall: Boolean) {
        val decoded = raw?.let(::decodeHtmlEntities)?.trim() ?: return
        if (!isAllowedAppleMediaUrl(decoded)) return
        when {
            preferSquare && squareUrl == null -> squareUrl = decoded
            preferTall && tallUrl == null -> tallUrl = decoded
            !preferSquare && !preferTall -> {
                if (squareUrl == null) squareUrl = decoded
            }
        }
    }

    // 1. Parse <script id="serialized-server-data" type="application/json"> payloads first
    //    because they distinguish square (1:1) vs tall (3:4) variants explicitly.
    for (match in SERIALIZED_DATA_REGEX.findAll(html)) {
        val jsonStr = match.groupValues[1].trim()
        if (jsonStr.isEmpty()) continue
        val root = runCatching { RustifyJson.parseToJsonElement(jsonStr) }.getOrNull() ?: continue
        scanEditorialVideo(root) { url, aspect ->
            when (aspect) {
                ArtworkAspect.SQUARE -> recordCandidate(url, preferSquare = true, preferTall = false)
                ArtworkAspect.TALL -> recordCandidate(url, preferSquare = false, preferTall = true)
                ArtworkAspect.UNKNOWN -> recordCandidate(url, preferSquare = false, preferTall = false)
            }
        }
        if (squareUrl != null && tallUrl != null) break
    }

    // 2. Parse <amp-ambient-video ... src="..."> tags as fallback/supplement.
    for (match in AMBIENT_VIDEO_TAG_REGEX.findAll(html)) {
        val tag = match.value
        val src = SRC_ATTR_REGEX.find(tag)?.groupValues?.get(1) ?: continue
        val isTall = tag.contains("tall", ignoreCase = true) || src.contains("Tall", ignoreCase = true) || src.contains("3x4", ignoreCase = true)
        val isSquare = tag.contains("square", ignoreCase = true) || src.contains("Square", ignoreCase = true) || src.contains("1x1", ignoreCase = true)
        recordCandidate(src, preferSquare = isSquare || !isTall, preferTall = isTall)
    }

    val result = AppleMusicVideoExtraction(squareUrl = squareUrl, tallUrl = tallUrl)
    return result.takeIf { it.hasAny }
}

private fun scanEditorialVideo(
    element: JsonElement,
    onFound: (url: String, aspect: ArtworkAspect) -> Unit,
) {
    when (element) {
        is JsonObject -> {
            for ((key, value) in element) {
                if (key == "editorialVideo" && value is JsonObject) {
                    extractFromEditorialObject(value, onFound)
                } else {
                    scanEditorialVideo(value, onFound)
                }
            }
        }
        is JsonArray -> {
            for (item in element) {
                scanEditorialVideo(item, onFound)
            }
        }
        else -> Unit
    }
}

private fun extractFromEditorialObject(
    editorial: JsonObject,
    onFound: (url: String, aspect: ArtworkAspect) -> Unit,
) {
    val squareKeys = listOf("motionDetailSquare", "motionSquareVideo1x1", "motionSquare", "motion-square")
    val tallKeys = listOf("motionDetailTall", "motionTallVideo3x4", "motionTall", "motion-tall")
    val genericKeys = listOf("motionDetail", "motion-detail", "superHeroWide", "motionLooping")

    for (k in squareKeys) {
        extractVideoUrlFromNode(editorial[k])?.let { onFound(it, ArtworkAspect.SQUARE) }
    }
    for (k in tallKeys) {
        extractVideoUrlFromNode(editorial[k])?.let { onFound(it, ArtworkAspect.TALL) }
    }
    for (k in genericKeys) {
        extractVideoUrlFromNode(editorial[k])?.let { onFound(it, ArtworkAspect.UNKNOWN) }
    }
}

private fun extractVideoUrlFromNode(node: JsonElement?): String? {
    val obj = node as? JsonObject ?: return null
    for (field in VIDEO_URL_FIELDS) {
        val candidate = (obj[field] as? JsonPrimitive)?.contentOrNull
        if (candidate != null && isAllowedAppleMediaUrl(candidate)) return candidate
    }
    val videoAsset = obj["videoAsset"]
    if (videoAsset is JsonObject) {
        return extractVideoUrlFromNode(videoAsset)
    }
    return null
}

/**
 * Public, keyless Apple Music animated artwork provider inspired by SimpMusic's architecture.
 *
 * Pipeline:
 * 1. Query unauthenticated iTunes Search API (`https://itunes.apple.com/search`) to find the
 *    matching album page (`music.apple.com/.../album/...`) and HQ static fallback artwork.
 * 2. Fetch the public SSR HTML of that album page and extract `.m3u8` / `.mp4` motion artwork URLs
 *    from `editorialVideo` JSON or `<amp-ambient-video>` tags.
 *
 * Does not require a paid MusicKit developer token, does not bypass DRM, and returns empty/null on
 * any mismatch, HTML layout change, or network error.
 */
class AppleMusicArtworkProvider(
    private val http: ArtworkHttpClient = KtorArtworkHttpClient,
) {
    suspend fun lookup(query: TrackArtworkQuery): AppleMusicLookupResult = withContext(Dispatchers.IO) {
        val artist = query.artists.firstOrNull().orEmpty().trim()
        val title = query.title.trim()
        val album = query.album.trim()

        val songTerm = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (songTerm.isBlank() && album.isBlank()) {
            return@withContext AppleMusicLookupResult()
        }

        var match: AppleMusicMatch? = null
        var anyNetworkSuccess = false

        if (songTerm.isNotBlank()) {
            val songUrl = "https://itunes.apple.com/search?term=${formUrlEncode(songTerm)}&media=music&entity=song&limit=10"
            val songJson = http.get(songUrl, SEARCH_HEADERS)
            if (songJson == null) {
                return@withContext AppleMusicLookupResult(networkError = true)
            }
            anyNetworkSuccess = true
            match = pickBestItunesMatch(query, songJson, albumSearch = false)
        }

        if (match == null && album.isNotBlank()) {
            val albumTerm = listOf(artist, album).filter { it.isNotBlank() }.joinToString(" ").trim()
            val albumUrl = "https://itunes.apple.com/search?term=${formUrlEncode(albumTerm)}&media=music&entity=album&limit=5"
            val albumJson = http.get(albumUrl, SEARCH_HEADERS)
            if (albumJson != null) {
                anyNetworkSuccess = true
                match = pickBestItunesMatch(query, albumJson, albumSearch = true)
            }
        }

        val bestMatch = match ?: return@withContext AppleMusicLookupResult(networkError = !anyNetworkSuccess)
        val html = http.get(bestMatch.collectionViewUrl, PAGE_HEADERS)
            ?: return@withContext AppleMusicLookupResult(
                alternativeStaticUrl = bestMatch.highResStaticUrl,
                networkError = true,
            )

        val extracted = extractAnimatedVideoFromHtml(html)
        val chosenVideoUrl = extracted?.bestForSquareCover
        val candidate = if (chosenVideoUrl != null) {
            AnimatedArtworkCandidate(
                source = ArtworkSource.APPLE_MUSIC_ANIMATED,
                videoUrl = chosenVideoUrl,
                mediaType = mediaTypeOf(chosenVideoUrl),
                aspect = if (extracted.squareUrl != null) ArtworkAspect.SQUARE else ArtworkAspect.TALL,
                tallVideoUrl = extracted.tallUrl,
                fallbackImageUrl = bestMatch.highResStaticUrl,
            )
        } else {
            null
        }

        AppleMusicLookupResult(
            animated = candidate,
            alternativeStaticUrl = bestMatch.highResStaticUrl,
            networkError = false,
        )
    }

    private companion object {
        val SEARCH_HEADERS = mapOf(
            HttpHeaders.UserAgent to "Mozilla/5.0 (compatible; mjtify/1.0)",
            HttpHeaders.Accept to "application/json",
        )
        val PAGE_HEADERS = mapOf(
            HttpHeaders.UserAgent to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            HttpHeaders.Accept to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            HttpHeaders.AcceptLanguage to "en-US,en;q=0.9",
        )
    }
}

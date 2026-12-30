package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.SimpleAlbum
import com.varuna.rustify.bridge.SimpleArtist
import com.varuna.rustify.bridge.SpotifyImage
import com.varuna.rustify.platform.MemoryStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnimatedArtworkTest {
    private fun sampleQuery(
        trackId: String = "4uLU6hMCjMI75M1A2tKUQC",
        primary: String? = "https://i.scdn.co/image/hq-cover.jpg",
        alternatives: List<String> = listOf("https://i.scdn.co/image/artist-alt.jpg"),
        isStream: Boolean = false,
    ) = TrackArtworkQuery(
        trackId = trackId,
        title = "Midnight City (Remastered 2023)",
        artists = listOf("M83"),
        album = "Hurry Up, We're Dreaming",
        durationMs = 243_000,
        primaryStaticUrl = primary,
        alternativeStaticUrls = alternatives,
        isStream = isStream,
    )

    private fun itunesSongJson(
        artist: String = "M83",
        title: String = "Midnight City",
        album: String = "Hurry Up, We're Dreaming",
        durationMs: Long = 243_500,
        pageUrl: String = "https://music.apple.com/us/album/hurry-up-were-dreaming/123456?uo=4",
        artUrl: String = "https://is1-ssl.mzstatic.com/image/thumb/Music/100x100bb.jpg",
    ): String = """
        {
          "resultCount": 1,
          "results": [
            {
              "artistName": "$artist",
              "trackName": "$title",
              "collectionName": "$album",
              "collectionViewUrl": "$pageUrl",
              "trackTimeMillis": $durationMs,
              "artworkUrl100": "$artUrl"
            }
          ]
        }
    """.trimIndent()

    private fun appleHtmlWithEditorialVideo(
        squareUrl: String = "https://mvod.itunes.apple.com/itunes-assets/square.m3u8",
        tallUrl: String = "https://mvod.itunes.apple.com/itunes-assets/tall.m3u8",
    ): String = """
        <html><body>
        <script id="serialized-server-data" type="application/json">
        [{"data":{"sections":[{"items":[{"editorialVideo":{
          "motionDetailSquare":{"video":"$squareUrl"},
          "motionDetailTall":{"video":"$tallUrl"}
        }}]}]}}]
        </script>
        </body></html>
    """.trimIndent()

    @Test
    fun strictPriorityPicksAppleMusicBeforeSpotifyCanvas() = runBlocking {
        var spotifyCalls = 0
        val apple = AppleMusicArtworkProvider { url, _ ->
            if (url.contains("itunes.apple.com")) itunesSongJson()
            else appleHtmlWithEditorialVideo()
        }
        val resolver = AnimatedArtworkResolver(
            appleProvider = apple,
            spotifyFetcher = {
                spotifyCalls++
                SpotifyCanvasOutcome.Found("https://canvaz.scdn.co/canvas.mp4")
            },
            cache = AnimatedArtworkCache(clockMs = { 1_000L }),
        )

        val resolved = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertEquals(ArtworkSource.APPLE_MUSIC_ANIMATED, resolved.source)
        assertEquals(ArtworkMediaType.HLS, resolved.mediaType)
        assertEquals("https://mvod.itunes.apple.com/itunes-assets/square.m3u8", resolved.videoUrl)
        assertEquals("https://mvod.itunes.apple.com/itunes-assets/tall.m3u8", resolved.tallVideoUrl)
        assertEquals(0, spotifyCalls)
    }

    @Test
    fun fallsBackToSpotifyCanvasWhenAppleHasNoAnimatedArtwork() = runBlocking {
        val apple = AppleMusicArtworkProvider { url, _ ->
            if (url.contains("itunes.apple.com")) itunesSongJson()
            else "<html><body>No animated art here</body></html>"
        }
        val resolver = AnimatedArtworkResolver(
            appleProvider = apple,
            spotifyFetcher = { SpotifyCanvasOutcome.Found("https://canvaz.scdn.co/track.mp4") },
            cache = AnimatedArtworkCache(clockMs = { 1_000L }),
        )

        val resolved = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertEquals(ArtworkSource.SPOTIFY_CANVAS, resolved.source)
        assertEquals(ArtworkMediaType.MP4, resolved.mediaType)
        assertEquals("https://canvaz.scdn.co/track.mp4", resolved.videoUrl)
        assertEquals("https://canvaz.scdn.co/track.mp4", resolved.spotifyCanvasUrl)
    }

    @Test
    fun fallsBackToStaticHqWhenNoAnimatedSourceExists() = runBlocking {
        val apple = AppleMusicArtworkProvider { url, _ ->
            if (url.contains("itunes.apple.com")) itunesSongJson()
            else "<html><body>Static only</body></html>"
        }
        val resolver = AnimatedArtworkResolver(
            appleProvider = apple,
            spotifyFetcher = { SpotifyCanvasOutcome.None },
            cache = AnimatedArtworkCache(clockMs = { 1_000L }),
        )

        val resolved = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertEquals(ArtworkSource.STATIC_HQ, resolved.source)
        assertNull(resolved.videoUrl)
        assertEquals("https://i.scdn.co/image/hq-cover.jpg", resolved.staticCoverUrl)
    }

    @Test
    fun fallsBackToAlternativeImageWhenPrimaryCoverMissing() = runBlocking {
        val apple = AppleMusicArtworkProvider { url, _ ->
            if (url.contains("itunes.apple.com")) itunesSongJson()
            else "<html><body>Static only</body></html>"
        }
        val resolver = AnimatedArtworkResolver(
            appleProvider = apple,
            spotifyFetcher = { SpotifyCanvasOutcome.None },
            cache = AnimatedArtworkCache(clockMs = { 1_000L }),
        )

        // Track has neither primary nor local alternatives -> should pick upgraded iTunes 1000x1000bb image.
        val resolved = resolver.resolve(
            sampleQuery(primary = null, alternatives = emptyList()),
            AnimatedArtworkConfig(),
            DeviceArtworkConstraints(),
        )
        assertEquals(ArtworkSource.ALTERNATIVE_IMAGE, resolved.source)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music/1000x1000bb.jpg",
            resolved.alternativeImageUrl,
        )
    }

    @Test
    fun offlineFailuresFallBackCleanlyAndAreNotNegativelyCached() = runBlocking {
        var online = false
        val cache = AnimatedArtworkCache(clockMs = { 1_000L })
        val apple = AppleMusicArtworkProvider { url, _ ->
            if (!online) null
            else if (url.contains("itunes.apple.com")) itunesSongJson()
            else appleHtmlWithEditorialVideo()
        }
        val resolver = AnimatedArtworkResolver(
            appleProvider = apple,
            spotifyFetcher = {
                if (!online) SpotifyCanvasOutcome.NetworkError else SpotifyCanvasOutcome.None
            },
            cache = cache,
        )

        val offlineResult = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertEquals(ArtworkSource.STATIC_HQ, offlineResult.source)
        assertEquals(0, cache.entryCount(), "transient offline errors must not be cached")

        online = true
        val onlineResult = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertEquals(ArtworkSource.APPLE_MUSIC_ANIMATED, onlineResult.source)
        assertEquals(1, cache.entryCount())
    }

    @Test
    fun spotifyUnauthenticatedIsNotCachedAsPermanentMiss() = runBlocking {
        val cache = AnimatedArtworkCache(clockMs = { 1_000L })
        var authenticated = false
        val resolver = AnimatedArtworkResolver(
            appleProvider = AppleMusicArtworkProvider { _, _ -> null },
            spotifyFetcher = {
                if (!authenticated) SpotifyCanvasOutcome.Unauthenticated
                else SpotifyCanvasOutcome.Found("https://canvaz.scdn.co/ok.mp4")
            },
            cache = cache,
        )
        val config = AnimatedArtworkConfig(appleMusicEnabled = false, spotifyCanvasEnabled = true)

        val unauth = resolver.resolve(sampleQuery(), config, DeviceArtworkConstraints())
        assertEquals(ArtworkSource.STATIC_HQ, unauth.source)
        assertEquals(0, cache.entryCount())

        authenticated = true
        val auth = resolver.resolve(sampleQuery(), config, DeviceArtworkConstraints())
        assertEquals(ArtworkSource.SPOTIFY_CANVAS, auth.source)
    }

    @Test
    fun policyGuardsBlockNetworkOnMeteredBatterySaverDisabledAndStream() = runBlocking {
        var calls = 0
        val resolver = AnimatedArtworkResolver(
            appleProvider = AppleMusicArtworkProvider { _, _ -> calls++; null },
            spotifyFetcher = { calls++; SpotifyCanvasOutcome.None },
            cache = AnimatedArtworkCache(clockMs = { 1_000L }),
        )

        val metered = resolver.resolve(
            sampleQuery(),
            AnimatedArtworkConfig(restrictOnMeteredData = true),
            DeviceArtworkConstraints(isMeteredNetwork = true),
        )
        assertEquals(ArtworkDeferReason.METERED_NETWORK, metered.deferReason)

        val battery = resolver.resolve(
            sampleQuery(),
            AnimatedArtworkConfig(respectBatterySaver = true),
            DeviceArtworkConstraints(isBatterySaverOn = true),
        )
        assertEquals(ArtworkDeferReason.BATTERY_SAVER, battery.deferReason)

        val disabled = resolver.resolve(
            sampleQuery(),
            AnimatedArtworkConfig(appleMusicEnabled = false, spotifyCanvasEnabled = false),
            DeviceArtworkConstraints(),
        )
        assertEquals(ArtworkDeferReason.DISABLED, disabled.deferReason)

        val stream = resolver.resolve(
            sampleQuery(trackId = "radio:1", isStream = true),
            AnimatedArtworkConfig(),
            DeviceArtworkConstraints(),
        )
        assertEquals(ArtworkDeferReason.STREAM_UNSUPPORTED, stream.deferReason)
        assertEquals(0, calls, "policy-blocked resolutions must perform zero network calls")

        val manual = ResolvedArtwork(
            source = ArtworkSource.APPLE_MUSIC_ANIMATED,
            videoUrl = "https://mvod.itunes.apple.com/a.m3u8",
            mediaType = ArtworkMediaType.HLS,
        )
        assertFalse(shouldAutoPlayAnimatedArtwork(AnimatedArtworkConfig(autoMode = false), manual))
        assertTrue(shouldAutoPlayAnimatedArtwork(AnimatedArtworkConfig(autoMode = true), manual))
    }

    @Test
    fun htmlExtractorSupportsAmbientTagAndRejectsUntrustedUrls() {
        val html = """
            <amp-ambient-video src="https://evil.example.com/fake.m3u8"></amp-ambient-video>
            <amp-ambient-video src="http://mvod.itunes.apple.com/insecure.m3u8"></amp-ambient-video>
            <amp-ambient-video src="https://mvod.itunes.apple.com/itunes-assets/ok.m3u8?a=1&amp;b=2"></amp-ambient-video>
        """.trimIndent()
        val extracted = extractAnimatedVideoFromHtml(html)
        assertNotNull(extracted)
        assertEquals("https://mvod.itunes.apple.com/itunes-assets/ok.m3u8?a=1&b=2", extracted.squareUrl)
    }

    @Test
    fun itunesMatcherRejectsWrongArtistAndAcceptsRemasteredVariant() {
        val wrong = pickBestItunesMatch(sampleQuery(), itunesSongJson(artist = "Completely Different Band"))
        assertNull(wrong)

        val valid = pickBestItunesMatch(sampleQuery(), itunesSongJson(artist = "M83", title = "Midnight City"))
        assertNotNull(valid)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music/1000x1000bb.jpg",
            valid.highResStaticUrl,
        )
    }

    @Test
    fun cacheHitsRespectSourceTogglesTtlAndLruEviction() = runBlocking {
        var now = 1_000L
        val store = MemoryStore()
        val cache = AnimatedArtworkCache(store = store, maxEntries = 2, positiveTtlMs = 10_000L, clockMs = { now })
        var appleCalls = 0
        val resolver = AnimatedArtworkResolver(
            appleProvider = AppleMusicArtworkProvider { url, _ ->
                appleCalls++
                if (url.contains("itunes.apple.com")) itunesSongJson()
                else appleHtmlWithEditorialVideo()
            },
            spotifyFetcher = { SpotifyCanvasOutcome.Found("https://canvaz.scdn.co/fallback.mp4") },
            cache = cache,
            clockMs = { now },
        )

        val first = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertFalse(first.fromCache)
        val callsAfterFirst = appleCalls

        val second = resolver.resolve(sampleQuery(), AnimatedArtworkConfig(), DeviceArtworkConstraints())
        assertTrue(second.fromCache)
        assertEquals(callsAfterFirst, appleCalls)

        // Disabling Apple Music ignores the cached Apple entry and resolves Spotify Canvas instead.
        val spotifyOnly = resolver.resolve(
            sampleQuery(),
            AnimatedArtworkConfig(appleMusicEnabled = false, spotifyCanvasEnabled = true),
            DeviceArtworkConstraints(),
        )
        assertEquals(ArtworkSource.SPOTIFY_CANVAS, spotifyOnly.source)

        // TTL expiry evicts stale entries.
        now += 20_000L
        assertNull(cache.get(AnimatedArtworkCache.cacheKey(sampleQuery())))

        // LRU cap evicts oldest entry.
        cache.put("k1", CachedArtworkEntry(ArtworkSource.APPLE_MUSIC_ANIMATED, "https://a.m3u8", cachedAtMs = now))
        cache.put("k2", CachedArtworkEntry(ArtworkSource.APPLE_MUSIC_ANIMATED, "https://b.m3u8", cachedAtMs = now))
        cache.put("k3", CachedArtworkEntry(ArtworkSource.APPLE_MUSIC_ANIMATED, "https://c.m3u8", cachedAtMs = now))
        assertEquals(2, cache.entryCount())
        assertNull(cache.get("k1"))
        cache.clear()
        assertEquals(0, cache.entryCount())
    }

    @Test
    fun settingsPersistAllFiveFlagsInKeyValueStore() {
        val store = MemoryStore()
        AnimatedArtworkSettings.setAutoMode(store, false)
        AnimatedArtworkSettings.setAppleMusicEnabled(store, false)
        AnimatedArtworkSettings.setSpotifyCanvasEnabled(store, true)
        AnimatedArtworkSettings.setRestrictOnMeteredData(store, false)
        AnimatedArtworkSettings.setRespectBatterySaver(store, false)

        val reloaded = AnimatedArtworkSettings.load(store)
        assertEquals(
            AnimatedArtworkConfig(
                autoMode = false,
                appleMusicEnabled = false,
                spotifyCanvasEnabled = true,
                restrictOnMeteredData = false,
                respectBatterySaver = false,
            ),
            reloaded,
        )
    }

    @Test
    fun trackArtworkQueryBuildsAlternativesFromAlbumAndArtistImages() {
        val track = FullTrack(
            id = "track123",
            name = "Song",
            artists = listOf(
                SimpleArtist(id = "a1", name = "Artist", images = listOf(SpotifyImage("https://img/artist.jpg", 640, 640)))
            ),
            album = SimpleAlbum(
                id = "al1",
                name = "Album",
                images = listOf(
                    SpotifyImage("https://img/small.jpg", 300, 300),
                    SpotifyImage("https://img/large.jpg", 1200, 1200),
                ),
            ),
        )
        val q = TrackArtworkQuery.fromFullTrack(track)
        assertEquals("https://img/large.jpg", q.primaryStaticUrl)
        assertEquals(listOf("https://img/small.jpg", "https://img/artist.jpg"), q.alternativeStaticUrls)
    }
}

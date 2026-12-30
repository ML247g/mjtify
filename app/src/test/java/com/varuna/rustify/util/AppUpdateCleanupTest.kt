package com.varuna.rustify.util

import com.varuna.rustify.platform.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppUpdateCleanupTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private class TrackedStore : KeyValueStore {
        private val map = linkedMapOf<String, Any>()
        val keys: Set<String> get() = map.keys.toSet()

        override fun getString(key: String): String? = map[key] as? String
        override fun putString(key: String, value: String?) {
            if (value == null) map.remove(key) else map[key] = value
        }
        override fun getBoolean(key: String, default: Boolean): Boolean = map[key] as? Boolean ?: default
        override fun putBoolean(key: String, value: Boolean) { map[key] = value }
        override fun getLong(key: String, default: Long): Long = map[key] as? Long ?: default
        override fun putLong(key: String, value: Long) { map[key] = value }
        override fun remove(key: String) { map.remove(key) }
        override fun contains(key: String): Boolean = key in map
    }

    @Test
    fun cleansDisposableCachesAndOrphansOnlyOncePerVersionCode() {
        val cacheDir = tempFolder.newFolder("cache")
        val filesDir = tempFolder.newFolder("files")

        val imgCache = File(cacheDir, "image_cache").apply { mkdirs() }
        val imgFile = File(imgCache, "cover_old.bin").apply { writeBytes(ByteArray(2048)) }
        val artworkCache = File(cacheDir, "animated_artwork_video").apply { mkdirs() }
        val artFile = File(artworkCache, "clip.mp4").apply { writeBytes(ByteArray(4096)) }
        val orphanTmp = File(cacheDir, "download.tmp").apply { writeText("junk") }
        val orphanTags = File(cacheDir, "tags123.before").apply { writeText("junk") }
        val orphanVoice = File(cacheDir, "dj_voice_probe_en.mp3").apply { writeText("junk") }
        val orphanAbx = File(cacheDir, "abx.wav").apply { writeText("junk") }
        val streamCache = File(cacheDir, "stream-cache").apply { mkdirs() }
        val streamFile = File(streamCache, "seg.bin").apply { writeBytes(ByteArray(1024)) }
        val webViewCache = File(cacheDir, "WebView").apply { mkdirs() }
        val webViewFile = File(webViewCache, "old.cache").apply { writeBytes(ByteArray(512)) }
        // Active ExoPlayer audio_cache must NOT be wiped.
        val audioCache = File(cacheDir, "audio_cache").apply { mkdirs() }
        val audioFile = File(audioCache, "active.exo").apply { writeBytes(ByteArray(1024)) }

        // User data strictly inside filesDir must NEVER be touched.
        val playlists = File(filesDir, "local_playlists.json").apply { writeText("[{\"name\":\"Mine\"}]") }
        val favorites = File(filesDir, "local_favorites.json").apply { writeText("[\"t1\"]") }
        val history = File(filesDir, "listening_history.json").apply { writeText("[{\"id\":\"t1\"}]") }
        val downloads = File(filesDir, "downloads_pending.json").apply { writeText("[]") }

        val store = TrackedStore().apply {
            putString("sp_dc", "secret_cookie")
            putString("ytm_cookie", "ytm_secret")
            putBoolean("look_liquid_glass", false)
            putString("look_lg_config_v2", "{\"blurRadiusDp\":20.0}")
            putString("player_seekbar_style", "waveform")
            putString("app_language", "es")
            putString("download_directory", "/storage/Music")
            // Ephemeral / deprecated keys that SHOULD be removed:
            putString("cached_url_track1", "https://expired.test/1")
            putString("cached_url_track2", "https://expired.test/2")
            putLong("last_playback_position_ms", 123_456L)
            putString("legacy_theme_v1", "old")
        }

        val first = AppUpdateCleanup.runIfNeeded(
            currentVersionCode = 60302L,
            cacheDir = cacheDir,
            prefs = store,
            allPrefKeys = { store.keys },
        )
        assertTrue(first.ran)
        assertEquals(60302L, store.getLong(AppUpdateCleanup.KEY_LAST_CLEANED_VERSION_CODE, 0L))
        assertTrue(first.deletedFiles >= 8)
        assertTrue(first.freedBytes >= 7680L)
        assertEquals(1, first.migratedPrefs)
        assertEquals(4, first.removedPrefKeys)

        // Disposable files gone.
        assertFalse(imgFile.exists())
        assertFalse(artFile.exists())
        assertFalse(orphanTmp.exists())
        assertFalse(orphanTags.exists())
        assertFalse(orphanVoice.exists())
        assertFalse(orphanAbx.exists())
        assertFalse(streamFile.exists())
        assertFalse(webViewFile.exists())
        // Active ExoPlayer cache strictly preserved.
        assertTrue(audioFile.exists())

        // Legacy preference migrated & deprecated keys removed.
        assertEquals("material_you", store.getString("look_theme_mode"))
        assertNull(store.getString("cached_url_track1"))
        assertNull(store.getString("cached_url_track2"))
        assertFalse(store.contains("last_playback_position_ms"))
        assertFalse(store.contains("legacy_theme_v1"))

        // User data strictly intact.
        assertTrue(playlists.exists())
        assertTrue(favorites.exists())
        assertTrue(history.exists())
        assertTrue(downloads.exists())
        assertEquals("secret_cookie", store.getString("sp_dc"))
        assertEquals("ytm_secret", store.getString("ytm_cookie"))
        assertEquals("{\"blurRadiusDp\":20.0}", store.getString("look_lg_config_v2"))
        assertEquals("waveform", store.getString("player_seekbar_style"))
        assertEquals("es", store.getString("app_language"))
        assertEquals("/storage/Music", store.getString("download_directory"))

        // Idempotency: re-running on the same versionCode must be a no-op.
        val newTmp = File(cacheDir, "keep_until_next_update.tmp").apply { writeText("active") }
        val second = AppUpdateCleanup.runIfNeeded(
            currentVersionCode = 60302L,
            cacheDir = cacheDir,
            prefs = store,
            allPrefKeys = { store.keys },
        )
        assertFalse(second.ran)
        assertTrue(newTmp.exists())

        // Next version bump runs cleanup again.
        val third = AppUpdateCleanup.runIfNeeded(
            currentVersionCode = 60303L,
            cacheDir = cacheDir,
            prefs = store,
            allPrefKeys = { store.keys },
        )
        assertTrue(third.ran)
        assertFalse(newTmp.exists())
    }
}

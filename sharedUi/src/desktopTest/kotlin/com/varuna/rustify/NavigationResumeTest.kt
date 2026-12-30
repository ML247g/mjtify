package com.varuna.rustify

import com.varuna.rustify.bridge.ListeningSession
import com.varuna.rustify.bridge.LocalMusicScanner
import com.varuna.rustify.bridge.SpotifyRepository
import com.varuna.rustify.platform.MemoryStore
import com.varuna.rustify.player.PlayerController
import com.varuna.rustify.ui.AppPlatform
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class NavigationResumeTest {
    @Test
    fun resumeListeningAlwaysStartsAtZeroEvenWithSavedPosition() = runBlocking {
        val tempDir = Files.createTempDirectory("mjtify-resume-test").toFile()
        try {
            val store = MemoryStore()
            val platform = Proxy.newProxyInstance(
                AppPlatform::class.java.classLoader,
                arrayOf(AppPlatform::class.java),
            ) { _, method, _ ->
                when (method.name) {
                    "prefs" -> store
                    "getFilesDir" -> tempDir
                    "getCacheDir" -> File(tempDir, "cache").apply { mkdirs() }
                    "isOnline" -> false
                    else -> null
                }
            } as AppPlatform

            val scanner = Proxy.newProxyInstance(
                LocalMusicScanner::class.java.classLoader,
                arrayOf(LocalMusicScanner::class.java),
            ) { _, _, _ -> emptyList<Any>() } as LocalMusicScanner

            val recordedStartPositions = mutableListOf<Long>()
            val recordedTrackIds = mutableListOf<String?>()
            var onPlayingCalled = false

            val player = Proxy.newProxyInstance(
                PlayerController::class.java.classLoader,
                arrayOf(PlayerController::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "loadPlaylist" -> {
                        val tracks = args?.get(0) as? List<*>
                        val first = tracks?.firstOrNull() as? com.varuna.rustify.bridge.FullTrack
                        recordedTrackIds += first?.id
                        recordedStartPositions += (args?.get(4) as? Long ?: -1L)
                        Unit
                    }
                    "replaceQueuePreservingCurrent" -> Unit
                    else -> Unit
                }
            } as PlayerController

            val session = ListeningSession(
                id = "album:abc123",
                label = "Test Album",
                subtitle = "Test Artist",
                imageUrl = "https://example.test/cover.jpg",
                trackTitle = "Saved Track",
                trackArtist = "Test Artist",
                trackImageUrl = "https://example.test/track.jpg",
                queue = listOf("track-1", "track-2"),
                index = 1,
                positionMs = 95_000L,
                durationMs = 210_000L,
                updatedAtMs = 1_700_000_000_000L,
            )

            val repo = SpotifyRepository(platform, scanner)
            resumeListening(
                session = session,
                spotifyRepo = repo,
                audioPlayerService = player,
                onPlaying = { onPlayingCalled = true },
            )

            assertTrue(onPlayingCalled, "onPlaying callback should fire immediately for stub resume")
            assertEquals(listOf<String?>("track-2"), recordedTrackIds)
            assertEquals(listOf(0L), recordedStartPositions)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

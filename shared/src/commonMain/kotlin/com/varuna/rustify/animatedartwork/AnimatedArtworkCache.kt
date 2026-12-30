package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.RustifyJson
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.platform.currentTimeMillis
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@Serializable
data class CachedArtworkEntry(
    val source: ArtworkSource,
    val videoUrl: String? = null,
    val mediaType: ArtworkMediaType = ArtworkMediaType.IMAGE,
    val aspect: ArtworkAspect = ArtworkAspect.UNKNOWN,
    val tallVideoUrl: String? = null,
    val alternativeImageUrl: String? = null,
    val spotifyCanvasUrl: String? = null,
    val cachedAtMs: Long,
    val checkedApple: Boolean = false,
    val checkedSpotify: Boolean = false,
)

/**
 * Bounded LRU metadata cache persisted in [KeyValueStore] so animated artwork lookups are not
 * repeated on every screen open or track replay.
 *
 * Uses immutable map swaps via [AtomicReference] for lock-free multiplatform safety.
 */
@OptIn(ExperimentalAtomicApi::class)
class AnimatedArtworkCache(
    private val store: KeyValueStore? = null,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val positiveTtlMs: Long = POSITIVE_TTL_MS,
    private val negativeTtlMs: Long = NEGATIVE_TTL_MS,
    private val clockMs: () -> Long = ::currentTimeMillis,
) {
    private val entries = AtomicReference<Map<String, CachedArtworkEntry>>(loadPersisted())

    fun get(key: String): CachedArtworkEntry? {
        val current = entries.load()
        val entry = current[key] ?: return null
        val ttl = if (!entry.videoUrl.isNullOrBlank()) positiveTtlMs else negativeTtlMs
        val now = clockMs()
        if (now - entry.cachedAtMs > ttl) {
            val pruned = LinkedHashMap(current)
            pruned.remove(key)
            swapAndPersist(pruned)
            return null
        }
        // Refresh LRU position.
        val touched = LinkedHashMap(current)
        touched.remove(key)
        touched[key] = entry
        entries.store(touched)
        return entry
    }

    fun put(key: String, entry: CachedArtworkEntry) {
        val updated = LinkedHashMap(entries.load())
        updated.remove(key)
        updated[key] = entry
        while (updated.size > maxEntries) {
            val oldestKey = updated.entries.firstOrNull()?.key ?: break
            updated.remove(oldestKey)
        }
        swapAndPersist(updated)
    }

    fun remove(key: String) {
        val current = entries.load()
        if (key !in current) return
        val updated = LinkedHashMap(current)
        updated.remove(key)
        swapAndPersist(updated)
    }

    fun clear() {
        entries.store(emptyMap())
        store?.putString(KEY_CACHE, "{}")
    }

    fun entryCount(): Int = entries.load().size

    private fun swapAndPersist(map: Map<String, CachedArtworkEntry>) {
        entries.store(map)
        store?.let { kv ->
            try {
                kv.putString(KEY_CACHE, RustifyJson.encodeToString(map))
            } catch (_: Exception) {
                // Persistence is best-effort; in-memory cache remains valid.
            }
        }
    }

    private fun loadPersisted(): Map<String, CachedArtworkEntry> {
        val raw = store?.getString(KEY_CACHE)?.takeIf { it.isNotBlank() } ?: return emptyMap()
        return runCatching {
            val decoded = RustifyJson.decodeFromString<Map<String, CachedArtworkEntry>>(raw)
            val now = clockMs()
            decoded.filterValues { entry ->
                val ttl = if (!entry.videoUrl.isNullOrBlank()) positiveTtlMs else negativeTtlMs
                now - entry.cachedAtMs <= ttl
            }.entries.toList().takeLast(maxEntries).associate { it.key to it.value }
        }.getOrDefault(emptyMap())
    }

    companion object {
        const val KEY_CACHE = "animated_artwork_cache_v1"
        const val DEFAULT_MAX_ENTRIES = 200
        const val POSITIVE_TTL_MS = 7L * 24 * 60 * 60 * 1000 // 7 days
        const val NEGATIVE_TTL_MS = 12L * 60 * 60 * 1000     // 12 hours

        fun cacheKey(query: TrackArtworkQuery): String {
            val artist = normalizeArtworkText(query.artists.firstOrNull().orEmpty())
            val album = normalizeArtworkText(query.album)
            val title = normalizeArtworkText(query.title)
            val id = query.trackId.trim()
            return "$id|$artist|$album|$title"
        }
    }
}

package com.varuna.rustify.util

import android.content.Context
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.platform.SharedPreferencesStore
import java.io.File

/**
 * Safe, versioned post-update maintenance executed once per `versionCode` bump.
 *
 * Cleans only disposable temporary caches (`cacheDir`) and known obsolete/deprecated preference
 * keys while migrating legacy values forward. User data (`filesDir`, SAF downloads, auth tokens,
 * playlists, favorites, listening history and active preferences) is strictly preserved.
 */
object AppUpdateCleanup {
    private const val TAG = "AppUpdateCleanup"
    const val KEY_LAST_CLEANED_VERSION_CODE = "last_cleaned_version_code"

    /** Disposable cache subdirectories strictly inside `cacheDir` (never `filesDir`, `audio_cache`, or `downloads`). */
    private val SAFE_CACHE_DIRS = setOf(
        "image_cache",
        "animated_artwork_video",
        "updates",
        "custom_dl",
        "watch",
        "share",
        "tools",
        "http_cache",
        "okhttp",
        "webviewCache",
        "WebView",
        "coil_cache",
        "stream-cache",
        "cut",
        "noise",
    )

    /** Deprecated or ephemeral preference keys removed safely on update. */
    private val DEPRECATED_PREF_KEYS = setOf(
        "last_playback_position_ms",
        "saved_position_ms",
        "update_pending_apk_path",
        "legacy_theme_v1",
        "cached_gql_hashes_v1",
    )

    private const val EPHEMERAL_PREF_PREFIX = "cached_url_"

    data class CleanupReport(
        val ran: Boolean,
        val previousVersionCode: Long,
        val currentVersionCode: Long,
        val deletedFiles: Int = 0,
        val freedBytes: Long = 0L,
        val migratedPrefs: Int = 0,
        val removedPrefKeys: Int = 0,
    )

    /**
     * Pure testable entry point running cleanup & migration only when
     * `currentVersionCode > lastCleanedVersionCode`.
     */
    fun runIfNeeded(
        currentVersionCode: Long,
        cacheDir: File,
        prefs: KeyValueStore,
        allPrefKeys: () -> Set<String>,
    ): CleanupReport {
        val prev = prefs.getLong(KEY_LAST_CLEANED_VERSION_CODE, 0L)
        if (currentVersionCode <= 0L || currentVersionCode <= prev) {
            return CleanupReport(
                ran = false,
                previousVersionCode = prev,
                currentVersionCode = currentVersionCode,
            )
        }

        var deletedFiles = 0
        var freedBytes = 0L

        if (cacheDir.exists() && cacheDir.isDirectory) {
            // 1. Empty disposable cache subdirectories inside cacheDir.
            SAFE_CACHE_DIRS.forEach { name ->
                val dir = File(cacheDir, name)
                if (dir.exists() && dir.isDirectory) {
                    val (count, bytes) = deleteChildrenSafely(dir)
                    deletedFiles += count
                    freedBytes += bytes
                }
            }
            // 2. Remove orphaned temp files directly at the root of cacheDir.
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && isOrphanTempFile(file.name)) {
                    val size = runCatching { file.length() }.getOrDefault(0L)
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        deletedFiles++
                        freedBytes += size
                    }
                }
            }
        }

        // 3. Migrate legacy preference keys to the current schema before cleaning junk keys.
        var migratedPrefs = 0
        if (!prefs.contains("look_theme_mode") && prefs.contains("look_liquid_glass")) {
            val legacyGlass = prefs.getBoolean("look_liquid_glass", true)
            prefs.putString("look_theme_mode", if (legacyGlass) "liquid_glass" else "material_you")
            migratedPrefs++
        }

        // 4. Delete strictly allowlisted deprecated / ephemeral keys.
        var removedPrefKeys = 0
        val snapshotKeys = runCatching { allPrefKeys() }.getOrDefault(emptySet())
        for (key in snapshotKeys) {
            if (key in DEPRECATED_PREF_KEYS || key.startsWith(EPHEMERAL_PREF_PREFIX)) {
                prefs.remove(key)
                removedPrefKeys++
            }
        }

        // 5. Stamp completion so cleanup executes strictly once per app update.
        prefs.putLong(KEY_LAST_CLEANED_VERSION_CODE, currentVersionCode)

        return CleanupReport(
            ran = true,
            previousVersionCode = prev,
            currentVersionCode = currentVersionCode,
            deletedFiles = deletedFiles,
            freedBytes = freedBytes,
            migratedPrefs = migratedPrefs,
            removedPrefKeys = removedPrefKeys,
        )
    }

    /** Android startup wrapper invoked from `RustifyApplication.onCreate()` on `Dispatchers.IO`. */
    fun runOnStartup(context: Context): CleanupReport {
        val versionCode = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            PackageInfoCompat.getLongVersionCode(info)
        }.getOrDefault(0L)
        val rawPrefs = context.getSharedPreferences("rustify_settings", Context.MODE_PRIVATE)
        val store = SharedPreferencesStore(rawPrefs)
        val report = runIfNeeded(
            currentVersionCode = versionCode,
            cacheDir = context.cacheDir,
            prefs = store,
            allPrefKeys = { rawPrefs.all.keys.toSet() },
        )
        if (report.ran) {
            Log.i(
                TAG,
                "post-update cleanup ${report.previousVersionCode}->${report.currentVersionCode}: " +
                    "files=${report.deletedFiles} freed=${report.freedBytes}B " +
                    "migrated=${report.migratedPrefs} removedKeys=${report.removedPrefKeys}",
            )
        }
        return report
    }

    private fun isOrphanTempFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".tmp") ||
            lower.endsWith(".part") ||
            lower == "abx.wav" ||
            (lower.startsWith("tags") && (lower.endsWith(".before") || lower.endsWith(".after"))) ||
            (lower.startsWith("dj_voice") && lower.endsWith(".mp3"))
    }

    private fun deleteChildrenSafely(dir: File): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                val (subCount, subBytes) = deleteChildrenSafely(child)
                count += subCount
                bytes += subBytes
                val deleted = runCatching { child.delete() }.getOrDefault(false)
                if (deleted) {
                    // Empty directory removed cleanly.
                }
            } else {
                val size = runCatching { child.length() }.getOrDefault(0L)
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    count++
                    bytes += size
                }
            }
        }
        return count to bytes
    }
}

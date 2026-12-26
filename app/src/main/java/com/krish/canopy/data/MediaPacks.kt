package com.krish.canopy.data

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cloudflare R2 offline media pack configuration.
 *
 * Canopy ships offline-only by default (no INTERNET permission in the manifest).
 * When ready to enable on-demand media pack downloads from Cloudflare R2:
 *  1. Run `python3 scripts/sync_resources.py --stage-r2` and upload
 *     `cloudflare-r2-upload/` to your public Cloudflare R2 bucket/domain.
 *  2. Set [BASE_URL] below to your HTTPS R2 public domain (no trailing slash),
 *     e.g. `"https://assets.canopyapp.example"`.
 *  3. Add `<uses-permission android:name="android.permission.INTERNET" />` to
 *     `AndroidManifest.xml` (and update Play Data Safety notes).
 *
 * Until [BASE_URL] is set, the app never opens any network connection and runs
 * 100% offline with bundled text, gong audio, and synth/text fallbacks.
 */
object CloudflarePackConfig {
    const val BASE_URL: String = "https://canopy-media.evertraillabs.in"

    val isConfigured: Boolean
        get() = BASE_URL.startsWith("https://")
}

data class MediaAssetSpec(
    val key: String,
    val bytes: Long,
    val sha256: String,
)

data class MediaPackSpec(
    val id: String,
    val title: String,
    val description: String,
    val assets: List<MediaAssetSpec>,
    val totalBytes: Long,
    val fileCount: Int,
)

data class MediaCatalog(
    val schemaVersion: Int = 1,
    val packs: List<MediaPackSpec> = emptyList(),
)

data class MediaPackStatus(
    val downloadedFiles: Int,
    val totalFiles: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
) {
    val isComplete: Boolean get() = totalFiles > 0 && downloadedFiles >= totalFiles
    val hasAny: Boolean get() = downloadedFiles > 0
}

/**
 * Manages the local offline cache of optional Cloudflare R2 media packs under
 * `context.filesDir/media_packs/`. Every key matches the R2 object key verbatim.
 */
object MediaPackStore {

    private const val TAG = "MediaPackStore"
    private const val CATALOG_ASSET = "media_catalog.json"
    private const val PACKS_DIR = "media_packs"

    fun loadCatalog(context: Context): MediaCatalog = try {
        val text = context.assets.open(CATALOG_ASSET).bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        parseCatalog(text)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load $CATALOG_ASSET", e)
        MediaCatalog()
    }

    /** Pure JSON parser for [media_catalog.json]; JVM unit-testable. */
    fun parseCatalog(json: String): MediaCatalog {
        val root = JSONObject(json)
        val packsArray = root.optJSONArray("packs") ?: JSONArray()
        val packs = ArrayList<MediaPackSpec>(packsArray.length())
        for (i in 0 until packsArray.length()) {
            val o = packsArray.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isEmpty()) continue
            val assetsArray = o.optJSONArray("assets") ?: JSONArray()
            val assets = ArrayList<MediaAssetSpec>(assetsArray.length())
            for (j in 0 until assetsArray.length()) {
                val a = assetsArray.optJSONObject(j) ?: continue
                val key = a.optString("key")
                if (key.isNotEmpty()) {
                    assets.add(
                        MediaAssetSpec(
                            key = key,
                            bytes = a.optLong("bytes", 0L).coerceAtLeast(0L),
                            sha256 = a.optString("sha256"),
                        ),
                    )
                }
            }
            val totalBytes = o.optLong("totalBytes", assets.sumOf { it.bytes })
            packs.add(
                MediaPackSpec(
                    id = id,
                    title = o.optString("title"),
                    description = o.optString("description"),
                    assets = assets,
                    totalBytes = totalBytes,
                    fileCount = o.optInt("fileCount", assets.size),
                ),
            )
        }
        return MediaCatalog(
            schemaVersion = root.optInt("schemaVersion", 1),
            packs = packs,
        )
    }

    fun rootDir(context: Context): File = File(context.applicationContext.filesDir, PACKS_DIR)

    /** Resolves [relativeKey] safely inside [rootDir]; rejects path traversal. */
    fun localFile(context: Context, relativeKey: String): File? {
        val clean = sanitizeKey(relativeKey) ?: return null
        val root = rootDir(context).canonicalFile
        val target = File(root, clean).canonicalFile
        return if (target.path.startsWith(root.path + File.separator)) target else null
    }

    /** Returns the cached local [File] only if already downloaded and non-empty. */
    fun resolveDownloadedFile(context: Context, relativeKey: String?): File? {
        if (relativeKey.isNullOrBlank()) return null
        val file = localFile(context, relativeKey) ?: return null
        return if (file.isFile && file.length() > 0L) file else null
    }

    fun packStatus(context: Context, pack: MediaPackSpec): MediaPackStatus {
        var files = 0
        var bytes = 0L
        for (asset in pack.assets) {
            val f = resolveDownloadedFile(context, asset.key)
            if (f != null) {
                files++
                bytes += f.length()
            }
        }
        return MediaPackStatus(
            downloadedFiles = files,
            totalFiles = pack.assets.size,
            downloadedBytes = bytes,
            totalBytes = pack.totalBytes,
        )
    }

    fun deletePack(context: Context, pack: MediaPackSpec): Int {
        var deleted = 0
        for (asset in pack.assets) {
            val f = localFile(context, asset.key) ?: continue
            if (f.exists() && f.delete()) deleted++
        }
        return deleted
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> "%.2f GB".format(bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> "%.1f MB".format(bytes / 1_000_000.0)
        bytes >= 1_000L -> "%d KB".format(bytes / 1_000L)
        else -> "$bytes B"
    }

    internal fun sanitizeKey(raw: String): String? {
        val trimmed = raw.trim().removePrefix("/")
        if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("\\")) return null
        return trimmed
    }
}

/**
 * Zero-dependency HTTPS downloader for Cloudflare R2 media packs with
 * SHA-256 verification and atomic `.tmp` rename. Dormant until
 * [CloudflarePackConfig.BASE_URL] is set and `INTERNET` permission is enabled.
 */
object MediaPackDownloader {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000

    suspend fun downloadPack(
        context: Context,
        pack: MediaPackSpec,
        onProgress: (completedFiles: Int, totalFiles: Int) -> Unit = { _, _ -> },
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!CloudflarePackConfig.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Cloudflare R2 base URL is not configured in this build."),
            )
        }
        val baseUrl = CloudflarePackConfig.BASE_URL.trimEnd('/')
        val total = pack.assets.size
        var done = 0
        onProgress(done, total)

        for (asset in pack.assets) {
            val dest = MediaPackStore.localFile(context, asset.key)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid asset key: ${asset.key}"))

            if (dest.isFile && dest.length() == asset.bytes && verifySha256(dest, asset.sha256)) {
                done++
                onProgress(done, total)
                continue
            }

            val tmp = File(dest.parentFile, "${dest.name}.tmp")
            val result = runCatching {
                dest.parentFile?.mkdirs()
                val conn = (URL("$baseUrl/${asset.key}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept-Encoding", "identity")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("HTTP $code downloading ${asset.key}")
                    }
                    val digest = MessageDigest.getInstance("SHA-256")
                    conn.inputStream.use { input ->
                        FileOutputStream(tmp).use { output ->
                            val buf = ByteArray(16_384)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                digest.update(buf, 0, read)
                                output.write(buf, 0, read)
                            }
                        }
                    }
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (asset.sha256.isNotEmpty() && !actualHash.equals(asset.sha256, ignoreCase = true)) {
                        tmp.delete()
                        error("Checksum mismatch for ${asset.key}")
                    }
                    if (dest.exists()) dest.delete()
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                } finally {
                    conn.disconnect()
                }
            }
            if (result.isFailure) {
                tmp.delete()
                return@withContext Result.failure(result.exceptionOrNull()!!)
            }
            done++
            onProgress(done, total)
        }
        Result.success(Unit)
    }

    private fun verifySha256(file: File, expected: String): Boolean {
        if (expected.isEmpty()) return true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16_384)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expected, ignoreCase = true)
    }
}

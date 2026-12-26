package com.krish.canopy

import com.krish.canopy.audio.AudioTrackInfo
import com.krish.canopy.data.CloudflarePackConfig
import com.krish.canopy.data.MediaPackStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests covering the real bundled `content.json`, `media_catalog.json`,
 * `audio/gongs/` assets, `MediaPackStore` utilities, and `AudioTrackInfo` flags
 * (no Android runtime or external `org.json` dependency required).
 */
class ContentAndMediaPackTest {

    private fun assetsDir(): File {
        val direct = File("src/main/assets")
        if (direct.isDirectory) return direct
        val nested = File("app/src/main/assets")
        assertTrue("Could not find assets dir from ${File(".").absolutePath}", nested.isDirectory)
        return nested
    }

    @Test
    fun bundledContentJson_containsAllIntegratedResourcesAndAssets() {
        val dir = assetsDir()
        val raw = File(dir, "content.json").readText(Charsets.UTF_8)

        // Zero user-facing QuitBuddy brand mentions (capitalized brand name).
        assertFalse("Brand leak in content.json", raw.contains("QuitBuddy"))
        // Zero raw HTML tags from upstream learn articles.
        assertFalse("Raw <p> tag leaked", raw.contains("<p>"))
        assertFalse("Raw <h2> tag leaked", raw.contains("<h2>"))

        // Verify all new resource counts via stable IDs/keys.
        val lessonIds = Regex(""""id"\s*:\s*"(lesson-[^"]+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(29, lessonIds.size)
        assertEquals(29, lessonIds.distinct().size)

        val worksheetIds = Regex(""""id"\s*:\s*"(ws-\d+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(7, worksheetIds.size)

        val ebookIds = Regex(""""id"\s*:\s*"(ebook-[^"]+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(4, ebookIds.size)

        val fitnessProgIds = Regex(""""id"\s*:\s*"(fit-prog-\d+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(5, fitnessProgIds.size)

        val breathIds = Regex(""""id"\s*:\s*"(breath-[^"]+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(7, breathIds.size)

        val ambientIds = Regex(""""id"\s*:\s*"(amb-\d+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(10, ambientIds.size)

        // Upstream duplicate "Space Waves" fixed to "Morning Birdsong".
        assertTrue(raw.contains("\"Morning Birdsong\""))
        assertEquals(1, Regex(""""title"\s*:\s*"Space Waves"""").findAll(raw).count())

        // Every bundled breathing gong referenced in content.json exists on disk.
        val gongPaths = Regex(""""gongAsset"\s*:\s*"([^"]+)"""").findAll(raw)
            .map { it.groupValues[1] }.distinct().toList()
        assertEquals(4, gongPaths.size)
        gongPaths.forEach { relPath ->
            val file = File(dir, relPath)
            assertTrue("Missing bundled gong asset: $relPath", file.isFile && file.length() > 10_000L)
        }
    }

    @Test
    fun mediaCatalog_containsFourCloudflareR2PacksAndValidHashes() {
        val dir = assetsDir()
        val raw = File(dir, "media_catalog.json").readText(Charsets.UTF_8)

        val packIds = Regex(""""id"\s*:\s*"([^"]+)"""").findAll(raw).map { it.groupValues[1] }.toSet()
        assertEquals(
            setOf("ambient-sounds", "breathing-voices", "fitness-videos", "detox-pdf"),
            packIds,
        )

        val keys = Regex(""""key"\s*:\s*"([^"]+)"""").findAll(raw).map { it.groupValues[1] }.toList()
        val hashes = Regex(""""sha256"\s*:\s*"([0-9a-f]{64})"""").findAll(raw).map { it.groupValues[1] }.toList()
        assertEquals(74, keys.size)
        assertEquals(74, keys.distinct().size)
        assertEquals(74, hashes.size)
        keys.forEach { key ->
            assertNotNull("Unsafe R2 key: $key", MediaPackStore.sanitizeKey(key))
        }
    }

    @Test
    fun mediaPackStore_sanitizeKey_blocksPathTraversal() {
        assertEquals("ambient/audio/rainsound.mp3", MediaPackStore.sanitizeKey("ambient/audio/rainsound.mp3"))
        assertEquals("ambient/audio/rainsound.mp3", MediaPackStore.sanitizeKey("/ambient/audio/rainsound.mp3"))
        assertNull(MediaPackStore.sanitizeKey("../secret.txt"))
        assertNull(MediaPackStore.sanitizeKey("ambient/../../etc/passwd"))
        assertNull(MediaPackStore.sanitizeKey("ambient\\audio.mp3"))
        assertNull(MediaPackStore.sanitizeKey("   "))
    }

    @Test
    fun mediaPackStore_formatBytes_andCloudflareConfig() {
        assertTrue(CloudflarePackConfig.isConfigured)
        assertEquals("https://canopy-media.evertraillabs.in", CloudflarePackConfig.BASE_URL)
        assertEquals("28.0 MB", MediaPackStore.formatBytes(28_029_068L))
        assertEquals("1.6 MB", MediaPackStore.formatBytes(1_640_000L))
        assertEquals("468 KB", MediaPackStore.formatBytes(468_783L))
    }

    @Test
    fun audioTrackInfo_isDummy_falseForBundledAssetOrCachedFile() {
        val dummy = AudioTrackInfo("t1", "Pad", "", 60_000L)
        val bundled = AudioTrackInfo("t2", "Gong", "", 19_000L, assetPath = "audio/gongs/gong-478.mp3", looping = true)
        val cached = AudioTrackInfo("t3", "Rain", "", 116_000L, filePath = "/data/media_packs/ambient/audio/rainsound.mp3", looping = true)

        assertTrue(dummy.isDummy)
        assertFalse(bundled.isDummy)
        assertFalse(cached.isDummy)
    }
}

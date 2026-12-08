package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun comparesSemanticVersionsAccurately() {
        assertTrue(AppUpdater.isNewerVersion("v2.1.0", "2.0.1"))
        assertTrue(AppUpdater.isNewerVersion("2.0.2", "2.0.1"))
        assertTrue(AppUpdater.isNewerVersion("v10.0.0", "2.9.9"))
        assertFalse(AppUpdater.isNewerVersion("v2.0.1", "2.0.1"))
        assertFalse(AppUpdater.isNewerVersion("v2.0.0", "2.0.1"))
        assertFalse(AppUpdater.isNewerVersion("1.9.9", "2.0.0"))
    }

    @Test
    fun prefersReleaseApkOverDebugApkInGitHubPayload() {
        val payload = """
            {
              "tag_name": "v2.1.0",
              "name": "SlimDroid 2.1.0",
              "body": "- Added in-app updater\n- Bug fixes",
              "html_url": "https://github.com/anjelojcr/SlimDroid/releases/tag/v2.1.0",
              "published_at": "2026-12-08T20:00:00Z",
              "assets": [
                {
                  "name": "SlimDroid-v2.1.0-debug.apk",
                  "size": 18000000,
                  "browser_download_url": "https://github.com/anjelojcr/SlimDroid/releases/download/v2.1.0/SlimDroid-v2.1.0-debug.apk"
                },
                {
                  "name": "SlimDroid-v2.1.0-release.apk",
                  "size": 5200000,
                  "browser_download_url": "https://github.com/anjelojcr/SlimDroid/releases/download/v2.1.0/SlimDroid-v2.1.0-release.apk"
                },
                {
                  "name": "SHA256SUMS.txt",
                  "size": 180,
                  "browser_download_url": "https://github.com/anjelojcr/SlimDroid/releases/download/v2.1.0/SHA256SUMS.txt"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdater.parseReleaseJson(payload)
        assertNotNull(release)
        assertEquals("2.1.0", release!!.versionName)
        assertEquals("SlimDroid-v2.1.0-release.apk", release.apkName)
        assertEquals(5200000L, release.apkSizeBytes)
        assertTrue(release.apkDownloadUrl!!.endsWith("SlimDroid-v2.1.0-release.apk"))
    }
}

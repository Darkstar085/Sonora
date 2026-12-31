package com.sipun.sonora.data.lyrics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcLibClientTest {
    @Test
    fun exactGetIncludesDurationAndEarlyExitsOnSyncedMatch() = runBlocking {
        val requestedUrls = mutableListOf<String>()
        val client = LrcLibClient { url ->
            requestedUrls += url
            if (url.startsWith("https://lrclib.net/api/get?")) {
                """
                {
                  "trackName": "Midnight Echo",
                  "artistName": "Aria",
                  "albumName": "Neon",
                  "duration": 210.4,
                  "syncedLyrics": "[00:01.00]Hello night\n[00:04.00]Stay bright"
                }
                """.trimIndent()
            } else {
                "[]"
            }
        }

        val result = client.fetch("Midnight Echo", "Aria", "Neon", durationMs = 210_000L)
        assertNotNull(result)
        assertTrue(result!!.synced)
        assertEquals(listOf("Hello night", "Stay bright"), result.lines.map { it.text })
        assertEquals(1, requestedUrls.size)
        assertTrue(requestedUrls.first().contains("duration=210"))
    }

    @Test
    fun sanitizesUnknownMetaAndGenericAlbumAndPrefersMatchingDuration() = runBlocking {
        val requestedUrls = mutableListOf<String>()
        val client = LrcLibClient { url ->
            requestedUrls += url
            when {
                url.startsWith("https://lrclib.net/api/get?") -> null
                url.startsWith("https://lrclib.net/api/search?") -> """
                    [
                      {
                        "trackName": "Ocean Drift",
                        "artistName": "Blue Sky",
                        "duration": 420.0,
                        "syncedLyrics": "[00:01.00]Wrong extended remix"
                      },
                      {
                        "trackName": "Ocean Drift",
                        "artistName": "Blue Sky",
                        "duration": 182.0,
                        "syncedLyrics": "[00:01.00]Right album version"
                      }
                    ]
                """.trimIndent()
                else -> null
            }
        }

        val result = client.fetch(
            title = "01 - Ocean Drift (Official Video) [Remastered]",
            artist = "Unknown Artist",
            album = "Downloads",
            durationMs = 180_000L,
        )
        assertNotNull(result)
        assertEquals("Right album version", result!!.lines.single().text)
        val exactUrl = requestedUrls.first()
        assertTrue(!exactUrl.contains("artist_name="))
        assertTrue(!exactUrl.contains("album_name="))
    }

    @Test
    fun titleVariantsStripCommonNoiseTokens() {
        val client = LrcLibClient { null }
        val variants = client.titleVariants("02 - Tujhe Sochta Hoon (From \"Jannat 2\") | Official Audio")
        assertTrue(variants.any { it.equals("Tujhe Sochta Hoon", ignoreCase = true) })
        val featVariants = client.titleVariants("Night Call feat. Guest Singer")
        assertTrue(featVariants.any { it.equals("Night Call", ignoreCase = true) })
    }
}

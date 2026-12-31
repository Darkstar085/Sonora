package com.sipun.sonora.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LyricsCacheTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun putGetAndRemoveRoundTrip() {
        val cache = LyricsCache(tempFolder.newFolder("lyrics"))
        val key = "artist|title|album|180000"
        val lyrics = Lyrics(
            lines = listOf(
                LyricsLine("First line", 1_000L),
                LyricsLine("Second line", 3_500L),
            ),
            synced = true,
        )

        assertNull(cache.get(key))
        assertTrue(cache.isStale(key, maxAgeMs = 60_000L))

        cache.put(key, lyrics)

        assertEquals(lyrics, cache.get(key))
        assertFalse(cache.isStale(key, maxAgeMs = 60_000L))

        cache.remove(key)

        assertNull(cache.get(key))
        assertTrue(cache.isStale(key, maxAgeMs = 60_000L))
    }

    @Test
    fun corruptedJsonReturnsNullAndZeroMaxAgeIsStale() {
        val dir = tempFolder.newFolder("lyrics_corrupt")
        val cache = LyricsCache(dir)
        val key = "broken|song"
        cache.put(key, Lyrics(listOf(LyricsLine("Valid")), synced = false))
        assertTrue(cache.isStale(key, maxAgeMs = 0L))

        dir.listFiles()?.forEach { it.writeText("{not valid json") }
        assertNull(cache.get(key))
    }

    @Test
    fun roundTripsWordTimingsAndReadsLegacyJsonWithoutWords() {
        val dir = tempFolder.newFolder("lyrics_words")
        val cache = LyricsCache(dir)
        val key = "word|song"
        val lyrics = Lyrics(
            lines = listOf(
                LyricsLine(
                    text = "Hello world",
                    startMs = 1_000L,
                    words = listOf(
                        LyricsWord("Hello", 1_000L, 1_400L),
                        LyricsWord("world", 1_400L, 1_900L),
                    ),
                ),
            ),
            synced = true,
        )
        cache.put(key, lyrics)
        assertEquals(lyrics, cache.get(key))

        val legacyFile = dir.listFiles()!!.single()
        legacyFile.writeText("""{"lines":[{"text":"Old line","startMs":2000}],"synced":true}""")
        val legacy = cache.get(key)!!
        assertEquals("Old line", legacy.lines.single().text)
        assertTrue(legacy.lines.single().words.isEmpty())
    }
}

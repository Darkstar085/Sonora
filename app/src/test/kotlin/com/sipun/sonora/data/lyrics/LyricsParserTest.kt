package com.sipun.sonora.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {
    @Test
    fun parsesSyncedLyrics() {
        val lyrics = LyricsParser.parse(
            "[00:01.20]First line\n[00:03.450]Second line\n[01:02.5]Third line"
        )
        assertEquals(1_200L, lyrics.lines[0].startMs)
        assertEquals("First line", lyrics.lines[0].text)
        assertEquals(3_450L, lyrics.lines[1].startMs)
        assertEquals(62_500L, lyrics.lines[2].startMs)
        assertTrue(lyrics.synced)
    }

    @Test
    fun parsesTimestampsWithoutFractionalSecondsAndStripsVoicePrefix() {
        val lyrics = LyricsParser.parse(
            "[01:05] v1: Verse one\n[01:10]v2:Verse two"
        )
        assertEquals(listOf(65_000L, 70_000L), lyrics.lines.mapNotNull(LyricsLine::startMs))
        assertEquals(listOf("Verse one", "Verse two"), lyrics.lines.map(LyricsLine::text))
        assertTrue(lyrics.synced)
    }

    @Test
    fun appliesPositiveLrcOffsetToSyncedLyrics() {
        val lyrics = LyricsParser.parse(
            "[offset:+250]\n[00:01.20]First line\n[00:03.450]Second line"
        )

        assertEquals(listOf(1_450L, 3_700L), lyrics.lines.mapNotNull(LyricsLine::startMs))
    }

    @Test
    fun appliesNegativeLrcOffsetWithoutNegativeTimestamps() {
        val lyrics = LyricsParser.parse(
            "[offset:-1500]\n[00:01.20]First line\n[00:03.450]Second line"
        )

        assertEquals(listOf(0L, 1_950L), lyrics.lines.mapNotNull(LyricsLine::startMs))
    }

    @Test
    fun appliesLrcOffsetToEnhancedWordTimestamps() {
        val lyrics = LyricsParser.parse(
            "[offset:100]\n<00:01.20>Hello <00:01.50>there"
        )

        assertEquals(1_300L, lyrics.lines.single().startMs)
        assertEquals("Hello there", lyrics.lines.single().text)
    }

    @Test
    fun groupsEnhancedWordTimestampsIntoReadableSyncedLines() {
        val lyrics = LyricsParser.parse(
            "<00:52.69>तो <00:53.01>फिर <00:53.66>आओ, <00:56.79>मुझको <00:57.764>सताओ"
        )
        assertEquals(listOf("तो फिर आओ,", "मुझको सताओ"), lyrics.lines.map(LyricsLine::text))
        assertEquals(listOf(52_690L, 56_790L), lyrics.lines.mapNotNull(LyricsLine::startMs))
        assertTrue(lyrics.synced)
    }

    @Test
    fun stripsLrcMetadataAndKeepsTimestampedLyrics() {
        val lyrics = LyricsParser.parse(
            "[ti:Song Title]\n[ar:Artist Name]\n[al:Album]\n[by:Editor]\n[x-romaji:enabled]\n[00:01.20]First line\n[00:03.40]Second line"
        )
        assertEquals(2, lyrics.lines.size)
        assertEquals("First line", lyrics.lines[0].text)
        assertEquals(1_200L, lyrics.lines[0].startMs)
        assertEquals("Second line", lyrics.lines[1].text)
        assertEquals(3_400L, lyrics.lines[1].startMs)
        assertTrue(lyrics.synced)
    }

    @Test
    fun parsesPlainLyrics() {
        val lyrics = LyricsParser.parse("First line\n\nSecond line")
        assertEquals(listOf("First line", "Second line"), lyrics.lines.map(LyricsLine::text))
        assertFalse(lyrics.synced)
    }

    @Test
    fun preservesLeadingTextBeforeFirstWordTimestamp() {
        val lyrics = LyricsParser.parse(
            "[00:12.00]Hello <00:12.50>world"
        )
        assertEquals(listOf("Hello world"), lyrics.lines.map(LyricsLine::text))
        assertEquals(listOf(12_000L), lyrics.lines.mapNotNull(LyricsLine::startMs))
        assertTrue(lyrics.synced)
    }

    @Test
    fun parsesMultiTimestampLinesWithoutRawTagsAndSorts() {
        val lyrics = LyricsParser.parse(
            "[00:10.00][00:30.00]Chorus\n[00:20.00]Verse"
        )
        assertEquals(listOf(10_000L, 20_000L, 30_000L), lyrics.lines.mapNotNull(LyricsLine::startMs))
        assertEquals(listOf("Chorus", "Verse", "Chorus"), lyrics.lines.map(LyricsLine::text))
        assertTrue(lyrics.synced)
    }

    @Test
    fun returnsEmptyUnsyncedLyricsForBlankInput() {
        val lyrics = LyricsParser.parse("   \n\n  ")
        assertTrue(lyrics.lines.isEmpty())
        assertFalse(lyrics.synced)
    }
}

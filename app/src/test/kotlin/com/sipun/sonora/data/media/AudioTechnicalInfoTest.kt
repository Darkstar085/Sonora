package com.sipun.sonora.data.media

import com.sipun.sonora.data.lyrics.Lyrics
import com.sipun.sonora.data.lyrics.LyricsLine
import org.jaudiotagger.kt.tag.Artwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTechnicalInfoTest {
    @Test
    fun parseReplayGainDbAndPeak_handlesUnitsSignsAndInvalidText() {
        assertEquals(-7.42f, AudioTechnicalInfo.parseReplayGainDb("-7.42 dB")!!, 0.001f)
        assertEquals(2.5f, AudioTechnicalInfo.parseReplayGainDb("+2.50 dB")!!, 0.001f)
        assertNull(AudioTechnicalInfo.parseReplayGainDb(""))
        assertNull(AudioTechnicalInfo.parseReplayGainDb("n/a"))
        assertEquals(0.95f, AudioTechnicalInfo.parseReplayGainPeak("0.95")!!, 0.001f)
        assertNull(AudioTechnicalInfo.parseReplayGainPeak("0"))
        assertNull(AudioTechnicalInfo.parseReplayGainPeak("-1.0"))
    }

    @Test
    fun computeSafeReplayGainDb_respectsModeFallbackPreampAndPeakLimit() {
        val info = ReplayGainInfo(
            trackGainDb = -7.4f,
            albumGainDb = -6.2f,
            trackPeak = 0.9f,
            albumPeak = 0.95f,
        )
        assertNull(AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.OFF, info, 0f))
        assertEquals(-7.4f, AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.TRACK, info, 0f)!!, 0.01f)
        assertEquals(-6.2f, AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.ALBUM, info, 0f)!!, 0.01f)
        assertEquals(-4.2f, AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.ALBUM, info, 2f)!!, 0.01f)

        val albumOnly = ReplayGainInfo(albumGainDb = -3.0f)
        assertEquals(-3.0f, AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.TRACK, albumOnly, 0f)!!, 0.01f)

        val clipped = ReplayGainInfo(trackGainDb = 5.0f, trackPeak = 0.8f)
        val limited = AudioTechnicalInfo.computeSafeReplayGainDb(ReplayGainMode.TRACK, clipped, 4.0f)!!
        assertTrue(limited < 2.1f)
    }

    @Test
    fun mergeArtworkSlots_preservesUntouchedAndRemovesNulled() {
        val front = Artwork(byteArrayOf(1), "image/jpeg", "", 3, 100, 100, 24, 0)
        val back = Artwork(byteArrayOf(2), "image/jpeg", "", 4, 100, 100, 24, 0)
        val disc = Artwork(byteArrayOf(3), "image/jpeg", "", 6, 100, 100, 24, 0)
        val newFront = Artwork(byteArrayOf(9), "image/jpeg", "", 3, 200, 200, 24, 0)
        val artist = Artwork(byteArrayOf(8), "image/jpeg", "", 8, 150, 150, 24, 0)

        val merged = AudioTechnicalInfo.mergeArtworkSlots(
            existing = listOf(front, back, disc),
            updates = mapOf(3 to newFront, 6 to null, 8 to artist),
        )
        assertEquals(listOf(3, 4, 8), merged.map { it.pictureType })
        assertEquals(9.toByte(), merged.first { it.pictureType == 3 }.data[0])
        assertEquals(2.toByte(), merged.first { it.pictureType == 4 }.data[0])
        assertEquals(8.toByte(), merged.first { it.pictureType == 8 }.data[0])
    }

    @Test
    fun formattingHelpers_formatSizeGainChannelsAndLrc() {
        assertEquals("—", AudioTechnicalInfo.formatFileSize(0L))
        assertEquals("512 KB", AudioTechnicalInfo.formatFileSize(512 * 1024L))
        assertEquals("2.5 MB", AudioTechnicalInfo.formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("Stereo (2 ch)", AudioTechnicalInfo.formatChannels(2))
        assertEquals("-7.4 / -6.2 dB", AudioTechnicalInfo.formatReplayGainLabel(ReplayGainInfo(-7.4f, -6.2f)))
        val lrc = AudioMetadataEditor.formatLyricsAsLrc(
            Lyrics(listOf(LyricsLine("Hello", 65_230L), LyricsLine("World", 70_000L)), synced = true),
        )
        assertEquals("[01:05.23]Hello\n[01:10.00]World", lrc)
    }

    @Test
    fun normalizeDisplayFormat_mapsMp4ContainersToAlacAacOrM4a() {
        assertEquals(
            "ALAC",
            AudioTechnicalInfo.normalizeDisplayFormat("MP4", "Apple Lossless", "/Music/Demons.m4a", isLossless = true),
        )
        assertEquals(
            "ALAC",
            AudioTechnicalInfo.normalizeDisplayFormat("M4A", "ALAC", "/Music/Demons.m4a", isLossless = false),
        )
        assertEquals(
            "AAC",
            AudioTechnicalInfo.normalizeDisplayFormat("MP4", "AAC-LC", "/Music/Song.m4a", isLossless = false),
        )
        assertEquals(
            "M4A",
            AudioTechnicalInfo.normalizeDisplayFormat("MP4", "Unknown", "/Music/Song.m4a", isLossless = false),
        )
        assertEquals(
            "FLAC",
            AudioTechnicalInfo.normalizeDisplayFormat("flac", "libFLAC", "/Music/Song.flac", isLossless = true),
        )
    }
}

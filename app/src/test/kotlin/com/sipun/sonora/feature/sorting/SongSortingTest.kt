package com.sipun.sonora.feature.sorting

import com.sipun.sonora.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class SongSortingTest {

    private val sampleSongs = listOf(
        song(id = 1L, title = "Track 10", artist = "beta", album = "Album B", dateAdded = 100L),
        song(id = 2L, title = "Track 2", artist = "Alpha", album = "Album A", dateAdded = 300L),
        song(id = 3L, title = "track 01", artist = "alpha", album = "Album A", dateAdded = 200L),
        song(id = 4L, title = "\u200BApple", artist = "Gamma", album = "Album C", dateAdded = 400L),
    )

    @Test
    fun fromKey_fallsBackToTitleAscForUnknownKeys() {
        assertEquals(SongSortOption.RECENTLY_ADDED, SongSortOption.fromKey("RECENTLY_ADDED"))
        assertEquals(SongSortOption.TITLE_ASC, SongSortOption.fromKey("UNKNOWN_KEY"))
    }

    @Test
    fun titleAscAndDesc_useNaturalNumericAndNormalizedSorting() {
        val asc = sortSongs(sampleSongs, SongSortOption.TITLE_ASC, emptyList())
        assertEquals(listOf(4L, 3L, 2L, 1L), asc.map(Song::id))

        val desc = sortSongs(sampleSongs, SongSortOption.TITLE_DESC, emptyList())
        assertEquals(listOf(1L, 2L, 3L, 4L), desc.map(Song::id))
    }

    @Test
    fun artistAscAndDesc_sortCaseInsensitivelyWithTitleTieBreak() {
        val asc = sortSongs(sampleSongs, SongSortOption.ARTIST_ASC, emptyList())
        assertEquals(listOf(3L, 2L, 1L, 4L), asc.map(Song::id))

        val desc = sortSongs(sampleSongs, SongSortOption.ARTIST_DESC, emptyList())
        assertEquals(listOf(4L, 1L, 3L, 2L), desc.map(Song::id))
    }

    @Test
    fun albumAscAndDesc_sortWithTitleTieBreak() {
        val asc = sortSongs(sampleSongs, SongSortOption.ALBUM_ASC, emptyList())
        assertEquals(listOf(3L, 2L, 1L, 4L), asc.map(Song::id))

        val desc = sortSongs(sampleSongs, SongSortOption.ALBUM_DESC, emptyList())
        assertEquals(listOf(4L, 1L, 3L, 2L), desc.map(Song::id))
    }

    @Test
    fun recentlyAdded_ordersByDateAddedDescending() {
        val sorted = sortSongs(sampleSongs, SongSortOption.RECENTLY_ADDED, emptyList())
        assertEquals(listOf(4L, 2L, 3L, 1L), sorted.map(Song::id))
    }

    @Test
    fun recentlyPlayed_prioritizesHistoryOrderThenUnplayed() {
        val sorted = sortSongs(
            songs = sampleSongs,
            option = SongSortOption.RECENTLY_PLAYED,
            listeningHistoryIds = listOf(1L, 4L),
        )
        assertEquals(listOf(1L, 4L, 2L, 3L), sorted.map(Song::id))
    }

    @Test
    fun emptySongList_returnsEmptyForEverySortOption() {
        SongSortOption.entries.forEach { option ->
            assertEquals(emptyList<Song>(), sortSongs(emptyList(), option, listOf(1L, 2L)))
        }
    }

    private fun song(
        id: Long,
        title: String,
        artist: String,
        album: String,
        dateAdded: Long,
    ): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000L,
        uri = "content://media/external/audio/media/$id",
        dateAddedSeconds = dateAdded,
    )
}

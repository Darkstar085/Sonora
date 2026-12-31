package com.sipun.sonora.ui.components

import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.sortSongs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongIndexRailTest {

    private val library = listOf(
        song(1L, "1942 Theme", "R. D. Burman", "Love Story"),
        song(2L, "Aitbaar", "Abhijeet", "Qayamat"),
        song(3L, "Aankhon Mein", "Anu Malik", "Takkar"),
        song(4L, "\u200BEk Ladki", "Kumar Sanu", "1942"),
        song(5L, "Kajra Re", "Alisha Chinai", "Bunty"),
        song(6L, "Thunder", "Imagine Dragons", "Evolve"),
        song(7L, "Zindagi", "Kishore Kumar", "Andaz"),
    )

    @Test
    fun buildBuckets_groupsByTitleAscendingAndPreservesFirstIndexAndCount() {
        val sorted = sortSongs(library, SongSortOption.TITLE_ASC, emptyList())
        val buckets = buildSongIndexBuckets(sorted, SongSortOption.TITLE_ASC)

        assertEquals(
            listOf(
                SongIndexBucket("#", firstIndex = 0, count = 1),
                SongIndexBucket("A", firstIndex = 1, count = 2),
                SongIndexBucket("E", firstIndex = 3, count = 1),
                SongIndexBucket("K", firstIndex = 4, count = 1),
                SongIndexBucket("T", firstIndex = 5, count = 1),
                SongIndexBucket("Z", firstIndex = 6, count = 1),
            ),
            buckets,
        )
    }

    @Test
    fun buildBuckets_followsDescendingSortOrder() {
        val sorted = sortSongs(library, SongSortOption.TITLE_DESC, emptyList())
        val buckets = buildSongIndexBuckets(sorted, SongSortOption.TITLE_DESC)

        assertEquals(listOf("Z", "T", "K", "E", "A", "#"), buckets.map(SongIndexBucket::label))
        assertEquals(0, buckets.first().firstIndex)
        assertEquals(4, buckets.first { it.label == "A" }.firstIndex)
    }

    @Test
    fun buildBuckets_usesArtistAndAlbumSelectors() {
        val byArtist = sortSongs(library, SongSortOption.ARTIST_ASC, emptyList())
        assertEquals(
            listOf("A", "I", "K", "R"),
            buildSongIndexBuckets(byArtist, SongSortOption.ARTIST_ASC).map(SongIndexBucket::label),
        )

        val byAlbum = sortSongs(library, SongSortOption.ALBUM_ASC, emptyList())
        assertEquals(
            listOf("#", "A", "B", "E", "L", "Q", "T"),
            buildSongIndexBuckets(byAlbum, SongSortOption.ALBUM_ASC).map(SongIndexBucket::label),
        )
    }

    @Test
    fun buildBuckets_returnsEmptyForNonAlphabeticalSortsAndEmptyList() {
        assertEquals(emptyList<SongIndexBucket>(), buildSongIndexBuckets(emptyList(), SongSortOption.TITLE_ASC))
        assertEquals(emptyList<SongIndexBucket>(), buildSongIndexBuckets(library, SongSortOption.RECENTLY_ADDED))
        assertEquals(emptyList<SongIndexBucket>(), buildSongIndexBuckets(library, SongSortOption.RECENTLY_PLAYED))
    }

    @Test
    fun songIndexLetter_normalizesFormatAndNonAsciiCharacters() {
        assertEquals("A", songIndexLetter("  \u200Balpha"))
        assertEquals("B", songIndexLetter("ｂeta"))
        assertEquals("#", songIndexLetter("1942"))
        assertEquals("#", songIndexLetter("   "))
        assertEquals("#", songIndexLetter("🎵 Song"))
    }

    @Test
    fun dragFractionAndActiveBucket_clampBoundsSafely() {
        assertEquals(0, indexForDragFraction(0.5f, 0))
        assertEquals(0, indexForDragFraction(-0.4f, 6))
        assertEquals(5, indexForDragFraction(1.4f, 6))
        assertEquals(3, indexForDragFraction(0.5f, 6))

        val buckets = listOf(
            SongIndexBucket("A", firstIndex = 0, count = 3),
            SongIndexBucket("M", firstIndex = 3, count = 2),
            SongIndexBucket("Z", firstIndex = 5, count = 1),
        )
        assertEquals(0, activeBucketForItemIndex(-2, buckets))
        assertEquals(0, activeBucketForItemIndex(2, buckets))
        assertEquals(1, activeBucketForItemIndex(3, buckets))
        assertEquals(2, activeBucketForItemIndex(99, buckets))
        assertEquals(0, activeBucketForItemIndex(4, emptyList()))
    }

    @Test
    fun shouldShowAlphabetRail_requiresMinimumSongsAndBuckets() {
        val threeBuckets = listOf(
            SongIndexBucket("A", 0, 4),
            SongIndexBucket("B", 4, 4),
            SongIndexBucket("C", 8, 2),
        )
        val twoBuckets = listOf(
            SongIndexBucket("A", 0, 6),
            SongIndexBucket("B", 6, 6),
        )
        assertFalse(shouldShowAlphabetRail(MIN_SONGS_FOR_INDEX_RAIL - 1, threeBuckets))
        assertFalse(shouldShowAlphabetRail(12, twoBuckets))
        assertTrue(shouldShowAlphabetRail(MIN_SONGS_FOR_INDEX_RAIL, threeBuckets))
    }

    private fun song(id: Long, title: String, artist: String, album: String): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000L,
        uri = "content://media/external/audio/media/$id",
    )
}

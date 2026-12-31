package com.sipun.sonora.feature.artist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.SongSortScope
import com.sipun.sonora.feature.sorting.sortSongs
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.components.CollectionDetailScreen
import com.sipun.sonora.ui.components.SongActionConfig
import kotlinx.coroutines.CancellationException

@Composable
fun ArtistDetailScreen(
    artistName: String,
    playerController: PlayerController,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val context = LocalContext.current
    val metadataRefreshVersion by AndroidMusicRepository.refreshVersion.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val repository = remember(context, metadataRefreshVersion) { AndroidMusicRepository(context) }
    val preferences = remember(context) { SonoraPreferences(context) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var sortOptionKey by rememberSaveable(artistName) {
        mutableStateOf(preferences.sortOption(SongSortScope.ARTIST.key))
    }
    val sortOption = SongSortOption.fromKey(sortOptionKey)

    LaunchedEffect(artistName, metadataRefreshVersion) {
        isLoading = true
        try {
            repository.invalidateCache()
            songs = repository.songs()
                .filter { it.artist.trim().equals(artistName.trim(), ignoreCase = true) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            songs = emptyList()
        } finally {
            isLoading = false
        }
    }

    val history by preferences.listeningHistoryIdsFlow.collectAsStateWithLifecycle()
    val sortedSongs = remember(songs, sortOption, history) { sortSongs(songs, sortOption, history) }
    val distinctAlbumCount = remember(songs) {
        songs.map { it.album.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.size
    }
    val trackCountText = pluralStringResource(R.plurals.song_count, songs.size, songs.size)
    val heroMeta = if (distinctAlbumCount > 0) {
        val albumCountText = pluralStringResource(
            R.plurals.album_count,
            distinctAlbumCount,
            distinctAlbumCount,
        )
        "$trackCountText  •  $albumCountText"
    } else {
        trackCountText
    }

    CollectionDetailScreen(
        topBarTitle = stringResource(R.string.artist_title),
        emptyText = stringResource(R.string.artist_empty),
        heroTitle = artistName,
        heroMeta = heroMeta,
        circularArtwork = true,
        artworkContentDescription = stringResource(R.string.artist_artwork),
        songs = songs,
        sortedSongs = sortedSongs,
        isLoading = isLoading,
        currentSongId = playerState.currentSong?.id,
        isPlaying = playerState.isPlaying,
        sortScope = SongSortScope.ARTIST,
        sortOption = sortOption,
        onSortOptionSelected = { option ->
            sortOptionKey = option.key
            preferences.setSortOption(SongSortScope.ARTIST.key, option.key)
        },
        trackSubtitle = { it.album },
        trackActions = SongActionConfig(
            showArtist = false,
            showPlayNext = true,
            showAddToQueue = true,
            showEditMetadata = true,
        ),
        preferences = preferences,
        playerController = playerController,
        onBack = onBack,
        onOpenNowPlaying = onOpenNowPlaying,
        onOpenAlbum = onOpenAlbum,
    )
}

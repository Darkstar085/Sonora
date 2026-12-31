package com.sipun.sonora.feature.album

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
fun AlbumDetailScreen(
    albumName: String,
    playerController: PlayerController,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val context = LocalContext.current
    val metadataRefreshVersion by AndroidMusicRepository.refreshVersion.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val repository = remember(context, metadataRefreshVersion) { AndroidMusicRepository(context) }
    val preferences = remember(context) { SonoraPreferences(context) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var sortOptionKey by rememberSaveable(albumName) {
        mutableStateOf(preferences.sortOption(SongSortScope.ALBUM.key))
    }
    val sortOption = SongSortOption.fromKey(sortOptionKey)

    LaunchedEffect(albumName, metadataRefreshVersion) {
        isLoading = true
        try {
            repository.invalidateCache()
            songs = repository.songs()
                .filter { it.album.trim().equals(albumName.trim(), ignoreCase = true) }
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
    val distinctArtists = remember(songs) {
        songs.map { it.artist.trim() }.distinctBy { it.lowercase() }
    }
    val artistLabel = if (distinctArtists.size > 1) {
        stringResource(R.string.various_artists)
    } else {
        sortedSongs.firstOrNull()?.artist.orEmpty()
    }
    val trackCountText = pluralStringResource(R.plurals.song_count, songs.size, songs.size)
    val heroMeta = if (artistLabel.isNotBlank()) "$artistLabel  •  $trackCountText" else trackCountText

    CollectionDetailScreen(
        topBarTitle = stringResource(R.string.album_title),
        emptyText = stringResource(R.string.album_empty),
        heroTitle = sortedSongs.firstOrNull()?.album ?: albumName,
        heroMeta = heroMeta,
        circularArtwork = false,
        artworkContentDescription = stringResource(R.string.album_artwork),
        songs = songs,
        sortedSongs = sortedSongs,
        isLoading = isLoading,
        currentSongId = playerState.currentSong?.id,
        isPlaying = playerState.isPlaying,
        sortScope = SongSortScope.ALBUM,
        sortOption = sortOption,
        onSortOptionSelected = { option ->
            sortOptionKey = option.key
            preferences.setSortOption(SongSortScope.ALBUM.key, option.key)
        },
        trackSubtitle = { it.artist },
        trackActions = SongActionConfig(
            showAlbum = false,
            showPlayNext = true,
            showAddToQueue = true,
            showEditMetadata = true,
        ),
        preferences = preferences,
        playerController = playerController,
        onBack = onBack,
        onOpenNowPlaying = onOpenNowPlaying,
        onOpenArtist = onOpenArtist,
    )
}

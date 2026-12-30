@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sipun.sonora.feature.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.SonoraPlaylist
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.SongSortScope
import com.sipun.sonora.feature.sorting.sortSongs
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.components.PlayingEqualizer
import com.sipun.sonora.ui.components.SongActionConfig
import com.sipun.sonora.ui.components.SongArtworkImage
import com.sipun.sonora.ui.components.SongCollectionControls
import com.sipun.sonora.ui.components.SongMoreButton
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.classifyWindowLayout

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    playerController: PlayerController,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val context = LocalContext.current
    val metadataRefreshVersion by AndroidMusicRepository.refreshVersion.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val repository = remember(context, metadataRefreshVersion) { AndroidMusicRepository(context) }
    val preferences = remember(context) { SonoraPreferences(context) }
    val playlists by preferences.playlistsFlow.collectAsStateWithLifecycle()
    val playlist = remember(playlists, playlistId) {
        playlists.firstOrNull { it.id == playlistId }
    }
    var allSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var sortOptionKey by rememberSaveable(playlistId) {
        mutableStateOf(preferences.sortOption(SongSortScope.PLAYLIST.key))
    }
    val sortOption = SongSortOption.fromKey(sortOptionKey)

    LaunchedEffect(metadataRefreshVersion) {
        repository.invalidateCache()
        allSongs = repository.songs()
    }

    val songsById = remember(allSongs) { allSongs.associateBy(Song::id) }
    val songs = remember(playlist?.songIds, songsById) {
        playlist?.songIds?.mapNotNull(songsById::get).orEmpty()
    }
    val history by preferences.listeningHistoryIdsFlow.collectAsStateWithLifecycle()
    val sortedSongs = remember(songs, sortOption, history) { sortSongs(songs, sortOption, history) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(playlist?.name ?: stringResource(R.string.playlist_title)) },
                navigationIcon = {
                    SonoraBackButton(onClick = onBack)
                },
            )
        },
    ) { padding ->
        if (playlist == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding), contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.playlist_not_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val listState = rememberLazyListState()
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val layout = classifyWindowLayout(maxWidth, maxHeight)
                val badgeSize = if (layout.isShortHeight) 168.dp else 220.dp

                if (layout.useTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.38f)
                                .widthIn(max = 340.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 12.dp, bottom = 120.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PlaylistHeaderContent(
                                playlist = playlist,
                                songCount = songs.size,
                                sortedSongs = sortedSongs,
                                playerController = playerController,
                                onOpenNowPlaying = onOpenNowPlaying,
                                sortOption = sortOption,
                                onOptionSelected = { option ->
                                    sortOptionKey = option.key
                                    preferences.setSortOption(
                                        SongSortScope.PLAYLIST.key,
                                        option.key
                                    )
                                },
                                badgeSize = badgeSize,
                            )
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 132.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                                PlaylistTrackCard(
                                    index = index,
                                    song = song,
                                    playlistId = playlistId,
                                    isCurrent = playerState.currentSong?.id == song.id,
                                    isPlaying = playerState.isPlaying,
                                    preferences = preferences,
                                    playerController = playerController,
                                    onPlay = {
                                        playerController.playQueue(sortedSongs, index)
                                        onOpenNowPlaying()
                                    },
                                    onOpenAlbum = onOpenAlbum,
                                    onOpenArtist = onOpenArtist,
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 12.dp,
                                end = 16.dp,
                                bottom = 132.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                PlaylistHeaderContent(
                                    playlist = playlist,
                                    songCount = songs.size,
                                    sortedSongs = sortedSongs,
                                    playerController = playerController,
                                    onOpenNowPlaying = onOpenNowPlaying,
                                    sortOption = sortOption,
                                    onOptionSelected = { option ->
                                        sortOptionKey = option.key
                                        preferences.setSortOption(
                                            SongSortScope.PLAYLIST.key,
                                            option.key
                                        )
                                    },
                                    badgeSize = badgeSize,
                                )
                            }
                            itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                                PlaylistTrackCard(
                                    index = index,
                                    song = song,
                                    playlistId = playlistId,
                                    isCurrent = playerState.currentSong?.id == song.id,
                                    isPlaying = playerState.isPlaying,
                                    preferences = preferences,
                                    playerController = playerController,
                                    onPlay = {
                                        playerController.playQueue(sortedSongs, index)
                                        onOpenNowPlaying()
                                    },
                                    onOpenAlbum = onOpenAlbum,
                                    onOpenArtist = onOpenArtist,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistHeaderContent(
    playlist: SonoraPlaylist,
    songCount: Int,
    sortedSongs: List<Song>,
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    sortOption: SongSortOption,
    onOptionSelected: (SongSortOption) -> Unit,
    badgeSize: androidx.compose.ui.unit.Dp,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(badgeSize)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.PlaylistPlay,
                null,
                tint = Color.White,
                modifier = Modifier
                    .size(badgeSize * 0.34f)
                    .accentGradientTint()
            )
        }
        Text(
            playlist.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            pluralStringResource(R.plurals.song_count, songCount, songCount),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp),
        )
        if (sortedSongs.isNotEmpty()) {
            SongCollectionControls(
                songs = sortedSongs,
                playerController = playerController,
                onOpenNowPlaying = onOpenNowPlaying,
                scope = SongSortScope.PLAYLIST,
                currentOption = sortOption,
                onOptionSelected = onOptionSelected,
            )
        }
    }
}

@Composable
private fun PlaylistTrackCard(
    index: Int,
    song: Song,
    playlistId: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    preferences: SonoraPreferences,
    playerController: PlayerController,
    onPlay: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    Card(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                (index + 1).toString().padStart(2, '0'),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                SongArtworkImage(
                    song = song,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist + " • " + song.album,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrent) {
                PlayingEqualizer(
                    isPlaying = isPlaying,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            SongMoreButton(
                song = song,
                preferences = preferences,
                playerController = playerController,
                actions = SongActionConfig(
                    showPlaylist = false,
                    showRemoveFromPlaylist = true,
                    showPlayNext = true,
                    showAddToQueue = true,
                    showEditMetadata = true,
                ),
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onRemoveFromPlaylist = {
                    preferences.removeFromPlaylist(playlistId, song.id)
                },
                onChanged = AndroidMusicRepository::notifyMetadataChanged,
            )
        }
    }
}

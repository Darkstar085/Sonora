@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sipun.sonora.feature.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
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
import com.sipun.sonora.ui.theme.classifyWindowLayout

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
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val preferences =
        remember(context) { com.sipun.sonora.data.preferences.SonoraPreferences(context) }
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
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            songs = emptyList()
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.album_title)) },
                navigationIcon = {
                    SonoraBackButton(onClick = onBack)
                },
            )
        },
    ) { padding ->
        if (isLoading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (songs.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.album_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val history by preferences.listeningHistoryIdsFlow.collectAsStateWithLifecycle()
            val sortedSongs =
                remember(songs, sortOption, history) { sortSongs(songs, sortOption, history) }
            val first = sortedSongs.first()
            val distinctArtists = songs.map { it.artist.trim() }.distinctBy { it.lowercase() }
            val artistLabel =
                if (distinctArtists.size > 1) stringResource(R.string.various_artists) else first.artist
            val trackCountText = pluralStringResource(R.plurals.song_count, songs.size, songs.size)
            val listState = rememberLazyListState()

            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val layout = classifyWindowLayout(maxWidth, maxHeight)
                val maxArtWidth = if (layout.isShortHeight) 190.dp else 260.dp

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
                            AlbumHeaderContent(
                                first = first,
                                artistLabel = artistLabel,
                                trackCountText = trackCountText,
                                sortedSongs = sortedSongs,
                                playerController = playerController,
                                onOpenNowPlaying = onOpenNowPlaying,
                                sortOption = sortOption,
                                onOptionSelected = { option ->
                                    sortOptionKey = option.key
                                    preferences.setSortOption(SongSortScope.ALBUM.key, option.key)
                                },
                                maxArtSize = maxArtWidth,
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
                            item {
                                Text(
                                    stringResource(R.string.tab_songs),
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                            itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                                AlbumTrackCard(
                                    index = index,
                                    song = song,
                                    isCurrent = playerState.currentSong?.id == song.id,
                                    isPlaying = playerState.isPlaying,
                                    preferences = preferences,
                                    playerController = playerController,
                                    onPlay = {
                                        playerController.playQueue(sortedSongs, index)
                                        onOpenNowPlaying()
                                    },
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
                                AlbumHeaderContent(
                                    first = first,
                                    artistLabel = artistLabel,
                                    trackCountText = trackCountText,
                                    sortedSongs = sortedSongs,
                                    playerController = playerController,
                                    onOpenNowPlaying = onOpenNowPlaying,
                                    sortOption = sortOption,
                                    onOptionSelected = { option ->
                                        sortOptionKey = option.key
                                        preferences.setSortOption(
                                            SongSortScope.ALBUM.key,
                                            option.key
                                        )
                                    },
                                    maxArtSize = maxArtWidth,
                                )
                            }
                            item {
                                Text(
                                    stringResource(R.string.tab_songs),
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                                )
                            }
                            itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                                AlbumTrackCard(
                                    index = index,
                                    song = song,
                                    isCurrent = playerState.currentSong?.id == song.id,
                                    isPlaying = playerState.isPlaying,
                                    preferences = preferences,
                                    playerController = playerController,
                                    onPlay = {
                                        playerController.playQueue(sortedSongs, index)
                                        onOpenNowPlaying()
                                    },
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
private fun AlbumHeaderContent(
    first: Song,
    artistLabel: String,
    trackCountText: String,
    sortedSongs: List<Song>,
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    sortOption: SongSortOption,
    onOptionSelected: (SongSortOption) -> Unit,
    maxArtSize: androidx.compose.ui.unit.Dp,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .widthIn(max = maxArtSize)
                .fillMaxWidth(0.72f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            SongArtworkImage(
                song = first,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            first.album,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            artistLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            trackCountText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 2.dp),
        )
        SongCollectionControls(
            songs = sortedSongs,
            playerController = playerController,
            onOpenNowPlaying = onOpenNowPlaying,
            scope = SongSortScope.ALBUM,
            currentOption = sortOption,
            onOptionSelected = onOptionSelected,
        )
    }
}

@Composable
private fun AlbumTrackCard(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    preferences: com.sipun.sonora.data.preferences.SonoraPreferences,
    playerController: PlayerController,
    onPlay: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    Card(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                (index + 1).toString().padStart(2, '0'),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp),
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
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                    showAlbum = false,
                    showPlayNext = true,
                    showAddToQueue = true,
                    showEditMetadata = true,
                ),
                onOpenArtist = onOpenArtist,
                onChanged = AndroidMusicRepository::notifyMetadataChanged,
            )
        }
    }
}

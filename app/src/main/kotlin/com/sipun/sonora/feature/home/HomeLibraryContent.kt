package com.sipun.sonora.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.SongSortScope
import com.sipun.sonora.feature.sorting.sortSongs
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.components.MIN_SONGS_FOR_INDEX_RAIL
import com.sipun.sonora.ui.components.PlayingEqualizer
import com.sipun.sonora.ui.components.SongActionConfig
import com.sipun.sonora.ui.components.SongArtworkImage
import com.sipun.sonora.ui.components.SongIndexRail
import com.sipun.sonora.ui.components.SongIndexRailPopupState
import com.sipun.sonora.ui.components.SongIndexRailReservedEndPadding
import com.sipun.sonora.ui.components.SongMoreButton
import com.sipun.sonora.ui.components.SongSortButton
import com.sipun.sonora.ui.components.buildSongIndexBuckets
import kotlinx.coroutines.launch
import com.sipun.sonora.ui.theme.SonoraWidthClass
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed

@Composable
internal fun SongList(
    songs: List<Song>,
    player: PlayerController,
    preferences: SonoraPreferences,
    open: () -> Unit,
    openAlbum: (String) -> Unit,
    openArtist: (String) -> Unit,
    onChanged: () -> Unit,
    railPopupState: SongIndexRailPopupState? = null,
) {
    var sortOptionKey by rememberSaveable(preferences) {
        mutableStateOf(preferences.sortOption(SongSortScope.SONGS.key))
    }
    val sortOption = SongSortOption.fromKey(sortOptionKey)
    val playerState by player.state.collectAsStateWithLifecycle()
    val history by preferences.listeningHistoryIdsFlow.collectAsStateWithLifecycle()
    val sortedSongs = remember(songs, sortOption, history) { sortSongs(songs, sortOption, history) }
    val indexBuckets = remember(sortedSongs, sortOption) {
        buildSongIndexBuckets(sortedSongs, sortOption)
    }
    val reserveRailPadding = sortedSongs.size >= MIN_SONGS_FOR_INDEX_RAIL
    val cardEndPadding = if (reserveRailPadding) SongIndexRailReservedEndPadding else 0.dp
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        if (layout.widthClass != SonoraWidthClass.COMPACT) {
            val gridState = rememberLazyGridState()
            val firstVisibleSongIndex by remember(gridState) {
                derivedStateOf { (gridState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
            }
            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = layout.listGridMinColumnWidth),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = cardEndPadding, bottom = 132.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SongListHeader(
                            songCount = sortedSongs.size,
                            sortOption = sortOption,
                            onShuffle = { player.playQueueShuffled(sortedSongs) },
                            onOptionSelected = { option ->
                                sortOptionKey = option.key
                                preferences.setSortOption(SongSortScope.SONGS.key, option.key)
                            },
                        )
                    }
                    gridItemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                        SongCard(
                            song = song,
                            player = player,
                            isCurrentSong = playerState.currentSong?.id == song.id,
                            isPlaying = playerState.isPlaying,
                            onClick = { player.playQueue(sortedSongs, index); open() },
                            preferences = preferences,
                            onOpenAlbum = openAlbum,
                            onOpenArtist = openArtist,
                            actions = SongActionConfig(
                                showRemoveFromDevice = true,
                                showEditMetadata = true,
                            ),
                            onChanged = onChanged,
                        )
                    }
                }
                SongIndexRail(
                    songCount = sortedSongs.size,
                    buckets = indexBuckets,
                    firstVisibleSongIndex = firstVisibleSongIndex,
                    onJumpToSongIndex = { index ->
                        scope.launch { gridState.scrollToItem(index + 1) }
                    },
                    popupState = railPopupState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp, bottom = 132.dp),
                )
            }
        } else {
            val listState = rememberLazyListState()
            val firstVisibleSongIndex by remember(listState) {
                derivedStateOf { (listState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
            }
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 132.dp),
                ) {
                    item {
                        SongListHeader(
                            songCount = sortedSongs.size,
                            sortOption = sortOption,
                            onShuffle = { player.playQueueShuffled(sortedSongs) },
                            onOptionSelected = { option ->
                                sortOptionKey = option.key
                                preferences.setSortOption(SongSortScope.SONGS.key, option.key)
                            },
                        )
                    }
                    itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                        Box(Modifier.padding(end = cardEndPadding)) {
                            SongCard(
                                song = song,
                                player = player,
                                isCurrentSong = playerState.currentSong?.id == song.id,
                                isPlaying = playerState.isPlaying,
                                onClick = { player.playQueue(sortedSongs, index); open() },
                                preferences = preferences,
                                onOpenAlbum = openAlbum,
                                onOpenArtist = openArtist,
                                actions = SongActionConfig(
                                    showRemoveFromDevice = true,
                                    showEditMetadata = true,
                                ),
                                onChanged = onChanged,
                            )
                        }
                    }
                }
                SongIndexRail(
                    songCount = sortedSongs.size,
                    buckets = indexBuckets,
                    firstVisibleSongIndex = firstVisibleSongIndex,
                    onJumpToSongIndex = { index ->
                        scope.launch { listState.scrollToItem(index + 1) }
                    },
                    popupState = railPopupState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp, bottom = 132.dp),
                )
            }
        }
    }
}

@Composable
private fun SongListHeader(
    songCount: Int,
    sortOption: SongSortOption,
    onShuffle: () -> Unit,
    onOptionSelected: (SongSortOption) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = songCountLabel(songCount),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onShuffle) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = stringResource(R.string.action_shuffle_songs),
                    tint = Color.White,
                    modifier = Modifier.accentGradientTint()
                )
            }
            SongSortButton(
                scope = SongSortScope.SONGS,
                currentOption = sortOption,
                onOptionSelected = onOptionSelected,
            )
        }
    }
}

@Composable
internal fun FavoriteList(
    songs: List<Song>,
    player: PlayerController,
    preferences: SonoraPreferences,
    open: () -> Unit,
    openAlbum: (String) -> Unit,
    openArtist: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val playerState by player.state.collectAsStateWithLifecycle()
    if (songs.isEmpty()) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                Icons.Default.FavoriteBorder,
                null,
                tint = Color.White,
                modifier = Modifier
                    .size(56.dp)
                    .accentGradientTint()
            )
            Text(
                stringResource(R.string.favorites_empty_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 14.dp)
            )
            Text(
                stringResource(R.string.favorites_empty_message),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        if (layout.widthClass != SonoraWidthClass.COMPACT) {
            val gridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = layout.listGridMinColumnWidth),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 132.dp),
            ) {
                gridItemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongCard(
                        song = song,
                        player = player,
                        isCurrentSong = playerState.currentSong?.id == song.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { player.playQueue(songs, index); open() },
                        preferences = preferences,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onChanged = onChanged,
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 132.dp),
            ) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongCard(
                        song = song,
                        player = player,
                        isCurrentSong = playerState.currentSong?.id == song.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { player.playQueue(songs, index); open() },
                        preferences = preferences,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onChanged = onChanged,
                    )
                }
            }
        }
    }
}

@Composable
private fun SongCard(
    song: Song,
    player: PlayerController,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    preferences: SonoraPreferences,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    actions: SongActionConfig = SongActionConfig(),
    onChanged: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(song, Modifier.size(56.dp))
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist + " • " + song.album,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrentSong) PlayingEqualizer(
                isPlaying = isPlaying,
                modifier = Modifier.padding(end = 8.dp)
            )
            SongMoreButton(
                song = song,
                preferences = preferences,
                playerController = player,
                actions = SongActionConfig(
                    showPlayNext = true,
                    showAddToQueue = true,
                    showEditMetadata = actions.showEditMetadata,
                    showRemoveFromDevice = actions.showRemoveFromDevice,
                ),
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onChanged = onChanged,
            )
        }
    }
}

@Composable
internal fun AlbumList(songs: List<Song>, openAlbum: (String) -> Unit) {
    val albums = remember(songs) {
        songs.groupBy { it.album.trim().lowercase() }
    }
    val sortedKeys = remember(albums) {
        albums.keys.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) {
            albums.getValue(it).first().album
        })
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        val gridState = rememberLazyGridState()
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = layout.cardGridMinColumnWidth),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 132.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(sortedKeys, key = { it }) { albumKey ->
                val tracks = albums.getValue(albumKey)
                val albumTitle = tracks.first().album
                val distinctArtists = tracks.map { it.artist.trim() }.distinctBy { it.lowercase() }
                val artistLabel =
                    if (distinctArtists.size > 1) stringResource(R.string.various_artists)
                    else tracks.first().artist
                Card(
                    onClick = { openAlbum(albumTitle) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            SongArtworkImage(
                                song = tracks.first(),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                albumTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$artistLabel • ${songCountLabel(tracks.size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArtistList(songs: List<Song>, openArtist: (String) -> Unit) {
    val artists = remember(songs) {
        songs.groupBy { it.artist.trim().lowercase() }
    }
    val sortedKeys = remember(artists) {
        artists.keys.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) {
            artists.getValue(it).first().artist
        })
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        val gridState = rememberLazyGridState()
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = layout.cardGridMinColumnWidth),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 132.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(sortedKeys, key = { it }) { artistKey ->
                val tracks = artists.getValue(artistKey)
                val artistTitle = tracks.first().artist
                Card(
                    onClick = { openArtist(artistTitle) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            tracks.firstOrNull()?.let {
                                SongArtworkImage(
                                    song = it,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = stringResource(R.string.artist_artwork),
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                artistTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                songCountLabel(tracks.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Artwork(song: Song, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.75.dp, rememberAlphaHairlineColor(), shape),
        contentAlignment = Alignment.Center,
    ) {
        SongArtworkImage(
            song = song,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
